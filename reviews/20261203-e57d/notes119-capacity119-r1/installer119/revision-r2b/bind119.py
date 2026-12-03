"""Create-only metadata factory for the single explicit normal118→119 entry.

The full119 artifact proof and the actual completed118 origin are prerequisites.
This factory is HOST-only; it cannot install, acquire the operation lock, repeat
Clear/ACK or edit private phone state. Its output is a request for root's sole
executor, while live freshness and every operation guard remain in install119.
"""
from pathlib import Path
import base64,hashlib,json,os,stat,sys,types
INPUT_REF=None

def read(row):
    if not(type(row)is dict and set(row)=={'path','bytes','sha256'}):raise ValueError('UNBOUND complete119 metadata input')
    p=Path(row['path']);a=p.lstat();b=p.read_bytes();z=p.lstat()
    if not(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(b),hashlib.sha256(b).hexdigest())==(row['bytes'],row['sha256']) and
        all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('complete actual119 factory input changed')
    return b


def source(row,name):
    m=types.ModuleType(name);m.__file__=row['path'];exec(compile(read(row),m.__file__,'exec'),m.__dict__);return m


def main():
    if sys.argv[1:]:raise ValueError('one fixed reviewed factory metadata reference')
    request=json.loads(read(INPUT_REF))
    if set(request)!={'schema','author','artifact','parent_ready','business_export','latest_cleanup_result',
                     'latest_cleanup_state','latest_cleanup_terminal','owner119_proof'}or request['schema']!='hepta.normal119.bind-request.v1':
        raise ValueError('UNBOUND exact final119 artifacts and acknowledged118 origin')
    manifest=json.loads(read(request['author']));files=manifest['files']
    c=source(files['artifact119.py'],'bind119_read_contract');k=source(files['normal119_contract.py'],'bind119_whole_contract')
    c.fields(manifest,dict(schema='hepta.normal119.author-source-freeze.v1',frozen=True,phone_operations=0),'whole reviewed119 source freeze')
    for row in files.values():read(row)
    c.same(c.regular(Path(__file__).resolve()),k.metadata_bind(c,read(files['bind119.py']),dict(INPUT_REF=INPUT_REF)),
        'whole119 binder metadata inverse')
    c.same(set(request['artifact']),{'schema','source_manifest','host_helpers','sdk_helper','host_changes',
        'host_repair','prior_failures','collector_binding','full185','corrected_outer'},'closed actual final119 artifact binding')
    artifact_raw=k.metadata_bind(c,read(files['artifact119.py']),dict(BOUND_TARGET=request['artifact']))
    # Validate in an independent module before creating the executable directory.
    artifact=types.ModuleType('bind119_actual_final_target');artifact.__file__=files['artifact119.py']['path']
    exec(compile(artifact_raw,artifact.__file__,'exec'),artifact.__dict__);target=artifact.validate()
    c.same(request['owner119_proof'],c.OWNER_PROOF,'one actually executed119 scope regression')
    scopes=c.obj(request['owner119_proof']);c.fields(scopes,dict(schema='hepta.normal119.actual-sdk-owner-host-regression.v1',
        passed=True,phone_operations=0,production_overlays=[],android_ports=[],business_verified=False,
        installed_identity_verified=False,current_phone_admission_granted=False,original_assertions_retained=True),
        'actual119 SDK Goal/Notes/selector execution required')
    c.same(scopes['sdk'],c.SDK_JAR,'actual119 scope SDK identity')
    for row in scopes['source_files'].values():c.read_ref(row)
    for row in scopes['results'].values():c.read_ref(row)
    c.same([row['label']for row in scopes['stages']],['compile','goals','notes','selector'],'all four actual scope stages')
    for row in scopes['stages']:
        c.same(row['exit_code'],0,'actual scope stage completed');c.read_ref(row['stdout']);c.read_ref(row['stderr'])
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
            'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise ValueError('HOST binder cannot construct a live update operation')
    sys.addaudithook(audit)
    out=k.ROOT;c.need(out.is_absolute() and out.resolve()==out and out.parent==c.B
        and not out.exists() and not out.is_symlink(),'new exact once-only119 metadata root')
    out.mkdir(mode=0o700)
    target_ref=c.put(out/'artifact119.py',artifact_raw)
    binding=dict(schema='hepta.normal118-to119.source-bound-inputs.v2',artifact_module=target_ref,
        parent_ready=request['parent_ready'],business_export=request['business_export'],
        latest_cleanup_result=request['latest_cleanup_result'],latest_cleanup_state=request['latest_cleanup_state'],
        latest_cleanup_terminal=request['latest_cleanup_terminal'],
        original_contract=files['upstream/contract117.py'],original_replay=files['upstream/replay117.py'],
        original_private=files['upstream/private117.py'],private_reader=files['private119.py'],
        private_derivation=files['PRIVATE-DERIVATION.json'],author_manifest=request['author'])
    bound=c.put(out/'normal119_contract.py',k.metadata_bind(c,read(files['normal119_contract.py']),dict(BOUND=binding)))
    actual=source(bound,'bind119_actual_origin');context=actual.load()
    proof=actual.replay_cleanup(context,c.mkdir(out/'origin-complete-host-replay'))
    origin=c.put(out/'ORIGIN118-REPLAY.json',proof)
    prior=c.put(out/'ORIGINAL-FAILED-UPDATE-REPLAY.json',
        actual.replay_failed_prefix(context,c.mkdir(out/'original-failed-prefix-host'),proof))
    claim=actual.claim_path(context)
    c.need(claim.parent.resolve()==claim.parent and claim.parent.parent==actual.ORIGINAL_ROOT
        and not claim.exists() and not claim.is_symlink(),'original unspent119 claim must remain absent before publishing another preflight')
    producer=c.put(out/'install119.py',k.metadata_bind(c,read(files['install119.py']),dict(CONTRACT_REF=bound)))
    consumer=c.put(out/'verify_install119.py',k.metadata_bind(c,read(files['verify_install119.py']),
        dict(CONTRACT_REF=bound,PRODUCER_REF=producer)))
    c.same(denied,[],'no forbidden capability attempted by complete119 factory')
    key='root-normal118-to119-bounded-r2b-'+c.APK['sha256'][:12]+'-'+actual.ORIGINAL_FAILURE['sha256'][:12]
    launch=c.put(out/'INSTALL-REQUEST.json',dict(host='ai395',executable='/usr/bin/python3',args=['-B',producer['path']],
        cwd=str(out),idempotency_key=key,timeout_seconds=1200,nice=10,memory_max_bytes=2147483648))
    result=c.put(out/'BIND-RESULT.json',dict(schema='hepta.normal119.bound-installation-request.v1',passed=True,
        request=launch,producer=producer,consumer=consumer,contract=bound,artifact_module=target_ref,
        inputs=binding,source_manifest=request['author'],origin118_replayed=origin,target=target,
        original_failed_update_replay=prior,same_once_claim_path=str(claim),same_once_claim_currently_absent=True,
        owner119_proof=request['owner119_proof'],phone_operations=0,Phone_constructed=False,operation_locks=0,
        current_idle_verified=False,install_invocations=0,clear_invocations=0,ack_invocations=0,
        original118_sealed_sources_modified=False,automatic_retry=False,actual_update_result=None))
    print(json.dumps(dict(passed=True,request=launch,result=result,phone_operations=0),sort_keys=True));return 0


if __name__=='__main__':raise SystemExit(main())
