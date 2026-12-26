"""Synthetic HOST tests of native receipt joins; no phone or model."""
import copy,hashlib,importlib.util,json,pathlib,sys
sys.dont_write_bytecode=True
root=pathlib.Path(sys.argv[1]);baseline=pathlib.Path(sys.argv[2])
def load(path,name):
 spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
new=load(root/'controller/ordinary_native_tool_receipts.py','native_candidate')
old=load(baseline,'native_baseline')
def sha(v):return hashlib.sha256(v.encode('utf-8')if isinstance(v,str)else v).hexdigest()
def wire(v):return json.dumps(v,ensure_ascii=False,separators=(',',':'))
def entry(v,plain=False):
 text=v if plain else wire(v);return {'bytes':len(text.encode()),'sha256':sha(text),'original_utf8':text,**({}if plain else {'value':copy.deepcopy(v)})}
PROFILES={'qwen3.5-4b-q4_0':('298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb',2583221408,'qwen'),'lfm3-1.7b-qad-q4_0':('43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452',1049615680,'lfm3')}
def fixture(profile,kind,mutation=None):
 modelsha,modelbytes,tag=PROFILES[profile];task='1'*32;run='2'*32;runtime='3'*32;worker='4'*32;observation='5'*32
 package='ctrip.android.view'if kind=='flight'else'com.xiaomi.shop'
 owner='在携程查询2027-01-20北京到上海的单程机票，1名成人，经济舱。查看真实航班和票价。只查询，不预订，不提交订单，不付款。'if kind=='flight'else'在小米商城搜索“Redmi Note 15”，查看当前搜索结果。只查询，不购买、不提交订单、不支付。'
 fields={'tool':'search_flights','from':'北京','to':'上海','departure_date':'2027-01-20','adults':1,'trip':'one_way','cabin':'economy'}if kind=='flight'else{'tool':'search_products','query':'Redmi Note 15'}
 raw=wire(fields);schema='hepta.native-'+('flight'if kind=='flight'else'product')+'-search-proposal.v1'
 system='Synthetic HOST-only immutable input';grammar='Synthetic HOST-only grammar';source=sha('synthetic config');owner_sha=sha(owner)
 rt={'schema':'hepta.local-runtime.v2','model_profile':profile,'compute':'npu','context_tokens':8192,'threads':4}
 state={'selection_mode':'general','start_attempted':True,'general_task_id':task,'general_pre_start_task_ids':[],
  'target_user':10,'expected_profile':profile,'expected_compute':'npu','instruction':owner,'instruction_sha256':owner_sha,
  'apk_sha256':sha('synthetic APK'),'phone_boot':'00000000-0000-0000-0000-000000000000','target_package':package,
  'start_settings':{'mode':'general','current_runtime':rt,'preferred_profile':profile,'preferred_compute':'npu','files':{'runtime':{'sha256':source}}}}
 terminal={'schema':'hepta.general-app-task-terminal.v1','task_id':task,'model_profile':profile,'external_model_used':False,'physical_input_count':0,'runtime_generation':runtime}
 owner_record={'schema':'hepta.general-app-task.v1','task_id':task,'owner':owner,'owner_sha256':owner_sha,'runtime_generation':runtime,'runtime_config_sha256':source,'model_profile':profile,'compute':'npu','external_model_allowed':False}
 m={'schema':'hepta.general-app-model-response.v1','task_id':task,'model_run_id':run,'runtime_generation':runtime,'model_profile':profile,'image_captured':False,'image_sha256':None,'external_model_used':False,
  'observation_id':observation,'grammar_sha256':sha(grammar),'prompt_sha256':owner_sha,'prompt_utf8_bytes':len(owner.encode()),'raw':raw,'grammar_schema':schema,'model_maximum_tokens':256,'qwen35_tools':None,'lfm3_tools':None,'context_observation_used_as_model_input':False}
 rootpath='/data/user/0/org.trillionnium.hepta.local/';app_path='files/runs/'+run+'/app-receipt.json'
 n={'schema':'hepta.geniex-task-request.result.v1','task_id':task,'request_id':run,'runtime':'llama_cpp','mode':'llm','model_profile':profile,'compute_requested':'npu',
  'model_sha256_verified':modelsha,'model_bytes_verified':modelbytes,'n_ctx_create':8192,'max_tokens':256,'automatic_cpu_fallback':False,'generation_complete':True,
  'raw_text_utf8':True,'raw_text_truncated':False,'raw_text_sha256':sha(raw),'raw_text_bytes':len(raw.encode()),'worker_generation':worker,'pid':24000,'request_sequence':1,'request_status':0,
  'worker_retained':True,'process_exit_observed':False,'device_resolved':'HTP0','device_warning':None,'automatic_retry':False,'n_gpu_layers_create':99,
  'input_sha256':{'prompt':owner_sha,'image':None,'grammar':sha(grammar),'system':sha(system)},
  'prompt_budget':{'method':'llama_tokenize_exact_same_input_ids','is_exact_token_count':True,'checked':True,'admitted':True,'model_contract_sha256':modelsha,'context_tokens':8192,'input_ids_passed_directly':True,
    'prompt_tokens_exact':200,'input_ids_count':200,'generation_tokens':256,'reserved_tokens':8,'total_context_tokens':464,'input_ids_sha256':sha(b'synthetic token ids')}}
 a={'schema':'hepta.local-model.task-request.v1','task_id':task,'run_id':run,'app_uid':10481,'app_pid':23000,'package_name':'org.trillionnium.hepta.local',
  'runtime_generation_id':runtime,'runtime_configuration_sha256':source,'model_profile':profile,'runtime':'llama_cpp','mode':'llm','compute_requested':'npu','context_tokens':8192,
  'fallback_allowed':False,'image_sent_to_model':False,'model_sha256_verified':modelsha,'grammar_observation_id':observation,'grammar_current_package':package,'prompt_sha256':owner_sha,
  'raw_text_sha256_read':sha(raw),'status':'request_completed','request_committed':True,'inference_completed':True,'native_result_binding_valid':True,'grammar_binding_valid':True,
  'runtime_device_selection_valid':True,'native_context_budget_valid':True,'cancel_requested':False,'timeout_observed':False,'automatic_retry':False,'device_resolved':'HTP0','error':None,
  'worker_pid':24000,'worker_generation':worker,'request_sequence':1,'raw_text_file':rootpath+'files/runs/'+run+'/raw-text.txt','native_receipt':n,'grammar_schema':schema,'grammar_sha256':sha(grammar)}
 proof={'schema':schema,'provider':'original_'+tag+'_npu_warm_task','task_id':task,'model_run_id':run,'runtime_generation':runtime,'runtime_config_sha256':source,'model_profile':profile,'compute':'npu','context_tokens':8192,
  'proposal_only':True,'grants_input_authority':False,'business_success_proven':False,'hardware_execution_independently_verified':False,'app_receipt_file':rootpath+app_path,
  'raw_text_file':a['raw_text_file'],'raw_text_sha256':sha(raw),'raw_text_bytes':len(raw.encode()),'worker_generation':worker,'worker_pid':24000,'native_receipt_embedded_in_original_app_receipt':True,
  'native_result_file_independently_read':False,'elapsed_clock_source':'android.os.SystemClock.elapsedRealtime_at_original_app_callsite','binder_callback_observed':False,
  'model_request_started_elapsed_ms':1000,'app_callback_elapsed_ms':2000,'app_receipt_validated_elapsed_ms':2001,'native_request_deadline_elapsed_ms':46000,'response_deadline_elapsed_ms':106000}
 binding={'parent_model_run_id':run,'generation':'66666666-6666-6666-6666-666666666666','target_sha256':sha('synthetic target'),'display_id':999,
  'original_work_deadline_elapsed_ms':600000,'original_work_deadline':600000,'raw_proposal_sha256':sha(raw)}
 origin={'schema':'hepta.general-search-origin-evidence.v1','provider':'original_'+tag+'_npu_search_callback','task_id':task,'owner_sha256':owner_sha,'model_run_id':run,'raw_text_sha256':sha(raw),'calendar_claimed':True,'serialized_record_grants_authority':False,'model_observed_image':False}
 ctx={'state':state,'terminal':terminal,'owner_record':owner_record,'m':m,'a':a,'n':n,'proof':proof,'binding':binding,'origin':origin}
 if mutation:mutation(ctx)
 ae=entry(a);proof.update(app_receipt_sha256=ae['sha256'],app_receipt_bytes=ae['bytes']);binding['model_receipt_sha256']=ae['sha256'];origin['model_receipt_sha256']=ae['sha256'];binding['model_origin']=origin
 m['native_search_proposal']=proof
 typed={'schema':'hepta.general-typed-search-proposal.v1','task_id':task,'generation':binding['generation'],'owner':owner,'owner_sha256':owner_sha,'target_sha256':binding['target_sha256'],'package':package,'display_id':binding['display_id'],
  'source_observation_id':observation,'model_run_id':run,'model_receipt_sha256':ae['sha256'],'generated_fields':fields,'provider':proof['provider'],'native_search_proposal':proof,'original_parameters_equal':True,
  'grants_action_authority':False,'app_query_executed':False,'business_completed':False,'model_output_executes_tools':False}
 terminal['steps']=[typed]
 plan={'original_model_output':raw,'raw_model_output':raw,'raw_model_output_sha256':sha(raw),'native_search_proposal':proof,'provider':proof['provider']}
 base='files/general-app-v1/'+task+'/'
 data={'task_id':task,'active_present':False,'active_absence_bracketed':True,'runtime':rt,'files':{
  base+'RESULT.json':entry(terminal),base+'task-owner.json':entry(owner_record),base+'model-'+run+'.json':entry(m),base+'typed-search-proposal.json':entry(typed),
  app_path:ae,'files/runs/'+run+'/prompt.txt':entry(owner,True)}}
 return (data,state,terminal,binding,plan,system,grammar)
