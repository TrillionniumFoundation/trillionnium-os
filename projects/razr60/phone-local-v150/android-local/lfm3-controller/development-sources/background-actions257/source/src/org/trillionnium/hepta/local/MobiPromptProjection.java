package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONObject;

/** A model-input projection only. Full AX/owner originals, grammar and dispatch
 * remain unchanged. Omitted screen fields have explicit lossless defaults. */
final class MobiPromptProjection {
    private MobiPromptProjection() {}
    static String compact(String original)throws Exception{
        JSONObject out=new JSONObject(original);
        JSONObject labels=out.getJSONObject("target_labels"),policies=out.getJSONObject("click_policy");
        JSONArray allowedClick=out.getJSONArray("allowed_click");
        JSONArray readable=out.getJSONArray("untrusted_screen_content");
        String prefix=out.getString("package")+":id/";
        JSONObject remaining=new JSONObject();boolean ordinary=false;
        for(Iterator<String> keys=policies.keys();keys.hasNext();){
            String key=keys.next(),value=policies.getString(key);
            if("ordinary_local_navigation".equals(value)&&contains(allowedClick,key))ordinary=true;
            else remaining.put(key,value);
        }
        if(ordinary){
            out.put("click_policy",remaining);
            out.put("click_policy_default","ordinary_local_navigation for allowed_click only");
        }
        for(int i=0;i<readable.length();i++){
            JSONObject row=readable.getJSONObject(i);String id=row.getString("id");
            if(labels.has(id)&&labels.getString(id).equals(row.optString("label",null)))row.remove("label");
            if(row.has("heading")&&!row.getBoolean("heading"))row.remove("heading");
            if(row.has("editable")&&!row.getBoolean("editable"))row.remove("editable");
            if(row.has("resource")){
                String resource=row.getString("resource");
                if(resource.isEmpty())row.remove("resource");
                else if(resource.startsWith(prefix)){
                    row.remove("resource");row.put("resource_id",resource.substring(prefix.length()));
                }
            }
        }
        out.put("screen_row_defaults",new JSONObject().put("label","target_labels[id] when omitted")
                .put("heading",false).put("editable",false).put("resource",""));
        out.put("resource_id_prefix",prefix);
        String compact=out.toString();
        // Small observations need no second representation. No data is
        // truncated, and every repeated field is recoverable from the defaults.
        return compact.getBytes(StandardCharsets.UTF_8).length<original.getBytes(StandardCharsets.UTF_8).length?compact:original;
    }
    private static boolean contains(JSONArray values,String value)throws Exception{
        for(int i=0;i<values.length();i++)if(value.equals(values.getString(i)))return true;
        return false;
    }
}
