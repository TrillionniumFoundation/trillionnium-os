#!/usr/bin/env python3
"""Build one private MobiInfer047 Android candidate, without any phone access.

Official GGML/HTP binaries are source-version bound by the fixed upstream APK.
Every SONAME, NEEDED and backend/skel basename gets a deterministic equal-length
private namespace transformation. libllama is rebuilt from the exact release
source plus the reviewed TLS-RAII patch. All inference users in this process
therefore share Mobi047's ABI; no GenieX GGML library is admitted.
"""
import argparse
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import time

HERE = Path(__file__).resolve().parent
OFFICIAL_APK_SHA = "3330de3de02f06b487508da078a4a99172ab84f8969f7cf0823788566c8c3caa"
SOURCE_ARCHIVE_SHA = "c7d80f2cfad73550e840e109273c5bb6db318a68c3c8864df36aaf0a5ffb3737"
PREFIXES = {
    b"libggml": b"libm047", b"libllama": b"libm047a",
    b"libomni": b"libm04o", b"libmtmd": b"libm04t", b"libomp": b"libm47",
    b"libkleidiai": b"libm047klei", b"libimagegen": b"libm047igen",
    b"libstable-diffusion": b"libm047le-diffusion", b"libmobiinfer": b"libm047infer",
}
SYSTEM = {"libc.so", "libm.so", "libdl.so", "liblog.so", "libandroid.so", "libz.so", "libEGL.so", "libGLESv2.so", "libvulkan.so"}
DSP_SYSTEM = {"libc.so", "libgcc.so"}


def sha(path):
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1048576), b""): h.update(chunk)
    return h.hexdigest()


