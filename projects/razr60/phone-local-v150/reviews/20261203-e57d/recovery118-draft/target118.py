"""Fixed118 artifact verifier for the real117-blocked update.

Signed APK/assembly and final HOST-READY refs remain explicitly UNBOUND until
the independent118 producer supplies them. Historical117 is read through the
unchanged old contract; this module only validates the separately named118 root.
"""
from pathlib import Path
import hashlib, io, json, re, stat, zipfile

B=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
SOURCE_MANIFEST=dict(path=str(T/'COMPILER-SOURCE-MANIFEST.json'),bytes=960324,
    sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306')
SDK_READY=dict(path=str(T/'actual118-complete-sdk-classes/HOST-READY.json'),bytes=286406,
    sha256='caadef20d22d2b7342136d1053ff44bd1d79bef377d0d2ae6025e9bdd47d9fb7')
SDK_RESULT=dict(path=str(T/'actual118-complete-sdk-classes/COMPILE-RESULT.json'),bytes=1559313,
    sha256='ee68d87cf4eb7b5b3bb6539a41e32f74f0cd6adf12e1c11156ac84929d76d6ef')
SDK_INVENTORY=dict(path=str(T/'actual118-complete-sdk-classes/SDK-CLASS-INVENTORY.json'),bytes=458097,
    sha256='66b51198c0b3913bad54c3397b520dde31fcf3f32064d196490d44d218c8a05f')
SDK_JAR=dict(path=str(T/'actual118-complete-sdk-classes/actual118-sdk-classes.jar'),bytes=3619851,
    sha256='fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92')
ADAPTERS=dict(path=str(T/'recovery118-full-sdk-verifiers-r2/HOST-ADAPTERS.json'),bytes=308856,
    sha256='b74254053d65b5fd228878128baca5416b2883d63edeb95e3d58d9cc13e7bda7')
ADAPTER_RESULT=dict(path=str(T/'recovery118-full-sdk-verifiers-r2/RESULT.json'),bytes=11274,
    sha256='e254a06f7c048ad6bdc641403ad0bf879fc309f0a02d268d91399c51599fb0cc')
TREE='354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
PKG='org.trillionnium.hepta.local'
BOUND_TARGET=None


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

def regular(path,limit=512*1024*1024):
    p=Path(path);a=p.lstat()
    need(p.is_absolute() and p.resolve()==p and (B in p.parents or T in p.parents)
         and stat.S_ISREG(a.st_mode) and a.st_nlink==1 and 0<=a.st_size<=limit,
         'canonical exact original or independent118 root')
    raw=p.read_bytes();z=p.lstat()
    need(all(getattr(a,k)==getattr(z,k) for k in
             ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
         '118 artifact changed while read');return raw

def ref(path):
    b=regular(path);return dict(path=str(path),bytes=len(b),sha256=sha(b))

def read_ref(row,limit=512*1024*1024):
    need(type(row) is dict and set(row)=={'path','bytes','sha256'} and type(row['path']) is str
         and type(row['bytes']) is int and 0<=row['bytes']<=limit and
         re.fullmatch('[0-9a-f]{64}',str(row['sha256'])) is not None,'closed118 immutable ref')
    b=regular(row['path'],limit);same((len(b),sha(b)),(row['bytes'],row['sha256']),'118 full immutable input');return b

def obj(row):
    def unique(pairs):
        out={}
        for k,v in pairs:need(k not in out,'duplicate input key');out[k]=v
        return out
    return json.loads(read_ref(row),object_pairs_hook=unique,
        parse_constant=lambda _:(_ for _ in ()).throw(ValueError('nonfinite JSON')))


def sdk():
    manifest=obj(SOURCE_MANIFEST);ready=obj(SDK_READY);compiled=obj(SDK_RESULT);inventory=obj(SDK_INVENTORY)
    fields(manifest,dict(schema='hepta.integrated118.source-freeze.v1',version_code=118,version_name='0.118.0',
        tree_sha256=TREE,file_count=3864,production_inputs_count=897,source_root=str(T/'source')),'real frozen118 source')
    fields(ready,dict(schema='hepta.actual118.complete-sdk-classes-ai.v1',passed=True,candidate_code_version=118,
        production_classes=1248,jar_member_count=1248,host_entry_classes=0,production_classes_byte_exact=True,
        production_overlay=False,production_recompiled=False,original116_sdk_reused=False,
        independent118_source=True,source_tree_sha256=TREE,phone_operations=0),'actual separate118 SDK import')
    fields(compiled,dict(schema='hepta.integrated118.complete-android-build.v1',passed=True,version_code=118,
        version_name='0.118.0',source_tree_sha256=TREE,source_unchanged=True,application_class_count=1248,
        phone_operations=0,installed_on_phone=False),'complete actual118 SDK compilation')
    same(compiled['source_before'],manifest['files'],'whole actual118 compiler inputs')
    same(compiled['source_after'],manifest['files'],'whole actual118 compiler outputs preserve source')
    same(compiled['toolchain_before'],compiled['toolchain_after'],'actual compiler tools unchanged')
    need(len(manifest['files'])==3864 and len(manifest['production_inputs'])==897 and
         all(x['exit_code']==0 for x in compiled['stages']),'complete current118 successful compilation')
    for key,row in [('source_manifest',SOURCE_MANIFEST),('actual_compile_result',SDK_RESULT),('actual_class_inventory',SDK_INVENTORY)]:
        same(read_ref(ready[key]),read_ref(row),'same whole SDK input despite recorded import path alias '+key)
    same(ready['jar'],SDK_JAR,'one actual118 SDK jar')
    same(ready['complete_class_inventory_join'],inventory['application_classes'],'all1248 actual class identities')
    fields(inventory,dict(source_tree_sha256=TREE,all_application_classes_in_dex=True,framework_header_definitions=[]),
           'actual complete118 DEX inventory')
    rows=inventory['application_classes'];same(len(rows),1248,'all production classes')
    with zipfile.ZipFile(io.BytesIO(read_ref(SDK_JAR))) as z:
        names=z.namelist();same(len(names),len(set(names)),'unique SDK jar members')
        same(set(names),{r['path'] for r in rows},'complete actual SDK member set')
        for r in rows:
            b=z.read(r['path']);same((len(b),sha(b)),(r['bytes'],r['sha256']),'full production class '+r['path'])
            same(r['major_version'],52,'actual Java8 source compilation')
    host=obj(ADAPTERS);built=obj(ADAPTER_RESULT)
    fields(host,dict(schema='hepta.actual118.complete-sdk-jvm-verifiers-preassembly.v1',passed=True,
        candidate_code_version=118,source_manifest=SOURCE_MANIFEST,source_tree_sha256=TREE,
        complete_sdk_import=SDK_READY,production_classes=1248,entry_classes=5,jar_member_count=1253,
        production_classes_byte_exact=True,production_overlay=False,production_recompiled=False,
        class_join_is_complete_actual_sdk_inventory=True,assembly_result=None,phone_operations=0),
        'real independently compiled118 HOST entries')
    same(host['complete_class_inventory_join'],rows,'HOST includes all original118 SDK classes')
    fields(built,dict(schema='hepta.actual118.host-adapter-packaging-result.v1',passed=True,
        phone_operations=0,signed_assembly_bound=False,maintenance_package_built=False,
        host_adapters=ADAPTERS,production_classes=1248,entry_classes=5),'actual HOST stage result')
    same(host['jar'],built['jar'],'actual new HOST jar')
    # The complete JAR and every immutable input are hashed again. This never
    # treats old117 classes as118 or a declared class count as the inventory.
    read_ref(host['jar']);read_ref(host['json_runtime'])
    for group in ('host_entry_sources','packaged_host_entry_sources','java_runtime'):
        for row in host[group].values():read_ref(row)
    return dict(manifest=manifest,ready=ready,compiled=compiled,inventory=inventory,host=host)


def bound():
    need(type(BOUND_TARGET) is dict and set(BOUND_TARGET)==
         {'schema','signed_apk','assembly','final_host_ready','regression185','source_freeze'}
         and BOUND_TARGET['schema']=='hepta.fixed118.signed-target-binding.v1'
         and all(v is not None for v in BOUND_TARGET.values()),
         'UNBOUND: actual signed118 APK/assembly/full185/final HOST join required')
    for key in ('signed_apk','assembly','final_host_ready','regression185','source_freeze'):read_ref(BOUND_TARGET[key])
    return BOUND_TARGET


def validate():
    binding=bound();data=sdk();a=obj(binding['assembly']);host=obj(binding['final_host_ready'])
    fields(a,dict(passed=True,version_code=118,version_name='0.118.0',package=PKG,
        signer_sha256=CERT,internet_permission=False,phone_operations=0,installed_on_phone=False,
        source_unchanged=True,all32_native_payloads_unchanged=True),'actual same-signer118 assembly')
    same(a['apk'],binding['signed_apk'],'same fully signed118 APK')
    same(a['source_manifest'],SOURCE_MANIFEST,'signed118 belongs to exact frozen source')
    same(read_ref(a['compiler_result']),read_ref(SDK_RESULT),'signed118 belongs to exact complete SDK build')
    fields(host,dict(schema='hepta.actual118.complete-sdk-jvm-verifiers-ai.v1',passed=True,
        candidate_code_version=118,assembly_result=binding['assembly'],source_manifest=SOURCE_MANIFEST,
        complete_sdk_import=SDK_READY,production_classes=1248,entry_classes=5,jar_member_count=1253,
        production_classes_byte_exact=True,production_overlay=False,production_recompiled=False,
        phone_operations=0),'final signed-DEX joined actual118 HOST package')
    for key in ('jar','json_runtime','complete_class_inventory_join','entry_class_inventory','business_argv_prefix',
                'wire_argv_prefix','raw_argv_prefix','ack_argv_prefix'):
        same(host[key],data['host'][key],'same actual118 HOST input '+key)
    # Assembly and regression consumers are deliberately added only when their
    # real producer schemas are available. No boolean-only final READY can pass.
    raise ValueError('UNBOUND final118 assembly payload/signature and full185 receipt consumer')
