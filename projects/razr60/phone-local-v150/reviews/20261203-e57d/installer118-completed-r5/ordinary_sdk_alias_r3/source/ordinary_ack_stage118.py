"""Immutable complete official118 ACK history for a new ordinary entry.

This indexes one genuine successful full HOST consumer execution. Subsequent
loads recheck all source, execution, original command, production-output and
file-identity evidence without replaying a JVM or contacting the phone.
"""
from pathlib import Path
import ast,copy,sys,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
OUT=R/'ordinary118-recovery-stage-mobilemodels-r1'
VERIFY_OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r2'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
INPUT_SCHEMA='hepta.ordinary118.official-ack-stage-input.v1'
STAGE_SCHEMA='hepta.ordinary118.official-ack-stage.v1'
REQUEST_SCHEMA='hepta.885e9c.official118-completion-stage-request.v1'
PROOF_SCHEMA='hepta.host-ctrip115-official118-completion.v1'
HISTORY_LOADER=dict(path=str(R/'notes112-recovery114-ack-successor-author-369b-r1/historical_stage.py'),bytes=31318,
 sha256='40b9ae7ce090a5028ad5cf6799b9903f0b8dff9df77b04e51a14e3c079928dd0')
HISTORY_ACCESS_REF=None
DRIVER_TEMPLATE=None
WRAPPER_TEMPLATE=None
COMPLETION_TEMPLATE=None

def source(cb,row,name):
 raw=cb.read_ref(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,m.__file__,'exec'),m.__dict__);return m
def normalized(cb,raw,names):
 tree=ast.parse(raw);found={}
 for node in tree.body:
  if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in names:
   key=node.targets[0].id;cb.need(key not in found,'one explicit producer metadata binding');found[key]=ast.literal_eval(node.value);node.value=ast.Constant(value=None)
 cb.same(set(found),set(names),'complete closed metadata-only binding')
 return ast.dump(tree,include_attributes=False),found

