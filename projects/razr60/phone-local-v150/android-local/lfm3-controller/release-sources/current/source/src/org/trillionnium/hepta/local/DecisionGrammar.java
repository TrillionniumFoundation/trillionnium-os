package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Fixed action schema bound to one real observation, never arbitrary caller GBNF. */
public final class DecisionGrammar {
    public static final String SCHEMA=ObservedTargetLabels.ACTION_SCHEMA;
    private LiteRtDecisionSchema.Domain liteRtDomain;
    private List<String> singleAxReadPartialSummaries=Collections.emptyList();
    List<String> singleAxReadPartialSummaries(){return singleAxReadPartialSummaries;}
    String liteRtJsonSchema(){return LiteRtDecisionSchema.create(this,liteRtDomain);}
    public final String observationId, currentPackage, text, sha256;
    public final List<String> actions;
    public final ObservedTargetLabels targets;
    public final String schema;
    public final String visualImageSha256;
    public final int visualWidth,visualHeight;
    final GeneralLfmToolProtocol.Exchange lfm3Tools;
    public final ObservedAppLabels appLabels;
    public final TaskAuthorization.Frame authorization;
    public final Map<String,List<String>> scrollDirections;
    public final Set<String> submitNodes;
    public final Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedIntentTargets;
    /** Intersects OWNER authority with the current controller completion evidence. */
    public final boolean successAllowed;
    /** The exact immutable terminal domain shared by sampling and post-parse checks. */
    public final Set<String> doneStatuses;
    /** Exact observed field tuples; these grant reporting only, never input. */
    public final Map<String,Map<String,String>> pageFacts;

    private DecisionGrammar(ObservedTargetLabels targets,String text,List<String> actions,Map<String,List<String>> scrollDirections,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,Set<String> submits,boolean imeProtocol,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Set<String> doneStatuses){
        this.lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        this.pageFacts=Collections.emptyMap();
        this.doneStatuses=Collections.unmodifiableSet(new TreeSet<String>(doneStatuses));
        this.successAllowed=this.doneStatuses.contains("success");
        this.submitNodes=Collections.unmodifiableSet(new TreeSet<String>(submits));
        this.fixedIntentTargets=Collections.unmodifiableMap(new TreeMap<String,org.trillionnium.hepta.background.FixedIntentTarget>(fixedTargets==null?Collections.<String,org.trillionnium.hepta.background.FixedIntentTarget>emptyMap():fixedTargets));
        this.authorization=authorization;this.appLabels=appLabels;this.schema=fixedTargets!=null?ActionDecision.FIXED_INTENT_ACTION_SCHEMA:imeProtocol?ActionDecision.IME_ACTION_SCHEMA:appLabels==null?SCHEMA:ObservedAppLabels.ACTION_SCHEMA;
        this.scrollDirections=Collections.unmodifiableMap(new TreeMap<String,List<String>>(scrollDirections));
        this.targets=targets;this.observationId=targets.observationId;this.currentPackage=targets.packageName;this.text=text;
        this.actions=Collections.unmodifiableList(new ArrayList<String>(actions));
        byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536)throw new IllegalArgumentException("observed action grammar exceeds bound");
        try{
            StringBuilder hash=new StringBuilder(64);
            for(byte value:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format(Locale.ROOT,"%02x",value&255));
            this.sha256=hash.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }

