"""Authored protocol fixtures; never phone results or model measurements."""
import json,sys
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'src'))
import mobi047_evidence248 as m

def enc(v): return json.dumps(v,ensure_ascii=False,separators=(',',':')).encode()
def reference(path,raw): return dict(path=m.PRIVATE+path,bytes=len(raw),sha256=m.sha(raw))
def pins(): return dict(source_commit=m.SOURCE,model_manifest_sha256=m.MODEL,runtime_manifest_sha256=m.RUNTIME)
def base(schema,t,bound=True):
    return dict(schema=schema,task_id=t['task_id'],worker_generation=t['worker_generation'],app_uid=10481,
        logical_task_generation=t['logical_task_generation'],display_id=t['display_id'] if bound else 0,
        display_lease_sha256=t['display_lease_sha256'] if bound else None)

def fixture(rounds=2,started=True):
    t=dict(task_id='a'*32,worker_generation='b'*32,logical_task_generation='c'*32,display_id=556)
    owner='在测试应用读取当前页面，不发送消息、不购买。'; generation='11111111-2222-4333-8444-555555555555'
    owner_sha=m.sha(owner.encode()); fields=[t['task_id'],owner_sha,generation,str(t['display_id'])]
    lease=('hepta.mobi047.display-binding.v1\n'+''.join(str(len(x))+':'+x+'\n' for x in fields)).encode()
    t['display_lease_sha256']=m.sha(lease)
    pending=base('hepta.mobi047.app-task-pending.v1',t,False)
    pending.update(scope_token='d'*32,automatic_retry=False,automatic_restart=False,external_model_used=False)
    files={'mobi047-task-pending.json':enc(pending)}
    bundle=dict(task_id=t['task_id'],worker_generation=t['worker_generation'],
        logical_task_generation=t['logical_task_generation'],files=files,requests={})
    binding=dict(expected_profile=m.PROFILE,compute='npu',instruction=owner,runtime_sha256='e'*64,
        expected_runtime=dict(schema='hepta.local-runtime.v2',model_profile=m.PROFILE,compute='npu',context_tokens=8192,threads=4),
        routing_explicit_original={'fixture':True},routing_model_original=None,run_directories_before=['0'*32])
    general_owner=enc(dict(schema='hepta.general-app-task.v1',task_id=t['task_id'],generation=generation,
        owner=owner,owner_sha256=owner_sha,runtime_config_sha256=binding['runtime_sha256'],runtime_generation='fixture-runtime',
        model_profile=m.PROFILE,compute='npu',external_model_allowed=False))
    identity=dict(task_id=t['task_id'],worker_generation=t['worker_generation'],scope_token='d'*32,app_uid=10481,
        app_pid=31900,app_start_ticks=90,leader_pid=32000,leader_start_ticks=100,pgid=32000,
        boot_id='aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee')
    if started: add_launch(t,files,identity)
    requests=[]; models={}; observations={}; done=[]
    for index in range(rounds):
        request,model,observation,frame=add_request(t,bundle,index,lease,general_owner,owner,generation)
        requests.append(request); models[model['model_run_id']]=model; observations[model['observation_id']]=observation; done.append(frame)
    return finish_fixture(t,bundle,binding,general_owner,models,observations,requests,done,identity,started)

def add_launch(t,files,identity):
    launch=base('hepta.mobi047.app-launch.v1',t)
    launch.update(argv=['/data/app/fixture/lib/arm64/libhepta_mobi047_runner.so','--hepta-mobi047-task-v1',m.PRIVATE+'files',
        t['worker_generation'],t['task_id'],'31900','10481',str(t['display_id']),t['display_lease_sha256'],'8192','250000'],
        task_timeout_is_not_deadline_extension=True,model_manifest_sha256=m.MODEL,text_subset_members=43,
        runtime_manifest_sha256=m.RUNTIME,worker_sha256=m.WORKER,complete_ram_peak_measured=False)
    files.update({'app-launch.json':enc(launch),'worker-generation.identity':
        ('hepta.worker-generation.v1\n'+''.join(k+'='+str(v)+'\n' for k,v in identity.items())).encode()})

