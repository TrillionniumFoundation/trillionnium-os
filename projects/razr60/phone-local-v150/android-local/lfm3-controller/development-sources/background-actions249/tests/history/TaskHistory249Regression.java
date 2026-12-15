package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Saved phone facts plus explicitly synthetic mutations. No Android handle,
 * phone effect, model inference or business-completion claim is produced. */
public final class TaskHistory249Regression {
    static int cases,assertions;static final List<String> names=new ArrayList<>();
    interface Work{void run()throws Exception;}
    static void check(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void test(String name,Work w)throws Exception{cases++;names.add(name);try{w.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    static void reject(Work w)throws Exception{boolean rejected=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}check(rejected,"expected refusal");}
    static JSONObject copy(JSONObject value){return new JSONObject(value.toString());}
    static JSONObject read(Path p)throws Exception{return new JSONObject(new String(Files.readAllBytes(p),StandardCharsets.UTF_8));}
    static Object blank(Class<?> type)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),type);}
    static void set(Object x,String name,Object value)throws Exception{Field f=x.getClass().getDeclaredField(name);f.setAccessible(true);f.set(x,value);}
    static GeneralAppObservation.Node node(JSONObject json)throws Exception{
        GeneralAppObservation.Node n=(GeneralAppObservation.Node)blank(GeneralAppObservation.Node.class);
        for(String key:new String[]{"id","path","parent","text","description","hint","resource"})set(n,key,json.getString(key));
        set(n,"clazz",json.getString("class"));
        for(String key:new String[]{"visible","enabled","clickable","editable","password","scrollable","checkable"})set(n,key,json.getBoolean(key));
        set(n,"children",json.getInt("children"));set(n,"window",json.getInt("window"));
        Set<Integer> actions=new TreeSet<>();JSONArray a=json.getJSONArray("actions");for(int i=0;i<a.length();i++)actions.add(a.getInt(i));set(n,"actions",actions);return n;
    }
    static JSONObject findNode(JSONObject observation,String id){JSONArray rows=observation.getJSONArray("nodes");for(int i=0;i<rows.length();i++)if(id.equals(rows.getJSONObject(i).getString("id")))return rows.getJSONObject(i);throw new AssertionError(id);}
    static final class Original {
        final JSONObject terminal,owner,prompt;final Map<String,JSONObject> observations=new HashMap<>(),models=new HashMap<>();
        Original(Path root)throws Exception{
            terminal=read(root.resolve("original-011-RESULT.json"));owner=read(root.resolve("original-060-task-owner.json"));prompt=read(root.resolve("original-064-prompt.txt"));
            try(java.util.stream.Stream<Path> paths=Files.list(root)){for(Path p:(Iterable<Path>)paths::iterator){String name=p.getFileName().toString();
                if(name.matches("original-[0-9]+-observation-[0-9a-f]{32}\\.json")){JSONObject x=read(p);observations.put(x.getString("observation_id"),x);}
                if(name.matches("original-[0-9]+-model-[0-9a-f]{32}\\.json")){JSONObject x=read(p);models.put(x.getString("model_run_id"),x);}
            }}
        }
        JSONObject step(int i){return terminal.getJSONArray("steps").getJSONObject(i);}
        JSONObject observation(int i){return observations.get(step(i).getString("observation_id"));}
        ActionDecision action(int i)throws Exception{return ActionDecision.parse(models.get(step(i).getString("model_run_id")).getString("raw"),ActionDecision.GENERAL_APP_ACTION_SCHEMA);}
        GeneralAppActionHistory history(){return new GeneralAppActionHistory(owner.getString("task_id"),owner.getString("owner_sha256"));}
        void record(GeneralAppActionHistory h,int i)throws Exception{JSONObject s=step(i);h.record(s.getInt("step"),observation(i),action(i),s.getString("model_run_id"),s.getJSONObject("effect"));}
    }
    public static void main(String[] args)throws Exception{
        boolean baseline="baseline".equals(args[0]);Original x=new Original(Paths.get(args[1]));Path out=Paths.get(args[2]),product=Paths.get(args[3]);
        test("actual247_repeated_clear_has_nine_returned_effects",()->{
            check(x.terminal.getInt("model_rounds")==10&&x.terminal.getJSONArray("steps").length()==9,"actual rounds");
            for(int i=0;i<9;i++){JSONObject effect=x.step(i).getJSONObject("effect");check(effect.getBoolean("accepted")&&"n4".equals(effect.getString("node_id")),"actual clear");}
        });
        test("original_prompt_contains_no_generic_accepted_feedback",()->{
            JSONObject p=copy(x.prompt),last=read(Paths.get(args[1]).resolve("original-071-prompt.txt"));p.remove("observation_id");last.remove("observation_id");
            check(p.similar(last),"actual step3/10 same input except observation ID");check(!p.has("accepted_action_history"),"original omitted history");
        });
        JSONObject realGraph=x.observation(0),mul=findNode(realGraph,"n11"),eq=findNode(realGraph,"n23");
        test("actual248_generic_policy_confirms_chinese_arithmetic_labels",()->{
            for(JSONObject n:Arrays.asList(mul,eq))check(GeneralAppActionPolicy.classify(x.owner.getString("owner"),"com.motorola.cn.calculator","click",n.getString("description"),n.getString("hint"),n.getString("resource"),false)==GeneralAppActionPolicy.Verdict.CONFIRM,"baseline Chinese key");
        });
        if(!baseline){
            test("after_one_actual_accepted_clear_next_prompt_receives_fact",()->{
                GeneralAppActionHistory h=x.history();x.record(h,0);JSONObject p=copy(x.prompt);h.appendPrompt(p,10000);
                JSONObject hist=p.getJSONObject("accepted_action_history");check(hist.getInt("accepted_tools")==1,"one accepted fact");
                JSONObject row=hist.getJSONArray("recent").getJSONObject(0);
                check(row.getInt("step")==1&&"click".equals(row.getString("action"))&&"清除".equals(row.getString("historical_target_label")),"actual first clear feedback");
                check(row.getBoolean("tool_returned_accepted")&&!hist.getBoolean("accepted_tool_return_is_business_success"),"facts not business proof");
                check(!row.has("node_id")&&!hist.getBoolean("old_nodes_grant_current_actions"),"no stale node authority");
                p.remove("accepted_action_history");p.remove("continuation_rule");check(p.similar(x.prompt),"old current-page fields unchanged");
            });
            test("new_Run_starts_empty_and_does_not_inherit_old_actions",()->{GeneralAppActionHistory h=x.history();JSONObject p=copy(x.prompt);h.appendPrompt(p,10000);check(p.getJSONObject("accepted_action_history").getInt("accepted_tools")==0,"empty new history");});
            test("nine_actual_returns_are_bounded_and_recent_rows_truthful",()->{
                GeneralAppActionHistory h=x.history();for(int i=0;i<9;i++)x.record(h,i);JSONObject p=copy(x.prompt);h.appendPrompt(p,10000);JSONObject hist=p.getJSONObject("accepted_action_history");
                check(hist.getInt("accepted_tools")==9,"all accepted counted");JSONArray rows=hist.getJSONArray("recent");
                check(rows.length()>0&&rows.length()<=8&&hist.getInt("older_rows_omitted")==9-rows.length(),"bounded truthful omission");
                check(rows.getJSONObject(rows.length()-1).getInt("step")==9,"newest returned action retained");check(p.toString().getBytes(StandardCharsets.UTF_8).length<=10000,"original prompt bound");
            });
            test("future_or_unknown_or_failed_returns_cannot_advance_history",()->{
                JSONObject s=x.step(0),effect=s.getJSONObject("effect");ActionDecision action=x.action(0);
                for(String key:new String[]{"accepted","dispatch_attempted"}){
                    JSONObject bad=copy(effect).put(key,false);reject(()->x.history().record(1,x.observation(0),action,s.getString("model_run_id"),bad));
                }
                reject(()->x.history().record(1,x.observation(0),action,s.getString("model_run_id"),copy(effect).put("accepted",JSONObject.NULL)));
                reject(()->x.history().record(1,x.observation(0),action,s.getString("model_run_id"),copy(effect).put("error","unknown delivery")));
            });
            test("foreign_task_owner_generation_target_graph_request_rejected",()->{
                JSONObject s=x.step(0);ActionDecision action=x.action(0);
                for(String key:new String[]{"task_id","owner_sha256","generation","target_sha256","graph_sha256","model_run_id","observation_id"}){
                    JSONObject bad=copy(s.getJSONObject("effect")).put(key,"different");reject(()->x.history().record(1,x.observation(0),action,s.getString("model_run_id"),bad));
                }
            });
            test("duplicate_step_or_foreign_observation_is_not_imported",()->{
                GeneralAppActionHistory h=x.history();x.record(h,0);reject(()->x.record(h,0));
                JSONObject s=x.step(0);reject(()->x.history().record(1,copy(x.observation(0)).put("task_id","ffffffffffffffffffffffffffffffff"),x.action(0),s.getString("model_run_id"),s.getJSONObject("effect")));
            });
            test("accepted_history_does_not_follow_mutated_returned_JSON",()->{
                JSONObject s=x.step(0),effect=copy(s.getJSONObject("effect"));GeneralAppActionHistory h=x.history();h.record(1,x.observation(0),x.action(0),s.getString("model_run_id"),effect);effect.put("action","pay");
                JSONObject p=copy(x.prompt);h.appendPrompt(p,10000);check("click".equals(p.getJSONObject("accepted_action_history").getJSONArray("recent").getJSONObject(0).getString("action")),"immutable copied fact");
            });
            test("crowded_prompt_does_not_expand_original_bound",()->{
                GeneralAppActionHistory h=x.history();x.record(h,0);JSONObject p=new JSONObject().put("test_padding",String.join("",Collections.nCopies(9940,"x")));
                int before=p.toString().length();h.appendPrompt(p,10000);check(p.toString().length()==before&&!p.has("accepted_action_history"),"bounded projection omission");
            });
            ExplicitProfileTarget target=ExplicitProfileTarget.fromWire(x.owner.getString("target_wire"));
            test("exact_saved_motorola_install_and_two_current_nodes_pass",()->{for(JSONObject n:Arrays.asList(mul,eq))check(GeneralAppCalculatorKeys.allows(target,"click",node(n)),"exact actual arithmetic key");});
            test("same_label_wrong_install_version_uid_apk_signer_component_refused",()->{
                List<ProfileInstallation> bad=new ArrayList<>();
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,target.packageName,target.component,target.versionCode+1,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid+1,target.packageName,target.component,target.versionCode,target.apkHashes,target.signerSha256));
                Map<String,String> apks=new TreeMap<>(target.apkHashes);apks.put("base",String.join("",Collections.nCopies(64,"0")));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,target.packageName,target.component,target.versionCode,apks,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,target.packageName,target.component,target.versionCode,target.apkHashes,Collections.singleton(String.join("",Collections.nCopies(64,"0")))));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,target.packageName,target.packageName+"/Other",target.versionCode,target.apkHashes,target.signerSha256));
                for(ProfileInstallation t:bad)check(!GeneralAppCalculatorKeys.allows(t,"click",node(mul)),"exact installation only");
            });
            test("every_observed_chinese_key_shape_boundary_is_narrow",()->{
                for(JSONObject actual:Arrays.asList(mul,eq)){
                    for(String field:new String[]{"visible","enabled","clickable"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(actual).put(field,false))),field);
                    for(String field:new String[]{"editable","password","scrollable","checkable"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(actual).put(field,true))),field);
                    for(String field:new String[]{"text","hint","description","resource","class"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(actual).put(field,"unknown"))),field);
                    check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(actual).put("children",1))),"nonleaf");
                    check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(actual).put("actions",new JSONArray()))),"no click action");
                    check(!GeneralAppCalculatorKeys.allows(target,"type",node(actual)),"not type permission");
                }
            });
            test("generic_unknown_payment_and_confirm_policy_unchanged",()->{
                for(String label:new String[]{"乘","等于","付款","提交订单","同意","允许"})check(GeneralAppActionPolicy.classify("查看页面","com.other.app","click",label,"","",false)==GeneralAppActionPolicy.Verdict.CONFIRM,"generic policy remains conservative");
                check(!GeneralAppCalculatorKeys.allows(target,"click",node(findNode(realGraph,"n4"))),"existing clear behavior untouched");
            });
        }
        test("actual_production_classes_have_original_JAR_origin",()->{check(Paths.get(GeneralAppObservation.class.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(product),"production origin");});
        JSONObject result=new JSONObject().put("schema","hepta249.accepted-history-calculator-host-regression.v1").put("passed",true).put("baseline",baseline)
                .put("cases",cases).put("assertions",assertions).put("names",new JSONArray(names)).put("product",product.toString())
                .put("saved_actual247_inputs",true).put("negative_mutations_synthetic",true).put("node_objects_reconstructed_without_Android_handles",true)
                .put("phone_operations",0).put("model_executions",0).put("actual_model_quality_improved_verified",false).put("business_success_verified",false);
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
