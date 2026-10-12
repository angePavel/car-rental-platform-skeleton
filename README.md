# car-rental-platform

Plateforme de location de voitures entre particuliers.

**Stack** : Java 21 · Spring Boot 4.1 · Spring Modulith 2.1 · PostgreSQL 15 · Kafka · Stripe · Flyway · Maven · Docker

## Démarrage rapide

Prérequis : JDK 21, Docker, et un compte Stripe (gratuit) pour ses **clés de test**.
Maven n'a pas besoin d'être installé (Maven Wrapper fourni).

```bash
# Secrets : copiez .env.example en .env et renseignez vos clés Stripe de TEST (.env n'est jamais commité)
cp .env.example .env

# Infra seule (PostgreSQL + Kafka), puis l'appli depuis l'IDE ou en ligne de commande
docker compose up -d postgres kafka
./mvnw spring-boot:run          # Windows : .\mvnw.cmd spring-boot:run

# Ou tout dans Docker, appli comprise
docker compose up -d --build
```

L'API écoute sur `http://localhost:8080` ; santé : `GET /actuator/health`.
Sans `STRIPE_SECRET_KEY` / `STRIPE_WEBHOOK_SECRET`, l'application refuse de démarrer et indique la variable manquante.

## Tests

| Commande | Contenu | Prérequis |
|---|---|---|
| `./mvnw test` | Tests unitaires (services avec faux adaptateurs) + `ModularityTest` | — |
| `./mvnw verify` | Tout, y compris les tests d'intégration `*IT` | Docker (Testcontainers) |

Aucun test n'appelle Stripe : un faux prestataire (`FakePaymentProvider`) le simule, et les tests d'intégration
envoient des webhooks **signés avec l'algorithme de Stripe** sur le vrai endpoint.

Les tests d'intégration démarrent un vrai PostgreSQL via Testcontainers, **une seule fois** pour toute la suite
(pattern *singleton container*, voir `AbstractIntegrationTest`).

`ModularityTest` échoue si une dépendance interdite entre modules est introduite, et génère la
documentation d'architecture (diagrammes) dans `target/spring-modulith-docs`.

## Modules applicatifs (Spring Modulith)

| Module         | Rôle                                                              | Dépendances autorisées |
|----------------|-------------------------------------------------------------------|------------------------|
| `shared`       | Noyau partagé : exceptions, pagination, gestion d'erreurs globale — module OPEN | — |
| `user`         | Comptes, profils, KYC                                             | `shared` |
| `vehicle`      | Annonces de véhicules, disponibilité, tarification                | `shared`, `user::api` |
| `booking`      | Réservations (cœur métier), orchestre le paiement                 | `shared`, `user::api`, `vehicle::api`, `payment::api`, `payment::events` |
| `payment`      | Paiement générique avec empreinte bancaire (Stripe)               | `shared` |
| `notification` | Notifications, réagit aux événements de `booking` et `payment`    | `shared`, `booking::events`, `payment::events` |

`payment` est **générique** : il paie une « référence » opaque et ne connaît pas les réservations.
`booking` l'appelle (`payment::api`) et suit son évolution (`payment::events`) ; `notification` écoute les deux.
Les événements sont traités par `@ApplicationModuleListener` (asynchrone, après commit, avec outbox Spring Modulith).

### Règles sur les dépendances (vérifiées par `ModularityTest`)

- Un module ne dépend que de ce qu'il déclare dans `allowedDependencies` (son `package-info.java`).
- Vers un autre module, on déclare une **named interface** (`"user::api"`), jamais le module entier (`"user"`).
  Seuls les modules OPEN (`shared`) font exception.
- Une dépendance déclarée mais plus utilisée fait échouer le build : la liste reflète toujours le code réel.
- Le modèle `User` n'est pas exposé (il contient le hash du mot de passe) : les autres modules
  interrogent user par des questions précises (`canRent`, `canOwn`).

## Structure type d'un module (architecture hexagonale)

```
booking/
├── domain/                     # Modèle, règles métier, événements, exceptions (0 dépendance Spring)
├── application/
│   ├── port/in/                # Cas d'usage exposés (interfaces, ex: CreateBookingUseCase)
│   ├── port/out/               # Ports vers l'extérieur (interfaces, ex: BookingRepositoryPort)
│   └── service/                # Implémentation des cas d'usage (orchestration du domaine)
└── adapter/
    ├── in/web/                 # Contrôleurs REST + handler d'exceptions du module
    ├── in/event/               # Listeners d'événements d'autres modules
    ├── out/persistence/        # Implémentation JPA des ports out
    └── out/external/           # Appels vers les autres modules (via leur API publique)
```

