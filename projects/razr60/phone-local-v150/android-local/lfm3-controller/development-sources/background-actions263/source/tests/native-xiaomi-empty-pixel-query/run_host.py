#!/usr/bin/env python3
"""Compile only the two replay test classes against a complete production JAR.

The original task archive and original saved preference string are external
inputs. This runner does not acquire evidence, connect to a device, or perform
a UI action. It refuses to overwrite an existing output directory.
"""
import argparse,hashlib,json,pathlib,subprocess,sys,zipfile

def digest(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()

def ref(p):
    return {"path":str(p),"bytes":p.stat().st_size,"sha256":digest(p)}

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    for name in ("compiled-app","baseline-app","java-home","android-jar","json-jar","task-dir","settings-json","out"):
        ap.add_argument("--"+name,required=True,type=pathlib.Path)
    a=ap.parse_args()
    out=a.out.resolve()
    if out.exists():raise ValueError("new isolated output directory required")
    for p in (a.compiled_app,a.baseline_app,a.android_jar,a.json_jar,a.settings_json):
        if not p.is_file():raise ValueError("required input file missing: "+str(p))
    if not a.task_dir.is_dir():raise ValueError("external original task directory required")
    out.mkdir(parents=True);classes=out/"test-classes";classes.mkdir()
    source=pathlib.Path(__file__).resolve().parent
    sources=[source/"XiaomiEmptyPixelActualReplay.java",source/"XiaomiEmptyPixelSessionReplay.java"]
    # Preserve the complete original input closure; no filtered record may be
    # substituted for the original receipt or PNG.
    input_paths=[a.settings_json]
    input_paths.extend(sorted(p for p in a.task_dir.iterdir() if p.is_file()))
    original={str(p):digest(p) for p in input_paths}
    report={"schema":"hepta.xiaomi-empty-pixel-public-host.v1","passed":False,"phone_operations":0,
            "Android_input_API_invoked":False,"complete_device_business_replay_claimed":False,
            "stages":[],"test_sources":[ref(p) for p in sources],
            "production":ref(a.compiled_app),"baseline":ref(a.baseline_app),
            "external_original_input_hashes":original}
    def run(label,argv):
        argv=list(map(str,argv))
        p=subprocess.run(argv,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)
        (out/(label+".stdout")).write_bytes(p.stdout);(out/(label+".stderr")).write_bytes(p.stderr)
        report["stages"].append({"label":label,"argv":argv,"exit_code":p.returncode})
        print(json.dumps({"label":label,"exit_code":p.returncode}),flush=True)
        if p.returncode:raise RuntimeError(label+" failed; original output preserved")
    try:
        cp=":".join(map(str,[a.compiled_app,a.json_jar,a.android_jar]))
        run("compile-tests",[a.java_home/"bin/javac","--release","8","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp,"-d",classes,*sources])
        test_names={p.relative_to(classes).as_posix()for p in classes.rglob("*.class")}
        for jar in (a.compiled_app,a.baseline_app):
            with zipfile.ZipFile(jar) as z:
                if test_names.intersection(z.namelist()):raise ValueError("production class override is forbidden")
        report["production_class_override"]=False
        for mode,jar in (("baseline",a.baseline_app),("candidate",a.compiled_app)):
            cp=":".join(map(str,[classes,jar,a.json_jar,a.android_jar]))
            for short,klass in (("immutable","XiaomiEmptyPixelActualReplay"),("session","XiaomiEmptyPixelSessionReplay")):
                result=out/(mode+"-"+short+".json")
                argv=[a.java_home/"bin/java","-cp",cp,"org.trillionnium.hepta.local."+klass,mode,result,a.task_dir]
                if short=="session":argv.append(a.settings_json)
                run(mode+"-"+short,argv)
                data=json.loads(result.read_text())
                if data.get("passed") is not True:raise ValueError("actual test result did not pass")
                report.setdefault("counts",{})[mode+"-"+short]={"cases":data["case_count"],"assertions":data["assertions"]}
        if {str(p):digest(p)for p in input_paths}!=original:raise ValueError("original input changed")
        if sorted(str(p)for p in a.task_dir.iterdir()if p.is_file())!=sorted(str(p)for p in input_paths[1:]):raise ValueError("original input membership changed")
        report["external_original_inputs_unchanged"]=True
        report["passed"]=True
    except BaseException as e:
        report["error"]=repr(e)
    finally:
        (out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps({"passed":report["passed"],"counts":report.get("counts"),"result":ref(out/"RESULT.json")}))
    return 0 if report["passed"] else 1

if __name__=="__main__":
    sys.exit(main())
