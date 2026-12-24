#!/usr/bin/env python3
"""Actual current HOME producer regression using a completed current parent gate.
The full device A/B arrays are unchanged. Events, clocks, scope, pixels and C are
explicit host ports. The old failed phone task remains failed.
"""
import argparse,hashlib,json,os,stat,subprocess,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
PKG=Path("src/org/trillionnium/hepta/local")
TEST=Path("tests/native-xiaomi-home-initial-seed")
PAIR_BYTES=159541
PAIR_SHA="93beb2d0f4ca552c04b6a4d2649df0a84cf41d3dcba70529d0a0c9b25316edc0"
def need(v,s):
    if not v:raise RuntimeError(s)
def meta(p):
    p=Path(p);st=p.lstat()
    need(stat.S_ISREG(st.st_mode) and not p.is_symlink(),"regular input required: "+str(p))
    raw=p.read_bytes();after=p.lstat()
    need((st.st_dev,st.st_ino,st.st_size,st.st_mtime_ns,st.st_ctime_ns)==(after.st_dev,after.st_ino,after.st_size,after.st_mtime_ns,after.st_ctime_ns),"input changed during complete read")
    return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def read(ref):
    m=meta(ref["path"]);need(m["bytes"]==ref.get("bytes",ref.get("size")) and m["sha256"]==ref["sha256"],"complete parent input differs: "+ref["path"])
    return Path(ref["path"]).read_bytes()
def save(p,v):
    p=Path(p)
    with p.open("xb") as f:f.write((json.dumps(v,ensure_ascii=False,indent=2)+"\n").encode())
    return meta(p)
def once(t,a,b):
    need(t.count(a)==1,"exact whole method boundary required");return t.replace(a,b,1)
