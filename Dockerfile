# Image de l'API REST Garéo (mode --api : serveur seul, sans interface graphique).
# L'interface Swing ne tourne pas dans un conteneur : on la lance sur le PC avec « --gui ».
#
#   docker build -t gareo-api .
#   (ou, avec la base : docker compose -f src/docker-compose.yml up -d --build)

# ---------- 1. Compilation ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build

# Dépendances d'abord : cette couche reste en cache tant que pom.xml ne change pas
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Les tests d'intégration demandent une base PostgreSQL : ils se lancent à part (mvn test)
RUN mvn -B -q -DskipTests package \
 && cp target/Parking-1.0-SNAPSHOT.jar /build/gareo-api.jar

# ---------- 2. Exécution ----------
FROM eclipse-temurin:17-jre

# curl sert uniquement au contrôle de santé (GET /api/v1/sante)
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system gareo \
 && useradd --system --gid gareo --no-create-home gareo

WORKDIR /app
COPY --from=build /build/gareo-api.jar /app/gareo-api.jar
USER gareo

# Toute la configuration passe par des variables d'environnement (voir config.properties) :
# DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_MOT_DE_PASSE...
ENV APP_PORT=7070 \
    JAVA_OPTS="-Djava.awt.headless=true -XX:MaxRAMPercentage=75"
EXPOSE 7070

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=5 \
  CMD curl -fsS "http://localhost:${APP_PORT}/api/v1/sante" || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/gareo-api.jar --api"]
