"""Actual frozen PHASE regression and typed-descriptor refusals; HOST only."""
from pathlib import Path
import copy,hashlib,json,os,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'ctrip115-ack118-typed-descriptors-review-mobilemodels-r2'
ACTUAL=B/'ctrip115-recovery118-ui-mobilemodels-r1/session-r1/entry-1796314361182797111-verify-cleanup'
REPLAY=B/'ctrip115-official118-completion-host-replays-mobilemodels-r1/637d85f32b14438296fa4fcecac9c32d'

def module(path,name):
    m=types.ModuleType(name);m.__file__=str(path);exec(compile(path.read_bytes(),str(path),'exec'),m.__dict__);return m
def check(v,m):
    if not v:raise AssertionError(m)
def main():
    check(not sys.argv[1:],'one fixed actual capture regression')
    c=module(B/'ctrip115-recovery118-author-mobilemodels-r2/completion118.py','candidate_typed_complete_consumer')
    old=module(B/'ctrip115-recovery118-author-mobilemodels-r1/completion118.py','frozen_original_complete_consumer')
    factory=module(B/'ctrip115-recovery118-author-mobilemodels-r2/bind_recovery_chain118.py','candidate_full_source_lineage')
    manifest=factory.ref(B/'ctrip115-recovery118-author-mobilemodels-r2/SOURCE-MANIFEST.json')
    factory.sources(manifest)
    out=ROOT/'actual-r1';out.mkdir(mode=0o700,exist_ok=False)
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.connect','socket.__new__',
          'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise AssertionError('HOST-only regression forbids '+event)
    sys.addaudithook(audit)
    actual=c.obj(c.ref(ACTUAL/'recovery-gate-001/PHASE.json'))
    replay=c.obj(c.ref(REPLAY/'recovery-gate-001/PHASE.json'))
    rows=[]
    def case(name,accept,work):
        row=dict(name=name,expected='accept'if accept else'reject')
        try:work();row.update(observed='accept',passed=accept)
        except(ValueError,RuntimeError)as e:row.update(observed=type(e).__name__,error=str(e),passed=not accept)
        except Exception as e:row.update(observed=type(e).__name__,error=str(e),passed=False)
        rows.append(row)
    case('original complete expanded rejects actual relative archive descriptor',False,lambda:old.expanded(actual,ACTUAL))
    for label,value in [('clear',actual['clear']['replay']),('retained',actual['retained']['original_replay'])]:
        case('real '+label+' exact schema and complete canonical map',True,
          lambda value=value:check(c.typed_original_archive_rows(value)==value['original_files'],'unchanged relative rows'))
    for key,val in [('schema','other'),('verified',False),('read_only',False),('phone_operations',True),
      ('current_absence_claimed',True),('task_id','1'*32),('generation','11111111-2222-3333-4444-555555555555'),
      ('owner_sha256','2'*64),('originals_map_sha256','3'*64),('typed_historical_business_receipt_verified',False),
      ('typed_historical_live_receipt_verified',True),('live_only',True),('source','another source')]:
        v=copy.deepcopy(actual['clear']['replay']);v[key]=val
        case('typed archive rejects '+key,False,lambda v=v:c.typed_original_archive_rows(v))
    for name,change in [
      ('absolute HOST name',lambda v:v['original_files'][0].update(path=str(ACTUAL/'RESULT.json'))),
      ('traversal',lambda v:v['original_files'][0].update(path='../background-session.active.json')),
      ('unknown member',lambda v:v['original_files'][0].update(path='unexpected.json')),
      ('backslash',lambda v:v['original_files'][0].update(path='control-tasks\\bad.json')),
      ('empty component',lambda v:v['original_files'][3].update(path='control-tasks//'+c.TASK+'/result.json')),
      ('bool length',lambda v:v['original_files'][0].update(bytes=True)),
      ('negative length',lambda v:v['original_files'][0].update(bytes=-1)),
      ('full length changed',lambda v:v['original_files'][0].update(bytes=v['original_files'][0]['bytes']+1)),
      ('digest changed',lambda v:v['original_files'][0].update(sha256='a'*64)),
      ('archive name/body mismatch',lambda v:v['original_files'][-1].update(sha256='a'*64)),
      ('duplicate member',lambda v:v['original_files'].append(copy.deepcopy(v['original_files'][0]))),
      ('missing member',lambda v:v['original_files'].pop(0)),
      ('reordered member',lambda v:v['original_files'].reverse()),
      ('unknown row field',lambda v:v['original_files'][0].update(ignored=True)),
      ('unknown replay field',lambda v:v.update(ignored=True))]:
        v=copy.deepcopy(actual['clear']['replay']);change(v)
        case('typed archive rejects '+name,False,lambda v=v:c.typed_original_archive_rows(v))
    case('relative descriptor outside typed replay remains rejected',False,
      lambda:c.expanded(actual['clear']['replay']['original_files'][0],ACTUAL))
    wrong=copy.deepcopy(actual['clear']['replay']);wrong['schema']='hepta.unrecognized.v1'
    case('unrecognized container never makes relative paths readable',False,lambda:c.expanded(wrong,ACTUAL))
    for gate in('recovery-gate-001','recovery-gate-002'):
        left=c.obj(c.ref(ACTUAL/gate/'PHASE.json'));right=c.obj(c.ref(REPLAY/gate/'PHASE.json'))
        case('complete actual versus complete captured SDK replay '+gate,True,
          lambda left=left,right=right:c.same(c.expanded(left,ACTUAL),c.expanded(right,REPLAY),
            'every original field, archive body and raw HOST reference remains equal'))
    # Ordinary absolute HOST references still receive exactly the old guard.
    fixture=out/'host.json';fixture.write_bytes(b'{"fixture":"host-only"}\n');pin=c.ref(fixture)
    case('ordinary canonical HOST JSON reference still fully read',True,
      lambda:check(c.expanded(pin,out)==dict(relative='host.json',container=dict(fixture='host-only')),'original host container'))
    changed=dict(pin,sha256='0'*64)
    case('ordinary HOST digest mismatch still rejected',False,lambda:c.expanded(changed,out))
    outside=dict(path='/etc/passwd',bytes=1,sha256='0'*64)
    case('absolute path outside original HOST roots still rejected',False,lambda:c.expanded(outside,out))
    check(not denied,'no forbidden effects')
    result=dict(schema='hepta.official118.typed-archive-completion-regression.v1',all_pass=all(r['passed']for r in rows),
      cases=len(rows),cases_passed=sum(r['passed']for r in rows),details=rows,source_manifest=manifest,
      actual_phase=c.ref(ACTUAL/'recovery-gate-001/PHASE.json'),prior_replayed_phase=c.ref(REPLAY/'recovery-gate-001/PHASE.json'),
      original_failure=c.ref(B/'ctrip115-official118-completion-verification-mobilemodels-r1/RESULT.json'),
      phone_operations=0,new_capture=False,JVM_invocations=0,original19_modified=False,
      previous_failure_remains_failed=True,business_qualified=False)
    path=out/'RESULT.json';path.write_bytes(c.encoded(result));print(json.dumps(dict(passed=result['all_pass'],
      cases=len(rows),cases_passed=result['cases_passed'],failed=[r for r in rows if not r['passed']],result=c.ref(path)),sort_keys=True))
    return 0 if result['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
