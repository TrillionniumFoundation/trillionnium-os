#!/usr/bin/env python3
"""Test the exact model-only hash fence with explicit host policy fault injection."""
import argparse, hashlib, json, shutil, subprocess
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def pin(path):
    raw=Path(path).read_bytes()
    return {"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--out",type=Path,required=True)
    p.add_argument("--cxx",default=shutil.which("c++"))
    a=p.parse_args();out=a.out.resolve()
    if out.exists() or ROOT==out or ROOT in out.parents:
        raise ValueError("fresh output outside source required")
    out.mkdir(parents=True)
    names=["native/vlm-worker.cpp","tests/hash-fence-policy-fixture.cpp","tools/test_hash_fence.py"]
    before={name:pin(ROOT/name) for name in names}
    report={"schema":"hepta.model-hash-fence-host-run.v1","passed":False,"sources":before,
            "phone_contacted":False,"model_inference_performed":False,
            "authority_oracle":"explicit host Request::check and clock/parent/signal injection",
            "android_process_or_owner_qualification_performed":False,"commands":[]}
    try:
        worker=(ROOT/names[0]).read_text()
        start=worker.index("    struct HashFence {")
        end=worker.index("    Held *pin(",start)
        fragment=worker[start:end]
        if worker.count("    struct HashFence {")!=1 or "Request::progress remains unchanged" not in worker:
            raise ValueError("model hash fence extraction boundary differs")
        fixture=(ROOT/names[1]).read_text()
        marker="/* HEPTA_EXACT_PRODUCTION_HASH_FENCE */\n"
        if fixture.count(marker)!=1:
            raise ValueError("fixture extraction slot differs")
        generated=fixture.replace(marker,fragment)
        (out/"actual-hash-fence.cpp").write_text(generated)
        report["extraction"]={"production_fragment":pin(ROOT/names[0]),
                "fragment_bytes":len(fragment.encode()),
                "fragment_sha256":hashlib.sha256(fragment.encode()).hexdigest(),
                "generated_source":pin(out/"actual-hash-fence.cpp"),
                "actual_production_fragment_executed":True}
        if not a.cxx:raise ValueError("existing C++17 compiler required")
        commands=[("compile",[a.cxx,"-std=c++17","-O2","-Wall","-Wextra","-Werror",
                     out/"actual-hash-fence.cpp","-o",out/"hash-fence-test"]),
                  ("execute",[out/"hash-fence-test"])]
        for name,argv in commands:
            argv=list(map(str,argv))
            result=subprocess.run(argv,capture_output=True,timeout=60)
            (out/(name+".stdout")).write_bytes(result.stdout)
            (out/(name+".stderr")).write_bytes(result.stderr)
            report["commands"].append({"name":name,"argv":argv,"exit_code":result.returncode,
                    "stdout":pin(out/(name+".stdout")),"stderr":pin(out/(name+".stderr"))})
            if result.returncode:raise RuntimeError(name+" failed")
        report["result"]=json.loads(result.stdout)
        if report["result"].get("passed") is not True or report["result"].get("cases")!=20 or report["result"].get("assertions")!=3145:
            raise ValueError("hash fence policy case membership differs")
        report["sources_unchanged"]=before=={name:pin(ROOT/name) for name in names}
        if not report["sources_unchanged"]:raise ValueError("source changed")
        report["passed"]=True
    except Exception as error:report["error"]=str(error)
    finally:
        (out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n")
        print(json.dumps({"passed":report["passed"],"result":report.get("result"),"error":report.get("error")}))
    return 0 if report["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
