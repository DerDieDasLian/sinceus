#!/usr/bin/env python3
"""
Zeichnet die Weltkarte für die Zeitzonen-Seite (docs/tz/world.svg) aus Natural Earth (gemeinfrei),
als TopoJSON aus dem npm-Paket world-atlas (countries-50m.json: Land und Ländergrenzen).

Die Karte ist eine einfache Plattkarte: x = Länge, y = Breite (84° Nord bis 60° Süd, ohne Antarktis).
docs/tz/timezones.js rechnet mit denselben Grenzen, beim Ändern beide anpassen.

Aufruf: world-map.py countries-50m.json
"""
import json
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parents[2] / "docs/tz/world.svg"
NORTH, SOUTH = 84, -60
SCALE = 20  # Punkte pro Grad, fein genug zum Hineinzoomen
W, H = 360 * SCALE, (NORTH - SOUTH) * SCALE


def arcs_of(topo: dict) -> list[list[tuple[float, float]]]:
    """Entpackt die Bögen (Delta-Kodierung und Quantisierung) in Längen und Breiten"""
    sx, sy = topo["transform"]["scale"]
    tx, ty = topo["transform"]["translate"]
    out = []
    for arc in topo["arcs"]:
        x = y = 0
        points = []
        for dx, dy in arc:
            x += dx
            y += dy
            points.append((x * sx + tx, y * sy + ty))
        out.append(points)
    return out


def ring(indices: list[int], arcs: list) -> list[tuple[float, float]]:
    points: list[tuple[float, float]] = []
    for i in indices:
        arc = arcs[i] if i >= 0 else arcs[~i][::-1]
        points.extend(arc[1:] if points else arc)
    return points


def unwrap(points: list[tuple[float, float]]) -> list[tuple[float, float]]:
    """Ringe über die Datumsgrenze (Tschukotka, Fidschi) ohne Sprung um 360 Grad"""
    out = [points[0]]
    shift = 0.0
    for (lon0, _), (lon, lat) in zip(points, points[1:]):
        if lon - lon0 > 180:
            shift -= 360
        elif lon0 - lon > 180:
            shift += 360
        out.append((lon + shift, lat))
    return out


def paths(points: list[tuple[float, float]]) -> list[str]:
    """Ein Ring als SVG-Pfad; liegt er über der Datumsgrenze, auch auf der anderen Kartenseite"""
    pts = unwrap(points)
    out = [path(pts)]
    if min(lon for lon, _ in pts) < -180:
        out.append(path([(lon + 360, lat) for lon, lat in pts]))
    if max(lon for lon, _ in pts) > 180:
        out.append(path([(lon - 360, lat) for lon, lat in pts]))
    return out


def path(points: list[tuple[float, float]]) -> str:
    """Ein Ring als SVG-Pfad, auf ganze Punkte gerundet und ohne doppelte Punkte"""
    out = []
    last = None
    for lon, lat in points:
        p = (round((lon + 180) * SCALE), round((NORTH - max(SOUTH, min(NORTH, lat))) * SCALE))
        if p != last:
            out.append(p)
            last = p
    if len(out) < 3:
        return ""
    return "M" + "L".join(f"{x} {y}" for x, y in out) + "Z"


def line(points: list[tuple[float, float]]) -> str:
    """Eine Grenzlinie als offener SVG-Pfad, an der Datumsgrenze aufgeteilt"""
    out = []
    last = None
    for lon, lat in points:
        p = (round((lon + 180) * SCALE), round((NORTH - max(SOUTH, min(NORTH, lat))) * SCALE))
        if last is not None and abs(p[0] - last[0]) > 180 * SCALE:
            out.append(None)
        if p != last:
            out.append(p)
            last = p
    d = ""
    pen = False
    for p in out:
        if p is None:
            pen = False
            continue
        d += ("L" if pen else "M") + f"{p[0]} {p[1]}"
        pen = True
    return d


def borders(topo: dict, arcs: list) -> str:
    """Grenzen zwischen Ländern: Bögen, die zu mehr als einem Land gehören"""
    users: dict[int, set[int]] = {}

    def walk(node, owner: int) -> None:
        if isinstance(node, int):
            users.setdefault(node if node >= 0 else ~node, set()).add(owner)
        else:
            for child in node:
                walk(child, owner)

    for n, geometry in enumerate(topo["objects"]["countries"]["geometries"]):
        walk(geometry.get("arcs", []), n)
    return "".join(
        line(arcs[i]) for i, owners in sorted(users.items())
        if len(owners) > 1 and max(lat for _, lat in arcs[i]) >= SOUTH
    )


def main(source: str) -> None:
    topo = json.loads(Path(source).read_text())
    arcs = arcs_of(topo)
    parts = []
    for geometry in topo["objects"]["land"]["geometries"]:
        polygons = geometry["arcs"] if geometry["type"] == "MultiPolygon" else [geometry["arcs"]]
        for polygon in polygons:
            for r in polygon:
                pts = ring(r, arcs)
                if pts and max(lat for _, lat in pts) < SOUTH:  # Antarktis weglassen
                    continue
                parts.extend(paths(pts))
    # Streifen alle 15 Grad um die Mitte jeder Stunde: grob eine Stunde Zeitunterschied
    stripes = "".join(
        f'<rect x="{(h * 15 - 7.5 + 180) * SCALE:g}" y="0" width="{15 * SCALE}" height="{H}"/>' for h in range(-12, 13, 2)
    )
    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}">'
        f'<g fill="currentColor" fill-opacity=".07">{stripes}</g>'
        f'<path fill="currentColor" fill-opacity=".5" fill-rule="evenodd" d="{"".join(parts)}"/>'
        f'<path class="tz-borders" fill="none" stroke="#fff" stroke-width="1" '
        f'vector-effect="non-scaling-stroke" stroke-linejoin="round" d="{borders(topo, arcs)}"/>'
        "</svg>\n"
    )
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(svg)
    print(f"{OUT}: {len(svg) // 1024} KB")


if __name__ == "__main__":
    main(sys.argv[1])
