"""HOST-only phase factory for actual118 install, owned UI recovery and handoff.

Each phase consumes complete immutable outputs of its predecessor. The two
Java replay drivers are returned as explicit durable HOST requests. Phone
commands are never executed by this factory; Root alone runs the resulting
official owned-display UI entry. Missing actual install/ACK evidence remains
UNBOUND. Old claims, old results, private App files and old UI state are never
written or regenerated.
"""
from pathlib import Path
import ast,copy,hashlib,json,os,re,stat,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
PHASES={
 'install-driver':{'installation_api','carrier_freeze','actual_result'},
 'install-stage':{'driver_bundle','original_execution','execution_identity'},
 'ui-bind':{'installation_stage_bundle'},
 'ack-driver':{'installation_stage_bundle','ui_binding_result','verify_cleanup_result'},
 'ack-stage':{'driver_bundle','original_execution','execution_identity'},
 'ordinary':{'installation_stage_bundle','ack_stage_bundle'}}
FILES={'context118.py','protocol118.py','gate118.py','recovery_ui118.py','bind_recovery118.py',
 'completion118.py','verify_completion118.py','run_completion118.py','ordinary_ack_stage118.py',
 'binding_core118.py','prepare_install_stage118.py','prepare_ack_stage118.py','history_access118.py',
 'verify_installation118_host.py','installation_stage118.py','epoch_install118.py',
 'ordinary_install_binding118.py','ordinary118_handoff.py','bind_recovery_chain118.py'}

def need(value,message):
 if not value:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def decode(raw):
 def unique(rows):
  out={}
  for k,v in rows:need(k not in out,'duplicate request field');out[k]=v
  return out
 return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))
def same(a,b,message):
 need(type(a)is type(b),message+': type')
 if type(a)is dict:
  need(set(a)==set(b),message+': fields')
  for k in a:same(a[k],b[k],message+'.'+k)
 elif type(a)in(list,tuple):
  need(len(a)==len(b),message+': length')
  for i,(x,y)in enumerate(zip(a,b)):same(x,y,message+'.'+str(i))
 else:need(a==b,message)
def regular(path):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and(B in p.parents or T in p.parents),'canonical full HOST source/input')
 a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=512*1024*1024,'bounded one-link regular file')
 raw=p.read_bytes();z=p.lstat()
 need(all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
      'source/input changed during full read');return raw
def ref(path):
 raw=regular(path);return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def read(row):
 need(type(row)is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes'])is int and row['bytes']>=0
      and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),'UNBOUND exact immutable HOST reference')
 raw=regular(row['path']);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'complete pinned bytes');return raw
def obj(row):return decode(read(row))
def source(row,name):
 raw=read(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,row['path'],'exec'),m.__dict__);return m
def put(path,value):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and B in p.parents and p.parent.is_dir(),'new canonical HOST output')
 raw=value if type(value)is bytes else encoded(value)
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
 same(regular(p),raw,'complete exclusive readback');return ref(p)
def directory(path):
 p=Path(path);need(p.is_absolute() and p.resolve()==p and B in p.parents and p.parent.is_dir()
  and not p.exists() and not p.is_symlink(),'new fixed phase output; existing output must be reconciled')
 p.mkdir(mode=0o700);return p
def bind(raw,values):
 text=raw.decode();segments={}
 for n in ast.parse(text).body:
  if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in values:
   key=n.targets[0].id;need(key not in segments,'unique metadata assignment')
   same(ast.literal_eval(n.value),None,'source template actually UNBOUND');segments[key]=ast.get_source_segment(text,n)
 same(set(segments),set(values),'all and only explicit metadata sites')
 out=text;edits=[]
 for key,value in values.items():
  old=segments[key];new=key+'='+repr(value);same(out.count(old),1,'one whole metadata segment')
  out=out.replace(old,new,1);edits.append((old,new))
 inverse=out
 for old,new in reversed(edits):same(inverse.count(new),1,'one complete inverse site');inverse=inverse.replace(new,old,1)
 same(inverse,text,'whole source inverse including comments and UTF-8');ast.parse(out);return out.encode()
