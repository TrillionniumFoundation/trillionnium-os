#!/usr/bin/env python3
"""Replay actual Mobi Control/terminal code using real host pipe/thread lifecycles."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess

HERE = Path(__file__).resolve().parent
NAMES = ["normal-close-eof-race", "close-before-actual-eof", "same-read-tail-after-close",
         "next-read-tail-after-close", "partial-frame-at-eof", "eof-without-close",
         "duplicate-close", "close-without-eof-original-deadline", "cancel-in-flight-request",
         "close-in-flight-request", "close-before-ready", "journal-fsync-failure",
         "journal-close-failure", "two-distinct-requests-then-close", "request-replay-rejected",
         "cancel-does-not-require-eof"]


def pin(path):
    data = path.read_bytes()
    return {"path": str(path), "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--cxx", default=shutil.which("c++"))
    args = parser.parse_args()
    out = args.out.resolve()
    if not args.cxx or out.exists() or out == HERE or HERE in out.parents:
        raise ValueError("compiler and new output outside source required")
    out.mkdir(parents=True, mode=0o700)
    inputs = [HERE / name for name in ("mobi-worker.cpp", "worker-protocol.h", "controller-runtime.h",
              "controller-contract.h", "tests/control-lifecycle-fixture.cpp", "test_control_lifecycle512.py",
              "HOST-VENDOR.json", "vendor/nlohmann/json.hpp", "vendor/nlohmann/json_fwd.hpp")]
    before = [pin(path) for path in inputs]
    receipt = {"schema": "hepta.mobi047.prefill512.control-lifecycle-host-run.v1", "passed": False,
               "source_inputs": before, "phone_operations": 0, "model_or_accelerator_execution": False,
               "commands": []}

    def run(name, argv, expected=0):
        result = subprocess.run(list(map(str, argv)), capture_output=True, timeout=60)
        stdout, stderr = out / (name + ".stdout"), out / (name + ".stderr")
        stdout.write_bytes(result.stdout)
        stderr.write_bytes(result.stderr)
        receipt["commands"].append({"name": name, "argv": list(map(str, argv)),
                                    "returncode": result.returncode, "expected_returncode": expected,
                                    "stdout": pin(stdout), "stderr": pin(stderr)})
        if result.returncode != expected:
            raise RuntimeError(name + " failed: " + result.stderr.decode("utf-8", "replace")[-5000:])
        return result.stdout

    try:
        vendor = json.loads((HERE / "HOST-VENDOR.json").read_text())
        for row in vendor["files"]:
            actual = pin(HERE / row["path"])
            if actual["bytes"] != row["bytes"] or actual["sha256"] != row["sha256"]:
                raise ValueError("pinned actual JSON header differs")
        source = (HERE / "mobi-worker.cpp").read_text()
        class_start, class_end = "class Control {\n", "\nvoid pin_files(Session & s, Control & control) {"
        classify_start = "        control.await_input_close();\n"
        classify_end = "    } catch (const std::exception & failure) {\n"
        seal_start = "    control.bind(nullptr); runtime.reset();\n"
        seal_end = "    Json terminal = s.identity(); terminal[\"schema\"] = \"hepta.mobi047.prefill512.checkpoint0.task-terminal.v1\";\n"
        for marker in (class_start, class_end, classify_start, classify_end, seal_start, seal_end):
            if source.count(marker) != 1:
                raise ValueError("unique production extraction boundary required: " + marker)
        parts = {"@CONTROL@": source[source.index(class_start):source.index(class_end)],
                 "@CLASSIFY@": source[source.index(classify_start):source.index(classify_end)],
                 "@SEAL@": source[source.index(seal_start):source.index(seal_end)]}
        template = (HERE / "tests/control-lifecycle-fixture.cpp").read_text()
        for marker, value in parts.items():
            if template.count(marker) != 1:
                raise ValueError("fixture extraction marker differs")
            template = template.replace(marker, value)
        generated = out / "control-lifecycle.cpp"
        generated.write_text(template)
        receipt["extraction"] = {"verbatim_parts": parts, "generated_fixture": pin(generated)}
        executable = out / "control-lifecycle-test"
        flags = [args.cxx, "-std=c++17", "-O2", "-Wall", "-Wextra", "-Werror", "-pedantic", "-pthread",
                 "-I" + str(HERE), "-isystem" + str(HERE / "vendor")]
        run("compile", flags + [generated, "-o", executable])
        sessions = out / "sessions"
        sessions.mkdir(mode=0o700)
        value = json.loads(run("execute", [executable, sessions]))
        if value.get("passed") is not True or value.get("cases") != 16 or value.get("executions") != 47 \
                or value.get("normal_close_eof_race_repetitions") != 32 \
                or type(value.get("assertions")) is not int or value["assertions"] < 256 \
                or value.get("actual_control_class_executed") is not True \
                or value.get("actual_classification_and_seal_executed") is not True \
                or value.get("real_pipe_and_thread") is not True:
            raise ValueError("actual control lifecycle result incomplete")
        rows = value["results"]
        if len(rows) != 47 or any(row.get("passed") is not True for row in rows) \
                or sorted(set(row["name"] for row in rows)) != sorted(NAMES) \
                or sum(row["name"] == NAMES[0] for row in rows) != 32 \
                or [row["ordinal"] for row in rows] != list(range(1, 48)):
            raise ValueError("exact pipe/EOF/fault cases missing or duplicated")
        receipt["result"] = value
        receipt["case_names_sha256"] = hashlib.sha256(("\n".join(NAMES) + "\n").encode()).hexdigest()
        receipt["journals"] = [pin(path) for path in sorted(sessions.glob("*/memory.ndjson"))]
        if len(receipt["journals"]) != 47:
            raise ValueError("per-execution actual journals missing")
        receipt["source_files_unchanged"] = before == [pin(path) for path in inputs]
        if not receipt["source_files_unchanged"]:
            raise ValueError("production or test source changed during execution")
        receipt["passed"] = True
    except Exception as error:
        receipt["error"] = str(error)
    finally:
        (out / "RESULT.json").write_text(json.dumps(receipt, indent=2) + "\n")
        print(json.dumps({"passed": receipt["passed"], "cases": receipt.get("result", {}).get("cases"),
                          "assertions": receipt.get("result", {}).get("assertions"), "error": receipt.get("error")}))
    return 0 if receipt["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
