"""Offline authored producer-contract fixtures, never phone/model/business results.

The production Reader/collector/verifiers run on local temporary files. The
carrier below frames read results and never invokes shell, adb, or a model.
"""
import ast
import copy
import hashlib
import json
import re
import sys
import tempfile
import time
import unittest
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'src'))
sys.path.insert(0, str(ROOT / 'tests'))
import fixture_mobi047 as fixture
import mobi047_evidence248 as m
import business_evidence228 as evidence
import general_monitor247 as monitor
import calculator228_contract as calculator
import business_cases228 as cases
enc = fixture.enc

def obj(raw): return json.loads(raw)

def change(files, name, mutator):
    value = obj(files[name]); mutator(value); files[name] = enc(value)

def seal_delivery(request):
    f, p = request['files'], request['relative']
    change(f, 'app-delivery.json', lambda v: v.update(app_receipt=fixture.reference(p + 'app-receipt.json', f['app-receipt.json'])))

def seal_request(request):
    f, p = request['files'], request['relative']
    change(f, 'app-receipt.json', lambda v: v.update(
        native_receipt=fixture.reference(p + 'receipt.json', f['receipt.json']),
        original_inputs=[fixture.reference(p + n, f[n]) for n in m.INPUTS],
        native_outputs=[fixture.reference(p + n, f[n]) for n in m.OUTPUTS]))
    seal_delivery(request)

def seal_cleanup(fx):
    """Rehash outer links only; semantic mutations remain under test."""
    files = fx['bundle']['files']; p = 'files/runs/' + fx['task']['worker_generation'] + '/'
    if 'mobi047-worker-terminal.json' in files:
        worker = obj(files['mobi047-worker-terminal.json'])
        for key, name in (('native_terminal','mobi047-terminal.json'), ('native_memory','memory.ndjson'), ('control_trace','control.ndjson')):
            if worker[key] is not None and name in files:
                worker[key] = fixture.reference(p + name, files[name])
        files['mobi047-worker-terminal.json'] = enc(worker)
    value = obj(files['mobi047-task-terminal.json'])
    if value['worker_terminal'] is not None and 'mobi047-worker-terminal.json' in files:
        value['worker_terminal'] = fixture.reference(p + 'mobi047-worker-terminal.json', files['mobi047-worker-terminal.json'])
    for row in value['requests']:
        request = fx['bundle']['requests'].get(row['request_id'])
        if request is None: continue
        for key, name in (('app_receipt','app-receipt.json'), ('delivery','app-delivery.json')):
            if row[key] is not None and name in request['files']:
                row[key] = fixture.reference(request['relative'] + name, request['files'][name])
    files['mobi047-task-terminal.json'] = enc(value)
    fx['check']['model_cleanup']['receipt_sha256'] = m.sha(files['mobi047-task-terminal.json'])

def write_tree(root, fx):
    task = fx['task']
    for name, raw in fx['bundle']['files'].items():
        generation = task['logical_task_generation'] if name == 'mobi047-task-pending.json' else task['worker_generation']
        path = root / 'files/runs' / generation / name
        path.parent.mkdir(parents=True, exist_ok=True); path.write_bytes(raw)
    for request in fx['bundle']['requests'].values():
        for name, raw in request['files'].items():
            path = root / request['relative'] / name
            path.parent.mkdir(parents=True, exist_ok=True); path.write_bytes(raw)
    (root / 'files/runs' / ('0'*32)).mkdir(exist_ok=True)

class AuthoredAndroidReadCarrier:
    """Local file transport, explicitly synthetic Android UID/stat framing."""
    def __init__(self, root):
        self.root, self.scripts, self.calls = root, set(), []

    def command(self, argv, label, allowed):
        assert argv[:4] == ['run-as', monitor.PKG, 'sh', '-c']
        script = argv[4]; assert script in self.scripts
        self.calls.append((label, script))
        if label == 'explicit-private-read':
            match = re.search(r'head -c (\d+) ([A-Za-z0-9._/-]+) ', script)
            assert match; maximum, relative = int(match[1]), match[2]
            path = self.root / relative
            assert not path.is_symlink()
            if not path.exists(): rc, raw = 40, b''
            else:
                assert path.is_file(); st = path.stat(); data = path.read_bytes()
                head = f'{st.st_dev}:{st.st_ino}:{len(data)}:{int(st.st_mtime)}:{int(st.st_ctime)}:{st.st_nlink}:10481'.encode()
                rc, raw = 0, head + b'\n' + data[:maximum] + b'\n' + head + b'\n'
        elif label == 'explicit-namespace-inventory':
            match = re.search(r'for p in ([A-Za-z0-9._/-]+)/\* ', script)
            assert match; path = self.root / match[1]
            if not path.exists(): rc, raw = 40, b''
            else:
                rows = []
                for p in sorted(path.iterdir()):
                    assert not p.is_symlink() and (p.is_file() or p.is_dir())
                    rows.append(('D' if p.is_dir() else 'F') + '\t' + p.name + '\n')
                rc, raw = 0, ''.join(rows).encode()
        else: raise AssertionError('Transport attempted non-read operation: ' + label)
        if rc not in allowed: raise ValueError('Required authored original missing')
        return rc, raw

