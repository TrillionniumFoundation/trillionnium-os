#!/usr/bin/env python3
"""Publish the actually installed249 HOST business closure. No phone operation."""
import ast,hashlib,importlib,json,re,subprocess,sys
from pathlib import Path
sys.dont_write_bytecode=True
PREP=Path(__file__).resolve().parent
ROOT=Path('/home/qq/hepta-2817368e-business249-r1')
OLD=Path('/home/qq/hepta-2817368e-business247-r2')
ORDINARY=Path('/home/qq/hepta-2817368e-ordinary249-r1')
APPROVED=PREP/'approved247src'
INPUTS={
 'bundle':('/home/qq/hepta-2817368e-ordinary249-r1/BINDING.json',3522,'4feae90bfbbae8749917d098c8c06ff4ec90948a740d7ac20de99294db28d2b1'),
 'installation':('/home/qq/hepta-2817368e-install249-v1/RESULT.json',1588,'dffd3b5d3aa7cb07bd30aa0a8426881d4c98d0fea5c33c51ee2f4d5b397a93e7'),
 'installed_observation':('/home/qq/hepta-2817368e-install249-v1/INSTALLED-CURRENT.json',375,'07a39960e32cb3040263310844b636b3e06da566414ff407de4b4cb834942554'),
 'completion':('/home/qq/hepta-2817368e-calculator247-recovery-completion-v1/COMPLETION.json',15848,'5eb12fd6b5f0232dc5e4e555a2b52665531d003494defa448a5a8ee7208f6a03')}
PINS={k:dict(path=p,bytes=n,sha256=s) for k,(p,n,s) in INPUTS.items()}
SOURCE_PINS_SHA='ea3fbdc501386726c1bfebcb1751c3df4b3ca161d6565aacf596038bf8dc2682'
HISTORY_SHA='2b30f7876086d872bfeae8dae0c65e20a127df64da414defcc5802aae580338c'
def ref(path):
 p=Path(path);raw=p.read_bytes();return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def publish(path,raw):
 with path.open('xb') as stream:stream.write(raw)
 return ref(path)
def once(source,before,after):
 assert source.count(before)==1,(before[:100],source.count(before));return source.replace(before,after,1)
def versions(source):
 for prefix in ('hepta','business','controller','general_monitor','ctrip','ordinary','signed','actual','INSTALL','Installed','installed','install','after','calculator','notally','shopping','unbound','recovery_after'):
  source=source.replace(prefix+'247',prefix+'249')
 source=source.replace('0.247.0','0.249.0')
 return re.sub(r'(?<![A-Za-z0-9])247(?![A-Za-z0-9])','249',source)
def assignments(source,changes):
 lines=source.splitlines(True);found=set();edits=[]
 for node in ast.parse(source).body:
  if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in changes:
   name=node.targets[0].id;assert name not in found;found.add(name);edits.append((node.lineno,node.end_lineno,name+'='+changes[name]+'\n'))
 assert found==set(changes),(found,set(changes))
 for first,last,new in sorted(edits,reverse=True):lines[first-1:last]=[new]
 return ''.join(lines)
def functional(tree,except_assign=()):
 return [ast.dump(node,include_attributes=False) for node in tree.body if not(isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in except_assign)]

def sources17(source):
 return once(once(source,"len(manifest['sources']) == 16","len(manifest['sources']) == 17"),
             'exact 16-source manifest required','exact 17-source manifest required')
def check_wrapper_load_bound_plan(wrapper,plan_ref):
 import importlib.util
 spec=importlib.util.spec_from_file_location('host_wrapper_check_'+wrapper.stem,wrapper)
 module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
 raw=Path(plan_ref['path']).read_bytes();assert ref(plan_ref['path'])==plan_ref
 result=module.load_bound_plan(Path(plan_ref['path']),plan_ref['sha256'])
 assert result==json.loads(raw)
 return dict(wrapper=ref(wrapper),plan=plan_ref,passed=True,entry='load_bound_plan',phone_operations=0,model_executions=0)

