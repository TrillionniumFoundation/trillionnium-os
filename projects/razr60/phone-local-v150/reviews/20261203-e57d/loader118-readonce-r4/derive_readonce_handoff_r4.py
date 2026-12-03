"""Create an independent complete118 HOST handoff; no phone or existing writes.

Original19 author files and32 actor files remain intact. The original core's
verify_request body is byte-identical except its name. Only that pure metadata
entry is wrapped in the reviewed complete-read replay. Its result must remain
the exact original baseline proof. This producer does not create READY: the
separate actual-source roundtrip publishes it only after successful validation.
"""
from pathlib import Path
import ast, copy, hashlib, json, os, stat, sys, types

B=Path('/home/qq/hepta-razr-root1876-20261129')
OLD=B/'ordinary118-completed-mobilemodels-r1'
OUT=B/'ordinary118-readonce-e57dd0181fd1-20261203-r4'
AUTHOR=B/'ordinary118-readonce-author-e57dd0181fd1-20261203-r4'
BASE=dict(path=str(OLD/'HANDOFF-BINDING.json'),bytes=2358,
 sha256='507d72c82d63a84037dc6ecface31edddfeabec8d0248db6692a986e072b2ddf')
OLD_LOADER=dict(path=str(OLD/'ordinary118_handoff.py'),bytes=13090,
 sha256='80e11fc31305da36735442f226d9c9f9fb19ad5f6adbef4b76da78ac52ae94de')
OLD_AUTHOR=dict(path=str(B/'ctrip115-recovery118-author-mobilemodels-r3/SOURCE-MANIFEST.json'),bytes=5464,
 sha256='6da7cad3dd8056bc9093509ab317d86abdb8fd035fd621dfeca2ecdc9c53fe12')
OLD_READY=dict(path=str(OLD/'READY.json'),bytes=4325,
 sha256='c5b9317a5b88bbd879cd77e263df9b3f65750c6b914fead906e61f2e43cb3766')
ATTRS=('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')

def need(ok,message):
 if not ok:raise ValueError(message)
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def read(row):
 need(type(row)is dict and set(row)=={'path','bytes','sha256'},'closed input ref')
 p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 need(p.is_absolute() and p.resolve()==p and B in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1
  and all(getattr(a,k)==getattr(z,k)for k in ATTRS) and (len(raw),sha(raw))==(row['bytes'],row['sha256']),
  'complete original source/ref changed')
 return raw
