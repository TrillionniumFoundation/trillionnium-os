#!/usr/bin/env python3
"""Verify observed successor sources and class provenance; no signing/device work."""
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import stat
import zipfile

BASELINE_MANIFEST = {"bytes":158302,"sha256":"d51b44a5984e5b5ca2413711c5e9cb6e137a34b8e714ac1734b7a838c3b98ff9"}
BASELINE_EXTERNAL = {"bytes":22921,"sha256":"a130cdb67c0e3feead40455c24c27a7227af3acfd9a0915f573c043b92405f4e"}
BASELINE_DELTA = {"bytes":1240,"sha256":"34123a83a6bb30527678edbc28b1fece6ad6f8fded357c7fa40b70f79cf989a6"}
BASELINE_BUILDER = {"bytes":28563,"sha256":"e944faaf5a7ed99a283e951a599f977413338ea1ba1cfe54dfcba319cc9b3ee8"}
BASELINE_VERIFIER = {"bytes":4656,"sha256":"7a2b57bd92a5f94e72beca0a2d7170a95c4f9bb3f55e7e998e787cf3279f758c"}
BASELINE_CONFIG = {"bytes":1472,"sha256":"2694858788a2a5464a72757cc041405a1ab6b63ffa2ae87b055a08b669ad03db"}
APPROVED_SOURCE_SCOPE = {'added_sources': ['src/org/trillionnium/hepta/local/GeneralAppJdHomeProjection.java', 'src/org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest.java', 'src/org/trillionnium/hepta/local/GeneralAppJdSearchBarNavigation.java', 'src/org/trillionnium/hepta/local/GeneralAppReadOnlyDismissHint.java', 'src/org/trillionnium/hepta/local/GeneralAppReadOnlySearchHint.java', 'src/org/trillionnium/hepta/local/NotallyNewEditorReadiness.java', 'src/org/trillionnium/hepta/local/VlmInputDiagnostic.java'], 'changed_sources': ['src/org/trillionnium/hepta/local/GeneralAppActionPolicy.java', 'src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java', 'src/org/trillionnium/hepta/local/GeneralAppNotallyWriteTool.java', 'src/org/trillionnium/hepta/local/GeneralAppObservation.java', 'src/org/trillionnium/hepta/local/GeneralAppReadTaskResult.java', 'src/org/trillionnium/hepta/local/GeneralAppSession.java', 'src/org/trillionnium/hepta/local/GeneralLfmToolProtocol.java', 'src/org/trillionnium/hepta/local/MainActivity.java', 'src/org/trillionnium/hepta/local/NotallyWriteWorkflow.java', 'src/org/trillionnium/hepta/local/VlmInferenceAdapter.java'], 'schema': 'hepta.successor-source-scope.v1'}
LOCAL_JAVA = re.compile(r"src/org/trillionnium/hepta/local/[A-Za-z_$][A-Za-z0-9_$]*\.java\Z")

def need(ok, why):
    if not ok:
        raise ValueError(why)

def unique(pairs):
    result = {}
    for key, value in pairs:
        need(key not in result, "duplicate JSON key: " + key)
        result[key] = value
    return result

def json_bytes(value, compact=False):
    if compact:
        return (json.dumps(value, ensure_ascii=True, sort_keys=True, separators=(",", ":")) + "\n").encode()
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + "\n").encode()

def rawpin(raw):
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}

def relative(name):
    need(isinstance(name, str) and bool(name), "non-string or empty path")
    path = PurePosixPath(name)
    need(path.as_posix() == name and not path.is_absolute()
         and all(x not in ("", ".", "..") for x in path.parts), "unsafe relative path")
    return path

def read(path, expected=None):
    path = Path(path).absolute()
    before = path.lstat()
    need(path.resolve(strict=True) == path and stat.S_ISREG(before.st_mode), "canonical regular input required: " + str(path))
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW)
    with os.fdopen(fd, "rb") as stream:
        opened = os.fstat(stream.fileno())
        raw = stream.read()
        finished = os.fstat(stream.fileno())
    after = path.lstat()
    def identity(s):
        return (s.st_dev, s.st_ino, s.st_size, s.st_mtime_ns, s.st_ctime_ns, s.st_mode)
    need(identity(before) == identity(opened) == identity(finished) == identity(after), "input changed while reading: " + str(path))
    need(len(raw) == before.st_size, "short input read")
    if expected is not None:
        need(rawpin(raw) == expected, "input pin differs: " + str(path))
    return raw