for row in PINS.values():assert ref(row['path'])==row
assert ref(OLD/'RESULT.json')['sha256']=='e39f90de3c722645d149c00168fc91ca09f7cfab55d8f9d5334dc1bee982a2b8'
prior=json.loads((OLD/'RESULT.json').read_bytes())
assert ref(prior['source_manifest']['path'])==prior['source_manifest']
old_manifest=json.loads(Path(prior['source_manifest']['path']).read_bytes());assert len(old_manifest['sources'])==16
for name,pin in old_manifest['sources'].items():
 actual=ref(OLD/'source'/name);assert {k:v for k,v in actual.items() if k!='path'}==pin
for row in prior['wrappers']:assert ref(row['path'])==row
assert ref(PREP/'SOURCE-PINS-ANDROID-r2.json')['sha256']==SOURCE_PINS_SHA
approved=json.loads((PREP/'SOURCE-PINS-ANDROID-r2.json').read_bytes())['sources']
assert len(approved)==17 and {Path(x['path']).name for x in approved}=={p.name for p in APPROVED.glob('*.py')}
for row in approved:
 p=APPROVED/Path(row['path']).name;now=ref(p);assert now['bytes']==row['bytes'] and now['sha256']==row['sha256']
assert ref(PREP/'latest247_history.py.txt')['sha256']==HISTORY_SHA
history=(PREP/'latest247_history.py.txt').read_text()
old_controller=(APPROVED/'controller247_contract.py').read_text()
header=old_controller[:old_controller.index('HISTORICAL_VERSION_CODE=')]
tail=old_controller[old_controller.index('_VERIFIED=None'):]

# First exercise the unmodified new historical verifier against all45 originals.
# It imports the pinned old247 verifier; no current controller/Phone method runs.
history_probe=assignments(header,{'PINS':repr(PINS)})+history
namespace={'__name__':'hepta249_saved_history_probe','__file__':str(PREP/'latest247_history.py.txt')}
exec(compile(history_probe,str(PREP/'HISTORY-PROBE-SOURCE.py'),'exec'),namespace)
historical=namespace['historical_recovery']()
assert historical['completion']['schema']=='hepta.calculator247.final-recovery-completion.v1'
assert historical['installed']['version_code']==247 and historical['completion']['original_business_passed'] is False
assert historical['phone_operations']==0 and historical['model_executions']==0 and historical['fresh_phone_readiness_claimed'] is False
history_ref=publish(PREP/'HISTORY-CHECK.json',encoded(dict(schema='hepta249.saved247-history-host-check.v1',passed=True,
 completion=PINS['completion'],helper=ref(PREP/'latest247_history.py.txt'),prior_controller=namespace['_PREVIOUS247_CONTROLLER'],
 original_source_evidence_count=len(historical['completion']['source_evidence']),original_business_passed=False,
 installed_historical_version=247,new_product_installation_claimed=False,fresh_phone_readiness_claimed=False,
 phone_operations=0,model_executions=0,original_claim_replayed=False)))

