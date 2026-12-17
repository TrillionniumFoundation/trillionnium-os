#!/usr/bin/python3
"""Run app-name regression tests against the actual complete 266 product JAR."""
import hashlib,json,os,pathlib,subprocess,sys,time,zipfile
ROOT=pathlib.Path(__file__).resolve().parents[3]
BASE=pathlib.Path("/home/qq/hepta-71b9-production264-r1")
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=sha(b))
def need(v,m):
 if not v:raise RuntimeError(m)
def main():
 out=ROOT/"validation-app-clause";out.mkdir(mode=0o700)
 jar=ROOT/"build/compiled-app.jar";product=ref(jar)
 build=json.loads((ROOT/"build/RESULT.json").read_text())
 need(build["passed"] and build["compiled_app"]==product and build["version_code"]==266,"actual product required")
 lock=json.loads((BASE/"CLOSURE.json").read_text());tools=lock["external_tools"]
 deps=[BASE/n for n in lock["compiler_dependencies"]]
 for p in deps:need(ref(p)["sha256"]==lock["retained_files"][str(p.relative_to(BASE))]["sha256"],"dependency changed")
 java=pathlib.Path(tools["java"]["path"]);javac=pathlib.Path(tools["javac"]["path"])
 for n,p in (("java",java),("javac",javac)):need(ref(p)["sha256"]==tools[n]["sha256"],"JDK changed")
 source=ROOT/"source/tests/app-clause266/GeneralAppClause266Test.java"
 cls=out/"test-classes";cls.mkdir()
 jsondep=next(p for p in deps if p.name=="json-20240303.jar")
 cp=os.pathsep.join(map(str,[jsondep,jar]+[p for p in deps if p!=jsondep]))
 steps=[];report=dict(schema="hepta.final266.app-clause-validation.v1",passed=False,compiled_app=product,production_classes_shadowed=False,phone_operations=0,steps=steps,test_source=ref(source))
 def run(name,args):
  p=subprocess.run(list(map(str,args)),capture_output=True,timeout=60)
  a=out/(name+".stdout");b=out/(name+".stderr");a.write_bytes(p.stdout);b.write_bytes(p.stderr)
  steps.append(dict(name=name,returncode=p.returncode,stdout=ref(a),stderr=ref(b)))
  need(p.returncode==0,name+" failed");return p.stdout
 try:
  run("compile-test",[javac,"--release","8","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp,"-d",cls,source])
  with zipfile.ZipFile(jar) as z:names=set(z.namelist())
  shadow=[str(p.relative_to(cls)) for p in cls.rglob("*.class") if str(p.relative_to(cls)) in names]
  need(not shadow,"test shadows product")
  log=out/"class-load.log"
  raw=run("test-final-product-classes",[java,"-Xlog:class+load=info:file="+str(log),"-cp",str(cls)+os.pathsep+cp,"org.trillionnium.hepta.local.GeneralAppClause266Test"])
  r=json.loads(raw);need(r["status"]=="PASSED" and r["case_count"]==35 and r["assertions"]==85,"regression cohort differs")
  lines=log.read_text().splitlines()
  expected="org.trillionnium.hepta.local.GeneralAppAutoSelection source: "+jar.as_uri()
  need(any(expected in x for x in lines),"actual product class origin missing")
  need(ref(jar)==product,"product changed")
  report.update(passed=True,case_count=r["case_count"],assertions=r["assertions"],result=r,class_origins=ref(log),fixture_classes_shadowing_product=shadow)
 except Exception as e:
  import traceback
  report.update(error=str(e),traceback=traceback.format_exc())
 (out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2,sort_keys=True)+"\n")
 print(json.dumps(dict(passed=report["passed"],result=ref(out/"RESULT.json"),error=report.get("error"))))
 return 0 if report["passed"] else 1
if __name__=="__main__":sys.exit(main())
