#!/usr/bin/env python3
import argparse,hashlib,importlib.util,json,os,re,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
WORK=Path(__file__).resolve().parent
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2')
VERSION='0.246.0-geniex013-bg-actions'
QUALIFICATIONS={'launch': {'path': '/home/qq/hepta-2817368e-product246-root-gates-r1/launch/RESULT.json', 'bytes': 2621, 'sha256': 'ad41f4c70ae107b648f4f098cae4149ee25d6db6b8dba54df8e4f5148827bf3a'}, 'observation': {'path': '/home/qq/hepta-2817368e-product246-root-gates-r1/observation/RESULT.json', 'bytes': 3626, 'sha256': 'd697fe6b47201457877ab08cfa2b99a486eab91e1523a2f8f364b3faad570e54'}, 'selector': {'path': '/home/qq/hepta-2817368e-explicit246-r1/product246-r1/RESULT.json', 'bytes': 12581, 'sha256': '011ddce0426453bc74e932170c3c3fc5c7ead3a307050ba6596667db41b1ae4c'}, 'windows': {'path': '/home/qq/hepta-2817368e-product246-wm-home-r1/product246-r1/WM-RESULT.json', 'bytes': 11778, 'sha256': '0523fdee598bc72a9eb33984ba85919e88b23ef740153cb01f4a6d31a0f545d1'}, 'home': {'path': '/home/qq/hepta-2817368e-product246-wm-home-r1/product246-r1/HOME-RESULT.json', 'bytes': 15017, 'sha256': '996710a9cd854a8fbeb7e1490cb034d72e32cb67bdb9978bb9015b2fd55c5b41'}, 'alias': {'path': '/home/qq/hepta-2817368e-alias-after245-r1/whole-product246-alias-r1/RESULT.json', 'bytes': 25411, 'sha256': 'b5405be4b986997f94a2f466d81a554acab60a56445b315af10e20c7dda4ea79'}, 'draw': {'path': '/home/qq/hepta-2817368e-shopping245-draw-fix-r1/whole-product246-draw-r1/RESULT.json', 'bytes': 12836, 'sha256': '4c458fcdcd9a3a139ac5fe03f89555c224e2fac77bc443470d1488eebf0468ff'}, 'normal_close': {'path': '/home/qq/hepta-2817368e-normal-cleanup245-r1/whole-product246-normal-r1/RESULT.json', 'bytes': 37835, 'sha256': '26b2d46a2f41c8d71212876dd46bf2f452a0f67d417e19fe93dfebf08fdb1e3d'}, 'retirement': {'path': '/home/qq/hepta-2817368e-preleaf-cleanup-r1/whole-product246-retirement-r1/RESULT.json', 'bytes': 29481, 'sha256': '57a6b97ef0769506fc451d3ab45fdcb142db4bc7a41fb636fa481d9089a3dce5'}}
BUILD_SHA256='415ade359ab13d8f7c2f5e68c26bdd5e5e089a219c45b134ba3f4d9ae29af9b5'
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
ALIAS_EXPECTED={'baseline245': {'cases': 4, 'assertions': 24}, 'alias-pm': {'cases': 31, 'assertions': 67}, 'alias-lifecycle': {'cases': 52, 'assertions': 502}, 'alias-foreign-combination': {'cases': 16, 'assertions': 1212}}
def module(name,path,pin):
    if hashlib.sha256(path.read_bytes()).hexdigest()!=pin:raise RuntimeError('Existing helper changed')
    spec=importlib.util.spec_from_file_location(name,path)
    value=importlib.util.module_from_spec(spec);spec.loader.exec_module(value);return value

