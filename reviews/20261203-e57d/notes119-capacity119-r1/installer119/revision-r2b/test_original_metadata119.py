"""Actual original producer/contract metadata inverse, without phone effects."""
from pathlib import Path
import ast,base64,hashlib,json,os,stat,sys,types
B=Path('/home/qq/hepta-razr-root1876-20261129')
OUT=B/'normal119-original-metadata-inverse-host-mobilemodels-r1'
def need(v,m):
    if not v:raise ValueError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def put(p,v):
    raw=v if type(v)is bytes else(json.dumps(v,sort_keys=True,indent=2,ensure_ascii=False)+'\n').encode()
    with p.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    return dict(path=str(p),**pin(raw))
def main():
    v=json.loads(sys.stdin.buffer.read());need(set(v)=={'contract','artifact'},'two exact complete sources')
    need(os.getuid()==1000 and not OUT.exists()and not OUT.is_symlink(),'new HOST metadata proof')
    denied=[]
    def audit(e,args):
        if e in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect','fcntl.flock',
            'os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(e);raise ValueError('no phone or process in metadata inverse')
    sys.addaudithook(audit);os.umask(0o077);OUT.mkdir(mode=0o700);modules={};sources={}
    for name,row in v.items():
        raw=base64.b64decode(row['base64'],validate=True);need(pin(raw)==row['pin'],'whole transfer')
        sources[name]=put(OUT/(name+'.py'),raw);m=types.ModuleType('original119_'+name);m.__file__=sources[name]['path']
        exec(compile(raw,m.__file__,'exec'),m.__dict__);modules[name]=m
    k=modules['contract'];c=modules['artifact'];failed=c.obj(k.ORIGINAL_FAILURE);bound=c.obj(k.ORIGINAL_BIND)
    manifest=c.obj(bound['source_manifest']);cases=[]
    def yes(name,fn):need(fn()is True,'positive inverse result');cases.append(dict(name=name,passed=True))
    def no(name,fn):
        try:fn()
        except(ValueError,SyntaxError):pass
        else:raise ValueError('accepted forbidden '+name)
        cases.append(dict(name=name,passed=True,rejected=True))
    actual=c.read_ref(failed['source']);original=c.read_ref(manifest['files']['install119.py']);value=failed['contract']
    yes('actual_full_original_producer',lambda:k.original_metadata_inverse(c,actual,original,dict(CONTRACT_REF=value)))
    yes('actual_full_original_contract',lambda:k.original_metadata_inverse(c,c.read_ref(failed['contract']),
        c.read_ref(manifest['files']['normal119_contract.py']),dict(BOUND=failed['inputs'])))
    reverse={key:value[key]for key in reversed(list(value))}
    yes('JSON_object_key_order_does_not_change_whole_metadata',lambda:k.original_metadata_inverse(c,actual,original,dict(CONTRACT_REF=reverse)))
    wrong=dict(value);wrong['bytes']+=1
    no('different_complete_reference',lambda:k.original_metadata_inverse(c,actual,original,dict(CONTRACT_REF=wrong)))
    no('unknown_reference_field',lambda:k.original_metadata_inverse(c,actual,original,dict(CONTRACT_REF={**value,'other':True})))
    no('duplicate_metadata_assignment',lambda:k.original_metadata_inverse(c,actual+b'\nCONTRACT_REF=None\n',original,dict(CONTRACT_REF=value)))
    no('any_nonmetadata_byte_changed',lambda:k.original_metadata_inverse(c,actual+b'\n# unrelated difference\n',original,dict(CONTRACT_REF=value)))
    no('original_author_must_be_unbound',lambda:k.original_metadata_inverse(c,actual,actual,dict(CONTRACT_REF=value)))
    no('actual_unbound_is_not_a_binding',lambda:k.original_metadata_inverse(c,original,original,dict(CONTRACT_REF=value)))
    text=actual.decode();node=next(n for n in ast.parse(text).body if isinstance(n,ast.Assign)
        and isinstance(n.targets[0],ast.Name)and n.targets[0].id=='CONTRACT_REF')
    segment=ast.get_source_segment(text,node)
    computed=text.replace(segment,'CONTRACT_REF=dict()',1).encode()
    no('computed_expression_is_not_literal_metadata',lambda:k.original_metadata_inverse(c,computed,original,dict(CONTRACT_REF=value)))
    other=text.replace(segment,'OTHER_REF='+repr(value),1).encode()
    no('metadata_site_cannot_be_renamed',lambda:k.original_metadata_inverse(c,other,original,dict(CONTRACT_REF=value)))
    partial=B/'normal118-to119-mobilemodels-r2'
    need({p.name for p in partial.iterdir()}=={'artifact119.py','normal119_contract.py'},'original HOST refusal produced no request or executable')
    claim=B/'normal118-to119-mobilemodels-r1/once-claims/300d0962c9edd8977e28c844bfd3aa1459ea9f0f528e75f0ddb99a470875c10e.json'
    need(not claim.exists()and not claim.is_symlink(),'same update claim still unconsumed during HOST analysis')
    need(c.read_ref(failed['source'])==actual and c.read_ref(manifest['files']['install119.py'])==original,'original immutable sources retained')
    need(not denied,'no attempted effects')
    result=put(OUT/'RESULT.json',dict(schema='hepta.normal119.original-literal-metadata-inverse-host.v1',passed=True,
        source_files=sources,cases=cases,case_count=len(cases),actual_failed_result=k.ORIGINAL_FAILURE,
        actual_original_binding=k.ORIGINAL_BIND,actual_producer=failed['source'],actual_contract=failed['contract'],
        all_nonmetadata_bytes_restored=True,original_failed_result_retained=True,original_HOST_refusal_retained=True,
        original_HOST_refusal_did_not_publish_install_request=True,same_update_claim_currently_absent=True,
        phone_operations=0,denied_effects=denied))
    print(json.dumps(dict(passed=True,result=result,cases=len(cases),phone_operations=0),sort_keys=True))
if __name__=='__main__':main()
