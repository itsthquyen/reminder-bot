# ---- Bước 1: build ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY frontend/package.json frontend/package-lock.json ./frontend/
COPY frontend/index.html frontend/vite.config.ts frontend/tsconfig.json ./frontend/
COPY frontend/src ./frontend/src
COPY frontend/public ./frontend/public
COPY src ./src
RUN mvn -q -B -DskipTests package

# Chuẩn bị bộ đọc ảnh và nhận giọng nói khi build để không tải mô hình lúc nhận tin.
FROM node:22-bookworm AS media
WORKDIR /media
COPY media-runtime/package.json media-runtime/package-lock.json ./
RUN npm ci --omit=dev --no-audit --no-fund
COPY media-runtime/read.mjs media-runtime/download.mjs ./
RUN node download.mjs

# ---- Bước 2: chạy ----
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --create-home app && mkdir -p /app/data && chown -R app /app
COPY --from=media /usr/local/bin/node /usr/local/bin/node
COPY --from=media --chown=app:app /media /app/media-runtime
USER app
COPY --from=build /app/target/reminder-bot-*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=UTC" \
    SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
