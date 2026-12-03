"""Strict consumers for four current087 gates after the complete original181."""
import hashlib,json,os,re,shutil,stat,subprocess,sys
from pathlib import Path
import host_gate086
import mobi108_host_proof as _current108
import host_external_inputs as _host_inputs
from host_gate082 import need
NAMES=("mobi047-checkpoint0","public-profile-first-history-refusal","owned-recents-projection","bootstrap-profile-absence")
BASE=Path("/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/repo")
BASE_HEAD="8700ad1f59570e2ff489cda110934a6a34a12c4e"
ORIGIN=Path("/home/alex/hepta-razr-mobi-checkpoint0-20261129-sourceaudit-r1")
FIXED={
 str(ORIGIN/"source-final-r1/SOURCE-DERIVATION.json"):(8258,"21411496f558fb66184f9c21d6fc20708ff00065947cc47ff5cbb9b3f00b3319"),
 str(ORIGIN/"runtime-r1/ANDROID-BUILD-RESULT.json"):(63494,"6a6b7e526433f6204bd9535a628d3a0a2898a11b4dabf4d87fc4fd5f761d0f44"),
}
def require_check_order(rows):
 need(type(rows)is list and len(rows)==185,"all original181 and four actual087 gates required")
 host_gate086.require_check_order(rows[:181])
 need([r.get("name")for r in rows[181:]]==list(NAMES)
      and len({r["name"]for r in rows})==185
      and all(type(r.get("exit_code"))is int and r["exit_code"]==0 for r in rows[181:]),
      "exact ordered checkpoint0, first refusal, owned recents and bootstrap absence")
def _ref(p):
 return _host_inputs.ref(Path(p))
