package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Complete production preference/resolver/Selection/Controller and native
 * Session/Domain/CompletionGate. All Frame/NodeRef, installed-verifier, model
 * callback, dispatch and cleanup boundaries below are explicit host doubles.
 * No phone input, native inference, price lookup or business success is claimed. */
public final class XiaomiVisualPriceHostTest {
    static final String OWNER="在小米商城搜索小米路由器AX3000T，读取实际商品页面显示的当前售价并说明商品型号。只查询，不购买、不提交订单、不支付。";
    static final String PREVIEW="在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static final String MANUAL="测试采集订单预览[preview_open_sku]："+PREVIEW;
    static final String PKG=NativeAppGoal.XIAOMI_PACKAGE;
    static final String APK="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
    static final String GEN="12345678-1234-4234-8234-123456789abc";
    static final String TOKEN="22345678-1234-4234-8234-123456789abc";
    static final String PROOF="32345678-1234-4234-8234-123456789abc";
    static final LocalRuntimeConfig RUNTIME=new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false);
    static final List<JSONObject> cases=new ArrayList<JSONObject>();
    static int assertions;
    static Path fixtures;
    interface Work {void run()throws Exception;}
    static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void refuses(Work work)throws Exception{
        boolean rejected=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){rejected=true;}
        check(rejected,"actual production refusal required");
    }
    static void one(String name,Work work){
        int before=assertions;JSONObject row=new JSONObject().put("name",name);cases.add(row);
        try{work.run();row.put("passed",true);}catch(Throwable e){row.put("passed",false).put("error",e.toString());e.printStackTrace();}
        row.put("assertions",assertions-before);
    }
    static String sha(String text){return NativeAppEvidence.hash(text);}
    static String id(String text){return sha(text).substring(0,32);}
    static ProfileTarget profile(int user,long serial,long version,Map<String,String> hashes){
        return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),user*100000+10485,
                PKG,PKG+"/SyntheticActivity",version,hashes,Collections.singleton(sha("synthetic-public-signer")));
    }
    static ProfileTarget exact(){return profile(10,10L,20261010L,Collections.singletonMap("base",APK));}
    static final class Start {
        final String owner;
        final BackgroundAutoTargetPreferences.Snapshot preferences;
        final BackgroundAutoTargetResolver.Resolution resolution;
        final BackgroundAutoTargetPreferences.Entry entry;
        final BackgroundTaskTarget target;
        final BackgroundSession.Selection selection;
        final TaskAuthorization auth;
        Start(String owner,BackgroundAutoTargetPreferences.Snapshot preferences,String instance,String nonce,String runtime,String config)throws Exception{
            this.owner=owner;this.preferences=preferences;
            TaskAuthorization original=TaskAuthorization.parse(owner);
            resolution=BackgroundAutoTargetResolver.resolve(owner,preferences,original);entry=resolution.choose(instance);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,resolution.confirm(entry,nonce,runtime,config));
            selection=new BackgroundSession.Selection(target,true,false);auth=original.forExecutionSelection(selection);
        }
        Start(String owner,ProfileTarget profile)throws Exception{
            this(owner,BackgroundAutoTargetPreferences.decode(BackgroundAutoTargetPreferences.encode(new BackgroundAutoTargetPreferences.Snapshot(true,
                    Collections.singletonList(BackgroundAutoTargetPreferences.captureProfile(profile).withModel(ModelProfile.LFM3_VL_2B))))),
                    null,id("synthetic-start"),id("synthetic-runtime"),sha("synthetic-config"));
        }
        void admit(){LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,owner,auth,selection,target.nativeGoal);}
    }
    static final class Harness {
        final Start start;
        final String task,selectionSha;
        final TaskAuthorization.Gate owner;
        final TaskCompletionGate gate;
        final NativeAppSession session;
        final WindowOwnership window;
        NativeAppEvidence.Frame frame;
        NotesCompletionEvidence.Frame completion;
        int observations,step;
        long clock=1000;
        String run;
        boolean installedCurrent=true;
        Harness(String label)throws Exception{
            start=new Start(OWNER,exact());start.admit();
            task=id("synthetic-price-task:"+label);selectionSha=NativeAppObservation.selectionSha(start.selection);
            owner=start.auth.bind(task);gate=new TaskCompletionGate(task,OWNER,start.auth,start.selection);
            window=new WindowOwnership(start.target.profileTarget,GEN,7,702,7021,7020,TOKEN,PROOF,10,10L,start.target.profileTarget.fullUid,1000,10000);
            session=new NativeAppSession(task,owner,start.selection,new NativeAppEvidence.Installed(start.target.profileTarget),
                    selectionSha,GEN,7,()->{if(!installedCurrent)throw new IllegalStateException("synthetic installation replaced");},
                    (name,value)->{NativeAppEvidence.immutableMap(value);});
            gate.bindNativeSession(session);
        }
        NativeAppEvidence.Frame make(String leaf)throws Exception{
            NativeXmlFixture.Snapshot raw=NativeXmlFixture.read(fixtures.resolve(leaf));
            clock+=10;String obs=id(task+":synthetic-observation:"+(++observations));
            List<NotesCompletionEvidence.Node> nodes=new ArrayList<NotesCompletionEvidence.Node>();
            for(NativeAppEvidence.Node n:raw.nodes)nodes.add(new NotesCompletionEvidence.Node(n.id,n.packageName,n.text,n.label,n.viewId,null,
                    new int[]{n.left,n.top,n.right,n.bottom},n.editable,n.clickable,n.scrollable,n.enabled,n.password,ObservedChildText.notApplicable(),n.signature));
            completion=new NotesCompletionEvidence.Frame(obs,PKG,702,7,GEN,1,true,false,nodes);
            int[] b=raw.rootBounds;
            return new NativeAppEvidence.Frame(task,start.target.ownerSha256,start.target.targetSha256,start.auth.sha256,selectionSha,obs,PKG,GEN,
                    raw.sourceSha256,raw.sourceSha256,sha("synthetic-pixels:"+raw.sourceSha256),
                    sha("synthetic-record:"+obs+":"+raw.sourceSha256),TaskCompletionGate.webFrameSha(completion),
                    7,702,0,b[2],b[3],b[0],b[1],b[2],b[3],clock,false,true,raw.nodes,1,true,window,null);
        }
        void observe(String leaf)throws Exception{frame=make(leaf);session.observed(frame);gate.observed(completion);}
        String node(String purpose){for(Map.Entry<String,String> x:session.domain().purposes.entrySet())if(purpose.equals(x.getValue()))return x.getKey();return null;}
        ActionDecision action(String purpose)throws Exception{
            String node=node(purpose);check(node!=null,"current provider purpose "+purpose+" "+session.evidence());
            boolean type=session.domain().editValues.containsKey(node);
            JSONObject value=new JSONObject().put("action","back".equals(node)?"back":type?"type":"click")
                    .put("package",PKG).put("observation_id",frame.observationId);
            if(!"back".equals(node)){value.put("node_id",node).put("node_label",frame.byId.get(node).label);
                if(type)value.put("text",session.domain().editValues.get(node));}
            return ActionDecision.parse(value.toString(),ActionDecision.IME_ACTION_SCHEMA);
        }
        void issue(ActionDecision decision,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            ++step;clock+=10;run=id(task+":synthetic-model-callback:"+step);
            owner.check(decision,run);session.beforeModelAction(step,decision,run,clock);
            session.modelActionOutcome(decision,run,accepted,dispatched,stale,sha("synthetic-action-receipt:"+run),++clock);
        }
        void perform(String purpose,String leaf)throws Exception{issue(action(purpose),true,true,false);observe(leaf);}
        void ready()throws Exception{
            observe("home.xml");check(!gate.verified(completion),"home is not result");
            perform("open_search","search-entry.xml");perform("set_product_query","suggestions.xml");
            String submit=node("submit_exact_suggestion")!=null?"submit_exact_suggestion":"submit_product_query";
            check(!session.domain().toolMask(start.auth.allowedTools).contains("submit"),"search submit stays guarded click, never generic submit");
            perform(submit,"results.xml");check(!gate.verified(completion),"search card alone does not complete");
            perform("open_exact_product","detail.xml");
            check(session.domain().resultReady&&gate.verified(completion),"same actual query/card/detail chain");
            check(session.domain().preview==null&&session.domain().detailScroll==null&&session.domain().orderPreview==null,"price never enters preview inputs");
            check("159".equals(((Map<?,?>)session.resultRecord().get("detail_quote")).get("amount_decimal")),"price comes from fixed synthetic fixture, never model claim");
        }
        void claim(boolean stable)throws Exception{
            ActionDecision done=ActionDecision.parse(new JSONObject().put("action","done").put("package",PKG).put("observation_id",frame.observationId)
                    .put("status","success").put("summary","Synthetic host claim, not a phone price.").toString(),ActionDecision.IME_ACTION_SCHEMA);
            issue(done,true,false,false);observe("detail.xml");
            check(gate.successClaim(step,run,completion,stable).verified==stable,"final complete graph stability still mandatory");
        }
        Map<String,Object> cleanup(){
            Map<String,Object> m=new TreeMap<String,Object>();m.put("schema","hepta.profile-task-cleanup.v1");m.put("generation",GEN);
            m.put("display_id",7);m.put("target_sha256",start.target.profileTarget.sha256);m.put("user_id",10);m.put("user_serial",10L);
            m.put("full_uid",start.target.profileTarget.fullUid);
            for(String k:Arrays.asList("cleanup_known","live_tasks_absent","recents_tasks_absent","display_absence_observed"))m.put(k,true);
            m.put("foreign_tasks_present",false);m.put("identity_unknown",false);
            Map<String,Object> row=new TreeMap<String,Object>();
            row.put("task_id",7021);row.put("parent_task_id",7020);row.put("task_token_id",TOKEN);
            row.put("user_id",10);row.put("user_serial",10L);row.put("full_uid",start.target.profileTarget.fullUid);
            row.put("live_absent",true);row.put("recents_absent",true);m.put("owned_tasks",Collections.singletonList(row));
            return m;
        }
        Map<String,Object> terminal(boolean cleanupKnown,boolean released,Map<String,Object> profileCleanup)throws Exception{
            session.retire();return gate.terminalNativeCheck(session,completion,owner.frame(),step,run,true,cleanupKnown,released,true,true,false,
                    true,true,Integer.valueOf(0),true,task,id("synthetic-worker"),sha("synthetic-parent-receipt"),profileCleanup).evidence;
        }
    }
    static void privateReplay(String mode,Path ownerPath,Path settingsPath)throws Exception{
        JSONObject record=new JSONObject(new String(Files.readAllBytes(ownerPath),StandardCharsets.UTF_8));
        String owner=record.getString("instruction");
        JSONObject target=record.getJSONObject("task_authorization").getJSONObject("execution_target");
        JSONObject resolution=target.getJSONObject("automatic_target_resolution");
        BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(Files.readAllBytes(settingsPath),StandardCharsets.UTF_8));
        check(saved.sha256.equals(resolution.getString("saved_target_list_sha256")),"exact saved settings list");
        Start actual=new Start(owner,saved,resolution.getString("selected_instance"),resolution.getString("start_nonce"),
                resolution.getString("actual_runtime_generation_id"),resolution.getString("actual_runtime_configuration_sha256"));
        check(actual.target.targetSha256.equals(target.getString("target_sha256")),"original execution target hash");
        check(actual.auth.sha256.equals(record.getString("task_authorization_sha256")),"original authorization hash");
        check(actual.target.nativeGoal.contractSha256.equals(target.getJSONObject("native_goal").getString("contract_sha256")),"original native goal hash");
        check(actual.entry.modelProfile.equals(ModelProfile.LFM3_VL_2B.id)&&actual.entry.matches(RUNTIME),"same saved actual visual tools config");
        if("baseline".equals(mode)){
            String error=null;try{actual.admit();}catch(IllegalArgumentException expected){error=expected.getMessage();}
            check("LFM3-VL 图像工具与本次已核验的携程只读目标或应用身份不符".equals(error),"baseline exact real refusal reproduced");
        }else{actual.admit();check(actual.target.nativeGoal.xiaomiVisualNavigationRequested(),"candidate connects exact owner");}
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];Path output=Paths.get(args[1]);fixtures=Paths.get(args[2]);
        if(args.length==5)one("private_original_owner_saved_preferences_target_authorization_replay",()->privateReplay(mode,Paths.get(args[3]),Paths.get(args[4])));
        if(!"baseline".equals(mode)){
            one("complete_price_preference_resolver_controller_owner_unchanged",()->{
                Start a=new Start(OWNER,exact());a.admit();
                check(OWNER.equals(a.target.nativeGoal.immutableOwner)&&sha(OWNER).equals(a.target.ownerSha256),"OWNER bytes unchanged");
                check(a.entry.matches(RUNTIME)&&a.entry.modelLabel().contains("小米查价"),"UI selection matches actual config");
                check(a.target.nativeGoal.orderPreview==null&&NativeAppGoal.PRODUCT_PRICE.equals(a.target.nativeGoal.kind),"price is not preview");
                check(!NativeXiaomiDetailScroll.ownerRequested(a.target.nativeGoal),"no preview selector/disclosure owner");
                check(a.auth.allowedTools.equals(a.target.nativeGoal.toolCeiling),"original read-only tool ceiling preserved");
            });
            for(String owner:Arrays.asList(PREVIEW,MANUAL))
                one("existing_preview_owner_"+(owner.equals(PREVIEW)?"ordinary":"manual"),()->{
                    BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(owner,PKG,Collections.singleton(PKG),exact());
                    BackgroundSession.Selection s=new BackgroundSession.Selection(t,true);
                    LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,owner,TaskAuthorization.parse(owner).forExecutionSelection(s),s,t.nativeGoal);
                    check(t.nativeGoal.xiaomiVisualNavigationRequested()&&NativeXiaomiDetailScroll.ownerRequested(t.nativeGoal),"preview qualification unchanged");
                    check(!t.nativeGoal.toolCeiling.contains("submit"),"preview never inherits PRICE query mask");
                });
            for(String owner:Arrays.asList("在小米商城查询AX3000T价格",MANUAL.replace("preview_open_sku","preview_select_requested_variant"),MANUAL.replace("preview_open_sku","preview_open_confirmation")))
                one("unsupported_visual_owner_"+sha(owner).substring(0,8),()->{
                    BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(owner,PKG,Collections.singleton(PKG),exact());
                    check(t.nativeGoal!=null&&!t.nativeGoal.xiaomiVisualNavigationRequested(),"explicitly outside this new visual contract");
                    refuses(()->{
                        BackgroundSession.Selection s=new BackgroundSession.Selection(t,true);
                        LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,owner,TaskAuthorization.parse(owner).forExecutionSelection(s),s,t.nativeGoal);
                    });
                });
            for(String owner:Arrays.asList(OWNER.replace("AX3000T","AX9000"),OWNER.replace("不支付","支付"),OWNER+"然后打开支付宝支付。",OWNER.replace("不购买、","")))
                one("unrecognized_owner_"+sha(owner).substring(0,8),()->{
                    check(NativeAppGoal.parse(owner,PKG)==null,"unknown product/extra operation not recognized");
                    refuses(()->new Start(owner,exact()));
                });
            Map<String,String> split=new TreeMap<String,String>();split.put("base",APK);split.put("split:extra",sha("synthetic-split"));
            for(ProfileTarget p:Arrays.asList(profile(11,10,20261010L,Collections.singletonMap("base",APK)),
                    profile(10,11,20261010L,Collections.singletonMap("base",APK)),profile(10,10,20261011L,Collections.singletonMap("base",APK)),
                    profile(10,10,20261010L,Collections.singletonMap("base",sha("wrong-apk"))),profile(10,10,20261010L,split)))
                one("different_installation_"+p.sha256.substring(0,8),()->{
                    refuses(()->new Start(OWNER,p));
                    BackgroundTaskTarget t=BackgroundTaskTarget.resolveExplicitSelection(OWNER,PKG,Collections.singleton(PKG),p);
                    BackgroundSession.Selection s=new BackgroundSession.Selection(t,true);
                    refuses(()->LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,OWNER,TaskAuthorization.parse(OWNER).forExecutionSelection(s),s,t.nativeGoal));
                });
            one("owner_selection_goal_replacement_or_nonindependent_display_rejected",()->{
                Start a=new Start(OWNER,exact());
                refuses(()->LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,OWNER+" ",a.auth,a.selection,a.target.nativeGoal));
                refuses(()->LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,OWNER,a.auth,a.selection,NativeAppGoal.parse(OWNER,PKG)));
                BackgroundSession.Selection nonIndependent=new BackgroundSession.Selection(a.target);
                refuses(()->LocalTaskController.requireLfm3VlToolsSelection(RUNTIME,OWNER,TaskAuthorization.parse(OWNER).forExecutionSelection(nonIndependent),nonIndependent,a.target.nativeGoal));
                refuses(()->LocalTaskController.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.GEMMA4_E2B_VL,"npu",8192,4,false),
                        OWNER,a.auth,a.selection,a.target.nativeGoal));
            });
            one("complete_query_card_detail_model_done_final_cleanup_chain",()->{
                Harness h=new Harness("complete");h.ready();h.claim(true);
                check(Boolean.TRUE.equals(h.terminal(true,true,h.cleanup()).get("completion_verified")),"all explicit synthetic boundary proofs required");
            });
            one("cached_detail_without_current_model_query_never_completes",()->{
                Harness h=new Harness("cached");h.observe("detail.xml");check(!h.gate.verified(h.completion)&&!h.session.domain().resultReady,"cached fact is not this task success");
            });
            one("stale_undispatched_search_cannot_create_query_or_result",()->{
                Harness h=new Harness("stale");h.observe("home.xml");h.perform("open_search","search-entry.xml");h.perform("set_product_query","suggestions.xml");
                String p=h.node("submit_exact_suggestion")!=null?"submit_exact_suggestion":"submit_product_query";
                h.issue(h.action(p),false,false,true);h.observe("results.xml");
                check(!h.gate.verified(h.completion)&&h.node("open_exact_product")==null,"no actual query means no detail navigation");
            });
            one("unadmitted_purchase_control_refused_by_domain",()->{
                Harness h=new Harness("purchase");h.ready();
                for(NativeAppEvidence.Node n:h.frame.nodes)if(n.clickable&&!h.session.domain().clickIds.contains(n.id)){
                    ActionDecision a=ActionDecision.parse(new JSONObject().put("action","click").put("package",PKG).put("observation_id",h.frame.observationId)
                            .put("node_id",n.id).put("node_label",n.label).toString(),ActionDecision.IME_ACTION_SCHEMA);
                    refuses(()->h.session.domain().requireCurrent(a));
                }
                check(h.session.domain().clickIds.isEmpty(),"no purchase control offered");
            });
            one("unstable_final_frame_cannot_complete",()->{Harness h=new Harness("unstable");h.ready();h.claim(false);check(!Boolean.TRUE.equals(h.terminal(true,true,h.cleanup()).get("completion_verified")),"unstable candidate denied");});
            one("unknown_cleanup_cannot_complete",()->{Harness h=new Harness("cleanup");h.ready();h.claim(true);check(!Boolean.TRUE.equals(h.terminal(false,true,h.cleanup()).get("completion_verified")),"cleanup retained");});
            one("unreleased_background_cannot_complete",()->{Harness h=new Harness("release");h.ready();h.claim(true);check(!Boolean.TRUE.equals(h.terminal(true,false,h.cleanup()).get("completion_verified")),"release retained");});
            one("foreign_profile_cleanup_cannot_complete",()->{Harness h=new Harness("foreign-cleanup");h.ready();h.claim(true);Map<String,Object> c=h.cleanup();c.put("full_uid",1010999);check(!Boolean.TRUE.equals(h.terminal(true,true,c).get("completion_verified")),"same full UID retained");});
            one("replaced_installed_identity_refused_before_observation",()->{Harness h=new Harness("replaced");h.installedCurrent=false;refuses(()->h.observe("home.xml"));});
        }
        boolean passed=true;for(JSONObject row:cases)passed&=row.getBoolean("passed");
        JSONObject out=new JSONObject().put("schema","hepta.xiaomi-visual-price.host.v1").put("mode",mode).put("all_pass",passed)
                .put("cases",new JSONArray(cases)).put("case_count",cases.size()).put("assertions",assertions).put("phone_operations",0)
                .put("native_model_executed",false).put("business_verified",false).put("synthetic_model_dispatch_and_cleanup_boundaries",true);
        Files.write(output,(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(out.toString());if(!passed)System.exit(1);
    }
}
