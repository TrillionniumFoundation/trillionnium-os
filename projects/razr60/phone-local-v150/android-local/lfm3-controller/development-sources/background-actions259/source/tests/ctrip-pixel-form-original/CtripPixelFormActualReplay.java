package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.lang.reflect.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Actual d5daee full originals. Pure source eligibility only: no live Service,
 * ActionGuard, NodeRef, Android IO, partial-census replacement or input is made.
 * The action envelope uses the same original journal's current observation ID,
 * as nativeActionSnapshot does, after verifying the archived historical census
 * with its previous-observation comparison identity unchanged. */
public final class CtripPixelFormActualReplay {
    static Path task;static boolean candidate;static int assertions;
    static final List<String> cases=new ArrayList<String>();
    static final Map<String,String> originals=new TreeMap<String,String>();
    static final List<Map<String,Object>> actual=new ArrayList<Map<String,Object>>();
    interface Checked {void run()throws Exception;}
    static void check(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    static void one(String name,Checked work)throws Exception{cases.add(name);try{work.run();}catch(Throwable e){throw new AssertionError(name,e);}}
    static void reject(Checked work)throws Exception{
        boolean yes=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException e){yes=true;}
        check(yes,"original production boundary refuses");
    }
    @SuppressWarnings("unchecked")static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
    static String s(Map<String,Object> m,String k){return (String)m.get(k);}
    static long n(Map<String,Object> m,String k){return ((Number)m.get(k)).longValue();}
    static String sha(byte[] raw)throws Exception{
        StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
    }
    static byte[] bytes(String name)throws Exception{
        byte[] raw=Files.readAllBytes(task.resolve(name));String hash=sha(raw),old=originals.put(name,hash);
        check(old==null||old.equals(hash),"actual original bytes unchanged");return raw;
    }
    static Map<String,Object> read(String name)throws Exception{return new JSONObject(new String(bytes(name),StandardCharsets.UTF_8)).toMap();}
    static Object copy(Object value){
        if(value instanceof Map){Map<String,Object> out=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:map(value).entrySet())out.put(e.getKey(),copy(e.getValue()));return out;}
        if(value instanceof List){List<Object> out=new ArrayList<Object>();for(Object v:(List<?>)value)out.add(copy(v));return out;}return value;
    }
    static boolean same(Object a,Object b){return NativeAppEvidence.fingerprint(a).equals(NativeAppEvidence.fingerprint(b));}
    static Map<String,Object> changed(Map<String,Object> source,String key,Object value){
        Map<String,Object> result=map(copy(source));result.put(key,value);return result;
    }
    static List<NativeActionSnapshotCheck.Node> nodes(Map<String,Object> census){
        List<NativeActionSnapshotCheck.Node> out=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(Object row:(List<?>)census.get("nodes"))out.add(new NativeActionSnapshotCheck.Node(map(row)));return out;
    }
    static NativeActionSnapshotCheck.Snapshot snapshot(Map<String,Object> census){
        return new NativeActionSnapshotCheck.Snapshot(map(census.get("envelope")),nodes(census));
    }

    static final class Original {
        final int step;final Map<String,Object> page,phone,history,record,guard,action,sourceRaw;
        final NativeAppEvidence.Frame frame;final NativeActionSnapshotCheck.Snapshot historical,source;
        final NativeActionSnapshotCheck.Intent intent;
        Original(int step)throws Exception{
            this.step=step;page=read(String.format(Locale.ROOT,"native-app-page-%04d.json",step));Map<String,Object> f=map(page.get("frame"));
            String id=s(f,"observation_id");byte[] phoneBytes=bytes("native-app-frame-"+id+".json");phone=new JSONObject(new String(phoneBytes,StandardCharsets.UTF_8)).toMap();
            check(sha(phoneBytes).equals(f.get("phone_observation_record_sha256")),"original full PhoneObservation hash");
            check(same(phone,read(String.format(Locale.ROOT,"step-%02d-before.json",step))),"original model before and private frame record are identical");
            byte[] png=bytes(id+".png");check(sha(png).equals(phone.get("screen_sha256"))&&sha(png).equals(f.get("screen_sha256")),"actual original full PNG hash");
            BufferedImage image=ImageIO.read(new java.io.ByteArrayInputStream(png));
            check(image!=null&&image.getWidth()==n(phone,"screen_width")&&image.getHeight()==n(phone,"screen_height"),"actual PNG full dimensions");
            byte[] historyBytes=bytes(id+"-form-history.json");history=new JSONObject(new String(historyBytes,StandardCharsets.UTF_8)).toMap();
            Map<String,Object> capture=map(phone.get("capture"));
            Map<String,Object> reference=step==2?map(capture.get("sampling_stability")):
                    map(map(capture.get("form_pair_comparison")).get("complete_comparison_artifact"));
            check(reference.get("file").equals(id+"-form-history.json")&&sha(historyBytes).equals(reference.get("sha256"))
                    &&historyBytes.length==n(reference,"bytes"),"full historical original reference/hash/bytes");
            check(id.equals(history.get("observation_id"))&&phone.get("screen_sha256").equals(history.get("png_sha256"))
                    &&same(phone.get("captured_elapsed_ms"),history.get("captured_elapsed_ms")),"same original history/image/observation");
            check(Boolean.FALSE.equals(history.get("grants_action_authority"))&&Boolean.FALSE.equals(history.get("business_completion_verified")),"history does not grant action/business");
            Map<String,Object> background=map(phone.get("background_session")),w=map(background.get("actual_profile_window"));
            ProfileTarget target=ProfileTarget.fromWire(s(background,"profile_target_wire"));
            check(target.sha256.equals(background.get("profile_target_sha256"))&&target.fullUid==1010367&&target.profile.userId==10,"actual exact profile wire");
            WindowOwnership window=new WindowOwnership(target,s(w,"generation"),(int)n(w,"display_id"),(int)n(w,"window_id"),
                    (int)n(w,"task_id"),(int)n(w,"parent_task_id"),s(w,"task_token_id"),s(w,"proof_id"),
                    (int)n(w,"user_id"),n(w,"user_serial"),(int)n(w,"full_uid"),n(w,"observed_elapsed_ms"),n(w,"expires_elapsed_ms"));
            Map<String,Object> phoneWindow=new LinkedHashMap<String,Object>(window.evidence());
            phoneWindow.put("accessibility_task_id_source","android16_a11y_public_parcel_checked_v1");
            check(same(phoneWindow,w)&&same(window.evidence(),f.get("actual_profile_window")),"all actual historical window fields and original accessibility source");
            List<NativeAppEvidence.Node> retained=new ArrayList<NativeAppEvidence.Node>();
            for(Object item:(List<?>)phone.get("nodes")){
                Map<String,Object> row=map(item),pos=map(row.get("native_tree_position")),sel=map(row.get("native_selection_state"));
                String text=row.containsKey("text")?s(row,"text"):"",desc=row.containsKey("description")?s(row,"description"):"";
                String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:"derived".equals(row.get("child_text_status"))?s(row,"child_text"):"";
                Set<String> dirs=new TreeSet<String>();for(Object v:(List<?>)row.get("scroll_directions"))dirs.add((String)v);List<?> b=(List<?>)row.get("bounds");
                retained.add(new NativeAppEvidence.Node(s(row,"id"),s(row,"package"),s(row,"class_name"),row.containsKey("view_id")?s(row,"view_id"):"",
                        text,desc,s(pos,"path"),s(pos,"parent_class"),s(row,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                        ((Number)b.get(0)).intValue(),((Number)b.get(1)).intValue(),((Number)b.get(2)).intValue(),((Number)b.get(3)).intValue(),
                        !Boolean.TRUE.equals(row.get("disabled")),Boolean.TRUE.equals(row.get("password")),Boolean.TRUE.equals(row.get("clickable")),
                        Boolean.TRUE.equals(row.get("editable")),Boolean.TRUE.equals(row.get("scrollable")),
                        (Boolean)sel.get("selected"),(Boolean)sel.get("checkable"),(Boolean)sel.get("checked"),dirs));
            }
            Map<String,Object> collection=map(phone.get("collection")),wm=map(phone.get("window"));List<?> bounds=(List<?>)wm.get("root_bounds");
            check(!Boolean.TRUE.equals(phone.get("nodes_truncated"))&&n(collection,"retained_nodes")==retained.size()
                    &&n(collection,"pending_nodes_at_stop")==0&&n(collection,"child_slots_omitted_by_traversal_limit")==0
                    &&n(collection,"nodes_omitted_by_node_limit")==0&&n(collection,"nodes_omitted_by_text_limit")==0,"actual complete retained projection");
            frame=new NativeAppEvidence.Frame(s(f,"task_id"),s(f,"owner_sha256"),s(f,"execution_target_sha256"),s(f,"task_authorization_sha256"),s(f,"actual_selection_sha256"),
                    id,s(phone,"package"),s(background,"generation"),s(phone,"app_tree_sha256"),s(phone,"observation_state_sha256"),
                    sha(png),sha(phoneBytes),s(f,"completion_frame_sha256"),(int)n(background,"display_id"),(int)n(phone,"window_id"),(int)n(phone,"rotation"),
                    image.getWidth(),image.getHeight(),((Number)bounds.get(0)).intValue(),((Number)bounds.get(1)).intValue(),
                    ((Number)bounds.get(2)).intValue(),((Number)bounds.get(3)).intValue(),n(phone,"captured_elapsed_ms"),
                    false,true,retained,(int)n(wm,"type"),"observed".equals(wm.get("metadata_status")),window,null);
            check(same(frame.evidence(),f),"complete production Frame evidence equals actual original");
            check(frame.capture==null&&frame.pixelNativeCensus==null&&"pixels".equals(frame.captureKind),"PIXELS source is not a fabricated AX/companion");
            if(step==2){
                Map<String,Object> sampling=map(history.get("sampling"));sourceRaw=map(sampling.get("after_census"));
                historical=snapshot(sourceRaw);check(historical.sha.equals(sampling.get("after_census_sha256")),"exact original selected complete sampling census");
                check(frame.stateSha.equals(map(sampling.get("after_key")).get("observed_digest")),"original retained graph matches actual sampling after endpoint");
                check(same(NativeCtripFormObservation.compare(snapshot(map(sampling.get("before_census"))),historical),sampling.get("comparison")),
                        "actual complete original sampling comparison replays unchanged");
            }else{
                sourceRaw=map(map(history.get("ordinary_censuses")).get("captured_census"));historical=snapshot(sourceRaw);
                check(historical.sha.equals(map(history.get("pre_encoding")).get("before_snapshot_sha256")),"exact captured original census before PNG");
                check(same(NativeCtripFormObservation.compare(historical,snapshot(map(map(history.get("ordinary_censuses")).get("paired_census")))),history.get("pre_encoding")),
                        "actual complete original paired classification replays unchanged");
            }
            check(historical.nodes.size()==n(collection,"visited_nodes"),"full source contains every original visited node");
            // Production nativeActionSnapshot starts from ActionGuard.identity.
            // Only the new action's actual journaled observation context differs
            // from the earlier observation-comparison envelope. No raw node or
            // capture time is changed and the archived census remains untouched.
            Map<String,Object> env=changed(historical.env,"origin_observation_id",frame.observationId);
            source=new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(historical.nodes.values()));
            check(source.nodes.size()==historical.nodes.size(),"all original complete rows retained in action envelope");
            for(NativeAppEvidence.Node row:retained){
                NativeActionSnapshotCheck.Node raw=source.node(row.path);
                check(raw.pkg.equals(row.packageName)&&raw.cls.equals(row.className)&&raw.view.equals(row.viewId)
                        &&raw.text.equals(row.text)&&raw.desc.equals(row.description)&&raw.parent.equals(row.parentClass)
                        &&raw.bounds.equals(Arrays.asList(row.left,row.top,row.right,row.bottom))
                        &&same(raw.v.get("selected"),row.selected)&&same(raw.v.get("checkable"),row.checkable)&&same(raw.v.get("checked"),row.checked),
                        "complete original retained path matches full census "+row.path);
            }
            record=read(String.format(Locale.ROOT,"step-%02d-action.json",step));action=map(record.get("action"));
            Map<String,Object> execution=map(record.get("action_execution"));guard=map(execution.get("native_action_guard"));
            check(frame.taskId.equals(execution.get("task_id"))&&frame.observationId.equals(execution.get("observation_id"))
                    &&frame.authorizationSha.equals(execution.get("authorization_sha256"))
                    &&frame.generation.equals(execution.get("background_generation"))&&frame.displayId==n(execution,"display_id")
                    &&frame.windowId==n(execution,"window_id"),"actual ActionWork journal task/window/source binding");
            check("click".equals(action.get("action"))&&frame.observationId.equals(action.get("observation_id"))
                    &&frame.packageName.equals(action.get("package"))&&s(record,"model_run_id").equals(guard.get("model_run_id")),
                    "actual original model action/guard binding");
            check(n(guard,"deadline_elapsed_ms")==n(execution,"deadline_elapsed_ms")
                    &&n(guard,"issued_elapsed_ms")<=n(execution,"queued_elapsed_ms")
                    &&n(guard,"deadline_elapsed_ms")-n(guard,"issued_elapsed_ms")<=8000,"unchanged actual action budget");
            NativeAppEvidence.Node selected=frame.byId.get(s(action,"node_id"));
            check("n33".equals(selected.id)&&"0/0/2/5".equals(selected.path)
                    &&selected.label.equals(action.get("node_label")),"actual originally model-selected date target");
            Map<String,Object> identity=new LinkedHashMap<String,Object>();for(String k:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(k,source.env.get(k));
            intent=new NativeActionSnapshotCheck.Intent(s(guard,"purpose"),frame.packageName,selected.path,selected.label,
                    s(source.node(selected.path).v,"ref_signature_sha256"),s(guard,"model_run_id"),selected.id,s(guard,"action_sha256"),
                    s(guard,"query_history_sha256"),identity,n(guard,"issued_elapsed_ms"),n(guard,"deadline_elapsed_ms"));
            Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("step",step);row.put("frame",frame.evidence());
            row.put("original_full_census_sha256",historical.sha);row.put("current_attempt_envelope_sha256",source.sha);
            row.put("current_attempt_origin_from_original_journal",frame.observationId);row.put("actual_guard",guard);
            row.put("private_ActionGuard_or_NodeRef_constructed",false);row.put("first_failed_path_known",false);actual.add(row);
        }
    }
    static Map<String,Object> qualify(NativeAppEvidence.Frame f,NativeActionSnapshotCheck.Snapshot s,NativeActionSnapshotCheck.Intent i)throws Exception{
        Class<?> c=Class.forName("org.trillionnium.hepta.local.NativeCtripPixelFormRead");
        Method m=c.getDeclaredMethod("original",NativeAppEvidence.Frame.class,NativeActionSnapshotCheck.Snapshot.class,NativeActionSnapshotCheck.Intent.class);
        m.setAccessible(true);try{return map(m.invoke(null,f,s,i));}catch(InvocationTargetException e){
            Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;throw new AssertionError(t);
        }
    }
    static NativeActionSnapshotCheck.Intent intent(Original o,String purpose,String node,String path,String label,String reference,String history,
            Map<String,Object> id,long start,long deadline){
        return new NativeActionSnapshotCheck.Intent(purpose,o.frame.packageName,path,label,reference,o.intent.run,node,o.intent.actionSha,history,id,start,deadline);
    }
    static NativeActionSnapshotCheck.Snapshot env(Original o,String key,Object value){
        return new NativeActionSnapshotCheck.Snapshot(changed(o.source.env,key,value),new ArrayList<NativeActionSnapshotCheck.Node>(o.source.nodes.values()));
    }
    static NativeActionSnapshotCheck.Snapshot row(Original o,String path,String key,Object value){
        List<NativeActionSnapshotCheck.Node> list=new ArrayList<NativeActionSnapshotCheck.Node>();
        for(NativeActionSnapshotCheck.Node n:o.source.nodes.values())list.add(path.equals(n.path)?new NativeActionSnapshotCheck.Node(changed(n.v,key,value)):n);
        return new NativeActionSnapshotCheck.Snapshot(o.source.env,list);
    }
    static NativeAppEvidence.Frame flags(Original o,boolean truncated,boolean complete,int type,boolean metadata,long captured){
        NativeAppEvidence.Frame f=o.frame;
        return new NativeAppEvidence.Frame(f.taskId,f.ownerSha,f.targetSha,f.authorizationSha,f.selectionSha,f.observationId,f.packageName,f.generation,
                f.treeSha,f.stateSha,f.screenshotSha,f.sourceRecordSha,f.completionFrameSha,f.displayId,f.windowId,f.rotation,f.width,f.height,
                f.left,f.top,f.right,f.bottom,captured,truncated,complete,f.nodes,type,metadata,f.profileWindow,null);
    }
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);task=Paths.get(args[1]);Path out=Paths.get(args[2]);final Original[] r=new Original[2];
        one("actual step02 complete pixel frame/history/action journal",()->r[0]=new Original(2));
        one("actual step03 distinct complete pixel frame/history/new action journal",()->r[1]=new Original(3));
        final Original a=r[0],b=r[1];
        one("actual failed read is not a replay or known failed path",()->{
            check(Boolean.TRUE.equals(a.record.get("stale"))&&Boolean.FALSE.equals(a.record.get("dispatched"))
                    &&Boolean.FALSE.equals(map(a.record.get("action_execution")).get("effect_entered")),"step02 no effect");
            check(!Files.exists(task.resolve("step-02-after.json"))&&!map(a.record.get("action_execution")).containsKey("departure_year_census_retry"),"actual missing after/no retry evidence retained");
            check(Boolean.TRUE.equals(b.record.get("dispatched"))&&!a.intent.run.equals(b.intent.run)
                    &&!a.frame.observationId.equals(b.frame.observationId),"step03 new observation/new model request, not automatic redispatch");
            check(Boolean.FALSE.equals(map(a.record.get("action_execution")).get("automatic_redispatch")),"no actual automatic replay");
        });
        one("unchanged existing source classifier accepts complete historical forms only",()->{
            for(Original o:r){Map<String,Object> q=NativeCtripFormObservation.compare(o.source,o.source);
                check(Boolean.TRUE.equals(q.get("full_census_compared"))&&Boolean.FALSE.equals(q.get("grants_action_authority")),"self-classification not input authority");}
        });
        if(!candidate){
            one("baseline has no PIXELS source helper and actual capture is null",()->{
                boolean absent=false;try{Class.forName("org.trillionnium.hepta.local.NativeCtripPixelFormRead");}catch(ClassNotFoundException expected){absent=true;}
                check(absent&&a.frame.capture==null&&b.frame.capture==null,"unchanged baseline entry excludes actual PIXELS source");
            });
        }else{
            one("both actual original sources qualify only as private-attempt source data",()->{
                for(Original o:r){Map<String,Object> q=qualify(o.frame,o.source,o.intent);
                    check(q.get("original_png_sha256").equals(o.frame.screenshotSha)&&q.get("original_census_sha256").equals(o.source.sha),"exact source hashes");
                    check(Boolean.FALSE.equals(q.get("grants_retry_authority"))&&Boolean.FALSE.equals(q.get("grants_action_authority"))
                            &&Boolean.FALSE.equals(q.get("source_is_current_claimed"))&&Boolean.FALSE.equals(q.get("pixels_relabelled_as_ax"))
                            &&Boolean.FALSE.equals(q.get("business_completion_verified"))&&Boolean.TRUE.equals(q.get("same_private_attempt_required")),"no authority/freshness/AX/business claim");
                    check(n(q,"original_action_deadline_elapsed_ms")==o.intent.deadline,"original deadline retained");
                    boolean frozen=false;try{q.put("grants_action_authority",true);}catch(UnsupportedOperationException expected){frozen=true;}check(frozen,"immutable diagnostic");
                }
            });
            one("cross-observation/census refuses",()->reject(()->qualify(a.frame,b.source,a.intent)));
            one("cross-original intent refuses",()->reject(()->qualify(a.frame,a.source,b.intent)));
            for(String k:Arrays.asList("task_id","owner_sha256","target_sha256","authorization_sha256","selection_sha256","installed_set_sha256","goal_sha256")){
                final String key=k;one("wrong original "+key,()->reject(()->qualify(a.frame,env(a,key,String.join("",Collections.nCopies("task_id".equals(key)?32:64,"task_id".equals(key)?"a":"b"))),a.intent)));
            }
            one("different profile UID refuses",()->reject(()->qualify(a.frame,env(a,"profile_full_uid",1010368),a.intent)));
            one("different leaf refuses",()->reject(()->qualify(a.frame,env(a,"profile_task_id",1000049),a.intent)));
            one("different display refuses",()->reject(()->qualify(a.frame,env(a,"display_id",222),a.intent)));
            one("different window refuses",()->reject(()->qualify(a.frame,env(a,"window_id",976),a.intent)));
            one("different rotation refuses",()->reject(()->qualify(a.frame,env(a,"rotation",1),a.intent)));
            one("unobserved or incomplete original frame refuses",()->{
                reject(()->qualify(flags(a,true,false,1,true,a.frame.capturedElapsedMs),a.source,a.intent));
                reject(()->qualify(flags(a,false,false,1,true,a.frame.capturedElapsedMs),a.source,a.intent));
                reject(()->qualify(flags(a,false,true,1,false,a.frame.capturedElapsedMs),a.source,a.intent));
                reject(()->qualify(flags(a,false,true,2,true,a.frame.capturedElapsedMs),a.source,a.intent));
            });
            one("capture cannot be moved after action or before full source",()->{
                reject(()->qualify(a.frame,env(a,"captured_elapsed_ms",a.frame.capturedElapsedMs+1),a.intent));
                reject(()->qualify(a.frame,a.source,intent(a,a.intent.purpose,a.intent.node,a.intent.path,a.intent.label,a.intent.refSha256,null,a.intent.identity,a.frame.capturedElapsedMs-1,a.frame.capturedElapsedMs+7998)));
            });
            one("partial census and omitted nodes refuse before source qualification",()->{
                reject(()->env(a,"full_native_complete",false));reject(()->env(a,"node_omissions",1));reject(()->env(a,"pending",1));
                List<NativeActionSnapshotCheck.Node> list=new ArrayList<NativeActionSnapshotCheck.Node>(a.source.nodes.values());list.remove(list.size()-1);
                reject(()->new NativeActionSnapshotCheck.Snapshot(a.source.env,list));
            });
            one("exact date NodeRef retained",()->reject(()->qualify(a.frame,row(a,a.intent.path,"ref_signature_sha256",String.join("",Collections.nCopies(64,"c"))),a.intent)));
            one("changed complete date text refuses",()->reject(()->qualify(a.frame,row(a,a.intent.path,"text","12月12日"),a.intent)));
            one("hidden or disabled date refuses",()->{
                reject(()->qualify(a.frame,row(a,a.intent.path,"visible",false),a.intent));
                reject(()->qualify(a.frame,row(a,a.intent.path,"enabled",false),a.intent));
            });
            one("date class/selection/geometry refuse",()->{
                reject(()->qualify(a.frame,row(a,a.intent.path,"class","android.widget.Button"),a.intent));
                reject(()->qualify(a.frame,row(a,a.intent.path,"selected",true),a.intent));
                reject(()->qualify(a.frame,row(a,a.intent.path,"bounds",Arrays.asList(80,793,420,937)),a.intent));
            });
            one("no alternate target from same original",()->reject(()->qualify(a.frame,a.source,intent(a,a.intent.purpose,"n0",a.intent.path,a.intent.label,a.intent.refSha256,null,a.intent.identity,a.intent.started,a.intent.deadline))));
            one("query or invented history cannot use pixel YEAR branch",()->{
                reject(()->qualify(a.frame,a.source,intent(a,NativeActionSnapshotCheck.QUERY,a.intent.node,a.intent.path,a.intent.label,a.intent.refSha256,a.intent.actionSha,a.intent.identity,a.intent.started,a.intent.deadline)));
                reject(()->qualify(a.frame,a.source,intent(a,a.intent.purpose,a.intent.node,a.intent.path,a.intent.label,a.intent.refSha256,a.intent.actionSha,a.intent.identity,a.intent.started,a.intent.deadline)));
            });
            one("deadline extension refuses at unchanged Intent contract",()->reject(()->intent(a,a.intent.purpose,a.intent.node,a.intent.path,a.intent.label,a.intent.refSha256,null,a.intent.identity,a.intent.started,a.intent.started+8001)));
        }
        for(Map.Entry<String,String> e:originals.entrySet())check(e.getValue().equals(sha(Files.readAllBytes(task.resolve(e.getKey())))),"original bytes unchanged after cases");
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("passed",true);result.put("kind",args[0]);
        result.put("cases",cases.size());result.put("assertions",assertions);result.put("case_names",cases);result.put("actual_sources",actual);result.put("originals",originals);
        result.put("phone_operations",0);result.put("Android_IO_or_Service_callback_executed",false);result.put("private_ActionGuard_or_NodeRef_constructed",false);
        result.put("Service_read_discard_succeeded_on_phone",false);result.put("business_success",false);result.put("first_failed_native_path_known",false);
        Files.write(out,(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("kind",args[0]).put("cases",cases.size()).put("assertions",assertions).toString());
    }
}
