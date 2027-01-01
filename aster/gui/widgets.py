"""Aster GUI 自绘/组合控件。"""

from __future__ import annotations

import math
import os
from pathlib import Path
from typing import Any, Optional

from PySide6.QtCore import (
    Property,
    QEvent,
    QEasingCurve,
    QElapsedTimer,
    QObject,
    QPointF,
    QPropertyAnimation,
    QRectF,
    QSize,
    Qt,
    QTimer,
    Signal,
)
from PySide6.QtGui import (
    QBrush,
    QColor,
    QFont,
    QImage,
    QLinearGradient,
    QPainter,
    QPainterPath,
    QPen,
    QPixmap,
    QRadialGradient,
)
from PySide6.QtWidgets import (
    QFrame,
    QGraphicsDropShadowEffect,
    QGraphicsOpacityEffect,
    QHBoxLayout,
    QLabel,
    QProgressBar,
    QPushButton,
    QSizePolicy,
    QVBoxLayout,
    QWidget,
)

from .icons import make_icon
from .lens import draw_lens
from .motion import ActionButton, PointerMotion, motion_enabled
from ..util import webui_path
from PySide6.QtSvg import QSvgRenderer
from .theme import palette
from ..util import human_size, human_speed, format_duration


def css_color(value: str, opacity: float = 1.0) -> QColor:
    """把调色板里的 #hex 或 rgba(r, g, b, a) 转成 QColor。"""
    text = str(value).strip()
    if text.startswith("rgba(") and text.endswith(")"):
        parts = [part.strip() for part in text[5:-1].split(",")]
        if len(parts) == 4:
            try:
                r, g, b = (int(float(x)) for x in parts[:3])
                a = float(parts[3])
                return QColor(r, g, b, max(0, min(255, int(a * 255 * opacity))))
            except ValueError:
                pass
    color = QColor(text)
    if opacity < 1.0:
        color.setAlpha(int(color.alpha() * opacity))
    return color


class SchemeSwitch(QFrame):
    """首页左上角的 HTTP / HTTPS 分段开关（带滑动胶囊动画）。"""

    changed = Signal(bool)

    def __init__(self, theme: str = "light", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setObjectName("SchemeSwitch")
        self.setFixedSize(122, 32)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setStyleSheet("background: transparent; border: none;")
        self._theme = theme
        self._prefer = False
        self._knob = 0.0
        self._anim = QPropertyAnimation(self, b"knob", self)
        self._anim.setDuration(285 if motion_enabled() else 0)
        self._anim.setEasingCurve(QEasingCurve.Type.OutBack)
        self._down = False
        self._dragged = False

    def _get_knob(self) -> float:
        return self._knob

    def _set_knob(self, value: float) -> None:
        self._knob = float(value)
        self.update()

    knob = Property(float, _get_knob, _set_knob)

    def set_theme(self, theme: str) -> None:
        self._theme = theme
        self.update()

    def set_prefer(self, prefer: bool, animate: bool = True) -> None:
        prefer = bool(prefer)
        if self._down or (prefer == self._prefer and self._anim.state() == self._anim.State.Running):
            return
        self._prefer = prefer
        target = 1.0 if prefer else 0.0
        self._anim.stop()
        if animate and abs(self._knob - target) > 0.01:
            self._anim.setStartValue(self._knob)
            self._anim.setEndValue(target)
            self._anim.start()
        else:
            self._set_knob(target)

    def _choose(self, prefer: bool) -> None:
        self.set_prefer(prefer)
        self.changed.emit(prefer)

    def mousePressEvent(self, event) -> None:  # noqa: N802
        # 必须消费按下事件：否则会冒泡到 TitleBar 触发窗口拖动，单击永远收不到 release。
        if event.button() == Qt.MouseButton.LeftButton and self.isEnabled():
            self._down = True
            self._dragged = False
            self._start = event.position().x()
            event.accept()
            return
        super().mousePressEvent(event)

    def mouseMoveEvent(self, event) -> None:
        x = event.position().x()
        if self._down and (self._dragged or abs(x - self._start) > 4.):
            self._anim.stop()
            self._dragged = True
            self._set_knob(max(0., min(1., x * 2 / self.width() - .5)))
            event.accept()
            return
        super().mouseMoveEvent(event)

    def mouseReleaseEvent(self, event) -> None:
        if self._down and event.button() == Qt.MouseButton.LeftButton:
            self._down = False
            if self.isEnabled() and (self._dragged or self.rect().contains(event.position().toPoint())):
                self._choose(event.position().x() >= self.width() / 2)
            else:
                self.set_prefer(self._prefer)
            event.accept()
            return
        super().mouseReleaseEvent(event)

    def paintEvent(self, event) -> None:  # noqa: N802
        p = palette(self._theme)
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing, True)
        if not self.isEnabled():
            painter.setOpacity(0.45)
        w, h = float(self.width()), float(self.height())
        track = QRectF(0.7, 0.7, w - 1.4, h - 1.4)
        painter.setPen(QPen(css_color(p["glass_border"]), 1))
        painter.setBrush(css_color(p["card_alt"]))
        painter.drawRoundedRect(track, track.height() / 2, track.height() / 2)

        pad, gap = 2.0, 2.0
        half = (w - pad * 2 - gap) / 2.0
        extra = 2.4 * abs(math.sin(math.pi * self._knob))
        ind = QRectF(pad + (half + gap) * self._knob - extra, pad, half + extra * 2, h - pad * 2)
        border = css_color(p["accent"])
        border.setAlpha(70)
        painter.setPen(QPen(border, 1))
        painter.setBrush(css_color(p["accent_soft"]))
        painter.drawRoundedRect(ind, ind.height() / 2, ind.height() / 2)

        font = QFont("Segoe UI Variable")
        font.setPixelSize(12)
        font.setWeight(QFont.Weight.DemiBold)
        painter.setFont(font)
        for index, label in enumerate(("HTTP", "HTTPS")):
            active = (index == 1) == self._prefer
            color = QColor(p["accent"] if active else p["text3"])
            painter.setPen(color)
            cx = pad + half / 2 + index * (half + gap)
            painter.drawText(
                QRectF(cx - half / 2, 0, half, h),
                Qt.AlignmentFlag.AlignCenter,
                label,
            )
        painter.end()


