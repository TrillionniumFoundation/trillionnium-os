#!/usr/bin/env python3
"""Replay retained CMake assignment events and test scope/override refusal only."""
import argparse
import copy
import hashlib
import json
import os
from pathlib import Path
import shlex
import sys
import types

OLD = (33185, "18af7d2e026a07be6d11e00b933b1ea28e5e969e8a16d65e3926d79675844b2a")
INSPECTION = (9473, "5320e1abad52662102fe12b0c85327dd4b692cdd2eab9fa4b725392daa3c8c19")


def need(ok, message):
    if not ok:
        raise RuntimeError(message)


def ref(path, raw):
    return {"path": str(path), "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def load(path, name, pin=None):
    raw = path.read_bytes()
    if pin:
        need((len(raw), hashlib.sha256(raw).hexdigest()) == pin, "Fixed retained input differs")
    module = types.ModuleType(name)
    module.__file__ = str(path)
    exec(compile(raw, str(path), "exec"), module.__dict__)
    return module, ref(path, raw)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    for name in ("original-builder", "inspection", "output"):
        ap.add_argument("--" + name, type=Path, required=True)
    args = ap.parse_args()
    here = Path(__file__).resolve().parent
    old, old_pin = load(args.original_builder.resolve(strict=True), "hepta_original_xqf", OLD)
    candidate, candidate_pin = load(here / "build_cache85_pr122_v79.py", "hepta_successor_xqf")
    contract = candidate.load_contract()
    raw = args.inspection.read_bytes()
    need((len(raw), hashlib.sha256(raw).hexdigest()) == INSPECTION, "Original inspection receipt differs")
    inspection = json.loads(raw)
    events = [json.loads(row["raw_line"]) for row in inspection["events"]]
    need(len(events) == 7 and inspection["trace"]["sha256"] ==
         "0f2f61b40b649e6ddd1c149648c215022d789b17623078fc2b7dc2fb242c92b1",
         "Original full-trace identity or selected events differ")
    sdk_file, toolchain = Path(events[0]["file"]), Path(events[2]["file"])
    need(inspection["compile_database"]["entries"] == 37 and
         inspection["compile_XQF_groups"][0]["tokens"] == ["-mllvm", "-enable-xqf-gen=true"] and
         len(inspection["compile_XQF_groups"]) == 1 and
         len(set(inspection["compile_XQF_groups"][0]["units"])) == 37, "Observed 37-command summary differs")
    output = args.output.resolve()
    need(args.output.is_absolute() and not output.exists(), "New test output required")
    output.mkdir(mode=0o700)
    report = {"schema": "hepta.pr122.v79.xqf-scope-targeted-replay.v1", "passed": False,
              "original_builder": old_pin, "candidate_builder": candidate_pin,
              "inspection": ref(args.inspection, raw), "cases": [],
              "replay_scope": "All seven set(XQF_ARGS/PIC_SHARED_LD_FLAGS) events extracted from the original SHA-verified full trace; other trace commands are not replayed here",
              "native_compiler_invocations": 0, "cmake_invocations": 0, "simulator_invocations": 0,
              "phone_operations": 0, "actual_build_success_claimed": False}

    def render(rows):
        return "\n".join(json.dumps(row, sort_keys=True) for row in rows)

    def parse(rows):
        return candidate.parse_xqf_trace(render(rows), sdk_file, toolchain, contract)

    def check(name, fn, refusal=False, message=None):
        try:
            value = fn()
            passed = not refusal
            row = {"case": name, "passed": passed}
            if passed and isinstance(value, dict):
                row["observed"] = value
        except RuntimeError as exc:
            row = {"case": name, "passed": refusal and (message is None or message in str(exc)),
                   "refusal": str(exc)}
        except BaseException as exc:
            row = {"case": name, "passed": False, "unexpected": type(exc).__name__ + ":" + str(exc)}
        report["cases"].append(row)

    check("original_parser_reproduces_actual_failure", lambda: old.parse_xqf_trace(render(events)),
          True, "Inconsistent XQF assignments")

    def positive():
        value = parse(events)
        need(value["tokens"] == ["-mllvm", "-enable-xqf-gen=true"] and
             value["patched_shared_link_assignments"] == 1 and
             [row["tokens"] for row in value["main_assignments"]] == [[], ["-mllvm", "-enable-xqf-gen=true"]] and
             len(value["nested_assignments_observed_not_used"]) == 4,
             "Main configuration and nested observations were not distinguished")
        return value

    check("actual_v79_main_with_two_nested_v68_checks", positive)

    def mutation(name, alter):
        def execute():
            rows = copy.deepcopy(events)
            alter(rows)
            return parse(rows)
        check(name, execute, True)

    mutation("missing_root_initialization", lambda rows: rows.pop(0))
    mutation("missing_root_v79_enable", lambda rows: rows.pop(1))
    mutation("root_false_enable", lambda rows: rows[1]["args"].__setitem__(1, "-mllvm -enable-xqf-gen=false"))
    mutation("root_order_reversed", lambda rows: rows.__setitem__(slice(0, 2), [rows[1], rows[0]]))
    mutation("nested_context_cannot_supply_main", lambda rows: rows.__delitem__(slice(0, 3)))
    mutation("root_link_wrong_architecture", lambda rows: rows[2]["args"].__setitem__(1, "-mcpu=v68 -mv68 -mhvx=v68 -mhmx"))
    mutation("root_link_missing_xqf", lambda rows: rows[2]["args"].__setitem__(3, ""))
    mutation("root_link_missing_lto", lambda rows: rows[2]["args"].remove("-flto"))
    mutation("root_link_duplicate_xqf", lambda rows: rows[2]["args"].append("-mllvm -enable-xqf-gen=true"))
    mutation("root_link_late_false_override", lambda rows: rows[2]["args"].append("-mllvm -enable-xqf-gen=false"))
    mutation("root_scope_metadata_missing", lambda rows: rows[0].pop("global_frame"))
    mutation("nested_scope_metadata_missing", lambda rows: rows[3].pop("global_frame"))
    mutation("root_source_origin_wrong", lambda rows: rows[1].__setitem__("file", "/different/hexagon_arch.cmake"))
    mutation("root_value_changed_after_link", lambda rows: rows.append(copy.deepcopy(rows[0])))
    mutation("root_parent_scope_mutation", lambda rows: rows[1]["args"].append("PARENT_SCOPE"))
    mutation("nested_parent_scope_propagation", lambda rows: rows[3]["args"].append("PARENT_SCOPE"))
    mutation("root_unset_refused", lambda rows: rows[1].__setitem__("cmd", "unset"))
    mutation("duplicate_main_link", lambda rows: rows.append(copy.deepcopy(rows[2])))
    mutation("nested_link_missing_lto_still_refused", lambda rows: rows[4]["args"].remove("-flto"))
    actual_link_tokens = shlex.split(" ".join(events[2]["args"][1:]))
    expected_xqf = ["-mllvm", "-enable-xqf-gen=true"]
    check("actual_generated_root_link_flags", lambda: candidate.required_codegen_flags(actual_link_tokens, contract, expected_xqf))
    check("separate_codegen_gate_rejects_duplicate_xqf", lambda: candidate.required_codegen_flags(actual_link_tokens + expected_xqf, contract, expected_xqf), True)
    check("separate_codegen_gate_rejects_false_override", lambda: candidate.required_codegen_flags(actual_link_tokens + ["-mllvm", "-enable-xqf-gen=false"], contract, expected_xqf), True)
    report["passed"] = all(row["passed"] for row in report["cases"])
    report["case_count"] = len(report["cases"])
    report["cases_passed"] = sum(row["passed"] for row in report["cases"])
    data = (json.dumps(report, sort_keys=True, indent=2) + "\n").encode()
    path = output / "RESULT.json"
    with path.open("xb") as out:
        out.write(data)
        out.flush()
        os.fsync(out.fileno())
    print(json.dumps({"passed": report["passed"], "cases": report["case_count"], "result": ref(path, data)}, sort_keys=True))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
