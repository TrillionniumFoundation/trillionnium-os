"""Fresh host observation and typed phase classification; no standalone entry."""
from pathlib import Path
import copy,time,re

def census(phone,out):
 b=phone.binding;o=phone.operator;g=b['guard'];c=b['dep'].c;origin=b['origin'];state=phone.state
 scope=o.selected_target_scope(state);baseline=b['dep'].r.snapshot(c,o,b['baseline_ref'],origin['state'])
 own_id=state.get('outer_task_observation',{}).get('task_id',-1)
 samples=[];recent_rows=[]
 for index in (1,2):
  label='recovery118-census-'+str(index);folder=c.mkdir(out/label);started=time.monotonic_ns()
  before=clock(phone,folder,'clock-before')
  rc,boot=phone.command(['settings','get','global','boot_count'],label+'-boot-count');g.same((rc,boot),(0,b'84\n'),'actual fixed boot count')
  boot_ref=c.put(folder/'boot-count.txt',boot)
  g.need(before['lower_ms']>1653606038+2000,'original business/outer lease expired with original grace')
  recent,record=o.p.outer_recent.capture(phone,folder,o.m,label,o.p.strict_main_task_ids,scope)
  g.same(o.p.outer_recent.historical_changes(baseline,recent,own_id,scope),[],
   'all protected nonphysical history remains original, except this exact new outer')
  physical=o.physical(phone,folder,label+'-physical',state)
  o.p.require_main_unchanged(origin['state']['main_before_prepare'],physical['snapshot'])
  rc,first=phone.command(['ps','-A','-o','PID,UID,PPID,ARGS'],label+'-processes-first');g.same(rc,0,'complete first process census')
  first_ref=c.put(folder/'processes-first.txt',first);values=g.processes(first)
  helper=None;ps=first
  helper_rows=[row for row in values.values() if o.MAINCLASS in row['args']]
  if helper_rows:
   g.need(len(helper_rows)==1 and helper_rows[0]['pid']==state.get('pid'),'only this new outer may have a helper')
   helper=o.owned.helper_identity(phone,state,folder,o.m,label+'-helper-before')
   rc,ps=phone.command(['ps','-A','-o','PID,UID,PPID,ARGS'],label+'-processes-bracketed');g.same(rc,0,'complete bracketed process census')
   closing=o.owned.helper_identity(phone,state,folder,o.m,label+'-helper-after')
   g.same(helper,closing,'new outer kernel start ticks and complete NUL argv hash bracket')
  rc,sockets=phone.command(['cat','/proc/net/unix'],label+'-sockets');g.same(rc,0,'complete current UNIX socket census')
  resources=g.require_resources(o,origin['state'],state,recent,physical,ps,sockets,helper)
  after=clock(phone,folder,'clock-after');g.need(before['lower_ms']<=after['lower_ms'],'current wave clock ordering')
  row=dict(schema='hepta.885e9c.official118-recovery-census-wave.v1',clock_before=before,clock_after=after,
   boot_count=boot_ref,task_census=record,physical=physical,first_processes=first_ref,
   processes=c.put(folder/'processes.txt',ps),sockets=c.put(folder/'sockets.txt',sockets),resources=resources,
   started_monotonic_ns=started,finished_monotonic_ns=time.monotonic_ns(),physical_history_frozen=False)
  samples.append(c.put(folder/'WAVE.json',row));recent_rows.append(recent)
  if index==1:time.sleep(.2)
 g.same(o.p.outer_recent.historical_changes(recent_rows[0],recent_rows[1],own_id,scope),[],
  'complete current interval preserves protected history')
 return samples

def original_bodies(phone,out):
 b=phone.binding;g=b['guard'];c=b['dep'].c;origin=b['origin'];folder=c.mkdir(out/'originals')
 membership=phone.original_membership();values={}
 for i,(path,row) in enumerate(sorted(b['task_originals'].items())):
  raw=phone.private(path);g.same(raw,c.read_ref(row),'full immutable original body '+path)
  values[path]=c.put(folder/('%03d.bin'%i),raw)
 g.same(len(values),8,'complete eight original task bodies')
 g.same(phone.original_membership(),membership,'full original membership bracket')
 return dict(files=values,membership=membership,original_outcomes_preserved=True)

def clock(phone,out,label):
    c=phone.binding['dep'].c;g=phone.binding['guard']
    rc,raw=phone.command(['cat','/proc/uptime'],label)
    match=re.fullmatch(rb'([0-9]+)\.([0-9]{2}) [0-9]+\.[0-9]{2}\n',raw)
    g.need(rc==0 and match is not None,'complete actual elapsed clock')
    low=int(match[1])*1000+int(match[2])*10
    return dict(raw=c.put(out/(label+'.txt'),raw),lower_ms=low,upper_ms=low+9)

