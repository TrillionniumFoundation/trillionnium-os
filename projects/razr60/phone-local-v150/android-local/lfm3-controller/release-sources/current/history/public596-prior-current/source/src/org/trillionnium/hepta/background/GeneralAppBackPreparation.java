package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A short, in-process handoff from complete General Back preparation to its
 * actual input callback. This object does not claim an attempt or inject input.
 * References come only from the active broker; no wire/evidence constructor exists.
 * The original callback/currentness and exact channel comparison remain required. */
final class GeneralAppBackPreparation {
    static final long MAX_AGE_MS=1500;
    static final class State {
        final Object request,task,readback,display,created,framework,listener,connection,screenLease;
        final int displayId,fullUid,peerPid;
        final long leaseDeadline,requestDeadline,policyChecked;
        final boolean general,active,closing,cleanup,retired;
        State(Object request,Object task,Object readback,Object display,Object created,Object framework,
                Object listener,Object connection,Object screenLease,int displayId,int fullUid,int peerPid,
                long leaseDeadline,long requestDeadline,long policyChecked,boolean general,boolean active,
                boolean closing,boolean cleanup,boolean retired){
            this.request=request;this.task=task;this.readback=readback;this.display=display;this.created=created;
            this.framework=framework;this.listener=listener;this.connection=connection;this.screenLease=screenLease;
            this.displayId=displayId;this.fullUid=fullUid;this.peerPid=peerPid;this.leaseDeadline=leaseDeadline;
            this.requestDeadline=requestDeadline;this.policyChecked=policyChecked;this.general=general;
            this.active=active;this.closing=closing;this.cleanup=cleanup;this.retired=retired;
        }
    }

    private final Thread thread;
    private final State original;
    private final long prepared,windowDeadline,deadline;
    private InputChannelIsolation.Census callback;
    private GeneralAppBackChannels.Match originalChannels;
    private long lastChannelOrdinal=-1;
    private long checks,lastChecked=-1;

    private GeneralAppBackPreparation(Object request,State state,long prepared,long windowDeadline,long now)
            throws BrokerProtocol.Refusal{
        need(request!=null&&state!=null&&state.request==request&&state.task!=null&&state.readback!=null
                &&state.display!=null&&state.created==state.display&&state.framework!=null&&state.listener!=null
                &&state.connection!=null&&state.screenLease!=null&&state.displayId>1&&state.fullUid>=10000
                &&state.peerPid>0&&prepared>=0&&prepared<=Long.MAX_VALUE-MAX_AGE_MS,
                "GENERAL_BACK_PREPARATION_IDENTITY_REQUIRED");
        thread=Thread.currentThread();original=state;this.prepared=prepared;this.windowDeadline=windowDeadline;
        deadline=Math.min(prepared+MAX_AGE_MS,Math.min(windowDeadline,
                Math.min(state.leaseDeadline,state.requestDeadline)));
        requireCurrent(state,now);
    }

    /** Called after, and only after, the original complete broker guard and both
     * live task/AX/geometry reads. This factory itself grants no input authority. */
    static GeneralAppBackPreparation afterCompleteRead(Object request,State state,long prepared,long windowDeadline,long now)
            throws BrokerProtocol.Refusal{
        return new GeneralAppBackPreparation(request,state,prepared,windowDeadline,now);
    }

    void requireCurrent(State state,long now)throws BrokerProtocol.Refusal{
        need(Thread.currentThread()==thread,"GENERAL_BACK_PREPARATION_THREAD_CHANGED");
        need(state!=null&&state.request==original.request&&state.task==original.task&&state.readback==original.readback
                &&state.display==original.display&&state.created==original.created&&state.display==state.created
                &&state.framework==original.framework&&state.listener==original.listener&&state.connection==original.connection
                &&state.screenLease==original.screenLease&&state.displayId==original.displayId&&state.fullUid==original.fullUid
                &&state.peerPid==original.peerPid&&state.leaseDeadline==original.leaseDeadline
                &&state.requestDeadline==original.requestDeadline,"GENERAL_BACK_PREPARATION_OWNER_CHANGED");
        need(state.general&&state.active&&!state.closing&&!state.cleanup&&!state.retired,
                "GENERAL_BACK_PREPARATION_RETIRED");
        need(now>=prepared&&now>=lastChecked&&now<deadline,
                "GENERAL_BACK_PREPARATION_STALE_OR_DEADLINE");
        need(state.policyChecked>=original.policyChecked&&state.policyChecked>=0&&state.policyChecked<=now
                &&now-state.policyChecked<=1500,"GENERAL_BACK_PREPARATION_POLICY_STALE");
        checks++;lastChecked=now;
    }

