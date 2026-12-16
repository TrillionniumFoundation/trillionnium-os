"""Verify the separately namespaced Mobi047 executable, without phone access.

The real compiler receipt binds all translation units and consumed headers. The
packager rechecks its source, Java/native model pins, every runtime byte, every
compiler log and actual ELF closure. These are build checks, not App UID/NPU or
business-task qualification.
"""
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import struct

SOURCE_COMMIT = "61b9a2c37a702eec985703434e7e4a440a413b41"
SOURCE_ARCHIVE_SHA256 = "c7d80f2cfad73550e840e109273c5bb6db318a68c3c8864df36aaf0a5ffb3737"
OFFICIAL_APK_SHA256 = "3330de3de02f06b487508da078a4a99172ab84f8969f7cf0823788566c8c3caa"
MODEL_MANIFEST_SHA256 = "83ccf0b0234649a692371f8d54155350e2b27b13bd8d4bbfa4d98ddb917de454"
WORKER = "libhepta_mobi047_runner.so"
DSP = "libm047-htp-v79.so"
RUNTIME_NAMES = {"libm047.so", "libm047-base.so", "libm047-cpu.so", "libm047-hexagon.so",
                 DSP, "libm047a.so", "libm047a-common.so", "libm04o.so", "libm04t.so", "libm47.so"}
SYSTEM = {"libc.so", "libm.so", "libdl.so", "liblog.so"}
DSP_SYSTEM = {"libc.so", "libgcc.so"}
SOURCE = Path("native/runtime-candidates/mobi047")
BUILD_PROVENANCE = SOURCE / "provenance/ANDROID-BUILD-WIDE-PREFILL-R1.json"
DEPENDENCY_PROVENANCE = SOURCE / "provenance/ANDROID-BUILD-R3.json"
DEPENDENCY_RECEIPT = {"bytes": 565618,
    "sha256": "eb0467246cf420861a94328a568910d757534762048439938a5e5e028d642450"}


def need(value, message):
    if not value:
        raise RuntimeError("Mobi047 " + message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def read_regular(path, maximum, allow_empty=False):
    path = Path(path)
    need(path.resolve(strict=True) == path, "source/runtime path alias rejected")
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW | os.O_CLOEXEC)
    with os.fdopen(fd, "rb") as stream:
        before = os.fstat(stream.fileno())
        need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1
             and (allow_empty or before.st_size > 0) and before.st_size <= maximum,
             "member is not a bounded, single-link regular file: " + str(path))
        raw = stream.read(maximum + 1)
        after, current = os.fstat(stream.fileno()), os.lstat(path)
    identity = lambda s: (s.st_dev, s.st_ino, s.st_size, s.st_mode, s.st_nlink, s.st_mtime_ns, s.st_ctime_ns)
    need(identity(before) == identity(after) == identity(current) and len(raw) == before.st_size,
         "member changed during verification: " + str(path))
    return raw


def strict_json(raw):
    def pairs(rows):
        result = {}
        for key, value in rows:
            need(key not in result, "duplicate JSON key")
            result[key] = value
        return result
    return json.loads(raw, object_pairs_hook=pairs, parse_constant=lambda x: need(False, "nonfinite JSON number"))


def payload(path, pin, allow_empty=False):
    need(type(pin.get("bytes")) is int and 0 <= pin["bytes"] <= 16 * 1024 * 1024
         and isinstance(pin.get("sha256"), str) and re.fullmatch("[0-9a-f]{64}", pin["sha256"]),
         "invalid bounded file pin")
    raw = read_regular(path, max(1, pin["bytes"]), allow_empty)
    need(len(raw) == pin["bytes"] and sha(raw) == pin["sha256"], "member identity differs: " + str(path))
    return raw


def java_file_rows(java, method):
    match = re.search(r"public static FilePin\[\] " + method + r"\(\)\{return new FilePin\[\]\{(.*?)\};\}", java, re.S)
    need(match is not None, "Java closed file array absent: " + method)
    rows = re.findall(r'new FilePin\("([^"\n]+)",(\d+)L,"([0-9a-f]{64})"\)', match.group(1))
    need(len(rows) == match.group(1).count("new FilePin("), "Java file pin syntax differs")
    result = {name: {"name": name, "bytes": int(size), "sha256": digest} for name, size, digest in rows}
    need(len(result) == len(rows), "duplicate Java file identity")
    return result


