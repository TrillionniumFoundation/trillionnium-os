"""Narrow117-blocked-to118 carrier support derived from the real117 installer.

Old117 completion remains a separate historical proof. The only permitted
origin is its still-identical blocked current state; an ACK or another APK
requires a new reviewed origin. No version downgrade or phase fallback exists.
"""
from pathlib import Path
import ast, copy, hashlib, os, re, sys, types

B=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
ORIGIN_BINDING=None
TARGET_MODULE=None
OUTPUT_PARENT=B/'ctrip115-blocked117-to118-mobilemodels-r1'


def derive_function(raw,name,changes,namespace):
    tree=ast.parse(raw)
    nodes=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name==name]
    if len(nodes)!=1:raise ValueError('one complete original helper '+name)
    original=ast.get_source_segment(raw,nodes[0]);text=original
    for old,new in changes:
        if text.count(old)!=1:raise ValueError('exact reviewed helper splice '+name)
        text=text.replace(old,new,1)
    inverse=text
    for old,new in reversed(changes):
        if inverse.count(new)!=1:raise ValueError('exact helper inverse '+name)
        inverse=inverse.replace(new,old,1)
    if inverse!=original:raise ValueError('whole helper inverse '+name)
    exec(compile(text,'<fixed118 '+name+'>','exec'),namespace)
    return dict(function=name,original_sha256=hashlib.sha256(original.encode()).hexdigest(),
                current_sha256=hashlib.sha256(text.encode()).hexdigest(),whole_inverse_equal=True,
                changes=[dict(before=a,after=b) for a,b in changes])


