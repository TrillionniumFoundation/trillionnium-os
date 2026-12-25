package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;

/** Finite HOST regression of the original private routing method. Only Android
 * context/catalogue/provider boundaries are synthetic. The production Round,
 * Offer decoder, MODEL create-new persistence, WarmProcessSession and held
 * Process wait/cancellation methods execute unchanged. No SDK, Phone, business
 * action, generation-absence receipt or whole Run.run success is simulated. */
public final class RoutingResponseRetirementHost {
    static final sun.misc.Unsafe U;
    static int checks;
    static final List<JSONObject> cases=new ArrayList<>();
    static Path out,worker;
    static String expectedSessionSource,expectedFullJar;
    static {try{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);U=(sun.misc.Unsafe)f.get(null);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    @SuppressWarnings("unchecked") static <T>T blank(Class<T> type)throws Exception{return (T)U.allocateInstance(type);}
    static Field field(Class<?> type,String name)throws Exception{
        for(Class<?> c=type;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}
        throw new NoSuchFieldException(name);
    }
    static void set(Object o,String n,Object v)throws Exception{field(o.getClass(),n).set(o,v);}
    static Object get(Object o,String n)throws Exception{return field(o.getClass(),n).get(o);}
    static Method method(Class<?> c,String n,Class<?>...types)throws Exception{Method m=c.getDeclaredMethod(n,types);m.setAccessible(true);return m;}
    static String sha(byte[] bytes)throws Exception{
        StringBuilder s=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();
    }
    static String source(Class<?> c)throws Exception{return new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath();}
    static LocalModelEngine.RuntimeGeneration runtime(Path dir)throws Exception{
        byte[] bytes=RuntimeConfigTransaction.selected("qwen3.5-4b-q4_0","npu");
        Path path=dir.resolve("runtime-config.json");Files.write(path,bytes);Files.setPosixFilePermissions(path,PosixFilePermissions.fromString("rw-------"));
        RuntimeConfigTransaction.Snapshot snapshot=(RuntimeConfigTransaction.Snapshot)method(RuntimeConfigTransaction.class,"read",File.class,int.class).invoke(null,path.toFile(),65536);
        LocalRuntimeConfig config=RuntimeConfigTransaction.decode(snapshot);snapshot.unchanged();
        return new LocalModelEngine.RuntimeGeneration(config,snapshot,null,null);
    }
    static final class HeldProcess extends Process {
        final Process actual;final AtomicInteger term=new AtomicInteger(),force=new AtomicInteger(),waits=new AtomicInteger();
        HeldProcess(Process actual){this.actual=actual;}
        public OutputStream getOutputStream(){return actual.getOutputStream();}
        public InputStream getInputStream(){return actual.getInputStream();}
        public InputStream getErrorStream(){return actual.getErrorStream();}
        public int waitFor()throws InterruptedException{waits.incrementAndGet();return actual.waitFor();}
        public boolean waitFor(long n,TimeUnit u)throws InterruptedException{waits.incrementAndGet();return actual.waitFor(n,u);}
        public int exitValue(){return actual.exitValue();}
        public boolean isAlive(){return actual.isAlive();}
        public void destroy(){term.incrementAndGet();actual.destroy();}
        public Process destroyForcibly(){force.incrementAndGet();actual.destroyForcibly();return this;}
    }
    static final class Provider implements LocalInference {
        final LocalRuntimeConfig config;final String task,generation=UUID.randomUUID().toString().replace("-","");
        final String request=UUID.randomUUID().toString().replace("-","");final Path log;
        final String mode;final HeldProcess process;final WarmProcessSession session;
        final AtomicInteger handleCancels=new AtomicInteger(),taskCancels=new AtomicInteger(),ends=new AtomicInteger();
        final CountDownLatch generated=new CountDownLatch(1);volatile Thread callbackThread;
        volatile String raw;volatile int callbacks;volatile WarmProcessSession.Cleanup cleanup;
        Provider(LocalRuntimeConfig config,String task,Path dir,String mode)throws Exception{
            this.config=config;this.task=task;this.mode=mode;log=dir.resolve("protocol.log");
            process=new HeldProcess(new ProcessBuilder("/usr/bin/python3","-I","-u",worker.toString(),generation,task,log.toString(),mode)
                .redirectError(dir.resolve("worker.stderr").toFile()).start());
            session=new WarmProcessSession(process,generation,task);
        }
        public LocalRuntimeConfig configuration(){return config;}
        public void beginTask(String same){if(!task.equals(same))throw new IllegalArgumentException("task");}
        public Handle generate(String p,String s,File image,DecisionGrammar grammar,int max,long timeout,Callback callback){
            check(image==null&&GeneralAppAutoSelection.SCHEMA.equals(grammar.schema),"original text-only selection grammar");
            check(max==192&&timeout<=45000&&timeout>=5000,"original request bounds");
            Runnable action=()->{
                try{
                    session.exchange(request,max,timeout);
                    callbacks++;
                    if("failure".equals(mode))callback.onFailure("synthetic provider response not committed",false);
                    else callback.onSuccess(raw,request);
                }catch(Exception error){callbacks++;callback.onFailure(error.toString(),false);}
            };
            if("stop".equals(mode)){callbackThread=new Thread(action,"routing-host-provider");callbackThread.start();}
            else action.run();
            generated.countDown();
            return ()->{handleCancels.incrementAndGet();session.cancel();};
        }
        public void cancelTask(){taskCancels.incrementAndGet();session.cancel();}
        public TaskCleanup endTask(String expected){
            check(task.equals(expected),"same original task at endTask");check(ends.incrementAndGet()==1,"endTask once");
            cleanup=session.finish();
            // This explicitly does not fabricate SDK receipts or generation absence.
            return new TaskCleanup(false,true,cleanup.exitObserved,cleanup.exitCode,generation,task,false,null);
        }
        List<String> frames()throws Exception{return Files.exists(log)?Files.readAllLines(log,StandardCharsets.US_ASCII):Collections.<String>emptyList();}
        void waitRun()throws Exception{
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while(System.nanoTime()<deadline){if(frames().stream().anyMatch(x->x.startsWith("RUN ")))return;Thread.sleep(5);}
            throw new AssertionError("controlled child did not receive RUN");
        }
        void dispose()throws Exception{
            if(process.isAlive()){process.destroy();check(process.waitFor(3,TimeUnit.SECONDS),"controlled child cleanup");}
            if(callbackThread!=null){callbackThread.join(3000);check(!callbackThread.isAlive(),"provider callback drained");}
        }
    }
    static final class Rig {
        final Path dir;final LocalProbeApplication app;final GeneralAppSession owner;final Object run;
        final GeneralAppSession.Operation operation;final Provider provider;final Method select;
        final String task,ownerText="在所选应用中搜索“host-routing-check”文件。";
        Rig(String name,String mode)throws Exception{
            dir=out.resolve(name);Files.createDirectory(dir);
            android.os.SystemClock.setNanos(10000000000L);
            app=blank(LocalProbeApplication.class);LocalModelEngine engine=blank(LocalModelEngine.class);
            LocalModelEngine.RuntimeGeneration rt=runtime(dir);set(engine,"runtime",rt);set(app,"model",engine);set(app,"initialized",true);
            HeptaAccessibilityService service=blank(HeptaAccessibilityService.class);Field live=field(HeptaAccessibilityService.class,"live");live.set(null,service);
            owner=new GeneralAppSession(app);set(app,"generalApp",owner);
            GeneralAppTaskIntent intent=GeneralAppTaskIntent.parse(ownerText);
            TaskAuthorization auth=TaskAuthorization.parseForGeneralApp(ownerText);
            Class<?> runClass=Class.forName("org.trillionnium.hepta.local.GeneralAppSession$Run");
            Constructor<?> c=runClass.getDeclaredConstructor(GeneralAppSession.class,GeneralAppPreferences.Selection.class,GeneralAppTaskIntent.class,TaskAuthorization.class,boolean.class);
            c.setAccessible(true);run=c.newInstance(owner,null,intent,auth,true);operation=(GeneralAppSession.Operation)run;
            set(owner,"active",run);task=(String)get(run,"task");
            TaskAuthorization.Gate gate=(TaskAuthorization.Gate)get(run,"gate");
            String catalog=new JSONArray().put(new JSONObject().put("candidate_id","a000").put("label","HOST 文档").put("package","org.example.host.documents"))
                .put(new JSONObject().put("candidate_id","a001").put("label","HOST 收藏").put("package","org.example.host.collection")).toString();
            GeneralAppAutoSelection.Offer offer=blank(GeneralAppAutoSelection.Offer.class);
            set(offer,"id",UUID.randomUUID().toString().replace("-",""));set(offer,"task",task);set(offer,"owner",ownerText);
            set(offer,"ownerSha256",intent.ownerSha256);set(offer,"runtimeGeneration",rt.id);set(offer,"configurationSha256",rt.source.sha());
            set(offer,"catalogueSha256",sha(catalog.getBytes(StandardCharsets.UTF_8)));set(offer,"catalogue",catalog);
            set(offer,"entries",Collections.emptyList());set(offer,"gate",gate);
            set(offer,"promptCatalogue",new GeneralAppAutoSelection.PromptCatalogue(ownerText,catalog));
            set(run,"automaticOffer",offer);set(run,"routingDirectory",dir.toFile());
            provider=new Provider(rt.configuration(),task,dir,mode);provider.beginTask(task);
            provider.raw="{\"selection_id\":\""+offer.id+"\",\"status\":\"ambiguous\",\"candidate_id\":null,\"reason\":\"Two synthetic choices\"}";
            set(run,"inference",provider);select=method(runClass,"selectAutomaticApp");
        }
        Throwable selectRefused()throws Exception{
            try{select.invoke(run);throw new AssertionError("selection unexpectedly accepted");}
            catch(InvocationTargetException e){return e.getCause();}
        }
        JSONObject finish(String name,Throwable failure,boolean expectModel,boolean expectClose,boolean stopped)throws Exception{
            check(failure!=null,"original refusal preserved");
            check(get(run,"automaticCandidate")==null&&get(run,"selected")==null&&get(run,"resource")==null,"no target or app launch");
            check(((Integer)get(run,"actions")).intValue()==0,"no business action");
            check(get(run,"round")==null,"original request slot cleared");
            Path model=dir.resolve("MODEL.json");
            if(expectModel){
                JSONObject value=new JSONObject(new String(Files.readAllBytes(model),StandardCharsets.UTF_8));
                check(value.getString("task_id").equals(task)&&value.getString("raw").equals(provider.raw),"complete original MODEL persisted before consume refusal");
                check(value.getString("model_run_id").equals(provider.request),"same accepted request persisted");
                check(failure.getMessage().contains("任务对应多个应用"),"same ambiguous business error");
            }else if(!"write-refusal".equals(name))check(!Files.exists(model),"unaccepted response not persisted");
            // This is the explicit provider boundary used by the unchanged Run finally:
            // no whole Run.run / broker / generation-cleanup success is claimed.
            operation.sealCancellation();
            LocalInference.TaskCleanup proof=LocalInference.TaskCleanup.requireTask(task,provider.endTask(task));
            check(proof.processExitObserved&&provider.process.waits.get()>0,"same held Process waitFor exit observed");
            check(provider.ends.get()==1&&provider.process.force.get()==0,"one endTask and no forced kill");
            List<String> frames=provider.frames();long closes=frames.stream().filter(x->x.startsWith("CLOSE ")).count();
            check(closes==(expectClose?1:0),"CLOSE only for completed, un-cancelled response");
            check(proof.exitCode.intValue()==(expectClose?0:143),"actual controlled HOST child exit");
            check((provider.handleCancels.get()==0)==expectClose,"original Round retirement versus cancel");
            check(!proof.cleanupKnown&&!proof.receiptValid,"no simulated generation or SDK cleanup proof");
            if(stopped)check(operation.stopped()&&provider.taskCancels.get()==1,"real owner Stop reaches task cancellation");
            JSONObject row=new JSONObject().put("name",name).put("passed",true).put("error_class",failure.getClass().getName())
                .put("error",failure.getMessage()).put("task_id",task).put("model_persisted",expectModel)
                .put("handle_cancel_calls",provider.handleCancels.get()).put("task_cancel_calls",provider.taskCancels.get())
                .put("close_frames",closes).put("process_exit",proof.exitCode).put("term_calls",provider.process.term.get())
                .put("force_calls",provider.process.force.get()).put("end_task_calls",provider.ends.get()).put("actions",0)
                .put("sdk_cleanup_verified",false).put("generation_absence_verified",false);
            cases.add(row);return row;
        }
    }
    public static void main(String[] args)throws Exception{
        out=Paths.get(args[0]);worker=Paths.get(args[1]);String mode=args[2];expectedSessionSource=args[3];expectedFullJar=args[4];Files.createDirectory(out);
        check(source(GeneralAppSession.class).equals(new File(expectedSessionSource).getCanonicalPath()),"exact routing CodeSource");
        for(Class<?> c:new Class<?>[]{GeneralAppAutoSelection.class,WarmProcessSession.class,OwnedWorkerCancellation.class,LocalModelEngine.class,EngineInferenceAdapter.class})
            check(source(c).equals(new File(expectedFullJar).getCanonicalPath()),"unchanged full-JAR CodeSource "+c.getSimpleName());
        Rig completed=new Rig("completed-ambiguous","normal");
        try{completed.finish("completed-ambiguous",completed.selectRefused(),true,!"baseline".equals(mode),false);}
        finally{completed.provider.dispose();}
        if(!"baseline".equals(mode)){
            Rig write=new Rig("write-refusal","normal");
            try{
                byte[] sentinel="existing MODEL stays unchanged\n".getBytes(StandardCharsets.UTF_8);Files.write(write.dir.resolve("MODEL.json"),sentinel);
                Throwable error=write.selectRefused();check(Arrays.equals(sentinel,Files.readAllBytes(write.dir.resolve("MODEL.json"))),"failed create-new never overwrites MODEL");
                write.finish("write-refusal",error,false,false,false);
            }finally{write.provider.dispose();}
            Rig failure=new Rig("provider-unaccepted","failure");
            try{failure.finish("provider-unaccepted",failure.selectRefused(),false,false,false);}
            finally{failure.provider.dispose();}
            Rig stopped=new Rig("owner-stop","stop");AtomicReference<Throwable> refused=new AtomicReference<>();
            Thread route=new Thread(()->{try{refused.set(stopped.selectRefused());}catch(Throwable e){refused.set(e);}},"routing-host-original-method");
            try{
                route.start();check(stopped.provider.generated.await(3,TimeUnit.SECONDS),"original handle published");
                stopped.provider.waitRun();stopped.operation.stop();
                route.join(5000);check(!route.isAlive(),"original routing wait ended after Stop");
                long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
                while(!stopped.operation.cancelWorkerDrained()&&System.nanoTime()<deadline)Thread.sleep(5);
                check(stopped.operation.cancelWorkerDrained()&&!stopped.operation.cancelWorkerFailed,"actual owner cancel worker drained");
                stopped.finish("owner-stop",refused.get(),false,false,true);
            }finally{stopped.provider.dispose();}
        }
        check(android.system.Os.openCount()==0,"HOST MODEL/config descriptors closed");
        JSONObject result=new JSONObject().put("passed",true).put("mode",mode).put("cases",cases.size()).put("checks",checks).put("results",cases)
            .put("production_routing_method_executed",true).put("production_round_executed",true).put("production_warm_protocol_executed",true)
            .put("real_host_child_processes",cases.size()).put("whole_Run_run_executed",false).put("inference_provider_port",true)
            .put("catalogue_port_synthetic",true).put("android_ports_host_only",true).put("Phone_operations",0)
            .put("business_launches",0).put("native_sdk_inference",false).put("generation_cleanup_claimed",false)
            .put("session_codesource",source(GeneralAppSession.class)).put("unchanged_production_jar",expectedFullJar);
        Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result);
    }
}
