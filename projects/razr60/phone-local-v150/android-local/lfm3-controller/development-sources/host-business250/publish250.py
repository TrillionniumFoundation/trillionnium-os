#!/usr/bin/env python3
"""Bind installed250 to saved249 evidence; publish HOST-only test entrypoints."""
import ast,hashlib,importlib,importlib.util,json,re,subprocess,sys
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path('/home/qq/hepta-2817368e-business250-r1')
OLD=Path('/home/qq/hepta-2817368e-business249-r1')
REPAIR=Path('/home/qq/hepta-2817368e-business249-wrappers-r2')
ORDINARY=Path('/home/qq/hepta-2817368e-ordinary250-r1')
HISTORY=Path('/home/qq/hepta-2817368e-latest249-history-root.py')
INPUTS={
 'bundle':(str(ORDINARY/'BINDING.json'),3522,'0b55c338db4db49f9ea7d127f58065dcb7a6b28e26c0bbdfbd4122fc1a313255'),
 'installation':('/home/qq/hepta-2817368e-install250-v1/RESULT.json',1588,'5d459cdbb40d55a9571f39bb3231ba0e298fabbcebe48610e149a79ac410990b'),
 'installed_observation':('/home/qq/hepta-2817368e-install250-v1/INSTALLED-CURRENT.json',375,'8391e8412dbfbccd20b9897d171b5d2e0530afaf5f6258db55f6efd4aa104b74'),
 'completion':('/home/qq/hepta-2817368e-calculator249-recovery-completion-v1/COMPLETION.json',12025,'57faa7567254f8e443cdefe5cb4a284d97f2890c213a3e4d0a3d380353d95723')}
PINS={k:dict(path=p,bytes=n,sha256=s) for k,(p,n,s) in INPUTS.items()}
def ref(path):
 p=Path(path);a=p.stat();raw=p.read_bytes();b=p.stat()
 assert (a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns)
 return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def publish(path,raw):
 with path.open('xb') as stream:stream.write(raw)
 return ref(path)
def once(source,before,after):
 assert source.count(before)==1,(before,source.count(before));return source.replace(before,after,1)
def versions(source):
 for prefix in ('hepta','business','controller','general_monitor','ctrip','ordinary','signed','actual','INSTALL','Installed','installed','install','after','calculator','notally','shopping','unbound','recovery_after','smoke'):
  source=source.replace(prefix+'249',prefix+'250')
 source=source.replace('0.249.0','0.250.0')
 return re.sub(r'(?<![A-Za-z0-9])249(?![A-Za-z0-9])','250',source)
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
def check_wrapper(wrapper,plan_ref):
 spec=importlib.util.spec_from_file_location('host_wrapper_check_'+wrapper.stem,wrapper)
 module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
 assert ref(plan_ref['path'])==plan_ref
 result=module.load_bound_plan(Path(plan_ref['path']),plan_ref['sha256'])
 assert result==json.loads(Path(plan_ref['path']).read_bytes())
 return dict(wrapper=ref(wrapper),plan=plan_ref,passed=True,entry='load_bound_plan',phone_operations=0,model_executions=0)

for row in PINS.values():assert ref(row['path'])==row
assert ref(OLD/'RESULT.json')['sha256']=='b1d0550d8a8a8a4139e4d72685ff55e26af7881e62ae9c50afa8b57328985bc2'
assert ref(REPAIR/'RESULT.json')['sha256']=='bd537dc596b7641258fec072d5eebd0c8c54af3bd37120f87bde92f721d4df5c'
old=json.loads((OLD/'RESULT.json').read_bytes());repair=json.loads((REPAIR/'RESULT.json').read_bytes())
assert repair['passed'] and repair['checked_plan_count']==58 and repair['canonical_helpers_executed']
assert ref(old['source_manifest']['path'])==old['source_manifest']==repair['source_manifest']
manifest=json.loads(Path(old['source_manifest']['path']).read_bytes());assert len(manifest['sources'])==17
frozen=[ref(OLD/'RESULT.json'),old['source_manifest'],ref(REPAIR/'RESULT.json')]
for name,pin in manifest['sources'].items():
 actual=ref(OLD/'source'/name);assert {k:v for k,v in actual.items() if k!='path'}==pin;frozen.append(actual)
for change in repair['wrappers']:
 assert change['exact_two_literal_changes_only'] is True
 for row in (change['original'],change['current']):
  assert ref(row['path'])==row;frozen.append(row)
