#!/usr/bin/env python3
"""
Generates VocaBolt Icon #3 (Tabbed Vocabulary Notebook + Faceted Golden Lightning Bolt)
for Windows (.ico multi-size), main window (.png), and system tray (.png) using 4x supersampling.
"""

from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageDraw


def lerp_color(c1: tuple[int, int, int], c2: tuple[int, int, int], t: float) -> tuple[int, int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        int(round(c1[0] + (c2[0] - c1[0]) * t)),
        int(round(c1[1] + (c2[1] - c1[1]) * t)),
        int(round(c1[2] + (c2[2] - c1[2]) * t)),
        255,
    )


def render_icon(size: int, rounded_bg: bool = True) -> Image.Image:
    ss = 4
    s = size * ss
    scale = s / 108.0

    def p(v: float) -> float:
        return v * scale

    # Diagonal gradient background (#1E1B4B -> #3730A3 -> #2563EB)
    c0 = (0x1E, 0x1B, 0x4B)
    c1 = (0x37, 0x30, 0xA3)
    c2 = (0x25, 0x63, 0xEB)

    bg = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    px = bg.load()
    denom = max(1, (s - 1) * 2)
    for y in range(s):
        for x in range(s):
            t = (x + y) / denom
            if t < 0.52:
                px[x, y] = lerp_color(c0, c1, t / 0.52)
            else:
                px[x, y] = lerp_color(c1, c2, (t - 0.52) / 0.48)

    if rounded_bg:
        mask = Image.new("L", (s, s), 0)
        md = ImageDraw.Draw(mask)
        radius = int(round(s * 0.22))
        md.rounded_rectangle([0, 0, s - 1, s - 1], radius=radius, fill=255)
        bg.putalpha(mask)

    # Notebook coordinates scaled slightly larger for crisp desktop taskbar visibility
    # Map adaptive icon inner region (18..90 -> 0..108) cleanly
    layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)

    def m(v: float) -> float:
        return ((v - 54.0) * 1.22 + 52.2) * scale

    # Subtle drop shadow behind notebook
    shadow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle([m(28), m(30), m(78), m(83)], radius=p(6), fill=(10, 14, 40, 75))
    layer = Image.alpha_composite(layer, shadow)
    draw = ImageDraw.Draw(layer)

    # 3 right-edge pastel index tabs
    tabs = [
        (32.0, 46.0, (0x4F, 0xD1, 0xE8, 255)),  # Cyan
        (47.5, 61.5, (0xB3, 0x74, 0xF6, 255)),  # Violet
        (63.0, 77.0, (0xFB, 0xBF, 0x49, 255)),  # Amber
    ]
    for y0, y1, color in tabs:
        draw.rounded_rectangle([m(68.0), m(y0), m(81.5), m(y1)], radius=p(4.0), fill=color)

    # Stacked page outer rim (#CBD5E1)
    draw.rounded_rectangle([m(27.0), m(28.0), m(77.0), m(82.0)], radius=p(5.8), fill=(0xCB, 0xD5, 0xE1, 255))
    # Stacked page inner edge (#E2E8F0)
    draw.rounded_rectangle([m(27.0), m(27.5), m(75.5), m(80.5)], radius=p(5.5), fill=(0xE2, 0xE8, 0xF0, 255))

    # Front crisp white notebook cover (#FFFFFF)
    draw.rounded_rectangle([m(26.5), m(27.0), m(73.5), m(79.0)], radius=p(5.5), fill=(255, 255, 255, 255))

    # Left binding spine (#E2E8F0) + highlight groove (#F1F5F9)
    spine_mask = Image.new("L", (s, s), 0)
    smd = ImageDraw.Draw(spine_mask)
    smd.rounded_rectangle([m(26.5), m(27.0), m(73.5), m(79.0)], radius=p(5.5), fill=255)
    spine_layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    spd = ImageDraw.Draw(spine_layer)
    spd.rectangle([m(26.5), m(27.0), m(32.5), m(79.0)], fill=(0xE2, 0xE8, 0xF0, 255))
    spd.rectangle([m(32.5), m(27.0), m(34.2), m(79.0)], fill=(0xF1, 0xF5, 0xF9, 255))
    layer.paste(spine_layer, (0, 0), Image.composite(spine_layer.split()[3], Image.new("L", (s, s), 0), spine_mask))
    draw = ImageDraw.Draw(layer)

    # Faceted golden lightning bolt matching Concept #3 (warm gold + amber + crisp mid-crease)
    center = (m(52.3), m(53.0))
    top_tip = (m(56.5), m(35.8))
    left_mid = (m(41.2), m(55.8))
    inner_left = (m(50.8), m(55.8))
    bottom_tip = (m(47.2), m(71.2))
    right_mid = (m(63.8), m(49.8))
    inner_right = (m(53.6), m(49.8))

    # Base golden fill
    draw.polygon([top_tip, left_mid, inner_left, bottom_tip, right_mid, inner_right], fill=(0xF5, 0x9E, 0x0B, 255))
    # Bright top-left facet
    draw.polygon([top_tip, left_mid, center], fill=(0xFC, 0xD3, 0x4D, 255))
    # Warm gold upper-inner facet
    draw.polygon([top_tip, center, inner_right], fill=(0xFB, 0xBF, 0x24, 255))
    # Lower-left warm amber highlight
    draw.polygon([left_mid, inner_left, bottom_tip, center], fill=(0xFB, 0xBF, 0x24, 255))
    # Crisp rich amber lower-right shadow facet
    draw.polygon([center, inner_right, right_mid, bottom_tip], fill=(0xD9, 0x77, 0x06, 255))

    out = Image.alpha_composite(bg, layer)
    return out.resize((size, size), Image.Resampling.LANCZOS)


def main() -> None:
    out_dir = Path("desktop/src/main/resources/icons")
    out_dir.mkdir(parents=True, exist_ok=True)

    master = render_icon(256, rounded_bg=True)
    master.save(out_dir / "vocabolt.png", format="PNG")

    tray = render_icon(64, rounded_bg=True)
    tray.save(out_dir / "vocabolt_tray.png", format="PNG")

    sizes = [16, 24, 32, 48, 64, 128, 256]
    images = [render_icon(sz, rounded_bg=True) for sz in sizes]
    images[-1].save(
        out_dir / "vocabolt.ico",
        format="ICO",
        sizes=[(sz, sz) for sz in sizes],
        append_images=images[:-1],
    )
    print(f"Generated icons in {out_dir}")


if __name__ == "__main__":
    main()
