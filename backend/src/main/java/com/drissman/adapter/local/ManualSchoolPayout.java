package com.drissman.adapter.local;

import com.drissman.domain.entity.Invoice;
import com.drissman.domain.port.SchoolPayout;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Reversement MANUEL aux écoles (mode par défaut tant que le reversement via le
 * Kernel n'est pas décidé) : l'argent reste sur le compte Drissman et l'équipe
 * reverse hors plateforme. On se contente de tracer chaque facture à reverser.
 */
@Component
@Slf4j
public class ManualSchoolPayout implements SchoolPayout {

    @Override
    public Mono<Void> onInvoicePaid(Invoice invoice) {
        log.info("PAYOUT_MANUEL school={} invoice={} amount={} XAF : reversement à effectuer hors plateforme",
                invoice.getSchoolId(), invoice.getPaymentReference(), invoice.getAmount());
        return Mono.empty();
    }
}