class WindowButton(QPushButton):
    """自绘的窗口控制按钮（最小化 / 最大化 / 还原 / 关闭）。"""

    def __init__(self, kind: str, theme: str = "light", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self._kind = kind
        self._theme = theme
        self._hover = False
        self.setFixedSize(46, 34)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setFocusPolicy(Qt.FocusPolicy.NoFocus)
        self.setStyleSheet("background: transparent; border: none;")

    def set_theme(self, theme: str) -> None:
        self._theme = theme
        self.update()

    def set_kind(self, kind: str) -> None:
        self._kind = kind
        self.update()

    def enterEvent(self, event) -> None:  # noqa: N802
        self._hover = True
        self.update()
        super().enterEvent(event)

    def leaveEvent(self, event) -> None:  # noqa: N802
        self._hover = False
        self.update()
        super().leaveEvent(event)

    def paintEvent(self, event) -> None:  # noqa: N802
        p = palette(self._theme)
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing, True)
        close = self._kind == "close"
        down = self.isDown()
        hovered = self._hover
        bg: QColor | None = None
        if close and (hovered or down):
            bg = QColor("#C50F1F" if down else "#E81123")
        elif hovered or down:
            bg = css_color(p["border_strong"] if down else p["accent_soft"])
        if bg is not None:
            painter.setPen(Qt.PenStyle.NoPen)
            painter.setBrush(bg)
            painter.drawRoundedRect(QRectF(4, 2, self.width() - 8, self.height() - 4), 8, 8)
        color = QColor("#FFFFFF" if close and (hovered or down) else (p["text"] if hovered or down else p["text2"]))
        pen = QPen(color, 1.5)
        pen.setCapStyle(Qt.PenCapStyle.RoundCap)
        pen.setJoinStyle(Qt.PenJoinStyle.RoundJoin)
        painter.setPen(pen)
        painter.setBrush(Qt.BrushStyle.NoBrush)
        cx, cy = self.width() / 2.0, self.height() / 2.0
        if self._kind == "min":
            painter.drawLine(QPointF(cx - 6, cy + 0.5), QPointF(cx + 6, cy + 0.5))
        elif self._kind == "max":
            painter.drawRoundedRect(QRectF(cx - 6, cy - 6, 12, 12), 1.8, 1.8)
        elif self._kind == "restore":
            r = QRectF(cx - 5, cy - 3.5, 9, 9)
            painter.drawRoundedRect(r, 1.6, 1.6)
            back = QPainterPath()
            bx, by = cx - 3, cy - 6
            back.moveTo(bx, by + 2.5)
            back.lineTo(bx, by + 1.0)
            back.quadTo(bx, by, bx + 1.0, by)
            back.lineTo(bx + 7.0, by)
            back.quadTo(bx + 8.0, by, bx + 8.0, by + 1.0)
            back.lineTo(bx + 8.0, by + 7.0)
            back.quadTo(bx + 8.0, by + 8.0, bx + 7.0, by + 8.0)
            back.lineTo(bx + 6.0, by + 8.0)
            painter.drawPath(back)
        else:
            painter.drawLine(QPointF(cx - 6, cy - 6), QPointF(cx + 6, cy + 6))
            painter.drawLine(QPointF(cx + 6, cy - 6), QPointF(cx - 6, cy + 6))
        painter.end()


def mix_color(a: QColor, b: QColor, t: float) -> QColor:
    """在两个颜色之间线性插值，t 可略微越界（用于弹簧过冲）。"""
    t = max(0.0, min(1.0, float(t)))
    return QColor(
        int(a.red() + (b.red() - a.red()) * t),
        int(a.green() + (b.green() - a.green()) * t),
        int(a.blue() + (b.blue() - a.blue()) * t),
        int(a.alpha() + (b.alpha() - a.alpha()) * t),
    )


class NavTabButton(QPushButton):
    """保留按钮语义和几何，图文由父控件统一绘制到两个采样层。"""

    def __init__(self, label, icon_id, page, theme, parent):
        super().__init__(label, parent)
        self.page = page
        self.icon_id = icon_id
        self.setCheckable(True)
        self.setFixedSize(98, 50)
        self.setAccessibleName(label)
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)

    def paintEvent(self, event) -> None:
        pass


