#!/usr/bin/env python3
"""Host-only native context-failure diagnosis and retained lifecycle regression."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,traceback,zipfile

def need(value,message):
 if not value:raise RuntimeError(message)
def java_block(text,anchor):
    need(text.count(anchor)==1,"nonunique extraction anchor "+anchor)
    start=text.index(anchor);brace=text.index("{",start);depth=0;quote=None;escape=False;line=False;block=False;i=brace
    while i<len(text):
        c=text[i];n=text[i+1] if i+1<len(text) else ""
        if line:
            if c=="\n":line=False
        elif block:
            if c=="*" and n=="/":block=False;i+=1
        elif quote:
            if escape:escape=False
            elif c=="\\":escape=True
            elif c==quote:quote=None
        elif c=="/" and n=="/":line=True;i+=1
        elif c=="/" and n=="*":block=True;i+=1
        elif c in "\"'":quote=c
        elif c=="{":depth+=1
        elif c=="}":
            depth-=1
            if depth==0:return text[start:i+1]
        i+=1
    raise RuntimeError("unclosed production block")

def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","baseline-source","output","java-home","android-jar","json-jar","compile-only-jar","ocr-java-dir","baseline-build-receipt","legacy-tests-source"):
  ap.add_argument("--"+n,type=Path,required=True)
 ap.add_argument("--actual-fixture",type=Path);ap.add_argument("--actual-sequence",type=int);ap.add_argument("--actual-accepted",type=int)
 a=ap.parse_args();s=a.source.resolve(strict=True);base=a.baseline_source.resolve(strict=True);old=a.legacy_tests_source.resolve(strict=True);o=a.output.resolve();jdk=a.java_home.resolve(strict=True)
 need(not o.exists()and o!=s and s not in o.parents,"new output required");o.mkdir()
 before=[];report={"schema":"hepta.native-context-failure-qualification.v1","passed":False,"phone_operations":0,"native_model_executed":False,"android_private_file_io_executed":False,"business_verified":False,"stages":[]}
 def take(p):
  p=p.resolve(strict=True);r=ref(p);before.append(r);return p.read_bytes()
 def run(name,argv,timeout=240):
  argv=list(map(str,argv));start=time.monotonic();p=subprocess.run(argv,cwd=o,env=env,capture_output=True,timeout=timeout)
  (o/(name+".stdout")).write_bytes(p.stdout);(o/(name+".stderr")).write_bytes(p.stderr)
  report["stages"].append({"name":name,"argv":argv,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,"stdout":ref(o/(name+".stdout")),"stderr":ref(o/(name+".stderr"))})
  print(json.dumps({"stage":name,"exit_code":p.returncode}),flush=True)
  if p.returncode:raise RuntimeError(name+": "+p.stderr.decode(errors="replace")[-7000:]+p.stdout.decode(errors="replace")[-2000:])
 env=dict(os.environ);env["JAVA_HOME"]=str(jdk);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin";env["PYTHONDONTWRITEBYTECODE"]="1"
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONHOME"):env.pop(k,None)
 try:
  baseline=json.loads(take(a.baseline_build_receipt));need(baseline["passed"]and baseline["version_code"]==132,"actual132 baseline")
  changes=[]
  for row in baseline["source_inputs"]:
   p=s/row["path"];b=take(p)
   if hashlib.sha256(b).hexdigest()!=row["sha256"]:changes.append(row["path"])
   need(ref(base/row["path"])["sha256"]==row["sha256"],"baseline source changed "+row["path"])
  engineRel="src/org/trillionnium/hepta/local/LocalModelEngine.java"
  need(changes==[engineRel],"only engine changed among baseline inputs")
  package=s/"src/org/trillionnium/hepta/local";helper=package/"NativeContextBudgetFailure.java";take(helper)
  engine=(s/engineRel).read_text();previous=take(base/engineRel).decode()
  report["unchanged_production_predicates"]={}
  for anchor in ("private static boolean nativeBudgetValid(","private boolean currentSdkFailureOwner(","private SdkExceptionFailure readSdkFailure(",
                 "private boolean sdkFailureCleanupBound(","private static boolean cancelledSdkCleanupBound(","private static long exactReceiptInteger("):
   b=java_block(previous,anchor);c=java_block(engine,anchor);need(b==c,"unchanged predicate "+anchor)
   report["unchanged_production_predicates"][anchor]={"sha256":hashlib.sha256(c.encode()).hexdigest(),"bytes":len(c.encode())}
  start='            boolean binding = (task==null?';end='            put(receipt, "native_result_binding_valid", binding);'
  b=previous[previous.index(start):previous.index(end,previous.index(start))]
  c=engine[engine.index(start):engine.index(end,engine.index(start))];need(b==c,"success-only binding changed")
  report["unchanged_production_predicates"]["success_only_binding"]={"sha256":hashlib.sha256(c.encode()).hexdigest(),"bytes":len(c.encode())}
  handle=java_block(engine,"public static final class RunHandle {")
  first='            boolean callerCancellation=h.callerCancellationRequested();'
  last='            try{\n                ActivityManager.MemoryInfo after=memoryInfo();'
  need(engine.count(first)==1 and engine.count(last)==1,"actual classification anchors")
  classification=engine[engine.index(first):engine.index(last,engine.index(first))]
  put=java_block(engine,"private static void put(");sha=java_block(engine,"private static String sha256(")
  rawHash=[line for line in engine.splitlines()if 'put(receipt, "raw_text_sha256_read",'in line];need(len(rawHash)==1,"one actual raw hash line")
  wrapper='''package org.trillionnium.hepta.local;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.JSONObject;
import org.trillionnium.hepta.local.LocalModelEngine.RuntimeGeneration;
final class RunHandleFixture {
'''+handle+'''
 static RunHandle handle(String id,RunHandle owner){return new RunHandle(id,owner);}
 static void internalCleanup(RunHandle handle){handle.cancelForFailure();}
 static void requestOnly(RunHandle handle){handle.requestCancellationOnly();}
 static boolean caller(RunHandle handle){return handle.callerCancellationRequested();}
 static JSONObject classify(RunHandle h,SdkExceptionFailure proof)throws Exception{return classify(h,proof,null);}
 static JSONObject classify(RunHandle h,SdkExceptionFailure failedSdkProof,NativeContextBudgetFailure contextBudgetFailure)throws Exception{
  boolean complete=false;String status="cancelled",error="original wrapper failure",raw="";JSONObject receipt=new JSONObject();
'''+classification+rawHash[0]+'''
  receipt.put("status",status).put("error",error).put("inference_completed",complete);return receipt;
 }
'''+put+'\n'+sha+'\n}\n'
  generated=o/"RunHandleFixture.java";generated.write_text(wrapper)
  report["actual_engine_blocks"]={name:{"bytes":len(text.encode()),"sha256":hashlib.sha256(text.encode()).hexdigest()}for name,text in {"RunHandle":handle,"classification":classification,"put":put,"sha":sha}.items()}
  report["runtime_generation_type"]="real full production nested type, no replacement Snapshot/Android IO class"
  jars=[a.json_jar.resolve(strict=True),a.android_jar.resolve(strict=True),a.compile_only_jar.resolve(strict=True)]
  need(ref(jars[0])["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed","JSON jar")
  pins=json.loads((s/"native/calendar-ocr-runtime-pins.json").read_text())
  for row in pins["java_jars"]:
   p=a.ocr_java_dir/Path(row["path"]).name;r=ref(p);need(r["sha256"]==row["sha256"]and r["bytes"]==row["bytes"],"OCR pin");jars.append(p)
  with zipfile.ZipFile(jars[2])as z:need(set(z.namelist())=={"android/view/InputWindowHandle.class","android/window/WindowInfosListener.class","android/window/WindowInfosListener$DisplayInfo.class"},"compile-only framework declarations")
  sdkTest=old/"tests/sdk-exception-failure-audit";fixtures=sdkTest/"fixtures";provenance=json.loads(take(fixtures/"PROVENANCE.json"))
  need(provenance["original_bytes_unchanged"]is True,"retained original SDK fixtures")
  for row in provenance["files"]:
   need(Path(row["name"]).name==row["name"],"fixture basename")
   raw=take(fixtures/row["name"]);need(len(raw)==row["bytes"]and hashlib.sha256(raw).hexdigest()==row["sha256"],"SDK fixture changed")
  tests=[Path(__file__).resolve().parent/"NativeContextBudgetFailureHostTest.java",old/"tests/BudgetHostTest.java",sdkTest/"SdkExceptionFailureHostTest.java"]
  for p in tests:take(p)
  actual_args=[]
  if a.actual_fixture:
   need(a.actual_sequence is not None and a.actual_accepted is not None,"archived original sequence/accounting required")
   for name in ("native-result.json","app-receipt.json","prompt.txt","system.txt","grammar.gbnf"):take(a.actual_fixture/name)
   actual_args=[a.actual_fixture,o/"ACTUAL.json",str(a.actual_sequence),str(a.actual_accepted)]
  java=sorted((s/"src").rglob("*.java"));need(len(java)==265,"all265 production Java");report["production_java_files"]=len(java)
  cp=os.pathsep.join(map(str,jars));classes=o/"classes";classes.mkdir()
  run("compile-all-production-and-tests",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",classes,*java,*tests,generated])
  classpath=str(classes)+os.pathsep+cp
  run("context-diagnosis-cases",[jdk/"bin/java","-cp",classpath,"org.trillionnium.hepta.local.NativeContextBudgetFailureHostTest",o/"CASES.json",*actual_args])
  run("retained-budget-projection",[jdk/"bin/java","-cp",classpath,"BudgetHostTest"])
  run("retained-sdk-exception-lifecycle",[jdk/"bin/java","-cp",classpath,"org.trillionnium.hepta.local.SdkExceptionFailureHostTest",fixtures,o/"SDK-CASES.json","/usr/bin/python3"])
  report["cases"]=json.loads((o/"CASES.json").read_text());report["sdk_cases"]=json.loads((o/"SDK-CASES.json").read_text())
  need(report["cases"]["passed"]and report["sdk_cases"]["all_pass"],"focused cases")
  if a.actual_fixture:report["actual"]=json.loads((o/"ACTUAL.json").read_text());need(report["actual"]["passed"],"actual failure replay")
  report["inputs_unchanged"]=all(ref(Path(row["path"]))==row for row in before);need(report["inputs_unchanged"],"inputs changed")
  report["source_changes_vs132"]=changes+[str(helper.relative_to(s))];report["passed"]=True
 except Exception as e:report["error"]=repr(e);report["traceback"]=traceback.format_exc()
 report["inputs"]=before;(o/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
 summary={k:report.get(k)for k in ("schema","passed","error","production_java_files","source_changes_vs132","cases","sdk_cases","actual","unchanged_production_predicates","inputs_unchanged","phone_operations","native_model_executed","android_private_file_io_executed","business_verified")}
 summary["stages"]=[{"name":r["name"],"exit_code":r["exit_code"]}for r in report["stages"]]
 (o/"SUMMARY.json").write_text(json.dumps(summary,indent=2)+"\n")
 print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":str(o/"RESULT.json")}),flush=True)
 return 0 if report["passed"]else 1
if __name__=="__main__":raise SystemExit(main())
