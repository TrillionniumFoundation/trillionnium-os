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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Actual values/recognizers/Start/settings transaction; Android/asset/process IO
 * and schedule acceptance are declared ports. No App launch/input/model occurs. */
public final class AutomaticTargetHostTest {
    private static final String NOTES=BackgroundAutoTargetPreferences.NOTES;
    private static final String FLIGHT="查一下2099年11月17日北京到上海的单程机票，1名成人";
    private static final String PRODUCT="在小米商城App中查询AX3000T的价格";
    private static final String NOTE="新建一条备忘录，正文为：“携程和小米商城只是正文”，保存这条新笔记，然后回到笔记列表，重新打开它并停留在正文完整可见的页面。";
    private static final String HASH=String.join("",Collections.nCopies(64,"a"));
    private static int assertions;
    private static Path root;
    private static final List<JSONObject> results=new ArrayList<JSONObject>();
    private interface Work {void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void rejects(Work work)throws Exception {boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}check(refused,"actual production refusal required");}
    private static void test(String name,Work work)throws Exception {
        int before=assertions;JSONObject r=new JSONObject().put("name",name);results.add(r);
        try{work.run();r.put("passed",true);}catch(Throwable failure){r.put("passed",false).put("error",failure.toString());failure.printStackTrace();}
        r.put("assertions",assertions-before);
    }
    private static ProfileTarget profile(int user,String pkg){
        return new ProfileTarget(new ProfileIdentity(user,1000+user,0,ProfileIdentity.MANAGED),user*100000+10367,pkg,pkg+"/SyntheticActivity",7,
                Collections.singletonMap("base",HASH),Collections.singleton(HASH));
    }
    private static BackgroundAutoTargetPreferences.Entry target(int user,String pkg){return BackgroundAutoTargetPreferences.captureProfile(profile(user,pkg));}
    private static BackgroundAutoTargetResolver.Resolution resolve(String owner,BackgroundAutoTargetPreferences.Snapshot list){return BackgroundAutoTargetResolver.resolve(owner,list,TaskAuthorization.parse(owner));}
    private static final class Env implements AutoCloseable {
        final LocalProbeApplication app;final MainActivity ui;final File directory;
        final BackgroundAutoTargetPreferences.Entry notes,flight,product;
        final byte[] originalConfig;
        Env(String name,String owner,boolean visual)throws Exception {
            directory=root.resolve(name).toFile();check(directory.mkdir(),"fresh case directory");android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"fresh model dir");android.system.Os.chmod(model.getPath(),0700);
            originalConfig=visual?RuntimeConfigTransaction.selectedVisualTools("npu"):RuntimeConfigTransaction.selected(ModelProfile.LFM3.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),originalConfig);
            // One-byte ports satisfy only the existing UI isFile check. The
            // actual LocalModelSettings asset endpoint is explicitly a port.
            Files.write(new File(model,ModelProfile.LFM3.fileName).toPath(),new byte[]{1});
            File image=new File(directory,ModelProfile.GUI_OWL_4B.visualDirectory());check(image.mkdir(),"visual port dir");
            Files.write(new File(image,ModelProfile.GUI_OWL_4B.fileName).toPath(),new byte[]{1});
            Files.write(new File(image,VlmResultContract.named(ModelProfile.GUI_OWL_4B.id).projectorFilename).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);app.getPackageManager().install(NOTES,10490,"synthetic Notes signer".getBytes(StandardCharsets.UTF_8));
            notes=BackgroundAutoTargetPreferences.captureNotes(app);flight=target(10,ProfileTarget.CTRIP);product=target(10,ProfileTarget.XIAOMI);
            ui=new MainActivity(app,new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(notes,flight,product)),owner);
        }
        void hold(){app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);}
        void startedSettings()throws Exception {
            check(ui.start(),"visible Start accepted preparation");long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<deadline)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&ui.pending()&&app.modelSettings.isBusy(),"real settings worker reached asset boundary before Start");
            check(app.tasks.schedules==0,"no task before real settings completion");
        }
        void finish()throws Exception {
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<deadline)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"settings callback and queued main work drained");
        }
        void noTask(){check(app.tasks.schedules==0&&!ui.pending(),"invalidated Start consumed without scheduling");ui.onLocalModelSettingsChanged();check(app.tasks.schedules==0,"later callback cannot resurrect Start");}
        public void close(){if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();app.modelSettings.close();app.model.close();}
    }
    private static android.app.AlertDialog picker(Env e)throws Exception{
        ProfileCatalogueClient.actual=e.flight.choice.profileTarget;
        android.app.AlertDialog.shown=null;e.ui.openTargetPicker();
        long stop=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(android.app.AlertDialog.shown==null&&System.nanoTime()<stop)android.os.Handler.pump();
        android.app.AlertDialog dialog=android.app.AlertDialog.shown;
        check(dialog!=null,"ordinary automatic target management opened");
        return dialog;
    }
    private static void pickFlightModel(Env e,boolean lfm,boolean save)throws Exception{
        android.app.AlertDialog dialog=picker(e);int text=dialog.row("携程","LFM3"),visual=dialog.row("携程","GUI-Owl");
        check(text>=0&&visual>=0&&text!=visual,"one Ctrip profile must expose both reviewed local model choices");
        int target=lfm?text:visual,other=lfm?visual:text;
        if(!dialog.checked(target))dialog.tap(target);
        check(dialog.checked(target)&&!dialog.checked(other),"model choices are exclusive for the same instance");
        if(save)dialog.save();else dialog.cancel();
    }
    private static void flightPreferenceCases(Path legacy)throws Exception{
        test("legacy_saved_gui_instance_keeps_its_wire_identity_and_snapshot_hash",()->{
            byte[] bytes=Files.readAllBytes(legacy);
            check("a81058189584615f52dea098d79ba7d78fef59f996e38456009a1e1eb36949d7".equals(BackgroundAutoTargetPreferences.hash(new String(bytes,StandardCharsets.UTF_8))),"original R32 preference fixture");
            BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(bytes,StandardCharsets.UTF_8));
            BackgroundAutoTargetPreferences.Entry old=saved.targets.get(0),fresh=target(10,ProfileTarget.CTRIP);
            check("406b45c56724e29f0ab05f536eced7b3f8ea7765eebed41e923ad55c72e22a5c".equals(saved.sha256),"original list digest");
            check("415d15ca3089080277ecbf8668ad938090c5207cdaa0fd32d4677ac6758f8ac1".equals(old.identitySha256)
                    &&old.identitySha256.equals(fresh.identitySha256)&&old.modelProfile.equals(ModelProfile.GUI_OWL_4B.id),"default unchanged");
        });
        test("ordinary_picker_cancel_save_reopen_and_switch_preserve_one_profile",()->{
            try(Env e=new Env("owner-model-picker",FLIGHT,false)){
                String prior=BackgroundAutoTargetPreferences.load(e.app).sha256;
                pickFlightModel(e,true,false);check(prior.equals(BackgroundAutoTargetPreferences.load(e.app).sha256),"cancel retains settings");
                pickFlightModel(e,true,true);BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.load(e.app);
                BackgroundAutoTargetPreferences.Entry selected=saved.entry(e.flight.instanceKey);
                check(selected.modelProfile.equals(ModelProfile.LFM3.id)&&selected.compute.equals("npu"),"persisted LFM3 NPU");
                check(selected.choice.profileTarget.same(e.flight.choice.profileTarget)&&!selected.identitySha256.equals(e.flight.identitySha256),"same signed installation, different model identity");
                rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(selected,e.flight)));
                check(saved.entry(e.notes.instanceKey).modelProfile.equals(ModelProfile.LFM3.id)&&e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"preference edits only");
                android.app.AlertDialog restored=picker(e);check(restored.checked(restored.row("携程","LFM3"))&&!restored.checked(restored.row("携程","GUI-Owl")),"saved model visibly restored");restored.cancel();
                e.ui.automaticTargets=BackgroundAutoTargetPreferences.load(e.app);
                check(e.ui.start()&&e.app.tasks.schedules==1&&e.app.model.verificationCalls==0,"already current text generation schedules once");
                check(e.app.tasks.selection.taskTarget.automaticStart.entry.modelProfile.equals(ModelProfile.LFM3.id)&&e.app.tasks.selection.independentProfileDisplay,"start binding uses exact saved model and profile");
                e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"callback cannot duplicate the same start");
            }
        });
        test("switching_back_to_gui_recovers_original_identity",()->{
            try(Env e=new Env("restore-gui-model",FLIGHT,false)){
                pickFlightModel(e,true,true);pickFlightModel(e,false,true);
                check(BackgroundAutoTargetPreferences.load(e.app).entry(e.flight.instanceKey).identitySha256.equals(e.flight.identitySha256),"restored original GUI identity");
            }
        });
        test("per_instance_model_choice_does_not_clear_another_work_profile",()->{
            try(Env e=new Env("two-flight-instances",FLIGHT,false)){
                BackgroundAutoTargetPreferences.Entry second=target(11,ProfileTarget.CTRIP);
                e.ui.automaticTargets=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(e.flight,second));
                BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets);
                ProfileCatalogueClient.listed=Arrays.asList(e.flight.choice.profileTarget,second.choice.profileTarget);
                try{
                    android.app.AlertDialog dialog=picker(e);int first=dialog.row("工作资料 10","LFM3"),other=dialog.row("工作资料 11","GUI-Owl");
                    check(first>=0&&other>=0&&dialog.checked(other),"two genuine installed profile alternatives");
                    dialog.tap(first);check(dialog.checked(first)&&dialog.checked(other),"one selection per profile");
                    dialog.save();BackgroundAutoTargetPreferences.Snapshot again=BackgroundAutoTargetPreferences.load(e.app);
                    check(again.targets.size()==2&&again.entry(e.flight.instanceKey).modelProfile.equals(ModelProfile.LFM3.id)
                            &&again.entry(second.instanceKey).identitySha256.equals(second.identitySha256),"two distinct profile preferences persisted");
                }finally{ProfileCatalogueClient.listed=null;}
            }
        });
        test("rebinding_visible_model_rows_preserves_one_checked_choice_per_instance",()->{
            try(Env e=new Env("visible-model-checkmarks",FLIGHT,false)){
                String before=e.ui.automaticTargets.sha256;
                ProfileCatalogueClient.listed=Arrays.asList(e.flight.choice.profileTarget,e.product.choice.profileTarget);
                android.app.AlertDialog dialog;
                try{dialog=picker(e);}finally{ProfileCatalogueClient.listed=null;}
                int gui=dialog.row("携程","GUI-Owl"),lfm=dialog.row("携程","LFM3");
                int notes=dialog.row("备忘录","LFM3"),shop=dialog.row("小米","LFM3");
                check(gui>=0&&lfm>=0&&notes>=0&&shop>=0&&dialog.checked(gui)&&!dialog.checked(lfm),"original owner model visible");
                boolean savedNotes=dialog.checked(notes),savedShop=dialog.checked(shop);
                dialog.tap(lfm);dialog.bindVisibleRows();
                check(dialog.checked(lfm)&&!dialog.checked(gui),"adapter rebind cannot restore superseded GUI check");
                check(dialog.checked(notes)==savedNotes&&dialog.checked(shop)==savedShop,"other instance checkmarks unaffected");
                dialog.tap(gui);dialog.bindVisibleRows();dialog.bindVisibleRows();
                check(dialog.checked(gui)&&!dialog.checked(lfm),"reverse direction remains exclusive after row reuse");
                dialog.tap(gui);dialog.bindVisibleRows();
                check(!dialog.checked(gui)&&!dialog.checked(lfm),"explicitly deselected instance remains empty");
                dialog.cancel();check(before.equals(BackgroundAutoTargetPreferences.load(e.app).sha256),"cancel retains original settings");
            }
        });
        test("stale_picker_and_unsupported_model_never_modify_stored_selection",()->{
            try(Env e=new Env("stale-model-dialog",FLIGHT,false)){
                String before=e.ui.automaticTargets.sha256;android.app.AlertDialog dialog=picker(e);dialog.tap(dialog.row("携程","LFM3"));
                e.ui.edit(FLIGHT+" ");dialog.save();check(before.equals(BackgroundAutoTargetPreferences.load(e.app).sha256),"stale activity epoch refused");
                for(BackgroundAutoTargetPreferences.Entry item:Arrays.asList(e.notes,e.product,e.flight)){
                    JSONObject raw=new JSONObject(BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(item))));
                    raw.getJSONArray("targets").getJSONObject(0).put("model_profile",item==e.flight?ModelProfile.GEMMA4_E2B.id:ModelProfile.GUI_OWL_4B.id);
                    try{BackgroundAutoTargetPreferences.decode(raw.toString());throw new AssertionError("unsupported profile admitted");}
                    catch(IllegalArgumentException refusal){check(refusal.getMessage().contains("首选模型组合"),"model allow-list refused before digest");}
                }
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"picker never schedules or verifies model");
            }
        });
        test("Ctrip_text_preference_validates_assets_before_exactly_one_visible_start",()->{
            try(Env e=new Env("from-gui-to-text",FLIGHT,true)){
                pickFlightModel(e,true,true);e.hold();e.startedSettings();e.finish();
                check(e.app.model.configuration().profile==ModelProfile.LFM3&&e.app.tasks.schedules==1&&e.app.model.verificationCalls==1,"real settings switch once before flight task");
                check(e.app.tasks.selection.profileTarget.same(e.flight.choice.profileTarget),"isolated flight instance retained");
                e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"completed settings event cannot replay");
            }
        });
        test("Ctrip_text_asset_failure_retains_gui_generation_and_schedules_nothing",()->{
            try(Env e=new Env("text-model-assets-fail",FLIGHT,true)){
                pickFlightModel(e,true,true);e.hold();e.app.model.failVerification=true;e.startedSettings();e.finish();e.noTask();
                check(e.app.model.configuration().profile==ModelProfile.GUI_OWL_4B&&Arrays.equals(e.originalConfig,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath())),"original visual config restored");
            }
        });
    }

    private static android.app.AlertDialog textPicker(Env e)throws Exception {
        List<ProfileTarget> previous=ProfileCatalogueClient.listed;
        ProfileCatalogueClient.listed=Arrays.asList(e.flight.choice.profileTarget,e.product.choice.profileTarget);
        try{return picker(e);}finally{ProfileCatalogueClient.listed=previous;}
    }
    private static String textModelName(ModelProfile profile){
        return profile==ModelProfile.QWEN35_4B?"Qwen3.5":profile==ModelProfile.LFM25_8B_A1B?"LFM2.5":"LFM3";
    }
    private static BackgroundAutoTargetPreferences.Entry textEntry(Env e,boolean notes){
        return notes?e.notes:e.product;
    }
    private static void pickTextModel(Env e,boolean notes,ModelProfile model,boolean save)throws Exception {
        android.app.AlertDialog dialog=textPicker(e);String app=notes?"备忘录":"小米";
        int chosen=dialog.row(app,textModelName(model));
        check(chosen>=0,"ordinary picker must expose the explicit selected text profile");
        if(!dialog.checked(chosen))dialog.tap(chosen);
        dialog.bindVisibleRows();
        for(ModelProfile option:Arrays.asList(ModelProfile.LFM3,ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
            int row=dialog.row(app,textModelName(option));check(row>=0,"three explicit text choices exist for this instance");
            check(dialog.checked(row)==(option==model),"exactly one text model checked after row reuse");
        }
        check(dialog.row("携程","Qwen3.5")<0&&dialog.row("携程","LFM2.5")<0,"Ctrip model scope is unchanged");
        if(save)dialog.save();else dialog.cancel();
    }
    private static void reloadSavedAutomaticUi(Env e)throws Exception {
        String stored=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
        e.ui.automaticTargets=BackgroundAutoTargetPreferences.empty();e.ui.automaticTargetMode.setChecked(false);
        java.lang.reflect.Method restore=MainActivity.class.getDeclaredMethod("restoreAutomaticTargets");
        restore.setAccessible(true);restore.invoke(e.ui);
        check(stored.equals(BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets))
                &&e.ui.automaticTargetMode.isChecked(),"actual ordinary restore reads the saved model without migration");
        check(stored.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),
                "reopening UI does not rewrite the saved entry");
    }
    private static void textAssetPort(Env e,ModelProfile model,boolean notes)throws Exception {
        // As in Env's original LFM3 fixture, this satisfies only beginTask.isFile.
        // Model verification/process inventory remain the declared existing IO ports.
        Files.write(new File(new File(e.directory,"model"),model.fileName).toPath(),new byte[]{1});
        if(!notes)ProfileCatalogueClient.actual=e.product.choice.profileTarget;
    }
    private static void textPreferenceCases()throws Exception {
        test("legacy_notes_xiaomi_lfm_defaults_and_ctrip_gui_survive_expanded_picker",()->{
            try(Env e=new Env("legacy-text-model-defaults",NOTE,false)){
                String raw=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets),digest=e.ui.automaticTargets.sha256;
                android.app.AlertDialog dialog=textPicker(e);
                for(String app:Arrays.asList("备忘录","小米")){
                    check(dialog.checked(dialog.row(app,"LFM3")),"old LFM3 preference remains selected");
                    for(String option:Arrays.asList("Qwen3.5","LFM2.5")){
                        int row=dialog.row(app,option);check(row>=0&&!dialog.checked(row),"new alternatives are not automatically selected");
                    }
                }
                check(dialog.checked(dialog.row("携程","GUI-Owl"))&&!dialog.checked(dialog.row("携程","LFM3")),"old Ctrip GUI preference remains selected");
                dialog.save();reloadSavedAutomaticUi(e);
                check(raw.equals(BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets))
                        &&digest.equals(e.ui.automaticTargets.sha256),"old complete encoding and canonical list digest are unchanged");
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"opening/saving preferences does not start a model or task");
            }
        });
        for(boolean notes:Arrays.asList(true,false)){
            final boolean personal=notes;final String appName=notes?"notes":"xiaomi";
            for(ModelProfile model:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
                final ModelProfile preferred=model;final String suffix=appName+"-"+model.id;
                test("explicit_text_picker_save_restore_reopen_"+suffix,()->{
                    try(Env e=new Env("picker-"+suffix,personal?NOTE:PRODUCT,false)){
                        BackgroundAutoTargetPreferences.Entry original=textEntry(e,personal);
                        String before=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                        pickTextModel(e,personal,preferred,false);
                        check(before.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"cancel preserves exact prior saved preferences");
                        pickTextModel(e,personal,preferred,true);
                        BackgroundAutoTargetPreferences.Entry saved=BackgroundAutoTargetPreferences.load(e.app).entry(original.instanceKey);
                        check(saved.modelProfile.equals(preferred.id)&&saved.compute.equals("npu"),"explicit model and NPU are durably saved");
                        check(saved.instanceKey.equals(original.instanceKey)&&saved.displayMode.equals(original.displayMode)
                                &&!saved.identitySha256.equals(original.identitySha256),"same installed instance/display mode, model-bound distinct identity");
                        if(personal)check(saved.choice.packages.get(NOTES).uid==original.choice.packages.get(NOTES).uid
                                &&saved.choice.packages.get(NOTES).signers.equals(original.choice.packages.get(NOTES).signers),"personal app UID/signers unchanged");
                        else check(saved.choice.profileTarget.same(original.choice.profileTarget),"managed app/profile identity unchanged");
                        check(BackgroundAutoTargetPreferences.load(e.app).entry(e.flight.instanceKey).identitySha256.equals(e.flight.identitySha256),"Ctrip GUI entry unchanged");
                        check(e.app.model.configuration().profile==ModelProfile.LFM3&&e.app.tasks.schedules==0
                                &&e.app.model.verificationCalls==0,"preference save alone does not alter runtime or start work");
                        reloadSavedAutomaticUi(e);android.app.AlertDialog reopened=textPicker(e);
                        check(reopened.checked(reopened.row(personal?"备忘录":"小米",textModelName(preferred))),"reopened picker shows saved alternative");
                        reopened.cancel();pickTextModel(e,personal,ModelProfile.LFM3,true);
                        check(before.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"explicit return to LFM3 restores old complete preferences");
                    }
                });
                test("saved_text_preference_controls_actual_prepare_start_"+suffix,()->{
                    try(Env e=new Env("start-"+suffix,personal?NOTE:PRODUCT,false)){
                        pickTextModel(e,personal,preferred,true);reloadSavedAutomaticUi(e);textAssetPort(e,preferred,personal);
                        BackgroundAutoTargetPreferences.Entry saved=e.ui.automaticTargets.entry(textEntry(e,personal).instanceKey);
                        String savedBytes=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                        e.hold();e.startedSettings();e.finish();
                        LocalRuntimeConfig actual=e.app.model.configuration();
                        check(actual.profile==preferred&&actual.compute.equals("npu")&&actual.contextTokens==8192&&actual.threads==4,
                                "actual prepare uses saved alternative, never forced LFM3");
                        check(e.app.tasks.schedules==1&&e.app.model.verificationCalls==1&&!e.ui.pending(),"one original settings transaction and one visible Start");
                        BackgroundSession.Selection selection=e.app.tasks.selection;
                        check(selection.taskTarget.automaticStart.entry.identitySha256.equals(saved.identitySha256)
                                &&selection.taskTarget.automaticStart.entry.modelProfile.equals(preferred.id),"scheduled provenance binds the selected model identity");
                        check(selection.taskTarget.packageName.equals(saved.packageName())
                                &&selection.independentPersonalDisplay==personal&&selection.independentProfileDisplay!=personal,"original target and isolated display mode retained");
                        check(savedBytes.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"start does not rewrite automatic preference");
                        byte[] current=Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath());
                        check(new JSONObject(new String(current,StandardCharsets.UTF_8)).getString("model_profile").equals(preferred.id)
                                &&!RuntimeConfigTransaction.pending(e.directory),"durable runtime contains selected profile and settings transaction committed");
                        LocalModelEngine.RuntimeGeneration generation=e.app.model.runtimeGeneration();
                        e.app.tasks.stop();check(e.ui.start(),"a second explicit visible Start may use the same saved profile");
                        check(e.app.tasks.schedules==2&&e.app.model.verificationCalls==1&&e.app.model.runtimeGeneration()==generation
                                &&Arrays.equals(current,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath())),
                                "matching saved profile takes original no-write path and is not overwritten by LFM3");
                        e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==2,"callback cannot replay the explicit Start");
                    }
                });
            }
        }
        test("text_alternatives_keep_npu_model_scope_and_digest_guards",()->{
            try(Env e=new Env("text-model-closed-boundaries",NOTE,false)){
                for(BackgroundAutoTargetPreferences.Entry original:Arrays.asList(e.notes,e.product)){
                    for(ModelProfile model:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
                        BackgroundAutoTargetPreferences.Entry saved=original.withModel(model);
                        String encoded=BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(saved)));
                        JSONObject gpu=new JSONObject(encoded);gpu.getJSONArray("targets").getJSONObject(0).put("compute","gpu");
                        rejects(()->BackgroundAutoTargetPreferences.decode(gpu.toString()));
                        JSONObject wrongDigest=new JSONObject(encoded);wrongDigest.getJSONArray("targets").getJSONObject(0).put("model_profile",ModelProfile.LFM3.id);
                        rejects(()->BackgroundAutoTargetPreferences.decode(wrongDigest.toString()));
                        rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(saved,original)));
                        rejects(()->e.flight.withModel(model));
                    }
                    for(String unknown:Arrays.asList("unreviewed-profile",ModelProfile.QWEN35_9B.id,ModelProfile.GUI_OWL_4B.id,ModelProfile.LFM3_VL_2B.id)){
                        JSONObject value=new JSONObject(BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(original))));
                        value.getJSONArray("targets").getJSONObject(0).put("model_profile",unknown);
                        try{BackgroundAutoTargetPreferences.decode(value.toString());throw new AssertionError("unsupported model admitted");}
                        catch(IllegalArgumentException refused){check(refused.getMessage().contains("首选模型组合"),"unreviewed combination refused before digest validation");}
                    }
                }
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"invalid preference cannot grant model or task authority");
            }
        });
        test("new_text_preferences_cancel_pending_start_without_rewriting_choice",()->{
            for(boolean personal:Arrays.asList(true,false))for(ModelProfile preferred:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
                try(Env e=new Env("cancel-"+personal+"-"+preferred.id,personal?NOTE:PRODUCT,false)){
                    pickTextModel(e,personal,preferred,true);textAssetPort(e,preferred,personal);
                    String saved=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                    e.hold();e.startedSettings();e.ui.cancel();e.finish();e.noTask();
                    check(saved.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),
                            "cancelling task Start retains explicit saved preference");
                    check(e.app.model.configuration().profile==preferred&&!RuntimeConfigTransaction.pending(e.directory),
                            "already started settings transaction finishes without starting a task");
                }
            }
        });
        test("new_text_asset_failure_keeps_previous_runtime_and_saved_preference",()->{
            for(boolean personal:Arrays.asList(true,false))for(ModelProfile preferred:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
                try(Env e=new Env("asset-failure-"+personal+"-"+preferred.id,personal?NOTE:PRODUCT,false)){
                    pickTextModel(e,personal,preferred,true);textAssetPort(e,preferred,personal);
                    String saved=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                    e.hold();e.app.model.failVerification=true;e.startedSettings();e.finish();e.noTask();
                    check(e.app.model.configuration().profile==ModelProfile.LFM3
                            &&Arrays.equals(e.originalConfig,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath())),
                            "failed actual settings transaction retains original runtime, no model fallback task");
                    check(saved.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),
                            "failed asset validation does not silently replace explicit preference");
                }
            }
        });
    }

    private static void clickAutomaticToggle(Env e,boolean checked)throws Exception {
        java.lang.reflect.Method install=MainActivity.class.getDeclaredMethod("installAutomaticTargetListeners");
        install.setAccessible(true);install.invoke(e.ui);
        e.ui.automaticTargetMode.setChecked(checked);
        e.ui.automaticTargetMode.listener.accept(e.ui.automaticTargetMode);
    }
    private static void staleAutomaticToggleCases()throws Exception {
        test("stale_activity_toggle_cannot_replace_new_gui_choice_in_either_direction",()->{
            for(boolean enabled:Arrays.asList(false,true)){
                try(Env e=new Env("stale-toggle-"+enabled,FLIGHT,false)){
                    BackgroundAutoTargetPreferences.Snapshot old=new BackgroundAutoTargetPreferences.Snapshot(!enabled,
                            Arrays.asList(e.notes,e.flight.withModel(ModelProfile.LFM3),e.product));
                    BackgroundAutoTargetPreferences.save(e.app,old);e.ui.automaticTargets=old;
                    e.ui.automaticTargetMode.setChecked(old.automatic);
                    BackgroundAutoTargetPreferences.Snapshot fresh=new BackgroundAutoTargetPreferences.Snapshot(!enabled,
                            Arrays.asList(e.notes.withModel(ModelProfile.QWEN35_4B),e.flight,e.product.withModel(ModelProfile.LFM25_8B_A1B)));
                    BackgroundAutoTargetPreferences.save(e.app,fresh);
                    android.content.SharedPreferences.Memory prefs=e.app.getSharedPreferences("background-auto-targets-v1",0);
                    Map<String,?> exact=prefs.getAll();int commits=prefs.commits;
                    e.ui.stopActivity();e.ui.resumeActivity();
                    check(prefs.commits==commits&&prefs.getAll().equals(exact),"lifecycle does not save the old Activity table");
                    clickAutomaticToggle(e,enabled);
                    check(prefs.commits==commits&&prefs.getAll().equals(exact),"stale toggle cannot commit or replace any saved preference");
                    check(e.ui.automaticTargets.sha256.equals(fresh.sha256)&&e.ui.automaticTargetMode.isChecked()==fresh.automatic,
                            "rejected toggle reloads actual saved table and automatic state without writing");
                    check(e.ui.automaticTargets.entry(e.flight.instanceKey).identitySha256.equals(e.flight.identitySha256),
                            "fresh GUI4 Ctrip profile identity remains exact");
                    check(e.ui.taskState.getText().contains("自动选择未保存")&&e.ui.taskState.getText().contains("偏好已变化"),
                            "owner sees that this toggle was refused, not silently merged or applied");
                    check(e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"rejection cannot start model settings");
                    e.noTask();
                }
            }
        });
        test("stale_automatic_bit_alone_is_not_accepted_as_current",()->{
            try(Env e=new Env("stale-toggle-bit",FLIGHT,false)){
                BackgroundAutoTargetPreferences.Snapshot fresh=e.ui.automaticTargets.withAutomatic(false);
                BackgroundAutoTargetPreferences.save(e.app,fresh);
                android.content.SharedPreferences.Memory prefs=e.app.getSharedPreferences("background-auto-targets-v1",0);
                Map<String,?> exact=prefs.getAll();int commits=prefs.commits;
                clickAutomaticToggle(e,false);
                check(prefs.commits==commits&&prefs.getAll().equals(exact),"even coincidentally equal desired state cannot overwrite a stale table");
                check(e.ui.automaticTargets.sha256.equals(fresh.sha256)&&!e.ui.automaticTargetMode.isChecked(),"fresh saved state is displayed");
                e.noTask();
            }
        });
        test("missing_activity_snapshot_cannot_erase_a_saved_model_table",()->{
            try(Env e=new Env("stale-toggle-null",FLIGHT,false)){
                BackgroundAutoTargetPreferences.Snapshot fresh=e.ui.automaticTargets;
                android.content.SharedPreferences.Memory prefs=e.app.getSharedPreferences("background-auto-targets-v1",0);
                Map<String,?> exact=prefs.getAll();int commits=prefs.commits;
                e.ui.automaticTargets=null;clickAutomaticToggle(e,false);
                check(prefs.commits==commits&&prefs.getAll().equals(exact),"missing local snapshot cannot save empty targets over a real table");
                check(e.ui.automaticTargets.sha256.equals(fresh.sha256),"actual saved preferences can be reloaded after rejection");
                e.noTask();
            }
        });
        test("current_activity_toggle_preserves_every_model_and_scope",()->{
            try(Env e=new Env("current-toggle-model-table",FLIGHT,false)){
                BackgroundAutoTargetPreferences.Snapshot initial=e.ui.automaticTargets;
                android.content.SharedPreferences.Memory prefs=e.app.getSharedPreferences("background-auto-targets-v1",0);
                int commits=prefs.commits;
                for(boolean enabled:Arrays.asList(false,true)){
                    clickAutomaticToggle(e,enabled);
                    BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.load(e.app);
                    check(saved.automatic==enabled&&prefs.commits==++commits,"fresh explicit toggle makes one exact commit");
                    check(saved.sha256.equals(initial.withAutomatic(enabled).sha256),"only the explicit automatic boolean changed");
                    for(BackgroundAutoTargetPreferences.Entry before:initial.targets){
                        check(saved.entry(before.instanceKey).identitySha256.equals(before.identitySha256),"every installed scope and preferred model remains exact");
                    }
                }
                check(e.app.model.verificationCalls==0&&!e.app.modelSettings.isBusy(),"preference toggle does not start model settings");
                e.noTask();
            }
        });
    }


    /** Current resolver/selection/authorization/UI sources. These remain host
     * package/model-asset/schedule ports, not device or generic-business proof. */
    private static void explicitSavedApplicationCases()throws Exception {
        final String owner="在携程中查看首页。只允许打开、点击、滚动、返回、等待、结束。不提交，不支付。";
        final String nonce=String.join("",Collections.nCopies(32,"d"));
        ProfileTarget previous=ProfileCatalogueClient.actual;
        try{
            for(ModelProfile model:Arrays.asList(ModelProfile.LFM3,ModelProfile.MOBI047_35B)){
                final ModelProfile preferred=model;
                test("explicit_unknown_same_saved_instance_and_manual_tool_contract_"+preferred.id,()->{
                    BackgroundAutoTargetPreferences.Entry entry=target(10,ProfileTarget.CTRIP).withModel(preferred);
                    BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                    BackgroundAutoTargetResolver.Resolution result=resolve(owner,saved);
                    check(result.choose(null)==entry&&result.matches.size()==1,"only the named saved instance selected");
                    BackgroundAutoTargetResolver.StartSelection start=result.confirm(entry,nonce,nonce,HASH);
                    check(start.nativeGoal==null&&"explicit_saved_application_unknown_goal.v1".equals(start.recognition),"selection origin is not a dedicated goal");
                    check(start.owner.equals(owner)&&start.ownerSha256.equals(BackgroundAutoTargetPreferences.hash(owner))
                            &&start.snapshot==saved&&start.entry==entry,"original owner and complete saved snapshot retained");
                    BackgroundTaskTarget automatic=BackgroundTaskTarget.resolveAutomaticSelection(owner,start);
                    BackgroundSession.Selection autoSelection=new BackgroundSession.Selection(automatic,true,false);
                    TaskAuthorization auto=TaskAuthorization.parse(owner).forExecutionSelection(autoSelection);
                    autoSelection.requireTaskTarget(owner,auto);
                    BackgroundTaskTarget manual=BackgroundTaskTarget.resolveExplicitSelection(owner,ProfileTarget.CTRIP,
                            Collections.singleton(ProfileTarget.CTRIP),entry.choice.profileTarget);
                    BackgroundSession.Selection manualSelection=new BackgroundSession.Selection(manual,true,false);
                    TaskAuthorization explicit=TaskAuthorization.parse(owner).forExecutionSelection(manualSelection);
                    check(auto.allowedTools.equals(explicit.allowedTools)&&!auto.allowedTools.contains("submit")
                            &&!auto.allowedTools.contains("web.search")&&!auto.allowedTools.contains("notes.create"),
                            "automatic origin adds no tool and preserves exact original prohibitions");
                    check(auto.instructionSha256.equals(explicit.instructionSha256)
                            &&Boolean.FALSE.equals(auto.evidence().get("arbitrary_semantic_constraints_verified")),
                            "transaction and other arbitrary semantic conditions are not newly certified");
                    check(automatic.profileTarget==entry.choice.profileTarget
                            &&automatic.effectivePackages.equals(Collections.singleton(ProfileTarget.CTRIP)),
                            "exact current target-user identity and one package scope");
                    check(Boolean.FALSE.equals(start.evidence().get("grants_dispatch_authority"))
                            &&start.evidence().get("saved_target_list_sha256").equals(saved.sha256),
                            "routing provenance grants no dispatch authority");
                    TaskCompletionGate completion=new TaskCompletionGate(nonce,owner,auto,autoSelection);
                    check(TaskCompletionGate.UNKNOWN.equals(completion.contract.kind)&&completion.nativeGoal()==null
                            &&!completion.verified(null)&&completion.incompleteSummary().contains("部分完成"),
                            "a generic model cannot turn the new route into verified business completion");
                    rejects(()->result.confirm(target(10,ProfileTarget.CTRIP).withModel(preferred),nonce,nonce,HASH));
                    rejects(()->BackgroundTaskTarget.resolveAutomaticSelection(owner+" ",start));
                    check(!result.same(owner+" ",saved)&&!result.same(owner,saved.withAutomatic(false)),
                            "changed owner or saved mode cannot reuse the resolution");
                });
            }
            test("explicit_unknown_ordinary_visible_start_uses_existing_lfm_generation_once",()->{
                try(Env e=new Env("generic-visible-start",owner,false)){
                    BackgroundAutoTargetPreferences.Entry entry=e.flight.withModel(ModelProfile.LFM3);
                    e.ui.automaticTargets=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(e.notes,entry,e.product));
                    BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets);ProfileCatalogueClient.actual=entry.choice.profileTarget;
                    String saved=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                    LocalModelEngine.RuntimeGeneration generation=e.app.model.runtimeGeneration();
                    check(e.ui.start()&&e.app.tasks.schedules==1,"original visible Start schedules exactly once");
                    check(e.app.tasks.selection.taskTarget.nativeGoal==null
                            &&e.app.tasks.selection.taskTarget.automaticStart.entry==entry,
                            "actual ordinary path carries the new provenance, not a fabricated native goal");
                    check(e.app.model.runtimeGeneration()==generation&&e.app.model.verificationCalls==0,
                            "matching actual model uses the original no-settings path");
                    check(saved.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),
                            "automatic Start does not edit the saved target or model");
                    e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"a later callback cannot replay Start");
                }
            });
            test("explicit_unknown_name_is_a_leading_literal_application_clause",()->{
                BackgroundAutoTargetPreferences.Entry entry=target(10,ProfileTarget.CTRIP).withModel(ModelProfile.LFM3);
                BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                for(String actual:Arrays.asList("打开携程","请打开携程应用。","请帮我在携程App中查看首页",
                        "使用携程中查看首页","打开携程，然后查看首页","打开携程后查看首页",
                        "在ctrip.android.view中查看首页"))
                    check(resolve(actual,saved).choose(null)==entry,"complete literal App clause: "+actual);
                for(String actual:Arrays.asList("随便看看携程","不要打开携程","请复述“打开携程”",
                        "查看“在携程中查看首页”这句话","在携程助手中查看首页","打开携程和小米商城",
                        "在携程中","在携程中，","在不存在的应用中查看首页"))
                    rejects(()->resolve(actual,saved).choose(null));
            });
            test("explicit_unknown_names_do_not_choose_between_saved_profiles_or_models",()->{
                BackgroundAutoTargetPreferences.Entry first=target(10,ProfileTarget.CTRIP).withModel(ModelProfile.LFM3);
                for(ModelProfile secondModel:Arrays.asList(ModelProfile.LFM3,ModelProfile.MOBI047_35B,ModelProfile.GUI_OWL_4B)){
                    BackgroundAutoTargetPreferences.Entry second=target(11,ProfileTarget.CTRIP).withModel(secondModel);
                    BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(first,second));
                    rejects(()->resolve(owner,saved).choose(null));
                    rejects(()->resolve(owner,saved).choose(first.instanceKey));
                }
            });
            test("explicit_unknown_visual_and_other_text_preferences_are_not_changed_or_fallbacks",()->{
                for(ModelProfile model:Arrays.asList(ModelProfile.GUI_OWL_4B,ModelProfile.LFM3_VL_2B,ModelProfile.GEMMA4_E2B_VL)){
                    BackgroundAutoTargetPreferences.Entry entry=target(10,ProfileTarget.CTRIP).withModel(model);
                    BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                    String raw=BackgroundAutoTargetPreferences.encode(saved);
                    rejects(()->resolve(owner,saved).choose(null));
                    check(raw.equals(BackgroundAutoTargetPreferences.encode(saved)),"visual saved model retained after refusal");
                }
                for(ModelProfile model:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.LFM25_8B_A1B)){
                    BackgroundAutoTargetPreferences.Entry entry=target(10,ProfileTarget.XIAOMI).withModel(model);
                    BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                    rejects(()->resolve("在小米商城中查看首页",saved).choose(null));
                }
            });
            test("explicit_unknown_aliases_cannot_hide_personal_managed_notes_ambiguity",()->{
                try(Env e=new Env("generic-notes-aliases","在备忘录中查看列表",false)){
                    ProfileTarget profile=new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010367,
                            NOTES,NOTES+"/SyntheticActivity",7,Collections.singletonMap("base",
                            org.trillionnium.hepta.background.ProfileNotesTarget.BASE_APK_SHA256),Collections.singleton(HASH));
                    BackgroundAutoTargetPreferences.Entry managed=BackgroundAutoTargetPreferences.captureProfile(profile);
                    BackgroundAutoTargetPreferences.Snapshot both=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(e.notes,managed));
                    rejects(()->resolve("在备忘录中查看列表",both).choose(null));
                    rejects(()->resolve("在Moto笔记中查看列表",both).choose(e.notes.instanceKey));
                    BackgroundAutoTargetPreferences.Snapshot only=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(managed));
                    rejects(()->resolve("在Moto笔记中查看列表",only).choose(null));
                    check(resolve("在备忘录中查看列表",new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(e.notes))).choose(null)==e.notes,
                            "personal Notes can use its existing generic route without opening managed Notes scope");
                }
            });
            test("dedicated_goals_keep_original_priority_identity_and_visual_model",()->{
                BackgroundAutoTargetPreferences.Entry entry=target(10,ProfileTarget.CTRIP);
                BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                BackgroundAutoTargetResolver.Resolution result=resolve(FLIGHT,saved);
                BackgroundAutoTargetResolver.StartSelection start=result.confirm(entry,nonce,nonce,HASH);
                check(start.nativeGoal!=null&&start.nativeGoal.recognition.equals(start.recognition)
                        &&ModelProfile.GUI_OWL_4B.id.equals(start.entry.modelProfile),
                        "known native Goal and saved visual model keep their exact old path");
                check(NativeAppGoal.hasDedicatedOwnerSyntax(FLIGHT),"same full dedicated grammar is reserved");
                BackgroundAutoTargetPreferences.Snapshot wrong=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(target(10,ProfileTarget.XIAOMI)));
                rejects(()->resolve(FLIGHT,wrong).choose(null));
            });
            test("dedicated_syntax_with_rejected_fields_never_downgrades_to_unknown_route",()->{
                BackgroundAutoTargetPreferences.Entry ctrip=target(10,ProfileTarget.CTRIP).withModel(ModelProfile.LFM3);
                BackgroundAutoTargetPreferences.Entry xiaomi=target(10,ProfileTarget.XIAOMI);
                BackgroundAutoTargetPreferences.Snapshot saved=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(ctrip,xiaomi));
                long wall=java.time.Instant.parse("2099-11-17T12:00:00Z").toEpochMilli();
                NativeAppGoal.DeviceDateBasis basis=NativeAppGoal.DeviceDateBasis.fromDeviceSamples(wall,wall+1,1000,1001,"UTC","UTC");
                for(String actual:Arrays.asList("在携程中查询2099年2月30日北京到上海的单程机票，1名成人",
                        "在携程中查2000年1月1日北京到上海的机票",
                        "在小米商城中搜索小米AX6000，读取实际商品页面显示的当前价格并说明商品型号。只查询，不购买、不提交订单、不支付。")){
                    check(NativeAppGoal.hasDedicatedOwnerSyntax(actual),"full known syntax remains reserved despite unsupported fields");
                    rejects(()->BackgroundAutoTargetResolver.resolve(actual,saved,TaskAuthorization.parse(actual),basis).choose(null));
                }
                String relative="在携程中查明天北京到上海的机票";
                check(NativeAppGoal.hasDedicatedOwnerSyntax(relative),"relative syntax is reserved without invented clock");
                rejects(()->resolve(relative,saved).choose(null));
                BackgroundAutoTargetResolver.Resolution actual=BackgroundAutoTargetResolver.resolve(relative,saved,TaskAuthorization.parse(relative),basis);
                check(actual.choose(null)==ctrip&&actual.confirm(ctrip,nonce,nonce,HASH).nativeGoal!=null,
                        "the original dedicated date-aware route remains available with actual required input");
            });
            test("dedicated_notes_body_and_unsupported_create_do_not_become_app_selectors",()->{
                try(Env e=new Env("generic-notes-boundary",NOTE,false)){
                    check(resolve(NOTE,e.ui.automaticTargets).choose(null)==e.notes,"quoted App names remain Notes data");
                    String ambiguous="在备忘录里新建一条备忘录，然后打开携程";
                    check(NotesOwnerIntent.explicitCreateRequest(ambiguous),"existing Notes create refusal classifier");
                    rejects(()->resolve(ambiguous,e.ui.automaticTargets).choose(null));
                    rejects(()->resolve("网页搜索携程",e.ui.automaticTargets).choose(null));
                }
            });
            test("explicit_unknown_stale_installed_identity_cannot_start_or_switch_models",()->{
                try(Env e=new Env("generic-stale-install","在备忘录中查看列表",false)){
                    e.app.getPackageManager().install(NOTES,10491,new byte[]{9});
                    check(!e.ui.start(),"unchanged original current installed identity check rejects stale saved App");
                    e.noTask();check(e.app.model.verificationCalls==0,"no model preparation after identity rejection");
                }
            });
            for(String variant:Arrays.asList("owner","saved-list")){
                final String change=variant;
                test("explicit_unknown_pending_start_invalidated_by_"+change,()->{
                    try(Env e=new Env("generic-pending-"+change,owner,true)){
                        BackgroundAutoTargetPreferences.Entry entry=e.flight.withModel(ModelProfile.LFM3);
                        e.ui.automaticTargets=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(entry));
                        BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets);ProfileCatalogueClient.actual=entry.choice.profileTarget;
                        e.hold();e.startedSettings();
                        if("owner".equals(change))e.ui.edit(owner+" ");
                        else BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets.withAutomatic(false));
                        e.finish();e.noTask();
                    }
                });
            }
        }finally{ProfileCatalogueClient.actual=previous;}
    }

    public static void main(String[] args)throws Exception {
        root=Paths.get(args[0]);Files.createDirectories(root);android.os.Looper.getMainLooper();
        ProfileTarget originalCatalogue=ProfileCatalogueClient.actual;
        try{flightPreferenceCases(Paths.get(args[1]));textPreferenceCases();staleAutomaticToggleCases();}
        finally{ProfileCatalogueClient.actual=originalCatalogue;android.app.AlertDialog.shown=null;}
        test("saved_instance_list_roundtrip_digest_and_manual_preferences_untouched",()->{
            try(Env e=new Env("roundtrip",NOTE,false)){
                BackgroundUiPreferences.save(e.app,e.notes.choice);Map<String,?> before=e.app.getSharedPreferences("background-ui-choice-v1",0).getAll();
                String encoded=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                BackgroundAutoTargetPreferences.Snapshot again=BackgroundAutoTargetPreferences.decode(encoded);
                check(again.sha256.equals(e.ui.automaticTargets.sha256)&&again.targets.size()==3,"full identity/model list roundtrip");
                BackgroundAutoTargetPreferences.save(e.app,again);check(before.equals(e.app.getSharedPreferences("background-ui-choice-v1",0).getAll()),"independent preference file");
                check(again.entry(e.flight.instanceKey).modelProfile.equals(ModelProfile.GUI_OWL_4B.id),"visible Ctrip GUI preference");
            }
        });
        test("notes_body_app_names_never_route_and_old_long_contract_kept",()->{
            try(Env e=new Env("notes-routing",NOTE,false)){
                BackgroundAutoTargetResolver.Resolution r=resolve(NOTE,e.ui.automaticTargets);check(r.matches.size()==1&&r.choose(null)==e.notes,"full Notes body remains data");
                check(TaskCompletionGate.NOTES.equals(TaskCompletionGate.Contract.parse(NOTE,TaskAuthorization.parse(NOTE)).kind),"old complete Notes contract actually parsed");
                check(resolve(PRODUCT,e.ui.automaticTargets).choose(null)==e.product,"actual native shopping parser");
                String preview="在小米商城买1台小米路由器AX3000T，预算不超过200元，核对商品、数量和总额后停在订单确认页，不提交，不支付";
                check(resolve(preview,e.ui.automaticTargets).choose(null)==e.product,"complete order-preview owner picks the stored native Xiaomi instance");
                check(resolve(preview+"，然后支付",e.ui.automaticTargets).matches.isEmpty(),"added transaction cannot route as a preview");
                check(resolve(FLIGHT,e.ui.automaticTargets).choose(null)==e.flight,"actual native flight parser");
            }
        });
        test("same_package_different_profile_ambiguous_requires_exact_instance",()->{
            try(Env e=new Env("ambiguity",FLIGHT,false)){
                BackgroundAutoTargetPreferences.Entry another=target(11,ProfileTarget.CTRIP);
                BackgroundAutoTargetPreferences.Snapshot list=new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(e.flight,another,e.notes));
                BackgroundAutoTargetResolver.Resolution r=resolve(FLIGHT,list);check(r.matches.size()==2,"no package deduplication");rejects(()->r.choose(null));
                check(r.choose(another.instanceKey)==another,"visible exact instance selection");rejects(()->r.choose(e.product.instanceKey));
            }
        });
        test("unknown_zero_saved_match_and_wrong_original_owner_refuse",()->{
            try(Env e=new Env("unknown",NOTE,false)){
                rejects(()->resolve("随便看看携程和小米",e.ui.automaticTargets).choose(null));
                rejects(()->resolve(FLIGHT,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(e.notes))).choose(null));
                rejects(()->BackgroundAutoTargetResolver.resolve(FLIGHT,e.ui.automaticTargets,TaskAuthorization.parse(NOTE)));
            }
        });
        test("six_limit_duplicate_profile_user_serial_conflict_and_empty_automatic",()->{
            List<BackgroundAutoTargetPreferences.Entry> items=new ArrayList<BackgroundAutoTargetPreferences.Entry>();for(int i=10;i<16;i++)items.add(target(i,ProfileTarget.CTRIP));
            check(new BackgroundAutoTargetPreferences.Snapshot(true,items).targets.size()==6,"exact six entries allowed");items.add(target(16,ProfileTarget.CTRIP));rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,items));
            rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,Collections.<BackgroundAutoTargetPreferences.Entry>emptyList()));
            rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(items.get(0),items.get(0))));
            ProfileTarget changed=new ProfileTarget(new ProfileIdentity(10,9999,0,ProfileIdentity.MANAGED),1010367,ProfileTarget.XIAOMI,ProfileTarget.XIAOMI+"/Synthetic",1,Collections.singletonMap("base",HASH),Collections.singleton(HASH));
            rejects(()->new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(items.get(0),BackgroundAutoTargetPreferences.captureProfile(changed))));
        });
        test("strict_preference_schema_model_identity_hash_and_trailing_data",()->{
            try(Env e=new Env("json",NOTE,false)){
                String raw=BackgroundAutoTargetPreferences.encode(e.ui.automaticTargets);
                rejects(()->BackgroundAutoTargetPreferences.decode(raw+" {}"));
                rejects(()->BackgroundAutoTargetPreferences.decode(new JSONObject(raw).put("unknown",1).toString()));
                JSONObject bad=new JSONObject(raw);bad.getJSONArray("targets").getJSONObject(0).put("compute","gpu");rejects(()->BackgroundAutoTargetPreferences.decode(bad.toString()));
                rejects(()->BackgroundAutoTargetPreferences.decode(new JSONObject(raw).put("sha256",HASH).toString()));
                e.app.getSharedPreferences("background-auto-targets-v1",0).fail=true;boolean failed=false;try{BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets);}catch(IllegalStateException expected){failed=true;}check(failed,"commit failure is visible");
            }
        });
        test("start_selection_provenance_original_owner_singleton_and_distinct_binding",()->{
            try(Env e=new Env("binding",FLIGHT,false)){
                BackgroundAutoTargetResolver.Resolution r=resolve(FLIGHT,e.ui.automaticTargets);String nonce=String.join("",Collections.nCopies(32,"b"));
                BackgroundAutoTargetResolver.StartSelection s=r.confirm(e.flight,nonce,e.app.model.runtimeGeneration().id,e.app.model.runtimeGeneration().source.sha());
                BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(FLIGHT,s);BackgroundSession.Selection selection=new BackgroundSession.Selection(target,true,false);
                TaskAuthorization a=TaskAuthorization.parse(FLIGHT).forExecutionSelection(selection);selection.requireTaskTarget(FLIGHT,a);
                check(target.profileTarget==e.flight.choice.profileTarget&&target.effectivePackages.equals(Collections.singleton(ProfileTarget.CTRIP)),"actual same ProfileTarget singleton");
                check(Boolean.FALSE.equals(s.evidence().get("grants_dispatch_authority"))&&s.evidence().get("saved_target_list_sha256").equals(e.ui.automaticTargets.sha256),"origin evidence has no dispatch authority");
                check(!target.targetSha256.equals(BackgroundTaskTarget.resolveExplicitSelection(FLIGHT,ProfileTarget.CTRIP,Collections.singleton(ProfileTarget.CTRIP),e.flight.choice.profileTarget).targetSha256),"auto origin changes binding");
                rejects(()->BackgroundTaskTarget.resolveAutomaticSelection(PRODUCT,s));rejects(()->r.confirm(target(10,ProfileTarget.CTRIP),nonce,e.app.model.runtimeGeneration().id,HASH));
            }
        });
        test("current_matching_model_no_settings_write_single_start",()->{
            try(Env e=new Env("same",NOTE,false)){
                LocalModelEngine.RuntimeGeneration before=e.app.model.runtimeGeneration();byte[] config=Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath());
                check(e.ui.start(),"actual visible Start");check(e.app.tasks.schedules==1&&!e.ui.pending(),"one original schedule");
                check(e.app.model.verificationCalls==0&&e.app.model.runtimeGeneration()==before,"no settings transaction for same profile");
                check(Arrays.equals(config,Files.readAllBytes(before.source.path.toPath()))&&!new File(e.directory,"runtime-settings").exists(),"runtime config untouched");
                check(e.app.tasks.selection.taskTarget.automaticStart!=null&&e.app.tasks.selection.independentPersonalDisplay,"actual target selection plus original display mode");
                e.ui.onLocalModelSettingsChanged();e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"second callback cannot schedule");
            }
        });
        test("gui_preference_real_settings_transaction_new_generation_then_original_start",()->{
            try(Env e=new Env("switch-gui",FLIGHT,false)){
                e.hold();LocalModelEngine.RuntimeGeneration before=e.app.model.runtimeGeneration();e.startedSettings();e.finish();
                check(e.app.tasks.schedules==1&&!e.ui.pending(),"only after real transaction callback");
                check(e.app.model.runtimeGeneration()!=before&&e.app.model.configuration().profile==ModelProfile.GUI_OWL_4B,"actual new generation/config");
                check(e.app.model.verificationCalls==1&&RuntimeConfigTransaction.restoreAvailable(e.directory),"original transaction committed exact restore pointer");
                check(e.app.tasks.selection.profileTarget==e.flight.choice.profileTarget&&e.app.tasks.selection.independentProfileDisplay,"same managed instance");
                check(!RuntimeConfigTransaction.pending(e.directory),"durable pending marker retired");
                e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"no callback replay");
            }
        });
        test("notes_preference_returns_to_npu_with_same_transaction",()->{
            try(Env e=new Env("switch-notes",NOTE,true)){
                e.hold();e.startedSettings();e.finish();check(e.app.tasks.schedules==1&&e.app.model.configuration().profile==ModelProfile.LFM3,"per target switch before task");
                check(e.app.model.verificationCalls==1&&e.app.tasks.selection.taskTarget.packageName.equals(NOTES),"one settings and one singleton task");
            }
        });
        for(String variant:new String[]{"text","choice","mode","background_mode","saved_list","focus","stop_resume","cancel","second_start"}){
            test("pending_invalidation_"+variant,()->{
                try(Env e=new Env("invalidate-"+variant,FLIGHT,false)){
                    e.hold();e.startedSettings();
                    if("text".equals(variant))e.ui.edit(PRODUCT);
                    else if("choice".equals(variant))e.ui.choose(e.product.instanceKey);
                    else if("mode".equals(variant))e.ui.mode(false);
                    else if("background_mode".equals(variant))e.ui.backgroundMode.setChecked(false);
                    else if("saved_list".equals(variant))BackgroundAutoTargetPreferences.save(e.app,e.ui.automaticTargets.withAutomatic(false));
                    else if("focus".equals(variant))e.ui.onWindowFocusChanged(false);
                    else if("stop_resume".equals(variant))e.ui.stopActivity();
                    else if("cancel".equals(variant))e.ui.cancel();
                    else check(!e.ui.start(),"second Start while settings busy refused");
                    e.finish();if("stop_resume".equals(variant))e.ui.resumeActivity();e.noTask();
                }
            });
        }
        test("settings_failure_actual_rollback_wrong_profile_never_resumes",()->{
            try(Env e=new Env("asset-fail",FLIGHT,false)){
                e.hold();e.app.model.failVerification=true;e.startedSettings();e.finish();e.noTask();
                check(e.app.model.configuration().profile==ModelProfile.LFM3&&Arrays.equals(e.originalConfig,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath())),"actual original config restored");
                check(e.ui.automaticStartFeedback.contains("declared unavailable model asset port")
                        &&e.ui.automaticStartFeedback.contains("已保留或恢复原始配置"),"main Start feedback retains this settings failure and exact rollback outcome");
            }
        });
        test("memory_archive_failure_keeps_original_model_failure",()->{
            android.system.Os.reset();
            try(Env e=new Env("memory-archive-rejected",FLIGHT,false)){
                e.hold();e.app.model.failVerification=true;e.startedSettings();
                android.system.Os.fail("PARTIAL_WRITE","memory-admission-",1,false);
                e.finish();e.noTask();
                check(android.system.Os.triggered,"actual private receipt write fault reached");
                check(e.ui.automaticStartFeedback.contains("declared unavailable model asset port")
                        &&e.ui.automaticStartFeedback.contains("内存检查记录未保存"),"original failure and diagnostic fault both remain visible");
                check(Arrays.equals(e.originalConfig,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath()))
                        &&!RuntimeConfigTransaction.pending(e.directory),"exact rollback and pending cleanup remain intact");
            }finally{android.system.Os.reset();}
        });
        test("memory_archive_failure_does_not_reject_valid_configuration",()->{
            android.system.Os.reset();
            try(Env e=new Env("memory-archive-valid",FLIGHT,false)){
                e.hold();e.startedSettings();android.system.Os.fail("PARTIAL_WRITE","memory-admission-",1,false);
                e.finish();
                check(android.system.Os.triggered,"actual private receipt write fault reached");
                check(e.app.tasks.schedules==1&&e.app.model.configuration().profile==ModelProfile.GUI_OWL_4B
                        &&!RuntimeConfigTransaction.pending(e.directory),"original commit and visible Start still succeed once");
                check(e.app.modelSettings.failure()==null&&e.app.modelSettings.state().contains("内存检查记录未保存"),
                        "diagnostic warning does not fabricate settings failure");
            }finally{android.system.Os.reset();}
        });
        test("settings_failure_does_not_leak_into_new_attempt",()->{
            try(Env e=new Env("settings-failure-reset",FLIGHT,false)){
                e.hold();e.app.model.failVerification=true;e.startedSettings();e.finish();e.noTask();
                check(e.app.modelSettings.failure()!=null,"failed attempt is available to its callback");
                e.hold();e.app.model.failVerification=false;e.startedSettings();
                check(e.app.modelSettings.failure()==null,"new attempt clears only prior diagnostic failure");
                e.finish();check(e.app.tasks.schedules==1&&e.app.modelSettings.failure()==null,"new valid attempt starts exactly once");
            }
        });
        test("current_generation_invalid_readiness_prevents_settings_and_schedule",()->{
            try(Env e=new Env("invalid-runtime",FLIGHT,false)){
                e.app.model.hostError();check(!e.ui.start(),"invalid actual configuration refused");e.noTask();check(e.app.model.verificationCalls==0,"no new settings admission");
            }
        });
        test("same_profile_actual_source_changed_refuses_without_schedule",()->{
            try(Env e=new Env("changed-source",NOTE,false)){
                Files.write(new File(e.directory,"model/runtime-config.json").toPath(),RuntimeConfigTransaction.selected(ModelProfile.LFM3.id,"gpu"));
                check(!e.ui.start(),"same object profile is insufficient when actual source changed");e.noTask();check(e.app.model.verificationCalls==0,"no settings fallback");
            }
        });
        test("actual_generation_replaced_during_final_ui_binding_refuses",()->{
            try(Env e=new Env("generation-change",NOTE,false)){
                final LocalModelEngine.RuntimeGeneration old=e.app.model.runtimeGeneration();
                e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->{
                    e.app.getSharedPreferences("background-auto-targets-v1",0).beforeRead=()->{
                        try{e.app.model.hostGeneration(LocalModelEngine.generation(old.source,new ModelFileVerifier()));}
                        catch(Exception failure){throw new IllegalStateException(failure);}
                    };
                };
                // The second read occurs with the original pending already captured.
                // A new actual generation has identical bytes but a distinct identity.
                check(!e.ui.start(),"runtime/profile mismatch cannot be accepted as current readiness");e.noTask();
            }
        });
        test("ordinary_start_failure_clears_pending_and_no_late_callback_retry",()->{
            try(Env e=new Env("schedule-fail",NOTE,false)){
                e.app.tasks.failSchedule=true;check(!e.ui.start(),"original task slot admission failure");
                check(e.app.tasks.schedules==1&&!e.ui.pending(),"attempt consumed, no pending retained");e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"no retry after failed schedule");
            }
        });
        test("scope_nonbutton_absent_visibility_and_stale_install_all_refuse",()->{
            try(Env e=new Env("nonbutton",NOTE,false)){check(!e.ui.startForeign(),"nonbutton source");e.noTask();}
            try(Env e=new Env("visibility",NOTE,false)){e.ui.focused=false;check(!e.ui.start(),"no actual focus");e.noTask();}
            try(Env e=new Env("scope",FLIGHT,false)){Files.write(new File(e.directory,QualificationScope.FILE_NAME).toPath(),new byte[]{1});check(!e.ui.start(),"scope before settings");e.noTask();check(e.app.model.verificationCalls==0,"no settings before scope rejection");}
            try(Env e=new Env("stale-install",NOTE,false)){e.app.getPackageManager().install(NOTES,10491,new byte[]{9});check(!e.ui.start(),"actual PackageManager differs");e.noTask();}
        });
        test("manual_explicit_initial_not_overridden_by_owner_or_saved_auto_list",()->{
            try(Env e=new Env("manual",FLIGHT,false)){
                e.ui.mode(false);e.ui.manual=e.notes.choice;e.ui.manualPersonal=true;e.ui.backgroundPackages.add(NOTES);
                check(e.ui.start(),"ordinary manual Start remains allowed");check(e.app.tasks.selection.taskTarget.packageName.equals(NOTES)&&e.app.tasks.selection.taskTarget.nativeGoal==null,"explicit Notes wins flight owner as before");
                check(e.app.tasks.selection.taskTarget.automaticStart==null&&e.app.model.verificationCalls==0,"no auto provenance or model switch in manual mode");
            }
        });
        test("Ctrip_lfm3vl_tools_row_keeps_one_instance_and_other_targets",()->{
            try(Env e=new Env("lfm-vl-row",FLIGHT,false)){
                android.app.AlertDialog d;
                ProfileCatalogueClient.listed=Arrays.asList(e.flight.choice.profileTarget,e.product.choice.profileTarget);
                try{d=picker(e);}finally{ProfileCatalogueClient.listed=null;}
                int image=d.row("携程","LFM3-VL"),gui=d.row("携程","GUI-Owl");
                check(image>=0&&gui>=0&&image!=gui&&!d.checked(image),"new image tools row is explicit and initially unselected");
                d.tap(image);d.bindVisibleRows();check(d.checked(image)&&!d.checked(gui),"same installed instance retains one selected model");
                d.save();BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.load(e.app);
                check(saved.entry(e.flight.instanceKey).modelProfile.equals(ModelProfile.LFM3_VL_2B.id),"saved Ctrip preference is exact LFM3-VL profile");
                check(saved.entry(e.notes.instanceKey).identitySha256.equals(e.notes.identitySha256)
                        &&saved.entry(e.product.instanceKey).identitySha256.equals(e.product.identitySha256),"unrelated targets remain byte-identical identities");
                rejects(()->e.notes.withModel(ModelProfile.LFM3_VL_2B));rejects(()->e.product.withModel(ModelProfile.LFM3_VL_2B));
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"preference selection alone never starts work or changes runtime");
            }
        });
        test("Ctrip_same_lfm3vl_observe_runtime_requires_new_explicit_tools_generation",()->{
            for(boolean fail:new boolean[]{false,true})try(Env e=new Env("lfm-vl-observe-switch-"+fail,FLIGHT,false)){
                // Explicit asset-presence port only; original settings verification is
                // still the declared host boundary, not successful real GGUF import.
                File image=new File(e.directory,ModelProfile.LFM3_VL_2B.visualDirectory());check(image.mkdir(),"fresh LFM3-VL asset-presence boundary");
                Files.write(new File(image,ModelProfile.LFM3_VL_2B.fileName).toPath(),new byte[]{1});
                Files.write(new File(image,VlmResultContract.named(ModelProfile.LFM3_VL_2B.id).projectorFilename).toPath(),new byte[]{1});
                byte[] observe=RuntimeConfigTransaction.selectedVisualObservation("npu");
                Files.write(new File(e.directory,"model/runtime-config.json").toPath(),observe);
                e.app.model.hostGeneration(LocalModelEngine.generation(RuntimeConfigTransaction.current(e.directory),new ModelFileVerifier()));
                LocalModelEngine.RuntimeGeneration prior=e.app.model.runtimeGeneration();
                android.app.AlertDialog d=picker(e);d.tap(d.row("携程","LFM3-VL"));d.save();
                e.app.model.failVerification=fail;e.hold();e.startedSettings();e.finish();
                if(fail){e.noTask();check(e.app.model.configuration().visualObservationOnly
                        &&Arrays.equals(observe,Files.readAllBytes(new File(e.directory,"model/runtime-config.json").toPath())),"failed qualification preserves exact observation mode and bytes");}
                else{
                    check(e.app.model.runtimeGeneration()!=prior&&e.app.model.configuration().nativeCalendarToolsConfiguration(),"same model name cannot skip actual mode-changing settings transaction");
                    check(e.app.tasks.schedules==1&&e.app.tasks.selection.independentProfileDisplay
                            &&e.app.tasks.selection.profileTarget.same(e.flight.choice.profileTarget),"one visible Start schedules only the same independent profile instance");
                    check(e.app.tasks.selection.taskTarget.automaticStart.entry.modelProfile.equals(ModelProfile.LFM3_VL_2B.id),"Start retains exact saved model binding");
                }
                check(e.app.model.verificationCalls==1,"one actual settings verification with no retry");
            }
        });
        explicitSavedApplicationCases();
        boolean pass=true;for(JSONObject row:results)pass&=row.getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.automatic-target-cases.v1").put("all_pass",pass).put("cases",results.size()).put("assertions",assertions)
                .put("case_results",new JSONArray(results)).put("phone_operations",0).put("model_inference",false).put("android_runtime",false).put("business_verified",false)
                .put("actual_transaction_and_ui_methods",true).put("android_asset_process_and_schedule_ports",true);
        Files.write(root.resolve("RESULT.json"),report.toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(report.toString());System.exit(pass?0:1);
    }
}
