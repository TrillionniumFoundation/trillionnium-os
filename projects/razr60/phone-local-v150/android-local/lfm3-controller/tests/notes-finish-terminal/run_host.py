#!/usr/bin/env python3
"""Host-only completed Notes phase/grammar qualification against actual source."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,traceback,zipfile

def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","output","java-home","android-jar","json-jar","compile-only-jar","ocr-java-dir","baseline-apk","baseline-app-jar","baseline-build-receipt","existing-tests-source"):ap.add_argument("--"+n,type=Path,required=True)
 ap.add_argument("--actual-fixtures",type=Path)
 a=ap.parse_args();s=a.source.resolve(strict=True);old=a.existing_tests_source.resolve(strict=True);o=a.output.resolve();jdk=a.java_home.resolve(strict=True);actual=a.actual_fixtures.resolve(strict=True)if a.actual_fixtures else None
 assert not o.exists() and o!=s and s not in o.parents
 baseline=json.loads(a.baseline_build_receipt.read_text());assert baseline["passed"]and baseline["version_code"]==132
 assert ref(a.baseline_app_jar)["sha256"]==baseline["compiled_app"]["sha256"] and ref(a.baseline_apk)["sha256"]==baseline["apk"]["sha256"]
 with zipfile.ZipFile(a.baseline_apk)as z:identity=json.loads(z.read("assets/hepta-build-identity.json"))
 inputs=[];changes=[]
 for row in identity["source_inputs"]:
  p=s/row["path"];r=ref(p);inputs.append(r)
  if r["sha256"]!=row["sha256"]:changes.append(row["path"])
 expected=["src/org/trillionnium/hepta/local/"+n+".java"for n in ("LocalModelEngine","NotesTaskPhaseGuard")]
 assert sorted(changes)==sorted(expected),changes
 extra=s/"src/org/trillionnium/hepta/local/NativeContextBudgetFailure.java"
 extra_before=ref(extra);assert extra_before["sha256"]=="00685f0fb37825831cb1b97b762c677ae9d01405d6e649ba21669eeca43b7b25"
 assert ref(s/"src/org/trillionnium/hepta/local/LocalModelEngine.java")["sha256"]=="719ef3003e50100b635c89659b74c7a0a8655a92c5647668b0a7f41defd06ecd"
 jars=[a.json_jar.resolve(strict=True),a.android_jar.resolve(strict=True),a.compile_only_jar.resolve(strict=True)]
 assert ref(jars[0])["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
 pins=json.loads((s/"native/calendar-ocr-runtime-pins.json").read_text())
 for row in pins["java_jars"]:
  p=a.ocr_java_dir/Path(row["path"]).name;rr=ref(p);assert rr["sha256"]==row["sha256"]and rr["bytes"]==row["bytes"];jars.append(p)
 with zipfile.ZipFile(jars[2])as z:assert set(z.namelist())=={"android/view/InputWindowHandle.class","android/window/WindowInfosListener.class","android/window/WindowInfosListener$DisplayInfo.class"}
 tests=Path(__file__).resolve().parent
 finish_tests=[tests/n for n in ("NotesFinishTerminalSupport.java","NotesFinishTerminalHostTest.java","NotesFinishTerminalActualReplay.java")]
 pair_tests=[s/"tests/notes-pair-identity"/n for n in ("NotesPairHostTest.java","NotesPairActualReplay.java")]
 legacy=[old/"tests/notes-owner-intent/NotesOwnerIntentHostTest.java",s/"tests/notes-labelled-owner/NotesLabelledOwnerHostTest.java"]
 testfiles=finish_tests+pair_tests+legacy
 recognizer=old/"tests/action-grammar/gbnf_recognizer.py";grammar_runner=old/"tests/notes-task-phase/test_phase_grammar.py"
 actual_files=["owner.json","completion-installed-identity.json","step-04-before.json","step-04-action.json","step-04-budget-0.json"]
 actual_files += ["step-%02d-%s.json"%(i,suffix)for i in (1,2,3)for suffix in ("before","action","after")]
 raw_before=[ref(actual/p)for p in actual_files]if actual else []
 o.mkdir(parents=True);classes=o/"classes";classes.mkdir()
 before=[ref(p)for p in testfiles+[recognizer,grammar_runner]]
 report={"schema":"hepta.notes-finish-terminal-qualification.v1","passed":False,"phone_operations":0,"native_model_executed":False,"business_verified":False,"model_done_synthesized":False,"source_changes_vs132":changes,"approved133_additional_input":extra_before,"source_inputs":inputs,"test_inputs":before,"actual_archived_inputs":raw_before,"stages":[]}
 env=dict(os.environ);env["JAVA_HOME"]=str(jdk);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin";env["PYTHONDONTWRITEBYTECODE"]="1"
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONHOME"):env.pop(k,None)
 def run(name,args):
  args=list(map(str,args));start=time.monotonic();p=subprocess.run(args,cwd=o,env=env,capture_output=True,timeout=240)
  (o/(name+".stdout")).write_bytes(p.stdout);(o/(name+".stderr")).write_bytes(p.stderr)
  report["stages"].append({"name":name,"argv":args,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,"stdout":ref(o/(name+".stdout")),"stderr":ref(o/(name+".stderr"))})
  print(json.dumps({"stage":name,"exit_code":p.returncode}),flush=True)
  if p.returncode:raise RuntimeError(name+": "+p.stderr.decode(errors="replace")[-7000:]+p.stdout.decode(errors="replace")[-2000:])
 try:
  cp=os.pathsep.join(map(str,jars));java=sorted((s/"src").rglob("*.java"));report["production_java_files"]=len(java)
  run("compile-all-current-production",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",classes,*java,*testfiles])
  current_cp=str(classes)+os.pathsep+cp
  run("finish-phase-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesFinishTerminalHostTest",o/"FINISH-CASES.json",o/"FINISH-GRAMMARS.json"])
  run("finish-phase-gbnf",["/usr/bin/python3",grammar_runner,o/"FINISH-GRAMMARS.json"])
  run("pair-regression-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesPairHostTest",o/"PAIR-CASES.json"])
  run("existing-notes-owner-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesOwnerIntentHostTest"])
  run("existing-labelled-owner-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesLabelledOwnerHostTest",o/"LABELLED-CASES.json","candidate"])
  original=o/"original-replay-classes";original.mkdir();baseline_cp=str(a.baseline_app_jar)+os.pathsep+cp
  run("compile-original-replay-only",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",baseline_cp,"-d",original,finish_tests[0],finish_tests[2],pair_tests[1]])
  for tag,classpath,mode in ([("original132",str(original)+os.pathsep+baseline_cp,"original"),("candidate135",current_cp,"candidate")]if actual else []):
   run(tag+"-actual-replay",[jdk/"bin/java","-cp",classpath,"org.trillionnium.hepta.local.NotesFinishTerminalActualReplay",actual,o/(tag+"-ACTUAL.json"),o/(tag+"-GRAMMARS.json"),mode])
   run(tag+"-actual-gbnf",["/usr/bin/python3",grammar_runner,o/(tag+"-GRAMMARS.json")])
  assert [ref(s/row["path"])for row in identity["source_inputs"]]==inputs and ref(extra)==extra_before
  assert [ref(p)for p in testfiles+[recognizer,grammar_runner]]==before and ([ref(actual/p)for p in actual_files]if actual else [])==raw_before
  report["finish_cases"]=json.loads((o/"FINISH-CASES.json").read_text());report["pair_cases"]=json.loads((o/"PAIR-CASES.json").read_text());report["labelled_cases"]=json.loads((o/"LABELLED-CASES.json").read_text())
  report["passed"]=True
 except Exception as e:report["error"]=repr(e);report["traceback"]=traceback.format_exc()
 (o/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n");print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":str(o/"RESULT.json")}),flush=True)
 return 0 if report["passed"]else 1
if __name__=="__main__":raise SystemExit(main())
