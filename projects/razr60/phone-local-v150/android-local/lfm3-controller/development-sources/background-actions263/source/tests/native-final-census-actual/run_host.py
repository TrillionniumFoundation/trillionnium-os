#!/usr/bin/env python3
"""Exact final JAR replay; original phone fixtures, authored host clocks, no Android dispatch."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
BASE="e5ae98f249373b45b3b4cc28358dc52e50bf72e0"
S="src/org/trillionnium/hepta/local/"
p=argparse.ArgumentParser()
for name in ("source","java-home","app-jar","android-jar","json-jar","header-jar","fixture-dir","out"):
    p.add_argument("--"+name,type=pathlib.Path,required=True)
p.add_argument("--baseline-jar",type=pathlib.Path)
p.add_argument("--pixel-retry-qualification",type=pathlib.Path,required=True)
p.add_argument("--runtime-jar",type=pathlib.Path,action="append",default=[])
a=p.parse_args();root=pathlib.Path(__file__).resolve().parent;s=a.source.resolve();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
classes=out/"classes";classes.mkdir()
pins=json.loads((root/"QUALIFICATION.json").read_text())
def ref(p):
    p=p.resolve();b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def h(b):return hashlib.sha256(b.encode()if isinstance(b,str)else b).hexdigest()
def original(rel):return subprocess.check_output(["git","show",BASE+":"+rel],cwd=s).decode()
def block(source,marker):
    assert source.count(marker)==1,marker
    start=source.index(marker);brace=source.index("{",start);depth=0;state="code";i=brace
    while i<len(source):
        c=source[i];n=source[i+1:i+2]
        if state=="line":
            if c=="\n":state="code"
        elif state=="comment":
            if c=="*"and n=="/":state="code";i+=1
        elif state in ("string","char"):
            if c=="\\":i+=1
            elif (state=="string"and c=='"')or(state=="char"and c=="'"):state="code"
        elif c=="/"and n=="/":state="line";i+=1
        elif c=="/"and n=="*":state="comment";i+=1
        elif c=='"':state="string"
        elif c=="'":state="char"
        elif c=="{":depth+=1
        elif c=="}":
            depth-=1
            if not depth:return source[start:i+1]
        i+=1
    raise AssertionError("unclosed method "+marker)
report={"schema":"hepta.native-final-census.final-jar-host.v1","passed":False,"stages":[],"phone_actions":0,
    "android_Binder_or_full_final_graph_executed":False,"declared_framework_port":"android.os.SystemClock",
    "production_class_override":False,"business_success":False,"source_invariants":[],"base":BASE}
def invariant(name,yes,**facts):
    report["source_invariants"].append(dict(name=name,passed=bool(yes),**facts));assert yes,name
def run(name,argv):
    argv=list(map(str,argv));start=time.monotonic();v=subprocess.run(argv,capture_output=True,timeout=240)
    (out/(name+".stdout")).write_bytes(v.stdout);(out/(name+".stderr")).write_bytes(v.stderr)
    report["stages"].append({"name":name,"argv":argv,"exit_code":v.returncode,"elapsed_seconds":time.monotonic()-start,
        "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
    if v.returncode:raise RuntimeError(name+": "+v.stderr.decode(errors="replace")[-7000:])
def cp(app):return os.pathsep.join(map(str,[classes,a.json_jar,app,a.android_jar,a.header_jar,*a.runtime_jar]))
sources=[root/"NativeFinalCensusActualReplay.java",root/"ports/android/os/SystemClock.java"]
inputs=sources+[root/"QUALIFICATION.json",a.app_jar,a.android_jar,a.json_jar,a.header_jar,*a.runtime_jar]
if a.baseline_jar:inputs.append(a.baseline_jar)
inputs.append(a.pixel_retry_qualification)
inputs += [a.fixture_dir/name for name in pins["fixtures"]]
try:
    report["source_head"]=subprocess.check_output(["git","rev-parse","HEAD"],cwd=s,text=True).strip()
    report["source_status"]=subprocess.check_output(["git","status","--porcelain"],cwd=s,text=True)
    report["inputs"]=[ref(x)for x in inputs]
    for rel,wanted in pins["production_files"].items():
        invariant("exact_reviewed_source:"+rel,h((s/rel).read_bytes())==wanted["candidate_sha256"],actual=ref(s/rel))
        invariant("pinned_original_source:"+rel,h(original(rel))==wanted["baseline_sha256"])
    for name,wanted in pins["fixtures"].items():
        invariant("immutable_phone_original:"+name,ref(a.fixture_dir/name)["sha256"]==wanted)
    service=(s/(S+"HeptaAccessibilityService.java")).read_text();oldservice=original(S+"HeptaAccessibilityService.java")
    snapshot=(s/(S+"NativeActionSnapshotCheck.java")).read_text();oldsnapshot=original(S+"NativeActionSnapshotCheck.java")
    for marker in [
        "    private void requireNativeActionGuard(",
        "    private static NativeActionSnapshotCheck.Snapshot nativeActionSnapshot(",
        "    private Graph readNativeActionGraph(",
        "    private void finalNativeActionCheck(",
        "    private void refreshNativeActionTargetChain(",
        "    private void enterActionEffect(",
        "    private void requireLiveProfileBeforeEffect("]:
        old=block(oldservice,marker);new=block(service,marker)
        if marker=="    private Graph readNativeActionGraph(":
            q=json.loads(a.pixel_retry_qualification.read_text())
            prefix="        if(nativePixelFinalCensus(work,frame,finalCheck))return readNativePixelFinalActionGraph(task,frame,action,work);\n"
            report.setdefault("historical_whole_method_comparisons",[]).append({
                "method":marker.strip(),"equal":old==new,"original_sha256":h(old),"actual_sha256":h(new)})
            invariant("same_final_JAR_pixel_retry_qualification",q.get("schema")=="hepta.native-pixel-census-retry.scope-prerequisite.v1"
                and q.get("passed") is True and q.get("app_jar",{}).get("sha256")==ref(a.app_jar)["sha256"]
                and q.get("source_hap_sha256")==h(service)
                and q.get("original_ax_body_equal") is True and q.get("original_full_final_unchanged") is True
                and q.get("read_graph_cleanup_unchanged") is True)
            invariant("exact_reviewed_PX_prefix_original_AX_body_unchanged",new.count(prefix)==1 and new.replace(prefix,"")==old,
                prerequisite=ref(a.pixel_retry_qualification),sha256=h(old))
        else:
            invariant("unchanged_production_method:"+marker.strip(),old==new,sha256=h(old))
    for marker in ["    static Map<String,Object> compare(","    static final class Intent {","    static final class Snapshot {"]:
        old=block(oldsnapshot,marker);new=block(snapshot,marker)
        invariant("unchanged_original_comparator:"+marker.strip(),old==new,sha256=h(old))
    session=(s/(S+"NativeAppSession.java")).read_text();oldsession=original(S+"NativeAppSession.java")
    for marker in ["    ActionGuard actionGuard(","        void requireOpen(","        void claim("]:
        old=block(oldsession,marker);new=block(session,marker)
        invariant("unchanged_original_guard:"+marker.strip(),old==new,sha256=h(old))
    deferred='''            if(nativeCtripFormFinalGuard(work)){
                requireNativeActionGuard(taskId,expected,action,work);
                actionPhase(work,"native_final_census_deferred");
                return null;
            }
'''
    v=block(service,"    private String validate(");oldv=block(oldservice,"    private String validate(")
    invariant("only_original_private_guard_defers_one_prevalidate_graph",v.count(deferred)==1 and v.replace(deferred,"")==oldv)
    invariant("all_original_before_deferred_checks_preserved",v.index("targetBindingError")<v.index(deferred)
        and v.index("MAX_OBSERVATION_AGE_MS")<v.index(deferred) and v.index("requireNotesCreateFresh")<v.index(deferred))
    helper=block(service,"    private static boolean nativeCtripFormFinalGuard(")
    invariant("typed_YEAR_QUERY_only_no_revalidated_assignment","work.nativeGuard!=null"in helper
        and "NativeActionSnapshotCheck.YEAR"in helper and "NativeActionSnapshotCheck.QUERY"in helper
        and "NativeCtripFlightPage.supported(work.nativeGuard.goal)"in helper and "nativeActionRevalidated"not in helper)
    perform=block(service,"    private void performOnAction(");oldperform=block(oldservice,"    private void performOnAction(")
    invariant("click_force_final_is_the_only_perform_change",perform.count("||nativeCtripFormFinalGuard(work)")==1
        and perform.replace("||nativeCtripFormFinalGuard(work)","")==oldperform)
    invariant("unchanged_final_precedes_effect",perform.index("finalNativeActionCheck(")<perform.index("accepted=node.performAction(AccessibilityNodeInfo.ACTION_CLICK)"))
    guard=block(service,"    private void requireNativeActionGuard(")
    invariant("YEAR_QUERY_cannot_defer_into_nonclick_branch",
        '||!((nativeSearchInputGuard(work)||nativePreviewQuantityGuard(work))?"type".equals(action.action):"click".equals(action.action))'in guard
        and 'guard.requireOpen(action,work.state.modelRunId,SystemClock.elapsedRealtime())'in guard
        and '!guard.targetNode.id.equals(action.nodeId)'in guard)
    clock=block(snapshot,"    static Map<String,Object> clockRejectionEvidence(")
    invariant("clock_diagnostic_has_no_clock_IO_or_authority_calls",
        all(x not in clock for x in ["SystemClock","currentTimeMillis","Files.","FileOutput","compare(","claim(","deadline=","captured_elapsed_ms\",comparedAt"]))
    invariant("independent_clock_diagnostic_budget", "MAX_CLOCK_DIAGNOSTIC_BYTES=4096"in snapshot
        and service.index("clockRejectionEvidence(intent,oldSnapshot,newSnapshot,comparedAt,")<service.index("rejectionEvidence(intent,oldSnapshot,newSnapshot,comparedAt,"))
    run("compile-tests",[a.java_home/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8",
        "-classpath",cp(a.app_jar),"-d",classes,*sources])
    names={x.relative_to(classes).as_posix()for x in classes.rglob("*.class")}
    with zipfile.ZipFile(a.app_jar)as z:invariant("no_production_class_override",not names.intersection(z.namelist()))
    invariant("only_declared_framework_clock_port",{x for x in names if x.startswith("android/")}=={"android/os/SystemClock.class"})
    if a.baseline_jar:
        invariant("pinned_final166_baseline_JAR",ref(a.baseline_jar)["sha256"]=="d16396c41c0794a2de79f79bd5c15860d55ea0386454df846acd7f85ead21300")
        run("baseline",[a.java_home/"bin/java","-cp",cp(a.baseline_jar),"org.trillionnium.hepta.local.NativeFinalCensusActualReplay",
            "baseline",a.fixture_dir,out/"BASELINE.json"])
        report["baseline"]=json.loads((out/"BASELINE.json").read_text());assert report["baseline"]["passed"]
    run("candidate",[a.java_home/"bin/java","-cp",cp(a.app_jar),"org.trillionnium.hepta.local.NativeFinalCensusActualReplay",
        "candidate",a.fixture_dir,out/"CANDIDATE.json"])
    report["candidate"]=json.loads((out/"CANDIDATE.json").read_text());assert report["candidate"]["passed"]
    if a.baseline_jar:
        old={r["name"]:r["passed"]for r in report["baseline"]["case_details"]}
        new={r["name"]:r["passed"]for r in report["candidate"]["case_details"]}
        invariant("all_original_gate_and_guard_cases_still_pass",all(new.get(k)==v and v for k,v in old.items()),case_count=len(old))
    invariant("all_inputs_unchanged",report["inputs"]==[ref(x)for x in inputs])
    report["passed"]=True
except BaseException as e:report["error"]=str(e)
(out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({k:report.get(k)for k in ["passed","error","source_head"]}|{
    "cases":report.get("candidate",{}).get("cases"),"assertions":report.get("candidate",{}).get("assertions"),
    "baseline_cases":report.get("baseline",{}).get("cases")},ensure_ascii=False))
raise SystemExit(0 if report["passed"]else 1)
