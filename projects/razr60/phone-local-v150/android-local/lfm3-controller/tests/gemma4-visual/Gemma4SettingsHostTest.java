package org.trillionnium.hepta.local;

import android.app.ActivityManager;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/** Current Engine/RuntimeInferenceAdapter/settings execution; inherited Android and positive
 * model-loading ports remain explicit. Real negative file and memory checks run unchanged. */
public final class Gemma4SettingsHostTest {
    private static final ModelProfile P=ModelProfile.GEMMA4_E2B_VL;
    private static final byte[] ORIGINAL=("{\n \"threads\":4, \"context_tokens\":8192,\n \"compute\":\"npu\", \"schema\":\"hepta.local-runtime.v1\"\n}\n").getBytes(StandardCharsets.UTF_8);
    private static Path root;private static int assertions,ids;private static JSONArray priorMenu;
    private static final JSONArray rows=new JSONArray();
    private static final List<Env> envs=new ArrayList<Env>();
    private static final List<LocalModelEngine> engines=new ArrayList<LocalModelEngine>();
    private interface Work{void run()throws Exception;}
    private static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    private static String failure(Work work)throws Exception{
        try{work.run();throw new AssertionError("actual refusal required");}catch(Exception e){return e.getMessage();}
    }
    private static void rejects(Work work)throws Exception{failure(work);check(true,"actual production operation refused");}
    private static void test(String name,Work work)throws Exception{
        Os.reset();Looper.resetMain();Handler.reset();LocalProbeApplication.permissionBlocked=false;
        ActivityManager.low=false;ActivityManager.available=12L<<30;VlmInferenceAdapter.throwAfterBegin=false;
        int before=assertions;JSONObject row=new JSONObject().put("name",name);rows.put(row);
        try{work.run();row.put("passed",true);}catch(Throwable t){row.put("passed",false).put("error",t.toString());throw t;}
        finally{row.put("assertions",assertions-before);Os.reset();}
    }
    private static String id(){return String.format(java.util.Locale.ROOT,"%032x",++ids);}
    private static String repeat(char x){char[] c=new char[64];Arrays.fill(c,x);return new String(c);}
    private static void write(Path p,byte[] b)throws Exception{
        Files.write(p,b,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
        Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------"));
    }
    private static Path fresh(String name)throws Exception{
        Path p=root.resolve(name);Files.createDirectory(p);Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rwx------"));
        Files.createDirectory(p.resolve("model"));Files.setPosixFilePermissions(p.resolve("model"),PosixFilePermissions.fromString("rwx------"));
        write(p.resolve("model/runtime-config.json"),ORIGINAL);return p;
    }
    private static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static Object delegate(LocalInference r)throws Exception{return field(field(r,"binding"),"delegate");}
    private static ThreadPoolExecutor executor(LocalModelEngine e)throws Exception{
        Field f=LocalModelEngine.class.getDeclaredField("executor");f.setAccessible(true);return(ThreadPoolExecutor)f.get(e);
    }
    private static LocalRuntimeConfig config(){return new LocalRuntimeConfig(P,"npu",8192,4,false);}
    private static LocalModelEngine real(Path files){
        LocalModelEngine e=new LocalModelEngine(new LocalProbeApplication(files.toFile()));engines.add(e);return e;
    }
    private static void sparse(Path p,long size)throws Exception{
        try(RandomAccessFile f=new RandomAccessFile(p.toFile(),"rw")){f.setLength(size);}
        Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------"));
    }
    private static final class Env {
        final Path files;final LocalProbeApplication app;final PositiveAssetBoundaryEngine engine;
        final HeptaAccessibilityService service;final OwnerButtons ui;final LocalTaskController controller;
        Env(String name)throws Exception{
            files=fresh(name);app=new LocalProbeApplication(files.toFile());engine=new PositiveAssetBoundaryEngine(app);
            app.model=engine;service=new HeptaAccessibilityService(app);app.modelSettings=new LocalModelSettings(app,engine);
            ui=new OwnerButtons(app);controller=service.taskController(engine);envs.add(this);
        }
        byte[] bytes()throws Exception{return Files.readAllBytes(files.resolve("model/runtime-config.json"));}
        void awaitSettings()throws Exception{
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.modelSettings.isBusy()){Handler.drain();if(System.nanoTime()>end)throw new AssertionError("original settings callback deadline");Thread.sleep(1);}
            Handler.drain();
        }
        void menu()throws Exception{
            AlertDialog.last=null;ui.choose();check(AlertDialog.last!=null&&AlertDialog.last.labels.length==11,"one explicit appended Gemma visual choice");
            check(priorMenu.length()==10,"exact original ten labels");
            for(int i=0;i<10;i++)check(AlertDialog.last.labels[i].equals(priorMenu.getString(i)),"original label/order "+i+" retained byte-for-byte");
            check(AlertDialog.last.labels[10].startsWith("Gemma 4 E2B · 图像工具"),"new explicit visual label");
        }
        void choose()throws Exception{menu();AlertDialog.last.choose(10);AlertDialog.last.confirm();awaitSettings();}
        void restore()throws Exception{AlertDialog.last=null;ui.restore();check(AlertDialog.last!=null,"actual restore owner button");AlertDialog.last.confirm();awaitSettings();}
        void close()throws Exception{app.modelSettings.close();engine.close();if(!executor(engine).awaitTermination(3,TimeUnit.SECONDS))throw new IllegalStateException("actual engine executor did not terminate");}
    }
    private static void cases()throws Exception {
        test("exact-explicit-v3-and-independent-profile",()->{
            check(LocalRuntimeConfig.defaults().profile==ModelProfile.LFM3,"LF3 default retained");
            check(P!=ModelProfile.GEMMA4_E2B&&P.visual()&&!ModelProfile.GEMMA4_E2B.visual(),"independent visual route preserves original text profile");
            check(P.sha256.equals(ModelProfile.GEMMA4_E2B.sha256)&&P.bytes==ModelProfile.GEMMA4_E2B.bytes,"same exact official language bytes reused");
            check(P.minimumAvailableBytes==(6L<<30)&&P.visualDirectory().equals("gemma4-e2b-vl-model"),"six GiB floor and separate private visual directory");
            rejects(()->ModelProfile.GEMMA4_E2B.visualDirectory());
            JSONObject raw=new JSONObject(new String(RuntimeConfigTransaction.selectedVisualTools(P.id,"npu"),StandardCharsets.UTF_8));
            check(raw.length()==6&&raw.getString("schema").equals("hepta.local-runtime.v3")&&raw.getString("model_profile").equals(P.id),"exact six-field explicit runtime identity");
            check(raw.getString("visual_mode").equals("tools")&&raw.getString("compute").equals("npu")&&raw.getInt("context_tokens")==8192&&raw.getInt("threads")==4,"exact bounded NPU tools configuration");
            check(config().nativeCalendarToolsConfiguration(),"candidate participates in original config admission only");
            rejects(()->new LocalRuntimeConfig(P,"npu",8192,4));
            rejects(()->new LocalRuntimeConfig(P,"npu",8192,4,true));
            rejects(()->RuntimeConfigTransaction.selected(P.id,"npu"));
            rejects(()->RuntimeConfigTransaction.selectedVisualTools(P.id,"gpu"));
            rejects(()->new LocalRuntimeConfig(P,"npu",4096,4,false));
        });
        test("actual-global-menu-save-and-exact-restore",()->{
            Env e=new Env("save");LocalModelEngine.RuntimeGeneration prior=e.engine.runtimeGeneration();
            e.choose();LocalModelEngine.RuntimeGeneration current=e.engine.runtimeGeneration();
            check(current!=prior&&current.config.profile==P&&!current.config.visualObservationOnly,"current real settings publishes fresh visual generation");current.source.unchanged();
            check(e.engine.verifications==1&&e.engine.selected.profile==P,"one declared positive asset endpoint receives exact profile");
            check(e.controller==e.service.taskController(e.engine),"cached service controller unchanged");
            e.menu();check(AlertDialog.last.checked==10,"reopened menu selects actual Gemma profile");
            e.restore();check(Arrays.equals(ORIGINAL,e.bytes())&&e.engine.configuration().profile==ModelProfile.LFM3,"exact original config whitespace restored");
        });
        test("current-runtime-router-retains-frame-and-task-lease",()->{
            Env e=new Env("router");e.choose();String task=id();e.controller.begin(task);
            Object d=delegate(e.controller.inference);check(d instanceof VlmInferenceAdapter,"current RuntimeInferenceAdapter selects visual port");
            VlmInferenceAdapter visual=(VlmInferenceAdapter)d;
            check(visual.config.profile==P&&e.controller.inference.acceptsObservedImage()&&e.controller.inference.modelOutputDispatchAllowed(),"exact selected visual tools config reaches original router");
            LocalInference.CurrentFrame frame=new LocalInference.CurrentFrame(e.files.resolve("host-frame.png").toFile(),task,
                    repeat('a'),"host-observation","host-background","com.example.host",repeat('b'),10,10,222,7,0,1,"{}".getBytes(StandardCharsets.UTF_8),()->{});
            e.controller.inference.generateObserved("p","s",frame,null,1,1000,null);
            check(visual.observed==frame,"same immutable frame forwarded without rebinding");
            check(e.controller.finish().cleanupKnown&&!e.engine.isBusy(),"actual task external lease released only after known cleanup");
        });
        test("unknown-cleanup-blocks-switch-and-cancel-preserves-generation",()->{
            Env e=new Env("unknown");e.choose();LocalModelEngine.RuntimeGeneration generation=e.engine.runtimeGeneration();
            e.controller.begin(id());VlmInferenceAdapter visual=(VlmInferenceAdapter)delegate(e.controller.inference);visual.known=false;
            check(!e.controller.finish().cleanupKnown&&e.engine.isBusy(),"unknown cleanup retains actual lease");
            rejects(()->e.app.modelSettings.start(ModelProfile.LFM3.id,"npu",false));
            check(e.engine.runtimeGeneration()==generation,"failed switch cannot replace current task generation");
            e.controller.inference.cancelTask();check(visual.cancelled,"original cancellation reaches current delegate");
            visual.known=true;check(e.controller.finish().cleanupKnown&&!e.engine.isBusy(),"known cleanup permits release");
        });
        test("actual-six-gib-low-memory-and-fresh-reread",()->{
            check(!MemoryAvailability.fromText(0,12L<<30,false,"MemTotal: 12582912 kB\nMemAvailable: 6291455 kB\n").admits(P.minimumAvailableBytes),"actual parser rejects below six GiB");
            check(MemoryAvailability.fromText(0,12L<<30,false,"MemTotal: 12582912 kB\nMemAvailable: 6291456 kB\n").admits(P.minimumAvailableBytes),"actual parser accepts exact engineering floor");
            Path files=fresh("memory");LocalModelEngine engine=real(files);LocalModelEngine.SettingsReservation lease=engine.reserveSettings(false);
            try{
                ActivityManager.available=(6L<<30)-1024;ActivityManager.low=false;
                check(failure(()->engine.verifySettingsModel(lease,config())).contains("available memory"),"real candidate preflight rejects fresh below-floor sample before assets");
                ActivityManager.available=12L<<30;ActivityManager.low=true;
                check(failure(()->engine.verifySettingsModel(lease,config())).contains("available memory"),"lowMemory veto retained");
                ActivityManager.available=6L<<30;ActivityManager.low=false;
                String next=failure(()->engine.verifySettingsModel(lease,config()));
                check(next!=null&&!next.contains("available memory"),"fresh above-floor reread reaches actual missing-assets refusal, without claiming model loading");
                check(!Files.exists(files.resolve(P.visualDirectory()))&&!RuntimeConfigTransaction.pending(files.toFile()),"failed checks create no visual assets or config transaction");
                check(Arrays.equals(ORIGINAL,Files.readAllBytes(files.resolve("model/runtime-config.json"))),"failed checks preserve exact original runtime bytes");
            }finally{ActivityManager.low=false;lease.requireOwned();engine.finishSettings(lease,true);}
        });
        for(String kind:new String[]{"missing","gui-projector","lfm-projector"}){
            final String variant=kind;
            test("actual-gemma-assets-"+kind+"-refuse-before-hash",()->{
                Path files=fresh("asset-"+variant),dir=files.resolve(P.visualDirectory());Files.createDirectory(dir);Files.setPosixFilePermissions(dir,PosixFilePermissions.fromString("rwx------"));
                VlmResultContract.Profile p=VlmResultContract.named(P.id);Path model=dir.resolve(P.fileName),projector=dir.resolve(p.projectorFilename);
                sparse(model,P.bytes);if(!variant.equals("missing"))sparse(projector,variant.equals("gui-projector")?VlmResultContract.GUI_OWL_4B.projectorBytes:VlmResultContract.LFM3_VL_2B.projectorBytes);
                LocalModelEngine engine=real(files);LocalModelEngine.SettingsReservation lease=engine.reserveSettings(false);
                try{rejects(()->engine.verifySettingsModel(lease,config()));check(Arrays.equals(ORIGINAL,Files.readAllBytes(files.resolve("model/runtime-config.json")))&&!RuntimeConfigTransaction.pending(files.toFile()),"foreign projector publishes no runtime config");}
                finally{lease.requireOwned();engine.finishSettings(lease,true);Files.deleteIfExists(projector);Files.deleteIfExists(model);}
            });
        }
        test("text-only-directory-cannot-stand-in-for-visual-assets",()->{
            Path files=fresh("text-assets");Path text=files.resolve("model").resolve(ModelProfile.GEMMA4_E2B.fileName);sparse(text,ModelProfile.GEMMA4_E2B.bytes);
            LocalModelEngine engine=real(files);LocalModelEngine.SettingsReservation lease=engine.reserveSettings(false);
            try{rejects(()->engine.verifySettingsModel(lease,config()));check(!Files.exists(files.resolve(P.visualDirectory())),"no directory fallback to text route");}
            finally{lease.requireOwned();engine.finishSettings(lease,true);Files.deleteIfExists(text);}
        });
        test("candidate-asset-refusal-restores-original-pointer",()->{
            Env e=new Env("rollback");e.engine.reject=true;e.choose();
            check(Arrays.equals(ORIGINAL,e.bytes())&&e.engine.configuration().profile==ModelProfile.LFM3,"actual transaction rolls back exact original text bytes");
            check(!e.engine.isBusy()&&!e.engine.settingsBlocked()&&!RuntimeConfigTransaction.pending(e.files.toFile()),"failed candidate is not published or left busy");
        });
    }
    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectory(root);priorMenu=new JSONArray(new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8));
        boolean pass=false;Throwable error=null;
        try{cases();pass=true;}catch(Throwable t){error=t;t.printStackTrace();}
        finally{
            for(Env e:envs)try{e.close();}catch(Exception t){pass=false;if(error==null)error=t;t.printStackTrace();}
            for(LocalModelEngine e:engines)try{e.close();if(!executor(e).awaitTermination(3,TimeUnit.SECONDS))throw new AssertionError("real engine did not terminate");}catch(Throwable t){pass=false;if(error==null)error=t;t.printStackTrace();}
        }
        JSONObject result=new JSONObject().put("schema","hepta.gemma4visual086.settings-host.v1").put("all_pass",pass).put("cases",rows).put("case_count",rows.length()).put("assertions",assertions)
            .put("actual_current_engine_settings_and_runtime_router",true).put("positive_model_loading_and_android_io_are_declared_ports",true)
            .put("actual_negative_memory_and_asset_checks",true).put("synthetic_kernel_memory_reads",VisualSettingsMemoryInput.evidence())
            .put("complete_ram_peak_measured",false).put("android_runtime",false).put("native_model_executed",false).put("phone_operations",0)
            .put("error",error==null?JSONObject.NULL:error.toString());
        Files.write(root.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println("Gemma settings "+pass+" cases="+rows.length()+" assertions="+assertions);if(!pass)System.exit(1);
    }
}
