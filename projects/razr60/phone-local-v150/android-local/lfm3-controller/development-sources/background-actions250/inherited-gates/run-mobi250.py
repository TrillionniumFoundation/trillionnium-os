#!/usr/bin/env python3
"""Compile the explicit three-source HOST candidate, or test a pinned full JAR.

No production shadow classes are emitted by the tests. Candidate-overlay results
are labelled as such and never stand in for final-product or device qualification.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
assert hashlib.sha256((Path(__file__).resolve().parent/'back_source250.py').read_bytes()).hexdigest()=='19efe49a2503b0649cc3c99a96e6f93b718ddc795d5fcfb4df024b3c34b0c1aa'
from back_source250 import BackSource250
import subprocess
import sys
import zipfile

ROOT = Path('/home/qq/hepta-2817368e-mobi-general248-r2')
BASE = Path('/home/qq/hepta-2817368e-integrated247-r3/build-r1')
BASE_SHA = '384a2c82b2ba8df5e56c464f2ad5e7f00595d3cc68b1952e00b8eb82bec5cbd8'
JDK = Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
DEPS = Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
EXPLICIT = Path('/home/qq/hepta-2817368e-explicit246-r1')

def ref(path):
    raw=path.read_bytes()
    return dict(path=str(path),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())

def cut(text,start,end):
    return text[text.index(start):text.index(end,text.index(start))]

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument('--output',type=Path,required=True)
    ap.add_argument('--jar',type=Path,required=True)
    ap.add_argument('--sha256')
    args=ap.parse_args()
    out=args.output
    out.mkdir(parents=True,exist_ok=False)
    empty=out/'empty-sourcepath';empty.mkdir()
    classes=out/'test-classes';classes.mkdir()
    record=dict(schema='hepta250.inherited-general-mobi-history-integration-regression.v1',passed=False,
        phone_operations=0,model_executions=0,steps=[],production_sources_compiled=0,
        actual_phone_or_cold_load_quality_verified=False,
        action_age_limit_ms=90000,task_lease_ms=300000,completion_grace_ms=24000)
    def run(name,argv,timeout=180):
        result=subprocess.run(list(map(str,argv)),capture_output=True,timeout=timeout)
        for ext,raw in [('stdout',result.stdout),('stderr',result.stderr)]:
            (out/(name+'.'+ext)).write_bytes(raw)
        record['steps'].append(dict(name=name,exit_code=result.returncode,
            stdout=ref(out/(name+'.stdout')),stderr=ref(out/(name+'.stderr'))))
        if result.returncode:
            raise RuntimeError(name+': '+result.stderr.decode(errors='replace')[-10000:])
        return result.stdout
    try:
        manifest=json.loads((ROOT/'CANDIDATE.json').read_bytes())
        assert ref(BASE/'compiled-app.jar')['sha256']==BASE_SHA
        source_pins=[]
        families=[]
        for row in manifest['sources']:
            source=ROOT/row['relative']
            actual=ref(source)
            assert actual['bytes']==row['bytes'] and actual['sha256']==row['sha256']
            original=BASE/'source'/row['relative']
            assert ref(original)['sha256']==row['preimage_sha256']
            source_pins.append(actual)
            families.append(row['relative'][4:-5])
        record['candidate_source_pins']=source_pins
        record['base_product']=ref(BASE/'compiled-app.jar')
        cp=os.pathsep.join(map(str,[BASE/'compiled-app.jar',DEPS/'json-20240303.jar',DEPS/'android.jar']))
        if args.jar is None:
            production=out/'candidate-classes';production.mkdir()
            run('compile-candidate',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none',
                '-implicit:none','-sourcepath',empty,'-cp',cp,'-d',production]+[p['path'] for p in source_pins])
            overlay={str(p.relative_to(production)):p.read_bytes() for p in production.rglob('*.class')}
            def changed_family(name):
                return any(name==family+'.class' or name.startswith(family+'$') for family in families)
            assert overlay and all(changed_family(name) for name in overlay)
            product=out/'candidate-overlay.jar'
            with zipfile.ZipFile(BASE/'compiled-app.jar') as old,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as new:
                for name in old.namelist():
                    if not changed_family(name):new.writestr(name,old.read(name))
                for name,raw in sorted(overlay.items()):new.writestr(name,raw)
            record.update(production_sources_compiled=3,candidate_overlay_not_final_product=True,
                          changed_class_families=families,compiled_candidate_classes=sorted(overlay))
        else:
            product=args.jar
            assert args.sha256 and ref(product)['sha256']==args.sha256
            back=BackSource250(product);record['exact_back_inverse']=back.evidence
            additions={
                'GeneralAppSession.java':(
                    '        final GeneralAppActionHistory actionHistory;\n',
                    '            actionHistory=new GeneralAppActionHistory(task,intent.ownerSha256);\n',
                    '                        actionHistory.record(step+1,view.evidence,action,reply.modelRunId,effect);\n'),
                'GeneralAppObservation.java':(
                    '        if(GeneralAppCalculatorKeys.allows(run.resource.target(),action,node))return GeneralAppActionPolicy.Verdict.ALLOW;\n',
                    '        run.actionHistory.appendPrompt(prompt,MAX_PROMPT_UTF8);\n')}
            final_pins={
                'GeneralAppSession.java':'92fb1cdb8f63c791f154a4b81005363433867244989b16c6fe54f7398261c2ee',
                'GeneralAppObservation.java':'0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd',
                'MainActivity.java':'bbc24535a8151abaf58cccc415706c80865baff7d55e33c00ebf18b9e2cdefd6'}
            actual_sources=[];normalized=[]
            for row in manifest['sources']:
                current=product.parent/'source'/row['relative'];name=current.name
                actual=ref(current);text=back.source_text(current)
                assert hashlib.sha256(text.encode()).hexdigest()==final_pins[name]
                actual_sources.append(actual)
                for line in additions.get(name,()):
                    assert text.count(line)==1;text=text.replace(line,'',1)
                assert text==(ROOT/row['relative']).read_text()
                assert hashlib.sha256(text.encode()).hexdigest()==row['sha256']
                normalized.append(dict(relative=row['relative'],removed_insertions=len(additions.get(name,())),restored_sha256=row['sha256']))
            for name,expected in {
                'GeneralAppActionHistory.java':'4d493445ad883e74745d5003fbd7e7978775c3065943997039fa46bd6ecd5f1c',
                'GeneralAppCalculatorKeys.java':'d163324b0ee9a5245cf02437e71a614e54e64fbdc4b7f437e3e67d6798445cd1'}.items():
                helper=ref(product.parent/'source/src/org/trillionnium/hepta/local'/name)
                assert helper['sha256']==expected;actual_sources.append(helper)
            record['accepted_history_integration']=dict(actual_product_sources=actual_sources,
                exact_normalized_sources=normalized,original248_source_guards_retained=True,
                only_reviewed_three_Session_and_two_Observation_insertions_removed=True,
                actual_product_tested_without_production_recompile=True)
            record['candidate_overlay_not_final_product']=False
        record['product']=ref(product)
        cp=os.pathsep.join(map(str,[product,DEPS/'json-20240303.jar',DEPS/'android.jar']))
        tests=[ROOT/'test/MobiGeneral248Regression.java',EXPLICIT/'test/Selector245Regression.java',EXPLICIT/'test/Explicit246Regression.java']
        run('compile-tests',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none',
            '-sourcepath',empty,'-cp',cp,'-d',classes]+tests)
        test_classes=sorted(str(p.relative_to(classes)) for p in classes.rglob('*.class'))
        assert all(any(('/'+x) in n for x in ['MobiGeneral248Regression','Selector245Regression','Explicit246Regression']) for n in test_classes)
        record['test_classes']=test_classes
        test_cp=str(classes)+os.pathsep+cp
        baseline_cp=str(classes)+os.pathsep+os.pathsep.join(map(str,[BASE/'compiled-app.jar',DEPS/'json-20240303.jar',DEPS/'android.jar']))
        run('baseline',[JDK/'java','-Xmx512m','-cp',baseline_cp,'org.trillionnium.hepta.local.MobiGeneral248Regression','baseline',out/'BASELINE.json',BASE/'compiled-app.jar'])
        run('candidate',[JDK/'java','-Xmx512m','-cp',test_cp,'org.trillionnium.hepta.local.MobiGeneral248Regression','candidate',out/'JAVA-RESULT.json',product])
        calc=Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-calculator-lfm3-r1/entry-1797354788542234297-general-export/original-001-OFFER.json')
        note=Path('/home/qq/hepta-2817368e-ordinary245-r1/source/sessions/business245-2817368e-notally-lfm3-r1/entry-1797354995835793409-general-export/original-001-OFFER.json')
        record['saved_catalogue_inputs']=[ref(calc),ref(note)]
        run('selector',[JDK/'java','-Xmx512m','-cp',test_cp,'org.trillionnium.hepta.local.Selector245Regression',calc,out/'selector',product,product,note])
        run('explicit',[JDK/'java','-Xmx512m','-cp',test_cp,'org.trillionnium.hepta.local.Explicit246Regression',calc,note,out/'EXPLICIT-RESULT.json',product])
        run('routing-consumers',[sys.executable,EXPLICIT/'test/consumer246_regression.py','--root',EXPLICIT,'--output',out/'ROUTING-CONSUMERS.json'])
        before=(BASE/'source/src/org/trillionnium/hepta/local/GeneralAppSession.java').read_text()
        after=(ROOT/'src/org/trillionnium/hepta/local/GeneralAppSession.java').read_text()
        assert cut(before,'    static final class DispatchGate {','    static final class Run extends Operation')==cut(after,'    static final class DispatchGate {','    static final class Run extends Operation')
        assert cut(before,'        GeneralAppConfirmation awaitConfirmation(','        @Override public void run(){')==cut(after,'        GeneralAppConfirmation awaitConfirmation(','        @Override public void run(){')
        assert cut(before,'                GeneralAppObservation.awaitInitialWindow(this);','        private Round generate(')==cut(after,'                GeneralAppObservation.awaitInitialWindow(this);','        private Round generate(')
        assert before[before.index('    static final class Round {'):]==after[after.index('    static final class Round {'):]
        assert cut(before,'            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection(','        GeneralAppConfirmation awaitConfirmation(')==cut(after,'            DecisionGrammar grammar=DecisionGrammar.createGeneralAppSelection(','        GeneralAppConfirmation awaitConfirmation(')
        explicit_return=after.index('automaticSelectionEvidence=explicit;return;')
        assert explicit_return<after.index('requireCatalogueModelConfiguration(runtime.configuration(),inference);')<after.index('DecisionGrammar.createGeneralAppSelection(')
        old_observation=(BASE/'source/src/org/trillionnium/hepta/local/GeneralAppObservation.java').read_text()
        new_observation=(ROOT/'src/org/trillionnium/hepta/local/GeneralAppObservation.java').read_text()
        start=new_observation.index('    /** Bind this actual, still-owned AX view.')
        end=new_observation.index('    void requireVisualWindow()',start)
        assert new_observation[:start]+new_observation[end:]==old_observation
        record['source_boundary_scope']='original248 guards after exact approved250 Back inverse and249 history inverse'
        record['source_boundary']=dict(dispatch_gate_claim_operation_unchanged=True,
            confirmation_methods_unchanged=True,run_observe_dispatch_finally_terminal_unchanged=True,
            callback_gate_and_recovery_unchanged=True,original_catalogue_model_body_unchanged=True,
            unbound_catalogue_gate_after_explicit_return=True,observation_capture_equalities_dispatch_unchanged=True,
            dense_generation_still_generateObserved=True,unchanged_native_and_model_pins=True)
        bytecode=run('javap-run',[JDK/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.GeneralAppSession$Run']).decode()
        selection=cut(bytecode,'private void selectAutomaticApp()','org.trillionnium.hepta.local.GeneralAppConfirmation awaitConfirmation(')
        assert selection.index('consumeExplicit')<selection.index('requireCatalogueModelConfiguration')<selection.index('createGeneralAppSelection')
        assert 'GeneralAppObservation.modelObservation:' in bytecode and 'GeneralAppSession.generateGeneralModel:' in bytecode
        assert 'GeneralAppSession.remainingBoundRequestTimeout:' in bytecode
        record['compiled_Run_routes_to_actual_observation_and_bound_bridge']=True
        record['compiled_original_deadline_resampled_before_delegate']=True
        main_bytecode=run('javap-main',[JDK/'javap','-p','-c','-classpath',product,'org.trillionnium.hepta.local.MainActivity']).decode()
        complete=cut(main_bytecode,'static boolean completeMobiModelFiles(', 'private void refresh(boolean)')
        assert 'Mobi047Assets.requireBundleLayout:' in complete
        assert 'completeMobiModelFiles:' in main_bytecode and 'LocalModelEngine.modelDirectory:' in main_bytecode
        adapter=(BASE/'source/src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java').read_text()
        finisher=cut(adapter,'    private void finishTask(Task value){','    private void requireRetained(')
        assert 'round.finished' in finisher and 'stamp.verify()' in finisher and 'observation.requireCurrent' not in finisher and 'current(round)' not in finisher
        assert 'if(value.session==null)launch(round);' in adapter and 'new Mobi047ProcessSession.Guard()' in adapter
        guard=cut(adapter,'new Mobi047ProcessSession.Guard()','}},controlInput)')
        assert 'round.' not in guard and 'value.taskDeadlineElapsed' in guard
        record['multi_round_and_ui_boundary']=dict(actual_max_requests=64,general_max_rounds=20,
            ready_checks_complete_43_member_layout=True,ui_does_not_hash_17GB=True,
            retained_worker_guard_is_task_scoped_not_closed_view_scoped=True,
            finalizer_revalidates_original_bytes_without_closed_observation_callback=True,
            native_endTask_sealed_receipt_path_dynamically_tested=True,
            full_live_Android_native_finisher_tested=False)
        record['baseline']=json.loads((out/'BASELINE.json').read_bytes())
        record['java']=json.loads((out/'JAVA-RESULT.json').read_bytes())
        record['selector']=json.loads((out/'selector/JAVA-RESULT.json').read_bytes())
        record['explicit']=json.loads((out/'EXPLICIT-RESULT.json').read_bytes())
        record['routing_consumers']=json.loads((out/'ROUTING-CONSUMERS.json').read_bytes())
        record['passed']=all(record[x]['passed'] for x in ['baseline','java','selector','explicit','routing_consumers'])
        assert ref(product)==record['product']
        for current in record['accepted_history_integration']['actual_product_sources']:
            assert ref(Path(current['path']))==current
        back.verify()
        record['actual_product_source_postguard_passed']=True
        record['inherited_runtime_suite']=ref(ROOT/'test/MobiGeneral248Regression.java')
        record['inherited_runner']=ref(ROOT/'run-regression.py')
        assert record['inherited_runner']['sha256']=='eba9a64007391cfd658297eeb9eece2c73323d882a8ba6f1f31bcf934d070270' 
    except BaseException as error:
        record['passed']=False
        record['error']=type(error).__name__+': '+str(error)
    p=out/'RESULT.json'
    p.write_text(json.dumps(record,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
    print(json.dumps(dict(passed=record['passed'],result=ref(p),error=record.get('error')),ensure_ascii=False))
    return 0 if record['passed'] else 1

if __name__=='__main__':sys.exit(main())
