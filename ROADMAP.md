# BlockForge Roadmap

This roadmap tracks what shipped in **BlockForge v1.0.0** and what is planned for **v1.1+** releases. Priorities are community-driven; open an issue or discussion on [GitHub](https://github.com/greygrudge/BlockForge/issues) to propose or upvote features.

---

## Shipped: v1.0.0 (Open-Source Foundation)

- Full rebrand to **BlockForge** (`io.github.greygrudge.blockforge`) with GPL-3.0 upstream attribution to MineServe in `NOTICE` and in-app Credits.
- Removed proprietary cloud backend, closed-source billing, and store-specific publisher pipelines.
- Kept all free open-source networking and backup options: Bore, Custom Bore, Playit.gg, UPnP/NAT-PMP, Nextcloud/WebDAV, and Android SAF.
- New forged slate-and-amber anvil brand icon set across Android, desktop, installers, and Web Admin with a **Slate & Molten Amber** Material Design 3 palette.
- One-time non-destructive desktop data migration from legacy `MineServe` directories (skipping old cloud credentials) plus safe legacy `MINESERVE_CLOUD` JSON deserialization.
- Full audit, deprecation cleanup, security hardening (`Content-Disposition` escaping, WebDAV dot-segment guard, bounded avatar downloads), CI/CD cleanup, and open-source governance kit.

---

## Planned: v1.1+

### Server Provisioning & Templates
- **Server Presets & Templates**: One-click starter profiles (Vanilla SMP, Performance Paper, Modded Fabric, Cross-Play Hub, Creative Testbed).
- **Enhanced Server Software Updater**: Side-by-side build diff notes, automatic rollback snapshots on failed boots, and broader loader update checks.
- **Datapack Manager**: Dedicated browser, enable/disable toggle, and validation for world datapacks alongside plugins and mods.

### Content Ecosystems
- **Hangar (PaperMC) Browser**: Search and install Paper/Velocity/Waterfall plugins directly from Hangar alongside Modrinth.
- **CurseForge Integration**: Optional API-key-powered mod and modpack search/import for Forge, NeoForge, and Fabric servers.

### Backups & Storage
- **S3-Compatible Object Storage Backups**: Direct backup sync to any self-hosted or third-party S3 bucket (MinIO, Backblaze B2, Cloudflare R2, Wasabi, AWS S3) with optional client-side encryption.
- **Differential / Deduplicated Snapshots**: Smaller incremental backups for large long-running survival worlds.

### Community & Multi-Host Management
- **Discord Bot Bridge (Two-Way)**: Beyond one-way webhooks, optionally bridge in-game chat and expose restricted status/restart slash commands to server admins.
- **Fleet Multi-Host Management**: Manage multiple remote BlockForge Web-Only nodes from a single dashboard over authenticated HTTPS/WireGuard links.
- **Fresh Native Screenshots & Accessibility Pass**: Updated Desktop and Android screenshots, improved keyboard navigation, and screen-reader labels.
