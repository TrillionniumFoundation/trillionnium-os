#!/usr/bin/env python3
"""Actual pinned artifacts + production profile/selection + Python template qualification.
No phone, model inference, native minja or GPU/NPU execution is performed.
"""
import argparse,hashlib,json,os,pathlib,subprocess,traceback,zipfile,xml.etree.ElementTree as ET
from jinja2 import Environment
def sha(p):
 h=hashlib.sha256()
 with p.open('rb') as f:
  for b in iter(lambda:f.read(8*1024*1024),b''):h.update(b)
 return h.hexdigest()
def main():
 ap=argparse.ArgumentParser()
 for k in ('source','out','xiaomi-fixture','xiaomi-settings','ctrip-fixture','ctrip-settings','actual-vlm-request','gguf-audit'):
  ap.add_argument('--'+k,type=pathlib.Path,required=True)
 ap.add_argument('--compiled-app',type=pathlib.Path)
 a=ap.parse_args();S=a.source.resolve();O=a.out.resolve();O.mkdir(exist_ok=False)
 T=S/'tests/sico-gui-profile';P=pathlib.Path('/home/qq/hepta-razr-941a-20261205')
 jdk=P/'toolchains-audit-r1/jdk-17.0.21+9';js=P/'toolchains-audit-r1/json-20240303.jar'
 donor=P/'candidate149-integrated-r1';android=P/'toolchain-android-r1/platform-api36/android-36/android.jar'
 pins=json.loads((S/'native/calendar-ocr-runtime-pins.json').read_text())
 deps=[android,donor/'compile-only-window-infos.jar',*[donor/'ocr-java'/pathlib.Path(x['path']).name for x in pins['java_jars']]]
 sources=sorted((S/'src').rglob('*.java'));tests=[T/'SicoGuiProfileHostTest.java']
 inputs=[a.xiaomi_fixture/'owner.json',a.xiaomi_fixture/'step-07-model-0.json',a.xiaomi_fixture/'step-07-visual-prompt-source-0.json',
         a.xiaomi_settings,a.ctrip_fixture/'owner.json',a.ctrip_settings,*[a.actual_vlm_request/n for n in ('system.txt','prompt.txt','request.json')]]
 original={str(p.resolve()):sha(p) for p in inputs}
 source_hashes={str(p.relative_to(S)):sha(p) for p in sources};test_hashes={str(p.relative_to(S)):sha(p) for p in tests}
 R=dict(schema='hepta.sico-gui-profile-host-qualification.v1',passed=False,source=str(S),phone_operations=0,model_inference=False,native_jinja_executed=False,
        device_compatibility_proved=False,source_profile_only=True,final_native_hash_fence_merge_and_rebuild_required=True,steps=[])
 def save(): (O/'RESULT.json').write_text(json.dumps(R,ensure_ascii=False,indent=2)+'\n')
 def run(name,argv,timeout=240):
  argv=list(map(str,argv));p=subprocess.run(argv,cwd=S,capture_output=True,timeout=timeout)
  (O/(name+'.stdout')).write_bytes(p.stdout);(O/(name+'.stderr')).write_bytes(p.stderr)
  R['steps'].append(dict(name=name,argv=argv,exit_code=p.returncode));save();print(json.dumps(dict(step=name,exit_code=p.returncode)),flush=True)
  if p.returncode:raise RuntimeError(name+' failed: '+p.stderr.decode(errors='replace')[-5000:])
 def settings(src,leaf):
  b=src.read_bytes()
  if b.lstrip().startswith(b'<'):
   values=[e.text for e in ET.fromstring(b) if e.tag=='string' and e.get('name')=='settings'];assert len(values)==1
   p=O/leaf;p.write_text(values[0]);return p
  return src
 try:
  assert original[str((a.xiaomi_fixture/'owner.json').resolve())]=='292f0fb7a7bb809d1aade61d20a16982ee9e5f6211a9fd94f29f0f0f3f7f4032'
  assert original[str((a.ctrip_fixture/'owner.json').resolve())]=='050ec9c926c2df2f4f0618537739b06556b2975935637dd2e82f0ff070cca67b'
  assert original[str((a.actual_vlm_request/'system.txt').resolve())]=='ae2808bed142ba0769775415acd791abdef23a146926a4ce13a5c787dc591915'
  assert original[str((a.actual_vlm_request/'prompt.txt').resolve())]=='1e64a1e7378e1231081d74da377e6e4678b839dddcc01e3f499f7e274be02288'
  # Model selection does not broaden the actual node/action/permission grammar.
  sensitive=['ActionDecision.java','DecisionGrammar.java','PromptActionDomain.java','NativeActionSnapshotCheck.java','HeptaAccessibilityService.java','VisualPromptProjection.java','VlmInferenceAdapter.java']
  for n in sensitive:
   rel='src/org/trillionnium/hepta/local/'+n
   baseline=subprocess.check_output(['git','show','e5ae98f249373b45b3b4cc28358dc52e50bf72e0:'+rel],cwd=S)
   assert hashlib.sha256(baseline).hexdigest()==source_hashes[rel],n+' unexpectedly changed'
  if a.compiled_app: jar=a.compiled_app.resolve()
  else:
   dest=O/'production';dest.mkdir()
   run('compile-production',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,deps)),'-d',dest,*sources])
   jar=O/'compiled-app.jar'
   with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as z:
    for p in sorted(dest.rglob('*.class')):z.write(p,p.relative_to(dest).as_posix())
  jar_sha=sha(jar);classes=O/'tests';classes.mkdir()
  run('compile-test',[jdk/'bin/javac','--release','8','-proc:none','-encoding','UTF-8','-cp',os.pathsep.join(map(str,[js,jar,*deps])),'-d',classes,*tests])
  with zipfile.ZipFile(jar) as z:assert not {p.relative_to(classes).as_posix() for p in classes.rglob('*.class')}.intersection(z.namelist())
  xs=settings(a.xiaomi_settings,'original-xiaomi-settings.json');cs=settings(a.ctrip_settings,'original-ctrip-settings.json')
  run('profile-java',[jdk/'bin/java','-Djava.awt.headless=true','-cp',os.pathsep.join(map(str,[classes,js,jar,*deps])),
      'org.trillionnium.hepta.local.SicoGuiProfileHostTest',O,a.xiaomi_fixture,xs,a.ctrip_fixture,cs,a.actual_vlm_request])
  j=json.loads((O/'java-result.json').read_text());assert j['passed']
  mh=a.gguf_audit/'Sico-GUI-4B-Q4_0.gguf.json';ph=a.gguf_audit/'mmproj-Sico-GUI-4B-f16.gguf.json'
  model=json.loads(mh.read_text());projector=json.loads(ph.read_text())
  assert model['full_file_rehashed'] and projector['full_file_rehashed'] and model['revision']==projector['revision']=='6624cc9393e036c7d9eec0fefb7b960ef28f6ba7'
  for d,prefix in [(model,'model'),(projector,'projector')]:
   p=pathlib.Path(d['file']);assert p.name==j[prefix+'_file'] and p.stat().st_size==j[prefix+'_bytes']==d['bytes']
   assert sha(p)==j[prefix+'_sha256']==d['sha256']
  m=model['metadata'];v=projector['metadata'];assert m['general.architecture']==j['architecture']=='qwen35'
  assert m['tokenizer.ggml.model']==j['tokenizer_model']=='gpt2' and m['tokenizer.ggml.pre']==j['tokenizer_pre']=='qwen35'
  assert m['qwen35.block_count']==32 and m['qwen35.embedding_length']==v['clip.vision.projection_dim']==2560
  assert m['qwen35.attention.recurrent_layers'].count(True)==24 and m['qwen35.attention.recurrent_layers'].count(False)==8
  assert v['general.architecture']=='clip' and v['clip.projector_type']=='qwen3vl_merger' and v['clip.vision.patch_size']==16 and v['clip.vision.spatial_merge_size']==2
  assert v['clip.vision.block_count']==24 and not any(v['clip.vision.is_deepstack_layers'])
  tp=pathlib.Path(model['template']['path']);tb=tp.read_bytes();assert len(tb)==7756 and sha(tp)==j['template_sha256']=='a4aee8afcf2e0711942cf848899be66016f8d14a889ff9ede07bca099c28f715'
  env=Environment();env.globals['raise_exception']=lambda s:(_ for _ in ()).throw(ValueError(s));template=env.from_string(tb.decode())
  system=(O/'selected-system.txt').read_text();prompt=(O/'unchanged-actual-prompt.txt').read_text();marker='<__media__>'
  def render(s,p,thinking=False):return template.render(messages=[dict(role='system',content=s),dict(role='user',content=marker+p)],tools=None,enable_thinking=thinking,add_generation_prompt=True,add_vision_id=False)
  def strict(s,p):return '<|im_start|>system\n'+s+'<|im_end|>\n<|im_start|>user\n'+marker+p+'<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n'
  actual=render(system,prompt);assert actual==strict(system,prompt) and prompt in actual and system in actual
  old=(a.actual_vlm_request/'system.txt').read_text()
  assert old==system+'\n' and render(old,prompt)!=strict(old,prompt)
  assert render(system,prompt,True)!=strict(system,prompt)
  assert render(system,prompt+' \t\n')!=strict(system,prompt+' \t\n') # no post-seal trim repair
  (O/'actual-template-render.txt').write_text(actual)
  native=(S/'native/vlm-worker/native/vlm-worker.cpp').read_text()
  for pin in [j['profile'],j['model_file'],j['model_sha256'],j['projector_file'],j['projector_sha256'],j['template_sha256'],'sico-gui-model']:
   assert pin in native
  assert original=={str(p.resolve()):sha(p) for p in inputs}
  assert source_hashes=={str(p.relative_to(S)):sha(p) for p in sources} and test_hashes=={str(p.relative_to(S)):sha(p) for p in tests}
  assert sha(jar)==jar_sha
  for name,value in [('source-sha256.json',source_hashes),('test-source-sha256.json',test_hashes),('original-fixture-sha256.json',original)]:
   (O/name).write_text(json.dumps(value,indent=2)+'\n')
  R.update(passed=True,cases=j['case_count'],assertions=j['assertions'],compiled_app=str(jar),compiled_app_sha256=jar_sha,source_files=len(sources),
     source_unchanged=True,fixtures_unchanged=True,production_class_overrides=False,java_result_sha256=sha(O/'java-result.json'),
     full_weights_rehashed=True,model_header_audit=dict(path=str(mh),sha256=sha(mh)),projector_header_audit=dict(path=str(ph),sha256=sha(ph)),
     embedded_template_sha256=j['template_sha256'],template_checks=5,exact_template_render=True,original_system_one_lf_conflict_demonstrated=True,
     no_variable_prompt_or_owner_or_tool_payload_trim=True,raw_model_coordinate_output_rejected=True,language_device_required='HTP0',vision_device_required='GPUOpenCL',
     sico_phone_performance_measured=False,sico_phone_business_success_claimed=False)
 except Exception as e:
  R['error']=str(e);(O/'failure.txt').write_text(traceback.format_exc());save();raise
 save();print(json.dumps({k:v for k,v in R.items() if k!='steps'},ensure_ascii=False),flush=True)
if __name__=='__main__':main()
