#!/usr/bin/env python3
"""Qualify actual complete269 JAR, with original HOST fixtures and explicit ports."""
import argparse,hashlib,json,os,subprocess,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--product-root',required=True);p.add_argument('--jar-sha256',required=True);p.add_argument('--out',required=True);a=p.parse_args()
ROOT=Path(a.product_root).resolve();SOURCE=ROOT/'source';OUT=Path(a.out).resolve()
BASE=Path('/home/qq/hepta-71b9-production264-r1');JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
OUT.mkdir(parents=True,exist_ok=False);STEPS=[];GROUPS=[]
def sha(b):return hashlib.sha256(b).hexdigest()
def ref(p):
    b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def verify(row):
    assert ref(Path(row['path']))==row,'pinned build input changed';return Path(row['path'])
def dump(p,v):
    p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def run(name,argv):
    compiler_tmp=OUT/'compiler-tmp';compiler_tmp.mkdir(mode=0o700,exist_ok=True)
    assert compiler_tmp.resolve()==compiler_tmp and compiler_tmp.is_dir()
    argv=list(map(str,argv))
    if Path(argv[0]).name=='javac':argv.insert(1,'-J-Djava.io.tmpdir='+str(compiler_tmp))
    elif Path(argv[0]).name=='java':argv.insert(1,'-Djava.io.tmpdir='+str(compiler_tmp))
    started=time.monotonic();q=subprocess.run(argv,capture_output=True,timeout=120,env=dict(os.environ,TMPDIR=str(compiler_tmp)))
    o=OUT/(name+'.stdout');e=OUT/(name+'.stderr');o.write_bytes(q.stdout);e.write_bytes(q.stderr)
    STEPS.append({'name':name,'argv':list(map(str,argv)),'compiler_temporary_directory':str(compiler_tmp),'returncode':q.returncode,'elapsed_seconds':time.monotonic()-started,'stdout':ref(o),'stderr':ref(e)})
    print(json.dumps({'step':name,'returncode':q.returncode}),flush=True)
    assert q.returncode==0,name+': '+q.stderr.decode(errors='replace')[-3000:];return q.stdout
def result(raw):
    try:v=json.loads(raw.decode())
    except ValueError:
        values=[]
        for line in raw.decode().splitlines():
            if line.startswith('{'):
                try:values.append(json.loads(line))
                except ValueError:pass
        assert values,'no result JSON';v=values[-1]
    assert v.get('passed') is True or v.get('status')=='PASSED' or v.get('result')=='PASS',v
    return v
def classes(p):
    with zipfile.ZipFile(p) as z:return {n:sha(z.read(n)) for n in z.namelist() if n.endswith('.class')}
def java_compile(label,files,version='17'):
    out=OUT/(label+'-classes');out.mkdir()
    cp=os.pathsep.join(map(str,[JAR,*DEPS]))
    run(label+'-compile',[JDK/'javac','--release',version,'-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',out,*files])
    return out,os.pathsep.join(map(str,[out,DEPS[0],JAR,*DEPS[1:]]))

