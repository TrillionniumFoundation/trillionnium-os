#!/usr/bin/env python3
"""Build an already prepared candidate source bundle on a Mac NDK host.

Only writes under --base; downloads the exact pinned official SDK archive.
There are no device, ADB, APK install, or baseline source operations here.
"""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tarfile
import time
import traceback


def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""): h.update(block)
    return h.hexdigest()


def run(args):
    base = args.base.resolve()
    source = args.source.resolve()
    base.mkdir(parents=True, exist_ok=True)
    result = {"schema": "hepta.geniex012.mac-native-build.v1", "started_unix": time.time(),
        "phone_operations": 0, "apk_integration_qualified": False,
        "source_bundle_sha256": args.source_sha256, "ndk": str(args.ndk), "passed": False}
    try:
        disk = shutil.disk_usage(base)
        result["free_bytes_before"] = disk.free
        if disk.free < 1024 ** 3: raise RuntimeError("less than 1 GiB available for native build")
        if digest(source) != args.source_sha256: raise RuntimeError("source bundle identity mismatch")
        work = base / "build-r2"
        work.mkdir(exist_ok=False)
        with tarfile.open(source, "r:gz") as tar:
            for entry in tar.getmembers():
                path = Path(entry.name)
                if path.is_absolute() or ".." in path.parts or not (entry.isfile() or entry.isdir()):
                    raise RuntimeError("unsafe prepared source member")
            tar.extractall(work)
        pins = json.loads((work / "pins.json").read_text())
        prepare = json.loads((work / "stage/prepare-receipt.json").read_text())
        for entry in prepare["staged_native_files"]:
            if digest(work / "stage" / entry["path"]) != entry["sha256"]:
                raise RuntimeError("staged source changed: " + entry["path"])
        if digest(work / "stage/worker-appuid.c") != prepare["candidate_worker_sha256"]:
            raise RuntimeError("generated worker changed")
        archive = base / "geniex-bench-android-arm64-v0.12.0.tar.gz"
        expected = pins["archive"]
        if not archive.exists():
            partial = archive.with_suffix(".part")
            with (base / "download.log").open("xb") as log:
                subprocess.run(["/usr/bin/curl", "--fail", "--location", "--retry", "2", "--max-time", "600",
                    "--output", str(partial), expected["url"]], check=True, stdout=log, stderr=subprocess.STDOUT,
                    timeout=620)
            if partial.stat().st_size != expected["bytes"] or digest(partial) != expected["sha256"]:
                raise RuntimeError("downloaded release archive identity mismatch")
            partial.rename(archive)
        child_code = """import importlib.util,json,pathlib,sys
w=pathlib.Path(sys.argv[1]);s=importlib.util.spec_from_file_location('candidate',w/'build_candidate.py')
m=importlib.util.module_from_spec(s);s.loader.exec_module(m)
p=json.loads((w/'pins.json').read_text())
print(json.dumps(m.build(w/'stage',p,pathlib.Path(sys.argv[2]),pathlib.Path(sys.argv[3])),indent=2))
"""
        with (base / "android-build.log").open("xb") as log:
            completed = subprocess.run([sys.executable, "-B", "-c", child_code, str(work), str(args.ndk), str(archive)],
                stdout=log, stderr=subprocess.STDOUT, timeout=600)
        result["returncode"] = completed.returncode
        if completed.returncode:
            raise RuntimeError("native compiler/linker failed; see android-build.log")
        compile_result = json.loads((work / "stage/compile-receipt.json").read_text())
        if not compile_result["linked_android_worker"]: raise RuntimeError("no Android native binary produced")
        result.update(passed=True, compile_receipt=compile_result,
                      runtime_directory=str(work / "stage/runtime"),
                      source_prepare_receipt_sha256=digest(work / "stage/prepare-receipt.json"))
    except BaseException as error:
        result["error"] = str(error)
        result["traceback"] = traceback.format_exc()
    finally:
        result["finished_unix"] = time.time()
        (base / "ANDROID-BUILD-RESULT.json").write_text(json.dumps(result, indent=2) + "\n")
        print(json.dumps(result, indent=2))
    return 0 if result["passed"] else 1


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--base", type=Path, required=True)
    p.add_argument("--source", type=Path, required=True)
    p.add_argument("--source-sha256", required=True)
    p.add_argument("--ndk", type=Path, required=True)
    sys.exit(run(p.parse_args()))
