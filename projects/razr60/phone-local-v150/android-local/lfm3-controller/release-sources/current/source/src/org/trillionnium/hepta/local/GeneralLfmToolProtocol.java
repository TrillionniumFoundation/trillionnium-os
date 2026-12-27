package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppBudget;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Official tool messages for the two explicitly pinned text profiles. The legacy
 * class name is retained; Qwen has its own wire, receipts and SDK template prefix.
 * This transport never grants Android permission or replaces an action gate. */
final class GeneralLfmToolProtocol {
    static final String SCHEMA="hepta.lfm3-general-tools.v1",FUNCTION="hepta_action";
    static final String MARKER="# "+SCHEMA+"\n",MAGIC="HEPTA_LFM3_TOOLS_V1\n";
    static final String OPEN="<tool_call>\n<function=hepta_action>\n<parameter=decision>\n";
    static final String CLOSE="\n</parameter>\n</function>\n</tool_call>";
    static final int MAX_PACKET=65536,MAX_HISTORY=8,MAX_HISTORY_BYTES=6144;
    private GeneralLfmToolProtocol(){}
    private static final class Dialect {
        final ModelProfile model;final String name,schema,marker,magic,prefix;final int version;
        Dialect(ModelProfile model,String name,String magic,String prefix){this(model,name,magic,prefix,1);}
        Dialect(ModelProfile model,String name,String magic,String prefix,int version){
            need(version==1||version==2);this.version=version;
            this.model=model;this.name=name;this.schema="hepta."+name+"-general-tools.v"+version;
            this.marker="# "+schema+"\n";this.magic=magic;this.prefix=prefix;
        }
        String key(){return name+"_tools";}
        String tagged(String suffix){need(suffix.endsWith(".v1"));return "hepta."+name+suffix.substring(0,suffix.length()-1)+version;}
    }
    private static final Dialect LFM_DIALECT=new Dialect(ModelProfile.LFM3,"lfm3",MAGIC,
            "<|im_start|>assistant\n<think></think>");
    private static final Dialect QWEN_DIALECT=new Dialect(ModelProfile.QWEN35_4B,"qwen35","HEPTA_QWEN35_TOOLS_V2\n",
            "<|im_start|>assistant\n<think>\n\n</think>\n\n",2);
    private static final Dialect QWEN4_DIALECT=new Dialect(ModelProfile.QWEN4_Q3_V2,"qwen4","HEPTA_QWEN4_TOOLS_V1\n",
            "<|im_start|>assistant\n<think></think>");
    private static Dialect dialect(LocalRuntimeConfig c){
        if(c==null||c.visualObservationOnly)return null;
        if(c.profile==LFM_DIALECT.model)return LFM_DIALECT;
        if(c.profile==QWEN_DIALECT.model)return QWEN_DIALECT;
        if(c.profile==QWEN4_DIALECT.model)return QWEN4_DIALECT;
        return null;
    }
    static boolean enabled(LocalRuntimeConfig c){return dialect(c)!=null;}
    static boolean isToolGrammar(String text){return text!=null
            &&(text.startsWith(LFM_DIALECT.marker)||text.startsWith(QWEN_DIALECT.marker)||text.startsWith(QWEN4_DIALECT.marker));}
    static String system(LocalRuntimeConfig c,String original){
        if(!enabled(c))return original;
        String from="Return one JSON action from the supplied grammar.";
        need(original!=null&&original.indexOf(from)>=0&&original.indexOf(from)==original.lastIndexOf(from));
        return original.replace(from,"Call hepta_action exactly once. Its decision argument is one current action from the supplied schema. Use the official tool-call format; the runtime binds and validates the decision before any effect.");
    }
    /** Only this Run's returned accepted effects enter its bounded dialogue. */
    static final class History {
        final String task,owner,ownerSha;private final Dialect dialect;
        private final int maxRounds;
        private String generation,target,pkg;
        private int lastStep;
        private final List<Entry> entries=new ArrayList<>();
        private final Set<String> recordedModels=new HashSet<>();
        History(String task,String ownerSha,String owner){this(task,ownerSha,owner,LFM_DIALECT,GeneralAppBudget.STANDARD.maxRounds);}
        History(String task,String ownerSha,String owner,int maxRounds){this(task,ownerSha,owner,LFM_DIALECT,maxRounds);}
        History(String task,String ownerSha,String owner,LocalRuntimeConfig config){this(task,ownerSha,owner,dialect(config),GeneralAppBudget.STANDARD.maxRounds);}
        History(String task,String ownerSha,String owner,LocalRuntimeConfig config,int maxRounds){this(task,ownerSha,owner,dialect(config),maxRounds);}
        private History(String task,String ownerSha,String owner,Dialect dialect,int maxRounds){
            need(dialect!=null&&id(task)&&hash(ownerSha)&&owner!=null&&utf8(owner).length>0&&utf8(owner).length<=1600
                    &&ownerSha.equals(sha(owner))
                    &&(maxRounds==GeneralAppBudget.STANDARD.maxRounds||maxRounds==GeneralAppBudget.EXTENDED.maxRounds));
            this.task=task;this.ownerSha=ownerSha;this.owner=owner;this.dialect=dialect;this.maxRounds=maxRounds;
        }
        Exchange request(DecisionGrammar policy,String prompt,String system,JSONObject observed)throws Exception{
            need(policy!=null&&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(policy.schema)&&policy.authorization!=null
                    &&policy.lfm3Tools==null&&observed!=null&&Boolean.TRUE.equals(observed.get("complete"))
                    &&"hepta.general-app-observation.v1".equals(observed.getString("schema"))
                    &&task.equals(observed.getString("task_id"))&&ownerSha.equals(observed.getString("owner_sha256"))
                    &&policy.observationId.equals(observed.getString("observation_id")));
            String gen=observed.getString("generation"),t=observed.getString("target_sha256");
            need(gen.length()>0&&utf8(gen).length<=128&&hash(t));
            JSONObject current=new JSONObject(prompt);
            need(owner.equals(current.getString("owner"))&&policy.observationId.equals(current.getString("observation_id"))
                    &&policy.currentPackage.equals(current.getString("package")));
            if(generation!=null)need(generation.equals(gen)&&target.equals(t)&&pkg.equals(policy.currentPackage));
            List<Entry> kept=new ArrayList<>();int used=0;
            for(int i=entries.size()-1;i>=0&&kept.size()<MAX_HISTORY;i--){
                Entry entry=entries.get(i);if(used+entry.bytes>MAX_HISTORY_BYTES)break;
                used+=entry.bytes;kept.add(0,entry);
            }
            need(entries.isEmpty()||!kept.isEmpty());
            Exchange result=new Exchange(this,policy,prompt,system,gen,t,kept,entries.size()-kept.size());
            generation=gen;target=t;pkg=policy.currentPackage;return result;
        }
        void record(int step,Decoded decoded,JSONObject returned)throws Exception{
            need(step>lastStep&&step<=maxRounds&&entries.size()<maxRounds&&decoded!=null&&decoded.exchange.history==this
                    &&!decoded.recorded&&!recordedModels.contains(decoded.modelRun));
            Exchange e=decoded.exchange;ActionDecision a=decoded.action;
            need(generation.equals(e.generation)&&target.equals(e.target)&&pkg.equals(e.policy.currentPackage)
                    &&returned!=null&&Boolean.TRUE.equals(returned.get("accepted"))&&a.action.equals(returned.getString("action")));
            boolean input=Arrays.asList("click","type","scroll","back").contains(a.action);
            if(input)need("hepta.general-app-action-attempt.v1".equals(returned.getString("schema"))
                    &&task.equals(returned.getString("task_id"))&&ownerSha.equals(returned.getString("owner_sha256"))
                    &&generation.equals(returned.getString("generation"))&&target.equals(returned.getString("target_sha256"))
                    &&decoded.modelRun.equals(returned.getString("model_run_id"))&&e.policy.observationId.equals(returned.getString("observation_id"))
                    &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.FALSE.equals(returned.get("physical_input"))
                    &&!returned.has("error"));
            else need(("wait".equals(a.action)||"done".equals(a.action))&&Boolean.FALSE.equals(returned.get("phone_input")));
            JSONObject result=new JSONObject().put("schema",dialect.tagged("-accepted-tool-result.v1"))
                    .put("task_id",task).put("owner_sha256",ownerSha).put("generation",generation).put("target_sha256",target)
                    .put("source_observation_id",e.policy.observationId).put("model_run_id",decoded.modelRun)
                    .put("action",a.action).put("accepted",true).put("returned_receipt_sha256",sha(returned.toString()))
                    .put("finished_elapsed_ms",returned.has("finished_elapsed_ms")?returned.get("finished_elapsed_ms"):JSONObject.NULL)
                    .put("input_action",input).put("business_success_verified",false);
            // An accepted done proposal can still fail the controller's completion check.
            // Preserve that rejection in the tool reply without granting completion authority.
            if(returned.has("completion_accepted")||returned.has("completion_feedback")){
                need("done".equals(a.action)&&returned.has("completion_accepted")&&returned.has("completion_feedback")
                        &&Boolean.FALSE.equals(returned.get("completion_accepted"))
                        &&returned.get("completion_feedback") instanceof String);
                result.put("completion_accepted",false).put("completion_feedback",returned.getString("completion_feedback"));
            }
            Entry entry=new Entry(decoded.modelRun,e.policy.observationId,"{\"decision\":"+decoded.wireDecision()+"}","","",result.toString());
            need(entry.bytes<=MAX_HISTORY_BYTES);
            entries.add(entry);recordedModels.add(decoded.modelRun);decoded.recorded=true;lastStep=step;
        }
    }
    private static final class Entry {
        final String[] fields;final int bytes;
        Entry(String... values){fields=values.clone();int n=0;for(String value:fields)n+=utf8(value).length;bytes=n;}
    }
    static final class Exchange {
        final History history;final DecisionGrammar policy,transport;
        final String prompt,system,generation,target,tools,toolsSha,grammar,packetSha;
        final int historyEntries,historyOmitted,messageCount,toolResults;
        private final byte[] packet;
        Exchange(History history,DecisionGrammar policy,String prompt,String system,String generation,String target,List<Entry> entries,int omitted)throws Exception{
            this.history=history;this.policy=policy;this.prompt=prompt;this.system=system;this.generation=generation;this.target=target;
            need(prompt!=null&&utf8(prompt).length<=10000&&system!=null&&utf8(system).length<=4096);
            String compact=compactDecision()?Qwen35CompactDecision.grammar(policy,new JSONObject(prompt)):compactPolicy(policy,history.dialect);
            need(compact.startsWith("root ::= ")&&compact.indexOf("\nroot ::=")<0);
            grammar=history.dialect.marker+"root ::= "+literal(OPEN)+" decision "+literal(CLOSE)+"\n"+"decision ::= "+compact.substring("root ::= ".length());
            tools=tools(policy,new JSONObject(prompt),compactDecision(),history.dialect);toolsSha=sha(tools);transport=policy.forLfm3Transport(this);
            historyEntries=entries.size();historyOmitted=omitted;messageCount=historyEntries==0?2:3+2*historyEntries;
            toolResults=historyEntries==0?0:historyEntries+(history.dialect==QWEN4_DIALECT?0:1);
            ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(utf8(history.dialect.magic));
            for(String field:new String[]{history.dialect.schema,history.task,policy.observationId,history.ownerSha,target,generation,policy.sha256,
                    transport.sha256,sha(prompt),sha(system),tools,history.owner,Integer.toString(omitted),Integer.toString(entries.size())})wire(out,field);
            for(Entry entry:entries)for(String field:entry.fields)wire(out,field);
            out.write(utf8("END\n"));packet=out.toByteArray();need(packet.length<=MAX_PACKET);packetSha=GeneralAppContract.sha(packet);
        }
        byte[] packet(){return packet.clone();}
        boolean qwen4(){return history.dialect==QWEN4_DIALECT;}
        boolean compactDecision(){return history.dialect==QWEN_DIALECT&&history.dialect.version==2;}
        String metadataKey(){return history.dialect.key();}
        String transportSchema(){return history.dialect.schema;}
        void requireRequest(LocalRuntimeConfig config,String task,String prompt,String system,DecisionGrammar grammar){
            need(dialect(config)==history.dialect&&history.task.equals(task)&&this.prompt.equals(prompt)&&this.system.equals(system)
                    &&grammar==transport&&grammar.lfm3Tools==this&&grammar.authorization==policy.authorization
                    &&grammar.targets==policy.targets&&packetSha.equals(GeneralAppContract.sha(packet)));
        }
        Decoded decode(String raw,String modelRun)throws Exception{
            need(id(modelRun)&&raw!=null&&utf8(raw).length<=16384&&raw.startsWith(OPEN)&&raw.endsWith(CLOSE));
            String wire=raw.substring(OPEN.length(),raw.length()-CLOSE.length());
            String normalized=compactDecision()?Qwen35CompactDecision.normalize(wire,policy):wire;
            ActionDecision action=ActionDecision.parse(normalized,ActionDecision.GENERAL_APP_ACTION_SCHEMA);
            need(policy.observationId.equals(action.observationId)&&policy.currentPackage.equals(action.packageName)
                    &&policy.actions.contains(action.action));
            JSONObject current=new JSONObject(prompt);
            if("click".equals(action.action)||"type".equals(action.action)){
                need(policy.targets.matches(action.observationId,action.packageName,action.nodeId,action.nodeLabel));
                need(contains(current.getJSONArray("click".equals(action.action)?"allowed_click":"editable_nodes"),action.nodeId));
            }else if("scroll".equals(action.action))need(policy.targets.matches(action.observationId,action.packageName,action.nodeId,action.nodeLabel)
                    &&policy.scrollDirections.containsKey(action.nodeId)&&policy.scrollDirections.get(action.nodeId).contains(action.direction));
            else if("back".equals(action.action))need(current.getBoolean("back_available"));
            else if("done".equals(action.action))need(policy.doneStatuses.contains(action.status));
            need(action.reason.codePointCount(0,action.reason.length())<=reasonLimit(history.dialect));
            return new Decoded(this,modelRun,raw,normalized,action);
        }
        void verifyNative(JSONObject nativeResult,File run)throws Exception{
            need(!qwen4()&&!nativeResult.has("qwen4_tools"));
            need(!nativeResult.has(history.dialect==LFM_DIALECT?"qwen35_tools":"lfm3_tools"));
            JSONObject n=nativeResult.getJSONObject(metadataKey());
            need(history.dialect.tagged("-tools.native-template.v1").equals(n.getString("schema"))
                    &&new File(run,"tool-dialogue.txt").getPath().equals(n.getString("dialogue_file"))
                    &&packetSha.equals(n.getString("dialogue_sha256"))&&packet.length==n.getLong("dialogue_bytes")
                    &&history.task.equals(n.getString("task_id"))&&policy.observationId.equals(n.getString("observation_id"))
                    &&history.ownerSha.equals(n.getString("owner_sha256"))&&target.equals(n.getString("target_sha256"))
                    &&generation.equals(n.getString("background_generation"))&&policy.sha256.equals(n.getString("controller_grammar_sha256"))
                    &&transport.sha256.equals(n.getString("transport_grammar_sha256"))&&toolsSha.equals(n.getString("tools_json_sha256"))
                    &&historyEntries==n.getInt("history_entries")&&historyOmitted==n.getInt("history_omitted")
                    &&messageCount==n.getInt("message_count")&&historyEntries==n.getInt("assistant_tool_call_count")
                    &&toolResults==n.getInt("tool_result_count")&&Boolean.FALSE.equals(n.get("enable_thinking"))
                    &&Boolean.FALSE.equals(n.get("parallel_tool_calls"))&&Boolean.TRUE.equals(n.get("generation_prefix_verified"))
                    &&Boolean.TRUE.equals(n.get("input_metadata_unchanged"))
                    &&"controller_xml_gbnf".equals(n.getString("sampler_grammar_source"))
                    &&new File(run,"formatted-prompt.txt").getPath().equals(n.getString("formatted_prompt_file"))
                    &&nativeResult.getString("formatted_prompt_sha256").equals(n.getString("formatted_prompt_sha256"))
                    &&n.getLong("formatted_prompt_bytes")>0&&n.getJSONObject("sdk_auto_grammar")!=null);
            List<MobiMindPrivateFiles.Read> originals=new ArrayList<>();
            need(Arrays.equals(packet,readOriginal(new File(run,"tool-dialogue.txt"),MAX_PACKET,originals))
                    &&Arrays.equals(utf8(policy.text),readOriginal(new File(run,"controller-grammar.gbnf"),65536,originals)));
            byte[] formatted=readOriginal(new File(run,"formatted-prompt.txt"),262144,originals);
            need(formatted.length==n.getLong("formatted_prompt_bytes")
                    &&GeneralAppContract.sha(formatted).equals(n.getString("formatted_prompt_sha256"))
                    &&new String(formatted,StandardCharsets.UTF_8).endsWith(history.dialect.prefix));
            JSONObject auto=n.getJSONObject("sdk_auto_grammar");
            need(new File(run,"tool-sdk-grammar.json").getPath().equals(auto.getString("file")));
            byte[] autoBytes=readOriginal(new File(run,"tool-sdk-grammar.json"),1048576,originals);
            need(autoBytes.length==auto.getLong("bytes")&&GeneralAppContract.sha(autoBytes).equals(auto.getString("sha256")));
            JSONObject actual=new JSONObject(new String(autoBytes,StandardCharsets.UTF_8));
            need(history.dialect.tagged("-sdk-tool-grammar.v1").equals(actual.getString("schema"))
                    &&actual.getInt("grammar_type")==auto.getInt("grammar_type")&&actual.get("lazy").equals(auto.get("lazy"))
                    &&actual.getJSONArray("triggers").length()==auto.getInt("trigger_count")
                    &&actual.getJSONArray("preserved_tokens").length()==auto.getInt("preserved_token_count"));
            requireSdkText(actual,auto,"grammar");requireSdkText(actual,auto,"generation_prompt");
            need(actual.get("generation_prompt").equals(auto.get("generation_prompt")));
            for(MobiMindPrivateFiles.Read value:originals)value.unchangedPath();
        }
        JSONObject requestEvidence(File run,Decoded decoded,byte[] normalization)throws Exception{
            return new JSONObject().put("schema",history.dialect.tagged("-tools.request-binding.v1"))
                    .put("dialogue_file",new File(run,"tool-dialogue.txt").getPath()).put("dialogue_sha256",packetSha).put("dialogue_bytes",packet.length)
                    .put("controller_grammar_file",new File(run,"controller-grammar.gbnf").getPath())
                    .put("controller_grammar_bytes",utf8(policy.text).length)
                    .put("controller_grammar_sha256",policy.sha256).put("transport_grammar_sha256",transport.sha256).put("tools_json_sha256",toolsSha)
                    .put("history_entries",historyEntries).put("history_omitted",historyOmitted)
                    .put("normalization_available",decoded!=null)
                    .put("normalized_action_file",new File(run,"normalized-action.json").getPath())
                    .put("normalized_action_sha256",decoded==null?JSONObject.NULL:sha(decoded.normalized))
                    .put("normalized_action_bytes",decoded==null?JSONObject.NULL:utf8(decoded.normalized).length)
                    .put("normalization_file",new File(run,"tool-normalization.json").getPath())
                    .put("normalization_sha256",normalization==null?JSONObject.NULL:GeneralAppContract.sha(normalization))
                    .put("normalization_bytes",normalization==null?JSONObject.NULL:normalization.length);
        }
    }
    static final class Decoded {
        final Exchange exchange;final String modelRun,raw,normalized;final ActionDecision action;private boolean recorded;
        Decoded(Exchange exchange,String modelRun,String raw,String normalized,ActionDecision action){this.exchange=exchange;this.modelRun=modelRun;this.raw=raw;this.normalized=normalized;this.action=action;}
        String metadataKey(){return exchange.metadataKey();}
        String wireDecision(){return exchange.compactDecision()?raw.substring(OPEN.length(),raw.length()-CLOSE.length()):normalized;}
        JSONObject evidence()throws Exception{
            Exchange e=exchange;
            JSONObject result=new JSONObject().put("schema",e.history.dialect.tagged("-tools.normalization.v1")).put("task_id",e.history.task)
                    .put("observation_id",e.policy.observationId).put("model_run_id",modelRun).put("owner_sha256",e.history.ownerSha)
                    .put("target_sha256",e.target).put("background_generation",e.generation)
                    .put("controller_grammar_sha256",e.policy.sha256).put("transport_grammar_sha256",e.transport.sha256)
                    .put("dialogue_sha256",e.packetSha).put("tools_json_sha256",e.toolsSha)
                    .put("raw_xml_sha256",sha(raw)).put("raw_xml_bytes",utf8(raw).length)
                    .put("normalized_action_sha256",sha(normalized)).put("normalized_action_bytes",utf8(normalized).length)
                    .put("function_name",FUNCTION).put("parse_strategy",e.compactDecision()?"qwen35_compact_same_policy_xml_decision":e.qwen4()?"qwen4_segmented_sdk_xml_decision":"sdk_non_thinking_xml_decision")
                    .put("assistant_content","").put("assistant_reasoning_content","")
                    .put("arguments",new JSONObject().put("decision",new JSONObject(normalized)));
            if(e.compactDecision())result.put("wire_arguments",new JSONObject().put("decision",new JSONObject(wireDecision())))
                    .put("binding_source","same_immutable_controller_policy")
                    .put("restored_fields",new JSONArray(action.nodeId==null?Arrays.asList("observation_id","package")
                            :Arrays.asList("observation_id","package","node_label")));
            return result;
        }
    }
    private static int reasonLimit(Dialect dialect){return dialect==LFM_DIALECT?96:24;}
    /** Restore only LFM's original reason budget after whitespace compaction.
     * The current action domain and original policy object remain unchanged. */
    private static String compactPolicy(DecisionGrammar policy,Dialect dialect){
        String value=policy.compactReasonAndWhitespace().text;
        if(dialect!=LFM_DIALECT)return value;
        String compactRule="reason-string ::= "+literal("\"")+" json-char{1,24} "+literal("\"")+"\n";
        String originalRule="reason-string ::= "+literal("\"")+" json-char{1,"+reasonLimit(dialect)+"} "+literal("\"")+"\n";
        need(policy.text.indexOf(originalRule)>=0&&policy.text.indexOf(originalRule)==policy.text.lastIndexOf(originalRule)
                &&value.indexOf(compactRule)>=0&&value.indexOf(compactRule)==value.lastIndexOf(compactRule));
        return value.replace(compactRule,originalRule);
    }
    private static String tools(DecisionGrammar policy,JSONObject prompt,boolean compact,Dialect dialect)throws Exception{
        JSONArray alternatives=new JSONArray();
        for(String action:policy.actions){
            need(Arrays.asList("click","type","scroll","back","wait","done","calculate").contains(action));
            JSONObject properties=new JSONObject().put("reason",string().put("minLength",1).put("maxLength",reasonLimit(dialect)))
                    .put("action",string().put("const",action));
            JSONArray required=new JSONArray(Arrays.asList("reason","action"));
            if(!compact){properties.put("observation_id",string().put("const",policy.observationId))
                    .put("package",string().put("const",policy.currentPackage));required.put("observation_id").put("package");}
            if("click".equals(action)||"type".equals(action)||"scroll".equals(action)){
                JSONArray ids="scroll".equals(action)?new JSONArray(policy.scrollDirections.keySet())
                        :prompt.getJSONArray("click".equals(action)?"allowed_click":"editable_nodes");
                if(dialect==LFM_DIALECT&&"click".equals(action))
                    ids=GeneralAppReadOnlySearchHint.orderedClicks(policy.currentPackage,policy.observationId,
                            policy.actions,policy.targets.labels,prompt,ids);
                JSONArray labels=new JSONArray();for(int i=0;i<ids.length();i++){
                    String id=ids.getString(i),label=policy.targets.labels.get(id);need(label!=null);labels.put(label);
                }
                properties.put("node_id",string().put("enum",ids));required.put("node_id");
                if(!compact){properties.put("node_label",string().put("enum",labels));required.put("node_label");}
            }
            if("calculate".equals(action)){properties.put("expression",string().put("minLength",1).put("maxLength",160));required.put("expression");}
            if("type".equals(action)){properties.put("text",string().put("maxLength",GeneralAppTextContract.TYPE_MAX_SCALARS));required.put("text");}
            if("scroll".equals(action)){
                Set<String> directions=new java.util.TreeSet<>();for(List<String> values:policy.scrollDirections.values())directions.addAll(values);
                properties.put("direction",string().put("enum",new JSONArray(directions)));required.put("direction");
            }
            if("wait".equals(action)){properties.put("duration_ms",new JSONObject().put("type","integer").put("minimum",100).put("maximum",2000));required.put("duration_ms");}
            if("done".equals(action)){properties.put("status",string().put("enum",new JSONArray(policy.doneStatuses)))
                    .put("summary",string().put("maxLength",1024));required.put("status").put("summary");}
            if("done".equals(action)&&!policy.singleAxReadPartialSummaries().isEmpty()){
                need(policy.doneStatuses.equals(new java.util.TreeSet<String>(Arrays.asList("partial","failure"))));
                JSONObject partial=new JSONObject(properties.toString()).put("status",string().put("const","partial"))
                        .put("summary",string().put("maxLength",1024).put("enum",new JSONArray(policy.singleAxReadPartialSummaries())));
                alternatives.put(new JSONObject().put("type","object").put("properties",partial).put("required",required).put("additionalProperties",false));
                properties.put("status",string().put("const","failure"));
            }
            alternatives.put(new JSONObject().put("type","object").put("properties",properties).put("required",required).put("additionalProperties",false));
        }
        JSONObject parameters=new JSONObject().put("type","object").put("properties",new JSONObject().put("decision",new JSONObject().put("type","object").put("oneOf",alternatives)))
                .put("required",new JSONArray(Collections.singletonList("decision"))).put("additionalProperties",false);
        String description="Propose one action for the currently observed owned background App. The runtime checks the original policy, current page and user permission before any effect. Returned acceptance alone is not business completion.";
        if(dialect==LFM_DIALECT)description=GeneralAppReadOnlyDismissHint.describe(description,
                policy.currentPackage,policy.observationId,policy.actions,policy.targets.labels,prompt);
        if(dialect==LFM_DIALECT)description=GeneralAppReadOnlySearchHint.describe(description,
                policy.currentPackage,policy.observationId,policy.actions,policy.targets.labels,prompt);
        String value=new JSONArray().put(new JSONObject().put("type","function").put("function",new JSONObject().put("name",FUNCTION)
                .put("description",description)
                .put("parameters",parameters))).toString();need(utf8(value).length<=24576);return value;
    }
    private static JSONObject string()throws Exception{return new JSONObject().put("type","string");}
    private static byte[] readOriginal(File path,int maximum,List<MobiMindPrivateFiles.Read> originals)throws Exception{
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,maximum,true);originals.add(read);return read.bytes;
    }
    private static void requireSdkText(JSONObject actual,JSONObject metadata,String field)throws Exception{
        Object value=actual.get(field);
        if(value==JSONObject.NULL)need(metadata.get(field+"_sha256")==JSONObject.NULL&&metadata.getLong(field+"_bytes")==0);
        else need(value instanceof String&&utf8((String)value).length==metadata.getLong(field+"_bytes")
                &&sha((String)value).equals(metadata.getString(field+"_sha256")));
    }
    private static boolean contains(JSONArray array,String wanted)throws Exception{for(int i=0;i<array.length();i++)if(wanted.equals(array.getString(i)))return true;return false;}
    private static void wire(ByteArrayOutputStream out,String value)throws Exception{byte[] b=utf8(value);need(value.indexOf('\0')<0);out.write(utf8(Integer.toString(b.length)+":"));out.write(b);out.write('\n');}
    private static String literal(String value){return "\""+value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
    private static byte[] utf8(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static String sha(String value){return GeneralAppContract.sha(utf8(value));}
    private static boolean id(String value){return value!=null&&value.matches("[0-9a-f]{32}");}
    private static boolean hash(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static void need(boolean value){if(!value)throw new IllegalArgumentException("GENERAL_APP_LFM_TOOLS_BINDING");}
}
