package org.trillionnium.hepta.local;

import java.util.*;
import org.json.*;

/** JSON schema from the same immutable General action domain used by GBNF. */
final class LiteRtDecisionSchema {
    static final class Domain {
        final Set<String> clicks,edits;
        Domain(DecisionGrammar grammar,Set<String> clicks,Set<String> edits){
            this.clicks=copy(grammar.actions.contains("click")?clicks:Collections.<String>emptySet());
            this.edits=copy(grammar.actions.contains("type")?edits:Collections.<String>emptySet());
            for(String id:this.clicks)LiteRt021Contract.require(grammar.targets.labels.containsKey(id),"click label missing");
            for(String id:this.edits)LiteRt021Contract.require(grammar.targets.labels.containsKey(id),"type label missing");
        }
        private static Set<String> copy(Set<String> source){return Collections.unmodifiableSet(new TreeSet<String>(source));}
    }
    private static JSONObject string()throws JSONException{return new JSONObject().put("type","string");}
    private static JSONObject exact(String value)throws JSONException{return string().put("const",value);}
    private static JSONObject common(DecisionGrammar g,String action)throws JSONException{
        return new JSONObject().put("reason",string().put("minLength",1).put("maxLength",96))
                .put("action",exact(action)).put("observation_id",exact(g.observationId)).put("package",exact(g.currentPackage));
    }
    private static JSONObject branch(JSONObject properties,String... extra)throws JSONException{
        JSONArray required=new JSONArray(Arrays.asList("reason","action","observation_id","package"));
        for(String key:extra)required.put(key);
        return new JSONObject().put("type","object").put("properties",properties).put("required",required).put("additionalProperties",false);
    }
    private static boolean requires(JSONObject branch,String key)throws JSONException{
        JSONArray names=branch.getJSONArray("required");
        for(int i=0;i<names.length();i++)if(key.equals(names.getString(i)))return true;
        return false;
    }
    static void provePairwiseDisjoint(JSONArray branches)throws JSONException{
        for(int i=0;i<branches.length();i++)for(int j=i+1;j<branches.length();j++){
            JSONObject a=branches.getJSONObject(i),b=branches.getJSONObject(j);
            JSONObject ap=a.getJSONObject("properties"),bp=b.getJSONObject("properties");
            LiteRt021Contract.require(requires(a,"action")&&requires(b,"action"),"action discriminator must be required");
            String aa=ap.getJSONObject("action").getString("const"),ba=bp.getJSONObject("action").getString("const");
            if(aa.equals(ba)){
                if("done".equals(aa)){
                    LiteRt021Contract.require(requires(a,"status")&&requires(b,"status"),"done split requires status discriminator");
                    String as=ap.getJSONObject("status").getString("const"),bs=bp.getJSONObject("status").getString("const");
                    LiteRt021Contract.require(new TreeSet<String>(Arrays.asList(as,bs)).equals(
                            new TreeSet<String>(Arrays.asList("partial","failure"))),"done split must be disjoint partial/failure");
                    continue;
                }
                LiteRt021Contract.require(requires(a,"node_id")&&requires(b,"node_id")
                        &&!ap.getJSONObject("node_id").getString("const").equals(bp.getJSONObject("node_id").getString("const")),
                        "same-action branches must have distinct required node IDs");
            }
        }
    }

