from pathlib import Path
import json,hashlib,subprocess,os,time,traceback,zlib,struct,sys,importlib.util
import argparse
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import host_external_inputs as _host_inputs
ap=argparse.ArgumentParser();ap.add_argument("output",nargs="?");ap.add_argument("--source-root");ap.add_argument("--output-dir")
a=ap.parse_args();assert bool(a.output)!=bool(a.output_dir),"one create-only output required"
W=Path(a.source_root).resolve() if a.source_root else Path(__file__).resolve().parents[2];R=W.parent
O=Path(a.output_dir or a.output).resolve();O.mkdir(parents=True);F=O/"fixture";F.mkdir();C=O/"classes";C.mkdir()
P=Path("/home/alex/hepta-razr-natural-owner-entry-20261128-bg-r1")
T=W/"tests/native-ctrip-city-probe"
def ref(p):
 return _host_inputs.ref(p)
def read(r):
 p=Path(r["path"]);b=_host_inputs.read(p,r);assert _host_inputs.ref(p,r)==r,r;return json.loads(b)
def put(p,v):
 with p.open("x") as f:json.dump(v,f,ensure_ascii=False,indent=2);f.write("\n")
out={"schema":"hepta.native-ctrip-city-probe-gate.v1","passed":False,"commands":[],"phone_operations":0,
 "synthetic_pixel_capture":True,"synthetic_lifecycle_authority":True,"actual_phone_city_page":False,"caller_android_sdk_compiled":False}
