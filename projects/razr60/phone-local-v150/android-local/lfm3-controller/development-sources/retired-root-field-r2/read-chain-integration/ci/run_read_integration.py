#!/usr/bin/env python3
"""Rebuild the pinned production closure and run complete read/recovery fixtures.

No earlier workspace, compiler report, network, phone, or native runtime is
required. The result is source-level evidence, not actual239 or Android scope.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import time
from urllib.parse import unquote, urlparse

HERE = Path(__file__).resolve().parent
MANIFEST_SHA = "cf5a6a59c42d62f05cd85f138b86ba6cebe7d6880f9af8e3351b02701bf63123"
BASE_SHA = "6988e0e5522cd03b79cff3a968a6af8b1a9ae8ad9cad3e9a98e843bf8dcdf00a"
CANDIDATE_SHA = "7b1efb999f2985eceaee4385437f16a8e4fff5441b2039c6c0e2ceb5ff89a9f5"
FIXTURE_SHA = "2388d5682f20519db77fd4787904945b3c9e1177e01db4757ba5db6ce9bcc0b0"
HEADER_SHA = "31d7c0583d24a53177e11a950ecc7e25e32eecec6841e3ed1ee3c8956f61a14b"
FENCE = "src/org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.java"
FIXTURE = "org.trillionnium.hepta.background.RetiredReadIntegration"


def need(value, message):
    if not value:
        raise ValueError(message)


def fact(path):
    data = path.read_bytes()
    return {"path": str(path), "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}


def pinned(path, sha, size=None, blob=None):
    data = path.read_bytes()
    need(hashlib.sha256(data).hexdigest() == sha, "Source SHA256 mismatch: " + str(path))
    need(size is None or len(data) == size, "Source size mismatch: " + str(path))
    if blob is not None:
        actual = hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()
        need(actual == blob, "Git source identity mismatch: " + str(path))
    return fact(path)


def member(root, relative):
    path = root / relative
    need(not Path(relative).is_absolute() and ".." not in Path(relative).parts, "Unsafe source member")
    need(path.resolve().is_relative_to(root.resolve()), "Source member outside closure")
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sources", required=True, type=Path, help="Exact source manifest, production/, json-source/")
    parser.add_argument("--candidate", required=True, type=Path, help="Published retired-root-field-r2 directory")
    parser.add_argument("--output", required=True, type=Path, help="New output directory")
    parser.add_argument("--java", default="/usr/bin/java", type=Path)
    args = parser.parse_args()
    source_root, candidate_root, out = args.sources.resolve(), args.candidate.resolve(), args.output.resolve()
    need(not out.exists(), "Output exists; retained executions are never overwritten")
    out.mkdir(parents=True)
    report = {
        "schema": "hepta.retired-read.portable-source-integration.v1", "passed": False,
        "scope": "Exact published236 production closure and r2 Fence, complete read/recovery fixtures",
        "source_target": 8, "release_api_binding_claimed": False,
        "prior_workspace_or_compiled_classes_required": False,
        "production_types_replaced_by_stubs": False,
        "original_59_classification_cases_executed": False,
        "actual239_jar_qualification": False, "android_runtime_qualification": False,
        "device_absence_or_recovery_proved": False, "phone_operations": 0,
        "native_libraries_executed": False, "stages": [], "modes": {},
        "this_runner": fact(Path(__file__).resolve()),
    }

    def stage(name, argv):
        start = time.monotonic()
        run = subprocess.run([str(x) for x in argv], stdin=subprocess.DEVNULL,
                             capture_output=True, timeout=60, cwd=out)
        stdout, stderr = out / (name + ".stdout"), out / (name + ".stderr")
        stdout.write_bytes(run.stdout)
        stderr.write_bytes(run.stderr)
        row = {"name": name, "argv": [str(x) for x in argv], "exit_code": run.returncode,
               "seconds": time.monotonic() - start, "stdout": fact(stdout), "stderr": fact(stderr)}
        report["stages"].append(row)
        need(run.returncode == 0, name + " failed; raw output retained")
        return run.stdout.decode("utf-8"), row

    try:
        manifest_path = source_root / "SOURCE-CLOSURE.json"
        pinned(manifest_path, MANIFEST_SHA)
        manifest = json.loads(manifest_path.read_text())
        fixture = HERE.parent / "test/org/trillionnium/hepta/background/RetiredReadIntegration.java"
        candidate = candidate_root / FENCE
        header = candidate_root / "ci/platform-header/android/os/SystemClock.java"
        pinned(fixture, FIXTURE_SHA)
        pinned(candidate, CANDIDATE_SHA)
        pinned(header, HEADER_SHA)
        pinned(source_root / "production" / FENCE, BASE_SHA)
        production, json_sources = [], []
        for relative, value in manifest["source_members"].items():
            path = member(source_root / "production", relative)
            pinned(path, value["sha256"], value["bytes"], value["git_blob_sha"])
            production.append(path)
        for name, value in manifest["json_upstream"]["members"].items():
            need(Path(name).name == name, "Invalid JSON source member")
            path = member(source_root / "json-source/org/json", name)
            pinned(path, value["sha256"], value["bytes"], value["git_blob_sha"])
            json_sources.append(path)
        need(len(production) == 46 and len(json_sources) == 25, "Source closure changed")
        inputs = [manifest_path, fixture, candidate, header, Path(__file__).resolve()] + production + json_sources
        before = {str(path): fact(path) for path in inputs}
        report["input_files"] = before
        report["production_source_count"] = len(production)
        report["json_source_count"] = len(json_sources)
        empty = out / "empty-sourcepath"
        empty.mkdir()
        dirs = {name: out / (name + "-classes") for name in ("json", "platform", "baseline", "candidate", "fixture")}
        for path in dirs.values():
            path.mkdir()
        compiler = [args.java, "-Xmx512m", "--module", "jdk.compiler/com.sun.tools.javac.Main",
                    "-encoding", "UTF-8", "-proc:none", "-implicit:none", "-Xlint:-options",
                    "-source", "8", "-target", "8", "-sourcepath", empty]

        def compile_classes(name, files, dependencies):
            argv = compiler + ["-d", dirs[name]]
            if dependencies:
                argv += ["-classpath", os.pathsep.join(str(dirs[x]) for x in dependencies)]
            stage("compile-" + name, argv + sorted(files))

        version, _ = stage("runtime-version", [args.java, "--version"])
        report["runtime_version"] = version.strip()
        compile_classes("json", json_sources, [])
        compile_classes("platform", [header], [])
        compile_classes("baseline", production, ["json", "platform"])
        replacement = [candidate if p == source_root / "production" / FENCE else p for p in production]
        compile_classes("candidate", replacement, ["json", "platform"])
        compile_classes("fixture", [fixture], ["candidate", "json", "platform"])
        classes = {name: {p.relative_to(directory).as_posix(): fact(p)
                          for p in sorted(directory.rglob("*.class"))}
                   for name, directory in dirs.items()}
        report["compiled_classes"] = classes
        report["compiled_class_counts"] = {name: len(items) for name, items in classes.items()}
        need(len(classes["baseline"]) == len(classes["candidate"]) == 197, "Production class count changed")
        need(set(classes["baseline"]) == set(classes["candidate"]), "Class membership changed")
        need(all(n.startswith("org/trillionnium/hepta/") for n in classes["baseline"]), "Unexpected product package")
        need(all(n.startswith(FIXTURE.replace(".", "/")) for n in classes["fixture"]), "Fixture shadows production")
        need(not set(classes["baseline"]) & (set(classes["fixture"]) | set(classes["json"]) | set(classes["platform"])),
             "Class namespaces overlap")
        changed = sorted(n for n in classes["baseline"]
                         if classes["baseline"][n]["sha256"] != classes["candidate"][n]["sha256"])
        need(changed == ["org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.class"],
             "Unexpected production class delta")
        report["changed_production_classes"] = changed
        for mode in ("baseline", "candidate"):
            log = out / (mode + "-class-load.log")
            cp = os.pathsep.join(str(dirs[n]) for n in ("fixture", mode, "json", "platform"))
            stdout, run = stage("run-" + mode, [args.java, "-Xmx512m", "-Xlog:class+load=info:file=" + str(log),
                                               "-cp", cp, FIXTURE, mode])
            values = [json.loads(line) for line in stdout.splitlines() if line.startswith("{")]
            need(len(values) == 1, "Unexpected fixture summaries")
            summary = values[0]
            need(summary["mode"] == mode and summary["all_pass"] is True, "Fixture failed")
            need(summary["cases"] == (2 if mode == "baseline" else 19), "Case count changed")
            need(summary["assertions"] == (7 if mode == "baseline" else 58), "Assertion count changed")
            need(len([line for line in stdout.splitlines() if line.startswith("PASS ")]) == summary["cases"],
                 "Raw cases do not match summary")
            need(summary["framework_time_calls"] == summary["framework_constructor_calls"] == 0,
                 "Android link header executed")
            need(summary["actual239_qualification"] is False and summary["android_qualification"] is False,
                 "Invalid qualification scope")
            loaded, generated = {}, []
            for line in log.read_text().splitlines():
                match = re.match(r"^.*\[class,load\] ([^ ]+) source: (.+)$", line)
                if not match:
                    continue
                name, uri = match.groups()
                if not name.startswith(("org.trillionnium.hepta.", "org.json.", "android.")):
                    continue
                if "$$Lambda" in name:
                    generated.append({"name": name, "source": uri})
                    continue
                group = "fixture" if name.startswith(FIXTURE) else "json" if name.startswith("org.json.") else "platform" if name.startswith("android.") else mode
                if group == "platform":
                    need(name == "android.os.SystemClock", "Unexpected Android class")
                relative = name.replace(".", "/") + ".class"
                expected = classes[group][relative]
                parsed = urlparse(uri)
                need(parsed.scheme == "file" and not parsed.netloc and Path(unquote(parsed.path)).resolve() == dirs[group],
                     "Class loaded from unexpected source: " + name)
                need(fact(Path(expected["path"])) == expected, "Loaded class changed")
                loaded[name] = {"code_source": uri, **expected}
            for required in ("PublicOwnGroupPhysicalFence", "PublicProfileRecentHistory", "ProfileTaskFragments",
                             "PublicRetiredForeignObservation", "PublicRetiredForeignWindows"):
                need("org.trillionnium.hepta.background." + required in loaded, "Missing real production class")
            report["modes"][mode] = {"summary": summary, "class_load_log": fact(log), "stage": run,
                                      "loaded_class_files": loaded, "runtime_generated_lambdas": generated}
        need(before == {str(p): fact(p) for p in inputs}, "Inputs changed during execution")
        for group in classes.values():
            for expected in group.values():
                need(fact(Path(expected["path"])) == expected, "Class changed during execution")
        report["inputs_and_classes_unchanged_after_execution"] = True
        report["passed"] = True
    except Exception as error:
        report["error"] = type(error).__name__ + ": " + str(error)
    temporary = out / "RESULT.json.tmp"
    with temporary.open("xb") as handle:
        handle.write((json.dumps(report, indent=2, ensure_ascii=False) + "\n").encode())
        handle.flush()
        os.fsync(handle.fileno())
    temporary.replace(out / "RESULT.json")
    print(json.dumps({"passed": report["passed"], "result": fact(out / "RESULT.json"),
                      "cases": {name: value["summary"]["cases"] for name, value in report["modes"].items()},
                      "error": report.get("error")}, ensure_ascii=False))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
