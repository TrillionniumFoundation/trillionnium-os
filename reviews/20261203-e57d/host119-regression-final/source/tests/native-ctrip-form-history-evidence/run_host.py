#!/usr/bin/env python3
"""Run actual ordinary FORM evidence serialization with production full-census replay.
Only the Android request/Graph objects and work-guard scheduler are host ports.
The actual service retention/publisher bodies, complete Snapshot, FORM predicate,
immutable-value copier and original create-only/file hash sequence execute.
"""
import argparse,hashlib,importlib.util,json,os
from pathlib import Path
HERE=Path(__file__).resolve().parent
PKG=Path("src/org/trillionnium/hepta/local")
def meta(path):
    p=Path(path);b=p.read_bytes()
    return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def load(path,name):
    s=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def main():
    ap=argparse.ArgumentParser()
    for key in ("source","output","java-home","json-jar"):ap.add_argument("--"+key,required=True,type=Path)
    a=ap.parse_args();source=a.source.resolve();out=a.output.absolute();out.mkdir(parents=True,exist_ok=False)
    h=load(source/"tests/observation-diagnostics/run_host.py","form_full_census_source_helpers")
    service=source/PKG/"HeptaAccessibilityService.java";raw=service.read_text()
    splices=json.loads((HERE/"service-splices.json").read_text())
    ordinary_sources=h.ordinary_form_evidence_sources(source)
    ordinary_pins=("548caed1aa525c60824143cdeb58512c1299ba77ac0a315b16ae76805276d660","f72f1fc27d942e0013a3c17017ba6837b744bea6362f8d9ddf3b12195bdc1b1c")
    if any(meta(p)["sha256"]!=pin for p,pin in zip(ordinary_sources[2:4],ordinary_pins)):raise RuntimeError("exact ordinary HOME proof inputs")
    qualified,source082_proof=h.ordinary_home_source_predecessor(raw)
    ordinary=load(ordinary_sources[2],"form_ordinary_home_proof").predecessor(qualified).decode()
    if h.sha(ordinary.encode())!=splices["result_sha256"]:raise RuntimeError("exact FORM Service proof predecessor")
    original=ordinary
    for item in reversed(splices["splices"]):
        if original.count(item["after"])!=1:raise RuntimeError("one exact new splice: "+item["name"])
        original=original.replace(item["after"],item["before"])
    if h.sha(original.encode())!=splices["base_sha256"]:raise RuntimeError("full original Service inverse")
    if ordinary.count("readGraph(")!=original.count("readGraph(") or ordinary.count("SystemClock.")!=original.count("SystemClock."):
        raise RuntimeError("no extra platform reads or clock samples")
    anchors=[
      "    private void retainOrdinaryCtripFormCensuses(",
      "    private static Map<String,Object> ordinaryCtripFormCensus(",
      "    private static Object ordinaryCtripFormJson(",
      "    private static Map<String,Object> ordinaryCtripFormHistory(",
      "    private void persistCtripFormHistory(",
      "    private static List<Long> ctripDiagnosticMark(",
      "    static String sha(byte[] raw)",
      "    private static String fileSha256(File file)"]
    members=[h.body(raw,anchor) for anchor in anchors]
    old_writer=h.body(original,"    private void persistCtripFormHistory(")
    members.append(old_writer.replace("persistCtripFormHistory(","persistCtripFormHistoryLegacy(",1))
    ports_source=(source/PKG/"NativeAppEvidence.java").read_text()
    port_anchors=[
      "    static Map<String,Object> map()",
      "    static Map<String,Object> immutableMap(",
      "    private static Object immutableValue(",
      "    static void need(boolean yes,",
      "    static String hash(String value)",
      "    static String fingerprint(",
      "    private static void canonical("]
    port_members=[h.body(ports_source,x) for x in port_anchors]
    gen=out/"generated";gen.mkdir()
    template=(HERE/"OrdinaryFormHistoryHostTest.template").read_text()
    if template.count("    /* ACTUAL_PRODUCTION_METHODS */")!=1:raise RuntimeError("one explicit producer body seam")
    producer=gen/"OrdinaryFormHistoryHostTest.java"
    producer.write_text(template.replace("    /* ACTUAL_PRODUCTION_METHODS */","\n\n".join(members)))
    value_port=gen/"NativeAppEvidence.java"
    value_port.write_text("package org.trillionnium.hepta.local;\nimport java.util.*;\nimport java.nio.charset.StandardCharsets;\nimport java.security.*;\nfinal class NativeAppEvidence {\n"+"\n".join(port_members)+"\n}\n")
    names=["ObservationCaptureEvidence.java","NativeCtripFormObservation.java","NativeXiaomiSearchInputObservation.java",
           "NativeActionSnapshotCheck.java","NativeXiaomiOrderPreviewProtocol.java","ObservedChildText.java","ObservedTargetLabels.java","ObservedScrollActions.java","ObservedImeEnter.java"]
    java=a.java_home.resolve()/"bin/java";javac=a.java_home.resolve()/"bin/javac";jar=a.json_jar.resolve()
    if meta(jar)["sha256"]!="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed":raise RuntimeError("JSON pin")
    sources=[source/PKG/n for n in names]+[producer,value_port]
    fixture=source/"tests/native-ctrip-form-observation/form-region-nodes.json"
    originals=[service,source/PKG/"NativeAppEvidence.java",fixture,HERE/"OrdinaryFormHistoryHostTest.template",
               HERE/"service-splices.json",Path(__file__).resolve(),source/"tests/observation-diagnostics/run_host.py"]+ordinary_sources+sources
    inputs=[meta(p) for p in originals];tools=[meta(p) for p in [java,javac,java.parent.parent/"lib/modules",java.parent.parent/"lib/ct.sym",jar]]
    result=dict(schema="hepta.ctrip-ordinary-form-evidence-host.v1",all_pass=False,stages=[],input_before=inputs,tools_before=tools,
       source082_proof=source082_proof,
       ordinary_home_proof_copy_inverse=dict(inputs=[meta(p) for p in ordinary_sources],current_sha256=h.sha(raw.encode()),prior_sha256=h.sha(ordinary.encode()),whole_source_inverse_verified=True,proof_copy_only=True,actual_current_methods_compiled=True),
       service_full_inverse_verified=True,actual_service_members=[dict(anchor=x,bytes=len(y.encode()),sha256=h.sha(y.encode())) for x,y in zip(anchors,members)],
       actual_value_copy_members=[dict(anchor=x,bytes=len(y.encode()),sha256=h.sha(y.encode())) for x,y in zip(port_anchors,port_members)],
       original_read_graph_and_clock_counts_unchanged=True,original_proof_cap=262144,original_sidecar_cap=786432,
       phone_operations=0,android_execution=False,model_executed=False,business_verified=False,
       live_android_request_and_graph_ports=True,actual_old_task_second_census_reconstructed=False)
    try:
        classes=out/"classes";classes.mkdir()
        result["stages"].append(h.stage("compile",[str(javac),"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",str(jar),"-d",str(classes)]+list(map(str,sources)),out))
        if result["stages"][-1]["exit_code"]!=0:raise RuntimeError("compile refused")
        cases=out/"cases"
        result["stages"].append(h.stage("producer-consumer-cases",[str(java),"-cp",str(classes)+os.pathsep+str(jar),
             "org.trillionnium.hepta.local.OrdinaryFormHistoryHostTest",str(fixture),str(cases)],out))
        if result["stages"][-1]["exit_code"]!=0:raise RuntimeError("producer/consumer cases refused")
        value=json.loads((cases/"CASES.json").read_text())
        if value["all_pass"] is not True or value["cases"]!=len(value["case_names"]) or len(set(value["case_names"]))!=value["cases"]:
            raise RuntimeError("case accounting")
        result.update(all_pass=True,cases=value["cases"],assertions=value["assertions"],cases_result=meta(cases/"CASES.json"),
            case_names=value["case_names"],class_files=[meta(p) for p in sorted(classes.rglob("*.class"))])
    except Exception as e:result["error"]=dict(type=type(e).__name__,message=str(e))
    finally:
        result["input_after"]=[meta(p) for p in originals];result["tools_after"]=[meta(p) for p in [java,javac,java.parent.parent/"lib/modules",java.parent.parent/"lib/ct.sym",jar]]
        result["inputs_unchanged"]=inputs==result["input_after"];result["tools_unchanged"]=tools==result["tools_after"]
        result["all_pass"] &= result["inputs_unchanged"] and result["tools_unchanged"]
        h.save(out/"RESULT.json",result)
    print(json.dumps(dict(all_pass=result["all_pass"],error=result.get("error"),result=meta(out/"RESULT.json"))))
    return 0 if result["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
