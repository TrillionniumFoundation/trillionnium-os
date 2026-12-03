"""Index one complete, genuine118 installation HOST replay for UI and business.

Loading only revalidates the immutable successful execution, complete proof,
source bindings, raw command trees and file identities. It never runs a JVM,
opens a Phone, obtains a lock, changes an App state, or grants live authority.
"""
from pathlib import Path
import ast,copy,sys,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
OUT=R/'ctrip115-install118-historical-stage-mobilemodels-r1'
VERIFY_OUT=R/'ctrip115-install118-host-verification-mobilemodels-r1'
REQUEST_SCHEMA='hepta.ctrip115.install118.historical-request.v1'
REQUEST_REFS={'installation_result','installation_producer','installation_verifier','carrier_freeze',
 'source_manifest','signed_source_apk','static_receipt','sdk_ready','host_ready','sdk_result','source_freeze'}
INPUT_SCHEMA='hepta.ctrip115.install118.historical-stage-input.v1'
STAGE_SCHEMA='hepta.ctrip115.install118.historical-stage.v1'
PROOF_SCHEMA='hepta.host-ctrip115-installed118.v1'
HISTORY_LOADER=dict(path=str(R/'notes112-recovery114-ack-successor-author-369b-r1/historical_stage.py'),bytes=31318,
 sha256='40b9ae7ce090a5028ad5cf6799b9903f0b8dff9df77b04e51a14e3c079928dd0')
# These are frozen by the author after the final carrier/source map is known.
# Until then this module is a readable, unusable HOST-only draft.
DRIVER_TEMPLATE=None
HISTORY_ACCESS_REF=None
CARRIER_SCHEMA='hepta.fixed118.whole-source-literal-bindings.v1'
CARRIER_FILES={'target','carrier','installer','verifier'}

def source(cb,row,name):
 raw=cb.read_ref(row);m=types.ModuleType(name);m.__file__=row['path'];sys.modules[name]=m
 exec(compile(raw,m.__file__,'exec'),m.__dict__);return m
def normalized(cb,raw,names):
 tree=ast.parse(raw);found={}
 for node in tree.body:
  if isinstance(node,ast.Assign) and len(node.targets)==1 and isinstance(node.targets[0],ast.Name) and node.targets[0].id in names:
   key=node.targets[0].id;cb.need(key not in found,'one explicit metadata assignment')
   found[key]=ast.literal_eval(node.value);node.value=ast.Constant(value=None)
 cb.same(set(found),set(names),'complete closed metadata assignments');return ast.dump(tree,include_attributes=False),found
def bound_source(cb,actual,template,names,wanted):
 a=cb.read_ref(actual).decode();t=cb.read_ref(template).decode()
 av={};tv={}
 for body,found in ((a,av),(t,tv)):
  for n in ast.parse(body).body:
   if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in names:
    key=n.targets[0].id;cb.need(key not in found,'one complete metadata assignment')
    found[key]=(ast.get_source_segment(body,n),ast.literal_eval(n.value))
  cb.same(set(found),set(names),'complete exact metadata set')
 inverse=a
 for key in names:
  cb.same(tv[key][1],None,'reviewed template remains UNBOUND')
  cb.same(av[key][1],wanted[key],'complete metadata binding '+key)
  cb.same(inverse.count(av[key][0]),1,'unique whole metadata segment')
  inverse=inverse.replace(av[key][0],tv[key][0],1)
 cb.same(inverse,t,'whole source bytes except explicit metadata bindings')
def request_shape(cb,value):
 cb.need(type(value) is dict and set(value)==REQUEST_REFS|{'schema'},'closed shared118 installation request')
 cb.same(value['schema'],REQUEST_SCHEMA,'same shared historical118 request schema')
 for key in REQUEST_REFS:cb.read_ref(value[key])
 return value

