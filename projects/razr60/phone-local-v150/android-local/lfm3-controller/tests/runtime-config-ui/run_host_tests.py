#!/usr/bin/env python3
"""Exercise exact MainActivity.refresh and model configuration accessors.

Android views/session IO are explicit fixtures. This checks a real configuration
failure through production methods, without Android, a model, or phone effects.
--release8 preserves the strict Java 8 API gate without an automatic fallback.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys


def method(source, signature):
    start = source.index(signature)
    brace = source.index("{", start)
    # Ignore quoted literals/comments when finding the exact method boundary.
    tokens = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*.*?\*/|[{}]', re.S)
    depth = 0
    for token in tokens.finditer(source, brace):
        if token.group() == "{":
            depth += 1
        elif token.group() == "}":
            depth -= 1
            if depth == 0:
                return source[start:token.end()]
    raise ValueError("unclosed production method: " + signature)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--release8", action="store_true")
    args = parser.parse_args()
    source, out = args.source.resolve(), args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    classes = out / "classes"
    classes.mkdir()
    java_dir = source / "src/org/trillionnium/hepta/local"
    main_file, engine_file = java_dir / "MainActivity.java", java_dir / "LocalModelEngine.java"
    template_file = Path(__file__).resolve().with_name("RefreshFixture.template")
    display_file = java_dir / "TaskDisplayText.java"
    recovery_display_file = java_dir / "BackgroundRecoveryPresentation.java"
    metadata_files = tuple(java_dir / name for name in ("ModelProfile.java", "VlmResultContract.java", "VlmPins.java", "MobiMindContract.java", "MobiMindPins.java", "Mobi047Pins.java"))
    inputs = (main_file, engine_file, display_file, recovery_display_file, template_file, Path(__file__).resolve()) + metadata_files
    pins = {str(path): hashlib.sha256(path.read_bytes()).hexdigest() for path in inputs}
    ui, engine = main_file.read_text(), engine_file.read_text()
    methods = {
        "control_ui_current": method(ui, "private boolean controlUiCurrent()"),
        "refresh": method(ui, "private void refresh()"),
        "refresh_impl": method(ui, "private void refresh(boolean inspectModelFile)"),
        "navigation_idle": method(ui, "private boolean rootManagerNavigationIdle()"),
        "choice_error": method(ui, "private String backgroundChoiceError()"),
        "model_directory": method(engine, "public File modelDirectory()"),
        "model_file": method(engine, "public File modelFile()"),
        "configuration": method(engine, "public LocalRuntimeConfig configuration()"),
        "model_directory_config": method(engine, "private File modelDirectory(LocalRuntimeConfig config)"),
        "model_file_config": method(engine, "private File modelFile(LocalRuntimeConfig config)"),
        "generation_configuration": method(engine, "LocalRuntimeConfig configuration(){"),
    }
    # Execute the exact ordinary button's model/background guard prefix.
    # Deliberately stop before scope authorization, UI input handling and task scheduling.
    begin_task = method(ui, "private boolean beginTask(String owner,String source,String nonceSha)")
    begin_entry_guard = "        if(!controlUiCurrent())return false;\n"
    begin_header = "private boolean beginTask(String owner,String source,String nonceSha){\n" + begin_entry_guard + "        try{\n"
    scope_boundary = "            if(scopeLaunchError!=null)"
    if not begin_task.startswith(begin_header) or begin_task.count(scope_boundary) != 1:
        raise RuntimeError("ordinary task model preflight boundary changed")
    begin_preflight = begin_entry_guard + begin_task[len(begin_header):begin_task.index(scope_boundary)]
    if not begin_preflight.endswith("            }\n"):
        raise RuntimeError("ordinary visual model preflight is not a complete block")
    # Preserve the complete current prefix, including its boolean-returning
    # automatic branch and all three original parameters. The unchanged old
    # cases call only the error adapter; automaticMode is explicitly absent.
    methods["begin_task_model_preflight"] = (
        "private boolean beginTaskModelPreflight(String owner,String source,String nonceSha) throws Exception{\n"
        + begin_preflight + "            return true;\n    }\n"
        + "    private String beginTaskModelPreflightError(){\n        try{\n"
        + '            if(!beginTaskModelPreflight(null,null,null))throw new AssertionError("manual model preflight cannot schedule automatic work");\n'
        + "            return null;\n        }catch(Exception error){return error.getMessage();}\n    }")
    # The original model-config fixture has no authorization-preview pane.
    # Retain the actual absent-pane guard; any attempt to use a present pane throws.
    preview = method(ui, "private void previewTaskAuthorization()")
    preview_guard = "private void previewTaskAuthorization(){\n        if(taskAuthorizationInfo==null)return;"
    if not preview.startswith(preview_guard):
        raise RuntimeError("exact production absent-preview guard changed")
    methods["preview_absent"] = preview_guard + '\n        throw new AssertionError("authorization preview is outside the model-config fixture");\n    }'
    permission = method(ui, "private void refreshProfilePermission()")
    permission_guard = "private void refreshProfilePermission(){\n        if(!controlUiCurrent()||profilePermissionCard==null)return;"
    if not permission.startswith(permission_guard):
        raise RuntimeError("exact production absent-permission-pane guard changed")
    methods["permission_absent"] = permission_guard + '\n        throw new AssertionError("profile permission UI is outside the model-config fixture");\n    }'
    generated = template_file.read_text()
    automatic_ports = '    // Original manual model-state cases have no automatic targets or Start.\n    private final Object automaticStartPending=null,automaticReadyStart=null;\n    private String automaticStartFeedback,automaticStartDiagnostics;\n    private final Widget automaticTargetMode=null,pickAutomaticTargets=null,pickAutomaticInstance=null;\n    private final AutomaticTargetsAbsent automaticTargets=null;\n    private final AutomaticResolutionAbsent automaticResolution=null;\n    private static final class AutomaticTargetsAbsent {\n        final java.util.List<Object> targets=null;\n        private AutomaticTargetsAbsent(){throw automaticUnavailable();}\n    }\n    private static final class AutomaticResolutionAbsent {\n        final java.util.List<Object> matches=null;\n        private AutomaticResolutionAbsent(){throw automaticUnavailable();}\n    }\n    private boolean automaticPresentation;\n    private boolean automaticMode(){return automaticPresentation;}\n    private String automaticChoiceError(){if(automaticPresentation)return null;throw automaticUnavailable();}\n    private boolean prepareAutomaticStart(String owner,String source,String nonceSha){throw automaticUnavailable();}\n    private static UnsupportedOperationException automaticUnavailable(){\n        return new UnsupportedOperationException("Automatic UI authority absent in original model-state fixture");\n    }\n'
    control_ui_ports = '''
    // Only entry identity and Android view/lifecycle IO are synthetic. The complete
    // production controlUiCurrent() method and each caller's early guard execute.
    private boolean controlUiReady=true,fixtureControllerEntryCurrent=true;
    private int fixtureAutomaticInvalidations,fixtureUiDetachments,fixtureViewReplacements;
    private TextView fixtureControlMessage;
    private boolean controllerEntryCurrent(){return fixtureControllerEntryCurrent;}
    private void automaticInputChanged(){fixtureAutomaticInvalidations++;}
    private void detachControlUi(){fixtureUiDetachments++;}
    private static final class TextView {
        String text="";
        TextView(Object ignored){}
        void setText(String value){text=value;}
    }
    private void setContentView(TextView message){fixtureControlMessage=message;fixtureViewReplacements++;}
{{control_ui_current}}
    static int controlUiChecks(File files)throws Exception{
        int before=checks;
        RuntimeConfigUiHostTest ui=new RuntimeConfigUiHostTest(files);
        check(ui.controlUiCurrent(),"current control entry remains admitted");
        check(ui.fixtureAutomaticInvalidations==0&&ui.fixtureUiDetachments==0&&ui.fixtureViewReplacements==0,
                "current control entry has no retirement side effects");
        ui.tasks.running=true;ui.engine.busy=true;ui.tasks.stateText="owned task unchanged";
        ui.taskState.text="visible state untouched";ui.modelInfo.text="model state untouched";
        ui.fixtureControllerEntryCurrent=false;ui.refresh();
        check(!ui.controlUiReady,"stale entry retires this UI readiness");
        check(ui.fixtureAutomaticInvalidations==1&&ui.fixtureUiDetachments==1,
                "stale entry invalidates presentation and detaches exactly once");
        check(ui.fixtureViewReplacements==1&&ui.fixtureControlMessage!=null
                &&ui.fixtureControlMessage.text.contains("任务或显示身份已变化"),
                "stale entry displays the production identity-change message");
        check(ui.tasks.running&&ui.engine.busy&&"owned task unchanged".equals(ui.tasks.stateText),
                "UI retirement does not mutate the independently running task or model view inputs");
        check("visible state untouched".equals(ui.taskState.text)&&"model state untouched".equals(ui.modelInfo.text),
                "refresh returns before reading or rendering task/model state");
        ui.refresh();ui.refreshProfilePermission();
        check(ui.fixtureAutomaticInvalidations==1&&ui.fixtureUiDetachments==1&&ui.fixtureViewReplacements==1,
                "already retired UI stays inert on repeated refresh");
        check(!ui.beginTaskModelPreflight(null,null,null),"retired entry refuses preflight before model work");
        RuntimeConfigUiHostTest absent=new RuntimeConfigUiHostTest(files);absent.controlUiReady=false;
        check(!absent.beginTaskModelPreflight(null,null,null),"never-ready entry refuses ordinary preflight");
        check(absent.fixtureAutomaticInvalidations==0&&absent.fixtureUiDetachments==0&&absent.fixtureViewReplacements==0,
                "never-ready entry does not synthesize retirement or view replacement");
        RuntimeConfigUiHostTest current=new RuntimeConfigUiHostTest(files);current.refreshProfilePermission();
        check(current.controlUiReady&&current.fixtureUiDetachments==0,
                "current absent permission pane preserves the original no-authority return");
        return checks-before;
    }
'''
    ui_class = "public final class RuntimeConfigUiHostTest {\n"
    if generated.count(ui_class) != 1 or "boolean automaticMode()" in generated:
        raise RuntimeError("exact original manual model-state fixture required")
    generated = generated.replace(ui_class,ui_class+automatic_ports+control_ui_ports,1)
    for name, body in methods.items():
        marker = "{{" + name + "}}"
        if generated.count(marker) != 1:
            raise ValueError("production method insertion must be unique: " + name)
        generated = generated.replace(marker, body)
    fixture = out / "RuntimeConfigUiHostTest.java"
    fixture.write_text(generated)
    # The legacy extracted UI fixture is in the default package. Compile the
    # exact production display helper with only its package declaration removed.
    display_source = display_file.read_text()
    declaration = "package org.trillionnium.hepta.local;\n"
    if not display_source.startswith(declaration):
        raise RuntimeError("production display helper package differs")
    display_fixture = out / "TaskDisplayText.java"
    display_fixture.write_text(display_source[len(declaration):])
    recovery_display_source = recovery_display_file.read_text()
    if not recovery_display_source.startswith(declaration):
        raise RuntimeError("production recovery display helper package differs")
    recovery_display_fixture = out / "BackgroundRecoveryPresentation.java"
    recovery_display_fixture.write_text(recovery_display_source[len(declaration):])
    # Compile exact closed profile/artifact metadata; only the legacy fixture's package boundary is adapted.
    metadata_fixtures = []
    for dependency in metadata_files:
        body = dependency.read_text()
        if not body.startswith(declaration):
            raise RuntimeError("production metadata helper package differs: " + dependency.name)
        target = out / dependency.name
        target.write_text(body[len(declaration):])
        metadata_fixtures.append(target)
    entry_fixture = out / "RuntimeConfigEntryHostTest.java"
    entry_fixture.write_text('public final class RuntimeConfigEntryHostTest {public static void main(String[] args)throws Exception{'
        'int checks=RuntimeConfigUiHostTest.entryChecks(new java.io.File(args[0]));'
        'System.out.println("{\\"passed\\":"+checks+",\\"failed\\":0,\\"task_scheduling_executed\\":false}");}}\n')
    import_fixture = out / "RuntimeConfigImportUiHostTest.java"
    import_fixture.write_text('public final class RuntimeConfigImportUiHostTest {public static void main(String[] args)throws Exception{'
        'int checks=RuntimeConfigUiHostTest.importerUiChecks(new java.io.File(args[0]));'
        'System.out.println("{\\"passed\\":"+checks+",\\"failed\\":0,\\"import_io_executed\\":false}");}}\n')
    recovery_fixture = out / "RuntimeRecoveryUiHostTest.java"
    recovery_fixture.write_text('public final class RuntimeRecoveryUiHostTest {public static void main(String[] args)throws Exception{'
        'int checks=RuntimeConfigUiHostTest.recoveryUiChecks(new java.io.File(args[0]));'
        'System.out.println("{\\\"passed\\\":"+checks+",\\\"failed\\\":0,\\\"recovery_performed\\\":false}");}}\n')
    control_ui_fixture = out / "RuntimeControlUiHostTest.java"
    control_ui_fixture.write_text('public final class RuntimeControlUiHostTest {public static void main(String[] args)throws Exception{'
        'int checks=RuntimeConfigUiHostTest.controlUiChecks(new java.io.File(args[0]));'
        'System.out.println("{\\"passed\\":"+checks+",\\"failed\\":0,\\"android_runtime\\":false,\\"task_scheduling_executed\\":false}");}}\n')
    javac = shutil.which("javac")
    compiler = [javac] if javac else ["java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
    flags = ["--release", "8", "-Xlint:all"] if args.release8 else ["-source", "8", "-target", "8", "-Xlint:all,-options"]
    stages = [("compile", compiler + flags + ["-encoding", "UTF-8", "-Werror", "-d", str(classes), str(fixture), str(display_fixture), str(recovery_display_fixture), str(entry_fixture), str(import_fixture), str(recovery_fixture), str(control_ui_fixture)] + [str(path) for path in metadata_fixtures]),
              ("refresh", ["java", "-cp", str(classes), "RuntimeConfigUiHostTest", str(out / "files")]),
              ("entry", ["java", "-cp", str(classes), "RuntimeConfigEntryHostTest", str(out / "entry-files")]),
              ("importer-ui", ["java", "-cp", str(classes), "RuntimeConfigImportUiHostTest", str(out / "import-ui-files")]),
              ("recovery-ui", ["java", "-cp", str(classes), "RuntimeRecoveryUiHostTest", str(out / "recovery-ui-files")]),
              ("control-ui", ["java", "-cp", str(classes), "RuntimeControlUiHostTest", str(out / "control-ui-files")])]
    report = {"schema": "hepta.runtime-config-ui-host-validation.v1", "passed": False,
        "source_sha256": pins, "stages": [],
        "production_methods_sha256": {name: hashlib.sha256(body.encode()).hexdigest() for name, body in methods.items()},
        "compiler_contract": "Java 8 API release" if args.release8 else "supplemental Java8 source/class target on available JDK",
        "profile_metadata_boundary": "Exact complete ModelProfile, VlmResultContract, VlmPins and the contract parser dependencies MobiMindContract/MobiMindPins; package declaration removal only. Profile facade retains legacy mutable UI inputs and delegates directory selection to the actual closed mapping. Weight files exercise presence display, not hash admission or model inference.",
        "importer_ui_boundary": "Exact refresh implementation; importer state and application admission are explicit view inputs. No URI, model copy, task scheduling, or cancellation worker is executed; the independent local-model-import gate qualifies actual I/O and slot behavior.",
        "start_preflight_boundary": "Exact beginTask model/background guard prefix, ending before scopeLaunchError. No scope authorization, task scheduling, keyboard or other Android action is executed.",
        "begin_task_sha256": hashlib.sha256(begin_task.encode()).hexdigest(),
        "begin_task_model_preflight_sha256": hashlib.sha256(begin_preflight.encode()).hexdigest(),
        "automatic_manual_boundary": {
            "ports_sha256":hashlib.sha256(automatic_ports.encode()).hexdigest(),
            "actual_complete_refresh_and_choice_error_verbatim":True,
            "actual_complete_model_prefix_verbatim":True,
            "prefix_boolean_return_and_original_parameter_types_preserved":True,
            "automatic_mode_false_in_original_cases":True,"automatic_mode_enabled_only_for_recovery_view_cases":True,
            "automatic_pending_and_ready_always_null":True,
            "all_new_shape_constructors_private_and_throwing":True,
            "automatic_authority_endpoints_always_throw":True,
            "original_template_cases_and_assertions_unchanged":True,
            "automatic_task_or_model_transition_executed":False},
        "control_ui_boundary": {"actual_complete_guard_verbatim":True,
            "controller_entry_identity_and_android_view_io_are_fixtures":True,
            "original_template_unchanged":True,"retired_and_never_ready_entry_cases":12,
            "ports_sha256":hashlib.sha256(control_ui_ports.encode()).hexdigest(),
            "task_or_model_cancellation_implementation_executed":False},
        "view_session_io_fixtures": True, "android_runtime": False, "phone_tested": False,
        "preview_boundary":"Actual absent-pane guard only, present pane throws; original configuration assertions do not qualify native authorization preview",
        "preview_absent_guard_sha256":hashlib.sha256(preview_guard.encode()).hexdigest(),
        "permission_boundary":"Exact absent-pane guard only; a present pane throws. Permission worker and choice lifecycle have their separate gate; no rendered UI claim.",
        "permission_absent_guard_sha256":hashlib.sha256(permission_guard.encode()).hexdigest(),
        "generation_boundary":"Exact three dependency methods; the original seven UI/config subjects and assertions remain. Mutable configuration/error are view fixture inputs, not production settings or publication.",
        "native_model_tested": False, "configuration_modified": False}
    for name, command in stages:
        try:
            run = subprocess.run(command, capture_output=True, text=True, timeout=45)
            (out / (name + ".stdout")).write_text(run.stdout)
            (out / (name + ".stderr")).write_text(run.stderr)
            report["stages"].append({"name": name, "exit_code": run.returncode, "argv": command})
            if run.returncode:
                print(run.stdout[-4000:]); print(run.stderr[-4000:])
                break
            if name in ("refresh", "entry"):
                report["cases" if name == "refresh" else "entry_cases"] = json.loads(run.stdout)
            if name == "importer-ui":
                report["importer_ui_cases"] = json.loads(run.stdout)
            if name == "recovery-ui":
                report["recovery_ui_cases"] = json.loads(run.stdout)
            if name == "control-ui":
                report["control_ui_cases"] = json.loads(run.stdout)
        except (OSError, subprocess.TimeoutExpired, json.JSONDecodeError) as error:
            report["stages"].append({"name": name, "exit_code": None, "argv": command, "error": str(error)})
            break
    report["sources_unchanged"] = all(path.is_file() and hashlib.sha256(path.read_bytes()).hexdigest() == pins[str(path)] for path in inputs)
    report["passed"] = (len(report["stages"]) == len(stages) and all(row["exit_code"] == 0 for row in report["stages"])
        and report["sources_unchanged"] and report.get("cases", {}).get("failed") == 0
        and report.get("cases", {}).get("original_passed") == 38
        and report.get("cases", {}).get("visual_projector_passed") == 16
        and report.get("entry_cases", {}).get("passed") == 14
        and report.get("entry_cases", {}).get("failed") == 0
        and report.get("entry_cases", {}).get("task_scheduling_executed") is False
        and report.get("importer_ui_cases", {}).get("passed") == 14
        and report.get("importer_ui_cases", {}).get("failed") == 0
        and report.get("importer_ui_cases", {}).get("import_io_executed") is False
        and report.get("recovery_ui_cases", {}).get("passed") == 20
        and report.get("recovery_ui_cases", {}).get("failed") == 0
        and report.get("recovery_ui_cases", {}).get("recovery_performed") is False
        and report.get("control_ui_cases", {}).get("passed") == 12
        and report.get("control_ui_cases", {}).get("failed") == 0
        and report.get("control_ui_cases", {}).get("android_runtime") is False
        and report.get("control_ui_cases", {}).get("task_scheduling_executed") is False)
    (out / "RESULT.json").write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n")
    print(json.dumps({key: report[key] for key in ("passed", "compiler_contract", "sources_unchanged", "phone_tested")}))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
