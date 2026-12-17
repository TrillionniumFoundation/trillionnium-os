#!/usr/bin/env python3
"""Build an isolated GenieX 0.12 native candidate; never contacts a phone.

This helper stages the current 0.12 production worker for isolated host/Android
compilation. Full APK assembly separately verifies every secondary ABI user.
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tarfile

CANDIDATE = Path(__file__).resolve().parent
ROOT = CANDIDATE.parents[2]
OLD_SDK = "071f609995470bdb0e0769ab964754adfaab7e47"
OLD_LLAMA = "19cce6919992fdffd92e0ac152caaf1e2b8f254e"


def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""): h.update(block)
    return h.hexdigest()


def replace_once(text, before, after):
    if text.count(before) != 1: raise RuntimeError("source drift at " + repr(before))
    return text.replace(before, after)


def prepare(out):
    pins = json.loads((CANDIDATE / "pins.json").read_text())
    if digest(CANDIDATE / "vendor/geniex.h") != pins["sdk_header"]["sha256"]:
        raise RuntimeError("candidate SDK header changed")
    for item in pins["llama_headers"]:
        path = CANDIDATE / "vendor/llama" / item["path"]
        if path.stat().st_size != item["bytes"] or digest(path) != item["sha256"]:
            raise RuntimeError("candidate llama header changed: " + item["path"])
    out.mkdir(parents=True, exist_ok=False)
    native = out / "native"
    native.mkdir()
    source_inputs = []
    for path in sorted((ROOT / "native").iterdir()):
        if path.is_file() and path.suffix in (".c", ".cpp", ".h", ".inc", ".py"):
            shutil.copyfile(path, native / path.name)
            source_inputs.append({"path": str(path.relative_to(ROOT)), "sha256": digest(path)})
    shutil.copytree(CANDIDATE / "vendor", native / "vendor")
    sys.path.insert(0, str(ROOT / "native"))
    spec = importlib.util.spec_from_file_location("hepta_original_generator", ROOT / "native/generate_adapter.py")
    generator = importlib.util.module_from_spec(spec); spec.loader.exec_module(generator)
    baseline_receipt = generator.generate(ROOT, out)
    source = (out / "worker-appuid.c").read_text()
    if '#define SDK_PIN "' + pins["sdk_commit"] + '"' not in source:
        raise RuntimeError("production generator is not on the candidate SDK")
    if 'profile->total_prompt_tokens' not in source:
        raise RuntimeError("production generator lacks the 0.12 full prompt counter")
    for path in sorted((native / "vendor").rglob("*")):
        if path.is_file() and path.read_bytes() != (ROOT / "native/vendor" / path.relative_to(native / "vendor")).read_bytes():
            raise RuntimeError("production/candidate vendor header drift: " + str(path))
    receipt = {"schema": "hepta.geniex012.native-candidate.v1", "experimental": True,
        "sdk_version": pins["sdk_version"], "sdk_commit": pins["sdk_commit"],
        "llama_commit": pins["llama_commit"], "source_inputs": source_inputs,
        "staged_native_files": [{"path": str(p.relative_to(out)), "sha256": digest(p)}
            for p in sorted(native.rglob("*")) if p.is_file()],
        "baseline_generator": baseline_receipt, "candidate_worker_sha256": digest(out / "worker-appuid.c"),
        "default_model_profile": "lfm3-1.7b-qad-q4_0", "production_profiles_preserved": True, "grammar": "per-observation GBNF; template grammar disabled when present",
        "sdk_numeric_zeroes_explicit": True, "profile_prompt_tokens": "actual evaluated prefill tokens",
        "profile_total_prompt_tokens": "entire requested prompt including KV reuse",
        "warm_protocol": "unchanged RUN/CLOSE generation/task/request binding and per-request model reset",
        "phone_contacted": False, "model_inference_tested": False, "apk_integration_qualified": False}
    (out / "prepare-receipt.json").write_text(json.dumps(receipt, indent=2) + "\n")
    return pins, receipt


def extract_runtime(archive, out, pins):
    expected = pins["archive"]
    if archive.stat().st_size != expected["bytes"] or digest(archive) != expected["sha256"]:
        raise RuntimeError("release archive does not match the fixed public asset")
    library_dir = out / "runtime"
    library_dir.mkdir()
    with tarfile.open(archive, "r:gz") as tar:
        for entry in pins["libraries"]:
            path = entry["path"]
            if path.startswith("llama_cpp/libggml-htp-v") and not path.endswith("-v79.so"): continue
            member = tar.getmember(expected["prefix"] + path)
            if not member.isfile() or member.size != entry["bytes"]:
                raise RuntimeError("invalid release member: " + path)
            data = tar.extractfile(member).read()
            if hashlib.sha256(data).hexdigest() != entry["sha256"]:
                raise RuntimeError("release member identity mismatch: " + path)
            name = "libgeniex_plugin_llama_cpp.so" if path.endswith("/libgeniex_plugin.so") else Path(path).name
            target = library_dir / name
            with target.open("xb") as stream: stream.write(data)
            target.chmod(0o755)
    return library_dir


def build(out, pins, ndk, archive):
    native = out / "native"
    host = "darwin-x86_64" if sys.platform == "darwin" else "linux-x86_64"
    tools = ndk / "toolchains/llvm/prebuilt" / host / "bin" if ndk else None
    cc = str(tools / "aarch64-linux-android30-clang") if tools else "cc"
    cpp = str(tools / "aarch64-linux-android30-clang++") if tools else "c++"
    commands = []
    def run(args):
        command = list(map(str, args)); commands.append(command)
        subprocess.run(command, check=True, timeout=180)
    cobj, cppobj = out / "worker.o", out / "exception-boundary.o"
    run([cc, "-std=c11", "-O2", "-fPIE", "-fexceptions", "-Wall", "-Wextra",
        "-DHEPTA_SDK_EXCEPTION_BOUNDARY=1", "-I" + str(native / "vendor"), "-I" + str(native),
        "-I" + str(out), "-c", native / "probe-worker.c", "-o", cobj])
    run([cpp, "-std=c++11", "-O2", "-fPIC", "-fexceptions", "-Wall", "-Wextra",
        "-DHEPTA_SDK_EXCEPTION_BOUNDARY=1", "-I" + str(native), "-c",
        native / "sdk-exception-boundary.cpp", "-o", cppobj])
    result = {"schema": "hepta.geniex012.compile.v1", "target": "android-arm64" if ndk else "host-objects-only",
              "sdk_version": pins["sdk_version"], "commands": commands, "phone_contacted": False,
              "linked_android_worker": False, "apk_integration_qualified": False}
    if ndk:
        if not archive: raise RuntimeError("--archive is required for an Android link")
        runtime = extract_runtime(archive, out, pins)
        cpp_provider = runtime / "libggml-base.so"
        nm = str(tools / "llvm-nm")
        symbol_text = subprocess.check_output([nm, "--dynamic", "--defined-only", str(cpp_provider)], text=True)
        symbols = {line.split()[-1] for line in symbol_text.splitlines() if line.split()}
        required = {"__cxa_begin_catch", "__cxa_end_catch", "__gxx_personality_v0", "_ZTISt9exception"}
        if not required <= symbols: raise RuntimeError("new SDK lacks the required exception ABI")
        binary = runtime / "libhepta_geniex012_runner.so"
        run([cpp, "-fPIE", "-pie", "-nostdlib++", cobj, cppobj, "-L" + str(runtime),
             "-lgeniex", "-lllama", cpp_provider, "-ldl", "-lm", "-Wl,-rpath,$ORIGIN",
             "-Wl,-rpath-link," + str(runtime), "-Wl,-z,max-page-size=16384", "-o", binary])
        dynamic = subprocess.check_output([str(tools / "llvm-readelf"), "-d", str(binary)], text=True)
        needed = re.findall(r"\(NEEDED\).*?\[([^]]+)\]", dynamic)
        if needed != ["libgeniex.so", "libllama.so", "libggml-base.so", "libdl.so", "libm.so", "libc.so"]:
            raise RuntimeError("unexpected Android runtime dependency closure: " + repr(needed))
        (out / "android-worker-dynamic.txt").write_text(dynamic)
        result.update(linked_android_worker=True, worker_sha256=digest(binary), worker_bytes=binary.stat().st_size,
                      needed=needed, extra_cpp_runtime=False, runtime_archive_sha256=pins["archive"]["sha256"])
    result["objects"] = [{"path": p.name, "sha256": digest(p), "bytes": p.stat().st_size} for p in (cobj, cppobj)]
    (out / "compile-receipt.json").write_text(json.dumps(result, indent=2) + "\n")
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--ndk", type=Path)
    parser.add_argument("--archive", type=Path)
    args = parser.parse_args()
    pins, _ = prepare(args.out.resolve())
    print(json.dumps(build(args.out.resolve(), pins, args.ndk, args.archive), indent=2))
