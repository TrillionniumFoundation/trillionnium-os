package org.trillionnium.hepta.local;

import static org.trillionnium.hepta.local.ResidentBindingHost.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Actual candidate Adapter admission with real host child/pipe retirement.
 * Android ownership/currentness and prior successful SDK acceptance are the
 * existing explicit host ports. No SDK execution, phone I/O, or peak-RAM claim.
 */
public final class ResidentMemoryHost {
    static int cases,checks;static String current;
    static final List<Map<String,Object>> results=new ArrayList<>();
    static long observedAvailable;static Path report;
    interface Work {void run()throws Exception;}
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(current+": "+why);}
    static void one(String name,Work body)throws Exception{
        current=name;body.run();cases++;Map<String,Object> r=new LinkedHashMap<>();r.put("case",name);r.put("passed",true);results.add(r);
    }
    static void rejected(Work body,String fragment)throws Exception{
        try{body.run();}catch(Throwable failure){
            failure=root(failure);check(failure instanceof Exception,"production exception required");
            check(String.valueOf(failure.getMessage()).contains(fragment),"expected "+fragment+" got "+failure);return;
        }throw new AssertionError(current+": expected refusal");
    }
    static MemoryAvailability memory(long available,boolean low){
        return MemoryAvailability.fromText(available,15913943040L,low,
                "MemTotal: 15540960 kB\nMemAvailable: "+(available/1024)+" kB\n");
    }
    static final class Fixture implements AutoCloseable {
        final CalendarInitialAdmissionActualReplay.Fixture original;
        final EngineTask e;final NativeAppSession.CalendarOffer offer;
        final DecisionGrammar grammar;final LocalInference.CurrentFrame image;
        final Object first,round;
        Fixture(boolean warm)throws Exception{
            original=new CalendarInitialAdmissionActualReplay.Fixture();
            e=new EngineTask(CalendarInitialAdmissionActualReplay.TASK);
            LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
            // Same authored initial Engine/Android setup as the original binding
            // fixture, before any request is constructed or child is launched.
            put(e,"config",config);put(e.adapter,"configuration",config);
            put(e.adapter,"visualProfile",VlmResultContract.LFM3_VL_2B);
            put(e.engine,"runtime",create(type("LocalModelEngine$RuntimeGeneration"),config,null,null,null));
            NativeCalendarDateEnvelope source=NativeCalendarDateEnvelope.capture(
                    CalendarInitialAdmissionActualReplay.goal,original.facts,original.image,
                    CalendarInitialAdmissionActualReplay.profile,config,original.clock);
            offer=original.session.offerCalendarDate(source,e.adapter,original.clock,original.deadline);
            grammar=offer.grammar();image=source.modelImage();
            LocalInference.Callback callback=new LocalInference.Callback(){
                public void onSuccess(String text,String id){}public void onFailure(String why,boolean known){}
            };
            first=e.round(image,grammar,callback,60000);
            if(!warm){round=first;put(e.task,"current",round);return;}
            Path runner=e.dir.resolve("never-executed-owned-generation-helper");privateWrite(runner,bytes("host fixture; never executable"));
            OwnedGenerationScope scope=new OwnedGenerationScope(e.files.toFile(),runner.toFile(),e.lease.workerGeneration(),e.lease.taskId,e.lease.scopeToken());
            put(e.task,"residentScope",scope);e.launch(first,4);put(first,"scope",scope);
            e.retire(first,"host-authored previously accepted model output");
            Path directory=((File)read(first,"directory")).toPath();
            Map<String,Object> inputs=map(read(first,"inputStamps")),sidecars=map(read(first,"sidecarStamps"));
            for(String name:new String[]{"request.json","owner.json"})inputs.put(name,e.stamp(directory.resolve(name),bytes("{\"authored_prior_accepted_input\":true}\n")));
            sidecars.put("native-result.json",e.stamp(directory.resolve("native-result.json"),bytes("{\"authored_prior_sdk_contract_acceptance\":true}\n")));
            Object parent=read(first,"parent");long child=e.process.pid();
            long childStart=WorkerGenerationProof.procStart(Files.readAllBytes(Paths.get("/proc/"+child+"/stat")),child);
            String wire="hepta.worker-generation.v1\ntask_id="+e.lease.taskId+"\nworker_generation="+e.lease.workerGeneration()
                    +"\nscope_token="+e.lease.scopeToken()+"\napp_uid="+read(parent,"uid")+"\napp_pid="+read(parent,"pid")
                    +"\napp_start_ticks="+read(parent,"start")+"\nleader_pid="+child+"\nleader_start_ticks="+childStart
                    +"\npgid="+child+"\nboot_id="+read(parent,"boot")+"\n";
            byte[] identity=bytes(wire);
            inputs.put("worker-generation.identity",e.stamp(e.generationDir().resolve("worker-generation.identity"),identity));
            put(first,"identity",WorkerGenerationProof.identity(identity,(WorkerGenerationProof.Expected)
                    call(parent,"expected",e.lease.taskId,e.lease.workerGeneration(),e.lease.scopeToken())));
            round=e.round(image,grammar,callback,60000);put(round,"process",e.process);put(round,"parent",parent);
            put(round,"scope",scope);put(e.task,"current",round);
        }
        void admit(MemoryAvailability sample)throws Exception{call(e.adapter,"admitMemory",round,"host_current_request",sample);}
        Map<String,Object> audit()throws Exception{return map(read(round,"audit"));}
        public void close()throws Exception{offer.close();e.close();}
    }
    public static void main(String[] args)throws Exception{
        ResidentBindingHost.PYTHON=args[0];ResidentBindingHost.HELPER=args[1];ResidentBindingHost.OUT=Paths.get(args[2]);
        Files.createDirectories(ResidentBindingHost.OUT);
        CalendarInitialAdmissionActualReplay.originals=Paths.get(args[3]);
        CalendarInitialAdmissionActualReplay.work=Files.createDirectory(ResidentBindingHost.OUT.resolve("archived-frame-ports"));
        CalendarInitialAdmissionActualReplay.load(Paths.get(args[4]));report=Paths.get(args[5]);
        Map<String,Object> actual=VlmResultContract.jsonObject(Files.readAllBytes(Paths.get(args[6])));
        observedAvailable=((Number)actual.get("available_memory_before_bytes")).longValue();
        check(observedAvailable==4197625856L&&Boolean.TRUE.equals(actual.get("available_memory_before_measurement_valid"))
                &&Boolean.FALSE.equals(actual.get("available_memory_before_low_memory")),"exact current failed measurement");
        boolean passed=false;
        try{
            one("same real measurement still refuses original cold launch",()->{try(Fixture f=new Fixture(false)){
                rejected(()->f.admit(memory(observedAvailable,false)),"available physical memory below");
                check(((Number)f.audit().get("minimum_available_memory_bytes")).longValue()==(4L<<30),"cold floor unchanged");
            }});
            one("same live retired child admits a fresh bounded request with actual failed measurement",()->{try(Fixture f=new Fixture(true)){
                f.admit(memory(observedAvailable,false));Map<String,Object> a=f.audit();
                check(((Number)a.get("available_memory_host_current_request_bytes")).longValue()==observedAvailable,"measurement unchanged");
                check(((Number)a.get("minimum_available_memory_bytes")).longValue()==(3L<<30),"warm reserve 3 GiB");
                check(((Number)a.get("resident_memory_credited_as_available_bytes")).longValue()==0,"no invented memory credit");
                check(f.e.process.isAlive()&&f.e.held(),"original live child and model slot retained");
            }});
            one("warm reserve exact edge and below edge",()->{try(Fixture f=new Fixture(true)){
                f.admit(memory(3L<<30,false));rejected(()->f.admit(memory((3L<<30)-1024,false)),"available physical memory below");
            }});
            one("lowMemory remains unconditional refusal",()->{try(Fixture f=new Fixture(true)){
                rejected(()->f.admit(memory(8L<<30,true)),"系统报告低内存");
            }});
            one("invalid kernel measurement remains unconditional refusal",()->{try(Fixture f=new Fixture(true)){
                rejected(()->f.admit(MemoryAvailability.fromText(8L<<30,15913943040L,false,"MemTotal: 15540960 kB\nMemAvailable: nope kB\n")),"测量无效");
            }});
            one("missing preceding private retirement refuses despite abundant memory",()->{try(Fixture f=new Fixture(true)){
                put(f.first,"retirement",null);rejected(()->f.admit(memory(8L<<30,false)),"unchanged successful original requests");
            }});
            one("same-valued replacement runtime is a foreign configuration",()->{try(Fixture f=new Fixture(true)){
                LocalRuntimeConfig other=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
                put(f.e.engine,"runtime",create(type("LocalModelEngine$RuntimeGeneration"),other,null,null,null));
                rejected(()->f.admit(memory(8L<<30,false)),"same pinned LFM3 runtime");
            }});
            one("dead original child cannot grant warm headroom",()->{try(Fixture f=new Fixture(true)){
                f.e.process.destroy();f.e.process.waitFor();rejected(()->f.admit(memory(8L<<30,false)),"original current owned child");
            }});
            one("foreign Process object cannot grant warm headroom",()->{try(Fixture f=new Fixture(true)){
                put(f.round,"process",null);rejected(()->f.admit(memory(8L<<30,false)),"original current owned child");
            }});
            one("same PID with changed start identity refuses",()->{try(Fixture f=new Fixture(true)){
                Object identity=read(f.first,"identity");put(identity,"leaderStart",((Number)read(identity,"leaderStart")).longValue()+1);
                rejected(()->f.admit(memory(8L<<30,false)),"worker PID/start identity changed");
            }});
            one("missing original generation scope refuses",()->{try(Fixture f=new Fixture(true)){
                put(f.e.task,"residentScope",null);put(f.round,"scope",null);
                rejected(()->f.admit(memory(8L<<30,false)),"original current owned child");
            }});
            one("changed prior native original refuses",()->{try(Fixture f=new Fixture(true)){
                Path nativeResult=((File)read(f.first,"directory")).toPath().resolve("native-result.json");
                Files.write(nativeResult,bytes("{}"),StandardOpenOption.TRUNCATE_EXISTING);
                rejected(()->f.admit(memory(8L<<30,false)),"private evidence changed");
            }});
            one("cancelled current task refuses",()->{try(Fixture f=new Fixture(true)){
                f.e.lease.cancel();rejected(()->f.admit(memory(8L<<30,false)),"visual task no longer current");
            }});
            one("larger raw image retains cold headroom",()->{try(Fixture f=new Fixture(true)){
                LocalInference.CurrentFrame q=f.image;
                LocalInference.CurrentFrame large=new LocalInference.CurrentFrame(q.image,q.taskId,q.ownerSha256,q.observationId,q.backgroundGeneration,
                        q.packageName,q.imageSha256,q.width,q.height+1,q.displayId,q.windowId,q.rotation,q.capturedElapsedMillis,q.taskOwnerEvidence(),()->{});
                put(f.round,"frame",large);rejected(()->f.admit(memory(observedAvailable,false)),"available physical memory below");
                check(((Number)f.audit().get("minimum_available_memory_bytes")).longValue()==(4L<<30),"larger image uses cold reserve");
            }});
            one("output budget compares fixed capacity rather than previous generated length",()->{try(Fixture f=new Fixture(true)){
                put(f.first,"maximumTokens",16);f.admit(memory(observedAvailable,false));
                check(((Number)f.audit().get("resident_memory_capacity_output_tokens")).intValue()==256,"fixed native capacity");
                put(f.round,"maximumTokens",257);rejected(()->f.admit(memory(8L<<30,false)),"output exceeds the pinned native capacity");
            }});
            one("other visual profile retains its original floor",()->{try(Fixture f=new Fixture(false)){
                LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false);
                put(f.e.adapter,"configuration",config);rejected(()->f.admit(memory(5L<<30,false)),"available physical memory below");
                check(((Number)f.audit().get("minimum_available_memory_bytes")).longValue()==(6L<<30),"other profile unchanged");
            }});
            check(android.system.Os.openCount()==0,"all host private descriptors closed");passed=true;
        }finally{
            Map<String,Object> r=new LinkedHashMap<>();r.put("schema","hepta.vlm.resident-memory-host.v1");r.put("passed",passed);
            r.put("cases",cases);r.put("checks",checks);r.put("last_case",current);r.put("results",results);
            r.put("observed_original_available_bytes",observedAvailable);r.put("actual_candidate_adapter_admission",true);
            r.put("actual_host_child_and_retirement",true);r.put("phone_operations",0);r.put("sdk_inference",false);
            r.put("peak_memory_qualification",false);r.put("authored_ports",Arrays.asList("Android identity/currentness and initial engine setup",
                    "previous successful SDK acceptance state and sealed fixture inputs","OS memory measurements supplied as explicit host cases"));
            Files.write(report,json(r),StandardOpenOption.CREATE_NEW);System.out.println(new String(json(r),StandardCharsets.UTF_8));
        }
    }
}
