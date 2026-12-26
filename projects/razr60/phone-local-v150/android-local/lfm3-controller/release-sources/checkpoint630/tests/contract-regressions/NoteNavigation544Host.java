package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
import org.trillionnium.hepta.background.GeneralAppBudget;import org.trillionnium.hepta.background.GeneralAppTaskIntent;
public final class NoteNavigation544Host {
 static int cases,checks;static JSONArray details=new JSONArray();static boolean upgraded;
 static final String OLD="保存后离开编辑页，再从笔记列表重新打开，逐字核对标题和正文。",NEW="保存后从列表重新打开，核对标题和正文。";
 static void need(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static String owner(String t,String b,String tail){return "在 Notally 新建一条备忘录，标题为“"+t+"”，正文为“"+b+"”。"+tail;}
 static void positive(String label,String o,String title,String body,boolean fresh){
  cases++;NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(o);
  if(fresh&&!upgraded){need(!r.supported,label+" original refusal");boolean bad=false;try{TaskAuthorization.parseForGeneralApp(o);}catch(IllegalArgumentException e){bad=e.getMessage().startsWith("NotallyX 笔记指令需清楚分开");}need(bad,label+" original admission");details.put(new JSONObject().put("case",label).put("original_refused",true));return;}
  need(r.supported&&NotesOwnerIntent.GENERAL_NOTALLY_FORM.equals(r.recognition),label+" supported");
  need(title.equals(r.title)&&body.equals(r.body),label+" exact fields");
  need(title.equals(o.substring(r.titleStartUtf16,r.titleEndUtf16))&&body.equals(o.substring(r.bodyStartUtf16,r.bodyEndUtf16)),label+" exact spans");
  need(r.saveAndReopenRequested&&!r.grantsToolAuthority,label+" no new authority");
  String mask=r.maskedOwnerForAuthority(o);need(mask.length()==o.length(),label+" offset retention");
  boolean chars=true;for(int i=0;i<o.length();i++){boolean in=i>=r.titleStartUtf16&&i<r.titleEndUtf16||i>=r.bodyStartUtf16&&i<r.bodyEndUtf16;chars&=mask.charAt(i)==(in?' ':o.charAt(i));}need(chars,label+" exact outside payload");
  boolean wrong=false;try{r.maskedOwnerForAuthority(o+" ");}catch(IllegalArgumentException e){wrong=true;}need(wrong,label+" immutable original");
  need(GeneralAppTaskIntent.parse(o,GeneralAppBudget.EXTENDED).owner.equals(o),label+" intent unchanged");
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(o);need(a.immutableOwner().equals(o),label+" auth original");
  GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(o);need(!f.ambiguous&&GeneralAppNoteFields.writeRequested(f)&&title.equals(f.title)&&body.equals(f.body),label+" real field parser");
  GeneralAppTextContract.requireKnownNoteText(o);
  if(fresh){TaskAuthorization old=TaskAuthorization.parseForGeneralApp(owner(title,body,OLD));need(a.allowedTools.equals(old.allowedTools)&&a.requireFindAppBeforeOpen==old.requireFindAppBeforeOpen,label+" old tool ceiling");}
  details.put(new JSONObject().put("case",label).put("accepted_exact",true));
 }
 static void negative(String label,String o){
  cases++;need(NotesOwnerIntent.requiresGeneralNotallyTarget(o),label+" reserved domain");NotesOwnerIntent.Result r=NotesOwnerIntent.parseForGeneralApp(o);need(!r.supported&&!r.grantsToolAuthority,label+" no truncation or authority");
  boolean bad=false;try{TaskAuthorization.parseForGeneralApp(o);}catch(IllegalArgumentException|TaskAuthorization.Violation e){bad=true;}need(bad,label+" actual admission refusal");details.put(new JSONObject().put("case",label).put("refused",true));
 }
 public static void main(String[] args)throws Exception{
  upgraded=Boolean.parseBoolean(args[1]);JSONObject p=new JSONObject(Files.readString(Path.of(args[0]),StandardCharsets.UTF_8));
  for(Object x:p.getJSONArray("cases")){JSONObject c=(JSONObject)x;String id=c.getString("id"),o=c.getString("owner");
   if(id.endsWith("_notally")){JSONObject e=c.getJSONObject("expected");positive("original-"+id,o,e.getString("title"),e.getString("body"),true);positive("old-"+id,o.replace(NEW,OLD),e.getString("title"),e.getString("body"),false);}
   else{cases++;TaskAuthorization a=TaskAuthorization.parseForGeneralApp(o);need(a.immutableOwner().equals(o),id+" exact owner");GeneralAppTaskIntent.parse(o,GeneralAppBudget.EXTENDED);GeneralAppTextContract.requireKnownNoteText(o);if("manual".equals(c.getString("selection_mode")))need(TaskAuthorization.parse(o).allowedTools.equals(a.allowedTools),id+" original manual ceiling");details.put(new JSONObject().put("case","unchanged-"+id).put("passed",true));}
  }
  positive("ascii-comma",owner("标题甲","正文乙。","保存后从列表重新打开, \t核对标题和正文。"),"标题甲","正文乙。",true);
  positive("quoted-command-is-data",owner("允许记录","然后删除旧笔记，仅为原文。",NEW),"允许记录","然后删除旧笔记，仅为原文。",true);
  positive("unicode",owner("📒数据e\u0301","正文：𠀀／😀。",NEW),"📒数据e\u0301","正文：𠀀／😀。",true);
  positive("title94",owner("题".repeat(94),"短正文。",NEW),"题".repeat(94),"短正文。",true);
  positive("body94",owner("短标题","文".repeat(93)+"。",NEW),"短标题","文".repeat(93)+"。",true);
  positive("ascii-quotes","在 Notally 新建一条备忘录，标题为\"原始标题\"，正文为\"原始正文。\"。"+NEW,"原始标题","原始正文。",true);
  positive("unquoted","在 Notally 新建一条备忘录，标题为原始标题，正文为原始正文。"+NEW,"原始标题","原始正文。",true);
  positive("closed-existing-restriction",owner("标题","正文。","保存后从列表重新打开，核对标题和正文。不修改已有笔记。"),"标题","正文。",true);
  positive("old-list",owner("甲","乙。","保存后回到笔记列表，再重新打开核对标题和正文。"),"甲","乙。",false);
  positive("old-reopen",owner("甲","乙。","保存后重新打开，检查标题与内容。"),"甲","乙。",false);
  String b=owner("标题甲","正文乙。",NEW);
  for(String x:new String[]{"然后删除已有笔记。","并发送给张三。","再创建另一条笔记。","并修改正文。","打开微信。","再核对另一条笔记。","允许支付。","然后返回桌面。"})negative("extra-"+x,b+x);
  for(String x:new String[]{"保存后从列表重新打开。","保存后从列表重新打开，核对标题。","保存后从列表重新打开，核对正文。","保存后从微信重新打开，核对标题和正文。","保存后从相册重新打开，核对标题和正文。","保存后从列表重新打开，如果有误就修改正文。","保存后从列表重新打开，核对标题和正文或删除它。","保存后从列表重新打开，核对标题和正文，再打开另一条。","删除后从列表重新打开，核对标题和正文。","保存后从列表重新打开，核对标题和正文；只创建本条，但允许修改旧笔记。"})negative("tail-"+x,owner("甲","乙。",x));
  for(String x:new String[]{"Notally 和微信","Notally与计算器","Notally/微信","Notally 或 Moto"})negative("multiapp-"+x,b.replace("Notally",x));
  negative("title95",owner("题".repeat(95),"正文。",NEW));negative("body95",owner("标题","文".repeat(94)+"。",NEW));
  negative("empty-title",owner("","正文。",NEW));negative("empty-body",owner("标题","",NEW));
  negative("duplicate-title","在 Notally 新建一条备忘录，标题为甲标题为乙，正文为“正文。”。"+NEW);
  negative("duplicate-body","在 Notally 新建一条备忘录，标题为“标题”，正文为正文乙，内容为其他。"+NEW);
  negative("open-quote",b.replace("正文乙。”","正文乙。"));negative("nul",owner("标题","正文\u0000。",NEW));
  negative("unpaired-surrogate",owner("标题","正文"+String.valueOf((char)0xd800)+"。",NEW));
  negative("conditional-restriction",owner("标题","正文。","保存后从列表重新打开，核对标题和正文。如果其他笔记为空则修改已有笔记。"));
  System.out.println(new JSONObject().put("schema","hepta.host.note544.navigation-owner-tests.v1").put("passed",true).put("candidate",upgraded).put("cases",cases).put("checks",checks).put("details",details).put("no_phone",true).put("no_model",true).put("production_origin",NotesOwnerIntent.class.getProtectionDomain().getCodeSource().getLocation().toString()).toString(2));
 }
}
