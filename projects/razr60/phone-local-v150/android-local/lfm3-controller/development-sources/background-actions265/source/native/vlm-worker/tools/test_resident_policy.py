#!/usr/bin/env python3
"""Compile and execute the exact resident v2 production control/state policy. No SDK or phone."""
from pathlib import Path
import argparse, hashlib, json, shutil, subprocess, sys
ROOT=Path(__file__).resolve().parents[1]
def pin(p):
    b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
    a=argparse.ArgumentParser(description=__doc__);a.add_argument('--out',type=Path,required=True);a.add_argument('--cxx',default=shutil.which('c++'));a=a.parse_args()
    o=a.out.resolve()
    if not a.cxx or o.exists() or o==ROOT or ROOT in o.parents:raise ValueError('compiler/new output outside source required')
    o.mkdir(parents=True,mode=0o700)
    files=[ROOT/'native/vlm-worker.cpp',ROOT/'tests/resident-policy-fixture.cpp',Path(__file__).resolve()]
    before=[pin(p) for p in files]
    result={'schema':'hepta.vlm.resident-policy-host.v1','source_files':before,'passed':False,'phone_contacted':False,'sdk_resources_executed':False,'commands':[]}
    def run(argv,name):
        q=subprocess.run(list(map(str,argv)),capture_output=True,timeout=60)
        so=o/(name+'.stdout');se=o/(name+'.stderr');so.write_bytes(q.stdout);se.write_bytes(q.stderr)
        result['commands'].append({'argv':list(map(str,argv)),'exit':q.returncode,'stdout':pin(so),'stderr':pin(se)})
        if q.returncode:raise RuntimeError(name+': '+q.stderr.decode('utf-8','replace')[-3000:])
        return q.stdout
    try:
        s=files[0].read_text();start='// BEGIN RESIDENT_V2_POLICY -- the host fixture compiles this exact production block.\n';end='// END RESIDENT_V2_POLICY\n'
        if s.count(start)!=1 or s.count(end)!=1:raise ValueError('unique production policy boundaries required')
        block=s[s.index(start):s.index(end)+len(end)]
        template=files[1].read_text()
        if template.count('@PRODUCTION_POLICY@')!=1:raise ValueError('one actual production placeholder required')
        cpp=o/'resident-policy.cpp';cpp.write_text(template.replace('@PRODUCTION_POLICY@',block))
        result['production_block_sha256']=hashlib.sha256(block.encode()).hexdigest();result['generated']=pin(cpp)
        exe=o/'resident-policy';run([a.cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror','-pedantic',cpp,'-o',exe],'compile')
        q=json.loads(run([exe],'execute'))
        if not q.get('passed') or q.get('cases')!=10 or not q.get('actual_production_policy_executed'):raise ValueError('actual fixture result differs')
        result['result']=q;result['sources_unchanged']=[pin(p) for p in files]==before
        if not result['sources_unchanged']:raise ValueError('source changed during qualification')
        result['passed']=True
    except Exception as e:result['error']=str(e)
    (o/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps({k:result.get(k) for k in ['passed','result','error']}))
    return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
