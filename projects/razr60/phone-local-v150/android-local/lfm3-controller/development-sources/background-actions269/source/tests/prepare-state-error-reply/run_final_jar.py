#!/usr/bin/env python3
"""Run the frozen narrow contracts against the exact final production jar.
No device operations. Fixture metadata and delivered reply are host contracts.
"""
from pathlib import Path
import argparse
import hashlib
import json
import subprocess
import sys

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def main():
    here = Path(__file__).resolve().parent
    repo = here.parent.parent
    task = repo.parent
    parent = task.parent
    prior = Path("/home/qq/hepta-razr-941a-20261205")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--app-jar", required=True, type=Path)
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--fixture", type=Path, default=task / "qualification-r2/fixture")
    parser.add_argument("--baseline", type=Path, default=parent / "integration153/build153-r1/compiled-app.jar")
    parser.add_argument("--recent", type=Path, default=parent / "ctrip153-term-reconcile-readonly-r1/reconcile-RECENTS.txt")
    parser.add_argument("--jdk", type=Path, default=prior / "toolchains-audit-r1/jdk-17.0.21+9")
    parser.add_argument("--android", type=Path, default=prior / "toolchain-android-r1/platform-api36/android-36/android.jar")
    parser.add_argument("--donor", type=Path, default=prior / "candidate149-integrated-r1")
    parser.add_argument("--json-jar", type=Path, default=prior / "toolchains-audit-r1/json-20240303.jar")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    classes = args.out / "test-classes"
    classes.mkdir(exist_ok=True)
    header = args.donor / "compile-only-window-infos.jar"
    pins = json.loads((repo / "native/calendar-ocr-runtime-pins.json").read_text())
    jars = [args.donor / "ocr-java" / Path(row["path"]).name for row in pins["java_jars"]]
    for row, jar in zip(pins["java_jars"], jars):
        assert jar.stat().st_size == row["bytes"] and sha(jar) == row["sha256"], str(jar)
    fixtures = [p for p in args.fixture.rglob("*") if p.is_file()]
    original_hashes = {str(p): sha(p) for p in fixtures}
    protected = [args.app_jar, args.baseline, args.recent]
    protected_hashes = {str(p): sha(p) for p in protected}
    dependencies = [args.json_jar, args.android, header, *jars]
    test_sources = sorted(here.glob("*.java"))
    compile_cp = ":".join(map(str, [args.app_jar, *dependencies]))
    command = [str(args.jdk / "bin/javac"), "--release", "8", "-proc:none", "-encoding", "UTF-8",
               "-classpath", compile_cp, "-d", str(classes), *map(str, test_sources)]
    proc = subprocess.run(command, capture_output=True, text=True)
    (args.out / "test-javac.stdout").write_text(proc.stdout)
    (args.out / "test-javac.stderr").write_text(proc.stderr)
    if proc.returncode:
        print(proc.stderr, file=sys.stderr)
        return proc.returncode
    produced = args.out / "production-failed-response.json"
    runs = [
        ("producer", "ProductionFailureResponseHostFixture", args.app_jar, [str(args.fixture), str(produced)]),
        ("baseline", "PrepareStateRecoveryHostTest", args.baseline, ["baseline", str(args.fixture), str(args.recent), str(produced)]),
        ("candidate", "PrepareStateRecoveryHostTest", args.app_jar, ["candidate", str(args.fixture), str(args.recent), str(produced)]),
        ("gate", "PreparationErrorReplyHostTest", args.app_jar, [])
    ]
    results = []
    for name, main_class, jar, argv in runs:
        cp = ":".join(map(str, [classes, jar, *dependencies]))
        command = [str(args.jdk / "bin/java"), "-cp", cp,
                   "org.trillionnium.hepta.background." + main_class, *argv]
        proc = subprocess.run(command, capture_output=True, text=True)
        (args.out / (name + ".stdout")).write_text(proc.stdout)
        (args.out / (name + ".stderr")).write_text(proc.stderr)
        result = {"name": name, "exit_code": proc.returncode}
        if proc.returncode == 0:
            result["report"] = json.loads(proc.stdout.strip().splitlines()[-1])
        results.append(result)
        print(json.dumps(result), flush=True)
        if proc.returncode:
            print(proc.stderr, file=sys.stderr)
            break
    unchanged = all(sha(Path(p)) == value for p, value in {**original_hashes, **protected_hashes}.items())
    passed = len(results) == len(runs) and all(r["exit_code"] == 0 for r in results) and unchanged
    report = {
        "schema": "hepta.prepare-state-error-final-jar-qualification.v1",
        "passed": passed, "app_jar": str(args.app_jar), "app_jar_sha256": protected_hashes[str(args.app_jar)],
        "baseline_jar": str(args.baseline), "baseline_sha256": protected_hashes[str(args.baseline)],
        "test_source_hashes": {p.name: sha(p) for p in test_sources}, "results": results,
        "fixture_originals": str(args.fixture / "ORIGINALS.json"), "originals_unchanged": unchanged,
        "phone_operations": 0, "current_absence_proved": False,
        "delivered_reply_fixture": "actual production serializer over synthetic in-memory copied state; not a phone reply"
    }
    (args.out / "RESULT.json").write_text(json.dumps(report, indent=2) + "\n")
    return 0 if passed else 1

if __name__ == "__main__":
    sys.exit(main())
