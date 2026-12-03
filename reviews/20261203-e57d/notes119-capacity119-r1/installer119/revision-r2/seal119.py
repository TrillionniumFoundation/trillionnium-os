"""Create-only119 handoff after the real once-only PM journal fully replays.

This is a HOST sealing operation. It never repeats the update, Clear or ACK,
never constructs a Phone, and cannot use a parser fixture as live authority.
READY is the last file and follows the complete new actor round-trip.
"""
from pathlib import Path
import copy,hashlib,json,os,stat,sys,time,types
INPUT_REF=None
ROOT=Path('/home/qq/hepta-razr-root1876-20261129/ordinary119-completed-mobilemodels-r1')

def need(value,message):
    if not value:raise ValueError(message)

def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'},'UNBOUND exact119 sealing reference')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
        and all(getattr(a,key)==getattr(z,key)for key in
            ('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        'entire actual119 seal input changed')
    return raw

def source(row,name):
    module=types.ModuleType(name);module.__file__=row['path']
    exec(compile(read(row),row['path'],'exec'),module.__dict__);return module

def main():
    if sys.argv[1:]:raise ValueError('one metadata-bound complete119 sealing request')
    request=json.loads(read(INPUT_REF))
    need(set(request)=={'schema','bound_installation','actual_result','owner119_proof'}
        and request['schema']=='hepta.normal119.seal-request.v1','closed actual119 result required')
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
            'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise ValueError('119 HOST seal forbids phone/process/network/mutex effects')
    sys.addaudithook(audit)
    started=time.perf_counter();bound=json.loads(read(request['bound_installation']))
    need(bound.get('schema')=='hepta.normal119.bound-installation-request.v1' and bound.get('passed')is True,
        'actual complete source-bound119 installer factory required')
    verifier=source(bound['consumer'],'seal119_complete_installed_verifier')
    need(verifier.PRODUCER_REF==bound['producer'] and verifier.CONTRACT_REF==bound['contract'],
        'same real119 complete execution and consumer')
    proof=verifier.verify_result(request['actual_result'])
    k=verifier.bootstrap(verifier.CONTRACT_REF,'normal119_complete_contract');context=k.load();c=context['c']
    c.same(bound['inputs'],context['inputs'],'same complete original119 factory binding')
    c.same(bound['target'],context['dep'].artifact,'same full119 artifacts and real185')
    c.same(request['owner119_proof'],c.OWNER_PROOF,'same actual119 SDK scope proof')
    author_ref=context['inputs']['author_manifest'];author=c.obj(author_ref);files=author['files']
    c.same(c.regular(Path(__file__).resolve()),k.metadata_bind(c,read(files['seal119.py']),dict(INPUT_REF=INPUT_REF)),
        'whole create-only119 sealer metadata inverse')
    h=source(files['ordinary119_handoff.py'],'seal119_complete_handoff_author')
    h.owner_proof(c,request['owner119_proof'])
    identity=copy.deepcopy(context['parent']._ordinary118_handoff_proof['identity'])
    identity.update(apk_sha256=c.APK['sha256'],source_manifest_sha256=c.SOURCE_MANIFEST['sha256'])
    c.same(proof['current_controller']['source_sha256'],identity['apk_sha256'],'actual119 full installed APK bytes')
    c.same(proof['current_controller']['uid'],identity['uid'],'same real application UID')
    c.same(proof['current_controller']['signer_sha256'],[identity['signer_sha256']],'same actual signer')
    c.fields(proof,dict(verified=True,install_invocations=1,original118_official_ack_preserved=True,
        new_clear_or_ack_performed=False,phone_operations=0,grants_start_or_input_authority=False),
        'one normal update cannot create another recovery epoch')
    c.need(ROOT==h.ROOT and ROOT.resolve()==ROOT and ROOT.parent==c.B
        and not ROOT.exists() and not ROOT.is_symlink(),'new complete119 handoff; reconcile an existing seal')
    ROOT.mkdir(mode=0o700)
    baseline=c.put(ROOT/'CURRENT-BASELINE.json',dict(schema='hepta.normal119.installed-ack-preserved-baseline.v1',
        identity=identity,verification=proof,actual_result=request['actual_result'],actual_verifier=bound['consumer'],
        parent118_ready=context['inputs']['parent_ready'],original118_official_ack_preserved=True,
        new_clear_or_ack_performed=False,phone_operations=0,current_idle_verified=False,
        grants_start_or_input_authority=False))
    current=c.put(ROOT/'CURRENT-INSTALL-BINDING.json',dict(schema='hepta.root1876.diagnostic119.ordinary-ui-binding.v1',
        identity=identity,baseline=baseline,root=str(ROOT),current_idle_verified=False,grants_start_or_input_authority=False))
    metadata=c.put(ROOT/'ordinary_install_binding119.py',k.metadata_bind(c,read(files['ordinary_install_binding119.py']),
        dict(BASELINE_REF=baseline,VERIFY_REF=bound['consumer'],RESULT_REF=request['actual_result'],
            CURRENT_REF=current,EXPECTED_IDENTITY=identity)))
    old_notes=c.obj(context['export']['scope_proofs']['notes'])
    derive=source(files['derive_actor119.py'],'seal119_whole_source_deriver')
    choice_raw,choice_proof=derive.choice(c.read_ref(old_notes['candidate']))
    actor_raw,actor_proof=derive.actor(c.regular(h.ACTOR_ROOT/'ordinary_vd.py'),identity,current)
    choice=c.put(ROOT/'automatic_choice119_business.py',choice_raw);actor=c.put(ROOT/'ordinary119_business_actor.py',actor_raw)
    cp=c.put(ROOT/'CHOICE-DERIVATION.json',choice_proof);ap=c.put(ROOT/'ACTOR-DERIVATION.json',actor_proof)
    binding=c.put(ROOT/'HANDOFF-BINDING.json',dict(schema='hepta.ordinary119.source-bound-handoff.v1',
        ready=True,version_code=119,root=str(ROOT),author=author_ref,verifier=bound['consumer'],
        actual_result=request['actual_result'],baseline=baseline,current_install_binding=current,
        ordinary_binding_module=metadata,parent118_ready=context['inputs']['parent_ready'],
        business118_export=context['inputs']['business_export'],owner119_proof=request['owner119_proof'],
        actor=actor,choice=choice,actor_derivation=ap,choice_derivation=cp))
    loader=c.put(ROOT/'ordinary119_handoff.py',k.metadata_bind(c,read(files['ordinary119_handoff.py']),
        dict(BOUND_BINDING_REF=binding,AUTHOR_MANIFEST_REF=author_ref)))
    # Execute the actual public loader and the original actor entry, including
    # the whole new installed binding. All prior phone effects stay historical.
    complete=source(loader,'seal119_actual_public_loader');first=time.perf_counter()
    ordinary=complete.load_business_actor(Path(binding['path']));load_seconds=time.perf_counter()-first
    first=time.perf_counter();c.same(ordinary.verify_install_binding(),c.obj(current),'actual ordinary119 metadata entry')
    verify_seconds=time.perf_counter()-first
    c.need(complete.load_business_actor(Path(binding['path']))is ordinary,'same119 module after complete revalidation')
    c.same(denied,[],'no forbidden operation attempted while sealing full119 chain')
    timing=c.put(ROOT/'ACTUAL-HOST-TIMING.json',dict(schema='hepta.ordinary119.complete-host-roundtrip-timing.v1',
        passed=True,profiling_enabled=False,loader_seconds=load_seconds,verify_binding_seconds=verify_seconds,
        whole_sealing_seconds=time.perf_counter()-started,phone_operations=0,Phone_constructed=False))
    result=c.put(ROOT/'READY.json',dict(schema='hepta.ordinary119.source-bound-handoff-ready.v1',passed=True,
        loader=loader,binding=binding,baseline=baseline,source_manifest=author_ref,
        proof=ordinary._ordinary119_handoff_proof,actual_result=request['actual_result'],verifier=bound['consumer'],
        parent118_ready=context['inputs']['parent_ready'],historical118_ack_stage_bundle=context['ready']['ack_stage_bundle'],
        original118_official_ack_preserved=True,new_clear_or_ack_performed=False,actual_host_timing=timing,
        phone_operations=0,Phone_constructed=False,operation_locks=0,denied_effect_attempts=[],
        current_idle_verified=False,grants_start_or_input_authority=False,business_qualified=False))
    print(json.dumps(dict(passed=True,result=result,timing=timing,phone_operations=0),sort_keys=True));return 0

if __name__=='__main__':raise SystemExit(main())