def load_pins(root):
    root = Path(root).resolve(strict=True)
    pins = strict_json(read_regular(root / "native/local-mobi047-runtime-pins.json", 131072))
    need(pins.get("schema") == "hepta.mobi047.worker-packaging.v1"
         and pins.get("worker_build_qualified") is True and pins.get("phone_execution_qualified") is False,
         "build-only packaging identity differs")
    need(pins.get("source_commit") == SOURCE_COMMIT and pins.get("source_archive_sha256") == SOURCE_ARCHIVE_SHA256
         and pins.get("official_apk_sha256") == OFFICIAL_APK_SHA256, "upstream version differs")
    raw = payload(root / BUILD_PROVENANCE, pins["build_receipt"])
    receipt = strict_json(raw)
    need(pins.get("dependency_build_receipt") == DEPENDENCY_RECEIPT,
         "the original complete dependency build must remain fixed")
    dependency_receipt = strict_json(payload(root / DEPENDENCY_PROVENANCE, DEPENDENCY_RECEIPT))
    for key, expected in {"schema": "hepta.mobi047.android-build.v1", "passed": True,
            "phone_operations": 0, "model_or_accelerator_execution": False,
            "apk_integration_qualified": False, "all_abi_consumers_use_mobi047": True,
            "source_commit": SOURCE_COMMIT, "source_archive_sha256": SOURCE_ARCHIVE_SHA256,
            "official_apk_sha256": OFFICIAL_APK_SHA256, "llama_translation_units": 161,
            "controller_translation_units": 8}.items():
        need(type(dependency_receipt.get(key)) is type(expected) and dependency_receipt[key] == expected,
             "original dependency compiler scope differs: " + key)
    for key, expected in {"schema": "hepta.mobi047.wide-prefill-worker-build.v1", "passed": True,
            "phone_operations": 0, "model_or_accelerator_execution": False,
            "reused_dependencies": 10, "reused_dependency_bytes_unchanged": True,
            "all_abi_consumers_use_mobi047": True, "controller_translation_units_recompiled": 8,
            "new_llama_compile": False, "patched_llama_reused_by_exact_sha256": True,
            "close_eof_worker_logic_preserved_by_whole_inverse": True,
            "host_gate_prebuild_java_snapshot": True, "final_app_java_protocol_qualification": False,
            "wide_prefill_phone_execution_qualified": False, "trained_top_k": 8, "decode_window": 8,
            "complete_layer_experts_required": 256, "packed_bank_delta_bytes": 288 * 1024 * 1024,
            "dynamic_backend_plugin_loads_removed": True,
            "htp0_htp1_required_cpu_fallback_absent": True, "original_source_inputs_verified": 260}.items():
        need(type(receipt.get(key)) is type(expected) and receipt[key] == expected,
             "actual successor worker compiler scope differs: " + key)
    need({k: receipt["parent_build"][k] for k in ("bytes", "sha256")} == DEPENDENCY_RECEIPT
         and receipt["parent_worker_sha256"] == dependency_receipt["worker"]["sha256"]
         and receipt["compiler_version"] == dependency_receipt["compiler_version"],
         "worker successor must bind the same original dependency build and compiler")
    need(receipt.get("wide_prefill_parameters") == {"moe_slot_bank": 256, "n_batch": 256, "n_ubatch": 256},
         "fixed complete-layer prefill profile differs")
    members = pins.get("members")
    need(isinstance(members, list) and members == receipt.get("members")
         and len(members) == 11 and {m["name"] for m in members} == RUNTIME_NAMES | {WORKER},
         "exact private 11-member runtime differs")
    by_name = {m["name"]: m for m in members}
    need([m for m in members if m["name"] != WORKER] ==
         [m for m in dependency_receipt["members"] if m["name"] != WORKER],
         "all ten dependency ELFs must remain byte-identical to their complete original build")
    for row in members:
        need(set(row) == {"name", "bytes", "sha256", "needed"}
             and isinstance(row["needed"], list) and len(row["needed"]) == len(set(row["needed"])),
             "invalid ELF member pin")
        allowed = DSP_SYSTEM if row["name"] == DSP else SYSTEM | RUNTIME_NAMES
        need(set(row["needed"]) <= allowed, "dependency leaves its private runtime")
    need({k: receipt["worker"][k] for k in ("bytes", "sha256")} ==
         {k: by_name[WORKER][k] for k in ("bytes", "sha256")}, "worker receipt differs")
    dependency_raw = payload(root / SOURCE / "runtime-dependencies.json", pins["runtime_manifest"])
    dependency = strict_json(dependency_raw)
    need((json.dumps(dependency, sort_keys=True, separators=(",", ":")) + "\n").encode() == dependency_raw,
         "runtime manifest must retain exact canonical encoding")
    need(dependency.get("source_commit") == SOURCE_COMMIT
         and dependency.get("official_apk_sha256") == OFFICIAL_APK_SHA256
         and dependency.get("patch_sha256") == dependency_receipt.get("patch_sha256")
         and dependency.get("libraries") == [{k: row[k] for k in ("name", "bytes", "sha256")}
                                            for row in members if row["name"] != WORKER]
         and receipt.get("runtime_manifest_sha256") == sha(dependency_raw)
         and dependency_receipt.get("runtime_manifest_sha256") == sha(dependency_raw)
         and dependency_receipt.get("runtime_manifest_file_sha256") == sha(dependency_raw), "runtime manifest binding differs")
    original_records = dependency_receipt.get("records")
    need(isinstance(original_records, list) and len(original_records) == 184
         and len({r["name"] for r in original_records}) == 184
         and all(type(r.get("returncode")) is int and r["returncode"] == 0 for r in original_records),
         "complete original 161-TU dependency compiler/linker/ELF command set is required")
    records = receipt.get("records")
    command_names = {"compiler-version", "hepta-controller-runtime", "hepta-mobi-worker",
                     "compile-existing-generation-bridge", "link-app-uid-worker", "strip-app-uid-worker",
                     "linked-exports-libm047-cpu.so", "linked-exports-libm047-hexagon.so"}
    command_names.update("server-server-" + name for name in ("chat", "task", "queue", "common", "context"))
    command_names.update("elf-" + Path(m["name"]).stem for m in members)
    need(isinstance(records, list) and len(records) == 24
         and {r["name"] for r in records} == command_names
         and all(type(r.get("returncode")) is int and r["returncode"] == 0 for r in records),
         "complete actual 8-TU successor compiler/linker/ELF command set is required")
    bridge = [r for r in records if r["name"] == "compile-existing-generation-bridge"]
    need(len(bridge) == 1 and "-MMD" in bridge[0]["argv"] and "-MF" in bridge[0]["argv"],
         "C generation bridge dependency proof is missing")
    inputs = receipt.get("source_inputs")
    original_inputs = dependency_receipt.get("source_inputs")
    need(isinstance(original_inputs, list) and len(original_inputs) == 260
         and len({r["path"] for r in original_inputs}) == 260,
         "complete original dependency compiler consumed-input set differs")
    need(isinstance(inputs, list) and len(inputs) == 118 and len({r["path"] for r in inputs}) == 118,
         "complete successor worker compiler consumed-input set differs")
    prefixes = [pins[key].rstrip("/") + "/" for key in
                ("compiler_app_source_root", "compiler_generation_bridge_source_root")]
    need(len(set(prefixes)) == 2 and not any(a.startswith(b) for a in prefixes for b in prefixes if a != b),
         "compiler source roots overlap")
    expected_sources = [{"path": r["path"][len(prefix):], "bytes": r["bytes"], "sha256": r["sha256"]}
                        for r in inputs for prefix in prefixes if r["path"].startswith(prefix)]
    need(expected_sources == pins.get("compiled_app_sources") and len(expected_sources) == 13,
         "all C/C++ production inputs must be source-bound")
    for row in expected_sources:
        rel = Path(row["path"])
        need(not rel.is_absolute() and ".." not in rel.parts and rel.parts[0] == "native",
             "unsafe compiler input path")
        payload(root / rel, row)
    original_by_path = {r["path"]: r for r in original_inputs}
    generated = [r for r in original_inputs if r["path"].endswith("/generated/runtime-pins.h")]
    need(len(generated) == 1, "original generated runtime header missing")
    for row in inputs:
        path = row["path"]
        if any(path.startswith(prefix) for prefix in prefixes):
            continue
        if row == receipt["parent_build"] or row == receipt["host_gate"]:
            continue
        if row in [r["compiler_host_copy"] for r in receipt["host_gate_source_mapping"] +
                   receipt["host_gate_artifact_mapping"]]:
            continue  # These immutable prebuild evidence bytes are completely checked below.
        if path.endswith("/generated/runtime-pins.h"):
            need(all(row[k] == generated[0][k] for k in ("bytes", "sha256")),
                 "compiled dependency manifest header changed")
        elif path == str(Path(receipt["parent_build"]["path"]).parent / "runtime-dependencies.json"):
            need(all(row[k] == pins["runtime_manifest"][k] for k in ("bytes", "sha256")),
                 "compiled original runtime manifest changed")
        else:
            need(original_by_path.get(path) == row, "successor consumed a changed or unknown upstream input")
    gate_raw = payload(root / SOURCE / "provenance/PREFILL-HOST-R2.json", receipt["host_gate"])
    need(sha(gate_raw) == "f684dffb8d4eddd17fcc3c2ebae5c4714fd409893be023d3674e860e05d655d1",
         "exact executed prebuild capacity/READY proof required")
    gate = strict_json(gate_raw)
    need(gate.get("schema") == "hepta.mobi047.wide-prefill-host.v1"
         and gate.get("passed") is True and gate.get("source_files_unchanged") is True
         and gate.get("whole_parent_inverse_equal") is True
         and gate.get("parameters") == receipt["wide_prefill_parameters"]
         and gate.get("trained_top_k") == 8 and gate.get("decode_window") == 8
         and gate.get("bank_delta_bytes") == 288 * 1024 * 1024
         and gate.get("phone_operations") == 0 and gate.get("model_or_accelerator_execution") is False
         and gate.get("throughput_improvement_measured") is False
         and gate.get("current_wide_profile_device_memory_measured") is False
         and gate.get("strict_release8") is True and gate.get("java_protocol_assertions") == 123
         and gate.get("native_capacity", {}).get("cases") == 20
         and gate.get("native_capacity", {}).get("assertions") == 20,
         "complete-layer host capacity and READY scope differs")
    gate_records = gate.get("records")
    need(type(gate_records) is list and [r.get("name") for r in gate_records] ==
         ["compile-capacity", "capacity", "compile-ready-contract", "actual-ready-contract"]
         and all(type(r.get("returncode")) is int and r["returncode"] == 0 for r in gate_records),
         "original host compiler and execution set differs")
    mapped = receipt.get("host_gate_source_mapping")
    artifacts = receipt.get("host_gate_artifact_mapping")
    expected_artifacts = [r[stream] for r in gate_records for stream in ("stdout", "stderr")] + [
        gate["generated_capacity_unit"]]
    need(type(mapped) is list and len(mapped) == 58
         and [r["original"] for r in mapped] == gate["source_inputs"]
         and len({r["path"] for r in gate["source_inputs"]}) == 58,
         "complete immutable prebuild source mapping differs")
    need(type(artifacts) is list and len(artifacts) == 9
         and [r["original"] for r in artifacts] == expected_artifacts,
         "complete actual prebuild log/generated-unit mapping differs")
    snapshot_root = Path(receipt["host_gate"]["path"]).parent / "evidence"
    snapshot_inputs = {}
    for row in mapped + artifacts:
        current, original = row["compiler_host_copy"], row["original"]
        need(set(current) == {"path", "bytes", "sha256"}
             and current["path"] == str(snapshot_root / original["sha256"])
             and current in inputs and all(original[k] == current[k] for k in ("bytes", "sha256")),
             "prebuild snapshot differs from actual consumed evidence")
        raw_snapshot = payload(root / SOURCE / "provenance/wide-prefill-evidence" / original["sha256"],
                               current, allow_empty=True)
        snapshot_inputs[current["path"]] = current
    need(len(snapshot_inputs) == 59, "complete immutable evidence snapshot set differs")
    need(strict_json(payload(root / SOURCE / "provenance/wide-prefill-evidence" /
                             gate_records[1]["stdout"]["sha256"], gate_records[1]["stdout"])) ==
         gate["native_capacity"], "capacity summary differs from actual executable stdout")
    java_output = payload(root / SOURCE / "provenance/wide-prefill-evidence" /
                          gate_records[3]["stdout"]["sha256"], gate_records[3]["stdout"]).decode("utf-8")
    need("PASS" in java_output and "123" in java_output, "actual READY contract assertions absent")
    for relative in ("controller-runtime.cpp", "mobi-worker.cpp"):
        suffix = "/native/runtime-candidates/mobi047/" + relative
        gate_sources = [r for r in gate["source_inputs"] if r["path"].endswith(suffix)]
        compiler_sources = [r for r in inputs if r["path"].endswith(suffix)]
        need(len(gate_sources) == len(compiler_sources) == 1
             and all(gate_sources[0][k] == compiler_sources[0][k] for k in ("bytes", "sha256")),
             "current native profile source differs from executed gate")
    parent_linked = strict_json(payload(root / SOURCE / "provenance/ANDROID-BUILD-LINKED-BACKENDS-R1.json",
        {"bytes": 58452, "sha256": "8c58fd505c5ab8616530fd86e61bd7d706c318984d042299691d55639ee987d7"}))
    need(parent_linked["passed"] is True and
         gate["parent_sources"] == {
             "runtime": "7f83adcb0b0e92d3638641bbdc91ee46fe6116765b333a30539694eadf4597e4",
             "worker": "77fa310df9dc7213b8707c1c1126f5824b29d2cca66d62533ed0300ca53acddd",
             "contract": "c68dd3d1a54b0a9bbfb02c731b04a01a56f2e26ce1821d39998850323be066df"}
         and parent_linked["dynamic_backend_plugin_loads_removed"] is True
         and parent_linked["close_eof_worker_source_unchanged"] is True,
         "preserved linked-registry and close/EOF production parent differs")
    exports = receipt.get("actual_linked_elf_exports")
    need(isinstance(exports, list) and len(exports) == 2, "actual linked registry export proof absent")
    for row, (name, symbol) in zip(exports, (("libm047-cpu.so", "ggml_backend_cpu_reg"),
                                           ("libm047-hexagon.so", "ggml_backend_hexagon_reg"))):
        need(Path(row["library"]["path"]).name == name and row.get("linked_registry_symbol") == symbol
             and row.get("plugin_init_exported") is False
             and all(row["library"][k] == by_name[name][k] for k in ("bytes", "sha256")),
             "fixed linked backend export identity differs")
    need(read_regular(root / "native/vlm-worker/native/owned-generation.inc", 131072) ==
         read_regular(root / "native/owned-generation.inc", 131072), "ordinary generation cleanup core changed")
    candidate = strict_json(read_regular(root / SOURCE / "pins.json", 65536))
    need(candidate["upstream_commit"] == SOURCE_COMMIT and candidate["patch_sha256"] == dependency_receipt["patch_sha256"],
         "TLS patch/source identity differs")
    for row in candidate["patched_sources"][:2]:
        matches = [r for r in original_inputs if r["path"].endswith("/mobi047-source/" + row["path"])]
        need(len(matches) == 1 and all(matches[0][k] == row[k] for k in ("bytes", "sha256")),
             "actual llama compilation must include the reviewed TLS source: " + row["path"])
    java = read_regular(root / "src/org/trillionnium/hepta/local/Mobi047Pins.java", 131072).decode()
    for key, expected in {"WORKER": WORKER, "SOURCE_COMMIT": SOURCE_COMMIT,
            "WORKER_SHA256": by_name[WORKER]["sha256"], "RUNTIME_MANIFEST_SHA256": sha(dependency_raw),
            "MODEL_MANIFEST_SHA256": MODEL_MANIFEST_SHA256}.items():
        need(re.findall(r'\b' + key + r'\s*=\s*"([^"\n]+)"', java) == [expected], "Java identity differs: " + key)
    need(re.findall(r"\bWORKER_BYTES\s*=\s*(\d+)L", java) == [str(by_name[WORKER]["bytes"])], "Java worker size differs")
    need(java_file_rows(java, "runtimeFiles") == {r["name"]: r for r in dependency["libraries"]},
         "Java runtime byte pins differ")
    manifest = read_regular(root / SOURCE / "model-pins/SHA256SUMS", 65536)
    need(sha(manifest) == MODEL_MANIFEST_SHA256, "original 45-member model manifest changed")
    verified_raw = read_regular(root / SOURCE / "model-pins/MODEL-VERIFIED.json", 65536)
    need(sha(verified_raw) == "3806c06ac4c69aca82890da1759ffd2a19aec7a9af677884026b072efd49fb6a",
         "historical model verification provenance changed")
    verified = strict_json(verified_raw)
    need(len(verified["files"]) == 45 and sum(r["size"] for r in verified["files"]) == 19315173512,
         "fixed original model inventory differs")
    selected = {r["path"]: {"name": r["path"], "bytes": r["size"], "sha256": r["sha256"]}
                for r in verified["files"] if r["path"] == "minicpm47-les-hexagon.gguf"
                or r["path"].startswith("experts-htp-tiled/")}
    need(len(selected) == 43 and java_file_rows(java, "modelFiles") == selected,
         "Java must pin the full text subset of the original model")
    native = read_regular(root / SOURCE / "model-pins.h", 65536).decode()
    native_rows = re.findall(r'\{"([^"\n]+)",(\d+)ULL,"([0-9a-f]{64})"\}', native)
    native_map = {n: {"name": n, "bytes": int(s), "sha256": h} for n, s, h in native_rows}
    need(len(native_rows) == 43 and native_map == selected, "Java/native full model pins differ")
    return pins, receipt


