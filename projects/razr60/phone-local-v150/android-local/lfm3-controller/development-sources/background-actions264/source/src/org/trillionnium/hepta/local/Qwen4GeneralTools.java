package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Qwen4-only evidence bridge. It neither dispatches actions nor launches a worker. */
final class Qwen4GeneralTools {
    private Qwen4GeneralTools(){}
    private static final String[] CONTROLS={"<|im_start|>","<|im_end|>","<think>","</think>","<tool_call>","</tool_call>"};
    static RequestEvidence request(LocalRuntimeConfig config,String taskId,String prompt,String system,
            LocalInference.CurrentObservation observation,DecisionGrammar transport)throws Exception{
        need(config!=null&&config.profile.qwen4CompactV2()&&!config.visualObservationOnly
                &&"npu".equals(config.compute)&&config.contextTokens==8192&&config.threads==4
                &&observation!=null&&taskId.equals(observation.taskId)&&transport!=null
                &&transport.lfm3Tools!=null&&transport.lfm3Tools.qwen4(),"Qwen4 bound tools only");
        GeneralLfmToolProtocol.Exchange exchange=transport.lfm3Tools;
        exchange.requireRequest(config,taskId,prompt,system,transport);
        JSONObject original=object(observation.observationEvidence());
        need(taskId.equals(original.getString("task_id"))&&observation.observationId.equals(original.getString("observation_id"))
                &&exchange.generation.equals(observation.backgroundGeneration)&&exchange.generation.equals(original.getString("generation"))
                &&exchange.target.equals(original.getString("target_sha256"))
                &&exchange.policy.currentPackage.equals(observation.packageName)
                &&exchange.history.ownerSha.equals(observation.ownerSha256)
                &&observation.observationSha256.equals(sha(observation.observationEvidence()))
                &&observation.displayId==original.getInt("display_id")&&Boolean.TRUE.equals(original.get("complete")),
                "Qwen4 exchange differs from actual complete observation");
        observation.requireCurrent();return new RequestEvidence(exchange,observation.observationSha256);
    }
    static final class RequestEvidence {
        private final GeneralLfmToolProtocol.Exchange exchange;
        private final String observationSha;
        private boolean verified;
        private RequestEvidence(GeneralLfmToolProtocol.Exchange value,String observationSha){exchange=value;this.observationSha=observationSha;}
        byte[] dialogue(){return exchange.packet();}
        byte[] controllerGrammar(){return bytes(exchange.policy.text);}
        String dialogueSha256(){return exchange.packetSha;}
        String controllerGrammarSha256(){return exchange.policy.sha256;}
        synchronized Validated verify(File directory,String modelRunId,byte[] nativeReceipt,byte[] rawText,byte[] formattedPrompt)throws Exception{
            need(!verified&&directory!=null&&directory.equals(directory.getCanonicalFile())&&id(modelRunId)
                    &&directory.getName().equals(modelRunId),"one original canonical request directory required");
            JSONObject receipt=object(nativeReceipt);GeneralLfmToolProtocol.Exchange e=exchange;
            need("hepta.qwen4.054.ubatch128.cache0.checkpoint0.request.v1".equals(receipt.getString("schema"))
                    &&e.history.task.equals(receipt.getString("task_id"))&&modelRunId.equals(receipt.getString("request_id"))
                    &&observationSha.equals(receipt.getString("observation_sha256"))
                    &&e.packetSha.equals(receipt.getString("tool_dialogue_sha256"))
                    &&e.policy.sha256.equals(receipt.getString("controller_grammar_sha256"))
                    &&e.transport.sha256.equals(receipt.getString("grammar_sha256"))
                    &&sha(rawText).equals(receipt.getString("raw_sha256"))
                    &&sha(formattedPrompt).equals(receipt.getString("formatted_prompt_sha256"))
                    &&Boolean.TRUE.equals(receipt.get("all_input_fds_unchanged"))
                    &&Boolean.TRUE.equals(receipt.get("inference_complete"))&&!receipt.has("lfm3_tools")&&!receipt.has("qwen35_tools"),
                    "Qwen4 native request identity or outputs differ");
            JSONObject n=receipt.getJSONObject("qwen4_tools");
            need("hepta.qwen4-tools.native-template.v1".equals(n.getString("schema"))
                    &&e.history.task.equals(n.getString("task_id"))&&e.policy.observationId.equals(n.getString("observation_id"))
                    &&e.history.ownerSha.equals(n.getString("owner_sha256"))&&e.target.equals(n.getString("target_sha256"))
                    &&e.generation.equals(n.getString("background_generation"))
                    &&e.policy.sha256.equals(n.getString("controller_grammar_sha256"))
                    &&e.transport.sha256.equals(n.getString("transport_grammar_sha256"))&&e.toolsSha.equals(n.getString("tools_json_sha256"))
                    &&e.historyEntries==n.getInt("history_entries")&&e.historyOmitted==n.getInt("history_omitted")
                    &&e.messageCount==n.getInt("message_count")&&e.historyEntries==n.getInt("assistant_tool_call_count")
                    &&e.historyEntries==n.getInt("tool_result_count")&&Boolean.FALSE.equals(n.get("enable_thinking"))
                    &&Boolean.FALSE.equals(n.get("parallel_tool_calls"))&&Boolean.TRUE.equals(n.get("generation_prefix_verified"))
                    &&Boolean.TRUE.equals(n.get("input_metadata_unchanged"))&&Boolean.TRUE.equals(n.get("segmented_tokenization"))
                    &&Boolean.FALSE.equals(n.get("ordinary_data_parse_special"))&&Boolean.TRUE.equals(n.get("generated_control_tokens_verified"))
                    &&"controller_xml_gbnf".equals(n.getString("sampler_grammar_source")),"Qwen4 native tool transcript differs");
            List<MobiMindPrivateFiles.Read> originals=new ArrayList<MobiMindPrivateFiles.Read>();
            need(new File(directory,"tool-dialogue.txt").getPath().equals(n.getString("dialogue_file"))
                    &&e.packetSha.equals(n.getString("dialogue_sha256"))&&e.packet().length==n.getLong("dialogue_bytes")
                    &&new File(directory,"controller-grammar.gbnf").getPath().equals(n.getString("controller_grammar_file"))
                    &&controllerGrammar().length==n.getLong("controller_grammar_bytes")
                    &&Arrays.equals(dialogue(),read(directory,"tool-dialogue.txt",65536,originals))
                    &&Arrays.equals(controllerGrammar(),read(directory,"controller-grammar.gbnf",65536,originals)),"Qwen4 original dialogue/policy bytes differ");
            need(new File(directory,"formatted-prompt.txt").getPath().equals(n.getString("formatted_prompt_file"))
                    &&formattedPrompt.length==n.getLong("formatted_prompt_bytes")&&sha(formattedPrompt).equals(n.getString("formatted_prompt_sha256"))
                    &&Arrays.equals(formattedPrompt,read(directory,"formatted-prompt.txt",262144,originals))
                    &&text(formattedPrompt).endsWith("<|im_start|>assistant\n<think></think>"),"actual Qwen4 formatted prefix differs");
            JSONArray segments=array(ref(directory,"prompt-segments.json",n.getJSONObject("prompt_segments"),524288,originals));
            JSONObject tokenizer=object(ref(directory,"tokenizer-evidence.json",n.getJSONObject("tokenizer_evidence"),16384,originals));
            JSONObject events=object(ref(directory,"generated-token-events.json",n.getJSONObject("generated_token_events"),65536,originals));
            JSONObject sdk=object(ref(directory,"tool-sdk-grammar.json",n.getJSONObject("sdk_auto_grammar"),262144,originals));
            need("hepta.qwen4-sdk-tool-grammar.v1".equals(sdk.getString("schema"))
                    &&sdk.get("grammar") instanceof String&&sdk.get("generation_prompt") instanceof String
                    &&sdk.get("lazy") instanceof Boolean&&sdk.get("chat_format") instanceof Number
                    &&sdk.getJSONArray("preserved_tokens")!=null&&Boolean.TRUE.equals(sdk.get("force_pure_content")),"actual SDK metadata differs");
            verifyTokens(segments,tokenizer,events,formattedPrompt,receipt);
            GeneralLfmToolProtocol.Decoded decoded=e.decode(text(rawText),modelRunId);
            byte[] normalized=ref(directory,"normalized-action.json",n.getJSONObject("normalized_action"),16384,originals);
            need(Arrays.equals(normalized,bytes(decoded.normalized)),"Qwen4 normalized action is not the exact XML substring");
            for(MobiMindPrivateFiles.Read held:originals)held.unchangedPath();
            verified=true;return new Validated(decoded);
        }
    }
    static final class Validated {
        private final GeneralLfmToolProtocol.Decoded decoded;
        private final byte[] normalization;
        private boolean effectTaken;
        private Validated(GeneralLfmToolProtocol.Decoded value)throws Exception{decoded=value;normalization=bytes(value.evidence().toString());}
        byte[] normalizationEvidence(){return normalization.clone();}
        JSONObject appEvidence(File directory,byte[] actualNormalizationBytes)throws Exception{
            need(Arrays.equals(normalization,actualNormalizationBytes)&&directory!=null
                    &&directory.equals(directory.getCanonicalFile())&&directory.getName().equals(decoded.modelRun),
                    "actual Qwen4 normalization bytes and request directory required");
            return decoded.exchange.requestEvidence(directory,decoded,actualNormalizationBytes);
        }
        synchronized byte[] takeAcceptedEffect(String taskId,String modelRunId,byte[] originalEffect)throws Exception{
            GeneralLfmToolProtocol.Exchange e=decoded.exchange;ActionDecision action=decoded.action;
            need(!effectTaken&&e.history.task.equals(taskId)&&decoded.modelRun.equals(modelRunId)
                    &&originalEffect!=null&&originalEffect.length>0&&originalEffect.length<=65536,
                    "one actual returned effect for this accepted Qwen4 round required");
            JSONObject returned=object(originalEffect);
            need(Boolean.TRUE.equals(returned.get("accepted"))&&action.action.equals(returned.getString("action")),"effect not accepted for model action");
            if(Arrays.asList("click","type","scroll","back").contains(action.action))
                need("hepta.general-app-action-attempt.v1".equals(returned.getString("schema"))
                        &&taskId.equals(returned.getString("task_id"))&&e.history.ownerSha.equals(returned.getString("owner_sha256"))
                        &&e.generation.equals(returned.getString("generation"))&&e.target.equals(returned.getString("target_sha256"))
                        &&modelRunId.equals(returned.getString("model_run_id"))&&e.policy.observationId.equals(returned.getString("observation_id"))
                        &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.FALSE.equals(returned.get("physical_input"))
                        &&!returned.has("error"),"returned input effect is not this actual original attempt");
            else need(("wait".equals(action.action)||"done".equals(action.action))&&Boolean.FALSE.equals(returned.get("phone_input")),
                    "only actual returned wait/done may use the non-input result path");
            effectTaken=true;return originalEffect.clone();
        }
    }
    private static void verifyTokens(JSONArray segments,JSONObject tokenizer,JSONObject events,byte[] formatted,JSONObject receipt)throws Exception{
        long total=integer(receipt.get("total_prompt_tokens")),generated=integer(receipt.get("generated_tokens"));
        need("hepta.qwen4.segmented-tokenization.v1".equals(tokenizer.getString("schema"))
                &&"actual_loaded_fully_pinned_GGUF_vocabulary".equals(tokenizer.getString("token_id_source"))
                &&Boolean.FALSE.equals(tokenizer.get("add_special"))&&Boolean.FALSE.equals(tokenizer.get("ordinary_data_parse_special"))
                &&Boolean.TRUE.equals(tokenizer.get("sdk_formatted_bytes_equal"))&&Boolean.FALSE.equals(tokenizer.get("truncated"))
                &&total==integer(tokenizer.get("input_tokens")),"Qwen4 actual segmented tokenizer evidence differs");
        long vocab=integer(tokenizer.get("vocab_size"));need(vocab>6&&vocab<=2000000,"bounded actual vocabulary");
        JSONObject ids=tokenizer.getJSONObject("control_token_ids");Set<String> names=new HashSet<String>();
        for(Iterator<String> it=ids.keys();it.hasNext();)names.add(it.next());
        need(names.equals(new HashSet<String>(Arrays.asList(CONTROLS))),"exact Qwen4 control names required");
        Set<Long> control=new HashSet<Long>();for(String name:CONTROLS){long id=integer(ids.get(name));need(id>=0&&id<vocab&&control.add(id),"actual unique control IDs required");}
        JSONArray eog=tokenizer.getJSONArray("eog_token_ids");Set<Long> eogIds=new HashSet<Long>();
        need(eog.length()>0&&eog.length()<=32,"bounded actual EOS vocabulary");
        for(int i=0;i<eog.length();i++){long value=integer(eog.get(i));need(value>=0&&value<vocab&&eogIds.add(value)
                &&value!=integer(ids.get("<tool_call>"))&&value!=integer(ids.get("</tool_call>")),"actual EOS IDs differ");}
        need(segments.length()>0&&segments.length()<=512,"bounded complete prompt segments required");
        StringBuilder joined=new StringBuilder();long offset=0;
        for(int i=0;i<segments.length();i++){
            JSONObject segment=segments.getJSONObject(i);String value=segment.getString("text"),tag=segment.getString("tag");
            need(!value.isEmpty()&&segment.get("parse_special") instanceof Boolean&&integer(segment.get("utf8_bytes"))==bytes(value).length
                    &&sha(bytes(value)).equals(segment.getString("sha256"))&&offset==integer(segment.get("input_offset")),"segment original bytes/offset differ");
            long count=integer(segment.get("input_count"));need(count>0&&offset+count<=8192,"segment token count exceeds original context");offset+=count;
            if(Arrays.asList("message/content","tools/schema","tc/body","sys/content").contains(tag))
                need(Boolean.FALSE.equals(segment.get("parse_special")),"ordinary data must not parse control tags");
            joined.append(value);need(bytes(joined.toString()).length<=262144,"formatted prompt bound");
        }
        need(offset==total&&Arrays.equals(bytes(joined.toString()),formatted),"segments differ from complete original input");
        need("hepta.qwen4.generated-token-events.v1".equals(events.getString("schema"))
                &&generated==integer(events.get("total_generated_tokens"))&&Boolean.TRUE.equals(events.get("control_tokens_verified"))
                &&Boolean.FALSE.equals(events.get("complete_token_sequence"))&&Boolean.TRUE.equals(events.get("may_omit_incomplete_utf8_tokens")),
                "streamed events are not a complete ordinary token sequence");
        JSONArray list=events.getJSONArray("events");need(list.length()>=3&&list.length()<=2048,"bounded generated events required");
        long previous=0;int closeIndex=list.length()-1;
        if(eogIds.contains(integer(list.getJSONObject(closeIndex).get("token_id"))))closeIndex--;
        for(int i=0;i<list.length();i++){
            JSONObject event=list.getJSONObject(i);long at=integer(event.get("decoded_index")),id=integer(event.get("token_id"));
            need(at>previous&&at<=generated&&id>=0&&id<vocab,"actual generated event indices/IDs differ");previous=at;
            if(eogIds.contains(id))need(i==list.length()-1,"EOS only at final event");
            else if(control.contains(id))need((i==0&&id==integer(ids.get("<tool_call>")))
                    ||(i==closeIndex&&id==integer(ids.get("</tool_call>"))),"unexpected generated tool protocol control");
        }
        need(integer(list.getJSONObject(0).get("decoded_index"))==1
                &&integer(list.getJSONObject(0).get("token_id"))==integer(ids.get("<tool_call>"))
                &&closeIndex>0&&integer(list.getJSONObject(closeIndex).get("token_id"))==integer(ids.get("</tool_call>"))
                &&previous==generated,"actual generated XML control boundaries missing");
    }
    private static byte[] ref(File root,String name,JSONObject reference,int bound,List<MobiMindPrivateFiles.Read> held)throws Exception{
        need(new File(root,name).getPath().equals(reference.getString("file")),"native tool original path differs");
        byte[] raw=read(root,name,bound,held);
        need(raw.length==integer(reference.get("bytes"))&&sha(raw).equals(reference.getString("sha256")),"native tool original size/hash differs");return raw;
    }
    private static byte[] read(File root,String name,int bound,List<MobiMindPrivateFiles.Read> held)throws Exception{
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(new File(root,name),bound,true);held.add(read);return read.bytes;
    }
    private static JSONObject object(byte[] raw)throws Exception{
        // The original strict parser rejects duplicate keys before JSONObject conversion.
        return new JSONObject(MobiMindContract.jsonObject(raw));
    }
    private static JSONArray array(byte[] raw)throws Exception{
        byte[] a=bytes("{\"items\":"),b=bytes("}");byte[] wrapped=new byte[a.length+raw.length+b.length];
        System.arraycopy(a,0,wrapped,0,a.length);System.arraycopy(raw,0,wrapped,a.length,raw.length);System.arraycopy(b,0,wrapped,a.length+raw.length,b.length);
        return object(wrapped).getJSONArray("items");
    }
    private static long integer(Object value)throws Exception{
        need(value instanceof Integer||value instanceof Long,"exact integral JSON value required");return ((Number)value).longValue();
    }
    private static String text(byte[] raw)throws Exception{return MobiMindContract.utf8(raw);}
    private static byte[] bytes(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static String sha(byte[] raw){return GeneralAppContract.sha(raw);}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static void need(boolean value,String reason){if(!value)throw new IllegalArgumentException("QWEN4_GENERAL_TOOLS: "+reason);}
}
