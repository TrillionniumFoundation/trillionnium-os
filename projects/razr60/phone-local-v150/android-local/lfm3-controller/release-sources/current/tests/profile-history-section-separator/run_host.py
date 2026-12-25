#!/usr/bin/env python3
"""Finite HOST regression against two complete production JARs.
Only the public synthetic test class is compiled. No network or device commands."""
import argparse
import hashlib
import json
import pathlib
import subprocess
import time

def ref(value):
    p=pathlib.Path(value).resolve(strict=True)
    b=p.read_bytes()
    return {"path":str(p),"bytes":len(b),"sha256":hashlib.sha256(b).hexdigest()}

def main():
    p=argparse.ArgumentParser()
    for name in ("app-jar","app-sha256","baseline-app-jar","baseline-app-sha256",
                 "java","javac","android-jar","json-jar","out"):
        p.add_argument("--"+name,required=True)
    a=p.parse_args()
    app=ref(a.app_jar)
    baseline=ref(a.baseline_app_jar)
    assert app["sha256"]==a.app_sha256
    assert baseline["sha256"]==a.baseline_app_sha256
    tools={k:ref(getattr(a,k)) for k in ("java","javac","android_jar","json_jar")}
    src=pathlib.Path(__file__).with_name("ProfileHistorySectionSeparatorHostTest.java")
    source=ref(src)
    out=pathlib.Path(a.out)
    out.mkdir(parents=True,exist_ok=False)
    classes=out/"test-classes"
    classes.mkdir()
    cp=":".join([app["path"],tools["json_jar"]["path"],tools["android_jar"]["path"]])
    baseline_cp=":".join([str(classes),baseline["path"],tools["json_jar"]["path"],tools["android_jar"]["path"]])
    steps=[]
    def run(name,argv,timeout):
        start=time.monotonic()
        completed=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=timeout)
        (out/(name+".stdout")).write_bytes(completed.stdout)
        (out/(name+".stderr")).write_bytes(completed.stderr)
        steps.append({"name":name,"argv":argv,"returncode":completed.returncode,
                      "seconds":time.monotonic()-start,
                      "stdout":ref(out/(name+".stdout")),"stderr":ref(out/(name+".stderr"))})
        (out/"STEPS.json").write_text(json.dumps(steps,ensure_ascii=False,indent=2)+"\n")
        if completed.returncode:
            raise RuntimeError(name+" failed")
    compile_argv=[tools["javac"]["path"],"-J-Xmx256m","--release","8","-proc:none","-implicit:none",
                  "-sourcepath","","-encoding","UTF-8","-cp",cp,"-d",str(classes),str(src)]
    run("compile-harness",compile_argv,90)
    generated=sorted(str(f.relative_to(classes)) for f in classes.rglob("*.class"))
    assert generated and all(pathlib.Path(f).name.startswith("ProfileHistorySectionSeparatorHostTest") for f in generated)
    legacy=out/"LEGACY-EVIDENCE.json"
    main_class="org.trillionnium.hepta.background.ProfileHistorySectionSeparatorHostTest"
    run("emit-legacy",[tools["java"]["path"],"-Xmx256m","-cp",baseline_cp,main_class,"emit-legacy",
                       str(out/"LEGACY-RESULT.json"),str(legacy),baseline["path"]],40)
    run("synthetic-archive",[tools["java"]["path"],"-Xmx256m","-cp",str(classes)+":"+cp,main_class,
                             "verify",str(out/"CASES.json"),str(legacy),app["path"]],40)
    cases=json.loads((out/"CASES.json").read_text())
    result={"schema":"hepta.profile-history-section-separator-run.v1","passed":True,
            "compiled_app":app,"baseline_compiled_app":baseline,"tools":tools,"harness":source,
            "test_class_members":generated,"production_overlay":False,"phone_operations":0,
            "case_count":cases["case_count"],"checks":cases["checks"],
            "cases":ref(out/"CASES.json"),"legacy_evidence":ref(legacy),
            "legacy_evidence_origin":"HOST original producer reconstruction, not a phone Snapshot",
            "steps":steps}
    (out/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps({"passed":True,"result":ref(out/"RESULT.json"),"case_count":cases["case_count"],"checks":cases["checks"]}))

if __name__=="__main__":
    main()
