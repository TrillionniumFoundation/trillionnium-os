"""Prepare exact HOST-only repairs. No device or frozen source mutation."""
from pathlib import Path
import ast, hashlib, json, zipfile

HERE=Path(__file__).resolve().parent
W=HERE.parents[1]
REVIEW=W.parent
UP=HERE/'upstream'
OUT=HERE/'overlay'
CHANGES=[]

def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def need(v,m):
    if not v:raise RuntimeError(m)
def change(relative,path,edits,reason):
    raw=path.read_bytes();text=raw.decode();records=[]
    for old,new,count in edits:
        need(old!=new and text.count(old)==count,'exact original seam '+relative+': '+old[:100])
        text=text.replace(old,new,count);records.append(dict(before=old,after=new,count=count))
    restored=text
    for row in reversed(records):
        need(restored.count(row['after'])==row['count'],'unique whole inverse '+relative)
        restored=restored.replace(row['after'],row['before'],row['count'])
    need(restored.encode()==raw,'whole original helper restored '+relative)
    ast.parse(text)
    p=OUT/relative;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(text.encode())
    CHANGES.append(dict(path=relative,original=pin(raw),candidate=pin(text.encode()),edits=records,
                        whole_original_restored=True,no_production_changes=True,reason=reason))
    return p

component=change('tools/current114_mobi_component.py',REVIEW/'integrated_candidate/upstream/host/tools/current114_mobi_component.py',[
    ('immutable116 production inputs.','immutable118 production inputs.',1),
    ("MANIFEST=R/'diagnostic116-integrated-20261203-r1/SOURCE-MANIFEST.json'", "MANIFEST=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/COMPILER-SOURCE-MANIFEST.json')",1),
    ("MANIFEST_PIN={'bytes':951348,'sha256':'2e38146af22b6c8f3c40de97d98d781e7c59b61c4a74217303e38a2de9513237'}", "MANIFEST_PIN={'bytes':960324,'sha256':'91867e3b45df940c1f42881835a9f4aa2456053a52014e1e3e5a7e454d56d306'}",1),
    ("manifest['schema']=='hepta.integrated116.source-freeze.v1' and manifest['version_code']==116", "manifest['schema']=='hepta.integrated118.source-freeze.v1' and manifest['version_code']==118",1),
    ("manifest['tree_sha256']=='dd92865ec24ef2ebe4913b730e2af30290588e5cfe5fb7c872ab2d0416ee8146'", "manifest['tree_sha256']=='354c5ad97733b76b58dd7ae27bc2e7ac56894fe4d38c29b32bf2b028f125e79e'",1),
    ("'actual116 production source freeze; HOST-only files may differ'","'actual118 production source freeze; HOST-only files may differ'",1),
    ("schema='hepta.actual116.native-qualification-application-join.v1'","schema='hepta.actual118.native-qualification-application-join.v1'",1),
], 'Bind the unchanged actual112 LES native component to all 897 actual118 production inputs and the exact full compiler manifest; preserve all native/source/runtime/model assertions.')
component_pin=pin(component.read_bytes())
change('tools/current115_host_provenance.py',W/'host-overlay/tools/current115_host_provenance.py',[
    ('dict(bytes=8798, sha256="0626d534b639e27cf3c86e10aa3822afc73a5ee7aa04ab3b29cfde4cdf314aab")',
     'dict(bytes='+str(component_pin['bytes'])+', sha256="'+component_pin['sha256']+'")',1)
], 'Consume only the exact newly reviewed complete Mobi qualifier; retain the complete read-only native112 and 897-production joins.')

change('tests/qualification-scope/prepare_fixture.py',UP/'tests/qualification-scope/prepare_fixture.py',[
    ('# Copy all three complete production methods verbatim;', '# Copy all four complete production methods verbatim;',1),
    ("        '    private static long strictLong(JSONObject value,String key)throws Exception{',", "        '    private static int strictInt(JSONObject value,String key)throws Exception{',\n        '    private static long strictLong(JSONObject value,String key)throws Exception{',",1),
    ("'import org.json.JSONObject;\\nimport java.io.IOException;',1)", "'import org.json.JSONObject;\\nimport java.io.IOException;\\nimport org.trillionnium.hepta.background.PublicProfileBusinessAbsenceRecovery;',1)",1),
], 'Compile the real118 cleanup-field method with its real strictInt dependency and public parser import; the parser is supplied by the exact complete118 SDK. Existing refusing IO and Java tests remain unchanged.')

