package com.drissman.domain.port;

import com.drissman.domain.entity.Invoice;

/**
 * Comptabilité externe (Kernel accounting/cashier). Best-effort : n'échoue
 * jamais et ne bloque jamais le flux métier, la facture Drissman reste la
 * source de vérité.
 */
public interface AccountingLedger {

    /** Enregistre l'encaissement d'une facture PAID, en arrière-plan. */
    void recordPaidInvoice(Invoice invoice);
}
