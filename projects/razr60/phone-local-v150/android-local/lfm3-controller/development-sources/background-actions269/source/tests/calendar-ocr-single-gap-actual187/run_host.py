#!/usr/bin/env python3
"""Exact failed187 calendar through production188; HOST only, no native OCR or model."""
import argparse,hashlib,json,os,subprocess,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
for n in ("source","baseline-app","out","task","java-home","json-jar","android-jar"):p.add_argument("--"+n,type=Path,required=True)
p.add_argument("--candidate-jar",type=Path)
p.add_argument("--legacy-task",type=Path);p.add_argument("--legacy-settings",type=Path)
a=p.parse_args();s=a.source.resolve();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
here=Path(__file__).resolve().parent;test=here/"CalendarOcrSingleGapActual187HostTest.java"
legacy=s/"tests/calendar-ocr-band-actual181/CalendarOcrCommonBandActual181HostTest.java"
source=s/"src/org/trillionnium/hepta/local/NativeCalendarOcrEvidence.java"
base=a.baseline_app.resolve();Q=a.json_jar.resolve();A=a.android_jar.resolve();J=a.java_home.resolve();task=a.task.resolve()
def ref(path):
 path=Path(path).resolve();b=path.read_bytes()
 return {"path":str(path),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def refs(paths):return [ref(x) for x in sorted(set(paths))]
pins=json.loads((here/"ORIGINAL-INPUTS.json").read_text())
assert task.name=="b9fae7851a244c4d8d687abd4632980f"
for name,pin in pins.items():
 v=ref(task/name);assert v["bytes"]==pin["bytes"]and v["sha256"]==pin["sha256"],name
assert ref(base)["sha256"]=="7d381cbf46d47c84b84cfa48535039f9cd0891ee7eec4929aaace0c71aec85b3"
fixedpaths=[base,Q,A,source,test,here/"ORIGINAL-INPUTS.json",Path(__file__),*[task/x for x in pins]]
if a.legacy_task or a.legacy_settings:
 assert a.legacy_task and a.legacy_settings
 assert ref(a.legacy_settings)["sha256"]=="881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2"
 fixedpaths+=[legacy,a.legacy_settings]
fixed=refs(fixedpaths)
report={"schema":"hepta.calendar-ocr-single-gap188-qualification.v1","passed":False,"stages":[],"fixed_inputs":fixed,
 "phone_operations":0,"native_OCR_invocations":0,"model_invocations":0,"business_completion_proved":False,
 "historical187_task_remains_failed":True,"basis":"Exact failed187 inputs and named HOST counterfactuals; no live Android ownership or input permit."}
def stage(name,cmd,timeout=120):
 start=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=timeout,cwd=out)
 stdout=out/(name+".stdout");stderr=out/(name+".stderr");stdout.write_bytes(r.stdout);stderr.write_bytes(r.stderr)
 report["stages"].append({"name":name,"argv":list(map(str,cmd)),"cwd":str(out),"exit_code":r.returncode,
  "seconds":time.monotonic()-start,"stdout":ref(stdout),"stderr":ref(stderr)})
 print(json.dumps({"stage":name,"exit_code":r.returncode,"stdout":r.stdout.decode(errors="replace")[-500:],
  "stderr":r.stderr.decode(errors="replace")[-4500:]if r.returncode else""}),flush=True)
 if r.returncode:raise RuntimeError(name+" failed")
try:
 if a.candidate_jar:app=a.candidate_jar.resolve();report["candidate_kind"]="complete_external_JAR"
 else:
  prod=out/"production-classes";prod.mkdir()
  stage("compile-one-production-family",[J/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-implicit:none","-sourcepath","",
   "-cp",os.pathsep.join(map(str,[Q,base,A])),"-d",prod,source])
  app=out/"candidate-overlay.jar";prefix="org/trillionnium/hepta/local/NativeCalendarOcrEvidence"
  replacements={f.relative_to(prod).as_posix():f.read_bytes()for f in prod.rglob("*.class")}
  assert replacements and all(x.startswith(prefix)for x in replacements)
  with zipfile.ZipFile(base)as old,zipfile.ZipFile(app,"w",zipfile.ZIP_DEFLATED)as z:
   for name in old.namelist():
    if name not in replacements:z.writestr(name,old.read(name))
   for name,body in replacements.items():z.writestr(name,body)
  report["candidate_kind"]="one_production_family_overlay_on_exact_complete187_JAR"
 report["candidate_jar"]=ref(app)
 with zipfile.ZipFile(base)as old,zipfile.ZipFile(app)as new:
  oldnames={x for x in old.namelist()if x.endswith(".class")};newnames={x for x in new.namelist()if x.endswith(".class")}
  assert oldnames==newnames,"no production membership change"
  changed=sorted(x for x in oldnames if old.read(x)!=new.read(x))
  assert changed and all(x.startswith("org/trillionnium/hepta/local/NativeCalendarOcrEvidence")for x in changed)
  report["changed_production_classes"]=changed
 classes=out/"test-classes";classes.mkdir();cp=lambda jar:os.pathsep.join(map(str,[classes,Q,jar,A]))
 sources=[test]+([legacy]if a.legacy_task else[])
 stage("compile-test",[J/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-implicit:none","-sourcepath","",
  "-cp",cp(app),"-d",classes,*sources])
 generated={f.relative_to(classes).as_posix()for f in classes.rglob("*.class")}
 with zipfile.ZipFile(app)as z:assert not generated.intersection(z.namelist()),"tests must not shadow production"
 for mode,jar in [("baseline187",base),("candidate188",app)]:
  dest=out/(mode+".json")
  stage(mode,[J/"bin/java","-Xmx768m","-Djava.awt.headless=true","-cp",cp(jar),
   "org.trillionnium.hepta.local.CalendarOcrSingleGapActual187HostTest",mode,dest,task])
  report[mode]=json.loads(dest.read_text());assert report[mode]["passed"]
 if a.legacy_task:
  dest=out/"legacy181.json"
  stage("legacy181-unchanged-main",[J/"bin/java","-Xmx768m","-Djava.awt.headless=true","-cp",cp(app),
   "org.trillionnium.hepta.local.CalendarOcrCommonBandActual181HostTest","candidate181",dest,a.legacy_task,a.legacy_settings])
  report["legacy181"]=json.loads(dest.read_text());assert report["legacy181"]["passed"]
 else:report["legacy181"]="not executed by this invocation; needs real historical task/settings"
 assert fixed==refs(fixedpaths);report["all_bound_inputs_unchanged"]=True;report["passed"]=True
except BaseException as e:report["error"]=repr(e)
(out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":ref(out/"RESULT.json"),
 "baseline":[report.get("baseline187",{}).get("cases"),report.get("baseline187",{}).get("assertions")],
 "candidate":[report.get("candidate188",{}).get("cases"),report.get("candidate188",{}).get("assertions")]}),flush=True)
raise SystemExit(0 if report["passed"] else 1)
