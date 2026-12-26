package org.trillionnium.hepta.local;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Independent read-only result contract for the selected-App route.
 * It keeps the native AX3000T contract and adds read-only literal search. No
 * model field, action receipt, serialized identifier or reported success can
 * supply an observed price or authorize an action. GeneralAppObservation is
 * the production caller, after its existing complete two-graph capture.
 */
final class GeneralAppProductResult {
    static final String SCHEMA="hepta.general-app-product-result.v1";
    static final String RECOGNITION="complete_literal_native_ax3000t_price.v1";
    static final String READ_ONLY_RECOGNITION="complete_literal_native_product_read_only_report.v2";
    static final long VERSION=20261010L;
    static final String BASE_APK="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
    private GeneralAppProductResult(){}

    static NativeAppGoal recognize(String owner,String pkg){
        if(!NativeAppGoal.XIAOMI_PACKAGE.equals(pkg))return null;
        try{
            NativeAppGoal goal=NativeAppGoal.parse(owner,pkg);
            return goal!=null&&NativeAppGoal.PRODUCT_PRICE.equals(goal.kind)&&(RECOGNITION.equals(goal.recognition)||READ_ONLY_RECOGNITION.equals(goal.recognition))
                    &&NativeAppGoal.PRODUCT_MODEL.equals(goal.productModel)&&goal.orderPreview==null?goal:null;
        }catch(IllegalArgumentException unsupported){return null;}
    }

    static ProductRequest request(String owner,String pkg){return ProductRequest.parse(owner,pkg);}