def verify_inputs(cb,binding,shared=None):
 cb.need(all(type(x) is dict for x in (DRIVER_TEMPLATE,WRAPPER_TEMPLATE,COMPLETION_TEMPLATE,HISTORY_ACCESS_REF)),
  'UNBOUND final official118 consumer, wrapper and one-shot driver sources')
 cb.same(set(binding),{'schema','ready','request','loader','history_loader','original_execution','execution',
  'driver_template','wrapper_template','completion_template','history_access'},'closed ordinary official118 execution input')
 cb.fields(binding,dict(schema=INPUT_SCHEMA,ready=True,history_loader=HISTORY_LOADER,driver_template=DRIVER_TEMPLATE,
  wrapper_template=WRAPPER_TEMPLATE,completion_template=COMPLETION_TEMPLATE,history_access=HISTORY_ACCESS_REF),'complete actual official118 ACK execution binding')
 cb.same(binding['loader'],cb.ref(Path(__file__).resolve()),'exact ordinary118 recovery stage source')
 request=binding['request']
 cb.same(set(request),{'schema','installation_request','installation_stage','post_ack_completion_result','post_ack_completion_verifier'},
  'one closed actual118 installation plus official recovery request')
 cb.same(request['schema'],REQUEST_SCHEMA,'official118 ACK request schema')
 if shared is not None:cb.same(request['installation_request'],shared,'UI and ordinary share the same complete installation request')
 shared=request['installation_request'];expected=binding['execution']
 cb.same(set(expected),{'job_id','request_key','request_digest','producer'},'closed actual completed-ACK execution identity')
 access=source(cb,HISTORY_ACCESS_REF,'ordinary118_historical_access')
 h=access.load(cb)
 line,identity=h.verify_execution(cb.obj(binding['original_execution']),expected['job_id'],expected['request_digest'],expected['producer'])
 cb.same(identity,dict(expected,input=None),'complete real successful official118 audit execution identity')
 cb.same(set(line),{'passed','result'},'one original complete driver result line');cb.same(line['passed'],True,'full official118 replay succeeded')
 cb.same(line['result']['path'],str(VERIFY_OUT/'RESULT.json'),'fixed official118 complete HOST report')
 report=cb.obj(line['result'])
 cb.fields(report,dict(schema='hepta.host118-official-completion-test.v1',passed=True,source=expected['producer'],
  contract=COMPLETION_TEMPLATE,actual_result=request['post_ack_completion_result'],phone_operations=0,new_phone_capture=False,
  production_sources_modified=False,all_original_commands_consumed=True,denied_effect_attempts=[],production_java_invocations=6,
  current_phone_admission_granted=False,business_started=False,original_clear_not_repeated=True,original_ack_not_repeated=True),
  'complete actual official118 Clear/ACK and owned-cleanup replay report')
 actual_ast,metadata=normalized(cb,cb.read_ref(expected['producer']),('CONTRACT_REF','BOUND_CONFIG','ACTUAL_RESULT_REF'))
 template_ast,template=normalized(cb,cb.read_ref(DRIVER_TEMPLATE),('CONTRACT_REF','BOUND_CONFIG','ACTUAL_RESULT_REF'))
 cb.same(actual_ast,template_ast,'complete HOST driver behavior is unchanged');cb.same(template,{k:None for k in metadata},'original driver is UNBOUND')
 cb.same(metadata,dict(CONTRACT_REF=COMPLETION_TEMPLATE,BOUND_CONFIG=report['config'],ACTUAL_RESULT_REF=report['actual_result']),
  'actual executed driver binds the complete original UI consumer and result')
 actual_ast,metadata=normalized(cb,cb.read_ref(request['post_ack_completion_verifier']),('CONTRACT_REF','BOUND_CONFIG'))
 template_ast,template=normalized(cb,cb.read_ref(WRAPPER_TEMPLATE),('CONTRACT_REF','BOUND_CONFIG'))
 cb.same(actual_ast,template_ast,'pure wrapper has no substituted behavior');cb.same(template,{k:None for k in metadata},'original wrapper is UNBOUND')
 cb.same(metadata,dict(CONTRACT_REF=COMPLETION_TEMPLATE,BOUND_CONFIG=report['config']),'same complete original consumer configuration')
 cb.read_ref(COMPLETION_TEMPLATE);cb.same(report['proof']['path'],str(VERIFY_OUT/'PROOF.json'),'fixed complete official118 proof')
 proof=cb.obj(report['proof'])
 cb.fields(proof,dict(schema=PROOF_SCHEMA,verified=True,phase='ACKNOWLEDGED',task_id=TASK,generation=GEN,
  result=request['post_ack_completion_result'],installed118_result=shared['installation_result'],
  installation_checker=shared['installation_verifier'],source_manifest=shared['source_manifest'],signed_apk=shared['signed_source_apk'],
  assembly_result=shared['static_receipt'],verifier_ready=shared['host_ready'],installation_stage=request['installation_stage'],
  installation_stage_request=shared,original_task_preserved_failed=True,original8_bodies_preserved=True,
  app_persisted_commit=True,journal_retired=True,control_session_acknowledged=True,
  new_outer_two_wave_absence_verified=True,independent_lease_absence_verified=True,retained_key_body_read=False,
  retained_claim_replayed=False,maintenance_receiver_version=115,current_execution_version=118,
  all_original_commands_consumed=True,original_ack_not_repeated=True,original_clear_not_repeated=True,
  original_results_and_state_unchanged=True,terminal_is_absence_proof=False,phone_operations=0,new_capture=False,
  historical_recovery_facts_only=True,current_idle_verified_by_this_replay=False,grants_start_or_input_authority=False,
  business_started=False,business_qualified=False,physical_history_frozen=False),
  'official118 transaction is complete historical evidence and never grants live phone authority')
 cb.same(report['original_command_count'],proof['command_count'],'all actual original commands consumed')
 cb.same(report['verifier_ready'],proof['verifier_ready'],'same actual118 production verifier package')
 config=report['config'];cb.same(set(config),{'schema','ready','ui_entry','ui_binding','outer_identity','phase','host_replay_parent'},
  'complete exact original completion configuration')
 cb.fields(config,dict(schema='hepta.885e9c.official118.completion-binding.v1',ready=True,phase='ACKNOWLEDGED',
  ui_entry=proof['ui_entry'],ui_binding=proof['ui_binding'],outer_identity=proof['new_outer_identity'],
  host_replay_parent=str(R/'ctrip115-official118-completion-host-replays-mobilemodels-r1')),'same official118 epoch')
 cfg=cb.obj(proof['ui_binding'])
 cb.same(cfg['installation_stage'],request['installation_stage'],'same immutable installation stage')
 cb.same(cfg['installation_stage_request'],shared,'same closed shared canonical installation request')
 cb.same(cfg['sources'],proof['ui_sources'],'all original official118 UI sources')
 cb.same(cfg['sources']['ui'],proof['original_ui_source'],'same original reviewed UI behavior')
 for row in cfg['sources'].values():cb.read_ref(row)
 loader=source(cb,cfg['installation_stage_loader'],'ordinary118_shared_installation_history')
 complete=loader.load(request['installation_stage'],shared,cb)
 cb.same(proof['current_controller'],complete['current_controller'],'official118 uses the exact independently installed controller')
 cb.same(proof['maintenance_cleanup'],complete['maintenance_cleanup'],'same genuine receiver115 maintenance cleanup')
 cb.same(proof['independent_absence'],complete['independent_absence'],'same genuine independent pre-installation absence')
 ready=cb.obj(proof['verifier_ready']);driver=source(cb,DRIVER_TEMPLATE,'ordinary118_original_jvm_operand_rules')
 processes=report['processes'];cb.need(type(processes) is list and len(processes)==6,'complete six production JVM invocations')
 roles=set()
 for row in processes:
  cb.same(set(row),{'kind','gate','argv','inputs','record_path','record'},'one complete observed actual HOST process')
  expected_row=driver.classify(ready,row['argv'],config,request['post_ack_completion_result'])
  cb.same({k:v for k,v in row.items() if k!='record'},expected_row,'all exact original captured JVM operands')
  cb.same(row['record']['path'],row['record_path'],'exact complete JVM result reference')
  value=cb.obj(row['record']);cb.same(set(value),{'argv','exit_code','elapsed_seconds','phone_operations','stdout','stderr'},
   'closed complete production JVM record')
  cb.fields(value,dict(argv=row['argv'],exit_code=0,phone_operations=0),'actual complete successful HOST process')
  cb.same(cb.read_ref(value['stderr']),b'','complete successful original HOST stderr');cb.need(cb.read_ref(value['stdout']),'complete HOST stdout')
  roles.add((row['gate'],row['kind']))
 cb.same(roles,{(gate,kind) for gate in ('recovery-gate-001','recovery-gate-002')
  for kind in ('actual-retained-originals','actual-business-clear','actual-ack')},'both complete gates replayed every production archive')
 return h,proof,report,line['result'],cfg

