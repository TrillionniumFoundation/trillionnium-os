#!/usr/bin/env python3
"""Current rejected screenshot evidence; only saved values and explicit host IO.
The reviewed baseline is a source fixture, not a phone/publication qualification.
"""
from pathlib import Path
import argparse,hashlib,importlib.util,json,os,subprocess,time,traceback
def ref(p):
    b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def once(s,a,b):
    assert s.count(a)==1,(a[:160],s.count(a));return s.replace(a,b,1)
def main():
    p=argparse.ArgumentParser()
    for key in ["source","output","fixture-result","actual-census"]:p.add_argument("--"+key,required=True,type=Path)
    a=p.parse_args();W=a.source.resolve();O=a.output.absolute();O.mkdir(exist_ok=False);D=O/"generated";D.mkdir();C=O/"classes";C.mkdir()
    G=a.fixture_result.resolve();g=json.loads(G.read_bytes());assert g["all_pass"] and g["case_count"]==66
    base_service=Path(g["actual_service"]["path"]) if "actual_service" in g else None
    # The original gate records the actual complete source root through each compiled producer.
    source_row=next(x for x in g["compiled_sources"] if x["path"].endswith("/src/org/trillionnium/hepta/local/ObservationDiagnostics.java"))
    BASE=Path(source_row["path"]).parents[5]
    assert (BASE/"src/org/trillionnium/hepta/local/ObservationDiagnostics.java").is_file()
    assert (BASE/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_bytes()==(W/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_bytes(),'complete current sampling source required'
    helper=BASE/"tests/observation-diagnostics/run_host.py"
    spec=importlib.util.spec_from_file_location("original_sampling_member_reader",helper);h=importlib.util.module_from_spec(spec);spec.loader.exec_module(h)
    original_service=(BASE/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java").read_text()
    service=(W/"src/org/trillionnium/hepta/local/HeptaAccessibilityService.java").read_text()
    cmd=list(g["stages"][0]["argv"]);old_target=Path(next(x for x in cmd if x.endswith("/ObserverPipelineHost.java")))
    records={x["path"]:x for x in g["compiled_sources"]}
    for z in cmd:
        if not z.endswith(".java"):continue
        r=ref(Path(z));assert all(records[z][k]==v for k,v in r.items()),z
    text=old_target.read_text();members=[]
    for anchor in ["    private static final class ObservationProduct","    private Map<String,Object> nativeXiaomiHomePair(","    private void processScreenshot("]:
        old=h.body(original_service,anchor);current=h.body(service,anchor)
        assert old==current and text.count(current)==1,'complete current sampling member required'
        members.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
    added=[]
    for anchor in ["    private static Map<String,Object> rejectXiaomiHomePair(","    private void recordXiaomiHomeScreenshotRefusal("]:
        current=h.body(service,anchor);assert text.count(current)==1,'current refusal helper must already be present'
        members.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
    # The original observer IO Graph port did not expose these two producer counters.
    # Fill them from the complete host node values using the actual producer formula.
    field="        List<NativeActionSnapshotCheck.Node> nativeActionNodes;Map<String,Object> nativeActionWindows;int nativeActionWidth,nativeActionHeight;"
    expanded=field.replace("int nativeActionWidth","int nativeActionText,nativeActionBytes,nativeActionWidth")
    if expanded not in text:text=once(text,field,expanded)
    assert text.count(expanded)==1
    count_anchor="            if(n<=3)actualKeys.add(graph.digest);"
    count_values='''            graph.nativeActionText=0;graph.nativeActionBytes=0;
            if(graph.nativeActionNodes!=null)for(NativeActionSnapshotCheck.Node row:graph.nativeActionNodes){
                graph.nativeActionText+=row.text.length()+row.desc.length();
                graph.nativeActionBytes+=new JSONObject(row.v).toString().getBytes(StandardCharsets.UTF_8).length;
            }
'''
    for line in ["graph.nativeActionText+=row.text.length()+row.desc.length();",
                 "graph.nativeActionBytes+=new JSONObject(row.v).toString().getBytes(StandardCharsets.UTF_8).length;"]:
        assert service.count(line)==1
    if count_values not in text:text=once(text,count_anchor,count_values+count_anchor)
    assert text.count(count_values)==1
    carrier=h.body(service,"    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(")
    old_carrier=h.body(text,"    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(")
    explicit_value_port='    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(Graph graph){return graph==null?null:graph.diagnosticCensus;}'
    replaced_carrier=old_carrier!=carrier
    if replaced_carrier:
        assert old_carrier==explicit_value_port,'only the original immutable-value Graph IO port may be replaced'
        text=once(text,old_carrier,carrier)
    assert text.count(carrier)==1,'complete actual current diagnostic carrier required'
    members.append(dict(anchor="    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(",bytes=len(carrier.encode()),sha256=h.sha(carrier.encode())))
    anchor='            out.put("actual_complete_pair_sha256",SamplingActualReplay.PAIR_SHA);'
    extra='''            // Explicit host terminal after the original refusal, without any new read.
            boolean stoppedByFixture=f.delivered.isEmpty()&&f.activeObservation==request;
            if(stoppedByFixture)f.failObservation(request,"host test terminal after original screenshot refusal");
            out.put("test_terminal_after_refusal",stoppedByFixture);
            if(request.trace!=null){out.put("diagnostics",request.trace.snapshot(SystemClock.now));
                out.put("private_census",request.trace.privateCensusSnapshot(SystemClock.now));}
'''
    text=once(text,anchor,extra+anchor)
    target=D/"ObserverPipelineHost.java";target.write_text(text)
    for row in members:assert text.count(h.body(service,row["anchor"]))==1
    cmd[cmd.index(str(old_target))]=str(target);cmd[cmd.index("-d")+1]=str(C)
    for i,z in enumerate(cmd):
        if not z.endswith(".java"):continue
        q=Path(z)
        if q.is_relative_to(BASE):
            current=W/q.relative_to(BASE)
            assert current.read_bytes()==q.read_bytes(),str(q)
            cmd[i]=str(current)
    test=W/"tests/native-xiaomi-screenshot-refusal/ScreenshotRefusalHostTest.java";cmd.append(str(test))
    production=[W/"src/org/trillionnium/hepta/local"/x for x in ["HeptaAccessibilityService.java","ObservationDiagnostics.java"]]
    original_fixture=BASE/"tests/native-xiaomi-home-initial-sampling/fixtures/failed-native-census.json"
    inputs=sorted(set([Path(x) for x in cmd if x.endswith(".java")]+production+[G,old_target,helper,a.actual_census.resolve(),original_fixture,Path(__file__).resolve()]))
    before=[ref(x) for x in inputs]
    java=Path(cmd[0]).with_name("java");jar=Path(cmd[cmd.index("-cp")+1])
    tools=[Path(cmd[0]),java,java.parent.parent/"lib/modules",java.parent.parent/"lib/ct.sym",jar];tools_before=[ref(x) for x in tools]
    result=dict(schema="hepta.xiaomi085.screenshot-refusal-focused.v1",all_pass=False,commands=[],input_before=before,tools_before=tools_before,
        parent_gate=ref(G),current_complete_service_members=members,host_io_fixture_extended=True,complete_real_census_carrier_executed=True,
        complete_current_sampling_source_required=True,duplicate_refusal_helpers_inserted=False,
        current_diagnostic_carrier_replaced_value_port=replaced_carrier,previous_carrier_sha256=h.sha(old_carrier.encode()),
        phone_operations=0,model_executed=False,business_verified=False,actual27_request_still_failed=True,
        actual27_post_screenshot_census_available=False,production_acceptance_or_deadline_changed=False)
    env=dict(os.environ)
    for k in ["JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONOPTIMIZE"]:env.pop(k,None)
    def run(name,argv):
        started=time.monotonic();c=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,env=env,timeout=180)
        so=O/(name+".stdout");se=O/(name+".stderr");so.write_bytes(c.stdout);se.write_bytes(c.stderr)
        row=dict(name=name,argv=argv,exit_code=c.returncode,seconds=time.monotonic()-started,stdout=ref(so),stderr=ref(se));result["commands"].append(row)
        assert c.returncode==0,row
    try:
        run("compile",cmd)
        prefix=[str(java),"-Dhepta.sampling.actual="+str(original_fixture),"-cp",str(C)+os.pathsep+str(jar)]
        run("refusal-cases",prefix+["org.trillionnium.hepta.local.ScreenshotRefusalHostTest",str(a.actual_census.resolve()),str(O/"REFUSAL-CASES.json")])
        run("original-38-sampling-cases",prefix+["org.trillionnium.hepta.local.InitialSamplingHostTest",str(O/"ORIGINAL-SAMPLING-CASES.json")])
        new=json.loads((O/"REFUSAL-CASES.json").read_bytes());old=json.loads((O/"ORIGINAL-SAMPLING-CASES.json").read_bytes())
        assert new["all_pass"] and new["case_count"]==10 and old["all_pass"] and old["cases"]==38
        result.update(all_pass=True,refusal_cases=ref(O/"REFUSAL-CASES.json"),original_cases=ref(O/"ORIGINAL-SAMPLING-CASES.json"),
            case_count=48,assertions=new["assertions"]+old["assertions"],new_cases=10,original_cases_count=38)
    except Exception as e:result.update(error=type(e).__name__+": "+str(e),traceback=traceback.format_exc())
    finally:
        result["input_after"]=[ref(x) for x in inputs];result["tools_after"]=[ref(x) for x in tools]
        result["source_unchanged"]=result["input_before"]==result["input_after"];result["tools_unchanged"]=result["tools_before"]==result["tools_after"]
        result["all_pass"]=result["all_pass"] and result["source_unchanged"] and result["tools_unchanged"]
        (O/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
        print(json.dumps(dict(result=ref(O/"RESULT.json"),all_pass=result["all_pass"],error=result.get("error"))))
    return 0 if result["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
