package org.trillionnium.hepta.local;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import org.trillionnium.hepta.mobi048.Qwen4AppOwnedBridgeMain;

/** Pure recovery predicates; an acknowledgement never changes an old native cleanup result. */
final class Qwen4RecoveryContract {
    static final String IDLE_SCHEMA="hepta.mobi048.qwen4.recovery-idle.v1";
    static final String HISTORY_SCHEMA="hepta.mobi048.qwen4.recovery-history.v1";
    static final String ENTRY="org.trillionnium.hepta.mobi048.Qwen4AppOwnedBridgeMain";
    static void need(boolean ok,String reason)throws IOException{if(!ok)throw new IOException(reason);}
    static long number(Map<String,Object> m,String key)throws IOException{
        Object n=m.get(key);
        try{
            need(n instanceof Number,"missing recovery number: "+key);
            return new BigDecimal(n.toString()).longValueExact();
        }catch(ArithmeticException|NumberFormatException failure){throw new IOException("invalid recovery integer: "+key,failure);}
    }
    @SuppressWarnings("unchecked")
    static Map<String,Object> object(Object value)throws IOException{
        need(value instanceof Map,"recovery object required");return (Map<String,Object>)value;
    }
    static void process(Map<String,Object> p,int uid,boolean normalApp)throws IOException{
        need(p.keySet().equals(new HashSet<String>(Arrays.asList("pid","ppid","uid","start_ticks","argv_sha256","selinux_context","command"))),"exact historical process identity fields");
        need(number(p,"pid")>1&&number(p,"pid")<=Integer.MAX_VALUE&&number(p,"ppid")>0&&number(p,"ppid")<=Integer.MAX_VALUE
                &&number(p,"uid")==uid&&number(p,"start_ticks")>0&&Qwen4AppSessionContract.sha(p.get("argv_sha256")),"historical process identity values");
        need(p.get("command") instanceof String&&!((String)p.get("command")).isEmpty()&&((String)p.get("command")).indexOf('\0')<0,"historical command");
        need(p.get("selinux_context") instanceof String&&((String)p.get("selinux_context")).matches("u:r:untrusted_app(?:_[0-9]+)?:s0(?::c[0-9]+(?:,c[0-9]+)*)?"),"historical normal App SELinux domain");
        if(normalApp)need("org.trillionnium.hepta.local".equals(p.get("command")),"historical parent is not the normal App");
    }
    static void request(Map<String,Object> r,String id,String files,int uid)throws IOException{
        need((Qwen4AppOwnedBridgeMain.SCHEMA+".request").equals(r.get("schema"))&&id.equals(r.get("nonce"))
                &&files.equals(r.get("files_dir"))&&(files+"/mobi048-qwen4-app-owned/"+id).equals(r.get("session_dir")),"historical request namespace/nonce");
        need(r.get("boot_id") instanceof String&&((String)r.get("boot_id")).matches("[0-9a-f-]{36}"),"historical boot identity");
        need(number(r,"issued_elapsed_ms")>=0&&number(r,"deadline_elapsed_ms")>number(r,"issued_elapsed_ms"),"historical request deadline");
        need(Qwen4AppSessionContract.sha(r.get("installed_apk_sha256")),"historical installed APK binding");
        process(object(r.get("app_process")),uid,true);
    }
    static void ready(Map<String,Object> r,Map<String,Object> request,String id,String requestSha,int uid)throws IOException{
        need(r.keySet().equals(new HashSet<String>(Arrays.asList("schema","nonce","request_sha256","challenge_sha256","process","process_identity_sha256"))),"exact historical ready fields");
        need((Qwen4AppOwnedBridgeMain.SCHEMA+".ready").equals(r.get("schema"))&&id.equals(r.get("nonce"))
                &&requestSha.equals(r.get("request_sha256"))&&Qwen4AppSessionContract.sha(r.get("challenge_sha256"))
                &&Qwen4AppSessionContract.sha(r.get("process_identity_sha256")),"historical ready request/challenge binding");
        Map<String,Object> p=object(r.get("process")),parent=object(request.get("app_process"));process(p,uid,false);
        need(number(p,"ppid")==number(parent,"pid")&&p.get("selinux_context").equals(parent.get("selinux_context")),"historical worker parent/domain");
    }

