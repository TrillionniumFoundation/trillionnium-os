import argparse, copy, hashlib, importlib.util, json, pathlib, sys, types

ap=argparse.ArgumentParser();ap.add_argument('--root',required=True,type=pathlib.Path)
ap.add_argument('--output',required=True,type=pathlib.Path);a=ap.parse_args()
old=pathlib.Path('/home/qq/hepta-2817368e-business245-r1/source')
sys.path.insert(0,str(old))
import business_evidence228 as e
def load(name,path):
 spec=importlib.util.spec_from_file_location(name,path);mod=importlib.util.module_from_spec(spec);sys.modules[name]=mod;spec.loader.exec_module(mod);return mod
r=load('routing228',a.root/'consumer/routing228.py')
# The candidate monitor's unbound product-publisher module is deliberately not
# supplied. Any execution/admission attempt fails; only pure saved-input reads
# and joins below are exercised.
binding_module=types.ModuleType('business246_binding')
def forbidden(*args,**kwargs):raise AssertionError('HOST regression cannot load a phone driver or execute a plan')
binding_module.load_context=forbidden;binding_module.parent_context=forbidden
sys.modules['business246_binding']=binding_module
m=load('general_monitor246',a.root/'consumer/general_monitor246.py')
case_root=pathlib.Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-notally-lfm3-r1/entry-1797354995835793409-general-export')
calc_root=pathlib.Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-calculator-lfm3-r1/entry-1797354788542234297-general-export')
def raw(n):return (case_root/n).read_bytes()
def enc(v):return json.dumps(v,ensure_ascii=False,separators=(',',':')).encode()
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
offer_raw=raw('original-001-OFFER.json');off=json.loads(offer_raw)
actual_route=json.loads(raw('original-003-RESULT.json'))
actual_business=json.loads(raw('original-007-RESULT.json'))
actual_owner=json.loads(raw('original-020-task-owner.json'))
actual_journal=raw('original-016-final-journal.json')
actual_monitor=json.loads(raw('MONITOR-STATE-AFTER.json'))
b=dict(actual_monitor)
b.update(instruction=off['owner'],instruction_sha256=off['owner_sha256'],runtime_sha256=off['runtime_config_sha256'],
         expected_profile='lfm3-1.7b-qad-q4_0',compute='npu',target_package='com.philkes.notallyx')
off=r.offer(offer_raw,b);chosen=r.explicit_candidate(off);wire=actual_route['application_selection']['selection_wire']
target=r.installation(off,None,chosen,wire);b.update(selection_wire=wire,target=target)
explicit=dict(schema=r.EXPLICIT_SCHEMA,task_id=off['task_id'],owner_sha256=off['owner_sha256'],
 selection_id=off['selection_id'],catalogue_sha256=off['catalogue_sha256'],candidate_id=chosen['candidate_id'],
 selection_wire=wire,target_sha256=target['sha256'],selected_user=10,selection_source='deterministic_explicit_target',
 matching_rule=r.EXPLICIT_RULE,matching_candidate_count=1,model_or_screen_selected_target=False,
 manual_preference_changed=False,personal_or_physical_fallback=False,external_model_used=False,grants_action_authority=False)
explicit_raw=enc(explicit)
route=copy.deepcopy(actual_route);route.update(routing_model_request_issued=False,model_response=None,application_selection=explicit)
business=copy.deepcopy(actual_business);business.update(routing_model_requests=0,application_selection=explicit)
owner=copy.deepcopy(actual_owner);owner['application_selection']=explicit
cases=[];assertions=0
def check(value,message):
 global assertions
 assertions+=1
 if not value:raise AssertionError(message)
def test(name,work):
 cases.append(name)
 try:work()
 except BaseException as ex:raise AssertionError(name+': '+str(ex)) from ex
def refuse(work):
 try:work()
 except (ValueError,KeyError,TypeError):check(True,'refused');return
 raise AssertionError('expected rejection')
def record(v):return r.explicit_record(off,enc(v),b)
def terminal(rv=route,bv=business,ov=owner,ex=explicit,exraw=explicit_raw,proposal=None,modelraw=None):
 return r.terminal(enc(rv),off,proposal,b,bv,ov,modelraw,chosen,ex,exraw)

test('saved245_notally_installation_explicit_fixture',lambda:check(record(explicit)==(explicit,chosen),'exact real owner/catalogue/wire'))
def calc():
 o=json.loads((calc_root/'original-001-OFFER.json').read_bytes())
 cb=dict(b,instruction=o['owner'],instruction_sha256=o['owner_sha256'])
 check(r.explicit_candidate(r.offer((calc_root/'original-001-OFFER.json').read_bytes(),cb))['candidate_id']=='a047','saved Calc exact prefix')
