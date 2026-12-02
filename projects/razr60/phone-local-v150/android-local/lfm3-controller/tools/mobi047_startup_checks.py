"""Mandatory host gates for linked Mobi backends and startup terminal retention."""
import hashlib
import json
from pathlib import Path
import sys


def need(value, message):
    if not value:
        raise RuntimeError("Mobi startup gate: " + message)


def read_ref(row, directory):
    path = Path(row["path"])
    need(path.is_absolute() and path.resolve(strict=True) == path and directory in path.parents,
         "artifact leaves its fixed directory")
    raw = path.read_bytes()
    need(type(row["bytes"]) is int and row["bytes"] == len(raw)
         and row["sha256"] == hashlib.sha256(raw).hexdigest(), "artifact identity differs")
    return raw


def run_checks(root, out, run, report, java_home, json_jar):
    root, out, json_jar = Path(root), Path(out), Path(json_jar).resolve(strict=True)
    before = {r["path"]: r["sha256"] for r in report["source_inputs"]}
    specs = [
        ("mobi047-linked-backends", root / "tests/mobi047-linked-backends/test_linked_backends.py",
         ["--candidate", root / "native/runtime-candidates/mobi047/controller-runtime.cpp",
          "--legacy-block", root / "tests/mobi047-linked-backends/legacy-backend-admission.inc",
          "--output", out / "mobi047-linked-backends"]),
        ("mobi047-startup-terminal", root / "tests/mobi047-startup-terminal/run_host.py",
         ["--source", root, "--output", out / "mobi047-startup-terminal",
          "--java-home", java_home, "--json-jar", json_jar])]
    proofs = {}
    for name, script, arguments in specs:
        directory = out / name
        run(name, [sys.executable, "-B", script, *arguments])
        raw = (directory / "RESULT.json").read_bytes()
        proof = json.loads(raw)
        if name == "mobi047-linked-backends":
            need(proof.get("schema") == "hepta.mobi047.linked-backends-host.v1"
                 and proof.get("passed") is True and proof.get("source_files_unchanged") is True
                 and proof.get("phone_operations") == 0 and proof.get("model_or_accelerator_execution") is False
                 and proof.get("synthetic_ggml_io") is True and proof.get("whole_parent_inverse_equal") is True,
                 "linked backend gate scope differs")
            result = proof.get("result", {})
            need(result.get("passed") is True and result.get("cases") == 18 and result.get("assertions") == 37,
                 "linked backend real source cases differ")
            command_names = ["compile", "actual-admission"]
            count, assertions = 18, 37
            expected_source_count = 8
            read_ref(proof["generated_unit"], directory)
        else:
            need(proof.get("schema") == "hepta.mobi047.startup-terminal-host.v1"
                 and proof.get("all_pass") is True and proof.get("source_files_unchanged") is True
                 and proof.get("phone_operations") == 0 and proof.get("android_runtime") is False
                 and proof.get("native_process_launched") is False and proof.get("native_inference") is False
                 and proof.get("strict_release8") is True
                 and proof.get("actual_ipc_class_compiled_and_executed") is True,
                 "startup gate scope differs")
            result = proof.get("startup_cases", {})
            need(result == {"passed": True, "cases": 16, "assertions": 86, "phone_operations": 0,
                            "actual_native_bytes_replayed": False, "process_io_synthetic": True,
                            "startup_failure_remains_failure": True},
                 "actual failed terminal replay contract differs")
            adapter = json.loads(read_ref(proof["original_adapter_receipt"], directory))
            need(adapter == proof.get("original_adapter_cases") and adapter.get("all_pass") is True
                 and len(adapter.get("cases", [])) == 12 and adapter.get("assertions") == 44
                 and all(case.get("passed") is True for case in adapter["cases"])
                 and adapter.get("phone_operations") == 0 and adapter.get("native_model_executed") is False
                 and adapter.get("native_process_launched") is False
                 and adapter.get("kernel_generation_absence_proven") is False,
                 "original adapter lifecycle cases differ")
            command_names = ["compile", "startup-terminal", "historical256-startup-terminal", "original-adapter-lifecycle"]
            count, assertions = 16, 86
            expected_source_count = 63
        records = proof.get("records")
        need(type(records) is list and [r.get("name") for r in records] == command_names,
             "actual compiler and executable command order differs")
        for row in records:
            need(type(row.get("returncode")) is int and row["returncode"] == 0, "host command failed")
            for stream in ("stdout", "stderr"):
                read_ref(row[stream], directory)
        executed = json.loads(read_ref(records[1]["stdout"], directory))
        need(executed == result, "result differs from actual executable stdout")
        if name == "mobi047-startup-terminal":
            historical=proof.get("historical256_startup_cases")
            need(historical==dict(result,actual_native_bytes_replayed=True)
                 and json.loads(read_ref(records[2]["stdout"],directory))==historical,
                 "original256 actual failed terminal replay must remain separate and unchanged")
            provenance=proof.get("historical_startup_provenance",{})
            need(provenance.get("original256_parser_whole_inverse") is True
                 and provenance.get("historical_raw_vectors_unchanged") is True
                 and provenance.get("historical_process_io_synthetic") is True
                 and provenance.get("current512_raw_vectors_synthetic") is True
                 and type(provenance.get("current_context_checkpoints")) is int
                 and provenance["current_context_checkpoints"] == 0
                 and provenance.get("original256_contract_sha256")=="1d40d3d9cd2e14d19867694116325fcd244b04bef35f342ebfc3e82de27677f7"
                 and provenance.get("original_captured_control_sha256")=="6ccd1e03352cfdc0f8fdd0ffed90758a005c23a5a61a2b6732f09c754c3ccd23"
                 and provenance.get("original_captured_receipt_sha256")=="4ab7ed2be99f65f5dd12847dac854ad3de90b56b2f46627233cbcfa32bb84171",
                 "historical raw receipt or exact original parser provenance differs")
        inputs = proof.get("source_inputs")
        need(type(inputs) is list and len(inputs) == expected_source_count
             and len({r["path"] for r in inputs}) == expected_source_count, "complete source membership differs")
        root_count = 0
        for row in inputs:
            path = Path(row["path"])
            if root in path.parents:
                read_ref(row, root)
                need(before.get(str(path.relative_to(root))) == row["sha256"],
                     "actual production/fixture source missing from outer complete source map")
                root_count += 1
            elif directory in path.parents:
                read_ref(row, directory)
            else:
                need(path == json_jar and row["bytes"] == 78332 and
                     row["sha256"] == "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed",
                     "external source is not the existing pinned JSON dependency")
                need(hashlib.sha256(path.read_bytes()).hexdigest() == row["sha256"], "JSON dependency changed")
        need(root_count == (8 if name == "mobi047-linked-backends" else 37),
             "production/fixture source closure differs")
        proofs[name] = {"path": str((directory / "RESULT.json").relative_to(out)), "bytes": len(raw),
                        "sha256": hashlib.sha256(raw).hexdigest(), "cases": count, "assertions": assertions,
                        "phone_operations": 0, "model_or_accelerator_execution": False}
    report["mobi047_startup_gates"] = proofs