def sources(row):
 value=obj(row);same(set(value),{'schema','frozen','source_root','files','derivation','phone_operations'},'closed author source freeze')
 same(value['schema'],'hepta.recovery118.author-source-freeze.v1','reviewed source schema');same(value['frozen'],True,'frozen source')
 same(value['phone_operations'],0,'no source authoring phone effects');same(set(value['files']),FILES,'complete nineteen-source closure')
 root=Path(value['source_root']);need(root.resolve()==root and B in root.parents,'canonical reviewed author source root')
 for name,item in value['files'].items():same(item['path'],str(root/name),'fixed complete source member');read(item)
 read(value['derivation']);same(value['files']['bind_recovery_chain118.py'],ref(Path(__file__).resolve()),'executing reviewed full factory')
 require_ack_source_lineage(value);return value['files']
def host_request(path,producer,purpose):
 return put(path,dict(host='ai395',executable='/usr/bin/python3',args=['-I','-B',producer['path']],cwd=str(B),
  timeout_seconds=900,idempotency_key='root-118-'+purpose+'-'+producer['sha256'][:20]))
def helper(files):return source(files['context118.py'],'recovery118_factory_file_context')
def checked_stage(bundle,cb):
 value=obj(bundle);same(value['schema'],'hepta.recovery118.shared-installation-stage-bundle.v1','actual shared installation stage')
 loader=source(value['stage_loader'],'recovery118_factory_shared_stage')
 proof=loader.load(value['stage'],obj(value['shared_request']),cb)
 return value,proof
def execution(value,producer):
 need(type(value)is dict and set(value)=={'job_id','request_key','request_digest','producer'},'complete actual durable execution identity')
 same(value['producer'],producer,'actual executed source is the bound full driver');return value

def install_driver(inputs,files,author):
 api=obj(inputs['installation_api']);same(api['schema'],'hepta.fixed118.installation-api.v1','actual reviewed118 installer API')
 same(inputs['actual_result']['path'],api['actual_result_expected'],'one actual118 result path')
 actual=obj(inputs['actual_result']);same(actual['ok'],True,'actual118 PM and complete tail must succeed before stage binding')
 same(actual['source'],api['producer'],'actual unique producer');same(actual['carrier'],api['config']['carrier'],'actual carrier')
 wrapper=source(api['verifier'],'factory118_install_wrapper');same(wrapper.BOUND_CONFIG,api['config'],'full installer configuration')
 same(wrapper.BOUND_PRODUCER_REF,api['producer'],'actual PM producer pin')
 target=wrapper.contract().current_host_ready(api['config']);same(target,obj(api['host_ready']),'complete real118 artifact required')
 freeze=obj(inputs['carrier_freeze']);same(freeze['schema'],'hepta.fixed118.whole-source-literal-bindings.v1','full carrier source derivation')
 same(freeze['passed'],True,'whole carrier bindings passed');same(freeze['contract'],api['contract'],'same actual consumer contract')
 out=directory(B/'ctrip115-install118-host-driver-mobilemodels-r1')
 producer=put(out/'verify_installation118_bound.py',bind(read(files['verify_installation118_host.py']),
  dict(VERIFIER_REF=api['verifier'],ACTUAL_RESULT_REF=inputs['actual_result'],
       OUTPUT_DIRECTORY=str(B/'ctrip115-install118-host-verification-mobilemodels-r1'))))
 request=host_request(out/'REQUEST.json',producer,'complete-install-host')
 return put(out/'BUNDLE.json',dict(schema='hepta.recovery118.install-driver-bundle.v1',author=author,
  installation_api=inputs['installation_api'],carrier_freeze=inputs['carrier_freeze'],actual_result=inputs['actual_result'],
  producer=producer,template=files['verify_installation118_host.py'],request=request,phone_operations=0))

