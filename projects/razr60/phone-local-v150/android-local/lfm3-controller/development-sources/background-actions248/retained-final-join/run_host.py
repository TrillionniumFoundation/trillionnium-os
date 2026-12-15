#!/usr/bin/env python3
"""Retained final-physical join regression. No phone operations."""
import argparse,hashlib,json,os,subprocess,urllib.parse,zipfile
from pathlib import Path
WORK=Path('/home/qq/hepta-2817368e-retained-final-join-after247-r1')
BASE=Path('/home/qq/hepta-2817368e-integrated247-r3/build-r1/compiled-app.jar')
EXPECTED_BASE='384a2c82b2ba8df5e56c464f2ad5e7f00595d3cc68b1952e00b8eb82bec5cbd8'
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
SDK=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
HOME=Path('/home/qq/hepta-2817368e-home243-regression-r3/test/Home243FixtureSupport.java')
COMBO=Path('/home/qq/hepta-2817368e-preleaf-cleanup-r1/tests/RetainedForeignCombinationHostTest.java')
RAW=Path('/home/qq/hepta-2817368e-ordinary242-r1/source/sessions/recovery242-9db-2817368e-r1/entry-1797347203442798751-capture')
CLAIM=Path('/home/qq/hepta-2817368e-native-recovery246-shopping-readback-v1/archive-2-cleanup-attempt.json.txt')
RETIRE=Path('/home/qq/hepta-2817368e-preleaf-cleanup-r1/run_host.py')
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True);ap.add_argument('--product-jar',type=Path)
 a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 owner=WORK/'src/org/trillionnium/hepta/background/ProfileOwnedTask.java'
 test=WORK/'RetainedFinalForeignJoinHostTest.java'
 android=SDK/'android.jar';jsonjar=SDK/'json-20240303.jar'
 rawfiles=[RAW/('after-capture-'+n+'.txt') for n in ['recents','activities','windows','window-details']]
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 fixtures=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 fixtures+=sorted(control.rglob('*.java'))
 retired=OLD/'tests/retained-empty-display/src/org/trillionnium/hepta/background/RetainedEmptyDisplayHostTest.java'
 text=retired.read_text();before='wire(false,config.profileTarget)'
 need(text.count(before)==1,'known old test API adapter anchor')
 adapted=out/'adapted-fixtures/RetainedEmptyDisplayHostTest.java';adapted.parent.mkdir()
 adapted.write_text(text.replace(before,'wire(false,(ProfileTarget)config.profileTarget)'))
 fixtures+=[adapted,HOME,COMBO,test]
 report=dict(schema='hepta.retained-final-current-join-regression.v1',passed=False,phone_operations=0,
  premise='Actual Shopping246 retained claim consumed; exact root subsequently absent, original display not released.',
  actual_claim=pin(CLAIM),
  fixtures='Saved real HOME/hidden-history text; Binder/DM/clock and owned tasks authored. Actual production physical overloads.',
  source_preimage_sha256='f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705',
  inputs=[pin(p) for p in [BASE,owner,test,HOME,COMBO,CLAIM,RETIRE,android,jsonjar,*rawfiles,retired,*fixtures]],
  stages=[])
 def run(label,cmd,timeout=180):
  r=subprocess.run(list(map(str,cmd)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+': '+r.stderr.decode(errors='replace')[-6000:]+'\n'+r.stdout.decode(errors='replace')[-4000:])
  return r.stdout.decode()
 try:
  need(pin(BASE)['sha256']==EXPECTED_BASE,'frozen247 product changed')
  need(pin(owner)['sha256']=='c523a063cd420e525f5ea13d61e86d0acbeb454b55a463f9f1082a8d6aab49ec','one-source candidate changed')
  need(pin(CLAIM)['sha256']=='2fd7d51aa162c399bdb490d29df4ac099ea9945d06a28a3e06d95a3b2e6bcb26','actual claim changed')
  need(pin(COMBO)['sha256']=='96b8c1c75902c8bf6a7a255ed33af1661225ee1f4cbcc93625552e7b8b71a483','saved combination fixture changed')
  need(pin(HOME)['sha256']=='e846a6cc3dd089d98a96f3471a10f29d0f7bca4b96343cc97313e9d83a0bbbf3','saved raw support changed')
  need(pin(RETIRE)['sha256']=='303f94da33718665bb8b801c73adb1aa2dee405a32a5f7ffec0164c25b748ade','frozen retirement runner changed')
  if a.product_jar:
   candidate=a.product_jar.resolve();report['integration_product']=pin(candidate)
   report['production_classes_compiled']=0
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[BASE,jsonjar,android]))
   run('compile-one-owner',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,owner])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   need(entries and all(n.startswith('org/trillionnium/hepta/background/ProfileOwnedTask') for n in entries),'unexpected production replacement')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if info.filename not in entries:new.writestr(info,old.read(info.filename))
    for n,b in sorted(entries.items()):
     info=zipfile.ZipInfo(n,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate) as new:
    untouched=[n for n in old.namelist() if n not in entries]
    need(all(old.read(n)==new.read(n) for n in untouched),'unrelated product entry changed')
   report['candidate_product']=pin(candidate);report['compiled_product_replacements']=sorted(entries)
   report['unchanged_other_product_entries']=len(untouched);report['production_classes_compiled']=len(entries)
  classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures])
  for jar in [BASE,candidate]:
   with zipfile.ZipFile(jar) as z:
    overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production class shadow '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  for mode,jar in [('baseline247',BASE),('candidate',candidate)]:
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(mode,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.background.RetainedFinalForeignJoinHostTest',
       'candidate' if mode=='candidate' else 'baseline',RAW,CLAIM])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'))
   need(value.get('passed') is True,mode+' failed')
   for key in ['production_origin','physical_origin','history_origin','foreign_origin']:
    need(Path(urllib.parse.unquote(urllib.parse.urlparse(value[key]).path)).resolve()==jar.resolve(),mode+' unexpected class origin '+key)
   report[mode]=value
  # Reuse frozen, independent full retirement gate against this exact candidate.
  legacyout=out/'existing-full-retirement'
  run('existing-full-retirement',['/usr/bin/python3',RETIRE,'--out',legacyout,'--product-jar',candidate],timeout=300)
  legacyreport=json.loads((legacyout/'RESULT.json').read_text())
  need(legacyreport.get('passed') is True,'existing full retirement gate failed')
  report['existing_full_retirement']={'report':pin(legacyout/'RESULT.json'),
      'cases':{k:len(v['cases']) for k,v in legacyreport.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)},
      'assertions':{k:v.get('assertions',v.get('checks')) for k,v in legacyreport.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)}}
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'qualification input changed')
  report['passed']=True
 finally:
  (out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps(dict(passed=report['passed'],result=pin(out/'RESULT.json'),
      cases={k:len(v['cases']) for k,v in report.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)})))
if __name__=='__main__':main()
