"""Exact Android packaging for the prefill512 experiment; no device execution.

Retains the entire original256 source/build proof through an explicit whole-file
inverse, then independently binds the actual512 compile and every runtime byte.
"""
import importlib.util,types
from pathlib import Path
import struct
import verify_mobi047_runtime as legacy
from verify_mobi047_runtime import (SOURCE_COMMIT,SOURCE_ARCHIVE_SHA256,OFFICIAL_APK_SHA256,MODEL_MANIFEST_SHA256,
    WORKER,DSP,RUNTIME_NAMES,SYSTEM,DSP_SYSTEM,SOURCE,DEPENDENCY_PROVENANCE,DEPENDENCY_RECEIPT,
    need,sha,read_regular,strict_json,payload,java_file_rows,verify_mobi047_dynamic)
from mobi047_prefill512_source import predecessor

PINS=Path("native/local-mobi047-prefill512-runtime-pins.json")
PINS_SHA="8319c5638e30f81aba156d04c64e68aac8640df614861a1600f75bd763b188d5"
EVIDENCE=SOURCE/"provenance/prefill512"
BUILD_PROVENANCE=EVIDENCE/"ANDROID-BUILD-RESULT.json"
BUILD_REF={"bytes":63201,"sha256":"30cb9c68186b0cf554a19d2cba21c4c25bd36e1bb793658b62696b182086c9f5"}
TRANSFER_REF={"bytes":194614,"sha256":"3129019f110f1d29f7646ca6c7b92682510a736c7b08abf8b873488481662d1e"}
LEGACY_SOURCE_SHA="d0c375c615450562097c24f51c563abd231146eb21b9c3c0f21e5b914895a3bd"
PRODUCTION=("native/runtime-candidates/mobi047/controller-runtime.cpp",
 "native/runtime-candidates/mobi047/worker-protocol.h","native/runtime-candidates/mobi047/mobi-worker.cpp",
 "src/org/trillionnium/hepta/local/Mobi047Contract.java","src/org/trillionnium/hepta/local/Mobi047Pins.java")

def original256_source_proof(root):
    root=Path(root).resolve(strict=True)
    raw=read_regular(root/"tools/verify_mobi047_runtime.py",65536)
    need(sha(raw)==LEGACY_SOURCE_SHA,"original complete verifier changed")
    qualified={relative:predecessor(read_regular(root/relative,131072),relative) for relative in PRODUCTION}
    module=types.ModuleType("_mobi047_exact_historical_packaging")
    module.__file__=str(root/"tools/verify_mobi047_runtime.py")
    exec(compile(raw,module.__file__,"exec"),module.__dict__)
    original_read=module.read_regular
    used=set()
    def historical_source(path,maximum,allow_empty=False):
        try:relative=Path(path).relative_to(root).as_posix()
        except ValueError:return original_read(path,maximum,allow_empty)
        if relative in qualified:
            current=original_read(path,max(maximum,131072),allow_empty)
            # Re-read and exact inverse once more; never accept a changed live source.
            old=predecessor(current,relative)
            need(old==qualified[relative],"source changed during historical proof")
            need(len(old)<=maximum,"historical bounded read differs")
            used.add(relative)
            return old
        return original_read(path,maximum,allow_empty)
    module.read_regular=historical_source
    pins,receipt=module.load_pins(root)
    need(used==set(PRODUCTION)-{"src/org/trillionnium/hepta/local/Mobi047Contract.java"},
         "closed original source qualification read set differs")
    return pins,receipt

def _evidence(root,transfer,row):
    matches=[x for x in transfer["mapping"] if x["original"]==row]
    need(matches and {x["entry"] for x in matches}=={"evidence/"+row["sha256"]},
         "complete original compiler evidence mapping absent or ambiguous")
    entry=matches[0]["entry"]
    return payload(root/EVIDENCE/entry,row,allow_empty=True)

