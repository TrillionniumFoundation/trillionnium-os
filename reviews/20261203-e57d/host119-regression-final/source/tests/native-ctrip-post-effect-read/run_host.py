#!/usr/bin/env python3
"""Execute current Ctrip FORM observer plus one-use post-effect read recovery.
Android graph/window/pixel/clock and the Session IO carrier are explicit ports.
No Phone, ADB, lock, inference or business success is performed or claimed.
"""
import argparse,hashlib,importlib.util,json,os,stat,subprocess,sys,traceback
from pathlib import Path
sys.dont_write_bytecode=True
PKG=Path('src/org/trillionnium/hepta/local')
TEST=Path('tests/native-ctrip-post-effect-read')
BASE_SHA='2ce7bd71ea9705a511a92ae317d30159232067208353dfdc3d66360bacc8c2aa'
CURRENT_SHA='fd46803a01f41f0709fc0e3a87fa8314542a2388b3e783985259e6fecd9dea6e'
COMBINED_SHA='e282efddcbfe891843ef602d1d4525349e9b0fd0af19a223a4033bb7977cdecc'
QUALIFIER_SHA='5f20af26dbfb70111f8faf4b2cba0141f2227515c3d0b0e1fff21e709caadc0f'
QUALIFIER_DATA_SHA='b1b183d0ce65e9bf4a59141f03758ff3b7cd6867d1c7b9546bcc47b95364bf60'
JSON_SHA='3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'
def sha(v):return hashlib.sha256(v).hexdigest()
def need(v,why):
    if not v:raise RuntimeError(why)
def module(p,name):
    s=importlib.util.spec_from_file_location(name,p);m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def meta(p):
    raw=p.read_bytes();return {'path':str(p),'bytes':len(raw),'sha256':sha(raw)}
