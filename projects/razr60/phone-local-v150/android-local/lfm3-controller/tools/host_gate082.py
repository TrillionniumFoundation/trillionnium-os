"""Read the actual new 082 gate products inside the canonical source/output scope."""
import hashlib,json
from pathlib import Path

def need(ok,why):
    if not ok:raise RuntimeError(why)

def _scope(root,out,java_home,json_jar,source_inputs):
    outer={r["path"]:r["sha256"] for r in source_inputs}
    tools={java_home/"bin/java",java_home/"bin/javac",java_home/"lib/modules",java_home/"lib/ct.sym",json_jar}
    def checked(row,where="either"):
        p=Path(row["path"]);need(p.is_absolute() and p.resolve()==p and not p.is_symlink(),"canonical gate path differs")
        inside_source=root in p.parents;inside_output=out in p.parents
        need((inside_source if where=="source" else inside_output if where=="output" else inside_source or inside_output or p in tools),"canonical gate input escaped source/output")
        data=p.read_bytes()
        need(type(row["bytes"]) is int and len(data)==row["bytes"] and hashlib.sha256(data).hexdigest()==row["sha256"],"canonical gate exact bytes differ: "+str(p))
        if inside_source:need(outer.get(str(p.relative_to(root)))==row["sha256"],"new gate source absent from canonical inputs")
        return data
    return checked

def notes(root,out,java_home,json_jar,source_inputs):
    gate=out/"notes-fixed-intent-fresh";path=gate/"RESULT.json";raw=path.read_bytes();v=json.loads(raw)
    checked=_scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.notes-fixed-intent-fresh.host.v1" and v.get("all_pass") is True
         and v.get("compile_only") is False and v.get("unfixed_baseline_expected") is False and v.get("phone_operations")==0
         and v.get("android_framework_and_native_are_host_ports") is True
         and v.get("source_unchanged") is True and v.get("compiler_inputs_unchanged") is True
         and v.get("case_count")==49 and v.get("assertions")==595
         and [s.get("name") for s in v.get("stages",[])]==["compile","actual-production"]
         and all(s.get("returncode")==0 for s in v["stages"]),"current Notes fresh mechanism gate differs")
    before=json.loads(checked(v["source_before"],"output"));after=json.loads(checked(v["source_after"],"output"))
    need(before==after and before,"Notes full source before/after differs")
    for row in before:checked(row,"source")
    compiler=json.loads(checked(v["compiler_inputs"],"output"));need(compiler,"Notes compiler inputs missing")
    for row in compiler:checked(row)
    compiled={row["path"] for row in compiler}
    for name in ("LocalTaskController.java","RuntimeInferenceAdapter.java"):
        need(str(root/"src/org/trillionnium/hepta/local"/name) in compiled,"actual full Notes producer missing from compiler")
    extraction=json.loads(checked(v["extraction"],"output"))
    need(extraction.get("phone_operations") is False and extraction.get("native_inference") is False,"Notes port boundary differs")
    cases=json.loads(checked(v["cases"],"output"))
    need(cases.get("schema")=="hepta.notes-fresh-mechanism-cases.v1" and cases.get("passed") is True
         and cases.get("case_count")==49 and cases.get("assertions")==595
         and len(cases.get("cases",[]))==49 and all(r.get("passed") is True for r in cases["cases"])
         and cases.get("phone_operations")==0 and cases.get("native_inference") is False
         and cases.get("business_success") is False,"Notes current cases differ")
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="notes-fixed-intent-fresh/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=49,assertions=595,phone_operations=0,business_verified=False)

