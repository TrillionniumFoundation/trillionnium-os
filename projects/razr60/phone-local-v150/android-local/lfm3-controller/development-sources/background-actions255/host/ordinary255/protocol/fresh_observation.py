"""Fresh recovery-only census. No historical host observation is an authority.
The capture/observe functions below are retained verbatim from the pinned helper
protocol. Task and physical parsing here is a new, current-raw implementation,
scoped to BackgroundControlActivity and this fresh helper's display/task.
Unrelated profile or user tasks are recorded and never moved or dismissed.
"""
import json,re,shlex,time,uuid,types
from ui_common import need,sha
import physical_power
PACKAGE='org.trillionnium.hepta.local'
COMPONENT=PACKAGE+'/'+PACKAGE+'.BackgroundControlActivity'
AFFINITY='10481:'+PACKAGE+'.background_control'
PHYSICAL={0:'local:4630947043778501779',1:'local:4630947043778501780'}

class ObservationIncoherent(RuntimeError):
    """Complete sequential reads cannot be joined; grants no action/replay."""
    def __init__(self, message, details=None):
        super().__init__(message)
        self.details=details

class IsolationViolation(RuntimeError):
    """Positive identity/owned-escape evidence, never an observation retry."""

def isolation_need(ok,message):
    if not ok:
        raise IsolationViolation(message)

def checked(raw,header):
    need(isinstance(raw,bytes) and 0<len(raw)<=8*1024*1024,'complete bounded dump required')
    s=raw.decode('utf-8')
    need(s.startswith(header+'\n') and (s.endswith('\n') or header=='ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)') and '\x00' not in s
         and not re.search(r'(?i)dump timed out|permission denial|exception while dumping|output truncated',s),
         'dump header/completeness differs')
    return s

def one(pattern,text,label,flags=re.M):
    rows=re.findall(pattern,text,flags)
    need(len(rows)==1,label+' is missing or ambiguous')
    return rows[0]

def component(value):
    need(isinstance(value,str) and re.fullmatch(r'[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+',value),'component malformed')
    package,activity=value.split('/')
    return package+'/'+(package+activity if activity.startswith('.') else activity)

def uid(value):
    if re.fullmatch(r'\d+',value):return int(value)
    match=re.fullmatch(r'u(\d+)([as])(\d+)',value)
    need(match is not None,'effective UID notation unsupported')
    return int(match[1])*100000+int(match[3])+(10000 if match[2]=='a' else 0)

def task_label(label):
    match=re.fullmatch(r'Task\{([^\s{}]+) #(\d+) ([^{}\r\n]+)\}',label)
    need(match is not None,'complete task label required')
    affinities=re.findall(r'(?:^| )A=([^ ]+)(?= |$)',match[3])
    need(len(affinities)<=1,'task affinity is ambiguous')
    return dict(task_id=int(match[2]),dump_task_token=match[1],affinity=affinities[0] if affinities else None)