def put(root,name,value):
 raw=value if type(value)is bytes else encoded(value);p=root/name
 fd=os.open(p,os.O_WRONLY|os.O_CREAT|os.O_EXCL|os.O_NOFOLLOW,0o600)
 with os.fdopen(fd,'wb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
 need(p.read_bytes()==raw,'complete create-only readback')
 return dict(path=str(p),bytes=len(raw),sha256=sha(raw))
def assignment(text,name,value):
 found=[n for n in ast.parse(text).body if isinstance(n,ast.Assign)and len(n.targets)==1
        and isinstance(n.targets[0],ast.Name)and n.targets[0].id==name]
 need(len(found)==1,'one exact metadata assignment '+name)
 old=ast.get_source_segment(text,found[0]);new=name+'='+repr(value)
 need(text.count(old)==1,'unique metadata source');return text.replace(old,new,1)

payload=json.load(sys.stdin)
need(type(payload)is dict and set(payload)=={'schema','cache_source','cache_sha256'},'closed reviewed cache input')
need(payload['schema']=='hepta.readonce-handoff-derivation-input.v1','derivation input schema')
cache=payload['cache_source'].encode();need(sha(cache)==payload['cache_sha256'],'whole reviewed replay source')
ast.parse(cache)
original_binding=json.loads(read(BASE));original_author=json.loads(read(OLD_AUTHOR));original_ready=json.loads(read(OLD_READY))
need(original_ready['binding']==BASE and original_ready['loader']==OLD_LOADER and original_ready['passed']is True,
     'the one real completed118 handoff')
read(OLD_LOADER);read(original_author['derivation'])
original_sources={name:read(row)for name,row in original_author['files'].items()}
need(set(original_sources)=={'bind_recovery118.py','bind_recovery_chain118.py','binding_core118.py','completion118.py',
 'context118.py','epoch_install118.py','gate118.py','history_access118.py','installation_stage118.py','ordinary118_handoff.py',
 'ordinary_ack_stage118.py','ordinary_install_binding118.py','prepare_ack_stage118.py','prepare_install_stage118.py',
 'protocol118.py','recovery_ui118.py','run_completion118.py','verify_completion118.py','verify_installation118_host.py'},
 'complete original19 author membership')
bound_core=read(original_binding['core']);original_epoch=read(original_binding['epoch'])
original_ordinary=read(original_binding['ordinary_binding_module'])
request=json.loads(read(original_binding['request']));baseline=json.loads(read(original_binding['baseline']))
need(baseline['verification']['official118_recovery_completed']is True,'actual original official completion')
need(not OUT.exists() and not AUTHOR.exists(),'new export only; reconcile any previous attempt')
os.umask(0o077);AUTHOR.mkdir(mode=0o700);OUT.mkdir(mode=0o700)
source_paths=[str(OUT/'binding_core118_readonce.py'),str(OUT/'ordinary118_handoff.py'),
 str(AUTHOR/'SOURCE-MANIFEST.json'),str(AUTHOR/'SOURCE-DERIVATION.json'),str(AUTHOR/'binding_core118.py'),
 str(AUTHOR/'ordinary118_handoff.py'),str(AUTHOR/'complete_read_replay.py'),
 original_binding['core']['path'],OLD_LOADER['path'],OLD_AUTHOR['path']]
wrapper='''

_READ_REPLAY=None
_READ_REPLAY_SOURCE_PATHS=__SOURCE_PATHS__

def verify_request(value):
 global _READ_REPLAY
 # Original binding checks run before every hit; bool/int remain distinct.
 need(type(EXPECTED_IDENTITY) is dict and all(type(v) is dict for k,v in request().items() if k!='schema'),
  'UNBOUND actual118 installation, complete SDK and official Clear/ACK stages')
 same(value,request(),'one exact118 installation and official recovery request')
 if _READ_REPLAY is None:
  roots=(R,Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1'),
         Path('/usr/lib/python3.14'),Path('/usr/lib/python3/dist-packages/PIL'))
  _READ_REPLAY=_CompleteReadReplay(roots,same,_READ_REPLAY_SOURCE_PATHS)
 return _READ_REPLAY.run(value,_verify_request_uncached)
'''.replace('__SOURCE_PATHS__',repr(tuple(source_paths)))
def core_transform(raw):
 text=raw.decode();old='def verify_request(value):';new='def _verify_request_uncached(value):'
 need(text.count(old)==1 and new not in text,'one original complete pure core verifier')
 out=text.replace(old,new,1)+'\n\n# BEGIN exact reviewed complete-read replay source\n'+cache.decode()+\
 '\n# END exact reviewed complete-read replay source\n'+wrapper
 # Full inverse, including the entire old module, not only an AST selection.
 suffix='\n\n# BEGIN exact reviewed complete-read replay source\n'+cache.decode()+\
 '\n# END exact reviewed complete-read replay source\n'+wrapper
 need(out.endswith(suffix),'exact full appended module')
 inverse=out[:-len(suffix)].replace(new,old,1)
 need(inverse==text,'complete original core inverse')
 ast.parse(out);return out.encode()
template_core=core_transform(original_sources['binding_core118.py'])
loader_template=original_sources['ordinary118_handoff.py'].decode()
old_root="ROOT=B/'ordinary118-completed-mobilemodels-r1'"
new_root="ROOT=B/'ordinary118-readonce-e57dd0181fd1-20261203-r4'"
need(loader_template.count(old_root)==1,'one complete loader root seam')
loader_template=loader_template.replace(old_root,new_root,1)
need(loader_template.replace(new_root,old_root,1).encode()==original_sources['ordinary118_handoff.py'],
 'complete old loader inverse, every authority/Phone/live gate unchanged')
templates=dict(original_sources);templates['binding_core118.py']=template_core
templates['ordinary118_handoff.py']=loader_template.encode()
files={name:put(AUTHOR,name,raw)for name,raw in templates.items()}
cache_ref=put(AUTHOR,'complete_read_replay.py',cache)
new_bound=assignment(bound_core.decode(),'READ_HELPER_REF',files['context118.py']).encode()
new_bound=core_transform(new_bound)
# Verify the same original literal inverse mechanism against the complete new
# unbound template, including every original request/identity constant.
helper=types.ModuleType('readonce_pure_source_inverse');helper.__file__=str(AUTHOR/'ordinary118_handoff.py')
exec(compile(loader_template,helper.__file__,'exec'),helper.__dict__)
helper.literal_inverse(new_bound,template_core,helper.core_values(request,baseline['identity'],files['context118.py']))
core_ref=put(OUT,'binding_core118_readonce.py',new_bound)
derivation=put(AUTHOR,'SOURCE-DERIVATION.json',dict(schema='hepta.ordinary118.complete-read-replay-derivation.v1',
 original_author=OLD_AUTHOR,original_loader=OLD_LOADER,original_binding=BASE,original_ready=OLD_READY,
 original_core=original_binding['core'],new_core=core_ref,cache_source=cache_ref,
 original_19_source_rows=original_author['files'],derived_19_source_rows=files,
 unchanged_author_members=[name for name in sorted(files)if templates[name]==original_sources[name]],
 core_change='rename original full verifier only; append exact reviewed replay source and closed wrapper',
 core_full_inverse_equal=True,loader_root_full_inverse_equal=True,all_original_verifier_body_bytes_preserved=True,
 same_byte_read_helper_alias=dict(original=original_author['files']['context118.py'],copy=files['context118.py']),
 original_Phone_UI_TTL_functions_changed=False,original_sealed_files_modified=False,
 current_install_binding_preserved=original_binding['current_install_binding'],phone_operations=0,
 grants_start_or_input_authority=False))
author_ref=put(AUTHOR,'SOURCE-MANIFEST.json',dict(schema='hepta.recovery118.author-source-freeze.v1',
 frozen=True,source_root=str(AUTHOR),files=files,derivation=derivation,phone_operations=0))
binding=copy.deepcopy(original_binding);binding['root']=str(OUT);binding['core']=core_ref
binding_ref=put(OUT,'HANDOFF-BINDING.json',binding)
actual_loader=assignment(loader_template,'BOUND_BINDING_REF',binding_ref)
actual_loader=assignment(actual_loader,'AUTHOR_MANIFEST_REF',author_ref)
helper.literal_inverse(actual_loader.encode(),loader_template.encode(),
 dict(BOUND_BINDING_REF=binding_ref,AUTHOR_MANIFEST_REF=author_ref))
loader_ref=put(OUT,'ordinary118_handoff.py',actual_loader.encode())
for row in (OLD_LOADER,BASE,OLD_AUTHOR,OLD_READY,original_binding['core'],original_binding['epoch'],
            original_binding['ordinary_binding_module']):read(row)
for row in original_author['files'].values():read(row)
result=put(OUT,'SOURCE-RESULT.json',dict(schema='hepta.ordinary118.readonce-source-export.v1',passed=True,
 loader=loader_ref,binding=binding_ref,author=author_ref,source_derivation=derivation,
 old_ready=OLD_READY,cache_source=cache_ref,core=core_ref,phone_operations=0,
 actual_handoff_executed=False,READY_created=False,old_sealed_sources_unchanged=True,
 original_Phone_UI_TTL_functions_changed=False,grants_start_or_input_authority=False))
print(json.dumps(dict(passed=True,result=result,loader=loader_ref,binding=binding_ref,author=author_ref),sort_keys=True))
