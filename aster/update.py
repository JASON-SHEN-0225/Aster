"""检查更新：官网 version.json 优先，GitHub Releases 回退。

这个模块只做网络读取与版本比较，不依赖 Qt / Windows，桌面端和网页服务端共用。
"""

from __future__ import annotations

import hashlib
import json
import os
import re
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any, Callable, Optional

from . import VERSION

UPDATE_URL = "https://asterdrop.cn/version.json"
GITHUB_API = "https://api.github.com/repos/JASON-SHEN-0225/Aster/releases/latest"
DOWNLOAD_PAGE = "https://asterdrop.cn/download.html"
CACHE_TTL = 600.0
TIMEOUT = 6.0

_lock = threading.Lock()
_cache: dict[str, Any] = {"at": 0.0, "data": None}

CHUNK_SIZE = 256 * 1024
WEBSITE_BASE = "https://asterdrop.cn/"


class UpdateError(RuntimeError):
    """更新检查/下载失败。"""


class UpdateCancelled(UpdateError):
    """用户取消了更新下载。"""


def _absolute_url(value: Any) -> str:
    """把 version.json 里的相对下载地址补全为绝对地址。"""
    url = str(value or "").strip()
    if not url:
        return ""
    if url.lower().startswith(("http://", "https://")):
        return url
    return urllib.parse.urljoin(WEBSITE_BASE, url.lstrip("./"))


def _clean_sha(value: Any) -> str:
    text = str(value or "").strip().lower()
    if text.startswith("sha256:"):
        text = text[7:].strip()
    return text if re.fullmatch(r"[0-9a-f]{64}", text) else ""


def parse_version(value: Any) -> tuple[int, ...]:
    """把 3.0.0 / v3.0.0 / 3.0.0-beta 转成可比较的数字元组。"""
    text = str(value or "").strip().lstrip("vV")
    match = re.match(r"^(\d+(?:\.\d+)*)", text)
    if not match:
        return ()
    return tuple(int(part) for part in match.group(1).split("."))


def is_newer(latest: Any, current: Any = VERSION) -> bool:
    left = parse_version(latest)
    right = parse_version(current)
    if not left or not right:
        return False
    width = max(len(left), len(right))
    return left + (0,) * (width - len(left)) > right + (0,) * (width - len(right))


