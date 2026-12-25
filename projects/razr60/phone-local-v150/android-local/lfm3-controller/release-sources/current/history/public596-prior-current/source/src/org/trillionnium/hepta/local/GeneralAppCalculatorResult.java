package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Read-only arithmetic evidence from this Run's actual owned AX/tool chain.
 * The expected value is private verifier state, never model input. No action,
 * old node handle, model answer, installation pin or replacement lease lives here. */
final class GeneralAppCalculatorResult {
    static final String PACKAGE="com.motorola.cn.calculator",PREFIX=PACKAGE+":id/";
    static final String SCHEMA="hepta.general-calculator-result.v1";
    private static final int SET_TEXT=2097152,CLICK=16;
    private static final Pattern CANDIDATE=Pattern.compile("[0-9.,()+*/\\-\\s]+");
    private static final Pattern NUMBER=Pattern.compile(
            "(?:[0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]*)?|[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)");

    /** These AX-editable widgets also include a display-only expression label.
     * SET_TEXT does not establish a calculator operation. Keep their literal
     * values in observations, but offer neither typing nor display-field clicks. */
    static boolean displayField(String pkg,String resource) {
        return PACKAGE.equals(pkg)&&((PREFIX+"formula").equals(resource)
                ||(PREFIX+"formula_or_result").equals(resource)||(PREFIX+"result").equals(resource));
    }

    static final class Progress {
        private final String task,ownerSha;
        private final Spec spec;
        private String pkg,generation,authorization,target;
        private int display=-1,window=-1,androidTask=-1;
        private long deadline,clearReturned=-1,inputReturned=-1,equalsReturned=-1;
        private String clearSource,inputSource,equalsSource,clearReceipt,inputReceipt,equalsReceipt;
        private String clearObservation,expressionObservation,expressionGraph;
        private String pendingInput,confirmedInput="",invalid;
        private boolean bound,clearObserved;
        private int acceptedKeys;
        private final Set<String> attempts=new HashSet<>();

        Progress(String task,String owner,String ownerSha) {
            need(hex(task,32)&&hex(ownerSha,64)&&owner!=null
                    &&ownerSha.equals(sha(owner)),"CALCULATOR_OWNER_BINDING");
            this.task=task;this.ownerSha=ownerSha;spec=Spec.fromOwner(owner);
        }

        /** Called once, after the existing resource startup/currentness checks.
         * Identity is the actual selected installation and original lease. */
        void bind(String pkg,String generation,String authorization,String target,int display,long deadline) {
            need(!bound&&pkg!=null&&generation!=null&&!generation.isEmpty()
                    &&generation.length()<=128&&hex(authorization,64)&&hex(target,64)
                    &&display>1&&deadline>0,"CALCULATOR_RESOURCE_BINDING");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;
            this.target=target;this.display=display;this.deadline=deadline;bound=true;
        }

