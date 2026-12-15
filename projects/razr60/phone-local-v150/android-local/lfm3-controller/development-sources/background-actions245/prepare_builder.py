from pathlib import Path
import ast, hashlib, json, re

root=Path(__file__).resolve().parents[1]
out=Path(__file__).resolve().parent
old=(root/'integration244/build244.py').read_text()
tree=ast.parse(old)
def constants(parsed):
    return {n.targets[0].id:ast.literal_eval(n.value) for n in parsed.body
        if isinstance(n,ast.Assign) and isinstance(n.targets[0],ast.Name)
        and n.targets[0].id in ('PINS','NATIVE_PINS','DEPENDENCIES_SHA','PATCHES')}
prior=constants(tree)
patches=prior['PATCHES']
sources={p:'/home/qq/hepta-2817368e-integrated244-r2/build-r1/source/'+p for p in patches}
plan=json.loads((out/'SOURCE-PLAN.json').read_text())
assert len(plan)==6
for row in plan:
    rel=row['relative'];after=row['candidate'];before=row['actual244_preimage']
    if rel in patches:
        assert patches[rel]['sha256']==before['sha256']
        base_before=patches[rel]['before_sha256']
    else:
        base_before=before['sha256']
    patches[rel]=dict(bytes=after['bytes'],sha256=after['sha256'],before_sha256=base_before)
    sources[rel]=after['path']
manifest=dict(schema='hepta245.background-actions-candidate.v1',version_code=245,base_version_code=240,
    patches=patches,default_model_changed=False,native_runtime_changed_from244=False,
    production_business_tested=False,launch_request_budget_ms=9500,
    general_normal_cleanup_ms=5000,general_close_request_ms=7000,
    non_general_normal_cleanup_ms=3000,initial_cleanup_read_ms=1400,single_sample_ms=1500,
    selector_prompt_semantic_projection=True,root_stale_and_owner_failures_distinguished=True,
    session_round_limit_and_task_lease_unchanged=True,accepted_actions_replayed=False,
    purpose='Address the real244 false unavailable selection, distinguish detached AX roots, and provide an upfront General App close interval for complete display retirement.')
raw=(json.dumps(manifest,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
(out/'CANDIDATE-MANIFEST.json').write_bytes(raw)
protected={}
def hold(m):
    key='FIXED_DIGEST_'+str(len(protected))+'_END';protected[key]=m.group(0);return key
new=re.sub(r'\b[0-9a-f]{64}\b',hold,old)
new=re.sub(r'(?<![0-9])244(?![0-9])','245',new)
for key,value in protected.items():new=new.replace(key,value)
families={p[4:-5] for p in patches if p.startswith('src/') and p.endswith('.java')}
families.update(['org/trillionnium/hepta/local/Mobi047DrainedRecoveryProof','org/trillionnium/hepta/local/Mobi047InferenceAdapter',
    'org/trillionnium/hepta/local/GeneralAppSession'])
replacements={'PATCHES':repr(patches),'ALLOWED_CHANGED_FAMILIES':repr(sorted(families)),
    'CANDIDATE_MANIFEST_BYTES':str(len(raw)),
    'CANDIDATE_MANIFEST_SHA256':repr(hashlib.sha256(raw).hexdigest())}
lines=new.splitlines()
for i,line in enumerate(lines):
    for name,value in replacements.items():
        if line.startswith(name+' = '):lines[i]=name+' = '+value
new='\n'.join(lines)+'\n'
inline_check='''def verify_selector_inline_consumer(source,jar,report):
    """The unchanged session source may change only its inlined selector SYSTEM."""
    import struct
    rel='src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java'
    texts=[]
    for path in (BASE/'source'/rel,source/rel):
        code=raw_file(path).decode();marker='static final String SYSTEM='
        need(code.count(marker)==1,'Exactly one SYSTEM declaration required')
        expression=code.split(marker,1)[1].split(';',1)[0]
        parts=expression.split(chr(34))
        need(len(parts)>=3 and len(parts)%2==1 and not parts[0].strip() and not parts[-1].strip()
             and all(part.strip()=='+' for part in parts[2:-1:2]),'Only concatenated SYSTEM string literals required')
        value=''.join(parts[1::2])
        need(chr(92) not in value,'Escaped selector SYSTEM literal requires review')
        need(all(0<ord(ch)<65536 for ch in value),'Modified UTF-8 literal outside reviewed BMP domain')
        texts.append(value.encode('utf-8'))
    name='org/trillionnium/hepta/local/GeneralAppSession$Run.class'
    with zipfile.ZipFile(BASE/'compiled-app.jar') as z:old=z.read(name)
    with zipfile.ZipFile(jar) as z:actual=z.read(name)
    need(old[:4]==bytes.fromhex('cafebabe'),'Class header differs')
    count=struct.unpack('>H',old[8:10])[0];at=10;index=1;replacements=[]
    while index<count:
        begin=at;tag=old[at];at+=1
        if tag==1:
            size=struct.unpack('>H',old[at:at+2])[0];at+=2
            if old[at:at+size]==texts[0]:replacements.append((begin,at+size))
            at+=size
        elif tag in (3,4,9,10,11,12,17,18):at+=4
        elif tag in (5,6):at+=8;index+=1
        elif tag in (7,8,16,19,20):at+=2
        elif tag==15:at+=3
        else:raise RuntimeError('Unknown constant pool tag')
        index+=1
    need(len(replacements)==1,'Exactly one original inlined SYSTEM constant required')
    begin,end=replacements[0]
    expected=old[:begin]+bytes([1])+struct.pack('>H',len(texts[1]))+texts[1]+old[end:]
    need(actual==expected,'Session consumer changed beyond the exact selector SYSTEM literal')
    report['selector_inlined_system_only']=True

'''
new=new.replace('def class_family(name):',inline_check+'def class_family(name):')
new=new.replace("    allowed_families = set(ALLOWED_CHANGED_FAMILIES)\n", "    allowed_families = set(ALLOWED_CHANGED_FAMILIES)\n    verify_selector_inline_consumer(source,jar,report)\n")
new=new.replace('exceptional_general_profile_cleanup_ms=5000, dependency_dex_unchanged=True,',
    'exceptional_general_profile_cleanup_ms=5000, general_normal_cleanup_ms=5000, general_close_request_ms=7000, selector_prompt_semantic_projection=True, root_stale_owner_distinguished=True, dependency_dex_unchanged=True,')
assert 'general_close_request_ms=7000' in new
updated=constants(ast.parse(new))
for name in ('PINS','NATIVE_PINS','DEPENDENCIES_SHA'):
    assert updated[name]==prior[name],name+' changed unexpectedly'
(out/'build245.py').write_text(new)
(out/'HOST-SOURCES.json').write_text(json.dumps(sources,indent=2)+'\n')
print(json.dumps(dict(patch_count=len(patches),builder_bytes=len(new.encode()),
    builder_sha256=hashlib.sha256(new.encode()).hexdigest(),manifest_bytes=len(raw),
    manifest_sha256=hashlib.sha256(raw).hexdigest())))
