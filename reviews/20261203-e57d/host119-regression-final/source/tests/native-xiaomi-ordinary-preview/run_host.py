from pathlib import Path
import json,hashlib,subprocess,os,time,traceback,importlib.util,difflib
import argparse
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
import host_external_inputs as _host_inputs
import current111_sdk as _sdk111
ap=argparse.ArgumentParser()
ap.add_argument('--source',type=Path,required=True);ap.add_argument('--output',type=Path,required=True)
for key in ('ui-result','sampling-result','task-result','navigation-result'):ap.add_argument('--'+key,type=Path,required=True)
args=ap.parse_args();W=args.source.resolve()
sdk111=_sdk111.load(W)
O=args.output.resolve();O.mkdir();D=O/'generated';D.mkdir()
PKG=Path('src/org/trillionnium/hepta/local')
def ref(p):
 return _host_inputs.ref(p)
resolved_bundle_abi={}
def verified_receipt(p,flag):
 v=json.loads(_host_inputs.read(p));assert v.get(flag) is True,('original receipt not passed',p)
 refs={}
 def walk(x,position=()):
  if isinstance(x,dict):
   if {'path','bytes','sha256'}<=set(x):
    r={k:x[k] for k in ['path','bytes','sha256']}
    if Path(r['path']).is_absolute():
     assert ref(Path(r['path']))==r,r;refs[r['path']]=r
    else:
     # This one producer field is a member descriptor in the already pinned
     # OCR package, not a filesystem ref relative to the gate working directory.
     assert position[-1:]==('ocr_public_abi_source',) and x==dict(path='java/ppocr6-sync-engine.jar',bytes=91781,sha256='f82c267dc995244445b9050cbc3fec37d714d6784baae8041bb1d2d28ad2727c'),('unsupported relative evidence member',position,x)
     absolute=Path('/home/alex/hepta-razr-paddleocr6-candidate-20261128-sourceaudit-r1/android-runtime-package-r1/java/ppocr6-sync-engine.jar')
     actual=ref(absolute);assert actual==dict(r,path=str(absolute))
     resolved_bundle_abi[str(absolute)]=actual;refs[str(absolute)]=actual
   for key,y in x.items():walk(y,position+(key,))
  elif isinstance(x,list):
   for index,y in enumerate(x):walk(y,position+(index,))
 walk(v);return v
def once(s,a,b):
 assert s.count(a)==1,(a[:100],s.count(a));return s.replace(a,b,1)
def receipt_source(command):
 roots=set()
 marker='/src/org/trillionnium/hepta/'
 for value in command:
  if not value.endswith('.java') or marker not in value:continue
  root=Path(value.split(marker,1)[0])
  if (root/'tests/native-app-goal/run_host.py').is_file():roots.add(root)
 assert len(roots)==1,('one complete current source root in actual compiler argv',roots)
 return roots.pop()
def current_command(command,source):
 result=[]
 for value in command:
  p=Path(value)
  if value.endswith('.java') and p.is_relative_to(source):
   q=W/p.relative_to(source)
   assert p.read_bytes()==q.read_bytes(),('current compiled source differs',p,q)
   value=str(q)
  result.append(value)
 return result
spec=importlib.util.spec_from_file_location('original_member_reader',W/'tests/observation-diagnostics/run_host.py');h=importlib.util.module_from_spec(spec);spec.loader.exec_module(h)
normal='在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。'
manual='测试采集订单预览[preview_open_sku]：'+normal
old_ui=(W/'tests/xiaomi-vl-auto/XiaomiVisualAutoHostTest.java').read_text()
uichanges=[('public final class XiaomiVisualAutoHostTest','public final class XiaomiOrdinaryVisualAutoHostTest'),
 ('private static final String OWNER="'+manual+'"','private static final String OWNER="'+normal+'"'),
 ('selected.nativeGoal.recognition.equals("complete_literal_manual_order_preview_fixture.v1/preview_open_sku")',
  'selected.nativeGoal.recognition.equals("complete_literal_one_unit_budgeted_order_preview.v1")')]