class _Scope:
 def __init__(self,root,out,J,jar,outer):
  self.root=Path(root).resolve();self.out=Path(out).resolve();self.J=Path(J).resolve();self.jar=Path(jar).resolve()
  self.outer={r["path"]:r for r in outer};need(len(self.outer)==len(outer),"unique outer current source map")
  self.extra={};self.seen={};self.base_objects=None
  binding_ref=_host_inputs.binding_ref();binding=json.loads(_host_inputs.read(binding_ref["path"],binding_ref))
  trees=[t for t in binding["trees"] if t["original_root"]==str(BASE)]
  need(len(trees)==1 and trees[0]["source_head"]==BASE_HEAD,"one exact registered086 historical manifest")
  self.base_actual=Path(trees[0]["actual_root"])
  need(self.base_actual.is_absolute() and self.base_actual.resolve(strict=True)==self.base_actual,"canonical complete historical tree root")
  self.admit(trees[0]["manifest"])
  self.admit({"path":"/home/qq/hepta-razr-root1876-20261129/parallel-0c4985-historical-e42-coherent14-r1/REGISTRATION.json",
              "bytes":11182,"sha256":"f7d70bb0248c2eaba94fe2ee8830b052e80492396aaf101425ef4bc026a4c746"})
  self.tools={str((self.J/"bin/java").resolve()),str((self.J/"bin/javac").resolve()),str(self.jar),str(Path(sys.executable).resolve()),str(Path(shutil.which("c++")).resolve())}
 def admit(self,row):
  need(type(row)is dict and set(row)=={"path","bytes","sha256"},"complete exact external source")
  prior=self.extra.get(row["path"]);need(prior is None or prior==row,"conflicting finite external source")
  self.extra[row["path"]]=row
 def file(self,row):
  need(type(row)is dict and {"path","bytes","sha256"}<=set(row),"complete file reference")
  q={k:row[k]for k in ("path","bytes","sha256")};p=Path(q["path"])
  need(p.is_absolute() and p.resolve()==p and type(q["bytes"])is int and q["bytes"]>=0
       and type(q["sha256"])is str and re.fullmatch("[0-9a-f]{64}",q["sha256"])is not None,"unaliased complete file identity")
  actual=_host_inputs.physical(p,q)
  need(actual.is_absolute() and actual.resolve(strict=True)==actual,"canonical registered physical input")
  s=actual.lstat();need(stat.S_ISREG(s.st_mode) and s.st_nlink==1 and s.st_size<=128*1024*1024,"regular bounded single-link file")
  b=actual.read_bytes();t=actual.lstat()
  need((s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)==(t.st_dev,t.st_ino,t.st_size,t.st_mtime_ns,t.st_ctime_ns)
       and len(b)==q["bytes"] and hashlib.sha256(b).hexdigest()==q["sha256"],"complete source/output bytes differ: "+str(p))
  if p.is_relative_to(self.root):
   rel=p.relative_to(self.root).as_posix();expected=self.outer.get(rel)
   need(expected is not None and expected.get("bytes",q["bytes"])==q["bytes"] and expected["sha256"]==q["sha256"],"current file absent from complete canonical map: "+rel)
  elif p.is_relative_to(self.out):pass
  elif str(p)in self.extra:need(self.extra[str(p)]==q,"finite external identity differs")
  elif str(p)in FIXED:need((q["bytes"],q["sha256"])==FIXED[str(p)],"fixed checkpoint source/build identity differs")
  elif p.is_relative_to(BASE) or p.is_relative_to(self.base_actual):
   original_path=p
   if p.is_relative_to(self.base_actual):p=BASE/p.relative_to(self.base_actual)
   need(_host_inputs.physical(p,q)==actual,"exact per-file historical mapping, never an unregistered prefix rewrite")
   if self.base_objects is None:
    proof=_host_inputs.verify_historical_tree(BASE,BASE_HEAD)
    need(proof["source_head"]==BASE_HEAD and proof["all_full_bytes_equal"] and proof["historical_only"],"fixed complete actual086 predecessor manifest")
    manifest=json.loads(_host_inputs.read(proof["manifest"]["path"],proof["manifest"]))
    self.base_objects={}
    for row in manifest["files"]:
     raw=_host_inputs.read(BASE/row["path"],row)
     self.base_objects[row["path"]]=hashlib.sha1(b"blob "+str(len(raw)).encode()+b"\0"+raw).hexdigest()
    need(len(self.base_objects)==proof["files"],"complete exact historical tree membership")
    self.historical_tree_proof=proof
   need(self.base_objects.get(p.relative_to(BASE).as_posix())==hashlib.sha1(b"blob "+str(len(b)).encode()+b"\0"+b).hexdigest(),"complete historical Git blob differs")
   p=original_path
  else:need(str(p)in self.tools,"file escaped exact current/output/history/tool scope: "+str(p))
  prior=self.seen.get(str(p));need(prior is None or prior==q,"conflicting identity for one file");self.seen[str(p)]=q
  return b
 def walk(self,value):
  if isinstance(value,dict):
   if {"path","bytes","sha256"}<=set(value):self.file(value);return
   for x in value.values():self.walk(x)
  elif isinstance(value,list):
   for x in value:self.walk(x)
 def rows(self,rows):
  if isinstance(rows,dict):
   need(all(p==r["path"]for p,r in rows.items()),"source map path differs");rows=list(rows.values())
  need(type(rows)is list and len({r["path"]for r in rows})==len(rows),"unique complete source inputs")
  for r in rows:self.file(r)
  return {r["path"]:r for r in rows}
 def classes(self,root,rows=None):
  root=Path(root);actual=sorted(root.rglob("*.class"));need(actual,"actual compiled class products required")
  refs=[_ref(p)for p in actual]
  if rows is not None:
   expected=[]
   for row in rows:
    p=Path(row["path"])
    if not p.is_absolute():
     need(p.as_posix()==row["path"] and ".."not in p.parts,"exact relative class member")
     p=root/p
    expected.append(dict(path=str(p),bytes=row["bytes"],sha256=row["sha256"]))
   need(sorted(expected,key=lambda r:r["path"])==refs,"complete compiled class membership differs")
  self.rows(refs);return len(refs)
 def summary(self,p,r,**fields):
  return dict(result=_ref(p),verified_complete_files=len(self.seen),phone_operations=0,**fields)
