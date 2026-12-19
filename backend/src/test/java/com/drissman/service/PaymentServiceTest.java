package com.drissman.service;

import com.drissman.api.dto.InitiatePaymentRequest;
import com.drissman.domain.entity.Enrollment;
import com.drissman.domain.entity.Invoice;
import com.drissman.domain.entity.Offer;
import com.drissman.domain.repository.EnrollmentRepository;
import com.drissman.domain.repository.InvoiceRepository;
import com.drissman.domain.repository.OfferRepository;
import com.drissman.domain.repository.UserRepository;
import com.drissman.domain.port.PaymentGateway;
import com.drissman.fake.FakePaymentGateway;
import com.drissman.fake.RecordingAccountingLedger;
import com.drissman.fake.RecordingSchoolPayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

        @Mock
        private InvoiceRepository invoiceRepository;

        @Mock
        private EnrollmentRepository enrollmentRepository;

        @Mock
        private OfferRepository offerRepository;

        @Mock
        private UserRepository userRepository;

        private FakePaymentGateway gateway;
        private RecordingAccountingLedger ledger;
        private RecordingSchoolPayout payout;
        private PaymentService paymentService;

        private UUID userId;
        private UUID schoolId;
        private UUID enrollmentId;
        private UUID offerId;
        private Enrollment enrollment;

        @BeforeEach
        void setUp() {
                gateway = new FakePaymentGateway();
                ledger = new RecordingAccountingLedger();
                payout = new RecordingSchoolPayout();
                paymentService = new PaymentService(invoiceRepository, enrollmentRepository, offerRepository,
                                userRepository, gateway, ledger, payout);
                userId = UUID.randomUUID();
                schoolId = UUID.randomUUID();
                enrollmentId = UUID.randomUUID();
                offerId = UUID.randomUUID();
                enrollment = Enrollment.builder()
                                .id(enrollmentId)
                                .userId(userId)
                                .schoolId(schoolId)
                                .offerId(offerId)
                                .status(Enrollment.EnrollmentStatus.PENDING)
                                .build();
        }

        private InitiatePaymentRequest request(String method, String phone) {
                return InitiatePaymentRequest.builder()
                                .enrollmentId(enrollmentId)
                                .method(method)
                                .phone(phone)
                                .build();
        }

        @Test
        void initiate_shouldCreatePendingInvoice_withMethodAndPhone() {
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));
                when(invoiceRepository.findByEnrollmentId(enrollmentId)).thenReturn(Flux.empty());
                when(offerRepository.findById(offerId))
                                .thenReturn(Mono.just(Offer.builder().id(offerId).price(250000).build()));
                when(invoiceRepository.save(any(Invoice.class)))
                                .thenAnswer(inv -> {
                                        Invoice saved = inv.getArgument(0, Invoice.class);
                                        if (saved.getId() == null) saved.setId(UUID.randomUUID());
                                        return Mono.just(saved);
                                });

                StepVerifier.create(paymentService.initiate(userId, request("ORANGE_MONEY", "+237691234567")))
                                .assertNext(dto -> {
                                        org.junit.jupiter.api.Assertions.assertEquals("PENDING", dto.getStatus());
                                        org.junit.jupiter.api.Assertions.assertEquals("ORANGE_MONEY", dto.getMethod());
                                        org.junit.jupiter.api.Assertions.assertEquals("+237691234567", dto.getPhone());
                                        org.junit.jupiter.api.Assertions.assertEquals(250000, dto.getAmount());
                                        org.junit.jupiter.api.Assertions.assertTrue(dto.getReference().startsWith("DRIS-"));
                                })
                                .verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(1, gateway.created.size());
                PaymentGateway.OrderRequest sent = gateway.created.get(0);
                org.junit.jupiter.api.Assertions.assertEquals(PaymentGateway.Channel.MOBILE_MONEY, sent.channel());
                org.junit.jupiter.api.Assertions.assertEquals(250000, sent.amount());
                org.junit.jupiter.api.Assertions.assertEquals("+237691234567", sent.payerReference());
        }

        @Test
        void initiate_shouldRejectInvalidMethod() {
                StepVerifier.create(paymentService.initiate(userId, request("BITCOIN", null)))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 400)
                                .verify();
        }

        @Test
        void initiate_shouldRequirePhoneForMobileMoney() {
                StepVerifier.create(paymentService.initiate(userId, request("MTN_MOMO", "  ")))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 400)
                                .verify();
        }

        @Test
        void initiate_shouldRejectForeignEnrollment() {
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));

                StepVerifier.create(paymentService.initiate(UUID.randomUUID(), request("CASH", null)))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 403)
                                .verify();
        }

        @Test
        void initiate_shouldRejectWhenAlreadyPaid() {
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));
                when(invoiceRepository.findByEnrollmentId(enrollmentId)).thenReturn(Flux.just(
                                Invoice.builder().status(Invoice.InvoiceStatus.PAID).build()));

                StepVerifier.create(paymentService.initiate(userId, request("CASH", null)))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 409)
                                .verify();
        }

        @Test
        void confirm_shouldMarkPaidAndActivateEnrollment() {
                UUID invoiceId = UUID.randomUUID();
                Invoice invoice = Invoice.builder()
                                .id(invoiceId)
                                .enrollmentId(enrollmentId)
                                .schoolId(schoolId)
                                .amount(250000)
                                .status(Invoice.InvoiceStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .build();

                when(invoiceRepository.findById(invoiceId)).thenReturn(Mono.just(invoice));
                when(invoiceRepository.save(any(Invoice.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Invoice.class)));
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));
                when(enrollmentRepository.save(any(Enrollment.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Enrollment.class)));

                StepVerifier.create(paymentService.confirm(schoolId, invoiceId))
                                .assertNext(dto -> {
                                        org.junit.jupiter.api.Assertions.assertEquals("PAID", dto.getStatus());
                                        org.junit.jupiter.api.Assertions.assertNotNull(dto.getPaidAt());
                                })
                                .verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(Enrollment.EnrollmentStatus.ACTIVE,
                                enrollment.getStatus());
                org.junit.jupiter.api.Assertions.assertEquals(1, ledger.recorded.size());
                org.junit.jupiter.api.Assertions.assertEquals(1, payout.paidOut.size());
        }

        @Test
        void confirm_shouldRejectInvoiceOfAnotherSchool() {
                UUID invoiceId = UUID.randomUUID();
                when(invoiceRepository.findById(invoiceId)).thenReturn(Mono.just(
                                Invoice.builder().id(invoiceId).schoolId(UUID.randomUUID())
                                                .status(Invoice.InvoiceStatus.PENDING).build()));

                StepVerifier.create(paymentService.confirm(schoolId, invoiceId))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 403)
                                .verify();

                verify(invoiceRepository, never()).save(any());
        }

        @Test
        void onEnrollmentStatusChanged_shouldFailPendingInvoicesWhenCancelled() {
                Invoice pending = Invoice.builder()
                                .id(UUID.randomUUID())
                                .enrollmentId(enrollmentId)
                                .status(Invoice.InvoiceStatus.PENDING)
                                .build();
                when(invoiceRepository.findByEnrollmentId(enrollmentId)).thenReturn(Flux.just(pending));
                when(invoiceRepository.save(any(Invoice.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Invoice.class)));

                StepVerifier.create(paymentService.onEnrollmentStatusChanged(enrollmentId,
                                Enrollment.EnrollmentStatus.CANCELLED))
                                .verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(Invoice.InvoiceStatus.FAILED, pending.getStatus());
        }

        // ----- Webhook : le statut du corps n'est jamais une source de vérité -----

        private Invoice pendingInvoiceWithRef(String ref) {
                return Invoice.builder()
                                .id(UUID.randomUUID())
                                .enrollmentId(enrollmentId)
                                .schoolId(schoolId)
                                .amount(250000)
                                .providerReference(ref)
                                .status(Invoice.InvoiceStatus.PENDING)
                                .build();
        }

        @Test
        void webhook_shouldIgnoreForgedSuccess_whenGatewaySaysPending() {
                Invoice invoice = pendingInvoiceWithRef("tx-forged");
                when(invoiceRepository.findByProviderReference("tx-forged")).thenReturn(Mono.just(invoice));
                gateway.withOrder("tx-forged", PaymentGateway.Status.PENDING, null);

                StepVerifier.create(paymentService.handleProviderWebhook("tx-forged", "SUCCESS")).verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(Invoice.InvoiceStatus.PENDING, invoice.getStatus());
                verify(invoiceRepository, never()).save(any());
                org.junit.jupiter.api.Assertions.assertTrue(payout.paidOut.isEmpty());
        }

        @Test
        void webhook_shouldMarkPaid_whenGatewayConfirms() {
                Invoice invoice = pendingInvoiceWithRef("tx-ok");
                when(invoiceRepository.findByProviderReference("tx-ok")).thenReturn(Mono.just(invoice));
                gateway.withOrder("tx-ok", PaymentGateway.Status.PAID, null);
                when(invoiceRepository.save(any(Invoice.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Invoice.class)));
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));
                when(enrollmentRepository.save(any(Enrollment.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Enrollment.class)));

                // Même avec un statut de corps absent, c'est la passerelle qui décide.
                StepVerifier.create(paymentService.handleProviderWebhook("tx-ok", null)).verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(Invoice.InvoiceStatus.PAID, invoice.getStatus());
                org.junit.jupiter.api.Assertions.assertEquals(Enrollment.EnrollmentStatus.ACTIVE, enrollment.getStatus());
        }

        @Test
        void webhook_shouldMarkFailed_whenGatewaySaysFailed() {
                Invoice invoice = pendingInvoiceWithRef("tx-ko");
                when(invoiceRepository.findByProviderReference("tx-ko")).thenReturn(Mono.just(invoice));
                when(invoiceRepository.save(any(Invoice.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0, Invoice.class)));
                gateway.withOrder("tx-ko", PaymentGateway.Status.FAILED, null);

                StepVerifier.create(paymentService.handleProviderWebhook("tx-ko", "SUCCESS")).verifyComplete();

                org.junit.jupiter.api.Assertions.assertEquals(Invoice.InvoiceStatus.FAILED, invoice.getStatus());
                org.junit.jupiter.api.Assertions.assertTrue(payout.paidOut.isEmpty());
        }

        @Test
        void initiate_shouldAnswer502_whenGatewayDown() {
                gateway.failWith(new IllegalStateException("kernel injoignable"));
                when(enrollmentRepository.findById(enrollmentId)).thenReturn(Mono.just(enrollment));
                when(invoiceRepository.findByEnrollmentId(enrollmentId)).thenReturn(Flux.empty());
                when(offerRepository.findById(offerId))
                                .thenReturn(Mono.just(Offer.builder().id(offerId).price(250000).build()));

                StepVerifier.create(paymentService.initiate(userId, request("CARD", null)))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException
                                                && ((ResponseStatusException) e).getStatusCode().value() == 502)
                                .verify();
        }
}
