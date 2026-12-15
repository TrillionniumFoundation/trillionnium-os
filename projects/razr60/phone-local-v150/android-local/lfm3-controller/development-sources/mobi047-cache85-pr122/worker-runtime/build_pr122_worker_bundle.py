#!/usr/bin/env python3
"""Build one isolated 8-TU worker/runtime successor from the actual qualified PR122 DSP; no Phone or APK write."""
import argparse
import concurrent.futures
import copy
import types
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import signal
import struct
import subprocess
import sys
import time
import zipfile

HERE = Path(__file__).resolve().parent
INPUTS_SHA = "9d3daa9901dfce1b0040e57eeb7ccaec3dc9c82021b7cd9dda76624828a5971b"
BUNDLE = Path("/home/qq/hepta-6dcd-cache85-pr122-v79-r2")
CURRENT = Path("/home/qq/hepta-d930-integrated239-r1/build-r1")
QUALIFICATIONS = {
    "native": ("build-r2/RESULT.json", 18870, "75db2968f36329e1088084e466058e11d98519d6efe230b6c3f11b544d5c573b",
               "build-r2/CANDIDATE-IDENTITY.json", 1266, "e23e4b99ee928b94825541451a0ad25b1b8fcdfa3d65eb55b669d39194d3024b"),
    "objects": ("object-audit-r2/RESULT.json", 27735, "3c7ad239c3202ec668a493eb0fe85955ab2049b19edc6f770bcddea923baf316",
                "object-audit-r2/OBJECT-AUDIT-IDENTITY.json", 1156, "d692c769f1465f6b75bd6173f3387c680e1ba276ca939cd464b34e16d1d22933"),
    "numerical": ("numerical-r3/RESULT.json", 42328, "b710651489e787e78b52a328738bd2dec9c11d6dbe81da330fc539aa4d5e4b18",
                  "numerical-r3/SIMULATOR-IDENTITY.json", 1982, "39b8afcc14f81807785a20959812bd83bc049e1d9f0226d7bef6834a2e8150b1"),
    "inspection": ("arm-integration-inspection-r1/RESULT.json", 40564, "44a9eb97aed4b31d35f3711a31b64b624a133f1fcad4f220078356d913b618c3",
                   "arm-integration-inspection-r1/INSPECTION-IDENTITY.json", 724, "35c793226d187fc3484bcdb78a8d4bb348b1d931d26f75700e5a4b1adb218bcd"),
}
CURRENT_SOURCE_MAP = (224559, "5b8f0e5e3d67297541686260bd133aa340689b08ce1702c6bea58c41aa0188ed")
BASELINE_APK = (48005759, "f12ed567240cc85dc9953f9cf759b6cf5330b0489f870b0f9d5af1aaa6cd7a20")
BASELINE_MANIFEST = (1464, "928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856")
JAVA_SOURCE_PIN = (8884, "572db98ba4b8b0ce4c8a77636e05101016e6944d8aee0ff84d71576c2479c011")
EXPECTED_PRIVATE = (1011016, "0388a550748b9afce397ccefaa3edd9deac202dcaca2c022de95362c4f51111c")
EXPECTED_RUNTIME = (1464, "9a7173da9007d81e5e0ce1c83da470b87f506e71088514d7648cd1ec7853a813")
EXPECTED_HEADER = (1165, "bc24bd29e769899a318089250258e6fe364928cbe89a7add35719ae7de81ea1c")
NDK_PROPERTIES = (108, "c00aa236fdb205e9be9edd9e2169763e48aca52735efff4e16f34205d49783b5")
FORBIDDEN_OLD_WORKERS = {
    "deda9bfde8c17fc002f9b0b4b4174dd89d66bde8e8dfee1772faa38ec8ca922b",
    "4f7b555c4978f1b1b533f0263949f25b74979ca706dee0b7179b898195f539cf",
}

WORKER = "libhepta_mobi047_runner.so"
DSP = "libm047-htp-v79.so"
START = time.monotonic()
DEADLINE = START + 1500
R = {"schema": "hepta.mobi047.cache85-pr122.worker-bundle.host-build.v1", "passed": False,
     "phone_operations": 0, "model_or_DSP_execution": 0, "tests_executed": 0,
     "apk_built": False, "signed": False, "installed": False, "records": [], "phase": "entry"}


