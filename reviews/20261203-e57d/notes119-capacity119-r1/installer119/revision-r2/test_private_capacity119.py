"""HOST-only complete replay of the original zero-PM inventory capture.

The original and candidate are whole files. No fixture replaces their parsers,
and no phone inventory is recaptured. Only aggregate results leave this test.
"""
from pathlib import Path
import ast,base64,copy,gzip,hashlib,json,os,stat,struct,sys,time,types,zlib

B=Path('/home/qq/hepta-razr-root1876-20261129')
ROOT=B/'normal119-private-capacity-host-mobilemodels-r1'
CAPTURE=dict(path=str(B/'normal118-to119-mobilemodels-r1/actual-r1/commands/00011-before-private-inventory.stdout'),
    bytes=8221365,sha256='16298b29ec007a8da1aa5696b71adf088ac504d523226bdfaf186a77e19ef72d')
FAILED=dict(path=str(B/'normal118-to119-mobilemodels-r1/actual-r1/RESULT.json'),bytes=51189,
    sha256='11386501cf95310e29241fc45b70d1cc8180395f992a6d2e84dbb8feba456ef6')
ORIGINAL=dict(bytes=25200,sha256='759812f75281ba55fe7140eb8dc1d8239d18677376767f933ab203cc622fb113')
CLAIM=B/'normal118-to119-mobilemodels-r1/once-claims/300d0962c9edd8977e28c844bfd3aa1459ea9f0f528e75f0ddb99a470875c10e.json'

def need(v,m):
    if not v:raise ValueError(m)
def pin(b):return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def encoded(v):return(json.dumps(v,sort_keys=True,indent=2,ensure_ascii=False)+'\n').encode()
def read(row):
    p=Path(row['path']);a=p.lstat();b=p.read_bytes();z=p.lstat()
    need(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and pin(b)=={k:row[k]for k in('bytes','sha256')}
        and all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_mode','st_uid','st_gid','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
        'complete immutable input changed')
    return b
def put(p,v):
    raw=v if type(v)is bytes else encoded(v)
    with p.open('xb')as f:f.write(raw);f.flush();os.fsync(f.fileno())
    return dict(path=str(p),**pin(raw))
def module(raw,name,path):
    ast.parse(raw);m=types.ModuleType(name);m.__file__=str(path);exec(compile(raw,str(path),'exec'),m.__dict__);return m

