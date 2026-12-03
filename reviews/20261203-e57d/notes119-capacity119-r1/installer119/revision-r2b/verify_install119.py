"""Complete pure-HOST replay of an actual normal118→119 once-only update.

Every original guarded shell read and all five external processes are consumed.
The original official118 ACK is historical proof; this updater creates no new
ACK, no control session, no UI input and no live ordinary execution authority.
"""
from pathlib import Path
import copy,hashlib,json,os,stat,sys,types,uuid
CONTRACT_REF=None
PRODUCER_REF=None
_SOURCES={}

def bootstrap(row,name):
    if not(type(row)is dict and set(row)=={'path','bytes','sha256'}):raise ValueError('UNBOUND whole119 replay source')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256']) and
        all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('actual complete119 source changed')
    key=(row['path'],row['sha256'],name)
    if not all(old==key for old in _SOURCES if old[2]==name):raise ValueError('one exact119 replay source per alias')
    if key not in _SOURCES:
        if name in sys.modules:raise ValueError('119 source alias already belongs to another module')
        m=types.ModuleType(name);m.__file__=str(p);exec(compile(raw,str(p),'exec'),m.__dict__)
        _SOURCES[key]=(m,{k:(v,v.__code__)for k,v in vars(m).items()if isinstance(v,types.FunctionType)and v.__module__==name})
    m,old=_SOURCES[key]
    current={k:(v,v.__code__)for k,v in vars(m).items()if isinstance(v,types.FunctionType)and v.__module__==name}
    if not(m.__file__==str(p)and m.__name__==name and sys.modules.get(name,m)is m and set(current)==set(old)
        and all(current[k][0]is v[0]and current[k][1]is v[1]for k,v in old.items())):
        raise ValueError('119 complete replay source or code identity changed')
    return m


def untimed(context,value):
    """Only this producer's explicitly recorded HOST clock fields are variable."""
    c=context['c'];value=context['k'].expand(c,value)
    def visit(v):
        if type(v)is dict:
            out={k:visit(w)for k,w in v.items()}
            if out.get('schema')=='hepta.normal119.absence-wave.v1':
                del out['started_monotonic_ns'];del out['finished_monotonic_ns']
            if out.get('schema')=='hepta.normal119.two-wave-admission.v1':del out['last_host_monotonic_ns']
            return out
        return[visit(w)for w in v]if type(v)is list else v
    return visit(value)


def pair_identity(context,reference):
    c=context['c'];pair=c.obj(reference)
    c.fields(pair,dict(schema='hepta.normal119.two-wave-admission.v1',all_owned_resources_absent=True,
        physical_history_frozen=False,independent_observations=2),'actual complete two-wave resource absence')
    c.same(len(pair['waves']),2,'exact two independent waves')
    waves=[c.obj(row)for row in pair['waves']]
    for wave in waves:
        a,b=wave['started_monotonic_ns'],wave['finished_monotonic_ns']
        c.need(type(a)is int and type(b)is int and 0<a<=b,'actual complete monotonic wave interval')
        clock=wave['clock'];c.need(type(clock['lower_ms'])is int and clock['upper_ms']==clock['lower_ms']+9,
            'actual original 10ms phone clock interval')
    c.need(waves[1]['started_monotonic_ns']>=waves[0]['finished_monotonic_ns']+200_000_000,
        'actual recorded waves independently spaced')
    c.same(pair['last_host_monotonic_ns'],waves[-1]['finished_monotonic_ns'],'freshness starts at complete last wave')
    c.same(pair['last_phone_clock'],waves[-1]['clock'],'freshness uses exactly the last full phone sample')
    return pair


