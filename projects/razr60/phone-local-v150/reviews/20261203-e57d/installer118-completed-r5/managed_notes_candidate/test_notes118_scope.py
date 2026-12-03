"""Full real candidate functions, canonical SDK fixture and rejection matrix.

The actual SDK supplies the owner/contract and synthetic ProfileTarget wire.
No result here claims an installed Notes UID or creates a phone authority.
"""
from pathlib import Path
import ast,base64,copy,hashlib,json,struct,sys,types
from xml.etree import ElementTree as ET
R=Path(__file__).resolve().parent
def load(path,name):
    module=types.ModuleType(name);module.__file__=str(path)
    exec(compile(path.read_bytes(),str(path),'exec'),module.__dict__);return module
def sha(raw):return hashlib.sha256(raw).hexdigest()
def pin(path):
    raw=path.read_bytes();return dict(path=str(path),bytes=len(raw),sha256=sha(raw))
def check(yes,why):
    if not yes:raise AssertionError(why)
def wire(p):
    def utf(s):b=s.encode('ascii');return struct.pack('>H',len(b))+b
    b=utf('hepta.profile-target.v1')+struct.pack('>iqi',p['user'],p['serial'],p['parent'])+utf(p['kind'])
    b+=struct.pack('>i',p['full_uid'])+utf(p['package'])+utf(p['component'])+struct.pack('>qi',p['version_code'],len(p['apk_hashes']))
    for k,v in sorted(p['apk_hashes'].items()):b+=utf(k)+utf(v)
    b+=struct.pack('>i',len(p['signers']))+b''.join(utf(x)for x in sorted(p['signers']))
    return base64.urlsafe_b64encode(b).rstrip(b'=').decode()
