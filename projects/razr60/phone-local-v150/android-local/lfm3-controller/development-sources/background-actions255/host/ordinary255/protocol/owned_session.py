#!/usr/bin/env python3
"""Fresh public outer-session helpers, with no old build loader or phone entrypoint.

Observation helpers retain the successful root r6 protocol. This 244ec maintenance
revision adds exact live policy/task admission before the owned stop request, and
keeps prior-terminal reconciliation read-only with independent absence evidence.
The caller must attach the newly verified runtime definitions. No old driver is imported.
"""
from pathlib import Path
import json, math, os, re, shlex, stat, subprocess, time, uuid
PROFILE = 'hepta.public-own-group-display-unlocked-insecure.probe.v1'
DEX_SHA = 'c8ed04c561d1ac6b395b2c03ad48b998da743973fc82a140519fa2de4ed61c54'
p = None


def attach(runtime):
    global p
    if p is not None and p is not runtime:
        raise RuntimeError('runtime definitions already bound')
    p = runtime



def policy_valid(value, state=None):
    p.need(value.get('profile') == PROFILE and value.get('uid') == 0
           and value.get('source') == 'direct_framework_binder', 'public profile identity differs')
    for key in ('context_user_id', 'device_id', 'current_user_id'):
        p.need(type(value.get(key)) is int and value[key] == 0, 'default device/user not observed')
    for key in ('keyguard_secure', 'device_secure', 'device_locked'):
        p.need(value.get(key) is False, 'new public profile requires an unsecured device: ' + key)
    for key in ('add_trusted_display_permission', 'add_always_unlocked_display_permission', 'internal_system_window_permission'):
        p.need(type(value.get(key)) is int and value[key] == 0, 'current protected permission unavailable: ' + key)
    if state is not None:
        p.need(value.get('generation') == state['generation'] and value.get('display_id') == state['display_id']
               and value.get('pid') == state['pid'], 'fresh policy response identity differs')
    return value

def display_valid(value, state=None):
    p.need(value.get('profile') == PROFILE and value.get('requested_flags') == 89417
           and value.get('display_flags') == 7040 and value.get('display_owner_uid') == 0
           and value.get('display_owner_package') == 'com.android.shell'
           and value.get('private') is False and value.get('always_unlocked') is True
           and value.get('capture_secure') is False and value.get('can_show_with_insecure_keyguard') is False
           and value.get('state') == 2
           and value.get('remove_mode') == value.get('destroy_content_remove_mode') == 1,
           'actual public display policy differs')
    group=value.get('display_group_id')
    p.need(type(group) is int and group > 0
           and all(type(value.get(k)) is int and value[k] >= 0 and value[k] != group
                   for k in ('physical_main_group_id', 'physical_cover_group_id')),
           'public display group is not separated from physical displays')
    p.need(isinstance(value.get('display_unique_id'),str) and value['display_unique_id'], 'display unique ID missing')
    if state is not None:
        expected=state['bound_display_readback']
        for key in ('display_group_id','display_unique_id','display_owner_uid','display_owner_package','display_name'):
            p.need(value.get(key) == expected.get(key), 'fresh display identity differs: '+key)
    return value

