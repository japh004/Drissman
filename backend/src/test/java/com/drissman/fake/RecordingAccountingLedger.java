package com.drissman.fake;

import com.drissman.domain.entity.Invoice;
import com.drissman.domain.port.AccountingLedger;

import java.util.ArrayList;
import java.util.List;

/** Comptabilité en mémoire : retient les factures déclarées payées. */
public class RecordingAccountingLedger implements AccountingLedger {

    public final List<Invoice> recorded = new ArrayList<>();

    @Override
    public void recordPaidInvoice(Invoice invoice) {
        recorded.add(invoice);
    }
}
