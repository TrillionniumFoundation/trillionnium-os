"""Exact reviewed functions; complete prior history plus actual096 preservation roots. No import-time phone effects."""
import hashlib,io,json,os,re,shlex,stat,time,zipfile,zlib
from pathlib import Path
R=Path('/home/qq/hepta-razr-root1876-20261129')
PKG='org.trillionnium.hepta.local'
UID=10481
HASH=re.compile(r'[0-9a-f]{64}')
BUSY = ('libhepta_local_runner.so', 'BackgroundDisplayBroker', 'libhepta_ui_venus', 'libhepta_mobi', 'libhepta_local_vlm_runner.so', 'org.trillionnium.hepta.displayprobe.VirtualDisplayProbe', 'PublicProfileBusinessRecoveryMain', 'PublicProfileRetainedPreparationCleanupMain', 'hepta-model-bakeoff100', 'ReadOnlyModelComparisonMain')
MODEL_ORIGINAL_FILES=('files/runs/19c9966d34a8417690086d37b14570a8/generation-cleanup-0440957e2c234de98f465bab90233fe0.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/app-delivery.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/app-receipt.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/native-result.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/owner.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/raw.txt', 'files/runs/19c9966d34a8417690086d37b14570a8/worker-generation.identity', 'files/runs/4927256af0b64380bb2cf0ad2382b77d/vlm-task-pending.json', 'files/runs/4927256af0b64380bb2cf0ad2382b77d/vlm-task-terminal.json')
PRIVATE_PARENTS = ('files', 'files/runs', 'files/runs/19c9966d34a8417690086d37b14570a8', 'files/runs/4927256af0b64380bb2cf0ad2382b77d', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040')
PRIVATE_DIRS = ('shared_prefs', 'files/control-tasks', 'files/session-recovery', 'files/session-acknowledgements', 'files/model-bakeoff100-5788fe8f07914cf88d0aa85a32b19158', 'files/model-bakeoff100-fd500acf216847089ab95e4de51fa813', 'files/runs')
PRIVATE_FILES = ('files/control-session.json', 'files/model/runtime-config.json', 'files/background-session.active.json', 'files/web-helper.active.json', 'files/control-session.interrupted.json', 'files/background-permission-interrupted.json', 'files/qualification-scope.json', 'files/control-session.json.bak', 'files/control-session.json.new', 'files/runs/19c9966d34a8417690086d37b14570a8/generation-cleanup-0440957e2c234de98f465bab90233fe0.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/app-delivery.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/app-receipt.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/native-result.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/owner.json', 'files/runs/19c9966d34a8417690086d37b14570a8/vlm/c03920f7ec1546d68cf4e81935480040/raw.txt', 'files/runs/19c9966d34a8417690086d37b14570a8/worker-generation.identity', 'files/runs/4927256af0b64380bb2cf0ad2382b77d/vlm-task-pending.json', 'files/runs/4927256af0b64380bb2cf0ad2382b77d/vlm-task-terminal.json')


def need(value,message):
 if not value:raise ValueError(message)


def sha(raw):return hashlib.sha256(raw).hexdigest()


def encoded(value):return (json.dumps(value,sort_keys=True,indent=2,ensure_ascii=False,allow_nan=False)+"\n").encode()


def decode(raw):
 def pairs(items):
  out={}
  for k,v in items:need(k not in out,"duplicate JSON key");out[k]=v
  return out
 return json.loads(raw.decode("utf-8"),object_pairs_hook=pairs,parse_constant=lambda x:(_ for _ in ()).throw(ValueError(x)))


def regular(path,limit=512*1024*1024):
 p=Path(path);need(p.is_absolute() and p.resolve()==p,"absolute unaliased file required")
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,"regular bounded one-link file required")
 raw=p.read_bytes();b=p.lstat()
 need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns),"file changed while reading")
 return raw


def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))