def screen_power_valid(value, state):
    expected=state['bound_display_readback']
    # The pinned helper validates a complete typed census, including disabled
    # displays. This is its actual virtual-group membership, not ownership of
    # those peers. Peers may join or leave without replacing our power token.
    members=value.get('group_members') if isinstance(value,dict) else None
    p.need(isinstance(members,list) and 0<len(members)<=4096
           and all(type(member) is int and member>1 for member in members)
           and len(set(members))==len(members) and state['display_id'] in members,
           'actual virtual display group membership unavailable')
    p.need(isinstance(value,dict) and value.get('schema')=='hepta.owned-display-screen-power-lease.v1'
           and type(value.get('display_id')) is int and value['display_id']==state['display_id']>1
           and type(value.get('display_group_id')) is int and value['display_group_id']==state['display_group_id']
           and value.get('display_unique_id')==expected['display_unique_id']
           and type(value.get('wake_lock_level')) is int and value['wake_lock_level']==10
           and value.get('wake_lock_tag')=='HeptaOuterDisplay:'+state['generation']+':'+str(state['display_id'])
           and value.get('wake_lock_held') is True and value.get('display_state')==2
           and value.get('wake_up_called') is False and value.get('on_after_release') is False
           and value.get('default_display_fallback') is False,
           'exact owned display screen lease unavailable')
    for key in ('acquired_elapsed_ms','requested_timeout_ms','deadline_elapsed_ms'):
        p.need(type(value.get(key)) is int and value[key]>0,'screen lease timing unavailable: '+key)
    p.need(0<value['requested_timeout_ms']<=value['deadline_elapsed_ms']-value['acquired_elapsed_ms']<=900000,
           'screen lease exceeds original absolute lifetime')
    frozen=state.get('bound_screen_power_lease')
    if frozen is not None:
        for key in ('display_id','display_group_id','display_unique_id','wake_lock_tag',
                    'acquired_elapsed_ms','requested_timeout_ms','deadline_elapsed_ms'):
            p.need(value[key]==frozen[key],'screen lease was replaced or extended: '+key)
    return value

def helper_identity(phone,state,out,m,label):
    p.need(p.read(phone,state['remote']+'/terminal.json',label+'-terminal') is None, 'helper already stopping or released')
    raw=p.read(phone,state['remote']+'/created.json',label+'-created')
    p.need(raw is not None,'created receipt missing')
    created=json.loads(raw)
    p.need(all(created.get(k)==state[k] for k in ('display_id','generation','pid')), 'helper identity receipt differs')
    pid=state['pid']
    p.need(type(pid) is int and pid > 1,'helper pid malformed')
    _,proc=phone.command(['run-as',m.PKG,'su','-c',shlex.join(['cat','/proc/'+str(pid)+'/stat'])],label+'-stat')
    tail=proc.decode().rsplit(')',1)[-1].strip().split()
    p.need(len(tail)>=20 and tail[0] not in ('Z','X') and tail[19].isdigit(),'helper process not live')
    _,status=phone.command(['run-as',m.PKG,'su','-c',shlex.join(['cat','/proc/'+str(pid)+'/status'])],label+'-status')
    users=re.findall(r'(?m)^Uid:\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s*$',status.decode())
    p.need(users==[('0','0','0','0')],'helper process UID differs')
    _,cmdline=phone.command(['run-as',m.PKG,'su','-c',shlex.join(['cat','/proc/'+str(pid)+'/cmdline'])],label+'-cmdline')
    words=cmdline.rstrip(b'\0').split(b'\0')
    p.need(state['remote'].encode() in words and b'org.trillionnium.hepta.displayprobe.VirtualDisplayProbe' in words,'helper actual argv differs')
    current={'pid':pid,'starttime_ticks':int(tail[19]),'uid':0,'argv_sha256':m.sha(cmdline)}
    if 'helper_process_identity' in state:
        p.need(current==state['helper_process_identity'],'helper pid reused or command changed')
    else:state['helper_process_identity']=current
    m.put(out/(label+'-process.json'),m.encoded(current))
    return current

