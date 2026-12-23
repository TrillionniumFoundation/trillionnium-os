package org.trillionnium.hepta.local;
import java.io.*;import java.lang.reflect.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;import org.json.*;
/** Actual production grammar serialization and strict parser. Metadata-only constructors
 * never enter live Request factories; native tests consume the exact exported bytes. */
public final class PublicMiniGrammarTest {
 static int checks;static JSONArray rows=new JSONArray();static Path out;
 static void check(boolean x,String s){checks++;if(!x)throw new AssertionError(s);}
 static Object blank(Class<?> c)throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
 static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
 static String repeat(String s,int n){return String.join("",Collections.nCopies(n,s));}
 static String wire(String t,String b){return "{\"tool\":\"write_note\",\"title\":"+DecisionGrammar.jsonText(t)+",\"content\":"+DecisionGrammar.jsonText(b)+"}";}
 static DecisionGrammar note(String t,String b,boolean spans)throws Exception{
  LiteRtInferenceAdapter.NoteFields.requireExpected(t,b);
  Object r=blank(GeneralAppMobiNoteProposal.Request.class);set(r,"observationId",repeat("a",32));set(r,"expectedTitle",t);set(r,"expectedContent",b);set(r,"ownerFieldSourcesJson",spans?"{}":null);
  byte[] metadataOwner="grammar metadata fixture".getBytes(StandardCharsets.UTF_8);
  set(r,"originalTask",new LocalInference.CurrentTask(repeat("b",32),NotallyWriteWorkflow.hash("grammar metadata fixture"),"generation","com.philkes.notallyx",230,100000,metadataOwner,()->{}));
  Constructor<DecisionGrammar> c=DecisionGrammar.class.getDeclaredConstructor(GeneralAppMobiNoteProposal.Request.class,TaskAuthorization.Frame.class);c.setAccessible(true);return c.newInstance(r,null);
 }
 static void export(String name,DecisionGrammar g,String expected,JSONArray negative)throws Exception{
  Path p=out.resolve(name+".gbnf");Files.write(p,g.text.getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
  check(g.sha256.equals(NotallyWriteWorkflow.hash(g.text)),"grammar hash");
  JSONObject row=new JSONObject().put("name",name).put("grammar",p.toString()).put("grammar_sha256",g.sha256).put("expected",expected==null?JSONObject.NULL:expected).put("negative",negative);
  rows.put(row);
 }
 public static void main(String[] a)throws Exception{
  out=Paths.get(a[1]);Files.createDirectory(out);String expectedJar=new File(a[0]).getCanonicalPath();
  for(Class<?> c:new Class<?>[]{DecisionGrammar.class,GeneralAppMobiNoteProposal.class,LiteRtInferenceAdapter.class,GeneralAppPageReadResult.class,GeneralAppTextContract.class})check(new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath().equals(expectedJar),"complete JAR, no production overlay");
  String task="在 Notally 新建一条备忘录，标题为“公开测试”，正文为“本地工具输出协议测试。”保存后重新打开，核对标题和正文。只创建这条测试备忘录，不修改已有笔记。";
  GeneralAppNoteFields.Fields fields=GeneralAppNoteFields.parse(task);
  String fenced="```json\n"+wire(fields.title,fields.body)+"\n```";boolean refused=false;try{GeneralAppMobiNoteProposal.parseForOwner(task,fenced);}catch(Exception e){refused=true;}check(refused,"fenced output remains rejected");
  check(GeneralAppMobiNoteProposal.parseForOwner(task,wire(fields.title,fields.body)).title.equals(fields.title),"exact owner pure JSON accepted");
  String[][] pairs={{fields.title,fields.body},{"引号\"斜杠/反斜杠\\","换行\n制表\t回车\r退格\b换页\f"},{"中文 🧪 e\u0301 é","分隔\u2028段落\u2029 保留🧪"},{repeat("T",120),repeat("C",1024)},{repeat("界",120),repeat("语",1024)}};
  for(int i=0;i<pairs.length;i++){
   String t=pairs[i][0],b=pairs[i][1],w=wire(t,b);DecisionGrammar g=note(t,b,false),spans=note(t,b,true);
   check(g.text.equals(spans.text),"same exact fields for legacy and spans");check(!g.successAllowed&&g.actions.equals(Collections.singletonList("write_note"))&&g.targets.labels.isEmpty(),"proposal only");
   LiteRtInferenceAdapter.NoteFields.parse(w,t,b);checks++;
   JSONArray bad=new JSONArray().put("```json\n"+w+"\n```").put(w+"{}").put(wire(t+"X",b)).put(wire(t,b+"X")).put(w.replace("write_note","delete_note")).put("         "+w);
   export("note-"+i,g,w,bad);
  }
  for(String[] bad:new String[][]{{repeat("T",121),"B"},{"T",repeat("B",1025)},{"T",repeat("B",2048)},{"", "B"},{"T",""}}){boolean no=false;try{note(bad[0],bad[1],false);}catch(Exception e){no=true;}check(no,"original NoteFields bound unchanged");}
  String obs=repeat("2",32),pkg="com.philkes.notallyx",readOwner="在NotallyX里读取当前页面一段已经显示的文字。";
  TaskAuthorization.Frame f=TaskAuthorization.parseForGeneralApp(readOwner).bind(repeat("1",32)).frame();
  DecisionGrammar generic=GeneralAppPageReadResult.grammar(obs,pkg,f);export("mini-single-ax-legacy",generic,null,new JSONArray());
  JSONArray nodes=new JSONArray().put(PublicSingleAxProtocolTest.node("n0","0","","")).put(PublicSingleAxProtocolTest.node("n1","0/0","7",""));
  Map<String,GeneralAppPageReadResult.Choice> choices=GeneralAppPageReadResult.choices(obs,7,nodes);DecisionGrammar closed=GeneralAppPageReadResult.closedGrammar(obs,pkg,f,choices);
  export("mini-single-ax-canonical",closed,null,new JSONArray());
  String ownerEdit="在Notally新建一条备忘录，标题为“A”，正文为“B”。";TaskAuthorization.Frame edit=TaskAuthorization.parseForGeneralApp(ownerEdit).bind(repeat("3",32)).frame();
  DecisionGrammar general=DecisionGrammar.createGeneralApp(obs,pkg,Collections.emptySet(),Collections.emptySet(),Collections.emptyMap(),ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,obs,pkg,Collections.emptyMap()),ObservedAppLabels.create(ObservedAppLabels.SCHEMA,obs,pkg,Collections.emptyMap()),edit,true);
  export("mini-general",general,null,new JSONArray());
  check(GeneralAppTextContract.TYPE_MAX_SCALARS==1024,"original General bound");
  JSONObject result=new JSONObject().put("passed",true).put("checks",checks).put("rows",rows).put("synthetic_serializer_boundary_cases",true).put("long_cases_are_not_live_owner_admission",true).put("phone_operations",0).put("model_executions",0);
  Files.write(out.resolve("FIXTURES.json"),result.toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);System.out.println(new JSONObject().put("passed",true).put("checks",checks).put("grammars",rows.length()));
 }
}
