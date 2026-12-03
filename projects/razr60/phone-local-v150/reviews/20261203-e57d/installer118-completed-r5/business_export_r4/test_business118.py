"""HOST-only full-source, selection and bounded-transport composition regression.

The actual SDK receipts are consumed, not synthesized. Runtime targets used
below are explicitly synthetic HOST fixtures and cannot supply phone identity.
No completed118 READY, live operation lock, Phone transport or device is used.
"""
from pathlib import Path
import ast,base64,builtins,copy,hashlib,json,os,stat,struct,sys,time,types
R=Path(__file__).resolve().parent

def load(path,name):
    m=types.ModuleType(name);m.__file__=str(path);exec(compile(path.read_bytes(),str(path),'exec'),m.__dict__);return m

def check(value,message):
    if not value:raise AssertionError(message)

def functions(raw):
    text=raw.decode();out={}
    for n in ast.parse(text).body:
        if isinstance(n,ast.FunctionDef):out[n.name]=ast.get_source_segment(text,n).encode()
        elif isinstance(n,ast.ClassDef):
            for f in n.body:
                if isinstance(f,ast.FunctionDef):out[n.name+'.'+f.name]=ast.get_source_segment(text,f).encode()
    return out

def profile_wire(p):
    def utf(s):b=s.encode('ascii');return struct.pack('>H',len(b))+b
    b=utf('hepta.profile-target.v1')+struct.pack('>iqi',p['user'],p['serial'],p['parent'])+utf(p['kind'])
    b+=struct.pack('>i',p['full_uid'])+utf(p['package'])+utf(p['component'])+struct.pack('>qi',p['version_code'],len(p['apk_hashes']))
    for k,v in sorted(p['apk_hashes'].items()):b+=utf(k)+utf(v)
    b+=struct.pack('>i',len(p['signers']))+b''.join(utf(x)for x in sorted(p['signers']))
    return base64.urlsafe_b64encode(b).rstrip(b'=').decode()

