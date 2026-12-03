"""Actual112 LES runtime qualification joined to the immutable119 production inputs.

The public compiler-evidence tree stays external to the 900-member application
input set. A fresh isolated Python process executes its original pinned verifier.
No historical107 success, Android execution, performance or phone proof is made.
"""
from pathlib import Path
import hashlib,importlib.util,json,os,subprocess,sys

R=Path('/home/qq/hepta-razr-root1876-20261129')
PUBLIC=R/'public114-source-369b-r2/source'
MANIFEST=Path('/home/qq/hepta-candidate119-c-entry-e57dd0181fd1-20261203-r1/COMPILER-SOURCE-MANIFEST.json')
MANIFEST_PIN={'bytes':948122,'sha256':'109fdfcb75e3ba6a8e8079988d47547fcc52e9c3082a73ee3a53ef6aaf15dbcf'}
EVIDENCE=PUBLIC/'native/runtime-candidates/mobi047/provenance/les-w8p4h2'
PINS={
 'tools/verify_mobi047_les_runtime.py':{'bytes':15202,'sha256':'79b63bdee9545d413c546f5eddc7cc4046d7a9aa5a75d365a772b00dbbac34eb'},
 'tools/mobi047_les_source.py':{'bytes':1700,'sha256':'fcc4d8656f9171ae1b19cf46292cc6a867610e83f3d4b3d508c6e1744585a43e'},
 'native/runtime-candidates/mobi047/les-w8p4h2-source.json':{'bytes':4425,'sha256':'94f422a1d44c082856a0c9fbd7be988f7cc5dbd0620d85d5f503494d21945c14'},
 'native/runtime-candidates/mobi047/provenance/les-w8p4h2/TRANSFER-MANIFEST.json':{'bytes':73870,'sha256':'9a9211452f1e1f4fbae8f69683515d5b952a24931f87ffd0e17c9ab9bc09d89f'},
 'tools/verify_mobi047_ubatch128_runtime.py':{'bytes':9085,'sha256':'ccc6da48b609274f0c22144d509387411fccff837b4f7f6ec62f0bb773648d6b'},
 'tools/verify_mobi047_runtime.py':{'bytes':24907,'sha256':'d0c375c615450562097c24f51c563abd231146eb21b9c3c0f21e5b914895a3bd'},
 'tools/verify_mobi047_prefill512_runtime.py':{'bytes':12307,'sha256':'e9c7b6ec423ba20339fb9132e89936ad6fce4ecdd01841a796850b63b00a3912'},
}
CODE="""from pathlib import Path
import json,sys
root=Path(sys.argv[1]);runtime=Path(sys.argv[2])
sys.path.insert(0,str(root/'tools'))
from verify_mobi047_les_runtime import qualify_component
value=qualify_component(root,runtime)
print(json.dumps(value,sort_keys=True,separators=(',',':'),default=str))
"""

def need(ok,why):
    if not ok:raise ValueError('current114 actual LES component: '+why)
