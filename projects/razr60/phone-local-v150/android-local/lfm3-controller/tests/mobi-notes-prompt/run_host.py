#!/usr/bin/env python3
"""Compare actual current Mobi Notes controller prompts against frozen 082.
Recorded Notes UI is host-only input; no Phone, model or latency claim.
"""
import argparse,copy,hashlib,json,os,subprocess,time
from pathlib import Path
BASE="53dec89d937022fd69daccdba6186807a47fd2d4"
BASE_HASHES=["93fb4a876910a52f0afbd64142a07020b51500f9bf5bf1c1220be64dacc73705","60a8f5c94205d3b1d60d95981f3f45ad5785e274c28994d72125c49426d4e115"]
OMIT={
 "/task_authorization":"schema parser instruction_sha256 authorization_sha256 task_id discovery_run_id",
 "/task_authorization/execution_target":"schema target_sha256 owner_sha256 recognition original_ui_initial_package original_ui_allowed_packages",
 "/task_authorization/execution_target/native_goal":"schema owner_sha256 contract_sha256 recognition owner_start_utf16 owner_end_utf16 model_start_utf16 model_end_utf16",
 "/background_session":"generation display_id",
 "/background_session/owner_task_selection":"schema owner_sha256 recognition original_ui_initial_package original_ui_allowed_packages",
 "/completion":"schema owner_sha256 contract_sha256",
 "/completion/native_app":"schema background_generation",
 "/completion/native_app/provider":"schema",
 "/task_phase":"schema task_id owner_sha256 contract_sha256 display_id background_generation expected_body_sha256",
 "/calculator_input":"schema task_id owner_sha256 contract_sha256 display_id background_generation",
 "/fixed_intent_tools/*":"source"}