def install_stage(inputs,files,author):
 b=obj(inputs['driver_bundle']);same(b['schema'],'hepta.recovery118.install-driver-bundle.v1','bound118 full driver')
 same(b['author'],author,'same complete author freeze');expected=execution(inputs['execution_identity'],b['producer'])
 cb=helper(files);access=source(files['history_access118.py'],'factory118_execution_access');h=access.load(cb)
 line,ident=h.verify_execution(obj(inputs['original_execution']),expected['job_id'],expected['request_digest'],expected['producer'])
 same(ident,dict(expected,input=None),'full authoritative HOST job identity');same(line['passed'],True,'complete true HOST driver passed')
 report=obj(line['result']);same(report['actual_result'],b['actual_result'],'full driver consumed this actual installation')
 proof=obj(report['proof']);api=obj(b['installation_api']);host=obj(api['host_ready'])
 request=dict(schema='hepta.ctrip115.install118.historical-request.v1',installation_result=b['actual_result'],
  installation_producer=api['producer'],installation_verifier=api['verifier'],carrier_freeze=b['carrier_freeze'],
  source_manifest=proof['source_manifest'],signed_source_apk=proof['signed_apk'],static_receipt=proof['assembly_result'],
  sdk_ready=host['complete_sdk_import'],host_ready=api['host_ready'],sdk_result=proof['sdk_result'],source_freeze=proof['source_freeze'])
 out=directory(B/'ctrip115-install118-stage-binding-mobilemodels-r1')
 request_ref=put(out/'SHARED-REQUEST.json',request)
 stage_ref=put(out/'installation_stage118_bound.py',bind(read(files['installation_stage118.py']),
  dict(DRIVER_TEMPLATE=files['verify_installation118_host.py'],HISTORY_ACCESS_REF=files['history_access118.py'])))
 stage=source(stage_ref,'factory118_sealed_installation_writer')
 binding=put(out/'INPUT.json',dict(schema=stage.INPUT_SCHEMA,ready=True,request=request,request_ref=request_ref,
  loader=stage_ref,history_loader=access.HISTORY_LOADER,history_access=files['history_access118.py'],
  original_execution=inputs['original_execution'],execution=expected))
 actual_stage=stage.produce(binding,cb);same(stage.load(actual_stage,request,cb),proof,'whole sealed stage round trip, no replay')
 return put(out/'BUNDLE.json',dict(schema='hepta.recovery118.shared-installation-stage-bundle.v1',author=author,
  installation_api=b['installation_api'],shared_request=request_ref,stage_loader=stage_ref,stage=actual_stage,
  stage_input=binding,driver_bundle=inputs['driver_bundle'],phone_operations=0,current_phone_admission_granted=False))

def ui_bind(inputs,files,author):
 cb=helper(files);bundle,proof=checked_stage(inputs['installation_stage_bundle'],cb);same(bundle['author'],author,'same author')
 out=directory(B/'ctrip115-recovery118-ui-factory-mobilemodels-r1')
 value=put(out/'INPUT.json',dict(schema='hepta.885e9c.official118-ui-bind-input.v1',
  sources={key:files[name]for key,name in [('context','context118.py'),('protocol','protocol118.py'),('gate','gate118.py'),('ui','recovery_ui118.py')]},
  installation_request=bundle['shared_request'],installation_stage=bundle['stage'],stage_loader=bundle['stage_loader']))
 producer=put(out/'bind_recovery118_bound.py',bind(read(files['bind_recovery118.py']),dict(INPUT_REF=value)))
 request=host_request(out/'REQUEST.json',producer,'official-ui-metadata')
 return put(out/'BUNDLE.json',dict(schema='hepta.recovery118.ui-factory-bundle.v1',author=author,input=value,
  installation_stage_bundle=inputs['installation_stage_bundle'],producer=producer,request=request,
  phone_operations=0,phone_execution_started=False,current_phone_admission_granted=False))

