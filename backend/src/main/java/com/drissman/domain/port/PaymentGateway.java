package com.drissman.domain.port;

import reactor.core.publisher.Mono;

/**
 * Passerelle d'encaissement (Kernel : MyCoolPay pour le Mobile Money, Stripe
 * pour la carte). Le statut renvoyé est déjà normalisé : l'appelant n'interprète
 * jamais les libellés propres au prestataire.
 */
public interface PaymentGateway {

    /** Canal de paiement demandé au prestataire. */
    enum Channel { MOBILE_MONEY, CARD }

    /** Statut normalisé d'un ordre de paiement. */
    enum Status { PENDING, PAID, FAILED }

    /**
     * Demande d'encaissement.
     *
     * @param reference      référence de la facture, sert aussi de clé d'idempotence
     * @param amount         montant en XAF (entier)
     * @param payerReference téléphone Mobile Money ou référence payeur, peut être null
     */
    record OrderRequest(String reference, long amount, Channel channel, String payerReference,
                        String description) {
    }

    /**
     * Ordre côté prestataire.
     *
     * @param id          identifiant de l'ordre chez la passerelle (stocké en providerReference)
     * @param redirectUrl page de paiement (carte), null pour le Mobile Money
     */
    record Order(String id, Status status, String redirectUrl) {
    }

    Mono<Order> createOrder(OrderRequest request);

    /** Relit l'ordre auprès de la passerelle : seule source de vérité du statut. */
    Mono<Order> getOrder(String orderId);
}
