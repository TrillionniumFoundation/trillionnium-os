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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Actual MainActivity and settings transaction with original declared host IO ports.
 * No Android process, model inference, target-app operation or phone input. */
public final class TransitionAppHostTest {
    private static final String OWNER="在小米商城App中查询AX3000T的价格";
    private static final String HASH=String.join("",Collections.nCopies(64,"a"));
    private static Path root;
    private static int assertions;
    private static final List<JSONObject> cases=new ArrayList<JSONObject>();
    private interface Work {void run()throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void test(String name,Work work){
        int start=assertions;JSONObject row=new JSONObject().put("name",name);cases.add(row);
        try{work.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false).put("error",e.toString());e.printStackTrace();}
        row.put("assertions",assertions-start);
    }
    private static final class Env implements AutoCloseable {
        final File directory;final LocalProbeApplication app;final MainActivity ui;
        final BackgroundAutoTargetPreferences.Entry product;
        final LocalModelEngine.RuntimeGeneration previous;
        Env(String name,ModelProfile old)throws Exception {
            directory=root.resolve(name).toFile();check(directory.mkdir(),"new case only");
            android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"model directory only");
            android.system.Os.chmod(model.getPath(),0700);
            byte[] configuration=old==ModelProfile.LFM3_VL_2B?
                    RuntimeConfigTransaction.selectedVisualTools(old.id,"npu"):
                    RuntimeConfigTransaction.selected(old.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),configuration);
            // Only the existing UI isFile boundary is represented by this byte.
            // Real model verification/inventory remain the canonical declared IO ports.
            Files.write(new File(model,ModelProfile.LFM3.fileName).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);
            ProfileTarget profile=new ProfileTarget(new ProfileIdentity(10,1010,0,ProfileIdentity.MANAGED),
                    1010367,ProfileTarget.XIAOMI,ProfileTarget.XIAOMI+"/SyntheticActivity",7,
                    Collections.singletonMap("base",HASH),Collections.singleton(HASH));
            product=BackgroundAutoTargetPreferences.captureProfile(profile).withModel(ModelProfile.LFM3);
            ui=new MainActivity(app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(product)),OWNER);
            previous=app.model.runtimeGeneration();
            check(app.model.configuration().profile==old,"exact old current runtime");
        }
        void hold(){app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);}
        void started()throws Exception {
            check(ui.start(),"visible original Start accepted preparation");
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<end)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&ui.pending()&&app.modelSettings.isBusy(),"actual worker reached pinned verification boundary");
            check(app.tasks.schedules==0,"no schedule before real settings transaction");
        }
        void finish()throws Exception {
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<end)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"settings callback drained");
        }
        void noTask(){
            check(app.tasks.schedules==0&&!ui.pending(),"invalid preparation consumed without schedule");
            ui.onLocalModelSettingsChanged();check(app.tasks.schedules==0,"later callback cannot resurrect Start");
        }
        public void close(){if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();app.modelSettings.close();app.model.close();}
    }

    private static final class SpecialEnv implements AutoCloseable {
        final File directory;final LocalProbeApplication app;final MainActivity ui;
        final BackgroundAutoTargetPreferences.Entry target;
        final LocalModelEngine.RuntimeGeneration previous;
        final String owner,savedBefore;final ModelProfile desired;
        SpecialEnv(String name,ModelProfile old,ModelProfile next)throws Exception {
            desired=next;owner=next.mobi047()?
                    "在Moto笔记中新建并保存一条笔记，正文为“后台工具验收 HEPTA-MOBI047-20261127-N073-82089AE0”，然后从列表重新打开并核对正文。":
                    "在携程查询2026-11-28北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。";
            directory=root.resolve(name).toFile();check(directory.mkdir(),"fresh special case only");
            android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"config directory only");
            android.system.Os.chmod(model.getPath(),0700);
            byte[] configuration=old.visual()?RuntimeConfigTransaction.selectedVisualTools(old.id,"npu"):
                    RuntimeConfigTransaction.selected(old.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),configuration);
            File assets=new File(directory,next.mobi047()?"mobi047-model":next.visualDirectory());
            check(assets.mkdir(),"explicit host asset facade directory");
            Files.write(new File(assets,next.fileName).toPath(),new byte[]{1});
            if(next.visual())Files.write(new File(assets,VlmResultContract.named(next.id).projectorFilename).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);
            if(next.mobi047()){
                app.getPackageManager().install(BackgroundAutoTargetPreferences.NOTES,10382,
                        "declared host Notes signer".getBytes(StandardCharsets.UTF_8));
                target=BackgroundAutoTargetPreferences.captureNotes(app).withModel(next);
            }else{
                ProfileTarget profile=new ProfileTarget(new ProfileIdentity(10,1010,0,ProfileIdentity.MANAGED),
                        1010367,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/SyntheticActivity",7,
                        Collections.singletonMap("base",HASH),Collections.singleton(HASH));
                target=BackgroundAutoTargetPreferences.captureProfile(profile).withModel(next);
            }
            ui=new MainActivity(app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(target)),owner);
            previous=app.model.runtimeGeneration();
            savedBefore=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(app));
            check(app.model.configuration().profile==old,"exact prior special runtime");
        }
        void hold(){app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);}
        void started()throws Exception {
            check(ui.start(),"single visible Start admitted preparation");
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<end)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&ui.pending()&&app.modelSettings.isBusy(),"actual special settings worker reached asset IO");
            check(app.tasks.schedules==0,"no task before actual settings transaction");
        }
        void finish()throws Exception {
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<end)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"original settings callback drained");
        }
        void noTask(){
            check(app.tasks.schedules==0&&!ui.pending(),"no task after invalidated special transition");
            ui.onLocalModelSettingsChanged();check(app.tasks.schedules==0,"late callback cannot resurrect Start");
        }
        public void close(){if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();app.modelSettings.close();app.model.close();}
    }
    private static void specialCases(){
        for(final ModelProfile desired:Arrays.asList(ModelProfile.MOBI047_35B,ModelProfile.LFM3_VL_2B)){
            final ModelProfile old=desired.mobi047()?ModelProfile.LFM3_VL_2B:ModelProfile.MOBI047_35B;
            final String name=old.id+"-to-"+desired.id;
            test("actual_special_pair_"+name,()->{
                try(SpecialEnv e=new SpecialEnv("special-positive-"+name,old,desired)){
                    e.hold();e.started();e.finish();
                    LocalModelEngine.RuntimeGeneration actual=e.app.model.runtimeGeneration();
                    check(actual!=e.previous&&e.app.model.configuration().profile==desired,"new actual destination runtime generation");
                    actual.source.unchanged();
                    check(e.app.model.verificationCalls==1&&e.app.tasks.schedules==1&&!e.ui.pending(),"one settings verification and one schedule");
                    check(e.app.tasks.selection.taskTarget.automaticStart!=null
                            &&e.app.tasks.selection.taskTarget.automaticStart.entry.identitySha256.equals(e.target.identitySha256),"exact selected entry survives transition");
                    check(e.app.tasks.owner.equals(e.owner),"complete original owner retained");
                    check(e.savedBefore.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"saved preferences remain byte-identical");
                    e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"late callback cannot schedule twice");
                }
            });
            test("special_pair_busy_"+name,()->{
                try(SpecialEnv e=new SpecialEnv("special-busy-"+name,old,desired)){
                    e.app.model.externalBusy=true;
                    check(!e.ui.start()&&e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"busy runtime refused before settings");
                    e.noTask();
                }
            });
            test("special_pair_owner_changed_"+name,()->{
                try(SpecialEnv e=new SpecialEnv("special-owner-"+name,old,desired)){
                    e.hold();e.started();e.ui.edit(e.owner+" ");e.finish();e.noTask();
                }
            });
            test("special_pair_saved_changed_"+name,()->{
                try(SpecialEnv e=new SpecialEnv("special-prefs-"+name,old,desired)){
                    e.hold();e.started();
                    BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(false,Collections.singletonList(e.target)));
                    e.finish();e.noTask();
                }
            });
            test("special_pair_previous_generation_"+name,()->{
                try(SpecialEnv e=new SpecialEnv("special-generation-"+name,old,desired)){
                    e.hold();e.started();
                    e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->e.app.model.hostGeneration(e.previous);
                    e.finish();check(e.app.model.runtimeGeneration()==e.previous,"same generation injected at real revalidation");e.noTask();
                }
            });
        }
    }

    public static void main(String[] args)throws Exception {
        root=Paths.get(args[0]);Files.createDirectory(root);android.system.Os.chmod(root.toString(),0700);
        for(final ModelProfile old:Arrays.asList(ModelProfile.MOBI047_35B,ModelProfile.LFM3_VL_2B))
            test("actual_"+old.id+"_to_saved_lfm3_transaction",()->{
                try(Env e=new Env("positive-"+old.id,old)){
                    e.hold();e.started();e.finish();
                    LocalModelEngine.RuntimeGeneration actual=e.app.model.runtimeGeneration();
                    check(actual!=e.previous&&e.app.model.configuration().profile==ModelProfile.LFM3,"new actual LFM3 generation");
                    actual.source.unchanged();
                    check(e.app.model.verificationCalls==1&&e.app.tasks.schedules==1&&!e.ui.pending(),"one verification and one original schedule");
                    check(e.app.tasks.selection.profileTarget.same(e.product.choice.profileTarget),"same exact full profile target");
                    check(e.app.tasks.selection.taskTarget.automaticStart!=null
                            &&e.app.tasks.selection.taskTarget.automaticStart.entry.identitySha256.equals(e.product.identitySha256),"saved identity retained at schedule");
                    check(e.app.tasks.owner.equals(OWNER),"original full owner retained");
                    e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"late callback cannot schedule twice");
                }
            });
        for(final String kind:Arrays.asList("running","blocked","engine_busy"))
            test("non_idle_"+kind+"_refused_before_settings",()->{
                try(Env e=new Env("idle-"+kind,ModelProfile.MOBI047_35B)){
                    if(kind.equals("running"))e.app.tasks.running=true;
                    else if(kind.equals("blocked"))e.app.tasks.blocked=true;
                    else e.app.model.externalBusy=true;
                    check(!e.ui.start(),"nonidle original UI Start rejected");
                    check(e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"no settings transaction");
                    e.noTask();
                }
            });
        test("owner_changed_during_real_settings_refused",()->{
            try(Env e=new Env("owner-change",ModelProfile.MOBI047_35B)){
                e.hold();e.started();e.ui.edit(OWNER+" ");e.finish();e.noTask();
            }
        });
        test("saved_preferences_changed_during_real_settings_refused",()->{
            try(Env e=new Env("prefs-change",ModelProfile.MOBI047_35B)){
                e.hold();e.started();
                BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(false,Collections.singletonList(e.product)));
                e.finish();e.noTask();
            }
        });
        test("same_previous_runtime_generation_refused_after_settings",()->{
            try(Env e=new Env("same-generation",ModelProfile.MOBI047_35B)){
                e.hold();e.started();
                e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->e.app.model.hostGeneration(e.previous);
                e.finish();check(e.app.model.runtimeGeneration()==e.previous,"same previous generation injection reached original check");e.noTask();
            }
        });
        specialCases();
        boolean ok=true;for(JSONObject c:cases)ok&=c.getBoolean("passed");
        JSONObject result=new JSONObject().put("schema","hepta.ordinary.runtime-transition.app-host-tests.v1")
                .put("all_pass",ok).put("cases",new JSONArray(cases)).put("assertions",assertions)
                .put("actual_MainActivity_and_settings_transaction",true)
                .put("Android_asset_process_and_schedule_IO_are_declared_original_ports",true)
                .put("phone_qualified",false).put("model_inference_performed",false).put("business_task_executed",false);
        Files.write(root.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());if(!ok)System.exit(1);
    }
}