def ack_driver(inputs,files,author):
 cb=helper(files);bundle,install=checked_stage(inputs['installation_stage_bundle'],cb);same(bundle['author'],BASE_AUTHOR_REF,'same original installed stage author');historical_files=obj(BASE_AUTHOR_REF)['files']
 ui=obj(inputs['ui_binding_result']);same(ui['schema'],'hepta.885e9c.official118-ui-binding-result.v1','actual official UI binding result')
 same(ui['passed'],True,'real source-bound UI factory passed');cfg=obj(ui['binding'])
 same(cfg['installation_stage'],bundle['stage'],'same true install stage');same(cfg['installation_stage_request'],obj(bundle['shared_request']),'shared request')
 for key,name in [('context','context118.py'),('protocol','protocol118.py'),('gate','gate118.py'),('ui','recovery_ui118.py')]:
  same(cfg['sources'][key],historical_files[name],'whole actual original official UI source '+key)
 cb.verify_entry(Path(ui['entry']['path']),historical_files['recovery_ui118.py'],ui['binding'],historical_files['context118.py'])
 actual=obj(inputs['verify_cleanup_result']);same(actual['schema'],'hepta.885e9c.official118-recovery-ui-result.v1','actual UI cleanup schema')
 for key,wanted in dict(command='verify-cleanup',passed=True,cleanup_verified=True,source=ui['entry'],binding=ui['binding'],
  main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0,ordinary_business_admission=False,
  automatic_retry=False,original_business_effect_replayed=False).items():same(actual[key],wanted,'actual cleanup '+key)
 state=obj(actual['state']);same(state['last_recovery_phase'],'ACKNOWLEDGED','real post-ACK phase')
 same(state['released'],True,'original owned display released');same(state['status'],'RELEASED_VERIFIED','verified original outer cleanup')
 same(state['recovery_attempts'],{'reconcile':True,'ack-begin':True,'ack-confirm':True},'spent Clear and both explicit ACK actions')
 completion=source(files['completion118.py'],'factory118_unbound_ack_consumer')
 config=dict(completion.CANDIDATE,ready=True,phase='ACKNOWLEDGED',ui_entry=ui['entry'],ui_binding=ui['binding'],
  outer_identity={key:state[key]for key in('generation','display_id','pid')})
 config['outer_identity']['task_id']=state['outer_task_observation']['task_id'];completion.shape(config)
 out=directory(B/'ctrip115-official118-host-driver-mobilemodels-r2')
 wrapper=put(out/'verify_completion118_bound.py',bind(read(files['verify_completion118.py']),
  dict(CONTRACT_REF=files['completion118.py'],BOUND_CONFIG=config)))
 producer=put(out/'run_completion118_bound.py',bind(read(files['run_completion118.py']),
  dict(CONTRACT_REF=files['completion118.py'],BOUND_CONFIG=config,ACTUAL_RESULT_REF=inputs['verify_cleanup_result'])))
 request=host_request(out/'REQUEST.json',producer,'official-ack-full-host')
 return put(out/'BUNDLE.json',dict(schema='hepta.recovery118.ack-driver-bundle.v1',author=author,
  installation_stage_bundle=inputs['installation_stage_bundle'],ui_binding_result=inputs['ui_binding_result'],
  actual_result=inputs['verify_cleanup_result'],config=config,wrapper=wrapper,producer=producer,request=request,
  phone_operations=0,current_phone_admission_granted=False))

def ack_stage(inputs,files,author):
 b=obj(inputs['driver_bundle']);same(b['schema'],'hepta.recovery118.ack-driver-bundle.v1','bound official ACK driver')
 same(b['author'],author,'same complete reviewed source');expected=execution(inputs['execution_identity'],b['producer'])
 cb=helper(files);install,proof=checked_stage(b['installation_stage_bundle'],cb)
 access=source(files['history_access118.py'],'factory118_ack_execution_access');h=access.load(cb)
 line,ident=h.verify_execution(obj(inputs['original_execution']),expected['job_id'],expected['request_digest'],expected['producer'])
 same(ident,dict(expected,input=None),'complete authoritative ACK HOST job');same(line['passed'],True,'genuine complete ACK replay passed')
 report=obj(line['result']);same(report['actual_result'],b['actual_result'],'same actual released/acknowledged UI capture')
 out=directory(B/'ordinary118-ack-stage-binding-mobilemodels-r1')
 stage_ref=put(out/'ordinary_ack_stage118_bound.py',bind(read(files['ordinary_ack_stage118.py']),dict(
  HISTORY_ACCESS_REF=files['history_access118.py'],DRIVER_TEMPLATE=files['run_completion118.py'],
  WRAPPER_TEMPLATE=files['verify_completion118.py'],COMPLETION_TEMPLATE=files['completion118.py'])))
 stage=source(stage_ref,'factory118_actual_ack_stage')
 request=dict(schema=stage.REQUEST_SCHEMA,installation_request=obj(install['shared_request']),installation_stage=install['stage'],
  post_ack_completion_result=b['actual_result'],post_ack_completion_verifier=b['wrapper'])
 value=put(out/'INPUT.json',dict(schema=stage.INPUT_SCHEMA,ready=True,request=request,loader=stage_ref,
  history_loader=access.HISTORY_LOADER,history_access=files['history_access118.py'],original_execution=inputs['original_execution'],
  execution=expected,driver_template=files['run_completion118.py'],wrapper_template=files['verify_completion118.py'],
  completion_template=files['completion118.py']))
 actual_stage=stage.produce(value,cb);checked=stage.load(actual_stage,request['installation_request'],cb)
 same(checked,obj(report['proof']),'whole exact ACK stage round trip, no repeated JVM/Phone')
 return put(out/'BUNDLE.json',dict(schema='hepta.recovery118.actual-ack-stage-bundle.v1',author=author,
  installation_stage_bundle=b['installation_stage_bundle'],stage_loader=stage_ref,stage=actual_stage,
  stage_input=value,driver_bundle=inputs['driver_bundle'],phone_operations=0,current_phone_admission_granted=False))