def read_ref(value):
 need(type(value) is dict and set(value)=={"path","bytes","sha256"} and type(value["bytes"]) is int
      and 0<=value["bytes"]<=512*1024*1024 and type(value["sha256"]) is str and HASH.fullmatch(value["sha256"]),"closed file reference required")
 raw=regular(value["path"]);need(len(raw)==value["bytes"] and sha(raw)==value["sha256"],"referenced bytes differ")
 return raw


def obj(value):return decode(read_ref(value))


def put(path,value):
 raw=value if type(value) is bytes else encoded(value)
 fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 try:
  with os.fdopen(fd,"wb",closefd=False) as f:f.write(raw);f.flush();os.fsync(f.fileno())
 finally:os.close(fd)
 return ref(path)


def fsync_directory(path):
 fd=os.open(path,os.O_RDONLY|os.O_DIRECTORY|os.O_NOFOLLOW)
 try:os.fsync(fd)
 finally:os.close(fd)


def create_claim(path,value):
 reference=put(path,value);fsync_directory(path.parent);return reference


def output_dir(path):
 need(path.is_absolute() and path.resolve()==path and R in path.parents and not path.exists(),"new unaliased task-root output required")
 path.mkdir(mode=0o700);return path


def fixed_install_argv(adb,apk):
 need(Path(apk).is_absolute() and Path(apk).resolve()==Path(apk),"bound absolute APK required")
 return list(adb)+["install","-r","--no-streaming",str(apk)]


def verify_processes(raw):
 need(type(raw) is bytes and raw.endswith(b"\n"),"complete process dump required")
 t=raw.decode("utf-8")
 need(re.match(r"\s*PID\s+ARGS\s*\n",t) and not any(x in t for x in BUSY),"active model/broker/outer or unknown process census")
 return sha(raw)


def physical_history_projection(row):
 # physical_display_guard.activities emits list-valued A=/I= fields; the
 # independently parsed Recents/history API takes one affinity and task_intents.
 need(type(row) is dict and row.get("kind") in ("task","activity"),"unknown physical history row kind")
 common={"kind","token","task_id","user_id"}
 expected=common|({"parent_task_id","affinity","intent"} if row["kind"]=="task" else {"component"})
 need(set(row)==expected,"unknown physical history row shape")
 need(type(row["token"]) is str and re.fullmatch(r"[0-9a-f]+",row["token"])
      and type(row["task_id"]) is int and row["task_id"]>=0
      and type(row["user_id"]) is int and row["user_id"]>=0,"physical task/user/token identity malformed")
 component=r"[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+"
 if row["kind"]=="activity":
  need(type(row["component"]) is str and re.fullmatch(component,row["component"]),"physical activity component malformed")
  return dict(component=row["component"])
 parent=row["parent_task_id"]
 need(parent is None or type(parent) is int and parent>=0 and parent!=row["task_id"],"physical parent identity malformed")
 affinity,intents=row["affinity"],row["intent"]
 need(type(affinity) is list and len(affinity)<=1 and all(type(x) is str and re.fullmatch(r"[^\s|\x00-\x1f\x7f]+",x) for x in affinity),
      "physical affinity must be the complete optional string list")
 need(type(intents) is list and len(intents)<=1 and all(type(x) is str and re.fullmatch(component,x) for x in intents),
      "physical intent must be the complete optional component list")
 return dict(affinity=affinity[0] if affinity else None,task_intents=list(intents))


def projection_history(snapshot,parsed,a,w,details,history):
 guard=snapshot["physical_screens"]
 need(guard.get("schema")=="hepta.physical-screens.snapshot.v1" and guard.get("known") is True
      and guard.get("raw_sha256",{}).get("activities")==sha(a),"complete physical snapshot/raw identity required")
 physical=guard["physical"]
 need(set(physical)=={"0","1"},"both physical screens required")
 for display in ("0","1"):
  need(type(physical[display]["tasks"]) is list,"complete physical row list required")
  for row in physical[display]["tasks"]:
   need(not history.owned(physical_history_projection(row)),"live Hepta physical task would be closed")
 # Full UID/Recents/activity/window/IME ownership still uses its original exact
 # parser and unchanged rules; the conversion above supplies no absence grant.
 return history.verify(parsed,a,w,details)


