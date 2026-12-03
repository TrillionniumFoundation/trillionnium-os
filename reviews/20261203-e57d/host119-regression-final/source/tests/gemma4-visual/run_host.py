#!/usr/bin/env python3
"""Run the closed Gemma4 visual extension with this invocation's current parent classes.
The actual pinned GGUF vocabulary/common_chat is executed on the host. Model weights,
Android/OpenCL inference, full asset import, and phone inputs are not executed here.
"""
import argparse,hashlib,importlib.util,json,os,re,stat,subprocess,sys,time,traceback
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import host_external_inputs as _host_inputs

PARENTS={'contract':'vlm-result-contract','ui':'xiaomi-vl-automatic',
         'settings':'local-model-settings-visual','import':'mobi047-bundle-import'}
BASE='d915bd21fc33b83a1dd41a60a68f04f7681f7802'
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
HELPER_SHA='bbc31e226dd8dc385596744149305bed5f204686112bd8f17f5aa244696f7b6f'
DATA_SHA='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b'
# The already verified projector cache has exactly two links; it is read only.
SHARED_PROJECTOR=('/home/alex/hepta-razr-gemma4-v79-20261128-model-r1/offline-e2b-r3/assets/gemma-4-E2B-it-mmproj.gguf',986833664,'021059cce659fe7f9170d5599761d7bbaf644b798dab9503aca30dc43e6beb14')
def need(ok,why):
    if not ok:raise ValueError(why)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def fingerprint(path):
    logical=Path(path);p=_host_inputs.physical(logical);need(p.is_absolute() and p.resolve()==p,'absolute non-symlink file: '+str(p))
    with p.open('rb') as f:
        a=os.fstat(f.fileno());shared=str(p)==SHARED_PROJECTOR[0] and a.st_size==SHARED_PROJECTOR[1] and a.st_nlink==2
        need(stat.S_ISREG(a.st_mode) and (a.st_nlink==1 or shared),'single-link source or exact read-only cached projector: '+str(p))
        h=hashlib.sha256();n=0
        for chunk in iter(lambda:f.read(4*1024*1024),b''):h.update(chunk);n+=len(chunk)
        b=os.fstat(f.fileno())
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns,a.st_nlink)==
         (b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns,b.st_nlink) and n==a.st_size,'file changed during hash: '+str(p))
    if shared:need(h.hexdigest()==SHARED_PROJECTOR[2],'complete cached projector digest')
    return dict(path=str(logical),bytes=n,sha256=h.hexdigest())
def module(path,name):
    s=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def current089_qualification(root):
    import importlib.util
    from pathlib import Path
    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]
    pins=((8378, 'e510cba03beddd5d2618cd5c87dac26e842739e19ba251dc5eedfde2f3b3bdac'),
          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))
    for path,pin in zip(paths,pins):
        raw=path.read_bytes()
        if (len(raw),hashlib.sha256(raw).hexdigest())!=pin:
            raise RuntimeError('exact089 qualification author and data required')
    spec=importlib.util.spec_from_file_location('current089_complete_source_qualification',paths[0])
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    return module

def current_import_parent_proof(original,generated,derivation):
    """Preserve the entire original31 fixture; exactly eleven identity checks are added."""
    before=b'check(LocalModelImportAsset.all().size()==7,"five models plus two projectors only");'
    after=b'check(LocalModelImportAsset.all().size()==11,"all ten prior import files plus fixed FraQTL v2 model");\n        String[] expectedImportIds={\n            ModelProfile.LFM3.id+"/model",ModelProfile.LFM25_8B_A1B.id+"/model",\n            ModelProfile.GUI_OWL_4B.id+"/model",ModelProfile.GUI_OWL_4B.id+"/projector",\n            ModelProfile.LFM3_VL_2B.id+"/model",ModelProfile.LFM3_VL_2B.id+"/projector",\n            ModelProfile.QWEN35_4B.id+"/model",ModelProfile.QWEN35_4B_FRAQTL_V2.id+"/model",\n            "mobi047-35b-a3b/bundle",ModelProfile.GEMMA4_E2B_VL.id+"/model",\n            ModelProfile.GEMMA4_E2B_VL.id+"/projector"};\n        for(int importIndex=0;importIndex<expectedImportIds.length;importIndex++)\n            check(expectedImportIds[importIndex].equals(LocalModelImportAsset.all().get(importIndex).id),\n                    "complete fixed import identity/order at "+importIndex);'
    need(type(original)is bytes and type(generated)is bytes
         and sha(original)=="76cc742dee7e4753dffe71d793e799c782558b918b4c5e24e77abf1439ecc5b9"
         and sha(generated)=="0d7f65188c527132fa2884d901961f2cc240ddb3258818afe629b5dabc5c82fd",
         "complete original and actual compiled import test identities")
    need(original.count(before)==1 and generated.count(after)==1
         and generated.replace(after,before,1)==original
         and original.replace(before,after,1)==generated,
         "whole original31 import fixture inverse and current roundtrip")
    expected=dict(original_sha256=sha(original),generated_sha256=sha(generated),
        only_registry_count_and_description_updated=False,
        complete_current_registry_identity_and_order_added=True,complete_inverse_verified=True)
    need(derivation==expected,"actual full registry derivation with no discarded assertion")
    return dict(original_source_bytes=len(original),original_source_sha256=sha(original),
        compiled_current_bytes=len(generated),compiled_current_sha256=sha(generated),
        original_cases=31,original_assertions=171,additional_exact_import_identity_assertions=11,
        current_cases=31,current_assertions=182,whole_original_fixture_inverse_verified=True,
        whole_current_roundtrip_verified=True,all_original_assertions_retained=True,
        current_registry_identity_and_order_verified=True,production_changes=0)

