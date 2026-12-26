#!/usr/bin/python3
"""Rebuild the current text runner from its exact 40-source tree with two history bounds changed."""
import argparse,hashlib,importlib.util,json,os,pathlib,re,stat,struct,subprocess,sys,time,traceback
P=pathlib.Path
def need(x,m):
 if not x:raise RuntimeError(m)
def pin(p,b=None):
 p=P(p);b=p.read_bytes()if b is None else b;return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def fixed(q):
 p=P(q["path"]);s=p.lstat();need(p.is_absolute()and p.resolve()==p and stat.S_ISREG(s.st_mode)and s.st_nlink==1,"regular source")
 b=p.read_bytes();a=p.lstat();need((s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)==(a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns),"stable source")
 need(pin(p,b)==q,"pin drift: "+str(p));return b
def enc(x):return (json.dumps(x,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode()
def save(p,v):
 p=P(p);b=v if isinstance(v,bytes)else enc(v)
 with p.open("xb")as f:f.write(b)
 return pin(p,b)
def main():
 p=argparse.ArgumentParser();p.add_argument("--inputs",required=True);p.add_argument("--inputs-sha256",required=True);a=p.parse_args()
 ip=P(a.inputs);iq=pin(ip);need(iq["sha256"]==a.inputs_sha256,"input SHA");v=json.loads(fixed(iq));need(v["schema"]=="hepta.native-history40.build-input.v1","schema");need(pin(__file__)==v["builder"],"builder pin")
 parent=json.loads(fixed(v["parent_build"]));old_inputs=json.loads(fixed(v["parent_inputs"]));recipe=json.loads(fixed(old_inputs["original_recipe"]));manifest=json.loads(fixed(parent["source_manifest_ref"]))
 need(parent["passed"]is True and parent["inputs"]==v["parent_inputs"]and parent["binary"]["sha256"]=="6c8d6698a30f32e7e90301d0973be5c91c45bb75977b21db5df7835983252fa2","actual current runner")
 old_binary=fixed(parent["binary"]);need(manifest==parent["source_manifest"]and len(manifest)==40,"actual 40-source manifest")
 need(recipe["target_api"]==31 and recipe["ndk_release"]=="r28c"and len(recipe["steps"])==4,"original Android ABI")
 root=P(v["output"]);source=root/"source";out=root/"build";need(not root.exists(),"fresh build root");source.mkdir(parents=True);out.mkdir()
 result=dict(schema="hepta.native-history40.android-build.v1",passed=False,inputs=iq,builder=v["builder"],parent_build=v["parent_build"],source_root=str(source),source_manifest={},source_origins={},steps=[],phone_operations=0,model_executions=0,sdk_or_vendor_upgrade=False,parser_qualification_pending=True,installed=False)
 env=dict(os.environ)
 for k in("PYTHONPATH","LD_PRELOAD","LD_LIBRARY_PATH","CC","CFLAGS","CXXFLAGS","LDFLAGS"):env.pop(k,None)
 env.update(PATH="/usr/bin:/bin",LANG="C.UTF-8",LC_ALL="C.UTF-8",TZ="UTC",PYTHONDONTWRITEBYTECODE="1")
 def run(label,argv):
  argv=list(map(str,argv));start=time.monotonic();r=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,env=env,cwd=out,timeout=300)
  result["steps"].append(dict(label=label,argv=argv,exit_code=r.returncode,elapsed_seconds=time.monotonic()-start,stdout=save(out/(label+".stdout"),r.stdout),stderr=save(out/(label+".stderr"),r.stderr)));need(r.returncode==0,label+" failed");return r.stdout
 try:
  for name,q in manifest.items():
   need(name.startswith("native/")and ".."not in P(name).parts,"relative source member")
   original=dict(path=str(P(parent["source_root"])/name),**q);raw=fixed(original);origin=original
   if name=="native/lfm3-tools.inc":
    changed=fixed(v["candidate"]);text=changed.decode()
    need(text.count("hepta_lfm3_decimal(f[12],40,&t->omitted)")==1 and text.count("t->omitted+t->history>40")==1,"two candidate history bounds")
    inverse=text.replace("hepta_lfm3_decimal(f[12],40,&t->omitted)","hepta_lfm3_decimal(f[12],20,&t->omitted)").replace("t->omitted+t->history>40","t->omitted+t->history>20")
    need(inverse.encode()==raw,"only the two current history bounds changed");raw=changed;origin=v["candidate"]
   dest=source/name;dest.parent.mkdir(parents=True,exist_ok=True);qnew=save(dest,raw);result["source_manifest"][name]={k:qnew[k]for k in("bytes","sha256")};result["source_origins"][name]=origin
  need({n for n in manifest if manifest[n]!=result["source_manifest"][n]}=={"native/lfm3-tools.inc"},"single changed native source")
  need(result["source_manifest"]["native/vlm-worker/native/private-io.inc"]==dict(bytes=8085,sha256="dee754f003de1bb6e748d5f258f312415d1e34ee445bbee44f8a96c5746f8446"),"retain exact text private-IO source")
  for q in old_inputs["tools"].values():fixed(q)
  gen=out/"generated";gen.mkdir();sys.path.insert(0,str(source/"native"))
  spec=importlib.util.spec_from_file_location("history40_native_generator",source/"native/generate_adapter.py");module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);module.generate(source,gen)
  generated=pin(gen/"worker-appuid.c");need(fixed(generated)==fixed(parent["generated_worker"]),"whole generated worker retained; include-only change")
  result["generated_worker"]=generated;result["generated_worker_byte_equal"]=True;result["generator_receipt"]=pin(gen/"worker-adapter.json")
  dependencies=out/"link-dependencies";dependencies.mkdir();result["vendor_dependencies"]=[]
  need(old_inputs["vendor_dependencies"]==recipe["link_dependencies"],"original SDK dependency set")
  for q in old_inputs["vendor_dependencies"]:
   target=dependencies/P(q["path"]).name;result["vendor_dependencies"].append(save(target,fixed(q)))
  substitutions={"NDK_ROOT":old_inputs["ndk_root"],"SOURCE_ROOT":str(source),"OUTPUT_ROOT":str(out)}
  for step in recipe["steps"]:
   argv=[]
   for token in step["argv"]:
    for old,new in substitutions.items():token=token.replace(old,new)
    argv.append(token)
   key="clang"if P(argv[0]).name=="clang"else"readelf";need(pin(P(argv[0]).resolve())==old_inputs["tools"][key],"same compiler/readelf executable");run(step["label"],argv)
  binary=out/"libhepta_local_runner.so";raw=binary.read_bytes()
  need(raw[:6]==b"\x7fELF\x02\x01"and struct.unpack_from("<HH",raw,16)==(3,183),"Android AArch64 PIE")
  result["unstripped_binary"]=pin(binary);payload=out/"payload";payload.mkdir();target=payload/binary.name;save(target,raw)
  run("strip",[old_inputs["tools"]["strip"]["path"],target]);dyn=run("payload-elf",[old_inputs["tools"]["readelf"]["path"],"-h","-l","-d","-Ws",target]).decode()
  needed=re.findall(r"(?m)^\s*0x[0-9a-fA-F]+\s+NEEDED\s+Shared library: \[([^\]]+)\]\s*$",dyn)
  runpath=re.findall(r"(?m)^\s*0x[0-9a-fA-F]+\s+(?:RUNPATH|RPATH)\s+Library (?:runpath|rpath): \[([^\]]+)\]\s*$",dyn)
  need(needed==parent["needed"]and runpath==["$ORIGIN"],"same SDK imports and runtime origin")
  result["binary"]=pin(target);result["needed"]=needed;result["runpath"]="$ORIGIN";need(result["binary"]["sha256"]!=parent["binary"]["sha256"],"changed native payload")
  new_binary=fixed(result["binary"]);result["binary_diff"]=dict(parent=parent["binary"],candidate=result["binary"],same_length=len(old_binary)==len(new_binary),changed_common_bytes=sum(a!=b for a,b in zip(old_binary,new_binary)),length_delta=len(new_binary)-len(old_binary))
  for name,q in result["source_manifest"].items():fixed(dict(path=str(source/name),**q))
  for q in result["source_origins"].values():fixed(q)
  for q in old_inputs["tools"].values():fixed(q)
  for q in old_inputs["vendor_dependencies"]:fixed(q)
  fixed(v["parent_build"]);fixed(v["parent_inputs"]);fixed(old_inputs["original_recipe"]);fixed(parent["source_manifest_ref"]);fixed(v["candidate"])
  result["source_manifest_ref"]=save(root/"NATIVE-SOURCE-MANIFEST.json",result["source_manifest"]);result["original_recipe"]=old_inputs["original_recipe"];result["original_tools"]=old_inputs["tools"];result["changed_native_source_count"]=1;result["changed_literals"]=2;result["passed"]=True
 except BaseException as e:result["error"]=type(e).__name__+": "+str(e);save(root/"BUILD-ERROR.txt",traceback.format_exc().encode())
 rp=save(root/"RESULT.json",result);print(json.dumps(dict(passed=result["passed"],result=rp,binary=result.get("binary"),error=result.get("error"),phone_operations=0,model_executions=0)),flush=True)
 return 0 if result["passed"]else 1
if __name__=="__main__":raise SystemExit(main())
