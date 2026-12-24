#!/usr/bin/env python3
"""Current initial Xiaomi HOME sampling producer through explicit host Android IO.
Actual failed A/B raw graphs are preserved; post-persist C is a host port.
The predecessor fixture is only a proof scaffold. Every changed producer method
is replaced by the complete current method before compilation and checked.
"""
import argparse,hashlib,importlib.util,json,os,shutil,sys
from pathlib import Path
sys.dont_write_bytecode=True
PKG=Path("src/org/trillionnium/hepta/local")
TEST=Path("tests/native-xiaomi-home-ordinary-read")
NEW=Path("tests/native-xiaomi-home-initial-sampling")
OLD=Path("tests/native-xiaomi-home-observation")
def load(path,name):
    spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def need(v,s):
    if not v:raise RuntimeError(s)
def once(text,a,b):
    need(text.count(a)==1,"exact complete generated boundary: "+a[:80]);return text.replace(a,b,1)
def overlay_current85(text, previous, actual, h):
    # A qualified historical scaffold never substitutes for current execution.
    anchors=("    private boolean xiaomiHomeOwner(","    private Map<String,Object> nativeXiaomiHomePair(",
        "    private static final class ObservationProduct","    private void processScreenshot(",
        "    static final class PostEffectObservationRetryProof {",
        "    private static final class PostEffectSamplingRetry {",
        "    private void acceptScreenshot(",
        "    private void failPostEffectObservationAfterReadDrain(final ObservationRequest request,String error,final PostEffectSamplingRetry sampling){",
        "    private CtripFormSampleRead readXiaomiHomeSample(",
        "    private void sampleObservation(")
    records=[]
    for anchor in anchors:
        prior=h.body(previous,anchor);current=h.body(actual,anchor)
        if prior!=current:text=once(text,prior,current)
        need(text.count(current)==1,"actual85 complete producer: "+anchor)
        records.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
    added=("    private static Map<String,Object> rejectXiaomiHomePair(",
           "    private void recordXiaomiHomeScreenshotRefusal(",
           "    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(",
           "    private PostEffectSamplingRetry postEffectFormSealRetryReady(")
    values=[]
    for anchor in added:
        current=h.body(actual,anchor)
        need(anchor not in text,"new current85 helper already present")
        values.append(current)
        records.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
    marker="    private static void recordNativeSampleCensus("
    text=once(text,marker,"\n".join(values)+"\n"+marker)
    need(all(text.count(h.body(actual,r["anchor"]))==1 for r in records),
         "complete current85 methods/helpers compiled")
    return text,records

