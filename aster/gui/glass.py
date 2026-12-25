"""Windows 11 液态玻璃窗口辅助：DWM 亚克力系统背景 + 无边框标题栏 + 边缘缩放。

Windows 11 (22H2+) 下使用 DWMWA_SYSTEMBACKDROP_TYPE=TRANSIENTWINDOW（亚克力式系统背景）
与 DWMWA_WINDOW_CORNER_PREFERENCE=ROUND，让 DWM 绘制真实的系统材质、原生圆角与阴影；
在 Windows 10 或调用失败时，MainWindow 会回退到自绘的圆角玻璃底板。
"""

from __future__ import annotations

import ctypes
import sys
from typing import Optional

from PySide6.QtCore import QEvent, QPoint, Qt
from PySide6.QtWidgets import QFrame

IS_WINDOWS = sys.platform == "win32"

DWMWA_USE_IMMERSIVE_DARK_MODE = 20
DWMWA_WINDOW_CORNER_PREFERENCE = 33
DWMWA_SYSTEMBACKDROP_TYPE = 38

DWMWCP_ROUND = 2
DWMSBT_TRANSIENTWINDOW = 3

WM_NCHITTEST = 0x0084
HTCLIENT = 1
HTLEFT = 10
HTRIGHT = 11
HTTOP = 12
HTTOPLEFT = 13
HTTOPRIGHT = 14
HTBOTTOM = 15
HTBOTTOMLEFT = 16
HTBOTTOMRIGHT = 17


def _dwm_attr(hwnd: int, attr: int, value: int) -> bool:
    if not IS_WINDOWS:
        return False
    try:
        from ctypes import wintypes as wt

        dwm = ctypes.windll.dwmapi
        dwm.DwmSetWindowAttribute.argtypes = [wt.HWND, wt.DWORD, ctypes.c_void_p, wt.DWORD]
        dwm.DwmSetWindowAttribute.restype = ctypes.c_long
        v = ctypes.c_int(int(value))
        return int(dwm.DwmSetWindowAttribute(wt.HWND(hwnd), attr, ctypes.byref(v), ctypes.sizeof(v))) == 0
    except Exception:
        return False


def apply_system_backdrop(hwnd: int, dark: bool) -> bool:
    """启用 Windows 11 系统背景（亚克力式）、原生圆角与深浅色。返回是否成功。"""
    if not IS_WINDOWS or not hwnd:
        return False
    try:
        # 系统背景需要 Windows 11 22H2 (build 22621) 及以上
        if sys.getwindowsversion().build < 22621:  # type: ignore[attr-defined]
            return False
    except Exception:
        pass
    ok = _dwm_attr(hwnd, DWMWA_SYSTEMBACKDROP_TYPE, DWMSBT_TRANSIENTWINDOW)
    _dwm_attr(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, DWMWCP_ROUND)
    set_backdrop_dark(hwnd, dark)
    return bool(ok)


def set_backdrop_dark(hwnd: int, dark: bool) -> None:
    if not IS_WINDOWS or not hwnd:
        return
    _dwm_attr(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, 1 if dark else 0)
    # 深浅色切换时重新提醒 DWM 刷新亚克力材质
    _dwm_attr(hwnd, DWMWA_SYSTEMBACKDROP_TYPE, DWMSBT_TRANSIENTWINDOW)


class TitleBar(QFrame):
    """可拖动的无边框标题栏：按住拖动、双击最大化/还原。"""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setObjectName("TitleBar")
        self.setFixedHeight(52)

    def mousePressEvent(self, event) -> None:  # noqa: N802
        if event.button() == Qt.MouseButton.LeftButton:
            # 标题栏里的自绘交互控件必须由自己处理按下；即便有事件冒泡也不抢成窗口拖动。
            child = self.childAt(event.position().toPoint())
            if child is not None and child.objectName() in ("SchemeSwitch", "ThemeSwitch"):
                event.accept()
                return
            win = self.window()
            handle = win.windowHandle()
            if handle is not None and not win.isMaximized() and hasattr(handle, "startSystemMove"):
                if handle.startSystemMove():
                    event.accept()
                    return
            elif handle is not None and win.isMaximized():
                # 最大化状态拖动：先还原再移动（保持简单：还原窗口）
                win.showNormal()
                event.accept()
                return
        super().mousePressEvent(event)

    def mouseDoubleClickEvent(self, event) -> None:  # noqa: N802
        if event.button() == Qt.MouseButton.LeftButton:
            win = self.window()
            toggle = getattr(win, "toggle_maximize", None)
            if callable(toggle):
                toggle()
                event.accept()
                return
        super().mouseDoubleClickEvent(event)


def hit_test_window(win, message) -> Optional[int]:
    """在 WM_NCHITTEST 中返回边缘缩放命中值；不在边缘返回 None。"""
    try:
        from ctypes import wintypes as wt

        address = int(message)
        msg = wt.MSG.from_address(address)
        if msg.message != WM_NCHITTEST:
            return None
        x = ctypes.c_short(msg.lParam & 0xFFFF).value
        y = ctypes.c_short((msg.lParam >> 16) & 0xFFFF).value
        local = win.mapFromGlobal(QPoint(x, y))
        if win.isMaximized():
            return None
        border = 7
        w, h = win.width(), win.height()
        on_left = local.x() < border
        on_right = local.x() >= w - border
        on_top = local.y() < border
        on_bottom = local.y() >= h - border
        if on_top and on_left:
            return HTTOPLEFT
        if on_top and on_right:
            return HTTOPRIGHT
        if on_bottom and on_left:
            return HTBOTTOMLEFT
        if on_bottom and on_right:
            return HTBOTTOMRIGHT
        if on_left:
            return HTLEFT
        if on_right:
            return HTRIGHT
        if on_top:
            return HTTOP
        if on_bottom:
            return HTBOTTOM
    except Exception:
        return None
    return None
