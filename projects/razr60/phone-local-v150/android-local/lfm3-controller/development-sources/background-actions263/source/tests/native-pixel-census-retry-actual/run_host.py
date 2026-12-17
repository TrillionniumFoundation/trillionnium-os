#!/usr/bin/env python3
"""Final-JAR pixel retry policy qualification plus every existing 29-case final-census case."""
import argparse,hashlib,json,os,pathlib,subprocess,time,zipfile
PARENT="7164407b82e19adcbf1c8a788502f517362f48ca"
HAP="src/org/trillionnium/hepta/local/HeptaAccessibilityService.java"
HAP_SHA="c4f87a21d50e775e45673b6bc39f5837a616406d745b751d8468340a1fbc675b"
PARENT_HAP_SHA="192c339f235a30c86727438cd51c1f036d1f82c760e3a4bada92bbca4278293e"
HELPERS_SHA="249dab42ebd0886408b7cd7ef736984ffc1161f7cc9fb805deeb1bf7f87a3a01"
PREFIX="        if(nativePixelFinalCensus(work,frame,finalCheck))return readNativePixelFinalActionGraph(task,frame,action,work);\n"
p=argparse.ArgumentParser()
for name in ("source","java-home","app-jar","android-jar","json-jar","header-jar","fixture-dir","out"):
    p.add_argument("--"+name,type=pathlib.Path,required=True)
p.add_argument("--baseline-jar",type=pathlib.Path)
p.add_argument("--runtime-jar",type=pathlib.Path,action="append",default=[])
a=p.parse_args();root=pathlib.Path(__file__).resolve().parent;s=a.source.resolve();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
common=s/"tests/native-final-census-actual";classes=out/"classes";classes.mkdir()
def h(b):return hashlib.sha256(b.encode()if isinstance(b,str)else b).hexdigest()
def ref(p):
    p=p.resolve();b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":h(b)}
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
report={"schema":"hepta.native-pixel-census-retry.final-jar-combined-host.v1","passed":False,"source_invariants":[],
    "stages":[],"phone_actions":0,"android_Binder_readGraph_or_effect_executed":False,"production_class_override":False,
    "business_success":False,"parent":PARENT}
def invariant(name,yes,**facts):
    report["source_invariants"].append(dict(name=name,passed=bool(yes),**facts));assert yes,name
