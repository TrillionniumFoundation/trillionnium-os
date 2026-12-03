"""One explicit blocked117-to118 same-signer update. Root alone may dispatch.

Reuses the original complete installed-identity, two-wave resource absence and
1500 ms admission contracts. Original117's spent update/cleanup claims remain
immutable. The new118 claim is spent before the single PM invocation; no retry,
rollback, Clear, ACK, UI input or task operation is exposed here.
"""
from pathlib import Path
import copy, fcntl, hashlib, json, os, stat, subprocess, sys, time, traceback, types

CARRIER_REF=None
OUTPUT_DIRECTORY=None


def support():
    if type(CARRIER_REF) is not dict or set(CARRIER_REF)!={'path','bytes','sha256'}:
        raise ValueError('UNBOUND reviewed fixed118 carrier')
    p=Path(CARRIER_REF['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not (p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1 and
            (len(raw),hashlib.sha256(raw).hexdigest())==(CARRIER_REF['bytes'],CARRIER_REF['sha256']) and
            all(getattr(a,k)==getattr(z,k) for k in
                ('st_dev','st_ino','st_uid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('immutable reviewed118 carrier changed')
    module=types.ModuleType('fixed118_carrier');module.__file__=str(p)
    exec(compile(raw,str(p),'exec'),module.__dict__);return module


def run():
    module=support();context=module.load();c=context['c'];dep=context['dep'];old=context['old'];api=context['api']
    out=Path(OUTPUT_DIRECTORY) if type(OUTPUT_DIRECTORY) is str else None
    c.need(out==module.OUTPUT_PARENT/'actual-r1','UNBOUND one fixed118 output directory')
    c.mkdir(out);source=c.ref(Path(__file__).resolve())
    history=context['prefix']['history'];recovery=context['prefix']['recovery'];q=dep.q;o=dep.o
    origin_ref=c.put(out/'ORIGIN117-COMPLETION.json',context['origin'])
    report=dict(schema='hepta.blocked117.same-signer-update118.v1',ok=False,source=source,carrier=CARRIER_REF,
        origin_binding=context['origin_binding'],origin117=origin_ref,target=dep.artifact,
        helper_derivation=context['derivation'],phone_inputs=0,activity_launches=0,root_commands=0,
        private_mutations=0,direct_task_removals=0,signals_sent=0,automatic_retry=False,
        install_dispatch_attempted=False,install_invocations=0,business_started=False,
        app_persisted_commit=False,journal_retired=False,control_session_acknowledged=False,
        processes=[],operation_lock_acquired=False,source_phase='117_startup_interrupted',
        expected_post_phase='same_preserved_blocked_bytes')
    fd=None;phone=None
    try:
        claim=module.claim_path(context)
        claim.parent.mkdir(mode=0o700,exist_ok=True);st=claim.parent.lstat()
        c.need(claim.parent.resolve()==claim.parent and stat.S_ISDIR(st.st_mode) and st.st_uid==os.getuid(),
               'canonical independent118 host claim directory')
        c.need(not claim.exists() and not claim.is_symlink(),'118 claim already spent; reconcile existing attempt only')
        c.same(Path('/proc/sys/kernel/random/boot_id').read_text().strip(),c.HOST_BOOT,'fixed original host boot')
        s=o.LOCK.lstat()
        c.need(o.LOCK==Path('/home/qq/.local/state/hepta/razr-operation.lock') and o.LOCK.resolve()==o.LOCK
               and (s.st_dev,s.st_ino)==tuple(o.LOCK_ID)==(66306,55364314) and s.st_nlink==1
               and s.st_uid==s.st_gid==1000 and s.st_mode==0o100600,'same exact original operation mutex')
        fd=os.open(o.LOCK,os.O_RDWR|os.O_NOFOLLOW);fcntl.flock(fd,fcntl.LOCK_EX|fcntl.LOCK_NB)
        z=os.fstat(fd)
        c.same((z.st_dev,z.st_ino,z.st_uid,z.st_gid,z.st_mode,z.st_nlink),
               (s.st_dev,s.st_ino,s.st_uid,s.st_gid,s.st_mode,s.st_nlink),'opened same original operation mutex')
        report['operation_lock_acquired']=True
        report['host_state_before']=old.host_state(dep,history)
        c.read_ref(context['origin']['host_claim'])
        phone=q.live_phone_class(o)(out,fd,copy.deepcopy(history['state']));phone.lock_check()
        pair=clock=None
        def extra(argv,label,purpose,timeout=90):
            phone.lock_check();c.need(api.process_allowed(dep,argv,purpose,out),'only fixed118 PM/readback/signature')
            intent=c.put(out/(label+'.process.intent.json'),dict(argv=argv,purpose=purpose,automatic_retry=False))
            began=time.monotonic_ns();complete=False;rc=None;so=se=b''
            if purpose=='install118':
                c.need(report['install_invocations']==0,'one118 PM effect only')
                report['dispatch_freshness']=old.fresh_dispatch(pair,clock,began)
                report.update(install_dispatch_attempted=True,install_invocations=1)
            try:
                result=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                    timeout=timeout,check=False,env={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8'})
                rc,so,se=result.returncode,result.stdout,result.stderr;complete=True
            except subprocess.TimeoutExpired as error:so=error.stdout or b'';se=error.stderr or b''
            row=dict(schema='hepta.install118.process.v1',purpose=purpose,argv=argv,exit_code=rc,complete=complete,
                automatic_retry=False,main_screen_inputs=0,cover_screen_inputs=0,preceding_shell_commands=phone.n,
                started_monotonic_ns=began,finished_monotonic_ns=time.monotonic_ns(),intent=intent,
                stdout=c.put(out/(label+'.process.stdout'),so),stderr=c.put(out/(label+'.process.stderr'),se))
            row['metadata']=c.put(out/(label+'.process.json'),row);report['processes'].append(row)
            c.put(out/('PROCESS-PROGRESS-'+str(len(report['processes'])).zfill(2)+'.json'),report)
            c.need(complete and rc==0 and se==b'','actual118 process failed/uncertain; consumed claim is not retried')
            api.process_replay(dep,row,argv,label,purpose,out,phone.n);return so,row
        report['before_installation']=api.installed(phone,dep,out,'before',117,extra)
        c.same(report['before_installation']['current_controller'],context['origin']['current_controller'],
               'exact completed117 installation remains current; no version/path drift')
        report['before_originals']=q.full_originals(phone,history,out,'before-originals',recovery)
        report['before_custody']=q.custody(phone,history,recovery,out,'before-custody',True)
        report['before_private'],before=q.inventory(phone,history,out,'before')
        report['before_closing']=q.session_snapshot(phone,history,out,'before-closing',True)
        module.require_same_blocked(context,report['before_custody'],before,report['before_closing'])
        pair,_=q.capture_pair(phone,o,history,out,'admission',True)
        report['admission']=c.put(out/'admission.json',pair)
        clock=q.clock(phone,out,'admission-clock');report['admission_clock']=clock
        stamp=time.monotonic_ns();report['admission_host_monotonic_ns']=stamp
        report['preclaim_freshness']=old.fresh_dispatch(pair,clock,stamp)
        claim_value=dict(schema='hepta.blocked117.update118.once-claim.v1',serial=c.SERIAL,phone_boot=c.PHONE_BOOT,
            task_id=old.TASK,generation=old.GEN,uid=c.UID,signer_sha256=c.CERT,
            old_controller=context['origin']['current_controller'],target_apk=dep.artifact['signed_apk'],
            origin117=origin_ref,source=source,carrier=CARRIER_REF,admission=report['admission'],output=str(out),
            automatic_retry=False,effect='one_same_signer_117_to118_update',app_launch_authorized=False,
            private_edits_authorized=False,cleanup_authorized=False)
        report['install_claim']=c.put(claim,claim_value)
        directory=os.open(claim.parent,os.O_RDONLY|os.O_DIRECTORY|os.O_NOFOLLOW)
        try:os.fsync(directory)
        finally:os.close(directory)
        c.put(out/'BEFORE-SINGLE-INSTALL.json',report)
        raw,report['install']=extra(o.ADB+['install','-r','--no-streaming',dep.artifact['signed_apk']['path']],
                                   'install118','install118',180)
        c.need(raw.splitlines() and raw.splitlines()[-1]==b'Success','actual PM118 success is required')
        report['after_installation']=api.installed(phone,dep,out,'after',118,extra)
        pair,_=q.capture_pair(phone,o,history,out,'post-install',True)
        report['post_census']=c.put(out/'post-install.json',pair)
        report['after_originals']=q.full_originals(phone,history,out,'after-originals',recovery)
        report['after_custody']=q.custody(phone,history,recovery,out,'after-custody',True)
        report['after_private'],after=q.inventory(phone,history,out,'after')
        report['closing']=q.session_snapshot(phone,history,out,'closing',True)
        module.require_same_blocked(context,report['after_custody'],after,report['closing'])
        c.same(before,after,'full before/after blocked private inventory including metadata unchanged')
        report['current_request_clock']=q.clock(phone,out,'current-request-clock')
        report['current_request']=api.verify_current_request(dep.current_host,dep.current_host_ref,dep.artifact,history,
            report['after_originals'],report['closing'],report['after_installation']['current_controller'],
            report['current_request_clock'],c.mkdir(out/'current-request'))
        c.same(report['current_request']['replay']['recorded_owned_identity'],recovery['recorded_owned_identity'],
               'actual118 full Request preserves the exact original115 owned identity')
        c.same(report['closing']['phase'],c.obj(pair['waves'][-1])['session_after']['phase'],'post118 waves preserve same blocked phase')
        c.read_ref(context['origin']['host_claim']);c.read_ref(context['origin_binding']['failed_result'])
        c.read_ref(context['origin_binding']['completion_result'])
        report['host_state_after']=old.host_state(dep,history)
        c.same(report['host_state_before'],report['host_state_after'],'original host state unchanged')
        c.same(len(report['processes']),5,'five actual complete118 update/readback/signature processes')
        report['ok']=True
    except BaseException as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    finally:
        try:
            if phone is not None:report['shell_commands']=dep.r.command_index(c,out)
            row=c.put(out/'RESULT.json',report)
        finally:
            if fd is not None:
                try:fcntl.flock(fd,fcntl.LOCK_UN)
                finally:os.close(fd)
    return report,row


def main():
    if sys.argv[1:]:raise ValueError('one fixed reviewed117-to118 update; no caller-selected flags')
    r,row=run();print(json.dumps(dict(ok=r['ok'],result=row,error=r.get('error'),
        install_dispatch_attempted=r['install_dispatch_attempted'],install_invocations=r['install_invocations'],
        automatic_retry=False,phone_inputs=0)))
    return 0 if r['ok'] else 1


if __name__=='__main__':raise SystemExit(main())
