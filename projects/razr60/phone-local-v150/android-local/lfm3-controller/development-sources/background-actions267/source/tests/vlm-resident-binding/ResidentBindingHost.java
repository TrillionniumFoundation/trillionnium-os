package org.trillionnium.hepta.local;
import static org.trillionnium.hepta.local.CalendarInitialAdmissionActualReplay.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.*;
/** Actual final-JAR Adapter private producer, CalendarOffer callback/register,
 * and Engine task-retirement methods. Full archived frame/image are exact.
 * Android identity/currentness/installation and prior request completion state
 * are authored host ports. Actual Process/pipe retirement, descriptors/readback
 * and task terminal writes run on host. No SDK inference, input, phone, or
 * Android generation-absence positive is claimed. */
public final class ResidentBindingHost {
    static Path OUT;static String PYTHON,HELPER;static int CASES,CHECKS;static String CASE;
    static final List<Map<String,Object>> RESULTS=new ArrayList<>();
    static final String P="org.trillionnium.hepta.local.";
    static final sun.misc.Unsafe UNSAFE;
    static{try{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);UNSAFE=(sun.misc.Unsafe)f.get(null);}
        catch(Exception e){throw new ExceptionInInitializerError(e);}}
    interface Work{void run()throws Exception;}
    static void assertThat(boolean value,String why){CHECKS++;if(!value)throw new AssertionError(CASE+": "+why);}
    static void test(String name,Work work)throws Exception{CASE=name;work.run();CASES++;Map<String,Object> r=new LinkedHashMap<>();r.put("case",name);r.put("passed",true);RESULTS.add(r);}
    static Throwable root(Throwable t){while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getTargetException();return t;}
    static Throwable refuses(Work work,String fragment)throws Exception{
        try{work.run();}catch(Throwable t){t=root(t);assertThat(t instanceof Exception,"production exception, not fixture assertion: "+t);
            assertThat(fragment==null||String.valueOf(t.getMessage()).contains(fragment),"refusal matches "+fragment+": "+t);return t;}
        throw new AssertionError(CASE+": operation did not refuse");
    }
    static Class<?> type(String n)throws Exception{return Class.forName(P+n);}
    static Field f(Class<?> c,String n)throws Exception{Field x=c.getDeclaredField(n);x.setAccessible(true);return x;}
    static Object read(Object o,String n)throws Exception{return f(o.getClass(),n).get(o);}
    static void put(Object o,String n,Object v)throws Exception{f(o.getClass(),n).set(o,v);}
    static Object stat(Class<?> c,String n)throws Exception{return f(c,n).get(null);}
    static Class<?> box(Class<?> c){if(c==int.class)return Integer.class;if(c==long.class)return Long.class;if(c==boolean.class)return Boolean.class;return c;}
    static boolean matches(Class<?>[] t,Object[] a){if(t.length!=a.length)return false;for(int i=0;i<t.length;i++)if(a[i]!=null&&!box(t[i]).isInstance(a[i]))return false;return true;}
    static Object create(Class<?> c,Object...a)throws Exception{
        for(Constructor<?> x:c.getDeclaredConstructors())if(!x.isSynthetic()&&matches(x.getParameterTypes(),a)){x.setAccessible(true);return x.newInstance(a);}
        throw new NoSuchMethodException(c+" constructor args="+a.length);
    }
    static Object invoke(Class<?> c,Object o,String n,Object...a)throws Exception{
        for(Method m:c.getDeclaredMethods())if(m.getName().equals(n)&&matches(m.getParameterTypes(),a)){m.setAccessible(true);return m.invoke(o,a);}
        throw new NoSuchMethodException(c+"."+n+" args="+a.length);
    }
    static Object call(Object o,String n,Object...a)throws Exception{return invoke(o.getClass(),o,n,a);}
    static String fresh(){return UUID.randomUUID().toString().replace("-","");}
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    static byte[] json(Map<String,Object> m){return bytes(VlmResultContract.canonicalJson(m)+"\n");}
    static void privateWrite(Path p,byte[] b)throws Exception{Files.write(p,b,StandardOpenOption.CREATE_NEW);Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------"));}
    static Map<String,Object> map(Object o){return (Map<String,Object>)o;}
    static List<Object> list(Object o){return (List<Object>)o;}
    static Map<String,Object> cloneMap(Map<String,Object> m)throws Exception{return VlmResultContract.jsonObject(json(m));}
    static final class Signal implements NativeAppSession.CalendarModelSignal {
        int ready,failed;public void onModelReady(){ready++;}public void onModelFailure(String why,boolean known){failed++;}
    }
    static final class Journal implements NativeAppSession.Journal {
        final CalendarInitialAdmissionActualReplay.Journal original;Work afterRaw,afterRegistration;
        Journal(CalendarInitialAdmissionActualReplay.Journal original){this.original=original;}
        public void write(String leaf,Map<String,Object> value)throws Exception{
            original.write(leaf,value);
            if(leaf.startsWith("native-calendar-model-raw-")&&afterRaw!=null)afterRaw.run();
            if(leaf.equals("native-calendar-model-registration.json")&&afterRegistration!=null)afterRegistration.run();
        }
    }
    static final class EngineTask implements AutoCloseable {
        final Path dir,files;final LocalModelEngine engine;final VlmInferenceAdapter adapter;
        final LocalRuntimeConfig config;final LocalModelEngine.TaskResidentLease lease;final Object task,handle;
        final AtomicReference<Object> local,global;
        Process process;VlmResidentProcessSession channel;OwnedWorkerCancellation cancellation;
        EngineTask(String taskId)throws Exception{
            dir=Files.createDirectory(OUT.resolve("case-"+fresh()));files=Files.createDirectory(dir.resolve("files"));
            config=new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false);
            engine=(LocalModelEngine)UNSAFE.allocateInstance(LocalModelEngine.class);
            local=new AtomicReference<>();global=(AtomicReference<Object>)stat(LocalModelEngine.class,"PROCESS_ACTIVE");
            assertThat(global.get()==null,"previous test scope disposed");
            put(engine,"active",local);put(engine,"closed",new AtomicBoolean(false));
            put(engine,"runtime",create(type("LocalModelEngine$RuntimeGeneration"),config,null,null,null));
            lease=(LocalModelEngine.TaskResidentLease)create(type("LocalModelEngine$TaskResidentLease"),engine,taskId);
            handle=read(lease,"handle");
            // Production claim/CAS runs; Android permission admission and Context do not.
            call(engine,"claimProcess",handle,local);
            adapter=(VlmInferenceAdapter)UNSAFE.allocateInstance(VlmInferenceAdapter.class);
            put(adapter,"engine",engine);put(adapter,"configuration",config);
            put(adapter,"visualProfile",VlmResultContract.named(config.profile.id));
            put(adapter,"files",files.toFile());put(adapter,"residentMode",true);
            task=create(type("VlmInferenceAdapter$Task"),adapter,lease);put(adapter,"task",task);
            MobiMindPrivateFiles.directory(files.toFile(),false);
            MobiMindPrivateFiles.directory(files.resolve("runs").toFile(),false);
            File td=(File)read(task,"directory");MobiMindPrivateFiles.directory(td,true);
            Map<String,Object> pending=new LinkedHashMap<>();pending.put("schema","hepta.vlm.task-pending.v2");
            pending.put("task_id",taskId);pending.put("task_generation",lease.generation());pending.put("worker_generation",lease.workerGeneration());
            pending.put("app_uid",android.os.Process.myUid());pending.put("app_pid",android.os.Process.myPid());
            pending.put("pending",true);pending.put("cleanup_known",false);pending.put("serial_generations",false);
            pending.put("lifecycle_mode","task-resident-v2");pending.put("automatic_resume",false);pending.put("automatic_retry",false);
            Object stamp=invoke(VlmInferenceAdapter.class,null,"write",new File(td,"vlm-task-pending.json"),json(pending),2*1024*1024);
            put(task,"pendingReceipt",stamp);put(task,"pendingPublished",true);
        }
        Object round(LocalInference.CurrentFrame frame,DecisionGrammar grammar,LocalInference.Callback callback,long timeout)throws Exception{
            Object r=create(type("VlmInferenceAdapter$Round"),adapter,task,lease.workerGeneration(),fresh(),lease.scopeToken(),
                    frame,grammar,bytes("host-authored complete prompt"),bytes("host-authored system"),256,timeout,callback);
            list(read(task,"rounds")).add(r);cancellation=(OwnedWorkerCancellation)read(r,"cancellation");return r;
        }
        Path generationDir(){return files.resolve("runs").resolve(lease.workerGeneration());}
        void launch(Object round,int stage)throws Exception{
            Files.createDirectories(generationDir());Files.setPosixFilePermissions(generationDir(),PosixFilePermissions.fromString("rwx------"));
            process=new ProcessBuilder(PYTHON,"-u",HELPER,lease.workerGeneration(),lease.taskId,generationDir().toString())
                    .redirectError(dir.resolve("host-child.stderr").toFile()).start();
            put(task,"residentProcess",process);put(round,"process",process);
            Object parent=invoke(type("VlmInferenceAdapter$Parent"),null,"read");put(task,"residentParent",parent);put(round,"parent",parent);
            if(stage>=1)cancellation.attach(process,lease.workerGeneration(),lease.taskId);
            if(stage>=2)lease.attach(process,cancellation);
            if(stage>=3){channel=new VlmResidentProcessSession(process,lease.workerGeneration(),lease.taskId,lease.generation(),cancellation);put(task,"residentSession",channel);}
            if(stage>=4){lease.bindSession(channel);put(task,"residentLaunchReady",true);}
        }
        Object stamp(Path p,byte[] b)throws Exception{privateWrite(p,b);return create(type("VlmInferenceAdapter$Stamp"),p.toFile(),2*1024*1024,b);}
        void retire(Object round,String raw)throws Exception{
            Path rd=((File)read(round,"directory")).toPath();Files.createDirectories(rd);Files.setPosixFilePermissions(rd,PosixFilePermissions.fromString("rwx------"));
            byte[] retired=bytes("{\"scope\":\"authored host lifecycle continuation; no SDK execution\"}\n");
            String request=(String)read(round,"requestId");
            privateWrite(generationDir().resolve(request+".retired-sha"),bytes(VlmResultContract.sha256(retired)+"\n"));
            VlmResidentProcessSession.Retirement proof=channel.exchange(request,(String)read(round,"requestNonce"),((Number)read(round,"residentSequence")).intValue(),
                    VlmResultContract.sha256(bytes("authored host manifest")),((Number)read(round,"submitted")).longValue(),
                    ((Number)read(round,"deadline")).longValue(),new VlmResidentProcessSession.Guard(){public void requireCurrent()throws Exception{
                        if(!lease.current())throw new IOException("host original lease lost");((LocalInference.CurrentFrame)read(round,"frame")).requireCurrent();
                    }});
            put(round,"retirement",proof);
            Map<String,Object> side=(Map<String,Object>)read(round,"sidecarStamps");
            side.put("raw.txt",stamp(rd.resolve("raw.txt"),bytes(raw)));
            side.put("native-request-retired.json",stamp(rd.resolve("native-request-retired.json"),retired));
            put(round,"appReceipt",stamp(rd.resolve("app-result.json"),bytes("{\"fixture\":\"authored prior contract acceptance\"}\n")));
            put(round,"deliveryReceipt",stamp(rd.resolve("delivery-result.json"),bytes("{\"fixture\":\"authored callback delivery\"}\n")));
            lease.retireRequest(proof,true);
            put(round,"rawText",raw);put(round,"finished",true);put(round,"accepted",true);put(round,"retired",true);put(round,"contractValid",true);put(task,"current",null);
        }
        void prepareFinish()throws Exception{lease.endRequests();put(task,"ending",true);long n=System.nanoTime();put(task,"finishSubmitted",n);put(task,"finishDeadline",n+TimeUnit.SECONDS.toNanos(22));}
        void finish()throws Exception{call(adapter,"finishResidentTask",task);}
        boolean held(){return local.get()==handle&&global.get()==handle;}
        public void close()throws Exception{
            try{
                if(process!=null&&process.isAlive()){
                    if(channel!=null){long n=System.nanoTime();VlmResidentProcessSession.Exit ex=channel.finish(n,n+TimeUnit.SECONDS.toNanos(22),false);
                        assertThat(ex.observed&&!process.isAlive(),"host child actually exited");}
                    else if(cancellation!=null){cancellation.attach(process,lease.workerGeneration(),lease.taskId);cancellation.cancel();OwnedWorkerCancellation.Exit ex=cancellation.awaitCancellation();assertThat(ex.observed&&!process.isAlive(),"host failed-launch child exited");}
                }
            }finally{assertThat(process==null||!process.isAlive(),"no orphan host child");
                // Explicit fixture reset is never production release evidence.
                local.compareAndSet(handle,null);global.compareAndSet(handle,null);}
        }
    }
    static final class Bound implements AutoCloseable {
        final CalendarInitialAdmissionActualReplay.Fixture original;final EngineTask e;final Journal journal;final Signal signal=new Signal();
        final NativeCalendarDateEnvelope source;final NativeAppSession.CalendarOffer offer;final DecisionGrammar grammar;
        final VlmInferenceAdapter.AcceptedCalendarRequestCallback callback;final LocalInference.CurrentFrame image;final Object round;final String raw;
        final VlmInferenceAdapter.AcceptedResidentRequest proof;
        Bound()throws Exception{this(30000L);}
        Bound(long timeout)throws Exception{
            original=new CalendarInitialAdmissionActualReplay.Fixture();e=new EngineTask(TASK);
            journal=new Journal(original.journal);put(original.session,"journal",journal);
            // Full original image/AX retained; unprojected model continuation is authored.
            source=NativeCalendarDateEnvelope.capture(goal,original.facts,original.image,profile,e.config,original.clock);
            offer=original.session.offerCalendarDate(source,e.adapter,original.clock,original.deadline);
            grammar=offer.grammar();callback=(VlmInferenceAdapter.AcceptedCalendarRequestCallback)offer.modelCallback(signal);image=source.modelImage();
            raw=authoredClaim(source);round=e.round(image,grammar,callback,timeout);e.launch(round,4);e.retire(round,raw);
            proof=(VlmInferenceAdapter.AcceptedResidentRequest)call(e.adapter,"produceAcceptedResidentCalendarRequest",round);
        }
        void deliver(){callback.onAcceptedResidentRequest(proof);}
        long rawRows(){return original.journal.rows.keySet().stream().filter(x->x.startsWith("native-calendar-model-raw-")).count();}
        void noArchive(){assertThat(rawRows()==0&&!original.journal.rows.containsKey("native-calendar-model-registration.json"),"refusal precedes raw archive");}
        public void close()throws Exception{offer.close();e.close();}
    }
    static String authoredClaim(NativeCalendarDateEnvelope source){
        NativeCalendarDateIntent.Rect r=source.monthRegion;Map<String,Object> m=new LinkedHashMap<>();
        m.put("reason","host unverified date-cell claim");m.put("action",NativeCalendarDateIntent.ACTION);m.put("observation_id",source.facts.observationId);
        m.put("package",NativeAppGoal.CTRIP_PACKAGE);m.put("goal_sha256",source.goal.contractSha256);m.put("date",source.goal.departureDate.toString());m.put("screen_sha256",source.pngSha256);
        m.put("left",r.left+1);m.put("top",r.top+1);m.put("right",r.left+2);m.put("bottom",r.top+2);return VlmResultContract.canonicalJson(m);
    }
    static void sessionTests()throws Exception{
        test("private producer then callback and register archives v2 without input authority",()->{
            try(Bound b=new Bound()){
                b.proof.requireBound(b.e.adapter,b.image,b.grammar);b.deliver();assertThat(b.signal.ready==1&&b.signal.failed==0,"exact callback");
                NativeAppSession.CalendarModelRequest registration=b.offer.registerModelReply();registration.requireForFreshObservation();
                assertThat(b.rawRows()==1,"one raw receipt");
                Map<String,Object> raw=b.original.journal.rows.get("native-calendar-model-raw-"+b.proof.requestId()+".json"),accepted=map(raw.get("accepted_transport_request"));
                assertThat("hepta.vlm.accepted-request.v2".equals(accepted.get("schema")),"v2 retained");
                assertThat(Boolean.FALSE.equals(accepted.get("process_exit_observed"))&&accepted.containsKey("native_exit_code")&&accepted.get("native_exit_code")==null,"no fabricated exit");
                assertThat(Boolean.FALSE.equals(accepted.get("generation_cleanup_verified"))&&Boolean.TRUE.equals(accepted.get("native_request_retired")),"retirement distinct from cleanup");
                assertThat(Boolean.FALSE.equals(raw.get("calendar_permit_issued"))&&Boolean.FALSE.equals(raw.get("android_dispatch_authority")),"no input authority");
                assertThat(b.e.process.isAlive()&&b.e.held(),"same child and slot retained");
            }
        });
        test("original model D can elapse within separate original action deadline",()->{
            try(Bound b=new Bound(1800L)){
                long d=((Number)read(b.round,"deadline")).longValue();b.deliver();long wait=d-System.nanoTime();if(wait>0)TimeUnit.NANOSECONDS.sleep(wait+1000000L);
                assertThat(System.nanoTime()>=d,"real original model D elapsed");b.original.clock.now++;b.proof.requireBound(b.e.adapter,b.image,b.grammar);
                b.offer.registerModelReply();assertThat(b.rawRows()==1,"original independent action clock");
                assertThat(((Number)read(b.round,"deadline")).longValue()==d,"D not renewed");
            }
        });
        test("private proof cannot be newly minted twice",()->{try(Bound b=new Bound()){
            refuses(()->call(b.e.adapter,"produceAcceptedResidentCalendarRequest",b.round),"one actual resident-capable");b.noArchive();}});
        test("foreign producer fails private binding",()->{try(Bound b=new Bound()){
            VlmInferenceAdapter other=(VlmInferenceAdapter)UNSAFE.allocateInstance(VlmInferenceAdapter.class);
            refuses(()->b.proof.requireBound(other,b.image,b.grammar),"original private resident");b.noArchive();}});
        test("equal metadata foreign frame rejects before raw archive",()->{try(Bound b=new Bound()){
            LocalInference.CurrentFrame q=b.image;LocalInference.CurrentFrame copy=new LocalInference.CurrentFrame(q.image,q.taskId,q.ownerSha256,q.observationId,q.backgroundGeneration,
                q.packageName,q.imageSha256,q.width,q.height,q.displayId,q.windowId,q.rotation,q.capturedElapsedMillis,q.taskOwnerEvidence(),()->{});
            put(b.round,"frame",copy);b.deliver();refuses(()->b.offer.registerModelReply(),"original private resident");b.noArchive();}});
        test("foreign grammar rejects before raw archive",()->{try(Bound b=new Bound()){
            put(b.round,"grammar",UNSAFE.allocateInstance(DecisionGrammar.class));b.deliver();refuses(()->b.offer.registerModelReply(),"original private resident");b.noArchive();}});
        test("foreign producer in offer rejects delivery",()->{try(Bound b=new Bound()){
            put(b.offer,"modelProducer",UNSAFE.allocateInstance(VlmInferenceAdapter.class));b.deliver();assertThat(b.signal.failed==1&&b.signal.ready==0,"wrong producer");
            refuses(()->b.offer.registerModelReply(),null);b.noArchive();}});
        test("changed raw sidecar rejects before raw archive",()->{try(Bound b=new Bound()){
            Files.write(((File)read(b.round,"directory")).toPath().resolve("raw.txt"),bytes("{}"),StandardOpenOption.TRUNCATE_EXISTING);
            b.deliver();refuses(()->b.offer.registerModelReply(),"private evidence changed");b.noArchive();}});
        test("changed native retirement rejects before raw archive",()->{try(Bound b=new Bound()){
            Files.write(((File)read(b.round,"directory")).toPath().resolve("native-request-retired.json"),bytes("{}"),StandardOpenOption.TRUNCATE_EXISTING);
            b.deliver();refuses(()->b.offer.registerModelReply(),"private evidence changed");b.noArchive();}});
        test("post-archive mutation fails actual second private binding",()->{try(Bound b=new Bound()){
            b.journal.afterRegistration=()->Files.write(((File)read(b.round,"directory")).toPath().resolve("raw.txt"),bytes("{}"),StandardOpenOption.TRUNCATE_EXISTING);
            b.deliver();refuses(()->b.offer.registerModelReply(),"private evidence changed");
            assertThat(b.rawRows()==1&&b.original.journal.rows.containsKey("native-calendar-model-registration.json"),"attempt retained");
            assertThat(read(b.offer,"modelRequest")==null&&b.offer.closed(),"no registered capability");}});
        test("duplicate callback closes original offer",()->{try(Bound b=new Bound()){
            b.deliver();b.deliver();assertThat(b.signal.ready==1&&b.signal.failed==1,"duplicate refused");refuses(()->b.offer.registerModelReply(),null);b.noArchive();}});
        test("callback clock before original offer rejects",()->{try(Bound b=new Bound()){
            b.original.clock.now=b.offer.offeredElapsed-1;b.deliver();assertThat(b.signal.failed==1,"backwards callback clock");b.noArchive();}});
        test("callback at original task D rejects",()->{try(Bound b=new Bound()){
            b.original.clock.now=b.original.deadline;b.deliver();assertThat(b.signal.failed==1,"expired callback clock");b.noArchive();}});
        test("arrival action deadline cannot renew at registration",()->{try(Bound b=new Bound()){
            b.deliver();b.original.clock.now=((Number)read(read(b.offer,"modelArrival"),"actionDeadlineElapsed")).longValue();
            refuses(()->b.offer.registerModelReply(),"expired");b.noArchive();}});
        test("slow raw journal cannot renew action deadline",()->{try(Bound b=new Bound()){
            b.deliver();Object arrival=read(b.offer,"modelArrival");b.journal.afterRaw=()->b.original.clock.now=((Number)read(arrival,"actionDeadlineElapsed")).longValue();
            refuses(()->b.offer.registerModelReply(),"expired");assertThat(b.rawRows()==1&&read(b.offer,"modelRequest")==null,"raw attempt only");}});
        test("cold and resident proofs cannot coexist",()->{try(Bound b=new Bound()){
            b.deliver();Object arrival=read(b.offer,"modelArrival");Object forgedCold=create(type("VlmInferenceAdapter$AcceptedRequest"),b.e.adapter,b.round,System.nanoTime());
            put(arrival,"accepted",forgedCold);refuses(()->b.offer.registerModelReply(),"one explicit original");b.noArchive();}});
        test("cancellation revokes retired model provenance",()->{try(Bound b=new Bound()){
            b.deliver();b.e.cancellation.cancel();refuses(()->b.offer.registerModelReply(),null);b.noArchive();}});
        test("real next request prevents old private cap substitution",()->{try(Bound b=new Bound()){
            b.deliver();Object next=b.e.round(b.image,b.grammar,b.callback,30000L);put(next,"process",b.e.process);put(next,"parent",read(b.round,"parent"));b.e.retire(next,b.raw);
            refuses(()->b.proof.requireBound(b.e.adapter,b.image,b.grammar),null);refuses(()->b.offer.registerModelReply(),null);b.noArchive();}});
    }
    interface Mutation{void change(Map<String,Object> m);}
    static void archiveTests()throws Exception{
        try(Bound b=new Bound()){
            Map<String,Object> baseline=b.proof.evidence();
            List<String> fields=Arrays.asList("schema","task_id","owner_sha256","observation_id","background_generation","request_id","raw_sha256","screen_sha256","grammar_sha256",
                "task_generation","generation","app_receipt_sha256","delivery_receipt_sha256","actual_private_adapter_request","grants_android_dispatch","date_or_business_verified",
                "lifecycle_mode","native_retired_sha256","request_nonce","request_sequence","native_request_retired","same_process_still_alive_at_acceptance","native_contract_valid",
                "process_exit_observed","generation_cleanup_known","generation_cleanup_verified","native_exit_code");
            for(String key:fields)test("archival v2 missing "+key,()->{
                Map<String,Object> m=cloneMap(baseline);m.remove(key);final int[] writes={0};
                refuses(()->new NativeCalendarDateProtocol(b.source).proposeRecorded(b.raw,b.proof.requestId(),PROJECT_END,PROJECT_END+1000,b.original.deadline,m,(leaf,v)->writes[0]++),null);
                assertThat(writes[0]==0,"bad v2 does not archive");});
            LinkedHashMap<String,Mutation> mutations=new LinkedHashMap<>();
            mutations.put("schema",m->m.put("schema","hepta.vlm.accepted-request.v0"));
            for(String key:Arrays.asList("owner_sha256","screen_sha256","grammar_sha256"))mutations.put("foreign "+key,m->m.put(key,new String(new char[64]).replace('\0','a')));
            for(String key:Arrays.asList("task_id","observation_id","request_id"))mutations.put("foreign "+key,m->m.put(key,fresh()));
            mutations.put("sequence zero",m->m.put("request_sequence",0));mutations.put("sequence overflow",m->m.put("request_sequence",65));mutations.put("sequence float",m->m.put("request_sequence",1.0));
            mutations.put("nonce",m->m.put("request_nonce","bad"));mutations.put("not retired",m->m.put("native_request_retired",false));
            for(String key:Arrays.asList("process_exit_observed","generation_cleanup_known","generation_cleanup_verified","grants_android_dispatch"))mutations.put(key+" true",m->m.put(key,true));
            mutations.put("exit zero",m->m.put("native_exit_code",0));
            for(Map.Entry<String,Mutation> change:mutations.entrySet())test("archival v2 rejects "+change.getKey(),()->{
                Map<String,Object> m=cloneMap(baseline);change.getValue().change(m);final int[] writes={0};
                refuses(()->new NativeCalendarDateProtocol(b.source).proposeRecorded(b.raw,b.proof.requestId(),PROJECT_END,PROJECT_END+1000,b.original.deadline,m,(leaf,v)->writes[0]++),null);
                assertThat(writes[0]==0,"bad v2 no archive");});
            test("valid archival Map alone cannot supply private Session proof",()->{
                final int[] writes={0};new NativeCalendarDateProtocol(b.source).proposeRecorded(b.raw,b.proof.requestId(),PROJECT_END,PROJECT_END+1000,b.original.deadline,cloneMap(baseline),
                    (leaf,v)->{writes[0]++;assertThat(Boolean.FALSE.equals(v.get("calendar_permit_issued")),"no permit");});
                assertThat(writes[0]==1,"format-only archive");refuses(()->b.offer.registerModelReply(),"one delivered private model receipt");b.noArchive();});
        }
    }
    static void taskTests()throws Exception{
        test("Engine refuses bare boolean or missing task capability",()->{try(EngineTask e=new EngineTask(fresh())){
            e.prepareFinish();refuses(()->e.lease.recordTaskExit(null),"private resident task retirement missing");
            refuses(()->e.lease.releaseAfterTerminalPublication(true),"has not proved full cleanup");assertThat(e.held(),"global slot retained");}});
        test("actual unstarted task publishes truthful terminal then releases",()->{try(EngineTask e=new EngineTask(fresh())){
            e.prepareFinish();e.finish();assertThat(!e.held()&&read(e.adapter,"task")==null,"actual terminal releases original slot");
            Map<String,Object> m=VlmResultContract.jsonObject(Files.readAllBytes(((File)read(e.task,"directory")).toPath().resolve("vlm-task-terminal.json")));
            assertThat(Boolean.FALSE.equals(m.get("process_started"))&&Boolean.FALSE.equals(m.get("all_started_process_exits_observed")),"no fake process exit");
            assertThat(m.get("actual_task_exit_code")==null&&Boolean.FALSE.equals(m.get("native_task_close_valid")),"no fake native CLOSE");
            assertThat(Boolean.TRUE.equals(m.get("cleanup_known"))&&Boolean.FALSE.equals(m.get("all_request_bindings_valid")),"unstarted cleanup not model success");}});
        test("changed original pending cannot release",()->{try(EngineTask e=new EngineTask(fresh())){
            e.prepareFinish();Files.write(((File)read(e.task,"directory")).toPath().resolve("vlm-task-pending.json"),bytes("{}"),StandardOpenOption.TRUNCATE_EXISTING);
            e.finish();assertThat(e.held()&&read(e.task,"residentTaskRetirement")==null,"no cap after changed pending");}});
        test("expired finalizer cannot renew D or release",()->{try(EngineTask e=new EngineTask(fresh())){
            e.prepareFinish();put(e.task,"finishDeadline",System.nanoTime()-1);e.finish();assertThat(e.held()&&read(e.task,"residentTaskRetirement")==null,"expired original budget");}});
        for(int stage=0;stage<=3;stage++){final int launchStage=stage;
            test("started child stage "+stage+" actual exit with missing identity keeps absence unknown",()->{
                CalendarInitialAdmissionActualReplay.Fixture original=new CalendarInitialAdmissionActualReplay.Fixture();
                try(EngineTask e=new EngineTask(TASK)){
                    NativeCalendarDateEnvelope source=NativeCalendarDateEnvelope.capture(goal,original.facts,original.image,profile,e.config,original.clock);
                    NativeAppSession.CalendarOffer offer=original.session.offerCalendarDate(source,e.adapter,original.clock,original.deadline);
                    DecisionGrammar grammar=offer.grammar();Signal signal=new Signal();LocalInference.Callback callback=offer.modelCallback(signal);
                    Object round=e.round(source.modelImage(),grammar,callback,30000L);
                    Path runner=e.dir.resolve("never-executed-cleanup-helper");privateWrite(runner,bytes("host fixture; cannot execute"));
                    OwnedGenerationScope scope=new OwnedGenerationScope(e.files.toFile(),runner.toFile(),e.lease.workerGeneration(),TASK,e.lease.scopeToken());
                    put(e.task,"residentScope",scope);e.launch(round,launchStage);put(e.task,"failed",true);
                    Path rd=((File)read(round,"directory")).toPath();Files.createDirectories(rd);
                    put(round,"finished",true);put(round,"appReceipt",e.stamp(rd.resolve("app-result.json"),bytes("{\"host\":\"failed launch\"}\n")));
                    put(round,"deliveryReceipt",e.stamp(rd.resolve("delivery-result.json"),bytes("{\"host\":\"failure delivered\"}\n")));
                    e.prepareFinish();e.finish();assertThat(!e.process.isAlive(),"actual original child exited");
                    Object ex=read(e.task,launchStage>=3?"residentExit":"residentAbortExit");
                    assertThat(ex!=null&&Boolean.TRUE.equals(read(ex,"observed")),"private actual exit retained");
                    Object absence=read(e.task,"residentAbsence");assertThat(absence!=null&&!((OwnedGenerationScope.Cleanup)absence).known,"missing identity => unknown absence");
                    assertThat(e.held()&&read(e.task,"residentTaskRetirement")==null,"global slot retained without absence proof");
                    assertThat(!Files.exists(e.generationDir().resolve("worker-generation.identity")),"no fake identity");
                    Map<String,Object> m=VlmResultContract.jsonObject(Files.readAllBytes(((File)read(e.task,"directory")).toPath().resolve("vlm-task-terminal.json")));
                    assertThat(Boolean.TRUE.equals(m.get("process_started"))&&Boolean.TRUE.equals(m.get("all_started_process_exits_observed")),"truthful actual exit in terminal");
                    assertThat(Boolean.FALSE.equals(m.get("cleanup_known"))&&Boolean.FALSE.equals(m.get("native_task_close_valid")),"failure not normal CLOSE");
                    try(java.util.stream.Stream<Path> entries=Files.list(e.generationDir())){assertThat(!entries.anyMatch(p->p.getFileName().toString().startsWith("generation-cleanup-")),"identity refusal before helper launch");}
                    offer.close();
                }
            });
        }
        test("foreign lease cannot reuse private task cap",()->{
            Object old;try(EngineTask e=new EngineTask(fresh())){e.prepareFinish();e.finish();old=read(e.task,"residentTaskRetirement");assertThat(old!=null,"actual private unstarted proof");}
            try(EngineTask e=new EngineTask(fresh())){e.prepareFinish();refuses(()->e.lease.recordTaskExit((VlmInferenceAdapter.ResidentTaskRetirement)old),"actual private resident task/exit/absence owner differs");
                assertThat(e.held(),"foreign lease does not release");}
        });
    }
    public static void main(String[] args)throws Exception{
        PYTHON=args[0];HELPER=args[1];OUT=Paths.get(args[2]);Files.createDirectories(OUT);
        CalendarInitialAdmissionActualReplay.originals=Paths.get(args[3]);
        CalendarInitialAdmissionActualReplay.work=Files.createDirectory(OUT.resolve("actual-frame-continuations"));
        CalendarInitialAdmissionActualReplay.load(Paths.get(args[4]));
        Path report=Paths.get(args[5]);Map<String,Object> result=new LinkedHashMap<>();boolean passed=false;
        try{sessionTests();archiveTests();taskTests();assertThat(android.system.Os.openCount()==0,"host descriptors closed");passed=true;}
        finally{
            result.put("schema","hepta.vlm.resident-private-binding-host.v1");result.put("passed",passed);result.put("cases",CASES);result.put("checks",CHECKS);
            result.put("results",RESULTS);result.put("actual_archived_frame_assertions",CalendarInitialAdmissionActualReplay.assertions);result.put("last_case",CASE);
            result.put("actual_final_jar_methods",Arrays.asList("private Adapter producer/requireBound","CalendarOffer callback/registerModelReply","Protocol rawReceipt",
                "Engine recordTaskExit/releaseAfterTerminalPublication","Adapter finishResidentTask","original OwnedGenerationScope.finish missing-identity refusal"));
            result.put("authored_ports",Arrays.asList("Android UID/GID namespace 10481","installed/currentness/clock","Context/engine admission setup","prior accepted request state","unprojected full-frame model claim"));
            result.put("actual_process_channel_retirement",true);result.put("actual_host_descriptors_and_terminal_publication",true);
            result.put("actual_sdk_inference",false);result.put("full_Adapter_execute",false);result.put("android_generation_absence_positive",false);
            result.put("input_or_phone_operations",0);result.put("date_or_business_success",false);result.put("host_fixture_reset_is_not_release_evidence",true);
            Files.write(report,json(result),StandardOpenOption.CREATE_NEW);
            System.out.println("resident binding cases="+CASES+" checks="+CHECKS+" passed="+passed+" last="+CASE);
        }
    }
}