## Conventions de l'API

### Pagination

Les listes complètes (`GET /api/users`, `/api/vehicles`, `/api/bookings`, `/api/payments`) sont paginées :
`?page=0&size=20` (taille max 100).

```json
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 42, "totalPages": 3 }
```

Les listes filtrées (`?ownerId=`, `?city=`, `?renterId=`, `?vehicleId=`) renvoient un tableau.

### Erreurs

Toutes les erreurs suivent le format [ProblemDetail (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457) :

```json
{ "type": "https://api.carrental.com/errors/invalid-booking-state", "title": "…", "status": 409, "detail": "…" }
```

| Code | Signification | Exemples |
|---|---|---|
| 400 | Requête invalide | validation, JSON illisible, UUID mal formé, pagination hors limites, dates incohérentes |
| 404 | Ressource introuvable | utilisateur, véhicule, réservation, paiement |
| 409 | Conflit avec l'état actuel | email / plaque déjà utilisés, créneau déjà réservé, action impossible dans le statut actuel, modification concurrente |
| 422 | Règle métier non respectée | locataire non vérifié, `clientRequestId` réutilisé pour une autre réservation |
| 500 | Erreur interne | le détail n'est jamais renvoyé, uniquement journalisé |

### Idempotence des réservations

`POST /api/bookings` exige un `clientRequestId` (UUID généré par le client). Rejouer la même requête
renvoie la réservation déjà créée ; réutiliser le même `clientRequestId` pour une demande différente → 422.

### Concurrence

Les vérifications du service (email unique, créneau libre…) sont doublées par des contraintes PostgreSQL.
Si deux requêtes simultanées passent toutes deux la vérification, la base tranche et l'adapter de persistance
traduit la violation en l'erreur métier habituelle (409), jamais en 500.

## Paiement (Stripe, empreinte puis débit)

```
POST /api/bookings ─▶ AWAITING_PAYMENT + paymentUrl (page Stripe, 1 h pour payer, créneau tenu)
  client paie ─▶ webhook signé ─▶ empreinte posée ─▶ PENDING (le propriétaire a 48 h)
  PATCH /confirm ─▶ débit réel ─▶ CONFIRMED
  PATCH /cancel  ─▶ page fermée / empreinte libérée / remboursement intégral, selon l'étape
  délais dépassés ─▶ annulation automatique (webhook d'expiration, tâche planifiée)
```

- **Aucune donnée de carte** ne transite par l'application : le client paie sur la page hébergée par Stripe.
- **Webhook** `POST /api/payments/webhooks/stripe` : signature HMAC vérifiée sur le corps brut (tolérance 5 min,
  anti-rejeu), événement dédoublonné, traitement asynchrone. Le webhook n'est qu'un **signal** : l'application relit
  l'objet chez Stripe avant d'agir (robuste aux doublons, au désordre et aux retards).
- **Réconciliation** toutes les 5 min des paiements restés en attente (webhook perdu).
- **Idempotence** : chaque appel à Stripe porte une clé fixe (`open:`, `capture:`, `refund:` + référence) → jamais
  de double débit ni de double remboursement.
- **Politique de remboursement** : intégrale (`FullRefundPolicy`), remplaçable dans `BookingConfiguration`.
- Délais réglables dans `application.yml` (`booking.payment-window`, `booking.owner-confirmation-window`).

### Tester le paiement de bout en bout (mode test Stripe)

```bash
# 1. Relayer les webhooks Stripe vers l'application (affiche le secret whsec_… à mettre dans .env)
stripe listen --forward-to localhost:8080/api/payments/webhooks/stripe

# 2. Démarrer l'application, créer une réservation, puis ouvrir le "paymentUrl" renvoyé
#    Carte de test : 4242 4242 4242 4242, date future, CVC quelconque
```

Le statut passe à `PENDING` dès le webhook reçu ; `PATCH /api/bookings/{id}/confirm` débite le paiement
(visible dans le dashboard Stripe, onglet *Paiements*).

## Pistes suivantes

- Authentification et contrôle d'accès (ex. seul le propriétaire confirme une réservation) — aucun endpoint n'est protégé pour l'instant.
- Reversement aux propriétaires (Stripe Connect) et barème de remboursement selon le délai.
- Étendre l'horloge injectée (`Clock`, déjà utilisée par booking et payment) aux modules qui lisent encore l'heure système.
