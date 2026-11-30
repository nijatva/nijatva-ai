#!/usr/bin/env bash
# The suite's store refuses an APK whose dex carries Play Services, Firebase, ads or a known
# tracker. The plugin that used to enforce this at build time no longer exists, so the same rule is
# applied here, against the artifact itself, before anyone publishes it.
#
# Usage: scripts/check-no-gms.sh app/build/outputs/apk/debug/app-debug.apk
set -euo pipefail

APK="${1:-}"
if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "usage: $0 <path-to-apk>"
  exit 2
fi

# Mirrors nijatva-suite/tools/index-policy.json -> extraBannedDex
BANNED=(
  "com/google/firebase|Firebase"
  "com/google/android/gms|Google Play Services"
  "com/google/android/play|Play Core"
  "com/google/android/ads|Mobile Ads"
  "com/google/android/tagmanager|Tag Manager"
  "com/crashlytics|Crashlytics"
  "com/google/ads/mediation|Ads mediation"
  "com/amplitude|Amplitude"
  "com/facebook/ads|Facebook Ads"
)

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
unzip -q "$APK" 'classes*.dex' -d "$TMP" || {
  echo "no classes*.dex inside $APK"
  exit 1
}

FAILED=0
for entry in "${BANNED[@]}"; do
  prefix="${entry%%|*}"
  label="${entry##*|}"
  # Dex strings are UTF-8; a package prefix shows up as a type descriptor like Lcom/google/...
  if grep -aq "L$prefix" "$TMP"/classes*.dex 2>/dev/null; then
    echo "banned: $label ($prefix) is in the dex"
    FAILED=1
  fi
done

if [ "$FAILED" -ne 0 ]; then
  echo
  echo "This APK would be refused by the Nijatva index. Remove the dependency or get the policy changed."
  exit 1
fi

echo "dex is clean: no Play Services, Firebase, ads or trackers"