def need(ok, reason):
    if not ok:
        raise RuntimeError(reason)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def stable(path, expected=None, limit=8 << 20):
    path = Path(path)
    need(path.is_absolute() and path.is_file() and not path.is_symlink(), "absolute regular input required: " + str(path))
    a = path.stat()
    need(a.st_size <= limit, "finite input limit: " + str(path))
    raw = path.read_bytes()
    b = path.stat()
    need((a.st_dev, a.st_ino, a.st_size, a.st_mtime_ns, a.st_ctime_ns) ==
         (b.st_dev, b.st_ino, b.st_size, b.st_mtime_ns, b.st_ctime_ns), "input changed while read")
    if expected:
        need(len(raw) == expected["bytes"] and sha(raw) == expected["sha256"], "whole input differs: " + str(path))
    return raw


def ref(path, expected=None, links=False):
    invoked = Path(path)
    path = invoked.resolve(strict=True) if links else invoked
    need(path.is_absolute() and path.is_file() and not path.is_symlink(), "regular identity input required")
    a = path.stat()
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    b = path.stat()
    need((a.st_dev, a.st_ino, a.st_size, a.st_mtime_ns, a.st_ctime_ns) ==
         (b.st_dev, b.st_ino, b.st_size, b.st_mtime_ns, b.st_ctime_ns), "identity input changed")
    row = {"path": str(path), "bytes": b.st_size, "sha256": digest.hexdigest()}
    if expected:
        need(all(row[k] == expected[k] for k in ("bytes", "sha256")), "identity differs: " + str(path))
    if links:
        row["invoked_path"] = str(invoked)
    return row


def write_new(path, raw):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("xb") as stream:
        os.chmod(path, 0o600)
        stream.write(raw)
        stream.flush()
        os.fsync(stream.fileno())


def json_new(path, value):
    write_new(path, (json.dumps(value, sort_keys=True, indent=2) + "\n").encode())


def runtime_outputs(identity):
    canonical = (json.dumps(identity, sort_keys=True, separators=(",", ":")) + "\n").encode()
    header = '#pragma once\nstatic const char * mobi_runtime_manifest_sha256="' + sha(canonical) + '";\n'
    header += 'static const MobiPin mobi_runtime_pins[]={\n'
    for row in identity["libraries"]:
        header += '  {' + json.dumps(row["name"]) + ',' + str(row["bytes"]) + 'ULL,' + json.dumps(row["sha256"]) + '},\n'
    return canonical, (header + '};\n').encode()


def run(root, name, argv, env, timeout=600):
    argv = list(map(str, argv))
    remaining = DEADLINE - time.monotonic()
    need(remaining > 0, "overall worker build deadline")
    begin = time.monotonic()
    stdout, stderr = root / "logs" / (name + ".stdout"), root / "logs" / (name + ".stderr")
    record = {"name": name, "argv": argv, "cwd": str(root)}
    R["records"].append(record)
    with stdout.open("xb") as out, stderr.open("xb") as err:
        child = subprocess.Popen(argv, cwd=root, env=env, stdin=subprocess.DEVNULL,
                                 stdout=out, stderr=err, start_new_session=True)
        try:
            code = child.wait(timeout=min(timeout, remaining))
        except subprocess.TimeoutExpired:
            # The child is unreaped; signal only this invocation's owned group.
            try:
                os.killpg(child.pid, signal.SIGKILL)
            except ProcessLookupError:
                pass
            code = child.wait()
            record["timed_out"] = True
    record.update(exit_code=code, elapsed_seconds=round(time.monotonic() - begin, 6),
                  stdout=ref(stdout), stderr=ref(stderr))
    need(code == 0 and not record.get("timed_out"), "HOST command failed: " + name)
    need(stdout.stat().st_size <= 32 << 20 and stderr.stat().st_size <= 32 << 20, "command output bound")
    return stdout


def dependency_paths(path):
    text = stable(path).decode().replace("\\\n", " ")
    need(":" in text, "compiler dependency rule missing")
    return {Path(item).resolve(strict=True) for item in shlex.split(text.split(":", 1)[1])}


def as_pin(value):
    return {"bytes": value[0], "sha256": value[1]}


def fixed_module(path, pin, name):
    raw = stable(path, as_pin(pin), 2 << 20)
    module = types.ModuleType(name)
    module.__file__ = str(path)
    exec(compile(raw, str(path), "exec"), module.__dict__)
    return module, ref(path, as_pin(pin))


