#!/usr/bin/env bash
# Listet die Dateien, die seit <von> die Android-App verändern (für Release und Änderungsnotizen).
# Zählt: app/, shared/ und ui/ (gemeinsame Oberfläche seit dem iPhone-Umbau).
# Zählt nicht: Tests und reine iPhone-Teile (iosMain, iosApp/). Dazu gehört auch ui/.../screens:
# Dort liegt die App-Hülle für iPhone und Desktop, die Android-App nutzt nichts davon.
#
# Aufruf: app-changes.sh <von> [<bis>, Standard HEAD]
#   von...bis mit drei Punkten: nur was im Zweig dazukam (für PRs), sonst von..bis.
set -euo pipefail

range="$1"
[[ "$range" == *..* ]] || range="$range..${2:-HEAD}"

git diff --name-only "$range" -- app/ shared/ ui/ \
  ':!app/src/test' ':!app/src/androidTest' \
  ':!shared/src/jvmTest' ':!shared/src/commonTest' ':!shared/src/iosMain' ':!shared/src/iosTest' \
  ':!ui/src/jvmTest' ':!ui/src/commonTest' ':!ui/src/iosMain' ':!ui/src/iosTest' \
  ':!ui/src/commonMain/kotlin/app/sinceus/screens'
