#!/usr/bin/env python3
"""Host-only pair-identity regression over complete current production Java."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,traceback,zipfile

def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","output","java-home","android-jar","json-jar","compile-only-jar","ocr-java-dir","baseline-apk","baseline-app-jar","baseline-build-receipt"):ap.add_argument("--"+n,type=Path,required=True)
 ap.add_argument("--actual-fixtures",type=Path);a=ap.parse_args()
 s=a.source.resolve(strict=True);o=a.output.resolve();jdk=a.java_home.resolve(strict=True)
 assert not o.exists() and o!=s and s not in o.parents
 baseline=json.loads(a.baseline_build_receipt.read_text());assert baseline["passed"] and baseline["version_code"]==130
 assert ref(a.baseline_app_jar)["sha256"]==baseline["compiled_app"]["sha256"]
 assert ref(a.baseline_apk)["sha256"]==baseline["apk"]["sha256"]
 with zipfile.ZipFile(a.baseline_apk)as z:identity=json.loads(z.read("assets/hepta-build-identity.json"))
 changed=[];inputs=[]
 for row in identity["source_inputs"]:
  p=s/row["path"];r=ref(p);inputs.append(r)
  if r["sha256"]!=row["sha256"]:changed.append(row["path"])
 expected=["src/org/trillionnium/hepta/local/"+n+".java"for n in ("NotesCompletionEvidence","NotesTitleEvidence","TaskCompletionGate")]
 assert sorted(changed)==sorted(expected),changed
 jars=[a.json_jar.resolve(strict=True),a.android_jar.resolve(strict=True),a.compile_only_jar.resolve(strict=True)]
 assert ref(jars[0])["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
 pins=json.loads((s/"native/calendar-ocr-runtime-pins.json").read_text())
 for row in pins["java_jars"]:
  p=a.ocr_java_dir/Path(row["path"]).name
  assert ref(p)["sha256"]==row["sha256"] and p.stat().st_size==row["bytes"];jars.append(p)
 with zipfile.ZipFile(jars[2])as z:assert set(z.namelist())=={"android/view/InputWindowHandle.class","android/window/WindowInfosListener.class","android/window/WindowInfosListener$DisplayInfo.class"}
 tests=Path(__file__).resolve().parent
 testfiles=[tests/"NotesPairHostTest.java",tests/"NotesPairActualReplay.java",s/"tests/notes-owner-intent/NotesOwnerIntentHostTest.java",s/"tests/notes-labelled-owner/NotesLabelledOwnerHostTest.java"]
 o.mkdir(parents=True);classes=o/"classes";classes.mkdir();before=[ref(p)for p in testfiles]
 report={"schema":"hepta.notes-pair-qualification.v1","passed":False,"phone_operations":0,"native_model_executed":False,"business_verified":False,"source_changes":changed,"source_inputs":inputs,"test_inputs":before,"stages":[]}
 env=dict(os.environ);env["JAVA_HOME"]=str(jdk);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin";env["PYTHONDONTWRITEBYTECODE"]="1"
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONHOME"):env.pop(k,None)
 def run(name,argv):
  argv=list(map(str,argv));t=time.monotonic();p=subprocess.run(argv,cwd=o,env=env,capture_output=True,timeout=240)
  (o/(name+".stdout")).write_bytes(p.stdout);(o/(name+".stderr")).write_bytes(p.stderr)
  report["stages"].append({"name":name,"argv":argv,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-t,"stdout":ref(o/(name+".stdout")),"stderr":ref(o/(name+".stderr"))})
  print(json.dumps({"stage":name,"exit_code":p.returncode}),flush=True)
  if p.returncode:raise RuntimeError(name+": "+p.stderr.decode(errors="replace")[-7000:]+p.stdout.decode(errors="replace")[-2000:])
 try:
  cp=os.pathsep.join(map(str,jars));java=sorted((s/"src").rglob("*.java"))
  run("compile-all-current-production",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",classes,*java,*testfiles])
  report["production_java_files"]=len(java)
  current_cp=str(classes)+os.pathsep+cp
  run("pair-synthetic-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesPairHostTest",o/"PAIR-CASES.json"])
  run("existing-notes-owner-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesOwnerIntentHostTest"])
  run("existing-labelled-owner-cases",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesLabelledOwnerHostTest",o/"LABELLED-CASES.json","candidate"])
  if a.actual_fixtures:
   actual=a.actual_fixtures.resolve(strict=True);names=("owner.json","step-01-action.json","step-01-before.json","step-01-after.json")
   raw_before=[ref(actual/n)for n in names];report["private_actual_inputs"]=raw_before
   original=o/"original-replay-classes";original.mkdir()
   baseline_cp=str(a.baseline_app_jar)+os.pathsep+cp
   run("compile-original-replay-only",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",baseline_cp,"-d",original,tests/"NotesPairActualReplay.java"])
   run("original130-actual-replay",[jdk/"bin/java","-cp",str(original)+os.pathsep+baseline_cp,"org.trillionnium.hepta.local.NotesPairActualReplay",actual,o/"ORIGINAL-ACTUAL.json","original"])
   run("candidate131-actual-replay",[jdk/"bin/java","-cp",current_cp,"org.trillionnium.hepta.local.NotesPairActualReplay",actual,o/"CANDIDATE-ACTUAL.json","candidate"])
   assert [ref(actual/n)for n in names]==raw_before
  assert [ref(s/row["path"])for row in identity["source_inputs"]]==inputs and [ref(p)for p in testfiles]==before
  report["pair_cases"]=json.loads((o/"PAIR-CASES.json").read_text());report["labelled_cases"]=json.loads((o/"LABELLED-CASES.json").read_text());report["passed"]=True
 except Exception as e:report["error"]=repr(e);report["traceback"]=traceback.format_exc()
 (o/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n");print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":str(o/"RESULT.json")}),flush=True)
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
