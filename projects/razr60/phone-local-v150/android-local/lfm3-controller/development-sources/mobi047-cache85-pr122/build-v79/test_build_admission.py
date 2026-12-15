#!/usr/bin/env python3
"""Offline input/command admission tests, not a native build or simulator run."""
import argparse
import copy
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import subprocess
import sys
import tarfile

sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--retained-inputs", type=Path, required=True)
    p.add_argument("--pr122-directory", type=Path, required=True)
    p.add_argument("--pr122-baseline-directory", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    args = p.parse_args()
    out = args.output.resolve()
    out.mkdir(mode=0o700)
    inputs = args.retained_inputs.resolve()
    spec = importlib.util.spec_from_file_location("native_candidate", HERE / "build_cache85_pr122_v79.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    c = module.load_contract()
    result = {"schema": "hepta.mobi047.cache85-pr122.v79.offline-admission-tests.v1",
              "scope": "Real pinned input bytes plus synthetic compiler-command metadata; no compiler stand-in",
              "passed": False, "cases": [], "native_builds": 0, "DSP_execution": 0,
              "phone_operations": 0, "toolchain_executed": False, "network_requests": 0,
              "contract_sha256": module.CONTRACT_SHA256,
              "producer_source": module.identity((HERE / "build_cache85_pr122_v79.py").read_bytes())}

    def case(name, fn):
        try:
            detail = fn()
            row = {"name": name, "passed": True, "detail": detail}
        except Exception as error:
            row = {"name": name, "passed": False, "error": type(error).__name__ + ": " + str(error)}
        result["cases"].append(row)
        print(json.dumps(row), flush=True)

    def reject(fn, fragment):
        try:
            fn()
        except (RuntimeError, FileNotFoundError, OSError) as error:
            assert fragment in str(error), (fragment, str(error))
            return {"rejected": True, "reason": str(error)}
        raise AssertionError("Invalid subject was accepted")

    capsule = inputs / "Hepta_Mobi047_Cache85_Source_Backport_r1.tar.xz"
    original_builder = inputs / "build_v79.py"
    base = module.load_base_builder(original_builder, c)
    old, cache = module.load_cache85_capsule(capsule, c)
    patch = module.load_pr122_patch(args.pr122_directory, c)
    pre = {row["path"]: (args.pr122_baseline_directory / row["path"]).read_bytes()
           for row in c["pr122_sources"]}
    post = module.apply_pr122(pre, patch, c)
    before_bytes, after_bytes = {**old, **pre}, {**cache, **post}
    before = {n: {"kind": "file", **module.identity(b)} for n, b in before_bytes.items()}
    after = {n: {"kind": "file", **module.identity(b)} for n, b in after_bytes.items()}
    with tarfile.open(capsule, "r:xz") as archive:
        cmake = archive.extractfile("unchanged/ggml/src/ggml-hexagon/htp/CMakeLists.txt").read()
    units = module.expected_translation_units(cmake, c)
    inventory = module.load_sdk_inventory(inputs / "r4/sdk-cleanup/SDK-MANIFEST.original.json.gz", c)

    def real_nine():
        changed = module.validate_nine_file_delta(before, after, c)
        assert all(after_bytes[n] == cache[n] for n in cache)
        assert all(module.identity(post[r["path"]]) == r["after"] for r in c["pr122_sources"])
        return {"changed": changed, "cache85_bytes_unchanged_from_capsule": True,
                "pr122_exact_postimages": True}
    case("real-nine-production-file-union", real_nine)
    def pinned_helper_import():
        assert base.R["phase"] == "entry" and base.R["commands"] == [] and base.R["downloads"] == []
        return {"sha256": module.identity(original_builder.read_bytes())["sha256"],
                "original_phase": base.R["phase"], "original_commands": 0, "original_downloads": 0}
    case("original-builder-loaded-only-as-pinned-helpers", pinned_helper_import)
    case("real-complete-sdk-inventory-admitted", lambda: {
        "members": len(inventory["rows"]), "regular_bytes": inventory["regular_bytes"],
        "SDK_files_accessed_or_executed": 0})
    case("frozen-cmake-real-translation-unit-list", lambda: {"count": len(units), "names": units})
    for row in c["cache85_sources"]:
        name = row["path"]
        def dropped(name=name):
            changed = copy.deepcopy(after)
            changed[name] = before[name]
            return reject(lambda: module.validate_nine_file_delta(before, changed, c), "exact nine-file")
        case("reject-lost-cache85-" + Path(name).name, dropped)
    for row in c["pr122_sources"]:
        name = row["path"]
        def dropped(name=name):
            changed = copy.deepcopy(after)
            changed[name] = before[name]
            return reject(lambda: module.validate_nine_file_delta(before, changed, c), "exact nine-file")
        case("reject-lost-pr122-" + Path(name).name, dropped)
    def foreign_delta():
        a, b = copy.deepcopy(before), copy.deepcopy(after)
        a["ggml/src/ggml-hexagon/htp/CMakeLists.txt"] = {"kind": "file", **module.identity(cmake)}
        b["ggml/src/ggml-hexagon/htp/CMakeLists.txt"] = {"kind": "file", **module.identity(cmake + b"\n")}
        return reject(lambda: module.validate_nine_file_delta(a, b, c), "exact nine-file")
    case("reject-unexpected-tenth-production-delta", foreign_delta)
    bad_pre = dict(pre)
    first = c["pr122_sources"][0]["path"]
    bad_pre[first] += b"\n"
    case("reject-pr122-baseline-drift", lambda: reject(lambda: module.apply_pr122(bad_pre, patch, c), "Pinned input differs"))
    case("reject-pr122-patch-drift", lambda: reject(lambda: module.apply_pr122(pre, patch + b"\n", c), "Pinned input differs"))
    for name, pin in c["forbidden_reused_artifacts"].items():
        case("reject-original-" + name, lambda pin=pin: reject(lambda: module.require_fresh_artifact(pin, c), "cannot be the new candidate"))
    original_result = json.loads((inputs / "actual-build/BUILD-RESULT.original.json").read_text())
    case("reject-real-original-successful-build-result", lambda: reject(lambda: module.require_successor_result(original_result, c), "Original/other build result"))
    def frozen_object_names():
        command = next(r for r in original_result["commands"] if r["label"] == "compile-v79")
        raw = (inputs / "actual-build/compile-v79.stdout.original").read_bytes()
        module.require_bytes(raw, command["stdout"], "original actual compile output")
        actual = re.findall(r"Building C object CMakeFiles/ggml-htp-v79.dir/([a-z0-9_-]+\.c\.obj)$",
                            raw.decode(), re.MULTILINE)
        assert len(actual) == 37 and set(actual) == {n + ".obj" for n in units}
        return {"actual_original_build_log": module.identity(raw), "object_count": len(actual),
                "QURT_object_suffix": ".c.obj", "new_build_executed": False}
    case("real-old-compile-log-binds-qurt-object-layout", frozen_object_names)

    # These are deliberately synthetic data records. No executable is created,
    # invoked, or substituted for the missing actual Hexagon compiler.
    source, build, sdk = Path("/synthetic/native-source"), Path("/synthetic/build-v79"), Path("/synthetic/sdk")
    compiler = sdk / c["sdk"]["compiler_relative"]
    xqf = ["-mllvm", "-enable-xqf-gen=true"]
    flags = c["architecture_flags"] + ["-flto"] + xqf
    records = []
    for name in units:
        path = (build if name == "htp_iface_skel.c" else source / module.HTP) / name
        records.append({"directory": str(build), "file": str(path),
                        "arguments": [str(compiler)] + flags +
                        ["-c", str(path), "-o", "CMakeFiles/ggml-htp-v79.dir/" + name + ".obj"]})
    def review(records=records, xqf=xqf):
        return module.verify_compile_commands(records, source, build, compiler, units, c, xqf)
    case("synthetic-command-metadata-37-complete-units", lambda: {"metadata_only": True, **review()})
    case("reject-missing-translation-unit", lambda: reject(lambda: review(records[:-1]), "command count"))
    duplicate = copy.deepcopy(records)
    duplicate[-1] = duplicate[0]
    case("reject-duplicate-translation-unit", lambda: reject(lambda: review(duplicate), "duplicate translation unit"))
    def command_mutation(name, mutate, reason):
        data = copy.deepcopy(records)
        mutate(data[0]["arguments"])
        case(name, lambda: reject(lambda: review(data), reason))
    command_mutation("reject-wrong-compiler-driver", lambda a: a.__setitem__(0, "/synthetic/unapproved-clang"), "another driver")
    command_mutation("reject-compile-lto-omission", lambda a: a.remove("-flto"), "exact compiler flag")
    command_mutation("reject-competing-architecture", lambda a: a.append("-mcpu=v85"), "architecture/LTO override")
    command_mutation("reject-thin-lto-substitution", lambda a: a.append("-flto=thin"), "architecture/LTO override")
    command_mutation("reject-explicit-no-lto", lambda a: a.append("-fno-lto"), "contradictory compiler")
    command_mutation("reject-opaque-response-file", lambda a: a.append("@unread.rsp"), "contradictory compiler")
    command_mutation("reject-compile-xqf-omission", lambda a: a.remove(xqf[0]), "XQF flags missing")
    command_mutation("reject-compile-argv-source-mismatch", lambda a: a.__setitem__(a.index("-c") + 1, "/other/main.c"), "input differs")
    command_mutation("reject-compile-object-elsewhere", lambda a: a.__setitem__(a.index("-o") + 1, "/other/main.c.obj"), "frozen QURT")
    command_mutation("reject-assumed-posix-object-extension", lambda a: a.__setitem__(a.index("-o") + 1, "CMakeFiles/ggml-htp-v79.dir/main.c.o"), "frozen QURT")
    command_mutation("reject-compile-missing-explicit-source", lambda a: a.remove("-c"), "one explicit source")
    link = [str(compiler)] + flags + ["-shared", "-o", "libggml-htp-v79.so", "main.c.o", "-lc"]
    import shlex
    line = "cd " + str(build) + " && " + shlex.join(link) + " && /usr/bin/cmake -E true"
    case("synthetic-link-metadata-exact-driver-flags-output", lambda: {
        "metadata_only": True, "argv": module.shared_link_signature(line, compiler, build, c, xqf)})
    missing_lto = line.replace(" -flto ", " ")
    case("reject-old-shared-link-without-lto", lambda: reject(lambda: module.shared_link_signature(missing_lto, compiler, build, c, xqf), "exact compiler flag"))
    missing_xqf = line.replace(" " + xqf[0] + " ", " ")
    case("reject-shared-link-xqf-omission", lambda: reject(lambda: module.shared_link_signature(missing_xqf, compiler, build, c, xqf), "XQF flags missing"))
    case("reject-ambiguous-double-link", lambda: reject(lambda: module.shared_link_signature(line + "\n" + line, compiler, build, c, xqf), "Exactly one"))
    case("reject-link-output-redirection", lambda: reject(lambda: module.shared_link_signature(line.replace("-o libggml-htp-v79.so", "-o /other/libggml-htp-v79.so"), compiler, build, c, xqf), "another artifact"))
    sdk_arch_file = sdk / c["sdk"]["root_relative"] / "build/cmake/hexagon_arch.cmake"
    toolchain_file = source / module.HTP / "cmake-toolchain.cmake"
    trace = "\n".join([
        json.dumps({"cmd": "set", "args": ["XQF_ARGS", ""], "file": str(sdk_arch_file), "frame": 4, "global_frame": 4}),
        json.dumps({"cmd": "set", "args": ["XQF_ARGS", " ".join(xqf)], "file": str(sdk_arch_file), "frame": 4, "global_frame": 4}),
        json.dumps({"cmd": "set", "args": ["PIC_SHARED_LD_FLAGS", " ".join(c["architecture_flags"]), "-flto", " ".join(xqf), "-shared"],
                    "file": str(toolchain_file), "frame": 3, "global_frame": 3})])
    def parse_trace(text):
        return module.parse_xqf_trace(text, sdk_arch_file, toolchain_file, c)
    case("synthetic-cmake-trace-records-xqf", lambda: {"metadata_only": True, **parse_trace(trace)})
    case("reject-old-cmake-shared-link-trace", lambda: reject(lambda: parse_trace(trace.replace(', "-flto"', '')), "shared-link LTO"))
    case("reject-missing-cmake-shared-link-trace", lambda: reject(lambda: parse_trace("{}\n"), "Exactly one main v79"))
    case("reject-inconsistent-cmake-xqf-trace", lambda: reject(lambda: parse_trace(trace + "\n" + json.dumps({
        "cmd": "set", "args": ["XQF_ARGS", "different"], "file": str(sdk_arch_file), "frame": 4, "global_frame": 4})), "Main XQF value changed"))
    empty_sdk = out / "empty-sdk"
    empty_sdk.mkdir()
    case("reject-real-missing-sdk-tree-without-executing-tools", lambda: reject(lambda: module.verify_sdk(empty_sdk, inventory, base), "SDK tree member set differs"))
    altered_builder = out / "altered-original-builder.py"
    altered_builder.write_bytes(original_builder.read_bytes() + b"\n")
    case("reject-altered-original-builder-before-import", lambda: reject(lambda: module.load_base_builder(altered_builder, c), "Bounded single-link"))
    altered_sdk = out / "altered-sdk-manifest.gz"
    altered_sdk.write_bytes((inputs / "r4/sdk-cleanup/SDK-MANIFEST.original.json.gz").read_bytes()[:-1] + b"x")
    case("reject-altered-sdk-inventory", lambda: reject(lambda: module.load_sdk_inventory(altered_sdk, c), "Pinned input differs"))
    existing = out / "existing-build-root"
    existing.mkdir()
    sentinel = existing / "keep"
    sentinel.write_bytes(b"original root is retained\n")
    def existing_root():
        argv = [sys.executable, "-I", "-B", str(HERE / "build_cache85_pr122_v79.py"),
                "--base-builder", str(original_builder), "--cache85-capsule", str(capsule),
                "--pr122-directory", str(args.pr122_directory.resolve()),
                "--cache85-source", str(out / "not-read-source"), "--source-map", str(out / "not-read-map"),
                "--prepare-only", "--output", str(existing)]
        completed = subprocess.run(argv, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=10)
        (out / "existing-root.stdout").write_bytes(completed.stdout)
        (out / "existing-root.stderr").write_bytes(completed.stderr)
        assert completed.returncode == 2 and b"Fresh absolute build output" in completed.stderr
        assert sentinel.read_bytes() == b"original root is retained\n" and list(existing.iterdir()) == [sentinel]
        return {"exit_code": completed.returncode, "original_root_unchanged": True, "Python_only": True}
    case("real-cli-rejects-existing-output-before-source-or-sdk", existing_root)

    result["case_count"] = len(result["cases"])
    result["failed"] = sum(not r["passed"] for r in result["cases"])
    result["passed"] = result["failed"] == 0
    result["inputs"] = {
        "cache85_capsule": module.identity(capsule.read_bytes()),
        "original_builder": module.identity(original_builder.read_bytes()),
        "pr122_patch": module.identity(patch),
        "original_successful_build_result": module.identity((inputs / "actual-build/BUILD-RESULT.original.json").read_bytes()),
        "sdk_manifest_gzip": module.identity((inputs / "r4/sdk-cleanup/SDK-MANIFEST.original.json.gz").read_bytes())}
    path = out / "RESULT.json"
    path.write_text(json.dumps(result, sort_keys=True, indent=2) + "\n")
    print(json.dumps({"passed": result["passed"], "cases": result["case_count"], "failed": result["failed"],
                      "result": str(path), "result_identity": module.identity(path.read_bytes()),
                      "native_builds": 0, "DSP_execution": 0, "phone_operations": 0}), flush=True)
    return 0 if result["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
