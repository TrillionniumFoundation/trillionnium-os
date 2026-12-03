#!/usr/bin/env python3
"""Run one local native inference without launching or controlling Android UI.

Input is an explicit JSON bundle over stdin. All writes are create-only in a new
host directory and the corresponding application cache directory. No application
configuration, task journal, retained lease, activity, or input is modified.
"""
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
import time


def digest(data):
    return hashlib.sha256(data).hexdigest()


def main():
    payload = json.load(sys.stdin)
    package = "org.trillionnium.hepta.local"
    serial = payload["serial"]
    request_id = payload["request_id"]
    assert re.fullmatch(r"[0-9a-f]{32}", request_id)
    assert re.fullmatch(r"[A-Za-z0-9_-]{8,64}", serial)
    root = Path(payload["host_output"])
    assert root.parent == Path("/home/qq/hepta-razr-inference-review-e57dd0181fd1-20261203")
    assert root.name == request_id
    root.parent.mkdir(mode=0o700, exist_ok=True)
    root.mkdir(mode=0o700, exist_ok=False)
    commands = []
    started = time.time()
    started_monotonic = time.monotonic()

    def save(name, data):
        assert "/" not in name and name not in (".", "..")
        with (root / name).open("xb") as handle:
            handle.write(data)

    def adb(arguments, *, data=None, timeout=15, required=True):
        argv = ["/usr/bin/adb", "-s", serial, *arguments]
        t = time.monotonic()
        result = subprocess.run(argv, input=data, capture_output=True, timeout=timeout)
        commands.append({"argv": argv, "elapsed_seconds": time.monotonic() - t,
                         "exit_code": result.returncode,
                         "stdout_sha256": digest(result.stdout),
                         "stderr_sha256": digest(result.stderr)})
        if required and result.returncode:
            raise RuntimeError("ADB command failed: " + repr(arguments) + ": " +
                               result.stderr.decode("utf-8", "replace")[:1000])
        return result

    def shell(arguments, **kwargs):
        return adb(["shell", shlex.join(arguments)], **kwargs)

    def runas(arguments, **kwargs):
        return shell(["run-as", package, *arguments], **kwargs)

    def snapshot(phase):
        result = {}
        for name, args in (
            ("activities", ["dumpsys", "activity", "activities"]),
            ("window_displays", ["dumpsys", "window", "displays"]),
            ("display", ["dumpsys", "display"]),
            ("meminfo", ["cat", "/proc/meminfo"]),
            ("processes", ["ps", "-A"]),
        ):
            raw = shell(args).stdout
            save(phase + "-" + name + ".txt", raw)
            result[name] = {"bytes": len(raw), "sha256": digest(raw)}
        state_names = ["files/model/runtime-config.json", "files/control-session.json",
                       "files/background-session.active.json"]
        raw = runas(["sha256sum", *state_names]).stdout
        save(phase + "-state-hashes.txt", raw)
        result["application_state_hashes"] = raw.decode("utf-8").splitlines()
        raw = shell(["pm", "path", package]).stdout
        result["package_paths"] = raw.decode("utf-8").splitlines()
        return result

    record = {"schema": "hepta.inference-only.host-run.v1", "request_id": request_id,
              "package": package, "actions_dispatched": 0,
              "synthetic_ui": True, "app_task_success_claimed": False,
              "host_output": str(root), "started_at_unix": started}
    try:
        package_paths = shell(["pm", "path", package]).stdout.decode().splitlines()
        assert len(package_paths) == 1 and package_paths[0].startswith("package:/data/app/")
        apk = package_paths[0].removeprefix("package:")
        native_dir = str(Path(apk).parent / "lib" / "arm64")
        package_dump = shell(["dumpsys", "package", package]).stdout
        save("package-before.txt", package_dump)
        match = re.search(rb"versionCode=(\d+)\s", package_dump)
        assert match and int(match.group(1)) == payload["expected_version"]
        apk_hash = shell(["sha256sum", apk]).stdout.decode().split()[0]
        assert apk_hash == payload["expected_apk_sha256"], "installed APK changed"
        app_data = runas(["pwd"]).stdout.decode().strip()
        assert app_data == "/data/user/0/" + package
        runas(["test", "-x", native_dir + "/libhepta_local_runner.so"])
        native_hash = runas(["sha256sum", native_dir + "/libhepta_local_runner.so"]).stdout.decode().split()[0]
        assert native_hash == payload["expected_native_runner_sha256"], "installed native runner changed"
        runas(["timeout", "-k", "1", "1", "true"])
        record.update(installed_version=int(match.group(1)), installed_apk_sha256=apk_hash,
                      native_runner_sha256=native_hash, native_dir=native_dir)
        record["before"] = snapshot("before")
        cache_root = app_data + "/cache/inference-review-e57dd0181fd1-20261203"
        request_dir = cache_root + "/" + request_id
        runas(["sh", "-c", "umask 077; test -d " + shlex.quote(cache_root) +
               " || mkdir " + shlex.quote(cache_root)])
        runas(["mkdir", "-m", "700", request_dir])
        allowed = {"run_one.sh", "system.txt", "prompt.txt", "grammar.gbnf", "fixture.json"}
        if payload.get("curated_vendor_drivers"):
            allowed.add("prepare_curated_driver_copies.sh")
        assert set(payload["files"]) == allowed
        record["input_files"] = {}
        for name, value in payload["files"].items():
            data = value.encode("utf-8")
            target = request_dir + "/" + name
            command = "umask 077; set -C; cat > " + shlex.quote(target)
            runas(["sh", "-c", command], data=data)
            save(name, data)
            record["input_files"][name] = {"bytes": len(data), "sha256": digest(data)}
        record["phone_request_dir"] = request_dir
        record["curated_vendor_drivers"] = bool(payload.get("curated_vendor_drivers"))
        record["driver_loader_profile"] = payload.get("driver_loader_profile")
        # Check the current install again immediately before executing its library.
        assert shell(["sha256sum", apk]).stdout.decode().split()[0] == apk_hash
        model_path = app_data + "/files/model/" + payload["model_filename"]
        assert re.fullmatch(r"[A-Za-z0-9_.-]+\.gguf", payload["model_filename"])
        argv = ["timeout", "-k", "15", "145", "sh", request_dir + "/run_one.sh", native_dir, app_data, request_dir,
                payload["model_profile"], model_path, payload["compute"],
                str(payload["context"]), str(payload["rss_limit_kb"]),
                str(payload["min_available_kb"])]
        print(json.dumps({"stage": "native_process_start", "request_id": request_id,
                          "model_profile": payload["model_profile"],
                          "compute": payload["compute"]}), flush=True)
        native_started_monotonic = time.monotonic()
        result = runas(argv, timeout=180, required=False)
        record["native_observed_wall_seconds_monotonic"] = time.monotonic() - native_started_monotonic
        record["native_shell_exit_code"] = result.returncode
        save("launch-stdout.txt", result.stdout)
        save("launch-stderr.txt", result.stderr)
        for name in ("observer.json", "native-result.json", "raw-text.txt", "resources.tsv",
                     "stdout.log", "stderr.log"):
            read = runas(["cat", request_dir + "/" + name], required=False)
            if read.returncode == 0:
                save(name, read.stdout)
            else:
                record.setdefault("missing_outputs", {})[name] = read.returncode
        record["after"] = snapshot("after")
        record["application_state_unchanged"] = (
            record["before"]["application_state_hashes"] ==
            record["after"]["application_state_hashes"])
        record["package_paths_unchanged"] = (
            record["before"]["package_paths"] == record["after"]["package_paths"])
        record["collection_completed"] = True
        for name, field in (("observer.json", "observer"), ("native-result.json", "native_result")):
            path = root / name
            if path.exists():
                record[field] = json.loads(path.read_text())
        text = root / "raw-text.txt"
        if text.exists():
            record["generated_text"] = text.read_text()[:6000]
        if result.returncode:
            errors = root / "stderr.log"
            if errors.exists():
                record["native_stderr_tail"] = errors.read_bytes().decode("utf-8", "replace")[-3000:]
            record["launch_stderr_tail"] = result.stderr.decode("utf-8", "replace")[-1000:]
    except Exception as error:
        record["error"] = str(error)
        record["collection_completed"] = False
    finally:
        record["wall_seconds"] = time.monotonic() - started_monotonic
        record["wall_clock_source"] = "host_monotonic"
        record["commands"] = commands
        save("HOST-RESULT.json", (json.dumps(record, ensure_ascii=False, indent=2) + "\n").encode())
        summary = {key: value for key, value in record.items()
                   if key not in ("commands", "before", "after")}
        print(json.dumps(summary, ensure_ascii=False, indent=2), flush=True)
    return 0 if record.get("collection_completed") else 1


if __name__ == "__main__":
    raise SystemExit(main())