def proof_ids_absent(prior,parsed):
 ids=set(prior.get("owned_task_ids",[]))
 all_ids={int(k) for s in ("live_tasks","internal","hidden","visible") for k in parsed[s]}
 need(not ids&all_ids,"last completed owned task reappeared")


def compare_samples(samples):
 need(len(samples)==2 and samples[1]["started_monotonic_ns"]>=samples[0]["finished_monotonic_ns"]+200_000_000,"two independent spaced samples required")
 need(samples[0]["physical_devices"]==samples[1]["physical_devices"],"physical device identities changed")
 need(samples[0]["hepta_history"]==samples[1]["hepta_history"],"inactive Hepta history changed during update observation")
 return True


def private_inventory_script():
 # Fixed read-only roots. Toybox find batches argv; no per-file shell/stat/hash forks.
 # Both full NUL membership censuses and all before/after stat rows are retained.
 roots=" ".join(shlex.quote(x) for x in PRIVATE_DIRS)
 singles=" ".join(shlex.quote(x) for x in PRIVATE_FILES)
 parents=" ".join(shlex.quote(x) for x in PRIVATE_PARENTS)
 script="""set -efu
set -o pipefail
export LC_ALL=C
members() {
 for p in """+parents+"""; do
  [ ! -L "$p" ] && [ -d "$p" ] || exit 78
  printf '%s\\0' "$p"
 done
 for root in """+roots+"""; do
  [ ! -L "$root" ] || exit 61
  if [ ! -e "$root" ]; then printf 'A|%s\\0' "$root"; continue; fi
  [ -d "$root" ] || exit 62
  find "$root" -print0 || exit 63
 done
 for p in """+singles+"""; do
  [ ! -L "$p" ] || exit 64
  if [ ! -e "$p" ]; then printf 'A|%s\\0' "$p"; continue; fi
  [ -f "$p" ] || exit 65
  printf '%s\\0' "$p"
 done
}
stats() {
 for p in """+parents+"""; do
  [ ! -L "$p" ] && [ -d "$p" ] || exit 79
  stat -c 'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z' "$p" || exit 80
 done
 for root in """+roots+"""; do
  [ ! -L "$root" ] || exit 66
  if [ ! -e "$root" ]; then continue; fi
  [ -d "$root" ] || exit 67
  find "$root" -print0 | xargs -0 -r -n 64 -s 16384 stat -c 'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z' || exit 68
 done
 for p in """+singles+"""; do
  [ ! -L "$p" ] || exit 69
  if [ ! -e "$p" ]; then continue; fi
  [ -f "$p" ] || exit 70
  stat -c 'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z' "$p" || exit 71
 done
}
hashes() {
 for root in """+roots+"""; do
  [ ! -L "$root" ] || exit 72
  if [ ! -e "$root" ]; then continue; fi
  [ -d "$root" ] || exit 73
  find "$root" -type f -print0 | xargs -0 -r -n 64 -s 16384 sha256sum || exit 74
 done
 for p in """+singles+"""; do
  [ ! -L "$p" ] || exit 75
  if [ ! -e "$p" ]; then continue; fi
  [ -f "$p" ] || exit 76
  sha256sum "$p" || exit 77
 done
}
{
printf '%s\\0' 'HEPTA-ORDINARY-PRESERVE-2'
members
printf '%s\\0' 'END-MEMBERS-BEFORE'
stats
printf '%s\\0' 'END-STAT-BEFORE'
hashes
printf '%s\\0' 'END-SHA256'
stats
printf '%s\\0' 'END-STAT-AFTER'
members
printf '%s\\0' 'END-MEMBERS-AFTER' 'HEPTA-ORDINARY-PRESERVE-END'
} | gzip -c -1
"""

 # Keep every fixed path and all original shell guards. A recursive root owns
 # the emission of its descendants; explicit parent/single loops still validate
 # those paths but do not emit a second member/stat/hash for the same inode.
 need(len(set(PRIVATE_DIRS))==len(PRIVATE_DIRS)
      and not any(a!=b and b.startswith(a+"/") for a in PRIVATE_DIRS for b in PRIVATE_DIRS),
      "recursive preservation roots must be disjoint")
 covered=lambda p:any(p==d or p.startswith(d+"/") for d in PRIVATE_DIRS)
 covered_parents=tuple(p for p in PRIVATE_PARENTS if covered(p))
 covered_files=tuple(p for p in PRIVATE_FILES if covered(p))
 need(covered_parents and set(covered_files)==set(MODEL_ORIGINAL_FILES),
      "only the exact required model originals may overlap current recursive roots")
 def emission_once(paths,statement):
  # All case labels are fixed literal paths, not a runtime de-duplication filter.
  return '  case "$p" in '+"|".join(shlex.quote(p) for p in paths)+') : ;; *) '+statement+' ;; esac'
 edits=(
  ('  [ ! -L "$p" ] && [ -d "$p" ] || exit 78\n  printf \'%s\\0\' "$p"',
   '  [ ! -L "$p" ] && [ -d "$p" ] || exit 78\n'+emission_once(covered_parents,'printf \'%s\\0\' "$p"')),
  ('  [ -f "$p" ] || exit 65\n  printf \'%s\\0\' "$p"',
   '  [ -f "$p" ] || exit 65\n'+emission_once(covered_files,'printf \'%s\\0\' "$p"')),
  ('  [ ! -L "$p" ] && [ -d "$p" ] || exit 79\n  stat -c \'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z\' "$p" || exit 80',
   '  [ ! -L "$p" ] && [ -d "$p" ] || exit 79\n'+emission_once(covered_parents,'stat -c \'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z\' "$p" || exit 80')),
  ('  [ -f "$p" ] || exit 70\n  stat -c \'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z\' "$p" || exit 71',
   '  [ -f "$p" ] || exit 70\n'+emission_once(covered_files,'stat -c \'S|%n|%d|%i|%f|%h|%u|%g|%s|%y|%z\' "$p" || exit 71')),
  ('  [ -f "$p" ] || exit 76\n  sha256sum "$p" || exit 77',
   '  [ -f "$p" ] || exit 76\n'+emission_once(covered_files,'sha256sum "$p" || exit 77')),
 )
 for original,replacement in edits:
  need(script.count(original)==1,"exact original inventory emission anchor")
  script=script.replace(original,replacement,1)
 return script


