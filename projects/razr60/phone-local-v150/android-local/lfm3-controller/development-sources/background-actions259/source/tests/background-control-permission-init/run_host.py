#!/usr/bin/env python3
"""Run actual controller/task-reader/physical-audit classes with Android IO ports.

The compiled application is a complete production JAR. Test ports supply only
Android framework IO; no production class is replaced and no device is used.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import zipfile


def pin(path):
    raw = path.read_bytes()
    return {"path": str(path), "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("compiled-app", "java-home", "android-jar", "json-jar", "out"):
        parser.add_argument("--" + name, type=Path, required=True)
    parser.add_argument("--baseline-app", type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    legacy = root.parent / "profile-finishing-recent-init" / "src"
    overrides = {"android/content/Intent.java", "android/content/pm/ActivityInfo.java"}
    sources = sorted(p for p in legacy.rglob("*.java") if p.relative_to(legacy).as_posix() not in overrides)
    sources += sorted((root / "src").rglob("*.java"))
    args.out.mkdir(parents=True, exist_ok=False)
    classes = args.out / "classes"
    classes.mkdir()
    report = {"schema": "hepta.background-control-permission-host.v1", "passed": False,
              "phone_operations": 0, "production_classes_shadowed": False,
              "inputs": [pin(p) for p in [args.compiled_app, args.android_jar, args.json_jar, *sources]], "stages": []}

    if args.baseline_app is not None:
        report["inputs"].append(pin(args.baseline_app))

    def run(label, command):
        result = subprocess.run([str(x) for x in command], capture_output=True, timeout=180)
        (args.out / (label + ".stdout")).write_bytes(result.stdout)
        (args.out / (label + ".stderr")).write_bytes(result.stderr)
        report["stages"].append({"name": label, "exit_code": result.returncode,
                                 "stdout": pin(args.out / (label + ".stdout")),
                                 "stderr": pin(args.out / (label + ".stderr"))})
        if result.returncode:
            raise RuntimeError(label + ": " + result.stderr.decode(errors="replace")[-8000:])
        return result.stdout.decode()

    try:
        cp = os.pathsep.join(map(str, [args.compiled_app, args.json_jar, args.android_jar]))
        run("compile", [args.java_home / "bin/javac", "--release", "8", "-proc:none", "-encoding", "UTF-8",
                        "-cp", cp, "-d", classes, *sources])
        with zipfile.ZipFile(args.compiled_app) as jar:
            overlaps = {p.relative_to(classes).as_posix() for p in classes.rglob("*.class")} & set(jar.namelist())
        if overlaps:
            raise RuntimeError("test classes shadow production: " + repr(sorted(overlaps)))
        cp = os.pathsep.join(map(str, [classes, args.compiled_app, args.json_jar, args.android_jar]))
        if args.baseline_app is not None:
            baseline_cp = os.pathsep.join(map(str, [classes, args.baseline_app, args.json_jar, args.android_jar]))
            output = run("baseline-affinity", [args.java_home / "bin/java", "-cp", baseline_cp,
                "org.trillionnium.hepta.background.RuntimeAffinityRegressionHostTest", "baseline"])
            report["baseline_affinity"] = json.loads(output.strip().splitlines()[-1])
            if not report["baseline_affinity"]["all_pass"]:
                raise RuntimeError("baseline runtime affinity failure did not reproduce")
        for label, name, extra in [
            ("runtime_affinity", "RuntimeAffinityRegressionHostTest", ["candidate"]),
            ("controller", "BackgroundControlPermissionHostTest", []),
            ("physical", "PublicPhysicalAuditHostTest", []),
            ("finishing", "FinishingRecentHostTest", ["candidate", args.out / "FINISHING.json"]),
        ]:
            output = run(label, [args.java_home / "bin/java", "-cp", cp,
                                 "org.trillionnium.hepta.background." + name, *extra])
            if label != "finishing":
                report[label] = json.loads(output.strip().splitlines()[-1])
                if not report[label]["all_pass"]:
                    raise RuntimeError(label + " did not pass")
            else:
                report[label] = json.loads((args.out / "FINISHING.json").read_text())
                if not report[label]["all_pass"] or (report[label]["cases"], report[label]["assertions"]) != (38, 450):
                    raise RuntimeError("existing finishing contract changed")
        if not all(pin(Path(item["path"])) == item for item in report["inputs"]):
            raise RuntimeError("test input changed during execution")
        report["passed"] = True
    finally:
        (args.out / "RESULT.json").write_text(json.dumps(report, indent=2) + "\n")
        print(json.dumps({"passed": report["passed"], "result": pin(args.out / "RESULT.json")}))


if __name__ == "__main__":
    main()