ui=old_ui
for a,b in uichanges:ui=once(ui,a,b)
back=ui
for a,b in reversed(uichanges):back=once(back,b,a)
assert back==old_ui
uip=W/'tests/native-xiaomi-ordinary-preview/XiaomiOrdinaryVisualAutoHostTest.java';assert uip.read_text()==ui
gpath=args.ui_result.resolve();g=verified_receipt(gpath,'all_pass')
cmd=list(g['commands'][0]['argv']);UI_SOURCE=receipt_source(cmd)
assert ref(W/PKG/'LocalTaskController.java')['sha256']==g['stage_A_guard']['source']['sha256']
assert g['source085_current_guard']['actual_current_guard_compiled'] is True
oldg=Path(next(x for x in cmd if x.endswith('/selection-guard/LocalTaskController.java')))
guard=h.body((W/PKG/'LocalTaskController.java').read_text(),'    static void requireLfm3VlToolsSelection(')
s=oldg.read_text();assert s.count(guard.strip())==1,'actual current complete guard is absent'
gp=D/'LocalTaskController.java';gp.write_text(s)
ui_cl=O/'ui-classes';ui_cl.mkdir();empty=O/'empty';empty.mkdir()
cmd[cmd.index('-d')+1]=str(ui_cl);cmd[cmd.index('-sourcepath')+1]=str(empty)
cmd[cmd.index(str(oldg))]=str(gp)
cmd[cmd.index(str(UI_SOURCE/'tests/xiaomi-vl-auto/XiaomiVisualAutoHostTest.java'))]=str(uip)
ui_bound=[]
for i,z in enumerate(cmd):
 if not z.endswith('.java'):continue
 p=Path(z)
 if p.is_relative_to(UI_SOURCE):
  q=W/p.relative_to(UI_SOURCE);assert p.read_bytes()==q.read_bytes();ui_bound.append(dict(before=ref(p),after=ref(q),same=True));cmd[i]=str(q)
compile_ui=cmd
sampling_path=args.sampling_result.resolve();sg=verified_receipt(sampling_path,'all_pass')
assert sg['case_count']==66
scmd=list(sg['stages'][0]['argv']);SAMPLING_SOURCE=receipt_source(scmd);oldsh=Path(next(x for x in scmd if x.endswith('/ObserverPipelineHost.java')))
sh=oldsh.read_text()
assert (SAMPLING_SOURCE/PKG/'HeptaAccessibilityService.java').read_bytes()==(W/PKG/'HeptaAccessibilityService.java').read_bytes()
newowner=h.body((W/PKG/'HeptaAccessibilityService.java').read_text(),'    private boolean xiaomiHomeOwner(')
assert sh.count(newowner)==1,'complete current owner method must already be compiled'
oldbody=h.body(sh,'    static Map<String,Object> exerciseInitialSampling(');body=oldbody
body=once(body,'String literal="'+manual+'";','String literal="'+normal+'";')
body=once(body,'if(scenario.equals("later_preview_owner"))literal=literal.replace("preview_open_sku","preview_select_requested_variant");',
 'if(scenario.equals("later_preview_owner"))literal="测试采集订单预览[preview_select_requested_variant]：'+normal+'";')
body=once(body,'            out.put("actual_complete_pair_sha256",SamplingActualReplay.PAIR_SHA);',
 '''            out.put("actual_owner_recognition",goal.recognition);out.put("actual_owner_literal",goal.immutableOwner);
            out.put("actual_owner_sha256",goal.ownerSha256);
            out.put("actual_complete_pair_sha256",SamplingActualReplay.PAIR_SHA);''')
sh=once(sh,oldbody,body)
shp=D/'ObserverPipelineHost.java';shp.write_text(sh)
home_cl=O/'home-classes';home_cl.mkdir();scmd[scmd.index('-d')+1]=str(home_cl);scmd[scmd.index(str(oldsh))]=str(shp)
for i,z in enumerate(scmd):
 if not z.endswith('.java'):continue
 p=Path(z)
 if p.is_relative_to(SAMPLING_SOURCE):
  q=W/p.relative_to(SAMPLING_SOURCE);assert p.read_bytes()==q.read_bytes();scmd[i]=str(q)