def qualified_inputs():
    m, builder_ref = fixed_module(BUNDLE / "candidate/build_cache85_pr122_v79.py",
        (36033, "ba80095d935fd2e28fa7687cf83232dcb3958cbee14b24f582742e92fe39a621"), "exact_native_helpers")
    inspector, inspector_ref = fixed_module(BUNDLE / "inputs/arm-integration-r1/inspect_runtime_inputs.py",
        (15757, "0f8f0613e6361574a9b02a5449b2fc39d9e4d9066411e474de671d75b63d3d41"), "exact_static_ELF_helpers")
    contract = m.load_contract()
    base = m.load_base_builder(BUNDLE / "inputs/build_v79.py", contract)
    observed = [builder_ref, inspector_ref,
        ref(BUNDLE / "candidate/BUILD-CONTRACT.json", {"bytes": 6781, "sha256": m.CONTRACT_SHA256}),
        ref(BUNDLE / "inputs/build_v79.py", contract["base_builder"])]
    records = {}
    for name, (rp, rb, rh, mp, mb, mh) in QUALIFICATIONS.items():
        result_path, marker_path = BUNDLE / rp, BUNDLE / mp
        result_raw, marker_raw = stable(result_path, as_pin((rb, rh))), stable(marker_path, as_pin((mb, mh)))
        result, marker = json.loads(result_raw), json.loads(marker_raw)
        result_ref, marker_ref = ref(result_path, as_pin((rb, rh))), ref(marker_path, as_pin((mb, mh)))
        need(result["passed"] is True and marker["completed_result"] == result_ref
             and marker["runtime_activation_allowed"] is False, "Exact completed component qualification required: " + name)
        observed.extend((result_ref, marker_ref))
        records[name] = {"result": result, "marker": marker, "result_ref": result_ref,
                         "marker_ref": marker_ref, "raw": result_raw}
    native, objects, numerical, inspection = [records[k]["result"] for k in ("native", "objects", "numerical", "inspection")]
    m.require_successor_result(native, contract)
    need(records["native"]["marker"]["schema"] == "hepta.mobi047.cache85-pr122.v79.raw-artifact.v1"
         and records["native"]["marker"]["raw_dsp"] == native["output"], "Native final artifact marker binding")
    raw_ref = native["output"]
    need(raw_ref["path"] == str(BUNDLE / "build-r2/build-v79/libggml-htp-v79.so")
         and (raw_ref["bytes"], raw_ref["sha256"]) ==
             (1011016, "f66e3afb43b36f938acd109722a60521e26d23316b812ed0bb28e801e3d6407a"),
         "Exact actual PR122 DSP required")
    need(objects["schema"] == "hepta.pr122.v79.actual-object-link-audit.v1"
         and objects["phase"] == "actual-object-link-elf-inventory-complete"
         and objects["object_count"] == 37 and objects["actual_link_object_binding_passed"]
         and objects["raw_DSP"] == raw_ref, "Actual 37-object link audit required")
    need(numerical["schema"] == "hepta.pr122.v79.extracted-kernel-simulator.v1"
         and numerical["phase"] == "extracted-kernel-simulator-qualified"
         and numerical["native_raw_DSP"] == raw_ref and numerical["simulator_invocations_completed"] == 1
         and numerical["comparison"]["candidate_passed"] and numerical["comparison"]["candidate_cases"] == 24
         and numerical["comparison"]["candidate_failed_lanes"] == 0
         and numerical["comparison"]["control_cases"] == 24 and numerical["comparison"]["control_corruption_observed"]
         and numerical["probe_files_postguard_passed"] and numerical["private_host_runtime_postguard_passed"],
         "Actual scoped numerical result required; this is not full-model or Phone qualification")
    need(inspection["schema"] == "hepta.pr122.native-integration-input-inspection.v1"
         and inspection["phase"] == "integration-input-inspection-complete"
         and inspection["DSP_defined_dynamic_ABI_equal_to_actual239"] and inspection["input_postguard_passed"]
         and inspection["published239_pins_match_actual239_APK"]
         and inspection["NDK"]["available"] and inspection["ARM_runtime_libraries_requiring_source_rebuild"] == []
         and inspection["private_DSP_derived_in_memory"] == as_pin(EXPECTED_PRIVATE),
         "Actual current239 static integration inspection required")
    return m, base, inspector, records, observed


