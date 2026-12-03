"""Create-only HOST factory; requires the real completed118 READY.

No installation, Clear, ACK, preference edit, Phone construction or live claim
occurs here. The complete old19 recovery sources and old32 ordinary sources
are verified and left unchanged. Root alone executes the resulting actor.
"""
from pathlib import Path
import hashlib,json,os,stat,sys,types
INPUT_REF=None
AUTHOR_LOADER_REF=None

def raw_ref(row):
    if not(type(row)is dict and set(row)=={'path','bytes','sha256'}):raise ValueError('UNBOUND exact factory input')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
      and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
      and all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('complete immutable factory reference changed')
    return raw

def main():
    if sys.argv[1:]:raise ValueError('only the one explicit metadata-bound factory request')
    helper=types.ModuleType('business118_factory_contract');helper.__file__=AUTHOR_LOADER_REF['path']
    exec(compile(raw_ref(AUTHOR_LOADER_REF),helper.__file__,'exec'),helper.__dict__)
    h=helper;request=h.decode(raw_ref(INPUT_REF))
    h.same(set(request),{'schema','parent_ready','author'},'closed create-only business factory input')
    h.same(request['schema'],'hepta.ordinary118.business-export-input.v1','business factory request')
    manifest=h.author(request['author']);files=manifest['files']
    h.same(files['business118_loader.py'],AUTHOR_LOADER_REF,'same complete contract source')
    h.same(h.regular(Path(__file__).resolve()),h.bind_literals(h.read(files['bind_business118.py']),
      dict(INPUT_REF=INPUT_REF,AUTHOR_LOADER_REF=AUTHOR_LOADER_REF)),'complete metadata-only factory inverse')
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
          'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise ValueError('business HOST factory forbids process/network/Phone/operation-lock effects')
    sys.addaudithook(audit)
    ready=h.obj(request['parent_ready']);parent_loader=h.source(ready['loader'],'business118_factory_completed_parent')
    parent=parent_loader.load_business_actor(Path(ready['binding']['path']))
    ready,parent_binding,identity=h.parent_context(request['parent_ready'],parent)
    choice_source=h.scopes(h.PROOFS);derive=h.source(files['derive_business118.py'],'business118_factory_deriver')
    choice_raw,choice_proof=derive.choice(h.read(choice_source))
    actor_raw,actor_proof=derive.actor(h.regular(h.ACTOR_ROOT/'ordinary_vd.py'),identity,parent_binding['current_install_binding'])
    out=h.ROOT
    h.need(out.is_absolute() and out.resolve()==out and out.parent==h.B and out.parent.is_dir()
      and not out.exists() and not out.is_symlink(),'new exact independent export directory; reconcile an existing epoch')
    out.mkdir(mode=0o700)
    def put(name,value):
        p=out/name;raw=value if type(value)is bytes else h.encoded(value)
        fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
        with os.fdopen(fd,'wb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
        h.same(h.regular(p),raw,'complete exclusive business member readback')
        return dict(path=str(p),bytes=len(raw),sha256=h.sha(raw))
    choice=put('automatic_choice118_business.py',choice_raw);actor=put('ordinary118_business_actor.py',actor_raw)
    cp=put('CHOICE-DERIVATION.json',choice_proof);ap=put('ACTOR-DERIVATION.json',actor_proof)
    binding=put('BUSINESS-BINDING.json',dict(schema='hepta.ordinary118.business-binding.v1',ready=True,version_code=118,
      parent_ready=request['parent_ready'],author=request['author'],scope_proofs=h.PROOFS,actor=actor,choice=choice,
      actor_derivation=ap,choice_derivation=cp,phone_operations=0,grants_start_or_input_authority=False))
    loader=put('business118_loader.py',h.bind_literals(h.read(files['business118_loader.py']),
      dict(BOUND_BINDING_REF=binding,AUTHOR_MANIFEST_REF=request['author'])))
    loaded=h.source(loader,'business118_factory_actual_export')
    business=loaded.load_business_actor(Path(binding['path']),parent)
    h.need(loaded.load_business_actor(Path(binding['path']),parent)is business,'same exact cached export after complete revalidation')
    h.same(denied,[],'no forbidden capability attempted while building or loading business export')
    result=put('EXPORT.json',dict(schema='hepta.ordinary118.business-export.v1',passed=True,loader=loader,binding=binding,
      parent_ready=request['parent_ready'],source_manifest=request['author'],source_derivation=dict(actor=ap,choice=cp),
      scope_proofs=h.PROOFS,proof=business._business118_export_proof,phone_operations=0,Phone_constructed=False,
      operation_locks=0,denied_effect_attempts=denied,original_parent_globals_changed=False,original_Phone_patched=False,
      current_idle_verified=False,grants_start_or_input_authority=False,business_qualified=False))
    print(json.dumps(dict(passed=True,phone_operations=0,result=result),sort_keys=True));return 0

if __name__=='__main__':raise SystemExit(main())
