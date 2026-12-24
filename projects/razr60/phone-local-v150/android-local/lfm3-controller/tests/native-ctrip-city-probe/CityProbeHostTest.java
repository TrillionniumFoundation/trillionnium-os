package org.trillionnium.hepta.local;
import android.content.Context;
import android.net.LocalSocket;
import android.os.SystemClock;
import android.view.Display;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Actual saved complete FORM nodes. Every task, profile socket, clock, PNG,
 * model decision, action effect and post-click capture below is an explicitly
 * synthetic host fixture. No phone input, city picker semantics or flight result. */
@SuppressWarnings("unchecked")
public final class CityProbeHostTest {
    static final String MI=NativeCtripFlightPage.PACKAGE, APK=NativeCtripFlightPage.BASE_APK_SHA256;
    static final String TASK="11111111111111111111111111111111";
    static final String OWNER=NativeAppGoal.CTRIP_DEPARTURE_CITY_PROBE_OWNER;
    static JSONObject shape;
    static Path output,pngPath;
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
    static final class Env implements AutoCloseable {
        final Path directory;final Context context;final ProfileTarget target;final BackgroundSession session;final String owner;
        Env(ProfileTarget target,String owner)throws Exception{
            this.target=target;this.owner=owner;directory=Files.createTempDirectory(output,"city-profile-").toRealPath();
            context=new Context(directory.toFile());
            BackgroundSession.Selection selected=new BackgroundSession.Selection(
                BackgroundTaskTarget.resolveExplicitSelection(owner,target.packageName,Collections.singleton(target.packageName),target),true);
            session=new BackgroundSession(context,TASK,owner,selected,new QualificationScopeConfig.FilesRoot(context));
        }
        JSONObject reply(byte[] request,ProfileTarget actual,boolean verified)throws Exception{
            return ProfileClientPort.decode(ProfileClientPort.response(request,"ACTIVE",7,true,false))
                .put("version",2).put("profile_target_wire",actual.wire()).put("profile_current_identity_verified",verified)
                .put("expires_elapsed_ms",session.expiresElapsed);
        }
        void active()throws Exception{
            context.displays.displays.put(7,new Display(7,session.displayName));
            JSONObject request=(JSONObject)ProfileClientPort.invoke(session,"request",new Class<?>[]{String.class,String.class,long.class},
                "state",null,SystemClock.now+3000);
            ProfileClientPort.invoke(session,"accept",new Class<?>[]{JSONObject.class,boolean.class},
                reply(ProfileClientPort.frame(request.toString().getBytes(StandardCharsets.UTF_8)),target,true),true);
            LocalSocket.responder=raw->ProfileClientPort.frame(reply(raw,target,true).toString().getBytes(StandardCharsets.UTF_8));
        }
        public void close()throws IOException{
            try(java.util.stream.Stream<Path> paths=Files.walk(directory)){
                for(Path p:paths.sorted(Comparator.reverseOrder()).toArray(Path[]::new))Files.deleteIfExists(p);
            }
        }
    }
    static final class H implements AutoCloseable {
        final Env env;final NativeAppSession task;final TaskAuthorization.Gate auth;
        final String selection,token=UUID.randomUUID().toString();
        final List<Map<String,Object>> journal=new ArrayList<Map<String,Object>>();
        NativeAppEvidence.Frame frame;int step,leafTask=1234;boolean rejectJournal;
        H()throws Exception{this(OWNER);}
        H(String owner)throws Exception{
            ProfileTarget target=new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010367,MI,
                MI+"/ctrip.business.splash.CtripSplashActivity",NativeCtripFlightPage.VERSION_CODE,
                Collections.singletonMap("base",APK),Collections.singleton(hash("explicit synthetic signer")));
            env=new Env(target,owner);env.active();
            TaskAuthorization authorization=TaskAuthorization.parse(owner).forExecutionSelection(env.session.selection);
            auth=authorization.bind(TASK);selection=NativeAppObservation.selectionSha(env.session.selection);
            task=new NativeAppSession(TASK,auth,env.session.selection,new NativeAppEvidence.Installed(target),selection,
                env.session.generation,env.session.displayId(),()->{},
                (name,record)->{if(rejectJournal)throw new IOException("explicit synthetic journal failure");
                    journal.add(NativeAppEvidence.immutableMap(map("name",name,"record",record)));});
        }
        WindowOwnership window(int windowId)throws Exception{
            LocalSocket.responder=raw->{JSONObject request=ProfileClientPort.decode(raw),reply=env.reply(raw,env.target,true);
                if("window".equals(request.getString("op"))){
                    WindowOwnership w=new WindowOwnership(env.target,env.session.generation,env.session.displayId(),
                        request.getInt("window_id"),request.getInt("task_id"),1200,token,UUID.randomUUID().toString(),
                        10,10,env.target.fullUid,SystemClock.now,SystemClock.now+1000);
                    reply.put("window_ownership_wire",w.wire());}
                return ProfileClientPort.frame(reply.toString().getBytes(StandardCharsets.UTF_8));};
            return env.session.verifyProfileWindow(windowId,leafTask,()->false,SystemClock.now+4000);
        }
        void actualHomeLayout()throws Exception{
            JSONObject actual=shape.getJSONObject("actual_home");List<NativeAppEvidence.Node> nodes=new ArrayList<NativeAppEvidence.Node>();
            check(!actual.getBoolean("nodes_truncated"),"original HOME retained collection complete");
            JSONObject counters=actual.getJSONObject("collection");
            check(counters.getJSONArray("truncation_reasons").length()==0,"original HOME actual traversal has no omission");
            for(Object value:actual.getJSONArray("nodes").toList()){
                Map<String,Object> r=obj(value);Map<String,Object> pos=obj(r.get("native_tree_position"));
                Map<String,Object> sel=obj(r.get("native_selection_state"));List<?> bounds=(List<?>)r.get("bounds");
                String text=(String)r.getOrDefault("text",""),desc=(String)r.getOrDefault("description","");
                ObservedChildText.Result child="derived".equals(r.get("child_text_status"))
                    ?new ObservedChildText.Result((String)r.get("child_text"),"derived",false,0,Collections.<ObservedChildText.Source>emptyList())
                    :ObservedChildText.notApplicable();
                Set<String> dirs=new TreeSet<String>();for(Object v:(List<?>)r.get("scroll_directions"))dirs.add((String)v);
                nodes.add(new NativeAppEvidence.Node((String)r.get("id"),(String)r.get("package"),(String)r.get("class_name"),
                    (String)r.getOrDefault("view_id",""),text,desc,(String)pos.get("path"),(String)pos.get("parent_class"),
                    (String)r.get("node_app_tree_sha256"),ObservedTargetLabels.project(ObservedChildText.displayLabel(text,desc,child)),
                    ((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue(),
                    !Boolean.FALSE.equals(r.get("enabled")),Boolean.TRUE.equals(r.get("password")),Boolean.TRUE.equals(r.get("clickable")),
                    Boolean.TRUE.equals(r.get("editable")),Boolean.TRUE.equals(r.get("scrollable")),
                    (Boolean)sel.get("selected"),(Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
            }
            SystemClock.now+=100;WindowOwnership window=window(96);String obs=id();
            frame=new NativeAppEvidence.Frame(task.taskId,task.goal.ownerSha256,task.target.targetSha256,auth.authorization.sha256,selection,
                obs,MI,env.session.generation,hash("synthetic HOME tree around actual saved retained nodes"),hash("synthetic HOME state"),
                hash("explicit synthetic HOME PNG identity"),hash("synthetic HOME record "+obs),hash("synthetic HOME completion "+obs),
                env.session.displayId(),96,0,1224,2992,0,0,1224,2992,SystemClock.now,false,true,nodes,1,true,window);
            task.observed(frame);
        }
        void observe(Pixels p)throws Exception{frame=p.copyThroughOriginalPhone();SystemClock.now=Math.max(SystemClock.now,p.at+20);task.observed(frame);}
        Pixels form()throws Exception{Pixels p=new Pixels(this);observe(p);return p;}
        String field(){return target(task.goal.ctripCityProbePurpose());}
        String target(String purpose){String id=null;for(Map.Entry<String,String> e:task.domain().purposes.entrySet())
            if(purpose.equals(e.getValue())){check(id==null,"one actual field");id=e.getKey();}
            check(id!=null,"complete FORM must expose only requested city field");return id;}
        ActionDecision decision(String action,String node,String status)throws Exception{
            String s="{\"action\":"+JSONObject.quote(action)+",\"observation_id\":"+JSONObject.quote(frame.observationId)
                +",\"package\":"+JSONObject.quote(MI);
            if(node!=null)s+=",\"node_label\":"+JSONObject.quote(frame.byId.get(node).label)+",\"node_id\":"+JSONObject.quote(node);
            if(status!=null)s+=",\"status\":"+JSONObject.quote(status)+",\"summary\":\"host diagnostic partial only\"";
            return ActionDecision.parse(s+"}",ActionDecision.IME_ACTION_SCHEMA);
        }
        public void close()throws IOException{env.close();}
    }
    static final class Issued {
        final H h;final ActionDecision action;final String run;final long began;final NativeAppSession.ActionGuard guard;
        Issued(H h)throws Exception{this(h,h.task.goal.ctripCityProbePurpose());}
        Issued(H h,String purpose)throws Exception{
            this.h=h;action=h.decision("click",h.target(purpose),null);h.task.domain().requireCurrent(action);
            run=id();h.auth.check(action,run);began=++SystemClock.now;
            h.task.beforeModelAction(++h.step,action,run,began);
            guard=h.task.actionGuard(action,run,h.frame.observationId,began,began+8000);
            check(guard!=null,"private actual CITY ActionGuard required");
        }
        Map<String,Object> returned(boolean seal)throws Exception{
            guard.claim(action,run,++SystemClock.now);
            ActionExecutionState state=new ActionExecutionState(id(),h.task.taskId,run,h.frame.observationId,h.auth.authorization.sha256,
                h.frame.windowId,h.frame.displayId,h.frame.generation,began,began+8000,()->SystemClock.now);
            SystemClock.now=began+2;state.enterEffect(false,true);SystemClock.now++;state.effectReturned(true);
            SystemClock.now++;state.drained();SystemClock.now++;state.publish(false,true);
            Map<String,Object> e=new LinkedHashMap<String,Object>(state.evidence());e.put("native_action_guard",guard.evidence());
            if(seal)guard.closeAfterEnteredAwait(e,new AtomicBoolean(false));return e;
        }
        long finish(Map<String,Object> e,boolean accepted,boolean dispatched,boolean stale)throws Exception{
            long at=++SystemClock.now;h.task.modelActionOutcome(action,run,accepted,dispatched,stale,
                hash("explicit synthetic durable city outcome "+run),at,e);return at;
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
        Pixels(H h)throws Exception{this(h,96);}
        Pixels(H h,int windowId)throws Exception{
            this.h=h;SystemClock.now+=100;at=SystemClock.now+2;ownership=h.window(windowId);installed=h.task.installed.apkSetSha256;
            raw=rows(shape.toMap().get("nodes"));
            for(Object v:shape.getJSONArray("retained").toList()){Map<String,Object> row=obj(v);trees.put((String)row.get("path"),(String)row.get("app_tree_signature"));ids.put((String)row.get("path"),(String)row.get("id"));}
            for(Map<String,Object> row:raw)row.put("window_id",windowId);
            identity=map("task_id",h.task.taskId,"owner_sha256",h.task.goal.ownerSha256,"execution_target_sha256",h.task.target.targetSha256,
                    "task_authorization_sha256",h.auth.authorization.sha256,"actual_selection_sha256",h.selection,"native_goal_sha256",h.task.goal.contractSha256,
                    "package",MI,"background_generation",h.env.session.generation,"app_tree_sha256",hash("host recorded FORM tree "+observation),
                    "observation_state_sha256",hash("host recorded FORM state "+observation),"display_id",h.env.session.displayId(),"window_id",windowId,
                    "rotation",0,"width",1224,"height",2992,"left",0,"top",0,"right",1224,"bottom",2992);
            window=map("package",MI,"window_id",windowId,"display_id",h.env.session.displayId(),"rotation",0,"width",1224,"height",2992,"left",0,"top",0,"right",1224,"bottom",2992,
                    "metadata","explicit synthetic host application window");
            reported=map("display_id",h.env.session.displayId(),"target_window_id",windowId,"windows",Collections.singletonList(copy(window)));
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
                if(corruptRetained&&"0/0/2/1".equals(n.path))text="深圳";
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
            return new PhoneObservation(observation,MI,at,1224,2992,0,ownership.windowId,new android.graphics.Rect(0,0,1224,2992),pngPath.toFile(),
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
            NotesCompletionEvidence.Frame completion=new NotesCompletionEvidence.Frame(phone.id,MI,ownership.windowId,h.env.session.displayId(),h.env.session.generation,1,true,false,records);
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
    static NativeActionSnapshotCheck.Snapshot snapshot(Pixels p)throws Exception{
        if(p.companion==null)p.seal();Field f=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");f.setAccessible(true);
        return (NativeActionSnapshotCheck.Snapshot)f.get(p.companion);
    }
    static NativeActionSnapshotCheck.Snapshot fromRecorded(JSONObject value){
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(Object row:value.getJSONArray("nodes").toList())nodes.add(new NativeActionSnapshotCheck.Node(obj(row)));
        return new NativeActionSnapshotCheck.Snapshot(value.getJSONObject("envelope").toMap(),nodes);
    }
    static NativeActionSnapshotCheck.Snapshot fresh(NativeActionSnapshotCheck.Snapshot before,long at,String path,String key,Object value){
        Map<String,Object> env=new LinkedHashMap<String,Object>(before.env);env.put("captured_elapsed_ms",at);
        if(path==null&&key!=null)env.put(key,value);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node n:before.nodes.values()){
            Map<String,Object> row=new LinkedHashMap<String,Object>(n.v);
            if(n.path.equals(path))row.put(key,value);nodes.add(new NativeActionSnapshotCheck.Node(row));
        }
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    static Map<String,Object> compare(Issued a,Pixels p,NativeActionSnapshotCheck.Snapshot latest,long now)throws Exception{
        String path=a.h.frame.byId.get(a.action.nodeId).path;
        Map<String,Object> row=p.row(path);
        String signature=ObservedImeEnter.ABSENT.bindFreshness(
            ObservedScrollActions.observed(directions((String)row.get("scroll_actions"))).bindFreshness(p.trees.get(path)),
            Boolean.TRUE.equals(row.get("focused")),(String)row.get("input_sha256"));
        check(hash(signature).equals(row.get("ref_signature_sha256")),"original full signature from retained digest and original freshness fields");
        return NativeActionSnapshotCheck.compare(a.guard.intent(signature),snapshot(p),latest,now);
    }
    static NativeCtripCityProbe.Offer offer(H h){
        return NativeCtripCityProbe.offer(h.task.goal,h.task.installed,NativeCtripFlightPage.inspect(h.task.goal,h.frame));
    }
    static void failure(String name,String key,Object value)throws Exception{
        one(name,()->{try(H h=new H()){h.form();Issued a=new Issued(h);Map<String,Object> e=a.returned(false);e.put(key,value);
            a.guard.closeAfterEnteredAwait(e,new AtomicBoolean(false));
            a.finish(e,true,true,false);reject(()->new Issued(h));}});
    }
    public static void main(String[] args)throws Exception{
        shape=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        pngPath=Paths.get(args[1]);output=Paths.get(args[2]);Files.createDirectories(output);
        one("actual_controller_lfm3vl_city_selection_allowed",()->{try(H h=new H()){
            CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),
                OWNER,h.auth.authorization,h.env.session.selection,h.task.goal);check(true,"actual complete controller selection");
        }});
        one("actual_controller_gui_city_selection_allowed",()->{try(H h=new H()){
            CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false),
                OWNER,h.auth.authorization,h.env.session.selection,h.task.goal);check(true,"actual GUI tools contract");
        }});
        one("actual_controller_text_city_runtime_refuses",()->{try(H h=new H()){
            reject(()->CityControllerAdmissionPort.requireLfm3VlToolsSelection(LocalRuntimeConfig.defaults(),
                OWNER,h.auth.authorization,h.env.session.selection,h.task.goal));
        }});
        one("actual_controller_observation_only_city_refuses",()->{try(H h=new H()){
            reject(()->CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,true),
                OWNER,h.auth.authorization,h.env.session.selection,h.task.goal));
        }});
        one("actual_controller_city_owner_mismatch_refuses",()->{try(H h=new H()){
            reject(()->CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),
                NativeAppGoal.CTRIP_ARRIVAL_CITY_PROBE_OWNER,h.auth.authorization,h.env.session.selection,h.task.goal));
        }});
        one("actual_controller_city_selection_missing_refuses",()->{try(H h=new H()){
            reject(()->CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false),
                OWNER,h.auth.authorization,null,h.task.goal));
        }});
        one("original_non_city_lfm3_selection_early_return_unchanged",()->{
            CityControllerAdmissionPort.requireLfm3VlToolsSelection(LocalRuntimeConfig.defaults(),null,null,null,null);
            check(true,"original non-city text branch remains outside visual selection");
        });
        one("original_non_city_gui_selection_early_return_unchanged",()->{
            CityControllerAdmissionPort.requireLfm3VlToolsSelection(new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false),null,null,null,null);
            check(true,"original non-city GUI branch unchanged");
        });
        one("actual_original_271_node_form_both_city_fields",()->{
            NativeActionSnapshotCheck.Snapshot before=fromRecorded(shape.getJSONObject("actual_before"));
            NativeActionSnapshotCheck.Snapshot after=fromRecorded(shape.getJSONObject("actual_after"));
            check(before.nodes.size()==271&&after.nodes.size()==271,"exact original recorded census count");
            for(String path:Arrays.asList("0/0/2/1","0/0/2/4")){
                NativeActionSnapshotCheck.Node n=after.node(path);check(n.click()&&n.children==0,"actual visible clickable leaf");
                check("android.widget.TextView".equals(n.cls)&&"android.widget.LinearLayout".equals(n.parent),"actual role");
            }
            check("北京".equals(after.node("0/0/2/1").text)&&"上海".equals(after.node("0/0/2/4").text),"recorded route only; no city page fabricated");
        });
        one("two_explicit_diagnostic_goals_no_query_or_type",()->{
            for(String owner:Arrays.asList(OWNER,NativeAppGoal.CTRIP_ARRIVAL_CITY_PROBE_OWNER)){
                NativeAppGoal g=NativeAppGoal.parse(owner,MI);check(g!=null&&g.ctripCityProbeRequested(),"literal diagnostic recognized");
                check(g.toolCeiling.equals(new TreeSet<String>(Arrays.asList("open","click","wait","done"))),"no type/query/calendar/booking");
                check(g.departureDate==null&&g.fromCity==null&&g.toCity==null,"no invented city/date goal");
            }
            check(NativeAppGoal.parse(OWNER,NativeAppGoal.XIAOMI_PACKAGE)==null,"wrong selected App");
            check(NativeAppGoal.parse(OWNER+"然后查询机票",MI)==null,"altered owner not diagnostic authority");
        });
        for(String owner:Arrays.asList(OWNER,NativeAppGoal.CTRIP_ARRIVAL_CITY_PROBE_OWNER)){
            one((owner.equals(OWNER)?"departure":"arrival")+"_phone_copy_full_form_single_field",()->{try(H h=new H(owner)){
                Pixels p=h.form();check(h.frame.pixelNativeCensus!=null&&h.frame.capture==null,"original PhoneObservation pixel carrier survived copy");
                NativeCtripCityProbe.Offer x=offer(h);check(x!=null&&x.before==h.frame,"same immutable actual Frame");
                check(h.task.domain().clickIds.size()==1&&h.field().equals(x.node.id),"exact one requested field");
                check(!h.task.domain().resultReady&&h.task.domain().editValues.isEmpty(),"no query/business/input");
                String other=owner.equals(OWNER)?"n32":"n29";
                reject(()->h.task.domain().requireCurrent(h.decision("click",other,null)));
                reject(()->h.task.domain().requireCurrent(h.decision("done",null,"success")));
                Issued a=new Issued(h);Map<String,Object> c=compare(a,p,fresh(snapshot(p),a.began,null,null,null),a.began);
                check(Boolean.FALSE.equals(c.get("grants_dispatch")),"comparison alone grants no effect");
                check(a.h.task.goal.ctripCityProbePurpose().equals(c.get("purpose")),"current CITY purpose actually compiled");
            }});
        }
        one("original_home_navigation_precedes_diagnostic_city_field",()->{try(H h=new H()){
            h.actualHomeLayout();check(NativeCtripFlightPage.HOME.equals(h.task.domain().phase),"actual saved HOME layout reaches original phase");
            check(h.task.domain().clickIds.size()==1&&h.task.domain().purposes.containsValue(NativeActionSnapshotCheck.OPEN),"original flight tile only");
            Issued home=new Issued(h,NativeActionSnapshotCheck.OPEN);home.finish(home.returned(true),true,true,false);
            Pixels form=new Pixels(h);h.observe(form);check(NativeCtripFlightPage.FORM.equals(h.task.domain().phase),"fresh real FORM layout follows original OPEN");
            check(h.field()!=null&&!h.task.cityProbeCaptured(h.frame.observationId),"HOME navigation did not spend diagnostic field");
            Issued city=new Issued(h);city.finish(city.returned(true),true,true,false);h.observe(new Pixels(h,97));
            check(h.task.cityProbeCaptured(h.frame.observationId),"one later diagnostic field captures only partial");
        }});
        one("cancelled_after_effect_cannot_publish_city_capture",()->{try(H h=new H()){
            h.form();Issued a=new Issued(h);Map<String,Object> e=a.returned(false);
            a.guard.closeAfterEnteredAwait(e,new AtomicBoolean(true));a.finish(e,true,true,false);
            reject(()->h.observe(new Pixels(h)));reject(()->new Issued(h));
        }});
        one("phone_copy_wrong_retained_text_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);reject(()->p.phone(true));}});
        one("pixel_census_missing_refuses_form_offer",()->{try(H h=new H()){Pixels p=new Pixels(h);h.frame=p.frame(null,h.task.goal.ownerSha256,96,hash("explicit synthetic missing companion"));
            reject(()->h.task.observed(h.frame));}});
        one("pixel_census_wrong_owner_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);reject(()->p.frame(p.seal(),hash("other owner"),96,null));}});
        one("pixel_census_wrong_png_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);reject(()->p.frame(p.seal(),h.task.goal.ownerSha256,96,hash("other png")));}});
        one("pixel_census_wrong_window_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);reject(()->p.frame(p.seal(),h.task.goal.ownerSha256,97,null));}});
        one("pixel_census_wrong_goal_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);p.identity.put("native_goal_sha256",hash("other goal"));reject(()->h.observe(p));}});
        one("wrong_profile_serial_refuses_installation",()->{
            ProfileTarget t=new ProfileTarget(new ProfileIdentity(10,20,0,ProfileIdentity.MANAGED),1010367,MI,
                MI+"/ctrip.business.splash.CtripSplashActivity",1779,Collections.singletonMap("base",APK),Collections.singleton(APK));
            reject(()->NativeCtripCityProbe.requireInstallation(NativeAppGoal.parse(OWNER,MI),new NativeAppEvidence.Installed(t)));
        });
        for(String key:Arrays.asList("enabled","clickable")){
            one("observed_city_"+key+"_false_refuses",()->{try(H h=new H()){Pixels p=new Pixels(h);p.row("0/0/2/1").put(key,false);reject(()->h.observe(p));}});
        }
        one("complete_snapshot_target_text_change_refuses",()->{try(H h=new H()){Pixels p=h.form();Issued a=new Issued(h);
            reject(()->compare(a,p,fresh(snapshot(p),a.began,"0/0/2/1","text","深圳"),a.began));}});
        one("complete_snapshot_other_city_change_refuses",()->{try(H h=new H()){Pixels p=h.form();Issued a=new Issued(h);
            reject(()->compare(a,p,fresh(snapshot(p),a.began,"0/0/2/4","text","广州"),a.began));}});
        one("complete_snapshot_owner_change_refuses",()->{try(H h=new H()){Pixels p=h.form();Issued a=new Issued(h);
            reject(()->compare(a,p,fresh(snapshot(p),a.began,null,"owner_sha256",hash("other owner")),a.began));}});
        one("original_eight_second_action_deadline_refuses",()->{try(H h=new H()){Pixels p=h.form();Issued a=new Issued(h);
            reject(()->compare(a,p,fresh(snapshot(p),a.began+8000,null,null,null),a.began+8000));}});
        one("private_guard_cannot_be_claimed_twice",()->{try(H h=new H()){h.form();Issued a=new Issued(h);a.guard.claim(a.action,a.run,++SystemClock.now);
            reject(()->a.guard.claim(a.action,a.run,++SystemClock.now));}});
        one("unstamped_serial_effect_cannot_advance",()->{try(H h=new H()){h.form();Issued a=new Issued(h);a.finish(a.returned(false),true,true,false);
            reject(()->h.observe(new Pixels(h)));reject(()->new Issued(h));}});
        failure("worker_not_drained_refuses","worker_drained",false);
        failure("wrong_model_run_refuses","model_run_id","22222222222222222222222222222222");
        failure("retired_callback_refuses","retired",true);
        one("journal_failure_spends_original_attempt",()->{try(H h=new H()){h.form();h.rejectJournal=true;reject(()->new Issued(h));h.rejectJournal=false;reject(()->new Issued(h));}});
        one("returned_false_does_not_refund_attempt",()->{try(H h=new H()){h.form();Issued a=new Issued(h);a.finish(a.returned(true),false,true,false);
            reject(()->h.observe(new Pixels(h)));reject(()->new Issued(h));}});
        one("same_owned_task_new_window_captures_then_only_partial",()->{try(H h=new H()){Pixels p=h.form();Issued a=new Issued(h);
            Map<String,Object> c=compare(a,p,fresh(snapshot(p),a.began,null,null,null),a.began);
            Map<String,Object> e=a.returned(true);long finished=a.finish(e,true,true,false);
            Pixels next=new Pixels(h,97);h.observe(next);
            check(h.task.cityProbeCaptured(h.frame.observationId),"actual Session post-effect capture marker");
            Map<String,Object> record=h.task.cityProbeCaptureEvidence(h.frame.observationId);
            check(NativeCtripCityProbe.CAPTURE_PHASE.equals(h.task.domain().phase),"capture-only terminal domain");
            check(h.task.domain().clickIds.isEmpty()&&h.task.domain().editValues.isEmpty()&&!h.task.domain().backAllowed&&!h.task.domain().resultReady,"all further action disabled");
            h.task.domain().requireCurrent(h.decision("done",null,"partial"));
            reject(()->h.task.domain().requireCurrent(h.decision("done",null,"success")));
            reject(()->h.task.beforeModelAction(++h.step,a.action,id(),++SystemClock.now));
            Map<String,Object> actual=map("fixture_kind","recorded_form_nodes_with_synthetic_pixel_and_lifecycle_authority",
                "phone_operations",0,"city_picker_semantics_verified",false,"business_verified",false,
                "source_frame",a.guard.frame.evidence(),"comparison",c,"execution",e,"finished",finished,
                "journal",h.journal,"post_click_evidence",record,"current_domain",h.task.domain().evidence());
            Files.write(output.resolve("HOST-CITY-CHAIN.json"),new JSONObject(actual).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        }});
        one("different_owned_leaf_cannot_replace_original_city_task",()->{try(H h=new H()){h.form();Issued a=new Issued(h);a.finish(a.returned(true),true,true,false);
            h.leafTask=1235;reject(()->h.observe(new Pixels(h,97)));}});
        one("old_source_frame_is_not_post_click_capture",()->{try(H h=new H()){h.form();NativeAppEvidence.Frame old=h.frame;Issued a=new Issued(h);a.finish(a.returned(true),true,true,false);
            h.task.observed(old);check(!h.task.cityProbeCaptured(old.observationId),"idempotent old read cannot advance pending city capture");
            reject(()->h.task.beforeModelAction(++h.step,a.action,id(),++SystemClock.now));}});
        one("original_fifteen_second_transition_deadline_refuses",()->{try(H h=new H()){h.form();Issued a=new Issued(h);long finished=a.finish(a.returned(true),true,true,false);
            SystemClock.now=finished+15001;h.observe(new Pixels(h));reject(()->h.task.domain());}});
        boolean all=true;for(Map<String,Object> c:cases)all&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> result=map("schema","hepta.native-ctrip-city-probe-host.v1","passed",all,"case_count",cases.size(),
            "assertions",assertions,"cases",cases,"actual_phone_city_page",false,"synthetic_pixel_capture",true,
            "synthetic_lifecycle_authority",true,"original_node_reference_bytes_retained",true,"phone_operations",0,"business_verified",false);
        Files.write(output.resolve("RESULT.json"),new JSONObject(result).toString(2).getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject(result).toString());
        if(!all)throw new AssertionError("one or more actual production boundaries failed");
    }
}
