#!/usr/bin/env python3
"""Compile current whole History and the exact private terminal member.
The actual 086 fixture supplies only byte-verified unchanged dependencies/IO ports.
No Android runtime, phone, network, model, custody or recovery action is performed.
"""
import argparse
import difflib
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import stat
import subprocess
import time

BASE = Path('/home/alex/hepta-razr-gemma4-visual086-20261129-model-r3/repo')
PARENT = BASE.parent/'canonical-final-r1/checks/foreground-concurrency/RESULT.json'
PARENT_PIN = (76645, '29f5d827a36d4ade867838fe8d4f0ba62dcf0955bc7784302eb00ddac6f052c5')
FILES = {
 'src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java':
  ('58a8bb6c8af3e7951e940a71690f7692c51a41f1c465ca80cedb5ba633f1ab23',
   '377dee9972c97f92006f74afef5ea1021c8f4ff71fb57f7bd1bd4b5cf58fa639'),
 'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java':
  ('9798ab0ef5f3b5cfd061118b0cbe5ba065bed2c8fe11e4b2bf5182d1abddd1af',
   'a54d44cbadaff9d719bc1c271bc0e339c4af09c303f6eff538b572e1524e38c8'),
}
JSON_PIN = '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
JDK = Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
HERE = Path(__file__).resolve().parent

def sha(raw):
 return hashlib.sha256(raw).hexdigest()

def ref(p):
 p=Path(p).resolve()
 st=p.lstat()
 assert stat.S_ISREG(st.st_mode) and st.st_nlink==1, str(p)
 b=p.read_bytes()
 return {'path':str(p),'bytes':len(b),'sha256':sha(b)}

def checked(r):
 p=Path(r['path'])
 q=ref(p)
 assert all(q[k]==r[k] for k in ('path','bytes','sha256')), str(p)
 return p

def dump(p,v):
 raw=(json.dumps(v,ensure_ascii=False,indent=2)+'\n').encode()
 with p.open('xb') as f:f.write(raw)
 return ref(p)

def member(text,anchor):
 assert text.count(anchor)==1, anchor
 start=text.index(anchor);brace=text.index('{',start);depth=0
 # This fixed member has no braces in strings/comments; final full digest is recorded.
 for i in range(brace,len(text)):
  if text[i]=='{':depth+=1
  elif text[i]=='}':
   depth-=1
   if depth==0:return text[start:i+1]
 raise AssertionError('unterminated member')

def summary(raw):
 values=[json.loads(x) for x in raw.decode().splitlines() if x.startswith('{')]
 assert len(values)==1
 return values[0]

