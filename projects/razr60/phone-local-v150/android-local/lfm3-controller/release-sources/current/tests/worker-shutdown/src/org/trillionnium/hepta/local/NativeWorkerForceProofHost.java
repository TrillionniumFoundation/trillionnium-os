package org.trillionnium.hepta.local;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import org.json.JSONObject;

public final class NativeWorkerForceProofHost {
    static final String TASK="22222222222222222222222222222222",GEN="11111111111111111111111111111111";
    static final String TOKEN="33333333333333333333333333333333",NONCE="44444444444444444444444444444444";
    static final String BOOT="01234567-89ab-cdef-0123-456789abcdef";
    static final long SUBMITTED=1000000000L,DEADLINE=3000000000L,ORIGINAL=9000000000L;
    static int cases,checks;
    static void need(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static WorkerGenerationProof.Expected expected()throws Exception{
        return new WorkerGenerationProof.Expected(TASK,GEN,TOKEN,BOOT,10123,120,100);
    }
    static WorkerGenerationProof.Identity identity()throws Exception{
        String raw="hepta.worker-generation.v1\ntask_id="+TASK+"\nworker_generation="+GEN+"\nscope_token="+TOKEN
                +"\napp_uid=10123\napp_pid=120\napp_start_ticks=100\nleader_pid=121\nleader_start_ticks=110\npgid=121\nboot_id="+BOOT+"\n";
        return WorkerGenerationProof.identity(raw.getBytes(StandardCharsets.US_ASCII),expected());
    }
    static JSONObject receipt(WorkerGenerationProof.Identity id)throws Exception{
        JSONObject r=new JSONObject();
        r.put("schema","hepta.worker-leader.force.v1");r.put("task_id",TASK);r.put("worker_generation",GEN);
        r.put("scope_token",TOKEN);r.put("boot_id",BOOT);r.put("identity_sha256",id.sha256);r.put("force_nonce",NONCE);
        r.put("app_uid",10123);r.put("app_pid",120);r.put("app_start_ticks",100);
        r.put("leader_pid",121);r.put("leader_start_ticks",110);r.put("pgid",121);
        r.put("helper_pid",122);r.put("helper_uid",10123);r.put("helper_parent_pid",120);
        r.put("helper_start_ticks",120);r.put("helper_pgid",120);
        r.put("started_monotonic_ns",SUBMITTED+1);r.put("deadline_monotonic_ns",DEADLINE);
        r.put("ended_monotonic_ns",SUBMITTED+1000);
        r.put("signal",9);r.put("signal_errno",0);r.put("error","none");
        for(String key:new String[]{"signal_attempted","held_proc_fd_used","pidfd_supported","intent_created","intent_durable"})r.put(key,true);
        for(String key:new String[]{"numeric_pid_signal_used","group_signal_used","sdk_called","worker_started","process_exit_observed","cleanup_known"})r.put(key,false);
        return r;
    }
    static boolean validate(WorkerGenerationProof.Identity id,JSONObject r)throws Exception{
        return OwnedNativeForce.validate(id,NONCE,SUBMITTED,DEADLINE,ORIGINAL,r);
    }
    static void mutation(WorkerGenerationProof.Identity id,String key,Object value)throws Exception{
        JSONObject r=receipt(id);r.put(key,value);boolean refused=false;
        try{validate(id,r);}catch(IOException expected){refused=true;}
        need(refused,"must refuse "+key+"="+value);cases++;
    }
    static void origins(String force,String support)throws Exception{
        for(Class<?> type:new Class<?>[]{OwnedNativeForce.class,OwnedWorkerCancellation.class}){
            String actual=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
            need(actual.equals(force),"fixed production origin "+type.getName());
        }
        String actual=Paths.get(WorkerGenerationProof.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        need(actual.equals(support),"fixed identity proof origin");cases++;
    }
    static void bindingReuse()throws Exception{
        OwnedWorkerForceHost.Clock clock=new OwnedWorkerForceHost.Clock();
        OwnedWorkerForceHost.TermOnlyProcess process=new OwnedWorkerForceHost.TermOnlyProcess(clock);
        OwnedWorkerCancellation cancellation=OwnedWorkerCancellation.forWarmNpu(GEN,TASK,clock);
        OwnedNativeForce nativeForce=new OwnedNativeForce(expected(),new File("/fixture/files"),new File("/fixture/files/runs/"+GEN),
                new File("/fixture/files/runs/"+GEN+"/worker-generation.identity"),new File("/fixture/native"));
        nativeForce.bindTo(cancellation);
        cancellation.attach(process,GEN,TASK);
        nativeForce.bindTo(cancellation);nativeForce.bindTo(cancellation);
        need(process.terms==0&&!cancellation.isCancellationRequested(),"warm environment rebinding has no process effects");
        OwnedWorkerCancellation other=OwnedWorkerCancellation.forWarmNpu(GEN,TASK,clock);
        boolean refused=false;try{nativeForce.bindTo(other);}catch(IllegalArgumentException expected){refused=true;}
        need(refused,"same IDs with another cancellation object cannot replace live owner");
        need(!nativeForce.evidence().getBoolean("attempted")&&!nativeForce.evidence().getBoolean("helper_currently_alive"),
                "environment setup never starts helper");
        cases++;
    }
    public static void main(String[] args)throws Exception{
        need(args.length==2,"production origin arguments");origins(args[0],args[1]);
        WorkerGenerationProof.Identity id=identity();
        need(validate(id,receipt(id)),"complete native signal receipt accepted");cases++;
        JSONObject gone=receipt(id);gone.put("signal_errno",3);gone.put("error","leader_gone_on_held_fd");
        need(!validate(id,gone),"ESRCH reports no delivered SIGKILL");cases++;
        Object[][] mutations={
            {"task_id",GEN},{"worker_generation",TASK},{"scope_token",NONCE},{"boot_id","11234567-89ab-cdef-0123-456789abcdef"},
            {"identity_sha256",new String(new char[64]).replace('\0','0')},{"force_nonce",TOKEN},
            {"app_uid",10124},{"app_pid",119},{"app_start_ticks",99},{"leader_pid",123},{"leader_start_ticks",111},
            {"pgid",120},{"helper_pid",121},{"helper_uid",0},{"helper_parent_pid",1},{"helper_start_ticks",109},{"helper_pgid",121},
            {"started_monotonic_ns",SUBMITTED-1},{"deadline_monotonic_ns",DEADLINE+1},{"ended_monotonic_ns",DEADLINE+1},
            {"signal",15},{"signal_attempted",false},{"held_proc_fd_used",false},{"pidfd_supported",false},
            {"intent_created",false},{"intent_durable",false},{"numeric_pid_signal_used",true},{"group_signal_used",true},
            {"sdk_called",true},{"worker_started",true},{"process_exit_observed",true},{"cleanup_known",true},
            {"signal_errno",1},{"signal_errno","0"},{"error","pidfd_signal_failed"}};
        for(Object[] mutation:mutations)mutation(id,(String)mutation[0],mutation[1]);
        boolean refused=false;
        try{OwnedNativeForce.validate(id,NONCE,SUBMITTED,DEADLINE,DEADLINE+499999999L,receipt(id));}
        catch(IOException expected){refused=true;}
        need(refused,"helper cannot consume reserved original exit observation time");cases++;
        bindingReuse();
        System.out.println("{\"passed\":true,\"cases\":"+cases+",\"checks\":"+checks+",\"phone_operations\":0,\"real_native_signals\":0}");
    }
}
