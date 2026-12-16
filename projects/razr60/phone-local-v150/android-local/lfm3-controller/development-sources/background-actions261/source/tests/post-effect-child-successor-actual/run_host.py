#!/usr/bin/env python3
"""Bound db7 regression over complete baseline171/candidate172 JARs; HOST ONLY."""
import argparse,hashlib,importlib.util,json,os,pathlib,stat,subprocess,sys,traceback,zipfile
if sys.flags.optimize:raise RuntimeError("optimized Python forbidden")
BAD_ENV={"_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONHOME","PYTHONOPTIMIZE"}
ENV={k:v for k,v in os.environ.items() if not k.startswith(("GIT_","JAVA_","JDK_")) and k not in BAD_ENV}
os.environ.clear();os.environ.update(ENV)
SERVICE="src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
FAMILY="org/trillionnium/hepta/local/HeptaAccessibilityService"
BASE_HEAD="2f76d8d4c689c05a59d2ba63fb985b3158ac208b"
def sha(b):return hashlib.sha256(b).hexdigest()
def data(p):
 p=pathlib.Path(p);s=p.lstat()
 if not stat.S_ISREG(s.st_mode) or s.st_nlink!=1:raise RuntimeError("regular single-link file required: "+str(p))
 return p.read_bytes()
def pin(p):
 b=data(p);return {"path":str(p),"bytes":len(b),"sha256":sha(b)}
def verify(p):
 b=data(p["path"])
 if len(b)!=p["bytes"] or sha(b)!=p["sha256"]:raise RuntimeError("pin mismatch: "+p["path"])
 return b
def write(p,v):pathlib.Path(p).write_text(json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+"\n")
def git(p,*a):return subprocess.check_output(["/usr/bin/git","-C",str(p),*a],env=ENV,stderr=subprocess.PIPE,timeout=30)
def tree(p):
 out={}
 for n in git(p,"ls-files","-z").decode().split("\0"):
  if n:
   b=data(p/n);out[n]={"bytes":len(b),"sha256":sha(b),"mode":stat.S_IMODE((p/n).lstat().st_mode)}
 return out
def classes(p):
 with zipfile.ZipFile(p) as z:
  names=z.namelist()
  if len(names)!=len(set(names)):raise RuntimeError("duplicate JAR member")
  return {n:sha(z.read(n)) for n in names if n.endswith(".class")}
def method(t,s):
 a=t.index(s);b=t.index("{",a)+1;level=1
 while level:
  if t[b]=="{":level+=1
  elif t[b]=="}":level-=1
  b+=1
 return t[a:b]