class BottomNav(QFrame):
    """底部悬浮胶囊导航：拖动跟手 + 松手惯性 + Tab 栏随动 + 点按“放大→滑行→缩小”。"""

    pageSelected = Signal(int)

    # 鼠标松开后的飞行弹簧：保留轻微惯性过冲，但在到达目标后迅速收口并提交切换。
    _FLY_K = 595.0
    _FLY_Z = 0.66
    _PANEL_MAX = 5.0
    _DRAG_THRESHOLD = 6.0
    _EDGE = 40.0

    def __init__(
        self,
        items: list[tuple[str, str, int]],
        current: int = 0,
        theme: str = "light",
        parent: Optional[QWidget] = None,
    ):
        super().__init__(parent)
        self.setObjectName("NavCapsule")
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, True)
        self.setMouseTracking(True)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self._theme = theme
        self._index = int(current)
        self._indicator = float(current)
        self._ind_target = float(current)
        self._ind_vel = 0.0
        self._press = 0.0
        self._press_target = 0.0
        self._press_vel = 0.0
        self._panel_target = 0.0
        self._panel_shift = 0.0
        self._panel_vel = 0.0
        self._mode = "idle"  # idle / pressed / wait_grow / dragging / flying_tap / flying_drag / flying_external
        self._pending_slot = -1
        self._gesture_elapsed = 0.0
        self._flight_elapsed = 0.0
        self._press_start_x = 0.0
        self._last_x = 0.0
        self._drag_accum = 0.0
        self._press_slot = -1
        self._hover_index = -1
        self._preview_index = -1
        self._motion = PointerMotion()
        self._sample_time = QElapsedTimer()
        self._clock = QElapsedTimer()
        self._timer = QTimer(self)
        self._timer.setTimerType(Qt.TimerType.PreciseTimer)
        self._timer.setInterval(12)
        self._samples = None
        self._sample_key = None
        self.setFixedHeight(86)
        self._timer.timeout.connect(self._tick)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(7 + int(self._EDGE), 18, 7 + int(self._EDGE), 18)
        layout.setSpacing(0)
        self.buttons: list[NavTabButton] = []
        for label, icon_id, page in items:
            btn = NavTabButton(label, icon_id, page, theme, self)
            # 指针事件统一由胶囊处理：既可点按也可按住拖动，不再被子按钮截断。
            btn.clicked.connect(lambda _checked=False, i=page: self.pageSelected.emit(i))
            btn.setAttribute(Qt.WidgetAttribute.WA_TransparentForMouseEvents, True)
            btn.setFocusPolicy(Qt.FocusPolicy.NoFocus)
            btn.setCursor(Qt.CursorShape.PointingHandCursor)
            layout.addWidget(btn)
            self.buttons.append(btn)
        self._apply_current()

    # ---- 对外属性 ---------------------------------------------------------
    def _get_indicator(self) -> float:
        return self._indicator

    def _set_indicator(self, value: float) -> None:
        self._indicator = float(value)
        self.update()

    indicator = Property(float, _get_indicator, _set_indicator)

    # ---- 几何与弹簧辅助 ---------------------------------------------------
    def _centers(self) -> list[float]:
        return [
            btn.x() + btn.width() / 2 + self._panel_shift
            for btn in self.buttons
        ]

    def _index_at(self, x: float) -> float:
        if not self.buttons:
            return 0.0
        centers = self._centers()
        if len(centers) < 2:
            return 0.0
        spacing = max(1.0, centers[-1] - centers[0])
        value = (x - centers[0]) / spacing * (len(centers) - 1)
        return max(0.0, min(float(len(centers) - 1), value))

    def _slot_at(self, x: float) -> int:
        if not self.buttons:
            return 0
        centers = self._centers()
        return min(range(len(centers)), key=lambda i: abs(centers[i] - x))

    @staticmethod
    def _spring_step(x: float, v: float, target: float, k: float, zeta: float, dt: float) -> tuple[float, float]:
        # 子步积分，保证 15ms 定时器抖动时仍然稳定。
        steps = max(1, int(dt / 0.004) + 1)
        h = dt / steps
        w = math.sqrt(k)
        c = 2.0 * zeta * w
        for _ in range(steps):
            a = -k * (x - target) - c * v
            v += a * h
            x += v * h
        return x, v

    def _start_timer(self) -> None:
        if not self._timer.isActive():
            self._clock.restart()
            self._timer.start()

    def _set_hover(self, index: int) -> None:
        if index == self._hover_index:
            return
        self._hover_index = index
        self.update()

    def _clear_hover(self) -> None:
        self._set_hover(-1)

    # ---- 指针交互 ---------------------------------------------------------
    def enterEvent(self, event) -> None:  # noqa: N802
        super().enterEvent(event)

    def leaveEvent(self, event) -> None:  # noqa: N802
        if self._mode in ("idle", "flying_external"):
            self._clear_hover()
        super().leaveEvent(event)

    def mousePressEvent(self, event) -> None:  # noqa: N802
        if event.button() != Qt.MouseButton.LeftButton or not self.buttons:
            super().mousePressEvent(event)
            return
        x = float(event.position().x())
        self._panel_target = 0.0
        self._press_start_x = x
        self._motion = PointerMotion()
        self._sample_time.start()
        self._last_x = x
        self._drag_accum = 0.0
        self._press_slot = self._slot_at(x)
        self._pending_slot = -1
        self._set_preview(-1)
        self._mode = "pressed"
        self._ind_target = self._indicator  # 新按下会取消上一次滑行，并从当前位置继续
        self._ind_vel = 0.0
        self._press_target = 1.0
        self._press = max(self._press, 0.32)
        self.update()
        self._gesture_elapsed = 0.0
        self._flight_elapsed = 0.0
        self._clear_hover()
        self._start_timer()
        event.accept()

    def mouseMoveEvent(self, event) -> None:  # noqa: N802
        x = float(event.position().x())
        if self._mode == "pressed":
            if abs(x - self._press_start_x) >= self._DRAG_THRESHOLD:
                self._mode = "dragging"
                self._last_x = self._press_start_x
                self._drag_accum = 0.0
            else:
                super().mouseMoveEvent(event)
                return
        if self._mode == "dragging":
            dx = x - self._last_x
            elapsed = self._sample_time.nsecsElapsed() / 1e9
            self._sample_time.restart()
            self._motion.move(dx / self.buttons[0].width(), max(.001, elapsed))
            self._last_x = x
            self._drag_accum = max(-self._PANEL_MAX, min(self._PANEL_MAX, self._drag_accum + dx))
            self._panel_target = self._drag_accum
            self._ind_target = self._index_at(x)
            event.accept()
            return
        if self._mode == "idle":
            self._set_hover(self._slot_at(x))
        super().mouseMoveEvent(event)

    def mouseReleaseEvent(self, event) -> None:  # noqa: N802
        if event.button() != Qt.MouseButton.LeftButton:
            super().mouseReleaseEvent(event)
            return
        if self._mode == "pressed":
            slot = self._press_slot
            if slot < 0 or slot == self._index:
                self._mode = "idle"
                self._ind_target = float(self._index)
                self._press_target = 0.0
                self._set_preview(-1)
            else:
                self._pending_slot = slot
                self._mode = "wait_grow"
                self._flight_elapsed = 0.0
        elif self._mode == "dragging":
            launch = self._motion.release()
            predicted = self._index_at(float(event.position().x())) + max(-.36, min(.36, launch * .045))
            self._ind_vel = max(-7., min(7., .48 * launch))
            slot = round(max(0., min(len(self.buttons) - 1, predicted)))
            self._pending_slot = slot
            self._ind_target = float(slot)
            self._mode = "flying_drag"
            self._press_target = 0.
            if slot != self._index:
                self._index = slot
                self.sync_checked(slot)
                self.pageSelected.emit(slot)
            self._flight_elapsed = 0.0
            self._panel_target = 0.0
        self._start_timer()
        event.accept()

    # ---- 物理循环 ---------------------------------------------------------
    def _tick(self) -> None:
        dt = self._clock.restart() / 1000.0
        if dt <= 0.0:
            dt = 0.016
        dt = min(dt, 0.04)
        self._motion.step(dt)
        self._gesture_elapsed += dt
        self._flight_elapsed += dt

        # 1) 按压放大/缩小弹簧：触摸瞬间快速弹开，落位后用回弹收拢。
        grow = self._press_target > 0.5
        k_p, z_p = (1850.0, 0.82) if grow else (520.0, 0.64)
        self._press, self._press_vel = self._spring_step(
            self._press, self._press_vel, self._press_target, k_p, z_p, dt
        )
        self._press = max(0.0, min(1.0, self._press))
        if grow and self._press >= 0.999:
            self._press = 1.0
            self._press_vel = 0.0

        # 2) 指示器弹簧：拖动时柔和跟手，松手/点按时保留速度产生惯性过冲。
        if self._mode == "dragging":
            # A slow pointer needs tight tracking. A sharp stop adds an independent
            # spring displacement, never an extra tab selection.
            k_i, z_i = 3900., .87
        elif self._mode in ("pressed", "wait_grow"):
            k_i, z_i = 420.0, 1.0
        elif self._mode in ("flying_tap", "flying_drag"):
            k_i, z_i = self._FLY_K, self._FLY_Z
        elif self._mode == "flying_external":
            k_i, z_i = 220.0, 0.68
        else:
            k_i, z_i = 320.0, 0.9
        self._indicator, self._ind_vel = self._spring_step(
            self._indicator, self._ind_vel, self._ind_target, k_i, z_i, dt
        )
        # 允许在首尾槽位外少量过冲，松手/停下时有可见的惯性回弹；不改变目标槽位。
        self._indicator = max(-0.08, min(float(len(self.buttons) - 1) + 0.08, self._indicator))
        # 镜片滑过哪个 Tab，就临时点亮那个 Tab 的图标/文字，保证大镜片覆盖处始终清晰可读。
        if self._mode in ("dragging", "flying_tap", "flying_drag"):
            self._set_preview(int(round(self._indicator)))

        # 3) Tab 栏（胶囊内的按钮行）向拖动方向小范围让位，松手回弹。
        if self._mode == "dragging":
            k_s, z_s = 420.0, 0.72
        else:
            k_s, z_s = 260.0, 0.64
        self._panel_shift, self._panel_vel = self._spring_step(
            self._panel_shift, self._panel_vel, self._panel_target, k_s, z_s, dt
        )


        # 4) 状态机推进
        if self._mode == "wait_grow":
            if self._press >= 0.90 or self._gesture_elapsed >= 0.09:
                slot = self._pending_slot
                if 0 <= slot < len(self.buttons):
                    self._ind_target = float(slot)
                    self._ind_vel += 1.8 if slot > self._indicator else -1.8
                self._mode = "flying_tap"
                self._flight_elapsed = 0.0
        elif self._mode in ("flying_tap", "flying_drag"):
            arrived = (
                abs(self._indicator - self._ind_target) < 0.08
                and self._flight_elapsed > 0.06
            )
            # 到达附近就提交：先切页并开始收拢放大态，不再等弹簧完全衰减（旧逻辑近 1 秒）。
            if arrived or self._flight_elapsed > 0.24:
                self._finish_flight(commit=True)
        elif self._mode == "flying_external":
            arrived = abs(self._indicator - self._ind_target) < 0.012 and abs(self._ind_vel) < 0.3
            if arrived:
                self._indicator = self._ind_target
                self._ind_vel = 0.0
                self._mode = "idle"
                self._press_target = 0.0
        elif self._mode == "idle":
            settled = (
                self._motion.drift == 0.
                and self._press < 0.006
                and abs(self._press_vel) < 0.08
                and abs(self._panel_shift) < 0.05
                and abs(self._panel_vel) < 0.5
                and abs(self._indicator - self._ind_target) < 0.002
                and abs(self._ind_vel) < 0.05
            )
            if settled:
                self._press = 0.0
                self._press_vel = 0.0
                self._panel_shift = 0.0
                self._panel_vel = 0.0
                self._indicator = self._ind_target
                self._ind_vel = 0.0
                self._timer.stop()
        self.update()

    def _finish_flight(self, commit: bool) -> None:
        target = self._pending_slot
        self._mode = "idle"
        self._press_target = 0.0
        self._pending_slot = -1
        self._preview_index = -1
        if commit and 0 <= target < len(self.buttons):
            changed = target != self._index
            self._index = target
            self._apply_active()
            if changed:
                self.pageSelected.emit(target)
        self.update()

    # ---- 选中状态 ---------------------------------------------------------
    def set_current(self, index: int) -> None:
        if index < 0 or index >= len(self.buttons):
            return
        if index == self._index:
            self.sync_checked(index)
            return
        self._pending_slot = -1
        self._press_target = 0.0
        self._panel_target = 0.0
        self._preview_index = -1
        self._index = index
        self._ind_target = float(index)
        self._mode = "flying_external"
        self._flight_elapsed = 0.0
        self._apply_active()
        self._start_timer()

    def _apply_current(self) -> None:
        self._timer.stop()
        self._mode = "idle"
        self._pending_slot = -1
        self._preview_index = -1
        self._indicator = float(self._index)
        self._ind_target = float(self._index)
        self._ind_vel = 0.0
        self._press = 0.0
        self._press_target = 0.0
        self._press_vel = 0.0
        self._panel_target = 0.0
        self._panel_shift = 0.0
        self._panel_vel = 0.0

        self._apply_active()

    def _apply_active(self) -> None:
        display = self._preview_index if 0 <= self._preview_index < len(self.buttons) else self._index
        for i, btn in enumerate(self.buttons):
            btn.setChecked(i == display)

    def _set_preview(self, index: int) -> None:
        if index < 0 or index >= len(self.buttons):
            index = -1
        if index == self._preview_index:
            return
        self._preview_index = index
        self._apply_active()

    def set_theme(self, theme: str) -> None:
        self._theme = theme
        self._sample_key = None
        self.update()

    def sync_checked(self, index: int) -> None:
        for i, btn in enumerate(self.buttons):
            btn.setChecked(i == index)

    def _layers(self):
        """Create neutral and tinted copies at display resolution, once per layout."""
        dpr = max(1.5, min(2., self.devicePixelRatioF()))
        key = (self._theme, self.size(), dpr, tuple(btn.x() for btn in self.buttons))
        if key == self._sample_key:
            return self._samples
        p = palette(self._theme)
        dark = self._theme == "dark"
        w, h = self.width(), self.height()
        samples = []
        for tinted in (False, True):
            image = QImage(round(w*dpr), round(h*dpr), QImage.Format.Format_RGBA8888 if tinted
                           else QImage.Format.Format_ARGB32_Premultiplied)
            image.setDevicePixelRatio(dpr)
            image.fill(Qt.GlobalColor.transparent)
            brush = QPainter(image)
            brush.setRenderHint(QPainter.RenderHint.Antialiasing)
            if tinted:
                grad = QLinearGradient(0, 0, 0, h)
                for stop, color in zip((0., .16, .5, .87, 1.),
                        ("#252933", "#394351", "#2D3643", "#303843", "#15191E") if dark else
                        ("#BBD8FD", "#EEF7FF", "#DDEEFF", "#E1EEFF", "#AECFFD")):
                    grad.setColorAt(stop, QColor(color))
                # Only tint the real dock below the lens. Preserve alpha beyond its rim.
                brush.setOpacity(.80 if dark else .92)
                brush.setPen(QPen(QColor(255, 255, 255, 175), 1.1))
                brush.setBrush(grad)
                brush.drawRoundedRect(QRectF(self._EDGE, h/2 - 31, w - 2*self._EDGE, 62), 31, 31)
                brush.setOpacity(1.)
            color = p["accent"] if tinted else p["text2"]
            font = QFont(self.font())
            font.setPixelSize(12)
            font.setWeight(QFont.Weight.DemiBold if tinted else QFont.Weight.Medium)
            brush.setFont(font)
            brush.setPen(QColor(color))
            for btn in self.buttons:
                cx = btn.x() + btn.width() / 2
                icon = make_icon(btn.icon_id, color, 24).pixmap(QSize(22, 22), dpr)
                brush.drawPixmap(QPointF(cx - 11, h/2 - 20), icon)
                brush.drawText(QRectF(cx - 42, h/2 + 3, 84, 18), Qt.AlignmentFlag.AlignCenter, btn.text())
            brush.end()
            samples.append(image)
        self._samples, self._sample_key = samples, key
        return samples

    def paintEvent(self, event) -> None:
        if not self.buttons:
            return
        dark = self._theme == "dark"
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        painter.translate(self._panel_shift, 0.)
        w, h = self.width(), self.height()
        dock = QRectF(self._EDGE, h/2 - 31, w - 2*self._EDGE, 62)
        painter.setPen(QPen(QColor(255,255,255,50 if dark else 240), 1.2))
        painter.setBrush(QColor(34,35,39,222) if dark else QColor(255,255,255,214))
        painter.drawRoundedRect(dock, 31, 31)
        if 0 <= self._hover_index < len(self.buttons) and self._mode == "idle":
            painter.setPen(Qt.PenStyle.NoPen)
            painter.setBrush(css_color(palette(self._theme)["bg_alt"]))
            painter.drawRoundedRect(QRectF(self.buttons[self._hover_index].geometry()), 25, 25)
        row, tinted = self._layers()
        press = self._press
        drift = self._motion.drift if motion_enabled() else 0.
        velocity = min(1., abs(self._ind_vel) / 11.)
        slot = self.buttons[0].width()
        pos = max(-.075, min(len(self.buttons) - .925, self._indicator + .19*drift))
        cx = self.buttons[0].x() + slot * (.5 + pos)
        pw = slot * (.97 + .30 * press + .27 * velocity + .12 * abs(drift))
        pw = min(pw, 2 * min(cx - 6., w - cx - 6.))
        ph = 52 + 23 * press - 6 * velocity - 4 * abs(drift)
        lens = QRectF(cx - pw/2, (h - ph)/2, pw, ph)
        # Omit the original glyphs under the refracted layer to avoid double images.
        cutout = QPainterPath()
        cutout.addRect(QRectF(self.rect()))
        cutout.addRoundedRect(lens, ph/2, ph/2)
        painter.save()
        painter.setClipPath(cutout)
        painter.drawImage(QPointF(), row)
        painter.setPen(Qt.PenStyle.NoPen)
        painter.setBrush(QColor(5, 25, 61, 28 if dark else 16))
        painter.drawRoundedRect(lens.translated(0, 1.7), ph/2, ph/2)
        painter.restore()
        draw_lens(painter, tinted, lens, press, dark)
        painter.end()


