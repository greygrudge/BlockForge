#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "Running BlockForge automated test suite (:core, :designsystem, :desktop, :app)..."
./gradlew :core:test :designsystem:desktopTest :desktop:test :app:testDebugUnitTest --no-daemon

echo "All automated tests passed."
