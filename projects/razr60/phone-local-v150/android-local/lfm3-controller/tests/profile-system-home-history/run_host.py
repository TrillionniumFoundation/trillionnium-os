#!/usr/bin/env python3
"""Portable host regression: current source closure, synthetic history only by default.
Requires an installed JDK, a standard Android SDK android.jar, and org.json
20240303. It never invokes adb, installs/signs an APK, changes phone files, or
executes an Android cleanup. Optional real dumps are read only outside source.
"""
from pathlib import Path
import argparse,hashlib,json,os,subprocess,time,traceback

def ref(p):
    b=p.read_bytes();return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}
def main():
    ap=argparse.ArgumentParser()
    for name in ("source","output","java-home","android-jar","json-jar"):ap.add_argument("--"+name,required=True,type=Path)
    ap.add_argument("--history-source",type=Path)
    ap.add_argument("--actual-marker",type=Path);ap.add_argument("--actual-recents",type=Path);ap.add_argument("--actual-activities",type=Path)
    ap.add_argument("--expected-actual-error")
    a=ap.parse_args();s=a.source.resolve(strict=True);o=a.output.resolve();jdk=a.java_home.resolve(strict=True)
    android=a.android_jar.resolve(strict=True);jar=a.json_jar.resolve(strict=True)
    assert not o.exists() and s not in o.parents and o!=s
    assert hashlib.sha256(jar.read_bytes()).hexdigest()=="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
    actual=[a.actual_marker,a.actual_recents,a.actual_activities];assert all(actual) or not any(actual)
    assert not a.expected_actual_error or all(actual)
    history=a.history_source.resolve(strict=True) if a.history_source else s/"src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java"
    test=Path(__file__).with_name("ProfileSystemHomeHistoryHostTest.java")
    o.mkdir(parents=True);classes=o/"classes";classes.mkdir()
    inputs=[ref(p) for p in sorted((s/"src").rglob("*.java"))]+[ref(history),ref(test)]
    report={"schema":"hepta.profile-system-home-history-qualification.v1","passed":False,"phone_operations":0,
            "android_runtime":False,"business_verified":False,"cleanup_granted":False,
            "source_before":inputs,"compiler":ref(jdk/"bin/javac"),"android_jar":ref(android),"json_jar":ref(jar),"commands":[]}
    env=dict(os.environ);env["JAVA_HOME"]=str(jdk);env["PATH"]=str(jdk/"bin")+":/usr/bin:/bin"
    for key in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(key,None)
    def run(name,args):
        start=time.monotonic();p=subprocess.run([str(x) for x in args],cwd=o,env=env,capture_output=True,timeout=180)
        (o/(name+".stdout")).write_bytes(p.stdout);(o/(name+".stderr")).write_bytes(p.stderr)
        report["commands"].append({"stage":name,"argv":[str(x) for x in args],"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-start,
                                  "stdout":ref(o/(name+".stdout")),"stderr":ref(o/(name+".stderr"))})
        print(json.dumps({"stage":name,"exit_code":p.returncode}),flush=True)
        if p.returncode:raise RuntimeError(name+": "+p.stderr.decode(errors="replace")[-12000:])
    try:
        cp=str(jar)+os.pathsep+str(android)
        run("compile",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,
                       "-sourcepath",s/"src","-d",classes,history,test])
        runtime=str(classes)+os.pathsep+cp
        if not a.expected_actual_error:
            run("synthetic-cases",[jdk/"bin/java","-cp",runtime,"org.trillionnium.hepta.background.ProfileSystemHomeHistoryHostTest",o/"SYNTHETIC.json"])
            report["synthetic"]=json.loads((o/"SYNTHETIC.json").read_text());assert report["synthetic"]["passed"]
        if all(actual):
            args=[jdk/"bin/java","-cp",runtime,"org.trillionnium.hepta.background.ProfileSystemHomeHistoryHostTest",o/"ACTUAL.json","actual",*actual]
            if a.expected_actual_error:args.append(a.expected_actual_error)
            run("actual-raw-cases",args);report["actual"]=json.loads((o/"ACTUAL.json").read_text());assert report["actual"]["passed"]
            report["actual_inputs"]=[ref(p.resolve(strict=True)) for p in actual]
        report["source_after"]=[ref(p) for p in sorted((s/"src").rglob("*.java"))]+[ref(history),ref(test)]
        assert inputs==report["source_after"]
        report["classes"]=[ref(p) for p in sorted(classes.rglob("*.class"))]
        report["passed"]=True
    except Exception as e:report["error"]=repr(e);report["traceback"]=traceback.format_exc()
    with (o/"RESULT.json").open("x") as f:json.dump(report,f,indent=2);f.write("\n")
    print(json.dumps({"passed":report["passed"],"result":str(o/"RESULT.json"),"error":report.get("error")}),flush=True)
    return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
