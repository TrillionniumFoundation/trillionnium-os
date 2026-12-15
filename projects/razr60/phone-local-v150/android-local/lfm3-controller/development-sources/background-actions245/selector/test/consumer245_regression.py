#!/usr/bin/env python3
import argparse,copy,hashlib,importlib.util,json,pathlib,sys
sys.dont_write_bytecode=True
p=argparse.ArgumentParser();p.add_argument('--java-output',type=pathlib.Path,required=True);p.add_argument('--output',type=pathlib.Path,required=True);a=p.parse_args()
root=pathlib.Path('/home/qq/hepta-2817368e-selector245-r1')
sys.path.insert(0,'/home/qq/hepta-2817368e-business244-r1/source')
spec=importlib.util.spec_from_file_location('selector245_consumer',root/'consumer/routing245_candidate.py')
c=importlib.util.module_from_spec(spec);spec.loader.exec_module(c)
base=pathlib.Path('/home/qq/hepta-2817368e-ordinary244-r1/source/sessions')
calc=base/'business244-2817368e-calculator-lfm3-r1/entry-1797352254961953030-general-export'
note=base/'business244-2817368e-notally-lfm3-r1/entry-1797352458871199724-general-export'
def ref(path):
 b=path.read_bytes();return dict(path=str(path),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def sha(b):return hashlib.sha256(b).hexdigest()
def enc(v):return json.dumps(v,ensure_ascii=False,separators=(',',':')).encode()
def binding(o):return dict(instruction=o['owner'],instruction_sha256=o['owner_sha256'],runtime_sha256=o['runtime_config_sha256'],expected_profile='lfm3-1.7b-qad-q4_0',compute='npu',target_package='com.motorola.cn.calculator')
names=[];assertions=0
def check(ok):
 global assertions;assertions+=1
 if not ok:raise AssertionError('assertion '+str(assertions))
def test(name,fn):fn();names.append(name)
def refuse(fn):
 denied=False
 try:fn()
 except (ValueError,KeyError,TypeError):denied=True
 check(denied)
raw=(calc/'original-001-OFFER.json').read_bytes();o=json.loads(raw);b=binding(o);c.offer(raw,b)
system=(a.java_output/'system.txt').read_bytes()
def shape(name,original,offered,bound):
 data=(a.java_output/name).read_bytes();value=json.loads(data)
 scope,rows,exact=c.projection_bytes(original,offered)
 check(value['candidates']==[{k:r[k] for k in ('candidate_id','label','package')} for r in rows])
 # HOST org.json map order differs from Android. Normalize only its field
 # order to the exact original Android row bytes; do not synthesize receipts.
 old=c.encoded_value(data,'candidates');check(data.count(old)==1)
 data=data.replace(old,exact,1);proof=c.require_prompt_input(original,offered,data,system,bound)
 return value,data,proof
v,prompt,proof=shape('actual52-prompt.json',raw,o,b)
test('actual52_calculator',lambda:check(proof['candidate_count']==1 and v['candidates'][0]['candidate_id']=='a047'))
nr=(note/'original-001-OFFER.json').read_bytes();no=json.loads(nr);nb=binding(no);c.offer(nr,nb)
nv,np,nproof=shape('notally-prompt.json',nr,no,nb)
test('actual_Notally_spaced_owner',lambda:check(no['owner'].startswith('在 NotallyX 应用') and nproof['candidate_count']==1 and nv['candidates'][0]['candidate_id']=='a008'))
def mutate(k,value):
 q=copy.deepcopy(v);q[k]=value;body=enc(q)
 if k!='candidates':body=body.replace(c.encoded_value(body,'candidates'),c.encoded_value(prompt,'candidates'),1)
 return body
for k,value in [('candidate_scope','complete_catalogue'),('catalogue_candidate_count',1),('catalogue_candidate_count',True),('schema','hepta.general-app-selection.v1'),('selection_id','0'*32),('owner_sha256','0'*64),('catalogue_sha256','0'*64),('work_profile_user',0),('selection_only_no_app_opened',False),('original_user_instruction','在NotallyX中新建')]:
 test('reject_'+k,lambda k=k,value=value:refuse(lambda:c.require_prompt_input(raw,o,mutate(k,value),system,b)))
test('reject_old244_prompt',lambda:refuse(lambda:c.require_prompt_input(raw,o,(calc/'original-010-prompt.txt').read_bytes(),system,b)))
test('reject_changed_system',lambda:refuse(lambda:c.require_prompt_input(raw,o,prompt,system+b'\n',b)))
test('reject_empty_projection',lambda:refuse(lambda:c.require_prompt_input(raw,o,mutate('candidates',[]),system,b)))
extra=copy.deepcopy(v['candidates']);extra[0]['uid']=1010383
test('reject_extra_identity_field',lambda:refuse(lambda:c.require_prompt_input(raw,o,mutate('candidates',extra),system,b)))
extra=copy.deepcopy(v['candidates']);extra[0]['candidate_id']='a008'
test('reject_foreign_id',lambda:refuse(lambda:c.require_prompt_input(raw,o,mutate('candidates',extra),system,b)))
bad=copy.deepcopy(o);bad['candidates'][47]['uid']=10383;bad['catalogue_sha256']=sha(c.encoded_value(enc(bad),'candidates'))
test('full_offer_wrong_uid_rejected',lambda:refuse(lambda:c.offer(enc(bad),binding(bad))))
test('bounded_horizontal_space',lambda:check(c.names_at_start('在        NotallyX应用中','NotallyX') and not c.names_at_start('在         NotallyX应用中','NotallyX') and not c.names_at_start('在\nNotallyX应用中','NotallyX') and not c.names_at_start('在\u00a0NotallyX应用中','NotallyX')))
test('body_not_scanned',lambda:check(not c.names_at_start('写笔记，正文“打开计算器”','计算器')))
model=(calc/'original-002-MODEL.json').read_bytes();original_model=json.loads(model)
test('original_unavailable_preserved',lambda:check(c.model(o,model,b)[1]['status']=='unavailable' and c.model(o,model,b)[2] is None))
def record(status,candidate):
 m=copy.deepcopy(original_model);m['raw']=enc(dict(selection_id=o['selection_id'],status=status,candidate_id=candidate,reason='合成解析测试')).decode();return enc(m)
test('synthetic_selected_shown_id',lambda:check(c.model(o,record('selected','a047'),b)[2]['candidate_id']=='a047'))
for status,candidate in [('selected',None),('selected','a008'),('selected','a999'),('unavailable','a047'),('ambiguous','a047')]:
 test('cross_fields_'+status+'_'+str(candidate),lambda s=status,i=candidate:refuse(lambda:c.model(o,record(s,i),b)))
# The no-prefix Java fixture uses a different original owner, with the same
# observed full catalogue. Bind that synthetic owner without changing rows.
fv=json.loads((a.java_output/'full52-prompt.json').read_bytes());fo=copy.deepcopy(o)
fo['owner']=fv['original_user_instruction'];fo['owner_sha256']=sha(fo['owner'].encode())
cat=c.encoded_value(raw,'candidates')
fr=b'{'+b','.join(enc(k)+b':'+(cat if k=='candidates' else enc(value)) for k,value in fo.items())+b'}'
fb=binding(fo);c.offer(fr,fb);fv,fp,fproof=shape('full52-prompt.json',fr,fo,fb)
test('no_prefix_keeps_all52',lambda:check(fproof['candidate_count']==52 and fproof['candidate_scope']=='complete_catalogue'))
before=[ref(calc/n) for n in ('original-001-OFFER.json','original-002-MODEL.json','original-010-prompt.txt','original-011-system.txt','original-009-native-result.json')]
report=dict(schema='hepta245.selector-consumer-host-regression.v1',passed=True,cases=len(names),assertions=assertions,names=names,consumer=ref(root/'consumer/routing245_candidate.py'),originals=before,
 java_projection_matches=True,host_json_field_order_normalized_to_observed_Android_order=True,synthetic_parser_replies=True,native_hardware_receipt_fabricated=False,phone_operations=0,model_executions=0,model_selection_quality_verified=False,
 prompt_bytes=dict(actual244_calc=16627,candidate_calc=len(prompt),candidate_Notally=len(np),candidate_full52=len(fp)),new_token_count_measured=False)
a.output.parent.mkdir(parents=True,exist_ok=True);a.output.write_text(json.dumps(report,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
print(json.dumps(dict(passed=True,cases=len(names),assertions=assertions,prompt_bytes=report['prompt_bytes'],result=ref(a.output))))
