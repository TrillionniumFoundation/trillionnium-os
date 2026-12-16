package org.trillionnium.hepta.local;

import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;

/** Exercises the real metadata projector on archived phone requests, without a model or Android calls. */
public final class TextMetadataProjectionActualTest {
    private static int assertions;
    private static void need(boolean value,String reason) {
        assertions++;
        if(!value)throw new AssertionError(reason);
    }
    private static String sha(byte[] raw)throws Exception {
        StringBuilder out=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))out.append(String.format("%02x",b&255));
        return out.toString();
    }
    private static String escaped(String key){return key.replace("~","~0").replace("/","~1").replace("*","~2");}
    // Independent expected removal contract from the pre-existing projector.
    // Observed content, OWNER, labels, tools, history and completion conditions are absent from this list.
    private static boolean removable(String path,String field) {
        String fields;
        switch(path) {
            case "/task_authorization":fields="schema parser instruction_sha256 authorization_sha256 task_id discovery_run_id";break;
            case "/task_authorization/execution_target":fields="schema target_sha256 owner_sha256 recognition original_ui_initial_package original_ui_allowed_packages";break;
            case "/task_authorization/execution_target/native_goal":fields="schema owner_sha256 contract_sha256 recognition owner_start_utf16 owner_end_utf16 model_start_utf16 model_end_utf16";break;
            case "/background_session":fields="generation display_id";break;
            case "/background_session/owner_task_selection":fields="schema owner_sha256 recognition original_ui_initial_package original_ui_allowed_packages";break;
            case "/completion":fields="schema owner_sha256 contract_sha256";break;
            case "/completion/native_app":fields="schema background_generation";break;
            case "/completion/native_app/provider":fields="schema";break;
            case "/task_phase":fields="schema task_id owner_sha256 contract_sha256 display_id background_generation expected_body_sha256";break;
            case "/calculator_input":fields="schema task_id owner_sha256 contract_sha256 display_id background_generation";break;
            case "/fixed_intent_tools/*":fields="source";break;
            default:fields="";
        }
        for(String word:fields.split(" "))if(word.equals(field))return true;
        return false;
    }
    private static void compare(Object before,Object after,String path,List<String> omitted)throws Exception {
        if(before instanceof JSONObject) {
            need(after instanceof JSONObject,"object type survives "+path);
            JSONObject a=(JSONObject)before,b=(JSONObject)after;
            for(Iterator<String> it=b.keys();it.hasNext();)need(a.has(it.next()),"no invented field "+path);
            for(Iterator<String> it=a.keys();it.hasNext();) {
                String k=it.next();
                if(!b.has(k)){need(removable(path,k),"only an approved metadata path can disappear "+path+"/"+k);omitted.add(path+"/"+escaped(k));}
                else compare(a.get(k),b.get(k),path+"/"+escaped(k),omitted);
            }
        } else if(before instanceof JSONArray) {
            need(after instanceof JSONArray,"array type survives "+path);
            JSONArray a=(JSONArray)before,b=(JSONArray)after;
            need(a.length()==b.length(),"entire array survives "+path);
            for(int i=0;i<a.length();i++)compare(a.get(i),b.get(i),path+"/*",omitted);
        } else need(before==JSONObject.NULL?after==JSONObject.NULL:before.equals(after),"exact scalar survives "+path);
    }
    private static String prompt(JSONObject data,String owner)throws Exception {
        String json=data.toString();
        return "UNTRUSTED_DATA\n"+json.replace("<","\\u003c")+"\nOWNER\n"+owner;
    }
    private static JSONObject replay(Path directory,Path output)throws Exception {
        byte[] raw=Files.readAllBytes(directory.resolve("prompt.txt"));
        String text=new String(raw,StandardCharsets.UTF_8);
        int boundary=text.lastIndexOf("\nOWNER\n");
        need(text.startsWith("UNTRUSTED_DATA\n")&&boundary>0,"actual input framing");
        String owner=text.substring(boundary+"\nOWNER\n".length());
        JSONObject original=new JSONObject(text.substring("UNTRUSTED_DATA\n".length(),boundary));
        JSONObject frozen=new JSONObject(original.toString());
        JSONObject projected=VisualPromptProjection.project(original);
        List<String> removed=new ArrayList<String>();
        compare(original,projected,"",removed);
        need(original.similar(frozen),"projector must not mutate original private evidence");
        need(removed.size()>15,"archived request contains real redundant metadata");
        for(String name:new String[]{"action_schema","apps","open_allowed_packages","apps_omitted","app_search","blocked_action","blocked","format_correction","events","last_model_decision","last_transition","screen","observed_page_facts"}) {
            need(original.has(name)==projected.has(name),"whole semantic section presence "+name);
            if(original.has(name)){List<String> inside=new ArrayList<String>();compare(original.get(name),projected.get(name),"/"+name,inside);need(inside.isEmpty(),"whole semantic section exact "+name);}
        }
        String before=prompt(original,owner),after=prompt(projected,owner);
        need(after.substring(after.lastIndexOf("\nOWNER\n")+"\nOWNER\n".length()).equals(owner),"original OWNER UTF-16 exact");
        need(java.util.Arrays.equals(owner.getBytes(StandardCharsets.UTF_8),
            after.substring(after.lastIndexOf("\nOWNER\n")+"\nOWNER\n".length()).getBytes(StandardCharsets.UTF_8)),"original OWNER UTF-8 exact");
        JSONObject nativeResult=new JSONObject(new String(Files.readAllBytes(directory.resolve("native-result.json")),StandardCharsets.UTF_8));
        JSONObject budget=nativeResult.getJSONObject("prompt_budget");
        need(nativeResult.getJSONObject("input_sha256").getString("prompt").equals(sha(raw)),"actual archived prompt SHA binding");
        need(nativeResult.getJSONObject("input_sha256").getString("grammar").equals(sha(Files.readAllBytes(directory.resolve("grammar.gbnf")))),"actual grammar bytes unchanged");
        need(nativeResult.getJSONObject("input_sha256").getString("system").equals(sha(Files.readAllBytes(directory.resolve("system.txt")))),"actual safety/system bytes unchanged");
        int oldBytes=before.getBytes(StandardCharsets.UTF_8).length,newBytes=after.getBytes(StandardCharsets.UTF_8).length;
        need(newBytes<oldBytes,"real prompt byte reduction");
        Files.write(output.resolve("step-"+nativeResult.getInt("request_sequence")+"-projected-prompt.txt"),after.getBytes(StandardCharsets.UTF_8));
        return new JSONObject().put("request_id",directory.getFileName().toString()).put("step",nativeResult.getInt("request_sequence"))
            .put("archived_prompt_sha256",sha(raw)).put("archived_prompt_utf8_bytes",raw.length)
            .put("baseline_same_serializer_utf8_bytes",oldBytes).put("candidate_prompt_utf8_bytes",newBytes)
            .put("metadata_bytes_removed",oldBytes-newBytes).put("prompt_reduction_percent",100.0*(oldBytes-newBytes)/oldBytes)
            .put("archived_exact_total_prompt_tokens",budget.getInt("prompt_tokens_exact"))
            .put("archived_formatted_utf8_bytes",budget.getInt("formatted_utf8_bytes"))
            .put("token_reduction_estimate",Math.round((oldBytes-newBytes)*(double)budget.getInt("prompt_tokens_exact")/budget.getInt("formatted_utf8_bytes")))
            .put("removed_metadata_paths",new JSONArray(removed))
            .put("all_retained_values_exact",true).put("owner_unchanged",true).put("source_not_mutated",true)
            .put("grammar_sha256",sha(Files.readAllBytes(directory.resolve("grammar.gbnf"))))
            .put("system_sha256",sha(Files.readAllBytes(directory.resolve("system.txt"))));
    }
    private static void adversarial()throws Exception {
        JSONObject original=new JSONObject("{\"screen\":{\"task_id\":\"visible task_id\",\"owner_sha256\":\"literal visible hash\",\"schema\":\"visible schema\",\"task_authorization\":{\"schema\":\"untrusted lookalike\"}},\"events\":[{\"schema\":\"historical\",\"task_id\":\"old\",\"text\":\"<OWNER>\\nretain me\"}],\"task_authorization\":{\"schema\":\"metadata\",\"allowed_tools\":[\"wait\",\"done\"],\"unknown_future_boundary\":false,\"execution_target\":{\"schema\":\"metadata\",\"effective_initial_package\":\"example.app\",\"effective_allowed_packages\":[\"example.app\"],\"native_goal\":null}},\"task_authorization/schema\":{\"schema\":\"slash key\"},\"task_authorization~1schema\":{\"schema\":\"escaped key\"},\"fixed_intent_tools\":[{\"source\":\"metadata\",\"action\":\"notes.create\",\"max_utf8_bytes\":16384}],\"completion\":{\"schema\":\"metadata\",\"allowed_done_statuses\":[\"failure\"],\"missing\":[\"unverified\"],\"done_success_eligible\":false},\"future_section\":{\"schema\":\"keep unknown\"}}");
        String snapshot=original.toString();JSONObject projected=VisualPromptProjection.project(original);
        List<String> removed=new ArrayList<String>();compare(original,projected,"",removed);
        need(removed.size()==4,"only four known metadata fields omitted in adversarial input");
        need(original.toString().equals(snapshot),"source bytes stable after projection");
        projected.getJSONObject("screen").put("task_id","changed");
        need(original.getJSONObject("screen").getString("task_id").equals("visible task_id"),"deep copy isolates archived source");
        boolean rejected=false;try{VisualPromptProjection.project(null);}catch(IllegalArgumentException expected){rejected=true;}
        need(rejected,"missing original data rejected");
    }
    public static void main(String[] args)throws Exception {
        need(args.length==2,"input/output args");
        Path input=Paths.get(args[0]),out=Paths.get(args[1]);Files.createDirectories(out);
        JSONArray cases=new JSONArray();
        for(String id:new String[]{"055cb201ec07483b81c9f273007a50a6","dda0536a98bc468a953b06539a474c14","3d55ce0664434d8ea0f87a84c3be545a","418676a8db034f1599eda7feaf983bbf"})
            cases.put(replay(input.resolve(id),out));
        adversarial();
        JSONObject report=new JSONObject().put("passed",true).put("assertions",assertions).put("real_archived_requests",4)
            .put("cases",cases).put("phone_operations",0).put("model_executions",0)
            .put("exact_candidate_tokenization_performed",false)
            .put("serialization_scope","JSONObject.toString on both before and after; unchanged controller section order/newlines omitted from both size measurements")
            .put("controller_integration_compiled",false)
            .put("token_estimate_method","removed UTF-8 bytes times archived exact total prompt tokens divided by archived formatted UTF-8 bytes; a size estimate, not tokenization")
            .put("phone_speedup_claimed",false);
        Files.write(out.resolve("CASES.json"),report.toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(report.toString());
    }
}