def renamed(name):
    raw = name.encode()
    for a, b in PREFIXES.items():
        if raw.startswith(a): return (b + raw[len(a):]).decode()
    raise RuntimeError("unreviewed runtime namespace: " + name)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--upstream-source", type=Path, required=True)
    p.add_argument("--source-and-libs-receipt", type=Path, required=True)
    p.add_argument("--official-libs", type=Path, required=True)
    p.add_argument("--ndk", type=Path, required=True)
    p.add_argument("--out", type=Path, required=True)
    p.add_argument("--jobs", type=int, default=4)
    a = p.parse_args()
    source, official, out = a.upstream_source.resolve(), a.official_libs.resolve(), a.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    logs = out / "logs"; logs.mkdir()
    objects = out / "objects"; objects.mkdir()
    libs = out / "lib"; libs.mkdir()
    generated = out / "generated"; generated.mkdir()
    records, transforms = [], []
    started = time.time()
    receipt = {"schema": "hepta.mobi047.android-build.v1", "passed": False, "started_unix": started,
               "phone_operations": 0, "model_or_accelerator_execution": False, "records": records,
               "namespace_transforms": transforms, "apk_integration_qualified": False}
    try:
        pins = json.loads((HERE / "pins.json").read_text())
        artifact = json.loads(a.source_and_libs_receipt.read_text())
        if artifact["official_apk"]["sha256"] != OFFICIAL_APK_SHA or artifact["source"]["archive_sha256"] != SOURCE_ARCHIVE_SHA:
            raise RuntimeError("fixed upstream APK/source receipt differs")
        if artifact["source"]["commit"] != pins["upstream_commit"]:
            raise RuntimeError("upstream source version differs")
        if sha(Path(artifact["official_apk"]["path"])) != OFFICIAL_APK_SHA:
            raise RuntimeError("actual official APK bytes differ")
        archive = a.source_and_libs_receipt.parent / ("mobi047-source-" + pins["upstream_commit"] + ".tar.gz")
        if sha(archive) != SOURCE_ARCHIVE_SHA: raise RuntimeError("actual source archive differs")
        ndk = a.ndk.resolve()
        prebuilt = ndk / "toolchains/llvm/prebuilt/darwin-x86_64/bin"
        cxx, cc, readelf = [prebuilt / name for name in ("aarch64-linux-android30-clang++", "aarch64-linux-android30-clang", "llvm-readelf")]
        for tool in (cxx, cc, readelf):
            if not tool.is_file(): raise RuntimeError("actual NDK tool absent: " + str(tool))
        receipt["ndk_source_properties"] = (ndk / "source.properties").read_text()
        receipt["compiler_version"] = subprocess.check_output([str(cxx), "--version"], text=True)

        def execute(name, argv, cwd=source, timeout=900):
            begin = time.monotonic()
            r = subprocess.run(list(map(str, argv)), cwd=cwd, capture_output=True, text=True, timeout=timeout)
            stdout, stderr = logs / (name + ".stdout"), logs / (name + ".stderr")
            stdout.write_text(r.stdout); stderr.write_text(r.stderr)
            rec = {"name": name, "argv": list(map(str, argv)), "returncode": r.returncode,
                   "elapsed_seconds": time.monotonic() - begin,
                   "stdout": {"path": str(stdout), "sha256": sha(stdout), "bytes": stdout.stat().st_size},
                   "stderr": {"path": str(stderr), "sha256": sha(stderr), "bytes": stderr.stat().st_size}}
            records.append(rec)
            if r.returncode: raise RuntimeError(name + " failed: " + r.stderr[-5000:])
            return r.stdout

        patch = HERE / "patches/0001-own-thread-local-aligned-scratch.patch"
        if sha(patch) != pins["patch_sha256"]: raise RuntimeError("TLS patch differs")
        def patched():
            return all((source / f["path"]).is_file() and sha(source / f["path"]) == f["sha256"] for f in pins["patched_sources"])
        if not patched():
            execute("check-reviewed-tls-patch", ["git", "apply", "--check", patch])
            execute("apply-reviewed-tls-patch", ["git", "apply", patch])
        if not patched(): raise RuntimeError("patched production TLS source differs")
        receipt["source_commit"] = pins["upstream_commit"]
        receipt["patch_sha256"] = pins["patch_sha256"]

        upstream_pins = {x["path"]: x for x in artifact["libraries"]}
        elf = {}
        def dynamic(name):
            if name not in elf:
                f = official / name; row = upstream_pins[name]
                if f.stat().st_size != row["bytes"] or sha(f) != row["sha256"]: raise RuntimeError("official runtime differs: " + name)
                text = subprocess.check_output([str(readelf), "-d", str(f)], text=True)
                elf[name] = {"needed": re.findall(r"Shared library: \[([^\]]+)\]", text), "dynamic": text}
            return elf[name]
        selected = {"libggml.so", "libggml-base.so", "libggml-cpu.so", "libggml-hexagon.so", "libllama-common.so", "libmtmd.so", "libomni.so", "libggml-htp-v79.so"}
        todo = list(selected)
        while todo:
            name = todo.pop()
            for needed in dynamic(name)["needed"]:
                platform = DSP_SYSTEM if name == "libggml-htp-v79.so" else SYSTEM
                if needed in platform or needed == "libllama.so": continue
                if needed not in upstream_pins: raise RuntimeError("unreviewed transitive runtime dependency " + needed)
                if needed not in selected: selected.add(needed); todo.append(needed)
        if "libllama.so" in selected: raise RuntimeError("official unpatched llama must never be copied")
        for name in sorted(selected):
            data = (official / name).read_bytes(); counts = {}
            original_sha = hashlib.sha256(data).hexdigest()
            for old, new in PREFIXES.items():
                if len(old) != len(new): raise RuntimeError("namespace edit changes ELF string offsets")
                count = data.count(old)
                if count: counts[old.decode()] = count; data = data.replace(old, new)
            dest = libs / renamed(name); dest.write_bytes(data); dest.chmod(0o644)
            after = subprocess.check_output([str(readelf), "-d", str(dest)], text=True)
            platform = DSP_SYSTEM if name == "libggml-htp-v79.so" else SYSTEM
            expected = [n if n in platform else renamed(n) for n in dynamic(name)["needed"]]
            actual = re.findall(r"Shared library: \[([^\]]+)\]", after)
            if actual != expected or any(old in data for old in PREFIXES): raise RuntimeError("namespace closure differs")
            transforms.append({"original_name": name, "original_sha256": original_sha, "path": dest.name,
                               "bytes": len(data), "sha256": sha(dest), "equal_length_replacements": counts,
                               "needed_before": dynamic(name)["needed"], "needed_after": actual})
        # A dynamic skel basename is not a DT_NEEDED entry; check it separately.
        htp = (libs / "libm047-hexagon.so").read_bytes()
        if b"libm047-htp-v" not in htp or b"libggml" in htp:
            raise RuntimeError("DSP skel lookup namespace is not isolated")

        includes = [source / f for f in ("include", "src", "ggml/include", "vendor", "common", "tools/server", "tools/mtmd", "tools/omni", "tools/omni/voxcpm2")]
        bridge = HERE.parents[1] / "vlm-worker/native"
        includes += [HERE, bridge, generated]
        flags = ["-std=c++17", "-O2", "-fPIC", "-ffunction-sections", "-fdata-sections", "-pthread", "-D_GNU_SOURCE=1", "-DLLAMA_SHARED", "-DLLAMA_BUILD"]
        for directory in includes: flags += ["-I", str(directory)]
        cmake = (source / "src/CMakeLists.txt").read_text()
        block = cmake.split("add_library(llama", 1)[1].split(")", 1)[0]
        source_files = [source / "src" / f for f in re.findall(r"[a-zA-Z0-9_./-]+\.cpp\b", block)]
        source_files += sorted((source / "src/models").glob("*.cpp"))
        if len(set(source_files)) != len(source_files) or len(source_files) < 80: raise RuntimeError("upstream llama source enumeration differs")

        def compile_one(pair):
            name, path = pair
            obj = objects / (name + ".o")
            execute(name, [cxx] + flags + ["-MMD", "-MF", objects / (name + ".d"), "-c", path, "-o", obj])
            return obj
        pairs = [("llama-" + f.relative_to(source).as_posix().replace("/", "_").replace(".cpp", ""), f) for f in source_files]
        with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, min(a.jobs, 6))) as pool:
            llama_objects = list(pool.map(compile_one, pairs))
        link = ["-Wl,--no-undefined", "-Wl,--gc-sections", "-Wl,-z,max-page-size=16384", "-Wl,-rpath,$ORIGIN", "-L", str(libs)]
        ggml_libraries = ["-lm047", "-lm047-base", "-lm047-cpu", "-lm047-hexagon"]
        system_libraries = ["-ldl", "-llog", "-lm", "-pthread", "-static-libstdc++"]
        llama = libs / "libm047a.so"
        execute("link-patched-llama", [cxx, "-shared", "-Wl,-soname,libm047a.so"] + link + llama_objects + ggml_libraries + system_libraries + ["-o", llama])
        execute("strip-patched-llama", [prebuilt / "llvm-strip", "--strip-unneeded", llama])

        runtime_rows = [{"name": f.name, "bytes": f.stat().st_size, "sha256": sha(f)} for f in sorted(libs.glob("*.so"))]
        runtime_identity = {"schema": "hepta.mobi047.runtime-dependencies.v1", "source_commit": pins["upstream_commit"],
                            "official_apk_sha256": OFFICIAL_APK_SHA, "patch_sha256": pins["patch_sha256"], "libraries": runtime_rows}
        canonical = (json.dumps(runtime_identity, sort_keys=True, separators=(",", ":")) + "\n").encode()
        manifest_sha = hashlib.sha256(canonical).hexdigest()
        (out / "runtime-dependencies.json").write_bytes(canonical)
        header = '#pragma once\nstatic const char * mobi_runtime_manifest_sha256="' + manifest_sha + '";\nstatic const MobiPin mobi_runtime_pins[]={\n'
        for row in runtime_rows: header += '  {' + json.dumps(row["name"]) + ',' + str(row["bytes"]) + 'ULL,' + json.dumps(row["sha256"]) + '},\n'
        header += '};\n'; (generated / "runtime-pins.h").write_text(header)
        server_files = [source / "tools/server" / ("server-" + n + ".cpp") for n in ("chat", "task", "queue", "common", "context")]
        server_pairs = [("server-" + f.stem, f) for f in server_files]
        server_pairs += [("hepta-controller-runtime", HERE / "controller-runtime.cpp"), ("hepta-mobi-worker", HERE / "mobi-worker.cpp")]
        with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, min(a.jobs, 4))) as pool:
            worker_objects = list(pool.map(compile_one, server_pairs))
        bridge_object = objects / "generation-bridge.o"
        execute("compile-existing-generation-bridge", [cc, "-std=c11", "-O2", "-fPIC", "-I", bridge, "-MMD", "-MF", objects / "generation-bridge.d", "-c", bridge / "generation-bridge.c", "-o", bridge_object])
        worker_objects.append(bridge_object)
        worker = libs / "libhepta_mobi047_runner.so"
        execute("link-app-uid-worker", [cxx, "-fPIE", "-pie"] + link + worker_objects + ["-lm047a-common", "-lm047a", "-lm04o", "-lm04t"] + ggml_libraries + system_libraries + ["-o", worker])
        execute("strip-app-uid-worker", [prebuilt / "llvm-strip", "--strip-unneeded", worker])
        member_metadata = []
        for f in sorted(libs.glob("*.so")):
            headers = execute("elf-" + f.stem, [readelf, "-h", "-l", "-d", f])
            needed = re.findall(r"Shared library: \[([^\]]+)\]", headers)
            dsp = f.name == "libm047-htp-v79.so"
            if dsp and ("Qualcomm Hexagon" not in headers or not re.search(r"Flags:\s+0x79", headers)):
                raise RuntimeError("DSP file is not the pinned v79 architecture")
            if not dsp and "AArch64" not in headers: raise RuntimeError("host runtime is not Android AArch64")
            platform = DSP_SYSTEM if dsp else SYSTEM
            for dep in needed:
                if dep not in platform and not (libs / dep).is_file(): raise RuntimeError("Android dependency closure missing " + dep)
                if any(dep.encode().startswith(old) for old in PREFIXES): raise RuntimeError("old runtime ABI leaked")
            member_metadata.append({"name": f.name, "bytes": f.stat().st_size, "sha256": sha(f), "needed": needed})
        if not any(x["name"] == "libm047-htp-v79.so" for x in member_metadata): raise RuntimeError("v79 DSP missing")
        # Full compiler dependency files bind every consumed source/header, not
        # just link success or the broad archive's claimed revision.
        consumed = {HERE / "build_android.py", patch, HERE / "pins.json", a.source_and_libs_receipt.resolve()}
        for depfile in objects.glob("*.d"):
            raw = depfile.read_text().replace("\\\n", " ").split(":", 1)[1]
            for part in raw.split():
                f = Path(part)
                if f.is_file(): consumed.add(f.resolve())
        receipt.update({"passed": True, "runtime_manifest_sha256": manifest_sha,
                        "runtime_manifest_file_sha256": sha(out / "runtime-dependencies.json"),
                        "members": member_metadata, "all_abi_consumers_use_mobi047": True,
                        "source_archive_sha256": SOURCE_ARCHIVE_SHA, "official_apk_sha256": OFFICIAL_APK_SHA,
                        "llama_translation_units": len(llama_objects), "controller_translation_units": len(worker_objects),
                        "source_inputs": [{"path": str(f), "bytes": f.stat().st_size, "sha256": sha(f)} for f in sorted(consumed)],
                        "worker": {"path": str(worker), "bytes": worker.stat().st_size, "sha256": sha(worker)}})
    except Exception as e:
        receipt["error"] = type(e).__name__ + ": " + str(e)
        raise
    finally:
        receipt["ended_unix"] = time.time()
        (out / "ANDROID-BUILD-RESULT.json").write_text(json.dumps(receipt, indent=2) + "\n")
        print(json.dumps({"passed": receipt["passed"], "receipt": str(out / "ANDROID-BUILD-RESULT.json"),
                          "worker": receipt.get("worker"), "error": receipt.get("error"), "phone_operations": 0}), flush=True)


if __name__ == "__main__": main()
