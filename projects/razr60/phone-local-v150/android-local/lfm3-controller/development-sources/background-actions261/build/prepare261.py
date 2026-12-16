#!/usr/bin/python3
"""Create a full isolated261 closure from frozen260 and three pinned overlays."""
import copy,hashlib,json,os,stat,sys
from pathlib import Path
BASE=Path('/home/qq/hepta-71b9-production260-r2')
ROOT=Path('/home/qq/hepta-71b9-production261-r1')
INPUT=Path('/home/qq/hepta-71b9-production261-inputs-r1/INPUTS.json')
VERSION='0.261.0-local-bg-observation'
QUALIFIER='tests/launch256-current-history/qualify_complete.py'
BASE_CLOSURE='709ddf3001b6f8d94c47491c9a05d70e9945e33f45311184f6597bf7a7ddd6dd'
BASE_MANIFEST='d6a5df7a26502da0599fd9d1484a2a55ead6bfab1b54d18c6024d8a90655af6b'
BASE_BUILD1='593bd2b68acd700358abd85cfd2ea7b998373ba51c6bf58274e19f995a6ecfd3'
BASE_BUILD2='7701cafa1cb6bd94491e7448d6e07364ee1ceffac04f8bc4f97c7c1f732bc2f2'
BASE_JAR='fc42d885e388b9235c396c074fb2ae28706928779c6056f0d50f245f2b3f7684'
EXPECTED={
 'broker':('src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java','49bc263a5169179c2d344d8f6484a48c0a26415543a203b2593337cf74502464'),
 'prompt':('src/org/trillionnium/hepta/local/GeneralAppSession.java','133aa54c9c1de0b280f57ee63dc409a6b8dd92e4378e5c1cd6e11ad924515cc7'),
 'observation':('src/org/trillionnium/hepta/local/GeneralAppObservation.java','714f339e209218e65a75be9b76ef478375d18564e9956d1fcf9b984236dad6b2'),
}
def need(value,message):
    if not value:raise RuntimeError(message)
def sha(data):return hashlib.sha256(data).hexdigest()
def raw(path):
    path=Path(path);need(path.is_absolute() and path.resolve()==path,'canonical path required')
    before=path.lstat();need(stat.S_ISREG(before.st_mode) and before.st_nlink==1,'single-link regular file required')
    data=path.read_bytes();after=path.lstat()
    need(len(data)==after.st_size and all(getattr(before,key)==getattr(after,key)
         for key in ('st_dev','st_ino','st_size','st_mtime_ns','st_ctime_ns')),'file changed: '+str(path));return data
def ref(path):
    data=raw(path);return dict(path=str(path),bytes=len(data),sha256=sha(data))
def pin(path):return {k:v for k,v in ref(path).items() if k!='path'}
def checked(path,expected):
    data=raw(path)
    if isinstance(expected,str):need(sha(data)==expected,'hash differs: '+str(path))
    else:need((len(data),sha(data))==(expected['bytes'],expected['sha256']),'pin differs: '+str(path))
    return data
def encoded(value):return (json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2)+'\n').encode()
def relative(root,name):
    value=Path(name);need(name and not value.is_absolute() and '..' not in value.parts and value.as_posix()==name,'invalid relative path')
    return root/value
def put(path,data):
    need(path.is_absolute() and path.resolve()==path,'canonical output required')
    path.parent.mkdir(parents=True,exist_ok=True,mode=0o700)
    with path.open('xb') as stream:
        os.chmod(path,0o600);stream.write(data);stream.flush();os.fsync(stream.fileno())
    need(raw(path)==data,'output readback differs')
    fd=os.open(path.parent,os.O_RDONLY|os.O_DIRECTORY)
    try:os.fsync(fd)
    finally:os.close(fd)
    return ref(path)
def input_file(row):
    path=Path(row['path']);need(path.is_relative_to(INPUT.parent),'input outside closed root')
    return checked(path,row)
def value_at(value,path):
    for key in path:value=value[key]
    return value