def ordinary(inputs,files,author):
 cb=helper(files);ib,install=checked_stage(inputs['installation_stage_bundle'],cb)
 ab=obj(inputs['ack_stage_bundle']);same(ab['schema'],'hepta.recovery118.actual-ack-stage-bundle.v1','true complete ACK stage')
 same(ab['author'],ACK_AUTHOR_REF,'same actual successful typed-ACK source');same(ib['author'],BASE_AUTHOR_REF,'same original completed installation author')
 same(ab['installation_stage_bundle'],inputs['installation_stage_bundle'],'one actual install-to-ACK chain')
 ack_loader=source(ab['stage_loader'],'factory118_ordinary_ack_loader')
 recovery=ack_loader.load(ab['stage'],obj(ib['shared_request']),cb)
 need(recovery['control_session_acknowledged']is True and recovery['new_outer_two_wave_absence_verified']is True,
      'complete actual ACK and owned-resource cleanup before ordinary binding')
 api=obj(ib['installation_api']);wrapper=source(api['verifier'],'factory118_historical_actor_context')
 c,o=wrapper.contract().actor_context(api['config']);o.verify_host_code();o.verify_install_binding()
 handoff=source(files['ordinary118_handoff.py'],'factory118_unbound_ordinary_handoff')
 parent=obj(dict(path=str(handoff.ACTOR_ROOT/'CURRENT-BASELINE.json'),bytes=42647,
  sha256='412dbfeece3f35cfb7f71b1cc0011100a8f11632b62afff3785fd493b0d06b10'))
 shared=obj(ib['shared_request']);identity=dict(parent['identity'],source_manifest_sha256=shared['source_manifest']['sha256'],
  apk_sha256=shared['signed_source_apk']['sha256'])
 request=dict(schema='hepta.ordinary118.actual-installation-and-recovery-request.v1',
  **{key:shared[key]for key in('source_manifest','static_receipt','signed_source_apk','installation_result',
     'installation_verifier','installation_producer','sdk_ready')},installation_request=ib['shared_request'],
  installation_stage=ib['stage'],installation_stage_loader=ib['stage_loader'],recovery_stage=ab['stage'],
  recovery_stage_loader=ab['stage_loader'],parent115_baseline=dict(path=str(handoff.ACTOR_ROOT/'CURRENT-BASELINE.json'),
    bytes=42647,sha256='412dbfeece3f35cfb7f71b1cc0011100a8f11632b62afff3785fd493b0d06b10'),
  parent115_core=dict(path=str(handoff.ACTOR_ROOT/'binding_core115.py'),bytes=11133,
    sha256='7b89fabb7e497a18cfe694e5486e64984d2429b06b7b4c2c4669eb6f4456f512'))
 out=resume_unpublished_ordinary(handoff.ROOT)
 core_ref=put(out/'binding_core118_manifest_r3.py',bind(read(files['binding_core118.py']),handoff.core_values(request,identity,files['context118.py'])))
 core=source(core_ref,'binding_core118');proof=core.verify_request(request)
 same(proof['actual_official118_recovery'],recovery,'whole actual ACK consumed by complete new baseline')
 request_ref=put(out/'CURRENT-REQUEST.json',request)
 baseline=put(out/'CURRENT-BASELINE.json',dict(schema='hepta.root1876.diagnostic118.actual-baseline.v1',identity=identity,
  request=request_ref,verification=proof,current_idle_verified=False,grants_start_or_input_authority=False,
  prior_terminal_is_118_success_evidence=False))
 epoch=put(out/'epoch_install118.py',bind(read(files['epoch_install118.py']),dict(APK=identity['apk_sha256'],
  PHONE_READY=True,SOURCE_MANIFEST_SHA=identity['source_manifest_sha256'],BASELINE_REF=baseline)))
 ordinary_module=put(out/'ordinary_install_binding118.py',read(files['ordinary_install_binding118.py']))
 current=put(out/'CURRENT-INSTALL-BINDING.json',dict(schema='hepta.root1876.diagnostic118.ordinary-ui-binding.v1',
  identity=identity,baseline=baseline,root=str(out),current_idle_verified=False,grants_start_or_input_authority=False))
 binding=put(out/'HANDOFF-BINDING.json',dict(schema='hepta.ordinary118.source-bound-handoff.v1',ready=True,version_code=118,
  root=str(out),installation_api=ib['installation_api'],request=request_ref,baseline=baseline,core=core_ref,epoch=epoch,
  ordinary_binding_module=ordinary_module,current_install_binding=current,parent_actor_pins=handoff.PINS,transport=handoff.TRANSPORT))
 loader=put(out/'ordinary118_handoff.py',bind(read(files['ordinary118_handoff.py']),dict(BOUND_BINDING_REF=binding,AUTHOR_MANIFEST_REF=author)))
 loaded=source(loader,'factory118_final_handoff');actor=loaded.load_business_actor(Path(binding['path']))
 same(actor._ordinary118_handoff_proof['identity'],identity,'actual complete handoff round trip')
 need(actor is o and not hasattr(actor,'_official118_recovery_binding'),'same ordinary actor without recovery-only patches')
 return put(out/'READY.json',dict(schema='hepta.ordinary118.source-bound-handoff-ready.v1',passed=True,loader=loader,binding=binding,
  baseline=baseline,installation_stage_bundle=inputs['installation_stage_bundle'],ack_stage_bundle=inputs['ack_stage_bundle'],
  proof=actor._ordinary118_handoff_proof,phone_operations=0,Phone_constructed=False,current_idle_verified=False,
  grants_start_or_input_authority=False,business_qualified=False))

