package org.trillionnium.hepta.local;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;
import sun.misc.Unsafe;

/** One late-helper lifecycle case. The real HOST child is only a no-SDK wait fixture. */
public final class NonwarmLateHelperHost {
    static final String ID="11111111111111111111111111111111",TOKEN="22222222222222222222222222222222";
    static int checks;
    static void need(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static Object get(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static class TrackedChild extends Process{
        final Process child;final CountDownLatch waitEntered=new CountDownLatch(1);final AtomicInteger signals=new AtomicInteger();
        TrackedChild(Process p){child=p;}
        public OutputStream getOutputStream(){return child.getOutputStream();}
        public InputStream getInputStream(){return child.getInputStream();}
        public InputStream getErrorStream(){return child.getErrorStream();}
        public int waitFor()throws InterruptedException{waitEntered.countDown();return child.waitFor();}
        public boolean waitFor(long n,TimeUnit u)throws InterruptedException{return child.waitFor(n,u);}
        public int exitValue(){return child.exitValue();}
        public boolean isAlive(){return child.isAlive();}
        public void destroy(){signals.incrementAndGet();throw new AssertionError("reaper must not signal");}
        public Process destroyForcibly(){signals.incrementAndGet();throw new AssertionError("reaper must not force");}
    }
    public static void main(String[] args)throws Exception{
        need(args.length==2,"candidate CodeSource and Python");
        for(Class<?> c:new Class<?>[]{LocalModelEngine.class,OwnedGenerationScope.class,OwnedNativeForce.class,OwnedWorkerCancellation.class})
            need(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(args[0]),"actual production class "+c.getSimpleName());
        Field uf=Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);Unsafe u=(Unsafe)uf.get(null);
        LocalModelEngine engine=(LocalModelEngine)u.allocateInstance(LocalModelEngine.class);
        Constructor<LocalModelEngine.RunHandle> ctor=LocalModelEngine.RunHandle.class.getDeclaredConstructor(String.class);ctor.setAccessible(true);
        LocalModelEngine.RunHandle handle=ctor.newInstance(ID);OwnedWorkerCancellation cancellation=OwnedWorkerCancellation.forSingleRequest(ID);
        set(handle,"ownedCancellation",cancellation);
        Process worker=new ProcessBuilder(args[1],"-I","-B","-c","pass").start();
        need(worker.waitFor(3,TimeUnit.SECONDS)&&worker.exitValue()==0,"worker actually exited first");
        Process raw=new ProcessBuilder(args[1],"-I","-B","-c",
            "import sys; print('ready',flush=True); sys.stdin.buffer.read(1)").start();
        TrackedChild helper=new TrackedChild(raw);Thread thread=null;
        try{
            need("ready".equals(new BufferedReader(new InputStreamReader(raw.getInputStream(),"UTF-8")).readLine()),"controlled helper ready");
            WorkerGenerationProof.Expected owner=new WorkerGenerationProof.Expected(ID,ID,TOKEN,
                "01234567-89ab-cdef-0123-456789abcdef",1000,101,100);
            File dir=new File("/fixture/files/runs/"+ID);
            OwnedNativeForce force=new OwnedNativeForce(owner,new File("/fixture/files"),dir,new File(dir,"worker-generation.identity"),new File("/fixture/native"));
            set(force,"helperProcess",helper);
            JSONObject retained=new JSONObject().put("state","unknown").put("helper_exit_observed",false)
                .put("process_exit_observed",false).put("cleanup_known",false);
            set(force,"audit",retained);String oldReceipt=retained.toString();
            OwnedGenerationScope scope=(OwnedGenerationScope)u.allocateInstance(OwnedGenerationScope.class);
            set(scope,"expected",owner);set(scope,"nativeForce",force);
            boolean oldRefusal=false;try{scope.requireSingleRequestHelperExited();}catch(IOException expected){oldRefusal=true;}
            need(oldRefusal,"original zero-wait correctly reports helper still alive");
            AtomicReference<LocalModelEngine.RunHandle> active=new AtomicReference<>(handle);set(engine,"active",active);
            Field sf=LocalModelEngine.class.getDeclaredField("PROCESS_ACTIVE");sf.setAccessible(true);
            AtomicReference<LocalModelEngine.RunHandle> processActive=(AtomicReference<LocalModelEngine.RunHandle>)sf.get(null);
            need(processActive.compareAndSet(null,handle),"fixture reserves empty original slot");
            AtomicReference<Process> child=(AtomicReference<Process>)get(handle,"child");child.set(worker);
            Method method=LocalModelEngine.class.getDeclaredMethod("reapSingleRequestAfterExit",LocalModelEngine.RunHandle.class,Process.class,OwnedGenerationScope.class);
            method.setAccessible(true);AtomicReference<Throwable> failure=new AtomicReference<>();
            thread=new Thread(()->{try{method.invoke(engine,handle,worker,scope);}catch(Throwable x){failure.set(x);}},"fixture-original-reaper");
            thread.start();need(helper.waitEntered.await(2,TimeUnit.SECONDS),"production reaper entered actual helper wait");
            need(thread.isAlive()&&raw.isAlive()&&active.get()==handle&&processActive.get()==handle&&child.get()==worker,
                "worker exit alone does not release any original ownership");
            need(oldReceipt.equals(retained.toString()),"late wait did not rewrite original unknown audit");
            raw.getOutputStream().write(1);raw.getOutputStream().flush();
            thread.join(3000);
            need(!thread.isAlive()&&failure.get()==null&&raw.waitFor(0,TimeUnit.NANOSECONDS)&&raw.exitValue()==0,"same helper later really exited");
            need(active.get()==null&&processActive.get()==null&&child.get()==null,"actual production reaper released slots only after both exits");
            need(helper.signals.get()==0&&cancellation.snapshot().termAttempts==0&&cancellation.snapshot().forceAttempts==0,"no new termination or renewed deadline");
            need(oldReceipt.equals(retained.toString()),"original termination_unknown receipt preserved");
            System.out.println(new JSONObject().put("schema","hepta.nonwarm591.late-helper-host.v1").put("passed",true)
                .put("cases",1).put("checks",checks).put("case","worker_exited_helper_exits_later_original_slot_releases")
                .put("actual_host_children",2).put("model_executions",0).put("phone_operations",0).put("signals",0).toString());
        }finally{
            try{raw.getOutputStream().write(1);raw.getOutputStream().flush();}catch(IOException ignored){}
            if(thread!=null)thread.join(3000);
            if(!raw.waitFor(3,TimeUnit.SECONDS))throw new AssertionError("controlled helper failed to exit");
        }
    }
}
