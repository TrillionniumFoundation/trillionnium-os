"""One controlled blocked115-to117 update and full pure journal replay.
Successful maintenance and independent current absence are prerequisites;
this package update does not perform the App Clear, journal CAS or ACK.
"""
from pathlib import Path
import copy,hashlib,json,os,re,stat,sys,types,uuid
R=Path('/home/qq/hepta-razr-root1876-20261129')
SCHEMA='hepta.ctrip115.blocked-preserving-install117.v1'
PROOF='hepta.host-ctrip115-installed117.v1'
TASK='885e9c2567ca4301b5388213bfdad5b8';GEN='6fdbf5d6-7e11-440b-8d5b-7140bf28c984'
HISTORICAL_ARCHIVE=dict(path=str(R/'task115-collection-885e9c2567ca4301b5388213bfdad5b8/RESULT.json'),bytes=54912,sha256='009afd4aa0d8377c4e55bb8bb781084c2d9fd342cb31c28be6ca73afa3d410f4')
HISTORICAL_CENSUS=dict(path=str(R/'ctrip115-885e9c-current-readonly-root-369b-r1/RESULT.json'),bytes=91949,sha256='e9992787f10d864e7cd29847acd438d07865a883c14b0b2a23776bc4479cf7ed')
HISTORICAL_PRODUCER=dict(path=str(R/'capture_current885e_bound_root_369b_r2.py'),bytes=12015,sha256='112315252c8a23013915e984022f01f58d27c8ad277357b8cd0fea9acf24a217')
CANDIDATE=dict(schema='hepta.ctrip115.install117.blocked-binding.v1',ready=False,common=None,replay_source=None,
 history_source=None,absence_source=None,startup_source=None,artifact_source=None,private_source=None,recovery_source=None,
 recovery_binding=None,actor=None,candidate=None,current_sdk_source=None,current_sdk_binding=None,
 host_output_parent=str(R/'ctrip115-install117-369b-r1'),host_replay_parent=str(R/'ctrip115-install117-host-replays-369b-r1'))
_CACHE={}