def run(name,argv):
    argv=list(map(str,argv));start=time.monotonic();v=subprocess.run(argv,capture_output=True,timeout=600)
    (out/(name+".stdout")).write_bytes(v.stdout);(out/(name+".stderr")).write_bytes(v.stderr)
    report["stages"].append({"name":name,"argv":argv,"exit_code":v.returncode,"elapsed_seconds":time.monotonic()-start,
        "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
    if v.returncode:raise RuntimeError(name+": "+v.stderr.decode(errors="replace")[-8000:])
def cp():return os.pathsep.join(map(str,[classes,a.json_jar,a.app_jar,a.android_jar,a.header_jar,*a.runtime_jar]))
sources=[root/"NativePixelCensusRetryActualTest.java",common/"ports/android/os/SystemClock.java"]
inputs=sources+[root/"run_host.py",common/"run_host.py",common/"QUALIFICATION.json",common/"NativeFinalCensusActualReplay.java",
    s/HAP,a.app_jar,a.android_jar,a.json_jar,a.header_jar,*a.runtime_jar]
fixtures=json.loads((common/"QUALIFICATION.json").read_text())["fixtures"].copy()
fixtures["7a25e7610e364b9c885e0c08a4e73b85.png"]="64a8938daa33ae26dd4dcf31549f8733cacfb2e8f049855b0ee0ef6da3e84908"
inputs += [a.fixture_dir/name for name in fixtures]
if a.baseline_jar:inputs.append(a.baseline_jar)
try:
    report["source_head"]=subprocess.check_output(["git","rev-parse","HEAD"],cwd=s,text=True).strip()
    report["source_status"]=subprocess.check_output(["git","status","--porcelain"],cwd=s,text=True)
    report["inputs"]=[ref(x)for x in inputs]
    actual=(s/HAP).read_text();old=subprocess.check_output(["git","show",PARENT+":"+HAP],cwd=s,text=True)
    invariant("reviewed_current_and_parent_source",h(actual)==HAP_SHA and h(old)==PARENT_HAP_SHA)
    start=actual.index("    /** Classification only. The caller must bind the actual private guard and\n")
    end=actual.index("    private Graph readNativeActionGraph(",start);helpers=actual[start:end]
    invariant("reviewed_helpers_exact",h(helpers)==HELPERS_SHA,sha256=h(helpers))
    invariant("only_reviewed_helpers_and_one_prefix_change",actual.count(PREFIX)==1
        and actual[:start]+actual[end:].replace(PREFIX,"",1)==old)
    marker="    private Graph readNativeActionGraph("
    oldfn=block(old,marker);newfn=block(actual,marker)
    report["historical_whole_method_comparison"]={"method":"readNativeActionGraph","equal":oldfn==newfn,
        "original_sha256":h(oldfn),"actual_sha256":h(newfn)}
    invariant("original_AX_body_exact_after_single_121_byte_prefix",len(PREFIX.encode())==121
        and newfn.count(PREFIX)==1 and newfn.replace(PREFIX,"")==oldfn)
    final_marker="    private void finalNativeActionCheck("
    final_same=block(actual,final_marker)==block(old,final_marker)
    invariant("complete_final_checker_and_claim_unchanged",final_same,sha256=h(block(old,final_marker)))
    graph_marker="    private Graph readGraph(GraphBudget budget,BackgroundSession background)"
    graph_same=block(actual,graph_marker)==block(old,graph_marker)
    invariant("full_reader_partial_close_and_queue_recycle_unchanged",graph_same,sha256=h(block(old,graph_marker)))
    for marker in ["    private void requireNativeActionGuard(","    private static NativeActionSnapshotCheck.Snapshot nativeActionSnapshot(",
            "    private void refreshNativeActionTargetChain(","    private void enterActionEffect(","    private void requireLiveProfileBeforeEffect("]:
        invariant("unchanged_authority:"+marker.strip(),block(actual,marker)==block(old,marker),sha256=h(block(old,marker)))
    pixel=block(actual,"    private Graph readNativePixelFinalActionGraph(")
    invariant("original_guard_and_complete_bound_source_before_first_read",
        pixel.index("requireNativeActionGuard(")<pixel.index("nativeActionSnapshot(work.graph,work.nativeGuard)")
        <pixel.index("requireNativePixelCensusClock(")<pixel.index("readGraph(")
        and 'if(captured>frame.capturedElapsedMillis)'in pixel)
    invariant("at_most_one_new_complete_read_no_retry_of_comparison",
        pixel.count("readGraph(")==2 and "for("not in pixel and "while("not in pixel and "compareNativeAction("not in pixel
        and pixel.count("work.queryCensusRetry=audit")==1)
    invariant("reread_rechecks_private_guard_installed_and_both_clock_budgets",
        pixel.count("requireNativeActionGuard(")==2 and pixel.count("requireNativePixelCensusClock(")==2
        and pixel.index("work.nativeGuard.verifyInstalled()")<pixel.index('long now=SystemClock.elapsedRealtime()')
        <pixel.index("nativePixelCensusRetryFits(")
        and "budget.currentPath=null" in pixel)
    invariant("original_29_case_Java_is_verbatim",ref(common/"NativeFinalCensusActualReplay.java")["sha256"]=="5fb473f6de90f46fe8571e321c7f9152ece8c16ffcbf3557d704018f9664439f")
    for name,wanted in fixtures.items():invariant("immutable_phone_original:"+name,ref(a.fixture_dir/name)["sha256"]==wanted)
    run("compile-policy-tests",[a.java_home/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8",
        "-classpath",cp(),"-d",classes,*sources])
    names={x.relative_to(classes).as_posix()for x in classes.rglob("*.class")}
    with zipfile.ZipFile(a.app_jar)as z:invariant("no_production_class_shadow",not names.intersection(z.namelist()))
    invariant("only_declared_clock_port",{x for x in names if x.startswith("android/")}=={"android/os/SystemClock.class"})
    run("policy-tests",[a.java_home/"bin/java","-cp",cp(),"org.trillionnium.hepta.local.NativePixelCensusRetryActualTest",a.fixture_dir,out/"POLICY.json"])
    policy=json.loads((out/"POLICY.json").read_text());assert policy["passed"];report["policy"]=policy
    qualification={"schema":"hepta.native-pixel-census-retry.scope-prerequisite.v1","passed":True,
        "app_jar":ref(a.app_jar),"source_head":report["source_head"],"source_hap_sha256":h(actual),
        "reviewed_helpers_sha256":h(helpers),"original_ax_body_equal":newfn.replace(PREFIX,"")==oldfn,
        "original_full_final_unchanged":final_same,"read_graph_cleanup_unchanged":graph_same,
        "policy_result":ref(out/"POLICY.json"),"policy_cases":policy["cases"],"policy_assertions":policy["assertions"],
        "phone_actions":0,"android_Binder_readGraph_executed":False,"grants_dispatch":False}
    q=out/"RETRY-QUALIFICATION.json";q.write_text(json.dumps(qualification,ensure_ascii=False,indent=2)+"\n")
    original_q=ref(q)
    argv=["/usr/bin/python3","-B",common/"run_host.py","--source",s,"--java-home",a.java_home,"--app-jar",a.app_jar,
        "--android-jar",a.android_jar,"--json-jar",a.json_jar,"--header-jar",a.header_jar,"--fixture-dir",a.fixture_dir,
        "--pixel-retry-qualification",q,"--out",out/"original_final_census"]
    if a.baseline_jar:argv += ["--baseline-jar",a.baseline_jar]
    for path in a.runtime_jar:argv += ["--runtime-jar",path]
    run("original-29-cases",argv)
    common_result=json.loads((out/"original_final_census/RESULT.json").read_text());assert common_result["passed"]
    invariant("all_original_29_cases_preserved_and_pass",common_result["candidate"]["cases"]==29
        and common_result["candidate"]["assertions"]==218)
    invariant("qualification_artifact_unchanged",ref(q)==original_q)
    invariant("all_original_inputs_unchanged",report["inputs"]==[ref(x)for x in inputs])
    report["original_final_census"]={"result":ref(out/"original_final_census/RESULT.json"),
        "candidate":common_result["candidate"],"baseline":common_result.get("baseline"),
        "scope_comparisons":common_result.get("historical_whole_method_comparisons")}
    report["combined_cases"]=policy["cases"]+common_result["candidate"]["cases"]
    report["combined_assertions"]=policy["assertions"]+common_result["candidate"]["assertions"]
    report["retry_qualification"]=original_q;report["passed"]=True
except BaseException as error:report["error"]=str(error)
(out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
print(json.dumps({k:report.get(k)for k in ["passed","error","source_head","combined_cases","combined_assertions"]},ensure_ascii=False))
raise SystemExit(0 if report["passed"]else 1)
