"""Canonical complete-layer prefill capacity and actual Java READY gate."""
import hashlib
import json
from pathlib import Path
import sys

from mobi047_startup_checks import need, read_ref

CAPACITY_NAMES = [
    "observed_parent_two_device_slots", "candidate_two_device_full_layer_banks",
    "observed_packed_parent_bytes", "candidate_packed_bank_bytes", "packed_bank_delta_exact_288_mib",
    "resident_layout_parent_412_5_mib", "resident_layout_candidate_660_mib", "phase_reuse_max_not_sum",
    "disabled_decode_still_complete_bank", "batch_ubatch_fixed_pair", "all_forty_decode_windows_remain_bounded",
    "old_eight_rows_fit_64", "old_bank_cannot_hold_wide_worst_union", "bank_255_refuses_full_union",
    "tail_one", "tail_eight", "width_32", "width_128", "width_256", "width_512", "trained_top_eight_unchanged"]


def run_checks(root, out, run, report, java_home, json_jar):
    root, out, json_jar = Path(root), Path(out), Path(json_jar).resolve(strict=True)
    directory = out / "mobi047-wide-prefill"
    run("mobi047-wide-prefill", [sys.executable, "-B", root / "tests/mobi047-prefill-profile/run_host.py",
        "--source", root, "--output", directory, "--java-home", java_home, "--json-jar", json_jar])
    raw = (directory / "RESULT.json").read_bytes()
    proof = json.loads(raw)
    need(proof.get("schema") == "hepta.mobi047.wide-prefill-host.v1" and proof.get("passed") is True
         and proof.get("source_files_unchanged") is True and proof.get("whole_parent_inverse_equal") is True
         and proof.get("strict_release8") is True and proof.get("actual_java_ready_contract_executed") is True
         and proof.get("actual_upstream_allocation_expression_executed") is True
         and proof.get("phone_operations") == 0 and proof.get("model_or_accelerator_execution") is False
         and proof.get("throughput_improvement_measured") is False
         and proof.get("current_wide_profile_device_memory_measured") is False,
         "prefill source/host-only scope differs")
    need(proof.get("parameters") == {"moe_slot_bank": 256, "n_batch": 512, "n_ubatch": 512}
         and proof.get("trained_top_k") == 8 and proof.get("decode_window") == 8
         and proof.get("context_tokens") == 8192 and proof.get("admission_available_bytes") == 5368709120
         and proof.get("runtime_available_bytes") == 1610612736
         and proof.get("bank_delta_bytes") == 301989888 and proof.get("java_protocol_assertions") == 129
         and proof.get("bank_delta_comparison") == "historical64_to256_bank_not512_microbatch"
         and proof.get("packed_bank_delta_bytes_vs_current256") == 0,
         "prefill capacity or unmodified budgets differ")
    capacity = proof.get("native_capacity")
    need(capacity == {"passed": True, "cases": 21, "assertions": 21, "case_names": CAPACITY_NAMES},
         "actual complete fixed capacity cases differ")
    records = proof.get("records")
    need(type(records) is list and [r.get("name") for r in records] ==
         ["compile-capacity", "capacity", "compile-ready-contract", "actual-ready-contract"]
         and all(type(r.get("returncode")) is int and r["returncode"] == 0 for r in records),
         "prefill host compiler/execution order differs")
    for row in records:
        for stream in ("stdout", "stderr"):
            read_ref(row[stream], directory)
    need(json.loads(read_ref(records[1]["stdout"], directory)) == capacity,
         "capacity summary differs from actual stdout")
    need(read_ref(records[3]["stdout"], directory).decode("utf-8") ==
         "Mobi047ContractHostTest PASS 129 assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false\n",
         "complete original actual READY assertions differ")
    read_ref(proof["generated_capacity_unit"], directory)
    before = {r["path"]: r["sha256"] for r in report["source_inputs"]}
    inputs = proof.get("source_inputs")
    need(type(inputs) is list and len(inputs) == 64 and len({r["path"] for r in inputs}) == 64,
         "complete actual prefill input set differs")
    root_count, generated_count, external_count = 0, 0, 0
    for row in inputs:
        path = Path(row["path"])
        if root in path.parents:
            read_ref(row, root)
            need(before.get(str(path.relative_to(root))) == row["sha256"],
                 "prefill source/fixture absent from complete outer input map")
            root_count += 1
        elif directory in path.parents:
            read_ref(row, directory)
            generated_count += 1
        else:
            need(path == json_jar and row["bytes"] == 78332 and
                 row["sha256"] == "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
                 and hashlib.sha256(path.read_bytes()).hexdigest() == row["sha256"],
                 "external input is not existing fixed JSON dependency")
            external_count += 1
    need((root_count, generated_count, external_count) == (42, 21, 1),
         "actual Java/fixture/host source closure differs")
    report["mobi047_prefill_gate"] = {"path": str((directory / "RESULT.json").relative_to(out)),
        "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest(), "capacity_cases": 21,
        "java_protocol_assertions": 129, "bank_delta_bytes": 301989888,
        "bank_delta_comparison": "historical64_to256_bank_not512_microbatch",
        "packed_bank_delta_bytes_vs_current256": 0,
        "phone_operations": 0, "throughput_improvement_measured": False,
        "current_wide_profile_device_memory_measured": False}
