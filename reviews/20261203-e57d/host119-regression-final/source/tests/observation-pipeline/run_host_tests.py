#!/usr/bin/env python3
"""Execute production observer scheduling/ownership against explicit Android IO fakes."""
import os
import argparse
import hashlib
import json
import runpy
from pathlib import Path
import shutil
import subprocess
import time

p=argparse.ArgumentParser();p.add_argument('--source',type=Path,default=Path(__file__).resolve().parents[2]);p.add_argument('--output',type=Path,required=True);p.add_argument('--release8',action='store_true');a=p.parse_args()
root=a.source.resolve();out=a.output.resolve();out.mkdir(parents=True,exist_ok=False)
source=root/'src/org/trillionnium/hepta/local/HeptaAccessibilityService.java';text=source.read_text()
def section(start,end):
    if text.count(start)!=1 or text.count(end)!=1:raise RuntimeError('ambiguous production anchor')
    i=text.index(start);return text[i:text.index(end,i)]
parts={'observation_callback':section('    public interface ObservationCallback', '    public interface Cancellation'),
       'diagnostic':section('    private String diagnosticTask;', '    /** Each observation owns'),
       'acquire':section('    public synchronized boolean acquireTask(', '    public synchronized void releaseTask('),
       'recovery_idle':section('    synchronized boolean recoveryControllerIdle(', '    synchronized void retireControllerAfterAcknowledgement('),
       'action_pending':section('    boolean actionWorkPending()', '    void retireActionWork('),
       'background_lock':section('    private boolean locked(BackgroundSession background)', '    private int rotation('),
       'cancellation_pending':section('    boolean nativeCancellationWorkPending()', '    boolean requestNativeCancellation('),
       'observation':section('    /** Each observation owns', '    synchronized void bindQualificationScope(')}
# The observer-only fixture retains the actual scheduling methods, including
# both new instanceof hooks. The private calendar producer is covered by its
# dedicated gates; its local type-only stand-in cannot be constructed or run.
calendar_start = "    /** One typed read, using the existing observation request/PNG publication."
calendar_end = "    public void observe(final String taskId,final File evidenceDirectory,final Cancellation cancel,"
calendar_actual = section(calendar_start, calendar_end)
calendar_actual_sha = hashlib.sha256(calendar_actual.encode()).hexdigest()
if calendar_actual_sha != "d143d3bca16e6f85571c234535aee39a45b91851c77b7cf70dee06adb988fb04":
    raise RuntimeError("Exact reviewed calendar-only producer block required")
calendar_port = """    private abstract class CalendarFreshObserver implements ObservationCallback {
        private CalendarFreshObserver(){throw new UnsupportedOperationException("Calendar producer unavailable in observer-only fixture");}
        void bind(ObservationRequest request){throw new UnsupportedOperationException("No calendar producer authority");}
        void requireAdmission(ObservationRequest request){throw new UnsupportedOperationException("No calendar producer authority");}
    }

"""
compiled_parts = dict(parts)
if parts["observation"].count(calendar_actual) != 1:
    raise RuntimeError("Unique calendar producer within the observation section required")
compiled_parts["observation"] = parts["observation"].replace(calendar_actual, calendar_port, 1)
if compiled_parts["observation"].replace(calendar_port, calendar_actual, 1) != parts["observation"]:
    raise RuntimeError("Original production observation section must remain reversible")
calendar_boundary = {
    "schema": "hepta.observer-calendar-legacy-type-boundary.v1",
    "full_production_observation_sha256": hashlib.sha256(parts["observation"].encode()).hexdigest(),
    "calendar_only_excluded_bytes": len(calendar_actual.encode()),
    "calendar_only_excluded_sha256": calendar_actual_sha,
    "refusing_port_sha256": hashlib.sha256(calendar_port.encode()).hexdigest(),
    "compiled_observation_sha256": hashlib.sha256(compiled_parts["observation"].encode()).hexdigest(),
    "actual_observer_scheduling_and_both_calendar_type_hooks_unchanged": True,
    "private_constructor_and_lifecycle_methods_throw": True,
    "calendar_callback_created": False, "calendar_producer_executed": False,
    "calendar_actual_gates": ["native-calendar-date-fresh", "native-calendar-date-actions"]}
