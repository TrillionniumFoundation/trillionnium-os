#!/usr/bin/env python3
"""Current catalogue and Mobi startup semantics against an explicit compiled application."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time
def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser()
 for n in ("java-home","compiled-app","json-jar","android-jar","output"):ap.add_argument("--"+n,type=Path,required=True)
 ap.add_argument("--compiled-app-sha256",required=True)
 a=ap.parse_args();jdk=a.java_home.resolve(strict=True);app=a.compiled_app.resolve(strict=True);j=a.json_jar.resolve(strict=True);android=a.android_jar.resolve(strict=True);out=a.output.resolve()
 assert ref(app)["sha256"]==a.compiled_app_sha256
 assert ref(j)["sha256"]=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
 assert not out.exists();out.mkdir();classes=out/"classes";classes.mkdir()
 tests=[Path(__file__).resolve().parent/n for n in ("CurrentProfileCatalogueHostTest.java","CurrentMobiStartupTerminalHostTest.java")]
 inputs=[ref(p)for p in [app,j,android,*tests]]
 report={"schema":"hepta.current-contract-regression.v1","passed":False,"compiled_app":ref(app),"inputs":inputs,"phone_operations":0,"native_model_executed":False,"production_overridden":False,"old_fixtures_modified":False,"stages":[]}
 env=dict(os.environ)
 for key in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(key,None)
 cp=os.pathsep.join(map(str,[app,j,android]))
 runs=[("compile",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",classes,*tests])]
 for name,cls in (("catalogue","CurrentProfileCatalogueHostTest"),("mobi-startup","CurrentMobiStartupTerminalHostTest")):
  runs.append((name,[jdk/"bin/java","-cp",str(classes)+os.pathsep+cp,"org.trillionnium.hepta.local."+cls,out/(name+".json")]))
 for name,argv in runs:
  start=time.monotonic();p=subprocess.run(list(map(str,argv)),capture_output=True,env=env,timeout=120)
  (out/(name+".stdout")).write_bytes(p.stdout);(out/(name+".stderr")).write_bytes(p.stderr)
  report["stages"].append({"name":name,"argv":list(map(str,argv)),"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,"stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
  if p.returncode:report["error"]=name+" failed";break
 else:report["passed"]=True
 assert [ref(p)for p in [app,j,android,*tests]]==inputs
 report["inputs_unchanged"]=True
 for name in ("catalogue","mobi-startup"):
  if(out/(name+".json")).exists():report[name]=json.loads((out/(name+".json")).read_text())
 (out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
 print(json.dumps({k:v for k,v in report.items()if k not in ("inputs","stages")}))
 return 0 if report["passed"]else 1
if __name__=="__main__":raise SystemExit(main())
