"""Source-bound actual119 artifacts. No import or validation performs phone IO.

A real signed APK is insufficient for READY: the full119 collector, every
original185 gate/validator, complete source inverse and full SDK are required.
Historical118 results remain separate inputs and never stand in for119 tests.
"""
from pathlib import Path, PurePosixPath
import ast, copy, hashlib, io, json, math, os, re, stat, struct, sys, types, zipfile, zlib
B=Path('/home/qq/hepta-razr-root1876-20261129')
R118=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
R119=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1')
F=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r1')
F2=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r2')
F3=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3')
OUTER_REPLAY_OLD=Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r1')
OUTER_REPLAY=Path('/home/qq/hepta-current119-outer-replay-e57dd0181fd1-20261203-r2')
ORIGINAL_OUTER_ERROR=dict(ast_sha256='afc3f73787d52e8b97e8c98ef632340fdab138f3ff433fb4acd14648034ca803',
    exception='RuntimeError',kind='original_validator_statement',line=1659,
    message='gate bytes changed: '+str(F3/'source/tests/observation-diagnostics/run_host.py'),ordinal=381)
OWNER_ROOT=Path('/home/qq/hepta-normal119-owner-proofs-mobilemodels-r1')
OWNER_PROOF=dict(path=str(OWNER_ROOT/'RESULT.json'),bytes=9045,sha256='e2b4157a96931af7a443d21e59b8491357ffb127da9eebcfd4f88ad675bb0026')
PKG='org.trillionnium.hepta.local'
UID=10481
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
TREE='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c'
SOURCE_MANIFEST=dict(path=str(R119/'COMPILER-SOURCE-MANIFEST.json'),bytes=948122,sha256='109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf')
ASSEMBLY=dict(path=str(R119/'diagnostic119-r1/RESULT.json'),bytes=15444,sha256='54a61f4a68f03908af870fc78bd6e8dbf04175e55d344cca5bdf4d2664d49da5')
APK=dict(path=str(R119/'diagnostic119-r1/hepta-local-0.119.0-diagnostic.apk'),bytes=45481774,sha256='8923784fc2b5d54a418673babfe83b428629b92270a57c8c8e400089a529525b')
FREEZE=dict(path=str(R119/'SOURCE119-FREEZE.json'),bytes=4518,sha256='49f21b7766cc3fa01a9d3b7487d7bb0f013414debb382f53ef4aadced715a7b0')
SDK_JOIN=dict(path=str(R119/'full-sdk119-host-inputs-r1/SDK-FULL-JOIN-RESULT.json'),bytes=18149,sha256='e27003e81fc8ec83d860785ff0284a0066eb1b99ce7cdae174cbbeefa8ef67e9')
SDK_JAR=dict(path=str(R119/'actual119-complete-sdk-classes/actual119-sdk-classes.jar'),bytes=3647645,sha256='432aa106b049ec40b37a7aeebe551cc2f8cabdffdf602b427a33f3b9cc16cb73')
NATIVE118_119=dict(path=str(R119/'assembly119-r1/NATIVE118-119-COMPARISON.json'),bytes=6100,sha256='51b45006fe26ff25773a13644b5b1d284aabf1cd6c812e580790bd373e1b8737')
DONOR_ASSEMBLY=dict(path=str(R118/'diagnostic118-r1/RESULT.json'),bytes=15420,sha256='801c79cc9d7a70dee3c927205ac691ca95df3f6a02bc7fb7e3b775a13215ec65')
DONOR_APK=dict(path=str(R118/'diagnostic118-r1/hepta-local-0.118.0-diagnostic.apk'),bytes=45465388,sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3')
JAVA=B/'toolchains/jdk-17.0.21+9/bin/java'
SIGNER=B/'toolchains/apksigner-34.0.0.jar'
TOOL_PINS={str(JAVA):(16320,'a2195ae9f8a91b82f53df7e1d1b9a650937ebbabbf67d0240c6378b4fbd9990b'),str(SIGNER):(1034092,'eefdd6aed9db9fb849e4c98a50d8741e19d1b674ba6547220bcb9c3ed152123a')}
_OLD_JOB_ROOT=Path('/home/qq/.local/state/hepta-runtime-mac-worker/jobs')
EXTERNAL_FAILED_LOGS={
 str(_OLD_JOB_ROOT/'1a23cdb5205-e37d-5f03/stdout.log'):(0,'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'),
 str(_OLD_JOB_ROOT/'1a23cdb5205-e37d-5f03/stderr.log'):(494,'e88daa95d6f52fccc57f2b0a35dc2d681581fde4f023790b52a904abcc351bcb'),
 str(_OLD_JOB_ROOT/'1a23cf29336-e37d-60a5/stdout.log'):(0,'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'),
 str(_OLD_JOB_ROOT/'1a23cf29336-e37d-60a5/stderr.log'):(979,'e87ddf2afd65441642f9e8ac2dad8ca93249a5c6c8307273f8927d1dee2e6997')}
CHANGED=['AndroidManifest.xml','assets/hepta-build-identity.json','classes.dex']
HOST_HELPERS={'tests/gemma4-visual/run_host.py','tests/native-calendar-final-input/run_action_host.py','tests/observation-diagnostics/run_host.py','tests/profile-permission-ui/run_host.py','tests/qualification-scope/prepare_fixture.py','tests/source089-qualification/ui_current090.py','tests/xiaomi-vl-auto/run_host.py','tools/current114_mobi_component.py','tools/current114_provenance.py','tools/current114_sdk.py','tools/current115_host_provenance.py','tools/host_gate083.py','tools/host_gate085.py','tools/host_gate086.py','tools/phone076_checks.py','tools/private_write_timing_checks.py'}
BOUND_TARGET=None
_SOURCES={}

def need(value,message):
    if not value:raise ValueError(message)

def same(a,b,message):
    need(type(a) is type(b),message+': type')
    if type(a) is dict:
        need(set(a)==set(b),message+': fields')
        for k in a:same(a[k],b[k],message+'.'+k)
    elif type(a) in (list,tuple):
        need(len(a)==len(b),message+': length')
        for i,(x,y) in enumerate(zip(a,b)):same(x,y,message+'['+str(i)+']')
    else:need(a==b,message)

def fields(value,wanted,message):
    need(type(value) is dict,message+': object')
    for k,v in wanted.items():need(k in value,message+': missing '+k);same(value[k],v,message+'.'+k)

def sha(raw):return hashlib.sha256(raw).hexdigest()

def pin(raw):return dict(bytes=len(raw),sha256=sha(raw))

def safe_member(name):
    p=PurePosixPath(name)
    need(type(name) is str and name==p.as_posix() and not p.is_absolute()
         and '..' not in p.parts and '\\' not in name and not name.endswith('/'),
         'canonical complete archive/source member')
    return name

def source_rows(rows,count,label):
    need(type(rows) is list and len(rows)==count,label+': complete count')
    result={}
    for row in rows:
        need(type(row) is dict and set(row)=={'path','bytes','sha256'},label+': closed row')
        name=safe_member(row['path']);need(name not in result,label+': duplicate')
        need(type(row['bytes']) is int and row['bytes']>=0 and type(row['sha256']) is str
             and re.fullmatch('[0-9a-f]{64}',row['sha256']) is not None,label+': byte identity')
        result[name]=row
    return result

def payloads(raw,rows):
    wanted=source_rows(rows,len(rows),'complete APK payloads')
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        names=z.namelist();same(len(names),len(set(names)),'unique APK ZIP members')
        for name in names:safe_member(name)
        names=[n for n in names if not n.startswith('META-INF/')]
        same(set(names),set(wanted),'every actual APK payload is inventoried')
        need(sum(z.getinfo(n).file_size for n in names)<=512*1024*1024,'bounded APK payload bytes')
        result={}
        for name in names:
            b=z.read(name);same(pin(b),{k:wanted[name][k] for k in ('bytes','sha256')},'complete APK payload '+name)
            result[name]=b
    return result

def dex_classes(raw):
    """The actual compiler's complete class-definition parser, with integrity checks."""
    need(len(raw)>=112 and raw[:4]==b'dex\n' and raw[7]==0,'standard DEX required')
    need(struct.unpack_from('<I',raw,32)[0]==len(raw) and struct.unpack_from('<I',raw,36)[0]==112
         and struct.unpack_from('<I',raw,40)[0]==0x12345678,'DEX header size or endian differs')
    need(hashlib.sha1(raw[32:]).digest()==raw[12:32]
         and zlib.adler32(raw[12:])&0xffffffff==struct.unpack_from('<I',raw,8)[0],'DEX integrity checksum differs')
    def u32(offset):
        need(0<=offset<=len(raw)-4,'truncated DEX integer');return struct.unpack_from('<I',raw,offset)[0]
    strings,string_at,types,type_at,count,table=(u32(i) for i in (56,60,64,68,96,100))
    need(string_at+strings*4<=len(raw) and type_at+types*4<=len(raw) and table+count*32<=len(raw),'truncated DEX table')
    result=set()
    for i in range(count):
        kind=u32(table+i*32);need(kind<types,'invalid DEX class index')
        string=u32(type_at+kind*4);need(string<strings,'invalid DEX type index');at=u32(string_at+string*4)
        for _ in range(5):
            need(at<len(raw),'truncated DEX string length');value=raw[at];at+=1
            if value<128:break
        else:raise ValueError('invalid DEX string length')
        end=raw.find(b'\0',at);need(end>=at,'unterminated DEX descriptor')
        descriptor=raw[at:end].decode('utf-8','strict');need(descriptor not in result,'duplicate DEX class definition')
        result.add(descriptor)
    return result

def inverse_edits(text,edits):
    need(type(edits) is list and edits,'complete actual edits required')
    for e in reversed(edits):
        need(type(e) is dict and type(e.get('before')) is str and type(e.get('after')) is str,
             'complete literal inverse edit')
        if 'offset_after' in e:
            at=e['offset_after'];need(type(at) is int and at>=0 and text[at:at+len(e['after'])]==e['after'],'exact positioned inverse')
            text=text[:at]+e['before']+text[at+len(e['after']):]
        else:
            need(type(e.get('count')) is int and e['count']>0 and text.count(e['after'])==e['count'],'unique complete inverse count')
            text=text.replace(e['after'],e['before'],e['count'])
    return text


def regular(path,limit=512*1024*1024):
    p=Path(path);a=p.lstat()
    need(p.is_absolute() and p.resolve()==p
         and (any(root in p.parents for root in (B,R118,R119,F,F2,F3,OUTER_REPLAY_OLD,OUTER_REPLAY,OWNER_ROOT)) or str(p)in EXTERNAL_FAILED_LOGS)
         and stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,
         'canonical bounded single-link119 input')
    raw=p.read_bytes();z=p.lstat()
    need(all(getattr(a,k)==getattr(z,k)for k in
        ('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        '119 complete input changed while reading')
    if str(p)in EXTERNAL_FAILED_LOGS:
        same((len(raw),sha(raw)),EXTERNAL_FAILED_LOGS[str(p)],'one exact original failed job stream; no job directory access')
    return raw


def ref(path):
    raw=regular(path);return dict(path=str(path),**pin(raw))


def read_ref(row,limit=512*1024*1024):
    need(type(row)is dict and set(row)=={'path','bytes','sha256'} and type(row['path'])is str
         and type(row['bytes'])is int and 0<=row['bytes']<=limit and type(row['sha256'])is str
         and re.fullmatch('[0-9a-f]{64}',row['sha256']),'UNBOUND complete119 immutable reference')
    raw=regular(row['path'],limit);same(pin(raw),{k:row[k]for k in('bytes','sha256')},'119 complete input pin')
    return raw


def decode(raw):
    def pairs(rows):
        result={}
        for k,v in rows:need(k not in result,'duplicate JSON member');result[k]=v
        return result
    return json.loads(raw,object_pairs_hook=pairs,
        parse_constant=lambda _:(_ for _ in()).throw(ValueError('nonfinite JSON')))


def obj(row):return decode(read_ref(row))


def put(path,value):
    raw=value if type(value)is bytes else(json.dumps(value,sort_keys=True,indent=2,ensure_ascii=False,allow_nan=False)+'\n').encode()
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
    try:
        with os.fdopen(fd,'wb',closefd=False)as stream:stream.write(raw);stream.flush();os.fsync(stream.fileno())
    finally:os.close(fd)
    return ref(path)


def mkdir(path):
    p=Path(path);need(p.is_absolute() and p.resolve()==p and B in p.parents and not p.exists(),'fresh independent HOST output')
    p.mkdir(mode=0o700);return p


def source(row,name):
    # Reuse the module identity, never the result of its validation. Every
    # caller first re-reads and hashes the complete pinned source. This keeps
    # the historical parent's explicit import identities stable across the
    # repeated full installation/ACK consumers in one interpreter.
    raw=read_ref(row);key=(row['path'],row['sha256'],name)
    need(all(old==key for old in _SOURCES if old[2]==name),'one exact source identity per module alias')
    if key not in _SOURCES:
        need(name not in sys.modules,'source alias is already owned by another module')
        module=types.ModuleType(name);module.__file__=row['path']
        exec(compile(raw,row['path'],'exec'),module.__dict__)
        _SOURCES[key]=(module,source_code(module))
    module,original=_SOURCES[key]
    need(module.__file__==row['path'] and module.__name__==name
        and sys.modules.get(name,module)is module,'source alias or file identity changed')
    current=source_code(module);same(set(current),set(original),'complete compiled source function set')
    need(all(current[key][0]is value[0] and current[key][1]is value[1]for key,value in original.items()),
        'source-bound callable or code object was replaced')
    return module


def source_code(module):
    result={}
    for name,value in vars(module).items():
        if isinstance(value,types.FunctionType) and value.__module__==module.__name__:
            result[name]=(value,value.__code__)
        elif isinstance(value,type) and value.__module__==module.__name__:
            for child,method in vars(value).items():
                if isinstance(method,(staticmethod,classmethod)):method=method.__func__
                if isinstance(method,types.FunctionType):result[name+'.'+child]=(method,method.__code__)
    return result


def tree_rows(root):
    rows=[]
    for p in sorted(root.rglob('*')):
        need(not p.is_symlink(),'source symlink forbidden')
        if p.is_file():rows.append(dict(path=p.relative_to(root).as_posix(),**pin(regular(p))))
    return rows


def signature(assembly):
    stages=assembly['stages'];need(type(stages)is list and len(stages)==3,'all three actual signing stages')
    same([r['label']for r in stages],['verify-donor116','sign119','verify119'],'actual119 signing order')
    for row in stages:
        same(row['exit_code'],0,'actual signing stage completed')
        need(type(row['elapsed_seconds'])in(int,float) and math.isfinite(row['elapsed_seconds'])
             and 0<=row['elapsed_seconds']<=181,'bounded signing execution')
        read_ref(row['stdout']);read_ref(row['stderr'])
    final=stages[-1];parent=Path(APK['path']).parent
    same(final['argv'],[str(JAVA),'-Djava.io.tmpdir='+str(parent/'host-tmp'),'-jar',str(SIGNER),
        'verify','--verbose','--print-certs',APK['path']],'whole signature verification argv')
    same(read_ref(final['stderr']),b'','actual signature stderr')
    output=read_ref(final['stdout']).decode('utf-8')
    same(re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$',output,re.M),[CERT],
        'one same actual signer')
    need('Number of signers: 1'in output and 'Verified using v3 scheme (APK Signature Scheme v3): true'in output,
        'complete v3 signature proof')
    for path,wanted in TOOL_PINS.items():same((len(regular(path)),sha(regular(path))),wanted,'signature executable bytes')


def validate_build(sdk_helper,host_source):
    """Consume a real119 build; this deliberately does not assert full185/READY."""
    manifest=obj(SOURCE_MANIFEST);freeze=obj(FREEZE);assembly=obj(ASSEMBLY);full=obj(SDK_JOIN)
    fields(manifest,dict(schema='hepta.candidate119.complete-compiler-source-manifest.v1',
        candidate_version_code=119,tree_sha256=TREE),'actual119 compiler input')
    compiled=source_rows(manifest['files'],3867,'all119 compiler files')
    same(len(manifest['production_inputs']),900,'all119 production inputs')
    same(tree_rows(R119/'source'),manifest['files'],'whole actual119 compiler source unchanged')
    fields(freeze,dict(schema='hepta.candidate119.complete-source-freeze.v1',frozen=True,
        source_files=3867,production_inputs=900,source_manifest=SOURCE_MANIFEST,tree_sha256=TREE,
        source_root=str(R119/'source'),phone_operations=0,business_verified=False,
        real_sku_or_confirmation_page_contract_qualified=False),'actual119 source scope')
    fields(assembly,dict(schema='hepta.integrated119.same-signer-assembly.v1',passed=True,
        version_code=119,version_name='0.119.0',package=PKG,signer_sha256=CERT,internet_permission=False,
        phone_operations=0,installed_on_phone=False,native_model_executed=False,canonical185_pass_claimed=False,
        performance_qualified=False,phone_correctness_qualified=False,source_unchanged=True,
        signing_key_unchanged=True,all32_native_payloads_unchanged=True,all_43_model_pins_unchanged=True,
        all_10_shared_runtime_members_unchanged=True,model_weights_read=False,native_member_count=32,
        preserved_native_members=32,changed_native_members=0,changed_native_member=None,
        resource_table_aligned=True,source_manifest=SOURCE_MANIFEST,source_freeze=FREEZE,
        source_tree_sha256=TREE,apk=APK,changed_payloads=CHANGED),'actual119 same-signer assembly')
    helper=source(sdk_helper,'actual119_artifact_sdk');sdk=helper.load(Path(host_source));receipt=sdk.receipt()
    fields(receipt,dict(schema='hepta.current119.actual-sdk-host-dependency.v1',candidate_version=119,
        complete_sdk_production_classes=1263,sdk_jar_host_entry_classes=0,complete_class_inventory_verified=True,
        sdk_jar_production_classes_byte_exact=True,sdk_jar_production_overlay=False,
        sdk_jar_production_recompiled=False,prepared_classpath_commands=[],phone_operations=0),'actual SDK1263 source join')
    same(receipt['inputs']['ready'],SDK_JOIN,'actual complete119 builder')
    same(receipt['inputs']['jar'],SDK_JAR,'whole actual119 SDK jar')
    same(receipt['inputs']['source_manifest'],SOURCE_MANIFEST,'actual119 compiler inputs')
    same(receipt['inputs']['helper'],sdk_helper,'exact executed SDK consumer')
    same(receipt['production_source_join']['source_root'],str(host_source),'source being compiled by185')
    imported=obj(full['compiler_source_manifest'])
    for key in('files','production_inputs','tree_sha256'):
        same(imported[key],manifest[key],'exact original Mac compiler source '+key)
    same(read_ref(assembly['compiler_result']),read_ref(receipt['inputs']['actual_compile_result']),
        'signed actual complete SDK compiler byte join')
    same(assembly['compiler_export'],full['compiled_export'],'exact actual compiler export')
    read_ref(full['compiled_export']);read_ref(assembly['native_payload_comparison'])
    current=payloads(read_ref(APK),assembly['payloads']);donor=obj(DONOR_ASSEMBLY)
    fields(donor,dict(passed=True,version_code=118,signer_sha256=CERT,internet_permission=False,apk=DONOR_APK),
        'exact actual118 donor, never a stale115/117 identity')
    previous=payloads(read_ref(DONOR_APK),donor['payloads'])
    same(set(current),set(previous),'complete actual118/119 payload membership')
    same(sorted(n for n in current if current[n]!=previous[n]),CHANGED,'only manifest/build identity/DEX changed')
    native=obj(NATIVE118_119);fields(native,dict(schema='hepta.actual118-to119.native-full-byte-comparison.v1',
        passed=True,original118=DONOR_APK,candidate119=APK,member_count=32,changed_count=0,
        full_bytes_compared=True,phone_operations=0),'actual118→119 native comparison')
    names=sorted(n for n in current if n.startswith('lib/'));same(len(names),32,'complete32 native payloads')
    same(native['members'],[dict(path=n,**pin(current[n]))for n in names],'all native member full pins')
    for name in names:same(current[name],previous[name],'whole actual118/119 native bytes '+name)
    identity=current['assets/hepta-build-identity.json'];same(sha(identity),assembly['embedded_build_identity_sha256'],
        'embedded real119 build identity')
    compiled_root=Path(ASSEMBLY['path']).parent/'compiled'
    same(identity,regular(compiled_root/'actual-build-inputs-r1.json'),'actual compiler build identity bytes')
    inventory=obj(receipt['inputs']['actual_class_inventory']);same(len(inventory['dex']),1,'one actual119 DEX')
    dex=inventory['dex'][0];same(pin(current['classes.dex']),{k:dex['file'][k]for k in('bytes','sha256')},'SDK and signed DEX full byte pin')
    same(current['classes.dex'],regular(compiled_root/'dex/classes.dex'),'signed and exported DEX full bytes')
    definitions=dex_classes(current['classes.dex']);same(sorted(definitions),dex['classes'],'all actual DEX definitions')
    need({'L'+r['path'][:-6]+';'for r in inventory['application_classes']}<=definitions
        and set(inventory['required_ocr'])<=definitions and not any(n.startswith('Landroid/')for n in definitions),
        'complete1263 application and OCR definitions without framework replacement')
    raw=read_ref(APK)
    with zipfile.ZipFile(io.BytesIO(raw))as z:
        resources=z.getinfo('resources.arsc');length,extra=struct.unpack_from('<HH',raw,resources.header_offset+26)
        need(resources.compress_type==zipfile.ZIP_STORED and (resources.header_offset+30+length+extra)%4==0,
            'uncompressed aligned resources')
    perms=regular(compiled_root/'evidence/base-permissions.stdout').decode()
    badging=regular(compiled_root/'evidence/base-badging.stdout').decode()
    same(re.findall(r"uses-permission: name='([^']+)'",perms),
        ['org.trillionnium.hepta.webhelper.permission.BIND_EVIDENCE'],'complete actual offline APK permissions')
    need('android.permission.INTERNET'not in perms and
        "package: name='org.trillionnium.hepta.local' versionCode='119' versionName='0.119.0'"in badging,
        'actual binary119 package/version')
    signature(assembly);read_ref(assembly['inherited_mobi112_component']);read_ref(assembly['mobi112_native_completion'])
    return dict(manifest=manifest,assembly=assembly,sdk=receipt,inventory=inventory,
        source_manifest=SOURCE_MANIFEST,signed_apk=APK,sdk_join=SDK_JOIN,sdk_jar=SDK_JAR,
        source_freeze=FREEZE,native118_119=NATIVE118_119,donor_apk=DONOR_APK,
        build_verified=True,full185_verified=False,phone_operations=0,phone_admission_granted=False)


def bound():
    value=BOUND_TARGET
    need(type(value)is dict and set(value)=={'schema','source_manifest','host_helpers','sdk_helper',
        'host_changes','host_repair','prior_failures','collector_binding','full185','corrected_outer'},'UNBOUND actual final119 artifacts')
    same(value['schema'],'hepta.normal119.actual-artifact-binding.v1','closed119 final artifact binding')
    for key in set(value)-{'schema','host_helpers'}:read_ref(value[key])
    names=value['host_helpers'];need(type(names)is list and names==sorted(set(names)) and names,
        'exact reviewed final HOST helper set required')
    for name in names:safe_member(name)
    return value


def regression_source(binding,build):
    manifest=obj(binding['source_manifest']);root=Path(manifest['source_root'])
    need(root.is_absolute() and root.resolve()==root and any(p in root.parents for p in(F,F2,F3)),
        'fixed independent119 HOST root')
    fields(manifest,dict(schema='hepta.current119.complete-host-source-freeze.v1',version_code=119,
        version_name='0.119.0',file_count=3867,production_inputs_count=900,
        actual_compiler_source_manifest=SOURCE_MANIFEST,phone_operations=0),'full actual119 HOST source')
    same(manifest['production_inputs'],build['manifest']['production_inputs'],'all900 original production inputs')
    files=source_rows(manifest['files'],3867,'complete119 HOST files')
    compiler=source_rows(build['manifest']['files'],3867,'complete119 compiler files')
    same(set(files),set(compiler),'complete compiler/HOST membership')
    same(tree_rows(root),manifest['files'],'all actual119 HOST source bytes unchanged')
    same(sha(json.dumps(manifest['files'],sort_keys=True,separators=(',',':')).encode()),manifest['tree_sha256'],'complete source tree hash')
    changed=sorted(n for n in files if files[n]!=compiler[n]);same(changed,binding['host_helpers'],'only explicit reviewed HOST changes')
    need(not set(changed)&{r['path']for r in manifest['production_inputs']},'no production changes for119 gates')
    same(manifest['host_changes'],binding['host_changes'],'bound whole-source HOST inverse')
    same(manifest['host_repair_proof'],binding['host_repair'],'bound HOST repair lineage')
    changes=obj(binding['host_changes']);fields(changes,dict(schema='hepta.current119.host-only-binding-delta.v1',
        complete_compiler_manifest=SOURCE_MANIFEST,no_assertions_removed=True,no_production_changes=True,
        phone_operations=0),'complete HOST-only119 source binding')
    rows=changes['changes'];same(sorted(r['path']for r in rows),changed,'all exact helper changes once')
    for row in rows:
        raw=regular(root/row['path']);same(pin(raw),row['candidate'],'whole helper candidate')
        original=inverse_edits(raw.decode(),row['edits']).encode();same(pin(original),row['original'],'whole helper inverse')
        same(pin(original),{k:compiler[row['path']][k]for k in('bytes','sha256')},'actual complete compiler predecessor')
    same(ref(root/'tools/current114_sdk.py'),binding['sdk_helper'],'actual full SDK consumer source')
    same(obj(manifest['actual_sdk119_dependency']),build['sdk'],'entire actual119 SDK dependency receipt')
    overlay=obj(manifest['production_overlay']);fields(overlay,dict(schema='hepta.current119.complete-sdk-execution.v1',
        production_overlays=[],android_ports=[],source_manifest=SOURCE_MANIFEST,
        actual_sdk119_dependency=manifest['actual_sdk119_dependency'],full_sdk_classes=1263,production_inputs=900,
        actual119_source_compiled=True,source_qualification_is_detached_copy_only=True,phone_operations=0),
        'actual full SDK execution never a production overlay')
    return manifest


def failure_lineage(binding,manifest):
    prior=obj(binding['prior_failures']);same(manifest['prior_failure_evidence'],binding['prior_failures'],'exact final failure ledger')
    same(set(prior),{'schema','first119_failed185','second119_failed185','inherited_prior',
        'all_pinned_original_artifacts','missing_child_results','historical118_full185_pass',
        'historical118_pass_is_not119_acceptance','phone_operations'},'closed final119 complete failure lineage')
    fields(prior,dict(schema='hepta.current119.inherited-original-failure-evidence.v1',
        historical118_pass_is_not119_acceptance=True,phone_operations=0),'explicit119 failure provenance')
    same(prior['all_pinned_original_artifacts'],manifest['original_failed_results'],'all original failures retained')
    for row in manifest['original_failed_results']:read_ref(row)
    read_ref(prior['inherited_prior']);read_ref(prior['historical118_full185_pass'])
    same(prior['historical118_full185_pass'],manifest['historical118_full185_pass'],'historical118 pass reference only')
    for path in prior['missing_child_results']:
        p=Path(path);need(p.is_absolute() and any(r in p.parents for r in(B,R118,R119,F,F2,F3)),
            'original missing child must belong to actual evidence root')
        need(not p.exists() and not p.is_symlink(),'original absent failed child was not fabricated')
    read_ref(binding['host_repair'])
    first=failed_first119(prior['first119_failed185']);second=failed_second119(prior['second119_failed185'])
    inherited=obj(prior['inherited_prior'])
    same(prior['missing_child_results'],inherited['missing_child_results']+first['missing_child_results']+
        second['missing_child_results'],'complete ordered historical and both119 missing receipt sets')
    for evidence in(first,second):
        for row in evidence['all_refs']:
            need(row in prior['all_pinned_original_artifacts'],'all actual failed119 artifacts remain in final immutable closure')
        for path in evidence['missing_child_results']:
            need(path in prior['missing_child_results'],'failed119 missing child is still explicitly retained')
    return prior


def failed_first119(reference):
    value=obj(reference)
    same(set(value),{'schema','outer','host_checks','actual_gates','passed_gates','failed_gates','validator_errors',
        'complete_streams','all_refs','missing_child_results','original_failed_inner_created','phone_operations'},
        'closed actual first119 failed collection')
    fields(value,dict(schema='hepta.current119.actual-failed185-preservation.v1',actual_gates=185,passed_gates=100,
        failed_gates=85,validator_errors=35,complete_streams=370,original_failed_inner_created=False,
        phone_operations=0),'real100/185 failure is retained, not rewritten')
    same(value['outer'],dict(path=str(F/'full185-run-r1/RESULT.json'),bytes=1971,
        sha256='31a284780684feed0ddea68b248700109e2d1727d2dd5e53da43d52ced50db56'),'actual first119 terminal')
    same(value['host_checks'],dict(path=str(F/'full185-run-r1/collection/gates/HOST-CHECKS.json'),bytes=991347,
        sha256='a35f544b503f883c2cbe63ff2f2358507e606e88af45435eb1996057bdf9e040'),'actual185 complete failure journal')
    outer=obj(value['outer']);checks=obj(value['host_checks'])
    fields(outer,dict(passed=False,exit_code=1,source_unchanged=True),'unchanged genuine failed first119 execution')
    fields(checks,dict(all_pass=False),'actual failed original185 collector')
    same((len(checks['checks']),sum(row['exit_code']==0 for row in checks['checks']),len(checks['collector_errors'])),
        (185,100,35),'complete actual first119 gate/validator totals')
    refs=value['all_refs'];same(len(refs),len({row['path']for row in refs}),'one original reference per failed artifact')
    indexed={row['path']:row for row in refs}
    for row in refs:read_ref(row)
    for row in(value['outer'],value['host_checks']):same(indexed.get(row['path']),row,'original summary is in complete ledger')
    gates=F/'full185-run-r1/collection/gates';missing=[]
    for row in checks['checks']:
        for stream in('stdout','stderr'):
            wanted=dict(path=str(gates/(row['name']+'.'+stream)),bytes=row[stream+'_bytes'],sha256=row[stream+'_sha256'])
            same(indexed.get(wanted['path']),wanted,'all370 original complete stdout/stderr streams')
        child=gates/row['name']/'RESULT.json'
        if str(child)in indexed:read_ref(indexed[str(child)])
        else:missing.append(str(child))
    missing.append(str(F/'full185-run-r1/collection/RESULT.json'))
    same(value['missing_child_results'],missing,'exact actually missing child/inner set, no invented receipt')
    for path in missing:need(not Path(path).exists()and not Path(path).is_symlink(),'original missing failure receipt must stay absent')
    return value


def failed_second119(reference):
    value=obj(reference)
    same(set(value),{'schema','outer','inner','host_checks','actual_gates','passed_gates','failed_gates','validator_errors',
        'complete_streams','all_refs','missing_child_results','original_failed_inner_created','phone_operations'},
        'closed actual second119 failed collection')
    fields(value,dict(schema='hepta.current119.actual-failed185-preservation.v1',actual_gates=185,passed_gates=183,
        failed_gates=2,validator_errors=8,complete_streams=370,original_failed_inner_created=True,
        phone_operations=0),'real183/185 failure is retained, not rewritten')
    same(value['outer'],dict(path=str(F2/'full185-run-r1/RESULT.json'),bytes=4806,
        sha256='83d054d27d3775ba24c5b0c10761b3cbedc50f2de1b212cdf393841df0a05098'),'actual second119 terminal')
    same(value['inner'],dict(path=str(F2/'full185-run-r1/collection/RESULT.json'),bytes=154848,
        sha256='99d02a10e88427064c40e566b49bf61050a59a4c4426514c416f538dc0a25909'),'actual second119 complete summary')
    same(value['host_checks'],dict(path=str(F2/'full185-run-r1/collection/gates/HOST-CHECKS.json'),bytes=1188427,
        sha256='f39cba5a1510fcb4bba0896dff387bc94e4c787781d8d8b07ec9d5461721734c'),'actual second185 complete failure journal')
    outer=obj(value['outer']);inner=obj(value['inner']);checks=obj(value['host_checks'])
    fields(outer,dict(passed=False,exit_code=1,source_unchanged=True,actual_gates=185,passed_gates=183,
        collection_result=value['inner']),'unchanged genuine failed second119 execution')
    fields(inner,dict(aggregate_passed=False,actual_gates=185,passed_gates=183),'unchanged second119 failed inner')
    same([row['name']for row in inner['failed_gates']],['native-xiaomi-ordinary-preview','native-ctrip-post-effect-read'],
        'the two actual remaining failed119 gates')
    same((len(outer['validator_errors']),len(inner['validator_errors'])),(8,8),'all actual second119 validator errors retained')
    fields(checks,dict(all_pass=False),'actual failed second185 collector')
    same((len(checks['checks']),sum(row['exit_code']==0 for row in checks['checks']),len(checks['collector_errors'])),
        (185,183,8),'complete actual second119 gate/validator totals')
    refs=value['all_refs'];same(len(refs),len({row['path']for row in refs}),'one original second119 artifact reference')
    indexed={row['path']:row for row in refs}
    for row in refs:read_ref(row)
    for row in(value['outer'],value['inner'],value['host_checks']):
        same(indexed.get(row['path']),row,'original second119 summary is in complete ledger')
    gates=F2/'full185-run-r1/collection/gates';missing=[]
    for row in checks['checks']:
        for stream in('stdout','stderr'):
            wanted=dict(path=str(gates/(row['name']+'.'+stream)),bytes=row[stream+'_bytes'],sha256=row[stream+'_sha256'])
            same(indexed.get(wanted['path']),wanted,'all370 original second119 complete stdout/stderr streams')
        child=gates/row['name']/'RESULT.json'
        if str(child)in indexed:read_ref(indexed[str(child)])
        else:missing.append(str(child))
    same(value['missing_child_results'],missing,'exact original second119 missing child set')
    for path in missing:need(not Path(path).exists()and not Path(path).is_symlink(),'second119 missing failure receipt stays absent')
    return value


def regression(binding,build):
    manifest=regression_source(binding,build);prior=failure_lineage(binding,manifest);outer=obj(binding['full185'])
    same(binding['full185'],dict(path=str(F3/'full185-run-r1/RESULT.json'),bytes=2740,
        sha256='414bdd5743be664cb02e0e34af39c3761293a74956c39e08551d5a33669ef187'),
        'original185 successful commands with its sole real failed outer remain unchanged')
    fields(outer,dict(schema='hepta.current119.full185.docker-execution.v1',passed=False,exit_code=1,
        phone_operations=0,source_manifest=binding['source_manifest'],actual_gates=185,passed_gates=185,
        failed_gate_names=[],validator_errors=[ORIGINAL_OUTER_ERROR],all_current185_gates_and_validators_passed=False,
        source_unchanged=True,all_original_failed_artifacts_unchanged=True,
        original_missing_child_results_unchanged=True,historical118_pass_unchanged=True,
        historical118_pass_is_not119_acceptance=True,canonical185_pass_claimed=False,
        regression185_binding=binding['collector_binding'],prior_failure_evidence=binding['prior_failures']),
        'exact original119 failure is preserved; independent complete outer replay is mandatory')
    for name in('stdout','stderr'):read_ref(outer[name])
    inner=obj(outer['collection_result']);fields(inner,dict(schema='hepta.current119185.complete-collection-summary.v1',
        scope='host_only',phone_operations=0,current_version=119,production_inputs_count=900,
        original_legacy185_pass_claimed=False,canonical185_pass_claimed=False,aggregate_passed=False,
        original185_membership_complete=True,actual_gates=185,passed_gates=185,failed_gates=[],validator_errors=[ORIGINAL_OUTER_ERROR],
        source_inputs_unchanged=True,current_harness_case_files_unchanged=True,original_call_order_unchanged=True,
        original_failed_results_unchanged=True,source_manifest=binding['source_manifest']),
        'actual complete119 original185 collector')
    for key in('host_changes','actual_sdk119_dependency','production_overlay'):
        same(inner[key],manifest[key],'full collector source dependency '+key)
    same(inner['original_failed_result_refs_after_full_run'],manifest['original_failed_results'],'entire retained failure list')
    read_ref(inner['original_failfast_r11_result'])
    transform=obj(inner['transformation']);fields(transform,dict(schema='hepta.original185.orchestration-only-transform.v1',
        source_manifest=binding['source_manifest'],original_run_call_ast_identical=True,
        original_validator_ast_retained=True,current_harness_manifest_captures_all_prior_adaptations=True,
        production_modified=False,all_gate_loop_bodies_whole_inverse_identical=True,
        gate_loop_iteration_errors_preserved=True,phone_operations=0,canonical185_pass_claimed=False),
        'original command/validator bodies remain intact')
    same(transform['driver'],ref(Path(manifest['source_root'])/'tools/run_host_checks.py'),'actual main gate driver')
    for name in('author','generated'):read_ref(transform[name])
    for name in('imported_gate_module','imported_mobi_startup_gate_module'):
        row=transform[name];fields(row,dict(whole_original_module_inverse_identical=True,
            original_gate_call_ast_and_order_identical=True,all_original_validator_bodies_retained=True,
            every_original_iteration_attempted=True,all_iteration_failures_preserved=True,source_file_modified=False),
            'complete imported validator loop');read_ref(row['module']);read_ref(row['generated'])
    collector=obj(binding['collector_binding']);fields(collector,dict(whole_original_restored=True,assertions_removed=0,
        all_original185_commands_and_timeout_AST_preserved=True,phone_operations=0),'actual119 collector inverse')
    same(collector['candidate'],transform['author'],'whole executed collector')
    restored=inverse_edits(read_ref(collector['candidate']).decode(),collector['edits']).encode()
    same(pin(restored),dict(bytes=18579,sha256='9e7566da7bcebf63f5f216c299e99a5bc24eb5910c1b86287862bce54d910e02'),
        'exact original185 orchestration source')
    same(restored,read_ref(collector['original_ref']),'original collector full bytes')
    checks=obj(inner['collection_result']);fields(checks,dict(schema='hepta.current119185.continue-collection.v1',
        all_pass=False,original185_membership_complete=True,collector_errors=[ORIGINAL_OUTER_ERROR],canonical185_pass_claimed=False,
        fail_fast_semantics_modified_for_collection=True,original_gate_commands_use_current_immutable_source=True,
        all_gate_loop_iterations_collected_individually=True,original_legacy185_pass_claimed=False),
        'whole actual119 gate journal')
    expected=obj(transform['expected185']);same(checks['collector_expected185_names'],expected,'original185 ordered names')
    need(type(expected)is list and len(expected)==len(set(expected))==185,'complete unique185 original names')
    rows=checks['checks'];same([r['name']for r in rows],expected,'every original gate in original order exactly once')
    parent=Path(inner['collection_result']['path']).parent
    for row in rows:
        fields(row,dict(exit_code=0,collector_execution_error=None,current_harness_case_file_unchanged_during_execution=True),
            'real complete successful gate '+row['name'])
        need(type(row['elapsed_s'])in(int,float) and math.isfinite(row['elapsed_s']) and row['elapsed_s']>=0,'actual gate duration')
        need(type(row['argv'])is list and row['argv'] and all(type(s)is str for s in row['argv']),'full gate argv')
        for stream in('stdout','stderr'):
            same(pin(regular(parent/(row['name']+'.'+stream))),
                dict(bytes=row[stream+'_bytes'],sha256=row[stream+'_sha256']),'full actual gate stream')
    corrected=corrected_outer(binding,manifest,outer,inner,checks,transform,expected)
    return dict(wrapper=binding['full185'],original_wrapper_passed=False,summary=outer['collection_result'],checks=inner['collection_result'],
        corrected_outer=corrected,all_corrected_outer_validators_passed=True,
        source_manifest=binding['source_manifest'],sdk_dependency=manifest['actual_sdk119_dependency'],
        actual_gates=185,passed_gates=185,all_gate_streams_verified=True,all_validators_retained=True,
        production_inputs_byte_exact=True,phone_operations=0,phone_correctness_qualified=False)


def corrected_outer(binding,manifest,outer,inner,checks,transform,expected):
    """Keep the real failed wrapper and consume the independent full replay."""
    wrapper=obj(binding['corrected_outer'])
    same(binding['corrected_outer']['path'],str(OUTER_REPLAY/'execution-r1/RESULT.json'),
        'one independently executed corrected119 outer')
    fields(wrapper,dict(schema='hepta.current119.readonly-outer-execution.v1',passed=True,exit_code=0,
        phone_operations=0,gate_processes_launched=0),'actual complete read-only outer execution')
    for key in('request','stdout','stderr','source_manifest','replay_result'):read_ref(wrapper[key])
    same(read_ref(wrapper['stderr']),b'','actual outer wrapper stderr')
    request=obj(wrapper['request']);fields(request,dict(source_and_all_original_archives_readonly=True,
        network_none=True,phone_operations=0,original185_tests_reexecuted=False),'no repeated gate or phone operation')
    source_manifest=obj(wrapper['source_manifest'])
    same(wrapper['source_manifest']['path'],str(OUTER_REPLAY/'SOURCE-MANIFEST.json'),'exact independent outer source manifest')
    fields(source_manifest,dict(schema='hepta.current119.readonly-outer-source.v1',all185_rerun=False,
        original_source_modified=False,phone_operations=0),'complete independent outer-only source')
    source_pins={
        'CHANGES.diff':(3178,'0dccb2188bde4d5395eb4abf57577a86eb2ed6f29de4d3635998843b26a76608'),
        'LINK-OBSERVATIONS.json':(38322,'fa7b1179b5f982df7fcb8ceca9c070c5763443ccc0a21df65b9aa0abbf868874'),
        'PATCH.json':(4915,'014cc1adc8835da9f85358ed761461ef4d67082293e364763d86d9e91b1f21bf'),
        'REPLAY-DERIVATION.json':(5760,'1ba5f72b9f5636fe39d3a87d7c05e18e49a32b7d7a7e7bb048e9005217297714'),
        'author/archival_inventory119.py':(5845,'93d6d659fda8a655a9f2d14ff7a0d1a0fd414597c37f3444bfe0e8785348ced6'),
        'author/launch_readonly_outer119.py':(3444,'952c603e005b6b07baca49898b39881032e116b716ffa5361453a4c3a13c5e28'),
        'author/replay_outer119.py':(26285,'67a9da4fa8fe08c887660781d4574079b60b16fedf6e504e94bc33d02589956d'),
        'host_gate086.py':(91771,'ee83b93be88e48a7f3be2540e071d2ae00aae9f141a402588a7f21c71a1c9403')}
    same(source_manifest['files'],[dict(path=name,bytes=size,sha256=digest)
        for name,(size,digest)in sorted(source_pins.items())],'all eight reviewed complete replay source members')
    for row in source_manifest['files']:
        same(pin(regular(OUTER_REPLAY/row['path'])),{k:row[k]for k in('bytes','sha256')},'whole independent outer source')
    result=obj(wrapper['replay_result']);same(wrapper['replay_result']['path'],str(OUTER_REPLAY/'runs/replay-r1/RESULT.json'),
        'one actual inner replay result')
    fields(result,dict(schema='hepta.current119.full185.corrected-outer-readonly.v1',passed=True,scope='host_only',
        phone_operations=0,actual_gate_processes_launched=0,model_inference=False,business_qualified=False,
        canonical185_pass_claimed=False,original_failed_result_rewritten=False,source_manifest=binding['source_manifest'],
        actual_sdk119_dependency=manifest['actual_sdk119_dependency'],host_changes=binding['host_changes'],
        host_repair_proof=binding['host_repair'],prior_failure_evidence=binding['prior_failures'],
        regression185_binding=binding['collector_binding'],original_outer=binding['full185'],
        original_inner=outer['collection_result'],original_host_checks=inner['collection_result'],
        source_files=3867,production_inputs=900,production_classes=1263,actual_gates=185,passed_gates=185,
        whole_original_consumer_inverse=True,whole_original_helper_inverse=True,
        original_orchestration_reconstructed_from_exact_collector=True,original_collector_whole_inverse=True,
        original_failure_reproduced=ORIGINAL_OUTER_ERROR['message'],all_original_outer_validators_passed=True,
        all_185_ordered_argv_and_streams_verified=True,all_original185_timeouts_preserved=True,
        denied_effects=[],source_unchanged=True,entire_original_archive_unchanged=True,
        all_prior_failed_evidence_unchanged=True,prior_replay_inner_absent=True),'complete original validators actually replayed successfully')
    same(result['original_inner'],dict(path=str(F3/'full185-run-r1/collection/RESULT.json'),bytes=271539,
        sha256='bab7028653f736f50b8ef3daf00ca3163a830c05d773be32be577625aad9e7a2'),'original failed inner preserved')
    same(result['original_host_checks'],dict(path=str(F3/'full185-run-r1/collection/gates/HOST-CHECKS.json'),bytes=1190017,
        sha256='0a10f980e271115eb40b770adf5e57d24c5a1a058ff56cd4cfc788fe48bd5118'),'original all185 execution journal preserved')
    same(result['candidate_consumer'],ref(OUTER_REPLAY/'host_gate086.py'),'exact whole corrected consumer')
    same(result['consumer_patch'],ref(OUTER_REPLAY/'PATCH.json'),'whole reviewed one-site consumer inverse')
    same(result['replay_author'],ref(OUTER_REPLAY/'author/replay_outer119.py'),'complete executed replay author')
    same(result['original_driver'],transform['driver'],'same entire original185 driver')
    same(result['original_transformation'],inner['transformation'],'same original185 orchestration proof')
    same(result['expected185'],transform['expected185'],'same original185 ordered membership')
    same(obj(result['expected185']),expected,'same complete185 names')
    same(result['original_orchestration'],transform['generated'],'same original sealed orchestration bytes')
    patch=obj(result['consumer_patch']);fields(patch,dict(schema='hepta.current119.diagnostic-outer-whole-source-inverse.v1',
        assertions_removed=0,production_changes=0,test_changes=0,phone_operations=0,
        whole_original_consumer_restored=True,whole_original_helper_restored=True),'only exact current helper qualification changes')
    old_consumer=regular(Path(manifest['source_root'])/'tools/host_gate086.py')
    candidate=read_ref(result['candidate_consumer']);same(pin(old_consumer),patch['original_consumer'],'original complete validator bytes')
    same(pin(candidate),patch['candidate_consumer'],'complete corrected validator bytes');same(len(patch['edits']),1,'one whole-source consumer seam')
    same(inverse_edits(candidate.decode(),patch['edits']).encode(),old_consumer,'entire old outer validator restored byte for byte')
    diagnostic=regular(Path(manifest['source_root'])/'tests/observation-diagnostics/run_host.py')
    same(pin(diagnostic),patch['diagnostic_current'],'same helper actually executed in185')
    same(len(patch['diagnostic_edits']),2,'two exact existing qualification edits only')
    same(pin(inverse_edits(diagnostic.decode(),patch['diagnostic_edits']).encode()),patch['diagnostic_original'],
        'entire actual helper restores its original predecessor')
    same(result['replay_derivation'],ref(OUTER_REPLAY/'REPLAY-DERIVATION.json'),'complete archival-only reader derivation')
    derivation=obj(result['replay_derivation']);fields(derivation,dict(schema='hepta.current119.readonly-outer-r2-derivation.v1',
        original185_gates_changed=False,original_outer_assertions_changed=False,original_source_or_archive_changed=False,
        phone_operations=0),'only a typed inventory for original negative-test fixtures')
    changes=derivation['changes'];same([r['path']for r in changes],
        ['author/replay_outer119.py','author/launch_readonly_outer119.py'],'both entire replay sources retain their predecessor')
    for row in changes:
        same(row['whole_original_restored'],True,'complete replay source inverse')
        candidate=regular(OUTER_REPLAY/row['path']);same(pin(candidate),row['candidate'],'new complete replay source')
        original=inverse_edits(candidate.decode(),row['edits']).encode();same(pin(original),row['original'],'complete original replay source pin')
        same(original,regular(OUTER_REPLAY_OLD/row['path']),'every original replay source byte retained outside explicit archival changes')
    prior=[dict(path=str(OUTER_REPLAY_OLD/name),bytes=size,sha256=digest)for name,size,digest in(
        ('execution-r1/RESULT.json',1097,'1f7aa63f52413b779780b45d35d59329368a26d18dd5a65bbc7956f89b26dea2'),
        ('execution-r1/stderr.log',997,'5b8ba52c7bb67bc2be84753c4b2e5aad97e5accbfe19d92b4e12ee68f4cab726'),
        ('execution-r1/stdout.log',0,'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'),
        ('SOURCE-MANIFEST.json',937,'eed096c0b57fee305f19b4f7b981a264b79e04b9391a8d802375de6e616d26a2'))]
    same(result['prior_replay_failure'],prior,'the original failed read-only replay remains unchanged')
    for row in prior:read_ref(row)
    fields(obj(prior[0]),dict(schema='hepta.current119.readonly-outer-execution.v1',passed=False,exit_code=1,
        phone_operations=0,gate_processes_launched=0),'actual first archival reader failure')
    missing=OUTER_REPLAY_OLD/'runs/replay-r1/RESULT.json'
    need(not missing.exists()and not missing.is_symlink(),'original missing inner result was never fabricated')
    observations=ref(OUTER_REPLAY/'LINK-OBSERVATIONS.json');reader=ref(OUTER_REPLAY/'author/archival_inventory119.py')
    same(result['archival_link_observations'],observations,'all original fixture link identities are bound')
    same(result['archival_inventory_reader'],reader,'whole typed archival reader source')
    same(derivation['actual_fixed_link_observations'],{k:observations[k]for k in('bytes','sha256')},'exact42/four observed fixture closure')
    same(derivation['new_archival_reader'],{k:reader[k]for k in('bytes','sha256')},'whole new read-only archival parser')
    archive=obj(result['original_archive_manifest']);fields(archive,dict(schema='hepta.current119.full185.original-archive.v2',
        root=str(F3/'full185-run-r1'),archival_link_observations=observations,archival_inventory_reader=reader,
        symlink_count=42,hardlink_members=4,hardlink_pairs=2,link_targets_inside_same_archive=True,
        phone_operations=0),'entire actual old archive with its exact negative-test fixtures')
    # This source-pinned pure function is restricted to the exact old archive.
    # Its typed42/four inventory never turns a fixture into an executable ref;
    # regular(), read_ref() and every source-tree check remain single-link.
    inventory=source(result['replay_author'],'normal119_complete_archival_inventory')
    same(inventory.A,F3/'full185-run-r1','one fixed original archive root')
    same(inventory.snapshot(F3/'full185-run-r1'),archive['files'],
        'every original ordinary file, link target and hardlink pair remains exact')
    calls=obj(result['replay_calls']);same(len(calls),185,'all original gate call observations')
    gates=Path(inner['collection_result']['path']).parent
    for index,(call,row)in enumerate(zip(calls,checks['checks']),1):
        same(set(call),{'ordinal','name','argv','original_timeout_seconds','exit_code','stdout','stderr'},'complete original gate replay call')
        fields(call,dict(ordinal=index,name=row['name'],argv=row['argv'],exit_code=0),'same original successful gate operation')
        need(type(call['original_timeout_seconds'])is int and call['original_timeout_seconds']>0,'original bounded timeout')
        for key in('stdout','stderr'):
            same(call[key],dict(path=str(gates/(row['name']+'.'+key)),bytes=row[key+'_bytes'],sha256=row[key+'_sha256']),
                'every original full stream is the actual185 stream');read_ref(call[key])
    replay=obj(result['replay_report']);fields(replay,dict(all_pass=True),'complete independent outer result')
    need('error'not in replay,'no hidden corrected outer failure')
    old_only={'collector_errors','canonical185_pass_claimed','fail_fast_semantics_modified_for_collection',
        'original_gate_commands_use_current_immutable_source','all_gate_loop_iterations_collected_individually',
        'original_legacy185_pass_claimed','collector_expected185_names','original185_membership_complete'}
    same(set(checks)-set(replay),old_only,'only original collector metadata is removed from the independent replay report')
    same(set(replay)-set(checks),{'native_ctrip_post_effect_read_gate'},'only the actually corrected result is newly produced')
    compared=sorted((set(checks)&set(replay))-{'started_host_wall_ms','finished_host_wall_ms','schema','all_pass'})
    same(result['previously_successful_outer_result_fields_unchanged'],compared,'complete unaffected validator field inventory')
    for name in compared:same(replay[name],checks[name],'all prior successful validators remain identical '+name)
    ast_proof=corrected_driver_inverse(result)
    expected_generated={str(gates/'WebTaskDomain.java'),*[str(gates/'calendar-legacy-types'/n)for n in
        ('NativeAppSession.java','NativeCalendarDateEnvelope.java','NativeCalendarDateIntent.java')],
        *[str(gates/'publish-contract-host-tmp'/n)for n in('publish_contract.c','SOURCE-INVERSE.json')],
        *[str(gates/'prompt-budget-host-tmp'/n)for n in('prompt_budget_contract.c','SOURCE-INVERSE.json')],
        *[str(gates/'native-generated'/n)for n in('worker-appuid.c','worker-adapter.diff','worker-adapter.json')]}
    compared_files=result['existing_generated_file_comparisons'];same(len(compared_files),11,'all11 existing generated files compared')
    same({r['path']for r in compared_files},expected_generated,'exact finite original generated members')
    for row in compared_files:read_ref(row)
    same(ast_proof['comparison_only_existing_files'],sorted(expected_generated),'same entire generation comparison boundary')
    return dict(wrapper=binding['corrected_outer'],result=wrapper['replay_result'],source_manifest=wrapper['source_manifest'],
        replay_report=result['replay_report'],replay_calls=result['replay_calls'],ast_inverse=result['replay_transformation'],
        original_archive_manifest=result['original_archive_manifest'],original_failed_wrapper_retained=True,
        complete_outer_replayed=True,all185_original_streams_verified=True,gate_processes_launched=0,phone_operations=0)


def corrected_driver_inverse(result):
    """Independently restore the complete original driver AST from the replay."""
    proof=obj(result['replay_transformation']);fields(proof,dict(schema='hepta.current119.readonly185.ast-inverse.v1',
        original_driver=result['original_driver'],whole_original_AST_restored=True,all_original_validator_statements_retained=True,
        all_original_run_call_AST_order_timeouts_identical=True,phone_operations=0),'complete actual read-only driver inverse')
    raw=read_ref(result['replay_AST']);same(pin(raw),proof['generated'],'whole actual generated replay AST')
    current=ast.parse(raw);original=ast.parse(read_ref(result['original_driver']))
    def main(tree):
        rows=[n for n in tree.body if isinstance(n,ast.FunctionDef)and n.name=='main'];same(len(rows),1,'one entire driver main');return rows[0]
    now=main(current);old=main(original)
    old_runs=[n for n in old.body if isinstance(n,ast.FunctionDef)and n.name=='run'];same(len(old_runs),1,'one original nested run')
    runs=[n for n in now.body if isinstance(n,ast.FunctionDef)and n.name=='run'];same(len(runs),1,'one read-only nested replay run')
    replacement=ast.parse('def run(name,command,timeout=180):\n    return _gate_replay.run(name,command,timeout,report)\n').body[0]
    same(ast.dump(runs[0],include_attributes=False),ast.dump(replacement,include_attributes=False),'only actual command execution is replaced by captured streams')
    same(proof['original_run_function_ast'],ast.dump(old_runs[0],include_attributes=False),'complete original run AST recorded')
    same(proof['replay_run_function_ast'],ast.dump(replacement,include_attributes=False),'complete replay run AST recorded')
    now.body[now.body.index(runs[0])]=copy.deepcopy(old_runs[0])
    old_blocks=[n for n in old.body if isinstance(n,ast.Try)];new_blocks=[n for n in now.body if isinstance(n,ast.Try)]
    same((len(old_blocks),len(new_blocks)),(1,1),'one entire original validator block')
    ob,nb=old_blocks[0],new_blocks[0];same(len(nb.body),2*len(ob.body),'one recorded visit before every unchanged statement')
    visits=[]
    for i,node in enumerate(ob.body):
        row=dict(ordinal=i,line=node.lineno,ast_sha256=sha(ast.dump(node,include_attributes=False).encode()))
        marker=nb.body[2*i];need(isinstance(marker,ast.Expr)and isinstance(marker.value,ast.Call)
            and isinstance(marker.value.func,ast.Name)and marker.value.func.id=='_statement_seen'
            and len(marker.value.args)==1 and not marker.value.keywords,'exact statement visit marker')
        same(ast.literal_eval(marker.value.args[0]),row,'same complete original statement identity')
        same(ast.dump(nb.body[2*i+1],include_attributes=False),ast.dump(node,include_attributes=False),
            'every original outer assertion remains unchanged');visits.append(row)
    same(proof['original_validator_statements'],visits,'complete original validator sequence')
    same(result['original_validator_statements_executed'],len(visits),'every unchanged validator really completed')
    nb.body=copy.deepcopy(ob.body);same(len(nb.finalbody),len(ob.finalbody),'entire original finalizer retained')
    changed=[]
    for i,(old_node,new_node)in enumerate(zip(ob.finalbody,nb.finalbody)):
        if ast.dump(old_node,include_attributes=False)!=ast.dump(new_node,include_attributes=False):changed.append(i)
    same(len(changed),1,'only final report publication becomes an in-memory capture')
    index=changed[0];same(ast.unparse(nb.finalbody[index]),'_capture_replay_report(report)','exact independent report capture')
    same(ast.unparse(ob.finalbody[index]),proof['final_report_statement_original'],'whole original final report writer')
    same(proof['final_report_statement_replay'],'_capture_replay_report(report)','exact replay report writer')
    nb.finalbody[index]=copy.deepcopy(ob.finalbody[index])
    same(ast.dump(current,include_attributes=False),ast.dump(original,include_attributes=False),'complete original185 driver AST restored')
    collector=read_ref(obj(result['regression185_binding'])['candidate']);tree=ast.parse(collector)
    cuts=[i for i,n in enumerate(tree.body)if isinstance(n,ast.Expr)and isinstance(n.value,ast.Call)
        and isinstance(n.value.func,ast.Attribute)and isinstance(n.value.func.value,ast.Name)
        and n.value.func.value.id=='OUT'and n.value.func.attr=='mkdir']
    same(len(cuts),1,'one original pure collector prefix boundary')
    prefix=ast.Module(body=tree.body[:cuts[0]],type_ignores=[])
    same(result['collector_prefix_ast_sha256'],sha(ast.dump(prefix,include_attributes=False).encode()),
        'same full original collector AST construction prefix')
    return proof


def validate():
    binding=bound();manifest=obj(binding['source_manifest'])
    build=validate_build(binding['sdk_helper'],manifest['source_root']);gates=regression(binding,build)
    return dict(schema='hepta.normal119.complete-artifact-proof.v1',version_code=119,
        source_manifest=SOURCE_MANIFEST,signed_apk=APK,assembly=ASSEMBLY,source_freeze=FREEZE,
        sdk_join=SDK_JOIN,sdk_jar=SDK_JAR,sdk_dependency=build['sdk'],donor_apk=DONOR_APK,
        donor_assembly=DONOR_ASSEMBLY,native_payload_comparison=NATIVE118_119,signer_sha256=CERT,
        regression185=gates,all32_native_payloads_equal118=True,all_payload_bytes_verified=True,
        phone_operations=0,installed_on_phone=False,current_phone_admission_granted=False,business_qualified=False)
