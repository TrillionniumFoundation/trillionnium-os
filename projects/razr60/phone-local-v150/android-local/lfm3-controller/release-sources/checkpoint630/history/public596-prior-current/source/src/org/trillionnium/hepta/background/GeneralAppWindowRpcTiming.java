package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/** Bounded diagnostic only. No I/O, framework objects, authority or deadline decisions. */
final class GeneralAppWindowRpcTiming {
    static final int ENTRY_GUARD=0,OWNED_WINDOW=1,FINAL_GUARD=2,GUARD_POLICY=3,
            GUARD_INSTALLATION=4,GUARD_DISPLAY=5,RESPONSE_HISTORY=6,
            RESPONSE_FRAMEWORK=7,RESPONSE_FIELDS=8,RESPONSE_WRITE=9;
    private static final String[] NAMES={"entry_guard","owned_window","final_guard","guard_policy",
            "guard_installation","guard_display","response_history","response_framework",
            "response_fields_and_serialization","response_write"};
    private static final int CAPACITY=8,COLUMNS=6;
    private final LongSupplier clock;
    private final Sample[] recent=new Sample[CAPACITY];
    private final long[][] totals=rows();
    private long completed,unavailable;
    private boolean clockValid=true;
    private Sample current;
    private static final class Sample {
        final Thread owner=Thread.currentThread();
        final String requestId;
        final long originalDeadline,started;
        final long[][] stages=rows();
        long finished;
        boolean written,clockValid=true;
        Sample(String id,long deadline,long at){requestId=id;originalDeadline=deadline;started=at;clockValid=at>=0;}
    }
    private static long[][] rows(){
        long[][] result=new long[NAMES.length][COLUMNS];
        for(long[] row:result){row[4]=-1;row[5]=-1;}
        return result;
    }
    GeneralAppWindowRpcTiming(LongSupplier clock){this.clock=clock;}
    synchronized void beginRequest(String id,long originalDeadline){
        try{
            if(current!=null||id==null||id.length()>64){unavailable++;return;}
            current=new Sample(id,originalDeadline,clock.getAsLong());
        }catch(Throwable ignored){unavailable++;clockValid=false;}
    }
    synchronized long beginStage(int stage){
        try{
            if(current==null||current.owner!=Thread.currentThread()||stage<0||stage>=NAMES.length)return -1;
            long now=clock.getAsLong();long[] row=current.stages[stage];row[0]++;
            if(now<current.started){current.clockValid=false;return -1;}
            if(row[4]<0)row[4]=now;
            return now;
        }catch(Throwable ignored){unavailable++;if(current!=null)current.clockValid=false;return -1;}
    }
    synchronized void endStage(int stage,long began,boolean returned){
        try{
            if(current==null||current.owner!=Thread.currentThread()||stage<0||stage>=NAMES.length)return;
            long[] row=current.stages[stage];if(returned)row[1]++;
            long now=clock.getAsLong();
            if(began<current.started||began<0||now<began||row[2]>Long.MAX_VALUE-(now-began)){
                current.clockValid=false;return;
            }
            long elapsed=now-began;row[2]+=elapsed;row[3]=Math.max(row[3],elapsed);row[5]=now;
        }catch(Throwable ignored){unavailable++;if(current!=null)current.clockValid=false;}
    }
    /** Called only in the original connection finally, after its response-write attempt. */
    synchronized void finishRequest(boolean responseWritten){
        try{
            if(current==null||current.owner!=Thread.currentThread())return;
            Sample value=current;current=null;value.finished=clock.getAsLong();value.written=responseWritten;
            if(value.finished<value.started)value.clockValid=false;
            for(int stage=0;stage<NAMES.length;stage++){
                long[] from=value.stages[stage],to=totals[stage];
                for(int column=0;column<3;column++){
                    if(from[column]>Long.MAX_VALUE-to[column]){value.clockValid=false;unavailable++;}
                    else to[column]+=from[column];
                }
                to[3]=Math.max(to[3],from[3]);
                if(to[4]<0&&from[4]>=0)to[4]=from[4];
                if(from[5]>=0)to[5]=from[5];
            }
            if(!value.clockValid)clockValid=false;
            recent[(int)(completed%CAPACITY)]=value;completed++;
        }catch(Throwable ignored){current=null;unavailable++;clockValid=false;}
    }
    private static List<List<Long>> table(long[][] rows){
        List<List<Long>> result=new ArrayList<List<Long>>();
        for(long[] row:rows){List<Long> copy=new ArrayList<Long>();for(long value:row)copy.add(value);result.add(copy);}
        return result;
    }
    /** Terminal-only projection; incomplete/current requests are never published as completed. */
    synchronized Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.general-app-window-rpc-timing.v1");out.put("read_only",true);
        out.put("grants_action_authority",false);out.put("changes_deadlines",false);
        out.put("nested_stages",true);out.put("completed_requests",completed);
        out.put("sample_capacity",CAPACITY);out.put("earlier_samples_omitted",Math.max(0,completed-CAPACITY));
        out.put("active_sample_pending",current!=null);out.put("diagnostic_unavailable",unavailable);
        out.put("clock_valid",clockValid);
        out.put("stage_names",new ArrayList<String>(Arrays.asList(NAMES)));
        out.put("stage_columns",Arrays.asList("calls","returned","elapsed_total_ms","elapsed_max_ms",
                "first_started_elapsed_ms","last_finished_elapsed_ms"));
        out.put("totals",table(totals));List<Map<String,Object>> samples=new ArrayList<Map<String,Object>>();
        long first=Math.max(0,completed-CAPACITY);
        for(long i=first;i<completed;i++){
            Sample s=recent[(int)(i%CAPACITY)];Map<String,Object> sample=new LinkedHashMap<String,Object>();
            sample.put("request_id",s.requestId);sample.put("original_request_deadline_elapsed_ms",s.originalDeadline);
            sample.put("started_elapsed_ms",s.started);sample.put("finished_elapsed_ms",s.finished);
            sample.put("response_written",s.written);sample.put("clock_valid",s.clockValid);
            sample.put("stages",table(s.stages));samples.add(sample);
        }
        out.put("samples",samples);return out;
    }
}
