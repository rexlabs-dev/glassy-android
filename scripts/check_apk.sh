#!/usr/bin/env bash
# Privacy gate for a built APK: fails on any permission that is not explicitly allowed.
# Usage: check_apk.sh <apk> [path-to-aapt2]
set -euo pipefail

APK="${1:?APK path required}"
AAPT2="${2:-${ANDROID_HOME:?}/build-tools/36.0.0/aapt2}"

# androidx.core defines this app-private permission to protect its own broadcast receivers.
ALLOWED=("com.glassy.keyboard.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")

[ -f "$APK" ] || { echo "FAIL: APK not found: $APK"; exit 1; }

# Capture first so that an aapt2 error stops the script instead of looking like "no permissions".
OUTPUT="$("$AAPT2" dump permissions "$APK")"
echo "$OUTPUT"
grep -q "^package: com.glassy.keyboard$" <<<"$OUTPUT" || { echo "FAIL: unexpected package or output"; exit 1; }

REQUESTED="$(sed -n "s/^uses-permission[^:]*: name='\([^']*\)'.*/\1/p" <<<"$OUTPUT")"
status=0
for permission in $REQUESTED; do
    ok=0
    for allowed in "${ALLOWED[@]}"; do
        [ "$permission" = "$allowed" ] && ok=1
    done
    if [ "$ok" -eq 0 ]; then
        echo "FAIL: unapproved permission: $permission"
        status=1
    fi
done

[ "$status" -eq 0 ] && echo "PASS: no INTERNET or other unapproved permission"
exit "$status"
