#!/usr/bin/env python3
"""Host-only extraction/ELF name isolation from the exact official Mobi0.4.8 APK."""
import argparse,hashlib,json,re,struct,subprocess,zipfile
from pathlib import Path
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--apk",type=Path,required=True,help="Unmodified official v0.4.8 release APK")
parser.add_argument("--out",type=Path,required=True,help="New output directory; never an installed App directory")
parser.add_argument("--readelf",type=Path,default=Path("/usr/bin/readelf"))
parser.add_argument("--pins",type=Path,default=Path(__file__).with_name("integration-pins.json"))
args=parser.parse_args()
APK=args.apk.resolve();OUT=args.out.resolve();READELF=args.readelf.resolve()
PINS=json.loads(args.pins.read_text(encoding="utf-8"))
assert PINS["upstream_commit"]=="a48fdd02e25ef9502e61c5b77e1da8f2febbded9" and PINS["version"]=="v0.4.8"
assert not OUT.exists(),"output directory must be new"
APK_SHA="e55ab1b614780ae337de5de4c4c898042f9f351d913b17647e4025557c3642a5"
SELECTED=("libmobiinfer.so","libggml-base.so","libggml-cpu.so","libggml-hexagon.so","libggml-htp-v79.so","libggml.so","libllama-common.so","libllama.so","libmtmd.so","libomni.so","libomp.so")
REPLACEMENTS=((b"libggml",b"libm048"),(b"libllama",b"libm048a"),(b"libomni",b"libm08o"),(b"libmtmd",b"libm08t"),(b"libomp",b"libm48"),(b"libmobiinfer",b"libm048infer"))
SYSTEM={"libm.so","libdl.so","libc.so","liblog.so","libandroid.so","libgcc.so"}
def sha(raw):return hashlib.sha256(raw).hexdigest()
def renamed(name):
 data=name.encode()
 for old,new in REPLACEMENTS:data=data.replace(old,new)
 return data.decode()
def sections(raw):
 assert raw[:4]==b"\x7fELF"and raw[5]==1,"little-endian ELF required"
 cls=raw[4]
 if cls==2:h=struct.unpack_from("<16sHHIQQQIHHHHHH",raw);fmt="<IIQQQQIIQQ"
 elif cls==1:h=struct.unpack_from("<16sHHIIIIIHHHHHH",raw);fmt="<IIIIIIIIII"
 else:raise AssertionError("unknown ELF class")
 shoff,entsize,count,names_idx=h[6],h[11],h[12],h[13]
 assert 0<count<512 and entsize==struct.calcsize(fmt)
 rows=[struct.unpack_from(fmt,raw,shoff+i*entsize)for i in range(count)]
 names_row=rows[names_idx];names=raw[names_row[4]:names_row[4]+names_row[5]]
 result=[]
 for i,row in enumerate(rows):
  offset,size=row[4],row[5];name=names[row[0]:].split(b"\0",1)[0].decode()
  if row[1]!=8:assert 0<=offset<=len(raw) and offset+size<=len(raw)
  result.append({"index":i,"name":name,"type":row[1],"flags":row[2],"offset":offset,"bytes":size})
 return h[2],result
def isolate(raw):
 machine,rows=sections(raw);out=bytearray(raw);replacements=[]
 for row in rows:
  if row["flags"]&4 or row["type"]not in (1,3)or row["bytes"]==0:continue
  start=row["offset"];end=start+row["bytes"];data=bytes(out[start:end]);counts={}
  for old,new in REPLACEMENTS:
   assert len(old)==len(new)
   pattern=re.compile(rb"(?<![A-Za-z0-9_])"+re.escape(old))
   count=len(pattern.findall(data))
   if count:counts[old.decode()]=count;data=pattern.sub(new,data)
  if counts:out[start:end]=data;replacements.append({"section":row["name"],"counts":counts})
 result=bytes(out);assert len(result)==len(raw)
 executable=[]
 for row in rows:
  if row["flags"]&4:
   start=row["offset"];end=start+row["bytes"]
   assert raw[start:end]==result[start:end],"instruction section changed"
   executable.append({"section":row["name"],"bytes":row["bytes"],"sha256":sha(raw[start:end])})
 for old,_ in REPLACEMENTS:assert re.search(rb"(?<![A-Za-z0-9_])"+re.escape(old),result) is None,"unhandled standalone old library name"
 return result,{"machine":machine,"replacements":replacements,"executable_sections_unchanged":executable}