def decode_private_inventory(raw):
 # This one transport is a bounded single gzip stream. CRC/ISIZE and exact EOF
 # are checked by zlib; extra members/trailing bytes and expansion overflow reject.
 need(type(raw) is bytes and 0<len(raw)<=8*1024*1024,"bounded compressed preservation stream required")
 need(raw.startswith(b"\x1f\x8b\x08"),"gzip deflate preservation stream required")
 try:
  reader=zlib.decompressobj(16+zlib.MAX_WBITS)
  value=reader.decompress(raw,64*1024*1024+1)
  need(len(value)<=64*1024*1024 and not reader.unconsumed_tail,"preservation expansion exceeds bound")
  need(reader.eof and not reader.unused_data,"complete single gzip stream and exact EOF required")
  need(reader.flush()==b"","gzip has unexpected pending expansion")
 except zlib.error as error:
  raise ValueError("preservation gzip CRC/size/stream validation failed") from error
 need(value.startswith(b"HEPTA-ORDINARY-PRESERVE-2\0"),"gzip payload must be the complete v2 inventory format")
 return value


def parse_private_inventory_v2(raw):
 need(type(raw) is bytes and 0<len(raw)<=64*1024*1024,"bounded full preservation inventory required")
 header=b"HEPTA-ORDINARY-PRESERVE-2\0";ending=b"HEPTA-ORDINARY-PRESERVE-END\0"
 need(raw.startswith(header) and raw.endswith(ending),"complete batched preservation framing required")
 rest=raw[len(header):]
 sections=[]
 for marker in (b"END-MEMBERS-BEFORE\0",b"END-STAT-BEFORE\0",b"END-SHA256\0",b"END-STAT-AFTER\0",b"END-MEMBERS-AFTER\0"):
  need(rest.count(marker)==1,"complete unique batched section framing required")
  value,rest=rest.split(marker,1);sections.append(value)
 need(rest==ending,"batched preservation trailing data")
 def members(data):
  need(data.endswith(b"\0"),"complete NUL member census required")
  out={}
  for token in data[:-1].split(b"\0"):
   value=token.decode("utf-8");absent=value.startswith("A|");name=value[2:] if absent else value;p=Path(name)
   need(re.fullmatch(r"[A-Za-z0-9_./-]+",name) and not p.is_absolute() and ".." not in p.parts and str(p)==name
        and (name in PRIVATE_FILES+PRIVATE_PARENTS or any(name==d or name.startswith(d+"/") for d in PRIVATE_DIRS)),"private preservation root/path differs")
   need(name not in out,"duplicate batched member")
   need(not absent or name in PRIVATE_DIRS+PRIVATE_FILES,"only a fixed root may be absent")
   out[name]=absent
  need(0<len(out)<=80000 and all(p in out for p in PRIVATE_DIRS+PRIVATE_FILES+PRIVATE_PARENTS),"complete fixed-root membership required")
  return out
 before_members=members(sections[0]);after_members=members(sections[4])
 need(before_members==after_members,"full before/after membership changed")
 present={p for p,a in before_members.items() if not a}
 def stats(data):
  need(not data or data.endswith(b"\n"),"complete stat lines required")
  need(b"\0" not in data,"invalid stat delimiter")
  out={}
  for line in data.decode("utf-8").splitlines():
   cells=line.split("|")
   need(len(cells)==11 and cells[0]=="S" and cells[1] in present,"complete stat row for exact member required")
   need(cells[1] not in out,"duplicate stat member")
   out[cells[1]]=cells
  need(set(out)==present,"full stat census/membership mismatch")
  return out
 before=stats(sections[1]);after=stats(sections[3])
 need(before==after,"full before/after inode metadata changed while hashing")
 data=sections[2];need(not data or data.endswith(b"\n"),"complete SHA lines required")
 digests={}
 for line in data.decode("utf-8").splitlines():
  m=re.fullmatch(r"([0-9a-f]{64})  ([A-Za-z0-9_./-]+)",line)
  need(m is not None and m[2] in present and m[2] not in digests,"unique complete SHA for exact member required")
  digests[m[2]]=m[1]
 legacy=["HEPTA-ORDINARY-PRESERVE-1"];regular_files=set()
 for name in sorted(before_members):
  if before_members[name]:legacy.append("A|"+name);continue
  cells=before[name][:]
  need(re.fullmatch(r"[0-9a-fA-F]+",cells[4]),"private mode syntax differs")
  mode=int(cells[4],16)
  if stat.S_ISREG(mode):
   cells[0]="F";regular_files.add(name)
   need(name in digests,"regular file missing full SHA")
   cells.append(digests[name])
  else:
   need(stat.S_ISDIR(mode),"private inode type/link differs")
   cells[0]="D"
  legacy.append("|".join(cells))
 need(set(digests)==regular_files,"full hash census/regular membership mismatch")
 legacy.append("HEPTA-ORDINARY-PRESERVE-END")
 # Reuse every original v1 owner/type/link/path/size/parent/control/runtime check.
 return parse_private_inventory(("\n".join(legacy)+"\n").encode())


