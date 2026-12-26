package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.local.GeneralAppObservation.GraphCachePort;
import org.trillionnium.hepta.local.GeneralAppObservation.GraphReadRecovery;
import org.trillionnium.hepta.local.GeneralAppObservation.MissingGraphChild;
import org.trillionnium.hepta.local.GeneralAppObservation.StaleFrame;

/** Actual production recovery and settle loop, with deterministic boundary ports.
 * No Android service/node implementation is stubbed or invoked on this HOST. */
public final class NullChildRecoveryHost {
    interface Work { void run() throws Exception; }
    static final JSONArray CASES=new JSONArray();static int checks;
    static void yes(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
    static void test(String name,Work work)throws Exception{int before=checks;work.run();CASES.put(new JSONObject()
            .put("name",name).put("passed",true).put("checks",checks-before));}
    static Exception fails(Work work,String code)throws Exception{
        try{work.run();}catch(Exception x){yes(code.equals(x.getMessage()),"expected "+code+", got "+x);return x;}
        throw new AssertionError("failure required: "+code);
    }
    static MissingGraphChild missing(long at,String path,int index){return new MissingGraphChild(path,index,4,9,21,7,91,at);}
    static StaleFrame failed(MissingGraphChild value,boolean flag)throws Exception{
        Constructor<StaleFrame> c=StaleFrame.class.getDeclaredConstructor(String.class,boolean.class,boolean.class,
                boolean.class,boolean.class,boolean.class);c.setAccessible(true);
        StaleFrame x=c.newInstance("GENERAL_APP_CHILD_UNAVAILABLE",false,false,false,false,flag);
        Field f=StaleFrame.class.getDeclaredField("missingChild");f.setAccessible(true);f.set(x,value);return x;
    }
    static final class Port implements GraphCachePort {
        long at=1100;int api=34,current,owned,clears,denyAt;boolean owner=true,result=true,throwApi;
        long clearAdvance;long[] clock;int clockIndex;
        public long now(){return clock==null?at:clock[Math.min(clockIndex++,clock.length-1)];}
        public int sdk(){return api;}
        public void requireCurrent()throws Exception{current++;if(current==denyAt)throw new IllegalStateException("REVOKED");}
        public void requireOwnedRoot(MissingGraphChild d)throws Exception{owned++;if(!owner)throw new IllegalStateException("FOREIGN_ROOT");}
        public boolean clearOwnedSubtree(){clears++;at+=clearAdvance;if(throwApi)throw new IllegalStateException("sensitive-node-text-must-not-be-recorded");return result;}
    }
    static final class Token implements AutoCloseable {int closed;public void close(){closed++;}}
    static final class Reader implements GeneralAppObservation.Readiness<Token> {
        final Port port=new Port();final GraphReadRecovery recovery;final int failures;
        final List<Boolean> modes=new ArrayList<>();int reads,pauses,rejected;long slept;boolean privateFlag=true;
        Token returned;Reader(int failures,long deadline,int api){this.failures=failures;port.at=1000;port.api=api;recovery=new GraphReadRecovery(1000,deadline);}
        public long now(){return port.at;}
        public void requireCurrent(){if(port.denyAt<0)throw new IllegalStateException("REVOKED");}
        public Token read()throws Exception{
            reads++;modes.add(recovery.noPrefetch(port.api));
            if(reads<=failures){StaleFrame x=failed(missing(port.at,"0/1",reads%4),privateFlag);recovery.rejected(x,port);throw x;}
            recovery.completed();returned=new Token();return returned;
        }
        public void rejected(StaleFrame x,int count){rejected=count;}
        public void pause(long millis){pauses++;slept+=millis;port.at+=millis;}
    }
    static void boundaries()throws Exception{
        test("real_private_null_child_once",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();
            r.rejected(failed(missing(1100,"0/2",3),true),p);JSONObject e=r.evidence();
            yes(p.clears==1&&p.owned==1&&p.current==3,"single owned API with live checks");
            yes(r.noPrefetch(33)&&r.noPrefetch(34)&&!r.noPrefetch(32),"API-gated mode");
            yes(e.getInt("missing_child_reads")==1&&e.getInt("cache_invalidation_calls")==1,"counts");
            yes(e.getJSONObject("first_missing_child").getString("missing_path").equals("0/2/3"),"exact path");
            yes(e.getInt("complete_graph_reads")==0&&!e.getBoolean("grants_action_authority"),"no full graph or input inferred");
        });
        test("same_error_text_does_not_authorize_cache",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();
            r.rejected(new StaleFrame("GENERAL_APP_CHILD_UNAVAILABLE"),p);
            yes(p.current==0&&p.clears==0&&!r.noPrefetch(34),"text alone inert");yes(r.evidence().getInt("missing_child_reads")==0,"not a real missing child");
        });
        test("unmarked_diagnostic_does_not_authorize",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();
            r.rejected(failed(missing(1100,"0",0),false),p);yes(p.clears==0&&!r.noPrefetch(34),"private origin flag required");
        });
        test("flag_without_structural_failure_is_inert",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();r.rejected(failed(null,true),p);
            yes(p.clears==0&&r.evidence().getInt("missing_child_reads")==0,"exact diagnostic required");
        });
        test("other_exception_not_swallowed_or_counted",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();r.rejected(new java.io.IOException("GENERAL_APP_CHILD_UNAVAILABLE"),p);
            yes(p.clears==0&&r.evidence().getInt("missing_child_reads")==0,"exception type required");
        });
        test("second_missing_path_has_no_second_cache_call",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();
            r.rejected(failed(missing(1100,"0/2",3),true),p);p.at=1200;r.rejected(failed(missing(1200,"0/3",1),true),p);
            JSONObject e=r.evidence();yes(p.clears==1&&e.getInt("missing_child_reads")==2,"once budget");
            yes(e.getJSONObject("first_missing_child").getString("missing_path").equals("0/2/3"),"first retained");
            yes(e.getJSONObject("last_missing_child").getString("missing_path").equals("0/3/1"),"last exact and bounded");
        });
        test("false_cache_result_is_not_observation_success",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.result=false;r.rejected(failed(missing(1100,"0",1),true),p);
            yes(p.clears==1&&r.noPrefetch(34),"read strategy still explicit");
            yes(!r.evidence().getBoolean("cache_api_returned")&&r.evidence().getInt("complete_graph_reads")==0,"false is preserved");
        });
        test("cache_exception_is_bounded_diagnostic_not_success",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.throwApi=true;r.rejected(failed(missing(1100,"0",1),true),p);
            JSONObject e=r.evidence();yes(p.clears==1&&e.isNull("cache_api_returned"),"unknown return kept");
            yes(e.getString("cache_api_failure_class").equals("java.lang.IllegalStateException"),"exception class");
            yes(!e.toString().contains("sensitive-node-text")&&e.getInt("complete_graph_reads")==0,"no exception content or success");
        });
        for(final int api:new int[]{26,32})test("api_"+api+"_retains_original_calls",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.api=api;r.rejected(failed(missing(1100,"0",1),true),p);
            yes(p.clears==0&&p.owned==0&&!r.noPrefetch(api),"no new SDK calls");yes(!r.evidence().getBoolean("cache_api_supported"),"compatibility recorded");
        });
        test("one_second_reserve_boundary_preserved",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.at=9000;r.rejected(failed(missing(9000,"0",1),true),p);
            yes(p.clears==0&&!r.noPrefetch(34),"no cache call inside reserve");yes(r.evidence().getLong("original_deadline_elapsed_ms")==10000,"deadline unchanged");
        });
        test("before_reserve_can_recover_once",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.at=8999;r.rejected(failed(missing(8999,"0",1),true),p);yes(p.clears==1,"last admissible millisecond");
        });
        test("expired_capture_never_invalidates_cache",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.at=10001;r.rejected(failed(missing(10001,"0",1),true),p);yes(p.clears==0,"deadline hard boundary");
        });
        test("clock_before_origin_refused",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.at=999;
            fails(()->r.rejected(failed(missing(999,"0",1),true),p),"GENERAL_APP_OBSERVATION_CLOCK_CHANGED");yes(p.clears==0,"no cache effect");
        });
        test("future_missing_timestamp_refused",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();fails(()->r.rejected(failed(missing(1101,"0",1),true),p),"GENERAL_APP_OBSERVATION_CLOCK_CHANGED");yes(p.clears==0,"no cache effect");
        });
        test("clock_roll_back_between_checks_refused",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.clock=new long[]{1100,1099};
            fails(()->r.rejected(failed(missing(1100,"0",1),true),p),"GENERAL_APP_OBSERVATION_CLOCK_CHANGED");yes(p.clears==0,"pre-call monotonic check");
        });
        test("clock_roll_back_after_api_refused",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.clock=new long[]{1100,1101,1100};
            fails(()->r.rejected(failed(missing(1100,"0",1),true),p),"GENERAL_APP_OBSERVATION_CLOCK_CHANGED");yes(p.clears==1,"no repeated side effect");
        });
        for(final int at:new int[]{1,2,3})test("revocation_at_live_check_"+at+"_propagates",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.denyAt=at;
            fails(()->r.rejected(failed(missing(1100,"0",1),true),p),"REVOKED");yes(p.clears==(at==3?1:0),"revocation does not grant a read or retry");
            yes(r.evidence().getInt("complete_graph_reads")==0,"never complete");
        });
        test("foreign_root_refused_before_cache",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.owner=false;
            fails(()->r.rejected(failed(missing(1100,"0",1),true),p),"FOREIGN_ROOT");yes(p.clears==0,"no foreign cache action");
        });
        test("budget_expires_during_root_check",()->{
            GraphReadRecovery r=new GraphReadRecovery(1000,10000);Port p=new Port();p.clock=new long[]{1100,9000};r.rejected(failed(missing(1100,"0",1),true),p);
            yes(p.clears==0&&!r.noPrefetch(34),"reserve rechecked at dispatch");
        });
        test("diagnostic_has_only_fixed_structural_fields",()->{
            JSONObject d=missing(1100,"0/11/0",3).evidence();yes(d.length()==9,"bounded field set");
            for(String key:new String[]{"text","description","hint","owner","query","phone","node_id","action"})yes(!d.has(key),"no "+key);
            yes(d.getInt("window_id")==21&&d.getInt("display_id")==7&&d.getInt("task_id")==91,"window coordinates");
        });
        test("window_zero_remains_valid",()->{MissingGraphChild d=new MissingGraphChild("0",0,1,1,0,2,1,0);yes(d.window==0,"same original window domain");});
        test("diagnostic_bounds_fail_closed",()->{
            Object[][] invalid={{null,0,1,1,0,2,1,0L},{"0/x",0,1,1,0,2,1,0L},{"0",-1,1,1,0,2,1,0L},
                    {"0",1,1,1,0,2,1,0L},{"0",0,513,1,0,2,1,0L},{"0",0,1,0,0,2,1,0L},
                    {"0",0,1,513,0,2,1,0L},{"0",0,1,1,-1,2,1,0L},{"0",0,1,1,0,0,1,0L},
                    {"0",0,1,1,0,1,1,0L},{"0",0,1,1,0,2,0,0L},{"0",0,1,1,0,2,1,-1L}};
            for(final Object[] v:invalid)fails(()->new MissingGraphChild((String)v[0],(int)v[1],(int)v[2],(int)v[3],(int)v[4],(int)v[5],(int)v[6],(long)v[7]),"GENERAL_APP_MISSING_CHILD_DIAGNOSTIC_BOUND");
        });
    }
    static void settleCases()throws Exception{
        test("persistent_null_retains_exact_32_read_limit",()->{
            Reader x=new Reader(100,17000,34);fails(()->GeneralAppObservation.settleObservation(x,17000),"GENERAL_APP_CHILD_UNAVAILABLE");
            yes(x.reads==32&&x.rejected==32&&x.pauses==31&&x.slept==3875,"original 32 and 125ms");
            yes(x.port.clears==1&&x.returned==null,"one cache operation no observation");yes(!x.modes.get(0),"first read original mode");
            for(int i=1;i<x.modes.size();i++)yes(x.modes.get(i),"fresh zero-prefetch mode "+i);
            JSONObject e=x.recovery.evidence();yes(e.getInt("complete_graph_reads")==0&&e.getInt("missing_child_reads")==32,"all incomplete recorded");
        });
        test("one_null_then_full_read_uses_original_settler",()->{
            Reader x=new Reader(1,17000,34);Token t=GeneralAppObservation.settleObservation(x,17000);
            yes(x.reads==2&&x.pauses==1&&x.rejected==1&&x.port.clears==1,"normal retry only");yes(t==x.returned&&t.closed==0,"only full second value returned");
            yes(x.recovery.evidence().getInt("complete_graph_reads")==1,"complete graph count");t.close();yes(t.closed==1,"caller retains normal close");
        });
        test("complete_first_read_is_unchanged",()->{
            Reader x=new Reader(0,17000,34);Token t=GeneralAppObservation.settleObservation(x,17000);
            yes(x.reads==1&&x.pauses==0&&x.port.clears==0&&!x.modes.get(0),"no additional action on ordinary complete read");t.close();
        });
        test("api32_persistent_null_has_original_retry_behavior",()->{
            Reader x=new Reader(100,17000,32);fails(()->GeneralAppObservation.settleObservation(x,17000),"GENERAL_APP_CHILD_UNAVAILABLE");
            yes(x.reads==32&&x.port.clears==0&&x.pauses==31,"original API path and retry count");for(boolean mode:x.modes)yes(!mode,"no unavailable overload");
        });
        test("unmarked_stale_failure_does_not_enable_recovery",()->{
            Reader x=new Reader(100,17000,34);x.privateFlag=false;fails(()->GeneralAppObservation.settleObservation(x,17000),"GENERAL_APP_CHILD_UNAVAILABLE");
            yes(x.reads==32&&x.port.clears==0&&x.recovery.evidence().getInt("missing_child_reads")==0,"original noneligible staleness");
        });
        test("original_short_deadline_cannot_be_extended",()->{
            Reader x=new Reader(100,1400,34);fails(()->GeneralAppObservation.settleObservation(x,1400),"GENERAL_APP_OBSERVATION_SETTLE_DEADLINE");
            yes(x.port.at==1400&&x.slept==400&&x.reads==4,"exact original deadline");yes(x.port.clears==0,"no budget inside reserve");
        });
        test("slow_cache_call_does_not_create_new_deadline",()->{
            Reader x=new Reader(100,17000,34);x.port.clearAdvance=17000;
            fails(()->GeneralAppObservation.settleObservation(x,17000),"GENERAL_APP_CHILD_UNAVAILABLE");
            yes(x.reads==1&&x.pauses==0&&x.port.clears==1&&x.returned==null,"no late retry or frame");
        });
        test("independent_capture_has_independent_once_budget",()->{
            Reader a=new Reader(1,17000,34),b=new Reader(1,17000,34);
            GeneralAppObservation.settleObservation(a,17000).close();GeneralAppObservation.settleObservation(b,17000).close();
            yes(a.port.clears==1&&b.port.clears==1,"once belongs to each original capture");
            yes(a.recovery.evidence().getLong("original_deadline_elapsed_ms")==17000&&b.recovery.evidence().getLong("original_deadline_elapsed_ms")==17000,"no shared or extended lease");
        });
        test("capture_timing_carries_diagnostic_without_authority",()->{
            GeneralAppObservation.CaptureReadTiming t=new GeneralAppObservation.CaptureReadTiming(1000,17000);t.beginRead();t.begin(0,1000);t.returned(0);t.end(0,1001);
            Port p=new Port();t.childRecovery.rejected(failed(missing(1100,"0/1",2),true),p);JSONObject e=t.evidence();
            yes(e.getInt("stage_count")==7&&e.getInt("read_attempts")==1,"old timing schema retained");
            JSONObject r=e.getJSONObject("missing_child_recovery");yes(r.getInt("cache_invalidation_calls")==1,"diagnostic transmitted");
            yes(!r.getBoolean("partial_graph_used_as_complete")&&!r.getBoolean("grants_action_authority")&&r.getInt("additional_retry_budget")==0,"no evidence promotion");
        });
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("expected production-root dependency-jar output");
        Path own=Paths.get(args[0]).toRealPath(),base=Paths.get(args[1]).toRealPath(),out=Paths.get(args[2]);
        JSONObject sources=new JSONObject();
        for(Class<?> c:new Class<?>[]{GeneralAppObservation.class,GraphReadRecovery.class,MissingGraphChild.class,StaleFrame.class}){
            Path actual=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();yes(actual.equals(own),"production source "+c.getName());sources.put(c.getName(),actual.toString());
        }
        Path session=Paths.get(GeneralAppSession.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();yes(session.equals(base),"unchanged session comes from full app JAR");sources.put(GeneralAppSession.class.getName(),session.toString());
        int provenance=checks;boundaries();settleCases();
        JSONObject result=new JSONObject().put("schema","hepta.null-child-recovery.host-cases.v1").put("passed",true)
                .put("case_count",CASES.length()).put("checks",checks).put("provenance_checks",provenance).put("cases",CASES)
                .put("production_code_sources",sources).put("production_stubs",false).put("android_api_execution",false)
                .put("real_production_settle_loop",true).put("phone_operations",0).put("business_success_claimed",false);
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
