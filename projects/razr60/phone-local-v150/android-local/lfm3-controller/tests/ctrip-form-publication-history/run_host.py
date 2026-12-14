#!/usr/bin/env python3
"""Actual Ctrip160 full-census replay plus private publication gate. No phone."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
B=pathlib.Path("/home/qq/hepta-razr-20261207-6a4173")
P=pathlib.Path("/home/qq/hepta-razr-941a-20261205")
TASK="9f7c7850c1a24677a547720664fc6eac"
def sha(p):return hashlib.sha256(pathlib.Path(p).read_bytes()).hexdigest()
def main():
 p=argparse.ArgumentParser()
 p.add_argument("--compiled-app",type=pathlib.Path,required=True);p.add_argument("--out",type=pathlib.Path,required=True)
 p.add_argument("--baseline-app",type=pathlib.Path,default=B/"integration160/build160-r1/compiled-app.jar")
 p.add_argument("--task-dir",type=pathlib.Path,default=B/"task155-originals"/(TASK+"-r1")/"exact-task-originals/files/control-tasks"/TASK)
 a=p.parse_args();a.out.mkdir(parents=True,exist_ok=False)
 root=pathlib.Path(__file__).resolve().parent;tests=root.parent;source=tests.parent
 j=P/"toolchains-audit-r1/jdk-17.0.21+9";android=P/"toolchain-android-r1/platform-api36/android-36/android.jar";jsonjar=P/"toolchains-audit-r1/json-20240303.jar";header=P/"candidate149-integrated-r1/compile-only-window-infos.jar"
 runtime=[P/"candidate149-integrated-r1/ocr-java"/n for n in ["ppocr6-sync-engine.jar","opencv453-ocr.jar","onnxruntime-android-1.21.1.jar","kotlin-stdlib-2.1.0.jar","annotations-23.0.0.jar"]]
 report={"schema":"hepta.ctrip-form-publication-actual-host.v1","passed":False,"phone_operations":0,"stages":[],"compiled_app":str(a.compiled_app),"compiled_app_sha256":sha(a.compiled_app)}
 def run(name,argv):
  q=subprocess.run(list(map(str,argv)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=90)
  (a.out/(name+".stdout")).write_bytes(q.stdout);(a.out/(name+".stderr")).write_bytes(q.stderr)
  report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":q.returncode})
  if q.returncode:raise RuntimeError(name+": "+q.stderr.decode(errors="replace")[-5000:])
 try:
  originals={str(x):sha(x) for x in sorted(a.task_dir.iterdir()) if x.is_file()}
  assert len(originals)==40 and all(not pathlib.Path(x).is_symlink() for x in originals)
  assert sha(a.task_dir/"result.json")=="206f10776a911b4b2fc3d6e0a3aa3a8c58b4d1ce3a292ffabdf377a3443a1585"
  assert sha(a.task_dir/"failed-native-census.json")=="fdedd85fc7a333bee21b815cb7b7c4af1b590cef755f5f8035c7f3ca22126efd"
  (a.out/"ORIGINALS.json").write_text(json.dumps(originals,indent=2)+"\n")
  names=["NativeCtripFormObservation","NativeActionSnapshotCheck","NativeAppSession","NativeCalendarDateProtocol","ObservationStabilityGate","NativeAppEvidence"]
  checked=[]
  with zipfile.ZipFile(a.baseline_app) as old,zipfile.ZipFile(a.compiled_app) as new:
   for n in old.namelist():
    if any(n=="org/trillionnium/hepta/local/"+x+".class" or n.startswith("org/trillionnium/hepta/local/"+x+"$") for x in names):
     assert old.read(n)==new.read(n),n;checked.append(n)
  assert checked;report["unchanged_classifier_action_session_deadline_classes"]=checked
  classes=a.out/"classes";classes.mkdir()
  files=[root/"CtripFormPublicationActualHostTest.java",tests/"ctrip-form-forward-baseline/CtripForwardBaselineHostTest.java",tests/"ctrip-form-forward-baseline/ports/android/os/SystemClock.java"]
  def cp(app):return os.pathsep.join(map(str,[classes,jsonjar,app,android,header]+runtime))
  run("compile-tests",[j/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(a.compiled_app),"-d",classes]+files)
  compiled={x.relative_to(classes).as_posix() for x in classes.rglob("*.class")}
  with zipfile.ZipFile(a.compiled_app) as z:assert not compiled.intersection(z.namelist()),"production shadow"
  assert {x for x in compiled if x.startswith("android/")}=={"android/os/SystemClock.class"}
  for kind,jar in [("baseline",a.baseline_app),("candidate",a.compiled_app)]:
   out=a.out/(kind+".json");run(kind,[j/"bin/java","-cp",cp(jar),"org.trillionnium.hepta.local.CtripFormPublicationActualHostTest",kind,a.task_dir,out])
   result=json.loads(out.read_text());assert result["passed"] is True;report[kind]={"path":str(out),"sha256":sha(out),"cases":result["cases"],"assertions":result["assertions"]}
  assert originals=={x:sha(x) for x in originals}
  report.update(passed=True,actual_original_files_unchanged=len(originals),declared_platform_ports=["android.os.SystemClock"],
   Android_window_IO_executed=False,Service_callback_queue_executed=False,live_publication_verified=False,business_success=False,
   source_files={str(x):sha(x) for x in files+[pathlib.Path(__file__)]})
 except BaseException as e:report["error"]=str(e)
 (a.out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
 print(json.dumps({"path":str(a.out/"RESULT.json"),"sha256":sha(a.out/"RESULT.json"),"passed":report["passed"],"baseline":report.get("baseline"),"candidate":report.get("candidate"),"error":report.get("error")},ensure_ascii=False))
 raise SystemExit(0 if report["passed"] else 1)
if __name__=="__main__":main()
