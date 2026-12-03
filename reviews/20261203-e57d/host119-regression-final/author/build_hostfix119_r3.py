"""Exact HOST-only repairs for the two real remaining119 fixture failures."""
from pathlib import Path
import ast, hashlib, json, shutil
N=Path(__file__).resolve().parents[1]
SRC=N/'overlay-r2';OUT=N/'overlay-r3'
def need(v,m):
 if not v:raise RuntimeError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def once(s,a,b):
 need(s.count(a)==1,'one complete repair context: '+a[:100]);return s.replace(a,b,1)
def save(p,b):
 p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
def encode(v):return (json.dumps(v,sort_keys=True,indent=2)+'\n').encode()
need(not OUT.exists(),'new independent r3 overlay')
shutil.copytree(SRC,OUT)
changes=[]
def patch(rel,original,pairs):
 old=original.read_bytes();text=old.decode()
 for a,b in pairs:text=once(text,a,b)
 new=text.encode();ast.parse(text,filename=rel);back=text
 for a,b in reversed(pairs):back=once(back,b,a)
 need(back.encode()==old,'complete original HOST source roundtrip')
 save(OUT/rel,new);changes.append(dict(path=rel,original=pin(old),candidate=pin(new),edits=[dict(before=a,after=b,count=1)for a,b in pairs],whole_original_restored=True))
 return new

HREL='tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'
HOLD=(N/'reference118/DetailScrollHostTest.java').read_bytes()
need(pin(HOLD)==dict(bytes=34705,sha256='a3b394ffffd0b06a0ef0181dcbb9c588c22f49e745e846d8c9b44b46b6392e1d'),'complete original lifetime fixture')
ANCHOR='                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));\n'
ADDED='''            long fixtureTaskDeadline=Math.min(env.session.expiresElapsed,Math.addExact(SystemClock.elapsedRealtime(),120000L));
            task.bindOrderPreviewLifetime(env.session,fixtureTaskDeadline,SystemClock.elapsedRealtime());
'''
HNEW=once(HOLD.decode(),ANCHOR,ANCHOR+ADDED).encode()
save(N/'generated-r3/DetailScrollHostTest.java',HNEW)
save(N/'generated-r3/LIFETIME-FIXTURE.json',encode(dict(schema='hepta.current119.ordinary-host-lifetime-source.v1',path=HREL,original=pin(HOLD),candidate=pin(HNEW),before=ANCHOR,after=ANCHOR+ADDED,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,single_original_session_bind=True,original_tests_and_assertions_changed=False,production_changed=False,phone_operations=0)))

block='''# The real119 Controller binds the existing task deadline and owned lease
# exactly once before any frame. This old HOST H constructed Session directly.
# Its new explicit120s task fixture is bounded by that same existing lease;
# it never extends a lease, resets a clock, dispatches or changes a test case.
lifetime_source=W/'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'
lifetime_raw=lifetime_source.read_bytes()
assert dict(bytes=len(lifetime_raw),sha256=hashlib.sha256(lifetime_raw).hexdigest())==HOLD_PIN,'complete unchanged original H fixture'
lifetime_controller=W/PKG/'LocalTaskController.java'
lifetime_controller_raw=lifetime_controller.read_bytes()
assert dict(bytes=len(lifetime_controller_raw),sha256=hashlib.sha256(lifetime_controller_raw).hexdigest())==dict(bytes=376936,sha256='f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609'),'complete actual119 Controller lifetime producer'
lifetime_call='                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\\n'
assert lifetime_controller_raw.decode().count(lifetime_call)==1,'one actual Controller lifetime binding'
lifetime_before=ANCHOR_VALUE
lifetime_after=AFTER_VALUE
lifetime_text=once(lifetime_raw.decode(),lifetime_before,lifetime_after)
assert once(lifetime_text,lifetime_after,lifetime_before).encode()==lifetime_raw,'complete original H inverse'
lifetime_generated=D/'DetailScrollHostTest.java';lifetime_generated.write_text(lifetime_text)
assert nc.count(str(lifetime_source))==1 and str(lifetime_generated) not in nc,'one original navigation H compiler input'
nc[nc.index(str(lifetime_source))]=str(lifetime_generated)
lifetime_proof=dict(schema='hepta.current119.ordinary-host-lifetime.v1',original_fixture=ref(lifetime_source),generated_fixture=ref(lifetime_generated),controller=ref(lifetime_controller),controller_call=lifetime_call,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,whole_fixture_inverse_equal=True,original_test_cases_changed=False,production_lifetime_guard_replaced=False,phone_operations=0)
'''.replace('HOLD_PIN',repr(pin(HOLD))).replace('ANCHOR_VALUE',repr(ANCHOR)).replace('AFTER_VALUE',repr(ANCHOR+ADDED))
opairs=[("nc.append(str(W/'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java'))\n","nc.append(str(W/'tests/native-xiaomi-ordinary-preview/OrdinaryPreviewHostTest.java'))\n"+block),
 ("[W/PKG/'HeptaAccessibilityService.java',gpath,sampling_path,task_path,nav_path,oldg,oldsh,Path(__file__)]","[W/PKG/'HeptaAccessibilityService.java',gpath,sampling_path,task_path,nav_path,oldg,oldsh,lifetime_source,Path(__file__)]"),
 (" parent_ui=ref(gpath),parent_sampling=ref(sampling_path),parent_full_controller=ref(task_path),parent_classes=class_refs,"," current119_lifetime_fixture=lifetime_proof,\n parent_ui=ref(gpath),parent_sampling=ref(sampling_path),parent_full_controller=ref(task_path),parent_classes=class_refs,")]
