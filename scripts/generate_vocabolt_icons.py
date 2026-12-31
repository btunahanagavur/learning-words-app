"""VocaBolt ikonlarını üretir: telli kaydet işareti + tik biçimli V şimşeği.

Kullanım (depo kökünde): python3 scripts/generate_vocabolt_icons.py
Gerekli: pip install pillow
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

INK, YELLOW, CREAM = "#141414", "#FFC531", "#F6F1E4"

# Çizim birimleri; içerik kutusu x 26..83, y 24..86
CENTER = (54.5, 55.0)
MARK = (34, 24, 83, 86)  # sol, üst, sağ, alt
NOTCH, RADIUS = 13, 7
TICK = [(46.4, 47.8), (52.4, 43.6), (58.1, 50.8), (71.6, 31.6), (80.6, 31.6), (73.1, 43.0), (78.5, 43.0), (57.8, 65.2)]
WIRES = (35, 48, 61)  # tellerin yüksekliği
HOLE_X, WIRE_X, HOLE_R, WIRE_W = 39, 28, 3.9, 4


def bookmark(x1, y1, x2, y2, notch, r):
    def arc(cx, cy, a0):
        return [(cx + r * math.cos(math.radians(a0 + i * 9)), cy + r * math.sin(math.radians(a0 + i * 9))) for i in range(11)]
    return arc(x1 + r, y1 + r, 180) + arc(x2 - r, y1 + r, 270) + [(x2, y2), ((x1 + x2) / 2, y2 - notch), (x1, y2)]


def render(size: int, bg: str | None = INK, corner: float = 0.24, fill: float = 0.70, wires: bool = True) -> Image.Image:
    ss = max(4, 2048 // size)
    n = size * ss
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if bg:
        d.rounded_rectangle((0, 0, n - 1, n - 1), corner * n, fill=bg)
    k = fill * n / 62
    if wires:
        cx, cy = CENTER
        tick = TICK
    else:  # küçük boy: teller yok, tik ortada ve büyük
        cx, cy = (MARK[0] + MARK[2]) / 2, CENTER[1]
        tick = [((x - 62.5) * 1.15 + cx, (y - 48.4) * 1.15 + 49) for x, y in TICK]
    t = lambda x, y: ((x - cx) * k + n / 2, (y - cy) * k + n / 2)
    d.polygon([t(*p) for p in bookmark(*MARK, NOTCH, RADIUS)], fill=YELLOW)
    d.polygon([t(*p) for p in tick], fill=INK)
    if wires:
        for y in WIRES:
            hx, hy = t(HOLE_X, y)
            r = HOLE_R * k
            d.ellipse((hx - r, hy - r, hx + r, hy + r), fill=INK)
            x0, _ = t(WIRE_X, y)
            w = WIRE_W * k / 2
            d.rounded_rectangle((x0 - w, hy - w, hx + w, hy + w), w, fill=CREAM)
    return im.resize((size, size), Image.LANCZOS)


def tile(size: int) -> Image.Image:
    return render(size, corner=0.2, fill=0.80, wires=False) if size <= 32 else render(size)


def main() -> None:
    root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(".")
    icons = root / "desktop/src/main/resources/icons"
    icons.mkdir(parents=True, exist_ok=True)
    render(512).save(icons / "vocabolt.png")
    tile(32).resize((32, 32)).save(icons / "vocabolt_tray.png")
    sizes = [16, 24, 32, 48, 64, 128, 256]
    imgs = [tile(s) for s in sizes]
    imgs[-1].save(icons / "vocabolt.ico", format="ICO", sizes=[(s, s) for s in sizes], append_images=imgs[:-1])
    ios = root / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset"
    ios.mkdir(parents=True, exist_ok=True)
    render(1024, corner=0).convert("RGB").save(ios / "AppIcon.png")


if __name__ == "__main__":
    main()