def main():
 ap=argparse.ArgumentParser();ap.add_argument("--source",type=pathlib.Path,required=True)
 ap.add_argument("--inputs",type=pathlib.Path,required=True);ap.add_argument("--inputs-sha",required=True)
 ap.add_argument("--out",type=pathlib.Path,required=True)
 ap.add_argument("--reuse-production",type=pathlib.Path);ap.add_argument("--reuse-production-sha");a=ap.parse_args()
 raw=data(a.inputs)
 if sha(raw)!=a.inputs_sha:raise RuntimeError("input manifest SHA mismatch")
 cfg=json.loads(raw);a.out.mkdir(parents=True,exist_ok=False)
 report={"schema":"hepta.post-effect-child172.qualification.v1","passed":False,"inputs":pin(a.inputs),"phone_operations":0,"stages":[]}
 def run(name,argv,limit=120):
  q=subprocess.run(list(map(str,argv)),env=ENV,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=limit)
  so=a.out/(name+".stdout");se=a.out/(name+".stderr");so.write_bytes(q.stdout);se.write_bytes(q.stderr)
  report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":q.returncode,"stdout":pin(so),"stderr":pin(se)})
  if q.returncode:raise RuntimeError(name+" exited "+str(q.returncode)+": "+q.stderr.decode(errors="replace")[-4000:])
 def originals():
  exp=json.loads(verify(cfg["actual_export"]));root=pathlib.Path(cfg["actual_task_dir"]);expected={}
  assert exp["task_id"]=="db7bbfa79ea84fea96e77aa8bbdb5519" and exp["task_status"]=="failed"
  prefix="files/control-tasks/"+exp["task_id"]+"/"
  for row in exp["files"]:
   assert row["path"].startswith(prefix)
   rel=row["path"][len(prefix):];assert pathlib.PurePosixPath(rel).name==rel
   p=root/rel;b=data(p);assert len(b)==row["bytes"] and sha(b)==row["sha256"]
   expected[rel]={"bytes":len(b),"sha256":sha(b)}
  assert len(expected)==27 and sum(v["bytes"] for v in expected.values())==3943233
  assert {p.name for p in root.iterdir() if p.is_file()}==set(expected)
  return expected
 try:
  for p in cfg["pinned_files"]:verify(p)
  before_originals=originals()
  baseline=pathlib.Path(cfg["baseline_source"]);base_jar=pathlib.Path(cfg["baseline_jar"]["path"])
  assert git(baseline,"rev-parse","HEAD").decode().strip()==BASE_HEAD and git(baseline,"status","--porcelain")==b""
  spec=importlib.util.spec_from_file_location("strict_source171",cfg["baseline_consumer"]["path"])
  verify(cfg["baseline_consumer"]);mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod)
  baseline_proof=mod.read_proof(cfg["baseline_proof"]["path"],cfg["baseline_proof"]["sha256"],str(baseline),str(base_jar))
  oldtree=tree(baseline);current=tree(a.source)
  assert current==cfg["source_manifest"],"candidate full tracked bytes/mode changed"
  assert oldtree==cfg["baseline_source_manifest"],"baseline171 changed"
  assert sum(p.startswith("src/") and p.endswith(".java") for p in current)==307
  assert sum(p.startswith("tests/") for p in oldtree)==314
  assert set(current)-set(oldtree)==set(cfg["added_test_files"])
  assert {p for p in oldtree if oldtree[p]!=current[p]}=={SERVICE,"AndroidManifest.xml"}
  old=data(baseline/SERVICE).decode();new=data(a.source/SERVICE).decode()
  helper=cfg["reviewed_helper"]
  assert new.count(helper)==1 and "SystemClock" not in helper and "readGraph(" not in helper and "readFrozenObservationWindow(" not in helper
  reverted=new.replace(helper,"",1)
  marker="    static final class PostEffectObservationRetryProof {\n";pos=reverted.index(marker)
  added="        private volatile String consumedRequestId;\n";at=reverted.index(added,pos)
  reverted=reverted[:at]+reverted[at:].replace(added,"",1)
  assignment="\n        if(proof!=null)proof.consumedRequestId=request.requestId;"
  assert reverted.count(assignment)==1;reverted=reverted.replace(assignment,"",1)
  guard_new="                    ||request.readBefore!=null||request.readIdentity!=null||request.retrySubmission!=null\n                    ||request.postEffectRetrySubmission!=null&&!postEffectPixelChildSuccessorBound(request)\n"
  guard_old="                    ||request.readBefore!=null||request.readIdentity!=null||request.retrySubmission!=null||request.postEffectRetrySubmission!=null\n"
  assert reverted.count(guard_new)==1;reverted=reverted.replace(guard_new,guard_old,1)
  assert reverted==old,"only exact four reviewed Service edits"
  signature="private synchronized void admitPostEffectObservation(ObservationRequest request,Object authorization,BackgroundSession background)"
  assert method(new,signature).replace(assignment,"")==method(old,signature),"original admission predicate/CAS/handoff/permit checks"
  sigs=[
   "private PostEffectSamplingRetry postEffectPixelChildRetryCandidate(",
   "private PostEffectSamplingRetry postEffectPixelChildRetryReady(",
   "private void retryObservation(final ObservationRequest request,long delay,NativeResampleSeed seed)",
   "private void acceptScreenshot(",
   "private static final class PostEffectChildWindowCheck",
   "private boolean ctripFormSampleCurrent(",
   "private static void recordCtripSampleRefusal("]
  preserved={}
  for s in sigs:
   x=method(old,s);assert x==method(new,s),"boundary changed: "+s
   preserved[s]={"bytes":len(x.encode()),"sha256":sha(x.encode())}
  assert data(a.source/"AndroidManifest.xml")==data(baseline/"AndroidManifest.xml").replace(
   b'android:versionCode="171" android:versionName="0.171.0"',b'android:versionCode="172" android:versionName="0.172.0"')
  write(a.out/"SOURCE-MANIFEST.json",current);write(a.out/"ACTUAL-ORIGINALS.json",before_originals)
  report.update(source_head=git(a.source,"rev-parse","HEAD").decode().strip(),source_status=git(a.source,"status","--porcelain").decode(),
   source_java_count=307,tracked_test_files=sum(p.startswith("tests/") for p in current),old_tests_unchanged=314,
   source_manifest=pin(a.out/"SOURCE-MANIFEST.json"),actual_originals=pin(a.out/"ACTUAL-ORIGINALS.json"),
   baseline171_proof=cfg["baseline_proof"],original_admission_predicate_CAS_and_permit_byte_exact=True,
   request_id_written_only_after_successful_permit_admission=True,full_service_four_edit_reconstruction=True,
   unchanged_boundaries=preserved,original_request_transition_and_task_deadlines_preserved=True)
  deps=cfg["dependencies"];jdk=pathlib.Path(deps["jdk"]);prodcp=os.pathsep.join([deps["android"],deps["window_header"]]+deps["ocr"])
  if a.reuse_production:
   oldraw=data(a.reuse_production)
   assert a.reuse_production_sha and sha(oldraw)==a.reuse_production_sha,"prior production report pin"
   prior=json.loads(oldraw);prior_cfg=json.loads(verify(prior["inputs"]))
   assert prior["source_java_count"]==307 and prior_cfg["dependencies"]==deps
   prior_tree=json.loads(verify(prior["source_manifest"]))
   assert {k:v for k,v in prior_tree.items() if not k.startswith("tests/")}=={k:v for k,v in current.items() if not k.startswith("tests/")},"entire production source unchanged since compile"
   cs=[s for s in prior["stages"] if s["name"]=="compile-production"]
   assert len(cs)==1 and cs[0]["exit_code"]==0,"one successful original complete compile"
   verify(cs[0]["stdout"]);verify(cs[0]["stderr"])
   verify(prior["compiled_app"]);app=pathlib.Path(prior["compiled_app"]["path"])
   assert classes(app)==json.loads(verify(prior["candidate_classes"])),"prior full class map"
   assert prior["all_other_classes_byte_exact"] is True and prior["class_count"]==1425
   assert prior["baseline171_proof"]==cfg["baseline_proof"] and prior["baseline_app"]==cfg["baseline_jar"]
   report.update(production_compile_executed=False,reused_production_report=pin(a.reuse_production),
    prior_report_overall_passed=prior["passed"],prior_successful_compile=cs[0],
    reuse_entire_production_source_and_classmap_verified=True)
  else:
   dest=a.out/"production-classes";dest.mkdir()
   java=[str(a.source/p) for p in sorted(current) if p.startswith("src/") and p.endswith(".java")]
   run("compile-production",[jdk/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8",
    "-cp",prodcp,"-d",dest]+java,180)
   app=a.out/"compiled-app.jar"
   with zipfile.ZipFile(app,"x",compression=zipfile.ZIP_DEFLATED) as z:
    for f in sorted(dest.rglob("*.class")):
     zi=zipfile.ZipInfo(f.relative_to(dest).as_posix(),(2020,1,1,0,0,0));zi.compress_type=zipfile.ZIP_DEFLATED
     zi.external_attr=(stat.S_IFREG|0o644)<<16;z.writestr(zi,data(f))
   report["production_compile_executed"]=True
  oldclasses=classes(base_jar);newclasses=classes(app);assert set(oldclasses)==set(newclasses)
  changed=[n for n in sorted(oldclasses) if oldclasses[n]!=newclasses[n]]
  assert changed and all(n==FAMILY+".class" or n.startswith(FAMILY+"$") for n in changed)
  write(a.out/"CANDIDATE-CLASSES.json",newclasses);write(a.out/"BASELINE-CLASSES.json",oldclasses)
  report.update(compiled_app=pin(app),baseline_app=pin(base_jar),class_count=len(newclasses),
   candidate_classes=pin(a.out/"CANDIDATE-CLASSES.json"),baseline_classes=pin(a.out/"BASELINE-CLASSES.json"),
   changed_service_classes=[{"member":n,"baseline_sha256":oldclasses[n],"candidate_sha256":newclasses[n]} for n in changed],
   all_other_classes_byte_exact=True)
  tc=a.out/"test-classes";tc.mkdir()
  def cp(jar):return os.pathsep.join(map(str,[tc,deps["json"],jar,deps["android"],deps["window_header"]]+deps["ocr"]))
  files=[a.source/p for p in cfg["test_compile_files"]]
  run("compile-tests",[jdk/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp(app),"-d",tc]+files)
  compiled={p.relative_to(tc).as_posix():sha(data(p)) for p in tc.rglob("*.class")}
  assert not set(compiled).intersection(newclasses),"production shadow"
  assert {n for n in compiled if n.startswith("android/")}=={"android/os/SystemClock.class"}
  write(a.out/"TEST-CLASSES.json",compiled);report["test_classes"]=pin(a.out/"TEST-CLASSES.json")
  report["reports"]={}
  for mode,jar in [("baseline",base_jar),("candidate",app)]:
   output=a.out/(mode+".json")
   run(mode,[jdk/"bin/java","-cp",cp(jar),"org.trillionnium.hepta.local.PostEffectChildSuccessorActualReplay",mode,cfg["actual_task_dir"],output])
   v=json.loads(data(output));assert v["passed"] is True
   report["reports"][mode]={"report":pin(output),"cases":v["cases"],"assertions":v["assertions"]}
  for p in cfg["pinned_files"]:verify(p)
  assert originals()==before_originals and tree(a.source)==current and tree(baseline)==oldtree
  mod.read_proof(cfg["baseline_proof"]["path"],cfg["baseline_proof"]["sha256"],str(baseline),str(base_jar))
  report.update(passed=True,current_postguard_passed=True,actual_27_files_unchanged=True,
   environment_java_jdk_git_python_interference_removed=True,production_compile_timeout_seconds=180,
   actual_Android_window_IPC_executed=False,live_successor_convergence_verified=False,
   actual_failed_screenshot_window_identity_known=False,business_success=False)
 except BaseException as e:
  report["error"]=str(e);report["traceback"]=traceback.format_exc()
  try:
   for p in cfg["pinned_files"]:verify(p)
   originals();report["inputs_preserved_after_failure"]=True
  except BaseException as x:report["input_postguard_error"]=str(x)
 write(a.out/"RESULT.json",report)
 print(json.dumps({"result":pin(a.out/"RESULT.json"),"passed":report["passed"],"reports":report.get("reports"),"error":report.get("error")},ensure_ascii=False))
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
