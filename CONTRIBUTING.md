# Contributing to BlockForge

Thank you for helping improve **BlockForge**! BlockForge is a community-driven, GPL-3.0 open-source Minecraft server manager.

## Code of Conduct

All participants are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).

## Getting Started

### Prerequisites
- **JDK 21** (Temurin recommended)
- **Android SDK** (API 36) only if building or testing `:app`
- **Docker** (optional) for container builds or reproducible Linux release packaging

### Repository Layout
- `:core` - Shared Kotlin models, API clients, networking helpers, Web Admin HTML/CSS/JS assets, and payload builders.
- `:designsystem` - Compose Multiplatform Material Design 3 theme (`BlockForgeColors.kt`), typography, shapes, and shared UI components.
- `:desktop` - Cross-platform desktop GUI (Compose Desktop) and Web-Only headless server daemon.
- `:app` - Rootless Android app (PRoot + Ubuntu container runtime + Compose UI).

### Running Tests & Builds

```bash
# Run core, design system, and desktop tests (no Android SDK required)
./gradlew :core:test :designsystem:desktopTest :desktop:test -PexcludeAndroid=true

# Compile Android debug Kotlin and run Android unit tests
./gradlew :app:compileDebugKotlin :app:testDebugUnitTest

# Build runnable desktop / Web-Only distribution
./gradlew :desktop:installDist -PexcludeAndroid=true
```

## Web Admin Asset Conventions

When modifying files in `core/src/main/resources/webadmin/`, `WebAdminAssetIntegrityTest` enforces:
1. Every local `/...` `src`/`href` resolves via `WebHttpUtils.resolveStaticAssetName`.
2. Zero duplicate HTML `id` attributes in `index.html`.
3. Every `$("...")` DOM lookup in JS exists in `index.html` or JS templates.
4. Zero raw hex color literals outside `blockforge-m3-tokens.css`.
5. Balanced curly braces `{}` in all JS files.
6. No em-dashes (`—`) or en-dashes (`–`) in Web Admin HTML/JS/CSS files.

## Pull Request Process

1. Fork the repo and create a feature branch from `main`.
2. Keep changes focused and commit in clear logical steps.
3. Run the relevant test commands above before opening a PR.
4. Never commit secrets, keystores, tokens, or proprietary/closed-source dependencies.
5. By submitting a pull request, you agree that your contribution is licensed under **GPL-3.0**.

See [AI.md](AI.md) for guidelines on using AI coding assistants responsibly.
