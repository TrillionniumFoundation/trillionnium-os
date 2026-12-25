#!/usr/bin/env python3
"""Finite original Observation-constructor regression; no Phone/model/input."""
from pathlib import Path
import argparse,hashlib,json,subprocess,os,sys,time
a=argparse.ArgumentParser();a.add_argument("--inputs",required=True);a.add_argument("--out",required=True);a.add_argument("--compiled-app");n=a.parse_args()
I=json.loads(Path(n.inputs).read_text());O=Path(n.out);O.mkdir(mode=0o700,parents=True,exist_ok=False)
def pin(p):
 p=Path(p);b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def checked(r):
 p=Path(r["path"]);v=pin(p);assert all(v[k]==r[k] for k in ["bytes","sha256"]),str(p);return p
result={"schema":"hepta.grounded-click-menu.host-qualification.v1","passed":False,"Phone_operations":0,"model_requests":0,"steps":[]}
def save():(O/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
def run(name,cmd):
 t=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=180)
 (O/(name+".stdout")).write_bytes(r.stdout);(O/(name+".stderr")).write_bytes(r.stderr)
 result["steps"].append({"name":name,"argv":list(map(str,cmd)),"returncode":r.returncode,"seconds":round(time.monotonic()-t,3),"stdout":pin(O/(name+".stdout")),"stderr":pin(O/(name+".stderr"))});save()
 if r.returncode:raise RuntimeError(name+" failed: "+r.stderr.decode("utf-8","replace")[-6000:])
try:
 parent=checked(I["parent_jar"]);candidate=checked(I["candidate_source"]);harness=checked(I["harness"])
 ci=json.loads(checked(I["compiler_inputs"]).read_text())
 for row in ci["dependencies"].values():checked(row)
 java=checked(ci["tools"]["java"]);javac=checked(ci["tools"]["javac"])
 ports=[checked(p) for p in I["ports"]]
 java_flags=[java,"-Xmx384m","--add-opens=java.base/java.io=ALL-UNNAMED","--add-opens=java.base/sun.nio.ch=ALL-UNNAMED","-Dhost.uid="+str(os.getuid())]
 deps=ci["javac_dependency_order"];basecp=os.pathsep.join([str(parent)]+deps)
 patch=O/"production-classes";test=O/"test-classes";empty=O/"empty";patch.mkdir();test.mkdir();empty.mkdir()
 if n.compiled_app:
  target=Path(n.compiled_app);assert target.is_file();result["complete_jar"]=pin(target);expected=str(target)
 else:
  run("compile-original-candidate",[javac,"-J-Xmx768m","-encoding","UTF-8","-implicit:none","-sourcepath",empty,"-classpath",basecp,"-d",patch,candidate]);target=patch;expected=str(patch)
 cp=os.pathsep.join([str(target),str(parent)]+deps)
 run("compile-host-constructor-fixture",[javac,"-J-Xmx768m","-encoding","UTF-8","-implicit:none","-sourcepath",empty,"-classpath",cp,"-d",test,harness]+ports)
 main="org.trillionnium.hepta.local.GroundedClickMenuHost"
 if not n.compiled_app:
  run("baseline-offered-refused-replay",java_flags+["-cp",os.pathsep.join([str(test),basecp]),main,O/"baseline","baseline",parent,parent])
 run("candidate-original-constructor",java_flags+["-cp",os.pathsep.join([str(test),cp]),main,O/"candidate","candidate",target,target if n.compiled_app else parent])
 child=json.loads((O/"candidate/RESULT.json").read_text());assert child["passed"] and child["cases"]==5
 result.update({"passed":True,"cases":child["cases"],"checks":child["checks"],"candidate_result":pin(O/"candidate/RESULT.json"),"production_source_count_compiled":0 if n.compiled_app else 1,"all_other_production_from_full_jar":True})
except Exception as e:result["error"]=type(e).__name__+": "+str(e)
save();print(json.dumps({"passed":result["passed"],"result":pin(O/"RESULT.json"),"error":result.get("error")},ensure_ascii=False));sys.exit(0 if result["passed"] else 2)