    /** The existing calculate-only GBNF domain, mapped without an answer or input key. */
    private static String calculate(DecisionGrammar g,Domain domain)throws JSONException{
        LiteRt021Contract.require(domain==null&&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(g.schema)
                &&g.authorization!=null&&g.authorization.allows("click")&&g.lfm3Tools==null
                &&GeneralAppCalculatorResult.PACKAGE.equals(g.currentPackage)
                &&g.targets.labels.isEmpty()&&g.scrollDirections.isEmpty()&&g.submitNodes.isEmpty()
                &&g.fixedIntentTargets.isEmpty()&&g.doneStatuses.isEmpty()&&!g.successAllowed
                &&g.text.equals(DecisionGrammar.calculatorPlanningRules(g.observationId,g.currentPackage)),
                "original calculate-only planning domain required");
        JSONObject p=common(g,"calculate").put("expression",string().put("minLength",1).put("maxLength",160));
        // Original ActionDecision and ToolPlan validate lexical form and owner AST after the callback.
        JSONArray branches=new JSONArray().put(branch(p,"expression"));
        String wire=new JSONObject().put("$schema","https://json-schema.org/draft/2020-12/schema").put("anyOf",branches).toString();
        LiteRt021Contract.bytes(wire,65536);return wire;
    }

    static String create(DecisionGrammar g,Domain domain){
        try{
            if(g!=null&&g.actions.equals(Collections.singletonList("calculate")))return calculate(g,domain);
            LiteRt021Contract.require(g!=null&&domain!=null&&ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(g.schema)
                    &&g.authorization!=null&&g.lfm3Tools==null,"actual General AX action domain required");
            JSONArray branches=new JSONArray();
            for(String action:g.actions){
                if("click".equals(action)||"type".equals(action)){
                    Set<String> ids="click".equals(action)?domain.clicks:domain.edits;
                    for(String id:ids){
                        JSONObject p=common(g,action).put("node_id",exact(id)).put("node_label",exact(g.targets.labels.get(id)));
                        if("type".equals(action))p.put("text",string().put("minLength",0).put("maxLength",GeneralAppTextContract.TYPE_MAX_SCALARS));
                        branches.put("type".equals(action)?branch(p,"node_id","node_label","text"):branch(p,"node_id","node_label"));
                    }
                }else if("scroll".equals(action)){
                    for(Map.Entry<String,List<String>> row:g.scrollDirections.entrySet()){
                        JSONObject p=common(g,action).put("node_id",exact(row.getKey()))
                                .put("node_label",exact(g.targets.labels.get(row.getKey())))
                                .put("direction",string().put("enum",new JSONArray(row.getValue())));
                        branches.put(branch(p,"node_id","node_label","direction"));
                    }
                }else if("back".equals(action)){branches.put(branch(common(g,action)));}
                else if("wait".equals(action)){
                    branches.put(branch(common(g,action).put("duration_ms",new JSONObject().put("type","integer").put("minimum",100).put("maximum",2000)),"duration_ms"));
                }else if("done".equals(action)){
                    if(g.singleAxReadPartialSummaries().isEmpty()){
                        branches.put(branch(common(g,action).put("status",string().put("enum",new JSONArray(g.doneStatuses)))
                                .put("summary",string().put("minLength",1).put("maxLength",1024)),"status","summary"));
                    }else{
                        LiteRt021Contract.require(g.doneStatuses.equals(new TreeSet<String>(Arrays.asList("partial","failure"))),
                                "single AX read cannot add a completion status");
                        branches.put(branch(common(g,action).put("status",exact("partial"))
                                .put("summary",string().put("minLength",1).put("maxLength",1024)
                                        .put("enum",new JSONArray(g.singleAxReadPartialSummaries()))),"status","summary"));
                        branches.put(branch(common(g,action).put("status",exact("failure"))
                                .put("summary",string().put("minLength",1).put("maxLength",1024)),"status","summary"));
                    }
                }else throw new IllegalArgumentException("unsupported LiteRT action domain: "+action);
            }
            LiteRt021Contract.require(branches.length()>0,"empty current action domain");
            provePairwiseDisjoint(branches);
            String value=new JSONObject().put("$schema","https://json-schema.org/draft/2020-12/schema").put("anyOf",branches).toString();
            LiteRt021Contract.bytes(value,65536);return value;
        }catch(JSONException failure){throw new IllegalStateException("cannot serialize exact action schema",failure);}
    }
    private LiteRtDecisionSchema(){}
}
