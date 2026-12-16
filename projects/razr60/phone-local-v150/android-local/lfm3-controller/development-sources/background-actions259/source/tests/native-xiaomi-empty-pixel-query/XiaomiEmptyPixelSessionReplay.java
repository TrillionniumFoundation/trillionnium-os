package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Complete production Session/Attempt/guard with original exported facts.
 * Host journal and installation reader are explicit ports; no Android process,
 * live window, current NodeRef, input API, model inference or completion claim.
 * Source bytes and saved preferences must be supplied externally. */
public final class XiaomiEmptyPixelSessionReplay {
    static Path task; static String settings; static boolean candidate;
    static void check(boolean v,String why){XiaomiEmptyPixelActualReplay.check(v,why);}
    static void one(String n,XiaomiEmptyPixelActualReplay.Work w){XiaomiEmptyPixelActualReplay.one(n,w);}
    static Map<String,Object> map(Object x){return XiaomiEmptyPixelActualReplay.map(x);}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static Map<String,Object> read(String name)throws Exception{return XiaomiEmptyPixelActualReplay.json(Files.readAllBytes(task.resolve(name)));}
    static void rejects(XiaomiEmptyPixelActualReplay.Work w)throws Exception{
        boolean no=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){no=true;}
        check(no,"original production boundary must refuse");
    }
    static final class Start {
        final String taskId; final BackgroundTaskTarget target; final BackgroundSession.Selection selection;
        final TaskAuthorization authorization; final String selectionSha; final ProfileTarget profile;
        Start()throws Exception{
            Map<String,Object> owner=read("owner.json"),original=map(map(owner.get("task_authorization")).get("execution_target"));
            Map<String,Object> resolution=map(original.get("automatic_target_resolution"));
            String instruction=s(owner,"instruction");taskId=s(owner,"task_id");
            BackgroundAutoTargetPreferences.Snapshot saved=BackgroundAutoTargetPreferences.decode(settings);
            check(saved.sha256.equals(s(resolution,"saved_target_list_sha256")),"original complete saved preference fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(instruction);
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(instruction,saved,initial);
            BackgroundAutoTargetPreferences.Entry entry=r.choose(s(resolution,"selected_instance"));
            target=BackgroundTaskTarget.resolveAutomaticSelection(instruction,r.confirm(entry,s(resolution,"start_nonce"),
                    s(resolution,"actual_runtime_generation_id"),s(resolution,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);
            authorization=initial.forExecutionSelection(selection);profile=target.profileTarget;
            selectionSha=NativeAppObservation.selectionSha(selection);
            check(target.targetSha256.equals(original.get("target_sha256")),"exact archived execution target");
            check(authorization.sha256.equals(owner.get("task_authorization_sha256")),"exact archived authorization");
            check(target.nativeGoal.contractSha256.equals(map(original.get("native_goal")).get("contract_sha256")),"exact archived native goal");
            Map<String,Object> installed=read("completion-installed-identity.json");
            check(profile.sha256.equals(map(installed.get("profile_target")).get("target_identity_sha256"))
                    &&profile.apkSetSha256.equals(installed.get("apk_set_sha256")),"archived full installation identity agrees");
        }
    }
    static final class H {
        final Start start; final XiaomiEmptyPixelActualReplay.Original original;
        final TaskAuthorization.Gate gate;final NativeAppSession session;
        final PixelNativeCensusEvidence proof;final NativeAppEvidence.Frame frame;
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        final ActionDecision action;final String run;final long issued;final int step;
        boolean installedCurrent=true;
        H(int step,boolean companion)throws Exception{
            this.step=step;start=new Start();original=new XiaomiEmptyPixelActualReplay.Original(task,step);
            Map<String,Object> binding=original.binding,window=map(original.census.get("profile_window"));
            ProfileTarget recorded=ProfileTarget.fromWire(s(map(original.before.get("background_session")),"profile_target_wire"));
            check(recorded.same(start.profile),"original chosen profile wire");
            WindowOwnership ownership=new WindowOwnership(start.profile,s(window,"generation"),(int)n(window,"display_id"),(int)n(window,"window_id"),
                    (int)n(window,"task_id"),(int)n(window,"parent_task_id"),s(window,"task_token_id"),s(window,"proof_id"),
                    (int)n(window,"user_id"),n(window,"user_serial"),(int)n(window,"full_uid"),
                    n(window,"observed_elapsed_ms"),n(window,"expires_elapsed_ms"));
            check(Objects.equals(ownership.evidence().get("proof_sha256"),window.get("proof_sha256")),"original historical window proof fingerprint");
            Map<String,Object> census=map(XiaomiEmptyPixelActualReplay.copy(original.census));
            Map<String,Object> typedOwner=NativeAppEvidence.profileActionIdentity(ownership);
            check(PixelNativeCensusEvidence.fingerprint(census.get("profile_window")).equals(PixelNativeCensusEvidence.fingerprint(ownership.evidence()))
                    &&PixelNativeCensusEvidence.fingerprint(census.get("profile_owner")).equals(PixelNativeCensusEvidence.fingerprint(typedOwner)),
                    "typed numeric rehydration preserves every original window/profile value");
            census.put("profile_window",ownership.evidence());census.put("profile_owner",typedOwner);
            PixelNativeCensusEvidence raw=original.unpersisted(census,original.pngBytes);
            check(Arrays.equals(raw.receiptBytes(),original.receiptBytes),"typed full receipt remains byte exact");
            proof=raw.withPersistedReceipt(original.receiptBytes);
            List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
            for(Object value:(List<?>)original.before.get("nodes")){
                Map<String,Object> node=map(value),pos=map(node.get("native_tree_position")),sel=map(node.get("native_selection_state"));
                Map<String,Object> full=XiaomiEmptyPixelActualReplay.row(census,s(pos,"path"));
                List<?> bounds=(List<?>)node.get("bounds");
                String text=node.containsKey("text")?s(node,"text"):"";
                String desc=node.containsKey("description")?s(node,"description"):"";
                String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(node.get("child_text_status"))?s(node,"child_text"):"";
                label=ObservedTargetLabels.project(label);
                check(Objects.equals(full.get("label"),label),"original retained node label agrees with full census");
                Set<String> dirs=new TreeSet<String>();for(Object d:(List<?>)node.get("scroll_directions"))dirs.add((String)d);
                nodes.add(new NativeAppEvidence.Node(s(node,"id"),s(node,"package"),s(node,"class_name"),
                    node.containsKey("view_id")?s(node,"view_id"):"",text,desc,s(pos,"path"),s(pos,"parent_class"),
                    s(node,"node_app_tree_sha256"),label,((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),
                    ((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue(),
                    !Boolean.TRUE.equals(node.get("disabled")),Boolean.TRUE.equals(node.get("password")),
                    Boolean.TRUE.equals(node.get("clickable")),Boolean.TRUE.equals(node.get("editable")),Boolean.TRUE.equals(node.get("scrollable")),
                    (Boolean)sel.get("selected"),(Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
            }
            Map<String,Object> attempt=map(read(String.format("native-app-attempt-%02d.json",step)).get("attempt"));
            Map<String,Object> originalFrame=map(attempt.get("before"));
            frame=new NativeAppEvidence.Frame(start.taskId,start.target.ownerSha256,start.target.targetSha256,start.authorization.sha256,start.selectionSha,
                    original.id,s(binding,"package"),s(binding,"background_generation"),s(binding,"app_tree_sha256"),s(binding,"observation_state_sha256"),
                    s(binding,"screen_sha256"),s(originalFrame,"phone_observation_record_sha256"),s(originalFrame,"completion_frame_sha256"),
                    (int)n(binding,"display_id"),(int)n(binding,"window_id"),(int)n(binding,"rotation"),
                    (int)n(binding,"width"),(int)n(binding,"height"),(int)n(binding,"left"),(int)n(binding,"top"),(int)n(binding,"right"),(int)n(binding,"bottom"),
                    n(binding,"captured_elapsed_ms"),false,true,nodes,1,true,ownership,null,companion?proof:null);
            check(start.selectionSha.equals(binding.get("actual_selection_sha256")),"original full selection projection");
            gate=start.authorization.bind(start.taskId);
            session=new NativeAppSession(start.taskId,gate,start.selection,new NativeAppEvidence.Installed(start.profile),start.selectionSha,
                    frame.generation,frame.displayId,()->{if(!installedCurrent)throw new IllegalStateException("explicit host installed reader now refuses");},
                    (name,value)->{Map<String,Object> event=new LinkedHashMap<String,Object>();event.put("name",name);event.put("value",NativeAppEvidence.immutableMap(value));journal.add(event);});
            session.observed(frame);
            check("search_input".equals(session.domain().phase),"full production provider recognizes actual empty editor");
            Map<String,Object> model=read(String.format("step-%02d-model-0.json",step));
            run=s(model,"run_id");action=ActionDecision.parse(s(model,"raw_text"),ActionDecision.IME_ACTION_SCHEMA);
            check("type".equals(action.action)&&original.id.equals(action.observationId)&&"AX3000T".equals(action.text),"actual model type instruction unchanged");
            issued=n(attempt,"dispatch_started_elapsed_ms");
        }
        void journal()throws Exception{gate.check(action,run);session.beforeModelAction(step,action,run,issued);}
        NativeAppSession.ActionGuard guard()throws Exception{return session.actionGuard(action,run,frame.observationId,issued,issued+7000);}
    }
    static String fullRef(NativeActionSnapshotCheck.Snapshot snap,NativeActionSnapshotCheck.Node node)throws Exception{
        Method child=NativeActionSnapshotCheck.class.getDeclaredMethod("searchHintChildren",Map.class,NativeActionSnapshotCheck.Node.class);child.setAccessible(true);
        Method base=NativeActionSnapshotCheck.class.getDeclaredMethod("searchHintBase",NativeActionSnapshotCheck.Node.class);base.setAccessible(true);
        ObservedChildText.Result result=(ObservedChildText.Result)child.invoke(null,snap.nodes,node);
        return result.bind((String)base.invoke(null,node))+"\nscroll_actions="+node.v.get("scroll_actions")+"\nime_enter="+node.v.get("ime_enter")
                +"|focused="+node.v.get("focused")+"|full_input="+node.v.get("input_sha256");
    }
    static NativeActionSnapshotCheck.Snapshot later(NativeActionSnapshotCheck.Snapshot original,long at,String changedPath,String key,Object value){
        Map<String,Object> env=new LinkedHashMap<String,Object>(original.env);env.put("captured_elapsed_ms",at);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node node:original.nodes.values()){
            Map<String,Object> row=new LinkedHashMap<String,Object>(node.v);if(node.path.equals(changedPath))row.put(key,value);
            nodes.add(new NativeActionSnapshotCheck.Node(row));
        }
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    public static void main(String[]args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("candidate|baseline OUTPUT_JSON ORIGINAL_TASK_DIRECTORY ORIGINAL_SETTINGS_JSON");
        candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("comparison mode");
        task=Paths.get(args[2]);settings=new String(Files.readAllBytes(Paths.get(args[3])),StandardCharsets.UTF_8);
        for(int step=3;step<=5;step++){final int n=step;
            one("actual_"+n+"_full_automatic_selection_Frame_Session_and_original_model_Attempt",()->{
                H h=new H(n,true);h.journal();NativeAppSession.ActionGuard g=h.guard();
                check(candidate?g!=null:g==null,"baseline has null Guard; candidate connects exactly this original PIXELS attempt");
                check(h.frame.capture==null&&"pixels".equals(h.frame.captureKind),"PIXELS are never re-labelled native AX");
                check(!h.session.domain().resultReady,"source/Guard is not product success");
                if(candidate){
                    check(g.action==h.action&&g.run.equals(h.run)&&g.frame==h.frame&&"set_product_query".equals(g.purpose),"same journaled action and source object");
                    g.requireOpen(h.action,h.run,h.issued+1);g.verifyInstalled();
                    NativeActionSnapshotCheck.Snapshot old=XiaomiEmptyPixelActualReplay.snapshot(h.proof);
                    String signature=fullRef(old,old.node("0/1"));
                    check(NativeAppEvidence.hash(signature).equals(old.node("0/1").v.get("ref_signature_sha256")),"exact complete raw NodeRef input to original Intent");
                    NativeActionSnapshotCheck.Intent intent=g.intent(signature);
                    Map<String,Object> compared=NativeActionSnapshotCheck.compare(intent,old,later(old,h.issued+1,null,null,null),h.issued+1);
                    check(Boolean.FALSE.equals(compared.get("grants_dispatch"))&&Boolean.TRUE.equals(compared.get("live_node_chain_window_and_one_effect_recheck_required")),"fresh comparator still supplies no input authority");
                    rejects(()->NativeActionSnapshotCheck.compare(intent,old,later(old,h.issued+2,"0/1","text","wrong"),h.issued+2));
                    rejects(()->NativeActionSnapshotCheck.compare(intent,old,later(old,h.issued+2,"0/2","text","unrelated changed toolbar"),h.issued+2));
                    rejects(()->h.guard());
                    g.claim(h.action,h.run,h.issued+1);g.requireClaimed();
                    rejects(()->g.claim(h.action,h.run,h.issued+2));
                    g.close();rejects(()->g.requireClaimed());
                }
            });
            one("actual_"+n+"_missing_pixel_companion_does_not_gain_Guard",()->{
                H h=new H(n,false);h.journal();check(h.guard()==null,"unchanged PIXELS without full companion stays unsupported");
            });
        }
        if(candidate){
            for(int before=3;before<=4;before++){final int index=before;
                one("actual_recommendation_values_"+index+"_to_"+(index+1)+"_with_explicit_host_action_clock",()->{
                    H h=new H(index,true);h.journal();NativeAppSession.ActionGuard g=h.guard();
                    NativeActionSnapshotCheck.Snapshot old=XiaomiEmptyPixelActualReplay.snapshot(h.proof);
                    XiaomiEmptyPixelActualReplay.Original next=new XiaomiEmptyPixelActualReplay.Original(task,index+1);
                    NativeActionSnapshotCheck.Snapshot nextRecorded=XiaomiEmptyPixelActualReplay.snapshot(next.seal());
                    Map<String,Object> a=new LinkedHashMap<String,Object>(old.env),b=new LinkedHashMap<String,Object>(nextRecorded.env);
                    for(String key:Arrays.asList("origin_observation_id","captured_elapsed_ms")){a.remove(key);b.remove(key);}
                    check(PixelNativeCensusEvidence.fingerprint(a).equals(PixelNativeCensusEvidence.fingerprint(b)),
                            "every actual owner/installation/profile/window/census value agrees before host clock adaptation");
                    // Original node bytes stay untouched. This isolated comparator
                    // fixture supplies a declared host clock and original frame
                    // binding; it does not claim that later pixels were fresh.
                    Map<String,Object> env=new LinkedHashMap<String,Object>(old.env);env.put("captured_elapsed_ms",h.issued+1);
                    NativeActionSnapshotCheck.Snapshot fresh=new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(nextRecorded.nodes.values()));
                    NativeActionSnapshotCheck.Intent intent=g.intent(fullRef(old,old.node("0/1")));
                    Map<String,Object> proof=NativeActionSnapshotCheck.compare(intent,old,fresh,h.issued+1);
                    List<?> changed=(List<?>)proof.get("changed_paths");check(changed!=null&&!changed.isEmpty(),"actual recommendation values changed");
                    for(Object path:changed)check(((String)path).startsWith("0/6/"),"all classified variation remains below fixed recommendation enclosure");
                    check(old.node("0/1").v.equals(fresh.node("0/1").v),"complete original editor and reference unchanged");
                    check(Boolean.FALSE.equals(proof.get("grants_dispatch")),"semantic comparison is never an input capability");
                });
            }
            one("unjournaled_model_action_never_issues_Guard",()->{H h=new H(3,true);rejects(()->h.guard());});
            one("wrong_run_observation_and_action_identity_rejected",()->{
                H h=new H(3,true);h.journal();String wrong=NativeAppEvidence.hash("explicit host negative").substring(0,32);
                rejects(()->h.session.actionGuard(h.action,wrong,h.frame.observationId,h.issued,h.issued+7000));
                rejects(()->h.session.actionGuard(h.action,h.run,wrong,h.issued,h.issued+7000));
                Map<String,Object> model=read("step-03-model-0.json");ActionDecision duplicate=ActionDecision.parse(s(model,"raw_text"),ActionDecision.IME_ACTION_SCHEMA);
                rejects(()->h.session.actionGuard(duplicate,h.run,h.frame.observationId,h.issued,h.issued+7000));
            });
            one("wrong_literal_label_and_foreign_node_stay_outside_original_domain",()->{
                for(String key:Arrays.asList("text","node_label","node_id","observation_id","package")){
                    H h=new H(3,true);JSONObject raw=new JSONObject(s(read("step-03-model-0.json"),"raw_text"));
                    raw.put(key,"node_id".equals(key)?"n0":"observation_id".equals(key)?NativeAppEvidence.hash("different observation").substring(0,32):"package".equals(key)?"example.other":"explicitly_wrong");
                    ActionDecision a=ActionDecision.parse(raw.toString(),ActionDecision.IME_ACTION_SCHEMA);
                    rejects(()->{h.gate.check(a,h.run);h.session.beforeModelAction(3,a,h.run,h.issued);});
                }
            });
            one("original_budget_and_lease_retirement_boundaries_remain",()->{
                H h=new H(3,true);h.journal();
                rejects(()->h.session.actionGuard(h.action,h.run,h.frame.observationId,h.issued,h.issued));
                rejects(()->h.session.actionGuard(h.action,h.run,h.frame.observationId,h.issued,h.issued+8001));
                NativeAppSession.ActionGuard g=h.guard();rejects(()->g.requireOpen(h.action,h.run,h.issued-1));rejects(()->g.requireOpen(h.action,h.run,h.issued+7000));
                h.installedCurrent=false;rejects(()->g.verifyInstalled());h.session.retire();rejects(()->g.requireOpen(h.action,h.run,h.issued+1));
            });
        }
        boolean passed=true;for(Map<String,Object> c:XiaomiEmptyPixelActualReplay.cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-empty-pixel-session-replay.v1");out.put("passed",passed);out.put("mode",args[0]);
        out.put("case_count",XiaomiEmptyPixelActualReplay.cases.size());out.put("assertions",XiaomiEmptyPixelActualReplay.assertions);out.put("cases",XiaomiEmptyPixelActualReplay.cases);
        out.put("phone_operations",0);out.put("host_journal_and_installation_reader_ports",true);out.put("actual_original_preferences_and_model_bytes",true);
        out.put("host_current_clock_and_comparison_are_synthetic",true);out.put("input_API_invoked",false);out.put("complete_five_step_device_reexecution_claimed",false);out.put("business_success_claimed",false);
        Files.write(Paths.get(args[1]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(out).toString());if(!passed)throw new AssertionError("Session replay failed");
    }
}