def identity(b):return {'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def read(path,wanted=None):
    path=Path(path)
    need(path.is_absolute() and path.resolve(strict=True)==path and path.is_file()
         and not path.is_symlink() and path.stat().st_nlink==1,'canonical single-link regular input')
    before=path.stat();raw=path.read_bytes();after=path.stat()
    stamp=lambda s:(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    need(stamp(before)==stamp(after) and len(raw)==before.st_size,'input changed during full read')
    if wanted is not None:need(identity(raw)=={k:wanted[k] for k in ('bytes','sha256')},'whole pinned input: '+str(path))
    return raw
def ref(p):return dict(path=str(p),**identity(read(p)))

def source_inputs():
    rows=[ref(Path(__file__).resolve()),dict(path=str(MANIFEST),**MANIFEST_PIN)]
    read(MANIFEST,MANIFEST_PIN)
    for name,wanted in PINS.items():
        read(PUBLIC/name,wanted);rows.append(dict(path=str(PUBLIC/name),**wanted))
    transfer=json.loads(read(EVIDENCE/'TRANSFER-MANIFEST.json',
        PINS['native/runtime-candidates/mobi047/provenance/les-w8p4h2/TRANSFER-MANIFEST.json']))
    need(len(transfer['mapping'])==151,'closed original public evidence mappings')
    unique={}
    for item in transfer['mapping']:
        need(item['entry']=='evidence/'+item['original']['sha256'],'exact hash-addressed evidence')
        path=EVIDENCE/item['entry'];read(path,item['original'])
        row=dict(path=str(path),bytes=item['original']['bytes'],sha256=item['original']['sha256'])
        if str(path) in unique:need(unique[str(path)]==row,'duplicate evidence content identity differs')
        unique[str(path)]=row
    need(len(unique)==92,'complete92 distinct original compiler/provenance contents')
    rows+=list(unique.values())
    need(len({r['path'] for r in rows})==len(rows),'unique component qualification input paths')
    return rows

def application(root):
    root=Path(root).resolve(strict=True)
    manifest=json.loads(read(MANIFEST,MANIFEST_PIN))
    need(manifest['schema']=='hepta.candidate119.complete-compiler-source-manifest.v1' and manifest['candidate_version_code']==119
         and len(manifest['production_inputs'])==900
         and manifest['tree_sha256']=='da779fc9fb4765017f310957e8cbb6e468fb8c1125efcc1d3ac14a3006d5da9c',
         'actual119 production source freeze; HOST-only files may differ')
    files={r['path']:r for r in manifest['files']};production=manifest['production_inputs']
    need(len(production)==900 and len({r['path'] for r in production})==900,'closed900 input set')
    for row in production:
        raw=read(root/row['path'],files[row['path']])
        need(identity(raw)['sha256']==row['sha256'],'production to full manifest join')
    path=root/'tools/build_identity.py'
    spec=importlib.util.spec_from_file_location('host114_complete_application_identity',path)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    actual=module.source_inputs(root)
    need({r['path']:r['sha256'] for r in actual}=={r['path']:r['sha256'] for r in production}
         and len(actual)==900,'actual compiler input membership including no extra native provenance')
    return dict(schema='hepta.actual119.native-qualification-application-join.v1',
        source_root=str(root),source_manifest=ref(MANIFEST),production_inputs_count=900,
        complete_actual_production_bytes_equal=True,compiler_input_membership_equal=True,
        new_application_compilation_claimed=False,phone_operations=0)

def qualify_component(root,runtime,audit_directory,label):
    root=Path(root).resolve(strict=True);runtime=Path(runtime).resolve(strict=True)
    audit_directory=Path(audit_directory).resolve(strict=True)
    need(label in ('component-before','component-after'),'two explicitly recorded read-only checks')
    before=source_inputs();binding=application(root)
    argv=['/usr/bin/python3','-I','-B','-c',CODE,str(PUBLIC),str(runtime)]
    env=dict(os.environ)
    for key in ('PYTHONPATH','PYTHONHOME','LD_PRELOAD','LD_LIBRARY_PATH'):env.pop(key,None)
    process=subprocess.run(argv,cwd=audit_directory,env=env,capture_output=True,timeout=240)
    for kind,raw in [('stdout',process.stdout),('stderr',process.stderr)]:
        path=audit_directory/(label+'.'+kind)
        with path.open('xb') as stream:stream.write(raw)
    execution=dict(argv=argv,returncode=process.returncode,
        stdout=ref(audit_directory/(label+'.stdout')),stderr=ref(audit_directory/(label+'.stderr')),
        verification_is_read_only=True,phone_operations=0)
    with (audit_directory/(label+'.json')).open('xb') as stream:
        stream.write((json.dumps(execution,sort_keys=True,indent=2)+'\n').encode())
    need(process.returncode==0 and process.stderr==b'','actual complete LES verifier must return0')
    value=json.loads(process.stdout)
    need(value['schema']=='hepta.mobi047.les-w8p4h2.current-component.v1'
         and value['passed'] is True and value['phone_operations']==0
         and value['actual_compiler_inputs']==55 and value['historical_provenance_inputs']==3
         and value['original_compile_commands']==24 and value['original_failed_status_preserved'] is True
         and value['model_files_unchanged']==43 and value['runtime_dependencies_unchanged']==10
         and len(value['runtime_members'])==11,'exact current component result')
    joins={}
    for row in value['current_native_source_inventory']:
        relative=row['relative'];actual=read(root/relative,row['current'])
        need(actual==read(PUBLIC/relative,row['current']),'current native application bytes equal actual compiled inputs')
        joins[relative]=dict(relative=relative,actual_current_application=ref(root/relative),
            actual_native_compiler_source=row['current'],whole_bytes_equal=True)
    need(len(joins)==12,'complete12 current native sources/headers')
    for row in value['current_component_sources']:
        relative=row['relative'];read(root/relative,row['current'])
        need(read(root/relative)==read(PUBLIC/relative),'complete LES Java/model/contract source join')
    need(len(value['current_component_sources'])==5,'closed five-member LES lineage')
    need(source_inputs()==before and application(root)==binding,'actual source identity changed during verifier')
    return dict(value,current116_application_binding=binding,
        current116_native_source_joins=[joins[k] for k in sorted(joins)],
        qualification_input_refs=before,
        old107_component_reinterpreted=False,phone_correctness_qualified=False,
        android_execution_qualified=False,current_application_sdk_still_required=True)
