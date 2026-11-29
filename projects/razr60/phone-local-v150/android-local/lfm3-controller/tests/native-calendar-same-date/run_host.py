#!/usr/bin/env python3
"""Whole Session, exact LTC routing predicate, original Back/receipt/FORM consumers.

The exact predecessor is restored by the published two-source inverse. Android
observation, installed identity, clock and action receipts are synthetic ports.
No model, Android service, broker, input or successful flight query is executed.
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import stat
import subprocess
import sys
import time

sys.dont_write_bytecode = True

def sha(raw):
    return hashlib.sha256(raw).hexdigest()

def record(path):
    p = Path(path).resolve()
    raw = p.read_bytes()
    return dict(path=str(p), bytes=len(raw), sha256=sha(raw), mode=stat.S_IMODE(p.stat().st_mode))

def module(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    value = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(value)
    return value

def predicate(raw):
    text = raw.decode("utf-8")
    start = "    private boolean nativeCalendarRoundRequested("
    stop = "    void requireNativeCalendarModelSource("
    if text.count(start) != 1 or text.count(stop) != 1:
        raise RuntimeError("one exact production calendar predicate required")
    a = text.index(start)
    b = text.index(stop, a)
    return text[a:b]

def composite_predecessor(raw, item):
    current=item["current"]
    if type(raw) is not bytes or len(raw)!=current["bytes"] or sha(raw)!=current["sha256"]:
        raise RuntimeError("exact complete combined same-date source required")
    text=raw.decode("utf-8")
    for row in reversed(item["splices"]):
        if text.count(row["after"])!=1:raise RuntimeError("unique composite inverse seam required")
        text=text.replace(row["after"],row["before"],1)
    prior=text.encode("utf-8")
    if len(prior)!=item["previous"]["bytes"] or sha(prior)!=item["previous"]["sha256"]:
        raise RuntimeError("complete original e1f successor required")
    for row in item["splices"]:
        if text.count(row["before"])!=1:raise RuntimeError("unique composite forward seam required")
        text=text.replace(row["before"],row["after"],1)
    if text.encode("utf-8")!=raw:raise RuntimeError("whole combined source roundtrip required")
    return prior

def main():
    p = argparse.ArgumentParser(description=__doc__)
    for key in ("source", "output", "java-home", "json-jar"):
        p.add_argument("--" + key, required=True, type=Path)
    args = p.parse_args()
    source, out, jdk, jar = (getattr(args, k).resolve() for k in ("source", "output", "java_home", "json_jar"))
    if out.exists() or source in out.parents:
        raise RuntimeError("fresh output outside source required")
    out.mkdir(parents=True, mode=0o700)
    tests = source / "tests/native-calendar-same-date"
    delta_path = tests / "SOURCE-DELTA.json"
    template_path = tests / "ControllerPredicateHost.template"
    test_path = tests / "CalendarSameDateHostTest.java"
    fixture_path = source / "tests/native-calendar-date-session/NativeCalendarDateSessionHostTest.java"
    closure_path = source / "tests/native-search-planning/host_closure.py"
    closure = module(closure_path, "same_date_actual_host_closure")
    if sha(jar.read_bytes()) != closure.JSON_SHA:
        raise RuntimeError("pinned actual org.json jar required")
    delta = json.loads(delta_path.read_text())
    if delta["base_head"] != "53dec89d937022fd69daccdba6186807a47fd2d4":
        raise RuntimeError("exact reviewed predecessor required")
    composite_path=tests/"COMPOSITE-SOURCE-INVERSE.json"
    composite_raw=composite_path.read_bytes()
    if sha(composite_raw)!="af6330e6cca5179459524a119ea8bb5bffc419e903cd21a93a6c14c44b27d023":raise RuntimeError("exact combined same-date proof data required")
    composite=json.loads(composite_raw)
    if (composite.get("schema")!="hepta.same-date.final-composition-proof.v1"
            or composite.get("original_successor_head")!="e1f692ba2d0fd86854c9c1c9e1582b3718fee465"
            or set(composite["files"])!={item["path"] for item in delta["edits"]}):
        raise RuntimeError("closed original two-source projection required")
    original = {}
    for item in delta["edits"]:
        path = source / item["path"]
        actual_raw = path.read_bytes()
        raw = composite_predecessor(actual_raw,composite["files"][item["path"]])
        if sha(raw) != item["successor_sha256"]:
            raise RuntimeError("candidate full production bytes differ: " + item["path"])
        before, after = item["before"].encode(), item["after"].encode()
        if raw.count(after) != 1:
            raise RuntimeError("nonunique source inverse")
        old = raw.replace(after, before, 1)
        if sha(old) != item["original_sha256"] or old.count(before) != 1 or old.replace(before, after, 1) != raw:
            raise RuntimeError("complete predecessor inverse/forward mismatch")
        original[item["path"]] = old
    nas_name = "src/org/trillionnium/hepta/local/NativeAppSession.java"
    ltc_name = "src/org/trillionnium/hepta/local/LocalTaskController.java"
    if set(original) != {nas_name, ltc_name}:
        raise RuntimeError("only reviewed two production files may be derived")
    template = template_path.read_text()
    if template.count("@PREDICATE@") != 1:
        raise RuntimeError("one exact predicate template marker required")
    env = dict(os.environ)
    env["PATH"] = str(jdk / "bin") + ":/usr/bin:/bin"
    env["PYTHONDONTWRITEBYTECODE"] = "1"
    for key in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH"):
        env.pop(key, None)
    tool_paths = [jdk/"bin/java", jdk/"bin/javac", jdk/"lib/modules", jdk/"lib/ct.sym", jar, Path(sys.executable).resolve()]
    tools_before = [record(x) for x in tool_paths]
    initial = [source/nas_name, source/ltc_name, delta_path, composite_path, template_path, test_path, fixture_path, closure_path, Path(__file__).resolve()]
    sources = {str(x.resolve()):record(x) for x in initial}
    report = dict(schema="hepta.calendar-same-date-host.v1", all_pass=False,
        source=str(source), output=str(out), base_head=delta["base_head"],
        production_complete_inverse_forward_verified=True, stages=[], modes={},
        complete_composite_source_projection=record(composite_path),
        original_e1f_successor_then_original53dec_baseline_restored=True,
        candidate_whole_session_compiled_from_actual_current_source=True,
        full_android_controller_executed=False, exact_controller_predicate_executed=True,
        actual_whole_session_executed=True, synthetic_android_observation_clock_installation_action_receipts=True,
        phone_operations=0, model_executions=0, private_calendar_permit_issued=False,
        date_selected_on_phone=False, flight_query_or_business_verified=False,
        started_unix=time.time(), tools_before=tools_before)
    try:
        for mode in ("baseline", "candidate"):
            arm = out / mode
            arm.mkdir(mode=0o700)
            paths, provenance = closure.prepare(source, arm/"closure", (fixture_path, test_path))
            extras = [source/("src/org/trillionnium/hepta/local/"+name+".java") for name in ("VlmPins",)]
            paths = list(dict.fromkeys(paths + extras))
            for info in provenance["production_inputs"]:
                path = Path(info["path"]).resolve()
                current = record(path)
                if current["sha256"] != info["sha256"] or current["bytes"] != info["bytes"]:
                    raise RuntimeError("closure input changed during preparation")
                if str(path) in sources and sources[str(path)] != current:
                    raise RuntimeError("earlier source input changed")
                sources[str(path)] = current
            for path in extras:
                sources[str(path.resolve())] = record(path)
            actual_dir = arm/"actual"
            actual_dir.mkdir()
            ltc = (source/ltc_name).read_bytes()
            if mode == "baseline":
                old_nas = actual_dir/"NativeAppSession.java"
                old_nas.write_bytes(original[nas_name])
                paths = [old_nas if p.resolve() == (source/nas_name).resolve() else p for p in paths]
                ltc = original[ltc_name]
            method = predicate(ltc)
            body_path = actual_dir/"nativeCalendarRoundRequested.txt"
            body_path.write_text(method)
            probe = actual_dir/"CalendarSameDateControllerProbe.java"
            probe.write_text(template.replace("@PREDICATE@", method))
            paths.append(probe)
            classes = arm/"classes"
            classes.mkdir()
            mode_report = dict(closure=provenance, exact_predicate=record(body_path),
                generated_probe=record(probe), full_controller_source_sha256=sha(ltc),
                complete_compile_inputs=[record(x) for x in paths])
            report["modes"][mode] = mode_report
            commands = [
                ("compile", [jdk/"bin/javac", "--release", "8", "-encoding", "UTF-8", "-proc:none", "-Xlint:all,-options",
                    "-Werror", "-cp", jar, "-d", classes, *paths]),
                ("cases", [jdk/"bin/java", "-Djava.awt.headless=true", "-cp", str(classes)+os.pathsep+str(jar),
                    "org.trillionnium.hepta.local.CalendarSameDateHostTest", arm, mode])]
            for name, argv in commands:
                started = time.monotonic()
                run = subprocess.run(list(map(str, argv)), cwd=arm, env=env, capture_output=True, timeout=120)
                stdout, stderr = arm/(name+".stdout"), arm/(name+".stderr")
                stdout.write_bytes(run.stdout); stderr.write_bytes(run.stderr)
                report["stages"].append(dict(mode=mode, name=name, argv=list(map(str,argv)), cwd=str(arm),
                    exit_code=run.returncode, elapsed_seconds=time.monotonic()-started,
                    stdout=record(stdout), stderr=record(stderr)))
                if run.returncode:
                    raise RuntimeError("actual "+mode+" "+name+" failed")
            cases = json.loads((arm/"CASES.json").read_text())
            mode_report["cases"] = cases
            if cases["all_pass"] is not True or cases["cases"] != (3 if mode=="baseline" else 16):
                raise RuntimeError("exact necessary case count or verdict differs")
            if cases["phone_operations"] != 0 or cases["model_executions"] != 0:
                raise RuntimeError("host-only boundary differs")
        report["all_pass"] = True
    except Exception as failure:
        report["error"] = type(failure).__name__+": "+str(failure)
        for mode in ("baseline", "candidate"):
            case_path=out/mode/"CASES.json"
            if case_path.exists():
                report["modes"].setdefault(mode,{})["cases"]=json.loads(case_path.read_text())
    finally:
        report["source_inputs_before"] = list(sources.values())
        report["source_inputs_after"] = [record(path) for path in sources]
        report["tools_after"] = [record(path) for path in tool_paths]
        report["source_inputs_unchanged"] = report["source_inputs_before"] == report["source_inputs_after"]
        report["tools_unchanged"] = report["tools_before"] == report["tools_after"]
        report["all_pass"] = report["all_pass"] and report["source_inputs_unchanged"] and report["tools_unchanged"]
        report["finished_unix"] = time.time()
        report["artifacts"] = [record(path) for path in sorted(out.rglob("*")) if path.is_file() and path.name!="RESULT.json"]
        (out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps(dict(all_pass=report["all_pass"], error=report.get("error"),
        cases={k:{"cases":v.get("cases",{}).get("cases"),"assertions":v.get("cases",{}).get("assertions")}
               for k,v in report["modes"].items()}, result=record(out/"RESULT.json"))))
    return 0 if report["all_pass"] else 1

if __name__=="__main__":
    raise SystemExit(main())
