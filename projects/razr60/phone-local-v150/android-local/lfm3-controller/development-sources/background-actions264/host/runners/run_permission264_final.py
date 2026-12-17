#!/usr/bin/env python3
"""Existing permission fixtures on the final combined product only."""
import argparse,hashlib,json,os,stat,subprocess
from pathlib import Path
ROOT=Path('/home/qq/hepta-71b9-permission264-final-host-r1')
ORIGINAL=Path('/home/qq/hepta-71b9-general-permission-initialization-r1')
CLEANUP=Path('/home/qq/hepta-71b9-clean-exit-recovery-next-r1')
FROZEN=Path('/home/qq/hepta-71b9-production263-r1')
def need(v,m):
 if not v:raise RuntimeError(m)
def sha(b):return hashlib.sha256(b).hexdigest()
def raw(p):
 p=Path(p);a=p.lstat();need(stat.S_ISREG(a.st_mode) and a.st_nlink==1,'single regular file')
 b=p.read_bytes();z=p.lstat();need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'changed file');return b
def pin(p):
 b=raw(p);return dict(path=str(p),bytes=len(b),sha256=sha(b))
def match(p,e):
 a=pin(p);need((a['bytes'],a['sha256'])==(e['bytes'],e['sha256']),'pin differs '+str(p));return a
