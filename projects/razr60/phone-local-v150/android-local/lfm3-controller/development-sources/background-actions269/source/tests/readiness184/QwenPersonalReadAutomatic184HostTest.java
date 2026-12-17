package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.json.JSONObject;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Exercises real saved preferences and the production resolver -> selection ->
 * authorization -> completion eligibility path. No model, UI or Android service. */
public final class QwenPersonalReadAutomatic184HostTest {
    private static final String FIXTURE_SHA="c82c795494eddc23d9e37440085422dd2d95061f5ed49e0eb9a2f307e031378c";
    private static final String TASK="18400000000000000000000000000001";
    private static final String NONCE="18400000000000000000000000000002";
    private static final String RUNTIME="18400000000000000000000000000003";
    private static final String CONFIG="1840000000000000000000000000000000000000000000000000000000000004";
    private static final String TOOLS="只允许打开应用、查找本机应用、等待、结束任务。";
    private static final String READ="在备忘录里读取当前页面一段已经显示的文字。"+TOOLS;
    private static final String MODEL_REJECTION="通用应用任务需要";
    private static int cases,assertions;
    private static final List<String> names=new ArrayList<String>();
    private interface Checked { void run()throws Exception; }

    public static void main(String[] args)throws Exception {
        if(args.length!=2||!("baseline183".equals(args[1])||"candidate184".equals(args[1])))
            throw new IllegalArgumentException("exact saved-preferences fixture and baseline183|candidate184 required");
        final Path fixture=Paths.get(args[0]);
        final BackgroundAutoTargetPreferences.Snapshot actual=readFixture(fixture);
        final BackgroundAutoTargetPreferences.Entry notes=find(actual,BackgroundAutoTargetPreferences.NOTES);
        final BackgroundAutoTargetPreferences.Entry ctrip=find(actual,ProfileTarget.CTRIP);
        final BackgroundAutoTargetPreferences.Entry xiaomi=find(actual,ProfileTarget.XIAOMI);
        final String[] reads={READ,
            "请在备忘录中读取页面显示的标题。只允许打开应用、等待、结束任务。",
            "请帮我打开备忘录，然后读取当前页面显示的一段文字。只允许打开应用、等待、结束任务。",
            "在com.motorola.stylus里读取屏幕文字。"+TOOLS};
        if("baseline183".equals(args[1])){
            for(int i=0;i<reads.length;i++){
                final String owner=reads[i];
                run("original183_rejects_actual_qwen_read_"+i,()->rejectArgument(MODEL_REJECTION,
                    ()->resolve(owner,actual)));
            }
        }else{
            run("actual_three_saved_targets_and_identity",()->{
                ok(actual.automatic&&actual.targets.size()==3,"actual automatic three-target fixture");
                ok(notes.choice.profileTarget==null&&notes.independentPersonal(),"personal independent entry");
                ok(notes.choice.packages.get(notes.packageName()).uid==10382,"actual saved Notes UID");
                ok(notes.choice.packages.get(notes.packageName()).signers.contains(
                    "be8804a55e9045a580d204979f6efb15c058731aa1021b78c046feab8ae76a26"),"actual saved signer");
                ok(ModelProfile.QWEN35_4B.id.equals(notes.modelProfile)&&"npu".equals(notes.compute),"actual canonical Qwen NPU");
                ok(BackgroundAutoTargetPreferences.decode(BackgroundAutoTargetPreferences.encode(actual)).sha256
                    .equals(actual.sha256),"existing exact preference round trip");
            });
            for(int i=0;i<reads.length;i++){
                final String owner=reads[i];
                run("actual_qwen_read_production_chain_"+i,()->readChain(owner,actual,notes));
            }
            for(String extra:new String[]{"click","type","submit","scroll","back","home"}){
                final String tool=extra;
                run("extra_mutating_tool_rejected_"+tool,()->rejectArgument(MODEL_REJECTION,()->resolve(
                    "在备忘录里读取当前页面的文字。只允许打开应用、等待、结束任务、"+tool+"。",actual)));
            }
            run("unbounded_owner_is_not_read_only_admission",()->rejectArgument(MODEL_REJECTION,
                ()->resolve("在备忘录里读取当前页面显示的文字。",actual)));
            run("missing_done_is_not_read_result_scope",()->rejectArgument(MODEL_REJECTION,
                ()->resolve("在备忘录里读取当前页面文字。只允许打开应用、等待。",actual)));
            run("fraqtl_alternate_not_implicitly_enabled",()->rejectArgument(MODEL_REJECTION,
                ()->resolve(READ,replace(actual,notes.withModel(ModelProfile.QWEN35_4B_FRAQTL_V2)))));
            run("lfm25_alternate_not_implicitly_enabled",()->rejectArgument(MODEL_REJECTION,
                ()->resolve(READ,replace(actual,notes.withModel(ModelProfile.LFM25_8B_A1B)))));
            run("qwen_gpu_preference_still_rejected",()->rejectArgument("自动目标的首选模型组合不受支持",
                ()->notes.withCompute("gpu")));
            run("qwen_cpu_preference_still_rejected",()->rejectArgument("自动目标的首选模型组合不受支持",
                ()->notes.withCompute("cpu")));
            run("managed_ctrip_qwen_generic_not_enabled",()->rejectArgument(MODEL_REJECTION,
                ()->resolve("在携程里读取当前页面显示的标题。"+TOOLS,
                    replace(actual,ctrip.withModel(ModelProfile.QWEN35_4B)))));
            run("managed_xiaomi_qwen_generic_not_enabled",()->rejectArgument(MODEL_REJECTION,
                ()->resolve("在小米商城里读取当前页面显示的标题。"+TOOLS,
                    replace(actual,xiaomi.withModel(ModelProfile.QWEN35_4B)))));
            final BackgroundAutoTargetPreferences.Entry managedNotes=managedNotesFixture(ctrip,notes);
            run("managed_notes_generic_still_rejected",()->rejectArgument("工作资料 Moto笔记仍只支持已验证的笔记流程",
                ()->resolve("在Moto笔记里读取当前页面显示的标题。"+TOOLS,
                    new BackgroundAutoTargetPreferences.Snapshot(true,Collections.singletonList(managedNotes)))));
            run("different_labels_do_not_disambiguate_same_package",()->{
                List<BackgroundAutoTargetPreferences.Entry> targets=new ArrayList<BackgroundAutoTargetPreferences.Entry>(actual.targets);
                targets.add(managedNotes);
                rejectArgument("多个已保存实例符合明确应用名称",()->resolve(READ,
                    new BackgroundAutoTargetPreferences.Snapshot(true,targets)));
            });
            run("automatic_mode_must_still_be_enabled",()->rejectArgument("自动目标模式或原始授权缺失",
                ()->resolve(READ,actual.withAutomatic(false))));
            run("application_mentioned_only_as_data_does_not_select",()->{
                BackgroundAutoTargetResolver.Resolution r=resolve("读取标题里的“备忘录”三个字。"+TOOLS,actual);
                ok(r.matches.isEmpty(),"not an explicit leading App clause");
                rejectArgument("任务未完整匹配",()->r.choose(null));
            });
            run("unsaved_application_is_not_discovered",()->{
                BackgroundAutoTargetResolver.Resolution r=resolve("在微信里读取当前页面显示的标题。"+TOOLS,actual);
                ok(r.matches.isEmpty(),"saved-target vocabulary remains closed");
            });
            run("wrong_original_owner_rejected",()->rejectAuthorization("用户任务与授权合同不一致",
                ()->BackgroundAutoTargetResolver.resolve(READ,actual,TaskAuthorization.parse(reads[1]))));
            run("changed_saved_model_invalidates_resolution",()->{
                BackgroundAutoTargetResolver.Resolution r=resolve(READ,actual);
                ok(r.same(READ,actual),"same immutable owner/list accepted");
                ok(!r.same(READ,replace(actual,notes.withModel(ModelProfile.LFM3))),"changed saved model not current");
                ok(!r.same(reads[1],actual),"changed owner not current");
            });
            run("foreign_entry_and_invalid_nonce_do_not_confirm",()->{
                BackgroundAutoTargetResolver.Resolution r=resolve(READ,actual);
                rejectArgument("自动目标不属于同一真实匹配结果",()->r.confirm(ctrip,NONCE,RUNTIME,CONFIG));
                rejectArgument("自动目标开始标识或真实模型代缺失",()->r.confirm(notes,"invalid",RUNTIME,CONFIG));
            });
            run("runtime_preference_match_does_not_switch_current_model",()->{
                ok(notes.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",8192,4)),"saved canonical config matches");
                ok(!notes.matches(new LocalRuntimeConfig(ModelProfile.LFM3,"npu",8192,4)),"current LFM3 remains different");
                ok(!notes.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"gpu",8192,4)),"current GPU remains different");
                ok(!notes.matches(new LocalRuntimeConfig(ModelProfile.QWEN35_4B,"npu",4096,4)),"context remains exact");
            });
            run("existing_lfm3_generic_admission_preserved",()->{
                BackgroundAutoTargetPreferences.Entry e=notes.withModel(ModelProfile.LFM3);
                readChain(READ,replace(actual,e),e);
            });
            run("existing_mobi_generic_admission_preserved",()->{
                BackgroundAutoTargetPreferences.Entry e=notes.withModel(ModelProfile.MOBI047_35B);
                readChain(READ,replace(actual,e),e);
            });
            run("incomplete_explicit_note_create_cannot_fall_through",()->{
                String owner="在备忘录里新建一条笔记。"+TOOLS;
                ok(NotesOwnerIntent.explicitCreateRequest(owner),"fixture is an explicit creation request");
                ok(resolve(owner,actual).matches.isEmpty(),"missing complete Notes body is not generic read admission");
            });
            run("complete_notes_body_retains_dedicated_priority",()->{
                String owner="新建一条笔记，正文为“携程只是笔记里的文字”，保存这条新笔记，然后回到笔记列表，重新打开它并停留在正文完整可见的页面。";
                TaskAuthorization auth=TaskAuthorization.parse(owner);
                ok(TaskCompletionGate.NOTES.equals(TaskCompletionGate.Contract.parse(owner,auth).kind),"fixture is complete Notes contract");
                BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,actual,auth);
                ok(r.choose(null)==notes,"note body App name cannot choose Ctrip");
                ok(!"explicit_saved_application_unknown_goal.v1".equals(r.confirm(notes,NONCE,RUNTIME,CONFIG).recognition),"dedicated provenance retained");
            });
            run("invalid_dedicated_flight_cannot_fall_through",()->{
                String owner="在携程里查询2026年2月30日北京到上海单程机票，1名成人。";
                ok(NativeAppGoal.hasDedicatedOwnerSyntax(owner),"exact dedicated syntax fixture");
                BackgroundAutoTargetPreferences.Snapshot saved=replace(actual,ctrip.withModel(ModelProfile.LFM3));
                ok(resolve(owner,saved).matches.isEmpty(),"invalid dedicated date is not generic");
            });
            run("complete_ctrip_contract_remains_supported",()->{
                String owner="在携程里查询2027年1月12日北京到上海单程机票，1名成人。";
                BackgroundAutoTargetPreferences.Entry e=ctrip.withModel(ModelProfile.QWEN35_4B);
                BackgroundAutoTargetResolver.Resolution r=resolve(owner,replace(actual,e));
                ok(r.choose(null)==e,"dedicated saved Ctrip Qwen still selected");
                ok(r.confirm(e,NONCE,RUNTIME,CONFIG).nativeGoal!=null,"native contract retained");
            });
            run("complete_xiaomi_contract_remains_supported",()->{
                String owner="在小米商城里查询小米AX3000T价格。";
                BackgroundAutoTargetResolver.Resolution r=resolve(owner,actual);
                ok(r.choose(null)==xiaomi,"dedicated saved Xiaomi still selected");
                ok(r.confirm(xiaomi,NONCE,RUNTIME,CONFIG).nativeGoal!=null,"native price contract retained");
            });
        }
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.qwen-personal-read-automatic184-host.v1");out.put("passed",true);
        out.put("mode",args[1]);out.put("cases",cases);out.put("assertions",assertions);out.put("case_names",names);
        out.put("fixture_sha256",FIXTURE_SHA);out.put("fixture_is_historical_saved_preferences",true);
        out.put("phone_operations",0);out.put("model_inference_executed",false);
        out.put("business_verified",false);out.put("complete_owner_goal_verified",false);
        System.out.println(new JSONObject(out).toString());
    }

    private static void readChain(String owner,BackgroundAutoTargetPreferences.Snapshot saved,
            BackgroundAutoTargetPreferences.Entry expected)throws Exception {
        TaskAuthorization original=TaskAuthorization.parse(owner);
        BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,saved,original);
        ok(r.matches.size()==1&&r.choose(null)==expected,"same unique saved entry");
        BackgroundAutoTargetResolver.StartSelection start=r.confirm(expected,NONCE,RUNTIME,CONFIG);
        ok(start.owner.equals(owner)&&start.snapshot==saved&&start.entry==expected,"owner/snapshot/entry not rewritten");
        ok(start.nativeGoal==null&&"explicit_saved_application_unknown_goal.v1".equals(start.recognition),"generic remains UNKNOWN provenance");
        ok(Boolean.FALSE.equals(start.evidence().get("grants_dispatch_authority")),"selection grants no dispatch");
        BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(owner,start);
        ok(target.automaticStart==start&&target.packageName.equals(expected.packageName()),"same automatic start binding");
        ok(target.profileTarget==null&&target.effectivePackages.equals(Collections.singleton(BackgroundAutoTargetPreferences.NOTES)),"no other App/profile admitted");
        ok(Boolean.FALSE.equals(target.evidence().get("business_verified")),"selection is not business verification");
        ok(Boolean.FALSE.equals(target.evidence().get("grants_tool_authority")),"selection grants no tools");
        BackgroundSession.Selection selected=new BackgroundSession.Selection(target,false,true);
        TaskAuthorization bound=original.forExecutionSelection(selected);
        ok(original.allowedTools.equals(bound.allowedTools),"original narrow tool ceiling preserved");
        ok(owner.equals(bound.immutableOwner()),"bound original instruction preserved");
        TaskCompletionGate completion=new TaskCompletionGate(TASK,owner,bound,selected);
        ok(TaskCompletionGate.UNKNOWN.equals(completion.contract.kind),"UNKNOWN never promoted to complete business contract");
        ok(completion.boundNonNotesNativeContract(bound),"same production selection/authorization binding");
        ok(ObservedPageFacts.eligible(completion,bound,selected),"eligible only for existing read-result evidence chain");
        ok(!ObservedPageFacts.eligible(completion,original,selected),"unbound authorization cannot borrow read evidence");
        rejectAuthorization("执行目标或应用选择实例被替换",()->ObservedPageFacts.eligible(completion,bound,
            new BackgroundSession.Selection(target,false,true)));
    }

    private static BackgroundAutoTargetResolver.Resolution resolve(String owner,BackgroundAutoTargetPreferences.Snapshot s){
        return BackgroundAutoTargetResolver.resolve(owner,s,TaskAuthorization.parse(owner));
    }
    private static BackgroundAutoTargetPreferences.Entry find(BackgroundAutoTargetPreferences.Snapshot s,String pkg){
        BackgroundAutoTargetPreferences.Entry result=null;
        for(BackgroundAutoTargetPreferences.Entry e:s.targets)if(pkg.equals(e.packageName())){
            if(result!=null)throw new AssertionError("fixture duplicate package");result=e;
        }
        if(result==null)throw new AssertionError("fixture missing "+pkg);return result;
    }
    private static BackgroundAutoTargetPreferences.Snapshot replace(BackgroundAutoTargetPreferences.Snapshot s,
            BackgroundAutoTargetPreferences.Entry replacement){
        List<BackgroundAutoTargetPreferences.Entry> rows=new ArrayList<BackgroundAutoTargetPreferences.Entry>();
        boolean replaced=false;for(BackgroundAutoTargetPreferences.Entry e:s.targets){
            if(e.instanceKey.equals(replacement.instanceKey)){rows.add(replacement);replaced=true;}else rows.add(e);
        }
        if(!replaced)throw new AssertionError("replacement instance absent");
        return new BackgroundAutoTargetPreferences.Snapshot(s.automatic,rows);
    }
    private static BackgroundAutoTargetPreferences.Entry managedNotesFixture(
            BackgroundAutoTargetPreferences.Entry actualProfile,BackgroundAutoTargetPreferences.Entry actualNotes){
        // Explicit synthetic negative fixture; never asserted to be installed on the phone.
        Map<String,String> apk=Collections.singletonMap("base",ProfileNotesTarget.BASE_APK_SHA256);
        ProfileTarget target=new ProfileTarget(actualProfile.choice.profileTarget.profile,1010382,
            ProfileTarget.NOTES,ProfileTarget.NOTES+"/"+ProfileNotesTarget.CLASS,1L,apk,
            new java.util.TreeSet<String>(actualNotes.choice.packages.get(actualNotes.packageName()).signers));
        return BackgroundAutoTargetPreferences.captureProfile(target);
    }
    private static BackgroundAutoTargetPreferences.Snapshot readFixture(Path path)throws Exception{
        byte[] raw=Files.readAllBytes(path);
        if(raw.length!=2287||!FIXTURE_SHA.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw))))
            throw new AssertionError("actual preference fixture pin differs");
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setFeature("http://xml.org/sax/features/external-general-entities",false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        f.setXIncludeAware(false);f.setExpandEntityReferences(false);
        Element root=f.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(raw)).getDocumentElement();
        if(!"map".equals(root.getTagName()))throw new AssertionError("fixture root differs");
        NodeList rows=root.getElementsByTagName("string");String settings=null;
        for(int i=0;i<rows.getLength();i++){
            Element row=(Element)rows.item(i);if("settings".equals(row.getAttribute("name"))){
                if(settings!=null)throw new AssertionError("duplicate settings");settings=row.getTextContent();
            }
        }
        if(settings==null)throw new AssertionError("missing settings");
        return BackgroundAutoTargetPreferences.decode(settings);
    }
    private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte n:b)s.append(String.format("%02x",n&255));return s.toString();}
    private static void run(String name,Checked c)throws Exception{c.run();cases++;names.add(name);}
    private static void ok(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static void rejectArgument(String expected,Checked c)throws Exception{
        try{c.run();}catch(IllegalArgumentException e){ok(e.getClass()==IllegalArgumentException.class&&e.getMessage()!=null
            &&e.getMessage().contains(expected),"wrong argument rejection: "+e);return;}
        throw new AssertionError("expected argument rejection: "+expected);
    }
    private static void rejectAuthorization(String expected,Checked c)throws Exception{
        try{c.run();}catch(TaskAuthorization.Violation e){ok(e.getMessage()!=null&&e.getMessage().contains(expected),
            "wrong authorization rejection: "+e);return;}
        throw new AssertionError("expected authorization rejection: "+expected);
    }
}
