#!/usr/bin/env python3
"""Prepare public250 verification only; never call a signer or access credentials."""
import ast,difflib,hashlib,json,pathlib,shutil
ROOT=pathlib.Path('/workspace/scratch/2817368e5cf7/android_displays/build250/integrated250-r1')
PRIOR=pathlib.Path('/workspace/scratch/2817368e5cf7/mobile_models/integration249-r1')
HOST=pathlib.Path('/home/qq/hepta-2817368e-integrated250-r1')
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(path,host=None):
    data=path.read_bytes();return dict(path=str(host or path),bytes=len(data),sha256=sha(data))
def put(name,obj):
    data=(json.dumps(obj,sort_keys=True,indent=2)+'\n').encode();p=ROOT/name
    if p.exists() and p.read_bytes()!=data:raise RuntimeError('Preserve changed preparation: '+name)
    p.write_bytes(data);return ref(p,HOST/name)
def load(name):return json.loads((ROOT/name).read_text())
old=(PRIOR/'sign249.py').read_text()
assert sha(old.encode())=='b3d7733a3392ec6cf8e7ec3c680160a356b82f0cd34f38f1ee0360d583ebd151'
tree=ast.parse(old)
const={n.targets[0].id:ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign)
       and len(n.targets)==1 and isinstance(n.targets[0],ast.Name)
       and n.targets[0].id in ('SOURCE_PINS','EXPECTED_CASES','MOBI_BOUNDARIES')}
build=load('BUILD-RESULT.json');candidate=load('CANDIDATE-MANIFEST.json')
priorbuild=json.loads((PRIOR/'BUILD-RESULT.json').read_text())
basepins={key:priorbuild[field] for key,field in [('SOURCE-MANIFEST.json','source_manifest'),('compiled-app.jar','compiled_app'),
    ('hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk','unsigned_apk')]}
basepins['RESULT.json']=candidate['base_complete_build']
paths={
    'back':'/home/qq/hepta-2817368e-back-preparation-after249-r3/whole-product250-r1/RESULT.json',
    'normal_retained':'/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/RESULT.json',
    'normal_close':'/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/existing-normal-close/RESULT.json',
    'retained_join':'/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/retained-final-join/RESULT.json',
    'retirement':'/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/retained-final-join/existing-full-retirement/RESULT.json',
    'accepted_history':'/home/qq/hepta-2817368e-mobile-gates250-r1/whole-product250-r1/history/RESULT.json',
    'mobi_bound':'/home/qq/hepta-2817368e-mobile-gates250-r1/whole-product250-r1/mobi/RESULT.json'}
files={'back':'FINAL-back-RESULT.json','normal_retained':'FINAL-normal-retained-RESULT.json',
       'normal_close':'FINAL-normal-close-RESULT.json','retained_join':'FINAL-retained-join-RESULT.json',
       'retirement':'FINAL-retirement-RESULT.json','accepted_history':'FINAL-history-RESULT.json','mobi_bound':'FINAL-mobi-RESULT.json'}
quals={k:ref(ROOT/files[k],pathlib.Path(p)) for k,p in paths.items()}
schemas={k:load(files[k])['schema'] for k in files}
for name in files:
    q=load(files[name]);assert q['passed'] is True and q.get('integration_product',q.get('product'))==build['compiled_app']
review=pathlib.Path('/workspace/scratch/2817368e5cf7/mobile_models/back_preparation_after249/REVIEW-MOBILE-r3.json')
assert ref(review)['sha256']==candidate['independent_source_review']['sha256']
shutil.copyfile(review,ROOT/'REVIEW-MOBILE-r3.json')
minimum=json.loads((PRIOR/'MINIMUM-DEPENDENCIES.json').read_text())
minimum.update(schema='hepta250.minimum-unsigned-build-dependencies.v1',base_complete_source='/home/qq/hepta-2817368e-integrated249-r1/build-r1/source',
    base_pins=basepins,native_payload_source=priorbuild['unsigned_apk'],own_build_files=['build250.py','CANDIDATE-MANIFEST.json','SOURCE-BOUNDARIES.json','patches-r1/'],
    inherited_history_guards=dict(base248='/home/qq/hepta-2817368e-integrated248-r2/build-r1',
        builder=ref(PRIOR/'build249.py',pathlib.Path('/home/qq/hepta-2817368e-integrated249-r1/build249.py')),
        source_boundaries=ref(PRIOR/'SOURCE-BOUNDARIES.json',pathlib.Path('/home/qq/hepta-2817368e-integrated249-r1/SOURCE-BOUNDARIES.json')),
        unchanged_function='verify_session_routing_change'),runtime_module_image=build['runtime_module_image'])
