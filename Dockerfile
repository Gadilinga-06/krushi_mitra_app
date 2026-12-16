# ============================================================================
# Krushi Mitra - Multi-stage Production Dockerfile (Java 25 + Render)
# ============================================================================
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
RUN ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system -g 10001 appgroup && useradd --system -u 10001 --gid appgroup appuser \
    && mkdir -p /app/uploads && chown -R appuser:appgroup /app && chmod 750 /app/uploads

COPY --from=build --chown=appuser:appgroup /app/target/*.jar /app/app.jar

USER appuser

ENV SPRING_PROFILES_ACTIVE=prod
ENV UPLOAD_DIR=/app/uploads
ENV PORT=8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