task_path=args.task_result.resolve();tg=verified_receipt(task_path,'passed');assert tg['schema']=='hepta.task-completion-host.v1' and all(s['exit_code']==0 for s in tg['stages'])
tc=tg['stages'][0]['argv'];TASK_SOURCE=receipt_source(tc);current_command(tc,TASK_SOURCE);javac=tc[0];taskclasses=Path(tc[tc.index('-d')+1]);controller_cl=O/'controller-classes';controller_cl.mkdir()
full_cmd=[javac, '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],'--release','8','-encoding','UTF-8','-proc:none','-Xlint:all','-Werror','-cp',str(taskclasses),'-d',str(controller_cl)]+[str(W/PKG/n) for n in ['NativeAppGoal.java','NativeXiaomiDetailScroll.java','LocalTaskController.java']]
classes=sorted(taskclasses.rglob('*.class'));class_refs=[ref(p) for p in classes]
nav_path=args.navigation_result.resolve();ng=verified_receipt(nav_path,'all_pass')
nc=list(ng['commands'][0]['argv']);NAVIGATION_SOURCE=receipt_source(nc);nav_cl=O/'navigation-classes';nav_cl.mkdir()
old_nav_cl=nc[nc.index('-d')+1];nc[nc.index('-d')+1]=str(nav_cl)
for i,z in enumerate(nc):
 if z.endswith('.java') and Path(z).is_relative_to(NAVIGATION_SOURCE):
  q=W/Path(z).relative_to(NAVIGATION_SOURCE);assert Path(z).read_bytes()==q.read_bytes();nc[i]=str(q)
nc.append(str(W/'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java'))
# The real119 Controller binds the existing task deadline and owned lease
# exactly once before any frame. This old HOST H constructed Session directly.
# Its new explicit120s task fixture is bounded by that same existing lease;
# it never extends a lease, resets a clock, dispatches or changes a test case.
lifetime_source=W/'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'
lifetime_raw=lifetime_source.read_bytes()
assert dict(bytes=len(lifetime_raw),sha256=hashlib.sha256(lifetime_raw).hexdigest())=={'bytes': 34705, 'sha256': 'a3b394ffffd0b06a0ef0181dcbb9c588c22f49e745e846d8c9b44b46b6392e1d'},'complete unchanged original H fixture'
lifetime_controller=W/PKG/'LocalTaskController.java'
lifetime_controller_raw=lifetime_controller.read_bytes()
assert dict(bytes=len(lifetime_controller_raw),sha256=hashlib.sha256(lifetime_controller_raw).hexdigest())==dict(bytes=376936,sha256='f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609'),'complete actual119 Controller lifetime producer'
lifetime_call='                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\n'
assert lifetime_controller_raw.decode().count(lifetime_call)==1,'one actual Controller lifetime binding'
lifetime_before='                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\n'
lifetime_after='                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\n            long fixtureTaskDeadline=Math.min(env.session.expiresElapsed,Math.addExact(SystemClock.elapsedRealtime(),120000L));\n            task.bindOrderPreviewLifetime(env.session,fixtureTaskDeadline,SystemClock.elapsedRealtime());\n'
lifetime_text=once(lifetime_raw.decode(),lifetime_before,lifetime_after)
assert once(lifetime_text,lifetime_after,lifetime_before).encode()==lifetime_raw,'complete original H inverse'
lifetime_generated=D/'DetailScrollHostTest.java';lifetime_generated.write_text(lifetime_text)
assert nc.count(str(lifetime_source))==1 and str(lifetime_generated) not in nc,'one original navigation H compiler input'
nc[nc.index(str(lifetime_source))]=str(lifetime_generated)
lifetime_proof=dict(schema='hepta.current119.ordinary-host-lifetime.v1',original_fixture=ref(lifetime_source),generated_fixture=ref(lifetime_generated),controller=ref(lifetime_controller),controller_call=lifetime_call,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,whole_fixture_inverse_equal=True,original_test_cases_changed=False,production_lifetime_guard_replaced=False,phone_operations=0)
na=list(ng['commands'][1]['argv']);na=[z.replace(old_nav_cl,str(nav_cl)) for z in na]
for i,z in enumerate(na):
 if Path(z).is_absolute() and Path(z).is_relative_to(NAVIGATION_SOURCE):na[i]=str(W/Path(z).relative_to(NAVIGATION_SOURCE))
na[-2]=str(O/'navigation-cases')
normal_argv=na[:-1];normal_argv[normal_argv.index('org.trillionnium.hepta.local.PreviewNavigationHostTest')]='org.trillionnium.hepta.local.OrdinaryPreviewHostTest'
normal_argv[-1]=str(O/'normal-cases')
case_inputs=[Path(na[4]),Path(na[6]),Path(na[8])]+[p for p in sorted(Path(na[5]).rglob('*')) if p.is_file()]
inputs=sorted(set([Path(z) for z in compile_ui+scmd+full_cmd+nc if z.endswith('.java')]+[W/PKG/'HeptaAccessibilityService.java',gpath,sampling_path,task_path,nav_path,oldg,oldsh,lifetime_source,Path(__file__)]+case_inputs+[Path(p) for p in resolved_bundle_abi]))
before=[ref(p) for p in inputs]
env=dict(os.environ)
for k in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH','PYTHONPATH','PYTHONOPTIMIZE']:env.pop(k,None)
result=dict(schema='hepta.xiaomi-ordinary-preview.full-host.v1',all_pass=False,commands=[],inputs_before=before,actual_sdk_111=sdk111.receipt(),
 current119_lifetime_fixture=lifetime_proof,
 parent_ui=ref(gpath),parent_sampling=ref(sampling_path),parent_full_controller=ref(task_path),parent_classes=class_refs,
 current_receipt_sources={'ui':str(UI_SOURCE),'sampling':str(SAMPLING_SOURCE),'task':str(TASK_SOURCE),'navigation':str(NAVIGATION_SOURCE)},
 original083_classes_reused=False,current_source_equivalence_required=True,
 resolved_bundle_abi_refs=list(resolved_bundle_abi.values()),only_exact_public_ocr_abi_member_resolved=True,
 current_complete_guard=dict(bytes=len(guard.encode()),sha256=hashlib.sha256(guard.encode()).hexdigest()),
 current_complete_service_owner=dict(bytes=len(newowner.encode()),sha256=hashlib.sha256(newowner.encode()).hexdigest()),
 ui_test_inverse_verified=True,ui_test_splices=[dict(before=a,after=b) for a,b in uichanges],
 host_model_assets_and_android_IO=True,phone_operations=0,model_inference=False,business_verified=False)
def run(n,a):
 a=sdk111.argv(a)
 t=time.monotonic();c=subprocess.run(a,stdout=subprocess.PIPE,stderr=subprocess.PIPE,env=env,timeout=180)
 so=O/(n+'.stdout');se=O/(n+'.stderr');so.write_bytes(c.stdout);se.write_bytes(c.stderr)
 row=dict(name=n,argv=a,exit_code=c.returncode,seconds=time.monotonic()-t,stdout=ref(so),stderr=ref(se));result['commands'].append(row);assert c.returncode==0,row
try:
 run('compile-complete-current-navigation',nc)
 run('original-navigation-cases',na)
 run('ordinary-navigation-cases',normal_argv)
 run('compile-full-current-controller',full_cmd)
 run('compile-ui-current-guard',compile_ui)
 a=list(g['commands'][2]['argv']);oldcl=g['commands'][0]['argv'][g['commands'][0]['argv'].index('-d')+1]
 a=[z.replace(oldcl,str(ui_cl)) for z in a];a[a.index('org.trillionnium.hepta.local.XiaomiVisualAutoHostTest')]='org.trillionnium.hepta.local.XiaomiOrdinaryVisualAutoHostTest';a[-1]=str(O/'ui-cases')
 run('normal-ui-transactions',a)
 run('compile-home-current-owner',scmd)
 a=list(sg['stages'][2]['argv']);oldcl=sg['stages'][0]['argv'][sg['stages'][0]['argv'].index('-d')+1];a=[z.replace(oldcl,str(home_cl)) for z in a];a[-1]=str(O/'HOME-CASES.json')
 run('normal-home-scope-cases',a)
 ur=json.loads((O/'ui-cases/RESULT.json').read_bytes());hr=json.loads((O/'HOME-CASES.json').read_bytes())
 assert ur['all_pass'] and len(ur['cases'])==14 and hr['all_pass'] and hr['cases']==38
 for row in hr['results']:
  v=row['actual']
  if row['case'] in ['actual_blank_banner','owned_content']:
   assert v['actual_owner_recognition']=='complete_literal_one_unit_budgeted_order_preview.v1' and v['actual_owner_literal']==normal
 nr=json.loads((O/'navigation-cases/CASES.json').read_bytes());ordinary=json.loads((O/'normal-cases/RESULT.json').read_bytes())
 assert nr['all_pass'] and len(nr['cases'])==25 and ordinary['all_pass'] and len(ordinary['cases'])==9
 result.update(all_pass=True,navigation_case_count=25,navigation_assertions=nr['assertions'],ordinary_case_count=9,ordinary_assertions=ordinary['assertions'],navigation_result=ref(O/'navigation-cases/CASES.json'),ordinary_result=ref(O/'normal-cases/RESULT.json'),ui_case_count=14,ui_assertions=ur['assertions'],home_case_count=38,home_assertions=hr['assertions'],
 actual_full_Controller_and_Goal_compiled=True,exact_runtime_profile_ui_transactions_executed=True,current_Service_owner_executed=True,
 ui_result=ref(O/'ui-cases/RESULT.json'),home_result=ref(O/'HOME-CASES.json'))
except Exception as e:result.update(error=type(e).__name__+': '+str(e),traceback=traceback.format_exc())
finally:
 result['inputs_after']=[ref(p) for p in inputs];result['parent_classes_after']=[ref(p) for p in classes]
 result['all_pass']=result['all_pass'] and result['inputs_before']==result['inputs_after'] and result['parent_classes']==result['parent_classes_after'] and sdk111.unchanged()
 (O/'RESULT.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
 print(json.dumps(dict(result=ref(O/'RESULT.json'),all_pass=result['all_pass'],error=result.get('error'))))
raise SystemExit(0 if result['all_pass'] else 1)
