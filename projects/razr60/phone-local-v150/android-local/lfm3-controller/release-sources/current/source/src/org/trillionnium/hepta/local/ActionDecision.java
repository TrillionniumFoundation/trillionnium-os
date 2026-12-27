package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A single local-model decision. Parsing does not authorize or execute an action.
 * The controller must still validate the exact current observation, package,
 * node, viewport and action preconditions.
 */
public final class ActionDecision {
    public static final String GENERAL_APP_ACTION_SCHEMA="hepta.general-app-action.v1";
    public static final String GENERAL_APP_VISUAL_ACTION_SCHEMA="hepta.general-app-action.v2-image";
    public static boolean generalSchema(String schema){return GENERAL_APP_ACTION_SCHEMA.equals(schema)||GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(schema);}
    public boolean visualPoint(){return GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(actionSchema)&&"click".equals(action)&&imageSha256!=null;}
    /** Local OCR point from the closed calendar child, never set by the model parser. */
    boolean calendarPoint(){return visualPoint()&&toolChildOrigin instanceof GeneralAppCalendarDateTool.Child
            &&((GeneralAppCalendarDateTool.Child)toolChildOrigin).point;}
    public static final String EXPLICIT_READ_ACTION_SCHEMA="hepta.explicit-read-task-action.v1";
    public static final String IME_ACTION_SCHEMA="hepta.observed-action-gbnf.v5-ime-enter";
    public static final String FIXED_INTENT_ACTION_SCHEMA="hepta.observed-action-gbnf.v6-fixed-intents";
    /** Read-only result protocol. A partial result never proves the complete OWNER goal. */
    public static final String OBSERVED_FACT_ACTION_SCHEMA="hepta.observed-action-gbnf.v7-page-fact";
    public static final String OBSERVED_FACT_SUMMARY="Current-page observation only; complete OWNER goal unverified.";
    /** Internal typed requests never enter the model JSON parser or its grammar. */
    static final String TOOL_CHILD_SCHEMA="hepta.internal-tool-child.v1";
    interface ToolChildOrigin {
        void enterService(String task,String authorizationSha,String run,String observation);
        void requireDispatch(String task,String authorizationSha,String run,ActionDecision action);
        Map<String,Object> evidence();
    }
    private static final int MAX_JSON_UTF8_BYTES = 16384;
    private static final int MAX_TEXT_UTF8_BYTES = 4096;
    private static final Pattern OBSERVATION_ID = Pattern.compile("[0-9a-fA-F]{32}");
    private static final Pattern NODE_ID = Pattern.compile("n[0-9]{1,5}");

    public final String action;
    public final String observationId;
    public final String packageName;
    public final String appLabel;
    public final String actionSchema;
    public final String imageSha256;
    public final String nodeId;
    public final String nodeLabel;
    public final String text;
    public final String direction;
    public final String status;
    public final String summary;
    public final String reason;
    public final String query;
    public final String observedField,observedValue;
    public final int x;
    public final int y;
    public final int durationMs;
    public final int offset;
    final ToolChildOrigin toolChildOrigin;

    private ActionDecision(String action, String observationId, String packageName, String appLabel, String actionSchema,
                           String nodeId, String nodeLabel, String text, String direction, String status,
                           String summary, String reason, int x, int y, int durationMs, String query, int offset) {
        this(action,observationId,packageName,appLabel,actionSchema,nodeId,nodeLabel,text,direction,status,
                summary,reason,x,y,durationMs,query,offset,null);
    }
    private ActionDecision(String action,String observationId,String packageName,String appLabel,String actionSchema,
                           String nodeId,String nodeLabel,String text,String direction,String status,
                           String summary,String reason,int x,int y,int durationMs,String query,int offset,ToolChildOrigin origin) {
        this(action,observationId,packageName,appLabel,actionSchema,nodeId,nodeLabel,text,direction,status,
                summary,reason,x,y,durationMs,query,offset,origin,null,null);
    }
    private ActionDecision(String action,String observationId,String packageName,String appLabel,String actionSchema,
                           String nodeId,String nodeLabel,String text,String direction,String status,
                           String summary,String reason,int x,int y,int durationMs,String query,int offset,ToolChildOrigin origin,
                           String observedField,String observedValue) {
        this(action,observationId,packageName,appLabel,actionSchema,nodeId,nodeLabel,text,direction,status,
                summary,reason,x,y,durationMs,query,offset,origin,observedField,observedValue,null);
    }
    private ActionDecision(String action,String observationId,String packageName,String appLabel,String actionSchema,
                           String nodeId,String nodeLabel,String text,String direction,String status,
                           String summary,String reason,int x,int y,int durationMs,String query,int offset,ToolChildOrigin origin,
                           String observedField,String observedValue,String imageSha256) {
        this.imageSha256=imageSha256;
        this.action = action;
        this.observationId = observationId;
        this.packageName = packageName;
        this.appLabel = appLabel;
        this.actionSchema = actionSchema;
        this.nodeId = nodeId;
        this.nodeLabel = nodeLabel;
        this.text = text;
        this.direction = direction;
        this.status = status;
        this.summary = summary;
        this.reason = reason;
        this.x = x;
        this.y = y;
        this.durationMs = durationMs;
        this.query = query;
        this.offset = offset;
        this.toolChildOrigin=origin;
        this.observedField=observedField;this.observedValue=observedValue;
    }

