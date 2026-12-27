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
APPROVED_SOURCE_SCOPE = json.loads('{"added_sources":["src/org/trillionnium/hepta/background/PublicDetachedHistoryJoin.java","src/org/trillionnium/hepta/local/FlightArrivalCityWorkflow.java","src/org/trillionnium/hepta/local/GeneralAppFlightCityPickerProgress.java","src/org/trillionnium/hepta/local/GeneralAppFlightCityTool.java","src/org/trillionnium/hepta/local/GeneralAppJdHomeProjection.java","src/org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest.java","src/org/trillionnium/hepta/local/GeneralAppJdSearchBarNavigation.java","src/org/trillionnium/hepta/local/GeneralAppReadOnlyDismissHint.java","src/org/trillionnium/hepta/local/GeneralAppReadOnlySearchHint.java","src/org/trillionnium/hepta/local/NotallyNewEditorReadiness.java","src/org/trillionnium/hepta/local/VlmInputDiagnostic.java"],"changed_sources":["src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java","src/org/trillionnium/hepta/background/GeneralAppCompletedRecovery.java","src/org/trillionnium/hepta/background/ProfileOwnedTask.java","src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java","src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java","src/org/trillionnium/hepta/local/ActionDecision.java","src/org/trillionnium/hepta/local/BackgroundSession.java","src/org/trillionnium/hepta/local/GeneralAppActionPolicy.java","src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java","src/org/trillionnium/hepta/local/GeneralAppFlightResult.java","src/org/trillionnium/hepta/local/GeneralAppObservation.java","src/org/trillionnium/hepta/local/GeneralAppReadTaskResult.java","src/org/trillionnium/hepta/local/GeneralAppSearchOrigin.java","src/org/trillionnium/hepta/local/GeneralAppSession.java","src/org/trillionnium/hepta/local/GeneralAppToolWorkflowOrigins.java","src/org/trillionnium/hepta/local/GeneralLfmToolProtocol.java","src/org/trillionnium/hepta/local/MainActivity.java","src/org/trillionnium/hepta/local/NotallyWriteWorkflow.java","src/org/trillionnium/hepta/local/VlmInferenceAdapter.java"],"schema":"hepta.successor-source-scope.v1"}')
CURRENT_SOURCE_CONTRACT = json.loads('{"added_sources":["src/org/trillionnium/hepta/local/GeneralAppJdHomeProjection.java","src/org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest.java","src/org/trillionnium/hepta/local/GeneralAppJdSearchBarNavigation.java","src/org/trillionnium/hepta/local/VlmInputDiagnostic.java"],"approved_background_sources":["src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java","src/org/trillionnium/hepta/background/GeneralAppCompletedRecovery.java","src/org/trillionnium/hepta/background/ProfileOwnedTask.java","src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java","src/org/trillionnium/hepta/background/PublicDetachedHistoryJoin.java","src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java"],"approved_changes":{"AndroidManifest.xml":{"after":{"bytes":4896,"sha256":"b145deba17f10400c538897565621132f527c02eafdcafc8defd3d719ef76ec7"},"before":{"bytes":4896,"sha256":"b9bc4c76dd9d0cd27856e57a7be5a18984d067608d6cbf7a0ca91f7f38d12a15"}},"src/org/trillionnium/hepta/local/GeneralAppActionPolicy.java":{"after":{"bytes":31489,"sha256":"d744d730b9328c73aa11fde1746b7c4f8d4d7773eacda84f42a767d048a5fea9"},"before":{"bytes":30886,"sha256":"2e84305811df49a7eb2e817aeafa3b3f3eb8ff70373062aaaa028dace3c647d5"}},"src/org/trillionnium/hepta/local/GeneralAppJdHomeProjection.java":{"after":{"bytes":11690,"sha256":"1699ba4859bd7b07562a19b1b4bc8180f780af434c2f0af5aa9e44e51310ebb6"},"before":null},"src/org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest.java":{"after":{"bytes":9026,"sha256":"0f7e565084babd2586cc55f02b86d659828bc58f116f08b267a460c1fa0e658b"},"before":null},"src/org/trillionnium/hepta/local/GeneralAppJdSearchBarNavigation.java":{"after":{"bytes":6785,"sha256":"3f00c7894d4cd8412f3d6b2184df10f837900889ec5cb33558f8221c89e26d89"},"before":null},"src/org/trillionnium/hepta/local/GeneralAppObservation.java":{"after":{"bytes":301820,"sha256":"7acc906ba7524a3b45b5fcb07ebc436463dfe8461e7275a60ddcd86674c1a840"},"before":{"bytes":295108,"sha256":"06c33a24c11222d904c5173308e08b29b7758a7a3af157f3b30f0e0132a6b70e"}},"src/org/trillionnium/hepta/local/GeneralAppReadTaskResult.java":{"after":{"bytes":48015,"sha256":"3bd5f8ec84988bd05bc3470a7a93c9c7ac4509eea6ecaa1c68ad08b3f2d0ae6f"},"before":{"bytes":31163,"sha256":"bdf0cb69bfe061f19b6bcba9dfb7093e3a5eda0f642fa1a46103ea956b53cc3f"}},"src/org/trillionnium/hepta/local/VlmInferenceAdapter.java":{"after":{"bytes":134437,"sha256":"f42802f5d24be0b5d936b1d16ad8fc4d0504a9f8b677e15efec4d8d4dbb23dfd"},"before":{"bytes":134190,"sha256":"fd642852a0a3071d688576fcfee4423bdea3e7c851c6d579d76bd6a37bf601be"}},"src/org/trillionnium/hepta/local/VlmInputDiagnostic.java":{"after":{"bytes":15612,"sha256":"5542150533ac5295465034dc5e029c264cc16065900770656df85d76ad6644ac"},"before":null}},"build":{"bytes":7706,"sha256":"a124ca347baea61f5a04d4c972f263859ae44f29db8a63f1c0dfad5541cd1d85"},"changed_sources":["AndroidManifest.xml","src/org/trillionnium/hepta/local/GeneralAppActionPolicy.java","src/org/trillionnium/hepta/local/GeneralAppObservation.java","src/org/trillionnium/hepta/local/GeneralAppReadTaskResult.java","src/org/trillionnium/hepta/local/VlmInferenceAdapter.java"],"comparison_parent_version":1002,"compile_lineage_parent_version":629,"current_parent_change_set":{"bytes":1539,"sha256":"c72c807d22e442fab5e608461f4c3d6ed07b8b5f364b2ccc2db3cb091d567624"},"current_parent_contract":{"bytes":3315,"sha256":"ee86bcaafa67988fae86a94e6066fabd19bbf841563c24bec42d9a5bd9f4d908"},"current_parent_delta":{"bytes":1131,"sha256":"286d96e546f1f2801306441ffc48a6d75e6e3861060df80f4d1ed97783a16dbf"},"current_source_parent_version":568759696,"expected_added_classes":["org/trillionnium/hepta/local/GeneralAppJdHomeProjection.class","org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest$1.class","org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest$Search.class","org/trillionnium/hepta/local/GeneralAppJdReadOnlyRequest.class","org/trillionnium/hepta/local/GeneralAppJdSearchBarNavigation.class","org/trillionnium/hepta/local/GeneralAppReadTaskResult$JdSearch.class","org/trillionnium/hepta/local/VlmInputDiagnostic$Code.class","org/trillionnium/hepta/local/VlmInputDiagnostic$CurrentFrameRejection.class","org/trillionnium/hepta/local/VlmInputDiagnostic$Stage.class","org/trillionnium/hepta/local/VlmInputDiagnostic.class"],"expected_removed_classes":[],"external":{"bytes":22940,"sha256":"6725b547c12d7310ef57ced1086b937adb1eb2a8ec0369254298e5339ba95b6b"},"historical_current_parent_comparison_version":568759695,"historical_current_parent_source_version":568759695,"inherited_source_pins":{"src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java":{"bytes":389756,"sha256":"856ed9e635078d63195e7ee03a38428765f5082a44d967de32f49da97a2a65aa"},"src/org/trillionnium/hepta/background/GeneralAppCompletedRecovery.java":{"bytes":38496,"sha256":"91fe1d9bce51d1643797667ebf89251a561081ad0fe554787fdec1bf30091c50"},"src/org/trillionnium/hepta/background/ProfileOwnedTask.java":{"bytes":276146,"sha256":"e19261e55ddf58776ac0932746efb82efe119da05013b97e1d471bf3d31e716d"},"src/org/trillionnium/hepta/background/ProfileRecoveryProcesses.java":{"bytes":32647,"sha256":"367941603ec6cbbd6aaca6a8627e6dacae1947be7998fed3c641e9b1a16924bf"},"src/org/trillionnium/hepta/background/PublicDetachedHistoryJoin.java":{"bytes":13084,"sha256":"63cc75597b8eb0c66952be5c6105f678b30795785c9eb8ee0951bfaea337ece2"},"src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java":{"bytes":221306,"sha256":"2fd4d44b3a47273ea2aac9ee9222174e3872d9d8db683118bcc92592ec403090"},"src/org/trillionnium/hepta/local/ActionDecision.java":{"bytes":42690,"sha256":"0224e8cc8124242f16dd3cc4f8cbeb07437d1d183d5e048af166b144690b51be"},"src/org/trillionnium/hepta/local/BackgroundSession.java":{"bytes":227552,"sha256":"be180655fd0f49ec79a8004a70119f39f959bcdc8bbc84cdb197e6a526b11a3d"},"src/org/trillionnium/hepta/local/FlightArrivalCityWorkflow.java":{"bytes":22956,"sha256":"0b835d4a00fad4977a007500962cf8721cab95432bd9c9e508521d1803ca02d0"},"src/org/trillionnium/hepta/local/GeneralAppFlightCityPickerProgress.java":{"bytes":13476,"sha256":"d1ceacc9547e1fbc5bc026ee6b680d4c69254314224853e3de1a38f208ba7001"},"src/org/trillionnium/hepta/local/GeneralAppFlightCityTool.java":{"bytes":21412,"sha256":"eacd84e0358e37d867c2abeeb1ec8dc5676eb2d8f9e51bd58167829236472188"},"src/org/trillionnium/hepta/local/GeneralAppFlightResult.java":{"bytes":77593,"sha256":"b197e285bfca3ae6c38b74379429638ffa28b9a95e865efddbbd700d606a7533"},"src/org/trillionnium/hepta/local/GeneralAppNotallyWriteTool.java":{"bytes":28387,"sha256":"a5e224cb91fc3ab8dc5c542cfa6b1bd54fad3cc1e9af20bb9d125311d77d7c5e"},"src/org/trillionnium/hepta/local/GeneralAppSearchOrigin.java":{"bytes":7701,"sha256":"64bf0016c39d3f87391a461abcfdfb29884e3c315bdee0710643a2dbc0e4c1a0"},"src/org/trillionnium/hepta/local/GeneralAppSession.java":{"bytes":215016,"sha256":"b6004b75586139d202b019f0075aaed307b314133c355523ae5e0a0311a1fc73"},"src/org/trillionnium/hepta/local/GeneralAppToolWorkflowOrigins.java":{"bytes":3196,"sha256":"50d5b84d82bf9101e98c58ede90f3933ace403263305412ca874d1b1d27d2bbc"},"src/org/trillionnium/hepta/local/GeneralLfmToolProtocol.java":{"bytes":30470,"sha256":"abfbdaa4925c6d906a1459081f167ae03685715c0dea7851881a4bea4bfcbc14"},"src/org/trillionnium/hepta/local/MainActivity.java":{"bytes":231451,"sha256":"7d868e4cae8da0a94dffd20fd5f869a8a47f72d265a19baef665b08ca5dd9bc6"},"src/org/trillionnium/hepta/local/NotallyNewEditorReadiness.java":{"bytes":2518,"sha256":"1647ba8681da917500d1f94cbfcf8ff29db44bf709bdc88469e37f032d39c143"},"src/org/trillionnium/hepta/local/NotallyTextCommit.java":{"bytes":7341,"sha256":"7eeec89e61b45e934751a5884c6bd7989ac72a3dabfbf0080950f55d06dea214"},"src/org/trillionnium/hepta/local/NotallyWriteWorkflow.java":{"bytes":27002,"sha256":"2c6d96a754da7ded77db766b841147514bf28e5f9cc02ffb5014c04688811bb8"},"src/org/trillionnium/hepta/local/NotesOwnerIntent.java":{"bytes":42328,"sha256":"af6ad939aa81618c628f7a5f79efcc8f0063b138fac8d2b0b0320c3d8f134255"}},"manifest":{"bytes":159624,"sha256":"538a6b916543ca04d303198e7fb15ff5df0242bd6467862af60ffdd566d6dccb"},"outputs":{"bytes":17688,"sha256":"a7602b3a541f456eb3a0edde5d35c4107cd1afb5d05eeaa63e1b3894d80b0c29"},"retained_build_implementation_version":568761,"schema":"hepta568766005.current-source-parent-contract.v1","target_manifest":{"bytes":160364,"sha256":"c8863eb09815b1a4a538bb1165bf4eb919fef9fa5a963146ea475eaa8400135e"},"version_code":568766005}')
CURRENT_SOURCE_CONTRACT_PIN = json.loads('{"bytes":10048,"sha256":"3af044f0ea7f48707b7b45efa44d81d544c0de97fa28d4bcbb3da360939d58d1"}')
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
        need(all(isinstance(n, str) and (LOCAL_JAVA.fullmatch(n) or n in CURRENT_SOURCE_CONTRACT["approved_background_sources"]) for n in names), "source scope limited to local Java or the fixed inherited696 background sources")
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
         "final Root-reviewed1005 source scope remains unbound")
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
    metadata += verify_current_source_parent(root, lock, manifest)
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
    proof["current_source_parent"] = verify_current_class_preservation(current_jar, actual, after_sources, class_source)
    return delta, attribution, proof


