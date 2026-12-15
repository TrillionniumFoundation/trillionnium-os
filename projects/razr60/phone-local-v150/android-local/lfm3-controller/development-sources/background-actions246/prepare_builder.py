from pathlib import Path
import ast,hashlib,json,re

root=Path(__file__).resolve().parents[1]
out=Path(__file__).resolve().parent
old=(root/'integration245/build245.py').read_text()
def constants(parsed):
    return {n.targets[0].id:ast.literal_eval(n.value) for n in parsed.body
        if isinstance(n,ast.Assign) and isinstance(n.targets[0],ast.Name)
        and n.targets[0].id in ('PINS','NATIVE_PINS','DEPENDENCIES_SHA','PATCHES')}
prior=constants(ast.parse(old));patches=dict(prior['PATCHES'])
sources={p:'/home/qq/hepta-2817368e-integrated245-r3/build-r1/source/'+p for p in patches}
plan=json.loads((out/'SOURCE-PLAN.json').read_text());seen=set()
for row in plan:
    rel=row['relative'];after=row['candidate'];before=row['actual245_preimage']
    assert rel not in seen and rel.startswith('src/') and rel.endswith('.java');seen.add(rel)
    assert after['path'].startswith('/home/qq/') and after['bytes']>0 and re.fullmatch('[0-9a-f]{64}',after['sha256'])
    if rel in patches:
        assert patches[rel]['sha256']==before['sha256'],rel
        original=patches[rel]['before_sha256']
    else:original=before['sha256']
    assert original is not None,'New production source requires a separately reviewed membership change'
    patches[rel]=dict(bytes=after['bytes'],sha256=after['sha256'],before_sha256=original)
    sources[rel]=after['path']
required={'src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java',
    'src/org/trillionnium/hepta/local/GeneralAppSession.java',
    'src/org/trillionnium/hepta/local/GeneralAppObservation.java'}
assert required<=seen
manifest=dict(schema='hepta246.background-command-candidate.v1',version_code=246,base_version_code=240,
    patches=patches,default_model_changed=False,native_runtime_changed_from245=False,
    production_business_tested=False,explicit_named_target_resolution=True,
    missing_ax_nodes_discard_complete_graph=True,accepted_actions_replayed=False,
    launch_request_budget_ms=9500,general_normal_cleanup_ms=5000,general_close_request_ms=7000,
    non_general_normal_cleanup_ms=3000,single_sample_ms=1500,
    launcher_alias_identity_support='src/org/trillionnium/hepta/background/ProfilePackages.java' in seen,
    original_model_tool_actions_required=True,
    purpose='Resolve explicitly named installed Apps on device, retain real local model tool decisions, and discard changing AX trees before any action.')
raw=(json.dumps(manifest,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode();(out/'CANDIDATE-MANIFEST.json').write_bytes(raw)
protected={}
def hold(m):
    key='FIXED_DIGEST_'+str(len(protected))+'_END';protected[key]=m.group(0);return key
new=re.sub(r'\b[0-9a-f]{64}\b',hold,old)
new=re.sub(r'(?<![0-9])245(?![0-9])','246',new)
for key,value in protected.items():new=new.replace(key,value)
families={p[4:-5] for p in patches if p.startswith('src/') and p.endswith('.java')}
families.update(['org/trillionnium/hepta/local/Mobi047DrainedRecoveryProof','org/trillionnium/hepta/local/Mobi047InferenceAdapter'])
replacements={'PATCHES':repr(patches),'ALLOWED_CHANGED_FAMILIES':repr(sorted(families)),
    'CANDIDATE_MANIFEST_BYTES':str(len(raw)),'CANDIDATE_MANIFEST_SHA256':repr(hashlib.sha256(raw).hexdigest())}
lines=new.splitlines()
for i,line in enumerate(lines):
    for name,value in replacements.items():
        if line.startswith(name+' = '):lines[i]=name+' = '+value
new='\n'.join(lines)+'\n'
start=new.index('def verify_selector_inline_consumer(');end=new.index('def class_family(name):',start)
review='''def verify_session_routing_change(source,jar,report):
    """Session is a declared source change; protect its unchanged action lifecycle."""
    rel='src/org/trillionnium/hepta/local/GeneralAppSession.java'
    before=raw_file(BASE/'source'/rel).decode();after=raw_file(source/rel).decode()
    need(digest(before.encode())=='37dd4c2443f5335e0744221eaeeda9b5493186fa2d7cf60ed299b1efaee5aadc',
        'Original complete Session source required')
    need(rel in PATCHES and digest(after.encode())==PATCHES[rel]['sha256'],
        'Explicitly reviewed Session source required')
    begin='    static final class DispatchGate {'
    finish='    static final class Run extends Operation implements GeneralAppResource.Owner {'
    need(before.count(begin)==1 and after.count(begin)==1 and before.count(finish)==1 and after.count(finish)==1,
        'Original dispatch and operation boundaries required')
    need(before.split(begin,1)[1].split(finish,1)[0]==after.split(begin,1)[1].split(finish,1)[0],
        'DispatchGate, DispatchClaim or Operation changed')
    suffix='        GeneralAppConfirmation awaitConfirmation('
    need(before.count(suffix)==1 and after.count(suffix)==1 and before.split(suffix,1)[1]==after.split(suffix,1)[1],
        'Observation, model action, confirmation, cleanup or terminal lifecycle changed')
    report['session_routing_source_change_reviewed']=True
    report['session_action_lifecycle_source_unchanged']=True
    report['selector_inlined_system_only']=False

'''
new=new[:start]+review+new[end:]
assert new.count('    verify_selector_inline_consumer(source,jar,report)')==1
new=new.replace('    verify_selector_inline_consumer(source,jar,report)','    verify_session_routing_change(source,jar,report)')
anchor='selector_prompt_semantic_projection=True, root_stale_owner_distinguished=True,'
assert new.count(anchor)==1
new=new.replace(anchor,anchor+' explicit_named_target_resolution=True, missing_ax_nodes_stale=True,')
updated=constants(ast.parse(new))
for name in ('PINS','NATIVE_PINS','DEPENDENCIES_SHA'):assert updated[name]==prior[name],name+' changed unexpectedly'
(out/'build246.py').write_text(new);(out/'HOST-SOURCES.json').write_text(json.dumps(sources,indent=2)+'\n')
print(json.dumps(dict(patches=len(patches),candidate_java_sources=len(seen),builder_bytes=len(new.encode()),
    builder_sha256=hashlib.sha256(new.encode()).hexdigest(),manifest_bytes=len(raw),manifest_sha256=hashlib.sha256(raw).hexdigest())))