    /** Context consists of current General records, not a native Frame or
     * native AX receipt. Nodes are the complete General graph's actual fields. */
    static Map<String,Object> inspect(String owner,String pkg,Map<String,Object> context,List<?> nodes){
        return inspect(owner,pkg,context,nodes,null,-1,false);
    }
    static Map<String,Object> inspect(String owner,String pkg,Map<String,Object> context,List<?> nodes,
            GeneralAppProductQuery.Progress progress,long now,boolean cancelled){
        return inspect(owner,pkg,context,nodes,progress,null,now,cancelled);
    }
    static Map<String,Object> inspect(String owner,String pkg,Map<String,Object> context,List<?> nodes,
            GeneralAppProductQuery.Progress progress,GeneralAppProductDetail.Progress detail,long now,boolean cancelled){
        ProductRequest goal=request(owner,pkg);
        Map<String,Object> result=base(goal!=null);
        if(goal==null)return finish(result,"no_complete_supported_price_request");
        result.put("owner_sha256",goal.ownerSha256);result.put("goal_contract_sha256",goal.contractSha256);
        result.put("recognition",goal.recognition);
        if(goal.detailRequired){result.put("detail_required",true);result.put("search_component_verified",false);}
        if(goal.specificationsRequired){result.put("specifications_required",true);result.put("visible_specification_fields_verified",false);
            result.put("complete_specification_catalog_verified",false);}
        if(!goal.legacy){result.put("query_parameter_sources",goal.evidence());result.put("search_result_fact_verified",false);
            result.put("verification_scope","this task typed, read back and submitted the literal query; current search-card titles and displayed prices or explicit empty results");}
        if(!validContext(goal,context))return finish(result,"current_general_window_binding_required");
        for(String key:new String[]{"task_id","generation","authorization_sha256","target_sha256","observation_id",
                "graph_sha256","window_set_sha256","display_id","window_id","task_id_android","profile_user_id",
                "profile_user_serial","full_uid","started_elapsed_ms","completed_elapsed_ms","window_before","window_after"})
            result.put(key,context.get(key));
        List<?> box=(List<?>)context.get("window_bounds");int[] bounds=new int[4];
        for(int i=0;i<4;i++)bounds[i]=((Number)box.get(i)).intValue();
        if(goal.detailRequired&&detail!=null&&detail.hasAccepted()){
            Map<String,Object> actual=detail.facts(context,nodes,now,cancelled);
            if(actual==null)return finish(result,"selected_current_detail_title_price_and_text_required");
            if(goal.specificationsRequired){
                Map<String,Object> specifications=ProductSpecificationFields.inspect(actual);
                if(specifications==null)return finish(result,"selected_current_detail_visible_specification_fields_required");
                result.put("visible_specification_fields",specifications);result.put("visible_specification_fields_verified",true);
            }
            result.put("result_fields",actual);result.put("observed_apk_version",VERSION);result.put("observed_base_apk_sha256",BASE_APK);
            result.put("displayed_price_fact_verified",true);result.put("this_task_submitted_query_verified",true);
            result.put("search_component_verified",true);result.put("detail_page_verified",true);
            result.put("detail_selection",detail.proof());result.put("query_provenance",detail.query());
            result.put("verification_scope",goal.specificationsRequired
                    ?"this task submitted the literal query; one model-selected result card; current same-title detail price and visible labeled specification fields; selected SKU and complete catalogue not verified"
                    :"this task submitted the literal query; one model-selected result card; current same-title detail display price and visible detail text");
            result.put("verified",true);return finish(result,goal.specificationsRequired
                    ?"this_task_selected_current_detail_and_visible_specifications_independently_verified"
                    :"this_task_selected_current_detail_independently_verified");
        }
        Map<String,Object> facts=goal.legacy?XiaomiSearchCardFacts.inspect(nodes,pkg,number(context,"window_id").intValue(),bounds)
                :XiaomiProductSearchResults.inspect(nodes,pkg,number(context,"window_id").intValue(),bounds,goal.query);
        if(facts==null)return finish(result,"complete_unique_current_search_card_required");
        result.put("displayed_price_fact_verified",goal.legacy||"search_cards".equals(facts.get("page_kind")));
        if(!goal.legacy)result.put("search_result_fact_verified",true);
        result.put("result_fields",facts);result.put("observed_apk_version",VERSION);result.put("observed_base_apk_sha256",BASE_APK);
        Map<String,Object> query=progress==null?null:progress.resultProof(context,now,cancelled);
        if(query==null)return finish(result,progress==null?"this_task_type_readback_and_query_required":progress.reason());
        result.put("this_task_submitted_query_verified",true);result.put("query_provenance",query);
        if(goal.detailRequired){
            result.put("search_component_verified",true);
            result.put("verification_scope","search component only; current selected product detail is still required");
            return finish(result,"search_component_verified_selected_detail_required");
        }
        result.put("verified",true);result.put("reason",goal.legacy?"this_task_query_and_fresh_search_card_displayed_price_verified"
                :"this_task_query_and_fresh_search_results_verified");
        return Collections.unmodifiableMap(result);
    }
    private static Map<String,Object> base(boolean supported){
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema",SCHEMA);
        result.put("supported",supported);result.put("verified",false);
        result.put("verification_scope","this task typed, read back and submitted the literal query; fresh search-card displayed price only");
        result.put("displayed_price_fact_verified",false);
        result.put("observation_source","general_app_complete_owned_ax_graph");
        result.put("native_capture_claimed",false);result.put("model_report_is_proof",false);
        result.put("this_task_submitted_query_verified",false);result.put("detail_page_verified",false);
        result.put("selected_sku_verified",false);result.put("stock_verified",false);result.put("checkout_price_verified",false);
        result.put("lowest_price_verified",false);result.put("order_or_payment_verified",false);
        result.put("grants_action_authority",false);return result;
    }
    private static Map<String,Object> finish(Map<String,Object> result,String reason){result.put("reason",reason);return Collections.unmodifiableMap(result);}
    static Map<String,Object> prompt(Map<String,Object> result){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("supported",result.get("supported"));value.put("independently_verified",result.get("verified"));
        value.put("scope",result.get("verification_scope"));value.put("reason",result.get("reason"));
        value.put("this_task_submitted_query_verified",result.get("this_task_submitted_query_verified"));
        value.put("query_rule",(ProductRequest.RECOGNITION.equals(result.get("recognition"))
                ||ProductRequest.DETAIL_RECOGNITION.equals(result.get("recognition"))||ProductRequest.SPECIFICATION_RECOGNITION.equals(result.get("recognition")))
                ?"Type the exact original query into the offered search editor, reobserve its text, then use the normal search control (not the mode toggle). A preexisting result card is not proof of this task."
                :"Type the exact original model into the offered search editor, reobserve its text, then use the normal search control (not the mode toggle). A preexisting result card is not proof of this task.");
        if(Boolean.TRUE.equals(result.get("detail_required"))){
            value.put("detail_required",true);value.put("detail_page_verified",result.get("detail_page_verified"));
            value.put("next_requirement","The search component alone is incomplete. Choose one actual offered result card whose title contains the exact original query literal. Only that card can be opened. No address, SKU, cart, order or payment action is offered; current detail facts must be independently read after the accepted click.");
        }
        if(Boolean.TRUE.equals(result.get("specifications_required"))){
            value.put("specifications_required",true);value.put("visible_specification_fields_verified",result.get("visible_specification_fields_verified"));
            value.put("specification_requirement","Current same-product visible labeled parameter fields must be independently read. A model name, marketing text, search-card price or choose-SKU control is insufficient. No SKU, cart, order or payment action is offered.");
        }
        if(Boolean.TRUE.equals(result.get("verified"))||Boolean.TRUE.equals(result.get("search_component_verified"))){
            Map<?,?> facts=(Map<?,?>)result.get("result_fields");
            for(String key:new String[]{"product_title","amount","currency","page_kind"})value.put(key,facts.get(key));
            if(XiaomiProductSearchResults.SCHEMA.equals(facts.get("schema"))){value.put("query_literal",facts.get("query_literal"));
                value.put("cards",facts.get("cards"));value.put("empty_source",facts.get("empty_source"));}
            value.put("graph_sha256",result.get("graph_sha256"));
        }
        return Collections.unmodifiableMap(value);
    }
    static String verifiedDisplaySummary(Map<String,Object> result){
        if(result==null||!SCHEMA.equals(result.get("schema"))||!Boolean.TRUE.equals(result.get("verified"))||!Boolean.TRUE.equals(result.get("this_task_submitted_query_verified")))return null;
        Object value=result.get("result_fields");if(!(value instanceof Map))return null;Map<?,?> facts=(Map<?,?>)value;
        if(GeneralAppProductDetail.FACTS.equals(facts.get("schema"))){
            Object parameters=result.get("query_parameter_sources");
            return parameters instanceof Map?GeneralAppProductDetail.summary(facts,(String)((Map<?,?>)parameters).get("query_literal")):null;
        }
        if(XiaomiProductSearchResults.SCHEMA.equals(facts.get("schema")))return XiaomiProductSearchResults.summary(facts);
        if(!"search_card".equals(facts.get("page_kind"))||!XiaomiSearchCardFacts.TITLE.equals(facts.get("product_title"))
                ||!"CNY".equals(facts.get("currency"))||!(facts.get("amount") instanceof String))return null;
        String amount=(String)facts.get("amount");if(!amount.matches("(?:0|[1-9][0-9]{0,7})(?:\\.[0-9]{1,2})?"))return null;
        return "小米商城当前搜索结果卡显示："+XiaomiSearchCardFacts.TITLE+"，人民币 "+amount+" 元。此为页面展示价，未核验库存、所选规格或结算价。";
    }
    private static boolean validContext(ProductRequest goal,Map<String,Object> c){
        if(c==null||!goal.ownerSha256.equals(c.get("owner_sha256"))||!goal.packageName.equals(c.get("package"))
                ||!equal(c,"version_code",VERSION)||!BASE_APK.equals(c.get("base_apk_sha256")))return false;
        for(String key:new String[]{"authorization_sha256","target_sha256","graph_sha256","window_set_sha256"})
            if(!hash(c.get(key)))return false;
        if(!identifier(c.get("task_id"))||!identifier(c.get("observation_id"))||!uuid(c.get("generation")))return false;
        for(String key:new String[]{"display_id","window_id","task_id_android","profile_user_id","profile_user_serial","full_uid",
                "started_elapsed_ms","completed_elapsed_ms","window_count"})if(number(c,key)==null)return false;
        long display=number(c,"display_id").longValue(),window=number(c,"window_id").longValue(),task=number(c,"task_id_android").longValue();
        long uid=number(c,"full_uid").longValue(),serial=number(c,"profile_user_serial").longValue();
        long start=number(c,"started_elapsed_ms").longValue(),end=number(c,"completed_elapsed_ms").longValue();
        if(display<=1||display>Integer.MAX_VALUE||window<0||window>Integer.MAX_VALUE||task<=0||task>Integer.MAX_VALUE
                ||!equal(c,"profile_user_id",10)||uid/100000!=10||uid%100000<10000||uid%100000>=90000||serial<0
                ||start<0||end<start||end-start>=16000||!equal(c,"window_count",1)
                ||!Boolean.TRUE.equals(c.get("selected_window_focused"))||!(c.get("selected_window_active") instanceof Boolean))return false;
        Object b=c.get("window_bounds");if(!(b instanceof List)||((List<?>)b).size()!=4)return false;
        for(Object x:(List<?>)b)if(!(x instanceof Integer||x instanceof Long)||((Number)x).longValue()<Integer.MIN_VALUE||((Number)x).longValue()>Integer.MAX_VALUE)return false;
        List<?> bounds=(List<?>)b;
        if(((Number)bounds.get(2)).longValue()<=((Number)bounds.get(0)).longValue()
                ||((Number)bounds.get(3)).longValue()<=((Number)bounds.get(1)).longValue())return false;
        Object a=c.get("window_before"),z=c.get("window_after");
        if(!(a instanceof Map)||!(z instanceof Map)||!windowProof((Map<?,?>)a,c)||!windowProof((Map<?,?>)z,c))return false;
        Map<?,?> before=(Map<?,?>)a,after=(Map<?,?>)z;
        return before.get("task_token_id").equals(after.get("task_token_id"))&&before.get("parent_task_id").equals(after.get("parent_task_id"))
                &&number(before,"observed_elapsed_ms").longValue()<=number(after,"observed_elapsed_ms").longValue();
    }
    private static boolean windowProof(Map<?,?> w,Map<String,Object> c){
        if(!"hepta.profile-window-ownership.v1".equals(w.get("schema"))
                ||!"observed_accessibility_task_id_and_fresh_privileged_leaf".equals(w.get("source"))
                ||!Boolean.FALSE.equals(w.get("grants_action_authority"))||!Boolean.FALSE.equals(w.get("serialized_token_is_authority"))
                ||!c.get("generation").equals(w.get("generation"))||!c.get("target_sha256").equals(w.get("target_identity_sha256"))
                ||!uuid(w.get("task_token_id"))||!uuid(w.get("proof_id"))||!hash(w.get("proof_sha256")))return false;
        for(String[] keys:new String[][]{{"display_id","display_id"},{"window_id","window_id"},{"task_id_android","task_id"},
                {"profile_user_id","user_id"},{"profile_user_serial","user_serial"},{"full_uid","full_uid"}})
            if(!equal(w,keys[1],number(c,keys[0]).longValue()))return false;
        Number parent=number(w,"parent_task_id"),at=number(w,"observed_elapsed_ms"),expiry=number(w,"expires_elapsed_ms");
        if(parent==null||at==null||expiry==null||parent.longValue()<=0||parent.longValue()==number(c,"task_id_android").longValue())return false;
        long start=number(c,"started_elapsed_ms").longValue(),end=number(c,"completed_elapsed_ms").longValue();
        return at.longValue()>=start&&at.longValue()<=end&&expiry.longValue()>end&&expiry.longValue()-at.longValue()<=10000;
    }
    private static Number number(Map<?,?> map,String key){Object value=map.get(key);return value instanceof Integer||value instanceof Long?(Number)value:null;}
    private static boolean equal(Map<?,?> map,String key,long expected){Number actual=number(map,key);return actual!=null&&actual.longValue()==expected;}
    private static boolean hash(Object value){return value instanceof String&&((String)value).matches("[0-9a-f]{64}");}
    private static boolean identifier(Object value){return value instanceof String&&((String)value).matches("[0-9a-f]{32}");}
    private static boolean uuid(Object value){return value instanceof String&&((String)value).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
}
