# Сборка и запуск Kyz Uzatu одним контейнером (для Render и других хостингов)
# 1) фронтенд React -> dist
FROM node:20-alpine AS web
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY index.html vite.config.js ./
COPY public ./public
COPY src ./src
RUN npx vite build

# 2) backend Spring Boot -> kyz-uzatu.jar
FROM eclipse-temurin:21-jdk AS api
WORKDIR /app/backend
COPY backend/ ./
RUN chmod +x gradlew && ./gradlew bootJar --no-daemon -q

# 3) запуск: сервер отдаёт и сайт, и API
FROM eclipse-temurin:21-jre
WORKDIR /app/backend
COPY --from=api /app/backend/build/libs/kyz-uzatu.jar app.jar
COPY --from=web /app/dist /app/dist
ENV FRONTEND_DIR=/app/dist \
    UPLOADS_DIR=/app/backend/uploads \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
EXPOSE 4000
CMD ["java", "-jar", "app.jar"]
