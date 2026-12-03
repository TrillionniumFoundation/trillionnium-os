package org.trillionnium.hepta.inferenceprobe;

import android.system.ErrnoException;
import android.system.OsConstants;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Deterministic tests of production helpers. The two Android errno classes and
 * Process objects are explicit host ports; no OS process or device is started. */
public final class ProbeInitializationExitHostTest {
    private static int cases, assertions;
    private static final int PID=15477;
    private static MissingProcExit.Failure failure(String name,int errno){
        MissingProcExit.Operation operation="open".equals(name)?MissingProcExit.Operation.OPEN:"read".equals(name)?MissingProcExit.Operation.READ:"readlink".equals(name)?MissingProcExit.Operation.READLINK:null;
        return new MissingProcExit.Failure(PID,operation,new ErrnoException("declared_proc_read_port",errno));
    }
    private interface Work {void run() throws Exception;}
    private static void check(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    private static void run(Work work)throws Exception{cases++;work.run();}
    private static void rejects(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(IOException|IllegalArgumentException expected){refused=true;}
        check(refused,"expected closed recipe refusal");
    }
    private static final class Held extends Process {
        boolean waitResult=true,afterWaitAlive=false,alive=true,interrupt,exitThrows,reviveOnExit,cancelOnWait,cancelOnExit;
        int waits,exits,destroys,forces,exitCode;
        final AtomicBoolean cancellation;
        Held(AtomicBoolean c){cancellation=c;}
        @Override public boolean waitFor(long time,TimeUnit unit)throws InterruptedException{
            waits++;check(time==250L&&unit==TimeUnit.MILLISECONDS,"only a bounded 250ms wait is allowed");
            if(interrupt)throw new InterruptedException("declared host interruption");
            if(cancelOnWait)cancellation.set(true);
            alive=afterWaitAlive;return waitResult;
        }
        @Override public boolean isAlive(){return alive;}
        @Override public int exitValue(){
            exits++;if(exitThrows||alive)throw new IllegalThreadStateException("declared live host process");
            if(cancelOnExit)cancellation.set(true);if(reviveOnExit)alive=true;return exitCode;
        }
        @Override public int waitFor(){throw new AssertionError("unbounded wait must never be used");}
        @Override public void destroy(){destroys++;throw new AssertionError("observation must not send a signal");}
        @Override public Process destroyForcibly(){forces++;throw new AssertionError("observation must not force a process");}
        @Override public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        @Override public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        @Override public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
    }
    public static void main(String[] args)throws Exception{
        final String nativeDir="/data/app/explicit-probe/lib/arm64",drivers="/data/data/explicit-probe/files/request/vendor-driver-copies";
        run(()->{
            check(ProbeInitialization.parse(null)==ProbeInitialization.Mode.PRODUCTION,"omitted mode defaults to production");
            check(ProbeInitialization.parse("production")==ProbeInitialization.Mode.PRODUCTION,"explicit production");
            check(ProbeInitialization.parse("isolated_v79")==ProbeInitialization.Mode.ISOLATED_V79,"explicit isolated v79");
            for(String bad:Arrays.asList("","npu","gpu","auto","Production","isolated_v73","production ","production;env"))
                rejects(()->ProbeInitialization.parse(bad));
        });
        run(()->{
            Map<String,String> env=new HashMap<String,String>();env.put("PATH","unchanged-host-port");env.put("GENIEX_QAIRT_LIB","removed-by-production-code");
            ProbeInitialization.apply(ProbeInitialization.Mode.PRODUCTION,env,nativeDir,null);
            Map<String,String> expected=new HashMap<String,String>();
            expected.put("PATH","unchanged-host-port");expected.put("LD_LIBRARY_PATH",nativeDir+":/vendor/lib64");
            expected.put("ADSP_LIBRARY_PATH",nativeDir+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
            expected.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir);expected.put("GENIEX_PLUGIN_PATH",nativeDir);
            check(env.equals(expected),"complete production environment delta matches actual NPU engine assignments");
            check(!env.containsKey("GGML_HEXAGON_ARCH")&&!env.containsKey("GGML_HEXAGON_LIBHTP_DIR")
                    &&!env.containsKey("GGML_OPENCL_KERNEL_CACHE_DIR"),"production introduces no v79/HTP/cache override");
        });
        run(()->{
            Map<String,String> env=new HashMap<String,String>();env.put("PATH","unchanged-host-port");
            ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,drivers);
            Map<String,String> expected=new HashMap<String,String>();
            expected.put("PATH","unchanged-host-port");expected.put("LD_LIBRARY_PATH",nativeDir+":"+drivers);
            expected.put("ADSP_LIBRARY_PATH",nativeDir+";/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp");
            expected.put("HEPTA_LOCAL_NATIVE_LIB_DIR",nativeDir);expected.put("GENIEX_PLUGIN_PATH",nativeDir);
            expected.put("GGML_HEXAGON_ARCH","79");expected.put("GGML_HEXAGON_LIBHTP_DIR",nativeDir);expected.put("GGML_OPENCL_KERNEL_CACHE_DIR","");
            check(env.equals(expected),"isolated recipe retains exact effective probe3 environment");
        });
        for(String key:Arrays.asList("GGML_HEXAGON_ARCH","GGML_HEXAGON_LIBHTP_DIR","GGML_OPENCL_KERNEL_CACHE_DIR")){
            for(String value:Arrays.asList("","79","arbitrary")){
                run(()->{
                    Map<String,String> env=new HashMap<String,String>();env.put(key,value);Map<String,String> before=new HashMap<String,String>(env);
                    rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.PRODUCTION,env,nativeDir,null));
                    check(env.equals(before),"production rejects inherited override before mutation");
                });
            }
        }
        run(()->{
            Map<String,String> env=new HashMap<String,String>();
            rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.PRODUCTION,env,nativeDir,drivers));
            check(env.isEmpty(),"production cannot acquire private driver route");
            rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,null));
            rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,""));
            rejects(()->ProbeInitialization.apply(null,env,nativeDir,null));
            rejects(()->ProbeInitialization.requireInherited(ProbeInitialization.Mode.PRODUCTION,null,nativeDir));
            rejects(()->ProbeInitialization.requireInherited(ProbeInitialization.Mode.PRODUCTION,env,""));
        });
        for(String bad:Arrays.asList("73","v81","","79 ","automatic")){
            run(()->{Map<String,String> env=new HashMap<String,String>();env.put("GGML_HEXAGON_ARCH",bad);
                rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,drivers));});
        }
        run(()->{
            Map<String,String> env=new HashMap<String,String>();env.put("GGML_HEXAGON_LIBHTP_DIR","/unexpected");
            rejects(()->ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,drivers));
        });
        for(String arch:Arrays.asList("79","v79","V79")){
            run(()->{
                Map<String,String> env=new HashMap<String,String>();env.put("GGML_HEXAGON_ARCH",arch);env.put("GGML_HEXAGON_LIBHTP_DIR",nativeDir);
                ProbeInitialization.apply(ProbeInitialization.Mode.ISOLATED_V79,env,nativeDir,drivers);
                check("79".equals(env.get("GGML_HEXAGON_ARCH")),"only compatible inherited v79 forms retain isolated recipe");
            });
        }

        for(int errno:new int[]{OsConstants.ENOENT,OsConstants.ESRCH}){
            for(String function:Arrays.asList("open","read","readlink")){
                run(()->{
                    AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);
                    check(MissingProcExit.confirm(p,cancelled,PID,failure(function,errno)),"missing proc plus natural held-child exit accepted");
                    check(p.waits==1&&p.exits==1&&p.destroys==0&&p.forces==0,"only same held Process exit observation used");
                });
            }
        }
        for(int errno:new int[]{0,1,5,9,13,22,-1,Integer.MAX_VALUE}){
            run(()->{
                AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);
                check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",errno)),"permission and unrelated errors refused");
                check(p.waits==0&&p.exits==0,"unrelated errno never converted by later exit");
            });
        }
        for(String function:Arrays.asList(null,"","close","kill","waitpid","openat","FileNotFoundException")){
            run(()->{
                AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);
                check(!MissingProcExit.confirm(p,cancelled,PID,failure(function,OsConstants.ENOENT)),"non-observation function refused");
                check(p.waits==0,"unrelated operation is not rescued by exit");
            });
        }
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.waitResult=false;p.afterWaitAlive=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"live process missing proc must fail");
            check(p.waits==1&&p.exits==0,"bounded wait expiry does not infer exit");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.waitResult=false;p.afterWaitAlive=false;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"wait must affirm exit even if isAlive later changes");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.afterWaitAlive=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"contradictory live observation remains failure");
            check(p.exits==0,"no exitValue read of known live process");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.exitThrows=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"exitValue contradiction remains failure");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.reviveOnExit=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("read",OsConstants.ESRCH)),"final liveness inconsistency remains failure");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean(true);Held p=new Held(cancelled);
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"preexisting lifecycle cancellation cannot become natural exit");
            check(p.waits==0,"cancelled process never waited as race recovery");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.cancelOnWait=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"cancellation during wait remains failure");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.cancelOnExit=true;
            check(!MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"cancellation during exit read remains failure");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.interrupt=true;boolean thrown=false;
            try{MissingProcExit.confirm(p,cancelled,PID,failure("readlink",OsConstants.ENOENT));}
            catch(InterruptedException expected){thrown=true;}
            check(thrown,"interruption propagates; it cannot count as exit");check(p.destroys==0&&p.forces==0,"helper never terminates");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);p.exitCode=70;
            check(MissingProcExit.confirm(p,cancelled,PID,failure("open",OsConstants.ENOENT)),"natural nonzero exit is observable, not relabelled inference success");
            check(p.exitCode==70,"native failure exit is retained for the caller");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);MissingProcExit.Failure gone=failure("open",OsConstants.ENOENT);
            check(!MissingProcExit.confirm(null,cancelled,PID,gone),"null held process refused");
            check(!MissingProcExit.confirm(p,null,PID,gone),"null lifecycle guard refused");
            check(!MissingProcExit.confirm(p,cancelled,PID,null),"null structured failure refused");
        });
        run(()->{
            AtomicBoolean cancelled=new AtomicBoolean();Held p=new Held(cancelled);
            MissingProcExit.Failure foreign=new MissingProcExit.Failure(PID+1,MissingProcExit.Operation.OPEN,new ErrnoException("declared_proc_read_port",OsConstants.ENOENT));
            check(!MissingProcExit.confirm(p,cancelled,PID,foreign),"another PID missing proc cannot prove this held child exit");
            check(!MissingProcExit.confirm(p,cancelled,0,failure("open",OsConstants.ENOENT)),"invalid bound PID refused");
            check(!MissingProcExit.confirm(p,cancelled,PID,new MissingProcExit.Failure(PID,MissingProcExit.Operation.OPEN,null)),"missing structured errno refused");
            check(p.waits==0,"invalid process/read provenance never enters terminal wait");
        });
        System.out.println("{\"schema\":\"hepta.probe-initialization-exit.host.v1\",\"passed\":true,\"cases\":"+cases+
                ",\"assertions\":"+assertions+",\"processes_started\":0,\"phone_operations\":0,\"android_errno_classes_are_host_ports\":true}");
    }
}

