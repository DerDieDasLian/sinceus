#!/usr/bin/env python3
"""Baut eine Beispiel-Sicherung (Alex & Sam) zum Testen der iPhone-App.

Aufruf: sample-backup.py <Ziel.zip>
Fotos kommen aus docs/img, damit keine echten Daten nötig sind.
"""
import datetime
import json
import sys
import zipfile

def day(y, m, d):
    return (datetime.date(y, m, d) - datetime.date(1970, 1, 1)).days

backup = {
    "app": "app.sinceus",
    "format": 2,
    "people": [
        {"id": "a", "name": "Alex", "birthday": day(1999, 7, 2)},
        {"id": "s", "name": "Sam", "pronouns": "they/them", "birthday": day(2000, 1, 20)},
    ],
    "relationships": [{"id": "main", "members": ["a", "s"], "start": day(2025, 3, 15)}],
    "selected": "main",
    "moments": [
        {"id": "m1", "title": "Erstes Date", "date": day(2025, 3, 15), "place": "Café am Markt",
         "note": "Viel zu lange geredet, bis das Café zugemacht hat.", "photos": ["first.jpg"]},
        {"id": "m2", "title": "Urlaub am Meer", "date": day(2025, 8, 1), "end": day(2025, 8, 14),
         "photos": ["sea.webp"]},
        {"id": "m3", "title": "Zusammengezogen", "date": day(2026, 2, 1)},
    ],
}

with zipfile.ZipFile(sys.argv[1], "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("backup.json", json.dumps(backup, ensure_ascii=False, indent=2))
    z.write("docs/img/og-de.jpg", "moments/first.jpg")
    z.write("docs/img/moments-de.webp", "moments/sea.webp")
