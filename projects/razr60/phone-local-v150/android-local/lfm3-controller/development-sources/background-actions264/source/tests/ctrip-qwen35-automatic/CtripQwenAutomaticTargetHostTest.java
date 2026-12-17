package org.trillionnium.hepta.local;

import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Calls actual production entry/JSON/runtime methods. No Context or phone I/O. */
public final class CtripQwenAutomaticTargetHostTest {
    static int checks;
    interface Work { void run() throws Exception; }
    static void check(boolean value,String why) { checks++; if(!value)throw new AssertionError(why); }
    static void reject(Work body,String why)throws Exception {
        boolean rejected=false;try{body.run();}catch(IllegalArgumentException expected){rejected=true;}
        check(rejected,why);
    }
    static String repeated(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    static ProfileTarget target(String pkg,int user,long serial,char signer){
        return new ProfileTarget(new ProfileIdentity(user,serial,0,"android.os.usertype.profile.MANAGED"),
                user*100000+10367,pkg,pkg+"/TestLauncher",1779,
                Collections.singletonMap("base",repeated('a')),Collections.singleton(repeated(signer)));
    }
    static BackgroundAutoTargetPreferences.Entry ctrip(){
        return BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.CTRIP,10,10,'b'));
    }
    static String saved(BackgroundAutoTargetPreferences.Entry item)throws Exception{
        return BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(item)));
    }
    static List<String> existingGolden()throws Exception{
        List<String> old=new ArrayList<String>();
        BackgroundAutoTargetPreferences.Entry source=ctrip();
        for(ModelProfile profile:Arrays.asList(ModelProfile.GUI_OWL_4B,ModelProfile.LFM3,ModelProfile.LFM3_VL_2B,ModelProfile.GEMMA4_E2B_VL,ModelProfile.MOBI047_35B)){
            BackgroundAutoTargetPreferences.Entry item=source.withModel(profile);
            String raw=saved(item);check(raw.equals(BackgroundAutoTargetPreferences.encode(BackgroundAutoTargetPreferences.decode(raw))),"existing serialized preference round trip");
            old.add(raw);old.add(item.modelLabel());
        }
        old.add(saved(source.withModel(ModelProfile.LFM3).withCompute("gpu")));
        BackgroundAutoTargetPreferences.Entry xiaomi=BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.XIAOMI,10,10,'b'));
        for(ModelProfile profile:Arrays.asList(ModelProfile.QWEN35_4B,ModelProfile.QWEN35_4B_FRAQTL_V2,ModelProfile.LFM25_8B_A1B))
            old.add(saved(xiaomi.withModel(profile)));
        for(ModelProfile denied:Arrays.asList(ModelProfile.QWEN35_4B_FRAQTL_V2,ModelProfile.LFM25_8B_A1B,ModelProfile.QWEN35_9B,ModelProfile.SPARK,ModelProfile.GEMMA4_E4B))
            reject(()->source.withModel(denied),"Ctrip must not admit other text profile "+denied.id);
        reject(()->source.withModel(ModelProfile.LFM3_VL_2B).withCompute("gpu"),"existing visual GPU refusal unchanged");
        return old;
    }
    static void newContract()throws Exception{
        BackgroundAutoTargetPreferences.Entry original=ctrip();String originalBytes=saved(original);
        BackgroundAutoTargetPreferences.Entry item=original.withModel(ModelProfile.QWEN35_4B);
        check(item.choice==original.choice,"new model choice preserves exact selected application installation");
        check(item.instanceKey.equals(original.instanceKey),"model alternative is same target instance");
        check(!item.identitySha256.equals(original.identitySha256),"model alternative has distinct explicit preference identity");
        check(originalBytes.equals(saved(original)),"enumerating candidate does not rewrite saved selection");
        check("npu".equals(item.compute)&&ModelProfile.QWEN35_4B.id.equals(item.modelProfile),"exact Qwen3.5 4B NPU");
        check(item.independentProfile()&&!item.independentPersonal(),"same independent profile display contract");
        check(item.modelLabel().contains("Qwen3.5 4B")&&item.modelLabel().contains("NPU"),"visible model label identifies NPU");
        LocalRuntimeConfig runtime=new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4);
        check(item.matches(runtime)&&"HTP0".equals(runtime.expectedDevice()),"actual required runtime accepted");
        check(!item.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"gpu",8192,4)),"GPU runtime cannot satisfy saved NPU preference");
        check(!item.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",4096,4)),"4096 context cannot satisfy automatic target");
        check(!item.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,2)),"different thread config rejected");
        check(!item.matches(new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4)),"other model cannot satisfy choice");
        Map<String,Object> fields=new LinkedHashMap<String,Object>();
        fields.put("schema","hepta.local-runtime.v2");fields.put("model_profile",ModelProfile.QWEN35_4B.id);
        fields.put("compute","npu");fields.put("context_tokens",8192);fields.put("threads",4);
        check(item.matches(LocalRuntimeConfig.fromFields(fields)),"actual persisted v2 runtime schema accepted");
        reject(()->item.withCompute("gpu"),"Ctrip Qwen GPU not added");
        reject(()->item.withCompute("cpu"),"Ctrip Qwen CPU not added");
        reject(()->item.withModel(ModelProfile.QWEN35_4B_FRAQTL_V2),"fraQtl is separate pinned model and remains denied");
        reject(()->item.withModel(ModelProfile.LFM25_8B_A1B),"8B is not admitted incidentally");
        String raw=saved(item);
        BackgroundAutoTargetPreferences.Snapshot decoded=BackgroundAutoTargetPreferences.decode(raw);
        check(raw.equals(BackgroundAutoTargetPreferences.encode(decoded)),"explicit new preference round trip");
        check(decoded.entry(item.instanceKey).matches(runtime),"decoded choice uses same runtime check");
        check(BackgroundAutoTargetPreferences.decode(originalBytes).entry(item.instanceKey).modelProfile.equals(ModelProfile.GUI_OWL_4B.id),"old saved default remains original model");
        reject(()->new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(original,item)),"one application cannot retain two simultaneously selected alternatives");
        String changed=raw.replace("\"compute\":\"npu\"","\"compute\":\"gpu\"");
        check(!changed.equals(raw),"negative serialized fixture changed exact field");
        reject(()->BackgroundAutoTargetPreferences.decode(changed),"serialized GPU alteration refused");
        JSONObject extra=new JSONObject(raw);extra.put("automatic_resume",true);
        reject(()->BackgroundAutoTargetPreferences.decode(extra.toString()),"new choice does not authorize implicit resume field");
        BackgroundAutoTargetPreferences.Entry otherUser=BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.CTRIP,11,11,'b')).withModel(ModelProfile.QWEN35_4B);
        check(!otherUser.instanceKey.equals(item.instanceKey)&&!otherUser.identitySha256.equals(item.identitySha256),"target profile identity remains distinct");
        BackgroundAutoTargetPreferences.Entry signerChanged=BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.CTRIP,10,10,'c')).withModel(ModelProfile.QWEN35_4B);
        check(!signerChanged.identitySha256.equals(item.identitySha256),"installation signer remains in preference identity");
    }
    public static void main(String[]args)throws Exception{
        boolean proposed=args.length==1&&"proposed".equals(args[0]);
        List<String> old=existingGolden();
        if(proposed)newContract();else reject(()->ctrip().withModel(ModelProfile.QWEN35_4B),"145 baseline demonstrates exact missing combination");
        JSONObject out=new JSONObject().put("passed",true).put("checks",checks).put("proposed",proposed)
                .put("existing_preferences",old).put("phone_operations",0).put("SharedPreferences_writes",0)
                .put("actual_production_methods",true).put("Android_UI_executed",false);
        System.out.println(out.toString());
    }
}