def _start(name,root,out,J,jar,outer,schema,passed):
 c=_Scope(root,out,J,jar,outer);O=c.out/name;p=O/"RESULT.json";r=json.loads(c.file(_ref(p)))
 need(r.get("schema")==schema and r.get(passed)is True and type(r.get("phone_operations"))is int and r["phone_operations"]==0,"actual current087 successful host result")
 return c,O,p,r
def _stages(c,O,rows,names,rc="exit_code"):
 need(type(rows)is list and [r.get("name")for r in rows]==list(names),"all exact real stages in order")
 for r in rows:
  need(type(r.get(rc))is int and r[rc]==0 and type(r.get("argv"))is list and r["argv"],"actual compiler/executable failed")
  if "elapsed_seconds"in r:need(type(r["elapsed_seconds"])in(int,float)and r["elapsed_seconds"]>=0,"stage elapsed time")
  elif "started_monotonic_ns"in r:
   need(type(r["started_monotonic_ns"])is int and type(r["finished_monotonic_ns"])is int and r["finished_monotonic_ns"]>=r["started_monotonic_ns"],"actual stage monotonic interval")
  for k in ("stdout","stderr"):
   need(r[k]["path"]==str(O/(r["name"]+"."+k)),"same actual stage stream path");c.file(r[k])
  if "result"in r:c.file(r["result"])
 return rows
def _parsed(c,row):
 b=c.file(row)
 try:return json.loads(b)
 except ValueError:
  values=[json.loads(x)for x in b.decode().splitlines()if x.startswith("{")]
  need(len(values)==1,"one complete actual case summary");return values[0]
def _admit_sdk114_inputs(c,proof):
 need(proof.get("schema")=="hepta.current116.sdk-parent-replay.v1"
      and proof.get("actual_command_argv_verified") is True,
      "complete source-bound SDK114 command replay")
 for row in proof["inputs"].values():
  if not Path(row["path"]).is_relative_to(c.root):c.admit(row)
  c.file(row)

def _current114_parent_recipe(c,value,parent):
 fields=[k for k in ("actual_sdk_114","actual_sdk_111") if k in parent]
 if not fields:
  need("actual_sdk114_parent_recipe" not in value,"legacy parent has no current114 recipe")
  return
 need(len(fields)==1,"one exact parent SDK field")
 recipe=value.get("actual_sdk114_parent_recipe")
 need(type(recipe)is dict and set(recipe)=={"schema","helper","parent_preparation_replays",
      "original_parent_bytes_modified","current_commands","classpath_replay_is_not_execution_evidence","phone_operations"}
      and recipe["schema"]=="hepta.current116.complete-parent-sdk-recipe-replay.v1"
      and recipe["original_parent_bytes_modified"] is False
      and recipe["classpath_replay_is_not_execution_evidence"] is True
      and type(recipe["phone_operations"])is int and recipe["phone_operations"]==0,
      "complete current child recipe and unchanged-parent boundary")
 expected={"path":str(c.root/"tools/current114_parent_recipe.py"),"bytes":3545,
           "sha256":"68bc72ccb40b7ba2ba32fc1dd421e778847e06365cbc15cf71130edc636a45a1"}
 need(recipe["helper"]==expected,"exact current parent recipe author");c.file(expected)
 need(recipe["parent_preparation_replays"]==parent[fields[0]]["prepared_classpath_commands"],
      "all actual parent preparation replays are retained unchanged")
 module=host_gate086.host_gate085._actual114_ui_sdk_module(c)
 proof=module.verify_sdk114(c.root,recipe["current_commands"],value["stages"])
 _admit_sdk114_inputs(c,proof)