def require_request(value):
 same(set(value),{'schema','phase','author','inputs'},'closed actual phase factory request')
 same(value['schema'],'hepta.recovery118.host-stage-factory-request.v1','one exact stage factory schema')
 phase=value['phase'];need(phase in PHASES,'one reviewed stage')
 same(set(value['inputs']),PHASES[phase],'all required real preceding artifacts')
 need(all(v is not None for v in value['inputs'].values()),'UNBOUND actual phase input')
 for key,row in value['inputs'].items():
  if key!='execution_identity':read(row)
 return phase
def main():
 need(len(sys.argv)==3 and re.fullmatch('[0-9a-f]{64}',sys.argv[2]),'exact phase input path and full SHA256')
 request_ref=ref(Path(sys.argv[1]));same(request_ref['sha256'],sys.argv[2],'one exact reviewed request')
 request=obj(request_ref);phase=require_request(request);need(phase=='ordinary','final HOST identity continuation only');files=sources(request['author']);denied=[]
 def audit(event,args):
  if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect','socket.connect_ex',
             'fcntl.flock','os.system','os.fork','os.forkpty','os.exec','os.execve','os.kill','os.killpg'):
   denied.append(event);raise ValueError('metadata/stage factory forbids process, Phone, network, signal or operation lock')
 sys.addaudithook(audit)
 result=globals()[phase.replace('-','_')](request['inputs'],files,request['author'])
 same(denied,[],'zero forbidden effects');print(json.dumps(dict(passed=True,phase=phase,result=result,phone_operations=0),sort_keys=True))
