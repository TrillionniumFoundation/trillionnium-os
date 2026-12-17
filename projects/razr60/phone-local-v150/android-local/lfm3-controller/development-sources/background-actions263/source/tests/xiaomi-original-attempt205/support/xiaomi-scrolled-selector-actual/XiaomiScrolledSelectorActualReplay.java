package org.trillionnium.hepta.local;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.lang.reflect.*;
import org.json.*;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Read-only production reader replay against externally supplied original
 * phone records, PNG bytes, full census receipts, and immutable OWNER.
 * Explicit synthetic negative/robustness cases are not device observations. */
public final class XiaomiScrolledSelectorActualReplay {
    interface Work { void run() throws Exception; }
    interface Change { void apply(Map<String,Object> census) throws Exception; }
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final List<Map<String,Object>> observations=new ArrayList<Map<String,Object>>();
    static boolean candidate;
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void one(String name,Work w){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);int before=assertions;
        try{w.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());t.printStackTrace();}
        r.put("assertions",assertions-before);
    }
    static void rejects(Work w)throws Exception{
        boolean rejected=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|IOException expected){rejected=true;}
        check(rejected,"production must refuse invalid or differently bound source");
    }
    @SuppressWarnings("unchecked") static Map<String,Object> m(Object v){return(Map<String,Object>)v;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Map<String,Object> c){return(List<Map<String,Object>>)c.get("nodes");}
    static String s(Map<String,Object> v,String k){return(String)v.get(k);}
    static long n(Map<String,Object> v,String k){return((Number)v.get(k)).longValue();}
    static Map<String,Object> json(byte[] raw){
        String v=new String(raw,StandardCharsets.UTF_8);
        if(!Arrays.equals(raw,v.getBytes(StandardCharsets.UTF_8)))throw new IllegalArgumentException("exact UTF8 source required");
        return new JSONObject(v).toMap();
    }
    static Map<String,Object> read(Path p)throws Exception{return json(Files.readAllBytes(p));}
    static String sha(byte[] v)throws Exception{
        StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(v))b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();
    }
    static Object copy(Object value){
        if(value instanceof Map){Map<String,Object> r=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:m(value).entrySet())r.put(e.getKey(),copy(e.getValue()));return r;}
        if(value instanceof List){List<Object> r=new ArrayList<Object>();for(Object x:(List<?>)value)r.add(copy(x));return r;}return value;
    }
    static Map<String,Object> row(Map<String,Object> c,String path){
        for(Map<String,Object> r:rows(c))if(path.equals(r.get("path")))return r;throw new IllegalArgumentException("missing original path "+path);
    }
    static void text(Map<String,Object> c,String path,String value){Map<String,Object> r=row(c,path);r.put("text",value);r.put("label",value);}
    static void description(Map<String,Object> c,String path,String value){Map<String,Object> r=row(c,path);r.put("description",value);r.put("label",value);}
    static final class Actual {
        final Path directory;
        final String id;
        final Map<String,Object> phone,receipt,binding,census,timeline,originalFrame;
        final byte[] receiptBytes,pngBytes,phoneBytes;
        final ProfileTarget profile;
        final WindowOwnership ownership;
        final NativeAppGoal goal;
        final PixelNativeCensusEvidence proof;
        final NativeAppEvidence.Frame frame;
        Actual(Path dir,String observation,int page,String receiptSha,String pngSha)throws Exception{
            directory=dir;id=observation;
            phoneBytes=Files.readAllBytes(dir.resolve("native-app-frame-"+id+".json"));phone=json(phoneBytes);
            receiptBytes=Files.readAllBytes(dir.resolve(id+"-pixels-native-census.json"));receipt=json(receiptBytes);
            pngBytes=Files.readAllBytes(dir.resolve(id+".png"));binding=m(receipt.get("binding"));
            census=m(copy(receipt.get("census")));timeline=m(receipt.get("capture_stages"));
            originalFrame=m(read(dir.resolve(String.format("native-app-page-%04d.json",page))).get("frame"));
            check(sha(phoneBytes).equals(originalFrame.get("phone_observation_record_sha256")),"complete original phone record matches its recorded Frame hash");
            goal=NativeAppGoal.parse(s(read(dir.resolve("owner.json")),"instruction"),s(binding,"package"));
            check(goal!=null&&goal.contractSha256.equals(binding.get("native_goal_sha256")),"exact original immutable goal");
            check(sha(receiptBytes).equals(receiptSha)&&sha(pngBytes).equals(pngSha),"externally pinned original census/PNG pair");
            check(sha(pngBytes).equals(receipt.get("png_sha256"))&&pngBytes.length==n(receipt,"png_bytes"),"original PNG hash and size");
            Map<String,Object> summary=m(phone.get("pixels_native_census"));
            check(receiptSha.equals(summary.get("receipt_sha256"))&&receiptBytes.length==n(summary,"receipt_bytes"),"original phone record references exact receipt bytes");
            check(id.equals(phone.get("observation_id"))&&id.equals(binding.get("observation_id"))&&id.equals(originalFrame.get("observation_id")),"one original observation");
            check(rows(census).size()==n(census,"visited")&&n(census,"retained")==((List<?>)phone.get("nodes")).size(),"externally pinned complete graph counts");
            profile=ProfileTarget.fromWire(s(m(phone.get("background_session")),"profile_target_wire"));
            Map<String,Object> window=m(census.get("profile_window"));
            ownership=new WindowOwnership(profile,s(window,"generation"),(int)n(window,"display_id"),(int)n(window,"window_id"),
                    (int)n(window,"task_id"),(int)n(window,"parent_task_id"),s(window,"task_token_id"),s(window,"proof_id"),
                    (int)n(window,"user_id"),n(window,"user_serial"),(int)n(window,"full_uid"),n(window,"observed_elapsed_ms"),n(window,"expires_elapsed_ms"));
            check(Objects.equals(ownership.evidence().get("proof_sha256"),window.get("proof_sha256")),"original historical window proof");
            Map<String,Object> typedOwner=NativeAppEvidence.profileActionIdentity(ownership);
            check(PixelNativeCensusEvidence.fingerprint(census.get("profile_window")).equals(PixelNativeCensusEvidence.fingerprint(ownership.evidence()))
                    &&PixelNativeCensusEvidence.fingerprint(census.get("profile_owner")).equals(PixelNativeCensusEvidence.fingerprint(typedOwner)),
                    "numeric rehydration changes no original window/owner facts");
            census.put("profile_window",ownership.evidence());census.put("profile_owner",typedOwner);
            PixelNativeCensusEvidence p=unpersisted(census,pngBytes);
            check(Arrays.equals(p.receiptBytes(),receiptBytes),"production full receipt reconstruction byte exact");
            proof=p.withPersistedReceipt(receiptBytes);frame=frame(census,proof,binding);
            check(NativeAppEvidence.fingerprint(frame.evidence()).equals(NativeAppEvidence.fingerprint(originalFrame)),"reconstructed full Frame evidence equals original");
            Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("observation_id",id);out.put("receipt_sha256",receiptSha);out.put("png_sha256",pngSha);
            out.put("source_record_sha256",originalFrame.get("phone_observation_record_sha256"));out.put("frame_sha256",originalFrame.get("completion_frame_sha256"));
            observations.add(out);
        }
        PixelNativeCensusEvidence unpersisted(Map<String,Object> c,byte[] png)throws Exception{
            PixelNativeCensusEvidence.Png pixels=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),(int)n(receipt,"png_width"),(int)n(receipt,"png_height"));
            return PixelNativeCensusEvidence.fromCapturedGraph(c,id,n(binding,"captured_elapsed_ms"),s(receipt,"installed_set_sha256"),pixels,timeline);
        }
        List<NativeAppEvidence.Node> nodes(Map<String,Object> c){
            List<NativeAppEvidence.Node> result=new ArrayList<NativeAppEvidence.Node>();
            for(Object value:(List<?>)phone.get("nodes")){
                Map<String,Object> v=m(value),position=m(v.get("native_tree_position"));
                Set<String> directions=new TreeSet<String>();for(Object x:(List<?>)v.get("scroll_directions"))directions.add((String)x);
                if(c==census){
                    // Actual replay takes every retained value from the original
                    // published phone record, independently of the raw census.
                    List<?> box=(List<?>)v.get("bounds");Map<String,Object> selected=m(v.get("native_selection_state"));
                    String text=v.containsKey("text")?s(v,"text"):"",desc=v.containsKey("description")?s(v,"description"):"";
                    String label=!text.trim().isEmpty()?text:!desc.trim().isEmpty()?desc:
                            "derived".equals(v.get("child_text_status"))?s(v,"child_text"):"";
                    result.add(new NativeAppEvidence.Node(s(v,"id"),s(v,"package"),s(v,"class_name"),
                        v.containsKey("view_id")?s(v,"view_id"):"",text,desc,s(position,"path"),s(position,"parent_class"),
                        s(v,"node_app_tree_sha256"),ObservedTargetLabels.project(label),
                        ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                        !Boolean.FALSE.equals(v.get("enabled")),Boolean.TRUE.equals(v.get("password")),Boolean.TRUE.equals(v.get("clickable")),
                        Boolean.TRUE.equals(v.get("editable")),Boolean.TRUE.equals(v.get("scrollable")),
                        (Boolean)selected.get("selected"),(Boolean)selected.get("checkable"),(Boolean)selected.get("checked"),directions));
                }else{
                    // These are explicitly synthetic semantic mutations. They
                    // never alter a source file or claim a captured phone frame.
                    Map<String,Object> r=row(c,s(position,"path"));List<?> box=(List<?>)r.get("bounds");
                    result.add(new NativeAppEvidence.Node(s(v,"id"),s(r,"package"),s(r,"class"),s(r,"view_id"),s(r,"text"),s(r,"description"),
                        s(r,"path"),s(r,"parent_class"),s(v,"node_app_tree_sha256"),ObservedTargetLabels.project(s(r,"label")),
                        ((Number)box.get(0)).intValue(),((Number)box.get(1)).intValue(),((Number)box.get(2)).intValue(),((Number)box.get(3)).intValue(),
                        Boolean.TRUE.equals(r.get("enabled")),Boolean.TRUE.equals(r.get("password")),Boolean.TRUE.equals(r.get("clickable")),
                        Boolean.TRUE.equals(r.get("editable")),Boolean.TRUE.equals(r.get("scrollable")),
                        (Boolean)r.get("selected"),(Boolean)r.get("checkable"),(Boolean)r.get("checked"),directions));
                }
            }
            return result;
        }
        NativeAppEvidence.Frame frame(Map<String,Object> c,PixelNativeCensusEvidence p,Map<String,Object> b){
            return new NativeAppEvidence.Frame(s(b,"task_id"),s(b,"owner_sha256"),s(b,"execution_target_sha256"),s(b,"task_authorization_sha256"),
                    s(b,"actual_selection_sha256"),s(b,"observation_id"),s(b,"package"),s(b,"background_generation"),s(b,"app_tree_sha256"),
                    s(b,"observation_state_sha256"),s(b,"screen_sha256"),s(originalFrame,"phone_observation_record_sha256"),
                    s(originalFrame,"completion_frame_sha256"),(int)n(b,"display_id"),(int)n(b,"window_id"),(int)n(b,"rotation"),
                    (int)n(b,"width"),(int)n(b,"height"),(int)n(b,"left"),(int)n(b,"top"),(int)n(b,"right"),(int)n(b,"bottom"),
                    n(b,"captured_elapsed_ms"),false,true,nodes(c),1,true,ownership,null,p);
        }
        NativeXiaomiProductPage.Page mutated(Change change)throws Exception{
            Map<String,Object> c=m(copy(census));change.apply(c);PixelNativeCensusEvidence p=unpersisted(c,pngBytes);
            return NativeXiaomiProductPage.inspect(goal,frame(c,p.withPersistedReceipt(p.receiptBytes()),binding));
        }
        void refuse(Change change)throws Exception{
            boolean rejected=false;try{NativeXiaomiProductPage.Page p=mutated(change);rejected=p.quote==null;}
            catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}
            check(rejected,"synthetic changed facts must not become a verified quote");
        }
        void unchanged()throws Exception{
            check(Arrays.equals(receiptBytes,Files.readAllBytes(directory.resolve(id+"-pixels-native-census.json"))),"original receipt unchanged");
            check(Arrays.equals(pngBytes,Files.readAllBytes(directory.resolve(id+".png"))),"original PNG unchanged");
            check(Arrays.equals(phoneBytes,Files.readAllBytes(directory.resolve("native-app-frame-"+id+".json"))),"original phone record unchanged");
        }
    }
    static Map<String,NativeActionSnapshotCheck.Node> nodeMap(Map<String,Object> census){
        Map<String,NativeActionSnapshotCheck.Node> out=new TreeMap<String,NativeActionSnapshotCheck.Node>();
        for(Map<String,Object> row:rows(census)){NativeActionSnapshotCheck.Node n=new NativeActionSnapshotCheck.Node(row);check(out.put(n.path,n)==null,"unique complete raw path");}
        return out;
    }
    static void set(Object instance,String field,Object value)throws Exception{
        Field f=instance.getClass().getDeclaredField(field);f.setAccessible(true);f.set(instance,value);
    }
    static NativeActionSnapshotCheck.Snapshot snapshot(Actual a)throws Exception{
        Field f=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");f.setAccessible(true);return (NativeActionSnapshotCheck.Snapshot)f.get(a.proof);
    }
    static NativeActionSnapshotCheck.Snapshot fresh(NativeActionSnapshotCheck.Snapshot original,Map<String,Object> census,long clock){
        Map<String,Object> env=new TreeMap<String,Object>(original.env);env.put("captured_elapsed_ms",clock);
        List<NativeActionSnapshotCheck.Node> nodes=new ArrayList<NativeActionSnapshotCheck.Node>(nodeMap(census).values());env.put("visited",nodes.size());
        return new NativeActionSnapshotCheck.Snapshot(env,nodes);
    }
    static final class H {
        final Path dir;final Actual before,after;final Map<String,Object> page,observed,query,card,history;
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization authorization;
        final TaskAuthorization.Gate gate;final NativeAppEvidence.Installed installed;final NativeXiaomiDetailScroll.Offer disclosure;
        final String owner;
        H(Path dir,Path settings)throws Exception{
            this.dir=dir;
            check(sha(Files.readAllBytes(dir.resolve("result.json"))).equals("fa181d3214abd33ab7b7cefdc71ce366a69aeceaeac53a5f0948984fee8c66b3"),"exact original failed-clean task");
            before=new Actual(dir,"194f256d94dd4f5f81e964dc198eb9e6",5,"1f9967e4704b3f0dc7111029d06c096f96ad99d5746cf2ce470282ca261e4754","bcef1443088a4db06c8af8e1b9a7b33c5d0db78d4f1b51e562cef71823468103");
            after=new Actual(dir,"a6720a2434c9492abae1734a37dd7fb3",6,"9f065f7d335f9df3097c1dd0adb967fb3dc1f9b228602df50609867acf5a011a","631f60045a08b9d810b4f99d01fba9d93837d81d37a251d94470e45303defd01");
            check(rows(before.census).size()==106&&before.frame.nodes.size()==60&&rows(after.census).size()==128&&after.frame.nodes.size()==89,"real complete pre-scroll and post-scroll counts");
            Map<String,Object> o=read(dir.resolve("owner.json")),oldTarget=m(m(o.get("task_authorization")).get("execution_target")),automatic=m(oldTarget.get("automatic_target_resolution"));owner=s(o,"instruction");
            byte[] saved=Files.readAllBytes(settings);check(sha(saved).equals("520e2ca18a11a95b48d72733046014403be31fc3d346574026fc0a9dd6634248"),"exact captured automatic targets");
            BackgroundAutoTargetPreferences.Snapshot prefs=BackgroundAutoTargetPreferences.decode(new String(saved,StandardCharsets.UTF_8));
            check(prefs.sha256.equals(automatic.get("saved_target_list_sha256")),"same original preference fingerprint");
            TaskAuthorization initial=TaskAuthorization.parse(owner);BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,prefs,initial);
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,r.confirm(r.choose(s(automatic,"selected_instance")),s(automatic,"start_nonce"),s(automatic,"actual_runtime_generation_id"),s(automatic,"actual_runtime_configuration_sha256")));
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);gate=authorization.bind(after.frame.taskId);
            check(target.targetSha256.equals(oldTarget.get("target_sha256"))&&authorization.sha256.equals(o.get("task_authorization_sha256"))
                    &&NativeAppObservation.selectionSha(selection).equals(after.frame.selectionSha),"production owner/selection/authorization equal original");
            installed=new NativeAppEvidence.Installed(before.profile);
            disclosure=NativeXiaomiDetailScroll.offer(target.nativeGoal,installed,before.frame,NativeXiaomiProductPage.inspect(target.nativeGoal,before.frame));
            check(disclosure!=null&&"n0".equals(disclosure.scroll.id),"original fully qualified detail disclosure offer");
            page=read(dir.resolve("native-app-page-0006.json"));observed=m(m(page.get("progress")).get("detail_scroll_observed"));
            query=m(observed.get("historical_query"));card=m(observed.get("historical_card_detail"));
            Map<String,Object> originalDisclosure=m(observed.get("detail_disclosure"));long finished=n(m(observed.get("attempt")),"dispatch_finished_elapsed_ms");
            check(NativeAppEvidence.fingerprint(disclosure.evidence()).equals(NativeAppEvidence.fingerprint(originalDisclosure.get("original_offer"))),"same actually offered pre-scroll source");
            check(NativeAppEvidence.fingerprint(NativeXiaomiDetailScroll.capturedAfter(disclosure,after.frame,finished))
                    .equals(NativeAppEvidence.fingerprint(originalDisclosure)),"original production complete after-effect proof, under its original deadline");
            check(NativeAppEvidence.fingerprint(after.frame.evidence()).equals(NativeAppEvidence.fingerprint(observed.get("after"))),"same archived after frame");
            history=NativeAppEvidence.map();history.put("query_sha256",NativeAppEvidence.fingerprint(query));history.put("card_detail_sha256",NativeAppEvidence.fingerprint(card));
        }
        NativeAppSession session(boolean originalHistory)throws Exception{
            NativeAppSession s=new NativeAppSession(after.frame.taskId,gate,selection,installed,after.frame.selectionSha,after.frame.generation,after.frame.displayId,()->{},(name,value)->{});
            if(originalHistory){
                // Explicit host historical-state port only. These are the exact
                // archived completed disclosure facts, not new dispatch tokens,
                // a fabricated successful query, or a live Binder capability.
                set(s,"detailScrollReserved",true);set(s,"detailScrollOffer",disclosure);
                set(s,"detailScrollAfter",after.frame);set(s,"detailScrollObserved",observed);
                set(s,"detailScrollQueryHistory",query);set(s,"detailScrollOpenHistory",card);
            }
            s.observed(after.frame);return s;
        }
        NativeXiaomiPreviewNavigation.Offer offer()throws Exception{
            return NativeXiaomiPreviewNavigation.afterDisclosure(target.nativeGoal,installed,after.frame,history,disclosure);
        }
        void unchanged()throws Exception{before.unchanged();after.unchanged();check(sha(Files.readAllBytes(dir.resolve("result.json"))).equals("fa181d3214abd33ab7b7cefdc71ce366a69aeceaeac53a5f0948984fee8c66b3"),"failed task history not rewritten");}
    }
    static ActionDecision action(H h,String kind,String node,String label,String status)throws Exception{
        Map<String,String> fields=new LinkedHashMap<String,String>();fields.put("action",kind);fields.put("observation_id",h.after.id);fields.put("package",h.after.frame.packageName);
        if(label!=null)fields.put("node_label",label);if(node!=null)fields.put("node_id",node);
        if("type".equals(kind))fields.put("text","explicit host negative");
        if("scroll".equals(kind))fields.put("direction","down");
        if("done".equals(kind)){fields.put("status",status);fields.put("summary","explicit host status, no phone success");}
        StringBuilder json=new StringBuilder("{");boolean first=true;for(Map.Entry<String,String> e:fields.entrySet()){
            if(!first)json.append(',');first=false;json.append(JSONObject.quote(e.getKey())).append(':').append(JSONObject.quote(e.getValue()));}
        return ActionDecision.parse(json.append('}').toString(),ActionDecision.IME_ACTION_SCHEMA);
    }
    static void refuses(Work w)throws Exception{
        boolean refused=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException|ActionDecision.InvalidActionException expected){refused=true;}
        check(refused,"production must refuse a validly parsed but ungranted action/changed proof");
    }
    static void noSelector(Actual a,Change change)throws Exception{
        Map<String,Object> c=m(copy(a.census));change.apply(c);
        check(NativeActionSnapshotCheck.previewRevealedSelector(nodeMap(c))==null,"changed or ambiguous semantic selector rejected");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("baseline|candidate ORIGINAL_TASK SETTINGS OUTPUT_JSON");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit comparison mode");
        H h=new H(Paths.get(args[1]),Paths.get(args[2]));
        one("actual_complete_frame_and_exact_recycled_selector_gap",()->{
            check(NativeActionSnapshotCheck.previewVisibleSelector(nodeMap(h.after.census))==null,"old16/20 matcher really does not admit actual6");
            NativeXiaomiProductPage.Page p=NativeXiaomiProductPage.inspect(h.target.nativeGoal,h.after.frame);
            check(p.quote==null&&"product_detail_unverified".equals(p.phase)&&p.missing.contains("unique_visible_exact_product_title_required"),"general quote/title gate stays closed after scrolling");
            check(NativeXiaomiPreviewNavigation.offer(h.target.nativeGoal,h.installed,h.after.frame,h.history,h.before.frame,2,true)==null,"unchanged generic navigation does not gain a new caller path");
        });
        one("actual_archived_completed_disclosure_reaches_real_Session_consumer",()->{
            NativeAppDomain d=h.session(true).domain();
            if(!candidate){check(d.preview==null&&d.clickIds.isEmpty()&&!d.resultReady&&d.missing.contains("unique_visible_exact_product_title_required"),"complete original history still reproduces actual baseline empty domain");return;}
            check(NativeXiaomiPreviewNavigation.PHASE.equals(d.phase)&&d.preview!=null&&d.clickIds.equals(Collections.singleton("n20")),"candidate offers only actual current selector");
            check("0/0/6".equals(d.preview.node.path)&&"Xiaomi路由器AX3000T · X1".equals(d.preview.node.label),"real current semantic entry, no old index");
            check(!d.preview.scroll()&&d.editValues.isEmpty()&&!d.backAllowed&&!d.resultReady&&d.orderPreview==null,"capture-only route grants no SKU/edit/buy/completion");
            d.requireCurrent(action(h,"click","n20",d.preview.node.label,null));
            for(String id:Arrays.asList("n9","n10","n11","n12","n13","n17","n0","n999")){
                NativeAppEvidence.Node original=h.after.frame.byId.get(id);
                final ActionDecision a=action(h,"click",id,original==null?"absent host negative":original.label,null);
                refuses(()->d.requireCurrent(a));
            }
            for(String kind:Arrays.asList("type","scroll")){final ActionDecision a=action(h,kind,"n20",d.preview.node.label,null);refuses(()->d.requireCurrent(a));}
            final ActionDecision success=action(h,"done",null,null,"success");refuses(()->d.requireCurrent(success));
        });
        one("same_real_frame_without_original_Session_history_stays_unprivileged",()->{
            NativeAppDomain d=h.session(false).domain();check(d.preview==null&&d.clickIds.isEmpty()&&!d.resultReady,"new Session cannot adopt screenshot as prior query/scroll authority");
        });
        if(candidate){
            one("typed_original_disclosure_and_owner_scope_remain_required",()->{
                check(h.offer()!=null,"specific original disclosure admits current selector");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.after.frame,h.history,null)==null,"missing typed disclosure refused");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.before.frame,h.history,h.disclosure)==null,"old source cannot be its new after frame");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(h.target.nativeGoal,h.installed,h.after.frame,Collections.<String,Object>emptyMap(),h.disclosure)==null,"missing query/card binding refused");
                check(NativeXiaomiPreviewNavigation.afterDisclosure(NativeAppGoal.parse("在小米商城查询小米路由器AX3000T的价格",NativeAppGoal.XIAOMI_PACKAGE),h.installed,h.after.frame,h.history,h.disclosure)==null,"quote-only or unrecognized owner cannot open selector");
            });
            for(final String[] change:new String[][]{{"0/0/5","text","规格"},{"0/0/6/0","text","Xiaomi路由器AX3000"},{"0/0/6/1","text"," X2"},
                    {"0/0/6","label","立即购买"},{"0/2/0","text","结算"},{"0/12/0","text","提交订单"}})
                one("semantic_role_reject_"+change[0]+"_"+change[1],()->noSelector(h.after,c->row(c,change[0]).put(change[1],change[2])));
            one("hidden_disabled_password_and_duplicate_roles_refused",()->{
                for(final String flag:Arrays.asList("visible","enabled"))noSelector(h.after,c->row(c,"0/0/6").put(flag,false));
                for(final String flag:Arrays.asList("password","editable","checked","selected","focused"))noSelector(h.after,c->row(c,"0/0/6").put(flag,true));
                noSelector(h.after,c->row(c,"0/2").put("selected",false));
                noSelector(h.after,c->row(c,"0/3").put("selected",true));
                noSelector(h.after,c->row(c,"0/0/7").put("text","已选"));
                noSelector(h.after,c->row(c,"0/0/6").put("ref_signature_sha256",null));
                noSelector(h.after,c->row(c,"0/0/6").put("children",3));
                noSelector(h.after,c->row(c,"0/0/6/1").put("bounds",Arrays.asList(580,292,638,338)));
            });
            one("same_service_full_snapshot_owner_deadline_and_no_effect_contract",()->{
                NativeActionSnapshotCheck.Snapshot old=snapshot(h.after);long start=h.after.frame.capturedElapsedMs+100,now=start+1;
                NativeActionSnapshotCheck.Snapshot fresh=fresh(old,h.after.census,now);Map<String,Object> identity=new TreeMap<String,Object>();
                for(String key:NativeActionSnapshotCheck.PROFILE_AUTHORITY)identity.put(key,old.env.get(key));
                NativeActionSnapshotCheck.Node node=old.node("0/0/6");
                NativeActionSnapshotCheck.Intent intent=new NativeActionSnapshotCheck.Intent(NativeActionSnapshotCheck.PREVIEW_SKU,NativeAppGoal.XIAOMI_PACKAGE,node.path,node.label,
                        (String)node.v.get("ref_signature_sha256"),NativeAppEvidence.hash("explicit host model run").substring(0,32),"n20",NativeAppEvidence.hash("explicit host future click"),
                        NativeAppEvidence.fingerprint(h.history),identity,start,start+7000);
                Map<String,Object> comparison=NativeActionSnapshotCheck.compare(intent,old,fresh,now);
                check(Boolean.FALSE.equals(comparison.get("grants_dispatch"))&&Boolean.FALSE.equals(comparison.get("business_verified"))
                        &&Boolean.TRUE.equals(comparison.get("live_node_chain_window_and_one_effect_recheck_required")),"pure read comparator is no dispatch token");
                for(final String path:Arrays.asList("0/0/6","0/0/20/0","0/13")){
                    Map<String,Object> changed=m(copy(h.after.census));row(changed,path).put("description","explicit host changed row");
                    refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,changed,now),now));
                }
                for(String key:Arrays.asList("owner_sha256","target_sha256","profile_task_token_id","window_id","display_id")){
                    Map<String,Object> env=new TreeMap<String,Object>(fresh.env);Object value=env.get(key);
                    env.put(key,value instanceof Number?Integer.valueOf(((Number)value).intValue()+1):key.contains("token")?"00000000-0000-4000-8000-000000000099":NativeAppEvidence.hash("foreign identity"));
                    refuses(()->NativeActionSnapshotCheck.compare(intent,old,new NativeActionSnapshotCheck.Snapshot(env,new ArrayList<NativeActionSnapshotCheck.Node>(fresh.nodes.values())),now));
                }
                refuses(()->NativeActionSnapshotCheck.compare(intent,old,fresh(old,h.after.census,start+7000),start+7000));
            });
        }
        one("all_used_originals_and_failed_result_remain_unchanged",()->h.unchanged());
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi159-actual-scrolled-selector-replay.v1");out.put("passed",passed);
        out.put("mode",args[0]);out.put("case_count",cases.size());out.put("assertions",assertions);out.put("cases",cases);out.put("actual_original_observations",observations);
        out.put("phone_operations",0);out.put("input_api_invoked",false);out.put("model_inference",false);out.put("host_archived_completed_disclosure_state_port",true);
        out.put("synthetic_fresh_snapshot_is_not_live_read",true);out.put("Session_effect_admission_qualified",false);out.put("sku_page_observed",false);out.put("business_success_claimed",false);
        Files.write(Paths.get(args[3]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(out).toString());
        if(!passed)throw new AssertionError("actual scrolled selector regression failed");
    }
}
