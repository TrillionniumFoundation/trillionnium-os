package org.trillionnium.hepta.local;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** The two real fixed assets use the real importer and bounded rejection paths.
 * Small successful payloads exercise only the same private-file transaction, not a model import. */
public final class Gemma4ImportHostTest {
    private static final ModelProfile P=ModelProfile.GEMMA4_E2B_VL;
    private static final String DIR="gemma4-e2b-vl-model";
    private static final byte[] DATA=new byte[197321];
    private static final byte[] OLD="existing-good-model-remains-readable".getBytes(StandardCharsets.UTF_8);
    private static final byte[] CONFIG=("{\"schema\":\"hepta.local-runtime.v1\",\"compute\":\"npu\",\"context_tokens\":8192,\"threads\":4}\n").getBytes(StandardCharsets.UTF_8);
    private static final ModelImportStream.Cancellation LIVE=()->false;
    private static final JSONArray rows=new JSONArray();private static Path root;private static int assertions;
    private interface Work{void run()throws Exception;}
    private static void check(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static void reject(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(Exception e){refused=true;}check(refused,"actual production refusal required");
    }
    private static void test(String name,Work work)throws Exception{
        Os.reset();Handler.reset();Looper.resetMain();LocalProbeApplication.permissionBlocked=false;HeptaAccessibilityService.current=null;
        int n=assertions;JSONObject row=new JSONObject().put("name",name);rows.put(row);
        try{work.run();row.put("passed",true);}catch(Throwable t){row.put("passed",false).put("error",t.toString());throw t;}
        finally{row.put("assertions",assertions-n);Os.reset();}
    }
    private static String sha(byte[] bytes){return MobiMindContract.sha(bytes);}
    private static void write(Path p,byte[] b)throws Exception{
        Files.write(p,b,StandardOpenOption.CREATE_NEW);Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------"));
    }
    private static Path fresh(String name)throws Exception{
        Path p=Files.createDirectory(root.resolve(name));Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rwx------"));
        Path m=Files.createDirectory(p.resolve("model"));Files.setPosixFilePermissions(m,PosixFilePermissions.fromString("rwx------"));
        write(m.resolve("old-good.gguf"),OLD);write(m.resolve("runtime-config.json"),CONFIG);return p;
    }
    private static LocalModelImportFile.Pin small(){return new LocalModelImportFile.Pin("fixture/gemma-visual",DIR,"fixture.gguf",DATA.length,sha(DATA));}
    private static void clean(Path p)throws Exception{
        check(!LocalModelImportFile.pending(p.toFile()),"pending marker absent");
        try(java.util.stream.Stream<Path>s=Files.walk(p)){check(s.noneMatch(x->x.getFileName().toString().startsWith(".hepta-import-")),"all owned partials absent");}
        check(Arrays.equals(OLD,Files.readAllBytes(p.resolve("model/old-good.gguf"))),"old model bytes unchanged");
        check(Arrays.equals(CONFIG,Files.readAllBytes(p.resolve("model/runtime-config.json"))),"runtime config unchanged");
    }
    private static void pump(BooleanSupplier done)throws Exception{
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
        while(!done.getAsBoolean()){Handler.drain();if(System.nanoTime()>until)throw new AssertionError("original bounded importer wait");Thread.sleep(2);}
        Handler.drain();
    }
    private static final class Session implements AutoCloseable {
        final LocalProbeApplication app;final LocalModelEngine engine;final LocalModelImport importer;final ExecutorService executor;
        Session(Path p,LocalModelImport.InputSource input){
            app=new LocalProbeApplication(p.toFile());engine=new LocalModelEngine(app);executor=Executors.newSingleThreadExecutor();
            importer=new LocalModelImport(app,engine,input,executor);
        }
        public void close(){
            importer.close();engine.close();
            try{if(!executor.awaitTermination(3,TimeUnit.SECONDS))throw new IllegalStateException("owned import executor remains active");}
            catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("import join interrupted",e);}
        }
    }
    private static void cases()throws Exception{
        test("fixed-eight-prefix-and-exact-two-official-assets",()->{
            String[] old={ModelProfile.LFM3.id+"/model",ModelProfile.LFM25_8B_A1B.id+"/model",ModelProfile.GUI_OWL_4B.id+"/model",ModelProfile.GUI_OWL_4B.id+"/projector",ModelProfile.LFM3_VL_2B.id+"/model",ModelProfile.LFM3_VL_2B.id+"/projector",ModelProfile.QWEN35_4B.id+"/model",LocalModelImportAsset.MOBI047_BUNDLE};
            List<LocalModelImportAsset> all=LocalModelImportAsset.all();check(all.size()==10,"exact old eight plus two");
            for(int i=0;i<old.length;i++)check(all.get(i).id.equals(old[i]),"complete original prefix "+i);
            check(all.get(7).bundle&&all.get(7).pin==null,"original fixed bundle unchanged");
            LocalModelImportAsset model=all.get(8),projector=all.get(9);VlmResultContract.Profile v=VlmResultContract.named(P.id);
            check(model==LocalModelImportAsset.named(P.id+"/model")&&projector==LocalModelImportAsset.named(P.id+"/projector")&&!model.bundle&&!projector.bundle,"closed model/projector identities");
            check(model.pin.directory.equals(DIR)&&projector.pin.directory.equals(DIR),"one exact private visual directory");
            check(model.pin.filename.equals(P.fileName)&&model.pin.bytes==3349516256L&&model.pin.sha256.equals("fa401b55b07ee70a54c6dae3903c783a6e65064312529ea57175cb5f8dec6634"),"real complete primary file pin");
            check(projector.pin.filename.equals(v.projectorFilename)&&projector.pin.bytes==986833664L&&projector.pin.sha256.equals("021059cce659fe7f9170d5599761d7bbaf644b798dab9503aca30dc43e6beb14"),"independent actual projector pin");
            check(model.pin.bytes+projector.pin.bytes==4336349920L,"exact separate offline asset size");
            check(LocalModelImportFile.recoveryPin(model.id)==model.pin&&LocalModelImportFile.recoveryPin(projector.id)==projector.pin,"recovery uses the same closed actual pins");
        });
        test("unknown-identity-and-nonliteral-directory-remain-refused",()->{
            for(String id:new String[]{"external/model",P.id+"/weights",P.id+"/projector/other","../"+P.id+"/model"})reject(()->LocalModelImportAsset.named(id));
            for(String dir:new String[]{"../"+DIR,"/"+DIR,DIR+"/child",DIR+"/",DIR+"-other"})reject(()->new LocalModelImportFile.Pin("fixture/model",dir,"fixture.gguf",DATA.length,sha(DATA)));
            reject(()->new LocalModelImportFile.Pin("fixture/model",DIR,"../fixture.gguf",DATA.length,sha(DATA)));
            reject(()->new LocalModelImportFile.Pin("fixture/model",DIR,"fixture.gguf",0,sha(DATA)));
        });
        test("actual-small-private-file-transaction-in-new-directory",()->{
            Path p=fresh("publish");LocalModelImportFile.Stage stage=LocalModelImportFile.begin(p.toFile(),small());
            stage.copy(new ByteArrayInputStream(DATA),LIVE,null);stage.publish(LIVE);
            Path target=p.resolve(DIR).resolve("fixture.gguf");
            check(Arrays.equals(DATA,Files.readAllBytes(target)),"small fixture bytes published exactly");
            check(((Number)Files.getAttribute(target,"unix:nlink")).intValue()==1&&Files.getPosixFilePermissions(target).equals(PosixFilePermissions.fromString("rw-------")),"original single-link private final file");
            long inode=((Number)Files.getAttribute(target,"unix:ino")).longValue();
            reject(()->LocalModelImportFile.begin(p.toFile(),small()));
            check(((Number)Files.getAttribute(target,"unix:ino")).longValue()==inode&&Arrays.equals(DATA,Files.readAllBytes(target)),"existing destination cannot be replaced");
            clean(p);
        });
        test("cancel-before-publication-cleans-owned-new-directory-partial",()->{
            Path p=fresh("cancel-publish");LocalModelImportFile.Stage stage=LocalModelImportFile.begin(p.toFile(),small());
            stage.copy(new ByteArrayInputStream(DATA),LIVE,null);reject(()->stage.publish(()->true));stage.abort();
            check(!Files.exists(p.resolve(DIR).resolve("fixture.gguf")),"cancelled input never published");clean(p);
        });
        test("new-directory-symlink-does-not-authorize-another-directory",()->{
            Path p=fresh("symlink"),outside=Files.createDirectory(p.resolve("outside"));Files.setPosixFilePermissions(outside,PosixFilePermissions.fromString("rwx------"));
            Files.createSymbolicLink(p.resolve(DIR),outside);
            reject(()->LocalModelImportFile.begin(p.toFile(),small()));check(!LocalModelImportFile.pending(p.toFile()),"no marker before directory authority");
            try(java.util.stream.Stream<Path>s=Files.list(outside)){check(s.count()==0,"outside directory unchanged");}
            Files.delete(p.resolve(DIR));clean(p);
        });
        for(String suffix:new String[]{"model","projector"}){
            final String part=suffix;
            test("real-fixed-"+part+"-short-document-refuses-with-cleanup",()->{
                Path p=fresh("short-"+part);AtomicInteger opens=new AtomicInteger(),closed=new AtomicInteger();
                try(Session s=new Session(p,uri->{opens.incrementAndGet();return new ByteArrayInputStream(DATA){@Override public void close(){closed.incrementAndGet();}};})){
                    s.importer.start(P.id+"/"+part,Uri.parse("content://fixture/gemma-"+part));
                    check(s.importer.isBusy()&&s.engine.isBusy(),"original shared settings slot held while reading");
                    pump(()->!s.importer.isBusy());
                    check(opens.get()==1&&closed.get()==1&&!s.engine.isBusy(),"one original input closes before lease release");
                    check(s.importer.state().startsWith("导入未完成"),"short data is never a model qualification");
                    check(!Files.exists(p.resolve(DIR).resolve(LocalModelImportAsset.named(P.id+"/"+part).pin.filename)),"no fixed model/projector published");clean(p);
                }
            });
        }
        test("real-fixed-import-cancel-keeps-lease-until-provider-returns",()->{
            Path p=fresh("cancel-provider");CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);AtomicInteger closed=new AtomicInteger();
            try(Session s=new Session(p,uri->{entered.countDown();if(!release.await(8,TimeUnit.SECONDS))throw new java.io.IOException("fixture provider timeout");return new ByteArrayInputStream(DATA){@Override public void close(){closed.incrementAndGet();}};})){
                try{
                    s.importer.start(P.id+"/model",Uri.parse("content://fixture/gemma-cancel"));pump(()->entered.getCount()==0);
                    s.importer.cancel();check(s.importer.isBusy()&&s.engine.isBusy(),"cancellation does not pretend blocked document I/O stopped");
                    reject(()->s.engine.reserveSettings(false));release.countDown();pump(()->!s.importer.isBusy());
                    check(closed.get()==1&&!s.engine.isBusy(),"provider close and cleanup precede actual slot release");
                    check(!Files.exists(p.resolve(DIR).resolve(P.fileName)),"cancelled fixed asset absent");clean(p);
                }finally{release.countDown();}
            }
        });
    }
    public static void main(String[] args)throws Exception{
        for(int i=0;i<DATA.length;i++)DATA[i]=(byte)(i%251);
        root=Paths.get(args[0]);Files.createDirectory(root);boolean pass=false;Throwable error=null;
        try{cases();pass=true;}catch(Throwable t){error=t;t.printStackTrace();}
        JSONObject report=new JSONObject().put("schema","hepta.gemma4visual086.import-host.v1").put("all_pass",pass).put("cases",rows).put("case_count",rows.length()).put("assertions",assertions)
            .put("real_fixed_asset_rejection_and_cancellation",true).put("successful_private_transaction_uses_explicit_small_nonmodel_pin",true)
            .put("full_model_import_executed",false).put("model_inference",false).put("android_runtime",false).put("phone_operations",0).put("error",error==null?JSONObject.NULL:error.toString());
        Files.write(root.resolve("RESULT.json"),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println("Gemma import "+pass+" cases="+rows.length()+" assertions="+assertions);if(!pass)System.exit(1);
    }
}
