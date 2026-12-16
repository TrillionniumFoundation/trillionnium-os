import argparse,json,os,subprocess,hashlib
from pathlib import Path
ap=argparse.ArgumentParser();ap.add_argument('--compiled-app',required=True);ap.add_argument('--fixture',required=True);ap.add_argument('--out',required=True);ap.add_argument('--java-home',required=True);ap.add_argument('--android-jar',required=True);ap.add_argument('--json-jar',required=True)
a=ap.parse_args();root=Path(__file__).resolve().parent;out=Path(a.out);out.mkdir(exist_ok=False);classes=out/'classes';classes.mkdir()
cp=os.pathsep.join([a.json_jar,a.compiled_app,a.android_jar])
sources=sorted((root/'src').rglob('*.java'));cmd=[str(Path(a.java_home)/'bin/javac'),'--release','8','-proc:none','-encoding','UTF-8','-cp',cp,'-d',str(classes)]+[str(p) for p in sources]
r=subprocess.run(cmd,capture_output=True,timeout=60);(out/'compile.stdout').write_bytes(r.stdout);(out/'compile.stderr').write_bytes(r.stderr)
if r.returncode:print(r.stderr.decode());raise SystemExit(r.returncode)
cmd=[str(Path(a.java_home)/'bin/java'),'-ea','-cp',os.pathsep.join([str(classes),cp]),'org.trillionnium.hepta.background.ReleasedCreateRecoveryHostTest',a.fixture]
r=subprocess.run(cmd,capture_output=True,timeout=60);(out/'test.stdout').write_bytes(r.stdout);(out/'test.stderr').write_bytes(r.stderr)
print(r.stdout.decode());print(r.stderr.decode())
result={'passed':r.returncode==0,'exit':r.returncode,'compiled_app_sha256':hashlib.sha256(Path(a.compiled_app).read_bytes()).hexdigest(),'fixture':a.fixture,'production_class_shadowing':False,'phone_mutations':0}
if r.returncode==0:result.update(json.loads(r.stdout.decode().splitlines()[-1]))
(out/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n');raise SystemExit(r.returncode)
