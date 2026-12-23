# syntax=docker/dockerfile:1
# Stage 1: Build BlockForge Linux Engine & Web Admin
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk AS builder
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY core ./core
COPY designsystem ./designsystem
COPY desktop ./desktop
COPY app/build.gradle.kts ./app/build.gradle.kts

RUN --mount=type=cache,target=/root/.gradle \
    chmod +x ./gradlew && ./gradlew :desktop:installDist -PexcludeAndroid=true --no-daemon

# Stage 2: Lightweight Production Web-Only Container
FROM eclipse-temurin:21-jre
LABEL org.opencontainers.image.title="BlockForge" \
      org.opencontainers.image.description="Open-Source Cross-Platform Minecraft Java, Modded, Proxy & Bedrock Server Manager" \
      org.opencontainers.image.url="https://github.com/greygrudge/BlockForge" \
      org.opencontainers.image.source="https://github.com/greygrudge/BlockForge" \
      org.opencontainers.image.licenses="GPL-3.0"

RUN apt-get update && apt-get install -y --no-install-recommends \
    ca-certificates \
    curl \
    iproute2 \
    procps \
    && rm -rf /var/lib/apt/lists/*

COPY --from=builder /workspace/desktop/build/install/desktop /opt/blockforge
RUN ln -sf /opt/blockforge/bin/blockforge /usr/local/bin/blockforge && \
    mkdir -p /data

VOLUME ["/data"]

# 8080: BlockForge Web Remote Admin UI
# 8081: Squaremap Live Web Map
# 25565: Minecraft Java Edition (TCP/UDP)
# 19132: Minecraft Bedrock Edition (UDP)
EXPOSE 8080/tcp 8081/tcp 25565/tcp 25565/udp 19132/udp

HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/ >/dev/null || exit 1

ENTRYPOINT ["/opt/blockforge/bin/blockforge"]
CMD ["--headless", "--bind", "0.0.0.0", "--port", "8080", "--data-dir", "/data"]