class EvidenceTests(unittest.TestCase):
    assertions = 0
    scenarios = []

    def verified(self, condition, message=''):
        EvidenceTests.assertions += 1
        self.assertTrue(condition, message)

    def rejected(self, call, message=None):
        EvidenceTests.assertions += 1
        with self.assertRaises((ValueError, KeyError, TypeError, UnicodeError)) as caught:
            call()
        if message is not None: self.verified(message in str(caught.exception), str(caught.exception))

    def request(self, fx, rid=None):
        rid = rid or next(iter(fx['models'])); model = fx['models'][rid]
        value = {'mobi047-originals':fx['bundle']['requests'][rid]}
        args, kw = m.request_arguments(value, fx['owner'], fx['observations'][model['observation_id']])
        return evidence.native_request(*args, model, fx['binding'], fx['check'], **kw)

    def cleanup(self, fx):
        return m.verify_cleanup(fx['check'], fx['bundle'], fx['task']['task_id'])

    def collected(self, fx, live=None, edit_tree=None):
        temp = tempfile.TemporaryDirectory(prefix='hepta-mobi-authored-')
        self.addCleanup(temp.cleanup); root = Path(temp.name)
        private, output = root / 'private', root / 'export'
        private.mkdir(); output.mkdir(); write_tree(private, fx)
        if edit_tree: edit_tree(private)
        binding = copy.deepcopy(fx['binding']); binding['routing_task_id'] = fx['task']['task_id']
        carrier = AuthoredAndroidReadCarrier(private)
        reader = monitor.Reader(carrier, output, binding)
        native = m.collect(reader, binding, fx['check'], live_request=live)
        return native, reader, carrier, private

    def test_two_round_original_chain_and_software_scope(self):
        fx = fixture.fixture()
        for rid in fx['models']:
            result = self.request(fx, rid)
            self.verified(result['native_software_receipt_binding_verified'] is True)
            self.verified(result['resolved_device'] is None)
            self.verified(result['independent_hardware_measurement_claimed'] is False)
            self.verified(result['business_completion_verified'] is False)
        result = self.cleanup(fx)
        self.verified(result['cleanup_known'] and result['generation_unforced'])
        self.verified(result['native_terminal_original_bound'] and result['accepted_requests'] == 2)
        self.verified(result['current_phone_absence_verified'] is False and result['business_completion_verified'] is False)

    def test_terminal_collection_preserves_nested_origins(self):
        fx = fixture.fixture(); native, reader, carrier, _ = self.collected(fx)
        self.verified(set(native) == set(fx['models']) | {fx['task']['worker_generation'], fx['task']['logical_task_generation']})
        for rid, model in fx['models'].items():
            args, kw = m.request_arguments(native[rid], fx['owner'], fx['observations'][model['observation_id']])
            result = evidence.native_request(*args, model, fx['binding'], fx['check'], **kw)
            self.verified('/requests/' + rid + '/' in result['original_request_directory'])
            self.verified(set(native[rid]['mobi047-originals']['files']) == set(m.INPUTS + m.OUTPUTS + ('app-receipt.json','app-delivery.json')))
        check = copy.deepcopy(fx['check']); monitor.verify_model_cleanup(check, native, fx['task']['task_id'])
        self.verified(check['mobi047_cleanup']['cleanup_known'] is True)
        self.verified(all(row['contents_read'] is False for row in reader.reads if row.get('kind') == 'DIRECTORY'))
        self.verified(all(label in ('explicit-private-read','explicit-namespace-inventory') for label, _ in carrier.calls))

    def test_live_collection_avoids_growing_final_evidence(self):
        fx = fixture.fixture(); rid = list(fx['models'])[1]
        native, reader, _, _ = self.collected(fx, live=rid)
        worker = native[fx['task']['worker_generation']]['mobi047-task-originals']
        self.verified(set(worker['requests']) == {rid})
        self.verified(set(worker['files']) == {'mobi047-task-pending.json','app-launch.json','worker-generation.identity'})
        paths = [r['relative'] for r in reader.reads]
        self.verified(not any(p.endswith(('/control.ndjson','/memory.ndjson','/mobi047-terminal.json','/mobi047-task-terminal.json','/mobi047-worker-terminal.json')) for p in paths))
        model = fx['models'][rid]
        args, kw = m.request_arguments(native[rid], fx['owner'], fx['observations'][model['observation_id']])
        self.verified(evidence.native_request(*args, model, fx['binding'], fx['check'], **kw)['resolved_device'] is None)

    def test_unstarted_zero_round_without_explicit_selection(self):
        fx = fixture.fixture(0, False); fx['binding']['routing_explicit_original'] = None
        native, _, _, _ = self.collected(fx)
        check = copy.deepcopy(fx['check']); monitor.verify_model_cleanup(check, native, fx['task']['task_id'])
        result = check['mobi047_cleanup']
        self.verified(result['cleanup_known'] is True and result['process_started'] is False)
        self.verified(result['native_contract_valid'] is False and result['original_requests'] == 0)
        self.verified(result['current_phone_absence_verified'] is False)
        for rounds, started, live in ((2,True,None),(0,True,None),(2,True,'0'*31+'1')):
            with self.subTest(rounds=rounds,started=started,live=live):
                bad = fixture.fixture(rounds,started); bad['binding']['routing_explicit_original'] = None
                self.rejected(lambda: self.collected(bad,live=live), 'explicit')

    def test_multiple_new_tasks_and_unlisted_requests_rejected(self):
        fx = fixture.fixture()
        def extra_task(root): (root/'files/runs'/('1'*32)).mkdir()
        def extra_request(root): (root/'files/runs'/fx['task']['worker_generation']/'requests'/('2'*32)).mkdir()
        for mutation in (extra_task, extra_request):
            with self.subTest(mutation=mutation.__name__): self.rejected(lambda: self.collected(fx,edit_tree=mutation))
        for update in (dict(task_id='f'*32),dict(worker_generation='c'*32),dict(scope_token='a'*32)):
            bad = fixture.fixture(); change(bad['bundle']['files'],'mobi047-task-pending.json',lambda v:v.update(update))
            self.rejected(lambda:self.collected(bad))
        bad = fixture.fixture()
        change(bad['bundle']['files'],'mobi047-task-terminal.json',lambda v:v['requests'].append(copy.deepcopy(v['requests'][0])))
        seal_cleanup(bad); self.rejected(lambda:self.collected(bad), 'order/acceptance')

    def test_capability_and_foreign_paths_never_reach_carrier(self):
        fx = fixture.fixture(); _, reader, carrier, root = self.collected(fx)
        worker, task = fx['task']['worker_generation'], fx['task']['task_id']
        rid = next(iter(fx['models'])); prefix = 'files/runs/' + worker + '/'
        forbidden = [monitor.TASK_ROOT+'/'+task+'/cleanup.key', prefix+'cleanup.key',
            prefix+'requests/'+rid+'/cleanup.key', prefix+'requests/'+('f'*32)+'/owner.txt',
            'files/runs/'+('f'*32)+'/mobi047-terminal.json', prefix+'requests/'+rid+'/../owner.txt',
            prefix+'requests/'+rid+'/native-result.json', prefix+'requests/'+rid+'/raw-text.txt',
            m.PRIVATE+prefix+'app-launch.json']
        for relative in forbidden:
            with self.subTest(relative=relative):
                count = len(carrier.calls)
                self.rejected(lambda: reader.private(relative))
                self.verified(len(carrier.calls) == count, 'Rejected private capability reached carrier')
        task_dir = root / monitor.TASK_ROOT / task; task_dir.mkdir(parents=True)
        (task_dir/'cleanup.key').write_bytes(b'fixture-only-never-read-capability')
        names = reader.directory(monitor.TASK_ROOT+'/'+task, task_files=True)
        self.verified(names == ['cleanup.key'])
        self.verified(reader.reads[-1]['entries'] == [dict(name='cleanup.key',kind='file',inventory_only=True)])
        self.verified(reader.reads[-1]['inventory_grants_cleanup_proof'] is False)

    def test_all_original_inputs_and_outputs_are_required(self):
        for name in m.INPUTS + m.OUTPUTS + ('app-receipt.json','app-delivery.json'):
            with self.subTest(missing=name):
                fx = fixture.fixture(); request = next(iter(fx['bundle']['requests'].values()))
                del request['files'][name]; self.rejected(lambda:self.request(fx), 'incomplete')
        fx = fixture.fixture(); rid = next(iter(fx['models'])); model=fx['models'][rid]
        args, _ = m.request_arguments({'mobi047-originals':fx['bundle']['requests'][rid]},fx['owner'],fx['observations'][model['observation_id']])
        self.rejected(lambda:evidence.native_request(*args,model,fx['binding'],fx['check']), 'nested evidence')

    def test_original_reference_order_path_length_digest_and_fields(self):
        mutations = [
            ('app-receipt.json',lambda v:v['original_inputs'].reverse()),
            ('app-receipt.json',lambda v:v['native_outputs'].reverse()),
            ('app-receipt.json',lambda v:v['original_inputs'][0].update(path=m.PRIVATE+'files/runs/foreign/prompt.txt')),
            ('app-receipt.json',lambda v:v['native_outputs'][0].update(bytes=True)),
            ('app-receipt.json',lambda v:v['native_receipt'].update(sha256='0'*64)),
            ('app-receipt.json',lambda v:v['original_inputs'][0].update(extra='ignored')),
            ('app-receipt.json',lambda v:v.update(extra_authority=True)),
            ('app-delivery.json',lambda v:v.update(success_admitted=False)),
            ('app-delivery.json',lambda v:v.update(model_output_dispatched=True)),
            ('app-delivery.json',lambda v:v.update(business_completion_verified=True)),
            ('app-delivery.json',lambda v:v.update(extra_authority=True)),
        ]
        for index,(name,mutation) in enumerate(mutations):
            with self.subTest(index=index,name=name):
                fx=fixture.fixture(); request=next(iter(fx['bundle']['requests'].values()))
                change(request['files'],name,mutation)
                if name=='app-receipt.json': seal_delivery(request)
                self.rejected(lambda:self.request(fx))

    def test_same_task_owner_ax_model_and_runtime_binding(self):
        for key,value in (('task_id','f'*32),('generation','ffffffff-2222-4333-8444-555555555555'),
                          ('owner','another user instruction'),('owner_sha256','0'*64),
                          ('runtime_config_sha256','0'*64),('runtime_generation','other-runtime'),
                          ('model_profile','lfm3-1.7b-qad-q4_0'),('compute','cpu'),('external_model_allowed',True)):
            with self.subTest(owner=key):
                fx=fixture.fixture(); owner=obj(fx['owner']);owner[key]=value;fx['owner']=enc(owner)
                self.rejected(lambda:self.request(fx))
        for key,value in (('task_id','f'*32),('display_id',0),('observation_id','f'*32),('complete',False),
                          ('image_captured',True),('owner_sha256','0'*64)):
            with self.subTest(ax=key):
                fx=fixture.fixture(); request=next(iter(fx['bundle']['requests'].values())); rid=request['request_id']
                change(request['files'],'observation.json',lambda v:v.update({key:value})); seal_request(request)
                self.rejected(lambda:self.request(fx,rid))
        for key,value in (('runtime_sha256','0'*64),('compute','cpu'),('expected_profile','lfm3-1.7b-qad-q4_0'),
                          ('routing_explicit_original',None),('routing_model_original',{'other':True})):
            with self.subTest(binding=key):
                fx=fixture.fixture();fx['binding'][key]=value;self.rejected(lambda:self.request(fx))

    def test_request_identity_budgets_and_native_flags_after_rehash(self):
        changes = {
            'app-receipt.json': [('task_id','f'*32),('request_id','f'*32),('worker_generation','f'*32),
                ('app_uid',10480),('display_id',1),('request_sequence',True),('accepted_monotonic_ns',10**15)],
            'app-pending.json': [('original_request_submitted_monotonic_ns',True),
                ('original_request_deadline_monotonic_ns',10**15),('model_output_dispatched',True)],
            'app-run.json': [('request_sequence',2),('timeout_ms',85001),('timeout_ms',True),('max_tokens',257),
                ('display_id',0),('observation_sha256','f'*64),('grammar_sha256','f'*64)],
            'receipt.json': [('source_commit','0'*40),('model_manifest_sha256','0'*64),('runtime_manifest_sha256','0'*64),
                ('worker_pid',32001),('app_uid',10480),('context_tokens',4096),('context_checkpoints',1),
                ('prompt_tokens_evaluated',2),('generated_tokens',257),('native_action_authorized',True),
                ('all_input_fds_unchanged',False),('model_fds_unchanged',False),('runtime_fds_unchanged',False),
                ('prompt_cache_reused',True),('prompt_truncated',True),('inference_complete',False),
                ('request_committed',False),('ttft_ms',True),('prompt_ms',-1),('decode_ms',85001)]}
        for name,rows in changes.items():
            for key,value in rows:
                with self.subTest(file=name,key=key,value=value):
                    fx=fixture.fixture(); request=next(iter(fx['bundle']['requests'].values()))
                    change(request['files'],name,lambda v:v.update({key:value}))
                    if name=='app-receipt.json': seal_delivery(request)
                    else: seal_request(request)
                    self.rejected(lambda:self.request(fx))

    def test_raw_output_lease_formatted_prompt_and_token_integrity(self):
        for name,raw in (('raw.txt',b' {"action":"wait"} '),('owner.txt',b'other instruction'),
                         ('display-lease.txt',b'hepta.mobi047.display-binding.v1\nwrong\n'),
                         ('formatted-prompt.txt',b'changed format'),('input-ids.json',b'[1,true,3]'),
                         ('input-ids.json',b'[1,2,-3]'),('input-ids.json',b'[1,2]')):
            with self.subTest(name=name,raw=raw):
                fx=fixture.fixture(); request=next(iter(fx['bundle']['requests'].values()))
                request['files'][name]=raw
                if name=='input-ids.json':
                    change(request['files'],'receipt.json',lambda v:v.update(input_ids_sha256=m.sha(raw)))
                seal_request(request); self.rejected(lambda:self.request(fx))
        fx=fixture.fixture(); request=next(iter(fx['bundle']['requests'].values()))
        request['files']['receipt.json']=request['files']['receipt.json'][:-1]+b',"schema":"duplicate"}'
        seal_request(request);self.rejected(lambda:self.request(fx),'duplicate JSON key')

    def test_publication_failure_preserves_unknown_without_worker_proof(self):
        for rounds,started in ((2,True),(0,False)):
            with self.subTest(rounds=rounds,started=started):
                fx=fixture.fixture(rounds,started)
                change(fx['bundle']['files'],'mobi047-task-terminal.json',lambda v:v.update(
                    worker_terminal=None,cleanup_known=False,native_contract_valid=False,
                    process_exit_observed=False,actual_exit_code=None))
                fx['check']['model_cleanup'].update(cleanup_known=False,receipt_valid=False,process_exit_observed=False,exit_code=None)
                # An unreferenced stale worker file must never become evidence.
                fx['bundle']['files']['mobi047-worker-terminal.json']=b'UNREFERENCED malformed worker original'
                fx['check']['model_cleanup']['receipt_sha256']=m.sha(fx['bundle']['files']['mobi047-task-terminal.json'])
                native,reader,_,_=self.collected(fx)
                reads=[r['relative'] for r in reader.reads]
                self.verified(not any(p.endswith(('/mobi047-worker-terminal.json','/mobi047-terminal.json','/control.ndjson','/memory.ndjson')) for p in reads))
                check=copy.deepcopy(fx['check']);monitor.verify_model_cleanup(check,native,fx['task']['task_id'])
                result=check['mobi047_cleanup']
                self.verified(result['original_worker_terminal_missing'] is True)
                self.verified(all(result[k] is False for k in ('cleanup_known','native_contract_valid','native_terminal_original_bound',
                    'generation_unforced','current_phone_absence_verified','business_completion_verified')))
        for flag in ('cleanup_known','native_contract_valid'):
            fx=fixture.fixture()
            change(fx['bundle']['files'],'mobi047-task-terminal.json',lambda v:v.update(
                worker_terminal=None,cleanup_known=flag=='cleanup_known',native_contract_valid=flag=='native_contract_valid'))
            fx['check']['model_cleanup'].update(cleanup_known=flag=='cleanup_known',receipt_valid=flag=='native_contract_valid')
            seal_cleanup(fx)
            self.rejected(lambda:self.cleanup(fx),'missing original worker terminal')
        fx=fixture.fixture();del fx['bundle']['files']['mobi047-worker-terminal.json']
        self.rejected(lambda:self.cleanup(fx),'original worker terminal required')

    def test_cleanup_worker_identity_and_direct_exit_binding(self):
        mutations = [('worker_generation','e'*32),('task_id','e'*32),('app_uid',10480),('display_id',0),
            ('direct_process_exit_observed',False),('exit_code',143),('automatic_retry',True),('external_model_used',True)]
        for key,value in mutations:
            with self.subTest(worker=key):
                fx=fixture.fixture();change(fx['bundle']['files'],'mobi047-worker-terminal.json',lambda v:v.update({key:value}))
                seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx))
        for key,value in (('app_pid',31901),('app_start_ticks',91),('leader_pid',32002),('leader_start_ticks',101),
                          ('pgid',32002),('scope_token','e'*32),('boot_id','ffffffff-bbbb-4ccc-8ddd-eeeeeeeeeeee')):
            with self.subTest(generation=key):
                fx=fixture.fixture();change(fx['bundle']['files'],'mobi047-worker-terminal.json',
                    lambda v:(v['generation_cleanup']['native_cleanup'] if key in ('leader_pid','leader_start_ticks','pgid')
                        else v['generation_cleanup']).update({key:value}))
                seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx))
        fx=fixture.fixture();fx['check']['model_cleanup']['receipt_sha256']='0'*64
        self.rejected(lambda:self.cleanup(fx),'joint original')

    def test_cleanup_helper_and_fresh_double_absence_contract(self):
        mutations=[('helper_pid',32000),('helper_uid',10480),('helper_pgid',32000),('helper_parent_pid',31901),
            ('leader_start_ticks',99),('cleanup_nonce','e'*32),('remaining_owned_count',1),('unknown_count',1),
            ('escaped_generation_count',1),('scan_complete',False),('cleanup_known',False),('pidfd_supported',False),
            ('numeric_pid_signal_used',True),('group_signal_used',True),('sdk_called',True),('worker_started',True),
            ('failure','unknown'),('group_presence_probe_used',False),('scans',1),('empty_readbacks',1),
            ('group_presence_probe_signal',9),('deadline_monotonic_ns',999000000000)]
        for key,value in mutations:
            with self.subTest(helper=key):
                fx=fixture.fixture();change(fx['bundle']['files'],'mobi047-worker-terminal.json',
                    lambda v:v['generation_cleanup']['native_cleanup'].update({key:value}))
                seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx))
        for mutation in (lambda v:v.pop(),lambda v:v[1].update(monotonic_ns=v[0]['monotonic_ns']+99999999),
                         lambda v:v[1].update(errno=1),lambda v:v[1].update(result=0),lambda v:v[1].update(pgid=31900)):
            fx=fixture.fixture();change(fx['bundle']['files'],'mobi047-worker-terminal.json',
                lambda v:mutation(v['generation_cleanup']['native_cleanup']['group_presence_observations']))
            seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx))

    def test_control_and_native_terminal_are_same_worker_originals(self):
        mutations=[lambda rows:rows[0].update(worker_generation='e'*32),lambda rows:rows[0].update(context_checkpoints=1),
            lambda rows:rows[0].update(cache_slots=64),lambda rows:rows[0].update(trained_top_k=4),
            lambda rows:rows[1].update(receipt_sha256='0'*64),lambda rows:rows[1].update(raw_sha256='0'*64),
            lambda rows:rows[1].update(request_sequence=2),lambda rows:rows.insert(2,copy.deepcopy(rows[1])),
            lambda rows:rows.pop(1),lambda rows:rows[-1].update(receipt_sha256='0'*64)]
        for index,mutation in enumerate(mutations):
            with self.subTest(control=index):
                fx=fixture.fixture();f=fx['bundle']['files'];rows=[obj(line) for line in f['control.ndjson'].splitlines()]
                mutation(rows);f['control.ndjson']=b''.join(enc(row)+b'\n' for row in rows);seal_cleanup(fx)
                self.rejected(lambda:self.cleanup(fx))
        for key,value in (('worker_pid',32001),('request_in_flight',True),('exit_code',143),('runtime_joined',False),
                          ('display_id',0),('source_commit','0'*40),('minimum_system_available_bytes',1),
                          ('native_action_authorized',True),('maximum_child_pss_bytes',1)):
            with self.subTest(terminal=key):
                fx=fixture.fixture();f=fx['bundle']['files'];change(f,'mobi047-terminal.json',lambda v:v.update({key:value}))
                rows=[obj(line) for line in f['control.ndjson'].splitlines()]
                rows[-1]['receipt_sha256']=m.sha(f['mobi047-terminal.json'])
                f['control.ndjson']=b''.join(enc(row)+b'\n' for row in rows);seal_cleanup(fx)
                self.rejected(lambda:self.cleanup(fx))

    def test_memory_native_original_keeps_full_eight_mib_bound(self):
        self.verified(m.LIMITS['memory.ndjson']==8388608)
        fx=fixture.fixture();fx['bundle']['files']['memory.ndjson']=b'x'*8388608;seal_cleanup(fx)
        native,reader,_,_=self.collected(fx)
        self.verified(len(native[fx['task']['worker_generation']]['memory.ndjson'])==8388608)
        self.verified(next(r for r in reader.reads if r['relative'].endswith('/memory.ndjson'))['bytes']==8388608)
        fx['bundle']['files']['memory.ndjson']+=b'x';seal_cleanup(fx)
        self.rejected(lambda:self.collected(fx),'exceeded bound')

    @staticmethod
    def dense_fixture(profile, compute):
        prompt, grammar, raw = b'dense prompt', b'root ::= "ok"', b' {"action":"wait"} \n'
        binding=dict(expected_profile=profile,compute=compute,runtime_sha256='e'*64)
        check=dict(task_id='a'*32,model_cleanup=dict(generation='b'*32))
        model=dict(model_run_id='c'*32,runtime_generation='actual-dense-runtime',prompt_sha256=m.sha(prompt),
                   prompt_utf8_bytes=len(prompt),grammar_sha256=m.sha(grammar),raw=raw.decode())
        native=dict(schema='hepta.geniex-task-request.result.v1',request_id=model['model_run_id'],task_id=check['task_id'],
            worker_generation='b'*32,model_profile=profile,compute_requested=compute,automatic_cpu_fallback=False,
            device_warning=None,generation_complete=True,n_gpu_layers_create=-1,
            device_resolved='HTP0' if compute=='npu' else 'GPUOpenCL',input_sha256=dict(prompt=m.sha(prompt),grammar=m.sha(grammar)),
            raw_text_truncated=False,raw_text_utf8=True,raw_text_bytes=len(raw),raw_text_sha256=m.sha(raw),profile=dict(total_prompt_tokens=3))
        app=dict(schema='hepta.local-model.task-request.v1',task_id=check['task_id'],run_id=model['model_run_id'],
            runtime_generation_id=model['runtime_generation'],model_profile=profile,compute_requested=compute,
            runtime_configuration_sha256=binding['runtime_sha256'],worker_generation='b'*32,
            fallback_allowed=False,image_sent_to_model=False,native_receipt=native,raw_text_sha256_read=m.sha(raw))
        for k in ('request_committed','inference_completed','native_result_binding_valid','runtime_device_selection_valid',
                  'grammar_binding_valid','native_context_budget_valid'): app[k]=True
        return app,native,prompt,grammar,raw,model,binding,check

    def test_dense_native_verifier_unchanged_source_and_behavior(self):
        old_tree=ast.parse((ROOT/'reference/business_evidence228.py').read_text())
        new_tree=ast.parse((ROOT/'src/business_evidence228.py').read_text())
        old=next(n for n in old_tree.body if isinstance(n,ast.FunctionDef) and n.name=='native_request')
        new=next(n for n in new_tree.body if isinstance(n,ast.FunctionDef) and n.name=='native_request')
        self.verified(ast.dump(old,include_attributes=False)==ast.dump(new,include_attributes=False))
        namespace={k:getattr(evidence,k) for k in ('object_bytes','need','integer','sha')}
        exec(compile(ast.Module(body=[old],type_ignores=[]),'frozen247-dense-function','exec'),namespace)
        original=namespace['native_request']
        for profile in cases.PROFILES[:-1]:
            for compute in ('npu','gpu'):
                with self.subTest(profile=profile,compute=compute):
                    app,native,*rest=self.dense_fixture(profile,compute);args=(enc(app),enc(native),*rest)
                    self.verified(original(*args)==evidence.native_request(*args))
                    self.verified(evidence.native_request(*args)['resolved_device']==('HTP0' if compute=='npu' else 'GPUOpenCL'))
                    for key,value in (('device_resolved','CPU'),('automatic_cpu_fallback',True),('raw_text_truncated',True),('n_gpu_layers_create',0)):
                        bad=copy.deepcopy(native);bad[key]=value;bad_app=copy.deepcopy(app);bad_app['native_receipt']=bad
                        bad_args=(enc(bad_app),enc(bad),*rest)
                        self.rejected(lambda:original(*bad_args));self.rejected(lambda:evidence.native_request(*bad_args))

    def test_calculator_chinese_aliases_require_exact_real_leaf(self):
        for label,semantic,resource in (('乘','multiply','op_mul'),('等于','equals','eq')):
            node=dict(id='n1',parent=None,resource=calculator.PACKAGE+':id/'+resource,class_='unused',
                description=label,text='',hint='',children=0,visible=True,enabled=True,clickable=True,
                editable=False,password=False,scrollable=False,checkable=False,actions=[16])
            node['class']='android.widget.ImageButton';node.pop('class_')
            self.verified(calculator.observed_key(label,node,[node])==semantic)
            for key,value in (('resource',calculator.PACKAGE+':id/wrong'),('class','android.widget.TextView'),
                              ('description',''),('text',label),('hint',label),('children',1),('children',False),
                              ('visible',False),('enabled',False),('clickable',False),('editable',True),
                              ('password',True),('scrollable',True),('checkable',True),('actions',[])):
                with self.subTest(label=label,key=key):
                    bad=dict(node);bad[key]=value
                    self.verified(calculator.observed_key(label,bad,[bad]) is None)
            parent=dict(node,description='',children=1)
            child=dict(id='child',parent='n1',visible=True,text=label)
            self.verified(calculator.semantic(parent,[parent,child])==label)
            self.verified(calculator.observed_key(label,parent,[parent,child]) is None)
        old_tree=ast.parse((ROOT/'reference/calculator228_contract.py').read_text())
        namespace={};wanted={'TARGET','KEYS','RESULT_TEXT','OWNER','PACKAGE','ALIASES','PROFILES'}
        constants=[n for n in old_tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id in wanted for t in n.targets)]
        exec(compile(ast.Module(body=constants,type_ignores=[]),'frozen247-calculator-constants','exec'),namespace)
        for key in ('TARGET','KEYS','RESULT_TEXT','OWNER'): self.verified(getattr(calculator,key)==namespace[key])
        for label,expected in namespace['ALIASES'].items():
            self.verified(calculator.observed_key(label,{},[])==expected)
        self.verified(calculator.PROFILES==namespace['PROFILES']+(m.PROFILE,))
        self.verified(all(answer not in calculator.OWNER for answer in calculator.RESULT_TEXT))

    def test_smoke_prefix_and_existing_case_declarations(self):
        old={};exec(compile((ROOT/'reference/business_cases228.py').read_text(),'frozen247-cases','exec'),old)
        for package in ('com.motorola.cn.calculator','ctrip.android.view','com.xiaomi.shop'):
            # The local reference has the pre-correction draft prefix. The
            # intended exact owner is independently pinned as a full literal.
            expected=('请使用 '+package+'，只读取当前页面可见的导航栏目名称。只允许打开、等待、结束。'
                '如果当前页面要求登录，只报告需要登录并停止；否则在最终 summary 中仅输出一个 JSON 字符串数组，'
                '数组成员是当前页面原样可见的导航栏目名称。不修改设置、不发送消息、不购买。')
            self.verified(cases.smoke_instruction(package)==expected)
            self.verified(expected.startswith('请使用 '+package+'，'))
        for package in ('','single','com.;shell','com.example/Other','com.example\n','../com.test',None):
            self.rejected(lambda:cases.smoke_instruction(package))
        self.verified(cases.PROFILES==old['PROFILES']+(m.PROFILE,))
        for profile in old['PROFILES']:
            for case in (cases.NOTES,cases.CTRIP,cases.SHOPPING):
                arguments=(case,profile,'0123456789ab','com.example.app')
                self.verified(cases.case(*arguments)==old['case'](*arguments))
            smoke=cases.case(cases.SMOKE,profile,package='com.example.app')
            prior=old['case'](cases.SMOKE,profile,package='com.example.app')
            for key in smoke:
                if key not in ('instruction','instruction_sha256'): self.verified(smoke[key]==prior[key])
            self.verified(smoke['instruction']==cases.smoke_instruction('com.example.app'))
            self.verified(smoke['instruction_sha256']==m.sha(smoke['instruction'].encode()))
        self.verified(cases.runtime(m.PROFILE)==dict(schema='hepta.local-runtime.v2',model_profile=m.PROFILE,compute='npu',context_tokens=8192,threads=4))

    def test_cleanup_no_deadline_renewal_and_no_false_unforced(self):
        fx=fixture.fixture();second=list(fx['bundle']['requests'].values())[1]
        change(second['files'],'app-pending.json',lambda v:v.update(original_task_deadline_elapsed_ms=300001))
        seal_request(second);seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx),'renewed original task deadline')
        for key,value in (('finisher_deadline_monotonic_ns',544000000001),('helper_finalization_reserve_ns',0),
                          ('deadline_monotonic_ns',544000000000),('helper_force_destroy_sent',True),
                          ('helper_currently_alive',True),('escaped_sessions_proven_absent',True)):
            fx=fixture.fixture();change(fx['bundle']['files'],'mobi047-worker-terminal.json',
                lambda v:v['generation_cleanup'].update({key:value}))
            seal_cleanup(fx);self.rejected(lambda:self.cleanup(fx))
        fx=fixture.fixture();files=fx['bundle']['files']
        def forced(worker):
            cleanup=worker['generation_cleanup'];cleanup.update(descendant_force_used=True,generation_unforced=False)
            cleanup['native_cleanup'].update(term_attempts=1,targets=[dict(pid=32002,start_ticks=102,
                term_attempted=True,term_errno=0,kill_attempted=False,kill_errno=0)])
        change(files,'mobi047-worker-terminal.json',forced);seal_cleanup(fx)
        self.rejected(lambda:self.cleanup(fx),'complete native closure')
        change(files,'mobi047-task-terminal.json',lambda v:v.update(native_contract_valid=False))
        fx['check']['model_cleanup']['receipt_valid']=False;seal_cleanup(fx)
        result=self.cleanup(fx)
        self.verified(result['cleanup_known'] is True and result['generation_unforced'] is False)
        self.verified(result['native_contract_valid'] is False and result['business_completion_verified'] is False)