def verify(a,h):
    ref=h.file_ref(a.build_result)
    h.need(ref['sha256']==BUILD_SHA256,'Reviewed build differs')
    b=json.loads(h.read_ref(ref))
    h.need(b.get('passed') is True and b.get('version_code')==246 and b.get('version_name')==VERSION
        and b.get('full_java_compilation') is True and b.get('java_sources')==385
        and b.get('java_classes')==1745 and b.get('independent_home_display_absence') is True
        and b.get('preleaf_retirement_binding') is True and b.get('fresh_retained_foreign_join') is True
        and b.get('launch_request_budget_ms')==9500 and b.get('exceptional_general_profile_cleanup_ms')==5000
        and b.get('general_normal_cleanup_ms')==5000 and b.get('general_close_request_ms')==7000
        and b.get('selector_prompt_semantic_projection') is True and b.get('root_stale_owner_distinguished') is True
        and b.get('selector_inlined_system_only') is False
        and b.get('session_routing_source_change_reviewed') is True
        and b.get('session_action_lifecycle_source_unchanged') is True
        and b.get('explicit_named_target_resolution') is True and b.get('missing_ax_nodes_stale') is True
        and b.get('background_window_identity_corrected') is True and b.get('source_postguard_passed') is True
        and b.get('builder_input_postguard_passed') is True and b.get('dependency_dex_unchanged') is True,
        'Complete246 build required')
    refs={}
    for name,pin in QUALIFICATIONS.items():
        qref=h.checked(Path(pin['path']),pin['bytes'],pin['sha256'])
        q=json.loads(h.read_ref(qref));refs[name]=qref
        if name in ('windows','home'):
            scope='wm' if name=='windows' else 'home'
            h.need(q.get('schema')=='hepta.final-product-'+scope+'-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('live_cleanup_proof') is False and set(q['regressions'])=={scope} and set(q['class_origins'])=={scope}
                and q.get('production_sources_compiled_or_shadowed') is False
                and q.get('product')==b['compiled_app'] and q.get('production_class_count')==b['java_classes'],
                'WM/HOME regression must bind exact complete product')
            origins=q['class_origins'][scope]
            h.need(len(origins)==(3 if scope=='wm' else 6)
                and all(x['origin']==b['compiled_app']['path'] for x in origins),'WM/HOME class origins differ')
            result=q['regressions'][scope]
            if scope=='wm':
                h.need(result.count('PASS ')==15 and 'RESULT mode=candidate cases=15 assertions=34 phone_operations=0 live_cleanup_proof=false' in result,
                    'WM regression cases differ')
            else:
                h.need(result.get('passed') is True and result.get('failures')==0
                    and result.get('cases')==28 and result.get('assertions')==50
                    and result.get('Binder_DM_target_clock_are_synthetic') is True
                    and result.get('production_jar')==b['compiled_app']['path']
                    and len(result['results'])==28 and all(x['passed'] is True for x in result['results']),
                    'HOME regression cases differ')
        elif name=='launch':
            h.need(q.get('schema')=='hepta.actual-product-launch-budget-regression.v1'
                and q.get('status')=='PASS' and q['product']==b['compiled_app']
                and q.get('production_classes_compiled')==0 and q.get('phone_actions')==0
                and q.get('compiled_launch_budget_ms')==9500 and q.get('compiled_create_budget_ms')==7000
                and q.get('rpc_max_ms')==10000 and q.get('transport_max_ms')==10500
                and q['runtime'].get('status')=='PASS','Launch regression must bind exact product')
            h.read_ref(q['product']);h.read_ref(q['source'])
        elif name=='retirement':
            h.need(q.get('schema')=='hepta.retirement-first-claim-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('production_classes_shadowed') is False
                and q.get('integration_product')==b['compiled_app'],
                'Retirement regression must bind complete product without production recompilation')
            h.need(not any(x['name']=='compile-product' for x in q['stages']),
                'Final retirement regression may compile only fixtures')
        elif name=='normal_close':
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
            h.need(q.get('schema')=='hepta.actual-product-missing-ax-node-regression.v2'
                and q.get('status')=='PASS' and q.get('product')==b['compiled_app']
                and q.get('production_classes_compiled')==0
                and q.get('dispatch_byte_source_unchanged') is True
                and q.get('session_observation_loop_unchanged') is True
                and q.get('original_task_lease_unchanged') is True and q.get('max_session_rounds')==20,
                'Root freshness regression must bind exact product and unchanged dispatch')
            run=q['runtime']
            h.need(run.get('status')=='PASS' and run.get('cases')==17 and run.get('assertions')==33
                and run.get('phone_actions')==0 and run.get('model_calls')==0
                and run.get('product_jar')==b['compiled_app']['path'],'Root freshness runtime differs')
            for key in ('source','session_source','baseline_source','baseline_session_source'):h.read_ref(q[key])
        elif name=='selector':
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
        else:
            raise RuntimeError('Unexpected qualification family')
        def read_qualification_input(item):
            path=Path(item['path'])
            if not path.is_absolute():
                report_dir=Path(qref['path']).parent
                h.need(name=='retirement' and path.parts and path.parts[0]==report_dir.name
                    and '..' not in path.parts,'Unbound relative qualification input')
                path=report_dir.parent/path
                item=dict(item,path=str(path))
            return h.read_ref(item)
        for item in q.get('inputs',[]):read_qualification_input(item)
        for step in q.get('steps',q.get('stages',[])):
            h.need(step['exit_code']==0,'Qualification command failed')
            read_qualification_input(step['stdout']);read_qualification_input(step['stderr'])
    h.need(set(refs)==set(['alias', 'draw', 'home', 'launch', 'normal_close', 'observation', 'retirement', 'selector', 'windows']),'All reviewed qualification families required')
    h.read_ref(b['compiled_app']);h.read_ref(b['unsigned_apk'])
    h.need(h.source_map(a.build_result.parent/'source')==json.loads(h.read_ref(b['source_manifest'])),'Source changed')
    payload=h.zip_map(Path(b['unsigned_apk']['path']))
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
    report=dict(schema='hepta246.existing-key-sign.v1',passed=False,signed=False,commands=[],build_result=ref,
        qualification=qref,version_code=246,version_name=VERSION,phone_operations=0,model_executions=0,
        signer_invocations=0,secret_disclosed=False,secret_written=False,new_signing_key_created=False,business_verified=False)
    password=None;began=time.monotonic()
    def check(path,prefix):
        h.run_tool(a,report,prefix+'-alignment',[h.TOOLS['zipalign'][0],'-c','-p','4',path])
        badge=h.run_tool(a,report,prefix+'-badging',[h.TOOLS['aapt2'][0],'dump','badging',path]).decode()
        h.need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','246',VERSION)],'APK identity differs')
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

