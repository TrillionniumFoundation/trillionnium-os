"""Independent complete-source business actor after the real118 parent handoff.

Public API: load_business_actor(binding: pathlib.Path, parent_actor).
The caller must first load the complete original READY. This loader reconsumes
that immutable binding and actual baseline, then compiles a new source-derived
actor namespace. No old module, Phone class, function globals or sys.path are
modified. Importing and loading this module never constructs a Phone.
"""
from pathlib import Path
import ast,builtins,copy,hashlib,json,re,stat,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
ROOT=B/'ordinary118-readonce-business-e57dd0181fd1-r4'
PARENT_ROOT=B/'ordinary118-readonce-e57dd0181fd1-20261203-r4'
ACTOR_ROOT=B/'ordinary115-two-app-369b-r2'
BOUND_BINDING_REF=None
AUTHOR_MANIFEST_REF=None
SDK=dict(path=str(T/'actual118-complete-sdk-classes/actual118-sdk-classes.jar'),bytes=3619851,
 sha256='fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92')
NOTES_ROOT=B/'ordinary118-notes-choice-candidate-mobilemodels-r1'
SELECTOR_ROOT=Path('/home/qq/hepta-xiaomi-selector-diagnostic118-e57dd0181fd1-20261203-r1')
PROOFS={
 'notes':dict(path=str(NOTES_ROOT/'RESULT.json'),bytes=7837,sha256='17f11bf834a1e9de268e850b08b5ac2cbc93687e651eb4a72242311bb6c968c7'),
 'notes_sdk':dict(path=str(NOTES_ROOT/'SDK-RESULT.json'),bytes=2882,sha256='f57cd76873f1c1ac2df81b95a3000cbf72bd2b2e422b1d098ecbe606c48be640'),
 'notes_scope':dict(path=str(NOTES_ROOT/'SCOPE-RESULT.json'),bytes=17792,sha256='da03a491e903bae0a9aa4e37ccbe6c0ab8e252ff8f2ee2006ac6b906279439af'),
 'selector':dict(path=str(SELECTOR_ROOT/'RESULT.json'),bytes=5918,sha256='f862593636eb7b5b9afb68c130354840c506f26db0c52f549418b87f23e7c8cc'),
 'selector_sdk':dict(path=str(SELECTOR_ROOT/'PARSE-RESULT.json'),bytes=5255,sha256='78a8d30ccb566baa6263b8c049d67c6e3db779617cad58849a0782edc40b301f')}
_CACHE=None

def need(value,message):
    if not value:raise ValueError(message)

def sha(raw):return hashlib.sha256(raw).hexdigest()

def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()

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
    p=Path(path);need(p.is_absolute() and p.resolve()==p and any(root in p.parents for root in(B,T,SELECTOR_ROOT)),
                      'canonical pinned complete HOST path')
    a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=512*1024*1024,'bounded single-link regular file')
    raw=p.read_bytes();z=p.lstat()
    need(all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
      'full source/input changed during read');return raw

def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes'])is int and row['bytes']>=0
      and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),'UNBOUND exact full reference')
    raw=regular(row['path']);same((len(raw),sha(raw)),(row['bytes'],row['sha256']),'complete bytes and full SHA256');return raw

def obj(row):return decode(read(row))

def source(row,name):
    m=types.ModuleType(name);m.__file__=row['path'];exec(compile(read(row),row['path'],'exec'),m.__dict__);return m

def bind_literals(raw,values):
    text=raw.decode();found={}
    for n in ast.parse(text).body:
        if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in values:
            key=n.targets[0].id;need(key not in found and ast.literal_eval(n.value)is None,'one UNBOUND metadata assignment')
            found[key]=ast.get_source_segment(text,n)
    same(set(found),set(values),'complete explicit binding sites');out=text
    for key,value in values.items():
        same(out.count(found[key]),1,'unique literal site');out=out.replace(found[key],key+'='+repr(value),1)
    return out.encode()

