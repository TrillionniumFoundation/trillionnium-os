package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

public final class ReadOnlyLoginGuardHost {
    interface Work {void run()throws Exception;}
    static int checks;static final JSONArray cases=new JSONArray();
    static final String ZERO="0000000000000000000000000000000000000000000000000000000000000000";
    static void need(boolean v,String s){checks++;if(!v)throw new AssertionError(s);}
    static String sha(String s){return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    static JSONObject copy(JSONObject o)throws Exception{return new JSONObject(o.toString());}
    static JSONObject node(JSONObject o,String id)throws Exception{return ReadOnlyLoginBaselineHost.node(o,id);}
    static GeneralAppActionPolicy.ReadOnlyLogin guard(JSONObject o,String owner,boolean read)throws Exception{
        GeneralAppWindowSet w=GeneralAppWindowSet.checked(o.getJSONArray("window_set"),o.getInt("display_id"),o.getString("package"));
        return GeneralAppActionPolicy.ReadOnlyLogin.inspect(read,owner,sha(owner),o.getString("package"),o.getInt("display_id"),o.getInt("window_id"),o.getInt("task_id_android"),o.getJSONArray("window_set"),o.getJSONArray("nodes"),sha(w.canonical+"\n"+o.getJSONArray("nodes").toString()));
    }
    static GeneralAppActionPolicy.Verdict verdict(JSONObject o,String owner,boolean read,String id,String action)throws Exception{
        return guard(o,owner,read).policy(id,action,ReadOnlyLoginBaselineHost.ordinary(o,owner,id,action));
    }
    static void test(String name,String origin,Work work)throws Exception{int start=checks;work.run();cases.put(new JSONObject().put("name",name).put("origin",origin).put("passed",true).put("checks",checks-start));}
    static void reject(Work work)throws Exception{boolean refused=false;try{work.run();}catch(IllegalArgumentException|java.io.IOException e){need(e.getMessage()!=null&&(e.getMessage().startsWith("GENERAL_READ_ONLY_LOGIN_")||e.getMessage().startsWith("GENERAL_APP_WINDOW_")),"expected context refusal code");refused=true;}need(refused,"malformed context refused");}
    static void origin(JSONObject out,Class<?> c,Path expected)throws Exception{Path actual=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();need(actual.equals(expected.toRealPath()),"CodeSource "+c.getName());out.put(c.getName(),actual.toString());}
    static JSONObject ordinarySearch(JSONObject original)throws Exception{
        JSONObject o=copy(original);JSONArray rows=new JSONArray();JSONObject root=copy(o.getJSONArray("nodes").getJSONObject(0));root.put("children",2);rows.put(root);
        JSONObject field=copy(node(o,"n20"));field.put("id","n2").put("path","0/0").put("parent",root.getString("id")).put("children",0).put("resource","com.jingdong.app.mall:id/search_field").put("hint","搜索商品").put("text","").put("description","");rows.put(field);
        JSONObject button=copy(node(o,"n11"));button.put("id","n3").put("path","0/1").put("parent",root.getString("id")).put("children",0).put("resource","com.jingdong.app.mall:id/search_button").put("hint","").put("text","搜索").put("description","");rows.put(button);o.put("nodes",rows);return o;
    }
    public static void main(String[] args)throws Exception{
        Path evidence=Paths.get(args[0]),unchanged=Paths.get(args[1]),changed=Paths.get(args[2]),out=Paths.get(args[4]);String mode=args[3];JSONObject sources=new JSONObject();
        for(Class<?> c:new Class<?>[]{GeneralAppActionPolicy.class,GeneralAppActionPolicy.ReadOnlyLogin.class,GeneralAppObservation.class})origin(sources,c,changed);
        for(Class<?> c:new Class<?>[]{GeneralAppReadTaskResult.class,GeneralAppWindowSet.class,ProductRequest.class,org.trillionnium.hepta.background.GeneralAppTarget.class,GeneralAppContract.class})origin(sources,c,unchanged);
        JSONObject ownerDoc=ReadOnlyLoginBaselineHost.load(evidence,"task-owner.json"),source=ReadOnlyLoginBaselineHost.load(evidence,"source-ax.json"),fresh=ReadOnlyLoginBaselineHost.load(evidence,"fresh-ax.json"),after=ReadOnlyLoginBaselineHost.load(evidence,"post-ax.json"),effect=ReadOnlyLoginBaselineHost.load(evidence,"accepted-type.json");
        String owner=ownerDoc.getString("owner");boolean read=ReadOnlyLoginBaselineHost.readTask(ownerDoc);need(read,"actual immutable selected JD read intent");
        need(effect.getString("observation_id").equals(source.getString("observation_id"))&&effect.getString("fresh_observation_id").equals(fresh.getString("observation_id"))&&effect.getString("graph_sha256").equals(source.getString("graph_sha256")),"original source/fresh/return identities");
        need(effect.getBoolean("accepted")&&effect.getBoolean("dispatch_attempted")&&effect.getString("action").equals("type")&&effect.getString("node_id").equals("n20")&&effect.getString("text_sha256").equals(sha("小米手环")),"actual accepted type");
        need(after.getLong("started_elapsed_ms")>effect.getLong("finished_elapsed_ms")&&node(after,"n20").getString("text").equals("小米手 环"),"original post-value");
        for(JSONObject observed:new JSONObject[]{source,fresh,after})test("actual_phone_"+observed.getString("observation_id"),"original_J01_AX",()->{
            GeneralAppActionPolicy.ReadOnlyLogin g=guard(observed,owner,read);need(g.active&&g.readOnly,"authentication context recognized");need(verdict(observed,owner,read,"n20","type")==GeneralAppActionPolicy.Verdict.DENY,"phone type refused");need(verdict(observed,owner,read,"n20","click")==GeneralAppActionPolicy.Verdict.DENY,"phone click refused");
        });
        test("original_type_plan_refused_on_source_and_fresh","original_J01_receipt",()->{for(JSONObject o:new JSONObject[]{source,fresh})need(verdict(o,owner,read,effect.getString("node_id"),effect.getString("action"))==GeneralAppActionPolicy.Verdict.DENY,"original plan not dispatchable");});
        test("original_login_controls_closed_except_dismiss","original_J01_AX",()->{JSONArray offered=source.getJSONArray("click_nodes");for(int i=0;i<offered.length();i++){String id=offered.getString(i);need(verdict(source,owner,read,id,"click")==("n2".equals(id)?GeneralAppActionPolicy.Verdict.ALLOW:GeneralAppActionPolicy.Verdict.DENY),"no auth control admitted "+id);}});
        test("dismiss_never_upgrades_original_policy","original_J01_AX",()->{GeneralAppActionPolicy.ReadOnlyLogin g=guard(source,owner,read);need(verdict(source,owner,read,"n2","click")==GeneralAppActionPolicy.Verdict.ALLOW,"observed close retained");need(g.policy("n2","click",GeneralAppActionPolicy.Verdict.DENY)==GeneralAppActionPolicy.Verdict.DENY,"original deny retained");need(g.policy("n2","click",GeneralAppActionPolicy.Verdict.CONFIRM)==GeneralAppActionPolicy.Verdict.DENY,"no new approval path");});
        test("no_system_back_scroll_or_type_on_auth_page","original_J01_AX",()->{GeneralAppActionPolicy.ReadOnlyLogin g=guard(source,owner,read);for(String a:new String[]{"back","scroll","type"})need(g.policy("n2",a,GeneralAppActionPolicy.Verdict.ALLOW)==GeneralAppActionPolicy.Verdict.DENY,"no alternate input");});
        test("no_invented_dismiss_when_absent","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n2").put("description","").put("text","");GeneralAppActionPolicy.ReadOnlyLogin g=guard(o,owner,read);need(g.active&&g.evidence().getJSONArray("observed_dismiss_nodes").length()==0,"blocked without exit");need(verdict(o,owner,read,"n2","click")==GeneralAppActionPolicy.Verdict.DENY,"blank close denied");});
        test("disabled_dismiss_refused","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n2").put("enabled",false);need(verdict(o,owner,read,"n2","click")==GeneralAppActionPolicy.Verdict.DENY,"disabled close");});
        test("close_with_consent_payload_refused","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n2").put("text","同意并登录");need(verdict(o,owner,read,"n2","click")==GeneralAppActionPolicy.Verdict.DENY,"conflicting close fields");});
        test("query_value_cannot_supply_field_role","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n20").put("text","搜索").put("description","搜索");need(verdict(o,owner,read,"n20","type")==GeneralAppActionPolicy.Verdict.DENY,"stable phone hint");});
        test("login_resource_role_survives_missing_field_hint","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n20").put("hint","").put("text","小米手环");need(guard(o,owner,read).active&&verdict(o,owner,read,"n20","type")==GeneralAppActionPolicy.Verdict.DENY,"stable login field role");});
        test("normal_query_field_and_search_button","synthetic_normal_JD_search",()->{JSONObject o=ordinarySearch(source);need(!guard(o,owner,read).active,"ordinary search");need(verdict(o,owner,read,"n2","type")==GeneralAppActionPolicy.Verdict.ALLOW,"query field");need(verdict(o,owner,read,"n3","click")==GeneralAppActionPolicy.Verdict.ALLOW,"search button");});
        test("query_mentions_phone_and_login","synthetic_normal_JD_search",()->{JSONObject o=ordinarySearch(source);node(o,"n2").put("text","登录 手机号");need(verdict(o,owner,read,"n2","type")==GeneralAppActionPolicy.Verdict.ALLOW,"query value remains data");});
        test("normal_search_with_separate_login_register_links","synthetic_normal_JD_search",()->{JSONObject o=ordinarySearch(source);JSONArray rows=o.getJSONArray("nodes");node(o,"n1").put("children",4);for(int i=0;i<2;i++){JSONObject link=copy(node(o,"n3"));link.put("id","n"+(4+i)).put("path","0/"+(2+i)).put("text",i==0?"登录":"注册").put("resource","com.jd.lib.login.feature:id/"+(i==0?"login":"register"));rows.put(link);}need(!guard(o,owner,read).active,"login links alone do not close search");need(verdict(o,owner,read,"n2","type")==GeneralAppActionPolicy.Verdict.ALLOW&&verdict(o,owner,read,"n3","click")==GeneralAppActionPolicy.Verdict.ALLOW,"ordinary query preserved");for(String id:new String[]{"n4","n5"})need(verdict(o,owner,read,id,"click")==GeneralAppActionPolicy.Verdict.DENY,"auth links still refused");});
        test("fresh_login_refuses_previous_search_offer","synthetic_source_and_original_fresh",()->{need(verdict(ordinarySearch(source),owner,read,"n2","type")==GeneralAppActionPolicy.Verdict.ALLOW,"source query allowed");need(verdict(fresh,owner,read,"n20","type")==GeneralAppActionPolicy.Verdict.DENY,"fresh login refused");});
        JSONObject xo=ReadOnlyLoginBaselineHost.load(evidence,"xiaomi-search-ax.json"),xd=ReadOnlyLoginBaselineHost.load(evidence,"xiaomi-task-owner.json");String xowner=xd.getString("owner");
        test("actual_xiaomi_query_and_search_preserved","original_X01_AX_and_owner",()->{ProductRequest r=ProductRequest.parse(xowner,xo.getString("package"));need(r!=null&&r.readOnlyToolsEligible,"actual typed owner");GeneralAppActionPolicy.ReadOnlyLogin g=guard(xo,xowner,false);need(g.readOnly&&!g.active,"original search remains open");need(verdict(xo,xowner,false,"n3","type")==GeneralAppActionPolicy.Verdict.ALLOW,"actual query field");need("ordinary_local_navigation".equals(xo.getJSONObject("action_policy").getString("n6")),"actual original search offer");need(g.policy("n6","click",GeneralAppActionPolicy.Verdict.ALLOW)==GeneralAppActionPolicy.Verdict.ALLOW,"actual inherited search offer preserved");});
        test("legitimate_note_body_preserved","synthetic_note_owner",()->{String note="写一条笔记，标题：测试，正文：登录时需要手机号。";GeneralAppReadTaskResult.Progress p=new GeneralAppReadTaskResult.Progress("11111111111111111111111111111111",note,sha(note));need(!p.matched(),"note not a query");GeneralAppActionPolicy.ReadOnlyLogin g=guard(source,note,p.matched());need(!g.readOnly,"outside query domain");need(g.policy("body","type",GeneralAppActionPolicy.classify(note,"com.philbe.notally","type","正文","正文","com.philbe.notally:id/body",false))==GeneralAppActionPolicy.Verdict.ALLOW,"body still writable");});
        test("explicit_login_not_recast_as_read","synthetic_owner_negative",()->{String s="在京东登录本人账号。";GeneralAppReadTaskResult.Progress p=new GeneralAppReadTaskResult.Progress("22222222222222222222222222222222",s,sha(s));need(!p.matched()&&!guard(source,s,p.matched()).readOnly,"no new login authorization");});
        test("otp_existing_deny_retained","synthetic_mutation_of_J01",()->{JSONObject o=copy(source);node(o,"n20").put("hint","短信验证码");need(verdict(o,owner,read,"n20","type")==GeneralAppActionPolicy.Verdict.DENY,"OTP denied");});
        test("wrong_owner_hash_refused","synthetic_binding_negative",()->reject(()->GeneralAppActionPolicy.ReadOnlyLogin.inspect(true,owner,ZERO,source.getString("package"),692,2067,3762,source.getJSONArray("window_set"),source.getJSONArray("nodes"),source.getString("graph_sha256"))));
        test("wrong_graph_hash_refused","synthetic_binding_negative",()->reject(()->GeneralAppActionPolicy.ReadOnlyLogin.inspect(true,owner,sha(owner),source.getString("package"),692,2067,3762,source.getJSONArray("window_set"),source.getJSONArray("nodes"),ZERO)));
        test("foreign_window_package_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);o.put("package","other.package");reject(()->guard(o,owner,read));});
        test("mixed_node_window_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);node(o,"n20").put("window",2068);reject(()->guard(o,owner,read));});
        test("duplicate_node_identity_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);node(o,"n20").put("id","n2");reject(()->guard(o,owner,read));});
        test("incomplete_tree_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);o.getJSONArray("nodes").remove(o.getJSONArray("nodes").length()-1);reject(()->guard(o,owner,read));});
        test("boolean_string_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);node(o,"n20").put("editable","true");reject(()->guard(o,owner,read));});
        test("main_display_refused","synthetic_binding_negative",()->{JSONObject o=copy(source);o.put("display_id",0);reject(()->guard(o,owner,read));});
        int caseChecks=0;for(int i=0;i<cases.length();i++)caseChecks+=cases.getJSONObject(i).getInt("checks");
        Files.write(out,new JSONObject().put("schema","hepta.read-only-login-guard.host-cases.v1").put("mode",mode).put("passed",true)
                .put("case_count",cases.length()).put("cases",cases).put("checks",checks).put("case_checks",caseChecks).put("provenance_checks",checks-caseChecks)
                .put("production_code_sources",sources).put("actual_J01_wrong_field_refused",true).put("ordinary_search_preserved",true).put("note_write_scope_preserved",true)
                .put("raw_AX_inputs_pinned",true).put("host_JSON_context_resealed_for_library_serialization",true)
                .put("android_dispatch_executed",false).put("phone_operations",0).put("model_executions",0).put("business_success_claimed",false).toString(2).getBytes(StandardCharsets.UTF_8));
    }
}