def _parent(c,row,parent_path):
 need(row["path"]==str(parent_path),"same canonical foreground parent required")
 p=json.loads(c.file(row));need(p.get("schema")=="hepta.foreground-concurrency-host.v1" and p.get("all_pass")is True
  and p.get("strict_release8")is True and p.get("source_inputs_unchanged")is True and p.get("json_jar_unchanged")is True,"complete actual current foreground parent")
 _stages(c,parent_path.parent,p["stages"],("compile","custody","receipts","recovery_entry"))
 if any(k in p for k in ("actual_sdk_114","actual_sdk_111")):
  module=host_gate086.host_gate085._actual114_ui_sdk_module(c)
  _admit_sdk114_inputs(c,module.verify_actual114_sdk(p,c.root))
 c.walk(p)
 for name,count,assertions in (("custody",23,44),("receipts",25,30),("recovery_entry",6,8)):
  v=p["cases"][name];need(v["passed"]is True and (v["cases"],v["assertions"])==(count,assertions),"original foreground cases retained")
 return p
def _compile(c,stage,known,classes,expected=None):
 argv=stage["argv"];need(argv[0]==str(c.J/"bin/javac") and "--release"in argv and argv[argv.index("--release")+1]=="8"
  and "-Werror"in argv and Path(argv[argv.index("-d")+1])==classes,"actual strict current Java compiler")
 paths=argv[argv.index("-d")+2:];need(paths and len(paths)==len(set(paths))and all(p.endswith(".java")for p in paths),"complete unique actual Java input order")
 if expected is not None:need(paths==[r["path"]for r in expected],"compiler source order differs from declared complete inputs")
 for p in paths:
  need(p in known,"compiler source missing from actual input inventory: "+p);c.file(known[p])
  need(Path(p).is_relative_to(c.root)or Path(p).is_relative_to(c.out),"historical production cannot replace current Java execution")
 return paths
