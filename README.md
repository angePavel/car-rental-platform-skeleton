# car-rental-platform

Plateforme de location de voitures entre particuliers.

**Stack** : Java 21 · Spring Boot 4.1 · Maven · Spring Modulith 2.1 · PostgreSQL · Kafka · Docker

## Étape 1 — Squelette (cette étape)

- `pom.xml` avec toutes les dépendances nécessaires (web, JPA, Kafka, Modulith, tests, Testcontainers).
- Arborescence **hexagonale par module** (`domain` / `application/port/in|out` / `application/service` / `adapter/in` / `adapter/out`) pour chacun des modules métier.
- Un `package-info.java` par module, avec l'annotation `@ApplicationModule` qui déclare explicitement les dépendances autorisées entre modules (vérifiées automatiquement par `ModularityTests`).

## Modules applicatifs (Spring Modulith)

| Module         | Rôle                                                                 | Dépend de        |
|----------------|-----------------------------------------------------------------------|-------------------|
| `shared`       | Noyau partagé (types, exceptions, contrat d'événements) — module OPEN | —                 |
| `user`         | Comptes, profils, permis de conduire, KYC                             | `shared`          |
| `vehicle`      | Annonces de véhicules, disponibilité, tarification                    | `shared`, `user`  |
| `booking`      | Réservations (cœur métier), publication d'événements de domaine       | `shared`, `user`, `vehicle` |
| `payment`      | Encaissement / dépôt de garantie, réagit aux événements de `booking`  | `shared`, `user`  |
| `notification` | Envoi de notifications, réagit aux événements des autres modules      | `shared`          |

`payment` et `notification` ne dépendent **pas** de `booking` en compilation : ils réagissent à ses
événements de domaine via `@ApplicationModuleListener`, ce qui garde les modules faiblement couplés
(cohérent avec SOLID — *Dependency Inversion* — et prépare une éventuelle extraction en microservice).

## Structure type d'un module (architecture hexagonale)

```
booking/
├── domain/                     # Entités, Value Objects, règles métier pures (0 dépendance Spring)
├── application/
│   ├── port/in/                # Cas d'usage exposés (interfaces, ex: CreateBookingUseCase)
│   ├── port/out/                # Ports vers l'extérieur (interfaces, ex: BookingRepository)
│   └── service/                 # Implémentation des cas d'usage (orchestration du domaine)
└── adapter/
    ├── in/web/                  # Contrôleurs REST (adaptateur d'entrée)
    ├── out/persistence/         # Implémentation JPA des ports out (adaptateur de sortie)
    └── out/messaging/           # Publication Kafka (adaptateur de sortie)
```

## Vérifier l'architecture

```bash
mvn test -Dtest=ModularityTests
```

Ce test échoue si une dépendance interdite entre modules est introduite, et génère la
documentation d'architecture (diagrammes) dans `target/spring-modulith-docs`.

## Prochaines étapes

1. Docker Compose (PostgreSQL + Kafka + Kafka UI) + `Dockerfile` multi-stage.
2. Domaine du module `user` (entités, Value Objects, cas d'usage).
3. Domaine du module `vehicle`.
4. Domaine du module `booking` + événements de domaine.
5. Module `payment` (écoute d'événements).
6. Module `notification` (écoute d'événements, envoi email).