    void bindCallback(InputChannelIsolation.Census census,State state,long now)throws BrokerProtocol.Refusal{
        requireCurrent(state,now);
        need(callback==null&&census!=null&&census.frameworkCallbackReverseZ
                &&census.receivedElapsedMs>=prepared&&census.completedElapsedMs>=census.receivedElapsedMs
                &&census.completedElapsedMs<=now,"GENERAL_BACK_PREPARATION_NEW_CALLBACK_REQUIRED");
        callback=census;
        requireCensus(census,state,now);
    }

    void requireCensus(InputChannelIsolation.Census census,State state,long now)throws BrokerProtocol.Refusal{
        requireCurrent(state,now);
        need(census!=null&&callback==census&&now>=census.completedElapsedMs
                &&now-census.receivedElapsedMs<=InputChannelIsolation.MAX_CALLBACK_AGE_MS,
                "GENERAL_BACK_PREPARATION_CALLBACK_CHANGED_OR_STALE");
    }

    /** Only the typed General BACK reader may use a newer complete callback.
     * The original callback is still age-checked; no preparation/window/request
     * deadline is renewed by a later framework notification. */
    void bindChannels(GeneralAppBackChannels.Match channels,State state,long now)throws BrokerProtocol.Refusal{
        need(originalChannels==null&&channels!=null&&channels.expected.owned.displayId==original.displayId
                &&channels.expected.target.fullUid==original.fullUid&&channels.checked>=prepared,
                "GENERAL_BACK_PREPARATION_CHANNEL_BINDING_REQUIRED");
        bindCallback(channels.census,state,now);originalChannels=channels;lastChannelOrdinal=channels.census.ordinal;
    }
    void requireChannels(GeneralAppBackChannels.Match channels,State state,long now)throws BrokerProtocol.Refusal{
        requireCensus(callback,state,now);
        need(originalChannels!=null&&channels!=null&&channels.census.ordinal>=lastChannelOrdinal
                &&channels.census.receivedElapsedMs>=prepared&&now>=channels.census.completedElapsedMs
                &&now-channels.census.receivedElapsedMs<=InputChannelIsolation.MAX_CALLBACK_AGE_MS,
                "GENERAL_BACK_PREPARATION_CHANNEL_CALLBACK_CHANGED_OR_STALE");
        GeneralAppBackChannels.requireSameOwned(originalChannels,channels);lastChannelOrdinal=channels.census.ordinal;
    }
    long inputDeadline(){return deadline;}

    Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.general-app-back-prepared-read.v1");
        out.put("completed_full_guard_elapsed_ms",prepared);out.put("fixed_deadline_elapsed_ms",deadline);
        out.put("original_request_deadline_elapsed_ms",original.requestDeadline);
        out.put("original_lease_deadline_elapsed_ms",original.leaseDeadline);
        out.put("original_window_deadline_elapsed_ms",windowDeadline);out.put("maximum_prepared_age_ms",MAX_AGE_MS);
        out.put("current_checks",checks);out.put("last_checked_elapsed_ms",lastChecked);
        out.put("callback_bound",callback!=null);out.put("callback_ordinal",callback==null?null:callback.ordinal);
        out.put("callback_received_elapsed_ms",callback==null?null:callback.receivedElapsedMs);
        out.put("callback_completed_elapsed_ms",callback==null?null:callback.completedElapsedMs);
        out.put("typed_channel_continuity_bound",originalChannels!=null);
        out.put("last_channel_callback_ordinal",lastChannelOrdinal<0?null:lastChannelOrdinal);
        out.put("deadline_extended",false);out.put("register_cache_is_callback",false);
        out.put("serialized_evidence_is_authority",false);out.put("grants_dispatch",false);
        return Collections.unmodifiableMap(out);
    }
    private static void need(boolean condition,String code)throws BrokerProtocol.Refusal{
        GeneralAppBackRequest.need(condition,code);
    }
}