permission_old="    generated_text=original_template.replace('@@PREPARE_DONE_BODY@@',body)\n    generated_text=generated_text.replace(marker,audit_field+'\\n'+audit+'\\n'+marker,1)"
permission_new="""    confirmation_helper=member(text,'    static boolean initializationConfirmationResampleAllowed(')
    # This historical fixture has no public scope, dispatch, or effect authority.
    # The new pure production predicate is verbatim; its optional resample must
    # remain unavailable here. Original fence counters/refusals stay unchanged.
    fixture_ports='''    static final class Config {final Object publicOwnGroupScope=null;}
    final Config config=new Config();
    final boolean profilePermissionWindowRequested=false,dispatched=false,profileRequestDispatched=false,effectInFlight=false;
    int permissionPhysicalFence(Request request,boolean allowInitializationReturnResample){
        if(allowInitializationReturnResample)throw new AssertionError("late-ready fixture has no public resample authority");
        return permissionPhysicalFence(request);
    }
'''
    request='    static final class Request {final long deadline=1900;final String operation="prepare_done";}'
    insertion=audit_field+'\\n'+audit+'\\n'+confirmation_helper+'\\n'+fixture_ports+request
    generated_text=original_template.replace('@@PREPARE_DONE_BODY@@',body)
    generated_text=generated_text.replace(marker,insertion,1)"""
change('tests/profile-permission-ui/run_host.py',UP/'tests/profile-permission-ui/run_host.py',[
    (permission_old,permission_new,1),
    ("inverse=inverse.replace(audit_field+'\\n'+audit+'\\n'+marker,marker,1).replace(body,'@@PREPARE_DONE_BODY@@',1)", "inverse=inverse.replace(insertion,marker,1).replace(body,'@@PREPARE_DONE_BODY@@',1)",1),
    ("if inverse!=original_template or generated_text.count(audit)!=1 or generated_text.count(body)!=1:", "if inverse!=original_template or generated_text.count(audit)!=1 or generated_text.count(body)!=1 or generated_text.count(confirmation_helper)!=1:",1),
    ("        'diagnostic_instance':audit_field,'original_template_whole_inverse_verified':True,", "        'diagnostic_instance':audit_field,'original_template_whole_inverse_verified':True,\n        'initialization_confirmation_helper':{'bytes':len(confirmation_helper.encode()),'sha256':hashlib.sha256(confirmation_helper.encode()).hexdigest()},\n        'closed_resample_ports':{'public_scope':None,'operation':'prepare_done','permission_window_requested':False,'dispatched':False,'request_dispatched':False,'effect_in_flight':False,'true_resample_argument_throws':True},",1),
], 'Compile the complete real118 prepare_done branch and pure predicate with explicit unavailable public-scope/dispatch/effect ports. Keep the original template and every test byte unchanged; permit no resample in this fixture.')

calendar_old="    path=source/P/'LocalTaskController.java';raw=path.read_bytes()\n    need((len(raw),sha(raw))==(376765,'618838126c72cdf26e17def175344d90dee567f4941adca0c26e8313b1161253'),"
calendar_new="""    path=source/P/'LocalTaskController.java';raw=path.read_bytes()
    qualifier=__import__('runpy').run_path(str(source/'tools/current114_provenance.py'))
    qualified,repair=qualifier['candidate118_predecessor'](raw,str(P/'LocalTaskController.java'),optional=True)
    need((len(qualified),sha(qualified))==(376765,'618838126c72cdf26e17def175344d90dee567f4941adca0c26e8313b1161253'),"""
change('tests/native-calendar-final-input/run_action_host.py',REVIEW/'host185_candidate/fixture-overlay/tests/native-calendar-final-input/run_action_host.py',[
    (calendar_old,calendar_new,1),
    ("return text,dict(schema='hepta.current-calendar-phase-timing-host-closure.v1',source=ref(path),", "return text,dict(schema='hepta.current-calendar-phase-timing-host-closure.v1',source=ref(path),\n        current118_source_qualification=repair,qualification_copy_not_compiled=True,",1),
], 'Apply the existing exact whole118-to116 inverse to the qualification copy only. Continue extracting and compiling CalendarPhaseTiming and controller methods from actual raw118 source.')

