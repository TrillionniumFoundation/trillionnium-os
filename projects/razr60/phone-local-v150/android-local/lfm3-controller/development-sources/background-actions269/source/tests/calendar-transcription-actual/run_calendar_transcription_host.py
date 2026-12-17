#!/usr/bin/env python3
"""Read-only original Ctrip156 calendar input qualification; no phone/model calls."""
import argparse,hashlib,json,os,subprocess,sys,time,zipfile
from pathlib import Path
p=argparse.ArgumentParser()
for n in ("source","compiled-app","baseline-app","out","task","settings","inputs","diagnostic"):
    p.add_argument("--"+n,type=Path,required=True)
p.add_argument("--compile-production",action="store_true")
a=p.parse_args()
B=Path("/home/qq/hepta-razr-20261207-6a4173")
P=Path("/home/qq/hepta-razr-941a-20261205")
J=P/"toolchains-audit-r1/jdk-17.0.21+9"
A=P/"toolchain-android-r1/platform-api36/android-36/android.jar"
D=P/"candidate149-integrated-r1";Q=P/"toolchains-audit-r1/json-20240303.jar"
pins=json.loads((a.source/"native/calendar-ocr-runtime-pins.json").read_text())
jars=[D/"ocr-java"/Path(x["path"]).name for x in pins["java_jars"]]
out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
classes=out/"test-classes";classes.mkdir()
test=Path(__file__).resolve().parent/"CalendarTranscriptionActualInputsReplay.java"
def ref(x):
    x=x.resolve();b=x.read_bytes()
    return {"path":str(x),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def refs(ps):return [ref(x) for x in sorted(set(ps))]
fixture_paths=[x for x in a.task.iterdir() if x.is_file()]
assert len(fixture_paths)==63,"exact original task membership"
input_paths=[x for x in a.inputs.parents[4].rglob("*") if x.is_file()]
diag_paths=[x for x in a.diagnostic.parents[4].rglob("*") if x.is_file()]
assert len(input_paths)==9 and len(diag_paths)==33,"complete precise original input/terminal exports"
assert ref(a.task/"result.json")["sha256"]=="1a8cd0870d1c947893e398583fdcefa1bbf9d8d19836d16fbf286d7c25dc1f98"
assert ref(a.diagnostic/"raw.txt")["sha256"]=="e111122c8f0bf0a5935d4824439c1cdfbaeb4bc289ba56adbd57b22b50b861ea"
assert ref(a.settings)["sha256"]=="881fda60f32753be11620f7682cd0c7ba9ef2c51a7d87cc73f4b782274ce26e2"
fixture_refs=refs(fixture_paths+input_paths+diag_paths)
source_paths=sorted((a.source/"src").rglob("*.java"))
assert len(source_paths)==300,"full current production source set"
source_refs=refs(source_paths)
unchanged=["NativeCalendarDateEnvelope.java","VlmInferenceAdapter.java","LocalRuntimeConfig.java"]
for n in unchanged:
    rel=Path("src/org/trillionnium/hepta/local")/n
    assert (a.source/rel).read_bytes()==(B/"integration156/source"/rel).read_bytes(),"untouched capture/native-receipt/runtime source "+n
inputs=[a.baseline_app,A,Q,D/"compile-only-window-infos.jar",*jars,test,a.settings,a.inputs.parents[5]/"RESULT-valid.json"]
original_refs=refs(inputs)
report={"schema":"hepta.calendar-transcription-actual-inputs-qualification.v1","passed":False,"stages":[],"phone_operations":0,
        "model_execution":False,"actual_phone_date_success":False,"production_class_override":False,"platform_shadow_classes":False,
        "fixture_boundary":"Actual production goal/Frame/geometry/projection/prompt/grammar/parser; private fact-envelope constructor only. No currentness callback, capture, Android input or date permit.",
        "original_task_files":63,"original_input_files":9,"original_terminal_run_files":33,"complete_originals":fixture_refs,
        "production_sources":source_refs,"unchanged_capture_receipt_runtime_files":unchanged,"inputs":original_refs}
def cp(app):
    return os.pathsep.join(map(str,[classes,Q,app,A,D/"compile-only-window-infos.jar",*jars]))
def run(name,cmd,timeout=150):
    began=time.monotonic();r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=timeout)
    (out/(name+".stdout")).write_bytes(r.stdout);(out/(name+".stderr")).write_bytes(r.stderr)
    report["stages"].append({"name":name,"exit_code":r.returncode,"seconds":time.monotonic()-began,"command":list(map(str,cmd)),
                            "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
    print(json.dumps({"stage":name,"exit_code":r.returncode,"stdout":r.stdout.decode(errors="replace")[-1200:],
                      "stderr":r.stderr.decode(errors="replace")[-5000:] if r.returncode else ""}),flush=True)
    if r.returncode:raise RuntimeError(name+" failed")
try:
    if a.compile_production:
        pc=out/"production-classes";pc.mkdir()
        source_list=out/"production-sources.txt";source_list.write_text("\n".join(map(str,source_paths))+"\n")
        prodcp=os.pathsep.join(map(str,[A,D/"compile-only-window-infos.jar",*jars]))
        run("javac-production",[J/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",prodcp,"-d",pc,"@"+str(source_list)],180)
        a.compiled_app.parent.mkdir(parents=True,exist_ok=True)
        with zipfile.ZipFile(a.compiled_app,"x",compression=zipfile.ZIP_DEFLATED) as z:
            for f in sorted(pc.rglob("*.class")):z.write(f,f.relative_to(pc).as_posix())
        report["full_production_compile_count"]=len(source_paths)
    app_ref=ref(a.compiled_app);report["compiled_app"]=app_ref
    run("javac-tests",[J/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8",
                       "-cp",cp(a.compiled_app),"-d",classes,test])
    generated={x.relative_to(classes).as_posix() for x in classes.rglob("*.class")}
    with zipfile.ZipFile(a.compiled_app) as z:assert not generated.intersection(z.namelist()),"test class shadows production"
    assert not any(x.startswith(("android/","org/json/")) for x in generated),"platform class shadow"
    for mode,app in (("baseline",a.baseline_app),("candidate",a.compiled_app)):
        target=out/(mode.upper()+".json")
        run(mode,[J/"bin/java","-Xmx1g","-cp",cp(app),"org.trillionnium.hepta.local.CalendarTranscriptionActualInputsReplay",
                  mode,target,a.task,a.settings,a.inputs,a.diagnostic],90)
        report[mode]=json.loads(target.read_text());assert report[mode]["passed"]
    assert fixture_refs==refs(fixture_paths+input_paths+diag_paths),"original evidence changed"
    assert original_refs==refs(inputs),"original inputs changed"
    assert source_refs==refs(source_paths),"production source changed"
    assert app_ref==ref(a.compiled_app),"compiled app changed"
    report["all_originals_and_sources_unchanged"]=True
    report["passed"]=True
except BaseException as e:report["error"]=repr(e)
(out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({"passed":report["passed"],"error":report.get("error"),"result":ref(out/"RESULT.json"),
                  "baseline":[report.get("baseline",{}).get("cases"),report.get("baseline",{}).get("assertions")],
                  "candidate":[report.get("candidate",{}).get("cases"),report.get("candidate",{}).get("assertions")],
                  "compiled_app":report.get("compiled_app")}),flush=True)
sys.exit(0 if report["passed"] else 1)

