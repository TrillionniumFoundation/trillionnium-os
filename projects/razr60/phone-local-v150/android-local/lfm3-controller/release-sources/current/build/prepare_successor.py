#!/usr/bin/env python3
"""Record actual successor inputs; never invent build/qualification output pins."""
import argparse
import hashlib
import json
from pathlib import Path
import stat
import xml.etree.ElementTree as ET


def need(value, reason):
    if not value:
        raise ValueError(reason)


def load(path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            need(key not in result, "duplicate JSON key")
            result[key] = value
        return result
    return json.loads(path.read_bytes(), object_pairs_hook=unique)


def pin(path):
    need(path.is_absolute() and path.resolve(strict=True) == path
         and stat.S_ISREG(path.lstat().st_mode), "canonical regular input required")
    raw = path.read_bytes()
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def encoded(value, compact=False):
    if compact:
        return (json.dumps(value, ensure_ascii=True, sort_keys=True,
                           separators=(",", ":")) + "\n").encode()
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + "\n").encode()


def prepare(root, write):
    parent = root / "parent629"
    old_source = load(parent / "PUBLIC-SOURCE-MANIFEST.json")
    old_inputs = load(parent / "EXTERNAL-INPUTS.json")
    need(old_source["version_code"] == old_inputs["version_code"] == 629,
         "original 629 metadata required")
    source = root / "source"
    android = "{http://schemas.android.com/apk/res/android}"
    xml = ET.fromstring((source / "AndroidManifest.xml").read_bytes())
    version = int(xml.get(android + "versionCode"))
    version_name = xml.get(android + "versionName")
    need(version > 629 and version_name == "0." + str(version) + ".0-local-bg-litert",
         "explicit successor identity required")
    need(xml.get("package") == "org.trillionnium.hepta.local", "original package required")
    need(not any(item.get(android + "name") == "android.permission.INTERNET"
                 for item in xml if item.tag.startswith("uses-permission")), "local-only required")
    allowed = {"AndroidManifest.xml", "src/org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.java"} | {
        "src/org/trillionnium/hepta/local/" + name + ".java" for name in (
            "GeneralAppObservation", "MotoNotesWriteWorkflow", "GeneralAppNotes",
            "ProductSearchWorkflow", "GeneralAppProductSearchTool",
            "GeneralAppNoteResultUi", "GeneralAppMotoNoteHistory",
            "GeneralAppNoteResultStore", "GeneralAppVerifiedNote",
            "MainActivity", "GeneralAppStartPresentation", "GeneralAppSession", "GeneralAppCalendarGeometry", "GeneralAppActionPolicy")}
    actual = {}
    for path in sorted(source.rglob("*")):
        need(not path.is_symlink(), "source symlink refused")
        if path.is_file():
            name = path.relative_to(source).as_posix()
            raw = path.read_bytes()
            need(b"\0" not in raw, "source must be text")
            raw.decode("utf-8")
            actual[name] = pin(path)
    previous = old_source["files"]
    added = sorted(set(actual) - set(previous))
    removed = sorted(set(previous) - set(actual))
    changed = sorted(name for name in set(actual) & set(previous) if actual[name] != previous[name])
    need(added == ["src/org/trillionnium/hepta/local/GeneralAppMotoNoteHistory.java"]
         and not removed and set(changed) | set(added) == allowed, "unexpected production change")
    need(all(actual.get(name) == row for name, row in previous.items()
             if name.startswith(("native/", "res/", "assets/"))), "native/resource sources changed")
    manifest = {"schema": "hepta.public-source.v1", "version_code": version,
        "version_name": version_name, "package": old_source["package"], "files": actual,
        "java_source_count": sum(name.startswith("src/") and name.endswith(".java") for name in actual),
        "source_count": len(actual), "private_inputs_distributed": False}
    inputs = {key: old_inputs[key] for key in ("tools", "tool_runtime_libraries",
        "compiler_dependencies", "compiler_order", "runtime_members")}
    inputs.update({"schema": "hepta.successor-prebuild-inputs.v1", "version_code": version,
        "version_name": version_name, "source_parent_version": 629,
        "complete_owner_build_bound": False,
        "source_manifest": {"bytes": len(encoded(manifest)),
                            "sha256": hashlib.sha256(encoded(manifest)).hexdigest()},
        "parent_source_manifest": pin(parent / "PUBLIC-SOURCE-MANIFEST.json"),
        "parent_external_inputs": pin(parent / "EXTERNAL-INPUTS.json"),
        "parent_application_classes": pin(parent / "EXPECTED-APPLICATION-CLASSES.json"),
        "parent_resources": old_inputs["expected_resources"],
        "expected_source_count": len(actual),
        "expected_java_source_count": manifest["java_source_count"],
        "native_members_inherited": 74, "private_qualification_assets_included": False,
        "output_pins": None, "output_pins_pending_build": True,
        "signed": False, "installed": False, "phone_operations": 0})
    identities = {name: row["sha256"] for name, row in actual.items()}
    for name, row in inputs["runtime_members"].items():
        if name.startswith("assets/"):
            need(name not in identities or identities[name] == row["sha256"], "identity collision")
            identities[name] = row["sha256"]
    identity = {"schema": "hepta.actual-build-inputs.v1", "version_code": version,
        "source_inputs": [{"path": name, "sha256": digest} for name, digest in sorted(identities.items())],
        "build_configuration": {"variant": "diagnostic", "debuggable": True,
            "manifest_source_sha256": actual["AndroidManifest.xml"]["sha256"],
            "aapt2_link_flags": ["--debug-mode"]}}
    raw_identity = encoded(identity, compact=True)
    inputs["expected_public_identity"] = {
        "bytes": len(raw_identity), "sha256": hashlib.sha256(raw_identity).hexdigest()}
    delta = {"schema": "hepta.successor-source-delta.v1", "source_parent_version": 629,
        "version_code": version, "added": added, "removed": removed,
        "changed": [{"path": name, "before": previous[name], "after": actual[name]} for name in changed],
        "unchanged_count": len(previous) - len(changed), "source_count": len(actual),
        "java_source_count": manifest["java_source_count"], "apk_built": False,
        "qualified": False, "signed": False, "installed": False}
    records = {"PUBLIC-SOURCE-MANIFEST.json": encoded(manifest),
        "EXTERNAL-INPUTS.json": encoded(inputs),
        "EXPECTED-PUBLIC-BUILD-IDENTITY.json": raw_identity,
        "SOURCE-DELTA" + str(version) + ".json": encoded(delta)}
    if write:
        need(not (root / "SUCCESSOR-BUILD-BOUND.json").exists(), "already bound successor")
        for name, raw in records.items():
            (root / name).write_bytes(raw)
    else:
        for name, raw in records.items():
            need((root / name).read_bytes() == raw, "prepared metadata differs: " + name)
    return {"source_prepared": True, "version_code": version, "source_count": len(actual),
        "java_source_count": manifest["java_source_count"], "changed_files": len(changed),
        "added_files": len(added), "apk_built": False, "signed": False, "installed": False,
        "old_qualifications_modified": False}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--write", action="store_true", help="write actual prebuild metadata")
    args = parser.parse_args()
    print(json.dumps(prepare(args.root.resolve(strict=True), args.write), ensure_ascii=False, sort_keys=True))
