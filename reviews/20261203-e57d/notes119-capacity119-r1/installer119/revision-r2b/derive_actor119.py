"""Pure whole-source derivation for the independent118 business export.

This module does not load a Phone, alter the original actor, or grant an entry.
The parent completed118 handoff supplies the installed/recovered identity. Only
the exact managed Notes owner and selector diagnostic add selection coverage.
"""
import ast,hashlib

ORIGINAL_ACTOR_SHA='d32ec52b938b06e44f6fc64e8f8f7758fab78aeabbf4de626e4095aad92d432a'
NOTES_CHOICE_SHA='8c6d00b8200106d36fc8d203f1a1937d8b20b16876a5fcc2204b1ff6603c700e'
DIAGNOSTIC_OWNER='测试采集订单预览[preview_open_sku]：在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。'
# The complete authoritative task SHA is checked below, not accepted from CLI.
DIAGNOSTIC_SHA='a3593635ad2ddc40eba7173f306b301c11ce7a819791f1ef44ccc53ecb45c98f'

def need(value,message):
    if not value:raise ValueError(message)

def sha(raw):return hashlib.sha256(raw).hexdigest()

def replace_once(text,old,new,edits):
    need(type(old)is str and old and text.count(old)==1,'one complete source seam')
    need(old!=new,'derivation must describe a material source change')
    edits.append(dict(old=old,new=new));return text.replace(old,new,1)

def inverse(derived,edits):
    text=derived.decode('utf-8')
    for row in reversed(edits):
        need(set(row)=={'old','new'} and text.count(row['new'])==1,'unique full inverse seam')
        text=text.replace(row['new'],row['old'],1)
    return text.encode('utf-8')

def finish(original,text,edits,kind):
    raw=text.encode('utf-8');ast.parse(text)
    need(inverse(raw,edits)==original,'complete source inverse includes every original byte')
    return raw,dict(schema='hepta.ordinary119.business-whole-source-derivation.v1',kind=kind,
      original_bytes=len(original),original_sha256=sha(original),derived_bytes=len(raw),derived_sha256=sha(raw),
      edits=edits,whole_original_restored=True,phone_operations=0,original_source_written=False)

def choice(original):
    need(type(original)is bytes and sha(original)==NOTES_CHOICE_SHA,'exact frozen managed Notes candidate')
    need(sha(DIAGNOSTIC_OWNER.encode())==DIAGNOSTIC_SHA,'exact diagnostic owner bytes')
    text=original.decode();tree=ast.parse(text)
    nodes=[n for n in tree.body if isinstance(n,ast.Assign) and len(n.targets)==1
      and isinstance(n.targets[0],ast.Name) and n.targets[0].id=='LFMVL_REVIEWED_SCOPES']
    need(len(nodes)==1,'one complete reviewed-scope tuple')
    old=ast.get_source_segment(text,nodes[0]);need(old.endswith('\n)'),'original closed tuple layout')
    new=old[:-2]+"\n    ("+repr(DIAGNOSTIC_OWNER)+",\n     "+repr(DIAGNOSTIC_SHA)+",\n     XIAOMI, 'profile:10:10:com.xiaomi.shop'),\n)"
    edits=[];text=replace_once(text,old,new,edits)
    return finish(original,text,edits,'one-exact-xiaomi-selector-diagnostic')

