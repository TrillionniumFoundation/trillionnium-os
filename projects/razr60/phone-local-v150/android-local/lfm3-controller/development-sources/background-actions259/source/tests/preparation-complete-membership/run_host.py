#!/usr/bin/env python3
"""Run exact complete-membership producer/consumer contracts; no phone IO."""
from pathlib import Path
import argparse,hashlib,json,subprocess,sys,zipfile

def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
    here=Path(__file__).resolve().parent; repo=here.parent.parent
    task=Path("/home/qq/hepta-razr-20261207-6a4173/ctrip154-recovery-membership-fix-r1")
    prior=Path("/home/qq/hepta-razr-941a-20261205"); parent=task.parent
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--app-jar",type=Path)
    ap.add_argument("--out",required=True,type=Path)
    ap.add_argument("--fixture",type=Path,default=task/"qualification-r1/fixture")
    ap.add_argument("--baseline",type=Path,default=parent/"integration154/build154-r1/compiled-app.jar")
    ap.add_argument("--recent",type=Path,default=parent/"ctrip153-term-reconcile-readonly-r1/reconcile-RECENTS.txt")
    args=ap.parse_args();out=args.out;out.mkdir(parents=True,exist_ok=True)
    jdk=prior/"toolchains-audit-r1/jdk-17.0.21+9"; donor=prior/"candidate149-integrated-r1"
    android=prior/"toolchain-android-r1/platform-api36/android-36/android.jar"
    header=donor/"compile-only-window-infos.jar";jsonjar=prior/"toolchains-audit-r1/json-20240303.jar"
    pins=json.loads((repo/"native/calendar-ocr-runtime-pins.json").read_text())
    jars=[donor/"ocr-java"/Path(row["path"]).name for row in pins["java_jars"]]
    for row,p in zip(pins["java_jars"],jars):assert p.stat().st_size==row["bytes"] and sha(p)==row["sha256"]
    dependencies=[jsonjar,android,header,*jars];source_count=None
    if args.app_jar is None:
        classes=out/"classes";classes.mkdir(exist_ok=True);sources=sorted((repo/"src").rglob("*.java"));source_count=len(sources)
        cp=":".join(map(str,[android,header,*jars]))
        p=subprocess.run([str(jdk/"bin/javac"),"--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",str(classes),*map(str,sources)],capture_output=True,text=True)
        (out/"javac.stdout").write_text(p.stdout);(out/"javac.stderr").write_text(p.stderr)
        print("PRODUCTION_COMPILE",p.returncode,source_count,p.stderr[-2000:],flush=True)
        if p.returncode:return p.returncode
        args.app_jar=out/"compiled-app.jar"
        with zipfile.ZipFile(args.app_jar,"w",zipfile.ZIP_DEFLATED) as z:
            for file in sorted(classes.rglob("*.class")):z.write(file,file.relative_to(classes).as_posix())
    fixture_files=[p for p in args.fixture.rglob("*") if p.is_file()]
    before={str(p):sha(p) for p in fixture_files+[args.app_jar,args.baseline,args.recent]}
    classes=out/"test-classes";classes.mkdir(exist_ok=True)
    sources=sorted(here.rglob("*.java"));cp=":".join(map(str,[args.app_jar,*dependencies]))
    p=subprocess.run([str(jdk/"bin/javac"),"--release","8","-proc:none","-encoding","UTF-8","-classpath",cp,"-d",str(classes),*map(str,sources)],capture_output=True,text=True)
    (out/"test-javac.stdout").write_text(p.stdout);(out/"test-javac.stderr").write_text(p.stderr)
    print("TEST_COMPILE",p.returncode,p.stderr[-4000:],flush=True)
    if p.returncode:return p.returncode
    results=[]
    for mode,jar in [("baseline",args.baseline),("candidate",args.app_jar)]:
        cp=":".join(map(str,[classes,jar,*dependencies]))
        p=subprocess.run([str(jdk/"bin/java"),"-cp",cp,"org.trillionnium.hepta.background.PreparationMembershipProducerHostTest",mode,str(args.fixture),str(args.recent)],capture_output=True,text=True)
        (out/(mode+".stdout")).write_text(p.stdout);(out/(mode+".stderr")).write_text(p.stderr)
        row={"name":mode,"exit_code":p.returncode}
        if p.returncode==0:row["report"]=json.loads(p.stdout.strip().splitlines()[-1])
        results.append(row);print("TEST",json.dumps(row),p.stderr[-5000:],flush=True)
        if p.returncode:break
    unchanged=all(sha(Path(p))==value for p,value in before.items())
    passed=len(results)==2 and all(x["exit_code"]==0 for x in results) and unchanged
    result={"schema":"hepta.preparation-membership-qualification.v1","passed":passed,"production_source_count":source_count,
            "app_jar":str(args.app_jar),"app_jar_sha256":sha(args.app_jar),"baseline_jar":str(args.baseline),"baseline_sha256":sha(args.baseline),
            "test_source_sha256":{str(p.relative_to(here)):sha(p) for p in sources},"results":results,
            "originals_unchanged":unchanged,"fixture_manifest":str(args.fixture/"ORIGINALS.json"),
            "fixture_manifest_sha256":sha(args.fixture/"ORIGINALS.json"),"phone_operations":0,"current_absence_proved":False}
    (out/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n");print("RESULT",json.dumps(result),flush=True)
    return 0 if passed else 1
if __name__=="__main__":sys.exit(main())
