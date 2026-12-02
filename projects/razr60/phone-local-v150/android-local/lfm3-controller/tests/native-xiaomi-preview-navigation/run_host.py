#!/usr/bin/python3
import argparse,pathlib,json,hashlib,subprocess,time,os,traceback,importlib.util
BASE=pathlib.Path("/home/alex/hepta-razr-phone082-root31de-20261128-model-r3")
G=BASE/"canonical-run-r1/checks/native-xiaomi-detail-scroll"
GPIN="ef1ea2fb0a9a8429979faeddd09c1b33126fd54d339b71546b1608e987408e74"
ACTUAL=pathlib.Path("/home/alex/hepta-razr-ordinary078-20261128-model-r1/ordinary78-base-r1/live-sessions-reuse-r1/xiaomi-price-r1/collection-1795854673996819868/task/e7bdd58323f2406a8fe936bda1e5bf4d-native-ax.json")
def ref(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def verify(r):
 p=pathlib.Path(r["path"]);got=ref(p);assert got["sha256"]==r["sha256"],(p,"sha")
 for k in ("bytes","size"):
  if k in r:assert got["bytes"]==r[k],(p,"bytes")
 return got
def refs(v):
 if isinstance(v,dict):
  if isinstance(v.get("path"),str) and isinstance(v.get("sha256"),str):yield v
  for x in v.values():yield from refs(x)
 elif isinstance(v,list):
  for x in v:yield from refs(x)
p=argparse.ArgumentParser();p.add_argument("--source",required=True);p.add_argument("--output",required=True);p.add_argument("--java-home",required=True);p.add_argument("--json-jar",required=True);a=p.parse_args()
S=pathlib.Path(a.source).resolve();O=pathlib.Path(a.output).resolve();O.mkdir(exist_ok=False)
started=time.time();result={"schema":"hepta.xiaomi-preview-model-navigation.host.v1","all_pass":False,"phone_operations":0,"model_inference":False,"business_verified":False,"commands":[]}
try:
 gb=(G/"RESULT.json").read_bytes();assert hashlib.sha256(gb).hexdigest()==GPIN
 g=json.loads(gb);assert g["all_pass"] is True and all(c["exit_code"]==0 for c in g["commands"])
 baseline={}
 for r in refs(g):baseline[r["path"]]=verify(r)
 assert len(g["class_files"])==537
 result["actual_base_gate"]=ref(G/"RESULT.json");result["baseline_ref_count"]=len(baseline)
 assert ref(ACTUAL)["sha256"]=="c93acaaecf09c8b5e2c6dacdaff6db5b7ba0f4249699acafe5bb0f4c905177ce"
 oldroot=str(BASE/"repo");newroot=str(S);classes=O/"classes";classes.mkdir()
 argv=list(g["commands"][0]["argv"])
 argv[0]=str(pathlib.Path(a.java_home)/"bin/javac")
 argv=[str(classes) if x==str(G/"classes") else (newroot+x[len(oldroot):] if x.startswith(oldroot+"/") else x) for x in argv]
 argv[argv.index("-cp")+1]=a.json_jar
 # A test-only constructor fixture explicitly selects the independent profile
 # mode used by the real publisher. Original production constructors run;
 # transport/lifecycle remain synthetic, with no framework or phone claim.
 parent_fixture=S/"tests/xiaomi-profile/NativeProfileIdentityHostTest.java"
 fbefore=parent_fixture.read_text()
 fa="return new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(owner,target.packageName,Collections.singleton(target.packageName),target));"
 fb="return new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(owner,target.packageName,Collections.singleton(target.packageName),target),true);"
 assert fbefore.count(fa)==1
 fafter=fbefore.replace(fa,fb);assert fafter.replace(fb,fa)==fbefore
 generated=O/"fixture";generated.mkdir()
 fixture=generated/parent_fixture.name;fixture.write_text(fafter)
 argv=[str(fixture) if x==str(parent_fixture) else x for x in argv]
 result["independent_selection_fixture"]={"parent":ref(parent_fixture),"generated":ref(fixture),"before":fa,"after":fb,"whole_inverse":True,
     "android_broker_transport_synthetic":True,"public_framework_execution":False}
 for name in ["NativeXiaomiPreviewNavigation.java","NativeOrderPreviewManualFiles.java","NativeCtripCityProbe.java"]:
  argv.append(str(S/"src/org/trillionnium/hepta/local"/name))
 argv.append(str(S/"tests/native-xiaomi-preview-navigation/PreviewNavigationHostTest.java"))
 bootstrap_helper=S/"tests/background-session/prepare_fixture.py"
 bootstrap_ref=ref(bootstrap_helper);assert (bootstrap_ref["bytes"],bootstrap_ref["sha256"])==(30727,'7b1b66c4624aad271248322ab92244a3e7da15776a7ce12d08491faf0b628f8d'),"current complete bootstrap compiler helper"
 bootstrap_spec=importlib.util.spec_from_file_location("_current_navigation_bootstrap_compiler",bootstrap_helper)
 bootstrap_module=importlib.util.module_from_spec(bootstrap_spec);bootstrap_spec.loader.exec_module(bootstrap_module)
 bootstrap_files,bootstrap_boundary=bootstrap_module.bootstrap_legacy_compiler_closure(S,generated/"bootstrap-legacy",argv)
 argv += [str(path) for path in bootstrap_files]
 result["bootstrap_recovery_legacy_boundary"]=bootstrap_boundary
 inputs=[pathlib.Path(x) for x in argv if x.endswith(".java")]+[pathlib.Path(a.json_jar),pathlib.Path(a.java_home)/"bin/javac",pathlib.Path(a.java_home)/"bin/java"]
 # These complete caller files are reviewed source, not falsely reported as Android-compiled.
 caller=[S/"src/org/trillionnium/hepta/local"/x for x in ("LocalTaskController.java","HeptaAccessibilityService.java")]
 inputs+=caller+[parent_fixture,bootstrap_helper]
 inputs+= [ACTUAL,S/"tests/native-xiaomi-detail-mirror/detail-shape.json",pathlib.Path(__file__)]
 sources_before={str(x):ref(x) for x in inputs}
 result["inputs_before"]=list(sources_before.values())
 def run(name,cmd):
  t=time.monotonic()
  with (O/(name+".stdout")).open("wb") as stdout,(O/(name+".stderr")).open("wb") as stderr:
   e=dict(os.environ)
   for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONOPTIMIZE"):e.pop(k,None)
   rc=subprocess.run(cmd,cwd=S,env=e,stdin=subprocess.DEVNULL,stdout=stdout,stderr=stderr,timeout=120).returncode
  c={"name":name,"argv":cmd,"exit_code":rc,"seconds":time.monotonic()-t,"stdout":ref(O/(name+".stdout")),"stderr":ref(O/(name+".stderr"))};result["commands"].append(c);print(json.dumps({k:v for k,v in c.items() if k!="argv"}),flush=True);assert rc==0,name
 run("compile",argv)
 original=g["commands"][1]["argv"]
 java=[str(pathlib.Path(a.java_home)/"bin/java"),"-cp",str(classes)+":"+a.json_jar,"org.trillionnium.hepta.local.PreviewNavigationHostTest",
       str(S/"tests/native-xiaomi-detail-mirror/detail-shape.json"),str(S/"tests/native-xiaomi-product/fixtures"),
       original[6],str(O/"cases"),str(ACTUAL)]
 run("cases",java)
 cases=json.loads((O/"cases/CASES.json").read_bytes());assert cases["all_pass"] is True
 result["case_result"]=ref(O/"cases/CASES.json");result["cases"]=cases["cases"];result["case_count"]=cases["case_count"];result["assertions"]=cases["assertions"]
 # Recompile the exact original profile fixture, then execute the unchanged
 # prior 35-case body against the new production classes. The temporary true
 # selection used solely by the new file-publication case is not reused here.
 legacy_classes=O/"legacy-fixture-classes";legacy_classes.mkdir()
 run("original-fixture-compile",[str(pathlib.Path(a.java_home)/"bin/javac"),"--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror",
      "-cp",str(classes)+":"+a.json_jar,"-d",str(legacy_classes),str(parent_fixture)])
 legacy=[str(pathlib.Path(a.java_home)/"bin/java"),"-cp",str(legacy_classes)+":"+str(classes)+":"+a.json_jar,
         "org.trillionnium.hepta.local.DetailScrollHostTest",str(S/"tests/native-xiaomi-detail-mirror/detail-shape.json"),
         str(S/"tests/native-xiaomi-product/fixtures"),original[6],str(O/"original-cases")]
 run("original-cases",legacy)
 old_cases=json.loads((O/"original-cases/CASES.json").read_bytes())
 base_cases=json.loads(pathlib.Path(g["case_result"]["path"]).read_bytes())
 assert old_cases["all_pass"] is True and old_cases["case_names"]==base_cases["case_names"]
 assert old_cases["cases"]==base_cases["cases"] and old_cases["assertions"]==base_cases["assertions"]
 result["original_regression"]={"result":ref(O/"original-cases/CASES.json"),"cases":old_cases["cases"],"assertions":old_cases["assertions"],
      "same_case_names":True,"same_assertions":True,"original_profile_fixture_unchanged":True,"current_production_executed":True}
 result["original_fixture_classes"]=[ref(x) for x in sorted(legacy_classes.rglob("*.class"))]
 after={str(x):ref(x) for x in inputs};assert sources_before==after
 result["inputs_after"]=list(after.values());result["source_unchanged"]=True
 result["classes"]=[ref(x) for x in sorted(classes.rglob("*.class"))]
 result["actual_full_pure_production_compiled"]=["NativeAppSession","NativeAppDomain","NativeActionSnapshotCheck","NativeXiaomiPreviewNavigation","NativeOrderPreviewManualFiles"]
 result["controller_and_service_android_compiled"]=False
 result["caller_scope"]="full source and exact call-site derivation only; Android compilation remains a separate gate"
 result["all_pass"]=True
except Exception as e:
 result["error"]=repr(e);traceback.print_exc()
finally:
 result["started_epoch"]=started;result["finished_epoch"]=time.time();(O/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
 print(json.dumps({"all_pass":result["all_pass"],"result":ref(O/"RESULT.json"),"error":result.get("error")}),flush=True)
if not result["all_pass"]:raise SystemExit(1)
