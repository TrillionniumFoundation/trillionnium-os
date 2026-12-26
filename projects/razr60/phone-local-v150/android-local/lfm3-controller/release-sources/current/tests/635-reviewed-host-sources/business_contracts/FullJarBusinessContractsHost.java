package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import org.json.JSONArray;
import org.json.JSONObject;

/** Tests only. Every production class is loaded from the supplied final JAR. */
public final class FullJarBusinessContractsHost {
    private static int motoChecks;
    private static void need(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void motoCheck(boolean value,String message){motoChecks++;need(value,message);}
    private static JSONObject sources(Path jar)throws Exception{
        JSONObject result=new JSONObject();ClassLoader loader=FullJarBusinessContractsHost.class.getClassLoader();
        String[] names={
            "org.trillionnium.hepta.local.ProductSearchWorkflow",
            "org.trillionnium.hepta.local.ProductSearchWorkflow$Binding",
            "org.trillionnium.hepta.local.ProductSearchWorkflow$Frame",
            "org.trillionnium.hepta.local.GeneralAppProductSearchTool",
            "org.trillionnium.hepta.background.GeneralAppContract",
            "org.trillionnium.hepta.local.ProductRequest",
            "org.trillionnium.hepta.local.GeneralAppProductResult",
            "org.trillionnium.hepta.local.GeneralAppSearchProposal",
            "org.trillionnium.hepta.local.GeneralAppTextContract",
            "org.trillionnium.hepta.local.ObservedTargetLabels",
            "org.trillionnium.hepta.local.NativeAppGoal",
            "org.trillionnium.hepta.background.ProfileIdentity",
            "org.trillionnium.hepta.local.ProductHomeControlContinuity",
            "org.trillionnium.hepta.local.GeneralAppStartPresentation",
            "org.trillionnium.hepta.local.GeneralAppStartPresentation$Idle",
            "org.trillionnium.hepta.local.GeneralAppStartPresentation$Issue",
            "org.trillionnium.hepta.local.GeneralAppStartPresentation$Target",
            "org.trillionnium.hepta.local.MainActivity",
            "org.trillionnium.hepta.local.MotoNotesWriteWorkflow",
            "org.trillionnium.hepta.local.GeneralAppNotes",
            "org.trillionnium.hepta.local.GeneralAppObservation"};
        for(String name:names){
            Class<?> type=Class.forName(name,false,loader);
            need(type.getProtectionDomain().getCodeSource()!=null,"Missing CodeSource: "+name);
            Path actual=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            need(jar.equals(actual),"Production class is not from final JAR: "+name+" -> "+actual);
            Enumeration<URL> copies=loader.getResources(name.replace('.','/')+".class");int count=0;
            while(copies.hasMoreElements()){copies.nextElement();count++;}
            need(count==1,"Shadowed production class resource: "+name);
            result.put(name,actual.toString());
        }
        return result;
    }
    interface Output {void run()throws Exception;}
    private static JSONObject capture(Output task)throws Exception{
        PrintStream original=System.out;ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        PrintStream redirected=new PrintStream(bytes,true,"UTF-8");
        try{System.setOut(redirected);task.run();}finally{redirected.flush();System.setOut(original);redirected.close();}
        return new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8).trim());
    }
    private static boolean call(Method method,String a,String b)throws Exception{
        Object value=method.invoke(null,a,b);need(value instanceof Boolean,"Boolean contract result required");return (Boolean)value;
    }
    private static String lf(int count){StringBuilder result=new StringBuilder();for(int i=0;i<count;i++)result.append('\n');return result.toString();}
    private static JSONObject moto()throws Exception{
        Class<?> type=Class.forName("org.trillionnium.hepta.local.MotoNotesWriteWorkflow",false,FullJarBusinessContractsHost.class.getClassLoader());
        Method body=type.getDeclaredMethod("bodyMatches",String.class,String.class);
        Method draft=type.getDeclaredMethod("originalBodyWithExtraLf",String.class,String.class);
        body.setAccessible(true);draft.setAccessible(true);Field schema=type.getDeclaredField("SCHEMA");schema.setAccessible(true);
        JSONArray rows=new JSONArray();motoCheck("hepta.general-moto-notes-workflow.v3-strict-body".equals(schema.get(null)),"Actual v3 schema required");
        rows.put(new JSONObject().put("name","actual_final_jar_v3_schema").put("passed",true));
        String[] owners={"plain body","first\nsecond","terminal\n","terminal\r","terminal\r\n","literal\\n中文"};
        for(int i=0;i<owners.length;i++){
            String owner=owners[i];byte[] unchanged=owner.getBytes(StandardCharsets.UTF_8);
            motoCheck(call(body,owner,owner),"Exact body");
            motoCheck(!call(body,owner,owner+"\n"),"No extra LF success");
            motoCheck(!call(body,owner,owner+lf(40)),"Draft artifact is not final success");
            motoCheck(!call(body,owner," "+owner),"No whitespace normalization");
            motoCheck(call(draft,owner,owner+lf(40)),"Only original40LF draft predicate");
            motoCheck(!call(draft,owner,owner+lf(39))&&!call(draft,owner,owner+lf(41)),"No adjacent draft tolerance");
            motoCheck(!call(draft,owner,owner+lf(39)+"\r")&&!call(draft,owner,owner),"No CR or exact-body repair predicate");
            motoCheck(java.util.Arrays.equals(unchanged,owner.getBytes(StandardCharsets.UTF_8)),"Owner bytes unchanged");
            rows.put(new JSONObject().put("name","literal_owner_"+i).put("passed",true));
        }
        motoCheck(!call(body,null,null)&&!call(body,"a",null)&&!call(draft,null,lf(40))&&!call(draft,"a",null),"Null values refuse");
        rows.put(new JSONObject().put("name","null_body_values_refuse").put("passed",true));
        motoCheck(!call(body,"x\r\n","x\n")&&!call(body,"x\n","x")&&!call(body,"x\r","x")&&!call(body,"x\\n","x\n"),"Owner CR/LF never normalized");
        rows.put(new JSONObject().put("name","owner_cr_lf_never_normalized").put("passed",true));
        return new JSONObject().put("passed",true).put("cases",rows.length()).put("checks",motoChecks).put("rows",rows)
            .put("actual_production_methods_invoked",new JSONArray().put("MotoNotesWriteWorkflow.bodyMatches").put("MotoNotesWriteWorkflow.originalBodyWithExtraLf"))
            .put("production_source_excerpts_compiled",false).put("android_producer_dispatch_executed",false)
            .put("producer_completion_expression_executed",false).put("phone_operations",0);
    }
    public static void main(String[] args)throws Exception{
        need(args.length==2,"final JAR and fresh CASES output required");Path jar=Paths.get(args[0]).toRealPath();
        JSONObject report=new JSONObject().put("schema","hepta.final632.business-full-jar-contract.v1").put("passed",false)
            .put("production_overlay",false).put("production_stubs",false).put("phone_operations",0)
            .put("model_executions",0).put("network_calls",0).put("android_runtime_io_executed",false)
            .put("business_success_claimed",false);
        Throwable error=null;
        try{
            JSONObject code=sources(jar);report.put("production_code_sources",code).put("production_code_source_count",code.length());
            JSONObject product=capture(()->ProductResultsStageHost.main(new String[]{"--full-application"}));
            JSONObject settings=capture(()->GeneralAppSettingsBlockedHost.main(new String[0]));
            JSONObject strict=moto();
            need(product.getBoolean("passed")&&settings.getBoolean("passed")&&strict.getBoolean("passed"),"Suite failed");
            need(product.getInt("cases")==product.getJSONArray("rows").length()&&product.getInt("cases")>0,"Actual product case count");
            need(settings.getInt("cases")==settings.getJSONArray("names").length()&&settings.getInt("cases")>0,"Actual settings case count");
            need(product.getInt("phone_operations")==0&&product.getInt("model_calls")==0&&product.getInt("network_calls")==0,"Host-only product scope");
            JSONObject productSources=product.getJSONObject("production_code_sources");
            for(String name:productSources.keySet())need(jar.equals(Paths.get(new java.net.URI(productSources.getString(name))).toRealPath()),"Product nested CodeSource: "+name);
            report.put("product_results_stage",product).put("settings_blocked",settings).put("moto_v3_literal_contract",strict)
                .put("case_count",product.getInt("cases")+settings.getInt("cases")+strict.getInt("cases"))
                .put("all_production_classes_from_final_jar",true).put("passed",true);
        }catch(Throwable failure){error=failure;report.put("error",failure.getClass().getName()+": "+failure.getMessage());}
        Files.write(Paths.get(args[1]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),java.nio.file.StandardOpenOption.CREATE_NEW);
        System.out.println(report.toString());if(error!=null)throw new AssertionError("Final JAR contracts failed",error);
    }
}