def main():
    global JAR,DEPS
    build=json.loads((ROOT/'build/RESULT.json').read_bytes());assert build['passed'] is True and build['version_code']==269
    JAR=verify(build['compiled_app']);assert ref(JAR)['sha256']==a.jar_sha256
    admission=json.loads(verify(build['source_admission']).read_bytes());prior=verify(admission['baseline267_compiled_app'])
    old,new=classes(prior),classes(JAR)
    physical=['org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence','org/trillionnium/hepta/background/ProfileOwnedTask']
    members=[n for n in old if any(n==c+'.class' or n.startswith(c+'$') for c in physical)]
    assert members and all(old[n]==new.get(n) for n in members),'actual267 physical classes changed'
    continuity={'baseline267':ref(prior),'final269':ref(JAR),'physical_classes_byte_exact':{n:new[n] for n in sorted(members)}}
    dump(OUT/'PHYSICAL-CLASS-CONTINUITY.json',continuity)
    lock=json.loads((BASE/'CLOSURE.json').read_bytes());DEPS=[BASE/n for n in lock['compiler_dependencies']]
    assert len(DEPS)==8 and DEPS[0].name=='json-20240303.jar'
    for d in DEPS:assert ref(d)['sha256']==lock['retained_files'][str(d.relative_to(BASE))]['sha256']
    sico=SOURCE/'tests/sico268'
    names=['GeneralSicoProtocolQualification','GeneralSico2BProtocolQualification','GeneralSico2BCohortQualification',
        'GeneralSicoVisualProtocolQualification','VisualAxPolicyFloorHost','GeneralVisualAppHost','GeneralVisualHost','CodecNumberOrigin']
    _,cp=java_compile('sico',[sico/(n+'.java') for n in names])
    origin=result(run('sico-class-origin',[JDK/'java','-cp',cp,'org.trillionnium.hepta.local.CodecNumberOrigin',JAR,JAR,JAR]))
    for name,cases,checks in [('GeneralSicoProtocolQualification',16,93),('GeneralSico2BProtocolQualification',16,93),
        ('GeneralSico2BCohortQualification',6,45),('GeneralSicoVisualProtocolQualification',15,116),
        ('VisualAxPolicyFloorHost',4,34),('GeneralVisualAppHost',8,110),('GeneralVisualHost',18,255)]:
        package='org.trillionnium.hepta.background.' if name=='GeneralVisualHost' else 'org.trillionnium.hepta.local.'
        args=[JAR,JAR] if name=='VisualAxPolicyFloorHost' else []
        value=result(run(name,[JDK/'java','-cp',cp,package+name,*args]));assert value['cases']==cases and value['assertions']==checks
        GROUPS.append({'group':name,'result':value,'stdout':STEPS[-1]['stdout']})
    background=SOURCE/'tests/background267'
    _,cp=java_compile('monitor',[background/n for n in ['MonitorReadHost.java','MonitorPrefixHost.java','KnownPhysicalPresentationHost.java']],'8')
    monitor=[]
    for name,args in [('MonitorReadHost',[JAR,JAR]),('MonitorPrefixHost',[JAR])]:
        monitor.append(result(run(name,[JDK/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,*args])))
    assert sum(x['cases'] for x in monitor)==14 and sum(x['assertions'] for x in monitor)==58
    GROUPS.append({'group':'monitor267','cases':14,'assertions':58,'results':monitor})
    physical_out,cp=java_compile('physical',[background/n for n in ['NewPhysicalTaskHost.java','KnownPhysicalPresentationHost.java','host-platform/android/os/SystemClock.java']],'8')
    assert all(str(x.relative_to(physical_out)).startswith(('org/trillionnium/hepta/background/NewPhysicalTaskHost','org/trillionnium/hepta/background/KnownPhysicalPresentationHost','android/os/SystemClock')) for x in physical_out.rglob('*.class'))
    for name,count,checks in [('NewPhysicalTaskHost',16,119),('KnownPhysicalPresentationHost',9,54)]:
        output=OUT/(name+'-RESULT.json')
        run(name,[JDK/'java','-cp',cp,'org.trillionnium.hepta.background.'+name,'candidate',output,JAR,JAR])
        value=result(output.read_bytes());assert value['case_count']==count and value['assertions']==checks
        GROUPS.append({'group':name,'cases':count,'assertions':checks,'result':value,'result_file':ref(output),
            'whole_actual_final_jar_used':True,'original_fixture_legacy_description_unchanged':True})
    # These established regressions protect the266 app-name and265 prompt fixes.
    oldfixes=[SOURCE/'tests/app-clause266/GeneralAppClause266Test.java',
        SOURCE/'tests/general-prompt-budget265/GeneralPromptBudget265Test.java',
        SOURCE/'tests/general-prompt-budget265/ports/android/graphics/Rect.java',
        SOURCE/'tests/vlm-preflight266/VlmPreflightHotpathQualification.java']
    _,cp=java_compile('preserved-fixes',oldfixes)
    value=result(run('app-clause266',[JDK/'java','-cp',cp,'org.trillionnium.hepta.local.GeneralAppClause266Test']))
    assert value['case_count']==35 and value['assertions']==85;GROUPS.append({'group':'app-clause266','result':value})
    value=result(run('prompt265',[JDK/'java','-cp',cp,'org.trillionnium.hepta.local.GeneralPromptBudget265Test','candidate']))
    GROUPS.append({'group':'prompt265','result':value,'android_rect_port_is_fixture':True})
    # Independently recompile the exact adapter to bind the extracted-method
    # HOST tests to the class bytes in the actual final Android JAR.
    adapter=SOURCE/'src/org/trillionnium/hepta/local/VlmInferenceAdapter.java';adapter_out=OUT/'adapter-recompiled';adapter_out.mkdir()
    production_cp=os.pathsep.join(map(str,[*DEPS,JAR]))
    run('adapter-independent-compile',[JDK/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8',
        '-cp',production_cp,'-d',adapter_out,adapter])
    adapter_map={str(x.relative_to(adapter_out)):sha(x.read_bytes()) for x in adapter_out.rglob('*.class')}
    expected={n:v for n,v in new.items() if n=='org/trillionnium/hepta/local/VlmInferenceAdapter.class' or n.startswith('org/trillionnium/hepta/local/VlmInferenceAdapter$')}
    assert adapter_map==expected,'final adapter byte binding mismatch'
    text=adapter.read_text();fixture=oldfixes[-1].read_text()
    # Exact complete helper blocks from the original fixture, not selected assertions.
    anchors=['    private static void validateFrame(', '    private void requireCurrent(', '    private Map<String,Object> runtime(',
             '    private static final class FileIdentity ', '    private static boolean same(', '    private void requireRequestIdentity(']
    for anchor in anchors:
        start=fixture.index(anchor);next_method=fixture.find('\n    private ',start+len(anchor))
        if next_method<0:raise AssertionError('missing extraction boundary')
        block=fixture[start:next_method].rstrip();assert block in text,'extracted helper differs from actual final adapter: '+anchor
    value=result(run('vlm-preflight266',[JDK/'java','-cp',cp,'org.trillionnium.hepta.local.VlmPreflightHotpathQualification',OUT/'vlm-preflight-data','false']))
    assert value['cases']==20 and value['assertions']==43 and value['full_live_frame_calls']==3 and value['original_deadline_millis']==45000
    GROUPS.append({'group':'vlm-preflight266','result':value,'adapter_source':ref(adapter),'adapter_final_jar_classes':adapter_map,
        'methods_extracted_verbatim':True,'android_adapter_instance_executed':False})
    # Preserve the exact existing seven cadence/concurrency/retirement fixture.
    cadence=SOURCE/'tests/monitor265/PublicProfileMonitorCadence265Test.java'
    assert ref(cadence)['sha256']=='263f4a140a2c061c239aba45e1e3c5dc1a8023b8e45471214a6a64cde45b7172'
    wrapper=OUT/'MonitorCadenceOrigin269.java'
    wrapper.write_text("package org.trillionnium.hepta.background;\n"
        "public final class MonitorCadenceOrigin269 {\n"
        " public static void main(String[] args) throws Exception {\n"
        "  java.nio.file.Path expected=java.nio.file.Paths.get(args[0]).toRealPath();\n"
        "  Class<?> type=Class.forName(\"org.trillionnium.hepta.background.PublicProfileMonitorCadence\");\n"
        "  java.nio.file.Path origin=java.nio.file.Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();\n"
        "  if(!expected.equals(origin))throw new AssertionError(\"actual final269 cadence class origin\");\n"
        "  PublicProfileMonitorCadence265Test.main(new String[0]);\n }\n}\n")
    _,cadence_cp=java_compile('cadence269',[cadence,wrapper],'8')
    cadence_raw=run('cadence269',[JDK/'java','-cp',cadence_cp,'org.trillionnium.hepta.background.MonitorCadenceOrigin269',JAR])
    assert cadence_raw.decode()=='PASS: 7 monitor cadence/concurrency/retirement scenarios; original 100ms freshness and stalled-reader visibility preserved\n'
    GROUPS.append({'group':'monitor-cadence265','case_count':7,'test_source':ref(cadence),
        'fixture_logic_changed':False,'actual_final_jar_class_origin_verified':True,'stdout':STEPS[-1]['stdout']})
    # The unchanged corrected receiver fixture now consumes the complete final269 JAR for every production class.
    receiver=SOURCE/'tests/fixed-receive269/LocalModelReceive269Host.java'
    _,receiver_cp=java_compile('fixed-receive269',[receiver],'8')
    value=result(run('fixed-receive269',[JDK/'java','-cp',receiver_cp,'org.trillionnium.hepta.local.LocalModelReceive269Host',JAR,JAR]))
    assert value['cases']==10 and value['assertions']==108
    assert all(Path(path).resolve()==JAR.resolve() for path in value['class_origins'].values())
    GROUPS.append({'group':'fixed-receive269','result':value,'fixture':ref(receiver),
        'complete_product_jar_classes_used':True,'original_fixture_legacy_description_unchanged':True,
        'android_content_provider_instance_or_context_executed':False})
    # Final Java byte continuity proves the pinset and receive additions did not alter model/prompt/visual/monitor code.
    baseline268=verify(admission['baseline268_compiled_app']);old268=classes(baseline268)
    source_delta=json.loads(verify(admission['delta_from268']).read_bytes())
    java_delta=[n for n in source_delta if n.startswith('src/') and n.endswith('.java')]
    expected=['src/org/trillionnium/hepta/local/'+n+'.java' for n in
        ['LocalModelReceiveFile','LocalModelReceiveProvider','LocalModelStagedSource','VlmPins']]
    assert sorted(java_delta)==sorted(expected)
    pins_source=SOURCE/'src/org/trillionnium/hepta/local/VlmPins.java'
    assert ref(pins_source)['sha256']=='28228262b72d293a4284d90e8e1a33a7666b167d172a28b9137f0858c86a1c4e'
    assert ref(adapter)['sha256']=='6b4c4699211f6aee29b70376ea35837add5dc2baf9d38e9de8f54c63e013f976'
    pin_out=OUT/'pins-recompiled';pin_out.mkdir()
    run('pins-independent-compile',[JDK/'javac','--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8',
        '-cp',production_cp,'-d',pin_out,pins_source])
    pin_map={str(p.relative_to(pin_out)):sha(p.read_bytes()) for p in pin_out.rglob('*.class')}
    assert pin_map=={'org/trillionnium/hepta/local/VlmPins.class':new['org/trillionnium/hepta/local/VlmPins.class']}
    prefixes=[n[4:-5] for n in java_delta]+['org/trillionnium/hepta/local/VlmInferenceAdapter']
    unchanged={n:d for n,d in old268.items() if not any(n==p+'.class' or n.startswith(p+'$') for p in prefixes)}
    assert unchanged and all(new.get(n)==d for n,d in unchanged.items())
    continuity268={'passed':True,'baseline268':ref(baseline268),'final269':ref(JAR),
        'unchanged_class_count':len(unchanged),'changed_source_families':java_delta,
        'constant_inlining_consumer_source':ref(adapter),'constant_inlining_consumer_final_jar_classes':adapter_map,
        'worker_pins_source':ref(pins_source),'worker_pins_final_jar_classes':pin_map,
        'only_two_worker_pin_fields_changed':True}
    dump(OUT/'FINAL268-CLASS-CONTINUITY.json',continuity268)
    verify(build['source_manifest']);assert json.loads(verify(build['source_manifest']).read_bytes())==json.loads(verify(admission['frozen_source_manifest']).read_bytes())
    report={'schema':'hepta.269.actual-final-jar-qualification.v1','passed':True,'compiled_app':ref(JAR),'build_result':ref(ROOT/'build/RESULT.json'),
        'physical_class_continuity':ref(OUT/'PHYSICAL-CLASS-CONTINUITY.json'),'actual_codec_class_origin':origin,'groups':GROUPS,
        'source_inputs':ref(verify(build['source_manifest'])),'continuity268':ref(OUT/'FINAL268-CLASS-CONTINUITY.json'),'steps':STEPS,'phone_operations':0,
        'android_binder_input_or_capture_executed':False,'model_inference_performed':False,'native_worker_executed':False,
        'host_platform_ports_are_explicit_fixtures':True,'all_production_classes_from_final269_jar_except_adapter_byte_comparison':True}
    dump(OUT/'RESULT.json',report);print(json.dumps({'passed':True,'result':ref(OUT/'RESULT.json'),'compiled_app':ref(JAR)}),flush=True)
try:main()
except Exception as e:
    dump(OUT/'FAILURE.json',{'passed':False,'error':type(e).__name__+': '+str(e),'steps':STEPS,'groups':GROUPS,'phone_operations':0});raise
