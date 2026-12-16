package org.trillionnium.hepta.background;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.json.*;

/**
 * HOST-only replay of the exact failed 186 callback. Decoded token IDs are local
 * identity objects, never Binder authority. The ordered copy exercises the pure
 * checker contract; only the boot adapter supplies that fact on a phone.
 */
public final class TopmostOwnedCalendarActualReplay {
    static final String TASK="fa4f0fe8726e4a73b35b30976dd2f945";
    static final String ACTION_SHA="019b0ade28b631f20ffe4bda8b56d1f436563e7cc63b486890efeab96b89101c";
    static final String RAW_SHA="7ef2fd25e4bdba2ffc9b331262d66bccf7bd1b6ecf94ec362b4dcef6226ed275";
    static final String GZIP_SHA="53d8c163bd368e7c8bbda9adfb4c2c6643233fd49a53221d6027478c3b2fe978";
    static final List<Map<String,Object>> CASES=new ArrayList<Map<String,Object>>();
    static int assertions;
    static JSONObject proof,diagnostic;
    static byte[] raw;
    static long ordinal,received,completed,checked,deadline;
    static Map<String,Integer> flagValues;
    static List<InputChannelIsolation.WindowFacts> windows;
    static List<InputChannelIsolation.DisplayFacts> displays;
    static Map<Integer,Object> tokens=new HashMap<Integer,Object>();
    static InputChannelIsolation.Expected expected;
    static BrokerProtocol.CalendarDate date;
    static boolean candidate;

