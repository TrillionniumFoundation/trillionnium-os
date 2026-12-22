package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitReadTaskIntent;
import org.trillionnium.hepta.background.ExplicitReadTaskResult;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Data-only postconditions. Never offers tools, reserves claims or grants input. */
final class GeneralAppReadTaskResult {
    static final String SCHEMA="hepta.general-read-task-result.v1";
    private GeneralAppReadTaskResult(){}
    static final class Progress {
        final String task,owner;
        private final String originalOwner;
        private ExplicitReadTaskIntent intent;
        private String generation,authorization,target,pkg;
        private int display;
        private long deadline,lastReturned=-1;
        private String lastAttempt,lastObservation,lastGraph,queryAttempt,blocked;
        private final Set<String> attempts=new LinkedHashSet<>();
        Progress(String task,String originalOwner,String ownerSha){
            need(id(task)&&hash(ownerSha)&&ownerSha.equals(sha(originalOwner)),"GENERAL_READ_ORIGINAL_OWNER");
            this.task=task;owner=ownerSha;this.originalOwner=originalOwner;
            ExplicitReadTaskIntent parsed=null;
            try{parsed=ExplicitReadTaskIntent.parse(originalOwner);}catch(IllegalArgumentException unsupported){/* Original closed grammar only. */}
            intent=parsed;
        }
        void bind(String pkg,String generation,String authorization,String target,int display,long deadline){
            need(this.generation==null&&pkg!=null&&!pkg.isEmpty()&&uuid(generation)&&hash(authorization)
                    &&hash(target)&&display>1&&deadline>0,"GENERAL_READ_BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;
            this.display=display;this.deadline=deadline;
        }
        /** Called only after automatic/manual selection and the original resource start.
         * A catalogue label alone cannot bind a read result to another installation. */
        void bindSelected(org.trillionnium.hepta.background.GeneralAppTarget selected,
                org.trillionnium.hepta.background.ProfileInstallation actual,String generation,
                String authorization,int display,long deadline){
            need(selected!=null&&actual!=null&&selected.installation.same(actual),"GENERAL_READ_SELECTED_TARGET");
            ExplicitReadTaskIntent parsed=intent;
            if(parsed==null)try{parsed=ExplicitReadTaskIntent.parseSelected(originalOwner,selected);}
                catch(IllegalArgumentException outsideReadDomain){/* No read-result claim. */}
            bind(actual.packageName,generation,authorization,actual.sha256,display,deadline);
            intent=parsed;
        }
        boolean matched(){return intent!=null;}
        /** Only after durable dispatch return and original ActionHistory checks. */
        void accepted(JSONObject source,JSONObject receipt,String actualText)throws Exception{
            if(intent==null)return;
            String action=s(receipt,"action");
            if("wait".equals(action)||"done".equals(action))return;
            observation(source);
            need("hepta.general-app-action-attempt.v1".equals(s(receipt,"schema")),"GENERAL_READ_RETURN_SCHEMA");
            same(receipt);String attempt=s(receipt,"attempt_id"),model=s(receipt,"model_run_id");
            need(uuid(attempt)&&id(model)&&!attempts.contains(attempt)&&attempts.size()<40
                    &&yes(receipt,"dispatch_attempted")&&yes(receipt,"accepted")&&!yes(receipt,"physical_input")
                    &&!receipt.has("error")&&s(source,"observation_id").equals(s(receipt,"observation_id"))
                    &&n(source,"window_id")==n(receipt,"window_id")&&n(source,"task_id_android")==n(receipt,"task_id_android"),
                    "GENERAL_READ_RETURN_BINDING");
            long returned=n(receipt,"finished_elapsed_ms");
            need(returned>=n(source,"finished_elapsed_ms")&&n(source,"started_elapsed_ms")>=lastReturned&&returned<deadline,
                    "GENERAL_READ_RETURN_ORDER");
            if(!("click".equals(action)||"type".equals(action)||"scroll".equals(action)||"back".equals(action)))
                blocked="accepted_input_outside_ax_read_task";
            if(receipt.has("image_sha256")||yes(receipt,"requires_human_confirmation"))
                blocked="accepted_input_outside_literal_read_task";
            if("type".equals(action)){
                boolean literal="search".equals(intent.kind)&&intent.literal.equals(actualText)
                        &&sha(intent.literal).equals(s(receipt,"text_sha256"))
                        &&n(receipt,"text_utf8_bytes")==intent.literal.getBytes(StandardCharsets.UTF_8).length;
                if(!literal)blocked="accepted_text_differs_from_read_literal";
                queryAttempt=literal?attempt:null;
            }
            attempts.add(attempt);lastAttempt=attempt;lastObservation=s(source,"observation_id");
            lastGraph=s(source,"graph_sha256");lastReturned=returned;
        }
        JSONObject inspect(JSONObject current,long now,boolean cancelled)throws Exception{
            if(intent==null)return new JSONObject().put("schema",SCHEMA).put("supported",false).put("verified",false)
                    .put("reason","original_owner_not_in_literal_read_domain");
            observation(current);
            long ended=n(current,"finished_elapsed_ms");
            boolean fresh=!cancelled&&now>=ended&&now-ended<2500&&now<deadline;
            boolean after=lastAttempt!=null&&n(current,"started_elapsed_ms")>=lastReturned
                    &&!s(current,"observation_id").equals(lastObservation);
            JSONObject result=ExplicitReadTaskResult.verify(intent,current.getJSONArray("nodes"),
                    after&&fresh&&blocked==null,queryAttempt!=null,lastGraph,s(current,"graph_sha256"));
            String reason=blocked!=null?blocked:!fresh?"current_read_outside_original_deadline":
                    !after?"no_current_observation_after_accepted_input":s(result,"reason");
            boolean verified=blocked==null&&fresh&&after&&yes(result,"verified");
            JSONObject proof=new JSONObject().put("schema",SCHEMA).put("supported",true).put("verified",verified)
                    .put("task_id",task).put("generation",generation).put("owner_sha256",owner)
                    .put("authorization_sha256",authorization).put("target_sha256",target).put("package",pkg).put("display_id",display)
                    .put("intent",new JSONObject().put("schema",ExplicitReadTaskIntent.SCHEMA)
                            .put("intent_sha256",intent.sha256).put("owner_sha256",owner).put("kind",intent.kind).put("literal",intent.literal))
                    .put("observation_id",s(current,"observation_id")).put("graph_sha256",s(current,"graph_sha256"))
                    .put("window_set_sha256",s(current,"window_set_sha256")).put("evaluated_elapsed_ms",now)
                    .put("original_deadline_elapsed_ms",deadline).put("accepted_attempt_ids",new JSONArray(attempts))
                    .put("last_effect",lastAttempt==null?JSONObject.NULL:new JSONObject().put("attempt_id",lastAttempt)
                            .put("source_observation_id",lastObservation).put("before_graph_sha256",lastGraph).put("returned_elapsed_ms",lastReturned))
                    .put("query_attempt_id",queryAttempt==null?JSONObject.NULL:queryAttempt)
                    .put("literal_postcondition",result).put("reason",reason)
                    .put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("verification_scope","original literal directory or search on current owned AX only; no write, purchase or relevance claim");
            if(verified)proof.put("display_summary","browse".equals(intent.kind)?
                    "当前目录标题与内容容器已核验："+intent.literal:
                    "已核验本次原词查询及当前结果或明确空结果："+intent.literal);
            return proof;
        }
        private void same(JSONObject j)throws Exception{
            need(generation!=null&&task.equals(s(j,"task_id"))&&generation.equals(s(j,"generation"))
                    &&owner.equals(s(j,"owner_sha256"))&&authorization.equals(s(j,"authorization_sha256"))
                    &&target.equals(s(j,"target_sha256"))&&display==n(j,"display_id"),"GENERAL_READ_SCOPE");
        }
        private void observation(JSONObject j)throws Exception{
            same(j);
            need("hepta.general-app-observation.v1".equals(s(j,"schema"))&&yes(j,"complete")
                    &&pkg.equals(s(j,"package"))&&id(s(j,"observation_id"))&&hash(s(j,"graph_sha256"))
                    &&hash(s(j,"window_set_sha256"))&&n(j,"window_id")>=0&&n(j,"task_id_android")>0
                    &&n(j,"started_elapsed_ms")>=0&&n(j,"finished_elapsed_ms")>=n(j,"started_elapsed_ms")
                    &&n(j,"finished_elapsed_ms")<deadline,"GENERAL_READ_OBSERVATION");
            GeneralAppWindowSet windows=GeneralAppWindowSet.checked(j.getJSONArray("window_set"),display,pkg);
            need(windows.selectedId==n(j,"window_id")&&windows.task==n(j,"task_id_android")
                    &&windows.sha256.equals(s(j,"window_set_sha256"))
                    &&sha(windows.canonical+"\n"+j.getJSONArray("nodes").toString()).equals(s(j,"graph_sha256")),
                    "GENERAL_READ_COMPLETE_GRAPH");
        }
    }
    static boolean continueUnverifiedSuccess(String action,String status,JSONObject proof){
        return "done".equals(action)&&"success".equals(status)&&proof!=null&&SCHEMA.equals(proof.opt("schema"))
                &&Boolean.TRUE.equals(proof.opt("supported"))&&!Boolean.TRUE.equals(proof.opt("verified"));
    }
    static JSONObject prompt(JSONObject proof)throws Exception{
        need(proof!=null&&SCHEMA.equals(s(proof,"schema"))&&yes(proof,"supported"),"GENERAL_READ_PROMPT");
        JSONObject intent=proof.getJSONObject("intent");
        return new JSONObject().put("kind",s(intent,"kind")).put("literal",s(intent,"literal"))
                .put("verified",yes(proof,"verified")).put("reason",s(proof,"reason"))
                .put("grants_action_authority",false)
                .put("scope","Use only currently offered tools. Preserve the original literal. History, suggestions and model reports do not prove results.");
    }
    private static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static String sha(String s){need(s!=null,"GENERAL_READ_TEXT");return GeneralAppContract.sha(s.getBytes(StandardCharsets.UTF_8));}
    private static String s(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof String,"GENERAL_READ_STRING_"+k);return (String)v;}
    private static long n(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof Integer||v instanceof Long,"GENERAL_READ_INTEGER_"+k);return ((Number)v).longValue();}
    private static boolean yes(JSONObject j,String k)throws Exception{Object v=j.get(k);need(v instanceof Boolean,"GENERAL_READ_BOOLEAN_"+k);return Boolean.TRUE.equals(v);}
    private static void need(boolean v,String code){if(!v)throw new IllegalArgumentException(code);}
}
