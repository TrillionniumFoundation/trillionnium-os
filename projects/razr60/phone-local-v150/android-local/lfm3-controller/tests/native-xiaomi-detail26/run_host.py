#!/usr/bin/env python3
"""Source-bound Xiaomi detail26 regression and immutable original-record replay.

Compiles the actual parser and evidence classes with Java 8 API/lint gates.
Remaining dependencies come from an explicitly hashed production SDK jar.
No phone, ADB, model, network, installation or dispatch is invoked.
"""
from pathlib import Path
import argparse
import difflib
import hashlib
import json
import os
import stat
import subprocess
import time
import traceback

BASE_SHA = "14f02b26ab47f4718b659b01a2b1b252c55fa8cdd406334e6672126b4958c08c"
JSON_SHA = "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
PARSER = "src/org/trillionnium/hepta/local/NativeXiaomiProductPage.java"
ACTUAL = "tests/native-xiaomi-detail26/TradeInDetailReplayHostTest.java"
PRODUCTION = [
    "src/org/trillionnium/hepta/local/NativeAppGoal.java",
    "src/org/trillionnium/hepta/local/NativeAppEvidence.java",
    "src/org/trillionnium/hepta/background/ProfileIdentity.java",
    "src/org/trillionnium/hepta/background/ProfileTarget.java",
    "src/org/trillionnium/hepta/background/ProfileNotesTarget.java",
    "src/org/trillionnium/hepta/background/WindowOwnership.java",
    "src/org/trillionnium/hepta/local/ObservedChildText.java",
    "src/org/trillionnium/hepta/local/ObservedTargetLabels.java",
    "src/org/trillionnium/hepta/local/ObservationCaptureEvidence.java",
    "src/org/trillionnium/hepta/local/NativeCtripFormObservation.java",
    "src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java",
    "src/org/trillionnium/hepta/local/ObservedScrollActions.java",
    "src/org/trillionnium/hepta/local/ObservedImeEnter.java",
    "src/org/trillionnium/hepta/local/NativeXiaomiSearchInputObservation.java",
    "src/org/trillionnium/hepta/local/PixelNativeCensusEvidence.java",
    PARSER,
    "src/org/trillionnium/hepta/local/NativeXiaomiDetailScroll.java",
    "src/org/trillionnium/hepta/local/NativeXiaomiPreviewNavigation.java",
]
TESTS = [
    ACTUAL,
    "tests/native-xiaomi-detail26/TradeInNavigationReplayHostTest.java",
    "tests/native-xiaomi-detail-mirror/DetailMirrorHostTest.java",
    "tests/native-xiaomi-product/NativeXiaomiProductPageHostTest.java",
    "tests/native-app-fixtures/NativeXmlFixture.java",
]


def need(value, why):
    if not value:
        raise ValueError(why)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def encode(value):
    return (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + "\n").encode()


