#!/usr/bin/env python3
"""Compile the reviewed one-shot argument adapter with the existing Android SDK ABI."""
import argparse,hashlib,importlib.util,json,os,re,shutil,stat,struct,subprocess,sys,time,traceback
from pathlib import Path
def need(value,message):
    if not value: raise RuntimeError(message)
def pin(path):
    path=Path(path);raw=path.read_bytes()
    return {"path":str(path),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
def fixed(ref):
    p=Path(ref["path"]);s=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(s.st_mode) and s.st_nlink==1,"fixed file identity")
    b=p.read_bytes();t=p.lstat()
    need((s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)==(t.st_dev,t.st_ino,t.st_size,t.st_mtime_ns,t.st_ctime_ns),"fixed file changed")
    need(len(b)==ref["bytes"] and hashlib.sha256(b).hexdigest()==ref["sha256"],"fixed file bytes: "+str(p))
    return b
def save(path,value):
    path=Path(path);raw=value if isinstance(value,bytes) else (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode()
    with path.open("xb") as f:f.write(raw)
    return pin(path)
def main():
    ap=argparse.ArgumentParser();ap.add_argument("--inputs",required=True);ap.add_argument("--inputs-sha",required=True)
    a=ap.parse_args();ip=Path(a.inputs);need(pin(ip)["sha256"]==a.inputs_sha,"input SHA")
    I=json.loads(fixed(pin(ip)));need(I["schema"]=="hepta.nonwarm591.android-native-inputs.v1","schema")
    need(I["builder"]==pin(Path(__file__).resolve()),"builder pin")
    parent=Path(I["parent_source_root"]);manifest=json.loads(fixed(I["parent_source_manifest"]))
    recipe=json.loads(fixed(I["original_recipe"]));oldbuild=json.loads(fixed(I["original_build"]))
    parentpins=json.loads(fixed(I["parent_runtime_pins"]))
    need(len(recipe["source_files"])==39 and recipe["target_api"]==31 and recipe["ndk_release"]=="r28c","original ABI recipe")
    need(oldbuild["passed"] and oldbuild["generated_worker"]["sha256"]==recipe["generator"]["expected_generated_sha256"],"original generated worker")
    out=Path(I["output"]);source=Path(I["source_root"])
    need(not out.exists() and not source.exists(),"create-only native build")
    source.mkdir(parents=True);out.mkdir()
    result={"schema":"hepta.nonwarm591.android-native-build.v1","passed":False,"builder":I["builder"],"inputs":pin(ip),
            "source_root":str(source),"steps":[],"phone_operations":0,"model_executions":0,"sdk_or_vendor_upgrade":False,
            "generated_worker_byte_equal":False,"source_manifest":{},"source_origins":{}}
    env=dict(os.environ)
    for k in ("PYTHONPATH","LD_PRELOAD","LD_LIBRARY_PATH","CC","CFLAGS","CXXFLAGS","LDFLAGS"):env.pop(k,None)
    env.update(PATH="/usr/bin:/bin",LANG="C.UTF-8",LC_ALL="C.UTF-8",TZ="UTC",PYTHONDONTWRITEBYTECODE="1")
    def run(label,argv,timeout=300):
        argv=list(map(str,argv));start=time.monotonic()
        p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,env=env,cwd=out,timeout=timeout)
        row={"label":label,"argv":argv,"exit_code":p.returncode,"elapsed_seconds":round(time.monotonic()-start,6),
             "stdout":save(out/(label+".stdout"),p.stdout),"stderr":save(out/(label+".stderr"),p.stderr)}
        result["steps"].append(row);need(p.returncode==0,label+" failed");return p.stdout
    try:
        for q in recipe["source_files"]:
            rel=q["path"];need(rel.startswith("native/") and ".." not in Path(rel).parts,"source relative")
            prior={"path":str(parent/rel),"bytes":q["bytes"],"sha256":q["sha256"]}
            need(manifest[rel]=={k:q[k] for k in ("bytes","sha256")},"parent source manifest")
            raw=fixed(prior);origin=prior
            if rel in I["source_overrides"]:origin=I["source_overrides"][rel];raw=fixed(origin)
            target=source/rel;target.parent.mkdir(parents=True,exist_ok=True);save(target,raw)
            result["source_manifest"][rel]={k:pin(target)[k] for k in ("bytes","sha256")}
            result["source_origins"][rel]=origin
        need(set(I["source_overrides"])=={"native/probe-worker.c"},"one wrapper replacement")
        need(set(I["source_additions"])=={"native/owned-once-arguments.inc"},"one argument header")
        for rel,q in I["source_additions"].items():
            need(rel not in manifest,"header not already in parent")
            save(source/rel,fixed(q));result["source_manifest"][rel]={k:pin(source/rel)[k] for k in ("bytes","sha256")};result["source_origins"][rel]=q
        need(len(result["source_manifest"])==40,"complete native source membership")
        for name,q in I["tools"].items():fixed(q)
        gen=out/"generated";gen.mkdir();sys.path.insert(0,str(source/"native"))
        spec=importlib.util.spec_from_file_location("fixed_native_generator",source/"native/generate_adapter.py")
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        generated=module.generate(source,gen);worker=pin(gen/"worker-appuid.c")
        need(worker["sha256"]==recipe["generator"]["expected_generated_sha256"]==parentpins["generated_source_sha256"],"generated SDK worker changed")
        result["generated_worker"]=worker;result["generated_worker_byte_equal"]=True
        result["generator_receipt"]=pin(gen/"worker-adapter.json")
        deps=out/"link-dependencies";deps.mkdir();vendors=[]
        need(I["vendor_dependencies"]==recipe["link_dependencies"]==oldbuild["vendor_dependencies"],"same SDK/vendor references")
        for q in I["vendor_dependencies"]:
            target=deps/Path(q["path"]).name;save(target,fixed(q));vendors.append(pin(target))
        result["vendor_dependencies"]=vendors
        replacements={"NDK_ROOT":I["ndk_root"],"SOURCE_ROOT":str(source),"OUTPUT_ROOT":str(out)}
        for step in recipe["steps"]:
            argv=[]
            for token in step["argv"]:
                for old,new in replacements.items():token=token.replace(old,new)
                argv.append(token)
            resolved=Path(argv[0]).resolve();key="clang" if Path(argv[0]).name=="clang" else "readelf"
            need(pin(resolved)==I["tools"][key],"exact compiler executable")
            run(step["label"],argv)
        raw=out/"libhepta_local_runner.so";elf=raw.read_bytes()
        need(elf[:6]==b"\x7fELF\x02\x01" and struct.unpack_from("<HH",elf,16)==(3,183),"AArch64 PIE")
        result["unstripped_binary"]=pin(raw)
        payload=out/"payload";payload.mkdir();target=payload/raw.name;save(target,elf)
        run("strip",[I["tools"]["strip"]["path"],target])
        dyn=run("payload-elf",[I["tools"]["readelf"]["path"],"-h","-l","-d","-Ws",target]).decode()
        needed=re.findall(r"(?m)^\s*0x[0-9a-fA-F]+\s+NEEDED\s+Shared library: \[([^\]]+)\]\s*$",dyn)
        need(needed==parentpins["worker"]["needed"],"SDK/vendor DT_NEEDED changed")
        need(re.findall(r"(?m)^\s*0x[0-9a-fA-F]+\s+(?:RUNPATH|RPATH)\s+Library (?:runpath|rpath): \[([^\]]+)\]\s*$",dyn)==["$ORIGIN"],"runtime origin changed")
        result["binary"]=pin(target);result["needed"]=needed;result["runpath"]="$ORIGIN"
        need(result["binary"]["sha256"]!=parentpins["worker"]["sha256"],"new wrapper did not change binary")
        for rel,q in result["source_manifest"].items():fixed(dict(path=str(source/rel),**q))
        for q in result["source_origins"].values():fixed(q)
        for q in I["tools"].values():fixed(q)
        for q in I["vendor_dependencies"]:fixed(q)
        for key in ("parent_source_manifest","original_recipe","original_build","parent_runtime_pins","qualification"):fixed(I[key])
        result["source_manifest_ref"]=save(out/"NATIVE-SOURCE-MANIFEST.json",result["source_manifest"])
        result["original_recipe"]=I["original_recipe"];result["original_build"]=I["original_build"]
        result["qualification"]=I["qualification"];result["passed"]=True
    except BaseException as e:
        result["error"]=repr(e);save(out/"BUILD-ERROR.txt",traceback.format_exc().encode())
    ref=save(out/"RESULT.json",result)
    print(json.dumps({"passed":result["passed"],"result":ref,"binary":result.get("binary"),"error":result.get("error")}),flush=True)
    return 0 if result["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
