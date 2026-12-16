package org.trillionnium.hepta.background;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;

/** HOST-authored v2 journal/proof vectors. Full raw Recents comes from the
 * existing synthetic history fixture; no device observation is claimed. */
public final class ExplicitRecoveryContractHostTest {
    private static int cases,assertions;
    private static final String GEN="12345678-1234-1234-1234-123456789abc",REQUEST="22345678-1234-1234-1234-123456789abc";
    private interface Work{void run()throws Exception;}
    private static String hash(char c){char[] b=new char[64];Arrays.fill(b,c);return new String(b);}
    private static void yes(boolean value){assertions++;if(!value)throw new AssertionError();}
    private static void reject(Work work)throws Exception{cases++;try{work.run();throw new AssertionError("unknown recovery accepted");}
        catch(java.io.IOException|IllegalArgumentException expected){assertions++;}}
    private static final ExplicitProfileTarget TARGET=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010170,
            "com.zui.filemanager","com.zui.filemanager/fixture.ReadOnlyHome",77090227L,Collections.singletonMap("base",hash('1')),Collections.singleton(hash('2')));
    private static final ExplicitProfileChoice CHOICE=new ExplicitProfileChoice(TARGET.profile,TARGET.fullUid,TARGET.packageName,TARGET.component,TARGET.versionCode,"Fixture files");
    private static JSONObject journal()throws Exception{
        PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope(hash('a').substring(0,32),ExplicitReadOnlyContract.ownerSha(CHOICE),GEN,10481,TARGET,1000,91000,7);
        return new JSONObject().put("schema",ExplicitReadOnlyContract.SCHEMA).put("capability","readonly_home.v1").put("task_id",scope.taskId).put("generation",GEN)
                .put("owner_uid",10481).put("boot_count",7).put("created_elapsed_ms",1000).put("expires_elapsed_ms",91000)
                .put("choice_wire",CHOICE.wire()).put("target_wire",TARGET.wire()).put("target_sha256",TARGET.sha256)
                .put("scope_wire",scope.wire()).put("scope_sha256",scope.sha256).put("state","CLEANUP_UNKNOWN")
                .put("spawn_attempted",true).put("launch_attempted",true).put("display_id",500).put("last_response",JSONObject.NULL).put("retained_nonce_sha256",hash('3'));
    }
    private static ExplicitReadOnlyContract.Lease lease(JSONObject j)throws Exception{return new ExplicitReadOnlyContract.Lease(j.toString().getBytes(StandardCharsets.UTF_8),10481);}
    private static JSONObject sample(long clock,String raw)throws Exception{
        JSONObject processes=new JSONObject().put("complete",true).put("old_creator_absent",true).put("started_elapsed_ms",clock)
                .put("finished_elapsed_ms",clock+1).put("self_pid",123).put("self_start_ticks",999L).put("process_count",1000).put("inspected_count",80).put("inventory_sha256",hash('4'));
        JSONObject live=new JSONObject().put("complete",true).put("root_count",1).put("leaf_count",0).put("snapshot_sha256",hash('5'))
                .put("target_user_id",10).put("target_task_ids",new JSONArray()).put("all_task_ids",new JSONArray().put(100)).put("recorded_display_empty",true);
        JSONObject displays=new JSONObject().put("complete",true).put("include_disabled",true).put("count",2).put("exact_name_absent",true)
                .put("recorded_id_absent",true).put("snapshot_sha256",hash('6'));
        return new JSONObject().put("started_elapsed_ms",clock).put("finished_elapsed_ms",clock+10).put("processes",processes)
                .put("displays",displays).put("physical",new JSONObject().put("0",hash('7')).put("1",hash('8'))).put("live",live)
                .put("recents",new JSONObject(PublicProfileRecentHistory.absence(raw,TARGET).evidence()));
    }
    private static JSONObject proof(ExplicitReadOnlyContract.Lease lease,String raw)throws Exception{
        JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1").put("package","org.trillionnium.hepta.local")
                .put("user_id",0).put("uid",10481).put("source_path","/data/app/fixture/base.apk").put("source_bytes",53970266)
                .put("source_sha256",hash('9')).put("version_code",204).put("signer_sha256",new JSONArray().put(hash('a')));
        return new JSONObject().put("schema",ExplicitReadOnlyContract.RECOVERY_SCHEMA).put("request_id",REQUEST).put("task_id",lease.task).put("generation",GEN)
                .put("owner_uid",10481).put("journal_sha256",lease.journalSha256).put("target_sha256",TARGET.sha256).put("scope_sha256",lease.scope.sha256)
                .put("current_boot_count",7).put("request_started_elapsed_ms",94001).put("finished_elapsed_ms",96100).put("deadline_elapsed_ms",106001)
                .put("before",sample(95000,raw)).put("after",sample(96000,raw)).put("current_controller",controller)
                .put("current_absence_verified",true).put("physical_device_identity_unchanged",true).put("historical_cleanup_rewritten",false)
                .put("automatic_resume",false).put("grants_action_authority",false).put("cleanup_known",true);
    }
    private static void validate(JSONObject proof,ExplicitReadOnlyContract.Lease lease)throws Exception{
        ExplicitReadOnlyContract.requireRecovery(proof,lease,REQUEST,7,94001,96150);
    }
    public static void main(String[] args)throws Exception{
        cases++;ExplicitReadOnlyContract.Lease lease=lease(journal());yes(lease.target.same(TARGET));yes(lease.journalSha256.equals(ExplicitReadOnlyContract.sha(lease.bytes())));
        lease.requireExpired(7,93001);assertions++;reject(()->lease.requireExpired(7,93000));reject(()->lease.requireExpired(6,100000));
        cases++;lease.requireExpired(8,10);assertions++;
        reject(()->lease(journal().put("schema","hepta.background-session.v1")));reject(()->lease(journal().put("schema","hepta.explicit-readonly-session.v3")));
        reject(()->lease(journal().put("owner_uid",10482)));reject(()->lease(journal().put("display_id",0)));reject(()->lease(journal().put("display_id",1)));
        reject(()->lease(journal().put("spawn_attempted",false)));reject(()->lease(journal().put("target_sha256",hash('b'))));
        reject(()->lease(journal().put("created_elapsed_ms",1001)));reject(()->lease(journal().put("grants_input",true)));
        ProfileTarget old=new ProfileTarget(TARGET.profile,1010367,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/fixture.Launcher",1,TARGET.apkHashes,TARGET.signerSha256);
        reject(()->lease(journal().put("target_wire",old.wire())));
        Method rawMethod=ProfileSystemHomeHistoryHostTest.class.getDeclaredMethod("raw",String.class,boolean.class);rawMethod.setAccessible(true);
        String raw=(String)rawMethod.invoke(null,"",false);
        cases++;validate(proof(lease,raw),lease);assertions++;
        reject(()->validate(proof(lease,raw).put("schema","hepta.public-profile-business-recovery.v1"),lease));
        reject(()->validate(proof(lease,raw).put("journal_sha256",hash('b')),lease));
        reject(()->validate(proof(lease,raw).put("request_id",GEN),lease));
        reject(()->validate(proof(lease,raw).put("finished_elapsed_ms",106001),lease));
        reject(()->validate(proof(lease,raw).put("grants_action_authority",true),lease));
        reject(()->validate(proof(lease,raw).put("historical_cleanup_rewritten",true),lease));
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("processes").put("old_creator_absent",false);validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("after").getJSONObject("processes").put("self_start_ticks",1000);validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("live").remove("all_task_ids");validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("live").put("recorded_display_empty",false);validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("displays").put("include_disabled",false);validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("after").getJSONObject("physical").put("0",hash('a'));validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("recents").put("raw_text",raw+"unparsed\n");validate(p,lease);});
        reject(()->{JSONObject p=proof(lease,raw);p.getJSONObject("before").getJSONObject("recents").put("target_absent",false);validate(p,lease);});
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions).put("fixture_origin","HOST-authored; existing complete synthetic Recents")
                .put("android_io_executed",false).put("phone_operations",0));
    }
}
