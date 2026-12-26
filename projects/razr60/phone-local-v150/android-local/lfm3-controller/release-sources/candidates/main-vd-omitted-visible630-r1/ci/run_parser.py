#!/usr/bin/env python3
"""Pure-Java parser qualification only; no APK, native, Phone, or recovery authorization."""
import hashlib, io, json, os, pathlib, shutil, subprocess, sys, tarfile, traceback, urllib.request, zipfile
P=pathlib.Path
BASE="efd4ad0a0a1e5b26942428a30363acc4a836230b"
PREFIX="projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/source/src"
SOURCE_TREE="55a55f0e59886e389755744623b1872285605fe9"
FENCE="org/trillionnium/hepta/background/PublicOwnGroupPhysicalFence.java"
OLD="e7b9674f11fe46e4c874820000bb0fc393cb2f80601e1c3efdfabcb6cfa64080"
NEW="8976c3e96027b383718aab8648ed351953c9c188ae136cd42f3e7653808641b1"
JSON_URL="https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar"
JSON_SHA="3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
ANDROID_URL="https://dl.google.com/android/repository/platform-36_r02.zip"
ANDROID_ARCHIVE_BYTES=65878410
ANDROID_ARCHIVE_SHA="37607369a28c5b640b3a7998868d45898ebcb777565a0e85f9acf36f29631d2e"
ANDROID_JAR_BYTES=27768026
ANDROID_JAR_SHA="d9eb9da824d9e247a352f570f01e1169e725b2954bca9e283a71786c59b59f9a"
MAIN="org.trillionnium.hepta.local/.MainActivity"
BG="org.trillionnium.hepta.local/.BackgroundControlActivity"
NON="PHYSICAL_OMITTED_VISIBLE_NON_HOME"
MULTI="PHYSICAL_OMITTED_VISIBLE_MULTIPLE_CONTROLLERS"

def digest(b):return hashlib.sha256(b).hexdigest()
def pin(p):
    b=P(p).read_bytes();return {"path":str(p),"bytes":len(b),"sha256":digest(b)}
def save(p,obj):
    P(p).write_text(json.dumps(obj,indent=2,sort_keys=True)+"\n",encoding="utf-8")
def execute(out,name,argv,timeout=120):
    with (out/(name+".stdout")).open("xb") as so,(out/(name+".stderr")).open("xb") as se:
        r=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=so,stderr=se,check=False,timeout=timeout,
            env={**os.environ,"CLASSPATH":"","JAVA_TOOL_OPTIONS":"","JDK_JAVA_OPTIONS":"","_JAVA_OPTIONS":""})
    return {"argv":argv,"exit_code":r.returncode,"stdout":pin(out/(name+".stdout")),"stderr":pin(out/(name+".stderr"))}

