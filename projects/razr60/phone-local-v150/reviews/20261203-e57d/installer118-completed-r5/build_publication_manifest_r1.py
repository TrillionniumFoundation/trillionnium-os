"""Enumerate the reviewed full sources and HOST-only evidence for root CAS publication."""
from pathlib import Path
import ast,hashlib,json,stat
R=Path(__file__).resolve().parent
def sha(b):return hashlib.sha256(b).hexdigest()
def main():
 names=['CHECKPOINT-r5.json','PUBLICATION-NOTES-r1.md','build_publication_manifest_r1.py']
 for folder in ('ack_consumer_r2','ordinary_sdk_alias_r3'):
  names += [str(p.relative_to(R))for p in sorted((R/folder/'source').glob('*.py'))]
  assert len(list((R/folder/'source').glob('*.py')))==19
  names += [folder+'/'+n for n in ('SOURCE-MANIFEST.json','SOURCE-DERIVATION.json','build_candidate.py','factory_lineage.py.txt','evidence/RESULT.json')]
 names += ['ack_consumer_r2/'+n for n in ('test_typed_originals.py','typed_original_archive_rows.py.txt')]
 names += ['ordinary_sdk_alias_r3/'+n for n in ('test_sdk_join.py','sdk_manifest_join.py.txt','FAILED-READY-r2.stderr','evidence/FAILED-READY-r2.stderr')]
 names += ['business_export_r4/'+n for n in ('bind_business118.py','business118_loader.py','derive_business118.py','test_business118.py','prepare_actual_export.py','SOURCE-MANIFEST.json','evidence/RESULT.json','evidence/ACTOR-DERIVATION.json','evidence/CHOICE-DERIVATION.json')]
 names += ['managed_notes_candidate/'+n for n in ('ManagedNotes118ScopeSdk.java','build_candidate.py','notes118_scope.txt','run_host.py','test_notes118_scope.py','candidate-r1/DERIVATION.json','candidate-r1/automatic_choice118_notes.py','candidate-r1/automatic_choice_original.py','actual-r1/RESULT.json','actual-r1/SCOPE-RESULT.json','actual-r1/SDK-RESULT.json')]
 assert len(names)==len(set(names))
 rows=[]
 for name in sorted(names):
  p=R/name;s=p.lstat();assert p.resolve()==p and stat.S_ISREG(s.st_mode)and s.st_nlink==1
  raw=p.read_bytes();assert 0<len(raw)<=2*1024*1024
  if p.suffix=='.py':ast.parse(raw)
  if p.suffix=='.json':json.loads(raw)
  rows.append(dict(relative_path=name,local_path=str(p),bytes=len(raw),sha256=sha(raw)))
 artifact=dict(schema='hepta.118.source-and-HOST-evidence-publication.v1',phone_operations=0,
  complete_files=len(rows),total_bytes=sum(r['bytes']for r in rows),files=rows,
  complete19_r2_and_r3=True,complete4_business_author=True,original_frozen_sources_modified=False,
  original_phone_archives_included=False,screenshots_included=False,private_preferences_included=False,
  retained_claim_nonces_included=False,signing_secrets_included=False,model_weights_included=False,
  git_update_performed=False,device_business_e2e_claimed=False)
 out=R/'PUBLICATION-MANIFEST-r1.json';assert not out.exists();raw=(json.dumps(artifact,sort_keys=True,indent=2)+'\n').encode();out.write_bytes(raw)
 print(json.dumps(dict(path=str(out),bytes=len(raw),sha256=sha(raw),files=len(rows),total_bytes=artifact['total_bytes']),sort_keys=True))
if __name__=='__main__':main()
