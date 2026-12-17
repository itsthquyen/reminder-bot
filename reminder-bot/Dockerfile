# ---- Bước 1: build ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY frontend/package.json frontend/package-lock.json ./frontend/
COPY frontend/index.html frontend/vite.config.ts frontend/tsconfig.json ./frontend/
COPY frontend/src ./frontend/src
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- Bước 2: chạy ----
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --create-home app && mkdir -p /app/data && chown -R app /app
USER app
COPY --from=build /app/target/reminder-bot-*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=UTC" \
    SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
