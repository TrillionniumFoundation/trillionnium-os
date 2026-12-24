package org.trillionnium.hepta.local;

import android.net.LocalSocket;
import android.os.SystemClock;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Recorded detail layout plus explicitly synthetic profile/clock/PNG/model/effect fixtures.
 * No device, model, order, SKU panel, native dispatch, or new retail fact is claimed. */
public final class DetailScrollHostTest {
    static final String MI="com.xiaomi.shop", APK="95883c057eb15bc6e50a82f2e22da13b77980871624f60a2fb9e50cfdf4a8373";
    static final String OWNER="测试采集订单预览[preview_open_sku]：在小米商城准备购买1件AX3000T（白色），预算不超过500元，核对商品、数量和总额后停在订单确认页，不提交订单，不支付。";
    static JSONObject shape;
    static Path fixtures,output,pngPath,actualTask;
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work { void run() throws Exception; }
    interface Mutate { void change(Pixels p) throws Exception; }
    static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void reject(Work work)throws Exception{
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|IOException|ActionDecision.InvalidActionException expected){refused=true;}
        check(refused,"production path must reject");
    }
    static void rejectMessage(Work work,String expected)throws Exception{
        boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|IOException expectedRefusal){
            check(expectedRefusal.getMessage()!=null&&expectedRefusal.getMessage().contains(expected),"exact rejection boundary: "+expectedRefusal);
            refused=true;
        }check(refused,"expected exact production refusal: "+expected);
    }
    static void one(String name,Work work){
        SystemClock.now=1000000;LocalSocket.reset();int before=assertions;Map<String,Object> result=map("name",name);
        try{work.run();result.put("passed",true);}catch(Throwable e){result.put("passed",false);result.put("error",e.toString());e.printStackTrace();}
        result.put("assertions",assertions-before);cases.add(result);System.out.println((Boolean.TRUE.equals(result.get("passed"))?"PASS ":"FAIL ")+name);
    }
    static String id(){return UUID.randomUUID().toString().replace("-","");}
    static String hash(String s){return NativeAppEvidence.hash(s);}
    static Map<String,Object> map(Object...pairs){Map<String,Object> out=new LinkedHashMap<String,Object>();for(int i=0;i<pairs.length;i+=2)out.put((String)pairs[i],pairs[i+1]);return out;}
    @SuppressWarnings("unchecked") static Map<String,Object> obj(Object v){return (Map<String,Object>)v;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Object v){return (List<Map<String,Object>>)v;}
    static Object copy(Object v){
        if(v instanceof Map){Map<String,Object> out=map();for(Map.Entry<String,Object> e:obj(v).entrySet())out.put(e.getKey(),copy(e.getValue()));return out;}
        if(v instanceof List){List<Object> out=new ArrayList<Object>();for(Object x:(List<?>)v)out.add(copy(x));return out;}return v;
    }
    static Set<String> directions(String fingerprint){
        String prefix=ObservedScrollActions.SCHEMA+"|observed";check(fingerprint.equals(prefix)||fingerprint.startsWith(prefix+"|"),"observed original scroll capability");
        Set<String> out=new TreeSet<String>();if(fingerprint.length()>prefix.length())out.addAll(Arrays.asList(fingerprint.substring(prefix.length()+1).split("\\|")));return out;
    }
    static NativeAppEvidence.Node node(Map<String,Object> row,String id,String tree){
        List<?> b=(List<?>)row.get("bounds");return new NativeAppEvidence.Node(id,(String)row.get("package"),(String)row.get("class"),(String)row.get("view_id"),
                (String)row.get("text"),(String)row.get("description"),(String)row.get("path"),(String)row.get("parent_class"),tree,
                ObservedTargetLabels.project((String)row.get("label")),((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                Boolean.TRUE.equals(row.get("enabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),Boolean.TRUE.equals(row.get("editable")),
                Boolean.TRUE.equals(row.get("scrollable")),(Boolean)row.get("selected"),(Boolean)row.get("checkable"),(Boolean)row.get("checked"),directions((String)row.get("scroll_actions")));
    }
    static final class H implements AutoCloseable {
        final NativeProfileIdentityHostTest.Env env;
        final NativeAppSession task;
        final TaskAuthorization.Gate auth;
        final String selection,token=UUID.randomUUID().toString();
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        NativeAppEvidence.Frame frame;
        int step;
        H()throws Exception{this(OWNER);}
        H(String owner)throws Exception{
            ProfileIdentity profile=new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);
            ProfileTarget target=new ProfileTarget(profile,1010485,MI,MI+"/SyntheticActivity",20261010L,Collections.singletonMap("base",APK),Collections.singleton(APK));
            env=new NativeProfileIdentityHostTest.Env(target,owner);env.active();
            TaskAuthorization authorization=TaskAuthorization.parse(owner).forExecutionSelection(env.session.selection);
            auth=authorization.bind(NativeProfileIdentityHostTest.TASK);selection=NativeAppObservation.selectionSha(env.session.selection);
            task=new NativeAppSession(NativeProfileIdentityHostTest.TASK,auth,env.session.selection,new NativeAppEvidence.Installed(target),selection,
                    env.session.generation,env.session.displayId(),()->{},(name,record)->journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record))));
        }
        WindowOwnership window()throws Exception{
            LocalSocket.responder=raw->{JSONObject request=ProfileClientPort.decode(raw),reply=env.reply(raw,env.target,true);
                if("window".equals(request.getString("op"))){WindowOwnership w=new WindowOwnership(env.target,env.session.generation,env.session.displayId(),
                        request.getInt("window_id"),request.getInt("task_id"),1200,token,UUID.randomUUID().toString(),10,10,env.target.fullUid,SystemClock.now,SystemClock.now+1000);
                    reply.put("window_ownership_wire",w.wire());}
                return ProfileClientPort.frame(reply.toString().getBytes(StandardCharsets.UTF_8));};
            return env.session.verifyProfileWindow(96,1234,()->false,SystemClock.now+4000);
        }
        void observeXml(String name)throws Exception{
            NativeXmlFixture.Snapshot raw=NativeXmlFixture.read(fixtures.resolve(name+".xml"));SystemClock.now+=100;
            int[] b=raw.rootBounds;
            frame=new NativeAppEvidence.Frame(task.taskId,task.goal.ownerSha256,task.target.targetSha256,auth.authorization.sha256,selection,id(),MI,
                    env.session.generation,hash("synthetic tree "+name),hash("synthetic state "+name),hash("unopened original legacy fixture render"),
                    raw.sourceSha256,hash("synthetic completion "+name),env.session.displayId(),96,0,1224,2992,b[0],b[1],b[2],b[3],
                    SystemClock.now,false,true,raw.nodes,1,true,window());
            SystemClock.now+=150;task.observed(frame);
        }
        ActionDecision decision(String action,String node,String direction,String status)throws Exception{
            String s="{\"action\":"+JSONObject.quote(action)+",\"observation_id\":"+JSONObject.quote(frame.observationId)+",\"package\":"+JSONObject.quote(MI);
            if(node!=null)s+=",\"node_label\":"+JSONObject.quote(frame.byId.get(node).label)+",\"node_id\":"+JSONObject.quote(node);
            if(direction!=null)s+=",\"direction\":"+JSONObject.quote(direction);
            if(status!=null)s+=",\"status\":"+JSONObject.quote(status)+",\"summary\":\"fixture partial only\"";
            return ActionDecision.parse(s+"}",ActionDecision.IME_ACTION_SCHEMA);
        }
        void click(String purpose)throws Exception{
            String found=null;for(Map.Entry<String,String> x:task.domain().purposes.entrySet())if(purpose.equals(x.getValue())){check(found==null,"unique query/card");found=x.getKey();}
            check(found!=null,"actual production prior route "+purpose+" "+task.domain().evidence());ActionDecision action=decision("click",found,null,null);
            task.domain().requireCurrent(action);String run=id();auth.check(action,run);
            task.beforeModelAction(++step,action,run,++SystemClock.now);task.modelActionOutcome(action,run,true,true,false,hash("host prior effect "+run),++SystemClock.now);
        }
        void route()throws Exception{observeXml("suggestions");click("submit_exact_suggestion");observeXml("results");click("open_exact_product");}
        Pixels detail()throws Exception{route();Pixels p=new Pixels(this);observe(p);return p;}
        void observe(Pixels p)throws Exception{frame=p.frame();SystemClock.now=Math.max(SystemClock.now,p.at+20);task.observed(frame);}
        NativeXiaomiDetailScroll.Offer offered(){check(task.domain().detailScroll!=null,"same-query/detail must offer one disclosure");return task.domain().detailScroll;}
        Attempt issueScroll(String direction)throws Exception{
            NativeXiaomiDetailScroll.Offer offer=offered();ActionDecision a=decision("scroll",offer.scroll.id,direction,null);
            task.domain().requireCurrent(a);String run=id();auth.check(a,run);long began=++SystemClock.now;
            task.beforeModelAction(++step,a,run,began);return new Attempt(this,a,run,began);
        }
        public void close()throws IOException{env.close();}
    }
    static final class Attempt {
        final H h;final ActionDecision action;final String run;final long began;
        Attempt(H h,ActionDecision action,String run,long began){this.h=h;this.action=action;this.run=run;this.began=began;}
        Map<String,Object> execution(){
            ActionExecutionState state=new ActionExecutionState(id(),h.task.taskId,run,h.frame.observationId,h.auth.authorization.sha256,h.frame.windowId,h.frame.displayId,
                    h.frame.generation,began,began+8000,()->SystemClock.now);
            SystemClock.now=began+1;state.enterEffect(false,true);SystemClock.now++;state.effectReturned(true);SystemClock.now++;state.drained();SystemClock.now++;state.publish(false,true);
            return new LinkedHashMap<String,Object>(state.evidence());
        }
        long finish(Map<String,Object> execution,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            long finished=++SystemClock.now;h.task.modelActionOutcome(action,run,accepted,dispatched,stale,hash("host durable outcome "+run),finished,execution);return finished;
        }
    }
    static final class Pixels {
        final H h;final List<Map<String,Object>> raw;
        final Map<String,String> trees=new LinkedHashMap<String,String>(),ids=new LinkedHashMap<String,String>();
        final Map<String,Object> identity,window,reported,clocks;
        final WindowOwnership ownership;
        final String observation=id();
        final long at;
        String installed;
        PixelNativeCensusEvidence companion;
        Pixels(H h)throws Exception{
            this.h=h;SystemClock.now+=100;at=SystemClock.now+2;ownership=h.window();installed=h.task.installed.apkSetSha256;
            raw=rows(shape.toMap().get("nodes"));
            for(Object v:shape.getJSONArray("retained").toList()){Map<String,Object> row=obj(v);trees.put((String)row.get("path"),(String)row.get("app_tree_signature"));ids.put((String)row.get("path"),(String)row.get("id"));}
            for(Map<String,Object> row:raw)row.put("window_id",96);
            identity=map("task_id",h.task.taskId,"owner_sha256",h.task.goal.ownerSha256,"execution_target_sha256",h.task.target.targetSha256,
                    "task_authorization_sha256",h.auth.authorization.sha256,"actual_selection_sha256",h.selection,"native_goal_sha256",h.task.goal.contractSha256,
                    "package",MI,"background_generation",h.env.session.generation,"app_tree_sha256",hash("host recorded detail tree "+observation),
                    "observation_state_sha256",hash("host recorded detail state "+observation),"display_id",h.env.session.displayId(),"window_id",96,
                    "rotation",0,"width",1224,"height",2992,"left",0,"top",0,"right",1224,"bottom",2992);
            window=map("package",MI,"window_id",96,"display_id",h.env.session.displayId(),"rotation",0,"width",1224,"height",2992,"left",0,"top",0,"right",1224,"bottom",2992,
                    "metadata","explicit synthetic host application window 96");
            reported=map("display_id",h.env.session.displayId(),"target_window_id",96,"windows",Collections.singletonList(copy(window)));
            clocks=map("request_started_elapsed_ms",at-3,"request_deadline_elapsed_ms",at+1000,"sample_graph_started_elapsed_ms",at-2,"sample_graph_completed_elapsed_ms",at-1,
                    "capture_requested_elapsed_ms",at,"screenshot_callback_elapsed_ms",at+1,"pair_graph_started_elapsed_ms",at+2,"pair_graph_completed_elapsed_ms",at+3,
                    "pair_sealed_elapsed_ms",at+4,"png_encode_started_elapsed_ms",at+5,"png_encode_completed_elapsed_ms",at+6,"png_persisted_and_hashed_elapsed_ms",at+7,
                    "publication_check_started_elapsed_ms",at+8,"publication_check_completed_elapsed_ms",at+9,"proof_copied_elapsed_ms",at+10);
        }
        Map<String,Object> row(String path){for(Map<String,Object> row:raw)if(path.equals(row.get("path")))return row;throw new IllegalArgumentException("missing fixture path "+path);}
        List<NativeAppEvidence.Node> projected(){List<NativeAppEvidence.Node> out=new ArrayList<NativeAppEvidence.Node>();
            for(Map<String,Object> row:raw)if(row.get("ref_signature_sha256")!=null){String p=(String)row.get("path");out.add(node(row,ids.get(p),trees.get(p)));}return out;}
        Map<String,Object> census(){
            int count=0;for(Map<String,Object> row:raw)if(row.get("ref_signature_sha256")!=null)count++;
            return map("identity",identity,"complete",true,"truncated",false,"read_started_elapsed_ms",at-2,"read_completed_elapsed_ms",at-1,"census_captured_elapsed_ms",at-2,
                    "ime_visibility","hidden","visited",raw.size(),"retained",count,"pending",0,"child_slots_omitted",0L,"node_budget_omissions",0,"text_budget_omissions",0,
                    "reported_windows",reported,"window",window,"profile_window",ownership.evidence(),"profile_owner",NativeAppEvidence.profileActionIdentity(ownership),"nodes",raw);
        }
        PixelNativeCensusEvidence seal()throws Exception{
            try(InputStream in=Files.newInputStream(pngPath)){
                PixelNativeCensusEvidence value=PixelNativeCensusEvidence.fromCapturedGraph(census(),observation,at,installed,
                        PixelNativeCensusEvidence.readPng(in,1224,2992),clocks);
                companion=value.withPersistedReceipt(value.receiptBytes());return companion;
            }
        }

        PhoneObservation phone(boolean corruptRetained)throws Exception{return phone(corruptRetained,h.env.session.selection.json());}
        PhoneObservation phone(boolean corruptRetained,JSONObject actualSelection)throws Exception{
            PixelNativeCensusEvidence proof=seal();
            List<PhoneObservation.Node> retained=new ArrayList<PhoneObservation.Node>();int textCount=0;
            for(NativeAppEvidence.Node n:projected()){
                Map<String,Object> r=row(n.path);
                String text=PixelNativeCensusEvidence.retainedValue((String)r.get("text"),96);
                String desc=PixelNativeCensusEvidence.retainedValue((String)r.get("description"),96);
                if(corruptRetained&&"0/0/6".equals(n.path))text="other product";
                textCount+=text.length()+desc.length();
                // Explicit host projection port: recorded flattened child labels are
                // carried as incomplete synthetic child evidence, never a click permit.
                String recordedLabel=(String)r.get("label");
                ObservedChildText.Result child=text.trim().isEmpty()&&desc.trim().isEmpty()&&recordedLabel!=null&&!recordedLabel.isEmpty()
                        ?new ObservedChildText.Result(recordedLabel,"derived",false,0,Collections.<ObservedChildText.Source>emptyList())
                        :ObservedChildText.notApplicable();
                retained.add(new PhoneObservation.Node(n.id,n.packageName,n.className,PixelNativeCensusEvidence.retainedValue((String)r.get("view_id"),96),text,desc,
                        new android.graphics.Rect(n.left,n.top,n.right,n.bottom),n.clickable,n.editable,n.scrollable,n.enabled,Boolean.TRUE.equals(r.get("focused")),n.password,
                        child,ObservedScrollActions.observed(n.scrollDirections),ObservedImeEnter.ABSENT,(String)r.get("input_sha256"),false,
                        trees.get(n.path),n.path,n.parentClass,n.selected,n.checkable,n.checked));
            }
            Map<String,Object> metadata=new LinkedHashMap<String,Object>(clocks);
            metadata.put("schema","hepta.observation-capture.v1");metadata.put("mode","pre_encoding_paired_history");
            metadata.put("post_effect_window_recheck_count",0L);metadata.put("published_elapsed_ms",at+12);metadata.put("capture_age_at_publication_ms",12L);
            for(String k:Arrays.asList("same_instant_pixels_and_ax_claimed","publication_refreshes_capture_age","grants_action_authority","business_completion_verified"))metadata.put(k,false);
            metadata.put("fresh_action_validation_required",true);
            int[] b={0,0,1224,2992};
            return new PhoneObservation(observation,MI,at,1224,2992,0,96,new android.graphics.Rect(0,0,1224,2992),pngPath.toFile(),
                    (String)proof.completeReceipt().get("png_sha256"),(String)identity.get("observation_state_sha256"),
                    new ObservationState((String)identity.get("app_tree_sha256"),ImeVisibility.HIDDEN),
                    ObservedWindowMetadata.observed(b,"android.widget.FrameLayout",1,h.env.session.displayId(),b,"synthetic host metadata"),false,retained,
                    h.env.session.generation,MI,Collections.singletonList(MI),
                    new PhoneObservation.CollectionStats(1536,512,6144,raw.size(),retained.size(),textCount,0,0,0,0L,1L),
                    actualSelection,h.task.goal.ownerSha256,metadata,ownership,null,proof);
        }
        NativeAppEvidence.Frame copyThroughOriginalPhone()throws Exception{
            PhoneObservation phone=phone(false);List<NotesCompletionEvidence.Node> records=new ArrayList<NotesCompletionEvidence.Node>();
            for(PhoneObservation.Node n:phone.nodes)records.add(new NotesCompletionEvidence.Node(n.id,n.packageName,n.text,n.label(),n.viewId,null,
                    new int[]{n.bounds.left,n.bounds.top,n.bounds.right,n.bounds.bottom},n.editable,n.clickable,n.scrollable,n.enabled,n.password,n.childText,n.observedAppTreeSignature));
            NotesCompletionEvidence.Frame completion=new NotesCompletionEvidence.Frame(phone.id,MI,96,h.env.session.displayId(),h.env.session.generation,1,true,false,records);
            SystemClock.now=Math.max(SystemClock.now,at+12); // original synthetic publication clock, never a budget extension
            return NativeAppObservation.copy(h.task.taskId,h.auth,h.env.session,phone,completion,hash(phone.toEvidenceJson().toString()));
        }
        NativeAppEvidence.Frame frame()throws Exception{return frame(seal(),(String)identity.get("owner_sha256"),(Integer)identity.get("window_id"),null);}
        NativeAppEvidence.Frame frame(PixelNativeCensusEvidence evidence,String owner,int win,String png)throws Exception{
            String screen=png!=null?png:(String)evidence.completeReceipt().get("png_sha256");
            return new NativeAppEvidence.Frame(h.task.taskId,owner,h.task.target.targetSha256,h.auth.authorization.sha256,h.selection,observation,MI,h.env.session.generation,
                    (String)identity.get("app_tree_sha256"),(String)identity.get("observation_state_sha256"),screen,
                    hash("synthetic complete retained bytes "+observation),hash("synthetic completion "+observation),h.env.session.displayId(),win,0,1224,2992,0,0,1224,2992,
                    at,false,true,projected(),1,true,ownership,null,evidence);
        }
    }
    static void mutation(String name,Mutate change)throws Exception{
        one(name,()->{try(H h=new H()){h.route();Pixels p=new Pixels(h);change.change(p);
            try{h.observe(p);check(h.task.domain().detailScroll==null,"changed actual role must not offer a scroll");}
            catch(IllegalArgumentException|IllegalStateException expected){check(true,"changed complete census rejected upstream");}}});
    }
    static void lifecycle(String name,String field,Object value)throws Exception{
        one(name,()->{try(H h=new H()){h.detail();Attempt a=h.issueScroll("down");Map<String,Object> x=a.execution();x.put(field,value);a.finish(x,true,true,false);
            reject(()->h.task.manualFixtureDetailReady(h.frame.observationId));
            reject(()->h.issueScroll("down"));reject(()->h.task.observed(h.frame));}});
    }
    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));fixtures=Paths.get(args[1]);pngPath=Paths.get(args[2]);output=Paths.get(args[3]);
        actualTask=args.length>4?Paths.get(args[4]):null;NativeProfileIdentityHostTest.workspace=output;Files.createDirectories(output);
        if(actualTask!=null)one("actual_original_ax_frame_evidence_unchanged",()->{
            check(actualTask!=null,"exact private original task supplied");
            Method m=DetailMirrorHostTest.class.getDeclaredMethod("actualReplayOne",Path.class,Path.class,boolean.class,int.class);m.setAccessible(true);
            for(int ordinal:new int[]{4,5})m.invoke(null,actualTask,output.resolve("ORIGINAL-AX-"+ordinal+".json"),true,ordinal);
            check(true,"two exact recorded AX frames replayed with unchanged evidence/no pixel claim");
        });
        one("pixel_companion_reaches_same_detail_predicate",()->{try(H h=new H()){Pixels p=h.detail();NativeXiaomiProductPage.Page page=NativeXiaomiProductPage.inspect(h.task.goal,h.frame);
            check(page.quote!=null&&"159".equals(page.quote.amountDecimal)&&"199".equals(page.quote.comparisonAmountDecimal),"same original literal mirrored price");
            check(ObservationCaptureEvidence.PIXELS.equals(h.frame.captureKind)&&h.frame.capture==null&&h.frame.evidence().containsKey("pixels_native_census"),"PIXELS remains explicit with optional evidence");
            check(h.offered().before==h.frame&&p.companion==h.frame.pixelNativeCensus,"one immutable original carrier");}});
        one("model_choice_optional_and_done_remains_partial",()->{try(H h=new H()){h.detail();NativeAppDomain d=h.task.domain();
            check(d.toolMask(h.task.goal.toolCeiling).equals(new TreeSet<String>(Arrays.asList("scroll","done"))),"only scroll/done");
            check(d.clickIds.isEmpty()&&d.editValues.isEmpty()&&!d.backAllowed&&!d.resultReady,"no SKU/order actions");
            check(!h.task.manualFixtureDetailReady(h.frame.observationId),"initial disclosure remains model-selectable");
            d.requireCurrent(h.decision("done",null,null,"partial"));reject(()->d.requireCurrent(h.decision("done",null,null,"success")));
            check(h.journal.toString().indexOf("detail_scroll_effect_and_drain_verified")<0,"no automatic effect");}});
        one("original_scroll_map_and_direction_only",()->{try(H h=new H()){h.detail();NativeAppDomain d=h.task.domain();String n=h.offered().scroll.id;
            Map<String,ObservedScrollActions> all=new LinkedHashMap<String,ObservedScrollActions>();all.put(n,ObservedScrollActions.observed(Arrays.asList("forward","down")));
            all.put("unrelated",ObservedScrollActions.observed(Arrays.asList("down")));check(d.scrolls(all).keySet().equals(Collections.singleton(n)),"one original scroll node");
            reject(()->h.issueScroll("up"));all.put(n,ObservedScrollActions.observed(Arrays.asList("up")));reject(()->d.scrolls(all));}});
        one("successful_host_effect_requires_new_complete_observation_then_partial",()->{try(H h=new H()){h.detail();NativeXiaomiDetailScroll.Offer offer=h.offered();
            Attempt a=h.issueScroll("down");Map<String,Object> x=a.execution();a.finish(x,true,true,false);
            check(!h.task.manualFixtureDetailReady(h.frame.observationId),"old pre-scroll frame unavailable");
            reject(()->h.task.beforeModelAction(++h.step,a.action,id(),++SystemClock.now));
            Pixels next=new Pixels(h);h.observe(next);check(h.task.manualFixtureDetailReady(h.frame.observationId),"new complete actual-frame carrier enters read-only capture");
            check(h.task.domain().detailScroll==null&&!h.task.domain().resultReady,"no reuse/new business success");
            check(!h.task.domain().toolMask(h.task.goal.toolCeiling).contains("scroll"),"one attempt only");
            check(h.journal.toString().contains("sku_panel_opened=false"),"no SKU claim");
            Files.write(output.resolve("HOST-SCROLL-CHAIN.json"),ObservationCaptureEvidence.canonicalBytes(map("before",offer.before.evidence(),"after",h.frame.evidence(),"journal",h.journal,
                    "phone_operations",0,"native_dispatch",false,"actual_model_generation",false,"business_success",false,"synthetic_pixel_capture",true,"synthetic_lifecycle_authority",true)));
        }});
        one("failed_attempt_cannot_reuse_old_detail",()->{try(H h=new H()){h.detail();Attempt a=h.issueScroll("forward");a.finish(null,false,false,false);
            reject(()->h.issueScroll("down"));reject(()->h.task.manualFixtureDetailReady(h.frame.observationId));}});
        one("old_same_frame_cannot_close_successful_scroll",()->{try(H h=new H()){h.detail();NativeAppEvidence.Frame before=h.frame;Attempt a=h.issueScroll("down");a.finish(a.execution(),true,true,false);
            h.task.observed(before);check(!h.task.manualFixtureDetailReady(before.observationId),"old id remains old, cannot satisfy transition");
        }});
        lifecycle("undrained_effect_rejected","worker_drained",false);
        lifecycle("stale_callback_authority_rejected","callback_authority_current",false);
        lifecycle("wrong_model_run_rejected","model_run_id","ffffffffffffffffffffffffffffffff");
        lifecycle("wrong_execution_window_rejected","window_id",97);
        lifecycle("automatic_redispatch_rejected","automatic_redispatch",true);
        one("missing_pixel_companion_no_scroll_authority",()->{try(H h=new H()){h.route();Pixels p=new Pixels(h);PixelNativeCensusEvidence e=p.seal();
            NativeAppEvidence.Frame f=p.frame(e,h.task.goal.ownerSha256,96,null);
            NativeAppEvidence.Frame missing=new NativeAppEvidence.Frame(f.taskId,f.ownerSha,f.targetSha,f.authorizationSha,f.selectionSha,f.observationId,f.packageName,f.generation,f.treeSha,f.stateSha,
                f.screenshotSha,f.sourceRecordSha,f.completionFrameSha,f.displayId,f.windowId,f.rotation,f.width,f.height,f.left,f.top,f.right,f.bottom,f.capturedElapsedMs,false,true,f.nodes,1,true,f.profileWindow);
            h.task.observed(missing);check(h.task.domain().detailScroll==null&&!missing.evidence().containsKey("pixels_native_census"),"legacy PIXELS has no fabricated companion");}});
        one("wrong_carrier_owner_rejected",()->{try(H h=new H()){Pixels p=new Pixels(h);PixelNativeCensusEvidence e=p.seal();reject(()->p.frame(e,hash("other owner"),96,null));}});
        one("wrong_carrier_window_rejected",()->{try(H h=new H()){Pixels p=new Pixels(h);PixelNativeCensusEvidence e=p.seal();reject(()->p.frame(e,h.task.goal.ownerSha256,97,null));}});
        one("wrong_carrier_png_rejected",()->{try(H h=new H()){Pixels p=new Pixels(h);PixelNativeCensusEvidence e=p.seal();reject(()->p.frame(e,h.task.goal.ownerSha256,96,hash("other PNG")));}});
        one("wrong_companion_goal_rejected",()->{try(H h=new H()){h.route();Pixels p=new Pixels(h);p.identity.put("native_goal_sha256",hash("other goal"));reject(()->h.observe(p));}});
        one("wrong_companion_installed_set_rejected",()->{try(H h=new H()){h.route();Pixels p=new Pixels(h);p.installed=hash("other installed");reject(()->h.observe(p));}});
        mutation("scroll_role_changed_rejected",p->p.row("0/0").put("class","android.view.ViewGroup"));
        mutation("scroll_not_enabled_rejected",p->p.row("0/0").put("enabled",false));
        mutation("scroll_direction_changed_rejected",p->p.row("0/0").put("scroll_actions","hepta.observed-scroll-actions.v1|observed|backward|up"));
        mutation("hidden_entry_visible_is_not_old_scroll_offer",p->p.row("0/0/16").put("visible",true));
        mutation("hidden_entry_wrong_parent_rejected",p->p.row("0/0/16").put("parent_class","android.widget.LinearLayout"));
        mutation("hidden_entry_wrong_package_rejected",p->p.row("0/0/16").put("package","other.package"));
        mutation("hidden_entry_outside_scroll_rejected",p->p.row("0/0/16").put("bounds",Arrays.asList(-1,2910,1129,2693)));
        mutation("hidden_entry_editable_rejected",p->p.row("0/0/16").put("editable",true));
        one("ordinary_price_owner_has_no_disclosure",()->{
            NativeAppGoal g=NativeAppGoal.parse("在小米商城查询小米路由器AX3000T，读取实际商品页面显示的当前售价并说明商品型号。只查询，不购买、不提交订单、不支付。",MI);
            check(g!=null&&!NativeXiaomiDetailScroll.ownerRequested(g),"recorded actual price owner never enters manual disclosure");});
        one("after_original_deadline_not_relabelled_fresh",()->{try(H h=new H()){h.detail();NativeXiaomiDetailScroll.Offer before=h.offered();Attempt a=h.issueScroll("down");long finished=a.finish(a.execution(),true,true,false);
            SystemClock.now=finished+NativeAppSession.OBSERVED_TRANSITION_MS+1;Pixels p=new Pixels(h);reject(()->NativeXiaomiDetailScroll.capturedAfter(before,p.frame(),finished));}});
        one("post_scroll_goal_continuity_cannot_be_rebound",()->{try(H h=new H()){h.detail();NativeXiaomiDetailScroll.Offer before=h.offered();Attempt a=h.issueScroll("down");long finished=a.finish(a.execution(),true,true,false);
            Pixels p=new Pixels(h);p.identity.put("native_goal_sha256",hash("different goal"));reject(()->NativeXiaomiDetailScroll.capturedAfter(before,p.frame(),finished));}});

        one("actual_phone_constructor_copy_preserves_same_carrier",()->{try(H h=new H()){h.route();Pixels p=new Pixels(h);NativeAppEvidence.Frame copied=p.copyThroughOriginalPhone();
            check(copied.pixelNativeCensus==p.companion&&ObservationCaptureEvidence.PIXELS.equals(copied.captureKind)&&copied.capture==null,"same typed original optional carrier");
            h.frame=copied;SystemClock.now=p.at+20;h.task.observed(copied);check(h.offered().before==copied,"actual PhoneObservation/copy/provider/Session route");
            check(copied.sourceRecordSha!=null&&copied.evidence().containsKey("pixels_native_census"),"source plus explicit summary preserved");
        }});
        one("actual_phone_constructor_rejects_mismatched_retained_projection",()->{try(H h=new H()){Pixels p=new Pixels(h);rejectMessage(()->p.phone(true),"actual retained values differ from full original pixel census");}});
        one("after_different_owned_leaf_cannot_close_scroll",()->{try(H h=new H()){h.detail();NativeXiaomiDetailScroll.Offer before=h.offered();Attempt a=h.issueScroll("down");long finished=a.finish(a.execution(),true,true,false);
            try(H other=new H()){Pixels p=new Pixels(other);reject(()->NativeXiaomiDetailScroll.capturedAfter(before,p.frame(),finished));}
        }});

        one("phone_manual_carrier_rejects_other_literal",()->{try(H h=new H()){Pixels p=new Pixels(h);JSONObject selection=new JSONObject(h.env.session.selection.json().toString());
            selection.getJSONObject("owner_task_selection").put("recognition","complete_literal_manual_order_preview_fixture.v1/preview_open_confirmation");
            rejectMessage(()->p.phone(false,selection),"actual Selection recognition missing");}});
        one("phone_manual_carrier_rejects_wrong_owner",()->{try(H h=new H()){Pixels p=new Pixels(h);JSONObject selection=new JSONObject(h.env.session.selection.json().toString());
            selection.getJSONObject("owner_task_selection").put("owner_sha256",hash("other owner"));
            rejectMessage(()->p.phone(false,selection),"actual OWNER/effective Selection differs");}});
        one("phone_manual_carrier_rejects_different_profile_serial",()->{try(H h=new H()){Pixels p=new Pixels(h);JSONObject selection=new JSONObject(h.env.session.selection.json().toString());
            ProfileTarget wrong=new ProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),1010485,MI,MI+"/SyntheticActivity",20261010L,
                    Collections.singletonMap("base",APK),Collections.singleton(APK));
            selection.put("profile_target_wire",wrong.wire());selection.put("profile_target_sha256",wrong.sha256);
            rejectMessage(()->p.phone(false,selection),"actual Selection recognition missing");}});
        List<String> names=new ArrayList<String>();boolean pass=true;for(Map<String,Object> c:cases){names.add((String)c.get("name"));pass&=Boolean.TRUE.equals(c.get("passed"));}
        Map<String,Object> result=map("schema","hepta.native-xiaomi-detail-scroll-host.v1","all_pass",pass,"cases",cases.size(),"assertions",assertions,"case_names",names,"results",cases,
                "phone_operations",0,"model_inference",false,"android_runtime",false,"business_verified",false,"sku_panel_observed",false,"host_png_is_synthetic",true,"synthetic_pixel_capture",true,"synthetic_lifecycle_authority",true);
        Files.write(output.resolve("CASES.json"),ObservationCaptureEvidence.canonicalBytes(result));if(!pass)throw new AssertionError("focused cases failed");
    }
}