new_paths='''    "tests/observation-diagnostics/run_host.py",
    "tools/current114_provenance.py",
    "tests/current114-provenance/SOURCE114-TO111.json",
    "tests/current114-provenance/HOST114-TO111.json",
'''
private_insert="""    # The producer now records the complete actual115 Service prefix before
    # the unchanged historical chain. Verify every added input and exact proof.
    import runpy
    diagnostic_path=root/'tests/observation-diagnostics/run_host.py'
    diagnostic_raw=diagnostic_path.read_bytes()
    need((len(diagnostic_raw),hashlib.sha256(diagnostic_raw).hexdigest())==
         (131795,'a65e17d181db3468e6f04aedb336c82f712447897a01660360b0ef3aa24053d7'),
         'exact complete current diagnostic qualification producer')
    diagnostic=runpy.run_path(str(diagnostic_path))
    _,expected_service_proof=diagnostic['source115_predecessor'](
        (root/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java').read_bytes(),
        'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
    need(expected_service_proof is not None and proof.get('source115_service_proof')==expected_service_proof,
         'complete actual115 Service prefix inverse and all proof inputs')
    for row in expected_service_proof['proof_inputs']:read_ref(row,root)
"""
change('tools/private_write_timing_checks.py',UP/'tools/private_write_timing_checks.py',[
    ('    "tests/source087-qualification/bootstrap-app-splices.json",\n}', '    "tests/source087-qualification/bootstrap-app-splices.json",\n'+new_paths+'}',1),
    ('    inputs = proof.get("source_inputs")\n',private_insert+'    inputs = proof.get("source_inputs")\n',1),
], 'Retain the original24 members and require the exact four additional producer/provenance inputs, with recomputed whole actual115 Service proof. All original29 cases and281 assertions remain exact.')

change('tools/host_gate085.py',W/'host-overlay/tools/host_gate085.py',[
    ("(4750,'f3b53129e167cba4cbedb0ac34c5f6bbf8df8c7019eb838637f12840d70c8a1b')", "(4834,'35bf709ff3a3c03d92c1d9e6d2c4b380841da80acbfe4a444a82e170fd6200b5')",2),
    ("bytes=33860,sha256='666262d8d44bee716a97e27ce92ac4f5d1d9c9a2c76a4790f0c2c18f8d996ad0'", "bytes=33944,sha256='c37b2aea32010865d1687acdeb3dee1f42ce4073c3d03261c5ef9575425a5122'",2),
], 'Bind the exact complete captured-client adapter and bootstrap compiler closure already in the actual118 compiler snapshot; the only84-byte addition is the real RetainedPreparationPermissionExitOrigin dependency, preserving its whole historical inverse.')

actual_producer=(REVIEW/'host185_candidate/fixture-overlay/tests/native-ctrip-post-effect-read/run_host.py').read_text()
whole115=actual_producer[actual_producer.index('def counterfactual115_historical_source_projection('):actual_producer.index('def counterfactual104_historical_source_projection(')]
whole115_pin=pin(whole115.encode())
producer_prefix="""def _posteffect115_host_producer_predecessor(c,raw):
    # A proof copy only: the current primary compiler/executable above is intact.
    identity=lambda value:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()}
    old={'bytes':40260,'sha256':'ceb5da040153dcd461932e56f45773eb26ab8580fbedaeb01ff220b60001d270'}
    if identity(raw)==old:return raw
    need(identity(raw)=={'bytes':46694,'sha256':'de69ad4a5a440f8a353a849aaaa8489016aeb8977c9589b45b6d98bf7c359462'},
         'exact complete actual115 HOST producer and dependency-only repair')
    text=raw.decode();original=text;operations=[]
    first='def counterfactual115_historical_source_projection('
    last='def counterfactual104_historical_source_projection('
    need(text.count(first)==text.count(last)==1,'one complete115 historical-only projection helper')
    member=text[text.index(first):text.index(last)]
    need(identity(member.encode())==MEMBER_PIN,'complete exact115 historical-only projection body')
    pairs=[(member,''),
        ('    service,text,prefix115=counterfactual115_historical_source_projection(source,service,text,h)\\n',''),
        ('        source115_historical_fixture_prefix=prefix115,\\n',''),
        ("        service114,source115_service_proof=h.source115_predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))\\n        need(source115_service_proof is not None,'exact current115 Service prefix before unchanged legacy proofs')\\n        report['source115_service_proof']=source115_service_proof\\n        observation086=app_qualifier.predecessor(service114,str(PKG/'HeptaAccessibilityService.java'))\\n",
         "        observation086=app_qualifier.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))\\n")]
    for before,after in pairs:
        need(before and text.count(before)==1,'one complete current115 historical proof context')
        at=text.index(before);text=text[:at]+after+text[at+len(before):];operations.append((at,before,after))
    need(identity(text.encode())==old,'complete unchanged40260 historical HOST producer')
    restored=text
    for at,before,after in reversed(operations):
        need(restored[at:at+len(after)]==after,'exact recorded115 HOST forward position')
        restored=restored[:at]+before+restored[at+len(after):]
    need(restored==original,'entire actual115 HOST producer forward roundtrip')
    return text.encode()

""".replace('MEMBER_PIN',repr(whole115_pin))
service_prefix="""    import runpy
    diagnostic=c.root/'tests/observation-diagnostics/run_host.py'
    c.file({'path':str(diagnostic),'bytes':131795,'sha256':'a65e17d181db3468e6f04aedb336c82f712447897a01660360b0ef3aa24053d7'},'source')
    current_observer=runpy.run_path(str(diagnostic))
    service114,source115_proof=current_observer['source115_predecessor'](service.encode(),
        'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java')
    need(source115_proof is not None and r.get('source115_service_proof')==source115_proof,
         'complete current115 Service qualification matches actual producer')
    for proof_input in source115_proof['proof_inputs']:c.file(proof_input,'source')
"""
change('tools/host_gate086.py',UP/'tools/host_gate086.py',[
    ('def _posteffect_current_host_producer_predecessor(c,raw):\n',producer_prefix+'def _posteffect_current_host_producer_predecessor(c,raw):\n',1),
    ('    """Exact existing qualifier routing changes; no case or execution rewrite."""\n', '    """Exact existing qualifier routing changes; no case or execution rewrite."""\n    raw=_posteffect115_host_producer_predecessor(c,raw)\n',1),
    ('    qualified090,source091_proof=_source091()["maybe_predecessor"](service.encode(),\n',service_prefix+'    qualified090,source091_proof=_source091()["maybe_predecessor"](service114,\n',1),
    ('    counter_service,counter_source_proof=source092["predecessor"](service.encode(),\n','    counter_service,counter_source_proof=source092["predecessor"](service114,\n',1),
], 'Reconsume the exact already-executed actual115 Service prefix and whole46694-to40260 HOST producer inverse before all unchanged090/091/104 proof checks. Keep current primary compilation and every scenario/negative assertion intact.')