def verify_current_source_parent(root, lock, manifest):
    """Current-source custody, separate from retained1002 compiler comparison."""
    c = load(root / "CURRENT-SOURCE-PARENT.json", CURRENT_SOURCE_CONTRACT_PIN)
    need(c == CURRENT_SOURCE_CONTRACT, "fixed current568759696 source-parent contract")
    current = load(root / "current568759696/PUBLIC-SOURCE-MANIFEST.json", c["manifest"])
    ci = load(root / "current568759696/EXTERNAL-INPUTS.json", c["external"])
    cb = load(root / "current568759696/BUILD-RESULT.json", c["build"])
    co = load(root / "current568759696/BUILD-OUTPUT-PINS.json", c["outputs"])
    need(current["version_code"] == 568759696 and current["source_count"] == 868
         and current["java_source_count"] == 579 and len(current["files"]) == 868, "complete current source map")
    need(cb["passed"] is True and cb["version_code"] == 568759696 and cb["application_class_count"] == 2598
         and cb["output_pins"] == c["outputs"] and co["source_manifest"] == c["manifest"]
         and co["compiled_app"] == cb["compiled_app"] and co["unsigned_apk"] == cb["unsigned_apk"], "current build closure")
    history = load(root / "current568759696/CURRENT-SOURCE-PARENT.json", c["current_parent_contract"])
    history_delta = load(root / "current568759696/SOURCE-DELTA.json", c["current_parent_delta"])
    history_changes = load(root / "current568759696/SOURCE-CHANGE-SET.json", c["current_parent_change_set"])
    need(history["version_code"] == 568759696 and history["current_source_parent_version"] == 568759695
         and history["comparison_parent_version"] == 568759695 and history["compile_lineage_parent_version"] == 629
         and history["target_manifest"] == c["manifest"]
         and cb["source_parent_version"] == cb["source_baseline_version"] == 568759695
         and history_delta["version_code"] == 568759696
         and history_delta["source_parent_version"] == history_delta["source_baseline_version"] == 568759695
         and history_delta["source_manifest"] == history_changes["source_manifest"] == c["manifest"]
         and history_delta["source_change_set"] == c["current_parent_change_set"],
         "retain original696 current695 history with its true695 comparison parent")
    need(manifest["version_code"] == 568766005 and rawpin(json_bytes(manifest)) == c["target_manifest"]
         and lock["source_manifest"] == c["target_manifest"], "reviewed target source map")
    d = source_delta(current["files"], manifest["files"])
    need(d == {"changed_sources": c["changed_sources"], "added_sources": c["added_sources"], "removed_sources": []},
         "only reviewed current city/JD/VLM/version source changes may apply")
    changes = {n: {"before": current["files"].get(n), "after": manifest["files"][n]}
               for n in d["changed_sources"] + d["added_sources"]}
    need(changes == c["approved_changes"], "reviewed complete source bytes differ")
    need(all(current["files"].get(n) == manifest["files"].get(n) == row
             for n, row in c["inherited_source_pins"].items()),
         "all actual696 history/recovery and retained current features are byte-identical")
    need(ci["runtime_members"] == lock["runtime_members"] and len(lock["runtime_members"]) == 99
         and sum(n.endswith(".so") for n in lock["runtime_members"]) == 77
         and all(co["unsigned_apk_payload"].get(n) == v for n, v in lock["runtime_members"].items()), "current77/99 retained")
    need(all(ci[k] == lock[k] for k in ("tools", "tool_runtime_libraries", "compiler_dependencies", "compiler_order", "retained_native_source_overrides")),
         "current compiler/runtime source identity changed")
    current_jar = Path("/home/qq/hepta-razr-f555c7f2aaeb-final568759696-r1/build-r1/compiled-app.jar")
    read(current_jar, co["compiled_app"])
    read(root / "current568759696/APPLICATION-CLASSES.json", co["application_classes"])
    return [root / "CURRENT-SOURCE-PARENT.json", current_jar] + [root / "current568759696" / n for n in
        ("PUBLIC-SOURCE-MANIFEST.json", "EXTERNAL-INPUTS.json", "BUILD-RESULT.json", "BUILD-OUTPUT-PINS.json", "APPLICATION-CLASSES.json", "CURRENT-SOURCE-PARENT.json", "SOURCE-DELTA.json", "SOURCE-CHANGE-SET.json")]