def parse_private_inventory(raw):
 need(type(raw) is bytes and 0<len(raw)<=64*1024*1024,"bounded full preservation inventory required")
 if raw.startswith(b"\x1f\x8b"):return parse_private_inventory(decode_private_inventory(raw))
 if raw.startswith(b"HEPTA-ORDINARY-PRESERVE-2\0"):return parse_private_inventory_v2(raw)
 need(len(raw)<=24*1024*1024,"bounded v1 preservation projection required")
 lines=raw.decode("utf-8").splitlines()
 need(len(lines)>=2 and lines[0]=="HEPTA-ORDINARY-PRESERVE-1" and lines[-1]=="HEPTA-ORDINARY-PRESERVE-END","complete preservation framing required")
 rows={}
 for line in lines[1:-1]:
  parts=line.split("|");need(len(parts)>=2 and parts[0] in ("A","D","F"),"unknown private inventory record")
  name=parts[1];p=Path(name)
  need(re.fullmatch(r"[A-Za-z0-9_./-]+",name) and not p.is_absolute() and ".." not in p.parts and str(p)==name
       and (name in PRIVATE_FILES+PRIVATE_PARENTS or any(name==d or name.startswith(d+"/") for d in PRIVATE_DIRS)),"private preservation root/path differs")
  need(name not in rows,"duplicate preserved file")
  if parts[0]=="A":
   need(len(parts)==2 and name in PRIVATE_DIRS+PRIVATE_FILES,"only a fixed root may be absent")
   rows[name]=dict(kind="absent");continue
  need(len(parts)==(12 if parts[0]=="F" else 11),"full private stat fields required")
  dev,ino,mode,nlink,uid,gid,size=parts[2:9]
  need(all(re.fullmatch(r"[0-9]+",x) for x in (dev,ino,nlink,uid,gid,size)) and re.fullmatch(r"[0-9a-fA-F]+",mode),"private stat syntax differs")
  st=int(mode,16);need(int(uid)==UID and int(gid)==UID and int(nlink)>=1,"App-owned private object required")
  kind="file" if parts[0]=="F" else "directory"
  need((stat.S_ISREG(st) and int(nlink)==1) if kind=="file" else stat.S_ISDIR(st),"private inode type/link differs")
  if kind=="file":need(0<=int(size)<=128*1024*1024 and HASH.fullmatch(parts[-1]),"bounded file and complete SHA required")
  rows[name]=dict(kind=kind,uid=int(uid),gid=int(gid),mode=st&0o7777,
   bytes=int(size) if kind=="file" else None,sha256=parts[-1] if kind=="file" else None)
 need(len(rows)<=80000 and all(p in rows for p in PRIVATE_DIRS+PRIVATE_FILES+PRIVATE_PARENTS),"preservation inventory membership incomplete")
 for name,row in rows.items():
  for d in PRIVATE_DIRS:
   if name.startswith(d+"/"):need(rows[d]["kind"]=="directory","child of absent or invalid root")
  parent=str(Path(name).parent)
  if any(name.startswith(d+"/") for d in PRIVATE_DIRS) or name=="files/runs" or name.startswith("files/runs/"):
   need(parent in rows and rows[parent]["kind"]=="directory","private tree parent absent")
 need(all(rows[p]["kind"]=="directory" for p in PRIVATE_PARENTS),"complete real model-parent directory chain required")
 need(all(rows[p]["kind"]=="file" for p in MODEL_ORIGINAL_FILES),"all nine actual model originals must remain regular files")
 need(rows["files/control-session.json"]["kind"]=="file" and rows["files/model/runtime-config.json"]["kind"]=="file","current control/runtime originals required")
 return dict(schema="hepta.root1876.ordinary-preserved-private.v1",rows=dict(sorted(rows.items())),files=sum(x["kind"]=="file" for x in rows.values()),
  total_bytes=sum(x.get("bytes") or 0 for x in rows.values()),model_weights_read=False,phone_mutations=0)


