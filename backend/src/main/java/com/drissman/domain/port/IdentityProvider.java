package com.drissman.domain.port;

import com.drissman.domain.entity.User;
import reactor.core.publisher.Mono;

/**
 * Fournisseur d'identité externe (Yowyob One ID / Kernel).
 *
 * <p>Forme transitoire : synchronise un compte local avec son compte côté
 * fournisseur. Le lot L3 (SSO) remplace ce contrat par l'échange du code
 * d'autorisation, le rafraîchissement et la déconnexion.
 */
public interface IdentityProvider {

    /**
     * Synchronise le compte. Échoue avec un message contenant
     * {@code EMAIL_VERIFICATION_REQUIRED} si le fournisseur exige la
     * vérification de l'email ; toute autre erreur est best-effort pour l'appelant.
     */
    Mono<Void> synchronize(User user);
}