def current_menu_proof(old_method,current_method):
    """Keep all ten installed085 labels and prove the exact current twelve-entry mapping."""
    def array(method,kind,name):
        matches=re.findall(r'final '+re.escape(kind)+r'\[\] '+re.escape(name)+r'=\{(.*?)\};',method,re.S)
        need(len(matches)==1,'one complete literal '+name+' array')
        return matches[0]
    old_labels=json.loads('['+array(old_method,'String','labels')+']')
    new_labels=json.loads('['+array(current_method,'String','labels')+']')
    gemma='Gemma 4 E2B · 图像工具（携程只读机票，实验）\n语言 NPU + 图像 GPU · 可用内存门槛 6 GiB'
    fraqtl='Qwen3.5 4B fraQtl v2 · Hexagon NPU（实验）\n独立量化文件 · 可用内存门槛 5 GiB'
    need(len(old_labels)==10 and new_labels==old_labels+[gemma,fraqtl],
         'original ten menu choices exact prefix plus the two exact current labels')
    profiles=[x.strip()for x in array(current_method,'ModelProfile','profiles').split(',')]
    expected_profiles=['ModelProfile.'+p for p in ('LFM3','LFM3','LFM25_8B_A1B','LFM25_8B_A1B',
        'GUI_OWL_4B','LFM3_VL_2B','QWEN35_4B','QWEN35_4B','LFM3_VL_2B',
        'MOBI047_35B','GEMMA4_E2B_VL','QWEN35_4B_FRAQTL_V2')]
    computes=json.loads('['+array(current_method,'String','computes')+']')
    observation=json.loads('['+array(current_method,'boolean','observationOnly')+']')
    need(profiles==expected_profiles and computes==['npu','gpu','npu','gpu','npu','npu','npu','gpu','npu','npu','npu','npu']
         and observation==[False,False,False,False,False,True,False,False,False,False,False,False],
         'complete twelve model identities, compute backends, and observation modes in exact order')
    return dict(original_menu_count=10,current_menu_count=12,original_labels=old_labels,current_labels=new_labels,
        current_profile_constants=profiles,current_computes=computes,current_observation_only=observation,
        gemma_index=10,fraqtl_index=11,all_original_labels_and_order_retained=True,
        old_method_bytes=len(old_method.encode()),old_method_sha256=sha(old_method.encode()),
        current_method_bytes=len(current_method.encode()),current_method_sha256=sha(current_method.encode()),
        production_changes=0)

