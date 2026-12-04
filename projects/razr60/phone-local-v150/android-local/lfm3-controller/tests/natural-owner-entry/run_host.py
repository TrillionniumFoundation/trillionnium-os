#!/usr/bin/env python3
"""Actual natural OWNER parser/selection/provider regressions, entirely on host.
Android identities, assets, scheduling, model/effect receipts and cleanup are
explicit fixture ports. No phone, inferred city selection, or device success.
"""
import argparse, hashlib, json, os, re, subprocess, time
from pathlib import Path

def ref(p):
    b=p.read_bytes()
    return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def put(p,b):
    with p.open("xb") as f:f.write(b)
    return ref(p)
def main():
    ap=argparse.ArgumentParser()
    for key in ("source","output","java-home","json-jar"):ap.add_argument("--"+key,required=True,type=Path)
    a=ap.parse_args();w=a.source.resolve(strict=True);o=a.output.absolute();j=a.java_home.resolve(strict=True);jar=a.json_jar.resolve(strict=True)
    if o.exists() or w in o.parents:raise RuntimeError("fresh independent output required")
    if ref(jar)["sha256"]!="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed":raise RuntimeError("original fixed JSON dependency required")
    o.mkdir(parents=True)
    env=dict(os.environ)
    for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONOPTIMIZE"):env.pop(k,None)
    env.update(JAVA_HOME=str(j),PATH=str(j/"bin")+":/usr/bin:/bin",PYTHONDONTWRITEBYTECODE="1")
    prod=["NotesOwnerIntent","NativeAppGoal","BackgroundTaskTarget","BackgroundAutoTargetResolver","NativeOwnerDateClock",
          "MainActivity","LocalTaskController","NativeCtripFlightPage","NativeAppSession","NativeAppDomain"]
    inputs=[w/"src/org/trillionnium/hepta/local"/(n+".java") for n in prod]
    inputs += sorted((w/"tests/natural-owner-entry").glob("*.java"))
    inputs += [Path(__file__).resolve(),w/"tests/native-auto-target/run_host.py",w/"tests/native-app-provider/run_host.py",jar,j/"bin/java",j/"bin/javac"]
    before=[ref(p) for p in inputs];stages=[];counts={};original={};passed=False;error=None
    def run(name,argv,timeout=240):
        start=time.monotonic();p=subprocess.run(list(map(str,argv)),cwd=o,env=env,capture_output=True,timeout=timeout)
        stages.append(dict(name=name,argv=list(map(str,argv)),exit_code=p.returncode,elapsed_seconds=time.monotonic()-start,
                           stdout=put(o/(name+".stdout"),p.stdout),stderr=put(o/(name+".stderr"),p.stderr)))
        if p.returncode:raise RuntimeError(name+" exit "+str(p.returncode))
        return p.stdout.decode()
    def test_class(name,cl,base,pattern):
        classes=o/(name+"-classes");classes.mkdir();cp=str(base)+(os.pathsep+str(jar) if name=="selection" else "")
        run(name+"-compile",[j/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",cp,"-d",classes,w/"tests/natural-owner-entry"/(cl+".java")])
        argv=[j/"bin/java","-Dhepta.fixture.host_uid="+str(os.getuid()),"-cp",str(classes)+os.pathsep+cp,"org.trillionnium.hepta.local."+cl]
        if name=="selection":argv.append(o/"selection-cases")
        raw=run(name+"-cases",argv);match=re.fullmatch(pattern,raw)
        if not match:raise RuntimeError(name+" exact result contract differs")
        counts[name]={"cases":int(match[1]),"assertions":int(match[2])}
    try:
        run("original-goal",["/usr/bin/python3","-B",w/"tests/native-app-goal/run_host.py","--source",w,"--output",o/"goal","--java-home",j])
        g=json.loads((o/"goal/RESULT.json").read_text())
        if not(g["all_pass"] and g["inputs_unchanged"]):raise RuntimeError("original goal gate")
        original["goal"]=ref(o/"goal/RESULT.json")
        counts["original_goal"]={k:g["cases"][k] for k in ("cases","assertions")}
        counts["original_spacing"]={k:g["spacing_cases"][k] for k in ("cases","assertions")}
        test_class("date","NaturalFlightDateHostTest",o/"goal/classes",
                   r"NATURAL_FLIGHT_CASES=(\d+)\nNATURAL_FLIGHT_ASSERTIONS=(\d+)\nNATURAL_FLIGHT_PASSED synthetic_device_clock=true phone_tested=false query_executed=false\n")
        run("original-notes",["/usr/bin/python3","-B",w/"tests/notes-owner-intent/run_host_tests.py","--source",w,"--output",o/"notes","--release8"])
        n=json.loads((o/"notes/RESULT.json").read_text())
        if not(n["passed"] and n["source_unchanged"]):raise RuntimeError("original Notes gate")
        original["notes"]=ref(o/"notes/RESULT.json");counts["original_notes"]={k:n[k] for k in ("cases","assertions")}
        test_class("note","NotesNaturalShortHostTest",o/"notes/classes",
                   r"NOTES_NATURAL_SHORT_CASES=(\d+)\nNOTES_NATURAL_SHORT_ASSERTIONS=(\d+)\nNOTES_NATURAL_SHORT_PASSED phone_tested=false note_saved=false\n")
        run("original-auto",["/usr/bin/python3","-B",w/"tests/native-auto-target/run_host.py","--source",w,"--output",o/"auto","--java-home",j,"--json-jar",jar])
        au=json.loads((o/"auto/RESULT.json").read_text())
        if not(au["all_pass"] and au["source_unchanged"]):raise RuntimeError("actual automatic UI gate")
        original["auto"]=ref(o/"auto/RESULT.json");counts["original_auto"]={k:au["cases"][k] for k in ("cases","assertions")}
        test_class("selection","NaturalEntrySelectionHostTest",o/"auto/classes",
                   r"NATURAL_SELECTION_CASES=(\d+)\nNATURAL_SELECTION_ASSERTIONS=(\d+)\nNATURAL_SELECTION_PASSED synthetic_identity_and_schedule=true host_clock_producer=true phone_tested=false\n")
        # The old standalone's source list predates the actual Manual owner type.
        # Only its compile dependency list is extended. Its prepare/main, current
        # production classes, original case names/expectations and all ports run.
        entry=o/"provider-entry.py"
        entry_text="""import importlib.util,sys
from pathlib import Path
w=Path(sys.argv[1]);p=w/'tests/native-app-provider/run_host.py'
spec=importlib.util.spec_from_file_location('natural_current_provider',p)
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
assert 'NativeOrderPreviewManual' not in m.EXTRA_SOURCES
m.EXTRA_SOURCES=m.EXTRA_SOURCES+['NativeOrderPreviewManual']
sys.argv=[str(p),'--source',str(w),'--output',sys.argv[2],'--java-home',sys.argv[3],'--json-jar',sys.argv[4]]
raise SystemExit(m.main())
"""
        put(entry,entry_text.encode())
        run("original-provider-with-current-manual-type",["/usr/bin/python3","-B",entry,w,o/"provider",j,jar],360)
        pr=json.loads((o/"provider/RESULT.json").read_text())
        if not(pr["all_pass"] and pr["inputs_unchanged"] and pr["tools_unchanged"]):raise RuntimeError("original provider cases")
        original["provider_with_declared_compile_dependency"]=ref(o/"provider/RESULT.json")
        original["provider_dependency_entry"]=ref(entry)
        counts["original_provider"]={k:pr["cases"][k] for k in ("cases","assertions")}
        classes=o/"fare-classes";classes.mkdir();cp=str(o/"provider/classes")+os.pathsep+str(jar)
        run("fare-compile",[j/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",cp,"-d",classes,w/"tests/natural-owner-entry/NaturalCtripFareHostTest.java"])
        run("fare-cases",[j/"bin/java","-Xmx512m","-cp",str(classes)+os.pathsep+cp,"org.trillionnium.hepta.local.NaturalCtripFareHostTest",w/"tests/native-app-provider/fixtures",o/"fare-cases"])
        fare=json.loads((o/"fare-cases/RESULT.json").read_text())
        if not fare["passed"] or fare["phone_operations"]!=0:raise RuntimeError("actual displayed-price cases")
        original["fare"]=ref(o/"fare-cases/RESULT.json");counts["fare"]={k:fare[k] for k in ("cases","assertions")}
        if {k:counts[k] for k in ("date","note","selection","fare")}!={"date":{"cases":66,"assertions":367},
                "note":{"cases":44,"assertions":215},"selection":{"cases":11,"assertions":40},"fare":{"cases":12,"assertions":63}}:
            raise RuntimeError("new complete focused case set differs")
        passed=True
    except Exception as failure:error=type(failure).__name__+": "+str(failure)
    after=[ref(p) for p in inputs];passed=passed and before==after
    result=dict(schema="hepta.natural-owner-entry-host.v1",passed=passed,error=error,phone_operations=0,
                source_before=before,source_after=after,source_unchanged=before==after,stages=stages,counts=counts,results=original,
                synthetic_date_fixtures=True,clock_producer_executed_on_host_only=True,synthetic_identity_model_effect_cleanup_ports=True,
                original_saved_result_xml_unchanged=True,synthetic_price_mutations_labelled=True,
                phone_business_verified=False,provider_route_scope_not_expanded=True,city_picker_not_implemented_by_this_gate=True)
    receipt=put(o/"RESULT.json",(json.dumps(result,ensure_ascii=False,indent=2)+"\n").encode())
    print(json.dumps(dict(passed=passed,error=error,result=receipt,counts=counts),ensure_ascii=False))
    if not passed and stages:
        print(Path(stages[-1]["stdout"]["path"]).read_text()[-4000:])
        print(Path(stages[-1]["stderr"]["path"]).read_text()[-12000:])
    return 0 if passed else 1
if __name__=="__main__":raise SystemExit(main())