def main():
    p=argparse.ArgumentParser()
    for key in ("source","output","java-home","json-jar"):p.add_argument("--"+key,required=True,type=Path)
    a=p.parse_args();source=a.source.resolve();out=a.output.absolute();out.mkdir(parents=True,exist_ok=False)
    h=load(source/"tests/observation-diagnostics/run_host.py","ordinary_home_helpers")
    inv=load(source/TEST/"legacy_ordinary_home.py","ordinary_home_exact_inverse")
    form=load(source/"tests/native-ctrip-form-observation/run_observer_host.py","ordinary_home_form_fixture")
    home=load(source/"tests/native-ctrip-home-observation/run_observer_host.py","ordinary_home_parent_fixture")
    xiaomi=load(source/OLD/"run_observer_host.py","ordinary_home_initial_fixture")
    java=a.java_home.resolve()/"bin/java";javac=java.parent/"javac";jar=a.json_jar.resolve()
    need(jar.stat().st_size==78332 and h.sha(jar.read_bytes())=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed","exact JSON tool")
    inputs=sorted(p for root in (source/"src",source/"tests") for p in root.rglob("*") if p.is_file() and "__pycache__" not in p.parts)
    tools=[java,javac,java.parent.parent/"lib/modules",java.parent.parent/"lib/ct.sym",jar]
    before=[h.meta(p) for p in inputs];tb=[h.meta(p) for p in tools]
    report=dict(schema="hepta.xiaomi-home-initial-sampling.host.v1",all_pass=False,stages=[],input_before=before,tools_before=tb,
        phone_operations=0,android_execution=False,model_executed=False,business_completion_verified=False,
        actual_phone_request_remains_failed=True,actual_C_available=False)
    try:
        actual=(source/PKG/"HeptaAccessibilityService.java").read_bytes()
        actual84,source085_proof=h.source085_predecessor(actual,"HeptaAccessibilityService")
        sampling=json.loads((source/NEW/"source-splices.json").read_text())
        component=actual;source083_projection=None
        if h.sha(actual)!=sampling["after_sha256"]:
            component,source083_projection=h.source083_service_projection(actual,"xiaomi_initial")
        need(h.sha(component)==sampling["after_sha256"],"exact complete reviewed sampling component")
        base=component.decode()
        for row in reversed(sampling["splices"]):base=once(base,row["after"],row["before"])
        need(h.sha(base.encode())==sampling["before_sha256"],"complete sampling inverse to actual082")
        qualified,source082_proof=h.ordinary_home_source_predecessor(base)
        prior=inv.predecessor(qualified)
        proof=out/"proof-source";proof.mkdir()
        for name in ("src","tests"):shutil.copytree(source/name,proof/name,ignore=shutil.ignore_patterns("__pycache__"))
        (proof/PKG/"HeptaAccessibilityService.java").write_bytes(prior)
        generated=out/"generated";generated.mkdir();classes=out/"classes";classes.mkdir()
        extraction=xiaomi.generate(proof,generated,h,form,home)
        target=generated/"ObserverPipelineHost.java";text=target.read_text()
        delta=json.loads((source/TEST/"source-splices.json").read_text())
        executed=[]
        for row in delta["splices"]:
            if row["name"].endswith("_comment"):continue
            text=once(text,row["before"],row["after"]);executed.append(row["name"])
        need(len(executed)==5,"exact five production logic replacements")
        # The scaffold has no 082 diagnostic calls. Restore both entire current
        # observer methods and the actual two recording methods, never their inverse.
        diagnostic_members=[]
        for anchor in ("    private void sampleObservation(","    private void processScreenshot("):
            old=h.body(qualified.decode(),anchor);current=h.body(base,anchor)
            text=once(text,old,current)
            diagnostic_members.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
        added=[]
        for anchor in ("    private void recordXiaomiInitialSampleCensus(","    private void recordXiaomiInitialGraphStale("):
            current=h.body(base,anchor)
            need(anchor not in text,"no preexisting initial diagnostic helper")
            added.append(current)
            diagnostic_members.append(dict(anchor=anchor,bytes=len(current.encode()),sha256=h.sha(current.encode())))
        insertion="    private static void recordNativeSampleCensus("
        text=once(text,insertion,"\n".join(added)+"\n"+insertion)
        need(all(text.count(h.body(base,row["anchor"]))==1 for row in diagnostic_members),
             "complete current diagnostic caller/helper overlay")
        checked=[]
        anchors=("    private boolean xiaomiHomeOwner(","    private Map<String,Object> nativeXiaomiHomePair(",
            "    private boolean historicalHomePublication(","    private static final class ObservationRequest",
            "    private static final class ObservationProduct","    private void sampleObservation(",
            "    private void acceptSample(final ObservationRequest request,Graph graph,String error,long events,long unknownEvents,\n            CtripFormSampleRead formRead,NativeAxSampleRead axRead){","    private void processScreenshot(","    private void acceptScreenshot(",
            "    private void persistCtripHomeHistory(","    private boolean nativeObservationRecheckAllowed(",
            "    private static void requireSameProfileOwner(")
        for anchor in anchors:
            body=h.body(base,anchor);need(text.count(body)==1,"current complete member compiled: "+anchor)
            checked.append(dict(anchor=anchor,bytes=len(body.encode()),sha256=h.sha(body.encode())))
        # The ordinary admission statement is part of the actual extracted observe body.
        admission=delta["splices"][0]["after"];need(text.count(admission)==1,"real ordinary admission binds controller exactly once")
        fragment=(source/TEST/"OrdinaryHomeCases.fragment").read_text()
        end=text.rfind("}");need(text[end:].strip()=="}","generated outer class end")
        text=text[:end]+"\n"+fragment+"\n"+text[end:]
        baseline_text=text
        for row in sampling["splices"]:text=once(text,row["before"],row["after"])
        text,current85_members=overlay_current85(text,actual84.decode(),actual.decode(),h)
        # Every changed method/class is current whole source, never its proof predecessor.
        current=[]
        sampling_anchors=list(anchors)+["    private void captureObservation(",
            "    private void noteObservationEvent(int displayId,int windowId,String packageName,boolean contentType,int sdkEventType)",
            "    private boolean xiaomiHomeSamplingOwner(","    private CtripFormSampleRead readXiaomiHomeSample(",
            "    private boolean xiaomiHomeSampleCurrent(","    private static Map<String,Object> xiaomiHomeSamplingHistory(",
            "    private static Map<String,Object> xiaomiHomeSamplingProof(","    private boolean xiaomiHomeSamplingProofCurrent(",
            "    private void requireXiaomiHomeSamplingCapture(","    private static Map<String,Object> xiaomiHomeSamplingSummary(",
            "    private NativeActionSnapshotCheck.Snapshot nativeXiaomiHomeSamplingSnapshot("]
        for anchor in sampling_anchors:
            member=h.body(actual.decode(),anchor);need(text.count(member)==1,"actual whole producer: "+anchor)
            current.append(dict(anchor=anchor,bytes=len(member.encode()),sha256=h.sha(member.encode())))
        end=text.rfind("}");text=text[:end]+"\n"+(source/NEW/"InitialSamplingCases.fragment").read_text()+"\n"+text[end:]
        target.write_text(text)
        baseline_dir=out/"baseline-generated";baseline_dir.mkdir()
        end=baseline_text.rfind("}")
        baseline_text=baseline_text[:end]+"\n"+(source/NEW/"BaselineSamplingCases.fragment").read_text()+"\n"+baseline_text[end:]
        baseline_target=baseline_dir/"ObserverPipelineHost.java";baseline_target.write_text(baseline_text)
        baseline_classes=out/"baseline-classes";baseline_classes.mkdir()
        extraction["source085_proof"]=source085_proof
        extraction["current85_complete_members"]=current85_members
        extraction["source083_component_proof"]=source083_projection
        extraction["sampling_current_complete_members"]=current
        extraction["sampling_splices"]=h.meta(source/NEW/"source-splices.json")
        extraction["complete_sampling_inverse"]=True
        extraction["original082_fixture_without_new_behavior"]=h.meta(baseline_target)
        extraction.update(schema="hepta.xiaomi083.initial-sampling.extraction.v1",proof_scaffold_only=True,
            actual_service=h.meta(source/PKG/"HeptaAccessibilityService.java"),source_delta=h.meta(source/TEST/"source-splices.json"),
            proof_predecessor_members=checked,current_logic_splices=executed,compiled_fixture=h.meta(target),
            source082_proof=source082_proof,proof_diagnostic_members=diagnostic_members,
            diagnostic_census_uses_original_observer_IO_port=True,diagnostic_raw_pair_qualification_claimed=False,
            proof_service_sha256=h.sha(prior),actual_service_sha256=h.sha(actual),
            compiled_pure_sources_from_current_source=True,post_persistence_C_is_explicit_host_input=True)
        h.save(out/"EXTRACTION.json",extraction)
        compiled=[source/PKG/n for n in form.JAVA]+[source/form.PROFILE/n for n in form.PROFILE_NAMES]
        compiled += [source/"tests/native-action-integration/NativeActionSnapshotCheckHostTest.java",
            source/form.TEST/"FormPairHostTest.java",source/form.TEST/"ObserverIntegrationHostTest.java",
            source/"tests/native-ctrip-home-observation/HomePairHostTest.java",
            source/"tests/native-ctrip-home-observation/HomeObserverHostTest.java",
            source/OLD/"XiaomiHomePairHostTest.java",source/OLD/"XiaomiHomeObserverHostTest.java",
            source/TEST/"ActualHomeReplay.java",source/TEST/"XiaomiOrdinaryHomeHostTest.java",
            source/NEW/"SamplingActualReplay.java",source/NEW/"InitialSamplingHostTest.java",target]
        compiled += h.png_sources(source)
        report["compiled_sources"]=[h.meta(p) for p in compiled]
        commands=[("compile",[str(javac),"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror",
            "-cp",str(jar),"-d",str(classes)]+[str(p) for p in compiled]),
            ("actual-pair",[str(java),"-cp",str(classes)+os.pathsep+str(jar),
                "org.trillionnium.hepta.local.SamplingActualReplay",str(source/NEW/"fixtures/failed-native-census.json"),str(out/"ACTUAL-PAIR.json")]),
            ("sampling-cases",[str(java),"-Dhepta.sampling.actual="+str(source/NEW/"fixtures/failed-native-census.json"),
                "-cp",str(classes)+os.pathsep+str(jar),"org.trillionnium.hepta.local.InitialSamplingHostTest",str(out/"SAMPLING-CASES.json")]),
            ("baseline-compile",[str(javac),"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror",
                "-cp",str(classes)+os.pathsep+str(jar),"-d",str(baseline_classes),str(baseline_target),str(source/NEW/"BaselineSamplingTest.java")]),
            ("baseline-original-refusal",[str(java),"-Dhepta.sampling.actual="+str(source/NEW/"fixtures/failed-native-census.json"),
                "-cp",str(baseline_classes)+os.pathsep+str(classes)+os.pathsep+str(jar),
                "org.trillionnium.hepta.local.BaselineSamplingTest",str(out/"BASELINE-CASES.json")]),
            ("original-initial-cases",[str(java),"-cp",str(classes)+os.pathsep+str(jar),
                "org.trillionnium.hepta.local.XiaomiHomeObserverHostTest",str(out/"INITIAL-CASES.json")])]
        for name,argv in commands:
            row=h.stage(name,argv,out);report["stages"].append(row)
            need(row["exit_code"]==0,"actual "+name+" failed")
        results=[json.loads((out/n).read_text()) for n in ("ACTUAL-PAIR.json","SAMPLING-CASES.json","BASELINE-CASES.json","INITIAL-CASES.json")]
        need(all(r["all_pass"] is True for r in results),"all four actual stages pass")
        need([r["cases"] for r in results]==[1,38,1,26],"exact current/original case accounting")
        report.update(all_pass=True,case_count=sum(r["cases"] for r in results),
            assertions=sum(r["assertions"] for r in results),
            actual_pair=h.meta(out/"ACTUAL-PAIR.json"),sampling_cases=h.meta(out/"SAMPLING-CASES.json"),
            baseline_cases=h.meta(out/"BASELINE-CASES.json"),initial_cases=h.meta(out/"INITIAL-CASES.json"),
            extraction=h.meta(out/"EXTRACTION.json"))
    except Exception as e:
        report["error"]={"type":type(e).__name__,"message":str(e)}
    finally:
        report["input_after"]=[h.meta(p) for p in inputs];report["tools_after"]=[h.meta(p) for p in tools]
        report["inputs_unchanged"]=before==report["input_after"];report["tools_unchanged"]=tb==report["tools_after"]
        report["all_pass"]=report["all_pass"] and report["inputs_unchanged"] and report["tools_unchanged"]
        h.save(out/"RESULT.json",report)
    print(json.dumps({"all_pass":report["all_pass"],"error":report.get("error"),"result":h.meta(out/"RESULT.json")}))
    return 0 if report["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