def save(p,v):
    with p.open('x',encoding='utf-8') as f:f.write(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def whole(source):
    # Same fixed H metadata as the complete canonical source collector.
    # No unknown name, nonempty file, symlink or extra hard link is ignored.
    metadata_names = (
        'src/org/trillionnium/hepta/local/.hepta-lock-223abbfe13830a26ac23a8d4',
        'src/org/trillionnium/hepta/local/.hepta-lock-3b5468af75a45f05cd24981f',
        'tests/gemma4-visual/.hepta-lock-0c1f19436c557ac702c65992',
        'tests/gemma4-visual/.hepta-lock-13b0855c790838d1b322211d',
        'tests/gemma4-visual/.hepta-lock-165c3682e448cb9e5c7e43a0',
        'tests/gemma4-visual/.hepta-lock-8630fa11cb1cabc5272ef7a8',
        'tests/gemma4-visual/.hepta-lock-8de983dfbebf3a114a6cb586',
        'tests/gemma4-visual/.hepta-lock-b3c0f7bced7d7e0697723f09',
        'tests/gemma4-visual/.hepta-lock-b7760469d929f980718d9a85',
        'tests/gemma4-visual/.hepta-lock-c6fc2108389d07c0d6ad423e',
        'tests/gemma4-visual/.hepta-lock-db07d2b30069d7f23b93aee9',
        'tests/gemma4-visual/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/gemma4-visual/.hepta-lock-f1a6f8be902d2bdd264fa6f6',
        'tests/gemma4-visual/fixtures/.hepta-lock-265388cb1abf3db88dc5a7a2',
        'tests/local-model-settings-visual/.hepta-lock-8036fceda34c889aaa440983',
        'tests/mobi047-bundle-import/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tools/.hepta-lock-da93cbfa252e7dc0376d126f',
        'tests/main-ui-permission/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/notes-task-info-reader/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/observation-diagnostics/.hepta-lock-eb31098b6fc0784eec02e9e0',
        'tests/profile-permission-initialization/.hepta-lock-eb31098b6fc0784eec02e9e0',
    )
    excluded=set()
    for relative in metadata_names:
        p=source/relative
        if p.exists() or p.is_symlink():
            state=p.lstat()
            need(stat.S_ISREG(state.st_mode) and stat.S_IMODE(state.st_mode)==0o600
                 and state.st_nlink==1 and p.read_bytes()==b'','fixed H source metadata differs')
            excluded.add(p)
    return [meta(p) for base in ('src','tests','tools') for p in sorted((source/base).rglob('*'))
            if p.is_file() and '__pycache__' not in p.parts and p.suffix!='.pyc' and p not in excluded]
def typed095_cases_extension(source,text,h):
    """Only two exact host scenarios; the complete original carrier is reversible."""
    path=source/TEST/'FormGap095Cases.fragment';fragment=path.read_bytes()
    need(len(fragment)==4214 and sha(fragment)=='347ef066691cdf776f597e97e0f771b50e5bbd384da017d1763a890c55c40ced',
         'exact reviewed two typed FORM gap scenarios')
    fragment=fragment.decode()
    fresh=h.body(text,'        FormRetryOutput fresh(PostEffectObservationRetryProof proof,String change)throws Exception{')
    clone=fresh.replace('FormRetryOutput fresh(','FormRetryOutput freshTypedGap095(',1)
    queued='            f.main.drain();'
    need(clone.count(queued)==1,'one original queued activation boundary')
    event='            f.noteObservationEvent(15,96,NativeAppGoal.CTRIP_PACKAGE,true,4096);\n'
    clone=clone.replace(queued,event+queued,1)
    need(clone.replace(event+queued,queued,1).replace('FormRetryOutput freshTypedGap095(','FormRetryOutput fresh(',1)==fresh,
         'whole cloned fresh carrier differs only by typed event at queued boundary')
    marker='    public static void main(String[] args)throws Exception{'
    need(text.count(fresh)==1 and text.count(marker)==1 and fragment not in text and clone not in text,
         'one original complete carrier and main')
    extended=text.replace(fresh,fresh+'\n'+clone,1).replace(marker,fragment+'\n'+marker,1)
    need(extended.replace(fragment+'\n'+marker,marker,1).replace(fresh+'\n'+clone,fresh,1)==text,
         'complete current primary host roundtrip')
    return extended,dict(schema='hepta.ctrip095.typed-form-test-extension.v1',fragment=meta(path),
        parent=dict(bytes=len(text.encode()),sha256=sha(text.encode())),
        extended=dict(bytes=len(extended.encode()),sha256=sha(extended.encode())),
        original_fresh=dict(bytes=len(fresh.encode()),sha256=sha(fresh.encode())),
        cloned_fresh=dict(bytes=len(clone.encode()),sha256=sha(clone.encode())),
        original_fixture_roundtrip_equal=True,only_extra_input_is_known_owned_content_after_enqueue=True,
        cases=2,assertions=52,phone_operations=0,model_executed=False,business_completion_verified=False)
def typed095_cases_predecessor(source,text,h):
    path=source/TEST/'FormGap095Cases.fragment';fragment=path.read_bytes()
    need(len(fragment)==4214 and sha(fragment)=='347ef066691cdf776f597e97e0f771b50e5bbd384da017d1763a890c55c40ced','exact typed case original')
    fragment=fragment.decode();marker='    public static void main(String[] args)throws Exception{'
    fresh=h.body(text,'        FormRetryOutput fresh(PostEffectObservationRetryProof proof,String change)throws Exception{')
    clone=h.body(text,'        FormRetryOutput freshTypedGap095(PostEffectObservationRetryProof proof,String change)throws Exception{')
    need(text.count(fragment+'\n'+marker)==1 and text.count(fresh+'\n'+clone)==1,'complete typed extension only')
    prior=text.replace(fragment+'\n'+marker,marker,1).replace(fresh+'\n'+clone,fresh,1)
    restored,proof=typed095_cases_extension(source,prior,h)
    need(restored==text,'whole typed extension inverse and forward')
    return prior,proof

def counterfactual115_historical_source_projection(source,service,text,h):
    """Only the old counterfactual sees an exact114 fixture proof copy.
    The primary current fixture is already separately compiled and executed.
    Every included source context and full added compiler dependency roundtrips.
    """
    relative=str(PKG/'HeptaAccessibilityService.java')
    # Only this historical counterfactual receives the whole119->118 copy.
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
    previous,proof=h.source115_predecessor(service.encode(),relative)
    if proof is None:return service,text,None
    qualified=h.source115_qualification()
    rows=[row for row in qualified['_CURRENT115']if row['path']==relative]
    need(len(rows)==1 and rows[0]['candidate']==dict(bytes=len(service.encode()),sha256=sha(service.encode()))
         and rows[0]['original']==dict(bytes=len(previous),sha256=sha(previous)),
         'complete actual115/114 Service pair before historical-only fixture projection')
    edits=rows[0]['splices'];need(len(edits)==13,'exact thirteen reviewed115 Service splices')
    fingerprint_anchor='    private static String postEffectChildWindowFingerprint('
    fingerprint=h.body(service,fingerprint_anchor)
    need(text.count(fingerprint_anchor)==1 and text.count(fingerprint)==1
         and h._SOURCE115_WINDOW_FINGERPRINT_PORT not in text,
         'primary FORM fixture retains exactly its full actual fingerprint member')
    work=text;operations=[];included=[];excluded=[]
    def replace_exact(before,after,count,label):
        nonlocal work
        need(before and work.count(before)==count,'exact complete historical115 context: '+label)
        for unused in range(count):
            offset=work.index(before);work=work[:offset]+after+work[offset+len(before):]
            operations.append((offset,before,after))
    ordinary={0:1,1:1,2:1,3:1,5:1,8:1,9:1,10:1,11:1,12:2}
    for ordinal in reversed(range(13)):
        edit=edits[ordinal]
        row=dict(ordinal=ordinal,actual115=dict(bytes=len(edit['after'].encode()),sha256=sha(edit['after'].encode())),
                 previous114=dict(bytes=len(edit['before'].encode()),sha256=sha(edit['before'].encode())),
                 whole_source_occurrences=edit['count'])
        if ordinal in ordinary:
            count=ordinary[ordinal];need(edit['count']==(3 if ordinal==12 else 1),'exact original source occurrence count')
            replace_exact(edit['after'],edit['before'],count,str(ordinal))
            row['generated_occurrences']=count;included.append(row)
        elif ordinal==4:
            need(edit['count']==1 and edit['after'].count('HeptaAccessibilityService')==2,'only two actual enclosing-type names')
            compiled=edit['after'].replace('HeptaAccessibilityService','ObserverPipelineHost')
            need(compiled.replace('ObserverPipelineHost','HeptaAccessibilityService')==edit['after'],'whole private-type alpha inverse')
            replace_exact(compiled,edit['before'],1,'complete alpha-renamed private type with original context')
            row.update(generated_occurrences=1,enclosing_type_alpha_renames=2,complete_generated_context=dict(bytes=len(compiled.encode()),sha256=sha(compiled.encode())))
            included.append(row)
        elif ordinal==6:
            need(work.count(edit['after'])==0 and work.count(edit['before'])==0,'full recheck source context is outside this legacy extraction range')
            anchor='    private InitialHomeChildWindowCheck recheckInitialHomeImageChild('
            method=h.body(service,anchor)
            need(edit['after'].count(method)==1 and anchor not in previous.decode(),'one complete new recheck in the exact source splice')
            replace_exact('\n'+method+'\n','',1,'complete appended actual recheck member')
            port=h._SOURCE115_HOME_SNAPSHOT_PORT
            replace_exact('\n'+port+'\n','',1,'complete appended always-refusing HOME census ABI')
            row.update(complete_method=dict(bytes=len(method.encode()),sha256=sha(method.encode())),
                       removed_refusing_port=dict(bytes=len(port.encode()),sha256=sha(port.encode())),full_context_absent=True)
            excluded.append(row)
        else:
            need(ordinal==7 and work.count(edit['after'])==0 and work.count(edit['before'])==1,
                 'only the moved HOME documentation is absent; original complete method remains')
            row.update(full_context_absent=True,original_method_anchor_retained=True);excluded.append(row)
    need(len(included)==11 and len(excluded)==2 and 'InitialHomeChildWindowCheck' not in work
         and 'recheckInitialHomeImageChild' not in work and 'initialHomeChild' not in work,
         'historical114 fixture excludes only complete new115 child dependencies')
    inverse=work
    for offset,before,after in reversed(operations):
        need(inverse[offset:offset+len(after)]==after,'exact recorded complete generated inverse position')
        inverse=inverse[:offset]+before+inverse[offset+len(after):]
    need(inverse==text,'entire original current primary fixture must roundtrip')
    need(work.count(fingerprint_anchor)==1 and work.count(fingerprint)==1,'existing actual post-effect fingerprint method unchanged')
    return previous.decode(),work,dict(schema='hepta.current115.to114.ctrip-historical-fixture.v1',
        source119_historical_fixture_prefix=prefix119_record,
        whole_source_qualification=proof,whole_source_inverse_and_roundtrip_verified=True,
        included_exact_reviewed_contexts=included,excluded_or_separately_projected_contexts=excluded,
        generated_before=dict(bytes=len(text.encode()),sha256=sha(text.encode())),
        generated_after=dict(bytes=len(work.encode()),sha256=sha(work.encode())),
        exact_generated_inverse_operations=len(operations),whole_generated_roundtrip_equal=True,
        primary_current_compilation_unchanged=True,original_primary_cases_and_assertions_unchanged=True,
        original_counterfactual_cases_and_assertions_unchanged=True,historical_fixture_only=True,
        actual_posteffect_fingerprint_member_unchanged=True,phone_operations=0)

def counterfactual104_historical_source_projection(source,service,text,h):
    """Restore only the reviewed historical fixture branch to the100 carrier.
    The already compiled and executed primary106 cases retain actual104 code.
    """
    service,text,prefix115=counterfactual115_historical_source_projection(source,service,text,h)
    path=source/'tests/source108-qualification/source104_bridge.py';raw=path.read_bytes()
    need((len(raw),sha(raw))==(1851,'b634d4a5051c8482354109903b91a318e114c7a04281be3dc1a22451fc8d06c7'),
         'complete reviewed104 qualifier required before historical projection')
    q=module(path,'ctrip_historical104_qualification');relative=str(PKG/'HeptaAccessibilityService.java')
    previous,proof=q.predecessor(service.encode(),relative)
    need((len(previous),sha(previous))==(1021382,'f5a9c39e9b1f94388c2fd602afedf0f96c7ce0ac4dde11909d64278a73094d87'),
         'entire reviewed103 Service must equal original100 Service for this historical branch')
    spec=q.data()['files'][relative];edits=spec['splices']
    need(len(edits)==9,'exact nine reviewed104 Service changes')
    work=text;operations=[];included=[];excluded=[]
    for ordinal in reversed(range(len(edits))):
        edit=edits[ordinal];before=edit['before'];after=edit['after']
        row=dict(ordinal=ordinal,current104=dict(bytes=len(after.encode()),sha256=sha(after.encode())),
                 previous100=dict(bytes=len(before.encode()),sha256=sha(before.encode())))
        if ordinal in (7,8):
            need(work.count(after)==0 and work.count(before)==0,
                 'the two excluded initial-HOME-only contexts must remain absent from this fixture')
            excluded.append(row)
        else:
            need(work.count(after)==1 and work.count(before)==0,
                 'one exact included104 historical fixture context')
            work=work.replace(after,before,1);operations.append((after,before));included.append(row)
    anchor='    private boolean initialXiaomiHomeTermDiscard(ObservationRequest request,ObservationProduct product,\n            StaleObservation failure,ObservationEventWatermark start){'
    helper=h.body(service,anchor)
    need(service.count(helper)==1 and edits[7]['after'].count(helper)==1
         and helper not in edits[7]['before'] and anchor not in previous.decode(),
         'complete current104-only helper is within the exact reviewed added HOME context')
    need(work.count(helper)==1 and work.count('initialXiaomiHomeTermDiscard(')==1,
         'historical seven-context inverse leaves only one uncalled current104 helper declaration')
    helper_at=work.index(helper)
    work=work[:helper_at]+work[helper_at+len(helper):]
    need('initialXiaomiHomeTermDiscard('not in work and 'initialHomeIdentityRejected'not in work,
         'historical100 fixture has neither the new helper nor its new request field')
    inverse=work[:helper_at]+helper+work[helper_at:]
    for after,before in reversed(operations):
        need(inverse.count(before)==1,'unique whole historical104 fixture inverse')
        inverse=inverse.replace(before,after,1)
    need(inverse==text and len(included)==7 and len(excluded)==2,
         'complete primary104 fixture must roundtrip before original historical counterfactual')
    return previous.decode(),work,dict(schema='hepta.current104.to100.ctrip-historical-fixture.v1',
        qualifier=meta(path),whole_source_qualification=proof,whole_source_inverse_and_roundtrip_verified=True,
        source115_historical_fixture_prefix=prefix115,
        included_exact_reviewed_contexts=included,excluded_initial_HOME_contexts=excluded,
        removed_uncalled_current104_helper=dict(anchor=anchor,bytes=len(helper.encode()),sha256=sha(helper.encode()),
            offset_after_seven_context_inverse=helper_at,complete_actual_member=True,absent_from_full_historical100=True,
            declaration_only_after_inverse=True,whole_offset_reinsertion_equal=True),
        primary_current104_compilation_unchanged=True,original106_primary_cases_and_assertions_unchanged=True,
        original_counterfactual_cases_and_assertions_unchanged=True,historical_fixture_only=True,
        generated_before=dict(bytes=len(text.encode()),sha256=sha(text.encode())),
        generated_after=dict(bytes=len(work.encode()),sha256=sha(work.encode())),
        whole_generated_roundtrip_equal=True,phone_operations=0)

def counterfactual100_handoff_member_projection(source,service,previous,text,h):
    """Only the historical counterfactual reverts these four complete members.
    Current primary compilation and all106 original/current cases remain actual100.
    """
    need(dict(bytes=len(service.encode()),sha256=sha(service.encode()))==dict(
        bytes=1021382,sha256='f5a9c39e9b1f94388c2fd602afedf0f96c7ce0ac4dde11909d64278a73094d87'),
        'complete reviewed100 Service required for historical-only projection')
    checked,proof=h.source096_service_predecessor(service)
    need(checked==previous and dict(bytes=len(previous.encode()),sha256=sha(previous.encode()))==dict(
        bytes=1010674,sha256='d8fb2470861409a049d98f58663d119f3a70c190f5ce37cb61689a0d5ba04ee2'),
        'entire current100 through095 qualification before member projection')
    path=source/TEST/'current095-counterfactual-members.json';raw=path.read_bytes()
    need((len(raw),sha(raw))==(11368,'8466f107ed5b22844b9ed4ac2b8f06ebc76c87580a1502887998c771d915e0b8'),
        'unchanged complete18-member historical counterfactual declaration')
    declared=json.loads(raw)['members'];need(len(declared)==18,'all original18 handoff members')
    reviewed=json.loads("[{\"anchor\":\"    private static final class ObservationRequest {\",\"current\":{\"bytes\":15499,\"sha256\":\"69ab53232455307b1a03fce32d6a1ca084f8f8d54946902214ca1e814a504952\"},\"previous\":{\"bytes\":15417,\"sha256\":\"2e8ebaeaa9978fc6d7e1c1f3daf7f949409feabf095b83ba04f64aa2b323ce3f\"}},{\"anchor\":\"    private boolean ctripFormSamplingOwner(ObservationRequest request,long now){\",\"current\":{\"bytes\":2058,\"sha256\":\"3851a27235a7d8bb5af1f89eedcb16e85a107f10ffccd2456876166e6e329174\"},\"previous\":{\"bytes\":1699,\"sha256\":\"5c2a1bfd95ee02c2ebd05bd1d442539e617f5d9abd7928b4b01d158514a9dc66\"}},{\"anchor\":\"    private CtripFormSampleRead readCtripFormSample(ObservationRequest request,Graph graph,CtripFormSample before,\\n            ObservationEventWatermark readStart,ObservationEventWatermark completed,long completedAt,long epoch){\",\"current\":{\"bytes\":4340,\"sha256\":\"8d26ea9b7dc07dc314e0a772708e74a57a133a1b761a824432c7eb47313eb447\"},\"previous\":{\"bytes\":3841,\"sha256\":\"61c04dcba803b9a4a3f7ecb6d400c6927221c23e84f8d88458299fbfb0c3d1cb\"}},{\"anchor\":\"    private void processScreenshot(final ObservationRequest request,final CaptureIdentity identity,final ScreenshotResult result){\",\"current\":{\"bytes\":23627,\"sha256\":\"d50e9f91b1ad9f97bed78c576231b50a840254fa855ea724fb15e40e8896551b\"},\"previous\":{\"bytes\":22847,\"sha256\":\"99aeb7df9e2a487f8495c4678501da82373f9c7094542a76e875154fdd69873a\"}}]")
    changed=[row['anchor']for row in declared if h.body(service,row['anchor'])!=h.body(previous,row['anchor'])]
    need(changed==[row['anchor']for row in reviewed],'only four reviewed complete member changes')
    work=text;operations=[]
    for row in reviewed:
        anchor=row['anchor'];actual=h.body(service,anchor);old=h.body(previous,anchor)
        need(dict(bytes=len(actual.encode()),sha256=sha(actual.encode()))==row['current']
             and dict(bytes=len(old.encode()),sha256=sha(old.encode()))==row['previous'],
             'complete reviewed current and095 historical member')
        need(work.count(actual)==1 and work.count(old)==0,'one actual complete compiled member')
        work=work.replace(actual,old,1);operations.append((actual,old))
    inverse=work
    for actual,old in reversed(operations):
        need(inverse.count(old)==1,'unique full historical member inverse');inverse=inverse.replace(old,actual,1)
    need(inverse==text,'entire actual primary fixture restored after historical projection')
    return work,dict(schema='hepta.current100.ctrip095.historical-member-projection.v1',
        whole_source_qualification=proof,member_manifest=meta(path),members=reviewed,
        unchanged_original095_members=14,only_historical_counterfactual_changed=True,
        primary_current_compilation_unchanged=True,original_case_assertions_unchanged=True,
        whole_generated_roundtrip_equal=True,generated_before=dict(bytes=len(text.encode()),sha256=sha(text.encode())),
        generated_after=dict(bytes=len(work.encode()),sha256=sha(work.encode())),phone_operations=0)

def counterfactual095_handoff_predecessor(source,service,text,h):
    """Full actual095 qualification first; only historical counterfactual is projected."""
    path=source/'tests/source095-qualification/source095.py';raw=path.read_bytes()
    need((len(raw),sha(raw))==(6607, 'ffdf44b2ddba846f1a0622e9ed7086ecac67a8b7160160918bd58932fc71a00e'),'fixed complete095 qualifier')
    previous,proof=module(path,'ctrip_counterfactual095_qualification').predecessor(
        service.encode(),str(PKG/'HeptaAccessibilityService.java'))
    need((len(previous),sha(previous))==(1000101,'94c2664c8bc847aecb2831bec32f4b3c32b2f47cd454fd169b33d88d270dea74'),
         'complete actual094 predecessor')
    data_path=source/TEST/'current095-counterfactual-members.json';data_raw=data_path.read_bytes()
    need((len(data_raw),sha(data_raw))==(11368, '8466f107ed5b22844b9ed4ac2b8f06ebc76c87580a1502887998c771d915e0b8'),'fixed complete095 changed-member list')
    data=json.loads(data_raw);need(len(data['members'])==18 and sum(x['new_only'] for x in data['members'])==5,
                                 'exact thirteen changed and five new Service members')
    prior=previous.decode();counter=text;operations=[];members=[]
    for row in data['members']:
        anchor=row['anchor'];actual=h.body(service,anchor)
        need(dict(bytes=len(actual.encode()),sha256=sha(actual.encode()))==row['current'],
             'complete actual095 member '+anchor)
        if row['new_only']:
            need(anchor not in prior and row['previous']is None,'new-only member absent from actual094')
            old=''
        else:
            old=h.body(prior,anchor)
            need(dict(bytes=len(old.encode()),sha256=sha(old.encode()))==row['previous'] and old!=actual,
                 'complete actual094 changed member '+anchor)
        need(counter.count(actual)==1,'one complete actual095 compiled member '+anchor)
        at=counter.index(actual);counter=counter[:at]+old+counter[at+len(actual):];operations.append((at,actual,old))
        members.append(row)
    inverse=counter
    for at,actual,old in reversed(operations):
        need(inverse[at:at+len(old)]==old,'exact member inverse coordinates')
        inverse=inverse[:at]+actual+inverse[at+len(old):]
    need(inverse==text,'whole generated primary text restored after counterfactual inversion')
    return prior,counter,dict(schema='hepta.ctrip095.counterfactual094-handoff.v1',
        qualifier=meta(path),member_manifest=meta(data_path),whole_current_source=proof['current'],
        whole_predecessor_source=proof['previous'],whole_source_inverse_and_roundtrip_verified=True,
        members=members,primary095_compile_unchanged=True,historical_members_used_only_for_counterfactual=True,
        generated_text_roundtrip_equal=True,phone_operations=0)

def counterfactual094_capture_predecessor(source,service,text,h):
    """Restore only the complete reviewed capture members for the old counterfactual.
    The primary compile and its original/current cases remain actual094.
    """
    path=source/'tests/source094-qualification/source094.py';raw=path.read_bytes()
    need(len(raw)==6867 and sha(raw)=='8cca30cd10001a7fd8fe0d43549e67e539ec9ac812b5dc130ce607417484ef2a',
         'fixed complete094 qualification for historical capture counterfactual')
    q=module(path,'ctrip_counterfactual094_qualification')
    previous,proof=q.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))
    need(len(previous)==981138 and sha(previous)=='3c901618d0e7f82263af2ea6896d25b5df1866a8036929b1b9d6781c2bfb748a',
         'whole actual093 Service required before original historical counterfactual')
    prior=previous.decode();counter=text;operations=[];members=[]
    anchors=[
        '    public interface ObservationCallback {',
        '    private static final class ObservationRequest {',
        '    private static final class ObservationProduct {',
        '    private String retireFailedObservation(',
        '    private void processScreenshot(',
        '    private boolean recheckPostEffectPublication(',
        '    private void acceptScreenshot(',
    ]
    added_anchors=[
        '    static final class FailedCaptureDiagnostic {',
        '    private static boolean failedCaptureEligible(',
        '    private static void retainFailedCaptureCensus(',
        '    private void offerFailedCaptureDiagnostic(',
        '    private void drainFailedCaptureDiagnostic(',
        '    private boolean postEffectCompleteContentRecheck(',
    ]
    for anchor in anchors+added_anchors:
        actual=h.body(service,anchor)
        if anchor in added_anchors:
            need(anchor not in prior,'added capture member absent from complete093: '+anchor)
            old=''
        else:
            old=h.body(prior,anchor)
            need(actual!=old,'changed complete capture member required: '+anchor)
        need(counter.count(actual)==1,'one complete actual094 counterfactual capture member: '+anchor)
        at=counter.index(actual);counter=counter[:at]+old+counter[at+len(actual):]
        operations.append((at,actual,old))
        members.append({'anchor':anchor,'actual':{'bytes':len(actual.encode()),'sha256':sha(actual.encode())},
                        'predecessor':{'bytes':len(old.encode()),'sha256':sha(old.encode())},
                        'added_only_in094':anchor in added_anchors})
    inverse=counter
    for at,actual,old in reversed(operations):
        need(inverse[at:at+len(old)]==old,'capture counterfactual inverse coordinates')
        inverse=inverse[:at]+actual+inverse[at+len(old):]
    need(inverse==text,'full actual094 generated primary text must roundtrip')
    return prior,counter,{'schema':'hepta.ctrip-counterfactual093-capture-members.v1',
        'qualifier':meta(path),'whole_current_source':proof['current'],'whole_predecessor_source':proof['previous'],
        'whole_source_inverse_and_roundtrip_verified':True,'members':members,
        'primary094_compile_unchanged':True,'historical_members_used_only_for_counterfactual':True,
        'generated_text_roundtrip_equal':True,'phone_operations':0}

