package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ProfileNotesTarget;

/** Pure profile/configuration boundaries. Synthetic installation values are not device facts. */
public final class QwenFraqtlProfileHost {
    private static final ModelProfile NEW=ModelProfile.QWEN35_4B_FRAQTL_V2;
    private static final String ID="qwen3.5-4b-fraqtl-q4_0-v2";
    private static final String HASH="b1f0dd85921d06f8e2a908ba6d1d65e1644ba3e06701812fb2bc3279e5fcaa67";
    private static final String SIGN=repeat('a',64);
    private static final JSONArray CASES=new JSONArray();
    private static int assertions;
    private interface Task {void run() throws Exception;}
    private static String repeat(char c,int n){char[] out=new char[n];Arrays.fill(out,c);return new String(out);}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void expect(Class<? extends Throwable> type,Task task)throws Exception{
        try{task.run();}catch(Throwable failure){
            if(failure instanceof InvocationTargetException)failure=((InvocationTargetException)failure).getCause();
            check(type.isInstance(failure),"wrong refusal type: "+failure);return;
        }
        throw new AssertionError("expected refusal "+type.getName());
    }
    private static void test(String name,Task task)throws Exception{
        int before=assertions;JSONObject row=new JSONObject().put("name",name);
        try{task.run();row.put("passed",true);}catch(Throwable failure){
            row.put("passed",false).put("error",failure.toString());failure.printStackTrace(System.err);
        }
        row.put("assertions",assertions-before);CASES.put(row);
    }
    private static Map<String,Object> fields(String id,String compute,int context,int threads){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema","hepta.local-runtime.v2");value.put("model_profile",id);value.put("compute",compute);
        value.put("context_tokens",context);value.put("threads",threads);return value;
    }
    private static BackgroundUiPreferences.Selection personal(String pkg,int uid){
        Map<String,BackgroundUiPreferences.Installed> values=new TreeMap<String,BackgroundUiPreferences.Installed>();
        values.put(pkg,new BackgroundUiPreferences.Installed(uid,Collections.singleton(SIGN)));
        return new BackgroundUiPreferences.Selection(pkg,values);
    }
    private static ProfileTarget target(String pkg,int uid){
        String apk=ProfileTarget.NOTES.equals(pkg)?ProfileNotesTarget.BASE_APK_SHA256:repeat('b',64);
        String component=pkg+"/"+(ProfileTarget.NOTES.equals(pkg)?ProfileNotesTarget.CLASS:"SyntheticMainActivity");
        return new ProfileTarget(new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED),uid,pkg,component,
                20261010L,Collections.singletonMap("base",apk),Collections.singleton(SIGN));
    }
    private static BackgroundAutoTargetPreferences.Entry entry(BackgroundUiPreferences.Selection selection,
            String display,String model,String compute)throws Exception{
        Constructor<BackgroundAutoTargetPreferences.Entry> constructor=BackgroundAutoTargetPreferences.Entry.class
                .getDeclaredConstructor(BackgroundUiPreferences.Selection.class,String.class,String.class,String.class);
        constructor.setAccessible(true);return constructor.newInstance(selection,display,model,compute);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("RESULT.json JAVA-PROFILES.json required");
        final BackgroundUiPreferences.Selection notes=personal(ProfileTarget.NOTES,10339);
        final BackgroundUiPreferences.Selection xiaomi=BackgroundUiPreferences.captureProfile(target(ProfileTarget.XIAOMI,1010339));
        test("separate_exact_artifact",()->{
            check(ModelProfile.named(ID)==NEW,"closed lookup");check(NEW.bytes==2583180384L,"byte count");
            check(NEW.sha256.equals(HASH),"full digest");check(NEW.fileName.equals("Qwen3.5-4B-fraQtl-Q4_0-v2.gguf"),"filename");
            check(NEW.repository.equals("fraQtl/Qwen3.5-4B-NPU-GGUF"),"repository");
            check(NEW.revision.equals("3e781c120242a21ad43edc86427c58bc0530fd90"),"revision");
            check(NEW.architecture.equals("qwen35")&&NEW.exactTokenizationRequired,"exact tokenizer and architecture");
            check(NEW.minimumAvailableBytes==(5L<<30),"engineering floor retained");
        });
        test("original_qwen_identity_unchanged",()->{
            ModelProfile old=ModelProfile.QWEN35_4B;check(old!=NEW,"distinct objects");
            check(old.bytes==2583221408L&&old.fileName.equals("Qwen3.5-4B-Q4_0.gguf"),"original file");
            check(old.sha256.equals("298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb"),"original SHA");
            check(ModelProfile.named(old.id)==old,"original lookup");
        });
        test("lfm3_default_unchanged",()->{
            LocalRuntimeConfig config=LocalRuntimeConfig.defaults();check(config.profile==ModelProfile.LFM3,"default model");
            check(config.compute.equals("npu")&&config.contextTokens==8192&&config.threads==4,"default settings");
            check(LocalRuntimeConfig.MODEL_BYTES==1049615680L,"legacy default artifact");
        });
        test("explicit_text_config_round_trip",()->{
            JSONObject encoded=new JSONObject(new String(RuntimeConfigTransaction.selected(ID,"npu"),StandardCharsets.UTF_8));
            check(encoded.length()==5&&encoded.getString("schema").equals("hepta.local-runtime.v2"),"closed schema");
            Map<String,Object> parsed=new LinkedHashMap<String,Object>();for(String key:encoded.keySet())parsed.put(key,encoded.get(key));
            LocalRuntimeConfig config=LocalRuntimeConfig.fromFields(parsed);
            check(config.profile==NEW&&config.contextTokens==8192&&config.threads==4,"actual parsed selection");
            check(config.expectedDevice().equals("HTP0"),"explicit requested backend");
            RuntimeConfigTransaction.requireText(config);
        });
        test("context_4096_8192_only",()->{
            check(LocalRuntimeConfig.fromFields(fields(ID,"npu",4096,4)).profile==NEW,"4096");
            check(LocalRuntimeConfig.fromFields(fields(ID,"npu",8192,4)).profile==NEW,"8192");
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(fields(ID,"npu",262144,4)));
        });
        test("explicit_gpu_keeps_original_configuration_contract",()->{
            LocalRuntimeConfig config=LocalRuntimeConfig.fromFields(fields(ID,"gpu",4096,4));
            check(config.expectedDevice().equals("GPUOpenCL"),"explicit backend, not fallback");RuntimeConfigTransaction.requireText(config);
        });
        test("automatic_and_cpu_compute_rejected",()->{
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(fields(ID,"auto",8192,4)));
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(fields(ID,"cpu",8192,4)));
        });
        test("resolved_device_warning_zero_layers_rejected",()->{
            LocalRuntimeConfig config=new LocalRuntimeConfig(NEW,"npu",8192,4);
            check(config.matchesResolvedDevice("HTP0",false,-1),"existing positive resolver contract");
            check(!config.matchesResolvedDevice("GPUOpenCL",false,-1),"backend change rejected");
            check(!config.matchesResolvedDevice("HTP0",true,-1),"coercion warning rejected");
            check(!config.matchesResolvedDevice("HTP0",false,0),"no accelerator layers rejected");
        });
        test("text_does_not_admit_visual_or_calendar_tools",()->{
            check(!NEW.visual()&&!NEW.mobi047(),"not another runtime");
            check(!new LocalRuntimeConfig(NEW,"npu",8192,4).nativeCalendarToolsConfiguration(),"no native visual route");
            expect(IllegalArgumentException.class,()->NEW.visualDirectory());
            expect(java.io.IOException.class,()->RuntimeConfigTransaction.selectedVisualTools(ID,"npu"));
            expect(IllegalArgumentException.class,()->new LocalRuntimeConfig(NEW,"npu",8192,4,true));
        });
        test("v3_or_extra_runtime_fields_rejected",()->{
            Map<String,Object> value=fields(ID,"npu",8192,4);value.put("schema","hepta.local-runtime.v3");value.put("visual_mode","tools");
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(value));
            Map<String,Object> extra=fields(ID,"npu",8192,4);extra.put("model_path","/arbitrary.gguf");
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(extra));
        });
        test("runtime_types_threads_and_unknown_profile_rejected",()->{
            Map<String,Object> value=fields(ID,"npu",8192,4);value.put("context_tokens",Long.valueOf(8192));
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(value));
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(fields(ID,"npu",8192,0)));
            expect(IllegalArgumentException.class,()->LocalRuntimeConfig.fromFields(fields(ID,"npu",8192,9)));
            expect(IllegalArgumentException.class,()->ModelProfile.named(NEW.fileName));
            expect(IllegalArgumentException.class,()->ModelProfile.named(ID+"-unknown"));
        });
        test("saf_separate_exact_destination_no_projector",()->{
            LocalModelImportAsset value=LocalModelImportAsset.named(ID+"/model");
            check(!value.bundle&&value.pin.directory.equals("model"),"single private text file");
            check(value.pin.filename.equals(NEW.fileName)&&value.pin.bytes==NEW.bytes&&value.pin.sha256.equals(HASH),"actual import pin");
            check(LocalModelImportAsset.named(ModelProfile.QWEN35_4B.id+"/model").pin.filename.equals(ModelProfile.QWEN35_4B.fileName),"old destination unchanged");
            check(LocalModelImportFile.recoveryPin(ID+"/model").sha256.equals(HASH),"same recovery pin");
            expect(IllegalArgumentException.class,()->LocalModelImportAsset.named(ID+"/projector"));
            expect(IllegalArgumentException.class,()->LocalModelImportAsset.named(NEW.fileName));
        });
        test("personal_notes_existing_scope_new_model",()->{
            BackgroundAutoTargetPreferences.Entry old=entry(notes,BackgroundAutoTargetPreferences.PERSONAL,ModelProfile.LFM3.id,"npu");
            BackgroundAutoTargetPreferences.Entry value=old.withModel(NEW);
            check(value.instanceKey.equals(old.instanceKey)&&value.choice==old.choice,"same chosen installation");
            check(!value.identitySha256.equals(old.identitySha256)&&value.modelProfile.equals(ID),"model bound into preference");
            check(value.modelLabel().contains("fraQtl v2"),"distinct visible name");
        });
        test("managed_xiaomi_existing_scope_new_model",()->{
            BackgroundAutoTargetPreferences.Entry old=entry(xiaomi,BackgroundAutoTargetPreferences.PROFILE,ModelProfile.QWEN35_4B.id,"npu");
            BackgroundAutoTargetPreferences.Entry value=old.withModel(NEW);
            check(value.instanceKey.equals(old.instanceKey)&&value.choice.profileTarget.same(old.choice.profileTarget),"same target wire");
            check(!value.identitySha256.equals(old.identitySha256),"new profile cannot reuse old preference digest");
        });
        test("managed_ctrip_no_new_text_scope",()->{
            BackgroundUiPreferences.Selection selected=BackgroundUiPreferences.captureProfile(target(ProfileTarget.CTRIP,1010339));
            expect(IllegalArgumentException.class,()->entry(selected,BackgroundAutoTargetPreferences.PROFILE,ID,"npu"));
        });
        test("managed_notes_lfm3_only_unchanged",()->{
            BackgroundUiPreferences.Selection selected=BackgroundUiPreferences.captureProfile(target(ProfileTarget.NOTES,1010339));
            check(entry(selected,BackgroundAutoTargetPreferences.PROFILE,ModelProfile.LFM3.id,"npu").modelProfile.equals(ModelProfile.LFM3.id),"old positive");
            expect(IllegalArgumentException.class,()->entry(selected,BackgroundAutoTargetPreferences.PROFILE,ID,"npu"));
        });
        test("personal_xiaomi_and_gpu_preference_still_rejected",()->{
            expect(IllegalArgumentException.class,()->entry(personal(ProfileTarget.XIAOMI,10339),BackgroundAutoTargetPreferences.PERSONAL,ID,"npu"));
            expect(IllegalArgumentException.class,()->entry(notes,BackgroundAutoTargetPreferences.PERSONAL,ID,"gpu"));
        });
        test("preference_requires_same_runtime_and_8192_context",()->{
            BackgroundAutoTargetPreferences.Entry value=entry(notes,BackgroundAutoTargetPreferences.PERSONAL,ID,"npu");
            check(value.matches(new LocalRuntimeConfig(NEW,"npu",8192,4)),"same current selection");
            check(!value.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4)),"old model mismatch");
            check(!value.matches(new LocalRuntimeConfig(NEW,"npu",4096,4)),"saved context mismatch");
            check(!value.matches(new LocalRuntimeConfig(NEW,"gpu",8192,4)),"saved compute mismatch");
        });
        test("saved_preference_real_json_roundtrip_and_identity_tamper",()->{
            BackgroundAutoTargetPreferences.Entry value=entry(xiaomi,BackgroundAutoTargetPreferences.PROFILE,ID,"npu");
            BackgroundAutoTargetPreferences.Snapshot before=new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(value));
            String raw=BackgroundAutoTargetPreferences.encode(before);
            BackgroundAutoTargetPreferences.Snapshot after=BackgroundAutoTargetPreferences.decode(raw);
            check(after.sha256.equals(before.sha256)&&after.targets.get(0).identitySha256.equals(value.identitySha256),"full real JSON roundtrip");
            JSONObject changed=new JSONObject(raw);changed.getJSONArray("targets").getJSONObject(0).put("model_profile",ModelProfile.QWEN35_4B.id);
            expect(IllegalArgumentException.class,()->BackgroundAutoTargetPreferences.decode(changed.toString()));
        });
        test("same_instance_changed_uid_changes_preference_identity",()->{
            BackgroundAutoTargetPreferences.Entry first=entry(notes,BackgroundAutoTargetPreferences.PERSONAL,ID,"npu");
            BackgroundAutoTargetPreferences.Entry second=entry(personal(ProfileTarget.NOTES,10340),BackgroundAutoTargetPreferences.PERSONAL,ID,"npu");
            check(first.instanceKey.equals(second.instanceKey)&&!first.identitySha256.equals(second.identitySha256),"actual UID remains bound");
        });
        JSONObject profiles=new JSONObject();for(Field field:ModelProfile.class.getFields()){
            if(field.getType()!=ModelProfile.class||!Modifier.isStatic(field.getModifiers()))continue;
            ModelProfile value=(ModelProfile)field.get(null);check(!profiles.has(value.id),"duplicate model ID");
            profiles.put(value.id,new JSONObject().put("file",value.fileName).put("bytes",value.bytes).put("sha256",value.sha256)
                    .put("architecture",value.architecture).put("exact",value.exactTokenizationRequired)
                    .put("visual",value.visual()).put("mobi047",value.mobi047()));
        }
        boolean passed=true;for(int i=0;i<CASES.length();i++)passed &= CASES.getJSONObject(i).getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.qwen35-fraqtl-v2.pure-host-cases.v1")
                .put("all_pass",passed).put("case_count",CASES.length()).put("assertions",assertions).put("cases",CASES)
                .put("synthetic_installation_fixture",true).put("real_production_classes",true)
                .put("model_loaded",false).put("accelerator_executed",false).put("phone_operations",0)
                .put("actual_saf_import_verified",false).put("action_authority_added",false);
        Files.write(Paths.get(args[0]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        Files.write(Paths.get(args[1]),(profiles.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("all_pass",passed).put("cases",CASES.length()).put("assertions",assertions));
        if(!passed)throw new AssertionError("one or more pure profile cases failed");
    }
}
