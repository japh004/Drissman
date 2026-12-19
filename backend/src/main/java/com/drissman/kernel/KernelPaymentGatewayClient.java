package com.drissman.kernel;

import com.drissman.domain.port.PaymentGateway;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Adaptateur {@link PaymentGateway} vers la passerelle de paiement du Kernel
 * ({@code POST /api/payments/orders}, {@code GET /api/payments/orders/{id}}).
 *
 * <p>Traduit le canal métier en couple prestataire/méthode Kernel
 * (CARD → STRIPE/CARD, MOBILE_MONEY → MYCOOLPAY/MOBILE_MONEY) et normalise les
 * libellés de statut du prestataire.
 *
 * <p>Comportement inchangé au lot L2. Le lot L5 y ajoute callbackUrl,
 * serviceCode et les méthodes MTN/Orange (voir {@link KernelPaymentService}).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KernelPaymentGatewayClient implements PaymentGateway {

    private final KernelClient kernelClient;

    @Override
    public Mono<Order> createOrder(OrderRequest request) {
        boolean card = request.channel() == Channel.CARD;
        Map<String, Object> body = new HashMap<>();
        body.put("idempotencyKey", request.reference());
        body.put("amount", request.amount());
        body.put("currency", "XAF");
        body.put("provider", card ? "STRIPE" : "MYCOOLPAY");
        body.put("method", card ? "CARD" : "MOBILE_MONEY");
        if (request.payerReference() != null && !request.payerReference().isBlank()) {
            body.put("payerReference", request.payerReference());
        }
        if (request.description() != null && !request.description().isBlank()) {
            body.put("description", request.description());
        }
        return kernelClient.post("/api/payments/orders", body)
                .map(KernelResponse::getData)
                .doOnNext(data -> log.debug("Ordre de paiement créé : {}", data))
                .map(KernelPaymentGatewayClient::toOrder);
    }

    @Override
    public Mono<Order> getOrder(String orderId) {
        return kernelClient.get("/api/payments/orders/" + orderId)
                .map(KernelResponse::getData)
                .map(KernelPaymentGatewayClient::toOrder);
    }

    static Order toOrder(JsonNode data) {
        if (data == null || data.isMissingNode() || data.isNull()) {
            return new Order(null, Status.PENDING, null);
        }
        return new Order(
                data.path("id").asText(null),
                normalize(data.path("status").asText("")),
                data.path("redirectUrl").asText(null));
    }

    /** Libellés prestataire → statut métier. Tout libellé inconnu reste PENDING. */
    static Status normalize(String raw) {
        String status = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        return switch (status) {
            case "SUCCESS", "COMPLETED", "PAID", "SUCCEEDED" -> Status.PAID;
            case "FAILED", "CANCELLED", "EXPIRED" -> Status.FAILED;
            default -> Status.PENDING;
        };
    }
}
