#!/usr/bin/env python3
"""Export one UI-observed fixed prefill run using the published controller's original lock and bounded private reader. No input or model launch."""
import argparse,fcntl,json,hashlib,os,pathlib,re,stat,sys,time,traceback,types
CASES={'cpu':'CPU 参考','htp16':'HTP 16','htp31':'HTP 31','htp32':'HTP 32','htp-default':'HTP 默认'}
LEAVES={'app-receipt.json':1048576,'native-result.json':1048576,'raw-text.txt':1048576,'prefill-logits.json':65536,'prefill-logits.f32':1048576,'stdout.log':4194304,'stderr.log':4194304,'prompt.txt':65536,'system.txt':65536,'formatted-prompt.txt':1048576,'formatted-input-ids.le32':32768,'prompt-evidence.json':65536}
UI_SOURCE={'path':'/home/qq/hepta-razr-6ea7979e-source-fix/current-menu-ui-helper-preparation-r1/installed-version-exact-r1/RUN_CURRENT_UI.py','bytes':28398,'sha256':'84dc5676280c6529328ba839173f8648bfd73e8ad2aa13549cc0af4161738032'}
def need(ok,message):
 if not ok:raise RuntimeError(message)
def raw(path,limit=4194304):
 p=pathlib.Path(path);need(p.is_absolute()and p.resolve()==p,'canonical HOST path')
 fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW|os.O_CLOEXEC)
 try:
  st=os.fstat(fd);need(stat.S_ISREG(st.st_mode)and st.st_nlink==1 and st.st_size<=limit,'bounded regular HOST file')
  b=b''
  while len(b)<=limit:
   part=os.read(fd,min(1048576,limit+1-len(b)))
   if not part:break
   b+=part
  end=os.fstat(fd);need((st.st_dev,st.st_ino,st.st_size,st.st_mtime_ns,st.st_ctime_ns)==(end.st_dev,end.st_ino,end.st_size,end.st_mtime_ns,end.st_ctime_ns)and len(b)==st.st_size,'HOST file changed')
  return b
 finally:os.close(fd)
