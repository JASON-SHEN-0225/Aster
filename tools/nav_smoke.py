"""Exercise the shipping Qt dock with keyboard-free, offscreen pointer input."""

from __future__ import annotations

import os
import sys
from pathlib import Path

os.environ.setdefault("QT_QPA_PLATFORM", "offscreen")
if os.name == "nt":
    os.environ.setdefault("QT_QPA_FONTDIR", r"C:\Windows\Fonts")
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from PySide6.QtCore import QPoint, Qt
from PySide6.QtTest import QTest
from PySide6.QtWidgets import QApplication

from aster.gui.motion import PointerMotion, motion_enabled
from aster.gui.theme import build_qss
from aster.gui.widgets import BottomNav, ThemeSwitch


def check_inertia() -> None:
    def stop(speed):
        motion = PointerMotion()
        for _ in range(18):
            motion.move(speed * .008, .008)
            motion.step(.008)
        trajectory = [motion.step(.008) for _ in range(90)]
        assert motion.release() == 0., "holding must clear the launch velocity"
        assert trajectory[-1] == 0.
        return trajectory

    fast = stop(12.)
    assert max(fast) > .55 and max(stop(2.)) < .1
    assert stop(-12.) == [-v for v in fast]
    assert not any(stop(.5))
    print("Fast stop, slow stop, direction and hold: OK")


def main() -> None:
    check_inertia()
    app = QApplication([])
    items = [("发送", "upload", 0), ("传输", "refresh", 1), ("历史", "history", 2), ("设置", "settings", 3)]
    nav = BottomNav(items)
    nav.resize(nav.sizeHint())
    changes = []
    nav.pageSelected.connect(changes.append)
    nav.show()
    left = Qt.MouseButton.LeftButton

    def point(i: int) -> QPoint:
        return nav.buttons[i].geometry().center()

    for theme in ("light", "dark"):
        app.setStyleSheet(build_qss(theme))
        nav.set_theme(theme)
        QTest.qWait(50)
        changes.clear()
        QTest.mouseClick(nav, left, pos=point(3))
        QTest.qWait(500)
        assert changes == [3]
        before = nav.grab().toImage()
        QTest.mousePress(nav, left, pos=point(3))
        QTest.qWait(100)
        assert nav.grab().toImage() != before
        for i in (2, 1, 0):
            QTest.mouseMove(nav, point(i))
            QTest.qWait(40)
        QTest.mouseRelease(nav, left, pos=point(0))
        assert changes == [3, 0], "release should switch immediately"
        QTest.qWait(650)
        assert nav.buttons[0].isChecked()
        assert abs(nav.indicator) < .01
        # An interrupted tap must not inject an extra selection after a new pointer-down.
        QTest.mouseClick(nav, left, pos=point(3))
        QTest.qWait(50)
        QTest.mouseClick(nav, left, pos=point(0))
        QTest.qWait(490)
        assert changes == [3, 0] and abs(nav.indicator) < .01
        print(theme, "tap, magnification, drag, interruption: OK")
    nav.close()

    switch = ThemeSwitch()
    switch.show()
    values = []
    switch.changed.connect(values.append)
    QTest.mousePress(switch, left, pos=QPoint(14, 15))
    for x in (20, 29, 36):
        QTest.qWait(9)
        QTest.mouseMove(switch, QPoint(x, 15))
    QTest.qWait(82)
    assert switch._motion.drift > .15 or not motion_enabled()
    assert values == []
    QTest.mouseRelease(switch, left, pos=QPoint(36, 15))
    assert values == [True] and switch._fill == 1.
    QTest.mouseClick(switch, left)
    assert values == [True, False] and switch._fill == 0.
    QTest.qWait(530)
    assert not switch._tick.isActive()
    switch.close()
    print("Theme switch drag, hold and immediate tint: OK")


if __name__ == "__main__":
    main()