def load_pins(root):
    root=Path(root).resolve(strict=True)
    previous,old_worker=original256_source_proof(root)
    pin_raw=read_regular(root/PINS,131072)
    need(sha(pin_raw)==PINS_SHA,"exact separately reviewed512 packaging pins required")
    pins=strict_json(pin_raw)
    need(pins["schema"]=="hepta.mobi047.prefill512.worker-packaging.v1"
         and pins["worker_build_qualified"] is True and pins["phone_execution_qualified"] is False,
         "experimental build-only scope differs")
    raw=payload(root/BUILD_PROVENANCE,BUILD_REF);receipt=strict_json(raw)
    transfer=strict_json(payload(root/EVIDENCE/"TRANSFER-MANIFEST.json",TRANSFER_REF))
    need(transfer["passed"] is True and transfer["actual_build"]["sha256"]==BUILD_REF["sha256"]
         and transfer["actual_build"]["bytes"]==BUILD_REF["bytes"],"actual compiler transfer differs")
    for key,wanted in {"schema":"hepta.mobi047.prefill512-worker-build.v1","passed":True,
        "phone_operations":0,"model_or_accelerator_execution":False,"reused_dependencies":10,
        "reused_dependency_bytes_unchanged":True,"all_abi_consumers_use_mobi047":True,
        "controller_translation_units_recompiled":8,"new_llama_compile":False,
        "patched_llama_reused_by_exact_sha256":True,"close_eof_worker_logic_preserved_by_whole_inverse":True,
        "host_focused_validation_pending":True,"final_app_java_protocol_qualification":False,
        "prefill512_phone_execution_qualified":False,"trained_top_k":8,"decode_window":8,
        "complete_layer_experts_required":256,"packed_bank_delta_bytes_vs_current256":0,
        "dynamic_backend_plugin_loads_removed":True,"htp0_htp1_required_cpu_fallback_absent":True,
        "original_source_inputs_verified":260,"compiler_source_files_before_after_equal":True}.items():
        need(type(receipt.get(key)) is type(wanted) and receipt[key]==wanted,"actual512 compiler scope differs: "+key)
    need(receipt["experiment_parameters"]=={"moe_slot_bank":256,"n_batch":512,"n_ubatch":512},
         "exact512 parameters differ")
    need(pins["source_commit"]==SOURCE_COMMIT and pins["source_archive_sha256"]==SOURCE_ARCHIVE_SHA256
         and pins["official_apk_sha256"]==OFFICIAL_APK_SHA256 and pins["dependency_build_receipt"]==DEPENDENCY_RECEIPT,
         "upstream source/weights/runtime version changed")
    original=strict_json(payload(root/DEPENDENCY_PROVENANCE,DEPENDENCY_RECEIPT))
    need({k:receipt["parent_build"][k] for k in ("bytes","sha256")}==DEPENDENCY_RECEIPT
         and receipt["parent_worker_sha256"]==original["worker"]["sha256"]
         and receipt["compiler_version"]==original["compiler_version"],"original compiler/dependency lineage differs")
    members=pins["members"]
    need(members==receipt["members"] and len(members)==11
         and {x["name"] for x in members}==RUNTIME_NAMES|{WORKER},"closed current11 runtime set differs")
    need([x for x in members if x["name"]!=WORKER]==[x for x in previous["members"] if x["name"]!=WORKER]
         and [x for x in members if x["name"]!=WORKER]==[x for x in original["members"] if x["name"]!=WORKER],
         "any of ten reused dependency ELFs changed")
    byname={x["name"]:x for x in members}
    need({k:receipt["worker"][k] for k in ("bytes","sha256")}==
         {k:byname[WORKER][k] for k in ("bytes","sha256")},"new worker pin differs")
    for row in members:
        need(set(row)=={"name","bytes","sha256","needed"} and len(set(row["needed"]))==len(row["needed"])
             and set(row["needed"])<=(DSP_SYSTEM if row["name"]==DSP else SYSTEM|RUNTIME_NAMES),"unreviewed runtime ELF closure")
    records=receipt["records"]
    need(len(records)==24 and {x["name"] for x in records}=={x["name"] for x in old_worker["records"]}
         and all(type(x["returncode"]) is int and x["returncode"]==0 for x in records),
         "all actual eight-TU compiler/linker/ELF stages required")
    for row in records:
        for stream in ("stdout","stderr"):_evidence(root,transfer,row[stream])
    inputs=receipt["source_inputs"]
    need(len(inputs)==59 and len({x["path"] for x in inputs})==59,"complete current compiler consumed inputs differ")
    for row in inputs:_evidence(root,transfer,row)
    for row in receipt["isolated_source_inputs"]:_evidence(root,transfer,row)
    need(len(receipt["isolated_source_inputs"])==11,"complete isolated source snapshot differs")
    _evidence(root,transfer,receipt["source_derivation"])
    for row in original["source_inputs"]:_evidence(root,transfer,row)
    compiler_root=Path(receipt["worker"]["path"]).parents[2]
    source_map={x["path"]:x for x in inputs}
    need(len(pins["compiled_app_sources"])==13,"complete App C/C++ source closure differs")
    for row in pins["compiled_app_sources"]:
        rel=Path(row["path"])
        need(not rel.is_absolute() and ".." not in rel.parts and rel.parts[0]=="native","invalid compiled source path")
        payload(root/rel,row)
        observed=(compiler_root/"native"/rel.name if rel.parts[:3]==("native","runtime-candidates","mobi047")
                  else Path(pins["compiler_generation_bridge_source_root"])/rel)
        got=source_map.get(str(observed))
        need(got is not None and all(got[k]==row[k] for k in ("bytes","sha256")),
             "current production source absent from actual compile: "+str(rel))
    model_sources=receipt["source_mapping"]
    need(len(model_sources)==3 and {x["source_derivation"]["relative"] for x in model_sources}==set(PRODUCTION[:3]),
         "actual three native source changes differ")
    for row in model_sources:
        rel=row["source_derivation"]["relative"];current=payload(root/rel,row["compiler_host_copy"])
        old=predecessor(current,rel);before=row["source_derivation"]["before"]
        need(len(old)==before["bytes"] and sha(old)==before["sha256"],"compiled native whole inverse differs")
    runtime_raw=payload(root/SOURCE/"runtime-dependencies.json",pins["runtime_manifest"])
    need(sha(runtime_raw)==receipt["runtime_manifest_sha256"]==original["runtime_manifest_sha256"],
         "runtime manifest changed")
    java=read_regular(root/PRODUCTION[4],131072).decode()
    need(java_file_rows(java,"modelFiles")==java_file_rows(predecessor(java.encode(),PRODUCTION[4]).decode(),"modelFiles")
         and len(java_file_rows(java,"modelFiles"))==43,"complete original43 weight pins changed")
    need(java_file_rows(java,"runtimeFiles")==java_file_rows(predecessor(java.encode(),PRODUCTION[4]).decode(),"runtimeFiles"),
         "Java runtime dependency pins changed")
    import re
    need(re.findall(r'\bWORKER_SHA256\s*=\s*"([^"]+)"',java)==[byname[WORKER]["sha256"]]
         and re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java)==[str(byname[WORKER]["bytes"])],
         "current App worker does not match actual512 native artifact")
    # The retained source-only focused receipt remains historical; full current
    # canonical and Android gates are separately required before final APK READY.
    return pins,receipt