def bootstrap(row,name):
 if type(row) is not dict or set(row)!={'path','bytes','sha256'}:raise ValueError('exact pinned source required')
 p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 if not(p.is_absolute() and p.resolve()==p and R in p.parents and stat.S_ISREG(a.st_mode) and a.st_nlink==1
  and 0<len(raw)<4*1024*1024 and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256'])
  and all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_mode','st_nlink','st_uid','st_size','st_mtime_ns','st_ctime_ns'))):
  raise ValueError('pinned complete source changed')
 key=(row['path'],row['sha256'])
 if key not in _CACHE:
  m=types.ModuleType(name);m.__file__=str(p);sys.modules[name]=m
  exec(compile(raw,str(p),'exec'),m.__dict__);_CACHE[key]=m
 return _CACHE[key]

def dependencies(config):
 if type(config) is not dict or set(config)!=set(CANDIDATE) or config['ready'] is not True:
  raise ValueError('UNBOUND: final117 signed artifact, successful maintenance/full absence and preserved-blocked sources required')
 c=bootstrap(config['common'],'install117_common')
 c.same(config['schema'],CANDIDATE['schema'],'closed update configuration')
 for name in ('host_output_parent','host_replay_parent'):c.same(config[name],CANDIDATE[name],'fixed host-only output parent')
 replay=c.source(config['replay_source'],'install117_replay')
 h=c.source(config['history_source'],'install117_history');h.COMMON=c
 s=c.source(config['startup_source'],'install117_startup')
 private=c.source(config['private_source'],'install117_private')
 q=c.source(config['absence_source'],'install117_absence');q.COMMON=c;q.REPLAY=replay;q.STARTUP=s;q.PRIVATE=private
 recovery_source=c.source(config['recovery_source'],'install117_recovery');recovery_source.COMMON=c
 art=c.source(config['artifact_source'],'install117_artifact');art.COMMON=c
 artifact=art.artifact(config['candidate'],s)
 current_sdk=c.source(config['current_sdk_source'],'install117_complete_current_sdk');current_sdk.COMMON=c
 host=current_sdk.validate_candidate(config['current_sdk_binding'])
 c.same(host['source_manifest'],artifact['source_manifest'],'current117 complete SDK and installation artifact')
 c.same(host['assembly_result'],artifact['assembly'],'current117 same signed assembly')
 c.same((host['actual_compile_result']['bytes'],host['actual_compile_result']['sha256']),
  (artifact['sdk_result']['bytes'],artifact['sdk_result']['sha256']),'exact same actual117 full compiler result')
 o=recovery_source.actor_context(config['recovery_binding'],config['actor'])
 return types.SimpleNamespace(c=c,r=replay,h=h,s=s,q=q,art=art,artifact=artifact,o=o,recovery_source=recovery_source,
  current_host=host,current_host_ref=config['current_sdk_binding']['host_verifier']['build_result'])

def actor_context(config):
 dep=dependencies(config)
 return dep.c,dep.o

def current_host_ready(config):
 # Full current SDK closure, without constructing Phone or running any JVM.
 if type(config) is not dict or set(config)!=set(CANDIDATE) or config['ready'] is not True:
  raise ValueError('UNBOUND complete current117 SDK and source configuration')
 c=bootstrap(config['common'],'install117_common')
 c.same(config['schema'],CANDIDATE['schema'],'fixed current SDK configuration')
 current=c.source(config['current_sdk_source'],'install117_complete_current_sdk');current.COMMON=c
 host=current.validate_candidate(config['current_sdk_binding'])
 c.same(host['source_manifest'],config['candidate']['source_manifest'],'exact current117 source')
 c.same(host['assembly_result'],config['candidate']['assembly'],'exact current117 assembly')
 c.same((host['actual_compile_result']['bytes'],host['actual_compile_result']['sha256']),
  (config['candidate']['sdk_result']['bytes'],config['candidate']['sdk_result']['sha256']),'same original complete117 SDK result')
 return host

def origin(dep,out):
 c=dep.c
 a=dep.h.replay_archive(HISTORICAL_ARCHIVE,dep.o,c.mkdir(out/'archive'))
 value=dep.h.replay_historical_census(HISTORICAL_CENSUS,HISTORICAL_PRODUCER,dep.o,a,c.mkdir(out/'census'),dep.r,dep.q)
 c.same(len(value['task_files']),8,'complete actual eight archived originals')
 c.fields(a['terminal'],dict(task_id=TASK,steps=0,completion_verified=False),'unchanged historical task result')
 return value

def recovery(dep,config,history,out):
 value=dep.recovery_source.verify(config['recovery_binding'],history,dep.artifact)
 dep.c.put(out/'RECOVERY.json',value)
 return value

def custody_equal(dep,before,after):
 c=dep.c
 c.same(before['private_root']['identity'],after['private_root']['identity'],'same private directory object before/after update')
 for name in ('retained_key','claim','code_observation'):
  c.same(dep.recovery_source.object_projection(c,before[name]),dep.recovery_source.object_projection(c,after[name]),
   'complete retained key/claim/code object unchanged '+name)
 c.same(dep.recovery_source.object_projection(c,before['original_globals']['journal']),
  dep.recovery_source.object_projection(c,after['original_globals']['journal']),'same unresolved old background journal object')

def host_state(dep,history):
 c=dep.c;row=history['original_host_state'];p=Path(row['path']);a=p.lstat();c.read_ref(row);b=p.lstat()
 c.need(all(getattr(a,k)==getattr(b,k) for k in ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')),
  'original host state changed during complete read')
 return dict(row,device=a.st_dev,inode=a.st_ino,uid=a.st_uid,mode=a.st_mode,links=a.st_nlink,mtime_ns=a.st_mtime_ns,ctime_ns=a.st_ctime_ns)

def claim_path(dep):
 c=dep.c
 return R/'ctrip115-install117-once-claims'/(c.sha((c.SERIAL+c.PHONE_BOOT+GEN+c.APK115+dep.artifact['signed_apk']['sha256']).encode())+'.json')

def claim_value(dep,config,producer,origin_ref,admission_ref,output):
 c=dep.c
 return dict(schema='hepta.ctrip115.install117.once-claim.v1',serial=c.SERIAL,phone_boot=c.PHONE_BOOT,uid=c.UID,
  task_id=TASK,generation=GEN,old_apk_sha256=c.APK115,new_apk_sha256=dep.artifact['signed_apk']['sha256'],
  signer_sha256=c.CERT,source=producer,config=config,origin=origin_ref,admission=admission_ref,output=str(output),
  automatic_retry=False,effect='one_fixed_same_signer_package_update',app_launch_authorized=False,private_edits_authorized=False)

def fresh_dispatch(pair,clock,point):
 """Bound the whole tail from the last complete wave, including all fsyncs.

 /proc/uptime has a 10 ms quantum. The later clock's upper bound plus the
 entire host tail deliberately overcounts the clock-read interval; it never
 resets the 1500 ms allowance at the claim or at intent persistence.
 """
 last=pair['last_phone_clock'];origin=pair['last_host_monotonic_ns']
 values=(point,origin,last['lower_ms'],last['upper_ms'],clock['lower_ms'],clock['upper_ms'])
 if not all(type(v) is int and v>0 for v in values):raise ValueError('exact positive freshness clocks required')
 if last['upper_ms']!=last['lower_ms']+9 or clock['upper_ms']!=clock['lower_ms']+9:
  raise ValueError('actual 10 ms proc uptime intervals required')
 if clock['lower_ms']<last['lower_ms']:raise ValueError('phone admission clock precedes complete wave')
 age=point-origin
 if not 0<=age<=1500000000:raise ValueError('complete wave to dispatch exceeds original 1500 ms host bound')
 upper=clock['upper_ms']+(age+999999)//1000000-last['lower_ms']
 if not 0<=upper<=1500:raise ValueError('complete wave to dispatch exceeds original 1500 ms conservative phone bound')
 return dict(schema='hepta.install117.dispatch-freshness.v2',last_host_monotonic_ns=origin,
  checked_monotonic_ns=point,whole_host_tail_ns=age,conservative_phone_age_upper_ms=upper,
  maximum_age_ms=1500,host_tail_origin='last_complete_wave',freshness_origin_reset=False,
  phone_clock_quantum_ms=10)

def process_allowed(dep,argv,purpose,out):
 c=dep.c;o=dep.o;a=dep.art;artifact=dep.artifact
 if purpose=='install117':return argv==o.ADB+['install','-r','--no-streaming',artifact['signed_apk']['path']]
 if purpose=='read-installed-apk':return len(argv)==len(o.ADB)+3 and argv[:-1]==o.ADB+['exec-out','cat'] and re.fullmatch(r'/data/app/[A-Za-z0-9_~.+=/-]+/base\.apk',argv[-1]) is not None
 if purpose=='verify-installed-signature':return argv[:-1]==[str(a.JAVA),'-jar',str(a.SIGNER),'verify','--verbose','--print-certs'] and Path(argv[-1]).parent==out
 return False

def installed(phone,dep,out,label,version,extra):
 c=dep.c;a=dep.art;artifact=dep.artifact;o=dep.o
 c.need(version in (115,117),'fixed old/new version')
 q={}
 def read(cmd,name,timeout=25):
  rc,raw=phone.command(cmd,label+'-'+name,timeout=timeout);c.same(rc,0,'complete current identity read')
  q[name]=c.put(out/(label+'-'+name+'.txt'),raw);return raw
 for name,cmd,wanted in (('serial',['getprop','ro.serialno'],c.SERIAL),('boot',['cat','/proc/sys/kernel/random/boot_id'],c.PHONE_BOOT),
  ('uid',['run-as',c.PKG,'id','-u'],str(c.UID))):c.same(read(cmd,name),(wanted+'\n').encode(),'current installed '+name)
 raw=read(['pm','path',c.PKG],'pm-path');lines=raw.decode().splitlines()
 c.need(len(lines)==1 and re.fullmatch(r'package:/data/app/[A-Za-z0-9_~.+=/-]+/base\.apk',lines[0]),'one actual installed APK path')
 path=lines[0][8:];expected=artifact['donor_apk'] if version==115 else artifact['signed_apk']
 c.same(read(['sha256sum',path],'device-sha',90),(expected['sha256']+'  '+path+'\n').encode(),'actual complete device APK SHA')
 full,q['full_apk']=extra(o.ADB+['exec-out','cat',path],label+'-full-apk','read-installed-apk',90)
 c.same(full,c.read_ref(expected),'complete installed byte readback equals signed artifact')
 sig,q['signature']=extra([str(a.JAVA),'-jar',str(a.SIGNER),'verify','--verbose','--print-certs',q['full_apk']['stdout']['path']],
  label+'-signature','verify-installed-signature',90)
 c.same(re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})$',sig.decode(),re.M),[c.CERT],
  'actual complete installed APK same signer')
 pkg=read(['dumpsys','package',c.PKG],'package').decode()
 c.need(re.search(r'(?m)^    (?:userId|appId)=10481$',pkg) and re.search(r'(?m)^    versionCode='+str(version)+r'\b',pkg)
  and re.search(r'(?m)^    versionName=0\.'+str(version)+r'\.0$',pkg),'actual PM UID and complete package version')
 q['current_controller']=dict(schema='hepta.recovery-controller-installation.v1',package=c.PKG,uid=c.UID,user_id=0,
  version_code=version,source_path=path,source_bytes=len(full),source_sha256=c.sha(full),signer_sha256=[c.CERT])
 return q

