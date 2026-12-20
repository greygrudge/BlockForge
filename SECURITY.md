# Security Policy

## Supported Versions

Security updates are provided for the latest release line on `main`:

| Version | Supported |
| ------- | --------- |
| 1.0.x   | Yes       |
| < 1.0.0 | No (upstream MineServe; see upstream repo) |

## Reporting a Vulnerability

**Please do not open a public GitHub issue for security vulnerabilities.**

Instead, report vulnerabilities privately using **GitHub Private Vulnerability Reporting**:

1. Go to https://github.com/greygrudge/BlockForge/security/advisories/new
2. Describe the vulnerability, affected platform(s) (Android, Desktop, Docker, Web Admin), reproduction steps, and potential impact.
3. Wait for acknowledgement and coordinate a fix before public disclosure.

We aim to acknowledge reports within 72 hours and publish fixes as promptly as practical.

## Security Architecture Notes

- **Web Admin (`:8080`)**: Authentication uses salted password hashing, session cookies/Bearer tokens, login rate limiting, and RBAC permissions. When exposing Web Admin beyond your LAN, place it behind a TLS reverse proxy (Caddy, Nginx, Traefik) or VPN (Tailscale, WireGuard).
- **Android Storage**: Automatic OS backup (`allowBackup="false"`) is disabled so worlds, passwords, and tunnel secrets are never uploaded unencrypted.
- **No Proprietary Cloud**: BlockForge v1.0.0 contains no remote telemetry, accounts, or closed-source relay credentials.