test('saved245_calculator_unique_prefix',calc)
test('synthetic_explicit_terminal_joins_same_business_owner',lambda:check(terminal()==route,'strict zero-router terminal'))
for key,value in [('schema','hepta.general-app-model-selection.v1'),('candidate_id','a047'),('owner_sha256','0'*64),
                  ('catalogue_sha256','0'*64),('target_sha256','0'*64),('selection_source','local_model_catalogue_proposal'),
                  ('matching_rule','fuzzy'),('matching_candidate_count',2),('matching_candidate_count',True),
                  ('selected_user',0),('model_or_screen_selected_target',True),('grants_action_authority',True),
                  ('grants_action_authority',0),('manual_preference_changed',0),('external_model_used',0)]:
 test('record_reject_'+key+'_'+str(value),lambda k=key,v=value:refuse(lambda:record(dict(explicit,**{k:v}))))
test('extra_model_run_id_is_not_a_model_receipt',lambda:refuse(lambda:record(dict(explicit,model_run_id='1'*32))))
test('original245_model_not_relabelled_as246_explicit',lambda:refuse(lambda:r.model_record(off,raw('original-002-MODEL.json'),b)))
for field in ['uid','version_code','component','catalogue_identity_sha256']:
 def mutated(field=field):
  f=copy.deepcopy(off);row=next(x for x in f['candidates'] if x['candidate_id']==chosen['candidate_id'])
  row[field]=row[field]+1 if type(row[field]) is int else ('0'*64 if field.endswith('sha256') else row[field]+'Changed')
  refuse(lambda:r.explicit_record(f,explicit_raw,b))
 test('installation_binding_reject_'+field,mutated)
def duplicate(same_package):
 f=copy.deepcopy(off);row=copy.deepcopy(chosen);row['candidate_id']='a052';row['component']+='Other'
 if not same_package:row['package']='com.synthetic.other'
 f['candidates'].append(row);check(r.explicit_candidate(f) is None,'not first-match')
 refuse(lambda:r.explicit_record(f,explicit_raw,b))
test('same_label_multiple_packages',lambda:duplicate(False))
test('same_package_multiple_components',lambda:duplicate(True))
def nonprefix():
 f=copy.deepcopy(off);f['owner']='写备忘录，正文为“打开计算器应用”。';f['candidates']=[copy.deepcopy(chosen)]
 check(r.explicit_candidate(f) is None,'single catalogue row does not choose App')
 refuse(lambda:r.explicit_record(f,explicit_raw,b))
test('one_candidate_without_original_explicit_clause',nonprefix)
test('routing_request_cannot_be_fabricated',lambda:refuse(lambda:terminal(rv=dict(route,routing_model_request_issued=True))))
test('explicit_requires_original_record',lambda:refuse(lambda:terminal(exraw=None)))
test('explicit_cannot_be_only_terminal_claim',lambda:refuse(lambda:terminal(ex=None,exraw=None)))
test('model_and_explicit_mixed_origins',lambda:refuse(lambda:terminal(proposal={'model_run_id':'1'*32},modelraw=b'{}')))
test('business_router_count_must_be_zero',lambda:refuse(lambda:terminal(bv=dict(business,routing_model_requests=1))))
test('business_router_boolean_not_integer',lambda:refuse(lambda:terminal(bv=dict(business,routing_model_requests=False))))
test('owner_record_cannot_change_provenance',lambda:refuse(lambda:terminal(ov=dict(owner,application_selection=actual_owner['application_selection']))))
def failed_resource():
 v=copy.deepcopy(route);v.update(app_resource_created=False,error='synthetic creation refusal')
 check(r.terminal(enc(v),off,None,b,chosen=chosen,explicit=explicit,explicit_raw=explicit_raw)==v,'same explicit record before resource failure')
test('pre_resource_failure_keeps_explicit_source',failed_resource)

proof=r.explicit_proof(off,explicit_raw,b)
qualified=dict(routing_explicit_selection=proof,routing_native_request=None,routing_model_original=None,
 routing_explicit_original=dict(path='/synthetic/EXPLICIT.json',bytes=len(explicit_raw),sha256=e.sha(explicit_raw)),
 routing_model_request_count=0,routing_terminal_bound=True,model_rounds=1,
 native_software_request_binding_verified=True,native_output_text_binding_verified=True)
