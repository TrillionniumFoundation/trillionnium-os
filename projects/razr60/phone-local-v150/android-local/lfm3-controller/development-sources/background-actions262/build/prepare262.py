#!/usr/bin/python3
"""Create a full isolated262 closure from frozen261 and two pinned overlays."""
import copy,hashlib,json,os,stat,sys
from pathlib import Path
BASE=Path('/home/qq/hepta-71b9-production261-r1')
ROOT=Path('/home/qq/hepta-71b9-production262-r1')
INPUT=Path('/home/qq/hepta-71b9-production262-inputs-r1/INPUTS.json')
VERSION='0.262.0-local-bg-window-read'
QUALIFIER='tests/launch256-current-history/qualify_complete.py'
BASE_CLOSURE='0bd40635460cdf266195c726a77fcdbf0bcb422e5edf7ae8925dcc4a17498bad'
BASE_MANIFEST='5998ad98400439acfc5a142267464b961eda31c724d79ee6546b0a228b748354'
BASE_BUILD1='4ef0689a855735eed8e9d576d789e79422b440d8496813eada15352e2d2397c1'
BASE_BUILD2='1c49f8ab31894e3972707ca3c3a5c60f15124146a9157bbb4aa35717c1d7062a'
BASE_JAR='3b0db0212b55b8d14489ba14977dc90f65cfe710030f09c102eb5b5ba65be384'
EXPECTED={
 'broker':('src/org/trillionnium/hepta/background/BackgroundDisplayBroker.java','79f08d4451fa2193997111dfc5c654bf8cd9a5a108a2cd289daadf6320e742a0'),
 'observation':('src/org/trillionnium/hepta/local/GeneralAppObservation.java','8370f4d0ca07b442dfc90f03efaf6a8032aa50e42b811643a03d56c8c84729d2'),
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
    need(inputs['schema']=='hepta.product262.reviewed-inputs.v1' and inputs['version_code']==262 and inputs['version_name']==VERSION,'input identity differs')
    checked(Path(__file__).resolve(),inputs['preparer'])
    old_raw=checked(BASE/'CLOSURE.json',BASE_CLOSURE);old=json.loads(old_raw)
    checked(BASE/'SOURCE-MANIFEST.json',BASE_MANIFEST)
    need(old['version_code']==261 and old['version_name']=='0.261.0-local-bg-observation'
         and old['source_members']==1595 and old['java_sources']==403 and old['payload_members']==69,'complete frozen261 required')
    need(len(old['native_payload_inventory'])==45 and len(old['native_baseline258_inventory'])==44,'complete native cohort required')
    for name,expected in old['source_files'].items():checked(relative(BASE/'source',name),expected)
    for name,expected in old['retained_files'].items():checked(relative(BASE,name),expected)
    for expected in list(old['external_tools'].values())+[old['runtime_module_image']]:checked(Path(expected['path']),expected)
    build1=checked(BASE/'build-r1/RESULT.json',BASE_BUILD1);build2=checked(BASE/'build-r2/RESULT.json',BASE_BUILD2)
    jar=checked(BASE/'build-r1/compiled-app.jar',BASE_JAR)
    need(checked(BASE/'build-r2/compiled-app.jar',BASE_JAR)==jar,'independent frozen261 JAR differs')
    for data in (build1,build2):
        value=json.loads(data);need(value['passed'] is True and value['closure_sha256']==BASE_CLOSURE,'qualified full261 builds required')
    need(set(inputs['overlays'])==set(EXPECTED),'exact two overlay roles required')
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
    need(sha(qold)=='6a8c6b36cbe4a040b5abd6469b2310780154b8c9c3f38262c6061e3e66fdeb06','frozen261 qualifier differs')
    migration=json.loads(input_file(inputs['build_migration']))
    qnew=qold.decode()
    for edit in migration['qualifier_replacements']:
        need(qnew.count(edit['before'])==1,'ambiguous qualifier migration');qnew=qnew.replace(edit['before'],edit['after'],1)
    need(qualifier==qnew.encode() and sha(qualifier)=='6ba6bcf14e80a6b31c1372f51877b63de3b25d0c7acf2cb1bf7aabebe5ea54b2','non-version qualifier change')
    builder=input_file(inputs['builder']);original_builder=raw(BASE/'build_candidate.py')
    need(sha(original_builder)=='b851347fc886148d445f7d40e9067dcc2110aaa005d0411c95df87bede8154db','frozen261 builder differs')
    migrated=original_builder.decode()
    for edit in migration['builder_replacements']:
        need(migrated.count(edit['before'])==1,'ambiguous builder migration');migrated=migrated.replace(edit['before'],edit['after'],1)
    need(builder==migrated.encode() and sha(builder)=='80715d3230afa7a8ec343aa00ca91205cf9f0ff88cbd3904512213a5bf644d66','reviewed builder migration differs')
    overlays[QUALIFIER]=qualifier
    need(not ROOT.exists(),'fresh full262 product root required');ROOT.mkdir(mode=0o700)
    for name in old['source_files']:
        data=overlays.get(name,raw(relative(BASE/'source',name)))
        if name=='AndroidManifest.xml':
            need(data.count(b'android:versionCode="261"')==1 and data.count(b'0.261.0-local-bg-observation')==1,'frozen261 manifest differs')
            data=data.replace(b'android:versionCode="261"',b'android:versionCode="262"').replace(b'0.261.0-local-bg-observation',VERSION.encode())
        put(relative(ROOT/'source',name),data)
    for name in old['retained_files']:
        if name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):continue
        put(relative(ROOT,name),builder if name=='build_candidate.py' else raw(relative(BASE,name)))
    additions={
        'reference261/CLOSURE.json':old_raw,'reference261/SOURCE-MANIFEST.json':raw(BASE/'SOURCE-MANIFEST.json'),
        'reference261/compiled-app.jar':jar,'reference261/BUILD-RESULT-r1.json':build1,'reference261/BUILD-RESULT-r2.json':build2,
        'OVERLAY262-INPUTS.json':raw(INPUT),'prepare262.py':raw(Path(__file__).resolve()),
        'overlay262-evidence/BUILD-MIGRATION.json':input_file(inputs['build_migration']),
    }
    additions.update({'overlay262-evidence/'+name:data for name,data in evidence.items()})
    for name,data in additions.items():
        need(name not in old['retained_files'],'retained evidence collision');put(relative(ROOT,name),data)
    source_map={}
    for path in sorted((ROOT/'source').rglob('*')):
        need(not path.is_symlink() and (path.is_file() or path.is_dir()),'nonregular source object')
        if path.is_file():source_map[path.relative_to(ROOT/'source').as_posix()]=sha(raw(path))
    changed=sorted(name for name in source_map if source_map[name]!=old['source_files'][name])
    need(set(source_map)==set(old['source_files']) and set(changed)==set(overlays)|{'AndroidManifest.xml'},'unexpected source membership or change')
    lock=copy.deepcopy(old)
    lock.update(schema='hepta.product262.closed-candidate.v1',version_code=262,version_name=VERSION,source_files=source_map,
        candidate_kind='Same-phase General window guard folding and truthful confirmation/visual projections; all other frozen261 sources and 45 native members retained',
        delta_from_frozen261=changed,frozen261_closure_sha256=BASE_CLOSURE,overlay262_inputs_sha256=sys.argv[1],
        reviewed262_overlays=reviewed,native_baseline261_inventory=copy.deepcopy(old['native_payload_inventory']))
    lock['source_delta']['changed']=sorted((set(lock['source_delta']['changed'])|set(changed))-set(lock['source_delta']['added']))
    lock['delta_from_qualified_qwen258']=sorted(set(lock['delta_from_qualified_qwen258'])|set(changed))
    lock['delta_from_frozen259']=sorted(set(lock['delta_from_frozen259'])|set(changed))
    lock['delta_from_frozen260']=sorted(set(lock['delta_from_frozen260'])|set(changed))
    lock['historical_roots_hidden']=sorted(set(lock['historical_roots_hidden'])|{str(BASE),str(INPUT.parent)}|set(inputs['overlay_roots_hidden']))
    for name in ['build_candidate.py']+list(additions):lock['retained_files'][name]=pin(ROOT/name)
    put(ROOT/'SOURCE-MANIFEST.json',encoded(source_map));put(ROOT/'SOURCE-DELTA.json',encoded(lock['source_delta']))
    for name in ('SOURCE-MANIFEST.json','SOURCE-DELTA.json'):lock['retained_files'][name]=pin(ROOT/name)
    need(lock['source_members']==len(source_map)==1595 and sum(name.startswith('src/') and name.endswith('.java') for name in source_map)==403,'full source census changed')
    need(lock['native_payload_inventory']==old['native_payload_inventory']==lock['native_baseline261_inventory'],'native cohort changed')
    closure=put(ROOT/'CLOSURE.json',encoded(lock))
    result=dict(schema='hepta.product262.prepared-candidate.v1',passed=True,closure=closure,source_manifest=ref(ROOT/'SOURCE-MANIFEST.json'),
        delta_from_frozen261=changed,parent_build1=ref(BASE/'build-r1/RESULT.json'),parent_build2=ref(BASE/'build-r2/RESULT.json'),
        source_members=1595,java_sources=403,native_members_preserved_from261=45,phone_operations=0,model_executions=0,
        signed=False,installed=False,business_success=False)
    output=put(ROOT/'PREPARE-RESULT.json',encoded(result));print(json.dumps(dict(passed=True,result=output,closure=closure)),flush=True)
if __name__=='__main__':main()
