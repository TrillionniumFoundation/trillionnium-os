"""Exact original reader/inventory code with synthetic transport only."""
import ast, base64, copy, fnmatch, hashlib, importlib.util, json, os, re
import shlex, stat, sys, tempfile, time, types, unittest
import argparse
from pathlib import Path
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[1]
SOURCE=ROOT/'phone_recovery/private/install238_idle_r1.actual-original.py'
EXPECTED='afd7d4a90ee0019488c23ce97434d2eeb9c8dc275251236eee454f9b9bb9cc40'
parser=argparse.ArgumentParser()
parser.add_argument('--original-source',type=Path,default=SOURCE)
parser.add_argument('--component',type=Path,default=ROOT/'phone_recovery/pending_preservation239.py')
parser.add_argument('--fixture',type=Path,default=ROOT/'phone_recovery/test_pending_preservation239.py')
parser.add_argument('--output',type=Path,required=True)
args=parser.parse_args() if __name__=='__main__' else None
SOURCE=args.original_source if args else SOURCE
COMPONENT=args.component if args else ROOT/'phone_recovery/pending_preservation239.py'
FIXTURE=args.fixture if args else ROOT/'phone_recovery/test_pending_preservation239.py'
assert hashlib.sha256(COMPONENT.read_bytes()).hexdigest()=='163f8a3be34946735e5935e276e918a52b2cf4792c72b29e1b480c907e54b7f7'
assert hashlib.sha256(FIXTURE.read_bytes()).hexdigest()=='9050774fb044e45a3ae0a2894f472db88d7ec1eaa35dadfa8e70507d31bc0fc3'
def load(name,path):
    spec=importlib.util.spec_from_file_location(name,path)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    return module
a=load('pending_snapshot_candidate',HERE/'pending_snapshot.py')
c=load('pending_component_for_adapter',COMPONENT)
f=load('synthetic_preservation_fixture',FIXTURE)
raw=SOURCE.read_bytes()
assert len(raw)==72621 and hashlib.sha256(raw).hexdigest()==EXPECTED
tree=ast.parse(raw)
names={'need','sha','put','ref','read_ref','obj','safe_relative','bounded_read','reader_api',
       'metadata','parse_idle_frame','request_frame','read_script','inventory_names',
       'inventory_batches','inventory_stat_rows','inventory_hash_rows','project_metadata','Phone'}
constants={'READER_CLASS','READER_DEX_SHA','READER_HEADER','INVENTORY_MAX_ENTRIES',
           'INVENTORY_BATCH_ITEMS','INVENTORY_BATCH_ARG_BYTES','INVENTORY_FORMAT',
           'INVENTORY_FIND','INVENTORY_METADATA_ONLY'}
nodes=[n for n in tree.body if isinstance(n,(ast.FunctionDef,ast.ClassDef)) and n.name in names
       or isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id in constants for t in n.targets)]
assert {n.name for n in nodes if isinstance(n,(ast.FunctionDef,ast.ClassDef))}==names
m=types.ModuleType('original_238_selected_implementations')
m.__dict__.update(dict(Path=Path,os=os,json=json,stat=stat,base64=base64,types=types,
                      hashlib=hashlib,re=re,shlex=shlex,fnmatch=fnmatch,time=time,
                      UID=20001,APP='org.example.synthetic'))
exec(compile(ast.Module(body=nodes,type_ignores=[]),str(SOURCE),'exec'),m.__dict__)
def prohibit_external(event,args):
    if event.startswith('subprocess.') or event in ('os.system','os.exec','os.posix_spawn','socket.connect','socket.bind'):
        raise AssertionError('external execution prohibited: '+event)
sys.addaudithook(prohibit_external)

