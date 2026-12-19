package com.drissman.fake;

import com.drissman.domain.port.PaymentGateway;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Passerelle de paiement en mémoire pour les tests : enregistre les ordres
 * créés et renvoie le statut qu'on lui a fixé, sans réseau ni Mockito.
 */
public class FakePaymentGateway implements PaymentGateway {

    public final List<OrderRequest> created = new ArrayList<>();
    private final Map<String, Order> orders = new HashMap<>();
    private int sequence = 0;
    private RuntimeException failure;

    /** Toute création ou lecture échouera avec cette erreur (passerelle en panne). */
    public FakePaymentGateway failWith(RuntimeException e) {
        this.failure = e;
        return this;
    }

    /** Fixe l'ordre renvoyé pour un identifiant donné. */
    public FakePaymentGateway withOrder(String id, Status status, String redirectUrl) {
        orders.put(id, new Order(id, status, redirectUrl));
        return this;
    }

    @Override
    public Mono<Order> createOrder(OrderRequest request) {
        if (failure != null) {
            return Mono.error(failure);
        }
        created.add(request);
        String id = "fake-order-" + (++sequence);
        Order order = new Order(id, Status.PENDING,
                request.channel() == Channel.CARD ? "https://pay.example/" + id : null);
        orders.put(id, order);
        return Mono.just(order);
    }

    @Override
    public Mono<Order> getOrder(String orderId) {
        if (failure != null) {
            return Mono.error(failure);
        }
        return Mono.justOrEmpty(orders.get(orderId));
    }
}