def main():
    p=argparse.ArgumentParser()
    for k in ("source","parent-result","output","java-home","json-jar"):p.add_argument("--"+k,type=Path,required=True)
    a=p.parse_args();source=a.source.resolve();O=a.output.absolute();O.mkdir(parents=True,exist_ok=False)
    parent_path=a.parent_result.resolve();parent_root=parent_path.parent
    report=dict(schema="hepta.xiaomi086.initial-seed-gate.v1",all_pass=False,stages=[],phone_operations=0,native_model_executed=False,business_verified=False,actual_phone_request_remains_failed=True)
    fixed=[]
    try:
        parent_ref=meta(parent_path);parent=json.loads(read(parent_ref))
        need(parent["all_pass"] and parent["inputs_unchanged"] and parent["tools_unchanged"],"completed actual parent gate required")
        need(parent["schema"]=="hepta.xiaomi-home-initial-sampling.host.v1","exact original initial sampling parent")
        need(parent.get("case_count")==66 and len(parent.get("stages",[]))==6 and all(x["exit_code"]==0 for x in parent["stages"]),"all original parent stages/cases required")
        extraction_ref=parent["extraction"];ext=json.loads(read(extraction_ref))
        actual_ref=meta(source/PKG/"HeptaAccessibilityService.java");need(ext["actual_service"]["path"]==actual_ref["path"],"same current source root")
        need(read(ext["actual_service"])==read(actual_ref),"parent compiled source differs")
        target_ref=ext["compiled_fixture"];need(Path(target_ref["path"]).parent==parent_root/"generated","actual parent generated fixture")
        actual=read(actual_ref).decode();base=read(target_ref).decode()
        delta_path=source/TEST/"source-splices.json";delta_ref=meta(delta_path);delta=json.loads(read(delta_ref))
        need(delta["schema"]=="hepta.xiaomi086.initial-seed-source-splices.v1" and len(delta["splices"])==2,"two exact production members")
        anchors={"    private CtripFormSampleRead readXiaomiHomeSample(","    private void sampleObservation("}
        need({x["anchor"] for x in delta["splices"]}==anchors,"only initial HOME members")
        for row in delta["splices"]:
            need(actual.count(row["after"])==1 and base.count(row["after"])==1,"complete actual successor method compiled by parent")
        pair=source/TEST/"fixtures/failed-native-census.json";pair_ref=meta(pair)
        need(pair_ref["bytes"]==PAIR_BYTES and pair_ref["sha256"]==PAIR_SHA,"complete ordinary085 device pair")
        jar=meta(a.json_jar.resolve());need(jar["bytes"]==78332 and jar["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed","original JSON jar")
        java=a.java_home.resolve()/"bin/java";javac=java.parent/"javac"
        current_tools=[meta(x) for x in (java,javac,java.parent.parent/"lib/modules",java.parent.parent/"lib/ct.sym",Path(jar["path"]))]
        need(current_tools==[{k:v[k] for k in ("path","bytes","sha256")} for v in parent["tools_before"]],"same original actual compiler closure")
        local_names=["run_host.py","source-splices.json","InitialSeedCases.fragment","InitialSeedHostTest.java","SeedActualReplay.java","fixtures/failed-native-census.json"]
        own=[meta(source/TEST/n) for n in local_names]
        fixed=parent["compiled_sources"]+parent["tools_before"]+[parent_ref,extraction_ref,actual_ref,target_ref,delta_ref,pair_ref]+own
        for ref in fixed:read(ref)
        fragment=(source/TEST/"InitialSeedCases.fragment").read_text()
        report.update(parent=parent_ref,extraction=extraction_ref,actual_service=actual_ref,actual_pair=pair_ref,source_splices=delta_ref,inputs_before=fixed,tools=current_tools)
        env=os.environ.copy()
        for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONOPTIMIZE"):env.pop(k,None)
        env["JAVA_HOME"]=str(a.java_home.resolve());env["PATH"]=str(java.parent)+":/usr/bin:/bin"
        outputs=[]
        for mode in ("baseline","successor"):
            D=O/mode;D.mkdir();G=D/"generated";G.mkdir();C=D/"classes";C.mkdir()
            text=base
            if mode=="baseline":
                for row in reversed(delta["splices"]):text=once(text,row["after"],row["before"])
            end=text.rfind("}");need(text[end:].strip()=="}","full generated class")
            text=text[:end]+"\n"+fragment+"\n"+text[end:]
            target=G/"ObserverPipelineHost.java";target.write_text(text)
            compiled=[str(target) if x["path"]==target_ref["path"] else x["path"] for x in parent["compiled_sources"]]
            need(compiled.count(str(target))==1,"one actual full current fixture replacement")
            compiled.extend([str(source/TEST/"SeedActualReplay.java"),str(source/TEST/"InitialSeedHostTest.java")])
            commands=[("compile",[str(javac),"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",jar["path"],"-d",str(C)]+compiled),
                ("actual-pair",[str(java),"-cp",str(C)+os.pathsep+jar["path"],"org.trillionnium.hepta.local.SeedActualReplay",str(pair),str(D/"ACTUAL-PAIR.json")]),
                ("seed-cases",[str(java),"-Dhepta.seed.actual="+str(pair),"-cp",str(C)+os.pathsep+jar["path"],"org.trillionnium.hepta.local.InitialSeedHostTest",str(D/"SEED-CASES.json"),str(mode=="successor").lower()])]
            for name,argv in commands:
                started=time.monotonic();out=D/(name+".stdout");err=D/(name+".stderr")
                with out.open("xb") as so,err.open("xb") as se:
                    r=subprocess.run(argv,cwd=source,env=env,stdout=so,stderr=se,timeout=240)
                report["stages"].append(dict(mode=mode,name=name,argv=argv,exit_code=r.returncode,elapsed_seconds=time.monotonic()-started,stdout=meta(out),stderr=meta(err)))
                need(r.returncode==0,"actual "+mode+" "+name+" failed")
            cases=json.loads((D/"SEED-CASES.json").read_text())
            need(cases["all_pass"] and cases["cases"]==21,"all 21 exact cases required")
            outputs.append(dict(mode=mode,cases=meta(D/"SEED-CASES.json"),actual_pair=meta(D/"ACTUAL-PAIR.json"),generated=meta(target),assertions=cases["assertions"]))
        report.update(all_pass=True,results=outputs,case_count=42,original_parent_cases=66,
            modified_source_members=2,full_actual_parent_compilation_preserved=True,
            source_successor_executed=True,source_baseline_reproduced=True,
            event_history_reclassified=False,existing_deadlines_changed=False)
    except Exception as e:
        import traceback
        report["error"]=dict(type=type(e).__name__,message=str(e),traceback=traceback.format_exc())
    finally:
        try:
            for ref in fixed:read(ref)
            report["inputs_unchanged"]=True
        except Exception as e:
            report["inputs_unchanged"]=False;report["all_pass"]=False;report["after_error"]=str(e)
        result=save(O/"RESULT.json",report)
    print(json.dumps(dict(all_pass=report["all_pass"],result=result,error=report.get("error"))))
    return 0 if report["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
