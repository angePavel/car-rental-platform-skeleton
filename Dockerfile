# syntax=docker/dockerfile:1

# --- Étape 1 : Construction de l'application avec Maven et Java 21 ---
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copier le pom.xml seul d'abord : la couche des dépendances reste en cache
# tant que le pom ne change pas (le code change bien plus souvent).
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# --- Étape 2 : Image d'exécution (JRE seul, pas de JDK ni de Maven) ---
FROM eclipse-temurin:21-jre

WORKDIR /app

# Ne jamais faire tourner l'application en root dans le conteneur
RUN groupadd --system app && useradd --system --gid app --no-create-home app
USER app

COPY --from=build --chown=app:app /app/target/*.jar app.jar

EXPOSE 8080

# Configuration fournie au runtime (docker-compose, orchestrateur…).
# ⚠️ Aucun mot de passe ici : une valeur dans l'image est lisible par quiconque a l'image.
ENV DB_HOST=postgres \
    DB_PORT=5432 \
    DB_NAME=carrental \
    KAFKA_BOOTSTRAP_SERVERS=kafka:9092

# MaxRAMPercentage : la heap s'adapte à la limite mémoire du conteneur
# (au lieu d'un -Xmx fixe qui ignore cette limite).
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
