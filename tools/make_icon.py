"""Generate the Aster 4.0 air-ink brand icons (PNG + ICO + Android legacy)."""

from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "assets"
OUT.mkdir(parents=True, exist_ok=True)


def star_points(cx: float, cy: float, outer: float, inner: float, points: int = 4) -> list[tuple[float, float]]:
    result = []
    for i in range(points * 2):
        angle = -math.pi / 2 + i * math.pi / points
        radius = outer if i % 2 == 0 else inner
        result.append((cx + math.cos(angle) * radius, cy + math.sin(angle) * radius))
    return result


def make_icon(size: int = 1024, maskable: bool = False) -> Image.Image:
    """Air-glass tile with an ink star and one jade orbital dot."""
    scale = 4
    s = size * scale

    bg = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    top = (247, 248, 250)
    mid = (228, 236, 244)
    bottom = (227, 240, 234)
    px = bg.load()
    for y in range(s):
        t = y / max(1, s - 1)
        if t < 0.62:
            k = t / 0.62
            color = tuple(int(top[i] + (mid[i] - top[i]) * k) for i in range(3))
        else:
            k = (t - 0.62) / 0.38
            color = tuple(int(mid[i] + (bottom[i] - mid[i]) * k) for i in range(3))
        for x in range(s):
            px[x, y] = (*color, 255)

    glow = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((int(-s * 0.15), int(-s * 0.30), int(s * 1.0), int(s * 0.72)), fill=(255, 255, 255, 120))
    gd.ellipse((int(s * 0.42), int(s * 0.45), int(s * 1.18), int(s * 1.08)), fill=(227, 240, 234, 90))
    glow = glow.filter(ImageFilter.GaussianBlur(int(s * 0.10)))
    bg.alpha_composite(glow)

    radius = int(s * (0.30 if maskable else 0.24))
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s - 1, s - 1), radius=radius, fill=255)
    bg.putalpha(mask)

    draw = ImageDraw.Draw(bg, "RGBA")
    cx = cy = s / 2
    ink = (17, 17, 20, 255)
    ink_soft = (17, 17, 20, 92)
    jade = (26, 158, 111, 255)

    orbit = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    od = ImageDraw.Draw(orbit)
    od.ellipse(
        (int(cx - s * 0.36), int(cy - s * 0.15), int(cx + s * 0.36), int(cy + s * 0.15)),
        outline=ink_soft,
        width=max(2, int(s * 0.007)),
    )
    orbit = orbit.rotate(-26, resample=Image.BICUBIC, center=(cx, cy))
    bg.alpha_composite(orbit)

    orbit2 = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    od2 = ImageDraw.Draw(orbit2)
    od2.ellipse(
        (int(cx - s * 0.24), int(cy - s * 0.09), int(cx + s * 0.24), int(cy + s * 0.09)),
        outline=(17, 17, 20, 52),
        width=max(1, int(s * 0.005)),
    )
    orbit2 = orbit2.rotate(48, resample=Image.BICUBIC, center=(cx, cy))
    bg.alpha_composite(orbit2)

    outer = s * (0.27 if maskable else 0.31)
    inner = outer * 0.25
    draw = ImageDraw.Draw(bg, "RGBA")
    draw.polygon(star_points(cx, cy, outer, inner), fill=ink)

    dot = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dot)
    dx, dy = cx + s * 0.225, cy - s * 0.085
    r = s * 0.028
    dd.ellipse((dx - r, dy - r, dx + r, dy + r), fill=jade)
    bg.alpha_composite(dot)

    return bg.resize((size, size), Image.LANCZOS)


def make_round_icon(size: int = 192) -> Image.Image:
    icon = make_icon(size)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    icon.putalpha(mask)
    return icon


def make_foreground(size: int = 512) -> Image.Image:
    """Transparent adaptive-icon foreground: ink star, orbit and jade dot."""
    scale = 4
    s = size * scale
    fg = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    cx = cy = s / 2
    ink = (17, 17, 20, 255)
    ink_soft = (17, 17, 20, 105)
    jade = (26, 158, 111, 255)

    orbit = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    od = ImageDraw.Draw(orbit)
    od.ellipse(
        (int(cx - s * 0.33), int(cy - s * 0.135), int(cx + s * 0.33), int(cy + s * 0.135)),
        outline=ink_soft,
        width=max(2, int(s * 0.0065)),
    )
    orbit = orbit.rotate(-26, resample=Image.BICUBIC, center=(cx, cy))
    fg.alpha_composite(orbit)

    orbit2 = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    od2 = ImageDraw.Draw(orbit2)
    od2.ellipse(
        (int(cx - s * 0.22), int(cy - s * 0.08), int(cx + s * 0.22), int(cy + s * 0.08)),
        outline=(17, 17, 20, 52),
        width=max(1, int(s * 0.0045)),
    )
    orbit2 = orbit2.rotate(48, resample=Image.BICUBIC, center=(cx, cy))
    fg.alpha_composite(orbit2)

    outer = s * 0.245
    inner = outer * 0.25
    ImageDraw.Draw(fg, "RGBA").polygon(star_points(cx, cy, outer, inner), fill=ink)

    dot = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dot)
    dx, dy = cx + s * 0.195, cy - s * 0.07
    r = s * 0.024
    dd.ellipse((dx - r, dy - r, dx + r, dy + r), fill=jade)
    fg.alpha_composite(dot)
    return fg.resize((size, size), Image.LANCZOS)


def write_android_icons() -> None:
    res = ROOT / "android" / "app" / "src" / "main" / "res"
    fg = make_foreground(512)
    (res / "drawable-nodpi").mkdir(parents=True, exist_ok=True)
    fg.save(res / "drawable-nodpi" / "aster_star_fg.png", optimize=True)
    make_icon(512).save(res / "drawable-nodpi" / "aster_star.png", optimize=True)

    theme = Image.open(OUT / "aster.png").convert("RGBA")
    for density, size in {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }.items():
        folder = res / density
        folder.mkdir(parents=True, exist_ok=True)
        theme.resize((size, size), Image.LANCZOS).save(folder / "ic_launcher.png", optimize=True)
        round_icon = make_round_icon(size)
        round_icon.save(folder / "ic_launcher_round.png", optimize=True)


def write_android_legacy_icons() -> None:
    write_android_icons()


if __name__ == "__main__":
    icon = make_icon(1024)
    icon.save(OUT / "aster.png")
    make_icon(512).save(OUT / "aster-512.png")
    make_icon(192).save(OUT / "aster-192.png")
    make_icon(512, maskable=True).save(OUT / "aster-maskable-512.png")
    icon.save(
        OUT / "aster.ico",
        sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
    )
    write_android_legacy_icons()
    print("icons written to", OUT)