assert not ROOT.exists();(ROOT/'source').mkdir(parents=True)
source_changes=[]
for path in sorted(APPROVED.glob('*.py')):
 source=path.read_text();fresh=versions(source);name=versions(path.name)
 if path.name=='controller247_contract.py':
  current_tail=versions(tail)
  current_tail=once(current_tail,'historical_recovery_version=246,current_product_version=249','historical_recovery_version=247,current_product_version=249')
  current_tail=current_tail.replace('historical246 completion','historical247 completion').replace('historical244 recovery','historical247 recovery')
  current_tail=current_tail.replace('Separate saved244 recovery from real246 installation','Separate saved247 recovery from real249 installation')
  current_header=versions(header).replace('preserved real244 recovery history','preserved real247 recovery history')
  fresh=current_header+history+'\n'+current_tail
  fresh=assignments(fresh,{'PINS':'json.loads('+repr(json.dumps(PINS,separators=(',',':')))+')','BUNDLE_ROOT':'Path('+repr(str(ORDINARY))+')'})
  assert history in fresh and fresh.count('def historical_recovery():')==1
 if path.name=='business247_binding.py':
  module=ast.parse(fresh);mapping=next(ast.literal_eval(n.value) for n in module.body if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id=='REVIEWED_PRODUCT_SOURCES')
  local='src/org/trillionnium/hepta/local/'
  mapping.update({local+'MainActivity.java':'bbc24535a8151abaf58cccc415706c80865baff7d55e33c00ebf18b9e2cdefd6',
   local+'GeneralAppSession.java':'92fb1cdb8f63c791f154a4b81005363433867244989b16c6fe54f7398261c2ee',
   local+'GeneralAppObservation.java':'0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd',
   local+'GeneralAppActionHistory.java':'4d493445ad883e74745d5003fbd7e7978775c3065943997039fa46bd6ecd5f1c',
   local+'GeneralAppCalculatorKeys.java':'d163324b0ee9a5245cf02437e71a614e54e64fbdc4b7f437e3e67d6798445cd1'})
  assert len(mapping)==11
  fresh=assignments(fresh,{'REVIEWED_PRODUCT_SOURCES':repr(mapping)})
 ast.parse(fresh);saved=publish(ROOT/'source'/name,fresh.encode())
 source_changes.append(dict(approved_input=ref(path),current=saved,only_version_parameters=(fresh==versions(source))))
assert len(list((ROOT/'source').glob('*.py')))==17
manifest=dict(schema='hepta249.business.sources.v1',sources={p.name:{k:v for k,v in ref(p).items() if k!='path'} for p in sorted((ROOT/'source').glob('*.py'))})
manifest_ref=publish(ROOT/'SOURCE-MANIFEST.json',encoded(manifest))
sys.path.insert(0,str(ROOT/'source'));b=importlib.import_module('business249_binding');context=b.c.verified_context()
assert context['current_product_version']==249 and context['historical_recovery_version']==247
assert context['completion']['original_business_passed'] is False
assert context['signed']['source_manifest']['sha256']=='22635c2fe28588487c176d1e2f262b025459e28f5fdaffe9d434812e263d0943'
profile='lfm3-1.7b-qad-q4_0'
specs=[('NOTALLY',b.notally.CASE,'notally','2817368e0006'),('CALCULATOR',b.calculator.CASE,'calculator',None),
       ('CTRIP',b.cases.CTRIP,'ctrip',None),('SHOPPING',b.cases.SHOPPING,'shopping',None)]
plans=[];plan_values={};host_checks=[]
for label,case,short,note in specs:
 value=b.prepare(Path(PINS['bundle']['path']),PINS['bundle']['sha256'],Path(PINS['installation']['path']),PINS['installation']['sha256'],
  Path(PINS['completion']['path']),PINS['completion']['sha256'],case,profile,'business249-2817368e-'+short+'-lfm3-r1',note)
 row=publish(ROOT/(label+'-PLAN.json'),encoded(value));plans.append(row);plan_values[label]=value
 b.load_context(Path(row['path']),row['sha256'],False)
common=plan_values['CALCULATOR']
pin_data={key:(common[key]['path'],common[key]['bytes'],common[key]['sha256']) for key in
 ('source_manifest','ordinary_bundle','installed_result','recovery_completion','controller_driver','helper_dex')}
wrappers=[];wrapper_load_bound_plan_checks=[]
for label,case,short,note in specs:
 origin=OLD/(short+'247_batch.py');before=origin.read_text();normal=versions(before)
 fresh=assignments(sources17(normal),{'ROOT':'Path('+repr(str(ROOT))+')','PIN_DATA':repr(pin_data)})
 assert functional(ast.parse(sources17(normal)),('ROOT','PIN_DATA'))==functional(ast.parse(fresh),('ROOT','PIN_DATA'))
 p=ROOT/(short+'249_batch.py');wrappers.append(publish(p,fresh.encode()))
 plan_ref=next(row for row in plans if row['path'].endswith(label+'-PLAN.json'))
 wrapper_load_bound_plan_checks.append(check_wrapper_load_bound_plan(p,plan_ref))
 proc=subprocess.run([sys.executable,str(ROOT/'source/business249.py'),'host-check','--plan',plan_ref['path'],
  '--plan-sha256',plan_ref['sha256']],capture_output=True,timeout=90)
 log=ROOT/(label+'-HOST-CHECK.json');publish(log,proc.stdout)
 if proc.returncode:
  publish(ROOT/(label+'-HOST-CHECK.stderr'),proc.stderr);raise RuntimeError(proc.stderr.decode(errors='replace'))
 result=json.loads(proc.stdout);assert result['passed'] and result['phone_operations']==0 and result['model_executions']==0
 host_checks.append(ref(log))