def author(row):
    v=obj(row);same(set(v),{'schema','frozen','source_root','files','phone_operations'},'closed business author manifest')
    same(v['schema'],'hepta.ordinary118.business-author-freeze.v1','business source freeze')
    same(v['frozen'],True,'whole source frozen');same(v['phone_operations'],0,'source-only author')
    same(set(v['files']),{'derive_business118.py','business118_loader.py','bind_business118.py','test_business118.py'},'whole reviewed author closure')
    root=Path(v['source_root']);need(root.is_absolute() and root.resolve()==root and B in root.parents,'canonical author root')
    for name,item in v['files'].items():same(item['path'],str(root/name),'fixed member path');read(item)
    return v

def scopes(value):
    same(value,PROOFS,'the two actual118 SDK proof closures, not synthetic live identities')
    notes=obj(value['notes']);ns=obj(value['notes_sdk']);scope=obj(value['notes_scope'])
    selector=obj(value['selector']);ss=obj(value['selector_sdk']);read(SDK)
    same(notes['schema'],'hepta.actual118.managed-notes-choice-host-execution.v1','actual Notes HOST run')
    same((notes['all_pass'],notes['host_cases'],notes['host_cases_passed'],notes['sdk_checks']),(True,71,71,24),'complete Notes regression')
    same(notes['sdk'],SDK,'real signed118 production SDK');same(notes['sdk_result'],value['notes_sdk'],'same actual SDK result')
    same(notes['scope_result'],value['notes_scope'],'same whole-module regression')
    same(notes['production_overlays'],False,'no production mock overlays');same(notes['android_ports'],[],'no Android ports')
    same(notes['original_inputs_unchanged'],True,'original sources unchanged')
    same((ns['all_pass'],ns['checks'],ns['production_classes_loaded_from_exact_sdk']),(True,24,True),'actual Notes SDK classes')
    same(ns['sdk_sha256'],SDK['sha256'],'actual SDK full pin')
    same(ns['fixture_is_actual_installed_identity'],False,'synthetic fixture never supplies phone UID')
    same((scope['all_pass'],scope['cases'],scope['cases_passed'],scope['original_module_globals_modified']),
         (True,71,71,False),'complete original choice functions tested without mutation')
    same(selector['schema'],'hepta.actual118.xiaomi-selector-diagnostic-host.v1','actual selector SDK run')
    same((selector['all_pass'],selector['negative_checks'],selector['production_overlays']),(True,5,False),'actual selector positives and refusals')
    same(selector['sdk'],SDK,'same actual118 SDK');same(selector['parser_result'],value['selector_sdk'],'same exact parser result')
    same(ss['schema'],'hepta.actual118.xiaomi-selector-diagnostic-parser.v1','real selector purpose')
    same((ss['all_pass'],ss['negative_checks'],ss['diagnostic_only'],ss['production_classes_loaded_from_exact_sdk']),
         (True,5,True,True),'actual diagnostic only proof')
    for key in('quantity_modification_authorized','variant_selection_authorized','confirmation_navigation_authorized',
               'order_submission_authorized','payment_authorized','page_route_bound','installed_identity_verified',
               'owned_display_verified','execution_target_binding_created','model_action_created','business_verified'):
        same(ss[key],False,'diagnostic proof does not grant '+key)
    for row in notes['inputs']:read(row)
    read(notes['source_derivation'])
    for row in selector['inputs']:read(row)
    for report,key in ((notes,'processes'),(selector,'stages')):
        same(report['phone_operations'],0,'HOST-only scope qualification')
        for stage in report[key]:
            same(stage['exit_code'],0,'actual compiler/JVM stage passed');read(stage['stdout']);read(stage['stderr'])
            same(stage['stderr']['bytes'],0,'complete empty stage stderr')
    return notes['candidate']

