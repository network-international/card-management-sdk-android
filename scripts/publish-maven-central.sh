#!/usr/bin/env bash

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="2.6.0"
GRADLEW="${ROOT}/gradlew"

YES=0
for arg in "$@"; do
    case "$arg" in
        --yes|-y) YES=1 ;;
        --help|-h)
            cat <<EOF
Usage: $(basename "$0") [--yes]

  (default) Sign and publish to Maven Local only.
  --yes     Upload the validated USER_MANAGED deployment to Central Portal.
EOF
            exit 0
            ;;
        *) echo "error: unknown argument: $arg" >&2; exit 1 ;;
    esac
done

if [[ ! -x "$GRADLEW" ]]; then
    echo "error: Gradle wrapper is missing or not executable" >&2
    exit 1
fi

cd "$ROOT"
echo "=== Maven Central helper: ae.network:ni-card-management-sdk-ui:${VERSION} ==="

if [[ "$YES" -eq 0 ]]; then
    ./gradlew --no-daemon -Pcore.maven=true \
        :ni_sdk:publishToMavenCentral --dry-run
    ./gradlew --no-daemon -Pcore.maven=true \
        :ni_sdk:publishMavenPublicationToMavenLocal
    echo "Dry-run complete. Inspect ~/.m2/repository/ae/network/ni-card-management-sdk-ui/${VERSION}/"
    exit 0
fi

missing=()
for key in mavenCentralUsername mavenCentralPassword; do
    if [[ -z "${!key:-}" ]] &&
        [[ -z "$(printenv "ORG_GRADLE_PROJECT_${key}" 2>/dev/null || true)" ]] &&
        ! grep -q "^[[:space:]]*${key}=" "${HOME}/.gradle/gradle.properties" 2>/dev/null; then
        missing+=("$key")
    fi
done
if [[ ${#missing[@]} -gt 0 ]]; then
    echo "error: missing Central Portal credentials (names only): ${missing[*]}" >&2
    exit 1
fi

./gradlew --no-daemon -Pcore.maven=true \
    :ni_sdk:publishToMavenCentral
echo "Uploaded USER_MANAGED deployment. Human must Publish or Drop it in Central Portal."
