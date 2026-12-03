"""Focused pure-HOST refusal and proof-isolation checks; no phone fixture."""
from pathlib import Path
import copy, hashlib, importlib.util, json, os, tempfile
from complete_read_replay import _CompleteReadReplay

def same(a,b,message):
    if type(a)is not type(b):raise ValueError(message+': type')
    if type(a)is dict:
        if set(a)!=set(b):raise ValueError(message+': keys')
        for k in a:same(a[k],b[k],message+'.'+k)
    elif type(a)in(list,tuple):
        if len(a)!=len(b):raise ValueError(message+': length')
        for x,y in zip(a,b):same(x,y,message)
    elif a!=b:raise ValueError(message)

cases=[]

def check(name,fn):
    fn();cases.append(name)

def refused(fn,contains=None):
    try:fn()
    except (ValueError,FileNotFoundError,OSError)as e:
        if contains is not None and contains not in str(e):raise AssertionError(str(e))
        return
    raise AssertionError('expected refusal')

with tempfile.TemporaryDirectory(prefix='hepta-read-replay-tests-')as td:
    root=Path(td).resolve()
    def fixture(name, failing=False, mutate=False):
        d=root/name;d.mkdir(mode=0o700)
        source=d/'source.py';source.write_bytes(b'original verifier source\n')
        original=d/'evidence.json';original.write_bytes(b'{"value":7}\n')
        counter={'calls':0};request={'schema':'fixture-only','integer':1,'nested':[True,None]}
        def original_verifier(value):
            counter['calls']+=1
            raw=original.read_bytes()
            same(json.loads(raw),{'value':7},'original full schema')
            list(d.iterdir())
            if mutate:value['integer']=2
            if failing:raise ValueError('original verifier refusal')
            return {'schema':'fixture-proof','verified':True,'payload':[{'value':7}],
                    'input_sha256':hashlib.sha256(raw).hexdigest(),'grants_start_or_input_authority':False}
        c=_CompleteReadReplay((root,),same,(source,))
        return c,request,original_verifier,counter,d,original,source

    def success():
        c,v,f,n,*_=fixture('success');a=c.run(v,f);b=c.run(copy.deepcopy(v),f)
        same(a,b,'full cached proof');assert n['calls']==1
        s=c.audit_summary();assert len(s['calls'])==2 and all(x['whole_file_reads']==2 for x in s['calls'])
        assert s['calls'][1]['whole_bytes_rehashed']==sum(row['bytes']for row in s['files'])
    check('same-process hit rereads every full original and runs original verifier once',success)

    def proof_pollution():
        c,v,f,n,*_=fixture('proof');a=c.run(v,f);a['payload'][0]['value']=999;a['verified']=False
        b=c.run(v,f);assert b['payload'][0]['value']==7 and b['verified']is True and n['calls']==1
        report=c.audit_summary();report['files'][0]['sha256']='0'*64
        assert c.run(v,f)==b
    check('returned proof and audit deep copies cannot mutate stored evidence',proof_pollution)

    def bool_request():
        c,v,f,n,*_=fixture('bool');c.run(v,f);bad=copy.deepcopy(v);bad['integer']=True
        refused(lambda:c.run(bad,f),'type');assert n['calls']==1 and not c.audit_summary()['has_verified_cache']
    check('bool is rejected where exact integer request was frozen',bool_request)

    def request_change():
        c,v,f,n,*_=fixture('request');c.run(v,f);v['nested'].append(False)
        refused(lambda:c.run(v,f),'length');assert n['calls']==1
    check('caller mutation of request is rejected',request_change)

    def failed_initial():
        c,v,f,n,*_=fixture('failed',failing=True)
        refused(lambda:c.run(v,f),'original verifier refusal');refused(lambda:c.run(v,f),'original verifier refusal')
        assert n['calls']==2 and not c.audit_summary()['has_verified_cache']
    check('failed original verification is never cached',failed_initial)

    def verifier_changes_request():
        c,v,f,n,*_=fixture('mutated',mutate=True)
        refused(lambda:c.run(v,f),'did not alter');assert not c.audit_summary()['has_verified_cache']
    check('original verifier may not mutate frozen request',verifier_changes_request)

    def changed_bytes():
        c,v,f,n,d,p,s=fixture('bytes');c.run(v,f);old=p.stat();p.write_bytes(b'{"value":8}\n')
        os.utime(p,ns=(old.st_atime_ns,old.st_mtime_ns))
        refused(lambda:c.run(v,f),'descriptor changed');assert n['calls']==1
    check('same-length evidence changed with restored mtime is rejected',changed_bytes)

    def sha_even_with_current_stat():
        c,v,f,n,d,p,s=fixture('sha');c.run(v,f);oldhash=next(x['sha256']for x in c.audit_summary()['files']if x['path']==str(p))
        p.write_bytes(b'{"value":8}\n')
        refused(lambda:c._whole_file(str(p),c._file_identity(str(p)),oldhash),'SHA256 changed')
    check('whole-reader rejects byte tampering even given the current exact descriptor',sha_even_with_current_stat)

    def source_change():
        c,v,f,n,d,p,s=fixture('source');c.run(v,f);s.write_bytes(b'changed verifier source\n')
        refused(lambda:c.run(v,f),'descriptor changed')
    check('complete original verifier source is an enforced input',source_change)

    def membership_change():
        c,v,f,n,d,p,s=fixture('membership');c.run(v,f);(d/'.extra').write_bytes(b'extra')
        refused(lambda:c.run(v,f),'membership or identity changed')
    check('hidden extra directory member is rejected',membership_change)

    def replaced_inode():
        c,v,f,n,d,p,s=fixture('inode');c.run(v,f);raw=p.read_bytes();p.unlink();p.write_bytes(raw)
        refused(lambda:c.run(v,f))
    check('same-byte replacement inode is rejected',replaced_inode)

    def hard_link():
        c,v,f,n,d,p,s=fixture('hardlink');c.run(v,f);os.link(p,root/'new-hardlink')
        refused(lambda:c.run(v,f),'descriptor changed')
    check('new hard link is rejected',hard_link)

    def symlink():
        c,v,f,n,d,p,s=fixture('symlink');c.run(v,f);target=root/'symlink-target';target.write_bytes(p.read_bytes());p.unlink();p.symlink_to(target)
        refused(lambda:c.run(v,f))
    check('symlink substitution is rejected',symlink)

    def process_identity():
        c,v,f,n,*_=fixture('process');c.run(v,f);c._pid-=1
        refused(lambda:c.run(v,f),'process or thread')
    check('cache cannot be inherited as authority by a different process',process_identity)

    def writes():
        c,v,f,n,d,p,s=fixture('write')
        def writer(value):p.write_bytes(b'bad');return {}
        refused(lambda:c.run(v,writer),'read-only');assert p.read_bytes()==b'{"value":7}\n'
    check('initial verifier writes are refused before the write effect',writes)

    def fd_read():
        c,v,f,n,d,p,s=fixture('fd')
        def fd_original(value):
            n['calls']+=1;fd=os.open(p,os.O_RDONLY|os.O_NOFOLLOW)
            with os.fdopen(fd,'rb')as stream:raw=stream.read()
            return {'schema':'fixture-fd','raw_sha256':hashlib.sha256(raw).hexdigest()}
        assert c.run(v,fd_original)==c.run(v,fd_original) and n['calls']==1
    check('fdopen is allowed only for the same previously observed read-only file identity',fd_read)

    def swallowed_write():
        c,v,f,n,d,p,s=fixture('swallowed-write')
        def swallowing(value):
            result=f(value)
            try:p.write_bytes(b'bad')
            except Exception:pass
            return result
        refused(lambda:c.run(v,swallowing),'swallowed');assert not c.audit_summary()['has_verified_cache']
        assert p.read_bytes()==b'{"value":7}\n'
    check('a swallowed audit refusal is latched and cannot publish a cache',swallowed_write)

    def swallowed_missing_read():
        c,v,f,n,d,p,s=fixture('missing-read')
        def swallowing(value):
            result=f(value)
            try:(root/'missing-unrecorded-by-open').read_bytes()
            except Exception:pass
            return result
        refused(lambda:c.run(v,swallowing),'swallowed');assert not c.audit_summary()['has_verified_cache']
    check('a caught failed open cannot silently disappear from the dependency set',swallowed_missing_read)

    def absence_predicate():
        c,v,f,n,d,p,s=fixture('absence');missing=root/'stat-only-missing'
        def with_predicate(value):
            result=f(value);result['optional_exists']=missing.exists();return result
        a=c.run(v,with_predicate);assert a['optional_exists']is False
        assert c.run(v,with_predicate)==a and n['calls']==1
        assert any(x['path']==str(missing)for x in c.audit_summary()['filesystem_predicates'])
        missing.write_bytes(b'now exists')
        refused(lambda:c.run(v,with_predicate),'predicate or explicit absence changed')
    check('stat-only absence outside every enumerated directory is recorded and rechecked',absence_predicate)

    def stat_only_descriptor():
        c,v,f,n,d,p,s=fixture('stat-only');other=root/'only-stat-file';other.write_bytes(b'a')
        def with_predicate(value):
            result=f(value);result['size']=other.lstat().st_size;return result
        a=c.run(v,with_predicate);assert a['size']==1
        assert all(x['path']!=str(other)for x in c.audit_summary()['files'])
        other.write_bytes(b'changed')
        refused(lambda:c.run(v,with_predicate),'predicate or explicit absence changed')
    check('stat-only descriptor dependencies do not rely on the open set',stat_only_descriptor)

    def atime_only():
        c,v,f,n,d,p,s=fixture('atime');other=root/'only-atime-file';other.write_bytes(b'a')
        def with_predicate(value):
            result=f(value);result['size']=other.lstat().st_size;return result
        c.run(v,with_predicate)
        # Full-file reads may naturally update atime; no original descriptor
        # guard compares atime. This assertion checks the stored projection.
        assert 'st_atime_ns' not in c._ATTRS and 'st_atime' not in c._ATTRS
        assert c.run(v,with_predicate)['size']==1 and n['calls']==1
    check('stat projection uses original identity fields without atime',atime_only)

    def monitor_restored():
        import sys
        before=[sys.monitoring.get_tool(i)for i in range(6)]
        c,v,f,n,*_=fixture('monitor-cleanup',failing=True)
        refused(lambda:c.run(v,f),'original verifier refusal')
        assert [sys.monitoring.get_tool(i)for i in range(6)]==before
        assert c._monitor_id is None and c._active is False
    check('public monitoring slot and callbacks are restored on original failure',monitor_restored)

    def all_real_predicates():
        c,v,f,n,d,p,s=fixture('all-predicates');absent=root/'all-predicates-absent'
        def all_actual(value):
            result=f(value)
            assert d.is_dir() and p.is_file() and not p.is_symlink() and p.exists()
            assert p.stat().st_size==p.lstat().st_size and p.resolve(strict=True)==p
            assert os.path.isdir(d) and os.path.isfile(p) and not os.path.islink(p)
            assert os.path.exists(p) and not os.path.exists(absent)
            assert os.path.realpath(p,strict=True)==str(p)
            assert not absent.exists() and not absent.is_dir() and not absent.is_file() and not absent.is_symlink()
            return result
        a=c.run(v,all_actual);assert c.run(v,all_actual)==a and n['calls']==1
        observed={x['operation']for x in c.audit_summary()['filesystem_predicates']}
        assert {'pathlib.stat','pathlib.lstat','pathlib.exists','pathlib.is_dir','pathlib.is_file',
                'pathlib.is_symlink','pathlib.resolve','os.path.isdir','os.path.isfile','os.path.islink',
                'os.path.exists','os.path.realpath'}<=observed
    check('all real stdlib predicate signatures and nested calls are observed and replayed',all_real_predicates)

    def import_stat():
        import importlib._bootstrap_external as external
        c,v,f,n,d,p,s=fixture('import-stat');missing=root/'missing-import-candidate'
        def imported(value):
            result=f(value);result['size']=external._path_stat(p).st_size
            try:external._path_stat(missing)
            except FileNotFoundError:result['optional_absent']=True
            return result
        first=c.run(v,imported);assert c.run(v,imported)==first and n['calls']==1
        assert any(x['operation']=='importlib._path_stat'and x['path']==str(missing)
                   for x in c.audit_summary()['filesystem_predicates'])
        missing.write_bytes(b'new')
        refused(lambda:c.run(v,imported),'predicate or explicit absence changed')
    check('actual import resolver stat and candidate absence are complete dependencies',import_stat)

    def foreign_monitor_owner():
        import sys
        c,v,f,n,d,p,s=fixture('foreign-owner');m=sys.monitoring;foreign=[]
        def original(value):
            result=f(value);identifier=c._monitor_id
            for code in c._predicate_codes:m.set_local_events(identifier,code,0)
            m.set_events(identifier,0);m.free_tool_id(identifier)
            m.use_tool_id(identifier,'independent-test-monitor-owner');foreign.append(identifier)
            m.register_callback(identifier,m.events.PY_RETURN,lambda *args:None)
            m.set_events(identifier,m.events.PY_RETURN)
            return result
        try:
            refused(lambda:c.run(v,original),'ownership changed')
            assert not c.audit_summary()['has_verified_cache'] and c._monitor_id is None
            assert len(foreign)==1 and m.get_tool(foreign[0])=='independent-test-monitor-owner'
            assert m.get_events(foreign[0])==m.events.PY_RETURN
        finally:
            if foreign:
                identifier=foreign[0]
                assert m.get_tool(identifier)=='independent-test-monitor-owner'
                m.set_events(identifier,0);m.register_callback(identifier,m.events.PY_RETURN,None);m.free_tool_id(identifier)
    check('lost observer ownership refuses the cache without clearing another owners slot',foreign_monitor_owner)

print(json.dumps({'schema':'hepta.complete-read-replay-host-tests.v1','passed':True,'cases':len(cases),
                  'case_names':cases,'phone_operations':0,'real_phone_data_used':False},ensure_ascii=False,indent=2))
