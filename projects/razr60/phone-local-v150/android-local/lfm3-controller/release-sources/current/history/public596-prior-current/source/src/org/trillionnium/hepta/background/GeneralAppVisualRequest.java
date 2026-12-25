package org.trillionnium.hepta.background;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Explicit General visual protocol. Image hashes and serialized window facts
 * are comparisons, never substitutes for a live broker preparation or channel.
 * v6 Back, v7 permission preparation and legacy calendar remain separate. */
public final class GeneralAppVisualRequest {
    public static final int VERSION=8;
    public static final String PREPARE="general_app_visual_prepare",CLICK="general_app_visual_click";
    public static final String PANEL_PREPARE="general_app_calendar_panel_prepare",PANEL_CLICK="general_app_calendar_panel_click";
    public static final String PANEL_SCHEMA="hepta.general-app-calendar-panel-input.v1";
    public static final String PANEL_SCOPE="ctrip1779_complete_modal_calendar_v1";
    public static final String ROUNDED_PREPARE="general_app_calendar_rounded_panel_prepare",ROUNDED_CLICK="general_app_calendar_rounded_panel_click";
    public static final String ROUNDED_SCHEMA="hepta.general-app-calendar-rounded-panel-input.v2";
    public static boolean roundedOperation(String value){return ROUNDED_PREPARE.equals(value)||ROUNDED_CLICK.equals(value);}
    public static boolean operation(String value){
        return PREPARE.equals(value)||CLICK.equals(value)||PANEL_PREPARE.equals(value)||PANEL_CLICK.equals(value)||roundedOperation(value);
    }
    public static final String SCHEMA="hepta.general-app-visual-input.v1";
    private static final Set<String> BASE=Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "version","op","request_id","generation","deadline_elapsed_ms","package","target_sha256",
            "display_scope_sha256","window_id","task_id","owner_task_id","owner_sha256","model_run_id",
            "observation_id","graph_sha256","window_set_sha256","attempt_id","window_ownership_wire",
            "image_sha256","pixels_sha256","width","height","rotation","x","y")));
    private static final Set<String> COMMIT,PANEL_BASE,PANEL_COMMIT;
    static {
        Set<String> fields=new LinkedHashSet<String>(BASE);
        fields.addAll(Arrays.asList("preparation_id","fresh_observation_id","fresh_capture_started_elapsed_ms",
                "fresh_capture_finished_elapsed_ms","fresh_image_sha256","fresh_pixels_sha256"));
        COMMIT=Collections.unmodifiableSet(fields);
        Set<String> panel=new LinkedHashSet<String>(BASE);
        panel.addAll(Arrays.asList("calendar_grant_id","calendar_date","calendar_reading_sha256",
                "calendar_panel_layout_sha256","calendar_panel_top","calendar_panel_pixels_sha256"));
        PANEL_BASE=Collections.unmodifiableSet(panel);
        panel=new LinkedHashSet<String>(COMMIT);panel.addAll(PANEL_BASE);
        panel.add("fresh_calendar_panel_pixels_sha256");PANEL_COMMIT=Collections.unmodifiableSet(panel);
    }
    public final String operation,requestId,generation,packageName,targetSha256,scopeSha256,ownerTask,ownerSha256;
    public final String modelRun,observation,graphSha256,windowSetSha256,attemptId,windowWire,imageSha256,pixelsSha256;
    public final String preparationId,freshObservation,freshImageSha256,freshPixelsSha256;
    public final int windowId,taskId,width,height,rotation,x,y;
    public final long deadline,freshStarted,freshFinished;
    public final String calendarGrant,calendarDate,calendarReadingSha256,calendarLayoutSha256,calendarPixelsSha256,freshCalendarPixelsSha256;
    public final int calendarTop;
    public final String calendarRoundedShapeSha256;

    private GeneralAppVisualRequest(Map<String,Object> m)throws BrokerProtocol.Refusal {
        operation=string(m,"op");
        need(number(m,"version")==VERSION&&operation(operation)
                &&m.keySet().equals(calendarPanel()?(commit()?PANEL_COMMIT:PANEL_BASE):(commit()?COMMIT:BASE)),
                "GENERAL_VISUAL_FIELDS");
        requestId=string(m,"request_id");generation=string(m,"generation");packageName=string(m,"package");
        targetSha256=string(m,"target_sha256");scopeSha256=string(m,"display_scope_sha256");
        ownerTask=string(m,"owner_task_id");ownerSha256=string(m,"owner_sha256");modelRun=string(m,"model_run_id");
        observation=string(m,"observation_id");graphSha256=string(m,"graph_sha256");windowSetSha256=string(m,"window_set_sha256");
        attemptId=string(m,"attempt_id");windowWire=string(m,"window_ownership_wire");deadline=number(m,"deadline_elapsed_ms");
        imageSha256=string(m,"image_sha256");pixelsSha256=string(m,"pixels_sha256");
        windowId=integer(m,"window_id",0,Integer.MAX_VALUE);taskId=integer(m,"task_id",1,Integer.MAX_VALUE);
        width=integer(m,"width",1,8192);height=integer(m,"height",1,8192);rotation=integer(m,"rotation",0,3);
        x=integer(m,"x",0,width-1);y=integer(m,"y",0,height-1);
        need((long)width*height<=16777216L&&BrokerProtocol.uuid(requestId)&&BrokerProtocol.uuid(generation)
                &&BrokerProtocol.uuid(attemptId)&&BrokerProtocol.packageName(packageName)
                &&!packageName.startsWith("org.trillionnium.hepta")&&hex32(ownerTask)&&hex32(modelRun)&&hex32(observation)
                &&ProfileIdentity.hash(targetSha256)&&ProfileIdentity.hash(scopeSha256)&&ProfileIdentity.hash(ownerSha256)
                &&ProfileIdentity.hash(graphSha256)&&ProfileIdentity.hash(windowSetSha256)
                &&ProfileIdentity.hash(imageSha256)&&ProfileIdentity.hash(pixelsSha256)&&deadline>0
                &&windowWire.length()<=GeneralAppBackRequest.MAX_WINDOW_WIRE_CHARS&&windowWire.matches("[A-Za-z0-9_-]+"),
                "GENERAL_VISUAL_IDENTITY");
        if(calendarPanel()){
            calendarGrant=string(m,"calendar_grant_id");calendarDate=string(m,"calendar_date");
            calendarReadingSha256=string(m,"calendar_reading_sha256");calendarLayoutSha256=string(m,"calendar_panel_layout_sha256");
            calendarPixelsSha256=string(m,"calendar_panel_pixels_sha256");calendarTop=integer(m,"calendar_panel_top",1,height-1);
            need("ctrip.android.view".equals(packageName)&&hex32(calendarGrant)&&calendarDate.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")
                    &&ProfileIdentity.hash(calendarReadingSha256)&&ProfileIdentity.hash(calendarLayoutSha256)
                    &&ProfileIdentity.hash(calendarPixelsSha256)&&4L*calendarTop<=height&&y>=calendarTop,
                    "GENERAL_CALENDAR_PANEL_SCOPE");
            try{java.time.LocalDate.parse(calendarDate);}catch(RuntimeException invalid){throw new BrokerProtocol.Refusal("GENERAL_CALENDAR_PANEL_DATE");}
            freshCalendarPixelsSha256=commit()?string(m,"fresh_calendar_panel_pixels_sha256"):null;
            if(commit())need(ProfileIdentity.hash(freshCalendarPixelsSha256),"GENERAL_CALENDAR_PANEL_FRESH_DIGEST");
            // The distinct operation fixes the entire shape. No caller mask,
            // extra key or larger generic request limit is accepted.
            calendarRoundedShapeSha256=roundedCalendarPanel()?GeneralAppCalendarRoundedScope.SHAPE_SHA256:null;
            if(roundedCalendarPanel())need(GeneralAppCalendarRoundedScope.geometry(width,height,calendarTop)&&y>=508&&y<2896,
                    "GENERAL_CALENDAR_ROUNDED_CLOSED_SHAPE");
        }else{
            calendarGrant=null;calendarDate=null;calendarReadingSha256=null;calendarLayoutSha256=null;
            calendarPixelsSha256=null;freshCalendarPixelsSha256=null;calendarTop=-1;calendarRoundedShapeSha256=null;
        }
        if(commit()) {
            preparationId=string(m,"preparation_id");freshObservation=string(m,"fresh_observation_id");
            freshImageSha256=string(m,"fresh_image_sha256");freshPixelsSha256=string(m,"fresh_pixels_sha256");
            freshStarted=number(m,"fresh_capture_started_elapsed_ms");freshFinished=number(m,"fresh_capture_finished_elapsed_ms");
            need(BrokerProtocol.uuid(preparationId)&&hex32(freshObservation)&&!observation.equals(freshObservation)
                    &&ProfileIdentity.hash(freshImageSha256)&&ProfileIdentity.hash(freshPixelsSha256)
                    &&freshStarted>=0&&freshFinished>=freshStarted&&freshFinished<deadline,
                    "GENERAL_VISUAL_FRESH_CAPTURE_FIELDS");
        } else {
            preparationId=null;freshObservation=null;freshImageSha256=null;freshPixelsSha256=null;
            freshStarted=-1;freshFinished=-1;
        }
    }
    static GeneralAppVisualRequest fromFields(Map<String,Object> m)throws BrokerProtocol.Refusal{return new GeneralAppVisualRequest(m);}
    public boolean commit(){return CLICK.equals(operation)||PANEL_CLICK.equals(operation)||ROUNDED_CLICK.equals(operation);}
    public boolean roundedCalendarPanel(){return roundedOperation(operation);}
    public boolean calendarPanel(){return PANEL_PREPARE.equals(operation)||PANEL_CLICK.equals(operation)||roundedCalendarPanel();}
    boolean equalFreshPixels(){return calendarPanel()?calendarPixelsSha256.equals(freshCalendarPixelsSha256):pixelsSha256.equals(freshPixelsSha256);}
    void authenticate(BrokerProtocol.Config config)throws BrokerProtocol.Refusal {
        need(config!=null&&config.generalAppLease&&config.profileTarget!=null&&config.publicOwnGroupScope!=null
                &&config.profileTarget.profile.userId==10&&GeneralAppBudget.allowedTtl(config.ttlMs)
                &&config.expiresElapsedMs-config.publicOwnGroupScope.createdElapsedMs==config.ttlMs
                &&generation.equals(config.generation)&&packageName.equals(config.profileTarget.packageName)
                &&targetSha256.equals(config.profileTarget.sha256)&&scopeSha256.equals(config.publicOwnGroupScope.sha256)
                &&ownerTask.equals(config.publicOwnGroupScope.taskId)&&ownerSha256.equals(config.publicOwnGroupScope.ownerSha256),
                "GENERAL_VISUAL_LEASE_MISMATCH");
        if(calendarPanel())need(config.profileTarget.versionCode==1779&&config.profileTarget.apkHashes.size()==1
                &&"666ce1e8234682c89247d5109c5cfa36451c6e67238ee38a545c2d84c88360fa".equals(config.profileTarget.apkHashes.get("base")),
                "GENERAL_CALENDAR_PANEL_INSTALLED_SCOPE");
        observed(config.profileTarget,config.generation,-1,-1);
    }
    WindowOwnership observed(ProfileInstallation target,String generation,int display,long now)throws BrokerProtocol.Refusal {
        try {
            WindowOwnership w=WindowOwnership.fromWire(windowWire,target);
            need(w.displayId>1&&w.windowId==windowId&&w.taskId==taskId&&w.generation.equals(generation)
                    &&(display<0||display==w.displayId),"GENERAL_VISUAL_WINDOW_MISMATCH");
            if(now>=0)w.requireMatches(target,generation,display,windowId,taskId,now);
            return w;
        } catch(IllegalArgumentException invalid){throw new BrokerProtocol.Refusal("GENERAL_VISUAL_WINDOW_INVALID_OR_STALE");}
    }
    void requireCurrent(ProfileInstallation target,String generation,int display,WindowOwnership actual,long now)throws BrokerProtocol.Refusal {
        WindowOwnership old=observed(target,generation,display,now);
        need(actual!=null,"GENERAL_VISUAL_CURRENT_WINDOW_MISSING");
        try{actual.requireMatches(target,generation,display,windowId,taskId,now);}
        catch(RuntimeException invalid){throw new BrokerProtocol.Refusal("GENERAL_VISUAL_CURRENT_WINDOW_INVALID");}
        need(actual.parentTaskId==old.parentTaskId&&actual.fullUid==old.fullUid&&actual.userSerial==old.userSerial
                &&actual.taskTokenId.equals(old.taskTokenId),"GENERAL_VISUAL_REAL_TASK_CHANGED");
    }
    boolean sameProposal(GeneralAppVisualRequest p) {
        return p!=null&&generation.equals(p.generation)&&packageName.equals(p.packageName)
                &&targetSha256.equals(p.targetSha256)&&scopeSha256.equals(p.scopeSha256)&&ownerTask.equals(p.ownerTask)
                &&ownerSha256.equals(p.ownerSha256)&&modelRun.equals(p.modelRun)&&observation.equals(p.observation)
                &&graphSha256.equals(p.graphSha256)&&windowSetSha256.equals(p.windowSetSha256)
                &&attemptId.equals(p.attemptId)&&windowWire.equals(p.windowWire)&&imageSha256.equals(p.imageSha256)
                &&pixelsSha256.equals(p.pixelsSha256)&&windowId==p.windowId&&taskId==p.taskId
                &&width==p.width&&height==p.height&&rotation==p.rotation&&x==p.x&&y==p.y&&deadline==p.deadline
                &&calendarPanel()==p.calendarPanel()&&roundedCalendarPanel()==p.roundedCalendarPanel()
                &&(!roundedCalendarPanel()||calendarRoundedShapeSha256.equals(p.calendarRoundedShapeSha256))
                &&(!calendarPanel()||(calendarGrant.equals(p.calendarGrant)
                    &&calendarDate.equals(p.calendarDate)&&calendarReadingSha256.equals(p.calendarReadingSha256)
                    &&calendarLayoutSha256.equals(p.calendarLayoutSha256)&&calendarTop==p.calendarTop
                    &&calendarPixelsSha256.equals(p.calendarPixelsSha256)));
    }
    public Map<String,Object> evidence() {
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema",SCHEMA);m.put("input_protocol_version",VERSION);
        m.put("operation",operation);m.put("request_id",requestId);m.put("generation",generation);m.put("attempt_id",attemptId);
        m.put("owner_task_id",ownerTask);m.put("owner_sha256",ownerSha256);m.put("model_run_id",modelRun);m.put("observation_id",observation);
        m.put("graph_sha256",graphSha256);m.put("window_set_sha256",windowSetSha256);m.put("target_sha256",targetSha256);
        m.put("display_scope_sha256",scopeSha256);m.put("window_id",windowId);m.put("task_id_android",taskId);
        m.put("image_sha256",imageSha256);m.put("pixels_sha256",pixelsSha256);m.put("width",width);m.put("height",height);
        m.put("rotation",rotation);m.put("x",x);m.put("y",y);m.put("preparation_id",preparationId);
        m.put("fresh_observation_id",freshObservation);m.put("fresh_image_sha256",freshImageSha256);
        m.put("fresh_pixels_sha256",freshPixelsSha256);m.put("fresh_capture_started_elapsed_ms",freshStarted);
        m.put("fresh_capture_finished_elapsed_ms",freshFinished);m.put("serialized_fields_grant_authority",false);
        if(calendarPanel()){
            m.put("schema",roundedCalendarPanel()?ROUNDED_SCHEMA:PANEL_SCHEMA);
            m.put("pixel_freshness_scope",roundedCalendarPanel()?GeneralAppCalendarRoundedScope.REVISION:PANEL_SCOPE);
            if(roundedCalendarPanel())m.put("calendar_rounded_shape_sha256",calendarRoundedShapeSha256);
            m.put("calendar_grant_id",calendarGrant);m.put("calendar_date",calendarDate);
            m.put("calendar_reading_sha256",calendarReadingSha256);m.put("calendar_panel_layout_sha256",calendarLayoutSha256);
            m.put("calendar_panel_top",calendarTop);m.put("calendar_panel_pixels_sha256",calendarPixelsSha256);
            m.put("fresh_calendar_panel_pixels_sha256",freshCalendarPixelsSha256);
        }
        return Collections.unmodifiableMap(m);
    }
    interface Current {void requireCurrent()throws Exception;}
    interface Touch {Object down()throws Exception;Object up()throws Exception;}
    /** Exactly one pair. A partial DOWN, false return, Stop or lost reply cannot
     * trigger another DOWN, UP, cancel gesture or another invocation. */
    static final class Attempt {
        final GeneralAppVisualRequest request;private final AtomicBoolean entered=new AtomicBoolean();
        volatile boolean downAttempted,downReturned,upAttempted,upReturned;
        volatile Boolean downAccepted,upAccepted;volatile String phase="claimed";
        Attempt(GeneralAppVisualRequest request)throws BrokerProtocol.Refusal {need(request!=null&&request.commit(),"GENERAL_VISUAL_COMMIT_REQUIRED");this.request=request;}
        boolean perform(Current current,Touch touch)throws Exception {
            need(current!=null&&touch!=null&&entered.compareAndSet(false,true),"GENERAL_VISUAL_ATTEMPT_ALREADY_ENTERED");
            current.requireCurrent();phase="down";downAttempted=true;Object d=touch.down();downReturned=true;
            downAccepted=d instanceof Boolean?(Boolean)d:null;need(Boolean.TRUE.equals(downAccepted),"GENERAL_VISUAL_DOWN_NOT_CONFIRMED");
            current.requireCurrent();phase="up";upAttempted=true;Object u=touch.up();upReturned=true;
            upAccepted=u instanceof Boolean?(Boolean)u:null;need(Boolean.TRUE.equals(upAccepted),"GENERAL_VISUAL_UP_NOT_CONFIRMED");
            phase="returned";return true;
        }
        Map<String,Object> evidence() {
            Map<String,Object> m=new LinkedHashMap<String,Object>(request.evidence());m.put("attempt_consumed",true);m.put("phase",phase);
            m.put("down_attempted",downAttempted);m.put("down_returned",downReturned);m.put("down_accepted",downAccepted);
            m.put("up_attempted",upAttempted);m.put("up_returned",upReturned);m.put("up_accepted",upAccepted);
            m.put("replay_allowed",false);m.put("cancel_attempted",false);m.put("second_down_attempted",false);
            return Collections.unmodifiableMap(m);
        }
    }
    static void need(boolean b,String code)throws BrokerProtocol.Refusal{if(!b)throw new BrokerProtocol.Refusal(code);}
    private static boolean hex32(String s){return s!=null&&s.matches("[0-9a-f]{32}");}
    private static String string(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{Object x=m==null?null:m.get(key);need(x instanceof String,"GENERAL_VISUAL_FIELD_TYPE");return(String)x;}
    private static long number(Map<String,Object> m,String key)throws BrokerProtocol.Refusal{Object x=m==null?null:m.get(key);need(x instanceof Long,"GENERAL_VISUAL_FIELD_TYPE");return((Long)x).longValue();}
    private static int integer(Map<String,Object> m,String k,int lo,int hi)throws BrokerProtocol.Refusal{long n=number(m,k);need(n>=lo&&n<=hi,"GENERAL_VISUAL_FIELD_RANGE");return(int)n;}
}
