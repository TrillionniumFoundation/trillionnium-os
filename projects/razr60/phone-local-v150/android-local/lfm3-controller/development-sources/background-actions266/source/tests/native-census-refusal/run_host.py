#!/usr/bin/env python3
"""Host-only qualification of compiled production census gates and diagnostics."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
p=argparse.ArgumentParser()
p.add_argument("--java-home",type=pathlib.Path,required=True)
p.add_argument("--app-jar",type=pathlib.Path,required=True)
p.add_argument("--android-jar",type=pathlib.Path,required=True)
p.add_argument("--json-jar",type=pathlib.Path,required=True)
p.add_argument("--header-jar",type=pathlib.Path,required=True)
p.add_argument("--runtime-jar",type=pathlib.Path,action="append",default=[])
p.add_argument("--baseline-jar",type=pathlib.Path)
p.add_argument("--out",type=pathlib.Path,required=True)
a=p.parse_args()
root=pathlib.Path(__file__).resolve().parent
out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
classes=out/"classes";classes.mkdir()
def ref(x):
 x=x.resolve();return {"path":str(x),"bytes":x.stat().st_size,"sha256":hashlib.sha256(x.read_bytes()).hexdigest()}
sources=[root/"NativeCensusRefusalHostTest.java",root/"NativeCensusOriginalGateHostTest.java",root/"ports/android/os/SystemClock.java"]
report={"schema":"hepta.native-census-refusal.portable-host.v1","passed":False,"phone_execution":False,"android_service_lifecycle_executed":False,
 "production_class_override":False,"declared_platform_port":"android.os.SystemClock","detached_java_carriers":True,
 "retry_added":False,"stages":[],"test_sources":[ref(x)for x in sources],"compiled_app":ref(a.app_jar)}
def run(name,argv):
 start=time.monotonic();v=subprocess.run(list(map(str,argv)),capture_output=True,timeout=180)
 (out/(name+".stdout")).write_bytes(v.stdout);(out/(name+".stderr")).write_bytes(v.stderr)
 report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":v.returncode,"elapsed_seconds":time.monotonic()-start})
 if v.returncode:raise RuntimeError(name+": "+v.stderr.decode(errors="replace")[-4000:])
def cp(jar):
 return os.pathsep.join(map(str,[classes,a.json_jar,jar,a.android_jar,a.header_jar,*a.runtime_jar]))
try:
 run("compile-tests",[a.java_home/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp(a.app_jar),"-d",classes,*sources])
 names={x.relative_to(classes).as_posix()for x in classes.rglob("*.class")}
 with zipfile.ZipFile(a.app_jar)as z:
  assert not names.intersection(z.namelist()),"test classes may not replace production"
 assert {x for x in names if x.startswith("android/")}=={"android/os/SystemClock.class"}
 for label,main in [("DIAGNOSTICS","NativeCensusRefusalHostTest"),("CURRENT-GATES","NativeCensusOriginalGateHostTest")]:
  run(label,[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local."+main,out/(label+".json")])
 if a.baseline_jar:
  report["baseline_app"]=ref(a.baseline_jar)
  run("BASELINE-GATES",[a.java_home/"bin/java","-cp",cp(a.baseline_jar),"org.trillionnium.hepta.local.NativeCensusOriginalGateHostTest",out/"BASELINE-GATES.json"])
  assert json.loads((out/"CURRENT-GATES.json").read_text())==json.loads((out/"BASELINE-GATES.json").read_text()),"original gate outputs changed"
  report["baseline_gate_outputs_identical"]=True
 report["diagnostics"]=json.loads((out/"DIAGNOSTICS.json").read_text())
 report["current_gate_cases"]=json.loads((out/"CURRENT-GATES.json").read_text())["cases"]
 report["passed"]=True
except BaseException as e:report["error"]=str(e)
(out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
print(json.dumps({k:report.get(k)for k in ["passed","error","current_gate_cases","baseline_gate_outputs_identical"]}))
raise SystemExit(0 if report["passed"]else 1)