def validate(module,kind,fixture):
 data,state,terminal,binding,plan,system,grammar=fixture
 return module.native_flight_parent(data,state,terminal,binding,plan,system)if kind=='flight'else module.native_product_parent(data,state,terminal,binding,plan,'Redmi Note 15',system,grammar)
checks=[]
def passed(label,fun):
 out=fun();checks.append({'case':label,'passed':True});return out
def rejected(label,fun):
 try:fun()
 except (ValueError,KeyError,TypeError)as e:checks.append({'case':label,'passed':True,'rejected':type(e).__name__+': '+str(e)});return
 raise AssertionError('unexpected admission '+label)
for kind in ('flight','product'):
 q=fixture('qwen3.5-4b-q4_0',kind)
 a=passed(kind+' existing Qwen baseline',lambda:validate(old,kind,q));b=passed(kind+' Qwen candidate regression',lambda:validate(new,kind,q));assert a==b
 l=fixture('lfm3-1.7b-qad-q4_0',kind)
 rejected(kind+' legacy rejects unsupported LFM3',lambda:validate(old,kind,l));passed(kind+' candidate accepts exact LFM3',lambda:validate(new,kind,l))
 for label,mut in [
  ('cross-family provider',lambda c:c['proof'].__setitem__('provider','original_qwen_npu_warm_task')),
  ('cross-family weight hash',lambda c:(c['a'].__setitem__('model_sha256_verified',PROFILES['qwen3.5-4b-q4_0'][0]),c['n'].__setitem__('model_sha256_verified',PROFILES['qwen3.5-4b-q4_0'][0]))),
  ('wrong weight size',lambda c:c['n'].__setitem__('model_bytes_verified',PROFILES['lfm3-1.7b-qad-q4_0'][1]+1)),
  ('CPU fallback',lambda c:c['n'].__setitem__('automatic_cpu_fallback',True)),
  ('wrong context',lambda c:c['n'].__setitem__('n_ctx_create',4096)),
  ('different grammar',lambda c:c['n']['input_sha256'].__setitem__('grammar',sha('different grammar'))),
  ('XML normalization in flat proposal',lambda c:c['a'].__setitem__('lfm3_tools',{'arguments':{}})),
  ('different owner',lambda c:c['state'].__setitem__('instruction',c['state']['instruction']+' changed')),
  ('false business completion',lambda c:c['proof'].__setitem__('business_success_proven',True)),
  ('expired validation callback',lambda c:c['proof'].__setitem__('app_receipt_validated_elapsed_ms',106000)),
  ('wrong model profile',lambda c:c['a'].__setitem__('model_profile','qwen3.5-4b-q4_0')),
 ]:
  f=fixture('lfm3-1.7b-qad-q4_0',kind,mut);rejected(kind+' '+label,lambda f=f:validate(new,kind,f))
 if kind=='flight':
  f=fixture('lfm3-1.7b-qad-q4_0',kind,lambda c:c['origin'].__setitem__('provider','original_qwen_npu_search_callback'));rejected('flight cross-family callback',lambda:validate(new,kind,f))
for value in ('lfm2.5-8b-a1b-q4_0','gemma4-e2b-litert021-gpu-text',None,[],{}):
 rejected('closed provider rejects '+repr(value),lambda value=value:new.search_provider(value))
out={'schema':'hepta.lfm3-native-search.synthetic-host-receipt-tests.v1','passed':True,'checks':checks,'check_count':len(checks),'fixtures':'synthetic HOST only; not phone history','phone_operations':0,'model_requests':0,'business_success_claimed':False}
print(json.dumps(out,ensure_ascii=False,sort_keys=True))