    static final class JournalIdentity {
        final String requestId,state;
        JournalIdentity(String id,String state){requestId=id;this.state=state;}
    }
    /** A partial AtomicFile sidecar is archived as bytes; its missing identity is never launch/exit evidence. */
    static JournalIdentity journalIdentity(byte[] raw,int uid){
        if(raw==null)return new JournalIdentity(null,"absent_bytes");
        try{
            String text=java.nio.charset.StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(raw)).toString();
            Map<String,Object> j=org.trillionnium.hepta.mobi048.StrictJson.object(text);
            need(number(j,"app_uid")==uid,"historical journal App UID");
            Object id;
            if(Qwen4AppSessionContract.SCHEMA.equals(j.get("schema")))id=j.get("request_id");
            else if(IDLE_SCHEMA.equals(j.get("schema")))id=j.get("interrupted_request_id");
            else throw new IOException("unrecognized historical journal schema");
            if(id==null&&IDLE_SCHEMA.equals(j.get("schema")))return new JournalIdentity(null,"acknowledged_unknown_old_identity");
            need(Qwen4AppSessionContract.id(id),"historical request ID");
            return new JournalIdentity((String)id,"parsed_request_identity");
        }catch(Exception invalid){return new JournalIdentity(null,"unparsed_or_uncommitted_bytes_preserved");}
    }

    static Map<String,Object> newIdle(RecoveryJournalTransaction.Acknowledgement a,String prior,String historySha,String modelClosureSha){
        Map<String,Object> m=new LinkedHashMap<String,Object>();
        m.put("schema",IDLE_SCHEMA);m.put("phase","recovery_idle");m.put("app_uid",a.uid);m.put("request_id",a.sessionId);m.put("interrupted_request_id",prior);
        m.put("pending",false);m.put("running",false);m.put("automatic_resume",false);m.put("new_inference_started",false);
        m.put("status",RecoveryJournalTransaction.IDLE_STATUS);m.put("session_id",a.sessionId);
        m.put("recovery_transaction_id",a.transactionId);m.put("updated_wall_ms",a.wallMs);
        m.put("recovery_prepare_sha256",a.prepareSha256);m.put("recovery_ack_sha256",a.ackSha256);m.put("recovery_quiescence_sha256",a.quiescenceSha256);
        m.put("historical_evidence_sha256",historySha);m.put("model_sidecar_closure_sha256",modelClosureSha);m.put("old_native_cleanup","unknown");
        m.put("old_session_disposition","interrupted_not_resumed");m.put("process_inventory_scope",RecoveryJournalTransaction.SCOPE);
        m.put("origin","user_recovery_confirmation");return m;
    }
    static void idle(Map<String,Object> m,int uid,RecoveryJournalTransaction.Proof proof)throws IOException{
        need(m!=null&&m.size()==22&&IDLE_SCHEMA.equals(m.get("schema"))&&"recovery_idle".equals(m.get("phase"))
                &&number(m,"app_uid")==uid&&Qwen4AppSessionContract.id(m.get("request_id"))&&m.get("request_id").equals(m.get("session_id"))
                &&(m.get("interrupted_request_id")==null||Qwen4AppSessionContract.id(m.get("interrupted_request_id")))
                &&Boolean.FALSE.equals(m.get("pending"))&&Boolean.FALSE.equals(m.get("running"))
                &&Boolean.FALSE.equals(m.get("automatic_resume"))&&Boolean.FALSE.equals(m.get("new_inference_started"))
                &&Qwen4AppSessionContract.sha(m.get("historical_evidence_sha256"))&&Qwen4AppSessionContract.sha(m.get("model_sidecar_closure_sha256"))&&proof!=null&&proof.matches(m,uid),"Qwen4 recovery READY/new-idle proof mismatch");
    }
    private Qwen4RecoveryContract(){}
}