def calendar(root,out,java_home,json_jar,source_inputs):
    gate=out/"native-calendar-crop-candidates";path=gate/"RESULT.json";raw=path.read_bytes();v=json.loads(raw)
    checked=_scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.calendar-crop-candidates.focus.v1" and v.get("all_pass") is True
         and v.get("phone_operations")==0 and v.get("model_executions")==0
         and v.get("date_selection_verified") is False and v.get("business_verified") is False
         and v.get("actual_android_platform_tested") is False and v.get("synthetic_pixel_capture") is False
         and v.get("synthetic_model_proposals") is True and v.get("synthetic_lifecycle_authority") is True
         and v.get("source_root")==str(root) and v.get("base_source")==str(root)
         and v.get("source_inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("source_inputs_before")==v.get("source_inputs_after") and v.get("tools_before")==v.get("tools_after")
         and v.get("case_count")==38 and v.get("checks")==1852 and len(v.get("cases",[]))==38
         and all(r.get("passed") is True for r in v["cases"])
         and [s.get("stage") for s in v.get("stages",[])]==["compile_current_production","actual_full_census_pixel_producer"]
         and all(s.get("exit_code")==0 for s in v["stages"]),"current calendar crop candidate gate differs")
    need(Path(v["base_gate"]["path"])==out/"native-calendar-projection/RESULT.json","same canonical projection gate required")
    base=json.loads(checked(v["base_gate"],"output"))
    need(base.get("all_pass") is True and base.get("source_inputs_unchanged") is True and base.get("tools_unchanged") is True,"actual same-source base projection gate differs")
    need(v.get("source_closure") and v.get("base_class_files") and v.get("class_files"),"calendar source/class closure missing")
    for pair in v["source_closure"]:
        checked(pair["base"],"source");checked(pair["current"],"source")
        need(pair["base"]==pair["current"],"canonical calendar base must be this same source")
    for row in v["source_inputs_before"]:checked(row,"source")
    for row in v["tools_before"]:checked(row)
    for row in v["base_class_files"]+v["class_files"]:checked(row,"output")
    producer=json.loads(checked(v["producer"],"output"))
    need(producer.get("checks")==1852 and producer.get("actual_source_and_crop_pngs_used") is True
         and producer.get("actual_source_admission_age_ms")==1802
         and producer.get("original_raw_refusal")=="model rectangle lies outside the exact crop"
         and producer.get("date_selection_verified") is False and producer.get("synthetic_lifecycle_authority") is True,
         "calendar actual census/crop producer evidence differs")
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="native-calendar-crop-candidates/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=38,assertions=1852,phone_operations=0,model_executed=False,date_selection_verified=False,business_verified=False)