def counterfactual091_type_predecessor(source,service,text,h,form):
    """Only the historical Ctrip counterfactual uses predecessor Service members.
    The main compile and its original/current cases retain complete actual092.
    """
    path=source/'tests/source092-qualification/source092.py'
    raw=path.read_bytes()
    need(len(raw)==10306 and sha(raw)=='22507b01b1ae9369443f882e227652c54ad7a0b129a827a52595ecfa42d0b1ab',
         'fixed complete092 qualification for historical counterfactual')
    q=module(path,'ctrip_counterfactual092_qualification')
    previous,proof=q.predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))
    need(len(previous)==971102 and sha(previous)=='135b283399618fa3422b979026626caa6c44f6c2a2125565645962f54e50d1a5',
         'whole actual091 Service required before original Ctrip counterfactual')
    prior=previous.decode();counter=text;operations=[];members=[]
    import re
    signatures=re.findall(r'    private void acceptSample\([^{}]+\{',service)
    current_signature=[s for s in signatures if 'NativeAxSampleRead axRead' in s]
    need(len(current_signature)==1,'complete actual seven argument sample callback')
    anchors=[
        '    static final class PostEffectObservationRetryProof {',
        '    private static final class PostEffectSamplingRetry {',
        current_signature[0],
        '    private void failPostEffectObservationAfterReadDrain(final ObservationRequest request,String error,final PostEffectSamplingRetry sampling){',
    ]
    for anchor in anchors:
        actual=h.body(service,anchor);old=h.body(prior,anchor)
        need(actual!=old and counter.count(actual)==1,'one whole actual092 counterfactual member: '+anchor)
        at=counter.index(actual);counter=counter[:at]+old+counter[at+len(actual):]
        operations.append((at,actual,old))
        members.append({'anchor':anchor,'actual':{'bytes':len(actual.encode()),'sha256':sha(actual.encode())},
                        'predecessor':{'bytes':len(old.encode()),'sha256':sha(old.encode())}})
    added_anchor='    private PostEffectSamplingRetry productTypeSamplingCandidate('
    need(added_anchor not in prior,'TYPE helper absent from verified091 Service')
    added=h.body(service,added_anchor)
    need(counter.count(added)==1,'one actual added TYPE-only helper in counterfactual')
    at=counter.index(added);counter=counter[:at]+counter[at+len(added):];operations.append((at,added,''))
    inverse=counter
    for at,actual,old in reversed(operations):
        need(inverse[at:at+len(old)]==old,'counterfactual inverse coordinates')
        inverse=inverse[:at]+actual+inverse[at+len(old):]
    need(inverse==text and 'productTypeSampling' not in counter,
         'full primary092 compiled text reversible without TYPE state in historical branch')
    return counter,{'schema':'hepta.ctrip-counterfactual091-service-members.v1',
        'qualifier':meta(path),'whole_current_source':proof['current'],'whole_predecessor_source':proof['previous'],
        'whole_source_inverse_and_roundtrip_verified':True,'members':members,
        'removed_added_TYPE_helper':{'bytes':len(added.encode()),'sha256':sha(added.encode())},
        'primary092_compile_unchanged':True,'historical_members_used_only_for_counterfactual':True,
        'counterfactual_service_members_restored_to091':True,'generated_text_roundtrip_equal':True,
        'original_eleven_Ctrip_counterfactual_changes_applied_afterwards':True,'phone_operations':0}

