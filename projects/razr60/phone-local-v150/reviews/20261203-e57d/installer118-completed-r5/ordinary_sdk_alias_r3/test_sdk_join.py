"""Actual full118 installation/ACK consumer replay; no Phone, JVM, lock or effects."""
from pathlib import Path
import ast,copy,hashlib,json,os,sys,types
ROOT=Path(__file__).resolve().parent
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(v):return(json.dumps(v,sort_keys=True,indent=2)+'\n').encode()
def main():
 raw=(ROOT/'SOURCE-MANIFEST.json').read_bytes();manifest=json.loads(raw)
 factory_ref=manifest['files']['bind_recovery_chain118.py'];factory=types.ModuleType('sdk_alias118_test_factory');factory.__file__=factory_ref['path']
 body=Path(factory.__file__).read_bytes();assert(len(body),sha(body))==(factory_ref['bytes'],factory_ref['sha256']);exec(compile(body,factory.__file__,'exec'),factory.__dict__)
 manifest_ref=dict(path=str(ROOT/'SOURCE-MANIFEST.json'),bytes=len(raw),sha256=sha(raw));files=factory.sources(manifest_ref)
 out=ROOT/'host-tests-r1';out.mkdir(mode=0o700)
 denied=[]
 def audit(event,args):
  if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect','socket.connect_ex','fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
   denied.append(event);raise ValueError('HOST original-consumer regression forbids process/Phone/lock/network')
 sys.addaudithook(audit)
 rows=[]
 def ok(name,action,reject=False):
  try:
   value=action()
   if reject:raise AssertionError('negative accepted')
   rows.append(dict(name=name,passed=True));return value
  except (ValueError,RuntimeError,AssertionError)as exc:
   if not reject or str(exc)=='negative accepted':raise
   rows.append(dict(name=name,passed=True,rejected=True,error=str(exc)))
 cb=factory.helper(files);ib=factory.obj(dict(path=str(factory.B/'ctrip115-install118-stage-binding-mobilemodels-r1/BUNDLE.json'),bytes=1862,sha256='3b88b71dc0903a490a3d18df3ddd50285210e4bda9c8846210ed85bf04f5e49e'))
 api=factory.obj(ib['installation_api']);wrapper=factory.source(api['verifier'],'sdk_alias118_test_installer')
 c,o=wrapper.contract().actor_context(api['config']);o.verify_host_code();before=dict(o.__dict__)
 old_raw=factory.read(factory.UNPUBLISHED_CORE_REF);old=factory.source(factory.UNPUBLISHED_CORE_REF,'sdk_alias118_actual_failed_core')
 ok('original_complete_consumer_reproduces_manifest_path_failure',lambda:old.verify_request(old.request()),True)
 template=factory.read(files['binding_core118.py']);values={}
 names={n.targets[0].id for n in ast.parse(template).body if isinstance(n,ast.Assign)and len(n.targets)==1 and isinstance(n.targets[0],ast.Name)and isinstance(n.value,ast.Constant)and n.value.value is None and n.targets[0].id.endswith('_REF')}
 names.add('EXPECTED_IDENTITY')
 for node in ast.parse(old_raw).body:
  if isinstance(node,ast.Assign)and len(node.targets)==1 and isinstance(node.targets[0],ast.Name)and node.targets[0].id in names:values[node.targets[0].id]=ast.literal_eval(node.value)
 assert set(values)==names and all(v is not None for v in values.values())
 handoff=factory.source(files['ordinary118_handoff.py'],'sdk_alias118_template_inverse')
 parent=factory.obj(factory.ACK_AUTHOR_REF)
 handoff.literal_inverse(old_raw,factory.read(parent['files']['binding_core118.py']),values)
 candidate=factory.put(out/'binding_core118_actual_bound.py',factory.bind(template,values))
 core=factory.source(candidate,'sdk_alias118_actual_candidate_core')
 ready=core.obj(core.SDK_READY_REF);compiler=copy.deepcopy(core.SDK_COMPILER_MANIFEST)
 ok('actual_import_and_compiler_full_bytes_join',lambda:core.sdk_manifest_join(ready,compiler))
 for target in ('import','compiler'):
  for field,bad in(('path','/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1/SOURCE-MANIFEST.json'),('sha256','0'*64),('bytes',960323)):
   r=copy.deepcopy(ready);c=copy.deepcopy(compiler);(r['source_manifest'] if target=='import'else c)[field]=bad
   ok(target+'_'+field+'_rejected',lambda r=r,c=c:core.sdk_manifest_join(r,c),True)
 r=copy.deepcopy(ready);r['source_manifest']['extra']=True
 ok('import_extra_ref_field_rejected',lambda:core.sdk_manifest_join(r,compiler),True)
 assert 'current_phone_admission_granted' not in ready and ready['phone_operations']==0
 proof=ok('whole_actual_install_ACK_and_parent115_chain',lambda:core.verify_request(core.request()))
 assert proof['official118_recovery_completed']is True and proof['grants_start_or_input_authority']is False and proof['phone_operations']==0
 ok('whole_same_interpreter_revalidation',lambda:core.verify_request(core.request()))
 assert set(before)==set(o.__dict__) and all(o.__dict__[k]is v for k,v in before.items())
 factory.read(factory.UNPUBLISHED_CORE_REF);assert {p.name for p in Path(factory.UNPUBLISHED_CORE_REF['path']).parent.iterdir()}=={'binding_core118.py'}
 proof_ref=factory.put(out/'COMPLETE-PROOF.json',proof)
 result=factory.put(out/'RESULT.json',dict(schema='hepta.official118.sdk-manifest-alias-actual-host-regression.v1',passed=True,cases=rows,case_count=len(rows),
  source_manifest=manifest_ref,candidate=candidate,actual_compiler=compiler,actual_import=ready['source_manifest'],actual_sdk_ready=core.SDK_READY_REF,
  producer_host_ready=factory.obj(manifest['derivation'])['producer_host_ready'],proof=proof_ref,original_failed_prefix_preserved=True,
  original_actor_changed=False,phone_operations=0,production_java_invocations=0,denied_effect_attempts=denied))
 assert denied==[]
 print(json.dumps(dict(passed=True,case_count=len(rows),result=result,phone_operations=0),sort_keys=True))
if __name__=='__main__':main()