ordinary=patch('tests/native-xiaomi-ordinary-preview/run_host.py',N/'reference118/ordinary_preview_run_host.py',opairs)

prefix='''    # Only this historical counterfactual receives the whole119->118 copy.
    # None of the thirteen exact119 Service changes is extracted into this
    # FORM fixture. Prove that closed absence before using unchanged115 logic.
    qualified119=h.source115_qualification()
    prior119,prefix119=qualified119['candidate119_predecessor'](service.encode(),relative,optional=True)
    prefix119_record=None
    if prefix119 is not None:
        rows119=[row for row in qualified119['_CURRENT119']if row['path']==relative]
        need(len(rows119)==1 and len(rows119[0]['splices'])==13
             and rows119[0]['candidate']==dict(bytes=len(service.encode()),sha256=sha(service.encode()))
             and rows119[0]['original']==dict(bytes=len(prior119),sha256=sha(prior119)),
             'complete actual119/118 Service pair before historical-only fixture projection')
        excluded119=[]
        for ordinal,edit in enumerate(rows119[0]['splices']):
            need(edit['after'] and text.count(edit['after'])==0,
                 'every exact119 Service change is outside this unchanged FORM fixture')
            excluded119.append(dict(ordinal=ordinal,actual119=dict(bytes=len(edit['after'].encode()),sha256=sha(edit['after'].encode())),generated_occurrences=0))
        prefix119_record=dict(schema='hepta.current119.to118.ctrip-historical-fixture.v1',whole_source_qualification=prefix119,
            excluded_complete119_contexts=excluded119,generated_before=dict(bytes=len(text.encode()),sha256=sha(text.encode())),
            generated_after=dict(bytes=len(text.encode()),sha256=sha(text.encode())),whole_generated_unchanged=True,
            primary_current_compilation_unchanged=True,historical_fixture_only=True,phone_operations=0)
        service=prior119.decode()
'''
ppairs=[("    relative=str(PKG/'HeptaAccessibilityService.java')\n    previous,proof=h.source115_predecessor(service.encode(),relative)\n","    relative=str(PKG/'HeptaAccessibilityService.java')\n"+prefix+"    previous,proof=h.source115_predecessor(service.encode(),relative)\n"),
 ("    return previous.decode(),work,dict(schema='hepta.current115.to114.ctrip-historical-fixture.v1',\n","    return previous.decode(),work,dict(schema='hepta.current115.to114.ctrip-historical-fixture.v1',\n        source119_historical_fixture_prefix=prefix119_record,\n")]
post=patch('tests/native-ctrip-post-effect-read/run_host.py',N/'reference118/posteffect_run_host.py',ppairs)

