#!/usr/bin/env python3
"""Exact original 018149 disclosure prompt replay; host only, no model or phone."""
import argparse, hashlib, json, os, pathlib, re, struct, subprocess, traceback, zipfile

OLD = "已通过本次真实查询和同一商品卡片进入详情。当前完整页面的“已选”区尚不可见。你可选择当前提供的 ScrollView 及其已观察方向滚动一次以取得新页面原件，也可结束为 partial/failure。不能点击加入购物车、立即购买或隐藏节点；滚动不证明已打开规格或已完成订单。"
NEW = "本次真实查询和同一商品卡片已进入详情，目标尚未完成。当前“已选”区不可见，但已提供当前完整页面中真实可滚动的 ScrollView。下一步应先由你选择该节点及其已有方向滚动一次，读取新页面后再判断规格入口；不能仅因当前未见“已选”就报告失败。若实际页面或已执行记录显示无法安全继续，请结束 partial/failure 并说明具体阻碍。不能点击加入购物车、立即购买或隐藏节点；滚动不证明已打开规格或已完成订单。"
CLASS = "org/trillionnium/hepta/local/NativeAppSession.class"
BASELINE_SHA = "da053d574cd1a66da16d1c090541c6aeac78002de519ecf18e12c4edcaaf966e"
RESULT_SHA = "462863a5c7543393638a90e73fd33510ee17b9465aac1661b7b7cde381b9e110"
SETTINGS_SHA = "520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248"

def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def manifest(p): return {q.relative_to(p).as_posix():sha(q) for q in sorted(p.rglob("*")) if q.is_file()}

def utf8_entries(raw):
    assert raw[:4] == b"\xca\xfe\xba\xbe" and len(raw) >= 10, "class format"
    count = struct.unpack_from(">H",raw,8)[0]; pos=10; index=1; entries=[]
    sizes={3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}
    while index<count:
        assert pos<len(raw), "truncated constant pool"
        tag=raw[pos];pos+=1
        if tag==1:
            assert pos+2<=len(raw), "truncated UTF8 length"
            start=pos;size=struct.unpack_from(">H",raw,pos)[0];pos+=2
            assert pos+size<=len(raw), "truncated UTF8 bytes"
            entries.append((start,pos+size,raw[pos:pos+size]));pos+=size
        else:
            assert tag in sizes, "unknown constant pool tag"
            pos+=sizes[tag]
            assert pos<=len(raw), "truncated constant pool entry"
            if tag in (5,6):index+=1
        index+=1
    return entries

def require_only_reviewed_constant_change(before,after):
    # These two literals contain no NUL or supplementary codepoints: their
    # ordinary UTF8 bytes exactly equal class-file modified UTF8.
    assert all(0<ord(x)<=0xffff for x in OLD+NEW)
    old,new=OLD.encode(),NEW.encode()
    a=utf8_entries(before);b=utf8_entries(after)
    assert sum(v==old for _,_,v in a)==1 and not any(v==new for _,_,v in a), "baseline unique exact reviewed literal"
    assert sum(v==new for _,_,v in b)==1 and not any(v==old for _,_,v in b), "candidate unique exact reviewed literal"
    start,end,_=next(x for x in b if x[2]==new)
    normalized=after[:start]+struct.pack(">H",len(old))+old+after[end:]
    assert normalized==before, "unreviewed NativeAppSession bytecode/constant change"
    return {"class":CLASS,"baseline_sha256":hashlib.sha256(before).hexdigest(),
            "candidate_sha256":hashlib.sha256(after).hexdigest(),"normalized_equals_baseline":True,
            "exact_unique_utf8_literal_replaced":True,"no_other_class_bytes_changed":True}

