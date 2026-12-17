#!/usr/bin/env python3
"""Execute exact v2 production resource owners and control I/O on host SDK doubles."""
from pathlib import Path
import argparse, hashlib, json, shutil, subprocess
ROOT=Path(__file__).resolve().parents[1]
def pin(p):
    b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--out',type=Path,required=True);p.add_argument('--cxx',default=shutil.which('c++'));a=p.parse_args()
    o=a.out.resolve()
    if not a.cxx or o.exists() or o==ROOT or ROOT in o.parents:raise ValueError('compiler/new output outside source required')
    o.mkdir(parents=True,mode=0o700)
    files=[ROOT/'native/vlm-worker.cpp',ROOT/'tests/resident-resources-fixture.cpp',Path(__file__).resolve()]+sorted((ROOT/'vendor/llama').glob('*.h'))
    before=[pin(x) for x in files]
    result={'schema':'hepta.vlm.resident-resources-host.v1','source_files':before,'passed':False,'phone_contacted':False,'sdk_kernels_executed':False,'android_ownership_executed':False,'commands':[]}
    def run(argv,name):
        q=subprocess.run(list(map(str,argv)),capture_output=True,timeout=60)
        so=o/(name+'.stdout');se=o/(name+'.stderr');so.write_bytes(q.stdout);se.write_bytes(q.stderr)
        result['commands'].append({'argv':list(map(str,argv)),'exit_code':q.returncode,'stdout':pin(so),'stderr':pin(se)})
        if q.returncode:raise RuntimeError(name+': '+q.stderr.decode('utf-8','replace')[-6000:])
        return q.stdout
    try:
        source=files[0].read_text()
        def block(start,end,include_end=True):
            if source.count(start)!=1 or source.count(end)!=1:raise ValueError('unique production boundaries required')
            left=source.index(start);right=source.index(end,left)+(len(end) if include_end else 0)
            return source[left:right]
        blocks={
            '@POLICY@':block('// BEGIN RESIDENT_V2_POLICY -- the host fixture compiles this exact production block.\n','// END RESIDENT_V2_POLICY\n'),
            '@RESOURCES@':block('// BEGIN RESIDENT_V2_REQUEST_RESOURCES -- exercised verbatim by host resource doubles.\n','// END RESIDENT_V2_REQUEST_RESOURCES\n'),
            '@CONTROL@':block('std::string resident_read_control(ResidentSession &s){','Request parse_resident_request(',False)}
        template=files[1].read_text()
        result['production_blocks']={}
        for marker,value in blocks.items():
            if template.count(marker)!=1:raise ValueError('one placeholder required: '+marker)
            template=template.replace(marker,value)
            result['production_blocks'][marker]={'bytes':len(value.encode()),'sha256':hashlib.sha256(value.encode()).hexdigest()}
        cpp=o/'resident-resources.cpp';cpp.write_text(template);result['generated']=pin(cpp)
        exe=o/'resident-resources'
        run([a.cxx,'-std=c++17','-O2','-Wall','-Wextra','-Werror','-pedantic','-pthread','-I'+str(ROOT/'vendor/llama'),cpp,'-o',exe],'compile')
        q=json.loads(run([exe],'execute'))
        if not q.get('passed') or q.get('cases')!=21 or not q.get('actual_production_resources_executed') or not q.get('actual_production_control_io_executed'):raise ValueError('resource/control fixture result differs')
        result['result']=q
        result['sources_unchanged']=[pin(x) for x in files]==before
        if not result['sources_unchanged']:raise ValueError('source changed during qualification')
        result['passed']=True
    except Exception as e:result['error']=str(e)
    (o/'RESULT.json').write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps({k:result.get(k) for k in ['passed','result','error']}))
    return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