def load():
    if (type(ORIGIN_BINDING) is not dict or set(ORIGIN_BINDING)!=
        {'schema','verifier','failed_result','completion_result','proof','original_installer'}):
        raise ValueError('UNBOUND actual117 failed-prefix plus successful readonly completion')
    if ORIGIN_BINDING['schema']!='hepta.fixed117-blocked.origin-binding.v1':
        raise ValueError('one explicit117 blocked origin')
    if type(TARGET_MODULE) is not dict or set(TARGET_MODULE)!={'path','bytes','sha256'}:
        raise ValueError('UNBOUND actual118 target module')
    # The target module's reader permits exactly the original and118 roots;
    # every historical dependency continues using its unchanged old reader.
    row=TARGET_MODULE;p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not (p.resolve()==p and B in p.parents and a.st_nlink==1 and
            (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256']) and
            all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('bound118 target source changed')
    target=types.ModuleType('carrier118_target');target.__file__=str(p)
    exec(compile(raw,str(p),'exec'),target.__dict__)
    artifact=target.validate()  # Refuses every missing real signed/full185 pin.
    for name in ('verifier','failed_result','completion_result','proof','original_installer'):
        target.read_ref(ORIGIN_BINDING[name])
    v=ORIGIN_BINDING['verifier'];wrapper=types.ModuleType('carrier118_origin_verifier');wrapper.__file__=v['path']
    exec(compile(target.read_ref(v),v['path'],'exec'),wrapper.__dict__)
    target.same(wrapper.BOUND_COMPLETION_REF,ORIGIN_BINDING['completion_result'],'one original successful read-only tail')
    proof=wrapper.verify_result(ORIGIN_BINDING['failed_result'])
    # Full replay precedes use. A saved boolean/projection is never sufficient.
    expected=target.obj(ORIGIN_BINDING['proof'])
    a=copy.deepcopy(proof);b=copy.deepcopy(expected)
    for item in (a,b):item.pop('host_replay_directory',None)
    # The original consumer may produce a new source-bound JVM replay container;
    # its full consumer remains responsible for all body/process joins.
    for key in ('schema','verified','task_id','generation','current_controller','donor_controller',
                'source_manifest','signed_apk','assembly_result','sdk_result','source_freeze',
                'installation_completion','host_claim','private_custody','post_install_absence'):
        target.same(proof[key],expected[key],'original completed117 proof '+key)
    completion=wrapper.contract();old=completion.base()
    prefix=completion.verify_failed_prefix(ORIGIN_BINDING['failed_result'],wrapper.BOUND_CONFIG,wrapper.BOUND_PRODUCER_REF)
    dep=prefix['dep'];historical=dep.c
    target.same(dep.artifact['signed_apk'],proof['signed_apk'],'full original117 same-signer artifact')
    target.fields(proof['current_controller'],dict(version_code=117,uid=10481,package=target.PKG),
                  'only actually completed117 origin')
    tail=target.obj(ORIGIN_BINDING['completion_result'])
    target.same(tail['closing']['phase']['phase'],'startup_interrupted','only actual existing117 interruption latch')
    target.same(target.read_ref(tail['closing']['control']),target.read_ref(tail['custody']['original_globals']['control']['body']),
                'exact actual117 blocked control captured at completion')
    target.same(proof['installation_completion']['readonly_result'],ORIGIN_BINDING['completion_result'],
                'distinct read-only tail provenance')
    # A separate common module changes only the canonical118 input root read.
    # Historical modules and the old common module remain unmodified.
    original=historical.read_ref(wrapper.BOUND_CONFIG['common']).decode()
    old_guard='p.is_absolute() and p.resolve()==p and R in p.parents and stat.S_ISREG(a.st_mode)'
    new_guard='p.is_absolute() and p.resolve()==p and (R in p.parents or TARGET_ROOT in p.parents) and stat.S_ISREG(a.st_mode)'
    target.same(original.count(old_guard),1,'one narrow read-root adaptation')
    adapted=original.replace(old_guard,new_guard,1)
    target.same(adapted.replace(new_guard,old_guard,1),original,'whole118 common reader inverse')
    c=types.ModuleType('carrier118_common');c.__file__='<derived exact common117 read root>';c.TARGET_ROOT=T
    exec(compile(adapted,c.__file__,'exec'),c.__dict__)
    current=types.SimpleNamespace(**vars(dep));current.c=c;current.artifact=artifact
    current.current_host=artifact['host'];current.current_host_ref=artifact['host_ref']
    current.original_artifact=dep.artifact
    namespace=dict(old.__dict__)
    source=historical.read_ref(completion.BASE_CONTRACT_REF).decode()
    changes=[]
    changes.append(derive_function(source,'process_allowed',[("purpose=='install117'","purpose=='install118'")],namespace))
    changes.append(derive_function(source,'installed',[
        ("version in (115,117)","version in (117,118)"),
        ("artifact['donor_apk'] if version==115 else artifact['signed_apk']",
         "artifact['donor_apk'] if version==117 else artifact['signed_apk']")],namespace))
    changes.append(derive_function(source,'process_replay',[
        ("schema='hepta.install117.process.v1'","schema='hepta.install118.process.v1'")],namespace))
    api=types.SimpleNamespace(**{n:namespace[n] for n in ('process_allowed','installed','process_replay')})
    # New current-controller Request uses all unchanged original body/parsing
    # logic and the actual118 classes; only explicit version/schema text differs.
    recovery_raw=historical.read_ref(wrapper.BOUND_CONFIG['recovery_source']).decode()
    recovery_ns=dict(dep.recovery_source.__dict__);recovery_ns['COMMON']=c
    request_node=next(n for n in ast.parse(recovery_raw).body if isinstance(n,ast.FunctionDef) and n.name=='verify_current_request')
    request_text=ast.get_source_segment(recovery_raw,request_node)
    replacements=[('version_code=117','version_code=118'),('current117','current118'),('actual117','actual118'),
                  ('hepta.install117.current-request-host-process.v1','hepta.install118.current-request-host-process.v1'),
                  ('hepta.install117.current-controller-request.v1','hepta.install118.current-controller-request.v1')]
    derived=request_text
    for old_text,new_text in replacements:
        target.need(old_text in derived,'present Request adaptation '+old_text);derived=derived.replace(old_text,new_text)
    inverse=derived
    for old_text,new_text in reversed(replacements):inverse=inverse.replace(new_text,old_text)
    target.same(inverse,request_text,'whole current118 Request inverse')
    exec(compile(derived,'<actual118 current Request adapter>','exec'),recovery_ns)
    api.verify_current_request=recovery_ns['verify_current_request']
    return dict(c=c,dep=current,old=old,completion=completion,prefix=prefix,origin=proof,tail=tail,
                target=target,api=api,derivation=changes,origin_binding=ORIGIN_BINDING)


def require_same_blocked(context,custody,inventory,closing):
    c=context['c'];tail=context['tail'];dep=context['dep']
    context['prefix']['dep'].projection.equal(c,tail['custody'],custody)
    c.same(inventory,c.obj(tail['private_inventory']['map']),'all actual117 blocked private files/metadata remain exact')
    for key in ('control','latch','archive','journal'):
        c.same(c.read_ref(closing[key]),c.read_ref(tail['closing'][key]),'same actual117 blocked body '+key)
    c.same(closing['phase'],tail['closing']['phase'],'same explicit source-proven117 blocked phase')


def claim_path(context):
    c=context['c'];target=context['dep'].artifact['signed_apk']
    return OUTPUT_PARENT/'once-claims'/(c.sha((c.SERIAL+c.PHONE_BOOT+context['old'].GEN+
        context['origin']['signed_apk']['sha256']+target['sha256']).encode())+'.json')
