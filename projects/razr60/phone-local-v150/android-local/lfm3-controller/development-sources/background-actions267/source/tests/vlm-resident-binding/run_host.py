#!/usr/bin/env python3
"""Actual complete candidate JAR through private Adapter/Session/Engine methods.
No production class overrides, model inference, Android execution or phone I/O."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--out',type=Path,required=True);p.add_argument('--production-jar',type=Path,required=True)
p.add_argument('--production-jar-sha256',required=True)
a=p.parse_args();here=Path(__file__).resolve().parent;s=here.parents[1];out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
tmp=out/'tmp';tmp.mkdir();classes=out/'classes';classes.mkdir()
T=Path('/home/qq/hepta-razr-941a-20261205')
J=T/'toolchains-audit-r1/jdk-17.0.21+9';Q=T/'toolchains-audit-r1/json-20240303.jar'
A=T/'toolchain-android-r1/platform-api36/android-36/android.jar';W=T/'candidate149-integrated-r1/compile-only-window-infos.jar'
task=Path('/home/qq/hepta-razr-20261207-6a4173/task155-originals/e5a19f4eee864538890121bd4e2e339c-r1/exact-task-originals/files/control-tasks/e5a19f4eee864538890121bd4e2e339c')
settings=Path('/home/qq/hepta-razr-20261207-6a4173/ordinary151-driver/sessions/xiaomi-preview166-96bb-r1/entry-1796787490763656965-tap/final-automatic-preferences.xml')
fixture=s/'tests/calendar-initial-admission-actual/CalendarInitialAdmissionActualReplay.java'
old=s/'tests/automatic-start-lifecycle/ports/android/system'
ports=[*sorted((here/'ports').rglob('*.java')),*[old/(n+'.java') for n in ('StructStat','OsConstants','ErrnoException')]]
helper=s/'tests/vlm-resident-contract/worker_host.py';test=here/'ResidentBindingHost.java';app=a.production_jar.resolve()
def ref(p):
 p=Path(p).resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def refs(ps):return [ref(x) for x in sorted(set(ps))]
assert ref(app)['sha256']==a.production_jar_sha256
assert ref(fixture)['sha256']=='bb64a8802d328c376b4049c701f3390adb32e805027b9e90c3620103a54592db'
assert ref(task/'result.json')['sha256']=='1b3073c977d57a95d18d478f8f8dfa32c36bd8c3205216b8a28904df3b8736d1'
assert ref(settings)['sha256']=='f681b911e56dfadf61eb33a6e0ce6671325558d0b136c78d0b887622af947bed'
assert ref(helper)['sha256']=='d1128146f47f5859de50d611efcb7a67440fba77ac0c0f1a4141ec92eff706f4'
originals=sorted(x for x in task.iterdir() if x.is_file());assert len(originals)==46
saved=ET.fromstring(settings.read_bytes()).find("string[@name='settings']").text
assert json.loads(saved)['sha256']=='cd7e4c49914f20387b574410fa2a3dd56d6600dc5e88d90ed062fb122b11a347'
decoded=out/'actual-settings.json';decoded.write_text(saved,encoding='utf-8')
inputs=refs([app,Q,A,W,settings,fixture,helper,test,Path(__file__),*ports,*originals])
prod=refs(sorted((s/'src').rglob('*.java')))
report={'schema':'hepta.vlm.resident-private-binding-qualification.v1','passed':False,'production_jar':ref(app),
 'fixed_fixture_source':str(s),'inputs':inputs,'production_source_pins':prod,'stages':[],
 'phone_operations':0,'native_inference_executed':False,'full_Adapter_execute_executed':False,
 'android_generation_absence_positive':False,'archive_maps_not_authority':True}
def stage(name,argv,timeout=90,expect=0):
 start=time.monotonic();r=subprocess.run(list(map(str,argv)),capture_output=True,timeout=timeout)
 for stream,data in [('stdout',r.stdout),('stderr',r.stderr)]:(out/(name+'.'+stream)).write_bytes(data)
 report['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':r.returncode,'seconds':time.monotonic()-start,
  'stdout':ref(out/(name+'.stdout')),'stderr':ref(out/(name+'.stderr'))})
 print(json.dumps({'stage':name,'exit_code':r.returncode,'stdout_tail':r.stdout.decode(errors='replace')[-500:],
  'stderr_tail':r.stderr.decode(errors='replace')[-8000:] if r.returncode else ''}),flush=True)
 if (expect==0 and r.returncode!=0) or (expect!=0 and r.returncode==0):raise RuntimeError(name+' exit differs')
 return r
try:
 cp=os.pathsep.join(map(str,[classes,app,Q,A,W]))
 stage('compile-binding-fixture',[J/'bin/javac','-J-Djava.io.tmpdir='+str(tmp),'--release','17','-proc:none','-implicit:none','-sourcepath','',
  '-encoding','UTF-8','-cp',cp,'-d',classes,*ports,fixture,test])
 generated={x.relative_to(classes).as_posix() for x in classes.rglob('*.class')}
 with zipfile.ZipFile(app) as z:assert not generated.intersection(z.namelist()),'no production class override'
 forged=out/'ForgedTaskMap.java'
 forged.write_text('package org.trillionnium.hepta.local;\nclass ForgedTaskMap { void f(LocalModelEngine.TaskResidentLease l,java.util.Map<String,Object> m)throws Exception{l.recordTaskExit(m);} }\n')
 neg=stage('compile-reject-map-task-cap',[J/'bin/javac','-J-Djava.io.tmpdir='+str(tmp),'-proc:none','-implicit:none','-sourcepath','',
  '-cp',cp,'-d',classes,forged],expect=1)
 assert b'incompatible types' in neg.stderr and b'ResidentTaskRetirement' in neg.stderr
 stage('actual-binding-consumers',[J/'bin/java','--add-opens=java.base/java.io=ALL-UNNAMED','--add-opens=java.base/sun.nio.ch=ALL-UNNAMED',
  '-Djava.io.tmpdir='+str(tmp),'-Djava.awt.headless=true','-Dhost.uid='+str(os.getuid()),'-Dhost.gid='+str(os.getgid()),'-Xmx768m',
  '-cp',cp,'org.trillionnium.hepta.local.ResidentBindingHost','/usr/bin/python3',helper,out/'work',task,decoded,out/'CASES.json'],120)
 report['cases']=json.loads((out/'CASES.json').read_text());assert report['cases']['passed']
 assert inputs==refs([app,Q,A,W,settings,fixture,helper,test,Path(__file__),*ports,*originals])
 assert prod==refs(sorted((s/'src').rglob('*.java')))
 report['original_inputs_source_jar_unchanged']=True;report['passed']=True
except BaseException as e:report['error']=repr(e)
(out/'RESULT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({'passed':report['passed'],'error':report.get('error'),'result':ref(out/'RESULT.json'),
 'cases':report.get('cases',{}).get('cases'),'checks':report.get('cases',{}).get('checks')}),flush=True)
sys.exit(0 if report['passed'] else 1)
