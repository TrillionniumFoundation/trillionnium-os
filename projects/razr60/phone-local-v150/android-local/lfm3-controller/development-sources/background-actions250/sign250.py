#!/usr/bin/env python3
"""Fixed250 product and affected gates; unchanged existing-key signing flow from executed249."""
import argparse,hashlib,importlib.util,json,os,re,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
WORK=Path(__file__).resolve().parent
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2')
BASE=Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')
VERSION='0.250.0-geniex013-bg-actions'
QUALIFICATIONS={'back': {'path': '/home/qq/hepta-2817368e-back-preparation-after249-r3/whole-product250-r1/RESULT.json', 'bytes': 9417, 'sha256': 'eab81aefd5818cb176604cc6e58400067e6483aae6c1dbcdb233c4173fd25ac5'}, 'normal_retained': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/RESULT.json', 'bytes': 57432, 'sha256': '3cb3b74d2f18ebb403aa594e22ff3a4b3afdf5a11aaa6ff67b945ac5a99838d5'}, 'normal_close': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/existing-normal-close/RESULT.json', 'bytes': 54694, 'sha256': '942f15409374b079624df4b18584d19e857f19dd280d11e57182cab5293bbcca'}, 'retained_join': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/retained-final-join/RESULT.json', 'bytes': 18400, 'sha256': '9c9badce86aee907b32a9391ecf803f43bb132340c3f3861905ad8372ff6cf44'}, 'retirement': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product250-r1/retained-final-join/existing-full-retirement/RESULT.json', 'bytes': 30161, 'sha256': 'e7a96da6a52c258362fd07d5e94a4623b03df5a637ed7b1da61f87d3cbec923f'}, 'accepted_history': {'path': '/home/qq/hepta-2817368e-mobile-gates250-r1/whole-product250-r1/history/RESULT.json', 'bytes': 12815, 'sha256': 'ffa188d7b271bdb5d420ee270c94b1d022e74a5440df1eb0ed67ce4245513c11'}, 'mobi_bound': {'path': '/home/qq/hepta-2817368e-mobile-gates250-r1/whole-product250-r1/mobi/RESULT.json', 'bytes': 25778, 'sha256': '600cce415ed1efd99a2dfd11e4b1f17e8e20161cf7cd491034974ba5087969fc'}}
QUALIFICATION_SCHEMAS={'back': 'hepta.back-preparation-after249-regression.v1', 'normal_retained': 'hepta.normal-stale-read-replacement-regression.v1', 'normal_close': 'hepta.general-normal-close-budget-regression.v1', 'retained_join': 'hepta.retained-final-current-join-regression.v1', 'retirement': 'hepta.retirement-first-claim-regression.v1', 'accepted_history': 'hepta250.inherited-accepted-history-calculator-regression.v1', 'mobi_bound': 'hepta250.inherited-general-mobi-history-integration-regression.v1'}
EXPECTED_CASES={'normal_retained': [('baseline246', 1, 19), ('candidate', 16, 219), ('baseline247-consumer', 1, 3), ('candidate-consumer', 20, 21), ('baseline247-business-consumer', 1, 3), ('candidate-business-consumer', 9, 11)], 'mobi_bound': [('baseline', 2, 9), ('java', 26, 133), ('selector', 22, 104), ('explicit', 17, 53), ('routing_consumers', 51, 64)], 'normal_close': [('baseline244', 2, 17), ('normal-general245', 12, 68), ('existing-exceptional-budget', 10, 87)], 'retained_join': [('baseline247', 3, 33), ('candidate', 12, 171)], 'retirement': [('baseline242', 4, 39), ('candidate', 35, 469), ('existing-retained', 30, 414), ('existing-profile', 47, 449), ('foreign-combination-baseline243', 2, 107), ('foreign-combination-candidate', 14, 1064), ('retirement-budget', 10, 87)], 'accepted_history': [('baseline', 4, 15), ('candidate', 16, 84)], 'back': [('baseline', 3, 10), ('candidate', 13, 63)]}
BUILD_PIN={'path': '/home/qq/hepta-2817368e-integrated250-r1/build-r1/RESULT.json', 'bytes': 72357, 'sha256': 'c273f5dd7c76bc5b05a9a4ba39fcba85bd7054199d9c3e1205259b40dad727d5'}
SUPPORT={'REFS.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/REFS.json', 'bytes': 3733, 'sha256': '65286b9699011d48003738b56a4781b72a2c607d83d85a71200e9f7915b740ad'}, 'build250.py': {'path': '/home/qq/hepta-2817368e-integrated250-r1/build250.py', 'bytes': 31482, 'sha256': '4afb5314940f76631015742b2be4fe50edc349bea438d0c7270f85cf4bace082'}, 'CANDIDATE-MANIFEST.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/CANDIDATE-MANIFEST.json', 'bytes': 2305, 'sha256': 'c8f3c2a34c315f00581a17591a8261b45577d0c1b6d946bc932c92e2897f5f08'}, 'SOURCE-BOUNDARIES.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/SOURCE-BOUNDARIES.json', 'bytes': 12810, 'sha256': '9b86f0f445957db7328bd5243bab9ea8672898195cb6c2f6d4bf5e622d9e0131'}, 'PREPARATION.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/PREPARATION.json', 'bytes': 1659, 'sha256': '26c10486d5200521f491267807ca13d636ab82b9f77facc9b90f1f41cca9557a'}, 'MINIMUM-DEPENDENCIES.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/MINIMUM-DEPENDENCIES.json', 'bytes': 6123, 'sha256': 'cfdd1f5c114db0c563886061dde49dda83f068b7a9f197f2456a63ed23d9afb1'}, 'REVIEW-MOBILE-r3.json': {'path': '/home/qq/hepta-2817368e-integrated250-r1/REVIEW-MOBILE-r3.json', 'bytes': 3134, 'sha256': 'c454626747c7f25df3f53207f38603d02bf6984ebd190780ef8da1abcca52484'}}
BASE_PINS={'SOURCE-MANIFEST.json': {'bytes': 225260, 'path': '/home/qq/hepta-2817368e-integrated249-r1/build-r1/SOURCE-MANIFEST.json', 'sha256': '22635c2fe28588487c176d1e2f262b025459e28f5fdaffe9d434812e263d0943'}, 'compiled-app.jar': {'bytes': 5199424, 'path': '/home/qq/hepta-2817368e-integrated249-r1/build-r1/compiled-app.jar', 'sha256': '6f0a5c64983b6d7fbaf687236c1a85a0b96d8bb5729501ccb5895ace715e76ca'}, 'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk': {'bytes': 48034431, 'path': '/home/qq/hepta-2817368e-integrated249-r1/build-r1/hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk', 'sha256': '4b2df545087f73b6b0da34fc9b0527e34b403581262e337656908c1fa5d439a1'}, 'RESULT.json': {'bytes': 71811, 'path': '/home/qq/hepta-2817368e-integrated249-r1/build-r1/RESULT.json', 'sha256': 'eb78eb9347b51ac91a003dc81c1594854a89e97674141ebd498b43dd2fec6b91'}}
SOURCE_PINS={'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'before_sha256': '0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd', 'bytes': 71036, 'sha256': '3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45'}, 'src/org/trillionnium/hepta/local/GeneralAppResource.java': {'before_sha256': '260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c', 'bytes': 39076, 'sha256': '2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2'}}
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
PRIOR_SIGNER={'path': '/home/qq/hepta-2817368e-integrated249-r1/sign249.py', 'bytes': 24775, 'sha256': 'b3d7733a3392ec6cf8e7ec3c680160a356b82f0cd34f38f1ee0360d583ebd151'}
REQUIRED_BUILD_FLAGS=['full_java_compilation', 'source_postguard_passed', 'builder_input_postguard_passed', 'dependency_dex_unchanged', 'no_internet_permission', 'frozen249_unchanged', 'native_payload_unchanged', 'model_pins_unchanged', 'retained_final_current_join', 'normal_stale_once_full_read', 'mobi_bound_observation_routing', 'back250_exact_reversal_restores249', 'AX_node_dispatch_exactly249', 'normal_capture_mode_and_graph_equality_unchanged', 'Back_post_proof_complete_graph_required', 'original_v6_root_reply_and_failure_receipts_exactly249', 'resource_cleanup_exactly249', 'inherited249_and248_guards_unchanged_and_executed', 'node_dispatch_confirmation_native_and_cleanup_unchanged', 'observation_node_dispatch_and_equality_unchanged', 'back_preparation_revalidated_before_claim']
HISTORY_SOURCE_PINS={'src/org/trillionnium/hepta/local/GeneralAppActionHistory.java': {'bytes': 6631, 'sha256': '4d493445ad883e74745d5003fbd7e7978775c3065943997039fa46bd6ecd5f1c', 'before_sha256': None}, 'src/org/trillionnium/hepta/local/GeneralAppCalculatorKeys.java': {'bytes': 1871, 'sha256': 'd163324b0ee9a5245cf02437e71a614e54e64fbdc4b7f437e3e67d6798445cd1', 'before_sha256': None}, 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 68556, 'sha256': '0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd', 'before_sha256': 'a1e7d8a2db489c2133625aa4a6bbc8e955de43836278d0544e4b8b293de28268'}, 'src/org/trillionnium/hepta/local/GeneralAppSession.java': {'bytes': 55802, 'sha256': '92fb1cdb8f63c791f154a4b81005363433867244989b16c6fe54f7398261c2ee', 'before_sha256': '7535bbaf744668a3b889dc3d5fa9ed15a70c972b1ec51dfa075ac815dbf9f53a'}}
MOBI_BOUNDARIES={'callback_gate_and_recovery_unchanged', 'unbound_catalogue_gate_after_explicit_return', 'confirmation_methods_unchanged', 'unchanged_native_and_model_pins', 'original_catalogue_model_body_unchanged', 'run_observe_dispatch_finally_terminal_unchanged', 'observation_capture_equalities_dispatch_unchanged', 'dispatch_gate_claim_operation_unchanged', 'dense_generation_still_generateObserved'}


