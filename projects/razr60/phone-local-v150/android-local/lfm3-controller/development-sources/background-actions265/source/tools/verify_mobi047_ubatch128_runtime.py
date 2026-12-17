"""Qualify only the exact ubatch128/cache0 component; old component proofs stay historical."""
import hashlib,json,re,struct
from pathlib import Path
from verify_mobi047_runtime import verify_mobi047_dynamic,java_file_rows,read_regular

SOURCE=Path('native/runtime-candidates/mobi047')
PROOF=SOURCE/'memory128-source-splices.json'
BUILD=SOURCE/'provenance/memory128/ANDROID-BUILD-RESULT.json'
PROOF_PIN={'bytes':7916,'sha256':'694007d5972b25436833e03a173e008a1b666f4c08f1417a9907855663c5d17c'}
BUILD_PIN={'bytes':64369,'sha256':'327cc9ea6cd4ed9b409ce36fb3db83de63b7b5606b470ee12e0abebbf3721976'}
BASE_MANIFEST='2213e536b21f6ed1ad6dd2526de2c63f3eccdd1a80681a7df899f2483060b16b'
BASE_MAC='/Users/qianqi/hepta-razr-root1876-20261129/source106-integrated-20261202-r1/'
WORKER='libhepta_mobi047_runner.so'
WORKER_PIN={'bytes':1242056,'sha256':'4b4e3ad10e697678c9e2aaa4365de4fc9956c33cc4032dea31075155bb26b177'}
RUNTIME_PIN={'bytes':1464,'sha256':'928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856'}
PARAMS={'bank':256,'batch':512,'ubatch':128,'context':8192,'checkpoints':0,
 'decode_window':8,'trained_top_k':8,'prompt_cache_ram_mib':0,
 'startup_reserve_bytes':5368709120,'runtime_reserve_bytes':1610612736}
CHANGED={str(SOURCE/n) for n in ('controller-runtime.cpp','mobi-worker.cpp','worker-protocol.h')}
CHANGED.update('src/org/trillionnium/hepta/local/'+n for n in ('Mobi047Contract.java','Mobi047Pins.java'))

def need(ok,reason):
    if not ok:raise ValueError(reason)
def read(path,pin=None):
    path=Path(path);raw=read_regular(path,64*1024*1024,allow_empty=True)
    if pin:need(len(raw)==pin['bytes'] and hashlib.sha256(raw).hexdigest()==pin['sha256'],'exact component bytes differ: '+str(path))
    return raw
