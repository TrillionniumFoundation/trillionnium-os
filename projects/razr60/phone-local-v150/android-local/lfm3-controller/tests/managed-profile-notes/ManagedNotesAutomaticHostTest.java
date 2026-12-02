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
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;

/** Actual parser/selection/preferences/UI/transaction; Android, package inventory,
 * model-asset validation and final task scheduling remain declared host ports. */
public final class ManagedNotesAutomaticHostTest {
    private static Path root;
    private static int assertions;
    private static final List<JSONObject> rows=new ArrayList<JSONObject>();
    private static final String NOTES="com.motorola.stylus";
    private static final String BODY="工作笔记 MN01";
    private static final String OWNER="在工作资料里的 Moto 笔记新建并保存一条笔记，正文为“"+BODY+"”，从笔记列表重新打开核对正文。";
    private static final String GENERIC="在 Moto 笔记里新建并保存一条笔记，正文为“"+BODY+"”，从笔记列表重新打开核对正文。";
    private static final String SIGNER=BackgroundAutoTargetPreferences.hash("explicit synthetic work-profile signer");
    private interface Work {void run()throws Exception;}
    private static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    private static void rejects(Work action)throws Exception{
        boolean rejected=false;try{action.run();}catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}
        check(rejected,"actual production rejection required");
    }
    private static void test(String name,Work action){
        int before=assertions;JSONObject row=new JSONObject().put("name",name);rows.add(row);
        try{action.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false).put("error",e.toString());e.printStackTrace();}
        row.put("assertions",assertions-before);
    }
    private static ProfileTarget profile(int user,long serial,int uid,String hash){
        return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),uid,NOTES,
                NOTES+"/com.motorola.stylus.manager.NoteManagerActivity",360003421L,
                Collections.singletonMap("base",hash),Collections.singleton(SIGNER));
    }
    private static ProfileTarget actualProfile(){return profile(10,10L,1010382,ProfileNotesTarget.BASE_APK_SHA256);}
    private static BackgroundAutoTargetResolver.Resolution resolve(String owner,BackgroundAutoTargetPreferences.Snapshot list){
        return BackgroundAutoTargetResolver.resolve(owner,list,TaskAuthorization.parse(owner));
    }
    private static final class Env implements AutoCloseable {
        final File files;
        final LocalProbeApplication app;
        final MainActivity ui;
        final BackgroundAutoTargetPreferences.Entry personal,work;
        final BackgroundAutoTargetPreferences.Snapshot saved;
        Env(String name,String owner,boolean saveWork)throws Exception{
            files=root.resolve(name).toFile();check(files.mkdir(),"fresh host case directory");
            android.system.Os.chmod(files.getPath(),0700);
            File model=new File(files,"model");check(model.mkdir(),"fresh model directory");android.system.Os.chmod(model.getPath(),0700);
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),RuntimeConfigTransaction.selected(ModelProfile.MOBI047_35B.id,"npu"));
            Files.write(new File(model,ModelProfile.LFM3.fileName).toPath(),new byte[]{1});
            app=new LocalProbeApplication(files);
            app.getPackageManager().install(NOTES,10382,"synthetic personal signer".getBytes(StandardCharsets.UTF_8));
            personal=BackgroundAutoTargetPreferences.captureNotes(app).withModel(ModelProfile.MOBI047_35B);
            work=BackgroundAutoTargetPreferences.captureProfile(actualProfile());
            saved=new BackgroundAutoTargetPreferences.Snapshot(true,saveWork?Arrays.asList(personal,work):Collections.singletonList(personal));
            ProfileCatalogueClient.actual=work.choice.profileTarget;
            ProfileCatalogueClient.listed=Collections.singletonList(work.choice.profileTarget);
            ui=new MainActivity(app,saved,owner);
        }
        void hold(){app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);}
        void startHeld()throws Exception{
            check(ui.start(),"actual visible Start accepts model preparation");
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<end)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&ui.pending()&&app.modelSettings.isBusy(),"actual model transaction reached declared asset port");
            check(app.tasks.schedules==0,"no task scheduled before settings commit");
        }
        void finish()throws Exception{
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<end)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"real settings callback drained");
        }
        void noTask(){
            check(app.tasks.schedules==0&&!ui.pending(),"invalidated operation cannot schedule");
            ui.onLocalModelSettingsChanged();check(app.tasks.schedules==0,"later callback cannot resurrect Start");
        }
        public void close(){
            if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();
            app.modelSettings.close();app.model.close();ProfileCatalogueClient.actual=null;ProfileCatalogueClient.listed=null;android.app.AlertDialog.shown=null;
        }
    }
    private static android.app.AlertDialog picker(Env e)throws Exception{
        android.app.AlertDialog.shown=null;e.ui.openTargetPicker();
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(android.app.AlertDialog.shown==null&&System.nanoTime()<end)android.os.Handler.pump();
        check(android.app.AlertDialog.shown!=null,"real automatic picker opened");
        return android.app.AlertDialog.shown;
    }

    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectories(root);android.os.Looper.getMainLooper();
        test("natural_work_qualifiers_bind_exact_quoted_body",()->{
            for(String prefix:Arrays.asList("在工作资料里的 Moto 笔记","在工作资料中的 Moto 笔记","在工作资料10的 Moto 笔记里")){
                String owner=prefix+"新建并保存一条笔记，正文为“"+BODY+"”，从笔记列表重新打开核对正文。";
                NotesOwnerIntent.Result parsed=NotesOwnerIntent.parse(owner);
                check(parsed.supported&&parsed.requiredManagedProfile10&&parsed.quotedBody,"whole natural work request supported");
                check(BODY.equals(parsed.body)&&BODY.equals(owner.substring(parsed.bodyStartUtf16,parsed.bodyEndUtf16)),"original UTF16 body span unchanged");
                check(!parsed.grantsToolAuthority&&!parsed.masksOwnerBodyForAuthority()&&owner.equals(parsed.maskedOwnerForAuthority(owner)),"work qualifier is not tool authority and owner remains whole");
                check(TaskCompletionGate.NOTES.equals(TaskCompletionGate.Contract.parse(owner,TaskAuthorization.parse(owner)).kind),"real contract chooses Notes persistence");
            }
        });
        test("generic_note_keeps_same_package_instance_ambiguity",()->{
            try(Env e=new Env("generic",GENERIC,true)){
                BackgroundAutoTargetResolver.Resolution r=resolve(GENERIC,e.saved);
                check(r.matches.size()==2,"personal and work copies remain distinct");
                rejects(()->r.choose(null));
                check(r.choose(e.personal.instanceKey)==e.personal&&r.choose(e.work.instanceKey)==e.work,"explicit instance selects exactly one");
                check(!e.ui.start()&&e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"ambiguous Start reaches no model or schedule");
            }
        });
        test("work_owner_never_falls_back_to_personal_copy",()->{
            try(Env e=new Env("personal-only",OWNER,false)){
                check(resolve(OWNER,e.saved).matches.isEmpty(),"work request does not match personal saved entry");
                rejects(()->resolve(OWNER,e.saved).choose(null));
                rejects(()->BackgroundTaskTarget.resolveExplicitSelection(OWNER,NOTES,Collections.singleton(NOTES)));
                check(!e.ui.start()&&e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"no personal fallback on Start");
            }
        });
        test("picker_exposes_independent_data_without_automatic_selection",()->{
            try(Env e=new Env("picker-cancel",OWNER,false)){
                String before=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                android.app.AlertDialog d=picker(e);
                int personal=d.row("个人空间","MiniCPM-V"),work=d.row("独立数据副本","LFM3-1.7B");
                check(personal>=0&&work>=0&&d.checked(personal)&&!d.checked(work),"real existing personal preference retained; work copy visibly independent");
                check(d.row("独立数据副本","MiniCPM-V")==-1&&d.row("独立数据副本","LFM3-VL")==-1,"managed Notes exposes only admitted LFM3 text profile");
                d.cancel();
                check(before.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"canceling picker preserves actual preferences");
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"picker neither starts task nor changes model");
            }
        });
        test("real_picker_save_preserves_personal_and_adds_exact_work_instance",()->{
            try(Env e=new Env("picker-save",OWNER,false)){
                android.app.AlertDialog d=picker(e);int work=d.row("独立数据副本","LFM3-1.7B");check(work>=0,"work row present");
                d.tap(work);d.save();
                BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.load(e.app);
                check(saved.targets.size()==2,"same package keeps two different instances");
                check(saved.entry(e.personal.instanceKey).identitySha256.equals(e.personal.identitySha256),"original personal Mobi choice preserved");
                check(saved.entry("profile:10:10:"+NOTES).identitySha256.equals(e.work.identitySha256),"actual work instance explicitly saved");
                check(e.app.tasks.schedules==0&&e.app.model.verificationCalls==0,"saving preferences is not Start authority");
            }
        });
        test("actual_start_reconfigures_mobi_to_lfm3_then_one_managed_schedule",()->{
            try(Env e=new Env("start-work",OWNER,true)){
                LocalModelEngine.RuntimeGeneration before=e.app.model.runtimeGeneration();
                String list=BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app));
                e.hold();e.startHeld();e.finish();
                check(e.app.tasks.schedules==1&&e.app.tasks.selection!=null,"one original schedule after completed transaction");
                check(e.app.tasks.selection.independentProfileDisplay&&!e.app.tasks.selection.independentPersonalDisplay,"work route is distinct from personal independent display");
                check(e.app.tasks.selection.profileTarget.same(e.work.choice.profileTarget),"same full UID/package/profile installation selected");
                BackgroundTaskTarget actual=e.app.tasks.selection.taskTarget;
                check(actual.explicitSelection&&actual.automaticStart!=null&&actual.profileTarget.fullUid==1010382,"exact automatic selection and full UID retained");
                check(actual.profileTarget.profile.userId==10&&actual.profileTarget.profile.serial==10L,"actual work user/serial retained");
                check(e.app.model.configuration().profile==ModelProfile.LFM3&&e.app.model.configuration().contextTokens==8192&&e.app.model.configuration().threads==4,"actual LFM3 text config published");
                check(e.app.model.runtimeGeneration()!=before,"fresh real runtime generation was published");
                check(list.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(e.app))),"Start does not rewrite saved personal/work preferences");
                check(OWNER.equals(e.app.tasks.owner),"original owner delivered unchanged");
            }
        });
        test("owner_change_invalidates_pending_transaction",()->{
            try(Env e=new Env("owner-change",OWNER,true)){
                e.hold();e.startHeld();e.ui.edit(GENERIC);e.finish();e.noTask();
            }
        });
        test("saved_list_change_invalidates_pending_transaction",()->{
            try(Env e=new Env("prefs-change",OWNER,true)){
                e.hold();e.startHeld();
                BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(e.personal)));
                e.finish();e.noTask();
            }
        });
        test("saved_target_uid_change_invalidates_pending_transaction",()->{
            try(Env e=new Env("uid-change",OWNER,true)){
                e.hold();e.startHeld();
                BackgroundAutoTargetPreferences.Entry changed=BackgroundAutoTargetPreferences.captureProfile(
                        profile(10,10L,1010383,ProfileNotesTarget.BASE_APK_SHA256));
                check(changed.instanceKey.equals(e.work.instanceKey)&&!changed.identitySha256.equals(e.work.identitySha256),
                        "same profile package key cannot hide a changed full UID");
                BackgroundAutoTargetPreferences.save(e.app,new BackgroundAutoTargetPreferences.Snapshot(true,
                        Arrays.asList(e.personal,changed)));
                e.finish();e.noTask();
                check(e.app.tasks.schedules==0,"changed saved installation identity cannot schedule from old pending selection");
            }
        });
        test("wrong_profile_serial_uid_apk_and_model_remain_refused",()->{
            rejects(()->profile(11,11L,1110382,ProfileNotesTarget.BASE_APK_SHA256));
            rejects(()->profile(10,11L,1010382,ProfileNotesTarget.BASE_APK_SHA256));
            rejects(()->profile(10,10L,10382,ProfileNotesTarget.BASE_APK_SHA256));
            rejects(()->profile(10,10L,1010382,SIGNER));
            BackgroundAutoTargetPreferences.Entry work=BackgroundAutoTargetPreferences.captureProfile(actualProfile());
            rejects(()->work.withModel(ModelProfile.MOBI047_35B));
            rejects(()->work.withModel(ModelProfile.LFM3_VL_2B));
            rejects(()->work.withModel(ModelProfile.QWEN35_4B));
        });
        test("work_words_inside_quoted_body_cannot_choose_work_profile",()->{
            String bodyOwner="在 Moto 笔记里新建并保存一条笔记，正文为“工作资料中的 Moto 笔记只是正文”，从笔记列表重新打开核对正文。";
            check(!NotesOwnerIntent.parse(bodyOwner).requiredManagedProfile10,"quoted data does not act as instance qualifier");
            try(Env e=new Env("body-data",bodyOwner,true)){
                BackgroundAutoTargetResolver.Resolution r=resolve(bodyOwner,e.saved);
                check(r.matches.size()==2,"both saved copies still match generic request");rejects(()->r.choose(null));
            }
        });
        test("unsupported_work_profile_is_explicit_create_but_not_supported",()->{
            String other=OWNER.replace("工作资料里的","工作资料11的");
            check(!NotesOwnerIntent.parse(other).supported&&NotesOwnerIntent.explicitCreateRequest(other),"wrong work profile cannot become a generic editor route");
            try(Env e=new Env("wrong-profile-owner",other,true)){
                check(resolve(other,e.saved).matches.isEmpty(),"unsupported owner does not auto-select either saved instance");
                check(!e.ui.start()&&e.app.tasks.schedules==0,"unsupported owner cannot schedule");
            }
        });
        test("new_work_form_requires_complete_chinese_quoted_workflow",()->{
            for(String bad:Arrays.asList(OWNER.replace('“','"').replace('”','"'),OWNER+"然后分享给别人",OWNER.replace("，从笔记列表重新打开核对正文。","。"),OWNER.replace("工作资料里的","个人空间的"))){
                check(!NotesOwnerIntent.parse(bad).supported,"no unsupported quoting/extra clause/partial workflow admitted");
            }
        });
        boolean passed=true;for(JSONObject row:rows)passed&=row.getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.managed-notes.automatic-host.v1").put("all_pass",passed).put("cases",new JSONArray(rows)).put("case_count",rows.size()).put("assertions",assertions)
            .put("android_runtime",false).put("model_inference",false).put("phone_operations",0).put("business_verified",false).put("profile_component_mode_currently_proven",false);
        Files.write(root.resolve("RESULT.json"),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(report.toString());
        if(!passed)throw new AssertionError("managed Notes host cases failed");
    }
}