class FixturePhone(m.Phone):
    def __init__(self,output,owner=False):
        self.output=output;self.sequence=0;self.last_observation=None;self.readonly_pending=None
        self.reader={'remote':'/data/local/tmp/hepta-ro227-'+m.READER_DEX_SHA+'.dex',
                     'dex':{'sha256':m.READER_DEX_SHA,'bytes':11816}}
        self.policy=f.synthetic_policy();self.value,context=f.fixture(self.policy)
        self.identity=context['installed_before'];self.data={};self.body_reads=0
        self.mutate=None;self.fail_read=False;self.corrupt_frame=False
        root='files/general-app-v1/'+self.policy['task_id']
        if owner:
            row=copy.deepcopy(self.value['entries'][c.CONTROL]);row['metadata']['inode']=1010
            self.value['entries'][root+'/task-owner.json']=row
        for path,row in self.value['entries'].items():
            if row['kind']=='file':
                body=(path+' synthetic content\n').encode();self.data[path]=body
                row['metadata']['bytes']=len(body);row['sha256']=hashlib.sha256(body).hexdigest()
        self.policy['journal_sha256']=self.value['entries'][c.JOURNAL]['sha256']
        failed=self.value['entries'][root+'/RESULT.json']
        self.policy['failed_result']={'bytes':failed['metadata']['bytes'],'sha256':failed['sha256']}
    def lock_check(self):
        return None
    def installed(self,label):
        self.sequence+=1
        return copy.deepcopy(self.identity)
    def execute(self,*args,**kwargs):
        raise AssertionError('real transport execute is unavailable')
    def inventory(self,label,hashes=True):
        if self.mutate is not None:
            change=self.mutate;self.mutate=None;change(self)
        return m.Phone.inventory(self,label,hashes)
    @staticmethod
    def statline(row):
        md=row['metadata'];keys=('device','inode','mode','bytes','mtime_seconds','ctime_seconds','links','uid','gid')
        return ':'.join(format(md[k],'x') if k=='mode' else str(md[k]) for k in keys)
    def read(self,argv,label,timeout=30,read_input=None):
        self.sequence+=1
        if self.fail_read:raise RuntimeError('synthetic transport failure')
        if read_input is not None:
            pending=self.readonly_pending
            assert pending['argv']==argv and pending['label']==label and pending['input']==read_input
            assert timeout==30
            self.readonly_pending=None;self.body_reads+=1
            lines=read_input.decode().splitlines();assert lines[0]==m.READER_HEADER and lines[-1]=='END'
            assert all(line.startswith('body:') for line in lines[1:-1] if line)
            paths=[line[5:] for line in lines[1:-1] if line];frames=[]
            for path in paths:
                if path not in self.value['entries']:frames.append('A\t'+path);continue
                row=self.value['entries'][path];assert row['kind']=='file' and path in self.data
                frames.append('F\t'+path+'\t'+self.statline(row)+'\t-\t'+base64.b64encode(self.data[path]).decode())
            body=('\n'.join(frames)+'\n').encode()
            if self.corrupt_frame:body=body[:-1]
            stdin=pending['input_ref']
        else:
            assert argv[:2]==['run-as',m.APP];verb=argv[2];stdin=None
            if verb=='find':body=b'.\0'+b''.join(('./'+p).encode()+b'\0' for p in sorted(self.value['entries']))
            elif verb=='stat':
                assert argv[3:5]==['-c',m.INVENTORY_FORMAT]
                body=('\n'.join(self.statline(self.value['entries'][p[2:]]) for p in argv[5:])+'\n').encode()
            elif verb=='sha256sum':
                assert argv[3]=='-b';rows=[self.value['entries'][p[2:]] for p in argv[4:]]
                assert all(row['kind']=='file' for row in rows),'secret must not be hashed'
                body=('\n'.join(row['sha256'] for row in rows)+'\n').encode()
            elif verb=='readlink':body=(self.value['entries'][argv[3][2:]]['link_target']+'\n').encode()
            else:raise AssertionError('unexpected read verb '+verb)
        stem=self.output/('%03d-'%self.sequence+label)
        stdout=Path(str(stem)+'.stdout');stderr=Path(str(stem)+'.stderr');record=Path(str(stem)+'.json')
        m.put(stdout,body);m.put(stderr,b'')
        data={'argv':argv,'exit_code':0,'automatic_retry':False,'stdout':m.ref(stdout),'stderr':m.ref(stderr)}
        if stdin is not None:data['stdin']=stdin
        m.put(record,data);self.last_observation={'command':m.ref(record),'stdout':m.ref(stdout)}
        return body

class AdapterTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory(prefix='adapter-fixture-',dir=HERE)
        self.root=Path(self.temp.name);self.phone=FixturePhone(self.root)
    def tearDown(self):
        self.temp.cleanup()
    def collect(self,phone=None,**kw):
        p=phone or self.phone
        return a.collect(m,c,p,p.policy,p.identity,'pending',**kw)
    def test_complete_original_inventory_and_protected_brackets(self):
        r=self.collect();p=self.phone
        self.assertEqual(p.body_reads,2)
        self.assertEqual(r['result']['protected_files_count'],5)
        self.assertGreater(r['result']['module_phone_operations'],0)
        original=c.strict_object(m.read_ref(r['result']['original_238_inventory']))
        self.assertEqual(original['schema'],'hepta238.app-data-inventory.v1')
        self.assertNotIn('adapter_origin',original)
        self.assertEqual(r['inventory']['schema'],'hepta239.pending-inventory.v1')
        self.assertEqual(original['entries'],r['inventory']['entries'])
        for key in ('install_admitted','recovery_admitted','business_admitted','current_absence_verified','freshness_verified','grants_action_authority'):
            self.assertIs(r['result'][key],False)
        self.assertTrue(c.compare_saved_pending(r['inventory'],r['inventory'],r['context'],p.policy)['comparison_passed'])
    def test_present_owner_is_preserved(self):
        p=FixturePhone(self.root,owner=True);r=self.collect(p)
        owner='files/general-app-v1/'+p.policy['task_id']+'/task-owner.json'
        self.assertEqual(r['context']['protected_files'][owner]['status'],'PRESENT')
    def test_after_update_keeps_frozen_old_context(self):
        before=self.collect();out=self.root/'after';out.mkdir()
        p=FixturePhone(out);p.identity['apk_sha256']='9'*64;p.identity['version_code']+=1
        p.identity['version_name']='synthetic-43';p.identity['apk_path']='/data/app/new/controller/base.apk'
        after=self.collect(p,baseline_context=before['context'])
        self.assertEqual(after['context'],before['context'])
        self.assertNotEqual(after['result']['installed'],after['context']['installed_before'])
        self.assertTrue(a.compare_collections(m,c,before,after,p.policy)['comparison_passed'])
    def test_cross_update_mode_change_requires_full_comparison(self):
        before=self.collect();out=self.root/'after';out.mkdir()
        p=FixturePhone(out);p.identity['apk_sha256']='9'*64;p.identity['version_code']+=1
        p.identity['version_name']='synthetic-43';p.identity['apk_path']='/data/app/new/controller/base.apk'
        p.value['entries'][c.CONTROL]['metadata']['mode']=stat.S_IFREG|0o400
        after=self.collect(p,baseline_context=before['context'])
        self.assertTrue(after['result']['collection_passed'])
        comparison=a.compare_collections(m,c,before,after,p.policy)
        self.assertFalse(comparison['comparison_passed'])
        self.assertEqual(comparison['deltas']['metadata_changed'],[c.CONTROL])
        self.assertTrue(comparison['cross_update_all_nine_metadata_fields_compared'])
    def test_other_pending_marker_refused(self):
        p=self.phone;path=c.OTHER_PENDING[0]
        p.value['entries'][path]=copy.deepcopy(p.value['entries'][c.CONTROL]);p.data[path]=p.data[c.CONTROL]
        with self.assertRaisesRegex(ValueError,'another pending marker'):self.collect()
    def test_incomplete_private_frame_refused_and_registration_cleared(self):
        p=self.phone;p.corrupt_frame=True
        with self.assertRaises(RuntimeError):self.collect()
        self.assertIsNone(p.readonly_pending)
    def test_transport_failure_clears_registration_without_retry(self):
        p=self.phone;p.fail_read=True
        with self.assertRaisesRegex(RuntimeError,'transport failure'):self.collect()
        self.assertIsNone(p.readonly_pending);self.assertEqual(p.sequence,2)
    def test_existing_registered_operation_is_preserved(self):
        p=self.phone;claim={'unrelated':'registration'};p.readonly_pending=claim
        with self.assertRaisesRegex(ValueError,'another registered'):self.collect()
        self.assertIs(p.readonly_pending,claim);self.assertEqual(p.sequence,1)
    def test_protected_mode_change_is_not_hidden_by_stat7(self):
        self.phone.mutate=lambda p:p.value['entries'][c.CONTROL]['metadata'].__setitem__('mode',stat.S_IFREG|0o400)
        with self.assertRaisesRegex(ValueError,'protected bytes or metadata changed'):self.collect()
    def test_full_inventory_secrets_remain_metadata_only(self):
        r=self.collect()
        rows=[x for x in r['inventory']['entries'].values() if x['kind']=='metadata_only']
        self.assertTrue(rows);self.assertTrue(all(x['sha256'] is None for x in rows))
    def test_returned_inventory_cannot_differ_from_original_receipt(self):
        value,ref=self.phone.inventory('original',True)
        value['entries'][c.CONTROL]['sha256']='0'*64
        with self.assertRaisesRegex(ValueError,'immutable original receipt'):
            a.inventory_dto(m,c,value,ref,self.phone.policy)
    def test_original_238_receipt_cannot_be_relabelled(self):
        value,ref=self.phone.inventory('original',True)
        value['schema']='hepta239.pending-inventory.v1';path=self.root/'altered.json';m.put(path,value)
        with self.assertRaisesRegex(ValueError,'238 inventory contract'):
            a.inventory_dto(m,c,value,m.ref(path),self.phone.policy)
    def test_changed_current_package_refused_before_private_read(self):
        expected=copy.deepcopy(self.phone.identity);expected['apk_sha256']='0'*64
        with self.assertRaisesRegex(ValueError,'installed identity differs'):
            a.collect(m,c,self.phone,self.phone.policy,expected,'pending')
        self.assertEqual(self.phone.body_reads,0)

