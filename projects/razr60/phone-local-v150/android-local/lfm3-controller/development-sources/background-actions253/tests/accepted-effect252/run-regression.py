#!/usr/bin/env python3
"""Actual Java private-file helpers + POSIX alias regression; no phone or model.
--candidate-source builds one explicitly reported candidate family for the
initial regression. Omit it for fixture-only execution against a full product.
"""
import argparse,hashlib,json,os,subprocess,traceback,zipfile,urllib.parse
from pathlib import Path
ROOT=Path(__file__).resolve().parent
JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9')
DEPS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
BASE_SHA='53d3dcb645b934b39ff90f8362d5cd5ebe1accce9b851af1dad79f724f25cc89'
SOURCE_SHA='af3bf51c07f6ec1fb5e123277bb02c0e332d05d7594ea0652628673567c7dedc'
OLD_SHA='4552f16b68a780ba64393b01f8892d9963a60218e3364d4ee8c7fc3fef918924'
ATTEMPT_SHA='dd85bc92cc42ea7b29d3122a4edbb95037c12dd61ad90b855f918b7813f665f4'
def ref(p):
 p=Path(p);b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def put(p,v):p.write_text(json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--jar',type=Path,required=True);ap.add_argument('--sha256',required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--candidate-source',type=Path);a=ap.parse_args()
 assert a.output.is_absolute() and not a.output.exists();a.output.mkdir(mode=0o700)
 report=dict(schema='hepta252.accepted-effect-posix-host-regression.v1',passed=False,steps=[],phone_operations=0,model_executions=0,production_recompiled=bool(a.candidate_source),product=ref(a.jar))
 def run(name,args):
  env=dict(os.environ);env['TMPDIR']=str(a.output)
  r=subprocess.run(list(map(str,args)),capture_output=True,timeout=90,env=env)
  stdout=a.output/(name+'.stdout');stderr=a.output/(name+'.stderr');stdout.write_bytes(r.stdout);stderr.write_bytes(r.stderr)
  report['steps'].append(dict(name=name,exit_code=r.returncode,stdout=ref(stdout),stderr=ref(stderr)))
  assert r.returncode==0,(name,r.stderr.decode(errors='replace')[-4000:]);return r.stdout
 try:
  assert a.jar.is_absolute() and ref(a.jar)['sha256']==a.sha256
  assert ref(ROOT/'test/notes251-attempt.json')['sha256']==ATTEMPT_SHA
  source=(ROOT/'src/org/trillionnium/hepta/local/GeneralAppSession.java').read_text()
  original=(ROOT/'reference/GeneralAppSession.java').read_text()
  assert hashlib.sha256(source.encode()).hexdigest()==SOURCE_SHA and hashlib.sha256(original.encode()).hexdigest()==OLD_SHA
  start=source.index('    /** Resolve only the framework files-root alias;')
  end=source.index('    /** Only the exact active Run',start)
  restored=(source[:start]+source[end:]).replace('writeAcceptedEffect(session.app,reply.modelRunId,effect);','MobiMindPrivateFiles.writeNew(new File(new File(new File(session.app.getFilesDir(),"runs"),reply.modelRunId),"accepted-effect.json"),effect.toString().getBytes(StandardCharsets.UTF_8));')
  assert restored==original
  report['source_boundary']=dict(single_source=True,exact_inverse_sha256=hashlib.sha256(restored.encode()).hexdigest(),candidate_source_sha256=SOURCE_SHA,original_dispatch_history_round_cleanup_unchanged=True,private_file_writer_unchanged=True,framework_root_validator_unchanged=True)
  classes=a.output/'fixture-classes';classes.mkdir();empty=a.output/'empty-sourcepath';empty.mkdir();cp=os.pathsep.join(map(str,[a.jar,DEPS/'json-20240303.jar',DEPS/'android.jar']))
  sources=sorted((ROOT/'test').rglob('*.java'))
  run('compile-fixtures',[JDK/'bin/javac','-encoding','UTF-8','-source','8','-target','8','-sourcepath',empty,'-cp',cp,'-d',classes,*sources])
  assert all(p.relative_to(classes).as_posix().startswith('android/') or p.name.startswith('AcceptedEffect252Regression') for p in classes.rglob('*.class'))
  native=a.output/'libposix-android-fixture.so'
  run('compile-POSIX-shim',['/usr/bin/gcc','-std=gnu11','-shared','-fPIC','-O1','-Wall','-Wextra','-Wno-unused-parameter','-I'+str(JDK/'include'),'-I'+str(JDK/'include/linux'),ROOT/'test/posix-android-shim.c','-o',native])
  product=a.jar
  if a.candidate_source:
   assert a.sha256==BASE_SHA and ref(a.candidate_source)['sha256']==SOURCE_SHA
   overlay=a.output/'candidate-classes';overlay.mkdir();run('compile-only-declared-candidate',[JDK/'bin/javac','-encoding','UTF-8','-source','8','-target','8','-sourcepath',empty,'-cp',cp,'-d',overlay,a.candidate_source])
   changes={p.relative_to(overlay).as_posix():p.read_bytes() for p in overlay.rglob('*.class')};prefix='org/trillionnium/hepta/local/GeneralAppSession'
   assert changes and all(k.startswith(prefix) for k in changes)
   product=a.output/'candidate-overlay.jar'
   with zipfile.ZipFile(a.jar) as old,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as new:
    for name in old.namelist():new.writestr(name,changes.pop(name,old.read(name)))
    for name,data in changes.items():new.writestr(name,data)
   report['candidate_overlay']=ref(product)
   run('baseline251',[JDK/'bin/java','-Dhepta.fixture.posix='+str(native),'-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.local.AcceptedEffect252Regression',a.output/'baseline','false',ROOT/'test/notes251-attempt.json'])
   report['baseline_result']=ref(a.output/'baseline/RESULT.json')
  final_cp=os.pathsep.join(map(str,[classes,product,DEPS/'json-20240303.jar',DEPS/'android.jar']))
  run('candidate',[JDK/'bin/java','-Dhepta.fixture.posix='+str(native),'-cp',final_cp,'org.trillionnium.hepta.local.AcceptedEffect252Regression',a.output/'candidate','true',ROOT/'test/notes251-attempt.json'])
  evidence=json.loads((a.output/'candidate/RESULT.json').read_bytes());assert evidence['passed']
  for origin in evidence['production_origins'].values():assert Path(urllib.parse.urlparse(origin).path).resolve()==product.resolve()
  report.update(passed=True,candidate_result=ref(a.output/'candidate/RESULT.json'),cases=evidence['cases'],assertions=evidence['assertions'],actual_notes251_attempt=ref(ROOT/'test/notes251-attempt.json'),real_HOST_POSIX_syscalls=True,only_Android_ABI_and_Context_shim=True)
 except BaseException as e:report.update(error=repr(e),traceback=traceback.format_exc())
 put(a.output/'RESULT.json',report);print(json.dumps(dict(passed=report['passed'],result=ref(a.output/'RESULT.json'),error=report.get('error'))));return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
