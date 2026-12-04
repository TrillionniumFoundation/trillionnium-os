package org.trillionnium.hepta.background;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/** Synthetic monotonic-clock observations, with no Android or device access. */
public final class ProfileMonitorReadHostTest {
    private static final long NOW=1000000,PREVIOUS=NOW-100,LEASE=NOW+10000;
    private static final JSONArray cases=new JSONArray();
    private static int assertions;
    private interface Work {void run()throws Exception;}
    private ProfileMonitorReadHostTest(){}
    private static void yes(boolean value){assertions++;if(!value)throw new AssertionError("monitor boundary");}
    private static void pass(String name,Work work)throws Exception{work.run();cases.put(name);}
    private static void no(String name,String code,Work work)throws Exception{
        try{work.run();}catch(ProfileTaskPolicy.Refusal expected){yes(code.equals(expected.code));cases.put(name);return;}
        throw new AssertionError("accepted "+name);
    }
    private static ProfileTaskPolicy.MonitorRead idle()throws Exception{
        return new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,LEASE,0,true);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=0)throw new IllegalArgumentException("synthetic test accepts no external data");
        pass("idle_monitor_uses_current_check_not_startup_budget",()->{
            ProfileTaskPolicy.MonitorRead read=idle();yes(read.deadline()==PREVIOUS+1500);
            read.requireFresh(NOW,LEASE,0,false);read.requireFresh(read.deadline()-1,LEASE,0,false);
        });
        pass("absolute_lease_caps_read",()->yes(new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,NOW+50,0,true).deadline()==NOW+50));
        pass("authenticated_request_caps_read",()->yes(new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,LEASE,NOW+75,true).deadline()==NOW+75));
        pass("diagnostic_evidence_is_closed_and_grants_no_authority",()->{
            Map<String,Object> evidence=idle().evidence();yes(evidence.size()==8);
            yes("hepta.profile-policy-monitor-read.v1".equals(evidence.get("schema")));
            yes(Boolean.FALSE.equals(evidence.get("deadline_refreshed"))&&Boolean.FALSE.equals(evidence.get("grants_action_or_cleanup_authority")));
            try{evidence.put("unexpected",true);throw new AssertionError("mutable diagnostic");}catch(UnsupportedOperationException expected){yes(true);}
        });
        no("framework_not_ready","PROFILE_MONITOR_NOT_READY",()->new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,LEASE,0,false));
        no("negative_current_clock","PROFILE_MONITOR_CLOCK_INVALID",()->new ProfileTaskPolicy.MonitorRead(-1,0,LEASE,0,true));
        no("previous_check_in_future","PROFILE_MONITOR_CLOCK_INVALID",()->new ProfileTaskPolicy.MonitorRead(NOW,NOW+1,LEASE,0,true));
        no("overflowing_previous_interval","PROFILE_MONITOR_CLOCK_INVALID",()->new ProfileTaskPolicy.MonitorRead(Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE,0,true));
        no("negative_authenticated_deadline","PROFILE_MONITOR_CLOCK_INVALID",()->new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,LEASE,-1,true));
        no("expired_lease_at_construction","PROFILE_MONITOR_READ_DEADLINE",()->new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,NOW,0,true));
        no("expired_previous_check_at_construction","PROFILE_MONITOR_READ_DEADLINE",()->new ProfileTaskPolicy.MonitorRead(NOW,NOW-1500,LEASE,0,true));
        no("exact_fixed_deadline_refused","PROFILE_MONITOR_READ_DEADLINE",()->{ProfileTaskPolicy.MonitorRead read=idle();read.requireFresh(read.deadline(),LEASE,0,false);});
        no("clock_before_read_start","PROFILE_MONITOR_READ_DEADLINE",()->idle().requireFresh(NOW-1,LEASE,0,false));
        no("changed_lease_cannot_extend_authority","PROFILE_MONITOR_LIFETIME_CHANGED",()->idle().requireFresh(NOW,LEASE+1,0,false));
        no("retired_owner_cannot_continue","PROFILE_MONITOR_LIFETIME_CHANGED",()->idle().requireFresh(NOW,LEASE,0,true));
        no("larger_replacement_request_cannot_extend_fixed_deadline","PROFILE_MONITOR_READ_DEADLINE",()->{
            ProfileTaskPolicy.MonitorRead read=new ProfileTaskPolicy.MonitorRead(NOW,PREVIOUS,LEASE,NOW+100,true);
            read.requireFresh(NOW+100,LEASE,NOW+1000,false);
        });
        no("shortened_request_is_enforced","PROFILE_MONITOR_READ_DEADLINE",()->idle().requireFresh(NOW+10,LEASE,NOW+10,false));
        pass("monitor_evidence_does_not_transfer_thread_authority",()->{
            final ProfileTaskPolicy.MonitorRead read=idle();final AtomicReference<Throwable> result=new AtomicReference<Throwable>();
            Thread other=new Thread(()->{try{read.requireFresh(NOW,LEASE,0,false);result.set(new AssertionError("wrong thread accepted"));}catch(Throwable error){result.set(error);}});
            other.start();other.join(5000);yes(!other.isAlive());
            yes(result.get() instanceof ProfileTaskPolicy.Refusal&&"PROFILE_MONITOR_THREAD_CHANGED".equals(result.get().getMessage()));
            read.requireFresh(NOW,LEASE,0,false);
        });
        System.out.println(new JSONObject().put("schema","hepta.public-profile-monitor-read-host.v1").put("passed",true)
                .put("case_count",cases.length()).put("assertions",assertions).put("case_names",cases)
                .put("all_inputs_synthetic",true).put("external_fixture_files",0).put("phone_operations",0));
    }
}
