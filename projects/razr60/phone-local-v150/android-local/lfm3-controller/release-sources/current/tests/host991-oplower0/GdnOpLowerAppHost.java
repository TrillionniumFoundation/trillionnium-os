package org.trillionnium.hepta.local;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Real complete-JAR static boundary calls. Does not construct an Engine or run a model. */
public final class GdnOpLowerAppHost {
    static int checks, cases;
    static JSONArray rows=new JSONArray(), origins=new JSONArray();
    static Method environmentGate,requestGate,deviceGate;
    static Path jar,production;
    static Method runnerNameGate,runnerShaGate,runnerIdentityGate,operatorGate;
    static byte[] originalWorker,gdn1Worker,gdn2Worker,opLowerWorker;
    static void need(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static Object call(Method method,Object... args)throws Exception{
        try{return method.invoke(null,args);}catch(InvocationTargetException e){
            Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;
            if(t instanceof Error)throw (Error)t;throw new RuntimeException(t);
        }
    }
    static void origin(Class<?> type)throws Exception{
        Path actual=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        need(actual.equals(type.getName().startsWith("org.trillionnium.hepta.local.LocalModelEngine")?production:jar),"production CodeSource differs: "+type.getName());
        origins.put(new JSONObject().put("class",type.getName()).put("source",actual.toString()));
    }
    static String sha(byte[] b)throws Exception{
        byte[] d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();
        for(byte v:d)s.append(String.format("%02x",v&255));return s.toString();
    }
    static void row(String name,boolean accepted,boolean expected){
        cases++;need(accepted==expected,name);rows.put(new JSONObject().put("case",name).put("accepted",accepted).put("expected",expected).put("passed",true));
    }
    static Map<String,String> environment(){
        Map<String,String> e=new HashMap<String,String>();String n="/synthetic/native";
        e.put("GENIEX_PLUGIN_PATH",n);e.put("HEPTA_LOCAL_NATIVE_LIB_DIR",n);
        e.put("LD_LIBRARY_PATH",n+":/vendor/lib64");
        e.put("ADSP_LIBRARY_PATH",n+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
        e.put("HEPTA_OWNED_GENERATION","synthetic-scope-value");return e;
    }
    static void checkEnvironment(String name,Map<String,String> env,String dir,boolean pass)throws Exception{
        Map<String,String> before=env==null?null:new HashMap<String,String>(env);boolean accepted=false;
        try{call(environmentGate,env,dir);accepted=true;}catch(IOException expected){need(expected.getMessage().startsWith("diagnostic environment"),"environment error boundary");}
        row(name,accepted,pass);need(env==null||before.equals(env),"guard must not alter environment");
    }
    static void checkRequest(String name,LocalModelEngine.Request request,LocalRuntimeConfig config,Object task,boolean pass)throws Exception{
        boolean accepted=false;
        try{call(requestGate,request,config,task);accepted=true;}catch(IOException expected){need(expected.getMessage().startsWith("diagnostic requires"),"request error boundary");}
        row(name,accepted,pass);
    }
    static Object sentinel(Class<?> type)throws Exception{
        // Non-null-only branch fixture: no Engine/WarmTask/grammar constructor is executed.
        Class<?> unsafe=Class.forName("sun.misc.Unsafe");Field f=unsafe.getDeclaredField("theUnsafe");f.setAccessible(true);
        return unsafe.getMethod("allocateInstance",Class.class).invoke(f.get(null),type);
    }
    static LocalModelEngine.Request altered(LocalModelEngine.Request base,String prompt,String system,File image,int tokens,long timeout,DecisionGrammar grammar)throws Exception{
        Constructor<LocalModelEngine.Request> c=LocalModelEngine.Request.class.getDeclaredConstructor(String.class,String.class,File.class,int.class,long.class,DecisionGrammar.class,LocalModelEngine.PrefillCase.class);
        c.setAccessible(true);return c.newInstance(prompt,system,image,tokens,timeout,grammar,LocalModelEngine.PrefillCase.HTP_DEFAULT);
    }
    static JSONObject nativeDevice(Object device,Object warning,int layers){return new JSONObject().put("device_resolved",device).put("device_warning",warning).put("n_gpu_layers_create",layers);}
    static void checkDevice(String name,LocalModelEngine.Request r,LocalRuntimeConfig cfg,JSONObject nativeResult,boolean expected)throws Exception{
        row(name,(Boolean)call(deviceGate,r,cfg,nativeResult),expected);
    }
    static JSONObject operator(LocalModelEngine.PrefillCase c){
        boolean cpu="cpu".equals(c.compute());JSONObject value=new JSONObject().put("schema","hepta.prefill-gdn-environment.v1")
            .put("build_gdn_select",c.gdnSelect).put("checked",true).put("applied_before_plugin",!cpu)
            .put("gdn_select_readback",cpu?JSONObject.NULL:Integer.valueOf(c.gdnSelect))
            .put("previous_gdn_select",JSONObject.NULL).put("unchanged_ssm_environment",JSONObject.NULL)
            .put("ssm_source_default_when_unset",2).put("ssm_environment_modified",false)
            .put("mm_fwht_fa_modified_by_this_patch",false).put("device_execution_proven",false);
        if(c==LocalModelEngine.PrefillCase.GDN1_OPLOWER0_HTP)value.put("schema","hepta.prefill-gdn-oplower-environment.v1")
            .put("build_oplower_select",0).put("previous_oplower",JSONObject.NULL).put("oplower_set_rc",0)
            .put("oplower_readback_before_plugin",0).put("oplower_readback_at_metadata",0)
            .put("oplower_source_default_when_unset",1).put("inherited_engine_overrides_rejected",true);
        return value;
    }
    static void checkOperator(String name,LocalModelEngine.PrefillCase c,JSONObject value,boolean expected)throws Exception{
        row(name,(Boolean)call(operatorGate,c,value),expected);
    }
    static void checkRunner(String name,LocalModelEngine.PrefillCase c,byte[] bytes,boolean expected)throws Exception{
        boolean accepted=false;try{call(runnerIdentityGate,c,bytes);accepted=true;}catch(IOException failure){need(failure.getMessage().equals("installed diagnostic runner identity differs"),"identity failure boundary");}row(name,accepted,expected);
    }
    static void operatorCases(LocalModelEngine.PrefillCase c)throws Exception{
        checkOperator("valid-operator-"+c.controlId(),c,operator(c),true);
        for(String key:new String[]{"schema","build_gdn_select","checked","previous_gdn_select","unchanged_ssm_environment","ssm_source_default_when_unset","ssm_environment_modified","mm_fwht_fa_modified_by_this_patch","device_execution_proven","applied_before_plugin","gdn_select_readback"}){
            JSONObject value=operator(c);Object wrong;
            if(key.equals("schema"))wrong="other";
            else if(key.equals("build_gdn_select"))wrong=c.gdnSelect==1?2:1;
            else if(key.equals("previous_gdn_select")||key.equals("unchanged_ssm_environment")||key.equals("ssm_source_default_when_unset"))wrong=1;
            else if(key.equals("gdn_select_readback"))wrong="cpu".equals(c.compute())?(Object)Integer.valueOf(c.gdnSelect):(Object)String.valueOf(c.gdnSelect);
            else wrong=!value.optBoolean(key);
            value.put(key,wrong);checkOperator("reject-"+key+"-"+c.controlId(),c,value,false);
        }
        JSONObject value=operator(c);value.remove("gdn_select_readback");checkOperator("reject-missing-readback-"+c.controlId(),c,value,false);
        value=operator(c);value.put("build_gdn_select",String.valueOf(c.gdnSelect));checkOperator("reject-string-selector-"+c.controlId(),c,value,false);
        checkOperator("reject-missing-contract-"+c.controlId(),c,null,false);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=8)throw new IllegalArgumentException("parent full jar, production location, original/GDN1/GDN2/new worker files, native header result, fresh output required");
        jar=Paths.get(args[0]).toRealPath();production=Paths.get(args[1]).toRealPath();Path output=Paths.get(args[7]);
        originalWorker=Files.readAllBytes(Paths.get(args[2]));gdn1Worker=Files.readAllBytes(Paths.get(args[3]));gdn2Worker=Files.readAllBytes(Paths.get(args[4]));opLowerWorker=Files.readAllBytes(Paths.get(args[5]));
        need(Files.isRegularFile(jar)&&!Files.exists(output),"complete JAR and fresh output");
        JSONObject result=new JSONObject().put("schema","hepta.gdn1-oplower0.engine-host.v1").put("passed",false)
            .put("production_jar",jar.toString()).put("production_jar_sha256",sha(Files.readAllBytes(jar))).put("production_overlay",!production.equals(jar)).put("production_location",production.toString())
            .put("engine_constructed",false).put("model_executions",0).put("phone_operations",0).put("arm_payload_executed",false)
            .put("numerical_equivalence_proven",false).put("gdn_selects",new JSONArray().put(2).put(1));
        try{
            for(Class<?> c:new Class<?>[]{LocalModelEngine.class,LocalModelEngine.Request.class,LocalModelEngine.PrefillCase.class,
                    LocalModelEngine.WarmTask.class,LocalRuntimeConfig.class,ModelProfile.class,DecisionGrammar.class,TaskCancellationQueue.class})origin(c);
            environmentGate=LocalModelEngine.class.getDeclaredMethod("requirePrefillEngineEnvironment",Map.class,String.class);environmentGate.setAccessible(true);
            requestGate=LocalModelEngine.class.getDeclaredMethod("requirePrefillRequest",LocalModelEngine.Request.class,LocalRuntimeConfig.class,LocalModelEngine.WarmTask.class);requestGate.setAccessible(true);
            deviceGate=LocalModelEngine.class.getDeclaredMethod("requestDeviceMatches",LocalModelEngine.Request.class,LocalRuntimeConfig.class,JSONObject.class);deviceGate.setAccessible(true);
            Field runner=LocalModelEngine.class.getDeclaredField("PREFILL_RUNNER_SHA256");runner.setAccessible(true);need("d00e92e4b7c742e22a7fdc5dae35413e0d86d088e403f372cd001f29324dcbb3".equals(runner.get(null)),"ordinary and legacy runner pin unchanged");
            runnerNameGate=LocalModelEngine.class.getDeclaredMethod("prefillRunnerName",LocalModelEngine.PrefillCase.class);runnerNameGate.setAccessible(true);
            runnerShaGate=LocalModelEngine.class.getDeclaredMethod("prefillRunnerSha",LocalModelEngine.PrefillCase.class);runnerShaGate.setAccessible(true);
            runnerIdentityGate=LocalModelEngine.class.getDeclaredMethod("requirePrefillRunnerIdentity",LocalModelEngine.PrefillCase.class,byte[].class);runnerIdentityGate.setAccessible(true);
            operatorGate=LocalModelEngine.class.getDeclaredMethod("prefillOperatorMatches",LocalModelEngine.PrefillCase.class,JSONObject.class);operatorGate.setAccessible(true);
            need(originalWorker.length==134616&&sha(originalWorker).equals(runner.get(null)),"actual ordinary native input");
            need(gdn1Worker.length==136776&&sha(gdn1Worker).equals("3a1350b27e992c6ee32a997e9a7099d788540cffc328fceda80a54ed483a49b3"),"actual GDN1 native input");
            need(gdn2Worker.length==136776&&sha(gdn2Worker).equals("a57fcc44ed1cb80186551a3ad7328a92af6b1c4ba48fe85c7f6ca4a2d462912b"),"actual GDN2 native input");
            checkEnvironment("clean-environment",environment(),"/synthetic/native",true);
            for(String key:new String[]{"GGML_HEXAGON_GDN_SELECT","GGML_HEXAGON_SSM_SELECT","GGML_HEXAGON_MM_SELECT","GGML_HEXAGON_NHMX","GGML_CPU_AARCH64_REPACK","LLAMA_ARG_CTX_SIZE","GENIEX_QAIRT_LIB","GENIEX_OTHER","LD_PRELOAD"}){
                Map<String,String> e=environment();e.put(key,"synthetic-not-exported");checkEnvironment("reject-"+key,e,"/synthetic/native",false);
            }
            for(String key:new String[]{"GENIEX_PLUGIN_PATH","HEPTA_LOCAL_NATIVE_LIB_DIR","LD_LIBRARY_PATH","ADSP_LIBRARY_PATH"}){
                Map<String,String> e=environment();e.put(key,"/different");checkEnvironment("reject-native-path-"+key,e,"/synthetic/native",false);
            }
            Map<String,String> harmless=environment();harmless.put("LANG","C.UTF-8");checkEnvironment("harmless-locale",harmless,"/synthetic/native",true);
            checkEnvironment("null-environment",null,"/synthetic/native",false);checkEnvironment("null-native-directory",environment(),null,false);
            LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4);
            LocalModelEngine.Request ref=LocalModelEngine.Request.prefill(LocalModelEngine.PrefillCase.HTP_DEFAULT);
            String[] ids={"cpu","htp16","htp31","htp32","htp-default","cpu","htp-default","cpu","htp-default","htp-default"};
            String[] names={"CPU","HTP16","HTP31","HTP32","HTP_DEFAULT","GDN2_CPU","GDN2_HTP","GDN1_CPU","GDN1_HTP","GDN1_OPLOWER0_HTP"};
            int[] batches={0,16,31,32,0,0,0,0,0,0},selectors={0,0,0,0,0,2,2,1,1,1};int pos=0;
            java.util.HashSet<String> labels=new java.util.HashSet<String>(),controlIds=new java.util.HashSet<String>();
            Field selected=LocalModelEngine.Request.class.getDeclaredField("prefillCase");selected.setAccessible(true);
            for(LocalModelEngine.PrefillCase c:LocalModelEngine.PrefillCase.values()){
                LocalModelEngine.Request r=LocalModelEngine.Request.prefill(c);
                need(c.id.equals(ids[pos])&&c.requestedUbatch==batches[pos]&&c.ordinal()==pos&&c.name().equals(names[pos])&&c.gdnSelect==selectors[pos],"old nine ordinals and one explicit OPLOWER0 mapping");
                need(c.compute().equals("cpu".equals(ids[pos])?"cpu":"npu"),"CPU only explicit reference cases");
                need(labels.add(c.label)&&controlIds.add(c.controlId()),"unique UI labels and original receipt control ids");
                need(r.prompt.equals(ref.prompt)&&r.systemPrompt.equals(ref.systemPrompt),"same fixed prefill input");
                need(r.maxTokens==64&&r.timeoutMs==120000L&&r.imageOrNull==null&&r.controllerGrammar==null&&selected.get(r)==c,"fixed owned-once request");
                checkRequest("allow-"+c.controlId(),r,config,null,true);
                byte[] correct=c==LocalModelEngine.PrefillCase.GDN1_OPLOWER0_HTP?opLowerWorker:c.gdnSelect==0?originalWorker:c.gdnSelect==1?gdn1Worker:gdn2Worker;
                checkRunner("pinned-worker-"+c.controlId(),c,correct,true);
                if(c.gdnSelect!=0){
                    String expectedName=c==LocalModelEngine.PrefillCase.GDN1_OPLOWER0_HTP?"libhepta_diag_prefill_gdn1_oplower0.so":"libhepta_diag_prefill_gdn"+c.gdnSelect+".so";
                    need(expectedName.equals(call(runnerNameGate,c))&&!expectedName.startsWith("libgeniex_plugin_")&&!expectedName.equals("libhepta_local_runner.so"),"isolated diagnostic basename");
                    need(sha(correct).equals(call(runnerShaGate,c)),"selected actual binary identity");
                    checkRequest("reject-warm-"+c.controlId(),r,config,sentinel(LocalModelEngine.WarmTask.class),false);
                    checkRunner("reject-other-variant-"+c.controlId(),c,c.gdnSelect==1?gdn2Worker:gdn1Worker,false);
                    checkRunner("reject-ordinary-worker-"+c.controlId(),c,originalWorker,false);
                    byte[] alteredWorker=correct.clone();alteredWorker[123]^=1;checkRunner("reject-mutated-worker-"+c.controlId(),c,alteredWorker,false);
                    checkRunner("reject-truncated-worker-"+c.controlId(),c,java.util.Arrays.copyOf(correct,correct.length-1),false);
                    operatorCases(c);
                    boolean isCpu="cpu".equals(c.compute());checkDevice("selected-device-"+c.controlId(),r,config,nativeDevice(isCpu?JSONObject.NULL:"HTP0",JSONObject.NULL,isCpu?0:-1),true);
                    checkDevice("reject-GPU-"+c.controlId(),r,config,nativeDevice("GPUOpenCL",JSONObject.NULL,-1),false);
                }else{
                    need("libhepta_local_runner.so".equals(call(runnerNameGate,c)),"legacy exact original worker");
                    checkOperator("legacy-no-new-contract-"+c.id,c,null,true);
                }
                pos++;
            }
            need(pos==10&&labels.size()==10&&controlIds.size()==10,"nine original and one new diagnostic case");boolean refused=false;try{LocalModelEngine.Request.prefill(null);}catch(IllegalArgumentException expected){refused=true;}row("null-case-refused",refused,true);
            LocalModelEngine.PrefillCase lower=LocalModelEngine.PrefillCase.GDN1_OPLOWER0_HTP;
            need(lower.ordinal()==9&&lower.opLowerSelect==0&&lower.compute().equals("npu"),"one appended HTP-only case");
            need(lower.controlId().equals("gdn1-oplower0-htp-default"),"explicit non-legacy control identity");
            need(opLowerWorker.length==137848&&sha(opLowerWorker).equals("8b67fa97c39c0a177583c6cba0e1ce6bfc92990308ad03351a76b633799a8651"),"actual new ARM64 payload");
            for(LocalModelEngine.PrefillCase c:LocalModelEngine.PrefillCase.values())if(c!=lower){
                need(c.opLowerSelect==-1,"old diagnostic default remains unchanged");
                checkRunner("new-worker-refused-for-"+c.controlId(),c,opLowerWorker,false);
            }
            checkRunner("old-GDN1-refused-for-new-control",lower,gdn1Worker,false);
            checkOperator("new-refuses-old-GDN1-contract",lower,operator(LocalModelEngine.PrefillCase.GDN1_HTP),false);
            checkOperator("old-GDN1-refuses-new-contract",LocalModelEngine.PrefillCase.GDN1_HTP,operator(lower),false);
            for(String key:new String[]{"build_oplower_select","previous_oplower","oplower_set_rc","oplower_readback_before_plugin","oplower_readback_at_metadata","oplower_source_default_when_unset","inherited_engine_overrides_rejected"}){
                JSONObject value=operator(lower);value.remove(key);checkOperator("new-refuses-missing-"+key,lower,value,false);
                value=operator(lower);value.put(key,key.equals("inherited_engine_overrides_rejected")?Boolean.FALSE:Integer.valueOf(2));checkOperator("new-refuses-wrong-"+key,lower,value,false);
                value=operator(lower);value.put(key,"0");checkOperator("new-refuses-string-"+key,lower,value,false);
            }
            Map<String,String> inherited=environment();inherited.put("GGML_HEXAGON_OPLOWER","0");checkEnvironment("new-refuses-inherited-oplower0",inherited,"/synthetic/native",false);
            JSONObject nativeTests=new JSONObject(new String(Files.readAllBytes(Paths.get(args[6])),StandardCharsets.UTF_8));
            need(nativeTests.getBoolean("passed")&&nativeTests.getInt("case_count")==31,"real native-header test result");
            JSONArray nativeRows=nativeTests.getJSONArray("cases");
            for(int i=0;i<nativeRows.length();i++){
                JSONObject nativeRow=nativeRows.getJSONObject(i);
                checkOperator("C-producer-"+nativeRow.getString("case"),lower,nativeRow.getJSONObject("contract").getJSONObject("operator_triage"),nativeRow.getBoolean("expected_contract_acceptance"));
            }
            LocalModelEngine.Request ordinary=new LocalModelEngine.Request("ordinary","ordinary",null,16,1000L);
            need(selected.get(ordinary)==null,"ordinary request is not a diagnostic");
            need("libhepta_local_runner.so".equals(call(runnerNameGate,(Object)null))&&sha(originalWorker).equals(call(runnerShaGate,(Object)null)),"ordinary and warm no-selection always original worker");
            checkRunner("null-selected-not-diagnostic",null,gdn1Worker,false);checkRequest("ordinary-bypass",ordinary,null,null,true);
            checkRequest("reject-LFM3",ref,new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4),null,false);
            checkRequest("reject-GPU-config",ref,new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"gpu",8192,4),null,false);
            checkRequest("reject-context4096",ref,new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",4096,4),null,false);
            checkRequest("reject-thread1",ref,new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,1),null,false);
            checkRequest("reject-warm-owner",ref,config,sentinel(LocalModelEngine.WarmTask.class),false);
            checkRequest("reject-image",altered(ref,ref.prompt,ref.systemPrompt,new File("/synthetic/not-read"),64,120000L,null),config,null,false);
            checkRequest("reject-grammar",altered(ref,ref.prompt,ref.systemPrompt,null,64,120000L,(DecisionGrammar)sentinel(DecisionGrammar.class)),config,null,false);
            checkRequest("reject-token-budget",altered(ref,ref.prompt,ref.systemPrompt,null,65,120000L,null),config,null,false);
            checkRequest("reject-deadline-change",altered(ref,ref.prompt,ref.systemPrompt,null,64,120001L,null),config,null,false);
            checkRequest("reject-prompt-change",altered(ref,ref.prompt+"x",ref.systemPrompt,null,64,120000L,null),config,null,false);
            checkRequest("reject-system-change",altered(ref,ref.prompt,ref.systemPrompt+"x",null,64,120000L,null),config,null,false);
            LocalModelEngine.Request cpu=LocalModelEngine.Request.prefill(LocalModelEngine.PrefillCase.CPU);
            checkDevice("CPU-null-device",cpu,config,nativeDevice(JSONObject.NULL,JSONObject.NULL,0),true);
            checkDevice("CPU-refuses-HTP",cpu,config,nativeDevice("HTP0",JSONObject.NULL,0),false);
            checkDevice("CPU-refuses-warning",cpu,config,nativeDevice(JSONObject.NULL,"warning",0),false);
            checkDevice("CPU-refuses-offload",cpu,config,nativeDevice(JSONObject.NULL,JSONObject.NULL,-1),false);
            checkDevice("HTP-exact-route",ref,config,nativeDevice("HTP0",JSONObject.NULL,-1),true);
            checkDevice("HTP-refuses-GPU",ref,config,nativeDevice("GPUOpenCL",JSONObject.NULL,-1),false);
            checkDevice("HTP-refuses-fallback",ref,config,nativeDevice("HTP0","fallback",-1),false);
            checkDevice("HTP-refuses-zero-offload",ref,config,nativeDevice("HTP0",JSONObject.NULL,0),false);
            result.put("prefill_prompt_sha256",sha(ref.prompt.getBytes(StandardCharsets.UTF_8))).put("prefill_system_sha256",sha(ref.systemPrompt.getBytes(StandardCharsets.UTF_8)));
            result.put("constructorless_nonnull_branch_fixtures",new JSONArray().put("WarmTask").put("DecisionGrammar"));
            result.put("passed",true);
        }catch(Throwable t){result.put("error",t.getClass().getName()+": "+t.getMessage());throw t;}
        finally{result.put("cases",cases).put("checks",checks).put("case_results",rows).put("production_code_sources",origins);Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));}
        System.out.println(result.toString());
    }
}
