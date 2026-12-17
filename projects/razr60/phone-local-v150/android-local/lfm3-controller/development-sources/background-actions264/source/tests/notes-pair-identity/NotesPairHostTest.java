package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Node;

/** Synthetic host observations through real collector/provider/gate. No phone IO. */
public final class NotesPairHostTest {
 static final String P=NotesCompletionEvidence.NOTES,TITLE="独立标题乙",OLD="独立标题甲",BODY="两条笔记可以拥有相同正文";
 static final String GEN="11111111-2222-3333-4444-555555555555",TASK=id(900),RUN=id(901);
 static int seq=100,assertions;static final List<String> cases=new ArrayList<String>();
 interface Case{void run()throws Exception;}
 static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
 static void test(String name,Case run)throws Exception{run.run();cases.add(name);}
 static String hash(String s){return FixedIntentTarget.payloadSha256(s);}
 static String id(int n){return String.format(Locale.ROOT,"%032x",n);}
 static String owner(){return "在备忘录中新建一条笔记。\n标题："+TITLE+"\n正文："+BODY+"\n请保存，返回笔记列表，再重新打开这条笔记，核对标题和正文。保留其他笔记，不发送，不分享。";}
 static String unnamed(){return "新建一条笔记，正文完整写入以下一行："+BODY+" 保存这条新笔记，然后回到笔记列表，重新打开它并停留在正文完整可见的页面。不要修改或删除已有笔记，不分享或发送。";}
 static NotesCompletionEvidence.Installed installed(){return new NotesCompletionEvidence.Installed(P,10382,Collections.singletonMap("base",NotesCompletionEvidence.OBSERVED_BASE_APK_SHA256));}
 static TaskCompletionGate gate(){TaskCompletionGate g=new TaskCompletionGate(TASK,owner(),TaskAuthorization.parse(owner()));g.bindInstalled(installed());return g;}
 static final class Part{
  String text,description,view,identity;boolean root;final List<Part> children=new ArrayList<Part>();
  Part(String text,String description,String view,boolean root){this.text=text;this.description=description;this.view=P+":id/"+view;this.root=root;identity=hash(text+"|"+description+"|"+view+"|"+(++seq));}
 }
 static final ObservedChildText.Reader<Part> READER=new ObservedChildText.Reader<Part>(){
  public ObservedChildText.Metadata metadata(Part p){return new ObservedChildText.Metadata(true,true,p.root,p.root,false,false,false);}
  public String text(Part p){return p.text;}public String description(Part p){return p.description;}
  public String identity(Part p){return p.identity;}public String viewId(Part p){return p.view;}
  public int childCount(Part p){return p.children.size();}public Part child(Part p,int i){return p.children.get(i);}public void release(Part p){}
 };
 static final class Row{final Node item;final List<Node> flat;Row(Node n,List<Node> f){item=n;flat=f;}}
 static Node node(String id,String text,String label,String view,int[] bounds,boolean edit,boolean click,boolean scroll,
   ObservedChildText.Result child,String tree,String klass,String path){
  return new Node(id,P,text,label,P+":id/"+view,edit?hash(text):null,bounds,edit,click,scroll,true,false,child,tree,klass,path);
 }
 static ObservedChildText.Result envelope(ObservedChildText.Result r,List<ObservedChildText.Source> sources,boolean truncated,boolean complete)throws Exception{
  Constructor<ObservedChildText.Result> c=ObservedChildText.Result.class.getDeclaredConstructor(String.class,String.class,boolean.class,int.class,List.class,List.class,String.class,boolean.class);
  c.setAccessible(true);return c.newInstance(r.text,r.status,truncated,r.visited,sources,Collections.<int[]>emptyList(),r.rootSignature,complete);
 }
 static Row row(int index,String title,String body,String mode)throws Exception{
  Part root=new Part("","","note_item_content",true);
  if(!"no_title".equals(mode))root.children.add(new Part("description".equals(mode)?"":title,"description".equals(mode)?title:"","note_title",false));
  if("duplicate_title".equals(mode))root.children.add(new Part(title+"另一个","","note_title",false));
  else root.children.add(new Part("今天","","note_date",false));
  root.children.add(new Part(body,"","note_summary",false));
  ObservedChildText.Result child=ObservedChildText.collect(root,READER);
  if("truncated".equals(mode)||"incomplete".equals(mode))child=envelope(child,child.sources,"truncated".equals(mode),false);
  if("duplicate_path".equals(mode)||"invalid_source_hash".equals(mode)){
   List<ObservedChildText.Source> src=new ArrayList<ObservedChildText.Source>(child.sources);
   ObservedChildText.Source old=src.get(0),mutated=new ObservedChildText.Source(old.descendantPath,old.property,title,old.nodeSignature,old.viewId);
   Field f=ObservedChildText.Source.class.getDeclaredField("duplicate_path".equals(mode)?"descendantPath":"textSha256");f.setAccessible(true);
   f.set(mutated,"duplicate_path".equals(mode)?src.get(src.size()-1).descendantPath:"invalid");src.set(0,mutated);
   child=envelope(child,src,false,true);
  }
  String tree=child.bind(root.identity);if("bad_binding".equals(mode))tree=hash("foreign parent");
  int top=100+index*200;String path="0/0/"+index;int[] bounds={10,top,900,top+180};
  Node item=node("n"+(10+index),"",child.truncated?"":child.text,"note_item_content",bounds,false,true,false,child,tree,"android.widget.FrameLayout",path);
  List<Node> flat=new ArrayList<Node>();
  for(int i=0;i<root.children.size();i++){
   Part p=root.children.get(i);String text=p.text;
   if("missing_title_raw".equals(mode)&&p.view.endsWith("note_title"))continue;
   if("missing_summary_raw".equals(mode)&&p.view.endsWith("note_summary"))continue;
   if("wrong_title_raw".equals(mode)&&p.view.endsWith("note_title"))text="另一个原始节点";
   Node raw=node("n"+(100+index*10+i),text,text.isEmpty()?p.description:text,p.view.substring((P+":id/").length()),
    new int[]{20,top+10+i*40,800,top+40+i*40},false,false,false,ObservedChildText.notApplicable(),
    ObservedChildText.notApplicable().bind(p.identity),"android.widget.TextView",path+"/"+i);
   flat.add(raw);
   if("duplicate_title_position".equals(mode)&&p.view.endsWith("note_title"))
    flat.add(node("n"+(500+index),raw.text,raw.label,"note_title",raw.bounds(),false,false,false,raw.childText,raw.observedAppTreeSignature,raw.className,raw.nativeTreePath));
  }
  return new Row(item,flat);
 }
 static Frame frame(List<Node> nodes,int display,String gen,boolean truncated){return new Frame(id(++seq),P,7,display,gen,1,true,truncated,nodes);}
 static Frame listing(Row...rows){
  List<Node> n=new ArrayList<Node>();
  n.add(node("n0","所有笔记","所有笔记","title_text",new int[]{0,0,300,80},false,false,false,ObservedChildText.notApplicable(),hash("header"),"android.widget.TextView","0/1"));
  n.add(node("n1","","","view_pager2",new int[]{0,80,1000,2000},false,false,true,ObservedChildText.notApplicable(),hash("pager"),"androidx.viewpager.widget.ViewPager","0/0"));
  for(Row r:rows){n.add(r.item);n.addAll(r.flat);}return frame(n,9,GEN,false);
 }
 static Frame editor(String title){return frame(Arrays.asList(
  node("n0",title,title,"title",new int[]{0,0,900,80},false,true,false,ObservedChildText.notApplicable(),hash("editor title"),"android.widget.TextView","0/1"),
  node("n1","NoteEditor","NoteEditor","",new int[]{0,80,1000,2000},false,false,true,ObservedChildText.notApplicable(),hash("editor context"),"android.webkit.WebView","0/2"),
  node("n2",BODY,BODY,"",new int[]{10,100,800,1000},true,true,false,ObservedChildText.notApplicable(),hash("editor text"),"android.widget.EditText","0/2/0")),9,GEN,false);}
 static ActionDecision action(Frame f,String tool,String node,String label)throws Exception{
  String s="\"action\":"+JSONObject.quote(tool)+",\"observation_id\":"+JSONObject.quote(f.observationId)+",";
  if("notes.create".equals(tool))s+="\"app_label\":\"Moto 笔记\",\"package\":"+JSONObject.quote(P)+",\"text\":"+JSONObject.quote(BODY);
  else{s+="\"package\":"+JSONObject.quote(P);if("click".equals(tool))s+=",\"node_label\":"+JSONObject.quote(label)+",\"node_id\":"+JSONObject.quote(node);}
  return ActionDecision.parse("{"+s+"}",ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
 }
 static Map<String,Object> fixed(TaskCompletionGate g,Frame b)throws Exception{
  FixedIntentAttemptGuard guard=new FixedIntentAttemptGuard(g.taskId,v->{});
  FixedIntentTarget target=new FixedIntentTarget("notes.create","Moto 笔记",10382,null);
  FixedIntentAttemptGuard.Attempt a=guard.consume(new FixedIntentAttemptGuard.Binding(g.taskId,RUN,b.observationId,b.packageName,b.windowId,b.displayId,b.backgroundGeneration,target,BODY,g.contract.title));
  guard.entering(a);return guard.finished(a,true);
 }
 static Frame create(TaskCompletionGate g,Frame b)throws Exception{
  Frame a=editor(TITLE);g.action(1,RUN,action(b,"notes.create",null,null),true,true,false,b,a,fixed(g,b));return a;
 }
 static boolean launched(TaskCompletionGate g,Frame f){return Boolean.TRUE.equals(g.prompt(f).get("notes_launch_observed"));}
 static void collision(Frame b,String why)throws Exception{
  TaskCompletionGate g=gate();Frame e=create(g,b);check(!launched(g,e),why+": launch unresolved");
  check(Boolean.TRUE.equals(g.prompt(e).get("prior_visible_body_collision")),why+": collision retained");check(!g.verified(e),why+": no completion");
 }
 public static void main(String[] args)throws Exception{
  test("known_other_title_advances_only_create",()->{
   TaskCompletionGate g=gate();Frame e=create(g,listing(row(0,OLD,BODY,"normal")));
   check(launched(g,e)&&g.notesPhase(e).editorObserved&&g.notesPhase(e).currentTitle,"real title/body editor proof");
   check("leave_created_editor".equals(new NotesTaskPhaseGuard(TASK,TaskAuthorization.parse(owner())).prepare(g,e).phase),"navigation phase available");
   check(!g.verified(e),"create is not save/reopen");check(Boolean.FALSE.equals(g.prompt(e).get("prior_visible_body_collision")),"only this body collision resolved");
   check(g.evidence(e).get("proofs").toString().contains("prior_same_body_items_have_other_titles"),"before proof retained");
   check(Boolean.FALSE.equals(g.evidence(e).get("unobserved_prior_notes_known")),"no unobserved note absence claim");
  });
  test("unique_pair_among_same_body_rows",()->{
   Frame f=listing(row(0,OLD,BODY,"normal"),row(1,TITLE,BODY,"normal"));
   check(!NotesCompletionEvidence.list(f,BODY).matched,"unnamed remains ambiguous");
   NotesCompletionEvidence.NamedListEvidence n=NotesCompletionEvidence.namedList(f,BODY,TITLE,installed());
   check(n.list.matched&&"n11".equals(n.list.item.nodeId)&&n.bodyCandidates==2&&n.pairCandidates==1,"same-item unique pair");
   check(NotesTitleEvidence.list(f,BODY,TITLE,installed()).matched,"title provider uses same pair");
  });
  test("existing_pair_collision",()->collision(listing(row(0,TITLE,BODY,"normal")),"existing pair"));
  test("duplicate_pairs",()->{
   Frame f=listing(row(0,TITLE,BODY,"normal"),row(1,TITLE,BODY,"normal"));
   check(!NotesCompletionEvidence.namedList(f,BODY,TITLE,installed()).list.matched,"duplicate pair cannot select");collision(f,"duplicate pair");
  });
  for(String mode:Arrays.asList("no_title","description","duplicate_title","truncated","incomplete","bad_binding","duplicate_path","invalid_source_hash","missing_title_raw","wrong_title_raw","duplicate_title_position"))
   test("unknown_"+mode,()->{
    Frame f=listing(row(0,TITLE,BODY,"normal"),row(1,OLD,BODY,mode));
    NotesCompletionEvidence.NamedListEvidence n=NotesCompletionEvidence.namedList(f,BODY,TITLE,installed());
    check(!n.list.matched&&!n.differentKnownTitlesOnly(),"unknown item cannot disappear");
    collision(listing(row(0,OLD,BODY,"normal"),row(1,OLD+"二",BODY,mode)),mode);
   });
  test("only_unknown_row_blocks",()->collision(listing(row(0,OLD,BODY,"truncated")),"only unknown"));
  test("UI_ellipsis_summary_cannot_exclude",()->{
   Frame f=listing(row(0,TITLE,BODY,"normal"),row(1,OLD,"两条笔记…","normal"));
   check(!NotesCompletionEvidence.namedList(f,BODY,TITLE,installed()).list.matched,"UI clipping is not a different complete body");
  });
  test("UI_ellipsis_title_cannot_clear",()->collision(listing(row(0,"独立标…",BODY,"normal")),"ellipsis title"));
  test("unobserved_different_summary_cannot_exclude",()->{
   Frame f=listing(row(0,TITLE,BODY,"normal"),row(1,OLD,"确实不同正文","missing_summary_raw"));
   check(!NotesCompletionEvidence.namedList(f,BODY,TITLE,installed()).list.matched,"different digest needs raw same-item descendant");
  });
  test("complete_different_body_excluded",()->check(NotesCompletionEvidence.namedList(listing(row(0,TITLE,BODY,"normal"),row(1,TITLE,"确实不同正文","normal")),BODY,TITLE,installed()).list.matched,"complete independent body exclusion"));
  test("cross_item_title_body_not_joined",()->check(!NotesCompletionEvidence.namedList(listing(row(0,TITLE,"确实不同正文","normal"),row(1,OLD,BODY,"normal")),BODY,TITLE,installed()).list.matched,"no cross-item join"));
  test("prior_editor_body_collision_unchanged",()->collision(editor(OLD),"prior editor"));
  test("unknown_installed_adapter",()->{
   TaskCompletionGate g=new TaskCompletionGate(TASK,owner(),TaskAuthorization.parse(owner()));
   g.bindInstalled(new NotesCompletionEvidence.Installed(P,10382,Collections.singletonMap("base",hash("unknown APK"))));
   Frame e=create(g,listing(row(0,OLD,BODY,"normal")));check(!launched(g,e),"known adapter required");
  });
  test("truncated_frame",()->{Frame f=listing(row(0,TITLE,BODY,"normal"));check(!NotesCompletionEvidence.namedList(frame(f.nodes,9,GEN,true),BODY,TITLE,installed()).list.matched,"complete observed frame required");});
  test("unnamed_contract_unchanged",()->{
   TaskCompletionGate g=new TaskCompletionGate(TASK,unnamed(),TaskAuthorization.parse(unnamed()));g.bindInstalled(installed());
   Frame e=create(g,listing(row(0,OLD,BODY,"normal")));check(!launched(g,e),"unnamed prior body collision retained");
   check(!NotesCompletionEvidence.list(listing(row(0,OLD,BODY,"normal"),row(1,TITLE,BODY,"normal")),BODY).matched,"body uniqueness unchanged");
  });
  test("full_synthetic_model_create_back_pair_click_reopen",()->{
   TaskCompletionGate g=gate();Frame e=create(g,listing(row(0,OLD,BODY,"normal")));
   Frame l=listing(row(0,OLD,BODY,"normal"),row(1,TITLE,BODY,"normal")),r=editor(TITLE);
   g.action(2,id(902),action(e,"back",null,null),true,true,false,e,l,null);
   check(g.notesPhase(l).listObserved&&"n11".equals(g.notesPhase(l).currentListItem),"same pair saved list");check(!g.verified(l),"list is not final completion");
   NotesCompletionEvidence.Item item=NotesCompletionEvidence.namedList(l,BODY,TITLE,installed()).list.item;
   g.action(3,id(903),action(l,"click",item.nodeId,item.label),true,true,false,l,r,null);check(g.verified(r),"complete synthetic action chain");
  });
  for(String mode:Arrays.asList("wrong_id","wrong_label","not_dispatched","stale","wrong_reopen_title","observation_only","foreign_display","foreign_generation"))test("reopen_"+mode,()->{
   TaskCompletionGate g=gate();Frame e=create(g,listing(row(0,OLD,BODY,"normal")));
   Frame l=listing(row(0,OLD,BODY,"normal"),row(1,TITLE,BODY,"normal"));g.action(2,id(902),action(e,"back",null,null),true,true,false,e,l,null);
   Frame r=editor("wrong_reopen_title".equals(mode)?OLD:TITLE);
   if("foreign_display".equals(mode))r=frame(r.nodes,10,GEN,false);
   if("foreign_generation".equals(mode))r=frame(r.nodes,9,"22222222-2222-3333-4444-555555555555",false);
   NotesCompletionEvidence.Item item=NotesCompletionEvidence.namedList(l,BODY,TITLE,installed()).list.item;
   if("observation_only".equals(mode))g.observed(r);else g.action(3,id(903),action(l,"click","wrong_id".equals(mode)?"n10":item.nodeId,"wrong_label".equals(mode)?"别的笔记":item.label),true,!"not_dispatched".equals(mode),"stale".equals(mode),l,r,null);
   check(!g.verified(r),"incomplete/foreign chain cannot verify");
  });
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.notes-pair-host.v1");report.put("passed",true);report.put("cases",cases);report.put("case_count",cases.size());report.put("assertions",assertions);
  report.put("synthetic_observations",true);report.put("phone_operations",0);report.put("native_model_executed",false);report.put("business_verified_on_phone",false);
  Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(cases.size()+" cases; "+assertions+" assertions; real collector/provider/gate, synthetic observations");
 }
}