smoke_dir=ROOT/'smoke-plans';smoke_dir.mkdir();smokes=[]
assert len(b.SMOKE_TARGETS)==54
for number,package in enumerate(sorted(b.SMOKE_TARGETS),1):
 value=b.prepare(Path(PINS['bundle']['path']),PINS['bundle']['sha256'],Path(PINS['installation']['path']),PINS['installation']['sha256'],
  Path(PINS['completion']['path']),PINS['completion']['sha256'],b.cases.SMOKE,profile,'smoke249-explicit-2817368e-%02d-r1'%number,package=package)
 assert b.cases.smoke_instruction(package).startswith('请使用 '+package+'，只读取当前页面可见的导航栏目名称。只允许打开、等待、结束。')
 row=publish(smoke_dir/('%02d-'%number+package+'.json'),encoded(value));b.load_context(Path(row['path']),row['sha256'],False)
 smokes.append(dict(index=number,package=package,status='NOT_RUN',plan=row,
  explicit_app_instruction_prefix=True,provision_is_not_current_catalogue_admission=True,
  shared_hardware_requires_current_operator_preflight=True))
normal=versions((OLD/'smoke247_batch.py').read_text())
fresh=assignments(sources17(normal),{'ROOT':'Path('+repr(str(ROOT))+')','PIN_DATA':repr(pin_data)})
assert functional(ast.parse(sources17(normal)),('ROOT','PIN_DATA'))==functional(ast.parse(fresh),('ROOT','PIN_DATA'))
wrappers.append(publish(ROOT/'smoke249_batch.py',fresh.encode()))
for row in smokes:wrapper_load_bound_plan_checks.append(check_wrapper_load_bound_plan(ROOT/'smoke249_batch.py',row['plan']))
assert len(wrapper_load_bound_plan_checks)==58
smoke_index=publish(ROOT/'SMOKE-INDEX.json',encoded(dict(schema='hepta249.background-app-smoke-plans.v1',cases=smokes,count=54,
 settings_normal_intent_supported=False,phone_operations=0,model_executions=0,all_statuses_are_not_run=True,automatic_dispatch_started=False)))
out=dict(schema='hepta249.business-publication.v1',passed=True,input_pins=PINS,source_manifest=manifest_ref,
 source_changes=source_changes,approved17_source_pins=ref(PREP/'SOURCE-PINS-ANDROID-r2.json'),history_check=history_ref,
 plans=plans,wrappers=wrappers,smoke_index=smoke_index,host_checks=host_checks,wrapper_load_bound_plan_checks=wrapper_load_bound_plan_checks,
 phone_operations=0,model_executions=0,installed_product_version=249,historical_recovery_version=247,
 recovery_after249_install_claimed=False,previous_business_failure_preserved=True,notes_unique_code='2817368e0006',
 old_notes_replayed=False,actual_source_manifest=context['signed']['source_manifest'],ordinary_fresh_admission_unchanged=True,
 actual_saved247_completion_schema_unchanged=True,mobi_native_consumer_closure_included=True,
 exact_calculator_chinese_key_oracle_preserved=True,all54_smoke_prefixes_explicit=True,
 default_model_changed=False,phone_model_bundle_imported=False,publisher=ref(Path(__file__).resolve()))
saved=publish(ROOT/'RESULT.json',encoded(out))
print(json.dumps(dict(passed=True,result=saved,source_manifest=manifest_ref,plans=plans,wrappers=wrappers,smoke_index=smoke_index,history_check=history_ref),ensure_ascii=False))
