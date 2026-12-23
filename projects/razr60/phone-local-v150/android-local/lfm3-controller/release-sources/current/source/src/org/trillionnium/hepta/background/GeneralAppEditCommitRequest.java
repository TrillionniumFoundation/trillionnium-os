package org.trillionnium.hepta.background;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A separate, closed v9 editing domain. It only removes one freshly observed
 * trailing ASCII space from an owned new NotallyX field. The final text is the
 * original authorized value. This is normal editable key input; no clipboard,
 * IME selection, app-private storage or existing-note editing is permitted.
 * The old Back record is used only for common identity and once-pair mechanics;
 * a v6 Back request never acquires this v9 editing operation. */
public final class GeneralAppEditCommitRequest {
    public static final int VERSION=9,KEY_CODE=67;
    public static final long MAX_STAGED_AGE_MS=5000;
    public static final String OP="general_app_notally_edit_commit";
    public static final String SCHEMA="hepta.general-app-notally-edit-commit.v1";
    public static final String PACKAGE="com.philkes.notallyx";
    public static final String TITLE=PACKAGE+":id/EnterTitle",BODY=PACKAGE+":id/EnterBody";
    private static final String APK="aae56d6be2a3dff87d28faa4c3a7b33072ad22871804e7e69e75912ff987ce33";
    private static final String SIGNER="d214b6057b79f82509ddcd1e351965b3c6ecc4b2a3896e5cdf885a70a0b61dfd";
    private static final Set<String> EXTRA=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
        "field_resource","field_node_id","field_node_path","field_fingerprint_sha256",
        "final_text_sha256","staged_text_sha256","staged_utf16_length","staged_elapsed_ms")));
    final GeneralAppBackRequest binding;
    public final String fieldResource,nodeId,nodePath,nodeFingerprint,finalTextSha256,stagedTextSha256;
    public final int stagedLength;
    public final long stagedAt;

    private GeneralAppEditCommitRequest(Map<String,Object> fields)throws BrokerProtocol.Refusal {
        need(fields!=null&&number(fields,"version")==VERSION&&OP.equals(string(fields,"op")),"GENERAL_EDIT_COMMIT_DOMAIN");
        Map<String,Object> common=new LinkedHashMap<String,Object>(fields);
        for(String field:EXTRA)need(common.remove(field)!=null,"GENERAL_EDIT_COMMIT_FIELDS");
        common.put("version",Long.valueOf(GeneralAppBackRequest.VERSION));
        common.put("op",GeneralAppBackRequest.OP);
        binding=GeneralAppBackRequest.fromFields(common);
        fieldResource=string(fields,"field_resource");nodeId=string(fields,"field_node_id");
        nodePath=string(fields,"field_node_path");nodeFingerprint=string(fields,"field_fingerprint_sha256");
        finalTextSha256=string(fields,"final_text_sha256");stagedTextSha256=string(fields,"staged_text_sha256");
        long length=number(fields,"staged_utf16_length");stagedAt=number(fields,"staged_elapsed_ms");
        need(PACKAGE.equals(binding.packageName)&&(TITLE.equals(fieldResource)||BODY.equals(fieldResource))
            &&nodeId.matches("n[1-9][0-9]{0,4}")&&nodePath.matches("0(?:/[0-9]{1,4}){1,32}")
            &&ProfileIdentity.hash(nodeFingerprint)&&ProfileIdentity.hash(finalTextSha256)
            &&ProfileIdentity.hash(stagedTextSha256)&&!finalTextSha256.equals(stagedTextSha256)
            &&length>=2&&length<=2049&&stagedAt>0&&stagedAt<binding.deadline
            &&stagedAt<=Long.MAX_VALUE-MAX_STAGED_AGE_MS,"GENERAL_EDIT_COMMIT_IDENTITY");
        stagedLength=(int)length;
    }
    static GeneralAppEditCommitRequest fromFields(Map<String,Object> fields)throws BrokerProtocol.Refusal {
        return new GeneralAppEditCommitRequest(fields);
    }

    void authenticate(BrokerProtocol.Config config)throws BrokerProtocol.Refusal {
        binding.authenticate(config);requireTarget(config.profileTarget);
    }
    public static void requireTarget(ProfileInstallation target)throws BrokerProtocol.Refusal {
        need(target instanceof ExplicitProfileTarget&&PACKAGE.equals(target.packageName)
            &&(PACKAGE+"/"+PACKAGE+".presentation.activity.main.MainActivity").equals(target.component)
            &&target.versionCode==71140&&target.profile.userId==10&&target.profile.serial==10
            &&target.profile.parentUserId==0&&ProfileIdentity.MANAGED.equals(target.profile.type)
            &&target.fullUid/100000==10&&target.fullUid%100000>=10000&&target.fullUid%100000<90000
            &&target.apkHashes.size()==1&&APK.equals(target.apkHashes.get("base"))
            &&target.signerSha256.size()==1&&target.signerSha256.contains(SIGNER),"GENERAL_EDIT_COMMIT_PINNED_INSTALL_REQUIRED");
    }
    void requireCurrent(ProfileInstallation target,String generation,int display,WindowOwnership actual,long now)
            throws BrokerProtocol.Refusal {
        requireTarget(target);binding.requireCurrent(target,generation,display,actual,now);
        need(now>=stagedAt&&now<stagedAt+MAX_STAGED_AGE_MS&&now<binding.deadline,
            "GENERAL_EDIT_COMMIT_STAGED_FIELD_EXPIRED");
    }
    Map<String,Object> evidence() {
        Map<String,Object> m=new LinkedHashMap<String,Object>(binding.evidence());
        m.put("schema",SCHEMA);m.put("input_protocol_version",VERSION);m.put("operation",OP);
        m.put("field_resource",fieldResource);m.put("field_node_id",nodeId);m.put("field_node_path",nodePath);
        m.put("field_fingerprint_sha256",nodeFingerprint);m.put("final_text_sha256",finalTextSha256);
        m.put("staged_text_sha256",stagedTextSha256);m.put("staged_utf16_length",stagedLength);
        m.put("staged_elapsed_ms",stagedAt);m.put("maximum_staged_age_ms",MAX_STAGED_AGE_MS);
        m.put("key_code",KEY_CODE);m.put("virtual_key_event_budget",2);
        m.put("staged_suffix_utf8_hex","20");m.put("node_focus_atomic_with_key_dispatch",false);
        m.put("clipboard_used",false);m.put("ime_configuration_changed",false);
        return Collections.unmodifiableMap(m);
    }
    Map<String,Object> pairEvidence(GeneralAppBackRequest.Attempt pair) {
        Map<String,Object> m=new LinkedHashMap<String,Object>(pair.evidence());
        m.put("schema","hepta.general-app-notally-edit-key-pair.v1");m.put("input_protocol_version",VERSION);
        m.put("operation",OP);m.put("key_code",KEY_CODE);
        return Collections.unmodifiableMap(m);
    }
    private static void need(boolean value,String code)throws BrokerProtocol.Refusal {
        if(!value)throw new BrokerProtocol.Refusal(code);
    }
    private static String string(Map<String,Object> fields,String key)throws BrokerProtocol.Refusal {
        Object value=fields.get(key);need(value instanceof String,"GENERAL_EDIT_COMMIT_FIELD_TYPE");return(String)value;
    }
    private static long number(Map<String,Object> fields,String key)throws BrokerProtocol.Refusal {
        Object value=fields.get(key);need(value instanceof Long,"GENERAL_EDIT_COMMIT_FIELD_TYPE");return((Long)value).longValue();
    }
}
