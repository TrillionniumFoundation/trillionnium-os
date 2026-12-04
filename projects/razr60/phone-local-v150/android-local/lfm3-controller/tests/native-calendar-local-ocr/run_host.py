#!/usr/bin/env python3
"""Compile current pure OCR binding/cancellation production and replay the actual
host OCR plus actual captured phone PNG. No Android/OCR/model/phone execution."""
import argparse,hashlib,importlib.util,json,subprocess,sys,time,traceback
from pathlib import Path
HERE=Path(__file__).resolve().parent
JDK=Path('/home/alex/hepta-razr-resume-20261121-c98f4b30-r1/toolchains/temurin17.0.21-r1/extracted/jdk-17.0.21+9')
JAR=Path('/home/alex/hepta-model-runtime-20261127-model-r1/json-20240303.jar')
def need(ok,message):
 if not ok:raise ValueError(message)
def ref(p):
 p=Path(p).resolve();a=p.stat();raw=p.read_bytes();z=p.stat()
 need((a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)==(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns),'source changed while read')
 return dict(path=str(p),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def put(p,raw):
 p.parent.mkdir(parents=True,exist_ok=True)
 with p.open('xb')as f:f.write(raw)
def save(p,value):put(p,(json.dumps(value,ensure_ascii=False,indent=2,allow_nan=False)+'\n').encode())
def main():
 parser=argparse.ArgumentParser();parser.add_argument('--source',type=Path,required=True);parser.add_argument('--output',type=Path,required=True)
 a=parser.parse_args();S=a.source.resolve();O=a.output.resolve();O.mkdir(parents=True,exist_ok=False)
 report=dict(schema='hepta.calendar-ocr85.host-binding-gate.v1',all_pass=False,phone_operations=0,android_execution=False,
  model_execution=False,actual_phone_image=True,actual_host_ocr_source=True,synthetic_lifecycle_clocks=True,stages=[])
 inputs=[];toolrefs=[]
 try:
  root=S/'tests/native-calendar-local-ocr';need(root.resolve()==HERE,'same source gate required')
  manifest=json.loads((root/'ACTUAL-INPUTS.json').read_bytes())
  inputs.extend([ref(root/'ACTUAL-INPUTS.json'),ref(Path(__file__))])
  for row in manifest['files']:
   current=ref(root/row['path']);need((current['bytes'],current['sha256'])==(row['bytes'],row['sha256']),'actual fixture '+row['path']);inputs.append(current)
  P=S/'src/org/trillionnium/hepta/local'
  production=[P/'NativeCalendarOcrEvidence.java',P/'NativeCalendarOcrCancellation.java']
  test=root/'NativeCalendarOcrEvidenceHostTest.java'
  inputs.extend(ref(p) for p in production+[test,P/'LocalTaskController.java',root/'SOURCE-SPLICES.json'])
  splices=json.loads((root/'SOURCE-SPLICES.json').read_bytes());controller=(P/'LocalTaskController.java').read_text()
  source086=[S/'tests/source086-qualification'/name for name in ('predecessor.py','source-splices.json')]
  pins086=('a8ff293ec4bb98b25addc036e34b793bf4bca6de080ffcbd394f82ba2383be65','4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b')
  need(all(ref(p)['sha256']==pin for p,pin in zip(source086,pins086)),'exact reviewed 086 source qualification')
  inputs.extend(ref(p)for p in source086)
  spec086=importlib.util.spec_from_file_location('source086_ocr_qualification',source086[0])
  proof086=importlib.util.module_from_spec(spec086);spec086.loader.exec_module(proof086)
  controller085,qualification086=proof086.predecessor(controller.encode(),'LocalTaskController')
  report['source086_qualification']=qualification086
  source085=[S/'tests/source085-qualification'/name for name in ('predecessor.py','source-splices.json')]
  pins=('13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b','9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277')
  need(all(ref(p)['sha256']==pin for p,pin in zip(source085,pins)),'exact reviewed current 085 source qualification')
  inputs.extend(ref(p) for p in source085)
  spec=importlib.util.spec_from_file_location('source085_ocr_qualification',source085[0])
  proof=importlib.util.module_from_spec(spec);spec.loader.exec_module(proof)
  ocr_component,source085_proof=proof.component(controller085,'LocalTaskController','ocr_component')
  report['source085_qualification']=source085_proof
  inverse=ocr_component.decode()
  for splice in reversed(splices['changes']):
   need(inverse.count(splice['after'])==1,'unique complete production inverse '+splice['label']);inverse=inverse.replace(splice['after'],splice['before'],1)
  need(hashlib.sha256(inverse.encode()).hexdigest()==splices['original_controller_sha256'],'complete original controller inverse')
  offer=controller.index('NativeAppSession.CalendarOffer offer=nativeTask.offerCalendarDate(')
  ocr=controller.index('java.util.Map<String,Object> ocr=readNativeCalendarOcr(')
  native=controller.index('NativeAppSession.CalendarModelRequest request=awaitNativeCalendarModel(')
  need(offer<ocr<native,'original offer precedes OCR and real model')
  need('new JSONObject(ocr)' in controller and 'step-%02d-calendar-ocr.json' in controller,'actual OCR persisted and passed to real model')
  need('if(ocr!=null)ocr.cancel();' in controller and 'if(closedEngine)synchronized(handleLock)' in controller,'cancellation notification and actual close remain separate')
  report['controller_source_check_only']=dict(full_inverse_verified=True,original_offer_before_ocr=True,real_model_after_ocr=True,full_controller_compiled_here=False)
  tools=[JDK/'bin/javac',JDK/'bin/java',JAR];toolrefs=[ref(p) for p in tools]
  classes=O/'classes';classes.mkdir()
  commands=[([str(JDK/'bin/javac'),'-encoding','UTF-8','-Xlint:all','-Werror','-cp',str(JAR),'-d',str(classes)]+[str(p) for p in production+[test]],'compile'),
   ([str(JDK/'bin/java'),'-cp',str(classes)+':'+str(JAR),'org.trillionnium.hepta.local.NativeCalendarOcrEvidenceHostTest',
     str(root/'fixture/actual-crop.png'),str(root/'fixture/actual-host-ocr.json'),str(root/'fixture/actual-calendar-prompt.json')],'replay')]
  for command,label in commands:
   start=time.monotonic();done=subprocess.run(command,cwd=S,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=120)
   put(O/(label+'.stdout'),done.stdout);put(O/(label+'.stderr'),done.stderr)
   report['stages'].append(dict(label=label,command=command,exit_code=done.returncode,seconds=time.monotonic()-start,
    stdout=ref(O/(label+'.stdout')),stderr=ref(O/(label+'.stderr'))))
   need(done.returncode==0,'actual '+label+' failed')
   if label=='replay':report['replay']=json.loads(done.stdout)
  need(report['replay']['passed'] is True and report['replay']['phone_operations']==0,'actual replay required')
  report['source_inputs_unchanged']=all(ref(q['path'])==q for q in inputs)
  report['tools_unchanged']=all(ref(q['path'])==q for q in toolrefs)
  need(report['source_inputs_unchanged'] and report['tools_unchanged'],'input changed across actual compile/replay')
  report['all_pass']=True
 except Exception as e:
  report['error']=str(e);report['traceback']=traceback.format_exc()
 finally:
  report['source_inputs']=inputs;report['tools']=toolrefs;report['classes']=[ref(p) for p in sorted((O/'classes').rglob('*.class'))] if(O/'classes').exists()else[]
  save(O/'RESULT.json',report);print(json.dumps(dict(all_pass=report['all_pass'],result=ref(O/'RESULT.json'),phone_operations=0)))
 return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