put('MINIMUM-DEPENDENCIES.json',minimum)
buildpin=ref(ROOT/'BUILD-RESULT.json',HOST/'build-r1/RESULT.json')
refs=dict(schema='hepta250.frozen-unsigned-product-and-gates.v1',passed=True,production_frozen=True,build_result=buildpin,
    builder_source=build['builder_source'],source_boundaries=build['source_boundaries'],source_manifest=build['source_manifest'],
    compiled_app=build['compiled_app'],unsigned_apk=build['unsigned_apk'],candidate_manifest=build['candidate_manifest'],
    qualifications=quals,java_sources=388,java_classes=1758,native_members=44,
    back_only_preparation=True,post_proof_complete_graph_required=True,old_work_lease_and_claim_boundaries_unchanged=True,
    inherited249_then248_guards_unchanged_and_executed=True,actual_business_success_verified=False,
    phone_operations=0,model_executions=0,signing_operations=0)
put('REFS.json',refs)
support={name:ref(ROOT/name,HOST/name) for name in ['REFS.json','build250.py','CANDIDATE-MANIFEST.json',
    'SOURCE-BOUNDARIES.json','PREPARATION.json','MINIMUM-DEPENDENCIES.json','REVIEW-MOBILE-r3.json']}
cases=const['EXPECTED_CASES'];cases['back']=[('baseline',3,10),('candidate',13,63)]
flags=['full_java_compilation','source_postguard_passed','builder_input_postguard_passed','dependency_dex_unchanged',
    'no_internet_permission','frozen249_unchanged','native_payload_unchanged','model_pins_unchanged','retained_final_current_join',
    'normal_stale_once_full_read','mobi_bound_observation_routing','back250_exact_reversal_restores249',
    'AX_node_dispatch_exactly249','normal_capture_mode_and_graph_equality_unchanged','Back_post_proof_complete_graph_required',
    'original_v6_root_reply_and_failure_receipts_exactly249','resource_cleanup_exactly249',
    'inherited249_and248_guards_unchanged_and_executed','node_dispatch_confirmation_native_and_cleanup_unchanged',
    'observation_node_dispatch_and_equality_unchanged','back_preparation_revalidated_before_claim']
replacements={'QUALIFICATIONS':quals,'QUALIFICATION_SCHEMAS':schemas,'EXPECTED_CASES':cases,'BUILD_PIN':buildpin,
    'SUPPORT':support,'BASE_PINS':basepins,'SOURCE_PINS':candidate['patches'],
    'PRIOR_SIGNER':ref(PRIOR/'sign249.py',pathlib.Path('/home/qq/hepta-2817368e-integrated249-r1/sign249.py')),
    'REQUIRED_BUILD_FLAGS':flags}
lines=old.splitlines(keepends=True)
for n in reversed(tree.body):
    if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in replacements:
        name=n.targets[0].id;lines[n.lineno-1:n.end_lineno]=[name+'='+repr(replacements[name])+'\n']
s=''.join(lines)
s=s.replace('Fixed249 product and affected gates; unchanged existing-key signing flow from executed248.',
    'Fixed250 product and affected gates; unchanged existing-key signing flow from executed249.')
s=s.replace("BASE=Path('/home/qq/hepta-2817368e-integrated248-r2/build-r1')","BASE=Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')")
s=s.replace("VERSION='0.249.0-geniex013-bg-actions'","VERSION='0.250.0-geniex013-bg-actions'")
s=s.replace('MOBI_BOUNDARIES=','HISTORY_SOURCE_PINS='+repr(const['SOURCE_PINS'])+'\nMOBI_BOUNDARIES=',1)
def replace(a,b):
    global s
    if s.count(a)!=1:raise RuntimeError('Unique exact public transform required: '+a[:150])
    s=s.replace(a,b,1)
replace("'Fixed249 build required'","'Fixed250 build required'")
replace("'hepta249.complete-source-build.v1'","'hepta250.complete-source-build.v1'")
replace("b.get('version_code')==249","b.get('version_code')==250")
replace("b.get('java_classes')==1756","b.get('java_classes')==1758")
replace("'Exact complete249 build required'","'Exact complete250 build required'")
replace("and candidate.get('base')==BASE_PINS and len(candidate['patches'])==4,'Reviewed249 closure differs')",
    "and review['qualifications']==QUALIFICATIONS and candidate['base_complete_build']==BASE_PINS['RESULT.json']\n        and candidate['base_product']==BASE_PINS['compiled-app.jar'] and candidate['patches']==SOURCE_PINS\n        and len(candidate['patches'])==2,'Reviewed250 closure differs')")
replace("baseline.get('version_code')==248\n        and len(original)==1520", "baseline.get('version_code')==249\n        and len(original)==1522")
replace("'Frozen248 source changed'","'Frozen249 source changed'")
replace("h.need({r['relative']:{k:r[k] for k in ('bytes','sha256','before_sha256')} for r in candidate['patches']}==SOURCE_PINS,\n        'Exactly four reviewed patches required')",
    "h.need(candidate['patches']==SOURCE_PINS,'Exactly two reviewed Back patches required')")
