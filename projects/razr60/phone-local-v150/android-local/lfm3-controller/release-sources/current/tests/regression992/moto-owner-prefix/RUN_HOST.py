#!/usr/bin/env python3
"""Finite HOST-only parser qualification. Does not launch Android or model code."""
import argparse, hashlib, json, os, subprocess, sys, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
REL = "src/org/trillionnium/hepta/local/NotesOwnerIntent.java"
FIELDS = "src/org/trillionnium/hepta/local/GeneralAppNoteFields.java"
HREL = "tests/org/trillionnium/hepta/local/MotoExplicitOwnerHost.java"
BASE_SHA = "0159fccb3e103842316d9690f9a48339b8d4f35ac046253df2efa53583a0d2d8"
CANDIDATE_SHA = "ebe939bf92ea9b1540627a69de5eadf3833ecae9ca9b2ce6acfc7ae0392cbf23"
JSON_SHA = "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
CLASS = "org.trillionnium.hepta.local.MotoExplicitOwnerHost"

def need(ok, why):
    if not ok: raise RuntimeError(why)

def pin(path):
    path = Path(path)
    need(path.is_absolute() and path.is_file() and not path.is_symlink(), "regular absolute input required: " + str(path))
    b = path.read_bytes()
    return {"path": str(path), "bytes": len(b), "sha256": hashlib.sha256(b).hexdigest()}