crop_prefix="""    if current114:
        # The exact115 lossless projection removed one duplicate source read.
        # Original Java assertions are unchanged; a separately executed label
        # trace proves only one repeated CurrentFrame callback disappeared.
        pair={
            'NativeCalendarDateEnvelope.java':((18385,'58c07f6880c9f76b04b58c7a3eeab0d4dbac2419064db7eb2b3e8e1f1df2f7a3'),(18116,'bec5a42bf27c2e17ce713052154dab67ebdfe20f2dd38a6092458cafa58da866')),
            'NativeCalendarDateProjection.java':((25053,'bb76f26cb33142dd480227d3edb9dd078e529bead47f24cb9b147b39dd3f420a'),(24700,'c6b1e9ebe073aac08ce62c3a14633136e2c41bc8227fbb346d69c4cf07aee3ed'))}
        actual={}
        for name in pair:
            path=root/'src/org/trillionnium/hepta/local'/name
            raw_source=path.read_bytes();checked({'path':str(path),'bytes':len(raw_source),'sha256':_digest(raw_source)},'source')
            actual[name]=(len(raw_source),_digest(raw_source))
        if all(actual[name]==pair[name][0] for name in pair):
            import runpy
            helper=root/'tools/current114_provenance.py'
            checked({'path':str(helper),'bytes':94007,'sha256':'080689804ff216754dcc697e773517236b190b7cb62010f8a8519cbc92cb32c5'},'source')
            qualifier=runpy.run_path(str(helper))
            for name in pair:
                relative='src/org/trillionnium/hepta/local/'+name
                previous,proof=qualifier['current115_predecessor']((root/relative).read_bytes(),relative)
                need((len(previous),_digest(previous))==pair[name][1] and proof['whole_inverse_verified'] is True
                     and proof['whole_roundtrip_verified'] is True,'exact whole115 lossless projection inverse')
                for row in proof['proof_inputs']:checked(row,'source')
            expected_checks=1928
        else:
            need(all(actual[name]==pair[name][1] for name in pair),'only the complete114 or exact lossless115 production pair')
"""
change('tools/host_gate083.py',UP/'tools/host_gate083.py',[
    ('    expected_cases,expected_checks=(53,1929) if current114 else (38,1866)\n','    expected_cases,expected_checks=(53,1929) if current114 else (38,1866)\n'+crop_prefix,1),
], 'Preserve all original53 scenarios and every Java assertion. Only the exact two115 production source pins, with complete114 inverses, use1928 callback checks; exact114 retains1929. Real JVM label-count audit proves the sole delta is one removed redundant source-current callback.')

result=dict(schema='hepta.current118.hostfix3.closed-repairs.v1',changes=CHANGES,
            source_files_changed=len(CHANGES),production_changes=0,phone_operations=0,
            original_java_test_files_changed=0,original_java_template_files_changed=0,
            full185_pass_claimed=False)
(HERE/'PATCHES.json').write_text(json.dumps(result,sort_keys=True,indent=2)+'\n')
with zipfile.ZipFile(HERE/'HOSTFIX3.zip','w',zipfile.ZIP_DEFLATED)as z:
    z.write(HERE/'PATCHES.json','PATCHES.json')
    for row in CHANGES:z.write(OUT/row['path'],'overlay/'+row['path'])
print(json.dumps(dict(changes=len(CHANGES),zip=pin((HERE/'HOSTFIX3.zip').read_bytes()),phone_operations=0)))