def main():
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument('--source',type=Path,required=True)
 ap.add_argument('--output',type=Path,required=True)
 ap.add_argument('--base-gate',type=Path,default=PARENT)
 a=ap.parse_args();source=a.source.resolve();out=a.output.resolve()
 out.mkdir(parents=True,exist_ok=False)
 report={'schema':'hepta.profile-history-first-refusal-host.v1','passed':False,'phone_operations':0,
  'android_runtime':False,'full_canonical_executed':False,'native_model_executed':False,'stages':[]}
 observed={}
 def keep(p):
  r=ref(p);observed[r['path']]=r;return r
 def command(name,argv):
  began=time.monotonic()
  r=subprocess.run(list(map(str,argv)),stdin=subprocess.DEVNULL,capture_output=True,timeout=120)
  so=out/(name+'.stdout');se=out/(name+'.stderr')
  so.write_bytes(r.stdout);se.write_bytes(r.stderr)
  report['stages'].append({'name':name,'argv':list(map(str,argv)),'exit_code':r.returncode,
    'elapsed_seconds':time.monotonic()-began,'stdout':ref(so),'stderr':ref(se)})
  assert r.returncode==0, name+' failed'
  return r.stdout
 try:
  parent_path=a.base_gate.resolve();parent_ref=keep(parent_path)
  if parent_path==PARENT:assert (parent_ref['bytes'],parent_ref['sha256'])==PARENT_PIN
  else:assert parent_path==out.parent/'foreground-concurrency/RESULT.json'
  parent=json.loads(parent_path.read_text())
  assert parent['schema']=='hepta.foreground-concurrency-host.v1' and parent['all_pass'] is True
  assert parent['strict_release8'] is True and parent['source_inputs_unchanged'] is True and parent['json_jar_unchanged'] is True
  assert [s['name'] for s in parent['stages']]==['compile','custody','receipts','recovery_entry']
  assert all(type(s['exit_code']) is int and s['exit_code']==0 for s in parent['stages'])
  for s in parent['stages']:
   checked(s['stdout']);checked(s['stderr']);keep(s['stdout']['path']);keep(s['stderr']['path'])
  json_jar=checked(parent['json_jar']);assert parent['json_jar']['sha256']==JSON_PIN;keep(json_jar)
  original_compile=parent['stages'][0]['argv']
  assert original_compile[:10]==[str(JDK/'bin/javac'),'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all,-options','-Werror','-cp',str(json_jar)]
  keep((JDK/'bin/javac').resolve());keep((JDK/'bin/java').resolve())
  data=json.loads((HERE/'source-splices.json').read_text());keep(HERE/'source-splices.json')
  assert set(data)==set(FILES)
  qualifier=source/'tests/source087-qualification/background_sources.py'
  keep(qualifier)
  qspec=importlib.util.spec_from_file_location('history087_background_component',qualifier)
  component=importlib.util.module_from_spec(qspec);qspec.loader.exec_module(component)
  for p in component.source_inputs(source):keep(p)
  qualification=[]
  for rel,(old_sha,new_sha) in FILES.items():
   current=(source/rel).read_bytes();old=(BASE/rel).read_bytes();keep(source/rel);keep(BASE/rel)
   qualified=component.predecessor(current,rel,'first_refusal')
   assert sha(qualified)==new_sha and sha(old)==old_sha
   inverse=qualified.decode()
   for s in reversed(data[rel]):
    assert inverse.count(s['after'])==1
    inverse=inverse.replace(s['after'],s['before'],1)
   assert inverse.encode()==old
   qualification.append({'current':ref(source/rel),'baseline':ref(BASE/rel),'whole_inverse_equal':True,
     'diagnostic_component_sha256':sha(qualified),'component_projection_is_qualification_only':True})
  history=source/'src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java'
  broker=source/'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java'
  bt=broker.read_text()
  append=member(bt,'    static void appendProfileHistoryDiagnostic(')
  anchor='            if(config.publicOwnGroupScope!=null&&publicProfileHistory!=null)appendProfileHistoryDiagnostic(terminal,publicProfileHistory,'
  assert bt.count(anchor)==1 and bt.index(anchor)>bt.index('    private JSONObject terminalRecord()')
  # No wire response, retained recovery/effect body, clock, or admission branch changed.
  without=bt
  for s in reversed(data['src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java']):
   without=without.replace(s['after'],s['before'],1)
  assert without.encode()==(BASE/'src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java').read_bytes()
  gen=out/'generated';gen.mkdir()
  terminal=gen/'HistoryDiagnosticTerminal.java'
  terminal.write_text('package org.trillionnium.hepta.background;\nimport org.json.JSONObject;\nimport java.nio.charset.StandardCharsets;\nfinal class HistoryDiagnosticTerminal {\n'+append+'\n}\n')
  keep(terminal)
  mapped=[]
  original_inputs=parent['source_inputs']
  for p,r in original_inputs.items():
   assert p==r['path'];checked(r);keep(p)
  for p in original_compile[12:]:
   assert p.endswith('.java') and p in original_inputs
   old=Path(p)
   if BASE in old.parents:
    rel=old.relative_to(BASE);actual=source/rel
    if str(rel) not in FILES:
     raw=actual.read_bytes()
     if str(rel) in component._data()['targets']['base086']:raw=component.predecessor(raw,str(rel))
     assert raw==old.read_bytes(),str(rel)
   elif source in old.parents:
    actual=old
   else:
    assert parent_path.parent/'android-io-fixture' in old.parents
    actual=gen/'ports'/old.relative_to(parent_path.parent/'android-io-fixture')
    actual.parent.mkdir(parents=True,exist_ok=True)
    actual.write_bytes(old.read_bytes())
   keep(actual);mapped.append(actual)
  assert history in mapped
  added=[HERE/'HistoryLatchSequenceHost.java',HERE/'ProfileHistoryFirstRefusalHostTest.java',terminal]
  for p in added:keep(p)
  keep(Path(__file__))
  classes=out/'classes';classes.mkdir()
  command('compile-current',[*original_compile[:10],'-d',classes,*mapped,*added])
  cp=str(classes)+os.pathsep+str(json_jar)
  report['parent_result']=parent_ref;report['production_qualification']=qualification
  report['current_production_sources']=[ref(p) for p in mapped if source/'src' in p.parents]
  report['terminal_member']={'source':ref(broker),'bytes':len(append.encode()),'sha256':sha(append.encode()),
    'compiled_port':ref(terminal),'actual_android_broker_compiled':False,'terminal_callsite_exact':True,
    'all_other_broker_bytes_unchanged':True,'wire_response_unchanged':True}
  report['legacy_cases']={}
  for s in parent['stages'][1:]:
   argv=list(s['argv']);assert argv[0]==str(JDK/'bin/java') and argv[1]=='-cp'
   argv[2]=cp
   if s['name']=='custody':
    assert len(argv)==5;argv[-1]=str(out/'actual-producer-samples')
   got=command('original-'+s['name'],argv);value=summary(got)
   old=parent['cases'][s['name']]
   assert value['passed'] is True and value['cases']==old['cases'] and value['assertions']==old['assertions']
   names=[x[5:] for x in got.decode().splitlines() if x.startswith('PASS ')]
   assert names==old['case_names']
   report['legacy_cases'][s['name']]=value
  value=summary(command('first-refusal-cases',[JDK/'bin/java','-cp',cp,'org.trillionnium.hepta.background.ProfileHistoryFirstRefusalHostTest']))
  assert value['passed'] is True and value['cases']==20 and value['assertions']>=75
  report['new_cases']=value
  current=summary(command('current-sequences',[JDK/'bin/java','-cp',cp,'org.trillionnium.hepta.background.HistoryLatchSequenceHost','current']))
  before=out/'counterfactual-source';before.mkdir()
  old_history=before/'PublicProfileRecentHistory.java';old_history.write_bytes((BASE/'src/org/trillionnium/hepta/background/PublicProfileRecentHistory.java').read_bytes());keep(old_history)
  old_classes=out/'counterfactual-classes';old_classes.mkdir()
  command('compile-actual086-counterfactual',[*original_compile[:8],'-cp',cp,'-d',old_classes,old_history])
  oldcp=str(old_classes)+os.pathsep+cp
  old=summary(command('actual086-counterfactual',[JDK/'bin/java','-cp',oldcp,'org.trillionnium.hepta.background.HistoryLatchSequenceHost','baseline']))
  assert current['passed'] is True and old['passed'] is True and current['cases']==old['cases']==4
  for x,y in zip(current['sequences'],old['sequences']):
   assert x['stored_reason']==x['first_exception'] and y['stored_reason']==y['later_exception']=='PUBLIC_HISTORY_PREVIOUS_REFUSAL'
   assert {k:v for k,v in x.items() if k!='stored_reason'}=={k:v for k,v in y.items() if k!='stored_reason'}
  report['counterfactual']={'actual086_whole_history':ref(old_history),'current':current,'baseline':old,
    'same_original_exceptions_and_custody_state':True,'baseline_overwrite_reproduced':True,
    'current_first_reason_preserved':True,'historical_runtime_or_phone_executed':False,
    'counterfactual_other_classes_from_current_compile':True}
  report['inputs_before']=list(observed.values())
  report['inputs_unchanged']=all(ref(p)==r for p,r in observed.items())
  assert report['inputs_unchanged']
  report['class_products']=[ref(p) for p in sorted(classes.rglob('*.class'))]
  report['counterfactual_class_products']=[ref(p) for p in sorted(old_classes.rglob('*.class'))]
  report['passed']=True
 except Exception as e:
  report['error']=type(e).__name__+': '+str(e)
  report['inputs_before']=list(observed.values())
  report['inputs_unchanged']=all(ref(p)==r for p,r in observed.items())
 result=dump(out/'RESULT.json',report)
 print(json.dumps({'passed':report['passed'],'result':result,'new_cases':report.get('new_cases'),'legacy_cases':report.get('legacy_cases'),
   'error':report.get('error'),'phone_operations':0},ensure_ascii=False))
 return 0 if report['passed'] else 1

if __name__=='__main__':raise SystemExit(main())
