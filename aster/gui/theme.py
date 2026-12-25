"""Aster GUI 配色与 Qt 样式表。"""

from __future__ import annotations

import sys
from pathlib import Path

_ASSET_DIR = Path(
    getattr(sys, "_MEIPASS", Path(__file__).resolve().parent.parent.parent)
) / "assets"
_CHEVRON = (_ASSET_DIR / "chevron-down.svg").as_posix()

LIGHT = {
    "bg": "#EEF2F6",
    "bg_alt": "rgba(17, 17, 20, 0.06)",
    "air_ice": "rgba(220, 234, 247, 0.42)",
    "air_mint": "rgba(220, 240, 232, 0.42)",
    "air_silver": "rgba(240, 237, 232, 0.42)",
    "card": "rgba(255, 255, 255, 0.58)",
    "card_alt": "rgba(255, 255, 255, 0.42)",
    "glass": "rgba(255, 255, 255, 0.46)",
    "glass_border": "rgba(255, 255, 255, 0.82)",
    "hero_a": "rgba(255, 255, 255, 0.66)",
    "hero_b": "rgba(255, 255, 255, 0.40)",
    "hero_border": "rgba(255, 255, 255, 0.86)",
    "drop_bg": "rgba(255, 255, 255, 0.24)",
    "text": "#111114",
    "text2": "#5F6067",
    "text3": "#97979E",
    "border": "rgba(17, 17, 20, 0.07)",
    "border_strong": "rgba(17, 17, 20, 0.16)",
    "accent": "#111114",
    "accent_hover": "#2A2A2F",
    "accent_soft": "rgba(17, 17, 20, 0.07)",
    "on_accent": "#FFFFFF",
    "mint": "#1A9E6F",
    "mint_soft": "rgba(26, 158, 111, 0.14)",
    "danger": "#D9480F",
    "danger_soft": "#FCEFE8",
    "success": "#1A9E6F",
    "shadow": "rgba(17, 17, 20, 0.12)",
    "table_bg": "#F8FAFC",
    "table_alt": "#F1F5F9",
    "table_header": "#E4EBF3",
    "table_header_text": "#4B5563",
    "table_border": "#DCE4EE",
}

DARK = {
    "bg": "#0D0D10",
    "bg_alt": "rgba(255, 255, 255, 0.07)",
    "air_ice": "rgba(22, 32, 44, 0.45)",
    "air_mint": "rgba(20, 36, 31, 0.42)",
    "air_silver": "rgba(36, 33, 30, 0.42)",
    "card": "rgba(30, 32, 40, 0.56)",
    "card_alt": "rgba(44, 46, 58, 0.40)",
    "glass": "rgba(26, 28, 36, 0.44)",
    "glass_border": "rgba(255, 255, 255, 0.13)",
    "hero_a": "rgba(40, 42, 54, 0.60)",
    "hero_b": "rgba(28, 30, 40, 0.40)",
    "hero_border": "rgba(255, 255, 255, 0.15)",
    "drop_bg": "rgba(255, 255, 255, 0.04)",
    "text": "#F3F4F6",
    "text2": "#A8A8B0",
    "text3": "#717178",
    "border": "rgba(255, 255, 255, 0.08)",
    "border_strong": "rgba(255, 255, 255, 0.16)",
    "accent": "#F3F4F6",
    "accent_hover": "#FFFFFF",
    "accent_soft": "rgba(255, 255, 255, 0.10)",
    "on_accent": "#111114",
    "mint": "#58C79E",
    "mint_soft": "rgba(88, 199, 158, 0.16)",
    "danger": "#FF8A65",
    "danger_soft": "#3A1D16",
    "success": "#58C79E",
    "shadow": "rgba(0, 0, 0, 0.55)",
    "table_bg": "#14171D",
    "table_alt": "#1A1E26",
    "table_header": "#222936",
    "table_header_text": "#BCC5D2",
    "table_border": "#2C3442",
}


def palette(theme: str) -> dict[str, str]:
    return DARK if theme == "dark" else LIGHT


