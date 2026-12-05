package org.trillionnium.hepta.local;

import android.content.Context;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.trillionnium.hepta.mobi048.AppOwnedBridgeMain;
import org.trillionnium.hepta.mobi048.StrictJson;

/** Read-only historical bindings plus fresh, scoped absence checks. Never signals any PID. */
final class Mobi048RecoveryEvidence {
    private static final String[] ORIGINAL={RecoveryJournalTransaction.ACTIVE,RecoveryJournalTransaction.LATCH,
        RecoveryJournalTransaction.ACTIVE+".bak",RecoveryJournalTransaction.ACTIVE+".new"};
    private static final String[] LEAVES={"request.json","app-owner.claim.json","worker-ready.json","worker-ready.commit",
        "worker-identity.json","lease.json","admission.json","app-receipt.json"};
    final String priorId;final Map<String,Object> record;final List<Map<String,Object>> known=new ArrayList<Map<String,Object>>();
    private final File files;private final int uid;private final Map<String,byte[]> inputs=new LinkedHashMap<String,byte[]>();
    private final Map<String,Object> owner;
    private Mobi048RecoveryEvidence(Context context,Mobi048RecoveryStore store)throws Exception{
        uid=android.os.Process.myUid();files=context.getFilesDir().getCanonicalFile();
        owner=AppOwnedBridgeMain.recoveryOwnerSnapshot();
        Map<String,Object> originals=new LinkedHashMap<String,Object>();Set<String> ids=new LinkedHashSet<String>();
        for(String name:ORIGINAL){
            byte[] b=store.read(name);Map<String,Object> ref=reference(b);
            if(!RecoveryJournalTransaction.LATCH.equals(name)){
                Mobi048RecoveryContract.JournalIdentity parsed=Mobi048RecoveryContract.journalIdentity(b,uid);
                ref.put("identity_state",parsed.state);ref.put("parsed_request_id",parsed.requestId);
                if(parsed.requestId!=null)ids.add(parsed.requestId);
            }
            originals.put(name,ref);
        }
        Mobi048RecoveryContract.need(ids.size()<=3,"historical 048 request count exceeds journal sidecar bound");
        priorId=ids.isEmpty()?null:ids.iterator().next();List<Map<String,Object>> sessions=new ArrayList<Map<String,Object>>();
        for(String id:ids)sessions.add(session(id));
        record=new LinkedHashMap<String,Object>();
        record.put("schema",Mobi048RecoveryContract.HISTORY_SCHEMA);record.put("app_uid",uid);record.put("prior_request_id",priorId);
        record.put("historical_request_identity_available",!ids.isEmpty());
        record.put("original_records",originals);record.put("sessions",sessions);record.put("known_processes",known);
        record.put("current_owner",owner);record.put("initial_known_pid_absence",check());
        record.put("missing_ready_is_not_never_started",true);record.put("old_native_cleanup","unknown");
        record.put("process_inventory_scope",RecoveryJournalTransaction.SCOPE);record.put("signals_sent",false);
    }
    static Mobi048RecoveryEvidence capture(Context context,Mobi048RecoveryStore store)throws Exception{return new Mobi048RecoveryEvidence(context,store);}
    private static Map<String,Object> reference(byte[] b)throws Exception{
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("present",b!=null);m.put("bytes",b==null?0:b.length);
        m.put("sha256",b==null?null:MobiMindContract.sha(b));return m;
    }
    private byte[] readInput(File p)throws Exception{
        Mobi048RecoveryContract.need(p.getCanonicalFile().equals(p),"historical input path alias");
        byte[] b=MobiMindPrivateFiles.exists(p)?MobiMindPrivateFiles.read(p,131072,true).bytes:null;
        inputs.put(p.getPath(),b);return b;
    }
    private static Map<String,Object> json(byte[] b)throws Exception{
        Mobi048RecoveryContract.need(b!=null&&b.length>0,"missing historical JSON record");
        return StrictJson.object(new String(b,StandardCharsets.UTF_8));
    }
    private Map<String,Object> session(String id)throws Exception{
        File run=new File(new File(files,"mobi048-app-owned"),id);
        Mobi048RecoveryContract.need(run.getCanonicalFile().equals(run),"historical session path alias");
        Map<String,byte[]> values=new LinkedHashMap<String,byte[]>();Map<String,Object> refs=new LinkedHashMap<String,Object>();
        for(String leaf:LEAVES){byte[] b=readInput(new File(run,leaf));values.put(leaf,b);refs.put(leaf,reference(b));}
        byte[] raw=values.get("request.json"),ready=values.get("worker-ready.json"),commit=values.get("worker-ready.commit");
        Map<String,Object> req=null;String reqSha=raw==null?null:MobiMindContract.sha(raw);
        String requestState=raw==null?"absent":"uncommitted_bytes_preserved";
        if(raw!=null){
            try{
                Map<String,Object> candidate=json(raw);Mobi048RecoveryContract.request(candidate,id,files.getPath(),uid);
                req=candidate;requestState="parsed_request_binding";
            }catch(Exception invalid){
                if(commit!=null)throw new IOException("committed ready has an invalid historical request",invalid);
                requestState="uncommitted_invalid_or_partial_bytes_preserved";
            }
        }
        if(req!=null)addKnown("old_app",id,(String)req.get("boot_id"),Mobi048RecoveryContract.object(req.get("app_process")));
        String readyState="absent_identity_not_persisted";
        if(commit!=null){
            Mobi048RecoveryContract.need(commit.length==0&&req!=null&&ready!=null,"committed ready lacks its original request/record");
            Map<String,Object> c=json(values.get("app-owner.claim.json"));
            Mobi048RecoveryContract.need((AppOwnedBridgeMain.SCHEMA+".app-owner").equals(c.get("schema"))&&id.equals(c.get("nonce"))
                &&reqSha.equals(c.get("request_sha256"))&&req.get("installed_apk_sha256").equals(c.get("installed_apk_sha256"))
                &&"normal_app_direct_parent".equals(c.get("role"))&&Boolean.FALSE.equals(c.get("separate_supervisor_process"))
                &&StrictJson.write(req.get("app_process")).equals(StrictJson.write(c.get("process"))),"committed historical App owner claim mismatch");
            Map<String,Object> v=json(ready);Mobi048RecoveryContract.ready(v,req,id,reqSha,uid);
            Map<String,Object> identity=Mobi048RecoveryContract.object(v.get("process"));
            Mobi048RecoveryContract.need(v.get("process_identity_sha256").equals(MobiMindContract.sha(StrictJson.write(identity).getBytes(StandardCharsets.UTF_8))),"historical ready process identity digest");
            addKnown("old_worker",id,(String)req.get("boot_id"),identity);readyState="committed_request_bound_identity";
        }else if(ready!=null){
            // A crash can interrupt any create-only file before its commit. These bytes remain
            // recorded; missing/uncommitted identity never substitutes for the complete census.
            readyState="uncommitted_bytes_preserved_full_uid_census_required";
        }
        Map<String,Object> s=new LinkedHashMap<String,Object>();s.put("request_id",id);s.put("request_path",new File(run,"request.json").getPath());
        s.put("request_sha256",reqSha);s.put("request_state",requestState);s.put("ready_state",readyState);s.put("files",refs);
        s.put("historical_launch_or_exit_inferred_from_missing_files",false);return s;
    }
    private void addKnown(String role,String id,String boot,Map<String,Object> identity){
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("role",role);m.put("request_id",id);m.put("boot_id",boot);m.put("process",identity);known.add(m);
    }
    List<Map<String,Object>> check()throws Exception{
        Map<String,Object> now=AppOwnedBridgeMain.recoveryOwnerSnapshot();
        Mobi048RecoveryContract.need(StrictJson.write(owner).equals(StrictJson.write(now)),"current recovery App identity/boot changed");
        for(Map.Entry<String,byte[]> e:inputs.entrySet()){
            File p=new File(e.getKey());byte[] b=MobiMindPrivateFiles.exists(p)?MobiMindPrivateFiles.read(p,131072,true).bytes:null;
            Mobi048RecoveryContract.need(Arrays.equals(e.getValue(),b),"historical 048 input changed during recovery");
        }
        List<Map<String,Object>> observations=new ArrayList<Map<String,Object>>();
        for(Map<String,Object> entry:known){
            Map<String,Object> p=Mobi048RecoveryContract.object(entry.get("process"));
            int pid=(int)Mobi048RecoveryContract.number(p,"pid");Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("role",entry.get("role"));out.put("request_id",entry.get("request_id"));out.put("pid",pid);
            out.put("start_ticks",p.get("start_ticks"));out.put("argv_sha256",p.get("argv_sha256"));
            out.put("observed_elapsed_ms",android.os.SystemClock.elapsedRealtime());
            if(!entry.get("boot_id").equals(now.get("boot_id"))){out.put("absence_reason","different_phone_boot");observations.add(out);continue;}
            try{
                StructStat d=Os.lstat("/proc/"+pid);
                Mobi048RecoveryContract.need(OsConstants.S_ISDIR(d.st_mode),"known PID no longer resolves to a process directory");
                if(d.st_uid!=uid){out.put("absence_reason","pid_reused_by_different_uid");out.put("current_directory_uid",d.st_uid);}
                else{
                    Map<String,Object> current=Mobi048RecoveryContract.object(now.get("process"));
                    Mobi048RecoveryContract.need(pid==android.os.Process.myPid()&&Mobi048RecoveryContract.number(current,"start_ticks")!=Mobi048RecoveryContract.number(p,"start_ticks"),"historical same-UID PID is still present or cannot be distinguished");
                    StructStat end=Os.lstat("/proc/"+pid);
                    Mobi048RecoveryContract.need(end.st_uid==d.st_uid&&end.st_dev==d.st_dev&&end.st_ino==d.st_ino,"known PID changed during check");
                    out.put("absence_reason","pid_reused_by_current_app");out.put("current_start_ticks",current.get("start_ticks"));
                    out.put("current_argv_sha256",current.get("argv_sha256"));
                }
            }catch(ErrnoException ex){
                if(ex.errno!=OsConstants.ENOENT)throw new IOException("known PID absence unreadable",ex);
                out.put("absence_reason","proc_directory_absent");
            }
            observations.add(out);
        }
        return observations;
    }
    static void verifyHistorical(Mobi048RecoveryStore store,Map<String,Object> idle,RecoveryJournalTransaction.Proof proof)throws Exception{
        String dir="session-acknowledgements/"+proof.acknowledgement.transactionId+"/";
        byte[] raw=store.read(dir+"HISTORICAL.json");Mobi048RecoveryContract.need(raw!=null&&idle.get("historical_evidence_sha256").equals(MobiMindContract.sha(raw)),"048 historical recovery evidence missing or changed");
        Map<String,Object> h=MobiMindContract.jsonObject(raw);
        Mobi048RecoveryContract.need(Mobi048RecoveryContract.HISTORY_SCHEMA.equals(h.get("schema"))&&java.util.Objects.equals(idle.get("interrupted_request_id"),h.get("prior_request_id"))
                &&Mobi048RecoveryContract.number(h,"app_uid")==proof.acknowledgement.uid
                &&Boolean.valueOf(h.get("prior_request_id")!=null).equals(h.get("historical_request_identity_available"))
                &&"unknown".equals(h.get("old_native_cleanup"))&&Boolean.TRUE.equals(h.get("missing_ready_is_not_never_started"))
                &&Boolean.FALSE.equals(h.get("signals_sent"))&&RecoveryJournalTransaction.SCOPE.equals(h.get("process_inventory_scope")),"048 historical recovery policy mismatch");
        Map<String,Object> originals=Mobi048RecoveryContract.object(h.get("original_records"));
        Map<String,String> p=RecoveryJournalTransaction.parse(store.read(dir+"PREPARE.record"));
        for(int i=0;i<ORIGINAL.length;i++){
            Map<String,Object> r=Mobi048RecoveryContract.object(originals.get(ORIGINAL[i]));String k="original."+i+".";
            boolean present=Boolean.TRUE.equals(r.get("present"));
            Mobi048RecoveryContract.need(ORIGINAL[i].equals(p.get(k+"name"))&&Boolean.toString(present).equals(p.get(k+"present"))
                &&Long.toString(Mobi048RecoveryContract.number(r,"bytes")).equals(p.get(k+"bytes"))
                &&(present?r.get("sha256"):"absent").equals(p.get(k+"sha256")),"historical snapshot does not match immutable transaction archive");
        }
    }
}
