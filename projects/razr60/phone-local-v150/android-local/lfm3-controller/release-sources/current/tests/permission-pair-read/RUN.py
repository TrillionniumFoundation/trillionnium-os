#!/usr/bin/env python3
"""Portable authored permission-pair tests; complete production JAR, no Phone or model."""
import argparse,hashlib,json,os,pathlib,subprocess,zipfile
ORDER=("json-20240303.jar","android.jar","kotlin-stdlib-2.1.0.jar","annotations-23.0.0.jar","onnxruntime-android-1.21.1.jar","compile-only-window-infos.jar","ocr-dex-derived-host-only.jar","opencv-dex-derived-host-only.jar")
def require(x,w):
 if not x: raise RuntimeError(w)
def digest(p):
 b=pathlib.Path(p).read_bytes();return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 ap=argparse.ArgumentParser(description=__doc__)
 for k in ("jar","jar-sha256","compiler-config","output"):ap.add_argument("--"+k,required=True)
 a=ap.parse_args();jar=pathlib.Path(a.jar).resolve(strict=True);root=pathlib.Path(__file__).resolve().parent
 require(digest(jar)["sha256"]==a.jar_sha256,"complete JAR hash")
 with zipfile.ZipFile(jar) as z:
  prod={n for n in z.namelist() if n.endswith(".class")};require(len(prod)==2517,"full 2517-class JAR")
 cfg=json.loads(pathlib.Path(a.compiler_config).read_text())
 deps=[pathlib.Path(cfg["compiler_dependencies"][n]).resolve(strict=True) for n in ORDER]
 tools={n:pathlib.Path(cfg["tools"][n]).resolve(strict=True) for n in ("javac","java")}
 sources=sorted((root/"src").rglob("*.java"));require(len(sources)==25,"exact 19 Android ports plus six HOST helpers")
 out=pathlib.Path(a.output);out.mkdir(exist_ok=False);classes=out/"host-classes";classes.mkdir()
 cp=os.pathsep.join(map(str,[jar,*deps]));env=dict(os.environ)
 for k in ("CLASSPATH","JAVA_TOOL_OPTIONS","_JAVA_OPTIONS","JDK_JAVA_OPTIONS","PYTHONPATH","LD_PRELOAD","LD_LIBRARY_PATH"):env.pop(k,None)
 env.update(LANG="C.UTF-8",LC_ALL="C.UTF-8",TZ="UTC");steps=[]
 def run(n,args):
  p=subprocess.run(list(map(str,args)),stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=120,env=env)
  (out/(n+".stdout")).write_bytes(p.stdout);(out/(n+".stderr")).write_bytes(p.stderr)
  steps.append(dict(name=n,returncode=p.returncode,stdout=digest(out/(n+".stdout")),stderr=digest(out/(n+".stderr"))))
  require(p.returncode==0,n+" failed; original logs retained")
 run("compile-harness",[tools["javac"],"-J-Xmx256m","-proc:none","-implicit:none","-sourcepath","","-encoding","UTF-8","-cp",cp,"-d",classes,*sources])
 generated={p.relative_to(classes).as_posix() for p in classes.rglob("*.class")}
 require(not (generated&prod),"production class shadow forbidden")
 allowed=("FinishingRecentHostTest","ProfileBrokerHostTest","PublicPhysicalAuditHostTest","PermissionPairRecentHostTest","CtripPreparePairCandidateHostTest","CtripCompleteJarCodeSource")
 require(all(n.startswith("android/") or pathlib.Path(n).name.startswith(allowed) for n in generated),"only authored ports/helpers")
 origins=out/"ORIGINAL-CODE-SOURCES.json";raw=out/"ORIGINAL-HARNESS-RESULT.json"
 run("full-jar",[tools["java"],"-Xmx256m","-cp",str(classes)+os.pathsep+cp,"org.trillionnium.hepta.background.CtripCompleteJarCodeSource",jar,origins,"candidate",raw])
 v=json.loads(raw.read_text());c=json.loads(origins.read_text())
 require(v["passed"] is True and (v["cases"],v["assertions"])==(27,73),"27-case/73-check matrix")
 require(v["original_pair_scalar_evidence_replayed"] is False and v["permission_pair_scalar_fixture_authored"] is True,"authored scalar fixture only")
 require(c["passed"] and c["production_overlay"] is False and len(c["sources"])==7 and all(pathlib.Path(x).resolve(strict=True)==jar for x in c["sources"].values()),"seven production CodeSources")
 result=dict(schema="hepta.permission-pair.portable-fulljar.v1",passed=True,cases=27,checks=73,case_names=v["names"],complete_jar=digest(jar),production_class_count=2517,production_overlay=False,harness_only=True,production_code_sources_match_complete_jar={k:True for k in c["sources"]},source_helpers={p.relative_to(root).as_posix():digest(p) for p in sources},compiler_dependencies={n:digest(p) for n,p in zip(ORDER,deps)},tools={k:digest(p) for k,p in tools.items()},steps=steps,fixture_origin="authored synthetic Android IO and permission transition; no original device pair",original_pair_scalar_evidence_replayed=False,scalar_first_case_changed_to_authored_fixture=True,remaining_cases_preserved=26,phone_operations=0,model_executions=0,business_pass_claimed=False,framework_lifecycle_executed=False)
 require(digest(jar)["sha256"]==a.jar_sha256,"JAR unchanged")
 (out/"RESULT.json").write_text(json.dumps(result,ensure_ascii=False,sort_keys=True,indent=2)+"\n")
 print(json.dumps(dict(passed=True,cases=27,checks=73,production_overlay=False)))
 return 0
if __name__=="__main__":raise SystemExit(main())