def inventory_sources(cb,h,input_ref,binding,proof,report,report_ref,cfg):
 objects=[input_ref,binding,proof,report_ref,report,cfg,HISTORY_LOADER,HISTORY_ACCESS_REF,DRIVER_TEMPLATE,WRAPPER_TEMPLATE,COMPLETION_TEMPLATE,
  cb.ref(Path(__file__).resolve()),cb.obj(proof['verifier_ready'])]
 refs=h.refs_in(objects)
 roots={str(Path(proof['result']['path']).parent),str(VERIFY_OUT),str(Path(proof['host_replay_audit']['path']).parent)}
 memberships={}
 for root in sorted(roots):
  members=h.directory_members(root);memberships[root]=members
  for name in members:
   row=h.ref(Path(root)/name)
   if row['path'] in refs:cb.same(refs[row['path']],row,'complete original or HOST replay member remains exact')
   refs[row['path']]=row
 state_ref=h.ref(Path(cfg['session_path'])/'STATE.json')
 cb.same(h.obj(state_ref),h.obj(proof['records']['state_after']),'completed official118 persisted STATE remains unchanged')
 refs[state_ref['path']]=state_ref
 return refs,memberships

def produce(input_ref,cb):
 """Create one immutable index after the genuine full official118 audit."""
 binding=cb.obj(input_ref);h,proof,report,report_ref,cfg=verify_inputs(cb,binding)
 refs,memberships=inventory_sources(cb,h,input_ref,binding,proof,report,report_ref,cfg);inventory={}
 for path,row in sorted(refs.items()):
  raw,identity=h.regular(path);cb.same((len(raw),h.sha(raw)),(row['bytes'],row['sha256']),'complete actual ACK source/raw reference')
  inventory[path]=dict(reference=row,identity=identity)
 h.check_inventory(inventory,memberships);OUT.mkdir(mode=0o700,exist_ok=False)
 return h.put(OUT/'STAGE.json',dict(schema=STAGE_SCHEMA,verified=True,input=input_ref,loader=binding['loader'],
  request=binding['request'],execution=binding['execution'],report=report_ref,proof=report['proof'],inventory=inventory,memberships=memberships,
  phone_operations=0,subprocesses_started=0,historical_replay_repeated=False,current_idle_verified=False,grants_start_or_input_authority=False))

def load(stage_ref,shared,cb):
 stage=cb.obj(stage_ref)
 cb.same(set(stage),{'schema','verified','input','loader','request','execution','report','proof','inventory','memberships',
  'phone_operations','subprocesses_started','historical_replay_repeated','current_idle_verified','grants_start_or_input_authority'},
  'closed complete ordinary118 recovery stage')
 cb.fields(stage,dict(schema=STAGE_SCHEMA,verified=True,loader=cb.ref(Path(__file__).resolve()),phone_operations=0,
  subprocesses_started=0,historical_replay_repeated=False,current_idle_verified=False,grants_start_or_input_authority=False),
  'immutable official118 recovery stage')
 binding=cb.obj(stage['input']);h,proof,report,report_ref,cfg=verify_inputs(cb,binding,shared)
 cb.same(stage['request'],binding['request'],'same full actual recovery request')
 cb.same(stage['execution'],binding['execution'],'same successful original official118 audit execution')
 cb.same(stage['report'],report_ref,'same complete original ACK report');cb.same(stage['proof'],report['proof'],'same complete original ACK proof')
 refs,memberships=inventory_sources(cb,h,stage['input'],binding,proof,report,report_ref,cfg)
 cb.same(stage['memberships'],memberships,'all complete original operation and HOST replay trees remain indexed')
 cb.same(set(stage['inventory']),set(refs),'every source, command, stream and full capture member remains indexed')
 for path,row in refs.items():cb.same(stage['inventory'][path]['reference'],row,'same exact immutable recovery reference')
 h.check_inventory(stage['inventory'],stage['memberships'])
 return copy.deepcopy(proof)
