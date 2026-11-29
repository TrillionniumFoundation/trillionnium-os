"""Same-head qualification for the four new 76 Java/protocol integration gates."""
import hashlib
import importlib.util
import json
from pathlib import Path
import sys

from mobi047_startup_checks import need


def source082_runner_predecessor(raw):
    """Whole helper qualification only; current helper and producer are still executed."""
    need(type(raw) is bytes and len(raw) == 13337
         and hashlib.sha256(raw).hexdigest() == "0edbb24ff42ab877ed27bb66c26cefa86624b544a974a50c25c5f544630caa8f",
         "82 exact reviewed automatic runner source required")
    seams = [["        for rel,h in FIXED.items():","        source082_path=source/'tests/source082-qualification/predecessor.py'\n        source082_data=source/'tests/source082-qualification/source-splices.json'\n        need(sha(source082_path.read_bytes())=='1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87' and sha(source082_data.read_bytes())=='ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917',\n             'exact reviewed 082 whole-source qualification inputs required')\n        source082=load(source082_path,'source082_actual_qualification')\n        r['source082_qualification_inputs']=[ref(source082_path),ref(source082_data)]\n        for rel,h in FIXED.items():"],["                qualified,ui_proof=bundle_import_ui_predecessor(current)","                ui_prior,ui082_proof=source082.predecessor(current,\"MainActivity\")\n                qualified,ui_proof=bundle_import_ui_predecessor(ui_prior)\n                r[\"source082_UI_qualification\"]=ui082_proof"],["        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_current)","        guard_081,controller082_proof=source082.predecessor(guard_current,\"LocalTaskController\")\n        r[\"source082_Controller_qualification\"]=controller082_proof\n        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)"]]
    text = raw.decode("utf-8")
    for previous, current in reversed(seams):
        need(text.count(current) == 1, "82 unique runner inverse seam required")
        text = text.replace(current, previous, 1)
    prior = text.encode("utf-8")
    need(len(prior) == 12417
         and hashlib.sha256(prior).hexdigest() == "876c8761753a29fe2d2ba6f353badba2d4990621da47d568e1d08ad31ed4dd6f",
         "82 complete original automatic runner inverse required")
    for previous, current in seams:
        need(text.count(previous) == 1, "82 unique runner forward seam required")
        text = text.replace(previous, current, 1)
    need(text.encode("utf-8") == raw, "82 complete runner round trip required")
    return prior


def public_preview_runner_predecessor(raw):
    """Whole runner inverse only; current runtime methods still compile and execute."""
    need(type(raw) is bytes and len(raw)==14858
         and hashlib.sha256(raw).hexdigest()=="86225f59c5de5ee23170068a69c98554fd078d150f439273a0e73a41950b4f14",
         "exact current public Stage A runner source required")
    seams=[("        guard=query.java_block(guard_current,'static void requireLfm3VlToolsSelection(')\n", "        guard=query.java_block(guard_current,'static void requireLfm3VlToolsSelection(')\n        public_guard=query.java_block(guard_current,'private static void requirePublicPreviewToolsSelection(')\n        # Complete source083/source082 inverses above qualify the historical copy only.\n        # Both actual current runtime methods below remain the compiler input.\n        qualified_guard=query.java_block(guard_081,'static void requireLfm3VlToolsSelection(')\n"), ("        need(prior_guard.count(previous_tools)==1 and guard.count(current_tools)==1\n             and guard.replace(current_tools,previous_tools,1)==prior_guard,\n             'actual StageA guard may contain only the reviewed detail-scroll tool addition')\n", "        need(prior_guard.count(previous_tools)==1 and qualified_guard.count(current_tools)==1\n             and qualified_guard.replace(current_tools,previous_tools,1)==prior_guard,\n             'qualified historical StageA guard may contain only the reviewed detail-scroll tool addition')\n"), ("        write(replacement,('package org.trillionnium.hepta.local;\\nimport org.json.JSONObject;\\nfinal class LocalTaskController {\\n'+guard+'\\n}\\n').encode())\n", "        write(replacement,('package org.trillionnium.hepta.local;\\nimport org.json.JSONObject;\\nfinal class LocalTaskController {\\n'+public_guard+'\\n'+guard+'\\n}\\n').encode())\n        r['stage_A_public_guard']={'source':ref(guard_source),'method_bytes':len(public_guard.encode()),\n            'method_sha256':sha(public_guard.encode()),'method_body_verbatim':True,\n            'compiled_with_current_Lfm3_guard':True,'historical_java_not_compiled':True,'generated':ref(replacement)}\n")]
    text=raw.decode("utf-8")
    for previous,current in reversed(seams):
        need(text.count(current)==1,"unique public Stage A runner inverse seam required")
        text=text.replace(current,previous,1)
    prior=text.encode("utf-8")
    need(len(prior)==14126 and hashlib.sha256(prior).hexdigest()=="922ac9936ec4307d87ac7c809b62b875b81f02966c8adf16bf5d12fec3ae1f55",
         "complete original Stage A runner inverse required")
    for previous,current in seams:
        need(text.count(previous)==1,"unique public Stage A runner forward seam required")
        text=text.replace(previous,current,1)
    need(text.encode("utf-8")==raw,"complete public Stage A runner round trip required")
    return prior


