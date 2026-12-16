package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Replays original complete PhoneObservation/AX bytes and original model outcomes.
 * Installation and journal are explicit host ports; no Android live node, input,
 * model, or cleanup is executed. Reader mutations and the final unentered return
 * proposal are separately labelled counterfactuals, never edited phone evidence. */
public final class CtripDateStripActualReplay {
    static Path task; static boolean candidate; static int checks;
    static Start start; static final List<String> cases=new ArrayList<String>();
    static final Map<String,String> originals=new TreeMap<String,String>();
    static final Map<Integer,OriginalFrame> frames=new TreeMap<Integer,OriginalFrame>();
    interface Work {void run()throws Exception;}
    static void check(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    static void test(String name,Work work)throws Exception{cases.add(name);try{work.run();}catch(Throwable e){throw new AssertionError(name,e);}}
    static void rejects(Work work)throws Exception{boolean rejected=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException e){rejected=true;}check(rejected,"production boundary refuses");}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return (Map<String,Object>)x;}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static String sha(byte[] b)throws Exception{StringBuilder out=new StringBuilder();for(byte c:MessageDigest.getInstance("SHA-256").digest(b))out.append(String.format(Locale.ROOT,"%02x",c&255));return out.toString();}
    static byte[] bytes(Path p)throws Exception{byte[] b=Files.readAllBytes(p);String h=sha(b),old=originals.put(p.toAbsolutePath().toString(),h);check(old==null||old.equals(h),"original bytes remain unchanged");return b;}
    static Map<String,Object> json(byte[] b){return new JSONObject(new String(b,StandardCharsets.UTF_8)).toMap();}
    static Map<String,Object> read(String name)throws Exception{return json(bytes(task.resolve(name)));}
    static boolean same(Object a,Object b){return NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b));}

    static final class Start {
        final String taskId; final BackgroundTaskTarget target; final BackgroundSession.Selection selection;
        final TaskAuthorization authorization; final String selectionSha; final ProfileTarget profile;
        Start(Path settings)throws Exception{
            Map<String,Object> owner=read("owner.json"),execution=map(map(owner.get("task_authorization")).get("execution_target"));
            Map<String,Object> resolution=map(execution.get("automatic_target_resolution"));
            String instruction=s(owner,"instruction");taskId=s(owner,"task_id");
            BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(new String(bytes(settings),StandardCharsets.UTF_8));
            check("0164fdad92e84654ca23512b20dda950ae8ebf2c932a7e43918d7990062589dc".equals(saved.sha256)
                    &&saved.sha256.equals(resolution.get("saved_target_list_sha256")),"production decode verifies captured complete saved targets");
            TaskAuthorization initial=TaskAuthorization.parse(instruction);
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(instruction,saved,initial);
            BackgroundAutoTargetPreferences.Entry e=r.choose(s(resolution,"selected_instance"));
            target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,r.confirm(e,s(resolution,"start_nonce"),
                    s(resolution,"actual_runtime_generation_id"),s(resolution,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);
            selectionSha=NativeAppObservation.selectionSha(selection);profile=target.profileTarget;
            check(target.targetSha256.equals(execution.get("target_sha256")),"actual original execution target");
            check(authorization.sha256.equals(owner.get("task_authorization_sha256")),"actual original task authorization");
            check(target.nativeGoal.contractSha256.equals(map(execution.get("native_goal")).get("contract_sha256")),"actual complete owner goal");
            check("2026-12-12".equals(target.nativeGoal.departureDate.toString()),"owner date is retained, not inferred from loading strip");
        }
    }

    static final class OriginalFrame {
        final Map<String,Object> page,phone,receipt;
        final byte[] phoneBytes,receiptBytes;
        final ObservationCaptureEvidence capture; final NativeAppEvidence.Frame frame;
        OriginalFrame(int ordinal)throws Exception{
            page=read(String.format(Locale.ROOT,"native-app-page-%04d.json",ordinal));
            Map<String,Object> f=map(page.get("frame"));String id=s(f,"observation_id");
            phoneBytes=bytes(task.resolve("native-app-frame-"+id+".json"));phone=json(phoneBytes);
            check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"complete original PhoneObservation record hash");
            Map<String,Object> meta=map(phone.get("capture"));
            receiptBytes=bytes(task.resolve(s(meta,"receipt_file")));receipt=json(receiptBytes);
            check(sha(receiptBytes).equals(meta.get("receipt_sha256"))&&receiptBytes.length==n(meta,"receipt_bytes"),"complete original sealed AX pair hash and length");
            String kind=s(phone,"capture_kind");
            if(ObservationCaptureEvidence.NATIVE_AX.equals(kind))capture=ObservationCaptureEvidence.fromSealedNativeAx(receipt,receiptBytes,s(meta,"receipt_sha256"));
            else if(ObservationCaptureEvidence.NATIVE_AX_FORM_HISTORY.equals(kind))capture=ObservationCaptureEvidence.fromSealedNativeAxFormHistory(receipt,receiptBytes,s(meta,"receipt_sha256"));
            else if(ObservationCaptureEvidence.NATIVE_AX_HOME_HISTORY.equals(kind))capture=ObservationCaptureEvidence.fromSealedNativeAxHomeHistory(receipt,receiptBytes,s(meta,"receipt_sha256"));
            else throw new AssertionError("unexpected actual capture kind "+kind);
            capture.requireHistoricalPublication(meta);
            Map<String,Object> background=map(phone.get("background_session")),w=map(background.get("actual_profile_window"));
            check(start.profile.same(ProfileTarget.fromWire(s(background,"profile_target_wire"))),"actual full profile target wire");
            WindowOwnership owner=new WindowOwnership(start.profile,s(w,"generation"),(int)n(w,"display_id"),(int)n(w,"window_id"),
                    (int)n(w,"task_id"),(int)n(w,"parent_task_id"),s(w,"task_token_id"),s(w,"proof_id"),
                    (int)n(w,"user_id"),n(w,"user_serial"),(int)n(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
            check(owner.evidence().get("proof_sha256").equals(w.get("proof_sha256")),"exact original typed window proof");
            List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
            for(Object raw:(List<?>)phone.get("nodes")){
                Map<String,Object> row=map(raw),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
                String text=row.containsKey("text")?s(row,"text"):"",desc=row.containsKey("description")?s(row,"description"):"";
                String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?s(row,"child_text"):"";
                Set<String> dirs=new TreeSet<String>();for(Object d:(List<?>)row.get("scroll_directions"))dirs.add((String)d);
                List<?> b=(List<?>)row.get("bounds");
                nodes.add(new NativeAppEvidence.Node(s(row,"id"),s(row,"package"),s(row,"class_name"),row.containsKey("view_id")?s(row,"view_id"):"",
                        text,desc,s(pos,"path"),s(pos,"parent_class"),s(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                        ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                        !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                        Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),
                        (Boolean)sel.get("selected"),(Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
            }
            Map<String,Object> binding=map(receipt.get("binding")),collection=map(phone.get("collection"));
            check(!Boolean.TRUE.equals(phone.get("nodes_truncated"))&&n(collection,"retained_nodes")==nodes.size()
                    &&n(collection,"pending_nodes_at_stop")==0&&n(collection,"child_slots_omitted_by_traversal_limit")==0
                    &&n(collection,"nodes_omitted_by_node_limit")==0&&n(collection,"nodes_omitted_by_text_limit")==0,"complete retained collection");
            frame=new NativeAppEvidence.Frame(start.taskId,start.target.ownerSha256,start.target.targetSha256,start.authorization.sha256,start.selectionSha,
                    id,s(binding,"package"),s(binding,"background_generation"),s(binding,"app_tree_sha256"),s(binding,"observation_state_sha256"),
                    null,sha(phoneBytes),s(f,"completion_frame_sha256"),(int)n(binding,"display_id"),(int)n(binding,"window_id"),(int)n(binding,"rotation"),
                    (int)n(binding,"width"),(int)n(binding,"height"),(int)n(binding,"left"),(int)n(binding,"top"),(int)n(binding,"right"),(int)n(binding,"bottom"),
                    n(binding,"captured_elapsed_ms"),false,true,nodes,(int)n(f,"window_type"),Boolean.TRUE.equals(f.get("window_metadata_observed")),owner,capture);
            check(same(frame.evidence(),f),"full production Frame evidence equals original producer evidence");
            check(frame.displayId==162&&frame.profileWindow.userId==10&&frame.profileWindow.fullUid==1010367,"same actual isolated profile/display");
        }
    }

    static final class H {
        final TaskAuthorization.Gate owner=start.authorization.bind(start.taskId);
        final NativeAppSession session;
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        H()throws Exception{
            NativeAppEvidence.Frame f=frames.get(1).frame;
            session=new NativeAppSession(start.taskId,owner,start.selection,new NativeAppEvidence.Installed(start.profile),start.selectionSha,
                    f.generation,f.displayId,()->{},(name,value)->{Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("name",name);e.put("value",NativeAppEvidence.immutableMap(value));journal.add(e);});
        }
        Map<String,Object> progress(){
            for(int i=journal.size()-1;i>=0;i--){Map<String,Object> e=map(journal.get(i).get("value"));if(e.containsKey("progress"))return map(e.get("progress"));}
            throw new AssertionError("actual production journal progress missing");
        }
        void sixOriginalActions()throws Exception{
            for(int i=1;i<=6;i++){
                OriginalFrame f=frames.get(i);session.observed(f.frame);
                Map<String,Object> a=map(read(String.format(Locale.ROOT,"native-app-outcome-%02d.json",i)).get("attempt"));
                check(same(a.get("before"),f.frame.evidence()),"original outcome/frame sequence "+i);
                Map<String,Object> model=read(String.format(Locale.ROOT,"step-%02d-model-0.json",i));
                ActionDecision action=ActionDecision.parse(s(model,"raw_text"),ActionDecision.IME_ACTION_SCHEMA);
                String run=s(a,"model_run_id");check(run.equals(model.get("run_id")),"original model run "+i);
                check(action.action.equals(a.get("action"))&&Objects.equals(action.nodeId,a.get("node_id"))
                        &&Objects.equals(action.nodeLabel,a.get("node_label"))&&f.frame.observationId.equals(action.observationId),"exact original model action "+i);
                owner.check(action,run);session.beforeModelAction(i,action,run,n(a,"dispatch_started_elapsed_ms"));
                Map<String,Object> outcome=map(a.get("actual_action_receipt"));
                byte[] originalAction=bytes(task.resolve(String.format(Locale.ROOT,"step-%02d-action.json",i)));
                check(sha(originalAction).equals(outcome.get("step_action_record_sha256")),"actual durable action receipt "+i);
                // Existing public consumer accepts recorded booleans; this host replay does
                // not emulate the Android worker/NodeRef or claim a new live dispatch.
                session.modelActionOutcome(action,run,Boolean.TRUE.equals(outcome.get("accepted")),Boolean.TRUE.equals(outcome.get("dispatched")),
                        Boolean.TRUE.equals(outcome.get("stale")),s(outcome,"step_action_record_sha256"),n(a,"dispatch_finished_elapsed_ms"));
            }
        }
    }
    static NativeAppEvidence.Node modified(NativeAppEvidence.Node n,String text,String desc,String viewId,String path,int[] b,Boolean clickable){
        String t=text==null?n.text:text,d=desc==null?n.description:desc;
        return new NativeAppEvidence.Node(n.id,n.packageName,n.className,viewId==null?n.viewId:viewId,t,d,path==null?n.path:path,n.parentClass,
                n.signature,ObservedTargetLabels.project(!t.trim().isEmpty()?t:d),b==null?n.left:b[0],b==null?n.top:b[1],b==null?n.right:b[2],b==null?n.bottom:b[3],
                n.enabled,n.password,clickable==null?n.clickable:clickable,n.editable,n.scrollable,n.selected,n.checkable,n.checked,n.scrollDirections);
    }
    // Counterfactual reader-only values. Never re-label modified nodes as the
    // captured AX pair and never submit these values to the actual Session replay.
    static NativeAppEvidence.Frame counterfactual(List<NativeAppEvidence.Node> nodes,String owner,boolean complete,boolean truncated){
        NativeAppEvidence.Frame f=frames.get(7).frame;
        return new NativeAppEvidence.Frame(f.taskId,owner==null?f.ownerSha:owner,f.targetSha,f.authorizationSha,f.selectionSha,f.observationId,f.packageName,f.generation,
                f.treeSha,f.stateSha,NativeAppEvidence.hash("explicit synthetic counterfactual screen"),NativeAppEvidence.hash("explicit synthetic counterfactual PhoneObservation"),f.completionFrameSha,
                f.displayId,f.windowId,f.rotation,f.width,f.height,f.left,f.top,f.right,f.bottom,f.capturedElapsedMs,truncated,complete,nodes,1,true,f.profileWindow,null);
    }
    static NativeCtripFlightPage.Page withDay(String text){
        List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>(frames.get(7).frame.nodes);
        for(int i=0;i<nodes.size();i++)if("n20".equals(nodes.get(i).id))nodes.set(i,modified(nodes.get(i),text,null,null,null,null,null));
        return NativeCtripFlightPage.inspect(start.target.nativeGoal,counterfactual(nodes,null,true,false));
    }
    static ActionDecision returnProposal(NativeAppEvidence.Frame f)throws Exception{
        return ActionDecision.parse(new JSONObject().put("action","click").put("package",f.packageName).put("observation_id",f.observationId)
                .put("node_id","n0").put("node_label","返回").toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("candidate|baseline OUT TASK SAVED_SETTINGS");
        candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("mode");
        task=Paths.get(args[2]);start=new Start(Paths.get(args[3]));
        for(int i=1;i<=9;i++)frames.put(i,new OriginalFrame(i));
        test("actual_complete_pair_original_09_is_preserved",()->{
            NativeAppEvidence.Frame f=frames.get(7).frame;
            check("09".equals(f.byId.get("n20").text),"actual source is leading-zero 09");
            NativeCtripFlightPage.Page p=NativeCtripFlightPage.inspect(start.target.nativeGoal,f);
            if(candidate){
                check(NativeCtripFlightPage.RESULTS.equals(p.phase)&&"no_complete_admitted_economy_card".equals(p.missing),"complete loading result route/date accepted, no fare invented");
                check(p.quotes.isEmpty()&&p.dates.size()==5,"actual five dates, zero flight cards");
                check(LocalDate.of(2026,12,8).equals(p.displayedMonthDay(LocalDate.of(2026,12,8))),"actual original queried date 12-08");
                check("09".equals(p.dates.get(1).date.text),"raw date fact is not normalized away");
            }else check(NativeCtripFlightPage.UNAVAILABLE.equals(p.phase)&&p.missing.endsWith("literal calendar day required"),"frozen155 reproduces exact actual provider rejection");
        });
        test("actual_six_actions_then_loading_and_login_use_existing_session_chain",()->{
            H h=new H();h.sixOriginalActions();NativeAppSession.PendingObservation pending=h.session.pendingObservation();
            check(pending!=null&&pending.deadline()==2081283427L,"unchanged original 45-second query transition deadline");
            check(frames.get(7).frame.capturedElapsedMs< pending.deadline(),"actual loading within original transition");
            h.session.observed(frames.get(7).frame);
            check(!h.session.domain().resultReady,"loading 12-08 is never requested 12-12 flight completion");
            check(candidate?!pending.required():pending.required(),"only complete recognized original date strip closes transition");
            if(candidate)check("2026-12-08".equals(h.progress().get("last_query_date")),"actual queried date enters existing history");
            h.session.observed(frames.get(8).frame);
            check(NativeCtripFlightPage.LOGIN_REQUIRED.equals(h.session.domain().phase),"actual later login recognized");
            check(candidate?h.session.domain().clickIds.equals(Collections.singleton("n0")):h.session.domain().clickIds.isEmpty(),"only existing once-return becomes available");
            check(!h.session.domain().resultReady&&!h.session.domain().backAllowed&&h.session.domain().editValues.isEmpty(),"no booking, credential, generic-back or result authority");
            if(candidate)h.session.requireModelPlanning();else rejects(()->h.session.requireModelPlanning());
            check(((List<?>)h.progress().get("explicit_query_attempt_dates")).equals(Collections.singletonList("2026-12-08")),"query not replayed or promoted to target date");
        });
        test("actual_login_unique_return_still_requires_original_query_history",()->{
            NativeCtripFlightPage.Page p=NativeCtripFlightPage.inspect(start.target.nativeGoal,frames.get(8).frame);
            NativeAppEvidence.Node n=NativeCtripFlightPage.loginReturnControl(p);
            check(n!=null&&"n0".equals(n.id)&&n.enabled&&n.clickable&&"返回".equals(n.label),"production reader qualifies exact actual return");
            H h=new H();h.session.observed(frames.get(7).frame);h.session.observed(frames.get(8).frame);
            check(h.session.domain().clickIds.isEmpty(),"actual login by itself cannot create query/return authority");
        });
        if(candidate)test("counterfactual_unentered_return_reservation_is_not_refunded",()->{
            H h=new H();h.sixOriginalActions();h.session.observed(frames.get(7).frame);h.session.observed(frames.get(8).frame);
            ActionDecision a=returnProposal(frames.get(8).frame);String run=NativeAppEvidence.hash("explicit host-only return proposal").substring(0,32);
            h.owner.check(a,run);long at=frames.get(8).frame.capturedElapsedMs+1;
            h.session.beforeModelAction(7,a,run,at);
            h.session.modelActionOutcome(a,run,false,false,true,NativeAppEvidence.hash("explicit host-only unentered return receipt"),at+1);
            h.session.observed(frames.get(9).frame);
            check(Boolean.TRUE.equals(h.progress().get("flight_login_exit_attempted"))&&h.session.domain().clickIds.isEmpty(),"original shared once budget remains spent after stale");
            check(!h.session.domain().resultReady,"counterfactual return has no outcome/flight claim");
        });
        for(final String bad:Arrays.asList("0","00","009","0009","32","-9","+9"," 09","09 ","9\n","９","٠٩","9日","9.0","010"))
            test("counterfactual_day_format_rejected_"+cases.size(),()->check(NativeCtripFlightPage.UNAVAILABLE.equals(withDay(bad).phase),"not a literal calendar day: "+bad));
        test("counterfactual_unpadded_legacy_day_remains_accepted",()->check(NativeCtripFlightPage.RESULTS.equals(withDay("9").phase)
                &&LocalDate.of(2026,12,8).equals(withDay("9").displayedMonthDay(LocalDate.of(2026,12,8))),"legacy day format preserves complete strip"));
        test("counterfactual_nonconsecutive_date_never_proves_query",()->{
            NativeCtripFlightPage.Page p=withDay("10");check(p.resolvedDates(LocalDate.of(2026,12,8)).isEmpty()&&p.displayedMonthDay(LocalDate.of(2026,12,8))==null,"all actual date cells must remain consecutive");
        });
        test("counterfactual_second_full_date_is_rejected",()->check(NativeCtripFlightPage.UNAVAILABLE.equals(withDay("12-09").phase),"only one full month/day"));
        test("counterfactual_owner_and_collection_boundaries_remain",()->{
            NativeAppEvidence.Frame f=frames.get(7).frame;
            check(NativeCtripFlightPage.UNAVAILABLE.equals(NativeCtripFlightPage.inspect(start.target.nativeGoal,counterfactual(f.nodes,NativeAppEvidence.hash("other owner"),true,false)).phase),"foreign owner");
            check(NativeCtripFlightPage.UNAVAILABLE.equals(NativeCtripFlightPage.inspect(start.target.nativeGoal,counterfactual(f.nodes,null,false,false)).phase),"incomplete census");
            check(NativeCtripFlightPage.UNAVAILABLE.equals(NativeCtripFlightPage.inspect(start.target.nativeGoal,counterfactual(f.nodes,null,true,true)).phase),"truncated census");
        });
        for(final String change:Arrays.asList("row","overlap","parent","not_clickable","route"))test("counterfactual_strip_"+change+"_rejected",()->{
            List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>(frames.get(7).frame.nodes);
            NativeCtripFlightPage.Page original=withDay("9");NativeAppEvidence.Node c=original.dates.get(1).control;
            for(int i=0;i<nodes.size();i++){
                NativeAppEvidence.Node x=nodes.get(i);if("n20".equals(x.id))x=modified(x,"9",null,null,null,null,null);
                if(x.id.equals(c.id)){
                    if("row".equals(change))x=modified(x,null,null,null,null,new int[]{x.left,x.top-1,x.right,x.bottom},null);
                    if("overlap".equals(change))x=modified(x,null,null,null,null,new int[]{0,x.top,x.right,x.bottom},null);
                    if("parent".equals(change))x=modified(x,null,null,null,"0/0/999/1",null,null);
                    if("not_clickable".equals(change))x=modified(x,null,null,null,null,null,false);
                }
                if("route".equals(change)&&"n31".equals(x.id))x=modified(x,"南京",null,null,null,null,null);
                nodes.set(i,x);
            }
            check(NativeCtripFlightPage.UNAVAILABLE.equals(NativeCtripFlightPage.inspect(start.target.nativeGoal,counterfactual(nodes,null,true,false)).phase),"unchanged complete strip/route guard "+change);
        });
        for(Map.Entry<String,String> e:originals.entrySet())check(e.getValue().equals(sha(Files.readAllBytes(Paths.get(e.getKey())))),"all original fixture bytes unchanged");
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.ctrip-date-strip-actual-replay.v1");report.put("passed",true);
        report.put("mode",args[0]);report.put("cases",cases.size());report.put("assertions",checks);report.put("case_names",cases);report.put("fixture_files",originals);
        report.put("phone_operations",0);report.put("Android_dispatch_or_live_node_validation_executed",false);report.put("business_goal_complete",false);
        report.put("actual_full_Frame_and_AX_bytes_checked",true);report.put("original_model_outcomes_replayed",6);
        report.put("explicit_host_ports",Arrays.asList("installed reader", "durable journal", "existing recorded outcome consumer; no Android worker"));
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("mode",args[0]).put("cases",cases.size()).put("assertions",checks));
    }
}
