from pathlib import Path
import hashlib,json,subprocess,time,os,zipfile
BASE=Path(__file__).resolve().parent
OLD=Path("/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1")
NEW=Path("/home/qq/hepta-2817368e-integrated242-r1/build-r1")
CENSUS=Path("/home/qq/hepta-2817368e-phone-census-v1")
JDK=Path("/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin")
def pin(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
 out=BASE/"product242-regression-r1";out.mkdir()
 report={"schema":"hepta.window-show-owner-user-product242-regression.v1","passed":False,
 "phone_operations":0,"live_cleanup_proof":False,"original_failure_raw_captured":False,
 "production_classes_compiled_or_shadowed":False,
 "scope":"Unmodified complete actual240 JAR baseline and complete integrated242 JAR; only a same-package test harness is compiled. Fresh saved full snapshot plus explicitly synthetic cross-user cases.",
 "steps":[]}
 try:
  source=NEW/"source/src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java"
  original=OLD/"source/src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java"
  assert pin(original)["sha256"]=="96634417e4b650b7410343149f0f563b35071b2c572d8e6dfeadbd1d2cd4035f"
  assert pin(source)["sha256"]=="b95e3828c93b682c4fbaf286300ae0ade123848d04dd758d76cded2a27ae5d72"
  raw=[CENSUS/"wm-displays.txt",CENSUS/"wm-windows.txt"]
  expected=["749e5ca45b02b8c5f4285e741cd42a1c41b860fcb39fadfddd81b46ec53a9ddc","a7b6bcf5eed26c533d51ee87db565fc8cb2135ed387b4bd4701d40bb30d366ff"]
  for p,h in zip(raw,expected):assert pin(p)["sha256"]==h
  oldjar=OLD/"compiled-app.jar";newjar=NEW/"compiled-app.jar";test=BASE/"test/WindowUserRegression.java"
  report["inputs"]=[pin(p) for p in [original,source,oldjar,newjar,test,*raw]]
  names=["org/trillionnium/hepta/background/PublicRetiredForeignWindows.class","org/trillionnium/hepta/background/PublicRetiredForeignWindows$WindowRow.class","org/trillionnium/hepta/background/ProfileTaskPolicy$Refusal.class"]
  report["product_class_sha256"]={}
  for label,jar in [("actual240",oldjar),("integrated242",newjar)]:
   with zipfile.ZipFile(jar) as z:
    report["product_class_sha256"][label]={n:hashlib.sha256(z.read(n)).hexdigest() for n in names}
    report[label+"_class_count"]=sum(n.endswith(".class") for n in z.namelist())
  assert report["actual240_class_count"]==report["integrated242_class_count"]==1743
  assert report["product_class_sha256"]["actual240"][names[2]]==report["product_class_sha256"]["integrated242"][names[2]]
  fixture=out/"test-classes";empty=out/"empty-sourcepath"
  fixture.mkdir();empty.mkdir()
  def stage(name,args):
   t=time.monotonic();r=subprocess.run(list(map(str,args)),capture_output=True,timeout=90,cwd=BASE)
   so=out/(name+".stdout");se=out/(name+".stderr");so.write_bytes(r.stdout);se.write_bytes(r.stderr)
   report["steps"].append({"name":name,"exit_code":r.returncode,"seconds":time.monotonic()-t,"stdout":pin(so),"stderr":pin(se),"argv":list(map(str,args))})
   if r.returncode:raise RuntimeError(name+" failed: "+r.stderr.decode(errors="replace")[-2000:])
  stage("compile-fixture",[JDK/"javac","--release","8","-encoding","UTF-8","-proc:none","-implicit:none","-sourcepath",empty,"-cp",newjar,"-d",fixture,test])
  report["fixture_classes"]=[pin(p) for p in sorted(fixture.rglob("*.class"))]
  assert report["fixture_classes"]
  assert all(Path(row["path"]).name.startswith("WindowUserRegression") for row in report["fixture_classes"])
  report["class_origin_checks"]={}
  for mode,jar in [("baseline",oldjar),("candidate",newjar)]:
   log=out/(mode+".class-load.log")
   stage("run-"+mode,[JDK/"java","-Xmx256m","-Xlog:class+load=info:file="+str(log),"-cp",str(fixture)+os.pathsep+str(jar),"org.trillionnium.hepta.background.WindowUserRegression",mode,*raw])
   text=(out/("run-"+mode+".stdout")).read_text()
   assert "RESULT mode="+mode+" cases=15 " in text
   origins=[]
   for name in names:
    cls=name[:-6].replace("/",".");lines=[line for line in log.read_text().splitlines() if " "+cls+" source: " in line]
    assert len(lines)==1 and lines[0].endswith("file:"+str(jar)),(cls,lines)
    origins.append({"class":cls,"origin":str(jar),"class_load_line":lines[0]})
   report["class_origin_checks"][mode]={"passed":True,"classes":origins,"log":pin(log)}
  for item in report["inputs"]:assert pin(Path(item["path"]))==item
  report["passed"]=True
 except Exception as e:report["failure"]=type(e).__name__+": "+str(e)
 (out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
 print(json.dumps({"passed":report["passed"],"result":pin(out/"RESULT.json"),"failure":report.get("failure")}))
 return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
