from pathlib import Path
import json,hashlib,os,subprocess,zipfile
R=Path(__file__).resolve().parent
J=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
D=Path('/home/qq/hepta-ede0-final226-unified-staging-r1/compiler-dependencies')
B=Path('/home/qq/hepta-2817368e-integrated242-r1/build-r2')
N=Path('/home/qq/hepta-2817368e-integrated243-r2/build-r1')
def pin(p):
 b=Path(p).read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 o=R/'output';o.mkdir();q=dict(schema='hepta243.independent-home-whole-product-regression.v1',passed=False,phone_operations=0,live_cleanup_proof=False,production_sources_compiled_or_shadowed=False,Binder_DM_target_clock_are_synthetic=True,steps=[])
 try:
  x=json.loads((R/'INPUTS.json').read_bytes())
  jars={'baseline':B/'compiled-app.jar','candidate':N/'compiled-app.jar'}
  assert pin(jars['baseline'])['sha256']=='294cbdaf3f38886eeab81e5738ed816894998fd0531bb4c22d2177ab6532b7b2'
  assert pin(jars['candidate'])['sha256']=='84fb73bc14148d15cafec98fe0c0ab5940562609835f0a68949177620e60dbb4'
  src=N/'source/src/org/trillionnium/hepta/background/PublicRetiredForeignObservation.java'
  assert pin(src)['sha256']=='66fb621d762d5b7e9e3f1b5a59d0d3e9d4acccaf735361daff0582f4d300a1ea'
  deps=[D/'json-20240303.jar',D/'android.jar'];tests=sorted((R/'test').glob('*.java'))
  assert pin(deps[0])['sha256']=='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
  assert pin(deps[1])['sha256']=='d9eb9da824d9e247a352f570f01e1169e725b2954bca9e283a71786c59b59f9a'
  q['inputs']=x['raw']+[pin(p) for p in [src,*jars.values(),*deps,*tests]]
  for r in q['inputs']:assert pin(Path(r['path']))==r
  classes=o/'fixture-classes';empty=o/'empty-sourcepath';classes.mkdir();empty.mkdir()
  def run(name,argv):
   p=subprocess.run(list(map(str,argv)),capture_output=True,timeout=90,cwd=R)
   so=o/(name+'.stdout');se=o/(name+'.stderr');so.write_bytes(p.stdout);se.write_bytes(p.stderr)
   q['steps'].append(dict(name=name,argv=list(map(str,argv)),exit_code=p.returncode,stdout=pin(so),stderr=pin(se)))
   return p
  cp=os.pathsep.join(map(str,[jars['candidate'],*deps]))
  p=run('compile',[J/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',cp,'-d',classes,*tests])
  assert p.returncode==0,p.stderr.decode()[-2000:]
  q['fixture_classes']=[pin(p) for p in sorted(classes.rglob('*.class'))]
  assert q['fixture_classes'] and all(Path(r['path']).name.startswith('Home243') for r in q['fixture_classes'])
  q['regressions']={};q['class_origins']={};q['product_class_counts']={}
  for mode,jar in jars.items():
   with zipfile.ZipFile(jar) as z:q['product_class_counts'][mode]=sum(n.endswith('.class') for n in z.namelist())
   assert q['product_class_counts'][mode]==1743
   log=o/(mode+'.class-load.log');cp=os.pathsep.join(map(str,[classes,jar,*deps]))
   p=run(mode,[J/'java','-Xmx512m','-Xlog:class+load=info:file='+str(log),'-cp',cp,'org.trillionnium.hepta.background.Home243Regression',mode,x['actual_dir'],x['shared_dir'],jar])
   lines=[l[7:] for l in p.stdout.decode().splitlines() if l.startswith('RESULT ')]
   assert len(lines)==1,mode+': '+p.stderr.decode()[-1500:]
   q['regressions'][mode]=json.loads(lines[0]);origins=[]
   for name in ('PublicRetiredForeignObservation','PublicRetiredForeignObservation$Read','PublicRetiredForeignReader','PublicRetiredForeignWindows','PublicOwnGroupPhysicalFence','ProfileTaskFragments'):
    cls='org.trillionnium.hepta.background.'+name
    ls=[l for l in log.read_text().splitlines() if ' '+cls+' source: ' in l]
    assert len(ls)==1 and ls[0].endswith('file:'+str(jar)),ls
    origins.append(dict(class_name=cls,origin=str(jar),class_load_line=ls[0]))
   q['class_origins'][mode]=origins
  for r in q['inputs']:assert pin(Path(r['path']))==r
  q['passed']=all(v['passed'] for v in q['regressions'].values())
 except Exception as e:q['failure']=repr(e)
 p=o/'RESULT.json';p.write_text(json.dumps(q,sort_keys=True,indent=2)+'\n')
 print(json.dumps(dict(passed=q['passed'],result=pin(p),failure=q.get('failure'))))
 return 0 if q['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
