#!/usr/bin/env python3
"""Zeichnet die Kennzahlen oben im README als SVG, je einmal hell und dunkel.

Aufruf: readme-badges.py <Zielordner>

Werte aus dem Repository (Android-Version, iPhone-Version, Kotlin, Sprachen, Lizenz)
kommen aus den Dateien, Werte aus dem Netz (Release, Downloads, Build, F-Droid) über die
GitHub- und F-Droid-API. Fällt eine Abfrage aus, steht dort ein Strich statt einer Zahl.
Der Workflow readme-badges.yml legt die Bilder in den Zweig readme-badges.
"""
import json
import os
import re
import sys
import urllib.request
from pathlib import Path
from xml.sax.saxutils import escape

REPO = os.environ.get("GITHUB_REPOSITORY", "DerDieDasLian/sinceus")
ROOT = Path(__file__).resolve().parents[2]

# Farben wie die GitHub-Oberfläche, damit die Zeile auf beiden Themen ruhig wirkt
THEMES = {
    "light": {
        "label": "#59636e",
        "blue": "#0969da", "purple": "#8250df", "green": "#1a7f37", "red": "#cf222e",
        "orange": "#bc4c00", "pink": "#bf3989", "teal": "#1b7c83", "fg": "#1f2328",
    },
    "dark": {
        "label": "#9198a1",
        "blue": "#4493f8", "purple": "#ab7df8", "green": "#3fb950", "red": "#f85149",
        "orange": "#f0883e", "pink": "#f778ba", "teal": "#39c5cf", "fg": "#f0f6fc",
    },
}

# Kleine Strich-Symbole, 16 x 16, im Stil der GitHub-Symbole
ICONS = {
    "tag": '<path d="M2.5 2.5h5.2l6 6-5.2 5.2-6-6z"/><circle cx="5.6" cy="5.6" r="1.1"/>',
    "download": '<path d="M8 2.5v7.5M4.8 7 8 10.2 11.2 7M2.5 11.5v2h11v-2"/>',
    "build": '<path d="M9.8 2.6a3.4 3.4 0 0 0-3.9 4.5L2.6 10.4a1.4 1.4 0 0 0 2 2l3.3-3.3a3.4 3.4 0 0 0 4.5-3.9L10.4 7.2 8.8 5.6z"/>',
    "fdroid": '<rect x="2.5" y="5" width="11" height="8.5" rx="2"/><path d="M4.5 5 3.3 3M11.5 5l1.2-2"/><circle cx="8" cy="9.2" r="2"/>',
    "globe": '<circle cx="8" cy="8" r="5.8"/><path d="M2.2 8h11.6M8 2.2c-3 3.4-3 8.2 0 11.6M8 2.2c3 3.4 3 8.2 0 11.6"/>',
    "heart": '<path d="M8 13.2S2.3 9.8 2.3 5.9A2.9 2.9 0 0 1 8 4.6a2.9 2.9 0 0 1 5.7 1.3C13.7 9.8 8 13.2 8 13.2z"/>',
    "android": '<path d="M3 11.5a5 5 0 0 1 10 0zM5 4.5 4 3M11 4.5l1-1.5"/><circle cx="6" cy="9" r=".4"/><circle cx="10" cy="9" r=".4"/>',
    "phone": '<rect x="4.2" y="1.8" width="7.6" height="12.4" rx="1.8"/><path d="M7 12h2"/>',
    "code": '<path d="M5.5 4.5 2 8l3.5 3.5M10.5 4.5 14 8l-3.5 3.5"/>',
    "law": '<path d="M8 2.5v11M5 13.5h6M3 4.5h10M3 4.5 1.5 9a1.5 1.5 0 0 0 3 0zM13 4.5 11.5 9a1.5 1.5 0 0 0 3 0z"/>',
}

FONT = "ui-monospace, SFMono-Regular, 'SF Mono', Menlo, Consolas, 'Liberation Mono', monospace"
SIZE = 13      # Schriftgröße
CHAR = 7.8     # Breite eines Zeichens bei 13 px in Monospace
HEIGHT = 22


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "sinceus-readme-badges"})
    token = os.environ.get("GITHUB_TOKEN")
    if token and url.startswith("https://api.github.com/"):
        req.add_header("Authorization", f"Bearer {token}")
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.load(r)


def safe(fn, fallback="-"):
    try:
        return fn()
    except Exception as e:  # Netz weg oder API geändert: Bild trotzdem zeichnen
        print(f"warning: {e}", file=sys.stderr)
        return fallback


def short(n):
    if n >= 1_000_000:
        return f"{n / 1_000_000:.1f}M".replace(".0M", "M")
    if n >= 1000:
        return f"{n / 1000:.1f}k".replace(".0k", "k")
    return str(n)


def read(path):
    return (ROOT / path).read_text(encoding="utf-8")


def release():
    return get(f"https://api.github.com/repos/{REPO}/releases/latest")["tag_name"]


def downloads():
    # Nur echte APKs: die fdroid-*.apk.bin lädt F-Droid automatisch zum Vergleich beim Nachbau,
    # SHA256SUMS.txt holen vor allem Prüf-Werkzeuge. Beides sind keine Installationen.
    total, page = 0, 1
    while True:
        rel = get(f"https://api.github.com/repos/{REPO}/releases?per_page=100&page={page}")
        total += sum(a["download_count"] for r in rel for a in r["assets"] if a["name"].endswith(".apk"))
        if len(rel) < 100:
            return short(total)
        page += 1


