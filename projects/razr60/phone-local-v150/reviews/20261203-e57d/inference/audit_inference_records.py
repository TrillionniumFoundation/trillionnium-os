#!/usr/bin/env python3
"""Summarize actual inference records without exposing device screen contents."""
import hashlib
import json
from pathlib import Path
import re
import sys


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def summarize(directory):
    path = directory / "HOST-RESULT.json"
    host = json.loads(path.read_text())
    native = host.get("native_result") or {}
    observer = host.get("observer") or {}
    raw = directory / "raw-text.txt"
    logs = directory / "stderr.log"
    lines = logs.read_bytes().decode("utf-8", "replace").splitlines() if logs.exists() else []
    evidence = []
    for line in lines:
        line = re.sub(r"\x1b\[[0-9;]*m", "", line)
        if re.search(r"ggml_opencl: device|offloaded \d+/\d+|model buffer size|compute buffer size|KV buffer size|new session|hwinfo|failed to open session|CANNOT LINK EXECUTABLE", line):
            # SDK log prefixes are useful; private installation paths are not.
            line = re.sub(r"/data/app/[^\s\"]+", "<installed-native-path>", line)
            evidence.append(line)
    record = {
        "request_id": host["request_id"],
        "installed_version": host.get("installed_version"),
        "installed_apk_sha256": host.get("installed_apk_sha256"),
        "native_runner_sha256": host.get("native_runner_sha256"),
        "host_record_sha256": sha(path),
        "model_profile": native.get("model_profile"),
        "model_sha256_verified": native.get("model_sha256_verified"),
        "model_bytes_verified": native.get("model_bytes_verified"),
        "compute_requested": native.get("compute_requested"),
        "device_resolved": native.get("device_resolved"),
        "automatic_cpu_fallback": native.get("automatic_cpu_fallback"),
        "generation_complete": native.get("generation_complete", False),
        "sdk_rc": native.get("sdk_rc"),
        "error": native.get("error", host.get("error")),
        "driver_loader_profile": host.get("driver_loader_profile"),
        "native_observed_wall_seconds_monotonic": host.get("native_observed_wall_seconds_monotonic"),
        "phase_timing": native.get("phase_timing"),
        "profile": native.get("profile"),
        "native_shell_exit_code": host.get("native_shell_exit_code"),
        "observer": observer,
        "application_state_unchanged": host.get("application_state_unchanged"),
        "package_paths_unchanged": host.get("package_paths_unchanged"),
        "actions_dispatched": host.get("actions_dispatched"),
        "synthetic_ui": host.get("synthetic_ui"),
        "app_task_success_claimed": host.get("app_task_success_claimed"),
        "backend_log_evidence": evidence,
        "artifact_sha256": {name: sha(directory / name) for name in
            ("native-result.json", "raw-text.txt", "observer.json", "resources.tsv", "stderr.log")
            if (directory / name).exists()},
    }
    if raw.exists():
        text = raw.read_text()
        record["raw_text"] = text
        record["raw_text_hash_matches_native"] = sha(raw) == native.get("raw_text_sha256")
    return record


if __name__ == "__main__":
    root = Path(sys.argv[1])
    ids = sys.argv[2:]
    if any(not re.fullmatch(r"[0-9a-f]{32}", request_id) for request_id in ids):
        raise SystemExit("Invalid request identifier")
    print(json.dumps({"schema": "hepta.independent-inference-audit.v1",
        "phone_business_qualified": False,
        "all_app_tests_completed": False,
        "records": [summarize(root / request_id) for request_id in ids]},
        ensure_ascii=True, indent=2))