def current111_ui_compile_membership(value,root,output,legacy):
    """Check all182 actual members; qualify only a proof copy through the old181 gate."""
    relative='src/org/trillionnium/hepta/background/RetainedPreparationPresentationOrigin.java'
    added=str(Path(root)/relative)
    expected=dict(bytes=14405,sha256='7924f89d6165f765403684c39d76c93dd493db606e038f3630ddf94fb1c9cabf')
    rows=value['compile_inputs_before']
    need(rows==value['compile_inputs_after'] and len(rows)==182,
         'all182 actual current111 compiler inputs are unchanged')
    paths=[r['path']for r in rows]
    need(len(set(paths))==182 and paths.count(added)==1,'exact unique new111 origin member')
    member=next(r for r in rows if r['path']==added)
    need({k:member[k]for k in ('bytes','sha256')}==expected
         and {k:fingerprint(added)[k]for k in ('bytes','sha256')}==expected,
         'full byte-exact current111 typed origin source')
    compilers=[r for r in value['commands']if r['name']=='compile']
    need(len(compilers)==1 and compilers[0]['exit_code']==0,
         'one successful actual current111 compiler')
    argv=compilers[0]['argv'];compiled=[x for x in argv if x.endswith('.java')]
    need(len(compiled)==182 and len(set(compiled))==182 and set(compiled)==set(paths)
         and argv.count(added)==1,'actual compiler argv consumes the complete182 members exactly once')
    # This detached projection is never a reported actual compiler result and
    # never supplies Java source. The original parent receipt stays unchanged.
    projected=json.loads(json.dumps(value))
    for key in ('compile_inputs_before','compile_inputs_after'):
        projected[key]=[r for r in projected[key]if r['path']!=added]
    projected_compile=next(r for r in projected['commands']if r['name']=='compile')
    projected_compile['argv'].remove(added)
    proof=legacy.compile_membership(projected,root,output)
    need(proof['original_count']==176 and proof['current_count']==181
         and proof['all_original_members_retained']is True
         and proof['complete_current_compiler_membership_verified']is True,
         'unchanged legacy181 contract retains all176 original compiler members')
    return dict(schema='hepta.current111.ui-complete-membership.v1',
        actual_compiled_count=182,prior_compiler_members=181,original_compiler_members=176,
        sole_new111_member=dict(path=relative,**expected),removed=[],
        complete_actual_compiler_membership_verified=True,all_original_members_retained=True,
        historical_membership_projection=proof,projection_is_proof_copy_only=True,
        original_parent_receipt_modified=False,historical_source_compiled=False,production_changes=0)

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    for name in ('source','output','java-home','json-jar'):ap.add_argument('--'+name,type=Path,required=True)
    ap.add_argument('--parents-json',type=Path,help='Explicit full refs for isolated focused work; canonical acceptance forbids this option.')
    a=ap.parse_args();W=a.source.resolve();O=a.output.absolute();J=a.java_home.resolve();jar=a.json_jar.resolve()
    need(os.getuid()!=0 and not O.exists() and W not in O.parents,'fresh output outside current source on non-root host')
    O.mkdir(parents=True);taken={};parent_dirs={};parent_class_pins={}
    report=dict(schema='hepta.gemma4-visual.host.v1',all_pass=False,source_root=str(W),
                commands=[],phone_operations=0,android_runtime=False,native_inference=False,
                model_weights_loaded=False,full_model_import_executed=False,business_completion_verified=False,
                positive_asset_loading_and_android_io_are_explicit_host_ports=True,
                canonical_parent_outputs=a.parents_json is None)
    def remember(p):
        r=fingerprint(p);k=r['path']
        if k in taken:need(taken[k]==r,'input changed since first read: '+k)
        taken[k]=r;return r
    def read(p):
        p=Path(p);r=remember(p);b=_host_inputs.read(p)
        need(len(b)==r['bytes'] and sha(b)==r['sha256'],'read differs from full hash: '+str(p));return b
    def exact(r,contents=True):
        need(type(r)is dict and set(('path','bytes','sha256'))<=set(r),'full input reference required')
        actual=remember(r['path']);need(actual=={k:r[k]for k in ('path','bytes','sha256')},'full input differs: '+r['path'])
        return read(r['path']) if contents else actual
    def put(p,b):
        p.parent.mkdir(parents=True,exist_ok=True)
        with p.open('xb')as f:f.write(b)
        return p
    def write_json(p,v):return put(p,(json.dumps(v,ensure_ascii=False,indent=2)+'\n').encode())
    env=os.environ.copy()
    for k in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE','LD_PRELOAD','LD_LIBRARY_PATH'):env.pop(k,None)
    env.update(PATH=str(J/'bin')+':/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')
    def run(name,argv,timeout=180):
        argv=list(map(str,argv));start=time.monotonic()
        with (O/(name+'.stdout')).open('xb')as so,(O/(name+'.stderr')).open('xb')as se:
            done=subprocess.run(argv,cwd=O,env=env,stdout=so,stderr=se,timeout=timeout)
        item=dict(name=name,argv=argv,exit_code=done.returncode,elapsed_seconds=time.monotonic()-start,
                  stdout=fingerprint(O/(name+'.stdout')),stderr=fingerprint(O/(name+'.stderr')))
        report['commands'].append(item)
        need(done.returncode==0,name+' failed: '+(O/(name+'.stderr')).read_text(errors='replace')[-6000:])
    def parent_logs(v,PO,key):
        stages=v[key];need(stages and all(type(x['exit_code'])is int and x['exit_code']==0 for x in stages),'actual parent stages required')
        for x in stages:
            for k in ('stdout','stderr'):
                r=x.get(k)
                if r is None:remember(PO/(x['name']+'.'+k))
                else:exact(r,False)
        c=[x for x in stages if x['name']=='compile'];need(len(c)==1,'one actual parent compiler stage')
        argv=c[0]['argv'];need(argv[0]==str(J/'bin/javac') and argv.count('-d')==1,'same actual Java compiler')
        C=Path(argv[argv.index('-d')+1]);need(C==PO/'classes' and C.is_dir(),'exact parent class directory')
        compiled=[Path(p)for p in argv if p.endswith('.java')]
        need(compiled and len(compiled)==len(set(compiled)),'complete unique actual Java compiler inputs')
        for p in compiled:
            need(p.is_relative_to(W) or p.is_relative_to(PO),'current source or this parent generated port only: '+str(p));remember(p)
        return C,[fingerprint(p)for p in compiled]
    def exact_current_rows(rows):
        for r in rows:exact(r,False)
    try:
        remember(Path(__file__).resolve());remember(J/'bin/javac');remember(J/'bin/java')
        for relocation_source in _host_inputs.source_refs():remember(relocation_source['path'])
        need(remember(jar)['sha256']==JSON_SHA,'exact original JSON jar')
        depfile=W/'tests/gemma4-visual/HOST-DEPENDENCIES.json';deps=json.loads(read(depfile))
        need(deps['schema']=='hepta.gemma4visual086.fixed-host-dependencies.v1' and deps['host_vocabulary_only']is True and deps['phone_operations']==0,'fixed host dependencies')
        need(deps.get('dependency_origin')=='fresh_fixed_source_current_host_build' and deps['historical_replay']['status']=='BLOCKED_MISSING_ORIGINAL_CMAKE_LOGS' and deps['historical_replay']['original_log_bytes_recreated']is False,'explicit new dependency identity; original logs remain missing')
        report['current_dependency_origin']=deps['dependency_origin'];report['historical_dependency_replay_status']=deps['historical_replay']['status']
        hp=W/'tests/source086-qualification/predecessor.py';dp=hp.with_name('source-splices.json')
        need(remember(hp)['sha256']==HELPER_SHA and remember(dp)['sha256']==DATA_SHA,'exact full source inverse author')
        helper=module(hp,'gemma086_actual_source_predecessor');data=json.loads(read(dp))
        need(data['base_head']==BASE and len(data['groups'])==14,'complete 14 reviewed source successors')
        up=W/'tests/source087-qualification/ui_sources.py';ud=up.with_name('ui-source-splices.json')
        ui_author=remember(up);ui_data=remember(ud)
        need((ui_author['bytes'],ui_author['sha256'])==(1710,'ae66b5ad5fb489f41e60e698836f003bb743c1e49daf2151da4ed9355373bade') and
             (ui_data['bytes'],ui_data['sha256'])==(1073,'e5ead7c7344619c25bf53f33be617899e6d6df23d84d824add08ecc26593c853'),
             'exact complete current087 UI inverse author and data')
        ui_helper=module(up,'gemma087_actual_UI_predecessor')
        current089=current089_qualification(W)
        for p in current089.source_inputs(W):remember(p)
        current111_path=W/'tools/current111_controller_qualification.py'
        need(remember(current111_path)['sha256']=='f3e98565355e7159bb35e6d2d682b3525ba356c0d2491a73d1c8b703608975e1','exact actual111 controller prefix author')
        prefix111=module(current111_path,'actual111_gemma_controller_prefix')
        provenance114=__import__('runpy').run_path(str(W/'tools/current114_provenance.py'))
        for p in provenance114['sources']():remember(p)
        proofs114={}
        proofs={};ui_proofs={};proofs089={};proofs111={}
        for name,g in data['groups'].items():
            raw=read(W/g['path']);qualified=raw
            qualified,repair116=provenance114['candidate118_predecessor'](raw,g['path'],optional=True)
            if repair116 is not None:report.setdefault('actual118_repair_qualifications',{})[name]=repair116
            if name=='LocalTaskController':
                controller111,proofs114[name]=provenance114['production'](raw,'src/org/trillionnium/hepta/local/LocalTaskController.java')
                qualified,proofs111[name]=prefix111.predecessor(controller111)
            if name in ('MainActivity','ModelProfile','BackgroundAutoTargetPreferences','LocalModelImportAsset','RuntimeConfigTransaction'):
                qualified,proofs089[name]=current089.predecessor(qualified,g['path'])
            if name=='MainActivity':
                qualified,ui_proof=ui_helper.predecessor(qualified)
                need(ui_proof['source_path']==g['path'] and ui_proof['proof_copy_only'] and
                     ui_proof['whole_source_inverse_verified'] and ui_proof['whole_round_trip_verified'] and
                     ui_proof['historical_MainActivity_compiled']is False,'complete UI087 qualification copy only')
                ui_proofs[name]=dict(source=fingerprint(W/g['path']),qualifier_sources=[ui_author,ui_data],proof=ui_proof)
            old,proof=helper.predecessor(qualified,name)
            need(proof['proof_copy_only'] and proof['current_source_execution_required'],'historical proof only')
            proofs[name]=dict(source=fingerprint(W/g['path']),proof=proof)
        need(set(ui_proofs)=={'MainActivity'},'one complete current087 UI prefix')
        report['actual111_controller_qualifications']=proofs111
        report['actual114_controller_qualifications']=proofs114
        report['source089_qualifications']=proofs089
        report['source087_ui_qualifications']=ui_proofs
        report['whole_source_qualifications']=proofs
        defaults={k:O.parent/v/'RESULT.json'for k,v in PARENTS.items()}
        if a.parents_json:
            supplied=json.loads(read(a.parents_json.resolve()))
            need(set(supplied)==set(PARENTS),'exact four focused parent references')
            paths={k:Path(supplied[k]['path'])for k in PARENTS}
        else:
            paths=defaults;supplied={k:fingerprint(p)for k,p in paths.items()}
        parents={}
        for k,p in paths.items():
            need(p.is_absolute() and p.name=='RESULT.json','exact parent result path')
            v=json.loads(exact(supplied[k]));need(v.get('all_pass')is True,'actual parent passed: '+k)
            PO=p.parent
            if k=='contract':
                need(v['schema']=='hepta.vlm.result-contract.host-gate.v1' and v['inputs_unchanged'] and
                     v['case_count']==318 and v['native_receipt_field_count']==88 and v['contract_receipt_field_count']==88 and
                     v['lfm3vl_profile_assertions']==52 and v['lfm3vl_template_cases']==5 and len(v['commands'])==4,'complete original 318+52+5')
                exact_current_rows(v['input_pins'].values());key='commands'
            elif k=='ui':
                need(v['schema']=='hepta.xiaomi-vl-automatic.host.v1' and len(v['commands'])==3 and
                     v['compile_inputs_before']==v['compile_inputs_after'] and len(v['compile_inputs_before'])==(183 if 'actual_sdk_114' in v else 182),'actual current full UI fixture')
                ui090_path=W/'tests/source089-qualification/ui_current090.py'
                ui090_pin=remember(ui090_path)
                need((ui090_pin['bytes'],ui090_pin['sha256'])==(20842, '2b9995500fa67a49666b5e73767228a0c190911790ea3ab255d4b06e62afc1df'),'complete actual114 UI/SDK membership author')
                ui090=module(ui090_path,'gemma_actual090_ui_membership')
                current114='actual_sdk_114' in v
                for member in ui090.source_inputs(W,actual114=current114):remember(member)
                if current114:
                    membership=ui090.compile_membership(v,W,PO)
                    need(membership['schema']=='hepta.current119.ui-compiler-membership.v1'
                         and membership['current_count']==183,'complete actual116 compiler and SDK proof')
                    for row in membership['actual_sdk_114']['inputs'].values():exact(row,False)
                    report['current114_ui_compile_membership']=membership
                    report['current090_ui_compile_membership']=membership
                else:
                    report['current111_ui_compile_membership']=current111_ui_compile_membership(v,W,PO,ui090)
                    report['current090_ui_compile_membership']=report['current111_ui_compile_membership']['historical_membership_projection']
                need(len([r for r in v['compile_inputs_before']if r['path']!=str(W/ui090.ENTRY)
                          and r['path'] not in {str(W/rel) for rel in ui090.CURRENT108_RETAINED}
                          and r['path'] not in ({str(W/rel) for rel in ui090.CURRENT114_RETAINED} if current114
                              else {str(W/'src/org/trillionnium/hepta/background/RetainedPreparationPresentationOrigin.java')})])==176,
                     'retain every original176 compiler member, r4 Entry, four exact108 dependencies and all exact current retained origins')
                exact_current_rows(v['compile_inputs_before']);exact_current_rows(v['fixed_sources'])
                for added in (W/'src/org/trillionnium/hepta/local/UiActivityObservers.java',
                              W/'src/org/trillionnium/hepta/background/ProfileTargetForeground.java',
                              PO/'generated/android/widget/TextView.java'):
                    need(sum(row['path']==str(added) for row in v['compile_inputs_before'])==1 and
                         v['commands'][0]['argv'].count(str(added))==1,'complete current UI dependency exactly once')
                guard=v['stage_A_guard'];exact(guard['source'],False)
                need(guard['source']['path']==str(W/'src/org/trillionnium/hepta/local/LocalTaskController.java') and
                     guard['method_body_verbatim'] and guard['same_selection_created_by_actual_UI'],'complete current UI selection guard')
                for name,count in [('original-transitions',18),('xiaomi-visual',14)]:
                    c=v[name];need(c['all_pass'] and len(c['cases'])==count and all(x['passed']for x in c['cases']),'all original UI cases')
                need(v['original-transitions']['assertions']+v['xiaomi-visual']['assertions']==376,'original UI assertions')
                key='commands'
            elif k=='settings':
                need(v['schema']=='hepta.local-model-settings-visual-host-gate.v1' and v['inputs_unchanged'] and
                     v['cases']['cases']==34 and v['cases']['assertions']==289 and len(v['stages'])==4 and
                     v['original_settings_cases_retained'] and v['engine_host_type_boundary']['all_fields_and_method_bodies_unchanged'],'complete actual original settings')
                exact_current_rows(v['source_inputs']);original=json.loads(exact(v['original_settings_result']))
                for n,count,checks in [('transaction',43,196),('generation',15,100),('context_files',8,36)]:
                    c=original['cases'][n];need(c['passed'] and c['cases']==count and c['assertions']==checks,'original settings '+n)
                key='stages'
            else:
                need(v['schema']=='hepta.mobi047-bundle-import-host-gate.v1' and v['inputs_unchanged'] and
                     len(v['steps'])==3 and v['phone_operations']==0 and not v['native_model_executed'],'actual original import gate')
                for n,count,checks in [('cases',31,182),('bundle_cases',37,549)]:
                    c=v[n];need(c['passed'] and c['cases']==count and c['assertions']==checks and
                               len(c['case_results'])==count and all(x['passed']for x in c['case_results']),'original import '+n)
                original_import_source=W/'tests/offline-model-import/OfflineModelImportHostTest.java'
                compiled_import_source=PO/'OfflineModelImportHostTest.java'
                import_proof=current_import_parent_proof(read(original_import_source),
                    read(compiled_import_source),v['original_31_case_derivation'])
                compile_steps=[row for row in v['steps']if row['name']=='compile']
                need(len(compile_steps)==1 and compile_steps[0]['argv'].count(str(compiled_import_source))==1
                     and str(original_import_source)not in compile_steps[0]['argv'],
                     'actual compiler consumes the complete current import fixture exactly once')
                report['current_import_parent_qualification']=dict(import_proof,
                    original_source=fingerprint(original_import_source),
                    compiled_current_source=fingerprint(compiled_import_source))
                exact_current_rows(dict(path=p,**r)for p,r in v['source_inputs'].items());key='steps'
            C,compiled=parent_logs(v,PO,key)
            pins=[remember(p)for p in sorted(C.rglob('*.class'))];need(pins,'nonempty actual parent classes')
            parent_dirs[k]=C;parent_class_pins[k]=pins
            parents[k]=dict(result=fingerprint(p),compile_inputs=compiled,classes_before=pins,
                            all_original_cases_preserved=True,parent_gate_rerun=False)
        report['parents']=parents

        # Complete fixed source and libraries used by the real host common_chat build.
        host_source=json.loads(exact(deps['host_source']));host_build=json.loads(exact(deps['host_build']))
        need(host_source['commit']==deps['llama_commit'] and host_source['full_git_blob_verification'] and
             host_build['passed'] and host_build['source_unchanged'] and host_build['source_manifest']==deps['host_source'],'actual pinned host common source/build')
        S=Path(host_source['source']);source_rows=host_source['files']
        need(len(source_rows)==4167 and len({r['path']for r in source_rows})==4167,'complete fixed upstream source manifest')
        for r in source_rows:
            rel=Path(r['path']);need(not rel.is_absolute() and '..'not in rel.parts,'safe upstream relative path')
            raw=exact(dict(path=str(S/rel),bytes=r['bytes'],sha256=r['sha256']))
            need(hashlib.sha1(b'blob '+str(len(raw)).encode()+b'\0'+raw).hexdigest()==r['git_blob'],'original fixed Git blob')
        exact(host_source['archive'],False)
        need([s['name']for s in host_build['stages']]==['configure','build'] and all(s['exit_code']==0 for s in host_build['stages']),'real prior common build stages')
        for s in host_build['stages']:
            exact(s['stdout'],False);exact(s['stderr'],False)
        inventory=json.loads(exact(host_build['compiled_command_inventory']))
        upstream_paths={str(S/r['path'])for r in source_rows}
        build_dir=Path(host_build['compiled_command_inventory']['path']).parent
        generated_expected={str(build_dir/'src/CMakeFiles/llama.dir/Unity'/('unity_'+str(i)+'_cxx.cxx'))for i in range(11)}|{str(build_dir/'common/build-info.cpp')}
        need(inventory and {x['file']for x in inventory if x['file']not in upstream_paths}==generated_expected,'exact prior CMake unity/build-info inventory')
        # These twelve old CMake products are described by the pinned build inventory;
        # this invocation executes the fixed library bytes and recompiles only the oracle.
        for x in inventory:
            if x['file']in upstream_paths:remember(Path(x['file']))
        libraries=host_build['built_libraries'];need(len(libraries)==5,'exact five host common libraries')
        B=Path(libraries[0]['path']).parent
        for r in libraries:
            need(Path(r['path']).parent==B,'one exact library build directory');exact(r,False)
        aliases=[]
        for r in libraries:
            p=_host_inputs.physical(r['path'],r);name=p.name.split('.so.')[0]+'.so'
            for alias in (p.parent/name,p.parent/(name+'.0')):
                need(alias.is_symlink() and alias.resolve()==p,'exact SONAME/link alias')
                aliases.append(dict(path=str(alias),target=str(p)))
        assets=json.loads(exact(deps['assets_receipt']))
        need(len(deps['assets'])==2 and sum(x['bytes']for x in deps['assets'])==4336349920,'two full pinned Gemma assets')
        for r in deps['assets']:exact(r,False)
        exact(deps['license_file'],False);exact(deps['geniex_license'],False)
        template=W/'tests/gemma4-visual/fixtures/gemma4-official-chat-template.jinja'
        need(remember(template)['sha256']==deps['template_sha256'],'official complete chat template')
        cpp=W/'tests/gemma4-visual/Gemma4ActualTemplateHost.cpp';vectors=W/'tests/gemma4-visual/fixtures/native-template-vectors.json'
        remember(cpp);vector_data=json.loads(read(vectors))
        need([x['name']for x in vector_data]==['ascii','chinese','multiline_internal','empty_system','system_outer_whitespace','prompt_outer_whitespace','unicode_space'],'exact seven actual template inputs')
        cxx=Path('/usr/bin/c++').resolve();remember(cxx);binary=O/'actual-template'
        run('template-compile',[cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror','-isystem'+str(_host_inputs.directory(S)),'-isystem'+str(_host_inputs.directory(S/'include')),
             '-isystem'+str(_host_inputs.directory(S/'ggml/include')),cpp,'-L'+str(_host_inputs.directory(B)),'-Wl,-rpath,'+str(_host_inputs.directory(B)),'-lllama-common','-lllama','-lggml','-lggml-base','-o',binary],240)
        run('template-render',[binary,_host_inputs.physical(deps['assets'][0]['path'],deps['assets'][0]),vectors,O/'RAW-TEMPLATE.json'],240)
        raw=json.loads((O/'RAW-TEMPLATE.json').read_text())
        need(raw['all_pass'] and raw['actual_model_vocabulary_loaded'] and raw['actual_pinned_common_chat_executed'] and
             raw['model_weights_loaded']is False and raw['native_inference']is False and raw['phone_operations']==0,'actual vocabulary/template scope')
        native_template=raw.pop('template_source').encode()
        need(len(native_template)==18569 and sha(native_template)==deps['template_sha256'] and native_template==read(template),'exact actual GGUF chat template')
        need(len(raw['vectors'])==7,'all actual template vectors')
        for want,row in zip(vector_data,raw['vectors']):
            need({k:row[k]for k in ('name','system','prompt')}==want,'unchanged actual template input')
            row['rendered_sha256']=sha(row['rendered'].encode())
            row['expected_contract_accept']=row['rendered']=='<|turn>system\n'+row['system']+'<turn|>\n<|turn>user\n<__media__>'+row['prompt']+'<turn|>\n<|turn>model\n'
        raw['template_sha256']=sha(native_template)
        oracle=write_json(O/'ORACLE.json',raw)
        need(fingerprint(oracle)['sha256']==deps['oracle_sha256'],'complete actual native template output matches reviewed vectors')
        report['actual_template']=dict(oracle=fingerprint(oracle),raw=fingerprint(O/'RAW-TEMPLATE.json'),binary=fingerprint(binary),
              vector_count=7,vocabulary_loaded=True,architecture_and_tokenizer_verified_from_actual_model=True,
              pre_tokenizer_key_absence_verified=True,model_weights_loaded=False,upstream_source_manifest=deps['host_source'],
              upstream_source_files_verified=4167,upstream_git_blobs_recomputed=True,host_build=deps['host_build'],
              assets=deps['assets'],asset_total_bytes=4336349920,asset_sha256_recomputed=True,
              library_aliases=aliases,libraries=libraries,compiler=remember(cxx))

        # Ten old UI labels are obtained from the exact installed085 source, never executed.
        old_ui=exact(deps['baseline_ui']).decode();current_ui=read(W/'src/org/trillionnium/hepta/local/MainActivity.java').decode()
        extractor_path=W/'tests/local-model-settings-visual/run_host.py';remember(extractor_path)
        extractor=module(extractor_path,'gemma086_current_settings_method')
        old_method=extractor.method(old_ui,'private void chooseLocalModelFromOwnerButton()')
        current_method=extractor.method(current_ui,'private void chooseLocalModelFromOwnerButton()')
        need(json.loads(exact(supplied['settings']))['production_methods']['ui_choose']==
             dict(bytes=len(current_method.encode()),sha256=sha(current_method.encode())),'current full owner-button method compiled')
        menu_proof=current_menu_proof(old_method,current_method)
        report['current_menu_qualification']=menu_proof
        menu=write_json(O/'PRIOR-MENU.json',menu_proof['original_labels'])
        groups={}
        for kind,classname in [('contract','Gemma4ContractHostTest'),('ui','Gemma4ToolsHostTest'),
                               ('settings','Gemma4SettingsHostTest'),('import','Gemma4ImportHostTest')]:
            test=W/'tests/gemma4-visual'/(classname+'.java');remember(test)
            C=O/(kind+'-classes');C.mkdir();cp=str(parent_dirs[kind])
            if kind!='contract':cp+=os.pathsep+str(jar)
            run(kind+'-compile',[J/'bin/javac','--release','8','-encoding','UTF-8','-proc:none',
                  '-Xlint:all,-options','-Werror','-cp',cp,'-d',C,test])
            case_dir=O/(kind+'-cases')
            if kind=='contract':
                result=O/'CONTRACT-CASES.json'
                args=[W/'tests/vlm-contract/fixtures/gui-owl-chat-template.jinja',template,oracle,result]
                remember(args[0])
            elif kind=='settings':result=case_dir/'RESULT.json';args=[case_dir,menu]
            else:result=case_dir/'RESULT.json';args=[case_dir]
            run(kind+'-cases',[J/'bin/java','-Dhepta.fixture.host_uid='+str(os.getuid()),'-cp',str(C)+os.pathsep+cp,
                  'org.trillionnium.hepta.local.'+classname,*args])
            value=json.loads(result.read_text());rows=value['cases'];counts={'contract':38,'ui':16,'settings':10,'import':8}
            need(value['all_pass'] and len(rows)==counts[kind] and all(x.get('passed',x.get('pass'))is True for x in rows),'all real new '+kind+' cases')
            if kind=='contract':
                need(value['complete_receipt_fields']==88 and value['case_count']==38,'complete Gemma receipt contract')
                accepts={x['name']:x['expected_accept']for x in rows if x['name'].startswith('actual_jinja_')}
                need(accepts=={'actual_jinja_ascii':True,'actual_jinja_chinese':True,'actual_jinja_multiline_internal':True,
                      'actual_jinja_empty_system':False,'actual_jinja_system_outer_whitespace':False,
                      'actual_jinja_prompt_outer_whitespace':False,'actual_jinja_unicode_space':True},'original empty/trim rejection preserved')
            else:
                expected={'ui':212,'settings':115,'import':73}[kind]
                need(value['assertions']==expected and sum(x['assertions']for x in rows)==expected,'all actual '+kind+' assertions')
            groups[kind]=dict(result=fingerprint(result),case_count=counts[kind],assertions=value.get('assertions'),
                              classes=[fingerprint(x)for x in sorted(C.rglob('*.class'))],test_source=fingerprint(test))
        need(len(report['commands'])==10 and all(x['exit_code']==0 for x in report['commands']),'all ten real commands')
        report.update(all_pass=True,groups=groups,case_count=72,template_vector_count=7,
                      ui_settings_import_assertions=400,original_ui_settings_import_assertions=394,
                       additional_exact_registry_assertions=6,contract_receipt_field_count=88,
                      baseline_menu_source=deps['baseline_ui'],prior_labels=fingerprint(menu),
                      original_10_menu_labels_preserved=True,dependency_manifest=fingerprint(depfile))
    except Exception as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    finally:
        report['inputs_before']=[taken[k]for k in sorted(taken)]
        try:
            report['inputs_after']=[fingerprint(k)for k in sorted(taken)]
            report['inputs_unchanged']=report['inputs_before']==report['inputs_after']
            for k,C in parent_dirs.items():
                after=[fingerprint(p)for p in sorted(C.rglob('*.class'))]
                if 'parents'in report:report['parents'][k]['classes_after']=after
                need(parent_class_pins[k]==after,'parent classes changed: '+k)
            report['parent_classes_unchanged']=True
        except Exception as error:
            report['inputs_unchanged']=False;report['finalization_error']=type(error).__name__+': '+str(error)
        report['all_pass']=report['all_pass'] and report['inputs_unchanged'] and report.get('parent_classes_unchanged',False)
        result=write_json(O/'RESULT.json',report)
        print(json.dumps(dict(all_pass=report['all_pass'],result=fingerprint(result),case_count=report.get('case_count'),
                              error=report.get('error'),finalization_error=report.get('finalization_error')),ensure_ascii=False),flush=True)
    return 0 if report['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
