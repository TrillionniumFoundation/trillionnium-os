#!/usr/bin/env python3
"""Fixed248 product and affected gates; unchanged existing-key signing flow from executed247."""
import argparse,hashlib,importlib.util,json,os,re,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
WORK=Path(__file__).resolve().parent
OLD=Path('/home/qq/hepta-cont81-integrated240-candidate-r2')
BASE=Path('/home/qq/hepta-2817368e-integrated247-r3/build-r1')
VERSION='0.248.0-geniex013-bg-actions'
QUALIFICATIONS={'normal_retained': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product248-r2/RESULT.json', 'bytes': 57432, 'sha256': 'de1a13d215be4b7c2cf12e99fb7f41a7ec7b6d94425c18be49ff09df4017d24b'}, 'mobi_bound': {'path': '/home/qq/hepta-2817368e-mobi-general248-r2/whole-product248-r2-r1/RESULT.json', 'bytes': 18640, 'sha256': '77c9cf7236897e06aa1d53d0db08f72b5389e528049593fb532ec2ce8d1aae7d'}, 'normal_close': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product248-r2/existing-normal-close/RESULT.json', 'bytes': 54694, 'sha256': '5ac7dd3662efcf8daf9e0e478d1777e078134fdcc5cbf17a61e26cb1785bcbc5'}, 'retained_join': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product248-r2/retained-final-join/RESULT.json', 'bytes': 18400, 'sha256': '9037cfaf32c5e064b91c9ff288e9f646143a99a13581e1dc96b9604dec9f09a6'}, 'retirement': {'path': '/home/qq/hepta-2817368e-normal-stale-after246-r1/whole-product248-r2/retained-final-join/existing-full-retirement/RESULT.json', 'bytes': 30161, 'sha256': '587029ef6e26189fa7b07745342c6f33aedb371825769af3734b84260dc11ba1'}}
QUALIFICATION_SCHEMAS={'normal_retained': 'hepta.normal-stale-read-replacement-regression.v1', 'mobi_bound': 'hepta248.general-mobi-host-regression.v1', 'normal_close': 'hepta.general-normal-close-budget-regression.v1', 'retained_join': 'hepta.retained-final-current-join-regression.v1', 'retirement': 'hepta.retirement-first-claim-regression.v1'}
EXPECTED_CASES={'normal_retained': [('baseline246', 1, 19), ('candidate', 16, 219), ('baseline247-consumer', 1, 3), ('candidate-consumer', 20, 21), ('baseline247-business-consumer', 1, 3), ('candidate-business-consumer', 9, 11)], 'mobi_bound': [('baseline', 2, 9), ('java', 26, 133), ('selector', 22, 104), ('explicit', 17, 53), ('routing_consumers', 51, 64)], 'normal_close': [('baseline244', 2, 17), ('normal-general245', 12, 68), ('existing-exceptional-budget', 10, 87)], 'retained_join': [('baseline247', 3, 33), ('candidate', 12, 171)], 'retirement': [('baseline242', 4, 39), ('candidate', 35, 469), ('existing-retained', 30, 414), ('existing-profile', 47, 449), ('foreign-combination-baseline243', 2, 107), ('foreign-combination-candidate', 14, 1064), ('retirement-budget', 10, 87)]}
BUILD_PIN={'path': '/home/qq/hepta-2817368e-integrated248-r2/build-r1/RESULT.json', 'bytes': 74096, 'sha256': '5ea86163c7403b45fb35dededf8f217063f82cd120c3fb04ffc30edc06ad04d2'}
SUPPORT={'REFS.json': {'path': '/home/qq/hepta-2817368e-integrated248-r2/REFS.json', 'bytes': 11897, 'sha256': 'd2c560b83d6376f9bd0b7667f11814eea7663cec5f5588c85604723779fd6c13'}, 'build248.py': {'path': '/home/qq/hepta-2817368e-integrated248-r2/build248.py', 'bytes': 30051, 'sha256': '4446800033939f772b77a22ecc5c2b6f03da04fce1d1f6ef0744315bf3b2c935'}, 'CANDIDATE-MANIFEST.json': {'path': '/home/qq/hepta-2817368e-integrated248-r2/CANDIDATE-MANIFEST.json', 'bytes': 5466, 'sha256': 'bda9a5b6c2a96864c3ad1b6c042e9bb03093e0e6272b5c4c5c628e2d03cb167d'}, 'SOURCE-BOUNDARIES.json': {'path': '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', 'bytes': 16655, 'sha256': 'e029fde2cad4e5c841d7155dd793289c3fc80200a97040cba4e0354a89dfb2e5'}, 'STAGING.json': {'path': '/home/qq/hepta-2817368e-integrated248-r2/STAGING.json', 'bytes': 2712, 'sha256': '58821da3e5d0d0ee51acc2cc4cf5f1a01eeac5ee13ea6194f1edb933e043b328'}, 'STAGING-PRODUCER.py': {'path': '/home/qq/hepta-2817368e-integrated248-r2/STAGING-PRODUCER.py', 'bytes': 2701, 'sha256': '4991ebaba14c77db7f036d674e60f4d10caa590a075360b5f68e215c099e4f17'}, 'MINIMUM-DEPENDENCIES.json': {'path': '/home/qq/hepta-2817368e-integrated248-r2/MINIMUM-DEPENDENCIES.json', 'bytes': 4739, 'sha256': 'd8c6e1f5703dbb7b693ac5abd7fcffb99fce535166133aff2aa5c3a5cba946e5'}}
BASE_PINS={'RESULT.json': {'path': '/home/qq/hepta-2817368e-integrated247-r3/build-r1/RESULT.json', 'bytes': 88857, 'sha256': '6f1f2efbc8aaea78e7748fabaef67d30104f262f64ebc0a3d1ac0f62db79d732'}, 'SOURCE-MANIFEST.json': {'path': '/home/qq/hepta-2817368e-integrated247-r3/build-r1/SOURCE-MANIFEST.json', 'bytes': 224847, 'sha256': '36c5b469cc7f3152739554b0c959d410b657808cfb0c8bc69a4c0412cbe0e793'}, 'compiled-app.jar': {'path': '/home/qq/hepta-2817368e-integrated247-r3/build-r1/compiled-app.jar', 'bytes': 5181382, 'sha256': '384a2c82b2ba8df5e56c464f2ad5e7f00595d3cc68b1952e00b8eb82bec5cbd8'}, 'hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk': {'path': '/home/qq/hepta-2817368e-integrated247-r3/build-r1/hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk', 'bytes': 48026239, 'sha256': 'a678c153224b4312330a09e4bf298b3d5e1587d5c533ef52efd21c610bf86f66'}}
SOURCE_PINS={'src/org/trillionnium/hepta/background/NormalCleanupReadEvidence.java': {'bytes': 7128, 'sha256': '16ef7ac4ad4922b2453b494e7e469bbf4b999e6487951ba5f97b2e9ffc1adf2d', 'before_sha256': None}, 'src/org/trillionnium/hepta/background/ProfileOwnedTask.java': {'bytes': 233528, 'sha256': '6c3d17aade09b9d5927b661d829f2b4e05cc3403c934f8e5feaf37947c474c9e', 'before_sha256': 'f892049dc2824a307647dbddd422890154e65b9200e3a0bb08423fa7f3849705'}, 'src/org/trillionnium/hepta/background/PublicProfileBusinessAbsenceRecovery.java': {'bytes': 318391, 'sha256': 'c516d90620a2dcc2e8d3d5c257eb9954bf6effd57d508d9e1c7580b1581f9c11', 'before_sha256': '48fb7f856e841ffcca7e39cb20d73b68d4dccf38e4635b1bbefebd2ab3e5655f'}, 'src/org/trillionnium/hepta/local/BackgroundSession.java': {'bytes': 196457, 'sha256': 'cc29979114d23c577b768d96d833a001aa3225a2c95f3b95d3fa3ade60f12bb4', 'before_sha256': '151bb97e297866603b24c105ba6728b6880e7b12801a8427b1c38d16e0a19b5d'}, 'src/org/trillionnium/hepta/local/GeneralAppSession.java': {'bytes': 55570, 'sha256': '7535bbaf744668a3b889dc3d5fa9ed15a70c972b1ec51dfa075ac815dbf9f53a', 'before_sha256': '139f43b8f2fdffc653c33d994a3c87785f998bdd8803fbd82c52aff011ab02f8'}, 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': {'bytes': 68369, 'sha256': 'a1e7d8a2db489c2133625aa4a6bbc8e955de43836278d0544e4b8b293de28268', 'before_sha256': '8918e92fc4e727463c0f381848a2eabc7704b912ad0f88767e627cdca0b99135'}, 'src/org/trillionnium/hepta/local/MainActivity.java': {'bytes': 154090, 'sha256': 'bbc24535a8151abaf58cccc415706c80865baff7d55e33c00ebf18b9e2cdefd6', 'before_sha256': '674727b3a41bd9d1a472c5ce93091b862579a1cd3cb692f9029bd6207e0dea16'}}
CERT='202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5'
PRIOR_SIGNER={'path': '/home/qq/hepta-2817368e-integrated247-r3/sign247.py', 'bytes': 23777, 'sha256': '7977afb3109757b9fffe9492fe340fb86b8e8e696ca0c62910ecb18cd767f23d'}
REQUIRED_BUILD_FLAGS=['full_java_compilation', 'source_postguard_passed', 'builder_input_postguard_passed', 'dependency_dex_unchanged', 'no_internet_permission', 'frozen247_unchanged', 'native_payload_unchanged', 'model_pins_unchanged', 'retained_final_current_join', 'normal_stale_once_full_read', 'mobi_bound_observation_routing', 'session248_exact_replacements_on247', 'session_action_lifecycle_source_unchanged', 'observation248_dispatch_exactly247', 'observation_dispatch_and_equality_unchanged']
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
    h.need(a.build_result==Path(BUILD_PIN['path']) and WORK==a.build_result.parent.parent,'Fixed248 build required')
    ref=pinned(BUILD_PIN);b=json.loads(h.read_ref(ref))
    h.need(b.get('schema')=='hepta248.complete-source-build.v1' and b.get('passed') is True
        and b.get('version_code')==248 and b.get('version_name')==VERSION
        and b.get('java_sources')==386 and b.get('java_classes')==1754
        and b.get('unchanged_native_members')==44 and b.get('changed_native_member_count')==0
        and b.get('signed') is False and b.get('installed') is False
        and b.get('phone_operations')==0 and b.get('model_executions')==0
        and all(b.get(k) is True for k in REQUIRED_BUILD_FLAGS),'Exact complete248 build required')
    h.need([x['exit_code'] for x in b['steps']]==[0]*9,'Complete build command failure')
    for key in ('builder_source','runtime_module_image','candidate_manifest','source_boundaries','compiled_app',
            'unsigned_apk','source_manifest','baseline_source_manifest','changed_class_inventory','build_identity'):
        pinned(b[key])
    review=load(SUPPORT['REFS.json']);candidate=load(SUPPORT['CANDIDATE-MANIFEST.json'])
    h.need(review.get('passed') is True and review.get('production_frozen') is True
        and review['compiled_app']==b['compiled_app'] and review['unsigned_apk']==b['unsigned_apk']
        and candidate.get('base')==BASE_PINS and len(candidate['patches'])==7,'Reviewed248 closure differs')
    for row in BASE_PINS.values():pinned(row)
    baseline=load(BASE_PINS['RESULT.json']);original=load(BASE_PINS['SOURCE-MANIFEST.json'])
    h.need(baseline.get('passed') is True and baseline.get('version_code')==247
        and len(original)==1519 and h.source_map(BASE/'source')==original,'Frozen247 source changed')
    actual=load(b['source_manifest']);source=a.build_result.parent/'source'
    h.need(len(actual)==1520 and h.source_map(source)==actual,'Complete production source changed')
    h.need({r['relative']:{k:r[k] for k in ('bytes','sha256','before_sha256')} for r in candidate['patches']}==SOURCE_PINS,
        'Exactly seven reviewed patches required')
    h.need(sorted(n for n in set(original)|set(actual) if original.get(n)!=actual.get(n))==sorted(['AndroidManifest.xml',*SOURCE_PINS]),
        'Undeclared source/resource/native/model change')
    for row in candidate['patches']:
        rel=row['relative'];p=SOURCE_PINS[rel]
        h.need(original.get(rel)==p['before_sha256'] and actual[rel]==p['sha256'],'Source preimage changed')
        for path in (Path(row['source']),WORK/'patches-r1'/rel,source/rel):h.checked(path,p['bytes'],p['sha256'])
    h.need(h.source_map(WORK/'patches-r1')=={k:v['sha256'] for k,v in SOURCE_PINS.items()},'Patch set changed')
    builder=module('reviewed248_public_builder',WORK/'build248.py',SUPPORT['build248.py']['sha256'])
    boundary={};builder.verify_session_routing_change(source,Path(b['compiled_app']['path']),boundary)
    h.need(all(boundary.get(k) is True for k in ('session248_exact_replacements_on247',
        'session_action_lifecycle_source_unchanged','observation248_dispatch_exactly247')),'Action boundary differs')
    classes=h.zip_map(Path(b['compiled_app']['path']));old_classes=h.zip_map(BASE/'compiled-app.jar')
    changed=sorted(n for n in set(classes)|set(old_classes) if classes.get(n)!=old_classes.get(n))
    families=sorted(rel[4:-5] for rel in SOURCE_PINS)
    h.need(len(classes)==1754 and len(old_classes)==1750 and len(changed)==58
        and changed==b['changed_classes'] and b['allowed_changed_families']==families
        and all(n.endswith('.class') and n[:-6].split('$',1)[0] in families for n in changed),'Unreviewed compiled class changed')
    inventory=load(b['changed_class_inventory'])
    h.need(inventory['compiled']==b['compiled_app'] and inventory['baseline']==BASE_PINS['compiled-app.jar']
        and inventory['current_count']==1754 and inventory['baseline_count']==1750
        and inventory['unchanged_class_count']==1696 and inventory['allowed_changed_families']==families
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
        h.need(q.get('schema')==QUALIFICATION_SCHEMAS[name] and q.get('passed') is True and q.get('phone_operations')==0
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
        public_refs(q)
    h.need(set(qualified)==set(QUALIFICATIONS),'All affected qualifications required')
    payload=h.zip_map(Path(b['unsigned_apk']['path']))
    old_payload=h.zip_map(Path(BASE_PINS['hepta-local-0.247.0-geniex013-bg-actions-unsigned.apk']['path']))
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
    report=dict(schema='hepta248.existing-key-sign.v1',passed=False,signed=False,commands=[],build_result=ref,
        qualification=qref,version_code=248,version_name=VERSION,phone_operations=0,model_executions=0,
        signer_invocations=0,secret_disclosed=False,secret_written=False,new_signing_key_created=False,business_verified=False)
    password=None;began=time.monotonic()
    def check(path,prefix):
        h.run_tool(a,report,prefix+'-alignment',[h.TOOLS['zipalign'][0],'-c','-p','4',path])
        badge=h.run_tool(a,report,prefix+'-badging',[h.TOOLS['aapt2'][0],'dump','badging',path]).decode()
        h.need(re.findall("(?m)^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badge)==[('org.trillionnium.hepta.local','248',VERSION)],'APK identity differs')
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
