package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Real picker, preference serialization and Start/configuration transaction.
 * Package/assets/process/scheduling IO retain the original declared host ports.
 * A scheduled selection is not a granted action or a completed business task. */
public final class Gemma4ToolsHostTest {
    private static final String OWNER="在携程查询2026-11-30北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。";
    private static final String BASE=NativeCtripFlightPage.BASE_APK_SHA256;
    private static final String HASH=String.join("",Collections.nCopies(64,"a"));
    private static final List<JSONObject> cases=new ArrayList<JSONObject>();
    private static Path root;
    private static int assertions;
    private interface Work {void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void rejects(Work work)throws Exception {
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}
        check(refused,"actual production refusal required");
    }
    private static void test(String name,Work work){
        int before=assertions;JSONObject item=new JSONObject().put("name",name);cases.add(item);
        try{work.run();item.put("passed",true);}catch(Throwable e){item.put("passed",false).put("error",e.toString());e.printStackTrace();}
        item.put("assertions",assertions-before);
    }
    private static ProfileTarget profile(int user,long serial,long version,Map<String,String> hashes){
        return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),
                user*100000+10367,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/SyntheticActivity",version,hashes,Collections.singleton(HASH));
    }
    private static ProfileTarget exact(){return profile(10,10,NativeCtripFlightPage.VERSION_CODE,Collections.singletonMap("base",BASE));}
    private static final class Env implements AutoCloseable {
        final File directory;final LocalProbeApplication app;final MainActivity ui;
        final BackgroundAutoTargetPreferences.Entry original;final LocalModelEngine.RuntimeGeneration prior;
        Env(String name,ModelProfile old,ProfileTarget profile,String owner)throws Exception {
            directory=root.resolve(name).toFile();check(directory.mkdir(),"exclusive fixture directory");
            android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"model directory");android.system.Os.chmod(model.getPath(),0700);
            byte[] raw=old.visual()?RuntimeConfigTransaction.selectedVisualTools(old.id,"npu"):RuntimeConfigTransaction.selected(old.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),raw);
            File image=new File(directory,ModelProfile.GEMMA4_E2B_VL.visualDirectory());check(image.mkdir(),"declared image assets facade");
            Files.write(new File(image,ModelProfile.GEMMA4_E2B_VL.fileName).toPath(),new byte[]{1});
            Files.write(new File(image,VlmResultContract.named(ModelProfile.GEMMA4_E2B_VL.id).projectorFilename).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);original=BackgroundAutoTargetPreferences.captureProfile(profile);
            check(original.modelProfile.equals(ModelProfile.GUI_OWL_4B.id),"existing Ctrip default remains GUI-Owl");
            ui=new MainActivity(app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(original)),owner);
            prior=app.model.runtimeGeneration();
            ProfileCatalogueClient.actual=profile;ProfileCatalogueClient.listed=Collections.singletonList(profile);
        }
        android.app.AlertDialog picker()throws Exception {
            android.app.AlertDialog.shown=null;ui.openTargetPicker();
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while(android.app.AlertDialog.shown==null&&System.nanoTime()<end)android.os.Handler.pump();
            check(android.app.AlertDialog.shown!=null,"actual catalogue/picker reached original UI");
            return android.app.AlertDialog.shown;
        }
        void saveVisual()throws Exception {
            android.app.AlertDialog dialog=picker();int visual=dialog.row("携程","Gemma 4 E2B"),gui=dialog.row("携程","GUI-Owl"),lfm=dialog.row("携程","LFM3-VL");
            check(visual>=0&&gui>=0&&lfm>=0&&visual!=gui&&visual!=lfm,"one extra explicit model row with both old visual choices");
            if(!dialog.checked(visual))dialog.tap(visual);dialog.bindVisibleRows();
            check(dialog.checked(visual)&&!dialog.checked(gui)&&!dialog.checked(lfm),"original one-model-per-instance behavior");dialog.save();
            BackgroundAutoTargetPreferences.Entry actual=BackgroundAutoTargetPreferences.load(app).entry(original.instanceKey);
            check(actual.modelProfile.equals(ModelProfile.GEMMA4_E2B_VL.id)&&actual.choice.profileTarget.same(original.choice.profileTarget),"saved model with complete installed-instance wire");
            check(app.tasks.schedules==0&&app.model.verificationCalls==0,"saving does not start inference or task");
        }
        void hold(){app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);}
        void started()throws Exception {
            check(ui.start(),"one original visible Start begins preparation");
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<end)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&ui.pending()&&app.modelSettings.isBusy(),"real settings worker at declared asset endpoint");
            check(app.tasks.schedules==0,"no schedule before actual settings publish");
        }
        void finish()throws Exception {
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<end)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"settings callback drained");
        }
        void noTask(){check(app.tasks.schedules==0&&!ui.pending(),"invalidated preparation schedules nothing");ui.onLocalModelSettingsChanged();check(app.tasks.schedules==0,"late callback cannot revive a refused Start");}
        public void close(){if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();app.modelSettings.close();app.model.close();ProfileCatalogueClient.listed=null;ProfileCatalogueClient.actual=null;}
    }

    private static void require(Env e,String owner)throws Exception{
        BackgroundSession.Selection s=e.app.tasks.selection;
        LocalTaskController.requireLfm3VlToolsSelection(e.app.model.configuration(),owner,
                TaskAuthorization.parse(owner).forExecutionSelection(s),s,s.taskTarget.nativeGoal);
    }
    public static void main(String[] args)throws Exception {
        root=Paths.get(args[0]);Files.createDirectory(root);android.system.Os.chmod(root.toString(),0700);
        test("gemma4visual-exact-profile-preference-wire-and-default",()->{
            ProfileTarget p=exact();BackgroundAutoTargetPreferences.Entry old=BackgroundAutoTargetPreferences.captureProfile(p);
            BackgroundAutoTargetPreferences.Entry next=old.withModel(ModelProfile.GEMMA4_E2B_VL);
            check(old.modelProfile.equals(ModelProfile.GUI_OWL_4B.id)&&next.modelLabel().contains("携程只读")&&next.modelLabel().contains("实验"),"unchanged default and explicit experimental scope");
            String raw=BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(next)));
            BackgroundAutoTargetPreferences.Entry decoded=BackgroundAutoTargetPreferences.decode(raw).entry(next.instanceKey);
            check(decoded.choice.profileTarget.same(p)&&decoded.choice.profileTarget.fullUid==1010367&&decoded.identitySha256.equals(next.identitySha256),"complete user/serial/fullUID/APK/signers survive original serializer");
            check(!old.identitySha256.equals(next.identitySha256),"model choice changes exact preference identity");
            check(ModelProfile.GEMMA4_E2B_VL.minimumAvailableBytes==(6L<<30),"six GiB engineering floor is not relaxed for target selection");
        });
        test("gemma4visual-real-picker-cancel-save-reopen-restore-no-implicit-start",()->{
            try(Env e=new Env("picker",ModelProfile.LFM3,exact(),OWNER)){
                String original=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                android.app.AlertDialog d=e.picker();int row=d.row("携程","Gemma 4 E2B");check(row>=0,"actual candidate row");d.tap(row);d.cancel();
                check(original.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"cancel exact previous preferences");
                e.saveVisual();d=e.picker();check(d.checked(d.row("携程","Gemma 4 E2B")),"reopened actual preference");
                d.tap(d.row("携程","GUI-Owl"));d.save();
                check(original.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"restore exact original saved list");
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"all preference editing remains non-executing");
            }
        });
        for(final ModelProfile old:Arrays.asList(ModelProfile.LFM3,ModelProfile.GUI_OWL_4B))
            test("gemma4visual-real-start-from-"+old.id+"-current-selection-guard",()->{
                try(Env e=new Env("start-"+old.id,old,exact(),OWNER)){
                    e.saveVisual();String saved=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                    e.hold();e.started();e.finish();LocalModelEngine.RuntimeGeneration current=e.app.model.runtimeGeneration();
                    check(current!=e.prior&&e.app.model.configuration().profile==ModelProfile.GEMMA4_E2B_VL
                            &&e.app.model.configuration().nativeCalendarToolsConfiguration(),"one actual new visual tools generation");current.source.unchanged();
                    check(e.app.tasks.schedules==1&&e.app.model.verificationCalls==1&&!e.ui.pending(),"one settings transaction before one schedule");
                    BackgroundTaskTarget target=e.app.tasks.selection.taskTarget;
                    check(target.explicitSelection&&NativeAppGoal.FLIGHT_RESULTS.equals(target.nativeGoal.kind)
                            &&NativeCtripFlightPage.supported(target.nativeGoal),"explicit original native read-only flight goal");
                    check(target.profileTarget.same(e.original.choice.profileTarget)
                            &&target.automaticStart.entry.choice.profileTarget.same(e.original.choice.profileTarget),"same full installed instance at Start");
                    require(e,OWNER);check(true,"verbatim actual Controller model/owner/target guard executed");
                    check(e.app.tasks.owner.equals(OWNER)&&saved.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"no owner or preferences rewrite");
                    rejects(()->require(e,OWNER+"，改为两名成人"));
                    e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"late callback cannot repeat Start");
                }
            });
        test("gemma4visual-cannot-be-saved-for-personal-managed-notes-or-xiaomi",()->{
            try(Env e=new Env("unsupported-preferences",ModelProfile.LFM3,exact(),OWNER)){
                e.app.getPackageManager().install(BackgroundAutoTargetPreferences.NOTES,10490,"synthetic Notes signer".getBytes(StandardCharsets.UTF_8));
                rejects(()->BackgroundAutoTargetPreferences.captureNotes(e.app).withModel(ModelProfile.GEMMA4_E2B_VL));
                for(String pkg:Arrays.asList(ProfileTarget.NOTES,ProfileTarget.XIAOMI)){
                    ProfileTarget p=new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010485,pkg,pkg+"/SyntheticActivity",
                            20261010L,Collections.singletonMap("base",ProfileTarget.NOTES.equals(pkg)?org.trillionnium.hepta.background.ProfileNotesTarget.BASE_APK_SHA256:"95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373"),Collections.singleton(HASH));
                    rejects(()->BackgroundAutoTargetPreferences.captureProfile(p).withModel(ModelProfile.GEMMA4_E2B_VL));
                }
            }
        });
        test("gemma4visual-runtime-does-not-authorize-existing-xiaomi-manual-goal",()->{
            String owner="测试采集订单预览[preview_open_sku]：在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
            ProfileTarget p=new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010485,ProfileTarget.XIAOMI,
                    ProfileTarget.XIAOMI+"/SyntheticActivity",20261010L,
                    Collections.singletonMap("base","95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373"),Collections.singleton(HASH));
            BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(owner,ProfileTarget.XIAOMI,Collections.singleton(ProfileTarget.XIAOMI),p);
            BackgroundSession.Selection s=new BackgroundSession.Selection(t,true,false);
            LocalRuntimeConfig c=new LocalRuntimeConfig(ModelProfile.GEMMA4_E2B_VL,"npu",8192,4,false);
            rejects(()->LocalTaskController.requireLfm3VlToolsSelection(c,owner,TaskAuthorization.parse(owner).forExecutionSelection(s),s,t.nativeGoal));
            LocalRuntimeConfig lfm=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
            LocalTaskController.requireLfm3VlToolsSelection(lfm,owner,TaskAuthorization.parse(owner).forExecutionSelection(s),s,t.nativeGoal);
            check(true,"unchanged exact Xiaomi LFM3-VL original route retains its existing scope");
        });
        for(final String kind:Arrays.asList("wrong_version","wrong_base","split_apk"))
            test("gemma4visual-actual-controller-rejects-"+kind,()->{
                Map<String,String> hashes=new TreeMap<String,String>();hashes.put("base",kind.equals("wrong_base")?HASH:BASE);
                if(kind.equals("split_apk"))hashes.put("split:feature",HASH);
                ProfileTarget p=profile(10,10,NativeCtripFlightPage.VERSION_CODE+(kind.equals("wrong_version")?1:0),hashes);
                try(Env e=new Env("identity-"+kind,ModelProfile.LFM3,p,OWNER)){
                    e.saveVisual();e.hold();e.started();e.finish();check(e.app.tasks.schedules==1,"preference alone is not native action admission");
                    rejects(()->require(e,OWNER));
                }
            });
        for(final String kind:Arrays.asList("running","blocked","engine_busy"))
            test("gemma4visual-non-idle-"+kind+"-refuses-before-config",()->{
                try(Env e=new Env("busy-"+kind,ModelProfile.LFM3,exact(),OWNER)){
                    e.saveVisual();if(kind.equals("running"))e.app.tasks.running=true;else if(kind.equals("blocked"))e.app.tasks.blocked=true;else e.app.model.externalBusy=true;
                    check(!e.ui.start()&&e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"original idle check");e.noTask();
                }
            });
        for(final String kind:Arrays.asList("owner_changed","preferences_changed","previous_generation","asset_failure"))
            test("gemma4visual-real-pending-"+kind+"-cannot-schedule",()->{
                try(Env e=new Env("pending-"+kind,ModelProfile.LFM3,exact(),OWNER)){
                    e.saveVisual();e.hold();if(kind.equals("asset_failure"))e.app.model.failVerification=true;e.started();
                    if(kind.equals("owner_changed"))e.ui.edit(OWNER+" ");
                    if(kind.equals("preferences_changed"))BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(e.original)));
                    if(kind.equals("previous_generation"))e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->e.app.model.hostGeneration(e.prior);
                    e.finish();e.noTask();
                }
            });
        boolean ok=true;for(JSONObject c:cases)ok&=c.getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.gemma4visual-tools.automatic-host.v1").put("all_pass",ok)
                .put("cases",new JSONArray(cases)).put("assertions",assertions).put("actual_MainActivity_preferences_settings_Start",true)
                .put("actual_Controller_selection_guard",true).put("package_asset_process_and_schedule_are_declared_host_ports",true)
                .put("phone_operations",0).put("native_model_executed",false).put("business_verified",false);
        Files.write(root.resolve("RESULT.json"),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(report.toString());if(!ok)System.exit(1);
    }
}
