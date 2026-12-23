#!/usr/bin/env python3
"""Run three authored HOST parser checks against the complete public546 JAR; no phone/model."""
import argparse,hashlib,importlib.util,json,os,subprocess,sys,time,zipfile,urllib.parse
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[2]
s=importlib.util.spec_from_file_location('source_check',ROOT/'build/verify_public_source.py')
m=importlib.util.module_from_spec(s);s.loader.exec_module(m)
ORDER=['json-20240303.jar','android.jar','kotlin-stdlib-2.1.0.jar','annotations-23.0.0.jar','onnxruntime-android-1.21.1.jar','compile-only-window-infos.jar','ocr-dex-derived-host-only.jar','opencv-dex-derived-host-only.jar']
JAR={'bytes':6934428,'sha256':'ce2ea1a3abb5b3df4e16eaa367531f107fd0537aed541230dded9ed7061e6daa'}
NAMES=['ProductPreviewOwnerHost','Product546SixPlanHost','NoteNavigation544Host']
def dump(p,v):
 with p.open('x',encoding='utf-8') as f:json.dump(v,f,ensure_ascii=False,sort_keys=True,indent=2);f.write('\n');f.flush();os.fsync(f.fileno())
def main(a):
 m.need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,'python -I -B')
 scope=m.verify(ROOT);lock=m.load(ROOT/'EXTERNAL-INPUTS.json');cfg=m.load(a.config)
 jar=a.jar.resolve(strict=True);m.need(m.pin(jar)==JAR,'whole production546 JAR')
 with zipfile.ZipFile(jar) as z:
  m.need(len(z.namelist())==len(set(z.namelist())),'no duplicate class')
  actual={n:dict(bytes=len(z.read(n)),sha256=hashlib.sha256(z.read(n)).hexdigest()) for n in z.namelist() if not n.endswith('/')}
 m.need(actual==m.load(ROOT/'EXPECTED-APPLICATION-CLASSES.json'),'complete application class map')
 tools={n:Path(cfg['tools'][n]).resolve(strict=True) for n in ('javac','java')}
 deps={n:Path(cfg['compiler_dependencies'][n]).resolve(strict=True) for n in ORDER}
 for n,p in tools.items():m.need(m.pin(p)==lock['tools'][n],'tool '+n)
 for n,p in deps.items():m.need(m.pin(p)==lock['compiler_dependencies'][n],'dependency '+n)
 tests=ROOT/'tests/contract-regressions';sources=[tests/(n+'.java') for n in NAMES]
 owner=tests/'OWNER-PARSER-CASES546.json';rows=m.load(owner)['cases']
 m.need(len(rows)==6 and all(hashlib.sha256(c['owner'].encode()).hexdigest()==c['owner_sha256'] and len(c['owner'].encode())==c['owner_utf8_bytes'] for c in rows),'exact six owner inputs')
 out=a.out.absolute();m.need(not out.exists() and ROOT not in out.parents and out not in ROOT.parents,'fresh separate output')
 out.mkdir(parents=True,mode=0o700);tc=out/'test-classes';tc.mkdir();(out/'tmp').mkdir()
 initial={str(p):m.pin(p) for p in [jar,owner,*sources,*tools.values(),*deps.values()]}
 env=dict(os.environ)
 for k in ('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','PYTHONPATH','LD_PRELOAD','LD_LIBRARY_PATH','HEPTA_APK_SIGN_PASSWORD'):env.pop(k,None)
 env.update(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TZ='UTC',TMPDIR=str(out/'tmp'))
 report=dict(schema='hepta.public546.owner-parser-tests.v1',passed=False,production_jar=JAR,scope='authored HOST parser/proposal/authorization tests; no live resource, model or business proof',phone_operations=0,model_calls=0,production_overlay=False,groups={},steps=[],owner_cases=m.pin(owner),test_sources={p.name:m.pin(p) for p in sources})
 def run(label,argv):
  t=time.monotonic();proc=subprocess.run(list(map(str,argv)),stdin=subprocess.DEVNULL,env=env,capture_output=True,timeout=120)
  for ext,raw in [('stdout',proc.stdout),('stderr',proc.stderr)]:
   with (out/(label+'.'+ext)).open('xb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
  report['steps'].append(dict(label=label,exit=proc.returncode,seconds=time.monotonic()-t,stdout=m.pin(out/(label+'.stdout')),stderr=m.pin(out/(label+'.stderr'))))
  m.need(proc.returncode==0,label+' failed; preserve original stdout/stderr')
  return proc.stdout
 try:
  cp=os.pathsep.join([str(jar),*(str(deps[n]) for n in ORDER)])
  run('compile',[tools['javac'],'--release','17','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8','-cp',cp,'-d',tc,*sources])
  expected={'org/trillionnium/hepta/local/'+n+'.class' for n in NAMES}
  m.need({p.relative_to(tc).as_posix() for p in tc.rglob('*.class')}==expected,'three authored classes only; no production shadow')
  cp=os.pathsep.join([str(jar),str(tc),*(str(deps[n]) for n in ORDER)])
  groups=[('product','ProductPreviewOwnerHost',['true'],66,434),('six-owner','Product546SixPlanHost',[],6,None),('notes','NoteNavigation544Host',['true'],50,251)]
  for label,klass,extra,cases,checks in groups:
   d=json.loads(run(label,[tools['java'],'-cp',cp,'org.trillionnium.hepta.local.'+klass,owner,*extra]))
   m.need(d['passed'] is True and d['cases']==cases and (checks is None or d['checks']==checks),'unchanged expected cases/checks')
   origins=d.get('production_class_origins',{'source':d.get('production_origin')})
   for v in origins.values():
    uri=urllib.parse.urlparse(v);m.need(uri.scheme=='file' and uri.netloc=='' and uri.query==uri.fragment=='' and Path(urllib.parse.unquote(uri.path)).resolve(strict=True)==jar,'actual complete JAR class origin')
   report['groups'][label]=dict(passed=True,cases=cases,checks=checks,production_origins_verified=True)
  m.need(all(m.pin(Path(p))==v for p,v in initial.items()),'inputs unchanged')
  report.update(passed=True,source_verified=scope,inputs_unchanged=True)
 except Exception as e:report['error']=type(e).__name__+': '+str(e)
 dump(out/'RESULT.json',report)
 print(json.dumps(dict(passed=report['passed'],result=str(out/'RESULT.json'),error=report.get('error')),ensure_ascii=False))
 return 0 if report['passed'] else 1
if __name__=='__main__':
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('--config',type=Path,required=True);p.add_argument('--jar',type=Path,required=True);p.add_argument('--out',type=Path,required=True)
 raise SystemExit(main(p.parse_args()))
