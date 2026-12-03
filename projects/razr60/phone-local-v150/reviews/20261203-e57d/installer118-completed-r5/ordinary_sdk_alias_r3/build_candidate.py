"""Derive the fixed actual SDK-copy join and preserve the failed READY prefix."""
from pathlib import Path
import ast,hashlib,json
ROOT=Path(__file__).resolve().parent
PARENT=ROOT.parent/'ack_consumer_r2'
HOST=Path('/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r3')
BASE=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r2/SOURCE-MANIFEST.json',bytes=5464,sha256='258f34f17cf4756cbb6e2cfb82e4a24b68e53b2e8ec329f53956beda6c480a95')
PARTIAL=dict(path='/home/qq/hepta-razr-root1876-20261129/ordinary118-completed-mobilemodels-r1/binding_core118.py',bytes=18233,sha256='58a3279e9f5e0d7a2c4b949d738b1d5395b4f11b7509c355dd5a980043430b37')
PRODUCER=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-blocked117-to118-mobilemodels-r1/bound-r1/HOST-READY118.json',bytes=312244,sha256='a1d97747b0d5719a0b3345676667c36c75a25d194496340985a35187a06a056a')
def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(value):return(json.dumps(value,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def ref(name,raw):return dict(path=str(HOST/name),bytes=len(raw),sha256=sha(raw))
def once(text,old,new):assert text.count(old)==1,(old[:100],text.count(old));return text.replace(old,new,1)
def replace(text,old,new,edits):text=once(text,old,new);edits.append(dict(old=old,new=new));return text
def function(text,name,transform,edits):
 nodes=[n for n in ast.parse(text).body if isinstance(n,ast.FunctionDef)and n.name==name];assert len(nodes)==1
 old=ast.get_source_segment(text,nodes[0]);new=transform(old);assert new!=old;return replace(text,old,new,edits)
def main():
 raw=(PARENT/'SOURCE-MANIFEST.json').read_bytes();assert(len(raw),sha(raw))==(BASE['bytes'],BASE['sha256']);base=json.loads(raw)
 source=ROOT/'source';source.mkdir();assert not list(source.iterdir())
 refs={};changes={};unchanged={}
 for name,row in base['files'].items():
  raw=(PARENT/'source'/name).read_bytes();assert(len(raw),sha(raw))==(row['bytes'],row['sha256']);text=raw.decode();edits=[]
  if name=='binding_core118.py':
   addition=(ROOT/'sdk_manifest_join.py.txt').read_text()
   text=replace(text,'\ndef projection(proof,recovery,value,shared,parent):','\n'+addition+'\ndef projection(proof,recovery,value,shared,parent):',edits)
   def project(s):
    s=once(s,"source_manifest=value['source_manifest'],production_classes=1248,jar_member_count=1248,host_entry_classes=0,",
     "source_manifest=sdk_manifest_join(ready,value['source_manifest']),production_classes=1248,jar_member_count=1248,host_entry_classes=0,")
    return once(s,"phone_operations=0,current_phone_admission_granted=False),'complete actual118 production-only SDK import')",
     "phone_operations=0),'complete actual118 production-only SDK import')")
   text=function(text,'projection',project,edits)
  elif name=='bind_recovery_chain118.py':
   def ordinary(s):
    s=once(s,"same(ab['author'],author,'same reviewed author source')","same(ab['author'],ACK_AUTHOR_REF,'same actual successful typed-ACK source')")
    s=once(s,'out=directory(handoff.ROOT)','out=resume_unpublished_ordinary(handoff.ROOT)')
    return once(s,"core_ref=put(out/'binding_core118.py'","core_ref=put(out/'binding_core118_manifest_r3.py'")
   text=function(text,'ordinary',ordinary,edits)
   text=function(text,'main',lambda s:once(s,"need(phase in('ack-driver','ack-stage','ordinary'),'HOST completion phases only')",
    "need(phase=='ordinary','final HOST identity continuation only')"),edits)
   text=function(text,'require_ack_source_lineage',lambda s:(ROOT/'factory_lineage.py.txt').read_text().strip(),edits)
  result=text.encode();ast.parse(text);inverse=text
  for e in reversed(edits):inverse=once(inverse,e['new'],e['old'])
  assert inverse.encode()==raw
  (source/name).write_bytes(result);refs[name]=ref(name,result)
  if edits:changes[name]=dict(original=row,candidate=refs[name],edits=edits,whole_original_restored=True)
  else:unchanged[name]=row
 assert set(changes)=={'binding_core118.py','bind_recovery_chain118.py'} and len(unchanged)==17
 failed=(ROOT/'evidence/FAILED-READY-r2.stderr').read_bytes();(ROOT/'FAILED-READY-r2.stderr').write_bytes(failed)
 proof=dict(schema='hepta.official118.sdk-manifest-alias-source-lineage.v1',parent_author=BASE,changes=changes,unchanged=unchanged,
  original_ready_failure=ref('FAILED-READY-r2.stderr',failed),partial_original_core=PARTIAL,producer_host_ready=PRODUCER,
  original_failure_preserved=True,phone_operations=0,original19_modified=False)
 raw=encoded(proof);(ROOT/'SOURCE-DERIVATION.json').write_bytes(raw)
 manifest=dict(schema='hepta.recovery118.author-source-freeze.v1',frozen=True,source_root=str(HOST),files=refs,derivation=ref('SOURCE-DERIVATION.json',raw),phone_operations=0)
 raw=encoded(manifest);(ROOT/'SOURCE-MANIFEST.json').write_bytes(raw)
 print(json.dumps(dict(source_manifest=ref('SOURCE-MANIFEST.json',raw),changed=list(changes),unchanged=len(unchanged)),sort_keys=True))
if __name__=='__main__':main()
