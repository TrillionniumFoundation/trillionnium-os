#!/usr/bin/env python3
"""Actual production owner/Broker overlay; authored Android ports, no phone IO."""
import argparse,hashlib,json,os,subprocess,zipfile,shutil
from pathlib import Path
WORK=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-2817368e-integrated246-r1/build-r1/compiled-app.jar')
BASE_SHA='ac4d2f6d6efb948b9a632e2e59daf1cda499f637bef3352ec062582ad4397682'
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source')
TOOLS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
LOG=Path('/home/qq/hepta-2817368e-ctrip246-diagnostics-v1/broker-output-stream.stdout')
def pin(p):
 p=p.resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(b,m):
 if not b:raise RuntimeError(m)
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',required=True,type=Path);ap.add_argument('--product-jar',type=Path);ap.add_argument('--test-source',required=True,type=Path)
 a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 android=TOOLS/'android.jar';jsonjar=TOOLS/'json-20240303.jar'
 sources=sorted((WORK/'candidate-r1/src').rglob('*.java'))
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 fixtures=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 fixtures+=sorted(control.rglob('*.java'))
 test=out/'test/GeneralLaunchPermissionExitHostTest.java';test.parent.mkdir();shutil.copyfile(a.test_source.resolve(),test)
 report=dict(schema='hepta.general-launch-permission-first-claim.v1',passed=False,phone_operations=0,
  fixture_scope='authored TaskInfo/cookies/Binder and clock; unchanged actual typed permission-transition constructor and owner/history classes',
  inputs=[pin(p) for p in [BASE,android,jsonjar,LOG,a.test_source,*sources,*fixtures]],stages=[])
 def run(label,args):
  r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+'\n'+r.stderr.decode(errors='replace')[-7000:]+'\n'+r.stdout.decode(errors='replace')[-3000:])
  return r.stdout.decode()
 try:
  need(pin(BASE)['sha256']==BASE_SHA,'actual246 JAR changed')
  need(pin(LOG)['sha256']=='eedbbcc9ba9620b4408872f1542c8d931016d11e99de761b0c8f2051e837c29a','saved original Ctrip trace changed')
  need(len(sources)==2,'candidate source closure')
  expected={'ProfileOwnedTask.java':'f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705','BackgroundDisplayBroker.java':'e2603de0057b8e801ba34f7f040a393920ef717aed44ee610dae7ff05ab4e5c6'}
  need(all(pin(p)['sha256']==expected[p.name] for p in sources),'candidate source changed')
  if a.product_jar:
   candidate=a.product_jar.resolve();report['integration_product']=pin(candidate)
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[BASE,jsonjar,android]))
   run('compile-product',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   stems=['org/trillionnium/hepta/background/ProfileOwnedTask','org/trillionnium/hepta/background/BackgroundDisplayBroker']
   selected=lambda n:any(n==s+'.class' or n.startswith(s+'$') and n.endswith('.class') for s in stems)
   need(entries and all(selected(n) for n in entries),'unexpected candidate compiled family')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if not selected(info.filename):new.writestr(info,old.read(info.filename))
    for name,b in sorted(entries.items()):
     info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   report['candidate_product']=pin(candidate);report['compiled_product_replacements']=sorted(entries)
  candidate_pin=pin(candidate)
  classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures,test])
  for jar in [BASE,candidate]:
   with zipfile.ZipFile(jar) as z:overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production shadow '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  for label,jar,name,args in [('baseline246',BASE,'GeneralLaunchPermissionExitHostTest',['baseline',str(LOG)]),
                            ('candidate',candidate,'GeneralLaunchPermissionExitHostTest',['candidate',str(LOG)]),
                            ('existing-profile',candidate,'ProfileBrokerHostTest',[])]:
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(label,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,*args])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'))
   need(value.get('passed',value.get('all_pass')) is True,label+' not passed');report[label]=value
  broker=run('broker-bytecode',[JAVA/'javap','-classpath',candidate,'-c','-p','org.trillionnium.hepta.background.BackgroundDisplayBroker'])
  at=broker.find('ProfileOwnedTask.observeGeneralLaunch:')
  need(at>=0 and 'BrokerProtocol$Config.generalAppLease:Z' in broker[max(0,at-1200):at]
       and 'BrokerProtocol$Request.deadline:J' in broker[max(0,at-500):at]
       and 'Field expires:J' in broker[max(0,at-400):at]
       and 'java/lang/Math.min:(JJ)J' in broker[max(0,at-300):at],'new read not bound to General launch/original request expiry')
  report['compiled_entrypoint_verified']=True
  need(candidate_pin==pin(candidate),'candidate JAR changed')
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'pinned input changed')
  report['passed']=True
 finally:
  path=out/'RESULT.json';path.write_text(json.dumps(report,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'result':pin(path),
                   'cases':{k:len(v['cases']) for k,v in report.items() if isinstance(v,dict) and isinstance(v.get('cases'),list)}}))
if __name__=='__main__':main()
