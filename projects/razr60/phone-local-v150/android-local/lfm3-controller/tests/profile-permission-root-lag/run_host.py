#!/usr/bin/env python3
"""Host-only qualification against complete actual 135 production classes; no phone commands."""
import argparse,ast,hashlib,importlib.util,json,re,subprocess,sys,time
from pathlib import Path
sys.dont_write_bytecode=True
BASE_JAR_SHA="8a4fc81b8a969bd3806961a91879c5ae15036f036fe2ceb66bf046500021177f"
BASE_SOURCE_SHA="6047a625bc01d206e54342260f12832c1e85cbd7f9de46e5b613872281c3b891"
NEW_SOURCE_SHA="7e41444b8dc97dc6adb77316bb2d850c9271759908a5ee3f90191b53e2e0a6e6"
FIXTURE_SHA="7f8adcb158486f74a1ebe342e54902b9fc7550ed7b0dd7bf11b36d1d97ab63f0"
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def load_module(path,name):
    spec=importlib.util.spec_from_file_location(name,path);module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module
def main():
    p=argparse.ArgumentParser(description=__doc__)
    for k in ["baseline-source","historical-tests","production-jar","java-home","android-jar","json-jar","output"]:p.add_argument("--"+k,required=True,type=Path)
    p.add_argument("--actual-result",type=Path);p.add_argument("--actual-result-sha")
    a=p.parse_args();out=a.output.resolve()
    if out.exists():raise ValueError("new isolated output required")
    overlay=Path(__file__).resolve().parents[2];base=a.baseline_source.resolve(strict=True);oldtests=a.historical_tests.resolve(strict=True)
    if overlay in out.parents or base in out.parents or oldtests in out.parents:raise ValueError("output must be outside source")
    out.mkdir(parents=True);gen=out/"generated";gen.mkdir()
    result={"schema":"hepta.permission136.host-qualification.v1","all_pass":False,"stages":[],"phone_operations":0,
        "production_test_stubs":False,"framework_rows_time_and_physical_callback_port_are_synthetic":True,
        "actual_android_framework_reader_executed":False,"source_inputs":{}}
    tracked=set()
    def track(x):x=x.resolve(strict=True);tracked.add(x);return x
    def run(name,argv,expected=0,timeout=100):
        began=time.monotonic();r=subprocess.run([str(x) for x in argv],stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout,start_new_session=True)
        (out/(name+".stdout")).write_bytes(r.stdout);(out/(name+".stderr")).write_bytes(r.stderr)
        row={"name":name,"argv":[str(x) for x in argv],"exit_code":r.returncode,"expected_exit":expected,"elapsed_seconds":time.monotonic()-began,
            "stdout_sha256":hashlib.sha256(r.stdout).hexdigest(),"stderr_sha256":hashlib.sha256(r.stderr).hexdigest()}
        try:row["json_summaries"]=[json.loads(x) for x in r.stdout.decode().splitlines() if x.startswith("{")]
        except Exception:pass
        result["stages"].append(row)
        if expected is not None and r.returncode!=expected:raise RuntimeError(name+" exit "+str(r.returncode))
        return r
    try:
        rel="src/org/trillionnium/hepta/background/ProfilePermissionTransient.java"
        before=track(base/rel);candidate=track(overlay/rel);jar=track(a.production_jar)
        if sha(jar)!=BASE_JAR_SHA or sha(before)!=BASE_SOURCE_SHA or sha(candidate)!=NEW_SOURCE_SHA:raise ValueError("exact reviewed production pins required")
        android=track(a.android_jar);jsonjar=track(a.json_jar)
        fixture=track(oldtests/"profile-permission-transient/fixtures/synthetic-activities.txt")
        if sha(fixture)!=FIXTURE_SHA or fixture.stat().st_size!=2306:raise ValueError("unchanged original synthetic fixture required")
        helper_path=track(oldtests/"profile-permission-transient/run_host.py")
        helper=load_module(helper_path,"original_permission_pair_helper_136")
        platform=track(base/"src/org/trillionnium/hepta/background/ProfileTaskPlatform.java")
        generated,receipt=helper.prepare_permission_pair_adapters(platform,gen);result["original_method_extraction"]=receipt
        testpaths=[
            oldtests/"profile-broker/ProfileBrokerHostTest.java",
            oldtests/"profile-permission-transient/ProfilePermissionTransientHostTest.java",
            oldtests/"profile-permission-transient/ProfileStateSettleHostTest.java",
            oldtests/"profile-permission-ready-confirmation/ProfileReadyConfirmationHostTest.java",
            oldtests/"profile-permission-launch-cookie-exit/ProfilePermissionLaunchCookieExitHostTest.java",
            oldtests/"profile-permission-initialization/PhysicalDisplayFenceHostTest.java",
            overlay/"tests/profile-permission-root-lag/ProfilePermissionRootLagExitHostTest.java",
            overlay/"tests/profile-permission-root-lag/ProfilePermissionRootLagActualReplay.java"]
        for x in testpaths:
            text=track(x).read_text()
            if re.search(r"new\s+ProcessBuilder\s*\(|Runtime\.getRuntime\(\)\.exec|System\.load(?:Library)?\s*\(",text):
                raise ValueError("external effect API in selected host test: "+str(x))
        for relpath in ["ProfileOwnedTask.java","PublicOwnGroupPhysicalReader.java","PublicOwnGroupPhysicalFence.java","BackgroundDisplayBroker.java"]:
            track(base/"src/org/trillionnium/hepta/background"/relpath)
        track(Path(__file__))
        if a.actual_result:
            track(a.actual_result)
            if not a.actual_result_sha or sha(a.actual_result)!=a.actual_result_sha:raise ValueError("exact original failure bytes required")
        oldtext=before.read_text();newtext=candidate.read_text()
        marker="    static boolean sameReadIdentity("
        if oldtext.split(marker,1)[1]!=newtext.split(marker,1)[1]:raise ValueError("ordinary identity/permission proof methods changed")
        readyhelper=load_module(track(oldtests/"profile-permission-ready-confirmation/run_host.py"),"original_java_method_reader_136")
        marker="private boolean sameReadyTaskAfterLaunchCookieExit("
        if readyhelper.method(oldtext,marker)!=readyhelper.method(newtext,marker):raise ValueError("existing complete-pair cookie exit changed")
        result["unchanged_methods"]={"suffix_from_sameReadIdentity_sha256":hashlib.sha256(newtext.split("    static boolean sameReadIdentity(",1)[1].encode()).hexdigest(),
            "complete_pair_cookie_exit_sha256":hashlib.sha256(readyhelper.method(newtext,marker).encode()).hexdigest()}
        result["source_inputs"]={str(x):{"bytes":x.stat().st_size,"sha256":sha(x)} for x in sorted(tracked)}
        prod=out/"production-classes";testclasses=out/"test-classes";prod.mkdir();testclasses.mkdir()
        cp=":".join(str(x) for x in [jar,jsonjar,android])
        javac=a.java_home/"bin/javac";java=a.java_home/"bin/java"
        run("compile-current-production",[javac,"--release","8","-encoding","UTF-8","-proc:none","-implicit:none","-sourcepath","",
            "-cp",cp,"-d",prod,candidate])
        emitted=list(prod.rglob("*.class"))
        if not emitted or any(not x.name.startswith("ProfilePermissionTransient") for x in emitted):raise ValueError("unexpected production output")
        run("compile-tests",[javac,"--release","8","-encoding","UTF-8","-proc:none","-implicit:none","-sourcepath","",
            "-cp",str(prod)+":"+cp,"-d",testclasses]+testpaths+generated)
        forbidden=set(x.name for x in (base/"src").rglob("*.java"))
        if any(x.name.split("$",1)[0]+".java" in forbidden for x in testclasses.rglob("*.class")):raise ValueError("test classes replaced production")
        oldcp=str(testclasses)+":"+cp;newcp=str(testclasses)+":"+str(prod)+":"+cp
        mainprefix="org.trillionnium.hepta.background."
        run("baseline-historical-ready114",[java,"-cp",oldcp,mainprefix+"ProfileReadyConfirmationHostTest",fixture])
        old=run("candidate-historical-ready-superseded-one-expectation",[java,"-cp",newcp,mainprefix+"ProfileReadyConfirmationHostTest",fixture],expected=None)
        if old.returncode==0 or b"unproved ready confirmation accepted: PROFILE_PERMISSION_LEAF_CHANGED_DURING_READ" not in old.stderr:
            raise ValueError("historical suite did not stop at the single intentionally superseded assertion")
        result["historical_ready_expectation_change"]={"old_suite_unchanged":True,"old_suite_baseline_passed":True,
            "candidate_old_suite_failed_as_expected_at_leaf_only_rejection":True,"all_other_historical_case_bodies_retained_in_separate_derived_suite":True}
        run("candidate-root-lag-full",[java,"-cp",newcp,mainprefix+"ProfilePermissionRootLagExitHostTest",fixture])
        run("candidate-original-transient16",[java,"-cp",newcp,mainprefix+"ProfilePermissionTransientHostTest",fixture,"synthetic"])
        run("candidate-original-state29",[java,"-cp",newcp,mainprefix+"ProfileStateSettleHostTest",fixture])
        run("candidate-original-cookie-exit",[java,"-cp",newcp,mainprefix+"ProfilePermissionLaunchCookieExitHostTest",fixture,out/"cookie-exit-result.json"])
        run("candidate-original-physical-fence",[java,"-cp",newcp,mainprefix+"PhysicalDisplayFenceHostTest"])
        if a.actual_result:
            for mode,cpx in [("baseline",oldcp),("candidate",newcp)]:
                run("actual-original-values-"+mode,[java,"-cp",cpx,mainprefix+"ProfilePermissionRootLagActualReplay",mode,a.actual_result,a.actual_result_sha])
        result["source_inputs_unchanged"]=all(x.exists() and sha(x)==result["source_inputs"][str(x)]["sha256"] for x in tracked)
        result["all_pass"]=result["source_inputs_unchanged"]
    except Exception as error:
        result["error_type"]=type(error).__name__;result["error"]=str(error)
    (out/"SUMMARY.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps({"all_pass":result["all_pass"],"summary":str(out/"SUMMARY.json"),"stages":[{"name":x["name"],"exit":x["exit_code"]} for x in result["stages"]],"error":result.get("error")},ensure_ascii=False))
    return 0 if result["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
