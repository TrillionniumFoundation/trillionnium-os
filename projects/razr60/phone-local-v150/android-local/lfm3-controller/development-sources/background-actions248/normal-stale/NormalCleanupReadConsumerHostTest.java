package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Exercises the actual app-side receipt field view with producer output.
 * Metadata never serves as cleanup, task or display authority. */
public final class NormalCleanupReadConsumerHostTest {
    static int checks;
    static final List<String> cases=new ArrayList<String>();
    interface Work{void run()throws Exception;}
    interface Mutation{void change(JSONObject receipt)throws Exception;}
    static void yes(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static Exception reject(Work work)throws Exception{
        try{work.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");
    }
    static void test(String name,Work work)throws Exception{work.run();cases.add(name);System.out.println("PASS "+name);}
    static JSONObject copy(JSONObject value){return new JSONObject(value.toString());}
    static JSONObject phase(JSONObject value){return value.getJSONObject("normal_cleanup_phase");}
    static JSONObject diag(JSONObject value){return phase(value).getJSONObject("read_diagnostics");}
    static JSONObject first(JSONObject value){return diag(value).getJSONObject("first_stale_read");}
    static void invalid(JSONObject original,String name,Mutation mutation)throws Exception{
        test(name,()->{JSONObject receipt=copy(original);mutation.change(receipt);String before=receipt.toString();
            reject(()->BackgroundSession.profileCleanupFieldView(receipt,true));
            yes(before.equals(receipt.toString()),"rejection cannot rewrite incoming receipt");
        });
    }
    public static void main(String[] args)throws Exception{
        boolean candidate=args[0].equals("candidate");
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8));
        yes(original.getBoolean("cleanup_known")&&phase(original).has("read_diagnostics"),
                "actual candidate producer has strict cleanup plus optional diagnostics");
        if(!candidate){
            test("old247 strict field view rejects the new optional diagnostic",()->{
                String before=original.toString();
                Exception e=reject(()->BackgroundSession.profileCleanupFieldView(original,true));
                yes("profile evidence fields differ".equals(e.getMessage()),"exact old field-set rejection");
                yes(before.equals(original.toString()),"old consumer does not mutate proof");
            });
        }else{
            test("new consumer strips bounded metadata and preserves all authority fields",()->{
                String before=original.toString();
                JSONObject expected=copy(original);expected.remove("normal_cleanup_phase");
                JSONObject view=BackgroundSession.profileCleanupFieldView(original,true);
                yes(expected.similar(view),"every original cleanup field is unchanged");
                yes(before.equals(original.toString()),"producer's diagnostic evidence remains original");
            });
            test("old phase without diagnostic retains the same field view",()->{
                JSONObject receipt=copy(original);phase(receipt).remove("read_diagnostics");
                JSONObject expected=copy(receipt);expected.remove("normal_cleanup_phase");
                yes(expected.similar(BackgroundSession.profileCleanupFieldView(receipt,true)),"legacy phase unchanged");
            });
            test("diagnostic cannot convert unknown cleanup into a positive fact",()->{
                JSONObject receipt=copy(original);receipt.put("cleanup_known",false).put("live_tasks_absent",false)
                        .put("recents_tasks_absent",false).put("identity_unknown",true);
                JSONObject view=BackgroundSession.profileCleanupFieldView(receipt,true);
                yes(!view.getBoolean("cleanup_known")&&!view.getBoolean("live_tasks_absent")
                        &&!view.getBoolean("recents_tasks_absent")&&view.getBoolean("identity_unknown"),
                        "downstream full proof still sees original failed cleanup flags");
            });
            test("private scope never accepts the public diagnostic phase",()->{
                reject(()->BackgroundSession.profileCleanupFieldView(copy(original),false));
            });
            invalid(original,"unknown diagnostic schema refused",p->diag(p).put("schema","unknown"));
            invalid(original,"metadata claims of authority refused",p->diag(p).put("diagnostics_grant_authority",true));
            invalid(original,"discarded sample cannot be reported accepted",p->diag(p).put("discarded_sample_accepted",true));
            invalid(original,"second replacement count refused",p->diag(p).put("complete_read_replacement_count",2));
            invalid(original,"unbounded maximum replacements refused",p->diag(p).put("maximum_complete_read_replacements",2));
            invalid(original,"replacement without discarded read refused",p->diag(p).put("first_stale_read",JSONObject.NULL));
            invalid(original,"different original total deadline refused",p->first(p).put("fixed_total_deadline_elapsed_ms",1));
            invalid(original,"unknown source stage refused",p->first(p).put("stage","UNBOUNDED_RETRY"));
            invalid(original,"mismatched sample age refused",p->first(p).put("sample_age_ms",1));
            invalid(original,"nonboolean effect diagnostic refused",p->first(p).put("root_delete_attempted","false"));
            invalid(original,"excessive completed read list refused",p->{
                JSONArray rows=first(p).getJSONArray("completed_reads");
                JSONObject row=copy(rows.getJSONObject(0));while(rows.length()<=12)rows.put(copy(row));
            });
            invalid(original,"excessive source list refused",p->{
                JSONArray rows=first(p).getJSONArray("source_locations");
                JSONObject row=copy(rows.getJSONObject(0));while(rows.length()<=8)rows.put(copy(row));
            });
            invalid(original,"unexpected source class refused",p->first(p).getJSONArray("source_locations")
                    .getJSONObject(0).put("class","com.example.UserData"));
            invalid(original,"unknown phase fields still refused",p->phase(p).put("unreviewed_permission",true));
            invalid(original,"unknown nested diagnostic fields refused",p->first(p).put("new_authority",true));
            invalid(original,"original phase guard remains strict",p->phase(p).put("maximum_census_to_effect_age_ms",5000));
        }
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks)
                .put("phone_operations",0).put("producer_receipt",args[1])
                .put("scope","Pure app-side diagnostic field view; original full task/history/absence authorization remains downstream.")
                .put("production_origin",BackgroundSession.class.getProtectionDomain().getCodeSource().getLocation().toString()).toString());
    }
}