def process_replay(dep,row,argv,label,purpose,out,position):
 c=dep.c
 c.need(process_allowed(dep,argv,purpose,out),'only owned readback/signature/single117 process')
 c.fields(row,dict(schema='hepta.install117.process.v1',purpose=purpose,argv=argv,complete=True,exit_code=0,
  automatic_retry=False,main_screen_inputs=0,cover_screen_inputs=0,preceding_shell_commands=position),'complete exact actual process')
 c.same(row['metadata']['path'],str(out/(label+'.process.json')),'fixed actual process metadata path')
 c.same(c.obj(row['metadata']),{k:v for k,v in row.items() if k!='metadata'},'complete actual process metadata')
 c.same(row['stdout']['path'],str(out/(label+'.process.stdout')),'exact process stdout path')
 c.same(row['stderr']['path'],str(out/(label+'.process.stderr')),'exact process stderr path')
 c.same(c.read_ref(row['stderr']),b'','actual process stderr')
 c.same(c.obj(row['intent']),dict(argv=argv,purpose=purpose,automatic_retry=False),'actual intent before process')
 c.need(type(row['started_monotonic_ns']) is int and type(row['finished_monotonic_ns']) is int
  and 0<row['started_monotonic_ns']<=row['finished_monotonic_ns'],'actual monotonic process interval')
 return c.read_ref(row['stdout'])

