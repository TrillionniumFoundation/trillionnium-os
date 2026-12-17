"""Verify the complete 0.12.1 native replacement before APK assembly."""
import hashlib, importlib.util, json, sys, tempfile
from pathlib import Path
from verify_vlm_runtime import verify_vlm_runtime
from verify_ui_venus_runtime import verify_ui_venus_runtime

def _digest(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()

def _read(path, size, digest):
    path=Path(path)
    if path.resolve(strict=True)!=path or not path.is_file():
        raise RuntimeError("native pack aliases are not admitted: "+str(path))
    raw=path.read_bytes()
    if len(raw)!=size or hashlib.sha256(raw).hexdigest()!=digest:
        raise RuntimeError("native pack content changed: "+str(path))
    return raw

def native_pack_members(source, manifest_path):
    source=Path(source).resolve(strict=True)
    manifest_path=Path(manifest_path).resolve(strict=True)
    pack=manifest_path.parent
    manifest=json.loads(manifest_path.read_text())
    sdk=json.loads((source/"native/geniex-runtime-pins.json").read_text())
    text=json.loads((source/"native/local-text-runtime-pins.json").read_text())
    if manifest.get("schema")!="hepta.geniex0121.complete-native-pack.v1":
        raise RuntimeError("unrecognized native replacement pack")
    for key in ("sdk_version","sdk_commit","llama_commit"):
        if manifest.get(key)!=sdk.get(key) or text.get(key)!=sdk.get(key):
            raise RuntimeError("native pack SDK identity differs: "+key)
    if sdk.get("sdk_version")!="0.12.1" or len(sdk["files"])!=12:
        raise RuntimeError("exact twelve-member GenieX 0.12.1 closure required")
    for row in text["source_files"]:
        rel=Path(row["path"])
        if rel.is_absolute() or ".." in rel.parts:
            raise RuntimeError("unsafe text worker source path")
        _read(source/rel,row["bytes"],row["sha256"])
    old_path=list(sys.path)
    try:
        sys.path.insert(0,str(source/"native"))
        spec=importlib.util.spec_from_file_location("hepta_pack_generator",source/"native/generate_adapter.py")
        gen=importlib.util.module_from_spec(spec);spec.loader.exec_module(gen)
        with tempfile.TemporaryDirectory(prefix="hepta-native-pack-") as directory:
            adapter=gen.generate(source,Path(directory))
            if adapter["adapted_sha256"]!=text["generated_source_sha256"]:
                raise RuntimeError("text worker generated source differs from actual compilation")
            if any(adapter[k]!=text[k] for k in ("sdk_version","sdk_source_commit","llama_source_commit")):
                raise RuntimeError("text adapter identity differs")
    finally:
        sys.path[:]=old_path
    receipt_raw=_read(pack/"text/BUILD-RESULT.json",text["build_receipt_bytes"],text["build_receipt_sha256"])
    receipt=json.loads(receipt_raw)
    if receipt.get("success") is not True or receipt.get("exception_abi_verified") is not True or receipt.get("additional_cpp_runtime_linked") is not False:
        raise RuntimeError("text worker compiler/exception ABI receipt differs")
    if (receipt["worker_bytes"],receipt["worker_sha256"])!=(text["worker"]["bytes"],text["worker"]["sha256"]):
        raise RuntimeError("text worker artifact differs from compiler receipt")
    workers={
      text["worker"]["apk_name"]:text["worker"],
      **verify_vlm_runtime(source,pack/"vlm"),
      **verify_ui_venus_runtime(source,pack/"ui-venus")}
    expected={row["name"]:row for row in sdk["files"]}
    expected.update({name:{"name":name,"bytes":row["bytes"],"sha256":row["sha256"]} for name,row in workers.items()})
    rows=manifest["files"]
    names=[row["name"] for row in rows]
    if len(rows)!=15 or len(set(names))!=15 or set(names)!=set(expected):
        raise RuntimeError("replacement must be exactly twelve SDK libraries and all three rebuilt workers")
    actual_runtime={p.name for p in (pack/"runtime").iterdir() if p.is_file()}
    if actual_runtime!=set(names):
        raise RuntimeError("extra or absent native runtime members")
    replacements={}
    for row in rows:
        name=row["name"]
        if {key:row[key] for key in ("name","bytes","sha256")}!=expected[name]:
            raise RuntimeError("native source pins differ: "+name)
        if row["path"]!="runtime/"+name or row["apk_path"]!="lib/arm64-v8a/"+name:
            raise RuntimeError("unexpected native destination: "+name)
        replacements[row["apk_path"]]=_read(pack/row["path"],row["bytes"],row["sha256"])
    return replacements,{"schema":"hepta.geniex0121.native-pack-check.v1","passed":True,
        "sdk_version":sdk["sdk_version"],"sdk_commit":sdk["sdk_commit"],"llama_commit":sdk["llama_commit"],
        "members":len(replacements),"manifest_sha256":_digest(manifest_path),
        "text_generated_source_verified":True,"vlm_packaging_verified":True,"ui_venus_packaging_verified":True,
        "phone_contacted":False,"ordinary_app_runtime_qualified":False}
