"""Aster GUI 配色与 Qt 样式表。"""

from __future__ import annotations

import sys
from pathlib import Path

_ASSET_DIR = Path(
    getattr(sys, "_MEIPASS", Path(__file__).resolve().parent.parent.parent)
) / "assets"
_CHEVRON = (_ASSET_DIR / "chevron-down.svg").as_posix()

LIGHT = {
    "bg": "#F5F5F7",
    "bg_alt": "rgba(38,53,78,0.055)",
    "air_ice": "rgba(220, 234, 247, 0.42)",
    "air_mint": "rgba(220, 240, 232, 0.42)",
    "air_silver": "rgba(240, 237, 232, 0.42)",
    "card": "rgba(255,255,255,0.92)",
    "card_alt": "rgba(118,128,149,0.09)",
    "glass": "rgba(255, 255, 255, 0.46)",
    "glass_border": "rgba(44,58,84,0.06)",
    "hero_a": "rgba(255, 255, 255, 0.66)",
    "hero_b": "rgba(255, 255, 255, 0.40)",
    "hero_border": "rgba(255, 255, 255, 0.86)",
    "drop_bg": "rgba(255,255,255,0.68)",
    "text": "#1D1D1F",
    "text2": "#484B51",
    "text3": "#696D76",
    "border": "rgba(17, 17, 20, 0.07)",
    "border_strong": "rgba(17, 17, 20, 0.16)",
    "accent": "#0667D1",
    "accent_hover": "#0055B8",
    "accent_soft": "rgba(0,113,227,0.09)",
    "on_accent": "#FFFFFF",
    "mint": "#087B50",
    "mint_soft": "rgba(19,157,97,0.09)",
    "danger": "#C33932",
    "danger_soft": "#FFF0EE",
    "success": "#1A9E6F",
    "shadow": "rgba(17, 17, 20, 0.12)",
    "table_bg": "#FFFFFF",
    "table_alt": "#FAFBFC",
    "table_header": "#F0F2F6",
    "table_header_text": "#4B5563",
    "table_border": "#E5E8EE",
}

DARK = {
    "bg": "#101114",
    "bg_alt": "rgba(220,230,250,0.09)",
    "air_ice": "rgba(22, 32, 44, 0.45)",
    "air_mint": "rgba(20, 36, 31, 0.42)",
    "air_silver": "rgba(36, 33, 30, 0.42)",
    "card": "rgba(34,35,39,0.91)",
    "card_alt": "rgba(193,209,239,0.09)",
    "glass": "rgba(26, 28, 36, 0.44)",
    "glass_border": "rgba(255,255,255,0.085)",
    "hero_a": "rgba(40, 42, 54, 0.60)",
    "hero_b": "rgba(28, 30, 40, 0.40)",
    "hero_border": "rgba(255, 255, 255, 0.15)",
    "drop_bg": "rgba(255, 255, 255, 0.04)",
    "text": "#F5F5F7",
    "text2": "#D2D3D8",
    "text3": "#ADAEB7",
    "border": "rgba(255, 255, 255, 0.08)",
    "border_strong": "rgba(255, 255, 255, 0.16)",
    "accent": "#62AEFF",
    "accent_hover": "#86C1FF",
    "accent_soft": "rgba(60,149,255,0.16)",
    "on_accent": "#071A32",
    "mint": "#59D89C",
    "mint_soft": "rgba(57,201,137,0.12)",
    "danger": "#FF8079",
    "danger_soft": "#3A1D16",
    "success": "#58C79E",
    "shadow": "rgba(0, 0, 0, 0.55)",
    "table_bg": "#202125",
    "table_alt": "#25262B",
    "table_header": "#2B2D32",
    "table_header_text": "#BCC5D2",
    "table_border": "#34353A",
}


def palette(theme: str) -> dict[str, str]:
    return DARK if theme == "dark" else LIGHT


