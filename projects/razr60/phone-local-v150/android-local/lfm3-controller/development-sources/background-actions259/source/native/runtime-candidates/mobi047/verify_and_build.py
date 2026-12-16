#!/usr/bin/env python3
"""Apply the exact downstream RAII patch and compile candidate host components.

No phone, model download, model execution, Android deployment or upstream push.
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import time

HERE = Path(__file__).resolve().parent


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--mobi-source", type=Path, required=True)
    p.add_argument("--out", type=Path, required=True)
    p.add_argument("--apply-raii", action="store_true", help="apply only after exact upstream HEAD and git-apply checks")
    a = p.parse_args()
    source = a.mobi_source.resolve()
    out = a.out.resolve()
    pins = json.loads((HERE / "pins.json").read_text())
    head = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=source, text=True).strip()
    if head != pins["upstream_commit"]: raise RuntimeError("MobiInfer source is not the fixed v0.4.7 commit")
    patch = HERE / "patches/0001-own-thread-local-aligned-scratch.patch"
    if digest(patch) != pins["patch_sha256"]: raise RuntimeError("RAII patch changed")
    def patched():
        return all((source / x["path"]).is_file() and digest(source / x["path"]) == x["sha256"] for x in pins["patched_sources"])
    if not patched():
        if not a.apply_raii: raise RuntimeError("fixed scratch patch is absent; pass --apply-raii to apply it in this isolated checkout")
        subprocess.run(["git", "apply", "--check", str(patch)], cwd=source, check=True)
        subprocess.run(["git", "apply", str(patch)], cwd=source, check=True)
    if not patched(): raise RuntimeError("patched production source identity mismatch")
    out.mkdir(parents=True, exist_ok=False)
    records = []
    def run(name, command, timeout=180):
        started = time.monotonic()
        result = subprocess.run(list(map(str, command)), cwd=source, text=True, capture_output=True, timeout=timeout)
        (out / (name + ".stdout.log")).write_text(result.stdout)
        (out / (name + ".stderr.log")).write_text(result.stderr)
        record = {"name": name, "command": list(map(str, command)), "returncode": result.returncode,
                  "elapsed_seconds": time.monotonic() - started, "stdout": result.stdout, "stderr": result.stderr}
        records.append(record)
        if result.returncode: raise RuntimeError(name + " failed; " + result.stderr)
    run("raii-build", ["g++", "-std=c++11", "-O1", "-g", "-Wall", "-Wextra", "-Werror", "-pthread", "-Isrc",
        "tests/test-moe-aligned-buffer.cpp", "-Wl,--wrap=posix_memalign", "-Wl,--wrap=free", "-o", out / "raii-test"])
    run("raii-test", [out / "raii-test"])
    run("patched-production-syntax", ["g++", "-std=c++17", "-fsyntax-only", "-Isrc", "-Iinclude", "-Iggml/include", "-Icommon", "src/llama-moe-slot.cpp"])
    # Upstream header-only Jinja has unused static helpers. -isystem suppresses
    # those inherited warnings while keeping -Werror for this candidate's code.
    includes = ["include", "common", "ggml/include", "tools/server", "tools/mtmd", "tools/omni", "tools/omni/voxcpm2", "vendor"]
    command = ["g++", "-std=c++17", "-O1", "-Wall", "-Wextra", "-Werror", "-pthread"]
    for directory in includes: command += ["-isystem", directory]
    command += ["-c", HERE / "controller-runtime.cpp", "-o", out / "controller-runtime.o"]
    run("real-mobi-controller-object", command)
    run("controller-contract-build", ["g++", "-std=c++17", "-O1", "-Wall", "-Wextra", "-Werror",
        HERE / "test-controller-contract.cpp", "-o", out / "controller-contract-test"])
    run("controller-contract-test", [out / "controller-contract-test"])
    result = {"schema": "hepta.mobi047.host-candidate-verification.v1", "passed": True,
        "upstream_commit": head, "patch_sha256": pins["patch_sha256"], "records": records,
        "production_translation_unit_checked": True, "real_upstream_headers_used": True,
        "linked_android_runtime": False, "model_or_accelerator_execution": False, "phone_operations": 0,
        "apk_integration_qualified": False,
        "candidate_sources": [{"path": path.name, "sha256": digest(path)} for path in sorted(HERE.glob("*.h")) + sorted(HERE.glob("*.cpp"))],
        "objects": [{"path": "controller-runtime.o", "bytes": (out / "controller-runtime.o").stat().st_size,
                     "sha256": digest(out / "controller-runtime.o")}]}
    (out / "RESULT.json").write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps({"passed": True, "receipt": str(out / "RESULT.json"),
        "raii": records[1]["stdout"].strip(), "controller": records[-1]["stdout"].strip(),
        "phone_operations": 0, "linked_android_runtime": False}, indent=2))


if __name__ == "__main__":
    main()
