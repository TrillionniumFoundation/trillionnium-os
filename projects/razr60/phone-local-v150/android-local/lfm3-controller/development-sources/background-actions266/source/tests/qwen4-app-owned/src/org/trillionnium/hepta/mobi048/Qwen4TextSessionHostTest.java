package org.trillionnium.hepta.mobi048;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class Qwen4TextSessionHostTest {
    static final String ID="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    static final String NATIVE="/data/app/fixture/base/lib/arm64";
    static byte[] template;
    static int checks;
    static final List<String>names=new ArrayList<String>();
    static void ok(boolean value,String name){if(!value)throw new AssertionError(name);checks++;names.add(name);}
    interface Op {void run()throws Exception;}
    static void reject(String name,Op op)throws Exception{try{op.run();}catch(Exception ex){ok(true,name);return;}throw new AssertionError(name);}
    static byte[] b(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static Map<String,Object> record(boolean dspark){
        return Qwen4TextSession.map("vision_htp",true,"dspark",dspark,
            "label",Qwen4TextSession.LABEL_PREFIX+ID,"images",0,"wall_ms",160,"ttft_ms",110,
            "timings",Qwen4TextSession.map("prompt_ms",100.0,"prompt_n",37,"predicted_ms",50.0,"predicted_n",2),
            "response","42");
    }
    static final class Fake implements Qwen4TextSession.Engine {
        final List<String> calls=new ArrayList<String>();int next,systemCalls;
        int loadCode,prepareCode,userCode;boolean truncate,forever,huge,unloadError,shutdownError;
        public void init(String dir){calls.add("init");if(!dir.equals(NATIVE))throw new AssertionError("native directory");}
        public int load(String model,String experts,int budget,int context){
            calls.add("load");if(!model.equals(Qwen4TextSession.BUNDLE+"/models/qwen4-les-hexagon.gguf")
                ||!experts.equals(Qwen4TextSession.BUNDLE+"/experts-htp-tiled")||budget!=5200||context!=4096)
                throw new AssertionError("exact MoE JNI fields");
            return loadCode;
        }
        public void setThinking(boolean enabled){calls.add("thinking");if(enabled)throw new AssertionError("thinking enabled");}
        public int prepare(){calls.add("prepare");return prepareCode;}
        public void resetPerformance(){calls.add("reset_performance");}
        public int system(String prompt){calls.add("system");systemCalls++;if(!prompt.equals(Qwen4TextSession.SYSTEM))throw new AssertionError("system bytes");return 0;}
        public int user(String prompt,int tokens){calls.add("user");if(!prompt.equals(Qwen4TextSession.USER)||tokens!=128)throw new AssertionError("user/max");return userCode;}
        public String next(){calls.add("next");next++;if(forever)return "";if(huge)return new String(new char[65537]).replace('\0','x');return next==1?"4":next==2?"2":null;}
        public double[]performance(){return new double[]{100,37,50,2,0};}
        public boolean truncated(){return truncate;}
        public void cancel(){calls.add("cancel");}
        public void unload(){calls.add("unload");if(unloadError)throw new IllegalStateException("synthetic unload failure");}
        public void shutdown(){calls.add("shutdown");if(shutdownError)throw new IllegalStateException("synthetic shutdown failure");}
    }
    static final class Io implements Qwen4TextSession.EvidenceIo {
        boolean rejectBundle,badTemplate,dspark=true,wrongLabel,finishFailure;int rawBytes,finishes,bundleChecks;
        String eventFailure="";
        final List<String>events=new ArrayList<String>();
        public void verifyPinnedBundleAndFreshSidecars(String nonce,byte[]cfg)throws Exception{
            bundleChecks++;if(rejectBundle)throw new IllegalStateException("synthetic unknown sidecar");
            if(!nonce.equals(ID)||!Arrays.equals(cfg,Qwen4TextSession.runtimeConfig(ID)))throw new AssertionError("request config binding");
        }
        public String verifiedBundleDirectory()throws Exception{return new java.io.File(Qwen4TextSession.BUNDLE).getCanonicalPath();}
        public byte[]readBoundGgufTemplate(){return badTemplate?b("not a template"):template.clone();}
        public void appendRaw(byte[]raw){rawBytes+=raw.length;}
        public void event(String name,Object value){events.add(name);if(name.equals(eventFailure))throw new IllegalStateException("synthetic evidence write failure");}
        public byte[]readOwnedBenchmark(String nonce){Map<String,Object>r=record(dspark);if(wrongLabel)r.put("label",Qwen4TextSession.LABEL_PREFIX+"bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb");return b(StrictJson.write(r)+"\n");}
        public void finishEvidence(){finishes++;if(finishFailure)throw new IllegalStateException("synthetic fsync failure");}
    }
    static Qwen4TextSession session(Fake f,Io io,String cancelStage){
        return new Qwen4TextSession(f,stage->{if(stage.equals(cancelStage))throw new IllegalStateException("synthetic cancelled guard");},io);
    }
    static void clean(Qwen4TextSession.Result r,Fake f,String name){
        ok(Boolean.TRUE.equals(r.record.get("unload_returned"))&&Boolean.TRUE.equals(r.record.get("shutdown_returned")),name+" observed native calls");
        ok(f.calls.indexOf("unload")<f.calls.indexOf("shutdown"),name+" cleanup order");
        ok(Boolean.FALSE.equals(r.record.get("process_exit_observed_by_worker"))&&Boolean.FALSE.equals(r.record.get("app_slot_released_by_worker")),name+" no Process or slot claim");
    }
    public static void main(String[]args)throws Exception{
        template=Files.readAllBytes(Paths.get(args[0]));
        ok(Qwen4TextSession.hash(template).equals(Qwen4TextSession.TEMPLATE_SHA),"actual extracted GGUF template SHA");
        byte[]pycfg=Files.readAllBytes(Paths.get(args[1]));
        ok(Arrays.equals(pycfg,Qwen4TextSession.runtimeConfig(ID)),"Python/Java canonical runtime bytes identical");
        Fake f=new Fake();Io io=new Io();Qwen4TextSession s=session(f,io,"");
        Qwen4TextSession.Result r=s.run(ID,NATIVE);
        ok(r.contentPassed()&&r.raw.equals("42")&&io.rawBytes==2,"strict text result and raw bytes");
        ok(f.systemCalls==1&&f.calls.indexOf("system")<f.calls.indexOf("user"),"system exactly once before user");
        ok(io.events.indexOf("template_evidence")<io.events.indexOf("before_init"),"bound template precedes native init");
        ok(Boolean.FALSE.equals(r.record.get("template_native_getter_used")),"no fake MoE chatTemplateNative result");
        clean(r,f,"successful content");
        ok(Boolean.FALSE.equals(r.record.get("hardware_backend_independently_verified")),"no HTP claim from synthetic JNI");
        int count=f.calls.size();reject("same session cannot append second system",()->s.run(ID,NATIVE));
        ok(f.calls.size()==count,"repeat rejected before native calls");
        for(String point:new String[]{"before_bundle","before_init","before_load","before_prepare","before_system","before_user","before_next","before_benchmark"}){
            Fake e=new Fake();Io o=new Io();Qwen4TextSession.Result z=session(e,o,point).run(ID,NATIVE);
            ok(!z.contentPassed()&&z.record.get("error")!=null,"cancel gate "+point);
            if(Boolean.TRUE.equals(z.record.get("load_config_accepted")))clean(z,e,"cancel "+point);
            else ok(!e.calls.contains("unload"),"no unload of unaccepted model "+point);
        }
        Fake p=new Fake();p.prepareCode=1;Io pi=new Io();Qwen4TextSession.Result pr=session(p,pi,"").run(ID,NATIVE);
        ok(!pr.contentPassed()&&!p.calls.contains("system"),"prepare failure prevents prompts");clean(pr,p,"prepare failure");
        Fake l=new Fake();l.loadCode=4;Qwen4TextSession.Result lr=session(l,new Io(),"").run(ID,NATIVE);
        ok(!lr.contentPassed()&&!l.calls.contains("prepare")&&!l.calls.contains("unload")&&l.calls.contains("shutdown"),"configuration error shutdown without fake loaded");
        Fake d=new Fake();Io di=new Io();di.dspark=false;Qwen4TextSession.Result dr=session(d,di,"").run(ID,NATIVE);
        ok(!dr.contentPassed()&&dr.raw.equals("42")&&String.valueOf(dr.record.get("error")).contains("fallback"),"actual false dspark retained as failure despite text42");clean(dr,d,"draft fallback");
        Fake w=new Fake();Io wi=new Io();wi.wrongLabel=true;Qwen4TextSession.Result wr=session(w,wi,"").run(ID,NATIVE);
        ok(!wr.contentPassed(),"different request benchmark refused");clean(wr,w,"wrong benchmark");
        Fake t=new Fake();t.truncate=true;Qwen4TextSession.Result tr=session(t,new Io(),"").run(ID,NATIVE);
        ok(!tr.contentPassed(),"native truncation refused");clean(tr,t,"truncation");
        Fake u=new Fake();u.unloadError=true;Qwen4TextSession.Result ur=session(u,new Io(),"").run(ID,NATIVE);
        ok(!ur.contentPassed()&&u.calls.contains("shutdown")&&!Boolean.TRUE.equals(ur.record.get("unload_returned")),"unload throw still attempts shutdown and cannot pass");
        Fake h=new Fake();h.shutdownError=true;Qwen4TextSession.Result hr=session(h,new Io(),"").run(ID,NATIVE);
        ok(!hr.contentPassed()&&!Boolean.TRUE.equals(hr.record.get("shutdown_returned")),"shutdown throw cannot pass");
        Fake z=new Fake();z.forever=true;Qwen4TextSession.Result zr=session(z,new Io(),"").run(ID,NATIVE);
        ok(!zr.contentPassed()&&z.next==160,"empty fragment loop is bounded");clean(zr,z,"fragment bound");
        Fake big=new Fake();big.huge=true;Io bi=new Io();Qwen4TextSession.Result br=session(big,bi,"").run(ID,NATIVE);
        ok(!br.contentPassed()&&bi.rawBytes==0,"oversized first native chunk not silently truncated");clean(br,big,"output cap");
        Fake e=new Fake();Io ei=new Io();ei.rejectBundle=true;Qwen4TextSession.Result er=session(e,ei,"").run(ID,NATIVE);
        ok(!er.contentPassed()&&e.calls.isEmpty(),"unknown sidecar/bundle refuses all native calls");
        Fake bt=new Fake();Io bti=new Io();bti.badTemplate=true;Qwen4TextSession.Result btr=session(bt,bti,"").run(ID,NATIVE);
        ok(!btr.contentPassed()&&bt.calls.isEmpty(),"wrong template prevents all native calls");
        reject("invalid nonce",()->session(new Fake(),new Io(),"").run("../bad",NATIVE));
        reject("uninstalled native directory",()->session(new Fake(),new Io(),"").run(ID,"/data/local/tmp/so"));
        byte[]ben=b(StrictJson.write(record(true))+"\n");
        reject("two records cannot merge",()->Qwen4TextSession.verifyBenchmark(b(new String(ben,StandardCharsets.UTF_8)+new String(ben,StandardCharsets.UTF_8)),ID,"42",new double[]{100,37,50,2,0}));
        reject("lone surrogate raw refused",()->Qwen4TextSession.verifyBenchmark(ben,ID,"\ud800",new double[]{100,37,50,2,0}));
        reject("nonfinite fifth perf field",()->Qwen4TextSession.verifyBenchmark(ben,ID,"42",new double[]{100,37,50,2,Double.NaN}));
        for(String stage:new String[]{"session_error","cancel_return","unload_return","shutdown_return"}){
            Fake ne=new Fake();Io ni=new Io();ni.eventFailure=stage;
            String cancelled=(stage.equals("session_error")||stage.equals("cancel_return"))?"before_next":"";
            Qwen4TextSession.Result nr=session(ne,ni,cancelled).run(ID,NATIVE);
            ok(!nr.contentPassed()&&ne.calls.contains("shutdown"),"evidence failure still attempts all cleanup "+stage);
            ok(Boolean.FALSE.equals(nr.record.get("app_slot_released_by_worker")),"evidence failure never releases slot "+stage);
        }
        for(String stage:new String[]{"load_return","prepare_return"}){
            Fake ne=new Fake();Io ni=new Io();ni.eventFailure=stage;
            Qwen4TextSession.Result nr=session(ne,ni,"").run(ID,NATIVE);
            ok(!nr.contentPassed()&&Boolean.TRUE.equals(nr.record.get("load_config_accepted")),"native success flag precedes evidence "+stage);
            clean(nr,ne,"native return event failure "+stage);
            if(stage.equals("prepare_return"))ok(ne.calls.contains("cancel")&&Boolean.TRUE.equals(nr.record.get("prepared")),"prepared event failure attempts cancel");
            else ok(!ne.calls.contains("prepare")&&!ne.calls.contains("cancel"),"load event failure stops before prepare");
        }
        Fake te=new Fake();Io ti=new Io();ti.eventFailure="worker_content_terminal";
        reject("terminal event failure cannot return success",()->session(te,ti,"").run(ID,NATIVE));
        ok(ti.finishes==1&&te.calls.contains("shutdown"),"terminal event failure still fsyncs after cleanup");
        Fake fe=new Fake();Io fi=new Io();fi.finishFailure=true;
        reject("fsync failure cannot return success",()->session(fe,fi,"").run(ID,NATIVE));
        ok(fe.calls.contains("shutdown"),"fsync failure occurs after cleanup attempts");
        Map<String,Object>report=Qwen4TextSession.map("passed",true,"checks",checks,"names",names,
            "native_execution",false,"android_identity_or_actual_Process_exit_tested",false,"phone_actions",0,
            "scope","Host fake-JNI control flow, exact real template bytes and independent runtime profile contract");
        Files.write(Paths.get(args[2]),b(StrictJson.write(report)+"\n"));
        System.out.println(StrictJson.write(Qwen4TextSession.map("passed",true,"checks",checks,"phone_actions",0)));
    }
}

