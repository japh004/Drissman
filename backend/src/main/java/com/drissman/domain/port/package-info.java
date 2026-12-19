/**
 * Ports de l'application (architecture hexagonale).
 *
 * <p>Les services métier ({@code com.drissman.service}) ne dépendent QUE de ces
 * interfaces, jamais d'un client technique. Les implémentations (adaptateurs)
 * vivent ailleurs :
 * <ul>
 *   <li>{@code com.drissman.kernel} : adaptateurs vers le Kernel Yowyob ;</li>
 *   <li>{@code com.drissman.adapter.local} : adaptateurs locaux (sans Kernel).</li>
 * </ul>
 * Un test d'architecture ({@code ArchitectureRulesTest}) vérifie que les services
 * n'importent pas {@code com.drissman.kernel}.
 *
 * <p>Ports prévus par la feuille de route mais pas encore créés, faute
 * d'implémentation réelle à brancher : annuaire des organisations et des sites
 * (lot L4, Modèle B), notifications et index de recherche (lot L6). Le port
 * d'identité sera remodelé par le SSO (lot L3).
 */
package com.drissman.domain.port;