for row in old['plans']+[old['smoke_index']]:assert ref(row['path'])==row;frozen.append(row)
assert ref(HISTORY)==dict(path=str(HISTORY),bytes=7545,sha256='0dda5bb0ca937b8d8ecbcb76ec2f9bd28541419c99b4c38dfac1b40501cffd42')
history=HISTORY.read_text();assert history.startswith('_RECOVERY249 = None\n')
old_controller=(OLD/'source/controller249_contract.py').read_text()
header=old_controller[:old_controller.index('_RECOVERY247=None')]
tail=old_controller[old_controller.index('_VERIFIED=None'):]
probe=assignments(header,{'PINS':repr(PINS)})+history
namespace={'__name__':'hepta250_saved_history_probe','__file__':str(HISTORY)}
exec(compile(probe,str(HISTORY),'exec'),namespace)
historical=namespace['historical_recovery']()
assert historical['completion']['schema']=='hepta.calculator249.final-recovery-completion.v1'
assert historical['installed']['version_code']==249 and not historical['completion']['original_business_passed']
assert historical['phone_operations']==0 and historical['model_executions']==0 and not historical['fresh_phone_readiness_claimed']
prepared={};source_changes=[]
for name in sorted(manifest['sources']):
 path=OLD/'source'/name;source=path.read_text();fresh=versions(source)
 if name=='controller249_contract.py':
  fresh_header=versions(header).replace('preserved real247 recovery history','preserved real249 recovery history')
  fresh_tail=versions(tail)
  fresh_tail=once(fresh_tail,'historical_recovery_version=247,current_product_version=250','historical_recovery_version=249,current_product_version=250')
  fresh_tail=fresh_tail.replace('saved247 recovery','saved249 recovery').replace('historical247','historical249')
  fresh=fresh_header+history+'\n'+fresh_tail
  fresh=assignments(fresh,{'PINS':'json.loads('+repr(json.dumps(PINS,separators=(',',':')))+')','BUNDLE_ROOT':'Path('+repr(str(ORDINARY))+')'})
  assert fresh.count('def historical_recovery():')==1 and history in fresh
 if name=='business249_binding.py':
  tree=ast.parse(fresh);mapping=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id=='REVIEWED_PRODUCT_SOURCES')
  assert len(mapping)==11
  local='src/org/trillionnium/hepta/local/'
  mapping[local+'GeneralAppObservation.java']='3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45'
  mapping[local+'GeneralAppResource.java']='2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2'
  assert len(mapping)==12
  fresh=assignments(fresh,{'REVIEWED_PRODUCT_SOURCES':repr(mapping)})
  assert functional(tree,('REVIEWED_PRODUCT_SOURCES',))==functional(ast.parse(fresh),('REVIEWED_PRODUCT_SOURCES',))
 ast.parse(fresh);prepared[versions(name)]=fresh
 source_changes.append(dict(approved_input=ref(path),output_name=versions(name),only_version_parameters=fresh==versions(source)))
assert len(prepared)==17 and not ROOT.exists();(ROOT/'source').mkdir(parents=True)
for row in source_changes:row['current']=publish(ROOT/'source'/row.pop('output_name'),prepared[versions(Path(row['approved_input']['path']).name)].encode())
history_ref=publish(ROOT/'HISTORY-CHECK.json',encoded(dict(schema='hepta250.saved249-history-host-check.v1',passed=True,
 completion=PINS['completion'],helper=ref(HISTORY),prior_controller=namespace['_PREVIOUS249_CONTROLLER'],
 original_source_evidence_count=28,original_business_passed=False,installed_historical_version=249,
 new_product_installation_claimed=False,fresh_phone_readiness_claimed=False,phone_operations=0,model_executions=0,original_claim_replayed=False)))
manifest_ref=publish(ROOT/'SOURCE-MANIFEST.json',encoded(dict(schema='hepta250.business.sources.v1',sources={p.name:{k:v for k,v in ref(p).items() if k!='path'} for p in sorted((ROOT/'source').glob('*.py'))})))
sys.path.insert(0,str(ROOT/'source'));b=importlib.import_module('business250_binding');context=b.c.verified_context()
assert context['current_product_version']==250 and context['historical_recovery_version']==249
assert context['signed']['source_manifest']['sha256']=='a3f7556171061b7fac88983142a72d46045fb40b6c6ee0da2937de6c1a06076c'
profile='lfm3-1.7b-qad-q4_0'
specs=[('NOTALLY',b.notally.CASE,'notally','2817368e0006'),('CALCULATOR',b.calculator.CASE,'calculator',None),('CTRIP',b.cases.CTRIP,'ctrip',None),('SHOPPING',b.cases.SHOPPING,'shopping',None)]
plans=[];plan_values={};host_checks=[];wrappers=[];wrapper_checks=[]
for label,case,short,note in specs:
 value=b.prepare(Path(PINS['bundle']['path']),PINS['bundle']['sha256'],Path(PINS['installation']['path']),PINS['installation']['sha256'],Path(PINS['completion']['path']),PINS['completion']['sha256'],case,profile,'business250-2817368e-'+short+'-lfm3-r1',note)
 row=publish(ROOT/(label+'-PLAN.json'),encoded(value));plans.append(row);plan_values[label]=value
 b.load_context(Path(row['path']),row['sha256'],False)
