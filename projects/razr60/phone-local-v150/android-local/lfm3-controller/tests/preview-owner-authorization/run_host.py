#!/usr/bin/env python3
"""Real preview156 disabled UI and current saved targets. No device operations."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
for name in ("source","compiled-app","baseline-app","out","entry","settings"):
 p.add_argument("--"+name,type=Path,required=True)
a=p.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False);classes=out/"classes";classes.mkdir()
P=Path("/home/qq/hepta-razr-941a-20261205");J=P/"toolchains-audit-r1/jdk-17.0.21+9"
A=P/"toolchain-android-r1/platform-api36/android-36/android.jar";Q=P/"toolchains-audit-r1/json-20240303.jar";D=P/"candidate149-integrated-r1"
pins=json.loads((a.source/"native/calendar-ocr-runtime-pins.json").read_text())
jars=[D/"ocr-java"/Path(x["path"]).name for x in pins["java_jars"]]
test=Path(__file__).resolve().parent/"PreviewOwnerAuthorizationReplay.java"
legacy=a.source/"tests/native-app-goal/NativeAppGoalHostTest.java"
runtime=a.entry/"after-capture-runtime-config.json"
def ref(p):
 p=p.resolve();b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
inputs=[a.compiled_app,a.baseline_app,A,Q,D/"compile-only-window-infos.jar",*jars,test,legacy,a.settings,a.entry/"review/observation.json",a.entry/"STATE-AFTER.json",runtime]
refs=[ref(p) for p in inputs]
assert ref(a.baseline_app)["sha256"]=="15f4f04c3eb0b236df52de9968272e8a5d7c798966d6799396732cf33c0854db"
report={"schema":"hepta.preview-owner-authorization-qualification.v1","passed":False,"stages":[],"inputs":refs,
 "phone_operations":0,"production_class_overrides":False,"platform_ports":[],"live_start_or_business_proved":False}
def cp(app):return os.pathsep.join(map(str,[classes,Q,app,A,D/"compile-only-window-infos.jar",*jars]))
def run(name,args):
 began=time.monotonic();r=subprocess.run(list(map(str,args)),capture_output=True,timeout=180)
 (out/(name+".stdout")).write_bytes(r.stdout);(out/(name+".stderr")).write_bytes(r.stderr)
 report["stages"].append({"name":name,"exit_code":r.returncode,"seconds":time.monotonic()-began,"command":list(map(str,args)),
  "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
 print(json.dumps({"stage":name,"exit_code":r.returncode,"stdout_tail":r.stdout.decode(errors="replace")[-1400:],
  "stderr_tail":r.stderr.decode(errors="replace")[-3000:] if r.returncode else ""}),flush=True)
 if r.returncode:raise RuntimeError(name+" failed")
try:
 run("javac-tests",[J/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(a.compiled_app),"-d",classes,test,legacy])
 names={p.relative_to(classes).as_posix() for p in classes.rglob("*.class")}
 with zipfile.ZipFile(a.compiled_app)as z:assert not names.intersection(z.namelist()),"production class override"
 assert not any(n.startswith(("android/","org/json/")) for n in names)
 for mode,app in [("baseline",a.baseline_app),("candidate",a.compiled_app)]:
  result=out/(mode.upper()+".json")
  run(mode,[J/"bin/java","-Xmx512m","-cp",cp(app),"org.trillionnium.hepta.local.PreviewOwnerAuthorizationReplay",mode,result,a.entry,a.settings,runtime])
  report[mode]=json.loads(result.read_text());assert report[mode]["passed"]
 assert report["baseline"]["compatibility"]==report["candidate"]["compatibility"],"unchanged owner authorization identities differ"
 report["unchanged_compatibility_owner_count"]=len(report["candidate"]["compatibility"])
 run("existing-native-app-goal",[J/"bin/java","-Xmx512m","-cp",cp(a.compiled_app),"org.trillionnium.hepta.local.NativeAppGoalHostTest"])
 report["existing_native_app_goal"]=json.loads((out/"existing-native-app-goal.stdout").read_text())
 assert refs==[ref(p) for p in inputs],"input or original mutated"
 report["all_inputs_unchanged"]=True;report["passed"]=True
except BaseException as e:report["error"]=repr(e)
(out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({"passed":report["passed"],"error":report.get("error"),"baseline":[report.get("baseline",{}).get("cases"),report.get("baseline",{}).get("assertions")],
 "candidate":[report.get("candidate",{}).get("cases"),report.get("candidate",{}).get("assertions")],"result":ref(out/"RESULT.json")}),flush=True)
sys.exit(0 if report["passed"] else 1)