def elf(path,arguments):
 r=subprocess.run([str(READELF),*arguments,str(path)],capture_output=True,check=True)
 return r.stdout.decode()
def main():
 raw=APK.read_bytes();assert len(raw)==34082829 and sha(raw)==APK_SHA
 out=OUT;lib=out/"lib/arm64-v8a";lib.mkdir(parents=True,exist_ok=False)
 rows=[];symbols={}
 with zipfile.ZipFile(APK)as z:
  for name in SELECTED:
   original=z.read("lib/arm64-v8a/"+name);data,changes=isolate(original);new=renamed(name)
   path=lib/new;path.write_bytes(data)
   dynamic=elf(path,["-dW"]);dynsym=elf(path,["--dyn-syms","--wide"])
   source=out/"original-native"/name
   source.parent.mkdir(exist_ok=True);source.write_bytes(original)
   assert source.read_bytes()==original,"official extraction source mismatch"
   assert changes["machine"]==(164 if name=="libggml-htp-v79.so" else 183),"expected ARM64 or v79 DSP ELF"
   assert elf(source,["--dyn-syms","--wide"])==dynsym,"dynamic symbol identities changed"
   (out/(new+".dynamic.txt")).write_text(dynamic)
   (out/(new+".dynsym.txt")).write_text(dynsym)
   needed=re.findall(r"\(NEEDED\).*?\[(.*?)\]",dynamic)
   soname=re.findall(r"\(SONAME\).*?\[(.*?)\]",dynamic)
   assert soname==[new],(name,soname,new)
   rows.append({"source_filename":name,"source_sha256":sha(original),"filename":new,"bytes":len(data),"sha256":sha(data),"needed":needed,"soname":soname[0],**changes})
   symbols[new]=[line.split()[-1]for line in dynsym.splitlines()if"Java_com_mobiinfer_demo_LlamaEngine_"in line]
 names={r["filename"]for r in rows}
 for row in rows:assert all(x in names|SYSTEM for x in row["needed"]),(row["filename"],row["needed"])
 expected={Path(r["apk_path"]).name:r for r in PINS["native_libraries"]}
 assert len(expected)==11 and names==set(expected),"pinned native file set differs"
 for row in rows:
  pin=expected[row["filename"]]
  assert row["bytes"]==pin["bytes"] and row["sha256"]==pin["sha256"],"reproduced native bytes differ: "+row["filename"]
 result={"schema":"hepta.mobi048.native-host-pack.v1","source_apk_sha256":APK_SHA,"upstream_tag":"v0.4.8","upstream_commit":"a48fdd02e25ef9502e61c5b77e1da8f2febbded9","files":rows,"total_native_bytes":sum(r["bytes"]for r in rows),"expected_jni_class":"com.mobiinfer.demo.LlamaEngine","jni_exports":symbols[renamed("libmobiinfer.so")],"system_libraries":sorted(SYSTEM),"device_executed":False,"phone_contacted":False,"drop_in_compatibility_claimed":False,"must_use_fresh_dedicated_process":True,"reason":"ELF filenames are isolated; generic ggml/llama symbols are unchanged and must not interpose on existing Hepta runtimes"}
 manifest=json.dumps(result,ensure_ascii=False,indent=2)+"\n"
 assert sha(manifest.encode())==PINS["runtime_pack_manifest_sha256"],"complete audited pack manifest differs"
 (out/"PACK.json").write_text(manifest)
 print(json.dumps({"output":str(out),"files":len(rows),"total_native_bytes":result["total_native_bytes"],"jni_exports":len(result["jni_exports"]),"phone_contacted":False}))
if __name__=="__main__":main()
