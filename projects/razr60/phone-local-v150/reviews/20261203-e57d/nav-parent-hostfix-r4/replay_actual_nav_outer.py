"""Read the actual failed full185 archive with one narrowly repaired HOST consumer.

This never writes the original source/archive, launches a process, or accesses a
phone. Negative variants are detached JSON objects, never substitute receipts.
"""
from pathlib import Path
import copy, hashlib, json, os, sys, traceback, types

R=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
F=R/'hostfix-r3'; S=F/'source'; G=F/'full185-run-r1/collection/gates'
B=Path('/home/qq/hepta-razr-root1876-20261129')
O=R/'navigation-parent-readonly-replay-r4b'
J=B/'toolchains/jdk-17.0.21+9'; JSON=B/'toolchains/json-20240303.jar'

def need(ok,message):
    if not ok: raise RuntimeError(message)
def pin(raw): return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def ref(path): return dict(path=str(path),**pin(path.read_bytes()))
def save(path,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
    with path.open('xb') as stream: stream.write(raw);stream.flush();os.fsync(stream.fileno())
    return ref(path)
def snapshot():
    return [dict(path=p.relative_to(S).as_posix(),**pin(p.read_bytes())) for p in sorted(S.rglob('*')) if p.is_file()]

os.umask(0o077)
need(os.getuid()==1000 and not O.exists(),'ordinary UID and new independent output')
payload=json.loads(sys.stdin.buffer.read())
candidate=payload['candidate'].encode();patch=payload['patch']
need(pin(candidate)==dict(bytes=58716,sha256='0b959ac0bb763c18e3f33360b89b637058be275c6b419fe5f483e6464771059c'),'whole repaired consumer')
old_path=S/'tools/host_gate085.py';old=old_path.read_bytes()
need(pin(old)==dict(bytes=58066,sha256='0e2a62e421bb38d48d0844245f98adcb8c96a442964c3b824345d16a975c4b39'),'whole original r3 consumer')
need(patch['original']==pin(old) and patch['candidate']==pin(candidate) and len(patch['edits'])==1,'one exact reviewed edit')
text=candidate.decode()
for edit in reversed(patch['edits']):
    need(text.count(edit['after'])==1,'unique complete inverse span')
    text=text.replace(edit['after'],edit['before'],1)
need(text.encode()==old,'whole original consumer restored')
manifest_path=F/'SOURCE-MANIFEST.json';manifest_raw=manifest_path.read_bytes()
need(pin(manifest_raw)==dict(bytes=970175,sha256='e7372b5957c44ba11f6ad74cf6f10056d1ee054285d9bb89cabec2e3d1d1318e'),'original frozen source manifest')
manifest=json.loads(manifest_raw);before=snapshot()
need(before==manifest['files'] and len(before)==3864 and len(manifest['production_inputs'])==897,'complete actual source snapshot')
report_path=G/'HOST-CHECKS.json';report_raw=report_path.read_bytes()
need(pin(report_raw)==dict(bytes=1181026,sha256='132e8a0ac514f74a77a2e6097cb8b5e50e5cc38f84a9cea2de572d5a7cacae76'),'complete original failed collection')
report=json.loads(report_raw);source_inputs=report['source_inputs']
known={row['path']:row for row in before}
need(len(source_inputs)==len({r['path'] for r in source_inputs})==len(before)==3864
     and {r['path'] for r in source_inputs}==set(known)
     and all(set(row)=={'path','sha256'} and row=={key:known[row['path']][key] for key in ('path','sha256')}
             for row in source_inputs),'every original outer source input remains exact')
need(len(report['checks'])==185 and sum(r['exit_code']==0 for r in report['checks'])==184,'original184/185 failure remains a failure')
O.mkdir(mode=0o700)
candidate_ref=save(O/'host_gate085.py',candidate);patch_ref=save(O/'PATCH.json',patch)
def audit(event,args):
    if event in ('subprocess.Popen','os.system','os.posix_spawn','os.spawn','pty.spawn') or event.startswith('socket.'):
        raise RuntimeError('read-only consumer cannot launch processes or network')
    if event=='open':
        path,mode,flags=args
        writes=(isinstance(mode,str) and any(x in mode for x in 'wax+')) or (isinstance(flags,int) and flags & (os.O_WRONLY|os.O_RDWR|os.O_CREAT|os.O_TRUNC|os.O_APPEND))
        if writes:
            need(isinstance(path,(str,bytes,os.PathLike)) and Path(path).is_relative_to(O),'consumer write outside independent output refused')
    if event in ('os.remove','os.rmdir','os.rename','os.link','os.symlink','os.chmod','os.chown','os.truncate'):
        raise RuntimeError('consumer mutation refused')
sys.addaudithook(audit)
sys.path.insert(0,str(S/'tools'))
def module(name,path,raw):
    value=types.ModuleType(name);value.__file__=str(path)
    exec(compile(raw,str(path),'exec'),value.__dict__)
    return value
result=dict(schema='hepta.current118.actual-navigation-parent-readonly-replay.v1',passed=False,
            candidate=candidate_ref,patch=patch_ref,source_manifest=ref(manifest_path),actual_failed_collection=ref(report_path),
            whole_original_inverse_equal=True,phone_operations=0,model_inference=False,business_qualified=False,
            complete185_pass_claimed=False,original_failed_archive_rewritten=False,negative_cases=[])
try:
    original=module('original085_readonly',old_path,old)
    try: original.ordinary(S,G,J,JSON,source_inputs)
    except RuntimeError as failure:
        need(str(failure)=='gate bytes changed: '+str(G/'native-xiaomi-preview-navigation/RESULT.json'),'reproduce exact actual old parent failure')
        result['original_failure_reproduced']=str(failure)
    else: raise RuntimeError('original failure was not reproduced')
    current=module('candidate085_readonly',O/'host_gate085.py',candidate)
    result['actual_full_ordinary_outer_validation']=current.ordinary(S,G,J,JSON,source_inputs)
    result['actual_full_ordinary_outer_passed']=True
    parent_path=str(G/'native-xiaomi-preview-navigation/RESULT.json')
    def mutate(label,change,expected):
        context,path,raw,value=current._start(2,S,G,J,JSON,source_inputs)
        detached=copy.deepcopy(value);change(detached)
        try: current._ordinary(context,path,raw,detached)
        except (RuntimeError,ValueError) as failure:
            need(expected in str(failure),'negative case failed for wrong reason: '+label+': '+str(failure))
            result['negative_cases'].append(dict(name=label,rejected=True,error=str(failure),original_receipts_rewritten=False))
        else: raise RuntimeError('invalid parent accepted: '+label)
    def rows(value):
        return [row for key in ('inputs_before','inputs_after') for row in value[key] if row['path']==parent_path]
    def missing(value):
        for key in ('inputs_before','inputs_after'): value[key]=[r for r in value[key] if r['path']!=parent_path]
    def duplicate(value):
        for key in ('inputs_before','inputs_after'): value[key].append(copy.deepcopy(next(r for r in value[key] if r['path']==parent_path)))
    def unequal(value): next(r for r in value['inputs_after'] if r['path']==parent_path)['sha256']='0'*64
    def extra(value):
        for row in rows(value): row['unbound']=True
    def badsize(value):
        for row in rows(value): row['bytes']+=1
    def badhash(value):
        for row in rows(value): row['sha256']='0'*64
    mutate('missing same-run parent',missing,'one complete unchanged same-run navigation compiler parent')
    mutate('duplicate same-run parent',duplicate,'one complete unchanged same-run navigation compiler parent')
    mutate('changed before-after parent',unequal,'actual ordinary preview production/IO boundary or exact cases differ')
    mutate('unexpected parent field',extra,'one complete unchanged same-run navigation compiler parent')
    mutate('wrong whole-parent size',badsize,'gate bytes changed: '+parent_path)
    mutate('wrong whole-parent SHA256',badhash,'gate bytes changed: '+parent_path)
    result['passed']=len(result['negative_cases'])==6
except BaseException:
    result['error']=traceback.format_exc()
finally:
    result['source_inputs_unchanged']=snapshot()==before
    result['original_complete_collection_unchanged']=ref(report_path)==dict(path=str(report_path),**pin(report_raw))
    result['passed']=result['passed'] and result['source_inputs_unchanged'] and result['original_complete_collection_unchanged']
    out=save(O/'RESULT.json',result)
    print(json.dumps(dict(result=out,passed=result['passed'],negative_cases=len(result['negative_cases']),phone_operations=0)),flush=True)
raise SystemExit(0 if result['passed'] else 1)