test('independent_explicit_proof_requires_actual_app_model_round',lambda:check(r.requires_routing(qualified),'source predicate'))
for key,value in [('routing_native_request',{}),('routing_model_request_count',1),('routing_model_request_count',False),
                  ('routing_terminal_bound',False),('model_rounds',0),('model_rounds',True),
                  ('native_software_request_binding_verified',False),('native_output_text_binding_verified',False),
                  ('routing_model_original',{'sha256':'0'*64})]:
 test('predicate_reject_'+key+'_'+str(value),lambda k=key,v=value:check(not r.requires_routing(dict(qualified,**{k:v})),'cannot count missing/fake native inference'))
test('predicate_original_hash_binding',lambda:check(not r.requires_routing(dict(qualified,routing_explicit_original={'sha256':'0'*64})),'exact explicit original hash'))
def nonexplicit_model():
 f=copy.deepcopy(off);f['owner']='新建一条本地测试笔记并保存。';f['owner_sha256']=e.sha(f['owner'].encode())
 mb=dict(b,instruction=f['owner'],instruction_sha256=f['owner_sha256'])
 value,reply,row=r.model(f,raw('original-002-MODEL.json'),mb)
 check(row['candidate_id']=='a008' and reply['status']=='selected','model route keeps original strict protocol')
 check(value['model_run_id']==json.loads(raw('original-002-MODEL.json'))['model_run_id'],'model run preserved in synthetic nonprefix fixture')
test('nonexplicit_model_path_protocol_preserved',nonexplicit_model)

class Reader:
 def __init__(self,record_bytes=explicit_raw,model_bytes=None):self.reads=[];self.task=None;self.record=record_bytes;self.model=model_bytes
 def directory(self,path):check(path==r.ROOT,'read-only routing namespace');return [off['task_id']]
 def private(self,path,**kwargs):
  name=path.rsplit('/',1)[-1]
  value={'OFFER.json':offer_raw,'MODEL.json':self.model,'EXPLICIT.json':self.record,'RESULT.json':enc(route)}[name]
  if value is not None:self.reads.append(dict(host_file={'path':'/synthetic/'+name,'bytes':len(value),'sha256':e.sha(value)}))
  return value
def fresh():
 monitor=copy.deepcopy(b)
 for k in list(monitor):
  if k.startswith('routing_'):monitor.pop(k)
 monitor.update(routing_directories_before=[],target=None,selection_wire=None)
 return monitor
def polling():
 monitor=fresh();reader=Reader();offered,proposal,candidate=m.read_routing(reader,monitor)
 check(proposal is None and candidate==chosen and monitor['routing_reply_status']=='explicit_target','explicit is never a model result')
 lease,fixed=m.bind_journal(actual_journal,monitor)
 check(monitor['selection_wire']==wire and monitor['target']==target and lease['task_id']==off['task_id'],'real saved journal installation binding')
 m.read_routing(reader,monitor);check(monitor['routing_explicit_sha256']==e.sha(explicit_raw),'stable repeat read only')
 reader.record=None;refuse(lambda:m.read_routing(reader,monitor))
test('monitor_explicit_to_saved_journal_no_phone_call',polling)
test('monitor_rejects_mixed_model_and_explicit_originals',lambda:refuse(lambda:m.read_routing(Reader(model_bytes=raw('original-002-MODEL.json')),fresh())))
def changed_record():
 monitor=fresh();reader=Reader();m.read_routing(reader,monitor);reader.record=explicit_raw+b' '
 refuse(lambda:m.read_routing(reader,monitor))
test('monitor_rejects_changed_exact_explicit_bytes',changed_record)
test('only_exact_new_private_leaf_allowed',lambda:check(m.allowed_private(r.ROOT+'/'+off['task_id']+'/EXPLICIT.json',off['task_id'],[])
    and not m.allowed_private(r.ROOT+'/'+off['task_id']+'/EXPLICIT.json/other',off['task_id'],[])
    and not m.allowed_private(r.ROOT+'/'+'0'*32+'/EXPLICIT.json',off['task_id'],[]),'no new general file access'))
result=dict(schema='hepta246.explicit-target-consumer-host-regression.v1',passed=True,cases=len(cases),assertions=assertions,names=cases,
 phone_operations=0,model_executions=0,explicit_records_and_route_transitions_synthetic=True,
 saved245_actual_inputs=[ref(case_root/n) for n in ['original-001-OFFER.json','original-002-MODEL.json','original-003-RESULT.json',
   'original-007-RESULT.json','original-016-final-journal.json','original-020-task-owner.json','MONITOR-STATE-AFTER.json']],
 actual245_failure_results_unchanged=True,phone_or_business_success_claimed=False)
a.output.write_text(json.dumps(result,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=True,cases=len(cases),assertions=assertions,result=ref(a.output))))
