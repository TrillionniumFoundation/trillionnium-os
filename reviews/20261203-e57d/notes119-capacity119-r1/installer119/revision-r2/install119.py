"""One explicit normal-idle118 to119 update; no UI/Clear/ACK or retries."""
from pathlib import Path
import copy,fcntl,hashlib,json,os,stat,subprocess,sys,time,traceback,types
CONTRACT_REF=None

def contract():
    row=CONTRACT_REF
    if not(type(row)is dict and set(row)=={'path','bytes','sha256'}):raise ValueError('UNBOUND reviewed119 update contract')
    p=Path(row['path']);a=p.lstat();raw=p.read_bytes();z=p.lstat()
    if not(p.is_absolute() and p.resolve()==p and stat.S_ISREG(a.st_mode) and a.st_nlink==1
        and (len(raw),hashlib.sha256(raw).hexdigest())==(row['bytes'],row['sha256']) and
        all(getattr(a,k)==getattr(z,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns'))):
        raise ValueError('complete fixed119 contract changed')
    m=types.ModuleType('normal119_once_contract');m.__file__=str(p);exec(compile(raw,str(p),'exec'),m.__dict__);return m


def run():
    k=contract();x=k.load();c=x['c'];o=x['o'];api=x['api'];dep=x['dep'];v=x['inputs']
    out=c.mkdir(k.ROOT/'actual-r1');producer=c.ref(Path(__file__).resolve())
    author=c.obj(v['author_manifest'])
    c.same(producer['path'],str(k.ROOT/'install119.py'),'one fixed119 executable entry')
    c.same(c.read_ref(producer),k.metadata_bind(c,c.read_ref(author['files']['install119.py']),dict(CONTRACT_REF=CONTRACT_REF)),
        'whole once-only119 entry metadata inverse')
    report=dict(schema='hepta.normal118.same-signer-update119.v1',ok=False,source=producer,contract=CONTRACT_REF,
        inputs=v,target=dep.artifact,helper_derivation=x['derivation'],phone_inputs=0,activity_launches=0,
        root_commands=0,private_mutations=0,direct_task_removals=0,signals_sent=0,automatic_retry=False,
        install_dispatch_attempted=False,install_invocations=0,clear_invocations=0,ack_invocations=0,
        business_started=False,original118_recovery_retained=True,operation_lock_acquired=False,
        physical_history_frozen=False,processes=[])
    fd=None;phone=None;pair=clock=None
    try:
        report['historical_cleanup_replay']=c.put(out/'HISTORICAL-CLEANUP-REPLAY.json',
            k.replay_cleanup(x,c.mkdir(out/'historical-cleanup-host')))
        report['original_failed_update_replay']=c.put(out/'ORIGINAL-FAILED-UPDATE-REPLAY.json',
            k.replay_failed_prefix(x,c.mkdir(out/'original-failed-prefix-host'),c.obj(report['historical_cleanup_replay'])))
        claim=k.claim_path(x);claim.parent.mkdir(mode=0o700,exist_ok=True);parent=claim.parent.lstat()
        c.need(claim.parent.resolve()==claim.parent and stat.S_ISDIR(parent.st_mode) and parent.st_uid==1000
            and stat.S_IMODE(parent.st_mode)==0o700,'private canonical independent update claim directory')
        c.need(not claim.exists() and not claim.is_symlink(),'119 claim already spent; reconcile the original attempt only')
        c.same(Path('/proc/sys/kernel/random/boot_id').read_text().strip(),c.HOST_BOOT,'same actual host epoch')
        s=o.LOCK.lstat();c.need(o.LOCK==Path('/home/qq/.local/state/hepta/razr-operation.lock') and o.LOCK.resolve()==o.LOCK
            and (s.st_dev,s.st_ino)==tuple(o.LOCK_ID)==(66306,55364314) and s.st_uid==s.st_gid==1000
            and s.st_mode==0o100600 and s.st_nlink==1,'exact existing original operation mutex')
        fd=os.open(o.LOCK,os.O_RDWR|os.O_NOFOLLOW|os.O_CLOEXEC);fcntl.flock(fd,fcntl.LOCK_EX|fcntl.LOCK_NB)
        z=os.fstat(fd);c.same((z.st_dev,z.st_ino,z.st_uid,z.st_gid,z.st_mode,z.st_nlink),
            (s.st_dev,s.st_ino,s.st_uid,s.st_gid,s.st_mode,s.st_nlink),'same opened original operation mutex')
        report['operation_lock_acquired']=True
        report['host_before']=k.host_snapshot(x)
        phone=x['private'].readonly_phone_class(o)(out,fd,copy.deepcopy(x['state']));phone.lock_check()
        def extra(argv,label,purpose,timeout=90):
            phone.lock_check();c.need(api.process_allowed(dep,argv,purpose,out),'only fixed PM/readback/signature processes')
            intent=c.put(out/(label+'.process.intent.json'),dict(argv=argv,purpose=purpose,automatic_retry=False))
            began=time.monotonic_ns();complete=False;rc=None;so=se=b''
            if purpose=='install119':
                c.same(report['install_invocations'],0,'one package-manager invocation only')
                c.same(host_apk_identity(),target_identity,'same complete validated APK object before PM')
                report['dispatch_freshness']=api.fresh_dispatch(pair,clock,began)
                report.update(install_dispatch_attempted=True,install_invocations=1)
            try:
                result=subprocess.run(argv,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                    timeout=timeout,check=False,env={'PATH':'/usr/bin:/bin','LANG':'C.UTF-8'})
                rc,so,se=result.returncode,result.stdout,result.stderr;complete=True
            except subprocess.TimeoutExpired as error:so=error.stdout or b'';se=error.stderr or b''
            row=dict(schema='hepta.install119.process.v1',purpose=purpose,argv=argv,exit_code=rc,complete=complete,
                automatic_retry=False,main_screen_inputs=0,cover_screen_inputs=0,preceding_shell_commands=phone.n,
                started_monotonic_ns=began,finished_monotonic_ns=time.monotonic_ns(),intent=intent,
                stdout=c.put(out/(label+'.process.stdout'),so),stderr=c.put(out/(label+'.process.stderr'),se))
            row['metadata']=c.put(out/(label+'.process.json'),row);report['processes'].append(row)
            c.put(out/('PROCESS-PROGRESS-'+str(len(report['processes'])).zfill(2)+'.json'),report)
            c.need(complete and rc==0 and se==b'','process failed or uncertain; spent119 claim is not retried')
            api.process_replay(dep,row,argv,label,purpose,out,phone.n);return so,row
        report['before_installation']=api.installed(phone,dep,out,'before',118,extra)
        c.same(report['before_installation']['current_controller'],x['baseline']['verification']['current_controller'],
            'exact actual restored118 controller; no drift or downgrade')
        report['before_custody']=k.private_custody(x,phone,c.mkdir(out/'before-custody'))
        report['before_private'],before=k.preserve(x,phone,out,'before')
        report['before_control']=k.idle_control(x,phone,out,'before')
        c.read_ref(dep.artifact['signed_apk'])
        def host_apk_identity():
            p=Path(dep.artifact['signed_apk']['path']);st=p.lstat()
            c.need(p.resolve()==p and stat.S_ISREG(st.st_mode) and st.st_nlink==1,'same canonical signed target APK')
            return{k:getattr(st,k)for k in('st_dev','st_ino','st_uid','st_gid','st_mode','st_nlink','st_size','st_mtime_ns','st_ctime_ns')}
        target_identity=host_apk_identity();report['target_apk_object']=target_identity
        pair=k.absence_pair(x,phone,out,'admission');report['admission']=c.put(out/'ADMISSION.json',pair)
        clock=k.clock(x,phone,out,'admission-clock');report['admission_clock']=clock
        point=time.monotonic_ns();report['admission_host_monotonic_ns']=point
        report['preclaim_freshness']=api.fresh_dispatch(pair,clock,point)
        claim_value=dict(schema='hepta.normal118.update119.once-claim.v1',serial=c.SERIAL,phone_boot=c.PHONE_BOOT,
            host_boot=c.HOST_BOOT,uid=c.UID,signer_sha256=c.CERT,old_controller=report['before_installation']['current_controller'],
            target_apk=dep.artifact['signed_apk'],parent_ready=v['parent_ready'],latest_cleanup=v['latest_cleanup_result'],
            source=producer,contract=CONTRACT_REF,admission=report['admission'],output=str(out),automatic_retry=False,
            effect='one_same_signer_normal118_to119_update',app_launch_authorized=False,private_edits_authorized=False,
            cleanup_authorized=False,clear_authorized=False,ack_authorized=False)
        report['install_claim']=c.put(claim,claim_value)
        directory=os.open(claim.parent,os.O_RDONLY|os.O_DIRECTORY|os.O_NOFOLLOW)
        try:os.fsync(directory)
        finally:os.close(directory)
        c.put(out/'BEFORE-SINGLE-INSTALL.json',report)
        raw,report['install']=extra(o.ADB+['install','-r','--no-streaming',dep.artifact['signed_apk']['path']],
            'install119','install119',180)
        c.need(raw.splitlines() and raw.splitlines()[-1]==b'Success','actual unique PM119 success required')
        report['after_installation']=api.installed(phone,dep,out,'after',119,extra)
        pair=k.absence_pair(x,phone,out,'post-install');report['post_absence']=c.put(out/'POST-ABSENCE.json',pair)
        report['after_custody']=k.private_custody(x,phone,c.mkdir(out/'after-custody'))
        report['after_private'],after=k.preserve(x,phone,out,'after')
        report['after_control']=k.idle_control(x,phone,out,'closing')
        c.same(before,after,'all complete private task/run/settings/archive bytes and permissions preserved')
        c.same(c.read_ref(report['before_control']['control']['body']),c.read_ref(report['after_control']['control']['body']),
            'exact acknowledged control bytes preserved, without another Clear/ACK')
        c.same(host_apk_identity(),target_identity,'signed APK input object unchanged')
        report['host_after']=k.host_snapshot(x);c.same(report['host_before'],report['host_after'],'all original HOST state/claims unchanged')
        c.same(len(report['processes']),5,'two complete APK readbacks, two signer verifications, one PM update')
        c.read_ref(report['install_claim']);report['ok']=True
    except BaseException as error:report.update(error=type(error).__name__+': '+str(error),traceback=traceback.format_exc())
    finally:
        try:
            if phone is not None:report['shell_commands']=api.command_index(c,out)
            row=c.put(out/'RESULT.json',report)
        finally:
            if fd is not None:
                try:fcntl.flock(fd,fcntl.LOCK_UN)
                finally:os.close(fd)
    return report,row


def main():
    if sys.argv[1:]:raise ValueError('one fixed source-bound normal118→119 entry; no caller-selected flags')
    r,row=run();print(json.dumps(dict(ok=r['ok'],result=row,error=r.get('error'),
        install_dispatch_attempted=r['install_dispatch_attempted'],install_invocations=r['install_invocations'],
        automatic_retry=False,phone_inputs=0,clear_invocations=0,ack_invocations=0)))
    return 0 if r['ok']else 1


if __name__=='__main__':raise SystemExit(main())