def main():
    check(len(sys.argv)==2,'one new HOST output directory')
    h=load(R/'business118_loader.py','test_business118_contract');d=load(R/'derive_business118.py','test_business118_derivation')
    out=Path(sys.argv[1]);check(out.is_absolute() and out.resolve()==out and h.B in out.parents and not out.exists(),'new canonical HOST fixture root')
    out.mkdir(mode=0o700)
    def put(name,value):
        p=out/name;raw=value if type(value)is bytes else h.encoded(value)
        with p.open('xb')as f:f.write(raw)
        return dict(path=str(p),bytes=len(raw),sha256=h.sha(raw))
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect','fcntl.flock',
          'os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise AssertionError('HOST test forbids '+event)
    sys.addaudithook(audit)
    rows=[]
    def case(name,accept,work):
        row=dict(name=name,expected='accept'if accept else'reject')
        try:work();row.update(observed='accept',passed=accept)
        except(RuntimeError,ValueError)as e:row.update(observed=type(e).__name__,error=str(e),passed=not accept)
        except Exception as e:row.update(observed=type(e).__name__,error=str(e),passed=False)
        rows.append(row)
    # Real receipts and all their exact source/stream references, not a test double.
    notes_ref=h.scopes(h.PROOFS);notes_raw=h.read(notes_ref);original=h.regular(h.ACTOR_ROOT/'ordinary_vd.py')
    notes=load(Path(notes_ref['path']),'test_frozen_notes_choice')
    choice_raw,choice_proof=d.choice(notes_raw);choice_ref=put('automatic_choice118_business-fixture.py',choice_raw)
    new=load(Path(choice_ref['path']),'test_independent_business_choice')
    case('whole selector scope inverse restores all41423 frozen Notes bytes',True,
      lambda:check(d.inverse(choice_raw,choice_proof['edits'])==notes_raw,'whole Notes inverse'))
    case('all complete choice functions remain byte-identical to Notes candidate',True,
      lambda:check(functions(choice_raw)==functions(notes_raw),'only one data tuple added'))
    case('existing complete reviewed scope membership retained in original order',True,
      lambda:check(new.LFMVL_REVIEWED_SCOPES[:-1]==notes.LFMVL_REVIEWED_SCOPES and len(new.LFMVL_REVIEWED_SCOPES)==len(notes.LFMVL_REVIEWED_SCOPES)+1,'one exact additional scope'))
    sdk=h.obj(h.PROOFS['notes_sdk']);p=notes.profile_wire(sdk['synthetic_profile_wire'])
    p.update(package=new.XIAOMI,component=new.XIAOMI+'/com.xiaomi.shop.HostSyntheticLauncher',full_uid=1010889,
      version_code=20261010,apk_hashes={'base':'95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373'})
    p=new.profile_wire(profile_wire(p))
    entry=dict(profile=p,package=new.XIAOMI,display_mode='profile_independent',model_profile=new.LFMVL,compute='npu',
      instance_key='profile:10:10:com.xiaomi.shop',user=10,user_serial=10,uid=p['full_uid'],signers=p['signers'])
    state=dict(owner=d.DIAGNOSTIC_OWNER,owner_sha256=d.DIAGNOSTIC_SHA,target_package=new.XIAOMI,target_user=10,
      automatic_instance_key=entry['instance_key'])
    case('frozen original scope refuses exact selector diagnostic',False,lambda:notes.lfm3vl_choice(entry,state))
    case('new complete function accepts exact209byte selector diagnostic and full profile',True,lambda:new.lfm3vl_choice(entry,state))
    for key,value in [('owner',d.DIAGNOSTIC_OWNER+' '),('owner',d.DIAGNOSTIC_OWNER+'然后支付。'),
      ('owner',d.DIAGNOSTIC_OWNER.replace('preview_open_sku','preview_open_confirmation')),
      ('owner_sha256','0'*64),('target_package',new.CTRIP),('target_user',0),('target_user',True),
      ('automatic_instance_key','personal:0:com.xiaomi.shop')]:
        s=dict(state);s[key]=value
        case('selector rejects mismatched '+key+' '+str(value),False,lambda s=s:new.lfm3vl_choice(entry,s))
    for key,value in [('uid',1010890),('user_serial',11),('compute','gpu'),('signers',['1'*64]),
      ('display_mode','personal_independent')]:
        e=copy.deepcopy(entry);e[key]=value
        case('selector retains original identity guard '+key,False,lambda e=e:new.lfm3vl_choice(e,state))
    for index,scope in enumerate(notes.LFMVL_REVIEWED_SCOPES):
        if scope[2]!=new.XIAOMI:continue
        s=dict(state,owner=scope[0],owner_sha256=scope[1])
        case('original reviewed Xiaomi owner unchanged '+str(index),True,
          lambda s=s:check(new.lfm3vl_choice(entry,s)==notes.lfm3vl_choice(entry,s),'original selected scope'))
    literal_one_tai='在小米商城准备购买1台AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。'
    case('unreviewed ordinary1台 owner remains rejected',False,
      lambda:new.lfm3vl_choice(entry,dict(state,owner=literal_one_tai,owner_sha256=h.sha(literal_one_tai.encode()))))
    # The identity below is a code-derivation fixture, never an installation or ACK proof.
    identity=dict(apk_sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3',
      source_manifest_sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
    current=dict(path=str(h.PARENT_ROOT/'CURRENT-INSTALL-BINDING.json'),bytes=1,sha256='5'*64)
    actor_raw,actor_proof=d.actor(original,identity,current);actor_ref=put('ordinary118_business_actor-fixture.py',actor_raw)
    case('whole independent actor inverse restores all57388 original bytes',True,
      lambda:check(d.inverse(actor_raw,actor_proof['edits'])==original,'whole actor inverse'))
    oldf,newf=functions(original),functions(actor_raw)
    changed={k for k in oldf if oldf[k]!=newf[k]}
    case('only two metadata functions and two static Phone delegates change',True,
      lambda:check(set(oldf)==set(newf) and changed=={'new_install_binding_context','verify_install_binding','Phone.__init__','Phone.command'},'complete function set and delta'))
    for name in('Phone.allow','Phone.wire','Phone.lock_check','Phone.idle','Phone.installed','physical','power_equal',
      'control_launch','automatic_read_choice','automatic_preflight','selected_target_scope','main'):
        if name not in oldf:continue
        case('complete original guard unchanged '+name,True,lambda name=name:check(oldf[name]==newf[name],'full original guard bytes'))
    for name,raw in [('changed original code',original.replace(b'720',b'721',1)),('changed original comment',original+b'\n'),
      ('truncated original',original[:-1])]:
        case('source derivation refuses '+name,False,lambda raw=raw:d.actor(raw,identity,current))
    for key,value in [('apk_sha256','0'*64),('source_manifest_sha256','0'*64)]:
        v=dict(identity);v[key]=value
        case('source derivation refuses alternate '+key,False,lambda v=v:d.actor(original,v,current))
    case('source derivation refuses unbound current metadata',False,lambda:d.actor(original,identity,None))
    case('business loader refuses UNBOUND binding before any parent or Phone use',False,
      lambda:h.load_business_actor(h.ROOT/'BUSINESS-BINDING.json',None))
    # Compose exact original operator and exact original transport in an isolated
    # HOST namespace. Only the test subclass's wire records argv; it cannot ADB.
    parent=types.ModuleType('synthetic_host_parent');parent.__file__=str(h.ACTOR_ROOT/'ordinary_vd.py')
    ui=types.ModuleType('ui_common')
    ui.need=lambda v,m:None if v else(_ for _ in()).throw(RuntimeError(m))
    ui.sha=h.sha;ui.encoded=h.encoded
    def ui_put(path,raw):
        with Path(path).open('xb')as f:f.write(raw)
    ui.put=ui_put
    runtime=types.ModuleType('runtime_observation');runtime.__file__=str(h.ACTOR_ROOT/'runtime_observation.py')
    # The install verifier compares this exact original read code object. Other
    # runtime operations are intentionally unavailable in this HOST fixture.
    runtime_code=compile(h.regular(Path(runtime.__file__)),runtime.__file__,'exec')
    reads=[c for c in runtime_code.co_consts if isinstance(c,types.CodeType) and c.co_name=='read']
    check(len(reads)==1,'one complete actual runtime read implementation')
    runtime.read=types.FunctionType(reads[0],runtime.__dict__)
    runtime.outer_recent=types.SimpleNamespace(UUID=r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}')
    # A new module namespace containing the complete actual owned source allows
    # the original actor's real identity-batch installer to validate its source.
    # It is not the live parent's module and performs no Phone/lock operation.
    owned=load(h.ACTOR_ROOT/'owned_session.py','synthetic_complete_owned_session')
    pil=types.ModuleType('PIL');pil.Image=object()
    custom={'ui_common':ui,'runtime_observation':runtime,'automatic_choice':notes,'owned_session':owned,'PIL':pil}
    def importer(name,g=None,l=None,fromlist=(),level=0):
        if name in custom:return custom[name]
        return builtins.__import__(name,g,l,fromlist,level)
    parent.__dict__['__builtins__']=dict(vars(builtins),__import__=importer)
    exec(compile(original,parent.__file__,'exec'),parent.__dict__)
    parent._ordinary118_install_binding_module=types.ModuleType('synthetic_unusable_install_metadata')
    adapter=load(h.ACTOR_ROOT/'policy_transport.py','synthetic_actual_source_bounded_adapter')
    transport=dict(path=str(h.ACTOR_ROOT/'TRANSPORT-ADAPTER.json'),bytes=1679,
      sha256='e7d77aab688cdce5323008976492831f585cf8480f11e4d5a4b3f499e7fcafbb')
    adapter.install(parent,transport)
    before=dict(parent.__dict__);before_phone=dict(parent.Phone.__dict__);before_choice=dict(notes.__dict__);before_policy=owned.current_policy
    cloned,selected=h.import_actor(actor_ref,choice_ref,parent)
    case('full actor compilation preserves every original parent global identity',True,
      lambda:check(set(before)==set(parent.__dict__) and all(parent.__dict__[k]is v for k,v in before.items()),'old parent untouched'))
    case('full actor compilation preserves original Phone and ownership closure',True,
      lambda:check(all(parent.Phone.__dict__[k]is v for k,v in before_phone.items()) and owned.current_policy is before_policy,'old Phone/policy untouched'))
    case('complete new choice module does not alter frozen Notes module',True,
      lambda:check(all(notes.__dict__[k]is v for k,v in before_choice.items()) and selected is not notes,'separate source namespaces'))
    check(cloned.Phone is not parent.Phone and cloned.m is not parent.m,'independent class and model namespace')
    class RecordingPhone(cloned.Phone):
        def wire(self,argv,label,timeout=20,allowed=(0,),deadline=None):
            self.recorded.append(dict(argv=argv,label=label,timeout=timeout,allowed=allowed,deadline=deadline));return 0,b'HOST-FIXTURE'
    command_out=out/'synthetic-phone-construction';command_out.mkdir(mode=0o700)
    ps=dict(display_id=777,remote='/data/local/tmp/hepta-vdisplay-profile-'+'1'*32,
      generation='11111111-2222-3333-4444-555555555555',display_name='HOST-synthetic-display',owner='HOST-only fixture',
      bound_display_readback=dict(display_name='HOST-synthetic-display',display_unique_id='HOST-synthetic-unique-id'))
    phone=RecordingPhone(command_out,-1,ps);phone.recorded=[]
    case('static init delegates exact original bounded init and records same transport',True,
      lambda:check(json.loads((command_out/'TRANSPORT-ADAPTER.json').read_bytes())==transport and phone.scripts==set(),'complete original init'))
    case('static command uses original single-shell serial/boot guard and wire',True,
      lambda:check(phone.command(['cat','/proc/uptime'],'host-read')==(0,b'HOST-FIXTURE')
        and parent.SERIAL in phone.recorded[-1]['argv'][2] and parent.PHONE_BOOT in phone.recorded[-1]['argv'][2], 'original bounded guard'))
    for cmd in (['input','-d','0','tap','10','10'],['input','-d','777','tap','10','10'],
      ['am','start','-n','com.xiaomi.shop/.Main'],['touch','/data/local/tmp/other'],['rm','-rf','files'],[] ):
        phone.input_deadline=time.monotonic()+5;old=len(phone.recorded)
        case('original full allow rejects '+repr(cmd),False,lambda cmd=cmd:phone.command(cmd,'host-refusal'))
        check(len(phone.recorded)==old,'rejected command never reached transport')
    cmd=['input','-d','777','tap','10','10'];phone.input_token=cmd;phone.input_deadline=time.monotonic()-1
    case('expired one-use input still refused before wire',False,lambda:phone.command(cmd,'expired'))
    phone.input_token=cmd;phone.input_deadline=time.monotonic()+5
    case('only matching synthetic owned token reaches same deadline-bound wire',True,
      lambda:check(phone.command(cmd,'owned-fixture')==(0,b'HOST-FIXTURE') and phone.input_token is None
        and phone.recorded[-1]['deadline']==phone.input_deadline,'original one-use authority consumption'))
    case('spent synthetic token cannot be dispatched twice',False,lambda:phone.command(cmd,'spent'))
    check(denied==[],'no forbidden process/network/lock operation attempted')
    result=dict(schema='hepta.ordinary118.business-export-host-regression.v1',all_pass=all(r['passed']for r in rows),
      cases=len(rows),cases_passed=sum(r['passed']for r in rows),details=rows,scope_proofs=h.PROOFS,
      choice=choice_ref,actor=actor_ref,choice_derivation=choice_proof,actor_derivation=actor_proof,
      synthetic_identity_not_phone_evidence=True,actual_parent_READY_loaded=False,actual118_ACK_tested=False,
      device_Phone_constructed=False,synthetic_recording_subclass_constructed=True,phone_operations=0,
      ADB_commands=0,operation_locks=0,original_parent_globals_changed=False,original_Phone_patched=False,
      business_qualified=False,grants_start_or_input_authority=False)
    ref=put('RESULT.json',result)
    print(json.dumps(dict(passed=result['all_pass'],cases=len(rows),cases_passed=result['cases_passed'],result=ref,
      failed=[r for r in rows if not r['passed']]),ensure_ascii=False,sort_keys=True))
    return 0 if result['all_pass']else 1

if __name__=='__main__':raise SystemExit(main())
