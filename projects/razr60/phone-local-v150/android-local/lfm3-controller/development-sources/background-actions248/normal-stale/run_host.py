#!/usr/bin/env python3
"""One bounded General cleanup read replacement; fixtures only on final JARs."""
import argparse,hashlib,json,os,subprocess,urllib.parse,zipfile
from pathlib import Path
WORK=Path('/home/qq/hepta-2817368e-normal-stale-after246-r1/candidate-r7')
BASE=Path('/home/qq/hepta-2817368e-integrated247-r3/build-r1/compiled-app.jar')
OLDPRODUCT=Path('/home/qq/hepta-2817368e-integrated246-r1/build-r1/compiled-app.jar')
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
SDK=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
TRACE=Path('/home/qq/hepta-2817368e-ordinary246-r1/source/sessions/business246-2817368e-shopping-lfm3-r1/entry-1797359844984322370-general-export/original-012-broker-output.txt')
NORMAL=Path('/home/qq/hepta-2817368e-normal-cleanup245-r1/run_host.py')
JOIN=Path('/home/qq/hepta-2817368e-retained-final-join-after247-r1/run_host.py')
PINS={'BusinessNormalCleanupReadConsumerHostTest.java': '3297662f97dfc68076f0df3d126f2947df5f027e29f52df04aa45c7fbc7e26c1', 'NormalCleanupReadConsumerHostTest.java': 'd159ccead25c996c1d39fb7414f1e4192c559bcf51cfeb601b48e9dad783904f', 'NormalCleanupStaleReadHostTest.java': 'cacbdbde276b1e102b31acfebf82a4122fd44eb6a7f0ed172a33af55cba20a10', 'src/org/trillionnium/hepta/background/NormalCleanupReadEvidence.java': '16ef7ac4ad4922b2453b494e7e469bbf4b999e6487951ba5f97b2e9ffc1adf2d', 'src/org/trillionnium/hepta/background/ProfileOwnedTask.java': '6c3d17aade09b9d5927b661d829f2b4e05cc3403c934f8e5feaf37947c474c9e', 'src/org/trillionnium/hepta/background/PublicProfileBusinessAbsenceRecovery.java': 'c516d90620a2dcc2e8d3d5c257eb9954bf6effd57d508d9e1c7580b1581f9c11', 'src/org/trillionnium/hepta/local/BackgroundSession.java': 'cc29979114d23c577b768d96d833a001aa3225a2c95f3b95d3fa3ade60f12bb4'}
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True);ap.add_argument('--product-jar',type=Path)
 a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 sources=[WORK/n for n in PINS if n.startswith('src/')]
 tests=[WORK/n for n in PINS if not n.startswith('src/')]
 android=SDK/'android.jar';jsonjar=SDK/'json-20240303.jar'
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 fixtures=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 fixtures+=sorted(control.rglob('*.java'))
 retired=OLD/'tests/retained-empty-display/src/org/trillionnium/hepta/background/RetainedEmptyDisplayHostTest.java'
 old=retired.read_text();anchor='wire(false,config.profileTarget)';need(old.count(anchor)==1,'legacy fixture API adapter anchor')
 adapted=out/'adapted-fixtures/RetainedEmptyDisplayHostTest.java';adapted.parent.mkdir()
 adapted.write_text(old.replace(anchor,'wire(false,(ProfileTarget)config.profileTarget)'));fixtures.append(adapted)
 report=dict(schema='hepta.normal-stale-read-replacement-regression.v1',passed=False,phone_operations=0,
  fixture_scope='Actual unrecorded slow subcall remains unknown; authored synchronous framework IO reproduces 1651ms elapsed stale interval.',
  includes_independently_tested_retained_final_join=True,
  source_preimages={'ProfileOwnedTask.java':'f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705',
    'BackgroundSession.java':'151bb97e297866603b24c105ba6728b6880e7b12801a8427b1c38d16e0a19b5d',
    'PublicProfileBusinessAbsenceRecovery.java':'48fb7f856e841ffcca7e39cb20d73b68d4dccf38e4635b1bbefebd2ab3e5655f',
    'NormalCleanupReadEvidence.java':None},
  inputs=[pin(p) for p in [BASE,OLDPRODUCT,TRACE,NORMAL,JOIN,android,jsonjar,retired,*sources,*tests,*fixtures]],stages=[])
 def run(label,cmd,timeout=180):
  r=subprocess.run(list(map(str,cmd)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+': '+r.stderr.decode(errors='replace')[-8000:]+'\n'+r.stdout.decode(errors='replace')[-5000:])
  return r.stdout.decode()
 try:
  need(pin(BASE)['sha256']=='384a2c82b2ba8df5e56c464f2ad5e7f00595d3cc68b1952e00b8eb82bec5cbd8','frozen247 JAR changed')
  need(pin(OLDPRODUCT)['sha256']=='ac4d2f6d6efb948b9a632e2e59daf1cda499f637bef3352ec062582ad4397682','actual246 baseline changed')
  need(pin(TRACE)['sha256']=='8aee9c31ef11c8074465e051b8e47e0ae8f57e4fb9e0849c77dc0666c27efcae','real normal failure trace changed')
  need(pin(NORMAL)['sha256']=='ca12588f0641ddd30b2b089258c3a88807fd07c955d73e6d1f586c1cebfaf51b','frozen normal runner changed')
  need(pin(JOIN)['sha256']=='62e6ea9faf5539b65335bdc53cdf672af0dea915c8d0eafaa0abc51d56ac3e85','frozen final-join runner changed')
  for name,sha in PINS.items():need(pin(WORK/name)['sha256']==sha,'candidate input changed '+name)
  if a.product_jar:
   candidate=a.product_jar.resolve();report['integration_product']=pin(candidate);report['production_classes_compiled']=0
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[BASE,jsonjar,android]))
   run('compile-four-production-sources',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   roots=['org/trillionnium/hepta/background/ProfileOwnedTask','org/trillionnium/hepta/local/BackgroundSession','org/trillionnium/hepta/background/PublicProfileBusinessAbsenceRecovery','org/trillionnium/hepta/background/NormalCleanupReadEvidence']
   need(entries and all(any(n==p+'.class' or n.startswith(p+'$') for p in roots) for n in entries),'unexpected production replacement')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if info.filename not in entries:new.writestr(info,old.read(info.filename))
    for n,b in sorted(entries.items()):
     info=zipfile.ZipInfo(n,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate) as new:
    untouched=[n for n in old.namelist() if n not in entries]
    need(all(old.read(n)==new.read(n) for n in untouched),'unrelated product entries changed')
   report['candidate_product']=pin(candidate);report['compiled_product_replacements']=sorted(entries)
   report['unchanged_other_product_entries']=len(untouched);report['production_classes_compiled']=len(entries)
  classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures,*tests])
  for jar in [OLDPRODUCT,BASE,candidate]:
   with zipfile.ZipFile(jar) as z:overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production shadow '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  receipt=out/'producer-normal-cleanup-receipt.json'
  runs=[
   ('baseline246',OLDPRODUCT,'background.NormalCleanupStaleReadHostTest',['baseline',TRACE]),
   ('candidate',candidate,'background.NormalCleanupStaleReadHostTest',['candidate',TRACE,receipt]),
   ('baseline247-consumer',BASE,'local.NormalCleanupReadConsumerHostTest',['baseline',receipt]),
   ('candidate-consumer',candidate,'local.NormalCleanupReadConsumerHostTest',['candidate',receipt]),
   ('baseline247-business-consumer',BASE,'background.BusinessNormalCleanupReadConsumerHostTest',['baseline',receipt]),
   ('candidate-business-consumer',candidate,'background.BusinessNormalCleanupReadConsumerHostTest',['candidate',receipt])]
  for label,jar,name,args in runs:
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(label,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.'+name,*args])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'))
   need(value.get('passed') is True,label+' failed')
   origins=value.get('production_origins',{'consumer':value.get('production_origin')})
   for key,v in origins.items():
    need(Path(urllib.parse.unquote(urllib.parse.urlparse(v).path)).resolve()==jar.resolve(),label+' class origin '+key)
   report[label]=value
  report['producer_receipt']=pin(receipt)
  for label,runner in [('existing-normal-close',NORMAL),('retained-final-join',JOIN)]:
   dest=out/label
   run(label,['/usr/bin/python3',runner,'--out',dest,'--product-jar',candidate],timeout=450)
   data=json.loads((dest/'RESULT.json').read_text());need(data.get('passed') is True,label+' failed')
   report[label]={'report':pin(dest/'RESULT.json'),'cases':{k:len(v['cases']) for k,v in data.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)}}
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'qualification input changed')
  report['passed']=True
 finally:
  (out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps(dict(passed=report['passed'],result=pin(out/'RESULT.json'),
   cases={k:len(v['cases']) for k,v in report.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)})))
if __name__=='__main__':main()