def add_request(t,bundle,index,lease,general_owner,owner,generation):
    rid=format(index+1,'032x'); oid=format(index+100,'032x'); seq=index+1
    observation=enc(dict(schema='hepta.general-app-observation.v1',task_id=t['task_id'],generation=generation,
        observation_id=oid,display_id=t['display_id'],owner_sha256=m.sha(owner.encode()),complete=True,image_captured=False))
    prompt=enc(dict(owner=owner,observation_id=oid,fixture_only=True)); output=enc(dict(action='wait',milliseconds=100,reason='fixture'))
    f={'prompt.txt':prompt,'system.txt':b'Local test instructions.','grammar.gbnf':b'root ::= "fixture"\n',
       'observation.json':observation,'owner.txt':owner.encode(),'display-lease.txt':lease,'raw.txt':output,
       'formatted-prompt.txt':b'formatted fixture prompt','input-ids.json':b'[1,2,3]'}
    submitted=100000000000+index*5000000000; deadline=submitted+85000000000
    pending=base('hepta.mobi047.app-request-pending.v1',t)
    pending.update(request_id=rid,request_sequence=seq,original_request_submitted_monotonic_ns=submitted,
        original_request_deadline_monotonic_ns=deadline,original_task_deadline_elapsed_ms=300000,model_output_dispatched=False)
    f['app-pending.json']=enc(pending)
    request=dict(schema=m.CONTROL,op='run',task_id=t['task_id'],worker_generation=t['worker_generation'],request_id=rid,
        request_sequence=seq,observation_sha256=m.sha(observation),grammar_sha256=m.sha(f['grammar.gbnf']),display_id=t['display_id'],
        display_lease_sha256=t['display_lease_sha256'],prompt_sha256=m.sha(prompt),system_sha256=m.sha(f['system.txt']),max_tokens=256,timeout_ms=80000)
    f['app-run.json']=enc(request)
    native=dict(request); native.pop('op'); native.update(schema=m.REQUEST,**pins(),app_uid=10481,worker_pid=32000,
        context_tokens=8192,context_checkpoints=0,formatted_prompt_sha256=m.sha(f['formatted-prompt.txt']),input_ids_sha256=m.sha(f['input-ids.json']),
        total_prompt_tokens=3,prompt_tokens_evaluated=3,generated_tokens=12,raw_sha256=m.sha(output),ttft_ms=20,prompt_ms=10,decode_ms=100,
        inference_complete=True,request_committed=True,native_action_authorized=False,all_input_fds_unchanged=True,
        model_fds_unchanged=True,runtime_fds_unchanged=True,prompt_truncated=False,prompt_cache_reused=False)
    f['receipt.json']=enc(native); relative='files/runs/'+t['worker_generation']+'/requests/'+rid+'/'
    return seal_request(t,bundle,seq,rid,oid,f,relative,submitted,deadline,general_owner,observation)

