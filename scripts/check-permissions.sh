#!/usr/bin/env bash
# The suite's promise, made checkable: this app declares two permissions and no more.
set -euo pipefail

ALLOWED="android.permission.INTERNET android.permission.ACCESS_NETWORK_STATE"
MANIFEST="app/src/main/AndroidManifest.xml"

if [ ! -f "$MANIFEST" ]; then
  echo "manifest not found at $MANIFEST"
  exit 1
fi

FOUND=$(grep -ho 'android\.permission\.[A-Z_]*' "$MANIFEST" | sort -u || true)

if [ -z "$FOUND" ]; then
  echo "permissions: none"
  exit 0
fi

STATUS=0
for PERMISSION in $FOUND; do
  case " $ALLOWED " in
    *" $PERMISSION "*) ;;
    *) echo "unexpected permission: $PERMISSION"; STATUS=1 ;;
  esac
done

echo "permissions: $(echo $FOUND)"
exit $STATUS