def propose_java(java, before_worker, worker, baseline, runtime):
    raw = java.decode("utf-8")
    old_dsp = next(row for row in baseline["libraries"] if row["name"] == DSP)
    new_dsp = next(row for row in runtime["libraries"] if row["name"] == DSP)
    replacements = [
        ("WORKER_BYTES=" + str(before_worker["bytes"]) + "L", "WORKER_BYTES=" + str(worker["bytes"]) + "L"),
        ('WORKER_SHA256="' + before_worker["sha256"] + '"', 'WORKER_SHA256="' + worker["sha256"] + '"'),
        ('RUNTIME_MANIFEST_SHA256="' + BASELINE_MANIFEST[1] + '"', 'RUNTIME_MANIFEST_SHA256="' + EXPECTED_RUNTIME[1] + '"'),
        ('new FilePin("' + DSP + '",' + str(old_dsp["bytes"]) + 'L,"' + old_dsp["sha256"] + '")',
         'new FilePin("' + DSP + '",' + str(new_dsp["bytes"]) + 'L,"' + new_dsp["sha256"] + '")')]
    candidate = raw
    for old, new in replacements:
        need(candidate.count(old) == 1, "Unique exact Java pin replacement")
        candidate = candidate.replace(old, new)
    restored = candidate
    for old, new in reversed(replacements):
        need(restored.count(new) == 1, "Unique Java reverse mapping")
        restored = restored.replace(new, old)
    need(restored == raw, "Java changes outside five pin values")
    return candidate.encode("utf-8")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--ndk-root", type=Path, required=True, help="actual verified Linux r28c root; historical path is not assumed to exist")
    p.add_argument("--output", type=Path, required=True, help="new direct child of the fixed native bundle")
    a = p.parse_args()
    inputs_raw = stable(HERE / "WORKER-INPUTS.json")
    need(sha(inputs_raw) == INPUTS_SHA, "reviewed worker input manifest differs")
    root = a.output
    need(root.is_absolute() and root.parent.resolve(strict=True) == BUNDLE
         and not os.path.lexists(root), "Fresh direct bundle output; no implicit resume")
    os.umask(0o077)
    root.mkdir(mode=0o700)
    m = base = None
    success_marker = None
    try:
        for name in ("logs", "objects", "generated", "lib", "tmp"):
            (root / name).mkdir(mode=0o700)
        write_new(root / "ORIGINAL-WORKER-INPUTS.json", inputs_raw)
        R["producer_source"] = ref(Path(__file__).resolve(strict=True))
        R["phase"] = "actual-qualified-native-components"
        m, base, inspector, components, observed = qualified_inputs()
        R["component_qualifications"] = {
            name: {"result": row["result_ref"], "identity": row["marker_ref"],
                   "scope": row["result"].get("scope", row["result"].get("qualification"))}
            for name, row in components.items()}
        R["component_numerical_scope"] = components["numerical"]["result"]["scope"]
        original = json.loads(inputs_raw)
        inputs = {key: original[key] for key in (
            "current_native_inputs", "upstream_inputs", "normalized_historical_commands",
            "expected_worker_needed", "source_commit", "ndk_revision", "baseline_worker")}
        inputs.update(
            schema="hepta.mobi047.cache85-pr122.worker-bundle-inputs.v1",
            original_input_contract_sha256=INPUTS_SHA,
            current_app_version=239, current_source_root=str(CURRENT / "source"),
            current_source_manifest=as_pin(CURRENT_SOURCE_MAP),
            upstream_source_root=str(inspector.UPSTREAM),
            baseline_apk={"path": str(CURRENT / "hepta-local-0.239.0-geniex013-bg-regex-unsigned.apk"),
                          **as_pin(BASELINE_APK)},
            baseline_runtime_manifest=as_pin(BASELINE_MANIFEST),
            dsp_producer_result=components["native"]["result_ref"],
            dsp_raw=components["native"]["result"]["output"],
            expected_private_DSP=as_pin(EXPECTED_PRIVATE),
            expected_runtime_manifest=as_pin(EXPECTED_RUNTIME),
            expected_runtime_header=as_pin(EXPECTED_HEADER),
            output_root=str(root), phone_operations=0)
        json_new(root / "WORKER-INPUTS.json", inputs)
        R["input_manifest"] = ref(root / "WORKER-INPUTS.json")
        R["original_input_contract"] = ref(root / "ORIGINAL-WORKER-INPUTS.json")
        observed.extend((R["input_manifest"], R["original_input_contract"]))
        for name, row in components.items():
            write_new(root / "qualification-inputs" / (name + "-RESULT.json"), row["raw"])
            marker_ref = row["marker_ref"]
            write_new(root / "qualification-inputs" / (name + "-IDENTITY.json"),
                      stable(Path(marker_ref["path"]), marker_ref))
        dsp_receipt_raw = components["native"]["raw"]
        raw_dsp = stable(Path(inputs["dsp_raw"]["path"]), inputs["dsp_raw"])
        raw_surface = inspector.elf32(raw_dsp)
        need(raw_surface["sonames"] == ["libggml-htp-v79.so"]
             and raw_surface["needed"] == ["libc.so", "libgcc.so"] and not raw_surface["search_paths"],
             "Raw DSP dynamic identity differs")
        private = raw_dsp
        replacements = {}
        for old, new in inspector.PREFIXES.items():
            need(len(old) == len(new), "Private namespace must preserve ELF offsets")
            if old in private:
                replacements[old.decode()] = private.count(old)
                private = private.replace(old, new)
        need((len(private), sha(private)) == EXPECTED_PRIVATE
             and not any(key in private for key in inspector.PREFIXES), "Exact new private DSP derivation")
        private_surface = inspector.elf32(private)
        expected_surface = components["inspection"]["result"]["DSP_dynamic_interface"]
        need(private_surface["sonames"] == [DSP]
             and private_surface["needed"] == expected_surface["needed"]
             and private_surface["exports"] == expected_surface["defined_exports"]
             and not private_surface["search_paths"], "Inspected private DSP interface differs")
        need(raw_surface["executable_sections"] == private_surface["executable_sections"]
             and all(raw_dsp[s["offset"]:s["offset"]+s["bytes"]] == private[s["offset"]:s["offset"]+s["bytes"]]
                     for s in raw_surface["executable_sections"]), "Namespace transformation modified executable bytes")
        baseline_path = CURRENT / "source/native/runtime-candidates/mobi047/runtime-dependencies.json"
        baseline_raw = stable(baseline_path, as_pin(BASELINE_MANIFEST))
        baseline = json.loads(baseline_raw)
        need(runtime_outputs(baseline)[0] == baseline_raw, "Canonical actual239 dependency manifest")
        runtime = copy.deepcopy(baseline)
        candidates = [row for row in runtime["libraries"] if row["name"] == DSP]
        need(len(candidates) == 1, "One DSP manifest member required")
        candidates[0].update(bytes=len(private), sha256=sha(private))
        canonical, expected_header = runtime_outputs(runtime)
        need((len(canonical), sha(canonical)) == EXPECTED_RUNTIME
             and (len(expected_header), sha(expected_header)) == EXPECTED_HEADER,
             "Exact independently prepared new runtime manifest/header")
        before = {row["name"]: row for row in baseline["libraries"]}
        after = {row["name"]: row for row in runtime["libraries"]}
        need(len(runtime["libraries"]) == len(before) == 10 and set(after) == set(before)
             and [x["name"] for x in runtime["libraries"]] == sorted(after), "Ten-library runtime closure")
        need(all(after[name] == before[name] for name in before if name != DSP)
             and after[DSP] != before[DSP], "Only the DSP dependency row may change")
        java_path = CURRENT / "source/src/org/trillionnium/hepta/local/Mobi047Pins.java"
        java_raw = stable(java_path, as_pin(JAVA_SOURCE_PIN))
        observed.extend((ref(baseline_path, as_pin(BASELINE_MANIFEST)),
                         ref(java_path, as_pin(JAVA_SOURCE_PIN)),
                         ref(HERE / "WORKER-INPUTS.json", {"bytes": len(inputs_raw), "sha256": INPUTS_SHA})))
        write_new(root / "runtime-dependencies.json", canonical)
        write_new(root / "generated/runtime-pins.h", expected_header)
        write_new(root / "lib" / DSP, private)
        json_new(root / "DSP-DERIVATION.json", {
            "schema": "hepta.pr122.private-DSP-derivation.v1", "raw_DSP": inputs["dsp_raw"],
            "private_DSP": ref(root / "lib" / DSP), "equal_length_replacements": replacements,
            "defined_dynamic_exports": len(private_surface["exports"]),
            "executable_sections_unchanged": True, "actual_input_inspection": components["inspection"]["result_ref"],
            "runtime_manifest": ref(root / "runtime-dependencies.json"),
            "runtime_header": ref(root / "generated/runtime-pins.h"),
            "phone_operations": 0, "runtime_activation_allowed": False})
        R["dsp_build"] = inputs["dsp_producer_result"]
        R["dsp_derivation"] = ref(root / "DSP-DERIVATION.json")
        R["runtime_manifest"] = ref(root / "runtime-dependencies.json")
        observed.extend((R["dsp_derivation"], R["runtime_manifest"]))

        R["phase"] = "current-source-and-fixed-libraries"
        current = Path(inputs["current_source_root"])
        source_map_path = current.parent / "SOURCE-MANIFEST.json"
        current_map_raw = stable(source_map_path, inputs["current_source_manifest"])
        current_map = json.loads(current_map_raw)
        native_rows, upstream_rows = inputs["current_native_inputs"], inputs["upstream_inputs"]
        need(len(native_rows) == 12 and len(upstream_rows) == 42, "complete native/upstream input inventories required")
        need(all(current_map[row["path"]] == row["sha256"] for row in native_rows), "current native hashes differ from actual239")
        upstream = Path(inputs["upstream_source_root"])
        copied, original_inputs = {}, []
        for origin, rows, destination in ((current, native_rows, root / "source/app"),
                                          (upstream, upstream_rows, root / "source/upstream")):
            for row in rows:
                relative = Path(row["path"])
                need(not relative.is_absolute() and ".." not in relative.parts, "relative source path required")
                src, dest = origin / relative, destination / relative
                data = stable(src, row)
                write_new(dest, data)
                copied[dest.resolve()] = {"bytes": len(data), "sha256": sha(data)}
                original_inputs.append((src, {"bytes": len(data), "sha256": sha(data)}))
        copied[(root / "generated/runtime-pins.h").resolve()] = {
            "bytes": len(expected_header), "sha256": sha(expected_header)}
        R["source_mapping"] = [{"original": str(src), **row} for src, row in original_inputs]
        R["current_source_manifest"] = ref(source_map_path)
        apk = Path(inputs["baseline_apk"]["path"])
        baseline_apk_before = ref(apk, inputs["baseline_apk"])
        reused = []
        with zipfile.ZipFile(apk) as z:
            for name in sorted(before):
                if name == DSP:
                    continue
                member = "lib/arm64-v8a/" + name
                matches = [entry for entry in z.infolist() if entry.filename == member]
                need(len(matches) == 1 and matches[0].file_size == before[name]["bytes"], "exact baseline native member required")
                data = z.read(matches[0])
                need(sha(data) == before[name]["sha256"], "baseline dependency SHA differs: " + name)
                write_new(root / "lib" / name, data)
                reused.append(ref(root / "lib" / name))
        host_backend = stable(root / "lib/libm047-hexagon.so", before["libm047-hexagon.so"])
        need(b"libm047-htp-v" in host_backend and b"libggml" not in host_backend, "host skel lookup namespace differs")
        R["reused_nine_libraries"] = reused
        R["baseline_apk"] = baseline_apk_before

        R["phase"] = "linux-r28c-toolchain"
        need(a.ndk_root.is_absolute(), "explicit absolute actual NDK root required")
        ndk = a.ndk_root.resolve(strict=True)
        need(ndk == inspector.NDK, "Exact inspected r28c root required")
        bin_dir = ndk / "toolchains/llvm/prebuilt/linux-x86_64/bin"
        props = stable(ndk / "source.properties", as_pin(NDK_PROPERTIES)).decode()
        need(re.search(r"(?m)^Pkg\.Revision\s*=\s*" + re.escape(inputs["ndk_revision"]) + r"\s*$", props), "actual Linux r28c NDK required")
        tool_paths = [bin_dir / name for name in ("aarch64-linux-android30-clang++", "aarch64-linux-android30-clang",
                      "clang", "clang++", "ld.lld", "llvm-strip", "llvm-readelf")]
        tools_before = [ref(path, links=True) for path in tool_paths]
        for path, row in zip(tool_paths, tools_before):
            need((row["bytes"], row["sha256"]) == inspector.NDK_TOOLS[path.name], "Exact inspected NDK tool differs")
        R["toolchain"] = tools_before
        R["ndk_source_properties"] = ref(ndk / "source.properties")
        env = {"PATH": str(bin_dir) + ":/usr/bin:/bin", "LANG": "C.UTF-8", "LC_ALL": "C.UTF-8",
               "TMPDIR": str(root / "tmp"), "PYTHONDONTWRITEBYTECODE": "1"}
        run(root, "compiler-version", [bin_dir / "aarch64-linux-android30-clang++", "--version"], env, 30)
        substitutions = {"${CURRENT_APP_INPUT}": str(root / "source/app"), "${UPSTREAM_INPUT}": str(root / "source/upstream"),
                         "${OUTPUT}": str(root), "${NDK_BIN}": str(bin_dir)}
        commands = []
        for template in inputs["normalized_historical_commands"]:
            argv = []
            for arg in template["argv"]:
                for old, new in substitutions.items():
                    arg = arg.replace(old, new)
                need("${" not in arg and "/Users/" not in arg, "unresolved historical command path")
                argv.append(arg)
            commands.append({"name": template["name"], "argv": argv})
        need(len(commands) == 10 and all("-c" in item["argv"] for item in commands[:8])
             and commands[8]["name"] == "link-app-uid-worker" and commands[9]["name"] == "strip-app-uid-worker",
             "exact eight compiles, one link, one strip required")
        json_new(root / "COMMANDS.json", commands)
        R["phase"] = "compile-current-eight-tu"
        with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
            list(pool.map(lambda item: run(root, item["name"], item["argv"], env), commands[:8]))
        compiled_objects = [Path(item["argv"][item["argv"].index("-o") + 1]) for item in commands[:8]]
        R["actual_objects"] = [ref(path) for path in compiled_objects]
        R["phase"] = "link-current-worker"
        for item in commands[8:]:
            run(root, item["name"], item["argv"], env)

        R["phase"] = "actual-compiler-inputs-and-output"
        dependencies = set()
        for item in commands[:8]:
            argv = item["argv"]
            depfile = Path(argv[argv.index("-MF") + 1])
            found = dependency_paths(depfile)
            need(Path(argv[argv.index("-c") + 1]).resolve() in found, "actual TU omitted from compiler dependency file")
            if item["name"] == "hepta-mobi-worker":
                need((root / "generated/runtime-pins.h").resolve() in found, "new runtime header absent from actual worker compilation")
            dependencies.update(found)
        need(dependencies <= set(copied), "compiler consumed an unpinned non-system source/header")
        R["actual_compiler_inputs"] = [ref(path, copied[path]) for path in sorted(dependencies)]
        worker = root / "lib" / WORKER
        raw = stable(worker)
        need(len(raw) >= 64 and raw[:7] == b"\x7fELF\x02\x01\x01" and struct.unpack_from("<H", raw, 16)[0] == 3
             and struct.unpack_from("<H", raw, 18)[0] == 183, "actual AArch64 ELF64 PIE worker required")
        elf_path = run(root, "elf-current-worker", [bin_dir / "llvm-readelf", "-h", "-l", "-d", worker], env, 30)
        elf = stable(elf_path).decode()
        needed = re.findall(r"\(NEEDED\).*?\[([^]]+)\]", elf)
        need(needed == inputs["expected_worker_needed"] and
             re.findall(r"\((RUNPATH|RPATH)\).*?\[([^]]*)\]", elf) == [("RUNPATH", "$ORIGIN")]
             and not re.search(r"\(SONAME\)", elf), "worker dependency/private search closure differs")
        need(sha(raw) not in FORBIDDEN_OLD_WORKERS, "Historical239/cache85 worker cannot be used as new output")
        for name, row in after.items():
            ref(root / "lib" / name, row)
        need({x.name for x in (root / "lib").iterdir()} == set(after) | {WORKER}, "exact eleven native outputs required")
        for src, row in original_inputs:
            ref(src, row)
        for path, row in copied.items():
            ref(path, row)
        need(stable(source_map_path, inputs["current_source_manifest"]) == current_map_raw, "actual239 source map changed")
        need(ref(apk, inputs["baseline_apk"]) == baseline_apk_before and
             [ref(path, links=True) for path in tool_paths] == tools_before, "baseline APK or NDK tools changed")
        for row in observed:
            need(ref(Path(row["path"]), row) == row, "Component/input identity changed during worker build")
        need(stable(Path(inputs["dsp_raw"]["path"]), inputs["dsp_raw"]) == raw_dsp,
             "Qualified raw DSP changed during worker build")
        need([ref(path) for path in compiled_objects] == R["actual_objects"], "Actual linked objects changed")
        need(ref(Path(__file__).resolve(strict=True)) == R["producer_source"], "Worker producer source changed")
        need(ref(ndk / "source.properties", as_pin(NDK_PROPERTIES)) == R["ndk_source_properties"],
             "Actual NDK properties changed")
        R.update(passed=False, phase="bind-runtime-and-java-candidate", compiled_translation_units=8,
                 reused_runtime_dependency_count=9, runtime_dependency_count=10,
                 current_controller_sha256=current_map["native/runtime-candidates/mobi047/controller-runtime.cpp"],
                 current_worker_source_sha256=current_map["native/runtime-candidates/mobi047/mobi-worker.cpp"],
                 current_protocol_sha256=current_map["native/runtime-candidates/mobi047/worker-protocol.h"],
                 source_inputs_unchanged=True, original_apk_unchanged=True,
                 current_worker_recompiled=True, historical_worker_used_as_new=False,
                 worker=ref(worker), runtime_header=ref(root / "generated/runtime-pins.h"),
                 runtime_manifest_sha256=sha(canonical), members=[ref(x) for x in sorted((root / "lib").iterdir())],
                 worker_needed=needed, java_pins_modified=False, phone_execution_qualified=False)
        candidate_java = propose_java(java_raw, inputs["baseline_worker"], R["worker"], baseline, runtime)
        write_new(root / "proposed-java/Mobi047Pins.java", candidate_java)
        R["proposed_java_source"] = ref(root / "proposed-java/Mobi047Pins.java")
        json_new(root / "PROPOSED-JAVA-PINS.json", {
            "applied": False, "source": "src/org/trillionnium/hepta/local/Mobi047Pins.java",
            "baseline_source": as_pin(JAVA_SOURCE_PIN), "candidate_source": R["proposed_java_source"],
            "WORKER_BYTES": len(raw), "WORKER_SHA256": sha(raw), "RUNTIME_MANIFEST_SHA256": sha(canonical),
            "dsp_runtime_row": after[DSP], "other_nine_runtime_rows_unchanged": True,
            "model_rows_changed": False, "exact_reverse_to_baseline_source": True,
            "full_current_app_recompile_still_required": True})
        R["proposed_java_pins"] = ref(root / "PROPOSED-JAVA-PINS.json")
        for path in [*compiled_objects, worker,
                     *[Path(record[key]["path"]) for record in R["records"] for key in ("stdout", "stderr")]]:
            fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW)
            try:
                os.fsync(fd)
            finally:
                os.close(fd)
        for directory, _, _ in os.walk(root):
            fd = os.open(directory, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
            try:
                os.fsync(fd)
            finally:
                os.close(fd)
        R.update(passed=True, phase="worker-bundle-built-phone-qualification-pending",
                 runtime_bundle_materialized=True, proposed_java_source_written=True,
                 source_snapshot_postguard_passed=True, actual_objects_postguard_passed=True,
                 component_inputs_postguard_passed=True, runtime_activation_allowed=False,
                 default_provider_changed=False, physical_DSP_qualified=False, full_model_qualified=False)
        success_marker = {
            "schema": "hepta.mobi047.cache85-pr122.worker-bundle-identity.v1",
            "worker": R["worker"], "runtime_manifest": R["runtime_manifest"],
            "runtime_header": R["runtime_header"], "native_members": R["members"],
            "proposed_java_source": R["proposed_java_source"], "input_manifest": R["input_manifest"],
            "runtime_activation_allowed": False, "physical_DSP_qualified": False, "full_model_qualified": False,
            "phone_operations": 0}
    except BaseException as error:
        success_marker = None
        R["passed"] = False
        R["error"] = {"type": type(error).__name__, "message": str(error)[:2000]}
    finally:
        R["elapsed_seconds"] = round(time.monotonic() - START, 6)
        if m is not None and base is not None:
            result_ref = m.persist_result_and_marker(root / "RESULT.json", R, root / "WORKER-BUNDLE-IDENTITY.json", success_marker, base)
        else:
            json_new(root / "RESULT.json", R)
            result_ref = ref(root / "RESULT.json")
        print(json.dumps({"passed": R["passed"], "phase": R["phase"], "result": result_ref,
                          "worker": R.get("worker"), "phone_operations": 0}, sort_keys=True))
    return 0 if R["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
