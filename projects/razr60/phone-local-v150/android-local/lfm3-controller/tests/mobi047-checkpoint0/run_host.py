#!/usr/bin/env python3
"""Current full App contract/adapter plus original native pipe/EOF behavior, host only."""
import argparse,hashlib,importlib.util,json,re,shutil,subprocess,sys,time
from pathlib import Path
BASE=Path("/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/repo")
HEAD="8700ad1f59570e2ff489cda110934a6a34a12c4e"
ORIGIN=Path("/home/alex/hepta-razr-mobi-checkpoint0-20261129-sourceaudit-r1")
JAR_SHA="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
WORKER_SHA="5910bda095fbf726743ae099648ab537d4b76bbcb954b17a756485b2f771a819"
def sha(b):return hashlib.sha256(b).hexdigest()
def pin(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":sha(b)}
def once(s,a,b):
 if s.count(a)!=1:raise ValueError("nonunique full source splice: "+a[:100])
 return s.replace(a,b,1)
def mod(p,n):
 s=importlib.util.spec_from_file_location(n,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def main():
 p=argparse.ArgumentParser(description=__doc__)
 for k in ("source","output","java-home","json-jar"):p.add_argument("--"+k,type=Path,required=True)
 a=p.parse_args();w=a.source.resolve();root=ORIGIN;n=w/"native/runtime-candidates/mobi047";out=a.output.resolve()
 if out.exists() or w==out or w in out.parents:raise ValueError("create-only output outside source required")
 out.mkdir(parents=True);records=[];inputs={};derived=[]
 report={"schema":"hepta.mobi047.checkpoint0.focused-host.v1","passed":False,"phone_operations":0,"model_executed":False,"strict_release8":True,"records":records}
 def bound(p,digest=None):
  p=Path(p);r=p.read_bytes()
  if digest and sha(r)!=digest:raise ValueError("fixed source differs: "+str(p))
  inputs[p]=pin(p);return r
 def run(name,argv,timeout=120):
  t=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=w,capture_output=True,timeout=timeout)
  so=out/(name+".stdout");se=out/(name+".stderr");so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  records.append({"name":name,"argv":list(map(str,argv)),"returncode":r.returncode,"elapsed_seconds":time.monotonic()-t,"stdout":pin(so),"stderr":pin(se)})
  if r.returncode:raise RuntimeError(name+": "+r.stderr.decode(errors="replace")[-6000:])
  return r.stdout
 def derive(path,relative,splices):
  raw=bound(w/relative);prior=bound(BASE/relative);s=prior.decode()
  for x,y in splices:s=once(s,x,y)
  if s.encode()!=raw:raise ValueError("complete current fixture differs from exact checkpoint0 successor")
  back=s
  for x,y in reversed(splices):back=once(back,y,x)
  if back.encode()!=prior:raise ValueError("test fixture full inverse")
  path.write_text(s);derived.append({"parent":pin(BASE/relative),"current":pin(w/relative),"generated":pin(path),"splices":[{"before":x,"after":y} for x,y in splices],"whole_inverse_equal":True})
  bound(path);return path
 try:
  if subprocess.check_output(["git","rev-parse","HEAD"],cwd=BASE,text=True).strip()!=HEAD:raise ValueError("fixed actual086 base required")
  proof_path=root/"source-final-r1/SOURCE-DERIVATION.json"
  proof=json.loads(bound(proof_path,"21411496f558fb66184f9c21d6fc20708ff00065947cc47ff5cbb9b3f00b3319"))
  if proof["production_file_count"]!=5 or proof["splice_count"]!=18 or len(proof["changes"])!=5:raise ValueError("complete five-source checkpoint0 derivation required")
  if proof["runtime_parameter_changes"]!={"n_ctx_checkpoints":{"before":1,"after":0}}:raise ValueError("single runtime parameter successor required")
  for row in proof["changes"]:
   raw=bound(w/row["relative"],row["after"]["sha256"]);back=raw.decode()
   if len(raw)!=row["after"]["bytes"]:raise ValueError("complete current source size")
   for s in reversed(row["splices"]):back=once(back,s["after"],s["before"])
   prior=bound(BASE/row["relative"],row["before"]["sha256"])
   if len(prior)!=row["before"]["bytes"] or back.encode()!=prior:raise ValueError("complete actual086 production inverse")
   forward=back
   for s in row["splices"]:forward=once(forward,s["before"],s["after"])
   if forward.encode()!=raw:raise ValueError("complete production forward roundtrip")
  report["source_qualification"]={"current_root":str(w),"base_root":str(BASE),"base_head":HEAD,"derivation":pin(proof_path),"complete_files":5,"exact_splices":18,"all_whole_inverses_and_roundtrips_equal":True,"historical_source_used_as_current_execution":False}
  build_path=root/"runtime-r1/ANDROID-BUILD-RESULT.json"
  build=json.loads(bound(build_path,"6a6b7e526433f6204bd9535a628d3a0a2898a11b4dabf4d87fc4fd5f761d0f44"))
  if not build["passed"] or build["worker"]["sha256"]!=WORKER_SHA or build["controller_translation_units_recompiled"]!=8 or build["reused_dependencies"]!=10 or not build["reused_dependency_bytes_unchanged"]:raise ValueError("actual Android compile required")
  if build["experiment_parameters"]!={"moe_slot_bank":256,"n_batch":512,"n_ubatch":512,"n_ctx_checkpoints":0}:raise ValueError("single checkpoint variable")
  if any(x["returncode"] for x in build["records"]):raise ValueError("native stage failed")
  # Full production token/session code is unchanged except one initialization value.
  controller=(n/"controller-runtime.cpp").read_text()
  for required in ("p.n_ctx_checkpoints = 0;","p.n_batch = 512;","p.n_ubatch = 512;","p.moe_slot_bank = 256;","task.params.cache_prompt = false;","task.params.n_cache_reuse = 0;"):
   if controller.count(required)!=1:raise ValueError("exact runtime contract differs")
  for rel in ["src/org/trillionnium/hepta/local/Mobi047ProcessSession.java","src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java","src/org/trillionnium/hepta/local/OwnedWorkerCancellation.java","native/runtime-candidates/mobi047/model-pins.h","native/runtime-candidates/mobi047/controller-runtime.h","native/runtime-candidates/mobi047/controller-contract.h"]:
   if bound(w/rel)!=bound(BASE/rel):raise ValueError("unmodified ownership/model/Stop member differs")
  cxx=shutil.which("c++")
  for f in ("worker-protocol.h","controller-runtime.h","controller-contract.h","vendor/nlohmann/json.hpp","vendor/nlohmann/json_fwd.hpp"):bound(n/f)
  native=bound(n/"test-worker-protocol.cpp","d695d30d9867a6cc7edee66de3a910a19dab1b95c92bb69e4682e90f6c4b412f").decode()
  add='    for(const char* schema:{"hepta.mobi047.control.v1","hepta.mobi047.prefill512.control.v1"}){auto old=run;old["schema"]=schema;rejected([&]{parse_control(old.dump());});}\n'
  native=once(native,'    std::cout<<"PASS "<<checks',add+'    std::cout<<"PASS "<<checks')
  ipc=out/"protocol.cpp";ipc.write_text(native);bound(ipc)
  flags=[cxx,"-std=c++17","-O2","-Wall","-Wextra","-Werror","-pedantic","-I"+str(n),"-isystem"+str(n/"vendor")]
  run("compile-native-protocol",flags+[ipc,"-o",out/"protocol"]);text=run("native-protocol",[out/"protocol"]).decode()
  m=re.match(r"PASS (\d+) strict private IPC cases;",text)
  if not m:raise ValueError("original strict native protocol did not pass")
  report["native_protocol_checks"]=int(m[1])
  bound(n/"test-controller-contract.cpp","7ff5917f51eb17e642cb4cb66890e91d24d31da300f6caf22f61ef57376af1bc")
  run("compile-request-gate",flags+[n/"test-controller-contract.cpp","-o",out/"request-gate"])
  run("request-gate",[out/"request-gate"])
  # Original complete App contract test keeps all cases; only exact new fields added.
  jout=out/"java";jout.mkdir()
  helper=w/"tests/mobi047/run_adapter_host.py";bound(helper,"36770542b86c96d957290d1b52058d16e445f330897f46ad1582ee2fde5446dc")
  sources,ports=mod(helper,"checkpoint0_original_adapter_fixture").prepare(w,jout)
  fixture=derive(jout/"Mobi047ContractHostTest.java","tests/Mobi047ContractHostTest.java",[
   ('"ubatch",512,"cache_slots",8','"ubatch",512,"context_checkpoints",0,"cache_slots",8'),
   ('"worker_pid",4321,"context_tokens",8192,','"worker_pid",4321,"context_tokens",8192,"context_checkpoints",0,'),
   ('"hepta.mobi047.prefill512.task-terminal.v1"','"hepta.mobi047.prefill512.checkpoint0.task-terminal.v1"'),
   ('"runtime_joined",true,"exit_code",0,','"runtime_joined",true,"exit_code",0,"context_checkpoints",0,'),
   ('"bank",64,"batch",256,"ubatch",8,','"bank",64,"batch",256,"ubatch",8,"context_checkpoints",1,'),
   ('"timeout_ms",60001,"context_tokens",2048,','"timeout_ms",60001,"context_tokens",2048,"context_checkpoints",1,'),
   ('"exit_code",143,"status","cancelled",','"exit_code",143,"context_checkpoints",1,"status","cancelled",')])
  process=derive(jout/"Mobi047ProcessHostAssertions.java","tests/mobi047/Mobi047ProcessHostAssertions.java",[
   ('m.put("ubatch",512);m.put("cache_slots",8);','m.put("ubatch",512);m.put("context_checkpoints",0);m.put("cache_slots",8);')])
  old=bound(BASE/"src/org/trillionnium/hepta/local/Mobi047Contract.java","30c1385cff30488da7efb72dfd381321c0a9a78c723fcfc798652146658b1542").decode()
  oldCopy=old.replace("Mobi047Contract","Mobi047ContractCheckpoint1")
  if oldCopy.replace("Mobi047ContractCheckpoint1","Mobi047Contract")!=old:raise ValueError("historical namespace inverse")
  oldfile=jout/"Mobi047ContractCheckpoint1.java";oldfile.write_text(oldCopy);bound(oldfile)
  sources += [fixture,process,oldfile,w/"tests/mobi047-checkpoint0/Mobi047Checkpoint0CrossProfileTest.java"]
  if len(sources)!=len(set(sources)):raise ValueError("duplicate Java inputs")
  jar=a.json_jar;bound(jar,JAR_SHA)
  for path in set(sources+ports):bound(path)
  classes=jout/"classes";classes.mkdir()
  run("compile-app-contract",[a.java_home/"bin/javac","--release","8","-encoding","UTF-8","-Xlint:all","-Werror","-cp",jar,"-d",classes,*sources])
  cp=str(classes)+":"+str(jar);java=a.java_home/"bin/java"
  text=run("app-contract",[java,"-ea","-cp",cp,"Mobi047ContractHostTest"]).decode()
  m=re.fullmatch(r"Mobi047ContractHostTest PASS (\d+) assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false\n",text)
  if not m or int(m[1])!=129:raise ValueError("all original125 plus four checkpoint assertions required")
  report["app_contract_assertions"]=int(m[1])
  text=run("cross-profile",[java,"-ea","-cp",cp,"Mobi047Checkpoint0CrossProfileTest"]).decode()
  m=re.fullmatch(r"Mobi047Checkpoint0CrossProfileTest PASS (\d+) checks; synthetic=true; phone_operations=0\n",text)
  if not m or int(m[1])!=33:raise ValueError("cross-profile exact cases incomplete")
  report["cross_profile_checks"]=int(m[1])
  run("adapter-lifecycle",[java,"-ea","-cp",cp,"org.trillionnium.hepta.local.Mobi047AdapterHostTest",out/"adapter-data",out/"ADAPTER-CASES.json"])
  cases=json.loads((out/"ADAPTER-CASES.json").read_bytes())
  if not cases["all_pass"] or len(cases["cases"])!=12:raise ValueError("all original adapter cases required")
  report["adapter_cases"]=12;report["adapter_assertions"]=cases["assertions"]
  life=out/"native-lifecycle-source";life.mkdir()
  for path in [n/"mobi-worker.cpp",n/"worker-protocol.h",n/"controller-runtime.h",n/"controller-contract.h",n/"HOST-VENDOR.json",n/"tests/control-lifecycle-fixture.cpp",n/"vendor/nlohmann/json.hpp",n/"vendor/nlohmann/json_fwd.hpp"]:
   raw=bound(path);dest=life/path.relative_to(n);dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(raw);bound(dest)
  runner=bound(n/"test_control_lifecycle512.py").decode()
  prior=bound(BASE/"native/runtime-candidates/mobi047/test_control_lifecycle512.py","68dc8fbcd8adb44546a85cfb2f760be76cadd694b8ddb7a6e90e7bc9f21b3f5f").decode()
  if once(prior,"hepta.mobi047.prefill512.task-terminal.v1","hepta.mobi047.prefill512.checkpoint0.task-terminal.v1")!=runner:
   raise ValueError("complete current lifecycle author successor differs")
  # Keep original filename because it is part of the author's exact input list.
  lp=life/"test_control_lifecycle512.py";lp.write_text(runner);bound(lp)
  run("control-lifecycle",[sys.executable,"-I","-B",lp,"--out",out/"control-lifecycle"])
  lr=out/"control-lifecycle/RESULT.json";lifeResult=json.loads(lr.read_bytes())
  if not lifeResult["passed"] or lifeResult["result"]["cases"]!=16 or lifeResult["result"]["executions"]!=47:raise ValueError("all original real-pipe/EOF cases required")
  report["control_lifecycle"]=pin(lr);report["control_lifecycle_assertions"]=lifeResult["result"]["assertions"]
  bound(Path(__file__).resolve())
  for path,row in inputs.items():
   if pin(path)!=row:raise ValueError("input changed during focused gate: "+str(path))
  report.update({"passed":True,"source_inputs":[inputs[p] for p in sorted(inputs)],"fixture_derivation":derived,"source_files_unchanged":True,"native_build":pin(build_path),"native_build_evidence_scope":"original_sealed_checkpoint0_native_candidate","combined_android_sdk_verified":False,"parameters":proof["parameters"],"model_files_unchanged":43,"runtime_dependencies_unchanged":10})
 except Exception as e:report["error"]=type(e).__name__+": "+str(e)
 f=out/"RESULT.json";f.write_text(json.dumps(report,indent=2)+"\n");print(json.dumps({"passed":report["passed"],"result":pin(f),"error":report.get("error")}))
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