BASE_AUTHOR_REF=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r1/SOURCE-MANIFEST.json',
 bytes=5465,sha256='4b1be95dd7b987556c1b6b949f44d04634ca51d501ef78401d8d24cbabc9ebbc')

ACK_AUTHOR_REF=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r2/SOURCE-MANIFEST.json',
 bytes=5464,sha256='258f34f17cf4756cbb6e2cfb82e4a24b68e53b2e8ec329f53956beda6c480a95')
UNPUBLISHED_CORE_REF=dict(path='/home/qq/hepta-razr-root1876-20261129/ordinary118-completed-mobilemodels-r1/binding_core118.py',
 bytes=18233,sha256='58a3279e9f5e0d7a2c4b949d738b1d5395b4f11b7509c355dd5a980043430b37')

def resume_unpublished_ordinary(path):
 """Preserve the exact one-file failed HOST output; append new, distinct members."""
 p=Path(path);same(p,Path(UNPUBLISHED_CORE_REF['path']).parent,'one original unpublished ordinary root')
 st=p.lstat();need(p.is_absolute() and p.resolve()==p and stat.S_ISDIR(st.st_mode)
  and st.st_uid==os.getuid() and stat.S_IMODE(st.st_mode)==0o700,'original owned private HOST root')
 same({q.name for q in p.iterdir()},{'binding_core118.py'},'exact failed prefix only; no READY or other claimed output')
 read(UNPUBLISHED_CORE_REF);return p

def require_ack_source_lineage(value):
 proof=obj(value['derivation']);same(set(proof),{'schema','parent_author','changes','unchanged',
  'original_ready_failure','partial_original_core','producer_host_ready','original_failure_preserved',
  'phone_operations','original19_modified'},'closed SDK-manifest alias source derivation')
 same(proof['schema'],'hepta.official118.sdk-manifest-alias-source-lineage.v1','one fixed imported manifest join')
 same(proof['parent_author'],ACK_AUTHOR_REF,'the actual successful typed ACK source revision')
 same(proof['phone_operations'],0,'HOST-only identity consumer revision');same(proof['original19_modified'],False,'original19 untouched')
 same(proof['original_failure_preserved'],True,'prior failed READY remains failed')
 same(proof['partial_original_core'],UNPUBLISHED_CORE_REF,'exact original failed core preserved')
 read(proof['original_ready_failure']);read(UNPUBLISHED_CORE_REF)
 base=obj(ACK_AUTHOR_REF);prior=source(base['files']['bind_recovery_chain118.py'],'factory118_r2_lineage_validator')
 prior.sources(ACK_AUTHOR_REF)
 actual_host=obj(proof['producer_host_ready']);same(actual_host['schema'],'hepta.actual118.complete-sdk-jvm-verifiers-ai.v1','actual HOST import producer')
 same(actual_host['passed'],True,'actual complete HOST import passed')
 producer=read(actual_host['author'])
 need(b'complete actual parent input bytes; explicit import-path aliases' in producer,'actual bound producer retains explicit alias verification')
 changed={'binding_core118.py','bind_recovery_chain118.py'}
 same(set(proof['changes']),changed,'only fixed SDK consumer and unpublished HOST continuation')
 same(set(proof['unchanged']),FILES-changed,'seventeen unchanged complete typed-ACK sources')
 for name in FILES:
  original=read(base['files'][name]);actual=read(value['files'][name])
  if name in changed:
   row=proof['changes'][name];same(set(row),{'original','candidate','edits','whole_original_restored'},'closed full source delta')
   same(row['original'],base['files'][name],'exact predecessor source');same(row['candidate'],value['files'][name],'exact actual source')
   same(row['whole_original_restored'],True,'whole inverse required');inverse=actual.decode()
   for edit in reversed(row['edits']):
    same(set(edit),{'old','new'},'complete exact source splice');same(inverse.count(edit['new']),1,'unique inverse site')
    inverse=inverse.replace(edit['new'],edit['old'],1)
   same(inverse.encode(),original,'entire prior source restored')
  else:same(proof['unchanged'][name],base['files'][name],'exact unchanged source ref');same(actual,original,'complete unchanged source bytes')
 return base['files']

if __name__=='__main__':main()
