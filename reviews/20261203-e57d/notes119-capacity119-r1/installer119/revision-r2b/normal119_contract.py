"""An already acknowledged118 epoch may receive one same-signer119 update.

No lifecycle is revived. The source-bound118 actor proves its historical
installation and official ACK, while each upgrade reads a fresh idle phone,
complete private history, two owned-resource absence waves and full APK bytes.
Only the separate fixed entry exposes the one PM effect.
"""
from pathlib import Path
from decimal import Decimal
import ast,copy,hashlib,json,math,os,re,shlex,stat,sys,time,types

B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'normal118-to119-mobilemodels-r2b'
ORIGINAL_ROOT=B/'normal118-to119-mobilemodels-r1'
ORIGINAL_FAILURE=dict(path=str(ORIGINAL_ROOT/'actual-r1/RESULT.json'),bytes=51189,
    sha256='11386501cf95310e29241fc45b70d1cc8180395f992a6d2e84dbb8feba456ef6')
ORIGINAL_BIND=dict(path=str(ORIGINAL_ROOT/'BIND-RESULT.json'),bytes=22498,
    sha256='5bedad25348a1ba5922db7e0510592dab53869f7572e3243eed209bf2ab61665')
ORIGINAL_DIAGNOSIS=dict(path=str(B/'normal119-private-capture-analysis-mobilemodels-r1/RESULT.json'),bytes=3757,
    sha256='4f42cdb70458e8a0656d4771191d0ab99d2b02d68a9bdeb4ae225e4a51be86d7')
CAPACITY_PROOF=dict(path=str(B/'normal119-private-capacity-host-mobilemodels-r1/RESULT.json'),bytes=6028,
    sha256='b427b32ed5e3de9758c7e32e2d550051ec7325869ab1fa23535dc6c56202a680')
BOUND=None
_SOURCES={}
FIXED=dict(contract117=(24470,'15e73bc4c72be4e14167da2671f576205fa37390d2f1e1ee748061c722add33a'),
    replay117=(3441,'71bd214353da9832be11255db978b6bbd30d9449d1a0f15d2cd503cc81d4c08d'),
    private117=(6516,'95b3505735334e2098f0f754e893a6f539a77819fc22cfa0b4f90bca4e00be56'))

