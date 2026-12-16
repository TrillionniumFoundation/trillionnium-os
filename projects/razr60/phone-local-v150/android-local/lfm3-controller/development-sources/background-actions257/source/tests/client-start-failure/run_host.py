#!/usr/bin/env python3
"""Compare original and repaired real cleanup consumer, then bounded first-error storage. No phone access."""
import argparse, hashlib, json, os, subprocess, zipfile
from pathlib import Path
def pin(p):
    raw=Path(p).read_bytes()
    return {"path":str(p),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
def main():
    ap=argparse.ArgumentParser()
    for name in ("compiled-app","baseline-app","fixture","java-home","android-jar","json-jar","out"):
        ap.add_argument("--"+name,type=Path,required=True)
    a=ap.parse_args();a.out.mkdir(exist_ok=False);classes=a.out/"classes";classes.mkdir()
    sources=sorted((Path(__file__).resolve().parent/"src").rglob("*.java"))
    report={"schema":"hepta.client-start-failure-host.v1","passed":False,"phone_operations":0,"stages":[],"inputs":[pin(x) for x in [a.compiled_app,a.baseline_app,a.fixture,a.android_jar,a.json_jar,*sources]]}
    def run(label,cmd):
        r=subprocess.run(list(map(str,cmd)),capture_output=True,timeout=90)
        (a.out/(label+".stdout")).write_bytes(r.stdout);(a.out/(label+".stderr")).write_bytes(r.stderr)
        report["stages"].append({"name":label,"exit":r.returncode})
        if r.returncode:raise RuntimeError(label+": "+r.stderr.decode()[-4000:])
        return r.stdout.decode()
    try:
        cp=os.pathsep.join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
        run("compile",[a.java_home/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",cp,"-d",classes,*sources])
        with zipfile.ZipFile(a.compiled_app) as jar:
            assert not {x.relative_to(classes).as_posix() for x in classes.rglob("*.class")} & set(jar.namelist())
        for label,jar,name,extra in [
            ("baseline",a.baseline_app,"ClosedProfileCleanupHostTest",[a.fixture,"baseline"]),
            ("candidate",a.compiled_app,"ClosedProfileCleanupHostTest",[a.fixture,"candidate"]),
            ("first-error",a.compiled_app,"TaskFailureEvidenceHostTest",[])]:
            cp=os.pathsep.join(map(str,[classes,jar,a.json_jar,a.android_jar]))
            output=run(label,[a.java_home/"bin/java","-cp",cp,"org.trillionnium.hepta.local."+name,*extra])
            report[label]=json.loads(output.strip().splitlines()[-1]);assert report[label]["passed"]
        assert all(pin(x["path"])==x for x in report["inputs"])
        report["passed"]=True
    finally:
        (a.out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
        print(json.dumps({"passed":report["passed"],"result":pin(a.out/"RESULT.json")}))
if __name__=="__main__":main()
