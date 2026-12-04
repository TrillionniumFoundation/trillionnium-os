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
         and v.get("compile_only") is False and v.get("phone_operations")==0
         and v.get("android_framework_and_native_are_host_ports") is True
         and v.get("source_unchanged") is True and v.get("compiler_inputs_unchanged") is True
         and v.get("case_count")==38 and v.get("assertions")==383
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
         and cases.get("case_count")==38 and cases.get("assertions")==383
         and len(cases.get("cases",[]))==38 and all(r.get("passed") is True for r in cases["cases"])
         and cases.get("phone_operations")==0 and cases.get("native_inference") is False
         and cases.get("business_success") is False,"Notes current cases differ")
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="notes-fixed-intent-fresh/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=38,assertions=383,phone_operations=0,business_verified=False)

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
    need(v.get("schema")=="hepta.xiaomi-initial-census-diagnostics.host.v1" and v.get("all_pass") is True
         and v.get("case_count")==29 and v.get("assertions")==154 and v.get("phone_operations")==0
         and v.get("android_execution") is False and v.get("business_completion_verified") is False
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
         and extraction.get("owner_method_executed") is False
         and set(extraction.get("methods",{}))=={"native_census","watermark","sample","stale"},
         "Xiaomi actual current diagnostic extraction differs")
    cases=json.loads(checked(v["cases"],"output"))
    need(cases.get("all_pass") is True and cases.get("cases")==29 and cases.get("assertions")==154
         and len(cases.get("case_names",[]))==29 and len(set(cases["case_names"]))==29,
         "Xiaomi actual diagnostic cases differ")
    for stage in v["stages"]:
        for key in ("stdout","stderr"):checked(stage[key],"output")
    return dict(path="native-xiaomi-initial-census-diagnostics/RESULT.json",bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest(),
                cases=29,assertions=154,phone_operations=0,business_fix_claimed=False)