def build():
    runs = get(f"https://api.github.com/repos/{REPO}/actions/workflows/build.yml/runs"
               "?branch=main&status=completed&per_page=1")["workflow_runs"]
    return "passing" if runs and runs[0]["conclusion"] == "success" else "failing"


def fdroid():
    try:
        data = get("https://f-droid.org/api/v1/packages/app.sinceus")
        code = data["suggestedVersionCode"]
        name = next((p["versionName"] for p in data["packages"] if p["versionCode"] == code), None)
        return "v" + (name or str(code))
    except Exception as e:
        # Ersatz: der Eintrag in fdroiddata (kann der Website ein paar Tage voraus sein)
        print(f"warning: F-Droid API: {e}", file=sys.stderr)
        url = "https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/app.sinceus.yml"
        req = urllib.request.Request(url, headers={"User-Agent": "sinceus-readme-badges"})
        with urllib.request.urlopen(req, timeout=20) as r:
            text = r.read().decode()
        return "v" + re.search(r"^CurrentVersion:\s*(\S+)", text, re.M).group(1)


def android():
    sdk = int(re.search(r"minSdk\s*=\s*(\d+)", read("app/build.gradle.kts")).group(1))
    names = {24: "7.0", 25: "7.1", 26: "8.0", 27: "8.1", 28: "9", 29: "10", 30: "11",
             31: "12", 32: "12L", 33: "13", 34: "14", 35: "15", 36: "16"}
    return names.get(sdk, f"API {sdk}") + "+"


def ios():
    ver = re.search(r'iOS:\s*"?([\d.]+)', read("iosApp/project.yml")).group(1)
    return ver.removesuffix(".0") + "+"


def kotlin():
    ver = re.search(r'kotlin\.android"\)\s*version\s*"([\d.]+)', read("build.gradle.kts")).group(1)
    return ".".join(ver.split(".")[:2])


def languages():
    langs = re.search(r'appLanguages"\]\s*=\s*listOf\(([^)]*)\)', read("build.gradle.kts")).group(1)
    return str(len(re.findall(r'"[^"]+"', langs)))


def badge(icon, label, value, color, dot=None):
    """Ein Bild: [Punkt] Symbol Label Wert, ohne Hintergrund. Label kommt fertig geschrieben."""
    value = str(value)
    x0 = 12 if dot else 0
    lx = x0 + 16 + 6
    lw = len(label) * CHAR
    vx = lx + lw + 7
    vw = len(value) * CHAR
    width = round(vx + vw + 1)
    files = {}
    for name, t in THEMES.items():
        parts = [
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{HEIGHT}" '
            f'viewBox="0 0 {width} {HEIGHT}" role="img" aria-label="{escape(label)}: {escape(value)}">',
            f"<title>{escape(label)}: {escape(value)}</title>",
        ]
        if dot:
            parts.append(f'<circle cx="4" cy="11" r="3.5" fill="{t[dot]}"/>')
        parts.append(
            f'<g transform="translate({x0} 3)" fill="none" stroke="{t["label"]}" stroke-width="1.4" '
            f'stroke-linecap="round" stroke-linejoin="round">{ICONS[icon]}</g>'
        )
        parts.append(
            f'<g font-family="{FONT}" font-size="{SIZE}">'
            f'<text x="{lx}" y="15.5" fill="{t["label"]}" textLength="{lw:.1f}" '
            f'lengthAdjust="spacingAndGlyphs">{escape(label)}</text>'
            f'<text x="{vx:.1f}" y="15.5" fill="{t[color]}" textLength="{vw:.1f}" '
            f'lengthAdjust="spacingAndGlyphs">{escape(value)}</text></g>'
        )
        parts.append("</svg>\n")
        files[name] = "".join(parts)
    return files


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "readme-badges")
    out.mkdir(parents=True, exist_ok=True)
    state = safe(build, "unknown")
    badges = {
        "release": badge("tag", "RELEASE", safe(release), "blue"),
        "downloads": badge("download", "DOWNLOADS", safe(downloads), "purple"),
        "build": badge("build", "BUILD", state, "green" if state == "passing" else "red",
                       dot="green" if state == "passing" else "red"),
        "fdroid": badge("fdroid", "F-DROID", safe(fdroid), "teal"),
        "languages": badge("globe", "LANGUAGES", safe(languages), "pink"),
        "support": badge("heart", "OPEN COLLECTIVE", "support", "pink"),
        "android": badge("android", "ANDROID", safe(android), "fg"),
        "ios": badge("phone", "iOS", safe(ios), "fg"),
        "kotlin": badge("code", "KOTLIN", safe(kotlin), "orange"),
        "license": badge("law", "LICENSE", "GPL-3.0", "fg"),
    }
    for key, files in badges.items():
        for theme, svg in files.items():
            (out / f"{key}-{theme}.svg").write_text(svg, encoding="utf-8")
    print(f"{len(badges) * 2} badges in {out}")


if __name__ == "__main__":
    main()
