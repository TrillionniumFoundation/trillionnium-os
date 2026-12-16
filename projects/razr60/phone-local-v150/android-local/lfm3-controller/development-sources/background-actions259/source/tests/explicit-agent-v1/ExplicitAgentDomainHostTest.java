package org.trillionnium.hepta.local;

import java.io.File;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitReadTaskIntent;
import org.trillionnium.hepta.background.ExplicitReadTaskResult;

/** Actual new parser/grammar/dispatch predicate and result consumer; AX facts
 * are explicitly HOST-authored, never described as a real Android graph. */
public final class ExplicitAgentDomainHostTest {
    static int cases,assertions;static final String OBS=repeat('a',32),TASK=repeat('b',32),PKG="com.zui.filemanager";
    interface Work{void run()throws Exception;}
    static String repeat(char c,int n){char[] chars=new char[n];Arrays.fill(chars,c);return new String(chars);}
    static void yes(boolean b){assertions++;if(!b)throw new AssertionError();}
    static void reject(Work w)throws Exception{cases++;try{w.run();throw new AssertionError("unexpected admission");}catch(IllegalArgumentException|IllegalStateException|java.io.IOException|ActionDecision.InvalidActionException expected){assertions++;}}
    static DecisionGrammar grammar(ExplicitReadTaskIntent intent,boolean verified)throws Exception{
        Map<String,String> labels=new TreeMap<>();labels.put("n1","搜索");labels.put("n2","搜索文件");labels.put("n3","Scrollable AX: androidx.recyclerview");
        return DecisionGrammar.createExplicitRead(OBS,PKG,Collections.singleton("n1"),Collections.singleton("n2"),
                Collections.singletonMap("n3",ObservedScrollActions.observed(Arrays.asList("forward","backward"))),
                ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,OBS,PKG,labels),
                ObservedAppLabels.create(ObservedAppLabels.SCHEMA,OBS,PKG,Collections.<String,String>emptyMap()),
                TaskAuthorization.parse(intent.owner).bind(TASK).frame(),Collections.singletonMap("n2",intent.literal),true,verified);
    }
    static JSONObject action(String verb)throws Exception{return new JSONObject().put("reason","Use current observed target").put("action",verb).put("observation_id",OBS).put("package",PKG);}
    static ActionDecision parse(JSONObject a)throws Exception{return ActionDecision.parse(a.toString(),ActionDecision.EXPLICIT_READ_ACTION_SCHEMA);}
    static JSONObject row(String id,String parent,String text,String resource,String clazz,boolean edit,boolean click,boolean heading,boolean collection)throws Exception{
        return new JSONObject().put("id",id).put("parent",parent).put("text",text).put("description","").put("resource",resource).put("class",clazz)
                .put("visible",true).put("editable",edit).put("clickable",click).put("heading",heading).put("collection",collection);
    }
    static JSONArray search(String container)throws Exception{return new JSONArray()
            .put(row("n1","","","root","android.widget.FrameLayout",false,false,false,false))
            .put(row("n2","n1","报告","search_query","android.widget.EditText",true,false,false,false))
            .put(row("n3","n1","",container,"androidx.recyclerview.widget.RecyclerView",false,false,false,true))
            .put(row("n4","n3","年度报告.pdf","filename","android.widget.TextView",false,true,false,false));}
    static boolean result(ExplicitReadTaskIntent goal,JSONArray graph,boolean changed,boolean typed)throws Exception{
        return ExplicitReadTaskResult.verify(goal,graph,true,typed,repeat('c',64),repeat(changed?'d':'c',64)).getBoolean("verified");
    }
    public static void main(String[] args)throws Exception{
        ExplicitReadTaskIntent intent=ExplicitReadTaskIntent.parse("搜索“报告”文件");cases++;yes(intent.kind.equals("search"));yes(intent.literal.equals("报告"));
        cases++;yes(ExplicitReadTaskIntent.parse("浏览“下载”文件夹").kind.equals("browse"));
        reject(()->ExplicitReadTaskIntent.parse("打开“报告.pdf”"));reject(()->ExplicitReadTaskIntent.parse("搜索“报告”并发送给别人"));
        reject(()->ExplicitReadTaskIntent.parse("购买“机票”"));reject(()->ExplicitReadTaskIntent.parse("浏览“删除”文件夹"));
        DecisionGrammar grammar=grammar(intent,false);cases++;yes(grammar.schema.equals(ActionDecision.EXPLICIT_READ_ACTION_SCHEMA));
        yes(!grammar.actions.contains("home")&&!grammar.actions.contains("open")&&!grammar.actions.contains("submit"));
        yes(grammar.text.contains("报告")&&!grammar.doneStatuses.contains("success"));
        JSONObject click=action("click").put("node_id","n1").put("node_label","搜索");
        cases++;ExplicitAgentObservation.requireDecisionDomain(parse(click),grammar,intent);assertions++;
        JSONObject type=action("type").put("node_id","n2").put("node_label","搜索文件").put("text","报告");
        cases++;ExplicitAgentObservation.requireDecisionDomain(parse(type),grammar,intent);assertions++;
        reject(()->ExplicitAgentObservation.requireDecisionDomain(parse(new JSONObject(type.toString()).put("text","转账")),grammar,intent));
        reject(()->ExplicitAgentObservation.requireDecisionDomain(parse(new JSONObject(click.toString()).put("node_label","付款")),grammar,intent));
        reject(()->ExplicitAgentObservation.requireDecisionDomain(parse(new JSONObject(click.toString()).put("observation_id",repeat('e',32))),grammar,intent));
        reject(()->ExplicitAgentObservation.requireDecisionDomain(ActionDecision.parse(click.toString()),grammar,intent));
        reject(()->parse(action("click").put("x",500).put("y",500)));
        for(String tool:Arrays.asList("home","open","submit","find_app","notes.create","web.search"))reject(()->parse(action(tool)));
        JSONObject scroll=action("scroll").put("node_id","n3").put("node_label",grammar.targets.labels.get("n3")).put("direction","forward");
        cases++;ExplicitAgentObservation.requireDecisionDomain(parse(scroll),grammar,intent);assertions++;
        reject(()->ExplicitAgentObservation.requireDecisionDomain(parse(new JSONObject(scroll.toString()).put("direction","left")),grammar,intent));
        reject(()->ExplicitAgentObservation.requireDecisionDomain(parse(action("done").put("status","success").put("summary","Done")),grammar,intent));
        cases++;ExplicitAgentObservation.requireDecisionDomain(parse(action("done").put("status","partial").put("summary","Current state only")),grammar,intent);assertions++;
        cases++;yes(result(intent,search("search_results"),true,true));
        cases++;yes(!result(intent,search("search_suggestion"),true,true));
        cases++;yes(!result(intent,search("search_results_history"),true,true));
        cases++;yes(!result(intent,search("generic_list"),true,true));
        cases++;yes(!result(intent,search("search_results"),false,true));
        cases++;yes(!result(intent,search("search_results"),true,false));
        JSONArray empty=search("empty_result");empty.getJSONObject(3).put("text","未找到文件");cases++;yes(result(intent,empty,true,true));
        JSONArray browse=new JSONArray().put(row("n1","","","root","FrameLayout",false,false,false,false))
                .put(row("n2","n1","下载","toolbar_title","TextView",false,false,true,false))
                .put(row("n3","n1","","file_list","RecyclerView",false,false,false,true));
        ExplicitReadTaskIntent folder=ExplicitReadTaskIntent.parse("浏览“下载”文件夹");cases++;yes(result(folder,browse,true,false));
        JSONArray tile=new JSONArray(browse.toString());tile.getJSONObject(0).put("clickable",true);cases++;yes(!result(folder,tile,true,false));
        JSONArray preview=new JSONArray(browse.toString());preview.getJSONObject(2).put("collection",false).put("class","ImageView");cases++;yes(!result(folder,preview,true,false));
        reject(()->result(folder,new JSONArray(browse.toString()).put(new JSONObject(browse.getJSONObject(1).toString())),true,false));
        JSONArray badParent=new JSONArray(browse.toString());badParent.getJSONObject(1).put("parent","n99");reject(()->result(folder,badParent,true,false));
        // Independent actual legacy parser comparison, not copied expected values.
        URLClassLoader old=new URLClassLoader(new URL[]{new File(args[0]).toURI().toURL()},null);
        Class<?> oldParser=old.loadClass("org.trillionnium.hepta.local.ActionDecision");
        for(JSONObject original:Arrays.asList(click,type,scroll,action("back"),action("wait").put("duration_ms",200),action("done").put("status","partial").put("summary","Observed"))){
            Object legacy=oldParser.getMethod("parse",String.class).invoke(null,original.toString());ActionDecision current=ActionDecision.parse(original.toString());cases++;
            for(Field f:ActionDecision.class.getFields())if(!java.lang.reflect.Modifier.isStatic(f.getModifiers()))yes(java.util.Objects.equals(f.get(current),oldParser.getField(f.getName()).get(legacy)));
        }
        old.close();System.out.println(new JSONObject().put("schema","hepta.explicit-agent.domain-host.v1").put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("actual_production_predicates",true).put("ax_fixtures_host_authored",true).put("android_io_executed",false).put("local_model_executed",false).put("phone_operations",0));
    }
}
