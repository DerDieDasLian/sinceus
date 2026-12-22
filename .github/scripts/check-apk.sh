#!/usr/bin/env bash
# Prüft, was in einer gebauten APK steckt:
#  - Die gemeinsamen Texte (composeResources) enthalten nur Sprachen aus appLanguages
#    (build.gradle.kts im Hauptordner). Sonst zeigt die App unfertige Sprachen halb übersetzt.
#  - Dateien, die die App nicht braucht (packaging in app/build.gradle.kts), sind nicht drin.
#
# Aufruf: check-apk.sh <APK> [<build.gradle.kts mit appLanguages>]
set -euo pipefail

apk="$1"
gradle="${2:-build.gradle.kts}"
files=$(unzip -Z1 "$apk")
ok=true

allowed=$(grep -oP 'extra\["appLanguages"\] = listOf\(\K[^)]*' "$gradle" | tr -d '" ' | tr ',' '\n' \
  | grep -v '^en$' | sed 's/-/-r/; s/^/values-/')
found=$(grep -oP '^assets/composeResources/[^/]+/\Kvalues-[^/]+' <<< "$files" | sort -u || true)
for folder in $found; do
  if ! grep -qx "$folder" <<< "$allowed"; then
    echo "::error::$apk: Texte für $folder stecken in der App, die Sprache steht aber nicht in appLanguages"
    ok=false
  fi
done

for pattern in '^org/bouncycastle/x509/CertPathReviewerMessages' '^META-INF/androidx/.*/LICENSE\.txt$' '^DebugProbesKt\.bin$'; do
  if grep -qE "$pattern" <<< "$files"; then
    echo "::error::$apk: enthält $(grep -cE "$pattern" <<< "$files") unnötige Datei(en) wie $(grep -m1 -E "$pattern" <<< "$files")"
    ok=false
  fi
done

$ok && echo "$apk: in Ordnung"
$ok