def load(path, expected=None):
    return json.loads(read(path, expected), object_pairs_hook=unique)

def source_delta(before, after):
    return {"changed_sources": sorted(n for n in before.keys() & after.keys() if before[n] != after[n]),
            "added_sources": sorted(after.keys() - before.keys()), "removed_sources": sorted(before.keys() - after.keys())}

def check_scope(scope):
    need(set(scope) == {"schema", "changed_sources", "added_sources"}
         and scope["schema"] == "hepta.successor-source-scope.v1", "source scope schema")
    for key in ("changed_sources", "added_sources"):
        names = scope[key]
        need(isinstance(names, list) and names == sorted(set(names)), "source scope must be sorted and unique")
        need(all(isinstance(n, str) and LOCAL_JAVA.fullmatch(n) for n in names), "source scope limited to explicit local Java files")
    need(not set(scope["changed_sources"]) & set(scope["added_sources"]), "changed/added scope overlap")
    need(scope["changed_sources"] or scope["added_sources"], "nonempty successor change set required")
    return scope

def validate_inherited_lock(lock, baseline):
    mutable = {"version_code", "version_name", "source_manifest", "expected_source_count",
        "expected_java_source_count", "expected_public_identity", "version_reservation",
        "source_parent_binding", "source_parent_version", "source_baseline_version",
        "source_baseline_manifest", "source_baseline_external_inputs", "source_baseline_delta",
        "direct_parent_source_manifest", "direct_parent_build_result",
        "direct_parent_external_inputs", "direct_parent_output_pins", "source_delta",
        "source_change_set", "builder_derivation", "build_implementation", "namespace_binding"}
    need(set(lock) == set(baseline), "closed actual1002 successor external-input fields")
    need(all(lock[key] == value for key, value in baseline.items() if key not in mutable),
         "inherited compiler, runtime, resources or native metadata changed")
    need(lock["source_parent_version"] == lock["source_baseline_version"] == 1002,
         "actual1002 direct build and full source baseline required")
    need(lock["source_baseline_manifest"] == lock["direct_parent_source_manifest"] == BASELINE_MANIFEST
         and lock["source_baseline_external_inputs"] == lock["direct_parent_external_inputs"] == BASELINE_EXTERNAL
         and lock["source_baseline_delta"] == BASELINE_DELTA, "frozen actual1002 anchors")