class ThemeSwitch(QFrame):
    """顶栏右上角的浅色 / 深色开关（果冻滑块 + 墨色圆形填充）。"""

    changed = Signal(bool)

    def __init__(self, theme: str = "light", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setObjectName("ThemeSwitch")
        self.setFixedSize(64, 30)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setToolTip("切换浅色 / 深色")
        self._dark = theme == "dark"
        self._knob = 1.0 if self._dark else 0.0
        self._fill = 1.0 if self._dark else 0.0
        self._press = 0.0
        self._knob_anim = QPropertyAnimation(self, b"knob", self)
        self._down = self._dragged = False
        self._motion = PointerMotion()
        self._sample_time = QElapsedTimer()
        self._frame_time = QElapsedTimer()
        self._tick = QTimer(self)
        self._tick.setInterval(12)
        self._tick.setTimerType(Qt.TimerType.PreciseTimer)
        self._tick.timeout.connect(self._advance_motion)
        self._knob_anim.setDuration(315 if motion_enabled() else 0)
        self._knob_anim.setEasingCurve(QEasingCurve.Type.OutBack)
        self._press_anim = QPropertyAnimation(self, b"press", self)
        self._press_anim.setDuration(130)
        self._press_anim.setEasingCurve(QEasingCurve.Type.OutCubic)
        self._icons: dict[tuple[str, str], QPixmap] = {}

    def _icon(self, name: str, color: str, size: int) -> QPixmap:
        key = (name, color)
        pixmap = self._icons.get(key)
        if pixmap is None:
            pixmap = make_icon(name, color, size).pixmap(size, size)
            self._icons[key] = pixmap
        return pixmap

    def _get_knob(self) -> float:
        return self._knob

    def _set_knob(self, value: float) -> None:
        self._knob = float(value)
        self.update()

    knob = Property(float, _get_knob, _set_knob)

    def _advance_motion(self):
        dt = max(.001, min(.05, self._frame_time.restart() / 1000.))
        self._motion.step(dt)
        self.update()
        if not (self._motion.speed or self._motion.drift or self._motion.velocity):
            self._tick.stop()

    def _get_fill(self) -> float:
        return self._fill

    def _set_fill(self, value: float) -> None:
        self._fill = max(0.0, min(1.0, float(value)))
        self.update()

    fill = Property(float, _get_fill, _set_fill)

    def _get_press(self) -> float:
        return self._press

    def _set_press(self, value: float) -> None:
        self._press = float(value)
        self.update()

    press = Property(float, _get_press, _set_press)

    def is_dark(self) -> bool:
        return self._dark

    def set_dark(self, dark: bool, animate: bool = True) -> None:
        dark = bool(dark)
        target = 1.0 if dark else 0.0
        if dark == self._dark and not self._down and (abs(self._knob - target) < .01 or self._knob_anim.state() == self._knob_anim.State.Running):
            return
        self._dark = dark
        self._knob_anim.stop()
        self._set_fill(target)
        if animate:
            self._knob_anim.setStartValue(self._knob)
            self._knob_anim.setEndValue(target)
            self._knob_anim.start()
        else:
            self._set_knob(target)

    def _start_press(self, target: float, duration: int, curve: QEasingCurve.Type) -> None:
        self._press_anim.stop()
        self._press_anim.setDuration(duration if motion_enabled() else 0)
        self._press_anim.setEasingCurve(curve)
        self._press_anim.setStartValue(self._press)
        self._press_anim.setEndValue(target)
        self._press_anim.start()

    def mousePressEvent(self, event) -> None:  # noqa: N802
        if event.button() == Qt.MouseButton.LeftButton:
            self._down = True
            self._dragged = False
            self._start = self._last_x = event.position().x()
            self._motion = PointerMotion()
            self._sample_time.start()
            self._tick.stop()
            self._start_press(1.0, 100, QEasingCurve.Type.OutCubic)
            # 阻止事件冒泡到可拖动标题栏，保证桌面端鼠标单击即可切换主题。
            event.accept()
            return
        super().mousePressEvent(event)

    def mouseMoveEvent(self, event) -> None:
        x = event.position().x()
        if self._down and (self._dragged or abs(x - self._start) > 4):
            self._dragged = True
            self._knob_anim.stop()
            travel = self.width() - 28.
            if motion_enabled():
                dt = max(.001, self._sample_time.nsecsElapsed() / 1e9)
                self._sample_time.restart()
                self._motion.move((x - self._last_x) / travel, dt)
                self._last_x = x
                if not self._tick.isActive():
                    self._frame_time.start()
                    self._tick.start()
            self._set_knob(max(0., min(1., (x - 14.) / travel)))
            event.accept()
            return
        super().mouseMoveEvent(event)

    def mouseReleaseEvent(self, event) -> None:
        if self._down and event.button() == Qt.MouseButton.LeftButton:
            self._down = False
            self._motion.release()
            self._start_press(0.0, 340, QEasingCurve.Type.OutBack)
            if self._dragged or self.rect().contains(event.position().toPoint()):
                target = self._knob >= .5 if self._dragged else not self._dark
                changed = self._dark != target
                self.set_dark(target)
                if changed:
                    self.changed.emit(target)
            event.accept()
            return
        super().mouseReleaseEvent(event)

    def paintEvent(self, event) -> None:  # noqa: N802
        p = palette("dark" if self._dark else "light")
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing, True)
        painter.setRenderHint(QPainter.RenderHint.TextAntialiasing, True)
        w, h = float(self.width()), float(self.height())
        track = QRectF(0.8, 3.0, w - 1.6, h - 6.0)
        radius = track.height() / 2.0
        cy = h / 2.0
        knob_d = 22.0
        travel = w - knob_d - 6.0
        x = 3.0 + travel * self._knob
        drift = self._motion.drift
        cx = max(13., min(w - 13., x + knob_d / 2.0 + 6. * drift))

        # 轨道
        path = QPainterPath()
        path.addRoundedRect(track, radius, radius)
        painter.save()
        painter.setClipPath(path)
        base = QColor(42, 42, 47, 235) if self._dark else QColor(17, 17, 20, 20)
        painter.fillPath(path, base)
        # 墨色（主题色）圆形从滑块中心向外扩张填充
        if self._fill > 0.001:
            fill_r = (w * 1.08) * self._fill
            mint = QColor("#1779ED")
            glow = QRadialGradient(QPointF(cx, cy - knob_d * 0.25), max(1.0, fill_r))
            glow.setColorAt(0.0, QColor(mint.red(), mint.green(), mint.blue(), 255))
            glow.setColorAt(0.72, QColor(mint.red(), mint.green(), mint.blue(), 250))
            glow.setColorAt(1.0, QColor(mint.red(), mint.green(), mint.blue(), 232))
            painter.setPen(Qt.PenStyle.NoPen)
            painter.setBrush(glow)
            painter.drawEllipse(QPointF(cx, cy), fill_r, fill_r)
        painter.restore()
        # 轨道描边
        border_alpha = 96 if self._dark or self._fill > 0.5 else 200
        painter.setPen(QPen(QColor(255, 255, 255, border_alpha), 1.0))
        painter.setBrush(Qt.BrushStyle.NoBrush)
        painter.drawRoundedRect(track, radius, radius)

        # 太阳 / 月亮图标
        icon_t = max(0.0, min(1.0, self._fill))
        icon_color = mix_color(QColor(p["text3"]), QColor("#FFFFFF"), icon_t)
        sun_icon = self._icon("sun", icon_color.name(), 14)
        moon_icon = self._icon("moon", icon_color.name(), 13)
        painter.drawPixmap(int(9), int(cy - 7), sun_icon)
        painter.drawPixmap(int(w - 9 - 13), int(cy - 6.5), moon_icon)

        # 果冻滑块：按下时横向拉伸、纵向略扁；释放 OutBack 回弹
        press = self._press
        energy = min(1., abs(self._motion.speed) / 14. + abs(drift))
        stretch = max(.82, min(1.38, 1. + .15 * press + .2 * energy))
        squash = max(.84, min(1.08, 1. - .07 * press - .085 * energy))
        rx = (knob_d / 2.0) * stretch
        ry = (knob_d / 2.0) * squash
        painter.setPen(Qt.PenStyle.NoPen)
        shadow = QColor(10, 20, 40, 32)
        painter.setBrush(shadow)
        painter.drawEllipse(QPointF(cx, cy + 2.0), rx, ry)
        knob_grad = QLinearGradient(cx, cy - ry, cx, cy + ry)
        knob_grad.setColorAt(0.0, QColor("#FFFFFF"))
        knob_grad.setColorAt(1.0, QColor("#F2F4F7"))
        painter.setBrush(knob_grad)
        painter.setPen(QPen(QColor(255, 255, 255, 150), 0.8))
        painter.drawEllipse(QPointF(cx, cy), rx, ry)
        painter.end()


