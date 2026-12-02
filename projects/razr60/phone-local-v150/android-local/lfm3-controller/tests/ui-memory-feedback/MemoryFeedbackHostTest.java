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
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Real UI/setting-coordinator methods with explicit Android, asset and memory IO ports. */
public final class MemoryFeedbackHostTest {
    private static final long GIB=1024L*1024*1024,ACTUAL_REJECTED_AVAILABLE=5315063808L;
    private static final String OWNER="新建一条备忘录，正文为：“内存提示主机测试”，保存这条新笔记，然后回到笔记列表，重新打开它并停留在正文完整可见的页面。";
    private static final List<JSONObject> RESULTS=new ArrayList<JSONObject>();
    private static int assertions;
    private static Path root;
    private interface Work{void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{
        int before=assertions;JSONObject row=new JSONObject().put("name",name);RESULTS.add(row);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false).put("error",error.toString());error.printStackTrace();}
        row.put("assertions",assertions-before);
    }
    private static MemoryAvailability memory(long available,boolean low){
        return MemoryAvailability.fromText(12L*GIB,16L*GIB,low,
                "MemTotal: "+(16L*GIB/1024)+" kB\nMemAvailable: "+(available/1024)+" kB\n");
    }
    private static final class Env implements AutoCloseable {
        final File directory;final LocalProbeApplication app;final MainActivity ui;final byte[] original;
        final String preferences;
        Env(String name)throws Exception{
            directory=root.resolve(name).toFile();check(directory.mkdir(),"fresh case directory");android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"fresh model directory");android.system.Os.chmod(model.getPath(),0700);
            original=RuntimeConfigTransaction.selected(ModelProfile.LFM3.id,"npu");
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),original);
            Files.write(new File(model,ModelProfile.LFM3.fileName).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);
            app.getPackageManager().install(BackgroundAutoTargetPreferences.NOTES,10490,"synthetic Notes signer".getBytes(StandardCharsets.UTF_8));
            BackgroundAutoTargetPreferences.Entry notes=BackgroundAutoTargetPreferences.captureNotes(app).withModel(ModelProfile.MOBI047_35B);
            ui=new MainActivity(app,new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(notes)),OWNER);
            preferences=BackgroundAutoTargetPreferences.encode(ui.automaticTargets);
            app.model.failVerification=true;
        }
        void begin(MemoryAvailability sample)throws Exception{
            MemoryFeedbackInput.next=sample;app.model.verificationEntered=new CountDownLatch(1);app.model.verificationRelease=new CountDownLatch(1);
            check(ui.start(),"one explicit visible Start begins original preparation");
            long stop=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(app.model.verificationEntered.getCount()!=0&&System.nanoTime()<stop)android.os.Handler.pump();
            check(app.model.verificationEntered.getCount()==0&&app.modelSettings.isBusy()&&ui.pending(),"original worker reached declared asset/memory boundary");
            check(app.tasks.schedules==0,"no task scheduled before the original settings result");
        }
        void finish()throws Exception{
            app.model.verificationRelease.countDown();long stop=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while((app.modelSettings.isBusy()||android.os.Handler.size()!=0)&&System.nanoTime()<stop)android.os.Handler.pump();
            check(!app.modelSettings.isBusy()&&android.os.Handler.size()==0,"original callbacks complete");
            check(!ui.pending()&&app.tasks.schedules==0&&!app.tasks.running,"failed preparation starts no task");
            check(app.model.configuration().profile==ModelProfile.LFM3&&!app.model.settingsBlocked(),"original configuration is restored");
            check(Arrays.equals(original,Files.readAllBytes(new File(directory,"model/runtime-config.json").toPath())),"exact original config bytes restored");
            check(!RuntimeConfigTransaction.pending(directory),"original transaction cleanup complete");
            check(preferences.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.load(app))),"preferred Mobi entry not silently replaced");
        }
        public void close(){if(app.model.verificationRelease!=null)app.model.verificationRelease.countDown();app.modelSettings.close();app.model.close();}
    }
    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectory(root);
        test("same_rejected_sample_survives_later_memory_change_and_exact_rollback",()->{
            MemoryFeedbackInput.calls=0;
            try(Env e=new Env("same-sample")){
                MemoryAvailability sample=memory(ACTUAL_REJECTED_AVAILABLE,false);
                check(sample.availableBytes==ACTUAL_REJECTED_AVAILABLE&&!sample.admits(5L*GIB),"actual rejected numeric sample remains below the unchanged threshold");
                e.begin(sample);MemoryFeedbackInput.next=memory(12L*GIB,false);e.finish();
                String message=e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu");
                check("可用内存不足。本次可用约 4.95 GiB，所选模型需 5.00 GiB。".equals(message),"exact actual rejection displays conservative two-decimal values");
                check(e.ui.automaticStartFeedback.contains(message)&&e.ui.automaticStartFeedback.contains("管理自动目标与首选模型"),"visible failure includes measured values and an explicit next action");
                check(e.ui.automaticStartDiagnostics.contains(e.app.modelSettings.failure())&&e.ui.automaticStartDiagnostics.contains("首选模型没有形成已核验的实际配置代"),"original raw failure and original generation refusal retained separately");
                check(e.app.modelSettings.failure().contains("已保留或恢复原始配置")&&e.app.modelSettings.failure().contains("declared unavailable model asset port"),"actual original rollback and declared failure remain unmodified");
                List<Path> admissions=new ArrayList<Path>();
                try(java.util.stream.Stream<Path> files=Files.walk(new File(e.directory,"runtime-settings").toPath())){
                    files.filter(p->p.getFileName().toString().startsWith("memory-admission-")&&p.getFileName().toString().endsWith(".json")).forEach(admissions::add);
                }
                check(admissions.size()==1,"one original durable memory-admission record");
                JSONObject admission=new JSONObject(new String(Files.readAllBytes(admissions.get(0)),StandardCharsets.UTF_8));
                check(admission.getLong("available_memory_bytes")==ACTUAL_REJECTED_AVAILABLE&&admission.getLong("minimum_available_memory_bytes")==5L*GIB
                        &&!admission.getBoolean("admitted")&&!admission.getBoolean("inference_executed")&&!admission.getBoolean("grants_admission"),"original durable record retains the exact sample and its refusal without granting inference");
                check(e.app.modelSettings.memoryFailure(ModelProfile.LFM3.id,"npu")==null&&e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"gpu")==null,"another model/backend cannot consume the sample");
                e.ui.onLocalModelSettingsChanged();e.ui.onLocalModelSettingsChanged();
                check(e.app.tasks.schedules==0&&MemoryFeedbackInput.calls==1&&e.app.model.verificationCalls==1,"presentation/callbacks do not reread memory, retry settings or start a task");
            }
        });
        test("invalid_kernel_sample_displays_uncertainty_without_fabricated_numbers",()->{
            try(Env e=new Env("invalid")){
                MemoryAvailability sample=MemoryAvailability.fromText(12L*GIB,16L*GIB,false,"MemTotal: invalid kB\nMemAvailable: invalid kB\n");
                e.begin(sample);e.finish();String message=e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu");
                check("本次未能确认可用内存。".equals(message)&&!e.ui.automaticStartFeedback.contains("GiB"),"invalid measurement does not display invented available bytes");
            }
        });
        test("low_memory_flag_retains_system_reason_even_above_minimum",()->{
            try(Env e=new Env("low-flag")){
                e.begin(memory(8L*GIB,true));e.finish();String message=e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu");
                check("系统处于低内存状态。本次可用约 8.00 GiB，所选模型需 5.00 GiB。".equals(message),"low-memory reason is not mislabeled as a numeric shortage");
            }
        });
        test("nonmemory_failure_retains_original_detailed_user_feedback",()->{
            try(Env e=new Env("asset-failure")){
                e.begin(memory(12L*GIB,false));e.finish();
                check(e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu")==null,"admitted sample is not relabeled as memory failure");
                check(e.ui.automaticStartFeedback.equals("自动任务未开始："+e.ui.automaticStartDiagnostics),"all nonmemory feedback retains the original full failure text");
                check(e.ui.automaticStartFeedback.contains("declared unavailable model asset port")&&e.ui.automaticStartFeedback.contains("已保留或恢复原始配置"),"original failure and rollback outcome visible");
            }
        });
        test("explicit_new_attempt_clears_old_sample_before_any_new_callback",()->{
            try(Env e=new Env("new-attempt")){
                e.begin(memory(ACTUAL_REJECTED_AVAILABLE,false));e.finish();
                check(e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu")!=null,"first failed attempt has its own sample");
                e.begin(memory(12L*GIB,false));
                check(e.app.modelSettings.failure()==null&&e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu")==null&&e.ui.automaticStartDiagnostics==null,"new explicit attempt cannot display stale failure/sample");
                e.finish();check(e.app.modelSettings.memoryFailure(ModelProfile.MOBI047_35B.id,"npu")==null&&!e.ui.automaticStartFeedback.contains("4.95"),"second failure is bound to its newly admitted sample");
                check(e.app.model.verificationCalls==2&&e.app.tasks.schedules==0,"only the two explicit starts attempted settings, no task was scheduled");
            }
        });
        test("numeric_rounding_is_conservative_and_locale_independent",()->{
            Locale old=Locale.getDefault();
            try{Locale.setDefault(Locale.FRANCE);
                check("可用内存不足。本次可用约 4.99 GiB，所选模型需 5.01 GiB。".equals(TaskDisplayText.forMemoryFailure(5L*GIB-1,5L*GIB+1,true,false)),"available rounds down and required rounds up without locale comma");
                check("可用内存不足。本次可用约 0.00 GiB，所选模型需 5.00 GiB。".equals(TaskDisplayText.forMemoryFailure(0,5L*GIB,true,false)),"zero valid available is represented exactly");
                check("本次未能确认可用内存。".equals(TaskDisplayText.forMemoryFailure(-1,5L*GIB,false,false)),"invalid sentinel is never formatted as a negative capacity");
            }finally{Locale.setDefault(old);}
        });
        boolean passed=true;for(JSONObject row:RESULTS)passed&=row.getBoolean("passed");
        JSONObject result=new JSONObject().put("schema","hepta.ui-memory-feedback-cases.v1").put("passed",passed).put("cases",RESULTS.size()).put("assertions",assertions).put("case_results",RESULTS)
                .put("phone_operations",0).put("model_inference",false).put("android_runtime",false).put("layout_rendered",false).put("memory_asset_process_and_schedule_io_are_explicit_ports",true);
        byte[] bytes=(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8);Files.write(root.resolve("RESULT.json"),bytes);System.out.print(new String(bytes,StandardCharsets.UTF_8));
        if(!passed)System.exit(1);
    }
}