def host_processes(cb,h,report,policy):
 cb.fields(policy,dict(schema='hepta.install118.closed-host-jvm-policy.v1',historical_absence_only=True,
  current_phone_admission_granted=False),'exact source-bound HOST process policy')
 cb.same(set(policy['prefixes']),{'maintenance116-business','maintenance116-wire','maintenance116-raw','current117-business','current118-business'},
  'five distinct actual116/117/118 JVM roles')
 historical=cb.obj(policy['historical_host_ready']);previous=cb.obj(policy['previous_host_ready']);current=cb.obj(policy['current_host_ready'])
 cb.same(policy['prefixes'],{
  'maintenance116-business':historical['business_argv_prefix'],
  'maintenance116-wire':historical['wire_argv_prefix'],
  'maintenance116-raw':historical['raw_argv_prefix'],
  'current117-business':previous['business_argv_prefix'],
  'current118-business':current['business_argv_prefix']},'every original JVM prefix equals its complete SDK READY')
 driver=source(cb,DRIVER_TEMPLATE,'installation118_pinned_host_operand_rules')
 rows=report['host_processes'];cb.need(type(rows) is list and rows,'complete actual HOST process list')
 counts={name:0 for name in policy['allowed_entries']}
 cb.same(set(counts),set(policy['prefixes']),'same closed process role set')
 for number,row in enumerate(rows,1):
  value=cb.obj(row);cb.same(row['path'],str(VERIFY_OUT/'host-processes'/('%04d.json'%number)),
   'all numbered observed HOST processes')
  cb.fields(value,dict(schema='hepta.install118.observed-host-jvm.v1',number=number,completed=True,exit_code=0,
   timed_out=False,popen_count=1,phone_operations=0,timeout_seconds=60,stdin='DEVNULL',owned_host_timeout_signals=[]),
   'actual complete successful HOST JVM')
  kind=value['kind'];cb.need(kind in counts,'known exact JVM role')
  cb.same(value['argv'][:len(policy['prefixes'][kind])],policy['prefixes'][kind],'full SDK/entry prefix')
  cb.same(driver.classify(policy,value['argv']),(kind,value['inputs']),
   'same exact original operands, byte matches and bounded host-only output paths')
  cb.need(type(value['host_pid']) is int and value['host_pid']>0,'actual owned HOST JVM PID')
  cb.same(cb.read_ref(value['stderr']),b'','complete successful HOST stderr')
  cb.need(cb.read_ref(value['stdout']),'complete successful HOST stdout')
  cb.need(type(value['started_monotonic_ns']) is int and type(value['finished_monotonic_ns']) is int
   and 0<=value['finished_monotonic_ns']-value['started_monotonic_ns']<=61*10**9,'original HOST process interval')
  for operand in value['inputs']:cb.read_ref(operand)
  counts[kind]+=1
 cb.need(all(v>0 for v in counts.values()),'all required complete contracts were actually replayed')
 cb.same(report['host_process_count'],len(rows),'actual full HOST process count')
 cb.same(report['host_process_counts'],counts,'actual roles, never Phone process counts')
 return rows

