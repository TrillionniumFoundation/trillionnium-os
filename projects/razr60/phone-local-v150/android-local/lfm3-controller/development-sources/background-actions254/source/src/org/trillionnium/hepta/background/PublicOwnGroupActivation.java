package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One startup activation for an actual newly created public display.
 * The Android port retains the real create-returned handle and original guards.
 * A wake is admitted only when that handle is the entire nonphysical power group.
 * An already-ON shared group needs no activation; its original lease policy remains.
 * No serialized receipt, same UID/name, or member count grants peer ownership. */
final class PublicOwnGroupActivation {
    static final String SCHEMA="hepta.public-own-group.activation.v1";
    static final int UNKNOWN=0,OFF=1,ON=2;
    static final long MAX_INITIAL_MS=5000,MAX_LIFETIME_MS=600000,MAX_CENSUS_AGE_MS=100;
    interface Clock { long elapsed();long uptime();void pause(long millis)throws Exception; }
    interface Port {
        void requireOriginalGuards()throws Exception;
        Census readCensus()throws Exception;
        void wakeCreatedDisplay(Call call)throws Exception;
    }
    interface Journal {
        boolean claim(Binding binding,Census before)throws Exception;
        void attempt(Binding binding,Census before)throws Exception;
        void finish(Result result)throws Exception;
    }
    static final class Record {
        final int id,group,type,uid,flags,removeMode,state;
        final String unique,name,ownerPackage;
        Record(int id,int group,int type,int uid,int flags,int removeMode,int state,String unique,String name,String ownerPackage){
            this.id=id;this.group=group;this.type=type;this.uid=uid;this.flags=flags;this.removeMode=removeMode;
            this.state=state;this.unique=unique;this.name=name;this.ownerPackage=ownerPackage;
        }
        boolean same(Record o){return o!=null&&id==o.id&&group==o.group&&type==o.type&&uid==o.uid&&flags==o.flags
                &&removeMode==o.removeMode&&equal(unique,o.unique)&&equal(name,o.name)&&equal(ownerPackage,o.ownerPackage);}
        Map<String,Object> evidence(){Map<String,Object> o=new LinkedHashMap<String,Object>();
            o.put("display_id",id);o.put("group_id",group);o.put("type",type);o.put("owner_uid",uid);o.put("flags",flags);
            o.put("remove_mode",removeMode);o.put("state",state);o.put("unique_id",unique);o.put("name",name);o.put("owner_package",ownerPackage);return o;}
    }
    /** Constructed only from direct framework reads with original Readback validation.
     * The core does not deserialize or accept an App-provided policy receipt. */
    static final class Census {
        final long begin,end,policyBegin,policyEnd;
        final String scopeSha256,policySha256;
        private final int[] before,after;
        private final Record[] records;
        Census(long begin,long end,int[] before,int[] after,Record[] records,String scope,String policy,long policyBegin,long policyEnd){
            this.begin=begin;this.end=end;this.before=before==null?null:before.clone();this.after=after==null?null:after.clone();
            this.records=records==null?null:records.clone();scopeSha256=scope;policySha256=policy;this.policyBegin=policyBegin;this.policyEnd=policyEnd;
        }
        Record[] records(){return records==null?null:records.clone();}
        Map<String,Object> evidence(){Map<String,Object> o=new LinkedHashMap<String,Object>();o.put("started_elapsed_ms",begin);o.put("ended_elapsed_ms",end);
            o.put("ids_before",ints(before));o.put("ids_after",ints(after));List<Object> rows=new ArrayList<Object>();
            if(records!=null)for(Record r:records)rows.add(r==null?null:r.evidence());o.put("displays",rows);
            o.put("scope_sha256",scopeSha256);o.put("policy_readback_sha256",policySha256);o.put("policy_started_elapsed_ms",policyBegin);o.put("policy_ended_elapsed_ms",policyEnd);return o;}
    }
    static final class Binding {
        final String task,generation,scopeSha256,ownerSha256;
        final int appUid,bootCount,targetId;
        final long expires,initialDeadline;
        final Record target;
        Binding(String task,String generation,String scope,String owner,int uid,int boot,Record target,long expires,long initialDeadline)throws IOException{
            need(task!=null&&task.matches("[0-9a-f]{32}")&&uuid(generation)&&hash(scope)&&hash(owner)
                    &&uid>=10000&&uid<90000&&boot>=0,"PUBLIC_ACTIVATION_SCOPE_INVALID");
            need(target!=null&&target.id>1&&target.type==5&&target.uid==0&&target.group>0&&target.flags==7040&&target.removeMode==1
                    &&"com.android.shell".equals(target.ownerPackage)&&("hepta-bg-"+generation).equals(target.name)
                    &&text(target.unique,512)&&target.unique.contains(generation),"PUBLIC_ACTIVATION_CREATED_IDENTITY_INVALID");
            this.task=task;this.generation=generation;scopeSha256=scope;ownerSha256=owner;appUid=uid;bootCount=boot;
            this.target=target;targetId=target.id;this.expires=expires;this.initialDeadline=initialDeadline;
        }
        Map<String,Object> evidence(){Map<String,Object> o=new LinkedHashMap<String,Object>();o.put("schema",SCHEMA);o.put("task_id",task);
            o.put("generation",generation);o.put("scope_sha256",scopeSha256);o.put("owner_sha256",ownerSha256);o.put("app_uid",appUid);
            o.put("boot_count",bootCount);o.put("created_display",target.evidence());o.put("expires_elapsed_ms",expires);
            o.put("initialization_deadline_elapsed_ms",initialDeadline);o.put("ownership_basis","actual_create_returned_handle_only");
            o.put("peer_display_authority",false);o.put("physical_display_authority",false);o.put("cleanup_authority",false);
            o.put("lease_renewal_authority",false);o.put("requires_original_on_and_held_lease",true);return o;}
    }
    static final class Call {
        final Binding binding;final Census before;final long uptime;
        private Call(Binding binding,Census before,long uptime){this.binding=binding;this.before=before;this.uptime=uptime;}
    }
    static final class Result {
        final Binding binding;final Census first,lastBeforeCall,after;
        final boolean attemptRecorded,wakeRequested,wakeReturned;
        final String outcome,error;final int unknownReads;
        Result(Binding b,Census first,Census before,Census after,boolean recorded,boolean requested,boolean returned,String outcome,String error,int reads){
            binding=b;this.first=first;lastBeforeCall=before;this.after=after;attemptRecorded=recorded;wakeRequested=requested;wakeReturned=returned;
            this.outcome=outcome;this.error=error;unknownReads=reads;
        }
        Map<String,Object> evidence(){Map<String,Object> o=binding.evidence();o.put("outcome",outcome);o.put("error",error);
            o.put("durable_attempt_recorded",attemptRecorded);o.put("core_wake_requested",wakeRequested);o.put("scoped_wake_returned",wakeReturned);
            o.put("initial_unknown_reads",unknownReads);o.put("first",first==null?null:first.evidence());
            o.put("before_call",lastBeforeCall==null?null:lastBeforeCall.evidence());o.put("after",after==null?null:after.evidence());
            o.put("original_lease_verified",false);o.put("business_success",false);o.put("resource_absence_proven",false);return o;}
    }

