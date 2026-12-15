#!/usr/bin/env python3
"""Compile independent alias candidate; execute actual classes with labelled fixtures."""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path
WORK=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-2817368e-integrated245-r3/build-r1/compiled-app.jar')
BASE_SHA='838bc31a3af1499437f518efc371c58e3b91a023b00e691dc70e8f324f1a7511'
OLD=Path('/home/qq/hepta-2817368e-integrated245-r3/build-r1/source')
TOOLS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
PM=Path('/home/qq/hepta-2817368e-profile10-four-catalogue-metadata-v1')
REAL=Path('/home/qq/hepta-2817368e-profile10-four-alias-targets-v1')
HOME=Path('/home/qq/hepta-2817368e-home243-regression-r3/test/Home243FixtureSupport.java')
RAW=Path('/home/qq/hepta-2817368e-ordinary242-r1/source/sessions/recovery242-9db-2817368e-r1/entry-1797347203442798751-capture')
def pin(p):
 p=p.resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(b,m):
 if not b:raise RuntimeError(m)
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True);ap.add_argument('--product-jar',type=Path)
 a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 android=TOOLS/'android.jar';jsonjar=TOOLS/'json-20240303.jar';sources=sorted((WORK/'src').rglob('*.java'))
 own=list((WORK/'tests/framework').rglob('*.java'));relative={p.relative_to(WORK/'tests/framework').as_posix() for p in own}
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 fixtures=[p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in relative]
 fixtures.extend(p for p in control.rglob('*.java') if p.relative_to(control).as_posix() not in relative)
 fixtures.extend(own);fixtures.extend((WORK/'tests/org').rglob('*.java'))
 combined=WORK/'tests/org/trillionnium/hepta/background/AliasForeignCombinationHostTest.java'
 if combined.exists():fixtures.append(HOME)
 inputs=[BASE,android,jsonjar,WORK/'PREIMAGE-PINS.json',WORK/'run_host.py',*sources,*fixtures]
 pkgs=['com.motorola.mobiledesktop','com.netease.cloudmusic','com.qiyi.video','com.ss.android.ugc.aweme']
 inputs.extend(PM/(p+'-launcher.stdout') for p in pkgs);inputs.extend(REAL/(p+'.stdout') for p in pkgs)
 if combined.exists():inputs.extend(RAW/('after-capture-'+f+'.txt') for f in ['recents','activities','windows','window-details'])
 report=dict(schema='hepta.launcher-alias-combined-host-regression.v1',passed=False,phone_operations=0,
  fixture_scope='saved OEM PM fields and optional saved foreign raw; authored APK/signers/PM/user/stat/Binder/DM/clock',
  inputs=[pin(p) for p in inputs],stages=[])
 def run(label,args):
  r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=240)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+'\n'+r.stderr.decode(errors='replace')[-7000:]+'\n'+r.stdout.decode(errors='replace')[-1000:])
  return r.stdout.decode()
 try:
  need(pin(BASE)['sha256']==BASE_SHA,'actual245 JAR changed')
  pre=json.loads((WORK/'PREIMAGE-PINS.json').read_text())
  for row in pre['files']:
   original=OLD/'src/org/trillionnium/hepta/background'/row['name'];need(pin(original)['sha256']==row['sha256'],'actual245 source changed '+row['name'])
  if a.product_jar:
   candidate=a.product_jar.resolve();report['integration_product']=pin(candidate)
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[BASE,jsonjar,android]))
   run('compile-product',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   stems=[str(p.relative_to(WORK/'src').with_suffix('')) for p in sources]
   selected=lambda n:any(n==s+'.class' or n.startswith(s+'$') and n.endswith('.class') for s in stems)
   need(entries and all(selected(n) for n in entries),'unexpected production class output')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if not selected(info.filename):new.writestr(info,old.read(info.filename))
    for name,b in sorted(entries.items()):
     info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   report['candidate_product']=pin(candidate);report['compiled_production_replacements']=sorted(entries)
  candidate_pin=pin(candidate);classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures])
  for jar in [BASE,candidate]:
   with zipfile.ZipFile(jar) as z:overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production class shadow '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  suites=[('baseline245',BASE,'AliasBaselineHostTest',[out/'baseline-fixture-apks',PM,REAL]),
          ('alias-pm',candidate,'AliasPmHostTest',[out/'candidate-fixture-apks',PM,REAL]),
          ('alias-lifecycle',candidate,'AliasOwnedTaskLifecycleHostTest',[])]
  if combined.exists():suites.append(('alias-foreign-combination',candidate,'AliasForeignCombinationHostTest',['candidate',RAW]))
  for label,jar,name,args in suites:
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(label,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,*args])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'))
   need(value.get('passed') is True,label+' did not pass');report[label]=value
  need(candidate_pin==pin(candidate),'candidate JAR changed')
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'input changed during run')
  report['passed']=True
 finally:
  p=out/'RESULT.json';p.write_text(json.dumps(report,indent=2)+'\n');print(json.dumps({'passed':report['passed'],'result':pin(p)}))
if __name__=='__main__':main()