def policy_request_script(remote, nonce):
    """Only this owned helper marker; no input or arbitrary-path capability."""
    p.need(isinstance(remote,str) and re.fullmatch(r'/data/local/tmp/hepta-vdisplay-profile-[0-9a-f]{32}',remote),
           'policy directory is not this owned helper scope')
    p.need(isinstance(nonce,str) and re.fullmatch(r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}',nonce)
           and str(uuid.UUID(nonce))==nonce,'canonical policy request nonce required')
    marker=remote+'/policy';pending=remote+'/policy.pending';temporary=remote+'/policy.request.tmp'
    # The fixed temporary/marker/pending names bound disk admission to one request.
    # An incomplete write is never a visible policy request.
    return ("set -eu; umask 077; test -d "+shlex.quote(remote)+"; test ! -L "+shlex.quote(remote)
            +"; test ! -e "+shlex.quote(marker)+"; test ! -L "+shlex.quote(marker)
            +"; test ! -e "+shlex.quote(pending)+"; test ! -L "+shlex.quote(pending)
            +"; test ! -e "+shlex.quote(temporary)+"; test ! -L "+shlex.quote(temporary)
            +"; trap "+shlex.quote('rm -f -- '+shlex.quote(temporary))+" EXIT"
            +"; printf '%s\\n' "+shlex.quote(nonce)+" > "+shlex.quote(temporary)
            +"; mv "+shlex.quote(temporary)+" "+shlex.quote(marker))


def policy_response_valid(value, state, nonce, now_upper_ms):
    policy_valid(value,state)
    display_valid(value.get('display_readback',{}),state)
    screen_power_valid(value.get('screen_power_lease'),state)
    p.need(value.get('policy_response_schema')=='hepta.owned-policy-response.v1'
           and value.get('policy_request_id')==nonce
           and value.get('write_refreshes_observation_clock') is False
           and value.get('grants_input_authority') is False,'policy response nonce/protocol differs')
    keys=('request_observed_elapsed_ms','request_deadline_elapsed_ms','full_sample_started_elapsed_ms',
          'full_sample_completed_elapsed_ms','full_sample_completed_uptime_ms','policy_sample_sequence',
          'lifetime_deadline_elapsed_ms','response_staged_elapsed_ms','uptime_ms',
          'observed_started_elapsed_ms','observed_ended_elapsed_ms')
    p.need(all(type(value.get(k)) is int and value[k]>=0 for k in keys)
           and type(now_upper_ms) is int and now_upper_ms>=0,'actual policy response clocks missing')
    requested=value['request_observed_elapsed_ms'];started=value['full_sample_started_elapsed_ms']
    completed=value['full_sample_completed_elapsed_ms'];expires=value['request_deadline_elapsed_ms']
    lifetime=value['lifetime_deadline_elapsed_ms']
    p.need(expires==requested+5000 and lifetime==value['screen_power_lease']['deadline_elapsed_ms']
           and requested<started<=value['observed_started_elapsed_ms']<=value['observed_ended_elapsed_ms']<=completed
           and completed<=value['response_staged_elapsed_ms']<=now_upper_ms
           and 0<=now_upper_ms-started<=1500 and now_upper_ms<expires and now_upper_ms<lifetime
           and value['policy_sample_sequence']>0
           and value['uptime_ms']==value['full_sample_completed_uptime_ms'],
           'post-request full sample is stale, incomplete, stopping or outside its original deadline')
    p.need(value['keyguard_locked']==state['keyguard_locked_before'],'global keyguard state changed')
    return value


