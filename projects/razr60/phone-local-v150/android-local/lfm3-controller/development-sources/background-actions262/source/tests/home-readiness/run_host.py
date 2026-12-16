#!/usr/bin/env python3
"""Host-only readiness gate tests against the compiled production application."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import zipfile


def pin(path):
    return {"path": str(path.resolve()), "bytes": path.stat().st_size,
            "sha256": hashlib.sha256(path.read_bytes()).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("compiled-app", "java-home", "out"):
        parser.add_argument("--" + name, type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    args.out.mkdir(parents=True, exist_ok=False)
    classes = args.out / "classes"
    classes.mkdir()
    test = root / "TaskStartReadinessHostTest.java"
    report = {"schema": "hepta.home-readiness-host.v1", "passed": False,
              "phone_operations": 0, "production_classes_shadowed": False,
              "inputs": [pin(args.compiled_app), pin(test)], "stages": [],
              "limits": ["Compiled production readiness gate exercised on host.",
                         "Android layout, scrolling and actual service connection require device validation.",
                         "No APK, signing, installation, permission page, model inference or phone action."]}

    def run(name, command):
        process = subprocess.run(list(map(str, command)), capture_output=True, timeout=120)
        (args.out / (name + ".stdout")).write_bytes(process.stdout)
        (args.out / (name + ".stderr")).write_bytes(process.stderr)
        report["stages"].append({"name": name, "exit_code": process.returncode})
        if process.returncode:
            raise RuntimeError(name + ": " + process.stderr.decode(errors="replace")[-5000:])
        return process.stdout.decode()

    try:
        with zipfile.ZipFile(args.compiled_app) as app:
            for name in ("TaskStartReadiness", "MainActivity"):
                if "org/trillionnium/hepta/local/" + name + ".class" not in app.namelist():
                    raise RuntimeError("production app missing " + name)
            production_names = set(app.namelist())
        run("compile", [args.java_home / "bin/javac", "--release", "8", "-proc:none",
                        "-encoding", "UTF-8", "-classpath", args.compiled_app,
                        "-d", classes, test])
        if any(p.relative_to(classes).as_posix() in production_names for p in classes.rglob("*.class")):
            raise RuntimeError("test shadows an application class")
        output = run("gate", [args.java_home / "bin/java", "-cp",
                             os.pathsep.join(map(str, [classes, args.compiled_app])),
                             "org.trillionnium.hepta.local.TaskStartReadinessHostTest"])
        report["gate"] = json.loads(output.strip())
        report["passed"] = bool(report["gate"]["passed"])
    except Exception as error:
        report["error"] = repr(error)
    (args.out / "RESULT.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps({"passed": report["passed"], "result": pin(args.out / "RESULT.json"),
                      "gate": report.get("gate"), "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