def verify_current_class_preservation(new_jar, actual, after_sources, class_source):
    """Retain the original1002 checks and add exact current568759696 unchanged-class custody."""
    root = Path(__file__).resolve().parents[1]
    c = CURRENT_SOURCE_CONTRACT
    current = load(root / "current568759696/PUBLIC-SOURCE-MANIFEST.json", c["manifest"])
    outputs = load(root / "current568759696/BUILD-OUTPUT-PINS.json", c["outputs"])
    old = load(root / "current568759696/APPLICATION-CLASSES.json", outputs["application_classes"])
    old_jar = Path("/home/qq/hepta-razr-f555c7f2aaeb-final568759696-r1/build-r1/compiled-app.jar")
    read(old_jar, outputs["compiled_app"])
    need(len(old) == 2598, "current class count")
    old_owners = classify_classes(old_jar, old, current["files"], class_source)
    new_owners = classify_classes(new_jar, actual, after_sources, class_source)
    allowed = set(c["changed_sources"] + c["added_sources"]) - {"AndroidManifest.xml"}
    changed = sorted(n for n in old.keys() & actual.keys() if old[n] != actual[n])
    added, removed = sorted(actual.keys() - old.keys()), sorted(old.keys() - actual.keys())
    need(all(old_owners[n] in allowed and new_owners[n] in allowed for n in changed), "changed class outside current approved Java")
    need(all(new_owners[n] in allowed for n in added), "added class outside current approved Java")
    need(all(old_owners[n] in allowed for n in removed), "removed class outside current approved Java")
    need(added == c["expected_added_classes"] and removed == c["expected_removed_classes"],
         "only the ten reviewed JD/VLM classes may be added; no current class removed")
    unchanged = {n for n in current["files"].keys() & after_sources.keys()
                 if n.startswith("src/") and n.endswith(".java") and current["files"][n] == after_sources[n]}
    before = {n: old[n] for n, family in old_owners.items() if family in unchanged}
    after = {n: actual[n] for n, family in new_owners.items() if family in unchanged}
    need(before == after, "current unchanged-source class membership or bytes differ")
    return {"version_code": 568766005, "current_source_parent_version": 568759696, "parent_class_count": 2598,
            "unchanged_source_classes_byte_equal": True, "unchanged_source_class_count": len(before),
            "changed": changed, "added": added, "removed": removed}