common=plan_values['CALCULATOR'];pin_data={k:(common[k]['path'],common[k]['bytes'],common[k]['sha256']) for k in ('source_manifest','ordinary_bundle','installed_result','recovery_completion','controller_driver','helper_dex')}
for label,case,short,note in specs:
 origin=REPAIR/(short+'249_batch.py');normal=versions(origin.read_text())
 assert normal.count("len(manifest['sources']) == 17")==1 and 'exact 16-source manifest required' not in normal
 fresh=assignments(normal,{'ROOT':'Path('+repr(str(ROOT))+')','PIN_DATA':repr(pin_data)})
 assert functional(ast.parse(normal),('ROOT','PIN_DATA'))==functional(ast.parse(fresh),('ROOT','PIN_DATA'))
 p=ROOT/(short+'250_batch.py');wrappers.append(publish(p,fresh.encode()))
 row=next(x for x in plans if x['path'].endswith(label+'-PLAN.json'));wrapper_checks.append(check_wrapper(p,row))
 proc=subprocess.run([sys.executable,str(ROOT/'source/business250.py'),'host-check','--plan',row['path'],'--plan-sha256',row['sha256']],capture_output=True,timeout=90)
 log=ROOT/(label+'-HOST-CHECK.json');publish(log,proc.stdout)
 if proc.returncode:publish(ROOT/(label+'-HOST-CHECK.stderr'),proc.stderr);raise RuntimeError(proc.stderr.decode(errors='replace'))
 result=json.loads(proc.stdout);assert result['passed'] and result['phone_operations']==0 and result['model_executions']==0;host_checks.append(ref(log))
smoke_dir=ROOT/'smoke-plans';smoke_dir.mkdir();smokes=[];assert len(b.SMOKE_TARGETS)==54
for number,package in enumerate(sorted(b.SMOKE_TARGETS),1):
 value=b.prepare(Path(PINS['bundle']['path']),PINS['bundle']['sha256'],Path(PINS['installation']['path']),PINS['installation']['sha256'],Path(PINS['completion']['path']),PINS['completion']['sha256'],b.cases.SMOKE,profile,'smoke250-explicit-2817368e-%02d-r1'%number,package=package)
 assert b.cases.smoke_instruction(package).startswith('请使用 '+package+'，只读取当前页面可见的导航栏目名称。只允许打开、等待、结束。')
 row=publish(smoke_dir/('%02d-'%number+package+'.json'),encoded(value));b.load_context(Path(row['path']),row['sha256'],False)
 smokes.append(dict(index=number,package=package,status='NOT_RUN',plan=row,explicit_app_instruction_prefix=True,provision_is_not_current_catalogue_admission=True,shared_hardware_requires_current_operator_preflight=True))
normal=versions((REPAIR/'smoke249_batch.py').read_text());assert normal.count("len(manifest['sources']) == 17")==1
fresh=assignments(normal,{'ROOT':'Path('+repr(str(ROOT))+')','PIN_DATA':repr(pin_data)})
assert functional(ast.parse(normal),('ROOT','PIN_DATA'))==functional(ast.parse(fresh),('ROOT','PIN_DATA'))
wrappers.append(publish(ROOT/'smoke250_batch.py',fresh.encode()))
for row in smokes:wrapper_checks.append(check_wrapper(ROOT/'smoke250_batch.py',row['plan']))
assert len(wrapper_checks)==58 and all(ref(x['path'])==x for x in frozen)
smoke_index=publish(ROOT/'SMOKE-INDEX.json',encoded(dict(schema='hepta250.background-app-smoke-plans.v1',cases=smokes,count=54,settings_normal_intent_supported=False,phone_operations=0,model_executions=0,all_statuses_are_not_run=True,automatic_dispatch_started=False)))
out=dict(schema='hepta250.business-publication.v1',passed=True,input_pins=PINS,source_manifest=manifest_ref,source_changes=source_changes,
 previous_publication=ref(OLD/'RESULT.json'),previous_wrapper_revision=ref(REPAIR/'RESULT.json'),frozen_previous_files_unchanged=frozen,
 history_check=history_ref,plans=plans,wrappers=wrappers,smoke_index=smoke_index,host_checks=host_checks,wrapper_load_bound_plan_checks=wrapper_checks,
 phone_operations=0,model_executions=0,installed_product_version=250,historical_recovery_version=249,recovery_after250_install_claimed=False,
 previous_business_failure_preserved=True,notes_unique_code='2817368e0006',old_notes_replayed=False,actual_source_manifest=context['signed']['source_manifest'],
 ordinary_fresh_admission_unchanged=True,actual_saved249_completion_schema_unchanged=True,mobi_native_consumer_closure_included=True,
 exact_calculator_chinese_key_oracle_preserved=True,all54_smoke_prefixes_explicit=True,default_model_changed=False,phone_model_bundle_imported=False,
 publisher=ref(Path(__file__).resolve()))
result=publish(ROOT/'RESULT.json',encoded(out))
print(json.dumps(dict(passed=True,result=result,source_manifest=manifest_ref,plans=plans,wrappers=wrappers,smoke_index=smoke_index,history_check=history_ref),ensure_ascii=False))
