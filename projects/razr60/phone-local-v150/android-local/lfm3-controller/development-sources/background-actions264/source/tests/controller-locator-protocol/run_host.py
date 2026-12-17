#!/usr/bin/env python3
"""Compile only the changed production classes against the complete app JAR.
Execute the same producer/parser/binding fixture on the original and fixed app.
No device, network, Android IO port, or replacement production implementation.
"""
import argparse,hashlib,json,os,subprocess,zipfile
from pathlib import Path

def pin(p):
 b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for name in ['baseline-app','java-home','android-jar','json-jar','out']:
  ap.add_argument('--'+name,type=Path,required=True)
 ap.add_argument('--actual-fixture',type=Path)
 a=ap.parse_args();root=Path(__file__).resolve().parent;source=root.parent.parent
 a.out.mkdir(parents=True,exist_ok=False);prod=a.out/'production-classes';prod.mkdir();tests=a.out/'test-classes';tests.mkdir()
 files=[source/'src/org/trillionnium/hepta/background'/n for n in ['BrokerProtocol.java','PublicPermissionControllerUi.java']]
 testfiles=list((root/'src').rglob('*.java'))
 inputs=[a.baseline_app,a.android_jar,a.json_jar,*files,*testfiles]+([a.actual_fixture] if a.actual_fixture else [])
 report={'schema':'hepta.controller-locator-protocol-host.v1','passed':False,'phone_operations':0,'production_implementations_mocked':False,
         'inputs':[pin(p) for p in inputs],'stages':[]}
 def run(label,cmd):
  p=subprocess.run([str(x) for x in cmd],capture_output=True,timeout=90)
  (a.out/(label+'.stdout')).write_bytes(p.stdout);(a.out/(label+'.stderr')).write_bytes(p.stderr)
  report['stages'].append({'name':label,'exit_code':p.returncode,'stdout':pin(a.out/(label+'.stdout')),'stderr':pin(a.out/(label+'.stderr'))})
  if p.returncode:raise RuntimeError(label+': '+p.stderr.decode(errors='replace')[-6000:])
  return p.stdout.decode()
 try:
  cp=os.pathsep.join(map(str,[a.baseline_app,a.json_jar,a.android_jar]))
  run('compile-production',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',prod,*files])
  overlays={p.relative_to(prod).as_posix():p.read_bytes() for p in prod.rglob('*.class')}
  prefixes=['org/trillionnium/hepta/background/BrokerProtocol','org/trillionnium/hepta/background/PublicPermissionControllerUi']
  assert overlays and all(any(n==q+'.class' or n.startswith(q+'$') for q in prefixes) for n in overlays)
  merged=a.out/'compiled-app.jar'
  with zipfile.ZipFile(a.baseline_app) as old,zipfile.ZipFile(merged,'w',zipfile.ZIP_DEFLATED) as new:
   oldnames=set(old.namelist());assert set(overlays)<=oldnames
   for n in old.namelist():new.writestr(n,overlays[n] if n in overlays else old.read(n))
  with zipfile.ZipFile(a.baseline_app) as old,zipfile.ZipFile(merged) as new:
   assert set(old.namelist())==set(new.namelist())
   changed=[n for n in old.namelist() if old.read(n)!=new.read(n)]
   assert changed and set(changed)<=set(overlays)
  report['changed_production_members']=changed;report['compiled_app']=pin(merged)
  cp=os.pathsep.join(map(str,[merged,a.json_jar,a.android_jar]))
  run('compile-tests',[a.java_home/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',tests,*testfiles])
  with zipfile.ZipFile(merged) as jar:
   assert not ({p.relative_to(tests).as_posix() for p in tests.rglob('*.class')} & set(jar.namelist()))
  fixture=str(a.actual_fixture) if a.actual_fixture else 'synthetic'
  for label,mode,jar in [('baseline','baseline',a.baseline_app),('fixed','fixed',merged)]:
   cp=os.pathsep.join(map(str,[tests,jar,a.json_jar,a.android_jar]))
   output=run(label,[a.java_home/'bin/java','-cp',cp,'org.trillionnium.hepta.background.ControllerLocatorProtocolHostTest',mode,fixture])
   result=json.loads(output.strip().splitlines()[-1]);assert result['all_pass']
   report[label]=result
  assert report['baseline']['baseline_rejected_legitimate_producer']
  assert report['fixed']['locator_chars']==report['baseline']['locator_chars']>256
  assert all(pin(Path(p['path']))==p for p in report['inputs'])
  report['passed']=True
 finally:
  (a.out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
  print(json.dumps({'passed':report['passed'],'result':pin(a.out/'RESULT.json'),'baseline':report.get('baseline'),'fixed':report.get('fixed')},ensure_ascii=False))
if __name__=='__main__':main()