class HeroLogo(QWidget):
    """Shared vector emblem, with a quiet halo on the file drop surface."""

    def __init__(self, theme="light", parent=None):
        super().__init__(parent)
        self.setFixedSize(240, 138)
        self._theme = theme
        self._lift = 0.
        self._enter = QPropertyAnimation(self, b"lift", self)
        self._enter.setDuration(360 if motion_enabled() else 0)
        self._enter.setEasingCurve(QEasingCurve.Type.OutBack)
        self._renderer = QSvgRenderer(str(webui_path() / "icons" / "prism.svg"), self)

    def set_theme(self, theme):
        self._theme = theme
        self.update()

    def _set_lift(self, value):
        self._lift = value
        self.update()

    lift = Property(float, lambda self: self._lift, _set_lift)

    def focus(self, level):
        self._enter.stop()
        self._enter.setStartValue(self._lift)
        self._enter.setEndValue(level)
        self._enter.start()

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        side = self.height() * (.615 + .068 * self._lift)
        painter.translate(self.width()/2, self.height()/2 - 5 * self._lift)
        box = QRectF(-side/2, -side/2, side, side)
        painter.setPen(Qt.PenStyle.NoPen)
        for i in range(1, 9):
            painter.setBrush(QColor(0, 20, 54, 6 if self._theme == "light" else 12))
            painter.drawRoundedRect(box.adjusted(-i, 0, i, i).translated(0, 3 + i * .35),
                                    side*.24+i, side*.24+i)
        self._renderer.render(painter, box)
        if self._theme == "dark":
            painter.setBrush(Qt.BrushStyle.NoBrush)
            painter.setPen(QPen(QColor(255, 255, 255, 48), 1))
            painter.drawRoundedRect(box, side*.24, side*.24)
        painter.end()