    private final Port port;private final Clock clock;private final Journal journal;private final Binding binding;
    private boolean entered;private long lastElapsed=-1,lastUptime=-1;
    PublicOwnGroupActivation(Port port,Clock clock,Journal journal,Binding binding)throws IOException{
        need(port!=null&&clock!=null&&journal!=null&&binding!=null,"PUBLIC_ACTIVATION_DEPENDENCY_MISSING");
        this.port=port;this.clock=clock;this.journal=journal;this.binding=binding;
    }
    synchronized Result activate()throws Exception{
        need(!entered,"PUBLIC_ACTIVATION_ALREADY_ATTEMPTED");entered=true;
        long start=now();need(binding.initialDeadline-start<=MAX_INITIAL_MS,"PUBLIC_ACTIVATION_INITIAL_BUDGET_INVALID");
        Census first=read(),before=null,after=null;need(journal.claim(binding,first),"PUBLIC_ACTIVATION_PRIOR_CLAIM");
        boolean recorded=false,requested=false,returned=false,finishEntered=false;int unknownReads=0;
        try{
            before=read();same(first,before);
            while(target(before).state==UNKNOWN){
                need(++unknownReads<=200,"PUBLIC_ACTIVATION_UNKNOWN_CENSUS_BOUND");
                long remaining=binding.initialDeadline-now();clock.pause(Math.min(25L,remaining));
                before=read();same(first,before);
            }
            int state=target(before).state;need(state==OFF||state==ON,"PUBLIC_ACTIVATION_INITIAL_STATE_REFUSED");
            String outcome="ALREADY_ON_AWAIT_ORIGINAL_LEASE";
            if(state==OFF){
                requireEntireGroupOwned(binding,before);
                journal.attempt(binding,before);recorded=true;
                // Fsync, a delayed guard, or a natural ON transition cannot reuse an old census.
                Census finalRead=read();same(first,finalRead);requireEntireGroupOwned(binding,finalRead);
                int latest=target(finalRead).state;need(latest==OFF||latest==ON,"PUBLIC_ACTIVATION_PRECALL_STATE_REFUSED");before=finalRead;
                if(latest==OFF){
                    long uptime=clock.uptime(),elapsed=now();need(uptime>=0&&uptime<=elapsed&&uptime>=lastUptime,"PUBLIC_ACTIVATION_UPTIME_INVALID");lastUptime=uptime;
                    validate(binding,finalRead,elapsed);requested=true;port.wakeCreatedDisplay(new Call(binding,finalRead,uptime));returned=true;
                    outcome="WAKE_RETURNED_AWAIT_ORIGINAL_LEASE";
                }else outcome="NATURAL_ON_AWAIT_ORIGINAL_LEASE";
            }
            after=read();same(first,after);need(target(after).state>=UNKNOWN&&target(after).state<=ON,"PUBLIC_ACTIVATION_AFTER_STATE_REFUSED");
            Result result=new Result(binding,first,before,after,recorded,requested,returned,outcome,null,unknownReads);
            finishEntered=true;journal.finish(result);return result;
        }catch(Exception failure){
            Result result=new Result(binding,first,before,after,recorded,requested,returned,
                    requested?"ACTIVATION_OUTCOME_REQUIRES_RECONCILIATION":"REFUSED_BEFORE_WAKE",
                    failure.getClass().getName()+": "+failure.getMessage(),unknownReads);
            if(!finishEntered)try{journal.finish(result);}catch(Exception recordFailure){failure.addSuppressed(recordFailure);}
            throw failure;
        }
    }
    private long now()throws IOException{long n=clock.elapsed();need(n>=0&&n>=lastElapsed,"PUBLIC_ACTIVATION_CLOCK_REVERSED");lastElapsed=n;
        need(n<binding.initialDeadline&&binding.initialDeadline<=binding.expires&&binding.expires-n>0
                &&binding.expires-n<=MAX_LIFETIME_MS,"PUBLIC_ACTIVATION_ORIGINAL_DEADLINE_EXPIRED");return n;}
    private Census read()throws Exception{long requested=now();port.requireOriginalGuards();Census c=port.readCensus();long n=now();
        validate(binding,c,n);need(c.begin>=requested,"PUBLIC_ACTIVATION_CACHED_CENSUS");return c;}
    private Record target(Census c)throws IOException{return target(binding,c);}
    /** Preserve the ordinary already-ON path without new files or a new power API.
     * This is only an observation; the caller still acquires the original strict ON lease. */
    static boolean observedOnWithoutActivation(Binding b,Census c,long now)throws IOException{
        need(now>=0&&now<b.initialDeadline&&b.initialDeadline-now<=MAX_INITIAL_MS&&b.initialDeadline<=b.expires
                &&b.expires-now>0&&b.expires-now<=MAX_LIFETIME_MS,"PUBLIC_ACTIVATION_ORIGINAL_DEADLINE_EXPIRED");
        validate(b,c,now);return target(b,c).state==ON;
    }
    static Record target(Binding b,Census c)throws IOException{if(c!=null&&c.records!=null)for(Record r:c.records)if(r!=null&&r.id==b.targetId)return r;
        throw new IOException("PUBLIC_ACTIVATION_TARGET_ABSENT");}
    /** Called again by the real Android API adapter immediately before invoking wakeUp. */
    static void requireCall(Binding b,Call call,Census current,long now,long uptime)throws IOException{
        need(call!=null&&call.binding==b&&call.uptime>=0&&call.uptime<=uptime&&now<b.initialDeadline,"PUBLIC_ACTIVATION_CALL_BINDING_CHANGED");
        validate(b,current,now);same(call.before,current);requireEntireGroupOwned(b,current);
        need(target(b,current).state==OFF||target(b,current).state==ON,"PUBLIC_ACTIVATION_CALL_STATE_REFUSED");
    }
    static void validate(Binding b,Census c,long now)throws IOException{
        need(c!=null&&c.begin>=0&&c.begin<=c.end&&c.end<=now&&now-c.begin<=MAX_CENSUS_AGE_MS
                &&c.policyBegin>=c.begin&&c.policyEnd>=c.policyBegin&&c.policyEnd<=c.end
                &&b.scopeSha256.equals(c.scopeSha256)&&hash(c.policySha256),"PUBLIC_ACTIVATION_FRESH_POLICY_CENSUS_REQUIRED");
        need(c.before!=null&&c.after!=null&&c.records!=null&&c.records.length>=3&&c.records.length<=32
                &&c.before.length==c.records.length&&c.after.length==c.records.length,"PUBLIC_ACTIVATION_COMPLETE_CENSUS_REQUIRED");
        int[] a=c.before.clone(),z=c.after.clone();Arrays.sort(a);Arrays.sort(z);need(Arrays.equals(a,z),"PUBLIC_ACTIVATION_CENSUS_CHANGED");
        Set<Integer> ids=new HashSet<Integer>();Set<String> uniques=new HashSet<String>();boolean main=false,cover=false;
        for(Record r:c.records){need(r!=null&&r.id>=0&&r.group>=0&&r.uid>=0&&text(r.unique,512)&&text(r.name,256)
                    &&ids.add(r.id)&&uniques.add(r.unique)&&Arrays.binarySearch(a,r.id)>=0,"PUBLIC_ACTIVATION_UNKNOWN_DISPLAY");
            if(r.id<=1){need(r.type==1&&r.group!=b.target.group,"PUBLIC_ACTIVATION_PHYSICAL_GROUP_REFUSED");if(r.id==0)main=true;else cover=true;}
            else need(r.type==5&&text(r.ownerPackage,256),"PUBLIC_ACTIVATION_UNREVIEWED_DISPLAY_TYPE");
        }
        need(main&&cover&&ids.size()==a.length&&b.target.same(target(b,c)),"PUBLIC_ACTIVATION_CREATED_HANDLE_IDENTITY_CHANGED");
    }
    static void requireEntireGroupOwned(Binding b,Census c)throws IOException{
        int count=0;for(Record r:c.records)if(r.group==b.target.group){
            need(r.id==b.targetId&&b.target.same(r),"PUBLIC_ACTIVATION_UNOWNED_GROUP_PEER");count++;
        }
        need(count==1,"PUBLIC_ACTIVATION_WHOLE_GROUP_OWNERSHIP_REQUIRED");
    }
    static void same(Census a,Census b)throws IOException{
        need(a!=null&&b!=null&&a.records!=null&&b.records!=null&&a.records.length==b.records.length,"PUBLIC_ACTIVATION_MEMBERSHIP_CHANGED");
        Map<Integer,Record> old=new HashMap<Integer,Record>();for(Record r:a.records)need(r!=null&&old.put(r.id,r)==null,"PUBLIC_ACTIVATION_DUPLICATE_IDENTITY");
        for(Record r:b.records)need(r!=null&&r.same(old.get(r.id)),"PUBLIC_ACTIVATION_DISPLAY_IDENTITY_CHANGED");
    }
    private static List<Integer> ints(int[] values){if(values==null)return null;List<Integer> out=new ArrayList<Integer>();for(int value:values)out.add(value);return Collections.unmodifiableList(out);}
    private static boolean text(String s,int max){return s!=null&&!s.isEmpty()&&s.length()<=max;}
    private static boolean uuid(String s){return s!=null&&s.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");}
    private static boolean hash(String s){return s!=null&&s.matches("[0-9a-f]{64}");}
    private static boolean equal(Object a,Object b){return a==null?b==null:a.equals(b);}
    private static void need(boolean b,String message)throws IOException{if(!b)throw new IOException(message);}
}
