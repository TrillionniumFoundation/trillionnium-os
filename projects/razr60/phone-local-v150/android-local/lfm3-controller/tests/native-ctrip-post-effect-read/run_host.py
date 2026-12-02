#!/usr/bin/env python3
"""Execute current Ctrip FORM observer plus one-use post-effect read recovery.
Android graph/window/pixel/clock and the Session IO carrier are explicit ports.
No Phone, ADB, lock, inference or business success is performed or claimed.
"""
import argparse,hashlib,importlib.util,json,os,stat,subprocess,sys,traceback
from pathlib import Path
sys.dont_write_bytecode=True
PKG=Path('src/org/trillionnium/hepta/local')
TEST=Path('tests/native-ctrip-post-effect-read')
BASE_SHA='2ce7bd71ea9705a511a92ae317d30159232067208353dfdc3d66360bacc8c2aa'
CURRENT_SHA='fd46803a01f41f0709fc0e3a87fa8314542a2388b3e783985259e6fecd9dea6e'
COMBINED_SHA='e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc'
QUALIFIER_SHA='5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f'
QUALIFIER_DATA_SHA='b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60'
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
def sha(v):return hashlib.sha256(v).hexdigest()
def need(v,why):
    if not v:raise RuntimeError(why)
def module(p,name):
    s=importlib.util.spec_from_file_location(name,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def meta(p):
    raw=p.read_bytes();return {'path':str(p),'bytes':len(raw),'sha256':sha(raw)}
def save(p,v):
    with p.open('x',encoding='utf-8') as f:f.write(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def whole(source):
    # Same fixed H metadata as the complete canonical source collector.
    # No unknown name, nonempty file, symlink or extra hard link is ignored.
    metadata_names = (
        'src/org/trillionnium/hepta/local/.hepta-lock-223abbfe13830a26ac23a8d4',
        'src/org/trillionnium/hepta/local/.hepta-lock-3b5468af75a45f05cd24981f',
        'tests/gemma4-visual/.hepta-lock-0c1f19436c557ac702c65992',
        'tests/gemma4-visual/.hepta-lock-13b0855c790838d1b322211d',
        'tests/gemma4-visual/.hepta-lock-165c3682e448cb9e5c7e43a0',
        'tests/gemma4-visual/.hepta-lock-8630fa11cb1cabc5272ef7a8',
        'tests/gemma4-visual/.hepta-lock-8de983dfbebf3a114a6cb586',
        'tests/gemma4-visual/.hepta-lock-b3c0f7bced7d7e0697723f09',
        'tests/gemma4-visual/.hepta-lock-b7760469d929f980718d9a85',
        'tests/gemma4-visual/.hepta-lock-c6fc2108389d07c0d6ad423e',
        'tests/gemma4-visual/.hepta-lock-db07d2b30069d7f23b93aee9',
        'tests/gemma4-visual/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/gemma4-visual/.hepta-lock-f1a6f8be902d2bdd264fa6f6',
        'tests/gemma4-visual/fixtures/.hepta-lock-265388cb1abf3db88dc5a7a2',
        'tests/local-model-settings-visual/.hepta-lock-8036fceda34c889aaa440983',
        'tests/mobi047-bundle-import/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tools/.hepta-lock-da93cbfa252e7dc0376d126f',
        'tests/main-ui-permission/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/notes-task-info-reader/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/observation-diagnostics/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/profile-permission-initialization/.hepta-lock-eb31098b6fc0784eec02e9e0',
    )
    excluded=set()
    for relative in metadata_names:
        p=source/relative
        if p.exists() or p.is_symlink():
            state=p.lstat()
            need(stat.S_ISREG(state.st_mode) and stat.S_IMODE(state.st_mode)==0o600
                 and state.st_nlink==1 and p.read_bytes()==b'','fixed H source metadata differs')
            excluded.add(p)
    return [meta(p) for base in ('src','tests','tools') for p in sorted((source/base).rglob('*'))
            if p.is_file() and '__pycache__' not in p.parts and p.suffix!='.pyc' and p not in excluded]
def main():
    ap=argparse.ArgumentParser()
    for n in ('source','output','java-home','json-jar'):ap.add_argument('--'+n,type=Path,required=True)
    a=ap.parse_args();source=a.source.resolve();out=a.output.absolute();jdk=a.java_home.resolve();jar=a.json_jar.resolve()
    need(source.is_dir() and not out.exists() and source not in out.parents,'new output outside source')
    out.mkdir(parents=True,mode=0o700)
    tools=[jdk/'bin/java',jdk/'bin/javac',jdk/'lib/modules',jdk/'lib/ct.sym',jar]
    need(all(p.is_file() for p in tools),'complete JDK toolchain')
    need(jar.stat().st_size==78332 and sha(jar.read_bytes())==JSON_SHA,'original pinned JSON')
    before=whole(source);tools_before=[meta(p) for p in tools]
    report={'schema':'hepta.ctrip-post-effect-read-host.v1','all_pass':False,'stages':[],'source':str(source),
            'source_inputs':before,'tools_before':tools_before,'phone_operations':0,'android_execution':False,
            'model_executed':False,'business_completion_verified':False,'deadline_extended':False,'action_replayed':False}
    try:
        form=module(source/'tests/native-ctrip-form-observation/run_observer_host.py','current_form_observer')
        h=form.module(source/'tests/observation-diagnostics/run_host.py','form_read_helpers')
        changes=json.loads((source/TEST/'source-splices.json').read_text())
        service=(source/PKG/'HeptaAccessibilityService.java').read_text()
        app_qualifier_path=source/'tests/source087-qualification/bootstrap_app_sources.py'
        app_qualifier_data=app_qualifier_path.with_name('bootstrap-app-splices.json')
        need(sha(app_qualifier_path.read_bytes())=='f5797ca7e16c81400c526c56f1238c51ce9bf4a08d646de95bf4b3158be3a269'
             and sha(app_qualifier_data.read_bytes())=='2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437',
             'complete fixed bootstrap-App inverse')
        app_qualifier=module(app_qualifier_path,'bootstrap_app087_qualification')
        observation086=app_qualifier.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))
        need(sha(observation086)==COMBINED_SHA,'exact complete combined086 observation predecessor')
        qualifier_path=source/'tests/source086-observation-qualification/predecessor.py'
        qualifier_data=qualifier_path.with_name('source-splices.json')
        need(sha(qualifier_path.read_bytes())==QUALIFIER_SHA and sha(qualifier_data.read_bytes())==QUALIFIER_DATA_SHA,
             'complete reviewed combined086 observation qualification')
        qualifier=module(qualifier_path,'combined086_observation_qualification')
        ctrip_component,component_proof=qualifier.predecessor(observation086,target='ctrip')
        d915_source,d915_proof=qualifier.predecessor(observation086,target='d915')
        need(sha(ctrip_component)==CURRENT_SHA and sha(d915_source)==BASE_SHA,'exact complete original components')
        def predecessor(value):
            need(value==service,'only complete current combined Service qualifies')
            value=ctrip_component.decode()
            need(sha(value.encode())==CURRENT_SHA,'exact new complete Ctrip component qualification')
            for c in reversed(changes):value=form.once(value,c['after'],c['before'])
            need(len(value.encode())==946567 and sha(value.encode())==BASE_SHA and value.encode()==d915_source,
                 'complete d915 predecessor equal through both reviewed inverse routes')
            return value
        prior=predecessor(service)
        # Shared086 qualifies its excluded HOME/AX blocks from the complete
        # actual combined source; the generated executable parts remain current.
        need(callable(getattr(h,'source086_observation_predecessor',None)),
             'shared current086 observation qualification required')
        # The original generator still extracts the current method bodies.
        gen=out/'generated';gen.mkdir();extraction=form.generate(source,gen,h)
        host=gen/'ObserverPipelineHost.java';old=host.read_text();text=old
        fragment=(source/TEST/'FormSealRetryCases.fragment').read_text()
        marker='    public static void main(String[] args)throws Exception{'
        text=form.once(text,marker,fragment+'\n'+marker)
        old_post='        synchronized boolean post(Runnable runnable){return postDelayed(runnable,0);}'
        new_post=('        volatile Runnable afterWorkerPost;\n'
                  '        boolean post(Runnable runnable){boolean posted=postDelayed(runnable,0);\n'
                  '            Runnable hook=afterWorkerPost;if(!isMain()&&hook!=null)hook.run();return posted;}')
        text=form.once(text,old_post,new_post)
        diag_port=h.body(text,'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(')
        diag=h.body(service,'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(')
        text=form.once(text,diag_port,diag)
        graph_anchor='    static final class Graph {'
        graph_values=graph_anchor+'\n        int nativeActionText,nativeActionBytes; // Original graph value fields, synthetic IO only.'
        text=form.once(text,graph_anchor,graph_values)
        inverse=form.once(form.once(form.once(form.once(text,graph_values,graph_anchor),diag,diag_port),new_post,old_post),fragment+'\n'+marker,marker)
        need(inverse==old,'all original generated fixture source unchanged except explicit test IO hooks')
        anchors={
            'private_proof':'    static final class PostEffectObservationRetryProof {',
            'private_handoff':'    private static final class PostEffectSamplingRetry {',
            'candidate':'    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(',
            'main_handoff':'    private PostEffectSamplingRetry postEffectFormSealRetryReady(',
            'screenshot_worker':'    private void processScreenshot(',
            'screenshot_accept':'    private void acceptScreenshot(',
            'original_drain':'    private void failPostEffectObservationAfterReadDrain(final ObservationRequest request,String error,final PostEffectSamplingRetry sampling){',
            'original_new_admission':'    private synchronized void admitPostEffectObservation(',
            'original_activation':'    private void activateObservationRequest(',
            'original_gap_events':'    private void notePostEffectSamplingEvent(',
            'original_form_comparator_adapter':'    private Map<String,Object> nativeCtripFormPair(',
            'complete_census_diagnostic':'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus('}
        methods={}
        for name,anchor in anchors.items():
            body=h.body(service,anchor);need(text.count(body)==1,'one complete current production method: '+name)
            methods[name]={'bytes':len(body.encode()),'sha256':sha(body.encode())}
        host.write_text(text)
        caller=gen/'PostEffectFormReadHostTest.java'
        caller.write_text('package org.trillionnium.hepta.local;\npublic final class PostEffectFormReadHostTest {\n'
                          ' public static void main(String[] args)throws Exception{ObserverPipelineHost.runFormSealCases(args[0],args.length>1&&"counterfactual".equals(args[1]));}\n}\n')
        extraction['posteffect_read086']={'whole_source_inverse_equal':True,'actual_methods':methods,
            'original_fixture_generated_inverse_equal':True,'actual_diagnostic_adapter_compiled':True,
            'fixture_android_io_synthetic':True,'session_carrier_is_explicit_io_boundary':True,
            'combined_observation_source':meta(source/PKG/'HeptaAccessibilityService.java'),
            'bootstrap_app_qualification':{
                'helper':meta(app_qualifier_path),'data':meta(app_qualifier_data),
                'current_source':meta(source/PKG/'HeptaAccessibilityService.java'),
                'actual086_predecessor':{'bytes':len(observation086),'sha256':sha(observation086)},
                'whole_inverse_and_roundtrip_equal':True,'historical_source_used_for_execution':False},
            'component_qualification':component_proof,'d915_qualification':d915_proof,
            'qualifier':meta(qualifier_path),'qualifier_data':meta(qualifier_data),
            'historical_inverse_used_for_current_execution':False}
        save(out/'EXTRACTION.json',extraction)
        classes=out/'classes';classes.mkdir()
        java=list(form.JAVA)
        for name in ('NativeOwnerDateClock.java',):
            if name not in java:java.append(name)
        compiled=[source/PKG/n for n in java]+[source/form.PROFILE/n for n in form.PROFILE_NAMES]
        compiled += [source/'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
                     source/form.TEST/'FormPairHostTest.java',source/form.TEST/'ObserverIntegrationHostTest.java',host,caller]
        compiled += h.png_sources(source)
        clock=gen/'android/os/SystemClock.java';clock.parent.mkdir(parents=True)
        clock.write_text('package android.os; public final class SystemClock { private SystemClock(){throw new AssertionError("no Android clock authority");} public static long elapsedRealtime(){throw new AssertionError("owner clock capture unavailable in FORM fixture");} }\n')
        compiled.append(clock)
        report['compile_inputs_before']=[meta(p) for p in compiled]
        def run(label,argv):
            st=h.stage(label,list(map(str,argv)),out);report['stages'].append(st);need(st['exit_code']==0,'actual '+label+' failed')
        run('compile',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',jar,'-d',classes,*compiled])
        cp=str(classes)+os.pathsep+str(jar);prop='-Dhepta.ctrip.form.fixture='+str(source/form.TEST/'form-region-nodes.json')
        run('original-form',[jdk/'bin/java',prop,'-cp',cp,'org.trillionnium.hepta.local.ObserverIntegrationHostTest',out/'ORIGINAL-CASES.json'])
        report['original_cases']=json.loads((out/'ORIGINAL-CASES.json').read_text())
        run('new-read',[jdk/'bin/java',prop,'-cp',cp,'org.trillionnium.hepta.local.PostEffectFormReadHostTest',out/'READ-CASES.json'])
        report['cases']=json.loads((out/'READ-CASES.json').read_text())
        # Same input, with only the exact Ctrip component's eleven changes reversed.
        # Root's current Xiaomi seed environment remains. This is deliberately
        # a Ctrip-branch counterfactual, not a claim that whole Service is d915.
        report['counterfactual_scope']='original085_ctrip_component_with_current086_seed_environment'
        report['counterfactual_whole_service_is_d915']=False
        counter=text
        for c in reversed(changes):counter=form.once(counter,c['after'],c['before'])
        cf=out/'counterfactual';cf.mkdir();cfhost=cf/'ObserverPipelineHost.java';cfhost.write_text(counter)
        cfclasses=cf/'classes';cfclasses.mkdir()
        cfinputs=[cfhost if p==host else p for p in compiled]
        report['counterfactual_inputs']=[meta(p) for p in cfinputs]
        run('counterfactual-compile',[jdk/'bin/javac','--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',jar,'-d',cfclasses,*cfinputs])
        run('counterfactual',[jdk/'bin/java',prop,'-cp',str(cfclasses)+os.pathsep+str(jar),
                             'org.trillionnium.hepta.local.PostEffectFormReadHostTest',out/'COUNTERFACTUAL.json','counterfactual'])
        report['counterfactual']=json.loads((out/'COUNTERFACTUAL.json').read_text())
        report['compile_inputs_after']=[meta(p) for p in compiled];need(report['compile_inputs_after']==report['compile_inputs_before'],'actual compilation inputs unchanged')
        report['all_pass']=True
        report['extraction']=meta(out/'EXTRACTION.json')
    except Exception as error:
        report['error']={'type':type(error).__name__,'message':str(error),'traceback':traceback.format_exc()}
    finally:
        report['source_after']=whole(source);report['tools_after']=[meta(p) for p in tools]
        report['inputs_unchanged']=before==report['source_after'];report['tools_unchanged']=tools_before==report['tools_after']
        report['all_pass']=report['all_pass'] and report['inputs_unchanged'] and report['tools_unchanged'];save(out/'RESULT.json',report)
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'cases':report.get('cases',{}).get('cases'),'result':meta(out/'RESULT.json')}),flush=True)
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
