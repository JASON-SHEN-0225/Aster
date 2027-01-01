"""Motion shared by Qt controls. All input distances are measured in logical pixels."""
from __future__ import annotations

import ctypes
import math
import sys
from functools import lru_cache

from PySide6.QtCore import QEasingCurve, QRectF, Qt, QVariantAnimation
from PySide6.QtGui import QColor, QLinearGradient, QPainter, QPen
from PySide6.QtWidgets import QCheckBox, QPushButton, QStyle, QStyleOptionButton

from .theme import palette


@lru_cache(maxsize=1)
def motion_enabled() -> bool:
    if sys.platform == "win32":
        enabled = ctypes.c_int(1)
        if ctypes.windll.user32.SystemParametersInfoW(0x1042, 0, ctypes.byref(enabled), 0):
            return bool(enabled.value)
    return True


class PointerMotion:
    """Filter measured velocity separately from spring motion and destination."""

    def __init__(self):
        self.speed = 0.
        self.age = 0.
        self.drift = 0.
        self.velocity = 0.
        self.strength = 0.

    def move(self, delta: float, dt: float) -> None:
        self.age = 0.
        if dt <= 0:
            return
        speed = max(-24., min(24., delta / dt))
        old = self.speed
        weight = 1. - math.exp(-dt / .020)
        if speed * old < 0 and abs(speed) > 1.:
            self.velocity = self.drift = 0.
            self.speed = speed * weight
            return
        self.speed += weight * (speed - old)
        loss = abs(old) - abs(speed)
        if dt < .065 and loss > 1.5 and abs(speed) < abs(old) * .63:
            self._impulse(math.copysign(loss, old), dt)
            self.speed = speed

    def _impulse(self, speed: float, dt: float) -> None:
        power = max(0., min(1., (abs(speed) - 1.2) / 11.)) * min(1., .036 / max(dt, .001))
        if power > .045:
            self.strength = power
            self.velocity = math.copysign(43. * power, speed)

    def release(self) -> float:
        launch = self.speed * max(0., 1. - self.age / .052)
        self._impulse(self.speed, self.age)
        self.speed = 0.
        return launch

    def step(self, dt: float) -> float:
        self.age += dt
        if self.speed and self.age >= .036:
            self.release()
        if self.velocity or self.drift:
            steps = max(1, math.ceil(dt / .004))
            h = dt / steps
            damping = 2. * (.9 - .42 * self.strength) * math.sqrt(690.)
            for _ in range(steps):
                self.velocity -= (690. * self.drift + damping * self.velocity) * h
                self.drift += self.velocity * h
            if abs(self.drift) < .001 and abs(self.velocity) < .05:
                self.drift = self.velocity = 0.
        return max(-1., min(1., self.drift))


class ActionButton(QPushButton):
    """Paint feedback in the button itself, including during a parent page transition."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self._level = 0.
        self._flash = False
        self._anim = QVariantAnimation(self)
        self._anim.valueChanged.connect(self._advance)
        self.pressed.connect(lambda: self._animate(-1.))
        self.released.connect(lambda: self._animate(.5 if self.underMouse() else 0., release=True))

    def _advance(self, value):
        self._level = value
        self.update()

    def _animate(self, target, release=False):
        if not motion_enabled() or not self.isEnabled():
            return
        self._anim.stop()
        self._flash = release
        self._anim.setDuration(340 if release else 125)
        self._anim.setEasingCurve(QEasingCurve.Type.OutBack if release else QEasingCurve.Type.OutCubic)
        self._anim.setStartValue(min(self._level, -.65) if release else self._level)
        self._anim.setEndValue(float(target))
        self._anim.start()

    def enterEvent(self, event):
        super().enterEvent(event)
        if not self.isDown():
            self._animate(.5)

    def leaveEvent(self, event):
        super().leaveEvent(event)
        self._animate(0.)

    def hideEvent(self, event):
        self._anim.stop()
        self._level = 0.
        self._flash = False
        super().hideEvent(event)

    def paintEvent(self, event):
        if not self.isEnabled() or (self._level == 0. and not self._flash):
            super().paintEvent(event)
            return
        option = QStyleOptionButton()
        self.initStyleOption(option)
        box = QRectF(self.rect())
        center = box.center()
        t = self._level
        painter = QPainter(self)
        try:
            painter.translate(center.x(), center.y() - 1.4 * t)
            painter.scale(1. + min(.04, 4. / max(1., box.width())) * t, 1. + .066 * t)
            painter.translate(-center.x(), -center.y())
            self.style().drawControl(QStyle.ControlElement.CE_PushButton, option, painter, self)
            if self._flash and self.objectName() != "Link" and self._anim.currentTime() < self._anim.duration():
                progress = self._anim.currentTime() / self._anim.duration()
                width = box.width() * .42
                x = box.left() - width + progress * (box.width() + width * 2)
                band = QLinearGradient(x - width, 0, x + width, box.height() * .75)
                for stop, alpha in ((0., 0), (.5, 48), (1., 0)):
                    band.setColorAt(stop, QColor(255, 255, 255, alpha))
                painter.setPen(Qt.PenStyle.NoPen)
                painter.setBrush(band)
                painter.setRenderHint(QPainter.RenderHint.Antialiasing)
                painter.drawRoundedRect(box, box.height() / 2, box.height() / 2)
        finally:
            painter.end()


class PreferenceSwitch(QCheckBox):
    """Retain Qt's accessibility and keyboard behaviour while animating the thumb."""

    def __init__(self, label, theme):
        super().__init__(label)
        self.theme = theme
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setFixedHeight(32)
        self._position = 0.
        self._motion = QVariantAnimation(self)
        self._motion.setDuration(295)
        self._motion.setEasingCurve(QEasingCurve.Type.OutBack)
        self._motion.valueChanged.connect(self._advance)
        self.toggled.connect(self._toggle)

    def _advance(self, value):
        self._position = value
        self.update()

    def _toggle(self, checked):
        self._motion.stop()
        if not self.isVisible() or not motion_enabled():
            self._advance(float(checked))
            return
        self._motion.setStartValue(self._position)
        self._motion.setEndValue(float(checked))
        self._motion.start()

    def hitButton(self, point):
        return self.rect().contains(point)

    def paintEvent(self, event):
        colors = palette(self.theme)
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        if not self.isEnabled():
            painter.setOpacity(.55)
        painter.setPen(QColor(colors["text"]))
        painter.drawText(QRectF(0, 0, self.width()-60, 32),
                         Qt.AlignmentFlag.AlignVCenter | Qt.AlignmentFlag.AlignLeft, self.text())
        x = self.width() - 46.
        painter.setPen(Qt.PenStyle.NoPen)
        painter.setBrush(QColor(colors["accent"]) if self.isChecked() else
                         QColor("#555862" if self.theme == "dark" else "#CCCFD5"))
        painter.drawRoundedRect(QRectF(x, 4, 44, 24), 12, 12)
        extra = 3 * abs(math.sin(self._position * math.pi))
        thumb = QRectF(x+2 + 20*self._position - extra/2, 6, 20+extra, 20)
        painter.setBrush(QColor(0, 0, 0, 28))
        painter.drawRoundedRect(thumb.translated(0, 1), 10, 10)
        painter.setBrush(QColor("#FFFFFF"))
        painter.drawRoundedRect(thumb, 10, 10)
        if self.hasFocus():
            painter.setPen(QPen(QColor(colors["accent"]), 1.))
            painter.setBrush(Qt.BrushStyle.NoBrush)
            painter.drawRoundedRect(QRectF(x-2, 2, 48, 28), 14, 14)
        painter.end()