def verify_inputs(cb,binding,request=None):
 cb.need(type(DRIVER_TEMPLATE)is dict and type(HISTORY_ACCESS_REF)is dict,'UNBOUND final full driver and read-root helper')
 cb.same(set(binding),{'schema','ready','request','request_ref','loader','history_loader','history_access','original_execution','execution'},
  'closed installation stage input')
 cb.fields(binding,dict(schema=INPUT_SCHEMA,ready=True,history_loader=HISTORY_LOADER,history_access=HISTORY_ACCESS_REF),
  'complete successful118 HOST execution binding')
 cb.same(binding['loader'],cb.ref(Path(__file__).resolve()),'exact shared118 stage loader')
 value=request_shape(cb,binding['request']);cb.same(cb.obj(binding['request_ref']),value,'shared canonical request bytes')
 if request is not None:cb.same(value,request,'UI and ordinary share one actual installation request')
 expected=binding['execution'];cb.same(set(expected),{'job_id','request_key','request_digest','producer'},'closed successful full verifier identity')
 access=source(cb,HISTORY_ACCESS_REF,'installation118_explicit_history_access');h=access.load(cb)
 line,identity=h.verify_execution(cb.obj(binding['original_execution']),expected['job_id'],expected['request_digest'],expected['producer'])
 cb.same(identity,dict(expected,input=None),'complete actual retained HOST execution')
 cb.same(set(line),{'passed','result'},'one complete original stdout result');cb.same(line['passed'],True,'actual complete verifier passed')
 report=cb.obj(line['result']);cb.same(line['result']['path'],str(VERIFY_OUT/'RESULT.json'),'fixed full HOST report')
 cb.fields(report,dict(schema='hepta.host118-installation-completion.v1',passed=True,source=expected['producer'],
  verifier=value['installation_verifier'],actual_result=value['installation_result'],phone_operations=0,new_phone_capture=False,
  production_sources_modified=False,install_invocations_by_this_driver=0,current_phone_admission_granted=False,
  business_started=False,denied_effect_attempts=[],historical_context_single_actor=True),'actual complete118 historical replay')
 cb.same(report['proof']['path'],str(VERIFY_OUT/'PROOF.json'),'fixed complete proof output')
 bound_source(cb,expected['producer'],DRIVER_TEMPLATE,('VERIFIER_REF','ACTUAL_RESULT_REF','OUTPUT_DIRECTORY'),
  dict(VERIFIER_REF=value['installation_verifier'],ACTUAL_RESULT_REF=value['installation_result'],OUTPUT_DIRECTORY=str(VERIFY_OUT)))
 policy=cb.obj(report['host_process_policy']);cb.same(policy['current_host_ready'],value['host_ready'],'actual118 complete artifact')
 host_processes(cb,h,report,policy)
 freeze=cb.obj(value['carrier_freeze']);cb.same(set(freeze),{'schema','passed','sources','contract','phone_operations'},'complete literal-binding derivation')
 cb.fields(freeze,dict(schema=CARRIER_SCHEMA,passed=True,phone_operations=0),'reviewed118 source carrier')
 cb.need(type(freeze['sources'])is list and len(freeze['sources'])==4,'four exact literal-bound behavior sources')
 templates={};bound={}
 for item in freeze['sources']:
  name=item['name'];cb.need(name in CARRIER_FILES and name not in templates,'one source per required role')
  templates[name]=item['template'];bound[name]=item['source'];cb.read_ref(item['template']);cb.read_ref(item['source'])
  cb.same(item['whole_source_inverse_equal'],True,'whole binding inverse declared and independently checked below')
 cb.same(set(templates),CARRIER_FILES,'all five installer source dependencies including contract')
 cb.read_ref(freeze['contract'])
 proof=cb.obj(report['proof']);original=cb.obj(value['installation_result'])
 cb.fields(proof,dict(schema=PROOF_SCHEMA,verified=True,task_id=TASK,generation=GEN,result=value['installation_result'],
  producer=value['installation_producer'],source_manifest=value['source_manifest'],signed_apk=value['signed_source_apk'],
  assembly_result=value['static_receipt'],sdk_result=value['sdk_result'],source_freeze=value['source_freeze'],
  original_task_outcome_preserved=True,original_control_preserved=True,original_background_journal_preserved=True,
  all8_task_original_bodies_preserved=True,retained_key_preserved=True,retained_claim_preserved=True,maintenance_code_preserved=True,
  same_signer=True,all32_native_payloads_unchanged=True,full_APK_readback_verified=True,install_invocations=1,
  automatic_retry=False,all_actual_processes_consumed=5,new_phone_capture=False,phone_operations=0,
  current_phone_admission_granted=False,app_persisted_commit=False,journal_retired=False,
  control_session_acknowledged=False,business_started=False,business_qualified=False),'complete actual118 installation proof')
 cb.same(proof['config'],policy['config'],'same complete process policy and installer configuration')
 cb.same(bound['installer'],value['installation_producer'],'one actual118 producer')
 cb.same(bound['verifier'],value['installation_verifier'],'one full118 consumer')
 cb.same(proof['config']['carrier'],bound['carrier'],'one closed118 carrier')
 cb.same(proof['config']['producer_template'],templates['installer'],'whole original installer template')
 bound_source(cb,bound['verifier'],templates['verifier'],('CONTRACT_REF','BOUND_CONFIG','BOUND_PRODUCER_REF'),
  dict(CONTRACT_REF=freeze['contract'],BOUND_CONFIG=proof['config'],BOUND_PRODUCER_REF=bound['installer']))
 operation=Path(value['installation_result']['path']).parent
 cb.same(operation,R/'ctrip115-blocked117-to118-mobilemodels-r1/actual-r1','one fixed actual118 update output')
 bound_source(cb,bound['installer'],templates['installer'],('CARRIER_REF','OUTPUT_DIRECTORY'),
  dict(CARRIER_REF=bound['carrier'],OUTPUT_DIRECTORY=str(operation)))
 wrapper=source(cb,bound['verifier'],'sealed118_pure_installer_wrapper');contract=wrapper.contract()
 carrier=contract.bound_carrier(proof['config']);initial=carrier.inputs()  # complete artifact checks, no JVM or Phone
 cb.same(carrier.ORIGIN_BINDING,proof['origin117_completion'],'complete genuine117 failed-prefix plus successful tail')
 cb.same(initial['artifact'],proof['artifact'],'full actual118 signed/SDK/native/185 artifact join')
 bound_source(cb,bound['carrier'],templates['carrier'],('ORIGIN_BINDING','TARGET_MODULE'),
  dict(ORIGIN_BINDING=proof['origin117_completion'],TARGET_MODULE=bound['target']))
 bound_source(cb,bound['target'],templates['target'],('BOUND_TARGET',),dict(BOUND_TARGET=initial['target'].BOUND_TARGET))
 prior=cb.obj(proof['origin117_completion']['proof']);prior_failed=cb.obj(proof['origin117_completion']['failed_result'])
 prior_tail=cb.obj(proof['origin117_completion']['completion_result'])
 cb.fields(prior,dict(schema='hepta.host-ctrip115-installed117.v1',verified=True,task_id=TASK,generation=GEN),
  'actual historical117 completion is distinct from the failed install prefix')
 cb.same(prior['installation_completion']['readonly_result'],proof['origin117_completion']['completion_result'],'actual owner tail provenance')
 cb.same(prior_failed['ok'],False,'original117 failed result is preserved, never relabeled')
 cb.same(prior_tail['ok'],True,'distinct actual original-owner tail succeeded')
 cb.same(proof['donor_controller'],prior['current_controller'],'actual117 predecessor retained exactly')
 cb.same(policy['origin117_binding'],proof['origin117_completion'],'same complete original117 source chain')
 current_host=cb.obj(value['host_ready'])
 cb.same(current_host,contract.current_host_ready(proof['config']),'whole complete actual118 HOST artifact')
 cb.same(current_host['complete_sdk_import'],value['sdk_ready'],'actual production-only118 SDK import')
 cb.same(current_host['source_manifest'],value['source_manifest'],'same actual compiler source')
 cb.same(cb.read_ref(current_host['actual_compile_result']),cb.read_ref(value['sdk_result']),'full actual SDK compilation bytes')
 cb.fields(original,dict(schema='hepta.blocked117.same-signer-update118.v1',ok=True,source=value['installation_producer'],
  carrier=proof['config']['carrier'],origin_binding=proof['origin117_completion'],target=proof['artifact'],
  phone_inputs=0,activity_launches=0,root_commands=0,private_mutations=0,direct_task_removals=0,signals_sent=0,
  automatic_retry=False,install_dispatch_attempted=True,install_invocations=1,business_started=False,
  physical_history_frozen=False,app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,
  operation_lock_acquired=True,source_phase='117_startup_interrupted',expected_post_phase='same_preserved_blocked_bytes'),
  'actual single same-signer117-to118 PM update')
 cb.same(original['before_installation']['current_controller'],proof['donor_controller'],'actual before117 complete identity')
 cb.same(original['after_installation']['current_controller'],proof['current_controller'],'actual after118 complete identity')
 cb.same(original['install_claim'],proof['host_claim'],'actual separate118 once claim')
 cb.same(original['host_state_before'],original['host_state_after'],'original task state unchanged')
 cb.same(original['original_install_claim_before'],original['original_install_claim_after'],'original spent117 claim unchanged')
 cb.same(report['original_shell_command_count'],proof['all_actual_shell_commands_consumed'],'all actual captured reads consumed')
 cb.same(len(original['shell_commands']),proof['all_actual_shell_commands_consumed'],'full actual shell journal')
 cb.same(report['original_process_count'],5,'five actual PM/signature/readback processes');cb.same(len(original['processes']),5,'full actual process set')
 cb.fields(proof['origin'],dict(verified=True,task_id=TASK,generation=GEN,archive_commands_consumed=37,census_commands_consumed=68,
  phone_operations=0,current_phone_admission_granted=False,historical_resource_absence_claimed=False),'original115 history only')
 for key in ('maintenance_cleanup','independent_absence'):
  item=proof[key];cb.fields(item,dict(verified=True,task_id=TASK,generation=GEN,phone_operations=0,
   actual_phone_capture_replayed=True,independent_resources_absent=True,current_absence_at_recorded_interval_only=True,
   app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,business_started=False),'historical115 maintenance receiver')
  cb.fields(item['current_controller'],dict(version_code=115),'real historical receiver remains115')
 cb.fields(proof['donor_controller'],dict(version_code=117),'actual predecessor version')
 cb.fields(proof['current_controller'],dict(version_code=118),'actual current version')
 cb.same(proof['independent_absence']['maintenance_cleanup_proof'],proof['maintenance_cleanup'],'same retained attempt')
 cb.same(proof['current_request']['current_controller'],proof['current_controller'],'actual118 Request eligibility')
 cb.fields(proof['current_request'],dict(verified=True,phone_operations=0,current_phone_absence_proven=False,
  app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,business_started=False),'Request is not later official Clear')
 return h,proof,report,line['result'],original,freeze,policy

