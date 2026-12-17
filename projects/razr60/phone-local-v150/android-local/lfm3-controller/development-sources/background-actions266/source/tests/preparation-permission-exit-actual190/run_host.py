#!/usr/bin/env python3
"""HOST-only actual190 recovery replay; never reads or modifies a phone."""
import argparse, hashlib, json, subprocess, zipfile
from pathlib import Path
def sha(p): return hashlib.sha256(Path(p).read_bytes()).hexdigest()
def main():
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument("--baseline-app",type=Path,required=True)
 p.add_argument("--compiled-app",type=Path)
 p.add_argument("--pre-live-app",type=Path,required=True)
 p.add_argument("--task-root",type=Path,required=True)
 p.add_argument("--journal",type=Path,required=True)
 p.add_argument("--control",type=Path,required=True)
 p.add_argument("--jdk",type=Path,required=True)
 p.add_argument("--json-jar",type=Path,required=True)
 p.add_argument("--android-jar",type=Path,required=True)
 p.add_argument("--recents",type=Path,required=True)
 p.add_argument("--parsed-census",type=Path,required=True)
 p.add_argument("--activities",type=Path,required=True)
 p.add_argument("--out",type=Path,required=True)
 a=p.parse_args(); out=a.out.resolve();out.mkdir(parents=True,exist_ok=True)
 if (out/"RESULT.json").exists(): raise RuntimeError("refuse to overwrite report")
 here=Path(__file__).resolve().parent;repo=here.parent.parent
 source=repo/"src/org/trillionnium/hepta/background/RetainedPreparationPermissionExitOrigin.java"
 test=here/"PreparationPermissionExitActual190HostTest.java"
 test_sources=sorted(here.glob("*.java"))
 baseline=a.baseline_app.resolve()
 originals=[a.journal,a.control,*sorted((a.task_root/"control-tasks/c4d7b943e5b6470896c0236ceaf5c2c5").glob("*"))]
 protected=[source,*test_sources,baseline,a.pre_live_app,a.json_jar,a.android_jar,a.recents,a.parsed_census,a.activities,*[q for q in originals if q.is_file()]]
 if a.compiled_app:protected.append(a.compiled_app)
 before={str(q.resolve()):sha(q) for q in protected}
 steps=[]
 def run(name,argv):
  r=subprocess.run(list(map(str,argv)),capture_output=True,text=True)
  (out/(name+".stdout")).write_text(r.stdout);(out/(name+".stderr")).write_text(r.stderr)
  step={"name":name,"argv":list(map(str,argv)),"exit_code":r.returncode};steps.append(step)
  if r.returncode: raise RuntimeError(name+" failed; see "+str(out/(name+".stderr")))
  return r
 report={"schema":"hepta.permission-exit-actual190-qualification.v1","passed":False,"phone_operations":0,"steps":steps,
         "baseline_app":str(baseline),"baseline_sha256":sha(baseline),"inputs_before":before,
         "current_absence_proved":False,"production_runtime_replayed":False,
         "fixture_scope":"actual archived original bytes; synthetic HOST descriptors, current-controller metadata and expiry-relative recovery clock",
         "captures_atomic":False}
 try:
  deps=[a.json_jar,a.android_jar]
  if a.compiled_app: candidate=a.compiled_app.resolve()
  else:
   classes=out/"production-classes";classes.mkdir()
   run("production-javac",[a.jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",":".join(map(str,[baseline,*deps])),"-d",classes,source])
   changed=list(classes.rglob("*.class"))
   expected="org/trillionnium/hepta/background/RetainedPreparationPermissionExitOrigin.class"
   assert [str(q.relative_to(classes)) for q in changed]==[expected]
   candidate=out/"candidate-overlay.jar"
   with zipfile.ZipFile(baseline) as src,zipfile.ZipFile(candidate,"w") as dest:
    for info in src.infolist():
     dest.writestr(info,(classes/expected).read_bytes() if info.filename==expected else src.read(info))
   with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(candidate) as new:
    assert set(old.namelist())==set(new.namelist())
    delta=[n for n in old.namelist() if old.read(n)!=new.read(n)]
    assert delta==[expected],delta
    report["changed_class_entries"]=delta
    report["unchanged_class_entries"]=sum(n.endswith(".class") and n not in delta for n in old.namelist())
  report.update({"candidate_app":str(candidate),"candidate_sha256":sha(candidate)})
  testclasses=out/"test-classes";testclasses.mkdir()
  run("test-javac",[a.jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",":".join(map(str,[candidate,*deps])),"-d",testclasses,*test_sources])
  tests=[str(q.relative_to(testclasses)).replace("/",".")[:-6] for q in testclasses.rglob("*.class")]
  with zipfile.ZipFile(candidate) as z:
   assert not any(n.replace(".","/")+".class" in z.namelist() for n in tests)
  report["production_class_shadows"]=0;report["test_classes"]=tests
  runs=[]
  for name,mode,jar,main in [("baseline190","baseline190",baseline,"PreparationPermissionExitActual190HostTest"),("candidate191","candidate191",candidate,"PreparationPermissionExitActual190HostTest"),("pre-live","pre-live",a.pre_live_app,"PermissionExitPreservedLiveActual190HostTest"),("candidate191-live","candidate191",candidate,"PermissionExitPreservedLiveActual190HostTest")]:
   reportfile=out/(name+".json")
   run(name,[a.jdk/"bin/java","-cp",":".join(map(str,[testclasses,jar,*deps])),
     "org.trillionnium.hepta.background."+main,mode,reportfile,
     a.task_root,a.journal,a.control,a.recents,a.parsed_census,a.activities])
   value=json.loads(reportfile.read_text());assert value["passed"]
   runs.append({"name":name,"mode":mode,"file":str(reportfile),"sha256":sha(reportfile),"cases":value["cases"],"assertions":value["assertions"]})
  report["runs"]=runs
  report["passed"]=True
 except Exception as e:
  report["error"]=str(e)
 finally:
  after={str(q.resolve()):sha(q) for q in protected}
  report["inputs_after"]=after;report["inputs_unchanged"]=before==after
  report["passed"]=bool(report["passed"] and report["inputs_unchanged"])
  target=out/"RESULT.json";target.write_text(json.dumps(report,indent=2)+"\n")
  print(json.dumps({"passed":report["passed"],"report":str(target),"sha256":sha(target),"runs":report.get("runs"),"error":report.get("error")}),flush=True)
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
