#!/usr/bin/env python3
"""Real product classes, explicit synthetic framework IO. No phone operations."""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path
BASE=Path('/home/qq/hepta-2817368e-integrated242-r1/build-r2')
FOUNDATION=Path('/home/qq/hepta-2817368e-integrated243-r2/build-r1/compiled-app.jar')
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source')
WORK=Path('/home/qq/hepta-2817368e-preleaf-cleanup-r1')
STAGE=Path('/home/qq/hepta-ede0-final226-unified-staging-r1')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
def pin(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(v,m):
 if not v:raise RuntimeError(m)
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True);ap.add_argument('--product-jar',type=Path);ap.add_argument('--combo-only',action='store_true');ap.add_argument('--budget-only',action='store_true')
 a=ap.parse_args();out=a.out;out.mkdir(parents=True,exist_ok=False)
 original=BASE/'compiled-app.jar';android=STAGE/'compiler-dependencies/android.jar';jsonjar=STAGE/'compiler-dependencies/json-20240303.jar'
 sources=sorted((WORK/'src').rglob('*.java'))
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 fixtures=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 fixtures+=sorted(control.rglob('*.java'))
 # The saved old host fixture predates Config.profileTarget's widened type.
 # This checked cast changes only its known Ctrip test helper, not any product.
 retired=OLD/'tests/retained-empty-display/src/org/trillionnium/hepta/background/RetainedEmptyDisplayHostTest.java'
 text=retired.read_text();before='wire(false,config.profileTarget)'
 need(text.count(before)==1,'legacy fixture type adapter anchor')
 adapted=out/'adapted-fixtures/RetainedEmptyDisplayHostTest.java';adapted.parent.mkdir()
 adapted.write_text(text.replace(before,'wire(false,(ProfileTarget)config.profileTarget)'))
 fixtures.append(adapted)
 test=WORK/'tests/PreLeafRetirementHostTest.java'
 combo=WORK/'tests/RetainedForeignCombinationHostTest.java'
 budget=WORK/'tests/RetirementBudgetHostTest.java'
 home=Path('/home/qq/hepta-2817368e-home243-regression-r3/test/Home243FixtureSupport.java')
 raw=Path('/home/qq/hepta-2817368e-ordinary242-r1/source/sessions/recovery242-9db-2817368e-r1/entry-1797347203442798751-capture')
 rawfiles=[raw/('after-capture-'+n+'.txt') for n in ['recents','activities','windows','window-details']]
 report=dict(schema='hepta.retirement-first-claim-regression.v1',passed=False,phone_operations=0,
  fixture_scope='authored synthetic framework IO; production owner and policy classes unshadowed',
  inputs=[pin(p) for p in [original,FOUNDATION,android,jsonjar,*sources,test,combo,budget,home,*rawfiles,retired,*fixtures]],stages=[],
  legacy_test_type_adapter='Only known Ctrip fixture wire(false,(ProfileTarget)config.profileTarget); production unchanged')
 def run(label,cmd):
  r=subprocess.run(list(map(str,cmd)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+': '+r.stderr.decode(errors='replace')[-6000:]+'\n'+r.stdout.decode(errors='replace')[-4000:])
  return r.stdout.decode()
 try:
  need(pin(original)['sha256']=='294cbdaf3f38886eeab81e5738ed816894998fd0531bb4c22d2177ab6532b7b2','actual242 JAR changed')
  need(pin(FOUNDATION)['sha256']=='84fb73bc14148d15cafec98fe0c0ab5940562609835f0a68949177620e60dbb4','actual243 JAR changed')
  if a.product_jar:
   candidate=a.product_jar;report['integration_product']=pin(candidate)
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[FOUNDATION,jsonjar,android]))
   run('compile-product',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   need(entries and all(n.startswith('org/trillionnium/hepta/background/ProfileOwnedTask') or n.startswith('org/trillionnium/hepta/background/ProfileTaskPlatform') or n.startswith('org/trillionnium/hepta/background/PublicProfileRecentHistory') or n.startswith('org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence') for n in entries),'unexpected candidate class')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(FOUNDATION) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if info.filename not in entries:new.writestr(info,old.read(info.filename))
    for n,b in sorted(entries.items()):
     info=zipfile.ZipInfo(n,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   report['candidate_product']=pin(candidate);report['compiled_product_replacements']=sorted(entries)
  classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures,test,combo,budget,home])
  for jar in [original,candidate]:
   with zipfile.ZipFile(jar) as z:overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production shadow: '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  for label,jar,name,args in [
   ('baseline242',original,'PreLeafRetirementHostTest',['baseline']),
   ('candidate',candidate,'PreLeafRetirementHostTest',['candidate']),
   ('existing-retained',candidate,'RetainedEmptyDisplayHostTest',[]),
   ('existing-profile',candidate,'ProfileBrokerHostTest',[]),
   ('foreign-combination-baseline243',FOUNDATION,'RetainedForeignCombinationHostTest',['baseline',str(raw)]),
   ('foreign-combination-candidate',candidate,'RetainedForeignCombinationHostTest',['candidate',str(raw)]),
   ('retirement-budget',candidate,'RetirementBudgetHostTest',[])]:
   if a.combo_only and not label.startswith('foreign-combination'):continue
   if a.budget_only and label!='retirement-budget':continue
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(label,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,*args])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'));need(value.get('all_pass',value.get('passed')) is True,label+' did not pass');report[label]=value
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'qualification input changed')
  report['passed']=True
 finally:
  (out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps(dict(passed=report['passed'],result=str(out/'RESULT.json'),
   cases={k:len(v['cases']) for k,v in report.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)})))
if __name__=='__main__':main()
