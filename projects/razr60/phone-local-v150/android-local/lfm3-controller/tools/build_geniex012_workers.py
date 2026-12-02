#!/usr/bin/env python3
"""Build both actual secondary workers against the same fixed GenieX 0.12 ABI.

This creates new native outputs only; it does not adopt pins, sign, install, or
contact a phone. Both builders retain their source/runtime/ELF/host-test gates.
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import time
import traceback

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ndk", type=Path, required=True)
    parser.add_argument("--sdk-libs", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    result = {"schema": "hepta.geniex012.all-secondary-workers-build.v1", "started_unix": time.time(),
        "phone_contacted": False, "android_executed": False, "passed": False, "workers": {}}
    try:
        tasks = [
            ("ui-venus", ROOT / "native/ui-venus012-worker/tools/build_android.py", [
                "--source", ROOT / "native/ui-venus012-worker", "--ndk", args.ndk,
                "--sdk-libs", args.sdk_libs, "--output", out / "ui-venus"]),
            ("vlm", ROOT / "native/vlm-worker/tools/build_android.py", [
                "--source", ROOT / "native/vlm-worker", "--ndk", args.ndk,
                "--libs", args.sdk_libs / "llama_cpp", "--out", out / "vlm"]),
        ]
        for name, script, options in tasks:
            command = list(map(str, [sys.executable, "-B", script, *options]))
            with (out / (name + ".log")).open("xb") as log:
                process = subprocess.run(command, stdout=log, stderr=subprocess.STDOUT, timeout=600)
            result["workers"][name] = {"command": command, "returncode": process.returncode}
            if process.returncode: raise RuntimeError(name + " builder failed; inspect its complete private build log")
            raw = (out / name / "BUILD-RECEIPT.json").read_bytes()
            result["workers"][name].update(receipt_sha256=hashlib.sha256(raw).hexdigest(), receipt=json.loads(raw))
        result["passed"] = True
    except BaseException as error:
        result.update(error=str(error), traceback=traceback.format_exc())
    result["finished_unix"] = time.time()
    (out / "WORKERS-BUILD-RESULT.json").write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps({"passed": result["passed"], "receipt": str(out / "WORKERS-BUILD-RESULT.json"),
        "workers": {name: data.get("receipt", {}).get("worker") for name, data in result["workers"].items()}}))
    return 0 if result["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
