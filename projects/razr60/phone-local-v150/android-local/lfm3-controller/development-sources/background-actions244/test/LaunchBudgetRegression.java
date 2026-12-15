package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** Tests the shipped protocol and monitor classes; no production class is compiled here. */
public final class LaunchBudgetRegression {
    interface Checked { void run() throws Exception; }
    private static int assertions;
    private static void need(boolean value,String name) {
        assertions++;
        if(!value) throw new AssertionError(name);
    }
    private static void refusal(String code,Checked run) throws Exception {
        try { run.run(); throw new AssertionError("expected refusal "+code); }
        catch(BrokerProtocol.Refusal value) { need(code.equals(value.code),"broker refusal "+value.code); }
        catch(ProfileTaskPolicy.Refusal value) { need(code.equals(value.code),"profile refusal "+value.code); }
    }
    private static BrokerProtocol.Request launch(int version,long deadline) throws Exception {
        JSONObject data=new JSONObject()
            .put("version",version).put("op","launch")
            .put("request_id","11111111-1111-4111-8111-111111111111")
            .put("generation","22222222-2222-4222-8222-222222222222")
            .put("deadline_elapsed_ms",deadline)
            .put("package","com.google.android.calculator")
            .put("target_sha256","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
            .put("display_scope_sha256","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb");
        return BrokerProtocol.Request.parse(data.toString().getBytes(StandardCharsets.UTF_8));
    }
    private static void origin(Class<?> value,Path jar) throws Exception {
        Path actual=Path.of(value.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        need(actual.equals(jar),value.getName()+" origin "+actual);
    }
    public static void main(String[] args) throws Exception {
        Path jar=Path.of(args[0]).toRealPath();
        long budget=Long.parseLong(args[1]);
        need(budget==7000||budget==9500,"only the observed old/new budgets");
        origin(BrokerProtocol.class,jar);origin(BrokerProtocol.Request.class,jar);
        origin(BrokerProtocol.Receipts.class,jar);origin(ProfileTaskPolicy.class,jar);
        origin(ProfileTaskPolicy.MonitorRead.class,jar);
        long sent=100000,lease=300000;
        for(int version:new int[]{4,5}) {
            long deadline=Math.min(lease,sent+budget);
            BrokerProtocol.Request request=launch(version,deadline);
            byte[] original=request.bytes.clone();
            request.checkDeadline(sent,lease);
            request.checkDeadline(deadline-1,lease);
            need(request.deadline==deadline&&Arrays.equals(request.bytes,original),"fixed wire deadline v"+version);
            if(budget==9500) request.checkDeadline(sent+7005,lease);
            else refusal("REQUEST_EXPIRED",()->request.checkDeadline(sent+7005,lease));
            refusal("REQUEST_EXPIRED",()->request.checkDeadline(deadline,lease));
            refusal("REQUEST_EXPIRED",()->request.checkDeadline(deadline+1,lease));
            refusal("REQUEST_DEADLINE_TOO_LONG",()->launch(version,sent+10001).checkDeadline(sent,lease));
            long shortLease=sent+4000;
            BrokerProtocol.Request clipped=launch(version,Math.min(shortLease,sent+budget));
            clipped.checkDeadline(shortLease-1,shortLease);
            need(clipped.deadline==shortLease,"lease clips upfront request v"+version);
            refusal("SESSION_EXPIRED",()->clipped.checkDeadline(shortLease,shortLease));
            BrokerProtocol.Receipts receipts=new BrokerProtocol.Receipts();
            byte[] receipt="{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            need(receipts.replay(request)==null,"request initially unexecuted");
            receipts.remember(request,receipt);
            need(Arrays.equals(receipts.replay(request),receipt),"same wire returns existing receipt");
            refusal("REQUEST_ID_REUSED",()->receipts.replay(launch(version,deadline+1)));
        }
        ProfileTaskPolicy.MonitorRead read=new ProfileTaskPolicy.MonitorRead(sent,sent,lease,sent+budget,true);
        need(read.deadline()==sent+1500,"single monitor sample still 1500ms");
        read.requireFresh(sent+1499,lease,sent+budget,false);
        refusal("PROFILE_MONITOR_READ_DEADLINE",()->read.requireFresh(sent+1500,lease,sent+budget,false));
        refusal("PROFILE_MONITOR_READ_DEADLINE",()->read.requireFresh(sent+101,lease,sent+100,false));
        refusal("PROFILE_MONITOR_LIFETIME_CHANGED",()->read.requireFresh(sent+1,lease,sent+budget,true));
        ProfileTaskPolicy.MonitorRead shortRead=new ProfileTaskPolicy.MonitorRead(sent,sent,lease,sent+100,true);
        refusal("PROFILE_MONITOR_READ_DEADLINE",()->shortRead.requireFresh(sent+100,lease,sent+budget,false));
        need(shortRead.deadline()==sent+100,"later request cannot extend an existing sample");
        AtomicReference<Throwable> other=new AtomicReference<>();
        Thread thread=new Thread(()->{try{read.requireFresh(sent+1,lease,sent+budget,false);}
            catch(Throwable failure){other.set(failure);}});
        thread.start();thread.join();
        need(other.get() instanceof ProfileTaskPolicy.Refusal
            &&"PROFILE_MONITOR_THREAD_CHANGED".equals(((ProfileTaskPolicy.Refusal)other.get()).code),"monitor same thread");
        JSONObject result=new JSONObject().put("status","PASS")
            .put("launch_budget_ms",budget).put("assertions",assertions)
            .put("product_jar",jar.toString()).put("production_classes_compiled",0)
            .put("model_calls",0).put("phone_actions",0)
            .put("observation_after_old_7000ms",budget==9500?"accepted_before_new_fixed_deadline":"rejected_as_original")
            .put("single_monitor_sample_ms",1500).put("protocol_max_ms",10000)
            .put("expired_or_rewritten_request_accepted",false);
        System.out.println(result.toString());
    }
}