sampling_helper_path=root/'tests/observation-diagnostics/run_host.py'
sampling_helpers=runpy.run_path(str(sampling_helper_path))
# The existing exact helper boundary excludes only the optional new timing
# carrier. Original observer/IO/worker/authority methods remain unchanged.
compiled_parts,ax_timing_boundary=sampling_helpers['native_ax_publication_legacy_parts'](text,compiled_parts)
compiled_parts,sampling_boundary=sampling_helpers['ctrip_sampling_legacy_parts'](text,compiled_parts)
compiled_parts,failed_capture_boundary=sampling_helpers['failed_capture_legacy_file_parts'](text,compiled_parts)
template_path=Path(__file__).with_name('ObserverPipelineHost.template')
template=template_path.read_text()
# Same exact refusing JSON type extension as diagnostics.generate: this
# legacy scheduler has no HOME sampling proof and cannot serialize one.
if hashlib.sha256(template.encode()).hexdigest()!='8f66a666795ee827c9baea55342f96862ccb2d891cbd9c79abc2f813714be212':
    raise RuntimeError('exact original legacy observer JSON type required')
template,bootstrap_boundary=sampling_helpers['bootstrap_recovery_legacy_template'](root,template,xiaomi098_type_only=True)
json_port='        JSONObject(Map<?,?> map){value=new org.json.JSONObject(map);}'
if template.count(json_port)!=1:raise RuntimeError('unique legacy JSON type required')
template=template.replace(json_port,json_port+'\n        JSONObject put(String key,Object item){throw new AssertionError("legacy observer cannot serialize a HOME sampling proof");}',1)
# Exact old IO carrier; current observer methods are unchanged.
legacy_evidence='    static final class NativeAppEvidence {\n        static void requireProfileTarget(Object expected,WindowOwnership actual){\n            if(expected!=null||actual!=null)throw new AssertionError("legacy observer cannot qualify a profile window");\n        }\n    }'
if template.count(legacy_evidence)!=1:raise RuntimeError("exact original evidence IO carrier required")
template=template.replace(legacy_evidence,'    static final class NativeAppEvidence {\n        static void requireProfileTarget(Object expected,WindowOwnership actual){\n            if(expected!=null||actual!=null)throw new AssertionError("legacy observer cannot qualify a profile window");\n        }\n        static Map<String,Object> immutableMap(Map<String,Object> source){\n            throw new AssertionError("legacy observer has no qualified post-effect FORM value");\n        }\n    }',1)
for key,value in compiled_parts.items():template=template.replace('{{'+key+'}}',value)
if '{{' in template:raise RuntimeError('unfilled fixture')
fixture=out/'ObserverPipelineHost.java';fixture.write_text(template)
record={'schema':'hepta.observation-pipeline-host.v1','production_sha256':hashlib.sha256(source.read_bytes()).hexdigest(),
        'template_sha256':hashlib.sha256(template_path.read_bytes()).hexdigest(),
        'generated_fixture_sha256':hashlib.sha256(fixture.read_bytes()).hexdigest(),
        'runner_sha256':hashlib.sha256(Path(__file__).read_bytes()).hexdigest(),
        'stability_gate_sha256':hashlib.sha256((root/'src/org/trillionnium/hepta/local/ObservationStabilityGate.java').read_bytes()).hexdigest(),
        'diagnostic_source_sha256':hashlib.sha256((root/'src/org/trillionnium/hepta/local/ObservationDiagnostics.java').read_bytes()).hexdigest(),
        'window_metadata_source_sha256':hashlib.sha256((root/'src/org/trillionnium/hepta/local/ObservedWindowMetadata.java').read_bytes()).hexdigest(),
        'json_fixture_sources':{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted((root/'tests/qualification-scope/fixtures/org/json').glob('*.java'))},
        'action_state_sha256':hashlib.sha256((root/'src/org/trillionnium/hepta/local/ActionExecutionState.java').read_bytes()).hexdigest(),
        'cancellation_queue_sha256':hashlib.sha256((root/'src/org/trillionnium/hepta/local/TaskCancellationQueue.java').read_bytes()).hexdigest(),
        'extracted':{key:hashlib.sha256(value.encode()).hexdigest() for key,value in parts.items()},'phone_operations':False,'android_runtime':False,'native_inference':False,'production_methods_executed':['acquireTask','recoveryControllerIdle','observe','sampleObservation','acceptSample','watchObservation','captureObservation','watchCapture','processScreenshot','acceptScreenshot','failObservation','retryObservation','copyScreenshot'],'boundary':'Android graph, screenshot, Web cleanup state and callback IO are instrumented fakes; production deadline, ownership, admission/recovery conjunctions, event fence and worker/main delivery execute unchanged.'}