def fixtures(root):
    """Every identifier and dump below is authored; no original Phone dump is embedded."""
    root.mkdir()
    prefix=("ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
       "mRecentsUid=10001\nmRecentsComponent=ComponentInfo{org.example.home/.RecentsActivity}\n"
       "mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n")
    def row(task=701,component=MAIN,affinity="10481:org.trillionnium.hepta.local",display=41):
        return ("  * Recent #0: Task{abc"+str(task)+" #"+str(task)+" type=standard A="+affinity+"}\n"
          "    userId=0 effectiveUid=u0a481 mCallingUid=2000 mUserSetupComplete=true\n"
          "    affinity="+affinity+"\n"
          "    intent={act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x18800000 cmp="+component+"}\n"
          "    mActivityComponent="+component+"\n"
          "    autoRemoveRecents=true isPersistable=false activityType=1\n"
          "    Activities=[ActivityRecord{def"+str(task)+" u0 "+component+" t"+str(task)+"}]\n"
          "    taskId="+str(task)+" rootTaskId="+str(task)+"\n    lastDisplayId="+str(display)+"\n")
    def dump(*rows):return prefix+"".join(x.replace("  * Recent #0:","  * Recent #"+str(i)+":",1) for i,x in enumerate(rows))
    main=row();bg=row(component=BG,affinity="10481:org.trillionnium.hepta.local.background_control")
    data=[]
    def add(name,raw,old,new,main_display=None):
        path=root/(name+".txt");path.write_text(raw,encoding="utf-8");p=pin(path)
        ce={"records":[701],"all_ids":[701],"hidden_ids":[],"no_visible":True,"history_candidates":[],"immutable_maps":True}
        if main_display is not None:ce.update(main_id=701,main_display=main_display)
        for mode in ("strict","history"):
            data.append({"name":name+"-"+mode,"file":path.name,"bytes":p["bytes"],"sha256":p["sha256"],
             "origin":"authored_fixture","parser":mode,"expected":{"baseline":old,"candidate":new},"census":ce})
    add("main-vd",dump(main),NON,"PASS",41)
    add("legacy-bgc",dump(bg),"PASS","PASS")
    for d in (0,1):
        add("legacy-physical-main-"+str(d),dump(row(display=d).replace("flg=0x18800000","flg=0x10000000")),"PASS","PASS",d)
    line="    autoRemoveRecents=true isPersistable=false activityType=1\n"
    add("auto-remove-false",dump(main.replace(line,line.replace("autoRemoveRecents=true","autoRemoveRecents=false"))),NON,"PHYSICAL_OMITTED_VISIBLE_MAIN_VD_LIFECYCLE")
    add("persistable-true",dump(main.replace(line,line.replace("isPersistable=false","isPersistable=true"))),NON,"PHYSICAL_OMITTED_VISIBLE_MAIN_VD_LIFECYCLE")
    add("lifecycle-missing",dump(main.replace(line,"")),"PHYSICAL_OMITTED_VISIBLE_TYPE","PHYSICAL_OMITTED_VISIBLE_TYPE")
    add("lifecycle-duplicate",dump(main.replace(line,line+line)),"PHYSICAL_OMITTED_VISIBLE_TYPE","PHYSICAL_OMITTED_VISIBLE_TYPE")
    add("wrong-kind",dump(main.replace("activityType=1","activityType=0")),NON,"PHYSICAL_OMITTED_VISIBLE_MAIN_VD_LIFECYCLE")
    add("foreign-uid",dump(main.replace("effectiveUid=u0a481","effectiveUid=u0a482")),NON,NON)
    add("wrong-component",dump(main.replace(MAIN,"org.trillionnium.hepta.local/.OtherActivity")),NON,NON)
    add("root-not-self",dump(main.replace("rootTaskId=701","rootTaskId=702")),NON,NON)
    add("duplicate-id",dump(main,main),"PHYSICAL_RECENTS_MEMBERSHIP_INVALID","PHYSICAL_RECENTS_MEMBERSHIP_INVALID")
    add("two-main",dump(main,row(task=702)),NON,MULTI)
    add("shared-root",dump(main,row(task=702).replace("rootTaskId=702","rootTaskId=701")),NON,NON)
    add("main-bgc",dump(main,row(task=702,component=BG,affinity="10481:org.trillionnium.hepta.local.background_control")),NON,MULTI)
    add("bgc-main",dump(bg,row(task=702)),NON,MULTI)
    add("two-bgc",dump(bg,row(task=702,component=BG,affinity="10481:org.trillionnium.hepta.local.background_control")),MULTI,MULTI)
    add("wrong-activity-task",dump(main.replace(" t701}]"," t702}]")),NON,"PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY")
    add("wrong-flags",dump(main.replace("flg=0x18800000","flg=0x10800000")),NON,NON)
    add("partial-row",dump(main.replace("    lastDisplayId=41\n","")),"PHYSICAL_RECENT_DISPLAY_MISSING","PHYSICAL_RECENT_DISPLAY_MISSING")
    add("missing-last-lf",dump(main)[:-1],"PHYSICAL_OMITTED_VISIBLE_PARTIAL_SECTION","PHYSICAL_OMITTED_VISIBLE_PARTIAL_SECTION")
    obj={"schema":"hepta.main-vd-omitted-visible.replay-inputs.v1","cases":data,"all_fixtures_authored":True}
    save(root/"INPUTS.json",obj);return root/"INPUTS.json"