def verify_mobi047_dynamic(name, dynamic, member):
    needed = re.findall(r"\(NEEDED\).*?\[([^]]+)\]", dynamic)
    need(needed == member["needed"], "actual ELF dependency list differs: " + name)
    paths = re.findall(r"\((RUNPATH|RPATH)\).*?\[([^]]*)\]", dynamic)
    tags = re.findall(r"\((RUNPATH|RPATH)\)", dynamic)
    expected = [("RUNPATH", "$ORIGIN")] if name in {WORKER, "libm047a.so"} else []
    need(paths == expected and tags == [x[0] for x in expected], "actual ELF library search policy differs: " + name)
    sonames = re.findall(r"\(SONAME\).*?\[([^]]+)\]", dynamic)
    need(sonames == ([] if name == WORKER else [name]), "actual private ELF SONAME differs: " + name)
    return {"name": name, "needed": needed, "runpath": "$ORIGIN" if expected else None,
            "runtime_resolution_proven": False, "old_geniex_ggml_abi_admitted": False}


def verify_mobi047_runtime(root, runtime_dir):
    root, runtime = Path(root).resolve(strict=True), Path(runtime_dir).resolve(strict=True)
    pins, receipt = load_pins(root)
    raw = payload(runtime / "ANDROID-BUILD-RESULT.json", pins["build_receipt"])
    need(raw == read_regular(root / BUILD_PROVENANCE, 2 * 1024 * 1024),
         "runtime compiler receipt differs from frozen source")
    payload(runtime / "runtime-dependencies.json", pins["runtime_manifest"])
    original = strict_json(payload(runtime / "dependency-build/ANDROID-BUILD-RESULT.json", DEPENDENCY_RECEIPT))
    for build, directory in ((receipt, runtime), (original, runtime / "dependency-build")):
        for rec in build["records"]:
            for stream in ("stdout", "stderr"):
                row = rec[stream]
                need(Path(row["path"]).name == rec["name"] + "." + stream, "compiler log filename differs")
                payload(directory / "logs" / Path(row["path"]).name, row, allow_empty=True)
    generated = [r for r in receipt["source_inputs"] if r["path"].endswith("/generated/runtime-pins.h")]
    need(len(generated) == 1, "compiled runtime manifest header is absent")
    payload(runtime / "generated/runtime-pins.h", generated[0])
    result = {}
    for row in pins["members"]:
        name = row["name"]
        data = payload(runtime / "lib" / name, row)
        need(len(data) >= 52 and data[:4] == b"\x7fELF" and data[5] == 1
             and struct.unpack_from("<H", data, 16)[0] == 3, "runtime member is not a little-endian DYN ELF")
        if name == DSP:
            need(data[4] == 1 and struct.unpack_from("<H", data, 18)[0] == 164
                 and struct.unpack_from("<I", data, 36)[0] == 0x79, "DSP must be exact Hexagon v79 ELF32")
        else:
            need(data[4] == 2 and struct.unpack_from("<H", data, 18)[0] == 183, "host member must be AArch64 ELF64")
        result[name] = {**row, "path": runtime / "lib" / name,
                        "provenance": "mobi047_private_abi_android_build_with_tls_raii",
                        "build_receipt_sha256": sha(raw), "phone_execution_qualified": False}
    return result
