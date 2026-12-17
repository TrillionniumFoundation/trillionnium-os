package org.trillionnium.hepta.mobi048;

import com.mobiinfer.demo.LlamaEngine;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Isolated Qwen4 text-session draft, with no Android entry point or Process launch.
 * A future AppOwnedBridgeMain adapter must complete the unchanged actual-Process
 * handshake, App/worker/native pins, bundle verification and fresh sidecar lease
 * before invoking this component. Test doubles are not Android admission evidence.
 */
public final class Qwen4TextSession {
    public static final int CONTEXT=4096, BUDGET_DECIMAL_MB=5200, MAX_TOKENS=128;
    public static final String LABEL_PREFIX="hepta-qwen4-text-v048:";
    public static final String MODEL_SHA="5812d42527eef0cda5d522c0d65a27bf31cd6b89b2257abcac78df829891da28";
    public static final String TEMPLATE_SHA="fa5c7fb06ab489f810663114f507c0473460162d89721c3b6b85081a1b65da4f";
    public static final String BUNDLE="/data/user/0/org.trillionnium.hepta.local/files/mobi048-qwen4-model/qwen4-text-v048-r1";
    public static final String SYSTEM="你是在手机本地运行的助手。请直接、简洁地回答用户指令。";
    public static final String USER="只输出 42。";
    private static final int OUTPUT_LIMIT=65536;

    public interface Engine {
        void init(String nativeDir);
        int load(String model, String experts, int budgetDecimalMb, int context);
        void setThinking(boolean enabled);
        int prepare();
        void resetPerformance();
        int system(String prompt);
        int user(String prompt, int maximumTokens);
        String next();
        double[] performance();
        boolean truncated();
        void cancel();
        void unload();
        void shutdown();
    }
    /** Only delegates methods already exported by the pinned official 048 JNI. */
    public static final class JniEngine implements Engine {
        private final LlamaEngine e;
        public JniEngine(LlamaEngine engine){if(engine==null)throw new IllegalArgumentException("engine");e=engine;}
        public void init(String d){e.init(d);}
        public int load(String m,String x,int b,int c){return e.load(m,x,b,c);}
        public void setThinking(boolean b){e.setEnableThinkingNative(b);}
        public int prepare(){return e.prepare();}
        public void resetPerformance(){e.resetPerformanceStatsNative();}
        public int system(String s){return e.processSystemPrompt(s);}
        public int user(String s,int n){return e.processUserPrompt(s,n);}
        public String next(){return e.generateNextToken();}
        public double[] performance(){return e.readPerformanceStatsNative();}
        public boolean truncated(){return e.wasContextTruncatedNative();}
        public void cancel(){e.nativeCancelGeneration();}
        public void unload(){e.unload();}
        public void shutdown(){e.shutdown();}
    }
    public interface LiveGate {
        /** Must call the real 138 identity/lease/cancel guard plus new memory guard. */
        void check(String stage)throws Exception;
    }
    public interface EvidenceIo {
        /** Real full43-file SHA/UID/stat/config admission; not a caller-filled success boolean. */
        void verifyPinnedBundleAndFreshSidecars(String nonce,byte[] expectedRuntime)throws Exception;
        /** Exact extracted template whose source GGUF fullSHA has just been verified. */
        byte[] readBoundGgufTemplate()throws Exception;
        /** Canonical bundle actually verified by the production IO adapter. */
        String verifiedBundleDirectory()throws Exception;
        /** Append raw chunks to this request's create-only output file, never rewrite/coerce. */
        void appendRaw(byte[] raw)throws Exception;
        void event(String stage,Object value)throws Exception;
        /** Read this run's newly created regular benchmark file, owned inode/nonce binding. */
        byte[] readOwnedBenchmark(String nonce)throws Exception;
        /** Fsync all own evidence before worker result publication. Never releases an App slot. */
        void finishEvidence()throws Exception;
    }
    public static final class Result {
        public final Map<String,Object> record;
        public final String raw;
        Result(Map<String,Object> r,String text){record=r;raw=text;}
        public boolean contentPassed(){return Boolean.TRUE.equals(record.get("text_content_contract_passed"));}
    }

