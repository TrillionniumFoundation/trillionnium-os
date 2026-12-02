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
public final class XiaomiVisualAutoHostTest {
    private static final String OWNER="测试采集订单预览[preview_open_sku]：在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    private static final String BASE="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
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
                user*100000+10485,ProfileTarget.XIAOMI,ProfileTarget.XIAOMI+"/SyntheticActivity",version,hashes,Collections.singleton(HASH));
    }
    private static ProfileTarget exact(){return profile(10,10,20261010L,Collections.singletonMap("base",BASE));}
    private static final class Env implements AutoCloseable {
        final File directory;final LocalProbeApplication app;final MainActivity ui;
        final BackgroundAutoTargetPreferences.Entry original;final LocalModelEngine.RuntimeGeneration prior;
        Env(String name,ModelProfile old,ProfileTarget profile,String owner)throws Exception {
            directory=root.resolve(name).toFile();check(directory.mkdir(),"exclusive fixture directory");
            android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"model directory");android.system.Os.chmod(model.getPath(),0700);
            byte[] raw=old.visual()?RuntimeConfigTransaction.selectedVisualTools(old.id,"npu"):RuntimeConfigTransaction.selected(old.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),raw);
            File image=new File(directory,ModelProfile.LFM3_VL_2B.visualDirectory());check(image.mkdir(),"declared image assets facade");
            Files.write(new File(image,ModelProfile.LFM3_VL_2B.fileName).toPath(),new byte[]{1});
            Files.write(new File(image,VlmResultContract.named(ModelProfile.LFM3_VL_2B.id).projectorFilename).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);original=BackgroundAutoTargetPreferences.captureProfile(profile);
            check(original.modelProfile.equals(ModelProfile.LFM3.id),"existing default remains LFM3");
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
            android.app.AlertDialog dialog=picker();int visual=dialog.row("小米","LFM3-VL"),text=dialog.row("小米","LFM3-1.7B");
            check(visual>=0&&text>=0&&visual!=text,"exact Xiaomi has two distinct model rows");
            if(!dialog.checked(visual))dialog.tap(visual);dialog.bindVisibleRows();
            check(dialog.checked(visual)&&!dialog.checked(text),"original one-model-per-instance UI behavior");dialog.save();
            BackgroundAutoTargetPreferences.Entry actual=BackgroundAutoTargetPreferences.load(app).entry(original.instanceKey);
            check(actual.modelProfile.equals(ModelProfile.LFM3_VL_2B.id)&&actual.choice.profileTarget.same(original.choice.profileTarget),"real saved model and complete instance");
            check(app.tasks.schedules==0&&app.model.verificationCalls==0,"preference save alone grants no task or inference");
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
    public static void main(String[] args)throws Exception {
        root=Paths.get(args[0]);Files.createDirectory(root);android.system.Os.chmod(root.toString(),0700);
        test("exact_preference_round_trip_keeps_full_profile_and_default",()->{
            ProfileTarget p=exact();BackgroundAutoTargetPreferences.Entry old=BackgroundAutoTargetPreferences.captureProfile(p);
            BackgroundAutoTargetPreferences.Entry next=old.withModel(ModelProfile.LFM3_VL_2B);
            check(old.modelProfile.equals(ModelProfile.LFM3.id)&&next.modelLabel().contains("小米限定采集"),"default and accurate label");
            String raw=BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(next)));
            BackgroundAutoTargetPreferences.Entry decoded=BackgroundAutoTargetPreferences.decode(raw).entry(next.instanceKey);
            check(decoded.choice.profileTarget.same(p)&&decoded.identitySha256.equals(next.identitySha256),"complete wire/signers/UID survive serialization");
            check(!old.identitySha256.equals(next.identitySha256),"different model has different preference identity");
        });
        test("wrong_user_serial_version_hash_or_split_cannot_save_visual",()->{
            Map<String,String> split=new TreeMap<String,String>();split.put("base",BASE);split.put("split:feature",HASH);
            for(ProfileTarget p:Arrays.asList(profile(11,10,20261010L,Collections.singletonMap("base",BASE)),
                    profile(10,11,20261010L,Collections.singletonMap("base",BASE)),
                    profile(10,10,20261011L,Collections.singletonMap("base",BASE)),
                    profile(10,10,20261010L,Collections.singletonMap("base",HASH)),profile(10,10,20261010L,split))){
                check(!BackgroundAutoTargetPreferences.xiaomiVisualToolsPreference(p),"mismatched visual target");
                rejects(()->BackgroundAutoTargetPreferences.captureProfile(p).withModel(ModelProfile.LFM3_VL_2B));
                check(BackgroundAutoTargetPreferences.captureProfile(p).withModel(ModelProfile.LFM3).modelProfile.equals(ModelProfile.LFM3.id),"old supported text combination unchanged");
            }
            check(!BackgroundAutoTargetPreferences.xiaomiVisualToolsPreference(null),"null not an eligible target");
        });
        test("real_picker_cancel_save_reopen_restore_and_no_implicit_start",()->{
            try(Env e=new Env("picker",ModelProfile.LFM3,exact(),OWNER)){
                String original=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                android.app.AlertDialog dialog=e.picker();int row=dialog.row("小米","LFM3-VL");check(row>=0,"actual new visual row");dialog.tap(row);dialog.cancel();
                check(original.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"cancel byte-identical preferences");
                e.saveVisual();dialog=e.picker();check(dialog.checked(dialog.row("小米","LFM3-VL")),"reopen reflects actual saved preference");
                dialog.tap(dialog.row("小米","LFM3-1.7B"));dialog.save();
                check(original.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"restored LF3 recovers original full list identity");
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"all preference edits remain non-executing");
            }
        });
        test("wrong_serial_picker_has_no_visual_option",()->{
            try(Env e=new Env("wrong-picker",ModelProfile.LFM3,profile(10,11,20261010L,Collections.singletonMap("base",BASE)),OWNER)){
                android.app.AlertDialog dialog=e.picker();check(dialog.row("小米","LFM3-VL")<0,"real picker did not offer unsupported combination");dialog.cancel();
            }
        });
        for(final ModelProfile old:Arrays.asList(ModelProfile.LFM3,ModelProfile.MOBI047_35B))
            test("real_start_"+old.id+"_to_exact_stage_A_visual_transaction",()->{
                try(Env e=new Env("transaction-"+old.id,old,exact(),OWNER)){
                    e.saveVisual();String saved=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                    e.hold();e.started();e.finish();LocalModelEngine.RuntimeGeneration current=e.app.model.runtimeGeneration();
                    check(current!=e.prior&&e.app.model.configuration().profile==ModelProfile.LFM3_VL_2B&&!e.app.model.configuration().visualObservationOnly,"new actual visual tools generation");current.source.unchanged();
                    check(e.app.tasks.schedules==1&&e.app.model.verificationCalls==1&&!e.ui.pending(),"one real settings transaction before one schedule");
                    BackgroundTaskTarget selected=e.app.tasks.selection.taskTarget;
                    check(selected.explicitSelection&&selected.nativeGoal!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(selected.nativeGoal.kind),"actual automatic target retains parsed manual goal and explicit installed instance");
                    check(selected.nativeGoal.recognition.equals("complete_literal_manual_order_preview_fixture.v1/preview_open_sku"),"original stage A purpose marker retained");
                    check(selected.profileTarget.same(e.original.choice.profileTarget)&&selected.automaticStart.entry.choice.profileTarget.same(e.original.choice.profileTarget),"same full profile at Start");
                    LocalTaskController.requireLfm3VlToolsSelection(e.app.model.configuration(),OWNER,
                            TaskAuthorization.parse(OWNER).forExecutionSelection(e.app.tasks.selection),e.app.tasks.selection,selected.nativeGoal);
                    check(true,"verbatim separately frozen StageA execution guard accepts the actual automatic Selection");
                    check(e.app.tasks.owner.equals(OWNER)&&saved.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"no owner rewriting or preference mutation during Start");
                    e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"late callback cannot replay Start");
                }
            });
        test("ordinary_price_owner_with_saved_visual_has_no_stage_A_execution_authority",()->{
            String owner="在小米商城App中查询AX3000T的价格";
            try(Env e=new Env("ordinary-price-no-authority",ModelProfile.LFM3,exact(),owner)){
                e.saveVisual();e.hold();e.started();e.finish();
                check(e.app.tasks.schedules==1&&NativeAppGoal.PRODUCT_PRICE.equals(e.app.tasks.selection.taskTarget.nativeGoal.kind),"ordinary transaction retains the actual price goal without rewriting");
                rejects(()->LocalTaskController.requireLfm3VlToolsSelection(e.app.model.configuration(),owner,
                        TaskAuthorization.parse(owner).forExecutionSelection(e.app.tasks.selection),e.app.tasks.selection,e.app.tasks.selection.taskTarget.nativeGoal));
                check(e.app.tasks.owner.equals(owner),"preference cannot transform owner into a capture authorization");
            }
        });
        for(final String kind:Arrays.asList("running","blocked","engine_busy"))
            test("non_idle_"+kind+"_refuses_before_configuration",()->{
                try(Env e=new Env("busy-"+kind,ModelProfile.LFM3,exact(),OWNER)){
                    e.saveVisual();if(kind.equals("running"))e.app.tasks.running=true;else if(kind.equals("blocked"))e.app.tasks.blocked=true;else e.app.model.externalBusy=true;
                    check(!e.ui.start()&&e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"original idle gate refuses");e.noTask();
                }
            });
        for(final String kind:Arrays.asList("owner_changed","preferences_changed","previous_generation","asset_failure"))
            test("real_pending_"+kind+"_cannot_schedule",()->{
                try(Env e=new Env("pending-"+kind,ModelProfile.LFM3,exact(),OWNER)){
                    e.saveVisual();e.hold();if(kind.equals("asset_failure"))e.app.model.failVerification=true;e.started();
                    if(kind.equals("owner_changed"))e.ui.edit(OWNER+" ");
                    if(kind.equals("preferences_changed"))BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(e.original)));
                    if(kind.equals("previous_generation"))e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->e.app.model.hostGeneration(e.prior);
                    e.finish();e.noTask();
                    if(kind.equals("previous_generation"))check(e.app.model.runtimeGeneration()==e.prior,"old generation injection reached original transaction check");
                    if(kind.equals("asset_failure"))check(e.app.model.configuration().profile==ModelProfile.LFM3,"verification failure retains old runtime");
                }
            });
        boolean ok=true;for(JSONObject c:cases)ok&=c.getBoolean("passed");
        JSONObject result=new JSONObject().put("schema","hepta.xiaomi-vl-automatic.app-host.v1").put("all_pass",ok)
                .put("cases",new JSONArray(cases)).put("assertions",assertions).put("actual_MainActivity_picker_preferences_and_transaction",true)
                .put("model_asset_process_package_and_schedule_IO_are_original_declared_ports",true)
                .put("phone_operations",0).put("native_inference_performed",false).put("business_verified",false);
        Files.write(root.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());if(!ok)System.exit(1);
    }
}
