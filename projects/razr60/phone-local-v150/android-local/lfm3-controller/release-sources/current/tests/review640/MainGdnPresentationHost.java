package org.trillionnium.hepta.local;
import java.nio.file.*;
import org.json.*;

/** Actual Main static presentation and actual Engine.Result. No Activity/model/device is run. */
public final class MainGdnPresentationHost {
    static int checks; static final JSONArray rows=new JSONArray();
    interface Work {void run() throws Exception;}
    static void need(boolean x,String why){checks++;if(!x)throw new AssertionError(why);}
    static void test(String name,Work w)throws Exception{int n=checks;w.run();rows.put(new JSONObject().put("name",name).put("checks",checks-n).put("passed",true));}
    static JSONObject receipt(LocalModelEngine.PrefillCase c)throws Exception{
        JSONObject r=new JSONObject().put("prefill_diagnostic_only",true).put("prefill_case",c.id)
            .put("prefill_control_id",c.controlId()).put("prefill_evidence_binding_valid",true);
        if(c.gdnSelect!=0)r.put("prefill_gdn_select",c.gdnSelect).put("prefill_operator_binding_valid",true);
        return r;
    }
    static LocalModelEngine.Result result(JSONObject r){
        return new LocalModelEngine.Result("synthetic-host-result","completed","",0,true,true,new JSONObject(),r,null);
    }
    static void unbound(LocalModelEngine.PrefillCase c,JSONObject r){
        String s=MainActivity.prefillDiagnosticSummary(c,result(r));
        need(s.contains("绑定未确认"),"must not present bound evidence");
        need(s.contains("数值一致性尚未比较"),"never infer numerical equality");
    }
    static String origin(Class<?> c)throws Exception{return Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("full production JAR, output JSON");
        String jar=Path.of(args[0]).toRealPath().toString();
        test("same_complete_production_jar",()->{
            for(Class<?> c:new Class<?>[]{MainActivity.class,LocalModelEngine.class,LocalModelEngine.Result.class,LocalModelEngine.PrefillCase.class})
                need(origin(c).equals(jar),"all production classes from full JAR: "+c.getName());
        });
        for(LocalModelEngine.PrefillCase c:LocalModelEngine.PrefillCase.values()){
            test(c.name()+"_explicit_exact_mapping",()->{
                JSONObject r=receipt(c);need(MainActivity.prefillDiagnosticCase(result(r))==c,"unique control identity");
                String s=MainActivity.prefillDiagnosticSummary(c,result(r));
                need(s.startsWith(c.label+"：原始数据采集完成"),"selected label and bound receipt");
                need(s.endsWith("数值一致性尚未比较。"),"not numerical acceptance");
            });
            if(c.gdnSelect==0){
                test(c.name()+"_legacy_five_only",()->{JSONObject r=receipt(c);r.remove("prefill_control_id");need(MainActivity.prefillDiagnosticCase(result(r))==c,"old receipt unchanged");});
                test(c.name()+"_legacy_must_not_accept_gdn_metadata",()->{JSONObject r=receipt(c);r.remove("prefill_control_id");r.put("prefill_gdn_select",1);unbound(c,r);});
                continue;
            }
            test(c.name()+"_missing_control",()->{JSONObject r=receipt(c);r.remove("prefill_control_id");unbound(c,r);});
            test(c.name()+"_wrong_control",()->unbound(c,receipt(c).put("prefill_control_id",c.id)));
            test(c.name()+"_wrong_case",()->unbound(c,receipt(c).put("prefill_case","unknown")));
            test(c.name()+"_missing_select",()->{JSONObject r=receipt(c);r.remove("prefill_gdn_select");unbound(c,r);});
            test(c.name()+"_wrong_integer_select",()->unbound(c,receipt(c).put("prefill_gdn_select",3-c.gdnSelect)));
            test(c.name()+"_string_select",()->unbound(c,receipt(c).put("prefill_gdn_select",String.valueOf(c.gdnSelect))));
            test(c.name()+"_double_select",()->unbound(c,receipt(c).put("prefill_gdn_select",Double.valueOf(c.gdnSelect))));
            test(c.name()+"_missing_operator",()->{JSONObject r=receipt(c);r.remove("prefill_operator_binding_valid");unbound(c,r);});
            test(c.name()+"_false_operator",()->unbound(c,receipt(c).put("prefill_operator_binding_valid",false)));
            test(c.name()+"_string_operator",()->unbound(c,receipt(c).put("prefill_operator_binding_valid","true")));
            test(c.name()+"_missing_evidence",()->{JSONObject r=receipt(c);r.remove("prefill_evidence_binding_valid");unbound(c,r);});
            test(c.name()+"_string_evidence",()->unbound(c,receipt(c).put("prefill_evidence_binding_valid","true")));
        }
        test("unknown_control_id",()->unbound(LocalModelEngine.PrefillCase.GDN1_CPU,receipt(LocalModelEngine.PrefillCase.GDN1_CPU).put("prefill_control_id","gdn3-cpu")));
        test("non_string_control_id",()->unbound(LocalModelEngine.PrefillCase.GDN1_CPU,receipt(LocalModelEngine.PrefillCase.GDN1_CPU).put("prefill_control_id",1)));
        test("not_diagnostic_receipt",()->unbound(LocalModelEngine.PrefillCase.GDN1_CPU,receipt(LocalModelEngine.PrefillCase.GDN1_CPU).put("prefill_diagnostic_only",false)));
        test("same_native_case_different_diagnostic",()->unbound(LocalModelEngine.PrefillCase.GDN2_CPU,receipt(LocalModelEngine.PrefillCase.GDN1_CPU)));
        JSONObject out=new JSONObject().put("schema","hepta.main-gdn-presentation-host.v1").put("passed",true)
            .put("case_count",rows.length()).put("check_count",checks).put("cases",rows).put("production_jar",jar)
            .put("full_application_classpath",true).put("production_overlay",false).put("phone_operations",0).put("numerical_comparison",false);
        Files.writeString(Path.of(args[1]),out.toString(2)+"\n");System.out.println(out.toString());
    }
}
