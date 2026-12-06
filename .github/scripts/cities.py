#!/usr/bin/env python3
"""
Baut die Städtelisten für die Fernbeziehung aus den freien GeoNames-Daten (geonames.org, CC BY 4.0).

- App: app/src/main/assets/cities.txt, alle Orte ab 15.000 Einwohnern (cities15000)
- Website: docs/tz/cities-<buchstabe>.json, alle Orte ab 500 Einwohnern (cities500),
  und docs/tz/labels.json, größere Städte als Beschriftung der Karte

Ohne Angaben lädt das Skript beide Dateien von download.geonames.org. Zum Auffrischen einfach neu
ausführen und das Ergebnis committen. Die App lädt nichts aus dem Internet, die Liste steckt in der APK.

Aufruf: cities.py [cities15000.txt|.zip] [cities500.txt|.zip]
"""
import io
import json
import sys
import unicodedata
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP_OUT = ROOT / "app/src/main/assets/cities.txt"
WEB_OUT = ROOT / "docs/tz"
# Andere Namen nur für größere Städte, sonst wird die App zu groß
ALT_MIN = 100_000
# Beschriftung der Website-Karte: Städte ab dieser Größe
LABEL_MIN = 150_000
URL = "https://download.geonames.org/export/dump/{}.zip"


def read(source: str | None, name: str) -> list[list[str]]:
    """Liest eine GeoNames-Datei (Text oder Zip, lokal oder aus dem Internet) als Tabellenzeilen"""
    if source is None:
        with urllib.request.urlopen(URL.format(name)) as r:
            data = r.read()
    else:
        data = Path(source).read_bytes()
    if data[:2] == b"PK":
        with zipfile.ZipFile(io.BytesIO(data)) as z:
            data = z.read(f"{name}.txt")
    rows = [line.split("\t") for line in data.decode("utf-8").splitlines() if line]
    # Nur Orte mit Zeitzone, die größten zuerst, damit die Suche sie zuerst zeigt
    rows = [r for r in rows if len(r) >= 18 and r[17] and r[8]]
    rows.sort(key=lambda r: (-int(r[14] or 0), r[1]))
    return rows


def fold(text: str) -> str:
    """Wie die App sucht: klein, ohne Akzente (ü wird u, é wird e)"""
    text = unicodedata.normalize("NFD", text.lower())
    return "".join(c for c in text if unicodedata.category(c) != "Mn")


def script_ok(text: str, scripts: tuple[str, ...]) -> bool:
    """Nur Namen in Schriften, die die App- bzw. Website-Sprachen nutzen"""
    for c in text:
        if not c.isalpha():
            continue
        n = unicodedata.name(c, "")
        if not n.startswith(scripts):
            return False
    return True


def alternates(row: list[str], scripts: tuple[str, ...]) -> list[str]:
    """Andere Namen der Stadt (z. B. München zu Munich), ohne Doppelte, Kürzel und Umschriften"""
    if int(row[14] or 0) < ALT_MIN:
        return []
    found: dict[str, str] = {}
    for alt in row[3].split(","):
        alt = alt.strip()
        if not alt or len(alt) > 40 or any(c.isdigit() for c in alt):
            continue
        if alt.isupper() and len(alt) <= 4:  # Flughafen- und Länderkürzel
            continue
        if alt.isascii() and alt == alt.lower():  # Umschriften aus anderen Schriften, z. B. „wu fa“
            continue
        if not script_ok(alt, scripts):
            continue
        key = fold(alt)
        # Von „Munchen“ und „München“ bleibt die Schreibweise mit Umlaut
        if key not in found or (found[key].isascii() and not alt.isascii()):
            found[key] = alt
    found.pop(fold(row[1]), None)
    return list(found.values())


def build_app(rows: list[list[str]]) -> None:
    zones = sorted({r[17] for r in rows})
    index = {z: i for i, z in enumerate(zones)}
    lines = [
        "# Cities from GeoNames (geonames.org), CC BY 4.0. Built by .github/scripts/cities.py",
        "Z\t" + "\t".join(zones),
    ]
    for r in rows:
        alts = alternates(r, ("LATIN", "CYRILLIC", "CJK"))
        lines.append("\t".join([r[1], r[8], str(index[r[17]]), "|".join(alts)]))
    APP_OUT.parent.mkdir(parents=True, exist_ok=True)
    APP_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"App: {len(rows)} Orte, {len(zones)} Zeitzonen, {APP_OUT.stat().st_size // 1024} KB")


def chunk_of(name: str) -> str:
    first = fold(name)[:1]
    return first if "a" <= first <= "z" else "_"


def build_web(rows: list[list[str]]) -> None:
    zones = sorted({r[17] for r in rows})
    index = {z: i for i, z in enumerate(zones)}
    chunks: dict[str, list] = {}
    for r in rows:
        place = [r[1], r[8], index[r[17]], round(float(r[4]), 1), round(float(r[5]), 1)]
        names = [r[1]] + alternates(r, ("LATIN",))
        for key in {chunk_of(n) for n in names}:
            # Pro Buchstabe: Name, Land, Zeitzone, Breite, Länge und die anderen Namen mit diesem Anfang
            extra = [n for n in names[1:] if chunk_of(n) == key]
            chunks.setdefault(key, []).append(place + ([extra] if extra else []))
    WEB_OUT.mkdir(parents=True, exist_ok=True)
    for old in WEB_OUT.glob("cities-*.json"):
        old.unlink()
    total = 0
    for key, places in chunks.items():
        path = WEB_OUT / f"cities-{key}.json"
        path.write_text(json.dumps(places, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        total += path.stat().st_size
    (WEB_OUT / "zones.json").write_text(json.dumps(zones, separators=(",", ":")), encoding="utf-8")
    print(f"Website: {len(rows)} Orte in {len(chunks)} Teilen, {total // 1024} KB")


def build_labels(rows: list[list[str]]) -> None:
    """Größere Städte als Beschriftung der Karte auf der Website, die größten zuerst"""
    labels = [[r[1], round(float(r[4]), 2), round(float(r[5]), 2)] for r in rows if int(r[14] or 0) >= LABEL_MIN]
    path = WEB_OUT / "labels.json"
    path.write_text(json.dumps(labels, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"Kartenbeschriftung: {len(labels)} Städte, {path.stat().st_size // 1024} KB")


if __name__ == "__main__":
    args = sys.argv[1:] + [None, None]
    big = read(args[0], "cities15000")
    build_app(big)
    build_labels(big)
    build_web(read(args[1], "cities500"))
