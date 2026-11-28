"""Same-head qualification for the four new 76 Java/protocol integration gates."""
import hashlib
import importlib.util
import json
from pathlib import Path
import sys

from mobi047_startup_checks import need


def run_checks(root, out, run, report, java_home, json_jar):
    root, out, java_home, json_jar = map(Path, (root, out, java_home, json_jar))
    outer = {r["path"]: r["sha256"] for r in report["source_inputs"]}
    external = {json_jar.resolve(), (java_home/"bin/java").resolve(),
                (java_home/"bin/javac").resolve(), (java_home/"lib/ct.sym").resolve(),
                (java_home/"lib/modules").resolve(), Path(sys.executable).resolve()}

    def read(row, directory=None):
        p = Path(row["path"])
        need(p.is_absolute() and not p.is_symlink() and p.resolve(strict=True) == p,
             "76 artifact path is not a regular original path")
        raw = p.read_bytes()
        need(type(row["bytes"]) is int and len(raw) == row["bytes"]
             and hashlib.sha256(raw).hexdigest() == row["sha256"], "76 exact artifact bytes differ")
        if directory is not None:
            need(directory in p.parents, "76 artifact leaves the declared output directory")
        if root in p.parents:
            need(outer.get(str(p.relative_to(root))) == row["sha256"],
                 "76 child input is absent from the outer full source map")
        else:
            need(out in p.parents or p in external, "76 artifact has an unrecognized external origin")
        return raw

    def refs(value):
        if isinstance(value, dict):
            if {"path", "bytes", "sha256"} <= set(value):
                read(value)
            for item in value.values():
                refs(item)
        elif isinstance(value, list):
            for item in value:
                refs(item)

    def commands(rows, names, directory, rc="exit_code"):
        need(type(rows) is list and [r.get("name") for r in rows] == names,
             "76 actual compiler/executable sequence differs")
        for row in rows:
            need(type(row.get(rc)) is int and row[rc] == 0, "76 actual child command failed")
            for stream in ("stdout", "stderr"):
                read(row[stream], directory)

    def source_rows(rows, count, root_count=None):
        need(type(rows) is list and len(rows) == count and len({r["path"] for r in rows}) == count,
             "76 complete child input membership differs")
        for row in rows:
            read(row)
        if root_count is not None:
            need(sum(root in Path(r["path"]).parents for r in rows) == root_count,
                 "76 production/fixture input count differs")

    results = {}
    specs = [
        ("mobi047-control-pipe", "tests/mobi047-control-pipe/run_host.py", True),
        ("notes-physical-concurrency", "tests/notes-physical-concurrency/run_host.py", True),
        ("xiaomi-vl-automatic", "tests/xiaomi-vl-auto/run_host.py", True),
        ("native-calendar-compact", "tests/native-calendar-compact/run_host.py", False),
    ]
    for name, script, uses_json in specs:
        directory = out / name
        argv = [sys.executable, "-B", root/script, "--source", root, "--output", directory,
                "--java-home", java_home]
        if uses_json:
            argv += ["--json-jar", json_jar]
        run(name, argv)
        raw = (directory/"RESULT.json").read_bytes()
        p = json.loads(raw)
        need(p.get("all_pass") is True and p.get("phone_operations") == 0,
             "76 focused gate did not report actual host PASS")
        refs(p)
        if name == "mobi047-control-pipe":
            need(p.get("schema") == "hepta.mobi047.control-pipe-host.v1"
                 and p.get("real_host_pipe_and_process") is True and p.get("android_runtime") is False
                 and p.get("model_executed") is False and p.get("actual75_inference_qualified") is False
                 and p.get("strict_release8") is True and p.get("source_inputs_unchanged") is True
                 and p.get("synthetic_ready_profile_from_actual_contract") == {"bank":256, "ubatch":256},
                 "76 actual PFD pipe scope/profile differs")
            cases = p["cases"]
            need(p.get("case_count") == 19 and p.get("assertions") == 124
                 and cases.get("all_pass") is True and len(cases.get("cases", [])) == 19
                 and cases.get("assertions") == 124 and all(r.get("passed") is True for r in cases["cases"]),
                 "76 complete real pipe regression set differs")
            commands(p["commands"], ["jni-compile","java-compile","real-pipe-cases","original-startup-and-adapter"],
                     directory, "returncode")
            source_rows(p["source_inputs"], 28, 22)
            prior = json.loads(read(p["original_startup_and_adapter"], directory))
            need(prior.get("all_pass") is True and prior.get("source_files_unchanged") is True
                 and prior.get("startup_cases", {}).get("cases") == 16
                 and prior["startup_cases"].get("assertions") == 86
                 and prior.get("original_adapter_cases", {}).get("assertions") == 44
                 and len(prior["original_adapter_cases"].get("cases", [])) == 12,
                 "76 original startup/adapter assertions differ")
            source_rows(prior["source_inputs"], 55, 33); refs(prior)
            count, assertions = 19, 124
        elif name == "notes-physical-concurrency":
            need(p.get("schema") == "hepta.notes-physical-retirement-concurrency-host-gate.v1"
                 and p.get("inputs_unchanged") is True and p.get("android_io_synthetic") is True
                 and p.get("original_assertions_changed") is False and p.get("original_deadlines_changed") is False
                 and p.get("phone_parallel_use_qualified") is False
                 and p.get("inputs_before") == p.get("inputs_after"), "76 physical retirement scope differs")
            source_rows(p["inputs_before"], 14, 10)
            baseline, candidate = p["baseline"], p["candidate"]
            need(baseline.get("all_pass") is True and candidate.get("all_pass") is True
                 and baseline.get("cases") == candidate.get("cases") == 20
                 and baseline.get("assertions") == 42 and candidate.get("assertions") == 45
                 and baseline.get("case_names") == candidate.get("case_names")
                 and len(candidate.get("case_names", [])) == 20
                 and baseline.get("variant") == "baseline" and candidate.get("variant") == "candidate",
                 "76 original/new physical identity regression differs")
            commands(p["stages"], ["original-retirement-gate","compile-focused","compile-original-adapter",
                                  "baseline-cases","candidate-cases"], directory)
            for index, expected in ((3, baseline), (4, candidate)):
                lines = read(p["stages"][index]["stdout"], directory).decode("utf-8").splitlines()
                need(len(lines) == 21 and lines[:20] == ["PASS " + n for n in expected["case_names"]]
                     and json.loads(lines[20]) == expected,
                     "76 exact twenty case lines and final physical result differ")
            original = json.loads(read(p["original_gate"], directory)); refs(original)
            need(original.get("schema") == "hepta.notes-token-retirement-host-gate.v1"
                 and original.get("all_pass") is True and original.get("inputs_unchanged") is True
                 and original.get("inputs_before") == original.get("inputs_after"),
                 "76 original retirement gate failed")
            commands(original["stages"], ["compile","token-cases","pending-read-cases",
                     "taskinfo-semantics","original-custody","original-physical-parser"], directory)
            count, assertions = 20, 45
        elif name == "xiaomi-vl-automatic":
            need(p.get("schema") == "hepta.xiaomi-vl-automatic.host.v1"
                 and p.get("android_runtime") is False and p.get("model_inference") is False
                 and p.get("business_verified") is False
                 and p.get("compile_inputs_before") == p.get("compile_inputs_after"),
                 "76 actual automatic picker/transaction scope differs")
            commands(p["commands"], ["compile","original-transitions","xiaomi-visual"], directory)
            source_rows(p["fixed_sources"], 5, 5)
            source_rows(p["compile_inputs_before"], 165)
            need(sum(row["path"] == str(root/"src/org/trillionnium/hepta/local/TaskDisplayText.java")
                     for row in p["compile_inputs_before"]) == 1,
                 "79 original transaction closure requires its one actual presentation dependency")
            original, current = p["original-transitions"], p["xiaomi-visual"]
            need(original.get("all_pass") is True and current.get("all_pass") is True
                 and len(original.get("cases", [])) == 18 and original.get("assertions") == 179
                 and len(current.get("cases", [])) == 14 and current.get("assertions") == 197
                 and all(x.get("passed") is True for x in original["cases"] + current["cases"]),
                 "76 complete original/new automatic transaction assertions differ")
            need(json.loads(read(p["original-transitions_result"], directory)) == original
                 and json.loads(read(p["xiaomi-visual_result"], directory)) == current,
                 "76 transaction receipt differs from actual retained result")
            guard = p["stage_A_guard"]
            # Qualification copy only: the child compiled the complete current method.
            # Replay its pinned whole-Controller inverse before retaining the old method pin.
            def current_module(relative, module_name, expected_source=None):
                rows = [row for row in report["source_inputs"] if row["path"] == relative]
                need(len(rows) == 1, "80 exact guard proof source membership differs")
                source_path = root/relative
                source_raw = read(dict(path=str(source_path), bytes=source_path.stat().st_size,
                                       sha256=rows[0]["sha256"]))
                if expected_source is not None:
                    need((len(source_raw), hashlib.sha256(source_raw).hexdigest()) == expected_source,
                         "80 exact reviewed guard source inverse helper differs")
                spec = importlib.util.spec_from_file_location(module_name, source_path)
                module = importlib.util.module_from_spec(spec)
                exec(compile(source_raw, str(source_path), "exec"), module.__dict__)
                return module, source_raw
            runner, runner_raw = current_module("tests/xiaomi-vl-auto/run_host.py", "outer_actual_stage_a",
                (12417, "876c8761753a29fe2d2ba6f353badba2d4990621da47d568e1d08ad31ed4dd6f"))
            actual_source = read(guard["source"])
            previous_source, source_proof = runner.detail_scroll_controller_predecessor(actual_source)
            need(source_proof == p.get("stage_A_detail_scroll_source_proof"),
                 "80 actual whole guard source inverse receipt differs")
            query, unused_query_raw = current_module("tests/web-flight/run_query_host_tests.py",
                                                     "outer_actual_stage_a_extractor")
            actual_method = query.java_block(actual_source, "static void requireLfm3VlToolsSelection(").encode("utf-8")
            previous_method = query.java_block(previous_source, "static void requireLfm3VlToolsSelection(").encode("utf-8")
            need(guard.get("method_bytes") == len(actual_method)
                 and guard.get("method_sha256") == hashlib.sha256(actual_method).hexdigest(),
                 "80 executed current guard differs from the actual source method")
            guard = dict(guard, method_bytes=len(previous_method),
                         method_sha256=hashlib.sha256(previous_method).hexdigest())
            need(guard.get("method_bytes") == 4248
                 and guard.get("method_sha256") == "bb908f625e1ca56a85ab42c971f3a48111ce10a0534280cc4ce9fccb457bd28b"
                 and guard.get("method_body_verbatim") is True
                 and guard.get("same_selection_created_by_actual_UI") is True,
                 "76 exact Stage A guard/real UI selection binding differs")
            count, assertions = 32, 376
        else:
            need(p.get("schema") == "hepta.calendar076.compact-grammar-host.v1"
                 and p.get("strict_release8") is True and p.get("source_files_unchanged") is True
                 and p.get("model_inference") is False and p.get("actual_tokenizer_reexecuted") is False
                 and p.get("actual_tokenizer_receipt_replayed") is True
                 and p.get("actual_native_success_or_coordinates_authorized") is False
                 and p.get("original_protocol_gate_required_by_canonical") is True
                 and p.get("original_protocol_gate_invoked_here") is False
                 and p.get("case_count") == 37
                 and p.get("case_names_sha256") == "3655e4f03afb803a457c16c301c0655ace06973f4668af67acf0bcac851ce7d6"
                 and len(p.get("cases", [])) == 37 and all(x.get("passed") is True for x in p["cases"]),
                 "76 exact calendar grammar/budget regression differs")
            source_rows(p["source_inputs"], 28, 28)
            commands(p["commands"], ["old-compile","old-format","new-compile","new-format"], directory)
            count, assertions = 37, 37
        results[name] = {"path": str((directory/"RESULT.json").relative_to(out)),
                         "bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest(),
                         "cases":count,"assertions":assertions,"phone_operations":0,
                         "phone_qualified":False}
    report["phone076_integration_gates"] = results
