"""Closed historical119 installation binding, preserving the real118 ACK.

This consumer never supplies live idle, target, ownership or input authority.
It replays the complete source-bound119 result; the unchanged ordinary actor's
fresh Create/Start and display fences remain mandatory at every live entry.
"""
from pathlib import Path
import hashlib,json,stat,types
import actual119_install_verifier as _actual119_install_verifier
BASELINE_REF=None
VERIFY_REF=None
RESULT_REF=None
CURRENT_REF=None
EXPECTED_IDENTITY=None
ROOT=Path('/home/qq/hepta-razr-root1876-20261129/ordinary119-completed-mobilemodels-r1')

def need(v,m):
    if not v:raise ValueError(m)
def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'},'UNBOUND complete119 installed proof')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256']) and
        all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        'whole immutable119 installation proof')
    return raw
def decode(raw):
    def pairs(items):
        result={}
        for k,v in items:need(k not in result,'duplicate installed binding member');result[k]=v
        return result
    return json.loads(raw,object_pairs_hook=pairs,parse_constant=lambda _:(_ for _ in()).throw(ValueError('nonfinite binding')))
def same(a,b,m):
    need(type(a)is type(b),m+': type')
    if type(a)is dict:
        need(set(a)==set(b),m+': fields')
        for k in a:same(a[k],b[k],m+'.'+k)
    elif type(a)in(list,tuple):
        need(len(a)==len(b),m+': length')
        for x,y in zip(a,b):same(x,y,m)
    else:need(a==b,m)
def source(row):
    read(row)
    need(type(_actual119_install_verifier)is types.ModuleType
        and _actual119_install_verifier.__file__==row['path']
        and _actual119_install_verifier.verify_result.__code__.co_filename==row['path'],
        'one statically bound complete119 verifier module')
    return _actual119_install_verifier

class Entry:
    def __init__(self):self.closed=False
    def close(self):self.closed=True
def new_entry_parse_context():return Entry()

def baseline():
    value=decode(read(BASELINE_REF))
    same(set(value),{'schema','identity','verification','actual_result','actual_verifier','parent118_ready',
        'original118_official_ack_preserved','new_clear_or_ack_performed','phone_operations',
        'current_idle_verified','grants_start_or_input_authority'},'closed actual119 historical baseline')
    need(value['schema']=='hepta.normal119.installed-ack-preserved-baseline.v1'
        and value['original118_official_ack_preserved']is True and value['new_clear_or_ack_performed']is False
        and value['phone_operations']==0 and value['current_idle_verified']is False
        and value['grants_start_or_input_authority']is False,'actual119 install preserves historical118 ACK only')
    same(value['actual_result'],RESULT_REF,'exact actual119 PM result')
    same(value['actual_verifier'],VERIFY_REF,'whole actual119 HOST consumer')
    checked=source(VERIFY_REF).verify_result(RESULT_REF)
    same(checked,value['verification'],'whole source-bound119 installation replay')
    need(checked['verified']is True and checked['original118_official_ack_preserved']is True
        and checked['new_clear_or_ack_performed']is False and checked['install_invocations']==1
        and checked['grants_start_or_input_authority']is False,'actual single same-signer119 update, no extra ACK')
    identity=value['identity'];same(identity,EXPECTED_IDENTITY,'exact new119 execution identity')
    controller=checked['current_controller'];artifact=checked['artifact']
    need(controller['version_code']==119 and controller['uid']==identity['uid']==10481
        and controller['source_sha256']==artifact['signed_apk']['sha256']==identity['apk_sha256']
        and artifact['source_manifest']['sha256']==identity['source_manifest_sha256']
        and controller['signer_sha256']==[identity['signer_sha256']],'real current119 package identity')
    same(checked['parent118_ready'],value['parent118_ready'],'same real recovered118 predecessor')
    return value

def validate(binding_raw,expected,read_ref,parse_context=None):
    if parse_context is not None:need(type(parse_context)is Entry and not parse_context.closed,'open per-entry context')
    need(Path(__file__).resolve().parent==ROOT and not(ROOT/'INCOMPLETE.json').exists()
        and not(ROOT/'INCOMPLETE.json').is_symlink(),'one complete canonical ordinary119 generation')
    same(binding_raw,read(CURRENT_REF),'whole current119 binding bytes')
    value=decode(binding_raw)
    same(set(value),{'schema','identity','baseline','root','current_idle_verified','grants_start_or_input_authority'},
        'closed actual ordinary119 binding')
    need(value['schema']=='hepta.root1876.diagnostic119.ordinary-ui-binding.v1' and value['root']==str(ROOT)
        and value['current_idle_verified']is False and value['grants_start_or_input_authority']is False,
        'historical installation proof is not fresh input authority')
    same(value['baseline'],BASELINE_REF,'one actual119 baseline');same(read_ref(BASELINE_REF),read(BASELINE_REF),'whole caller baseline reader')
    checked=baseline();same(expected,checked['identity'],'caller119 execution identity');same(value['identity'],expected,'binding identity')
    return value
