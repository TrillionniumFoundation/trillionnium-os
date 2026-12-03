#!/usr/bin/env python3
"""UNBOUND official118 business Clear and separate ACK, only inside one owned virtual screen."""
from pathlib import Path
import argparse,fcntl,hashlib,json,os,re,shlex,stat,subprocess,sys,time,types,uuid
sys.dont_write_bytecode=True
CONTEXT_REF=None
BINDING_REF=None

def context():
 if not(type(CONTEXT_REF) is dict and type(BINDING_REF) is dict):
  raise ValueError('UNBOUND: Root must bind the completed actual118 installation and reviewed UI sources')
 p=Path(CONTEXT_REF['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
 if not(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
  and set(CONTEXT_REF)=={'path','bytes','sha256'} and (len(raw),hashlib.sha256(raw).hexdigest())==(CONTEXT_REF['bytes'],CONTEXT_REF['sha256'])
  and all(getattr(a,k)==getattr(z,k) for k in ('st_dev','st_ino','st_mode','st_nlink','st_uid','st_size','st_mtime_ns','st_ctime_ns'))):
  raise ValueError('complete bound UI context changed')
 m=types.ModuleType('official118_recovery_context');m.__file__=str(p)
 exec(compile(raw,str(p),'exec'),m.__dict__);return m

def verifier(binding,kind,args,out,label):
 c=binding['dep'].c;ready=binding['ready'];g=binding['guard']
 g.need(kind in ('business','ack'),'only complete production business/ACK archive replay')
 env=dict(os.environ)
 for name in ('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','CLASSPATH'):env.pop(name,None)
 argv=list(ready[kind+'_argv_prefix'])+list(map(str,args));started=time.monotonic()
 p=subprocess.run(argv,env=env,stdin=subprocess.DEVNULL,capture_output=True,timeout=30)
 row=dict(argv=argv,exit_code=p.returncode,elapsed_seconds=time.monotonic()-started,phone_operations=0,
  stdout=c.put(out/(label+'.stdout'),p.stdout),stderr=c.put(out/(label+'.stderr'),p.stderr))
 c.put(out/(label+'.json'),row)
 g.need(p.returncode==0 and p.stderr==b'','complete production '+kind+' archive replay refused; original streams retained')
 return g.decode(p.stdout)

def recovery_phone_class(o):
 class RecoveryPhone(o.Phone):
  def __init__(self,out,fd,state,binding,session):
   super().__init__(out,fd,state)
   self.operator=o;self.binding=binding;self.session_dir=session;self.gate_number=0
   self.private_reads={};self.private_meta={};self.path_joins={};self.path_gate=None
   self.critical=None;self.membership_critical=None;self.recovery_action=None
  def allow(self,cmd):
   if cmd==['settings','get','global','boot_count']:return
   return super().allow(cmd)
  def installed(self):
   value=super().installed();g=self.binding['guard'];controller=self.binding['current_controller']
   _,raw=self.command(['pm','path',g.PKG],'recovery118-current-controller-path')
   g.same(raw,('package:'+controller['source_path']+'\n').encode(),'current118 exact installation path')
   return dict(value,current_controller=controller)
  def private(self,path,optional=False):
   g=self.binding['guard'];pp=self.binding['pp']
   g.need(type(path) is str and re.fullmatch(r'(files|shared_prefs)/[A-Za-z0-9_./-]+',path)
    and all(x not in ('','.','..') for x in path.split('/')),'fixed private relative path')
   q=shlex.quote(path);parts=path.split('/');parents=['/'.join(parts[:i]) for i in range(1,len(parts))]
   script='for hepta_parent in '+' '.join(shlex.quote(x) for x in parents)+'; do [ -d "$hepta_parent" ] && [ ! -L "$hepta_parent" ] || exit 41; done; '
   script+='if [ -f '+q+' ] && [ ! -L '+q+' ]; then '
   script+='hepta_meta=$(stat -c \'%u %a %h %s %d %i %Y %Z\' '+q+') || exit 42; '
   script+='printf \'HEPTA-PRIVATE-READ-1\\n%s\\n\' "$hepta_meta"; head -c 4194305 '+q+' || exit 43; '
   script+='printf \'\\nHEPTA-PRIVATE-END-1\\n\'; stat -c \'%u %a %h %s %d %i %Y %Z\' '+q+'; '
   script+='elif [ -e '+q+' ] || [ -L '+q+' ]; then exit 41; else exit 40; fi'
   self.scripts.add(script);rc,raw=self.command(['run-as',g.PKG,'sh','-c',script],'recovery118-private-read',allowed=(0,40) if optional else (0,))
   if rc==40:
    g.same(raw,b'','complete absent private read');self.private_reads[path]='absent';return None
   g.need(raw.startswith(b'HEPTA-PRIVATE-READ-1\n'),'complete private read framing')
   header,sep,body=raw[len(b'HEPTA-PRIVATE-READ-1\n'):].partition(b'\n');g.need(sep==b'\n','complete private metadata')
   meta=pp.file_meta(header,path);size=int(meta[3]);suffix=b'\nHEPTA-PRIVATE-END-1\n'+header+b'\n'
   g.need(len(body)==size+len(suffix) and body[size:]==suffix,'full private bytes and metadata bracket differ')
   value=body[:size];self.private_reads[path]=g.sha(value);self.private_meta[path]=meta;return value
  def private_hash(self,path):
      b=self.binding;g=b['guard'];pp=b['pp']
      g.same(path,g.KEY,'only the exact retained key may use the hash-only reader')
      q=shlex.quote(path);parts=path.split('/');parents=['/'.join(parts[:i]) for i in range(1,len(parts))]
      script='for hepta_parent in '+' '.join(shlex.quote(x) for x in parents)+'; do [ -d "$hepta_parent" ] && [ ! -L "$hepta_parent" ] || exit 41; done; '
      script+='[ -f '+q+' ] && [ ! -L '+q+' ] || exit 40; '
      script+="hepta_meta=$(stat -c '%u %a %h %s %d %i %Y %Z' "+q+') || exit 42; '
      script+="printf 'HEPTA-PRIVATE-HASH-1\\n%s\\n' \"$hepta_meta\"; sha256sum "+q+" || exit 43; stat -c '%u %a %h %s %d %i %Y %Z' "+q
      self.scripts.add(script);rc,raw=self.command(['run-as',g.PKG,'sh','-c',script],'recovery118-retained-key-hash-only')
      rows=raw.splitlines();g.need(rc==0 and raw.endswith(b'\n') and len(rows)==4
        and rows[0]==b'HEPTA-PRIVATE-HASH-1' and rows[1]==rows[3],'complete key metadata/hash bracket')
      meta=pp.file_meta(rows[1],path);match=re.fullmatch(rb'([0-9a-f]{64})  '+re.escape(path.encode()),rows[2])
      g.need(match is not None,'full exact key SHA output')
      value=dict(bytes=int(meta[3]),sha256=match[1].decode())
      g.same(value,dict(bytes=492,sha256=g.KEY_SHA),'original retained key commitment is unchanged')
      self.private_reads[path]=value['sha256'];self.private_meta[path]=meta
      return value

  def save_private(self,path,out,name,optional=False):
      raw=self.private(path,optional)
      if raw is not None:self.binding['dep'].c.put(out/name,raw)
      return raw

  def join_private_path(self,absolute,relative,raw):
   b=self.binding;g=b['guard'];pp=b['pp'];route=pp.route(absolute,relative)
   g.need(self.private_reads.get(relative)==g.sha(raw) and relative in self.private_meta,'complete relative read before object join')
   query=pp.script(route);self.scripts.add(query)
   _,output=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-private-path-join')
   proof=pp.verify(output,route,g.sha(raw),len(raw),self.private_meta[relative]);self.path_joins[absolute]=proof
   if self.path_gate is not None:b['dep'].c.put(self.path_gate/('PATH-JOIN-%03d.json'%len(self.path_joins)),proof)
   return proof
  def join_relative_private(self,relative,raw):
   g=self.binding['guard'];self.binding['pp'].route('/data/user/0/'+g.PKG+'/'+relative,relative)
   query='readlink -f '+shlex.quote(relative);self.scripts.add(query)
   _,output=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-relative-canonical-path')
   g.need(output.endswith(b'\n') and output.count(b'\n')==1,'one actual canonical private path')
   return self.join_private_path(output[:-1].decode('ascii'),relative,raw)
  def list_private(self,kind):
      g=self.binding['guard']
      if kind=='pending':
          query="find files -mindepth 1 -maxdepth 1 -name 'control-session.recovery-pending-*' -print"
          pattern=r'files/control-session\.recovery-pending-[0-9a-f]{32}\.record'
      elif kind=='business':
          query="find files/session-recovery -mindepth 2 -maxdepth 2 \\( -path 'files/session-recovery/business-absence-*/receipt.json' -o -path 'files/session-recovery/business-live-absence-*/receipt.json' \\) -print"
          pattern=r'files/session-recovery/business-(?:live-)?absence-'+g.UUID.pattern+r'/receipt\.json'
      else:raise ValueError('unknown fixed recovery private listing')
      self.scripts.add(query);_,raw=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-list-'+kind)
      g.need(len(raw)<=65536 and (not raw or raw.endswith(b'\n')),'complete bounded private listing')
      rows=raw.decode('ascii').splitlines();g.need(len(rows)<=256 and len(rows)==len(set(rows)),'complete unique private membership')
      g.need(all(re.fullmatch(pattern,x) for x in rows),'closed recovery private membership')
      return sorted(rows)
  def directory_members(self,relative):
      g=self.binding['guard'];g.need(re.fullmatch(r'files/session-recovery/business-absence-'+g.UUID.pattern,relative),'one full business recovery directory')
      query='find '+shlex.quote(relative)+' -mindepth 1 -maxdepth 1 -print';self.scripts.add(query)
      _,raw=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-business-membership')
      g.need(len(raw)<=32768 and (not raw or raw.endswith(b'\n')),'complete bounded business membership')
      rows=raw.decode('ascii').splitlines();g.need(len(rows)<=64 and len(rows)==len(set(rows)),'one complete business member set')
      g.need(all(re.fullmatch(re.escape(relative)+r'/[A-Za-z0-9_.-]+',x) for x in rows),'no nested business member')
      return sorted(rows)
  def original_membership(self):
      b=self.binding;g=b['guard'];root='files/control-tasks/'+g.TASK;expected=set(b['task_originals'])
      g.need(len(expected)==8 and all(re.fullmatch(re.escape(root)+r'/[A-Za-z0-9_.-]+',x) for x in expected),'original eight task members only')
      query='find '+shlex.quote(root)+' -mindepth 1 -maxdepth 1 -print';self.scripts.add(query)
      _,raw=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-original-membership')
      g.need(len(raw)<=65536 and raw.endswith(b'\n'),'complete original membership')
      rows=raw.decode('ascii').splitlines();g.same(len(rows),len(set(rows)),'no duplicated original member')
      g.same(set(rows),expected,'exact original eight files, no additions or removals')
      return sorted(rows)
  def read_clear(self,out):
      b=self.binding;g=b['guard'];c=b['dep'].c;matched=[]
      for path in self.list_private('business'):
          raw=self.private(path);value=g.decode(raw)
          if value.get('task_id')==g.TASK and value.get('generation')==g.GEN:matched.append((path,raw,value))
      g.need(len(matched)<=1,'one actual typed Clear receipt for the original custody')
      if not matched:return None
      path,raw,value=matched[0];rid=value.get('request_id');kind=g.clear_kind(value)
      g.need(g.UUID.fullmatch(str(rid)) and kind=='business-absence-'
        and path=='files/session-recovery/'+kind+rid+'/receipt.json','full official Clear request directory')
      root=path.rsplit('/',1)[0]
      manifest=self.private(root+'/manifest.json');archive=self.private(root+'/originals.bin')
      mf=c.put(out/'business-manifest.json',manifest);ar=c.put(out/'business-originals.bin',archive);receipt=c.put(out/'business-receipt.json',raw)
      for key,name,data in (('original_manifest','manifest.json',manifest),('complete_original_archive','originals.bin',archive)):
          g.relative_original(value[key],name,data);self.join_relative_private(root+'/'+name,data)
      expected=sorted(root+'/'+name for name in ('receipt.json','manifest.json','originals.bin'))
      g.same(self.directory_members(root),expected,'complete successful business receipt directory')
      replay=verifier(b,'business',[mf['path'],ar['path'],receipt['path']],out,'actual-business-clear')
      g.verify_migrated_clear(raw,manifest,replay,b)
      originals=g.verify_originals_replay(replay,b['identity'])
      g.need('control-session.json' in originals,'complete actual CAS control archive')
      self.clear_membership={root:expected}
      return dict(request_id=rid,receipt_sha256=g.sha(raw),sha256=g.sha(raw),path=path,replay=replay,
        original_files=originals,archived_current_control_sha256=originals['control-session.json']['sha256'],
        captured_receipt=receipt,captured_manifest=mf,captured_archive=ar,business_directory=root,members=expected,
        historical_task_still_failed=True,original_task_resumed=False)
  def capture_ack(self,current,clear,out):
   b=self.binding;g=b['guard'];c=b['dep'].c;tx=g.decode(current).get('recovery_transaction_id')
   g.need(g.ID.fullmatch(str(tx)),'actual complete ACK transaction identity')
   target=c.mkdir(out/'ack');c.mkdir(target/'raw');pending=self.list_private('pending')
   names=['control-session.json','control-session.interrupted.json','control-session.json.bak','control-session.json.new']
   names += [n[len('files/'):] for n in pending]
   prefix='session-acknowledgements/'+tx+'/'
   prep=self.private('files/'+prefix+'PREPARE.record');fields=g.recovery_record(prep)
   count=int(fields['original_count']);g.need(4<=count<=36,'bounded complete ACK original set')
   names += [prefix+n for n in g.ACK_RECORDS]+[prefix+('original-%03d.bin'%i) for i in range(count)]
   table=['HEPTA-ACK-CAPTURE-1'];index=0;captured={}
   for name in sorted(set(names)):
    body=self.private('files/'+name,True)
    captured[name]=body
    if body is None:table.append(name+'\tabsent\t0\tabsent\t-')
    else:
     fname='raw/%03d.bin'%index;index+=1;c.put(target/fname,body)
     table.append(name+'\tpresent\t'+str(len(body))+'\t'+g.sha(body)+'\t'+fname)
   c.put(target/'FILES.tsv',('\n'.join(table)+'\n').encode('ascii'))
   c.put(target/'PENDING.txt',('HEPTA-CAPTURED-PENDING-1\n'+''.join(n[len('files/'):]+'\n' for n in pending)).encode('ascii'))
   g.same(captured[prefix+'PREPARE.record'],prep,'complete PREPARE unchanged through capture')
   proof=verifier(b,'ack',[target,g.UID,tx],out,'actual-ack');g.verify_ack_control(current,proof)
   link=g.verify_ack_origin(proof,captured,clear)
   g.same(self.private(g.CONTROL),current,'actual ACK current control stable');g.same(self.list_private('pending'),pending,'actual ACK pending membership stable')
   return dict(schema='hepta.885e9c.official118-ack-capture.v1',production_replay=proof,clear_origin_link=link,
    file_table=c.ref(target/'FILES.tsv'),pending=c.ref(target/'PENDING.txt'),fresh_admission_granted=False)
  def current_critical(self,expected=None):
   b=self.binding;g=b['guard'];pp=b['pp'];batch=b['batch'];paths=sorted(expected or self.critical or {})
   g.need(paths and all(re.fullmatch(r'files/[A-Za-z0-9_./-]+',p) and '..' not in p.split('/') for p in paths),'complete critical file set')
   if self.membership_critical is not None:
    g.same(self.original_membership(),self.membership_critical['originals'],'original membership immediately before effect')
    g.same(self.list_private('business'),self.membership_critical['business'],'recovery request membership immediately before effect')
    g.same(self.list_private('pending'),self.membership_critical['pending'],'ACK pending membership immediately before effect')
    for root,rows in getattr(self,'clear_membership',{}).items():g.same(self.directory_members(root),rows,'complete Clear membership immediately before effect')
   joins=[self.path_joins[key] for key in sorted(self.path_joins)]
   plan=batch.build_plan(pp,paths,joins);query=batch.script(plan);self.scripts.add(query)
   _,raw=self.command(['run-as',g.PKG,'sh','-c',query],'recovery118-critical-recheck-batched')
   return batch.verify(pp,raw,plan,joins,expected)
  def idle(self):return self.binding['gate'].idle(self)
  def before_create(self):
   g=self.binding['guard'];g.need('recovery_creation_phase' not in self.state,'new outer already prepared')
   self.idle();phase=self.state['last_recovery_phase'];g.action_allowed('create',phase,self.state)
   self.state['recovery_creation_phase']=phase;self.state['recovery_creation_gate']=self.state['last_recovery_gate']
  def after_prefill(self,old):
   b=self.binding;g=b['guard'];phase=self.state.get('recovery_creation_phase');before=b['dep'].c.obj(self.state['recovery_creation_gate'])
   g.need(phase in ('UNRECONCILED','CLEARED') and before['phase']==phase,'complete precreate phase required')
   self.idle();g.same(self.state['last_recovery_phase'],phase,'same typed phase through ordinary startup')
   after=b['dep'].c.obj(self.state['last_recovery_gate'])
   g.same(before['installation'],after['installation'],'same independent current118 installation')
   if phase=='CLEARED':
    for key in ('request_id','receipt_sha256','archived_current_control_sha256','path'):
     g.same(before['clear'][key],after['clear'][key],'same typed prior commit across prefill '+key)
  def recovery_release_gate(self,current):
   g=self.binding['guard'];fresh=self.idle();g.same(fresh,current,'same observed session before owned outer release')
   g.action_allowed('release',self.state['last_recovery_phase'],self.state)
  def wire(self,argv,label,timeout=20,allowed=(0,),deadline=None):
   b=self.binding;g=b['guard'];c=b['dep'].c
   g.need(label not in ('ordinary-start','ordinary-stop'),'business Start and Stop are unavailable in recovery')
   if label=='ordinary-ui-input':
    action=self.recovery_action;g.need(action in ('scroll','reconcile','ack-begin','ack-confirm'),'no generic UI input')
    g.action_allowed(action,self.state['last_recovery_phase'],self.state)
    self.current_critical(self.critical)
    g.need(deadline is not None and time.monotonic()<deadline,'unchanged final1.5s input deadline')
    if action=='reconcile':
     claim=c.put(Path(b['cfg']['output_root'])/'reconcile-attempt.json',dict(schema='hepta.885e9c.official118-clear-once.v1',
      task_id=g.TASK,generation=g.GEN,binding=b['source_ref'],installed118=b['cfg']['installed118'],
      current_controller=b['current_controller'],reviewed_inspection=self.state['last_recovery_dispatch_review'],
      automatic_retry=False,original_business_effect_replayed=False))
     self.state['reconcile_once_claim']=claim
    if action=='scroll':self.state['recovery_scroll_count']=self.state.get('recovery_scroll_count',0)+1
    else:self.state.setdefault('recovery_attempts',{})[action]=True
    self.state['last_recovery_dispatch']=dict(action=action,automatic_retry=False,host_monotonic=time.monotonic())
    o.persist(self.session_dir,self.state)
   return super().wire(argv,label,timeout,allowed,deadline)
 return RecoveryPhone

def reviewed_action(phone,b,state,out,session,args):
 g=b['guard'];o=phone.operator;phone.idle();g.action_allowed(args.command,state['last_recovery_phase'],state)
 receipt=g.decode(o.ref_read(state['latest_inspection']));ob=g.decode(o.ref_read(receipt['observation']))
 alias=types.SimpleNamespace(**vars(args));alias.start_task=False;alias.business_seconds=1;alias.command='scroll' if args.command=='scroll' else 'tap'
 if args.command!='scroll':
  g.same(args.node_text,g.BUTTONS[args.command],'exact actual recovery button label')
  if args.command=='ack-confirm':g.need(any(n.get('text')=='保留旧任务，建立新会话' for n in o.focused(ob,state)),'separate actual ACK confirmation dialog')
 node=o.target_node(ob,state,alias)
 if args.command=='scroll':g.need(node.get('scrollable') is True and node.get('class') in ('android.widget.ScrollView','org.trillionnium.hepta.local.HeptaScrollView'),'only the ordinary recovery page may scroll')
 phone.recovery_action=args.command;state['last_recovery_dispatch_review']=dict(state['latest_inspection'])
 return o.input_once(phone,state,out,session,alias)

def main():
 cb=context()
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument('command',choices=('create','status','capture','scroll','reconcile','ack-begin','ack-confirm','release','verify-cleanup'))
 ap.add_argument('--capture-receipt',type=Path);ap.add_argument('--frame-sha256');ap.add_argument('--node-text');ap.add_argument('--node-id')
 for key in ('x','y','x2','y2'):ap.add_argument('--'+key,type=int)
 ap.add_argument('--duration',type=int,default=400);args=ap.parse_args()
 b=cb.load_binding(BINDING_REF,Path(__file__).resolve(),CONTEXT_REF);o=cb.load_support(b);g=b['guard'];c=b['dep'].c;b['verifier']=verifier
 o.verify_host_code();session=Path(b['cfg']['session_path']);root=Path(b['cfg']['output_root'])
 g.need(root.is_dir() and root.resolve()==root and root.parent==cb.R,'Root-created fixed recovery output directory required')
 if args.command=='create':session.mkdir(mode=0o700,exist_ok=False)
 else:g.need(session.is_dir() and session.resolve()==session,'same existing owned recovery session')
 if args.command in g.BUTTONS or args.command=='scroll':
  g.need(args.capture_receipt is not None and g.H.fullmatch(str(args.frame_sha256)),'reviewed actual frame required')
  g.need(type(args.x) is int and type(args.y) is int and 0<=args.x<720 and 0<=args.y<1280,'bounded owned coordinates')
  if args.command=='scroll':g.need(type(args.x2) is int and type(args.y2) is int and 0<=args.x2<720 and 0<=args.y2<1280 and 100<=args.duration<=1000,'bounded owned scroll')
 out=c.mkdir(session/('entry-'+str(time.time_ns())+'-'+args.command))
 result=dict(schema='hepta.885e9c.official118-recovery-ui-result.v1',command=args.command,source=b['producer'],binding=BINDING_REF,
  installed118=b['cfg']['installed118'],PHONE_READY=False,ordinary_business_admission=False,main_screen_inputs=0,
  cover_screen_inputs=0,business_app_inputs=0,automatic_retry=False,original_business_effect_replayed=False)
 fd=None;locked=False;state=None
 try:
  before=o.LOCK.lstat();g.need(stat.S_ISREG(before.st_mode) and before.st_nlink==1 and (before.st_dev,before.st_ino)==o.LOCK_ID,'canonical operation lock identity')
  fd=os.open(o.LOCK,os.O_RDWR|os.O_NOFOLLOW);fcntl.flock(fd,fcntl.LOCK_EX|fcntl.LOCK_NB);locked=True
  opened=os.fstat(fd);g.same((opened.st_dev,opened.st_ino),o.LOCK_ID,'same opened canonical lock')
  if args.command=='create':
   old=b['origin']['state'];owner=old['owner'];g.same(g.sha(owner.encode()),g.OWNER,'original owner bytes')
   g.need(not (root/'reconcile-attempt.json').exists(),'previous Clear claim remains consumed; no new outer rearming')
   state=dict(schema=g.STATE_SCHEMA,recovery_binding_sha256=b['raw_sha256'],apk_sha256=o.APK,source_head=None,
    source_manifest_sha256=o.SOURCE_MANIFEST_SHA,owner=owner,owner_sha256=g.OWNER,selection_mode='automatic_saved_targets',
    automatic_list_sha256=old['automatic_list_sha256'],automatic_instance_key=old['automatic_instance_key'],
    target_package='ctrip.android.view',target_user=10,remote='/data/local/tmp/hepta-vdisplay-profile-'+uuid.uuid4().hex,
    host_boot=o.HOST_BOOT,phone_boot=o.PHONE_BOOT,host_started_monotonic=time.monotonic(),physical_change_latched=False,
    main_screen_inputs=0,cover_screen_inputs=0,business_app_inputs=0,status='RECOVERY_CREATING',helper_dex_sha256=o.owned.DEX_SHA,
    ordinary_business_admission=False,PHONE_READY=False,recovery_attempts={},
    reconciliation_origin='official118_permission_exit_with_preserved115_history')
  else:
   raw=c.regular(session/'STATE.json');c.put(out/'STATE-LOADED.json',raw);state=g.decode(raw)
   g.fields(state,dict(schema=g.STATE_SCHEMA,recovery_binding_sha256=b['raw_sha256'],source_head=None,
    apk_sha256=o.APK,source_manifest_sha256=o.SOURCE_MANIFEST_SHA,host_boot=o.HOST_BOOT,phone_boot=o.PHONE_BOOT,
    owner_sha256=g.OWNER,PHONE_READY=False,ordinary_business_admission=False,
    reconciliation_origin='official118_permission_exit_with_preserved115_history'),'same one owned recovery session')
  c.put(out/'STATE-BEFORE.json',state)
  phone=recovery_phone_class(o)(out,fd,state,b,session);phone.lock_check();o.capture_wrapper(phone);result['installed']=phone.installed()
  if args.command=='create':
   state['_prepared_out']=str(out);o.automatic_read_choice(phone,state,out,'create');phone.before_create()
   result.update(o.create(phone,state,out,session))
  elif args.command=='status':result.update(control=phone.idle(),phase=state['last_recovery_phase'])
  elif args.command=='capture':
   phone.idle();before=o.physical(phone,out,'before-capture',state);review=c.mkdir(out/'review');o.inspect(phone,state,review,True)
   after=o.physical(phone,out,'after-capture',state);c.put(out/'PHYSICAL-POWER-COMPARISON.json',o.power_equal(before,after,state))
   result.update(phase=state['last_recovery_phase'],inspection=c.ref(review/'INSPECTION.json'))
  elif args.command in g.BUTTONS or args.command=='scroll':result.update(reviewed_action(phone,b,state,out,session,args))
  elif args.command=='release':result.update(o.stop_helper(phone,state,out))
  else:result.update(o.verify_cleanup(phone,state,out))
  phone.installed();result['passed']=True
 except BaseException as error:
  result.update(passed=False,error=type(error).__name__+': '+str(error),
   cleanup_note='No automatic input retry. Preserve the original task. Only this owned outer release or original TTL remains available.')
 finally:
  try:
   if locked and state is not None:o.persist(session,state);c.put(out/'STATE-AFTER.json',state);result['state']=c.ref(out/'STATE-AFTER.json')
  finally:
   if fd is not None:
    try:
     if locked:fcntl.flock(fd,fcntl.LOCK_UN)
    finally:os.close(fd)
  result.update(evidence_dir=str(out),operation_lock_acquired=locked);c.put(out/'RESULT.json',result);print(cb.encoded(result).decode(),end='')
 return 0 if result.get('passed') else 1

if __name__=='__main__':
 try:raise SystemExit(main())
 except ValueError as error:print(str(error),file=sys.stderr);raise SystemExit(78)
