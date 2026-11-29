#!/usr/bin/env python3
"""One model-selected detail disclosure using actual production classes.
Original private AX inputs are optional external read-only replays; synthetic
PNG/profile/model/effect vectors are explicitly host-only and never a SKU fact."""
from pathlib import Path
import argparse,hashlib,json,os,runpy,stat,struct,subprocess,time,traceback,zlib
SCHEMA="hepta.native-xiaomi-detail-scroll-host-gate.v1"
JSON_SHA="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
def need(v,m):
    if not v: raise RuntimeError(m)
def sha(b): return hashlib.sha256(b).hexdigest()
def enc(v): return (json.dumps(v,ensure_ascii=False,indent=2,sort_keys=True)+"\n").encode()
def ref(p):
    p=Path(p);a=p.lstat();need(stat.S_ISREG(a.st_mode),"regular file "+str(p));b=p.read_bytes();z=p.lstat()
    need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),"changed file "+str(p))
    return {"path":str(p),"bytes":len(b),"sha256":sha(b)}
def main():
    p=argparse.ArgumentParser()
    for n in ("source","output","java-home","json-jar"): p.add_argument("--"+n,type=Path,required=True)
    p.add_argument("--actual-task",type=Path)
    a=p.parse_args()
    need(all(v.is_absolute() for v in (a.source,a.output,a.java_home,a.json_jar)) and (a.actual_task is None or a.actual_task.is_absolute()),"absolute host-only paths")
    need(not a.output.exists() and a.source not in a.output.parents,"new external output")
    need(ref(a.json_jar)["sha256"]==JSON_SHA,"real pinned org.json")
    a.output.mkdir(mode=0o700)
    result={"schema":SCHEMA,"all_pass":False,"commands":[],"phone_operations":0,"model_inference":False,"business_verified":False,
            "android_runtime":False,"host_fixture_clock_and_png":True,"synthetic_pixel_capture":True,"synthetic_lifecycle_authority":True,"started_epoch":time.time()}
    inputs={}
    def track(p): r=ref(p);inputs[str(p)]=r;return r
    track(Path(__file__).resolve());track(a.json_jar);track(a.java_home/"bin/java");track(a.java_home/"bin/javac")
    env=dict(os.environ,PYTHONDONTWRITEBYTECODE="1")
    for key in ("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","CLASSPATH"):env.pop(key,None)
    def command(name,argv):
        began=time.monotonic()
        with (a.output/(name+".stdout")).open("wb") as out,(a.output/(name+".stderr")).open("wb") as err:
            r=subprocess.run(list(map(str,argv)),cwd=a.source,env=env,stdout=out,stderr=err,timeout=120)
        receipt={"name":name,"argv":list(map(str,argv)),"exit_code":r.returncode,"seconds":time.monotonic()-began,
                 "stdout":ref(a.output/(name+".stdout")),"stderr":ref(a.output/(name+".stderr"))}
        result["commands"].append(receipt)
        if r.returncode:print((a.output/(name+".stderr")).read_text()[-6000:])
        need(r.returncode==0,"host command failed: "+name)
    try:
        h=a.source/"tests/native-search-planning/host_closure.py";track(h)
        host=runpy.run_path(str(h))
        extras=[a.source/rel for rel in (
            "tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java",
            "tests/native-xiaomi-detail-mirror/DetailMirrorHostTest.java",
            "tests/native-xiaomi-product/NativeXiaomiProductPageHostTest.java",
            "tests/native-app-fixtures/NativeXmlFixture.java")]
        paths,proof=host["prepare"](a.source,a.output/"fixture",extras)
        pkg=a.source/"src/org/trillionnium/hepta/local"
        paths.extend([pkg/"PixelNativeCensusEvidence.java",pkg/"NativeXiaomiDetailScroll.java"])
        query=runpy.run_path(str(a.source/"tests/web-flight/run_query_host_tests.py"))
        controller=a.output/"fixture/ports/org/trillionnium/hepta/local/LocalTaskController.java"
        original=controller.read_text().strip();need(original.endswith("}") and "requireLfm3VlToolsSelection" not in original,"original explicit controller IO port")
        production=(pkg/"LocalTaskController.java").read_bytes()
        signatures=["static final class OutcomeExplanation {","private static void requirePublicPreviewToolsSelection(","static void requireLfm3VlToolsSelection("]
        bodies=[query["java_block"](production,s) for s in signatures]
        controller.write_text(original[:-1].replace("final class LocalTaskController","import org.json.JSONObject;\nfinal class LocalTaskController")+"\n"+"\n".join(bodies)+"\n}")
        result["actual_controller_members"]=[{"signature":s,"sha256":sha(b.encode())} for s,b in zip(signatures,bodies)]
        paths=list(dict.fromkeys(Path(x).resolve() for x in paths))
        for q in paths:track(q)
        for row in proof["production_inputs"]:track(Path(row["path"]))
        for q in (pkg/"LocalTaskController.java",pkg/"HeptaAccessibilityService.java",a.source/"tests/native-xiaomi-detail-mirror/detail-shape.json"):track(q)
        for q in (a.actual_task.iterdir() if a.actual_task else []):
            if q.name in ("owner.json","native-app-page-0004.json","native-app-page-0005.json") or (q.name.startswith(("e7bdd583","e1d94bf8","native-app-frame-e7bdd583","native-app-frame-e1d94bf8"))):track(q)
        fixtures=a.source/"tests/native-xiaomi-product/fixtures"
        for q in fixtures.iterdir():
            if q.is_file():track(q)
        (a.output/"SOURCE-CLOSURE.json").write_bytes(enc(proof))
        def chunk(kind,data):return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data)&0xffffffff)
        width,height=1224,2992
        png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",width,height,8,2,0,0,0))+chunk(b"IDAT",zlib.compress((b"\x00"+b"\x00"*(width*3))*height,9))+chunk(b"IEND",b"")
        pngpath=a.output/"EXPLICIT-HOST-SYNTHETIC.png";pngpath.write_bytes(png);result["synthetic_png"]=ref(pngpath)
        classes=a.output/"classes";classes.mkdir()
        command("compile",[a.java_home/"bin/javac","--release","8","-encoding","UTF-8","-proc:none","-Xlint:all","-Werror","-cp",a.json_jar,"-d",classes,*paths])
        caseout=a.output/"cases";caseout.mkdir()
        command("detail-scroll",[a.java_home/"bin/java","-cp",str(classes)+os.pathsep+str(a.json_jar),
            "org.trillionnium.hepta.local.DetailScrollHostTest",a.source/"tests/native-xiaomi-detail-mirror/detail-shape.json",fixtures,pngpath,caseout]+([a.actual_task] if a.actual_task else []))
        cases=json.loads((caseout/"CASES.json").read_bytes())
        expected_count=35 if a.actual_task else 34
        need(cases["all_pass"] is True and cases["cases"]==expected_count and len(set(cases["case_names"]))==expected_count,"complete necessary vector set")
        result["actual_original_ax_replay_performed"]=a.actual_task is not None
        result["cases"]=cases;result["case_result"]=ref(caseout/"CASES.json")
        result["class_files"]=[ref(q) for q in sorted(classes.rglob("*.class"))]
        result["all_pass"]=True
    except Exception as e:
        result["error"]=type(e).__name__+": "+str(e);(a.output/"ERROR.txt").write_text(traceback.format_exc())
    finally:
        result["inputs_before"]=list(inputs.values());result["inputs_after"]=[ref(Path(p)) for p in inputs]
        result["inputs_unchanged"]=result["inputs_before"]==result["inputs_after"];result["all_pass"]&=result["inputs_unchanged"]
        result["finished_epoch"]=time.time();(a.output/"RESULT.json").write_bytes(enc(result))
        print(json.dumps({"all_pass":result["all_pass"],"error":result.get("error"),"result":ref(a.output/"RESULT.json")},ensure_ascii=False))
    return 0 if result["all_pass"] else 1
if __name__=="__main__":raise SystemExit(main())