def parent_context(ready_ref,parent_actor):
    same(ready_ref['path'],str(PARENT_ROOT/'READY.json'),'one completed parent READY')
    ready=obj(ready_ref);same(ready['schema'],'hepta.ordinary118.source-bound-handoff-ready.v1','official parent READY')
    same(ready['passed'],True,'actual installation and ACK must have passed')
    for key in('loader','binding','baseline','installation_stage_bundle','ack_stage_bundle'):read(ready[key])
    same(ready['loader']['path'],str(PARENT_ROOT/'ordinary118_handoff.py'),'original recovered parent loader')
    same(ready['binding']['path'],str(PARENT_ROOT/'HANDOFF-BINDING.json'),'original recovered parent binding')
    value=obj(ready['binding']);baseline=obj(ready['baseline']);proof=ready['proof']
    same(value['ready'],True,'completed parent binding');same(value['version_code'],118,'same installed118')
    same(value['baseline'],ready['baseline'],'parent baseline ref')
    same(proof['baseline'],ready['baseline'],'actual parent proof ref')
    same(baseline['identity'],proof['identity'],'same full actual identity')
    same(proof['verified'],True,'parent loader actually consumed complete evidence')
    same(baseline['verification']['official118_recovery_completed'],True,'actual official Clear/CAS/ACK and cleanup')
    same(baseline['verification']['grants_start_or_input_authority'],False,'historical baseline is not a live dispatch grant')
    need(type(parent_actor)is types.ModuleType and parent_actor.__file__==str(ACTOR_ROOT/'ordinary_vd.py'),
      'already-verified original ordinary actor module required')
    same(parent_actor._ordinary118_handoff_proof,proof,'same actual parent loader proof')
    same(parent_actor.ROOT,ACTOR_ROOT,'original session root unchanged')
    for field,key in(('APK','apk_sha256'),('SOURCE_MANIFEST_SHA','source_manifest_sha256'),
                      ('HOST_BOOT','host_boot'),('PHONE_BOOT','phone_boot'),('SERIAL','serial')):
        same(getattr(parent_actor,field),proof['identity'][key],'parent execution identity '+field)
    need(parent_actor.PHONE_READY is True and parent_actor.HEAD is None and parent_actor._bounded_policy_transport is True,
      'parent installed/recovered transport binding required')
    same(parent_actor._ordinary118_binding_ref,value['current_install_binding'],'same parent current binding')
    read(value['transport'])
    same(parent_actor._bounded_policy_transport_ref,value['transport'],'same bounded transport closure')
    parent_actor.verify_host_code()
    same(parent_actor.verify_install_binding(),obj(value['current_install_binding']),'complete current installed/recovered baseline')
    need(parent_actor.owned.p is parent_actor.p,'one already-bound original ownership reader')
    for method in('__init__','command'):
        fn=getattr(parent_actor.Phone,method)
        need(fn.__code__.co_filename==str(ACTOR_ROOT/'policy_transport.py'),'actual original bounded Phone transport method')
        cells=dict(zip(fn.__code__.co_freevars,(c.cell_contents for c in fn.__closure__ or())))
        need(cells.get('o') is parent_actor,'bounded transport closes over this exact parent actor')
    return ready,value,proof['identity']

def import_actor(row,choice_row,parent_actor):
    choice=source(choice_row,'automatic_choice118_business')
    ui=types.ModuleType('ui_common')
    for name in('need','sha','encoded','put'):setattr(ui,name,getattr(parent_actor,name))
    pil=types.ModuleType('PIL');pil.Image=parent_actor.Image
    custom={'ui_common':ui,'PIL':pil,'runtime_observation':parent_actor.p,'automatic_choice118_business':choice,
      'owned_session':parent_actor.owned,'ordinary_install_binding118':parent_actor._ordinary118_install_binding_module,
      'verified_parent118':parent_actor}
    std={'argparse','fcntl','hashlib','io','json','os','re','shlex','stat','subprocess','sys','time','types','uuid','pathlib','xml.etree'}
    def closed_import(name,globals=None,locals=None,fromlist=(),level=0):
        need(level==0,'no relative actor imports')
        if name in custom:return custom[name]
        need(name in std,'actor import outside complete reviewed closure: '+str(name))
        return builtins.__import__(name,globals,locals,fromlist,0)
    m=types.ModuleType('ordinary118_business_actor');m.__file__=row['path']
    m.__dict__['__builtins__']=dict(vars(builtins),__import__=closed_import)
    exec(compile(read(row),row['path'],'exec'),m.__dict__)
    return m,choice

