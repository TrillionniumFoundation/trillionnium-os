package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Bounded non-authoritative values only: no Android object, I/O, sampling or effect. */
final class ObservationDiagnostics {
    static final int MAX_RECORDS=96,MAX_TRANSITIONS=16,MAX_FRAMES=6,MAX_NODE_DIFFS=8,MAX_NODES=512,MAX_JSON_BYTES=16384;
    // Same existing full native-census limits; these do not expand observation collection.
    static final int MAX_CENSUS_NODES=1536,MAX_CENSUS_TEXT=32768;
    static final int MAX_COMPACT_NODE_DIFFS=64;
    // Separate failure-only private artifact. Never shares the 16 KiB summary channel.
    static final int MAX_PRIVATE_JSON_BYTES=2097152,MAX_PRIVATE_CONTEXT_BYTES=65536;
    private static final long MAX_PRIVATE_PAIR_VALUES=MAX_PRIVATE_JSON_BYTES-16384L;
    enum Event {
        XIAOMI_HOME_SAVED_GRAPH_RETRY_STARTED, XIAOMI_HOME_SAVED_GRAPH_RETRY_COMPLETE,
        XIAOMI_HOME_SCREENSHOT_GRAPH_RETRY_STARTED, XIAOMI_HOME_SCREENSHOT_GRAPH_RETRY_COMPLETE,
        AX_CAPTURE_START,AX_GRAPH_MISSING,AX_GRAPH_STALE,AX_GRAPH_CHANGED,AX_PAIR_REJECTED,
        AX_PUBLICATION_RECHECK_STARTED,AX_PUBLICATION_RECHECK_PASSED,AX_PUBLICATION_RECHECK_REJECTED,
        SAMPLE_START, SAMPLE_NATIVE_BEGIN_BOUNDS_RETRY,SAMPLE_NO_ROOT,SAMPLE_STALE_ROOT,SAMPLE_ERROR,SAMPLE_EVENT_RESET,SAMPLE_EVENT_RECHECKED,
        SAMPLE_KEY_CHANGED,SAMPLE_MISSING,SAMPLE_READY,SAMPLE_WAIT,SAMPLE_EXPIRED,SAMPLE_CANCELLED,
        SCREENSHOT_INTERVAL_WAIT,CAPTURE_START,CAPTURE_CALLBACK_OK,CAPTURE_CALLBACK_FAIL,
        SCREENSHOT_GRAPH_MISSING,SCREENSHOT_GRAPH_STALE,SCREENSHOT_GRAPH_CHANGED,SCREENSHOT_GRAPH_SEED_CANDIDATE,
        SAVED_GRAPH_MISSING,SAVED_GRAPH_STALE,SAVED_GRAPH_CHANGED,
        CAPTURE_BOUNDARY_BEFORE_PNG,CAPTURE_BOUNDARY_BEFORE_SAVED_GRAPH,CAPTURE_EVENT_RESET,CAPTURE_EVENT_RECHECKED,
        CAPTURE_RETRY,INTERVAL_RETRY,POST_EFFECT_WINDOW_RECHECK_STARTED,POST_EFFECT_WINDOW_RECHECK_PASSED,
        POST_EFFECT_WINDOW_RECHECK_REJECTED,PUBLISHED,EVENT_TARGET,EVENT_UNKNOWN,EVENT_TARGET_CONTENT,EVENT_TARGET_BOUNDARY,REQUEST_ERROR,WORKER_ABANDONED,
        SAVED_GRAPH_SEALED_CONTENT_CHANGED,SAVED_GRAPH_UNSEALED_CHANGED,SAMPLE_NATIVE_FINISH_BOUNDS_RETRY
    }
    private static final String[] PHASES={"queued","sample_graph","sample_gap","screenshot_callback",
        "screenshot_copy","screenshot_graph","png_encode","png_fsync","png_hash","saved_graph","publish","retry_gap","publication_window_recheck","ax_seal_graph","ax_receipt_persist","ax_publication_window","ax_publication_graph_recheck"};
    final String taskId,requestId,ownerSha,packageName,generation;
    final int displayId,sequence;
    final long started,deadline;
    private final long[] counts=new long[Event.values().length];
    private final long[][] phases=new long[PHASES.length][3];
    private final List<Map<String,Object>> transitions=new ArrayList<Map<String,Object>>();
    private final List<Map<String,Object>> frames=new ArrayList<Map<String,Object>>();
    private int phase;
    private long phaseAt,lastClock,transitionTotal,frameTotal;
    private boolean ended,clockRegressed,workerActive;
    private String previousSampleKey,publishedObservationId,terminal;
    private Map<String,Object> lastSavedGraphChange,lastSeedDecision,lastSampleGraphChange;private long seedAdmissions;
    private Map<String,Object> lastInFlightSample;private long inFlightSampleAdmissions;
    private final List<Map<String,Object>> xiaomiHomeSdkEvents=new ArrayList<Map<String,Object>>();
    private final Map<String,Long> xiaomiHomeSdkTypes=new TreeMap<String,Long>();
    private long xiaomiHomeSdkTotal,xiaomiHomeForwardBindings;
    private Map<String,Object> lastXiaomiHomeForward;
    synchronized void xiaomiHomeSdkEvent(int type,int display,int window,boolean sdkContent,int kind,
            boolean unknown,boolean baselinePresent,boolean forwardUsed,long at){
        if(ended||!"com.xiaomi.shop".equals(packageName))return;
        String key=Integer.toString(type);
        if(!xiaomiHomeSdkTypes.containsKey(key)&&xiaomiHomeSdkTypes.size()>=16)key="other_types";
        Long count=xiaomiHomeSdkTypes.get(key);xiaomiHomeSdkTypes.put(key,plus(count==null?0:count.longValue(),1));
        xiaomiHomeSdkTotal=plus(xiaomiHomeSdkTotal,1);
        Map<String,Object> row=map();row.put("at_elapsed_ms",at);row.put("sdk_type",type);row.put("display_id",display);
        row.put("window_id",window);row.put("sdk_content_type",sdkContent);row.put("committed_kind",kind);
        row.put("unknown",unknown);row.put("forward_present",baselinePresent);row.put("forward_used",forwardUsed);
        if(xiaomiHomeSdkEvents.size()==16)xiaomiHomeSdkEvents.remove(0);
        xiaomiHomeSdkEvents.add(Collections.unmodifiableMap(row));
    }
    synchronized void xiaomiHomeForwardBound(Map<String,Object> detail){
        if(ended||!"com.xiaomi.shop".equals(packageName)||detail==null||detail.size()>16
                ||!requestId.equals(detail.get("request_id"))||privateBudget(detail)>4096)return;
        lastXiaomiHomeForward=ObservationCaptureEvidence.freezeMap(detail);
        xiaomiHomeForwardBindings=plus(xiaomiHomeForwardBindings,1);
    }
    private Map<String,Object> xiaomiHomeForwardDiagnostic(boolean full){
        if(xiaomiHomeSdkTotal==0&&lastXiaomiHomeForward==null)return null;
        Map<String,Object> out=map();out.put("schema","hepta.xiaomi-home-forward-events.v1");
        out.put("sdk_event_count",xiaomiHomeSdkTotal);out.put("sdk_type_counts",new TreeMap<String,Long>(xiaomiHomeSdkTypes));
        out.put("event_limit",full?16:4);out.put("events_truncated",xiaomiHomeSdkTotal>(full?16:4));
        int first=Math.max(0,xiaomiHomeSdkEvents.size()-(full?16:4));
        out.put("last_events",copyRows(xiaomiHomeSdkEvents.subList(first,xiaomiHomeSdkEvents.size())));
        out.put("baseline_binding_count",xiaomiHomeForwardBindings);out.put("last_baseline",lastXiaomiHomeForward);
        out.put("diagnostic_updates_frozen_at_terminal",ended);out.put("grants_action_authority",false);
        out.put("grants_publication",false);out.put("changes_deadline",false);return out;
    }
    private GraphStamp previousSampleStamp;
    private Map<String,Object> lastFullGraphChange;private long fullGraphChanges;
    // At most one pair of already completed immutable values; no Android objects.
    private CensusStamp privateBefore,privateAfter;
    private Map<String,Object> privateBeforeSummary,privateAfterSummary;
    private String privatePairStage,privatePairStatus="no_complete_difference_pair";
    private long privatePairAt=-1,privatePairOrdinal;
    private Map<String,Object> lastAxPublicationRejection,privatePairPublication;
    private long axPublicationRejections;
    // Failure-only fallback from complete sampling reads. Never a publication pair.
    private CensusStamp sampleBefore,sampleAfter;
    private Map<String,Object> sampleBeforeFacts,sampleAfterFacts,privatePairSampling;
    private Map<String,Object> sampleBeforeSummary,sampleAfterSummary;
    private String samplePairStatus="no_complete_sample_pair";
    private long completeSampleCount;
    private final List<Map<String,Object>> graphStaleReads=new ArrayList<Map<String,Object>>();
    private long graphStaleReadCount;
    private Map<String,Object> lastXiaomiHomeScreenshotRejection,privatePairXiaomiHomeRejection;
    private long xiaomiHomeScreenshotRejections;
    // Exact copied wrapper values from the selected rejected pair only. The full
    // node values remain in that same pair; original order is recorded separately.
    private Map<String,Object> privatePairXiaomiHomeInputs;
    private Map<String,Object> lastNativeCensusRefusal;private long nativeCensusRefusals;