def main():
    need(sys.flags.isolated and sys.dont_write_bytecode and not sys.flags.optimize,'python3 -I -B required')
    need(len(sys.argv)==2 and sha(raw(INPUT))==sys.argv[1],'exact input SHA required')
    inputs=json.loads(raw(INPUT))
    need(inputs['schema']=='hepta.product261.reviewed-inputs.v1' and inputs['version_code']==261 and inputs['version_name']==VERSION,'input identity differs')
    checked(Path(__file__).resolve(),inputs['preparer'])
    old_raw=checked(BASE/'CLOSURE.json',BASE_CLOSURE);old=json.loads(old_raw)
    checked(BASE/'SOURCE-MANIFEST.json',BASE_MANIFEST)
    need(old['version_code']==260 and old['version_name']=='0.260.0-current-history-bg-actions'
         and old['source_members']==1595 and old['java_sources']==403 and old['payload_members']==69,'complete frozen260 required')
    need(len(old['native_payload_inventory'])==45 and len(old['native_baseline258_inventory'])==44,'complete native cohort required')
    for name,expected in old['source_files'].items():checked(relative(BASE/'source',name),expected)
    for name,expected in old['retained_files'].items():checked(relative(BASE,name),expected)
    for expected in list(old['external_tools'].values())+[old['runtime_module_image']]:checked(Path(expected['path']),expected)
    build1=checked(BASE/'build-r1/RESULT.json',BASE_BUILD1);build2=checked(BASE/'build-r2/RESULT.json',BASE_BUILD2)
    jar=checked(BASE/'build-r1/compiled-app.jar',BASE_JAR)
    need(checked(BASE/'build-r2/compiled-app.jar',BASE_JAR)==jar,'independent frozen260 JAR differs')
    for data in (build1,build2):
        value=json.loads(data);need(value['passed'] is True and value['closure_sha256']==BASE_CLOSURE,'qualified full260 builds required')
    need(set(inputs['overlays'])==set(EXPECTED),'exact three overlay roles required')
    overlays={};evidence={};reviewed={}
    for role,(name,baseline_sha) in EXPECTED.items():
        row=inputs['overlays'][role]
        need(row['relative_path']==name and row['baseline_sha256']==baseline_sha==old['source_files'][name],'overlay baseline differs '+role)
        candidate=input_file(row['source']);spec_raw=input_file(row['spec']);spec=json.loads(spec_raw)
        host_raw=input_file(row['host']);host=json.loads(host_raw);patch=input_file(row['patch'])
        need(spec['candidate']['sha256']==sha(candidate),'candidate specification differs '+role)
        need(host['passed'] is True and host.get('phone_operations')==0,'passed phone-free host required '+role)
        for check in row['host_checks']:
            need(value_at(host,check['path'])==check['value'],'host gate differs '+role+'/'+str(check['path']))
        entries=host.get('inputs',host.get('input_pins',[]))
        need(any(isinstance(record,dict) and record.get('sha256')==sha(candidate) and record.get('bytes')==len(candidate)
                 for record in entries),'HOST did not bind actual candidate '+role)
        restored=candidate.decode()
        for edit in reversed(spec['changes']):
            need(restored.count(edit['after'])==1,'ambiguous inverse overlay '+role)
            restored=restored.replace(edit['after'],edit['before'],1)
        need(restored.encode()==raw(BASE/'source'/name),'overlay differs outside reviewed edits '+role)
        overlays[name]=candidate
        reviewed[role]=dict(source_sha256=sha(candidate),spec_sha256=sha(spec_raw),host_sha256=sha(host_raw),patch_sha256=sha(patch))
        evidence.update({role+'/CANDIDATE.json':spec_raw,role+'/HOST-RESULT.json':host_raw,role+'/reviewed.patch':patch})
    qualifier=input_file(inputs['qualifier']);qold=raw(BASE/'source'/QUALIFIER)
    need(sha(qold)=='4979fbfdfac67d8af354da790a1e16f7d32b8ebcd9783b9bc8c8ac24cdb639ed','frozen260 qualifier differs')
    migration=json.loads(input_file(inputs['build_migration']))
    qnew=qold.decode()
    for edit in migration['qualifier_replacements']:
        need(qnew.count(edit['before'])==1,'ambiguous qualifier migration');qnew=qnew.replace(edit['before'],edit['after'],1)
    need(qualifier==qnew.encode() and sha(qualifier)=='6a8c6b36cbe4a040b5abd6469b2310780154b8c9c3f38262c6061e3e66fdeb06','non-version qualifier change')
    builder=input_file(inputs['builder']);original_builder=raw(BASE/'build_candidate.py')
    need(sha(original_builder)=='c8f4addb51f7fd2fec4a7ee9c37172e117a9d4775c4aa62515d9bd044616f496','frozen260 builder differs')
    migrated=original_builder.decode()
    for edit in migration['builder_replacements']:
        need(migrated.count(edit['before'])==1,'ambiguous builder migration');migrated=migrated.replace(edit['before'],edit['after'],1)
    need(builder==migrated.encode() and sha(builder)=='b851347fc886148d445f7d40e9067dcc2110aaa005d0411c95df87bede8154db','reviewed builder migration differs')
    overlays[QUALIFIER]=qualifier
    need(not ROOT.exists(),'fresh full261 product root required');ROOT.mkdir(mode=0o700)
    for name in old['source_files']:
        data=overlays.get(name,raw(relative(BASE/'source',name)))
        if name=='AndroidManifest.xml':
            need(data.count(b'android:versionCode="260"')==1 and data.count(b'0.260.0-current-history-bg-actions')==1,'frozen260 manifest differs')
            data=data.replace(b'android:versionCode="260"',b'android:versionCode="261"').replace(b'0.260.0-current-history-bg-actions',VERSION.encode())
        put(relative(ROOT/'source',name),data)
    for name in old['retained_files']:
        if name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):continue
        put(relative(ROOT,name),builder if name=='build_candidate.py' else raw(relative(BASE,name)))
    additions={
        'reference260/CLOSURE.json':old_raw,'reference260/SOURCE-MANIFEST.json':raw(BASE/'SOURCE-MANIFEST.json'),
        'reference260/compiled-app.jar':jar,'reference260/BUILD-RESULT-r1.json':build1,'reference260/BUILD-RESULT-r2.json':build2,
        'OVERLAY261-INPUTS.json':raw(INPUT),'prepare261.py':raw(Path(__file__).resolve()),
        'overlay261-evidence/BUILD-MIGRATION.json':input_file(inputs['build_migration']),
    }
    additions.update({'overlay261-evidence/'+name:data for name,data in evidence.items()})
    for name,data in additions.items():
        need(name not in old['retained_files'],'retained evidence collision');put(relative(ROOT,name),data)
    source_map={}
    for path in sorted((ROOT/'source').rglob('*')):
        need(not path.is_symlink() and (path.is_file() or path.is_dir()),'nonregular source object')
        if path.is_file():source_map[path.relative_to(ROOT/'source').as_posix()]=sha(raw(path))
    changed=sorted(name for name in source_map if source_map[name]!=old['source_files'][name])
    need(set(source_map)==set(old['source_files']) and set(changed)==set(overlays)|{'AndroidManifest.xml'},'unexpected source membership or change')
    lock=copy.deepcopy(old)
    lock.update(schema='hepta.product261.closed-candidate.v1',version_code=261,version_name=VERSION,source_files=source_map,
        candidate_kind='Generic progress prompt and bounded boot/gate diagnostics and seven-stage observation timing; frozen260 Snapshot and 45 native members retained',
        delta_from_frozen260=changed,frozen260_closure_sha256=BASE_CLOSURE,overlay261_inputs_sha256=sys.argv[1],
        reviewed261_overlays=reviewed,native_baseline260_inventory=copy.deepcopy(old['native_payload_inventory']))
    lock['source_delta']['changed']=sorted((set(lock['source_delta']['changed'])|set(changed))-set(lock['source_delta']['added']))
    lock['delta_from_qualified_qwen258']=sorted(set(lock['delta_from_qualified_qwen258'])|set(changed))
    lock['delta_from_frozen259']=sorted(set(lock['delta_from_frozen259'])|set(changed))
    lock['historical_roots_hidden']=sorted(set(lock['historical_roots_hidden'])|{str(BASE),str(INPUT.parent)}|set(inputs['overlay_roots_hidden']))
    for name in ['build_candidate.py']+list(additions):lock['retained_files'][name]=pin(ROOT/name)
    put(ROOT/'SOURCE-MANIFEST.json',encoded(source_map));put(ROOT/'SOURCE-DELTA.json',encoded(lock['source_delta']))
    for name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):lock['retained_files'][name]=pin(ROOT/name)
    need(lock['source_members']==len(source_map)==1595 and sum(name.startswith('src/') and name.endswith('.java') for name in source_map)==403,'full source census changed')
    need(lock['native_payload_inventory']==old['native_payload_inventory']==lock['native_baseline260_inventory'],'native cohort changed')
    closure=put(ROOT/'CLOSURE.json',encoded(lock))
    result=dict(schema='hepta.product261.prepared-candidate.v1',passed=True,closure=closure,source_manifest=ref(ROOT/'SOURCE-MANIFEST.json'),
        delta_from_frozen260=changed,parent_build1=ref(BASE/'build-r1/RESULT.json'),parent_build2=ref(BASE/'build-r2/RESULT.json'),
        source_members=1595,java_sources=403,native_members_preserved_from260=45,phone_operations=0,model_executions=0,
        signed=False,installed=False,business_success=False)
    output=put(ROOT/'PREPARE-RESULT.json',encoded(result));print(json.dumps(dict(passed=True,result=output,closure=closure)),flush=True)
if __name__=='__main__':main()