def readonly_phone_class(o):
 class ReadPhone(o.Phone):
  def allow(self,cmd):
   need(cmd and cmd[0] not in ("input","am","touch","mkdir"),"ordinary updater cannot launch, input or write a phone marker")
   need(cmd[:4]!=["run-as",PKG,"su","-c"],"ordinary updater has no root-command route")
   return super().allow(cmd)
 return ReadPhone


def preserve(phone,out,label):
 script=private_inventory_script();phone.scripts.add(script)
 _,raw=phone.command(["run-as",PKG,"sh","-c",script],label+"-preserve",timeout=180)
 r=put(out/(label+"-private-inventory.stdout"),raw);value=parse_private_inventory(raw)
 put(out/(label+"-private-inventory.json"),value);return dict(raw=r,value=value)


def complete_installed(phone,o,current,out,label,expected,version,run):
 phone.lock_check();phone.identity()
 _,raw=phone.command(["pm","path",PKG],label+"-pm-path");path=current.c.pm_path(raw)
 _,device=phone.command(["sha256sum",path],label+"-sha",timeout=90)
 need(device==(expected+"  "+path+"\n").encode(),"installed device APK digest differs")
 raw,rc=run(label+"-full-apk",o.ADB+["exec-out","cat",path],90)
 # This device's exec-out does not convey remote rc: only complete ZIP bytes/SHA bind an APK.
 need(raw.startswith(b"PK\x03\x04") and len(raw)>1024*1024 and sha(raw)==expected,"full installed APK differs or exec-out returned an error payload")
 import axml090
 with zipfile.ZipFile(io.BytesIO(raw)) as z:
  need(len(z.namelist())==len(set(z.namelist())) and z.testzip() is None,"complete installed APK ZIP required")
  meta=axml090.metadata(z.read("AndroidManifest.xml"))
  need(meta["package"]==PKG and meta["version_code"]==version and meta["version_name"]=="0."+str(version)+".0","typed installed package/version differs")
 _,uid=phone.command(["run-as",PKG,"id","-u"],label+"-uid");need(uid==b"10481\n","App UID changed")
 _,package=phone.command(["dumpsys","package",PKG],label+"-package");text=package.decode()
 need(re.search(r"(?m)^    (?:userId|appId)=10481$",text) and re.search(r"(?m)^    versionCode="+str(version)+r"\b",text)
      and re.search(r"(?m)^    versionName=0\."+str(version)+r"\.0$",text),"live installed package/UID/version differs")
 pathcopy=out/(label+"-installed.apk");put(pathcopy,raw)
 return dict(installed_path=path,actual_apk=ref(pathcopy),version_code=version,uid=UID,signature=current.verify_signature(pathcopy))


