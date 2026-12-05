#!/usr/bin/env python3
"""Host-only real compiled application regression; no Android/ADB execution."""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,zipfile
p=argparse.ArgumentParser()
p.add_argument('--compiled-app',type=Path,required=True)
p.add_argument('--json-jar',type=Path,required=True)
p.add_argument('--android-jar',type=Path,required=True)
p.add_argument('--compile-header',type=Path,required=True)
p.add_argument('--ocr-jars',type=Path,required=True)
p.add_argument('--jdk',type=Path,required=True)
p.add_argument('--out',type=Path,required=True)
a=p.parse_args()
source=Path(__file__).resolve().parents[2]
test=Path(__file__).resolve().with_name('XiaomiVisualPriceHostTest.java')
helper=source/'tests/native-app-fixtures/NativeXmlFixture.java'
generator=Path(__file__).with_name('generate_synthetic_fixtures.py')
inputs=[test,helper,generator,a.compiled_app,a.json_jar,a.android_jar,a.compile_header]
ocr=sorted(a.ocr_jars.glob('*.jar'))
assert len(ocr)==5 and all(x.is_file()for x in inputs+ocr)
assert not a.out.exists();a.out.mkdir(parents=True);(a.out/'classes').mkdir()
from generate_synthetic_fixtures import generate
fixtures=a.out/'synthetic-fixtures';generate(fixtures)
inputs += sorted(fixtures.iterdir())
def ref(f):return {'path':str(f),'bytes':f.stat().st_size,'sha256':hashlib.sha256(f.read_bytes()).hexdigest()}
with zipfile.ZipFile(a.compiled_app)as z:
 for name in ['NativeAppGoal','LocalTaskController','NativeAppSession','NativeAppObservation','HeptaAccessibilityService','TaskCompletionGate']:
  assert 'org/trillionnium/hepta/local/'+name+'.class' in z.namelist()
cp=[a.json_jar,a.compiled_app,a.android_jar,a.compile_header,*ocr]
report={'schema':'hepta.xiaomi-visual-price.portable-host.v1','passed':False,'inputs':[ref(x)for x in inputs+ocr],
        'phone_operations':0,'native_model_executed':False,'business_verified':False,'production_class_override':False,'steps':[]}
env=dict(os.environ);env['JAVA_HOME']=str(a.jdk);env['PATH']=str(a.jdk/'bin')+':/usr/bin:/bin'
for key in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH']:env.pop(key,None)
for name,argv in [
 ('compile',[a.jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,cp)),'-d',a.out/'classes',test,helper]),
 ('behavior',[a.jdk/'bin/java','-cp',os.pathsep.join(map(str,[a.out/'classes',*cp])),'org.trillionnium.hepta.local.XiaomiVisualPriceHostTest','candidate',a.out/'CASES.json',fixtures])]:
 argv=list(map(str,argv));start=time.monotonic();run=subprocess.run(argv,capture_output=True,env=env,timeout=120)
 for stream in ['stdout','stderr']:(a.out/(name+'.'+stream)).write_bytes(getattr(run,stream))
 report['steps'].append({'name':name,'argv':argv,'exit_code':run.returncode,'elapsed_seconds':time.monotonic()-start,
 'stdout':ref(a.out/(name+'.stdout')),'stderr':ref(a.out/(name+'.stderr'))})
 (a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n')
 if run.returncode:raise SystemExit(run.returncode)
assert not any(x.name in ['NativeAppGoal.class','LocalTaskController.class','NativeAppSession.class','NativeAppObservation.class',
                         'HeptaAccessibilityService.class','TaskCompletionGate.class']for x in (a.out/'classes').rglob('*.class'))
result=json.loads((a.out/'CASES.json').read_text());assert result['all_pass']and result['case_count']==25
report.update(passed=True,cases=result['case_count'],assertions=result['assertions'])
(a.out/'RESULT.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report))
