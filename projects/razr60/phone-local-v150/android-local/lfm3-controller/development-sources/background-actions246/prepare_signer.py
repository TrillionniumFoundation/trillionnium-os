"""Bind the existing signing flow to complete246 and all actual product gates."""
from pathlib import Path
import ast,hashlib,json

root=Path(__file__).resolve().parent
binding=json.loads((root/'SIGNING-BINDING.json').read_text())
names={'windows','home','launch','retirement','normal_close','observation','selector','draw','alias'}
assert set(binding['qualifications'])==names
assert binding['alias_expected']=={'baseline245':{'cases':4,'assertions':24},
    'alias-pm':{'cases':31,'assertions':67},'alias-lifecycle':{'cases':52,'assertions':502},
    'alias-foreign-combination':{'cases':16,'assertions':1212}}
source=(root.parent/'integration245/sign245.py').read_text()
source=source.replace("VERSION='0.245.0-geniex013-bg-actions'","VERSION='0.246.0-geniex013-bg-actions'")
lines=source.splitlines()
for i,line in enumerate(lines):
    if line.startswith('QUALIFICATIONS='):lines[i]='QUALIFICATIONS='+repr(binding['qualifications'])
    if line.startswith('BUILD_SHA256='):lines[i]='BUILD_SHA256='+repr(binding['build_sha256'])
source='\n'.join(lines)+'\n'
source=source.replace("b.get('version_code')==245","b.get('version_code')==246")
old="        and b.get('selector_inlined_system_only') is True"
new="""        and b.get('selector_inlined_system_only') is False
        and b.get('session_routing_source_change_reviewed') is True
        and b.get('session_action_lifecycle_source_unchanged') is True
        and b.get('explicit_named_target_resolution') is True and b.get('missing_ax_nodes_stale') is True"""
assert source.count(old)==1;source=source.replace(old,new)
source=source.replace('Complete245 build required','Complete246 build required')
source=source.replace("q.get('schema')=='hepta.final-product-wm-home-regression.v1'",
    "q.get('schema')=='hepta.final-product-'+scope+'-regression.v1'")
source=source.replace("q.get('live_cleanup_proof') is False and q.get('scope')==scope",
    "q.get('live_cleanup_proof') is False and set(q['regressions'])=={scope} and set(q['class_origins'])=={scope}")
source=source.replace("q.get('schema')=='hepta.actual-product-root-freshness-regression.v1'",
    "q.get('schema')=='hepta.actual-product-missing-ax-node-regression.v2'")
source=source.replace("q.get('session_source_unchanged') is True","q.get('session_observation_loop_unchanged') is True")
source=source.replace("run.get('cases')==10 and run.get('assertions')==20","run.get('cases')==17 and run.get('assertions')==33")
start=source.index("        elif name=='selector':")
end=source.index("        else:\n            raise RuntimeError('Unexpected qualification family')",start)
branches='''        elif name=='selector':
            h.need(q.get('schema')=='hepta246.explicit-target-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0 and q.get('model_executions')==0
                and q.get('product')==b['compiled_app'] and q.get('production_sources_compiled')==0
                and q.get('candidate_overlay_not_final_product') is False
                and q.get('compiled_explicit_branch_before_original_model_request') is True,
                'Explicit selection regression must bind complete product and actual Session')
            boundary=q['source_boundary']
            h.need(set(boundary)=={'DispatchGate_DispatchClaim_Operation_unchanged','awaitConfirmation_to_eof_unchanged',
                'explicit_before_selector_request','fresh_catalogue_resolve_before_explicit_evidence',
                'original_model_selector_body_unchanged','run_loop_dispatch_cleanup_terminal_fields_unchanged'}
                and all(value is True for value in boundary.values()),'Explicit routing source boundary differs')
            for key,cases,assertions in (('java',17,53),('old_selector',22,104),('consumer',51,64)):
                run=q[key]
                h.need(run.get('passed') is True and run.get('cases')==cases and run.get('assertions')==assertions
                    and run.get('phone_operations')==0 and run.get('model_executions')==0,
                    'Explicit selection regression cases differ')
            manifest=json.loads(h.read_ref(q['manifest']))
            h.need(manifest.get('schema')=='hepta246.explicit-target-candidate.v1','Explicit source manifest differs')
            for key in ('sources','consumers','original_sources'):
                for item in manifest[key]:h.read_ref(item)
            h.read_ref(manifest['patch']);h.read_ref(manifest['producer'])
            for item in q['saved_inputs']+q['consumer']['saved245_actual_inputs']:h.read_ref(item)
        elif name=='draw':
            h.need(q.get('schema')=='hepta.wm-animation-prefix-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('live_cleanup_proof') is False and q.get('production_recompiled') is False
                and q.get('production_classes_shadowed_by_fixture') is False
                and q.get('product_before')==b['compiled_app'] and q.get('product_after')==b['compiled_app'],
                'Window draw regression must bind unchanged complete product')
            for label,cases,assertions in (('baseline',4,16),('candidate',29,68)):
                run=q['runs'][label]
                h.need(run.get('cases')==cases and run.get('assertions')==assertions,'Window draw cases differ')
                h.read_ref(run['class_load_log'])
            origins=q['runs']['candidate']['class_origin_checks']
            h.need(len(origins)==4 and all(x['origin']==b['compiled_app']['path'] for x in origins),
                'Window draw class origins differ')
        elif name=='alias':
            h.need(q.get('schema')=='hepta.launcher-alias-combined-host-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('integration_product')==b['compiled_app']
                and q.get('production_classes_shadowed') is False
                and not any(x['name']=='compile-product' for x in q['stages']),
                'Alias combined regression must bind complete product without production replacement')
            for label,expected in ALIAS_EXPECTED.items():
                run=q[label]
                count=len(run['cases']) if isinstance(run.get('cases'),list) else run.get('cases')
                h.need(run.get('passed') is True and count==expected['cases']
                    and run.get('assertions')==expected['assertions'],'Alias regression cases differ: '+label)
'''
source=source[:start]+branches+source[end:]
anchor="CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'"
assert source.count(anchor)==1
source=source.replace(anchor,anchor+'\nALIAS_EXPECTED='+repr(binding['alias_expected']))
source=source.replace("set(refs)==set(['home', 'launch', 'normal_close', 'observation', 'retirement', 'selector', 'windows'])",
    'set(refs)==set('+repr(sorted(names))+')')
source=source.replace("schema='hepta245.existing-key-sign.v1'","schema='hepta246.existing-key-sign.v1'")
source=source.replace('version_code=245,version_name=VERSION','version_code=246,version_name=VERSION')
source=source.replace("[('org.trillionnium.hepta.local','245',VERSION)]","[('org.trillionnium.hepta.local','246',VERSION)]")
ast.parse(source)
(root/'sign246.py').write_text(source)
print(json.dumps(dict(bytes=len(source.encode()),sha256=hashlib.sha256(source.encode()).hexdigest(),qualifications=len(names))))