def checkpoint(root,out,J,jar,outer):
 c,O,p,r=_start(NAMES[0],root,out,J,jar,outer,"hepta.mobi047.checkpoint0.focused-host.v1","passed")
 need(r.get("model_executed")is False and r.get("strict_release8")is True and r.get("source_files_unchanged")is True
  and r.get("combined_android_sdk_verified")is False and r.get("native_build_evidence_scope")=="original_sealed_checkpoint0_native_candidate","checkpoint host/native evidence scope")
 need([r.get(k)for k in ("native_protocol_checks","app_contract_assertions","cross_profile_checks","adapter_cases","adapter_assertions","control_lifecycle_assertions","model_files_unchanged","runtime_dependencies_unchanged")]==[64,131,33,12,44,959,43,10],"all checkpoint0 original and added case counts")
 known=c.rows(r["source_inputs"]);c.walk(r)
 need(r.get("current108_source_inverse_before_historical_checkpoint0_proof") is True
  and r.get("current_parameters")=={"moe_slot_bank":256,"n_batch":512,"n_ubatch":128,"n_ctx_checkpoints":0,"cache_ram_mib":0},"current128 explicit host execution scope")
 for _path in _current108.source_inputs(c.root):need(str(_path) in known,"complete current108 qualification input")
 q=r["source_qualification"];need(q["current_root"]==str(c.root) and q["base_root"]==str(BASE)and q["base_head"]==BASE_HEAD
  and q["complete_files"]==5 and q["exact_splices"]==18 and q["all_whole_inverses_and_roundtrips_equal"]is True
  and q["historical_source_used_as_current_execution"]is False,"complete checkpoint component proof")
 proof=json.loads(c.file(q["derivation"]))
 need(proof["runtime_parameter_changes"]=={"n_ctx_checkpoints":{"before":1,"after":0}},"only checkpoint runtime variable")
 for row in proof["changes"]:
  path=c.root/row["relative"];current=_current108.previous(c.root,c.file(_ref(path)),row["relative"]).decode();back=current
  need(hashlib.sha256(current.encode()).hexdigest()==row["after"]["sha256"]and len(current.encode())==row["after"]["bytes"],"complete historical104 checkpoint qualification view")
  for edit in reversed(row["splices"]):
   need(back.count(edit["after"])==1,"unique checkpoint inverse");back=back.replace(edit["after"],edit["before"],1)
  need(back.encode()==c.file(_ref(BASE/row["relative"])),"actual086 complete checkpoint predecessor")
 stages=_stages(c,O,r["records"],("compile-native-protocol","native-protocol","compile-request-gate","request-gate","compile-app-contract","app-contract","cross-profile","adapter-lifecycle","control-lifecycle"),"returncode")
 _compile(c,stages[4],known,O/"java/classes")
 need(c.file(stages[5]["stdout"]).decode()=="Mobi047ContractHostTest PASS 131 assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false\n","actual App contract summary")
 need(c.file(stages[6]["stdout"]).decode()=="Mobi047Checkpoint0CrossProfileTest PASS 33 checks; synthetic=true; phone_operations=0\n","actual cross-profile summary")
 for index,binary in ((0,"protocol"),(2,"request-gate")):
  argv=stages[index]["argv"];need(Path(argv[0]).resolve()==Path(shutil.which("c++")).resolve() and argv[argv.index("-o")+1]==str(O/binary),"actual host native compiler/product")
  need(stages[index+1]["argv"]==[str(O/binary)],"exact actual compiled native executable");c.file(_ref(O/binary))
  for v in argv:
   if v.endswith(".cpp"):need(v in known,"actual native source missing");c.file(known[v])
 classes=c.classes(O/"java/classes")
 adapter=json.loads(c.file(_ref(O/"ADAPTER-CASES.json")));need(adapter["all_pass"]is True and len(adapter["cases"])==12 and adapter["assertions"]==44,"actual unchanged adapter lifecycle")
 life=json.loads(c.file(r["control_lifecycle"]));need(r["control_lifecycle"]["path"]==str(O/"control-lifecycle/RESULT.json")
  and life["passed"]is True and (life["result"]["cases"],life["result"]["executions"],life["result"]["assertions"])==(16,47,959),"actual real-pipe/EOF lifecycle")
 need(life["source_files_unchanged"]is True and life["model_or_accelerator_execution"]is False and life["phone_operations"]==0
  and life["result"]["actual_classification_and_seal_executed"]is True and life["result"]["actual_control_class_executed"]is True
  and life["result"]["real_pipe_and_thread"]is True and life["result"]["normal_close_eof_race_repetitions"]==32,"actual current control and close/EOF behavior")
 c.walk(life);c.rows(life["source_inputs"])
 commands=_stages(c,O/"control-lifecycle",life["commands"],("compile","execute"),"returncode")
 need(commands[1]["argv"]==[str(O/"control-lifecycle/control-lifecycle-test"),str(O/"control-lifecycle/sessions")],"actual lifecycle executable and journals")
 need(_parsed(c,commands[1]["stdout"])==life["result"],"actual lifecycle summary matches stdout")
 c.file(_ref(O/"control-lifecycle/control-lifecycle-test"))
 current_worker=c.file(_ref(c.root/"native/runtime-candidates/mobi047/mobi-worker.cpp")).decode()
 for name,part in life["extraction"]["verbatim_parts"].items():
  need(type(part)is str and current_worker.count(part)==1,"complete current control/classification/seal member")
 need(len(life["result"]["results"])==47 and all(x["passed"]is True and x["memory_after_seal_unchanged"]is True for x in life["result"]["results"]),"all actual lifecycle iterations")
 need(all(x["passed"]is True for x in adapter["cases"])and adapter["native_process_launched"]is False
  and adapter["native_model_executed"]is False and adapter["kernel_generation_absence_proven"]is False and adapter["phone_operations"]==0,"all actual adapter boundaries, no native inference claim")
 return c.summary(p,r,native_protocol_checks=64,app_contract_assertions=131,cross_profile_checks=33,adapter_cases=12,control_lifecycle_assertions=959,compiled_classes=classes,real_commands=9)
def first_refusal(root,out,J,jar,outer):
 c,O,p,r=_start(NAMES[1],root,out,J,jar,outer,"hepta.profile-history-first-refusal-host.v1","passed")
 return _first_refusal(c,O,p,r,c.out/"foreground-concurrency/RESULT.json")