    private final Engine engine;
    private final LiveGate gate;
    private final EvidenceIo io;
    private final AtomicBoolean used=new AtomicBoolean(false);
    public Qwen4TextSession(Engine e,LiveGate g,EvidenceIo o){
        if(e==null||g==null||o==null)throw new IllegalArgumentException("actual adapters required");
        engine=e;gate=g;io=o;
    }
    public Result run(String nonce,String installedNativeDir)throws Exception{
        need(nonce!=null&&nonce.matches("[0-9a-f]{32}"),"request nonce");
        need(installedNativeDir!=null&&installedNativeDir.startsWith("/data/app/")&&installedNativeDir.endsWith("/lib/arm64"),
             "installed directory syntax; actual identity must be checked by the App gate");
        need(used.compareAndSet(false,true),"one session invocation; system prompt must not be appended twice");
        boolean initialized=false,loaded=false,prepared=false,unloaded=false,shutdown=false,ended=false,passed=false;
        String error=null;StringBuilder raw=new StringBuilder();double[]perf=null;Boolean truncated=null;
        Map<String,Object> benchmark=null;int rawBytes=0,systemCalls=0;
        Integer loadReturn=null,prepareReturn=null;
        List<String>evidenceErrors=new ArrayList<String>();
        try{
            stage("before_bundle");io.verifyPinnedBundleAndFreshSidecars(nonce,runtimeConfig(nonce));
            byte[]template=io.readBoundGgufTemplate();
            String bundle=io.verifiedBundleDirectory();
            need(bundle!=null&&new java.io.File(bundle).isAbsolute()&&bundle.equals(new java.io.File(bundle).getCanonicalPath())
                &&bundle.endsWith("/"+Qwen4Files.BUNDLE_RELATIVE),"canonical verified bundle namespace");
            need(template!=null&&template.length==11670&&hash(template).equals(TEMPLATE_SHA),"bound actual GGUF template");
            io.event("template_evidence",map("source","gguf_embedded_metadata","sha256",TEMPLATE_SHA,
                "full_model_sha256",MODEL_SHA,"native_getter_used",false));
            stage("before_init");engine.init(installedNativeDir);initialized=true;io.event("init_return",null);
            stage("before_load");int rc=engine.load(bundle+"/models/qwen4-les-hexagon.gguf",bundle+"/experts-htp-tiled",
                BUDGET_DECIMAL_MB,CONTEXT);loadReturn=rc;loaded=rc==0;
            io.event("load_return",rc);need(rc==0,"native configuration return="+rc);
            engine.setThinking(false);stage("before_prepare");rc=engine.prepare();prepareReturn=rc;prepared=rc==0;
            io.event("prepare_return",rc);need(rc==0,"native prepare return="+rc);
            stage("before_system");engine.resetPerformance();systemCalls++;
            rc=engine.system(SYSTEM);io.event("system_return",rc);need(rc==0,"system return="+rc);
            stage("before_user");rc=engine.user(USER,MAX_TOKENS);io.event("user_return",rc);need(rc==0,"user return="+rc);
            for(int call=0;call<MAX_TOKENS+32;call++){
                stage("before_next");String chunk=engine.next();
                if(chunk==null){ended=true;break;}
                StrictJson.unicode(chunk);byte[]part=chunk.getBytes(StandardCharsets.UTF_8);
                need(rawBytes+part.length<=OUTPUT_LIMIT,"native output byte bound");
                io.appendRaw(part);raw.append(chunk);rawBytes+=part.length;
            }
            need(ended,"native fragment bound reached");
            perf=engine.performance();need(perf!=null&&perf.length==5,"native performance shape");
            for(double n:perf)need(!Double.isNaN(n)&&!Double.isInfinite(n),"native performance finite");
            truncated=engine.truncated();need(!truncated,"native context truncated");
            stage("before_benchmark");
            benchmark=verifyBenchmark(io.readOwnedBenchmark(nonce),nonce,raw.toString(),perf);
            passed=true;
        }catch(Throwable ex){
            error=ex.toString();quietEvent("session_error",error,evidenceErrors);
        }finally{
            // Same worker thread only. The App's direct-Process timeout handles a blocking JNI call.
            if(prepared&&error!=null)try{engine.cancel();quietEvent("cancel_return",null,evidenceErrors);}
                catch(Throwable ex){quietEvent("cancel_error",ex.toString(),evidenceErrors);}
            if(loaded)try{engine.unload();unloaded=true;quietEvent("unload_return",null,evidenceErrors);}
                catch(Throwable ex){if(error==null)error=ex.toString();quietEvent("unload_error",ex.toString(),evidenceErrors);}
            if(initialized)try{engine.shutdown();shutdown=true;quietEvent("shutdown_return",null,evidenceErrors);}
                catch(Throwable ex){if(error==null)error=ex.toString();quietEvent("shutdown_error",ex.toString(),evidenceErrors);}
        }
        if(error==null&&!evidenceErrors.isEmpty())error="evidence event publication failed: "+evidenceErrors.get(0);
        Map<String,Object>r=map("schema","hepta.mobi048.qwen4-text-worker-content.v1","request_id",nonce,
            "initialized",initialized,"load_config_accepted",loaded,"load_return_code",loadReturn,
            "prepared",prepared,"prepare_return_code",prepareReturn,
            "system_prompt_calls",systemCalls,"native_null_returned",ended,"raw_bytes",rawBytes,
            "raw_sha256",hash(raw.toString().getBytes(StandardCharsets.UTF_8)),
            "runtime_config_sha256",hash(runtimeConfig(nonce)),"template_sha256",TEMPLATE_SHA,
            "template_evidence_source","gguf_embedded_metadata","template_native_getter_used",false,
            "unload_returned",unloaded,"shutdown_returned",shutdown,"error",error,
            "text_content_contract_passed",passed&&error==null&&unloaded&&shutdown,
            "context_truncated_api_value",truncated,"tools_dispatch",false,"grammar_constrained",false,
            "hardware_backend_independently_verified",false,"process_exit_observed_by_worker",false,
            "app_slot_released_by_worker",false,"os_pdeathsig_claimed",false,
            "memory_budget_unit","decimal_MB","allocator_hard_cap_implemented",false);
        if(perf!=null){List<Double>p=new ArrayList<Double>();for(double v:perf)p.add(v);r.put("native_performance_raw",p);}
        r.put("native_performance_fields",Arrays.asList("prompt_ms","prompt_tokens","predicted_ms","predicted_tokens","vision_encode_ms"));
        r.put("benchmark_content",benchmark);r.put("evidence_event_errors",evidenceErrors);
        try{io.event("worker_content_terminal",r);}finally{io.finishEvidence();}
        return new Result(r,raw.toString());
    }
    private void quietEvent(String stage,Object value,List<String>errors){
        try{io.event(stage,value);}catch(Throwable ex){errors.add(stage+": "+ex.toString());}
    }
    private void stage(String s)throws Exception{gate.check(s);io.event(s,null);}
    static void need(boolean p,String why){if(!p)throw new IllegalStateException(why);}
    public static String hash(byte[]b)throws Exception{
        byte[]d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();
        for(byte v:d)s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();
    }
    static Map<String,Object>map(Object...a){Map<String,Object>m=new LinkedHashMap<String,Object>();
        for(int i=0;i<a.length;i+=2)m.put((String)a[i],a[i+1]);return m;}
    public static byte[]runtimeConfig(String nonce){
        need(nonce!=null&&nonce.matches("[0-9a-f]{32}"),"nonce");
        // TreeMap produces the same canonical field order as the independent Python contract.
        Map<String,Object>m=new java.util.TreeMap<String,Object>();
        m.putAll(map("label",LABEL_PREFIX+nonce,"dspark",true,"draft","Qwen4-35B-A3B-Dflash2-Q8_0.gguf",
            "speculative_type","dflash","draft_n_max",3,"batch",512,"ubatch",4,"bank",32,"cache_slots",8,
            "prefetch",0,"io_threads",4,"phase_reuse",true,"ready",1,"refresh",0,"eager_mmproj",false));
        return (StrictJson.write(m)+"\n").getBytes(StandardCharsets.UTF_8);
    }
    static double finiteNumber(Object n,String name){
        need(n instanceof BigDecimal,"native numeric "+name);double v=((BigDecimal)n).doubleValue();
        need(!Double.isNaN(v)&&!Double.isInfinite(v),"finite native numeric "+name);return v;
    }
    public static Map<String,Object>verifyBenchmark(byte[]bytes,String nonce,String raw,double[]perf)throws Exception{
        need(nonce!=null&&nonce.matches("[0-9a-f]{32}"),"benchmark nonce");
        need(bytes!=null&&bytes.length>0&&bytes.length<=131072,"benchmark bytes");
        String s=new String(bytes,StandardCharsets.UTF_8);
        need(Arrays.equals(s.getBytes(StandardCharsets.UTF_8),bytes),"benchmark strict UTF8");
        need(s.endsWith("\n")&&s.indexOf('\n')==s.length()-1,"one complete fresh benchmark line");
        Map<String,Object>m=StrictJson.object(s);
        need(m.keySet().equals(new HashSet<String>(Arrays.asList("vision_htp","dspark","label","images","wall_ms","ttft_ms","timings","response"))),"benchmark keys");
        need((LABEL_PREFIX+nonce).equals(m.get("label")),"benchmark request label");
        need(Boolean.TRUE.equals(m.get("dspark")),"native draft fallback or unknown speculative state");
        need(m.get("vision_htp") instanceof Boolean,"vision flag type");
        double images=finiteNumber(m.get("images"),"images"),wall=finiteNumber(m.get("wall_ms"),"wall"),
               first=finiteNumber(m.get("ttft_ms"),"ttft");
        need(images==0&&wall>=1&&wall<=240000&&Math.rint(wall)==wall&&first>=0&&first<=wall&&Math.rint(first)==first,"native time/image bounds");
        need(raw.trim().equals("42")&&raw.equals(m.get("response")),"fixed text/raw response contract");
        need(m.get("timings") instanceof Map,"native timing object");
        need(perf!=null&&perf.length==5,"JNI perf shape");
        for(double n:perf)need(Double.isFinite(n),"JNI perf finite");
        @SuppressWarnings("unchecked") Map<String,Object>t=(Map<String,Object>)m.get("timings");
        String[]keys={"prompt_ms","prompt_n","predicted_ms","predicted_n"};
        for(int i=0;i<4;i++){double v=finiteNumber(t.get(keys[i]),keys[i]);
            need(v>0&&Double.isFinite(perf[i])&&Math.abs(v-perf[i])<=Math.max(1e-3,Math.abs(v)*1e-6),"native/JNI timing mismatch");}
        need(Math.rint(perf[1])==perf[1]&&perf[1]>=1&&perf[1]<CONTEXT&&Math.rint(perf[3])==perf[3]&&perf[3]>=1&&perf[3]<=MAX_TOKENS,"native token bounds");
        return map("raw_record_sha256",hash(bytes),"label",m.get("label"),"actual_recorded_dspark",true,
            "record",m,"owner_inode_proven_by_parser",false,"physical_NPU_count_proven",false);
    }
}