def current_policy(phone, state, out, m, label):
    """Five-second acceptance window, not a hard wall-clock return guarantee.

    The unchanged Phone.command performs serial/boot identity reads before its
    timed wire command. Those reads may block; a late result is never accepted.
    """
    remote=state.get('remote')
    p.need(type(state.get('display_id')) is int and state['display_id']>1
           and phone.outer_display==state['display_id'],'policy display binding missing')
    nonce=str(uuid.uuid4());script=policy_request_script(remote,nonce)
    deadline=time.monotonic()+5
    m.put(out/(label+'-request.json'),m.encoded({'policy_request_id':nonce,'generation':state['generation'],
          'display_id':state['display_id'],'request_host_monotonic':time.monotonic(),
          'acceptance_deadline_host_monotonic':deadline,'hard_wall_return_bound_claimed':False,
          'device_request_time_is_helper_observed':True,'phone_input_authority_added':False}))
    def command(argv, name, timeout=20, allowed=(0,)):
        remaining=deadline-time.monotonic();p.need(remaining>0,'original five-second policy request deadline exhausted')
        return phone.command(argv,name,timeout=min(timeout,remaining),allowed=allowed)
    class BudgetPhone:
        def command(self, argv, name, timeout=20, allowed=(0,)):
            return command(argv,name,timeout,allowed)
    bounded=BudgetPhone()
    phone.scripts.add(script)
    command(['sh','-c',script],label+'-request')
    while time.monotonic()<deadline:
        code,raw=command(['head','-c','131073',remote+'/policy-observation.json'],label+'-response',allowed=(0,1))
        if code==0 and raw:
            p.need(len(raw)<=131072,'policy response exceeds complete receipt bound')
            value=json.loads(raw)
            if value.get('policy_request_id')==nonce:
                # Preserve all original live process/argv/UID/receipt checks.
                helper_identity(bounded,state,out,m,label)
                p.need(p.read(bounded,remote+'/terminal.json',label+'-terminal-after-identity') is None,
                       'helper stopped while its policy response was read')
                clock_script='cat /proc/uptime'
                phone.scripts.add(clock_script)
                clock_host_started=time.monotonic()
                _,clock_raw=command(['sh','-c',clock_script],label+'-device-elapsed')
                match=re.fullmatch(rb'([0-9]+)\.([0-9]{2}) [0-9]+\.[0-9]{2}\n',clock_raw)
                p.need(match is not None,'complete device elapsed clock unavailable')
                # /proc/uptime is truncated to centiseconds. Add its full quantum
                # and the entire host command interval, never round a stale
                # sample down into the accepted 1500 ms window.
                device_upper=int(match[1])*1000+int(match[2])*10+10
                def observed_now_upper():
                    return device_upper+math.ceil((time.monotonic()-clock_host_started)*1000)
                policy_response_valid(value,state,nonce,observed_now_upper())
                m.put(out/(label+'.json'),raw)
                p.need(time.monotonic()<deadline,'policy evidence persistence exceeded the original request deadline')
                policy_response_valid(value,state,nonce,observed_now_upper())
                return value
        time.sleep(min(.05,max(0,deadline-time.monotonic())))
    raise RuntimeError('matching fresh full policy response not observed within original five-second request')


def require_live_release_task(snapshot,state,m):
    """No numeric task id alone can admit an owned display stop."""
    owned=state['outer_task_observation']
    p.need(type(state.get('display_id')) is int and state['display_id']>1
           and owned.get('display_id')==state['display_id']
           and owned.get('generation')==state['generation']
           and owned.get('kernel_boot_id')==state['phone_boot']
           and owned.get('full_uid')==10481 and owned.get('user_id')==0,
           'prepared exact task/display identity malformed')
    presence=p.outer_recent.classify(snapshot,owned)
    rows=[row for row in snapshot['live_tasks'].values() if row.get('display_id')==state['display_id']]
    p.need(presence.get('live_present') is True and len(rows)==1,
           'owned display must contain only its exact live outer task before stop')
    row=rows[0]
    p.need(row.get('task_id')==owned['task_id'] and row.get('dump_task_token')==owned['dump_task_token']
           and row.get('user_id')==0 and row.get('parent_task_id') is None
           and row.get('affinity')=='10481:'+p.outer_recent.AFFINITY
           and isinstance(row.get('activities'),list) and len(row['activities'])==1,
           'live owned task/UID/root identity changed')
    activity=row['activities'][0]
    p.need(activity.get('dump_activity_token')==owned['dump_activity_token']
           and activity.get('component')==owned['component']
           and activity.get('user_id')==0 and activity.get('task_id')==owned['task_id']
           and activity.get('intent_count')==1
           and activity.get('intent_flags')==owned['activity_intent_flags']==0x18800000
           and activity.get('intent_component')==owned['component']
           and activity.get('root_labels')==[{'task_id':owned['task_id'],
               'dump_task_token':owned['dump_task_token'],'affinity':'10481:'+p.outer_recent.AFFINITY}]
           and activity.get('launch_identity')==[{'uid':2000,'package':'com.android.shell','user_id':0}],
           'live owned Activity identity or ordinary-launch provenance changed')
    return presence

