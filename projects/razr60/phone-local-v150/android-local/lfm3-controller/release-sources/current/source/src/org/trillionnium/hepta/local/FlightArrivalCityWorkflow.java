package org.trillionnium.hepta.local;

import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;

/** Finite arrival-city transition data and sequencing. IO retains every live
 * capability. JSON, a fixture and a selected label never authorize input.
 * Only the observed initial domestic destination picker is supported. */
final class FlightArrivalCityWorkflow {
    static final String SCHEMA="hepta.flight-arrival-city-workflow.v1";
    static final int MAX_INPUTS=2,MAX_READS_PER_STAGE=4;
    static final long MAX_MILLIS=20000;
    static final String OPEN="open_arrival",SELECT="select_arrival",READBACK="readback";
    private static final String P=CtripFlightFields.PREFIX;
    private FlightArrivalCityWorkflow(){}

    interface Frame extends AutoCloseable {
        JSONObject source();
        void requireOpen()throws Exception;
        void close();
    }
    interface IO {
        long now();
        void requireCurrent()throws Exception;
        Frame capture()throws Exception;
        void pause(long millis)throws Exception;
        JSONObject dispatch(Frame source,Candidate candidate,int ordinal)throws Exception;
    }
    static final class Candidate {
        final String phase,node,label,path;
        Candidate(String phase,String node,String label,String path){
            this.phase=phase;this.node=node;this.label=label;this.path=path;
        }
        JSONObject evidence()throws Exception{return new JSONObject().put("phase",phase)
                .put("node_id",node).put("node_path",path).put("node_label",label)
                .put("serialized_record_grants_authority",false);}
    }
    static final class Plan {
        final String owner;
        final JSONObject fields,source,before;
        final Candidate open;
        private Plan(String owner,JSONObject fields,JSONObject source,JSONObject before,Candidate open)throws Exception{
            this.owner=owner;this.fields=copy(fields);this.source=copy(source);this.before=copy(before);this.open=open;
        }
    }
    /** Eligibility before the tool starts. Unsupported pages stay in the
     * unchanged generic loop; no such fallback exists inside execute(). */
    static Plan initial(String owner,JSONObject fields,JSONObject source)throws Exception{
        requireFields(owner,fields);requireSource(source);
        need(GeneralAppSearchProposal.Spec.parse(owner,CtripFlightFields.PACKAGE).ownerSha.equals(source.getString("owner_sha256")),"ORIGINAL_OWNER_HASH");
        requireRequest(fields,source.getJSONObject("flight_result").getJSONObject("request"));
        CtripFlightFields.Page page=CtripFlightFields.inspect(source.getJSONArray("nodes"),source.getInt("window_id"));
        if(!CtripFlightFields.FORM.equals(page.phase)||page.form==null)return null;
        CtripFlightFields.Form f=page.form;
        if(!fields.getString("from").equals(f.from.text)||fields.getString("to").equals(f.to.text))return null;
        requirePassengers(f);complete(page.tree);
        GeneralAppObservation.FlightFormNavigation nav=GeneralAppObservation.FlightFormNavigation.inspect(
                owner,CtripFlightFields.PACKAGE,10,GeneralAppCalendarDateTool.CTRIP_VERSION,
                GeneralAppCalendarDateTool.CTRIP_APK,source.getJSONArray("nodes"),source.getInt("window_id"));
        if(!nav.offersCity(f.to.id))return null;
        return new Plan(owner,fields,source,values(f),new Candidate(OPEN,f.to.id,nav.labels.get(f.to.id),f.to.path));
    }
    static void requireFields(String owner,JSONObject fields)throws Exception{
        GeneralAppSearchProposal.Spec spec=GeneralAppSearchProposal.Spec.parse(owner,CtripFlightFields.PACKAGE);
        need(spec!=null&&"search_flights".equals(spec.tool),"ORIGINAL_FLIGHT_FIELDS");
        spec.parseProposal(fields.toString());
    }
    static Candidate current(Plan plan,String phase,JSONArray nodes,int window)throws Exception{
        if(OPEN.equals(phase)){
            CtripFlightFields.Page page=CtripFlightFields.inspect(nodes,window);
            need(CtripFlightFields.FORM.equals(page.phase)&&page.form!=null,"CURRENT_COMPLETE_FORM");
            complete(page.tree);requirePassengers(page.form);
            need(values(page.form).toString().equals(plan.before.toString()),"CURRENT_FORM_VALUES_CHANGED");
            GeneralAppObservation.FlightFormNavigation nav=GeneralAppObservation.FlightFormNavigation.inspect(
                    plan.owner,CtripFlightFields.PACKAGE,10,GeneralAppCalendarDateTool.CTRIP_VERSION,
                    GeneralAppCalendarDateTool.CTRIP_APK,nodes,window);
            need(nav.offersCity(page.form.to.id),"CURRENT_ARRIVAL_NOT_OFFERED");
            return new Candidate(OPEN,page.form.to.id,nav.labels.get(page.form.to.id),page.form.to.path);
        }
        need(SELECT.equals(phase),"UNKNOWN_PHASE");
        return picker(nodes,window,plan.fields.getString("to"));
    }
    /** Structural role from the retained real destination picker. It neither
     * recognizes search results nor offers typing, scrolling or another city. */
    static Candidate picker(JSONArray rows,int window,String city)throws Exception{
        need(city!=null&&city.matches("[\\p{IsHan}]{2,12}")
                &&!GeneralAppActionPolicy.confirmationRequiredFields(city,"",""),"LITERAL_CITY_REQUIRED");
        CtripFlightFields.Tree t=new CtripFlightFields.Tree(rows,window);complete(t);
        need(!t.has(P+"bt_submit_inquire")&&!t.has(P+"calendar_month_title_left_tv")
                &&!t.has("单程列表页")&&!t.has(P+"llLogin")&&!t.has(P+"bLoginBtn")
                &&!t.has(P+"tvDoLogin")&&!t.has(P+"sdk_dis_ad_close")
                &&!t.has(P+"common_boot_permission_content_tv"),"PICKER_DOMAIN");
        CtripFlightFields.Node root=t.path("0"),backdrop=t.id(P+"flight_layer_bg_anim_view"),panel=t.id(P+"flight_layer_pull_down_view");
        CtripFlightFields.Node content=t.id(P+"city_list_content_container"),title=t.id(P+"city_list_main_title");
        CtripFlightFields.Node input=t.id(P+"et_input"),group=t.id(P+"group_top_multi_city_and_search");
        CtripFlightFields.Node coordinator=t.id(P+"coordinator"),tabs=t.id(P+"city_list_main_tab"),list=t.id(P+"flight_city_list_view");
        // The real picker reuses hot_city_title for 热门地区. Bind the
        // unique literal 热门推荐 header, then its exact direct card.
        CtripFlightFields.Node hot=null;
        for(CtripFlightFields.Node n:t.nodes)if((P+"hot_city_title").equals(n.resource)&&"热门推荐".equals(n.text)){
            need(hot==null,"AMBIGUOUS_HOT_CITY_HEADER");hot=n;
        }
        need(hot!=null,"MISSING_HOT_CITY_HEADER");CtripFlightFields.Node card=t.byId.get(hot.parent);
        need("android.widget.FrameLayout".equals(root.clazz)&&root.parent.isEmpty()&&root.children==2
                &&root.usable()&&root.id.equals(backdrop.parent)&&root.id.equals(panel.parent)
                &&"0/0".equals(backdrop.path)&&"0/1".equals(panel.path)
                &&"android.view.View".equals(backdrop.clazz)&&"android.widget.LinearLayout".equals(panel.clazz)
                &&panel.children==1&&panel.click()&&backdrop.click()&&panel.within(root)&&backdrop.within(root),"PICKER_ROOT");
        need(content.parent.equals(panel.id)&&"android.view.ViewGroup".equals(content.clazz)&&content.children==5
                &&content.within(panel)&&title.parent.equals(content.id)&&title.path.equals(content.path+"/2")
                &&plain(title,"android.widget.TextView",false)&&"选择目的地".equals(title.text)
                &&row(rows,title.id).getString("hint").isEmpty(),"DESTINATION_TITLE");
        need(group.parent.equals(content.id)&&group.path.equals(content.path+"/3")
                &&"android.widget.FrameLayout".equals(group.clazz)&&group.children==2
                &&input.parent.equals(group.id)&&input.path.equals(group.path+"/1")
                &&"android.widget.EditText".equals(input.clazz)&&input.usable()&&input.editable&&!input.password
                &&input.children==0&&!row(rows,input.id).getBoolean("focused")&&!input.scrollable
                &&"搜索城市/国家中英文或拼音".equals(input.text)
                &&"搜索城市/国家中英文或拼音".equals(row(rows,input.id).getString("hint"))
                &&row(rows,input.id).getBoolean("showing_hint_text"),"UNFILTERED_PICKER_SEARCH");
        need(coordinator.parent.equals(content.id)&&coordinator.path.equals(content.path+"/4")
                &&"android.view.ViewGroup".equals(coordinator.clazz)&&coordinator.children==3
                &&tabs.parent.equals(coordinator.id)&&tabs.path.equals(coordinator.path+"/0")
                &&"android.widget.HorizontalScrollView".equals(tabs.clazz)&&tabs.children==2
                &&list.parent.equals(coordinator.id)&&list.path.equals(coordinator.path+"/1")
                &&"android.widget.ListView".equals(list.clazz)&&list.usable()&&list.scrollable&&!list.editable
                &&!list.clickable&&list.within(coordinator),"DOMESTIC_CITY_LIST");
        CtripFlightFields.Node domestic=t.path(tabs.path+"/0"),international=t.path(tabs.path+"/1");
        need("国内".equals(domestic.description)&&domestic.selected&&!domestic.clickable
                &&"国际/中国港澳台".equals(international.description)&&!international.selected
                &&domestic.parent.equals(tabs.id)&&international.parent.equals(tabs.id),"DOMESTIC_TAB");
        need(card!=null&&card.parent.equals(list.id)&&"android.widget.LinearLayout".equals(card.clazz)
                &&card.within(list)&&plain(hot,"android.widget.TextView",false)&&"热门推荐".equals(hot.text)
                &&hot.path.equals(card.path+"/0"),"HOT_CITY_ROLE");
        CtripFlightFields.Node exact=null;
        for(CtripFlightFields.Node n:t.nodes){
            need(!n.password,"PASSWORD_SURFACE");
            if(n.visible&&city.equals(n.text)){need(exact==null,"AMBIGUOUS_LITERAL_CITY");exact=n;}
        }
        need(exact!=null&&plain(exact,"android.widget.TextView",true)&&exact.parent.equals(card.id)
                &&exact.resource.isEmpty()&&exact.children==0&&exact.within(card)&&exact.within(list)
                &&row(rows,exact.id).getString("hint").isEmpty()
                &&!row(rows,exact.id).getBoolean("showing_hint_text")&&!row(rows,exact.id).getBoolean("heading")
                &&!row(rows,exact.id).getBoolean("collection"),"UNIQUE_CURRENT_CITY_LEAF");
        return new Candidate(SELECT,exact.id,city,exact.path);
    }
    private static boolean plain(CtripFlightFields.Node n,String clazz,boolean click){
        return n!=null&&n.usable()&&clazz.equals(n.clazz)&&n.clickable==click&&!n.editable&&!n.password
                &&!n.scrollable&&!n.selected&&!n.checkable&&!n.checked&&n.children==0&&n.description.isEmpty()
                &&(!click||n.actions.contains(16))&&!n.actions.contains(32)&&!n.actions.contains(2097152)
                &&!n.actions.contains(4096)&&!n.actions.contains(8192);
    }
    static JSONObject readback(Plan plan,JSONObject source)throws Exception{
        requireSource(source);CtripFlightFields.Page page=CtripFlightFields.inspect(source.getJSONArray("nodes"),source.getInt("window_id"));
        need(CtripFlightFields.FORM.equals(page.phase)&&page.form!=null,"RETURNED_COMPLETE_FORM");complete(page.tree);requirePassengers(page.form);
        need(plan.fields.getString("from").equals(page.form.from.text)&&plan.fields.getString("to").equals(page.form.to.text),"RETURNED_ROUTE_DIFFERS");
        return values(page.form).put("observation_id",source.getString("observation_id"))
                .put("graph_sha256",source.getString("graph_sha256"));
    }
    private static void requirePassengers(CtripFlightFields.Form f){
        need("1成人".equals(f.adults.text)&&"0儿童".equals(f.children.text)&&"0婴儿".equals(f.infants.text)
                &&f.trip.selected&&f.economy.selected,"ORIGINAL_PASSENGER_CABIN_TRIP");
    }
    private static JSONObject values(CtripFlightFields.Form f)throws Exception{return new JSONObject()
            .put("from",f.from.text).put("to",f.to.text).put("displayed_date",f.date.text)
            .put("adults",f.adults.text).put("children",f.children.text).put("infants",f.infants.text)
            .put("trip",f.trip.description).put("cabin",f.economy.description);}
    static void requireSource(JSONObject source)throws Exception{
        need(source!=null&&"hepta.general-app-observation.v1".equals(source.getString("schema"))
                &&Boolean.TRUE.equals(source.get("complete"))&&CtripFlightFields.PACKAGE.equals(source.getString("package"))
                &&source.getInt("display_id")>1&&source.getInt("physical_input_count")==0,"OWNED_COMPLETE_SOURCE");
        JSONObject auth=source.optJSONObject("ordinary_authentication_surface_restriction");
        need(auth!=null&&Boolean.FALSE.equals(auth.get("authentication_page")),"AUTHENTICATION_SURFACE");
        JSONObject proof=source.getJSONObject("flight_result");
        need(proof.getBoolean("supported")&&!"AUTHENTICATION_REQUIRED".equals(proof.optString("reason"))
                &&!proof.optBoolean("actual_query_accepted"),"ORIGINAL_UNSUBMITTED_FLIGHT");
        for(String key:Arrays.asList("task_id","generation","owner_sha256","authorization_sha256","target_sha256","package"))
            need(source.getString(key).equals(proof.getString(key))&&source.getString(key).equals(auth.getString(key)),"SOURCE_PROOF_SCOPE");
        JSONObject owned=source.getJSONObject("window_after");
        need(source.getInt("display_id")==proof.getInt("display_id")&&source.getInt("display_id")==owned.getInt("display_id")
                &&source.getInt("window_id")==owned.getInt("window_id")&&source.getInt("task_id_android")==owned.getInt("task_id")
                &&owned.getInt("user_id")==10,"SOURCE_PROOF_WINDOW");
    }
    static void requireSameScope(JSONObject original,JSONObject current,long returnedAt,long now,long deadline)throws Exception{
        requireSource(current);
        for(String key:Arrays.asList("task_id","generation","owner_sha256","authorization_sha256","target_sha256","package"))
            need(original.getString(key).equals(current.getString(key)),"SCOPE_"+key.toUpperCase(java.util.Locale.ROOT));
        for(String key:Arrays.asList("display_id","task_id_android"))need(original.getInt(key)==current.getInt(key),"OWNED_TASK_CHANGED");
        requireRequest(original.getJSONObject("flight_result").getJSONObject("request"),current.getJSONObject("flight_result").getJSONObject("request"));
        JSONObject a=original.getJSONObject("window_after"),b=current.getJSONObject("window_after");
        for(String key:Arrays.asList("display_id","task_id","parent_task_id","full_uid","user_id","user_serial"))
            need(a.getInt(key)==b.getInt(key),"OWNERSHIP_CHANGED");
        need(b.getInt("user_id")==10&&a.getString("task_token_id").equals(b.getString("task_token_id"))
                &&!original.getString("observation_id").equals(current.getString("observation_id"))
                &&current.getLong("started_elapsed_ms")>=returnedAt
                &&current.getLong("finished_elapsed_ms")>=current.getLong("started_elapsed_ms")
                &&current.getLong("finished_elapsed_ms")<=now&&now<deadline,"NEW_POST_ACTION_READ");
    }
    static JSONObject execute(Plan plan,IO io,Frame initial,long deadline,int firstStep)throws Exception{
        JSONArray effects=new JSONArray(),reads=new JSONArray();String phase=OPEN;int calls=0;
        try{
            io.requireCurrent();initial.requireOpen();need(io.now()<deadline&&firstStep>0,"INITIAL_BUDGET");
            Candidate first=current(plan,OPEN,initial.source().getJSONArray("nodes"),initial.source().getInt("window_id"));
            calls++;JSONObject opened=io.dispatch(initial,first,firstStep);requireAccepted(opened);effects.put(opened);
            phase=SELECT;boolean selected=false;JSONObject selectedReceipt=null,previousPicker=null;
            Candidate previousCandidate=null;
            for(int i=0;i<MAX_READS_PER_STAGE;i++){
                pause(io,deadline);try(Frame frame=io.capture()){
                    frame.requireOpen();io.requireCurrent();JSONObject source=frame.source();
                    requireSameScope(plan.source,source,opened.getLong("finished_elapsed_ms"),io.now(),deadline);reads.put(read(source,phase));
                    CtripFlightFields.Page page=CtripFlightFields.inspect(source.getJSONArray("nodes"),source.getInt("window_id"));
                    if(CtripFlightFields.FORM.equals(page.phase)){
                        need(previousPicker==null&&values(page.form).toString().equals(plan.before.toString()),"UNEXPECTED_FORM_AFTER_OPEN");continue;
                    }
                    Candidate target=picker(source.getJSONArray("nodes"),source.getInt("window_id"),plan.fields.getString("to"));
                    if(previousPicker!=null){
                        need(source.getInt("window_id")==previousPicker.getInt("window_id")
                                &&target.node.equals(previousCandidate.node)&&target.path.equals(previousCandidate.path)
                                &&target.label.equals(previousCandidate.label),"PICKER_CANDIDATE_IDENTITY_CHANGED");
                    }
                    // Only two consecutive complete graph/window reads may
                    // prepare a Child. Changed geometry consumes the same four
                    // read slots; no old candidate or action is rebound.
                    boolean stable=previousPicker!=null
                            &&source.getString("graph_sha256").equals(previousPicker.getString("graph_sha256"))
                            &&source.getString("window_set_sha256").equals(previousPicker.getString("window_set_sha256"));
                    reads.getJSONObject(reads.length()-1).put("stable_with_previous_complete_picker",stable);
                    previousPicker=copy(source);previousCandidate=target;
                    if(!stable)continue;
                    calls++;selectedReceipt=io.dispatch(frame,target,firstStep+1);requireAccepted(selectedReceipt);effects.put(selectedReceipt);selected=true;break;
                }
            }
            need(selected,"PICKER_NOT_READY_WITHIN_BOUND");phase=READBACK;
            for(int i=0;i<MAX_READS_PER_STAGE;i++){
                pause(io,deadline);try(Frame frame=io.capture()){
                    frame.requireOpen();io.requireCurrent();JSONObject source=frame.source();
                    requireSameScope(plan.source,source,selectedReceipt.getLong("finished_elapsed_ms"),io.now(),deadline);reads.put(read(source,phase));
                    CtripFlightFields.Page page=CtripFlightFields.inspect(source.getJSONArray("nodes"),source.getInt("window_id"));
                    if(CtripFlightFields.FORM.equals(page.phase))return terminal(effects,reads,calls,phase,true,null).put("form_readback",readback(plan,source));
                    picker(source.getJSONArray("nodes"),source.getInt("window_id"),plan.fields.getString("to"));
                }
            }
            throw new IllegalStateException("FLIGHT_CITY_RETURN_FORM_NOT_READY_WITHIN_BOUND");
        }catch(Exception error){throw new Failure(error,terminal(effects,reads,calls,phase,false,error));}
    }
    static final class Failure extends Exception{
        final JSONObject terminal;
        Failure(Exception cause,JSONObject terminal){super("FLIGHT_CITY_WORKFLOW_STOPPED",cause);this.terminal=terminal;}
    }
    private static JSONObject terminal(JSONArray effects,JSONArray reads,int calls,String phase,boolean verified,Exception failure)throws Exception{
        String code=failure==null?null:failure.getMessage();
        if(code!=null&&!code.matches("FLIGHT_CITY_[A-Z0-9_]{1,120}"))code="FLIGHT_CITY_RUNTIME_REJECTED";
        return new JSONObject().put("schema",SCHEMA).put("phase",phase).put("route_readback_verified",verified)
                .put("arrival_only",true).put("departure_selection_supported",false).put("effects",effects).put("reads",reads)
                .put("dispatch_calls",calls).put("maximum_input_attempts",MAX_INPUTS).put("maximum_reads_per_stage",MAX_READS_PER_STAGE)
                .put("picker_consecutive_stable_reads_required",2)
                .put("maximum_duration_ms",MAX_MILLIS).put("error_code",code==null?JSONObject.NULL:code)
                .put("automatic_retry",false).put("replay_allowed",false).put("query_submitted",false)
                .put("calendar_date_verified",false).put("business_goal_verified",false).put("model_issued",false)
                .put("model_coordinates_used",false).put("serialized_record_grants_authority",false);
    }
    private static void pause(IO io,long deadline)throws Exception{
        io.requireCurrent();need(deadline-io.now()>200,"READ_BUDGET_EXPIRED");io.pause(200);io.requireCurrent();need(io.now()<deadline,"READ_BUDGET_EXPIRED");
    }
    private static void requireAccepted(JSONObject receipt)throws Exception{
        need(receipt!=null&&Boolean.TRUE.equals(receipt.get("accepted"))&&Boolean.TRUE.equals(receipt.get("dispatch_attempted"))
                &&"click".equals(receipt.getString("action"))&&!receipt.has("error"),"ACCEPTED_CLICK_RETURN");
    }
    private static JSONObject read(JSONObject s,String phase)throws Exception{return new JSONObject().put("phase",phase)
            .put("observation_id",s.getString("observation_id")).put("graph_sha256",s.getString("graph_sha256"))
            .put("window_set_sha256",s.getString("window_set_sha256")).put("started_elapsed_ms",s.getLong("started_elapsed_ms"))
            .put("finished_elapsed_ms",s.getLong("finished_elapsed_ms"));}
    private static void complete(CtripFlightFields.Tree t){
        for(CtripFlightFields.Node n:t.nodes){int count=0;for(CtripFlightFields.Node c:t.nodes)if(n.id.equals(c.parent))count++;
            need(n.children>=0&&n.children==count,"COMPLETE_TREE");
            for(int i=0;i<n.children;i++)need(t.byPath.containsKey(n.path+"/"+i),"COMPLETE_TREE");}
    }
    private static JSONObject row(JSONArray rows,String id)throws Exception{
        for(int i=0;i<rows.length();i++)if(id.equals(rows.getJSONObject(i).getString("id")))return rows.getJSONObject(i);
        throw new IllegalStateException("FLIGHT_CITY_MISSING_ROW");
    }
    private static void requireRequest(JSONObject original,JSONObject current)throws Exception{
        for(String key:Arrays.asList("from","to","departure_date","trip","cabin"))need(original.getString(key).equals(current.getString(key)),"ORIGINAL_REQUEST_CHANGED");
        need(original.getInt("adults")==1&&current.getInt("adults")==1,"ORIGINAL_REQUEST_CHANGED");
    }
    private static JSONObject copy(JSONObject o)throws Exception{return new JSONObject(o.toString());}
    private static void need(boolean yes,String code){if(!yes)throw new IllegalStateException("FLIGHT_CITY_"+code);}
}
