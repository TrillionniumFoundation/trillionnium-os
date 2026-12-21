package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** An immutable selector for one already accepted, expired, closing task.
 * It is not an input, model, cancellation, lease-extension or cleanup capability.
 * The App always reparses its own journal and retains the original recovery gates. */
final class GeneralAppRecoverySubject {
    static final String PREFIX="hepta_recovery_";
    static final String MODE="general_task_recovery_v1";
    static final String MODE_KEY=PREFIX+"mode";
    static final Set<String> KEYS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            MODE_KEY,PREFIX+"task_id",PREFIX+"generation",PREFIX+"owner_sha256",PREFIX+"target_sha256",
            PREFIX+"scope_sha256",PREFIX+"journal_sha256",PREFIX+"owner_uid",PREFIX+"boot_count",
            PREFIX+"expires_elapsed_ms")));
    final String task,generation,owner,target,scope,journal;
    final int uid,boot;
    final long expires;
    private GeneralAppRecoverySubject(String task,String generation,String owner,String target,String scope,
            String journal,int uid,int boot,long expires){
        this.task=task;this.generation=generation;this.owner=owner;this.target=target;this.scope=scope;
        this.journal=journal;this.uid=uid;this.boot=boot;this.expires=expires;
    }
    static GeneralAppRecoverySubject parse(Map<String,?> fields){
        need(fields!=null&&fields.keySet().equals(KEYS),"RECOVERY_SELECTOR_FIELDS");
        need(MODE.equals(text(fields,MODE_KEY)),"RECOVERY_SELECTOR_MODE");
        String task=text(fields,PREFIX+"task_id"),generation=text(fields,PREFIX+"generation");
        need(task.matches("[0-9a-f]{32}"),"RECOVERY_SELECTOR_TASK");
        need(generation.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"),"RECOVERY_SELECTOR_GENERATION");
        String owner=digest(fields,"owner_sha256"),target=digest(fields,"target_sha256"),
                scope=digest(fields,"scope_sha256"),journal=digest(fields,"journal_sha256");
        long uid=decimal(fields,"owner_uid"),boot=decimal(fields,"boot_count"),expires=decimal(fields,"expires_elapsed_ms");
        need(uid>=10000&&uid<100000&&boot<=Integer.MAX_VALUE&&expires>0,"RECOVERY_SELECTOR_NUMBERS");
        return new GeneralAppRecoverySubject(task,generation,owner,target,scope,journal,(int)uid,(int)boot,expires);
    }
    private static String text(Map<String,?> fields,String key){
        Object value=fields.get(key);
        need(value instanceof String&&((String)value).length()<=256,"RECOVERY_SELECTOR_TYPE");
        return (String)value;
    }
    private static String digest(Map<String,?> fields,String suffix){
        String value=text(fields,PREFIX+suffix);need(value.matches("[0-9a-f]{64}"),"RECOVERY_SELECTOR_DIGEST");return value;
    }
    private static long decimal(Map<String,?> fields,String suffix){
        String value=text(fields,PREFIX+suffix);need(value.matches("0|[1-9][0-9]{0,18}"),"RECOVERY_SELECTOR_DECIMAL");
        try{return Long.parseLong(value);}catch(NumberFormatException bad){throw new IllegalArgumentException("RECOVERY_SELECTOR_RANGE",bad);}
    }
    String savedIdentity(){return MODE+"|"+task+"|"+generation+"|"+owner+"|"+target+"|"+scope+"|"+journal+"|"+uid+"|"+boot+"|"+expires;}
    String fingerprint(){return GeneralAppContract.sha(savedIdentity().getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    void requireSaved(String saved){need(savedIdentity().equals(saved),"RECOVERY_RECREATED_SELECTOR_CHANGED");}
    void requireLease(GeneralAppContract.Lease lease,int currentUid)throws Exception{
        need(lease!=null,"RECOVERY_ORIGINAL_LEASE_MISSING");
        requireSnapshot(lease.journalSha256,lease.json(),currentUid);
    }
    /** Actual comparison used by requireLease; snapshots in HOST tests are synthetic. */
    void requireSnapshot(String rawSha,JSONObject value,int currentUid)throws Exception{
        need(journal.equals(rawSha)&&task.equals(GeneralAppContract.string(value,"task_id"))
                &&generation.equals(GeneralAppContract.string(value,"generation"))
                &&owner.equals(GeneralAppContract.string(value,"owner_sha256"))
                &&target.equals(GeneralAppContract.string(value,"target_sha256"))
                &&scope.equals(GeneralAppContract.string(value,"scope_sha256")),"RECOVERY_ORIGINAL_SUBJECT_CHANGED");
        need(currentUid==uid&&GeneralAppContract.number(value,"owner_uid")==uid
                &&GeneralAppContract.number(value,"boot_count")==boot
                &&GeneralAppContract.number(value,"expires_elapsed_ms")==expires,"RECOVERY_ORIGINAL_EPOCH_CHANGED");
        String state=GeneralAppContract.string(value,"state");
        need("CLOSING".equals(state)||"CLEANUP_UNKNOWN".equals(state)||"RELEASED".equals(state),
                "RECOVERY_ORIGINAL_NOT_CLOSING");
    }
    /** One explicit click per page instance, retained across recreation.
     * Claim precedes the call: an exception cannot make an unknown attempt replayable. */
    static final class Click {
        private final String identity;
        private boolean consumed;
        Click(GeneralAppRecoverySubject subject,boolean consumed){this.identity=subject.savedIdentity();this.consumed=consumed;}
        boolean consumed(){return consumed;}
        void claim(GeneralAppRecoverySubject subject,boolean current,boolean visible,boolean focused){
            need(!consumed&&identity.equals(subject.savedIdentity())&&current&&visible&&focused,"RECOVERY_CLICK_NOT_CURRENT");
            consumed=true;
        }
    }
    static void need(boolean value,String message){if(!value)throw new IllegalArgumentException(message);}
}