def seal_request(t,bundle,seq,rid,oid,f,relative,submitted,deadline,general_owner,observation):
    app=base('hepta.mobi047.app-request.v1',t)
    app.update(request_id=rid,request_sequence=seq,native_receipt=reference(relative+'receipt.json',f['receipt.json']),
        original_inputs=[reference(relative+n,f[n]) for n in m.INPUTS],native_outputs=[reference(relative+n,f[n]) for n in m.OUTPUTS],
        original_request_deadline_monotonic_ns=deadline,accepted_monotonic_ns=submitted+1000000000,native_contract_valid=True,
        worker_retained_for_same_task=True,generation_cleanup_proven=False,external_model_used=False,model_output_dispatched=False)
    f['app-receipt.json']=enc(app); delivery=base('hepta.mobi047.app-request-delivery.v1',t)
    delivery.update(request_id=rid,app_receipt=reference(relative+'app-receipt.json',f['app-receipt.json']),success_admitted=True,
        model_output_dispatched=False,business_completion_verified=False); f['app-delivery.json']=enc(delivery)
    bundle['requests'][rid]=dict(task_bundle=bundle,request_id=rid,relative=relative,files=f,
        general_owner_raw=general_owner,general_observation_raw=observation)
    row=dict(request_id=rid,request_sequence=seq,accepted=True,app_receipt=reference(relative+'app-receipt.json',f['app-receipt.json']),
        delivery=reference(relative+'app-delivery.json',f['app-delivery.json']))
    model=dict(schema='hepta.general-app-model-response.v1',task_id=t['task_id'],observation_id=oid,model_run_id=rid,
        runtime_generation='fixture-runtime',model_profile=m.PROFILE,image_captured=False,image_sha256=None,external_model_used=False,
        prompt_sha256=m.sha(f['prompt.txt']),prompt_utf8_bytes=len(f['prompt.txt']),grammar_sha256=m.sha(f['grammar.gbnf']),
        model_maximum_tokens=256,raw=f['raw.txt'].decode())
    frame=dict(schema=m.CONTROL,op='done',task_id=t['task_id'],worker_generation=t['worker_generation'],request_id=rid,request_sequence=seq,
        status='completed',receipt_sha256=m.sha(f['receipt.json']),raw_sha256=m.sha(f['raw.txt']),prompt_tokens=3,generated_tokens=12)
    return row,model,observation,frame

def generation_cleanup(t,files,identity,first,last):
    prefix='files/runs/'+t['worker_generation']+'/'
    value=dict(identity,schema='hepta.worker-generation.app-cleanup.v1',identity_file=m.PRIVATE+prefix+'worker-generation.identity',
        identity_sha256=m.sha(files['worker-generation.identity']),direct_process_exit_observed=True,
        finisher_submitted_monotonic_ns=first,finisher_deadline_monotonic_ns=last,helper_finalization_reserve_ns=1500000000,
        cleanup_nonce='f'*32,submitted_monotonic_ns=first+100000000,deadline_monotonic_ns=first+4100000000,
        helper_started=True,helper_exit_observed=True,helper_exit_code=0,helper_force_destroy_sent=False,helper_currently_alive=False,
        cleanup_known=True,descendant_force_known=True,descendant_force_used=False,generation_unforced=True,
        scope='pinned_sdk_inheriting_process_group_and_generation_markers',escaped_sessions_proven_absent=False,automatic_retry=False,error=None)
    native=dict(identity,schema='hepta.worker-generation.cleanup.v1',identity_sha256=value['identity_sha256'],cleanup_nonce=value['cleanup_nonce'],
        helper_uid=10481,helper_parent_pid=31900,helper_pid=32001,helper_start_ticks=101,helper_pgid=31900,
        started_monotonic_ns=first+100000000,ended_monotonic_ns=first+400000000,deadline_monotonic_ns=value['deadline_monotonic_ns'],
        scan_complete=True,cleanup_known=True,pidfd_supported=True,group_presence_probe_used=True,numeric_pid_signal_used=False,
        group_signal_used=False,sdk_called=False,worker_started=False,failure='none',remaining_owned_count=0,unknown_count=0,
        escaped_generation_count=0,group_presence_probe_signal=0,scans=2,empty_readbacks=2,targets=[],term_attempts=0,kill_attempts=0)
    native['group_presence_observations']=[dict(pgid=32000,monotonic_ns=first+n,result=-1,errno=3) for n in (200000000,300000000)]
    value['native_cleanup']=native
    return value