record['calendar_legacy_boundary']=calendar_boundary
record['bootstrap_recovery_legacy_boundary']=bootstrap_boundary
record['native_ax_publication_timing_legacy_boundary']=ax_timing_boundary
record['ctrip_form_sampling_legacy_boundary']=sampling_boundary
record['failed_capture_legacy_file_boundary']=failed_capture_boundary
record['sampling_legacy_helper']={'path':str(sampling_helper_path),'bytes':sampling_helper_path.stat().st_size,'sha256':hashlib.sha256(sampling_helper_path.read_bytes()).hexdigest()}
png_sources=sampling_helpers['png_sources'](root)
record['png_closure_sources']={str(p.relative_to(root)):hashlib.sha256(p.read_bytes()).hexdigest() for p in png_sources}
# The complete actual ObservationProduct now calls the real compact form-proof summary.
# Compile that production dependency closure; the existing fail-only form IO port stays unchanged.
form_sources=[root/'src/org/trillionnium/hepta/local'/name for name in [
    'NativeCtripFormObservation.java','NativeActionSnapshotCheck.java','NativeXiaomiOrderPreviewProtocol.java','ObservationCaptureEvidence.java',
    'NativeXiaomiSearchInputObservation.java','ObservedChildText.java','ObservedTargetLabels.java','ObservedImeEnter.java','ImeVisibility.java']]
record['form_summary_closure_sources']={str(p.relative_to(root)):hashlib.sha256(p.read_bytes()).hexdigest() for p in form_sources}
compiler=[shutil.which('javac'), '-J-Djava.io.tmpdir='+os.environ["TMPDIR"]] if shutil.which('javac') else ['java', '-Djava.io.tmpdir='+os.environ["TMPDIR"],'-m','jdk.compiler/com.sun.tools.javac.Main']
flags=['--release','8'] if a.release8 else ['-source','8','-target','8']
classes=out/'classes';classes.mkdir()
commands=[('compile',compiler+flags+['-encoding','UTF-8','-Xlint:all' if a.release8 else '-Xlint:all,-options','-Werror','-d',str(classes),str(root/'src/org/trillionnium/hepta/local/ObservationStabilityGate.java'),str(root/'src/org/trillionnium/hepta/local/ActionExecutionState.java'),str(root/'src/org/trillionnium/hepta/local/TaskCancellationQueue.java'),str(root/'src/org/trillionnium/hepta/local/ObservationDiagnostics.java'),str(root/'src/org/trillionnium/hepta/local/ObservedWindowMetadata.java')]+[str(p) for p in sorted((root/'tests/qualification-scope/fixtures/org/json').glob('*.java'))]+[str(p) for p in png_sources]+[str(p) for p in form_sources]+[str(fixture)]),('tests',['java', '-Djava.io.tmpdir='+os.environ["TMPDIR"],'-cp',str(classes),'org.trillionnium.hepta.local.ObserverPipelineHost'])]
record['stages']=[]
for name,command in commands:
    begin=time.monotonic();result=subprocess.run(command,text=True,capture_output=True,timeout=60)
    (out/(name+'.stdout')).write_text(result.stdout);(out/(name+'.stderr')).write_text(result.stderr)
    record['stages'].append({'name':name,'exit_code':result.returncode,'elapsed_s':time.monotonic()-begin})
    if result.returncode:
        record['status']='failed';(out/'RESULT.json').write_text(json.dumps(record,indent=2)+'\n');print(result.stdout);print(result.stderr);raise SystemExit(result.returncode)
record['status']='passed';record['compiler_contract']='Java 8 API release' if a.release8 else 'Java 8 syntax/class target only; strict release gate remains pending'
record['passed_cases']=sum(line.startswith('PASS ') for line in (out/'tests.stdout').read_text().splitlines())
(out/'RESULT.json').write_text(json.dumps(record,indent=2)+'\n');print(json.dumps(record,indent=2))

