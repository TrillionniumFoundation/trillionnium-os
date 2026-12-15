package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Independent Calculator result evidence from the retained complete AX capture.
 * Serialized evidence, model output and HOST reports cannot advance Progress or
 * grant an Android action. Project license: MIT. */
final class GeneralAppCalculatorResult {
    static final String SCHEMA="hepta.general-app-calculator-result.v1";
    static final String PACKAGE="com.motorola.cn.calculator";
    private GeneralAppCalculatorResult(){}
    static CalculatorTaskMath.Goal recognize(String owner,String pkg){
        return PACKAGE.equals(pkg)?CalculatorTaskMath.recognize(owner):null;
    }
    /** Source-reviewed installation/layout adapter, never model/page configuration. */
    static final class DisplayProfile {
        final String component,baseApk,signer,displayResource,expressionResource,resultResource,keypadResource;
        final long version;final Map<String,String> keys;final List<String> historyResources;
        DisplayProfile(String component,long version,String baseApk,String signer,String displayResource,
                String expressionResource,String resultResource,String keypadResource,
                Map<String,String> keys,List<String> historyResources){
            if(component==null||!component.startsWith(PACKAGE+"/")||version<=0||!hash(baseApk)||!hash(signer)
                    ||!resource(displayResource)||!resource(expressionResource)||!resource(resultResource)
                    ||!resource(keypadResource)||expressionResource.equals(resultResource)||keys==null||keys.isEmpty()
                    ||keys.size()>32||historyResources==null)throw new IllegalArgumentException("calculator display profile");
            Map<String,String> copy=new LinkedHashMap<String,String>();
            for(Map.Entry<String,String> e:keys.entrySet()){
                if(!resource(e.getKey())||!validKey(e.getValue())||copy.put(e.getKey(),e.getValue())!=null)
                    throw new IllegalArgumentException("calculator key profile");
            }
            for(String r:historyResources)if(!resource(r))throw new IllegalArgumentException("calculator history profile");
            this.component=component;this.version=version;this.baseApk=baseApk;this.signer=signer;
            this.displayResource=displayResource;this.expressionResource=expressionResource;this.resultResource=resultResource;
            this.keypadResource=keypadResource;this.keys=Collections.unmodifiableMap(copy);
            this.historyResources=Collections.unmodifiableList(new ArrayList<String>(historyResources));
        }
        boolean matches(Map<String,Object> c){
            if(c==null||!component.equals(c.get("component"))||!equal(c,"version_code",version)
                    ||!baseApk.equals(c.get("base_apk_sha256")))return false;
            Object a=c.get("apk_hashes"),s=c.get("signer_sha256");
            return a instanceof Map&&((Map<?,?>)a).size()==1&&baseApk.equals(((Map<?,?>)a).get("base"))
                    &&s instanceof List&&((List<?>)s).size()==1&&signer.equals(((List<?>)s).get(0));
        }
    }
    static final class Progress {
        final CalculatorTaskMath.Goal goal;
        private final List<String> acceptedKeys=new ArrayList<String>();
        private String identity;private boolean invalid,clearObserved,equalsAccepted;
        private long lastAccepted=-1;private String beforeEqualsGraph;
        Progress(String owner){goal=CalculatorTaskMath.recognize(owner);}
        private void observe(View view){
            if(goal==null||view.snapshot==null)return;
            if(identity==null)identity=view.identity;
            if(!identity.equals(view.identity)){invalid=true;return;}
            if(lastAccepted>=0&&view.start>=lastAccepted&&acceptedKeys.size()==1&&"clear".equals(acceptedKeys.get(0))
                    &&zeroOrEmpty(view.snapshot.expression)&&zeroOrEmpty(view.snapshot.result))clearObserved=true;
        }
        /** Only after the retained node's actual performAction returns true. */
        void accepted(View before,String action,String nodePath,long returnedAt){
            if(goal==null||before==null||!before.supported)return;
            if(before.progress!=this||before.snapshot==null||returnedAt<before.end
                    ||identity==null||!identity.equals(before.identity)){invalid=true;return;}
            String key=before.snapshot.keys.get(nodePath);
            if(!"click".equals(action)||key==null||acceptedKeys.size()>=256){invalid=true;return;}
            int index=acceptedKeys.size();
            if(goal.requiresKeySequence()&&(index>=goal.requestedKeys.size()||!key.equals(goal.requestedKeys.get(index))
                        ||index==1&&!clearObserved)){invalid=true;return;}
            if("=".equals(key)){
                if(!enteredExpression(goal,before.snapshot)){invalid=true;return;}
                equalsAccepted=true;beforeEqualsGraph=before.graph;
            }else equalsAccepted=false;
            if("clear".equals(key))clearObserved=false;
            acceptedKeys.add(key);lastAccepted=returnedAt;
        }
        /** wait/done have no input and are not passed here. */
        void acceptedNonKey(String action){if(goal!=null&&!"click".equals(action))invalid=true;}
        private boolean ready(View view){
            return !invalid&&equalsAccepted&&lastAccepted>=0&&view.start>=lastAccepted&&identity!=null
                    &&identity.equals(view.identity)&&(!goal.requiresKeySequence()
                    ||clearObserved&&acceptedKeys.equals(goal.requestedKeys));
        }
        private Map<String,Object> evidence(){
            Map<String,Object> m=new LinkedHashMap<String,Object>();
            m.put("accepted_keys",Collections.unmodifiableList(new ArrayList<String>(acceptedKeys)));
            m.put("explicit_key_sequence_requested",goal!=null&&goal.requiresKeySequence());
            m.put("post_clear_main_display_observed",clearObserved);m.put("equals_accepted",equalsAccepted);
            m.put("before_equals_graph_sha256",beforeEqualsGraph);m.put("last_accepted_elapsed_ms",lastAccepted);
            m.put("unexpected_input_or_binding",invalid);m.put("model_report_is_proof",false);
            return Collections.unmodifiableMap(m);
        }
    }
    static final class View {
        final Progress progress;final boolean supported;final Map<String,Object> evidence;
        private final Map<String,Object> values;
        private Snapshot snapshot;private String identity,graph;private long start,end;
        private View(Progress progress,boolean supported){
            this.progress=progress;this.supported=supported;
            Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema",SCHEMA);
            m.put("supported",supported);m.put("verified",false);m.put("displayed_arithmetic_verified",false);
            m.put("this_task_equals_verified",false);m.put("verification_scope",
                    "current owned Calculator main expression/result AX, exact independent arithmetic, accepted in-task equals and any explicit key sequence");
            m.put("observation_source","general_app_complete_owned_ax_graph");
            m.put("model_report_is_proof",false);m.put("host_report_is_proof",false);
            m.put("expected_result_supplied_to_model",false);m.put("history_result_is_proof",false);
            m.put("grants_action_authority",false);values=m;evidence=Collections.unmodifiableMap(m);
        }
        boolean verified(){return Boolean.TRUE.equals(evidence.get("verified"));}
        String verifiedText(){return verified()&&snapshot!=null?snapshot.result:null;}
        Map<String,Object> prompt(){
            Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("supported",supported);
            m.put("independently_verified",verified());m.put("reason",evidence.get("reason"));
            m.put("scope",evidence.get("verification_scope"));
            // The computed answer never becomes a model hint; only actual AX.
            if(verified()){m.put("observed_result",snapshot.result);m.put("observed_expression",snapshot.expression);}
            return Collections.unmodifiableMap(m);
        }
    }
    /** Only GeneralAppObservation supplies the source-pinned production adapter.
     * Ordinary Java tests use an explicitly synthetic layout. */
    static View inspect(Progress progress,String pkg,Map<String,Object> context,List<?> nodes,DisplayProfile profile){
        CalculatorTaskMath.Goal goal=progress==null?null:progress.goal;
        View view=new View(progress,goal!=null&&PACKAGE.equals(pkg));
        if(!view.supported)return finish(view,"no_complete_supported_arithmetic_request");
        view.values.put("owner_sha256",goal.ownerSha256);view.values.put("goal_contract_sha256",goal.contractSha256);
        view.values.put("requested_expression",goal.expression);
        if(!validContext(goal,context))return finish(view,"current_general_window_binding_required");
        if(profile==null||!profile.matches(context))return finish(view,"reviewed_calculator_installation_required");
        for(String key:new String[]{"task_id","generation","authorization_sha256","target_sha256","observation_id","graph_sha256",
                "window_set_sha256","display_id","window_id","task_id_android","profile_user_id","profile_user_serial","full_uid",
                "started_elapsed_ms","completed_elapsed_ms","window_before","window_after","component","version_code","base_apk_sha256"})
            view.values.put(key,context.get(key));
        view.start=number(context,"started_elapsed_ms").longValue();view.end=number(context,"completed_elapsed_ms").longValue();
        view.graph=(String)context.get("graph_sha256");view.identity=identity(context);
        view.snapshot=Snapshot.inspect(nodes,context,profile);
        if(view.snapshot==null)return finish(view,"complete_unique_current_calculator_main_display_required");
        progress.observe(view);view.values.put("progress",progress.evidence());
        Map<String,Object> fields=new LinkedHashMap<String,Object>();
        fields.put("expression_node_path",view.snapshot.expressionPath);fields.put("result_node_path",view.snapshot.resultPath);
        fields.put("expression_view_id",profile.expressionResource);fields.put("result_view_id",profile.resultResource);
        fields.put("observed_expression_text",view.snapshot.expression);fields.put("observed_result_text",view.snapshot.result);
        fields.put("source_field","actual_ax_text");view.values.put("result_fields",Collections.unmodifiableMap(fields));
        BigDecimal displayed=CalculatorTaskMath.displayedNumber(view.snapshot.result);
        boolean correct=goal.expression.equals(CalculatorTaskMath.observedExpression(view.snapshot.expression))
                &&displayed!=null&&goal.expected.compareTo(displayed)==0
                &&(!goal.integerOutput||view.snapshot.result.indexOf('.')<0);
        view.values.put("displayed_arithmetic_verified",correct);
        if(!correct)return finish(view,"main_expression_or_result_does_not_match_exact_arithmetic");
        if(!progress.ready(view))return finish(view,"accepted_in_task_keys_and_fresh_result_required");
        view.values.put("this_task_equals_verified",true);view.values.put("verified",true);
        return finish(view,"current_main_display_and_in_task_computation_verified");
    }
    private static View finish(View view,String reason){view.values.put("reason",reason);return view;}

