"""Refraction of the navigation glyphs inside a moving capsule."""

from functools import lru_cache
from math import hypot

from PIL import Image
from PySide6.QtCore import QRectF, Qt
from PySide6.QtGui import QColor, QImage, QLinearGradient, QPainter, QPainterPath, QPen


@lru_cache(maxsize=48)
def _maps(width: int, height: int, strength: int):
    """Map each RGB channel separately, concentrating dispersion in the curved rim."""
    r = height / 2
    half = width / 2 - r
    amount = strength / 4
    step = max(6, height // 15)
    mesh = ([], [], [], [])

    def point(x, y):
        dx, dy = x - width / 2, y - r
        nx = dx - min(half, max(-half, dx))
        rim = max(0, (hypot(nx, dy) / r - .61) / .39)
        bend = min(1, rim) ** 2 * (.15 + .25 * amount)
        zoom = 1 / (1 + .026 + .09 * amount)
        return (width / 2 + dx * zoom, r + dy * zoom, nx * bend, dy * bend)

    for y in range(0, height, step):
        for x in range(0, width, step):
            right, bottom = min(x + step, width), min(y + step, height)
            corners = point(x, y), point(x, bottom), point(right, bottom), point(right, y)
            for channel, factor in zip(mesh, (.84, 1., 1.16, 1.)):
                quad = tuple(c for u, v, a, b in corners for c in (u - a * factor, v - b * factor))
                channel.append(((x, y, right, bottom), quad))
    return mesh


def draw_lens(painter: QPainter, source: QImage, rect: QRectF, press: float, dark: bool) -> None:
    # Quantize only the sampling grid. The lens outline moves at subpixel precision.
    dpr = source.devicePixelRatio()
    w = round(rect.width() * dpr / 8) * 8
    h = round(rect.height() * dpr / 6) * 6
    x, y = round(rect.center().x() * dpr - w / 2), round(rect.center().y() * dpr - h / 2)
    tile = source.copy(x, y, w, h)
    pixels = Image.frombytes("RGBA", (w, h), bytes(tile.constBits()))
    grids = _maps(w, h, round(press * 4))
    channels = tuple(band.transform((w, h), Image.Transform.MESH, grid, Image.Resampling.BILINEAR)
                     for band, grid in zip(pixels.split(), grids))
    data = Image.merge("RGBA", channels).tobytes()
    lens = QImage(data, w, h, w * 4, QImage.Format.Format_RGBA8888)
    path = QPainterPath()
    radius = rect.height() / 2
    path.addRoundedRect(rect, radius, radius)
    painter.save()
    painter.setClipPath(path)
    painter.setRenderHint(QPainter.RenderHint.SmoothPixmapTransform, True)
    painter.drawImage(rect, lens)
    if press > .01:
        # The two steep sides of the lens catch opposing reflections.
        glint = QLinearGradient(rect.topLeft(), rect.bottomLeft())
        for pos, alpha in ((0., 118), (.043, 28), (.17, 0), (.86, 0), (.96, 26), (1., 116)):
            glint.setColorAt(pos, QColor(226, 244, 255, int(alpha * press)))
        painter.fillPath(path, glint)
    painter.restore()
    rim = QLinearGradient(rect.topLeft(), rect.bottomRight())
    for pos, color in ((0., "#F9FCFF"), (.24, "#91C3FF"), (.48, "#E9FEFF"),
                       (.68, "#ACABFE"), (.85, "#62B9FB"), (1., "#FFFFFF")):
        highlight = QColor(color)
        highlight.setAlpha(int((85 if dark else 124) + 100 * press))
        rim.setColorAt(pos, highlight)
    painter.setBrush(Qt.BrushStyle.NoBrush)
    painter.setPen(QPen(rim, 1 + .55 * press))
    painter.drawPath(path)
    if press > .01:
        bevel = QLinearGradient(rect.topLeft(), rect.bottomLeft())
        for pos, color in ((0., "#84E0FF"), (.06, "#526AE3"), (.34, "#FFFFFF"),
                           (.72, "#EEFBFF"), (.95, "#51B8FF"), (1., "#CEA7FF")):
            c = QColor(color)
            c.setAlpha(int(press * (128 if dark else 110)))
            bevel.setColorAt(pos, c)
        painter.setPen(QPen(bevel, 1.15))
        painter.drawRoundedRect(rect.adjusted(1.6, 1.6, -1.6, -1.6), radius - 1.6, radius - 1.6)

