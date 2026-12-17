package org.trillionnium.hepta.background;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

/** Bounded memory-only copied facts. No Android queries, callbacks, actions,
 * scheduling, waiting, authority, or changes to a producer's control result. */
public final class GeneralAppStartupTrace {
    public static final String SCHEMA="hepta.general-app-startup-trace.v1";
    public static final int CAPACITY=64;
    private final Object owner;
    private final String task,generation,ownerSha,targetSha,targetPackage,source;
    private final int display;
    private final long created,expires,started,startedUptime;
    private final ReentrantLock lock=new ReentrantLock();
    private final AtomicLong scopeRejected=new AtomicLong(),clockRejected=new AtomicLong(),
            staleEventRejected=new AtomicLong(),busyDropped=new AtomicLong(),closedDropped=new AtomicLong();
    private final AtomicReference<Close> closed=new AtomicReference<Close>();
    private final Channel sdk=new Channel(),screen=new Channel(),census=new Channel();
    private long lastElapsed,lastUptime;
    private static final class Channel {
        final ArrayDeque<Map<String,Object>> rows=new ArrayDeque<Map<String,Object>>();
        Map<String,Object> first;long accepted,evicted;
    }
    private static final class Close {
        final String reason;final long elapsed;
        Close(String reason,long elapsed){this.reason=reason;this.elapsed=elapsed;}
    }
    public GeneralAppStartupTrace(Object owner,String task,String generation,String ownerSha,
            String targetSha,String targetPackage,int display,long created,long expires,
            long started,long startedUptime,String source){
        if(owner==null||task==null||!task.matches("[0-9a-f]{32}")||generation==null
                ||!generation.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                ||!hash(ownerSha)||!hash(targetSha)||targetPackage==null||targetPackage.isEmpty()
                ||targetPackage.length()>255||display<=1||created<0||started<created
                ||expires<=started||expires-created>600000L||expires-created<=0
                ||!("app".equals(source)||"broker".equals(source))
                ||("app".equals(source)?startedUptime<0||startedUptime>started:startedUptime!=-1))
            throw new IllegalArgumentException("startup diagnostic binding invalid");
        this.owner=owner;this.task=task;this.generation=generation;this.ownerSha=ownerSha;
        this.targetSha=targetSha;this.targetPackage=targetPackage;this.display=display;
        this.created=created;this.expires=expires;this.started=started;
        this.startedUptime=startedUptime;this.source=source;lastElapsed=started;lastUptime=startedUptime;
    }
    private static boolean hash(String v){return v!=null&&v.matches("[0-9a-f]{64}");}
    private static void count(AtomicLong n){for(;;){long v=n.get();if(v==Long.MAX_VALUE||n.compareAndSet(v,v+1))return;}}
    private boolean scope(Object actual,String task,String generation,int display){
        if(actual==owner&&this.task.equals(task)&&this.generation.equals(generation)&&this.display==display)return true;
        count(scopeRejected);return false;
    }
    private boolean enter(Object actual,String task,String generation,int display,long elapsed,long uptime){
        if(!scope(actual,task,generation,display))return false;
        if(closed.get()!=null){count(closedDropped);return false;}
        if(!lock.tryLock()){count(busyDropped);return false;}
        if(closed.get()!=null){lock.unlock();count(closedDropped);return false;}
        if(elapsed<started||elapsed>=expires||elapsed<lastElapsed
                ||(uptime!=-1&&(uptime<startedUptime||uptime<lastUptime||uptime>elapsed))){
            lock.unlock();count(clockRejected);return false;
        }
        lastElapsed=elapsed;if(uptime!=-1)lastUptime=uptime;return true;
    }
    private static void append(Channel channel,Map<String,Object> row){
        Map<String,Object> immutable=Collections.unmodifiableMap(row);
        if(channel.first==null)channel.first=immutable;
        if(channel.rows.size()==CAPACITY){channel.rows.removeFirst();if(channel.evicted<Long.MAX_VALUE)channel.evicted++;}
        channel.rows.addLast(immutable);if(channel.accepted<Long.MAX_VALUE)channel.accepted++;
    }
    public void sdkEvent(Object actual,String task,String generation,int display,int window,int eventType,
            String packageName,long eventUptime,long elapsed,long receivedUptime){
        if(!"app".equals(source)||!enter(actual,task,generation,display,elapsed,receivedUptime))return;
        try{
            if(eventUptime<startedUptime||eventUptime>receivedUptime){count(staleEventRejected);return;}
            Map<String,Object> row=new LinkedHashMap<String,Object>();
            row.put("received_elapsed_ms",elapsed);row.put("received_uptime_ms",receivedUptime);
            row.put("event_uptime_ms",eventUptime);row.put("window_id",window);row.put("event_type",eventType);
            row.put("package_role",targetPackage.equals(packageName)?"TARGET":
                    ("com.android.permissioncontroller".equals(packageName)||"com.google.android.permissioncontroller".equals(packageName))?"PERMISSION_CONTROLLER":
                    packageName==null||packageName.isEmpty()?"UNKNOWN":"OTHER");
            append(sdk,row);
        }finally{lock.unlock();}
    }
    public void screenRead(Object actual,String generation,int display,long elapsed,
            String phase,int state,int group,int groupMembers,boolean originalHeldCheckPassed){
        if(!"broker".equals(source)||!("ACQUIRED".equals(phase)||"ACTIVE_READ".equals(phase))
                ||!enter(actual,task,generation,display,elapsed,-1))return;
        try{
            Map<String,Object> row=new LinkedHashMap<String,Object>();
            row.put("observed_elapsed_ms",elapsed);row.put("phase",phase);row.put("display_state",state);
            row.put("display_group_id",group);row.put("group_members",groupMembers);
            row.put("original_held_check_passed_before_record",originalHeldCheckPassed);
            row.put("fresh_read_reused_as_authority",false);append(screen,row);
        }finally{lock.unlock();}
    }
    public void taskCensus(Object actual,String task,String generation,int display,long elapsed,
            int locationCount,int rootCount,int leafCount,boolean targetIdentityChecked){
        if(!"broker".equals(source)||!enter(actual,task,generation,display,elapsed,-1))return;
        try{
            Map<String,Object> row=new LinkedHashMap<String,Object>();
            row.put("observed_elapsed_ms",elapsed);row.put("location_count",locationCount);
            row.put("target_identity_checked",targetIdentityChecked);
            row.put("root_count",targetIdentityChecked?rootCount:null);
            row.put("leaf_count",targetIdentityChecked?leafCount:null);
            row.put("activity_lifecycle_observed",false);row.put("window_surface_observed",false);
            append(census,row);
        }finally{lock.unlock();}
    }
    public void finish(Object actual,String task,String generation,int display,long elapsed,String reason){
        if(!scope(actual,task,generation,display))return;
        if(!("INITIAL_WINDOW_FINISHED".equals(reason)||"RESOURCE_CLOSING".equals(reason)
                ||"FIRST_WINDOW_REQUEST".equals(reason)||"BROKER_CLEANUP_STARTED".equals(reason)))return;
        closed.compareAndSet(null,new Close(reason,elapsed));
    }
    private static Map<String,Object> channel(Channel value){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("accepted",value.accepted);
        out.put("evicted",value.evicted);out.put("first",value.first);
        out.put("last",Collections.unmodifiableList(new ArrayList<Map<String,Object>>(value.rows)));
        return Collections.unmodifiableMap(out);
    }
    public Map<String,Object> evidence(Object actual,String task,String generation,int display){
        if(!scope(actual,task,generation,display))return Collections.emptyMap();
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",SCHEMA);out.put("source",source);out.put("task_id",this.task);
        out.put("generation",this.generation);out.put("owner_sha256",ownerSha);out.put("target_sha256",targetSha);
        out.put("display_id",this.display);out.put("created_elapsed_ms",created);out.put("expires_elapsed_ms",expires);
        out.put("started_elapsed_ms",started);out.put("started_uptime_ms",startedUptime<0?null:startedUptime);
        out.put("capacity_per_channel",CAPACITY);out.put("scope_rejected",scopeRejected.get());
        out.put("clock_rejected",clockRejected.get());out.put("event_time_rejected",staleEventRejected.get());
        out.put("lock_busy_dropped",busyDropped.get());out.put("after_close_dropped",closedDropped.get());
        Close end=closed.get();out.put("closed",end!=null);out.put("closed_reason",end==null?null:end.reason);
        out.put("closed_elapsed_ms",end==null?null:end.elapsed);
        out.put("closed_clock_valid",end==null?null:end.elapsed>=started&&end.elapsed<expires);
        boolean available=lock.tryLock();out.put("copied_rows_available",available);
        if(available)try{out.put("sdk_events",channel(sdk));out.put("screen_reads",channel(screen));out.put("task_censuses",channel(census));}
        finally{lock.unlock();}
        out.put("diagnostic_only",true);out.put("new_framework_queries",false);out.put("raw_text_recorded",false);
        out.put("grants_input_or_cleanup_authority",false);out.put("business_success_claimed",false);
        return Collections.unmodifiableMap(out);
    }
}