def build_qss(theme: str) -> str:
    p = palette(theme)
    return f"""
    * {{
        font-family: "Segoe UI Variable Text", "MiSans", "Noto Sans SC", "Microsoft YaHei UI", sans-serif;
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
        background: transparent;
        border: none;
        border-radius: 29px;
    }}
    QLabel#BrandTag {{
        color: {p['text3']};
        font-size: 11.5px;
        font-weight: 500;
        padding: 2px 2px;
        background: transparent;
        border: 0;
    }}
    QLabel {{
        background: transparent;
    }}
    QLabel#BrandName {{
        font-size: 19px;
        font-weight: 600;
        color: {p['text']};
    }}
    QLabel#BrandSub {{
        font-size: 13px;
        color: {p['text3']};
        letter-spacing: 2px;
    }}
    QLabel#PhoneState {{
        font-size: 20px;
        font-weight: 600;
        color: {p['text']};
    }}
    QLabel#LocalInfo {{
        font-size: 14px;
        font-weight: 500;
        color: {p['text2']};
    }}
    QPushButton#Link, QPushButton#Link:hover {{
        background: transparent;
        padding: 4px 6px;
        font-size: 13px;
        color: {p['accent']};
    }}
    QPushButton#Link:hover {{ text-decoration: underline; }}
    QLabel#PairCode {{
        color: {p['accent']};
        font-size: 18px;
        font-weight: 600;
        letter-spacing: 3px;
    }}
    QLabel#PhoneConnection {{
        color: {p['text3']};
        font-size: 13px;
        font-weight: 500;
    }}
    QLabel#PhoneConnection[connected="true"] {{ color: {p['mint']}; }}
    QLabel#PageTitle {{
        font-size: 29px;
        font-weight: 550;
        color: {p['text']};
    }}
    QLabel#PageSub {{
        font-size: 13px;
        color: {p['text3']};
    }}
    QLabel#SectionTitle {{
        font-size: 18px;
        font-weight: 500;
        color: {p['text']};
    }}
    QLabel#Muted {{
        color: {p['text3']};
        font-size: 13px;
    }}
    QLabel#Small {{
        color: {p['text3']};
        font-size: 13px;
    }}
    QLabel#HeroTitle {{
        font-size: 32px;
        font-weight: 750;
        color: {p['text']};
    }}
    QLabel#GradientTitle {{
        font-family: "MiSans", "Noto Sans SC", "Microsoft YaHei UI", sans-serif;
        font-size: 25px;
        font-weight: 500;
        letter-spacing: 0.5px;
        background: transparent;
    }}
    QFrame#HeroCard {{
        background: qlineargradient(x1:0, y1:0, x2:0.85, y2:1,
            stop:0 {'#212A39' if theme == 'dark' else '#EAF1FA'},
            stop:0.54 {'#1B2433' if theme == 'dark' else '#F3F8FF'},
            stop:1 {'#23242A' if theme == 'dark' else '#FFFFFF'});
        border: 1px solid {p['glass_border']};
        border-radius: 26px;
    }}
    QLabel#HeroLead {{
        font-size: 13px;
        color: {p['text3']};
    }}
    QPushButton {{
        border: 1px solid transparent;
        border-radius: 16px;
        padding: 8px 14px;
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
        padding: 10px 20px;
        font-weight: 500;
        border: 1px solid transparent;
        border-radius: 19px;
    }}
    QPushButton#Primary:hover {{
        background: {p['accent_hover']};
    }}
    QPushButton#Primary:pressed {{
        background: {p['accent_hover']};
    }}
    QPushButton#Primary:disabled {{
        background: {p['bg_alt']};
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
    QPushButton#Link[copied="true"], QPushButton#Link[copied="true"]:hover,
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
        font-weight: 500;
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
        font-weight: 500;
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
        font-weight: 500;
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
        font-weight: 500;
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
        border: none;
        background: transparent;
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
        border-radius: 14px;
        padding: 4px 11px;
        font-size: 13px;
        font-weight: 500;
    }}
    QLabel#PillMuted {{
        background: {p['bg_alt']};
        color: {p['text3']};
        border-radius: 14px;
        padding: 4px 11px;
        font-size: 13px;
    }}
    QLineEdit, QTextEdit, QComboBox, QSpinBox {{
        background: {p['card_alt']};
        border: 1px solid {p['border']};
        border-radius: 9px;
        padding: 8px 10px;
        color: {p['text']};
        selection-background-color: {p['accent']};
        selection-color: {p['on_accent']};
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
        height: 6px;
        background: transparent;
    }}
    QScrollBar::handle:horizontal {{
        background: {p['border_strong']};
        min-width: 32px;
        border-radius: 3px;
    }}
    QScrollBar::add-line:horizontal, QScrollBar::sub-line:horizontal {{
        width: 0;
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
        font-size: 13px;
        font-weight: 500;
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
        font-size: 13px;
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