    /** A capability supplied by the controller's already-authorized parent tool,
     * never by JSON, screen text or a manufactured model response. */
    static ActionDecision toolChild(ToolChildOrigin origin,String action,String observation,String pkg,String node,String label){
        if(origin==null||!("back".equals(action)||"click".equals(action))||observation==null
                ||!OBSERVATION_ID.matcher(observation).matches()||!"com.motorola.stylus".equals(pkg))
            throw new IllegalArgumentException("invalid internal Notes child");
        if("click".equals(action)&&(node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty()))
            throw new IllegalArgumentException("internal click requires an observed node/label");
        if("back".equals(action)&&(node!=null||label!=null))throw new IllegalArgumentException("internal Back has no target node");
        return new ActionDecision(action,observation,pkg,null,TOOL_CHILD_SCHEMA,node,label,null,null,null,null,
                "Authorized Notes tool child; not a model decision",-1,-1,0,null,0,origin);
    }


    /** Private Moto public-intent workflow. Model JSON cannot construct this origin. */
    static ActionDecision motoNotesWorkflowChild(GeneralAppMotoNotesTool.Child origin,String action,
            String observation,String node,String label){
        return motoNotesWorkflowChild(origin,action,observation,node,label,null);
    }
    static ActionDecision motoNotesWorkflowChild(GeneralAppMotoNotesTool.Child origin,String action,
            String observation,String node,String label,String value){
        if(origin==null||!("notes.create".equals(action)||"back".equals(action)||"click".equals(action)||"type".equals(action))
                ||observation==null||!OBSERVATION_ID.matcher(observation).matches())
            throw new IllegalArgumentException("invalid Moto Notes workflow child");
        if("click".equals(action)||"type".equals(action)){
            if(node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
                throw new IllegalArgumentException("Moto child requires an observed exact control");
            ObservedTargetLabels.requireProjectedLabel(label);
            if("type".equals(action)){
                if(!GeneralAppTextContract.permitsTypeText(value))throw new IllegalArgumentException("Moto literal body text bound");
            }else if(value!=null)throw new IllegalArgumentException("Moto reopen has no text");
        }else if(node!=null||label!=null||value!=null)throw new IllegalArgumentException("Moto draft/Back has no AX target or text");
        return new ActionDecision(action,observation,"com.motorola.stylus",null,GENERAL_APP_ACTION_SCHEMA,
                node,label,value,null,null,null,"Authorized public Notes draft workflow child; not a model decision",
                -1,-1,0,null,0,origin);
    }

    /** Live single-use Notally grant; strings carry data, never authority. */
    static ActionDecision notallyWorkflowChild(GeneralAppNotallyWriteTool.Child origin,String action,
            String observation,String node,String label,String value){
        if(origin==null||!("click".equals(action)||"type".equals(action)||"back".equals(action))
                ||observation==null||!OBSERVATION_ID.matcher(observation).matches())
            throw new IllegalArgumentException("invalid authorized Notally workflow child");
        if("back".equals(action)){
            if(node!=null||label!=null||value!=null)throw new IllegalArgumentException("scoped Back has no node or text");
        }else{
            if(node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
                throw new IllegalArgumentException("Notally child requires an observed semantic node");
            ObservedTargetLabels.requireProjectedLabel(label);
            if("type".equals(action)){
                if(!GeneralAppTextContract.permitsTypeText(value))throw new IllegalArgumentException("Notally text bound");
            }else if(value!=null)throw new IllegalArgumentException("Notally click has no text");
        }
        return new ActionDecision(action,observation,NotallyWriteWorkflow.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,value,null,null,null,"Authorized local write_note workflow child; not a model decision",
                -1,-1,0,null,0,origin);
    }

    /** Exact private search child; not a model/serialized authority. */
    static ActionDecision productSearchWorkflowChild(GeneralAppProductSearchTool.Child origin,String action,
            String observation,String node,String label,String value){
        if(origin==null||!("click".equals(action)||"type".equals(action))
                ||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
            throw new IllegalArgumentException("invalid authorized product search child");
        ObservedTargetLabels.requireProjectedLabel(label);
        if("type".equals(action)){
            if(!GeneralAppTextContract.permitsTypeText(value))throw new IllegalArgumentException("product query text bound");
        }else if(value!=null)throw new IllegalArgumentException("product search click has no text");
        return new ActionDecision(action,observation,ProductSearchWorkflow.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,value,null,null,null,"Authorized local search_products workflow child; not a model decision",
                -1,-1,0,null,0,origin);
    }

    /** No node/label is invented for the one live initial Product Back child. */
    static ActionDecision productSearchInitialBackChild(GeneralAppProductSearchTool.Child origin,String observation){
        if(origin==null||!origin.initialBack()||observation==null||!OBSERVATION_ID.matcher(observation).matches())
            throw new IllegalArgumentException("invalid live initial product Back child");
        return new ActionDecision("back",observation,ProductSearchWorkflow.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                null,null,null,null,null,null,"Authorized single initial scoped Product Back; not a model decision",
                -1,-1,0,null,0,origin);
    }

    /** Only the original live Calculator Child can enter the ordinary AX path. */
    static ActionDecision calculatorWorkflowChild(GeneralAppCalculatorTool.Child origin,String observation,String node,String label){
        if(origin==null||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
            throw new IllegalArgumentException("invalid live calculator key child");
        ObservedTargetLabels.requireProjectedLabel(label);
        return new ActionDecision("click",observation,GeneralAppCalculatorResult.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,null,null,null,null,"Authorized calculate key; not a model click",
                -1,-1,0,null,0,origin);
    }

    /** Closed original search_flights arrival child; model JSON cannot construct it. */
    static ActionDecision flightCityWorkflowChild(GeneralAppFlightCityTool.Child origin,String observation,String node,String label){
        if(origin==null||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
            throw new IllegalArgumentException("invalid live typed flight arrival child");
        ObservedTargetLabels.requireProjectedLabel(label);
        return new ActionDecision("click",observation,CtripFlightFields.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,null,null,null,null,"Original search_flights arrival child; not another model decision",
                -1,-1,0,null,0,origin);
    }

    /** Only the retained typed Flight child's observed query can use this factory. */
    static ActionDecision flightQueryWorkflowChild(GeneralAppFlightQueryTool.Child origin,String observation,String node,String label){
        if(origin==null||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||node==null||!NODE_ID.matcher(node).matches()||!"查询机票".equals(label))
            throw new IllegalArgumentException("invalid live typed flight query child");
        ObservedTargetLabels.requireProjectedLabel(label);
        return new ActionDecision("click",observation,CtripFlightFields.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,null,null,null,null,"Original search_flights query child; not another model decision",
                -1,-1,0,null,0,origin);
    }

    static ActionDecision calendarWorkflowNode(GeneralAppCalendarDateTool.Child origin,String observation,String node,String label){
        if(origin==null||origin.point||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||node==null||!NODE_ID.matcher(node).matches()||label==null||label.isEmpty())
            throw new IllegalArgumentException("invalid live calendar AX child");
        ObservedTargetLabels.requireProjectedLabel(label);
        return new ActionDecision("click",observation,CtripFlightFields.PACKAGE,null,GENERAL_APP_ACTION_SCHEMA,
                node,label,null,null,null,null,"Authorized local calendar-open child; not a model decision",
                -1,-1,0,null,0,origin);
    }
    static ActionDecision calendarWorkflowPoint(GeneralAppCalendarDateTool.Child origin,String observation,String imageSha,int x,int y){
        if(origin==null||!origin.point||observation==null||!OBSERVATION_ID.matcher(observation).matches()
                ||imageSha==null||!imageSha.matches("[0-9a-f]{64}")||x<0||y<0)
            throw new IllegalArgumentException("invalid live local calendar point child");
        return new ActionDecision("click",observation,CtripFlightFields.PACKAGE,null,GENERAL_APP_VISUAL_ACTION_SCHEMA,
                null,null,null,null,null,null,"Local OCR verified calendar date child; model did not observe image",
                x,y,0,null,0,origin,null,null,imageSha);
    }

    public static final class InvalidActionException extends Exception {
        private static final long serialVersionUID = 1L;

        public InvalidActionException(String message) {
            super(message);
        }
    }

    /** Accepts exactly one flat JSON object; no recovery or substring extraction. */
    public static ActionDecision parse(String raw) throws InvalidActionException {
        return parse(raw, ObservedTargetLabels.ACTION_SCHEMA);
    }

    /** The caller selects an explicit protocol; older or unknown node schemas are not inferred. */
    public static ActionDecision parse(String raw, String schema) throws InvalidActionException {
        boolean explicitRead = EXPLICIT_READ_ACTION_SCHEMA.equals(schema);
        boolean generalVisual = GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(schema);
        boolean generalApp = generalSchema(schema);
        boolean nodeScoped = explicitRead || generalApp;
        boolean observedFact = OBSERVED_FACT_ACTION_SCHEMA.equals(schema);
        boolean fixedIntents = FIXED_INTENT_ACTION_SCHEMA.equals(schema);
        boolean imeProtocol = fixedIntents || IME_ACTION_SCHEMA.equals(schema);
        boolean appLabeled = nodeScoped || observedFact || imeProtocol || ObservedAppLabels.ACTION_SCHEMA.equals(schema);
        require(appLabeled || ObservedTargetLabels.ACTION_SCHEMA.equals(schema), "Unknown action schema");
        require(raw != null && !raw.isEmpty(), "Empty model output");
        require(raw.length() <= MAX_JSON_UTF8_BYTES, "Model output exceeds size bound");
        validateUnicode(raw);
        require(utf8Bytes(raw) <= MAX_JSON_UTF8_BYTES, "Model output exceeds 16384 UTF-8 bytes");
        Map<String, Object> fields = new JsonParser(raw).readObject();
        String action = string(fields, "action");
        require(!observedFact||oneOf(action,"done","wait"),"Page-fact protocol has no input or navigation action");
        require(!nodeScoped||oneOf(action,"click","type","scroll","back","wait","done")||generalApp&&!generalVisual&&"calculate".equals(action),"Explicit read task has no external or submission tools");
        require(!nodeScoped||!"click".equals(action)||fields.containsKey("node_id")
                ||generalVisual&&fields.containsKey("image_sha256"),"Explicit read task requires an actual AX node or its explicit image domain");
        String observationId = string(fields, "observation_id");
        require(OBSERVATION_ID.matcher(observationId).matches(), "Invalid observation_id");
        String packageName = string(fields, "package");
        require(validPackageName(packageName), "Invalid package");
        String reason = fields.containsKey("reason") ? string(fields, "reason") : "";
        require(codePoints(reason) <= 256, "reason exceeds 256 characters");

        String nodeId = null;
        String appLabel = null;
        String nodeLabel = null;
        String text = null;
        String direction = null;
        String status = null;
        String summary = null;
        String observedField = null,observedValue = null,imageSha256 = null;
        int x = -1;
        int y = -1;
        int durationMs = -1;
        String query = null;
        int offset = -1;

        switch (action) {
            case "notes.create":
            case "web.search":
                require(fixedIntents,"fixed intent tools require the explicit v6 schema");
                requireFields(fields,"app_label","package","notes.create".equals(action)?"text":"query");
                appLabel=appLabel(fields);
                String payload=string(fields,"notes.create".equals(action)?"text":"query");
                org.trillionnium.hepta.background.FixedIntentTools.Profile profile=org.trillionnium.hepta.background.FixedIntentTools.forAction(action);
                require(profile.packageName.equals(packageName),"fixed intent package mismatch");
                try{profile.validatePayload(payload);}catch(IllegalArgumentException invalid){throw new InvalidActionException(invalid.getMessage());}
                if("notes.create".equals(action))text=payload;else query=payload;
                break;
            case "open":
                if (appLabeled) {
                    requireFields(fields, "app_label", "package");
                    appLabel = appLabel(fields);
                } else requireFields(fields, "package");
                break;
            case "find_app":
                requireFields(fields, "package", "query", "offset");
                query = string(fields, "query");
                require(query.indexOf('\0') < 0, "query contains NUL");
                require(codePoints(query) <= 64, "query exceeds 64 characters");
                offset = integer(fields, "offset", 0, 4095);
                break;
            case "click":
                if (fields.containsKey("node_id")) {
                    requireFields(fields, "package", "node_label", "node_id");
                    nodeLabel = nodeLabel(fields, !generalApp);
                    nodeId = node(fields);
                } else if(generalVisual) {
                    requireFields(fields,"package","image_sha256","x","y");
                    imageSha256=string(fields,"image_sha256");
                    require(imageSha256.matches("[0-9a-f]{64}"),"Exact original image hash required");
                    x=integer(fields,"x",0,8191);y=integer(fields,"y",0,8191);
                } else {
                    requireFields(fields, "package", "x", "y");
                    x = integer(fields, "x", 0, 1000);
                    y = integer(fields, "y", 0, 1000);
                }
                break;
            case "type":
                requireFields(fields, "package", "node_label", "node_id", "text");
                nodeLabel = nodeLabel(fields, !generalApp);
                nodeId = node(fields);
                text = string(fields, "text");
                require(text.indexOf('\0') < 0, "text contains NUL");
                require(utf8Bytes(text) <= MAX_TEXT_UTF8_BYTES, "text exceeds 4096 UTF-8 bytes");
                if (generalApp) require(GeneralAppTextContract.permitsTypeText(text),
                        "General text exceeds the 1024 Unicode scalar / 4096 UTF-8 byte contract");
                break;
            case "calculate":
                require(generalApp&&!generalVisual,"calculate is a General text planning proposal only");
                requireFields(fields,"package","expression");text=string(fields,"expression");
                require(!text.isEmpty()&&text.length()<=160&&text.indexOf('\0')<0,"bounded calculator expression required");
                break;
            case "submit":
                require(imeProtocol,"submit requires the observed IME action protocol");
                requireFields(fields,"package","node_label","node_id");
                nodeLabel=nodeLabel(fields);nodeId=node(fields);
                break;
            case "scroll":
                requireFields(fields, "package", "node_label", "node_id", "direction");
                nodeLabel = nodeLabel(fields, !generalApp);
                nodeId = node(fields);
                direction = string(fields, "direction");
                require(oneOf(direction, "forward", "backward", "up", "down", "left", "right"),
                        "Invalid scroll direction");
                break;
            case "back":
            case "home":
                requireFields(fields, "package");
                break;
            case "wait":
                requireFields(fields, "package", "duration_ms");
                durationMs = integer(fields, "duration_ms", 100, 2000);
                break;
            case "done":
                if(observedFact&&fields.containsKey("observed_field")){
                    requireFields(fields,"package","status","summary","node_label","node_id","observed_field","observed_value");
                    nodeLabel=nodeLabel(fields);nodeId=node(fields);
                    observedField=string(fields,"observed_field");observedValue=string(fields,"observed_value");
                    require(oneOf(observedField,"text","description"),"Unsupported observed field");
                    require(!observedValue.isEmpty()&&observedValue.length()<=96&&observedValue.indexOf('\0')<0,
                            "Observed value must be one nonempty retained field within 96 UTF-16 units");
                }else requireFields(fields, "package", "status", "summary");
                status = string(fields, "status");
                require(oneOf(status, "success", "partial", "failure"), "Invalid done status");
                require(!observedFact||oneOf(status,"partial","failure"),"Page-fact result cannot claim business success");
                summary = string(fields, "summary");
                require(!summary.isEmpty() && codePoints(summary) <= 1024,
                        "summary must contain 1..1024 characters");
                require(observedField==null||"partial".equals(status)&&OBSERVED_FACT_SUMMARY.equals(summary),
                        "Observed fields require the explicit observation-only partial result");
                break;
            default:
                throw new InvalidActionException("Unsupported action");
        }
        return new ActionDecision(action, observationId, packageName, appLabel, schema, nodeId, nodeLabel, text,
                direction, status, summary, reason, x, y, durationMs, query, offset,null,observedField,observedValue,imageSha256);
    }

    public static String schemaGuide() {
        return "Return exactly one flat JSON object, with double-quoted keys and strings. "
                + "Every action requires action, observation_id (the exact current 32-hex ID), "
                + "and package (the current verified package; open names its target package). "
                + "reason is optional and at most 256 Unicode characters. "
                + "Allowed actions and additional fields: "
                + "open: no additional fields; "
                + "find_app: query,offset (read-only installed launcher search, not an app launch); "
                + "click: either node_label,node_id or both x,y, never both forms; "
                + "type: node_label,node_id,text; "
                + "scroll: node_label,node_id,direction; "
                + "back: no additional fields; home: no additional fields; "
                + "wait: duration_ms; done: status,summary. "
                + "node_id is n followed by 1..5 ASCII digits. "
                + "node_label must precede node_id and copy its exact supplied label, including empty or duplicate labels. "
                + "The label and ID are a pair from this observation; reason never identifies or changes the target. "
                + "x,y are canonical integers 0..1000 from the current observation. "
                + "duration_ms is a canonical integer 100..2000. "
                + "query has 0..64 Unicode characters, no NUL; empty query browses apps. "
                + "offset is a canonical integer 0..4095; use the returned next_offset to page. "
                + "direction is forward,backward,up,down,left,right. "
                + "status is success,partial,failure; summary has 1..1024 Unicode characters. "
                + "text preserves exact Unicode and escaped newlines, contains no NUL, "
                + "and is at most 4096 UTF-8 bytes. "
                + "No other fields, duplicate keys, nested values, booleans, null, "
                + "floating-point numbers, Markdown, explanations, or trailing content. "
                + "The entire JSON is at most 16384 UTF-8 bytes.";
    }

    public static String schemaGuide(String schema) throws InvalidActionException {
        if(generalSchema(schema))return "Return one strict flat JSON action from the supplied current grammar. "
                +"Copy observation_id and package. AX click/type/scroll require the offered node_label and node_id pair. "
                +"JSON object member order is not significant; the exact label/ID/action binding is still required. "
                +"Only the explicit v2 image grammar additionally offers click with the exact image_sha256 and integer x,y in original image pixels. "
                +"No coordinate form exists in General v1. A proposal does not authorize input; follow the current offered domain and original user task.";
        if(OBSERVED_FACT_ACTION_SCHEMA.equals(schema))return "Return one strict flat JSON object. Only wait or done is permitted. "
                +"Every action copies the current observation_id and package. wait has duration_ms 100..2000. "
                +"A plain done has status partial or failure and summary. To report one current-page fact, use done, status partial, "
                +"summary exactly "+OBSERVED_FACT_SUMMARY+", and copy the supplied node_label,node_id,observed_field,observed_value tuple. "
                +"No input, navigation, business success, invented field, rewritten value, duplicate key or extra field is allowed.";
        require(ObservedTargetLabels.ACTION_SCHEMA.equals(schema) || ObservedAppLabels.ACTION_SCHEMA.equals(schema) || IME_ACTION_SCHEMA.equals(schema) || FIXED_INTENT_ACTION_SCHEMA.equals(schema), "Unknown action schema");
        if (ObservedTargetLabels.ACTION_SCHEMA.equals(schema)) return schemaGuide();
        String guide=schemaGuide().replace("open: no additional fields; ",
                "open: app_label before package, copying the exact supplied app-label/package pair, including empty or duplicate labels; ");
        if(FIXED_INTENT_ACTION_SCHEMA.equals(schema))guide+=" notes.create: exact supplied app_label,package,text; web.search: exact supplied app_label,package,query. These only request an editor or web search; never imply saved content or verified results. Fixed payload has 1..1024 Unicode scalars, at most 4096 UTF-8 bytes.";
        return (IME_ACTION_SCHEMA.equals(schema)||FIXED_INTENT_ACTION_SCHEMA.equals(schema))?guide.replace("scroll: node_label,node_id,direction; ",
                "submit: node_label,node_id, only a currently supplied query-labelled IME-enter capability; scroll: node_label,node_id,direction; "):guide;
    }

    private static void requireFields(Map<String, Object> fields, String... required)
            throws InvalidActionException {
        Set<String> allowed = new HashSet<String>(
                Arrays.asList("action", "observation_id", "reason"));
        for (String name : required) {
            require(fields.containsKey(name), "Missing field: " + name);
            allowed.add(name);
        }
        for (String name : fields.keySet()) {
            require(allowed.contains(name), "Field '"+name+"' is not allowed for action '"+fields.get("action")+"'");
        }
    }

    private static String string(Map<String, Object> fields, String name)
            throws InvalidActionException {
        Object value = fields.get(name);
        require(value instanceof String, "Missing or non-string field: " + name);
        return (String) value;
    }

    private static String node(Map<String, Object> fields) throws InvalidActionException {
        String value = string(fields, "node_id");
        require(NODE_ID.matcher(value).matches(), "Invalid node_id");
        return value;
    }

    private static String nodeLabel(Map<String, Object> fields) throws InvalidActionException {
        return nodeLabel(fields, true);
    }

    /** General JSON Schema binds the exact label/ID pair, not object member order.
     * Legacy label-first GBNF protocols retain their explicit wire-order rule. */
    private static String nodeLabel(Map<String, Object> fields, boolean labelFirst) throws InvalidActionException {
        String label = string(fields, "node_label");
        try { ObservedTargetLabels.requireProjectedLabel(label); }
        catch (IllegalArgumentException error) { throw new InvalidActionException(error.getMessage()); }
        if (!labelFirst) return label;
        for (String key : fields.keySet()) {
            if ("node_label".equals(key)) return label;
            require(!"node_id".equals(key), "node_label must precede node_id");
        }
        throw new InvalidActionException("Missing node_label");
    }

    private static String appLabel(Map<String, Object> fields) throws InvalidActionException {
        String label = string(fields, "app_label");
        try { ObservedAppLabels.requireProjectedLabel(label); }
        catch (IllegalArgumentException error) { throw new InvalidActionException(error.getMessage()); }
        for (String key : fields.keySet()) {
            if ("app_label".equals(key)) return label;
            require(!"package".equals(key), "app_label must precede package");
        }
        throw new InvalidActionException("Missing app_label");
    }

    private static int integer(Map<String, Object> fields, String name, int minimum, int maximum)
            throws InvalidActionException {
        Object value = fields.get(name);
        require(value instanceof Integer, "Missing or non-integer field: " + name);
        int number = ((Integer) value).intValue();
        require(number >= minimum && number <= maximum, "Out-of-range field: " + name);
        return number;
    }

    private static boolean oneOf(String value, String... allowed) {
        for (String item : allowed) {
            if (item.equals(value)) {
                return true;
            }
        }
        return false;
    }

    private static int codePoints(String value) {
        return value.codePointCount(0, value.length());
    }

    /**
     * Equivalent to [A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+.
     * Iterate segments so a long model string cannot overflow a regex backtracking stack.
     */
    private static boolean validPackageName(String value) {
        // System dialogs legitimately expose package="android". This only parses
        // identity: open still needs a fresh installed launcher catalogue entry.
        if ("android".equals(value)) return true;
        boolean firstInSegment = true;
        boolean sawDot = false;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '.') {
                if (firstInSegment) return false;
                firstInSegment = true;
                sawDot = true;
            } else {
                boolean letter = (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z');
                if (firstInSegment) {
                    if (!letter) return false;
                    firstInSegment = false;
                } else if (!letter && !(ch >= '0' && ch <= '9') && ch != '_') {
                    return false;
                }
            }
        }
        return sawDot && !firstInSegment;
    }

    private static int utf8Bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }

    private static void validateUnicode(String value) throws InvalidActionException {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isHighSurrogate(ch)) {
                require(i + 1 < value.length() && Character.isLowSurrogate(value.charAt(i + 1)),
                        "Unpaired UTF-16 high surrogate");
                i++;
            } else {
                require(!Character.isLowSurrogate(ch), "Unpaired UTF-16 low surrogate");
            }
        }
    }

    private static void require(boolean condition, String message)
            throws InvalidActionException {
        if (!condition) {
            throw new InvalidActionException(message);
        }
    }

    /** Shared strict flat decoding for a separate explicitly selected protocol. This never constructs an old action. */
    static Map<String,Object> strictFields(String raw)throws InvalidActionException{
        require(raw!=null&&!raw.isEmpty()&&raw.length()<=MAX_JSON_UTF8_BYTES,"Empty or oversized model output");
        validateUnicode(raw);require(utf8Bytes(raw)<=MAX_JSON_UTF8_BYTES,"Model output exceeds 16384 UTF-8 bytes");
        return new JsonParser(raw).readObject();
    }

    /** Only JSON strings and canonical integral tokens are admitted as values. */
    private static final class JsonParser {
        private final String source;
        private int position;

        JsonParser(String source) {
            this.source = source;
        }

        Map<String, Object> readObject() throws InvalidActionException {
            Map<String, Object> fields = new LinkedHashMap<String, Object>();
            whitespace();
            expect('{');
            whitespace();
            if (!take('}')) {
                while (true) {
                    require(peek('"'), "Expected double-quoted JSON key");
                    String key = readString();
                    require(!fields.containsKey(key), "Duplicate JSON key");
                    whitespace();
                    expect(':');
                    whitespace();
                    Object value;
                    if (peek('"')) {
                        value = readString();
                    } else {
                        value = readInteger();
                    }
                    fields.put(key, value);
                    whitespace();
                    if (take('}')) {
                        break;
                    }
                    expect(',');
                    whitespace();
                }
            }
            whitespace();
            require(position == source.length(), "Trailing JSON content");
            return fields;
        }

        private String readString() throws InvalidActionException {
            expect('"');
            StringBuilder value = new StringBuilder();
            while (position < source.length()) {
                char ch = source.charAt(position++);
                if (ch == '"') {
                    String decoded = value.toString();
                    validateUnicode(decoded);
                    return decoded;
                }
                require(ch >= 0x20, "Unescaped JSON control character");
                if (ch != '\\') {
                    value.append(ch);
                    continue;
                }
                require(position < source.length(), "Incomplete JSON escape");
                char escaped = source.charAt(position++);
                switch (escaped) {
                    case '"': value.append('"'); break;
                    case '\\': value.append('\\'); break;
                    case '/': value.append('/'); break;
                    case 'b': value.append('\b'); break;
                    case 'f': value.append('\f'); break;
                    case 'n': value.append('\n'); break;
                    case 'r': value.append('\r'); break;
                    case 't': value.append('\t'); break;
                    case 'u':
                        require(source.length() - position >= 4, "Incomplete Unicode escape");
                        int codeUnit = 0;
                        for (int i = 0; i < 4; i++) {
                            char digit = source.charAt(position++);
                            int hex = hexDigit(digit);
                            require(hex >= 0, "Invalid Unicode escape");
                            codeUnit = (codeUnit << 4) | hex;
                        }
                        value.append((char) codeUnit);
                        break;
                    default:
                        throw new InvalidActionException("Invalid JSON escape");
                }
            }
            throw new InvalidActionException("Unterminated JSON string");
        }

        private Integer readInteger() throws InvalidActionException {
            int start = position;
            boolean negative = take('-');
            require(position < source.length(), "Missing integer");
            if (take('0')) {
                require(!negative, "Negative zero is not a canonical action integer");
                require(position == source.length() || !asciiDigit(source.charAt(position)),
                        "Leading zero in integer");
            } else {
                require(position < source.length() && source.charAt(position) >= '1'
                                && source.charAt(position) <= '9',
                        "Only string or canonical integer JSON values are permitted");
                while (position < source.length() && asciiDigit(source.charAt(position))) {
                    position++;
                }
            }
            if (position < source.length()) {
                char next = source.charAt(position);
                require(next == ',' || next == '}' || isWhitespace(next),
                        "Invalid integer token");
            }
            try {
                return Integer.valueOf(source.substring(start, position));
            } catch (NumberFormatException error) {
                throw new InvalidActionException("Integer exceeds 32-bit range");
            }
        }

        private static int hexDigit(char value) {
            if (value >= '0' && value <= '9') return value - '0';
            if (value >= 'a' && value <= 'f') return value - 'a' + 10;
            if (value >= 'A' && value <= 'F') return value - 'A' + 10;
            return -1;
        }

        private static boolean asciiDigit(char value) {
            return value >= '0' && value <= '9';
        }

        private static boolean isWhitespace(char value) {
            return value == ' ' || value == '\t' || value == '\r' || value == '\n';
        }

        private void whitespace() {
            while (position < source.length() && isWhitespace(source.charAt(position))) {
                position++;
            }
        }

        private boolean peek(char expected) {
            return position < source.length() && source.charAt(position) == expected;
        }

        private boolean take(char expected) {
            if (!peek(expected)) return false;
            position++;
            return true;
        }

        private void expect(char expected) throws InvalidActionException {
            require(take(expected), "Malformed JSON object");
        }
    }
}
