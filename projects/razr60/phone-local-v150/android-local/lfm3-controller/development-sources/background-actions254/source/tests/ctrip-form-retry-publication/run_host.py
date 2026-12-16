#!/usr/bin/env python3
"""Focused real c015 replay and unchanged publication regressions; HOST ONLY."""
import argparse,hashlib,json,os,pathlib,stat,subprocess,sys,traceback,zipfile
if sys.flags.optimize: raise RuntimeError("optimized Python is forbidden")
BAD_ENV={"JAVA_TOOL_OPTIONS","_JAVA_OPTIONS","JDK_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONHOME"}
ENV={k:v for k,v in os.environ.items() if not k.startswith("GIT_") and k not in BAD_ENV}
BASE_HEAD="eeb6a96761b1da80110a80b345d873291f3e5fe4"
SERVICE="src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
FAMILY="org/trillionnium/hepta/local/HeptaAccessibilityService"
def sha(b):return hashlib.sha256(b).hexdigest()
def data(path):
 p=pathlib.Path(path);s=p.lstat()
 if not stat.S_ISREG(s.st_mode) or s.st_nlink!=1:raise RuntimeError("regular single-link file required: "+str(p))
 return p.read_bytes()
def pin(path):
 b=data(path);return {"path":str(path),"bytes":len(b),"sha256":sha(b)}
def verify(p):
 b=data(p["path"])
 if len(b)!=p["bytes"] or sha(b)!=p["sha256"]:raise RuntimeError("pin differs: "+p["path"])
 return b
def write(path,v):pathlib.Path(path).write_text(json.dumps(v,ensure_ascii=False,indent=2,sort_keys=True)+"\n")
def git(source,*args):return subprocess.check_output(["/usr/bin/git","-C",str(source),*args],env=ENV,stderr=subprocess.PIPE,timeout=30)
def tree(source):
 out={}
 for p in git(source,"ls-files","-z").decode().split("\0"):
  if p:
   f=source/p;b=data(f);out[p]={"bytes":len(b),"sha256":sha(b),"mode":stat.S_IMODE(f.lstat().st_mode)}
 return out
def classmap(path):
 with zipfile.ZipFile(path) as z:
  names=z.namelist()
  if len(names)!=len(set(names)):raise RuntimeError("duplicate JAR member")
  return {n:sha(z.read(n)) for n in names if n.endswith(".class")}
def method(text,signature):
 i=text.index(signature);j=text.index("{",i);level=1;k=j+1
 while level:
  if text[k]=="{":level+=1
  elif text[k]=="}":level-=1
  k+=1
 return text[i:k]
