"""Qualify the exact LES worker used by 112/113/114, independently of old107.

The immutable failed compiler wrapper remains failed. Its eight compilations
and link succeeded; a separate completed verification distinguishes the55 real
compiler dependencies from three historical provenance records. This consumer
requires the full original streams and source bytes, never just a PASS flag.
"""
from pathlib import Path
import hashlib,re,struct
from verify_mobi047_ubatch128_runtime import need,read,ref,obj
from verify_mobi047_runtime import java_file_rows,verify_mobi047_dynamic
from mobi047_les_source import predecessor,contract,identity

SOURCE=Path('native/runtime-candidates/mobi047')
EVIDENCE=SOURCE/'provenance/les-w8p4h2'
TRANSFER_PIN={'bytes':73870,'sha256':'9a9211452f1e1f4fbae8f69683515d5b952a24931f87ffd0e17c9ab9bc09d89f'}
DONE_PIN={'bytes':111243,'sha256':'3d674f0154c49f543131188fe2ebd75d7b649c26035e28063fd3aecf5ec68ded'}
READY_PIN={'bytes':7702,'sha256':'b152c2ee15f4894463080aaf39407d078e96efd86e388088090806cc1286b73d'}
FAILED_PIN={'bytes':39633,'sha256':'95b7217c7b1864f0db2a2ca0d7a784931fc7f2edd479afbbb06ed775aacbbc4c'}
PARENT_PIN={'bytes':64369,'sha256':'327cc9ea6cd4ed9b409ce36fb3db83de63b7b5606b470ee12e0abebbf3721976'}
CONFIG_PIN={'bytes':3489,'sha256':'ac3646ae2174c10579ca5e9e6b8c8d366f7763c95faf406d0725007dff1f28a5'}
RUNTIME_PIN={'bytes':1464,'sha256':'928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856'}
WORKER='libhepta_mobi047_runner.so'
WORKER_PIN={'bytes':1243472,'sha256':'deda9bfde8c17fc002f9b0b4b4174dd89d66bde8e8dfee1772faa38ec8ca922b'}
JAVA='src/org/trillionnium/hepta/local/Mobi047Pins.java'
OLD_BUILD_ROOT='/Users/qianqi/hepta-razr-root1876-20261129/mobi107-memory-native-369b-r1'
NEW_BUILD_ROOT='/Users/qianqi/hepta-razr-root1876-20261129/mobi112-les-w8p4h2-native-369b-r1'
UPSTREAM='/Users/qianqi/hepta-model-runtime-20261127-model-r1/mobi047-source'
COMPILE_NAMES=['server-server-'+n for n in ('chat','task','queue','common','context')]+[
    'hepta-controller-runtime','hepta-mobi-worker','compile-existing-generation-bridge']