def inventory_sources(cb,h,input_ref,binding,proof,report,report_ref,original,freeze,policy):
 objects=[input_ref,binding,proof,report_ref,report,original,freeze,policy,DRIVER_TEMPLATE,HISTORY_LOADER,HISTORY_ACCESS_REF,
  cb.ref(Path(__file__).resolve()),cb.obj(binding['request']['host_ready']),cb.obj(binding['request']['sdk_ready'])]
 # The complete successful consumer checked each command. Index those original
 # operation trees, plus every generated HOST replay that the proof references.
 roots={str(Path(proof['result']['path']).parent),str(VERIFY_OUT),proof['host_replay_directory'],
  str(Path(proof['original_archive']['path']).parent),str(Path(proof['historical_census']['path']).parent),
  str(Path(proof['maintenance_cleanup']['actual_preflight']['path']).parent),
  str(Path(proof['maintenance_cleanup']['capture_result']['path']).parent),
  str(Path(proof['independent_absence']['capture_result']['path']).parent)}
 for key in ('failed_result','completion_result','proof'):
  row=proof['origin117_completion'][key];objects.append(cb.obj(row));roots.add(str(Path(row['path']).parent))
 for key in ('original_archive','historical_census'):objects.append(cb.obj(proof[key]))
 for key in ('maintenance_cleanup','independent_absence'):
  objects.append(cb.obj(proof[key]['capture_result']))
 objects.append(cb.obj(proof['maintenance_cleanup']['actual_preflight']))
 for row in report['host_processes']:
  process=cb.obj(row);objects.append(process)
  for item in process['inputs']:
   parent=Path(item['path']).parent
   if parent.parent==Path(policy['historical_output_parent']):roots.add(str(parent))
   elif parent.parent.name=='installation' and parent.parent.parent.name.startswith('verify-'):
    roots.add(str(parent.parent.parent))
 refs=h.refs_in(objects);memberships={}
 for root in sorted(roots):
  cb.need(root.startswith(str(R)+'/') and Path(root).resolve()==Path(root),'canonical complete original operation tree')
  members=h.directory_members(root);memberships[root]=members
  for name in members:
   row=h.ref(Path(root)/name)
   if row['path'] in refs:cb.same(refs[row['path']],row,'one exact original member reference')
   refs[row['path']]=row
 # The old host STATE is a preserved object, not a same-JSON substitute.
 row=original['host_state_after'];raw,identity=h.regular(row['path'])
 cb.same((len(raw),h.sha(raw)),(row['bytes'],row['sha256']),'original115 STATE bytes')
 for old,new in (('device','st_dev'),('inode','st_ino'),('uid','st_uid'),('mode','st_mode'),
                 ('links','st_nlink'),('mtime_ns','st_mtime_ns'),('ctime_ns','st_ctime_ns')):
  cb.same(row[old],identity[new],'original115 STATE stable descriptor')
 refs[row['path']]={key:row[key] for key in ('path','bytes','sha256')}
 return refs,memberships

