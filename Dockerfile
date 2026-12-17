FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /build

COPY . .

RUN chmod +x gradlew && ./gradlew :personal-finance:installDist --no-daemon --info

FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

RUN apk upgrade --no-cache \
    && addgroup -S appgroup -g 10001 \
    && adduser -S appuser -u 10001 -G appgroup \
    && mkdir -p /app/data \
    && chown -R appuser:appgroup /app

COPY --from=builder --chown=appuser:appgroup /build/personal-finance/build/install/personal-finance/ ./

USER 10001:10001

ENV PORT=8080 \
    DATA_DIR=/app/data

EXPOSE 8080

ENTRYPOINT ["bin/personal-finance", "--server"]