def stable(path):
    path = Path(path)
    first = path.lstat()
    need(stat.S_ISREG(first.st_mode) and first.st_nlink == 1, "regular single-link input required: " + str(path))
    data = path.read_bytes()
    after = path.lstat()
    attrs = ("st_dev", "st_ino", "st_size", "st_mtime_ns", "st_ctime_ns")
    need(all(getattr(first, k) == getattr(after, k) for k in attrs), "input changed during read: " + str(path))
    return data, {"path": str(path), "bytes": len(data), "sha256": sha(data)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("source", "baseline", "actual-task", "sdk-jar", "java-home", "json-jar", "output"):
        parser.add_argument("--" + name, type=Path, required=True)
    parser.add_argument("--sdk-sha256", required=True)
    args = parser.parse_args()
    roots = (args.source, args.baseline, args.actual_task, args.sdk_jar, args.java_home, args.json_jar, args.output)
    need(all(p.is_absolute() for p in roots), "absolute explicit host paths required")
    need(not args.output.exists(), "fresh output directory required")
    need(args.source not in args.output.parents and args.actual_task not in args.output.parents, "output must be outside source and originals")
    args.output.mkdir(mode=0o700)
    result = {
        "schema": "hepta.xiaomi-detail26-source-bound-host-gate.v1",
        "all_pass": False, "steps": [], "started_epoch": time.time(),
        "phone_operations": 0, "android_runtime": False, "model_inference": False,
        "dispatch_executed": False, "business_completion_verified": False,
        "compile_scope": "18 complete actual production Java classes; other dependencies are the explicitly hashed production SDK jar",
    }
    inputs = {}

    def read(path):
        data, pin = stable(path)
        inputs[str(path)] = pin
        return data

    env = dict(os.environ, PYTHONDONTWRITEBYTECODE="1")
    for key in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH"):
        env.pop(key, None)

    def command(name, argv):
        started = time.monotonic()
        done = subprocess.run(list(map(str, argv)), cwd=args.source, env=env, capture_output=True, timeout=120)
        streams = {}
        for kind, data in (("stdout", done.stdout), ("stderr", done.stderr)):
            path = args.output / (name + "." + kind)
            path.write_bytes(data)
            streams[kind] = stable(path)[1]
        result["steps"].append({"name": name, "argv": list(map(str, argv)), "exit_code": done.returncode,
                                "seconds": time.monotonic() - started, **streams})
        if done.returncode:
            print(done.stderr.decode(errors="replace")[-8000:], flush=True)
        need(done.returncode == 0, "host command failed: " + name)

    try:
        read(Path(__file__).resolve())
        baseline = read(args.baseline / PARSER)
        current = read(args.source / PARSER)
        need(sha(baseline) == BASE_SHA, "exact unmodified current119 baseline required")
        old_route = b"            return sealedMirroredDetail(frame,model);"
        new_route = b"            return sealedObservedMirroredDetail(frame,model);"
        start_marker = b"    /** A distinct complete layout, observed in the same pinned App."
        end_marker = b"    private static boolean detailEmpty("
        need(current.count(start_marker) == 1 and current.count(new_route) == 1, "exact additive branch and one route change required")
        start = current.index(start_marker)
        end = current.index(end_marker, start)
        restored = (current[:start] + current[end:]).replace(new_route, old_route, 1)
        need(restored == baseline, "all pre-existing methods must remain byte exact")
        result["preservation"] = {
            "all_preexisting_method_bodies_byte_exact": True,
            "old_22_child_branch_byte_exact": True,
            "changes": "one detail dispatch call plus a distinct complete 26-child branch",
            "baseline": inputs[str(args.baseline / PARSER)],
            "candidate": inputs[str(args.source / PARSER)],
        }
        need(sha(read(args.json_jar)) == JSON_SHA, "pinned org.json implementation required")
        need(sha(read(args.sdk_jar)) == args.sdk_sha256, "explicit production SDK jar digest required")
        read(args.java_home / "bin/java")
        read(args.java_home / "bin/javac")
        for rel in PRODUCTION + TESTS:
            read(args.source / rel)
        read(args.source / "tests/native-xiaomi-detail-mirror/detail-shape.json")
        for p in (args.source / "tests/native-xiaomi-product/fixtures").iterdir():
            if p.is_file():
                read(p)
        read(args.actual_task / "owner.json")
        for ordinal in range(1, 21):
            page_path = args.actual_task / ("native-app-page-%04d.json" % ordinal)
            page = json.loads(read(page_path))
            meta = page["frame"]
            companion = meta.get("pixels_native_census")
            if companion is not None and companion["full_native_nodes"] == 109:
                obs = meta["observation_id"]
                for name in ("native-app-frame-" + obs + ".json", companion["receipt_file"], companion["png_file"]):
                    read(args.actual_task / name)
        cp = str(args.json_jar) + os.pathsep + str(args.sdk_jar)
        result["regressions"] = {}
        for variant in ("base119", "candidate26"):
            root = args.output / variant
            root.mkdir()
            classes = root / "classes"
            classes.mkdir()
            sources = [args.source / p for p in PRODUCTION + TESTS]
            if variant == "base119":
                baseline_rel = {PARSER, "src/org/trillionnium/hepta/local/NativeXiaomiDetailScroll.java", "src/org/trillionnium/hepta/local/NativeXiaomiPreviewNavigation.java", "src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java"}
                sources = [args.baseline / p.relative_to(args.source) if str(p.relative_to(args.source)) in baseline_rel else p for p in sources]
                for p in sources:
                    read(p)
            command(variant + "-compile", [args.java_home / "bin/javac", "--release", "8", "-encoding", "UTF-8", "-proc:none",
                    "-Xlint:all", "-Werror", "-cp", cp, "-d", classes, *sources])
            runtime = [args.java_home / "bin/java", "-cp", str(classes) + os.pathsep + cp]
            mirror = root / "mirror"
            mirror.mkdir()
            command(variant + "-legacy22-mirror", [*runtime, "org.trillionnium.hepta.local.DetailMirrorHostTest",
                    args.source / "tests/native-xiaomi-detail-mirror/detail-shape.json", mirror])
            command(variant + "-legacy-products", [*runtime, "org.trillionnium.hepta.local.NativeXiaomiProductPageHostTest",
                    args.source / "tests/native-xiaomi-product/fixtures", root / "LEGACY-PRODUCTS.json"])
            replay = root / "ORIGINAL-DETAIL26.json"
            command(variant + "-original-detail26", [*runtime, "org.trillionnium.hepta.local.TradeInDetailReplayHostTest",
                    args.actual_task, replay, *(["--baseline"] if variant == "base119" else [])])
            reports = {"legacy22": json.loads((mirror / "CASES.json").read_bytes()),
                       "legacy_products": json.loads((root / "LEGACY-PRODUCTS.json").read_bytes()),
                       "detail26": json.loads(replay.read_bytes())}
            need(all(r["all_pass"] is True for r in reports.values()), "complete case groups must pass")
            need(reports["detail26"]["actual_original_frames"] == 14, "all original 14 detail records required")
            need(reports["detail26"]["case_count"] == (14 if variant == "base119" else 69), "complete detail26 case set required")
            result["regressions"][variant] = {
                "legacy22_cases": reports["legacy22"]["cases"],
                "legacy_product_cases": reports["legacy_products"]["cases"],
                "detail26_cases": reports["detail26"]["case_count"],
                "detail26_assertions": reports["detail26"]["assertions"],
                "actual_original_frames": reports["detail26"]["actual_original_frames"],
                "replay": stable(replay)[1],
                "legacy22": stable(mirror / "CASES.json")[1],
                "legacy_products": stable(root / "LEGACY-PRODUCTS.json")[1],
            }
        nav_report = args.output / "candidate26" / "NAVIGATION26.json"
        runtime = [args.java_home / "bin/java", "-cp", str(args.output / "candidate26" / "classes") + os.pathsep + cp]
        command("candidate26-original-navigation", [*runtime, "org.trillionnium.hepta.local.TradeInNavigationReplayHostTest",
                args.actual_task, nav_report])
        nav = json.loads(nav_report.read_bytes())
        need(nav["all_pass"] is True and nav["actual_original_frames"] == 14 and nav["post_scroll_frames_are_synthetic"] is True, "complete navigation boundary gate required")
        result["navigation26"] = {"cases": nav["case_count"], "assertions": nav["assertions"], "report": stable(nav_report)[1],
                                   "actual_original_frames": nav["actual_original_frames"], "actual_post_scroll_visible_verified": False}
        result["all_pass"] = True
    except Exception as error:
        result["error"] = type(error).__name__ + ": " + str(error)
        (args.output / "ERROR.txt").write_text(traceback.format_exc())
    finally:
        result["inputs_before"] = list(inputs.values())
        result["inputs_after"] = [stable(Path(path))[1] for path in inputs]
        result["inputs_unchanged"] = result["inputs_before"] == result["inputs_after"]
        result["all_pass"] = result["all_pass"] and result["inputs_unchanged"]
        result["finished_epoch"] = time.time()
        (args.output / "RESULT.json").write_bytes(encode(result))
        print(json.dumps({"all_pass": result["all_pass"], "error": result.get("error"),
                          "regressions": result.get("regressions"), "result": stable(args.output / "RESULT.json")[1]}, ensure_ascii=False), flush=True)
    return 0 if result["all_pass"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