def produce(input_ref,cb):
 binding=cb.obj(input_ref);h,proof,report,report_ref,original,freeze,policy=verify_inputs(cb,binding)
 refs,memberships=inventory_sources(cb,h,input_ref,binding,proof,report,report_ref,original,freeze,policy)
 inventory={}
 for path,row in sorted(refs.items()):
  raw,identity=h.regular(path);cb.same((len(raw),h.sha(raw)),(row['bytes'],row['sha256']),'complete original or source reference')
  inventory[path]=dict(reference=row,identity=identity)
 h.check_inventory(inventory,memberships);OUT.mkdir(mode=0o700,exist_ok=False)
 return h.put(OUT/'STAGE.json',dict(schema=STAGE_SCHEMA,verified=True,input=input_ref,loader=binding['loader'],
  request=binding['request'],request_ref=binding['request_ref'],execution=binding['execution'],report=report_ref,proof=report['proof'],
  inventory=inventory,memberships=memberships,phone_operations=0,subprocesses_started=0,
  historical_replay_repeated=False,current_idle_verified=False,grants_start_or_input_authority=False))

def load(stage_ref,value,helpers):
 cb=helpers;stage=cb.obj(stage_ref)
 cb.same(set(stage),{'schema','verified','input','loader','request','request_ref','execution','report','proof',
  'inventory','memberships','phone_operations','subprocesses_started','historical_replay_repeated',
  'current_idle_verified','grants_start_or_input_authority'},'closed complete shared118 installation stage')
 cb.fields(stage,dict(schema=STAGE_SCHEMA,verified=True,request=value,loader=cb.ref(Path(__file__).resolve()),
  phone_operations=0,subprocesses_started=0,historical_replay_repeated=False,current_idle_verified=False,
  grants_start_or_input_authority=False),'historical index grants no phone admission')
 binding=cb.obj(stage['input']);h,proof,report,report_ref,original,freeze,policy=verify_inputs(cb,binding,value)
 for key in ('execution','request_ref'):cb.same(stage[key],binding[key],'same immutable installation stage '+key)
 cb.same(stage['report'],report_ref,'same complete genuine HOST result');cb.same(stage['proof'],report['proof'],'same complete genuine proof')
 refs,memberships=inventory_sources(cb,h,stage['input'],binding,proof,report,report_ref,original,freeze,policy)
 cb.same(stage['memberships'],memberships,'every complete original operation tree remains unchanged')
 cb.same(set(stage['inventory']),set(refs),'all source and raw original references are indexed')
 for path,row in refs.items():cb.same(stage['inventory'][path]['reference'],row,'same complete original file reference')
 h.check_inventory(stage['inventory'],stage['memberships'])
 return copy.deepcopy(proof)
