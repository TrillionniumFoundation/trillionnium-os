#!/usr/bin/env python3
"""Run unchanged launch and reviewed AX fixtures against the complete246 JAR."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import hashlib,json,subprocess,sys

def pin(p):
    b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def checked(p,sha):
    assert pin(p)['sha256']==sha,str(p)
    return p

p=json.load(sys.stdin)
work=Path('/home/qq/hepta-2817368e-product246-root-gates-r1')
work.mkdir(mode=0o700,exist_ok=False)
for rel,text in p['files'].items():
    path=work/rel;assert '..' not in Path(rel).parts and not Path(rel).is_absolute()
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(text)
base=Path('/home/qq/hepta-2817368e-integrated246-r1/build-r1')
jar=checked(base/'compiled-app.jar','ac4d2f6d6efb948b9a632e2e59daf1cda499f637bef3352ec062582ad4397682')
obs=checked(Path('/home/qq/hepta-2817368e-observation246-r2/run-product-regression.py'),'166980908971e86e0c46e05adda414865c61aa561aeab8d81b4e8f88a3a3d274')
source=base/'source/src/org/trillionnium/hepta/local'
old=Path('/home/qq/hepta-2817368e-integrated245-r3/build-r1/source/src/org/trillionnium/hepta/local')
jobs={
 'launch':[work/'launch-harness/run-regression.py','--product-jar',jar,'--product-sha256',pin(jar)['sha256'],
     '--launch-budget','9500','--source',source/'GeneralAppResource.java','--source-sha256',
     '260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c','--output',work/'launch'],
 'observation':[obs,'--product-jar',jar,'--product-sha256',pin(jar)['sha256'],
     '--source',source/'GeneralAppObservation.java','--source-sha256','9aff5da1eed6506736fdbfc963814b0cb455295355251f1e1303a8bc7c21f4c3',
     '--session-source',source/'GeneralAppSession.java','--baseline-source',old/'GeneralAppObservation.java',
     '--baseline-session-source',old/'GeneralAppSession.java','--output',work/'observation']
}
def run(item):
    name,argv=item
    r=subprocess.run(['/usr/bin/python3','-I','-B',*map(str,argv)],capture_output=True,timeout=180)
    so=work/(name+'.stdout');se=work/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
    result=work/name/'RESULT.json'
    return dict(name=name,exit_code=r.returncode,stdout=pin(so),stderr=pin(se),result=pin(result) if result.exists() else None)
with ThreadPoolExecutor(max_workers=2) as pool:stages=list(pool.map(run,jobs.items()))
result=dict(schema='hepta246.complete-product-root-gates.v1',passed=all(s['exit_code']==0 and s['result'] for s in stages),
    product=pin(jar),stages=stages,phone_operations=0,model_executions=0)
out=work/'RESULT.json';out.write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps(dict(passed=result['passed'],result=pin(out),stages=stages)))
sys.exit(0 if result['passed'] else 1)
