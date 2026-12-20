#!/usr/bin/env bash
set -euo pipefail

# BlockForge GitHub Actions Secrets Setup Helper
# Uploads optional release signing and container registry secrets to greygrudge/BlockForge via `gh secret set`.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
cd "$PROJECT_ROOT"

REPO="greygrudge/BlockForge"

usage() {
    cat <<'EOF'
BlockForge GitHub Actions Secrets Setup Helper

Usage:
  ./scripts/setup_github_secrets.sh [options]

Options:
  --android             Upload Android release keystore + key.properties secrets
  --dockerhub           Upload DOCKERHUB_USERNAME and DOCKERHUB_TOKEN (optional)
  --all                 Run all setup prompts interactively
  --help, -h            Show this help message
EOF
}

require_gh() {
    if ! command -v gh >/dev/null 2>&1; then
        echo "Error: GitHub CLI ('gh') is not installed." >&2
        exit 1
    fi
    if ! gh auth status >/dev/null 2>&1; then
        echo "Error: Not logged in to GitHub CLI. Run 'gh auth login' first." >&2
        exit 1
    fi
}

setup_android() {
    if [ ! -f "$PROJECT_ROOT/key.properties" ]; then
        echo "Error: key.properties not found in $PROJECT_ROOT." >&2
        return 1
    fi
    local store_file store_pass key_alias key_pass ks_path
    store_file=$(grep -E '^storeFile=' "$PROJECT_ROOT/key.properties" | cut -d= -f2- | tr -d '\r')
    store_pass=$(grep -E '^storePassword=' "$PROJECT_ROOT/key.properties" | cut -d= -f2- | tr -d '\r')
    key_alias=$(grep -E '^keyAlias=' "$PROJECT_ROOT/key.properties" | cut -d= -f2- | tr -d '\r')
    key_pass=$(grep -E '^keyPassword=' "$PROJECT_ROOT/key.properties" | cut -d= -f2- | tr -d '\r')

    if [ -f "$PROJECT_ROOT/app/$store_file" ]; then
        ks_path="$PROJECT_ROOT/app/$store_file"
    elif [ -f "$PROJECT_ROOT/$store_file" ]; then
        ks_path="$PROJECT_ROOT/$store_file"
    else
        echo "Error: Keystore file '$store_file' not found in app/ or repo root." >&2
        return 1
    fi

    echo "==> Uploading Android release signing secrets to $REPO..."
    base64 -w 0 "$ks_path" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$REPO"
    printf '%s' "$store_pass" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$REPO"
    printf '%s' "$key_alias" | gh secret set ANDROID_KEY_ALIAS --repo "$REPO"
    printf '%s' "$key_pass" | gh secret set ANDROID_KEY_PASSWORD --repo "$REPO"
    echo "==> Android signing secrets uploaded!"
}

setup_dockerhub() {
    read -r -p "Docker Hub username: " dh_user
    read -r -s -p "Docker Hub access token: " dh_token
    echo ""
    printf '%s' "$dh_user" | gh secret set DOCKERHUB_USERNAME --repo "$REPO"
    printf '%s' "$dh_token" | gh secret set DOCKERHUB_TOKEN --repo "$REPO"
    echo "==> Docker Hub secrets uploaded!"
}

if [ $# -eq 0 ]; then
    usage
    exit 0
fi

require_gh

while [ $# -gt 0 ]; do
    case "$1" in
        --android)   setup_android; shift ;;
        --dockerhub) setup_dockerhub; shift ;;
        --all)
            setup_android
            setup_dockerhub
            shift
            ;;
        --help|-h)
            usage
            exit 0
            ;;
        *)
            echo "Unknown option: $1" >&2
            usage >&2
            exit 1
            ;;
    esac
done
