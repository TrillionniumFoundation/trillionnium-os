#!/usr/bin/env python3
"""Verify the complete public source projection without tools, models or a device."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import stat
import xml.etree.ElementTree as ET


def need(ok, why):
    if not ok:
        raise ValueError(why)


def unique(pairs):
    out = {}
    for key, value in pairs:
        need(key not in out, "duplicate JSON key")
        out[key] = value
    return out


def load(path):
    return json.loads(Path(path).read_bytes(), object_pairs_hook=unique)


def relative(name):
    need(isinstance(name, str), "non-string path")
    p = PurePosixPath(name)
    need(p.as_posix() == name and not p.is_absolute() and all(v not in ("", ".", "..") for v in p.parts), "unsafe path")
    return p


def pin(path):
    path = Path(path)
    need(path.resolve(strict=True) == path and stat.S_ISREG(path.lstat().st_mode), "canonical regular file required")
    raw = path.read_bytes()
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def verify(root):
    root = Path(root).resolve(strict=True)
    manifest = load(root / "PUBLIC-SOURCE-MANIFEST.json")
    need(set(manifest) == {"schema", "version_code", "version_name", "package", "files", "java_source_count", "source_count", "private_inputs_distributed"}, "manifest fields")
    need(manifest["schema"] == "hepta.public-source.v1" and type(manifest["version_code"]) is int
         and manifest["version_code"] > 0
         and manifest["version_name"] == ("0.627.0" if manifest["version_code"] == 627 else "0.624.0" if manifest["version_code"] == 624 else ("0.621.0" if manifest["version_code"] == 621 else ("0.615.0" if manifest["version_code"] == 615 else ("0.611.0" if manifest["version_code"] == 611 else "0." + str(manifest["version_code"]) + ".0-local-bg-litert")))) and manifest["package"] == "org.trillionnium.hepta.local"
         and manifest["private_inputs_distributed"] is False, "public version/domain")
    source = root / "source"
    files = manifest["files"]
    actual = set()
    for path in source.rglob("*"):
        need(not path.is_symlink(), "source symlink")
        if path.is_file():
            actual.add(path.relative_to(source).as_posix())
    need(actual == set(files) and len(actual) == manifest["source_count"], "source membership")
    binaries = {".apk", ".aab", ".aar", ".jar", ".dex", ".class", ".so", ".a", ".o", ".bin", ".gguf", ".safetensors", ".onnx", ".jks", ".keystore", ".key", ".pem", ".p12", ".pfx", ".zip", ".png", ".jpg", ".jpeg", ".webp"}
    for name, expected in files.items():
        p = relative(name)
        need(p.suffix.lower() not in binaries and not {"sessions", "provenance", "host-evidence", "fixtures"}.intersection(p.parts), "private or binary member")
        need(set(expected) == {"bytes", "sha256"} and type(expected["bytes"]) is int and expected["bytes"] >= 0
             and re.fullmatch("[a-f0-9]{64}", expected["sha256"]), "source pin shape")
        path = source / name
        need(pin(path) == expected, "source pin differs: " + name)
        raw = path.read_bytes()
        need(b"\x00" not in raw, "non-text source")
        raw.decode("utf-8")
        need(b"/home/qq/" not in raw and b"/workspace/scratch/" not in raw
             and re.search(rb"-----BEGIN [A-Z ]*PRIVATE KEY-----", raw) is None, "private material")
    java = sorted(n for n in files if n.startswith("src/") and n.endswith(".java"))
    need(java and len(java) == manifest["java_source_count"], "Java membership")
    android = "{http://schemas.android.com/apk/res/android}"
    ax = ET.fromstring((source / "AndroidManifest.xml").read_bytes())
    need(ax.get("package") == manifest["package"] and ax.get(android + "versionCode") == str(manifest["version_code"])
         and ax.get(android + "versionName") == manifest["version_name"], "source manifest version")
    need(not any(n.get(android + "name") == "android.permission.INTERNET" for n in ax if n.tag.startswith("uses-permission")), "unexpected INTERNET permission")
    return {"schema": "hepta.public-source-verification.v1", "source_verified": True,
            "version_code": manifest["version_code"], "source_count": len(files), "java_source_count": len(java),
            "apk_built": False, "signed": False, "installed": False, "model_executions": 0, "phone_operations": 0}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    args = parser.parse_args()
    print(json.dumps(verify(args.root), ensure_ascii=False, sort_keys=True))
