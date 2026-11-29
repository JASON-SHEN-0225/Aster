"""Windows 更新落地：安装版走 Inno Setup，免安装版用一次性替换脚本。

这里不导入 Qt；GUI 只负责下载和用户确认，真正的替换/重启在本模块完成。
"""

from __future__ import annotations

import os
import subprocess
import sys
import tempfile
from pathlib import Path

APP_EXE = "Aster.exe"
AUTO_UPDATE_FLAG = "/ASTERUPDATE"


def frozen_executable() -> Path | None:
    if not getattr(sys, "frozen", False):
        return None
    try:
        return Path(sys.executable).resolve()
    except OSError:
        return None


def _under_program_files(path: Path) -> bool:
    candidates = []
    for name in ("ProgramFiles", "ProgramFiles(x86)", "ProgramW6432"):
        value = os.environ.get(name)
        if value:
            candidates.append(Path(value))
    try:
        resolved = path.resolve()
    except OSError:
        return False
    for root in candidates:
        try:
            resolved.relative_to(root.resolve())
            return True
        except (OSError, ValueError):
            continue
    return False


def is_installed_build() -> bool:
    """安装版以 unins000.exe 为标志；Program Files 仅作为兜底。"""
    exe = frozen_executable()
    if exe is None or os.name != "nt":
        return False
    return (exe.parent / "unins000.exe").is_file() or _under_program_files(exe)


def is_installer_asset(path: os.PathLike[str] | str) -> bool:
    name = Path(path).name.lower()
    return "setup" in name or "installer" in name


def launch_installer(setup: os.PathLike[str] | str) -> bool:
    """以管理员权限静默运行安装包；由安装包负责关闭/重启 Aster。"""
    if os.name != "nt":
        return False
    installer = Path(setup)
    if not installer.is_file():
        return False
    import ctypes

    params = f"/SILENT /SUPPRESSMSGBOXES /NORESTART /CLOSEAPPLICATIONS {AUTO_UPDATE_FLAG}"
    try:
        result = ctypes.windll.shell32.ShellExecuteW(
            None,
            "runas",
            str(installer),
            params,
            str(installer.parent),
            0,  # SW_HIDE，安装包自己不会弹主窗口
        )
    except Exception:
        return False
    return int(result or 0) > 32


def _batch_escape(value: str) -> str:
    return value.replace("%", "%%").replace('"', "")


def write_portable_helper(source: os.PathLike[str] | str, target: os.PathLike[str] | str, pid: int) -> Path:
    """写一个等待旧进程退出后复制并启动新 exe 的批处理。"""
    source_path = Path(source).resolve()
    target_path = Path(target).resolve()
    directory = Path(tempfile.mkdtemp(prefix="aster-update-"))
    script = directory / "replace-aster.cmd"
    body = f"""@echo off
chcp 65001 >nul
setlocal
set "SOURCE={_batch_escape(str(source_path))}"
set "TARGET={_batch_escape(str(target_path))}"
:wait
tasklist /FI "PID eq {int(pid)}" /NH 2>nul | findstr /C:"{int(pid)}" >nul
if not errorlevel 1 (
  ping 127.0.0.1 -n 2 >nul
  goto wait
)
copy /Y "%SOURCE%" "%TARGET%" >nul
if errorlevel 1 (
  echo portable update failed: copy error > "%TEMP%\\aster-update-error.log"
  exit /b 1
)
start "" "%TARGET%"
del "%SOURCE%" >nul 2>&1
del "%~f0" >nul 2>&1
exit /b 0
"""
    script.write_text(body, encoding="utf-8-sig", newline="\r\n")
    return script


def launch_portable_replace(source: os.PathLike[str] | str, target: os.PathLike[str] | str) -> bool:
    """启动替换脚本；调用方应马上退出当前 Aster。"""
    if os.name != "nt":
        return False
    source_path = Path(source)
    target_path = Path(target).resolve()
    if not source_path.is_file() or not target_path.is_file():
        return False
    # 先探测目标目录可写，避免退出后才发现替换失败。
    probe = target_path.parent / ".aster-update-probe"
    try:
        probe.write_text("ok", encoding="ascii")
        probe.unlink(missing_ok=True)
    except OSError:
        return False
    try:
        script = write_portable_helper(source_path, target_path, os.getpid())
    except OSError:
        return False
    flags = 0
    if os.name == "nt":
        flags = getattr(subprocess, "DETACHED_PROCESS", 0) | getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
    try:
        subprocess.Popen(
            ["cmd.exe", "/c", str(script)],
            cwd=str(script.parent),
            stdin=subprocess.DEVNULL,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
            close_fds=True,
            creationflags=flags,
        )
    except OSError:
        return False
    return True