replace("for row in candidate['patches']:\n        rel=row['relative'];p=SOURCE_PINS[rel]", "for rel,p in SOURCE_PINS.items():")
replace("for path in (Path(row['source']),WORK/'patches-r1'/rel,source/rel):h.checked(path,p['bytes'],p['sha256'])",
    "for path in (WORK/'patches-r1'/rel,source/rel):h.checked(path,p['bytes'],p['sha256'])")
start=s.index("    builder=module('reviewed249_public_builder'")
end=s.index('    classes=h.zip_map',start)
s=s[:start]+'''    builder=module('reviewed250_public_builder',WORK/'build250.py',SUPPORT['build250.py']['sha256'])
    boundary={};builder.verify_session_routing_change(source,Path(b['compiled_app']['path']),boundary)
    h.need(all(boundary.get(k) is True for k in ('back250_exact_reversal_restores249','AX_node_dispatch_exactly249',
        'normal_capture_mode_and_graph_equality_unchanged','Back_post_proof_complete_graph_required',
        'original_v6_root_reply_and_failure_receipts_exactly249','resource_cleanup_exactly249',
        'inherited249_and248_guards_unchanged_and_executed','node_dispatch_confirmation_native_and_cleanup_unchanged')),
        'Reviewed250 Back boundary differs')
    inherited=boundary['inherited_history_guard']
    h.need(all(inherited.get(k) is True for k in ('session249_exact_three_insertions_on248',
        'observation249_exact_two_insertions_on248','inherited_mobi_guards_unchanged_and_executed',
        'dispatch_confirmation_native_and_cleanup_unchanged')),'Inherited249 history guards must remain satisfied')
    h.need(all(inherited['inherited_mobi_guard'].get(k) is True for k in (
        'session248_exact_replacements_on247','session_action_lifecycle_source_unchanged',
        'observation248_dispatch_exactly247','session_routing_source_change_reviewed')),
        'Inherited248 Mobi guards must remain satisfied')
    h.need(boundary['back_reversal_sha256']=={k:v['before_sha256'] for k,v in SOURCE_PINS.items()},
        'Exact Back inverse must restore complete249 source bytes')
    h.need(inherited['history_insertions_restored_sha256']=={
        k:v['before_sha256'] for k,v in HISTORY_SOURCE_PINS.items() if v['before_sha256'] is not None},
        'Exact history inverse must restore complete248 source bytes')
''' + s[end:]
replace("len(classes)==1756 and len(old_classes)==1754 and len(changed)==24", "len(classes)==1758 and len(old_classes)==1756 and len(changed)==16")
replace("inventory['current_count']==1756 and inventory['baseline_count']==1754", "inventory['current_count']==1758 and inventory['baseline_count']==1756")
replace("inventory['unchanged_class_count']==1732", "inventory['unchanged_class_count']==1742")
replace("(3,SOURCE_PINS[local+'GeneralAppSession.java']['before_sha256'])", "(3,HISTORY_SOURCE_PINS[local+'GeneralAppSession.java']['before_sha256'])")
replace("(2,SOURCE_PINS[local+'GeneralAppObservation.java']['before_sha256'])", "(2,HISTORY_SOURCE_PINS[local+'GeneralAppObservation.java']['before_sha256'])")
replace("[*SOURCE_PINS,local+'MainActivity.java']", "[*HISTORY_SOURCE_PINS,local+'MainActivity.java']")
replace("        else:\n            h.need(q.get('production_classes_shadowed') is False,'Production class shadowing forbidden')",'''        elif name=='back':
            h.need(q.get('production_sources_compiled')==0 and q.get('candidate_overlay') is False
                and q.get('production_classes_shadowed') is False and q.get('models_started')==0
                and q.get('actual_phone_business_success') is False and q['candidate']['send_invocations']==0
                and q['candidate']['product']==b['compiled_app']['path'],'Back gate must use final product without transport')
            expected={'prepare_parses_before_claim','prepare_has_no_RootRpc','exactly_one_claim_send_callsite',
                'entered_mark_precedes_transport','original_v6_reply_and_error_receipts_unchanged',
                'original_resource_cleanup_unchanged','AX_node_dispatch_unchanged','original_total_deadline_not_extended',
                'Back_only_complete_AX_read_after_final_proof','post_proof_graph_equality_not_relaxed'}
            h.need(set(q['compiled_source_boundaries'])==expected and all(q['compiled_source_boundaries'].values()),
                'Actual Back compiled/source boundary differs')
        else:
            h.need(q.get('production_classes_shadowed') is False,'Production class shadowing forbidden')''')