def retained_capture(phone,g,put,out,claim_raw,clear,verifier):
    """Read the original production request/client evidence; never transmit or manufacture a claim."""
    if claim_raw is None:
        g.need(clear is None,'typed Clear without the expected actual retained claim requires separate review')
        return None
    claim=g.decode(claim_raw);identity=phone.binding['identity']
    keys={'schema','task_id','generation','scope_sha256','token_sha256','journal_sha256','request_id','request_record_sha256'}
    g.need(set(claim)==keys and claim['schema']=='hepta.retained-profile-cleanup-claim.v1','retained claim schema differs')
    for k in ('task_id','generation','scope_sha256','token_sha256','journal_sha256'):
        g.need(claim[k]==identity[k],'retained claim identity differs: '+k)
    rid=claim['request_id'];g.need(g.UUID.fullmatch(str(rid)) and g.H.fullmatch(str(claim['request_record_sha256'])),
        'retained claim request binding differs')
    root='files/session-recovery/retained-cleanup-'+rid
    captures={}
    for name in ('request.json','receipt.json','manifest.json','originals.bin'):
        raw=phone.private(root+'/'+name);put(out/('retained-'+name),raw);captures[name]=raw
    request=g.decode(captures['request.json']);receipt=g.decode(captures['receipt.json'])
    g.need(g.sha(captures['request.json'])==claim['request_record_sha256'],'retained request differs from durable claim')
    g.need(request.get('schema')=='hepta.retained-profile-cleanup-request.v1'
        and request.get('journal_sha256')==identity['journal_sha256']
        and request.get('token_sha256')==identity['token_sha256']
        and request.get('manifest_sha256')==g.sha(captures['manifest.json'])
        and request.get('originals_sha256')==g.sha(captures['originals.bin'])
        and request.get('secret_archived') is False and request.get('business_resumed') is False
        and request.get('original_result_rewritten') is False and g.H.fullmatch(str(request.get('request_bytes_sha256'))),
        'actual retained request archive binding differs')
    wire=request.get('request')
    g.need(type(wire) is dict and set(wire)=={'request_id','generation','task_id','display_scope_sha256',
        'profile_target_sha256','started_elapsed_ms','deadline_elapsed_ms'},'closed redacted production wire evidence required')
    for k,v in {'request_id':rid,'generation':g.GEN,'task_id':g.TASK,'display_scope_sha256':identity['scope_sha256'],
                'profile_target_sha256':identity['target_sha256']}.items():
        g.need(wire[k]==v,'retained wire identity differs: '+k)
    g.need(type(wire['started_elapsed_ms']) is int and type(wire['deadline_elapsed_ms']) is int
        and wire['started_elapsed_ms']>identity['expires_elapsed_ms']+2000
        and 0<wire['deadline_elapsed_ms']-wire['started_elapsed_ms']<=10000,'retained original deadline differs')
    g.need(receipt.get('schema')=='hepta.retained-profile-cleanup-client.v1'
        and receipt.get('request_id')==rid and receipt.get('task_id')==g.TASK and receipt.get('generation')==g.GEN
        and receipt.get('journal_sha256')==identity['journal_sha256'],'retained client original identity differs')
    for k,v in {'request_replayed':False,'original_result_rewritten':False,'independent_current_absence_still_required':True,
                'lease_retired':False,'control_session_acknowledged':False}.items():
        g.need(receipt.get(k) is v,'retained client disposition differs: '+k)
    g.need(type(receipt.get('request_bytes_attempted')) is bool and type(receipt.get('finished_elapsed_ms')) is int
        and receipt['finished_elapsed_ms']>=wire['started_elapsed_ms'],'retained client completion fields differ')
    replay=verifier(phone.binding,'business',
        [out/'retained-manifest.json',out/'retained-originals.bin'],out,'actual-retained-originals')
    g.verify_originals_replay(replay,identity)
    success=receipt.get('failure') is None
    if success:
        response=receipt.get('response');g.need(type(response) is dict,'actual retained response required')
        if response.get('schema')=='hepta.retained-profile-cleanup-attempt.v1':
            binding={'request_id':rid,'receipt_sha256':g.sha(captures['receipt.json'])}
            g.verify_retained_client(binding,claim_raw,captures['request.json'],captures['receipt.json'],replay,identity)
        else:
            g.need(response.get('schema') in ('hepta.retained-profile-cleanup-attempt.v2','hepta.retained-profile-cleanup-attempt.v3'),
                'unknown current retained response schema')
            if clear is not None:
                typed=clear.get('replay',{})
                g.need(typed.get('live_only') is True and typed.get('typed_historical_live_receipt_verified') is True,
                    'live retained response requires actual current production live Request/bind/validate')
                originals=g.verify_originals_replay(typed,identity)
                for relative,data in [(g.CLAIM,claim_raw)]+[(root+'/'+n,captures[n]) for n in ('request.json','receipt.json','manifest.json')]:
                    g.need(originals.get(relative[len('files/'):])==dict(bytes=len(data),sha256=g.sha(data)),
                        'typed live original client bytes differ from current private reads')
            # A response alone never admits ACK or another Clear. With no typed
            # receipt the durable claim remains CLAIMED_UNRESOLVED (release only).
    else:
        g.need(type(receipt['failure']) is str and bool(receipt['failure']),'retained failure field differs')
    return dict(request_id=rid,claim=g.ref(out/'retained-claim.json'),
        request=g.ref(out/'retained-request.json'),receipt=g.ref(out/'retained-receipt.json'),
        manifest=g.ref(out/'retained-manifest.json'),originals=g.ref(out/'retained-originals.bin'),
        original_replay=replay,client_success=success,claim_never_replayed=True,
        broker_response_is_current_absence_proof=False,typed_clear_required_for_ack=True)

