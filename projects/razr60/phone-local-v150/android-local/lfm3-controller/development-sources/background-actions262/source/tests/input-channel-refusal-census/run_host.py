#!/usr/bin/env python3
"""Same final JAR, real old failure envelope, and explicitly authored input-census bounds."""
import argparse, hashlib, json, os, pathlib, subprocess, tempfile, traceback, zipfile
P=pathlib.Path("/home/qq/hepta-razr-941a-20261205")
HERE=pathlib.Path(__file__).resolve().parent
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def family(jar):
    with zipfile.ZipFile(jar) as archive:
        return {name:hashlib.sha256(archive.read(name)).hexdigest() for name in sorted(archive.namelist())
                if name.endswith(".class") and name.startswith(("org/trillionnium/hepta/background/InputChannelIsolation",
                                                               "org/trillionnium/hepta/background/BackgroundDisplayBroker"))}
def main():
    ap=argparse.ArgumentParser()
    for key in ("source","compiled-app","baseline","fixture","out"): ap.add_argument("--"+key,required=True,type=pathlib.Path)
    a=ap.parse_args();out=a.out.resolve();out.mkdir(parents=True,exist_ok=False)
    pin=json.loads((HERE/"qualification-pins.json").read_text())
    result={"schema":"hepta.input-channel-refusal-census-final-jar.v1","passed":False,
            "phone_operations":0,"android_runtime_calls":0,"model_inference":False,
            "actual_historical_failed_census_available":False,"authored_census_is_actual_phone_census":False,
            "business_success_claimed":False,"steps":[]}
    def save(): (out/"RESULT.json").write_text(json.dumps(result,indent=2)+"\n")
    def run(label,argv):
        argv=list(map(str,argv));pr=subprocess.run(argv,capture_output=True,timeout=180)
        (out/(label+".stdout")).write_bytes(pr.stdout);(out/(label+".stderr")).write_bytes(pr.stderr)
        result["steps"].append({"name":label,"argv":argv,"exit_code":pr.returncode,
            "stdout_sha256":sha(out/(label+".stdout")),"stderr_sha256":sha(out/(label+".stderr"))});save()
        if pr.returncode: raise AssertionError(label+": "+pr.stderr.decode(errors="replace")[-5000:]+pr.stdout.decode(errors="replace")[-5000:])
        return pr
    try:
        src=a.source.resolve();jar=a.compiled_app.resolve();base=a.baseline.resolve();fixture=a.fixture.resolve()
        assert sha(base)==pin["baseline_jar_sha256"],"frozen 163 baseline JAR"
        assert family(jar)==pin["qualified_class_family_sha256s"],"exact reviewed two production class families"
        assert {k:sha(src/k) for k in pin["production_source_sha256s"]}==pin["production_source_sha256s"],"reviewed production source pins"
        assert {k:sha(src/k) for k in pin["baseline_test_sha256s"]}==pin["baseline_test_sha256s"],"all old 256 test files unchanged"
        actual={p.name:sha(p) for p in sorted(fixture.iterdir()) if p.is_file()}
        assert actual==pin["actual_task_file_sha256s"],"complete immutable actual 71 originals"
        current_src={str(p.relative_to(src)):sha(p) for p in sorted((src/"src").rglob("*.java"))}
        assert len(current_src)==304,"expected unchanged 304 production classes"
        java=HERE/"InputChannelRefusalCensusReplay.java"
        assert sha(java)==pin["test_java_sha256"],"frozen replay source"
        before={str(p):sha(p) for p in [jar,base,HERE/"qualification-pins.json",java,pathlib.Path(__file__).resolve()]}
        jdk=P/"toolchains-audit-r1/jdk-17.0.21+9"
        deps=[P/"toolchains-audit-r1/json-20240303.jar",P/"toolchain-android-r1/platform-api36/android-36/android.jar",
              P/"candidate149-integrated-r1/compile-only-window-infos.jar"]
        result.update(compiled_app={"path":str(jar),"sha256":sha(jar),"bytes":jar.stat().st_size},
                      baseline={"path":str(base),"sha256":sha(base)},source_count=len(current_src),
                      exact_production_class_family_sha256s=family(jar),
                      actual_original_count=len(actual),original_test_file_count=len(pin["baseline_test_sha256s"]),
                      fixture_sha256s=actual,test_java_sha256=sha(java),dependency_sha256s={str(p):sha(p) for p in deps})
        with tempfile.TemporaryDirectory(prefix="hepta-input-census164-",dir="/tmp") as temporary:
            classes=pathlib.Path(temporary)/"classes";classes.mkdir()
            run("compile-host-replay",[jdk/"bin/javac","--release","8","-proc:none","-implicit:none","-encoding","UTF-8",
                 "-sourcepath","","-classpath",os.pathsep.join(map(str,[base,*deps])),"-d",classes,java])
            compiled=list(classes.rglob("*.class"))
            assert compiled and all(p.name.startswith("InputChannelRefusalCensusReplay") for p in compiled),"no production shadow classes"
            summaries={}
            for mode,production in [("baseline",base),("candidate",jar)]:
                record=out/(mode+"-RESULT.json")
                run(mode,[jdk/"bin/java","-classpath",os.pathsep.join(map(str,[classes,production,*deps])),
                    "org.trillionnium.hepta.background.InputChannelRefusalCensusReplay",mode,fixture,record])
                decoded=json.loads(record.read_text());assert decoded["passed"] is True
                summaries[mode]={"case_count":decoded["case_count"],"assertions":decoded["assertions"],
                                 "path":str(record),"sha256":sha(record)}
            old=json.loads((out/"baseline-RESULT.json").read_text());new=json.loads((out/"candidate-RESULT.json").read_text())
            assert old["admission_decisions"]==new["admission_decisions"],"all original read-only gates preserved"
            assert old["canonical_fingerprints"]==new["canonical_fingerprints"],"original canonical ordering/hash unchanged"
            result.update(results=summaries,admission_decisions_identical=True,canonical_fingerprints_identical=True,
                          canonical_fingerprints=new["canonical_fingerprints"],admission_decisions=new["admission_decisions"],
                          no_production_classes_shadowed=True)
        assert before=={p:sha(pathlib.Path(p)) for p in before},"test inputs unchanged"
        assert actual=={p.name:sha(p) for p in sorted(fixture.iterdir()) if p.is_file()},"originals changed"
        assert current_src=={str(p.relative_to(src)):sha(p) for p in sorted((src/"src").rglob("*.java"))},"source changed"
        assert {k:sha(src/k) for k in pin["baseline_test_sha256s"]}==pin["baseline_test_sha256s"],"old tests changed"
        result.update(passed=True,actual_originals_unchanged=True,production_sources_unchanged=True,
                      baseline_tests_unchanged=True,compiled_app_unchanged=True,
                      range_note="Baseline and candidate overlap; case/assertion counts are not added as independent coverage.")
    except BaseException as error:
        result.update(error=str(error),traceback=traceback.format_exc())
    save();print(json.dumps({"passed":result["passed"],"result":str(out/"RESULT.json"),
                           "sha256":sha(out/"RESULT.json"),"results":result.get("results"),"error":result.get("error")}),flush=True)
    raise SystemExit(0 if result["passed"] else 1)
if __name__=="__main__": main()