def inverse_function(name,new,old,pairs):
 return '\ndef '+name+'(raw):\n'+'''    identity=lambda value:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()}
    need(identity(raw)==NEW_PIN,'complete actual119 HOST producer before detached inverse')
    text=raw.decode();original=text
    pairs=PAIRS
    for before,after in reversed(pairs):
        need(text.count(after)==1,'one full119 HOST inverse context')
        text=text.replace(after,before,1)
    need(identity(text.encode())==OLD_PIN,'complete unchanged original HOST producer')
    previous=text
    for before,after in pairs:
        need(text.count(before)==1,'one complete original HOST forward context')
        text=text.replace(before,after,1)
    need(text==original,'whole actual119 HOST producer roundtrip')
    return previous.encode()

'''.replace('NEW_PIN',repr(pin(new))).replace('OLD_PIN',repr(pin(old))).replace('PAIRS',repr(pairs))
oinverse=inverse_function('_ordinary119_host_producer_predecessor',ordinary,(N/'reference118/ordinary_preview_run_host.py').read_bytes(),opairs)
lifetime_validator='''def _ordinary119_lifetime_fixture(c,v):
    original_ref=dict(path=str(c.root/'tests/native-xiaomi-detail-scroll/DetailScrollHostTest.java'),**HOLD_PIN)
    generated_ref=dict(path=str(c.out/'native-xiaomi-ordinary-preview/generated/DetailScrollHostTest.java'),**HNEW_PIN)
    controller_ref=dict(path=str(c.root/PKG/'LocalTaskController.java'),bytes=376936,sha256='f5f7151ad0367ff4d98749a7216b9accc227b1e8006f20e3c36daaa808f0b609')
    before=ANCHOR_VALUE;after=AFTER_VALUE
    original=c.file(original_ref,'source');generated=c.file(generated_ref,'output');controller=c.file(controller_ref,'source')
    need(original.count(before.encode())==1 and generated.count(after.encode())==1
         and original.replace(before.encode(),after.encode(),1)==generated
         and generated.replace(after.encode(),before.encode(),1)==original,'entire HOST H inverse changes only one bounded original lifetime bind')
    call='                nativeTask.bindOrderPreviewLifetime(background,deadline,SystemClock.elapsedRealtime());\\n'
    need(controller.count(call.encode())==1,'actual119 Controller performs the same one-time owned lifetime bind')
    expected=dict(schema='hepta.current119.ordinary-host-lifetime.v1',original_fixture=original_ref,generated_fixture=generated_ref,controller=controller_ref,controller_call=call,fixture_task_budget_ms=120000,clamped_to_existing_lease=True,whole_fixture_inverse_equal=True,original_test_cases_changed=False,production_lifetime_guard_replaced=False,phone_operations=0)
    need(v.get('current119_lifetime_fixture')==expected,'complete source-bound bounded HOST lifetime adaptation')
    for inventory in (v['inputs_before'],v['inputs_after']):
        need([r for r in inventory if r['path']==original_ref['path']]==[original_ref]
             and [r for r in inventory if r['path']==generated_ref['path']]==[generated_ref],
             'one complete original and generated H in unchanged input inventories')
    command=next(r for r in v['commands']if r['name']=='compile-complete-current-navigation')
    need(command['argv'].count(generated_ref['path'])==1 and original_ref['path'] not in command['argv'],
         'actual javac compiles precisely the bound H adaptation')

'''.replace('HOLD_PIN',repr(pin(HOLD))).replace('HNEW_PIN',repr(pin(HNEW))).replace('ANCHOR_VALUE',repr(ANCHOR)).replace('AFTER_VALUE',repr(ANCHOR+ADDED))
g85pairs=[('def _navigation_current114_comparison_view(c, v, ports, actual, recorded):',oinverse+lifetime_validator+'def _navigation_current114_comparison_view(c, v, ports, actual, recorded):'),
 ('    producer=_source(c,Path("tests/native-xiaomi-ordinary-preview/run_host.py"))\n','    producer=_ordinary119_host_producer_predecessor(_source(c,Path("tests/native-xiaomi-ordinary-preview/run_host.py")))\n'),
 ('    compiled_historical_ports=_navigation_platform_ports(c, v)\n','    _ordinary119_lifetime_fixture(c,v)\n    compiled_historical_ports=_navigation_platform_ports(c, v)\n')]
patch('tools/host_gate085.py',SRC/'tools/host_gate085.py',g85pairs)
pinverse=inverse_function('_posteffect119_host_producer_predecessor',post,(N/'reference118/posteffect_run_host.py').read_bytes(),ppairs)
patch('tools/host_gate086.py',SRC/'tools/host_gate086.py',[
 ('def _posteffect115_host_producer_predecessor(c,raw):',pinverse+'def _posteffect115_host_producer_predecessor(c,raw):'),
 ('    raw=_posteffect115_host_producer_predecessor(c,raw)\n','    raw=_posteffect115_host_producer_predecessor(c,_posteffect119_host_producer_predecessor(raw))\n')])
patch('tools/host_gate087.py',N/'reference118/host_gate087.py',[
 ('proof.get("schema")=="hepta.current116.sdk-parent-replay.v1"','proof.get("schema")=="hepta.current119.sdk-parent-replay.v1"')])
need(len(list(OUT.rglob('*.py')))==32,'exact32 reviewed HOST helper files')
save(N/'HOSTFIX119-R3-DELTA.json',encode(dict(schema='hepta.current119.remaining-host-fixtures.v1',changes=changes,original_java_source_files_changed=False,production_source_changed=False,original_cases_and_assertions_changed=False,whole_original_sources_restored=True,phone_operations=0)))
print(json.dumps(dict(helper_files=32,changed_paths=[r['path']for r in changes],delta=pin((N/'HOSTFIX119-R3-DELTA.json').read_bytes()),generated_H=pin(HNEW)),sort_keys=True))
