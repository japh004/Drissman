package com.drissman.domain.port;

import com.drissman.domain.entity.School;
import com.drissman.domain.entity.User;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Dépôt et revue des pièces KYC auprès du Kernel (file-core + document-hub). */
public interface KycDocumentArchive {

    /** Références externes d'une pièce archivée. */
    record DocumentRef(UUID fileId, UUID documentLinkId) {
    }

    /**
     * Archive la pièce et la rattache à son sujet : la personne pour une pièce
     * personnelle ({@code subjectUserId} non null), sinon l'organisation de l'école.
     * Vide en best-effort si le Kernel est indisponible ou l'école non provisionnée.
     */
    Mono<DocumentRef> archiveAndAttach(User uploader, School school, byte[] bytes, String filename,
                                       String contentType, String category, boolean personal,
                                       UUID subjectUserId);

    /** Reporte une décision de revue (statut Kernel) sur la pièce rattachée. */
    Mono<Void> review(User reviewer, UUID documentLinkId, String reviewStatus, String notes);
}