class Toast(QLabel):
    """浮在主窗口底部的轻提示。单个实例复用，避免 Qt 对象销毁后回调。"""

    def __init__(self, parent: QWidget, message: str, kind: str = "info"):
        super().__init__(message, parent)
        self.setObjectName("Toast")
        self.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.setWordWrap(True)
        self.setMaximumWidth(460)
        self.adjustSize()
        self._effect = QGraphicsOpacityEffect(self)
        self.setGraphicsEffect(self._effect)
        self._effect.setOpacity(0.0)
        self._anim = QPropertyAnimation(self._effect, b"opacity", self)
        self._anim.setDuration(180)
        self._anim.setStartValue(0.0)
        self._anim.setEndValue(1.0)
        self._anim.setEasingCurve(QEasingCurve.Type.OutCubic)
        self._anim.finished.connect(self._anim_finished)
        self._hide_timer = QTimer(self)
        self._hide_timer.setSingleShot(True)
        self._hide_timer.timeout.connect(self._fade_out)
        self.show_message(message)

    def show_message(self, message: str) -> None:
        self.setText(message)
        self.adjustSize()
        self._hide_timer.stop()
        self._anim.stop()
        self._effect.setOpacity(0.0)
        self._anim.setStartValue(0.0)
        self._anim.setEndValue(1.0)
        self._anim.setDuration(180)
        self._anim.start()
        self._hide_timer.start(2600)

    def _fade_out(self) -> None:
        self._hide_timer.stop()
        if not self.isVisible():
            return
        self._anim.stop()
        self._anim.setDuration(260)
        self._anim.setStartValue(self._effect.opacity())
        self._anim.setEndValue(0.0)
        self._anim.start()

    def _anim_finished(self) -> None:
        if self._effect.opacity() <= 0.01:
            self.hide()

    def reposition(self) -> None:
        parent = self.parentWidget()
        if not parent:
            return
        self.adjustSize()
        x = (parent.width() - self.width()) // 2
        y = parent.height() - self.height() - 108
        self.move(max(10, x), max(10, y))


