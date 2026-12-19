package com.drissman.domain.port;

import com.drissman.domain.entity.Invoice;
import reactor.core.publisher.Mono;

/**
 * Reversement à l'école de l'argent encaissé pour une de ses inscriptions.
 *
 * <p>Le mode de reversement (séquestre Kernel avec parts, transfert direct vers
 * le wallet de l'agence…) n'est PAS encore décidé (feuille de route, section 0).
 * Seule implémentation actuelle : reversement manuel, hors plateforme.
 */
public interface SchoolPayout {

    /** Appelé une fois, quand la facture passe à PAID. */
    Mono<Void> onInvoicePaid(Invoice invoice);
}