def native_terminal(t,files,requests,done):
    native=dict(schema=m.TERMINAL,task_id=t['task_id'],worker_generation=t['worker_generation'],status='closed',error='',
        app_uid=10481,worker_pid=32000,display_id=t['display_id'],display_lease_sha256=t['display_lease_sha256'],**pins(),
        last_request_sequence=len(requests),request_in_flight=False,external_model_used=False,requests_completed=len(requests),
        runtime_joined=True,exit_code=0,context_checkpoints=0,minimum_system_available_bytes=2000000000,maximum_child_pss_bytes=0,
        child_pss_readable=False,memory_samples=3,dsp_attributed_bytes_measured=False,memory_threshold_is_not_peak_memory_proof=True,
        automatic_retry=False,automatic_resume=False,native_action_authorized=False)
    files['mobi047-terminal.json']=enc(native); files['memory.ndjson']=b'{"fixture_only":true}\n'
    ready=dict(schema=m.CONTROL,op='ready',task_id=t['task_id'],worker_generation=t['worker_generation'],pid=32000,
        app_uid=10481,display_id=t['display_id'],display_lease_sha256=t['display_lease_sha256'],context_tokens=8192,**pins(),
        trained_top_k=8,bank=256,batch=512,ubatch=128,context_checkpoints=0,cache_slots=8,prompt_cache_ram_mib=0,
        minimum_available_bytes=1610612736,scope_entered=True)
    terminal=dict(schema=m.CONTROL,op='terminal',task_id=t['task_id'],worker_generation=t['worker_generation'],status='closed',
        error='',receipt_sha256=m.sha(files['mobi047-terminal.json']))
    files['control.ndjson']=b''.join(enc(row)+b'\n' for row in [ready]+done+[terminal])

def finish_fixture(t,bundle,binding,owner,models,observations,requests,done,identity,started):
    files=bundle['files']; prefix='files/runs/'+t['worker_generation']+'/'
    first=500000000000; last=first+44000000000
    if started: native_terminal(t,files,requests,done)
    worker=base('hepta.mobi047.app-worker-terminal.v1',t,started)
    worker.update(process_started=started,direct_process_exit_observed=started,exit_code=0 if started else None,cleanup_known=True,
        native_terminal_valid=started,failure=None,
        native_terminal=reference(prefix+'mobi047-terminal.json',files['mobi047-terminal.json']) if started else None,
        native_memory=reference(prefix+'memory.ndjson',files['memory.ndjson']) if started else None,
        control_trace=reference(prefix+'control.ndjson',files['control.ndjson']) if started else None,
        generation_cleanup=generation_cleanup(t,files,identity,first,last) if started else None,
        finisher_submitted_monotonic_ns=first,finisher_deadline_monotonic_ns=last,automatic_retry=False,external_model_used=False)
    files['mobi047-worker-terminal.json']=enc(worker)
    aggregate=base('hepta.mobi047.app-task-terminal.v1',t,started)
    aggregate.update(original_pending=reference('files/runs/'+t['logical_task_generation']+'/mobi047-task-pending.json',files['mobi047-task-pending.json']),
        worker_terminal=reference(prefix+'mobi047-worker-terminal.json',files['mobi047-worker-terminal.json']),requests=requests,memory_samples=[],
        process_started=started,process_exit_observed=started,actual_exit_code=0 if started else None,cleanup_known=True,
        native_contract_valid=bool(started and requests),business_completion_verified=False,external_model_used=False,
        automatic_retry=False,automatic_restart=False,cross_task_reuse=False,full_ram_peak_measured=False,
        finisher_submitted_monotonic_ns=first,finisher_deadline_monotonic_ns=last)
    files['mobi047-task-terminal.json']=enc(aggregate)
    check=dict(task_id=t['task_id'],display_id=t['display_id'],model_run_ids=list(models),model_rounds=len(models),
        model_cleanup=dict(cleanup_known=True,process_started=started,process_exit_observed=started,exit_code=0 if started else None,
        generation=t['worker_generation'],task_id=t['task_id'],receipt_valid=bool(started and requests),receipt_sha256=m.sha(files['mobi047-task-terminal.json'])))
    return dict(task=t,bundle=bundle,binding=binding,owner=owner,models=models,observations=observations,check=check)
