#!/usr/bin/env python3
"""Build the fixed native sources from explicit offline inputs; never run an Android binary.

Public adaptation: host paths and the local link-input receipt are supplied by
HEPTA_MINI47_BUILD_CONFIG. All original function bodies and compiler commands
are unchanged. The main App rebuild uses the two separately locked binaries;
it does not invoke this optional native producer.
"""
import hashlib, json, os, shlex, stat, struct, subprocess, sys, traceback
from pathlib import Path
CONFIG=json.loads(Path(os.environ["HEPTA_MINI47_BUILD_CONFIG"]).read_text())
assert set(CONFIG)=={"build_root","tool_root","retained_ndk_root","ndk_carrier_root","ndk_manifest","recovery_result"}
assert all(isinstance(CONFIG[k],str) and Path(CONFIG[k]).is_absolute() for k in CONFIG if k!="recovery_result")
assert isinstance(CONFIG["recovery_result"],dict) and set(CONFIG["recovery_result"])=={"path","bytes","sha256"}
assert isinstance(CONFIG["recovery_result"]["path"],str) and Path(CONFIG["recovery_result"]["path"]).is_absolute()
assert type(CONFIG["recovery_result"]["bytes"]) is int and CONFIG["recovery_result"]["bytes"]>0
assert isinstance(CONFIG["recovery_result"]["sha256"],str) and len(CONFIG["recovery_result"]["sha256"])==64 and set(CONFIG["recovery_result"]["sha256"])<=set("0123456789abcdef")
ROOT=Path(CONFIG["build_root"])
SOURCE=Path(__file__).resolve().parents[1]/"source"
OUT=ROOT/"build-r4"
TOOL_ROOT=Path(CONFIG["tool_root"])
OLD=Path(CONFIG["retained_ndk_root"])
PREFIX="android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/"
NDK=TOOL_ROOT/PREFIX
CARRIER=Path(CONFIG["ndk_carrier_root"])
SOURCES=[dict(x,path=str(SOURCE/x["path"])) for x in [
  {
    "bytes": 11106,
    "path": "RETIRE_MEMBER.review.c",
    "sha256": "e58078c10cd179859e59d170f0b52c6cbdb07100be81b7f4b69f3cf241854b42"
  },
  {
    "bytes": 4107,
    "path": "SHA_SAME_FD.review.c",
    "sha256": "6a3044c207071475cd5a803409511e31832956b9d0000fa145019684e09a99fa"
  },
  {
    "bytes": 5840,
    "path": "MINI47_PINS.h",
    "sha256": "716bd3245ca600cc262179904e1c1fd8a72ef774860a428a6699551ee6699309"
  },
  {
    "bytes": 7208,
    "path": "sha256-dispatch.h",
    "sha256": "b614c97accb36faeda582918cbbbd7acd378285197e2def1557e4e3839379b1a"
  },
  {
    "bytes": 16044,
    "path": "M47_IO.h",
    "sha256": "e248543ea48c69d96b529f45eede707a79bdf3ab7cc2fcef2d3296d93b7f41ec"
  },
  {
    "bytes": 29163,
    "path": "mini47_retire.c",
    "sha256": "2267854f45bdb2703312ebcc96d0981a1900f324af4983b664cc849b73470c61"
  },
  {
    "bytes": 16046,
    "path": "mini47_lease_probe.c",
    "sha256": "0088424bd4a5949bee74651ae4df5973dbeb3245cfae6c0bcf79e3e31ae820e5"
  }
]]
TOOLS=[dict(x,path=str(NDK/x["path"])) for x in [
  {
    "bytes": 135276024,
    "path": "bin/clang-19",
    "sha256": "6156dd4e5e466333197a00b8d20bca72c292186643b749dcaaa3aa9164afb1de"
  },
  {
    "bytes": 60914016,
    "path": "bin/lld",
    "sha256": "0bb0398c038e4c8b5e01e61061f6d9349961fb495efb4cbf2552e36058acf0be"
  },
  {
    "bytes": 7256448,
    "path": "bin/llvm-readobj",
    "sha256": "2a28d786027488ebd0e260efe59d15c5dedb939eacbae34a6a9065a3a2f6d054"
  }
]]
SEVEN=[
  {
    "bytes": 91152,
    "mode": "0o644",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/lib/clang/19/lib/linux/aarch64/libunwind.a",
    "sha256": "cee1176cb585dbd90891470f8c40ae913922515edb225698d819290fc0132787"
  },
  {
    "bytes": 494764,
    "mode": "0o644",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/lib/clang/19/lib/linux/libclang_rt.builtins-aarch64-android.a",
    "sha256": "9c94855d5c2e6db3797dc4b45fc4122927bd508944ac8ca4f4519c68a58f2ab1"
  },
  {
    "bytes": 3904,
    "mode": "0o644",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30/crtbegin_dynamic.o",
    "sha256": "296e12ede5658bf6884a9eb3f3ec7efd128e28be594646d0517bedbb34aa2775"
  },
  {
    "bytes": 840,
    "mode": "0o644",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30/crtend_android.o",
    "sha256": "60ac71634f21a7b2ba70e0c60deaaeee2058f4aa06b7000dc63677771a87c3b6"
  },
  {
    "bytes": 240296,
    "mode": "0o755",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30/libc.so",
    "sha256": "73ff2a95bf0d41580e916bcbd3098e9caf37ea92801a41a820f187370a70c2de"
  },
  {
    "bytes": 12808,
    "mode": "0o755",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30/libdl.so",
    "sha256": "6b7c20127519af57a28f6e033c1edd4462401c9b683147225926669d34366f46"
  },
  {
    "bytes": 53704,
    "mode": "0o755",
    "path": "android-ndk-r28c/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/30/libm.so",
    "sha256": "b9399e8d5e054f8fc5052c354500470e857950cc88f45816c6c46b9ebab454aa"
  }
]
MANIFEST=dict({'bytes': 1843959, 'sha256': '8831cef0bb93afed3f217eb4210c4c0abbcb3f8f57990aad2fd869771622f77d'},path=CONFIG["ndk_manifest"])
RECOVERY=dict(CONFIG["recovery_result"])
RECOVERY_JOB="explicit-offline-link-provenance"

