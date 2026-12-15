#!/usr/bin/env python3
"""Real filesystem publication fault tests; no native build or compiler stand-in."""
import argparse
import errno
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import sys

sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--retained-inputs", type=Path, required=True)
    p.add_argument("--pr122-directory", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    a = p.parse_args()
    out = a.output.resolve()
    out.mkdir(mode=0o700)
    spec = importlib.util.spec_from_file_location("publication_candidate", HERE / "build_cache85_pr122_v79.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    base = m.load_base_builder(a.retained_inputs / "build_v79.py", m.load_contract())
    result = {"schema": "hepta.native-build.identity-publication-tests.v1", "passed": False,
              "scope": "Real file operations and explicit ENOSPC injection; test markers cannot qualify a build",
              "native_builds": 0, "DSP_execution": 0, "phone_operations": 0, "compiler_substitutions": 0,
              "producer_source": m.identity((HERE / "build_cache85_pr122_v79.py").read_bytes()), "cases": []}
    fixture = {"schema": "TEST-ONLY-NOT-A-BUILD", "passed": False, "native_builds": 0}
    marker = {"schema": "TEST-ONLY-PUBLICATION-FIXTURE", "runtime_activation_allowed": False}

    def persist(d, value=marker):
        return m.persist_result_and_marker(d / "TEST-RESULT.json", fixture, d / "TEST-MARKER.json", value, base)

    def case(name, fn):
        d = out / name
        d.mkdir()
        try:
            row = {"name": name, "passed": True, "detail": fn(d)}
        except Exception as error:
            row = {"name": name, "passed": False, "error": type(error).__name__ + ": " + str(error)}
        result["cases"].append(row)
        print(json.dumps(row), flush=True)

    def complete(d):
        pin = persist(d)
        actual = json.loads((d / "TEST-MARKER.json").read_bytes())
        assert actual["completed_result"] == pin == base.ref(d / "TEST-RESULT.json")
        assert actual["runtime_activation_allowed"] is False
        assert (d / "TEST-MARKER.json").stat().st_nlink == 1
        assert not (d / ".TEST-MARKER.json.partial").exists()
        assert json.loads((d / "TEST-RESULT.json").read_bytes()) == fixture
        return {"exact_result_sha_bound": pin["sha256"], "complete_single_link_marker": True, "test_only": True}
    case("complete-result-before-atomic-marker", complete)

    def fsync_fault(d, at):
        saved, observations = os.fsync, []
        def faulty(fd):
            observations.append((d / "TEST-MARKER.json").exists())
            if len(observations) == at:
                raise OSError(errno.ENOSPC, "explicit fsync test injection")
            return saved(fd)
        os.fsync = faulty
        try:
            try:
                persist(d)
            except OSError as error:
                assert error.errno == errno.ENOSPC
            else:
                raise AssertionError("Injected fsync failure accepted")
        finally:
            os.fsync = saved
        assert not (d / "TEST-MARKER.json").exists()
        assert len(observations) >= at
        if at == 4:
            assert observations[3] and len(observations) == 5
        return {"fault_at_fsync": at, "fsync_calls": len(observations),
                "marker_preceded_retraction": any(observations), "success_marker_absent": True}
    for name, at in [("result-fsync-enospc", 1), ("marker-file-fsync-enospc", 2),
                     ("directory-before-marker-enospc", 3), ("directory-after-marker-enospc", 4)]:
        case(name, lambda d, at=at: fsync_fault(d, at))

    def partial(d):
        saved = base.write_new
        def faulty(path, data):
            if Path(path).name == ".TEST-MARKER.json.partial":
                with open(path, "xb") as stream:
                    stream.write(data[:17]); stream.flush(); os.fsync(stream.fileno())
                raise OSError(errno.ENOSPC, "explicit partial write test injection")
            return saved(path, data)
        base.write_new = faulty
        try:
            try:
                persist(d)
            except OSError as error:
                assert error.errno == errno.ENOSPC
            else:
                raise AssertionError("Partial marker published")
        finally:
            base.write_new = saved
        assert not (d / "TEST-MARKER.json").exists()
        assert json.loads((d / "TEST-RESULT.json").read_bytes()) == fixture
        return {"durable_result_present": True, "partial_only": True, "success_marker_absent": True}
    case("partial-marker-write-never-published", partial)

    def retained(d, name):
        target = d / name
        original = b"pre-existing retained file\n"
        target.write_bytes(original)
        inode = target.stat().st_ino
        try:
            persist(d)
        except FileExistsError:
            pass
        else:
            raise AssertionError("Existing output replaced")
        assert target.read_bytes() == original and target.stat().st_ino == inode
        if name == "TEST-RESULT.json":
            assert not (d / "TEST-MARKER.json").exists()
        return {"pre_existing_file_preserved": True, "inode_unchanged": True}
    case("existing-result-not-replaced", lambda d: retained(d, "TEST-RESULT.json"))
    case("existing-marker-not-replaced-or-deleted", lambda d: retained(d, "TEST-MARKER.json"))

    def absent(d):
        persist(d, None)
        assert (d / "TEST-RESULT.json").exists() and not (d / "TEST-MARKER.json").exists()
        return {"result_written": True, "marker_absent": True}
    case("failed-or-prepare-only-result-has-no-marker", absent)

    def missing_map(d):
        target = d / "real-cli-output"
        argv = [sys.executable, "-I", "-B", str(HERE / "build_cache85_pr122_v79.py"),
                "--base-builder", str((a.retained_inputs / "build_v79.py").resolve()),
                "--cache85-capsule", str((a.retained_inputs / "Hepta_Mobi047_Cache85_Source_Backport_r1.tar.xz").resolve()),
                "--pr122-directory", str(a.pr122_directory.resolve()),
                "--cache85-source", str(d / "unavailable-source"),
                "--source-map", str(d / "unavailable-source-map.json"),
                "--prepare-only", "--output", str(target)]
        completed = subprocess.run(argv, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=10)
        (d / "CLI.stdout").write_bytes(completed.stdout)
        (d / "CLI.stderr").write_bytes(completed.stderr)
        actual = json.loads((target / "RESULT.json").read_bytes())
        assert completed.returncode == 1 and actual["passed"] is False
        assert actual["error"]["type"] == "FileNotFoundError"
        assert actual["commands"] == [] and actual["downloads"] == []
        assert actual["DSP_execution"] == 0 and actual["phone_operations"] == 0
        assert not (target / "CANDIDATE-IDENTITY.json").exists()
        return {"exit_code": 1, "missing_map_rejected": True, "commands_executed": 0,
                "complete_failure_result": base.ref(target / "RESULT.json"), "candidate_marker_absent": True}
    case("actual-cli-missing-map-produces-only-failure-result", missing_map)

    result["case_count"] = len(result["cases"])
    result["failed"] = sum(not row["passed"] for row in result["cases"])
    result["passed"] = result["failed"] == 0
    path = out / "RESULT.json"
    base.json_new(path, result)
    print(json.dumps({"passed": result["passed"], "cases": result["case_count"], "failed": result["failed"],
                      "result": base.ref(path), "native_builds": 0, "DSP_execution": 0}))
    return 0 if result["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