def require_helper_absent(ps,state):
    text=ps.decode('utf-8')
    lines=text.splitlines()
    p.need(lines and lines[0].split()==['PID','ARGS'] and all(re.fullmatch(r'\s*[0-9]+\s+\S.*',x) for x in lines[1:]),
           'complete owned-process absence readback missing')
    pids=[int(x.split(None,1)[0]) for x in lines[1:]]
    p.need(len(pids)==len(set(pids)) and state['pid'] not in pids and state['remote'].encode() not in ps,
           'owned helper PID or command is still present; PID reuse is not assumed')

def release_owned(phone,state,out,m):
    scope=m.selected_target_scope(state) if hasattr(m,'selected_target_scope') else None
    out.mkdir(mode=0o700,parents=True,exist_ok=False)
    current=phone.session()
    p.need(not m.active(current) and current.get('cleanup_known') is True,'app cleanup unknown; no release')
    p.need(state.get('outer_task_observation') is not None,'exact owned task receipt required')
    prior_terminal=p.read(phone,state['remote']+'/terminal.json','already-released-check')
    if prior_terminal is None:
        current_policy(phone,state,out,m,'before-release-policy')
    pre=p.outer_recent.before_release(phone,state,out,m,p.strict_main_task_ids,scope)
    p.need(pre.get('verified') is True and not pre.get('historical_changes'),
           'exact pre-release task/history readback unavailable or changed')
    if prior_terminal is None:
        snapshot_ref=pre['snapshot']
        snapshot_raw=Path(snapshot_ref['path']).read_bytes()
        p.need(len(snapshot_raw)==snapshot_ref['bytes'] and m.sha(snapshot_raw)==snapshot_ref['sha256'],
               'live release task snapshot changed')
        require_live_release_task(json.loads(snapshot_raw),state,m)
        helper_identity(phone,state,out,m,'before-release-helper')
        p.need(phone.session()==current,'app session changed before owned stop')
        phone.command(['touch',state['remote']+'/stop'],'release-only-public-helper')
    end=time.monotonic()+8
    terminal=None
    while time.monotonic()<end:
        raw=prior_terminal if prior_terminal is not None else p.read(phone,state['remote']+'/terminal.json','public-release-receipt')
        if raw:
            terminal=json.loads(raw)
            p.need(terminal.get('status')=='release_requested' and terminal.get('release_verified') is False
                   and terminal.get('requires_independent_owned_display_and_task_absence') is True
                   and terminal.get('display_id')==state['display_id'] and terminal.get('generation')==state['generation'],
                   'release request identity differs')
            m.put(out/'outer-terminal.json',raw);break
        time.sleep(.2)
    p.need(terminal is not None,'release request receipt unavailable')
    cleanup=p.outer_recent.after_release(phone,state,out,m,p.strict_main_task_ids,scope)
    samples=[]
    for i in (1,2):
        label='after-public-release-'+str(i)
        snap=p.main_snapshot(phone,out,m,label,scope)
        p.require_main_unchanged(state['main_before_prepare'],snap)
        raw=(out/(label+'-windows.txt')).read_bytes()
        displays=re.findall(r'(?m)^[ \t]*Display:\s+mDisplayId=(\d+)\b[^\n]*',raw.decode())
        p.need('0' in displays and '1' in displays and str(state['display_id']) not in displays,'owned display absence not proved')
        _,ps=phone.command(['ps','-A','-o','PID,ARGS'],label+'-processes')
        m.put(out/(label+'-processes.txt'),ps)
        require_helper_absent(ps,state)
        samples.append({'physical_device_identity_and_owned_exclusion_verified':True,'physical_history_frozen':False,'observed_display_ids':list(map(int,displays)),
                        'owned_display_absent':True,'helper_command_absent':True})
        if i==1:time.sleep(.2)
    p.need(cleanup.get('cleanup_verified') is True,'exact outer task/recents disappearance not verified twice')
    result={'cleanup_verified':True,'terminal_is_absence_proof':False,'task_and_recents':cleanup,'samples':samples,
            'already_terminated_read_only_branch':prior_terminal is not None,
            'stop_requests_dispatched':0 if prior_terminal is not None else 1}
    m.put(out/'RESULT.json',m.encoded(result))
    return result