def check_deadline(deadline):
 need(time.monotonic()<deadline,"fresh ordinary idle observation expired; any durable claim remains consumed")


def private_cmd(relative):
 need(re.fullmatch(r"(files|shared_prefs)/[A-Za-z0-9_./-]+",relative) and ".." not in relative.split("/"),"closed private read path")
 q=shlex.quote(relative)
 script="if [ -f "+q+" ] && [ ! -L "+q+" ]; then head -c 4194305 "+q+"; elif [ -e "+q+" ] || [ -L "+q+" ]; then exit 41; else exit 40; fi"
 return ["run-as",PKG,"sh","-c",script]


def capture_read(phone,o,out,label,cmd,allowed=(0,),timeout=25):
 if len(cmd)==5 and cmd[:4]==["run-as",PKG,"sh","-c"]:phone.scripts.add(cmd[4])
 rc,raw=phone.command(cmd,label,timeout=timeout,allowed=allowed)
 matches=list((phone.out/"commands").glob("%05d-*.json"%phone.n));need(len(matches)==1,"actual command transport row")
 stem=matches[0];transport=decode(regular(stem))
 argv=o.ADB+["shell","-T",shlex.join(cmd)]
 need(transport["argv"]==argv and transport["exit_code"]==rc and transport["automatic_retry"] is False
      and transport["main_screen_inputs"]==0 and transport["cover_screen_inputs"]==0,"actual fixed read transport")
 need(regular(stem.with_suffix(".stdout"))==raw,"read transport raw bytes differ")
 row=dict(argv=argv,returncode=rc,stdout=ref(stem.with_suffix(".stdout")),stderr=ref(stem.with_suffix(".stderr")),transport=ref(stem))
 put(out/(label+".READ.json"),row)
 return raw,rc,row


def all_phone_reads(out):
 folder=Path(out)/"commands";rows=[]
 for p in sorted(folder.glob("*.json")):
  rows.append(dict(metadata=ref(p),stdout=ref(p.with_suffix(".stdout")),stderr=ref(p.with_suffix(".stderr"))))
 need(rows and len(rows)<=2000,"complete bounded phone read transport closure")
 return rows
