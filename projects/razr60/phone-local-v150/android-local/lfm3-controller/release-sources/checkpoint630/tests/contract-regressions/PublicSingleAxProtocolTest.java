package org.trillionnium.hepta.local;
import java.io.File;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;import java.util.regex.*;import org.json.*;
/** Actual complete JAR; synthetic AX/status fixtures. No phone, model sampling or business claim. */
public final class PublicSingleAxProtocolTest {
 static int checks;static final JSONArray cases=new JSONArray();
 static final String TASK="11111111111111111111111111111111",OBS="22222222222222222222222222222222",NEXT="33333333333333333333333333333333";
 static final String PKG="com.philkes.notallyx",OWNER="在NotallyX里读取当前页面一段已经显示的文字。";
 interface Case {void run()throws Exception;}
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static void one(String name,Case c)throws Exception{int before=checks;JSONObject r=new JSONObject().put("name",name);try{c.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false).put("error",e.toString());}cases.put(r.put("checks",checks-before));}
 static void rejects(Case c)throws Exception{boolean no=false;try{c.run();}catch(Exception e){no=true;}check(no,"closed refusal");}
 static JSONObject node(String id,String path,String text,String description)throws Exception{return new JSONObject().put("id",id).put("path",path).put("parent","0".equals(path)?"":"n0").put("window",7).put("visible",true).put("password",false).put("text",text).put("description",description).put("enabled",true).put("class","android.widget.TextView").put("resource",PKG+":id/text").put("children",0).put("bounds",new JSONArray(Arrays.asList(10,20,100,60)));}
 static JSONObject decision(String status,String summary)throws Exception{return new JSONObject().put("reason","读取原文").put("action","done").put("observation_id",OBS).put("package",PKG).put("status",status).put("summary",summary);}
 static ActionDecision parse(JSONObject j)throws Exception{return ActionDecision.parse(j.toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA);}

 static JSONObject branch(JSONArray a,String status)throws Exception{JSONObject found=null;for(int i=0;i<a.length();i++){
  JSONObject b=a.getJSONObject(i),p=b.getJSONObject("properties");
  if("done".equals(p.getJSONObject("action").getString("const"))&&status.equals(p.getJSONObject("status").optString("const"))){check(found==null,"unique status");found=b;}}
  check(found!=null,"status branch exists");return found;
 }
 static List<String> gbnf(String text)throws Exception{
  String prefix="single-ax-summary ::= ";int i=text.indexOf(prefix);check(i>=0&&i==text.lastIndexOf(prefix),"one finite rule");
  String body=text.substring(i+prefix.length(),text.indexOf('\n',i));Matcher m=Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"").matcher(body);
  List<String> out=new ArrayList<>();int p=0;while(m.find()){check(body.substring(p,m.start()).equals(out.isEmpty()?"":" | "),"literal alternatives");
   String wire=new JSONArray("["+m.group()+"]").getString(0);out.add(new JSONArray("["+wire+"]").getString(0));p=m.end();}
  check(p==body.length()&&!out.isEmpty(),"complete literal parse");return out;
 }
 public static void main(String[] args)throws Exception{
  String expected=new File(args[0]).toURI().toString();JSONObject locations=new JSONObject();
  for(Class<?> c:new Class<?>[]{GeneralAppPageReadResult.class,GeneralAppPageReadResult.Offer.class,DecisionGrammar.class,LiteRtDecisionSchema.class,
    GeneralLfmToolProtocol.class,Qwen35CompactDecision.class,ActionDecision.class,GeneralAppObservation.class,GeneralAppSession.class}){
   String actual=c.getProtectionDomain().getCodeSource().getLocation().toString();check(expected.equals(actual),"actual complete JAR "+c);locations.put(c.getName(),actual);}
  TaskAuthorization a=TaskAuthorization.parseForGeneralApp(OWNER);TaskAuthorization.Frame frame=a.bind(TASK).frame();
  JSONArray rows=new JSONArray().put(node("n0","0","",""));String[] values={"7","引号\"反斜杠\\换行\n/","emoji 🧪\u2028\u2029","e\u0301","é","<tool_call> 不执行"};
  for(int i=0;i<values.length;i++)rows.put(node("n"+(i+1),"0/"+i,values[i],""));
  Map<String,GeneralAppPageReadResult.Choice> offered=GeneralAppPageReadResult.choices(OBS,7,rows);check(offered.size()==values.length,"whole unique fields");
  GeneralAppPageReadResult.Choice first=offered.values().iterator().next();List<String> keys=new ArrayList<>(offered.keySet());
  DecisionGrammar old=GeneralAppPageReadResult.grammar(OBS,PKG,frame),g=GeneralAppPageReadResult.closedGrammar(OBS,PKG,frame,offered);
  JSONObject sdk=new JSONObject(g.liteRtJsonSchema());
  one("same_owner_read_only_domain",()->{check(g.authorization==old.authorization&&g.actions.equals(old.actions)&&g.doneStatuses.equals(old.doneStatuses)&&!g.successAllowed,"same authority");check(g.targets.labels.isEmpty()&&g.scrollDirections.isEmpty(),"no input targets");});
  one("GBNF_exact_Unicode_choices",()->check(gbnf(g.text).equals(keys),"actual literal decoding equals exact choices"));
  one("LiteRT_same_closed_choices_and_free_failure",()->{JSONArray bs=sdk.getJSONArray("anyOf");check(bs.length()==3,"wait plus split done");
   JSONObject partial=branch(bs,"partial"),failure=branch(bs,"failure");
   check(partial.getJSONObject("properties").getJSONObject("summary").getJSONArray("enum").toString().equals(new JSONArray(keys).toString()),"same enum");
   check(!failure.getJSONObject("properties").getJSONObject("summary").has("enum"),"failure remains free");
   check(!partial.getBoolean("additionalProperties")&&!failure.getBoolean("additionalProperties"),"closed shape");LiteRtDecisionSchema.provePairwiseDisjoint(bs);check(true,"production disjoint proof");});
  for(GeneralAppPageReadResult.Choice c:offered.values())one("canonical_"+c.node,()->check(GeneralAppPageReadResult.selected(parse(decision("partial",c.canonical)),g,offered)==c,"actual post-parse accepted exact choice"));
  String[] bad={first.value,first.canonical+"]\"",first.canonical+" "," "+first.canonical,first.canonical.substring(0,first.canonical.length()-1),
    first.canonical.replace(OBS,NEXT),first.canonical.replace("\"window_id\":7","\"window_id\":8"),first.canonical.replace("\"n1\"","\"n9\""),"无法读取"};
  for(int i=0;i<bad.length;i++){final String s=bad[i];one("nonchoice_partial_"+i,()->{check(GeneralAppPageReadResult.selected(parse(decision("partial",s)),old,offered)==null,"previous partial was unverified");rejects(()->GeneralAppPageReadResult.selected(parse(decision("partial",s)),g,offered));});}
  for(String s:new String[]{"无法安全读取",first.canonical,first.canonical+"]\""})one("failure_"+cases.length(),()->check(GeneralAppPageReadResult.selected(parse(decision("failure",s)),g,offered)==null,"failure remains honest, not proof"));
  for(int ms:new int[]{100,2000})one("wait_"+ms,()->{JSONObject d=new JSONObject().put("reason","等待").put("action","wait").put("observation_id",OBS).put("package",PKG).put("duration_ms",ms);check(GeneralAppPageReadResult.selected(parse(d),g,offered)==null,"wait preserved");});
  one("success_remains_forbidden",()->rejects(()->GeneralAppPageReadResult.selected(parse(decision("success",first.canonical)),g,offered)));
  for(String k:new String[]{"observation_id","package"})one("foreign_"+k,()->rejects(()->GeneralAppPageReadResult.selected(parse(decision("partial",first.canonical).put(k,k.equals("package")?"com.other.app":NEXT)),g,offered)));
  one("empty_null_foreign_offers",()->{rejects(()->GeneralAppPageReadResult.closedGrammar(OBS,PKG,frame,Collections.emptyMap()));rejects(()->GeneralAppPageReadResult.closedGrammar(OBS,PKG,frame,null));rejects(()->GeneralAppPageReadResult.closedGrammar(NEXT,PKG,frame,offered));});
  one("map_key_cannot_alias_choice",()->{Map<String,GeneralAppPageReadResult.Choice> m=new LinkedHashMap<>();m.put("foreign",first);rejects(()->GeneralAppPageReadResult.closedGrammar(OBS,PKG,frame,m));});
  one("immutable_list_and_no_reclose",()->{List<String> input=new ArrayList<>(keys);DecisionGrammar c=old.forSingleAxReadSummaries(input);input.clear();check(c.singleAxReadPartialSummaries().equals(keys),"actual copy");rejects(()->c.singleAxReadPartialSummaries().add("foreign"));rejects(()->g.forSingleAxReadSummaries(keys));});
  one("duplicate_overcount_overlong",()->{rejects(()->old.forSingleAxReadSummaries(Arrays.asList(first.canonical,first.canonical)));List<String> many=new ArrayList<>();for(int i=0;i<17;i++)many.add("choice"+i);rejects(()->old.forSingleAxReadSummaries(many));rejects(()->old.forSingleAxReadSummaries(Collections.singletonList(String.join("",Collections.nCopies(1025,"x")))));});
  one("SDK_overlapping_status_refused",()->{JSONArray bs=new JSONArray(sdk.getJSONArray("anyOf").toString());branch(bs,"failure").getJSONObject("properties").getJSONObject("status").put("const","partial");rejects(()->LiteRtDecisionSchema.provePairwiseDisjoint(bs));});
  one("SDK_missing_required_status_refused",()->{JSONArray bs=new JSONArray(sdk.getJSONArray("anyOf").toString());branch(bs,"partial").put("required",new JSONArray(Arrays.asList("reason","action","observation_id","package","summary")));rejects(()->LiteRtDecisionSchema.provePairwiseDisjoint(bs));});
  int passed=0;for(int i=0;i<cases.length();i++)if(cases.getJSONObject(i).getBoolean("passed"))passed++;
  JSONObject result=new JSONObject().put("schema","hepta.public541.single-ax-contract-test.v1").put("passed",passed==cases.length()).put("cases",cases).put("checks",checks)
    .put("case_count",cases.length()).put("passed_count",passed).put("code_sources",locations).put("production_jar",args[0]).put("phone_operations",0)
    .put("model_sampling_executed",false).put("synthetic_AX_and_status",true).put("synthetic_only",true)
    .put("GBNF_literal_strings",new JSONArray(keys)).put("LiteRT_schema",sdk);
  Files.write(new File(args[1]).toPath(),result.toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
  System.out.println(new JSONObject().put("passed",passed==cases.length()).put("cases",cases.length()).put("checks",checks).put("phone_operations",0));
  if(passed!=cases.length())throw new AssertionError("canonical cases failed");
 }
}