def load_business_actor(binding:Path,parent_actor):
    global _CACHE
    need(isinstance(binding,Path) and binding.is_absolute() and binding.resolve()==binding,'absolute canonical business binding Path')
    read(BOUND_BINDING_REF);same(str(binding),BOUND_BINDING_REF['path'],'only the exact bound business export')
    same(str(binding),str(ROOT/'BUSINESS-BINDING.json'),'fixed independent export root')
    value=obj(BOUND_BINDING_REF)
    same(set(value),{'schema','ready','version_code','parent_ready','author','scope_proofs','actor','choice',
      'actor_derivation','choice_derivation','phone_operations','grants_start_or_input_authority'},'closed business binding')
    same(value['schema'],'hepta.ordinary118.business-binding.v1','business binding schema')
    same((value['ready'],value['version_code'],value['phone_operations'],value['grants_start_or_input_authority']),
      (True,118,0,False),'binding is host-only and depends on actual118 parent')
    same(value['author'],AUTHOR_MANIFEST_REF,'one exact reviewed author')
    manifest=author(AUTHOR_MANIFEST_REF);files=manifest['files']
    same(regular(Path(__file__).resolve()),bind_literals(read(files['business118_loader.py']),
      dict(BOUND_BINDING_REF=BOUND_BINDING_REF,AUTHOR_MANIFEST_REF=AUTHOR_MANIFEST_REF)),
      'whole bound business loader differs only in the two explicit metadata literals')
    ready,parent,identity=parent_context(value['parent_ready'],parent_actor)
    notes_choice=scopes(value['scope_proofs']);derive=source(files['derive_business118.py'],'business118_whole_source_deriver')
    choice_raw,choice_proof=derive.choice(read(notes_choice))
    actor_raw,actor_proof=derive.actor(regular(ACTOR_ROOT/'ordinary_vd.py'),identity,parent['current_install_binding'])
    same(value['choice']['path'],str(ROOT/'automatic_choice118_business.py'),'fixed complete business choice source')
    same(value['actor']['path'],str(ROOT/'ordinary118_business_actor.py'),'fixed complete new actor source')
    same(read(value['choice']),choice_raw,'complete choice derivation');same(obj(value['choice_derivation']),choice_proof,'whole scope inverse')
    same(read(value['actor']),actor_raw,'complete actor derivation');same(obj(value['actor_derivation']),actor_proof,'whole actor inverse')
    if _CACHE is not None:
        old,original,actor=_CACHE;same(old,value,'one immutable business export per interpreter')
        need(original is parent_actor,'same actual parent actor');return actor
    before=dict(parent_actor.__dict__);phone_before=dict(parent_actor.Phone.__dict__)
    m_before=dict(parent_actor.m.__dict__);owned_policy=parent_actor.owned.current_policy
    actor,choice=import_actor(value['actor'],value['choice'],parent_actor)
    need(set(before)==set(parent_actor.__dict__) and all(parent_actor.__dict__[k] is v for k,v in before.items()),
      'business composition must not write parent module globals')
    need(set(phone_before)==set(parent_actor.Phone.__dict__) and all(parent_actor.Phone.__dict__[k] is v for k,v in phone_before.items()),
      'business composition must not patch the original Phone class')
    need(set(m_before)==set(parent_actor.m.__dict__) and all(parent_actor.m.__dict__[k] is v for k,v in m_before.items())
      and parent_actor.owned.current_policy is owned_policy,'original observation and policy closures unchanged')
    for key in('ROOT','APK','SOURCE_MANIFEST_SHA','HOST_BOOT','PHONE_BOOT','LOCK','LOCK_ID','SERIAL','ADB','PKG','PHONE_READY'):
        same(getattr(actor,key),getattr(parent_actor,key),'exact shared execution identity '+key)
    need(actor is not parent_actor and actor.Phone is not parent_actor.Phone and actor.m is not parent_actor.m
      and choice is not parent_actor.automatic_choice,'independent full-source namespaces')
    same(actor.verify_install_binding(),obj(parent['current_install_binding']),'new static metadata entry reconsumes complete original baseline')
    actor._business118_export_proof=dict(schema='hepta.ordinary118.business-actor-proof.v1',verified=True,
      binding=BOUND_BINDING_REF,parent_ready=value['parent_ready'],author=AUTHOR_MANIFEST_REF,
      actor=value['actor'],choice=value['choice'],scope_proofs=value['scope_proofs'],
      original_parent_globals_changed=False,original_Phone_patched=False,Phone_constructed=False,
      phone_operations=0,current_idle_verified=False,grants_start_or_input_authority=False,business_qualified=False)
    _CACHE=(copy.deepcopy(value),parent_actor,actor);return actor