def ident(s):
 return (s.st_dev,s.st_ino,s.st_mode,s.st_uid,s.st_gid,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
def pin(path):
 path=Path(path); fd=os.open(path,os.O_RDONLY|os.O_CLOEXEC|os.O_NOFOLLOW)
 try:
  before=os.fstat(fd); assert stat.S_ISREG(before.st_mode) and before.st_nlink==1,str(path)
  h=hashlib.sha256(); count=0
  while True:
   data=os.read(fd,1024*1024)
   if not data:break
   count+=len(data); h.update(data)
  assert count==before.st_size and ident(os.fstat(fd))==ident(before) and ident(path.lstat())==ident(before),str(path)
  return {"path":str(path),"bytes":count,"sha256":h.hexdigest()}
 finally:os.close(fd)
def checked(spec):
 actual=pin(spec["path"])
 assert actual=={k:spec[k] for k in ("path","bytes","sha256")},actual
 return actual
def put(path,data):
 fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW|os.O_CLOEXEC,0o600)
 try:
  with os.fdopen(fd,"wb",closefd=False) as f:f.write(data);f.flush();os.fsync(fd)
 finally:os.close(fd)
 return pin(path)
def encoded(value):
 return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode()
def header_pin(path,manifest,depth=0):
 assert depth<8
 path=Path(os.path.normpath(str(path))); source={x["path"]:x for x in SOURCES}
 if str(path) in source:return {"logical_path":str(path),"content":checked(source[str(path)])}
 rel=str(path.relative_to(TOOL_ROOT))
 assert rel in manifest and rel.startswith((PREFIX+"sysroot/usr/include/",PREFIX+"lib/clang/19/include/")),rel
 row=manifest[rel]; st=path.lstat()
 if "symlink" in row:
  assert stat.S_ISLNK(st.st_mode) and os.readlink(path)==row["symlink"] and not os.path.isabs(row["symlink"]),rel
  target=Path(os.path.normpath(str(path.parent/row["symlink"])));target.relative_to(TOOL_ROOT)
  return {"logical_path":str(path),"manifest_symlink":row["symlink"],"target":header_pin(target,manifest,depth+1)}
 expected={"path":str(path),"bytes":row["bytes"],"sha256":row["sha256"]}
 if stat.S_ISLNK(st.st_mode):
  target=OLD/rel; assert os.readlink(path)==str(target),(rel,"unexpected retained link")
  content=checked(dict(expected,path=str(target)))
  assert path.lstat().st_ino==st.st_ino and os.readlink(path)==str(target)
  return {"logical_path":str(path),"retained_target":str(target),"content":content}
 return {"logical_path":str(path),"content":checked(expected)}
def dependencies(dep,obj,manifest):
 text=dep.read_text().replace("\\\n",""); target,names=text.split(":",1)
 assert shlex.split(target)==[str(obj)]
 paths=shlex.split(names)
 assert paths and len(paths)==len(set(paths)) and all(os.path.isabs(p) for p in paths)
 return [header_pin(p,manifest) for p in sorted(paths)]