    /* XIAOMI_HOME_DIAGNOSTIC_BEGIN */
    /** One actual comparator pair and a metadata-only last attempt. Existing
     * immutable Snapshot values only; never a Graph, Android node or capability. */
    static final int MAX_HOME_SAMPLE_JSON_BYTES=1048576;
    static final class HomeSampleDiagnostic {
        final String request;final long ordinal;
        NativeActionSnapshotCheck.Snapshot before,after;
        Map<String,Object> read=map(),accept=map(),comparison;
        boolean comparisonEntered;
        HomeSampleDiagnostic(String request,long ordinal,NativeActionSnapshotCheck.Snapshot before){
            this.request=request;this.ordinal=ordinal;this.before=before;
            read.put("sample_ordinal",ordinal);read.put("stage","entry");
            read.put("comparison_entered",false);read.put("comparison_returned",false);
            read.put("before_snapshot_sha256",before==null?null:before.sha);
            read.put("before_nodes",before==null?0:before.nodes.size());
        }
    }
    private HomeSampleDiagnostic lastHomeSampleAttempt,lastHomeSampleComparison;
    private long homeSampleAttempts,homeSampleComparisons;
    synchronized HomeSampleDiagnostic beginHomeSampleDiagnostic(long ordinal,NativeActionSnapshotCheck.Snapshot before){
        if(ended||!"com.xiaomi.shop".equals(packageName))return null;
        return new HomeSampleDiagnostic(requestId,ordinal,before);
    }
    @SuppressWarnings("unchecked")
    synchronized void homeSampleReadDiagnostic(HomeSampleDiagnostic value){
        if(ended||value==null||!requestId.equals(value.request)||!"com.xiaomi.shop".equals(packageName))return;
        try{
            value.read=(Map<String,Object>)privateCopy(value.read,0,new long[]{0});
            homeSampleAttempts=plus(homeSampleAttempts,1);
            if(value.comparisonEntered&&value.before!=null&&value.after!=null){
                lastHomeSampleComparison=value;homeSampleComparisons=plus(homeSampleComparisons,1);
            }else{value.before=null;value.after=null;value.comparison=null;}
            lastHomeSampleAttempt=value;
        }catch(RuntimeException unavailable){/* Optional values never affect the read. */}
    }
    synchronized void homeSampleAcceptEnteredDiagnostic(HomeSampleDiagnostic value){
        if(ended||!knownHomeSample(value))return;
        Map<String,Object> facts=map();facts.put("accept_sample_entered",true);
        facts.put("gate_reached",false);value.accept=Collections.unmodifiableMap(facts);
    }
    @SuppressWarnings("unchecked")
    synchronized void homeSampleGateDiagnostic(HomeSampleDiagnostic value,Map<String,Object> facts){
        if(ended||!knownHomeSample(value))return;
        try{value.accept=(Map<String,Object>)privateCopy(facts,0,new long[]{0});}
        catch(RuntimeException unavailable){/* Keep the earlier metadata only. */}
    }
    private boolean knownHomeSample(HomeSampleDiagnostic value){
        return value!=null&&requestId.equals(value.request)
                &&(value==lastHomeSampleAttempt||value==lastHomeSampleComparison);
    }
    private static Map<String,Object> homeSampleMetadata(HomeSampleDiagnostic value){
        if(value==null)return null;Map<String,Object> out=map();
        out.put("read",value.read);out.put("accept",value.accept);return out;
    }
    private boolean homeSnapshotBelongs(NativeActionSnapshotCheck.Snapshot value){
        return value!=null&&taskId.equals(value.env.get("task_id"))&&ownerSha.equals(value.env.get("owner_sha256"))
                &&packageName.equals(value.env.get("package"))&&generation.equals(value.env.get("background_generation"))
                &&displayId==((Number)value.env.get("display_id")).longValue();
    }
    private static Map<String,Object> homeSnapshotEvidence(NativeActionSnapshotCheck.Snapshot value){
        Map<String,Object> out=map();out.put("schema","hepta.native-comparator-snapshot.v1");
        out.put("snapshot_sha256",value.sha);out.put("envelope",value.env);
        List<Map<String,Object>> nodes=new ArrayList<Map<String,Object>>();
        for(NativeActionSnapshotCheck.Node node:value.nodes.values())nodes.add(node.v);
        out.put("nodes",nodes);out.put("node_order","existing_snapshot_path_order");
        out.put("node_count",nodes.size());return out;
    }
    /** Materialized only by the existing terminal private-census channel. */
    private Map<String,Object> homeSamplePrivateDiagnostic(){
        if(lastHomeSampleAttempt==null&&lastHomeSampleComparison==null)return null;
        Map<String,Object> out=map();out.put("schema","hepta.xiaomi-home-sample-diagnostic.v1");
        out.put("pair_limit_per_request",1);out.put("byte_limit",MAX_HOME_SAMPLE_JSON_BYTES);
        out.put("sample_attempt_count",homeSampleAttempts);out.put("actual_comparison_count",homeSampleComparisons);
        out.put("last_attempt",homeSampleMetadata(lastHomeSampleAttempt));
        out.put("last_comparison",homeSampleMetadata(lastHomeSampleComparison));
        out.put("last_attempt_is_last_comparison",lastHomeSampleAttempt==lastHomeSampleComparison);
        out.put("request_terminal_observed",ended);out.put("diagnostic_updates_frozen_at_terminal",ended);
        out.put("raw_pair_count",0);out.put("complete_pair_recorded",false);
        out.put("status",!ended?"request_not_terminal":!"failed".equals(terminal)?"request_published":"no_actual_complete_comparison");
        HomeSampleDiagnostic pair=lastHomeSampleComparison;
        if(ended&&"failed".equals(terminal)&&pair!=null&&pair.before!=null&&pair.after!=null){
            if(!homeSnapshotBelongs(pair.before)||!homeSnapshotBelongs(pair.after))
                out.put("status","comparison_snapshot_identity_mismatch");
            else{
                out.put("before",homeSnapshotEvidence(pair.before));out.put("after",homeSnapshotEvidence(pair.after));
                if(pair.comparison!=null)out.put("actual_comparison_result",pair.comparison);
                out.put("raw_pair_count",1);out.put("complete_pair_recorded",true);
                out.put("status","actual_complete_comparison_inputs");
            }
        }
        out.put("source","already_constructed_native_HOME_comparator_snapshots");
        out.put("no_comparison_reexecuted",true);out.put("additional_node_samples",0);out.put("additional_screenshots",0);
        out.put("same_instant_pixels_and_ax_claimed",false);out.put("observation_published",false);
        out.put("sent_to_model",false);out.put("grants_action_authority",false);out.put("grants_publication",false);
        out.put("business_verified",false);out.put("changes_deadline",false);return out;
    }
    @SuppressWarnings("unchecked")
    static void omitHomeSampleDiagnosticRaw(Map<String,Object> root,String reason){
        Object raw=root.get("xiaomi_home_sample_diagnostic");if(!(raw instanceof Map))return;
        Map<String,Object> value=new LinkedHashMap<String,Object>((Map<String,Object>)raw);
        value.remove("before");value.remove("after");value.remove("actual_comparison_result");
        value.put("raw_pair_count",0);value.put("complete_pair_recorded",false);value.put("status",reason);
        root.put("xiaomi_home_sample_diagnostic",value);
        root.put("all_diagnostic_raw_pair_count",Boolean.TRUE.equals(root.get("complete_pair_recorded"))?1:0);
    }
    static void omitHomeSampleDiagnosticForCombinedBudget(Map<String,Object> root){
        Map<String,Object> value=map();value.put("schema","hepta.xiaomi-home-sample-diagnostic.v1");
        value.put("status","metadata_omitted_for_combined_serialization_budget");
        value.put("pair_limit_per_request",1);value.put("raw_pair_count",0);value.put("complete_pair_recorded",false);
        value.put("grants_action_authority",false);value.put("grants_publication",false);value.put("changes_deadline",false);
        root.put("xiaomi_home_sample_diagnostic",value);
        root.put("all_diagnostic_raw_pair_count",Boolean.TRUE.equals(root.get("complete_pair_recorded"))?1:0);
    }
    /* XIAOMI_HOME_DIAGNOSTIC_END */