    private static final class Snapshot {
        final String expression,result,expressionPath,resultPath;final Map<String,String> keys;
        Snapshot(Map<?,?> expression,Map<?,?> result,Map<String,String> keys){
            this.expression=(String)expression.get("text");this.result=(String)result.get("text");
            expressionPath=(String)expression.get("path");resultPath=(String)result.get("path");
            this.keys=Collections.unmodifiableMap(keys);
        }
        static Snapshot inspect(List<?> rows,Map<String,Object> context,DisplayProfile profile){
            if(rows==null||rows.isEmpty()||rows.size()>512)return null;
            int window=number(context,"window_id").intValue();List<?> box=(List<?>)context.get("window_bounds");
            Map<String,Map<?,?>> tree=new LinkedHashMap<String,Map<?,?>>();
            for(Object object:rows){
                if(!(object instanceof Map))return null;Map<?,?> row=(Map<?,?>)object;
                Object path=row.get("path");if(!(path instanceof String)||!((String)path).matches("0(?:/(?:0|[1-9][0-9]{0,2})){0,32}")
                        ||tree.put((String)path,row)!=null||!PACKAGE.equals(row.get("package"))||!equal(row,"window_id",window))return null;
                for(String key:new String[]{"class","parent_class","text","description","view_id"})
                    if(!(row.get(key) instanceof String))return null;
                for(String key:new String[]{"visible","enabled","password","editable","clickable","action_click","scrollable","collection","showing_hint_text"})
                    if(!(row.get(key) instanceof Boolean))return null;
                Number children=number(row,"children");if(children==null||children.longValue()<0||children.longValue()>512||bounds(row.get("bounds"))==null)return null;
                if(Boolean.TRUE.equals(row.get("visible"))&&!inside((List<?>)row.get("bounds"),box))return null;
            }
            if(!tree.containsKey("0"))return null;
            for(Map.Entry<String,Map<?,?>> entry:tree.entrySet()){
                String path=entry.getKey();Map<?,?> row=entry.getValue();int count=number(row,"children").intValue();
                for(int i=0;i<count;i++)if(!tree.containsKey(path+"/"+i))return null;
                if(!"0".equals(path)){
                    int slash=path.lastIndexOf('/');Map<?,?> parent=tree.get(path.substring(0,slash));
                    int index=Integer.parseInt(path.substring(slash+1));
                    if(parent==null||number(parent,"children").intValue()<=index||!parent.get("class").equals(row.get("parent_class")))return null;
                }
            }
            for(String history:profile.historyResources)if(anyVisible(tree,history))return null;
            Map<?,?> display=one(tree,profile.displayResource),keypad=one(tree,profile.keypadResource);
            Map<?,?> expression=one(tree,profile.expressionResource),result=one(tree,profile.resultResource);
            if(!safe(display)||!safe(keypad)||!readable(expression)||!readable(result)
                    ||!descendant(expression,display)||!descendant(result,display)
                    ||expression==result)return null;
            // This pinned APK uses CalculatorEditText for both display roles.
            // Its editable/clickable flags are not evidence of a history result.
            // Main-display IDs reused in a scrolling history row remain ineligible.
            if(scrollingAncestor(tree,expression,display,profile)||scrollingAncestor(tree,result,display,profile))return null;
            Map<String,String> keys=new HashMap<String,String>();
            for(Map.Entry<String,String> key:profile.keys.entrySet()){
                Map<?,?> node=one(tree,key.getKey());if(node==null)continue;
                if(!safe(node)||!descendant(node,keypad)||!Boolean.TRUE.equals(node.get("clickable"))
                        ||!Boolean.TRUE.equals(node.get("action_click"))||Boolean.TRUE.equals(node.get("editable")))return null;
                keys.put((String)node.get("path"),key.getValue());
            }
            return new Snapshot(expression,result,keys);
        }
    }
    private static Map<?,?> one(Map<String,Map<?,?>> tree,String resource){
        Map<?,?> only=null;for(Map<?,?> row:tree.values())if(resource.equals(row.get("view_id"))&&Boolean.TRUE.equals(row.get("visible"))){
            if(only!=null)return null;only=row;
        }return only;
    }
    private static boolean anyVisible(Map<String,Map<?,?>> tree,String resource){
        for(Map<?,?> row:tree.values())if(resource.equals(row.get("view_id"))&&Boolean.TRUE.equals(row.get("visible")))return true;return false;
    }
    private static boolean safe(Map<?,?> row){
        return row!=null&&Boolean.TRUE.equals(row.get("visible"))&&Boolean.TRUE.equals(row.get("enabled"))&&Boolean.FALSE.equals(row.get("password"));
    }
    private static boolean readable(Map<?,?> row){
        return safe(row)&&Boolean.FALSE.equals(row.get("showing_hint_text"))&&number(row,"children").longValue()==0
                &&((String)row.get("text")).length()<=512;
    }
    private static boolean descendant(Map<?,?> child,Map<?,?> parent){
        return child!=null&&parent!=null&&((String)child.get("path")).startsWith((String)parent.get("path")+"/");
    }
    private static boolean scrollingAncestor(Map<String,Map<?,?>> tree,Map<?,?> node,Map<?,?> display,DisplayProfile profile){
        String path=(String)node.get("path");
        while(path.contains("/")){
            path=path.substring(0,path.lastIndexOf('/'));Map<?,?> parent=tree.get(path);
            if(parent==null||Boolean.TRUE.equals(parent.get("collection"))||profile.historyResources.contains(parent.get("view_id"))
                    ||Boolean.TRUE.equals(parent.get("scrollable"))&&(path.equals(display.get("path"))
                    ||path.startsWith(display.get("path")+"/")))return true;
        }return false;
    }
    private static List<?> bounds(Object value){
        if(!(value instanceof List)||((List<?>)value).size()!=4)return null;
        List<?> box=(List<?>)value;for(Object x:box)if(!(x instanceof Integer||x instanceof Long)
                ||((Number)x).longValue()<Integer.MIN_VALUE||((Number)x).longValue()>Integer.MAX_VALUE)return null;
        return box;
    }
    private static boolean inside(List<?> a,List<?> b){
        long l=((Number)a.get(0)).longValue(),t=((Number)a.get(1)).longValue(),r=((Number)a.get(2)).longValue(),d=((Number)a.get(3)).longValue();
        return r>l&&d>t&&l>=((Number)b.get(0)).longValue()&&t>=((Number)b.get(1)).longValue()
                &&r<=((Number)b.get(2)).longValue()&&d<=((Number)b.get(3)).longValue();
    }
    private static boolean validContext(CalculatorTaskMath.Goal goal,Map<String,Object> c){
        if(c==null||!goal.ownerSha256.equals(c.get("owner_sha256"))||!PACKAGE.equals(c.get("package")))return false;
        for(String key:new String[]{"authorization_sha256","target_sha256","graph_sha256","window_set_sha256"})if(!hash(c.get(key)))return false;
        if(!identifier(c.get("task_id"))||!identifier(c.get("observation_id"))||!uuid(c.get("generation")))return false;
        for(String key:new String[]{"display_id","window_id","task_id_android","profile_user_id","profile_user_serial","full_uid",
                "started_elapsed_ms","completed_elapsed_ms","window_count"})if(number(c,key)==null)return false;
        long display=number(c,"display_id").longValue(),window=number(c,"window_id").longValue(),task=number(c,"task_id_android").longValue();
        long uid=number(c,"full_uid").longValue(),serial=number(c,"profile_user_serial").longValue();
        long start=number(c,"started_elapsed_ms").longValue(),end=number(c,"completed_elapsed_ms").longValue();
        if(display<=1||display>Integer.MAX_VALUE||window<0||window>Integer.MAX_VALUE||task<=0||task>Integer.MAX_VALUE
                ||!equal(c,"profile_user_id",10)||uid/100000!=10||uid%100000<10000||uid%100000>=90000||serial<=0
                ||start<0||end<start||end-start>=16000||!equal(c,"window_count",1)
                ||!Boolean.TRUE.equals(c.get("selected_window_focused"))||!Boolean.TRUE.equals(c.get("selected_window_active")))return false;
        List<?> box=bounds(c.get("window_bounds"));if(box==null||!inside(box,box))return false;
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
    private static String identity(Map<String,Object> c){
        StringBuilder s=new StringBuilder();
        for(String key:new String[]{"owner_sha256","task_id","generation","authorization_sha256","target_sha256","display_id","window_id",
                "task_id_android","profile_user_id","profile_user_serial","full_uid"})s.append(c.get(key)).append('\n');
        Map<?,?> w=(Map<?,?>)c.get("window_after");return s.append(w.get("task_token_id")).append('\n').append(w.get("parent_task_id")).toString();
    }
    private static boolean enteredExpression(CalculatorTaskMath.Goal goal,Snapshot display){
        // The pinned app's lower control is explicitly formula_or_result.
        // A full expression there is the current input and takes precedence over
        // a previous expression still shown in the upper formula control.
        String current=CalculatorTaskMath.observedExpression(display.result);
        if(current!=null)return goal.expression.equals(current);
        return goal.expression.equals(CalculatorTaskMath.observedExpression(display.expression))
                &&(display.result.trim().isEmpty()||CalculatorTaskMath.displayedNumber(display.result)!=null);
    }
    private static boolean zeroOrEmpty(String s){BigDecimal n=CalculatorTaskMath.displayedNumber(s);return s.trim().isEmpty()||n!=null&&n.signum()==0;}
    private static boolean validKey(String s){return s!=null&&(s.matches("[0-9]")||"+-*/().=".contains(s)&&s.length()==1||"clear".equals(s)||"negate".equals(s)||"backspace".equals(s));}
    private static boolean resource(String s){return s!=null&&s.matches("com\\.motorola\\.cn\\.calculator:id/[A-Za-z_][A-Za-z0-9_]*");}
    private static Number number(Map<?,?> m,String k){Object v=m.get(k);return v instanceof Integer||v instanceof Long?(Number)v:null;}
    private static boolean equal(Map<?,?> m,String k,long expected){Number v=number(m,k);return v!=null&&v.longValue()==expected;}
    private static boolean hash(Object v){return v instanceof String&&((String)v).matches("[0-9a-f]{64}");}
    private static boolean identifier(Object v){return v instanceof String&&((String)v).matches("[0-9a-f]{32}");}
    private static boolean uuid(Object v){return v instanceof String&&((String)v).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
}
