package com.drissman.fake;

import com.drissman.domain.entity.Invoice;
import com.drissman.domain.port.SchoolPayout;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

/** Reversement en mémoire : retient les factures pour lesquelles il a été déclenché. */
public class RecordingSchoolPayout implements SchoolPayout {

    public final List<Invoice> paidOut = new ArrayList<>();

    @Override
    public Mono<Void> onInvoicePaid(Invoice invoice) {
        paidOut.add(invoice);
        return Mono.empty();
    }
}