def file_ref(path):
    raw=Path(path).read_bytes()
    return dict(path=str(Path(path).resolve()),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())

class RecordingResult(unittest.TextTestResult):
    def __init__(self,*args,**kw):
        super().__init__(*args,**kw);self.rows=[];self.subcases=[]
    def addSuccess(self,test):
        super().addSuccess(test);self.rows.append(dict(test=test.id(),passed=True))
    def addFailure(self,test,err):
        super().addFailure(test,err);self.rows.append(dict(test=test.id(),passed=False,error=self._exc_info_to_string(err,test)))
    def addError(self,test,err):
        super().addError(test,err);self.rows.append(dict(test=test.id(),passed=False,error=self._exc_info_to_string(err,test)))
    def addSubTest(self,test,subtest,err):
        super().addSubTest(test,subtest,err)
        self.subcases.append(dict(test=test.id(),case=str(subtest),passed=err is None,
            error=None if err is None else self._exc_info_to_string(err,subtest)))

def main():
    import argparse
    parser=argparse.ArgumentParser();parser.add_argument('--out',type=Path,required=True)
    parser.add_argument('--pins',type=Path,default=ROOT/'tests/SOURCE-PINS-ANDROID-r2.json')
    args=parser.parse_args();pins=obj(args.pins.read_bytes())
    before=[file_ref(p) for p in sorted((ROOT/'src').glob('*.py'))]
    if before!=pins['sources']:raise ValueError('Frozen source pins differ before tests')
    started=time.monotonic();suite=unittest.defaultTestLoader.loadTestsFromTestCase(EvidenceTests)
    result=unittest.TextTestRunner(verbosity=2,resultclass=RecordingResult).run(suite)
    after=[file_ref(p) for p in sorted((ROOT/'src').glob('*.py'))]
    report=dict(schema='hepta.mobi248.offline-android-consumer-regression.v1',passed=result.wasSuccessful() and before==after,
        evidence_kind='Authored producer-contract fixtures on local temporary files; no phone, model, or business execution',
        phone_operations=0,models_started=0,business_success_claimed=False,production_sources_modified=False,
        source_pins=file_ref(args.pins),sources_before=before,sources_after=after,sources_unchanged=before==after,
        test_source=file_ref(__file__),fixture_source=file_ref(ROOT/'tests/fixture_mobi047.py'),
        tests_run=result.testsRun,assertions=EvidenceTests.assertions,subcase_count=len(result.subcases),
        test_results=result.rows,subcases=result.subcases,elapsed_seconds=time.monotonic()-started,
        errors=len(result.errors),failures=len(result.failures))
    args.out.mkdir(parents=True,exist_ok=True);path=args.out/'RESULT.json'
    path.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps(file_ref(path),ensure_ascii=False))
    return 0 if report['passed'] else 1

if __name__=='__main__': raise SystemExit(main())