def release_empty_owned(phone,state,out,m):
    """Only a never-launched, freshly identified, actually empty owned display."""
    scope=m.selected_target_scope(state) if hasattr(m,'selected_target_scope') else None
    p.need(state.get('launch_attempted') is not True and state.get('outer_task_observation') is None,
           'empty-display cleanup cannot cover any attempted launch')
    out.mkdir(mode=0o700,parents=True,exist_ok=False)
    current_policy(phone,state,out,m,'empty-owned-policy')
    baseline=p.outer_recent.baseline(state,state['_prepared_out'])
    before,ref=p.outer_recent.capture(phone,out,m,'empty-before-release',p.strict_main_task_ids,scope)
    p.need(not any(row['display_id']==state['display_id'] for row in before['live_tasks'].values()),
           'unlaunched owned display is not empty')
    p.need(not p.outer_recent.historical_changes(baseline,before,-1,scope),'history changed before empty cleanup')
    require_no_reusable_hepta_tasks(before,m.PKG)
    phone.command(['touch',state['remote']+'/stop'],'release-only-empty-public-helper')
    end=time.monotonic()+8;terminal=None
    while time.monotonic()<end:
        raw=p.read(phone,state['remote']+'/terminal.json','empty-release-receipt')
        if raw:
            terminal=json.loads(raw)
            p.need(terminal.get('status')=='release_requested' and terminal.get('release_verified') is False
                   and terminal.get('generation')==state['generation'] and terminal.get('display_id')==state['display_id'],
                   'empty release request identity differs')
            m.put(out/'outer-terminal.json',raw);break
        time.sleep(.2)
    p.need(terminal is not None,'empty release request unavailable')
    samples=[]
    for i in (1,2):
        label='empty-released-'+str(i)
        recent,reference=p.outer_recent.capture(phone,out,m,label,p.strict_main_task_ids,scope)
        p.need(not any(row['display_id']==state['display_id'] for row in recent['live_tasks'].values()),'empty display task appeared')
        p.need(not p.outer_recent.historical_changes(baseline,recent,-1,scope),'history changed during empty cleanup')
        require_no_reusable_hepta_tasks(recent,m.PKG)
        snap=p.main_snapshot(phone,out,m,label,scope)
        p.require_main_unchanged(state['main_before_prepare'],snap)
        displays=re.findall(r'(?m)^[ \t]*Display:\s+mDisplayId=(\d+)\b[^\n]*',(out/(label+'-windows.txt')).read_text())
        p.need('0' in displays and '1' in displays and str(state['display_id']) not in displays,'empty display absence unproved')
        _,ps=phone.command(['ps','-A','-o','PID,ARGS'],label+'-processes')
        m.put(out/(label+'-processes.txt'),ps)
        require_helper_absent(ps,state)
        samples.append({'physical_device_identity_and_owned_exclusion_verified':True,'physical_history_frozen':False,'display_absent':True,'history_unchanged':True,'snapshot':reference})
        if i==1:time.sleep(.2)
    result={'cleanup_verified':True,'never_launched':True,'terminal_is_absence_proof':False,'samples':samples}
    m.put(out/'RESULT.json',m.encoded(result));return result
