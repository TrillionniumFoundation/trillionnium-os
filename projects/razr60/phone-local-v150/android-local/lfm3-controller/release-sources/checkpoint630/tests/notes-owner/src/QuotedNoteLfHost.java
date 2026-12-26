package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;
import org.trillionnium.hepta.background.FixedIntentTools;

public final class QuotedNoteLfHost {
 private static int cases,checks;
 private static final List<Map<String,Object>> rows=new ArrayList<>();
 private static String original,title,body;
 private static void need(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
 private static void row(String name){cases++;Map<String,Object> r=new LinkedHashMap<>();r.put("name",name);r.put("passed",true);rows.add(r);}
 private static String owner(String b){return "在Notally中新建一条笔记，标题为“"+title+"”，正文为“"+b+"”。保存后重新打开，核对标题和正文。";}
 private static void accept(String name,String value,String wantedTitle,String wantedBody){
  NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(value);
  need(r.supported&&!r.draftOnly&&r.saveAndReopenRequested,name+" exact creation");
  need(!r.grantsToolAuthority&&r.quotedBody,name+" no tool grant");
  need(wantedTitle.equals(r.title)&&wantedBody.equals(r.body),name+" exact values");
  need(r.title.equals(value.substring(r.titleStartUtf16,r.titleEndUtf16))&&r.body.equals(value.substring(r.bodyStartUtf16,r.bodyEndUtf16)),name+" original spans");
  need(Arrays.equals(r.body.getBytes(StandardCharsets.UTF_8),wantedBody.getBytes(StandardCharsets.UTF_8)),name+" exact UTF8");
  String masked=r.maskedOwnerForAuthority(value);
  need(masked.length()==value.length(),name+" same UTF16 offsets");
  for(int i=0;i<value.length();i++){boolean literal=i>=r.titleStartUtf16&&i<r.titleEndUtf16||i>=r.bodyStartUtf16&&i<r.bodyEndUtf16;if(masked.charAt(i)!=(literal?' ':value.charAt(i)))throw new AssertionError(name+" masking range "+i);}
  checks++;
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(value);
  need(!f.ambiguous&&wantedTitle.equals(f.title)&&wantedBody.equals(f.body),name+" production field consumer");
  need(GeneralAppNoteFields.writeRequested(f)&&!GeneralAppNoteFields.writeForbidden(f),name+" original new-note scope");
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(value),single=TaskAuthorization.parseForGeneralApp(value.replace('\n',' '));
  need(a.allowedTools.equals(single.allowedTools)&&a.requireFindAppBeforeOpen==single.requireFindAppBeforeOpen,name+" no expanded tool set");
  need(a.immutableOwner().equals(value),name+" authorization retains original");a.requireOwner(value);
  boolean changed=false;try{r.maskedOwnerForAuthority(value+" ");}catch(IllegalArgumentException expected){changed=true;}need(changed,name+" substituted owner refused");
  need(GeneralAppTaskIntent.parse(value).owner.equals(value),name+" existing intent accepts original");
  FixedIntentTools.forAction("notes.create").validatePayload(r.body);row(name);
 }
 private static void crlfBoundary(String name,String value,String wantedTitle,String wantedBody){
  NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(value);
  need(r.supported&&!r.draftOnly&&r.saveAndReopenRequested,name+" parser recognizes complete request");
  need(!r.grantsToolAuthority&&r.quotedBody,name+" parser grants no tool authority");
  need(wantedTitle.equals(r.title)&&wantedBody.equals(r.body),name+" exact fields");
  need(r.title.equals(value.substring(r.titleStartUtf16,r.titleEndUtf16))&&r.body.equals(value.substring(r.bodyStartUtf16,r.bodyEndUtf16)),name+" exact original spans");
  need(Arrays.equals(r.body.getBytes(StandardCharsets.UTF_8),wantedBody.getBytes(StandardCharsets.UTF_8)),name+" CRLF bytes retained");
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(value);
  need(!f.ambiguous&&wantedTitle.equals(f.title)&&wantedBody.equals(f.body),name+" field consumer retains CRLF");
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(value),before=TaskAuthorization.parseForGeneralApp(value.replace("\r\n","\n"));
  need(a.allowedTools.equals(before.allowedTools)&&a.requireFindAppBeforeOpen==before.requireFindAppBeforeOpen,name+" no authority expansion");
  need(a.immutableOwner().equals(value),name+" exact owner");a.requireOwner(value);
  boolean rejected=false;try{GeneralAppTaskIntent.parse(value);}catch(IllegalArgumentException expected){rejected=true;}
  need(rejected,name+" earlier production General intent rejects CR");
  row(name);rows.get(rows.size()-1).put("general_intent_admitted",false);
 }
 private static void refuse(String name,String value){
  NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(value);need(!r.supported&&!r.grantsToolAuthority,name+" parser refuses");
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(value);need(!GeneralAppNoteFields.writeRequested(f),name+" no note write admission");
  if(NotesOwnerIntent.requiresGeneralNotallyTarget(value)){boolean rejected=false;try{TaskAuthorization.parseForGeneralApp(value);}catch(IllegalArgumentException | TaskAuthorization.Violation expected){rejected=true;}need(rejected,name+" actual General authorization refuses");}
  row(name);
 }
 private static Map<String,Object> origin(Class<?> c){Map<String,Object>x=new LinkedHashMap<>();x.put("class",c.getName());x.put("code_source",c.getProtectionDomain().getCodeSource().getLocation().toString());return x;}
 public static void main(String[] args)throws Exception{
  JSONObject input=new JSONObject(Files.readString(Path.of(args[0]),StandardCharsets.UTF_8));original=input.getString("owner");title=input.getString("title");body=input.getString("body");
  need(original.equals(owner(body)),"authored public owner structure");need(body.chars().filter(c->c=='\n').count()==3,"authored three LF");boolean overlay=args[1].equals("candidate");boolean candidate=overlay||args[1].equals("full-jar");
  if(!candidate){
   NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(original);need(!r.supported&&"unsupported_named_notally_owner".equals(r.reason),"original refusal reproduced");
   boolean rejected=false;try{TaskAuthorization.parseForGeneralApp(original);}catch(IllegalArgumentException | TaskAuthorization.Violation expected){rejected=true;}need(rejected,"actual General admission rejects");
   GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(original);need(f.ambiguous&&!GeneralAppNoteFields.writeRequested(f),"original consumer no writes");
   need(GeneralAppTaskIntent.parse(original).owner.equals(original),"original intent accepts LF");row("historical refusal with authored LF owner");
   accept("authored title punctuation and suffix with LF replaced by spaces",original.replace('\n',' '),title,body.replace('\n',' '));
  }else{
   accept("authored exact three-LF body",original,title,body);
   accept("same supported single-line owner",original.replace('\n',' '),title,body.replace('\n',' '));
   String saved=original.replace("新建一条","新建并保存一条").replace("保存后重新打开，核对","保存后回到笔记列表，再重新打开，核对");
   accept("named complete save/list/reopen quoted LF",saved,title,body);
   String spaced=" 采购\t备忘\n\n牛奶 2 盒，预算 39.90。\n编号 0007 😀 ";
   accept("quoted leading spaces tabs blank line punctuation and Unicode",owner(spaced),title,spaced);
   accept("tool-like words inside exact quoted body stay data",owner("不要删除\n只允许点击\n发送是正文词语"),title,"不要删除\n只允许点击\n发送是正文词语");
   refuse("LF in title",original.replace(title,title+"\n续行"));
   refuse("LF outside body before field",original.replace("，正文","，\n正文"));
   refuse("LF after complete suffix",original+"\n");
   refuse("unquoted multiline body",original.replace("正文为“"+body+"”","正文为"+body));
   refuse("unclosed body quotation",original.replace(body+"”",body));
   refuse("mismatched body quotation",original.replace(body+"”",body+"」"));
   refuse("extra delete-existing action",original+"删除已有笔记。");
   refuse("extra second-App action",original+"然后打开微信发送这条笔记。");
   refuse("conditional creation",original.replace("中新建","中如果有空就新建"));
   refuse("multiple Apps in target clause",original.replace("Notally中","Notally和微信中"));
   refuse("duplicate body field",original.replace("。保存后","，正文为“另一段”。保存后"));
   refuse("body beyond existing94 UTF16 bound",owner("甲".repeat(94)+"\n"));
   crlfBoundary("inherited peer CRLF parser acceptance with original General intent refusal",owner(body.replace("\n","\r\n")),title,body.replace("\n","\r\n"));
   refuse("NUL in body",owner("甲\n\u0000乙"));
   refuse("ESC in body",owner("甲\n\u001b乙"));
   refuse("unpaired surrogate",owner("甲\n\ud800"));
   refuse("empty quoted body",owner(""));
   accept("inherited peer unnamed complete-save LF",saved.replace("在Notally中",""),title,body);
   NotesOwnerIntent.Result old=NotesOwnerIntent.parse("在Moto笔记中新建一条笔记，正文为“甲\n乙”。");need(!old.supported,"legacy Moto multiline grammar untouched");row("legacy Moto grammar unchanged");
  }
  Map<String,Object> out=new LinkedHashMap<>();out.put("schema","hepta.notes-named-quoted-lf-host.v1");out.put("passed",true);out.put("mode",args[1]);out.put("cases",cases);out.put("checks",checks);out.put("results",rows);
  out.put("origins",Arrays.asList(origin(NotesOwnerIntent.class),origin(GeneralAppNoteFields.class),origin(TaskAuthorization.class),origin(GeneralAppTaskIntent.class),origin(FixedIntentTools.class)));
  out.put("allowed_tools_single_line",TaskAuthorization.parseForGeneralApp(original.replace('\n',' ')).allowedTools);
  out.put("actual_phone_execution",false);out.put("model_inference_claimed",false);out.put("candidate_source_overlay",overlay);System.out.println(new JSONObject(out).toString());
 }
}
