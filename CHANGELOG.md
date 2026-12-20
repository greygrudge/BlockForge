# Changelog

All notable changes to **BlockForge** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and Semantic Versioning.

## [1.0.0] - 2026-12-20

### Added
- Rebranded the project to **BlockForge** under package/application/bundle ID `io.github.greygrudge.blockforge` with version reset to `v1.0.0` (`versionCode = 1`).
- Bespoke BlockForge isometric slate-and-amber anvil logo and icons across Android (launcher, round, adaptive foreground, monochrome, notification), desktop (`.icns`, `.ico`, 512px PNG), and Web Admin (`/logo.png`).
- **Slate & Molten Amber** Material Design 3 palette across Compose (`BlockForgeColors.kt`) and Web Admin (`blockforge-m3-tokens.css`), retaining emerald indicators for live/online status.
- One-time non-destructive desktop data migration (`DesktopDataPaths.migrateLegacyMineServeDataIfNeeded`) that copies worlds, server configs, users, and macros from legacy `MineServe` directories on Linux, macOS, and Windows while excluding old cloud credentials.
- Complete open-source governance kit: `NOTICE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, GitHub issue/PR templates, and refreshed `README.md`, `USER_GUIDE.md`, `ROADMAP.md`, and `AI.md`.
- Unit tests verifying Web Admin BlockForge branding, legacy `MineServe` migration, and `MINESERVE_CLOUD` JSON deserialization fallback.

### Changed
- Pointed GitHub repository links, update checker, Docker Compose (`ghcr.io/greygrudge/blockforge:latest`), Dockerfile, Linux packaging (`packaging/linux/blockforge.*`), and release workflows to `greygrudge/BlockForge`.
- Enabled `coerceInputValues = true` in `ServerRepository` and `DesktopServerRepository` so old server configs containing removed tunnel providers fall back cleanly to `BORE`.
- Preserved full GPL-3.0 upstream attribution to MineServe (`devwithzachary`) and all third-party libraries in `NOTICE` and in-app Credits.
- Updated `WebDavClient` to use `toRequestBody` and skip `.` / `..` remote path segments; capped desktop player avatar downloads at 2 MB; sanitized `Content-Disposition` headers against quotes and CRLF characters.
- Cleaned up Kotlin/Java deprecation warnings in `:core` and `:desktop` (`URL(String)` -> `URI(String).toURL()`, `AutoMirrored` icons, `rememberTooltipPositionProvider`).

### Removed
- Proprietary closed-source cloud backend (`api.mineserve.app`, `play.mineserve.app`, `panel.mineserve.app`, `cloud.mineserve.app`), cloud modals/screens, and `CloudUdpTunnelClient`.
- Google Play Billing dependencies, `playStoreBuild` / `IS_PLAY_STORE` flavors, and upstream supporter lists, Patreon, Buy Me a Coffee, Discord invite, and `.github/FUNDING.yml` links.
- Unused upstream store/publisher tooling (`fastlane/`, `com.devwithzachary.mineserve.yml`, `packaging/linux/aur/`, `scripts/publish_{apt_rpm_repos,aur,winget}.sh`, and corresponding release workflow jobs).

---

## Upstream Lineage

BlockForge `v1.0.0` was forked from **MineServe `v2.0.2`** (GPL-3.0), originally authored by Zachary Powell (`devwithzachary`). See [NOTICE](NOTICE) and the [upstream repository](https://github.com/devwithzachary/MineServe) for pre-fork history.
