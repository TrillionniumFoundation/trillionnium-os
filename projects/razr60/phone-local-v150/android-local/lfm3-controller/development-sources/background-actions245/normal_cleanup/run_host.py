#!/usr/bin/env python3
"""Actual product classes; synthetic framework latencies; no phone operations."""
import argparse,hashlib,json,os,re,subprocess,zipfile
from pathlib import Path
WORK=Path(__file__).resolve().parent
BASE=Path('/home/qq/hepta-2817368e-integrated244-r2/build-r1/compiled-app.jar')
BASE_SHA='b76151c26cbc7906157fd9dd69aa6a506da0b78acbe73bf163f318333e7c381e'
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2/build-r1/source')
TOOLS=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
JAVA=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
BUDGET=Path('/home/qq/hepta-2817368e-preleaf-cleanup-r1/tests/RetirementBudgetHostTest.java')
LOG=Path('/home/qq/hepta-2817368e-notally244-diagnostics-v1/broker-output-stream.stdout')
def pin(p):
 p=p.resolve();b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def need(b,m):
 if not b:raise RuntimeError(m)
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--out',type=Path,required=True);ap.add_argument('--product-jar',type=Path)
 a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
 android=TOOLS/'android.jar';jsonjar=TOOLS/'json-20240303.jar';sources=sorted((WORK/'src').rglob('*.java'))
 test=WORK/'tests/org/trillionnium/hepta/background/NormalCloseBudgetHostTest.java'
 legacy=OLD/'tests/profile-finishing-recent-init/src';control=OLD/'tests/background-control-permission-init/src'
 excluded={'android/content/Intent.java','android/content/pm/ActivityInfo.java'}
 fixtures=sorted(p for p in legacy.rglob('*.java') if p.relative_to(legacy).as_posix() not in excluded)
 fixtures+=sorted(control.rglob('*.java'))
 report=dict(schema='hepta.general-normal-close-budget-regression.v1',passed=False,phone_operations=0,
  input_scope='saved Notally244 failure plus authored synthetic framework latency',stages=[],
  inputs=[pin(p) for p in [BASE,android,jsonjar,LOG,BUDGET,test,*sources,*fixtures]])
 def run(label,args):
  r=subprocess.run(list(map(str,args)),stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
  so=out/(label+'.stdout');se=out/(label+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append(dict(name=label,exit_code=r.returncode,stdout=pin(so),stderr=pin(se)))
  need(r.returncode==0,label+'\n'+r.stderr.decode(errors='replace')[-7000:]+'\n'+r.stdout.decode(errors='replace')[-3000:])
  return r.stdout.decode()
 try:
  need(pin(BASE)['sha256']==BASE_SHA,'actual244 JAR changed')
  need(pin(LOG)['sha256']=='e489838fab6c245f53f126a02b3bb1eb9cbc9a12787c529064c7814d84d61aa2','saved actual Notally log changed')
  if a.product_jar:
   candidate=a.product_jar.resolve();report['integration_product']=pin(candidate)
  else:
   classes=out/'candidate-classes';classes.mkdir();cp=os.pathsep.join(map(str,[BASE,jsonjar,android]))
   run('compile-product',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*sources])
   entries={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
   stems=['org/trillionnium/hepta/background/ProfileOwnedTask','org/trillionnium/hepta/background/BackgroundDisplayBroker','org/trillionnium/hepta/local/GeneralAppResource']
   selected=lambda n:any(n==s+'.class' or n.startswith(s+'$') and n.endswith('.class') for s in stems)
   need(entries and all(selected(n) for n in entries),'unexpected production compilation')
   candidate=out/'candidate-product.jar'
   with zipfile.ZipFile(BASE) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED) as new:
    for info in old.infolist():
     if not selected(info.filename):new.writestr(info,old.read(info.filename))
    for name,b in sorted(entries.items()):
     info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;new.writestr(info,b)
   report['candidate_product']=pin(candidate);report['compiled_product_replacements']=sorted(entries)
  candidate_pin=pin(candidate)
  classes=out/'test-classes';classes.mkdir();cp=os.pathsep.join(map(str,[candidate,jsonjar,android]))
  run('compile-fixtures',[JAVA/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',classes,*fixtures,BUDGET,test])
  for jar in [BASE,candidate]:
   with zipfile.ZipFile(jar) as z:overlap={p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}&set(z.namelist())
   need(not overlap,'production class shadow: '+repr(sorted(overlap)))
  report['production_classes_shadowed']=False
  for label,jar,name,args in [('baseline244',BASE,'NormalCloseBudgetHostTest',['baseline',str(LOG)]),
                            ('normal-general245',candidate,'NormalCloseBudgetHostTest',['candidate',str(LOG)]),
                            ('existing-exceptional-budget',candidate,'RetirementBudgetHostTest',[])]:
   cp=os.pathsep.join(map(str,[classes,jar,jsonjar,android]))
   s=run(label,[JAVA/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,*args])
   value=next(json.loads(line) for line in s.splitlines() if line.startswith('{'))
   need(value.get('passed') is True,label+' did not pass');report[label]=value
  broker=run('broker-bytecode',[JAVA/'javap','-classpath',candidate,'-c','-p','org.trillionnium.hepta.background.BackgroundDisplayBroker'])
  call='ProfileOwnedTask.beginNormalCleanup:(JJLjava/util/function/BooleanSupplier;Z)'
  at=broker.find(call);need(at>=0 and 'BrokerProtocol$Config.generalAppLease:Z' in broker[max(0,at-450):at],
      'normal budget is not bound to exact config.generalAppLease')
  resource=run('resource-bytecode',[JAVA/'javap','-classpath',candidate,'-c','-p','org.trillionnium.hepta.local.GeneralAppResource'])
  blocks=re.split(r'\n  (?=(?:private|public|protected|static|final|void|boolean))',resource)
  close=[b for b in blocks if 'lambda$closeDisplay' in b.split('\n',1)[0]]
  need(len(close)==1 and 'long 7000l' in close[0] and 'java/lang/Math.min:(JJ)J' in close[0]
       and 'Field expires:J' in close[0] and 'rpc:' in close[0],'General close does not preserve expiry-capped 7000ms request')
  report['compiled_entrypoints_verified']=True
  need(candidate_pin==pin(candidate),'candidate JAR changed during run')
  need(all(pin(Path(p['path']))==p for p in report['inputs']),'pinned input changed during run')
  report['passed']=True
 finally:
  path=out/'RESULT.json';path.write_text(json.dumps(report,indent=2)+'\n');print(json.dumps({'passed':report['passed'],'result':pin(path)}))
if __name__=='__main__':main()
