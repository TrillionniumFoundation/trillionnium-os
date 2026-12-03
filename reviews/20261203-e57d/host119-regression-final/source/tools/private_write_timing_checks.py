"""Mandatory same-source gate for diagnostic private-file write timing."""
import hashlib
import json
from pathlib import Path
import sys

CASE_NAMES = "complete_original_io_and_durable_order|partial_writes_keep_original_bytes|canonical_path_refusal_preserved|canonical_exception_preserved|file_open_failure_no_close|file_write_failure_still_closes|zero_write_original_failure|file_fsync_failure_still_closes|file_close_failure_skips_directory|write_and_close_original_primary|file_fsync_and_close_original_primary|directory_open_failure|directory_fsync_failure_still_closes|directory_close_failure|directory_fsync_and_close_original_primary|null_bytes_preserves_original_close|diagnostic_cpu_clock_failure_cannot_change_io|diagnostic_wall_clock_failure_cannot_change_io|untraced_callers_no_diagnostic_clocks|trace_is_current_thread_only|nested_scope_does_not_replace_and_finish_clears|diagnostic_snapshots_are_immutable"
SOURCE_PATHS = {
    "src/org/trillionnium/hepta/local/MobiMindPrivateFiles.java",
    "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java",
    "tests/private-write-timing/legacy-private-files.java.inc",
    "tests/private-write-timing/PrivateWriteTimingHostTest.java",
    "tests/private-write-timing/run_host.py",
    "tests/private-write-timing/AxPublicationTimingHostTest.java.inc",
    "tests/private-write-timing/ax-service-changes.json",
    "tests/private-write-timing/managed-notes-service-delta.json",
    "tests/native-ctrip-form-history-evidence/legacy_form_evidence.py",
    "tests/native-ctrip-form-history-evidence/service-splices.json",
    "tests/native-xiaomi-home-ordinary-read/legacy_ordinary_home.py",
    "tests/native-xiaomi-home-ordinary-read/source-splices.json",
    "tests/native-xiaomi-initial-census-diagnostics/legacy_initial_census.py",
    "tests/native-xiaomi-initial-census-diagnostics/source-splices.json",
    "tests/source082-qualification/predecessor.py",
    "tests/source082-qualification/source-splices.json",
    "tests/source083-qualification/predecessor.py",
    "tests/source083-qualification/source-splices.json",
    "tests/source085-qualification/predecessor.py",
    "tests/source085-qualification/source-splices.json",
    "tests/source086-observation-qualification/predecessor.py",
    "tests/source086-observation-qualification/source-splices.json",
    "tests/source087-qualification/bootstrap_app_sources.py",
    "tests/source087-qualification/bootstrap-app-splices.json",
    "tests/observation-diagnostics/run_host.py",
    "tools/current114_provenance.py",
    "tests/current114-provenance/SOURCE114-TO111.json",
    "tests/current114-provenance/HOST114-TO111.json",
}
PORT_PATHS = {
    "LegacyPrivateFiles.java", "android/os/ClockState.java",
    "android/os/SystemClock.java", "android/os/Debug.java",
    "android/os/Process.java", "android/system/ErrnoException.java",
    "android/system/StructStat.java", "android/system/OsConstants.java",
    "android/system/Os.java", "AxPublicationTimingHostTest.java",
}


def need(value, message):
    if not value:
        raise RuntimeError("Private write timing gate: " + message)


def read_ref(row, directory):
    path = Path(row["path"])
    need(path.is_absolute() and path.resolve(strict=True) == path
         and directory in path.parents and not path.is_symlink(),
         "artifact leaves its declared source or result directory")
    raw = path.read_bytes()
    need(type(row["bytes"]) is int and row["bytes"] == len(raw)
         and row["sha256"] == hashlib.sha256(raw).hexdigest(),
         "artifact bytes differ from declared reference")
    return raw


