#!/usr/bin/env python3
"""Qualify actual complete HAP/Session methods; no phone or production shadow."""
import argparse
import hashlib
import json
import os
import pathlib
import subprocess
import time
import zipfile

p = argparse.ArgumentParser()
for name in ("java-home", "app-jar", "android-jar", "json-jar", "header-jar", "out"):
    p.add_argument("--" + name, type=pathlib.Path, required=True)
p.add_argument("--baseline-jar", type=pathlib.Path)
p.add_argument("--runtime-jar", type=pathlib.Path, action="append", default=[])
a = p.parse_args()
root = pathlib.Path(__file__).resolve().parent
out = a.out.resolve()
out.mkdir(parents=True, exist_ok=False)
classes = out / "classes"
classes.mkdir()
sources = [root / "CtripForwardBaselineHostTest.java", root / "ports/android/os/SystemClock.java"]

def ref(path):
    path = path.resolve()
    data = path.read_bytes()
    return {"path": str(path), "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}

inputs = sources + [a.app_jar, a.android_jar, a.json_jar, a.header_jar] + a.runtime_jar
if a.baseline_jar:
    inputs.append(a.baseline_jar)
original = [ref(path) for path in inputs]
report = {
    "schema": "hepta.ctrip-forward-form-portable-host.v1",
    "passed": False,
    "stages": [],
    "inputs": original,
    "production_class_override": False,
    "declared_framework_port": "android.os.SystemClock",
    "prior_OPEN_outcome_is_synthetic": True,
    "Android_lifecycle_or_worker_scheduling_executed": False,
    "actual_Java_monitor_competition_executed": False,
    "phone_operations": 0,
    "business_success": False,
}

def cp(app):
    return os.pathsep.join(map(str, [classes, a.json_jar, app, a.android_jar, a.header_jar] + a.runtime_jar))

def run(name, argv):
    argv = list(map(str, argv))
    start = time.monotonic()
    proc = subprocess.run(argv, capture_output=True, timeout=180)
    (out / (name + ".stdout")).write_bytes(proc.stdout)
    (out / (name + ".stderr")).write_bytes(proc.stderr)
    report["stages"].append({
        "name": name,
        "argv": argv,
        "exit_code": proc.returncode,
        "elapsed_seconds": time.monotonic() - start,
        "stdout": ref(out / (name + ".stdout")),
        "stderr": ref(out / (name + ".stderr")),
    })
    if proc.returncode:
        raise RuntimeError(name + ": " + proc.stderr.decode(errors="replace")[-6000:])

try:
    run("compile-tests", [
        a.java_home / "bin/javac", "--release", "8", "-proc:none", "-implicit:none",
        "-sourcepath", "", "-encoding", "UTF-8", "-classpath", cp(a.app_jar),
        "-d", classes, *sources,
    ])
    names = {str(path.relative_to(classes)) for path in classes.rglob("*.class")}
    with zipfile.ZipFile(a.app_jar) as app:
        assert not names.intersection(app.namelist()), "production class shadow"
    assert {name for name in names if name.startswith("android/")} == {"android/os/SystemClock.class"}
    if a.baseline_jar:
        run("baseline", [
            a.java_home / "bin/java", "-cp", cp(a.baseline_jar),
            "org.trillionnium.hepta.local.CtripForwardBaselineHostTest", "baseline",
            out / "BASELINE.json",
        ])
        report["baseline"] = json.loads((out / "BASELINE.json").read_text())
        assert report["baseline"]["passed"]
    run("candidate", [
        a.java_home / "bin/java", "-cp", cp(a.app_jar),
        "org.trillionnium.hepta.local.CtripForwardBaselineHostTest", "candidate",
        out / "CANDIDATE.json",
    ])
    report["candidate"] = json.loads((out / "CANDIDATE.json").read_text())
    assert report["candidate"]["passed"]
    names = {case["name"]: case["passed"] for case in report["candidate"]["case_details"]}
    assert names["epoch_change_between_tentative_match_and_event_commit"]
    assert names["actual_Service_monitor_competition_rechecks_owner_before_event_commit"]
    report["actual_Java_monitor_competition_executed"] = True
    assert original == [ref(path) for path in inputs], "qualification inputs changed"
    report["inputs_unchanged"] = True
    report["passed"] = True
except BaseException as error:
    report["error"] = str(error)
(out / "RESULT.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
print(json.dumps({
    "passed": report["passed"],
    "error": report.get("error"),
    "cases": report.get("candidate", {}).get("cases"),
    "assertions": report.get("candidate", {}).get("assertions"),
    "baseline_cases": report.get("baseline", {}).get("cases"),
    "actual_Java_monitor_competition_executed": report["actual_Java_monitor_competition_executed"],
}))
raise SystemExit(0 if report["passed"] else 1)
