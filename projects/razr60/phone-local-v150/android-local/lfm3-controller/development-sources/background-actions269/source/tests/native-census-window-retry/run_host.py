#!/usr/bin/env python3
"""Run the typed-window and spent-successor suites against a complete App jar."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
p=argparse.ArgumentParser()
for name in ("java-home","app-jar","android-jar","json-jar","header-jar","out"):
 p.add_argument("--"+name,type=pathlib.Path,required=True)
p.add_argument("--runtime-jar",type=pathlib.Path,action="append",default=[])
p.add_argument("--previous-retry-jar",type=pathlib.Path)
p.add_argument("--baseline-finish-jar",type=pathlib.Path)
a=p.parse_args();root=pathlib.Path(__file__).resolve().parent
out=a.out.resolve();out.mkdir(parents=True,exist_ok=False);classes=out/"classes";classes.mkdir()
support=root.parent/"native-census-refusal"
sources=[root/"NativeCensusFinishBoundsHostTest.java",root/"NativeCensusWindowRetryHostTest.java",root/"NativeCensusSuccessorBudgetHostTest.java",support/"NativeCensusRefusalHostTest.java",support/"ports/android/os/SystemClock.java"]
def ref(f):
 f=f.resolve();return {"path":str(f),"bytes":f.stat().st_size,"sha256":hashlib.sha256(f.read_bytes()).hexdigest()}
report={"schema":"hepta.native-census-window.portable-host.v1","passed":False,"stages":[],"compiled_app":ref(a.app_jar),
 "test_sources":[ref(x)for x in sources],"production_class_override":False,"declared_framework_port":"android.os.SystemClock",
 "live_owner_positive_scheduling_executed":False,"android_handler_callback_executed":False,"phone_execution":False}
def cp(app):return os.pathsep.join(map(str,[classes,a.json_jar,app,a.android_jar,a.header_jar,*a.runtime_jar]))
def run(name,argv):
 started=time.monotonic();v=subprocess.run(list(map(str,argv)),capture_output=True,timeout=180)
 (out/(name+".stdout")).write_bytes(v.stdout);(out/(name+".stderr")).write_bytes(v.stderr)
 report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":v.returncode,"elapsed_seconds":time.monotonic()-started,
  "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
 if v.returncode:raise RuntimeError(name+": "+v.stderr.decode(errors="replace")[-4000:])
try:
 run("compile-tests",[a.java_home/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp(a.app_jar),"-d",classes,*sources])
 names={x.relative_to(classes).as_posix()for x in classes.rglob("*.class")}
 with zipfile.ZipFile(a.app_jar)as z:assert not names.intersection(z.namelist()),"production shadow"
 assert {x for x in names if x.startswith("android/")}=={"android/os/SystemClock.class"}
 run("complete-census-refusal-regression",[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local.NativeCensusRefusalHostTest",out/"CENSUS-REFUSAL.json"])
 run("finish-translation-evidence",[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local.NativeCensusFinishBoundsHostTest","candidate",out/"FINISH-CANDIDATE.json"])
 run("typed-window-evidence",[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local.NativeCensusWindowRetryHostTest",out/"WINDOW-RETRY.json"])
 run("actual-successor-entrances",[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local.NativeCensusSuccessorBudgetHostTest","candidate",out/"SUCCESSOR-CANDIDATE.json"])
 report["window"]=json.loads((out/"WINDOW-RETRY.json").read_text())
 report["successor"]=json.loads((out/"SUCCESSOR-CANDIDATE.json").read_text())
 report["census_refusal"]=json.loads((out/"CENSUS-REFUSAL.json").read_text())
 report["finish"]=json.loads((out/"FINISH-CANDIDATE.json").read_text())
 assert all(report[k]["all_pass"]for k in ("window","successor","census_refusal","finish"))
 if a.baseline_finish_jar:
  report["baseline_finish_jar"]=ref(a.baseline_finish_jar)
  run("baseline-finish-gap",[a.java_home/"bin/java","-cp",cp(a.baseline_finish_jar),"org.trillionnium.hepta.local.NativeCensusFinishBoundsHostTest","baseline",out/"FINISH-BASELINE.json"])
  report["baseline_finish"]=json.loads((out/"FINISH-BASELINE.json").read_text())
  assert report["baseline_finish"]["all_pass"]and report["baseline_finish"]["baseline_finish_gap_reproduced"]
 if a.previous_retry_jar:
  report["previous_retry_jar"]=ref(a.previous_retry_jar)
  run("previous-spent-proof-gap",[a.java_home/"bin/java","-cp",cp(a.previous_retry_jar),"org.trillionnium.hepta.local.NativeCensusSuccessorBudgetHostTest","baseline",out/"SUCCESSOR-PREVIOUS.json"])
  previous=json.loads((out/"SUCCESSOR-PREVIOUS.json").read_text())
  assert previous["all_pass"]and previous["baseline_final_proof_gap_reproduced"]
  assert previous["counter_zero_outcomes"]==report["successor"]["counter_zero_outcomes"]
  report["counter_zero_outputs_identical"]=True
  report["previous_candidate_gap_reproduced"]=True
 assert [ref(x)for x in sources]==report["test_sources"]
 report["passed"]=True
except BaseException as e:report["error"]=str(e)
(out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
print(json.dumps({"passed":report["passed"],"error":report.get("error"),"window_cases":report.get("window",{}).get("cases"),"successor_cases":report.get("successor",{}).get("cases"),"finish_cases":report.get("finish",{}).get("cases"),"census_refusal_cases":report.get("census_refusal",{}).get("cases")}))
raise SystemExit(0 if report["passed"]else 1)
