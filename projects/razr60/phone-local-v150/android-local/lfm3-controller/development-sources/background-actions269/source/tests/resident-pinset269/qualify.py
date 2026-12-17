#!/usr/bin/python3
import hashlib,json,subprocess,time
from pathlib import Path
ROOT=Path(__file__).resolve().parent
BASE=ROOT.parent/'mobile-models268/native-audit/qualified268.cpp'
def block(text,marker):
 start=text.index(marker);brace=text.index('{',start);depth=0
 for end in range(brace,len(text)):
  if text[end]=='{':depth+=1
  elif text[end]=='}':
   depth-=1
   if depth==0:return text[start:end+1]
 raise AssertionError('unclosed '+marker)
def ref(p):
 b=p.read_bytes();return dict(path=str(p),bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def main():
 out=ROOT/'qualification-r1';out.mkdir(exist_ok=False)
 old=BASE.read_text();new=(ROOT/'hepta-local-vlm-worker.cpp').read_text()
 marker='    void bind_pins(Request &r,const std::vector<Held *> &fresh)'
 a,b=block(old,marker),block(new,marker)
 assert new.replace(b,a)==old
 pins=new[new.index('struct Pin {'):new.index('// BEGIN RESIDENT_V2_POLICY')]
 assert pins==old[old.index('struct Pin {'):old.index('// BEGIN RESIDENT_V2_POLICY')]
 producer_lines=['    for(const auto &pin:runtime_pins)fresh.push_back(r.pin(r.native_dir,pin,false));',
  '    fresh.push_back(r.pin(r.files+"/"+r.profile->directory,r.profile->model,true));',
  '    fresh.push_back(r.pin(r.files+"/"+r.profile->directory,r.profile->projector,true));']
 for line in producer_lines:assert old.count(line)==1 and new.count(line)==1
 prefix='''#include <algorithm>\n#include <cstring>\n#include <iostream>\n#include <memory>\n#include <stdexcept>\n#include <string>\n#include <vector>\n#include <sys/stat.h>\n#include <cstdint>\nvoid need(bool x,const char *s){if(!x)throw std::runtime_error(s);}\n'''
 body=(ROOT/'fixture-body.cpp').read_text()
 body=body.replace('// PRODUCTION_FUNCTIONS_INSERTED_HERE',
  'struct BaselineSession:SessionFields{\n'+a+'\n};\nstruct CandidateSession:SessionFields{\n'+b+'\n};')
 body=body.replace('// PRODUCTION_PRODUCER_INSERTED_HERE',
  'std::vector<Held *> production_fresh(Request &r){\n    std::vector<Held *> fresh;\n'+'\n'.join(producer_lines)+'\n    return fresh;\n}')
 fixture=out/'ActualProductionPinset.cpp';fixture.write_text(prefix+pins+body)
 steps=[]
 def run(name,argv):
  began=time.monotonic();p=subprocess.run(argv,stdin=subprocess.DEVNULL,capture_output=True)
  stdout=out/(name+'.stdout');stderr=out/(name+'.stderr');stdout.write_bytes(p.stdout);stderr.write_bytes(p.stderr)
  steps.append(dict(name=name,argv=argv,returncode=p.returncode,elapsed_seconds=time.monotonic()-began,
   stdout=ref(stdout),stderr=ref(stderr)))
  if p.returncode:raise RuntimeError(name+': '+p.stderr.decode())
  return p.stdout
 result=dict(schema='hepta.resident-pinset269-production-function-qualification.v1',passed=False,steps=steps)
 try:
  binary=out/'pinset-host'
  run('compile',['/usr/bin/g++','-std=c++17','-O2','-Wall','-Wextra','-Werror',str(fixture),'-o',str(binary)])
  baseline=json.loads(run('baseline',[str(binary),'baseline']))
  candidate=json.loads(run('candidate',[str(binary),'candidate']))
  assert baseline['passed'] and baseline['baseline_failure_reproduced'] and candidate['passed']
  result.update(passed=True,baseline=baseline,candidate=candidate,phone_operations=0,model_inference_performed=False,
   actual_production_bind_pins_bodies_compiled_verbatim=True,actual_runtime_profile_pin_arrays_compiled_verbatim=True,
   actual_production_fresh_vector_construction_statements_compiled_verbatim=True,
   all_other_worker_source_bytes_unchanged=True,source=ref(ROOT/'hepta-local-vlm-worker.cpp'),
   baseline_source=ref(BASE),patch=ref(ROOT/'pinset.patch'),fixture=ref(fixture),runner=ref(Path(__file__).resolve()),
   source_report=ref(ROOT/'SOURCE.json'),
   fixture_boundaries=['native GGUF/runtime full-hash I/O represented by already verified held file identities; real Phone receipt proves all9+2 hashes passed',
    'hv_unchanged filesystem port; production comparison logic executes unchanged',
    'parent/private directory checks are counted fixture ports; their production implementations remain unchanged',
    'no SDK/backend/model loading or Phone operation executed'])
 except Exception as e:result.update(error=type(e).__name__+': '+str(e))
 (out/'RESULT.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps(result,ensure_ascii=False))
 return 0 if result['passed'] else 1
if __name__=='__main__':raise SystemExit(main())