replace("        public_refs(q)",'''        if name in ('mobi_bound','accepted_history'):
            inverse=q['exact_back_inverse']
            h.need(inverse.get('schema')=='hepta250.exact-back-inverse-for-inherited-gates.v1'
                and inverse['actual_product']==b['compiled_app'] and inverse['frozen249_product']==BASE_PINS['compiled-app.jar']
                and inverse['builder_source_boundary']==SUPPORT['SOURCE-BOUNDARIES.json']
                and inverse['production_sources_recompiled']==0 and inverse['production_classes_shadowed'] is False
                and inverse['current_Back_behavior_is_separately_tested'] is True
                and inverse['inherited_source_guards_apply_after_exact_inverse'] is True
                and inverse['unchanged_product_entries']==1742,'Exact inherited Back inverse provenance required')
            h.need(sorted(inverse['changed_class_entries']+inverse['added_class_entries'])==changed
                and inverse['added_class_entries']==sorted(set(classes)-set(old_classes)),
                'Inherited gate class normalization differs')
            mapped={pathlib.Path(row['actual']['path']).relative_to(source).as_posix():row for row in inverse['sources']}
            h.need(set(mapped)==set(SOURCE_PINS),'Exactly two Back inverse source inputs required')
            for rel,row in mapped.items():
                p=SOURCE_PINS[rel]
                h.need(row['actual']==dict(path=str(source/rel),bytes=p['bytes'],sha256=p['sha256'])
                    and row['frozen249']['path']==str(BASE/'source'/rel)
                    and row['frozen249']['sha256']==row['restored_sha256']==p['before_sha256']
                    and row['exact_context_hunks']==(7 if rel.endswith('GeneralAppObservation.java') else 2),
                    'Exact source and complete249 restoration required')
        public_refs(q)'''.replace('pathlib.Path(', 'Path('))
replace("h.need(set(qualified)==set(QUALIFICATIONS),'All affected qualifications required')",
    "h.need(set(qualified)==set(QUALIFICATIONS),'All affected qualifications required')\n    h.need(qualified['accepted_history']['exact_back_inverse']==qualified['mobi_bound']['exact_back_inverse'],\n        'Inherited gates must normalize identical complete250 inputs')")
replace("BASE_PINS['hepta-local-0.248.0-geniex013-bg-actions-unsigned.apk']", "BASE_PINS['hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk']")
# Root-owned signing flow remains the executed249 main, with version literals alone changed.
idx=s.index('def main():');oldmain=old[old.index('def main():'):]
newmain=s[idx:].replace('hepta249.existing-key-sign.v1','hepta250.existing-key-sign.v1').replace('version_code=249','version_code=250').replace("'249',VERSION","'250',VERSION")
assert newmain==oldmain.replace('hepta249.existing-key-sign.v1','hepta250.existing-key-sign.v1').replace('version_code=249','version_code=250').replace("'249',VERSION","'250',VERSION")
s=s[:idx]+newmain;ast.parse(s);(ROOT/'sign250.py').write_text(s)
preflight=(PRIOR/'verify_sign249_public_only.py').read_text().replace('sign249.py','sign250.py').replace('prepared249_public_verifier','prepared250_public_verifier').replace('hepta249.public-signing-preflight-test.v1','hepta250.public-signing-preflight-test.v1')
preflight=preflight.replace('b3d7733a3392ec6cf8e7ec3c680160a356b82f0cd34f38f1ee0360d583ebd151',sha(s.encode()))
ast.parse(preflight);(ROOT/'verify_sign250_public_only.py').write_text(preflight)
(ROOT/'sign249-to250.patch').write_text(''.join(difflib.unified_diff(old.splitlines(True),s.splitlines(True),fromfile='executed249/sign249.py',tofile='prepared250/sign250.py')))
put('SIGNER-PREPARATION.json',dict(schema='hepta250.public-signer-preparation.v1',passed=True,
    signer=ref(ROOT/'sign250.py',HOST/'sign250.py'),prior_signer=replacements['PRIOR_SIGNER'],
    public_only_preflight=ref(ROOT/'verify_sign250_public_only.py',HOST/'verify_sign250_public_only.py'),
    support=support,qualifications=quals,signing_flow_exactly249_except_version_literals=True,
    same_certificate_required='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5',
    signing_helpers_loaded=False,credential_helpers_read=False,keys_read=False,signing_operations=0,phone_operations=0))
print(json.dumps(dict(signer=ref(ROOT/'sign250.py',HOST/'sign250.py'),refs=ref(ROOT/'REFS.json',HOST/'REFS.json'),
    preparation=ref(ROOT/'SIGNER-PREPARATION.json',HOST/'SIGNER-PREPARATION.json'))))