def parse_activities(raw):
    text=checked(raw,'ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)')
    need(text.count('\nActivityTaskSupervisor state:\n')==1,'complete task hierarchy boundary required')
    text=text.split('\nActivityTaskSupervisor state:\n')[0]
    tasks,displays,stack={},set(),[]
    display=None
    for line in text.splitlines()[1:]:
        if line.startswith('Display #'):
            display=int(one(r'Display #(\d+) \(activities from top to bottom\):',line,'display header'))
            need(display not in displays,'duplicate display hierarchy');displays.add(display);stack=[];continue
        if re.match(r'^\s*\* TaskFragment',line):
            match=re.fullmatch(r'( +)\* TaskFragment\{([0-9a-f]+) mode=([a-z-]+) organizerUid=(\d+) organizerProc=([A-Za-z0-9_.$:]+)\}',line)
            need(match is not None and stack and len(match[1])>stack[-1][0],'fragment parent/identity unknown')
            parent=tasks[str(stack[-1][1])]
            need(int(match[4])//100000==parent['user_id'],'fragment/task user differs')
            parent.setdefault('observed_fragments',[]).append(dict(token=match[2],uid=int(match[4]),process=match[5]))
            continue
        if re.match(r'^\s*\* Task',line):
            match=re.fullmatch(r'( +)\* (Task\{[^{}\r\n]+\})',line)
            need(match is not None and display is not None,'task header unsupported')
            row=task_label(match[2]);key=str(row['task_id']);level=len(match[1])
            user=int(one(r'(?:^| )U=(\d+)(?= |\})',match[2],'task user'))
            while stack and stack[-1][0]>=level:stack.pop()
            row.update(display_id=display,user_id=user,parent_task_id=stack[-1][1] if stack else None,activities=[])
            need(key not in tasks,'duplicate task ID');tasks[key]=row;stack.append((level,row['task_id']));continue
        if re.match(r'^\s*\* Hist\b',line):
            match=re.fullmatch(r' +\* Hist +#\d+: ActivityRecord\{([^\s{}]+) u(\d+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t(\d+)(?: f\})?(?: isExiting)?\}',line)
            need(match is not None and stack and int(match[4])==stack[-1][1],'activity/task binding unknown')
            task=tasks[str(int(match[4]))]
            need(int(match[2])==task['user_id'],'activity/task user differs')
            task['activities'].append(dict(dump_activity_token=match[1],user_id=int(match[2]),
                component=component(match[3]),task_id=int(match[4])))
    need({0,1}<=displays and tasks,'both physical hierarchies required')
    return tasks

def strict_main_task_ids(raw,package):
    need(package==PACKAGE,'controller package differs')
    return tuple(sorted(row['task_id'] for row in parse_activities(raw).values()
        if row['display_id']==0 and any(a['component']==COMPONENT for a in row['activities'])))

def parse_recents(raw,live):
    text=checked(raw,'ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)')
    need(text.count('  Recent tasks:\n')==1,'complete recent task section required')
    head,rest=text.split('  Recent tasks:\n')
    for key in ('mRecentsUid','mRecentsComponent','mFreezeTaskListReordering','mFreezeTaskListReorderingPendingTimeout'):
        one(r'^'+key+r'=([^\r\n]+)$',head,'recent '+key)
    hidden={}
    hidden_wire=re.findall(r'^mHiddenTasks=(\[[^\r\n]*\])$',head,re.M)
    need(len(hidden_wire)<=1,'ambiguous hidden tasks')
    if hidden_wire:
        labels=re.findall(r'Task\{[^{}]+\}',hidden_wire[0])
        need(re.fullmatch(r'\[(?:, )*\]',re.sub(r'Task\{[^{}]+\}','',hidden_wire[0])) is not None,'hidden task list incomplete')
        for label in labels:
            row=task_label(label);key=str(row['task_id'])
            need(key not in hidden,'duplicate hidden task');hidden[key]=row
    marker='  Visible recent tasks (most recent first):\n'
    need(rest.count(marker)<=1,'ambiguous visible recents')
    internal_text,visible_text=rest.split(marker) if marker in rest else (rest,'')
    headers=list(re.finditer(r'^  \* Recent #(\d+): (Task\{[^{}\r\n]+\})$',internal_text,re.M))
    need(headers and not internal_text[:headers[0].start()].strip(),'recent task list incomplete')
    internal={}
    for index,header in enumerate(headers):
        need(int(header[1])==index,'recent task ordinal gap')
        body=internal_text[header.end():headers[index+1].start() if index+1<len(headers) else len(internal_text)]
        row=task_label(header[2]);key=str(row['task_id'])
        user,raw_uid=one(r'^    userId=(\d+) effectiveUid=([^ ]+) [^\r\n]+$',body,'recent user/UID')
        tid,root=one(r'^    taskId=(\d+) rootTaskId=(\d+)$',body,'recent task identity')
        last=int(one(r'^    lastDisplayId=(-?\d+)[ \t\r\n]*\Z',body,'recent last display'))
        activity=one(r'^    mActivityComponent=([^\r\n]+)$',body,'recent component')
        intent=one(r'^    intent=(\{[^\r\n]*\}|null)$',body,'recent base intent')
        names=re.findall(r'(?:^| )cmp=([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)(?= |\})',intent)
        flags=re.findall(r'(?:^| )flg=(0x[0-9a-fA-F]+)(?= |\})',intent)
        need(len(names)<=1 and len(flags)<=1,'ambiguous base intent')
        row.update(user_id=int(user),full_uid=uid(raw_uid),root_task_id=int(root),last_display_id=last,
            activity_component=None if activity=='null' else component(activity),
            base_component=component(names[0]) if names else None,base_flags=int(flags[0],16) if flags else None)
        need(int(tid)==row['task_id'] and row['full_uid']//100000==row['user_id'] and key not in internal,'recent UID/task conflict')
        internal[key]=row
    visible={}
    if visible_text:
        headers=list(re.finditer(r'  \* RecentTaskInfo #(\d+):[ \t]*\n',visible_text))
        need(headers and not visible_text[:headers[0].start()].strip(),'visible task list incomplete')
        for index,header in enumerate(headers):
            need(int(header[1])==index,'visible task ordinal gap')
            body=visible_text[header.end():headers[index+1].start() if index+1<len(headers) else len(visible_text)]
            tid,user=one(r'^    id=(\d+) userId=(\d+) hasTask=(?:true|false) lastActiveTime=\d+$',body,'visible identity')
            last=int(one(r'^    lastDisplayId=(-?\d+)[ \t\r\n]*\Z',body,'visible last display'))
            key=str(int(tid));need(key in internal and int(user)==internal[key]['user_id'] and last==internal[key]['last_display_id'],'visible/internal mismatch')
            need(key not in visible,'duplicate visible task');visible[key]=dict(internal[key])
    for key,row in live.items():
        if key in internal:
            rec=internal[key]
            need(rec['dump_task_token']==row['dump_task_token'] and rec['user_id']==row['user_id'],
                 'live/recent task identity changed during read')
    return dict(internal=internal,hidden=hidden,visible=visible)

def projection(recents,activities,boot,validate,selected_scope=None):
    need(selected_scope is None,'this new census grants only recovery UI scope')
    need(re.fullmatch(r'[0-9a-f-]{36}',boot),'phone boot identity malformed')
    tasks=parse_activities(activities)
    value=parse_recents(recents,tasks)
    value.update(schema='hepta.fresh-recovery-task-census.v1',kernel_boot_id=boot,live_tasks=tasks,
        recents_sha256=sha(recents),activities_sha256=sha(activities),historic_identity_reconstructed=False)
    return value

outer_recent=types.SimpleNamespace(projection=projection)

def parse_windows(raw):
    text=checked(raw,'WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)')
    headers=list(re.finditer(r'^  Display: mDisplayId=(\d+)\b[^\r\n]*$',text,re.M))
    need(headers,'display window census missing')
    value={}
    for index,header in enumerate(headers):
        display=int(header[1]);need(display not in value,'duplicate window display')
        body=text[header.end():headers[index+1].start() if index+1<len(headers) else len(text)]
        current=one(r'^ +mCurrentFocus=([^\r\n]+)$',body,'current display focus')
        application=one(r'^ +mFocusedApp=([^\r\n]+)$',body,'focused display app')
        value[display]=dict(focus=current,focused_app=application)
    need({0,1}<=set(value),'both physical window displays required')
    return value

def audit_raw(activities,windows,displays,power,recents,windows_before=None,owned_task_id=None):
    need(owned_task_id is None or type(owned_task_id) is int and owned_task_id>0,'owned task ID is unknown')
    inventory=physical_power.parse_snapshot(displays.decode(),power.decode())
    tasks=parse_activities(activities)
    recent=parse_recents(recents,tasks)
    focus=parse_windows(windows)
    before=parse_windows(windows_before) if windows_before is not None else focus
    physical={}
    escaped=[]
    unjoined=[]
    for display,unique in PHYSICAL.items():
        device=inventory['displays'].get(display)
        isolation_need(device is not None and device['type']=='INTERNAL' and device['unique_id']==unique,'physical device identity changed')
        rows=[row for row in tasks.values() if row['display_id']==display]
        for row in rows:
            if row['task_id']==owned_task_id or row['affinity']==AFFINITY or any(a['component']==COMPONENT for a in row['activities']):
                escaped.append(dict(row,escape_display=display))
        for window in (focus[display],before[display]):
            isolation_need('BackgroundControlActivity' not in window['focus'] and 'BackgroundControlActivity' not in window['focused_app'],
                 'recovery controller owns a physical window')
            # Android may retain known focus on an OFF display. A retained record
            # is not a wake/input event; bind it to the complete current task census.
            if window['focus']!='null':
                need(re.fullmatch(r'Window\{[0-9a-f]+ u\d+ [^{}\r\n]+\}',window['focus']) is not None,
                     'physical window focus identity is malformed')
            if window['focused_app']!='null':
                app=re.fullmatch(r'ActivityRecord\{([^\s{}]+) u(\d+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t(\d+)\}',window['focused_app'])
                need(app is not None,'physical focused app identity is malformed')
                task=tasks.get(app[4])
                matches=[(row,a) for row in tasks.values() for a in row['activities']
                         if a['dump_activity_token']==app[1]]
                if task is not None:
                    isolation_need(task['display_id']==display and task['user_id']==int(app[2]),
                                   'physical focused task identity changed or migrated')
                if matches:
                    isolation_need(len(matches)==1 and task is matches[0][0]
                                   and matches[0][1]['component']==component(app[3]),
                                   'physical focused activity token identity changed or migrated')
                else:
                    unjoined.append(dict(display_id=display,task_id=int(app[4]),
                                         activity_token=app[1],component=component(app[3])))
        physical[str(display)]=dict(display=device,window=focus[display],tasks=rows)
    isolation_need(not escaped,'recovery controller task/activity escaped to a physical display')
    # Inspect every display for positive escape before classifying a missing
    # old focus as an inconclusive sequential read. Never return an authority
    # from the inconclusive sample, even if a later read is coherent.
    if unjoined:
        raise ObservationIncoherent('physical focused app is not in the current display task census',
                                    dict(unjoined_focused_activities=unjoined))
    return dict(schema='hepta.fresh-recovery-physical-census.v1',tasks_known=True,focus_known=True,
        focus=focus[0]['focus'],escaped_identity_rows=escaped,
        physical_screens=dict(known=True,physical=physical),
        raw_sha256=dict(activities=sha(activities),windows=sha(windows),displays=sha(displays),power=sha(power),recents=sha(recents)),
        unrelated_tasks_preserved=True,whole_physical_ui_frozen=False)

def require_no_escape(value):
    need(value.get('schema')=='hepta.fresh-recovery-physical-census.v1' and value.get('tasks_known') is True
        and value.get('focus_known') is True and value['physical_screens']['known'] is True
        and not value['escaped_identity_rows'],'fresh physical observation is unknown or escaped')
    return value

def require_main_unchanged(before,after):
    require_no_escape(before);require_no_escape(after)
    for display in ('0','1'):
        a,b=before['physical_screens']['physical'][display]['display'],after['physical_screens']['physical'][display]['display']
        isolation_need(all(a[k]==b[k] for k in ('display_id','unique_id','type')),'physical hardware identity changed')
    return after

def main_snapshot(phone,out,m,label,selected_scope=None):
    need(selected_scope is None,'only recovery UI census is implemented here')
    outputs={}
    for suffix,cmd in [('windows-before',['dumpsys','window','displays']),
                       ('window-details',['dumpsys','window','windows']),
                       ('windows',['dumpsys','window','displays']),
                       ('activities',['dumpsys','activity','activities']),
                       ('displays',['dumpsys','display']),('recents',['dumpsys','activity','recents']),
                       ('power-inventory',['dumpsys','power'])]:
        _,raw=phone.command(cmd,label+'-'+suffix);m.put(out/(label+'-'+suffix+'.txt'),raw);outputs[suffix]=raw
    checked(outputs['window-details'],'WINDOW MANAGER WINDOWS (dumpsys window windows)')
    value=audit_raw(outputs['activities'],outputs['windows'],outputs['displays'],outputs['power-inventory'],
                    outputs['recents'],outputs['windows-before'],
                    phone.state['task']['task_id'] if phone.state.get('task') else None)
    if phone.state.get('task'):
        own=phone.state['task']['task_id']
        isolation_need(not any(row['task_id']==own for physical in value['physical_screens']['physical'].values() for row in physical['tasks']),
             'this owned task appeared on a physical screen')
    return value

def read(p,path,label):
 rc,b=p.command(['cat',path],label,allowed=(0,1));return None if rc else b

def observe(p,state,out,m):
 old=read(p,state['remote']+'/observation.json','old-observation')
 p.command(['touch',state['remote']+'/observe'],'observe-outer')
 end=time.monotonic()+8
 while time.monotonic()<end:
  b=read(p,state['remote']+'/observation.json','read-observation')
  if b and b!=old:
   ob=json.loads(b);need(ob.get('generation')==state['generation'] and ob.get('display_id')==state['display_id'] and ob.get('non_suppressing') is True,'observation identity differs')
   m.put(out/'observation.json',b);return ob
  time.sleep(.15)
 raise RuntimeError('fresh observation unavailable')

def capture_frame(phone,state,out,m,timeout_seconds=8):
 """Request a new response for the latest retained Image; response time is not source-frame time."""
 remote=state.get('remote')
 need(isinstance(remote,str) and re.fullmatch(r'/data/local/tmp/hepta-vdisplay-profile-[0-9a-f]{32}',remote),'capture directory is not this owned helper scope')
 need(type(state.get('display_id')) is int and state['display_id']>1 and phone.outer_display==state['display_id'],'capture display binding missing')
 request=str(uuid.uuid4());temporary=remote+'/capture.request-'+request+'.tmp'
 request_record={'capture_request_id':request,'generation':state['generation'],'display_id':state['display_id'],
                 'request_host_monotonic':time.monotonic(),'source_time_claimed_from_request':False}
 m.put(out/'CAPTURE-REQUEST.json',m.encoded(request_record))
 script="umask 077; printf '%s\\n' "+shlex.quote(request)+" > "+shlex.quote(temporary)+" && mv "+shlex.quote(temporary)+" "+shlex.quote(remote+'/capture')
 deadline=time.monotonic()+timeout_seconds
 def command(argv,label,allowed=(0,)):
  remaining=deadline-time.monotonic();need(remaining>0,'owned capture deadline exhausted')
  return phone.command(argv,label,timeout=remaining,allowed=allowed)
 def metadata(label):
  code,raw=command(['head','-c','16385',remote+'/capture.json'],label,allowed=(0,1));return raw if code==0 else None
 command(['sh','-c',script],'publish-owned-capture-request')
 observed=None
 fields={'capture_request_id','frames','source_uptime_ms','uptime_ms','png_sha256','png_bytes','generation','display_id','width','height'}
 while time.monotonic()<deadline:
  before=metadata('capture-response')
  if before:
   need(len(before)<=16384,'capture metadata exceeds bound');value=json.loads(before)
   if value.get('capture_request_id')==request:
    observed=value
    need(set(value)==fields and value.get('generation')==state['generation'] and type(value.get('display_id')) is int
         and value['display_id']==state['display_id'] and value.get('width')==720 and value.get('height')==1280,'capture response identity/schema differs')
    need(type(value.get('frames')) is int and value['frames']>0 and type(value.get('source_uptime_ms')) is int
         and value['source_uptime_ms']>=0 and type(value.get('uptime_ms')) is int and value['uptime_ms']>=value['source_uptime_ms'],
         'capture source/response uptime or retained source counter differs')
    need(type(value.get('png_bytes')) is int and 0<value['png_bytes']<=16*1024*1024
         and isinstance(value.get('png_sha256'),str) and re.fullmatch('[0-9a-f]{64}',value['png_sha256']),'capture PNG identity is malformed')
    code,raw=command(['head','-c',str(16*1024*1024+1),remote+'/frame.png'],'owned-capture-png',allowed=(0,1))
    after=metadata('capture-response-after-png')
    if code==0 and before==after and len(raw)==value['png_bytes'] and sha(raw)==value['png_sha256']:
     with m.Image.open(m.io.BytesIO(raw)) as frame:
      need(frame.format=='PNG' and frame.size==(720,1280),'whole frame format or geometry differs');frame.load()
     m.put(out/'frame.png',raw);m.put(out/'capture.json',before)
     m.put(out/'CAPTURE-VERIFIED.json',m.encoded({'capture_request_id':request,'source_frames':value['frames'],
       'source_uptime_ms':value['source_uptime_ms'],'response_uptime_ms':value['uptime_ms'],
       'png_sha256':value['png_sha256'],'png_bytes':value['png_bytes'],'metadata_sha256':sha(before),
       'meta_png_meta_identical':True,'static_source_counter_growth_required':False,
       'clock_scope':'Both device uptime fields are retained verbatim; response freshness does not assert a newly rendered source frame.'}))
     return value
  time.sleep(.12)
 raise RuntimeError('matching capture response and complete PNG were not verified; last_matching_metadata='+str(observed))

def flatten(ob):
 out=[]
 def walk(n):
  if n:
   out.append(n)
   for c in n.get('children',[]):walk(c)
 for w in ob.get('windows',[]):walk(w.get('root'))
 return out