def module(name,path,pin):
    if hashlib.sha256(path.read_bytes()).hexdigest()!=pin:raise RuntimeError('Existing helper changed')
    spec=importlib.util.spec_from_file_location(name,path)
    value=importlib.util.module_from_spec(spec);spec.loader.exec_module(value);return value

def verify(a,h):
    """Public-only preflight; no key or credential helper is accessed here."""
    def pinned(row):
        h.need(Path(row['path']).is_absolute(),'Absolute public reference required')
        return h.checked(Path(row['path']),row['bytes'],row['sha256'])
    def load(row):return json.loads(h.read_ref(pinned(row)))
    refs={name:pinned(row) for name,row in SUPPORT.items()}
    refs['prior_signer_source']=pinned(PRIOR_SIGNER)
    refs['signer_source']=h.file_ref(Path(__file__).resolve())
    h.need(a.build_result==Path(BUILD_PIN['path']) and WORK==a.build_result.parent.parent,'Fixed250 build required')
    ref=pinned(BUILD_PIN);b=json.loads(h.read_ref(ref))
    h.need(b.get('schema')=='hepta250.complete-source-build.v1' and b.get('passed') is True
        and b.get('version_code')==250 and b.get('version_name')==VERSION
        and b.get('java_sources')==388 and b.get('java_classes')==1758
        and b.get('unchanged_native_members')==44 and b.get('changed_native_member_count')==0
        and b.get('signed') is False and b.get('installed') is False
        and b.get('phone_operations')==0 and b.get('model_executions')==0
        and all(b.get(k) is True for k in REQUIRED_BUILD_FLAGS),'Exact complete250 build required')
    h.need([x['exit_code'] for x in b['steps']]==[0]*9,'Complete build command failure')
    for key in ('builder_source','runtime_module_image','candidate_manifest','source_boundaries','compiled_app',
            'unsigned_apk','source_manifest','baseline_source_manifest','changed_class_inventory','build_identity',
            'inherited_mobi_builder','inherited_mobi_source_boundaries'):
        pinned(b[key])
    review=load(SUPPORT['REFS.json']);candidate=load(SUPPORT['CANDIDATE-MANIFEST.json'])
    h.need(review.get('passed') is True and review.get('production_frozen') is True
        and review['compiled_app']==b['compiled_app'] and review['unsigned_apk']==b['unsigned_apk']
        and review['qualifications']==QUALIFICATIONS and candidate['base_complete_build']==BASE_PINS['RESULT.json']
        and candidate['base_product']==BASE_PINS['compiled-app.jar'] and candidate['patches']==SOURCE_PINS
        and len(candidate['patches'])==2,'Reviewed250 closure differs')
    for row in BASE_PINS.values():pinned(row)
    baseline=load(BASE_PINS['RESULT.json']);original=load(BASE_PINS['SOURCE-MANIFEST.json'])
    h.need(baseline.get('passed') is True and baseline.get('version_code')==249
        and len(original)==1522 and h.source_map(BASE/'source')==original,'Frozen249 source changed')
    actual=load(b['source_manifest']);source=a.build_result.parent/'source'
    h.need(len(actual)==1522 and h.source_map(source)==actual,'Complete production source changed')
    h.need(candidate['patches']==SOURCE_PINS,'Exactly two reviewed Back patches required')
    h.need(sorted(n for n in set(original)|set(actual) if original.get(n)!=actual.get(n))==sorted(['AndroidManifest.xml',*SOURCE_PINS]),
        'Undeclared source/resource/native/model change')
    for rel,p in SOURCE_PINS.items():
        h.need(original.get(rel)==p['before_sha256'] and actual[rel]==p['sha256'],'Source preimage changed')
        for path in (WORK/'patches-r1'/rel,source/rel):h.checked(path,p['bytes'],p['sha256'])
    h.need(h.source_map(WORK/'patches-r1')=={k:v['sha256'] for k,v in SOURCE_PINS.items()},'Patch set changed')
    builder=module('reviewed250_public_builder',WORK/'build250.py',SUPPORT['build250.py']['sha256'])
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
    classes=h.zip_map(Path(b['compiled_app']['path']));old_classes=h.zip_map(BASE/'compiled-app.jar')
    changed=sorted(n for n in set(classes)|set(old_classes) if classes.get(n)!=old_classes.get(n))
    families=sorted(rel[4:-5] for rel in SOURCE_PINS)
    h.need(len(classes)==1758 and len(old_classes)==1756 and len(changed)==16
        and changed==b['changed_classes'] and b['allowed_changed_families']==families
        and all(n.endswith('.class') and n[:-6].split('$',1)[0] in families for n in changed),'Unreviewed compiled class changed')
    inventory=load(b['changed_class_inventory'])
    h.need(inventory['compiled']==b['compiled_app'] and inventory['baseline']==BASE_PINS['compiled-app.jar']
        and inventory['current_count']==1758 and inventory['baseline_count']==1756
        and inventory['unchanged_class_count']==1742 and inventory['allowed_changed_families']==families
        and [x['name'] for x in inventory['changed']]==changed,'Class delta inventory differs')
    def check_cases(q,label,cases,assertions):
        run=q[label];items=run.get('cases');count=len(items) if isinstance(items,list) else items
        h.need(run.get('passed',True) is True and count==cases and run.get('assertions')==assertions,'Cases differ: '+label)
        if isinstance(items,list):h.need(all(not isinstance(x,dict) or x.get('passed',True) is True for x in items),'Failed case')
    seen=set()
    def public_refs(value):
        if isinstance(value,dict):
            if all(k in value for k in ('path','bytes','sha256')):
                key=(value['path'],value['bytes'],value['sha256'])
                if key not in seen:pinned(value);seen.add(key)
            for item in value.values():public_refs(item)
        elif isinstance(value,list):
            for item in value:public_refs(item)
    qualified={}
    for name,row in QUALIFICATIONS.items():
        refs[name]=pinned(row);q=json.loads(h.read_ref(refs[name]));qualified[name]=q
        h.need(q.get('schema')==QUALIFICATION_SCHEMAS[name] and q.get('passed') is True and not q.get('error') and q.get('phone_operations')==0
            and q.get('integration_product',q.get('product'))==b['compiled_app'],'Qualification product differs')
        steps=q.get('stages',q.get('steps',[]))
        h.need(steps and all(x['exit_code']==0 for x in steps)
            and not any(x['name'] in ('compile-product','compile-four-production-sources') for x in steps),'Only fixtures may compile')
        for label,count,assertions in EXPECTED_CASES[name]:check_cases(q,label,count,assertions)
        if name=='mobi_bound':
            h.need(q.get('production_sources_compiled')==0 and q.get('candidate_overlay_not_final_product') is False
                and q.get('model_executions')==0 and q.get('compiled_Run_routes_to_actual_observation_and_bound_bridge') is True
                and q.get('compiled_original_deadline_resampled_before_delegate') is True
                and q.get('action_age_limit_ms')==90000 and q.get('task_lease_ms')==300000
                and q['java']['product']==b['compiled_app']['path'] and not set(q['test_classes'])&set(classes),
                'Mobi gate must use final product and original deadlines')
            h.need(set(q['source_boundary'])==MOBI_BOUNDARIES and all(v is True for v in q['source_boundary'].values()),
                'Mobi source boundary differs')
            integration=q['accepted_history_integration']
            h.need(q.get('actual_product_source_postguard_passed') is True
                and integration.get('actual_product_tested_without_production_recompile') is True
                and integration.get('original248_source_guards_retained') is True
                and integration.get('only_reviewed_three_Session_and_two_Observation_insertions_removed') is True,
                'Mobi actual product source normalization required')
            normalized={r['relative']:(r['removed_insertions'],r['restored_sha256']) for r in integration['exact_normalized_sources']}
            local='src/org/trillionnium/hepta/local/'
            h.need(normalized=={local+'GeneralAppSession.java':(3,HISTORY_SOURCE_PINS[local+'GeneralAppSession.java']['before_sha256']),
                local+'GeneralAppObservation.java':(2,HISTORY_SOURCE_PINS[local+'GeneralAppObservation.java']['before_sha256']),
                local+'MainActivity.java':(0,original[local+'MainActivity.java'])},'Exact Mobi history restoration differs')
            expected_actual={str(source/rel):actual[rel] for rel in [*HISTORY_SOURCE_PINS,local+'MainActivity.java']}
            h.need(len(integration['actual_product_sources'])==5 and
                {r['path']:r['sha256'] for r in integration['actual_product_sources']}==expected_actual,
                'Actual Mobi/helper source closure differs')
        elif name=='accepted_history':
            h.need(q.get('production_sources_compiled')==0 and q.get('candidate_overlay_not_final_product') is False
                and q.get('compiled_actual_call_sites_bound') is True and q.get('model_executions')==0
                and q.get('actual_business_quality_verified') is False
                and q['candidate']['product']==b['compiled_app']['path'],
                'History gate must use final product without a quality claim')
            expected={'accepted_history_has_no_action_or_native_calls','confirmation_and_claims_unchanged',
                'dispatch_implementation_byte_source_unchanged','existing_Observation_exact_after_two_insertions_removed',
                'existing_Session_exact_after_three_insertions_removed','generic_action_policy_unchanged',
                'original_lease_model_deadlines_and_Max20_unchanged'}
            h.need(set(q['source_boundary'])==expected and all(v is True for v in q['source_boundary'].values()),
                'History/Calculator source boundary differs')
            h.need(q['actual_saved_inputs'][0]['sha256']=='7ca42fdba812f668c770c8218a42d46a2db07f634ce24729acea67ae08d2496d',
                'Original247 failed calculator evidence required')
        elif name=='back':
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
            h.need(q.get('production_classes_shadowed') is False,'Production class shadowing forbidden')
            if name in ('normal_retained','retained_join'):h.need(q.get('production_classes_compiled')==0,'Production recompile forbidden')
            if name=='normal_close':h.need(q.get('compiled_entrypoints_verified') is True,'Normal entrypoints unverified')
        if name=='normal_retained':
            for label in ('candidate','candidate-consumer','candidate-business-consumer'):
                run=q[label];origins=run.get('production_origins',{'consumer':run.get('production_origin')})
                h.need(origins and all(v=='file:'+b['compiled_app']['path'] for v in origins.values()),'Normal class origin differs')
            h.need(q['existing-normal-close']['report']==QUALIFICATIONS['normal_close']
                and q['retained-final-join']['report']==QUALIFICATIONS['retained_join'],'Nested report mismatch')
        if name=='retained_join':h.need(q['existing_full_retirement']['report']==QUALIFICATIONS['retirement'],'Retirement report mismatch')
        if name in ('mobi_bound','accepted_history'):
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
            mapped={Path(row['actual']['path']).relative_to(source).as_posix():row for row in inverse['sources']}
            h.need(set(mapped)==set(SOURCE_PINS),'Exactly two Back inverse source inputs required')
            for rel,row in mapped.items():
                p=SOURCE_PINS[rel]
                h.need(row['actual']==dict(path=str(source/rel),bytes=p['bytes'],sha256=p['sha256'])
                    and row['frozen249']['path']==str(BASE/'source'/rel)
                    and row['frozen249']['sha256']==row['restored_sha256']==p['before_sha256']
                    and row['exact_context_hunks']==(7 if rel.endswith('GeneralAppObservation.java') else 2),
                    'Exact source and complete249 restoration required')
        public_refs(q)
    h.need(set(qualified)==set(QUALIFICATIONS),'All affected qualifications required')
    h.need(qualified['accepted_history']['exact_back_inverse']==qualified['mobi_bound']['exact_back_inverse'],
        'Inherited gates must normalize identical complete250 inputs')
    payload=h.zip_map(Path(b['unsigned_apk']['path']))
    old_payload=h.zip_map(Path(BASE_PINS['hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk']['path']))
    natives={k:v for k,v in payload.items() if k.startswith('lib/')}
    h.need(len(natives)==44 and natives==b['native_payload_inventory']==baseline['native_payload_inventory']
        and natives=={k:v for k,v in old_payload.items() if k.startswith('lib/')},'All44 native members must remain identical')
    h.need(payload['classes2.dex']==old_payload['classes2.dex']==b['dependency_dex'],'Dependency DEX changed')
    h.need(set(payload)==set(old_payload) and sorted(n for n in payload if payload[n]!=old_payload[n])==
        ['AndroidManifest.xml','assets/hepta-build-identity.json','classes.dex'],'Extra APK payload change')
    h.need(not any(h.signature_member(n) for n in payload),'Unsigned APK required')
    return ref,b,payload,refs