def pin(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def require(ok,reason):
 if not ok:raise AssertionError(reason)
def expected(value,path=""):
 if isinstance(value,list):return [expected(v,path+"/*") for v in value]
 if isinstance(value,dict):
  return {k:expected(v,path+"/"+k.replace("~","~0").replace("/","~1").replace("*","~2"))
          for k,v in value.items() if k not in OMIT.get(path,"").split()}
 return value
def read(p):return json.loads(p.read_text())
def data(p):
 text=p.read_text();require(text.startswith("UNTRUSTED_DATA\n") and text.count("\nOWNER\n")==1,"original envelope")
 raw,owner=text[len("UNTRUSTED_DATA\n"):].split("\nOWNER\n",1);return json.loads(raw),owner
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","output","java-home","json-jar","baseline-source"):ap.add_argument("--"+n,required=True,type=Path)
 ap.add_argument("--replay-prompt",type=Path);ap.add_argument("--fixture-result",type=Path,required=True);a=ap.parse_args()
 s=a.source.resolve();out=a.output.resolve();j=a.java_home.resolve();jar=a.json_jar.resolve();base=a.baseline_source.resolve()
 require(not out.exists() and s not in out.parents,"new outside-source output")
 require(pin(jar)["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed","org.json dependency")
 out.mkdir(parents=True);env=dict(os.environ);env["PATH"]=str(j/"bin")+":"+env.get("PATH","");env["PYTHONDONTWRITEBYTECODE"]="1"
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH"):env.pop(k,None)
 result=dict(schema="hepta.mobi-notes-prompt-projection-host.v1",passed=False,steps=[],phone_operations=0,
             model_inference=False,android_runtime=False,latency_measured=False,exact_token_count_measured=False)
 pkg=s/"src/org/trillionnium/hepta/local";tests=s/"tests/mobi-notes-prompt"
 inputs=[pkg/"LocalTaskController.java",pkg/"VisualPromptProjection.java",*sorted(tests.glob("*"))]
 before={str(p):pin(p) for p in inputs if p.is_file()};result["inputs"]=before
 def run(name,argv,timeout=240):
  start=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=out,env=env,capture_output=True,timeout=timeout)
  so=out/(name+".stdout");se=out/(name+".stderr");so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  result["steps"].append(dict(name=name,argv=list(map(str,argv)),exit_code=r.returncode,seconds=time.monotonic()-start,stdout=pin(so),stderr=pin(se)))
  require(r.returncode==0,name+" failed: "+r.stderr.decode("utf-8","replace")[-2500:]+r.stdout.decode("utf-8","replace")[-2500:])
  return r.stdout
 try:
  originals=[base/"src/org/trillionnium/hepta/local"/n for n in ("LocalTaskController.java","VisualPromptProjection.java")]
  require([pin(p)["sha256"] for p in originals]==BASE_HASHES,"original complete 082 controller/projection")
  require(run("baseline-head",["git","-C",base,"rev-parse","HEAD"]).decode().strip()==BASE,"frozen original 082 HEAD")
  result["baseline"]=[pin(p) for p in originals]
  receipt=a.fixture_result.resolve();fixture_record=read(receipt)
  require(fixture_record["schema"]=="hepta.task-completion-host.v1" and fixture_record["passed"] is True,"actual canonical task-completion receipt")
  require(all(stage["exit_code"]==0 for stage in fixture_record["stages"]),"canonical completion stages")
  compile_stages=[stage for stage in fixture_record["stages"] if stage["name"]=="compile"]
  require(len(compile_stages)==1,"one actual compiler stage")
  compile_argv=compile_stages[0]["argv"];entry=Path(compile_argv[compile_argv.index("-d")+1]).resolve()
  require(entry==receipt.parent/"classes" and entry.is_dir(),"original compiled fixture directory")
  fixture_inputs=fixture_record["source_inputs"]
  require(isinstance(fixture_inputs,dict) and len(fixture_inputs)>100,"full original compiler input manifest")
  for path,digest in fixture_inputs.items():require(pin(Path(path))["sha256"]==digest,"fixture input changed: "+path)
  matching=[]
  suffixes=["src/org/trillionnium/hepta/local/LocalTaskController.java","src/org/trillionnium/hepta/local/VisualPromptProjection.java"]
  for suffix in suffixes:
   paths=[Path(path) for path in fixture_inputs if path.endswith("/"+suffix)]
   require(len(paths)==1 and str(paths[0]) in compile_argv,"complete actual controller/projection compiler member")
   matching.append(paths[0])
  fixture_source=Path(str(matching[0])[:-len(suffixes[0])]).resolve()
  require(matching[1]==fixture_source/suffixes[1],"same fixture source tree")
  for path,digest in fixture_inputs.items():
   p=Path(path)
   if fixture_source in p.parents:
    rel=p.relative_to(fixture_source)
    if str(rel).startswith("src/") and str(rel) not in suffixes:
     require(pin(s/rel)["sha256"]==digest,"non-overridden current production differs from compiled fixture: "+str(rel))
  class_files=sorted(entry.rglob("*.class"));require(len(class_files)>100,"actual compiled fixture classes")
  fixture_classes_before={str(p.relative_to(entry)):pin(p)["sha256"] for p in class_files}
  result["compiled_fixture"]={"receipt":pin(receipt),"source_root":str(fixture_source),"classes":str(entry),
     "all_recorded_sources_rehashed":True,"non_overridden_current_production_exact":True,"class_count":len(class_files),
     "class_inventory_sha256":hashlib.sha256(json.dumps(fixture_classes_before,sort_keys=True).encode()).hexdigest(),
     "reused_host_io_only":True,"current_controller_and_projection_recompiled_whole":True}
  extra=out/"extra-classes";extra.mkdir()
  extra_inputs=[pkg/"LocalTaskController.java",pkg/"VisualPromptProjection.java",
                tests/"MobiNotesPromptProjectionHostTest.java",s/"tests/native-model-projection/NonNativePromptArtifactHostTest.java"]
  run("export-compile",[j/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",entry,"-d",extra,*extra_inputs])
  candidate_cp=str(extra)+os.pathsep+str(entry)
  baseline=out/"baseline-classes";baseline.mkdir()
  run("baseline-compile",[j/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",entry,"-d",baseline,*originals])
  baseline_cp=str(baseline)+os.pathsep+candidate_cp
  fixture=s/"tests/notes-task-phase/fixtures/v47-notes-scope-trace.json";result["recorded_fixture"]=pin(fixture)
  for name,cp in (("candidate",candidate_cp),("baseline",baseline_cp)):
   run(name+"-exports",[j/"bin/java","-cp",cp,"org.trillionnium.hepta.local.MobiNotesPromptProjectionHostTest",out/name,fixture])
  rows=[]
  for step in (1,9,20):
   name="mobi-notes-"+str(step);old=out/"baseline"/name;new=out/"candidate"/name
   od,owner=data(old/"prompt.txt");nd,owner2=data(new/"prompt.txt")
   require(owner==owner2,"literal owner changed: "+name)
   require(nd==expected(od),"unlisted model-data change: "+name)
   require(read(new/"original.json")==od,"complete original controller data retained: "+name)
   for key in ("screen","events","last_transition","last_model_decision","apps","open_allowed_packages","blocked","format_correction"):
    require(od.get(key)==nd.get(key),"full facts changed: "+name+"/"+key)
   for f in ("system.txt","grammar.gbnf"):require((old/f).read_bytes()==(new/f).read_bytes(),name+"/"+f+" changed")
   evidence=read(new/"evidence.json")
   require(evidence["schema"]=="hepta.notes-model-metadata-projection.v1" and evidence["original_controller_data"]==od,"typed original evidence")
   for k in ("original_owner_rewritten","metadata_projection_filtered_screen_or_history","grammar_or_dispatch_authority_changed"):require(evidence[k] is False,k)
   require(evidence["model_prompt_sha256"]==pin(new/"prompt.txt")["sha256"],"actual emitted prompt hash")
   require((new/"prompt.txt").stat().st_size<(old/"prompt.txt").stat().st_size,"metadata did not shrink")
   require(not (old/"original.json").exists(),"original082 Notes unexpectedly projected")
   rows.append(dict(mode=name,before=pin(old/"prompt.txt"),after=pin(new/"prompt.txt"),system=pin(new/"system.txt"),
                    grammar=pin(new/"grammar.gbnf"),complete_original_data_retained=True,exact_allowed_path_deletions_only=True,
                    full_screen_history_owner_preserved=True,byte_savings=(old/"prompt.txt").stat().st_size-(new/"prompt.txt").stat().st_size))
  result["mobi_notes"]=rows;unchanged=[]
  for name in ("lfm-notes","mobi-ordinary","lfm-ordinary","visual-ordinary"):
   old=out/"baseline"/name;new=out/"candidate"/name
   a1={p.name:p.read_bytes() for p in old.iterdir() if p.is_file()}
   a2={p.name:p.read_bytes() for p in new.iterdir() if p.is_file()}
   require(a1==a2,"outside Notes-Mobi artifacts changed: "+name)
   unchanged.append(dict(mode=name,files=[pin(new/n) for n in sorted(a1)]))
  result["unchanged"]=unchanged
  if a.replay_prompt:
   source=a.replay_prompt.resolve();require(pin(source)["bytes"]==11014 and pin(source)["sha256"]=="82bfc732419ae68b493d86adefd735fd76928b0bb323d3b63cc1cf77b6ef8080","actual d97 full native prompt")
   raw,owner=data(source);q=out/"actuald97-source.json";q.write_text(json.dumps(raw,ensure_ascii=False),encoding="utf-8")
   projected=json.loads(run("actuald97-metadata-replay",[j/"bin/java","-cp",candidate_cp,"org.trillionnium.hepta.local.MobiNotesPromptProjectionHostTest","--project-json",q]))
   require(projected==expected(raw),"actual full prompt changed beyond metadata")
   rendered="UNTRUSTED_DATA\n"+json.dumps(projected,ensure_ascii=False,separators=(",",":")).replace("<","\\u003c")+"\nOWNER\n"+owner
   dest=out/"actuald97-projected-prompt.txt";dest.write_text(rendered,encoding="utf-8")
   require(data(dest)[1]==owner and data(dest)[0]==projected,"actual owner/facts retained")
   result["actuald97_replay"]=dict(source=pin(source),projection=pin(dest),full_facts_and_literal_owner_preserved=True,
       historical_success_unchanged=True,scope="host JSON bytes only; no new token or latency measurement")
  require(before=={str(p):pin(p) for p in inputs if p.is_file()},"source changed during gate")
  require(fixture_classes_before=={str(p.relative_to(entry)):pin(p)["sha256"] for p in sorted(entry.rglob("*.class"))},"compiled fixture changed during gate")
  result["compiled_fixture"]["classes_unchanged"]=True
  result["inputs_unchanged"]=True;result["passed"]=True
 except Exception as e:result["error"]=type(e).__name__+": "+str(e)
 finally:
  p=out/"RESULT.json";p.write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
  print(json.dumps(dict(passed=result["passed"],error=result.get("error"),result=pin(p),phone_operations=0)))
 return 0 if result["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
