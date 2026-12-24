#!/usr/bin/env python3
"""HOST-only: real pidfd/owned synthetic children. No Android, model or Phone."""
from pathlib import Path
import argparse,hashlib,json,os,select,shutil,subprocess,time,uuid
P=argparse.ArgumentParser();P.add_argument("--binary",required=True);P.add_argument("--out",required=True)
a=P.parse_args();binary=Path(a.binary).resolve();out=Path(a.out).resolve();out.mkdir()
def pin(p):
 b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def ticks(pid):
 return int(Path(f"/proc/{pid}/stat").read_text().rsplit(")",1)[1].split()[19])
owner_pid=os.getpid();owner_start=ticks(owner_pid);boot=Path("/proc/sys/kernel/random/boot_id").read_text().strip()
envkeys=["HEPTA_WORKER_SCOPE_REQUIRED","HEPTA_WORKER_SCOPE_TASK","HEPTA_WORKER_SCOPE_GENERATION",
 "HEPTA_WORKER_SCOPE_TOKEN","HEPTA_WORKER_SCOPE_PARENT_START","HEPTA_WORKER_SCOPE_BOOT"]
cases=[];checks=0;signals=0;fail=None
def check(x,why):
 global checks
 checks+=1
 if not x:raise AssertionError(why)
def run(name,kind):
 global signals
 C=out/name;C.mkdir();files=C/"files";files.mkdir(mode=0o700);(files/"runs").mkdir(mode=0o700)
 g=uuid.uuid4().hex;t=uuid.uuid4().hex;token=uuid.uuid4().hex;d=files/"runs"/g;d.mkdir(mode=0o700)
 env=dict(os.environ);env.update(dict(zip(envkeys,["v1",t,g,token,str(owner_start),boot])))
 argv=[str(binary),"--host-owned-worker","--expected-parent-pid",str(owner_pid),
  "--warm-generation",g,"--warm-task-id",t,"--warm-session-dir",str(d)]
 err=(C/"worker.stderr").open("wb")
 worker=subprocess.Popen(argv,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=err,env=env)
 try:
  check(bool(select.select([worker.stdout],[],[],5)[0]),"READY timeout")
  ready=worker.stdout.readline();(C/"READY.txt").write_bytes(ready)
  check(ready.decode()==f"HEPTA_WARM_READY {g} {t} {worker.pid}\n","original pipe READY")
  check(worker.poll() is None,"worker live before native force")
  ident=d/"worker-generation.identity";early=ident.read_bytes();original_identity=early
  nonce=uuid.uuid4().hex;now=time.monotonic_ns();start=now-8001000000;grace=start+8000000000;deadline=grace+8000000000
  sha=hashlib.sha256(early).hexdigest()
  helper=[str(binary),"--hepta-owned-direct-force-v1",str(files),g,t,token,str(owner_pid),str(owner_start),
   boot,sha,str(worker.pid),nonce,str(start),str(grace),str(deadline)]
  prior=None
  if kind=="bad_boot":helper[8]="00000000-0000-0000-0000-000000000000"
  elif kind=="bad_sha":helper[9]="0"*64
  elif kind=="foreign_pid":helper[10]=str(owner_pid)
  elif kind=="foreign_task":helper[4]="0"*32
  elif kind=="pre_grace":helper[12]=str(now);helper[13]=str(now+8000000000);helper[14]=str(now+16000000000)
  elif kind=="expired":helper[12]=str(now-16000000001);helper[13]=str(now-8000000001);helper[14]=str(now-1)
  elif kind=="extended_budget":helper[14]=str(deadline+1)
  elif kind=="prior_claim":
   prior=b'{"author_fixture":"existing once, must remain unchanged"}\n'
   p=d/"worker-direct-force.claim.v1.json";p.write_bytes(prior);p.chmod(0o600)
  elif kind=="environment_mismatch":
   changed=early.replace(("scope_token="+token).encode(),("scope_token="+"0"*32).encode())
   ident.write_bytes(changed);helper[5]="0"*32;helper[9]=hashlib.sha256(changed).hexdigest()
  elif kind=="different_executable_inode":
   alternate=C/"same-bytes-different-inode";shutil.copyfile(binary,alternate);alternate.chmod(0o700);helper[0]=str(alternate)
  elif kind=="wrong_uid":
   changed=early.replace(("app_uid="+str(os.getuid())).encode(),("app_uid="+str(os.getuid()+1)).encode())
   ident.write_bytes(changed);helper[9]=hashlib.sha256(changed).hexdigest()
  cleanenv=dict(os.environ)
  for k in envkeys:cleanenv.pop(k,None)
  submitted=time.monotonic_ns()
  done=subprocess.run(helper,stdin=subprocess.DEVNULL,capture_output=True,timeout=9,env=cleanenv)
  (C/"helper.stdout").write_bytes(done.stdout);(C/"helper.stderr").write_bytes(done.stderr)
  recpath=d/("worker-direct-force-"+nonce+".json");record=json.loads(recpath.read_text()) if recpath.exists() else None
  claimpath=d/"worker-direct-force.claim.v1.json"
  if kind=="positive":
   check(done.returncode==0,"native force acknowledged")
   check(worker.wait(timeout=2)==-9,"original held worker observed SIGKILL exit")
   check(record["kill_attempted"] is True and record["kill_result"]==0 and record["signal"]==9,"one KILL")
   signals+=1
   check(record["pidfd_opened"] and record["claim_created"] and record["claim_published"],"kernel pidfd and once")
   check(not record["process_exit_observed"] and not record["generation_cleanup_known"],"signal only")
   check(ident.read_bytes()==original_identity,"old identity preserved")
   gold={"owner":{"task":t,"generation":g,"token":token,"boot":boot,"uid":os.getuid(),"app_pid":owner_pid,"app_start":owner_start},
    "early_identity":original_identity.decode(),"native_receipt":record,"claim":claimpath.read_text(),
    "nonce":nonce,"start":start,"grace":grace,"deadline":deadline,"submitted":submitted}
   (out/"positive-pair.json").write_text(json.dumps(gold,indent=2)+"\n")
  else:
   check(done.returncode!=0,"negative must refuse")
   check(worker.poll() is None,"negative must leave exact worker alive")
   check(record is None or record["kill_attempted"] is False,"no negative KILL")
   if prior is not None:check(claimpath.read_bytes()==prior,"prior once byte preserved")
  result={"name":name,"kind":kind,"worker_argv":argv,"helper_argv":helper,"helper_returncode":done.returncode,
   "READY":pin(C/"READY.txt"),"helper_stdout":pin(C/"helper.stdout"),"helper_stderr":pin(C/"helper.stderr"),
   "native_receipt":pin(recpath) if recpath.exists() else None,"passed":True}
  (C/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n");cases.append(result)
 finally:
  if worker.poll() is None:
   worker.stdin.write(b"EXIT\n");worker.stdin.flush();check(worker.wait(timeout=2)==0,"fixture normal teardown")
  worker.stdin.close();worker.stdout.close();err.close()
try:
 for name in ["positive","bad_boot","bad_sha","foreign_pid","foreign_task","pre_grace","expired",
              "extended_budget","prior_claim","environment_mismatch","different_executable_inode","wrong_uid"]:
  run(name,name)
except Exception as e:fail=type(e).__name__+": "+str(e)
result={"schema":"hepta.warm.direct-force.host-native.v1","passed":fail is None,"cases":len(cases),"checks":checks,
 "candidate_sigkill_calls_acknowledged":signals,"fixture_children_only":True,"Phone":0,"Android_executed":False,
 "error":fail,"binary":pin(binary),"case_results":cases}
(out/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n")
print(json.dumps({"passed":result["passed"],"cases":len(cases),"checks":checks,"error":fail,"result":pin(out/"RESULT.json")}))
raise SystemExit(0 if result["passed"] else 1)
