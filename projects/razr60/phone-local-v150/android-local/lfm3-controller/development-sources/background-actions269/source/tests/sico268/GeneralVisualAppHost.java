package org.trillionnium.hepta.local;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.json.JSONObject;

/** HOST-only typed decisions, policy and pixel identity. Android screenshot and
 * touch effects are deliberately not emulated or claimed by these tests. */
public final class GeneralVisualAppHost {
    static int cases,assertions;
    interface Work {void run()throws Exception;}
    static void check(boolean value,String name){assertions++;if(!value)throw new AssertionError(name);}
    static void rejects(String name,Work work)throws Exception{
        boolean rejected=false;try{work.run();}catch(Exception expected){rejected=true;}check(rejected,name);
    }
    static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    static String hash(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    static final String OBS="30000000000000000000000000000003",PKG="com.example.shop";
    static final String TASK="10000000000000000000000000000001",RUN="20000000000000000000000000000002";
    static JSONObject point()throws Exception{return new JSONObject().put("reason","点击原图中的搜索入口").put("action","click")
            .put("observation_id",OBS).put("package",PKG).put("image_sha256",hash('1')).put("x",10).put("y",20);}
    static JSONObject node()throws Exception{return new JSONObject().put("reason","点击当前搜索入口").put("action","click")
            .put("observation_id",OBS).put("package",PKG).put("node_id","n0").put("node_label","搜索");}
    static ActionDecision decision(JSONObject v)throws Exception{return ActionDecision.parse(v.toString(),ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA);}
    static DecisionGrammar ax(String owner)throws Exception{
        return DecisionGrammar.createGeneralApp(OBS,PKG,Collections.singleton("n0"),Collections.<String>emptySet(),
                Collections.<String,ObservedScrollActions>emptyMap(),
                ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,OBS,PKG,Collections.singletonMap("n0","搜索")),
                ObservedAppLabels.create(ObservedAppLabels.SCHEMA,OBS,PKG,Collections.<String,String>emptyMap()),
                TaskAuthorization.parse(owner).bind(TASK).frame(),true);
    }
    public static void main(String[] args)throws Exception{
        test("v1 AX schema remains closed to coordinates",()->{
            ActionDecision old=ActionDecision.parse(node().toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA);
            check(!old.visualPoint()&&old.imageSha256==null&&"n0".equals(old.nodeId),"actual old node shape");
            rejects("v1 point",()->ActionDecision.parse(point().toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA));
            JSONObject mixed=node().put("image_sha256",hash('1')).put("x",10).put("y",20);
            rejects("v1 mixed",()->ActionDecision.parse(mixed.toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA));
            check(ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(ax("在当前应用点击搜索按钮").schema),"base factory remains v1");
        });
        test("v2 exact source and actual image geometry",()->{
            DecisionGrammar grammar=ax("在当前应用点击搜索按钮").forGeneralVisual(hash('1'),100,200);
            ActionDecision p=decision(point());grammar.requireVisualDecision(p);
            check(p.visualPoint()&&p.nodeId==null&&p.nodeLabel==null&&p.x==10&&p.y==20,"point has no invented AX node");
            check(grammar.actions.contains("click")&&grammar.visualWidth==100&&grammar.visualHeight==200,"real image domain");
            check(grammar.text.contains(hash('1'))&&grammar.text.contains("visual-ax-root")&&grammar.text.contains("visual-click"),"typed union retained");
            rejects("foreign image",()->grammar.requireVisualDecision(decision(point().put("image_sha256",hash('2')))));
            rejects("x edge outside",()->grammar.requireVisualDecision(decision(point().put("x",100))));
            rejects("y edge outside",()->grammar.requireVisualDecision(decision(point().put("y",200))));
            rejects("negative",()->decision(point().put("x",-1)));
            rejects("fractional",()->decision(point().put("x",10.5)));
            rejects("numeric string",()->decision(point().put("x","10")));
            rejects("missing source",()->{JSONObject v=point();v.remove("image_sha256");decision(v);});
            rejects("extra model label cannot grant",()->decision(point().put("label","搜索")));
            rejects("mixed node point",()->decision(point().put("node_id","n0").put("node_label","搜索")));
        });
        test("v2 preserves offered AX and original tool ceiling",()->{
            DecisionGrammar a=ax("在当前应用点击搜索按钮"),v=a.forGeneralVisual(hash('1'),100,200);
            ActionDecision n=decision(node());check(!n.visualPoint()&&v.targets.matches(OBS,PKG,n.nodeId,n.nodeLabel),"v2 AX still exact labels");
            check(v.targets==a.targets&&v.scrollDirections.equals(a.scrollDirections)&&v.authorization==a.authorization,"offered AX sets unchanged");
            DecisionGrammar denied=ax("仅允许等待、结束任务").forGeneralVisual(hash('1'),100,200);
            check(!denied.actions.contains("click")&&!denied.text.contains("visual-click"),"image does not grant denied tool");
            rejects("denied point",()->denied.requireVisualDecision(decision(point())));
            rejects("image cannot widen source protocol",()->v.forGeneralVisual(hash('2'),100,200));
            rejects("invalid hash",()->a.forGeneralVisual("label",100,200));
            rejects("oversize image",()->a.forGeneralVisual(hash('1'),8192,8192));
        });
        test("coordinate grammar admits exactly bounded decimal pixels",()->{
            for(int maximum:new int[]{0,1,9,10,99,100,1079,2399,8191}){
                String expression=DecisionGrammar.visualCoordinateRule(maximum);
                String regex=expression.replaceAll("\"([0-9]+)\"","$1").replace(" ","");
                Pattern p=Pattern.compile("^(?:"+regex+")$");
                for(int value:new int[]{0,Math.max(0,maximum-1),maximum,maximum+1,8192})
                    check(p.matcher(Integer.toString(value)).matches()==(value<=maximum),"bound "+maximum+" / "+value);
                check(!p.matcher("-1").matches()&&!p.matcher("00").matches()&&!p.matcher("01").matches()
                        &&!p.matcher("1.0").matches()&&!p.matcher(" 1").matches(),"closed integer syntax "+maximum);
            }
            rejects("negative maximum",()->DecisionGrammar.visualCoordinateRule(-1));
            rejects("too large maximum",()->DecisionGrammar.visualCoordinateRule(8192));
        });
        test("full decoded pixel identity detects every relevant change",()->{
            AtomicInteger checks=new AtomicInteger();int[] pixels={0xff010203,0xff112233,0x00123456,0x80112233};
            String actual=GeneralAppVisualPixels.sha(2,2,pixels,()->checks.incrementAndGet());
            check(actual.matches("[0-9a-f]{64}")&&checks.get()>0,"actual full pixel digest");
            check(actual.equals(GeneralAppVisualPixels.sha(2,2,pixels.clone(),()->{})),"same bytes same identity");
            int[] changed=pixels.clone();changed[3]^=1;
            check(!actual.equals(GeneralAppVisualPixels.sha(2,2,changed,()->{})),"one channel bit changes identity");
            changed=pixels.clone();changed[0]^=0x01000000;
            check(!actual.equals(GeneralAppVisualPixels.sha(2,2,changed,()->{})),"alpha changes identity");
            check(!actual.equals(GeneralAppVisualPixels.sha(1,4,pixels,()->{})),"same bytes different geometry");
            rejects("wrong pixel length",()->GeneralAppVisualPixels.sha(2,2,new int[3],()->{}));
            rejects("stop before digest",()->GeneralAppVisualPixels.sha(2,2,pixels,()->{throw new IllegalStateException("stop");}));
            AtomicInteger calls=new AtomicInteger();
            rejects("stop during digest",()->GeneralAppVisualPixels.sha(256,256,new int[65536],()->{
                if(calls.incrementAndGet()>1)throw new IllegalStateException("stop during");}));
            check(calls.get()==2,"cancellation checked inside scan");
        });
        test("actual OCR semantics preserve unknown and consequential review",()->{
            GeneralAppVisualSemantics.Box search=GeneralAppVisualSemantics.checkedBox("搜索",1,0,0,20,30,100,200);
            check(GeneralAppVisualSemantics.classify("点击搜索",PKG,Collections.singletonList(search),10,20)==GeneralAppActionPolicy.Verdict.ALLOW,
                    "ordinary actual OCR label");
            GeneralAppVisualSemantics.Box weak=GeneralAppVisualSemantics.checkedBox("搜索",0.94,0,0,20,30,100,200);
            check(GeneralAppVisualSemantics.classify("点击搜索",PKG,Collections.singletonList(weak),10,20)==GeneralAppActionPolicy.Verdict.CONFIRM,
                    "low confidence remains unknown");
            GeneralAppVisualSemantics.Box buy=GeneralAppVisualSemantics.checkedBox("确认订单",1,0,0,20,30,100,200);
            check(GeneralAppVisualSemantics.classify("下单购买",PKG,Arrays.asList(search,buy),10,20)==GeneralAppActionPolicy.Verdict.CONFIRM,
                    "mixed consequential text not erased");
            check(GeneralAppVisualSemantics.classify("点击搜索",PKG,Collections.singletonList(search),50,50)==GeneralAppActionPolicy.Verdict.CONFIRM,
                    "label outside actual point grants nothing");
            check(GeneralAppVisualSemantics.classify("点击搜索",PKG,Collections.<GeneralAppVisualSemantics.Box>emptyList(),10,20)==GeneralAppActionPolicy.Verdict.CONFIRM,
                    "empty OCR remains unknown");
            GeneralAppVisualSemantics.Box row=GeneralAppVisualSemantics.checkedBox("示例商品",1,0,0,20,30,100,200);
            check(GeneralAppVisualSemantics.classify("打开示例商品",PKG,Collections.singletonList(row),10,20)==GeneralAppActionPolicy.Verdict.CONFIRM,
                    "image text cannot invent AX collection row");
            check(GeneralAppVisualSemantics.classify("点击搜索","org.trillionnium.hepta.local",Collections.singletonList(search),10,20)==GeneralAppActionPolicy.Verdict.DENY,
                    "controller app remains denied");
            rejects("NaN",()->GeneralAppVisualSemantics.checkedBox("搜索",Double.NaN,0,0,20,30,100,200));
            rejects("out of image",()->GeneralAppVisualSemantics.checkedBox("搜索",1,0,0,101,30,100,200));
            rejects("reversed box",()->GeneralAppVisualSemantics.checkedBox("搜索",1,20,0,10,30,100,200));
        });
        test("history binds actual image receipt without inventing an AX node",()->{
            JSONObject observation=new JSONObject().put("schema","hepta.general-app-observation.v1").put("complete",true)
                    .put("task_id",TASK).put("owner_sha256",hash('a')).put("observation_id",OBS).put("generation","g")
                    .put("target_sha256",hash('b')).put("graph_sha256",hash('c')).put("window_set_sha256",hash('d'))
                    .put("started_elapsed_ms",1000).put("finished_elapsed_ms",1100).put("image_captured",true)
                    .put("visual_input",new JSONObject().put("observation_id",OBS).put("image_sha256",hash('1')));
            JSONObject returned=new JSONObject().put("schema","hepta.general-app-action-attempt.v1")
                    .put("action","click").put("accepted",true).put("task_id",TASK).put("owner_sha256",hash('a'))
                    .put("generation","g").put("target_sha256",hash('b')).put("model_run_id",RUN).put("observation_id",OBS)
                    .put("graph_sha256",hash('c')).put("dispatch_attempted",true).put("physical_input",false)
                    .put("node_id",JSONObject.NULL).put("node_path",JSONObject.NULL).put("image_sha256",hash('1'))
                    .put("x",10).put("y",20).put("input_route","general_app_visual_v8").put("finished_elapsed_ms",1500);
            GeneralAppActionHistory h=new GeneralAppActionHistory(TASK,hash('a'));
            h.record(1,observation,decision(point()),RUN,returned);JSONObject prompt=new JSONObject();h.appendPrompt(prompt,10000);
            check(prompt.getJSONObject("accepted_action_history").getInt("accepted_tools")==1,"accepted actual point retained");
            check(!prompt.getJSONObject("accepted_action_history").getBoolean("accepted_tool_return_is_business_success"),
                    "input acceptance is not business proof");
            JSONObject wrong=new JSONObject(observation.toString());wrong.getJSONObject("visual_input").put("image_sha256",hash('9'));
            rejects("foreign observation image",()->new GeneralAppActionHistory(TASK,hash('a')).record(1,wrong,decision(point()),RUN,returned));
            JSONObject moved=new JSONObject(returned.toString()).put("x",11);
            rejects("receipt point changed",()->new GeneralAppActionHistory(TASK,hash('a')).record(1,observation,decision(point()),RUN,moved));
            JSONObject physical=new JSONObject(returned.toString()).put("physical_input",true);
            rejects("physical input never history-authorized",()->new GeneralAppActionHistory(TASK,hash('a')).record(1,observation,decision(point()),RUN,physical));
        });
        test("exact confirmation includes image and point once",()->{
            ActionDecision first=decision(point()),otherImage=decision(point().put("image_sha256",hash('2'))),otherPoint=decision(point().put("x",11));
            check(!GeneralAppConfirmation.actionHash(first).equals(GeneralAppConfirmation.actionHash(otherImage)),"source image in action hash");
            check(!GeneralAppConfirmation.actionHash(first).equals(GeneralAppConfirmation.actionHash(otherPoint)),"point in action hash");
            GeneralAppConfirmation c=new GeneralAppConfirmation(TASK,"generation","target",OBS,"graph","window",RUN,first,"review",10000);
            check(c.decide(true,1000),"actual review approved once");
            check(!c.consume(TASK,"generation","target",OBS,"graph","window",RUN,otherImage,1500),"foreign image cannot consume");
            check(!c.consume(TASK,"generation","target",OBS,"graph","window",RUN,otherPoint,1500),"foreign point cannot consume");
            check(c.consume(TASK,"generation","target",OBS,"graph","window",RUN,first,1500),"same exact action consumes");
            check(!c.consume(TASK,"generation","target",OBS,"graph","window",RUN,first,1500),"cannot consume twice");
        });
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("scope","HOST decision/grammar/policy/pixel contracts; no Android effects").toString());
    }
}
