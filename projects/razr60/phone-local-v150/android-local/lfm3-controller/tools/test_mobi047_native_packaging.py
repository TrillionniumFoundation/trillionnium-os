#!/usr/bin/env python3
"""Host-only Mobi047 IPC, real TLS ownership and independent packaging checks."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import time

from verify_mobi047_prefill512_runtime import (DSP, SOURCE, WORKER, java_file_rows,
                                   payload, read_regular, strict_json, verify_mobi047_dynamic)

from verify_mobi047_checkpoint0_runtime import qualify_component, ORIGIN

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", required=True, type=Path)
    args = parser.parse_args()
    out = args.out.resolve(); out.mkdir(parents=True, exist_ok=False)
    cxx = shutil.which("c++") or shutil.which("clang++")
    if cxx is None:
        raise RuntimeError("Existing host C++17 compiler required; no installation attempted")
    candidate = ROOT / SOURCE
    report = {"schema": "hepta.mobi047.native-host.v1", "all_pass": False,
              "phone_operations": 0, "model_inference_performed": False,
              "android_execution_qualified": False, "started_unix": time.time(),
              "commands": [], "cases": []}
    tracked = [ROOT / "native/local-mobi047-runtime-pins.json",
               ROOT / "src/org/trillionnium/hepta/local/Mobi047Pins.java",
               ROOT / "native/owned-generation.inc", Path(__file__),
               ROOT / "tools/verify_mobi047_runtime.py", ROOT / "tools/verify_mobi047_prefill512_runtime.py",
               ROOT / "tools/mobi047_prefill512_source.py", ROOT / "native/local-mobi047-prefill512-runtime-pins.json",
               ROOT / "src/org/trillionnium/hepta/local/Mobi047Contract.java",
               ROOT / "tools/mobi047_checkpoint0_source.py",ROOT / "tools/mobi047_checkpoint0_source.json",
               ROOT / "tools/verify_mobi047_checkpoint0_runtime.py"]
    tracked += [p for p in candidate.rglob("*") if p.is_file()
                and "__pycache__" not in p.parts and p.suffix != ".pyc"]
    def identity():
        return [{"path": str(p.relative_to(ROOT)), "bytes": p.stat().st_size,
                 "sha256": hashlib.sha256(p.read_bytes()).hexdigest()} for p in sorted(set(tracked))]
    before = identity()
    def passed(name): report["cases"].append({"name": name, "passed": True})
    def reject(name, function):
        try: function()
        except (RuntimeError, ValueError, OSError): passed(name); return
        raise AssertionError("must reject: " + name)
    def run(name, argv):
        result = subprocess.run(list(map(str, argv)), capture_output=True, timeout=180)
        row = {"name": name, "argv": list(map(str, argv)), "returncode": result.returncode}
        for stream, raw in (("stdout", result.stdout), ("stderr", result.stderr)):
            path = out / (name + "." + stream); path.write_bytes(raw)
            row[stream] = {"path": str(path), "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}
        report["commands"].append(row)
        if result.returncode: raise RuntimeError(name + ": " + result.stderr.decode(errors="replace")[-3000:])
        return result.stdout.decode()
    try:
        component = qualify_component(ROOT, ORIGIN / "runtime-r1")
        build_ref = component["historical_component_proof"]["original_native_build"]
        compiler = strict_json(payload(Path(build_ref["path"]), build_ref))
        component_path = out / "CHECKPOINT0-COMPONENT.json"
        component_path.write_text(json.dumps(component,indent=2,default=str)+"\n")
        component_bytes = component_path.read_bytes()
        report["checkpoint0_component"] = {"path":str(component_path),"bytes":len(component_bytes),
            "sha256":hashlib.sha256(component_bytes).hexdigest()}
        passed("real_source_java_model_runtime_and_compiler_pins")
        vendor = strict_json(read_regular(candidate / "HOST-VENDOR.json", 65536))
        for row in vendor["files"]: payload(candidate / row["path"], row)
        patched = strict_json(read_regular(candidate / "pins.json", 65536))["patched_sources"]
        for row in patched[1:]: payload(candidate / "tests/tls" / Path(row["path"]).name, row)
        passed("host_headers_and_tls_test_are_exact_patched_upstream_bytes")
        run("compile-protocol", [cxx, "-std=c++17", "-O2", "-Wall", "-Wextra", "-Werror",
            "-I", candidate, "-I", candidate / "vendor", candidate / "test-worker-protocol.cpp", "-o", out / "protocol"])
        protocol = run("execute-protocol", [out / "protocol"])
        if not protocol.startswith("PASS 62 strict private IPC cases;"): raise AssertionError("IPC case set differs")
        passed("62_real_protocol_cases_including_replay_owner_display_and_cancel")
        run("compile-controller", [cxx, "-std=c++17", "-O2", "-Wall", "-Wextra", "-Werror",
            "-I", candidate, candidate / "test-controller-contract.cpp", "-o", out / "controller"])
        if not run("execute-controller", [out / "controller"]).startswith("PASS controller gate:"):
            raise AssertionError("controller gate did not execute")
        passed("real_controller_full_5000_token_budget_and_terminal_refusal")
        run("compile-tls", [cxx, "-std=c++17", "-O2", "-Wall", "-Wextra", "-Werror", "-pthread",
            "-I", candidate / "tests/tls", candidate / "tests/tls/test-moe-aligned-buffer.cpp",
            "-Wl,--wrap=posix_memalign", "-Wl,--wrap=free", "-o", out / "tls"])
        if "allocations=272 frees=272 live=0; 136 thread exits" not in run("execute-tls", [out / "tls"]):
            raise AssertionError("actual TLS allocation lifecycle did not pass")
        passed("actual_tls_272_allocations_272_frees_reuse_growth_failure_overflow")
        for row in compiler["members"]:
            name = row["name"]
            text = "\n".join("(NEEDED) Shared library: [" + n + "]" for n in row["needed"])
            if name in {WORKER, "libm047a.so"}: text += "\n(RUNPATH) Library runpath: [$ORIGIN]"
            if name != WORKER: text += "\n(SONAME) Library soname: [" + name + "]"
            verify_mobi047_dynamic(name, text, row); passed("private_dynamic_contract_" + name)
            reject("foreign_abi_dependency_" + name,
                   lambda name=name, text=text, row=row: verify_mobi047_dynamic(name, text + "\n(NEEDED) Shared library: [libggml.so]", row))
            reject("external_search_path_" + name,
                   lambda name=name, text=text, row=row: verify_mobi047_dynamic(name, text + "\n(RPATH) Library rpath: [/data/local/tmp]", row))
        reject("duplicate_json_members", lambda: strict_json(b'{"task":1,"task":2}'))
        reject("nonfinite_json", lambda: strict_json(b'{"task":NaN}'))
        fixture = out / "pinned-file"; fixture.write_bytes(b"fixed-source")
        pin = {"bytes": fixture.stat().st_size, "sha256": hashlib.sha256(fixture.read_bytes()).hexdigest()}
        payload(fixture, pin); passed("actual_pinned_file")
        alias = out / "alias"; alias.symlink_to(fixture)
        reject("symlink_payload", lambda: payload(alias, pin))
        hard = out / "hard-link"; os.link(fixture, hard)
        reject("hardlinked_payload", lambda: payload(fixture, pin)); hard.unlink()
        fixture.write_bytes(b"wrong-source")
        reject("changed_payload", lambda: payload(fixture, pin))
        fixture.write_bytes(b"fixed-source-extra")
        reject("oversized_payload", lambda: payload(fixture, pin))
        java = (ROOT / "src/org/trillionnium/hepta/local/Mobi047Pins.java").read_text()
        body = java.split("public static FilePin[] runtimeFiles()", 1)[1].split("};}", 1)[0]
        first = body[body.index("new FilePin("):].split("\n", 1)[0]
        duplicate = java.replace("public static FilePin[] runtimeFiles(){return new FilePin[]{",
                                 "public static FilePin[] runtimeFiles(){return new FilePin[]{" + first)
        reject("duplicate_java_runtime_member", lambda: java_file_rows(duplicate, "runtimeFiles"))
        after = identity()
        if after != before: raise AssertionError("production source changed during host verification")
        report.update({"all_pass": True, "sources_unchanged": True, "source_inputs": before,
                       "compiler_receipt_sha256": build_ref["sha256"],
                       "runtime_members": len(compiler["members"]), "protocol_cases": 62,
                       "tls_allocations": 272, "tls_frees": 272, "tls_thread_exits": 136})
    except Exception as error:
        report["error"] = type(error).__name__ + ": " + str(error)
    report["ended_unix"] = time.time(); report["case_count"] = len(report["cases"])
    (out / "RESULT.json").write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps({k: v for k, v in report.items() if k not in {"source_inputs", "commands", "cases"}}, indent=2))
    return 0 if report["all_pass"] else 1


if __name__ == "__main__": raise SystemExit(main())