if __name__=='__main__':
    import io
    stream=io.StringIO()
    suite=unittest.defaultTestLoader.loadTestsFromTestCase(AdapterTests)
    result=unittest.TextTestRunner(stream=stream,verbosity=2).run(suite)
    report={'schema':'hepta.pending-adapter-host-integration.v1','passed':result.wasSuccessful(),
            'tests':result.testsRun,'failures':len(result.failures),'errors':len(result.errors),
            'stdout':stream.getvalue(),'phone_operations':0,'subprocess_operations':0,
            'transport_is_synthetic':True,'original_Phone_execute_invoked':False,
            'original_Phone_installed_invoked':False,'original_Phone_inventory_executed':True,
            'original_source':{'bytes':len(raw),'sha256':EXPECTED},
            'extracted_original_implementations':sorted(names),
            'original_ast_sha256':hashlib.sha256(ast.dump(ast.Module(body=nodes,type_ignores=[]),include_attributes=False).encode()).hexdigest(),
            'candidate':m.ref(HERE/'pending_snapshot.py'),'test':m.ref(Path(__file__).resolve()),
            'component':m.ref(COMPONENT.resolve()),'synthetic_fixture':m.ref(FIXTURE.resolve()),
            'grants_install_authority':False,'grants_action_authority':False}
    m.put(args.output.resolve(),report)
    print(json.dumps({k:report[k] for k in ('passed','tests','failures','errors','phone_operations')}))
    if not result.wasSuccessful():print(stream.getvalue())
    raise SystemExit(0 if result.wasSuccessful() else 1)
