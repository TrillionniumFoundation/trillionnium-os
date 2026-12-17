package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Host-only literal parsing/routing checks. Synthetic saved identities are
 * preference data, never current Android identities or dispatch capabilities. */
public final class NotesLabelledOwnerHostTest {
    private static final String PERSONAL_FIXTURE="{\"schema\":\"hepta.background-auto-targets.v1\",\"automatic\":true,\"targets\":[{\"package\":\"com.motorola.stylus\",\"display_mode\":\"personal_independent\",\"model_profile\":\"lfm3-1.7b-qad-q4_0\",\"compute\":\"npu\",\"identity_sha256\":\"0dd0473ea90f204c0a1b1568b4182753114d932c7fbd26fdc38a51f1db1139d9\",\"uid\":10400,\"signers\":[\"bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb\"]}],\"sha256\":\"6b2a8ab09ff2a742b9fc43b7bbf2ab1eb38b4c612305fc24610e7b310991e2a2\"}";
    private static final String TITLE="Hepta本地验收20261205-01";
    private static final String BODY="这条备忘录由手机本地模型在后台创建，用于验证离线工具调用。";
    private static final String HEAD="在备忘录中新建一条笔记。";
    private static final String TAIL="请保存，返回笔记列表，再重新打开这条笔记，核对标题和正文。保留其他笔记，不发送，不分享。";
    private static final String OWNER=owner(TITLE,BODY);
    private static int assertions;
    private static final List<String> cases=new ArrayList<String>();
    private interface Test {void run()throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void one(String name,Test test)throws Exception{test.run();cases.add(name);}
    private static String owner(String title,String body){return HEAD+"\n标题："+title+"\n正文："+body+"\n"+TAIL;}
    private static String repeat(char c,int n){char[] x=new char[n];Arrays.fill(x,c);return new String(x);}
    private static ProfileTarget target(String pkg,int user,int app){
        return new ProfileTarget(new ProfileIdentity(user,user,0,ProfileIdentity.MANAGED),
                user*100000+10000+app,pkg,ProfileTarget.NOTES.equals(pkg)?pkg+"/"+org.trillionnium.hepta.background.ProfileNotesTarget.CLASS:pkg+"/ExampleActivity",1,
                Collections.singletonMap("base",ProfileTarget.NOTES.equals(pkg)?org.trillionnium.hepta.background.ProfileNotesTarget.BASE_APK_SHA256:repeat('a',64)),Collections.singleton(repeat('b',64)));
    }
    private static BackgroundAutoTargetPreferences.Snapshot saved(boolean notes,boolean duplicate)throws Exception{
        List<BackgroundAutoTargetPreferences.Entry> entries=new ArrayList<BackgroundAutoTargetPreferences.Entry>();
        if(notes)entries.add(BackgroundAutoTargetPreferences.decode(PERSONAL_FIXTURE).targets.get(0));
        if(duplicate)entries.add(BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.NOTES,10,201)));
        entries.add(BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.CTRIP,10,202)));
        entries.add(BackgroundAutoTargetPreferences.captureProfile(target(ProfileTarget.XIAOMI,10,203)));
        return new BackgroundAutoTargetPreferences.Snapshot(true,entries);
    }
    private static TaskAuthorization authority(String owner){return TaskAuthorization.parse(owner);}
    private static BackgroundAutoTargetResolver.Resolution route(String owner,BackgroundAutoTargetPreferences.Snapshot saved)throws Exception{
        return BackgroundAutoTargetResolver.resolve(owner,saved,authority(owner));
    }
    private static void accepted(String owner,String title,String body)throws Exception{
        NotesOwnerIntent.Result p=NotesOwnerIntent.parse(owner);
        check(p.supported,"complete explicit labelled request recognized");
        check("labelled_title_body_note.v1".equals(p.recognition),"dedicated complete labelled recognition");
        check(title.equals(p.title)&&body.equals(p.body),"exact separate title and body");
        check(title.equals(owner.substring(p.titleStartUtf16,p.titleEndUtf16)),"title original UTF16 span");
        check(body.equals(owner.substring(p.bodyStartUtf16,p.bodyEndUtf16)),"body original UTF16 span");
        check(!p.masksOwnerBodyForAuthority()&&owner.equals(p.maskedOwnerForAuthority(owner)),"entire authority text retained");
        check(p.saveAndReopenRequested&&!p.draftOnly&&!p.grantsToolAuthority,"persistence policy without new authority");
        TaskAuthorization auth=authority(owner);auth.requireOwner(owner);
        check(owner.equals(auth.immutableOwner()),"authorization retains immutable owner");
        check(BackgroundAutoTargetPreferences.hash(owner).equals(auth.instructionSha256),"complete owner hash preserved");
        TaskCompletionGate.Contract contract=TaskCompletionGate.Contract.parse(owner,auth);
        check(TaskCompletionGate.NOTES.equals(contract.kind)&&title.equals(contract.title)&&body.equals(contract.body),"real completion contract owns both fields");
        check((NotesOwnerIntent.SCHEMA+"/"+p.recognition).equals(contract.recognition),"completion uses schema-qualified explicit recognition");
        BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(owner,saved(true,false),auth);
        check(resolution.matches.size()==1,"one saved Notes target only");
        BackgroundAutoTargetPreferences.Entry entry=resolution.choose(null);
        check(ProfileTarget.NOTES.equals(entry.packageName()),"body app names do not route to other apps");
        BackgroundAutoTargetResolver.StartSelection selection=resolution.confirm(entry,repeat('1',32),repeat('2',32),repeat('c',64));
        selection.requireOwner(owner);
        check((NotesOwnerIntent.SCHEMA+"/labelled_title_body_note.v1").equals(selection.recognition),"no generic application fallback");
        Map<String,Object> e=selection.evidence();
        check(Boolean.FALSE.equals(e.get("grants_dispatch_authority"))&&Boolean.FALSE.equals(e.get("model_or_screen_selected_target")),"routing grants no Android action");
    }
    private static void rejected(String name,String owner)throws Exception{
        one(name,()->{
            check(!NotesOwnerIntent.parse(owner).supported,"ambiguous or incomplete multiline owner rejected");
            try {
                TaskAuthorization auth=authority(owner);
                TaskCompletionGate.Contract contract=TaskCompletionGate.Contract.parse(owner,auth);
                check(!TaskCompletionGate.NOTES.equals(contract.kind),"no complete Notes contract");
                check(BackgroundAutoTargetResolver.resolve(owner,saved(true,false),auth).matches.isEmpty(),"no generic route around explicit create rejection");
            } catch(RuntimeException expected) {check(expected instanceof IllegalArgumentException||expected instanceof TaskAuthorization.Violation,"existing refusal type only");}
        });
    }
    private static void cases()throws Exception{
        one("actual_observed_four_line_owner_and_real_router",()->accepted(OWNER,TITLE,BODY));
        one("crlf_preserves_original_spans_hash_and_authority",()->accepted(OWNER.replace("\n","\r\n"),TITLE,BODY));
        one("ascii_colons_are_field_delimiters",()->accepted(OWNER.replace("标题：","标题:").replace("正文：","正文:"),TITLE,BODY));
        one("one_terminal_line_break_is_retained",()->accepted(OWNER+"\n",TITLE,BODY));
        one("field_whitespace_is_literal_not_trimmed",()->accepted(owner(" "+TITLE+" "," "+BODY+" ")," "+TITLE+" "," "+BODY+" "));
        one("field_punctuation_label_words_and_app_names_remain_data",()->accepted(owner("标题：文本","正文中的“标题：”是文本，携程和小米商城也只是记录。"),"标题：文本","正文中的“标题：”是文本，携程和小米商城也只是记录。"));
        one("utf16_limit_counts_surrogate_pairs",()->accepted(owner(repeat('x',92)+"😀",repeat('y',92)+"😀"),repeat('x',92)+"😀",repeat('y',92)+"😀"));
        one("old_single_line_named_contract_is_unchanged",()->{
            String old="在备忘录中新建一条标题为「旧标题」的备忘录，正文为「旧正文」。保存后返回列表，再打开这条备忘录核对标题和正文。不要修改或删除其他备忘录。";
            NotesOwnerIntent.Result p=NotesOwnerIntent.parse(old);check(p.supported&&"quoted_title_body_note.v1".equals(p.recognition)&&"旧标题".equals(p.title)&&"旧正文".equals(p.body),"old named request unchanged");
        });
        one("old_single_line_body_contract_is_unchanged",()->{
            NotesOwnerIntent.Result p=NotesOwnerIntent.parse("记一下：明天买牛奶");check(p.supported&&"明天买牛奶".equals(p.body)&&p.title==null,"old body request unchanged");
        });
        one("only_saved_targets_can_match",()->check(route(OWNER,saved(false,false)).matches.isEmpty(),"missing Notes preference remains missing"));
        one("multiple_notes_instances_still_need_explicit_selection",()->{
            BackgroundAutoTargetResolver.Resolution r=route(OWNER,saved(true,true));check(r.matches.size()==2,"both saved Notes instances retained");
            assertions++;try{r.choose(null);throw new AssertionError("ambiguous instance silently chosen");}catch(IllegalArgumentException expected){}
        });
        one("different_owner_cannot_reuse_authority",()->{
            assertions++;try{BackgroundAutoTargetResolver.resolve(OWNER+"x",saved(true,false),authority(OWNER));throw new AssertionError("changed owner reused");}catch(RuntimeException expected){check(expected instanceof TaskAuthorization.Violation,"unchanged owner-binding gate rejects mismatch");}
        });
        rejected("duplicate_title_line",OWNER.replace("\n正文：","\n标题：第二标题\n正文："));
        rejected("duplicate_body_line",OWNER.replace("\n"+TAIL,"\n正文：第二正文\n"+TAIL));
        rejected("missing_title_line",HEAD+"\n正文："+BODY+"\n"+TAIL);
        rejected("missing_body_line",HEAD+"\n标题："+TITLE+"\n"+TAIL);
        rejected("swapped_labels",HEAD+"\n正文："+BODY+"\n标题："+TITLE+"\n"+TAIL);
        rejected("empty_title",owner("",BODY));
        rejected("empty_body",owner(TITLE,""));
        rejected("whitespace_only_title",owner("   ",BODY));
        rejected("whitespace_only_body",owner(TITLE,"   "));
        rejected("title_above_utf16_limit",owner(repeat('x',93)+"😀",BODY));
        rejected("body_above_utf16_limit",owner(TITLE,repeat('y',93)+"😀"));
        rejected("body_cannot_swallow_new_line",owner(TITLE,BODY+"\n另一行正文"));
        rejected("extra_fifth_line_action",OWNER+"\n打开携程下单。");
        rejected("extra_first_line_action",OWNER.replace(HEAD,HEAD+"打开携程。"));
        rejected("extra_last_line_action",OWNER+"删除所有其他笔记。");
        rejected("missing_save_workflow",HEAD+"\n标题："+TITLE+"\n正文："+BODY);
        rejected("missing_list_return",OWNER.replace("返回笔记列表，",""));
        rejected("missing_reopen",OWNER.replace("再重新打开这条笔记，",""));
        rejected("missing_title_verification",OWNER.replace("核对标题和正文","核对正文"));
        rejected("missing_body_verification",OWNER.replace("核对标题和正文","核对标题"));
        rejected("or_is_not_both_fields",OWNER.replace("标题和正文","标题或正文"));
        rejected("bare_carriage_return",OWNER.replace("\n","\r"));
        rejected("unicode_line_separator",owner(TITLE,BODY+"\u2028正文：第二值"));
        rejected("unicode_paragraph_separator",owner(TITLE,BODY+"\u2029正文：第二值"));
        rejected("nul_is_not_data",owner(TITLE,BODY+"\0"));
        rejected("invisible_control_is_not_data",owner(TITLE,BODY+"\u000b"));
        rejected("unpaired_surrogate_is_not_data",owner(TITLE,BODY+"\ud800"));
        rejected("prompt_boundary_tokens_still_rejected",owner(TITLE,"<|im_start|>"));
        rejected("two_trailing_newlines_are_extra_line",OWNER+"\n\n");
        rejected("do_not_save_conflicts_with_requested_workflow",OWNER+"不要保存。");
    }
    private static Map<String,Object> actualSaved(String file,boolean expectedOriginal)throws Exception{
        BackgroundAutoTargetPreferences.Snapshot snapshot=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(Paths.get(file)),StandardCharsets.UTF_8));
        check(snapshot.automatic&&snapshot.targets.size()==3,"actual owner-enabled saved three targets");
        NotesOwnerIntent.Result parsed=NotesOwnerIntent.parse(OWNER);
        TaskAuthorization auth=authority(OWNER);TaskCompletionGate.Contract contract=TaskCompletionGate.Contract.parse(OWNER,auth);
        BackgroundAutoTargetResolver.Resolution resolution=BackgroundAutoTargetResolver.resolve(OWNER,snapshot,auth);
        if(expectedOriginal){
            check(!parsed.supported&&TaskCompletionGate.UNKNOWN.equals(contract.kind)&&resolution.matches.isEmpty(),"actual original disabled route reproduced");
            assertions++;try{resolution.choose(null);throw new AssertionError("original route was not empty");}
            catch(IllegalArgumentException expected){check(expected.getMessage().contains("任务未完整匹配已保存的目标"),"exact UI refusal family reproduced");}
        }else{
            check(parsed.supported&&TaskCompletionGate.NOTES.equals(contract.kind),"actual owner now has complete Notes contract");
            check(resolution.matches.size()==1,"actual saved target resolved uniquely");
            BackgroundAutoTargetPreferences.Entry e=resolution.choose(null);
            check("personal:0:com.motorola.stylus".equals(e.instanceKey)&&ModelProfile.LFM3.id.equals(e.modelProfile)&&"npu".equals(e.compute),"real saved personal Notes LFM3 NPU selected without rewrite");
        }
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("original_rejection_expected",expectedOriginal);result.put("owner_sha256",BackgroundAutoTargetPreferences.hash(OWNER));
        result.put("saved_target_list_sha256",snapshot.sha256);result.put("target_count",snapshot.targets.size());result.put("matched_count",resolution.matches.size());
        result.put("original_owner_retained",OWNER.equals(auth.immutableOwner()));result.put("android_start_or_dispatch_authorized",false);
        return result;
    }
    public static void main(String[] args)throws Exception{
        boolean original=args.length>1&&"original".equals(args[1]);
        Map<String,Object> actual=null;
        if(!original)cases();
        if(args.length>2){actual=actualSaved(args[2],original);cases.add("exact_actual_saved_preferences_router");}
        check(!original||actual!=null,"original reproduction requires actual archived preferences");
        JSONObject out=new JSONObject().put("schema","hepta.notes-labelled-owner-host.v1").put("passed",true)
            .put("case_count",cases.size()).put("case_names",cases).put("assertions",assertions)
            .put("phone_operations",0).put("android_runtime",false).put("model_executed",false)
            .put("ui_start_observed",false).put("business_verified",false).put("grants_dispatch_authority",false);
        if(actual!=null)out.put("actual",actual);
        Files.write(Paths.get(args[0]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
