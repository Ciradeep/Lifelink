# ---- Build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Dependencies first, in their own layer - a source-only change then doesn't
# force Maven to re-download the internet on every build.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src ./src
RUN ./mvnw -B clean package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre AS runtime

# curl is for the HEALTHCHECK below - the base JRE image doesn't ship it.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system lifelink && useradd --system --gid lifelink lifelink

WORKDIR /app
COPY --from=build /app/target/lifelink.jar app.jar
RUN chown -R lifelink:lifelink /app
USER lifelink

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