def build_qss(theme: str) -> str:
    p = palette(theme)
    return f"""
    * {{
        font-family: "Segoe UI Variable", "Segoe UI", "Microsoft YaHei UI", "Microsoft YaHei", sans-serif;
    }}
    QMainWindow, QWidget#Root {{
        background: transparent;
        color: {p['text']};
    }}
    QStatusBar {{
        background: transparent;
        color: {p['text3']};
        font-size: 11.5px;
    }}
    QStatusBar::item {{
        border: 0;
    }}
    QWidget#Content {{
        background: transparent;
    }}
    QWidget {{
        color: {p['text']};
        font-size: 14px;
    }}
    QStackedWidget, QStackedWidget > QWidget {{
        background: transparent;
    }}
    QScrollArea,
    QScrollArea > QWidget > QWidget,
    QScrollArea > QWidget#qt_scrollarea_viewport {{
        background: transparent;
    }}
    QFrame#TitleBar {{
        background: transparent;
    }}
    QFrame#NavCapsule {{
        background: {p['glass']};
        border: 1px solid {p['glass_border']};
        border-radius: 29px;
    }}
    QLabel#BrandTag {{
        color: {p['text3']};
        font-size: 11.5px;
        font-weight: 550;
        padding: 2px 2px;
        background: transparent;
        border: 0;
    }}
    QLabel {{
        background: transparent;
    }}
    QLabel#BrandName {{
        font-size: 19px;
        font-weight: 700;
        color: {p['text']};
    }}
    QLabel#BrandSub {{
        font-size: 12.5px;
        color: {p['text3']};
        letter-spacing: 2px;
    }}
    QLabel#PhoneState {{
        font-size: 20px;
        font-weight: 700;
        color: {p['text']};
    }}
    QLabel#LocalInfo {{
        font-size: 14.5px;
        font-weight: 550;
        color: {p['text2']};
    }}
    QLabel#PageTitle {{
        font-size: 21px;
        font-weight: 700;
        color: {p['text']};
    }}
    QLabel#PageSub {{
        font-size: 13px;
        color: {p['text3']};
    }}
    QLabel#SectionTitle {{
        font-size: 15px;
        font-weight: 650;
        color: {p['text']};
    }}
    QLabel#Muted {{
        color: {p['text3']};
        font-size: 12.5px;
    }}
    QLabel#Small {{
        color: {p['text3']};
        font-size: 12.5px;
    }}
    QLabel#HeroTitle {{
        font-size: 32px;
        font-weight: 750;
        color: {p['text']};
    }}
    QLabel#GradientTitle {{
        font-family: "Noto Sans SC", "Microsoft YaHei UI", "Segoe UI", sans-serif;
        font-size: 34px;
        font-weight: 700;
        letter-spacing: 0.5px;
        background: transparent;
    }}
    QFrame#HeroCard {{
        background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
            stop:0 {p['hero_a']}, stop:0.62 {p['hero_b']}, stop:1 {p['air_ice']});
        border: 1px solid {p['hero_border']};
        border-radius: 26px;
    }}
    QLabel#HeroLead {{
        font-size: 13px;
        color: {p['text3']};
    }}
    QPushButton {{
        border: 1px solid transparent;
        border-radius: 10px;
        padding: 9px 14px;
        background: transparent;
        color: {p['text2']};
        font-size: 13px;
        font-weight: 600;
    }}
    QPushButton:hover {{
        background: {p['bg_alt']};
        color: {p['text']};
    }}
    QPushButton:pressed {{
        background: {p['border']};
    }}
    QPushButton:focus {{
        outline: none;
    }}
    QPushButton#Primary {{
        background: {p['accent']};
        color: {p['on_accent']};
        padding: 12px 20px;
        font-weight: 650;
        border: 1px solid transparent;
        border-radius: 16px;
    }}
    QPushButton#Primary:hover {{
        background: {p['accent_hover']};
    }}
    QPushButton#Primary:pressed {{
        background: {p['accent_hover']};
    }}
    QPushButton#Primary:disabled {{
        background: {p['border_strong']};
        color: {p['text3']};
        border-color: transparent;
    }}
    QPushButton#Ghost {{
        background: {p['card_alt']};
        border: 1px solid {p['glass_border']};
        color: {p['text2']};
    }}
    QPushButton#Ghost:hover, QPushButton#Ghost:focus {{
        border-color: {p['accent']};
        background: {p['card']};
        color: {p['text']};
    }}
    QPushButton#Ghost:pressed {{
        background: {p['border']};
        border-color: {p['border_strong']};
    }}
    QPushButton#Ghost[copied="true"],
    QPushButton#Ghost[copied="true"]:hover,
    QPushButton#Ghost[copied="true"]:focus {{
        background: {p['mint_soft']};
        border-color: {p['mint']};
        color: {p['mint']};
    }}
    QPushButton#Soft {{
        background: {p['accent_soft']};
        border: 1px solid {p['border']};
        color: {p['text']};
        font-weight: 650;
    }}
    QPushButton#Soft:hover, QPushButton#Soft:focus {{
        background: {p['accent_soft']};
        border-color: {p['accent']};
        color: {p['accent_hover']};
    }}
    QPushButton#Danger {{
        background: {p['danger_soft']};
        border: 1px solid transparent;
        color: {p['danger']};
        font-weight: 650;
    }}
    QPushButton#Danger:hover, QPushButton#Danger:focus {{
        border-color: {p['danger']};
        color: {p['danger']};
    }}
    QPushButton#NavButton {{
        text-align: center;
        padding: 8px 14px;
        border: 1px solid transparent;
        border-radius: 20px;
        color: {p['text2']};
        font-size: 13px;
        font-weight: 600;
        background: transparent;
    }}
    QPushButton#NavButton:hover {{
        background: {p['card_alt']};
        color: {p['text']};
    }}
    QPushButton#NavButton:checked {{
        background: {p['accent']};
        border-color: transparent;
        color: {p['on_accent']};
        font-weight: 650;
    }}
    QPushButton#WinBtn, QPushButton#WinCloseBtn {{
        background: transparent;
        border: 0;
        border-radius: 16px;
        padding: 0;
        color: {p['text2']};
        font-size: 14px;
        font-weight: 500;
    }}
    QPushButton#WinBtn:hover {{
        background: {p['accent_soft']};
        color: {p['text']};
    }}
    QPushButton#WinCloseBtn:hover {{
        background: #E5484D;
        color: #FFFFFF;
    }}
    QFrame#SchemeSwitch {{
        background: {p['card_alt']};
        border: 1px solid {p['glass_border']};
        border-radius: 15px;
    }}
    QPushButton#SchemeOption {{
        min-height: 18px;
        padding: 2px 7px;
        border: 0;
        border-radius: 11px;
        background: transparent;
        color: {p['text3']};
        font-size: 11px;
        font-weight: 650;
    }}
    QPushButton#SchemeOption:hover {{
        background: {p['border']};
        color: {p['text2']};
    }}
    QPushButton#SchemeOption:checked {{
        background: {p['accent_soft']};
        color: {p['accent']};
    }}
    QFrame#Card, QFrame#DeviceCard, QFrame#TransferCard, QFrame#DropZone, QFrame#SettingCard {{
        background: {p['card']};
        border: 1px solid {p['glass_border']};
        border-radius: 22px;
    }}
    QFrame#DropZone {{
        border: 1.5px dashed {p['border_strong']};
        background: {p['drop_bg']};
        border-radius: 24px;
    }}
    QFrame#DropZone[dragging="true"] {{
        border-color: {p['accent']};
        background: {p['accent_soft']};
    }}
    QFrame#DeviceCard[selected="true"] {{
        border: 1.5px solid {p['accent']};
        background: {p['card']};
    }}
    QFrame#DeviceCard:hover {{
        border-color: {p['accent']};
    }}
    QLabel#Pill {{
        background: {p['mint_soft']};
        color: {p['mint']};
        border-radius: 11px;
        padding: 5px 12px;
        font-size: 13px;
        font-weight: 650;
    }}
    QLabel#PillMuted {{
        background: {p['bg_alt']};
        color: {p['text3']};
        border-radius: 11px;
        padding: 5px 12px;
        font-size: 13px;
    }}
    QLineEdit, QTextEdit, QComboBox, QSpinBox {{
        background: {p['card_alt']};
        border: 1px solid {p['border']};
        border-radius: 9px;
        padding: 8px 10px;
        color: {p['text']};
        selection-background-color: {p['accent']};
        selection-color: #FFFFFF;
    }}
    QLineEdit:hover, QTextEdit:hover, QSpinBox:hover {{
        border-color: {p['border_strong']};
    }}
    QLineEdit:focus, QTextEdit:focus, QComboBox:focus, QSpinBox:focus {{
        border-color: {p['accent']};
    }}
    QComboBox {{
        min-height: 22px;
        padding: 8px 38px 8px 12px;
        border-radius: 10px;
        background: {p['card_alt']};
        outline: 0;
    }}
    QComboBox:focus {{
        outline: 0;
        border-color: {p['accent']};
    }}
    QComboBox:hover {{
        border-color: {p['border_strong']};
        background: {p['card']};
    }}
    QComboBox::drop-down {{
        subcontrol-origin: padding;
        subcontrol-position: top right;
        width: 34px;
        border: 0;
        border-left: 1px solid {p['border']};
        border-top-right-radius: 10px;
        border-bottom-right-radius: 10px;
        background: transparent;
    }}
    QComboBox::drop-down:hover {{
        background: {p['accent_soft']};
        border-left-color: {p['accent']};
    }}
    QComboBox::down-arrow {{
        image: url("{_CHEVRON}");
        width: 12px;
        height: 12px;
    }}
    QComboBoxPrivateContainer {{
        background: transparent;
        border: 0;
    }}
    QComboBoxPrivateContainer QFrame {{
        border: 0;
        background: {p['card']};
    }}
    QListView {{
        background: {p['card']};
        border: 0;
        border-radius: 9px;
        padding: 5px;
        outline: 0;
        selection-background-color: {p['accent_soft']};
        selection-color: {p['accent']};
    }}
    QListView::item {{
        min-height: 30px;
        padding: 6px 10px;
        border-radius: 6px;
        color: {p['text2']};
    }}
    QListView::item:hover {{
        background: {p['bg_alt']};
        color: {p['text']};
    }}
    QListView::item:selected {{
        background: {p['accent_soft']};
        color: {p['accent']};
    }}
    QComboBox QAbstractItemView {{
        background: {p['card']};
        border: 0;
        border-radius: 9px;
        padding: 5px;
        outline: 0;
        selection-background-color: {p['accent_soft']};
        selection-color: {p['accent']};
    }}
    QComboBox QAbstractItemView::item {{
        min-height: 30px;
        padding: 6px 10px;
        border-radius: 6px;
        color: {p['text2']};
    }}
    QComboBox QAbstractItemView::item:hover {{
        background: {p['bg_alt']};
        color: {p['text']};
    }}
    QComboBox QAbstractItemView::item:selected {{
        background: {p['accent_soft']};
        color: {p['accent']};
    }}
    QPushButton#Switch {{
        background: {p['border']};
        border-radius: 12px;
        min-width: 42px;
        max-width: 42px;
        min-height: 24px;
        max-height: 24px;
        padding: 0;
    }}
    QPushButton#Switch:checked {{
        background: {p['accent']};
    }}
    QProgressBar {{
        border: 0;
        border-radius: 4px;
        background: {p['bg_alt']};
        min-height: 7px;
        max-height: 7px;
        text-align: center;
        color: transparent;
    }}
    QProgressBar::chunk {{
        border-radius: 4px;
        background: {p['accent']};
    }}
    QScrollArea {{
        border: 0;
        background: transparent;
    }}
    QScrollBar:vertical {{
        background: transparent;
        width: 8px;
        margin: 2px;
    }}
    QScrollBar::handle:vertical {{
        background: {p['border_strong']};
        border-radius: 4px;
        min-height: 30px;
    }}
    QScrollBar::handle:vertical:hover {{
        background: {p['text3']};
    }}
    QScrollBar::add-line:vertical, QScrollBar::sub-line:vertical,
    QScrollBar::add-page:vertical, QScrollBar::sub-page:vertical {{
        background: none;
        height: 0;
    }}
    QScrollBar:horizontal {{
        height: 0;
    }}
    QTableWidget {{
        background-color: {p['table_bg']};
        alternate-background-color: {p['table_alt']};
        color: {p['text']};
        border: 1px solid {p['table_border']};
        border-radius: 14px;
        gridline-color: transparent;
        selection-background-color: {p['accent_soft']};
        selection-color: {p['text']};
        outline: 0;
    }}
    QTableWidget::item {{
        padding: 7px 10px;
        border-bottom: 1px solid {p['table_border']};
    }}
    QTableWidget::item:selected {{
        background: {p['accent_soft']};
        color: {p['text']};
    }}
    QHeaderView {{
        background-color: {p['table_header']};
        border: 0;
    }}
    QHeaderView::section {{
        background-color: {p['table_header']};
        color: {p['table_header_text']};
        border: 0;
        border-bottom: 1px solid {p['table_border']};
        padding: 9px 10px;
        font-size: 12.5px;
        font-weight: 650;
    }}
    QHeaderView::section:hover {{
        background-color: {p['table_header']};
        color: {p['table_header_text']};
    }}
    QTableCornerButton::section {{
        background-color: {p['table_header']};
        border: 0;
    }}
    QMenu {{
        background: {p['card']};
        border: 1px solid {p['border']};
        border-radius: 9px;
        padding: 5px;
    }}
    QMenu::item {{
        padding: 7px 20px;
        border-radius: 6px;
    }}
    QMenu::item:selected {{
        background: {p['accent_soft']};
        color: {p['text']};
    }}
    QToolTip {{
        background: {p['text']};
        color: {p['bg']};
        border: 0;
        padding: 5px 8px;
        border-radius: 5px;
    }}
    QDialog {{
        background: {p['bg']};
        color: {p['text']};
    }}
    QMessageBox {{
        background: {p['bg']};
    }}
    QLabel#Toast {{
        background: {p['text']};
        color: {p['bg']};
        border-radius: 9px;
        padding: 8px 14px;
        font-size: 12.5px;
    }}
    QSplitter::handle {{
        background: {p['border']};
    }}
    QCheckBox {{
        color: {p['text2']};
        spacing: 8px;
    }}
    QCheckBox::indicator {{
        width: 16px;
        height: 16px;
        border: 1px solid {p['border_strong']};
        border-radius: 4px;
        background: {p['card_alt']};
    }}
    QCheckBox::indicator:checked {{
        background: {p['accent']};
        border-color: {p['accent']};
    }}
    """