def initial_diagnostics(root,out,java_home,json_jar,source_inputs):
    gate=out/"native-xiaomi-initial-census-diagnostics";path=gate/"RESULT.json";raw=path.read_bytes();v=json.loads(raw)
    checked=_scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.xiaomi-initial-census-diagnostic-latch.host.v1" and v.get("all_pass") is True
         and v.get("case_count")==69 and v.get("assertions")==397 and v.get("phone_operations")==0
         and v.get("android_execution") is False and v.get("business_completion_verified") is False
         and v.get("original082_baseline_requested") is False
         and v.get("additional_node_samples")==0 and v.get("inputs_unchanged") is True and v.get("tools_unchanged") is True
         and v.get("input_before")==v.get("input_after") and v.get("tools_before")==v.get("tools_after")
         and [s.get("name") for s in v.get("stages",[])]==["compile","cases"]
         and all(s.get("exit_code")==0 for s in v["stages"]),"Xiaomi initial diagnostic gate differs")
    for row in v["input_before"]:checked(row,"source")
    for row in v["tools_before"]:checked(row)
    for row in v["generated_sources"]+v["classes"]:checked(row,"output")
    extraction=json.loads(checked(v["extraction"],"output"))
    need(extraction.get("recording_methods_and_census_adapter_verbatim") is True
         and extraction.get("current_full_tracker_compiled") is True
         and extraction.get("framework_reads_in_new_methods") is False
         and extraction.get("owner_method_executed") is True
         and extraction.get("original_note_to_recording_caller_tail_executed") is True
         and extraction.get("original_initial_owner_executed") is True
         and extraction.get("original_baseline_compiled") is False
         and set(extraction.get("methods",{}))=={"native_census","watermark","sample","stale","initial_owner","home_owner",
             "note_short","note_typed","note_full","event_watermark","reject_post_effect","clear_home","diagnostic_owner","stale_caller"},
         "Xiaomi actual current diagnostic extraction differs")
    combined=extraction.get("integrated_source_qualification",{});repair=extraction.get("repair_proof",{})
    actual=(root/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java").read_bytes()
    need(combined.get("scope")=="service_xiaomi" and combined.get("current")==dict(bytes=len(actual),sha256=hashlib.sha256(actual).hexdigest())
         and combined.get("previous")==dict(bytes=924526,sha256="f5afc175e8202613882a51051eb8e1e7bbf1ad2b9ebd2a9e6f3b84e1f580829e")
         and combined.get("whole_source_inverse_verified") is True and combined.get("whole_round_trip_verified") is True
         and combined.get("proof_copy_only") is True and combined.get("actual_current_source_compiled") is True
         and repair.get("applied") is True and repair.get("whole_inverse") is True and repair.get("proof_copy_only") is True
         and repair.get("base_sha256")=="6b49cc3109a4f38ee8eaa0d7214e79612de5cf6e12f4294f840d5cb350f6474c"
         and repair.get("candidate_sha256")=="f5afc175e8202613882a51051eb8e1e7bbf1ad2b9ebd2a9e6f3b84e1f580829e",
         "Xiaomi current combined whole-source qualification differs")
    # Current owner/reset are independently bound to the complete current Service
    # and to the exact generated source present in the real compiler invocation.
    service_path=root/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
    need(sum(Path(r["path"])==service_path for r in v["input_before"])==1,
         "Xiaomi actual complete Service absent from executed inputs")
    generated_path=gate/"generated/InitialDiagnosticServiceHost.java"
    generated_rows=[r for r in v["generated_sources"] if Path(r["path"])==generated_path]
    need(len(generated_rows)==1 and str(generated_path) in v["stages"][0]["argv"],
         "Xiaomi actual method carrier absent from compiler invocation")
    generated=checked(generated_rows[0],"output")
    method_pins=(
        ("home_owner",b"    private boolean xiaomiHomeOwner(ObservationRequest request){",
         3050,"21028bd4657880fd2a21a0b1d76a075310b48c21dafb923252e883ca4f09186f"),
        ("clear_home",b"        synchronized void clearXiaomiHomeSample(){",
         175,"73e900748a49291a4cf8080511950aee59aadb6b18382a6be614bf23896fa42a"))
    for name,anchor,size,digest in method_pins:
        need(actual.count(anchor)==1,"Xiaomi current method anchor differs: "+name)
        first=actual.index(anchor);method=actual[first:first+size]
        pin=dict(bytes=size,sha256=digest)
        need(len(method)==size and method.endswith(b"}")
             and hashlib.sha256(method).hexdigest()==digest
             and extraction["methods"][name]==pin and generated.count(method)==1,
             "Xiaomi actual complete method/compiled carrier differs: "+name)
        if name=="home_owner":
            need(extraction.get("actual_current_owner_method")==pin,
                 "Xiaomi current owner metadata differs from executed method")
    historical_owner=extraction.get("unchanged_owner_method",{})
    need(set(historical_owner)=={"bytes","sha256","proof_copy_only"}
         and type(historical_owner.get("bytes")) is int and historical_owner["bytes"]>0
         and historical_owner.get("sha256")=="79197a3a22b71ab0a9ab58b6fcc0631896190ed27cea5f4615ce1e3b55c98964"
         and historical_owner.get("proof_copy_only") is True,
         "Xiaomi historical owner is proof-copy metadata only")
    cases=json.loads(checked(v["cases"],"output"))
    need(cases.get("all_pass") is True and cases.get("cases")==69 and cases.get("assertions")==397
         and len(cases.get("case_names",[]))==69 and len(set(cases["case_names"]))==69,
         "Xiaomi actual diagnostic cases differ")
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="native-xiaomi-initial-census-diagnostics/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=69,assertions=397,phone_operations=0,business_fix_claimed=False)

def mobi_admission(root,out,java_home,json_jar,source_inputs):
    """Consume the separately executed actual adapter diagnostic gate."""
    gate=out/"mobi047-admission-diagnostics";path=gate/"RESULT.json";raw=path.read_bytes();v=json.loads(raw)
    checked=_scope(root,out,java_home,json_jar,source_inputs)
    need(v.get("schema")=="hepta.mobi047.adapter-host.v1" and v.get("all_pass") is True
         and v.get("actual_adapter_executed") is True and v.get("exact_engine_lease_members") is True
         and v.get("strict_release8") is True and v.get("lint")=="-Xlint:all"
         and v.get("supplemental_serial_lint_boundary") is False and v.get("source_inputs_unchanged") is True
         and type(v.get("case_count")) is int and v["case_count"]==22
         and type(v.get("assertions")) is int and v["assertions"]==192
         and v.get("case_names_sha256")=="287cf75fd2c62269060939af5b18a931943704b01f7b649d93d8eefd845c6143"
         and type(v.get("phone_operations")) is int and v["phone_operations"]==0
         and v.get("native_model_executed") is False and v.get("native_process_launched") is False
         and v.get("android_runtime") is False and v.get("kernel_generation_absence_proven") is False,
         "actual Mobi admission diagnostic gate differs")
    production=["ConservativeTokenBudget","LocalInference","LocalModelEngine","LocalRuntimeConfig",
        "LocalTaskController","MemoryAvailability","Mobi047Assets","Mobi047Contract","Mobi047ControlPipe",
        "Mobi047InferenceAdapter","Mobi047Pins","Mobi047ProcessSession","MobiMindContract","MobiMindPins",
        "MobiMindPrivateFiles","ModelFileVerifier","ModelProfile","OwnedWorkerCancellation",
        "RuntimeConfigTransaction","TaskCancellationQueue","WarmProcessSession","WorkerGenerationProof"]
    source_members={root/"src/org/trillionnium/hepta/local"/(name+".java") for name in production}
    source_members.update(root/name for name in (
        "tests/mobi047-admission-diagnostics-082/Mobi047AdapterHostTest.java",
        "tests/mobi047-admission-diagnostics-082/run_host.py",
        "tests/qualification-scope/fixtures/android/system/ErrnoException.java",
        "tests/qualification-scope/fixtures/android/system/Os.java",
        "tests/qualification-scope/fixtures/android/system/OsConstants.java",
        "tests/qualification-scope/fixtures/android/system/StructStat.java",
        "tests/vlm-adapter/GenerationScopeFixture.java.inc",
        "tests/vlm-adapter/ObservationModeFixture.java.inc","tests/vlm-adapter/run_host.py"))
    generated_names=("android/app/ActivityManager.java","android/content/Context.java",
        "android/content/pm/ApplicationInfo.java","android/content/pm/PackageInfo.java",
        "android/content/pm/PackageManager.java","android/graphics/Bitmap.java","android/graphics/BitmapFactory.java",
        "android/os/Debug.java","android/os/Looper.java","android/os/ParcelFileDescriptor.java",
        "android/os/Process.java","android/os/SystemClock.java","android/system/ErrnoException.java",
        "android/system/Os.java","android/system/OsConstants.java","android/system/StructStat.java",
        "org/trillionnium/hepta/local/DecisionGrammar.java","org/trillionnium/hepta/local/LocalModelEngine.java",
        "org/trillionnium/hepta/local/LocalProbeApplication.java","org/trillionnium/hepta/local/OwnedGenerationScope.java",
        "org/trillionnium/hepta/local/RuntimeConfigTransaction.java")
    generated_members={gate/"fixture"/name for name in generated_names}
    expected=source_members|generated_members|{json_jar}
    rows=v.get("source_inputs",[])
    need(type(rows) is list and len(rows)==53 and len({r.get("path") for r in rows})==53
         and {Path(r["path"]) for r in rows}==expected,"Mobi diagnostic complete 53-member input set differs")
    for row in rows:checked(row,"source" if Path(row["path"]) in source_members else "either")
    commands=v.get("commands",[])
    need(type(commands) is list and [r.get("name") for r in commands]==["compile","lifecycle"]
         and all(type(r.get("returncode")) is int and r["returncode"]==0 for r in commands),
         "Mobi diagnostic actual compiler/executable order differs")
    command_outputs=[]
    for command in commands:
        for stream in ("stdout","stderr"):
            p=gate/(command["name"]+"."+stream);data=p.read_bytes()
            row=dict(path=str(p),bytes=len(data),sha256=command[stream+"_sha256"])
            checked(row,"output");command_outputs.append(row)
    cases_path=gate/"CASES.json";cases_raw=cases_path.read_bytes();cases=json.loads(cases_raw)
    case_rows=cases.get("cases",[])
    need(cases.get("all_pass") is True and type(case_rows) is list and len(case_rows)==22
         and len({r.get("name") for r in case_rows})==22 and all(r.get("passed") is True for r in case_rows)
         and type(cases.get("assertions")) is int and cases["assertions"]==192
         and sum(r["assertions"] for r in case_rows)==192
         and hashlib.sha256("\n".join(r["name"] for r in case_rows).encode()).hexdigest()==v["case_names_sha256"]
         and type(cases.get("phone_operations")) is int and cases["phone_operations"]==0
         and cases.get("native_model_executed") is False and cases.get("native_process_launched") is False
         and cases.get("kernel_generation_absence_proven") is False,
         "Mobi diagnostic original and added case results differ")
    console_source='        System.out.println("Mobi047AdapterHostTest PASS "+cases.size()+" cases / "+assertions+" assertions; host fixtures only; no native child launched");'
    need((root/"tests/mobi047-admission-diagnostics-082/Mobi047AdapterHostTest.java").read_text().count(console_source)==1,
         "Mobi diagnostic original console producer differs")
    console=("Mobi047AdapterHostTest PASS "+str(len(case_rows))+" cases / "+str(cases["assertions"])+
             " assertions; host fixtures only; no native child launched\n").encode("utf-8")
    need((gate/"lifecycle.stdout").read_bytes()==console,
         "Mobi diagnostic full console counts differ from structured case results")
    extraction_path=gate/"EXTRACTION.json";extraction_raw=extraction_path.read_bytes();extraction=json.loads(extraction_raw)
    full_classes=set(production)-{"LocalModelEngine","LocalTaskController","RuntimeConfigTransaction"}
    need(extraction.get("schema")=="hepta.mobi047.adapter-extraction.v1"
         and set(extraction.get("actual_full_classes",[]))==full_classes
         and len(extraction.get("actual_full_classes",[]))==len(full_classes)
         and extraction.get("mobi_adapter_unmodified") is True and extraction.get("adapter_code_rewritten") is False
         and extraction.get("native_inference_executed") is False and extraction.get("generation_cleanup_kernel_proven") is False,
         "Mobi diagnostic current full producer extraction differs")
    for field,name in (("engine_source_sha256","LocalModelEngine"),("controller_source_sha256","LocalTaskController")):
        need(extraction.get(field)==hashlib.sha256((root/"src/org/trillionnium/hepta/local"/(name+".java")).read_bytes()).hexdigest(),
             "Mobi diagnostic original engine/controller source differs")
    generated=extraction.get("generated_files",{})
    all_generated=generated_members|{gate/"fixture/org/trillionnium/hepta/local/ObservationModeHostTest.java"}
    need(type(generated) is dict and {gate/name for name in generated}==all_generated
         and set((gate/"fixture").rglob("*.java"))==all_generated,
         "Mobi diagnostic complete generated Java closure differs")
    for name,digest in generated.items():
        p=gate/name;data=p.read_bytes();checked(dict(path=str(p),bytes=len(data),sha256=digest),"output")
    cases_ref=dict(path=str(cases_path),bytes=len(cases_raw),sha256=hashlib.sha256(cases_raw).hexdigest())
    extraction_ref=dict(path=str(extraction_path),bytes=len(extraction_raw),sha256=hashlib.sha256(extraction_raw).hexdigest())
    checked(cases_ref,"output");checked(extraction_ref,"output")
    return dict(path="mobi047-admission-diagnostics/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=22,assertions=192,actual_adapter_executed=True,source_inputs=53,
                cases_ref=cases_ref,extraction_ref=extraction_ref,command_outputs=command_outputs,
                phone_operations=0,native_model_executed=False,native_process_launched=False,business_verified=False)