def elf(path):
 ref=pin(path);data=Path(path).read_bytes()
 assert len(data)==ref["bytes"] and data[:7]==b"\x7fELF\x02\x01\x01"
 e=struct.unpack_from("<HHIQQQIHHHHHH",data,16)
 et,machine,version,entry,phoff,shoff,flags,ehsize,phsize,phnum,shsize,shnum,shstr=e
 assert et==3 and machine==183 and version==1 and entry and ehsize==64 and phsize==56 and 1<=phnum<=32
 assert phoff+phnum*phsize<=len(data)
 ph=[struct.unpack_from("<IIQQQQQQ",data,phoff+i*phsize) for i in range(phnum)]
 loads=[x for x in ph if x[0]==1]
 assert loads and all((x[1]&3)!=3 and x[5]<=x[6] for x in loads)
 assert all(x[2]+x[5]<=len(data) for x in ph if x[5])
 interp=[x for x in ph if x[0]==3];assert len(interp)==1;i=interp[0]
 assert data[i[2]:i[2]+i[5]]==b"/system/bin/linker64\x00"
 stack=[x for x in ph if x[0]==0x6474e551];assert len(stack)==1 and not(stack[0][1]&1)
 assert any(x[0]==0x6474e552 for x in ph)
 dynamic=[x for x in ph if x[0]==2];assert len(dynamic)==1 and dynamic[0][5]%16==0
 d=dynamic[0];values=[]
 for offset in range(d[2],d[2]+d[5],16):
  tag,value=struct.unpack_from("<qQ",data,offset);values.append((tag,value))
  if tag==0:break
 assert values and values[-1][0]==0
 assert all(t not in (15,22,29) for t,v in values),"RPATH/TEXTREL/RUNPATH"
 def one(tag):
  v=[value for t,value in values if t==tag];assert len(v)==1;return v[0]
 addr,size=one(5),one(10);segments=[x for x in loads if x[3]<=addr and addr+size<=x[3]+x[5]]
 assert len(segments)==1
 start=segments[0][2]+addr-segments[0][3];strings=data[start:start+size];needed=[]
 for tag,value in values:
  if tag==1:
   assert value<len(strings);end=strings.index(b"\x00",value);needed.append(strings[value:end].decode("ascii"))
 assert len(needed)==len(set(needed)) and "libc.so" in needed and set(needed)<={"libc.so","libdl.so","libm.so"},needed
 flags1=one(0x6ffffffb);assert flags1&0x08000000 and flags1&1,"PIE/NOW"
 assert pin(path)==ref
 return {"artifact":ref,"machine":"AArch64","type":"ET_DYN/PIE","interpreter":"/system/bin/linker64",
         "needed":needed,"relro":True,"bind_now":True,"executable_stack":False,
         "writable_executable_load":False,"rpath":False,"android_binary_executed":False}

def command(report,name,argv,env):
 out=OUT/(name+".stdout");err=OUT/(name+".stderr");record={"name":name,"argv":argv,"exit_code":None}
 report["commands"].append(record)
 with out.open("xb") as so,err.open("xb") as se:
  try:
   proc=subprocess.run(argv,cwd=OUT,env=env,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=180,check=False)
   record["exit_code"]=proc.returncode
  except subprocess.TimeoutExpired:record["timeout"]=True
  finally:so.flush();se.flush();os.fsync(so.fileno());os.fsync(se.fileno())
 record["stdout"]=pin(out);record["stderr"]=pin(err)
 assert record["exit_code"]==0,record