def run_checks(root, out, run, report, java_home):
    root, out, java_home = Path(root), Path(out), Path(java_home)
    directory = out / "private-write-timing"
    run("private-write-timing", [
        sys.executable, "-B", root / "tests/private-write-timing/run_host.py",
        "--source", root, "--output", directory, "--java-home", java_home])
    raw = (directory / "RESULT.json").read_bytes()
    proof = json.loads(raw)
    need(proof.get("schema") == "hepta.private-write-timing-host.v1"
         and proof.get("passed") is True and proof.get("sources_unchanged") is True
         and proof.get("android_runtime") is False
         and type(proof.get("phone_operations")) is int and proof["phone_operations"] == 0
         and proof.get("filesystem_and_clock_ports_synthetic") is True
         and proof.get("timing_values_are_synthetic") is True
         and proof.get("real_phone_io_performance_proven") is False
         and proof.get("original_clock_budgets_changed") is False,
         "actual host gate scope differs")
    need(proof.get("whole_service_inverse_sha256") ==
         "6886ba3f22c04a75bdb3e8babf45ade341348963949dbfb983887c1dc3498252"
         and proof.get("original_private_source_sha256") ==
         "9bf20793a50815d82d4a9447f5aaa290ab3dafe506f21179f6bf28b560d0ff9e",
         "complete original service or private-file comparison differs")
    cases = proof.get("result")
    need(type(cases) is dict and cases == {
        "passed": True, "cases": 22, "assertions": 202,
        "android_io_synthetic": True, "phone_operations": 0, "names": CASE_NAMES},
        "fixed actual IO comparison cases differ")
    ax_cases = proof.get("ax_publication_result")
    need(type(ax_cases) is dict and ax_cases == {
        "passed": True, "cases": 7, "assertions": 79,
        "phone_operations": 0, "android_io_synthetic": True,
        "real_phone_timing_proven": False},
        "fixed actual AX publication diagnostic cases differ")
    # Complete final091 provenance is checked separately; the original 24
    # production/legacy members and every IO assertion below remain exact.
    q = _source091()
    private_rel = "src/org/trillionnium/hepta/local/MobiMindPrivateFiles.java"
    _, expected_private_proof = q["predecessor"]((root / private_rel).read_bytes(), private_rel)
    need(proof.get("source091_private_proof") == expected_private_proof,
         "whole final091 private-file predecessor proof differs")
    expected091 = []
    for p in q["source_inputs"](root):
        b = p.read_bytes()
        expected091.append(dict(path=str(p), bytes=len(b), sha256=hashlib.sha256(b).hexdigest()))
    need(proof.get("source091_inputs") == expected091,
         "complete final091 provenance input membership differs")
    for row in expected091:
        read_ref(row, root)
    # The producer now records the complete actual115 Service prefix before
    # the unchanged historical chain. Verify every added input and exact proof.
    import runpy
    diagnostic_path=root/'tests/observation-diagnostics/run_host.py'
    diagnostic_raw=diagnostic_path.read_bytes()
    need((len(diagnostic_raw),hashlib.sha256(diagnostic_raw).hexdigest())==
         (132645,'7d03ff9068a81227a8c9bff0de21530848f9accf2d901a2ec12b0f9b1ab5e46b'),
         'exact complete current diagnostic qualification producer')
    diagnostic=runpy.run_path(str(diagnostic_path))
    _,expected_service_proof=diagnostic['source115_predecessor'](
        (root/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_bytes(),
        'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
    need(expected_service_proof is not None and proof.get('source115_service_proof')==expected_service_proof,
         'complete actual115 Service prefix inverse and all proof inputs')
    for row in expected_service_proof['proof_inputs']:read_ref(row,root)
    inputs = proof.get("source_inputs")
    need(type(inputs) is list and len(inputs) == len(SOURCE_PATHS)
         and len({r["path"] for r in inputs}) == len(inputs),
         "source input membership differs")
    outer = {r["path"]: r["sha256"] for r in report["source_inputs"]}
    actual_sources = set()
    for row in inputs:
        read_ref(row, root)
        relative = str(Path(row["path"]).relative_to(root))
        need(outer.get(relative) == row["sha256"],
             "child source is missing from the complete outer source map")
        actual_sources.add(relative)
    need(actual_sources == SOURCE_PATHS, "production and legacy source set differs")
    generated = proof.get("generated_android_io_ports")
    need(type(generated) is list and len(generated) == len(PORT_PATHS)
         and len({r["path"] for r in generated}) == len(generated),
         "synthetic compiler port membership differs")
    actual_ports = set()
    for row in generated:
        read_ref(row, directory / "ports")
        actual_ports.add(str(Path(row["path"]).relative_to(directory / "ports")))
    need(actual_ports == PORT_PATHS, "synthetic filesystem or clock ports differ")
    service = (root / "src/org/trillionnium/hepta/local/HeptaAccessibilityService.java").read_text()
    start = "    /** Copied timing values only."
    end = "    /** Static: it cannot capture the Service, request, Graph, node or Bitmap. */"
    need(service.count(start) == 1 and service.count(end) == 1,
         "complete actual AX diagnostic helper anchors differ")
    helper = service[service.index(start):service.index(end, service.index(start))]
    template = (root / "tests/private-write-timing/AxPublicationTimingHostTest.java.inc").read_text()
    marker = "// ACTUAL_NATIVE_AX_PUBLICATION_DIAGNOSTIC\n"
    need(template.count(marker) == 1 and
         (directory / "ports/AxPublicationTimingHostTest.java").read_bytes() ==
         template.replace(marker, helper, 1).encode(),
         "compiled AX fixture must contain the complete actual helper")
    stages = proof.get("stages")
    need(type(stages) is list and [r.get("name") for r in stages] ==
         ["compile", "compare-original-io", "ax-publication-timing"], "real compile/run order differs")
    for row in stages:
        need(type(row.get("returncode")) is int and row["returncode"] == 0,
             "real compiler or executable failed")
        for stream in ("stdout", "stderr"):
            read_ref(row[stream], directory)
    compiled = stages[0].get("argv", [])
    compiler_prefix = [
        str(java_home / "bin/javac"), "--release", "8", "-Xlint:all", "-Werror",
        "-encoding", "UTF-8", "-proc:none", "-d", str(directory / "classes")]
    expected_inputs = [
        str(root / "src/org/trillionnium/hepta/local/MobiMindPrivateFiles.java"),
        str(root / "tests/private-write-timing/PrivateWriteTimingHostTest.java"),
        *[row["path"] for row in generated]]
    need(compiled == compiler_prefix + expected_inputs,
         "actual strict Java compiler source list differs")
    need(stages[1].get("argv") == [
        str(java_home / "bin/java"), "-cp", str(directory / "classes"),
        "org.trillionnium.hepta.local.PrivateWriteTimingHostTest"],
        "actual original/current IO executable differs")
    need(json.loads(read_ref(stages[1]["stdout"], directory)) == cases,
         "case summary differs from actual executable stdout")
    need(stages[2].get("argv") == [
        str(java_home / "bin/java"), "-cp", str(directory / "classes"),
        "org.trillionnium.hepta.local.AxPublicationTimingHostTest"],
        "actual AX diagnostic executable differs")
    need(json.loads(read_ref(stages[2]["stdout"], directory)) == ax_cases,
         "AX diagnostic case summary differs from actual executable stdout")
    report["private_write_timing_gate"] = {
        "path": str((directory / "RESULT.json").relative_to(out)), "bytes": len(raw),
        "sha256": hashlib.sha256(raw).hexdigest(), "cases": 22, "assertions": 202,
        "ax_publication_cases": 7, "ax_publication_assertions": 79,
        "actual_ax_diagnostic_helper_compiled_and_executed": True,
        "phone_operations": 0, "real_phone_io_performance_proven": False,
        "original_clock_budgets_changed": False}

def _source091():
    import runpy
    path=Path(__file__).resolve().parents[1]/"tests/source091-qualification/source091.py"
    raw=path.read_bytes()
    if (len(raw),hashlib.sha256(raw).hexdigest())!=(6704,'810d436a272026b038a5f758017fc0f7875de0e5cf193c8e4cde8137a8b2790b'):
        raise RuntimeError("exact reviewed final091 whole-source qualifier required")
    return runpy.run_path(str(path))
