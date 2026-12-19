# Drissman — demande aux administrateurs de la plateforme Yowyob

*Préparée le 19/12/2026. À envoyer par le lead. Cocher chaque point quand la réponse ou l'action est obtenue.*

Drissman (marketplace d'auto-écoles, `https://drisman.yowyob.com`) se redéploie sur une base neuve et délègue au Kernel l'identité, les organisations, le paiement et les services transverses. Modèle retenu :

- **Connexion et création de compte** uniquement via **Yowyob One ID** (OIDC, code d'autorisation + PKCE, `prompt=create` pour l'inscription).
- **Une auto-école = l'organisation Kernel de son gérant**, qui doit être un *business actor* certifié. **Chaque emplacement de l'école = une agence** de cette organisation.
- Paiement des candidats via la passerelle de paiement Kernel (MyCoolPay, Stripe).

## 1. Application cliente et sécurité

- [ ] Créer une **ClientApplication dédiée à Drissman** (backend), et nous indiquer le **tenant** sur lequel elle vit.
- [ ] Autoriser ces services : `AUTH`, `ORGANIZATION`, `ACTOR`, `PAYMENT`, `ACCOUNTING`, `BILLING`, `FILE`, `KYC`, `NOTIFICATION`, `HRM`, `SEARCH`. Nous indiquer le `serviceCode` à envoyer dans les ordres de paiement.
- [ ] **Révoquer la ClientApplication `prod-platform-backend`** ou au moins sa clé actuelle : elle a fuité (versionnée dans un dépôt).
- [ ] Nous transmettre le `clientId` et la clé par un canal privé (pas par messagerie de groupe).

## 2. SSO Yowyob One ID

- [ ] Déclarer les **adresses de retour** de la ClientApplication (`PUT /api/client-applications/{id}/redirect-uris`) :
  - `https://drisman.yowyob.com/auth/callback` (production)
  - l'adresse de préprod (à fixer ensemble)
  - `http://localhost:3000/auth/callback` (développement)
- [ ] **Application mobile** (React Native / Expo) : un schéma propre (`drissman://auth/callback`) est-il accepté comme adresse de retour ? Sinon, quelle solution recommandez-vous (lien https d'application, page de relais) ?
- [ ] **Dans quel espace (tenant) est créé un candidat** qui s'inscrit via `prompt=create` depuis Drissman ? Doit-on passer un code d'organisation ou de contexte ?
- [ ] Confirmer que `https://auth.yowyob.com` et `https://kernel-core.yowyob.com` sont bien la **production**, et que l'émetteur des jetons restera `kernel-core`.
- [ ] Confirmer que le **fournisseur d'email** (et de SMS si l'OTP téléphone est utilisé) est actif en production : sans lui, aucun nouvel inscrit ne peut vérifier son compte.

## 3. Écoles = organisations, emplacements = agences

- [ ] Parcours pour qu'un gérant devienne **business actor certifié** : étapes, pièces demandées, qui valide, délai.
- [ ] Qui **approuve les organisations** des écoles (KSM) ? Drissman peut-il lire le statut (`/api/actors/me`, `/api/organizations/my`) pour bloquer la publication tant que l'école n'est pas approuvée ?
- [ ] Quels **services chaque organisation d'école doit souscrire** (agences, fichiers, paiement…) et **qui les paie** ? Drissman peut-il les souscrire pour le compte de l'école ?
- [ ] La ClientApplication Drissman peut-elle **créer et modifier les agences** d'une organisation d'école avec le jeton du gérant ?
- [ ] Les moniteurs : invitation comme employés de l'organisation (`/api/employees/invite`) — est-ce le bon parcours pour qu'ils se connectent en SSO avec le bon `organizationId` / `agencyId` ?

## 4. Paiement

- [ ] **Marchand MyCoolPay** actif en production (MTN Mobile Money, Orange Money) et **compte Stripe** pour la carte, branchés sur la passerelle Kernel.
- [ ] **Notification de paiement** vers notre `callbackUrl` (`https://drisman.yowyob.com/drissman-api/api/payments/webhook`) : format du corps, et comment l'authentifier (signature, en-tête, IP) ? L'OpenAPI ne le décrit pas.
- [ ] Faut-il déclarer ou autoriser l'adresse de callback quelque part ?
- [ ] *(Pour plus tard, reversement aux écoles)* : principe des wallets d'agence, du séquestre avec parts et des reversements vers les numéros des écoles. Pas d'action demandée maintenant, juste un contact.

## 5. Environnement de test

- [ ] Accès à un **environnement de test** (`auth-dev.yowyob.com`, `kernel-core-dev.yowyob.com`) avec une ClientApplication de test et ses adresses de retour (`http://localhost:3000/auth/callback`).
- [ ] **Numéros Mobile Money et carte de test** pour valider les paiements de bout en bout.
