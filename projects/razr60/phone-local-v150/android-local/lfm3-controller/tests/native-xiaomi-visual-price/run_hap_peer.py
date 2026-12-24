#!/usr/bin/env python3
"""Run actual compiled HAP entry predicates with explicitly detached synthetic fields."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,zipfile
p=argparse.ArgumentParser(description=__doc__)
for k in ('compiled-app','json-jar','android-jar','compile-header','ocr-jars','jdk','out'):
    p.add_argument('--'+k,type=Path,required=True)
a=p.parse_args();source=Path(__file__).resolve().parents[2]
files=[Path(__file__).with_name('XiaomiHapPeerHostTest.java'),Path(__file__).with_name('XiaomiVisualPriceHostTest.java'),
       source/'tests/native-app-fixtures/NativeXmlFixture.java']
ocr=sorted(a.ocr_jars.glob('*.jar'));cp=[a.compiled_app,a.json_jar,a.android_jar,a.compile_header,*ocr]
assert len(ocr)==5 and all(x.is_file() for x in files+cp)
assert not a.out.exists() and source not in a.out.resolve().parents
a.out.mkdir(parents=True);classes=a.out/'classes';classes.mkdir()
def ref(x):return {'path':str(x),'bytes':x.stat().st_size,'sha256':hashlib.sha256(x.read_bytes()).hexdigest()}
report={'schema':'hepta.xiaomi-hap-peer.portable-host.v1','passed':False,'inputs':[ref(x) for x in files+cp],
        'phone_operations':0,'native_model_executed':False,'production_class_override':False,'steps':[]}
env=dict(os.environ);env['JAVA_HOME']=str(a.jdk);env['PATH']=str(a.jdk/'bin')+':/usr/bin:/bin'
for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(k,None)
def run(name,argv):
    argv=list(map(str,argv));t=time.monotonic();x=subprocess.run(argv,capture_output=True,env=env,timeout=120)
    for k in ('stdout','stderr'):(a.out/(name+'.'+k)).write_bytes(getattr(x,k))
    report['steps'].append({'name':name,'argv':argv,'exit_code':x.returncode,'elapsed_seconds':time.monotonic()-t,
       'stdout':ref(a.out/(name+'.stdout')),'stderr':ref(a.out/(name+'.stderr'))})
    (a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
    if x.returncode:raise SystemExit(x.returncode)
run('compile',[a.jdk/'bin/javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath','',
               '-cp',os.pathsep.join(map(str,cp)),'-d',classes,*files])
with zipfile.ZipFile(a.compiled_app) as z:
    prod=set(z.namelist())
    assert 'org/trillionnium/hepta/local/HeptaAccessibilityService.class' in prod
    assert not any(x.relative_to(classes).as_posix() in prod for x in classes.rglob('*.class'))
run('behavior',[a.jdk/'bin/java','-cp',os.pathsep.join(map(str,[classes,*cp])),
                'org.trillionnium.hepta.local.XiaomiHapPeerHostTest','candidate',a.out/'CASES.json'])
q=json.loads((a.out/'CASES.json').read_text())
assert q['all_pass'] and q['cases']==20 and q['assertions']==60
assert report['inputs']==[ref(x) for x in files+cp]
report.update(passed=True,qualification=q,inputs_unchanged=True)
(a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps({'passed':True,'cases':q['cases'],'assertions':q['assertions'],'phone_operations':0}))
