package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Complete original AX plus synthetic negative mutations; no Android handles or phone actions. */
public final class CalculatorArithmetic253Regression {
    static int cases,assertions;static final List<String> names=new ArrayList<>();
    interface Work{void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Work body)throws Exception{cases++;names.add(name);try{body.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    static JSONObject copy(JSONObject value){return new JSONObject(value.toString());}
    static Object blank(Class<?> type)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),type);}
    static void set(Object value,String name,Object item)throws Exception{Field f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.set(value,item);}
    static GeneralAppObservation.Node node(JSONObject json)throws Exception{
        GeneralAppObservation.Node n=(GeneralAppObservation.Node)blank(GeneralAppObservation.Node.class);
        for(String key:new String[]{"id","path","parent","text","description","hint","resource"})set(n,key,json.getString(key));
        set(n,"clazz",json.getString("class"));
        for(String key:new String[]{"visible","enabled","clickable","editable","password","scrollable","checkable"})set(n,key,json.getBoolean(key));
        set(n,"children",json.getInt("children"));set(n,"window",json.getInt("window"));
        Set<Integer> actions=new TreeSet<>();JSONArray a=json.getJSONArray("actions");for(int i=0;i<a.length();i++)actions.add(a.getInt(i));set(n,"actions",actions);return n;
    }
    static JSONObject find(JSONObject o,String id){JSONArray a=o.getJSONArray("nodes");for(int i=0;i<a.length();i++)if(id.equals(a.getJSONObject(i).getString("id")))return a.getJSONObject(i);throw new AssertionError(id);}
    static final String PKG="com.motorola.cn.calculator",BASE="82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8",SIGNER="c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c";
    static ExplicitProfileTarget target(){return new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010383,PKG,PKG+"/"+PKG+".Calculator",601500,Collections.singletonMap("base",BASE),Collections.singleton(SIGNER));}
    public static void main(String[] args)throws Exception{
        boolean baseline="baseline".equals(args[0]);Path product=Paths.get(args[1]),origin=Paths.get(args[2]);
        JSONObject o=new JSONObject(new String(Files.readAllBytes(Paths.get(args[3])),StandardCharsets.UTF_8));
        ExplicitProfileTarget target=target();String[] added={"n5","n6","n7","n15","n19","n22"},old={"n11","n23"};
        test("complete_original_AX_and_pinned_installation",()->{
            check(o.getBoolean("complete")&&o.getInt("physical_input_count")==0,"complete original");
            check(target.sha256.equals(o.getString("target_sha256")),"original exact target identity");
            for(String id:added)check("human_confirmation_required".equals(o.getJSONObject("action_policy").getString(id)),"original false positive "+id);
            for(String id:old)check("ordinary_local_navigation".equals(o.getJSONObject("action_policy").getString(id)),"old exact key "+id);
        });
        test("old_two_pairs_stay_allowed",()->{for(String id:old)check(GeneralAppCalculatorKeys.allows(target,"click",node(find(o,id))),id);});
        test(baseline?"old252_reproduces_six_false_positives":"six_exact_observed_arithmetic_pairs_allowed",()->{for(String id:added)check(GeneralAppCalculatorKeys.allows(target,"click",node(find(o,id)))==!baseline,id);});
        if(!baseline){
            List<JSONObject> all=new ArrayList<>();for(String id:old)all.add(find(o,id));for(String id:added)all.add(find(o,id));
            test("all_live_shape_and_click_only_boundaries",()->{
                for(JSONObject a:all){
                    for(String k:new String[]{"visible","enabled","clickable"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put(k,false))),k);
                    for(String k:new String[]{"editable","password","scrollable","checkable"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put(k,true))),k);
                    for(String k:new String[]{"text","hint","description","resource","class"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put(k,"unknown"))),k);
                    check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put("children",1))),"child");
                    check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put("actions",new JSONArray()))),"action");
                    for(String action:new String[]{"type","long_click","back","scroll"})check(!GeneralAppCalculatorKeys.allows(target,action,node(a)),"click only");
                }
            });
            test("class_text_and_label_pairs_cannot_rebind",()->{
                JSONObject sign=find(o,"n22");check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(sign).put("class","android.widget.ImageButton"))),"Button only");
                for(String value:new String[]{"","+/-","±"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(sign).put("text",value))),"exact sign text");
                for(JSONObject a:all)for(JSONObject b:all)if(!a.getString("id").equals(b.getString("id")))check(!GeneralAppCalculatorKeys.allows(target,"click",node(copy(a).put("description",b.getString("description")))),"exact semantic pair");
            });
            test("full_installation_identity_remains_exact",()->{
                List<ProfileInstallation> bad=new ArrayList<>();String zero=String.join("",Collections.nCopies(64,"0"));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid+1,PKG,target.component,target.versionCode,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,target.component,target.versionCode+1,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,PKG+"/Other",target.versionCode,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),target.fullUid,PKG,target.component,target.versionCode,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(new ProfileIdentity(11,11,0,ProfileIdentity.MANAGED),1110383,PKG,target.component,target.versionCode,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,"com.other.calculator","com.other.calculator/Other",target.versionCode,target.apkHashes,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,target.component,target.versionCode,Collections.singletonMap("base",zero),target.signerSha256));
                Map<String,String> split=new TreeMap<>(target.apkHashes);split.put("split:other",zero);
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,target.component,target.versionCode,split,target.signerSha256));
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,target.component,target.versionCode,target.apkHashes,Collections.singleton(zero)));
                Set<String> signers=new TreeSet<>(target.signerSha256);signers.add(zero);
                bad.add(new ExplicitProfileTarget(target.profile,target.fullUid,PKG,target.component,target.versionCode,target.apkHashes,signers));
                for(ProfileInstallation b:bad)for(JSONObject a:all)check(!GeneralAppCalculatorKeys.allows(b,"click",node(a)),"pinned install");
            });
            test("unknown_controls_editor_and_clear_receive_no_new_override",()->{
                for(String id:new String[]{"n4","n24","n25"})check(!GeneralAppCalculatorKeys.allows(target,"click",node(find(o,id))),id);
                check(!GeneralAppCalculatorKeys.allows(null,"click",node(find(o,"n19"))),"target absent");
                check(!GeneralAppCalculatorKeys.allows(target,"click",null),"node absent");
            });
        }
        test("generic_financial_and_other_App_confirmation_stays_exact",()->{
            for(String label:new String[]{"付款","提交订单","确认转账","购买","删除","发送消息","加","减","正负"})
                check(GeneralAppActionPolicy.classify("查看页面","com.other.app","click",label,"","",false)==GeneralAppActionPolicy.Verdict.CONFIRM,label);
            check(GeneralAppActionPolicy.classify("查看页面",PKG,"click","付款","",PKG+":id/pay",false)==GeneralAppActionPolicy.Verdict.CONFIRM,"unknown calculator payment");
        });
        test("actual_production_origins_are_exact",()->{
            for(Class<?> c:new Class<?>[]{GeneralAppObservation.class,GeneralAppActionPolicy.class,ProfileInstallation.class,ExplicitProfileTarget.class})
                check(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(product),c.getName());
            check(Paths.get(GeneralAppCalculatorKeys.class.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(origin),"helper origin");
        });
        JSONObject r=new JSONObject().put("schema","hepta253.exact-calculator-arithmetic-host-regression.v1").put("passed",true).put("baseline",baseline)
            .put("cases",cases).put("assertions",assertions).put("names",new JSONArray(names)).put("product",product.toString()).put("helper_origin",origin.toString())
            .put("saved_actual_Qwen251_AX",true).put("negative_mutations_synthetic",true).put("Android_handles_created",false)
            .put("phone_operations",0).put("model_executions",0).put("business_success_verified",false);
        Files.write(Paths.get(args[4]),(r.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(r.toString());
    }
}
