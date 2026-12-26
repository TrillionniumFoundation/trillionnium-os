#!/usr/bin/env python3
"""Run historical-note contracts against the complete built successor JAR."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import time


def need(ok, message):
    if not ok:
        raise ValueError(message)


def pin(path):
    raw = Path(path).read_bytes()
    return {"bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def load(path):
    return json.loads(Path(path).read_bytes())


def dump(path, value):
    with Path(path).open("x", encoding="utf-8") as stream:
        json.dump(value, stream, ensure_ascii=False, sort_keys=True, indent=2)
        stream.write("\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--build-result", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    inputs = load(root / "EXTERNAL-INPUTS.json")
    config = load(args.config)
    build_result = load(args.build_result)
    jar = args.build_result.resolve(strict=True).parent / "compiled-app.jar"
    need(build_result["passed"] is True and build_result["version_code"] == inputs["version_code"]
         and build_result["source_scope"]["source_verified"] is True
         and pin(jar) == build_result["compiled_app"], "complete successor build required")
    for name in ("java", "javac"):
        need(pin(config["tools"][name]) == inputs["tools"][name], "JDK identity changed")
    for name in inputs["compiler_order"]:
        need(pin(config["compiler_dependencies"][name]) == inputs["compiler_dependencies"][name],
             "dependency changed: " + name)
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents,
         "fresh external test output required")
    out.mkdir(parents=True, mode=0o700)
    classes = out / "test-classes"
    classes.mkdir()
    empty = out / "empty-source"
    empty.mkdir()
    harness = Path(__file__).resolve().with_name("MotoNoteHistoryHost.java")
    classpath = ":".join([str(jar)] + [config["compiler_dependencies"][name]
                                     for name in inputs["compiler_order"]])
    report = {"schema": "hepta.moto-history.full-jar-qualification.v1", "passed": False,
        "version_code": inputs["version_code"], "production_jar": pin(jar),
        "build_result": pin(args.build_result), "harness": pin(harness),
        "production_overlay": False, "production_stubs": False,
        "phone_operations": 0, "model_executions": 0, "ui_device_execution": False, "commands": []}

    def run(name, argv):
        dump(out / (name + ".ARGV.json"), argv)
        began = time.monotonic()
        result = subprocess.run(argv, stdin=subprocess.DEVNULL, capture_output=True,
                                timeout=120, check=False)
        for suffix, raw in (("stdout", result.stdout), ("stderr", result.stderr)):
            (out / (name + "." + suffix)).write_bytes(raw)
        report["commands"].append({"name": name, "exit_code": result.returncode,
            "seconds": time.monotonic() - began, "stdout": pin(out / (name + ".stdout")),
            "stderr": pin(out / (name + ".stderr"))})
        need(result.returncode == 0, name + " failed; inspect original stderr")

    try:
        run("javac", [config["tools"]["javac"], "--release", "8", "-proc:none", "-implicit:none",
            "-sourcepath", str(empty), "-encoding", "UTF-8", "-classpath", classpath,
            "-d", str(classes), str(harness)])
        generated = list(classes.rglob("*.class"))
        need(generated and all(path.relative_to(classes).as_posix().startswith(
            "org/trillionnium/hepta/local/MotoNoteHistoryHost") for path in generated),
            "only authored test harness may be compiled")
        run("java", [config["tools"]["java"], "-cp", str(classes) + ":" + classpath,
            "org.trillionnium.hepta.local.MotoNoteHistoryHost", str(jar), str(out / "CASES.json")])
        cases = load(out / "CASES.json")
        need(cases["passed"] is True and cases["case_count"] >= 40
             and cases["all_production_classes_from_complete_jar"] is True
             and cases["phone_operations"] == 0, "complete-JAR contract result missing")
        report.update(passed=True, case_count=cases["case_count"], checks=cases["checks"],
                      cases=pin(out / "CASES.json"))
    except Exception as error:
        report["error"] = type(error).__name__ + ": " + str(error)
    dump(out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(out / "RESULT.json"),
                      "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