def main():
 if sys.argv[1:]!=["--execute"]:raise SystemExit("HOST cross-build only: requires exactly --execute")
 os.umask(0o077)
 assert len(SOURCES)==7 and len(SEVEN)==7 and sum(x["bytes"] for x in SEVEN)==897468
 checked(RECOVERY);recovery=json.loads(Path(RECOVERY["path"]).read_text())
 assert recovery["schema"]=="hepta.mini47.official-ndk-seven-recovery.v1" and recovery["passed"] is True
 assert recovery["exact_members"]==SEVEN and recovery["selected_files"]==7 and recovery["restored_bytes"]==897468
 assert recovery["current_tools"]==TOOLS and recovery["compiler_invocations"]==recovery["phone_operations"]==0
 assert recovery["old_broad_selector_executed"] is False
 checked(MANIFEST);rows=json.loads(Path(MANIFEST["path"]).read_text())["files"]
 manifest={x["path"]:x for x in rows};assert len(manifest)==len(rows)
 sources=[checked(x) for x in SOURCES];tools=[checked(x) for x in TOOLS];selected=[]
 for m in SEVEN:
  assert {k:manifest[m["path"]][k] for k in ("path","bytes","sha256","mode")}==m and "symlink" not in manifest[m["path"]]
  selected.append(checked(dict(m,path=str(CARRIER/m["path"]))))
 assert sorted(recovery["restored"],key=lambda x:x["path"])==sorted(selected,key=lambda x:x["path"])
 OUT.mkdir(mode=0o700,parents=False,exist_ok=False);(OUT/"tmp").mkdir(mode=0o700,exist_ok=False)
 report={"schema":"hepta.mini47.standalone-android-build.v1","passed":False,
  "source_inputs":sources,"tool_inputs":tools,"recovered_link_inputs":selected,
  "ndk_manifest":MANIFEST,"recovery_result":RECOVERY,"original_recovery_job":RECOVERY_JOB,
  "commands":[],"header_inputs":{},"compiler_invocations":0,"linker_invocations":0,
  "android_binary_executions":0,"phone_operations":0,"lease_operations":0,"target_file_deletions":0,
  "sdk_downloads":0,"peer_paths_modified":False,"old_broad_selector_executed":False,
  "retirement_eligible":False,"android_lease_qualified":False,
  "final_mini5_acceptance_bound":False,"original_guard_transport_bound":False,"outputs":[]}
 try:
  clang=TOOLS[0]["path"];lld=TOOLS[1]["path"]
  assert Path(clang).name=="clang-19" and Path(lld).name=="lld"
  linker=OUT/"ld.lld";os.symlink(lld,linker)
  assert os.readlink(linker)==lld
  report["linker_driver_alias"]={"path":str(linker),"target":lld,"target_pin":TOOLS[1]}
  env={"PATH":"/usr/bin:/bin","LANG":"C","LC_ALL":"C","TMPDIR":str(OUT/"tmp")}
  base=[clang,"--target=aarch64-linux-android30","--sysroot="+str(NDK/"sysroot")]
  common=["-std=c11","-O2","-fPIE","-fno-common","-Wall","-Wextra","-Werror","-Wno-unused-function","-I",str(SOURCE)]
  units=[("retire","mini47_retire.c"),("sha","SHA_SAME_FD.review.c"),("probe","mini47_lease_probe.c")]
  for name,filename in units:
   obj=OUT/(name+".o");dep=OUT/(name+".d")
   argv=base+common+["-MD","-MF",str(dep),"-MT",str(obj),"-c",str(SOURCE/filename),"-o",str(obj)]
   report["compiler_invocations"]+=1;command(report,"compile-"+name,argv,env)
   report["header_inputs"][name]=dependencies(dep,obj,manifest)
  arm=CARRIER/PREFIX/"sysroot/usr/lib/aarch64-linux-android/30"
  crt_begin=arm/"crtbegin_dynamic.o";crt_end=arm/"crtend_android.o"
  builtins=CARRIER/PREFIX/"lib/clang/19/lib/linux/libclang_rt.builtins-aarch64-android.a"
  unwind=CARRIER/PREFIX/"lib/clang/19/lib/linux/aarch64/libunwind.a"
  for name,objects in [("mini47_retire",["retire.o","sha.o"]),("mini47_lease_probe",["probe.o"])]:
   argv=base+["-fuse-ld="+str(linker),"-fPIE","-pie","-nostdlib",
    "-Wl,-z,relro,-z,now,-z,noexecstack,--no-undefined,--build-id=sha1,--hash-style=gnu",
    "-Wl,-dynamic-linker,/system/bin/linker64",str(crt_begin)]+[str(OUT/x) for x in objects]+[
    "-Wl,--start-group",str(builtins),str(unwind),str(arm/"libc.so"),str(arm/"libdl.so"),str(arm/"libm.so"),
    "-Wl,--end-group",str(crt_end),"-o",str(OUT/name)]
   report["linker_invocations"]+=1;command(report,"link-"+name,argv,env);report["outputs"].append(elf(OUT/name))
  for name,filename in units:
   assert dependencies(OUT/(name+".d"),OUT/(name+".o"),manifest)==report["header_inputs"][name]
  assert os.readlink(linker)==lld
  for spec in SOURCES+TOOLS+selected+[MANIFEST,RECOVERY]:checked(spec)
  report["passed"]=True
 except Exception as e:
  report["error"]=type(e).__name__+": "+str(e);report["traceback"]=traceback.format_exc()
 ref=put(OUT/"RESULT.json",encoded(report))
 fd=os.open(OUT,os.O_RDONLY|os.O_DIRECTORY|os.O_CLOEXEC|os.O_NOFOLLOW)
 try:os.fsync(fd)
 finally:os.close(fd)
 print(json.dumps({"passed":report["passed"],"result":ref,"binaries":[x["artifact"] for x in report["outputs"]],
                   "phone_operations":0,"retirement_eligible":False}),flush=True)
 return 0 if report["passed"] else 1
if __name__=="__main__":sys.exit(main())