class DropZone(QFrame):
    filesDropped = Signal(list)

    def __init__(self, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setObjectName("DropZone")
        self.setAcceptDrops(True)
        self.setMinimumHeight(185)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        layout = QVBoxLayout(self)
        layout.setContentsMargins(0, 0, 0, 0)
        layout.setSpacing(4)
        self.logo = HeroLogo()
        self.title = QLabel("拖放文件或文件夹")
        self.title.setObjectName("GradientTitle")
        self.title.setAlignment(Qt.AlignmentFlag.AlignCenter)
        layout.addStretch()
        layout.addWidget(self.logo, 0, Qt.AlignmentFlag.AlignCenter)
        layout.addWidget(self.title)
        layout.addStretch()

    def enterEvent(self, event):
        self.logo.focus(.55)
        super().enterEvent(event)

    def leaveEvent(self, event):
        self.logo.focus(0.)
        super().leaveEvent(event)

    def _set_drag(self, value: bool) -> None:
        self.logo.focus(1. if value else 0.)
        self.title.setText("松开以添加" if value else "拖放文件或文件夹")
        self.setProperty("dragging", value)
        self.style().unpolish(self)
        self.style().polish(self)

    def dragEnterEvent(self, event) -> None:  # noqa: N802
        if event.mimeData().hasUrls():
            event.acceptProposedAction()
            self._set_drag(True)
        else:
            event.ignore()

    def dragLeaveEvent(self, event) -> None:  # noqa: N802
        self._set_drag(False)

    def dropEvent(self, event) -> None:  # noqa: N802
        self._set_drag(False)
        paths = []
        for url in event.mimeData().urls():
            local = url.toLocalFile()
            if local and os.path.exists(local):
                paths.append(local)
        if paths:
            self.filesDropped.emit(paths)
            event.acceptProposedAction()

    def mousePressEvent(self, event) -> None:  # noqa: N802
        if event.button() == Qt.MouseButton.LeftButton:
            self.filesDropped.emit([])
        super().mousePressEvent(event)


class DeviceCard(QFrame):
    clicked = Signal(dict)

    def __init__(self, peer: dict[str, Any], theme: str = "light", parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setObjectName("DeviceCard")
        self.peer = peer
        self.theme = theme
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setMinimumWidth(270)
        self.setMaximumWidth(320)
        self.setMinimumHeight(84)
        self.setSizePolicy(QSizePolicy.Policy.Expanding, QSizePolicy.Policy.Fixed)
        self._selected = False
        layout = QHBoxLayout(self)
        layout.setContentsMargins(14, 13, 14, 13)
        layout.setSpacing(11)

        self.avatar = QLabel()
        self.avatar.setFixedSize(44, 44)
        self.avatar.setAlignment(Qt.AlignmentFlag.AlignCenter)
        layout.addWidget(self.avatar, 0, Qt.AlignmentFlag.AlignTop)

        info = QVBoxLayout()
        info.setSpacing(2)
        self.name = QLabel()
        self.name.setStyleSheet("font-size: 14.5px; font-weight: 650;")
        self.name.setMaximumWidth(155)
        self.name.setSizePolicy(QSizePolicy.Policy.Ignored, QSizePolicy.Policy.Preferred)
        self.name.setWordWrap(False)
        self.addr = QLabel()
        self.addr.setObjectName("Muted")
        self.addr.setMaximumWidth(165)
        self.addr.setSizePolicy(QSizePolicy.Policy.Ignored, QSizePolicy.Policy.Preferred)
        self.addr.setWordWrap(False)
        self.type_label = QLabel()
        self.type_label.setObjectName("Muted")
        self.type_label.setStyleSheet("font-size: 12px;")
        self.type_label.setSizePolicy(QSizePolicy.Policy.Ignored, QSizePolicy.Policy.Preferred)
        info.addWidget(self.name)
        info.addWidget(self.addr)
        info.addWidget(self.type_label)
        layout.addLayout(info, 1)

        self.status = QLabel()
        self.status.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.status.setFixedHeight(26)
        layout.addWidget(self.status, 0, Qt.AlignmentFlag.AlignTop)
        self.update_peer(peer, theme)

    def update_peer(self, peer: dict[str, Any], theme: str) -> None:
        self.peer = peer
        self.theme = theme
        online = bool(peer.get("online", True))
        is_web = str(peer.get("device_type") or "") == "web"
        name = str(peer.get("alias") or peer.get("name") or "未知设备")
        self.name.setText(self.name.fontMetrics().elidedText(name, Qt.TextElideMode.ElideRight, 135))
        self.name.setToolTip(name)
        client = str(peer.get("client") or "web").lower()
        if is_web:
            if client == "apk":
                addr = str(peer.get("ip") or "局域网")
                self.type_label.setText("Android 手机")
            else:
                addr = str(peer.get("ip") or "局域网")
                self.type_label.setText("网页端设备")
            icon_id = "phone"
        else:
            addr = f"{peer.get('ip') or '—'}:{peer.get('port') or '—'}"
            platform = str(peer.get("platform") or "").strip()
            self.type_label.setText(platform or "电脑")
            icon_id = "monitor"
        self.addr.setText(self.addr.fontMetrics().elidedText(addr, Qt.TextElideMode.ElideRight, 127))
        self.addr.setToolTip(addr)
        p = palette(theme)
        icon_color = p["accent"] if online else p["text3"]
        self.avatar.setPixmap(make_icon(icon_id, icon_color, 24).pixmap(24, 24))
        self.avatar.setStyleSheet(
            f"background: {p['accent_soft'] if online else p['bg_alt']}; border-radius: 12px;"
        )
        self.status.setText("在线" if online else "离线")
        self.status.setStyleSheet(
            f"background:{p['mint_soft'] if online else p['bg_alt']}; color:{p['mint'] if online else p['text3']};"
            "border-radius:11px; padding:2px 10px; font-size:14px; font-weight:650;"
        )
        self.set_selected(self._selected)

    def set_selected(self, selected: bool) -> None:
        self._selected = selected
        self.setProperty("selected", selected)
        self.style().unpolish(self)
        self.style().polish(self)

    def mousePressEvent(self, event) -> None:  # noqa: N802
        if event.button() == Qt.MouseButton.LeftButton:
            self.clicked.emit(self.peer)
        super().mousePressEvent(event)


class ProgressOrb(QWidget):
    """Circular progress matching the 4.0 native/WebUI orb."""

    def __init__(self, theme: str, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self._theme = theme
        self._pct = 0.0
        self._status = "active"
        self.setFixedSize(64, 64)

    def set_progress(self, pct: float, status: str, theme: str) -> None:
        self._pct = max(0.0, min(100.0, float(pct)))
        self._status = status
        self._theme = theme
        self.update()

    def paintEvent(self, _event) -> None:  # noqa: N802
        p = palette(self._theme)
        if self._status == "completed":
            colour = QColor(p["mint"])
        elif self._status in ("failed", "rejected"):
            colour = QColor(p["danger"])
        else:
            colour = QColor(p["accent"])
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing, True)
        rect = QRectF(8.0, 8.0, 48.0, 48.0)
        track = QColor(p["text3"])
        track.setAlpha(55)
        pen = QPen(track, 4.0)
        pen.setCapStyle(Qt.PenCapStyle.RoundCap)
        painter.setPen(pen)
        painter.drawArc(rect, 0, 360 * 16)
        pen.setColor(colour)
        painter.setPen(pen)
        span = int(-360 * 16 * self._pct / 100.0)
        painter.drawArc(rect, 90 * 16, span)
        font = QFont(self.font())
        font.setPointSizeF(10.0 if self._pct >= 10 else 11.0)
        font.setWeight(QFont.Weight.DemiBold)
        painter.setFont(font)
        painter.setPen(colour)
        text = f"{self._pct:.0f}%"
        painter.drawText(self.rect(), Qt.AlignmentFlag.AlignCenter, text)
        painter.end()


class TransferCard(QFrame):
    cancelClicked = Signal(str)

    def __init__(self, transfer: dict[str, Any], theme: str, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.setObjectName("TransferCard")
        self.transfer = transfer
        self.theme = theme
        self.setMinimumHeight(92)
        layout = QVBoxLayout(self)
        layout.setContentsMargins(15, 13, 15, 13)
        layout.setSpacing(7)

        top = QHBoxLayout()
        top.setSpacing(10)
        self.icon = QLabel()
        self.icon.setFixedSize(34, 34)
        self.icon.setAlignment(Qt.AlignmentFlag.AlignCenter)
        top.addWidget(self.icon)
        heading = QVBoxLayout()
        heading.setSpacing(1)
        self.title = QLabel()
        self.title.setStyleSheet("font-size: 14px; font-weight: 650;")
        self.sub = QLabel()
        self.sub.setObjectName("Muted")
        heading.addWidget(self.title)
        heading.addWidget(self.sub)
        top.addLayout(heading, 1)
        self.status = QLabel()
        self.status.setObjectName("PillMuted")
        self.status.hide()
        self.orb = ProgressOrb(theme)
        top.addWidget(self.orb)
        self.cancel = ActionButton("取消")
        self.cancel.setObjectName("Ghost")
        self.cancel.setFixedHeight(28)
        self.cancel.setStyleSheet("padding: 3px 9px; font-size: 11px;")
        self.cancel.clicked.connect(lambda: self.cancelClicked.emit(str(self.transfer.get("id") or "")))
        self.cancel.hide()
        layout.addLayout(top)

        foot = QHBoxLayout()
        foot.setContentsMargins(0, 0, 0, 0)
        foot.setSpacing(8)
        self.stats = QLabel()
        self.stats.setObjectName("Small")
        foot.addWidget(self.stats, 1)
        foot.addWidget(self.cancel)
        layout.addLayout(foot)
        self.update_transfer(transfer, theme)

    def update_transfer(self, transfer: dict[str, Any], theme: str) -> None:
        if theme != self.theme:
            self.theme = theme
        self.transfer = transfer
        p = palette(theme)
        status = str(transfer.get("status") or "active")
        direction = str(transfer.get("direction") or "out")
        files = transfer.get("files") or []
        total = int(transfer.get("total_bytes") or 0)
        done = int(transfer.get("done_bytes") or 0)
        pct = (done / total * 100) if total else (100 if status == "completed" else 0)
        is_in = direction == "in"
        peer = (transfer.get("peer") or {}).get("alias") or "电脑"
        if files:
            title = files[0].get("name") or "文件"
            if len(files) > 1:
                title = f"{title} 等 {len(files)} 个文件"
        else:
            title = "文本"
        self.title.setText(("接收自 " if is_in else "发送到 ") + str(peer))
        self.sub.setText(title)
        self.title.setToolTip(title)
        self.icon.setPixmap(
            make_icon("download" if is_in else "upload", p["accent"], 19).pixmap(19, 19)
        )
        self.icon.setStyleSheet(f"background:{p['accent_soft']}; border-radius:9px;")
        labels = {
            "waiting": "等待确认",
            "pending": "待接收",
            "active": "传输中",
            "uploading": "上传中",
            "verifying": "校验中",
            "finalizing": "写入中",
            "completed": "已完成",
            "failed": "失败",
            "rejected": "已拒绝",
            "cancelled": "已取消",
        }
        self.status.setText(labels.get(status, status))
        if status == "completed":
            self.status.setStyleSheet(
                f"background:{p['mint_soft']}; color:{p['mint']}; border-radius:11px; padding:2px 10px; font-size:14px; font-weight:650;"
            )
        elif status in ("failed", "rejected"):
            self.status.setStyleSheet(
                f"background:{p['danger_soft']}; color:{p['danger']}; border-radius:11px; padding:2px 10px; font-size:14px; font-weight:650;"
            )
        elif status in ("waiting", "pending"):
            self.status.setStyleSheet(
                f"background:{p['bg_alt']}; color:{p['text3']}; border-radius:11px; padding:2px 10px; font-size:14px; font-weight:650;"
            )
        else:
            self.status.setStyleSheet(
                f"background:{p['accent_soft']}; color:{p['accent']}; border-radius:11px; padding:2px 10px; font-size:14px; font-weight:650;"
            )
        self.orb.set_progress(pct, status, theme)
        speed = float(transfer.get("speed") or 0)
        avg_speed = float(transfer.get("avg_speed") or speed)
        eta = transfer.get("eta")
        if status == "completed":
            stats = f"完成 · {human_size(total)}"
            if avg_speed > 0:
                stats += f"  ·  {human_speed(avg_speed)}"
        elif status in ("failed", "rejected"):
            stats = str(transfer.get("error") or "传输失败")
        elif status in ("waiting", "pending"):
            stats = "等待对方确认…"
        elif status == "verifying":
            stats = "正在校验完整性…"
        else:
            stats = f"{human_size(done)} / {human_size(total)}"
            if speed > 0:
                stats += f"  ·  {human_speed(speed)}"
            if eta:
                stats += f"  ·  剩余 {format_duration(eta)}"
        self.stats.setText(stats)
        self.cancel.setVisible(
            status in ("waiting", "pending", "active", "uploading", "verifying")
        )


class FileRow(QFrame):
    removeClicked = Signal(str)

    def __init__(self, path: str, size: int, theme: str, parent: Optional[QWidget] = None):
        super().__init__(parent)
        self.path = path
        self.setMinimumHeight(42)
        p = palette(theme)
        layout = QHBoxLayout(self)
        layout.setContentsMargins(10, 6, 8, 6)
        layout.setSpacing(9)
        icon = QLabel()
        self.file_icon = icon
        self._kind = "folder" if Path(path).is_dir() else "text"
        layout.addWidget(icon)
        labels = QVBoxLayout()
        labels.setSpacing(0)
        name = QLabel(Path(path).name or path)
        name.setStyleSheet("font-size: 12.5px; font-weight: 550;")
        name.setToolTip(path)
        meta = QLabel(human_size(size) if size else "文件夹")
        meta.setObjectName("Small")
        labels.addWidget(name)
        labels.addWidget(meta)
        layout.addLayout(labels, 1)
        btn = ActionButton()
        btn.setObjectName("Ghost")
        btn.setFixedSize(26, 26)
        self.remove_button = btn
        btn.setStyleSheet("padding:0;")
        btn.clicked.connect(lambda: self.removeClicked.emit(path))
        layout.addWidget(btn)
        self.setObjectName("FileRow")
        self.set_theme(theme)

    def set_theme(self, theme):
        p = palette(theme)
        self.file_icon.setPixmap(make_icon(self._kind, p["text3"], 16).pixmap(16, 16))
        self.remove_button.setIcon(make_icon("close", p["text3"], 13))
        self.setStyleSheet(f"QFrame#FileRow {{ border-bottom: 1px solid {p['border']}; }}")


class EmptyHint(QWidget):
    def __init__(self, icon_id: str, title: str, sub: str, theme: str, parent: Optional[QWidget] = None):
        super().__init__(parent)
        p = palette(theme)
        layout = QVBoxLayout(self)
        layout.setContentsMargins(20, 34, 20, 34)
        layout.setSpacing(7)
        layout.setAlignment(Qt.AlignmentFlag.AlignCenter)
        icon = QLabel()
        self._icon_id = icon_id
        self.icon = icon
        self.set_theme(theme)
        icon.setAlignment(Qt.AlignmentFlag.AlignCenter)
        t = QLabel(title)
        t.setAlignment(Qt.AlignmentFlag.AlignCenter)
        t.setStyleSheet("font-size: 14px; font-weight: 600;")
        s = QLabel(sub)
        s.setObjectName("Muted")
        s.setAlignment(Qt.AlignmentFlag.AlignCenter)
        layout.addWidget(icon)
        layout.addWidget(t)
        if sub:
            layout.addWidget(s)

    def set_theme(self, theme):
        self.icon.setPixmap(make_icon(self._icon_id, palette(theme)["text3"], 30).pixmap(30, 30))
