package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.trillionnium.hepta.background.ProfileTarget;

/** Pure full-OWNER matching inside a visibly saved target set. No model, screen
 * text, package discovery, lifecycle mutation or Android authority enters here. */
final class BackgroundAutoTargetResolver {
    static final String SCHEMA="hepta.background-auto-target-resolution.v1";
    static final class Resolution {
        final String owner,ownerSha256;
        final BackgroundAutoTargetPreferences.Snapshot snapshot;
        final List<BackgroundAutoTargetPreferences.Entry> matches;
        private final Map<String,NativeAppGoal> goals;
        private final String nonNativeRecognition;
        private Resolution(String owner,BackgroundAutoTargetPreferences.Snapshot snapshot,
                List<BackgroundAutoTargetPreferences.Entry> matches,Map<String,NativeAppGoal> goals,String nonNativeRecognition){
            this.owner=owner;ownerSha256=BackgroundAutoTargetPreferences.hash(owner);this.snapshot=snapshot;
            this.matches=Collections.unmodifiableList(new ArrayList<BackgroundAutoTargetPreferences.Entry>(matches));
            this.goals=Collections.unmodifiableMap(new LinkedHashMap<String,NativeAppGoal>(goals));this.nonNativeRecognition=nonNativeRecognition;
        }
        boolean same(String text,BackgroundAutoTargetPreferences.Snapshot current){
            return current!=null&&current.automatic&&owner.equals(text)&&snapshot.sha256.equals(current.sha256);
        }
        boolean deviceDateCurrent(NativeAppGoal.DeviceDateBasis actual){
            for(NativeAppGoal goal:goals.values())if(!goal.deviceDateCurrent(actual))return false;
            return true;
        }
        void requireDeviceDateCurrent(NativeAppGoal.DeviceDateBasis actual){
            for(NativeAppGoal goal:goals.values())goal.requireDeviceDateCurrent(actual);
        }
        String normalizedGoalPreview(BackgroundAutoTargetPreferences.Entry entry){
            NativeAppGoal goal=goals.get(entry.instanceKey);
            return goal==null?"":goal.normalizedQuerySummary();
        }
        BackgroundAutoTargetPreferences.Entry choose(String explicitInstanceKey){
            if(matches.isEmpty())throw new IllegalArgumentException("任务未完整匹配已保存的目标；请补全任务或选择手动模式");
            if(explicitInstanceKey==null){
                if(matches.size()!=1)throw new IllegalArgumentException("多个已保存实例符合任务，请明确选择本次实例");
                return matches.get(0);
            }
            for(BackgroundAutoTargetPreferences.Entry item:matches)if(item.instanceKey.equals(explicitInstanceKey))return item;
            throw new IllegalArgumentException("本次目标选择已失效，请重新选择");
        }
        StartSelection confirm(BackgroundAutoTargetPreferences.Entry selected,String nonce,String runtimeId,String configSha){
            BackgroundAutoTargetPreferences.need(selected!=null&&matches.contains(selected),"自动目标不属于同一真实匹配结果");
            NativeAppGoal goal=goals.get(selected.instanceKey);
            String recognition=goal==null?nonNativeRecognition:goal.recognition;
            BackgroundAutoTargetPreferences.need(recognition!=null&&!recognition.isEmpty(),"自动目标来源缺失");
            return new StartSelection(this,selected,goal,recognition,nonce,runtimeId,configSha);
        }
    }
    /** Immutable provenance of a UI-confirmed singleton. It is not a dispatch permit. */
    static final class StartSelection {
        final String owner,ownerSha256,nonce,runtimeId,configurationSha256,sha256,recognition;
        final BackgroundAutoTargetPreferences.Snapshot snapshot;
        final BackgroundAutoTargetPreferences.Entry entry;
        final NativeAppGoal nativeGoal;
        private StartSelection(Resolution resolution,BackgroundAutoTargetPreferences.Entry entry,NativeAppGoal goal,
                String recognition,String nonce,String runtimeId,String configSha){
            BackgroundAutoTargetPreferences.need(nonce!=null&&nonce.matches("[0-9a-f]{32}")
                    &&runtimeId!=null&&runtimeId.matches("[0-9a-f]{32}")&&configSha!=null&&configSha.matches("[0-9a-f]{64}"),
                    "自动目标开始标识或真实模型代缺失");
            this.owner=resolution.owner;this.ownerSha256=resolution.ownerSha256;this.snapshot=resolution.snapshot;
            this.entry=entry;nativeGoal=goal;this.recognition=recognition;this.nonce=nonce;this.runtimeId=runtimeId;configurationSha256=configSha;
            if(goal!=null)goal.requireBinding(owner,entry.packageName());
            StringBuilder binding=new StringBuilder();
            for(String value:new String[]{SCHEMA,ownerSha256,snapshot.sha256,entry.instanceKey,entry.identitySha256,
                    entry.displayMode,entry.modelProfile,entry.compute,nonce,runtimeId,configSha,recognition})BackgroundAutoTargetPreferences.field(binding,value);
            if(goal!=null&&goal.deviceDateBasis!=null)BackgroundAutoTargetPreferences.field(binding,goal.contractSha256);
            sha256=BackgroundAutoTargetPreferences.hash(binding.toString());
        }
        void requireOwner(String actual){BackgroundAutoTargetPreferences.need(owner.equals(actual)&&ownerSha256.equals(BackgroundAutoTargetPreferences.hash(actual)),"自动目标与原始任务不一致");}
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);
            out.put("selection_mode","owner_enabled_automatic_saved_targets");out.put("resolution_sha256",sha256);
            out.put("owner_sha256",ownerSha256);out.put("saved_target_list_sha256",snapshot.sha256);
            out.put("selected_instance",entry.instanceKey);out.put("selected_identity_sha256",entry.identitySha256);
            out.put("display_mode",entry.displayMode);out.put("preferred_model_profile",entry.modelProfile);out.put("preferred_compute",entry.compute);
            out.put("start_nonce",nonce);out.put("actual_runtime_generation_id",runtimeId);out.put("actual_runtime_configuration_sha256",configurationSha256);
            out.put("recognition",recognition);out.put("manual_initial_preference_changed",false);
            if(nativeGoal!=null&&nativeGoal.deviceDateBasis!=null)out.put("date_normalization",nativeGoal.evidence().get("date_normalization"));
            out.put("model_or_screen_selected_target",false);out.put("grants_dispatch_authority",false);return Collections.unmodifiableMap(out);
        }
    }
    static Resolution resolve(String owner,BackgroundAutoTargetPreferences.Snapshot snapshot,TaskAuthorization original){
        return resolve(owner,snapshot,original,null);
    }
    static Resolution resolve(String owner,BackgroundAutoTargetPreferences.Snapshot snapshot,TaskAuthorization original,
                              NativeAppGoal.DeviceDateBasis deviceDate){
        BackgroundAutoTargetPreferences.need(snapshot!=null&&snapshot.automatic&&original!=null,"自动目标模式或原始授权缺失");
        original.requireOwner(owner);
        // Preserve complete Notes/native goals before considering a generic
        // explicit App clause. App names inside note bodies remain data.
        TaskCompletionGate.Contract contract=TaskCompletionGate.Contract.parse(owner,original);
        boolean note=TaskCompletionGate.NOTES.equals(contract.kind);
        boolean managedNote=note&&NotesOwnerIntent.parse(owner).requiredManagedProfile10;
        List<BackgroundAutoTargetPreferences.Entry> matches=new ArrayList<BackgroundAutoTargetPreferences.Entry>();
        Map<String,NativeAppGoal> goals=new LinkedHashMap<String,NativeAppGoal>();
        for(BackgroundAutoTargetPreferences.Entry item:snapshot.targets){
            if(BackgroundAutoTargetPreferences.NOTES.equals(item.packageName())){
                ProfileTarget profile=item.choice.profileTarget;
                if(note&&(!managedNote||(profile!=null&&profile.profile.userId==10
                        &&profile.profile.serial==10L&&profile.profile.parentUserId==0)))matches.add(item);
            }else if(ProfileTarget.CTRIP.equals(item.packageName())||ProfileTarget.XIAOMI.equals(item.packageName())){
                NativeAppGoal goal=NativeAppGoal.parse(owner,item.packageName(),deviceDate);
                if(goal!=null){matches.add(item);goals.put(item.instanceKey,goal);}
            }
        }
        String recognition=note?contract.recognition:null;
        if(matches.isEmpty()&&TaskCompletionGate.UNKNOWN.equals(contract.kind)
                &&!NativeAppGoal.hasDedicatedOwnerSyntax(owner)
                &&!NotesOwnerIntent.explicitCreateRequest(owner)){
            List<BackgroundAutoTargetPreferences.Entry> named=explicitlyNamedTargets(owner,snapshot);
            BackgroundAutoTargetPreferences.need(named.size()<=1,"多个已保存实例符合明确应用名称，请使用手动模式选择实例");
            if(named.size()==1){
                BackgroundAutoTargetPreferences.Entry selected=named.get(0);
                BackgroundAutoTargetPreferences.need(selected.choice.profileTarget==null
                        ||!ProfileTarget.NOTES.equals(selected.packageName()),
                        "工作资料 Moto笔记仍只支持已验证的笔记流程");
                BackgroundAutoTargetPreferences.need(ModelProfile.LFM3.id.equals(selected.modelProfile)
                        ||ModelProfile.MOBI047_35B.id.equals(selected.modelProfile)
                        ||personalNotesQwenReadOnly(selected,original),
                        "通用应用任务需要 LFM3 文本或 Mobi 首选模型；个人备忘录的 Qwen3.5 4B NPU 仅支持只读工具范围");
                matches.add(selected);recognition=EXPLICIT_SAVED_APPLICATION;
            }
        }
        return new Resolution(owner,snapshot,matches,goals,recognition);
    }
    /** Model admission only: preserve the exact saved personal instance and the
     * original OWNER tool ceiling. This grants no observation or completion. */
    private static boolean personalNotesQwenReadOnly(
            BackgroundAutoTargetPreferences.Entry selected,TaskAuthorization original){
        return selected.choice.profileTarget==null&&selected.independentPersonal()
                &&BackgroundAutoTargetPreferences.NOTES.equals(selected.packageName())
                &&ModelProfile.QWEN35_4B.id.equals(selected.modelProfile)&&"npu".equals(selected.compute)
                &&original.allowedTools.contains("done")
                &&java.util.Arrays.asList("open","find_app","wait","done").containsAll(original.allowedTools);
    }
    private static final String EXPLICIT_SAVED_APPLICATION =
            "explicit_saved_application_unknown_goal.v1";

    /** Names are from the compiled installed-target vocabulary or its exact
     * package. UI decorations, observations and model output are not selectors.
     * Once a package is named, count all its saved instances before model checks:
     * a different label or an unsupported model cannot silently disambiguate it. */
    private static List<BackgroundAutoTargetPreferences.Entry> explicitlyNamedTargets(
            String owner,BackgroundAutoTargetPreferences.Snapshot snapshot){
        java.util.Set<String> packages=new java.util.TreeSet<String>();
        for(BackgroundAutoTargetPreferences.Entry item:snapshot.targets){
            ProfileTarget profile=item.choice.profileTarget;
            String name=profile==null?"备忘录":profile.appLabel();
            if(explicitlyNamesApplication(owner,name)
                    ||explicitlyNamesApplication(owner,item.packageName()))packages.add(item.packageName());
        }
        List<BackgroundAutoTargetPreferences.Entry> named=new ArrayList<BackgroundAutoTargetPreferences.Entry>();
        for(BackgroundAutoTargetPreferences.Entry item:snapshot.targets)
            if(packages.contains(item.packageName()))named.add(item);
        return named;
    }

    /** A bounded leading App clause only. The original OWNER is never rewritten,
     * and the remaining task receives no semantic/completion verification here. */
    private static boolean explicitlyNamesApplication(String owner,String verifiedName){
        String name=java.util.regex.Pattern.quote(verifiedName);
        String prefix="(?:请)?(?:帮我)?";
        String suffix="(?:APP|App|app|应用)?";
        if(java.util.regex.Pattern.compile("^"+prefix+"打开"+name+suffix+"[。.]?$")
                .matcher(owner).matches())return true;
        java.util.regex.Matcher inside=java.util.regex.Pattern.compile("^"+prefix+"(?:在|用|使用)"
                +name+suffix+"(?:里|中|上)[ ，,：:]*([\\s\\S]+)$").matcher(owner);
        java.util.regex.Matcher opened=java.util.regex.Pattern.compile("^"+prefix+"打开"+name+suffix
                +"(?:[，,；;。][ ]*|后[，, ]*)(?:然后|再|并)?([\\s\\S]+)$").matcher(owner);
        String task=inside.matches()?inside.group(1):opened.matches()?opened.group(1):null;
        if(task==null)return false;
        for(int i=0;i<task.length();i++)if(Character.isLetterOrDigit(task.charAt(i)))return true;
        return false;
    }

    private BackgroundAutoTargetResolver(){}
}
