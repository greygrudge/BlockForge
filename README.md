<div align="center">

<img src="app/src/main/res/drawable/ic_launcher_logo.png" alt="BlockForge Logo" width="128" height="128" />

# BlockForge

**100% Open-Source Minecraft Server Manager for Android, Linux, macOS, Windows & Docker**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-F59E0B.svg?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B%20(Rootless)-34D399.svg?style=for-the-badge&logo=android&logoColor=white)](#android)
[![Linux](https://img.shields.io/badge/Linux-Desktop%20%26%20Web--Only-FBBF24.svg?style=for-the-badge&logo=linux&logoColor=black)](#linux-desktop--web-only-mode)
[![macOS & Windows](https://img.shields.io/badge/macOS%20%26%20Windows-Desktop%20%26%20Web--Only-64748B.svg?style=for-the-badge)](#macos--windows)
[![Docker](https://img.shields.io/badge/Docker-amd64%20%7C%20arm64-2496ED.svg?style=for-the-badge&logo=docker&logoColor=white)](#docker)

[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Download-F59E0B?style=for-the-badge&logo=github&logoColor=white)](https://github.com/greygrudge/BlockForge/releases/latest)

</div>

---

## What is BlockForge?

**BlockForge** is a free, GPL-3.0 open-source Minecraft server manager with zero proprietary cloud dependencies, zero subscriptions, and zero ads. It lets you download, configure, run, and manage **Java Edition, Bedrock, Modded, and Proxy servers** natively across **Android (100% rootless)**, **Linux**, **macOS**, **Windows**, and **Docker**.

- **11 Server & Proxy Engines**: Paper, Purpur, Folia, Fabric, NeoForge, Forge, Mojang Vanilla, Bedrock Cross-Play (Paper + GeyserMC), Bedrock Dedicated Server, Velocity, and BungeeCord.
- **Zero-Config Java & Modpacks**: Automatic isolated Adoptium OpenJDK (8, 17, 21, 25) provisioning, Modrinth browser, and `.mrpack` importer with automatic client-only mod filtering.
- **Self-Hosted Networking & Automation**: Built-in UPnP/NAT-PMP, `bore.pub`, custom Bore relays, `Playit.gg`, Cron scheduled backups/restarts, Idle Sleep + Auto-Wake on Ping, Discord webhook alerts, and WebDAV/Nextcloud + Android SAF backup sync.
- **Unified GUI & Web Remote Admin**: Material Design 3 (**Slate & Molten Amber**) interface with dark/light themes, live ANSI/SSE console, crash analyzer with quick-fixes, Squaremap live map, and multi-user RBAC Web Admin on port `8080`.
- **Smooth Migration**: Desktop hosts automatically copy existing user data (worlds, configs, users) from legacy `MineServe` directories on first launch without touching the original folder or copying old cloud credentials.

> Looking for full feature walkthroughs, CLI flags, RBAC permissions, or source build instructions? Read the **[User Guide](USER_GUIDE.md)**.

## Screenshot

<p align="center">
  <img src="docs/screenshots/webui.png" width="90%" alt="BlockForge Web Admin (Web-Only Mode)" />
</p>

---

## Quick Start & Installation

### Android

- Download `BlockForge-<version>-release.apk` from [GitHub Releases](https://github.com/greygrudge/BlockForge/releases/latest) (zero root required; `arm64-v8a`, `armeabi-v7a`, and `x86_64`).
- Launch BlockForge to complete first-run PRoot + OpenJDK 21 setup (or import a local Ubuntu Base `.tar.gz` rootfs), tap **+ Create Server**, and press **Start**.

### Linux (Desktop & Web-Only Mode)

Run the installer script from this repository:

```bash
# Desktop GUI + CLI
curl -fsSL https://raw.githubusercontent.com/greygrudge/BlockForge/main/packaging/linux/install.sh | bash

# Web-Only Mode systemd service (Web Admin on port 8080)
curl -fsSL https://raw.githubusercontent.com/greygrudge/BlockForge/main/packaging/linux/install.sh | bash -s -- --headless
```

Or download `.deb`, `.rpm`, `.AppImage`, or portable `.tar.gz` archives directly from [GitHub Releases](https://github.com/greygrudge/BlockForge/releases/latest).

### Docker

```bash
docker run -d --name blockforge \
  -p 8080:8080 -p 8081:8081 -p 25565:25565/tcp -p 25565:25565/udp -p 19132:19132/udp \
  -v blockforge-data:/data \
  ghcr.io/greygrudge/blockforge:latest
```

Retrieve the generated `admin` password from `docker logs blockforge` and open `http://localhost:8080`. A ready-to-use [docker-compose.yml](docker-compose.yml) is included in the repository.

### macOS & Windows

- **macOS (Apple Silicon & Intel):** Download `BlockForge-<version>-macos-arm64.dmg` or `BlockForge-<version>-macos-x64.dmg` from [GitHub Releases](https://github.com/greygrudge/BlockForge/releases/latest).
- **Windows (`x64`):** Download `BlockForge-<version>-windows-x64.msi`, `.exe`, or portable `.zip` from [GitHub Releases](https://github.com/greygrudge/BlockForge/releases/latest).

---

## Building & Testing Locally

```bash
# Core, Design System, and Desktop tests (no Android SDK needed)
./gradlew :core:test :designsystem:desktopTest :desktop:test -PexcludeAndroid=true

# Android Kotlin compilation & unit tests
./gradlew :app:compileDebugKotlin :app:testDebugUnitTest

# Build runnable desktop / Web-Only distribution
./gradlew :desktop:installDist -PexcludeAndroid=true
./desktop/build/install/desktop/bin/blockforge --headless --port 8080
```

## Documentation & Governance

- **[User Guide](USER_GUIDE.md)** - Setup, 6-tab workspace, CLI flags, networking, and backups.
- **[Roadmap](ROADMAP.md)** - Shipped v1.0.0 scope and planned v1.1+ features.
- **[Changelog](CHANGELOG.md)** - Release notes and upstream lineage.
- **[Contributing](CONTRIBUTING.md)**, **[Code of Conduct](CODE_OF_CONDUCT.md)**, **[Security Policy](SECURITY.md)**, **[AI Policy](AI.md)**.
- **[NOTICE](NOTICE)** & **[LICENSE](LICENSE)** - GPL-3.0 license and upstream attribution.

## Upstream Attribution

BlockForge is a GPL-3.0 fork of [MineServe](https://github.com/devwithzachary/MineServe) by Zachary Powell (`devwithzachary`). See [NOTICE](NOTICE) for full upstream and third-party open-source credits.

## Privacy

BlockForge does not collect telemetry, analytics, or account data. All server files, logs, and credentials stay on your own device or self-hosted WebDAV server. External network requests are made only to services you explicitly use (Minecraft server JAR APIs, Adoptium OpenJDK, Modrinth, optional GitHub release checks, optional Bore/Playit.gg tunnels, optional Discord webhooks, or your own WebDAV host).
