package org.trillionnium.hepta.local;

import android.graphics.Rect;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import sun.misc.Unsafe;

/** Host-only regression of the real production prompt renderers.
 * Fixtures are returned-tool facts and AX value objects; no phone, input,
 * model response, business completion, Android service or native runtime. */
public final class GeneralPromptBudget265Test {
    private static final String TASK="a".repeat(32),OWNER="b".repeat(64),
            TARGET="c".repeat(64),GRAPH="d".repeat(64),WINDOWS="e".repeat(64),
            PKG="org.example.fixture",GENERATION="fixture-generation";
    private static final Unsafe UNSAFE=unsafe();
    private static int passed;
    private static Unsafe unsafe(){
        try{Field field=Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);return (Unsafe)field.get(null);}
        catch(Exception error){throw new ExceptionInInitializerError(error);}
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static int bytes(String value){return value.getBytes(StandardCharsets.UTF_8).length;}
    private static int bytes(JSONObject value){return bytes(value.toString());}
    private static String id(int step){return String.format("%032x",step);}
    private static JSONObject evidence(int step)throws Exception{
        return new JSONObject().put("schema","hepta.general-app-observation.v1")
                .put("task_id",TASK).put("owner_sha256",OWNER).put("complete",true)
                .put("generation",GENERATION).put("target_sha256",TARGET)
                .put("observation_id",id(step)).put("graph_sha256",GRAPH)
                .put("window_set_sha256",WINDOWS)
                .put("started_elapsed_ms",step*100L).put("finished_elapsed_ms",step*100L+10);
    }
    private static ActionDecision action(int step,String label)throws Exception{
        String raw="{\"action\":\"click\",\"observation_id\":"+JSONObject.quote(id(step))
                +",\"package\":"+JSONObject.quote(PKG)+",\"node_label\":"+JSONObject.quote(label)
                +",\"node_id\":\"n1\"}";
        return ActionDecision.parse(raw,ActionDecision.GENERAL_APP_ACTION_SCHEMA);
    }
    private static JSONObject returned(int step)throws Exception{
        return new JSONObject().put("schema","hepta.general-app-action-attempt.v1")
                .put("task_id",TASK).put("owner_sha256",OWNER).put("generation",GENERATION)
                .put("target_sha256",TARGET).put("model_run_id",id(100+step))
                .put("observation_id",id(step)).put("graph_sha256",GRAPH)
                .put("action","click").put("accepted",true).put("dispatch_attempted",true)
                .put("physical_input",false).put("node_id","n1").put("node_path","0/1")
                .put("finished_elapsed_ms",step*100L+20);
    }
    private static GeneralAppActionHistory history(int count)throws Exception{
        GeneralAppActionHistory history=new GeneralAppActionHistory(TASK,OWNER);
        for(int step=1;step<=count;step++)
            history.record(step,evidence(step),action(step,"accepted-target-"+step),id(100+step),returned(step));
        return history;
    }
    private static JSONObject core(int targetBytes)throws Exception{
        JSONObject prompt=new JSONObject().put("observation_id",id(21)).put("package",PKG)
                .put("current_action_grammar_sha256","f".repeat(64))
                .put("current_offered_label_binding","immutable-current-label-binding")
                .put("untrusted_screen_content",new JSONArray())
                .put("current_image",new JSONObject().put("window_id",7)
                        .put("full_display_image",true).put("grants_coordinate_authority",false));
        if(targetBytes>0){
            prompt.put("fixture_padding","");
            check(bytes(prompt)<=targetBytes,"fixture core exceeds intended size");
            prompt.put("fixture_padding","x".repeat(targetBytes-bytes(prompt)));
            check(bytes(prompt)==targetBytes,"fixture core byte size mismatch");
        }
        return prompt;
    }
    private static void set(Object object,String name,Object value)throws Exception{
        Field field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);
    }
    private static GeneralAppObservation.Node node(String id,String text,boolean editable,int window)throws Exception{
        GeneralAppObservation.Node node=(GeneralAppObservation.Node)UNSAFE.allocateInstance(GeneralAppObservation.Node.class);
        set(node,"id",id);set(node,"path","0/"+id);set(node,"parent","");set(node,"text",text);
        set(node,"description","");set(node,"hint","");set(node,"resource","fixture/value");
        set(node,"clazz","fixture.Value");set(node,"fingerprint","fixture-only");
        set(node,"visible",true);set(node,"enabled",true);set(node,"editable",editable);
        set(node,"window",window);set(node,"bounds",new Rect(10,20,110,120));
        set(node,"actions",new java.util.TreeSet<Integer>());
        return node;
    }
    private static Map<String,GeneralAppObservation.Node> controls(int count)throws Exception{
        Map<String,GeneralAppObservation.Node> nodes=new LinkedHashMap<>();
        for(int i=1;i<=count;i++)nodes.put("n"+i,node("n"+i,"Control "+i,false,7));
        return nodes;
    }
    private static JSONArray recent(JSONObject prompt)throws Exception{
        return prompt.getJSONObject("accepted_action_history").getJSONArray("recent");
    }
    private static JSONObject row(JSONObject prompt,String id)throws Exception{
        JSONArray rows=prompt.getJSONArray("untrusted_screen_content");
        for(int i=0;i<rows.length();i++)if(id.equals(rows.getJSONObject(i).getString("id")))return rows.getJSONObject(i);
        return null;
    }
    private static void legalUnicode(String value){
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){
                check(i+1<value.length()&&Character.isLowSurrogate(value.charAt(i+1)),"split Unicode surrogate");
                i++;
            }else check(!Character.isLowSurrogate(c),"unpaired low surrogate");
        }
    }
    private static void pass(String name)throws Exception{passed++;System.out.println(new JSONObject().put("check",name).put("status","PASSED"));}
    private static void baseline()throws Exception{
        JSONObject prompt=core(8000);Map<String,GeneralAppObservation.Node> nodes=controls(40);
        GeneralAppObservation.appendOfferedVisualBounds(prompt,nodes,nodes.keySet());
        history(4).appendPrompt(prompt,10000,evidence(21));
        check(!prompt.has("accepted_action_history"),"baseline no longer reproduces dropped history");
        check(bytes(prompt)<=10000,"baseline fixture exceeded limit");
        System.out.println(new JSONObject().put("mode","baseline").put("status","REPRODUCED")
                .put("defect","optional visual bounds erase accepted action history").put("prompt_bytes",bytes(prompt)));
    }
    private static void candidate()throws Exception{
        GeneralAppActionHistory history=history(20);JSONObject prompt=core(0);
        history.appendPrompt(prompt,10000);
        JSONArray recent=recent(prompt);
        check(recent.length()==8,"newest eight accepted rows must survive normal budget");
        for(int i=0;i<8;i++){
            JSONObject value=recent.getJSONObject(i);check(value.getInt("step")==13+i,"history not chronological newest rows");
            check(!value.has("source_observation_id")&&!value.has("returned_receipt_sha256"),"model history contains audit-only hashes");
        }
        check(prompt.getJSONObject("accepted_action_history").getInt("older_rows_omitted")==12,"history omission count wrong");
        Field field=GeneralAppActionHistory.class.getDeclaredField("rows");field.setAccessible(true);
        @SuppressWarnings("unchecked") List<String> audit=(List<String>)field.get(history);
        JSONObject stored=new JSONObject(audit.get(19));
        check(stored.getString("source_observation_id").equals(id(20)),"private original observation hash lost");
        check(stored.getString("returned_receipt_sha256").matches("[0-9a-f]{64}"),"private receipt digest lost");
        check(audit.size()==20,"audit rows changed during projection");
        pass("newest-history-reserved-private-audit-preserved");

        prompt=core(8000);Map<String,GeneralAppObservation.Node> nodes=controls(40);
        Set<String> offered=new LinkedHashSet<>(nodes.keySet());
        nodes.put("n90",node("n90","CURRENT AX VALUE AFTER RETURNED TOOL",false,7));
        JSONObject current=evidence(21);String currentBefore=current.toString();
        GeneralAppObservation.appendModelContext(prompt,history,current,nodes,offered,true);
        recent=recent(prompt);
        check(recent.length()>0&&recent.getJSONObject(recent.length()-1).getInt("step")==20,"newest accepted step starved by visual rows");
        check(row(prompt,"n90")!=null,"current unoffered value lost behind control rows");
        check(prompt.getString("observation_id").equals(id(21)),"current observation identity changed");
        check(prompt.getString("current_action_grammar_sha256").equals("f".repeat(64)),"current grammar binding changed");
        check(prompt.getString("current_offered_label_binding").equals("immutable-current-label-binding"),"label binding changed");
        check(!prompt.getJSONObject("current_image").getBoolean("grants_coordinate_authority"),"image granted coordinate authority");
        check(current.toString().equals(currentBefore)&&offered.size()==40,"trusted current input mutated");
        check(bytes(prompt)<=10000,"large prompt exceeded hard UTF-8 bound");
        check(prompt.getInt("untrusted_screen_content_omitted")==nodes.size()-prompt.getJSONArray("untrusted_screen_content").length(),"AX omission accounting wrong");
        pass("oversized-current-prompt-retains-latest-history-and-value");

        String body="会议备忘：准备产品演示，核对功能和时间安排。".repeat(8)+"\n保留完整末尾：END";
        prompt=core(0);nodes=new LinkedHashMap<>();nodes.put("n1",node("n1",body,true,7));
        GeneralAppObservation.appendModelContext(prompt,history(0),null,nodes,nodes.keySet(),false);
        JSONObject editor=row(prompt,"n1");
        check(editor!=null&&body.equals(editor.getString("text")),"editable text equal to semantic label was projected away");
        check(editor.getString("label").equals(ObservedTargetLabels.project(body)),"action label projection changed");
        check(!editor.has("text_truncated"),"fitting editor text marked truncated");
        pass("long-editor-body-preserved-beyond-label-projection");

        String huge="值😀".repeat(1000);
        prompt=core(4000);nodes=new LinkedHashMap<>();
        nodes.put("n1",node("n1",huge,true,7));nodes.put("n2",node("n2","LATER CURRENT VALUE",false,7));
        GeneralAppObservation.appendModelContext(prompt,history(2),evidence(21),nodes,java.util.Collections.emptySet(),false);
        JSONObject clipped=row(prompt,"n1");
        check(clipped!=null&&clipped.getBoolean("text_truncated"),"oversized text lacks explicit truncation");
        check(clipped.getInt("text_utf8_bytes")==bytes(huge),"full text byte count wrong");
        String preview=clipped.getString("text");
        check(bytes(preview)<=512&&huge.startsWith(preview),"preview not a bounded prefix");
        legalUnicode(preview);check(row(prompt,"n2")!=null,"oversized row hid subsequent current value");
        check(bytes(prompt)<=10000,"Unicode prompt exceeded UTF-8 bound");
        pass("oversized-unicode-preview-and-later-current-value");

        prompt=core(0);nodes=controls(4);
        nodes.put("n99",node("n99","Other-window control",false,99));
        GeneralAppObservation.appendModelContext(prompt,history(1),evidence(21),nodes,nodes.keySet(),true);
        JSONArray bounds=prompt.getJSONObject("current_image").getJSONArray("offered_ax_bounds");
        check(bounds.length()==4,"normal four same-window offered bounds missing");
        for(int i=0;i<bounds.length();i++)check(!bounds.getJSONObject(i).getString("id").equals("n99"),"foreign-window geometry leaked");
        check(!prompt.getJSONObject("current_image").getBoolean("grants_coordinate_authority"),"bounds granted authority");
        pass("normal-four-control-bounds-and-window-scope");

        boolean refused=false;prompt=core(9950);
        try{history(1).appendPrompt(prompt,10000);}catch(IllegalStateException expected){
            refused="GENERAL_APP_PROMPT_HISTORY_BOUND".equals(expected.getMessage());
        }
        check(refused,"impossible accepted-history budget silently erased history");
        check(prompt.getString("observation_id").equals(id(21)),"budget failure rewrote current observation");
        pass("impossible-history-budget-fails-explicitly");

        GeneralAppActionHistory protectedHistory=history(0);JSONObject wrong=returned(1).put("owner_sha256","0".repeat(64));
        refused=false;
        try{protectedHistory.record(1,evidence(1),action(1,"current-label"),id(101),wrong);}
        catch(IllegalStateException expected){refused="GENERAL_APP_ACCEPTED_HISTORY_BINDING".equals(expected.getMessage());}
        check(refused,"wrong-owner receipt was accepted");prompt=core(0);protectedHistory.appendPrompt(prompt,10000);
        check(prompt.getJSONObject("accepted_action_history").getInt("accepted_tools")==0,"rejected receipt mutated history");
        pass("wrong-owner-returned-receipt-rejected");

        System.out.println(new JSONObject().put("mode","candidate").put("status","PASSED")
                .put("checks",passed).put("phone_operations",0).put("production_renderers",true));
    }
    public static void main(String[] args)throws Exception{
        check(args.length==1,"expected baseline or candidate mode");
        if("baseline".equals(args[0]))baseline();
        else if("candidate".equals(args[0]))candidate();
        else throw new IllegalArgumentException("unknown mode");
    }
}