    interface Checked { void run() throws Exception; }
    static void need(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Checked body)throws Exception{
        int before=assertions;body.run();
        Map<String,Object> row=new LinkedHashMap<String,Object>();
        row.put("case",name);row.put("passed",true);row.put("assertions",assertions-before);CASES.add(row);
    }
    static void refuse(String name,Checked body,String code)throws Exception{
        test(name,()->{
            try{body.run();throw new AssertionError(name+" unexpectedly accepted");}
            catch(InputChannelIsolation.Refusal error){need(code.equals(error.code),name+" got "+error.code);}
        });
    }
    static String sha(byte[] bytes)throws Exception{
        StringBuilder out=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))out.append(String.format(Locale.ROOT,"%02x",b&255));
        return out.toString();
    }
    static byte[] expand(byte[] gzip)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(GZIPInputStream in=new GZIPInputStream(new ByteArrayInputStream(gzip))){
            byte[] block=new byte[4096];int n;
            while((n=in.read(block))!=-1){need(out.size()+n<=1048576,"bounded raw decode");out.write(block,0,n);}
        }
        return out.toByteArray();
    }
    static Object token(int id){
        if(id==0)return null;
        Object value=tokens.get(id);if(value==null){value=new Object();tokens.put(id,value);}return value;
    }
    static int[] ints(DataInputStream in,int n)throws Exception{
        int[] values=new int[n];for(int i=0;i<n;i++)values[i]=in.readInt();return values;
    }
    static float[] floats(DataInputStream in,int n)throws Exception{
        float[] values=new float[n];for(int i=0;i<n;i++)values[i]=Float.intBitsToFloat(in.readInt());return values;
    }
    static InputChannelIsolation.Census census(List<InputChannelIsolation.WindowFacts> rows,boolean ordered)throws Exception{
        InputChannelIsolation.Flags flags=new InputChannelIsolation.Flags(flagValues);
        if(!ordered)return new InputChannelIsolation.Census(ordinal,received,completed,rows,displays,flags);
        Method factory=InputChannelIsolation.Census.class.getDeclaredMethod("fromFrameworkCallback",
                long.class,long.class,long.class,List.class,List.class,InputChannelIsolation.Flags.class);
        factory.setAccessible(true);
        try{return (InputChannelIsolation.Census)factory.invoke(null,ordinal,received,completed,rows,displays,flags);}
        catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw(Exception)t;throw(Error)t;}
    }
    static InputChannelIsolation.Match calendar(InputChannelIsolation.Census c,
            InputChannelIsolation.Expected e,BrokerProtocol.CalendarDate d,long now,long end)throws Exception{
        Method method=InputChannelIsolation.class.getDeclaredMethod("inspectCalendar",InputChannelIsolation.Census.class,
                InputChannelIsolation.Expected.class,BrokerProtocol.CalendarDate.class,long.class,long.class);
        method.setAccessible(true);
        try{return (InputChannelIsolation.Match)method.invoke(null,c,e,d,now,end);}
        catch(InvocationTargetException x){Throwable t=x.getCause();if(t instanceof Exception)throw(Exception)t;throw(Error)t;}
    }
    static InputChannelIsolation.Match calendar(List<InputChannelIsolation.WindowFacts> rows)throws Exception{
        return calendar(census(rows,true),expected,date,checked,deadline);
    }
    static BrokerProtocol.CalendarDate date(int[] rect,int width,int height,int rotation)throws Exception{
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        for(String key:new String[]{"owner_task_id","goal_sha256","date","observation_id",
                "screen_sha256","permit_sha256","attempt_record_sha256"})value.put(key,proof.getString(key));
        value.put("display_width",(long)width);value.put("display_height",(long)height);value.put("display_rotation",(long)rotation);
        String[] names={"left","top","right","bottom"};for(int i=0;i<4;i++)value.put(names[i],(long)rect[i]);
        Constructor<BrokerProtocol.CalendarDate> ctor=BrokerProtocol.CalendarDate.class.getDeclaredConstructor(Map.class);
        ctor.setAccessible(true);
        try{return ctor.newInstance(value);}
        catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw(Exception)t;throw(Error)t;}
    }
    static InputChannelIsolation.Expected expected(Object token,int display,int uid)throws Exception{
        JSONObject e=diagnostic.getJSONObject("expected");
        return new InputChannelIsolation.Expected(display,uid,e.getInt("profile_user_id"),
                e.getInt("accessibility_namespace_user_id"),e.getInt("accessibility_window_id"),
                e.getInt("task_id"),e.getString("package"),e.getInt("width"),e.getInt("height"),e.getInt("rotation"),token);
    }
    static InputChannelIsolation.WindowFacts change(InputChannelIsolation.WindowFacts original,
            Object input,Object window,int display,int uid,int pid,String pkg,int config,int type,
            int[] frame,int[][] region,float[] transform,float alpha)throws Exception{
        return new InputChannelIsolation.WindowFacts(input,window,display,uid,pid,pkg,config,type,
                original.layoutFlags,frame,region,transform,alpha);
    }
    static List<InputChannelIsolation.WindowFacts> row(int index,Object input,Object window,
            int display,int uid,int pid,String pkg,int config,int type,int[] frame,
            int[][] region,float[] transform,float alpha)throws Exception{
        List<InputChannelIsolation.WindowFacts> copy=new ArrayList<InputChannelIsolation.WindowFacts>(windows);
        copy.set(index,change(windows.get(index),input,window,display,uid,pid,pkg,config,type,frame,region,transform,alpha));
        return copy;
    }
    static List<InputChannelIsolation.WindowFacts> flags(int index,int config)throws Exception{
        InputChannelIsolation.WindowFacts w=windows.get(index);
        return row(index,w.inputToken,w.windowToken,w.displayId,w.uid,w.pid,w.packageName,config,w.layoutType,
                w.frame(),w.region(),w.transform(),w.alpha);
    }
    static List<InputChannelIsolation.WindowFacts> type(int index,int value)throws Exception{
        InputChannelIsolation.WindowFacts w=windows.get(index);
        return row(index,w.inputToken,w.windowToken,w.displayId,w.uid,w.pid,w.packageName,w.inputConfig,value,
                w.frame(),w.region(),w.transform(),w.alpha);
    }
    static List<InputChannelIsolation.WindowFacts> geometry(int index,int[] frame,int[][] region,
            float[] matrix,float alpha)throws Exception{
        InputChannelIsolation.WindowFacts w=windows.get(index);
        return row(index,w.inputToken,w.windowToken,w.displayId,w.uid,w.pid,w.packageName,w.inputConfig,w.layoutType,
                frame,region,matrix,alpha);
    }
    static void load(Path task)throws Exception{
        byte[] actionBytes=Files.readAllBytes(task.resolve("step-04-action.json"));
        need(ACTION_SHA.equals(sha(actionBytes)),"exact real failed action bytes");
        JSONObject action=new JSONObject(new String(actionBytes,StandardCharsets.UTF_8));
        proof=action.getJSONObject("background_session").getJSONObject("last_broker_response").getJSONObject("calendar_date_input");
        diagnostic=proof.getJSONObject("refused_input_census");
        byte[] gzip=Base64.getDecoder().decode(diagnostic.getString("canonical_census_gzip_base64"));
        need(gzip.length==919&&GZIP_SHA.equals(sha(gzip))&&GZIP_SHA.equals(diagnostic.getString("gzip_sha256")),"original gzip");
        raw=expand(gzip);
        need(raw.length==3644&&RAW_SHA.equals(sha(raw))&&RAW_SHA.equals(diagnostic.getString("census_sha256")),"original raw");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
        need("hepta.raw-window-infos-census.v1".equals(in.readUTF()),"original v1 format");
        ordinal=in.readLong();received=in.readLong();completed=in.readLong();
        flagValues=new LinkedHashMap<String,Integer>();int flags=in.readInt();
        need(flags>0&&flags<=64,"flag table bounded");
        for(int i=0;i<flags;i++)need(flagValues.put(in.readUTF(),in.readInt())==null,"unique actual flag names");
        int count=in.readInt();need(count==3,"all original displays");
        displays=new ArrayList<InputChannelIsolation.DisplayFacts>();
        for(int i=0;i<count;i++)displays.add(new InputChannelIsolation.DisplayFacts(in.readInt(),in.readInt(),in.readInt(),floats(in,9)));
        count=in.readInt();need(count==26,"all original windows");
        windows=new ArrayList<InputChannelIsolation.WindowFacts>();
        for(int i=0;i<count;i++){
            Object input=token(in.readInt()),window=token(in.readInt());
            int display=in.readInt(),uid=in.readInt(),pid=in.readInt();String pkg=in.readUTF();
            int config=in.readInt(),type=in.readInt(),layout=in.readInt();int[] frame=ints(in,4);
            int n=in.readInt();need(n>=0&&n<=8192,"region bound");int[][] region=new int[n][];
            for(int k=0;k<n;k++)region[k]=ints(in,4);
            float[] matrix=floats(in,9);float alpha=Float.intBitsToFloat(in.readInt());
            windows.add(new InputChannelIsolation.WindowFacts(input,window,display,uid,pid,pkg,config,type,layout,frame,region,matrix,alpha));
        }
        need(in.read()==-1,"no omitted or unparsed raw bytes");
        checked=diagnostic.getLong("comparison_elapsed_ms");deadline=diagnostic.getLong("original_dispatch_deadline_elapsed_ms");
        JSONObject e=diagnostic.getJSONObject("expected");
        expected=expected(tokens.get(e.getInt("window_token_equivalence_id")),e.getInt("display_id"),e.getInt("full_uid"));
        JSONArray rectangle=proof.getJSONArray("rectangle");int[] rect=new int[4];for(int i=0;i<4;i++)rect[i]=rectangle.getInt(i);
        date=date(rect,expected.width,expected.height,expected.rotation);
    }
    static void run(Path task)throws Exception{
        test("exact_186_failure_and_complete_legacy_raw",()->{
            load(task);
            InputChannelIsolation.Census c=census(windows,false);
            need(RAW_SHA.equals(c.sha256),"roundtrip preserves all flags float bits token aliases and row order");
            need(c.windows.size()==26&&c.displays.size()==3&&c.regionRects==17,"all actual facts retained");
            int own=0;for(InputChannelIsolation.WindowFacts w:windows)if(w.displayId==315)own++;
            need(own==6&&windows.size()-own==20,"physical and foreign rows retained");
            need(windows.get(0).windowToken==expected.axWindowToken,"actual target row zero");
            InputChannelIsolation.WindowFacts top=windows.get(0),lower=windows.get(3);
            need(top.uid==1010367&&top.pid==7910&&lower.uid==top.uid&&lower.pid==top.pid,"actual lower same process");
            need(top.layoutType==1&&lower.layoutType==1&&top.inputConfig==0&&lower.inputConfig==0,"actual ordinary types/configs");
            need(ordinal==1&&received==2270151133L&&checked==2270151216L,"callback ordinal distinct from row index");
            for(String key:new String[]{"attempt_consumed","down_attempted","up_attempted","cancel_attempted","second_down_attempted","input_pair_accepted"})
                need(!proof.getBoolean(key),"original broker no dispatch "+key);
            JSONObject original=new JSONObject(new String(Files.readAllBytes(task.resolve("result.json")),StandardCharsets.UTF_8));
            JSONObject attempt=new JSONObject(new String(Files.readAllBytes(task.resolve("native-calendar-input-attempt.json")),StandardCharsets.UTF_8));
            need(TASK.equals(original.getString("task_id"))&&"failed".equals(original.getString("status")),"old task stays failed");
            need(attempt.getBoolean("permit_consumed")&&!attempt.getBoolean("replay_allowed")&&!attempt.getBoolean("input_attempted"),"spent controller permit cannot replay");
        });
        refuse("ordinary_legacy_actual_is_still_refused",()->InputChannelIsolation.inspect(census(windows,false),expected,checked,deadline),
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        if(!candidate)return;
        test("calendar_accepts_actual_ordered_target_and_actual_point",()->{
            InputChannelIsolation.Census ordered=census(windows,true);
            InputChannelIsolation.Match match=calendar(ordered,expected,date,checked,deadline);
            double[] point=InputChannelIsolation.calendarPoint(match,date,checked,deadline);
            need(point[0]==1124.0&&point[1]==872.5,"exact actual single calendar midpoint");
            Map<String,Object> evidence=match.evidence();
            need(((Number)evidence.get("lower_same_process_base_application_windows")).intValue()==1,"one actual lower ordinary window");
            need(Boolean.TRUE.equals(evidence.get("lower_windows_excluded_for_calendar_point")),"point checked before result");
            need(Boolean.FALSE.equals(evidence.get("grants_dispatch"))&&Boolean.FALSE.equals(evidence.get("vendor_dispatcher_qualified")),"pure checker does not grant or overclaim");
        });
        refuse("ordinary_ordered_actual_keeps_strict_old_rule",()->InputChannelIsolation.inspect(census(windows,true),expected,checked,deadline),
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("calendar_unknown_order_actual_is_refused",()->calendar(census(windows,false),expected,date,checked,deadline),
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        test("json_boolean_cannot_promote_legacy_constructor",()->{
            JSONObject untrusted=new JSONObject(diagnostic.toString()).put("framework_callback_order_provenance",true);
            need(untrusted.getBoolean("framework_callback_order_provenance"),"authored untrusted claim");
            InputChannelIsolation.Census legacy=census(windows,false);
            try{calendar(legacy,expected,date,checked,deadline);throw new AssertionError("JSON granted order");}
            catch(InputChannelIsolation.Refusal e){need("INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT".equals(e.code),"no JSON authorization path");}
            need(RAW_SHA.equals(legacy.sha256),"legacy encoding remains exact v1");
        });
        test("new_v2_diagnostic_prefix_and_complete_body",()->{
            InputChannelIsolation.Census ordered=census(windows,true);
            Map<String,Object> result=InputChannelIsolation.refusalEvidence(ordered,expected,
                    "HOST_REPLAY_NO_PHONE_INPUT","calendar_target_and_point",checked,deadline);
            need(Boolean.TRUE.equals(result.get("complete")),"complete v2 diagnostic");
            byte[] payload=expand(Base64.getDecoder().decode((String)result.get("canonical_census_gzip_base64")));
            need(sha(payload).equals(ordered.sha256)&&!ordered.sha256.equals(RAW_SHA),"provenance bound in new canonical hash");
            DataInputStream v2=new DataInputStream(new ByteArrayInputStream(payload));
            need("hepta.raw-window-infos-census.v2".equals(v2.readUTF()),"explicit new schema");
            need("android16_boot_WindowInfosListener_callback_reverse_z_topmost_first".equals(v2.readUTF()),"explicit trusted construction source");
            DataInputStream v1=new DataInputStream(new ByteArrayInputStream(raw));v1.readUTF();
            byte[] one=new byte[v1.available()],two=new byte[v2.available()];v1.readFully(one);v2.readFully(two);
            need(Arrays.equals(one,two),"all 26 rows three displays token IDs float bits and clocks byte identical after schema prefix");
            need(Boolean.FALSE.equals(result.get("serialized_tokens_grant_authority"))&&Boolean.FALSE.equals(result.get("grants_dispatch")),"v2 still diagnostic only");
        });
        refuse("extra_owned_moved_before_target",()->{
            List<InputChannelIsolation.WindowFacts> copy=new ArrayList<InputChannelIsolation.WindowFacts>(windows);
            InputChannelIsolation.WindowFacts lower=copy.remove(3);copy.add(0,lower);calendar(copy);
        },"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("inputless_visible_row_before_target",()->{
            List<InputChannelIsolation.WindowFacts> copy=new ArrayList<InputChannelIsolation.WindowFacts>(windows);
            InputChannelIsolation.WindowFacts inputless=copy.remove(1);copy.add(0,inputless);calendar(copy);
        },"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        InputChannelIsolation.WindowFacts lower=windows.get(3),top=windows.get(0);
        refuse("lower_foreign_uid",()->calendar(row(3,lower.inputToken,lower.windowToken,lower.displayId,1010444,lower.pid,lower.packageName,
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_FOREIGN_TOUCH_RECIPIENT");
        refuse("lower_foreign_process",()->calendar(row(3,lower.inputToken,lower.windowToken,lower.displayId,lower.uid,lower.pid+1,lower.packageName,
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("lower_foreign_package",()->calendar(row(3,lower.inputToken,lower.windowToken,lower.displayId,lower.uid,lower.pid,"other.app",
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_FOREIGN_TOUCH_RECIPIENT");
        refuse("lower_dialog_type",()->calendar(type(3,2)),"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("target_nonordinary_type",()->calendar(type(0,2)),"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        for(String name:new String[]{"SPY","CLONE","DUPLICATE_TOUCH_TO_WALLPAPER","WATCH_OUTSIDE_TOUCH","MOTO_SCREEN_HELPER_MONITOR","SLIPPERY","PAUSE_DISPATCHING"}){
            final String flag=name;
            refuse("lower_flag_"+flag,()->calendar(flags(3,flagValues.get(flag))),
                    "SPY".equals(flag)||"CLONE".equals(flag)?"INPUT_OWNED_SPY_OR_CLONE":"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        }
        refuse("duplicate_input_channel",()->calendar(row(3,top.inputToken,lower.windowToken,lower.displayId,lower.uid,lower.pid,lower.packageName,
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_OWNED_CHANNEL_AMBIGUOUS");
        refuse("duplicate_target_window_token",()->calendar(row(3,lower.inputToken,top.windowToken,lower.displayId,lower.uid,lower.pid,lower.packageName,
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_WINDOW_TOKEN_MATCH_NOT_UNIQUE");
        refuse("cross_namespace_token_alias",()->calendar(row(3,top.windowToken,lower.windowToken,lower.displayId,lower.uid,lower.pid,lower.packageName,
                lower.inputConfig,lower.layoutType,lower.frame(),lower.region(),lower.transform(),lower.alpha)),"INPUT_TOKEN_NAMESPACES_COLLIDE");
        int other=-1;for(int i=0;i<windows.size();i++)if(windows.get(i).displayId!=315){other=i;break;}
        final int foreign=other;
        refuse("foreign_display_input_alias",()->{
            InputChannelIsolation.WindowFacts f=windows.get(foreign);
            calendar(row(foreign,top.inputToken,f.windowToken,f.displayId,f.uid,f.pid,f.packageName,f.inputConfig,f.layoutType,
                    f.frame(),f.region(),f.transform(),f.alpha));
        },"INPUT_CHANNEL_CROSS_DISPLAY_ALIAS");
        refuse("foreign_display_window_alias",()->{
            InputChannelIsolation.WindowFacts f=windows.get(foreign);
            calendar(row(foreign,f.inputToken,lower.windowToken,f.displayId,f.uid,f.pid,f.packageName,f.inputConfig,f.layoutType,
                    f.frame(),f.region(),f.transform(),f.alpha));
        },"INPUT_WINDOW_CROSS_DISPLAY_ALIAS");
        refuse("foreign_input_aliases_owned_window_namespace",()->{
            InputChannelIsolation.WindowFacts f=windows.get(foreign);
            calendar(row(foreign,lower.windowToken,f.windowToken,f.displayId,f.uid,f.pid,f.packageName,f.inputConfig,f.layoutType,
                    f.frame(),f.region(),f.transform(),f.alpha));
        },"INPUT_CROSS_DISPLAY_TOKEN_NAMESPACE_ALIAS");
        refuse("foreign_window_aliases_owned_input_namespace",()->{
            InputChannelIsolation.WindowFacts f=windows.get(foreign);
            calendar(row(foreign,f.inputToken,top.inputToken,f.displayId,f.uid,f.pid,f.packageName,f.inputConfig,f.layoutType,
                    f.frame(),f.region(),f.transform(),f.alpha));
        },"INPUT_CROSS_DISPLAY_TOKEN_NAMESPACE_ALIAS");
        refuse("changed_ax_target_identity",()->calendar(census(windows,true),expected(new Object(),315,1010367),date,checked,deadline),
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("physical_display_is_never_an_expected_target",()->expected(expected.axWindowToken,0,1010367),"INPUT_EXPECTED_OWNER_INVALID");
        refuse("point_misses_actual_target_region",()->calendar(geometry(0,top.frame(),new int[][]{{0,0,500,500}},top.transform(),1)),
                "CALENDAR_POINT_OUTSIDE_TOUCHABLE_REGION");
        refuse("date_rectangle_outside_target_frame",()->calendar(geometry(0,new int[]{0,0,1000,1000},top.region(),top.transform(),1)),
                "CALENDAR_RECT_OUTSIDE_MATCHED_WINDOW");
        refuse("lower_alpha_zero_does_not_grant_exception",()->calendar(geometry(3,lower.frame(),lower.region(),lower.transform(),0)),
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        refuse("lower_frame_outside_display",()->calendar(geometry(3,new int[]{-1,0,1224,2992},lower.region(),lower.transform(),1)),
                "INPUT_LOWER_WINDOW_OUTSIDE_OWNED_DISPLAY");
        refuse("lower_shear_transform",()->{
            float[] m=lower.transform();m[1]=0.25f;calendar(geometry(3,lower.frame(),lower.region(),m,1));
        },"INPUT_TRANSFORM_NOT_AXIS_ALIGNED");
        refuse("target_perspective_transform",()->{
            float[] m=top.transform();m[6]=0.5f;calendar(geometry(0,top.frame(),top.region(),m,1));
        },"INPUT_TRANSFORM_PERSPECTIVE");
        refuse("target_singular_transform",()->{
            float[] m=top.transform();m[0]=0;calendar(geometry(0,top.frame(),top.region(),m,1));
        },"INPUT_TRANSFORM_INVALID");
        refuse("callback_stale",()->calendar(census(windows,true),expected,date,received+2001,received+4000),"INPUT_CENSUS_STALE");
        refuse("deadline_reached",()->calendar(census(windows,true),expected,date,checked,checked),"INPUT_CENSUS_STALE");
        refuse("clock_before_copy_completion",()->calendar(census(windows,true),expected,date,completed-1,deadline),"INPUT_CENSUS_STALE");
        refuse("changed_image_geometry",()->calendar(census(windows,true),expected,
                date(new int[]{1039,796,1209,949},1224,2991,0),checked,deadline),"CALENDAR_IMAGE_GEOMETRY_CHANGED");
        refuse("second_point_outside_region_cannot_reuse_match",()->{
            InputChannelIsolation.Match match=calendar(geometry(0,top.frame(),new int[][]{{1000,700,1224,1000}},top.transform(),1));
            InputChannelIsolation.calendarPoint(match,date(new int[]{10,10,100,100},1224,2992,0),checked,deadline);
        },"CALENDAR_POINT_OUTSIDE_TOUCHABLE_REGION");
        refuse("matched_point_recheck_after_callback_expiry",()->{
            InputChannelIsolation.Match match=calendar(windows);
            InputChannelIsolation.calendarPoint(match,date,received+2001,received+4000);
        },"CALENDAR_MATCH_STALE");
        test("original_failure_files_and_raw_unchanged_after_all_mutations",()->{
            need(ACTION_SHA.equals(sha(Files.readAllBytes(task.resolve("step-04-action.json")))),"source original untouched");
            need(RAW_SHA.equals(sha(raw))&&RAW_SHA.equals(census(windows,false).sha256),"mutations only isolated copies");
        });
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!("baseline".equals(args[0])||"candidate".equals(args[0])))
            throw new IllegalArgumentException("baseline|candidate exact-task-directory output-json");
        candidate="candidate".equals(args[0]);Path task=Paths.get(args[1]),output=Paths.get(args[2]);
        run(task);
        Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.topmost-owned-calendar-actual-host-replay.v1");report.put("passed",true);
        report.put("mode",args[0]);report.put("current_executed",true);report.put("cases",CASES);report.put("case_count",CASES.size());
        report.put("assertions",assertions);report.put("phone_operations",0);report.put("input_events",0);
        report.put("actual_fixture_task",TASK);report.put("actual_action_sha256",ACTION_SHA);report.put("original_raw_sha256",RAW_SHA);
        report.put("original_window_rows",26);report.put("original_display_rows",3);report.put("original_region_rectangles",17);
        report.put("host_ordered_copy_is_live_authority",false);report.put("phone_business_completion_proven",false);
        report.put("loaded_checker_source",InputChannelIsolation.class.getProtectionDomain().getCodeSource().getLocation().toString());
        Files.createDirectories(output.toAbsolutePath().getParent());
        byte[] result=(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8);
        Files.write(output,result);
        System.out.println(new JSONObject().put("passed",true).put("mode",args[0]).put("cases",CASES.size()).put("assertions",assertions));
    }
}