def ref(path):
    raw=read(path);return {'path':str(path),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def obj(raw):
    def pairs(rows):
        out={}
        for key,value in rows:
            need(key not in out,'duplicate JSON field');out[key]=value
        return out
    def bad(value):raise ValueError('nonfinite JSON')
    return json.loads(raw,object_pairs_hook=pairs,parse_constant=bad)

def qualify_component(root,runtime):
    root=Path(root).resolve(strict=True);runtime=Path(runtime).resolve(strict=True)
    proof=obj(read(root/PROOF,PROOF_PIN));build_raw=read(root/BUILD,BUILD_PIN);build=obj(build_raw)
    need(read(runtime/'ANDROID-BUILD-RESULT.json',BUILD_PIN)==build_raw,'runtime actual build differs from current source proof')
    need(proof['schema']=='hepta.mobi047.ubatch128.cache0.source-derivation.v1'
        and proof['passed'] is True and proof['worker_pin_pending'] is False
        and proof['source_manifest']['sha256']==BASE_MANIFEST,'reviewed complete five-leaf source derivation required')
    need(build['schema']=='hepta.mobi047.ubatch128.cache0.native-build.v1' and build['passed'] is True
        and build['params']==PARAMS and build['original_source_manifest_sha256']==BASE_MANIFEST
        and build['compiled_translation_units']==8 and build['runtime_dependencies_unchanged']==10
        and build['current106_source_unchanged'] is True and build['parent_upstream_inputs_verified']==59
        and build['phone_operations']==0 and build['model_or_accelerator_execution'] is False,
        'actual full eight-TU native build required')
    need(all(type(row.get('exit_code')) is int and row['exit_code']==0 for row in build['records']),
        'all actual compiler/linker/ELF commands must succeed')
    for row in build['records']:
        for stream in ('stdout','stderr'):
            item=row[stream];name=row['name']+'.'+stream
            need(Path(item['path']).name==name,'exact compiler log name required')
            read(runtime/'logs'/name,item)
    generated=[r for r in build['actual_compiler_inputs'] if '/generated/' in r['path']]
    need(len(generated)==1 and Path(generated[0]['path']).name=='runtime-pins.h','exact generated runtime header required')
    read(runtime/'generated/runtime-pins.h',generated[0])
    changes={row['relative']:row for row in proof['changes']}
    need(len(proof['changes'])==len(changes)==5 and set(changes)==CHANGED,'exact reviewed five leaves')
    before={};current=[]
    for rel,row in sorted(changes.items()):
        raw=read(root/rel,row['after']);back=raw.decode('utf-8')
        for splice in reversed(row['splices']):
            need(back.count(splice['after'])==1,'unique complete source inverse required')
            back=back.replace(splice['after'],splice['before'],1)
        back=back.encode('utf-8');need(len(back)==row['before']['bytes'] and hashlib.sha256(back).hexdigest()==row['before']['sha256'],'whole106 predecessor differs')
        before[rel]=back;current.append({'relative':rel,'current':ref(root/rel),'whole_inverse_equal':True})
    mappings={row['relative']:row for row in build['source_mapping']}
    need(set(mappings)=={str(SOURCE/n) for n in ('controller-runtime.cpp','mobi-worker.cpp','worker-protocol.h')},'all three compiled native overlays')
    for rel,row in mappings.items():
        read(root/rel,row['compiler_input'])
        need(row['splices']==changes[rel]['splices'] and row['whole_inverse_equal'] is True,'compiled source differs from reviewed inverse')
    native=[]
    for item in build['current106_native_inputs']:
        need(item['path'].startswith(BASE_MAC),'exact original compiler-source inventory')
        rel=item['path'][len(BASE_MAC):]
        need(rel not in [x['relative'] for x in native] and '..' not in Path(rel).parts,'unique relative native member')
        if rel in changes:
            need(len(before[rel])==item['bytes'] and hashlib.sha256(before[rel]).hexdigest()==item['sha256'],'compiled predecessor identity differs')
            read(root/rel,mappings[rel]['compiler_input'])
        else:read(root/rel,item)
        native.append({'relative':rel,'current':ref(root/rel)})
    need(len(native)==12,'complete current twelve native source/header inputs')
    java_rel='src/org/trillionnium/hepta/local/Mobi047Pins.java';java=read(root/java_rel).decode();old=before[java_rel].decode()
    need(java_file_rows(java,'modelFiles')==java_file_rows(old,'modelFiles') and len(java_file_rows(java,'modelFiles'))==43,'all43 model files remain unchanged')
    need(java_file_rows(java,'runtimeFiles')==java_file_rows(old,'runtimeFiles') and len(java_file_rows(java,'runtimeFiles'))==10,'all10 shared runtime dependencies remain unchanged')
    need(re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java)==[str(WORKER_PIN['bytes'])]
        and re.findall(r'\bWORKER_SHA256\s*=\s*"([^"]+)"',java)==[WORKER_PIN['sha256']],'current Java worker pin differs')
    deps=obj(read(root/SOURCE/'runtime-dependencies.json',RUNTIME_PIN));libraries=deps['libraries']
    need(len(libraries)==10 and len({r['name'] for r in libraries})==10 and WORKER not in {r['name'] for r in libraries},'runtime manifest covers shared ten only')
    members={r['name']:r for r in build['members']}
    need(len(build['members'])==len(members)==11 and set(members)=={r['name'] for r in libraries}|{WORKER},'complete11 compiled runtime members')
    lib=runtime/'lib'
    need({p.name for p in lib.glob('*.so')}==set(members),'runtime directory must contain only the exact11 libraries')
    for row in libraries:
        need(all(members[row['name']][k]==row[k] for k in ('bytes','sha256')),'unreviewed shared library change')
    need(all(members[WORKER][k]==WORKER_PIN[k] for k in ('bytes','sha256')),'actual new worker required')
    resolved={}
    for name,row in sorted(members.items()):
        path=lib/name;data=read(path,row)
        need(len(data)>=52 and data[:4]==b'\x7fELF' and data[5]==1 and struct.unpack_from('<H',data,16)[0]==3,
            'actual little-endian DYN ELF required')
        if name=='libm047-htp-v79.so':
            need(data[4]==1 and struct.unpack_from('<H',data,18)[0]==164 and struct.unpack_from('<I',data,36)[0]==0x79,'exact Hexagon v79 required')
        else:need(data[4]==2 and struct.unpack_from('<H',data,18)[0]==183,'actual AArch64 runtime required')
        resolved[name]={**row,'path':path,'provenance':'mobi047_ubatch128_cache0_actual_eight_tu_build',
            'build_receipt_sha256':BUILD_PIN['sha256'],'context_checkpoints':0,'phone_execution_qualified':False}
    return {'schema':'hepta.mobi047.ubatch128.cache0.current-component.v1','passed':True,
        'source':str(root),'source_derivation':ref(root/PROOF),'actual_native_build':ref(root/BUILD),
        'current_component_sources':current,'current_native_source_inventory':native,'runtime_members':resolved,
        'runtime_manifest':ref(root/SOURCE/'runtime-dependencies.json'),'model_files_unchanged':43,
        'runtime_dependencies_unchanged':10,'runner_changed_from_frozen106':True,'parameters':PARAMS,
        'historical_sdk_used_as_current':False,'complete_current_app_sdk_required_by_assembler':True,
        'phone_operations':0,'phone_memory_savings_measured':False}

def verify_mobi047_runtime(root,runtime_dir):
    return qualify_component(root,runtime_dir)['runtime_members']