try:
 source=Path("/home/alex/hepta-razr-ctrip082-nov30-collector-20261128-bg-r1/actual67aca7-capture-r1/files/control-tasks/67aca7b05cac445c954cdbe8f3ea0faf")
 hr={"path":str(T/"fixture/original-form-history.json"),"bytes":381800,"sha256":"1ccc08e1f6da632a29f9f56a9cd97b23f48b607bf9903cc46a794f8af164e4bf"}
 fr={"path":str(T/"fixture/original-form-frame.json"),"bytes":169395,"sha256":"55e986a50c35788250b704e72005fa9c919275b937912a6e14cb77493167d6d9"}
 home_ref={"path":str(T/"fixture/original-home-frame.json"),"bytes":119546,"sha256":"9f960ce794839bc26d88a2a660c56a4b6dd5f30b12a258a55136f4f397bc50e4"}
 h=read(hr);f=read(fr);home=read(home_ref)
 out["recorded_fixture_provenance"]=read(ref(T/"fixture/PROVENANCE.json"))
 shape={"schema":"hepta.ctrip-city-host-layout.v1","original_history":hr,"original_frame":fr,
  "fixture_kind":"actual FORM layout with synthetic pixel capture and synthetic lifecycle authority",
  "actual_home":home,"original_home":home_ref,"actual_before":h["sampling"]["before_census"],"actual_after":h["sampling"]["after_census"],
  "nodes":h["sampling"]["after_census"]["nodes"],
  "retained":[{"path":n["native_tree_position"]["path"],"app_tree_signature":n["node_app_tree_sha256"],"id":n["id"]} for n in f["nodes"]]}
 assert len(shape["nodes"])==271 and len(shape["retained"])==108
 put(F/"recorded-form-shape.json",shape)
 def chunk(k,v):return struct.pack(">I",len(v))+k+v+struct.pack(">I",zlib.crc32(k+v)&0xffffffff)
 raw=(b"\x00"+bytes([37,61,97])*1224)*2992
 png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",1224,2992,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(raw,9))+chunk(b"IEND",b"")
 (F/"EXPLICIT-HOST-SYNTHETIC.png").write_bytes(png)
 parentref={"path":str(P/"canonical-entry-r1/RESULT.json"),"bytes":27068,"sha256":"252cb65867f7fed6b36e6f34d06692922db25c246287f748982950ae61e59a7f"}
 parent=read(parentref);assert parent["passed"];pr=parent["results"]["provider_with_declared_compile_dependency"];g=read(pr);assert g["all_pass"]
 cmd=next(c for c in g["stages"] if any(str(x).endswith("/bin/javac") for x in c["argv"]))
 def remap(x):return str(W)+x[len(str(P/"repo")):] if x.startswith(str(P/"repo")+"/") else _host_inputs.argument(x)
 original_argv=list(cmd["argv"]);original_argv[original_argv.index("-d")+1]=str(C)
 argv=[remap(x) for x in original_argv]
 for name in ["NativeCtripCityProbe","NativeXiaomiPreviewNavigation","NativeOrderPreviewManualFiles","NativeOwnerDateClock","ActionExecutionState"]:
  p=str(W/"src/org/trillionnium/hepta/local"/(name+".java"))
  if p not in argv:argv.append(p)
 controller=W/"src/org/trillionnium/hepta/local/LocalTaskController.java"
 cs=controller.read_text();start=cs.index("    static void requireLfm3VlToolsSelection(")
 end=cs.index("    private static final String NATIVE_CALENDAR_SYSTEM",start)
 body=cs[start:end];assert body.count("static void requireLfm3VlToolsSelection(")==1
 call="            requireLfm3VlToolsSelection(config,instruction,authorization.authorization,backgroundSelection,completion.nativeGoal());"
 assert cs.count(call)==1 and '            if(config.profile==ModelProfile.LFM3_VL_2B&&!config.visualObservationOnly)\n'+call not in cs
 port=F/"CityControllerAdmissionPort.java"
 port.write_text("package org.trillionnium.hepta.local;\nfinal class CityControllerAdmissionPort {\n"+body+"}\n")
 out["controller_selection_source"]=ref(controller);out["controller_selection_method_sha256"]=hashlib.sha256(body.encode()).hexdigest()
 out["controller_admission_port"]=ref(port);out["actual_unconditional_entry_to_original_selection_method"]=True
 argv += [str(T/"CityProbeHostTest.java"),str(T/"ProfileClientPort.java"),str(port)]
 _current111_module=__import__('runpy').run_path(str(W/'tools/current111_captured_client.py'))
 _current111=_current111_module['prepare'](W,F/'current111-client',argv)
 argv=_current111.argv
 out['current111_client_compiler_migration']=_current111.record
 bootstrap_helper=W/"tests/background-session/prepare_fixture.py"
 bootstrap_ref=ref(bootstrap_helper);_current111.require_bootstrap_helper(bootstrap_helper)
 bootstrap_spec=importlib.util.spec_from_file_location("_current_city_bootstrap_compiler",bootstrap_helper)
 bootstrap_module=importlib.util.module_from_spec(bootstrap_spec);bootstrap_spec.loader.exec_module(bootstrap_module)
 bootstrap_files,bootstrap_boundary=bootstrap_module.bootstrap_legacy_compiler_closure(W,F/"bootstrap-legacy",argv)
 argv += [str(path) for path in bootstrap_files]
 out["bootstrap_recovery_legacy_boundary"]=bootstrap_boundary
 inputs=[Path(x) for x in argv if x.endswith(".java")]+[Path(argv[0]),Path(argv[argv.index("-classpath")+1]),Path(__file__),controller,bootstrap_helper]
 inputs += _current111.inputs
 inputs += [Path(r["path"]) for r in _host_inputs.source_refs()]
 before=[ref(p) for p in inputs]
 fixture_entries=sorted(F.rglob("*"))
 assert all(not p.is_symlink() and (p.is_dir() or p.is_file()) for p in fixture_entries),"regular generated fixture tree"
 out.update(parent=parentref,parent_provider=pr,original_records=[hr,fr,home_ref],source_before=before,fixtures=[ref(p) for p in fixture_entries if p.is_file()])
 env=dict(os.environ)
 for k in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH","PYTHONPATH","PYTHONOPTIMIZE"):env.pop(k,None)
 def command(label,args,timeout):
  args=_current111.command(args)
  t=time.monotonic()
  with (O/(label+".stdout")).open("xb") as so,(O/(label+".stderr")).open("xb") as se:
   rc=subprocess.run(args,cwd=W,env=env,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=timeout).returncode
  value={"label":label,"argv":args,"exit_code":rc,"elapsed_seconds":time.monotonic()-t,"stdout":ref(O/(label+".stdout")),"stderr":ref(O/(label+".stderr"))}
  out["commands"].append(value);print(json.dumps({"stage":label,"exit_code":rc,"elapsed":value["elapsed_seconds"]}),flush=True)
  if rc:print((O/(label+".stderr")).read_text()[-20000:],flush=True)
  assert rc==0,label+" failed"
 command("javac",argv,150)
 java=str(Path(argv[0]).with_name("java"));cp=str(C)+":"+argv[argv.index("-classpath")+1]
 command("city", [java,"-cp",cp,"org.trillionnium.hepta.local.CityProbeHostTest",str(F/"recorded-form-shape.json"),str(F/"EXPLICIT-HOST-SYNTHETIC.png"),str(O/"cases")],150)
 report=json.loads((O/"cases/RESULT.json").read_bytes());assert report["passed"]
 out.update(case_count=report["case_count"],assertions=report["assertions"],actual_result=ref(O/"cases/RESULT.json"),
  original_full_form_nodes=271,original_retained_nodes=108,synthetic_chain=ref(O/"cases/HOST-CITY-CHAIN.json"))
 out["source_after"]=[ref(p) for p in inputs];assert before==out["source_after"]
 out["classes"]=[ref(p) for p in sorted(C.rglob("*.class"))]
 out["passed"]=True
except BaseException as e:out["error"]=repr(e);out["traceback"]=traceback.format_exc()
finally:
 put(O/"RESULT.json",out);print(json.dumps({"passed":out["passed"],"error":out.get("error"),"result":ref(O/"RESULT.json")}),flush=True)
raise SystemExit(0 if out["passed"] else 2)
