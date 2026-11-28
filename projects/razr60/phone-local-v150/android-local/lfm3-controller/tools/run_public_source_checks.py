#!/usr/bin/env python3
"""Run three public synthetic v80 regressions without phone or model execution.

This is a separate, limited test entry point. It does not replace the canonical
run_host_checks.py gate, build an APK, or qualify a device installation.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import runpy
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
JSON_SHA = "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
CHECKS = (
    ("ctrip-form-history", "tests/native-ctrip-form-history-evidence/run_host.py",
     "hepta.ctrip-ordinary-form-evidence-host.v1"),
    ("mobi-bundle-import", "tests/mobi047-bundle-import/run_host.py",
     "hepta.mobi047-bundle-import-host-gate.v1"),
    ("xiaomi-detail-scroll", "tests/native-xiaomi-detail-scroll/run_host.py",
     "hepta.native-xiaomi-detail-scroll-host-gate.v1"),
)


def need(condition, message):
    if not condition:
        raise RuntimeError(message)


def identity(path):
    raw = path.read_bytes()
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--java-home", required=True, type=Path)
    parser.add_argument("--json-jar", required=True, type=Path)
    args = parser.parse_args()
    need(os.getuid() != 0, "the real import tests require a non-root POSIX host")
    need(all(path.is_absolute() for path in vars(args).values()),
         "pass absolute output, JDK and org.json paths")
    out = args.out.resolve()
    java_home = args.java_home.resolve(strict=True)
    jar = args.json_jar.resolve(strict=True)
    need(not out.exists() and out != ROOT and ROOT not in out.parents,
         "output must be a new directory outside this source tree")
    need(identity(jar) == {"bytes": 78332, "sha256": JSON_SHA},
         "org.json 20240303 does not match the required complete artifact")
    need((java_home / "bin/java").is_file() and (java_home / "bin/javac").is_file(),
         "an existing JDK is required")
    verify = runpy.run_path(str(ROOT / "tools/verify_source.py"))["verify"]
    before = verify(ROOT)
    manifest = identity(ROOT / "SOURCE-MANIFEST.json")
    out.mkdir(mode=0o700, parents=True, exist_ok=False)
    result = {
        "schema": "hepta.public-source-selected-host.v1",
        "all_selected_checks_pass": False,
        "canonical_full_suite_executed": False,
        "android_build_executed": False,
        "phone_operations": 0,
        "model_inference_executed": False,
        "business_qualified": False,
        "source_manifest": manifest,
        "source_before": before,
        "checks": [],
    }
    env = dict(os.environ, PYTHONDONTWRITEBYTECODE="1")
    for key in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH"):
        env.pop(key, None)
    try:
        for name, relative, schema in CHECKS:
            argv = [sys.executable, "-B", str(ROOT / relative), "--source", str(ROOT),
                    "--output", str(out / name), "--java-home", str(java_home),
                    "--json-jar", str(jar)]
            start = time.monotonic()
            with (out / (name + ".stdout")).open("xb") as stdout, \
                    (out / (name + ".stderr")).open("xb") as stderr:
                child = subprocess.run(argv, cwd=ROOT, env=env, stdout=stdout,
                                       stderr=stderr, timeout=600)
            row = {"name": name, "runner": relative, "exit_code": child.returncode,
                   "elapsed_seconds": time.monotonic() - start}
            result["checks"].append(row)
            need(child.returncode == 0, name + " failed; inspect its output directory")
            receipt_path = out / name / "RESULT.json"
            receipt = json.loads(receipt_path.read_bytes())
            need(receipt.get("schema") == schema and receipt.get("all_pass") is True
                 and receipt.get("phone_operations") == 0,
                 name + " did not establish its exact host-only result")
            row["receipt"] = identity(receipt_path)
            row["passed"] = True
            if name == "ctrip-form-history":
                row.update(cases=receipt["cases"], assertions=receipt["assertions"])
            elif name == "mobi-bundle-import":
                row.update(original_cases=receipt["cases"]["cases"],
                           bundle_cases=receipt["bundle_cases"]["cases"])
            else:
                need(receipt["actual_original_ax_replay_performed"] is False,
                     "the public run must not consume private phone evidence")
                row.update(cases=receipt["cases"]["cases"],
                           synthetic_pixel_capture=receipt["synthetic_pixel_capture"])
        result["source_after"] = verify(ROOT)
        need(identity(ROOT / "SOURCE-MANIFEST.json") == manifest
             and result["source_after"] == before, "source changed during tests")
        result["all_selected_checks_pass"] = True
    except Exception as error:
        result["error"] = type(error).__name__ + ": " + str(error)
    (out / "RESULT.json").write_text(json.dumps(result, indent=2, sort_keys=True) + "\n")
    print(json.dumps(result, sort_keys=True))
    return 0 if result["all_selected_checks_pass"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
