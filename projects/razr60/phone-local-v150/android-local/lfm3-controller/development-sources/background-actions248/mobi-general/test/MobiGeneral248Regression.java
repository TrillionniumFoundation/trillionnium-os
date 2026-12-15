package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.GeneralAppContract;

/** HOST-only: actual compiled routing bridge, callback gate and Mobi binder.
 * Fake inference records which method was called. Native Task fields are
 * explicitly synthetic identities. No Context, phone, model or input is used. */
public final class MobiGeneral248Regression {
    static int cases, assertions;
    static final List<String> names=new ArrayList<>();
    static final String TASK="11111111111111111111111111111111";
    static final String OBS="22222222222222222222222222222222";
    static final String NEXT="33333333333333333333333333333333";
    static final String PACKAGE="com.philkes.notallyx";
    static final String OWNER="在NotallyX应用中读取当前页面并结束。";
    static final byte[] OWNER_BYTES=OWNER.getBytes(StandardCharsets.UTF_8);
    static final String OWNER_SHA=GeneralAppContract.sha(OWNER_BYTES);
    static final String GENERATION="44444444-4444-4444-4444-444444444444";
    static final LocalRuntimeConfig MOBI=new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,4);
    static final LocalRuntimeConfig DENSE=new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4);
    static final LocalInference.Callback CALLBACK=new LocalInference.Callback(){
        public void onSuccess(String raw,String id){} public void onFailure(String reason,boolean known){}
    };
    interface Work{void run()throws Exception;}
    static void check(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Work work)throws Exception{cases++;names.add(name);try{work.run();}catch(Throwable t){throw new AssertionError(name,t);}}
    static void refuse(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException expected){refused=true;}
        check(refused,"expected refusal");
    }
    static Object invoke(Method method,Object receiver,Object... args)throws Exception{
        try{return method.invoke(receiver,args);}catch(InvocationTargetException e){
            Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;throw e;
        }
    }
    static Object blank(Class<?> type)throws Exception{
        Class<?> u=Class.forName("sun.misc.Unsafe");Field field=u.getDeclaredField("theUnsafe");field.setAccessible(true);
        return u.getMethod("allocateInstance",Class.class).invoke(field.get(null),type);
    }
    static void set(Object object,String name,Object value)throws Exception{
        Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);
    }
    static LocalInference.CurrentObservation observation(String observation,long deadline,LocalInference.Currentness current){
        return new LocalInference.CurrentObservation(TASK,OWNER_SHA,observation,GENERATION,PACKAGE,552,deadline,
                ("{\"synthetic_host_fixture\":true,\"observation_id\":\""+observation+"\"}").getBytes(StandardCharsets.UTF_8),OWNER_BYTES,current);
    }
    static DecisionGrammar grammar(String id){
        TaskAuthorization.Gate gate=TaskAuthorization.parse(OWNER).bind(TASK);
        return DecisionGrammar.createGeneralApp(id,PACKAGE,Collections.<String>emptySet(),Collections.<String>emptySet(),
                Collections.<String,ObservedScrollActions>emptyMap(),
                ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,id,PACKAGE,Collections.<String,String>emptyMap()),
                ObservedAppLabels.create(ObservedAppLabels.SCHEMA,id,PACKAGE,Collections.<String,String>emptyMap()),gate.frame(),true);
    }
    static final class Inference implements LocalInference{
        final LocalRuntimeConfig config;boolean binding,image,dispatch=true,throwOnBound;int bound,observed,unbound,cancelled;
        String prompt,system;CurrentFrame frame;CurrentObservation observation;DecisionGrammar grammar;int maximum;long timeout;Callback callback;
        Inference(LocalRuntimeConfig config){this.config=config;binding=config.profile.mobi047();image=config.profile.visual();}
        public LocalRuntimeConfig configuration(){return config;}
        public boolean requiresObservedBinding(){return binding;}
        public boolean acceptsObservedImage(){return image;}
        public boolean modelOutputDispatchAllowed(){return dispatch;}
        public Handle generate(String p,String s,File f,DecisionGrammar g,int m,long t,Callback c){unbound++;throw new AssertionError("unexpected unbound call");}
        public Handle generateObserved(String p,String s,CurrentFrame f,DecisionGrammar g,int m,long t,Callback c){
            observed++;save(p,s,g,m,t,c);frame=f;return ()->cancelled++;
        }
        public Handle generateBound(String p,String s,CurrentObservation o,DecisionGrammar g,int m,long t,Callback c){
            bound++;if(throwOnBound)throw new IllegalStateException("synthetic native admission refusal");
            save(p,s,g,m,t,c);observation=o;return ()->cancelled++;
        }
        void save(String p,String s,DecisionGrammar g,int m,long t,Callback c){prompt=p;system=s;grammar=g;maximum=m;timeout=t;callback=c;}
    }
    static LocalInference.Handle call(Inference inference,LocalRuntimeConfig config,LocalInference.CurrentObservation observation)throws Exception{
        return GeneralAppSession.generateGeneralModel(inference,config,"actual fixture prompt\n\u4e2d","unchanged system",null,
                observation,grammar(OBS),GeneralAppSession.generalMaximumTokens(config),65000,CALLBACK);
    }
    static void baseline(String output,String product)throws Exception{
        test("actual247_Mobi_general_admission_is_false",()->check(!GeneralAppSession.generalToolsConfiguration(MOBI),"baseline refusal"));
        test("actual247_dense_general_admission_unchanged",()->check(GeneralAppSession.generalToolsConfiguration(DENSE),"dense allowed"));
        write(output,product,true);
    }
    static void write(String output,String product,boolean baseline)throws Exception{
        for(Class<?> type:new Class<?>[]{GeneralAppSession.class,GeneralAppObservation.class,LocalInference.class,
                Mobi047InferenceAdapter.class,Mobi047Contract.class,DecisionGrammar.class,TaskAuthorization.class})
            check(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(product),"actual class origin "+type.getName());
        JSONObject j=new JSONObject().put("schema","hepta248.general-mobi-compiled-regression.v1").put("passed",true)
                .put("baseline",baseline).put("cases",cases).put("assertions",assertions).put("names",new JSONArray(names))
                .put("native_task_identities_are_synthetic",true).put("inference_delegate_is_spy",true)
                .put("observation_factory_live_android_callback_tested",false).put("phone_operations",0).put("model_executions",0)
                .put("quality_or_cold_load_qualification",false).put("product",product);
        Files.write(Paths.get(output),(j.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(j.toString());
    }
    public static void main(String[] args)throws Exception{
        if("baseline".equals(args[0])){baseline(args[1],args[2]);return;}
        test("Mobi_general_admission_exact_configuration",()->{
            check(GeneralAppSession.generalToolsConfiguration(MOBI),"bound text admitted");
            check(GeneralAppSession.generalAutomaticToolsConfiguration(MOBI),"catalogue discovery and explicit parser admitted");
            check(!MOBI.generalAppTextToolsConfiguration(),"original unbound catalogue-model admission remains false");
            check(GeneralAppSession.generalMaximumTokens(MOBI)==256,"backend max256");
            refuse(()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"gpu",8192,4));
            refuse(()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",4096,4));
            refuse(()->new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,2));
        });
        test("dense_and_visual_admission_preserved",()->{
            for(ModelProfile p:new ModelProfile[]{ModelProfile.LFM3,ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B}){
                LocalRuntimeConfig c=new LocalRuntimeConfig(p,"npu",8192,4);
                check(GeneralAppSession.generalToolsConfiguration(c)&&GeneralAppSession.generalAutomaticToolsConfiguration(c),"original dense");
                check(GeneralAppSession.generalMaximumTokens(c)==384,"original dense max");
            }
            LocalRuntimeConfig visual=new LocalRuntimeConfig(ModelProfile.SICO_GUI_4B,"npu",8192,4,false);
            check(GeneralAppSession.generalToolsConfiguration(visual)&&!GeneralAppSession.generalAutomaticToolsConfiguration(visual),"visual explicit only");
            check(!GeneralAppSession.generalToolsConfiguration(new LocalRuntimeConfig(ModelProfile.SICO_GUI_4B,"npu",8192,4,true)),"observe-only refused");
            check(!GeneralAppSession.generalToolsConfiguration(new LocalRuntimeConfig(ModelProfile.MINICPM5,"npu",8192,4)),"unrelated profile unchanged");
        });
        test("bound_owner_1600_exact_UTF8_bytes",()->{
            String full=String.join("",Collections.nCopies(1600,"x"));GeneralAppSession.requireGeneralOwner(MOBI,full);assertions++;
            refuse(()->GeneralAppSession.requireGeneralOwner(MOBI,full+"x"));
            String chinese=String.join("",Collections.nCopies(533,"中"));GeneralAppSession.requireGeneralOwner(MOBI,chinese+"x");assertions++;
            refuse(()->GeneralAppSession.requireGeneralOwner(MOBI,chinese+"中"));
            GeneralAppSession.requireGeneralOwner(DENSE,full+full);assertions++;
        });
        test("Mobi_no_unbound_catalogue_model_call",()->{
            Inference m=new Inference(MOBI);refuse(()->GeneralAppSession.requireCatalogueModelConfiguration(MOBI,m));
            check(m.bound+m.observed+m.unbound==0,"no call");
            GeneralAppSession.requireCatalogueModelConfiguration(DENSE,new Inference(DENSE));assertions++;
            refuse(()->GeneralAppSession.requireCatalogueModelConfiguration(DENSE,new Inference(LocalRuntimeConfig.defaults())));
        });
        test("bound_bridge_exact_payload_no_fallback",()->{
            Inference m=new Inference(MOBI);final int[] live={0};LocalInference.CurrentObservation o=observation(OBS,270000,()->live[0]++);
            LocalInference.Handle h=call(m,MOBI,o);
            check(m.bound==1&&m.observed==0&&m.unbound==0&&m.observation==o&&live[0]==1,"one bound call with retained live callback");
            check(m.prompt.equals("actual fixture prompt\n中")&&m.system.equals("unchanged system")&&m.maximum==256&&m.timeout==65000&&m.callback==CALLBACK,"exact call inputs");
            h.cancel();check(m.cancelled==1,"same returned handle");
        });
        test("dense_bridge_preserves_generateObserved",()->{
            Inference m=new Inference(DENSE);call(m,DENSE,null);
            check(m.bound==0&&m.observed==1&&m.unbound==0&&m.frame==null&&m.maximum==384,"dense original delegate");
        });
        test("no_implicit_fallback_after_native_refusal",()->{
            Inference m=new Inference(MOBI);m.throwOnBound=true;refuse(()->call(m,MOBI,observation(OBS,270000,()->{})));
            check(m.bound==1&&m.observed+m.unbound==0,"one bound refusal only");
        });
        test("bound_bridge_missing_live_observation_refused",()->{Inference m=new Inference(MOBI);refuse(()->call(m,MOBI,null));check(m.bound==0,"zero calls");});
        test("retired_live_callback_refused_before_model",()->{Inference m=new Inference(MOBI);refuse(()->call(m,MOBI,observation(OBS,270000,()->{throw new IllegalStateException("retired");})));check(m.bound==0,"zero calls");});
        test("changed_runtime_identity_refused",()->{Inference m=new Inference(MOBI);refuse(()->call(m,new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,4),observation(OBS,270000,()->{})));check(m.bound==0,"zero calls");});
        for(String field:new String[]{"binding","image","dispatch"})test("adapter_capability_mismatch_"+field,()->{
            Inference m=new Inference(MOBI);if(field.equals("binding"))m.binding=false;else if(field.equals("image"))m.image=true;else m.dispatch=false;
            refuse(()->call(m,MOBI,observation(OBS,270000,()->{})));check(m.bound==0,"zero calls");
        });
        test("dense_cannot_receive_Mobi_observation",()->{Inference m=new Inference(DENSE);refuse(()->call(m,DENSE,observation(OBS,270000,()->{})));check(m.observed==0,"zero calls");});
        test("observation_bytes_copied_immutable",()->{
            byte[] evidence="{\"synthetic\":true}".getBytes(StandardCharsets.UTF_8),owner=OWNER_BYTES.clone();
            LocalInference.CurrentObservation o=new LocalInference.CurrentObservation(TASK,OWNER_SHA,OBS,GENERATION,PACKAGE,552,270000,evidence,owner,()->{});
            evidence[0]='X';owner[0]='X';byte[] copy=o.observationEvidence();copy[0]='Y';
            check(o.observationEvidence()[0]=='{'&&Arrays.equals(o.taskOwnerEvidence(),OWNER_BYTES),"constructor and getters copy bytes");
        });
        test("bound_no_physical_display_or_fake_owner",()->{
            for(int display:new int[]{0,1,-1})refuse(()->new LocalInference.CurrentObservation(TASK,OWNER_SHA,OBS,GENERATION,PACKAGE,display,270000,new byte[]{1},OWNER_BYTES,()->{}));
            refuse(()->new LocalInference.CurrentObservation(TASK,String.join("",Collections.nCopies(64,"0")),OBS,GENERATION,PACKAGE,552,270000,new byte[]{1},OWNER_BYTES,()->{}));
        });
        test("native_adapter_completion_grace_is24s",()->check(((Mobi047InferenceAdapter)blank(Mobi047InferenceAdapter.class)).requestCompletionGraceMillis()==24000,"actual production constant"));
        test("native_request_capacity_covers_original_General_round_limit",()->{
            check(GeneralAppSession.MAX_ROUNDS==20&&Mobi047Contract.MAX_REQUESTS==64,"actual production bounds");
            check(Mobi047Contract.MAX_REQUESTS>=GeneralAppSession.MAX_ROUNDS,"no hidden earlier native round cap");
        });
        test("closed_previous_observation_does_not_poison_new_round",()->{
            final boolean[] closed={false};final int[] oldCalls={0},newCalls={0};
            LocalInference.CurrentObservation previous=observation(OBS,270000,()->{
                oldCalls[0]++;if(closed[0])throw new IllegalStateException("previous view closed");});
            Inference m=new Inference(MOBI);call(m,MOBI,previous);closed[0]=true;
            refuse(()->call(m,MOBI,previous));
            LocalInference.CurrentObservation fresh=observation(NEXT,270000,()->newCalls[0]++);
            GeneralAppSession.generateGeneralModel(m,MOBI,"fresh actual fixture","system",null,
                    fresh,grammar(NEXT),256,65000,CALLBACK);
            check(m.bound==2&&m.observation==fresh&&oldCalls[0]==2&&newCalls[0]==1,
                    "second round checks only its fresh observation; old rejected call never dispatches");
        });
        test("model_package_metadata_requires_all_43_members",()->{
            Mobi047Pins.FilePin[] pins=Mobi047Pins.modelFiles();long total=0;Set<String> names=new HashSet<>();
            for(Mobi047Pins.FilePin pin:pins){check(names.add(pin.path)&&pin.bytes>0&&pin.sha256.matches("[0-9a-f]{64}"),"closed unique file pins");total+=pin.bytes;}
            check(pins.length==43&&total==17769032040L&&names.contains("experts-htp-tiled/layer_039.bin"),"complete text subset size");
            Path missing=Files.createTempDirectory("mobi248-incomplete-");
            try{check(!MainActivity.completeMobiModelFiles(missing.toFile()),"empty bundle cannot show ready");}
            finally{Files.delete(missing);}
        });
        test("cold_and_warm_original_budget_limits",()->{
            check(GeneralAppSession.generalRequestTimeout(MOBI,1000,1000,271000,24000)==85000,"85s from original view, includes load/hash/prefill");
            check(GeneralAppSession.generalRequestTimeout(MOBI,31000,1000,271000,24000)==55000,"prior30s preparation is spent");
            check(GeneralAppSession.generalRequestTimeout(MOBI,240000,239000,277000,24000)==5000,"24s completion and8s reserved");
            refuse(()->GeneralAppSession.generalRequestTimeout(MOBI,240000,239000,276999,24000));
            check(GeneralAppSession.generalRequestTimeout(DENSE,1000,0,271000,17000)==45000,"dense cap unchanged");
            check(GeneralAppSession.generalRequestTimeout(DENSE,1000,0,14000,17000)==5000,"dense original8s reserve unchanged");
        });
        test("stale_backward_or_expired_budget_refused",()->{
            refuse(()->GeneralAppSession.generalRequestTimeout(MOBI,91000,1000,271000,24000));
            refuse(()->GeneralAppSession.generalRequestTimeout(MOBI,999,1000,271000,24000));
            refuse(()->GeneralAppSession.generalRequestTimeout(MOBI,1000,1000,999,24000));
            refuse(()->GeneralAppSession.generalRequestTimeout(MOBI,1000,1000,271000,-1));
        });
        test("prompt_copy_and_queue_spend_original_request_budget",()->{
            check(GeneralAppSession.remainingBoundRequestTimeout(86000,31000)==55000,"no relative deadline reset");
            check(GeneralAppSession.remainingBoundRequestTimeout(86000,85000)==1000,"native minimum only");
            refuse(()->GeneralAppSession.remainingBoundRequestTimeout(86000,85001));
            refuse(()->GeneralAppSession.remainingBoundRequestTimeout(86000,86000));
            refuse(()->GeneralAppSession.remainingBoundRequestTimeout(86000,-1));
        });
        Class<?> taskType=Class.forName("org.trillionnium.hepta.local.Mobi047InferenceAdapter$Task");
        Method bind=Mobi047InferenceAdapter.class.getDeclaredMethod("bind",taskType,LocalInference.CurrentObservation.class,DecisionGrammar.class);bind.setAccessible(true);
        test("actual_native_binder_two_observations_same_original_lease",()->{
            Object task=blank(taskType);set(task,"taskId",TASK);
            invoke(bind,null,task,observation(OBS,270000,()->{}),grammar(OBS));
            invoke(bind,null,task,observation(NEXT,270000,()->{}),grammar(NEXT));assertions+=2;
            refuse(()->invoke(bind,null,task,observation(NEXT,270001,()->{}),grammar(NEXT)));
            refuse(()->invoke(bind,null,task,new LocalInference.CurrentObservation(TASK,OWNER_SHA,NEXT,GENERATION,PACKAGE,553,270000,new byte[]{1},OWNER_BYTES,()->{}),grammar(NEXT)));
        });
        test("actual_native_binder_wrong_task_observation_owner_grammar_refused",()->{
            Object task=blank(taskType);set(task,"taskId",TASK);
            refuse(()->invoke(bind,null,task,observation(NEXT,270000,()->{}),grammar(OBS)));
            Object foreign=blank(taskType);set(foreign,"taskId",NEXT);refuse(()->invoke(bind,null,foreign,observation(OBS,270000,()->{}),grammar(OBS)));
            DecisionGrammar changed=grammar(OBS);set(changed,"sha256",String.join("",Collections.nCopies(64,"0")));
            refuse(()->invoke(bind,null,task,observation(OBS,270000,()->{}),changed));
        });
        test("actual_endTask_returns_its_already_sealed_cleanup_without_old_view",()->{
            Object task=blank(taskType);set(task,"taskId",TASK);
            LocalInference.TaskCleanup proof=new LocalInference.TaskCleanup(true,true,true,0,NEXT,TASK,true,OWNER_SHA);
            set(task,"cleanup",proof);
            Mobi047InferenceAdapter adapter=(Mobi047InferenceAdapter)blank(Mobi047InferenceAdapter.class);
            set(adapter,"task",task);
            check(adapter.endTask(TASK)==proof,"original sealed cleanup is returned, no view callback/worker restart");
            refuse(()->adapter.endTask(NEXT));
            set(adapter,"task",null);set(adapter,"lastCleanup",proof);
            check(adapter.endTask(TASK)==proof,"same-task cached terminal remains valid");
            check(!adapter.endTask(NEXT).processStarted&&adapter.endTask(NEXT).taskId.equals(NEXT),"another task does not inherit prior worker receipt");
        });
        write(args[1],args[2],false);
    }
}
