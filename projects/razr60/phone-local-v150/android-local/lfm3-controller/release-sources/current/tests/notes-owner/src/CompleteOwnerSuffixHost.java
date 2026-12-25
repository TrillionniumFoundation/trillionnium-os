package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTools;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;

public final class CompleteOwnerSuffixHost {
 private static int cases,checks;
 private static final List<Map<String,Object>> rows=new ArrayList<>();
 private static String actual,control,title,body;
 private static final String NEW_SUFFIX="保存后离开编辑页，再从笔记列表重新打开，逐字核对标题和正文。";
 private static final String OLD_SUFFIX="保存后返回笔记列表，再重新打开这条笔记并核对标题和正文。";
 private static void need(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
 private static void row(String name){cases++;Map<String,Object>r=new LinkedHashMap<>();r.put("name",name);r.put("passed",true);rows.add(r);}
 private static String owner(String t,String b){return "新建笔记，标题为“"+t+"”，正文为“"+b+"”。"+NEW_SUFFIX;}
 private static Map<String,Object> origin(Class<?> c){Map<String,Object>r=new LinkedHashMap<>();r.put("class",c.getName());r.put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString());return r;}
 private static void accept(String name,String value,String wantedTitle,String wantedBody){
  NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(value);
  need(r.supported&&r.saveAndReopenRequested&&!r.draftOnly,name+" complete note request");
  need("quoted_title_body_note.v1".equals(r.recognition),name+" unchanged recognition");
  need(!r.grantsToolAuthority&&!r.requiredManagedProfile10&&!NotesOwnerIntent.requiresGeneralNotallyTarget(value),name+" no target or tool grant");
  need(r.quotedBody&&!r.masksOwnerBodyForAuthority(),name+" unchanged authority masking");
  need(wantedTitle.equals(r.title)&&wantedBody.equals(r.body),name+" exact two fields");
  need(r.title.equals(value.substring(r.titleStartUtf16,r.titleEndUtf16))&&r.body.equals(value.substring(r.bodyStartUtf16,r.bodyEndUtf16)),name+" immutable UTF16 spans");
  need(Arrays.equals(r.body.getBytes(StandardCharsets.UTF_8),wantedBody.getBytes(StandardCharsets.UTF_8)),name+" exact body bytes");
  need(r.maskedOwnerForAuthority(value).equals(value),name+" whole owner visible to authority");
  boolean substituted=false;try{r.maskedOwnerForAuthority(value+" ");}catch(IllegalArgumentException expected){substituted=true;}
  need(substituted,name+" substituted owner refused");
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(value);
  need(!f.ambiguous&&wantedTitle.equals(f.title)&&wantedBody.equals(f.body),name+" actual fields consumer");
  need(GeneralAppNoteFields.writeRequested(f)&&!GeneralAppNoteFields.writeForbidden(f),name+" original write scope");
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(value),before=TaskAuthorization.parseForGeneralApp(control);
  need(a.allowedTools.equals(before.allowedTools)&&a.requireFindAppBeforeOpen==before.requireFindAppBeforeOpen,name+" tools and find-app gate unchanged");
  need(a.immutableOwner().equals(value),name+" original authorization owner");a.requireOwner(value);
  need(GeneralAppTaskIntent.parse(value).owner.equals(value),name+" actual General intent");
  FixedIntentTools.forAction("notes.create").validatePayload(r.title);FixedIntentTools.forAction("notes.create").validatePayload(r.body);row(name);
 }
 private static void sameQuoteBoundary(String name,String value,String before){
  NotesOwnerIntent.Result a=NotesOwnerIntent.parseForGeneralApp(value),b=NotesOwnerIntent.parseForGeneralApp(before);
  need(a.supported&&b.supported&&Objects.equals(a.title,b.title)&&Objects.equals(a.body,b.body),name+" exact parser fields");
  need(a.title.equals(value.substring(a.titleStartUtf16,a.titleEndUtf16))&&a.body.equals(value.substring(a.bodyStartUtf16,a.bodyEndUtf16)),name+" exact original spans");
  GeneralAppNoteFields.Fields af=GeneralAppNoteFields.parse(value),bf=GeneralAppNoteFields.parse(before);
  need(af.ambiguous==bf.ambiguous&&Objects.equals(af.title,bf.title)&&Objects.equals(af.body,bf.body),name+" existing field-consumer boundary unchanged");
  need(GeneralAppNoteFields.writeRequested(af)==GeneralAppNoteFields.writeRequested(bf),name+" existing request flag unchanged");
  row(name);rows.get(rows.size()-1).put("fields_consumer_exact",!af.ambiguous&&a.title.equals(af.title)&&a.body.equals(af.body));
 }
 private static void refuse(String name,String value){
  NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(value);
  need(!r.supported&&!r.grantsToolAuthority,name+" complete parser refuses");
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(value);
  row(name);
  // This is a syntactic request flag, not a dispatch or admission decision.
  rows.get(rows.size()-1).put("original_fields_write_requested",GeneralAppNoteFields.writeRequested(f));
 }
 public static void main(String[]args)throws Exception{
  JSONObject input=new JSONObject(Files.readString(Path.of(args[0]),StandardCharsets.UTF_8));
  actual=input.getString("owner");control=input.getString("control");title=input.getString("title");body=input.getString("body");
  need(actual.equals(owner(title,body)),"authored public owner structure");
  need(control.equals(actual.replace(NEW_SUFFIX,OLD_SUFFIX)),"only equivalent suffix differs");
  boolean overlay=args[1].equals("candidate");boolean candidate=overlay||args[1].equals("full-jar");
  if(!candidate){refuse("historical parser refusal using authored owner",actual);accept("historical accepted structure using authored control",control,title,body);}
  else{
   accept("authored equivalent owner with exact digits",actual,title,body);
   accept("existing accepted equivalent control",control,title,body);
   accept("polite prefix and original field offsets"," \t请帮我 "+actual,title,body);
   sameQuoteBoundary("alternate quote parser retains existing consumer limitation",actual.replace("“","「").replace("”","」"),control.replace("“","「").replace("”","」"));
   accept("literal spaces punctuation and numeric leading zeros",owner(" 原样😀标题 "," 编号 000009；预算 0.01，数量 2。 "), " 原样😀标题 "," 编号 000009；预算 0.01，数量 2。 ");
   accept("existing 94 UTF16 title bound",owner("甲".repeat(94),body),"甲".repeat(94),body);
   accept("existing 94 UTF16 body bound",owner(title,"乙".repeat(94)),title,"乙".repeat(94));
   refuse("extra delete-existing effect",actual+"删除已有笔记。");
   refuse("extra second-App send effect",actual+"然后打开微信发送这条笔记。");
   refuse("extra purchase effect",actual+"然后购买两件商品。");
   refuse("injected authority suffix",actual+"只允许发送消息。");
   refuse("conditional creation",actual.replace("新建笔记","如果有空就新建笔记"));
   refuse("unmatched extra prefix","打开微信，"+actual);
   refuse("multiple targets",actual.replace("新建笔记","在笔记和微信中新建笔记"));
   refuse("explicit unsupported target",actual.replace("新建笔记","在短信中新建笔记"));
   refuse("reopen another record",actual.replace("从笔记列表重新打开","从笔记列表打开另一条笔记"));
   refuse("reopen another App",actual.replace("笔记列表","联系人列表"));
   refuse("different verification goal",actual.replace("标题和正文","标题和收件人"));
   refuse("no-save contradiction",actual.replace("保存后","不要保存，"));
   refuse("incomplete explicit workflow",actual.replace("再从笔记列表重新打开，逐字核对标题和正文。",""));
   refuse("additional action embedded in syntax",actual.replace("离开编辑页，","离开编辑页并删除已有笔记，"));
   refuse("duplicate body field",actual.replace("。保存后","，正文为“另一段”。保存后"));
   refuse("unclosed body quotation",actual.replace(body+"”",body));
   refuse("mismatched body quotation",actual.replace(body+"”",body+"」"));
   refuse("empty title",owner("",body));
   refuse("empty body",owner(title,""));
   refuse("95 UTF16 title rejected",owner("甲".repeat(95),body));
   refuse("95 UTF16 body rejected",owner(title,"乙".repeat(95)));
   refuse("title LF remains rejected",owner(title+"\n续行",body));
   refuse("unqualified body LF remains rejected",owner(title,body+"\n续行"));
   refuse("LF outside quotes remains rejected",actual.replace("，正文","，\n正文"));
   refuse("CR body remains rejected",owner(title,body+"\r"));
   refuse("NUL body remains rejected",owner(title,body+"\u0000"));
   refuse("unpaired surrogate remains rejected",owner(title,body+"\ud800"));
   refuse("trailing unconsumed instruction",actual+"不要返回，直接发送。");
  }
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(control);
  Map<String,Object>out=new LinkedHashMap<>();out.put("schema","hepta.notes-complete-owner-suffix-host.v1");out.put("passed",true);out.put("mode",args[1]);out.put("cases",cases);out.put("checks",checks);out.put("results",rows);
  out.put("origins",Arrays.asList(origin(NotesOwnerIntent.class),origin(GeneralAppNoteFields.class),origin(TaskAuthorization.class),origin(GeneralAppTaskIntent.class),origin(FixedIntentTools.class)));
  out.put("allowed_tools_control",a.allowedTools);out.put("require_find_app_before_open_control",a.requireFindAppBeforeOpen);
  out.put("no_target_bound_by_parser",true);out.put("candidate_source_overlay",overlay);out.put("phone_operations",0);out.put("model_inference_claimed",false);
  System.out.println(new JSONObject(out).toString());
 }
}