def actor(original,identity,current_binding):
    need(type(original)is bytes and sha(original)==ORIGINAL_ACTOR_SHA,'whole original ordinary actor')
    need(type(identity)is dict and type(current_binding)is dict,'actual completed identity and binding required')
    need(identity.get('apk_sha256')=='8923784fc2b5d54a418673babfe83b428629b92270a57c8c8e400089a529525b'
      and identity.get('source_manifest_sha256')=='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf',
      'this source derives the actual installed119 artifact only')
    need(set(current_binding)=={'path','bytes','sha256'}
      and current_binding['path']=='/home/qq/hepta-razr-root1876-20261129/ordinary119-completed-mobilemodels-r1/CURRENT-INSTALL-BINDING.json'
      and type(current_binding['bytes'])is int and current_binding['bytes']>0
      and len(current_binding['sha256'])==64,'actual completed118 current binding required')
    text=original.decode();edits=[]
    for old,new in [
      ('import automatic_choice\n','import automatic_choice119_business as automatic_choice\nimport verified_parent118 as _verified_parent118\n'),
      ('owned.attach(p)','need(owned.p is p,\'same already-bound original ownership reader\')'),
      ("APK = '62070efb4120496a0b187741d72e06b912be878e737a0ef80918ed6c4a189a2b'","APK = "+repr(identity['apk_sha256'])),
      ("SOURCE_MANIFEST_SHA = '7ed026c95b691cbfe96b8e203a9936d264f006d782993a838f72f9abf398c4c5'","SOURCE_MANIFEST_SHA = "+repr(identity['source_manifest_sha256'])),
      ("INSTALL_BINDING_SHA = 'a972f448542f901c53a02cbdc8077e994d75b2bd15fba0caff1d6b931fc4d421'","INSTALL_BINDING_SHA = "+repr(current_binding['sha256'])),
      ("raw=regular(ROOT/'CURRENT-INSTALL-BINDING.json')","raw=regular(Path("+repr(current_binding['path'])+"))")]:
        text=replace_once(text,old,new,edits)
    # Both complete metadata functions retain every other original byte.
    for name in ('new_install_binding_context','verify_install_binding'):
        nodes=[n for n in ast.parse(text).body if isinstance(n,ast.FunctionDef) and n.name==name]
        need(len(nodes)==1,'one full metadata function')
        old=ast.get_source_segment(text,nodes[0]);seam='import ordinary_install_binding as ordinary_install'
        need(old.count(seam)==1,'one static installation-consumer import')
        text=replace_once(text,old,old.replace(seam,'import ordinary_install_binding119 as ordinary_install',1),edits)
    # Static delegates use the already verified original transport methods.
    # Nothing writes to the parent class, its globals, or owned.current_policy.
    cls=[n for n in ast.parse(text).body if isinstance(n,ast.ClassDef) and n.name=='Phone']
    need(len(cls)==1,'one complete original Phone class')
    for name,new in [('__init__','def __init__(self,out,fd,state):\n  return _verified_parent118.Phone.__init__(self,out,fd,state)'),
                     ('command','def command(self,cmd,label,timeout=20,allowed=(0,)):\n  return _verified_parent118.Phone.command(self,cmd,label,timeout,allowed)')]:
        cls=[n for n in ast.parse(text).body if isinstance(n,ast.ClassDef) and n.name=='Phone'][0]
        nodes=[n for n in cls.body if isinstance(n,ast.FunctionDef) and n.name==name]
        need(len(nodes)==1,'one complete original Phone method')
        text=replace_once(text,ast.get_source_segment(text,nodes[0]),new,edits)
    # The complete original actor has a top-level identity-batch attachment.
    # Its installation already belongs to the parent. The clone re-reads that
    # same original source and reuses the actual module/receipt, never calling
    # install(owned) a second time or resolving it relative to this new file.
    old="""_POLICY_IDENTITY_BATCH_REF = dict(path=str(Path(__file__).resolve().parent/'policy_read_batch_cd39.py'),
 bytes=19029,sha256='8032f1a59e16924931b3e11b0f1a950084eac85769670edd4c0b3b55f579b3ba')
_policy_identity_batch_bytes = ref_read(_POLICY_IDENTITY_BATCH_REF)
_policy_identity_batch_module = types.ModuleType('hepta_bound_policy_identity_batch')
_policy_identity_batch_module.__file__ = _POLICY_IDENTITY_BATCH_REF['path']
exec(compile(_policy_identity_batch_bytes,_policy_identity_batch_module.__file__,'exec',dont_inherit=True),
 _policy_identity_batch_module.__dict__)
_POLICY_IDENTITY_BATCH_INSTALLATION = _policy_identity_batch_module.install(owned)"""
    new="""_POLICY_IDENTITY_BATCH_REF = _verified_parent118._POLICY_IDENTITY_BATCH_REF
_policy_identity_batch_bytes = ref_read(_POLICY_IDENTITY_BATCH_REF)
need(_policy_identity_batch_bytes == _verified_parent118._policy_identity_batch_bytes,
 'same complete original installed identity-batch implementation')
_policy_identity_batch_module = _verified_parent118._policy_identity_batch_module
need(_policy_identity_batch_module.__file__ == _POLICY_IDENTITY_BATCH_REF['path'],
 'same original identity-batch module without a second installation')
_POLICY_IDENTITY_BATCH_INSTALLATION = _verified_parent118._POLICY_IDENTITY_BATCH_INSTALLATION"""
    text=replace_once(text,old,new,edits)
    return finish(original,text,edits,'complete-original-actor-with-static119-business-bindings')