def main():
    assert len(sys.argv)==2,"usage run_parser.py output-directory"
    out=P(sys.argv[1]).absolute();out.mkdir(parents=True,exist_ok=False)
    here=P(__file__).resolve().parent
    candidate=here.parent/"producer/PublicOwnGroupPhysicalFence.java"
    harness=here/"MainVdOmittedVisibleReplay.java"
    result={"schema":"hepta.main-vd-omitted-visible.public-source-ci.v1","passed":False,
      "input_kind":"immutable629_public_production_sources_plus_reviewed_single_leaf",
      "phone_operations":0,"full629_jar_executed":False,"full630_jar_executed":False,"apk_built":False,
      "original_phone_fixtures_executed":False,"recovery_or_input_authority_established":False,
      "stubs_used":False,"native_execution":False,"source_commit":BASE,"commands":[]}
    try:
        assert pin(candidate)["sha256"]==NEW and pin(candidate)["bytes"]==164396
        assert pin(harness)["sha256"]=="6235a71793f2a21b70bd283d8d2f1c6281a4ee1c58ea6a8931144f5aec5c8618"
        tree=subprocess.check_output(["git","rev-parse",BASE+":"+PREFIX],text=True).strip()
        assert tree==SOURCE_TREE,tree
        work=out/"work";work.mkdir();src=work/"baseline-src";src.mkdir()
        archive=subprocess.check_output(["git","archive","--format=tar",BASE+":"+PREFIX],timeout=60)
        with tarfile.open(fileobj=io.BytesIO(archive),mode="r:") as t:
            for m in t:
                p=pathlib.PurePosixPath(m.name)
                assert not p.is_absolute() and ".." not in p.parts and (m.isdir() or m.isfile()),m.name
                dst=src/p
                if m.isdir():dst.mkdir(parents=True,exist_ok=True)
                else:
                    assert m.name.endswith(".java"),m.name
                    dst.parent.mkdir(parents=True,exist_ok=True);dst.write_bytes(t.extractfile(m).read())
        originals=sorted(src.rglob("*.java"));assert len(originals)==567
        assert pin(src/FENCE)["sha256"]==OLD
        save(out/"BASELINE-SOURCE-MANIFEST.json",[pin(p) for p in originals])
        cand=work/"candidate-src";shutil.copytree(src,cand);(cand/FENCE).write_bytes(candidate.read_bytes())
        changed=[str(p.relative_to(src)) for p in originals if p.read_bytes()!=(cand/p.relative_to(src)).read_bytes()]
        assert changed==[FENCE],changed
        result["changed_production_sources"]=changed;result["candidate_source"]=pin(candidate)
        dep=work/"json-20240303.jar"
        with urllib.request.urlopen(JSON_URL,timeout=30) as r:b=r.read(78333)
        assert len(b)==78332 and digest(b)==JSON_SHA,"JSON dependency pin"
        dep.write_bytes(b);result["json_dependency"]=pin(dep)
        # Official API 36 revision 2 signatures, byte-identical to the production
        # compiler input. No authored Android class or service implementation.
        with urllib.request.urlopen(ANDROID_URL,timeout=45) as r:b=r.read(ANDROID_ARCHIVE_BYTES+1)
        assert len(b)==ANDROID_ARCHIVE_BYTES and digest(b)==ANDROID_ARCHIVE_SHA,"Android SDK archive pin"
        with zipfile.ZipFile(io.BytesIO(b)) as z:
            entry=z.getinfo("android-36/android.jar")
            assert entry.file_size==ANDROID_JAR_BYTES,"Android API member size"
            api=z.read(entry)
        assert len(api)==ANDROID_JAR_BYTES and digest(api)==ANDROID_JAR_SHA,"production Android API pin"
        android=work/"android-api36-r2.jar";android.write_bytes(api)
        result["android_api_dependency"]=pin(android)
        result["android_api_archive"]={"url":ANDROID_URL,"bytes":ANDROID_ARCHIVE_BYTES,"sha256":ANDROID_ARCHIVE_SHA}
        result["android_api_byte_identical_to_production_compiler"]=True
        result["authored_android_stubs_used"]=False
        del b,api
        jaroot=P(os.environ["JAVA_HOME_17_X64"]);java=str(jaroot/"bin/java");javac=str(jaroot/"bin/javac")
        for n,exe in (("java",java),("javac",javac)):
            cmd=execute(out,n+"-version",[exe,"-version"]);result["commands"].append(cmd);assert cmd["exit_code"]==0
        manifest=fixtures(out/"fixtures");result["authored_inputs"]=pin(manifest)
        result["replays"]={}
        for phase,source in (("baseline",src),("candidate",cand)):
            classes=work/(phase+"-classes");classes.mkdir()
            cmd=execute(out,phase+"-compile",[javac,"-J-Xmx768m","-encoding","UTF-8","-source","17","-target","17",
               "-proc:none","-verbose","-cp",os.pathsep.join((str(dep),str(android))),"-sourcepath",str(source),"-d",str(classes),str(source/FENCE),str(harness)])
            result["commands"].append(cmd)
            assert cmd["exit_code"]==0,phase+" real-source closure compilation failed; no substitute dependencies"
            save(out/(phase+"-CLASS-MANIFEST.json"),[pin(p) for p in sorted(classes.rglob("*.class"))])
            rp=out/(phase+"-RESULT.json")
            cmd=execute(out,phase+"-replay",[java,"-Xmx768m","-cp",os.pathsep.join((str(classes),str(dep),str(android))),
                "org.trillionnium.hepta.background.MainVdOmittedVisibleReplay",phase,str(manifest),str(rp),
                str(classes),str(classes),str(out/"fixtures")])
            result["commands"].append(cmd)
            value=json.loads(rp.read_text());result["replays"][phase]={"result":pin(rp),"passed":value["passed"],
                "checks":value["checks"],"cases":value["case_count"],"exit_code":cmd["exit_code"]}
            assert cmd["exit_code"]==0 and value["passed"],phase+" replay failed"
        result["passed"]=True
    except BaseException as e:result["error"]={"type":type(e).__name__,"message":str(e),"traceback":traceback.format_exc()}
    finally:
        save(out/"RESULT.json",result)
        print(json.dumps({"passed":result["passed"],"result":pin(out/"RESULT.json"),"error":result.get("error")}))
    return 0 if result["passed"] else 1
if __name__=="__main__":sys.exit(main())
