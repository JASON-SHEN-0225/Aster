"""Render the shared Aster mark from one vector master with Qt. No external fonts or downloads."""

from __future__ import annotations

import io
import shutil
from pathlib import Path

from PIL import Image
from PySide6.QtCore import QByteArray, QBuffer, QIODevice, Qt
from PySide6.QtGui import QImage, QPainter
from PySide6.QtSvg import QSvgRenderer

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "assets"
RES = ROOT / "android/app/src/main/res"
WEB = ROOT / "aster/webui/icons"
SITE = ROOT / "website/assets/img"
INK = "#14171E"
PAPER = "#FAFBFF"
MARK = (
    "M7 49L32 19Q36 14 42 14H85L72 30H45L29 49Z "
    "M15 86L28 70H55L71 51H93L68 81Q64 86 58 86Z "
    "M26 62L46 38H74L54 62Z"
)


def svg(radius: int = 24, scale: float = .66, foreground: bool = False) -> str:
    rect = "" if foreground else f'<rect width="100" height="100" rx="{radius}" fill="{INK}"/>'
    inset = 50 * (1 - scale)
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 100 100">\n'
        f'  {rect}\n  <path fill="{PAPER}" transform="translate({inset:g} {inset:g}) scale({scale})" d="{MARK}"/>\n'
        '</svg>\n'
    )


def raster(size: int, **kwargs) -> Image.Image:
    # Supersample small sizes so the diagonals stay legible in the notification area.
    dimension = max(512, size * 2)
    canvas = QImage(dimension, dimension, QImage.Format.Format_ARGB32_Premultiplied)
    canvas.fill(Qt.GlobalColor.transparent)
    renderer = QSvgRenderer(QByteArray(svg(**kwargs).encode()))
    assert renderer.isValid()
    with QPainter(canvas) as painter:
        renderer.render(painter)
    buf = QBuffer()
    buf.open(QIODevice.OpenModeFlag.WriteOnly)
    canvas.save(buf, "PNG")
    result = Image.open(io.BytesIO(bytes(buf.data()))).convert("RGBA")
    return result.resize((size, size), Image.Resampling.LANCZOS)


def vector(size: int, tile: bool) -> str:
    body = ""
    if tile:
        body = (
            f'  <path android:fillColor="{INK}" android:pathData="M24,0 H76 Q100,0 100,24 V76 Q100,100 76,100 H24 Q0,100 0,76 V24 Q0,0 24,0 Z"/>\n'
            '  <group android:scaleX="0.66" android:scaleY="0.66" android:translateX="17" android:translateY="17">\n'
        )
    body += f'  <path android:fillColor="#FFFFFFFF" android:pathData="{MARK}"/>\n'
    if tile:
        body += '  </group>\n'
    return (
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{size}dp" android:height="{size}dp" android:viewportWidth="100" android:viewportHeight="100">\n'
        + body + '</vector>\n'
    )


def main() -> None:
    for size, name in ((1024, "aster.png"), (512, "aster-512.png"), (192, "aster-192.png")):
        raster(size).save(OUT / name, optimize=True)
    raster(512, radius=0).save(OUT / "aster-maskable-512.png")
    raster(512).save(OUT / "aster.ico", sizes=[(n,n) for n in (16,24,32,48,64,128,256)])
    for name in ("prism.svg", "icon.svg"):
        (WEB / name).write_text(svg(), encoding="utf8")
    for name in ("192", "512", "maskable-512"):
        shutil.copyfile(OUT / f"aster-{name}.png", WEB / f"icon-{name}.png")
    if SITE.is_dir():
        shutil.copyfile(WEB / "prism.svg", SITE / "prism.svg")
        shutil.copyfile(OUT / "aster.ico", SITE.parents[1] / "favicon.ico")
    (RES / "drawable/aster_prism.xml").write_text(vector(96, True), encoding="utf8")
    (RES / "drawable/ic_stat_aster.xml").write_text(vector(24, False), encoding="utf8")
    for name in ("aster_star", "aster_logo"):
        raster(512).save(RES / "drawable-nodpi" / f"{name}.png")
    raster(512, foreground=True, scale=.48).save(RES / "drawable-nodpi/aster_star_fg.png")
    for density, size in zip(("mdpi","hdpi","xhdpi","xxhdpi","xxxhdpi"), (48,72,96,144,192)):
        folder = RES / f"mipmap-{density}"
        raster(size).save(folder / "ic_launcher.png")
        raster(size, radius=50).save(folder / "ic_launcher_round.png")


if __name__ == "__main__":
    main()