        /** Invoked only after GeneralAppActionHistory validates the actual
         * accepted return. Recheck the fields used by this state machine too. */
        void accepted(JSONObject before,JSONObject returned,String typedText)throws Exception {
            if(!supported())return;
            String action=returned.getString("action");
            if("wait".equals(action)||"done".equals(action))return;
            long ended=returned.getLong("finished_elapsed_ms");
            String error=currentError(before,ended,false);
            need(error==null,"CALCULATOR_RECEIPT_"+error);
            need("hepta.general-app-action-attempt.v1".equals(returned.getString("schema"))
                    &&Boolean.TRUE.equals(returned.get("accepted"))
                    &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))
                    &&Boolean.FALSE.equals(returned.get("physical_input"))
                    &&!returned.has("error"),"CALCULATOR_UNACCEPTED_RETURN");
            for(String field:new String[]{"task_id","owner_sha256","generation","authorization_sha256",
                    "target_sha256","observation_id","graph_sha256"})
                need(before.getString(field).equals(returned.getString(field)),"CALCULATOR_RECEIPT_"+field);
            for(String field:new String[]{"display_id","window_id","task_id_android"})
                need(before.getInt(field)==returned.getInt(field),"CALCULATOR_RECEIPT_"+field);
            need(hex(returned.getString("model_run_id"),32)
                    &&ended>=before.getLong("finished_elapsed_ms"),"CALCULATOR_RETURN_TIME");
            String attempt=returned.getString("attempt_id");
            need(attempt.matches("[0-9a-fA-F-]{36}")&&attempts.add(attempt),"CALCULATOR_REPLAYED_RETURN");
            if(!"click".equals(action)) {
                invalidate("type".equals(action)?"SET_TEXT_IS_NOT_CALCULATOR_INPUT":"NON_KEY_ACTION");
                return;
            }
            JSONObject node;
            if("general_app_visual_v8".equals(returned.optString("input_route")))
                node=GeneralAppVisualActionMapping.uniqueClick(before,returned);
            else {
                node=nodeById(before.getJSONArray("nodes"),returned.optString("node_id",""));
                need(node!=null&&node.getString("path").equals(returned.getString("node_path")),
                        "CALCULATOR_RETURNED_NODE");
            }
            if(node==null){invalidate("UNIQUE_ACTUAL_KEY_REQUIRED");return;}
            String key=key(node);
            if(key==null){invalidate("UNRECOGNIZED_KEY");return;}
            Page page=Page.read(before);
            if(page==null){invalidate("UNSUPPORTED_DISPLAY_LAYOUT");return;}
            String receiptSha=sha(returned.toString());
            if("CLEAR".equals(key)) {
                clearReturned=ended;clearSource=before.getString("observation_id");clearReceipt=receiptSha;
                clearObserved=false;clearObservation=null;inputReturned=equalsReturned=-1;
                inputSource=equalsSource=inputReceipt=equalsReceipt=null;
                expressionObservation=expressionGraph=null;pendingInput=null;confirmedInput="";
                acceptedKeys=0;invalid=null;return;
            }
            if(invalid!=null)return;
            if(!clearObserved){invalidate("CLEAR_READBACK_REQUIRED");return;}
            if(pendingInput!=null){invalidate("PREVIOUS_KEY_READBACK_REQUIRED");return;}
            if("EQUALS".equals(key)) {
                if(acceptedKeys==0||!spec.matches(page.input.getString("text"))
                        ||!sameExpression(confirmedInput,page.input.getString("text"))) {
                    invalidate("REQUESTED_EXPRESSION_NOT_OBSERVED");return;
                }
                equalsReturned=ended;equalsSource=before.getString("observation_id");equalsReceipt=receiptSha;
                expressionObservation=equalsSource;expressionGraph=before.getString("graph_sha256");
                return;
            }
            if(equalsReturned>=0){invalidate("INPUT_AFTER_EQUALS");return;}
            String actual=page.input.getString("text");
            if(acceptedKeys>0&&!sameInput(confirmedInput,actual)){invalidate("UNTRACKED_INPUT_CHANGE");return;}
            String seed=acceptedKeys==0&&blankOrZero(actual)?"":actual;
            if("DELETE".equals(key)) {
                if(seed.isEmpty()){invalidate("DELETE_WITHOUT_INPUT");return;}
                pendingInput=seed.substring(0,seed.offsetByCodePoints(seed.length(),-1));
            }else if("SIGN".equals(key)) {
                try {pendingInput=parseNumber(actual).negate().toPlainString();}
                catch(RuntimeException unsupported){invalidate("UNSUPPORTED_SIGN_POSITION");return;}
            }else pendingInput=seed+key;
            if(pendingInput.length()>160){invalidate("EXPRESSION_TOO_LONG");return;}
            inputReturned=ended;inputSource=before.getString("observation_id");inputReceipt=receiptSha;
            acceptedKeys++;
        }

        JSONObject inspect(JSONObject current,long now,boolean cancelled)throws Exception {
            JSONObject result=base();
            if(!supported())return result;
            String error=currentError(current,now,cancelled);
            if(error!=null)return result.put("reason",error);
            Page page=Page.read(current);
            if(page==null)return result.put("reason","UNSUPPORTED_DISPLAY_LAYOUT").put("layout_supported",false);
            result.put("layout_supported",true);
            String observation=current.getString("observation_id");
            long started=current.getLong("started_elapsed_ms");
            if(clearReturned>=0&&!clearObserved&&later(current,clearSource,clearReturned)
                    &&blankOrZero(page.input.getString("text"))
                    &&(page.formula==null||blankOrZero(page.formula.getString("text")))) {
                clearObserved=true;clearObservation=observation;
            }
            if(clearObserved&&invalid==null&&pendingInput!=null&&later(current,inputSource,inputReturned)
                    &&sameInput(pendingInput,page.input.getString("text"))) {
                confirmedInput=page.input.getString("text");pendingInput=null;
            }
            boolean entered=clearObserved&&invalid==null&&acceptedKeys>0&&pendingInput==null;
            boolean expression=entered&&spec.matches(page.input.getString("text"))
                    &&sameExpression(confirmedInput,page.input.getString("text"));
            if(expression&&equalsReturned<0) {
                expressionObservation=observation;expressionGraph=current.getString("graph_sha256");
            }
            JSONObject resultNode=null;String mode=null;
            // Preview is sufficient only when it is an independent, noneditable
            // current result, never a history cell or the typed/input widget.
            if(expression&&page.preview!=null&&later(current,inputSource,inputReturned)
                    &&spec.matchesNumber(page.preview.getString("text"))) {
                resultNode=page.preview;mode="current_expression_and_read_only_preview";
            }
            // The observed Moto layout reuses an EditText for its result. It
            // qualifies only after genuine keys, prior expression readback and
            // the actual equals return; the separate current formula must still
            // show that expression. No SET_TEXT is permitted anywhere in the chain.
            if(entered&&equalsReturned>=0&&later(current,equalsSource,equalsReturned)
                    &&page.formula!=null&&spec.matches(page.formula.getString("text"))
                    &&spec.matchesNumber(page.input.getString("text"))) {
                resultNode=page.input;mode="equals_then_current_formula_and_result";
            }
            result.put("observation_id",observation).put("graph_sha256",current.getString("graph_sha256"))
                    .put("window_set_sha256",current.getString("window_set_sha256"))
                    .put("started_elapsed_ms",started).put("finished_elapsed_ms",current.getLong("finished_elapsed_ms"))
                    .put("window_id",current.getInt("window_id")).put("task_id_android",current.getInt("task_id_android"))
                    .put("clear_observed",clearObserved).put("accepted_key_count",acceptedKeys)
                    .put("expression_observed",expressionObservation!=null).put("equals_accepted",equalsReturned>=0)
                    .put("pending_key_readback",pendingInput!=null)
                    .put("clear_receipt_sha256",nil(clearReceipt)).put("clear_observation_id",nil(clearObservation))
                    .put("last_input_receipt_sha256",nil(inputReceipt))
                    .put("expression_observation_id",nil(expressionObservation)).put("expression_graph_sha256",nil(expressionGraph))
                    .put("equals_receipt_sha256",nil(equalsReceipt));
            if(resultNode!=null&&invalid==null) {
                String raw=resultNode.getString("text");
                result.put("verified",true).put("reason","CURRENT_AX_ARITHMETIC_VERIFIED").put("verification_mode",mode)
                        .put("result_node_id",resultNode.getString("id")).put("result_node_path",resultNode.getString("path"))
                        .put("result_resource",resultNode.getString("resource")).put("result_editable",resultNode.getBoolean("editable"))
                        .put("raw_result",raw).put("result_from_current_ax",true).put("result_directly_typed",false)
                        .put("exact_numeric_match",true).put("display_summary",spec.expression+" = "+raw);
            }else result.put("reason",invalid!=null?invalid:!clearObserved?"CLEAR_AND_READBACK_REQUIRED":
                    pendingInput!=null?"WAITING_FOR_KEY_READBACK":!expression&&equalsReturned<0?"REQUESTED_EXPRESSION_NOT_OBSERVED":
                    "CURRENT_COMPUTED_RESULT_REQUIRED");
            return result;
        }

        /** This verifier consumes the original graph and original key IDs.
         * Keep arithmetic inputs on the existing complete-graph path until a
         * typed source/prepared/final arithmetic context is supported here. */
        boolean requiresWholeGraphInput(){return supported();}
        private boolean supported(){return bound&&PACKAGE.equals(pkg)&&spec.supported();}
        void requireToolStart(ToolPlan plan,String expectedTask,String expectedOwner) {
            need(plan!=null&&supported()&&task.equals(expectedTask)&&ownerSha.equals(expectedOwner)
                    &&ownerSha.equals(plan.ownerSha)&&spec.canonical.equals(plan.canonical)
                    &&clearReturned<0&&inputReturned<0&&equalsReturned<0&&attempts.isEmpty()
                    &&acceptedKeys==0&&pendingInput==null&&invalid==null,"CALCULATE_ORIGINAL_EMPTY_PROGRESS");
        }
        private JSONObject base()throws Exception {
            return new JSONObject().put("schema",SCHEMA).put("supported",supported()).put("verified",false)
                    .put("reason",!bound?"RESOURCE_NOT_BOUND":!PACKAGE.equals(pkg)?"OTHER_APPLICATION":spec.reason)
                    .put("task_id",task).put("owner_sha256",ownerSha).put("generation",nil(generation))
                    .put("authorization_sha256",nil(authorization)).put("target_sha256",nil(target))
                    .put("package",nil(pkg)).put("display_id",display).put("original_work_deadline_elapsed_ms",deadline)
                    .put("requested_expression",spec.expression==null?JSONObject.NULL:spec.expression)
                    .put("supported_arithmetic","one explicit expression; + - * / and parentheses; exact finite decimal result")
                    .put("normalization","operator glyphs, valid thousands grouping, decimal trailing zeros and Unicode minus")
                    .put("read_only",true).put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("physical_input_count",0);
        }
        private String currentError(JSONObject value,long now,boolean cancelled)throws Exception {
            if(cancelled)return "CANCELLED";
            if(!bound||now<0||now>=deadline)return "ORIGINAL_DEADLINE_EXPIRED";
            if(value==null||!"hepta.general-app-observation.v1".equals(value.optString("schema"))
                    ||!Boolean.TRUE.equals(value.opt("complete")))return "INCOMPLETE_OBSERVATION";
            if(!task.equals(value.optString("task_id"))||!ownerSha.equals(value.optString("owner_sha256"))
                    ||!generation.equals(value.optString("generation"))||!authorization.equals(value.optString("authorization_sha256"))
                    ||!target.equals(value.optString("target_sha256"))||display!=value.optInt("display_id",-1))
                return "CURRENT_BINDING_MISMATCH";
            if(value.has("package")&&!pkg.equals(value.optString("package")))return "PACKAGE_MISMATCH";
            long start=value.optLong("started_elapsed_ms",-1),end=value.optLong("finished_elapsed_ms",-1);
            if(start<0||end<start||now<end||now-start>=90000
                    ||!hex(value.optString("observation_id"),32)||!hex(value.optString("graph_sha256"),64)
                    ||!hex(value.optString("window_set_sha256"),64))return "STALE_OBSERVATION";
            int w=value.optInt("window_id",-1),t=value.optInt("task_id_android",-1);
            JSONArray windows=value.optJSONArray("window_set");
            if(w<0||t<0||windows==null||windows.length()!=1)return "UNOWNED_WINDOW";
            JSONObject row=windows.optJSONObject(0);
            if(row==null||row.optInt("id",-1)!=w||row.optInt("display",-1)!=display
                    ||row.optInt("task",-1)!=t||!pkg.equals(row.optString("package"))
                    ||!row.optBoolean("root_refreshed")||row.optInt("root_window",-1)!=w)
                return "UNOWNED_WINDOW";
            if(window>=0&&(window!=w||androidTask!=t))return "WINDOW_OR_TASK_CHANGED";
            if(window<0){window=w;androidTask=t;}
            return null;
        }
        private void invalidate(String reason){invalid=reason;pendingInput=null;expressionObservation=expressionGraph=null;}
    }

    static JSONObject prompt(JSONObject result)throws Exception {
        JSONObject value=new JSONObject();
        for(String key:new String[]{"supported","verified","reason","requested_expression","clear_observed",
                "accepted_key_count","expression_observed","equals_accepted","pending_key_readback"})
            if(result.has(key))value.put(key,result.get(key));
        return value.put("input_rule","Use the observed clear, digit and arithmetic buttons. Display text fields are not calculator input tools.")
                .put("completion_rule","A current independent preview is enough when verified. Otherwise use equals after the full expression is observed. A success report without verified evidence continues only within the original remaining budget.");
    }

    static boolean continueUnverifiedSuccess(String action,String status,JSONObject result) {
        return "done".equals(action)&&"success".equals(status)&&result!=null
                &&result.optBoolean("supported")&&!result.optBoolean("verified");
    }

    /** Read-only finite key plan. Parsing a model expression grants no input.
     * Keep the existing OWNER AST and private exact-number verifier; unsupported
     * syntax is rejected before a live workflow or first clear is issued. */
    static final class ToolPlan {
        final String ownerSha,expression,canonical;
        final java.util.List<String> keys;
        final int maximumInputs;
        private ToolPlan(String owner,int maximumInputs) {
            need(owner!=null&&maximumInputs>0&&maximumInputs<=org.trillionnium.hepta.background.GeneralAppBudget.EXTENDED.maxRounds,
                    "CALCULATE_ORIGINAL_INPUT_BUDGET");
            Spec original=Spec.fromOwner(owner);
            need(original.supported(),"CALCULATE_"+original.reason);
            String normalized=symbols(owner).replace("乘以","*").replace("乘","*").replace("除以","/").replace("除","/")
                    .replace("加上","+").replace("加","+").replace("减去","-").replace("减","-");
            // The old read-only verifier may recognize a substring. A tool may
            // not silently discard a power, bracket, function or second number.
            need(!normalized.matches("(?s).*[A-Za-z][0-9].*")&&!normalized.matches("(?s).*[0-9][A-Za-z].*")
                    &&!normalized.matches("(?s).*[()\\[\\]{}^%√].*")
                    &&!normalized.contains("平方")&&!normalized.contains("立方")&&!normalized.contains("次方")
                    &&!normalized.contains("开方")&&!normalized.contains("根号"),"CALCULATE_UNMAPPED_EXPRESSION_SYNTAX");
            int at=normalized.indexOf(original.expression);
            need(at>=0&&at==normalized.lastIndexOf(original.expression),"CALCULATE_OWNER_EXPRESSION_AMBIGUOUS");
            String rest=normalized.substring(0,at)+normalized.substring(at+original.expression.length());
            need(!rest.matches("(?s).*[0-9+*/-].*"),"CALCULATE_EXTRA_OWNER_ARITHMETIC");
            String digits=literalKeys(original.expression);
            need(new Parser(digits).parse().canonical.equals(original.canonical),"CALCULATE_OWNER_AST_CHANGED");
            java.util.List<String> values=new java.util.ArrayList<>();values.add("CLEAR");
            for(int i=0;i<digits.length();i++)values.add(Character.toString(digits.charAt(i)));
            values.add("EQUALS");
            need(values.size()<=maximumInputs,"CALCULATE_INPUT_BUDGET_INSUFFICIENT");
            this.ownerSha=sha(owner);this.expression=original.expression;this.canonical=original.canonical;
            this.maximumInputs=maximumInputs;keys=java.util.Collections.unmodifiableList(values);
        }
        static ToolPlan fromOwner(String owner,int maximumInputs){return new ToolPlan(owner,maximumInputs);}
        void requireProposal(String modelExpression) {
            String expression=literalKeys(modelExpression);
            need(canonical.equals(new Parser(expression).parse().canonical),"CALCULATE_MODEL_EXPRESSION_DIFFERS_FROM_OWNER");
        }
        private static String literalKeys(String raw) {
            need(raw!=null&&raw.length()<=160&&!raw.matches("(?s).*[0-9]\\s+[0-9].*"),"CALCULATE_EXPRESSION_BOUND");
            String text=symbols(raw).replaceAll("\\s+","");
            String number="(?:[0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]+)?|[0-9]+(?:\\.[0-9]+)?|\\.[0-9]+)";
            need(text.matches(number+"(?:[+*/-]"+number+")+"),"CALCULATE_UNMAPPED_EXPRESSION_SYNTAX");
            new Parser(text).parse();return text.replace(",","");
        }
        JSONObject evidence()throws Exception {
            return new JSONObject().put("schema","hepta.general-calculator-key-plan.v1").put("owner_sha256",ownerSha)
                    .put("expression",expression).put("owner_ast",canonical).put("key_roles",new JSONArray(keys))
                    .put("required_input_slots",keys.size()).put("original_maximum_inputs",maximumInputs)
                    .put("result_supplied_by_model",false).put("answer_typed",false).put("grants_input_authority",false);
        }
    }
    static boolean toolPage(JSONObject observation)throws Exception{return Page.read(observation)!=null;}
    static String toolKey(JSONObject node)throws Exception{return key(node);}

    private static final class Page {
        final JSONObject formula,input,preview;
        Page(JSONObject formula,JSONObject input,JSONObject preview){this.formula=formula;this.input=input;this.preview=preview;}
        static Page read(JSONObject observation)throws Exception {
            JSONArray nodes=observation.getJSONArray("nodes");
            JSONObject display=unique(nodes,PREFIX+"display_layout"),formula=unique(nodes,PREFIX+"formula");
            JSONObject active=unique(nodes,PREFIX+"formula_or_result"),preview=unique(nodes,PREFIX+"result");
            if(display==null||!visible(display)||!display.optBoolean("enabled"))return null;
            if(formula!=null&&!field(formula,display,observation))return null;
            if(active!=null&&!field(active,display,observation))return null;
            if(preview!=null&&(!field(preview,display,observation)||preview.optBoolean("editable")
                    ||hasAction(preview,SET_TEXT)||preview.optBoolean("clickable")))return null;
            if(active!=null&&formula!=null&&!active.getString("id").equals(formula.getString("id")))
                return new Page(formula,active,preview);
            if(active==null&&formula!=null&&preview!=null
                    &&!formula.getString("id").equals(preview.getString("id")))return new Page(null,formula,preview);
            return null;
        }
        private static boolean field(JSONObject node,JSONObject parent,JSONObject observation)throws Exception {
            return visible(node)&&node.optBoolean("enabled")&&!node.optBoolean("password")
                    &&node.optInt("children",-1)==0&&node.optInt("window",-1)==observation.getInt("window_id")
                    &&parent.getString("id").equals(node.getString("parent"))&&node.getString("text").length()<=256
                    &&!node.optBoolean("showing_hint_text");
        }
    }

    private static String key(JSONObject node)throws Exception {
        if(!visible(node)||!node.optBoolean("enabled")||!node.optBoolean("clickable")
                ||node.optBoolean("editable")||node.optBoolean("password")||node.optBoolean("scrollable")
                ||node.optBoolean("checkable")||node.optInt("children",-1)!=0||!hasAction(node,CLICK)
                ||!node.optString("hint").isEmpty())return null;
        String resource=node.getString("resource"),text=node.getString("text"),description=node.getString("description");
        String clazz=node.getString("class");
        if("android.widget.Button".equals(clazz)) {
            if(resource.matches(Pattern.quote(PREFIX)+"digit_[0-9]")
                    &&text.equals(resource.substring(resource.length()-1))&&description.isEmpty())return text;
            if((PREFIX+"digit_point").equals(resource)&&".".equals(text)&&description.isEmpty())return ".";
            if((PREFIX+"op_positive_negative").equals(resource)&&"+/−".equals(text)&&"正负".equals(description))return "SIGN";
        }
        if(!"android.widget.ImageButton".equals(clazz)||!text.isEmpty())return null;
        String[][] keys={{"clr","清除","CLEAR"},{"eq","等于","EQUALS"},{"del","删除","DELETE"},
                {"op_add","加","+"},{"op_sub","减","-"},{"op_mul","乘","*"},{"op_div","除","/"}};
        for(String[] key:keys)if((PREFIX+key[0]).equals(resource)&&key[1].equals(description))return key[2];
        return null;
    }
    private static JSONObject unique(JSONArray nodes,String resource)throws Exception {
        JSONObject found=null;
        for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);if(resource.equals(n.optString("resource"))){if(found!=null)return null;found=n;}}
        return found;
    }
    private static JSONObject nodeById(JSONArray nodes,String id)throws Exception {
        JSONObject found=null;
        for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);if(id.equals(n.optString("id"))){if(found!=null)return null;found=n;}}
        return found;
    }
    private static boolean visible(JSONObject node) {
        JSONArray b=node.optJSONArray("bounds");
        return node.optBoolean("visible")&&b!=null&&b.length()==4&&b.optInt(0)>=0&&b.optInt(1)>=0
                &&b.optInt(2)>b.optInt(0)&&b.optInt(3)>b.optInt(1);
    }
    private static boolean hasAction(JSONObject node,int wanted) {
        JSONArray actions=node.optJSONArray("actions");if(actions==null)return false;
        for(int i=0;i<actions.length();i++)if(actions.optInt(i,-1)==wanted)return true;return false;
    }
    private static boolean later(JSONObject current,String source,long returned)throws Exception {
        return source!=null&&returned>=0&&!source.equals(current.getString("observation_id"))
                &&current.getLong("started_elapsed_ms")>=returned;
    }
    private static boolean blankOrZero(String value) {
        if(value.trim().isEmpty())return true;
        try{return parseNumber(value).signum()==0;}catch(RuntimeException failure){return false;}
    }
    private static boolean sameInput(String expected,String actual) {
        if(blankOrZero(expected)&&blankOrZero(actual))return true;
        if(sameExpression(expected,actual))return true;
        try{return loose(expected).equals(loose(actual));}catch(RuntimeException failure){return false;}
    }
    private static boolean sameExpression(String a,String b) {
        try{return new Parser(a).parse().canonical.equals(new Parser(b).parse().canonical);}
        catch(RuntimeException failure){return false;}
    }
    private static String loose(String value) {
        String normalized=symbols(value).replaceAll("\\s+","");
        Matcher matcher=NUMBER.matcher(normalized);StringBuilder out=new StringBuilder();int end=0;
        while(matcher.find()){out.append(normalized,end,matcher.start()).append(parseNumber(matcher.group()).stripTrailingZeros().toPlainString());end=matcher.end();}
        return out.append(normalized.substring(end)).toString();
    }
    private static String symbols(String value) {
        String normalized=Normalizer.normalize(value,Normalizer.Form.NFKC).replace('\u2212','-').replace('×','*').replace('÷','/');
        StringBuilder out=new StringBuilder(normalized.length());
        for(int i=0;i<normalized.length();) {
            char left=normalized.charAt(i++);out.append(left);
            if((left>='0'&&left<='9')||left==')') {
                int op=i;
                while(op<normalized.length()&&asciiSpace(normalized.charAt(op)))op++;
                if(op<normalized.length()&&(normalized.charAt(op)=='x'||normalized.charAt(op)=='X')) {
                    int right=op+1;
                    while(right<normalized.length()&&asciiSpace(normalized.charAt(right)))right++;
                    if(right<normalized.length()&&((normalized.charAt(right)>='0'&&normalized.charAt(right)<='9')
                            ||normalized.charAt(right)=='(')) {
                        out.append('*');i=right;
                    }
                }
            }
        }
        return out.toString();
    }
    // Preserve Java Pattern's default ASCII \s, not Character.isWhitespace.
    private static boolean asciiSpace(char value) {
        return value==' '||(value>='\t'&&value<='\r');
    }
    private static String trimCandidate(String value) {
        int first=0,last=value.length();
        while(first<last&&(value.charAt(first)==','||asciiSpace(value.charAt(first))))first++;
        while(last>first&&(value.charAt(last-1)==','||asciiSpace(value.charAt(last-1))))last--;
        // Java $ also matches before one final non-ASCII line terminator.
        if(last==value.length()&&last>first) {
            char end=value.charAt(last-1);
            if(end=='\u0085'||end=='\u2028'||end=='\u2029') {
                int trim=last-1;
                while(trim>first&&(value.charAt(trim-1)==','||asciiSpace(value.charAt(trim-1))))trim--;
                return value.substring(first,trim)+end;
            }
        }
        return value.substring(first,last);
    }
    private static BigDecimal parseNumber(String raw) {
        String text=symbols(raw.replace('\u00a0',',').replace('\u2009',',').replace('\u202f',',')).trim();
        need(text.length()<=256&&text.matches("[+-]?(?:(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]{1,3})?"),
                "NUMERIC_FORMAT");
        BigDecimal result=new BigDecimal(text.replace(",",""));
        need(Math.abs(result.scale())<=128&&result.precision()<=128,"NUMERIC_BOUND");return result;
    }

    private static final class Spec {
        final String expression,canonical,reason;private final BigDecimal expected;
        Spec(String expression,Value value,String reason) {
            this.expression=expression;canonical=value==null?null:value.canonical;this.reason=reason;
            BigDecimal finite=null;
            if(value!=null)try {finite=new BigDecimal(value.fraction.n).divide(new BigDecimal(value.fraction.d));
                if(Math.abs(finite.scale())>128||finite.precision()>128)finite=null;}
            catch(ArithmeticException nonTerminating){/* No tolerant match for a recurring decimal. */}
            expected=finite;
        }
        boolean supported(){return expected!=null;}
        boolean matches(String actual){try{return canonical.equals(new Parser(actual).parse().canonical);}catch(RuntimeException bad){return false;}}
        boolean matchesNumber(String actual){try{return expected!=null&&expected.compareTo(parseNumber(actual))==0;}catch(RuntimeException bad){return false;}}
        static Spec fromOwner(String owner) {
            String normalized=symbols(owner).replace("乘以","*").replace("乘","*").replace("除以","/").replace("除","/")
                    .replace("加上","+").replace("加","+").replace("减去","-").replace("减","-");
            Matcher candidates=CANDIDATE.matcher(normalized);Spec selected=null;
            while(candidates.find()) {
                // Sentence commas may border an expression; only numeric commas
                // inside the expression are grouping separators and must parse.
                String expression=trimCandidate(candidates.group());
                if(expression.length()>160)return new Spec(null,null,"EXPRESSION_BOUND");
                if(!expression.matches("(?s).*[0-9].*")||!expression.matches("(?s).*[+*/-].*"))continue;
                Value value;
                try {Parser parser=new Parser(expression);value=parser.parse();if(parser.operations==0)continue;}
                catch(RuntimeException invalid){return new Spec(null,null,"EXPLICIT_EXPRESSION_UNSUPPORTED");}
                if(selected!=null)return new Spec(null,null,"MULTIPLE_EXPRESSIONS");
                Spec parsed=new Spec(expression,value,"READY");
                if(!parsed.supported())return new Spec(expression,null,"NON_TERMINATING_OR_OVERSIZED_RESULT");
                selected=parsed;
            }
            return selected==null?new Spec(null,null,"NO_SINGLE_EXPLICIT_ARITHMETIC"):selected;
        }
    }
    private static final class Fraction {
        final BigInteger n,d;
        Fraction(BigInteger n,BigInteger d) {
            need(d.signum()!=0,"DIVISION_BY_ZERO");if(d.signum()<0){n=n.negate();d=d.negate();}
            BigInteger gcd=n.gcd(d);this.n=n.divide(gcd);this.d=d.divide(gcd);
            need(this.n.bitLength()<=4096&&this.d.bitLength()<=4096,"ARITHMETIC_BOUND");
        }
        static Fraction decimal(BigDecimal number) {
            int scale=number.scale();return scale>=0?new Fraction(number.unscaledValue(),BigInteger.TEN.pow(scale)):
                    new Fraction(number.unscaledValue().multiply(BigInteger.TEN.pow(-scale)),BigInteger.ONE);
        }
        Fraction apply(char op,Fraction r) {
            if(op=='+')return new Fraction(n.multiply(r.d).add(r.n.multiply(d)),d.multiply(r.d));
            if(op=='-')return new Fraction(n.multiply(r.d).subtract(r.n.multiply(d)),d.multiply(r.d));
            if(op=='*')return new Fraction(n.multiply(r.n),d.multiply(r.d));
            return new Fraction(n.multiply(r.d),d.multiply(r.n));
        }
    }
    private static final class Value {
        final Fraction fraction;final String canonical;
        Value(Fraction fraction,String canonical){this.fraction=fraction;this.canonical=canonical;}
    }
    private static final class Parser {
        final String text;int at,operations,depth;
        Parser(String raw){String normalized=symbols(raw);need(!normalized.matches("(?s).*[0-9]\\s+[0-9].*"),"SPACED_NUMBER");
            text=normalized.replaceAll("\\s+","");need(!text.isEmpty()&&text.length()<=160,"EXPRESSION_BOUND");}
        Value parse(){Value result=sum();need(at==text.length(),"TRAILING_EXPRESSION");return result;}
        Value sum(){Value value=product();while(at<text.length()&&(text.charAt(at)=='+'||text.charAt(at)=='-')){char op=text.charAt(at++);value=combine(value,op,product());}return value;}
        Value product(){Value value=atom();while(at<text.length()&&(text.charAt(at)=='*'||text.charAt(at)=='/')){char op=text.charAt(at++);value=combine(value,op,atom());}return value;}
        Value atom() {
            need(++depth<=16&&at<text.length(),"EXPRESSION_DEPTH");char c=text.charAt(at);Value result;
            if(c=='+'||c=='-'){at++;Value a=atom();result=c=='+'?a:new Value(new Fraction(a.fraction.n.negate(),a.fraction.d),"(-"+a.canonical+")");}
            else if(c=='('){at++;result=sum();need(at<text.length()&&text.charAt(at++)==')',"UNBALANCED_EXPRESSION");}
            else {Matcher m=NUMBER.matcher(text);m.region(at,text.length());need(m.lookingAt(),"NUMBER_EXPECTED");
                BigDecimal value=parseNumber(m.group());at=m.end();result=new Value(Fraction.decimal(value),value.stripTrailingZeros().toPlainString());}
            depth--;return result;
        }
        Value combine(Value a,char op,Value b){need(++operations<=24,"OPERATION_BOUND");return new Value(a.fraction.apply(op,b.fraction),"("+a.canonical+op+b.canonical+")");}
    }
    private static Object nil(String value){return value==null?JSONObject.NULL:value;}
    private static String sha(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static boolean hex(String value,int n){return value!=null&&value.matches("[0-9a-f]{"+n+"}");}
    private static void need(boolean value,String reason){if(!value)throw new IllegalStateException(reason);}
    private GeneralAppCalculatorResult(){}
}
