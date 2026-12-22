#!/usr/bin/env bash
# Prüft check-changelogs.sh und next-version.sh in einem Wegwerf-Repository:
# Welche Änderungen brauchen im PR eine Notiz, welche zählen fürs nächste Release?
# Übersetzungen brauchen keine Notiz, kommen aber mit ins nächste Release.
#
# Aufruf: .github/scripts/test-app-changes.sh
set -euo pipefail

scripts=$(cd "$(dirname "$0")" && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
fails=0

setup() {
  rm -rf "$tmp/repo"; mkdir -p "$tmp/repo"; cd "$tmp/repo"
  git init -q -b main
  git config user.email test@example.org; git config user.name Test; git config commit.gpgsign false
  mkdir -p .github/scripts app/src/main/res/values app/src/github/res/values ui/src/commonMain shared/src/commonMain
  cp "$scripts"/*.sh .github/scripts/
  printf 'versionCode = 10\nversionName = "1.0.0"\n' > app/build.gradle.kts
  echo a > app/src/main/res/values/strings.xml
  echo a > app/src/github/res/values/strings.xml
  echo a > ui/src/commonMain/A.kt
  echo a > shared/src/commonMain/A.kt
  git add -A; git commit -qm start; git tag v1.0.0
  git checkout -qb pr
}

change() { mkdir -p "$(dirname "$1")"; echo "$RANDOM$RANDOM" >> "$1"; git add -A; git commit -qm change; }

# expect <Name> <Notiz im PR nötig: ja|nein> [<zählt fürs Release: ja|nein>, sonst wie Notiz]
expect() {
  local name="$1" want="$2" want_release="${3:-$2}" notes release
  if .github/scripts/check-changelogs.sh main >/dev/null 2>&1; then notes=nein; else notes=ja; fi
  release=$(.github/scripts/next-version.sh | grep -oP 'release=\K.*')
  [ "$release" = true ] && release=ja || release=nein
  git checkout -q -- . 2>/dev/null || true
  if [ "$notes" = "$want" ] && [ "$release" = "$want_release" ]; then
    echo "ok    $name"
  else
    echo "FEHLER $name: Notiz nötig $notes (soll $want), Release $release (soll $want_release)"
    fails=$((fails + 1))
  fi
}

setup; change app/src/main/kotlin/A.kt;                     expect "App-Code" ja
setup; change shared/src/commonMain/A.kt;                   expect "gemeinsamer Code (shared)" ja
setup; change ui/src/commonMain/A.kt;                       expect "gemeinsame Oberfläche (ui)" ja
setup; change ui/src/androidMain/A.kt;                      expect "ui nur für Android" ja
setup; change ui/src/iosMain/A.kt;                          expect "ui nur fürs iPhone" nein
setup; change ui/src/commonMain/kotlin/app/sinceus/screens/App.kt; expect "App-Hülle iPhone/Desktop" nein
setup; change iosApp/Sources/A.swift;                       expect "iPhone-Projekt" nein
setup; change app/src/test/A.kt;                            expect "Android-Test" nein
setup; change ui/src/jvmTest/A.kt;                          expect "ui-Test" nein
setup; change app/src/main/res/values-es/strings.xml;       expect "Übersetzung main" nein ja
setup; change app/src/github/res/values-uk/strings.xml;     expect "Übersetzung im github-Flavor" nein ja
setup; change docs/index.html;                              expect "Website" nein

echo
[ "$fails" -eq 0 ] && echo "Alles in Ordnung." || { echo "$fails Fälle falsch."; exit 1; }