def verify_result(result_ref):
    k=bootstrap(CONTRACT_REF,'normal119_complete_contract');x=k.load();x['k']=k;c=x['c'];o=x['o'];a=x['api'];dep=x['dep']
    r=c.obj(result_ref);root=Path(result_ref['path']).parent
    c.same(str(root),str(k.ROOT/'actual-r1'),'one original actual119 execution result')
    c.same(Path(result_ref['path']).name,'RESULT.json','one complete terminal result')
    wanted=set(('schema ok source contract inputs target helper_derivation phone_inputs activity_launches root_commands '
        'private_mutations direct_task_removals signals_sent automatic_retry install_dispatch_attempted install_invocations '
        'clear_invocations ack_invocations business_started original118_recovery_retained operation_lock_acquired '
        'physical_history_frozen processes historical_cleanup_replay original_failed_update_replay host_before before_installation before_custody '
        'before_private before_control target_apk_object admission admission_clock admission_host_monotonic_ns '
        'preclaim_freshness install_claim dispatch_freshness install after_installation post_absence after_custody '
        'after_private after_control host_after shell_commands').split())
    c.same(set(r),wanted,'closed complete successful119 journal; no ignored failure/unknown fields')
    c.fields(r,dict(schema='hepta.normal118.same-signer-update119.v1',ok=True,source=PRODUCER_REF,
        contract=CONTRACT_REF,inputs=x['inputs'],target=dep.artifact,helper_derivation=x['derivation'],phone_inputs=0,
        activity_launches=0,root_commands=0,private_mutations=0,direct_task_removals=0,signals_sent=0,
        automatic_retry=False,install_dispatch_attempted=True,install_invocations=1,clear_invocations=0,
        ack_invocations=0,business_started=False,original118_recovery_retained=True,operation_lock_acquired=True,
        physical_history_frozen=False),'actual single normal118-to119 update and effect boundary')
    c.need(type(r['processes'])is list and len(r['processes'])==5,'all five actual APK/PM/signature processes')
    author=c.obj(x['inputs']['author_manifest'])
    c.same(c.read_ref(PRODUCER_REF),k.metadata_bind(c,c.read_ref(author['files']['install119.py']),dict(CONTRACT_REF=CONTRACT_REF)),
        'complete executed119 producer metadata inverse')
    c.same(c.regular(Path(__file__).resolve()),k.metadata_bind(c,c.read_ref(author['files']['verify_install119.py']),
        dict(CONTRACT_REF=CONTRACT_REF,PRODUCER_REF=PRODUCER_REF)),'complete actual119 consumer metadata inverse')
    c.same(r['host_before'],r['host_after'],'all old HOST state and claim objects preserved across PM')
    c.same(r['host_after'],k.host_snapshot(x),'old completed lifetime and claim artifacts still exact')
    rows=a.command_index(c,root);c.same(rows,r['shell_commands'],'every actual compact shell command and full streams')
    parent=k.ROOT/'host-replays';parent.mkdir(mode=0o700,exist_ok=True)
    st=parent.lstat();c.need(parent.resolve()==parent and stat.S_ISDIR(st.st_mode) and st.st_uid==1000
        and stat.S_IMODE(st.st_mode)==0o700,'private canonical HOST replay parent')
    audit=c.mkdir(parent/('verify-'+uuid.uuid4().hex));work=c.mkdir(audit/'update')
    historic=k.replay_cleanup(x,c.mkdir(audit/'historical-cleanup'))
    c.same(historic,c.obj(r['historical_cleanup_replay']),'original full cleanup journal consumed again without phone IO')
    prefix=k.replay_failed_prefix(x,c.mkdir(audit/'original-failed-prefix'),historic)
    c.same(prefix,c.obj(r['original_failed_update_replay']),
        'complete original zero-PM failure retained and replayed, without requiring the now-spent claim to be absent')
    data=a.data_phone(c,o,work,copy.deepcopy(x['state']),rows);data.process_position=0
    def extra(argv,label,purpose,timeout=90):
        i=data.process_position;c.need(i<len(r['processes']),'actual119 external process journal exhausted');data.process_position+=1
        if purpose=='verify-installed-signature':argv=argv[:-1]+[str(root/(label.replace('-signature','-full-apk')+'.process.stdout'))]
        row=r['processes'][i];return a.process_replay(dep,row,argv,label,purpose,root,data.position),row
    before=a.installed(data,dep,work,'before',118,extra)
    c.same(before['current_controller'],x['baseline']['verification']['current_controller'],'exact real118 installed origin')
    bc=k.private_custody(x,data,c.mkdir(work/'before-custody'))
    bp,bmap=k.preserve(x,data,work,'before');control_before=k.idle_control(x,data,work,'before')
    pair=k.absence_pair(x,data,work,'admission');admission_clock=k.clock(x,data,work,'admission-clock')
    raw,install=extra(o.ADB+['install','-r','--no-streaming',dep.artifact['signed_apk']['path']],'install119','install119',180)
    c.need(raw.splitlines() and raw.splitlines()[-1]==b'Success','actual single PM119 Success')
    after=a.installed(data,dep,work,'after',119,extra)
    post=k.absence_pair(x,data,work,'post-install')
    ac=k.private_custody(x,data,c.mkdir(work/'after-custody'))
    ap,amap=k.preserve(x,data,work,'after');control_after=k.idle_control(x,data,work,'closing')
    c.same(data.position,len(rows),'all actual119 read commands consumed exactly once')
    c.same(data.process_position,5,'all five actual119 external processes consumed exactly once')
    for name,value in(('before_installation',before),('after_installation',after),('before_custody',bc),('after_custody',ac),
                     ('before_private',bp),('after_private',ap),('before_control',control_before),('after_control',control_after)):
        c.same(k.expand(c,r[name]),k.expand(c,value),'entire actual and reparsed update evidence '+name)
    c.same(bmap,amap,'all private run/task/settings/archive content and permissions unchanged')
    c.same(c.read_ref(control_before['control']['body']),c.read_ref(control_after['control']['body']),
        'same complete acknowledged control bytes preserved')
    admission=pair_identity(x,r['admission']);post_actual=pair_identity(x,r['post_absence'])
    c.same(untimed(x,admission),untimed(x,pair),'complete original admission observations and guards')
    c.same(untimed(x,post_actual),untimed(x,post),'complete original post-install observations and guards')
    c.same(k.expand(c,r['admission_clock']),k.expand(c,admission_clock),'actual final pre-PM phone clock bytes')
    point=r['admission_host_monotonic_ns'];c.need(type(point)is int and point<=install['started_monotonic_ns'],
        'the durable claim is prepared before the actual PM dispatch')
    c.same(r['preclaim_freshness'],a.fresh_dispatch(admission,admission_clock,point),'complete1500ms preclaim bound')
    c.same(r['dispatch_freshness'],a.fresh_dispatch(admission,admission_clock,install['started_monotonic_ns']),
        'complete1500ms dispatch bound includes all fsyncs and is never reset')
    c.need(c.obj(post_actual['waves'][0])['started_monotonic_ns']>=install['finished_monotonic_ns'],
        'fresh post-install absence actually follows completed PM')
    c.same(r['install'],install,'one actual same-signer update operation')
    claim=r['install_claim'];c.same(claim['path'],str(k.claim_path(x)),'one deterministic new119 claim')
    c.same(c.obj(claim),dict(schema='hepta.normal118.update119.once-claim.v1',serial=c.SERIAL,phone_boot=c.PHONE_BOOT,
        host_boot=c.HOST_BOOT,uid=c.UID,signer_sha256=c.CERT,old_controller=before['current_controller'],
        target_apk=dep.artifact['signed_apk'],parent_ready=x['inputs']['parent_ready'],
        latest_cleanup=x['inputs']['latest_cleanup_result'],source=PRODUCER_REF,contract=CONTRACT_REF,
        admission=r['admission'],output=str(root),automatic_retry=False,effect='one_same_signer_normal118_to119_update',
        app_launch_authorized=False,private_edits_authorized=False,cleanup_authorized=False,clear_authorized=False,ack_authorized=False),
        'complete single consumed119 claim and original118 ACK boundary')
    st=Path(claim['path']).lstat();c.need(st.st_uid==1000 and st.st_mode==0o100600 and st.st_nlink==1,
        'same private single-link consumed HOST claim')
    c.read_ref(result_ref)
    return dict(schema='hepta.normal119.complete-installed-host-proof.v1',verified=True,result=result_ref,
        producer=PRODUCER_REF,contract=CONTRACT_REF,artifact=dep.artifact,
        current_controller=after['current_controller'],donor_controller=before['current_controller'],
        parent118_ready=x['inputs']['parent_ready'],parent118_baseline=x['ready']['baseline'],
        original118_official_ack_preserved=True,new_clear_or_ack_performed=False,
        original_zero_pm_failure_replayed=r['original_failed_update_replay'],
        latest_completed118_cleanup=x['inputs']['latest_cleanup_result'],private_preservation_verified=True,
        before_private=r['before_private'],after_private=r['after_private'],private_custody=r['after_custody'],
        current_control=r['after_control']['control']['body'],fresh_admission=r['admission'],post_install_absence=r['post_absence'],
        host_claim=claim,install_invocations=1,automatic_retry=False,all_actual_processes_consumed=5,
        all_actual_shell_commands_consumed=len(rows),full_APK_readback_verified=True,same_signer=True,
        all32_native_payloads_unchanged=True,physical_history_frozen=False,phone_operations=0,
        new_phone_capture=False,current_idle_verified_by_this_replay=False,grants_start_or_input_authority=False,
        business_started=False,business_qualified=False)


def main():
    if len(sys.argv)!=2:raise ValueError('actual complete result reference JSON required')
    row=json.loads(Path(sys.argv[1]).read_bytes());proof=verify_result(row)
    print(json.dumps(proof,sort_keys=True));return 0


if __name__=='__main__':raise SystemExit(main())