def main():
    p=argparse.ArgumentParser();p.add_argument('--output',type=Path,required=True);a=p.parse_args()
    a.build_result=WORK/'build-r1/RESULT.json'
    h=module('original_signing_helpers',OLD/'sign240.py','31da8a961dd14ee7c4104b5cab933dc9074170c62efb52b142fd2d8b56dd8c58')
    c=module('original_credential_helpers',OLD/'inject_and_sign240.py','e1f8da2b5f91cb78d17395d934e5f95866970b6b5d80204cf6de28e8979ab38f')
    h.WORK=WORK
    h.need(sys.flags.isolated==1 and not sys.flags.optimize and a.output.parent==WORK and not a.output.exists(),'Fresh signing output required')
    ref,b,payload,qref=verify(a,h)
    for path,size,digest in h.TOOLS.values():h.checked(path,size,digest)
    a.output.mkdir(mode=0o700);(a.output/'tmp').mkdir(mode=0o700)
    report=dict(schema='hepta250.existing-key-sign.v1',passed=False,signed=False,commands=[],build_result=ref,
        qualification=qref,version_code=250,version_name=VERSION,phone_operations=0,model_executions=0,
        signer_invocations=0,secret_disclosed=False,secret_written=False,new_signing_key_created=False,business_verified=False)
    password=None;began=time.monotonic()
    def check(path,prefix):
        h.run_tool(a,report,prefix+'-alignment',[h.TOOLS['zipalign'][0],'-c','-p','4',path])
        badge=h.run_tool(a,report,prefix+'-badging',[h.TOOLS['aapt2'][0],'dump','badging',path]).decode()
        h.need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','250',VERSION)],'APK identity differs')
        perms=h.run_tool(a,report,prefix+'-permissions',[h.TOOLS['aapt2'][0],'dump','permissions',path]).decode()
        h.need('android.permission.INTERNET' not in perms,'Unexpected network permission')
    try:
        unsigned=Path(b['unsigned_apk']['path']);check(unsigned,'unsigned')
        h.put(a.output/'SIGNING-INTENT.json',dict(build=ref,qualification=qref,expected_certificate_sha256=CERT,maximum_signer_invocations=1))
        h.checked(h.KEY,*h.KEY_PIN)
        raw,source=c.checked(c.SOURCE,c.SOURCE_SHA);password,unused=c.credential(raw);raw=None
        certificate=h.run_tool(a,report,'key-certificate',[h.TOOLS['keytool'][0],'-exportcert','-alias',h.ALIAS,
            '-keystore',h.KEY,'-storepass:env','HEPTA_APK_SIGN_PASSWORD'],password)
        h.need(h.sha(certificate)==CERT,'Existing certificate differs');certificate=None
        h.need(verify(a,h)==(ref,b,payload,qref),'Qualified inputs changed before signing')
        signed=a.output/('hepta-local-'+VERSION+'.apk');report['signer_invocations']=1
        h.run_tool(a,report,'sign-once',[h.TOOLS['java'][0],'-cp',h.TOOLS['apksigner'][0],
            'com.android.apksigner.ApkSignerTool','sign','--ks',h.KEY,'--ks-key-alias',h.ALIAS,
            '--ks-pass','env:HEPTA_APK_SIGN_PASSWORD','--key-pass','env:HEPTA_APK_SIGN_PASSWORD',
            '--min-sdk-version','30','--v1-signing-enabled','true','--v2-signing-enabled','true',
            '--v3-signing-enabled','true','--v4-signing-enabled','false','--out',signed,unsigned],password)
        password=None
        cert=h.run_tool(a,report,'signed-certificate',[h.TOOLS['java'][0],'-cp',h.TOOLS['apksigner'][0],
            'com.android.apksigner.ApkSignerTool','verify','--verbose','--print-certs','--min-sdk-version','30',signed]).decode()
        h.need(re.findall(r'Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)',cert)==[CERT],'Signed certificate differs')
        check(signed,'signed')
        h.need(h.zip_map(signed,True)==payload and verify(a,h)==(ref,b,payload,qref),'Signing changed qualified product')
        report.update(passed=True,signed=True,actual_signed_apk=h.file_ref(signed),certificate_sha256=CERT,
            signed_payload_equals_qualified_unsigned=True,qualified_inputs_unchanged=True,
            compiled_app=b['compiled_app'],source_manifest=b['source_manifest'])
    except Exception as error:
        report.update(error_type=type(error).__name__,error='Public identity, credential flow or signing failed; preserve this run.')
    finally:password=None
    report['duration_seconds']=time.monotonic()-began
    h.put(a.output/'RESULT.json',report)
    print(json.dumps(dict(passed=report['passed'],signed=report['signed'],result=h.file_ref(a.output/'RESULT.json'),
        apk=report.get('actual_signed_apk'),error=report.get('error'))),flush=True)
    return 0 if report['passed'] else 1

if __name__=='__main__':raise SystemExit(main())