def _first_refusal(c,O,p,r,parent_path):
 for k in ("android_runtime","full_canonical_executed","native_model_executed"):need(r.get(k)is False,"first-refusal host scope")
 need(r.get("inputs_unchanged")is True,"complete unchanged first-refusal inputs")
 parent=_parent(c,r["parent_result"],parent_path);_current114_parent_recipe(c,r,parent);known=c.rows(r["inputs_before"]);c.walk(r)
 stages=_stages(c,O,r["stages"],("compile-current","original-custody","original-receipts","original-recovery_entry","first-refusal-cases","current-sequences","compile-actual086-counterfactual","actual086-counterfactual"))
 _compile(c,stages[0],known,O/"classes")
 need(_parsed(c,stages[4]["stdout"])==r["new_cases"] and r["new_cases"]["passed"]is True
  and r["new_cases"]["cases"]==20 and r["new_cases"]["assertions"]==81,"complete current first-refusal cases")
 for i,name in enumerate(("custody","receipts","recovery_entry"),1):
  v=_parsed(c,stages[i]["stdout"]);need(v==r["legacy_cases"][name]and v["cases"]==parent["cases"][name]["cases"]and v["assertions"]==parent["cases"][name]["assertions"],"original first-refusal regression cases")
 cf=r["counterfactual"];need(cf["current"]==_parsed(c,stages[5]["stdout"])and cf["baseline"]==_parsed(c,stages[7]["stdout"])
  and cf["current"]["passed"]is True and cf["baseline"]["passed"]is True and cf["current"]["cases"]==cf["baseline"]["cases"]==4,"actual same-input counterfactual runs")
 for a,b in zip(cf["current"]["sequences"],cf["baseline"]["sequences"]):
  need(a["stored_reason"]==a["first_exception"]and b["stored_reason"]==b["later_exception"]=="PUBLIC_HISTORY_PREVIOUS_REFUSAL"
   and {k:v for k,v in a.items()if k!="stored_reason"}=={k:v for k,v in b.items()if k!="stored_reason"},"only first stored reason changes, original refusal and custody remain")
 need(c.file(cf["actual086_whole_history"])==c.file(_ref(BASE/"src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java")),"actual whole086 counterfactual History")
 c.classes(O/"classes",r["class_products"]);c.classes(O/"counterfactual-classes",r["counterfactual_class_products"])
 return c.summary(p,r,new_cases=20,new_assertions=81,counterfactual_sequences=4,real_commands=8)
def owned(root,out,J,jar,outer):
 c,O,p,r=_start(NAMES[2],root,out,J,jar,outer,"hepta.owned-recents-projection-gate.v1","all_pass")
 return _owned(c,O,p,r,c.out/"foreground-concurrency/RESULT.json")
def _owned(c,O,p,r,parent_path):
 need(r.get("android_runtime")is False and r.get("cleanup_executed")is False and r.get("binder_global_pm_clock_ports_synthetic")is True
  and r.get("actual_raw_is_not_a_historical_first_failure_reconstruction")is True,"owned read-only raw/port evidence scope")
 parent=_parent(c,r["parent"],parent_path)
 _current114_parent_recipe(c,r,parent)
 need(r.get("inputs_unchanged")is True and r["source_inputs_before"]==r["source_inputs_after"],"complete owned source map unchanged")
 known=c.rows(r["source_inputs_before"]);c.walk({k:v for k,v in r.items()if k!="compiled_classes"})
 stages=_stages(c,O,r["stages"],("compile","custody","receipts","recovery_entry","owned-projection","owned-visibility"))
 paths=_compile(c,stages[0],known,O/"classes")
 base_paths=parent["stages"][0]["argv"][parent["stages"][0]["argv"].index("-d")+2:]
 need(paths==base_paths+[str(c.root/"tests/owned-recents-projection"/n)for n in ("OwnedRecentsProjectionHostTest.java","OwnedRecentsVisibilityHostTest.java")],"same current parent plus exact two host classes")
 for i,key,count,assertions in ((4,"owned-projection",53,64),(5,"owned-visibility",19,22)):
  v=_parsed(c,stages[i]["stdout"]);need(v==r[key]and v["all_pass"]is True and v["case_count"]==count and len(v["cases"])==count
   and v["failed_cases"]==0 and v["assertions"]==assertions and v["phone_operations"]==0 and v["cleanup_executed"]is False,"every actual owned read case")
 for name in ("custody","receipts","recovery_entry"):
  need(r[name]["cases"]==parent["cases"][name]["cases"]and r[name]["assertions"]==parent["cases"][name]["assertions"]and r[name]["passed"]is True,"all original three groups retained")
 c.classes(O/"classes",r["compiled_classes"])
 return c.summary(p,r,projection_cases=53,projection_assertions=64,visibility_cases=19,visibility_assertions=22,real_commands=6)
