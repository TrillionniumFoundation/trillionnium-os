#!/usr/bin/env python3
"""Whole-product baseline/candidate TaskFragment parsing. HOST only; no phone."""
import argparse,hashlib,json,os,subprocess,traceback,urllib.parse,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parent
JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9')
DEPS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
BASE_SHA='c1f0f7ba39560e3efb6471bf434940b2d1dbd5fd165ee2e915421b3d94403ca3'
RAW=Path('/home/qq/hepta-2817368e-calculator251-qwen-recovery-archive-r2')
def ref(p):
 p=Path(p);b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--jar',type=Path,required=True);ap.add_argument('--sha256',required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--candidate-source',type=Path);ap.add_argument('--candidate-sha256');a=ap.parse_args()
 assert a.output.is_absolute() and not a.output.exists();a.output.mkdir(mode=0o700)
 report={'schema':'hepta253.fragment-process-product-regression.v1','passed':False,'steps':[],'product':ref(a.jar),'production_recompiled':bool(a.candidate_source),'phone_operations':0,'effect_operations':0}
 def run(name,argv):
  r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=90)
  out=a.output/(name+'.stdout');err=a.output/(name+'.stderr');out.write_bytes(r.stdout);err.write_bytes(r.stderr)
  report['steps'].append({'name':name,'exit_code':r.returncode,'stdout':ref(out),'stderr':ref(err)})
  assert r.returncode==0,(name,r.stderr.decode(errors='replace')[-5000:]);return r.stdout
 try:
  assert a.jar.is_absolute() and report['product']['sha256']==a.sha256
  sources=[RAW/'current-physical-activities.txt',RAW/'current-physical-recents.txt']
  assert [ref(p)['sha256'] for p in sources]==['00f254779a5f77767bf813df74695d67c29f69c8b4fe13e74b723ffc0b416d1a','7d4b98e9efed569e2cbf2db78d2fd4c6184e5895bdfaf98e51a209833688518f']
  report['actual_post_failure_raw']=[ref(p) for p in sources]
  report['original_failure_checker']=ref(RAW/'archive-0/checker-output.txt')
  report['original_failure_checker_did_not_record_raw']=True
  classes=a.output/'fixture-classes';classes.mkdir();empty=a.output/'empty-sourcepath';empty.mkdir()
  cp=os.pathsep.join(map(str,[a.jar,DEPS/'json-20240303.jar',DEPS/'android.jar']))
  fixture=ROOT/'test/FragmentProcess253Regression.java'
  run('compile-fixture',[JDK/'bin/javac','-encoding','UTF-8','-source','8','-target','8','-sourcepath',empty,'-cp',cp,'-d',classes,fixture])
  assert all(p.name.startswith('FragmentProcess253Regression') for p in classes.rglob('*.class'))
  product=a.jar
  if a.candidate_source:
   assert a.sha256==BASE_SHA and ref(a.candidate_source)['sha256']==a.candidate_sha256
   overlay=a.output/'candidate-classes';overlay.mkdir()
   run('compile-only-candidate-family',[JDK/'bin/javac','-encoding','UTF-8','-source','8','-target','8','-sourcepath',empty,'-cp',cp,'-d',overlay,a.candidate_source])
   changes={p.relative_to(overlay).as_posix():p.read_bytes() for p in overlay.rglob('*.class')}
   prefix='org/trillionnium/hepta/background/ProfileTaskFragments'
   assert changes and all(k==prefix+'.class' or k.startswith(prefix+'$') for k in changes)
   product=a.output/'candidate-overlay.jar';changed=[];unchanged=0
   with zipfile.ZipFile(a.jar) as old,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as new:
    for name in old.namelist():
     previous=old.read(name);value=changes.pop(name,previous);new.writestr(name,value)
     if value!=previous:changed.append(name)
     else:unchanged+=1
    for name,value in changes.items():new.writestr(name,value);changed.append(name)
   assert all(k==prefix+'.class' or k.startswith(prefix+'$') for k in changed)
   report['candidate_source']=ref(a.candidate_source);report['candidate_overlay']=ref(product);report['changed_class_entries']=changed;report['other_entries_byte_identical']=unchanged
   run('baseline252',[JDK/'bin/java','-cp',str(classes)+os.pathsep+cp,'org.trillionnium.hepta.background.FragmentProcess253Regression',a.output/'baseline','false',*sources])
   report['baseline_result']=ref(a.output/'baseline/RESULT.json')
  finalcp=os.pathsep.join(map(str,[classes,product,DEPS/'json-20240303.jar',DEPS/'android.jar']))
  run('candidate',[JDK/'bin/java','-cp',finalcp,'org.trillionnium.hepta.background.FragmentProcess253Regression',a.output/'candidate','true',*sources])
  evidence=json.loads((a.output/'candidate/RESULT.json').read_bytes());assert evidence['passed']
  for origin in evidence['production_origins'].values():assert Path(urllib.parse.urlparse(origin).path).resolve()==product.resolve()
  report.update(passed=True,cases=len(evidence['cases']),assertions=evidence['assertions'],candidate_result=ref(a.output/'candidate/RESULT.json'),fixture=ref(fixture))
 except BaseException as error:report.update(error=repr(error),traceback=traceback.format_exc())
 (a.output/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
 print(json.dumps({'passed':report['passed'],'result':ref(a.output/'RESULT.json'),'error':report.get('error')}));return 0 if report['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