def main():
    began=time.monotonic();v=json.loads(sys.stdin.buffer.read())
    need(set(v)=={'original','candidate','derivation'},'complete source payload required')
    raws={k:base64.b64decode(r['base64'],validate=True)for k,r in v.items()}
    for k,r in v.items():need(pin(raws[k])==r['pin'],'whole source payload differs')
    need(pin(raws['original'])==ORIGINAL,'exact failed parser required')
    need(os.getuid()==1000 and not ROOT.exists() and not ROOT.is_symlink(),'new bounded HOST result directory')
    denied=[]
    def audit(event,args):
        if event in('subprocess.Popen','os.posix_spawn','os.posix_spawnp','socket.__new__','socket.connect',
            'fcntl.flock','os.system','os.fork','os.exec','os.kill','os.killpg'):
            denied.append(event);raise ValueError('HOST inventory regression cannot cause effects')
    sys.addaudithook(audit);os.umask(0o077);ROOT.mkdir(mode=0o700)
    refs={k:put(ROOT/(k+('.json'if k=='derivation'else'.py')),raw)for k,raw in raws.items()}
    old=module(raws['original'],'actual_failed_private119',ROOT/'original.py')
    new=module(raws['candidate'],'bounded_candidate_private119',ROOT/'candidate.py')
    cases=[]
    def yes(name,fn):
        fn();cases.append(dict(name=name,passed=True))
    def no(name,fn,message):
        try:fn()
        except ValueError as e:need(str(e)==message,'wrong rejection for '+name+': '+str(e))
        else:raise ValueError('accepted forbidden '+name)
        cases.append(dict(name=name,passed=True,rejection=message))
    def equals(a,b):need(a==b,'exact regression equality differs')
    def inverse():
        restored=raws['candidate'].decode()
        edits=[('40*1024*1024','64*1024*1024',4),('16*1024*1024','24*1024*1024',1),('50000','80000',2)]
        for before,after,count in edits:
            need(restored.count(after)==count,'exact bounded capacity seam count');restored=restored.replace(after,before)
        equals(restored.encode(),raws['original'])
    yes('whole_file_seven_literal_inverse',inverse)
    for name in('PRIVATE_DIRS','PRIVATE_FILES','PRIVATE_PARENTS','MODEL_ORIGINAL_FILES','BUSY','UID','PKG'):
        yes('unchanged_'+name,lambda name=name:equals(getattr(old,name),getattr(new,name)))
    yes('phone_inventory_script_byte_exact',lambda:equals(old.private_inventory_script(),new.private_inventory_script()))
    delta=json.loads(raws['derivation'])
    yes('honest_capacity_derivation',lambda:equals((delta['schema'],delta['original_functions_unchanged'],
        delta['only_additional_changes_are_capacity_literals'],delta['phone_inventory_script_unchanged'],
        delta['capacity_changes']),('hepta.normal119.complete-private-reader-derivation.v2',False,True,True,
        dict(expanded_bytes=dict(old=41943040,new=67108864),legacy_projection_bytes=dict(old=16777216,new=25165824),
            members=dict(old=50000,new=80000),compressed_bytes_unchanged=8388608,per_file_bytes_unchanged=134217728))))
    failed_raw=read(FAILED);failed=json.loads(failed_raw);raw=read(CAPTURE)
    yes('original_zero_pm_no_claim_boundary',lambda:equals((failed['ok'],failed['install_dispatch_attempted'],
        failed['install_invocations'],'install_claim'in failed,len(failed['processes']),len(failed['shell_commands']),
        failed['error'],CLAIM.exists()or CLAIM.is_symlink(),(Path(FAILED['path']).parent/'install119.process.intent.json').exists()),
        (False,False,0,False,2,11,'ValueError: preservation expansion exceeds bound',False,False)))
    no('actual_original_failure_reproduced',lambda:old.parse_private_inventory(raw),'preservation expansion exceeds bound')
    full=new.decode_private_inventory(raw)
    crc,size=struct.unpack('<II',raw[-8:]);reader=zlib.decompressobj(16+zlib.MAX_WBITS)
    checked=reader.decompress(raw,64*1024*1024+1)
    yes('actual_single_gzip_crc_size_eof',lambda:equals((len(full),pin(full)['sha256'],crc,size,reader.eof,
        reader.unused_data,reader.unconsumed_tail,reader.flush(),checked),
        (46073500,'cfd56880dae8421f07f4a0b6c3cb5d6e91eb9e627d969e6f94f3d1ef4e157430',2147239006,46073500,True,b'',b'',b'',full)))
    value=new.parse_private_inventory(raw)
    yes('actual_complete_candidate_parser',lambda:equals((len(value['rows']),value['files'],value['phone_mutations'],value['model_weights_read']),
        (70626,66233,0,False)))
    sections=[];rest=full[len(b'HEPTA-ORDINARY-PRESERVE-2\0'):]
    markers=[b'END-MEMBERS-BEFORE\0',b'END-STAT-BEFORE\0',b'END-SHA256\0',b'END-STAT-AFTER\0',b'END-MEMBERS-AFTER\0']
    for marker in markers:a,rest=rest.split(marker,1);sections.append(a)
    members=sections[0][:-1].split(b'\0');stats={x.split(b'|')[1]:x.split(b'|')for x in sections[1].splitlines()}
    hashes={x[66:]:x[:64]for x in sections[2].splitlines()}
    lines=[b'HEPTA-ORDINARY-PRESERVE-1']
    for token in sorted(members,key=lambda t:t[2:]if t.startswith(b'A|')else t):
        if token.startswith(b'A|'):lines.append(token);continue
        row=stats[token][:];isfile=stat.S_ISREG(int(row[4],16));row[0]=b'F'if isfile else b'D'
        if isfile:row.append(hashes[token])
        lines.append(b'|'.join(row))
    lines.append(b'HEPTA-ORDINARY-PRESERVE-END');legacy=b'\n'.join(lines)+b'\n'
    yes('whole_actual_legacy_projection_equivalent',lambda:equals((len(legacy),new.parse_private_inventory(legacy)),(17395913,value)))
    no('compressed_eight_MiB_bound_retained',lambda:new.decode_private_inventory(b'0'*(8*1024*1024+1)),
        'bounded compressed preservation stream required')
    no('gzip_truncated',lambda:new.decode_private_inventory(raw[:-1]),'complete single gzip stream and exact EOF required')
    for offset,label in((-8,'gzip_crc_tamper'),(-4,'gzip_isize_tamper')):
        tampered=bytearray(raw);tampered[offset]^=1
        no(label,lambda t=bytes(tampered):new.decode_private_inventory(t),'preservation gzip CRC/size/stream validation failed')
    no('gzip_second_member',lambda:new.decode_private_inventory(raw+gzip.compress(b'x',mtime=0)),
        'complete single gzip stream and exact EOF required')
    no('gzip_trailing_byte',lambda:new.decode_private_inventory(raw+b'x'),'complete single gzip stream and exact EOF required')
    bomb=gzip.compress(b'x'*(64*1024*1024+1),compresslevel=1,mtime=0)
    no('expanded_sixtyfour_MiB_bound',lambda:new.decode_private_inventory(bomb),'preservation expansion exceeds bound')
    del bomb,checked
    no('legacy_twentyfour_MiB_bound',lambda:new.parse_private_inventory(b'x'*(24*1024*1024+1)),
        'bounded v1 preservation projection required')
    no('full_sixtyfour_MiB_bound',lambda:new.parse_private_inventory(b'x'*(64*1024*1024+1)),
        'bounded full preservation inventory required')
    file_index=next(i for i,x in enumerate(lines)if x.startswith(b'F|'));sample=lines[file_index].split(b'|')
    def changed(index,replacement):
        items=lines[:];row=sample[:];row[index]=replacement;items[file_index]=b'|'.join(row);return b'\n'.join(items)+b'\n'
    no('individual_128_MiB_bound_retained',lambda:new.parse_private_inventory(changed(8,str(128*1024*1024+1).encode())),
        'bounded file and complete SHA required')
    no('uid_guard_retained',lambda:new.parse_private_inventory(changed(6,b'10482')),'App-owned private object required')
    no('gid_guard_retained',lambda:new.parse_private_inventory(changed(7,b'10482')),'App-owned private object required')
    no('single_link_guard_retained',lambda:new.parse_private_inventory(changed(5,b'2')),'private inode type/link differs')
    no('complete_sha_guard_retained',lambda:new.parse_private_inventory(changed(11,b'0'*63)),'bounded file and complete SHA required')
    extras=[]
    for i in range(80001-len(value['rows'])):
        row=sample[:];row[1]=('files/runs/capacity-host-only-'+str(i)).encode();row[3]=str(900000000+i).encode();row[8]=b'0'
        row[11]=hashlib.sha256(b'').hexdigest().encode();extras.append(b'|'.join(row))
    at_bound=b'\n'.join(lines[:-1]+extras[:-1]+lines[-1:])+b'\n'
    yes('v1_exact_eighty_thousand_members_accepted',lambda:equals(len(new.parse_private_inventory(at_bound)['rows']),80000))
    over=b'\n'.join(lines[:-1]+extras+lines[-1:])+b'\n'
    no('v1_eighty_thousand_member_bound',lambda:new.parse_private_inventory(over),'preservation inventory membership incomplete')
    overflow_members=sections[0]+b''.join(x.split(b'|')[1]+b'\0'for x in extras)
    overflow=b'HEPTA-ORDINARY-PRESERVE-2\0'+overflow_members+markers[0]+b''.join(sections[i]+markers[i]for i in range(1,5))+rest
    no('v2_eighty_thousand_member_bound',lambda:new.parse_private_inventory_v2(overflow),'complete fixed-root membership required')
    changed_stat=sections[3].replace(b'|10481|10481|',b'|10482|10481|',1)
    bad=b'HEPTA-ORDINARY-PRESERVE-2\0'+b''.join((changed_stat if i==3 else sections[i])+markers[i]for i in range(5))+rest
    no('full_before_after_stat_stability_retained',lambda:new.parse_private_inventory_v2(bad),
        'full before/after inode metadata changed while hashing')
    yes('original_inputs_still_complete',lambda:equals((read(FAILED),read(CAPTURE)),(failed_raw,raw)))
    need(not denied,'forbidden operation attempted')
    report=dict(schema='hepta.normal119.bounded-private-capacity-host-regression.v1',passed=True,cases=cases,
        case_count=len(cases),sources=refs,original_failed_result=FAILED,original_capture=CAPTURE,
        original_failed_result_unchanged=True,original_capture_unchanged=True,phone_operations=0,
        complete_actual_parser_executed=True,old_failure_reproduced=True,compressed_bytes=len(raw),expanded_bytes=len(full),
        legacy_projection_bytes=len(legacy),members=len(value['rows']),files=value['files'],total_file_bytes=value['total_bytes'],
        maximum_file_bytes=max(row['bytes']for row in value['rows'].values()if row['kind']=='file'),
        exact_crc_and_single_stream_eof=True,crc32=crc,isize=size,inventory_script_unchanged=True,
        fixed_roots_unchanged=True,all_original_owner_type_link_hash_parent_rules_retained=True,
        original_new_claim_absent=not CLAIM.exists()and not CLAIM.is_symlink(),
        target_installed=False,automatic_retry=False,denied_effects=denied,elapsed_seconds=time.monotonic()-began)
    row=put(ROOT/'RESULT.json',report)
    print(json.dumps(dict(passed=True,result=row,cases=len(cases),phone_operations=0),sort_keys=True))

if __name__=='__main__':main()
