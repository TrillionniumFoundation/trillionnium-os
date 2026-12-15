#!/usr/bin/env python3
import argparse,hashlib,importlib.util,json,os,re,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
WORK=Path(__file__).resolve().parent
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2')
VERSION='0.245.0-geniex013-bg-actions'
QUALIFICATIONS={'launch': {'path': '/home/qq/hepta-2817368e-product245-root-gates-r1/launch/RESULT.json', 'bytes': 2621, 'sha256': '08105ef18a87e25862ebc9f75b3d43adba7d0ef9d2790fd3bc4220c2f4895bac'}, 'observation': {'path': '/home/qq/hepta-2817368e-product245-root-gates-r1/observation/RESULT.json', 'bytes': 3070, 'sha256': 'b4bc2fdae5c74b371038dd8796bdff54a26d1b5e45ac79d6d6ea638d073b0879'}, 'selector': {'path': '/home/qq/hepta-2817368e-selector245-r1/product245-r3/RESULT.json', 'bytes': 8268, 'sha256': '3826a16d7c53a92e380fa43db00f3691eefe32df57a02518acf5324ef3899273'}, 'windows': {'path': '/home/qq/hepta-2817368e-product244-wm-home-r1/product245-r3/WM-RESULT.json', 'bytes': 11295, 'sha256': '6d6dc49ef20c01482f54eeb4cc38556606c8d0183baa8fe8db376e484fb008b3'}, 'home': {'path': '/home/qq/hepta-2817368e-product244-wm-home-r1/product245-r3/HOME-RESULT.json', 'bytes': 14540, 'sha256': 'a3b9c6ac587f203f9541b5c99f00a6b2cfb604f540c6117fea482351eed092e8'}, 'normal_close': {'path': '/home/qq/hepta-2817368e-normal-cleanup245-r1/whole-product245-r3/RESULT.json', 'bytes': 37751, 'sha256': 'a987c09303df87d6ec766018cf4f74aaddac61da933454993e5b1520a94b6816'}, 'retirement': {'path': '/home/qq/hepta-2817368e-normal-cleanup245-r1/whole-product245-retirement-r3/RESULT.json', 'bytes': 29515, 'sha256': 'c23672f4f58c99434c0f935199a28ee35a3b94ce4f4f47e270e57a5790d84b7c'}}
BUILD_SHA256='6379499a24e9698451976742dd9a63064b8277e1ebe86cb954f302e91d0f1b14'
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
def module(name,path,pin):
    if hashlib.sha256(path.read_bytes()).hexdigest()!=pin:raise RuntimeError('Existing helper changed')
    spec=importlib.util.spec_from_file_location(name,path)
    value=importlib.util.module_from_spec(spec);spec.loader.exec_module(value);return value

def verify(a,h):
    ref=h.file_ref(a.build_result)
    h.need(ref['sha256']==BUILD_SHA256,'Reviewed build differs')
    b=json.loads(h.read_ref(ref))
    h.need(b.get('passed') is True and b.get('version_code')==245 and b.get('version_name')==VERSION
        and b.get('full_java_compilation') is True and b.get('java_sources')==385
        and b.get('java_classes')==1745 and b.get('independent_home_display_absence') is True
        and b.get('preleaf_retirement_binding') is True and b.get('fresh_retained_foreign_join') is True
        and b.get('launch_request_budget_ms')==9500 and b.get('exceptional_general_profile_cleanup_ms')==5000
        and b.get('general_normal_cleanup_ms')==5000 and b.get('general_close_request_ms')==7000
        and b.get('selector_prompt_semantic_projection') is True and b.get('root_stale_owner_distinguished') is True
        and b.get('selector_inlined_system_only') is True
        and b.get('background_window_identity_corrected') is True and b.get('source_postguard_passed') is True
        and b.get('builder_input_postguard_passed') is True and b.get('dependency_dex_unchanged') is True,
        'Complete245 build required')
    refs={}
    for name,pin in QUALIFICATIONS.items():
        qref=h.checked(Path(pin['path']),pin['bytes'],pin['sha256'])
        q=json.loads(h.read_ref(qref));refs[name]=qref
        if name in ('windows','home'):
            scope='wm' if name=='windows' else 'home'
            h.need(q.get('schema')=='hepta.final-product-wm-home-regression.v1'
                and q.get('passed') is True and q.get('phone_operations')==0
                and q.get('live_cleanup_proof') is False and q.get('scope')==scope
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
    h.need(set(refs)==set(['home', 'launch', 'normal_close', 'observation', 'retirement', 'selector', 'windows']),'All reviewed qualification families required')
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
    report=dict(schema='hepta245.existing-key-sign.v1',passed=False,signed=False,commands=[],build_result=ref,
        qualification=qref,version_code=245,version_name=VERSION,phone_operations=0,model_executions=0,
        signer_invocations=0,secret_disclosed=False,secret_written=False,new_signing_key_created=False,business_verified=False)
    password=None;began=time.monotonic()
    def check(path,prefix):
        h.run_tool(a,report,prefix+'-alignment',[h.TOOLS['zipalign'][0],'-c','-p','4',path])
        badge=h.run_tool(a,report,prefix+'-badging',[h.TOOLS['aapt2'][0],'dump','badging',path]).decode()
        h.need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','245',VERSION)],'APK identity differs')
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

