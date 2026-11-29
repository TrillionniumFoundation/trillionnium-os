package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;
import static org.trillionnium.hepta.local.DetailScrollHostTest.*;

/** Production parser/selection/authorization/ordinary ModelAction/Session/copy/publisher.
 * Model replies, Android lifecycle and screenshots are explicit host fixtures. */
public final class PublicPreviewNavigationHostTest {
    static final String PUBLIC=PublicPreviewRouteProbe.PUBLIC;
    static int checks;static Path out,originalPng;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
    static void no(Work w)throws Exception{
        boolean rejected=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){rejected=true;}
        ok(rejected,"production path must reject");
    }
    static void one(String name,Work w){
        SystemClock.now=1000000;LocalSocket.reset();pngPath=originalPng;
        int before=checks;Map<String,Object> row=map("name",name);
        try{w.run();row.put("passed",true);}catch(Throwable ex){row.put("passed",false);row.put("error",ex.toString());ex.printStackTrace();}
        row.put("assertions",checks-before);cases.add(row);System.out.println((Boolean.TRUE.equals(row.get("passed"))?"PASS ":"FAIL ")+name);
    }
    static final class Destination {
        final Path dir;final PhoneObservation phone;final NativeAppSession.PublicPreviewCapture capture;
        Destination(H h,String name,boolean selector)throws Exception{
            dir=out.resolve(name);MobiMindPrivateFiles.directory(dir.toFile(),true);
            if(selector){
                PreviewNavigationHostTest.afterOriginalVisible(h);
                PreviewNavigationHostTest.Issued entry=new PreviewNavigationHostTest.Issued(h);
                entry.finish(entry.returned(true),true,true,false);
            }
            Pixels p=new Pixels(h);pngPath=dir.resolve(p.observation+".png");
            Files.copy(originalPng,pngPath);
            phone=p.phone(false);
            byte[] raw=phone.toEvidenceJson().toString(2).getBytes(StandardCharsets.UTF_8);
            Files.write(dir.resolve("native-app-frame-"+phone.id+".json"),raw);
            Files.write(dir.resolve(phone.id+"-pixels-native-census.json"),phone.pixelNativeCensus.receiptBytes());
            List<NotesCompletionEvidence.Node> nodes=new ArrayList<NotesCompletionEvidence.Node>();
            for(PhoneObservation.Node n:phone.nodes)nodes.add(new NotesCompletionEvidence.Node(n.id,n.packageName,n.text,n.label(),n.viewId,null,
                    new int[]{n.bounds.left,n.bounds.top,n.bounds.right,n.bounds.bottom},n.editable,n.clickable,n.scrollable,n.enabled,n.password,n.childText,n.observedAppTreeSignature));
            NotesCompletionEvidence.Frame completion=new NotesCompletionEvidence.Frame(phone.id,MI,phone.windowId,h.env.session.displayId(),
                    h.env.session.generation,1,true,false,nodes);
            SystemClock.now=Math.max(SystemClock.now,p.at+12); // same explicit original fixture publication clock
            h.frame=NativeAppObservation.copy(h.task.taskId,h.auth,h.env.session,phone,completion,NativeOrderPreviewManual.sha256(raw));
            SystemClock.now=p.at+20;h.task.observed(h.frame);
            ok(h.task.publicPreviewCaptureReady(phone.id),"public ordinary navigation reaches typed capture");
            ok(!h.task.manualFixtureDetailReady(phone.id),"public capture never enters manual fixture");
            capture=h.task.beginPublicPreviewCapture(phone.id,h.env.session,SystemClock.now+30000,SystemClock.now);
        }
        void publish()throws Exception{
            NativePublicPreviewCaptureFiles.publish(dir.toFile(),capture,phone,()->capture.requireCurrent(SystemClock.now));
        }
        JSONObject terminal()throws Exception{return new JSONObject(new String(Files.readAllBytes(dir.resolve(NativePublicPreviewCaptureFiles.LEAF)),StandardCharsets.UTF_8));}
    }
    static BackgroundSession.Selection selected(String owner,ProfileTarget target,boolean independent){
        return new BackgroundSession.Selection(BackgroundTaskTarget.resolveExplicitSelection(owner,MI,Collections.singleton(MI),target),independent);
    }
    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        fixtures=Paths.get(args[1]);originalPng=Paths.get(args[2]);pngPath=originalPng;out=Paths.get(args[3]);
        Files.createDirectories(out);output=out;NativeProfileIdentityHostTest.workspace=out;
        one("public_owner_derives_capability_without_fixture_or_transaction",()->{
            try(H h=new H(PUBLIC)){
                NativeAppGoal g=h.task.goal;
                ok(g.immutableOwner.equals(PUBLIC)&&g.recognition.equals("complete_literal_one_unit_budgeted_order_preview.v1"),"same full public OWNER");
                ok(g.publicPreviewNavigation!=null&&h.env.session.selection.publicPreviewNavigation()==g.publicPreviewNavigation,"same Goal capability in real Selection");
                ok(h.auth.requireNativePreviewNavigation(h.env.session.selection,g)==g.publicPreviewNavigation,"real bound Gate consumes same cap");
                ok(h.auth.authorization.allows("scroll")&&h.auth.authorization.allows("click"),"only selected public scope gains navigation");
                ok(!h.auth.authorization.allows("submit")&&!h.auth.authorization.allows("home")&&!h.auth.authorization.allows("web.search"),"no generic submission/home/web");
                ok(NativeOrderPreviewManual.recognize(g)==null&&!Boolean.TRUE.equals(g.publicPreviewNavigation.evidence().get("grants_tool_authority")),"facts are not manual or an independent grant");
                NativeAppGoal equal=NativeAppGoal.parse(PUBLIC,MI);
                no(()->g.publicPreviewNavigation.requireGoal(equal));
                ok(!h.task.publicPreviewCaptureReady(id()),"no capture before any model/observation");
            }
        });
        one("other_goals_and_incomplete_owner_do_not_gain_capability",()->{
            NativeAppGoal price=NativeAppGoal.parse("在小米商城查询小米AX3000T的价格。",MI);
            ok(price!=null&&price.publicPreviewNavigation==null,"ordinary price goal unchanged");
            NativeAppGoal manual=NativeAppGoal.parse(OWNER,MI);
            ok(manual!=null&&manual.publicPreviewNavigation==null&&NativeOrderPreviewManual.recognize(manual)!=null,"original manual remains separate");
            for(String owner:new String[]{PUBLIC.replace("1件","2件"),PUBLIC.replace("AX3000T","AX6000"),PUBLIC+"允许提交订单",PUBLIC.replace("不提交订单，不支付。","")})
                ok(NativeAppGoal.parse(owner,MI)==null,"no incomplete/wider owner recognition");
            String deny=PUBLIC+"不要滚动";
            ok(NativeAppGoal.parse(deny,MI)==null&&!TaskAuthorization.parse(deny).allows("scroll"),"no suffix stripping or tool-deny bypass");
        });
        one("nonindependent_personal_and_foreign_profile_keep_prior_ceiling",()->{
            try(H h=new H(PUBLIC)){
                BackgroundSession.Selection non=selected(PUBLIC,h.env.target,false);
                TaskAuthorization a=TaskAuthorization.parse(PUBLIC).forExecutionSelection(non);
                ok(non.publicPreviewNavigation()==null&&!a.allows("scroll"),"non-independent prior six-tool intersection");
                no(()->a.requirePublicPreviewNavigation(non,non.taskTarget.nativeGoal));
                BackgroundSession.Selection personal=selected(PUBLIC,null,false);
                TaskAuthorization pa=TaskAuthorization.parse(PUBLIC).forExecutionSelection(personal);
                ok(personal.publicPreviewNavigation()==null&&!pa.allows("scroll"),"personal scope has no public navigation cap");
                ProfileIdentity p=new ProfileIdentity(11,11,0,ProfileIdentity.MANAGED);
                ProfileTarget wrong=new ProfileTarget(p,1110485,MI,MI+"/SyntheticActivity",20261010L,Collections.singletonMap("base",APK),Collections.singleton(APK));
                BackgroundSession.Selection other=selected(PUBLIC,wrong,true);
                TaskAuthorization oa=TaskAuthorization.parse(PUBLIC).forExecutionSelection(other);
                ok(other.publicPreviewNavigation()==null&&!oa.allows("scroll"),"different managed instance not widened");
            }
        });
        one("equal_looking_replacement_selection_and_wrong_goal_refused",()->{
            try(H h=new H(PUBLIC)){
                BackgroundSession.Selection replacement=new BackgroundSession.Selection(h.task.target,true);
                no(()->h.auth.requireNativePreviewNavigation(replacement,h.task.goal));
                no(()->h.auth.requireNativePreviewNavigation(h.env.session.selection,NativeAppGoal.parse(PUBLIC,MI)));
                no(()->h.auth.authorization.requireOwner(PUBLIC.replace("500","600")));
            }
        });
        one("runtime_admits_same_visual_tools_and_rejects_wrong_profile_target",()->{
            try(H h=new H(PUBLIC)){
                LocalRuntimeConfig config=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
                PublicPreviewRuntimePort.requireLfm3VlToolsSelection(config,PUBLIC,h.auth.authorization,h.env.session.selection,h.task.goal);
                ok(config.nativeCalendarToolsConfiguration(),"actual tools config used");
                BackgroundSession.Selection wrong=selected(PUBLIC,h.env.target,false);
                TaskAuthorization auth=TaskAuthorization.parse(PUBLIC).forExecutionSelection(wrong);
                no(()->PublicPreviewRuntimePort.requireLfm3VlToolsSelection(config,PUBLIC,auth,wrong,wrong.taskTarget.nativeGoal));
                no(()->PublicPreviewRuntimePort.requireLfm3VlToolsSelection(config,PUBLIC+"x",h.auth.authorization,h.env.session.selection,h.task.goal));
                no(()->new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"gpu",8192,4,false));
            }
        });
        one("ordinary_public_query_scroll_selector_and_real_readonly_publisher",()->{
            try(H h=new H(PUBLIC)){
                Destination d=new Destination(h,"public-destination",true);
                try{
                    ok(h.task.domain().clickIds.isEmpty()&&h.task.domain().editValues.isEmpty()&&!h.task.domain().backAllowed,"new page has no further inputs");
                    h.task.domain().requireCurrent(h.decision("done",null,null,"partial"));
                    no(()->h.task.domain().requireCurrent(h.decision("done",null,null,"success")));
                    d.publish();JSONObject t=d.terminal();
                    ok(t.getString("schema").equals("hepta.public-order-preview-capture-terminal.v1")&&t.getString("status").equals("partial"),"public partial schema");
                    for(String k:new String[]{"business_success","manual_fixture","manual_request_consumed","capture_performed_input","selected_variant_verified","quantity_verified","checkout_total_verified","confirmation_page_verified","order_submitted","payment_attempted"})
                        ok(!t.getBoolean(k),"no false "+k);
                    ok(t.getBoolean("preceding_navigation_model_issued")&&t.getBoolean("new_complete_observation_archived"),"actual model history retained separately");
                    ok(t.getJSONObject("source").getJSONObject("public_navigation").getString("capability_sha256").equals(h.task.goal.publicPreviewNavigation.sha256),"same public cap in terminal");
                    ok(t.getJSONObject("frame").getString("sha256").equals(h.frame.sourceRecordSha),"exact original frame SHA");
                    ok(t.getJSONObject("full_census").getString("sha256").equals(d.phone.pixelNativeCensus.receiptSha256),"full original census SHA");
                    ok(!Files.exists(d.dir.resolve("manual-order-preview")),"no manual Request/READY path");
                    no(()->d.publish());no(()->h.task.beginPublicPreviewCapture(d.phone.id,h.env.session,SystemClock.now+30000,SystemClock.now));
                    Files.write(out.resolve("PUBLIC-CONSUMER-WITNESS.json"),new JSONObject(map("owner",PUBLIC,"phone_operations",0,
                            "synthetic_lifecycle_pixels_model",true,"business_success",false,"terminal",t.toMap(),"journal",h.journal)).toString(2).getBytes(StandardCharsets.UTF_8));
                }finally{d.capture.close();}
            }
        });
        one("two_additional_public_model_scrolls_remain_bounded",()->{
            try(H h=new H(PUBLIC)){
                PreviewNavigationHostTest.afterOriginal(h,2850);
                for(int top:new int[]{2800,2750}){
                    PreviewNavigationHostTest.Issued a=new PreviewNavigationHostTest.Issued(h);
                    ok(a.offer.scroll(),"only actual observed scroll");a.finish(a.returned(true),true,true,false);
                    Pixels next=new Pixels(h);PreviewNavigationHostTest.hidden(next,top);h.observe(next);
                }
                ok(h.task.domain().preview==null&&h.task.publicPreviewCaptureReady(h.frame.observationId),"no third extra attempt; capture partial");
                ok(!h.task.domain().resultReady,"no order success from bound scrolling");
            }
        });
        one("no_progress_after_initial_scroll_only_public_partial_capture",()->{
            try(H h=new H(PUBLIC)){
                h.detail();Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);h.observe(new Pixels(h));
                ok(h.task.domain().preview==null&&h.task.publicPreviewCaptureReady(h.frame.observationId),"no automatic retry on motionless effect");
                ok(!h.task.manualFixtureDetailReady(h.frame.observationId),"not converted to manual");
            }
        });
        one("missing_drain_and_wrong_model_identity_cannot_create_capture",()->{
            for(String key:new String[]{"worker_drained","model_run_id"}){
                try(H h=new H(PUBLIC)){
                    PreviewNavigationHostTest.afterOriginalVisible(h);PreviewNavigationHostTest.Issued a=new PreviewNavigationHostTest.Issued(h);
                    Map<String,Object> evidence=a.returned(true);evidence.put(key,key.equals("worker_drained")?Boolean.FALSE:id());
                    a.finish(evidence,true,true,false);no(()->h.observe(new Pixels(h)));
                    no(()->h.task.beginPublicPreviewCapture(h.frame.observationId,h.env.session,SystemClock.now+30000,SystemClock.now));
                }
            }
        });
        one("original_guard_whole_census_clock_and_single_claim_retained",()->{
            try(H h=new H(PUBLIC)){
                Pixels p=PreviewNavigationHostTest.afterOriginalVisible(h);
                PreviewNavigationHostTest.Issued a=new PreviewNavigationHostTest.Issued(h);
                NativeActionSnapshotCheck.Snapshot original=PreviewNavigationHostTest.snapshot(p);
                NativeActionSnapshotCheck.Intent intent=a.guard.intent("visible_full_reference");
                no(()->NativeActionSnapshotCheck.compare(intent,original,PreviewNavigationHostTest.fresh(original,a.began,"0/0/6"),a.began));
                no(()->NativeActionSnapshotCheck.compare(intent,original,PreviewNavigationHostTest.fresh(original,a.began,null),intent.deadline));
                a.guard.claim(a.action,a.run,++SystemClock.now);
                no(()->a.guard.claim(a.action,a.run,++SystemClock.now));a.guard.close();
            }
        });
        for(String member:new String[]{"frame","png","census"})
            one("tampered_original_"+member+"_cannot_publish_or_retry",()->{
                try(H h=new H(PUBLIC)){
                    Destination d=new Destination(h,"tamper-"+member,true);
                    try{
                        Path file=member.equals("frame")?d.dir.resolve("native-app-frame-"+d.phone.id+".json")
                                :member.equals("png")?d.phone.screenshot.toPath():d.dir.resolve(d.phone.id+"-pixels-native-census.json");
                        Files.write(file,new byte[]{32},StandardOpenOption.APPEND);
                        no(()->d.publish());ok(!Files.exists(d.dir.resolve(NativePublicPreviewCaptureFiles.LEAF)),"tampered source has no terminal");
                        no(()->d.publish());
                    }finally{d.capture.close();}
                }
            });
        one("retired_authorization_and_original_deadline_stop_readonly_publication",()->{
            try(H h=new H(PUBLIC)){
                Destination d=new Destination(h,"retired",true);
                try{h.auth.retire();no(()->d.publish());ok(!Files.exists(d.dir.resolve(NativePublicPreviewCaptureFiles.LEAF)),"retired gate never publishes");}
                finally{d.capture.close();}
            }
            try(H h=new H(PUBLIC)){
                Destination d=new Destination(h,"expired",true);
                try{SystemClock.now=d.capture.taskDeadline;no(()->d.publish());ok(!Files.exists(d.dir.resolve(NativePublicPreviewCaptureFiles.LEAF)),"deadline not renewed");}
                finally{d.capture.close();}
            }
        });
        one("old_manual_goal_retains_distinct_original_navigation",()->{
            try(H h=new H()){
                ok(h.task.goal.publicPreviewNavigation==null,"no public cap added to manual");
                h.detail();ok(h.task.domain().detailScroll!=null,"original one-scroll route retained");
                ok(!h.task.publicPreviewCaptureReady(h.frame.observationId),"manual cannot borrow public archive");
                no(()->h.auth.requireNativePreviewNavigation(h.env.session.selection,h.task.goal));
            }
        });
        boolean pass=true;for(Map<String,Object> r:cases)pass&=Boolean.TRUE.equals(r.get("passed"));
        Map<String,Object> result=map("schema","hepta.public-preview-navigation.host-cases.v1","all_pass",pass,"case_count",cases.size(),
                "assertions",checks,"cases",cases,"phone_operations",0,"native_inference",false,"actual_android_service_executed",false,
                "synthetic_model_lifecycle_pixels",true,"business_success",false);
        Files.write(out.resolve("CASES.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8));
        if(!pass)throw new AssertionError("public preview regression failed");
    }
}