def idle(phone):
    b=phone.binding;g=b['guard'];c=b['dep'].c;origin=b['origin'];state=phone.state
    phone.gate_number+=1;out=c.mkdir(phone.out/('recovery-gate-%03d'%phone.gate_number))
    phone.private_reads={};phone.private_meta={};phone.path_joins={};phone.clear_membership={};phone.path_gate=out
    def read(path,name,optional=False):
        raw=phone.private(path,optional)
        if raw is not None:c.put(out/name,raw)
        return raw
    current=read(g.CONTROL,'control.json');control=g.decode(current)
    journal=read(g.JOURNAL,'journal.json',True);latch=read(g.LATCH,'latch.json',True)
    for i,path in enumerate(g.ABSENT):g.need(read(path,'absent-%02d.bin'%i,True) is None,'unrelated unresolved barrier '+path)
    pending=phone.list_private('pending');g.need(not pending,'incomplete ACK transaction remains; no new UI input')
    key=phone.private_hash(g.KEY)
    claim=read(g.CLAIM,'retained-claim.json')
    originals=original_bodies(phone,out)
    clear=None;clear_error=None
    try:clear=phone.read_clear(out)
    except Exception as error:
        clear_error=type(error).__name__+': '+str(error)
        c.put(out/'CLEAR-UNVERIFIED.json',dict(error=clear_error,clear_proven=False,automatic_retry=False))
    retained=retained_capture(phone,g,c.put,out,claim,clear,b['verifier'])
    reconciliation=g.reconcile_admission(b,claim,retained)
    archive=None;transition=None;ack=None
    if control.get('status')=='acknowledged_new_session_idle':
        g.need(journal is None and latch is None and clear is not None and clear_error is None,
          'ACK cannot replace complete official Clear and absent original journal')
        ack=phone.capture_ack(current,clear,out);phase='ACKNOWLEDGED'
    else:
        path_proof=None;old=c.read_ref(b['old_control'])
        if control.get('status')=='interrupted':
            relative='files/session-recovery/control-session.json.'+g.sha(old)+'.json'
            archive=read(relative,'archived-control.json')
            records=control.get('startup_recovery',{}).get('preserved_records')
            g.need(type(records) is list and len(records)==1 and type(records[0]) is dict,'exact startup archive identity')
            path_proof=phone.join_private_path(records[0].get('path'),relative,archive)
        transition=g.startup_transition(old,current,latch,archive,path_proof)
        if journal is not None:g.same(journal,c.read_ref(b['old_journal']),'original unresolved journal remains byte exact')
        if clear is not None:
            g.same(clear['archived_current_control_sha256'],g.sha(current),'current pre-ACK control equals complete original CAS input')
            phase='CLEARED' if journal is None else 'ATTEMPTED_UNRESOLVED'
        elif journal is not None and clear_error is None and not state.get('recovery_attempts',{}).get('reconcile'):
            phase='UNRECONCILED'
        else:phase='ATTEMPTED_UNRESOLVED'
    samples=census(phone,out)
    g.same(phone.private(g.CONTROL),current,'controller stable across complete recovery observation')
    g.same(phone.private(g.JOURNAL,True),journal,'journal stable across complete recovery observation')
    g.same(phone.private(g.LATCH,True),latch,'interruption latch stable')
    g.same(phone.private_hash(g.KEY),key,'retained key hash stable without reading its secret body')
    g.same(phone.private(g.CLAIM),claim,'original consumed claim remains byte exact')
    g.same(phone.list_private('pending'),pending,'pending membership unchanged')
    critical=dict(phone.private_reads);phone.critical=critical
    phone.membership_critical=dict(originals=originals['membership'],business=phone.list_private('business'),pending=pending)
    phone.current_critical(critical)
    state['last_recovery_phase']=phase
    value=dict(schema=g.PHASE_SCHEMA,phase=phase,task_id=g.TASK,generation=g.GEN,current_controller=b['current_controller'],
      installation=b['cfg']['installed118'],control=c.ref(out/'control.json'),journal_sha256=None if journal is None else g.sha(journal),
      original8=originals,startup_transition=transition,clear=clear,clear_error=clear_error,ack=ack,samples=samples,
      retained=retained,reconciliation_origin=reconciliation,retained_key_commitment=key,key_body_read=False,
      original_task_outcome_preserved=True,lease_retirement_observed=clear is not None and journal is None,
      control_session_acknowledged=phase=='ACKNOWLEDGED',ordinary_business_admission=False,PHONE_READY=False,
      main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0,automatic_retry=False,
      physical_history_frozen=False,old_control_flags_rewritten_by_host=False)
    state['last_recovery_gate']=c.put(out/'PHASE.json',value)
    return control
