package org.trillionnium.hepta.local;

import android.os.IBinder;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Closed same-APK model-only protocol. It conveys no Android action authority. */
final class LiteRt021Contract {
    static final String DESCRIPTOR="org.trillionnium.hepta.local.LiteRt021Model.v1";
    static final String CALLBACK="org.trillionnium.hepta.local.LiteRt021Result.v1";
    static final String PROCESS_SUFFIX=":litert021";
    static final int PREPARE=IBinder.FIRST_CALL_TRANSACTION;
    static final int GENERATE=PREPARE+1,CANCEL=PREPARE+2,CLOSE=PREPARE+3,RESULT=IBinder.FIRST_CALL_TRANSACTION;
    static final int WIRE_LIMIT=262144;
    static final long CLEANUP_MILLIS=17000L;
    static void require(boolean condition,String message){if(!condition)throw new IllegalArgumentException(message);}
    static String id(String value){require(value!=null&&value.matches("[0-9a-f]{32}"),"exact local worker identity required");return value;}
    static void profile(LocalRuntimeConfig config){
        require(config!=null&&config.litert021TextToolsConfiguration(),"explicit LiteRT GPU text configuration required");
    }
    static byte[] bytes(String value,int limit){
        require(value!=null,"complete text required");
        byte[] raw=value.getBytes(StandardCharsets.UTF_8);
        require(raw.length>0&&raw.length<=limit,"complete text outside bound; truncation is not permitted");
        return raw;
    }
    static String sha(byte[] value){return MobiMindContract.sha(value);}
    static JSONObject decode(String raw)throws Exception{bytes(raw,WIRE_LIMIT);return new JSONObject(raw);}
    static void owner(JSONObject value,String task,String worker)throws Exception{
        require(task.equals(value.getString("task_id"))&&worker.equals(value.getString("worker_generation")),"foreign local worker response");
    }
    static JSONObject message(String kind,String task,String worker,String request,JSONObject body)throws Exception{
        return new JSONObject().put("contract",DESCRIPTOR).put("kind",kind).put("task_id",id(task))
                .put("worker_generation",id(worker)).put("request_id",id(request)).put("body",body);
    }
    static void successfulInference(JSONObject result)throws Exception{
        require("completed".equals(result.getString("status"))&&result.getBoolean("inference_completed"),
                "LiteRT inference did not complete");
        require(result.getBoolean("input_token_budget_verified")&&!result.getBoolean("manual_input_truncation"),
                "complete production input token budget was not verified");
        require(result.getBoolean("conversation_close_returned"),"LiteRT request conversation is not closed");
        String reason=result.optString("finish_reason","");
        require(!reason.isEmpty()&&!"max_tokens".equals(reason)&&!"cancelled".equals(reason)&&!"error".equals(reason),
                "LiteRT output is exhausted, cancelled or incomplete");
        bytes(result.getString("raw_text"),65536);
    }
    private LiteRt021Contract(){}
}