def verify_source_inputs(root, lock, manifest):
    root = Path(root).resolve(strict=True)
    base = load(root / "baseline1002/PUBLIC-SOURCE-MANIFEST.json", BASELINE_MANIFEST)
    inherited = load(root / "baseline1002/EXTERNAL-INPUTS.json", BASELINE_EXTERNAL)
    base_delta = load(root / "baseline1002/SOURCE-DELTA.json", BASELINE_DELTA)
    validate_inherited_lock(lock, inherited)
    need(base["version_code"] == 1002 and base["source_count"] == 861 and base["java_source_count"] == 572, "fixed complete1002 baseline")
    before = load(root / "parent1002/PUBLIC-SOURCE-MANIFEST.json", lock["direct_parent_source_manifest"])
    need(before["version_code"] == 1002, "actual1002 source parent")
    need(before == base and base_delta["version_code"] == 1002
         and base_delta["source_manifest"] == BASELINE_MANIFEST,
         "actual1002 complete source baseline and direct parent agree")
    version = manifest["version_code"]
    need(type(version) is int and 1002 < version < 2100000000
         and manifest["version_name"] == "0." + str(version) + ".0-local-bg-litert", "independent successor version")
    reservation_raw = read(root / "VERSION-RESERVATION.json", lock["version_reservation"])
    reservation = json.loads(reservation_raw, object_pairs_hook=unique)
    namespace = load(root / "NAMESPACE-BINDING.json", lock["namespace_binding"])
    need(reservation["schema"] == "hepta.release-namespace.v1" and reservation["version_code"] == version
         and reservation["source_basis"] == 1002 and reservation["source_parent_build"] == 1002
         and reservation["owner"] == namespace["owner"] and reservation["global_lock_claimed"] is False,
         "root namespace reservation")
    need(namespace["schema"] == "hepta.successor-namespace-binding.v1"
         and namespace["version_code"] == version and namespace["source_parent_version"] == 1002
         and namespace["source_baseline_version"] == 1002 and namespace["reservation_pin"] == rawpin(reservation_raw)
         and namespace["release_root"] == str(root.parent) and namespace["candidate_root"] == str(root)
         and namespace["candidate_exclusive_create"] is True and namespace["global_lock_claimed"] is False
         and namespace["global_absence_claimed"] is False, "owned independent namespace binding")
    read(root.parent / "VERSION-RESERVATION.json", lock["version_reservation"])
    binding = load(root / "SOURCE-PARENT-BINDING.json", lock["source_parent_binding"])
    need(binding == {"schema": "hepta.successor-source-parent.v2", "source_parent_version": 1002, "source_baseline_version": 1002,
                     "version_code": version, "source_parent_manifest": lock["direct_parent_source_manifest"],
                     "source_baseline_manifest": BASELINE_MANIFEST, "version_reservation": lock["version_reservation"],
                     "namespace_binding": lock["namespace_binding"], "current_live_identity_claimed": False}, "exact parent/baseline binding")
    delta = load(root / "SOURCE-DELTA.json", lock["source_delta"])
    change_set = load(root / "SOURCE-CHANGE-SET.json", lock["source_change_set"])
    scope = check_scope(change_set["scope"])
    need(APPROVED_SOURCE_SCOPE is not None and scope == APPROVED_SOURCE_SCOPE,
         "final Root-reviewed568766 source scope remains unbound")
    current = source_delta(base["files"], manifest["files"])
    parent_delta = source_delta(before["files"], manifest["files"])
    need(current == {"changed_sources": sorted(["AndroidManifest.xml"] + scope["changed_sources"]),
                     "added_sources": scope["added_sources"], "removed_sources": []}, "actual source delta differs from explicit scope")
    need(parent_delta["removed_sources"] == [], "source deletion is not supported")
    need(change_set["schema"] == "hepta.successor-source-change-set.v1"
         and change_set["source_baseline_manifest"] == BASELINE_MANIFEST
         and change_set["source_manifest"] == lock["source_manifest"], "new observed source change set")
    changes = {n: {"before": base["files"].get(n), "after": manifest["files"][n]}
               for n in current["changed_sources"] + current["added_sources"]}
    need(change_set["changes"] == changes, "exact baseline/new source pins")
    expected_delta = {"schema": "hepta.successor-observed-source-delta.v1", "source_parent_version": 1002,
                      "source_baseline_version": 1002, "version_code": version,
                      "parent_source_manifest": lock["direct_parent_source_manifest"], "source_baseline_manifest": BASELINE_MANIFEST,
                      "source_manifest": lock["source_manifest"], "source_change_set": lock["source_change_set"],
                      **parent_delta, "delta_from_source_baseline": current, "historical_approval_reused": False}
    need(delta == expected_delta, "truthful complete source delta record")
    allowed_java = {n for n in parent_delta["changed_sources"] + parent_delta["added_sources"] if n.startswith("src/") and n.endswith(".java")}
    need(len(manifest["files"]) == lock["expected_source_count"]
         and sum(n.startswith("src/") and n.endswith(".java") for n in manifest["files"]) == lock["expected_java_source_count"], "actual source counts")
    implementation = lock["build_implementation"]
    need(set(implementation) == {"build_successor.py", "verify_public_source.py", "verify_successor_inputs.py"}, "closed build implementation")
    for name, expected in implementation.items():
        read(root / "build" / name, expected)
    need(implementation["verify_public_source.py"] == BASELINE_VERIFIER, "original source verifier preserved")
    derivation = load(root / "BUILDER-DERIVATION.json", lock["builder_derivation"])
    need(derivation["schema"] == "hepta.successor-builder-derivation.v1"
         and derivation["original_builder"] == BASELINE_BUILDER
         and derivation["derived_builder"] == implementation["build_successor.py"]
         and derivation["non_build_functions_unchanged"] is True
         and derivation["compiler_and_packaging_calls_unchanged"] is True
         and derivation["native_runtime_validation_unchanged"] is True, "recorded builder derivation")
    metadata = [root / "baseline1002" / n for n in ("PUBLIC-SOURCE-MANIFEST.json", "EXTERNAL-INPUTS.json", "SOURCE-DELTA.json")]
    metadata += [root / n for n in ("SOURCE-CHANGE-SET.json", "BUILDER-DERIVATION.json", "NAMESPACE-BINDING.json")]
    read(root / "producer1002/build_successor.py", BASELINE_BUILDER)
    metadata += [root / "build/verify_successor_inputs.py", root.parent / "VERSION-RESERVATION.json",
                 root / "producer1002/build_successor.py"]
    return {"changed_java": sorted(allowed_java), "metadata_paths": metadata, "source_baseline_version": 1002,
            "source_delta": parent_delta}

