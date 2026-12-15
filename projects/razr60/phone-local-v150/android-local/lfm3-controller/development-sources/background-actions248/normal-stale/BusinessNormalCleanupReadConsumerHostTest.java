package org.trillionnium.hepta.background;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** HOST ONLY: invoke the existing private pure JSON projection to verify its
 * vocabulary. Reflection does not create an owner, token, claim or authority. */
public final class BusinessNormalCleanupReadConsumerHostTest {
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
    static JSONObject diagnostic(JSONObject value){return phase(value).getJSONObject("read_diagnostics");}
    static JSONObject view(JSONObject value)throws Exception{
        Method method=PublicProfileBusinessAbsenceRecovery.Request.class.getDeclaredMethod("releasedCleanupFieldView",JSONObject.class);
        method.setAccessible(true);
        try{return (JSONObject)method.invoke(null,value);}
        catch(InvocationTargetException e){
            if(e.getCause() instanceof Exception)throw (Exception)e.getCause();
            throw new AssertionError(e.getCause());
        }
    }
    static void invalid(JSONObject original,String name,Mutation mutation)throws Exception{
        test(name,()->{JSONObject receipt=copy(original);mutation.change(receipt);String before=receipt.toString();
            reject(()->view(receipt));yes(before.equals(receipt.toString()),"rejection preserves original receipt bytes");
        });
    }
    public static void main(String[] args)throws Exception{
        final boolean candidate=args[0].equals("candidate");
        JSONObject original=new JSONObject(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8));
        yes(original.getBoolean("cleanup_known")&&phase(original).has("read_diagnostics"),"actual producer receipt");
        if(!candidate){
            test("actual247 business recovery rejects the new diagnostic vocabulary",()->{
                String before=original.toString();Exception e=reject(()->view(original));
                yes(e.getMessage()!=null,"named old strict field-set refusal");
                yes(before.equals(original.toString()),"old proof remains immutable");
            });
        }else{
            test("business recovery accepts bounded metadata and keeps original cleanup fields",()->{
                JSONObject expected=copy(original);expected.remove("normal_cleanup_phase");
                String before=original.toString();yes(expected.similar(view(original)),"exact common cleanup field view");
                yes(before.equals(original.toString()),"raw close and terminal evidence remains unchanged");
            });
            test("business recovery accepts original phase without optional metadata",()->{
                JSONObject receipt=copy(original);phase(receipt).remove("read_diagnostics");
                JSONObject expected=copy(receipt);expected.remove("normal_cleanup_phase");
                yes(expected.similar(view(receipt)),"old domain unchanged");
            });
            test("diagnostic does not mint independent absence or replace failed flags",()->{
                JSONObject receipt=copy(original);receipt.put("cleanup_known",false).put("identity_unknown",true)
                        .put("live_tasks_absent",false).put("recents_tasks_absent",false);
                JSONObject result=view(receipt);
                yes(!result.getBoolean("cleanup_known")&&result.getBoolean("identity_unknown")
                        &&!result.getBoolean("live_tasks_absent")&&!result.getBoolean("recents_tasks_absent"),
                        "full downstream history and double absence remain necessary");
            });
            invalid(original,"business metadata authority flags remain forbidden",p->diagnostic(p).put("diagnostics_grant_authority",true));
            invalid(original,"business metadata replacement count remains bounded",p->diagnostic(p).put("complete_read_replacement_count",2));
            invalid(original,"business metadata original deadline remains bound",p->diagnostic(p).getJSONObject("first_stale_read")
                    .put("fixed_total_deadline_elapsed_ms",1));
            invalid(original,"business original phase maximum age remains 1500",p->phase(p).put("maximum_census_to_effect_age_ms",5000));
            invalid(original,"business original phase admission remains false",p->phase(p).put("business_admission_restored",true));
            invalid(original,"business unknown original phase keys remain refused",p->phase(p).put("outside_authority",true));
        }
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks)
                .put("phone_operations",0).put("producer_receipt",args[1])
                .put("scope","Existing private pure JSON field view; no capability objects created by reflection.")
                .put("production_origin",PublicProfileBusinessAbsenceRecovery.class.getProtectionDomain().getCodeSource().getLocation().toString()).toString());
    }
}