def main():
    ap=argparse.ArgumentParser()
    for n in ('source','output','java-home','json-jar'):ap.add_argument('--'+n,type=Path,required=True)
    a=ap.parse_args();source=a.source.resolve();out=a.output.absolute();jdk=a.java_home.resolve();jar=a.json_jar.resolve()
    need(source.is_dir() and not out.exists() and source not in out.parents,'new output outside source')
    out.mkdir(parents=True,mode=0o700)
    tools=[jdk/'bin/java',jdk/'bin/javac',jdk/'lib/modules',jdk/'lib/ct.sym',jar]
    need(all(p.is_file() for p in tools),'complete JDK toolchain')
    need(jar.stat().st_size==78332 and sha(jar.read_bytes())==JSON_SHA,'original pinned JSON')
    before=whole(source);tools_before=[meta(p) for p in tools]
    report={'schema':'hepta.ctrip-post-effect-read-host.v1','all_pass':False,'stages':[],'source':str(source),
            'source_inputs':before,'tools_before':tools_before,'phone_operations':0,'android_execution':False,
            'model_executed':False,'business_completion_verified':False,'deadline_extended':False,'action_replayed':False}
    try:
        form=module(source/'tests/native-ctrip-form-observation/run_observer_host.py','current_form_observer')
        h=form.module(source/'tests/observation-diagnostics/run_host.py','form_read_helpers')
        changes=json.loads((source/TEST/'source-splices.json').read_text())
        service=(source/PKG/'HeptaAccessibilityService.java').read_text()
        app_qualifier_path=source/'tests/source087-qualification/bootstrap_app_sources.py'
        app_qualifier_data=app_qualifier_path.with_name('bootstrap-app-splices.json')
        need(sha(app_qualifier_path.read_bytes())=='92676b0ede6b1bc554ad2ad8dae54e3b17bc67bb89651c3b3094a0736536556c'
             and sha(app_qualifier_data.read_bytes())=='2bd4b2d9f6c3cbca59bc8908189c81e48e755439ac2c3d7e81385ea1974eb437',
             'complete fixed bootstrap-App inverse')
        app_qualifier=module(app_qualifier_path,'bootstrap_app087_qualification')
        service114,source115_service_proof=h.source115_predecessor(service.encode(),str(PKG/'HeptaAccessibilityService.java'))
        need(source115_service_proof is not None,'exact current115 Service prefix before unchanged legacy proofs')
        report['source115_service_proof']=source115_service_proof
        observation086=app_qualifier.predecessor(service114,str(PKG/'HeptaAccessibilityService.java'))
        need(sha(observation086)==COMBINED_SHA,'exact complete combined086 observation predecessor')
        qualifier_path=source/'tests/source086-observation-qualification/predecessor.py'
        qualifier_data=qualifier_path.with_name('source-splices.json')
        need(sha(qualifier_path.read_bytes())==QUALIFIER_SHA and sha(qualifier_data.read_bytes())==QUALIFIER_DATA_SHA,
             'complete reviewed combined086 observation qualification')
        qualifier=module(qualifier_path,'combined086_observation_qualification')
        ctrip_component,component_proof=qualifier.predecessor(observation086,target='ctrip')
        d915_source,d915_proof=qualifier.predecessor(observation086,target='d915')
        need(sha(ctrip_component)==CURRENT_SHA and sha(d915_source)==BASE_SHA,'exact complete original components')
        def predecessor(value):
            need(value==service,'only complete current combined Service qualifies')
            value=ctrip_component.decode()
            need(sha(value.encode())==CURRENT_SHA,'exact new complete Ctrip component qualification')
            for c in reversed(changes):value=form.once(value,c['after'],c['before'])
            need(len(value.encode())==946567 and sha(value.encode())==BASE_SHA and value.encode()==d915_source,
                 'complete d915 predecessor equal through both reviewed inverse routes')
            return value
        prior=predecessor(service)
        # Shared086 qualifies its excluded HOME/AX blocks from the complete
        # actual combined source; the generated executable parts remain current.
        need(callable(getattr(h,'source086_observation_predecessor',None)),
             'shared current086 observation qualification required')
        # The original generator still extracts the current method bodies.
        gen=out/'generated';gen.mkdir();extraction=form.generate(source,gen,h)
        host=gen/'ObserverPipelineHost.java';old=host.read_text();text=old
        fragment=(source/TEST/'FormSealRetryCases.fragment').read_text()
        marker='    public static void main(String[] args)throws Exception{'
        text=form.once(text,marker,fragment+'\n'+marker)
        old_post='        synchronized boolean post(Runnable runnable){return postDelayed(runnable,0);}'
        new_post=('        volatile Runnable afterWorkerPost;\n'
                  '        boolean post(Runnable runnable){boolean posted=postDelayed(runnable,0);\n'
                  '            Runnable hook=afterWorkerPost;if(!isMain()&&hook!=null)hook.run();return posted;}')
        text=form.once(text,old_post,new_post)
        diag_port=h.body(text,'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(')
        diag=h.body(service,'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus(')
        text=form.once(text,diag_port,diag)
        graph_anchor='    static final class Graph {'
        graph_values=graph_anchor+'\n        int nativeActionText,nativeActionBytes; // Original graph value fields, synthetic IO only.'
        text=form.once(text,graph_anchor,graph_values)
        inverse=form.once(form.once(form.once(form.once(text,graph_values,graph_anchor),diag,diag_port),new_post,old_post),fragment+'\n'+marker,marker)
        need(inverse==old,'all original generated fixture source unchanged except explicit test IO hooks')
        anchors={
            'private_proof':'    static final class PostEffectObservationRetryProof {',
            'private_handoff':'    private static final class PostEffectSamplingRetry {',
            'candidate':'    private PostEffectSamplingRetry postEffectFormSealRetryCandidate(',
            'main_handoff':'    private PostEffectSamplingRetry postEffectFormSealRetryReady(',
            'screenshot_worker':'    private void processScreenshot(',
            'screenshot_accept':'    private void acceptScreenshot(',
            'original_drain':'    private void failPostEffectObservationAfterReadDrain(final ObservationRequest request,String error,final PostEffectSamplingRetry sampling){',
            'original_new_admission':'    private synchronized void admitPostEffectObservation(',
            'original_activation':'    private void activateObservationRequest(',
            'original_gap_events':'    private void notePostEffectSamplingEvent(int displayId){',
            'original_form_comparator_adapter':'    private Map<String,Object> nativeCtripFormPair(',
            'complete_census_diagnostic':'    private static ObservationDiagnostics.CensusStamp nativeDiagnosticCensus('}
        methods={}
        for name,anchor in anchors.items():
            body=h.body(service,anchor);need(text.count(body)==1,'one complete current production method: '+name)
            methods[name]={'bytes':len(body.encode()),'sha256':sha(body.encode())}
        text,typed095=typed095_cases_extension(source,text,h)
        host.write_text(text)
        caller=gen/'PostEffectFormReadHostTest.java'
        caller.write_text('package org.trillionnium.hepta.local;\npublic final class PostEffectFormReadHostTest {\n'
                          ' public static void main(String[] args)throws Exception{ObserverPipelineHost.runFormSealCases(args[0],args.length>1&&"counterfactual".equals(args[1]));}\n}\n')
        typed_caller=gen/'FormGap095HostTest.java'
        typed_caller.write_text('package org.trillionnium.hepta.local; public final class FormGap095HostTest { public static void main(String[] a)throws Exception{ObserverPipelineHost.runFormGap095Cases(a[0]);}}\n')
        report['typed095_source_extension']=typed095
        report['typed095_caller']=meta(typed_caller)
        extraction['posteffect_read086']={'whole_source_inverse_equal':True,'actual_methods':methods,
            'original_fixture_generated_inverse_equal':True,'actual_diagnostic_adapter_compiled':True,
            'fixture_android_io_synthetic':True,'session_carrier_is_explicit_io_boundary':True,
            'combined_observation_source':meta(source/PKG/'HeptaAccessibilityService.java'),
            'bootstrap_app_qualification':{
                'helper':meta(app_qualifier_path),'data':meta(app_qualifier_data),
                'current_source':meta(source/PKG/'HeptaAccessibilityService.java'),
                'actual086_predecessor':{'bytes':len(observation086),'sha256':sha(observation086)},
                'whole_inverse_and_roundtrip_equal':True,'historical_source_used_for_execution':False},
            'component_qualification':component_proof,'d915_qualification':d915_proof,
            'qualifier':meta(qualifier_path),'qualifier_data':meta(qualifier_data),
            'historical_inverse_used_for_current_execution':False}
        save(out/'EXTRACTION.json',extraction)
        classes=out/'classes';classes.mkdir()
        java=list(form.JAVA)
        for name in ('NativeOwnerDateClock.java',):
            if name not in java:java.append(name)
        compiled=[source/PKG/n for n in java]+[source/form.PROFILE/n for n in form.PROFILE_NAMES]
        compiled += [source/'tests/native-action-integration/NativeActionSnapshotCheckHostTest.java',
                     source/form.TEST/'FormPairHostTest.java',source/form.TEST/'ObserverIntegrationHostTest.java',host,caller,typed_caller]
        compiled += h.png_sources(source)
        clock=gen/'android/os/SystemClock.java';clock.parent.mkdir(parents=True)
        clock.write_text('package android.os; public final class SystemClock { private SystemClock(){throw new AssertionError("no Android clock authority");} public static long elapsedRealtime(){throw new AssertionError("owner clock capture unavailable in FORM fixture");} }\n')
        compiled.append(clock)
        report['compile_inputs_before']=[meta(p) for p in compiled]
        def run(label,argv):
            st=h.stage(label,list(map(str,argv)),out);report['stages'].append(st);need(st['exit_code']==0,'actual '+label+' failed')
        run('compile',[jdk/'bin/javac', '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',jar,'-d',classes,*compiled])
        cp=str(classes)+os.pathsep+str(jar);prop='-Dhepta.ctrip.form.fixture='+str(source/form.TEST/'form-region-nodes.json')
        run('original-form',[jdk/'bin/java', "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,'-cp',cp,'org.trillionnium.hepta.local.ObserverIntegrationHostTest',out/'ORIGINAL-CASES.json'])
        report['original_cases']=json.loads((out/'ORIGINAL-CASES.json').read_text())
        run('new-read',[jdk/'bin/java', "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,'-cp',cp,'org.trillionnium.hepta.local.PostEffectFormReadHostTest',out/'READ-CASES.json'])
        report['cases']=json.loads((out/'READ-CASES.json').read_text())
        run('typed-form-gap',[jdk/'bin/java', "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,'-cp',cp,'org.trillionnium.hepta.local.FormGap095HostTest',out/'FORM-GAP-CASES.json'])
        report['typed095_cases']=json.loads((out/'FORM-GAP-CASES.json').read_text())
        need(report['original_cases']['cases']==68 and report['original_cases']['assertions']==1323,'original68/1323 retained')
        need(report['cases']['cases']==36 and report['cases']['assertions']==531,'adapted36/531 with exact three reflected fields')
        need(report['typed095_cases']['cases']==2 and report['typed095_cases']['assertions']==52,'exact two typed gap cases52')
        # Restore only the verified091 Service members for this historical counterfactual,
        # then apply the original Ctrip component's eleven changes. Main compile remains092.
        # Root's current Xiaomi seed environment remains. This is deliberately
        # a Ctrip-branch counterfactual, not a claim that whole Service is d915.
        report['counterfactual_scope']='verified091_Service_members_then_original085_ctrip_component_with_current086_seed_environment'
        report['counterfactual_whole_service_is_d915']=False
        counter_base,typed_inverse=typed095_cases_predecessor(source,text,h)
        need(typed_inverse==typed095,'exact typed test extension inverse metadata')
        historical100,counter_base,historical104=counterfactual104_historical_source_projection(source,service,counter_base,h)
        report['counterfactual_source104']=historical104
        current095,counter_base,diagnostic096=h.source096_diagnostic_projection(historical100,counter_base,to_previous=True)
        report['counterfactual_source096']=diagnostic096
        counter_base,current100=counterfactual100_handoff_member_projection(source,historical100,current095,counter_base,h)
        report['counterfactual_current100_members']=current100
        current094,counter,content095=counterfactual095_handoff_predecessor(source,current095,counter_base,h)
        report['counterfactual_source095']=content095
        counter_source,counter,capture094=counterfactual094_capture_predecessor(source,current094,counter,h)
        report['counterfactual_source094']=capture094
        counter,counter092=counterfactual091_type_predecessor(source,counter_source,counter,h,form)
        report['counterfactual_source092']=counter092
        for c in reversed(changes):counter=form.once(counter,c['after'],c['before'])
        cf=out/'counterfactual';cf.mkdir();cfhost=cf/'ObserverPipelineHost.java';cfhost.write_text(counter)
        cfclasses=cf/'classes';cfclasses.mkdir()
        cfinputs=[cfhost if p==host else p for p in compiled if p!=typed_caller]
        report['counterfactual_inputs']=[meta(p) for p in cfinputs]
        run('counterfactual-compile',[jdk/'bin/javac', '-J-Djava.io.tmpdir='+os.environ["TMPDIR"],'--release','8','-encoding','UTF-8','-Xlint:all','-Werror','-cp',jar,'-d',cfclasses,*cfinputs])
        run('counterfactual',[jdk/'bin/java', "-Djava.io.tmpdir="+os.environ["TMPDIR"],prop,'-cp',str(cfclasses)+os.pathsep+str(jar),
                             'org.trillionnium.hepta.local.PostEffectFormReadHostTest',out/'COUNTERFACTUAL.json','counterfactual'])
        report['counterfactual']=json.loads((out/'COUNTERFACTUAL.json').read_text())
        report['compile_inputs_after']=[meta(p) for p in compiled];need(report['compile_inputs_after']==report['compile_inputs_before'],'actual compilation inputs unchanged')
        report['all_pass']=True
        report['extraction']=meta(out/'EXTRACTION.json')
    except Exception as error:
        report['error']={'type':type(error).__name__,'message':str(error),'traceback':traceback.format_exc()}
    finally:
        report['source_after']=whole(source);report['tools_after']=[meta(p) for p in tools]
        report['inputs_unchanged']=before==report['source_after'];report['tools_unchanged']=tools_before==report['tools_after']
        report['all_pass']=report['all_pass'] and report['inputs_unchanged'] and report['tools_unchanged'];save(out/'RESULT.json',report)
    print(json.dumps({'all_pass':report['all_pass'],'error':report.get('error'),'cases':report.get('cases',{}).get('cases'),'result':meta(out/'RESULT.json')}),flush=True)
    return 0 if report['all_pass'] else 1
if __name__=='__main__':raise SystemExit(main())