def enc(v):return (json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def put(p,b):
 p=Path(p);p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb') as f:f.write(b);f.flush();os.fsync(f.fileno())
 return pin(p)
def exe(argv,out,label):
 p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True,timeout=90,
  env=dict(PATH='/usr/bin:/bin',LANG='C.UTF-8',LC_ALL='C.UTF-8',TMPDIR=str(out/'tmp')))
 return dict(argv=argv,exit_code=p.returncode,stdout=put(out/(label+'.stdout'),p.stdout),stderr=put(out/(label+'.stderr'),p.stderr))
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--full-product',type=Path,required=True);ap.add_argument('--expected-jar-sha256',required=True)
 ap.add_argument('--expected-source-manifest-sha256',required=True);ap.add_argument('--output',type=Path,required=True);a=ap.parse_args()
 jar=a.full_product;need(sha(raw(jar))==a.expected_jar_sha256,'actual final JAR');product=jar.parent.parent
 manifest=raw(product/'SOURCE-MANIFEST.json');need(sha(manifest)==a.expected_source_manifest_sha256,'approved complete product manifest')
 sources=json.loads(manifest);exact=json.loads(raw(ORIGINAL/'candidate/EXACT-CHANGES.json'))
 need(sha(raw(ORIGINAL/'candidate/EXACT-CHANGES.json'))=='1e40021eb2350c61d30f160e061991342b0b0035fe2eb5576bc3d0c4fbaff9b3','original permission inverse')
 clean=json.loads(raw(CLEANUP/'candidate-r1/EXACT-CHANGES.json'))
 need(sha(raw(CLEANUP/'candidate-r1/EXACT-CHANGES.json'))=='ddc1513b93c690f1bf0984a7947b00c6f1f26205bf4fabbfb4e8775dd4a418fc','cleanup inverse')
 source_checks={}
 for name,expected in exact['final_pins'].items():
  b=raw(product/'source'/name);need(sha(b)==sources[name],'actual product source manifest mismatch')
  if name.endswith('BackgroundDisplayBroker.java'):
   text=b.decode();fragments=[e for e in exact['edits'] if e['path']==name]
   need(len(fragments)==3 and all(text.count(e['new'])==e['count'] for e in fragments),'permission Broker fragments changed')
   source_checks[name]=dict(actual=pin(product/'source'/name),permission_fragments_exact=3,
      whole_file_is_final_approved_product=True,whole_permission_baseline_pin_required=False,
      launch_inverse_verified_by_complete_product_preparer=True)
  else:
   text=b.decode()
   for e in reversed(clean['edits']):
    if e['path']==name:
     need(text.count(e['new'])==e['count'],'cleanup inverse count');text=text.replace(e['new'],e['old'])
   need(sha(text.encode())==expected['sha256'],'permission baseline inverse differs '+name)
   source_checks[name]=dict(actual=pin(product/'source'/name),inverse_sha256=sha(text.encode()),approved_permission_sha256=expected['sha256'])
 for name,expected in exact['new_files'].items():
  match(product/'source'/name,expected);need(sources[name]==expected['sha256'],'new permission source manifest')
  source_checks[name]=dict(actual=pin(product/'source'/name),new_permission_source_unchanged=True)
 inputs=json.loads(raw(ORIGINAL/'host-r1/INPUTS.json'));fixtures=inputs['fixtures']
 for row in fixtures.values():match(Path(row['path']),row)
 out=a.output;need(not out.exists(),'new output');out.mkdir();(out/'tmp').mkdir();classes=out/'fixture-classes';classes.mkdir()
 closure=json.loads(raw(FROZEN/'CLOSURE.json'));deps=[]
 for n in closure['compiler_dependencies']:
  p=FROZEN/n;match(p,closure['retained_files'][n]);deps.append(p)
 tools={}
 for n in ('javac','java'):
  e=closure['external_tools'][n];tools[n]=Path(e['path']);match(tools[n],e)
 report=dict(schema='hepta.permission264.actual-final-product-host.v1',passed=False,executed_jar=pin(jar),full_product_jar_executed=True,
  complete_product_source_manifest=pin(product/'SOURCE-MANIFEST.json'),source_checks=source_checks,fixtures=fixtures,
  production_classes_shadowed=False,android_classes_shadowed=False,phone_operations=0,model_executed=False,permission_input_executed=False,
  old_baseline_reexecuted=False,tests={})
 argv=[str(tools['javac']),'--release','8','-proc:none','-implicit:none','-sourcepath','','-encoding','UTF-8',
  '-cp',os.pathsep.join(map(str,[jar]+deps)),'-d',str(classes)]+[v['path'] for v in fixtures.values()]
 report['compile']=exe(argv,out,'compile')
 if report['compile']['exit_code']==0:
  allowed=[Path(n).stem for n in fixtures];built=sorted(classes.rglob('*.class'))
  need(built and all(any(p.stem==n or p.stem.startswith(n+'$') for n in allowed) for p in built),'fixture-only outputs')
  report['fixture_class_count']=len(built)
  mains={'GeneralPermissionProtocolHostTest':'org.trillionnium.hepta.background.GeneralPermissionProtocolHostTest',
   'GeneralPermissionBindingHostTest':'org.trillionnium.hepta.local.GeneralPermissionBindingHostTest',
   'LegacyPermissionCoordinationHostRunner':'org.trillionnium.hepta.local.LegacyPermissionCoordinationHostRunner'}
  expected={'GeneralPermissionProtocolHostTest':(33,93),'GeneralPermissionBindingHostTest':(10,54),'LegacyPermissionCoordinationHostRunner':(30,191)}
  for name,main in mains.items():
   output=out/(name+'.json');argv=[str(tools['java']),'-cp',os.pathsep.join(map(str,[classes,jar]+deps)),main,'candidate',str(jar),str(output)]
   e=exe(argv,out,name)
   if output.exists():
    v=json.loads(raw(output));need(v['full_product_jar']==str(jar),'fixture actual CodeSource')
    e.update(result=pin(output),passed=v['passed'],case_count=v['case_count'],assertions=v['assertions'])
    need((v['case_count'],v['assertions'])==expected[name],'original fixture count')
   else:e['passed']=False
   report['tests'][name]=e
  report['passed']=all(e['exit_code']==0 and e['passed'] is True for e in report['tests'].values())
 result=put(out/'RESULT.json',enc(report));print(json.dumps(dict(passed=report['passed'],result=result,tests={n:{k:e.get(k) for k in ('exit_code','passed','case_count','assertions')} for n,e in report['tests'].items()})))
 return 0 if report['passed'] else 2
if __name__=='__main__':raise SystemExit(main())
