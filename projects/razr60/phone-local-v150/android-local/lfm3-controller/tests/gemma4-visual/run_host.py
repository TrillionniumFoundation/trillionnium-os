#!/usr/bin/env python3
"""Run the closed Gemma4 visual extension with this invocation's current parent classes.
The actual pinned GGUF vocabulary/common_chat is executed on the host. Model weights,
Android/OpenCL inference, full asset import, and phone inputs are not executed here.
"""
import argparse,hashlib,importlib.util,json,os,re,stat,subprocess,sys,time,traceback
from pathlib import Path

PARENTS={'contract':'vlm-result-contract','ui':'xiaomi-vl-automatic',
         'settings':'local-model-settings-visual','import':'mobi047-bundle-import'}
BASE='d915bd21fc33b83a1dd41a60a68f04f7681f7802'
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
HELPER_SHA='a8ff293ec4bb98b25addc036e34b793bf4bca6de080ffcbd394f82ba2383be65'
DATA_SHA='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b'
# The already verified projector cache has exactly two links; it is read only.
SHARED_PROJECTOR=('/home/alex/hepta-razr-gemma4-v79-20261128-model-r1/offline-e2b-r3/assets/gemma-4-E2B-it-mmproj.gguf',986833664,'021059cce659fe7f9170d5599761d7bbaf644b798dab9503aca30dc43e6beb14')
def need(ok,why):
    if not ok:raise ValueError(why)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def fingerprint(path):
    p=Path(path);need(p.is_absolute() and p.resolve()==p,'absolute non-symlink file: '+str(p))
    with p.open('rb') as f:
        a=os.fstat(f.fileno());shared=str(p)==SHARED_PROJECTOR[0] and a.st_size==SHARED_PROJECTOR[1] and a.st_nlink==2
        need(stat.S_ISREG(a.st_mode) and (a.st_nlink==1 or shared),'single-link source or exact read-only cached projector: '+str(p))
        h=hashlib.sha256();n=0
        for chunk in iter(lambda:f.read(4*1024*1024),b''):h.update(chunk);n+=len(chunk)
        b=os.fstat(f.fileno())
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns,a.st_nlink)==
         (b.st_dev,b.st_ino,b.st_size,b.st_mtime_ns,b.st_ctime_ns,b.st_nlink) and n==a.st_size,'file changed during hash: '+str(p))
    if shared:need(h.hexdigest()==SHARED_PROJECTOR[2],'complete cached projector digest')
    return dict(path=str(p),bytes=n,sha256=h.hexdigest())
def module(path,name):
    s=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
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
        p=Path(p);r=remember(p);b=p.read_bytes()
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
        need(remember(jar)['sha256']==JSON_SHA,'exact original JSON jar')
        depfile=W/'tests/gemma4-visual/HOST-DEPENDENCIES.json';deps=json.loads(read(depfile))
        need(deps['schema']=='hepta.gemma4visual086.fixed-host-dependencies.v1' and deps['host_vocabulary_only']is True and deps['phone_operations']==0,'fixed host dependencies')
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
        proofs={};ui_proofs={}
        for name,g in data['groups'].items():
            raw=read(W/g['path']);qualified=raw
            if name=='MainActivity':
                qualified,ui_proof=ui_helper.predecessor(raw)
                need(ui_proof['source_path']==g['path'] and ui_proof['proof_copy_only'] and
                     ui_proof['whole_source_inverse_verified'] and ui_proof['whole_round_trip_verified'] and
                     ui_proof['historical_MainActivity_compiled']is False,'complete UI087 qualification copy only')
                ui_proofs[name]=dict(source=fingerprint(W/g['path']),qualifier_sources=[ui_author,ui_data],proof=ui_proof)
            old,proof=helper.predecessor(qualified,name)
            need(proof['proof_copy_only'] and proof['current_source_execution_required'],'historical proof only')
            proofs[name]=dict(source=fingerprint(W/g['path']),proof=proof)
        need(set(ui_proofs)=={'MainActivity'},'one complete current087 UI prefix')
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
                     v['compile_inputs_before']==v['compile_inputs_after'] and len(v['compile_inputs_before'])==173,'actual current full UI fixture')
                exact_current_rows(v['compile_inputs_before']);exact_current_rows(v['fixed_sources'])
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
                for n,count,checks in [('cases',31,171),('bundle_cases',37,549)]:
                    c=v[n];need(c['passed'] and c['cases']==count and c['assertions']==checks and
                               len(c['case_results'])==count and all(x['passed']for x in c['case_results']),'original import '+n)
                need(v['original_31_case_derivation']['complete_inverse_verified'] and
                     v['original_31_case_derivation']['only_registry_count_and_description_updated'],'retain all original import assertions')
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
            p=Path(r['path']);name=p.name.split('.so.')[0]+'.so'
            for alias in (B/name,B/(name+'.0')):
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
        run('template-compile',[cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror','-isystem'+str(S),'-isystem'+str(S/'include'),
             '-isystem'+str(S/'ggml/include'),cpp,'-L'+str(B),'-Wl,-rpath,'+str(B),'-lllama-common','-lllama','-lggml','-lggml-base','-o',binary],240)
        run('template-render',[binary,deps['assets'][0]['path'],vectors,O/'RAW-TEMPLATE.json'],240)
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
        def labels(method):
            m=re.search(r'final String\[\] labels=\{(.*?)\};',method,re.S);need(m is not None,'literal menu array')
            return [json.loads(x.group())for x in re.finditer(r'"(?:\\.|[^"\\])*"',m.group(1))]
        old_labels,new_labels=labels(old_method),labels(current_method)
        need(len(old_labels)==10 and len(new_labels)==11 and new_labels[:10]==old_labels,'original ten menu choices exact prefix')
        menu=write_json(O/'PRIOR-MENU.json',old_labels)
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
                expected={'ui':212,'settings':110,'import':72}[kind]
                need(value['assertions']==expected and sum(x['assertions']for x in rows)==expected,'all actual '+kind+' assertions')
            groups[kind]=dict(result=fingerprint(result),case_count=counts[kind],assertions=value.get('assertions'),
                              classes=[fingerprint(x)for x in sorted(C.rglob('*.class'))],test_source=fingerprint(test))
        need(len(report['commands'])==10 and all(x['exit_code']==0 for x in report['commands']),'all ten real commands')
        report.update(all_pass=True,groups=groups,case_count=72,template_vector_count=7,
                      ui_settings_import_assertions=394,contract_receipt_field_count=88,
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
