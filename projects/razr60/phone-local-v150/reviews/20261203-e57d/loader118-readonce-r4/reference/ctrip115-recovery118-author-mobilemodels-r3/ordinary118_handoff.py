"""Load the original ordinary actor only after actual118 install and Clear/ACK.

The public API is load_business_actor(binding: pathlib.Path) -> ordinary_vd.
No Phone is constructed, no mutex is acquired, and no live idle or input
authority is inferred here. Original live Create/Start/ownership/TTL gates run
inside each subsequent ordinary command. The historical115 actor stays on disk
unchanged; only two source-derived installation-metadata functions and their
explicit execution identity are adapted in this interpreter.
"""
from pathlib import Path
import ast,copy,hashlib,json,re,stat,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
ROOT=B/'ordinary118-completed-mobilemodels-r1'
ACTOR_ROOT=B/'ordinary115-two-app-369b-r2'
BOUND_BINDING_REF=None
AUTHOR_MANIFEST_REF=None
OLD_APK='62070efb4120496a0b187741d72e06b912be878e737a0ef80918ed6c4a189a2b'
OLD_SOURCE='7ed026c95b691cbfe96b8e203a9936d264f006d782993a838f72f9abf398c4c5'
PINS=dict(path=str(ACTOR_ROOT/'HOST-SOURCE-PINS.json'),bytes=3245,
 sha256='1252900d361328e51d8c26d8ea674ba08dbc23a5697cef44597dca136efbab0b')
TRANSPORT=dict(path=str(ACTOR_ROOT/'TRANSPORT-ADAPTER.json'),bytes=1679,
 sha256='e7d77aab688cdce5323008976492831f585cf8480f11e4d5a4b3f499e7fcafbb')
_CACHE=None
_SOURCES={}

def need(value,message):
    if not value:raise ValueError(message)

def sha(raw):return hashlib.sha256(raw).hexdigest()

def decode(raw):
    def unique(rows):
        out={}
        for key,value in rows:need(key not in out,'duplicate binding field');out[key]=value
        return out
    return json.loads(raw,object_pairs_hook=unique,parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))

def same(a,b,message):
    need(type(a)is type(b),message+': type')
    if type(a)is dict:
        need(set(a)==set(b),message+': fields')
        for k in a:same(a[k],b[k],message+'.'+k)
    elif type(a)in(list,tuple):
        need(len(a)==len(b),message+': length')
        for i,(x,y)in enumerate(zip(a,b)):same(x,y,message+'.'+str(i))
    else:need(a==b,message)

def regular(path):
    p=Path(path);need(p.is_absolute() and p.resolve()==p and (B in p.parents or T in p.parents),'canonical pinned HOST file')
    a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=512*1024*1024,'bounded one-link complete HOST file')
    raw=p.read_bytes();z=p.lstat()
    need(all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
         'HOST binding changed during full read');return raw

def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes'])is int and row['bytes']>=0
         and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),'UNBOUND closed full reference')
    raw=regular(row['path']);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'whole referenced source or evidence');return raw

def obj(row):return decode(read(row))

def source(row,name):
    raw=read(row);key=(row['path'],row['sha256'])
    if key not in _SOURCES:
        module=types.ModuleType(name);module.__file__=row['path'];sys.modules[name]=module
        exec(compile(raw,row['path'],'exec'),module.__dict__);_SOURCES[key]=module
    module=_SOURCES[key]
    need(sys.modules.get(name)is module,'source-bound module identity was replaced')
    return module

def literal_inverse(actual,template,wanted):
    actual=actual.decode();template=template.decode();a={};t={}
    for text,found in ((actual,a),(template,t)):
        for n in ast.parse(text).body:
            if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in wanted:
                key=n.targets[0].id;need(key not in found,'one metadata assignment')
                found[key]=(ast.get_source_segment(text,n),ast.literal_eval(n.value))
        same(set(found),set(wanted),'complete metadata sites')
    inverse=actual
    for key,value in wanted.items():
        same(t[key][1],None,'unbound author metadata');same(a[key][1],value,'bound metadata '+key)
        same(inverse.count(a[key][0]),1,'unique inverse assignment');inverse=inverse.replace(a[key][0],t[key][0],1)
    same(inverse,template,'whole executable source outside metadata remains exact')