def _fetch_json(url: str) -> Optional[dict[str, Any]]:
    request = urllib.request.Request(
        url,
        headers={
            "User-Agent": f"Aster/{VERSION} (+https://asterdrop.cn)",
            "Accept": "application/json,text/plain,*/*",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT) as response:
            if response.status != 200:
                return None
            raw = response.read(2 * 1024 * 1024)
    except (OSError, urllib.error.URLError, ValueError):
        return None
    try:
        data = json.loads(raw.decode("utf-8"))
    except (UnicodeDecodeError, ValueError):
        return None
    return data if isinstance(data, dict) else None


def _asset(raw: Any, *, fallback_url: Any = "", fallback_sha: Any = "", fallback_size: Any = 0) -> dict[str, Any]:
    """Normalize one download asset; top-level older manifests still work."""
    item = raw if isinstance(raw, dict) else {}
    return {
        "url": _absolute_url(item.get("url") or fallback_url),
        "sha256": _clean_sha(item.get("sha256") or fallback_sha),
        "size": int(item.get("size") or fallback_size or 0),
    }


def _desktop_assets(desktop: dict[str, Any]) -> dict[str, Any]:
    """Desktop manifest accepts setup/portable objects plus legacy url fields."""
    legacy_url = desktop.get("url")
    legacy_sha = desktop.get("sha256")
    legacy_size = desktop.get("size") or 0
    setup = _asset(
        desktop.get("setup"),
        fallback_url=desktop.get("setup_url") or legacy_url,
        fallback_sha=desktop.get("setup_sha256") or (legacy_sha if not desktop.get("setup_url") else ""),
        fallback_size=desktop.get("setup_size") or (legacy_size if not desktop.get("setup_url") else 0),
    )
    portable = _asset(
        desktop.get("portable"),
        fallback_url=desktop.get("portable_url"),
        fallback_sha=desktop.get("portable_sha256"),
        fallback_size=desktop.get("portable_size") or 0,
    )
    chosen = setup if setup["url"] else portable
    return {
        "version": str(desktop.get("version") or ""),
        "url": chosen["url"],
        "sha256": chosen["sha256"],
        "size": chosen["size"],
        "setup": setup,
        "portable": portable,
    }


def _normalize_website(data: dict[str, Any]) -> Optional[dict[str, Any]]:
    version = str(data.get("version") or "").strip()
    if not version:
        return None
    desktop_raw = data.get("desktop") if isinstance(data.get("desktop"), dict) else {}
    android = data.get("android") if isinstance(data.get("android"), dict) else {}
    desktop = _desktop_assets(desktop_raw)
    desktop["version"] = str(desktop_raw.get("version") or version)
    return {
        "version": version,
        "released": str(data.get("released") or ""),
        "notes": str(data.get("notes") or ""),
        "page": str(data.get("download_page") or DOWNLOAD_PAGE),
        "desktop": desktop,
        "android": {
            "version": str(android.get("version") or version),
            "versionCode": int(android.get("versionCode") or 0),
            "url": _absolute_url(android.get("url")),
            "sha256": _clean_sha(android.get("sha256")),
            "size": int(android.get("size") or 0),
            "assetName": str(android.get("assetName") or android.get("asset_name") or ""),
        },
    }


def _normalize_github(data: dict[str, Any]) -> Optional[dict[str, Any]]:
    version = str(data.get("tag_name") or data.get("name") or "").strip()
    if not version:
        return None
    version = version.lstrip("vV")
    assets = data.get("assets") if isinstance(data.get("assets"), list) else []
    apk = {"url": "", "sha256": "", "size": 0, "assetName": ""}
    setup = {"url": "", "sha256": "", "size": 0}
    portable = {"url": "", "sha256": "", "size": 0}
    for asset in assets:
        if not isinstance(asset, dict):
            continue
        name = str(asset.get("name") or "")
        lowered = name.lower()
        url = str(asset.get("browser_download_url") or "")
        if not url:
            continue
        digest = _clean_sha(asset.get("digest"))
        size = int(asset.get("size") or 0)
        if lowered.endswith(".apk") and not apk["url"]:
            apk = {"url": url, "sha256": digest, "size": size, "assetName": name}
        elif lowered.endswith(".exe"):
            if "setup" in lowered or "installer" in lowered:
                if not setup["url"]:
                    setup = {"url": url, "sha256": digest, "size": size}
            elif not portable["url"]:
                portable = {"url": url, "sha256": digest, "size": size}
    chosen = setup if setup["url"] else portable
    return {
        "version": version,
        "released": str(data.get("published_at") or "")[:10],
        "notes": str(data.get("body") or "")[:6000],
        "page": DOWNLOAD_PAGE,
        "desktop": {
            "version": version,
            "url": chosen["url"],
            "sha256": chosen["sha256"],
            "size": chosen["size"],
            "setup": setup,
            "portable": portable,
        },
        "android": {
            "version": version,
            "versionCode": 0,
            "url": apk["url"],
            "sha256": apk["sha256"],
            "size": apk["size"],
            "assetName": apk["assetName"],
        },
    }


def fetch_manifest(force: bool = False) -> tuple[Optional[dict[str, Any]], str, str]:
    """返回 (manifest, source, error)。source 为 website / github / none。"""
    now = time.time()
    with _lock:
        cached = _cache.get("data")
        if not force and cached and now - float(_cache.get("at") or 0) < CACHE_TTL:
            return cached, str(_cache.get("source") or "none"), str(_cache.get("error") or "")

    website = _fetch_json(UPDATE_URL)
    if website:
        normalized = _normalize_website(website)
        if normalized:
            with _lock:
                _cache.update(at=now, data=normalized, source="website", error="")
            return normalized, "website", ""

    github = _fetch_json(GITHUB_API)
    if github:
        normalized = _normalize_github(github)
        if normalized:
            with _lock:
                _cache.update(at=now, data=normalized, source="github", error="")
            return normalized, "github", ""

    error = "无法连接更新服务器"
    with _lock:
        _cache.update(at=now, data=None, source="none", error=error)
    return None, "none", error


def check_update(current: str = VERSION, force: bool = False) -> dict[str, Any]:
    manifest, source, error = fetch_manifest(force=force)
    result: dict[str, Any] = {
        "ok": bool(manifest),
        "current": {"desktop": current, "android": current},
        "latest": manifest,
        "update_available": {
            "desktop": bool(manifest and is_newer(manifest["desktop"]["version"], current)),
            "android": bool(manifest and is_newer(manifest["android"]["version"], current)),
        },
        "source": source,
        "download_page": (manifest or {}).get("page") or DOWNLOAD_PAGE,
        "checked_at": time.time(),
        "error": error,
    }
    return result


def sha256_file(path: os.PathLike[str] | str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def download_update(
    url: str,
    target: os.PathLike[str] | str,
    expected_sha256: str = "",
    *,
    progress: Optional[Callable[[int, int, int], None]] = None,
    cancel: Optional[threading.Event] = None,
    timeout: float = 20.0,
) -> Path:
    """下载更新包到 target，校验 SHA-256 后原子替换。

    progress(done, total, speed_bytes_per_second) 会被节流调用；total 为 0 表示
    服务端没有返回 Content-Length。失败时不会留下半成品 target。
    """
    source = _absolute_url(url)
    if not source:
        raise UpdateError("更新地址为空")
    destination = Path(target)
    destination.parent.mkdir(parents=True, exist_ok=True)
    part = destination.with_name(destination.name + ".part")
    expected = _clean_sha(expected_sha256)

    request = urllib.request.Request(
        source,
        headers={
            "User-Agent": f"Aster/{VERSION} (+https://asterdrop.cn)",
            "Accept": "application/octet-stream,*/*",
        },
    )
    done = 0
    total = 0
    started = time.monotonic()
    last_report = 0.0
    digest = hashlib.sha256()
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            if response.status != 200:
                raise UpdateError(f"下载失败（HTTP {response.status}）")
            total = int(response.headers.get("Content-Length") or 0)
            with part.open("wb") as fh:
                while True:
                    if cancel is not None and cancel.is_set():
                        raise UpdateCancelled("已取消下载")
                    chunk = response.read(CHUNK_SIZE)
                    if not chunk:
                        break
                    fh.write(chunk)
                    digest.update(chunk)
                    done += len(chunk)
                    now = time.monotonic()
                    if progress is not None and now - last_report >= 0.15:
                        last_report = now
                        elapsed = max(now - started, 0.001)
                        progress(done, total, int(done / elapsed))
        if expected and digest.hexdigest().lower() != expected:
            raise UpdateError("更新包校验失败（SHA-256 不匹配）")
        os.replace(part, destination)
        if progress is not None:
            elapsed = max(time.monotonic() - started, 0.001)
            progress(done, total or done, int(done / elapsed))
        return destination
    except UpdateError:
        try:
            part.unlink(missing_ok=True)
        except OSError:
            pass
        raise
    except (OSError, urllib.error.URLError, ValueError) as exc:
        try:
            part.unlink(missing_ok=True)
        except OSError:
            pass
        raise UpdateError(f"下载失败：{exc}") from exc
