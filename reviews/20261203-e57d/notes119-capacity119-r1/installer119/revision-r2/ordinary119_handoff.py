"""Whole-source119 ordinary/business actor after one real normal118 update.

load_business_actor(binding: pathlib.Path) returns the complete derived actor.
The actual118 official ACK remains historical. No new Clear, ACK, Phone, lock,
preference, task or live admission is created by this HOST-only loader.
"""
from pathlib import Path
import ast,builtins,copy,hashlib,json,re,stat,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'ordinary119-completed-mobilemodels-r1'
ACTOR_ROOT=B/'ordinary115-two-app-369b-r2'
BOUND_BINDING_REF=None
AUTHOR_MANIFEST_REF=None
_SOURCES={}
_CACHE=None

def need(value,message):
    if not value:raise ValueError(message)

def same(a,b,message):
    need(type(a)is type(b),message+': type')
    if type(a)is dict:
        need(set(a)==set(b),message+': fields')
        for key in a:same(a[key],b[key],message+'.'+key)
    elif type(a)in(list,tuple):
        need(len(a)==len(b),message+': length')
        for x,y in zip(a,b):same(x,y,message)
    else:need(a==b,message)

def read(row):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'} and type(row['bytes'])is int
        and row['bytes']>=0 and re.fullmatch('[0-9a-f]{64}',str(row['sha256'])),
        'UNBOUND complete119 source reference')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
        and all(getattr(a,key)==getattr(z,key)for key in
            ('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        'whole119 source/evidence changed')
    return raw

def decode(raw):
    def pairs(items):
        out={}
        for key,value in items:need(key not in out,'duplicate119 binding member');out[key]=value
        return out
    return json.loads(raw,object_pairs_hook=pairs,
        parse_constant=lambda _:(_ for _ in()).throw(ValueError('nonfinite119 metadata')))

def obj(row):return decode(read(row))

def source(row,name,custom=None):
    raw=read(row);key=(row['path'],row['sha256'],name)
    need(all(old==key for old in _SOURCES if old[2]==name),'one exact119 metadata source per module alias')
    custom={}if custom is None else custom
    if key not in _SOURCES:
        need(name not in sys.modules,'metadata alias already belongs to another module')
        module=types.ModuleType(name);module.__file__=row['path']
        if custom:
            allowed={'pathlib','hashlib','json','stat','types'}
            def imported(name,globals=None,locals=None,fromlist=(),level=0):
                need(level==0,'no relative metadata imports')
                if name in custom:return custom[name]
                need(name in allowed,'metadata import outside exact closed source set')
                return builtins.__import__(name,globals,locals,fromlist,0)
            module.__dict__['__builtins__']=dict(vars(builtins),__import__=imported)
        exec(compile(raw,row['path'],'exec'),module.__dict__)
        functions=code_identity(module)
        _SOURCES[key]=(module,dict(custom),functions)
    module,original,functions=_SOURCES[key]
    same(set(original),set(custom),'same closed metadata import set')
    need(all(original[key]is value for key,value in custom.items()),'same actual source-bound module identities')
    current=code_identity(module)
    need(module.__file__==row['path']and module.__name__==name and sys.modules.get(name,module)is module
        and set(current)==set(functions)and all(current[key][0]is value[0]and current[key][1]is value[1]
            for key,value in functions.items()),'complete metadata source and code identity unchanged')
    return module

def code_identity(module):
    result={}
    for name,value in vars(module).items():
        if isinstance(value,types.FunctionType)and value.__module__==module.__name__:
            result[name]=(value,value.__code__)
        elif isinstance(value,type)and value.__module__==module.__name__:
            for child,method in vars(value).items():
                if isinstance(method,(staticmethod,classmethod)):method=method.__func__
                if isinstance(method,types.FunctionType):result[name+'.'+child]=(method,method.__code__)
    return result

def imports_actor(row,choice_row,parent,metadata):
    choice=source(choice_row,'automatic_choice119_business')
    ui=types.ModuleType('ui_common')
    for name in('need','sha','encoded','put'):setattr(ui,name,getattr(parent,name))
    pil=types.ModuleType('PIL');pil.Image=parent.Image
    custom={'ui_common':ui,'PIL':pil,'runtime_observation':parent.p,'owned_session':parent.owned,
        'automatic_choice119_business':choice,'ordinary_install_binding119':metadata,
        'verified_parent118':parent}
    standard={'argparse','fcntl','hashlib','io','json','os','re','shlex','stat','subprocess','sys','time','types',
        'uuid','pathlib','xml.etree'}
    def imported(name,globals=None,locals=None,fromlist=(),level=0):
        need(level==0,'no relative119 actor imports')
        if name in custom:return custom[name]
        need(name in standard,'119 actor import outside reviewed complete source closure')
        return builtins.__import__(name,globals,locals,fromlist,0)
    module=types.ModuleType('ordinary119_complete_business_actor');module.__file__=row['path']
    module.__dict__['__builtins__']=dict(vars(builtins),__import__=imported)
    exec(compile(read(row),row['path'],'exec'),module.__dict__)
    return module,choice

def owner_proof(c,row):
    c.same(row,c.OWNER_PROOF,'one real119 Goal/Notes/selector SDK regression')
    value=c.obj(row);c.fields(value,dict(schema='hepta.normal119.actual-sdk-owner-host-regression.v1',
        passed=True,phone_operations=0,production_overlays=[],android_ports=[],business_verified=False,
        installed_identity_verified=False,current_phone_admission_granted=False,original_assertions_retained=True),
        'actual119 classes executed; no fixture identity promoted')
    c.same(value['sdk'],c.SDK_JAR,'actual119 SDK full identity');c.read_ref(value['sdk'])
    for group in('source_files','host_tools','results'):
        for item in value[group].values():c.read_ref(item)
    c.read_ref(value['json_runtime'])
    c.same([stage['label']for stage in value['stages']],['compile','goals','notes','selector'],'complete actual JVM sequence')
    for stage in value['stages']:
        c.same(stage['exit_code'],0,'real119 SDK stage passed');c.read_ref(stage['stdout'])
        c.same(c.read_ref(stage['stderr']),b'','complete stage stderr')
    goals=c.obj(value['results']['goals']);notes=c.obj(value['results']['notes']);selector=c.obj(value['results']['selector'])
    c.fields(goals,dict(schema='hepta.actual119.three-owner-parser-proof.v1',all_pass=True,negative_checks=4,
        phone_operations=0,production_classes_loaded_from_exact_sdk=True,production_classes_overlaid=False,
        host_android_ports=[],business_verified=False),'actual three owners remain unexecuted goals')
    c.same(len(goals['goals']),3,'three exact actual119 owner parses')
    c.fields(notes,dict(schema='hepta.actual119.managed-notes-selected-scope-sdk.v1',all_pass=True,checks=24,
        sdk_sha256=c.SDK_JAR['sha256'],fixture_is_actual_installed_identity=False,
        production_classes_loaded_from_exact_sdk=True,production_classes_overlaid=False,android_ports=[],
        phone_operations=0,grants_dispatch_authority=False,business_verified=False),'actual119 managed Notes parse')
    c.fields(selector,dict(schema='hepta.actual119.xiaomi-selector-diagnostic-parser.v1',all_pass=True,
        negative_checks=5,diagnostic_only=True,production_classes_loaded_from_exact_sdk=True,
        production_classes_overlaid=False,host_android_ports=[],phone_operations=0,
        quantity_modification_authorized=False,variant_selection_authorized=False,
        confirmation_navigation_authorized=False,order_submission_authorized=False,payment_authorized=False,
        page_route_bound=False,installed_identity_verified=False,owned_display_verified=False,
        execution_target_binding_created=False,model_action_created=False,business_verified=False),
        'actual selector parser grants no shopping effect')
    return value

def load_business_actor(binding:Path):
    global _CACHE
    need(isinstance(binding,Path) and binding.is_absolute() and binding.resolve()==binding,
        'absolute canonical119 handoff binding required')
    same(str(binding),str(ROOT/'HANDOFF-BINDING.json'),'one fixed complete119 handoff root')
    read(BOUND_BINDING_REF);same(str(binding),BOUND_BINDING_REF['path'],'one exact119 source-bound binding')
    value=obj(BOUND_BINDING_REF)
    same(set(value),{'schema','ready','version_code','root','author','verifier','actual_result','baseline',
        'current_install_binding','ordinary_binding_module','parent118_ready','business118_export',
        'owner119_proof','actor','choice','actor_derivation','choice_derivation'},'closed complete119 handoff')
    same((value['schema'],value['ready'],value['version_code'],value['root']),
        ('hepta.ordinary119.source-bound-handoff.v1',True,119,str(ROOT)),'real installed119 handoff required')
    same(value['author'],AUTHOR_MANIFEST_REF,'one exact119 author source freeze')
    author=obj(AUTHOR_MANIFEST_REF);files=author['files']
    same(author['schema'],'hepta.normal119.author-source-freeze.v1','complete actual119 source author')
    same((author['frozen'],author['phone_operations']),(True,0),'immutable HOST source')
    for item in files.values():read(item)
    verifier=source(value['verifier'],'ordinary119_actual_installation_consumer')
    k=verifier.bootstrap(verifier.CONTRACT_REF,'normal119_complete_contract');context=k.load();c=context['c']
    c.same(context['inputs']['author_manifest'],AUTHOR_MANIFEST_REF,'actual updater and handoff share exact whole source freeze')
    c.same(context['inputs']['parent_ready'],value['parent118_ready'],'same actual118 historical parent')
    c.same(context['inputs']['business_export'],value['business118_export'],'same actual full business predecessor')
    c.same(c.regular(Path(__file__).resolve()),k.metadata_bind(c,read(files['ordinary119_handoff.py']),
        dict(BOUND_BINDING_REF=BOUND_BINDING_REF,AUTHOR_MANIFEST_REF=AUTHOR_MANIFEST_REF)),
        'whole119 loader metadata-only inverse')
    parent=context['parent'];parent_ready=context['ready'];baseline=obj(value['baseline']);identity=baseline['identity']
    expected=copy.deepcopy(parent._ordinary118_handoff_proof['identity'])
    expected.update(apk_sha256=c.APK['sha256'],source_manifest_sha256=c.SOURCE_MANIFEST['sha256'])
    same(identity,expected,'only actual APK/source change across same UID/signer/boot')
    same(value['ordinary_binding_module']['path'],str(ROOT/'ordinary_install_binding119.py'),'canonical installed119 metadata module')
    same(value['current_install_binding']['path'],str(ROOT/'CURRENT-INSTALL-BINDING.json'),'canonical current119 binding')
    same(read(value['ordinary_binding_module']),k.metadata_bind(c,read(files['ordinary_install_binding119.py']),
        dict(BASELINE_REF=value['baseline'],VERIFY_REF=value['verifier'],RESULT_REF=value['actual_result'],
             CURRENT_REF=value['current_install_binding'],EXPECTED_IDENTITY=identity)),
        'whole static119 metadata consumer inverse')
    metadata=source(value['ordinary_binding_module'],'ordinary119_complete_installation_binding',
        {'actual119_install_verifier':verifier})
    same(metadata.baseline(),baseline,'actual119 PM replay and unchanged official118 ACK')
    same(baseline['parent118_ready'],value['parent118_ready'],'same full historical recovered epoch')
    scopes=owner_proof(c,value['owner119_proof'])
    derive=source(files['derive_actor119.py'],'ordinary119_complete_source_deriver')
    old_business=c.obj(value['business118_export']);old_notes=c.obj(old_business['scope_proofs']['notes'])
    choice_raw,choice_proof=derive.choice(c.read_ref(old_notes['candidate']))
    actor_raw,actor_proof=derive.actor(c.regular(ACTOR_ROOT/'ordinary_vd.py'),identity,value['current_install_binding'])
    same(value['choice']['path'],str(ROOT/'automatic_choice119_business.py'),'one complete119 selection source')
    same(value['actor']['path'],str(ROOT/'ordinary119_business_actor.py'),'one complete119 actor source')
    same(read(value['choice']),choice_raw,'whole exact119 selection derivation')
    same(obj(value['choice_derivation']),choice_proof,'complete choice inverse')
    same(read(value['actor']),actor_raw,'whole original actor plus static119 metadata')
    same(obj(value['actor_derivation']),actor_proof,'complete actor inverse')
    if _CACHE is not None:
        old,parent0,actor=_CACHE;same(old,value,'one119 export per interpreter')
        need(parent0 is parent,'one full historical parent module')
        same(actor.verify_install_binding(),obj(value['current_install_binding']),'complete repeated119 installed binding')
        return actor
    before=dict(parent.__dict__);phone_before=dict(parent.Phone.__dict__)
    observation_before=dict(parent.m.__dict__);owned_policy=parent.owned.current_policy
    actor,choice=imports_actor(value['actor'],value['choice'],parent,metadata)
    need(set(before)==set(parent.__dict__) and all(parent.__dict__[key]is item for key,item in before.items()),
        '119 source composition cannot alter historical parent globals')
    need(set(phone_before)==set(parent.Phone.__dict__)
        and all(parent.Phone.__dict__[key]is item for key,item in phone_before.items()),'original Phone never patched')
    need(set(observation_before)==set(parent.m.__dict__)
        and all(parent.m.__dict__[key]is item for key,item in observation_before.items())
        and parent.owned.current_policy is owned_policy,'original observations and owned policy unchanged')
    for field in('ROOT','HOST_BOOT','PHONE_BOOT','SERIAL','ADB','PKG','LOCK','LOCK_ID','PHONE_READY'):
        same(getattr(actor,field),getattr(parent,field),'same original execution boundary '+field)
    same((actor.APK,actor.SOURCE_MANIFEST_SHA),(identity['apk_sha256'],identity['source_manifest_sha256']),
        'new119 execution identity from actual complete PM proof')
    same(actor.verify_install_binding(),obj(value['current_install_binding']),'actual new ordinary entry consumes full119 binding')
    need(actor is not parent and actor.Phone is not parent.Phone and actor.m is not parent.m
        and choice is not parent.automatic_choice,'independent whole-source119 namespaces')
    actor._ordinary119_handoff_proof=dict(schema='hepta.ordinary119.actor-handoff-proof.v1',verified=True,
        binding=BOUND_BINDING_REF,author=AUTHOR_MANIFEST_REF,identity=copy.deepcopy(identity),baseline=value['baseline'],
        actual_result=value['actual_result'],verifier=value['verifier'],parent118_ready=value['parent118_ready'],
        business118_export=value['business118_export'],owner119_proof=value['owner119_proof'],
        actor=value['actor'],choice=value['choice'],actor_derivation=value['actor_derivation'],
        choice_derivation=value['choice_derivation'],original118_official_ack_preserved=True,new_clear_or_ack_performed=False,
        original_parent_globals_changed=False,original_Phone_patched=False,phone_operations=0,Phone_constructed=False,
        operation_locks=0,current_idle_verified=False,grants_start_or_input_authority=False,business_qualified=False)
    _CACHE=(copy.deepcopy(value),parent,actor)
    return actor