    /** Read-only descriptions contain no Android action or business terminal. */
    private DecisionGrammar(GuiOwlModelOnlySession.Permit permit,LocalInference.CurrentFrame frame){
        permit.requireGrammarCreation(frame);
        lfm3Tools=null;visualImageSha256=frame.imageSha256;visualWidth=frame.width;visualHeight=frame.height;
        pageFacts=Collections.emptyMap();doneStatuses=Collections.emptySet();successAllowed=false;
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();appLabels=null;
        authorization=permit.authorizationFrame();schema=GuiOwlModelOnlyContract.OBSERVATION_SCHEMA;
        scrollDirections=Collections.emptyMap();observationId=frame.observationId;currentPackage=frame.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,Collections.<String,String>emptyMap());
        actions=Collections.emptyList();StringBuilder rules=new StringBuilder();
        rule(rules,"description",literal("\"")+" json-char{1,96} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        text="# "+GuiOwlModelOnlyContract.OBSERVATION_SCHEMA+"\nroot ::= ws "+literal("{")+" ws "
                +field("description","description")+" ws "+literal("}")+" ws\n"+rules;
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createGuiOwlModelOnly(GuiOwlModelOnlySession.Permit permit,LocalInference.CurrentFrame frame){
        if(permit==null||frame==null)throw new IllegalArgumentException("original model-only permit and current frame required");
        DecisionGrammar grammar=new DecisionGrammar(permit,frame);permit.bindGrammar(frame,grammar);return grammar;
    }

    /** Only this fresh diagnostic owner can bind the answer-independent JSON language. */
    private DecisionGrammar(LocalToolBenchmarkSession.Permit permit,LocalInference.CurrentObservation observation){
        permit.requireGrammarCreation(observation);
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        pageFacts=Collections.emptyMap();doneStatuses=Collections.emptySet();successAllowed=false;
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();appLabels=null;
        authorization=permit.authorizationFrame();schema=LocalToolBenchmarkContract.SCHEMA;
        scrollDirections=Collections.emptyMap();observationId=observation.observationId;currentPackage=observation.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,Collections.<String,String>emptyMap());
        actions=Collections.emptyList();text=LocalToolBenchmarkContract.grammar();
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createLocalToolBenchmark(LocalToolBenchmarkSession.Permit permit,LocalInference.CurrentObservation observation){
        if(permit==null||observation==null)throw new IllegalArgumentException("original diagnostic permit and current own-control evidence required");
        DecisionGrammar grammar=new DecisionGrammar(permit,observation);permit.bindGrammar(observation,grammar);return grammar;
    }

    /** A separate planning-only protocol has no legacy node or terminal domain. */
    private DecisionGrammar(NativeSearchSession.Offer offer,TaskAuthorization.Frame authorization,String text){
        this.lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        this.pageFacts=Collections.emptyMap();
        this.schema=NativeSearchDecision.SCHEMA;this.authorization=authorization;this.appLabels=null;
        this.observationId=offer.planning.id;this.currentPackage=offer.planning.packageName;
        this.targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        this.actions=Collections.singletonList(NativeSearchDecision.ACTION);
        this.scrollDirections=Collections.emptyMap();this.submitNodes=Collections.emptySet();
        this.fixedIntentTargets=Collections.emptyMap();this.doneStatuses=Collections.emptySet();this.successAllowed=false;
        this.text=text;byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536)throw new IllegalArgumentException("native search intent grammar exceeds bound");
        try{
            StringBuilder hash=new StringBuilder(64);
            for(byte value:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format(Locale.ROOT,"%02x",value&255));
            this.sha256=hash.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }

    /** Only the current real Session Offer and its Gate frame can mint this
     * grammar. It cannot reuse a PhoneObservation or enable old action branches. */
    static DecisionGrammar createNativeSearchAuthorized(NativeSearchSession.Offer offer,TaskAuthorization.Frame authorization){
        if(offer==null||authorization==null)throw new IllegalArgumentException("actual search Offer and authorization required");
        offer.requireForGrammar(authorization);
        NativeSearchPlanning planning=offer.planning;
        if(planning==null||!NativeAppEvidence.id(planning.id)||!NativeAppGoal.XIAOMI_PACKAGE.equals(planning.packageName)
                ||planning.role==null||!NativeAppEvidence.sha(planning.role.roleId))
            throw new IllegalArgumentException("actual search planning identity required");
        StringBuilder rules=new StringBuilder();
        rule(rules,"native-open-search",prefix(NativeSearchDecision.ACTION,planning.id)
                +field("package",jsonValue(planning.packageName))+comma()+field("role_id",jsonValue(planning.role.roleId))+ending());
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return new DecisionGrammar(offer,authorization,"root ::= ws native-open-search ws\n"+rules.toString());
    }

    /** Independent calendar proposal schema. No old target, terminal or coordinate
     * capability is inserted into the generic ActionDecision grammar. */
    private DecisionGrammar(NativeAppSession.CalendarOffer offer,TaskAuthorization.Frame authorization){
        this.lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        this.pageFacts=Collections.emptyMap();
        schema=NativeCalendarDateIntent.SCHEMA;this.authorization=authorization;appLabels=null;
        observationId=offer.source.facts.observationId;currentPackage=offer.source.facts.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());actions=Collections.singletonList(NativeCalendarDateIntent.ACTION);
        scrollDirections=Collections.emptyMap();submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();successAllowed=false;text=offer.protocol.grammar;
        byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536||!offer.protocol.grammarSha256.equals(MobiMindContract.sha(bytes)))
            throw new IllegalArgumentException("exact bounded calendar protocol grammar required");
        sha256=offer.protocol.grammarSha256;
    }
    static DecisionGrammar createNativeCalendarAuthorized(NativeAppSession.CalendarOffer offer,
            TaskAuthorization.Frame authorization)throws Exception{
        if(offer==null||authorization==null)throw new IllegalArgumentException("actual Calendar Offer and Gate required");
        offer.claimGrammar(authorization);
        try{return new DecisionGrammar(offer,authorization);}
        catch(RuntimeException refused){offer.close();throw refused;}
    }

    /** A fixed planning-only LFM note request has no ordinary AX or done domain. */
    private DecisionGrammar(GeneralAppLfmNoteProposal.Request request,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=GeneralAppLfmNoteProposal.SCHEMA;authorization=frame;appLabels=null;
        observationId=request.observationId;currentPackage=request.originalTask.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList("write_note");scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        StringBuilder rules=new StringBuilder();
        rule(rules,"title-string",jsonValue(request.expectedTitle));
        rule(rules,"content-string",jsonValue(request.expectedContent));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" ([\"\\\\/bfnrt] | "+literal("u")+" [0-9a-fA-F]{4})\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        text="# "+schema+"\nroot ::= ws "+literal("{")+" ws "+field("tool",jsonValue("write_note"))
                +comma()+field("title","title-string")+comma()+field("content","content-string")
                +" ws "+literal("}")+" ws\n"+rules;
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createLfmNoteProposal(GeneralAppLfmNoteProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null)throw new IllegalArgumentException("original LFM note request and gate required");
        request.claimGrammar(frame);
        DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** A fixed planning-only Qwen note request has no ordinary AX or done domain. */
    private DecisionGrammar(GeneralAppQwenNoteProposal.Request request,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=GeneralAppQwenNoteProposal.SCHEMA;authorization=frame;appLabels=null;
        observationId=request.observationId;currentPackage=request.originalTask.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList("write_note");scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        StringBuilder rules=new StringBuilder();
        if(request.ownerFieldSourcesJson==null){
            rule(rules,"title-string",literal("\"")+" json-char{1,120} "+literal("\""));
            rule(rules,"content-string",literal("\"")+" json-char{1,2048} "+literal("\""));
        }else{
            rule(rules,"title-string",jsonValue(request.expectedTitle));
            rule(rules,"content-string",jsonValue(request.expectedContent));
        }
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" ([\"\\\\/bfnrt] | "+literal("u")+" [0-9a-fA-F]{4})\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        text="# "+schema+"\nroot ::= ws "+literal("{")+" ws "+field("tool",jsonValue("write_note"))
                +comma()+field("title","title-string")+comma()+field("content","content-string")
                +" ws "+literal("}")+" ws\n"+rules;
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createQwenNoteProposal(GeneralAppQwenNoteProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null)throw new IllegalArgumentException("original Qwen note request and gate required");
        request.claimGrammar(frame);
        DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** A fixed planning-only Mobi note request has no ordinary AX or done domain. */
    private DecisionGrammar(GeneralAppMobiNoteProposal.Request request,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=GeneralAppMobiNoteProposal.SCHEMA;authorization=frame;appLabels=null;
        observationId=request.observationId;currentPackage=request.originalTask.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList("write_note");scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        StringBuilder rules=new StringBuilder();
        // Both legacy and span-backed owners already carry the same validated exact fields.
        // A bounded JSON-string repetition is not an owner contract and can exceed native limits.
        rule(rules,"title-string",jsonValue(request.expectedTitle));
        rule(rules,"content-string",jsonValue(request.expectedContent));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" ([\"\\\\/bfnrt] | "+literal("u")+" [0-9a-fA-F]{4})\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        text="# "+schema+"\nroot ::= ws "+literal("{")+" ws "+field("tool",jsonValue("write_note"))
                +comma()+field("title","title-string")+comma()+field("content","content-string")
                +" ws "+literal("}")+" ws\n"+rules;
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createMobiNoteProposal(GeneralAppMobiNoteProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null)throw new IllegalArgumentException("original Mobi note request and gate required");
        request.claimGrammar(frame);
        DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** A fixed planning-only Mini5 note request has no ordinary AX or done domain. */
    private DecisionGrammar(GeneralAppMini5NoteProposal.Request request,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=GeneralAppMini5NoteProposal.SCHEMA;authorization=frame;appLabels=null;
        observationId=request.observationId;currentPackage=request.originalTask.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList("write_note");scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        StringBuilder rules=new StringBuilder();
        // Both legacy and span-backed owners already carry the same validated exact fields.
        // A bounded JSON-string repetition is not an owner contract and can exceed native limits.
        rule(rules,"title-string",jsonValue(request.expectedTitle));
        rule(rules,"content-string",jsonValue(request.expectedContent));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" ([\"\\\\/bfnrt] | "+literal("u")+" [0-9a-fA-F]{4})\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        text="# "+schema+"\nroot ::= ws "+literal("{")+" ws "+field("tool",jsonValue("write_note"))
                +comma()+field("title","title-string")+comma()+field("content","content-string")
                +" ws "+literal("}")+" ws\n"+rules;
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createMini5NoteProposal(GeneralAppMini5NoteProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null)throw new IllegalArgumentException("original Mini5 note request and gate required");
        request.claimGrammar(frame);
        DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** Planning only; the actual native callback and receipt create the proposal. */
    private DecisionGrammar(GeneralAppNativeSearchProposal.Request request,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=request.schema;authorization=frame;appLabels=null;
        observationId=request.observationId;currentPackage=request.originalTask.packageName;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList(request.spec.tool);scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        text="search_products".equals(request.spec.tool)?productSearchPlanningRules(request.spec):flightSearchPlanningRules();
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static String flightSearchPlanningRules(){
        StringBuilder rules=new StringBuilder();
        rule(rules,"city-string",literal("\"")+" json-char{2,12} "+literal("\""));
        rule(rules,"date-string",literal("\"")+" [0-9]{4} "+literal("-")+" [0-9]{2} "+literal("-")+" [0-9]{2} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" ([\"\\\\/bfnrt] | "+literal("u")+" [0-9a-fA-F]{4})\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return "# "+GeneralAppNativeSearchProposal.SCHEMA+"\nroot ::= ws "+literal("{")+" ws "+field("tool",jsonValue("search_flights"))
                +comma()+field("from","city-string")+comma()+field("to","city-string")
                +comma()+field("departure_date","date-string")+comma()+field("adults",literal("1"))
                +comma()+field("trip",jsonValue("one_way"))+comma()+field("cabin",jsonValue("economy"))
                +" ws "+literal("}")+" ws\n"+rules;
    }
    static DecisionGrammar createNativeFlightSearchProposal(GeneralAppNativeSearchProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null||!"search_flights".equals(request.spec.tool))throw new IllegalArgumentException("original native flight request and gate required");
        request.claimGrammar(frame);DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** The existing two-field proposal, constrained to the original parsed model span.
     * This data-only method creates no live request, proposal or Android capability. */
    static String productSearchPlanningRules(GeneralAppSearchProposal.Spec spec){
        if(spec==null||!"search_products".equals(spec.tool)
                ||!ProductSearchWorkflow.PACKAGE.equals(spec.packageName)||spec.query==null
                ||spec.query.isEmpty()||spec.query.length()>32)
            throw new IllegalArgumentException("original product query spec required");
        StringBuilder rules=new StringBuilder();
        rule(rules,"query-string",jsonValue(spec.query));
        rule(rules,"ws",literal(""));
        return "# "+GeneralAppNativeSearchProposal.PRODUCT_SCHEMA+"\nroot ::= "+literal("{")
                +field("tool",jsonValue("search_products"))+comma()+field("query","query-string")
                +literal("}")+"\n"+rules;
    }
    static DecisionGrammar createNativeProductSearchProposal(GeneralAppNativeSearchProposal.Request request,TaskAuthorization.Frame frame)throws Exception{
        if(request==null||frame==null||!"search_products".equals(request.spec.tool))
            throw new IllegalArgumentException("original native product request and gate required");
        request.claimGrammar(frame);DecisionGrammar result=new DecisionGrammar(request,frame);
        request.bindGrammar(result);return result;
    }

    /** Planning-only expression. No Android key, coordinate or success branch. */
    private DecisionGrammar(String calculatorObservation,TaskAuthorization.Frame frame){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=ActionDecision.GENERAL_APP_ACTION_SCHEMA;authorization=frame;appLabels=null;
        observationId=calculatorObservation;currentPackage=GeneralAppCalculatorResult.PACKAGE;
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.singletonList("calculate");scrollDirections=Collections.emptyMap();
        submitNodes=Collections.emptySet();fixedIntentTargets=Collections.emptyMap();
        doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();successAllowed=false;
        text=calculatorPlanningRules(observationId,currentPackage);
        sha256=MobiMindContract.sha(text.getBytes(StandardCharsets.UTF_8));
    }
    static DecisionGrammar createCalculatorProposal(GeneralAppCalculatorTool.Grant grant,TaskAuthorization.Frame frame)throws Exception{
        if(grant==null||frame==null)throw new IllegalArgumentException("live calculator grant required");
        grant.requireGrammar(frame);
        DecisionGrammar value=new DecisionGrammar(grant.context.id,frame);grant.bindGrammar(value);return value;
    }
    // Data-only grammar factory, shared with production-method HOST checks.
    // It cannot create a DecisionGrammar or a live grant by itself.
    static String calculatorPlanningRules(String observation,String pkg){
        if(observation==null||!observation.matches("[0-9a-f]{32}")||!GeneralAppCalculatorResult.PACKAGE.equals(pkg))
            throw new IllegalArgumentException("calculator planning identity");
        StringBuilder rules=new StringBuilder();
        rule(rules,"calculate",prefix("calculate",observation)+field("package",jsonValue(pkg))
                +comma()+field("expression","expression-string")+ending());
        rule(rules,"expression-string",literal("\"")+" [0-9.,+*/ \\-]{1,160} "+literal("\""));
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return "root ::= ws calculate ws\n"+rules;
    }

    /** A catalogue proposal has no Android action or completion capability. */
    private DecisionGrammar(GeneralAppAutoSelection.Offer offer,TaskAuthorization.Frame frame,String text){
        lfm3Tools=null;visualImageSha256=null;visualWidth=0;visualHeight=0;
        schema=GeneralAppAutoSelection.SCHEMA;authorization=frame;appLabels=null;
        observationId=offer.id;currentPackage="org.trillionnium.hepta.local";
        targets=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,observationId,currentPackage,
                Collections.<String,String>emptyMap());
        actions=Collections.emptyList();scrollDirections=Collections.emptyMap();submitNodes=Collections.emptySet();
        fixedIntentTargets=Collections.emptyMap();doneStatuses=Collections.emptySet();pageFacts=Collections.emptyMap();
        successAllowed=false;this.text=text;byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536)throw new IllegalArgumentException("bounded selection grammar required");
        sha256=MobiMindContract.sha(bytes);
    }
    static DecisionGrammar createGeneralAppSelection(GeneralAppAutoSelection.Offer offer,TaskAuthorization.Frame frame){
        if(offer==null)throw new IllegalArgumentException("actual catalogue offer required");
        offer.claimGrammar(frame);
        List<String> ids=offer.promptCatalogue.candidateIds;
        String start=literal("{")+" ws "+field("selection_id",jsonValue(offer.id))+comma();
        String end=comma()+field("reason","reason-string")+ending();StringBuilder rules=new StringBuilder();
        rule(rules,"selected",start+field("status",jsonValue("selected"))+comma()
                +field("candidate_id","("+alternatives(ids)+")")+end);
        rule(rules,"unselected",start+field("status","("+alternatives(java.util.Arrays.asList("ambiguous","unavailable"))+")")
                +comma()+field("candidate_id",literal("null"))+end);
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return new DecisionGrammar(offer,frame,"root ::= ws (selected | unselected) ws\n"+rules);
    }

    /** A format-only subset of this already observed and OWNER-bound grammar.
     * The schema and every immutable authority/domain object remain identical. */
    DecisionGrammar compactReasonAndWhitespace(){
        if(NativeCalendarDateIntent.SCHEMA.equals(schema))
            throw new IllegalStateException("the exact Calendar Offer grammar cannot be replaced by a second grammar object");
        String reasonRule="reason-string ::= "+literal("\"")+" json-char{1,96} "+literal("\"")+"\n";
        String compactReasonRule="reason-string ::= "+literal("\"")+" json-char{1,24} "+literal("\"")+"\n";
        String whitespaceRule="ws ::= [ \\t\\n\\r]{0,8}\n";
        if(text.indexOf(reasonRule)<0||text.indexOf(reasonRule)!=text.lastIndexOf(reasonRule)
                ||text.indexOf(whitespaceRule)<0||text.indexOf(whitespaceRule)!=text.lastIndexOf(whitespaceRule))
            throw new IllegalStateException("exact generated reason and whitespace rules required");
        return new DecisionGrammar(this,text.replace(reasonRule,compactReasonRule)
                .replace(whitespaceRule,"ws ::= "+literal("")+"\n"));
    }

    /** A typed, same-frame Sico transport. Its hash is the native sampler hash;
     * the controller retains this original object for all action authorization. */
    DecisionGrammar forSicoTransport(SicoGuiBinding binding){
        if(binding==null||binding.policy!=this||binding.protocol==null
                ||binding.protocol.targets!=targets||authorization==null||!pageFacts.isEmpty()
                ||!(ActionDecision.IME_ACTION_SCHEMA.equals(schema)||ActionDecision.FIXED_INTENT_ACTION_SCHEMA.equals(schema)))
            throw new IllegalArgumentException("same native policy and typed Sico binding required");
        return new DecisionGrammar(this,binding.protocol.grammar,SicoGuiProtocol.SCHEMA,pageFacts);
    }

    /** Format-only General Sico transport; the original policy still owns dispatch. */
    DecisionGrammar forGeneralSicoTransport(GeneralSicoToolProtocol.Exchange exchange){
        if(exchange==null||exchange.policy!=this||exchange.base==null||exchange.base.targets!=targets
                ||authorization==null||lfm3Tools!=null||!pageFacts.isEmpty()
                ||!(ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(schema)
                    ||ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(schema))
                ||!exchange.grammar.startsWith(GeneralSicoToolProtocol.MARKER))
            throw new IllegalArgumentException("same current General policy and typed Sico exchange required");
        return new DecisionGrammar(this,exchange.grammar,GeneralSicoToolProtocol.SCHEMA,pageFacts);
    }

    /** Author-format transport retains the exact original owned image policy. */
    DecisionGrammar forGeneralGuiOwlTransport(GeneralGuiOwlToolProtocol.Exchange exchange){
        if(exchange==null||exchange.policy!=this||exchange.codec==null||exchange.image==null
                ||authorization==null||lfm3Tools!=null||!pageFacts.isEmpty()
                ||!ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(schema)
                ||!observationId.equals(exchange.codec.source.observation)||!currentPackage.equals(exchange.codec.source.packageName)
                ||!exchange.image.imageSha256.equals(visualImageSha256)
                ||exchange.image.width!=visualWidth||exchange.image.height!=visualHeight
                ||!exchange.grammar.startsWith(GeneralGuiOwlToolProtocol.MARKER))
            throw new IllegalArgumentException("same current General image policy and typed GUI-Owl exchange required");
        return new DecisionGrammar(this,exchange.grammar,GeneralGuiOwlToolProtocol.SCHEMA,pageFacts);
    }

    /** The actual SDK transport retains every original policy/domain object. */
    DecisionGrammar forLfm3Transport(GeneralLfmToolProtocol.Exchange exchange){
        if(exchange==null||exchange.policy!=this||lfm3Tools!=null||authorization==null
                ||!ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(schema)||!pageFacts.isEmpty())
            throw new IllegalArgumentException("same current General policy and LFM tool exchange required");
        return new DecisionGrammar(this,exchange.grammar,exchange.transportSchema(),pageFacts,exchange);
    }

    private DecisionGrammar(DecisionGrammar original,String text){
        this(original,text,original.schema,original.pageFacts);
    }
    private DecisionGrammar(DecisionGrammar original,String text,String resultSchema,Map<String,Map<String,String>> facts){
        this(original,text,resultSchema,facts,null);
    }
    private DecisionGrammar(DecisionGrammar original,String text,String resultSchema,Map<String,Map<String,String>> facts,GeneralLfmToolProtocol.Exchange tools){
        this(original,text,resultSchema,facts,tools,original.visualImageSha256,original.visualWidth,original.visualHeight);
    }
    private DecisionGrammar(DecisionGrammar original,String text,String resultSchema,Map<String,Map<String,String>> facts,
            GeneralLfmToolProtocol.Exchange tools,String imageSha,int width,int height){
        this.visualImageSha256=imageSha;this.visualWidth=width;this.visualHeight=height;
        this.lfm3Tools=tools;
        this.singleAxReadPartialSummaries=original.singleAxReadPartialSummaries;
        this.observationId=original.observationId;this.currentPackage=original.currentPackage;
        this.schema=resultSchema;this.targets=original.targets;this.appLabels=original.appLabels;
        this.authorization=original.authorization;this.pageFacts=facts;
        boolean resultOnly=ActionDecision.OBSERVED_FACT_ACTION_SCHEMA.equals(resultSchema);
        if(ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(resultSchema)&&imageSha!=null&&authorization.allows("click")){
            List<String> all=new ArrayList<String>(original.actions);if(!all.contains("click"))all.add("click");
            this.actions=Collections.unmodifiableList(all);
        }else this.actions=resultOnly?Collections.unmodifiableList(original.actions.contains("wait")
                ?java.util.Arrays.asList("wait","done"):Collections.singletonList("done")):original.actions;
        this.scrollDirections=resultOnly?Collections.<String,List<String>>emptyMap():original.scrollDirections;
        this.submitNodes=resultOnly?Collections.<String>emptySet():original.submitNodes;
        this.fixedIntentTargets=resultOnly?Collections.<String,org.trillionnium.hepta.background.FixedIntentTarget>emptyMap():original.fixedIntentTargets;
        this.successAllowed=resultOnly?false:original.successAllowed;
        this.doneStatuses=resultOnly?completionStatuses(original.authorization,false,original.doneStatuses):original.doneStatuses;
        this.text=text;
        byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>65536)throw new IllegalArgumentException("observed action grammar exceeds bound");
        try{
            StringBuilder hash=new StringBuilder(64);
            for(byte value:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format(Locale.ROOT,"%02x",value&255));
            this.sha256=hash.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }

    /** Narrow an existing OWNER-bound domain to wait/terminal reporting. Source
     * provenance is retained by the controller's same-frame Offer, not this map. */
    DecisionGrammar forObservedPageFacts(Map<String,Map<String,String>> actual){
        if(authorization==null||appLabels==null||actual==null||actual.isEmpty()||actual.size()>16
                ||!actions.contains("done")||!doneStatuses.contains("partial")||successAllowed
                ||!new java.util.HashSet<String>(java.util.Arrays.asList("open","find_app","wait","done"))
                    .containsAll(authorization.authorization.allowedTools))
            throw new IllegalArgumentException("page facts require an already read-only, incomplete OWNER domain");
        Map<String,Map<String,String>> copy=new TreeMap<String,Map<String,String>>();
        List<String> pairs=new ArrayList<String>();
        for(Map.Entry<String,Map<String,String>> entry:actual.entrySet()){
            Map<String,String> row=entry.getValue();
            if(row==null||!row.keySet().equals(new java.util.HashSet<String>(java.util.Arrays.asList(
                    "node_label","node_id","observed_field","observed_value"))))
                throw new IllegalArgumentException("complete observed field tuple required");
            String node=row.get("node_id"),fieldName=row.get("observed_field"),value=row.get("observed_value");
            if(!entry.getKey().equals(node+":"+fieldName)||!targets.matches(observationId,currentPackage,node,row.get("node_label"))
                    ||!("text".equals(fieldName)||"description".equals(fieldName))||value==null||value.isEmpty()
                    ||value.length()>96||value.indexOf('\0')>=0)
                throw new IllegalArgumentException("observed field differs from the current projection");
            Map<String,String> frozen=Collections.unmodifiableMap(new TreeMap<String,String>(row));copy.put(entry.getKey(),frozen);
            pairs.add("("+field("node_label",jsonValue(row.get("node_label")))+comma()+field("node_id",jsonValue(node))
                    +comma()+field("observed_field",jsonValue(fieldName))+comma()+field("observed_value",jsonValue(value))+")");
        }
        StringBuilder rules=new StringBuilder();List<String> branches=new ArrayList<String>();
        if(actions.contains("wait")){
            branches.add("wait");rule(rules,"wait",prefix("wait",observationId)+field("package",jsonValue(currentPackage))
                    +comma()+field("duration_ms","duration")+ending());
            rule(rules,"duration","[1-9] [0-9]{2} | "+literal("1")+" [0-9]{3} | "+literal("2000"));
        }
        branches.add("done-plain");branches.add("done-observed");
        rule(rules,"done-plain",prefix("done",observationId)+field("package",jsonValue(currentPackage))
                +comma()+field("status","status")+comma()+field("summary","summary-string")+ending());
        rule(rules,"done-observed",prefix("done",observationId)+field("package",jsonValue(currentPackage))
                +comma()+field("status",jsonValue("partial"))+comma()+field("summary",jsonValue(ActionDecision.OBSERVED_FACT_SUMMARY))
                +comma()+"observed-field"+ending());
        rule(rules,"observed-field",join(pairs," | "));
        rule(rules,"status",alternatives(completionStatuses(authorization,false,doneStatuses)));
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        rule(rules,"summary-string",literal("\"")+" json-char{1,1024} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return new DecisionGrammar(this,"root ::= ws ("+join(branches," | ")+") ws\n"+rules,
                ActionDecision.OBSERVED_FACT_ACTION_SCHEMA,Collections.unmodifiableMap(copy));
    }

    public static DecisionGrammar create(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,ObservedTargetLabels targets){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,targets,null,null,false,Collections.<String>emptySet(),false,null);
    }

    /** Explicit v4 entry; missing app metadata never selects the legacy grammar. */
    public static DecisionGrammar createAppLabeled(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels){
        if(appLabels==null)throw new IllegalArgumentException("observed app pairs are required");
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,targets,appLabels,null,false,Collections.<String>emptySet(),false,null);
    }

    public static DecisionGrammar createAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization){
        TaskAuthorization.require(authorization!=null,"动作语法缺少用户授权");
        if(appLabels==null)throw new IllegalArgumentException("observed app pairs are required");
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,targets,appLabels,authorization,false,Collections.<String>emptySet(),false,null);
    }

    /** A background display has no global HOME tool. Owner authorization is retained unchanged. */
    public static DecisionGrammar createBackgroundAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization){
        TaskAuthorization.require(authorization!=null,"后台动作语法缺少用户授权");
        if(appLabels==null)throw new IllegalArgumentException("observed app pairs are required");
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,targets,appLabels,authorization,true,Collections.<String>emptySet(),false,null);
    }

    /** Explicit v5 entry. Legacy grammar entry points cannot acquire submit. */
    public static DecisionGrammar createImeAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background){
        return createImeAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,null);
    }
    /** A task filter removes branches from the already observed/authorized
     * domain. Node, launcher and fixed-tool sets must be narrowed consistently. */
    public static DecisionGrammar createImeAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Set<String> taskTools){
        return createImeAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,taskTools,true);
    }
    /** A completion predicate can only remove success. It cannot grant a tool,
     * satisfy OWNER authority or replace the final observation/cleanup check. */
    public static DecisionGrammar createImeAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Set<String> taskTools,boolean successEligible){
        return createImeAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,taskTools,successEligible,null);
    }
    /** A current domain may only remove terminal choices, never grant success. */
    public static DecisionGrammar createImeAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Set<String> taskTools,boolean successEligible,Set<String> taskDoneStatuses){
        TaskAuthorization.require(authorization!=null,"IME 动作语法缺少用户授权");
        if(appLabels==null||targets==null||submitActions==null||submitActions.size()>200)
            throw new IllegalArgumentException("observed query action projection required");
        Set<String> submits=checkedNodes(submitActions.keySet());
        for(String id:submits)if(!targets.labels.containsKey(id)||submitActions.get(id)==null||!submitActions.get(id).queryAllowed())
            throw new IllegalArgumentException("submit is not a supplied query-labelled action");
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submits,true,null,Collections.<String,String>emptyMap(),taskTools,successEligible,false,taskDoneStatuses);
    }

    /** Narrow existing native edit branches to the immutable current-domain
     * node/value pairs. This does not grant a tool or replace service checks. */
    static DecisionGrammar createNativeLiteralAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,
            Set<String> taskTools,boolean successEligible,Set<String> taskDoneStatuses,NativeAppDomain domain){
        if(domain==null||authorization==null||!background||editableNodes==null||editableNodes.isEmpty()
                ||!domain.frame.observationId.equals(observationId)||!domain.frame.packageName.equals(currentPackage)
                ||!domain.frame.taskId.equals(authorization.taskId)
                ||!domain.frame.ownerSha.equals(authorization.authorization.instructionSha256)
                ||!domain.frame.authorizationSha.equals(authorization.authorization.sha256)
                ||!domain.editValues.keySet().containsAll(editableNodes)
                ||fixedTargets!=null&&!fixedTargets.isEmpty())
            throw new IllegalArgumentException("native literal edits require the same current frame and OWNER domain");
        // Keep the original v5/v6 validation, including OWNER and task filtering.
        DecisionGrammar checked=fixedTargets==null
                ?createImeAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                        submitActions,targets,appLabels,authorization,background,taskTools,successEligible,taskDoneStatuses)
                :createFixedIntentAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                        submitActions,targets,appLabels,authorization,background,fixedTargets,
                        Collections.<String,String>emptyMap(),taskTools,successEligible,taskDoneStatuses);
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,checked.submitNodes,true,fixedTargets,
                Collections.<String,String>emptyMap(),taskTools,successEligible,false,taskDoneStatuses,domain.editValues);
    }

    /** Narrow nonterminal entry for a verified, finite native readiness phase.
     * Ordinary task masks still require terminal reporting. The caller binds
     * this to the same current NativeAppDomain; this factory can emit only wait. */
    static DecisionGrammar createBoundedWaitAuthorized(String observationId,String currentPackage,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,Set<String> taskTools){
        TaskAuthorization.require(authorization!=null&&authorization.allows("wait"),"bounded wait requires unchanged OWNER authority");
        if(targets==null||appLabels==null||!Collections.singleton("wait").equals(taskTools))
            throw new IllegalArgumentException("exact current wait-only projection required");
        return createInternal(observationId,currentPackage,Collections.<String>emptySet(),Collections.<String>emptySet(),
                Collections.<String>emptySet(),Collections.<String,ObservedScrollActions>emptyMap(),targets,appLabels,authorization,true,
                Collections.<String>emptySet(),true,null,Collections.<String,String>emptyMap(),taskTools,false,true);
    }

    /** Closed nonterminal grammar for one current, OWNER-permitted modal Back.
     * This is only a model restriction. It neither consumes nor dispatches Back;
     * the existing Session reservation and service action checks still apply. */
    static DecisionGrammar createImageModalNavigationAuthorized(NativeAppDomain domain,
            ObservedTargetLabels targets,ObservedAppLabels apps,TaskAuthorization.Frame authorization,Set<String> original,boolean fixedProtocol){
        if(domain==null)throw new IllegalArgumentException("current modal domain required");
        domain.requireImageModalNavigationGrammar(authorization,original);
        NativeAppEvidence.Frame frame=domain.frame;Set<String> tools=domain.toolMask(original);
        if(targets==null||apps==null||!frame.observationId.equals(targets.observationId)
                ||!frame.packageName.equals(targets.packageName)||!targets.labels.isEmpty()
                ||!frame.observationId.equals(apps.observationId)||!frame.packageName.equals(apps.currentPackage)
                ||!apps.labels.isEmpty()||!tools.contains("back")||tools.size()>2
                ||!new TreeSet<String>(java.util.Arrays.asList("back","wait")).containsAll(tools))
            throw new IllegalArgumentException("exact current modal Back/Wait projection required");
        StringBuilder rules=new StringBuilder();List<String> branches=new ArrayList<String>();branches.add("back");
        rule(rules,"back",prefix("back",frame.observationId)+field("package",jsonValue(frame.packageName))+ending());
        if(tools.contains("wait")){
            branches.add("wait");
            rule(rules,"wait",prefix("wait",frame.observationId)+field("package",jsonValue(frame.packageName))+comma()
                    +field("duration_ms","duration")+ending());
            rule(rules,"duration","[1-9] [0-9]{2} | "+literal("1")+" [0-9]{3} | "+literal("2000"));
        }
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        return new DecisionGrammar(targets,"root ::= ws ("+join(branches," | ")+") ws\n"+rules.toString(),
                branches,Collections.<String,List<String>>emptyMap(),apps,authorization,
                Collections.<String>emptySet(),true,fixedProtocol?Collections.<String,org.trillionnium.hepta.background.FixedIntentTarget>emptyMap():null,
                Collections.<String>emptySet());
    }

    /** Explicit v6: supplied installed targets are separate from launcher-open pairs. */
    public static DecisionGrammar createFixedIntentAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets){
        return createFixedIntentAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,fixedTargets,Collections.<String,String>emptyMap());
    }
    /** A caller may narrow a fixed tool to an immutable task payload; it cannot
     * supply another tool, grant authority or change the installed target. */
    public static DecisionGrammar createFixedIntentAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,
            Map<String,String> exactPayloads){
        return createFixedIntentAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,fixedTargets,exactPayloads,null);
    }
    public static DecisionGrammar createFixedIntentAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,
            Map<String,String> exactPayloads,Set<String> taskTools){
        return createFixedIntentAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,fixedTargets,exactPayloads,taskTools,true);
    }
    public static DecisionGrammar createFixedIntentAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,
            Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible){
        return createFixedIntentAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,fixedTargets,exactPayloads,taskTools,successEligible,null);
    }
    public static DecisionGrammar createFixedIntentAuthorized(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            Map<String,ObservedImeEnter> submitActions,ObservedTargetLabels targets,ObservedAppLabels appLabels,
            TaskAuthorization.Frame authorization,boolean background,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,
            Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible,Set<String> taskDoneStatuses){
        // Reuse the exact v5 validation for the existing node/action domain.
        DecisionGrammar checked=createImeAuthorized(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                submitActions,targets,appLabels,authorization,background,taskTools,successEligible,taskDoneStatuses);
        if(fixedTargets==null||fixedTargets.size()>2)throw new IllegalArgumentException("installed fixed targets required");
        Map<String,org.trillionnium.hepta.background.FixedIntentTarget> permitted=new TreeMap<String,org.trillionnium.hepta.background.FixedIntentTarget>();
        for(Map.Entry<String,org.trillionnium.hepta.background.FixedIntentTarget> entry:fixedTargets.entrySet()){
            org.trillionnium.hepta.background.FixedIntentTarget target=entry.getValue();
            if(target==null||!entry.getKey().equals(target.action)||!org.trillionnium.hepta.background.FixedIntentTools.isTool(target.action))
                throw new IllegalArgumentException("invalid installed fixed target");
            ObservedAppLabels.requireProjectedLabel(ObservedAppLabels.project(target.appLabel));
            TaskAuthorization.require(authorization.allows(target.action),"fixed intent exceeds owner tool authorization");
            permitted.put(target.action,target);
        }
        if(exactPayloads==null||!permitted.keySet().containsAll(exactPayloads.keySet()))
            throw new IllegalArgumentException("exact payload must belong to an already permitted fixed tool");
        for(Map.Entry<String,String> payload:exactPayloads.entrySet())
            org.trillionnium.hepta.background.FixedIntentTools.forAction(payload.getKey()).validatePayload(payload.getValue());
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,checked.submitNodes,true,permitted,exactPayloads,taskTools,successEligible,false,taskDoneStatuses);
    }

    /** New task domain; the caller supplies only currently observed navigation,
     * literal query edits and a real observed Back button. No old native provider
     * or lifecycle receipt is used as input authority. */
    static DecisionGrammar createExplicitRead(String observation,String pkg,Set<String> clicks,Set<String> edits,
            Map<String,ObservedScrollActions> scrolls,ObservedTargetLabels labels,ObservedAppLabels apps,
            TaskAuthorization.Frame owner,Map<String,String> literalValues,boolean hasBack,boolean goalVerified){
        if(owner==null||literalValues==null||!literalValues.keySet().equals(edits))
            throw new IllegalArgumentException("explicit read task OWNER and literal edit domain required");
        Set<String> tools=new TreeSet<String>(java.util.Arrays.asList("click","type","scroll","wait","done"));
        if(hasBack)tools.add("back");
        Set<String> statuses=new TreeSet<String>(java.util.Arrays.asList("partial","failure"));if(goalVerified)statuses.add("success");
        DecisionGrammar common=createInternal(observation,pkg,Collections.<String>emptySet(),clicks,edits,scrolls,
                labels,apps,owner,true,Collections.<String>emptySet(),true,null,Collections.<String,String>emptyMap(),
                tools,goalVerified,false,statuses,literalValues);
        return new DecisionGrammar(common,common.text,ActionDecision.EXPLICIT_READ_ACTION_SCHEMA,common.pageFacts);
    }

    /** General AX actions. Completion is a model report, never a business proof. */
    static DecisionGrammar createGeneralApp(String observation,String pkg,Set<String> clicks,Set<String> edits,
            Map<String,ObservedScrollActions> scrolls,ObservedTargetLabels labels,ObservedAppLabels apps,
            TaskAuthorization.Frame owner,boolean hasBack){
        return createGeneralApp(observation,pkg,clicks,edits,scrolls,labels,apps,owner,hasBack,true);
    }
    /** A current independent goal check may only remove success. Input tools,
     * original OWNER restrictions and honest partial/failure are unchanged. */
    static DecisionGrammar createGeneralApp(String observation,String pkg,Set<String> clicks,Set<String> edits,
            Map<String,ObservedScrollActions> scrolls,ObservedTargetLabels labels,ObservedAppLabels apps,
            TaskAuthorization.Frame owner,boolean hasBack,boolean successEligible){
        if(owner==null)throw new IllegalArgumentException("general App OWNER required");
        Set<String> tools=new TreeSet<String>(java.util.Arrays.asList("click","type","scroll","wait","done"));
        if(hasBack)tools.add("back");
        Set<String> statuses=new TreeSet<String>(java.util.Arrays.asList("success","partial","failure"));
        DecisionGrammar common=createInternal(observation,pkg,Collections.<String>emptySet(),clicks,edits,scrolls,
                labels,apps,owner,true,Collections.<String>emptySet(),true,null,Collections.<String,String>emptyMap(),
                tools,successEligible,false,statuses,null,true);
        DecisionGrammar result=new DecisionGrammar(common,common.text,ActionDecision.GENERAL_APP_ACTION_SCHEMA,common.pageFacts);
        result.liteRtDomain=new LiteRtDecisionSchema.Domain(result,clicks,edits);
        return result;
    }


    /** Only removes tools for a live flight return/readback; all original
     * OWNER, status, label and exact observation checks remain in createInternal. */
    static DecisionGrammar createGeneralFlightReturn(String observation,String pkg,Set<String> clicks,
            ObservedTargetLabels labels,ObservedAppLabels apps,TaskAuthorization.Frame owner,
            boolean readback,boolean successEligible){
        if(!CtripFlightFields.PACKAGE.equals(pkg)||owner==null||clicks==null
                ||(readback?!clicks.isEmpty():clicks.size()!=1))
            throw new IllegalArgumentException("one current flight return or readback domain required");
        Set<String> tools=new TreeSet<String>(Collections.singleton("done"));if(!readback)tools.add("click");
        DecisionGrammar common=createInternal(observation,pkg,Collections.<String>emptySet(),clicks,
                Collections.<String>emptySet(),Collections.<String,ObservedScrollActions>emptyMap(),
                labels,apps,owner,true,Collections.<String>emptySet(),true,null,Collections.<String,String>emptyMap(),
                tools,successEligible,false,new TreeSet<String>(java.util.Arrays.asList("success","partial","failure")),null,true);
        DecisionGrammar result=new DecisionGrammar(common,common.text,ActionDecision.GENERAL_APP_ACTION_SCHEMA,common.pageFacts);
        result.liteRtDomain=new LiteRtDecisionSchema.Domain(result,clicks,Collections.<String>emptySet());return result;
    }

    /** Narrow only a current read-only single-field Offer. The strings are
     * the exact immutable Choice keys; they never authorize an input or success. */
    DecisionGrammar forSingleAxReadSummaries(List<String> canonical){
        if(!ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(schema)||authorization==null||lfm3Tools!=null
                ||!pageFacts.isEmpty()||successAllowed||!singleAxReadPartialSummaries.isEmpty()
                ||!actions.contains("done")||!new TreeSet<String>(java.util.Arrays.asList("wait","done")).containsAll(actions)
                ||!doneStatuses.equals(new TreeSet<String>(java.util.Arrays.asList("partial","failure")))
                ||canonical==null||canonical.isEmpty()||canonical.size()>GeneralAppPageReadResult.MAX_FIELDS)
            throw new IllegalArgumentException("same current single AX reporting Offer required");
        List<String> values=new ArrayList<String>();Set<String> unique=new TreeSet<String>();int bytes=0;
        for(String value:canonical){
            if(value==null||value.isEmpty()||value.codePointCount(0,value.length())>1024||value.indexOf('\0')>=0
                    ||!unique.add(value))throw new IllegalArgumentException("exact bounded unique single AX choices required");
            bytes+=org.json.JSONObject.quote(value).getBytes(StandardCharsets.UTF_8).length+1;
            if(bytes>GeneralAppPageReadResult.MAX_CHOICE_BYTES)throw new IllegalArgumentException("single AX choices exceed original prompt bound");
            values.add(value);
        }
        StringBuilder oldRule=new StringBuilder();
        rule(oldRule,"done",prefix("done",observationId)+field("package",jsonValue(currentPackage))+comma()
                +field("status","status")+comma()+field("summary","summary-string")+ending());
        String old=oldRule.toString();int at=text.indexOf(old);
        if(at<0||at!=text.lastIndexOf(old))throw new IllegalArgumentException("original General done production changed");
        StringBuilder replacement=new StringBuilder();
        rule(replacement,"done",prefix("done",observationId)+field("package",jsonValue(currentPackage))+comma()+"single-ax-terminal"+ending());
        StringBuilder closed=new StringBuilder();
        rule(closed,"single-ax-terminal","single-ax-partial | single-ax-failure");
        rule(closed,"single-ax-partial",field("status",jsonValue("partial"))+comma()+field("summary","single-ax-summary"));
        rule(closed,"single-ax-failure",field("status",jsonValue("failure"))+comma()+field("summary","summary-string"));
        rule(closed,"single-ax-summary",alternatives(values));
        DecisionGrammar result=new DecisionGrammar(this,text.substring(0,at)+replacement+text.substring(at+old.length())+closed);
        result.singleAxReadPartialSummaries=Collections.unmodifiableList(values);
        result.liteRtDomain=new LiteRtDecisionSchema.Domain(result,Collections.<String>emptySet(),Collections.<String>emptySet());
        return result;
    }

    /** Image proposal grammar only. The controller still binds the actual
     * source capture, action policy, new pixels and private broker preparation. */
    DecisionGrammar forGeneralVisual(String imageSha,int width,int height){
        if(!ActionDecision.GENERAL_APP_ACTION_SCHEMA.equals(schema)||authorization==null||lfm3Tools!=null
                ||imageSha==null||!imageSha.matches("[0-9a-f]{64}")||width<1||height<1||width>8192||height>8192
                ||(long)width*height>16777216L||!text.startsWith("root ::="))
            throw new IllegalArgumentException("same General AX grammar and exact original image required");
        String value=text;
        if(authorization.allows("click")){
            StringBuilder extra=new StringBuilder();
            rule(extra,"visual-click",prefix("click",observationId)+field("package",jsonValue(currentPackage))+comma()
                    +field("image_sha256",jsonValue(imageSha))+comma()+field("x","visual-x")+comma()+field("y","visual-y")+ending());
            rule(extra,"visual-x",visualCoordinateRule(width-1));rule(extra,"visual-y",visualCoordinateRule(height-1));
            value="root ::= ws visual-click ws | visual-ax-root\n"+"visual-ax-root ::="+text.substring("root ::=".length())+extra;
        }
        return new DecisionGrammar(this,value,ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA,pageFacts,null,imageSha,width,height);
    }
    void requireVisualDecision(ActionDecision action){
        if(action==null||!action.visualPoint()||!ActionDecision.GENERAL_APP_VISUAL_ACTION_SCHEMA.equals(schema)
                ||!actions.contains("click")||visualImageSha256==null||!visualImageSha256.equals(action.imageSha256)
                ||action.x<0||action.x>=visualWidth||action.y<0||action.y>=visualHeight)
            throw new IllegalArgumentException("GENERAL_VISUAL_DECISION_OUTSIDE_ORIGINAL_IMAGE");
    }
    static String visualCoordinateRule(int maximum){
        if(maximum<0||maximum>8191)throw new IllegalArgumentException("bounded original image coordinate required");
        String hi=Integer.toString(maximum);List<String> choices=new ArrayList<String>();choices.add(literal("0"));
        for(int digits=1;digits<hi.length();digits++)choices.add("[1-9]"+(digits>1?" [0-9]{"+(digits-1)+"}":""));
        if(maximum>0)choices.add(visualFixedWidthRange(hi,true));return join(choices," | ");
    }
    private static String visualFixedWidthRange(String high,boolean leading){
        int first=high.charAt(0)-'0',low=leading?1:0;List<String> choices=new ArrayList<String>();
        if(first>low){String prefix=first-low==1?literal(Integer.toString(low)):"["+low+"-"+(first-1)+"]";
            choices.add(prefix+(high.length()>1?" [0-9]{"+(high.length()-1)+"}":""));}
        choices.add(literal(Integer.toString(first))+(high.length()>1?" ("+visualFixedWidthRange(high.substring(1),false)+")":""));
        return join(choices," | ");
    }

    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,Collections.<String,String>emptyMap());
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,null);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,taskTools,true);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,taskTools,successEligible,false);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible,boolean boundedWait){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,taskTools,successEligible,boundedWait,null);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible,boolean boundedWait,Set<String> taskDoneStatuses){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,
                taskTools,successEligible,boundedWait,taskDoneStatuses,null);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible,boolean boundedWait,Set<String> taskDoneStatuses,
            Map<String,String> literalEditValues){
        return createInternal(observationId,currentPackage,shownApps,clickableNodes,editableNodes,scrollActions,
                targets,appLabels,authorization,background,submitNodes,imeProtocol,fixedTargets,exactPayloads,
                taskTools,successEligible,boundedWait,taskDoneStatuses,literalEditValues,false);
    }
    private static DecisionGrammar createInternal(String observationId,String currentPackage,Set<String> shownApps,
            Set<String> clickableNodes,Set<String> editableNodes,Map<String,ObservedScrollActions> scrollActions,
            ObservedTargetLabels targets,ObservedAppLabels appLabels,TaskAuthorization.Frame authorization,boolean background,Set<String> submitNodes,boolean imeProtocol,
            Map<String,org.trillionnium.hepta.background.FixedIntentTarget> fixedTargets,Map<String,String> exactPayloads,Set<String> taskTools,boolean successEligible,boolean boundedWait,Set<String> taskDoneStatuses,
            Map<String,String> literalEditValues,boolean generalTextContract){
        if(boundedWait){
            if(!background||authorization==null||!authorization.allows("wait")||!imeProtocol||fixedTargets!=null
                    ||successEligible||!Collections.singleton("wait").equals(taskTools))
                throw new IllegalArgumentException("bounded wait cannot grant effects or completion");
            taskTools=Collections.singleton("wait");
        }else taskTools=checkedTaskTools(taskTools);
        if(observationId==null||!observationId.matches("[0-9a-f]{32}"))throw new IllegalArgumentException("invalid observed id");
        checkPackage(currentPackage);
        if(targets==null||!observationId.equals(targets.observationId)||!currentPackage.equals(targets.packageName))
            throw new IllegalArgumentException("observed label projection belongs to a different window");
        if(shownApps==null||shownApps.size()>40)throw new IllegalArgumentException("invalid application projection");
        TreeSet<String> apps=new TreeSet<String>();
        for(String name:shownApps){checkPackage(name);if(!currentPackage.equals(name)&&!"android".equals(name))apps.add(name);}
        if(appLabels!=null&&(!observationId.equals(appLabels.observationId)||!currentPackage.equals(appLabels.currentPackage)
                ||!apps.equals(appLabels.labels.keySet())))throw new IllegalArgumentException("app pairs differ from the current allowed projection");
        TreeSet<String> clicks=checkedNodes(clickableNodes),edits=checkedNodes(editableNodes),submits=checkedNodes(submitNodes);
        Map<String,List<String>> scrolls=checkedScrollActions(scrollActions,targets);
        if(authorization!=null){
            TaskAuthorization.require(apps.equals(authorization.openPackages(apps)),"打开目标投影超出用户授权");
            if(!authorization.allows("click"))clicks.clear();
            if(!authorization.allows("type"))edits.clear();
            if(!authorization.allows("submit"))submits.clear();
            if(!authorization.allows("scroll"))scrolls.clear();
        }
        if((!permitted(taskTools,"open")&&!apps.isEmpty())||(!permitted(taskTools,"click")&&!clicks.isEmpty())
                ||(!permitted(taskTools,"type")&&!edits.isEmpty())||(!permitted(taskTools,"submit")&&!submits.isEmpty())
                ||(!permitted(taskTools,"scroll")&&!scrolls.isEmpty())
                ||(fixedTargets!=null&&taskTools!=null&&!taskTools.containsAll(fixedTargets.keySet())))
            throw new IllegalArgumentException("task tool filter differs from the supplied capability domain");
        StringBuilder rules=new StringBuilder();List<String> branches=new ArrayList<String>();
        if(permitted(taskTools,"find_app")&&(authorization==null||authorization.allows("find_app"))){
            branches.add("find_app");
            String queryRule=authorization!=null&&authorization.authorization.requireFindAppBeforeOpen?jsonValue(authorization.authorization.findQuery):"query-string";
            rule(rules,"find-app",prefix("find_app",observationId)+field("package",jsonValue(currentPackage))+comma()+field("query",queryRule)+comma()+field("offset","app-offset")+ending());
        }
        if(!apps.isEmpty()){
            branches.add("open");
            if(appLabels==null){
                rule(rules,"open",prefix("open",observationId)+field("package","open-package")+ending());
                rule(rules,"open-package",alternatives(apps));
            }else{
                rule(rules,"open",prefix("open",observationId)+"open-target"+ending());
                rule(rules,"open-target",appPairs(appLabels));
            }
        }
        if(fixedTargets!=null)for(org.trillionnium.hepta.background.FixedIntentTarget target:fixedTargets.values()){
            branches.add(target.action);
            rule(rules,target.action.replace('.','-'),prefix(target.action,observationId)
                    +field("app_label",jsonValue(ObservedAppLabels.project(target.appLabel)))+comma()
                    +field("package",jsonValue(target.packageName))+comma()
                    +field("notes.create".equals(target.action)?"text":"query",exactPayloads.containsKey(target.action)
                            ?jsonValue(exactPayloads.get(target.action)):"fixed-payload-string")+ending());
        }
        if(!clicks.isEmpty()){
            branches.add("click");rule(rules,"click",prefix("click",observationId)+field("package",jsonValue(currentPackage))+comma()+"click-target"+ending());
            rule(rules,"click-target",targetPairs(clicks,targets));
        }
        if(!edits.isEmpty()){
            if(literalEditValues==null){
                branches.add("type");rule(rules,"type",prefix("type",observationId)+field("package",jsonValue(currentPackage))+comma()+"type-target"+comma()+field("text","text-string")+ending());
                rule(rules,"type-target",targetPairs(edits,targets));
            }else{
                branches.add("type");rule(rules,"type",prefix("type",observationId)+field("package",jsonValue(currentPackage))+comma()+"type-target"+ending());
                rule(rules,"type-target",literalEditPairs(edits,targets,literalEditValues));
            }
        }
        if(!submits.isEmpty()){
            if(!imeProtocol)throw new IllegalArgumentException("legacy protocol cannot submit");
            branches.add("submit");rule(rules,"submit",prefix("submit",observationId)+field("package",jsonValue(currentPackage))+comma()+"submit-target"+ending());
            rule(rules,"submit-target",targetPairs(submits,targets));
        }
        if(!scrolls.isEmpty()){
            branches.add("scroll");rule(rules,"scroll",prefix("scroll",observationId)+field("package",jsonValue(currentPackage))+comma()+"scroll-target"+ending());
            rule(rules,"scroll-target",scrollPairs(scrolls,targets));
        }
        for(String name:new String[]{"back","home"}){
            if(!permitted(taskTools,name))continue;
            if(background&&"home".equals(name))continue;
            if(authorization!=null&&!authorization.allows(name))continue;
            branches.add(name);rule(rules,name,prefix(name,observationId)+field("package",jsonValue(currentPackage))+ending());
        }
        if(permitted(taskTools,"wait")&&(authorization==null||authorization.allows("wait"))){branches.add("wait");rule(rules,"wait",prefix("wait",observationId)+field("package",jsonValue(currentPackage))+comma()+field("duration_ms","duration")+ending());}
        if(permitted(taskTools,"done")){branches.add("done");rule(rules,"done",prefix("done",observationId)+field("package",jsonValue(currentPackage))+comma()+field("status","status")+comma()+field("summary","summary-string")+ending());}
        // A brief state assessment precedes action selection in the generated JSON.
        Set<String> doneStatuses=completionStatuses(authorization,successEligible,boundedWait?Collections.<String>emptySet():taskDoneStatuses);
        if(permitted(taskTools,"done")){
            if(doneStatuses.isEmpty())throw new IllegalArgumentException("terminal branch requires an allowed completion status");
            rule(rules,"status",alternatives(doneStatuses));
        }
        rule(rules,"duration","[1-9] [0-9]{2} | "+literal("1")+" [0-9]{3} | "+literal("2000"));
        rule(rules,"app-offset",literal("0")+" | [1-9] [0-9]{0,2} | [1-3] [0-9]{3} | "+literal("40")+" [0-8] [0-9] | "+literal("409")+" [0-5]");
        rule(rules,"query-string",literal("\"")+" json-char{0,64} "+literal("\""));
        rule(rules,"reason-string",literal("\"")+" json-char{1,96} "+literal("\""));
        // At most 1024 Unicode scalar values imply at most 4096 decoded UTF-8 bytes.
        int textScalars=generalTextContract?GeneralAppTextContract.TYPE_MAX_SCALARS:1024;
        rule(rules,"text-string",literal("\"")+" json-char{0,"+textScalars+"} "+literal("\""));
        if(fixedTargets!=null)rule(rules,"fixed-payload-string",literal("\"")+" json-char{1,1024} "+literal("\""));
        rule(rules,"summary-string",literal("\"")+" json-char{1,1024} "+literal("\""));
        rules.append("json-char ::= [^\"\\\\\\x00-\\x1F] | "+literal("\\")+" [\"\\\\/bfnrt]\n");
        rule(rules,"ws","[ \\t\\n\\r]{0,8}");
        List<String> ruleNames=new ArrayList<String>();for(String branch:branches)ruleNames.add(branch.replace('_','-').replace('.','-'));
        return new DecisionGrammar(targets,"root ::= ws ("+join(ruleNames," | ")+") ws\n"+rules.toString(),branches,scrolls,appLabels,authorization,submits,imeProtocol,fixedTargets,doneStatuses);
    }

    /** Recheck the same immutable grammar predicate after native parsing and
     * immediately before controller dispatch. Service done has no phone effect;
     * accepting a report still requires the existing independent final gate. */
    public void requireCompletionStatus(ActionDecision action)throws ActionDecision.InvalidActionException{
        if("done".equals(action.action)&&!doneStatuses.contains(action.status))
            throw new ActionDecision.InvalidActionException("当前观察允许的 done 状态为 "+doneStatuses);
        if(!singleAxReadPartialSummaries.isEmpty()&&"done".equals(action.action)&&"partial".equals(action.status)
                &&!singleAxReadPartialSummaries.contains(action.summary))
            throw new ActionDecision.InvalidActionException("GENERAL_SINGLE_READ_PARTIAL_OUTSIDE_ORIGINAL_CHOICES");
        if(ActionDecision.OBSERVED_FACT_ACTION_SCHEMA.equals(schema)){
            if(!schema.equals(action.actionSchema)||!("done".equals(action.action)||"wait".equals(action.action)))
                throw new ActionDecision.InvalidActionException("Page-fact domain cannot grant other actions");
            if(action.observedField!=null){
                Map<String,String> row=pageFacts.get(action.nodeId+":"+action.observedField);
                if(row==null||!row.get("node_label").equals(action.nodeLabel)||!row.get("observed_value").equals(action.observedValue)
                        ||!"partial".equals(action.status)||!ActionDecision.OBSERVED_FACT_SUMMARY.equals(action.summary))
                    throw new ActionDecision.InvalidActionException("Observed result is not the exact supplied node/field/value tuple");
            }
        }else if(action.observedField!=null)throw new ActionDecision.InvalidActionException("Page-fact result schema was not supplied");
    }

    /** Domain restrictions intersect, rather than replace, OWNER and completion evidence. */
    static Set<String> completionStatuses(TaskAuthorization.Frame authorization,boolean successEligible,Set<String> domainStatuses){
        Set<String> statuses=new TreeSet<String>(java.util.Arrays.asList("failure","partial","success"));
        if(domainStatuses!=null){
            if(!statuses.containsAll(domainStatuses))throw new IllegalArgumentException("unknown completion status restriction");
            statuses.retainAll(domainStatuses);
        }
        if(!successEligible||authorization!=null&&!authorization.successAllowed())statuses.remove("success");
        return Collections.unmodifiableSet(statuses);
    }

    public boolean allowsSubmit(String nodeId){return submitNodes.contains(nodeId);}

    /** A direction cannot migrate to another node that has a different action list. */
    public boolean allowsScroll(String nodeId,String direction){
        List<String> allowed=scrollDirections.get(nodeId);return allowed!=null&&allowed.contains(direction);
    }
    private static boolean permitted(Set<String> taskTools,String action){return taskTools==null||taskTools.contains(action);}
    private static Set<String> checkedTaskTools(Set<String> values){
        if(values==null)return null;
        Set<String> known=new TreeSet<String>(java.util.Arrays.asList("find_app","open","notes.create","web.search",
                "click","type","submit","scroll","back","home","wait","done"));
        if(!values.contains("done")||!known.containsAll(values))
            throw new IllegalArgumentException("task tool filter must retain terminal reporting and known tools only");
        return Collections.unmodifiableSet(new TreeSet<String>(values));
    }
    private static Map<String,List<String>> checkedScrollActions(Map<String,ObservedScrollActions> values,ObservedTargetLabels targets){
        if(values==null||values.size()>200)throw new IllegalArgumentException("invalid scroll action projection");
        checkedNodes(values.keySet());Map<String,List<String>> result=new TreeMap<String,List<String>>();
        for(Map.Entry<String,ObservedScrollActions> pair:values.entrySet()){
            if(!targets.labels.containsKey(pair.getKey())||pair.getValue()==null)
                throw new IllegalArgumentException("scroll capability is not bound to a supplied node");
            if(pair.getValue().hasAny())result.put(pair.getKey(),pair.getValue().directions);
        }
        return result;
    }
    private static String scrollPairs(Map<String,List<String>> values,ObservedTargetLabels targets){
        List<String> pairs=new ArrayList<String>();
        for(Map.Entry<String,List<String>> pair:values.entrySet()){
            String id=pair.getKey();
            pairs.add("("+field("node_label",jsonValue(targets.labels.get(id)))+comma()+field("node_id",jsonValue(id))
                    +comma()+field("direction","("+alternatives(pair.getValue())+")")+")");
        }
        return join(pairs," | ");
    }

    private static void checkPackage(String value){
        if(value==null||value.length()>255||(!"android".equals(value)&&!value.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+")))
            throw new IllegalArgumentException("invalid observed package");
    }
    private static TreeSet<String> checkedNodes(Set<String> values){
        if(values==null||values.size()>200)throw new IllegalArgumentException("invalid node projection");
        TreeSet<String> result=new TreeSet<String>();
        for(String value:values){if(value==null||!value.matches("n[0-9]{1,5}"))throw new IllegalArgumentException("invalid observed node id");result.add(value);}
        return result;
    }
    private static String prefix(String action,String observation){return literal("{")+" ws "+field("reason","reason-string")+comma()+field("action",jsonValue(action))+comma()+field("observation_id",jsonValue(observation))+comma();}
    private static String field(String key,String valueRule){return jsonValue(key)+" ws "+literal(":")+" ws "+valueRule;}
    private static String comma(){return " ws "+literal(",")+" ws ";}
    private static String ending(){return " ws "+literal("}");}
    private static void rule(StringBuilder target,String name,String body){target.append(name).append(" ::= ").append(body).append('\n');}
    private static String alternatives(Iterable<String> values){List<String> parts=new ArrayList<String>();for(String value:values)parts.add(jsonValue(value));return join(parts," | ");}
    private static String targetPairs(Iterable<String> ids,ObservedTargetLabels targets){
        List<String> pairs=new ArrayList<String>();
        for(String id:ids){
            if(!targets.labels.containsKey(id))throw new IllegalArgumentException("action node was absent from the supplied label projection");
            pairs.add("("+field("node_label",jsonValue(targets.labels.get(id)))+comma()+field("node_id",jsonValue(id))+")");
        }
        return join(pairs," | ");
    }
    private static String literalEditPairs(Iterable<String> ids,ObservedTargetLabels targets,Map<String,String> values){
        List<String> pairs=new ArrayList<String>();
        for(String id:ids){
            String value=values.get(id);
            if(!targets.labels.containsKey(id)||value==null||value.indexOf('\0')>=0
                    ||value.codePointCount(0,value.length())>1024||value.getBytes(StandardCharsets.UTF_8).length>4096)
                throw new IllegalArgumentException("bounded exact native edit tuple required");
            for(int i=0;i<value.length();i++){
                char c=value.charAt(i);
                if(Character.isHighSurrogate(c)){
                    if(i+1>=value.length()||!Character.isLowSurrogate(value.charAt(++i)))
                        throw new IllegalArgumentException("native edit value has an unpaired surrogate");
                }else if(Character.isLowSurrogate(c))throw new IllegalArgumentException("native edit value has an unpaired surrogate");
            }
            pairs.add("("+field("node_label",jsonValue(targets.labels.get(id)))+comma()+field("node_id",jsonValue(id))
                    +comma()+field("text",jsonValue(value))+")");
        }
        return join(pairs," | ");
    }
    private static String appPairs(ObservedAppLabels apps){
        List<String> pairs=new ArrayList<String>();
        for(Map.Entry<String,String> pair:apps.labels.entrySet())
            pairs.add("("+field("app_label",jsonValue(pair.getValue()))+comma()+field("package",jsonValue(pair.getKey()))+")");
        return join(pairs," | ");
    }
    private static String join(Iterable<String> values,String separator){StringBuilder out=new StringBuilder();for(String value:values){if(out.length()>0)out.append(separator);out.append(value);}return out.toString();}
    private static String jsonValue(String value){return literal(jsonText(value));}
    static String jsonText(String value){
        StringBuilder out=new StringBuilder("\"");
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            switch(c){
                case '\"':out.append("\\\"");break;case '\\':out.append("\\\\");break;
                case '\b':out.append("\\b");break;case '\f':out.append("\\f");break;
                case '\n':out.append("\\n");break;case '\r':out.append("\\r");break;case '\t':out.append("\\t");break;
                default:if(c<32||c=='\u2028'||c=='\u2029')out.append(String.format(Locale.ROOT,"\\u%04x",(int)c));else out.append(c);
            }
        }
        return out.append('\"').toString();
    }
    private static String literal(String text){return "\""+text.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
}
