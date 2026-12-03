#!/usr/bin/env python3
"""Package exact existing HOST consumer source and actual evidence, without phone IO."""
from pathlib import Path
import base64, hashlib, json, zipfile

HERE = Path(__file__).resolve().parents[1]
W = HERE.parents[1]
REMOTE = '/home/qq/hepta-ctrip-readonly-consumers118-e57dd0181fd1-20261203-r2'
H = '/home/qq/hepta-ctrip-history-readonly118-e57dd0181fd1-20261203-r1'
B = '/home/qq/hepta-razr-root1876-20261129'
T = '/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1'
SDK = T + '/actual118-complete-sdk-classes/actual118-sdk-classes.jar'

def sha(b): return hashlib.sha256(b).hexdigest()
def ident(b): return dict(bytes=len(b), sha256=sha(b))
def encoded(v): return (json.dumps(v, sort_keys=True, ensure_ascii=False, indent=2)+'\n').encode()
def ref(p): return dict(path=str(p), **ident(p.read_bytes()))
def save(p, v):
    with p.open('xb') as f: f.write(encoded(v))
    return ref(p)

def main():
    evidence = HERE/'evidence'
    originals = json.loads((evidence/'HOST-ORIGINAL-REFS.json').read_bytes())['files']
    for row in originals:
        assert ident((evidence/row['local_name']).read_bytes()) == {k:row['original'][k] for k in ('bytes','sha256')}
    provider = json.loads((evidence/'provider-r3-RESULT.json').read_bytes())
    facts = json.loads((evidence/'facts-final-r2-RESULT.json').read_bytes())
    runtime = W/'inference-smoke-review/three-app-runtime118'
    vlm = json.loads((runtime/'ACTUAL-SDK-COMPILE-r2-RESULT.json').read_bytes())
    checkpoint = dict(schema='hepta.actual118.ctrip-readonly-consumer-checkpoint.v1',
        data_consumer_source_complete=True, actual_archive_consumed=False, business_qualified=False,
        phone_operations=0, production_source_changes=0,
        actual_provider_compile=ref(evidence/'provider-r3-RESULT.json'),
        actual_provider_tests=ref(evidence/'provider-r5-tests.stdout'),
        provider_terminal=ref(evidence/'1a23cb2c61f-e37d-5c53-STATUS.json'),
        actual_sdk_facts_compile=ref(evidence/'facts-final-r2-RESULT.json'),
        facts_terminal=ref(evidence/'1a23cb3a4fa-e37d-5c61-STATUS.json'),
        python_integrity_tests=ref(evidence/'PYTHON-INTEGRITY-RESULT.json'),
        preserved_failures=[ref(evidence/n) for n in ('provider-r3-RESULT.json','provider-r3-tests.stderr',
                                                     'provider-r2-UNKNOWN.json','provider-r4-UNKNOWN.json')],
        pending=['actual original Ctrip archive', 'complete actual model/provider/year/query/terminal replay',
                 'trusted HOST execution/source join', 'installed source, ordinary Start, physical history and outer release join'])
    checkpoint['preserved_deployment_failure']=ref(evidence/'deploy-r1-STATUS.json')
    save(HERE/'CHECKPOINT-r2.json', checkpoint)
    deps = [provider['production_sdk'], provider['org_json'],
      dict(path=B+'/toolchains/jdk-17.0.21+9/bin/java',bytes=16320,sha256='a2195ae9f8a91b82f53df7e1d1b9a650937ebbabbf67d0240c6378b4fbd9990b'),
      dict(path='/home/qq/hepta-three-app-readonly118-e57dd0181fd1-20261203-r1/NotesReceiptReplay.py',bytes=17650,sha256='9f7956246a559245ee1dffd9a3f51c694c71acee26fbf7178b5e52667982cd56'),
      dict(path=B+'/notes096-qualification-author-r1/validate_notes_archive096_r1.py',sha256='dbb85c3816cbe4f048884eb13cb5cf21f2749722206e25a56655dd95a4788cf0')]
    deps += [row['original'] for row in originals]
    deps += list(provider['source_inputs'].values()) + list(facts['sources'].values())
    deps += [provider['compile_stdout'],provider['compile_stderr']]
    # Exact original class copies preserve the prior real compiler outputs.
    copies = []
    for row in provider['classes'] + facts['classes']:
        name = row['path'].split('/classes/',1)[1]
        copies.append(dict(path='classes/'+name,source=row,major_version=61))
    original_vlm_class = next(r for r in vlm['classes'] if r['path'].endswith('/VlmReceiptReplay.class'))
    copies.append(dict(path='classes/'+original_vlm_class['path'],source=dict(
        path='/home/qq/hepta-three-app-runtime118-e57dd0181fd1-20261203-r2/classes/'+original_vlm_class['path'],
        bytes=original_vlm_class['bytes'],sha256=original_vlm_class['sha256']),major_version=52))
    cp = REMOTE+'/classes:'+SDK+':'+provider['org_json']['path']
    java = [B+'/toolchains/jdk-17.0.21+9/bin/java','-Xmx512m','-XX:+UseSerialGC','-cp',cp]
    argv = dict(schema='hepta.actual118.ctrip-readonly-argv.v1', phone_operations=0, placeholders_are_unbound=True,
       required_order=['provider','vlm_if_visual','facts','history'],
       provider=java+['org.trillionnium.hepta.local.NativeFrameReplay','<COLLECTION_ROOT>',SDK,'<NEW_PROVIDER_JSON>'],
       vlm_if_visual=java+['org.trillionnium.hepta.local.VlmReceiptReplay','<COLLECTION_ROOT>',SDK,'<NEW_VLM_JSON>'],
       facts=java+['org.trillionnium.hepta.local.CtripHistoryFacts','<COLLECTION_ROOT>',SDK,'<NEW_FACTS_JSON>'],
       history=['/usr/bin/python3','-I','-B',REMOTE+'/CtripHistoryReplay.py',
         '--collection','<COLLECTION_ROOT>','--session-state','<ORIGINAL_SESSION_STATE_JSON>',
         '--manifest-sha256','<COLLECTION_RESULT_SHA256>','--state-sha256','<ORIGINAL_SESSION_STATE_SHA256>',
         '--provider-proof','<NEW_PROVIDER_JSON>','--provider-proof-sha256','<ACTUAL_PROVIDER_JSON_SHA256>',
         '--facts-proof','<NEW_FACTS_JSON>','--facts-proof-sha256','<ACTUAL_FACTS_JSON_SHA256>',
         '--output','<NEW_HISTORY_OUTPUT_DIRECTORY>'],
       visual_history_extra_args=['--vlm-proof','<NEW_VLM_JSON>','--vlm-proof-sha256','<ACTUAL_VLM_JSON_SHA256>'],
       constraints=['Create-only output paths must be outside the source, consumer and original collection trees.',
        'Every placeholder must be supplied from actual unchanged retained evidence; there are no default task IDs.',
        'Execute only pure HOST commands; this release creates no Session/Guard/phone/model authority.',
        'A successful history join still requires the explicit trusted execution and installed/source/physical/outer evidence joins.'])
    save(HERE/'RUN-ARGV-r2.json',argv)
    members={}
    direct=['CtripHistoryReplay.py','CtripHistoryFacts.java','CtripHistoryFactsLinkHostTest.java',
            'test_history_integrity.py','SCHEMA-AUDIT.md','SOURCE-INVENTORY.json','CHECKPOINT.json','RUN-ARGV.json']
    for name in direct: members[name]=(HERE/name).read_bytes()
    members['CHECKPOINT.json']=(HERE/'CHECKPOINT-r2.json').read_bytes()
    members['RUN-ARGV.json']=(HERE/'RUN-ARGV-r2.json').read_bytes()
    for folder in ('evidence','reference118','provider-candidate-r2','author'):
        for p in sorted((HERE/folder).rglob('*')):
            if p.is_file() and '__pycache__' not in p.parts:
                members[p.relative_to(HERE).as_posix()]=p.read_bytes()
    members['reference/VlmReceiptReplay.java']=(runtime/'VlmReceiptReplay.java').read_bytes()
    members['reference/NotesReceiptReplay.py']=(runtime/'NotesReceiptReplay.py').read_bytes()
    members['evidence/unchanged-vlm-SDK-COMPILE-RESULT.json']=(runtime/'ACTUAL-SDK-COMPILE-r2-RESULT.json').read_bytes()
    assert ident(members['reference/VlmReceiptReplay.java'])==vlm['source_inputs']['VlmReceiptReplay.java']
    plan=dict(schema='hepta.actual118.ctrip-readonly-deployment-plan.v1',deployment_root=REMOTE,
              phone_operations=0,production_source_changes=0,actual_archive_consumed=False,business_qualified=False,
              source_manifest_sha256='91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306',
              signed_apk_sha256='ab1a1673928d0f3e0bb5aee01baefe42c9e7b1aa2ff426e1270404b7941627d3',
              payload_files=[dict(path=n,**ident(b))for n,b in sorted(members.items())],
              compiled_copies=copies,external_dependencies=deps,
              result_schema='hepta.actual118.ctrip-readonly-consumer-deployment.v1')
    save(HERE/'DEPLOYMENT-PLAN-r2.json',plan)
    members['DEPLOYMENT-PLAN.json']=(HERE/'DEPLOYMENT-PLAN-r2.json').read_bytes()
    archive=HERE/'ctrip118-readonly-consumers-r2.zip'
    with zipfile.ZipFile(archive,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for n,b in sorted(members.items()):
            zi=zipfile.ZipInfo(n,(1980,1,1,0,0,0));zi.compress_type=zipfile.ZIP_DEFLATED;zi.external_attr=0o100400<<16
            z.writestr(zi,b)
    with zipfile.ZipFile(archive)as z:
        assert set(z.namelist())==set(members)
        for n,b in members.items(): assert z.read(n)==b
    deployer=(HERE/'author/deploy_readonly_consumers_r2.py').read_text()
    request=dict(deployer=deployer,payload=dict(bundle=ident(archive.read_bytes()),bundle_base64=base64.b64encode(archive.read_bytes()).decode()))
    save(HERE/'DEPLOY-PAYLOAD-r2.json',request)
    out=dict(bundle=ref(archive),deployer=ref(HERE/'author/deploy_readonly_consumers_r2.py'),manifest=ref(HERE/'DEPLOYMENT-PLAN-r2.json'),
             payload=ref(HERE/'DEPLOY-PAYLOAD-r2.json'),member_count=len(members),copied_class_count=len(copies),phone_operations=0)
    save(HERE/'LOCAL-RELEASE-RESULT-r2.json',out)
    print(json.dumps(out,ensure_ascii=False))

if __name__=='__main__':main()
