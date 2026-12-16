package org.trillionnium.hepta.local;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** Exact two archived phone PNGs plus explicitly authored read-only clock/pixel scenarios.
 * A repeated archived PNG is a host scenario, never a claim of another phone capture.
 * This checks observation admission only; no overlay-absence, date, input or phone claim. */
public final class CalendarInspectionPixelStabilityActual182HostTest {
    static final String TASK="109fe6fda26f4eda99bdc7bf0997e437";
    static final String OLD="a4c785f83b1846308bf541068f3ea593",FRESH="91b73e87f41a4d6b9ba5076ba01dd3ce";
    static final String OWNER="4834c6b430d55ff8462188fdf7eab62180ab23860e6767b5351f6d5131e10a39";
    static final String STATE="c8aba9eef4b1dc4ac9c9489d11ddef77ff8c3e4a98055fccb870e5ac1a6c3cd2";
    static final long START=2251493245L,OLD_CAPTURE=2251494275L,FRESH_CAPTURE=2251499884L;
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final Map<String,Object> pins=new LinkedHashMap<String,Object>();
    static final Map<String,Object> actual=new LinkedHashMap<String,Object>();
    static int[] oldPixels,freshPixels;static int width,height;
    interface Work {void run()throws Exception;}
    static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void test(String name,Work body){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{body.run();row.put("passed",true);}catch(Throwable failure){row.put("passed",false);row.put("error",failure.toString());failure.printStackTrace();}
        row.put("assertions",assertions-before);cases.add(row);}
    static void rejects(String code,Work work)throws Exception{try{work.run();throw new AssertionError("missing refusal "+code);}
        catch(IllegalArgumentException|IllegalStateException refused){check(code.equals(refused.getMessage()),"exact refusal: "+refused);}}
    static String sha(byte[] bytes)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}
    static String id(int n){return String.format(Locale.ROOT,"%032x",n);}
    static String otherSha(){return "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";}
    static byte[] original(Path path,String hash)throws Exception{byte[] b=Files.readAllBytes(path);check(sha(b).equals(hash),"exact original "+path.getFileName());
        Map<String,Object> p=new LinkedHashMap<String,Object>();p.put("bytes",b.length);p.put("sha256",hash);pins.put(path.toAbsolutePath().toString(),p);return b;}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object v){return (Map<String,Object>)v;}
    static long num(Map<String,Object> v,String k){return ((Number)v.get(k)).longValue();}
    static Map<String,Object> json(byte[] raw){return new JSONObject(new String(raw,StandardCharsets.UTF_8)).toMap();}
    static NativeCalendarInspectionPixelStability gate(){return new NativeCalendarInspectionPixelStability(START,START+15000,START+20000);}
    static NativeCalendarInspectionPixelStability small(){return new NativeCalendarInspectionPixelStability(1000,16000,21000);}
    static NativeCalendarInspectionPixelStability.Result sample(NativeCalendarInspectionPixelStability g,int n,long at,int[] p){
        return g.sample(id(n),at+1,at,OWNER,STATE,2,2,p,0,0,0);}
    static int[] retained(NativeCalendarInspectionPixelStability g)throws Exception{Field f=NativeCalendarInspectionPixelStability.class.getDeclaredField("baseline");f.setAccessible(true);return (int[])f.get(g);}
    static boolean zero(int[] p){for(int value:p)if(value!=0)return false;return true;}
    static void waitFor(NativeCalendarInspectionPixelStability.Result v){check(v==NativeCalendarInspectionPixelStability.Result.WAIT,"read remains unpublished");}
    static void ready(NativeCalendarInspectionPixelStability.Result v){check(v==NativeCalendarInspectionPixelStability.Result.READY,"only observation qualification is ready");}
    static void noAuthority(NativeCalendarInspectionPixelStability g){Map<String,Object> e=g.evidence();
        check(Boolean.FALSE.equals(e.get("overlay_absence_proved"))&&Boolean.FALSE.equals(e.get("date_identity_proved"))
                &&Boolean.FALSE.equals(e.get("grants_action_authority"))&&Boolean.FALSE.equals(e.get("original_deadlines_extended"))
                &&Boolean.TRUE.equals(e.get("fresh_calendar_pixel_check_still_required")),"no overlay/date/input or deadline authority");}
    static void actualInputs(Path task,Path exported)throws Exception{
        Map<String,Object> manifest=json(original(exported,"4ccdd85c5a3d104391b8ff4ae9355302577ff57f0e134c06b3c998cec492bc83"));
        byte[] a=original(task.resolve(OLD+".png"),"b08ae111c82c15780d09ba82022ad0d0ee504859bac194f6ea3ab19a4a582ac6");
        byte[] b=original(task.resolve(FRESH+".png"),"6c34a251f61370934c8eea875b78a8d74586f581119577abaa85241e17ac1950");
        Map<String,Object> of=json(original(task.resolve("native-app-frame-"+OLD+".json"),"8931bba7b8e8fc9840c7ce7f2fcf4fb6cd352a2a43684a9c88ef608a3a307cf9"));
        Map<String,Object> ff=json(original(task.resolve("native-calendar-fresh-frame-"+FRESH+".json"),"c4e05b33d25448dc41a66a694bee523ff93eccae80b58fba589457a0057070aa"));
        Map<String,Object> result=json(original(task.resolve("result.json"),"d1bb1797bc2803844f2e6703e0a6f223637b29209b3b01d5891724d57239544d"));
        check(TASK.equals(result.get("task_id"))&&"failed".equals(result.get("status")),"original failed phone result retained");
        check(new JSONObject(result).toString().contains("fresh month-title and complete target-month pixels changed"),"actual strict fresh pixel failure retained");
        Map<String,Object> request=null;for(Object r:(List<?>)map(result.get("observation_diagnostics")).get("records")){
            Map<String,Object> row=map(r);if(OLD.equals(row.get("published_observation_id")))request=row;}
        check(request!=null&&num(request,"started_elapsed_ms")==START&&num(request,"deadline_elapsed_ms")==START+20000,"actual original inspection request has its original 20-second bound");
        check(num(of,"captured_elapsed_ms")==OLD_CAPTURE&&num(ff,"captured_elapsed_ms")==FRESH_CAPTURE,"two actual capture clocks");
        check(Objects.equals(of.get("nodes"),ff.get("nodes"))&&Objects.equals(of.get("window"),ff.get("window"))
                &&STATE.equals(of.get("observation_state_sha256"))&&STATE.equals(ff.get("observation_state_sha256"))
                &&Objects.equals(of.get("app_tree_sha256"),ff.get("app_tree_sha256")),"AX/tree/state/window are unchanged although pixels changed");
        BufferedImage ai=ImageIO.read(new java.io.ByteArrayInputStream(a)),bi=ImageIO.read(new java.io.ByteArrayInputStream(b));
        check(ai!=null&&bi!=null&&ai.getWidth()==bi.getWidth()&&ai.getHeight()==bi.getHeight(),"complete actual PNGs decode");
        width=ai.getWidth();height=ai.getHeight();check(width==1224&&height==2992,"actual full owned frame dimensions");
        oldPixels=ai.getRGB(0,0,width,height,null,0,width);freshPixels=bi.getRGB(0,0,width,height,null,0,width);
        int count=0,minX=width,minY=height,maxX=0,maxY=0,crop=0,target=0;
        for(int y=0;y<height;y++)for(int x=0;x<width;x++)if(oldPixels[y*width+x]!=freshPixels[y*width+x]){
            count++;minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x+1);maxY=Math.max(maxY,y+1);
            if(y>=508&&y<1477)crop++;if(x>=1039&&x<1209&&y>=796&&y<949)target++;}
        check(count==99445&&minX==277&&minY==1421&&maxX==946&&maxY==1570&&crop==37346&&target==0,"exact original overlay change, protected month changes, target cell alone is insufficient");
        actual.put("differing_pixels",count);actual.put("difference_bbox",Arrays.asList(minX,minY,maxX,maxY));actual.put("protected_month_differing_pixels",crop);
        actual.put("target_cell_differing_pixels",target);actual.put("original_request",request.get("request_id"));actual.put("two_actual_phone_captures",2);
        actual.put("additional_frames_and_checked_clocks_are_host_scenarios",true);actual.put("actual_export_loaded",manifest!=null);
    }
    static void actualCases(){
        test("actual_changed_pair_cannot_admit_then_three_explicit_unchanged_fresh_samples_can",()->{
            NativeCalendarInspectionPixelStability g=gate();
            waitFor(g.sample(OLD,OLD_CAPTURE+803,OLD_CAPTURE,OWNER,STATE,width,height,oldPixels,0,0,0));
            waitFor(g.sample(FRESH,FRESH_CAPTURE+729,FRESH_CAPTURE,OWNER,STATE,width,height,freshPixels,0,0,0));
            check(num(g.evidence(),"baseline_resets")==1&&!Boolean.TRUE.equals(g.evidence().get("pixel_stable")),"real changed pixels reset all prior stability");
            waitFor(g.sample(id(100),FRESH_CAPTURE+2100,FRESH_CAPTURE+2000,OWNER,STATE,width,height,freshPixels,0,0,0));
            ready(g.sample(id(101),FRESH_CAPTURE+4100,FRESH_CAPTURE+4000,OWNER,STATE,width,height,freshPixels,0,0,0));
            check(num(g.evidence(),"stable_streak_captures")==3&&num(g.evidence(),"stable_capture_span_ms")==4000,"three distinct host captures and exact four-second span");
            check(retained(g)==null&&num(g.evidence(),"original_request_deadline_elapsed_ms")==START+20000,"no old bitmap or renewed request");noAuthority(g);
            actual.put("changed_pair_replay_evidence",g.evidence());g.close();});
        test("two_early_identical_toast_frames_and_a_third_early_one_do_not_publish",()->{
            NativeCalendarInspectionPixelStability g=gate();for(int i=0;i<3;i++)waitFor(g.sample(id(200+i),OLD_CAPTURE+i*200+1,OLD_CAPTURE+i*200,OWNER,STATE,width,height,oldPixels,0,0,0));
            check(num(g.evidence(),"stable_capture_span_ms")==400,"short graph stability is insufficient");g.close();});
        test("static_overlay_is_only_pixel_stable_never_overlay_absence_or_date_authority",()->{
            NativeCalendarInspectionPixelStability g=gate();for(int i=0;i<2;i++)waitFor(g.sample(id(210+i),OLD_CAPTURE+i*2000+1,OLD_CAPTURE+i*2000,OWNER,STATE,width,height,oldPixels,0,0,0));
            ready(g.sample(id(212),OLD_CAPTURE+4001,OLD_CAPTURE+4000,OWNER,STATE,width,height,oldPixels,0,0,0));noAuthority(g);g.close();});
        int[][] points={{0,0},{100,550},{1100,820},{500,1450},{1223,2991}};
        for(int i=0;i<points.length;i++){final int index=i;test("full_frame_change_resets_without_any_region_mask_"+i,()->{
            NativeCalendarInspectionPixelStability g=gate();int[] changed=freshPixels.clone();int[] p=points[index];changed[p[1]*width+p[0]]^=1;
            waitFor(g.sample(id(300),OLD_CAPTURE+1,OLD_CAPTURE,OWNER,STATE,width,height,freshPixels,0,0,0));
            waitFor(g.sample(id(301),OLD_CAPTURE+2001,OLD_CAPTURE+2000,OWNER,STATE,width,height,freshPixels,0,0,0));
            waitFor(g.sample(id(302),OLD_CAPTURE+4001,OLD_CAPTURE+4000,OWNER,STATE,width,height,changed,0,0,0));
            check(num(g.evidence(),"stable_streak_captures")==1&&num(g.evidence(),"baseline_resets")==1,"any pixel including title/date/price/edge resets");g.close();});}
    }
    static void contracts(){
        test("two_captures_even_four_seconds_apart_are_insufficient",()->{NativeCalendarInspectionPixelStability g=small();waitFor(sample(g,1,1100,new int[4]));waitFor(sample(g,2,5100,new int[4]));g.close();});
        test("three_captures_need_full_4000ms_not_3999",()->{NativeCalendarInspectionPixelStability g=small();waitFor(sample(g,1,1100,new int[4]));waitFor(sample(g,2,3100,new int[4]));waitFor(sample(g,3,5099,new int[4]));ready(sample(g,4,5101,new int[4]));g.close();});
        test("caller_mutation_does_not_mutate_baseline_and_resets_reuse_one_private_array",()->{NativeCalendarInspectionPixelStability g=small();int[] p={1,2,3,4};waitFor(sample(g,1,1100,p));int[] own=retained(g);p[0]=77;
            check(own[0]==1&&own!=p,"input array is privately copied");waitFor(sample(g,2,3100,p));check(retained(g)==own&&own[0]==77,"pixel reset reuses fixed-size private array");
            waitFor(sample(g,3,5100,p));ready(sample(g,4,7100,p));check(retained(g)==null&&zero(own),"ready clears retained pixel bytes");g.close();});
        test("close_zeroes_pixels_and_never_becomes_ready",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[]{1,2,3,4});int[] own=retained(g);g.close();check(zero(own)&&retained(g)==null,"closed pixels erased");rejects("CALENDAR_PIXEL_STABILITY_ALREADY_TERMINAL",()->sample(g,2,2100,new int[4]));});
        test("refusal_zeroes_pixels_without_authority",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[]{1,2,3,4});int[] own=retained(g);
            rejects("CALENDAR_PIXEL_STABILITY_OWNER_OR_GEOMETRY_CHANGED",()->g.sample(id(2),3101,3100,otherSha(),STATE,2,2,new int[4],0,0,0));check(zero(own)&&retained(g)==null,"failed pixels erased");noAuthority(g);});
        test("ready_is_one_use",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);sample(g,2,3100,new int[4]);ready(sample(g,3,5100,new int[4]));rejects("CALENDAR_PIXEL_STABILITY_ALREADY_TERMINAL",()->sample(g,4,6100,new int[4]));});
        for(final boolean state:Arrays.asList(true,false))test((state?"tree_or_state":"content_event")+"_change_restarts_span",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);sample(g,2,3100,new int[4]);
            waitFor(g.sample(id(3),5101,5100,OWNER,state?otherSha():STATE,2,2,new int[4],state?0:1,0,0));check(num(g.evidence(),"stable_streak_captures")==1,"changed sample restarts");g.close();});
        test("boundary_change_refuses",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);rejects("CALENDAR_PIXEL_STABILITY_BOUNDARY_CHANGED",()->g.sample(id(2),2101,2100,OWNER,STATE,2,2,new int[4],1,0,1));});
        test("unknown_event_refuses",()->{NativeCalendarInspectionPixelStability g=small();rejects("CALENDAR_PIXEL_STABILITY_UNKNOWN_EVENTS",()->g.sample(id(1),1101,1100,OWNER,STATE,2,2,new int[4],1,1,0));});
        test("event_counter_regression_refuses",()->{NativeCalendarInspectionPixelStability g=small();g.sample(id(1),1101,1100,OWNER,STATE,2,2,new int[4],2,0,0);rejects("CALENDAR_PIXEL_STABILITY_EVENT_CLOCK_REUSED",()->g.sample(id(2),2101,2100,OWNER,STATE,2,2,new int[4],1,0,0));});
        test("geometry_change_refuses_even_equal_array_length",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);rejects("CALENDAR_PIXEL_STABILITY_OWNER_OR_GEOMETRY_CHANGED",()->g.sample(id(2),2101,2100,OWNER,STATE,1,4,new int[4],0,0,0));});
        test("incomplete_pixels_refuse",()->{NativeCalendarInspectionPixelStability g=small();rejects("CALENDAR_PIXEL_STABILITY_COMPLETE_FRAME_REQUIRED",()->sample(g,1,1100,new int[3]));});
        test("missing_binding_refuses",()->{NativeCalendarInspectionPixelStability g=small();rejects("CALENDAR_PIXEL_STABILITY_COMPLETE_BINDING_REQUIRED",()->g.sample(id(1),1101,1100,OWNER,"",2,2,new int[4],0,0,0));});
        test("reused_capture_id_refuses",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);rejects("CALENDAR_PIXEL_STABILITY_NEW_CAPTURE_ID_REQUIRED",()->sample(g,1,2100,new int[4]));});
        test("same_capture_clock_refuses",()->{NativeCalendarInspectionPixelStability g=small();sample(g,1,1100,new int[4]);rejects("CALENDAR_PIXEL_STABILITY_CAPTURE_CLOCK_REUSED",()->sample(g,2,1100,new int[4]));});
        test("capture_before_previous_completed_check_refuses",()->{NativeCalendarInspectionPixelStability g=small();g.sample(id(1),1200,1100,OWNER,STATE,2,2,new int[4],0,0,0);rejects("CALENDAR_PIXEL_STABILITY_CAPTURE_CLOCK_REUSED",()->g.sample(id(2),1250,1199,OWNER,STATE,2,2,new int[4],0,0,0));});
        test("capture_before_original_request_refuses",()->{NativeCalendarInspectionPixelStability g=small();rejects("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINE_EXPIRED",()->sample(g,1,999,new int[4]));});
        test("settle_boundary_refuses_and_never_renews",()->{NativeCalendarInspectionPixelStability g=small();rejects("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINE_EXPIRED",()->g.sample(id(1),16000,15999,OWNER,STATE,2,2,new int[4],0,0,0));check(num(g.evidence(),"original_settle_deadline_elapsed_ms")==16000,"fixed settle bound");});
        test("request_shorter_than_settle_refuses",()->rejects("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINES_REQUIRED",()->new NativeCalendarInspectionPixelStability(1000,16000,15999)));
        test("request_or_settle_extension_refuses",()->{rejects("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINES_REQUIRED",()->new NativeCalendarInspectionPixelStability(1000,16000,21001));rejects("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINES_REQUIRED",()->new NativeCalendarInspectionPixelStability(1000,16001,21000));});
        test("sample_limit_and_full_history_are_bounded",()->{NativeCalendarInspectionPixelStability g=small();for(int i=0;i<32;i++)waitFor(sample(g,i+1,1100+i*250,new int[]{i,0,0,0}));
            byte[] history=new JSONObject(g.evidence()).toString().getBytes(StandardCharsets.UTF_8);check(history.length<60000,"complete 32-sample history fits private 64KiB sidecar with context allowance");
            check(((List<?>)g.evidence().get("samples")).size()==32,"exact bounded sample history");rejects("CALENDAR_PIXEL_STABILITY_SAMPLE_LIMIT",()->sample(g,33,10000,new int[4]));noAuthority(g);});
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("OUT ACTUAL_TASK_DIRECTORY EXACT_EXPORT_RESULT");
        test("exact_actual181_originals_and_same_AX_changed_pixels",()->actualInputs(Paths.get(args[1]),Paths.get(args[2])));
        if(oldPixels!=null)actualCases();contracts();
        for(Map.Entry<String,Object> p:pins.entrySet())check(sha(Files.readAllBytes(Paths.get(p.getKey()))).equals(map(p.getValue()).get("sha256")),"all archived originals unchanged");
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.calendar-inspection-pixels182.actual-host.v1");report.put("passed",passed);
        report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_results",cases);report.put("actual",actual);report.put("inputs",pins);
        report.put("phone_operations",0);report.put("actual_new_phone_captures",0);report.put("inference_executed",false);report.put("input_executed",false);
        report.put("stability_proves_overlay_absence",false);report.put("business_goal_complete",false);report.put("fixture_clock_and_repeated_frames_are_explicit_host_scenarios",true);
        Files.write(Paths.get(args[0]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",passed).put("cases",cases.size()).put("assertions",assertions));if(!passed)throw new AssertionError("host cases failed");
    }
}