def bootstrap(root,out,J,jar,outer):
 c,O,p,r=_start(NAMES[3],root,out,J,jar,outer,"hepta.bootstrap-profile-absence-host.v1","all_pass")
 return _bootstrap(c,O,p,r,c.out/"foreground-concurrency/RESULT.json")
def _bootstrap(c,O,p,r,parent_path):
 for k in ("android_execution","native_execution","device_cleanup_claimed","original_acknowledgement_executed","old_parent_suites_reexecuted"):need(r.get(k)is False,"bootstrap gate cannot claim "+k)
 need(r.get("strict_release8")is True and r.get("same_current_parent")is True and r.get("inputs_unchanged")is True,"current bootstrap execution scope")
 evref=_ref(c.root/"tests/bootstrap-profile-absence/ACTUAL-EVIDENCE.json")
 need(evref["bytes"]==4444 and evref["sha256"]=="73d3ea476566b2513a02a0204de5644b4287c3b694fc7ac62ee1f36fcdc5324c","fixed exact fourteen actual bootstrap evidence inputs")
 ev=json.loads(c.file(evref));need(len(ev["files"])==14 and len({x["path"]for x in ev["files"]})==14,"complete distinct historical evidence")
 for row in ev["files"]:c.admit(row)
 parent=_parent(c,r["base_gate"],parent_path)
 _current114_parent_recipe(c,r,parent)
 need(r["source_inputs"]==r["source_inputs_after"]and r["actual_evidence_inputs"]==r["actual_evidence_after"]
  and r["actual_evidence_inputs"]=={x["path"]:x for x in ev["files"]},"complete actual source/evidence maps unchanged")
 known=c.rows(r["source_inputs"]);c.rows(r["actual_evidence_inputs"]);c.walk({k:v for k,v in r.items()if k!="compiled_classes"})
 for row in r["generated_sources"]:known[row["path"]]=row
 stages=_stages(c,O,r["stages"],("compile","origin-and-current-absence","journal-cas"))
 paths=_compile(c,stages[0],known,O/"classes",r["compiled_sources"])
 original=parent["stages"][0]["argv"];current_parent=original[original.index("-d")+2:]
 need(paths==current_parent+[str(c.root/"tests/bootstrap-profile-absence/BootstrapAppRecoveryHost.java"),str(O/"BootstrapJournalCasHost.java")]
  and r["compiled_java_source_count"]==len(paths)and r["parent_java_source_count"]==len(current_parent),"exact complete current parent plus two focused classes")
 a=_parsed(c,stages[1]["stdout"]);b=_parsed(c,stages[2]["stdout"])
 need(a==r["origin-and-current-absence"] and a["passed"]is True and (a["cases"],a["assertions"])==(48,64)
  and a["actual_eleven_files_verified"]==11 and a["actual_current_socket_and_recents_refused"]is True
  and a["startup_and_absence_positive_fixtures_are_counterfactual"]is True and a["device_cleanup_claimed"]is False,"actual original blocked/live state remains refused")
 need(b==r["journal-cas"]and b["all_pass"]is True and b["cases"]==19 and b["current_complete_production_member_executed"]is True
  and b["android_file_process_ports_synthetic"]is True and b["real_file_deletions"]==0 and b["device_cleanup_claimed"]is False,"complete current journal CAS through explicit host IO")
 c.classes(O/"classes",r["compiled_classes"])
 return c.summary(p,r,origin_cases=48,origin_assertions=64,journal_cas_cases=19,real_commands=3,actual_evidence_files=14)