def put(path, value):
    with Path(path).open("x", encoding="utf-8") as f:
        f.write(json.dumps(value, ensure_ascii=False, indent=2) + "\n")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mode", choices=("source", "overlay", "full-jar"), required=True)
    ap.add_argument("--expectation", choices=("baseline", "candidate"), required=True)
    ap.add_argument("--source-root", type=Path)
    ap.add_argument("--source-manifest", type=Path, required=True)
    ap.add_argument("--build-result", type=Path)
    ap.add_argument("--jar", type=Path)
    ap.add_argument("--java", type=Path, required=True)
    ap.add_argument("--javac", type=Path, required=True)
    ap.add_argument("--json-jar", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--local-jre-source-target17", action="store_true", help="source-mode only: local JRE has javac module but no ct.sym; no Java17 API compatibility claim")
    a = ap.parse_args()
    need(not a.local_jre_source_target17 or a.mode == "source", "local JRE option forbidden for full-JAR qualification")
    language = ["-source", "17", "-target", "17"] if a.local_jre_source_target17 else ["--release", "17"]
    for name in ("source_manifest", "java", "javac", "json_jar", "out"):
        value=getattr(a,name); need(value.is_absolute(), name+" must be absolute")
    # java/javac may be explicit symlink launchers; record their resolved bytes.
    java=a.java.resolve(strict=True); javac=a.javac.resolve(strict=True)
    dep=pin(a.json_jar); need(dep["sha256"]==JSON_SHA,"JSON dependency changed")
    mf=json.loads(a.source_manifest.read_text())
    need(isinstance(mf.get("files"),dict),"complete source manifest required")
    harness=pin(HERE/HREL); owner=pin(HERE/"OWNER.actual989M01.txt")
    need(owner["bytes"]==231 and owner["sha256"]=="83bee0e8ecdddccc4a7dcc2f3c36bdcf14f7d292d98d3d376f1dae8bd3d56d77","actual owner changed")
    a.out.mkdir(parents=True,exist_ok=False)
    out=a.out.resolve()
    commands=[]; inputs={"source_manifest":pin(a.source_manifest),"harness":harness,"owner":owner,"json_dependency":dep,"java":pin(java),"javac":pin(javac),"runner":pin(Path(__file__).resolve())}
    result={"schema":"hepta.moto989.explicit-owner-prefix.host-qualification.v1","passed":False,
            "mode":a.mode,"expectation":a.expectation,"phone_operations":0,"model_executions":0,
            "business_success_claimed":False,"full_jar_qualification":a.mode=="full-jar",
            "production_overlay":a.mode=="overlay","production_stubs":False,
            "production_source_compiled_by_tests":a.mode!="full-jar"}
    result["local_jre_current_api_catalogue"] = a.local_jre_source_target17
    def command(name, argv):
        stdout=out/(name+".stdout"); stderr=out/(name+".stderr")
        with stdout.open("xb") as so, stderr.open("xb") as se:
            r=subprocess.run([str(x) for x in argv],stdout=so,stderr=se,timeout=60,check=False)
        commands.append({"name":name,"argv":[str(x) for x in argv],"exit_code":r.returncode,"stdout":pin(stdout),"stderr":pin(stderr)})
        need(r.returncode==0,name+" failed; original stdout/stderr retained")
    try:
        prod=out/"production-classes"; tests=out/"test-classes"; empty=out/"empty-sourcepath"
        tests.mkdir();empty.mkdir()
        if a.mode=="source":
            need(a.source_root is not None and a.source_root.is_absolute(),"source root required")
            parent=a.source_root/REL
            need(pin(parent)["sha256"]==BASE_SHA,"source mode must use actual989 parent")
            need(mf["files"][REL]["sha256"]==BASE_SHA,"source-mode parent manifest differs")
            selected=parent if a.expectation=="baseline" else HERE/"source"/REL
            expected=BASE_SHA if a.expectation=="baseline" else CANDIDATE_SHA
            need(pin(selected)["sha256"]==expected,"parser source changed")
            need(pin(a.source_root/FIELDS)["sha256"]==mf["files"][FIELDS]["sha256"],"fields bridge changed")
            prod.mkdir()
            command("01-compile-production-closure",[javac,"-encoding","UTF-8",*language,"-proc:none","-sourcepath",a.source_root/"src","-cp",a.json_jar,"-d",prod,selected,a.source_root/FIELDS])
            sources={}
            for file in prod.rglob("*.class"):
                top=file.relative_to(prod).as_posix().split("$")[0]
                if top.endswith(".class"):top=top[:-6]
                rel="src/"+top+".java"
                q=selected if rel==REL else a.source_root/rel
                actual=pin(q)
                if rel!=REL:
                    need(rel in mf["files"] and all(actual[k]==mf["files"][rel][k] for k in ("bytes","sha256")),"implicit source outside original manifest: "+rel)
                sources[rel]=actual
            inputs["compiled_source_closure"]=sources
            production=prod;support=prod;production_cp=[prod]
        else:
            need(a.jar is not None and a.build_result is not None,"full jar/build result required")
            jar=pin(a.jar); build=json.loads(a.build_result.read_text())
            need(build.get("passed") is True and all(jar[k]==build["compiled_app"][k] for k in ("bytes","sha256")),"actual build JAR binding differs")
            expected=BASE_SHA if a.expectation=="baseline" or a.mode=="overlay" else CANDIDATE_SHA
            need(mf["files"][REL]["sha256"]==expected,"final source manifest does not contain expected parser")
            need(build.get("version_code")==mf.get("version_code"),"build/source version differs")
            with zipfile.ZipFile(a.jar) as z:
                names=z.namelist();need(len(names)==len(set(names)),"duplicate JAR member")
                need(all(n.endswith(".class") for n in names),"application JAR has non-class members")
                for name in ("NotesOwnerIntent","GeneralAppNoteFields"):
                    need("org/trillionnium/hepta/local/"+name+".class" in names,"required real production class absent")
            inputs["production_jar"]=jar;inputs["build_result"]=pin(a.build_result)
            production=a.jar;support=a.jar;production_cp=[a.jar]
            if a.mode=="overlay":
                need(a.expectation=="candidate","overlay requires candidate expectation")
                need(jar["bytes"]==7607322 and jar["sha256"]=="568278c44842bd1b804e9408875d5fdb37f07a7f93eee92507eb890983338e6b","overlay requires exact actual989 complete parent JAR")
                selected=HERE/"source"/REL;need(pin(selected)["sha256"]==CANDIDATE_SHA,"overlay parser source changed")
                prod.mkdir()
                command("01-compile-candidate-parser",[javac,"-encoding","UTF-8",*language,"-proc:none","-implicit:none","-sourcepath",empty,"-cp",os.pathsep.join(map(str,(a.jar,a.json_jar))),"-d",prod,selected])
                family={q.relative_to(prod).as_posix() for q in prod.rglob("*.class")}
                need(family=={"org/trillionnium/hepta/local/NotesOwnerIntent.class","org/trillionnium/hepta/local/NotesOwnerIntent$Result.class"},"overlay compiled outside exact parser family")
                inputs["candidate_parser_source"]=pin(selected)
                production=prod;production_cp=[prod,a.jar]
        command("02-compile-tests",[javac,"-encoding","UTF-8",*language,"-proc:none","-implicit:none","-sourcepath",empty,"-cp",os.pathsep.join(map(str,(*production_cp,a.json_jar))),"-d",tests,HERE/HREL])
        compiled=list(tests.rglob("*.class"))
        need(len(compiled)==1 and compiled[0].relative_to(tests).as_posix()=="org/trillionnium/hepta/local/MotoExplicitOwnerHost.class","tests compiled unexpected production substitutes")
        command("03-run",[java,"-cp",os.pathsep.join(map(str,(tests,*production_cp,a.json_jar))),CLASS,a.expectation,HERE/"OWNER.actual989M01.txt",out/"CASES.json",production,support])
        cases=json.loads((out/"CASES.json").read_text())
        need(cases["passed"] is True and cases["case_count"]==len(cases["cases"]),"actual case result differs")
        need(cases["checks"]==cases["case_checks"]+cases["provenance_checks"],"count accounting")
        result.update({"passed":True,"case_count":cases["case_count"],"checks":cases["checks"],"case_checks":cases["case_checks"],
                       "provenance_checks":cases["provenance_checks"],"cases":pin(out/"CASES.json"),
                       "production_code_source_classes":cases["production_code_source_classes"]})
    except Exception as ex:
        result["error"]=str(ex)
    finally:
        put(out/"INPUTS.json",inputs)
        result["inputs"]=pin(out/"INPUTS.json");result["commands"]=commands
        put(out/"RESULT.json",result)
    print(json.dumps({"passed":result["passed"],"mode":a.mode,"expectation":a.expectation,"result":pin(out/"RESULT.json")},ensure_ascii=False))
    return 0 if result["passed"] else 1

if __name__=="__main__":
    sys.exit(main())

