#!/usr/bin/env python3
"""Prepare a pinned unsigned250 builder; do not build, sign or touch a device."""
import ast, difflib, hashlib, json, shutil
from pathlib import Path

LOCAL = Path('/workspace/scratch/2817368e5cf7')
PRIOR = LOCAL/'mobile_models/integration249-r1'
BACK = LOCAL/'android_displays/back_preparation_after249/candidate-r3'
REF = LOCAL/'android_displays/back_preparation_after249/reference'
OUT = LOCAL/'android_displays/build250/integrated250-r1'
HOST = Path('/home/qq/hepta-2817368e-integrated250-r1')
BASE = Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')

def sha(b): return hashlib.sha256(b).hexdigest()
def ref(p):
    b=p.read_bytes(); return {'path':str(p),'bytes':len(b),'sha256':sha(b)}
def encode(v): return (json.dumps(v,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode()
def put(p,b):
    p.parent.mkdir(parents=True,exist_ok=True)
    if p.exists(): assert p.read_bytes()==b, str(p)
    else: p.write_bytes(b)
def once(s,a,b):
    assert s.count(a)==1, (a,s.count(a));return s.replace(a,b,1)

builder=PRIOR/'build249.py'
assert ref(builder)['sha256']=='d4d9859335148ddc8c6a5707956ba942a847277f5e048c8b5e635af930a9cf2e'
base_result=PRIOR/'BUILD-RESULT.json';report=json.loads(base_result.read_bytes())
assert ref(base_result)['sha256']=='eb78eb9347b51ac91a003dc81c1594854a89e97674141ebd498b43dd2fec6b91'
patches={}; rows=[]
for name in ['GeneralAppObservation.java','GeneralAppResource.java']:
    rel='src/org/trillionnium/hepta/local/'+name
    before=(REF/name).read_bytes();after=(BACK/rel).read_bytes()
    expected={'GeneralAppObservation.java':('0328c44aff7fdd0585235de16f9114bc19d3177af9d0fae12ae3ee78677dd0dd','3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45',71036),'GeneralAppResource.java':('260c3220808ffb20bd776bb90817d3499c8241b7a4a7cae7f8f6f02560d8073c','2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2',39076)}[name]
    assert (sha(before),sha(after),len(after))==expected
    patches[rel]={'bytes':len(after),'sha256':sha(after),'before_sha256':sha(before)}
    a=before.decode().splitlines(keepends=True);b=after.decode().splitlines(keepends=True)
    changes=[]
    for tag,i,j,k,l in difflib.SequenceMatcher(a=a,b=b,autojunk=False).get_opcodes():
        if tag!='equal': changes.append({'kind':tag,'before_lines':[i,j],'after_lines':[k,l],'before':''.join(a[i:j]),'after':''.join(b[k:l])})
    restored=list(b)
    for r in reversed(changes):
        k,l=r['after_lines'];assert ''.join(restored[k:l])==r['after'];restored[k:l]=r['before'].splitlines(keepends=True)
    assert ''.join(restored).encode()==before
    rows.append({'relative':rel,'before_sha256':sha(before),'after_sha256':sha(after),'exact_line_replacements':changes})
    put(OUT/'patches-r1'/rel,after)

bound={'schema':'hepta250.exact-back-source-boundaries.v1','base_version':249,'version_code':250,'files':rows,
       'inherited_history_guard':{'builder':{**ref(builder),'path':str(BASE.parent/'build249.py')},
                                  'source_boundaries':{**ref(PRIOR/'SOURCE-BOUNDARIES.json'),'path':str(BASE.parent/'SOURCE-BOUNDARIES.json')}}}
put(OUT/'SOURCE-BOUNDARIES.json',encode(bound))
candidate={'schema':'hepta250.reviewed-back-candidate.v1','base_version':249,'version_code':250,
 'base_complete_build':{**ref(base_result),'path':str(BASE/'RESULT.json')},'base_product':report['compiled_app'],
 'patches':patches,'allowed_changed_families':['org/trillionnium/hepta/local/GeneralAppObservation','org/trillionnium/hepta/local/GeneralAppResource'],
 'source_boundaries':{**ref(OUT/'SOURCE-BOUNDARIES.json'),'path':str(HOST/'SOURCE-BOUNDARIES.json')},
 'candidate_regression':{**ref(BACK/'RESULT.json'),'path':'/home/qq/hepta-2817368e-back-preparation-after249-r3/regression-r1/RESULT.json'},
 'independent_source_review':ref(LOCAL/'mobile_models/back_preparation_after249/REVIEW-MOBILE-r3.json'),
 'scope':{'back_only':True,'normal_node_dispatch_unchanged':True,'AX_equality_not_relaxed':True,'original_claim_not_replayed':True,
          'original_work_lease_planning_deadlines_preserved':True,'complete_post_proof_AX_read':True,
          'native_members_unchanged':44,'new_native_or_model_payload':False,'phone_operations':0,'signed':False}}
put(OUT/'CANDIDATE-MANIFEST.json',encode(candidate))

s=builder.read_text()
assignments={'BASE':"Path('/home/qq/hepta-2817368e-integrated249-r1/build-r1')",'VERSION':repr('0.250.0-geniex013-bg-actions'),
 'PINS':repr({'RESULT.json':[ref(base_result)['bytes'],ref(base_result)['sha256']],
              'SOURCE-MANIFEST.json':[report['source_manifest']['bytes'],report['source_manifest']['sha256']],
              'compiled-app.jar':[report['compiled_app']['bytes'],report['compiled_app']['sha256']],
              Path(report['unsigned_apk']['path']).name:[report['unsigned_apk']['bytes'],report['unsigned_apk']['sha256']]}),
 'PATCHES':repr(patches),'ALLOWED_CHANGED_FAMILIES':repr(candidate['allowed_changed_families']),
 'CANDIDATE_MANIFEST_BYTES':repr(ref(OUT/'CANDIDATE-MANIFEST.json')['bytes']),
 'CANDIDATE_MANIFEST_SHA256':repr(ref(OUT/'CANDIDATE-MANIFEST.json')['sha256']),
 'SOURCE_BOUNDARIES_PIN':repr([ref(OUT/'SOURCE-BOUNDARIES.json')['bytes'],ref(OUT/'SOURCE-BOUNDARIES.json')['sha256']])}
ls=s.splitlines(keepends=True)
for n in reversed(ast.parse(s).body):
    if isinstance(n,ast.Assign) and len(n.targets)==1 and isinstance(n.targets[0],ast.Name) and n.targets[0].id in assignments:
        ls[n.lineno-1:n.end_lineno]=[n.targets[0].id+' = '+assignments[n.targets[0].id]+'\n']
s=''.join(ls)
new_guard=(Path(__file__).parent/'guard250.txt').read_text()
start=s.index('def verify_session_routing_change(');end=s.index('\ndef class_family(',start)
s=s[:start]+new_guard+'\n'+s[end:]

replacements=[
 ('Build unsigned249 from the complete frozen248 closure and four exact reviewed Java sources.','Build unsigned250 from the complete frozen249 closure and two exact reviewed Back-only sources.'),
 ('Reuse all 44 members of the pinned frozen248 APK','Reuse all 44 members of the pinned frozen249 APK'),
 ("'Complete frozen248 native inventory required'","'Complete frozen249 native inventory required'"),
 ('native_worker_reused_from_frozen248=True','native_worker_reused_from_frozen249=True'),
 ("return {},[reference(BASE/'hepta-local-0.248.0-geniex013-bg-actions-unsigned.apk')]","return {},[reference(BASE/'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk')]"),
 ("baseline_result.get('schema') == 'hepta248.complete-source-build.v1'", "baseline_result.get('schema') == 'hepta249.complete-source-build.v1'"),
 ("baseline_result.get('version_code') == 248","baseline_result.get('version_code') == 249"),
 ("baseline_result.get('java_sources') == 386","baseline_result.get('java_sources') == 388"),
 ("baseline_result.get('java_classes') == 1754","baseline_result.get('java_classes') == 1756"),
 ('actual completed248 donor receipt required','actual completed249 donor receipt required'),
 ('len(original) == 1520','len(original) == 1522'),
 ('complete frozen248 source tree differs','complete frozen249 source tree differs'),
 ("donor = BASE / 'hepta-local-0.248.0-geniex013-bg-actions-unsigned.apk'","donor = BASE / 'hepta-local-0.249.0-geniex013-bg-actions-unsigned.apk'"),
 ('len(original_java) == 386','len(original_java) == 388'),
 ('complete386 production Java set plus exact two declared helpers required','complete388 production Java set unchanged; no new Java helper source'),
 ('len(old_classes) == 1754','len(old_classes) == 1756'),
 ('complete frozen248 baseline1754 class membership required','complete frozen249 baseline1756 class membership required'),
 ("schema='hepta249.changed-classes.v1'","schema='hepta250.changed-classes.v1'"),
 ("'actual249_build_identity'","'actual250_build_identity'"),
 ('version_code=249, source_inputs','version_code=250, source_inputs'),
 ('frozen248 donor native payload differs','frozen249 donor native payload differs'),
 ('frozen248 donor must be unsigned','frozen249 donor must be unsigned'),
 ("('org.trillionnium.hepta.local', '249', VERSION)","('org.trillionnium.hepta.local', '250', VERSION)"),
 ('frozen248_unchanged=True','frozen249_unchanged=True'),
 ('observation_dispatch_and_equality_unchanged=True','observation_node_dispatch_and_equality_unchanged=True, back_preparation_revalidated_before_claim=True'),
 ('reviewed249 manifest and exact source patches required','reviewed250 manifest and exact source patches required'),
 ("schema='hepta249.complete-source-build.v1', passed=False, steps=[], version_code=249, version_name=VERSION, base_version_code=248", "schema='hepta250.complete-source-build.v1', passed=False, steps=[], version_code=250, version_name=VERSION, base_version_code=249")]
for a,b in replacements:s=once(s,a,b)
s=once(s,"need(manifest.count('android:versionCode=\"248\"') == 1 and manifest.count('android:versionName=\"0.248.0-geniex013-bg-actions\"') == 1, 'exact frozen248 Manifest version attributes required')", "need(manifest.count('android:versionCode=\"249\"') == 1 and manifest.count('android:versionName=\"0.249.0-geniex013-bg-actions\"') == 1, 'exact frozen249 Manifest version attributes required')")
s=once(s,"manifest = manifest.replace('android:versionCode=\"248\"', 'android:versionCode=\"249\"', 1)","manifest = manifest.replace('android:versionCode=\"249\"', 'android:versionCode=\"250\"', 1)")
s=once(s,"manifest = manifest.replace('android:versionName=\"0.248.0-geniex013-bg-actions\"', 'android:versionName=\"0.249.0-geniex013-bg-actions\"', 1)","manifest = manifest.replace('android:versionName=\"0.249.0-geniex013-bg-actions\"', 'android:versionName=\"0.250.0-geniex013-bg-actions\"', 1)")
s=once(s,"'source_boundaries', 'inherited_mobi_builder', 'inherited_mobi_source_boundaries'", "'source_boundaries', 'inherited_mobi_builder', 'inherited_mobi_source_boundaries', 'inherited_history_builder', 'inherited_history_source_boundaries'")
old_mount="'--ro-bind', str(BASE.parent/'build248.py'), str(BASE.parent/'build248.py'), '--ro-bind', str(BASE.parent/'SOURCE-BOUNDARIES.json'), str(BASE.parent/'SOURCE-BOUNDARIES.json')"
new_mount="'--ro-bind', str(BASE.parent/'build249.py'), str(BASE.parent/'build249.py'), '--ro-bind', str(BASE.parent/'SOURCE-BOUNDARIES.json'), str(BASE.parent/'SOURCE-BOUNDARIES.json'), '--dir', '/home/qq/hepta-2817368e-integrated248-r2', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '/home/qq/hepta-2817368e-integrated248-r2/build-r1', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '/home/qq/hepta-2817368e-integrated248-r2/build248.py', '--ro-bind', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json', '/home/qq/hepta-2817368e-integrated248-r2/SOURCE-BOUNDARIES.json'"
s=once(s,old_mount,new_mount)
compile(s,'build250.py','exec')
# Literal assignments that carry compiler/native pins are unchanged byte-for-byte in value.
def assigns(txt):
    return {n.targets[0].id:ast.literal_eval(n.value) for n in ast.parse(txt).body if isinstance(n,ast.Assign) and isinstance(n.targets[0],ast.Name) and n.targets[0].id in ('DEPENDENCIES_SHA','NATIVE_INVENTORY_SHA256')}
assert assigns(s)==assigns(builder.read_text())
put(OUT/'build250.py',s.encode())
summary={'schema':'hepta250.builder-preparation.v1','builder':{**ref(OUT/'build250.py'),'path':str(HOST/'build250.py')},
 'candidate_manifest':{**ref(OUT/'CANDIDATE-MANIFEST.json'),'path':str(HOST/'CANDIDATE-MANIFEST.json')},
 'source_boundaries':{**ref(OUT/'SOURCE-BOUNDARIES.json'),'path':str(HOST/'SOURCE-BOUNDARIES.json')},
 'patches':patches,'inherits_actual249_builder':ref(builder),'native_and_compiler_literals_unchanged':True,
 'source_inverse_restores249':True,'inherited249_then248_guards_mandatory':True,'phone_operations':0,'build_executed':False,'signed':False}
put(OUT/'PREPARATION.json',encode(summary));print(json.dumps(summary,ensure_ascii=False,indent=2))
