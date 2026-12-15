from pathlib import Path
import ast,json,hashlib

root=Path(__file__).resolve().parent
binding=json.loads((root/'SIGNING-BINDING.json').read_text())
names={'windows','home','launch','retirement','normal_close','observation','selector'}
assert set(binding['qualifications'])==names
source=(root.parent/'integration244/sign244.py').read_text()
source=source.replace("VERSION='0.244.0-geniex013-bg-actions'","VERSION='0.245.0-geniex013-bg-actions'")
lines=source.splitlines()
for i,line in enumerate(lines):
    if line.startswith('QUALIFICATIONS='):lines[i]='QUALIFICATIONS='+repr(binding['qualifications'])
    if line.startswith('BUILD_SHA256='):lines[i]='BUILD_SHA256='+repr(binding['build_sha256'])
source='\n'.join(lines)+'\n'
source=source.replace("b.get('version_code')==244","b.get('version_code')==245")
source=source.replace("b.get('java_classes')>=1743","b.get('java_classes')==1745")
source=source.replace("        and b.get('background_window_identity_corrected') is True",
    "        and b.get('general_normal_cleanup_ms')==5000 and b.get('general_close_request_ms')==7000\n"
    "        and b.get('selector_prompt_semantic_projection') is True and b.get('root_stale_owner_distinguished') is True\n"
    "        and b.get('selector_inlined_system_only') is True\n"
    "        and b.get('background_window_identity_corrected') is True")
source=source.replace('Complete244 build required','Complete245 build required')
new_branches='''        elif name=='normal_close':
            h.need(q.get('schema')=='hepta.general-normal-close-budget-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('integration_product')==b['compiled_app']
                and q.get('production_classes_shadowed') is False
                and q.get('compiled_entrypoints_verified') is True
                and not any(x['name']=='compile-product' for x in q['stages']),
                'General normal close must bind exact product without production recompilation')
            run=q['normal-general245']
            h.need(run.get('passed') is True and run.get('assertions')==68
                and len(run['cases'])==12 and all(x['passed'] is True for x in run['cases'])
                and q['baseline244'].get('passed') is True
                and q['existing-exceptional-budget'].get('passed') is True,
                'General normal close regression differs')
        elif name=='observation':
            h.need(q.get('schema')=='hepta.actual-product-root-freshness-regression.v1'
                and q.get('status')=='PASS' and q.get('product')==b['compiled_app']
                and q.get('production_classes_compiled')==0
                and q.get('dispatch_byte_source_unchanged') is True
                and q.get('session_source_unchanged') is True
                and q.get('original_task_lease_unchanged') is True and q.get('max_session_rounds')==20,
                'Root freshness regression must bind exact product and unchanged dispatch')
            run=q['runtime']
            h.need(run.get('status')=='PASS' and run.get('cases')==10 and run.get('assertions')==20
                and run.get('phone_actions')==0 and run.get('model_calls')==0
                and run.get('product_jar')==b['compiled_app']['path'],'Root freshness runtime differs')
            for key in ('source','session_source','baseline_source','baseline_session_source'):h.read_ref(q[key])
        elif name=='selector':
            h.need(q.get('schema')=='hepta245.actual-product-selector-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0 and q.get('model_executions')==0
                and q.get('product')==b['compiled_app'] and q.get('production_class_count')==b['java_classes']
                and q.get('production_sources_compiled')==0
                and q.get('compiled_grammar_uses_exact_prompt_ids_after_original_claim') is True,
                'Selector regression must bind complete product and actual grammar consumer')
            for key,cases,assertions in (('java',22,104),('consumer',28,34)):
                run=q[key]
                h.need(run.get('passed') is True and run.get('cases')==cases
                    and run.get('assertions')==assertions and run.get('phone_operations')==0
                    and run.get('model_executions')==0,'Selector regression cases differ')
            manifest=json.loads(h.read_ref(q['manifest']))
            for item in manifest['sources']:h.read_ref(item)
            for key in ('consumer','consumer_test','test'):h.read_ref(manifest[key])
            h.read_ref(q['consumer']['consumer'])
            for item in q['saved_inputs']+q['consumer']['originals']:h.read_ref(item)
'''
anchor="        else:\n            raise RuntimeError('Unexpected qualification family')"
assert source.count(anchor)==1
source=source.replace(anchor,new_branches+anchor)
source=source.replace("set(refs)=={'windows','home','launch','retirement'}",'set(refs)==set('+repr(sorted(names))+')')
source=source.replace("schema='hepta244.existing-key-sign.v1'","schema='hepta245.existing-key-sign.v1'")
source=source.replace('version_code=244,version_name=VERSION','version_code=245,version_name=VERSION')
source=source.replace("[('org.trillionnium.hepta.local','244',VERSION)]","[('org.trillionnium.hepta.local','245',VERSION)]")
ast.parse(source)
(root/'sign245.py').write_text(source)
print(json.dumps(dict(bytes=len(source.encode()),sha256=hashlib.sha256(source.encode()).hexdigest(),qualifications=len(names))))
