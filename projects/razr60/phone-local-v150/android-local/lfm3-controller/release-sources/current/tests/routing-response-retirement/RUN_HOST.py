#!/usr/bin/env python3
import argparse,hashlib,json,os,subprocess,time,traceback
from pathlib import Path

def digest(raw): return hashlib.sha256(raw).hexdigest()
def pin(path):
    p=Path(path);b=p.read_bytes()
    return {"path":str(p),"bytes":len(b),"sha256":digest(b)}
def read(ref):
    p=Path(ref["path"]);b=p.read_bytes()
    if len(b)!=ref["bytes"] or digest(b)!=ref["sha256"]: raise RuntimeError("input pin differs: "+str(p))
    return b
def save(p,value):
    with p.open("xb") as f:f.write((json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+"\n").encode())
def main():
    ap=argparse.ArgumentParser();ap.add_argument("--inputs",required=True);ap.add_argument("--out",required=True);a=ap.parse_args()
    inp=Path(a.inputs);cfg=json.loads(inp.read_text());out=Path(a.out);out.mkdir()
    result={"schema":"hepta.routing-completed-response.host.v1","passed":False,"Phone_operations":0,"commands":[],"inputs":pin(inp)}
    try:
        assert cfg["schema"]=="hepta.routing-completed-response.inputs.v1"
        jar=cfg["compiled_app"];read(jar);ci=json.loads(read(cfg["compiler_inputs"]))
        for n in ("java","javac"):read(ci["tools"][n])
        deps=ci["javac_dependency_order"]
        bypath={v["path"]:v for v in ci["dependencies"].values()}
        for p in deps:read(bypath[p])
        for r in [cfg["harness"],cfg["worker"]]+cfg["ports"]:read(r)
        java,javac=ci["tools"]["java"]["path"],ci["tools"]["javac"]["path"]
        classes=out/"test-classes";classes.mkdir()
        cp=os.pathsep.join([jar["path"]]+deps)
        def command(name,argv,timeout):
            t=time.monotonic()
            with (out/(name+".stdout")).open("xb") as so,(out/(name+".stderr")).open("xb") as se:
                p=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=so,stderr=se,timeout=timeout,check=False)
            row={"name":name,"argv":argv,"timeout_seconds":timeout,"exit_code":p.returncode,"elapsed_seconds":time.monotonic()-t,
                 "stdout":pin(out/(name+".stdout")),"stderr":pin(out/(name+".stderr"))}
            result["commands"].append(row)
            if p.returncode:raise RuntimeError(name+" exit "+str(p.returncode))
        command("compile-host-harness",[javac,"-J-Xmx256m","-source","8","-target","8","-proc:none","-implicit:none","-sourcepath","","-cp",cp,"-d",str(classes)]
                +[p["path"] for p in cfg["ports"]]+[cfg["harness"]["path"]],60)
        for p in classes.rglob("*.class"):
            rel=p.relative_to(classes).as_posix()
            assert rel.startswith("android/") or rel.startswith("org/trillionnium/hepta/local/RoutingResponseRetirementHost"),rel
        production_path=jar["path"];candidate=cfg.get("candidate_source")
        if candidate:
            read(candidate);overlay=out/"host-only-production-overlay";overlay.mkdir()
            command("compile-single-host-candidate",[javac,"-J-Xmx384m","--release","8","-proc:none","-implicit:none","-sourcepath","","-cp",cp,"-d",str(overlay),candidate["path"]],90)
            members=sorted(p.relative_to(overlay).as_posix() for p in overlay.rglob("*.class"))
            assert members and all(p.startswith("org/trillionnium/hepta/local/GeneralAppSession") for p in members),members
            production_path=str(overlay);result["host_only_overlay_members"]=members
            result["host_only_overlay"]=True
        else:result["host_only_overlay"]=False
        def execute(label,source_path,compiled,mode):
            args=[java,"-Xmx384m","--add-opens=java.base/java.io=ALL-UNNAMED","--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
                  "-Dhost.uid="+str(os.getuid()),"-cp",os.pathsep.join([str(classes),source_path,compiled["path"]]+deps),
                  "org.trillionnium.hepta.local.RoutingResponseRetirementHost",str(out/label),cfg["worker"]["path"],mode,source_path,compiled["path"]]
            command(label,args,40)
            r=json.loads((out/label/"RESULT.json").read_text())
            assert r["passed"] and r["Phone_operations"]==0 and r["production_routing_method_executed"]
            return r
        old=cfg.get("baseline_jar")
        if old:
            read(old);baseline=execute("baseline",old["path"],old,"baseline")
            assert baseline["cases"]==1 and baseline["results"][0]["process_exit"]==143
            result["baseline_result"]=pin(out/"baseline"/"RESULT.json")
        else:
            baseline_ref=cfg["baseline_result"];baseline=json.loads(read(baseline_ref))
            assert baseline["passed"] and baseline["mode"]=="baseline" and baseline["results"][0]["process_exit"]==143
            result["baseline_result"]=baseline_ref;result["baseline_reused"]=True
        final=execute("candidate",production_path,jar,"candidate")
        assert final["cases"]==4
        result.update(passed=True,cases=final["cases"],checks=final["checks"],candidate_result=pin(out/"candidate"/"RESULT.json"),
                      production_file_count_changed=1,whole_Run_run_executed=False,native_sdk_inference=False,generation_cleanup_claimed=False)
    except BaseException as e:
        result["error"]=type(e).__name__+": "+str(e);result["traceback"]=traceback.format_exc()
    save(out/"RESULT.json",result);print(json.dumps(result,ensure_ascii=False))
    return 0 if result["passed"] else 1
if __name__=="__main__":raise SystemExit(main())
