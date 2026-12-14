#!/usr/bin/env python3
"""Actual Ctrip163 PIXELS FORM source replay. No phone or Android IO."""
import argparse,hashlib,json,os,pathlib,subprocess,tempfile,traceback,zipfile
B=pathlib.Path("/home/qq/hepta-razr-20261207-6a4173");P=pathlib.Path("/home/qq/hepta-razr-941a-20261205")
TASK="d5daee6bc9fb452aa463bec61f72fee3"
def sha(p):return hashlib.sha256(pathlib.Path(p).read_bytes()).hexdigest()
def main():
 p=argparse.ArgumentParser();p.add_argument("--compiled-app",type=pathlib.Path,required=True);p.add_argument("--out",type=pathlib.Path,required=True)
 p.add_argument("--baseline-app",type=pathlib.Path,default=B/"integration164/build164-r1/compiled-app.jar")
 p.add_argument("--candidate-reference",type=pathlib.Path,default=B/"ctrip163-pixel-form165/compile-r1/compiled-app.jar")
 p.add_argument("--task-dir",type=pathlib.Path,default=B/"task155-originals"/(TASK+"-r1")/"exact-task-originals/files/control-tasks"/TASK)
 a=p.parse_args();a.out.mkdir(parents=True,exist_ok=False);root=pathlib.Path(__file__).resolve().parent
 report={"schema":"hepta.ctrip165-pixel-form-actual-host.v1","passed":False,"phone_operations":0,"steps":[]}
 def save():(a.out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
 def run(name,argv):
  r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=120)
  (a.out/(name+".stdout")).write_bytes(r.stdout);(a.out/(name+".stderr")).write_bytes(r.stderr)
  report["steps"].append({"name":name,"argv":list(map(str,argv)),"exit_code":r.returncode});save()
  if r.returncode:raise RuntimeError(name+": "+r.stderr.decode(errors="replace")[-6000:]+r.stdout.decode(errors="replace")[-1000:])
 try:
  assert sha(a.baseline_app)=="f4194602b06ff1986a18a0dd9d688dd5bc34581c793699455f7df2498c0739a1"
  assert sha(a.candidate_reference)=="b0d687a9afe6e50b5bf321fdb02a5fd5d99e618f6ca7bc06a8e8db3773d1083c"
  originals={str(x):sha(x) for x in sorted(a.task_dir.iterdir()) if x.is_file()}
  assert len(originals)==71 and all(not pathlib.Path(x).is_symlink() for x in originals)
  assert sha(a.task_dir/"result.json")=="8e02eca2fb73f71200e1a56f52705f8923aca03e10154b3715f7edac953e5a9f"
  assert sha(a.task_dir/"native-app-frame-a26313669bee444983e4ed58d14bbdc7.json")=="a13157d6be7018ee2de7e807923c95a9cf20585dffae7be52f47dd746236a058"
  assert sha(a.task_dir/"native-app-frame-6affb2176bdf46c1b457209ecb87b587.json")=="4eb159a89474bb36acf399bc262ab372df45a9b5712c2bd0a806cce020ccb738"
  (a.out/"ORIGINALS.json").write_text(json.dumps(originals,indent=2)+"\n")
  pure=["NativeActionSnapshotCheck","NativeCtripFormObservation","NativeAppEvidence","NativeAppObservation","ObservationCaptureEvidence","ActionExecutionState","NativeAppSession"]
  checked=[];service=[]
  with zipfile.ZipFile(a.baseline_app) as old,zipfile.ZipFile(a.compiled_app) as new,zipfile.ZipFile(a.candidate_reference) as ref:
   for n in old.namelist():
    if any(n=="org/trillionnium/hepta/local/"+x+".class" or n.startswith("org/trillionnium/hepta/local/"+x+"$") for x in pure):
     assert old.read(n)==new.read(n),"existing authority/classifier changed: "+n;checked.append(n)
   for n in ref.namelist():
    if n.startswith("org/trillionnium/hepta/local/HeptaAccessibilityService") and n.endswith(".class") or n=="org/trillionnium/hepta/local/NativeCtripPixelFormRead.class":
     assert ref.read(n)==new.read(n),"reviewed Service/helper bytes changed: "+n;service.append(n)
  assert checked and service
  report.update(compiled_app={"path":str(a.compiled_app),"sha256":sha(a.compiled_app)},
                unchanged_original_classes=checked,exact_reviewed_service_and_helper_classes=service)
  boundary=json.loads((root/"production-boundary.json").read_text())
  assert boundary["passed"] is True and boundary["original_retry_tail_byte_equal"] is True and boundary["all_other_service_bytes_equal"] is True
  report["source_boundary"]={"path":str(root/"production-boundary.json"),"sha256":sha(root/"production-boundary.json"),"data":boundary}
  jdk=P/"toolchains-audit-r1/jdk-17.0.21+9";android=P/"toolchain-android-r1/platform-api36/android-36/android.jar";js=P/"toolchains-audit-r1/json-20240303.jar"
  with tempfile.TemporaryDirectory(prefix="ctrip165-replay-",dir="/tmp") as td:
   classes=pathlib.Path(td)/"classes";classes.mkdir()
   def cp(app):return os.pathsep.join(map(str,[classes,js,app,android]))
   source=root/"CtripPixelFormActualReplay.java"
   run("compile-test",[jdk/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(a.compiled_app),"-d",classes,source])
   generated={x.relative_to(classes).as_posix() for x in classes.rglob("*.class")}
   with zipfile.ZipFile(a.compiled_app) as z:assert not generated.intersection(z.namelist()),"production class shadow"
   assert not any(n.startswith("android/") for n in generated),"platform shadow"
   for kind,jar in [("baseline",a.baseline_app),("candidate",a.compiled_app)]:
    dest=a.out/(kind+".json")
    run(kind,[jdk/"bin/java","-Djava.awt.headless=true","-cp",cp(jar),"org.trillionnium.hepta.local.CtripPixelFormActualReplay",kind,a.task_dir,dest])
    v=json.loads(dest.read_text());assert v["passed"] is True
    report[kind]={"path":str(dest),"sha256":sha(dest),"cases":v["cases"],"assertions":v["assertions"]}
  assert originals=={x:sha(x) for x in originals}
  report.update(passed=True,originals_unchanged=True,original_count=len(originals),platform_ports=[],
    Android_Service_callback_IO_or_read_discard_executed=False,actual_failed_path_known=False,live_input_or_business_success=False,
    source_files={str(x):sha(x) for x in [root/"CtripPixelFormActualReplay.java",root/"run_host.py",root/"README.md",root/"production-boundary.json"]})
 except BaseException as e:report.update(error=str(e),traceback=traceback.format_exc())
 save();print(json.dumps({"passed":report["passed"],"result":str(a.out/"RESULT.json"),"sha256":sha(a.out/"RESULT.json"),"baseline":report.get("baseline"),"candidate":report.get("candidate"),"error":report.get("error")},ensure_ascii=False),flush=True)
 raise SystemExit(0 if report["passed"] else 1)
if __name__=="__main__":main()
