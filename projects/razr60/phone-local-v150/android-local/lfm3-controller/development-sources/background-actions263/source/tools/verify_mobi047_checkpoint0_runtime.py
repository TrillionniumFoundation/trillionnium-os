"""Package the actual checkpoint0 native component without claiming a historical App SDK for current source.
The complete old component proof is reread; current twelve native inputs, builder inventory,
two Java consumers, exact eleven runtime ELFs and the full086 native transition are joined.
The enclosing assembler separately requires its actual complete current-source SDK receipt.
"""
import hashlib,importlib.util,json,re
from pathlib import Path
from mobi047_checkpoint0_source import predecessor,source_inputs
from verify_mobi047_runtime import verify_mobi047_dynamic,java_file_rows
COMPONENT=Path("/home/alex/hepta-razr-checkpoint0-after086-20261129-model-r1")
AUTHOR={"path":str(COMPONENT/"verify-checkpoint0-after086-r1.py"),"bytes":11388,
 "sha256":"23ce2741c80633fc0af292134cb71dfdca1e1efee448f0a12f04a0177192ab0b"}
ORIGIN=Path("/home/alex/hepta-razr-mobi-checkpoint0-20261129-sourceaudit-r1")
DERIVATION={"path":str(ORIGIN/"source-final-r1/SOURCE-DERIVATION.json"),"bytes":8258,
 "sha256":"21411496f558fb66184f9c21d6fc20708ff00065947cc47ff5cbb9b3f00b3319"}
BASE=Path("/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/repo")
WORKER="libhepta_mobi047_runner.so"
def need(ok,message):
 if not ok:raise ValueError(message)
def read(path,row=None):
 path=Path(path);s=path.lstat()
 import stat
 need(stat.S_ISREG(s.st_mode) and s.st_nlink==1,"single-link regular component input required")
 raw=path.read_bytes();t=path.lstat()
 need((s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)==(t.st_dev,t.st_ino,t.st_size,t.st_mtime_ns,t.st_ctime_ns),"component input changed")
 if row:need(len(raw)==row["bytes"] and hashlib.sha256(raw).hexdigest()==row["sha256"],"complete component bytes differ: "+str(path))
 return raw
def ref(path):
 raw=read(path);return {"path":str(path),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
def qualify_component(root,runtime):
 root,runtime=Path(root).resolve(strict=True),Path(runtime).resolve(strict=True)
 author=read(AUTHOR["path"],AUTHOR)
 spec=importlib.util.spec_from_file_location("_sealed_checkpoint0_after086",AUTHOR["path"])
 module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
 # The old all873 unchanged-source check is not weakened. It runs against its
 # exact sealed C0-only source, explicitly historical relative to this release.
 historical=module.verify(COMPONENT/"repo",runtime)
 need(historical["passed"] is True and historical["apk_ready"] is False
  and historical["combined_android_sdk_verified"] is False and historical["phone_operations"]==0,
  "complete sealed component source/native proof required")
 d=json.loads(read(DERIVATION["path"],DERIVATION))
 local_data=root/"tools/mobi047_checkpoint0_source.json"
 need(read(local_data)==read(DERIVATION["path"],DERIVATION),"current component proof data differs")
 current=[]
 for change in d["changes"]:
  rel=change["relative"];raw=read(root/rel,change["after"])
  before=predecessor(raw,rel)
  need(before==read(BASE/rel,change["before"]),"current whole-source predecessor to actual086 differs")
  need(raw==read(COMPONENT/"repo"/rel,change["after"]),"current source differs from qualified actual native component")
  current.append({"relative":rel,"current":ref(root/rel),"complete_predecessor_equal":True})
 current_native=[]
 for item in historical["retained_native_packaging_sources"]:
  rel=item["path"];read(root/rel,item);read(COMPONENT/"repo"/rel,item)
  current_native.append({"relative":rel,"current":ref(root/rel)})
 need(len(current_native)==13 and len(historical["actual_compiled_current_cpp_sources"])==12,
  "complete actual twelve C/C++ inputs and retained original builder required")
 members=historical["runtime_members"]
 need(len(members)==11 and WORKER in members and historical["preserved_86_native_members"]==31
  and [x["name"] for x in historical["native_member_deltas"]]==[WORKER],"exact32/31 native transition required")
 worker=members[WORKER]
 need(worker["bytes"]==1241608 and worker["sha256"]=="5910bda095fbf726743ae099648ab537d4b76bbcb954b17a756485b2f771a819",
  "actual checkpoint0 worker differs")
 java=read(root/"src/org/trillionnium/hepta/local/Mobi047Pins.java").decode()
 old=predecessor(java.encode(),"src/org/trillionnium/hepta/local/Mobi047Pins.java").decode()
 need(java_file_rows(java,"modelFiles")==java_file_rows(old,"modelFiles") and len(java_file_rows(java,"modelFiles"))==43,
  "all original43 model files must remain")
 need(java_file_rows(java,"runtimeFiles")==java_file_rows(old,"runtimeFiles") and len(java_file_rows(java,"runtimeFiles"))==10,
  "all original10 runtime dependencies must remain")
 need(re.findall(r'\bWORKER_SHA256\s*=\s*"([^"]+)"',java)==[worker["sha256"]]
  and re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java)==[str(worker["bytes"])],"current App worker pin differs")
 return {"schema":"hepta.mobi047.checkpoint0.current-component.v1","passed":True,
  "source":str(root),"component_author":AUTHOR,"original_derivation":DERIVATION,
  "historical_component_source":str(COMPONENT/"repo"),"historical_component_proof":historical,
  "current_component_sources":current,"current_native_source_inventory":current_native,
  "proof_inputs":[ref(p) for p in source_inputs(root)],"model_files_unchanged":43,"runtime_dependencies_unchanged":10,
  "context_checkpoints":0,"historical_sdk_used_as_current":False,
  "complete_current_app_sdk_required_by_assembler":True,"phone_operations":0}
def verify_mobi047_runtime(root,runtime_dir):
 qualified=qualify_component(root,runtime_dir)
 original=qualified["historical_component_proof"]
 result={}
 for name,item in original["runtime_members"].items():
  p=Path(item["path"]);read(p,item)
  result[name]={**item,"path":p,"provenance":"mobi047_checkpoint0_actual_eight_tu_build",
   "build_receipt_sha256":original["original_native_build"]["sha256"],
   "context_checkpoints":0,"phone_execution_qualified":False}
 return result
