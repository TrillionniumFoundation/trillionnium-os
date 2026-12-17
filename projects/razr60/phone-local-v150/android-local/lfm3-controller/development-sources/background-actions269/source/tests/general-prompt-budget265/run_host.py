#!/usr/bin/env python3
"""Compile only the two changed production Java sources plus host fixtures."""
from pathlib import Path
import argparse, hashlib, json, os, subprocess, sys, time
P=argparse.ArgumentParser()
P.add_argument("--baseline-root",default="/home/qq/hepta-71b9-production264-r1")
P.add_argument("--candidate-jar",help="Reuse a completed build JAR or changed-class directory; skips production compilation")
P.add_argument("--output")
args=P.parse_args()
root=Path(__file__).resolve().parents[3]
baseline=Path(args.baseline_root)
out=Path(args.output) if args.output else root/"qualification-r2"
out.mkdir(parents=True,exist_ok=False)
jdk=Path("/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin")
source=root/"source"
testdir=Path(__file__).resolve().parent
basejar=baseline/"build-r2/compiled-app.jar"
deps=sorted((baseline/"compiler-dependencies").glob("*.jar"),key=lambda p:(p.name!="json-20240303.jar",p.name))
sep=os.pathsep
patchclasses=out/"changed-classes"; testclasses=out/"test-classes"; empty=out/"empty-sourcepath"
for directory in (patchclasses,testclasses,empty): directory.mkdir()
relative=[
 "src/org/trillionnium/hepta/local/GeneralAppActionHistory.java",
 "src/org/trillionnium/hepta/local/GeneralAppObservation.java"
]
expected=[
 "ab0adcfc1fe527f3e5d1d83cef312c0f6db4937482a10c36a1b531268de56cc5",
 "384f9528b9ac9b3b01ac7ba9ffc74b8944c777492c8f3306395251832cd5b8ed"
]
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
result={"schema":"hepta.general-prompt-budget-qualification.v1","status":"RUNNING",
        "phone_operations":0,"baseline_root":str(baseline),"source_root":str(source),
        "full_app_compile":False,"production_sources_compiled":0,"steps":[],"inputs":[],
        "limitations":"Host renderer regression only; no phone model inference, tool dispatch or task completion proof."}
def save(): (out/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
def run(name,command):
    started=time.time()
    done=subprocess.run([str(x) for x in command],text=True,capture_output=True,timeout=180)
    (out/(name+".stdout.txt")).write_text(done.stdout)
    (out/(name+".stderr.txt")).write_text(done.stderr)
    step={"name":name,"returncode":done.returncode,"seconds":round(time.time()-started,3),
          "stdout":done.stdout,"stderr":done.stderr}
    result["steps"].append(step);save()
    if done.returncode: raise RuntimeError(name+" failed with "+str(done.returncode))
try:
    for rel,wanted in zip(relative,expected):
        path=source/rel
        actual=sha(path)
        if actual!=wanted: raise RuntimeError("candidate source hash mismatch: "+rel)
        result["inputs"].append({"path":str(path),"sha256":actual})
    for path in [basejar,testdir/"GeneralPromptBudget265Test.java",testdir/"ports/android/graphics/Rect.java",Path(__file__)]:
        result["inputs"].append({"path":str(path),"sha256":sha(path)})
    compilecp=sep.join(str(p) for p in [basejar]+deps)
    if args.candidate_jar:
        candidate=Path(args.candidate_jar)
        if candidate.is_dir():
            result["candidate_class_directory"]=str(candidate)
            result["candidate_class_sha256"]={str(p.relative_to(candidate)):sha(p) for p in sorted(candidate.rglob("*.class"))}
            if not result["candidate_class_sha256"]: raise RuntimeError("candidate class directory empty")
        elif candidate.is_file():
            result["inputs"].append({"path":str(candidate),"sha256":sha(candidate)})
        else: raise RuntimeError("candidate artifact missing")
    else:
        candidate=patchclasses
        run("compile-two-changed-production-sources",
            [jdk/"javac","-encoding","UTF-8","-implicit:none","-sourcepath",empty,
             "-classpath",compilecp,"-d",patchclasses]+[source/rel for rel in relative])
        result["production_sources_compiled"]=2
    run("compile-host-test-and-value-port",
        [jdk/"javac","-encoding","UTF-8","-implicit:none","-sourcepath",empty,
         "-classpath",sep.join([str(candidate),compilecp]),"-d",testclasses,
         testdir/"GeneralPromptBudget265Test.java",testdir/"ports/android/graphics/Rect.java"])
    main="org.trillionnium.hepta.local.GeneralPromptBudget265Test"
    run("baseline-regression-reproduction",
        [jdk/"java","-cp",sep.join([str(testclasses),compilecp]),main,"baseline"])
    run("candidate-seven-regressions",
        [jdk/"java","-cp",sep.join([str(testclasses),str(candidate),compilecp]),main,"candidate"])
    result["status"]="PASSED"
except Exception as error:
    result["status"]="FAILED";result["error"]=str(error)
finally:
    save()
print(json.dumps({"status":result["status"],"result":str(out/"RESULT.json"),
                  "production_sources_compiled":result["production_sources_compiled"]},ensure_ascii=False))
sys.exit(0 if result["status"]=="PASSED" else 1)