    ObservationDiagnostics(String task,String request,String owner,String pkg,String generation,int display,int sequence,long started,long deadline){
        if(!id(task)||!id(request)||!sha(owner)||pkg==null||pkg.length()>128||!pkg.matches("[A-Za-z0-9_.]+")
                ||generation==null||!generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                ||display<0||sequence<1||sequence>MAX_RECORDS||started<0||deadline<started)throw new IllegalArgumentException("diagnostic identity unavailable");
        taskId=task;requestId=request;ownerSha=owner;packageName=pkg;this.generation=generation;
        displayId=display;this.sequence=sequence;this.started=started;this.deadline=deadline;phaseAt=started;lastClock=started;phases[0][0]=1;
    }
    static boolean id(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    static boolean sha(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static long plus(long a,long b){return b<0||Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private long clock(long now){if(now<lastClock){clockRegressed=true;return lastClock;}lastClock=now;return now;}
    private void closePhase(long now){long elapsed=Math.max(0,now-phaseAt);phases[phase][1]=plus(phases[phase][1],elapsed);
        phases[phase][2]=Math.max(phases[phase][2],elapsed);phaseAt=now;}
    synchronized void phase(String name,long now){
        if(ended)return;int next=-1;for(int i=0;i<PHASES.length;i++)if(PHASES[i].equals(name)){next=i;break;}
        if(next<0)return;now=clock(now);closePhase(now);phase=next;phases[phase][0]=plus(phases[phase][0],1);
        Map<String,Object> row=map();row.put("phase",name);row.put("elapsed_ms",now-started);
        append(transitions,row,MAX_TRANSITIONS);transitionTotal=plus(transitionTotal,1);
    }
    synchronized void note(Event event){if(!ended&&event!=null)counts[event.ordinal()]=plus(counts[event.ordinal()],1);}
    synchronized void worker(boolean active){if(!ended)workerActive=active;}
    synchronized void reset(){if(!ended){previousSampleKey=null;previousSampleStamp=null;}}
    synchronized void graph(String stage,String key,String appTree,String state,String window,boolean truncated,long now){
        if(ended||!("sample_graph".equals(stage)||"screenshot_graph".equals(stage)||"saved_graph".equals(stage)||"ax_seal_graph".equals(stage)||"ax_publication_graph_recheck".equals(stage))
                ||!sha(key)||!sha(appTree)||!sha(state)||!sha(window))return;
        now=clock(now);
        if("sample_graph".equals(stage)){
            if(previousSampleKey!=null&&!previousSampleKey.equals(key))note(Event.SAMPLE_KEY_CHANGED);
            previousSampleKey=key;
        }
        Map<String,Object> row=map();row.put("stage",stage);row.put("elapsed_ms",now-started);
        row.put("frame_key_sha256",key);row.put("app_tree_sha256",appTree);
        row.put("observation_state_sha256",state);row.put("window_metadata_sha256",window);row.put("truncated",truncated);
        append(frames,row,MAX_FRAMES);frameTotal=plus(frameTotal,1);
    }
    /** Copied retained-node hashes only; this does not claim a full census. */
    synchronized void sampleGraphChange(GraphStamp after,long now){
        if(ended)return;
        Map<String,Object> delta=difference(previousSampleStamp,after,null);
        if(delta!=null&&(!Boolean.TRUE.equals(delta.get("app_tree_equal"))
                ||!Boolean.TRUE.equals(delta.get("observation_state_equal"))
                ||!Boolean.TRUE.equals(delta.get("window_metadata_equal")))){
            delta.put("stage","sample_graph");delta.put("elapsed_ms",clock(now)-started);
            delta.put("sampling_or_action_changed",false);
            lastSampleGraphChange=Collections.unmodifiableMap(delta);
        }
        previousSampleStamp=after;
    }
    /** Actual completed Ctrip samples, copied before their Graph is released.
     * Gaps and events remain recorded facts; this does not classify stability. */
    synchronized void sampleCensus(CensusStamp after,Map<String,Object> readStart,Map<String,Object> readEnd,
                                   long endpoint,long recordedAt){
        if(ended||!("ctrip.android.view".equals(packageName)||"com.xiaomi.shop".equals(packageName))||after==null)return;
        try{
            require(recordedAt>=endpoint&&endpoint>=started&&endpoint<deadline
                    &&after.belongs(this)&&after.identity.keySet().containsAll(CENSUS_PROFILE)
                    &&after.privateContextReady(this,endpoint));
            long ordinal=counts[Event.SAMPLE_START.ordinal()];require(ordinal>0);
            Map<String,Object> begin=diagnosticWatermark(readStart),end=diagnosticWatermark(readEnd);
            require(forwardWatermarks(begin,end));
            Map<String,Object> facts=map();facts.put("sample_ordinal",ordinal);
            facts.put("complete_endpoint_elapsed_ms",endpoint);facts.put("read_start_watermark",begin);facts.put("read_end_watermark",end);
            facts=Collections.unmodifiableMap(facts);
            boolean same=sampleAfter!=null&&sampleAfterFacts!=null&&sampleAfter.identity.equals(after.identity)
                    &&integer(sampleAfter.privateReadContext,"read_completed_elapsed_ms")<=integer(after.privateReadContext,"read_started_elapsed_ms")
                    &&integer(sampleAfterFacts,"sample_ordinal")<ordinal
                    &&integer(sampleAfterFacts,"complete_endpoint_elapsed_ms")<=integer(after.privateReadContext,"read_started_elapsed_ms")
                    &&forwardWatermarks(object(sampleAfterFacts.get("read_end_watermark")),begin);
            // Initial Xiaomi failures can alternate complete stable samples and a
            // stale screenshot read. Keep the last actual difference, never make
            // the failed read into a complete after graph or hide it with equality.
            if(same&&"com.xiaomi.shop".equals(packageName))
                fullGraphChange("sample_graph",sampleAfter,after,recordedAt);
            sampleBefore=same?sampleAfter:null;sampleBeforeFacts=same?sampleAfterFacts:null;
            sampleBeforeSummary=same?sampleAfter.summary():null;
            sampleAfter=after;sampleAfterFacts=facts;sampleAfterSummary=after.summary();
            completeSampleCount=plus(completeSampleCount,1);clock(recordedAt);
            samplePairStatus=same?"complete_sample_pair_unpublished":"no_same_identity_complete_sample_pair";
            long factsBudget=privateBudget(facts)+privateBudget(sampleBeforeFacts)+2048;
            if(after.privateValueBudget>MAX_PRIVATE_PAIR_VALUES-factsBudget
                    ||(same&&sampleBefore.privateValueBudget>MAX_PRIVATE_PAIR_VALUES-factsBudget-after.privateValueBudget)){
                sampleBefore=null;sampleAfter=null;samplePairStatus="complete_pair_value_budget_exceeded";
            }
        }catch(RuntimeException unavailable){/* Diagnostics cannot change a read decision. */}
    }
    /** Last incomplete sample only. This is scalar refusal metadata, never a
     * complete CensusStamp, a stable pair, model input or publication evidence. */
    synchronized void nativeCensusUnavailable(Map<String,Object> facts,long observedAt){
        if(ended||facts==null||facts.isEmpty()||facts.size()>64||observedAt<started)return;
        try{
            Map<String,Object> copied=map();
            for(Map.Entry<String,Object> entry:facts.entrySet()){
                String key=entry.getKey();Object value=entry.getValue();
                require(key!=null&&key.length()<=80&&key.matches("[a-z][a-z0-9_]*"));
                require(value instanceof Boolean||value instanceof Integer||value instanceof Long
                        ||value instanceof String&&((String)value).length()<=160&&((String)value).matches("[A-Za-z0-9_.$-]+"));
                copied.put(key,value);
            }
            Map<String,Object> row=map();row.put("schema","hepta.native-census-refusal.v1");
            row.put("phase","sample_graph");row.put("sample_ordinal",counts[Event.SAMPLE_START.ordinal()]);
            row.put("observed_elapsed_ms",observedAt);row.put("facts",Collections.unmodifiableMap(copied));
            row.put("node_text_recorded",false);row.put("additional_reads",0);
            row.put("grants_action_authority",false);row.put("grants_publication",false);row.put("changes_deadline",false);
            lastNativeCensusRefusal=Collections.unmodifiableMap(row);nativeCensusRefusals=plus(nativeCensusRefusals,1);
            clock(observedAt);
        }catch(RuntimeException unavailable){/* Diagnostics cannot change the original refusal. */}
    }
    private Map<String,Object> nativeCensusRefusalSummary(){
        Map<String,Object> out=map();out.put("schema","hepta.native-census-refusal-summary.v1");
        out.put("sample_ordinal",lastNativeCensusRefusal.get("sample_ordinal"));
        out.put("observed_elapsed_ms",lastNativeCensusRefusal.get("observed_elapsed_ms"));
        Map<String,Object> facts=object(lastNativeCensusRefusal.get("facts"));
        for(String key:Arrays.asList("failure_stage","failure_code","stats_present","visited","raw_count"))
            if(facts.containsKey(key))out.put(key,facts.get(key));
        out.put("details_in_failure_artifact",true);out.put("grants_action_authority",false);
        out.put("grants_publication",false);out.put("changes_deadline",false);return out;
    }
    /** Fixed cause codes from the actual exception, never inferred from an event or hash. */
    static String graphStaleCause(String message){
        if(message==null)return "unclassified_stale";
        switch(message){
            case "stale:后台根节点已不可用，需重新观察":return "root_refresh_unavailable";
            case "stale:后台子节点已不可用，需重新观察":return "child_refresh_unavailable";
            case "stale:后台子树已变化，需重新观察":return "child_slot_unavailable";
            case "stale:后台标签子节点已不可用，需重新观察":return "label_child_refresh_unavailable";
            case "stale:profile 同任务窗口在完整读取中换代":return "profile_window_changed_during_read";
            case "stale:complete captured search label identity required":return "captured_label_identity_invalid";
            case "stale:duplicate or over-budget captured search label node":return "captured_label_duplicate_or_node_limit";
            case "stale:captured search labels exceed the original native text bound":return "captured_label_text_limit";
            case "stale:complete actual BFS required before deriving search labels":return "captured_label_bfs_incomplete";
            case "stale:captured search root has a parent":return "captured_label_root_parent";
            case "stale:captured search label owner/window changed":return "captured_label_owner_or_window_changed";
            case "stale:captured child index unavailable":return "captured_label_child_index_invalid";
            case "stale:captured search parent relation changed":return "captured_label_parent_changed";
            case "stale:captured search child slot is missing":return "captured_label_child_slot_missing";
            case "stale:closed captured search node required":return "captured_label_node_missing";
            case "stale:captured label node is not in this BFS":return "captured_label_node_outside_bfs";
            case "stale:captured label child index changed":return "captured_label_child_index_changed";
            case "stale:complete native census missing for captured search labels":return "captured_label_native_census_missing";
            case "stale:retained search node differs from its actual BFS value":return "captured_label_retained_node_changed";
            case "stale:captured search label reduction unavailable":return "captured_label_reduction_unavailable";
            case "stale:captured search labels exceed the original retained text bound":return "captured_label_retained_text_limit";
            case "stale:duplicate retained search path":return "captured_label_retained_path_duplicate";
            case "stale:native census differs from captured search label values":return "captured_label_native_census_changed";
            case "stale:captured search census exceeds the original byte bound":return "captured_label_census_byte_limit";
            default:return "unclassified_stale";
        }
    }
    synchronized void graphStale(String stage,String message,boolean typedChild,String path,
                                 Map<String,Object> readStart,Map<String,Object> readEnd,long observedAt){
        boolean ctrip="ctrip.android.view".equals(packageName)
                &&("sample_graph".equals(stage)||"ax_seal_graph".equals(stage)||"ax_publication_graph_recheck".equals(stage));
        boolean xiaomi="com.xiaomi.shop".equals(packageName)
                &&("sample_graph".equals(stage)||"screenshot_graph".equals(stage)||"saved_graph".equals(stage));
        if(ended||!(ctrip||xiaomi))return;
        try{
            require(observedAt>=started);
            Map<String,Object> begin=diagnosticWatermark(readStart),end=diagnosticWatermark(readEnd);
            require(forwardWatermarks(begin,end));
            Map<String,Object> row=map();row.put("phase",stage);row.put("cause",graphStaleCause(message));
            row.put("observed_elapsed_ms",observedAt);row.put("sample_ordinal",counts[Event.SAMPLE_START.ordinal()]);
            row.put("typed_child_unavailable",typedChild);
            boolean known=path!=null&&path.length()<=240&&path.matches("0(?:/(?:0|[1-9][0-9]*))*");
            row.put("node_path",known?path:null);row.put("node_path_recorded",known);
            row.put("read_start_watermark",begin);row.put("failure_watermark",end);
            row.put("complete_graph_returned",false);row.put("node_text_recorded",false);
            row.put("grants_action_authority",false);row.put("grants_publication",false);row.put("changes_deadline",false);
            append(graphStaleReads,row,4);graphStaleReadCount=plus(graphStaleReadCount,1);clock(observedAt);
        }catch(RuntimeException unavailable){/* Diagnostics cannot change a read decision. */}
    }
    private static Map<String,Object> diagnosticWatermark(Map<String,Object> source){
        axWatermark(source,false);return Collections.unmodifiableMap(new TreeMap<String,Object>(source));
    }
    private static boolean forwardWatermarks(Map<String,Object> before,Map<String,Object> after){
        for(String key:Arrays.asList("events","unknown","content","boundary"))
            if(integer(after,key)<integer(before,key))return false;
        return true;
    }
    private static final Set<String> XIAOMI_HOME_REJECTION_REASONS=keys(
            "owner_or_graph_unavailable,captured_or_fresh_identity_rejected,read_chronology_or_deadline_rejected,boundary_or_unknown_event,"
            +"publication_prerequisite_rejected,unpublished_product_contains_artifacts,post_comparison_owner_changed,"
            +"post_comparison_boundary_or_unknown_event,home_comparator_rejected,complete_graph_unavailable,home_pair_proof_unclassified,pair_seal_rejected,publication_pair_not_covered");
    /** Already rejected pixels and already completed censuses only. No new read,
     * event admission, publication, action authority or deadline is provided. */
    synchronized void xiaomiHomeScreenshotRejected(String reason,CensusStamp before,CensusStamp after,
            Map<String,Object> captureMark,Map<String,Object> completedMark,Map<String,Object> currentMark,
            long capturedAt,long readStartedAt,long readCompletedAt,long observedAt){
        xiaomiHomeScreenshotRejected(reason,before,after,captureMark,completedMark,currentMark,capturedAt,
                readStartedAt,readCompletedAt,observedAt,"screenshot_graph","unspecified",null,null,null,null,null,null);
    }
    /** First complete actual refusal wins. Later compact summaries remain live;
     * no later saved/sample graph may replace the pair that explains the refusal. */
    synchronized void xiaomiHomeScreenshotRejected(String reason,CensusStamp before,CensusStamp after,
            Map<String,Object> captureMark,Map<String,Object> completedMark,Map<String,Object> currentMark,
            long capturedAt,long readStartedAt,long readCompletedAt,long observedAt,String phase,String comparisonStage,
            String exceptionClass,String exceptionMessage,Map<String,Object> firstInput,Map<String,Object> secondInput,
            Map<String,Object> binding,String installedSetSha){
        if(ended||!"com.xiaomi.shop".equals(packageName)||!XIAOMI_HOME_REJECTION_REASONS.contains(reason)
                ||!("screenshot_graph".equals(phase)||"saved_graph".equals(phase)))return;
        try{
            require(observedAt>=started&&capturedAt>=0&&readStartedAt>=-1&&readCompletedAt>=-1);
            Map<String,Object> captured=diagnosticWatermark(captureMark),completed=diagnosticWatermark(completedMark),
                    current=diagnosticWatermark(currentMark);
            long recordedAt=clock(observedAt);xiaomiHomeScreenshotRejections=plus(xiaomiHomeScreenshotRejections,1);
            Map<String,Object> row=map();row.put("schema","hepta.xiaomi-home-screenshot-rejection.v1");
            row.put("phase",phase);row.put("reason",reason);row.put("ordinal",xiaomiHomeScreenshotRejections);
            row.put("comparison_stage",boundedDiagnosticText(comparisonStage,96));
            row.put("exception_class",boundedDiagnosticText(exceptionClass,192));
            row.put("exception_message",boundedDiagnosticText(exceptionMessage,384));
            row.put("exception_message_truncated",exceptionMessage!=null&&exceptionMessage.length()>384);
            row.put("observed_elapsed_ms",observedAt);row.put("recorded_elapsed_ms",recordedAt);
            row.put("capture_watermark",captured);row.put("completed_watermark",completed);row.put("current_watermark",current);
            row.put("captured_elapsed_ms",capturedAt);row.put("read_started_elapsed_ms",readStartedAt);row.put("read_completed_elapsed_ms",readCompletedAt);
            row.put("before",before==null?null:before.summary());row.put("after",after==null?null:after.summary());
            row.put("complete_graph_returned",after!=null);row.put("grants_action_authority",false);row.put("grants_publication",false);
            row.put("business_verified",false);row.put("changes_deadline",false);row.put("node_text_recorded",false);
            boolean retain=false;
            if(before==null||after==null)row.put("status","complete_pair_unavailable");
            else if(!before.belongs(this)||!after.belongs(this)||!before.identity.equals(after.identity))
                row.put("status","complete_pair_identity_mismatch");
            else if(!before.privateContextReady(this,observedAt)||!after.privateContextReady(this,observedAt)
                    ||integer(before.privateReadContext,"read_completed_elapsed_ms")>integer(after.privateReadContext,"read_started_elapsed_ms"))
                row.put("status","complete_pair_context_unavailable");
            else if(privatePairXiaomiHomeRejection!=null){
                row.put("status","first_complete_rejection_already_retained");
                row.put("first_complete_rejection_ordinal",privatePairOrdinal);
            }else{
                boolean equal=before.nodes.equals(after.nodes)&&before.appTree.equals(after.appTree)
                        &&before.state.equals(after.state)&&before.window.equals(after.window);
                row.put("pair_equal",equal);
                privateBefore=null;privateAfter=null;privatePairPublication=null;privatePairSampling=null;privatePairXiaomiHomeInputs=null;
                privatePairStage=phase;privatePairAt=recordedAt;privatePairOrdinal=xiaomiHomeScreenshotRejections;
                privateBeforeSummary=before.summary();privateAfterSummary=after.summary();
                long extra=privateBudget(row)+1024;
                if(extra>MAX_PRIVATE_PAIR_VALUES||before.privateValueBudget>MAX_PRIVATE_PAIR_VALUES-extra-after.privateValueBudget)
                    privatePairStatus="complete_pair_value_budget_exceeded";
                else{
                    privateBefore=before;privateAfter=after;
                    privatePairStatus=equal?"complete_equal_pair_xiaomi_home_rejected":"complete_difference_pair_xiaomi_home_rejected";
                    try{
                        Map<String,Object> inputs=xiaomiHomeInputMetadata(firstInput,secondInput,binding,installedSetSha,before,after);
                        if(inputs==null)row.put("comparison_inputs_status","inputs_not_constructed");
                        else if(privateBudget(inputs)>MAX_PRIVATE_PAIR_VALUES-extra-before.privateValueBudget-after.privateValueBudget)
                            row.put("comparison_inputs_status","existing_pair_budget_exceeded");
                        else{privatePairXiaomiHomeInputs=inputs;row.put("comparison_inputs_status","exact_copied_metadata_with_original_node_order");}
                    }catch(RuntimeException invalidInputs){row.put("comparison_inputs_status","copied_inputs_unavailable_or_not_bound_to_pair");}
                }
                row.put("status",privatePairStatus);retain=true;
            }
            lastXiaomiHomeScreenshotRejection=Collections.unmodifiableMap(row);
            if(retain)privatePairXiaomiHomeRejection=lastXiaomiHomeScreenshotRejection;
        }catch(RuntimeException unavailable){/* Diagnostics cannot change a read decision. */}
    }
    /** Reuse bounded hashes already collected on the worker; never performs another read. */
    synchronized void savedGraphChange(GraphStamp before,GraphStamp after,boolean nativeComplete,
                                       boolean frozenWindow,boolean candidate,long now){
        if(ended)return;Map<String,Object> delta=difference(before,after,null);if(delta==null)return;
        delta.put("stage","saved_graph");delta.put("elapsed_ms",clock(now)-started);
        delta.put("native_observation_complete",nativeComplete);delta.put("frozen_window_available",frozenWindow);
        delta.put("seed_candidate",candidate);lastSavedGraphChange=Collections.unmodifiableMap(delta);
    }
    /** At most one bounded pure ticket record; never a Graph, bitmap, request or permit. */
    synchronized void inFlightSample(Map<String,Object> detail,long now){
        if(ended||detail==null||detail.size()>32
                ||!"hepta.native-seed-in-flight-sample.v1".equals(detail.get("schema"))
                ||!requestId.equals(detail.get("request_id"))||privateBudget(detail)>8192)return;
        Object stage=detail.get("stage");
        if(!("admitted".equals(stage)||"sample_returned".equals(stage)
                ||"ordinary_gate".equals(stage)||"in_flight_gate".equals(stage)))return;
        lastInFlightSample=ObservationCaptureEvidence.freezeMap(detail);clock(now);
        if("admitted".equals(stage))inFlightSampleAdmissions=plus(inFlightSampleAdmissions,1);
    }
    private Map<String,Object> inFlightSampleSummary(){
        Map<String,Object> out=map();
        for(String key:Arrays.asList("schema","stage","at_elapsed_ms","admitted_elapsed_ms",
                "settle_deadline_elapsed_ms","original_request_deadline_elapsed_ms",
                "native_read_started_elapsed_ms","native_read_completed_elapsed_ms",
                "expected_key_sha256","actual_key_sha256","start_watermark","end_watermark",
                "gate_result","currentness_recheck","post_effect_identity_rejected"))
            out.put(key,lastInFlightSample.get(key));
        out.put("grants_action_authority",false);out.put("grants_publication",false);out.put("changes_deadline",false);
        return Collections.unmodifiableMap(out);
    }
    synchronized void seedDecision(String decision,long now){
        if(ended||!("admitted".equals(decision)||"discarded_before_admission".equals(decision)
                ||"invalidated_before_sample".equals(decision)||"replaced_by_sample".equals(decision)
                ||"ready".equals(decision)||"ready_from_in_flight_read".equals(decision)))return;
        Map<String,Object> row=map();row.put("decision",decision);row.put("elapsed_ms",clock(now)-started);
        row.put("grants_action_authority",false);lastSeedDecision=Collections.unmodifiableMap(row);
        if("admitted".equals(decision))seedAdmissions=plus(seedAdmissions,1);
    }
    /** Existing immutable census values only. This never admits an observation or action. */
    synchronized void fullGraphChange(String stage,CensusStamp before,CensusStamp after,long now){
        if(ended||!("screenshot_graph".equals(stage)||"saved_graph".equals(stage)||"ax_seal_graph".equals(stage)||"ax_publication_graph_recheck".equals(stage)
                ||"com.xiaomi.shop".equals(packageName)&&"sample_graph".equals(stage)))return;
        Map<String,Object> delta=map();delta.put("schema","hepta.native-observation-census-difference.v1");
        delta.put("stage",stage);delta.put("elapsed_ms",clock(now)-started);
        delta.put("full_census_compared",false);delta.put("node_difference_limit",MAX_NODE_DIFFS);
        delta.put("node_text_recorded",false);delta.put("screenshot_pixels_recorded",false);
        delta.put("grants_action_authority",false);delta.put("grants_publication",false);
        delta.put("business_verified",false);delta.put("changes_deadline",false);
        delta.put("before",before==null?null:before.summary());delta.put("after",after==null?null:after.summary());
        if(before==null||after==null)delta.put("status","full_census_unavailable");
        else if(!before.belongs(this)||!after.belongs(this)||!before.identity.equals(after.identity)){
            delta.put("status","identity_mismatch");List<String> changed=new ArrayList<String>();
            TreeSet<String> keys=new TreeSet<String>(before.identity.keySet());keys.addAll(after.identity.keySet());
            for(String key:keys)if(!Objects.equals(before.identity.get(key),after.identity.get(key)))changed.add(key);
            delta.put("changed_identity_fields",Collections.unmodifiableList(changed));
            delta.put("both_match_request",before.belongs(this)&&after.belongs(this));
        }else{
            TreeSet<String> paths=new TreeSet<String>(before.nodes.keySet());paths.addAll(after.nodes.keySet());
            List<Map<String,Object>> details=new ArrayList<Map<String,Object>>(),compact=new ArrayList<Map<String,Object>>();int changed=0;
            for(String path:paths){Map<String,Object> a=before.nodes.get(path),b=after.nodes.get(path);
                if(a!=null&&a.equals(b))continue;changed++;
                List<String> fields=new ArrayList<String>();
                if(details.size()<MAX_NODE_DIFFS||compact.size()<MAX_COMPACT_NODE_DIFFS)
                    for(String key:CENSUS_NODE_KEYS)if(a==null||b==null||!Objects.equals(a.get(key),b.get(key)))fields.add(key);
                if(compact.size()<MAX_COMPACT_NODE_DIFFS)compact.add(compactCensusDifference(path,a,b,fields));
                if(details.size()<MAX_NODE_DIFFS){Map<String,Object> row=map();row.put("native_path",path);
                    row.put("parent_path",parentPath(path));row.put("changed_fields",Collections.unmodifiableList(fields));
                    row.put("before",a==null?null:censusNodeEvidence(a));row.put("after",b==null?null:censusNodeEvidence(b));
                    details.add(Collections.unmodifiableMap(row));
                }
            }
            delta.put("status","compared");delta.put("full_census_compared",true);
            delta.put("app_tree_equal",before.appTree.equals(after.appTree));delta.put("observation_state_equal",before.state.equals(after.state));
            delta.put("window_metadata_equal",before.window.equals(after.window));
            delta.put("changed_path_count",changed);delta.put("node_differences",Collections.unmodifiableList(details));
            delta.put("retained_detail_count",details.size());delta.put("node_differences_truncated",changed>details.size());
            delta.put("details_omitted_for_budget",false);
            delta.put("compact_difference_limit",MAX_COMPACT_NODE_DIFFS);
            delta.put("compact_node_differences",Collections.unmodifiableList(compact));
            delta.put("compact_retained_count",compact.size());delta.put("compact_omitted_count",changed-compact.size());
            delta.put("compact_truncated",changed>compact.size());delta.put("compact_omitted_for_budget",false);
        }
        lastFullGraphChange=Collections.unmodifiableMap(delta);fullGraphChanges=plus(fullGraphChanges,1);
        if(Boolean.TRUE.equals(delta.get("full_census_compared"))
                &&(!before.nodes.equals(after.nodes)||!before.appTree.equals(after.appTree)
                ||!before.state.equals(after.state)||!before.window.equals(after.window))){
            // Keep the FIRST complete HOME rejection across saved graphs as well
            // as later samples. Above summaries still describe every later comparison.
            if(privatePairXiaomiHomeRejection!=null)return;
            // Without a selected HOME refusal, keep the existing replacement rule.
            privateBefore=null;privateAfter=null;privatePairPublication=null;privatePairXiaomiHomeRejection=null;privatePairStage=stage;privatePairAt=lastClock;
            privatePairOrdinal=fullGraphChanges;privateBeforeSummary=before.summary();privateAfterSummary=after.summary();
            if(!before.privateContextReady(this,lastClock)||!after.privateContextReady(this,lastClock))
                privatePairStatus="complete_pair_context_unavailable";
            else if(before.privateValueBudget>MAX_PRIVATE_PAIR_VALUES-after.privateValueBudget)
                privatePairStatus="complete_pair_value_budget_exceeded";
            else{privateBefore=before;privateAfter=after;privatePairStatus="complete_difference_pair";}
        }
    }
    /** Actual refusal only. Converts copied AX values after the critical publication
     * path has already refused; never changes a gate, watermark, action or deadline. */
    synchronized void axPublicationRejected(String stage,Map<String,Object> first,Map<String,Object> second,
                                            Map<String,Object> facts,long now){
        if(ended||!AX_REJECTION_STAGES.contains(stage))return;
        final long observedAt=now;now=clock(now);axPublicationRejections=plus(axPublicationRejections,1);
        Map<String,Object> record=map();record.put("schema","hepta.ax-publication-rejection.v1");
        record.put("stage",stage);record.put("observed_elapsed_ms",observedAt);
        record.put("recorded_elapsed_ms",now);record.put("ordinal",axPublicationRejections);
        record.put("grants_action_authority",false);record.put("grants_publication",false);
        record.put("business_verified",false);record.put("changes_deadline",false);
        Map<String,Object> frozen=null;
        try{
            frozen=axRejectionFacts(facts,observedAt);
            for(String key:Arrays.asList("reason_codes","window_checked","window_matched","capture_watermark",
                    "completed_watermark","current_watermark","captured_elapsed_ms","complete_endpoint_elapsed_ms",
                    "sealed_elapsed_ms","persisted_elapsed_ms","window_started_elapsed_ms","window_completed_elapsed_ms",
                    "publication_recheck_count","receipt_sha256"))
                record.put(key,frozen.get(key));
            record.put("rejection_facts_valid",true);
            record.put("rejection_history_count",((List<?>)frozen.get("rejections")).size());
            record.put("previous_pair_present",frozen.get("previous_pair")!=null);
        }catch(RuntimeException invalid){
            record.put("status","invalid_rejection_facts");record.put("rejection_facts_valid",false);
        }
        if(frozen!=null)try{
            CensusStamp a=axCensus(first,(String)frozen.get("first_ime_visibility"));
            CensusStamp b=axCensus(second,(String)frozen.get("second_ime_visibility"));
            if(a==null||b==null)record.put("status","complete_ax_pair_unavailable");
            else if(!a.belongs(this)||!b.belongs(this)||!a.identity.equals(b.identity))
                record.put("status","ax_pair_identity_mismatch");
            else if(!a.privateContextReady(this,observedAt)||!b.privateContextReady(this,observedAt)
                    ||integer(a.privateReadContext,"read_completed_elapsed_ms")>integer(b.privateReadContext,"read_started_elapsed_ms"))
                record.put("status","complete_pair_context_unavailable");
            else if(privatePairXiaomiHomeRejection!=null)record.put("status","first_complete_home_rejection_already_retained");
            else{
                boolean equal=a.nodes.equals(b.nodes)&&a.appTree.equals(b.appTree)&&a.state.equals(b.state)
                        &&a.window.equals(b.window)&&first.get("reported_windows").equals(second.get("reported_windows"))
                        &&first.get("window").equals(second.get("window"));
                record.put("pair_equal",equal);record.put("before",a.summary());record.put("after",b.summary());
                privateBefore=null;privateAfter=null;privatePairXiaomiHomeRejection=null;privatePairStage=stage;privatePairAt=now;
                privatePairOrdinal=axPublicationRejections;privateBeforeSummary=a.summary();privateAfterSummary=b.summary();
                Map<String,Object> publication=map();publication.put("schema","hepta.ax-publication-rejection.v1");
                publication.put("stage",stage);publication.put("observed_elapsed_ms",observedAt);
                publication.put("ordinal",axPublicationRejections);publication.put("pair_equal",equal);
                publication.put("facts",frozen);publication.put("grants_action_authority",false);
                publication.put("grants_publication",false);publication.put("business_verified",false);
                publication.put("changes_deadline",false);privatePairPublication=Collections.unmodifiableMap(publication);
                long extra=privateBudget(privatePairPublication);
                if(extra>MAX_PRIVATE_PAIR_VALUES||a.privateValueBudget>MAX_PRIVATE_PAIR_VALUES-extra-b.privateValueBudget)
                    privatePairStatus="complete_pair_value_budget_exceeded";
                else{
                    privateBefore=a;privateAfter=b;
                    privatePairStatus=equal?"complete_equal_pair_publication_rejected":"complete_difference_pair_publication_rejected";
                }
                record.put("status",privatePairStatus);
            }
        }catch(RuntimeException invalid){record.put("status","invalid_or_incomplete_ax_census");}
        lastAxPublicationRejection=Collections.unmodifiableMap(record);
    }
    private static final Set<String> AX_REJECTION_STAGES=keys(
            "ax_seal_graph,ax_receipt_persist,ax_publication_window,ax_main_handoff,ax_before_transfer,ax_publication_graph_recheck");
    private static final Set<String> AX_REJECTION_REASONS=keys(
            "graph_missing,graph_stale,graph_changed,pair_coverage,event_before_persistence,window_mismatch,late_content,boundary_or_unknown_event,late_untyped_event,persistence_or_read_error,ownership_or_deadline,recheck_exhausted");
    private static final Set<String> AX_FACT_KEYS=keys(
            "reason_codes,rejections,capture_watermark,completed_watermark,current_watermark,window_checked,window_matched,captured_elapsed_ms,complete_endpoint_elapsed_ms,sealed_elapsed_ms,persisted_elapsed_ms,window_started_elapsed_ms,window_completed_elapsed_ms,publication_recheck_count,receipt_sha256,previous_pair,first_ime_visibility,second_ime_visibility");
    private static final Set<String> AX_FACT_CLOCKS=keys(
            "captured_elapsed_ms,complete_endpoint_elapsed_ms,sealed_elapsed_ms,persisted_elapsed_ms,window_started_elapsed_ms,window_completed_elapsed_ms");
    private static final Set<String> AX_PREVIOUS_CLOCKS=keys(
            "pair_graph_started_elapsed_ms,pair_graph_completed_elapsed_ms,complete_endpoint_elapsed_ms,pair_sealed_elapsed_ms,receipt_persisted_and_hashed_elapsed_ms,publication_check_started_elapsed_ms,publication_check_completed_elapsed_ms,captured_elapsed_ms,recheck_admitted_elapsed_ms");
    private static final Set<String> AX_CENSUS_KEYS=keys(
            "identity,complete,truncated,read_started_elapsed_ms,read_completed_elapsed_ms,census_captured_elapsed_ms,visited,retained,pending,child_slots_omitted,node_budget_omissions,text_budget_omissions,reported_windows,window,profile_window,profile_owner,nodes");
    private static final Set<String> AX_IDENTITY_KEYS=keys(
            "task_id,owner_sha256,execution_target_sha256,task_authorization_sha256,actual_selection_sha256,native_goal_sha256,package,background_generation,app_tree_sha256,observation_state_sha256,display_id,window_id,rotation,width,height,left,top,right,bottom");
    @SuppressWarnings("unchecked")
    private static Map<String,Object> object(Object value){require(value instanceof Map);return (Map<String,Object>)value;}
    private static void axWatermark(Object value,boolean nullable){
        if(value==null){require(nullable);return;}
        Map<String,Object> m=object(value);require(m.keySet().equals(keys("events,unknown,content,boundary")));
        long e=integer(m,"events"),u=integer(m,"unknown"),c=integer(m,"content"),b=integer(m,"boundary");
        require(e>=0&&u>=0&&c>=0&&b>=0&&u<=e&&c<=e&&b<=e&&c<=e-b);
    }
    private static void axClock(Map<String,Object> facts,String key,long start,long now,boolean missing){
        long t=integer(facts,key);require((missing&&t==-1)||(t>=start&&t<=now));
    }
    @SuppressWarnings("unchecked")
    private Map<String,Object> axRejectionFacts(Map<String,Object> source,long now){
        require(source!=null&&source.keySet().equals(AX_FACT_KEYS)&&now>=started);
        long[] budget={0};Map<String,Object> f=(Map<String,Object>)privateCopy(source,0,budget);
        require(budget[0]<=32768);
        Object reasons=f.get("reason_codes");require(reasons instanceof List&&((List<?>)reasons).size()>0&&((List<?>)reasons).size()<=12);
        Set<String> seen=new TreeSet<String>();
        for(Object reason:(List<?>)reasons)require(reason instanceof String&&AX_REJECTION_REASONS.contains(reason)&&seen.add((String)reason));
        Object history=f.get("rejections");require(history instanceof List&&((List<?>)history).size()<=6);
        long previous=-1;
        for(Object entry:(List<?>)history){
            Map<String,Object> r=object(entry);require(r.keySet().equals(keys("stage,reason,checked_elapsed_ms,watermark"))
                    &&AX_REJECTION_STAGES.contains(r.get("stage"))&&AX_REJECTION_REASONS.contains(r.get("reason")));
            axClock(r,"checked_elapsed_ms",started,now,false);long t=integer(r,"checked_elapsed_ms");require(t>=previous);previous=t;
            axWatermark(r.get("watermark"),false);
        }
        for(String key:AX_FACT_CLOCKS)axClock(f,key,started,now,true);
        require(integer(f,"captured_elapsed_ms")>=started);
        axWatermark(f.get("capture_watermark"),false);axWatermark(f.get("completed_watermark"),true);
        axWatermark(f.get("current_watermark"),false);
        require(f.get("window_checked") instanceof Boolean&&f.get("window_matched") instanceof Boolean
                &&(!Boolean.TRUE.equals(f.get("window_matched"))||Boolean.TRUE.equals(f.get("window_checked"))));
        long count=integer(f,"publication_recheck_count");require(count==0||count==1);
        require(f.get("receipt_sha256")==null||(f.get("receipt_sha256") instanceof String&&sha((String)f.get("receipt_sha256"))));
        for(String key:Arrays.asList("first_ime_visibility","second_ime_visibility"))
            require(f.get(key)==null||Arrays.asList("hidden","visible","unknown").contains(f.get(key)));
        if(f.get("previous_pair")!=null){
            Map<String,Object> p=object(f.get("previous_pair"));Set<String> allowed=new TreeSet<String>(AX_PREVIOUS_CLOCKS);
            allowed.addAll(keys("completed_watermark,receipt_sha256,recheck_admission_watermark,reason"));
            require(p.keySet().equals(allowed)&&count==1&&"late_typed_content".equals(p.get("reason"))
                    &&p.get("receipt_sha256") instanceof String&&sha((String)p.get("receipt_sha256")));
            for(String key:AX_PREVIOUS_CLOCKS)axClock(p,key,started,now,false);
            require(integer(p,"captured_elapsed_ms")==integer(f,"captured_elapsed_ms"));
            axWatermark(p.get("completed_watermark"),false);axWatermark(p.get("recheck_admission_watermark"),false);
        }
        return f;
    }
    /** Only the refusal path converts the already-frozen AX census. The real
     * original clocks and hidden-IME fact are required; missing values are not invented. */
    @SuppressWarnings("unchecked")
    private static CensusStamp axCensus(Map<String,Object> c,String ime){
        if(c==null)return null;
        require(c.keySet().equals(AX_CENSUS_KEYS)&&Boolean.TRUE.equals(c.get("complete"))&&Boolean.FALSE.equals(c.get("truncated")));
        long visited=integer(c,"visited"),retained=integer(c,"retained");
        require(visited>0&&visited<=MAX_CENSUS_NODES&&retained>0&&retained<=visited);
        for(String key:Arrays.asList("pending","child_slots_omitted","node_budget_omissions","text_budget_omissions"))require(integer(c,key)==0);
        long begin=integer(c,"read_started_elapsed_ms"),end=integer(c,"read_completed_elapsed_ms"),captured=integer(c,"census_captured_elapsed_ms");
        require(begin>=0&&end>=begin&&captured>=begin&&captured<=end);
        Map<String,Object> source=object(c.get("identity"));require(source.keySet().equals(AX_IDENTITY_KEYS));
        Map<String,Object> ids=map();
        for(String key:Arrays.asList("task_id","owner_sha256","package","background_generation","display_id","window_id","rotation","width","height"))ids.put(key,source.get(key));
        ids.put("root_bounds",bounds(Arrays.asList(source.get("left"),source.get("top"),source.get("right"),source.get("bottom"))));
        ids.put("authorization_sha256",source.get("task_authorization_sha256"));ids.put("selection_sha256",source.get("actual_selection_sha256"));
        ids.put("target_sha256",source.get("execution_target_sha256"));ids.put("goal_sha256",source.get("native_goal_sha256"));
        if(c.get("profile_owner")!=null){
            Map<String,Object> owner=object(c.get("profile_owner")),window=object(c.get("profile_window"));require(owner.keySet().equals(CENSUS_PROFILE));
            String[] a={"profile_target_sha256","profile_user_id","profile_user_serial","profile_full_uid","profile_task_id","profile_parent_task_id","profile_task_token_id"};
            String[] b={"target_identity_sha256","user_id","user_serial","full_uid","task_id","parent_task_id","task_token_id"};
            for(int i=0;i<a.length;i++)require(Objects.equals(owner.get(a[i]),window.get(b[i])));
            ids.putAll(owner);
        }else require(c.get("profile_window")==null);
        Map<String,Object> w=object(c.get("window"));
        require(w.keySet().equals(keys("metadata,package,window_id,display_id,rotation,left,top,right,bottom,width,height")));
        for(String key:Arrays.asList("package","window_id","display_id","rotation","left","top","right","bottom","width","height"))
            require(Objects.equals(source.get(key),w.get(key)));
        String metadata=string(w,"metadata",MAX_PRIVATE_CONTEXT_BYTES);
        Object sourceNodes=c.get("nodes");require(sourceNodes instanceof List&&((List<?>)sourceNodes).size()==visited);
        List<Map<String,Object>> nodes=new ArrayList<Map<String,Object>>();
        for(Object row:(List<?>)sourceNodes)nodes.add(object(row));
        Map<String,Object> context=map();context.put("read_started_elapsed_ms",begin);context.put("read_completed_elapsed_ms",end);
        context.put("native_observation_complete",true);context.put("truncated",false);
        context.put("visited_nodes",visited);context.put("retained_nodes",retained);context.put("pending_nodes_at_stop",0);
        context.put("nodes_omitted_by_node_limit",0);context.put("nodes_omitted_by_text_limit",0);context.put("child_slots_omitted_by_traversal_limit",0);
        context.put("reported_windows_complete",true);context.put("reported_windows",object(c.get("reported_windows")));
        context.put("ime_visibility",ime);
        return new CensusStamp(ids,string(source,"app_tree_sha256",64),string(source,"observation_state_sha256",64),
                contentHash(metadata),(int)visited,nodes,context);
    }
    synchronized void missingSample(){if(!ended){note(Event.SAMPLE_MISSING);previousSampleKey=null;previousSampleStamp=null;}}
    synchronized void published(String id,long now){if(!ended&&id(id)){publishedObservationId=id;note(Event.PUBLISHED);finish("published",now);}}
    synchronized void finish(String status,long now){
        if(ended)return;if(!"published".equals(status)&&!"failed".equals(status))return;
        if("failed".equals(status)&&privateBefore==null&&privateAfter==null&&privatePairXiaomiHomeRejection==null&&completeSampleCount>0){
            privateBefore=sampleBefore;privateAfter=sampleAfter;
            // A single sample is never emitted as half of a complete pair.
            if(privateBefore==null||privateAfter==null){privateBefore=null;privateAfter=null;}
            privatePairStage="sample_graph";privatePairPublication=null;privatePairStatus=samplePairStatus;
            privatePairOrdinal=sampleAfterFacts==null?0:integer(sampleAfterFacts,"sample_ordinal");
            privatePairAt=sampleAfterFacts==null?-1:integer(sampleAfterFacts,"complete_endpoint_elapsed_ms");
            privateBeforeSummary=sampleBeforeSummary;privateAfterSummary=sampleAfterSummary;
            Map<String,Object> facts=map();facts.put("schema","hepta.failed-complete-sample-pair.v1");
            facts.put("before",sampleBeforeFacts);facts.put("after",sampleAfterFacts);
            facts.put("complete_sample_count",completeSampleCount);
            facts.put("samples_consecutive",sampleBeforeFacts!=null&&sampleAfterFacts!=null
                    &&integer(sampleAfterFacts,"sample_ordinal")==integer(sampleBeforeFacts,"sample_ordinal")+1);
            facts.put("published_pair",false);facts.put("stability_proved",false);
            facts.put("events_admitted_for_publication",false);facts.put("grants_action_authority",false);
            privatePairSampling=Collections.unmodifiableMap(facts);
        }
        now=clock(now);closePhase(now);terminal=status;ended=true;previousSampleStamp=null;
        sampleBefore=null;sampleAfter=null;sampleBeforeFacts=null;sampleAfterFacts=null;
        /* XIAOMI_HOME_DIAGNOSTIC_BEGIN */
        if("published".equals(status)){
            if(lastHomeSampleAttempt!=null){lastHomeSampleAttempt.before=null;lastHomeSampleAttempt.after=null;lastHomeSampleAttempt.comparison=null;}
            if(lastHomeSampleComparison!=null){lastHomeSampleComparison.before=null;lastHomeSampleComparison.after=null;lastHomeSampleComparison.comparison=null;}
        }
        /* XIAOMI_HOME_DIAGNOSTIC_END */

        if("published".equals(status)){privateBefore=null;privateAfter=null;privatePairPublication=null;privatePairSampling=null;privatePairXiaomiHomeRejection=null;privatePairXiaomiHomeInputs=null;}
    }
    synchronized Map<String,Object> snapshot(long now){
        long end=ended?lastClock:Math.max(lastClock,now);
        Map<String,Object> value=map();value.put("schema","hepta.observation-diagnostic.v1");
        value.put("task_id",taskId);value.put("request_id",requestId);value.put("owner_sha256",ownerSha);
        value.put("request_sequence",sequence);value.put("record_limit_per_task",MAX_RECORDS);value.put("record_byte_limit",MAX_JSON_BYTES);
        value.put("package",packageName);value.put("background_generation",generation);value.put("display_id",displayId);
        value.put("started_elapsed_ms",started);value.put("deadline_elapsed_ms",deadline);value.put("snapshot_elapsed_ms",end);
        value.put("elapsed_ms",Math.max(0,end-started));value.put("deadline_reached_at_snapshot",end>=deadline);
        value.put("request_terminal_observed",ended);value.put("terminal",terminal);value.put("phase",PHASES[phase]);
        value.put("clock_regressed",clockRegressed);value.put("worker_active_at_last_diagnostic_update",workerActive);
        value.put("diagnostic_updates_frozen_at_terminal",ended);
        value.put("worker_drained_proved_by_this_record",false);value.put("published_observation_id",publishedObservationId);
        Map<String,Object> events=map();for(Event e:Event.values())if(counts[e.ordinal()]!=0)events.put(e.name(),counts[e.ordinal()]);
        value.put("events",events);Map<String,Object> stages=map();
        for(int i=0;i<PHASES.length;i++)if(phases[i][0]!=0){
            long open=!ended&&i==phase?Math.max(0,end-phaseAt):0;Map<String,Object> row=map();
            row.put("count",phases[i][0]);row.put("total_ms",plus(phases[i][1],open));row.put("max_ms",Math.max(phases[i][2],open));stages.put(PHASES[i],row);
        }
        value.put("phases",stages);value.put("phase_times_are_elapsed_not_cpu",true);
        value.put("last_transitions",copyRows(transitions));value.put("transition_count",transitionTotal);
        value.put("transitions_truncated",transitionTotal>MAX_TRANSITIONS);value.put("transition_limit",MAX_TRANSITIONS);
        value.put("last_graphs",copyRows(frames));value.put("graph_record_count",frameTotal);
        value.put("graph_records_truncated",frameTotal>MAX_FRAMES);value.put("graph_record_limit",MAX_FRAMES);
        value.put("node_text_recorded",false);value.put("screenshot_pixels_recorded",false);
        if(lastSampleGraphChange!=null)value.put("last_native_sample_graph_change",new LinkedHashMap<String,Object>(lastSampleGraphChange));
        if(lastSavedGraphChange!=null)value.put("last_native_saved_graph_change",new LinkedHashMap<String,Object>(lastSavedGraphChange));
        if(lastFullGraphChange!=null){value.put("last_native_full_graph_change",new LinkedHashMap<String,Object>(lastFullGraphChange));
            value.put("native_full_graph_change_count",fullGraphChanges);}
        if(lastAxPublicationRejection!=null){value.put("last_ax_publication_rejection",lastAxPublicationRejection);
            value.put("ax_publication_rejection_count",axPublicationRejections);}
        if(lastXiaomiHomeScreenshotRejection!=null){value.put("last_xiaomi_home_screenshot_rejection",lastXiaomiHomeScreenshotRejection);
            value.put("xiaomi_home_screenshot_rejection_count",xiaomiHomeScreenshotRejections);}
        if(lastSeedDecision!=null){value.put("last_native_seed_decision",new LinkedHashMap<String,Object>(lastSeedDecision));
            value.put("native_seed_admission_count",seedAdmissions);}
        if(lastInFlightSample!=null){value.put("last_native_in_flight_sample",inFlightSampleSummary());
            value.put("native_in_flight_admission_count",inFlightSampleAdmissions);}
        if(graphStaleReadCount>0){value.put("native_graph_stale_reads",copyRows(graphStaleReads));
            value.put("native_graph_stale_read_count",graphStaleReadCount);value.put("native_graph_stale_read_limit",4);}
        if(lastNativeCensusRefusal!=null){value.put("last_native_census_refusal",nativeCensusRefusalSummary());
            value.put("native_census_refusal_count",nativeCensusRefusals);}
        Map<String,Object> homeForward=xiaomiHomeForwardDiagnostic(false);
        if(homeForward!=null)value.put("xiaomi_home_forward",homeForward);
        value.put("grants_action_authority",false);value.put("changes_deadline",false);return value;
    }
    /** Called only by the separate terminal private-artifact channel. A running
     * request exposes metadata only, even if it already holds a complete pair. */
    synchronized Map<String,Object> privateCensusSnapshot(long now){
        Map<String,Object> out=map();out.put("schema","hepta.failed-native-census.v1");
        out.put("task_id",taskId);out.put("request_id",requestId);out.put("owner_sha256",ownerSha);
        out.put("package",packageName);out.put("background_generation",generation);out.put("display_id",displayId);
        out.put("request_sequence",sequence);out.put("started_elapsed_ms",started);out.put("deadline_elapsed_ms",deadline);
        out.put("snapshot_elapsed_ms",ended?lastClock:Math.max(lastClock,now));out.put("request_terminal_observed",ended);
        out.put("request_terminal",terminal);out.put("diagnostic_updates_frozen_at_terminal",ended);
        out.put("worker_drained_proved_by_this_record",false);out.put("worker_active_at_last_diagnostic_update",workerActive);
        out.put("artifact_byte_limit",MAX_PRIVATE_JSON_BYTES);out.put("pair_limit_per_task",1);
        out.put("full_graph_change_count",fullGraphChanges);out.put("selected_pair_ordinal",privatePairOrdinal);
        out.put("selected_pair_stage",privatePairStage);out.put("selected_pair_compared_elapsed_ms",privatePairAt<0?null:Long.valueOf(privatePairAt));
        out.put("before_summary",privateBeforeSummary);out.put("after_summary",privateAfterSummary);
        if(privatePairPublication!=null){out.put("selected_pair_ordinal_kind","ax_publication_rejection");
            out.put("selected_pair_publication_rejection",privatePairPublication);}
        if(privatePairXiaomiHomeRejection!=null){out.put("selected_pair_ordinal_kind","xiaomi_home_screenshot_rejection");
            out.put("selected_pair_xiaomi_home_rejection",privatePairXiaomiHomeRejection);}
        if(lastXiaomiHomeScreenshotRejection!=null){out.put("last_xiaomi_home_screenshot_rejection",lastXiaomiHomeScreenshotRejection);
            out.put("xiaomi_home_screenshot_rejection_count",xiaomiHomeScreenshotRejections);}
        if(privatePairSampling!=null){out.put("selected_pair_ordinal_kind","complete_sample");
            out.put("selected_pair_sampling",privatePairSampling);}
        if(lastInFlightSample!=null){out.put("last_native_in_flight_sample",lastInFlightSample);
            out.put("native_in_flight_admission_count",inFlightSampleAdmissions);}
        if(graphStaleReadCount>0){out.put("native_graph_stale_reads",copyRows(graphStaleReads));
            out.put("native_graph_stale_read_count",graphStaleReadCount);out.put("native_graph_stale_read_limit",4);}
        if(lastAxPublicationRejection!=null){out.put("ax_publication_rejection_count",axPublicationRejections);
            out.put("last_ax_publication_rejection",lastAxPublicationRejection);}
        if(lastNativeCensusRefusal!=null){out.put("last_native_census_refusal",lastNativeCensusRefusal);
            out.put("native_census_refusal_count",nativeCensusRefusals);}
        String status=!ended?"request_not_terminal":"failed".equals(terminal)?privatePairStatus:"request_published";
        boolean complete=ended&&"failed".equals(terminal)&&privateBefore!=null&&privateAfter!=null;
        out.put("status",status);out.put("complete_pair_recorded",complete);out.put("raw_pair_count",complete?1:0);
        out.put("node_text_recorded",complete);out.put("raw_pair_omitted_for_budget","complete_pair_value_budget_exceeded".equals(status));
        if(complete){out.put("before",privateBefore.privateEvidence());out.put("after",privateAfter.privateEvidence());
            if(privatePairXiaomiHomeInputs!=null)out.put("selected_pair_comparison_inputs",privatePairXiaomiHomeInputs);}

        /* XIAOMI_HOME_DIAGNOSTIC_BEGIN */
        try{
            Map<String,Object> home=homeSamplePrivateDiagnostic();
            if(home!=null){
                out.put("xiaomi_home_sample_diagnostic",home);
                out.put("selected_pair_limit_fields_apply_to","legacy_before_after_pair");
                out.put("all_diagnostic_pair_limit",2);
                out.put("all_diagnostic_raw_pair_count",(complete?1:0)+((Number)home.get("raw_pair_count")).intValue());
            }
        }catch(RuntimeException unavailable){/* Preserve the existing independent private artifact. */}
        /* XIAOMI_HOME_DIAGNOSTIC_END */
        Map<String,Object> homeForward=xiaomiHomeForwardDiagnostic(true);
        if(homeForward!=null)out.put("xiaomi_home_forward",homeForward);
        out.put("source","already_completed_native_diagnostic_censuses");
        out.put("additional_node_samples",0);out.put("additional_screenshots",0);out.put("screenshot_pixels_recorded",false);
        out.put("sent_to_model",false);out.put("grants_action_authority",false);out.put("grants_publication",false);
        out.put("business_verified",false);out.put("changes_deadline",false);return out;
    }
    private static String boundedDiagnosticText(String value,int limit){
        return value==null?null:value.length()<=limit?value:value.substring(0,limit);
    }
    /** Original AX wrapper metadata, never a newly sampled/reconstructed census.
     * Original node order plus the selected pair's exact full node values permits
     * offline replay. All inputs must match the already-bound selected pair. */
    @SuppressWarnings("unchecked")
    private static Map<String,Object> xiaomiHomeInputMetadata(Map<String,Object> first,Map<String,Object> second,
            Map<String,Object> binding,String installedSetSha,CensusStamp before,CensusStamp after){
        if(first==null||second==null||binding==null||installedSetSha==null)return null;
        require(binding.keySet().equals(keys("observation_id"))&&binding.get("observation_id") instanceof String
                &&id((String)binding.get("observation_id"))&&sha(installedSetSha));
        Map<String,Object> out=map();out.put("schema","hepta.xiaomi-home-rejected-comparison-inputs.v1");
        out.put("first",xiaomiHomeOneInput(first,before));out.put("second",xiaomiHomeOneInput(second,after));
        out.put("binding",binding);out.put("installed_set_sha256",installedSetSha);
        out.put("node_values_source","selected_rejected_pair_before_and_after_native_nodes");
        out.put("original_nodes_preserved",true);out.put("observation_published",false);
        out.put("grants_action_authority",false);out.put("grants_publication",false);
        out.put("business_verified",false);out.put("changes_deadline",false);
        return (Map<String,Object>)privateCopy(out,0,new long[]{0});
    }
    private static Map<String,Object> xiaomiHomeOneInput(Map<String,Object> input,CensusStamp expected){
        Map<String,Object> check=new LinkedHashMap<String,Object>(input);
        Object rawIme=check.remove("ime_visibility");
        String ime=rawIme==null?null:rawIme instanceof String?(String)rawIme:null;
        CensusStamp actual=axCensus(check,ime);
        require(actual!=null&&actual.identity.equals(expected.identity)&&actual.nodes.equals(expected.nodes)
                &&actual.appTree.equals(expected.appTree)&&actual.state.equals(expected.state)&&actual.window.equals(expected.window));
        require(actual.privateReadContext!=null&&expected.privateReadContext!=null);
        for(String key:Arrays.asList("read_started_elapsed_ms","read_completed_elapsed_ms","visited_nodes","retained_nodes",
                "pending_nodes_at_stop","nodes_omitted_by_node_limit","nodes_omitted_by_text_limit","child_slots_omitted_by_traversal_limit"))
            require(integer(actual.privateReadContext,key)==integer(expected.privateReadContext,key));
        for(String key:Arrays.asList("native_observation_complete","truncated","reported_windows_complete","reported_windows","ime_visibility"))
            require(Objects.equals(actual.privateReadContext.get(key),expected.privateReadContext.get(key)));
        List<String> order=new ArrayList<String>();Set<String> seen=new TreeSet<String>();
        for(Object value:(List<?>)input.get("nodes")){
            String path=string(object(value),"path",240);require(seen.add(path));order.add(path);
        }
        require(seen.equals(expected.nodes.keySet()));
        Map<String,Object> metadata=new LinkedHashMap<String,Object>(input);metadata.remove("nodes");
        metadata.put("original_node_order",Collections.unmodifiableList(order));return metadata;
    }
    private static Map<String,Object> map(){return new LinkedHashMap<String,Object>();}
    private static void append(List<Map<String,Object>> rows,Map<String,Object> row,int limit){
        if(rows.size()==limit)rows.remove(0);rows.add(Collections.unmodifiableMap(row));
    }
    private static List<Map<String,Object>> copyRows(List<Map<String,Object>> rows){
        List<Map<String,Object>> copy=new ArrayList<Map<String,Object>>();for(Map<String,Object> row:rows)copy.add(new LinkedHashMap<String,Object>(row));return copy;
    }
    private static Set<String> keys(String csv){return Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(csv.split(","))));}
    private static final Set<String> CENSUS_NODE_KEYS=keys("path,parent_class,package,window_id,class,view_id,text,description,label,ref_signature_sha256,bounds,visible,enabled,clickable,editable,scrollable,focused,password,selected,checkable,checked,children,scroll_actions,ime_enter,input_sha256,action_click");
    private static final Set<String> CENSUS_FLAGS=keys("visible,enabled,clickable,editable,scrollable,focused,password,selected,checkable,checked,action_click");
    private static final Set<String> CENSUS_IDENTITY=keys("task_id,owner_sha256,package,background_generation,display_id,window_id,rotation,width,height,root_bounds,authorization_sha256,selection_sha256,target_sha256,goal_sha256");
    private static final Set<String> CENSUS_PROFILE=keys("profile_target_sha256,profile_user_id,profile_user_serial,profile_full_uid,profile_task_id,profile_parent_task_id,profile_task_token_id");
    private static String parentPath(String path){int end=path.lastIndexOf('/');return end<0?null:path.substring(0,end);}
    private static void require(boolean value){if(!value)throw new IllegalArgumentException("bounded copied native census required");}
    private static String string(Map<String,Object> value,String key,int limit){Object raw=value.get(key);require(raw instanceof String&&((String)raw).length()<=limit);return (String)raw;}
    private static long integer(Map<String,Object> value,String key){Object raw=value.get(key);require(raw instanceof Integer||raw instanceof Long);return ((Number)raw).longValue();}
    private static List<Integer> bounds(Object raw){require(raw instanceof List&&((List<?>)raw).size()==4);List<Integer> result=new ArrayList<Integer>();
        for(Object part:(List<?>)raw){require(part instanceof Integer||part instanceof Long);long n=((Number)part).longValue();require(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE);result.add((int)n);}return Collections.unmodifiableList(result);}
    /** Pure diagnostic carrier. Values originate from a completed full BFS, not retained rows. */
    static final class CensusStamp {
        final Map<String,Object> identity;final Map<String,Map<String,Object>> nodes;
        final String appTree,state,window;
        final Map<String,Object> privateReadContext;final long privateValueBudget;
        CensusStamp(Map<String,Object> identity,String appTree,String state,String window,int visited,List<Map<String,Object>> source){
            this(identity,appTree,state,window,visited,source,null);
        }
        @SuppressWarnings("unchecked")
        CensusStamp(Map<String,Object> identity,String appTree,String state,String window,int visited,List<Map<String,Object>> source,
                    Map<String,Object> readContext){
            require(identity!=null&&source!=null&&!source.isEmpty()&&source.size()<=MAX_CENSUS_NODES&&visited==source.size()
                    &&sha(appTree)&&sha(state)&&sha(window));
            TreeSet<String> allowed=new TreeSet<String>(CENSUS_IDENTITY);
            if(identity.containsKey("profile_target_sha256"))allowed.addAll(CENSUS_PROFILE);
            require(identity.keySet().equals(allowed));Map<String,Object> ids=new TreeMap<String,Object>(identity);
            require(id(string(ids,"task_id",32))&&sha(string(ids,"owner_sha256",64)));
            require(string(ids,"package",192).matches("[A-Za-z0-9_.]+")&&string(ids,"background_generation",36).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"));
            for(String key:Arrays.asList("authorization_sha256","selection_sha256","target_sha256","goal_sha256"))require(sha(string(ids,key,64)));
            require(integer(ids,"display_id")>1&&integer(ids,"window_id")>=0&&integer(ids,"rotation")>=0&&integer(ids,"rotation")<=3
                    &&integer(ids,"width")>0&&integer(ids,"height")>0);ids.put("root_bounds",bounds(ids.get("root_bounds")));
            if(ids.containsKey("profile_target_sha256")){
                require(sha(string(ids,"profile_target_sha256",64))&&integer(ids,"profile_user_id")>0&&integer(ids,"profile_user_serial")>0
                        &&integer(ids,"profile_full_uid")/100000==integer(ids,"profile_user_id")
                        &&integer(ids,"profile_task_id")>0&&integer(ids,"profile_parent_task_id")>0
                        &&integer(ids,"profile_task_id")!=integer(ids,"profile_parent_task_id")
                        &&string(ids,"profile_task_token_id",36).matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"));
            }
            this.identity=Collections.unmodifiableMap(ids);this.appTree=appTree;this.state=state;this.window=window;
            TreeMap<String,Map<String,Object>> rows=new TreeMap<String,Map<String,Object>>();int text=0;
            for(Map<String,Object> value:source){require(value!=null&&value.keySet().equals(CENSUS_NODE_KEYS));Map<String,Object> row=new TreeMap<String,Object>(value);
                String path=string(row,"path",240);require(path.matches("0(?:/[0-9]+)*")&&!rows.containsKey(path));
                require(string(row,"package",192).equals(ids.get("package"))&&integer(row,"window_id")==integer(ids,"window_id"));
                require(!string(row,"class",128).isEmpty());string(row,"parent_class",128);string(row,"view_id",256);
                text+=string(row,"text",1024).length()+string(row,"description",1024).length();require(text<=MAX_CENSUS_TEXT);
                if(row.get("label")!=null)string(row,"label",4096);
                string(row,"scroll_actions",1024);string(row,"ime_enter",512);
                for(String key:CENSUS_FLAGS)require(row.get(key) instanceof Boolean);
                for(String key:Arrays.asList("ref_signature_sha256","input_sha256"))require(row.get(key)==null||sha(string(row,key,64)));
                require(integer(row,"children")>=0&&integer(row,"children")<=MAX_CENSUS_NODES);row.put("bounds",bounds(row.get("bounds")));
                rows.put(path,Collections.unmodifiableMap(row));
            }
            require(rows.containsKey("0")&&rows.get("0").get("bounds").equals(ids.get("root_bounds")));
            for(Map.Entry<String,Map<String,Object>> entry:rows.entrySet()){
                String path=entry.getKey();Map<String,Object> row=entry.getValue();String parent=parentPath(path);
                if(parent!=null){Map<String,Object> p=rows.get(parent);require(p!=null&&row.get("parent_class").equals(p.get("class")));
                    long index=Long.parseLong(path.substring(path.lastIndexOf('/')+1));require(index>=0&&index<integer(p,"children"));}
                for(long i=0;i<integer(row,"children");i++)require(rows.containsKey(path+"/"+i));
            }
            nodes=Collections.unmodifiableMap(rows);
            Map<String,Object> context=null;long contextBudget=MAX_PRIVATE_PAIR_VALUES+1;
            try{
                long[] budget={0};
                if(readContext!=null){context=(Map<String,Object>)privateCopy(readContext,0,budget);contextBudget=budget[0];}
            }catch(IllegalArgumentException unavailable){context=null;}
            privateReadContext=context;
            privateValueBudget=Math.min(MAX_PRIVATE_PAIR_VALUES+1,
                    privateBudget(this.identity)+privateBudget(new ArrayList<Map<String,Object>>(nodes.values()))+contextBudget+1024);
        }
        private boolean privateContextReady(ObservationDiagnostics d,long now){
            if(privateReadContext==null)return false;
            try{
                long begin=integer(privateReadContext,"read_started_elapsed_ms"),end=integer(privateReadContext,"read_completed_elapsed_ms");
                return begin>=d.started&&end>=begin&&end<=now
                    &&Boolean.TRUE.equals(privateReadContext.get("native_observation_complete"))
                    &&Boolean.FALSE.equals(privateReadContext.get("truncated"))
                    &&Boolean.TRUE.equals(privateReadContext.get("reported_windows_complete"))
                    &&"hidden".equals(privateReadContext.get("ime_visibility"))
                    &&integer(privateReadContext,"visited_nodes")==nodes.size()
                    &&integer(privateReadContext,"pending_nodes_at_stop")==0
                    &&integer(privateReadContext,"nodes_omitted_by_node_limit")==0
                    &&integer(privateReadContext,"nodes_omitted_by_text_limit")==0
                    &&integer(privateReadContext,"child_slots_omitted_by_traversal_limit")==0
                    &&privateReadContext.get("reported_windows") instanceof Map;
            }catch(IllegalArgumentException unavailable){return false;}
        }
        private Map<String,Object> privateEvidence(){
            Map<String,Object> out=map();out.putAll(summary());out.put("identity",identity);
            out.put("read",privateReadContext);out.put("native_nodes",Collections.unmodifiableList(new ArrayList<Map<String,Object>>(nodes.values())));
            out.put("native_nodes_complete",true);out.put("raw_node_count",nodes.size());
            return Collections.unmodifiableMap(out);
        }
        boolean belongs(ObservationDiagnostics d){return d.taskId.equals(identity.get("task_id"))&&d.ownerSha.equals(identity.get("owner_sha256"))
                &&d.packageName.equals(identity.get("package"))&&d.generation.equals(identity.get("background_generation"))&&d.displayId==integer(identity,"display_id");}
        Map<String,Object> summary(){Map<String,Object> out=map();out.put("app_tree_sha256",appTree);out.put("observation_state_sha256",state);
            out.put("window_metadata_sha256",window);out.put("full_native_nodes",nodes.size());return Collections.unmodifiableMap(out);}
    }
    private static long privateBudget(Object value){
        long n;
        if(value==null)return 4;
        if(value instanceof String)return 2+6L*((String)value).length();
        if(value instanceof Boolean)return 5;
        if(value instanceof Integer||value instanceof Long)return 21;
        if(value instanceof Map){
            n=2;for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet()){
                n+=privateBudget(e.getKey())+privateBudget(e.getValue())+2;
                if(n>MAX_PRIVATE_PAIR_VALUES)return MAX_PRIVATE_PAIR_VALUES+1;
            }return n;
        }
        if(value instanceof List){
            n=2;for(Object item:(List<?>)value){n+=privateBudget(item)+1;if(n>MAX_PRIVATE_PAIR_VALUES)return MAX_PRIVATE_PAIR_VALUES+1;}return n;
        }
        return MAX_PRIVATE_PAIR_VALUES+1;
    }
    private static Object privateCopy(Object value,int depth,long[] budget){
        require(depth<=12);
        if(value==null||value instanceof String||value instanceof Boolean||value instanceof Integer||value instanceof Long){
            budget[0]+=privateBudget(value);require(budget[0]<=MAX_PRIVATE_CONTEXT_BYTES);return value;
        }
        if(value instanceof Map){
            require(((Map<?,?>)value).size()<=256);Map<String,Object> copy=new TreeMap<String,Object>();budget[0]+=2;
            for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet()){
                require(e.getKey() instanceof String&&((String)e.getKey()).length()<=128);
                privateCopy(e.getKey(),depth+1,budget);budget[0]+=2;
                copy.put((String)e.getKey(),privateCopy(e.getValue(),depth+1,budget));
            }require(budget[0]<=MAX_PRIVATE_CONTEXT_BYTES);return Collections.unmodifiableMap(copy);
        }
        if(value instanceof List){
            require(((List<?>)value).size()<=256);List<Object> copy=new ArrayList<Object>();budget[0]+=2;
            for(Object item:(List<?>)value){budget[0]++;copy.add(privateCopy(item,depth+1,budget));}
            require(budget[0]<=MAX_PRIVATE_CONTEXT_BYTES);return Collections.unmodifiableList(copy);
        }
        throw new IllegalArgumentException("bounded primitive census context required");
    }
    /** Field names, changed geometry and content hashes only. This is a bounded
     * diagnostic projection of copied full censuses, never a comparison policy. */
    private static Map<String,Object> compactCensusDifference(String path,Map<String,Object> before,
            Map<String,Object> after,List<String> fields){
        Map<String,Object> out=map();out.put("native_path",path);
        out.put("change_type",before==null?"added":after==null?"removed":"changed");
        out.put("changed_fields",Collections.unmodifiableList(fields));
        if(fields.contains("bounds")){out.put("before_bounds",before==null?null:before.get("bounds"));
            out.put("after_bounds",after==null?null:after.get("bounds"));}
        Map<String,Object> textHashes=map();
        for(String key:Arrays.asList("text","description","label"))if(fields.contains(key)){
            String a=before==null?null:(String)before.get(key),b=after==null?null:(String)after.get(key);
            Map<String,Object> hashes=map();hashes.put("before",a==null?null:contentHash(a));hashes.put("after",b==null?null:contentHash(b));
            textHashes.put(key,Collections.unmodifiableMap(hashes));
        }
        if(!textHashes.isEmpty())out.put("changed_text_sha256",Collections.unmodifiableMap(textHashes));
        return Collections.unmodifiableMap(out);
    }
    private static Map<String,Object> censusNodeEvidence(Map<String,Object> node){
        Map<String,Object> out=map();for(String key:Arrays.asList("package","window_id","class","parent_class","view_id","bounds","children"))out.put(key,node.get(key));
        Map<String,Object> flags=map();for(String key:CENSUS_FLAGS)flags.put(key,node.get(key));out.put("flags",Collections.unmodifiableMap(flags));
        for(String key:Arrays.asList("text","description","label","scroll_actions","ime_enter")){
            String value=(String)node.get(key);Map<String,Object> content=map();content.put("utf16_length",value==null?null:value.length());
            content.put("sha256",value==null?null:contentHash(value));out.put(key,Collections.unmodifiableMap(content));}
        out.put("ref_signature_sha256",node.get("ref_signature_sha256"));out.put("input_sha256",node.get("input_sha256"));return Collections.unmodifiableMap(out);
    }
    private static String contentHash(String value){
        try{byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            char[] hex="0123456789abcdef".toCharArray(),result=new char[digest.length*2];for(int i=0;i<digest.length;i++){int b=digest[i]&255;result[i*2]=hex[b>>>4];result[i*2+1]=hex[b&15];}return new String(result);}
        catch(java.security.NoSuchAlgorithmException unavailable){throw new IllegalStateException("SHA-256 unavailable",unavailable);}
    }
    /** Already-observed selected-App values; content is reduced to fixed hashes. */
    static final class NodeStamp {
        final String id,path,signature,flags;
        final int left,top,right,bottom;
        NodeStamp(String id,String path,String signature,String flags,int left,int top,int right,int bottom){
            if(id==null||!id.matches("n[0-9]{1,4}")||path==null||path.length()>240||!path.matches("0(?:/[0-9]+)*")
                    ||!sha(signature)||!sha(flags))throw new IllegalArgumentException("bounded node stamp required");
            this.id=id;this.path=path;this.signature=signature;this.flags=flags;
            this.left=left;this.top=top;this.right=right;this.bottom=bottom;
        }
        Map<String,Object> evidence(){Map<String,Object> x=map();x.put("signature_sha256",signature);x.put("state_flags_sha256",flags);
            List<Integer> bounds=new ArrayList<Integer>();bounds.add(left);bounds.add(top);bounds.add(right);bounds.add(bottom);x.put("bounds",bounds);return x;}
        boolean same(NodeStamp other){return other!=null&&signature.equals(other.signature)&&flags.equals(other.flags)
                &&left==other.left&&top==other.top&&right==other.right&&bottom==other.bottom;}
    }
    static final class GraphStamp {
        final String packageName,generation,ownerSha,appTree,state,window;
        final int displayId,windowId;
        final boolean truncated;
        final Map<String,NodeStamp> nodes;
        final Map<String,String> idPaths;
        GraphStamp(String pkg,String generation,String owner,int display,int windowId,String appTree,String state,String window,
                   boolean truncated,List<NodeStamp> source){
            if(pkg==null||generation==null||!sha(owner)||display<0||!sha(appTree)||!sha(state)||!sha(window)
                    ||source==null||source.size()>MAX_NODES)throw new IllegalArgumentException("bounded graph stamp required");
            packageName=pkg;this.generation=generation;ownerSha=owner;displayId=display;this.windowId=windowId;
            this.appTree=appTree;this.state=state;this.window=window;this.truncated=truncated;
            TreeMap<String,NodeStamp> rows=new TreeMap<String,NodeStamp>();TreeMap<String,String> ids=new TreeMap<String,String>();
            for(NodeStamp n:source)if(n==null||rows.put(n.path,n)!=null||ids.put(n.id,n.path)!=null)throw new IllegalArgumentException("duplicate node stamp");
            nodes=Collections.unmodifiableMap(rows);idPaths=Collections.unmodifiableMap(ids);
        }
        Map<String,Object> identity(){Map<String,Object> x=map();x.put("app_tree_sha256",appTree);x.put("observation_state_sha256",state);
            x.put("window_metadata_sha256",window);x.put("retained_nodes",nodes.size());x.put("truncated",truncated);return x;}
    }
    static Map<String,Object> difference(GraphStamp before,GraphStamp after,String selectedId){
        if(before==null||after==null||!before.packageName.equals(after.packageName)||!before.generation.equals(after.generation)
                ||!before.ownerSha.equals(after.ownerSha)||before.displayId!=after.displayId||before.windowId!=after.windowId)return null;
        Map<String,Object> value=map();value.put("schema","hepta.native-graph-difference.v1");
        value.put("package",before.packageName);value.put("background_generation",before.generation);value.put("owner_sha256",before.ownerSha);
        value.put("display_id",before.displayId);value.put("window_id",before.windowId);value.put("before",before.identity());value.put("after",after.identity());
        value.put("app_tree_equal",before.appTree.equals(after.appTree));value.put("observation_state_equal",before.state.equals(after.state));
        value.put("window_metadata_equal",before.window.equals(after.window));
        String selected=selectedId==null?null:before.idPaths.get(selectedId);value.put("selected_original_path",selected);
        NodeStamp oldTarget=selected==null?null:before.nodes.get(selected),newTarget=selected==null?null:after.nodes.get(selected);
        value.put("selected_path_present_after",selected==null?null:newTarget!=null);
        value.put("selected_stamp_equal",oldTarget==null?null:oldTarget.same(newTarget));
        TreeSet<String> paths=new TreeSet<String>(before.nodes.keySet());paths.addAll(after.nodes.keySet());
        List<Map<String,Object>> changes=new ArrayList<Map<String,Object>>();int changed=0;
        for(String path:paths){NodeStamp a=before.nodes.get(path),b=after.nodes.get(path);if(a!=null&&a.same(b))continue;changed++;
            if(changes.size()<MAX_NODE_DIFFS){Map<String,Object> row=map();row.put("native_path",path);
                row.put("before",a==null?null:a.evidence());row.put("after",b==null?null:b.evidence());changes.add(row);}}
        value.put("changed_retained_path_count",changed);value.put("node_differences",changes);value.put("node_difference_limit",MAX_NODE_DIFFS);
        value.put("node_differences_truncated",changed>MAX_NODE_DIFFS);value.put("complete_tree_claimed",false);
        value.put("node_text_recorded",false);value.put("fully_unoccluded_claimed",false);value.put("grants_action_authority",false);return value;
    }
}
