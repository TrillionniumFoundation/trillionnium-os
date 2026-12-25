package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Closed General v10 Notes domain. The legacy v4 request remains forbidden for
 * General leases. Only the compiled, pinned exported SEND component is used. */
public final class GeneralAppNotesCreateRequest {
    public static final int VERSION=10;
    public static final String OP="general_app_notes_create";
    public static final String SCHEMA="hepta.general-app-notes-create.v1";
    public static final String RESULT_SCHEMA="hepta.general-app-notes-fixed-intent.v1";
    public final GeneralAppBackRequest binding;
    public final String title,body,fixedAttemptId;
    public final int targetUid;
    private GeneralAppNotesCreateRequest(Map<String,Object> fields)throws BrokerProtocol.Refusal {
        need(fields!=null&&number(fields,"version")==VERSION&&OP.equals(string(fields,"op")),"GENERAL_NOTES_DOMAIN");
        Map<String,Object> common=new LinkedHashMap<String,Object>(fields);
        for(String key:Arrays.asList("notes_title","payload","target_uid"))
            need(common.remove(key)!=null,"GENERAL_NOTES_FIELDS");
        common.put("version",Long.valueOf(GeneralAppBackRequest.VERSION));
        common.put("op",GeneralAppBackRequest.OP);
        binding=GeneralAppBackRequest.fromFields(common);
        title=string(fields,"notes_title");body=string(fields,"payload");
        long uid=number(fields,"target_uid");
        need(uid>=1010000&&uid<1090000&&ProfileNotesTarget.PACKAGE.equals(binding.packageName),"GENERAL_NOTES_TARGET");
        targetUid=(int)uid;
        try{
            FixedIntentTools.validateNotesTitle(FixedIntentTools.NOTES_CREATE,title);
            FixedIntentTools.forAction(FixedIntentTools.NOTES_CREATE).validatePayload(body);
        }catch(IllegalArgumentException invalid){throw new BrokerProtocol.Refusal("GENERAL_NOTES_LITERAL_BOUND");}
        fixedAttemptId=ProfileIdentity.sha((binding.ownerTask+"|"+binding.attemptId).getBytes(StandardCharsets.UTF_8));
    }
    static GeneralAppNotesCreateRequest fromFields(Map<String,Object> fields)throws BrokerProtocol.Refusal {
        return new GeneralAppNotesCreateRequest(fields);
    }
    void authenticate(BrokerProtocol.Config config)throws BrokerProtocol.Refusal {
        binding.authenticate(config);requireTarget(config.profileTarget);
        need(targetUid==config.profileTarget.fullUid,"GENERAL_NOTES_UID_CHANGED");
    }
    public static void requireTarget(ProfileInstallation target)throws BrokerProtocol.Refusal {
        try{ProfileNotesTarget.requireTarget(target);}
        catch(IllegalArgumentException changed){throw new BrokerProtocol.Refusal("GENERAL_NOTES_PINNED_INSTALL_REQUIRED");}
    }
    void requireCurrent(ProfileInstallation target,String generation,int display,WindowOwnership actual,long now)throws BrokerProtocol.Refusal {
        requireTarget(target);need(target.fullUid==targetUid,"GENERAL_NOTES_UID_CHANGED");
        binding.requireCurrent(target,generation,display,actual,now);
    }
    public Map<String,Object> evidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>(binding.evidence());
        value.put("schema",SCHEMA);value.put("input_protocol_version",VERSION);value.put("operation",OP);
        value.put("fixed_attempt_id",fixedAttemptId);value.put("target_uid",targetUid);
        value.put("fixed_component",ProfileNotesTarget.PACKAGE+"/"+ProfileNotesTarget.CLASS);
        value.put("fixed_action","android.intent.action.SEND");value.put("fixed_type","text/plain");
        value.put("title_sha256",FixedIntentTarget.payloadSha256(title));
        value.put("body_sha256",FixedIntentTarget.payloadSha256(body));
        value.put("physical_input",false);value.put("replay_allowed",false);value.put("saved_note_verified",false);
        return java.util.Collections.unmodifiableMap(value);
    }
    private static void need(boolean ok,String error)throws BrokerProtocol.Refusal{if(!ok)throw new BrokerProtocol.Refusal(error);}
    private static String string(Map<String,Object> fields,String key)throws BrokerProtocol.Refusal{
        Object v=fields.get(key);need(v instanceof String,"GENERAL_NOTES_FIELD_TYPE");return(String)v;
    }
    private static long number(Map<String,Object> fields,String key)throws BrokerProtocol.Refusal{
        Object v=fields.get(key);need(v instanceof Long,"GENERAL_NOTES_FIELD_TYPE");return((Long)v).longValue();
    }
}
