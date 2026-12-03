"""Derive a new immutable19-source HOST completion revision from the original.

The successful install stage and official UI remain bound to the original
author. Only archive descriptor normalization and independent HOST replay
output names change. No device operation is executed by this builder.
"""
from pathlib import Path
import ast,hashlib,json
ROOT=Path(__file__).resolve().parent
LOCAL=ROOT.parent
HOST=Path('/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r2')
BASE_MANIFEST=LOCAL/'source-release-r1/SOURCE-MANIFEST.json'
BASE=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-recovery118-author-mobilemodels-r1/SOURCE-MANIFEST.json',
 bytes=5465,sha256='4b1be95dd7b987556c1b6b949f44d04634ca51d501ef78401d8d24cbabc9ebbc')
FAILURE=dict(path='/home/qq/hepta-razr-root1876-20261129/ctrip115-official118-completion-verification-mobilemodels-r1/RESULT.json',
 bytes=23712,sha256='464d03458c642a8969b893b4778038a4cae06ba3b8c12a50fd0ef5572db8476d')

def sha(raw):return hashlib.sha256(raw).hexdigest()
def encoded(v):return(json.dumps(v,ensure_ascii=False,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def ref(name,raw):return dict(path=str(HOST/name),bytes=len(raw),sha256=sha(raw))
def replace(text,old,new,edits):
    assert old and text.count(old)==1,(old[:80],text.count(old))
    edits.append(dict(old=old,new=new));return text.replace(old,new,1)
def function(text,name,transform,edits):
    nodes=[n for n in ast.parse(text).body if isinstance(n,ast.FunctionDef)and n.name==name]
    assert len(nodes)==1
    old=ast.get_source_segment(text,nodes[0]);new=transform(old);assert old!=new
    return replace(text,old,new,edits)
def once(text,old,new):assert text.count(old)==1;return text.replace(old,new,1)

def main():
    base_raw=BASE_MANIFEST.read_bytes();assert(len(base_raw),sha(base_raw))==(BASE['bytes'],BASE['sha256'])
    base=json.loads(base_raw);assert len(base['files'])==19
    additions=(ROOT/'typed_original_archive_rows.py.txt').read_text();lineage=(ROOT/'factory_lineage.py.txt').read_text()
    source=ROOT/'source';assert source.is_dir() and not list(source.iterdir())
    refs={};changes={};unchanged={}
    for name,row in base['files'].items():
        p=LOCAL/name if name in('bind_recovery_chain118.py','ordinary118_handoff.py')else LOCAL/'ui118'/name
        raw=p.read_bytes();assert(len(raw),sha(raw))==(row['bytes'],row['sha256']),(name,'base changed')
        text=raw.decode();edits=[]
        if name=='completion118.py':
            text=replace(text,'\ndef expanded(value,root,seen=None):','\n'+additions+'\ndef expanded(value,root,seen=None):',edits)
            text=function(text,'expanded',lambda s:once(s,
              " if type(value) is dict:\n  if set(value)=={'path','bytes','sha256'}:",
              " if type(value) is dict:\n  if value.get('schema')=='hepta.host-business-originals-replay.v1':\n   rows=typed_original_archive_rows(value)\n   return {k:rows if k=='original_files' else expanded(v,root,seen) for k,v in value.items()}\n  if set(value)=={'path','bytes','sha256'}:"),edits)
        elif name=='run_completion118.py':
            text=replace(text,"OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r1'",
              "OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r2'",edits)
        elif name=='ordinary_ack_stage118.py':
            text=replace(text,"VERIFY_OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r1'",
              "VERIFY_OUT=R/'ctrip115-official118-completion-verification-mobilemodels-r2'",edits)
        elif name=='bind_recovery_chain118.py':
            text=function(text,'sources',lambda s:once(s," return value['files']"," require_ack_source_lineage(value);return value['files']"),edits)
            def ack(s):
                s=once(s,"same(bundle['author'],author,'same author')",
                  "same(bundle['author'],BASE_AUTHOR_REF,'same original installed stage author');historical_files=obj(BASE_AUTHOR_REF)['files']")
                s=once(s,"same(cfg['sources'][key],files[name],'whole actual official UI source '+key)",
                  "same(cfg['sources'][key],historical_files[name],'whole actual original official UI source '+key)")
                s=once(s,"cb.verify_entry(Path(ui['entry']['path']),files['recovery_ui118.py'],ui['binding'],files['context118.py'])",
                  "cb.verify_entry(Path(ui['entry']['path']),historical_files['recovery_ui118.py'],ui['binding'],historical_files['context118.py'])")
                return once(s,"out=directory(B/'ctrip115-official118-host-driver-mobilemodels-r1')",
                  "out=directory(B/'ctrip115-official118-host-driver-mobilemodels-r2')")
            text=function(text,'ack_driver',ack,edits)
            text=function(text,'ordinary',lambda s:once(s,"same(ib['author'],author,'same installation author')",
              "same(ib['author'],BASE_AUTHOR_REF,'same original completed installation author')"),edits)
            text=function(text,'main',lambda s:once(s,"request=obj(request_ref);phase=require_request(request);files=sources(request['author']);denied=[]",
              "request=obj(request_ref);phase=require_request(request);need(phase in('ack-driver','ack-stage','ordinary'),'HOST completion phases only');files=sources(request['author']);denied=[]"),edits)
            text=replace(text,"if __name__=='__main__':main()",lineage+"\nif __name__=='__main__':main()",edits)
        result=text.encode();ast.parse(text);inverse=text
        for e in reversed(edits):assert inverse.count(e['new'])==1;inverse=inverse.replace(e['new'],e['old'],1)
        assert inverse.encode()==raw
        (source/name).write_bytes(result);refs[name]=ref(name,result)
        if edits:changes[name]=dict(original=row,candidate=refs[name],edits=edits,whole_original_restored=True)
        else:unchanged[name]=row
    assert set(changes)=={'completion118.py','run_completion118.py','ordinary_ack_stage118.py','bind_recovery_chain118.py'}
    derivation=dict(schema='hepta.official118.typed-archive-consumer-source-lineage.v1',parent_author=BASE,
      changes=changes,unchanged=unchanged,original_failure=FAILURE,original_failure_preserved=True,
      phone_operations=0,original19_modified=False,only_host_consumer_and_output_names_changed=True)
    body=encoded(derivation);(ROOT/'SOURCE-DERIVATION.json').write_bytes(body)
    manifest=dict(schema='hepta.recovery118.author-source-freeze.v1',frozen=True,source_root=str(HOST),files=refs,
      derivation=ref('SOURCE-DERIVATION.json',body),phone_operations=0)
    body=encoded(manifest);(ROOT/'SOURCE-MANIFEST.json').write_bytes(body)
    print(json.dumps(dict(source_manifest=ref('SOURCE-MANIFEST.json',body),changed=list(changes),unchanged=len(unchanged)),sort_keys=True))

if __name__=='__main__':main()