def main():
    p=argparse.ArgumentParser()
    for k in ("source","out","fixture","settings","baseline"):p.add_argument("--"+k,type=pathlib.Path,required=True)
    p.add_argument("--compiled-app",type=pathlib.Path)
    a=p.parse_args();source=a.source.resolve();out=a.out.resolve();fixture=a.fixture.resolve();settings=a.settings.resolve()
    out.mkdir(exist_ok=False)
    prior=pathlib.Path("/home/qq/hepta-razr-941a-20261205")
    jdk=prior/"toolchains-audit-r1/jdk-17.0.21+9";donor=prior/"candidate149-integrated-r1"
    android=prior/"toolchain-android-r1/platform-api36/android-36/android.jar"
    jsonjar=prior/"toolchains-audit-r1/json-20240303.jar"
    pins=json.loads((source/"native/calendar-ocr-runtime-pins.json").read_text())
    deps=[android,donor/"compile-only-window-infos.jar",*[donor/"ocr-java"/pathlib.Path(x["path"]).name for x in pins["java_jars"]]]
    sources=sorted((source/"src").rglob("*.java"));source_hashes={q.relative_to(source).as_posix():sha(q) for q in sources}
    fixtures=manifest(fixture);settings_sha=sha(settings)
    testdir=source/"tests/xiaomi-disclosure-guidance-actual"
    tests=[source/"tests/xiaomi-trade-in-detail/XiaomiTradeInDetailReplay.java",
           source/"tests/xiaomi-scroll-prompt-actual/XiaomiScrollPromptActualReplay.java",
           source/"tests/xiaomi-scroll-prompt-actual/ports/android/graphics/Rect.java",
           testdir/"XiaomiDisclosureGuidanceActualReplay.java"]
    test_hashes={q.relative_to(source).as_posix():sha(q) for q in tests}
    report={"schema":"hepta.xiaomi162-disclosure-guidance-qualification.v1","passed":False,
      "source":str(source),"fixture":str(fixture),"phone_operations":0,"model_inference":False,
      "production_effects_executed":False,"actual_model_improvement_proved":False,"confirmation_page_proved":False,
      "historical_query_open_proof_maps_are_host_values_not_live_capabilities":True,"steps":[]}
    def save(): (out/"RESULT.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    def run(name,cmd):
        proc=subprocess.run(list(map(str,cmd)),cwd=source,capture_output=True,timeout=180)
        (out/(name+".stdout")).write_bytes(proc.stdout);(out/(name+".stderr")).write_bytes(proc.stderr)
        report["steps"].append({"name":name,"exit_code":proc.returncode});save()
        print(json.dumps({"name":name,"exit_code":proc.returncode}),flush=True)
        if proc.returncode:raise RuntimeError(name+" failed: "+proc.stderr.decode(errors="replace")[-5000:])
    try:
        assert len(fixtures)==90 and sha(fixture/"result.json")==RESULT_SHA
        assert settings_sha==SETTINGS_SHA
        baseline=a.baseline.resolve();assert sha(baseline)==BASELINE_SHA
        if a.compiled_app: jar=a.compiled_app.resolve()
        else:
            compiled=out/"production";compiled.mkdir()
            run("compile-production",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",os.pathsep.join(map(str,deps)),"-d",compiled,*sources])
            jar=out/"compiled-app.jar"
            with zipfile.ZipFile(jar,"w",zipfile.ZIP_DEFLATED) as z:
                for q in sorted(compiled.rglob("*.class")):z.write(q,q.relative_to(compiled).as_posix())
        jar_sha=sha(jar)
        with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(jar) as new:
            delta=require_only_reviewed_constant_change(old.read(CLASS),new.read(CLASS))
            changed=sorted(k for k in set(old.namelist())&set(new.namelist()) if old.read(k)!=new.read(k))
            if not a.compiled_app:
                assert set(old.namelist())==set(new.namelist()) and changed==[CLASS], "isolated candidate changes exactly this class"
            report["class_delta"]=delta;report["all_jar_member_differences"]=changed
        classes=out/"tests";classes.mkdir()
        run("compile-tests",[jdk/"bin/javac","--release","8","-proc:none","-encoding","UTF-8","-cp",os.pathsep.join(map(str,[jsonjar,jar,*deps])),"-d",classes,*tests])
        testclasses={q.relative_to(classes).as_posix() for q in classes.rglob("*.class")}
        for production in (baseline,jar):
            with zipfile.ZipFile(production) as z:assert not set(z.namelist()).intersection(testclasses)
        ports=sorted(x for x in testclasses if x.startswith("android/"));assert ports==["android/graphics/Rect.class"]
        results=[]
        for mode,app in [("baseline",baseline),("candidate",jar)]:
            result=out/(mode+".json")
            run(mode,[jdk/"bin/java","-cp",os.pathsep.join(map(str,[classes,jsonjar,app,*deps])),
                "org.trillionnium.hepta.local.XiaomiDisclosureGuidanceActualReplay",mode,fixture,settings,result])
            value=json.loads(result.read_text());assert value["passed"]
            results.append({"mode":mode,"cases":value["case_count"],"assertions":value["assertions"],
              "restoration_assertions":value["restored_original_graph_assertions"],"result":str(result),"sha256":sha(result)})
        before=json.loads((out/"baseline.json").read_text());after=json.loads((out/"candidate.json").read_text())
        assert before["next_goal"]==OLD and after["next_goal"]==NEW
        assert before["grammar_sha256"]==after["grammar_sha256"], "grammar bytes unchanged"
        left=json.loads((out/"baseline.json.prompt-source.json").read_text());right=json.loads((out/"candidate.json.prompt-source.json").read_text())
        assert right["completion"]["native_app"]["provider"]["next_goal"]==NEW
        right["completion"]["native_app"]["provider"]["next_goal"]=OLD
        assert left==right, "no controller source fact/history change"
        oldtext=(out/"baseline.json.prompt.txt").read_bytes();newtext=(out/"candidate.json.prompt.txt").read_bytes()
        def model_literal(path, expected):
            matches=re.findall(r'"next_goal"\s*:\s*("(?:[^"\\]|\\.)*")',path.read_text())
            assert len(matches)==1 and json.loads(matches[0])==expected, "unique exact production-encoded guidance literal"
            return matches[0].encode("utf-8")
        oldliteral=model_literal(out/"baseline.json.prompt-source.json",OLD)
        newliteral=model_literal(out/"candidate.json.prompt-source.json",NEW)
        assert oldtext.count(oldliteral)==1 and newtext.count(newliteral)==1
        assert newtext.replace(newliteral,oldliteral)==oldtext, "final model text changes exactly the one reviewed JSON-encoded hint"
        assert len(newtext)-len(oldtext)==len(newliteral)-len(oldliteral)
        assert source_hashes=={q.relative_to(source).as_posix():sha(q) for q in sources}
        assert fixtures==manifest(fixture) and settings_sha==sha(settings)
        assert test_hashes=={q.relative_to(source).as_posix():sha(q) for q in tests}
        assert jar_sha==sha(jar) and sha(baseline)==BASELINE_SHA
        for name,data in [("source-sha256.json",source_hashes),("original-fixture-sha256.json",fixtures),("test-source-sha256.json",test_hashes)]:
            (out/name).write_text(json.dumps(data,indent=2)+"\n")
        report.update(passed=True,source_files=len(sources),compiled_app=str(jar),compiled_app_sha256=jar_sha,
          baseline=str(baseline),baseline_sha256=BASELINE_SHA,results=results,fixture_files=len(fixtures),
          fixture_unchanged=True,settings_unchanged=True,settings_sha256=settings_sha,
          production_class_overrides=False,android_platform_ports=ports,grammar_sha256=before["grammar_sha256"],
          only_model_text_change="one already-qualified detail-disclosure next_goal",baseline_prompt_bytes=len(oldtext),candidate_prompt_bytes=len(newtext),
          original_phone_prompt_bytes=12552,baseline_exact_phone_prompt_bytes=hashlib.sha256(oldtext).hexdigest()=="008cc9569018938fd56ee4ba86d353a2c0a1792d777f5ecab9ebe9d731c19080",
          source_manifest_sha256=sha(out/"source-sha256.json"),fixture_manifest_sha256=sha(out/"original-fixture-sha256.json"),
          test_manifest_sha256=sha(out/"test-source-sha256.json"))
    except Exception as e:
        report["error"]=str(e);(out/"failure.txt").write_text(traceback.format_exc());save();raise
    save();print(json.dumps({"passed":True,"results":results,"summary_sha256":sha(out/"RESULT.json"),"candidate_prompt_bytes":report["candidate_prompt_bytes"]},ensure_ascii=False))
if __name__=="__main__":main()