def main():
    check(len(sys.argv)==3,'actual SDK result and new Python result path')
    sdk_path=Path(sys.argv[1]);out=Path(sys.argv[2]);sdk=json.loads(sdk_path.read_bytes());check(not out.exists(),'create-only report')
    check(sdk['all_pass']is True and sdk['schema']=='hepta.actual118.managed-notes-selected-scope-sdk.v1'
      and sdk['sdk_sha256']=='fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92'
      and sdk['production_classes_loaded_from_exact_sdk']is True and sdk['production_classes_overlaid']is False
      and sdk['fixture_is_actual_installed_identity']is False and sdk['android_ports']==[] and sdk['phone_operations']==0,
      'actual exact SDK result, explicitly synthetic identity')
    oldpath=R/'candidate-r1/automatic_choice_original.py';newpath=R/'candidate-r1/automatic_choice118_notes.py'
    old=load(oldpath,'unchanged_original_choice');new=load(newpath,'independent_notes118_choice');builder=load(R/'build_candidate.py','source_inverse')
    before=copy.deepcopy({k:v for k,v in old.__dict__.items()if type(v)in(str,int,bool,tuple,dict)and not k.startswith('__')})
    rawold=oldpath.read_bytes();rawnew=newpath.read_bytes();addition=(R/'notes118_scope.txt').read_bytes()
    profile=old.profile_wire(sdk['synthetic_profile_wire'])
    check(profile['full_uid']==sdk['synthetic_full_uid']==1010888 and profile['target_identity_sha256']==sdk['synthetic_profile_sha256'],
          'HOST parser matches the actual SDK canonical fixture exactly')
    check(wire(profile)==sdk['synthetic_profile_wire'],'independent fixture writer round-trips actual SDK bytes')
    owner=sdk['owner'];check(owner==new.MANAGED_NOTES118_OWNER and sdk['owner_sha256']==sha(owner.encode())==new.MANAGED_NOTES118_OWNER_SHA,'real SDK proved exact candidate owner')
    rows=[]
    def case(name,accept,work):
        row=dict(name=name,expected='accept'if accept else'reject')
        try:
            value=work();row.update(observed='accept',passed=accept)
        except (RuntimeError,ValueError)as e:row.update(observed=type(e).__name__,error=str(e),passed=not accept)
        except Exception as e:row.update(observed=type(e).__name__,error=str(e),passed=False)
        rows.append(row)
    def document(p=None,model=None,compute='npu',personal=False):
        p=copy.deepcopy(profile if p is None else p);package=p['package'];model=model or old.LFM
        if personal:
            entry=dict(package=old.NOTES,display_mode='personal_independent',model_profile=model,compute=compute,
              uid=10382,signers=['be8804a55e9045a580d204979f6efb15c058731aa1021b78c046feab8ae76a26'])
            key='personal:0:'+old.NOTES;uid=entry['uid'];signers=entry['signers'];w=''
        else:
            w=wire(p);entry=dict(package=package,display_mode='profile_independent',model_profile=model,compute=compute,profile_target_wire=w)
            key='profile:%d:%d:%s'%(p['user'],p['serial'],package);uid=p['full_uid'];signers=sorted(p['signers'])
        entry['identity_sha256']=old.sha(old.fields(['hepta.auto-target-entry.v1',key,entry['package'],entry['display_mode'],model,compute,str(uid),*signers,w]))
        digest=old.sha(old.fields([old.SCHEMA,'true',key,entry['identity_sha256']]))
        value=dict(schema=old.SCHEMA,automatic=True,targets=[entry],sha256=digest)
        root=ET.Element('map');ET.SubElement(root,'string',{'name':'settings'}).text=json.dumps(value,ensure_ascii=False,separators=(',',':'))
        return ET.tostring(root,encoding='utf-8'),digest,key
    raw,digest,key=document()
    state=dict(selection_mode='automatic_saved_targets',automatic_list_sha256=digest,automatic_instance_key=key,
      target_package=old.NOTES,target_user=10,owner=owner,owner_sha256=sha(owner.encode()))
    bind=new.selected(raw,state)
    def selected_change(**changes):s=copy.deepcopy(state);s.update(changes);return new.selected(raw,s)
    case('whole source inverse and unchanged18 original functions',True,lambda:builder.invert(rawnew,rawold,addition))
    case('original parser explicitly refused managed Notes selected scope',False,lambda:old.selected(raw,state))
    case('candidate accepts exact SDK118 managed Notes owner and full saved identity',True,lambda:new.selected(raw,state))
    case('same original snapshot no authority',True,lambda:check(old.snapshot(raw)==new.snapshot(raw)and bind['snapshot']['grants_execution_authority']is False,'complete original snapshot'))
    for k,v in [('owner',owner+' '),('owner',owner+'\n'),('owner',owner.replace('R1','R2')),('owner',owner+'然后支付。'),
      ('owner',owner.replace('工作资料里的 ','')),('owner_sha256','0'*64),('target_user',0),('target_user',True),
      ('target_package',old.CTRIP),('automatic_instance_key','personal:0:'+old.NOTES),('automatic_list_sha256','1'*64),
      ('selection_mode','manual')]:
        case('selected rejects '+k+' '+str(v),False,lambda k=k,v=v:selected_change(**{k:v}))
    for k,v in [('full_uid',1110888),('user',11),('serial',11),('parent',10),
                ('apk_hashes',{'base':'a'*64}),('signers',[]),('signers',['f'*64,'f'*64])]:
        p=copy.deepcopy(profile);p[k]=v
        case('canonical saved profile rejects '+k,False,lambda p=p:new.selected(document(p)[0],state))
    for model,compute in [(old.LFM,'gpu'),(old.MOBI047,'npu'),(old.QWEN,'npu'),(old.LFMVL,'npu')]:
        rr,dd,kk=document(model=model,compute=compute);ss=copy.deepcopy(state);ss['automatic_list_sha256']=dd
        case('managed saved model scope '+model+'/'+compute,False,lambda rr=rr,ss=ss:new.selected(rr,ss))
    for k,v in [('uid',1010889),('uid',True),('user',True),('user_serial',True),('signers',['0'*64]),
                ('identity_sha256','0'*64),('model_profile',old.MOBI047),('compute','gpu'),('display_mode','personal_independent')]:
        entry=copy.deepcopy(bind['entry']);entry[k]=v
        case('full entry cross-binding '+k,False,lambda entry=entry:new.managed_notes118_choice(entry,state))
    for k,v in [('full_uid',1010889),('signers',['0'*64]),('version_code',2),('component',old.NOTES+'/ChangedLauncher')]:
        entry=copy.deepcopy(bind['entry']);entry['profile'][k]=v
        case('profile dictionary must equal original canonical wire '+k,False,lambda entry=entry:new.managed_notes118_choice(entry,state))
    different=copy.deepcopy(profile);different['full_uid']=1010889
    case('fully rehashed different UID still rejected against fixed reviewed list SHA',False,lambda:new.selected(document(different)[0],state))
    current=new.runtime(json.dumps(dict(schema='hepta.local-runtime.v3',model_profile=old.LFMVL,compute='npu',context_tokens=8192,threads=4,visual_mode='tools')).encode())
    configured=new.runtime(json.dumps(dict(schema='hepta.local-runtime.v2',model_profile=old.LFM,compute='npu',context_tokens=8192,threads=4)).encode())
    case('unchanged original transition rejects this managed Notes identity',False,lambda:old.pre_start_saved_runtime_transition(state,bind,current))
    case('exact existing VL tools to LFM idle transition accepts Notes',True,lambda:check(new.pre_start_saved_runtime_transition(state,bind,current)['input_authority']is False,'no input authority'))
    case('already LFM has no runtime transition',True,lambda:check(new.pre_start_saved_runtime_transition(state,bind,configured)is None,'no new transition'))
    for k,v in [('start_attempted',True),('business_start_observed',True),('last_input_is_start',True),('released',True),('business_task_id','a'*32),('owner_sha256','f'*64),('automatic_list_sha256','f'*64),('target_user',0)]:
        ss=copy.deepcopy(state);ss[k]=v
        case('idle transition rejects '+k,False,lambda ss=ss:new.pre_start_saved_runtime_transition(ss,bind,current))
    for k,v in [('compute','gpu'),('context_tokens',4096),('context_tokens',8192.0),('threads',8),('sha256','not-a-hash'),('visual_mode','observe')]:
        cfg=copy.deepcopy(current);cfg[k]=v
        case('idle actual runtime cross-binding '+k,False,lambda cfg=cfg:new.pre_start_saved_runtime_transition(state,bind,cfg))
    def nodes(cfg):
        e=bind['entry'];facts=[(old.AUTO_CHECKBOX,'android.widget.CheckBox'),(old.BACKGROUND_SUMMARY,'android.widget.TextView'),
          ('本次使用：'+e['label']+'；首选 '+e['model_label']+'。手动起始应用保持不变。','android.widget.TextView'),
          ('管理自动目标与首选模型（1 个）','android.widget.Button')]+[(x,'android.widget.TextView')for x in old.MODEL_UI[cfg['profile']]]
        out=[dict(text=t,**{'class':c},visible=True,enabled=True,checked=True)for t,c in facts]
        out.append(dict(text=owner,**{'class':'android.widget.EditText'},visible=True,enabled=True,editable=True));return out
    case('unchanged full UI function accepts pending real VL to LFM selection',True,lambda:new.ui(nodes(current),state,bind,current))
    case('unchanged full UI function accepts already LFM selection',True,lambda:new.ui(nodes(configured),state,bind,configured))
    for index,field,value in [(0,'checked',False),(2,'text','wrong selected target'),(6,'enabled',False),(-1,'text',owner+' ')]:
        ns=nodes(current);ns[index][field]=value
        case('complete ordinary UI rejects '+str(index)+'/'+field,False,lambda ns=ns:new.ui(ns,state,bind,current))
    # Existing supported cases must keep the complete original return value.
    personal,dd,kk=document(personal=True);ss=dict(state,automatic_list_sha256=dd,automatic_instance_key=kk,target_user=0)
    case('original personal Notes scope unchanged',True,lambda:check(old.selected(personal,ss)==new.selected(personal,ss),'original personal result'))
    ctrip=copy.deepcopy(profile);ctrip.update(package=old.CTRIP,component=old.CTRIP+'/ctrip.business.splash.CtripSplashActivity',version_code=1779,
      full_uid=1010887,apk_hashes={'base':'666ce1e8234682c89247d5109c5cfa36451c6e67238ee38a545c2d84c88360fa'})
    rr,dd,kk=document(ctrip,old.LFMVL);oo=old.LFMVL_REVIEWED_SCOPES[0][0];ss=dict(state,target_package=old.CTRIP,owner=oo,owner_sha256=sha(oo.encode()),automatic_list_sha256=dd,automatic_instance_key=kk)
    case('original reviewed Ctrip VL selected scope unchanged',True,lambda:check(old.selected(rr,ss)==new.selected(rr,ss),'whole original Ctrip result'))
    cb=new.selected(rr,ss);mobi=dict(current,profile=old.MOBI047);mobi.pop('visual_mode')
    case('original Ctrip transition unchanged',True,lambda:check(old.pre_start_saved_runtime_transition(ss,cb,mobi)==new.pre_start_saved_runtime_transition(ss,cb,mobi),'whole original Ctrip transition'))
    case('unrelated runtime and started remain byte exact',True,lambda:check(all(builder.functions(rawold)[n]==builder.functions(rawnew)[n]for n in ('runtime','snapshot','started','ui','lfm3vl_choice','mobi047_choice','gemma_choice')),'no unrelated function drift'))
    for label,changed in [('outside helper executable',rawnew.replace(b'return hashlib.sha256(raw).hexdigest()',b'return "0" * 64',1)),
                          ('outside helper comment',rawnew.replace(b'Read-only validation',b'Changed validation',1)),
                          ('duplicated helper',rawnew+b'\n\n'+addition)]:
        case('whole source provenance rejects '+label,False,lambda changed=changed:builder.invert(changed,rawold,addition))
    after={k:v for k,v in old.__dict__.items()if type(v)in(str,int,bool,tuple,dict)and not k.startswith('__')}
    check(before==after,'original module globals were not modified')
    report=dict(schema='hepta.ordinary118.managed-notes-selected-host-regression.v1',all_pass=all(x['passed']for x in rows),
      cases=len(rows),cases_passed=sum(x['passed']for x in rows),details=rows,sdk_result=pin(sdk_path),candidate=pin(newpath),original=pin(oldpath),
      original_module_globals_modified=False,synthetic_fixture_is_not_phone_identity=True,phone_operations=0,
      actual118_installation_or_ACK_tested=False,business_qualified=False,dispatch_authority_created=False)
    out.write_text(json.dumps(report,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
    print(json.dumps(dict(all_pass=report['all_pass'],cases=len(rows),passed=report['cases_passed'],failed=[x for x in rows if not x['passed']]),ensure_ascii=False))
    return 0 if report['all_pass']else 1
if __name__=='__main__':raise SystemExit(main())
