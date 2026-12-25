#!/usr/bin/env python3
"""Run the three unchanged cancellation harnesses against one complete production JAR."""
import argparse,hashlib,json,os,stat,subprocess,sys,traceback
from pathlib import Path
def need(ok,why):
 if not ok:raise RuntimeError(why)
def pin(p):
 p=Path(p);s=p.lstat();need(stat.S_ISREG(s.st_mode) and s.st_nlink==1,"regular input")
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def fixed(q):
 b=Path(q["path"]).read_bytes();need(pin(q["path"])==q,"pin "+q["path"]);return b
def save(p,v):
 b=v if isinstance(v,bytes) else (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode()
 with Path(p).open("xb") as f:f.write(b)
 return pin(p)
def main():
 ap=argparse.ArgumentParser();ap.add_argument("--inputs",required=True);ap.add_argument("--inputs-sha",required=True);a=ap.parse_args()
 ip=Path(a.inputs);need(pin(ip)["sha256"]==a.inputs_sha,"input SHA");I=json.loads(fixed(pin(ip)))
 need(I["schema"]=="hepta.nonwarm591.full-jar-qualification-inputs.v1","schema")
 out=Path(I["output"]);out.mkdir();steps=[];refs=[I["compiled_app"],I["compiler_inputs"],I["build_result"],I["source_manifest"]]+I["harnesses"]
 result=dict(schema="hepta.nonwarm591.full-jar-qualification.v1",passed=False,production_overlay=False,phone_operations=0,model_executions=0,android_native_force_executions=0,commands=steps)
 try:
  build=json.loads(fixed(I["build_result"]));need(build["passed"] and build["compiled_app"]==I["compiled_app"] and build["source_manifest"]==I["source_manifest"],"one complete build")
  ci=json.loads(fixed(I["compiler_inputs"]));refs+=list(ci["dependencies"].values())+[ci["tools"]["java"],ci["tools"]["javac"]]
  for q in refs:fixed(q)
  classes=out/"classes";classes.mkdir();empty=out/"empty-source";empty.mkdir()
  jar=I["compiled_app"]["path"];deps=ci["javac_dependency_order"];cp=os.pathsep.join([jar]+deps)
  def run(name,argv):
   argv=list(map(str,argv));r=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=90)
   steps.append(dict(name=name,argv=argv,exit_code=r.returncode,stdout=save(out/(name+".stdout"),r.stdout),stderr=save(out/(name+".stderr"),r.stderr)))
   need(r.returncode==0,name+" original assertion failed");return r.stdout
  run("compile-harnesses",[ci["tools"]["javac"]["path"],"-source","8","-target","8","-proc:none","-implicit:none","-sourcepath",empty,"-encoding","UTF-8","-cp",cp,"-d",classes]+[q["path"] for q in I["harnesses"]])
  compiled=sorted(p.relative_to(classes).as_posix() for p in classes.rglob("*.class"))
  need(compiled,"harness membership")
  families={"NonwarmOwnedCancellationHost","NonwarmLateHelperHost","OwnedWorkerForceHost"}
  need(all(p.rsplit("/",1)[-1].split("$")[0].removesuffix(".class") in families for p in compiled),"no production overlay")
  base=[ci["tools"]["java"]["path"],"-cp",os.pathsep.join([str(classes),jar]+deps)]
  specs=[("single-request","NonwarmOwnedCancellationHost",[jar,jar,sys.executable],21,82),
         ("original-warm","OwnedWorkerForceHost",[],9,56),
         ("late-helper","NonwarmLateHelperHost",[jar,sys.executable],1,16)]
  groups={}
  for name,main,args,cases,checks in specs:
   row=json.loads(run(name,base+["org.trillionnium.hepta.local."+main]+args))
   need(row["passed"] is True and row["cases"]==cases and row["checks"]==checks,"unchanged "+name+" result")
   groups[name]=row
  for q in refs:fixed(q)
  result.update(passed=True,compiled_app=I["compiled_app"],source_manifest=I["source_manifest"],groups=groups,
                cases=31,checks=154,controlled_host_children=3,readset=refs,harness_classes=compiled,
                actual_android_or_model_execution=False,original_harnesses_unchanged=True)
 except BaseException as e:result.update(error=repr(e),traceback=traceback.format_exc())
 q=save(out/"RESULT.json",result);print(json.dumps(dict(passed=result["passed"],result=q,error=result.get("error"))),flush=True);return 0 if result["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
