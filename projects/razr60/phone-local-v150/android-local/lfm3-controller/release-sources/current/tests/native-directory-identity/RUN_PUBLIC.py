#!/usr/bin/env python3
"""Compile the public production directory helper and run the existing synthetic HOST regression."""
import argparse,hashlib,json,pathlib,shutil,stat,subprocess,sys,tempfile
sys.dont_write_bytecode=True
def pin(p):
 p=pathlib.Path(p);s=p.lstat()
 if not stat.S_ISREG(s.st_mode)or p.resolve(strict=True)!=p:raise ValueError('canonical regular input')
 b=p.read_bytes();return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 ap=argparse.ArgumentParser(description=__doc__);ap.add_argument('--out',type=pathlib.Path,required=True);a=ap.parse_args()
 root=pathlib.Path(__file__).resolve().parents[2];native=root/'source/native/vlm-worker/native'
 harness=pathlib.Path(__file__).resolve().with_name('directory-metadata-host.c');source=native/'private-io.inc'
 if pin(source)!=dict(bytes=8658,sha256='6e147aa013a50eefe39e6cb7fd2f09451254d02083f6dd12979a9c179857555f'):raise ValueError('fixed production618 directory helper')
 if pin(harness)!=dict(bytes=7496,sha256='966fe7fc0abc4b5f633aec6108a98dcca359bf586ae292061dd69ce1e86a931d'):raise ValueError('original unchanged harness')
 out=a.out.absolute()
 if out.exists()or root in out.parents or out in root.parents:raise ValueError('fresh output outside published source required')
 out.mkdir(mode=0o700,parents=True);cc=pathlib.Path(shutil.which('cc')).resolve(strict=True)
 refs={p.name:pin(p)for p in sorted(native.iterdir())if p.is_file()}
 r=dict(schema='hepta.public618.native-directory-host.v1',passed=False,production_functions_compiled=True,production_overlay=False,fixture_scope='authored_public_synthetic',source=pin(source),harness=pin(harness),runner=pin(pathlib.Path(__file__)),compiler=dict(name=cc.name,**pin(cc)),input_sources=refs,phone_operations=0,model_executions=0,model_weight_bytes_read=0,native_model_inference=False,android_execution=False,memory_budget_modified=False,native_worker_elf_rebuilt=False,baseline_reexecuted=False,actual_device_results_claimed=False,limitations=['The original Android stderr does not identify a particular changed directory or stat field.','A link-time fstat hook schedules real mkdir, chmod and file creation between held and named snapshots.','The UID mismatch uses an authored getuid port.','Six security-stat controls use authored stat fields with the production comparator.'])
 try:
  cp=subprocess.run([str(cc),'--version'],capture_output=True,check=True,timeout=30);(out/'compiler-version.stdout').write_bytes(cp.stdout)
  exe=out/'candidate'
  cmd=[str(cc),'-std=c11','-O2','-Wall','-Wextra','-Werror','-Wno-unused-function','-Wno-misleading-indentation','-I'+str(native),'-DPRIVATE_IO="'+str(source)+'"','-DCANDIDATE=1','-DIDENTITY_COMPARE=same_directory_identity',str(harness),'-Wl,--wrap=fstat','-Wl,--wrap=getuid','-o',str(exe)]
  cp=subprocess.run(cmd,capture_output=True,timeout=60)
  (out/'compile.stdout').write_bytes(cp.stdout);(out/'compile.stderr').write_bytes(cp.stderr)
  if cp.returncode:raise RuntimeError('compile failed; inspect original HOST stderr')
  with tempfile.TemporaryDirectory(prefix='public-vlm-directory-')as td:cp=subprocess.run([str(exe),td],capture_output=True,timeout=30)
  (out/'candidate.stdout').write_bytes(cp.stdout);(out/'candidate.stderr').write_bytes(cp.stderr)
  data=json.loads(cp.stdout)
  if cp.returncode or data['passed']is not True or data['cases']!=24 or data['checks']!=66 or data['failures']!=0:raise RuntimeError('original candidate regression failed')
  if refs!={p.name:pin(p)for p in sorted(native.iterdir())if p.is_file()}:raise RuntimeError('production inputs changed')
  r.update(passed=True,error=None,cases=24,checks=66,result=data,benign_interleavings_accepted=3,executable=pin(exe),compile_stdout=pin(out/'compile.stdout'),compile_stderr=pin(out/'compile.stderr'),stdout=pin(out/'candidate.stdout'),stderr=pin(out/'candidate.stderr'))
 except Exception as e:r['error']=type(e).__name__+': '+str(e)
 finally:
  (out/'RESULT.json').write_text(json.dumps(r,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
  print(json.dumps(dict(passed=r['passed'],result=pin(out/'RESULT.json'),cases=r.get('cases'),checks=r.get('checks'),error=r.get('error'))))
 return 0 if r['passed']else 1
if __name__=='__main__':sys.exit(main())
