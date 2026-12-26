#!/usr/bin/env python3
"""Run authored public Main-VD cases against a complete, pinned 633 production JAR."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess


def need(value, message):
    if not value:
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
    parser.add_argument("--source-root", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--build-result", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    root = args.source_root.resolve(strict=True)
    lock = load(root / "EXTERNAL-INPUTS.json")
    config = load(args.config)
    built = load(args.build_result)
    output_path = args.build_result.resolve(strict=True).parent / "BUILD-OUTPUT-PINS.json"
    outputs = load(output_path)
    jar = output_path.parent / "compiled-app.jar"
    need(built["schema"] == "hepta.successor-initial-build.v1" and built["passed"] is True
         and built["version_code"] == outputs["version_code"] == lock["version_code"] == 633
         and built["source_scope"]["source_verified"] is True
         and pin(output_path) == built["output_pins"]
         and pin(jar) == built["compiled_app"] == outputs["compiled_app"],
         "complete actual 633 build required")
    need(outputs["source_manifest"] == lock["source_manifest"] == pin(root / "PUBLIC-SOURCE-MANIFEST.json")
         and outputs["source_manifest"]["sha256"] == "809ce2bc64d841101320912bb634a180e4b7feb3e6dffaf8b5da2ce6b987c7da",
         "final r2 production source required")
    for name in ("java", "javac"):
        need(pin(config["tools"][name]) == lock["tools"][name], "pinned JDK differs")
    for name in lock["compiler_order"]:
        need(pin(config["compiler_dependencies"][name]) == lock["compiler_dependencies"][name],
             "pinned dependency differs: " + name)
    harness = Path(__file__).resolve().with_name("MainVdOmittedVisibleHost.java")
    refs = [args.config, args.build_result, output_path, jar, harness, Path(__file__).resolve(),
            root / "EXTERNAL-INPUTS.json", root / "PUBLIC-SOURCE-MANIFEST.json"]
    refs += [Path(config["tools"][name]) for name in ("java", "javac")]
    refs += [Path(config["compiler_dependencies"][name]) for name in lock["compiler_order"]]
    original = {str(path.resolve(strict=True)): pin(path) for path in refs}
    out = args.out.absolute()
    need(not out.exists() and root not in out.parents and out not in root.parents,
         "fresh output outside source required")
    out.mkdir(parents=True, mode=0o700)
    classes, empty = out / "test-classes", out / "empty-source"
    classes.mkdir()
    empty.mkdir()
    dump(out / "INPUTS.json", original)
    classpath = os.pathsep.join([str(jar)] + [config["compiler_dependencies"][name]
                                            for name in lock["compiler_order"]])
    report = {"schema": "hepta633.public-main-vd-full-jar.v1", "passed": False,
              "production_jar": pin(jar), "build_result": pin(args.build_result),
              "synthetic_inputs_only": True, "device_replay": False,
              "production_overlay": False, "production_stubs": False,
              "phone_operations": 0, "model_executions": 0, "commands": []}
    env = dict(os.environ)
    for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
                "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH"):
        env.pop(key, None)

    def run(name, argv):
        dump(out / (name + ".ARGV.json"), argv)
        proc = subprocess.run(argv, stdin=subprocess.DEVNULL, capture_output=True,
                              timeout=120, env=env)
        for suffix, raw in (("stdout", proc.stdout), ("stderr", proc.stderr)):
            (out / (name + "." + suffix)).write_bytes(raw)
        report["commands"].append({"name": name, "exit_code": proc.returncode,
            "argv": pin(out / (name + ".ARGV.json")), "stdout": pin(out / (name + ".stdout")),
            "stderr": pin(out / (name + ".stderr"))})
        need(proc.returncode == 0, name + " failed; inspect original stderr")

    try:
        run("javac", [config["tools"]["javac"], "--release", "8", "-proc:none", "-implicit:none",
            "-sourcepath", str(empty), "-encoding", "UTF-8", "-cp", classpath,
            "-d", str(classes), str(harness)])
        generated = list(classes.rglob("*.class"))
        need(generated and all(path.relative_to(classes).as_posix().startswith(
             "org/trillionnium/hepta/background/MainVdOmittedVisibleHost") for path in generated),
             "only the authored harness may be compiled")
        run("java", [config["tools"]["java"], "-cp", str(classes) + os.pathsep + classpath,
            "org.trillionnium.hepta.background.MainVdOmittedVisibleHost", str(jar), str(out / "CASES.json")])
        cases = load(out / "CASES.json")
        need(cases["passed"] is True and cases["case_count"] == 18
             and cases["synthetic_inputs_only"] is True and cases["device_replay"] is False
             and cases["production_overlay"] is False and cases["production_stubs"] is False,
             "complete public synthetic result missing")
        need(all(pin(path) == row for path, row in original.items()), "test input changed")
        report.update(passed=True, case_count=cases["case_count"], checks=cases["checks"],
                      cases=pin(out / "CASES.json"), source_inputs_unchanged=True)
    except Exception as error:
        report["error"] = type(error).__name__ + ": " + str(error)
    dump(out / "RESULT.json", report)
    print(json.dumps({"passed": report["passed"], "result": str(out / "RESULT.json"),
                      "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
