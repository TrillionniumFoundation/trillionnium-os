#!/usr/bin/env python3
"""Compile and run the pinned General v2 HOST production-chain fixture.

This entry is portable across paths. Exact baseline bytes and dependency jars
must be supplied by the operator. It has no network, ADB, install or app-action
entry. Its receipt never establishes current resource absence or Android use.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import sys
import time
from urllib.parse import unquote, urlsplit

BASELINE = (5145202, "917303a2536fc6c1667bc3df4e8baf2116552427432d3dbd0a21cc85b2969ce5")
CONSUMER = (16215, "03798ee66d57f17dd73e7a0582c4b773dfddd6fe5e245728a3ea6de3a1dc327c")
TOOLS = {
    "javac": (16368, "1f0ccaede1af2ff0d3cbc6eda708080fa073237bb53a7b2340bbccc378db523f"),
    "java": (16320, "a2195ae9f8a91b82f53df7e1d1b9a650937ebbabbf67d0240c6378b4fbd9990b"),
}
DEPS = {
    "json-20240303.jar": (78332, "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"),
    "android.jar": (27768026, "d9eb9da824d9e247a352f570f01e1169e725b2954bca9e283a71786c59b59f9a"),
    "kotlin-stdlib-2.1.0.jar": (1690048, "d6f91b7b0f306cca299fec74fb7c34e4874d6f5ec5b925a0b4de21901e119c3f"),
    "annotations-23.0.0.jar": (29371, "7b0f19724082cbfcbc66e5abea2b9bc92cf08a1ea11e191933ed43801eb3cd05"),
    "onnxruntime-android-1.21.1.jar": (110888, "17e9e4867d2f71260fc1fba17f6e6e448dc56a8a8f737977c102058f6043f5c6"),
    "compile-only-window-infos.jar": (1477, "ee67cdc43b1991a536271a920392fc845c3fbcab7763875626bf18dffaee188d"),
    "ocr-dex-derived-host-only.jar": (9651, "3aa925ddc9264cccb05d0aba3bfbf8cb594d8c64d3683b80ade7112b2492bba1"),
    "opencv-dex-derived-host-only.jar": (102121, "82b9ed5bbe377a42cf771456753f2f03e0561edfc81b61b43fb7df87a0a5b3f7"),
}
SOURCES = {
    "candidate/src/org/trillionnium/hepta/background/GeneralAppContract.java":
        (13839, "783839c726bf8baa879507674a76a3e7fa5577c43acf2fe803caa773d47185fe"),
    "candidate/src/org/trillionnium/hepta/background/GeneralAppPhysicalObservation.java":
        (9131, "be41596308332ae8cf9398eb13920e6fe51c818c886b2772824cfa005c75a394"),
    "candidate/src/org/trillionnium/hepta/background/GeneralAppRecoveryMain.java":
        (17908, "0bbdb853ec935c7be5b237c41458eff560c49db3a4dc027c1ee7a023ec1b11d8"),
    "candidate/src/org/trillionnium/hepta/background/PublicOwnGroupPhysicalReader.java":
        (33243, "13a7a1c23b1607c098dabdb9614b99d58224984b8a14621606abc5fad44e6e99"),
    "test/org/trillionnium/hepta/background/GeneralPhysicalV2Integration.java":
        (18077, "aea986427aecb5127dcc1c3785a4db666d46f0048e2a5557608b7a53a428c2cd"),
}
TESTS = [
    "rotation_in_read_through_v2_contract",
    "fold_dimensions_between_samples_through_v2_contract",
    "power_off_on_through_v2_contract",
    "main_user_zero_navigates_to_different_app_and_uid",
    "stable_unique_id_change_refused",
    "map_id_rebind_and_type_change_refused",
    "same_read_am_wm_activity_contradiction_refused",
    "virtual_target_task_rejected_by_actual_main_live_evidence",
    "strict_projection_keeps_original_presentation_semantics",
    "old_v1_shape_rejected_by_v2_consumer",
    "forged_delta_refused_by_v2_consumer",
    "forged_stable_hash_refused_by_v2_consumer",
    "current_absence_is_still_mandatory",
]
ENTRY = "org.trillionnium.hepta.background.GeneralPhysicalV2Integration"


def need(ok, message):
    if not ok:
        raise RuntimeError(message)


def record(path, expected=None):
    path = Path(path)
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW)
    try:
        first = os.fstat(fd)
        need(stat.S_ISREG(first.st_mode), "Regular file required")
        need(first.st_size <= 512 * 1024 * 1024, "Input exceeds bounded file size")
        if expected is not None:
            need(first.st_size == expected[0], "Input size differs: " + str(path))
        sha = hashlib.sha256()
        size = 0
        while True:
            chunk = os.read(fd, 1024 * 1024)
            if not chunk:
                break
            size += len(chunk)
            need(size <= first.st_size, "Input grew during read")
            sha.update(chunk)
        last = os.fstat(fd)
        need(size == first.st_size, "Input truncated during read")
        fields = ("st_dev", "st_ino", "st_size", "st_mtime_ns", "st_ctime_ns")
        need(all(getattr(first, k) == getattr(last, k) for k in fields), "Input changed during read")
    finally:
        os.close(fd)
    digest = sha.hexdigest()
    if expected is not None:
        need(digest == expected[1], "Input SHA differs: " + str(path))
    return dict(path=str(path), bytes=size, sha256=digest)


def stable(rows):
    for row in rows:
        need(record(row["path"]) == row, "Qualification input or output changed")


def write_result(path, report):
    """Publish one complete create-only receipt, never a separate success marker."""
    payload = (json.dumps(report, indent=2, sort_keys=True) + "\n").encode()
    tmp = path.with_suffix(".tmp")
    own_link = False
    own_tmp = False
    try:
        with tmp.open("xb") as out:
            own_tmp = True
            out.write(payload)
            out.flush()
            os.fsync(out.fileno())
        need(tmp.read_bytes() == payload, "Receipt read-back differs")
        os.link(tmp, path)
        own_link = True
        dfd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
        try:
            os.fsync(dfd)
        finally:
            os.close(dfd)
    except BaseException:
        if own_link and path.exists() and tmp.exists() and os.path.samefile(path, tmp):
            path.unlink()
        raise
    finally:
        if own_tmp and tmp.exists():
            tmp.unlink()
    return record(path)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    for name in ("jdk-home", "dependencies", "baseline-jar", "consumer-source", "output"):
        ap.add_argument("--" + name, type=Path, required=True)
    a = ap.parse_args()
    bundle = Path(__file__).resolve().parent.parent
    jdk = a.jdk_home.resolve(strict=True)
    deps = a.dependencies.resolve(strict=True)
    app = a.baseline_jar.resolve(strict=True)
    consumer = a.consumer_source.resolve(strict=True)
    output = a.output.absolute()
    need(not output.exists() and not output.is_symlink(), "Output must be new")
    parent = output.parent.resolve(strict=True)
    output = parent / output.name
    need(all(not output.is_relative_to(p) for p in (bundle, jdk, deps)), "Separate output directory required")
    for path in (bundle, jdk, deps, app, consumer, output):
        need(not any(c in str(path) for c in ":,\n\r"), "Classpath/log path delimiter is not allowed")
    os.umask(0o077)
    output.mkdir(mode=0o700)
    (output / "tmp").mkdir()
    report = dict(
        schema="hepta.general-physical-v2-portable-host-qualification.v1",
        passed=False, steps=[], source_candidates=4, android_runtime_qualified=False,
        apk_assembled=False, phone_commands=0, absence_verified=False,
        grants_action_authority=False, grants_recovery_authority=False,
    )
    started = time.monotonic()
    env = {"PATH": "/usr/bin:/bin", "LANG": "C.UTF-8", "LC_ALL": "C.UTF-8", "TMPDIR": str(output / "tmp")}
    outputs = []

    def run(label, argv):
        begin = time.monotonic()
        stdout = output / (label + ".stdout")
        stderr = output / (label + ".stderr")
        with stdout.open("xb") as out, stderr.open("xb") as err:
            proc = subprocess.run(argv, cwd=output, env=env, stdin=subprocess.DEVNULL,
                                  stdout=out, stderr=err, timeout=90)
        step = dict(label=label, argv=argv, exit_code=proc.returncode,
                    duration_seconds=time.monotonic() - begin,
                    stdout=record(stdout), stderr=record(stderr))
        report["steps"].append(step)
        outputs.extend((step["stdout"], step["stderr"]))
        need(proc.returncode == 0, "Step failed: " + label)

    try:
        inputs = [record(app, BASELINE), record(consumer, CONSUMER), record(Path(__file__).resolve())]
        inputs += [record(jdk / "bin" / n, p) for n, p in TOOLS.items()]
        # Launcher pins are the original pins. Retain and postguard the active
        # JDK module image too; this is not a claim of a complete pinned SDK.
        inputs.append(record(jdk / "lib/modules"))
        inputs += [record(deps / n, p) for n, p in DEPS.items()]
        inputs += [record(bundle / n, p) for n, p in SOURCES.items()]
        report["inputs"] = inputs
        candidate = output / "candidate-classes"
        fixture = output / "fixture-classes"
        candidate.mkdir()
        fixture.mkdir()
        cp = os.pathsep.join([str(app)] + [str(deps / n) for n in DEPS])
        common = [str(jdk / "bin/javac"), "--release", "8", "-proc:none", "-implicit:none",
                  "-sourcepath", "", "-encoding", "UTF-8"]
        production = [str(bundle / n) for n in SOURCES if n.startswith("candidate/")]
        production.append(str(consumer))
        run("compile-production", common + ["-cp", cp, "-d", str(candidate)] + production)
        tests = [str(bundle / n) for n in SOURCES if n.startswith("test/")]
        run("compile-integration", common + ["-cp", str(candidate) + os.pathsep + cp,
                                            "-d", str(fixture)] + tests)
        compiled = [record(p) for p in sorted(candidate.rglob("*.class"))]
        fixture_classes = [record(p) for p in sorted(fixture.rglob("*.class"))]
        need(len(compiled) == 10 and len(fixture_classes) == 3, "Unexpected compiled closure")
        log = output / "class-load.log"
        run("integration", [str(jdk / "bin/java"), "-Xmx384m",
                            "-Xlog:class+load=info:file=" + str(log), "-cp",
                            os.pathsep.join([str(fixture), str(candidate), cp]), ENTRY])
        lines = (output / "integration.stdout").read_text().splitlines()
        results = [json.loads(x[7:]) for x in lines if x.startswith("RESULT ")]
        need(len(results) == 1, "Exactly one fixture receipt required")
        result = results[0]
        need(result["tests"] == TESTS and result["passed"] == 13 and result["assertions"] == 27,
             "Incomplete fixture result")
        need(result["synthetic_io"] is True and result["actual_production_parsers"] is True,
             "Fixture scope differs")
        for key in ("android_runtime_qualified", "absence_verified", "grants_action_authority"):
            need(result[key] is False, "Invalid fixture authority")
        need(result["phone_commands"] == 0, "Invalid fixture phone count")
        need([x[5:] for x in lines if x.startswith("PASS ")] == TESTS, "Fixture case output differs")
        report["integration"] = result
        origins = []
        candidate_origin = str(candidate)
        app_origin = str(app)
        for line in log.read_text().splitlines():
            match = re.search(r"\[class,load\] (org\.trillionnium\.hepta\.[^ ]+) source: (.*)$", line)
            if not match or match[1].startswith(ENTRY):
                continue
            uri = urlsplit(match[2])
            need(uri.scheme == "file" and not uri.netloc and not uri.query and not uri.fragment,
                 "Production class origin must be a local file URI")
            origin = str(Path(unquote(uri.path)).resolve(strict=True))
            need(origin in (candidate_origin, app_origin), "Unexpected production class origin")
            origins.append(dict(class_name=match[1], origin=origin))
        by_name = {x["class_name"]: x["origin"] for x in origins}
        need(len(by_name) == len(origins), "Duplicate production class-load entries")
        for name in ("GeneralAppPhysicalObservation", "GeneralAppContract", "GeneralAppRecoveryMain"):
            need(by_name.get("org.trillionnium.hepta.background." + name) == candidate_origin,
                 "Candidate origin mismatch")
        for name in ("PublicOwnGroupPhysicalFence", "PublicProfileRecentHistory", "ProfileTaskPolicy",
                     "ProfileTaskFragments", "PublicDormantRecentRead"):
            need(by_name.get("org.trillionnium.hepta.background." + name) == app_origin,
                 "Actual baseline origin mismatch")
        outputs += compiled + fixture_classes + [record(log)]
        stable(inputs + outputs)
        report.update(passed=True, input_output_postguard_passed=True,
                      class_inventory=compiled, fixture_class_inventory=fixture_classes,
                      loaded_production_classes=origins, class_load_log=record(log))
    except BaseException as exc:
        report.update(passed=False, error=dict(type=type(exc).__name__, message=str(exc)[:1600]))
    report["duration_seconds"] = time.monotonic() - started
    receipt = write_result(output / "RESULT.json", report)
    print(json.dumps(dict(passed=report["passed"], result=receipt), sort_keys=True))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
