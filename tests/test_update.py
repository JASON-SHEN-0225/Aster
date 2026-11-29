"""更新清单归一化与本地下载的纯 Python 测试。"""

from __future__ import annotations

import hashlib
import os
import tempfile
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest.mock import patch

from aster.update import (
    UpdateCancelled,
    UpdateError,
    _normalize_github,
    _normalize_website,
    download_update,
)


class _Handler(BaseHTTPRequestHandler):
    payload = b"aster-update-test" * 1024

    def do_GET(self) -> None:  # noqa: N802 - http.server API
        if self.path == "/payload.bin":
            body = self.payload
            self.send_response(200)
            self.send_header("Content-Type", "application/octet-stream")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        self.send_error(404)

    def log_message(self, *_args: object) -> None:
        return


class UpdateManifestTests(unittest.TestCase):
    def test_website_setup_and_portable(self) -> None:
        manifest = _normalize_website(
            {
                "version": "3.1.1",
                "desktop": {
                    "version": "3.1.1",
                    "url": "/releases/Aster-Setup-3.1.1.exe",
                    "sha256": "a" * 64,
                    "size": 10,
                    "setup": {
                        "url": "/releases/Aster-Setup-3.1.1.exe",
                        "sha256": "b" * 64,
                        "size": 11,
                    },
                    "portable": {
                        "url": "/releases/Aster.exe",
                        "sha256": "c" * 64,
                        "size": 12,
                    },
                },
                "android": {
                    "version": "3.1.1",
                    "versionCode": 30101,
                    "url": "/releases/Aster-3.1.1-release.apk",
                    "sha256": "d" * 64,
                    "size": 13,
                },
            }
        )
        self.assertIsNotNone(manifest)
        assert manifest is not None
        self.assertTrue(manifest["desktop"]["setup"]["url"].endswith("/releases/Aster-Setup-3.1.1.exe"))
        self.assertTrue(manifest["desktop"]["portable"]["url"].endswith("/releases/Aster.exe"))
        self.assertEqual(manifest["android"]["versionCode"], 30101)
        self.assertEqual(manifest["android"]["sha256"], "d" * 64)

    def test_github_setup_portable_and_apk(self) -> None:
        manifest = _normalize_github(
            {
                "tag_name": "v3.1.1",
                "assets": [
                    {
                        "name": "Aster-Setup-3.1.1.exe",
                        "browser_download_url": "https://github.com/x/setup",
                        "digest": "sha256:" + "a" * 64,
                        "size": 20,
                    },
                    {
                        "name": "Aster.exe",
                        "browser_download_url": "https://github.com/x/gui",
                        "size": 21,
                    },
                    {
                        "name": "Aster-3.1.1-release.apk",
                        "browser_download_url": "https://github.com/x/apk",
                        "digest": "sha256:" + "b" * 64,
                        "size": 22,
                    },
                ],
            }
        )
        self.assertIsNotNone(manifest)
        assert manifest is not None
        self.assertEqual(manifest["desktop"]["setup"]["sha256"], "a" * 64)
        self.assertEqual(manifest["desktop"]["portable"]["url"], "https://github.com/x/gui")
        self.assertEqual(manifest["android"]["assetName"], "Aster-3.1.1-release.apk")
        self.assertEqual(manifest["android"]["size"], 22)


class UpdateDownloadTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.server = ThreadingHTTPServer(("127.0.0.1", 0), _Handler)
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.base = f"http://127.0.0.1:{cls.server.server_port}"

    @classmethod
    def tearDownClass(cls) -> None:
        cls.server.shutdown()
        cls.server.server_close()
        cls.thread.join(timeout=2)

    def setUp(self) -> None:
        self._proxy = patch.dict(
            os.environ,
            {"NO_PROXY": "127.0.0.1,localhost", "no_proxy": "127.0.0.1,localhost"},
        )
        self._proxy.start()
        self.temp = tempfile.TemporaryDirectory(prefix="aster-update-test-")
        self.addCleanup(self.temp.cleanup)
        self.addCleanup(self._proxy.stop)

    def test_download_verifies_sha(self) -> None:
        target = Path(self.temp.name) / "payload.bin"
        expected = hashlib.sha256(_Handler.payload).hexdigest()
        progress: list[tuple[int, int, int]] = []
        result = download_update(
            f"{self.base}/payload.bin",
            target,
            expected,
            progress=lambda done, total, speed: progress.append((done, total, speed)),
        )
        self.assertEqual(result, target)
        self.assertEqual(target.read_bytes(), _Handler.payload)
        self.assertTrue(progress)
        self.assertFalse((target.parent / (target.name + ".part")).exists())

    def test_download_rejects_bad_sha(self) -> None:
        target = Path(self.temp.name) / "payload.bin"
        with self.assertRaises(UpdateError):
            download_update(f"{self.base}/payload.bin", target, "0" * 64)
        self.assertFalse(target.exists())
        self.assertFalse((target.parent / (target.name + ".part")).exists())

    def test_download_can_be_cancelled(self) -> None:
        target = Path(self.temp.name) / "payload.bin"
        cancel = threading.Event()
        cancel.set()
        with self.assertRaises(UpdateCancelled):
            download_update(f"{self.base}/payload.bin", target, cancel=cancel)
        self.assertFalse(target.exists())


if __name__ == "__main__":
    unittest.main()