def pin(path,b=None):
 if b is None:b=raw(path)
 return dict(path=str(path),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def fixed(q):
 need(type(q)is dict and set(q)=={'path','bytes','sha256'}and type(q['bytes'])is int and q['bytes']>=0 and type(q['sha256'])is str and re.fullmatch(r'[0-9a-f]{64}',q['sha256']),'exact fixed reference')
 b=raw(q['path']);need(len(b)==q['bytes']and hashlib.sha256(b).hexdigest()==q['sha256'],'fixed source mismatch');return b
def put(path,value):
 b=value if isinstance(value,bytes)else(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
 fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb')as f:f.write(b);f.flush();os.fsync(f.fileno())
 return pin(path,b)
def strict_pairs(values):
 out={}
 for k,v in values:
  need(k not in out,'duplicate JSON key');out[k]=v
 return out
def invalid_json(value):
 raise RuntimeError('non-finite JSON value')
def strict_json(data):
 return json.loads(data,object_pairs_hook=strict_pairs,parse_constant=invalid_json)
def scope(s):
 return {k:s.get(k)for k in('session_id','generation','display_id','task','host_boot','phone_boot','apk_sha256','version_code','version_name','instruction_sha256','host_started_monotonic','target_package','target_user','controller_entry_mode','remote','pid','helper_process_identity')}
def idle_scope(s):
 need(type(s)is dict and s.get('released')is not True and s.get('physical_change_latched')is not True,'released or isolation-failed scope')
 need(not s.get('start_attempted')and not s.get('general_start_dispatch_attempted'),'no business Start')
def original_result(d,s,session,q,command):
 p=pathlib.Path(q['path'])
 need(p.name=='RESULT.json'and p.parent.parent==session and re.fullmatch(r'entry-[0-9]+-'+re.escape(command),p.parent.name),'original session action result')
 v=strict_json(fixed(q));need(v.get('schema')==d.SCHEMA+'.result'and v.get('passed')is True and v.get('command')==command,'original completed controller action')
 for k in('main_screen_inputs','cover_screen_inputs','business_app_inputs','host_external_model_requests'):
  need(type(v.get(k))is int and v[k]==0,'original nonbusiness input accounting')
 identity=v.get('installed_current',{})
 need(all(identity.get(k)==s.get(k)for k in('apk_sha256','version_code','version_name','phone_boot'))and identity.get('uid')==10481,'original installed identity')
 need(v.get('state',{}).get('path')==str(p.parent/'STATE-AFTER.json'),'original action STATE path')
 prior=strict_json(fixed(v['state']));idle_scope(prior)
 need(scope(prior)==scope(s),'same original outer task')
 return v,prior
def checked_inspection(d,s,q,session):
 p=pathlib.Path(q['path'])
 need(p.name=='INSPECTION.json'and session in p.parents,'original same-scope inspection')
 v=strict_json(fixed(q))
 need(v.get('schema')=='hepta.ordinary-ui-inspection.v1'and all(v.get(k)==s.get(k)for k in('session_id','generation','display_id','task','host_boot','phone_boot','apk_sha256')),'original inspection owner')
 fixed(v['frame']);ob=strict_json(fixed(v['observation']))
 return v,ob,d.focused(ob,s)
def require_origin(d,s,session,q,case,run_id):
 idle_scope(s);need(not d.ordinary_main_mode(s),'background controller required')
 need(case in CASES and re.fullmatch(r'[0-9a-f]{32}',run_id),'fixed case and production run ID')
 v,prior=original_result(d,s,session,q,'tap')
 need(v.get('tap_dispatched')is True and v.get('target',{}).get('text')=='预填充数值诊断 · '+CASES[case],'original completed diagnostic tap')
 last=prior.get('last_input',{});need(last.get('target')==v['target']and last.get('dispatch_outcome')=='INPUT_COMMAND_RETURNED_ZERO','same original diagnostic click')
 used=prior.get('used_inspections');current=s.get('used_inspections')
 need(type(used)is list and used and type(current)is list and current[:len(used)]==used and len(set(current))==len(current),'original inspection-consumption prefix')
 inspection=last.get('inspection');need(type(inspection)is dict and used[-1]==inspection.get('sha256'),'one original diagnostic inspection')
 _,ob,nodes=checked_inspection(d,s,inspection,session)
 need(not any(run_id in n.get('text','')for n in nodes if isinstance(n.get('text'),str)),'run was already present before this tap')
 # Only original evidence-view toggles and the existing diagnostics scroll may follow.
 # An additional inference/settings/Start click cannot be joined to the old origin.
 views=[];prefix=list(used);last_allowed=last
 if len(current)>len(prefix):
  origin_number=int(pathlib.Path(q['path']).parent.name.split('-')[1])
  entries=[p for p in session.iterdir()if p.is_dir()and re.fullmatch(r'entry-[0-9]+-(?:tap|scroll-main)',p.name)and int(p.name.split('-')[1])>origin_number]
  need(len(entries)<=256,'bounded original viewing history')
  for wanted in current[len(prefix):]:
   found=[]
   for entry in entries:
    sf=entry/'STATE-AFTER.json';rf=entry/'RESULT.json'
    if not sf.is_file()or not rf.is_file():continue
    ss=strict_json(raw(sf));li=ss.get('last_input',{})
    if li.get('inspection',{}).get('sha256')!=wanted or ss.get('used_inspections')!=prefix+[wanted]:continue
    command='scroll-main'if entry.name.endswith('-scroll-main')else'tap'
    vr,ss=original_result(d,s,session,pin(rf),command);li=ss.get('last_input',{})
    need(li.get('dispatch_outcome')=='INPUT_COMMAND_RETURNED_ZERO'and li.get('target')==vr.get('target'),'completed original viewing action')
    checked_inspection(d,s,li['inspection'],session)
    if command=='tap':
     need(vr.get('tap_dispatched')is True and vr.get('target',{}).get('text')in('展开诊断证据','收起诊断证据'),'later input is not an evidence toggle')
    else:
     need(vr.get('main_scroll_dispatched')is True and vr.get('duration_ms')==250 and li.get('kind')=='HEPTA_MAIN_DIAGNOSTIC_SCROLL'and li.get('duration_ms')==250,'original diagnostics-only scroll')
    found.append((pin(rf),li))
   need(len(found)==1,'one complete original viewing action required')
   view,last_allowed=found[0];views.append(view);prefix.append(wanted)
 need(s.get('last_input')==last_allowed,'original final input changed')
 need(type(prior.get('hepta_ui_inputs'))is int and s.get('hepta_ui_inputs')==prior['hepta_ui_inputs']+len(views),'complete original input count')
 return dict(tap=q,state=v['state'],inspection=inspection,viewing_actions=views,pre_tap_run_not_present=True,native_owner_authority=False)
def visible_run(d,s,ob,run_id,case):
 texts=[n['text']for n in d.focused(ob,s)if n.get('visible')is True and n.get('class')=='android.widget.TextView'and type(n.get('text'))is str]
 matches=[]
 suffix='\n诊断采集绑定：true；进程退出：true；数值一致性尚未比较。'
 for text in texts:
  marker='\n\n凭据：';at=text.rfind(marker)
  if at<0:continue
  directory,sep,rest=text[at+len(marker):].partition('\n')
  if not sep or not re.fullmatch(r'/data/(?:user/0|data)/'+re.escape(d.PKG)+r'/files/runs/'+re.escape(run_id),directory):continue
  try:
   dec=json.JSONDecoder(object_pairs_hook=strict_pairs,parse_constant=invalid_json)
   value,end=dec.raw_decode(rest)
  except (ValueError,RuntimeError):continue
  if rest[end:]not in('',suffix):continue
  if not(type(value)is dict and value.get('schema')=='hepta.local-model.receipt.v2'and value.get('run_id')==run_id and value.get('prefill_case')==case):continue
  matches.append(dict(text=text,app_json=rest[:end],app=value,run_directory=directory,suffix=rest[end:]))
 need(len(matches)==1,'one visible original complete run receipt required')
 return matches[0]
def read_private(phone,d,reader,s,relative,maximum,label):
 need(time.monotonic()<s['host_started_monotonic']+900,'original outer lease expired')
 script=reader.private_script(relative,maximum,False);phone.scripts.add(script)
 rc,data=phone.command(['run-as',d.PKG,'sh','-c',script],label,allowed=(0,))
 need(rc==0,'complete required original private leaf')
 body,meta=reader.parse_private(data,maximum,False)
 return body,dict(relative_path=relative,**meta)
def verify_run(d,run_id,case,bodies,files,runtime_sha,witness):
 app=strict_json(bodies['app-receipt.json']);native=strict_json(bodies['native-result.json']);metadata=strict_json(bodies['prefill-logits.json'])
 need(app==witness['app']and bodies['app-receipt.json'].decode('utf-8')==witness['app_json'],'visible and private App receipt differ')
 need(app.get('schema')=='hepta.local-model.receipt.v2'and app.get('run_id')==run_id and app.get('prefill_case')==case,'same original App run/case')
 need(app.get('app_uid')==10481 and app.get('package_name')==d.PKG and app.get('model_profile')=='qwen3.5-4b-q4_0','fixed App/model identity')
 need(app.get('status')=='completed'and app.get('process_started')is True and app.get('process_exit_observed')is True and type(app.get('exit_code'))is int and app['exit_code']==0 and app.get('inference_completed')is True,'original completed request and process exit')
 need(app.get('prefill_diagnostic_only')is True and app.get('prefill_evidence_binding_valid')is True and app.get('prefill_numerical_equivalence_verified')is False and app.get('saved_configuration_modified')is False and app.get('saved_compute')=='npu','original isolated diagnostic contract')
 need(app.get('runtime_configuration_sha256')==runtime_sha and app.get('runtime_configuration_present')is True and app.get('native_result_binding_valid')is True and app.get('native_receipt')==native,'same runtime and complete native receipt')
 need(native.get('request_id')==run_id and metadata.get('request_id')==run_id and metadata.get('case')==case,'same seven-leaf run')
 need(app.get('prefill_metadata')==metadata and app.get('prefill_metadata_sha256')==files['prefill-logits.json']['sha256']and app.get('prefill_metadata_bytes')==files['prefill-logits.json']['bytes'],'same complete recorded prefill metadata')
 for record,hash_key,size_key in((metadata,'logits_sha256','logits_bytes'),(app,'prefill_logits_sha256','prefill_logits_bytes')):
  need(record.get(hash_key)==files['prefill-logits.f32']['sha256']and record.get(size_key)==files['prefill-logits.f32']['bytes'],'exact logits artifact')
 need(app.get('raw_text_sha256_read')==files['raw-text.txt']['sha256']and app.get('raw_text_file')==witness['run_directory']+'/raw-text.txt','exact decoded text artifact')
 raw_text=bodies['raw-text.txt'].decode('utf-8')
 units=raw_text.encode('utf-16-le')
 if len(units)>32000:raw_text=units[:32000].decode('utf-16-le','surrogatepass')+'\n（此处显示前 16000 字符，完整输出保存在凭据目录）'
 rendered='状态：completed\n真实进程退出：true / 0\n推理完整完成：true\n\n'+raw_text+'\n\n凭据：'+witness['run_directory']+'\n'+witness['app_json']+witness['suffix']
 need(witness['text']==rendered,'original Main renderProbe payload differs')
 prompt_binding=verify_prompt_files(d,run_id,bodies,files,app,native,metadata,witness)
 return dict(app_receipt_matches_visible=True,complete_native_and_metadata_match=True,numerical_equivalence=False,native_owner_authority=False,prompt_input_evidence=prompt_binding)
PROMPT_LEAVES=('prompt.txt','system.txt','formatted-prompt.txt','formatted-input-ids.le32','prompt-evidence.json')
def verify_prompt_files(d,run_id,bodies,files,app,native,metadata,witness):
 need(all(n in bodies and n in files for n in PROMPT_LEAVES),'complete original prompt leaves required')
 for n in PROMPT_LEAVES:
  b=bodies[n];p=files[n]
  need(type(b)is bytes and type(p)is dict and type(p.get('bytes'))is int
       and p['bytes']==len(b)and p.get('sha256')==hashlib.sha256(b).hexdigest(),'complete exported prompt bytes and SHA: '+n)
 for n in ('prompt.txt','system.txt','formatted-prompt.txt'):bodies[n].decode('utf-8')
 directory=witness['run_directory']
 need(re.fullmatch(r'/data/(?:user/0|data)/'+re.escape(d.PKG)+r'/files/runs/'+re.escape(run_id),directory),'same visible original request directory')
 e=native.get('prompt_evidence')
 need(type(e)is dict and set(e)=={'schema','complete','formatted_file','input_ids_file','metadata_file'}
      and e['schema']=='hepta.private-prompt-evidence.v1'and e['complete']is True,'native complete original prompt evidence')
 for k,n in (('formatted_file','formatted-prompt.txt'),('input_ids_file','formatted-input-ids.le32'),('metadata_file','prompt-evidence.json')):
  need(e[k]==directory+'/'+n,'native evidence path belongs to original request: '+k)
 p=strict_json(bodies['prompt-evidence.json']);budget=native.get('prompt_budget')
 need(type(p)is dict and p.get('schema')=='hepta.private-prompt-evidence.v1'and p.get('request_id')==run_id
      and p.get('model_profile')==app['model_profile']and p.get('model_sha256')==native.get('model_sha256_verified')
      and type(p.get('model_sha256'))is str and re.fullmatch(r'[0-9a-f]{64}',p['model_sha256']),'original prompt request/model')
 need(type(budget)is dict and p.get('sdk_source_commit')==native.get('sdk_source_commit')
      and type(p.get('sdk_source_commit'))is str and re.fullmatch(r'[0-9a-f]{40}',p['sdk_source_commit'])
      and p.get('llama_source_commit')==budget.get('tokenizer_source_commit')
      and type(p.get('llama_source_commit'))is str and re.fullmatch(r'[0-9a-f]{40}',p['llama_source_commit']),'original SDK/tokenizer evidence')
 expected=dict(prompt=files['prompt.txt']['sha256'],system=files['system.txt']['sha256'],grammar=None,image=None)
 need(native.get('input_sha256')==expected and p.get('source_input_sha256')==expected
      and app.get('prompt_sha256')==expected['prompt'],'original prompt/system hash and no grammar/media')
 f=files['formatted-prompt.txt']
 need(p.get('formatted_prompt_sha256')==native.get('formatted_prompt_sha256')==f['sha256']
      and type(p.get('formatted_prompt_bytes'))is int and p['formatted_prompt_bytes']==f['bytes']
      and type(budget.get('formatted_utf8_bytes'))is int and budget['formatted_utf8_bytes']==f['bytes'],'actual formatted bytes')
 ids=files['formatted-input-ids.le32'];count=p.get('input_ids_count')
 need(type(count)is int and 0<count<=8192 and type(p.get('input_ids_bytes'))is int
      and p['input_ids_bytes']==ids['bytes']==4*count and p.get('input_ids_encoding')=='uint32-little-endian'
      and type(budget.get('input_ids_count'))is int and budget['input_ids_count']==count
      and type(metadata.get('input_ids_count'))is int and metadata['input_ids_count']==count
      and p.get('input_ids_sha256')==budget.get('input_ids_sha256')==metadata.get('input_ids_sha256')==ids['sha256'],'complete original input IDs')
 for k,v in (('input_ids_will_be_passed_directly',True),('add_special',True),('parse_special',True),
             ('chat_template_override',False),('use_jinja',True),('enable_thinking',False),
             ('add_generation_prompt',True),('native_tools_argument',False),('diagnostic_only',True),
             ('action_authorized',False),('does_not_prove_generation_completed',True)):
  need(p.get(k)is v,'fixed original diagnostic prompt flag: '+k)
 need(type(p.get('gguf_default_template_sha256'))is str and re.fullmatch(r'[0-9a-f]{64}',p['gguf_default_template_sha256'])
      and type(p.get('gguf_default_template_bytes'))is int and 0<p['gguf_default_template_bytes']<=1048576,'original GGUF template evidence')
 return dict(schema='hepta.prefill.original-prompt-export-binding.v1',request_id=run_id,
  complete_original_prompt_files_verified=True,original_private_paths_verified=True,file_names=list(PROMPT_LEAVES),
  input_ids_count=count,actual_ids_reconstructed=False,original_bytes_modified=False,
  numerical_equivalence=False,generation_format_evaluated=False)

def persist_admitted(d,session,s,expected):
 need(expected is not None and pin(session/'STATE.json')==expected,'STATE changed after locked admission; no stale writeback')
 existing=strict_json(fixed(expected));idle_scope(existing)
 need(scope(existing)==scope(s),'STATE owner changed before writeback')
 d.persist(session,s)
 return pin(session/'STATE.json')
def load_ui(cfg):
 u=types.ModuleType('prefill_original_ui');u.__file__=UI_SOURCE['path'];exec(compile(fixed(UI_SOURCE),u.__file__,'exec'),u.__dict__)
 values,planner,d,review,sources=u.load(pathlib.Path(cfg['ui_inputs']['path']),cfg['ui_inputs']['sha256']);fixed(cfg['ui_inputs'])
 return u,values,d
def main():
 a=argparse.ArgumentParser(description=__doc__)
 for name in ('inputs','session','tap-result'):a.add_argument('--'+name,type=pathlib.Path,required=True)
 for name in ('inputs-sha256','run-id','tap-sha256'):a.add_argument('--'+name,required=True)
 a.add_argument('--case',choices=tuple(CASES),required=True);args=a.parse_args()
 need(re.fullmatch(r'[0-9a-f]{32}',args.run_id),'original production run ID')
 b=raw(args.inputs);need(hashlib.sha256(b).hexdigest()==args.inputs_sha256,'input SHA');cfg=strict_json(b)
 need(set(cfg)=={'schema','ui_source','ui_inputs'}and cfg['schema']=='hepta.prefill.export-input.v1'and cfg['ui_source']==UI_SOURCE,'closed original UI binding')
 u,values,d=load_ui(cfg)
 session=args.session;need(session.is_absolute()and session.resolve()==session and session.parent==pathlib.Path(d.__file__).resolve().parent/'sessions','original published session')
 s,sp=u.state_read(d,session,True);need(not d.ordinary_main_mode(s),'background controller required')
 tap=pin(args.tap_result);need(tap['sha256']==args.tap_sha256,'original tap SHA');origin=require_origin(d,s,session,tap,args.case,args.run_id)
 out=session/('prefill-export-'+args.case+'-'+args.run_id);out.mkdir(mode=0o700,exist_ok=False)
 result=dict(schema='hepta.prefill.fixed-run-export.v1',passed=False,error=None,case=args.case,run_id=args.run_id,source=pin(pathlib.Path(__file__).resolve()),inputs=pin(args.inputs,b),product=values['product'],scope=scope(s),session=str(session),original_tap_result=tap,origin_before_lock=origin,files={},source_stats={},inference_triggered=False,phone_inputs=0,business_actions=0,numerical_equivalence=False,process_exit_and_no_native_workers_verified=False,automatic_retry=False)
 fd=None;locked=False;admitted_state=None
 try:
  original=d.LOCK.lstat();need(stat.S_ISREG(original.st_mode)and original.st_nlink==1 and original.st_uid==original.st_gid==1000 and stat.S_IMODE(original.st_mode)==0o600,'canonical operation lock')
  fd=os.open(d.LOCK,os.O_RDWR|os.O_NOFOLLOW)
  deadline=d.operation_lock_deadline(types.SimpleNamespace(command='capture',inspection=None),session,time.monotonic())
  result['operation_lock_wait']={};d.acquire_operation_lock(fd,original,deadline,result['operation_lock_wait']);locked=True;d.operation_lock_identity(fd,original)
  need(time.monotonic()<deadline,'original operation-lock admission deadline')
  current,sp=u.state_read(d,session,True);need(scope(current)==scope(s),'unchanged outer owner')
  locked_origin=require_origin(d,current,session,tap,args.case,args.run_id);s=current;admitted_state=sp
  result['origin_after_lock']=locked_origin
  d.load_protocol();d.activation_api().bound(s,d.helper_api)
  phone=d.Phone(out,fd,s);result['installed_before']=phone.installed();d.live(phone,s,out,'prefill-export-owner-before')
  before=d.physical(phone,out,'prefill-export-physical-before');d.bind_task(before['tasks'],s)
  app=d.app_observation(phone,out,'prefill-export-idle-before');d.require_idle(app)
  result['workers_before']=d.require_main_workers(phone,s,out,'prefill-export-workers-before')
  reader=d.explicit_readonly_api()
  runtime,runtime_stat=read_private(phone,d,reader,s,'files/model/runtime-config.json',65536,'prefill-runtime-before')
  result['runtime_before']=put(out/'runtime-before.json',runtime);result['runtime_stat_before']=runtime_stat;config=strict_json(runtime)
  need(config==dict(schema='hepta.local-runtime.v2',model_profile='qwen3.5-4b-q4_0',compute='npu',context_tokens=8192,threads=4),'saved fixed Qwen runtime')
  frame_dir=out/'original-ui';frame_dir.mkdir(mode=0o700);ir=d.inspect(phone,s,frame_dir);iv=strict_json(d.read_reference(ir));ob=strict_json(d.read_reference(iv['observation']))
  witness=visible_run(d,s,ob,args.run_id,args.case)
  result.update(original_ui_inspection=ir,original_ui_frame=iv['frame'],original_ui_observation=iv['observation'],original_ui_text_sha256=hashlib.sha256(witness['text'].encode()).hexdigest())
  bodies={}
  for leaf,maximum in LEAVES.items():
   relative='files/runs/'+args.run_id+'/'+leaf
   body,meta=read_private(phone,d,reader,s,relative,maximum,'prefill-fixed-'+leaf)
   bodies[leaf]=body;result['files'][leaf]=put(out/leaf,body);result['source_stats'][leaf]=meta
  result['receipt_binding']=verify_run(d,args.run_id,args.case,bodies,result['files'],result['runtime_before']['sha256'],witness)
  after_runtime,after_stat=read_private(phone,d,reader,s,'files/model/runtime-config.json',65536,'prefill-runtime-after')
  result['runtime_after']=put(out/'runtime-after.json',after_runtime);result['runtime_stat_after']=after_stat
  need(after_runtime==runtime and after_stat==runtime_stat,'saved configuration identity changed during export')
  result['workers_after']=d.require_main_workers(phone,s,out,'prefill-export-workers-after')
  after=d.physical(phone,out,'prefill-export-physical-after');d.bind_task(after['tasks'],s)
  d.live(phone,s,out,'prefill-export-owner-after');result['installed_after']=phone.installed();need(result['installed_after']==result['installed_before'],'installed identity changed')
  app_after=d.app_observation(phone,out,'prefill-export-idle-after');d.require_idle(app_after)
  result['origin_after_export']=require_origin(d,s,session,tap,args.case,args.run_id);fixed(cfg['ui_inputs']);fixed(UI_SOURCE)
  result['process_exit_and_no_native_workers_verified']=True;result['passed']=True
 except BaseException as e:result['error']=type(e).__name__+': '+str(e);result['traceback']=traceback.format_exc()
 finally:
  try:
   if locked and admitted_state is not None:
    try:result['state_after']=persist_admitted(d,session,s,admitted_state);result['state_persisted']=True
    except BaseException as state_error:
     result['passed']=False;result['state_persisted']=False;result['state_writeback_error']=type(state_error).__name__+': '+str(state_error)
     if result['error']is None:result['error']=result['state_writeback_error']
   else:result['state_persisted']=False
  finally:
   if fd is not None:
    if locked:fcntl.flock(fd,fcntl.LOCK_UN)
    os.close(fd)
  result['operation_lock_acquired']=locked;rp=put(out/'RESULT.json',result)
  print(json.dumps(dict(passed=result['passed'],error=result['error'],case=args.case,run_id=args.run_id,result=rp,phone_inputs=0,inference_triggered=False),ensure_ascii=False))
 return 0 if result['passed']else 1
if __name__=='__main__':raise SystemExit(main())
