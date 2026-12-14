#!/usr/bin/env python3
"""One small actual-final-JAR diagnostic qualification. No phone commands."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import zipfile


def sha(data):
    return hashlib.sha256(data).hexdigest()


def ref(path):
    path = Path(path)
    return {"path": str(path), "bytes": path.stat().st_size, "sha256": sha(path.read_bytes())}


def class_family(path):
    with zipfile.ZipFile(path) as archive:
        return {name: sha(archive.read(name)) for name in sorted(archive.namelist())
                if name.startswith("org/trillionnium/hepta/local/HeptaAccessibilityService")
                and name.endswith(".class")}


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--source", required=True, type=Path)
    p.add_argument("--final-jar", required=True, type=Path)
    p.add_argument("--output", required=True, type=Path)
    p.add_argument("--fixture", type=Path, default=Path("/home/qq/hepta-razr-20261207-6a4173/task155-originals/fd61e4bd876244b79600c711dd96df94-r1/exact-task-originals/files/control-tasks/fd61e4bd876244b79600c711dd96df94"))
    args = p.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    here = Path(__file__).resolve().parent
    production = args.source / "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
    qualification = json.loads((here / "QUALIFICATION.json").read_text())
    edits = json.loads((here / "REPLACEMENTS.json").read_text())
    tool = Path("/home/qq/hepta-razr-941a-20261205")
    java = tool / "toolchains-audit-r1/jdk-17.0.21+9/bin"
    d = tool / "candidate149-integrated-r1"
    deps = [tool / "toolchains-audit-r1/json-20240303.jar",
            tool / "toolchain-android-r1/platform-api36/android-36/android.jar", d / "compile-only-window-infos.jar"]
    deps.extend(d / "ocr-java" / name for name in ["ppocr6-sync-engine.jar", "opencv453-ocr.jar",
                "onnxruntime-android-1.21.1.jar", "kotlin-stdlib-2.1.0.jar", "annotations-23.0.0.jar"])
    report = {"schema": "hepta.queued-admission-diagnostic.qualification.v1", "passed": False,
              "source_head": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=args.source, text=True).strip(),
              "source": ref(production), "final_jar": ref(args.final_jar), "qualification": ref(here / "QUALIFICATION.json"),
              "runner": ref(Path(__file__).resolve()), "phone_actions": 0, "stages": [],
              "actual_phone_specific_throw_proven": False}
    try:
        current = production.read_text()
        assert sha(production.read_bytes()) == qualification["service_sha256"], "reviewed diagnostic source differs"
        baseline = current
        for edit in reversed(edits["replacements"]):
            assert baseline.count(edit["new"]) == 1, edit["label"]
            baseline = baseline.replace(edit["new"], edit["old"])
        assert sha(baseline.encode()) == edits["base_sha256"], "non-reviewed production change"
        assert current.count(edits["admission_diagnostic"]) == 1, "reviewed admission body differs"
        stripped = "\n".join(line for line in edits["admission_diagnostic"].split("\n")
                              if "request.postEffectAdmissionPhase=" not in line)
        assert stripped == edits["admission_original"], "original predicates/order/CAS/deadlines changed"
        phases = [line.strip() for line in edits["admission_diagnostic"].splitlines()
                  if "request.postEffectAdmissionPhase=" in line]
        assert len(phases) == 8, "diagnostic stage scope changed"
        assert class_family(args.final_jar) == qualification["candidate_service_class_family"], "actual final-JAR service family differs from reviewed compiled source"
        report["source_scope"] = {"whole_service_reverse_reviewed_edits_matches_167": True,
                                  "all_original_admission_bytes_after_phase_stripping_equal": True,
                                  "diagnostic_stage_assignments": phases,
                                  "candidate_service_class_family_sha256": sha(json.dumps(class_family(args.final_jar), sort_keys=True).encode())}
        result_path = args.fixture / "result.json"
        retry_path = args.fixture / "native-post-effect-observation-read-retry-01.json"
        assert ref(result_path)["sha256"] == "f18cb884ff5a9f172cb97673fd81a5d9ac0c55a1fd1556b44f765fbce9525a95", "actual fd61 result changed"
        assert ref(retry_path)["sha256"] == "7126c74f0ea8e50db99871b73e0b3729ece98dd3f389bacd37fbcdb65d9b21e5", "actual retry original changed"
        report["fixture_originals"] = [ref(result_path), ref(retry_path)]
        sources = [here / "QueuedAdmissionActual.java", here / "android/os/SystemClock.java", here / "android/os/Handler.java"]
        report["test_sources"] = [ref(f) for f in sources]
        report["dependencies"] = [ref(f) for f in deps]
        classes = args.output / "classes"
        temporary = args.output / "tmp"
        classes.mkdir()
        temporary.mkdir()
        classpath = os.pathsep.join(map(str, [args.final_jar] + deps))
        stages = [("javac", [str(java / "javac"), "--release", "8", "-proc:none", "-implicit:none", "-sourcepath", "",
                             "-encoding", "UTF-8", "-classpath", classpath, "-d", str(classes)] + list(map(str, sources))),
                  ("actual_final_jar", [str(java / "java"), "-Xmx768m", "-Djava.io.tmpdir=" + str(temporary),
                                        "-classpath", str(classes) + os.pathsep + classpath,
                                        "org.trillionnium.hepta.local.QueuedAdmissionActual", str(result_path), str(retry_path)])]
        for name, argv in stages:
            start = time.monotonic()
            done = subprocess.run(argv, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=180)
            (args.output / (name + ".stdout")).write_bytes(done.stdout)
            (args.output / (name + ".stderr")).write_bytes(done.stderr)
            report["stages"].append({"name": name, "argv": argv, "exit_code": done.returncode,
                                     "elapsed_seconds": time.monotonic() - start})
            assert done.returncode == 0, name + ": " + done.stderr.decode(errors="replace")[-5000:]
            if name == "actual_final_jar":
                report["java_result"] = json.loads(done.stdout)
                assert report["java_result"]["passed"] is True
        assert ref(production) == report["source"], "source changed while testing"
        assert ref(args.final_jar) == report["final_jar"], "final JAR changed while testing"
        report["passed"] = True
    except BaseException as error:
        report["error"] = repr(error)
    (args.output / "RESULT.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    print(json.dumps({"passed": report["passed"], "error": report.get("error"),
                      "java_result": report.get("java_result"), "result": ref(args.output / "RESULT.json")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
