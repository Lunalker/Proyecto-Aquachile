# ==============================================================================
# ETAPA 1: Compilación y ejecución de pruebas automatizadas (Java 21 + Maven)
# ==============================================================================
FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -B -DskipTests

# ==============================================================================
# ETAPA 2: Imagen ligera de ejecución (JRE 21)
# ==============================================================================
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

RUN groupadd --system --gid 1001 aquachile \
    && useradd --system --uid 1001 --gid aquachile --home-dir /app aquachile \
    && mkdir -p /app/storage-cv \
    && chown -R aquachile:aquachile /app

COPY --from=builder --chown=aquachile:aquachile /build/target/*.jar /app/app.jar

USER aquachile

ENV PORT=8080
ENV AQUACHILE_STORAGE_DIR=/app/storage-cv
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT} -jar /app/app.jar"]

RUN mvn clean package -DskipTests