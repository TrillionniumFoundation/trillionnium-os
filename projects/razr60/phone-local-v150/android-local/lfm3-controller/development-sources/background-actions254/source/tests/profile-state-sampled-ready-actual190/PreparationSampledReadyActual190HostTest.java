package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Original TaskInfo values with explicitly synthetic HOST Binder/cookie objects.
 * No diagnostic is admitted to a live Android owner, input, or recovery path. */
public final class PreparationSampledReadyActual190HostTest {
    static final String TASK="c4d7b943e5b6470896c0236ceaf5c2c5";
    static final String SHA="6c45689cc3ad20d445c6dee7c5639dbfdd0e4e9f9b08c574bc0bf16095ad7a99";
    static int assertions;static final List<String> cases=new ArrayList<String>();
    interface Work{void run()throws Exception;}
    static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);}
    static String text(JSONObject o,String key)throws Exception{return o.isNull(key)?null:o.getString(key);}
    static List<Object> cookies(int count){
        if(count<0||count>8)throw new IllegalArgumentException("bounded HOST placeholders");
        List<Object> out=new ArrayList<Object>();for(int i=0;i<count;i++)out.add(new Object());return out;
    }
    static BackgroundOwnedSingleTask.Task row(JSONObject j,Object token,List<Object> cookies)throws Exception{
        return new BackgroundOwnedSingleTask.Task(j.getInt("task_id"),j.getInt("display_id"),j.getInt("user_id"),
            j.getInt("parent_task_id"),j.getInt("full_uid"),j.getInt("top_activity_info_uid"),j.getInt("activity_count"),
            token,cookies,text(j,"intent"),text(j,"base"),text(j,"top"),text(j,"real"),text(j,"orig"),
            j.getBoolean("running"),j.getBoolean("visible"));
    }
    static final class Actual {
        final ProfileTarget target;final JSONObject rb,ra,lb,la;
        final Object rt=new Object(),lt=new Object();final List<Object> rc,lc;
        Actual(JSONObject result)throws Exception{
            JSONObject bg=result.getJSONObject("background_session"),reply=bg.getJSONObject("last_broker_response");
            target=ProfileTarget.fromWire(bg.getString("profile_target_wire"));
            JSONObject m=reply.getJSONObject("profile_permission_first_read_mismatch");
            yes("before_activity_dump".equals(m.getString("phase"))&&m.getInt("root_count")==1&&m.getInt("leaf_count")==1,"incomplete original pair");
            yes(!m.getBoolean("serialized_evidence_is_authority")&&!m.getBoolean("allows_input_or_model_resumption"),"diagnostic claims authority");
            for(String side:new String[]{"root","leaf"}){
                JSONObject pair=m.getJSONObject(side),fields=pair.getJSONObject("equal_fields");
                yes(pair.getBoolean("complete_identity_equal")&&!pair.getBoolean("complete_taskinfo_equal"),"original identity/presentation shape differs");
                for(String key:new String[]{"task_id","display_id","user_id","parent_task_id","full_uid","actual_binder","actual_cookies","intent","base","real","orig","running","visible"})
                    yes(fields.getBoolean(key),"reported capability differs: "+key);
                for(String key:new String[]{"top_activity_info_uid","activity_count","top"})yes(!fields.getBoolean(key),"changed presentation erased: "+key);
            }
            JSONObject r=m.getJSONObject("root"),l=m.getJSONObject("leaf");rb=r.getJSONObject("before");ra=r.getJSONObject("after");lb=l.getJSONObject("before");la=l.getJSONObject("after");
            rc=cookies(rb.getInt("cookie_count"));lc=cookies(lb.getInt("cookie_count"));
            yes(rc.size()==2&&lc.size()==1&&ra.getInt("cookie_count")==2&&la.getInt("cookie_count")==1,"cookie-count shape differs");
        }
        BackgroundOwnedSingleTask.Task after(boolean root)throws Exception{return row(root?ra:la,root?rt:lt,root?rc:lc);}
        ProfilePermissionTransient.ReadChanged marker(BackgroundOwnedSingleTask.Task afterRoot,BackgroundOwnedSingleTask.Task afterLeaf)throws Exception{
            try{ProfilePermissionTransient.requireSameRead(target,row(rb,rt,rc),row(lb,lt,lc),afterRoot,afterLeaf);throw new AssertionError("changed pair returned a proof");}
            catch(ProfilePermissionTransient.ReadChanged changed){return changed.readyConfirmationExit(target);}
        }
    }
    static boolean gate(boolean candidate,String op,boolean publicScope,String before,String after,boolean preparing,
            boolean permissionRequested,boolean dispatched,boolean requestDispatched,boolean effect){
        if(candidate)return BackgroundDisplayBroker.initializationPhysicalResampleAllowed(op,publicScope,before,after,preparing,permissionRequested,dispatched,requestDispatched,effect);
        return publicScope&&BackgroundDisplayBroker.initializationHistoryResampleAllowed(op,before,preparing,permissionRequested,dispatched,requestDispatched,effect);
    }
    static boolean gate(boolean candidate,String before,String after){return gate(candidate,"prepare_state",true,before,after,true,false,false,false,false);}
    static void rejects(Work work)throws Exception{
        try{work.run();throw new AssertionError("foreign or incomplete pair accepted");}
        catch(ProfileTaskPolicy.Refusal expected){assertions++;}
    }
    static BackgroundOwnedSingleTask.Task altered(Actual a,boolean root,String field)throws Exception{
        JSONObject j=new JSONObject((root?a.ra:a.la).toString());Object token=root?a.rt:a.lt;List<Object> cs=root?a.rc:a.lc;
        if("binder".equals(field))token=new Object();
        else if("cookies".equals(field))cs=cookies(cs.size());
        else if("no_cookies".equals(field))cs=new ArrayList<Object>();
        else if("unknown_top".equals(field))j.put("top",JSONObject.NULL);
        else if("not_running".equals(field))j.put("running",false);
        else if("not_visible".equals(field))j.put("visible",false);
        else if(field.startsWith("count_"))j.put("activity_count",Integer.parseInt(field.substring(6)));
        else if("task_id".equals(field)||"display_id".equals(field)||"user_id".equals(field)||"parent_task_id".equals(field)||"full_uid".equals(field)||"top_activity_info_uid".equals(field))j.put(field,j.getInt(field)+1);
        else j.put(field,"example.foreign/.Main");
        return row(j,token,cs);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4||!("baseline".equals(args[0])||"candidate".equals(args[0])))throw new IllegalArgumentException("mode original-result output-json production-jar");
        final boolean candidate="candidate".equals(args[0]);Path original=Paths.get(args[1]),output=Paths.get(args[2]),jar=Paths.get(args[3]);
        byte[] bytes=Files.readAllBytes(original);yes(bytes.length==105649&&SHA.equals(ProfileIdentity.sha(bytes)),"original190 bytes differ");
        yes(Paths.get(BackgroundDisplayBroker.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar.toRealPath()),"production broker loaded from another classpath");
        final JSONObject result=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        test("old190 stays blocked before any model or calendar action",()->{
            yes(TASK.equals(result.getString("task_id"))&&"blocked".equals(result.getString("status"))&&result.getInt("steps")==0,"wrong original failure");
            yes(!result.getJSONObject("model_session").getBoolean("process_started"),"model already started");
            yes(!result.getBoolean("cleanup_known")&&!result.getBoolean("completion_verified")&&!result.getBoolean("goal_independently_verified"),"historical UNKNOWN became success");
            yes(result.isNull("last_action_execution")&&result.isNull("final_observation_id"),"unexpected business input/publication");
        });
        final Actual a=new Actual(result);
        test("new compiled helper has matching diagnostic method identity",()->{
            Class<?> audit=Class.forName("org.trillionnium.hepta.background.BackgroundDisplayBroker$PublicPolicyFailureAudit");
            java.lang.reflect.Method m=audit.getDeclaredMethod("compiledSourceMethod",String.class,String.class);m.setAccessible(true);
            yes(Boolean.valueOf(candidate).equals(m.invoke(null,BackgroundDisplayBroker.class.getName(),"initializationPhysicalResampleAllowed")),"diagnostic method membership differs");
            yes(Boolean.FALSE.equals(m.invoke(null,BackgroundDisplayBroker.class.getName(),"unknownPreparationAuthority")),"unknown method admitted to diagnostics");
        });
        test("original physical failure has exact scope and completed ready sample",()->{
            JSONObject bg=result.getJSONObject("background_session"),reply=bg.getJSONObject("last_broker_response"),f=reply.getJSONObject("operation_failure_diagnostics").getJSONObject("first_failure");
            yes(bg.getInt("display_id")==327&&a.target.profile.userId==10&&a.target.fullUid==1010367,"scope differs");
            yes("PREPARE_STATE_PHYSICAL_FENCE".equals(f.getString("phase"))&&"prepare_state".equals(f.getString("operation")),"wrong request phase");
            yes("org.trillionnium.hepta.background.ProfilePermissionTransient$ReadChanged".equals(f.getString("exception_class")),"not typed change");
            yes("APP_READY".equals(reply.getString("profile_permission_preparation_state")),"actual preliminary sample not ready");
            yes(reply.getJSONObject("profile_permission_first_read_mismatch").getLong("observed_elapsed_ms")==2285944483L&&f.getLong("observed_elapsed_ms")==2285944487L,"original clocks differ");
        });
        test("actual values produce a pinned read signal without permission proof",()->{
            BackgroundOwnedSingleTask.Task ra=a.after(true),la=a.after(false);ProfilePermissionTransient.ReadChanged c=a.marker(ra,la);
            yes(c.root==ra&&c.leaf==la,"actual replacement objects not retained");c.requireRoot(ra);c.requireLeaf(la);assertions+=2;
            yes(!ProfilePermissionTransient.Proof.class.isInstance(c),"signal became proof");
        });
        for(final String before:new String[]{"PERMISSION_PENDING","WAITING"})test("derived "+before+" then actual APP_READY",()->{
            yes(!BackgroundDisplayBroker.initializationHistoryResampleAllowed("prepare_state",before,true,false,false,false,false),"preliminary history gate changed");
            yes(gate(candidate,before,"APP_READY")==candidate,"newly sampled ready state not used");
        });
        for(final String after:new String[]{"APP_READY","PERMISSION_PENDING","WAITING"})test("prior APP_READY retains sampled "+after,()->yes(gate(candidate,"APP_READY",after),"existing admitted scope regressed"));
        for(final String before:new String[]{"PERMISSION_PENDING","WAITING",null,"UNKNOWN"})for(final String after:new String[]{"PERMISSION_PENDING","WAITING",null,"UNKNOWN"})
            test("no proven ready state "+before+" to "+after,()->yes(!gate(candidate,before,after),"unknown readiness became admission"));
        for(final String op:new String[]{"prepare","prepare_done","permission_window","window","touch","close","cleanup",null})
            test("other operation "+op+" stays outside admission",()->yes(!gate(candidate,op,true,"APP_READY","APP_READY",true,false,false,false,false),"operation crossed scope"));
        test("nonpublic scope cannot use physical retry",()->yes(!gate(candidate,"prepare_state",false,"APP_READY","APP_READY",true,false,false,false,false),"nonpublic scope admitted"));
        for(final int guard:new int[]{0,1,2,3,4})test("original preparation guard "+guard,()->
            yes(!gate(candidate,"prepare_state",true,"APP_READY","APP_READY",guard!=0,guard==1,guard==2,guard==3,guard==4),"original guard bypassed"));
        for(final boolean root:new boolean[]{true,false})for(final String field:new String[]{"task_id","display_id","user_id","parent_task_id","full_uid","top_activity_info_uid","binder","cookies","no_cookies","intent","base","real","orig","top","unknown_top","count_0","count_2","count_3","not_running","not_visible"})
            test((root?"root":"leaf")+" changed "+field,()->rejects(()->a.marker(root?altered(a,true,field):a.after(true),root?a.after(false):altered(a,false,field))));
        test("missing complete root rejected",()->rejects(()->a.marker(null,a.after(false))));
        test("missing complete leaf rejected",()->rejects(()->a.marker(a.after(true),null)));
        yes(SHA.equals(ProfileIdentity.sha(Files.readAllBytes(original))),"old failure modified");
        JSONObject out=new JSONObject().put("schema","hepta.preparation-sampled-ready-actual190-host.v1").put("passed",true).put("mode",args[0])
            .put("cases",cases.size()).put("assertions",assertions).put("case_names",new JSONArray(cases)).put("original_result_sha256",SHA)
            .put("actual_previous_preparation_state_recorded",false).put("pre_sample_states_in_cases_are_explicit_scenarios",true)
            .put("actual_taskinfo_values_replayed",true).put("binder_cookie_objects_are_synthetic_host_placeholders",true)
            .put("cross_role_cookie_identity_inferred",false).put("historical_unknown_unchanged",true)
            .put("live_android_authority_created",false).put("phone_operations",0).put("business_success_claimed",false);
        Files.write(output,(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