def load_pins(root):
    root=Path(root).resolve(strict=True)
    transfer=obj(read(root/EVIDENCE/'TRANSFER-MANIFEST.json',TRANSFER_PIN))
    need(transfer['schema']=='hepta.mobi047.les-w8p4h2.public-evidence-transfer.v1'
         and transfer['actual_compiler_input_count']==55
         and transfer['historical_noncompiler_provenance_count']==3
         and transfer['original_failed_build_preserved'] is True
         and transfer['phone_operations']==0 and transfer['private_phone_files_read'] is False
         and transfer['model_weights_read'] is False and transfer['runtime_binaries_in_source'] is False,
         'exact source-only compiler evidence transfer')
    mapping={r['original']['path']:r for r in transfer['mapping']}
    need(len(mapping)==len(transfer['mapping'])==151,'closed original evidence mapping')
    names={'TRANSFER-MANIFEST.json'}
    for row in mapping.values():
        name=row['entry'];pin=row['original']
        need(name=='evidence/'+pin['sha256'],'hash-addressed compiler evidence')
        read(root/EVIDENCE/name,pin);names.add(name)
    actual={p.relative_to(root/EVIDENCE).as_posix() for p in (root/EVIDENCE).rglob('*') if p.is_file()}
    need(actual==names and len(names)==93,'complete public compiler evidence membership')

    def original(row):
        value=mapping.get(row['path'])
        need(value is not None and value['original']==row,'original compiler evidence ref differs')
        return read(root/EVIDENCE/value['entry'],row)

    def pinned_record(pin):
        return obj(read(root/EVIDENCE/('evidence/'+pin['sha256']),pin))

    done=pinned_record(DONE_PIN);ready=pinned_record(READY_PIN)
    failed=pinned_record(FAILED_PIN);parent=pinned_record(PARENT_PIN)
    config=pinned_record(CONFIG_PIN)
    for value in (done,ready):
        need(value['passed'] is True and value['candidate_version']==112
             and value['phone_operations']==0 and value['draft_enabled'] is False
             and value['frozen111_modified'] is False and value['performance_qualified'] is False
             and value['phone_correctness_qualified'] is False and value['model_weight_transfers']==0
             and {k:value['worker'][k] for k in WORKER_PIN}==WORKER_PIN,
             'actual112 host-only native completion scope')
    need(done['schema']=='hepta.mobi112.les-w8p4h2.native-completion.v1'
         and ready['schema']=='hepta.mobi112.les-w8p4h2.native-package.v1'
         and done['original_build_report_passed'] is False
         and done['original_build_status_rewritten'] is False
         and ready['original_failed_build_preserved'] is True
         and done['verification_completed'] is True
         and done['actual_compiler_input_count']==55
         and done['all58_original_recorded_inputs_rehashed'] is True
         and done['original_compiled_translation_units']==8
         and done['original_successful_command_count']==24
         and done['new_compiler_invocations']==0
         and done['byte_identical_runtime_dependencies']==10
         and done['runtime_dependencies_recompiled']==0
         and done['changed_runtime_members']==[WORKER]
         and done['source_splices']==2 and done['source_forward_and_inverse_exact'] is True
         and done['actual_depth_getter_link_verified'] is True
         and done['abi_dt_needed_unchanged'] is True and done['A4_HTP_pool_enabled'] is False,
         'complete original native compile and independent completion')
    need(failed['passed'] is False and failed['candidate_version']==112
         and failed['error']=="ValueError('same complete non-system compiler dependency closure')"
         and failed['records']==done['original_compiler_records'],
         'immutable original failed verification prefix')
    need(ready['members']==done['members'] and ready['completed_verification']==transfer['completion']
         and done['parent_build']['sha256']==PARENT_PIN['sha256']
         and read(root/SOURCE/'provenance/memory128/ANDROID-BUILD-RESULT.json',PARENT_PIN)
             ==original(done['parent_build']), 'exact previous build and completion join')

    records={r['name']:r for r in done['original_compiler_records']}
    need(len(records)==len(done['original_compiler_records'])==24,'all24 original command records')
    for row in records.values():
        need(type(row['exit_code']) is int and row['exit_code']==0,'actual native command must succeed')
        original(row['stdout']);need(original(row['stderr'])==b'','actual compiler stderr')
    parents={r['name']:r for r in parent['records']}
    for name in COMPILE_NAMES+['link-app-uid-worker','strip-app-uid-worker']:
        expected=[a.replace(OLD_BUILD_ROOT,NEW_BUILD_ROOT) for a in parents[name]['argv']]
        need(records[name]['argv']==expected,'same reviewed native command and flags: '+name)
    need(original(records['compiler-version']['stdout']).decode()==parent['compiler_version'],
         'same original NDK version output')
    need(done['toolchain']==parent['toolchain'],'same complete compiler toolchain provenance')
    checks={r['name']:r for r in done['checks']}
    need(len(checks)==len(done['checks'])==13,'eleven actual ELF checks plus two actual symbol checks')
    for name,row in checks.items():
        need(row['exit_code']==0 and row['argv']==records[name]['argv']
             and original(row['stdout'])==original(records[name]['stdout'])
             and original(row['stderr'])==b'','same actual read-only native verification')
    symbol='llama_get_moe_lookahead_prefetch_depth'
    need(any(symbol in line and ' UND ' in line for line in original(checks['worker-dynamic-symbols']['stdout']).decode().splitlines()),
         'compiled worker requires the real prefetch-depth getter')
    need(any(symbol in line and ' UND ' not in line for line in original(checks['llama-provider-dynamic-symbols']['stdout']).decode().splitlines()),
         'exact native provider exports the getter')

    actual_inputs={r['path']:r for r in done['actual_compiler_inputs']}
    old_inputs={r['path']:r for r in parent['actual_compiler_inputs']}
    historical={r['path']:r for r in done['historical_noncompiler_provenance']}
    need(len(actual_inputs)==55 and len(old_inputs)==58 and len(historical)==3
         and all(old_inputs.get(p)==r for p,r in historical.items()),'55 compiler inputs distinct from three historical records')
    expected_paths={p.replace(OLD_BUILD_ROOT,NEW_BUILD_ROOT) for p in old_inputs if p not in historical}
    need(set(actual_inputs)==expected_paths,'complete actual compiler input set')
    for path,row in actual_inputs.items():
        raw=original(row)
        old=old_inputs[path.replace(NEW_BUILD_ROOT,OLD_BUILD_ROOT)]
        if path==NEW_BUILD_ROOT+'/source/'+str(SOURCE/'controller-runtime.cpp'):
            need(identity(predecessor(raw,str(SOURCE/'controller-runtime.cpp'),root))=={k:old[k] for k in ('bytes','sha256')},
                 'compiled LES source full inverse differs')
        else:need(identity(raw)=={k:old[k] for k in ('bytes','sha256')},'any unreviewed compiler input changed')
    for row in historical.values():original(row)
    dep_paths=transfer['groups']['compiler_dependency_files']
    need(len(dep_paths)==len(set(dep_paths))==8,'eight independent actual dependency files')
    discovered=set()
    for path in dep_paths:
        raw=original(mapping[path]['original']).decode().replace('\\\n',' ')
        body=raw.split(':',1)[1]
        # clang recorded this exact lexical spelling; the original completed
        # inventory resolved it on the build host. Retain both source records.
        historical_spelling=UPSTREAM+'/common/../src/llama-ext.h'
        canonical_spelling=UPSTREAM+'/src/llama-ext.h'
        discovered.update(canonical_spelling if x==historical_spelling else x for x in body.split())
    need(discovered==set(actual_inputs),'actual clang dependency files must cover exact55 inputs')

    current_sources=[]
    for path,row in actual_inputs.items():
        prefix=NEW_BUILD_ROOT+'/source/'
        if path.startswith(prefix):
            rel=path[len(prefix):];need(rel.startswith('native/') and '..' not in Path(rel).parts,'current native relative path')
            need(read(root/rel,row)==original(row),'actual compiled source differs from current application')
            current_sources.append(dict(relative=rel,current=ref(root/rel)))
    need(len(current_sources)==12,'complete twelve current native source/header inputs')
    lineage=[]
    for row in contract(root)['members']:
        raw=read(root/row['path']);old=predecessor(raw,row['path'],root)
        lineage.append(dict(relative=row['path'],current=identity(raw),predecessor=identity(old),whole_inverse_equal=True))
    java=read(root/JAVA).decode();old_java=predecessor(java.encode(),JAVA,root).decode()
    models=java_file_rows(java,'modelFiles');libraries=java_file_rows(java,'runtimeFiles')
    need(len(models)==43 and models==java_file_rows(old_java,'modelFiles')
         and len(libraries)==10 and libraries==java_file_rows(old_java,'runtimeFiles'),
         'all43 model pins and ten shared runtime pins unchanged')
    need(re.findall(r'\bWORKER_BYTES\s*=\s*(\d+)L',java)==[str(WORKER_PIN['bytes'])]
         and re.findall(r'\bWORKER_SHA256\s*=\s*"([^"]+)"',java)==[WORKER_PIN['sha256']],
         'current Java must bind the actual LES worker')
    dependencies=obj(read(root/SOURCE/'runtime-dependencies.json',RUNTIME_PIN))['libraries']
    need(len(dependencies)==10 and {r['name']:{k:r[k] for k in ('name','bytes','sha256')} for r in dependencies}==libraries,
         'complete manifest and Java runtime identity join')
    members={r['name']:r for r in done['members']}
    need(len(members)==len(done['members'])==11 and set(members)==set(libraries)|{WORKER},'closed eleven-member native package')
    for name,row in members.items():
        wanted=WORKER_PIN if name==WORKER else libraries[name]
        need(all(row[k]==wanted[k] for k in ('bytes','sha256')),'actual runtime byte identity: '+name)
    need(config['runtime_consumes_this_json'] is False
         and config['retained_default_and_gates']['actual_context_depth_must_equal']==4
         and config['unchanged_params']['n_ctx_checkpoints']==0
         and config['unchanged_params']['speculative_types']==[]
         and config['unchanged_params']['draft_model_path']=='','reviewed fixed LES configuration and no draft')
    return dict(schema='hepta.mobi047.les-w8p4h2.current-source.v1',passed=True,
        current_component_sources=lineage,current_native_source_inventory=current_sources,
        actual_native_completion=ref(root/EVIDENCE/('evidence/'+DONE_PIN['sha256'])),
        native_package_ready=ref(root/EVIDENCE/('evidence/'+READY_PIN['sha256'])),
        original_failed_build=ref(root/EVIDENCE/('evidence/'+FAILED_PIN['sha256'])),
        source_evidence_transfer=ref(root/EVIDENCE/'TRANSFER-MANIFEST.json'),
        original_compile_commands=24,actual_compiler_inputs=55,historical_provenance_inputs=3,
        original_failed_status_preserved=True,model_files_unchanged=43,runtime_dependencies_unchanged=10,
        runtime_members=members,explicit_moe_environment=config['explicit_moe_environment'],
        unchanged_parameters=config['unchanged_params'],phone_operations=0,
        phone_performance_qualified=False,phone_memory_savings_measured=False,
        current_application_sdk_required=True,new_native_compilation_claimed=False)