def pair_join(dep,history,actual_ref,replay_ref,root,replay_root,label):
 c=dep.c;a=c.obj(actual_ref);b=c.obj(replay_ref)
 c.same(actual_ref,c.ref(root/(label+'.json')),'fixed actual pair container')
 c.same(replay_ref,c.ref(replay_root/(label+'.json')),'fixed replay pair container')
 c.need(len(a['waves'])==len(b['waves'])==2,'two complete actual waves')
 previous=None
 for i in range(2):
  sub=label+'/wave-'+str(i+1);c.same(a['waves'][i],c.ref(root/sub/'WAVE.json'),'fixed actual wave')
  c.same(b['waves'][i],c.ref(replay_root/sub/'WAVE.json'),'fixed replay wave')
  old=c.obj(a['waves'][i]);new=c.obj(b['waves'][i]);x=c.relative_refs(old,root);y=c.relative_refs(new,replay_root)
  c.need(type(old['started_monotonic_ns']) is int and type(old['finished_monotonic_ns']) is int
   and 0<old['started_monotonic_ns']<=old['finished_monotonic_ns'],'original complete wave host interval')
  if previous is not None:
   c.need(old['started_monotonic_ns']>=previous['finished_monotonic_ns']+200000000,'independent actual wave spacing')
   c.need(old['clock_before']['lower_ms']>=previous['clock_after']['lower_ms'],'actual phone wave ordering')
  previous=old
  c.need(old['clock_before']['lower_ms']<=old['clock_after']['lower_ms'],'actual phone within-wave ordering')
  path=sub+'/outer-recents-wave-'+str(i+1)+'/SNAPSHOT.json'
  c.same(old['task_census'],c.ref(root/path),'fixed complete actual snapshot')
  c.same(new['task_census'],c.ref(replay_root/path),'fixed complete replay snapshot')
  dep.r.snapshot_join(c,dep.o,old['task_census'],new['task_census'],history['state'])
  for name in ('started_monotonic_ns','finished_monotonic_ns'):x.pop(name);y.pop(name)
  # Only this proven container reference differs after all raw and semantic joins.
  y['task_census']=copy.deepcopy(x['task_census'])
  c.same(x,y,'all original wave semantics and noncontainer bytes')
 c.same(a['last_host_monotonic_ns'],previous['finished_monotonic_ns'],'original completion host clock')
 c.same(a['last_phone_clock'],previous['clock_after'],'original completion phone clock')
 x=c.relative_refs(a,root);y=c.relative_refs(b,replay_root)
 x.pop('last_host_monotonic_ns');y.pop('last_host_monotonic_ns')
 y['waves']=copy.deepcopy(x['waves']);c.same(x,y,'pair only aligns independently proven containers and host replay times')
 return a

