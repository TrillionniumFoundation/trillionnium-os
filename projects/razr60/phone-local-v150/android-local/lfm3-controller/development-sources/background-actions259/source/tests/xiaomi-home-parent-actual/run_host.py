#!/usr/bin/env python3
"""Actual c228 complete HOME pair and recorded failed parent. Host only."""
import argparse, hashlib, json, os, pathlib, subprocess, tempfile, traceback, zipfile
P=pathlib.Path("/home/qq/hepta-razr-941a-20261205")
PRODUCTION_SHA="347ee42cced3c9b8940751619176bf5f5539498d99ce5e410f230e2494694712"
BASELINE_JAR_SHA="c9e8027b70e3ee9605bd07b2d06aeffda3fd4d5f03dbef07e89138e92e7619d5"
TASK="c22849f5d3d54dcfab482cc5b8c3d726"
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def inventory(root):return {p.relative_to(root).as_posix():sha(p) for p in sorted(root.rglob("*")) if p.is_file()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","compiled-app","baseline","fixture","out"):ap.add_argument("--"+n,type=pathlib.Path,required=True)
 a=ap.parse_args();s=a.source.resolve();app=a.compiled_app.resolve();base=a.baseline.resolve();fixture=a.fixture.resolve();out=a.out.resolve()
 out.mkdir(parents=True,exist_ok=False)
 java=s/"tests/xiaomi-home-parent-actual/XiaomiHomeParentActualReplay.java"
 prod=s/"src/org/trillionnium/hepta/local/NativeActionSnapshotCheck.java"
 jdk=P/"toolchains-audit-r1/jdk-17.0.21+9";jsonjar=P/"toolchains-audit-r1/json-20240303.jar";android=P/"toolchain-android-r1/platform-api36/android-36/android.jar"
 refs=inventory(fixture);testpin=sha(java);inputs={str(p):sha(p) for p in (app,base,java,jsonjar,android,prod)}
 report={"schema":"hepta.xiaomi164-home-parent-host-qualification.v1","passed":False,"steps":[],
  "source":str(s),"compiled_app":str(app),"compiled_app_sha256":sha(app),"baseline":str(base),"baseline_sha256":sha(base),
  "fixture":str(fixture),"fixture_hashes":refs,"fixture_files":len(refs),"test_sha256":testpin,"production_sha256":sha(prod),
  "phone_operations":0,"model_inference":False,"observation_published":False,"business_success":False,
  "actual_first_failed_C_original_A_and_PNG_unavailable":True,"retained_later_complete_pair_and_failed_path_are_actual":True,
  "host_only_unpublished_observation_marker":True,"Android_framework_ports":[],"production_class_overrides":False}
 def save():(out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
 def run(name,argv):
  r=subprocess.run(list(map(str,argv)),cwd=s,capture_output=True,timeout=180)
  (out/(name+".stdout")).write_bytes(r.stdout);(out/(name+".stderr")).write_bytes(r.stderr)
  report["steps"].append({"name":name,"argv":list(map(str,argv)),"exit_code":r.returncode,"stdout_sha256":sha(out/(name+".stdout")),"stderr_sha256":sha(out/(name+".stderr"))})
  save()
  if r.returncode:raise RuntimeError(name+": "+r.stderr.decode(errors="replace")[-8000:])
 try:
  assert fixture.name==TASK and len(refs)==15,"exact complete task export"
  assert refs["result.json"]=="66ec6944733e99f6f13b02f5955c9a13a66f9089b5546b43e289da691d4d8363"
  assert refs["failed-native-census.json"]=="00be3626076d7ca5a3ccad043536fd0bda20faf15ee2f2e01797e4df348be421"
  assert sha(prod)==PRODUCTION_SHA and sha(base)==BASELINE_JAR_SHA,"reviewed exact candidate/base"
  with tempfile.TemporaryDirectory(prefix="xiaomi164-parent-host-",dir="/tmp") as tmp:
   classes=pathlib.Path(tmp)/"classes";classes.mkdir()
   cp=lambda jar:os.pathsep.join(map(str,(classes,jsonjar,jar,android)))
   run("compile-tests",[jdk/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(app),"-d",classes,java])
   names={p.relative_to(classes).as_posix() for p in classes.rglob("*.class")}
   assert not any(n.startswith("android/") for n in names),"no Android shadow ports"
   for jar in (base,app):
    with zipfile.ZipFile(jar) as z:assert not names.intersection(z.namelist()),"no production overrides"
   report["results"]=[];values={}
   for mode,jar in (("baseline",base),("candidate",app)):
    rp=out/(mode+".json")
    run(mode,[jdk/"bin/java","-cp",cp(jar),"org.trillionnium.hepta.local.XiaomiHomeParentActualReplay",mode,fixture,rp])
    v=json.loads(rp.read_text());assert v["passed"] is True and v["mode"]==mode and v["phone_operations"]==0
    assert v["business_success"] is False and v["observation_published"] is False
    report["results"].append({"mode":mode,"path":str(rp),"sha256":sha(rp),"cases":v["cases"],"assertions":v["assertions"]});values[mode]=v
   for k in ("actual_before_snapshot_sha256","actual_after_snapshot_sha256"):
    assert values["baseline"][k]==values["candidate"][k],"actual full snapshots changed across implementation"
  assert refs==inventory(fixture),"original task files changed"
  assert inputs=={str(p):sha(p) for p in (app,base,java,jsonjar,android,prod)},"source/artifact/dependency changed"
  report.update(passed=True,originals_unchanged=True,source_and_artifacts_unchanged=True)
 except BaseException as e:report.update(error=str(e),traceback=traceback.format_exc())
 save()
 print(json.dumps({"passed":report["passed"],"error":report.get("error"),"results":report.get("results"),"report":str(out/"RESULT.json"),"report_sha256":sha(out/"RESULT.json")}),flush=True)
 raise SystemExit(0 if report["passed"] else 1)
if __name__=="__main__":main()