def classify_classes(archive_path, classes, source_files, class_source):
    mapping = {}
    with zipfile.ZipFile(archive_path) as archive:
        need(len(archive.namelist()) == len(set(archive.namelist())), "duplicate class archive member")
        for name, expected in classes.items():
            raw = archive.read(name)
            need(rawpin(raw) == expected, "class pin differs")
            binary_name, source_name = class_source(raw)
            need(binary_name + ".class" == name, "class binary name differs")
            package = binary_name.rsplit("/", 1)[0] if "/" in binary_name else ""
            family = "src/" + (package + "/" if package else "") + source_name
            need(family in source_files and family.endswith(".java"), "class has no recorded Java source: " + name)
            mapping[name] = family
    return mapping

def verify_class_delta(current_jar, parent_jar, actual, parent, before_sources, after_sources, allowed_java, version_code, class_source):
    allowed_java = set(allowed_java)
    actual_delta = source_delta(before_sources, after_sources)
    expected_java = {n for n in actual_delta["changed_sources"] + actual_delta["added_sources"] if n.startswith("src/") and n.endswith(".java")}
    need(allowed_java == expected_java and actual_delta["removed_sources"] == [], "class provenance uses actual source delta")
    old_owner = classify_classes(parent_jar, parent, before_sources, class_source)
    new_owner = classify_classes(current_jar, actual, after_sources, class_source)
    delta = {"source_parent_version": 1002, "version_code": version_code,
             "same": sorted(n for n in actual if actual[n] == parent.get(n)),
             "changed": sorted(n for n in actual.keys() & parent.keys() if actual[n] != parent[n]),
             "added": sorted(actual.keys() - parent.keys()), "removed": sorted(parent.keys() - actual.keys())}
    for name in delta["changed"]:
        need(old_owner[name] in allowed_java and new_owner[name] in allowed_java, "changed class outside changed Java: " + name)
    for name in delta["added"]:
        need(new_owner[name] in allowed_java, "new class outside changed/added Java: " + name)
    for name in delta["removed"]:
        need(old_owner[name] in allowed_java, "removed class from unchanged Java: " + name)
    unchanged_sources = {n for n in before_sources.keys() & after_sources.keys()
                         if n.startswith("src/") and n.endswith(".java") and before_sources[n] == after_sources[n]}
    old_unchanged = {n: parent[n] for n, family in old_owner.items() if family in unchanged_sources}
    new_unchanged = {n: actual[n] for n, family in new_owner.items() if family in unchanged_sources}
    need(old_unchanged == new_unchanged, "unchanged-source class membership or bytes changed")
    need(all(old_owner[n] == new_owner[n] for n in delta["same"]), "unchanged class owner differs")
    attribution = {n: new_owner[n] for n in delta["changed"] + delta["added"]}
    proof = {"schema": "hepta.successor-class-source-proof.v1", "passed": True, "source_parent_version": 1002,
             "version_code": version_code, "parent_class_count": len(parent), "application_class_count": len(actual),
             "changed_java_sources": sorted(allowed_java), "unchanged_java_source_count": len(unchanged_sources),
             "unchanged_source_class_count": len(old_unchanged), "unchanged_source_classes_byte_equal": True,
             "changed_or_added_class_sources": attribution,
             "removed_class_sources": {n: old_owner[n] for n in delta["removed"]},
             "parent_owner_of_changed_classes": {n: old_owner[n] for n in delta["changed"]}}
    return delta, attribution, proof