def main():
 p=argparse.ArgumentParser()
 p.add_argument("--source",type=pathlib.Path,required=True);p.add_argument("--inputs",type=pathlib.Path,required=True)
 p.add_argument("--inputs-sha",required=True);p.add_argument("--out",type=pathlib.Path,required=True)
 p.add_argument("--compiled-app",type=pathlib.Path)
 a=p.parse_args();raw=data(a.inputs)
 if sha(raw)!=a.inputs_sha:raise RuntimeError("input manifest digest mismatch")
 cfg=json.loads(raw);a.out.mkdir(parents=True,exist_ok=False)
 report={"schema":"hepta.ctrip-form-retry171.qualification.v1","passed":False,"phone_operations":0,"stages":[],"inputs":pin(a.inputs)}
 source=a.source;baseline=pathlib.Path(cfg["baseline_source"]);app=None
 def run(name,argv,limit=120):
  argv=list(map(str,argv));q=subprocess.run(argv,env=ENV,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=limit)
  so=a.out/(name+".stdout");se=a.out/(name+".stderr");so.write_bytes(q.stdout);se.write_bytes(q.stderr)
  report["stages"].append({"name":name,"argv":argv,"exit_code":q.returncode,"stdout":pin(so),"stderr":pin(se)})
  if q.returncode:raise RuntimeError(name+" exited "+str(q.returncode)+": "+q.stderr.decode(errors="replace")[-5000:])
 try:
  for q in cfg["pinned_files"]:verify(q)
  assert git(baseline,"rev-parse","HEAD").decode().strip()==BASE_HEAD
  assert git(baseline,"status","--porcelain")==b""
  current=tree(source);original=tree(baseline)
  assert current==cfg["source_manifest"],"exact candidate source/test manifest"
  assert original==cfg["baseline_source_manifest"],"exact fixed 170 manifest"
  assert len([x for x in current if x.startswith("src/") and x.endswith(".java")])==307
  assert len([x for x in original if x.startswith("tests/")])==311
  assert set(current)-set(original)==set(cfg["added_test_files"]),"only declared new tests"
  assert {x for x in original if current[x]!=original[x]}=={SERVICE,"AndroidManifest.xml"}
  old=data(baseline/SERVICE).decode();new=data(source/SERVICE).decode()
  sig="private void consumeObservationRetry(ObservationRequest request,NativeObservationRetryProof proof)"
  prior=method(old,sig);now=method(new,sig)
  assignment="\n        proof.consumedRequestId=request.requestId;"
  assert now.count(assignment)==1 and now.replace(assignment,"")==prior,"consume predicate/CAS/clock unchanged"
  assert new.count("proof.consumedRequestId=request.requestId;")==1,"sole successful admission writer"
  for signature in [
    "private boolean nativeReadRetryCandidate(ObservationRequest request,Graph graph)",
    "private CtripFormPublicationHistory readOrdinaryCtripFormPublication(",
    "private boolean historicalFormPublication("]:
   assert method(old,signature)==method(new,signature),"original boundary changed: "+signature
  assert data(source/"AndroidManifest.xml")==data(baseline/"AndroidManifest.xml").replace(
   b'android:versionCode="170" android:versionName="0.170.0"',b'android:versionCode="171" android:versionName="0.171.0"')
  write(a.out/"SOURCE-MANIFEST.json",current)
  report.update(source_head=git(source,"rev-parse","HEAD").decode().strip(),
   source_status=git(source,"status","--porcelain","--untracked-files=all").decode(),
   source_java_count=307,tracked_test_files=len([x for x in current if x.startswith("tests/")]),
   baseline_test_files_unchanged=311,source_manifest=pin(a.out/"SOURCE-MANIFEST.json"),
   consume_original_predicate_CAS_clock_byte_exact=True,new_request_id_writer_after_original_success=True,
   original_retry_candidate_and_publication_window_checks_byte_exact=True)
  deps=cfg["dependencies"];prod_cp=os.pathsep.join([deps["android"],deps["window_header"]]+deps["ocr"])
  j=pathlib.Path(deps["jdk"])
  if a.compiled_app:
   app=a.compiled_app;report["production_compile_executed"]=False
  else:
   classes=a.out/"production-classes";classes.mkdir()
   java=[str(source/x) for x in sorted(current) if x.startswith("src/") and x.endswith(".java")]
   run("compile-production",[j/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",prod_cp,"-d",classes]+java,300)
   app=a.out/"compiled-app.jar"
   with zipfile.ZipFile(app,"x",compression=zipfile.ZIP_DEFLATED) as z:
    for f in sorted(classes.rglob("*.class")):
     info=zipfile.ZipInfo(f.relative_to(classes).as_posix(),(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
     info.external_attr=(stat.S_IFREG|0o644)<<16;z.writestr(info,data(f))
   report["production_compile_executed"]=True
  baseline_app=pathlib.Path(cfg["baseline_jar"]["path"]);before=classmap(baseline_app);after=classmap(app)
  assert set(before)==set(after),"no unexplained new or missing class"
  changed=[x for x in before if before[x]!=after[x]]
  assert changed and all(x==FAMILY+".class" or x.startswith(FAMILY+"$") for x in changed),"non-Service compiled class changed"
  write(a.out/"CANDIDATE-CLASSES.json",after);write(a.out/"BASELINE-CLASSES.json",before)
  report.update(compiled_app=pin(app),baseline_app=pin(baseline_app),class_count=len(after),
   candidate_classes=pin(a.out/"CANDIDATE-CLASSES.json"),baseline_classes=pin(a.out/"BASELINE-CLASSES.json"),
   changed_service_classes=[{"member":x,"baseline_sha256":before[x],"candidate_sha256":after[x]} for x in sorted(changed)],
   all_other_classes_byte_exact=True)
  classes=a.out/"test-classes";classes.mkdir()
  tests=source/"tests"
  files=[tests/"ctrip-form-retry-publication/CtripFormRetryPublicationActualReplay.java",
   tests/"ctrip-form-publication-history/CtripFormPublicationActualHostTest.java",
   tests/"ctrip-form-forward-baseline/CtripForwardBaselineHostTest.java",
   tests/"ctrip-form-forward-baseline/ports/android/os/SystemClock.java"]
  def cp(jar):return os.pathsep.join(map(str,[classes,deps["json"],jar,deps["android"],deps["window_header"]]+deps["ocr"]))
  run("compile-tests",[j/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(app),"-d",classes]+files)
  compiled={f.relative_to(classes).as_posix() for f in classes.rglob("*.class")}
  assert not compiled.intersection(after),"production class shadow"
  assert {x for x in compiled if x.startswith("android/")}=={"android/os/SystemClock.class"}
  report["reports"]={}
  programs=[
   ("actual-baseline",baseline_app,"CtripFormRetryPublicationActualReplay","baseline",cfg["actual_task_dir"]),
   ("actual-candidate",app,"CtripFormRetryPublicationActualReplay","candidate",cfg["actual_task_dir"]),
   ("original-publication-baseline",baseline_app,"CtripFormPublicationActualHostTest","candidate",cfg["old_task_dir"]),
   ("original-publication-candidate",app,"CtripFormPublicationActualHostTest","candidate",cfg["old_task_dir"])]
  for name,jar,mainclass,mode,fixture in programs:
   out=a.out/(name+".json")
   run(name,[j/"bin/java","-cp",cp(jar),"org.trillionnium.hepta.local."+mainclass,mode,fixture,out])
   value=json.loads(data(out));assert value["passed"] is True
   report["reports"][name]={"report":pin(out),"cases":value["cases"],"assertions":value["assertions"]}
  assert data(a.out/"original-publication-baseline.json")==data(a.out/"original-publication-candidate.json"),"original private publication assertions/outcome changed"
  for q in cfg["pinned_files"]:verify(q)
  assert current==tree(source) and original==tree(baseline),"source/test prepost unchanged"
  report.update(passed=True,actual_original_files_unchanged=40,old_original_files_unchanged=40,
   original_publication_java_unchanged=True,original_publication_reports_byte_exact=True,
   declared_platform_ports=["android.os.SystemClock","HOST_AUTHORED detached Service and post-consumption state"],
   actual_Android_lease_window_IO_executed=False,live_publication_verified=False,business_success=False,
   current_postguard_passed=True)
 except BaseException as e:
  report["error"]=str(e);report["traceback"]=traceback.format_exc()
  try:
   for q in cfg["pinned_files"]:verify(q)
   report["inputs_preserved_after_failure"]=True
  except BaseException as changed:report["input_postguard_error"]=str(changed)
 write(a.out/"RESULT.json",report)
 print(json.dumps({"result":pin(a.out/"RESULT.json"),"passed":report["passed"],"reports":report.get("reports"),"error":report.get("error")},ensure_ascii=False))
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