def preservation(dep,before_map,after_map,history,closing):
 c=dep.c;s=dep.s
 bodies={name:None if closing[name] is None else c.read_ref(closing[name]) for name in ('control','latch','archive')}
 original=c.read_ref(history['files'][s.CONTROL])
 phase=s.verify_bodies(original,bodies['control'],bodies['latch'],bodies['archive'],True)
 c.same(phase,closing['phase'],'exact closing production startup shape')
 result=s.inventory_delta(before_map,after_map,phase,bodies)
 return dict(transition=phase,inventory=result)

def verify_result(result_ref,config,producer_ref):
 dep=dependencies(config);c=dep.c;q=dep.q;o=dep.o;r=c.obj(result_ref);root=Path(result_ref['path']).parent
 c.fields(r,dict(schema=SCHEMA,ok=True,source=producer_ref,config=config,phone_inputs=0,activity_launches=0,
  root_commands=0,private_mutations=0,direct_task_removals=0,signals_sent=0,automatic_retry=False,
  install_dispatch_attempted=True,install_invocations=1,business_started=False,physical_history_frozen=False,
  app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,operation_lock_acquired=True),
  'actual one blocked-preserving update')
 c.read_ref(producer_ref);c.same(r['artifact'],dep.artifact,'actual complete signed117 provenance')
 parent=Path(config['host_replay_parent']);parent.mkdir(mode=0o700,exist_ok=True)
 audit=c.mkdir(parent/('verify-'+uuid.uuid4().hex));history=origin(dep,c.mkdir(audit/'origin'))
 c.same(c.obj(r['origin']),history,'full original115 archive and historical census replay')
 recovered=recovery(dep,config,history,c.mkdir(audit/'recovery'))
 dep.recovery_source.join(c,r['recovery'],recovered)
 c.same(r['host_state_before'],r['host_state_after'],'actual original host state bytes/descriptors preserved')
 c.same(r['host_state_after'],host_state(dep,history),'original host state is still exact')
 rows=dep.r.command_index(c,root);c.same(rows,r['shell_commands'],'all actual command streams enumerated')
 work=c.mkdir(audit/'installation');data=dep.r.data_phone(c,o,work,copy.deepcopy(history['state']),rows);data.process_position=0
 def extra(argv,label,purpose,timeout=90):
  index=data.process_position;c.need(index<len(r['processes']),'actual process journal exhausted');data.process_position+=1
  if purpose=='verify-installed-signature':argv=argv[:-1]+[str(root/(label.replace('-signature','-full-apk')+'.process.stdout'))]
  row=r['processes'][index];raw=process_replay(dep,row,argv,label,purpose,root,data.position);return raw,row
 before=installed(data,dep,work,'before',115,extra)
 first_originals=q.full_originals(data,history,work,'before-originals',recovered)
 first_custody=q.custody(data,history,recovered,work,'before-custody')
 first_private,first_map=q.inventory(data,history,work,'before')
 first,_=q.capture_pair(data,o,history,work,'admission',False);first_ref=c.put(work/'admission.json',first)
 clock=q.clock(data,work,'admission-clock')
 raw,process=extra(o.ADB+['install','-r','--no-streaming',dep.artifact['signed_apk']['path']],'install117','install117',180)
 c.need(raw.splitlines() and raw.splitlines()[-1]==b'Success','original package manager success')
 after=installed(data,dep,work,'after',117,extra)
 last,_=q.capture_pair(data,o,history,work,'post-install',True);last_ref=c.put(work/'post-install.json',last)
 last_originals=q.full_originals(data,history,work,'after-originals',recovered)
 last_custody=q.custody(data,history,recovered,work,'after-custody',True)
 custody_equal(dep,first_custody,last_custody)
 last_private,last_map=q.inventory(data,history,work,'after')
 closing=q.session_snapshot(data,history,work,'closing',True)
 preserved=preservation(dep,first_map,last_map,history,closing)
 current_clock=q.clock(data,work,'current-request-clock')
 current_request=dep.recovery_source.verify_current_request(dep.current_host,dep.current_host_ref,dep.artifact,history,last_originals,closing,
  after['current_controller'],current_clock,c.mkdir(work/'current-request'))
 dep.recovery_source.current_request_join(c,r['current_request'],current_request)
 c.same(current_request['replay']['recorded_owned_identity'],recovered['recorded_owned_identity'],'same typed original115 custody under current117 controller')
 for name in ('control','journal'):
  a=last_custody['original_globals'][name];b=closing['observations'][name]
  c.same(dep.recovery_source.object_projection(c,a),dep.recovery_source.object_projection(c,b),'post-update global original stable through closing '+name)
 c.same(closing['phase'],c.obj(last['waves'][-1])['session_after']['phase'],'post waves and complete private preservation share one phase')
 c.same(data.position,len(rows),'every actual read consumed once')
 c.same(data.process_position,len(r['processes']),'every actual process consumed once');c.same(len(r['processes']),5,'exact five processes')
 for name,value in [('before_installation',before),('after_installation',after)]:
  expected=copy.deepcopy(r[name]);actual=copy.deepcopy(value)
  for key in ('serial','boot','uid','pm-path','device-sha','package'):
   c.same(c.read_ref(expected[key]),c.read_ref(actual[key]),'complete current installed raw '+key);actual[key]=expected[key]
  c.same(actual,expected,'complete installed APK/PM/UID/signature identity')
 for name,value in [('before_originals',first_originals),('after_originals',last_originals),('before_custody',first_custody),('after_custody',last_custody),('closing',closing)]:
  c.same(c.relative_refs(r[name],root),c.relative_refs(value,work),'all complete original body refs '+name)
 for name,value,mapping in [('before_private',first_private,first_map),('after_private',last_private,last_map)]:
  expected=r[name];c.same(c.read_ref(expected['raw']),c.read_ref(value['raw']),'complete original inventory wire')
  c.same(c.obj(expected['map']),mapping,'full inventory projection');c.same(expected['derivation'],value['derivation'],'fixed full roots')
 c.same(r['preservation'],preserved,'complete source-bound private preservation')
 c.same(c.relative_refs(r['current_request_clock'],root),c.relative_refs(current_clock,work),'original post-read actual current-Request clock')
 old=pair_join(dep,history,r['admission'],first_ref,root,work,'admission')
 new=pair_join(dep,history,r['post_census'],last_ref,root,work,'post-install')
 c.same(c.read_ref(r['admission_clock']['raw']),c.read_ref(clock['raw']),'complete actual dispatch clock bytes')
 c.same({k:v for k,v in r['admission_clock'].items() if k!='raw'},{k:v for k,v in clock.items() if k!='raw'},'actual dispatch clock value')
 stamp=r['admission_host_monotonic_ns'];c.need(type(stamp) is int and stamp<=process['started_monotonic_ns'],'original claim precedes dispatch')
 c.same(r['preclaim_freshness'],fresh_dispatch(old,clock,stamp),'actual whole-tail freshness before claim')
 c.same(r['dispatch_freshness'],fresh_dispatch(old,clock,process['started_monotonic_ns']),'actual whole-tail freshness after all fsyncs')
 c.need(c.obj(new['waves'][0])['started_monotonic_ns']>=process['finished_monotonic_ns'],'post checks follow actual PM completion')
 c.same(r['install'],process,'unique actual install process')
 claim=r['install_claim'];c.same(claim['path'],str(claim_path(dep)),'unique immutable host update claim')
 c.same(c.obj(claim),claim_value(dep,config,producer_ref,r['origin'],r['admission'],root),'complete exact consumed claim')
 return dict(schema=PROOF,verified=True,task_id=TASK,generation=GEN,result=result_ref,producer=producer_ref,config=config,
  origin=history,current_controller=after['current_controller'],donor_controller=before['current_controller'],
  source_manifest=dep.artifact['source_manifest'],signed_apk=dep.artifact['signed_apk'],assembly_result=dep.artifact['assembly'],
  sdk_result=dep.artifact['sdk_result'],source_freeze=dep.artifact['source_freeze'],artifact=dep.artifact,
  maintenance_cleanup=r['recovery']['maintenance_cleanup'],independent_absence=r['recovery']['independent_absence'],
  current_request=r['current_request'],startup_transition=preserved['transition'],private_custody=r['after_custody'],
  original_archive=HISTORICAL_ARCHIVE,historical_census=HISTORICAL_CENSUS,fresh_preinstall_absence=r['admission'],
  post_install_absence=r['post_census'],preservation=preserved,original_task_outcome_preserved=True,
  original_control_preserved=True,original_background_journal_preserved=True,all8_task_original_bodies_preserved=True,retained_key_preserved=True,retained_claim_preserved=True,maintenance_code_preserved=True,
  same_signer=True,all32_native_payloads_unchanged=True,full_APK_readback_verified=True,
  install_invocations=1,automatic_retry=False,host_claim=claim,all_actual_shell_commands_consumed=len(rows),
  all_actual_processes_consumed=5,host_replay_directory=str(audit),new_phone_capture=False,phone_operations=0,
  current_phone_admission_granted=False,app_persisted_commit=False,journal_retired=False,
  control_session_acknowledged=False,business_started=False,business_qualified=False)
