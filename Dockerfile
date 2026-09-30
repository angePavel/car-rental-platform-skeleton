# --- Étape 1 : Construction de l'application avec Maven et Java 21 ---
FROM maven:3.9.6-eclipse-temurin-21 AS build

# Définir le répertoire de travail
WORKDIR /app

# Copier le fichier pom.xml et télécharger les dépendances
COPY pom.xml .
RUN mvn dependency:go-offline

# Copier le code source
COPY src ./src

# Compiler l'application
RUN mvn clean package -DskipTests

# --- Étape 2 : Image finale légère avec Java 21 ---
FROM eclipse-temurin:21-jdk-slim

# Définir le répertoire de travail
WORKDIR /app

# Copier le JAR généré depuis l'étape de construction
COPY --from=build /app/target/*.jar app.jar

# Exposer le port de l'application
EXPOSE 8080

# Définir les variables d'environnement par défaut
ENV DB_HOST=localhost \
    DB_PORT=5432 \
    DB_NAME=carrental \
    DB_USER=carrental \
    DB_PASSWORD=carrental \
    KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Lancer l'application avec des arguments JVM optimisés pour Java 21
ENTRYPOINT ["java", "-jar", "-XX:+UseZGC", "-Xms256m", "-Xmx512m", "app.jar"]"top", "-b"]