def source083_runner_predecessor(raw):
    """Exact new qualification wrapper inverse; execute the actual current child."""
    raw=public_preview_runner_predecessor(raw)
    need(type(raw) is bytes and len(raw)==14126
         and hashlib.sha256(raw).hexdigest()=="922ac9936ec4307d87ac7c809b62b875b81f02966c8adf16bf5d12fec3ae1f55",
         "83 exact reviewed automatic runner source required")
    seams=[("        source082_path=source/'tests/source082-qualification/predecessor.py'\n", "        source083_path=source/'tests/source083-qualification/predecessor.py'\n        source083_data=source/'tests/source083-qualification/source-splices.json'\n        need(sha(source083_path.read_bytes())=='5c7053b8e0d6c14f1e9f0f4411e2f28c9ea2678e49d8a731d1d21916cefe83da'\n             and sha(source083_data.read_bytes())=='921e727d016e2e1cf8da854ba837138d014efaf77d633ec2b91a35788a43c4bc',\n             'exact reviewed 083 whole-source qualification inputs required')\n        source083=load(source083_path,'source083_actual_qualification')\n        r['source083_qualification_inputs']=[ref(source083_path),ref(source083_data)]\n        source082_path=source/'tests/source082-qualification/predecessor.py'\n"), ('        guard_081,controller082_proof=source082.predecessor(guard_current,"LocalTaskController")\n', '        guard_082,controller083_proof=source083.predecessor(guard_current,"LocalTaskController")\n        r["source083_Controller_qualification"]=controller083_proof\n        guard_081,controller082_proof=source082.predecessor(guard_082,"LocalTaskController")\n')]
    text=raw.decode("utf-8")
    for previous,current in reversed(seams):
        need(text.count(current)==1,"83 unique complete runner inverse seam required")
        text=text.replace(current,previous,1)
    prior=text.encode("utf-8")
    need(len(prior)==13337 and hashlib.sha256(prior).hexdigest()=="0edbb24ff42ab877ed27bb66c26cefa86624b544a974a50c25c5f544630caa8f",
         "83 complete original automatic runner inverse required")
    for previous,current in seams:
        need(text.count(previous)==1,"83 unique complete runner forward seam required")
        text=text.replace(previous,current,1)
    need(text.encode("utf-8")==raw,"83 complete runner round trip required")
    return source082_runner_predecessor(prior)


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
            source_rows(p["compile_inputs_before"], 166)
            need(sum(row["path"]==str(root/"src/org/trillionnium/hepta/local/NativeXiaomiPreviewNavigation.java")
                     for row in p["compile_inputs_before"])==1,
                 "83 original automatic fixture requires the actual preview helper dependency")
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
            def current_module(relative, module_name, expected_source=None, qualification=None):
                rows = [row for row in report["source_inputs"] if row["path"] == relative]
                need(len(rows) == 1, "80 exact guard proof source membership differs")
                source_path = root/relative
                source_raw = read(dict(path=str(source_path), bytes=source_path.stat().st_size,
                                       sha256=rows[0]["sha256"]))
                if expected_source is not None:
                    qualified = source_raw if qualification is None else qualification(source_raw)
                    need((len(qualified), hashlib.sha256(qualified).hexdigest()) == expected_source,
                         "80 exact reviewed guard source inverse helper differs")
                spec = importlib.util.spec_from_file_location(module_name, source_path)
                module = importlib.util.module_from_spec(spec)
                exec(compile(source_raw, str(source_path), "exec"), module.__dict__)
                return module, source_raw
            runner, runner_raw = current_module("tests/xiaomi-vl-auto/run_host.py", "outer_actual_stage_a",
                (12417, "876c8761753a29fe2d2ba6f353badba2d4990621da47d568e1d08ad31ed4dd6f"),
                source083_runner_predecessor)
            source082, source082_raw = current_module("tests/source082-qualification/predecessor.py",
                "outer_actual_source082_qualification",
                (1736, "1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87"))
            data_path = root/"tests/source082-qualification/source-splices.json"
            data_ref = dict(path=str(data_path), bytes=25294,
                sha256="ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917")
            read(data_ref)
            need(p.get("source082_qualification_inputs") == [
                dict(path=str(root/"tests/source082-qualification/predecessor.py"),
                     bytes=len(source082_raw), sha256=hashlib.sha256(source082_raw).hexdigest()),
                data_ref], "82 exact current qualification input closure differs")
            source083, source083_raw = current_module("tests/source083-qualification/predecessor.py",
                "outer_actual_source083_qualification",
                (2115,"5c7053b8e0d6c14f1e9f0f4411e2f28c9ea2678e49d8a731d1d21916cefe83da"))
            data083_ref=dict(path=str(root/"tests/source083-qualification/source-splices.json"),
                bytes=903109,sha256="921e727d016e2e1cf8da854ba837138d014efaf77d633ec2b91a35788a43c4bc")
            read(data083_ref)
            need(p.get("source083_qualification_inputs")==[
                dict(path=str(root/"tests/source083-qualification/predecessor.py"),
                     bytes=len(source083_raw),sha256=hashlib.sha256(source083_raw).hexdigest()),data083_ref],
                 "83 exact current qualification input closure differs")
            actual_source = read(guard["source"])
            source082_input, controller083_proof = source083.predecessor(actual_source,"LocalTaskController")
            need(controller083_proof==p.get("source083_Controller_qualification"),
                 "83 actual whole Controller inverse receipt differs")
            source081, controller082_proof = source082.predecessor(source082_input, "LocalTaskController")
            need(controller082_proof == p.get("source082_Controller_qualification"),
                 "82 actual whole Controller inverse receipt differs")
            ui_source = read(p["bundle_import_UI_source_proof"]["actual_source"])
            ui081, ui082_proof = source082.predecessor(ui_source, "MainActivity")
            unused_ui_prior, ui_proof = runner.bundle_import_ui_predecessor(ui081)
            need(ui082_proof == p.get("source082_UI_qualification")
                 and dict(ui_proof, actual_source=p["bundle_import_UI_source_proof"]["actual_source"])
                     == p["bundle_import_UI_source_proof"],
                 "82 actual whole UI inverse receipt differs")
            previous_source, source_proof = runner.detail_scroll_controller_predecessor(source081)
            need(source_proof == p.get("stage_A_detail_scroll_source_proof"),
                 "80 actual whole guard source inverse receipt differs")
            query, unused_query_raw = current_module("tests/web-flight/run_query_host_tests.py",
                                                     "outer_actual_stage_a_extractor")
            actual_method = query.java_block(actual_source, "static void requireLfm3VlToolsSelection(").encode("utf-8")
            public_method = query.java_block(actual_source, "private static void requirePublicPreviewToolsSelection(").encode("utf-8")
            public_guard = p["stage_A_public_guard"]
            need(public_guard.get("source") == guard["source"]
                 and public_guard.get("method_bytes") == len(public_method)
                 and public_guard.get("method_sha256") == hashlib.sha256(public_method).hexdigest()
                 and public_guard.get("method_body_verbatim") is True
                 and public_guard.get("compiled_with_current_Lfm3_guard") is True
                 and public_guard.get("historical_java_not_compiled") is True,
                 "public Stage A helper must be the full actual current method")
            generated_path = directory/"selection-guard/LocalTaskController.java"
            generated_source = (b"package org.trillionnium.hepta.local;\nimport org.json.JSONObject;\n"
                                b"final class LocalTaskController {\n"+public_method+b"\n"+actual_method+b"\n}\n")
            need(Path(public_guard["generated"]["path"]) == generated_path
                 and read(public_guard["generated"], directory) == generated_source
                 and sum(row["path"] == str(generated_path) for row in p["compile_inputs_before"]) == 1
                 and str(generated_path) in p["commands"][0]["argv"],
                 "public Stage A current two-method carrier must actually compile")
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
            source_rows(p["source_inputs"], 30, 30)
            # The actual 083 producer adds exactly its two whole-source qualification inputs.
            compact_source_names = {
                "src/org/trillionnium/hepta/local/NativeAppGoal.java",
                "src/org/trillionnium/hepta/local/NativeCalendarDateIntent.java",
                "src/org/trillionnium/hepta/local/NativeCalendarDateProtocol.java",
                "tests/action-grammar/gbnf_recognizer.py",
                "tests/native-calendar-compact/DERIVATION.json",
                "tests/native-calendar-compact/actual75/decision.gbnf",
                "tests/native-calendar-compact/actual75/native-result.json",
                "tests/native-calendar-compact/actual75/prompt.txt",
                "tests/native-calendar-compact/actual75/raw.txt",
                "tests/native-calendar-compact/actual75/request.json",
                "tests/native-calendar-compact/actual75/system.txt",
                "tests/native-calendar-compact/run_host.py",
                "tests/native-calendar-compact/tokenizer/MANIFEST.json",
                "tests/native-calendar-compact/tokenizer/MODEL-TRANSFER.json",
                "tests/native-calendar-compact/tokenizer/OFFICIAL-MODEL-API.json",
                "tests/native-calendar-compact/tokenizer/PROBE-OUTPUT.ndjson",
                "tests/native-calendar-compact/tokenizer/PROBE.json",
                "tests/native-calendar-compact/tokenizer/RESULT.json",
                "tests/native-calendar-compact/tokenizer/TOKENIZER-OUTPUT.ndjson",
                "tests/native-calendar-compact/tokenizer/VECTORS.json",
                "tests/native-calendar-compact/tokenizer/compile.stderr",
                "tests/native-calendar-compact/tokenizer/compile.stdout",
                "tests/native-calendar-compact/tokenizer/tokenize.stderr",
                "tests/native-calendar-compact/tokenizer/tokenize_batch.cpp",
                "tests/native-calendar-compact/tokenizer/tokenizer_budget_host.py",
                "tests/native-calendar-date-protocol/NativeCalendarDateProtocolHostTest.java",
                "tests/native-calendar-projection/CALENDAR-PRODUCTION-DELTA.json",
                "tests/native-calendar-projection/production_predecessor.py",
                "tests/source083-qualification/predecessor.py",
                "tests/source083-qualification/source-splices.json",
            }
            need({str(Path(row["path"]).relative_to(root)) for row in p["source_inputs"]}
                 == compact_source_names and p["source_inputs"] == p.get("source_inputs_after"),
                 "83 exact original compact inputs plus current qualification closure differ")
            commands(p["commands"], ["old-compile","old-format","new-compile","new-format"], directory)
            count, assertions = 37, 37
        results[name] = {"path": str((directory/"RESULT.json").relative_to(out)),
                         "bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest(),
                         "cases":count,"assertions":assertions,"phone_operations":0,
                         "phone_qualified":False}
    report["phone076_integration_gates"] = results