def core_values(request,identity,reader):
    keys={'SOURCE_MANIFEST_REF':'source_manifest','ASSEMBLY_REF':'static_receipt','SIGNED_APK_REF':'signed_source_apk',
      'INSTALLATION_RESULT_REF':'installation_result','INSTALLATION_VERIFIER_REF':'installation_verifier',
      'INSTALLATION_PRODUCER_REF':'installation_producer','SDK_READY_REF':'sdk_ready',
      'INSTALLATION_STAGE_REF':'installation_stage','INSTALLATION_STAGE_LOADER_REF':'installation_stage_loader',
      'INSTALLATION_REQUEST_REF':'installation_request','RECOVERY_STAGE_REF':'recovery_stage',
      'RECOVERY_STAGE_LOADER_REF':'recovery_stage_loader'}
    return dict({name:request[key]for name,key in keys.items()},READ_HELPER_REF=reader,EXPECTED_IDENTITY=identity)

def derive_metadata_entry(o,raw,name,changes):
    nodes=[n for n in ast.parse(raw).body if isinstance(n,ast.FunctionDef)and n.name==name]
    need(len(nodes)==1,'one complete original ordinary function '+name)
    original=ast.get_source_segment(raw,nodes[0]);derived=original
    for old,new in changes:
        same(derived.count(old),1,'one exact ordinary metadata seam '+name);derived=derived.replace(old,new,1)
    inverse=derived
    for old,new in reversed(changes):same(inverse.count(new),1,'unique ordinary inverse');inverse=inverse.replace(new,old,1)
    same(inverse,original,'whole ordinary function inverse')
    exec(compile(derived,'<actual118 ordinary metadata '+name+'>','exec'),o.__dict__)
    return dict(function=name,before_sha256=sha(original.encode()),after_sha256=sha(derived.encode()),whole_inverse_equal=True)

def require_binding(value):
    same(set(value),{'schema','ready','version_code','root','installation_api','request','baseline','core','epoch',
                    'ordinary_binding_module','current_install_binding','parent_actor_pins','transport'},'closed actual118 ordinary handoff')
    same(value['schema'],'hepta.ordinary118.source-bound-handoff.v1','one actual118 handoff schema')
    same(value['ready'],True,'UNBOUND actual install and official ACK');same(value['version_code'],118,'current118 only')
    same(value['root'],str(ROOT),'one independent118 ordinary metadata root')
    same(value['parent_actor_pins'],PINS,'unchanged complete original actor source pins')
    same(value['transport'],TRANSPORT,'unchanged original policy transport')
    for key in ('installation_api','request','baseline','core','epoch','ordinary_binding_module','current_install_binding',
                'parent_actor_pins','transport'):read(value[key])
    return value

