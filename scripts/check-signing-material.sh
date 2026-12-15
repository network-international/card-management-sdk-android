#!/usr/bin/env bash

set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"

tracked_signing_files="$(
    git ls-files | grep -Ei '(^|/)[^/]+\.(jks|keystore|p12|pfx)$' || true
)"
if [[ -n "$tracked_signing_files" ]]; then
    echo "Signing material must not be tracked:" >&2
    printf '%s\n' "$tracked_signing_files" >&2
    exit 1
fi

hardcoded_password_files="$(
    git grep -lEI \
        "^[[:space:]]*(storePassword|keyPassword)[[:space:]]*(=)?[[:space:]]*['\"]" \
        -- '*.gradle' '*.gradle.kts' || true
)"
if [[ -n "$hardcoded_password_files" ]]; then
    echo "Literal Android signing passwords are not allowed in:" >&2
    printf '%s\n' "$hardcoded_password_files" >&2
    exit 1
fi

echo "Android signing material check passed."