def initial_ref(row):
    if not(type(row)is dict and set(row)=={'path','bytes','sha256'}):raise ValueError('UNBOUND complete119 source reference')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not(p.is_absolute() and p.resolve()==p and B in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256']) and
        all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('whole bound119 helper changed')
    return raw


def source(row,name):
    raw=initial_ref(row);key=(row['path'],row['sha256'],name)
    if not all(old==key for old in _SOURCES if old[2]==name):raise ValueError('one exact source per119 module alias')
    if key not in _SOURCES:
        if name in sys.modules:raise ValueError('source alias already belongs to another module')
        m=types.ModuleType(name);m.__file__=row['path'];exec(compile(raw,m.__file__,'exec'),m.__dict__)
        _SOURCES[key]=(m,{k:(v,v.__code__)for k,v in vars(m).items()if isinstance(v,types.FunctionType)and v.__module__==name})
    m,old=_SOURCES[key]
    current={k:(v,v.__code__)for k,v in vars(m).items()if isinstance(v,types.FunctionType)and v.__module__==name}
    if not(m.__file__==row['path'] and m.__name__==name and sys.modules.get(name,m)is m and set(current)==set(old)
        and all(current[k][0]is v[0]and current[k][1]is v[1]for k,v in old.items())):
        raise ValueError('complete source module or executable code identity changed')
    return m


def derive_function(c,raw,name,changes,namespace):
    found=[n for n in ast.parse(raw).body if isinstance(n,ast.FunctionDef)and n.name==name]
    c.same(len(found),1,'one whole reviewed helper '+name)
    before=ast.get_source_segment(raw,found[0]);after=before
    for old,new in changes:c.same(after.count(old),1,'exact reviewed119 helper seam');after=after.replace(old,new,1)
    inverse=after
    for old,new in reversed(changes):c.same(inverse.count(new),1,'exact whole119 inverse');inverse=inverse.replace(new,old,1)
    c.same(inverse,before,'every other original helper byte retained')
    exec(compile(after,'<normal119 '+name+'>','exec'),namespace)
    return dict(function=name,original_sha256=c.sha(before.encode()),candidate_sha256=c.sha(after.encode()),
        edits=[dict(before=a,after=b,count=1)for a,b in changes],whole_original_restored=True)


def metadata_bind(c,raw,values):
    text=raw.decode();found={}
    for n in ast.parse(text).body:
        if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in values:
            name=n.targets[0].id;c.need(name not in found and ast.literal_eval(n.value)is None,'one unbound source metadata site')
            found[name]=ast.get_source_segment(text,n)
    c.same(set(found),set(values),'all exact metadata sites')
    for name,value in values.items():
        c.same(text.count(found[name]),1,'one metadata source splice');text=text.replace(found[name],name+'='+repr(value),1)
    return text.encode()


def original_metadata_inverse(c,actual,original,values):
    """Verify the old literal metadata semantically, then restore every byte.

    JSON object ordering is not Python literal ordering. Only these explicitly
    named whole assignments may differ; all nonmetadata bytes stay exact.
    """
    actual_text=actual.decode();original_text=original.decode();sites=[]
    for name,value in values.items():
        def site(text):
            rows=[n for n in ast.parse(text).body if isinstance(n,ast.Assign) and len(n.targets)==1
                and isinstance(n.targets[0],ast.Name) and n.targets[0].id==name]
            c.same(len(rows),1,'one original literal metadata assignment '+name)
            return rows[0],ast.get_source_segment(text,rows[0])
        old,old_segment=site(original_text);now,now_segment=site(actual_text)
        c.same(ast.literal_eval(old.value),None,'original metadata site was unbound')
        c.same(ast.literal_eval(now.value),value,'whole original literal metadata value '+name)
        sites.append((now_segment,old_segment))
    restored=actual_text
    for now,old in sites:
        c.same(restored.count(now),1,'one exact original metadata inverse splice');restored=restored.replace(now,old,1)
    c.same(restored.encode(),original,'all original nonmetadata bytes are identical')
    return True


def load(require_target=True):
    v=BOUND
    if not(type(v)is dict and set(v)=={'schema','artifact_module','parent_ready','business_export',
        'latest_cleanup_result','latest_cleanup_state','latest_cleanup_terminal','original_contract','original_replay','original_private',
        'private_reader','private_derivation','author_manifest'}):
        raise ValueError('UNBOUND actual acknowledged118 origin and complete119 target')
    if v['schema']!='hepta.normal118-to119.source-bound-inputs.v2':raise ValueError('one explicit normal118 origin after zero-PM inventory rejection')
    art=source(v['artifact_module'],'normal119_complete_artifact');c=types.SimpleNamespace(**vars(art))
    for name,row in v.items():
        if name!='schema':c.read_ref(row)
    manifest=c.obj(v['author_manifest']);c.fields(manifest,dict(schema='hepta.normal119.author-source-freeze.v1',
        frozen=True,phone_operations=0),'complete normal119 executable closure')
    for row in manifest['files'].values():c.read_ref(row)
    c.same(c.regular(Path(__file__).resolve()),metadata_bind(c,c.read_ref(manifest['files']['normal119_contract.py']),
        dict(BOUND=v)),'complete119 contract differs only in reviewed metadata')
    c.same(c.read_ref(v['artifact_module']),metadata_bind(c,c.read_ref(manifest['files']['artifact119.py']),
        dict(BOUND_TARGET=art.BOUND_TARGET)),'complete119 artifact consumer metadata inverse')
    for name,key in(('private119.py','private_reader'),('PRIVATE-DERIVATION.json','private_derivation'),
                    ('upstream/contract117.py','original_contract'),('upstream/replay117.py','original_replay'),
                    ('upstream/private117.py','original_private')):
        c.same(v[key],manifest['files'][name],'fixed complete helper member '+name)
    ready=c.obj(v['parent_ready']);c.fields(ready,dict(schema='hepta.ordinary118.source-bound-handoff-ready.v1',
        passed=True,phone_operations=0,Phone_constructed=False),'real118 installed and officially recovered parent')
    parent_loader=art.source(ready['loader'],'normal119_actual_parent118')
    parent=parent_loader.load_business_actor(Path(ready['binding']['path']))
    export=c.obj(v['business_export']);c.fields(export,dict(schema='hepta.ordinary118.business-export.v1',
        passed=True,parent_ready=v['parent_ready'],phone_operations=0,Phone_constructed=False,
        grants_start_or_input_authority=False),'complete actual118 business source extension')
    extension=art.source(export['loader'],'normal119_actual_business118')
    o=extension.load_business_actor(Path(export['binding']['path']),parent)
    baseline=c.obj(ready['baseline']);p=baseline['verification']
    c.fields(p,dict(verified=True,official118_recovery_completed=True,phone_operations=0,
        grants_start_or_input_authority=False),'actual original Clear/CAS/ACK plus cleanup')
    c.same(parent._ordinary118_handoff_proof,ready['proof'],'full consumed actual parent proof')
    c.same(o.APK,art.DONOR_APK['sha256'],'normal118 origin artifact')
    c.same(baseline['identity']['apk_sha256'],o.APK,'same real118 identity')
    c.same(baseline['identity']['source_manifest_sha256'],o.SOURCE_MANIFEST_SHA,'same118 source')
    for name in('SERIAL','PHONE_BOOT','HOST_BOOT'):setattr(c,name,getattr(o,name))
    c.same((c.SERIAL,c.PHONE_BOOT,c.HOST_BOOT),('ZY22LS7WZT','af20f640-b8ed-48e4-9b12-e826497ebec8',
        'b1620269-aaef-43e7-bf47-bc6eb1c1a447'),'one actual phone/host epoch')
    for name,key in(('contract117','original_contract'),('replay117','original_replay'),('private117','original_private')):
        raw=c.read_ref(v[key]);c.same((len(raw),c.sha(raw)),FIXED[name],'complete unchanged original helper '+name)
    private=art.source(v['private_reader'],'normal119_complete_private_inventory')
    primitive=art.source(v['original_private'],'normal119_actual_private_stat11')
    delta=c.obj(v['private_derivation']);c.fields(delta,dict(schema='hepta.normal119.complete-private-reader-derivation.v2',
        whole_original_restored=True,original_functions_unchanged=False,expanded_recursive_scope='files/runs',
        only_additional_changes_are_capacity_literals=True,phone_inventory_script_unchanged=True,
        non_capacity_function_bytes_restored=True,model_weight_directories_added=False,
        original_nine_model_records_required=True,phone_operations=0,
        capacity_changes=dict(expanded_bytes=dict(old=41943040,new=67108864),
            legacy_projection_bytes=dict(old=16777216,new=25165824),members=dict(old=50000,new=80000),
            compressed_bytes_unchanged=8388608,per_file_bytes_unchanged=134217728)),
        'complete fixed-root reader with bounded measured inventory capacity')
    c.same(art.pin(c.read_ref(v['private_reader'])),{k:delta['candidate'][k]for k in('bytes','sha256')},
        'whole capacity candidate identity')
    restored=art.inverse_edits(c.read_ref(v['private_reader']).decode(),delta['edits']).encode()
    c.same(art.pin(restored),dict(bytes=29134,sha256='5ee9178984ef298700616d136b4b975b62cf7f407af1c56698331867d1abf126'),
        'entire original private inventory implementation')
    # The complete business namespace statically delegates its two transport
    # methods to the verified parent; it deliberately does not copy the parent's
    # private installation flags or mutate its Phone class.
    transport=c.obj(parent._bounded_policy_transport_ref)
    policy=art.source(transport['adapter'],'normal119_original_policy_transport')
    ns=dict(Path=Path,re=re,math=math,copy=copy,shlex=shlex,types=types,policy_transport=policy)
    original=c.read_ref(v['original_contract']).decode();derivation=[]
    derivation.append(derive_function(c,original,'process_allowed',[("purpose=='install117'","purpose=='install119'")],ns))
    derivation.append(derive_function(c,original,'installed',[("version in (115,117)","version in (118,119)"),
        ("artifact['donor_apk'] if version==115 else artifact['signed_apk']",
         "artifact['donor_apk'] if version==118 else artifact['signed_apk']")],ns))
    derivation.append(derive_function(c,original,'process_replay',[("schema='hepta.install117.process.v1'",
        "schema='hepta.install119.process.v1'")],ns))
    derivation.append(derive_function(c,original,'fresh_dispatch',[],ns))
    replay_raw=c.read_ref(v['original_replay']).decode()
    derivation.append(derive_function(c,replay_raw,'command_index',[],ns))
    derivation.append(derive_function(c,replay_raw,'data_phone',[(' import policy_transport',' # Exact original transport module supplied by the complete parent closure.')],ns))
    api=types.SimpleNamespace(**{name:ns[name]for name in('installed','process_allowed','process_replay',
        'fresh_dispatch','command_index','data_phone')})
    artifact=art.validate() if require_target else None
    dep=types.SimpleNamespace(c=c,o=o,art=art,artifact=artifact)
    context=dict(c=c,art=art,dep=dep,api=api,o=o,parent=parent,ready=ready,export=export,baseline=baseline,
        private=private,primitive=primitive,derivation=derivation,inputs=v)
    context['historical_custody']=p['actual_install_verification']['private_custody']
    historical_cleanup(context)
    original_failed_prefix(context)
    return context


def original_failed_prefix(context):
    """Pin the actual original zero-PM failure; it is never relabelled success."""
    c=context['c'];v=context['inputs'];r=c.obj(ORIGINAL_FAILURE);bound=c.obj(ORIGINAL_BIND)
    wanted=set(('ack_invocations activity_launches automatic_retry before_custody before_installation business_started '
        'clear_invocations contract direct_task_removals error helper_derivation historical_cleanup_replay host_before inputs '
        'install_dispatch_attempted install_invocations ok operation_lock_acquired original118_recovery_retained phone_inputs '
        'physical_history_frozen private_mutations processes root_commands schema shell_commands signals_sent source target traceback').split())
    c.same(set(r),wanted,'exact original failed prefix, without a claim, admission or PM record')
    c.fields(r,dict(schema='hepta.normal118.same-signer-update119.v1',ok=False,
        error='ValueError: preservation expansion exceeds bound',install_dispatch_attempted=False,install_invocations=0,
        phone_inputs=0,activity_launches=0,root_commands=0,private_mutations=0,direct_task_removals=0,signals_sent=0,
        automatic_retry=False,clear_invocations=0,ack_invocations=0,business_started=False,
        original118_recovery_retained=True,operation_lock_acquired=True,physical_history_frozen=False,
        source=bound['producer'],contract=bound['contract'],inputs=bound['inputs'],target=context['dep'].artifact,
        helper_derivation=context['derivation']),'the precise actual failed pre-PM boundary')
    c.fields(bound,dict(schema='hepta.normal119.bound-installation-request.v1',passed=True,
        phone_operations=0,Phone_constructed=False,operation_locks=0,install_invocations=0,clear_invocations=0,
        ack_invocations=0,automatic_retry=False,actual_update_result=None),'original source-bound request was not an installation result')
    c.same(bound['producer']['path'],str(ORIGINAL_ROOT/'install119.py'),'original one-time producer')
    c.same(bound['contract']['path'],str(ORIGINAL_ROOT/'normal119_contract.py'),'original contract')
    c.same(bound['source_manifest'],r['inputs']['author_manifest'],'original complete author closure')
    original_author=c.obj(bound['source_manifest'])
    c.fields(original_author,dict(schema='hepta.normal119.author-source-freeze.v1',frozen=True,phone_operations=0),
        'original immutable full-source author')
    c.same((bound['source_manifest']['bytes'],bound['source_manifest']['sha256']),
        (4264,'22e463996b15c6eca86677a1b30cc5709f287ae129d375d9587e1eb3afbcf5de'),
        'exact original fourteen-source manifest')
    for row in original_author['files'].values():c.read_ref(row)
    original_metadata_inverse(c,c.read_ref(r['source']),c.read_ref(original_author['files']['install119.py']),
        dict(CONTRACT_REF=r['contract']))
    original_metadata_inverse(c,c.read_ref(r['contract']),c.read_ref(original_author['files']['normal119_contract.py']),
        dict(BOUND=r['inputs']))
    for key in('parent_ready','business_export','latest_cleanup_result','latest_cleanup_state','latest_cleanup_terminal'):
        c.same(r['inputs'][key],v[key],'same original acknowledged origin '+key)
    for key in('original_contract','original_replay','original_private'):
        c.same(c.read_ref(r['inputs'][key]),c.read_ref(v[key]),'complete original unchanged primitive '+key)
    original_private=c.read_ref(r['inputs']['private_reader'])
    c.same((len(original_private),c.sha(original_private)),(25200,
        '759812f75281ba55fe7140eb8dc1d8239d18677376767f933ab203cc622fb113'),'actual original failed private reader')
    restored=c.read_ref(v['private_reader']).decode()
    for before,after,count in(('40*1024*1024','64*1024*1024',4),('16*1024*1024','24*1024*1024',1),('50000','80000',2)):
        c.same(restored.count(after),count,'exact measured capacity inverse count');restored=restored.replace(after,before)
    c.same(restored.encode(),original_private,'seven capacity literal changes are the entire reader change')
    root=Path(ORIGINAL_FAILURE['path']).parent;rows=context['api'].command_index(c,root)
    c.same(rows,r['shell_commands'],'all eleven original reads and complete streams remain immutable')
    c.same(len(rows),11,'original parser stopped after eleven readonly commands')
    c.same([x['purpose']for x in r['processes']],['read-installed-apk','verify-installed-signature'],
        'no original PM process exists')
    process_names={Path(x[key]['path']).name for x in r['processes']for key in('intent','metadata','stdout','stderr')}
    c.same({p.name for p in root.glob('*.process.*')},process_names,'no unrecorded original PM intent or process')
    diagnosis=c.obj(ORIGINAL_DIAGNOSIS)
    c.fields(diagnosis,dict(schema='hepta.normal119.captured-private-inventory-diagnosis.v1',passed=True,
        original_failed_result=ORIGINAL_FAILURE,original_capture=rows[-1]['stdout'],original_install_claim_present=False,
        original_install_dispatch_attempted=False,original_install_invocations=0,original_new_claim_absent=True,
        original_process_count=2,original_shell_command_count=11,phone_operations=0,new_phone_capture=False),
        'historical complete original failure and unconsumed claim observation')
    c.same(diagnosis['old_claim_path'],str(claim_path(context)),'the same original claim path is retained')
    proof=c.obj(CAPACITY_PROOF)
    c.fields(proof,dict(schema='hepta.normal119.bounded-private-capacity-host-regression.v1',passed=True,case_count=34,
        original_failed_result=ORIGINAL_FAILURE,original_capture=rows[-1]['stdout'],original_failed_result_unchanged=True,
        original_capture_unchanged=True,phone_operations=0,complete_actual_parser_executed=True,old_failure_reproduced=True,
        compressed_bytes=8221365,expanded_bytes=46073500,legacy_projection_bytes=17395913,members=70626,files=66233,
        exact_crc_and_single_stream_eof=True,inventory_script_unchanged=True,fixed_roots_unchanged=True,
        all_original_owner_type_link_hash_parent_rules_retained=True,original_new_claim_absent=True,target_installed=False,
        automatic_retry=False,denied_effects=[]),'actual complete bounded capacity regression')
    c.same(len(proof['cases']),34,'complete capacity regression membership')
    c.need(all(row.get('passed')is True for row in proof['cases']),'all capacity regression cases passed')
    for row in proof['sources'].values():c.read_ref(row)
    c.same(c.read_ref(proof['sources']['original']),original_private,'actual tested original reader')
    c.same(c.read_ref(proof['sources']['candidate']),c.read_ref(v['private_reader']),'actual tested complete candidate reader')
    c.same(c.read_ref(proof['sources']['derivation']),c.read_ref(v['private_derivation']),'actual tested capacity derivation')
    return r,rows


def replay_failed_prefix(context,out,historical_cleanup_proof):
    """Re-run every real original read and process, using only captured bytes."""
    c=context['c'];o=context['o'];a=context['api'];dep=context['dep'];r,rows=original_failed_prefix(context)
    c.same(historical_cleanup_proof,c.obj(r['historical_cleanup_replay']),'same complete original historical cleanup replay')
    c.same(r['host_before'],host_snapshot(context),'original completed states and older claims still exact')
    root=Path(ORIGINAL_FAILURE['path']).parent;data=a.data_phone(c,o,out,copy.deepcopy(context['state']),rows);data.process_position=0
    def extra(argv,label,purpose,timeout=90):
        index=data.process_position;c.need(index<2,'original two-process prefix exhausted');data.process_position+=1
        if purpose=='verify-installed-signature':argv=argv[:-1]+[str(root/(label.replace('-signature','-full-apk')+'.process.stdout'))]
        row=r['processes'][index];return a.process_replay(dep,row,argv,label,purpose,root,data.position),row
    before=a.installed(data,dep,out,'before',118,extra)
    c.same(before['current_controller'],context['baseline']['verification']['current_controller'],
        'the actual original failure still had the full installed118 controller')
    custody=private_custody(context,data,c.mkdir(out/'before-custody'))
    for name,value in(('before_installation',before),('before_custody',custody)):
        c.same(expand(c,r[name]),expand(c,value),'entire original failed-prefix replay '+name)
    script=context['private'].private_inventory_script();data.scripts.add(script)
    rc,raw=data.command(['run-as',c.PKG,'sh','-c',script],'before-private-inventory',timeout=180)
    c.same(rc,0,'complete original inventory capture succeeded')
    inventory=context['private'].parse_private_inventory(raw)
    c.same((data.position,data.process_position),(11,2),'every original readonly command and process consumed exactly once')
    c.same((len(inventory['rows']),inventory['files']),(70626,66233),'all actual original private records are preserved')
    c.read_ref(ORIGINAL_FAILURE);c.read_ref(rows[-1]['stdout'])
    return dict(schema='hepta.normal119.original-zero-pm-prefix-replay.v1',verified=True,
        original_failed_result=ORIGINAL_FAILURE,original_binding=ORIGINAL_BIND,original_diagnosis=ORIGINAL_DIAGNOSIS,
        capacity_regression=CAPACITY_PROOF,complete_read_commands_consumed=11,complete_processes_consumed=2,
        original_failure_retained=True,original_result_is_still_failed=True,original_install_dispatch_attempted=False,
        original_install_invocations=0,original_install_claim_present=False,
        claim_absent_at_original_diagnosis=True,same_once_claim_path=str(claim_path(context)),
        installed118_identity=before['current_controller'],inventory_capture=rows[-1]['stdout'],
        full_private_rows_sha256=c.sha(context['private'].encoded(inventory)),members=len(inventory['rows']),files=inventory['files'],
        original_retained_custody_verified=True,phone_operations=0,new_phone_capture=False,
        grants_install_or_input_authority=False,current_idle_verified=False)


def historical_cleanup(context):
    c=context['c'];o=context['o'];v=context['inputs'];result=c.obj(v['latest_cleanup_result'])
    state=c.obj(v['latest_cleanup_state']);c.same(result['state'],v['latest_cleanup_state'],'actual completed owned state')
    c.fields(result,dict(command='verify-cleanup',passed=True,cleanup_verified=True,terminal_is_absence_proof=False,
        apk_sha256=o.APK,head=None,source_manifest_sha256=o.SOURCE_MANIFEST_SHA,main_screen_inputs=0,
        cover_screen_inputs=0,business_app_inputs=0,physical_change_latched=False,operation_lock_acquired=True),
        'real latest ordinary cleanup result')
    c.need(type(result['samples'])is list and len(result['samples'])==2,'two actual cleanup absence waves')
    for row in result['samples']:
        c.fields(row,dict(task_display_helper_absent=True,physical_device_identity_and_owned_exclusion_verified=True,
            physical_history_frozen=False),'complete actual cleanup wave');c.read_ref(row['recents'])
    c.fields(state,dict(schema='hepta.ordinary-vd-operator.r18.v1',apk_sha256=o.APK,source_head=None,
        source_manifest_sha256=o.SOURCE_MANIFEST_SHA,host_boot=o.HOST_BOOT,phone_boot=o.PHONE_BOOT,
        status='RELEASED_VERIFIED',released=True,physical_change_latched=False,
        main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0),'latest fully released ordinary lifetime')
    c.need(type(state['display_id'])is int and state['display_id']>1,'owned display never a physical display')
    c.same(c.sha(state['owner'].encode()),state['owner_sha256'],'whole actual owner')
    scope=o.selected_target_scope(state)
    folder=Path(result['evidence_dir']);c.same(str(folder/'RESULT.json'),v['latest_cleanup_result']['path'],'exact actual evidence root')
    c.same(str(folder/'STATE-AFTER.json'),v['latest_cleanup_state']['path'],'exact immutable after-state')
    c.same(result['latest_state_path'],str(folder.parent/'STATE.json'),'live state belongs to the same latest session')
    c.need(o.ROOT in folder.parents,'actual ordinary lifetime belongs to original actor root')
    reads=context['api'].command_index(c,folder);controls=[]
    terminals=[row for row in reads if re.fullmatch(r'[0-9]{5}-terminal\.json',Path(row['metadata']['path']).name)]
    c.same(len(terminals),1,'one complete terminal read in the original cleanup journal')
    c.same(terminals[0]['stdout'],v['latest_cleanup_terminal'],'explicit full terminal body from that same cleanup')
    for row in reads:
        meta=c.obj(row['metadata']);argv=meta.get('argv')
        if type(argv)is list and argv and type(argv[-1])is str and 'files/control-session.json' in argv[-1]:
            raw=c.read_ref(row['stdout'])
            try:value=c.decode(raw)
            except (ValueError,UnicodeError):continue
            if type(value)is dict and value.get('schema')=='hepta.local-session.v1':controls.append(row['stdout'])
    c.need(controls,'complete real current control bodies in original cleanup journal')
    for row in controls:c.same(c.read_ref(row),c.read_ref(controls[-1]),'same terminal control throughout historical cleanup')
    current=c.obj(controls[-1]);ack_idle=current.get('status')=='acknowledged_new_session_idle'
    if ack_idle:
        actual_ack=context['baseline']['verification']['actual_official118_recovery']
        c.fields(actual_ack,dict(verified=True,control_session_acknowledged=True,original_ack_not_repeated=True,
            independent_lease_absence_verified=True),'actual SDK-consumed official118 ACK')
        c.same(c.read_ref(controls[-1]),c.read_ref(actual_ack['records']['acknowledged_control']),
            'this exact NEW-IDLE body was produced and fully consumed by the official ACK transaction')
    require_normal_control(c,current,ack_idle)
    context.update(state=state,cleanup=result,cleanup_scope=scope,expected_control=controls[-1],
        exact_official_ack_idle=ack_idle)
    prior_terminal(context,c.read_ref(v['latest_cleanup_terminal']))
    return result


def expand(c,value):
    if type(value)is dict:
        if set(value)=={'path','bytes','sha256'}:
            raw=c.read_ref(value)
            try:return dict(complete_ref_bytes=expand(c,c.decode(raw)))
            except (UnicodeDecodeError,json.JSONDecodeError):return dict(complete_ref_bytes=raw)
        return{k:expand(c,v)for k,v in value.items()}
    if type(value)is list:return[expand(c,v)for v in value]
    return value


def replay_cleanup(context,out):
    """Re-execute the original complete cleanup parser against its entire journal."""
    c=context['c'];o=context['o'];a=context['api'];actual=context['cleanup'];root=Path(actual['evidence_dir'])
    rows=a.command_index(c,root);state=c.decode(c.regular(root/'STATE-BEFORE.json'))
    phone=a.data_phone(c,o,out,state,rows);before=phone.installed();proof=o.verify_cleanup(phone,state,out);phone.installed()
    c.same(phone.position,len(rows),'every original actual cleanup command consumed')
    c.same(before,actual['fresh_installed_identity'],'real historical installed118 identity')
    for key,value in proof.items():c.same(expand(c,value),expand(c,actual[key]),'complete actual cleanup replay '+key)
    state['revision']=state.get('revision',0)+1;c.same(state,context['state'],'whole actual cleanup state transition')
    return dict(schema='hepta.normal119.previous-cleanup-host-replay.v1',verified=True,
        actual_result=context['inputs']['latest_cleanup_result'],actual_state=context['inputs']['latest_cleanup_state'],
        actual_terminal=context['inputs']['latest_cleanup_terminal'],
        command_count=len(rows),all_commands_consumed=True,complete_original_parser_executed=True,
        phone_operations=0,fresh_idle_verified=False,new_cleanup_or_ack=False)


def observe_private(context,phone,out,label,path,maximum=4*1024*1024,hash_only=False,mode=0o100600,optional=False):
    c=context['c'];p=context['primitive'];script=p.private_script(path,maximum,hash_only);phone.scripts.add(script)
    rc,raw=phone.command(['run-as',c.PKG,'sh','-c',script],label,timeout=60,allowed=(0,40)if optional else(0,))
    captured=c.put(out/(label+'.raw'),raw)
    if rc==40:
        c.same(raw,b'','absent private object has no body');return dict(relative=path,present=False,raw=captured,descriptor=None,body=None,hash_only=hash_only)
    c.same(rc,0,'complete private object read');body,descriptor=p.parse_private(raw,path,maximum,hash_only,mode)
    return dict(relative=path,present=True,raw=captured,descriptor=descriptor,
        body=None if body is None else c.put(out/(label+'.body'),body),hash_only=hash_only)


def private_custody(context,phone,out):
    c=context['c'];p=context['primitive'];expected=context['historical_custody'];script=p.private_root_script();phone.scripts.add(script)
    rc,raw=phone.command(['run-as',c.PKG,'sh','-c',script],'private-root');c.same(rc,0,'actual canonical private root')
    root=p.parse_private_root(raw);c.same(root,expected['private_root']['identity'],'same original private-root object')
    result=dict(private_root=dict(identity=root,raw=c.put(out/'private-root.raw',raw)),key_body_read=False,
        claims_rewritten=False,code_replaced=False,private_mutations=0)
    for name,maximum,hashed,mode in(('retained_key',4096,True,0o100600),('claim',65536,False,0o100600),
                                   ('code_observation',64*1024*1024,True,0o100400)):
        old=expected[name];item=observe_private(context,phone,out,name,old['relative'],maximum,hashed,mode)
        c.same(item['descriptor'],old['descriptor'],'whole retained object descriptor '+name)
        if name=='claim':c.same(c.read_ref(item['body']),c.read_ref(old['body']),'spent retained claim full bytes preserved')
        result[name]=item
    return result


def idle_control(context,phone,out,label):
    c=context['c'];o=context['o'];current=phone.idle()
    row=observe_private(context,phone,out,label+'-control','files/control-session.json')
    raw=c.read_ref(row['body']);value=c.decode(raw);c.same(value,current,'same complete idle control read')
    require_normal_control(c,value,context['exact_official_ack_idle'])
    c.same(raw,c.read_ref(context['expected_control']),'exact terminal control from latest completed owned lifetime')
    absent={}
    for index,path in enumerate(('files/control-session.json.bak','files/control-session.json.new')):
        item=observe_private(context,phone,out,label+'-absent-'+str(index),path,optional=True)
        c.same(item['present'],False,'no pending control replacement');absent[path]=item
    script="find files -mindepth 1 -maxdepth 1 -name 'control-session.recovery-pending-*' -print"
    phone.scripts.add(script);rc,pending=phone.command(['run-as',c.PKG,'sh','-c',script],label+'-recovery-pending')
    c.same((rc,pending),(0,b''),'no unfinished recovery CAS transaction')
    return dict(control=row,absent=absent,pending_recovery=c.put(out/(label+'-pending.txt'),pending),value=value)


def require_normal_control(c,value,exact_official_ack_idle=False):
    c.fields(value,dict(schema='hepta.local-session.v1',running=False,pending=False,blocked=False,
        automatic_resume=False,external_model=False,cleanup_known=True),'normal acknowledged local-only current control')
    if exact_official_ack_idle:
        c.same(value.get('status'),'acknowledged_new_session_idle','exact original SDK-verified NEW-IDLE variant')
        # The real official ACK producer omits both lease fields in this exact
        # byte-bound NEW-IDLE body. The complete ACK proof and fresh independent
        # journal/display/task/process/socket absence remain separately required.
        for key in('background_lease_unreleased','web_helper_lease_unreleased'):
            if key in value:c.same(value[key],False,'NEW-IDLE must never retain a lease')
    else:
        c.need(value.get('status')in('failed','partial','controller_verified_done'),'explicit completed task outcome')
        c.fields(value,dict(background_lease_unreleased=False,web_helper_lease_unreleased=False),
            'ordinary completed task has both explicit lease releases')


def clock(context,phone,out,label):
    c=context['c'];rc,raw=phone.command(['cat','/proc/uptime'],label);c.same(rc,0,'actual complete uptime')
    m=re.fullmatch(rb'([0-9]+\.[0-9]{2}) [0-9]+\.[0-9]{2}\n',raw);c.need(m is not None,'two exact uptime fields')
    low=int(Decimal(m[1].decode())*1000);return dict(raw=c.put(out/(label+'.txt'),raw),lower_ms=low,upper_ms=low+9)


def resources(context,recent,physical,ps,sockets):
    c=context['c'];o=context['o'];state=context['state'];task=state.get('outer_task_observation')
    if task:c.need(not any(o.p.outer_recent.classify(recent,task).values()),'last owned task/recents remain')
    c.same({int(k)for k in physical['power']['displays']},{0,1},'all prior owned virtual displays must be absent')
    for screen in physical['snapshot']['physical_screens']['physical'].values():
        for row in screen['tasks']:
            names=[row.get('component','')]+row.get('intent',[])
            c.need(not any(s.split('/',1)[0]==c.PKG for s in names)
                and not any(re.fullmatch(r'[0-9]+:'+re.escape(c.PKG)+r'(?:\.[A-Za-z0-9_.]+)?',s)
                            for s in row.get('affinity',[])),'PM update would interrupt a physical Hepta task')
        c.need(c.PKG not in json.dumps(screen['window']),'PM update would interrupt a physical Hepta window')
    c.need(type(ps)is bytes and ps.endswith(b'\n') and re.fullmatch(rb'\s*PID\s+UID\s+PPID\s+ARGS\s*',ps.splitlines()[0]),
        'complete process census header')
    seen=set();forbidden=tuple(o.BUSY)+(o.MAINCLASS,'PublicProfileBusinessRecoveryMain',
        'PublicProfileRetainedPreparationCleanupMain','hepta-bg-','hepta-rc-',state['generation'])
    for line in ps.decode().splitlines()[1:]:
        m=re.fullmatch(r'\s*([0-9]+)\s+([0-9]+)\s+([0-9]+)\s+(.+?)\s*',line)
        c.need(m is not None and int(m[1])>0 and int(m[1])not in seen,'complete unique process row');seen.add(int(m[1]))
        c.need(not any(s in m[4]for s in forbidden),'model/broker/helper still alive')
        uid=int(m[2])
        if uid%100000==c.UID:
            c.same(uid,c.UID,'same package in another Android user must be inactive before shared APK update')
            c.same(m[4],c.PKG,'only ordinary user0 App process can remain under Hepta UID')
    c.need(seen and type(sockets)is bytes and sockets.endswith(b'\n'),'nonempty processes and complete sockets')
    lines=sockets.decode().splitlines();c.need(lines and re.fullmatch(r'Num\s+RefCount\s+Protocol\s+Flags\s+Type\s+St\s+Inode\s+Path\s*',lines[0]),
        'complete UNIX socket census header')
    for line in lines[1:]:
        parts=line.split();c.need(7<=len(parts)<=8 and re.fullmatch('[0-9A-Fa-f]+:',parts[0])
            and all(re.fullmatch('[0-9A-Fa-f]+',v)for v in parts[1:6]) and re.fullmatch('[0-9]+',parts[6]),
            'complete typed UNIX socket row')
        if len(parts)==8:c.need(not parts[7].lstrip('@').startswith(('hepta-bg-','hepta-rc-')),'Hepta owned socket remains')
    return dict(schema='hepta.normal119.owned-resource-absence.v1',all_owned_displays_absent=True,
        last_owned_task_absent=True,models_helpers_brokers_sockets_absent=True,complete_process_rows=len(seen),
        physical_Hepta_tasks_absent=True,physical_history_frozen=False,terminal_is_absence_proof=False)


def prior_terminal(context,raw):
    """Bind the original terminal observation; only fresh waves prove absence."""
    c=context['c'];state=context['state']
    c.same(raw,c.read_ref(context['inputs']['latest_cleanup_terminal']),
        'same complete original terminal body; no substituted stop or release receipt')
    t=c.decode(raw)
    c.fields(t,dict(generation=state['generation'],display_id=state['display_id'],status='release_requested',
        release_verified=False,requires_independent_owned_display_and_task_absence=True),
        'original owned terminal is never independent absence')
    if t.get('reason')=='owned_display_ttl':
        deadline=state['bound_screen_power_lease']['deadline_elapsed_ms']
        c.need(type(deadline)is int and deadline>0 and type(t.get('uptime_ms'))is int and t['uptime_ms']>=deadline,
            'original TTL terminal was observed after the same lease deadline')
        c.fields(t.get('policy_diagnostic'),dict(schema='hepta.owned-policy-io-diagnostic.v1',
            original_lifetime_deadline_elapsed_ms=deadline,grants_input_authority=False),
            'same original expired lifetime diagnostic; no new stop authority')
    return t


def absence_pair(context,phone,out,label):
    c=context['c'];o=context['o'];state=copy.deepcopy(context['state']);scope=o.selected_target_scope(state)
    folder=c.mkdir(out/label);terminal=o.p.read(phone,state['remote']+'/terminal.json',label+'-terminal')
    c.need(terminal is not None,'actual prior owned terminal required');prior_terminal(context,terminal)
    terminal_ref=c.put(folder/'TERMINAL.json',terminal);waves=[];last_clock=None;last_host=None
    baseline=o.p.outer_recent.baseline(state,state['_prepared_out'])
    for index in(1,2):
        w=c.mkdir(folder/('wave-'+str(index)));started=time.monotonic_ns();first=idle_control(context,phone,w,'before')
        recent,record=o.p.outer_recent.capture(phone,w,o.m,'current',o.p.strict_main_task_ids,scope)
        task=state.get('outer_task_observation')
        c.need(not o.p.outer_recent.historical_changes(baseline,recent,task['task_id']if task else-1,scope),
            'protected nonphysical history changed')
        physical=o.physical(phone,w,'current',state)
        streams={}
        for name,cmd in(('processes',['ps','-A','-o','PID,UID,PPID,ARGS']),('sockets',['cat','/proc/net/unix'])):
            rc,raw=phone.command(cmd,'current-'+name);c.same(rc,0,'complete actual '+name);streams[name]=(raw,c.put(w/(name+'.txt'),raw))
        absent=resources(context,recent,physical,streams['processes'][0],streams['sockets'][0])
        closing=idle_control(context,phone,w,'after');c.same(c.read_ref(first['control']['body']),c.read_ref(closing['control']['body']),
            'same full idle control throughout complete wave')
        last_clock=clock(context,phone,w,'complete-wave-clock');last_host=time.monotonic_ns()
        row=dict(schema='hepta.normal119.absence-wave.v1',started_monotonic_ns=started,finished_monotonic_ns=last_host,
            control_before=first,control_after=closing,task_census=record,physical=physical,resources=absent,
            streams={k:v[1]for k,v in streams.items()},clock=last_clock,physical_history_frozen=False)
        waves.append(c.put(w/'WAVE.json',row))
        if index==1:time.sleep(.2)
    first,last=[c.obj(r)for r in waves];c.need(last['started_monotonic_ns']>=first['finished_monotonic_ns']+200_000_000,
        'two independent spaced full absence waves')
    c.same(c.read_ref(first['control_before']['control']['body']),c.read_ref(last['control_after']['control']['body']),
        'normal current control remains unchanged between waves')
    o.p.require_main_unchanged(first['physical']['snapshot'],last['physical']['snapshot'])
    return dict(schema='hepta.normal119.two-wave-admission.v1',terminal=terminal_ref,waves=waves,
        last_phone_clock=last_clock,last_host_monotonic_ns=last_host,all_owned_resources_absent=True,
        physical_history_frozen=False,independent_observations=2)


def preserve(context,phone,out,label):
    c=context['c'];p=context['private'];script=p.private_inventory_script();phone.scripts.add(script)
    rc,raw=phone.command(['run-as',c.PKG,'sh','-c',script],label+'-private-inventory',timeout=180)
    c.same(rc,0,'complete current private history census');value=p.parse_private_inventory(raw)
    return dict(raw=c.put(out/(label+'-private.gz'),raw),map=c.put(out/(label+'-private.json'),value)),value


def host_snapshot(context):
    c=context['c'];r=context['cleanup'];v=context['inputs']
    latest=Path(r['latest_state_path']);c.same(c.regular(latest),c.read_ref(v['latest_cleanup_state']),
        'latest ordinary state must still be the explicitly completed lifetime')
    refs=[v['latest_cleanup_result'],v['latest_cleanup_state'],v['latest_cleanup_terminal'],c.ref(latest)]
    install=context['baseline']['verification']['actual_install_verification']
    for name in('install_claim','host_claim'):
        if name in install:refs.append(install[name])
    # Every original claim is already transitively consumed by the complete118
    # baseline; preserve its installation result and all three retained objects.
    refs.append(context['baseline']['verification']['installation_result'])
    return[dict(reference=row,identity={k:getattr(Path(row['path']).lstat(),k)for k in
        ('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')})for row in refs]


def claim_path(context):
    c=context['c'];text=c.SERIAL+c.PHONE_BOOT+context['art'].DONOR_APK['sha256']+context['art'].APK['sha256']
    return ORIGINAL_ROOT/'once-claims'/(c.sha(text.encode())+'.json')
