"""Compile the exact old H plus the real119 lifetime call, then execute its unchanged9 cases."""
from pathlib import Path
import hashlib,json,os,subprocess,traceback,runpy
F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r2')
S=F/'source';G=F/'full185-run-r1/collection/gates/native-xiaomi-ordinary-preview'
O=Path('/home/qq/hepta-current119-ordinary-lifetime-focus-e57dd0181fd1-20261203-r3b')
B=Path('/home/qq/hepta-razr-root1876-20261129');J=B/'toolchains/jdk-17.0.21+9'
R=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
def need(v,m):
 if not v:raise RuntimeError(m)
def ref(p):
 raw=p.read_bytes();return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def check(p,n,h):
 r=ref(p);need((r['bytes'],r['sha256'])==(n,h),'complete input pin '+str(p));return r
def write(p,b):
 with p.open('xb') as f:f.write(b)
def save(p,v):write(p,(json.dumps(v,sort_keys=True,indent=2)+'\n').encode());return ref(p)
os.umask(0o077);need(os.getuid()==1000,'ordinary HOST UID')
need(O.is_dir() and set(p.name for p in O.iterdir())=={'focus119_ordinary_lifetime_r3.py','DetailScrollHostTest.java','LIFETIME-FIXTURE.json'},'exact newly staged focus author and H')
source=check(S/'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java',34705,'a3b394ffffd0b06a0ef0181dcbb9c588c22f49e745e846d8c9b44b46b6392e1d')
generated=check(O/'DetailScrollHostTest.java',34939,'36e4689c6f4e4f334ddca7cc27516e81f44d33210619e26c0bbd25e12881adc8')
test=check(S/'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java',11076,'32d69fb9895b10f93239509acc86a5ec197c659991a5217a4678f1522c221060')
controller=check(S/'src/org/trillionnium/hepta/local/LocalTaskController.java',376936,'f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609')
sdk=check(R/'actual119-complete-sdk-classes/actual119-sdk-classes.jar',3647645,'432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73')
jar=check(B/'toolchains/json-20240303.jar',78332,'3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed')
aosp=check(B/'recovery114-full-sdk-verifiers-369b-r1/aosp-json-android34.jar',37369,'935060fcf98593335f53a0104ae6914ff98bb68e6eae824fbd9b87a3e7e35f15')
parent=check(G/'RESULT.json',707070,'838d7099d533afa12004040e22bbe6ac9429e859fd45aa227172eda5767a6f39')
p=json.loads((G/'RESULT.json').read_bytes());need(p['all_pass'] is False and [r['exit_code']for r in p['commands']]==[0,0,1],'actual previous compile/navigation pass and ordinary failure')
proof=json.loads((O/'LIFETIME-FIXTURE.json').read_bytes());old=(S/proof['path']).read_text();new=(O/'DetailScrollHostTest.java').read_text()
need(old.count(proof['before'])==1 and new.count(proof['after'])==1 and old.replace(proof['before'],proof['after'],1)==new and new.replace(proof['after'],proof['before'],1)==old,'entire original H and single bounded lifetime call roundtrip')
need((S/'src/org/trillionnium/hepta/local/LocalTaskController.java').read_text().count('                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\n')==1,'actual Controller bind before observation')
base=G/'navigation-classes';class_refs=[ref(x)for x in sorted(base.rglob('*.class'))];need(class_refs,'all prior actually compiled classes retained')
inputs=[source,generated,test,controller,sdk,jar,aosp,parent,ref(O/'LIFETIME-FIXTURE.json'),ref(Path(__file__))]+class_refs
external_source=check(S/'tools/host_external_inputs.py',17366,'7b3efef0c7adb31e08ce780b416c81f0df73d2f5e18329e4fa1705c1832d7394')
external=runpy.run_path(str(S/'tools/host_external_inputs.py'))
external_refs=external['source_refs']()
for row in p['inputs_before']:
 need(external['ref'](Path(row['path']),row)==row,'every complete original failed-stage input unchanged through original pinned alias reader')
inputs.extend(external_refs)
classes=O/'classes';classes.mkdir();empty=O/'empty';empty.mkdir();tmp=O/'tmp';tmp.mkdir()
env=dict(os.environ,TMPDIR=str(tmp))
for key in ('PYTHONPATH','PYTHONOPTIMIZE','CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS'):env.pop(key,None)
cp=os.pathsep.join((str(base),jar['path'],sdk['path'],aosp['path']))
compile=[str(J/'bin/javac'),'-J-Djava.io.tmpdir='+str(tmp),'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-sourcepath',str(empty),'-cp',cp,'-d',str(classes),generated['path']]
execute=list(p['commands'][2]['argv']);execute[execute.index('-cp')+1]=str(classes)+os.pathsep+execute[execute.index('-cp')+1];execute[-1]=str(O/'cases')
result=dict(schema='hepta.current119.original-nine-lifetime-fixture.v1',passed=False,phone_operations=0,production_changed=False,original_tests_changed=False,original_failed_parent=parent,inputs_before=inputs,fixture=proof,commands=[],model_inference=False,business_verified=False)
try:
 for name,argv in (('compile-exact-generated-H',compile),('unchanged-original-nine-cases',execute)):
  q=subprocess.run(argv,capture_output=True,env=env,timeout=180)
  write(O/(name+'.stdout'),q.stdout);write(O/(name+'.stderr'),q.stderr)
  result['commands'].append(dict(name=name,argv=argv,exit_code=q.returncode,stdout=ref(O/(name+'.stdout')),stderr=ref(O/(name+'.stderr'))))
  need(q.returncode==0,'actual '+name+' failed')
 cases=json.loads((O/'cases/RESULT.json').read_bytes())
 need(cases['all_pass'] is True and len(cases['cases'])==9 and cases['assertions']==69 and all(c['passed'] is True for c in cases['cases']),'all unchanged original9 cases/69 assertions executed')
 result.update(passed=True,cases=9,assertions=69,case_result=ref(O/'cases/RESULT.json'),generated_class_inventory=[ref(x)for x in sorted(classes.rglob('*.class'))])
except BaseException:result['error']=traceback.format_exc()
finally:
 result['inputs_after']=[ref(Path(r['path']))for r in inputs];result['inputs_unchanged']=result['inputs_after']==inputs
 result['prior_classes_unchanged']=[ref(x)for x in sorted(base.rglob('*.class'))]==class_refs
 result['original_parent_inputs_unchanged']=all(external['ref'](Path(row['path']),row)==row for row in p['inputs_before'])
 result['passed']=result['passed'] and result['original_parent_inputs_unchanged']
 result['passed']=result['passed'] and result['inputs_unchanged'] and result['prior_classes_unchanged']
 rr=save(O/'RESULT.json',result);print(json.dumps(dict(result=rr,passed=result['passed'],cases=result.get('cases'),assertions=result.get('assertions'),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed']else 1)