def qualify_component(root,runtime):
    root=Path(root).resolve(strict=True);runtime=Path(runtime).resolve(strict=True)
    proof=load_pins(root)
    read(runtime/'VERIFICATION-RESULT.json',DONE_PIN)
    read(runtime/'provenance/FAILED-BUILD-RESULT.json',FAILED_PIN)
    need(read(runtime/'runtime-dependencies.json',RUNTIME_PIN)==read(root/SOURCE/'runtime-dependencies.json',RUNTIME_PIN),
         'runtime manifest must match current source')
    members=proof['runtime_members'];lib=runtime/'lib'
    need({p.name for p in lib.glob('*.so')}==set(members),'only exact eleven runtime libraries')
    resolved={}
    for name,row in sorted(members.items()):
        path=lib/name;raw=read(path,row)
        need(len(raw)>=64 and raw[:4]==b'\x7fELF' and raw[5]==1 and struct.unpack_from('<H',raw,16)[0]==3,
             'little-endian DYN ELF required')
        if name=='libm047-htp-v79.so':
            need(raw[4]==1 and struct.unpack_from('<H',raw,18)[0]==164 and struct.unpack_from('<I',raw,36)[0]==0x79,
                 'exact Hexagon v79 ELF required')
        else:need(raw[4]==2 and struct.unpack_from('<H',raw,18)[0]==183,'AArch64 runtime required')
        resolved[name]={k:row[k] for k in ('name','bytes','sha256','needed')}
        resolved[name].update(path=path,provenance='mobi047_les_w8p4h2_actual112_completed_eight_tu_build',
            build_receipt_sha256=DONE_PIN['sha256'],context_checkpoints=0,phone_execution_qualified=False)
    return dict(proof,schema='hepta.mobi047.les-w8p4h2.current-component.v1',runtime_members=resolved)


def verify_mobi047_runtime(root,runtime_dir):
    return qualify_component(root,runtime_dir)['runtime_members']
