#!/usr/bin/env python3
"""Host-only exact Notes parser/router regression over current production source."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,traceback,xml.etree.ElementTree as ET,zipfile

def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("source","output","java-home","android-jar","json-jar","compile-only-jar","ocr-java-dir"):ap.add_argument("--"+n,required=True,type=Path)
 ap.add_argument("--notes-source",type=Path);ap.add_argument("--actual-preferences-xml",type=Path);ap.add_argument("--expect-original-rejection",action="store_true")
 a=ap.parse_args();s=a.source.resolve(strict=True);o=a.output.resolve();jdk=a.java_home.resolve(strict=True)
 assert not o.exists() and s not in o.parents and o!=s
 assert not a.expect_original_rejection or a.actual_preferences_xml
 jars=[a.json_jar.resolve(strict=True),a.android_jar.resolve(strict=True),a.compile_only_jar.resolve(strict=True)]
 assert ref(jars[0])["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
 pin=json.loads((s/"native/calendar-ocr-runtime-pins.json").read_text())
 for item in pin["java_jars"]:
  p=(a.ocr_java_dir/Path(item["path"]).name).resolve(strict=True);r=ref(p)
  assert r["bytes"]==item["bytes"] and r["sha256"]==item["sha256"];jars.append(p)
 with zipfile.ZipFile(jars[2])as z:
  assert set(z.namelist())=={"android/view/InputWindowHandle.class","android/window/WindowInfosListener.class","android/window/WindowInfosListener$DisplayInfo.class"}
 src=a.notes_source.resolve(strict=True) if a.notes_source else s/"src/org/trillionnium/hepta/local/NotesOwnerIntent.java"
 test=Path(__file__).with_name("NotesLabelledOwnerHostTest.java")
 o.mkdir(parents=True);classes=o/"classes";classes.mkdir()
 before=[ref(p)for p in sorted((s/"src").rglob("*.java"))]+[ref(src),ref(test)]
 report={"schema":"hepta.notes-labelled-owner-qualification.v1","passed":False,"phone_operations":0,"android_runtime":False,
         "ui_start_observed":False,"business_verified":False,"grants_dispatch_authority":False,"inputs_before":before,
         "compiler":ref(jdk/"bin/javac"),"classpath":[ref(p)for p in jars],"stages":[]}
 env=dict(os.environ);env["JAVA_HOME"]=str(jdk);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin"
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(k,None)
 def run(name,args):
  args=list(map(str,args));start=time.monotonic();p=subprocess.run(args,env=env,cwd=o,capture_output=True,timeout=240)
  (o/(name+".stdout")).write_bytes(p.stdout);(o/(name+".stderr")).write_bytes(p.stderr)
  report["stages"].append({"name":name,"argv":args,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,
                          "stdout":ref(o/(name+".stdout")),"stderr":ref(o/(name+".stderr"))})
  print(json.dumps({"stage":name,"exit_code":p.returncode}),flush=True)
  if p.returncode:raise RuntimeError(name+": "+p.stderr.decode(errors="replace")[-8000:])
 try:
  cp=os.pathsep.join(map(str,jars))
  run("compile-current-closure",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-sourcepath",s/"src","-d",classes,src,test])
  args=[jdk/"bin/java","-cp",str(classes)+os.pathsep+cp,"org.trillionnium.hepta.local.NotesLabelledOwnerHostTest",o/"CASES.json","original"if a.expect_original_rejection else "candidate"]
  if a.actual_preferences_xml:
   raw=a.actual_preferences_xml.resolve(strict=True);old=ref(raw);root=ET.parse(raw).getroot()
   entries=[e for e in root if e.tag=="string"and e.attrib.get("name")=="settings"]
   assert root.tag=="map"and len(entries)==1 and entries[0].text
   value=entries[0].text;p=o/"actual-saved-settings.json";p.write_text(value,encoding="utf-8");args.append(p)
   report["actual_preferences_xml"]=old;report["actual_saved_settings"]=ref(p)
  run("parser-and-router-cases",args)
  report["cases"]=json.loads((o/"CASES.json").read_text());assert report["cases"]["passed"]
  if a.actual_preferences_xml:assert ref(raw)==old
  report["inputs_after"]=[ref(p)for p in sorted((s/"src").rglob("*.java"))]+[ref(src),ref(test)]
  assert before==report["inputs_after"]
  report["passed"]=True
 except Exception as e:report["error"]=repr(e);report["traceback"]=traceback.format_exc()
 with (o/"RESULT.json").open("x")as f:json.dump(report,f,indent=2);f.write("\n")
 print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":str(o/"RESULT.json")}),flush=True)
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
