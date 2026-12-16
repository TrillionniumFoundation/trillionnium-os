package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
/**
 * Full archived cold prompt/image/template/chunks/raw are retained unchanged.
 * v2 lifecycle receipts are explicitly authored host-continuation fixtures.
 * Real Java Process/pipe/retirement/exit capabilities are exercised; Android
 * ownership, owned-generation drain, SDK graph execution and device RAM are not.
 */
public final class ResidentContractHost {
    static String python,helper;static Path out,original;
    static Map<String,byte[]> content;static Map<String,Object> sourceReceipt,sourceOwner,sourceRequest;
    static byte[] taskOwner;static int cases,checks;static String name;
    static final List<Map<String,Object>> results=new ArrayList<>();
    static final String G=id('a'),T=id('b'),L=id('c'),TOKEN=id('d');
    static String id(char c){return new String(new char[32]).replace('\0',c);}
    static String fresh(){return UUID.randomUUID().toString().replace("-","");}
    static void check(boolean condition){checks++;if(!condition)throw new AssertionError(name+" check "+checks);}
    static void begin(String value){name=value;cases++;}
    static Map<String,Object> map(){return new LinkedHashMap<>();}
    static Map<String,Object> copy(Map<String,Object> value)throws Exception{return VlmResultContract.jsonObject(json(value));}
    static byte[] json(Object value){return (VlmResultContract.canonicalJson(value)+"\n").getBytes(StandardCharsets.UTF_8);}
    static String sha(byte[] value){return VlmResultContract.sha256(value);}
    static long number(Object value){return ((Number)value).longValue();}
    static Map<String,Object> obj(Object value){return (Map<String,Object>)value;}
    static Map<String,byte[]> bytesCopy(Map<String,byte[]> value){Map<String,byte[]> out=new LinkedHashMap<>();for(Map.Entry<String,byte[]> e:value.entrySet())out.put(e.getKey(),e.getValue().clone());return out;}
    interface Change {void mutate(Built value)throws Exception;}
    static void expect(List<String> errors,String label){
        check(!errors.isEmpty());if(label!=null)check(errors.contains(label));
        Map<String,Object> row=map();row.put("case",name);row.put("rejected",true);row.put("errors",errors);results.add(row);
    }
    static void rejected(Throwing work)throws Exception{boolean refused=false;try{work.run();}catch(Exception expected){refused=true;}check(refused);}
    interface Throwing{void run()throws Exception;}
    static long start(long pid)throws Exception{
        String stat=new String(Files.readAllBytes(Paths.get("/proc/"+pid+"/stat")),StandardCharsets.US_ASCII);
        return Long.parseLong(stat.substring(stat.lastIndexOf(')')+2).split(" ")[19]);
    }
    static Map<String,Object> memory(String phase,long time){
        Map<String,Object> m=map();m.put("phase",phase);m.put("sample_monotonic_ns",time);
        m.put("process_rss_bytes",null);m.put("process_hwm_bytes",null);m.put("system_mem_available_bytes",null);
        m.put("source","proc-self-status-and-proc-meminfo");m.put("is_model_peak_memory_proof",false);return m;
    }
    static Map<String,Object> counts(int seq){
        Map<String,Object> c=map();
        for(String key:("model_hash_rounds runtime_hash_rounds model_loads vision_loads contexts_created contexts_freed "+
                "bitmaps_created bitmaps_freed chunks_created chunks_freed samplers_created samplers_freed").split(" "))
            c.put(key,("model_loads".equals(key)||"vision_loads".equals(key))?1:seq);
        return c;
    }
    static final class Live implements AutoCloseable{
        final Path dir;final Process process;final OwnedWorkerCancellation cancellation;
        final VlmResidentProcessSession channel;final long appPid,appStart,workerStart;final String boot;
        final List<Map<String,Object>> history=new ArrayList<>();int seq;VlmResidentProcessSession.Exit exit;
        Live()throws Exception{
            dir=Files.createDirectory(out.resolve("channel-"+fresh()));
            process=new ProcessBuilder(python,"-u",helper,G,T,dir.toString()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            cancellation=new OwnedWorkerCancellation(G,T);channel=new VlmResidentProcessSession(process,G,T,L,cancellation);
            appPid=ProcessHandle.current().pid();appStart=start(appPid);workerStart=start(process.pid());
            boot=new String(Files.readAllBytes(Paths.get("/proc/sys/kernel/random/boot_id")),StandardCharsets.US_ASCII).trim();
        }
        Built build()throws Exception{return new Built(this,++seq);}
        VlmResidentProcessSession.Exit finish(boolean graceful)throws Exception{
            long began=System.nanoTime();exit=channel.finish(began,began+TimeUnit.SECONDS.toNanos(22),graceful);
            exit.requireHeld(channel,process);check(exit.observed&&!process.isAlive()&&exit.channelsDrained);return exit;
        }
        public void close()throws Exception{if(exit==null){channel.cancel();finish(false);}}
    }
    static final class Built{
        final Live live;final int seq;final String request=fresh(),nonce=fresh();final long submitted=System.nanoTime(),deadline=submitted+TimeUnit.SECONDS.toNanos(30);
        final Map<String,byte[]> inputs=bytesCopy(content),sidecars=new LinkedHashMap<>();
        final Map<String,Object> frame,q,r,retired;final VlmResultContract.Profile profile;
        VlmResidentProcessSession.Retirement proof;VlmResultContract.ResidentExpected expected;
        long acceptance;
        Built(Live live,int sequence)throws Exception{
            this.live=live;seq=sequence;profile=VlmResultContract.named((String)sourceReceipt.get("profile"));
            frame=copy(sourceOwner);q=copy(sourceRequest);r=copy(sourceReceipt);retired=map();
            for(Map<String,Object> v:Arrays.asList(frame,q,r)){
                v.put("task_id",T);v.put("generation",G);v.put("request_id",request);
                v.put("task_generation",L);v.put("request_sequence",seq);v.put("request_nonce",nonce);
            }
            frame.put("schema","hepta.vlm.current-frame.v2");frame.put("scope_token",TOKEN);
            frame.put("task_owner_sha256",sha(taskOwner));inputs.put("owner.json",json(frame));
            q.put("schema","hepta.vlm.request.v2");q.put("owner_sha256",sha(inputs.get("owner.json")));
            q.put("deadline_monotonic_ns",deadline);inputs.put("request.json",json(q));
            String identity="hepta.worker-generation.v1\n"+"task_id="+T+"\nworker_generation="+G+"\nscope_token="+TOKEN+
                    "\napp_uid=10481\napp_pid="+live.appPid+"\napp_start_ticks="+live.appStart+
                    "\nleader_pid="+live.process.pid()+"\nleader_start_ticks="+live.workerStart+
                    "\npgid="+live.process.pid()+"\nboot_id="+live.boot+"\n";
            inputs.put("worker-generation.identity",identity.getBytes(StandardCharsets.US_ASCII));
            for(String file:VlmResultContract.requiredSidecarNames())sidecars.put(file,Files.readAllBytes(original.resolve(file)));
            r.put("schema","hepta.vlm.result.v2");r.put("scope_token",TOKEN);r.put("current_frame",copy(frame));
            r.put("request_sha256",sha(inputs.get("request.json")));r.put("owner_sha256",sha(inputs.get("owner.json")));
            r.put("generation_identity_sha256",sha(inputs.get("worker-generation.identity")));
            for(String key:new String[]{"app_uid","expected_app_uid"})r.put(key,10481);
            for(String key:new String[]{"app_pid","expected_parent_pid","observed_parent_pid_before","observed_parent_pid_after"})r.put(key,live.appPid);
            r.put("worker_pid",live.process.pid());r.put("app_start_ticks",live.appStart);r.put("boot_id",live.boot);
            r.put("started_monotonic_ns",submitted);r.put("deadline_monotonic_ns",deadline);r.put("ended_monotonic_ns",submitted+100);
            r.put("lifecycle_mode","task-resident-v2");r.put("full_sha_descriptor_binding","fresh-held-fd-same-file-as-task-held-fd");
            r.put("weights_reused",seq>1);r.put("kv_reused",false);r.put("image_embedding_reused",false);
            r.put("language_scheduler_synchronized",true);r.put("vision_graph_synchronous_return",true);r.put("resource_counts",counts(seq));
            List<Object> samples=new ArrayList<>();
            String[] phases=seq==1?new String[]{"before_weights_load_or_reuse","after_language_weights_load","before_context_init","after_context_init",
                    "after_vision_weights_load_with_context","idle_after_context_free_weights_and_vision_retained"}:
                    new String[]{"before_weights_load_or_reuse","before_context_init","after_context_init","idle_after_context_free_weights_and_vision_retained"};
            for(int i=0;i<phases.length;i++)samples.add(memory(phases[i],submitted+i));
            r.put("memory_samples",samples);
            retired.put("schema","hepta.vlm.request-retired.v2");retired.put("lifecycle_mode","task-resident-v2");
            retired.put("task_id",T);retired.put("task_generation",L);retired.put("generation",G);retired.put("request_id",request);
            retired.put("request_sequence",seq);retired.put("request_nonce",nonce);retired.put("profile",profile.id);
            retired.put("worker_pid",live.process.pid());retired.put("scope_token",TOKEN);
            retired.put("generation_identity_sha256",sha(inputs.get("worker-generation.identity")));
            retired.put("request_sha256",sha(inputs.get("request.json")));retired.put("owner_sha256",sha(inputs.get("owner.json")));
            retired.put("raw_sha256",sha(sidecars.get("raw.txt")));retired.put("raw_bytes",sidecars.get("raw.txt").length);
            retired.put("original_deadline_monotonic_ns",deadline);retired.put("resources_destroyed_monotonic_ns",submitted+10);
            retired.put("callback_detached_monotonic_ns",submitted+11);retired.put("retired_monotonic_ns",submitted+12);
            for(String key:new String[]{"request_resources_destroyed","language_context_synchronized","vision_graph_synchronous_return",
                    "callback_owner_detached","worker_idle","model_slot_retained"})retired.put(key,true);
            for(String key:new String[]{"process_exit_observed","generation_cleanup_known","automatic_retry","automatic_restart","kv_reused",
                    "image_embedding_reused","cross_task_reuse","actions_dispatched","action_authorized","business_completion_verified"})retired.put(key,false);
            retired.put("actual_exit_code",null);retired.put("callback_attach_count",seq);retired.put("callback_detach_count",seq);
            retired.put("resource_counts",counts(seq));
        }
        void sealAndExchange()throws Exception{
            sidecars.put("native-result.json",json(r));retired.put("native_result_sha256",sha(sidecars.get("native-result.json")));
            sidecars.put("native-request-retired.json",json(retired));
            Files.write(live.dir.resolve(request+".retired-sha"),sha(sidecars.get("native-request-retired.json")).getBytes(StandardCharsets.US_ASCII));
            proof=live.channel.exchange(request,nonce,seq,sha(inputs.get("request.json")),submitted,deadline,()->{});
            acceptance=System.nanoTime();expected=expected(inputs,frame,new VlmResultContract.Lifecycle(false,false,false,true,true,false),acceptance);
        }
        VlmResultContract.ResidentExpected expected(Map<String,byte[]> original,Map<String,Object> current,VlmResultContract.Lifecycle lifecycle,long now){
            VlmResultContract.Expected base=new VlmResultContract.Expected(T,G,request,TOKEN,10481,(int)live.appPid,(int)live.process.pid(),
                    live.appStart,live.workerStart,live.boot,profile,original,current,taskOwner,now,lifecycle);
            return new VlmResultContract.ResidentExpected(base,L,nonce,seq,submitted,deadline,proof);
        }
        List<String> verify(){return VlmResultContract.verifyResident(r,sidecars,expected);}
        Map<String,Object> history(){
            Map<String,Object> h=map();h.put("request_id",request);h.put("request_sequence",seq);h.put("request_nonce",nonce);
            h.put("request_sha256",sha(inputs.get("request.json")));h.put("native_result_sha256",sha(sidecars.get("native-result.json")));
            h.put("native_retired_sha256",sha(sidecars.get("native-request-retired.json")));h.put("raw_sha256",sha(sidecars.get("raw.txt")));
            h.put("original_deadline_monotonic_ns",deadline);return h;
        }
    }
    static void invalid(String title,String label,Change change)throws Exception{
        begin(title);
        try(Live live=new Live()){
            Built b=live.build();change.mutate(b);b.sealAndExchange();expect(b.verify(),label);
        }
    }
    static Map<String,Object> taskReceipt(Live live,Built latest,long submitted,long deadline){
        Map<String,Object> r=map();r.put("schema","hepta.vlm.task-native.v2");r.put("lifecycle_mode","task-resident-v2");
        r.put("task_id",T);r.put("task_generation",L);r.put("generation",G);r.put("profile",latest.profile.id);
        r.put("worker_pid",live.process.pid());r.put("scope_token",TOKEN);r.put("generation_identity_sha256",sha(latest.inputs.get("worker-generation.identity")));
        r.put("close_requested",true);r.put("completed_requests",live.history.size());r.put("requests",live.history);r.put("resource_counts",counts(live.history.size()));
        for(String key:new String[]{"model_frees","vision_frees","backend_inits","backend_frees"})r.put(key,1);
        r.put("callback_owner_detached",true);r.put("task_weights_destroyed",true);r.put("close_deadline_monotonic_ns",deadline);
        r.put("finished_monotonic_ns",submitted+2);r.put("memory_before_weights_release",memory("before_task_weights_release",submitted));
        r.put("memory_after_weights_release",memory("after_task_weights_release",submitted+1));r.put("native_return_code",0);
        for(String key:new String[]{"process_exit_observed","cleanup_known","automatic_retry","automatic_restart","cross_task_reuse","kv_reused",
                "image_embedding_reused","actions_dispatched","business_completion_verified"})r.put(key,false);
        return r;
    }
    public static void main(String[] args)throws Exception{
        python=args[0];helper=args[1];original=Paths.get(args[2]);out=Paths.get(args[3]);Files.createDirectories(out);
        content=new LinkedHashMap<>();
        for(String file:new String[]{"request.json","owner.json","prompt.txt","system.txt","screen.png","decision.gbnf"})content.put(file,Files.readAllBytes(original.resolve(file)));
        sourceReceipt=VlmResultContract.jsonObject(Files.readAllBytes(original.resolve("native-result.json")));
        sourceOwner=VlmResultContract.jsonObject(content.get("owner.json"));sourceRequest=VlmResultContract.jsonObject(content.get("request.json"));
        taskOwner=Files.readAllBytes(original.resolve("task-owner.txt"));
        begin("original-complete-native-content-not-invented");
        check("gui-owl-1.5-4b-instruct-i1-q4_0".equals(sourceReceipt.get("profile")));
        check(Boolean.TRUE.equals(sourceReceipt.get("generation_completed"))&&Boolean.TRUE.equals(sourceReceipt.get("eog_observed")));
        check(number(sourceReceipt.get("native_return_code"))==0&&"none".equals(sourceReceipt.get("error"))&&number(sourceReceipt.get("cancel_signal"))==0);
        for(String[] pair:new String[][]{{"owner.json","owner_sha256"},{"prompt.txt","prompt_sha256"},{"system.txt","system_sha256"},{"screen.png","image_sha256"},{"decision.gbnf","grammar_sha256"}})
            check(sha(content.get(pair[0])).equals(sourceReceipt.get(pair[1])));
        check(sha(taskOwner).equals(sourceOwner.get("task_owner_sha256")));
        check(sha(Files.readAllBytes(original.resolve("raw.txt"))).equals(sourceReceipt.get("raw_sha256")));
        check(sha(Files.readAllBytes(original.resolve("gguf-chat-template.jinja"))).equals(VlmResultContract.GUI_OWL_4B.templateSha256));
        begin("two-current-retirements-same-real-host-child-and-real-close");
        try(Live live=new Live()){
            Built first=live.build();first.sealAndExchange();check(first.verify().isEmpty());live.history.add(first.history());
            check(live.process.isAlive()&&!live.cancellation.snapshot().exitObserved);
            Built second=live.build();second.sealAndExchange();check(second.verify().isEmpty());live.history.add(second.history());
            check(first.proof.workerPid==second.proof.workerPid&&second.proof.workerPid==live.process.pid());
            begin("prior-request-private-proof-cannot-substitute-next");
            expect(first.verify(),null);
            begin("live-retirement-cannot-satisfy-v1-real-exit");
            expect(VlmResultContract.verify(second.r,second.sidecars,second.expected.original,0),"direct_process_exit_not_observed");
            begin("native-close-is-distinct-from-live-request");
            long began=System.nanoTime(),deadline=began+TimeUnit.SECONDS.toNanos(22);
            Map<String,Object> close=taskReceipt(live,second,began,deadline);
            live.exit=live.channel.finish(began,deadline,true);live.exit.requireHeld(live.channel,live.process);
            VlmResultContract.ResidentTaskExpected expected=new VlmResultContract.ResidentTaskExpected(T,L,G,TOKEN,
                    sha(second.inputs.get("worker-generation.identity")),second.profile,second.proof.workerPid,live.history,live.channel,live.process,live.exit);
            check(VlmResultContract.verifyResidentTask(close,json(close),expected).isEmpty());
            check(live.exit.protocolValid&&Integer.valueOf(0).equals(live.exit.code)&&!live.process.isAlive());
            begin("closed-child-cannot-prove-latest-request-still-idle");expect(second.verify(),null);
            for(String key:new String[]{"process_exit_observed","cleanup_known","cross_task_reuse","kv_reused","image_embedding_reused"}){
                begin("native-close-forbidden-claim-"+key);Map<String,Object> changed=copy(close);changed.put(key,true);
                expect(VlmResultContract.verifyResidentTask(changed,json(changed),expected),key);
            }
            for(String key:new String[]{"model_frees","vision_frees","backend_frees"}){
                begin("native-close-incomplete-destruction-"+key);Map<String,Object> changed=copy(close);changed.put(key,0);
                expect(VlmResultContract.verifyResidentTask(changed,json(changed),expected),key);
            }
            begin("native-close-history-cannot-be-replaced");Map<String,Object> changed=copy(close);changed.put("requests",Collections.emptyList());
            expect(VlmResultContract.verifyResidentTask(changed,json(changed),expected),"resident_task_original_request_history_differs");
        }
        for(String[] change:new String[][]{
                {"schema","wrong-schema"},{"task_id",id('1')},{"generation",id('2')},{"request_id",id('3')},
                {"task_generation",id('4')},{"scope_token",id('5')},{"request_nonce",id('6')},
                {"owner_sha256",new String(new char[64]).replace('\0','1')},
                {"image_sha256",new String(new char[64]).replace('\0','2')},
                {"grammar_sha256",new String(new char[64]).replace('\0','3')}}){
            invalid("native-result-binding-"+change[0],change[0],b->b.r.put(change[0],change[1]));
        }
        invalid("native-result-sequence-zero","request_sequence",b->b.r.put("request_sequence",0));
        invalid("native-result-wrong-worker","worker_pid",b->b.r.put("worker_pid",b.live.process.pid()+1));
        invalid("native-result-wrong-app-uid","app_uid",b->b.r.put("app_uid",10482));
        for(String key:new String[]{"model_files_full_sha_verified","runtime_files_full_sha_verified","language_scheduler_synchronized","vision_graph_synchronous_return",
                "same_chunks_counted_and_evaluated","full_multimodal_admission_passed","parent_verified_after","scope_unchanged_after"}){
            invalid("required-native-fact-"+key,key,b->b.r.put(key,false));
        }
        for(String key:new String[]{"kv_reused","image_embedding_reused","process_exit_observed","cleanup_known","automatic_device_fallback","actions_dispatched","action_authorized"}){
            invalid("forbidden-request-claim-"+key,key,b->b.r.put(key,true));
        }
        invalid("first-round-cannot-claim-weights-reuse","weights_reused",b->b.r.put("weights_reused",true));
        invalid("fresh-context-not-freed","contexts_freed",b->obj(b.r.get("resource_counts")).put("contexts_freed",0));
        invalid("runtime-full-sha-round-not-counted","runtime_hash_rounds",b->obj(b.r.get("resource_counts")).put("runtime_hash_rounds",0));
        invalid("retained-vision-loaded-again","vision_loads",b->obj(b.r.get("resource_counts")).put("vision_loads",2));
        invalid("wrong-complete-current-observation","receipt_current_frame_mismatch",b->obj(b.r.get("current_frame")).put("observation_id",id('7')));
        invalid("new-native-deadline-cannot-extend-original","deadline_monotonic_ns",b->b.r.put("deadline_monotonic_ns",b.deadline+1));
        invalid("native-result-after-original-deadline","native_finished_before_deadline",b->b.r.put("ended_monotonic_ns",b.deadline));
        invalid("memory-telemetry-does-not-prove-peak","is_model_peak_memory_proof",b->obj(((List<?>)b.r.get("memory_samples")).get(0)).put("is_model_peak_memory_proof",true));
        invalid("context-and-idle-memory-phases-required","resident_memory_phase_membership",b->b.r.put("memory_samples",Collections.emptyList()));
        for(String[] change:new String[][]{{"schema","wrong-retirement"},{"task_id",id('1')},{"generation",id('2')},{"request_id",id('3')},
                {"task_generation",id('4')},{"scope_token",id('5')},{"request_nonce",id('6')}}){
            invalid("retirement-binding-"+change[0],change[0],b->b.retired.put(change[0],change[1]));
        }
        for(String key:new String[]{"request_nonce","request_sequence","native_result_sha256"}){
            if("native_result_sha256".equals(key))continue; // re-sealing deliberately recomputes this content link.
            invalid("retirement-missing-"+key,"resident_retirement_field_membership",b->b.retired.remove(key));
        }
        for(int seq:new int[]{0,65})invalid("retirement-sequence-"+seq,"request_sequence",b->b.retired.put("request_sequence",seq));
        for(String key:new String[]{"request_resources_destroyed","language_context_synchronized","vision_graph_synchronous_return","callback_owner_detached","worker_idle","model_slot_retained"}){
            invalid("retirement-missing-actual-"+key,key,b->b.retired.put(key,false));
        }
        for(String key:new String[]{"process_exit_observed","generation_cleanup_known","automatic_retry","automatic_restart","kv_reused","image_embedding_reused","cross_task_reuse"}){
            invalid("retirement-forbidden-claim-"+key,key,b->b.retired.put(key,true));
        }
        invalid("idle-cannot-report-exit-zero","resident_idle_cannot_claim_exit_code",b->b.retired.put("actual_exit_code",0));
        invalid("callback-detach-count-is-actual","callback_detach_count",b->b.retired.put("callback_detach_count",0));
        invalid("retirement-cannot-move-original-deadline","original_deadline_monotonic_ns",b->b.retired.put("original_deadline_monotonic_ns",b.deadline+1));
        invalid("retirement-before-resource-destruction","resident_retirement_original_timeline",b->b.retired.put("retired_monotonic_ns",b.submitted+5));
        begin("private-control-hash-cannot-be-substituted-after-retirement");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();Map<String,Object> changed=copy(b.retired);changed.put("worker_idle",false);
            b.sidecars.put("native-request-retired.json",json(changed));expect(b.verify(),"resident_retirement_not_control_hash");
        }
        begin("original-manifest-cannot-be-resealed-after-control");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();Map<String,byte[]> changed=bytesCopy(b.inputs);
            Map<String,Object> q=copy(b.q);q.put("max_tokens",128);changed.put("request.json",json(q));
            b.expected=b.expected(changed,b.frame,new VlmResultContract.Lifecycle(false,false,false,true,true,false),System.nanoTime());
            expect(b.verify(),null);
        }
        begin("request-must-have-complete-native-sidecars");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();b.sidecars.remove("chunks.json");expect(b.verify(),"sidecar_membership");
        }
        begin("request-cannot-add-unbound-sidecar");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();b.sidecars.put("fake-proof.json",json(map()));expect(b.verify(),"sidecar_membership");
        }
        begin("model-original-acceptance-deadline-not-renewed");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();b.expected=b.expected(b.inputs,b.frame,new VlmResultContract.Lifecycle(false,false,false,true,true,false),b.deadline);
            expect(b.verify(),"acceptance_before_original_deadline");
        }
        for(int option=0;option<3;option++){
            final int which=option;begin("resident-cannot-borrow-cold-exit-or-cleanup-"+which);
            try(Live live=new Live()){
                Built b=live.build();b.sealAndExchange();
                b.expected=b.expected(b.inputs,b.frame,new VlmResultContract.Lifecycle(which==0,which==1,which==2,true,true,false),System.nanoTime());
                expect(b.verify(),"resident_request_must_not_claim_exit_or_generation_cleanup");
            }
        }
        begin("a-map-without-private-retirement-cannot-be-an-expectation");
        try(Live live=new Live()){
            Built b=live.build();b.sealAndExchange();rejected(()->new VlmResultContract.ResidentExpected(b.expected.original,L,b.nonce,b.seq,b.submitted,b.deadline,null));
        }
        begin("foreign-real-child-exit-cannot-close-original-task");
        try(Live first=new Live();Live other=new Live()){
            Built b=first.build();b.sealAndExchange();first.history.add(b.history());Built foreign=other.build();foreign.sealAndExchange();other.finish(true);
            VlmResultContract.ResidentTaskExpected wrong=new VlmResultContract.ResidentTaskExpected(T,L,G,TOKEN,sha(b.inputs.get("worker-generation.identity")),
                    b.profile,b.proof.workerPid,first.history,first.channel,first.process,other.exit);
            Map<String,Object> close=taskReceipt(first,b,System.nanoTime(),System.nanoTime()+TimeUnit.SECONDS.toNanos(22));
            expect(VlmResultContract.verifyResidentTask(close,json(close),wrong),null);
        }

        Map<String,Object> result=map();result.put("passed",true);result.put("cases",cases);result.put("checks",checks);result.put("rejections",results);
        result.put("full_archived_content_used",true);result.put("lifecycle_receipts_authored",true);result.put("real_host_process_capabilities",true);
        result.put("android_generation_cleanup_executed",false);result.put("sdk_inference_executed",false);result.put("phone_contacted",false);
        System.out.println(VlmResultContract.canonicalJson(result));
    }
}
