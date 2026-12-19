package com.drissman.kernel;

import com.drissman.domain.port.PaymentGateway.Status;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KernelPaymentGatewayClientTest {

    @ParameterizedTest
    @CsvSource({
            "SUCCESS,PAID", "completed,PAID", "PAID,PAID", " succeeded ,PAID",
            "FAILED,FAILED", "CANCELLED,FAILED", "expired,FAILED",
            "PENDING,PENDING", "PROCESSING,PENDING", "'',PENDING"
    })
    void normalizesProviderStatuses(String raw, Status expected) {
        assertEquals(expected, KernelPaymentGatewayClient.normalize(raw));
    }

    @Test
    void mapsOrderPayload() {
        var data = JsonNodeFactory.instance.objectNode()
                .put("id", "ord-1").put("status", "SUCCESS").put("redirectUrl", "https://pay/1");
        var order = KernelPaymentGatewayClient.toOrder(data);
        assertEquals("ord-1", order.id());
        assertEquals(Status.PAID, order.status());
        assertEquals("https://pay/1", order.redirectUrl());
    }

    @Test
    void emptyPayloadStaysPending() {
        var order = KernelPaymentGatewayClient.toOrder(null);
        assertNull(order.id());
        assertEquals(Status.PENDING, order.status());
    }
}