def verify_mobi047_runtime(root,runtime_dir):
    root,runtime=Path(root).resolve(strict=True),Path(runtime_dir).resolve(strict=True)
    pins,receipt=load_pins(root)
    raw=payload(runtime/"ANDROID-BUILD-RESULT.json",BUILD_REF)
    need(raw==read_regular(root/BUILD_PROVENANCE,2*1024*1024),"actual runtime compiler receipt differs")
    payload(runtime/"runtime-dependencies.json",pins["runtime_manifest"])
    original=strict_json(payload(runtime/"dependency-build/ANDROID-BUILD-RESULT.json",DEPENDENCY_RECEIPT))
    for build,directory in ((receipt,runtime),(original,runtime/"dependency-build")):
        for row in build["records"]:
            for stream in ("stdout","stderr"):
                item=row[stream];need(Path(item["path"]).name==row["name"]+"."+stream,"actual compiler log name differs")
                payload(directory/"logs"/Path(item["path"]).name,item,allow_empty=True)
    generated=[x for x in receipt["source_inputs"] if x["path"].endswith("/generated/runtime-pins.h")]
    need(len(generated)==1,"actual generated runtime header absent")
    payload(runtime/"generated/runtime-pins.h",generated[0])
    result={}
    for row in pins["members"]:
        name=row["name"];data=payload(runtime/"lib"/name,row)
        need(len(data)>=52 and data[:4]==b"\x7fELF" and data[5]==1
             and struct.unpack_from("<H",data,16)[0]==3,"runtime is not little-endian DYN ELF")
        if name==DSP:
            need(data[4]==1 and struct.unpack_from("<H",data,18)[0]==164 and struct.unpack_from("<I",data,36)[0]==0x79,
                 "DSP is not exact reused v79")
        else:need(data[4]==2 and struct.unpack_from("<H",data,18)[0]==183,"Android runtime is not AArch64")
        result[name]={**row,"path":runtime/"lib"/name,"provenance":"mobi047_prefill512_exact_eight_tu_build",
            "build_receipt_sha256":sha(raw),"phone_execution_qualified":False}
    return result