def load_business_actor(binding: Path):
    global _CACHE
    need(isinstance(binding,Path) and binding.is_absolute() and binding.resolve()==binding,'absolute canonical binding Path required')
    read(BOUND_BINDING_REF);same(str(binding),BOUND_BINDING_REF['path'],'only the bound actual completed handoff')
    value=require_binding(obj(BOUND_BINDING_REF));manifest=obj(AUTHOR_MANIFEST_REF)
    same(set(manifest),{'schema','frozen','source_root','files','derivation','phone_operations'},'closed reviewed118 author source freeze')
    same(manifest['schema'],'hepta.recovery118.author-source-freeze.v1','complete reviewed author source')
    same(manifest['frozen'],True,'frozen executable source');same(manifest['phone_operations'],0,'source freeze has no phone effects')
    files=manifest['files'];need(type(files)is dict and files,'complete executable source set')
    for row in files.values():read(row)
    read(manifest['derivation'])
    literal_inverse(regular(Path(__file__).resolve()),read(files['ordinary118_handoff.py']),
                    dict(BOUND_BINDING_REF=BOUND_BINDING_REF,AUTHOR_MANIFEST_REF=AUTHOR_MANIFEST_REF))
    pins=obj(PINS);same(set(pins['files']),{p.name for p in ACTOR_ROOT.glob('*.py')},'complete original actor source membership')
    for name,digest in pins['files'].items():same(sha(regular(ACTOR_ROOT/name)),digest,'complete original actor member '+name)
    request=obj(value['request']);baseline=obj(value['baseline'])
    identity=baseline.get('identity');need(type(identity)is dict,'actual completed118 identity required')
    literal_inverse(read(value['core']),read(files['binding_core118.py']),core_values(request,identity,files['context118.py']))
    literal_inverse(read(value['epoch']),read(files['epoch_install118.py']),dict(APK=identity['apk_sha256'],
        PHONE_READY=True,SOURCE_MANIFEST_SHA=identity['source_manifest_sha256'],BASELINE_REF=value['baseline']))
    same(read(value['ordinary_binding_module']),read(files['ordinary_install_binding118.py']),'unchanged complete ordinary binding validator')
    api=obj(value['installation_api']);wrapper=source(api['verifier'],'handoff118_installer_wrapper');contract=wrapper.contract()
    same(wrapper.BOUND_CONFIG,api['config'],'exact complete installer configuration')
    same(wrapper.BOUND_PRODUCER_REF,api['producer'],'exact actual installer producer')
    # Initialize the unchanged115 context before importing its transitive
    # historical115/114 baseline modules. This constructs no Phone.
    c,o=contract.actor_context(api['config']);o.verify_host_code()
    core=source(value['core'],'binding_core118');proof=core.verify_request(request)
    same(proof,baseline['verification'],'complete installed and officially recovered baseline')
    same(proof['identity'],identity,'full actual execution identity')
    need(proof.get('official118_recovery_completed')is True and proof.get('grants_start_or_input_authority')is False,
         'true official118 ACK plus owned cleanup, no live input grant')
    epoch=source(value['epoch'],'epoch_install118');same(epoch.b,core,'one source-pinned complete baseline consumer')
    same(epoch.validate_baseline(baseline),proof,'complete actual epoch baseline')
    ordinary=source(value['ordinary_binding_module'],'ordinary_install_binding118')
    same(ordinary.e,epoch,'one exact118 epoch consumer')
    same(ordinary.validate(read(value['current_install_binding']),identity,read),obj(value['current_install_binding']),
         'complete ordinary installation binding; live idle remains unverified')
    if _CACHE is not None:
        prior,o0=_CACHE;same(prior,value,'one immutable handoff per interpreter')
        same(o0.verify_install_binding(),obj(value['current_install_binding']),'original live entry metadata remains bound')
        return o0
    need(o.ROOT==ACTOR_ROOT and o.APK==OLD_APK and o.SOURCE_MANIFEST_SHA==OLD_SOURCE and o.m.APK==OLD_APK
         and o.PHONE_READY is True and getattr(o,'_bounded_policy_transport',False)
         and not hasattr(o,'_official118_recovery_binding'),'unchanged original actor before explicit completed118 seam')
    raw=regular(ACTOR_ROOT/'ordinary_vd.py').decode()
    o._ordinary118_install_binding_module=ordinary;o._ordinary118_binding_ref=value['current_install_binding']
    import_seam=('import ordinary_install_binding as ordinary_install','ordinary_install=_ordinary118_install_binding_module')
    derivation=[derive_metadata_entry(o,raw,'new_install_binding_context',[import_seam]),
        derive_metadata_entry(o,raw,'verify_install_binding',[
            ("raw=regular(ROOT/'CURRENT-INSTALL-BINDING.json')","raw=regular(Path(_ordinary118_binding_ref['path']))"),import_seam])]
    # PHONE_READY describes the proven installed/recovered code identity only.
    # Ordinary Phone.idle, fresh Create/Start, main/cover fences and TTL checks
    # remain unchanged and have not run in this loader.
    o.APK=identity['apk_sha256'];o.SOURCE_MANIFEST_SHA=identity['source_manifest_sha256'];o.m.APK=o.APK
    o.INSTALL_BINDING_SHA=value['current_install_binding']['sha256'];o.PHONE_READY=True
    same(o.verify_install_binding(),obj(value['current_install_binding']),'whole ordinary metadata entry validates actual completed118')
    o._ordinary118_handoff_proof=dict(schema='hepta.ordinary118.actor-handoff-proof.v1',verified=True,
        binding=BOUND_BINDING_REF,author=AUTHOR_MANIFEST_REF,identity=copy.deepcopy(identity),baseline=value['baseline'],
        installation_api=value['installation_api'],derivation=derivation,original_actor_pins=PINS,transport=TRANSPORT,
        phone_operations=0,Phone_constructed=False,operation_locks=0,current_idle_verified=False,
        grants_start_or_input_authority=False,business_qualified=False)
    _CACHE=(copy.deepcopy(value),o)
    return o
