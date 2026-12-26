package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import org.json.*;

/** Authored calendar AX and OCR variants derived from the public production contract.
 * No saved phone frame or original OCR is used; no capture or input is executed. */
public final class PublicCalendarDateOnlyV2Test {
    interface Work { void run() throws Exception; }
    static int checks;
    static final JSONArray cases=new JSONArray(),producers=new JSONArray();
    static JSONObject source;static JSONArray nodes,base;
    static int window,width,height;static int pointX,pointY;
    static final LocalDate DATE=LocalDate.of(2027,1,20);
    static void need(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static JSONObject load(String path)throws Exception{return new JSONObject(new String(Files.readAllBytes(Paths.get(path)),StandardCharsets.UTF_8));}
    static JSONArray copy(JSONArray value)throws Exception{return new JSONArray(value.toString());}
    static JSONObject copy(JSONObject value)throws Exception{return new JSONObject(value.toString());}
    static String origin(Class<?> c)throws Exception{return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();}
    static void yes(String name,Work action)throws Exception {int before=checks;action.run();cases.put(new JSONObject().put("name",name).put("negative",false).put("passed",true).put("checks",checks-before));}
    static void no(String name,String reason,Work action)throws Exception {
        int before=checks;String rejected=null;
        try{action.run();}catch(IllegalStateException ex){rejected=ex.getMessage();}
        need(rejected!=null,"must reject "+name);
        if(reason!=null)need(rejected.equals("GENERAL_CALENDAR_READING_"+reason),"exact rejection "+name+" "+rejected);
        cases.put(new JSONObject().put("name",name).put("negative",true).put("passed",true).put("checks",checks-before).put("rejection",rejected));
    }
    static int index(JSONArray a,String text)throws Exception{
        int found=-1;for(int i=0;i<a.length();i++)if(a.getJSONObject(i).getString("text").equals(text)){need(found<0,"unique fixture text");found=i;}
        need(found>=0,"fixture text exists "+text);return found;
    }
    static JSONArray synthetic()throws Exception{
        List<JSONObject> rows=new ArrayList<>();
        for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);if(n.getString("path").matches("0/4/[1-6]"))rows.add(n);}
        rows.sort(Comparator.comparingInt(n->n.getJSONArray("bounds").getInt(1)));
        need(rows.size()==6,"six authored January rows");
        JSONArray boxes=new JSONArray();
        // Fixed HOST fixture placement, not weekday inference by production.
        for(int day=1;day<=31;day++){
            int slot=day+4;JSONArray row=rows.get(slot/7).getJSONArray("bounds");int w=row.getInt(2)-row.getInt(0);
            int center=row.getInt(0)+(2*(slot%7)+1)*w/14,top=row.getInt(1)+45;
            boxes.put(new JSONObject().put("text",Integer.toString(day)).put("score",0.9999)
                .put("bounds_ltrb",new JSONArray(new int[]{center-20,top,center+20,top+48})));
            if(day==20){pointX=center;pointY=top+24;
                // Add price after all dates below; its text never supplies the day.
            }
        }
        JSONObject day=boxes.getJSONObject(19);JSONArray b=day.getJSONArray("bounds_ltrb");
        boxes.put(new JSONObject().put("text","¥430").put("score",0.99)
            .put("bounds_ltrb",new JSONArray(new int[]{pointX-45,b.getInt(3)+7,pointX+45,b.getInt(3)+37})));
        return boxes;
    }
    static GeneralAppCalendarGeometry.Reading read(JSONArray b)throws Exception{return GeneralAppCalendarGeometry.inspectDateOnlyV2(nodes,window,width,height,DATE,b);}
    static JSONObject accepted(String name,JSONArray b,boolean actual)throws Exception{
        GeneralAppCalendarGeometry.Reading r=read(b);JSONObject e=r.evidence();
        need(r.date.equals(DATE)&&r.x==e.getInt("x")&&r.y==e.getInt("y"),"date and point bind");
        need(e.getBoolean("target_row_all_seven_dates_directly_read")&&!e.getBoolean("missing_digits_inferred"),"all seven literal dates");
        need(e.getDouble("date_confidence_floor")==0.99&&e.getDouble("row_confidence_floor")==0.95,"date and row floors unchanged");
        need(!e.getBoolean("calendar_price_verified")&&!e.getBoolean("calendar_price_reported")&&!e.getBoolean("grants_input_authority")&&!e.getBoolean("serialized_record_can_create_live_grant"),"no result/input authority");
        if(!actual)need(r.x==pointX&&r.y==pointY,"point exactly synthetic date glyph center");
        producers.put(new JSONObject().put("name",name).put("source_is_authored_AX",true)
            .put("ocr_is_synthetic",!actual).put("boxes",b).put("reading",e));
        return e;
    }
    static void v2(JSONObject e)throws Exception{
        need(e.getString("schema").equals("hepta.general-calendar-date-only-reading.v2"),"v2 explicit contract");
        need(!e.has("price_confidence_floor")&&!e.getBoolean("auxiliary_detection_required")
            &&!e.getBoolean("calendar_price_required_for_date_selection")&&!e.getBoolean("auxiliary_recognition_confidence_used"),"price is audit data only");
    }
    static JSONObject authoredSource()throws Exception{
        JSONArray a=new JSONArray();
        add(a,"0","","android.widget.FrameLayout","",0,0,1400,2000,false,false,false);
        add(a,"0/0","view_calendar_title","android.view.View","",0,0,1400,100,true,false,false);
        add(a,"0/1","flight_calendar_close_btn","android.widget.ImageView","",0,100,120,180,true,false,false);
        add(a,"0/2","flight_calendar_title","android.widget.TextView","选择出发日期",120,100,1400,180,false,false,false);
        add(a,"0/3","switch_direct_flight","android.widget.Switch","仅看直飞 关闭",1000,190,1300,240,true,false,true);
        add(a,"0/4","calendar_list","android.widget.ListView","",0,260,1400,1900,false,true,false);
        add(a,"0/4/0","calendar_month_title_layout","android.widget.FrameLayout","",20,260,1380,340,true,false,false);
        add(a,"0/4/0/0","calendar_month_title_left_tv","android.widget.TextView","2027年1月",40,280,800,320,false,false,false);
        for(int i=1;i<=6;i++)add(a,"0/4/"+i,"","android.view.View","",20,340+(i-1)*180,1380,340+i*180,false,false,false);
        add(a,"0/4/7","calendar_month_title_layout","android.widget.FrameLayout","",20,1440,1380,1520,true,false,false);
        add(a,"0/4/7/0","calendar_month_title_left_tv","android.widget.TextView","2027年2月",40,1460,800,1500,false,false,false);
        add(a,"0/5","calendar_month_title_layout","android.widget.FrameLayout","",0,260,1400,340,true,false,false);
        add(a,"0/5/0","calendar_month_title_left_tv","android.widget.TextView","2027年1月",40,280,800,320,false,false,false);
        add(a,"0/6","price_change_disclaimer","android.widget.TextView",
            "所选日期为出发地日期，显示单成人价，变价频繁以实际支付价为准",0,1900,1400,2000,false,false,false);
        Map<String,String> ids=new HashMap<>();Map<String,Integer> counts=new HashMap<>();
        for(int i=0;i<a.length();i++)ids.put(a.getJSONObject(i).getString("path"),a.getJSONObject(i).getString("id"));
        for(int i=0;i<a.length();i++){
            JSONObject n=a.getJSONObject(i);String path=n.getString("path");
            if(!path.equals("0")){String parent=ids.get(path.substring(0,path.lastIndexOf('/')));n.put("parent",parent);counts.put(parent,counts.getOrDefault(parent,0)+1);}
        }
        for(int i=0;i<a.length();i++){JSONObject n=a.getJSONObject(i);n.put("children",counts.getOrDefault(n.getString("id"),0));}
        return new JSONObject().put("window_id",7).put("nodes",a).put("authored_fixture",true);
    }
    static void add(JSONArray a,String path,String resource,String clazz,String text,
            int l,int t,int r,int b,boolean clickable,boolean scrollable,boolean checkable)throws Exception{
        a.put(new JSONObject().put("id","n"+a.length()).put("path",path).put("parent","")
            .put("resource",resource.isEmpty()?"":"ctrip.android.view:id/"+resource).put("class",clazz)
            .put("text",text).put("description","").put("hint","").put("visible",true).put("enabled",true)
            .put("clickable",clickable).put("editable",false).put("password",false).put("scrollable",scrollable)
            .put("selected",false).put("checkable",checkable).put("checked",false).put("window",7).put("children",0)
            .put("bounds",new JSONArray(new int[]{l,t,r,b})).put("actions",clickable?new JSONArray(new int[]{16}):new JSONArray()));
    }
    public static void main(String[] args)throws Exception{
        need(args.length==2,"completeJar output");
        need(origin(GeneralAppCalendarGeometry.class).equals(args[0]),"actual geometry origin");
        for(Class<?> c:new Class<?>[]{CtripFlightFields.class,GeneralAppCalendarDateTool.class,
                GeneralAppCalendarReadGrant.class,GeneralAppCalendarPanel.class,GeneralAppVisualSemantics.class})
            need(origin(c).equals(args[0]),"unchanged actual class "+c.getName());
        source=authoredSource();nodes=source.getJSONArray("nodes");window=source.getInt("window_id");
        JSONObject root=nodes.getJSONObject(0);need(root.getString("path").equals("0"),"authored AX root");
        width=root.getJSONArray("bounds").getInt(2);height=root.getJSONArray("bounds").getInt(3);
        base=synthetic();
            yes("high annotation preserves original date point",()->v2(accepted("high",copy(base),false)));
            for(final double score:new double[]{0.90,0.8999,0.25,0.0,1.0}){
                yes("annotation score "+score+" does not select date",()->{
                    JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",score);JSONObject e=accepted("price-score-"+score,b,false);v2(e);
                    need(e.getJSONObject("original_auxiliary_reading").getDouble("score")==score,"original annotation score retained");
                });
            }
            yes("absent annotation permits independently proved date",()->{
                JSONArray b=copy(base);b.remove(index(b,"¥430"));JSONObject e=accepted("absent-price",b,false);v2(e);
                need(e.isNull("auxiliary_geometry")&&e.isNull("original_auxiliary_reading"),"explicit absence no invented price");
            });
            yes("currency annotation at exact non-overlap boundary",()->{
                JSONArray b=copy(base);JSONObject p=b.getJSONObject(index(b,"¥430"));JSONArray pb=p.getJSONArray("bounds_ltrb");
                int bottom=b.getJSONObject(index(b,"20")).getJSONArray("bounds_ltrb").getInt(3);
                p.put("bounds_ltrb",new JSONArray(new int[]{pb.getInt(0),bottom,pb.getInt(2),bottom+30}));
                v2(accepted("touching-boundary",b,false));
            });
            yes("fullwidth currency remains bounded annotation",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("text","￥123.45");v2(accepted("fullwidth-currency",b,false));});
            no("low target-date confidence still refuses","TARGET_DATE_CONFIDENCE",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"20")).put("score",0.9899);read(b);});
            no("low other target-week digit still refuses","TARGET_ROW_NUMERAL_CONFIDENCE_AND_SCALE",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"19")).put("score",0.9499);read(b);});
            no("missing target literal cannot be inferred","REQUESTED_DATE_NOT_READ",()->{JSONArray b=copy(base);b.remove(index(b,"20"));read(b);});
            no("missing neighboring date cannot be inferred","COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS",()->{JSONArray b=copy(base);b.remove(index(b,"19"));read(b);});
            no("duplicate date literal refuses","UNIQUE_LITERAL_DAY_IN_ONE_CELL",()->{JSONArray b=copy(base);b.put(copy(b.getJSONObject(index(b,"20"))));read(b);});
            no("wrong explicit year still refuses","TARGET_MONTH_NOT_CURRENTLY_VISIBLE",()->GeneralAppCalendarGeometry.inspectDateOnlyV2(nodes,window,width,height,LocalDate.of(2028,1,20),base));
            no("foreign window still refuses",null,()->GeneralAppCalendarGeometry.inspectDateOnlyV2(nodes,window+1,width,height,DATE,base));
            no("foreign calendar resource still refuses",null,()->{JSONArray n=copy(nodes);for(int i=0;i<n.length();i++){JSONObject v=n.getJSONObject(i);if(v.getString("resource").endsWith(":id/calendar_list"))v.put("resource","foreign.app:id/calendar_list");}GeneralAppCalendarGeometry.inspectDateOnlyV2(n,window,width,height,DATE,base);});
            no("duplicate target price refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);b.put(copy(b.getJSONObject(index(b,"¥430"))));read(b);});
            no("unrecognized target-cell command refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("text","点击预订");read(b);});
            no("malformed currency refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("text","¥43O");read(b);});
            no("currency suffix refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("text","¥430起");read(b);});
            no("price overlaps date by one pixel refuses","DATE_AUXILIARY_OVERLAP_UNSUPPORTED",()->{JSONArray b=copy(base);JSONObject p=b.getJSONObject(index(b,"¥430"));JSONArray r=p.getJSONArray("bounds_ltrb");int bottom=b.getJSONObject(index(b,"20")).getJSONArray("bounds_ltrb").getInt(3);p.put("bounds_ltrb",new JSONArray(new int[]{r.getInt(0),bottom-1,r.getInt(2),bottom+29}));read(b);});
            no("cross-cell annotation refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);JSONObject p=b.getJSONObject(index(b,"¥430"));JSONArray r=p.getJSONArray("bounds_ltrb");p.put("bounds_ltrb",new JSONArray(new int[]{pointX-100,r.getInt(1),pointX+100,r.getInt(3)}));read(b);});
            no("oversized annotation refuses","ONLY_ONE_SEPARATE_TARGET_AUXILIARY",()->{JSONArray b=copy(base);JSONObject p=b.getJSONObject(index(b,"¥430"));JSONArray r=p.getJSONArray("bounds_ltrb");p.put("bounds_ltrb",new JSONArray(new int[]{r.getInt(0),r.getInt(1),r.getInt(2),r.getInt(3)+40}));read(b);});
            no("negative annotation score refuses","BOUNDED_ORIGINAL_OCR_BOX",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",-0.1);read(b);});
            no("over-one annotation score refuses","BOUNDED_ORIGINAL_OCR_BOX",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",1.01);read(b);});
            no("string annotation score refuses","ORIGINAL_OCR_BOX_KEYS",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score","0.99");read(b);});
            no("extra OCR key refuses","ORIGINAL_OCR_BOX_KEYS",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("trusted",true);read(b);});
            no("out-of-image annotation bounds refuse","BOUNDED_ORIGINAL_OCR_BOX",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("bounds_ltrb",new JSONArray(new int[]{width-2,100,width+1,130}));read(b);});
            no("fractional annotation bounds refuse","INTEGER_OCR_BOUNDS",()->{JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).getJSONArray("bounds_ltrb").put(0,1.5);read(b);});
            no("changed week-row grid refuses","CONSISTENT_NONOVERLAPPING_WEEK_GRID",()->{JSONArray n=copy(nodes);for(int i=0;i<n.length();i++){JSONObject v=n.getJSONObject(i);if(v.getString("path").equals("0/4/4"))v.getJSONArray("bounds").put(2,1208);}GeneralAppCalendarGeometry.inspectDateOnlyV2(n,window,width,height,DATE,base);});
            yes("panel still binds complete reading and original date glyph",()->{
                GeneralAppCalendarGeometry.Reading r=read(copy(base));GeneralAppCalendarPanel p=GeneralAppCalendarPanel.inspect(nodes,window,width,height,DATE,r);
                need(p.readingSha256.equals(r.sha256)&&p.evidence().getInt("target_x")==pointX,"complete panel remains bound");
                JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",0.25);
                GeneralAppCalendarGeometry.Reading changed=read(b);need(!changed.sha256.equals(r.sha256),"optional annotation still hashed");
                GeneralAppCalendarPanel other=GeneralAppCalendarPanel.inspect(nodes,window,width,height,DATE,changed);
                boolean refused=false;try{p.requireSame(other);}catch(IllegalStateException ex){refused=ex.getMessage().contains("ORIGINAL_COMPLETE_PANEL_CHANGED");}
                need(refused,"old panel cannot admit changed reading");
            });
            yes("evidence mutation cannot change original Reading",()->{GeneralAppCalendarGeometry.Reading r=read(copy(base));JSONObject e=r.evidence();e.put("grants_input_authority",true);need(!r.evidence().getBoolean("grants_input_authority"),"immutable data proof");});
        yes("original price v1 high",()->{
            JSONObject e=GeneralAppCalendarGeometry.inspect(nodes,window,width,height,DATE,copy(base)).evidence();
            need(e.getString("schema").equals("hepta.general-calendar-local-date-reading.v1")&&e.getDouble("price_confidence_floor")==0.90,"legacy price schema");
            producers.put(new JSONObject().put("name","legacy-price-high").put("boxes",copy(base)).put("reading",e));
        });
        no("original price v1 low","TARGET_PRICE_CONFIDENCE",()->{
            JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",0.8999);GeneralAppCalendarGeometry.inspect(nodes,window,width,height,DATE,b);
        });
        no("original price v1 absent","TARGET_PRICE_CONFIDENCE",()->{
            JSONArray b=copy(base);b.remove(index(b,"¥430"));GeneralAppCalendarGeometry.inspect(nodes,window,width,height,DATE,b);
        });
        for(final double score:new double[]{0.99,0.25})yes("historical date-only v1 "+score,()->{
            JSONArray b=copy(base);b.getJSONObject(index(b,"¥430")).put("score",score);
            JSONObject e=GeneralAppCalendarGeometry.inspectDateOnly(nodes,window,width,height,DATE,b).evidence();
            need(e.getString("schema").equals("hepta.general-calendar-date-only-reading.v1")&&!e.has("auxiliary_detection_required"),"legacy date-only unchanged");
            producers.put(new JSONObject().put("name","legacy-date-only-"+score).put("boxes",b).put("reading",e));
        });
        no("historical date-only v1 absent","TARGET_AUXILIARY_GEOMETRY_REQUIRED",()->{
            JSONArray b=copy(base);b.remove(index(b,"¥430"));GeneralAppCalendarGeometry.inspectDateOnly(nodes,window,width,height,DATE,b);
        });
        no("bare lower numeric fare is not original date","COMMON_ACTUAL_DATE_TEXT_BAND",()->{
            JSONArray b=copy(base);b.remove(index(b,"20"));b.getJSONObject(index(b,"¥430")).put("text","20");read(b);
        });
        no("weekday cannot replace date","REQUESTED_DATE_NOT_READ",()->{
            JSONArray b=copy(base);b.getJSONObject(index(b,"20")).put("text","星期三");read(b);
        });
        no("different owner month",null,()->GeneralAppCalendarGeometry.inspectDateOnlyV2(nodes,window,width,height,LocalDate.of(2027,2,20),base));
        yes("new ready entry binds same v2 reading",()->{
            JSONArray b=copy(base);b.remove(index(b,"¥430"));
            GeneralAppCalendarGeometry.Reading r=GeneralAppCalendarDateTool.inspectReadyDateOnlyV2(nodes,window,width,height,DATE,b);
            need(r.sha256.equals(read(b).sha256),"ready and final contracts match");
        });
        no("fixed toast blocks new ready entry","FIXED_PRICE_UPDATE_TOAST_PRESENT",()->{
            JSONArray b=copy(base);JSONArray g=b.getJSONObject(index(b,"20")).getJSONArray("bounds_ltrb");
            b.put(new JSONObject().put("text","价格已根据您的筛选条件更新").put("score",0.99)
                .put("bounds_ltrb",new JSONArray(new int[]{pointX-120,g.getInt(1),pointX+120,g.getInt(3)})));
            GeneralAppCalendarDateTool.inspectReadyDateOnlyV2(nodes,window,width,height,DATE,b);
        });
        int negatives=0;for(int i=0;i<cases.length();i++)if(cases.getJSONObject(i).getBoolean("negative"))negatives++;
        JSONObject out=new JSONObject().put("schema","hepta.calendar-date-only-v2.host.v1").put("passed",true)
            .put("mode","authored-candidate").put("case_count",cases.length()).put("checks",checks).put("negative_cases",negatives)
            .put("cases",cases).put("producers",producers).put("source",source).put("geometry_origin",args[0])
            .put("production_jar",args[0]).put("production_overlay",false)
            .put("actual_raw_replayed",false).put("authored_AX",true).put("synthetic_OCR_variants",true)
            .put("phone_operations",0).put("android_capture_ocr_input_executed",false).put("phone_business_pass_claimed",false);
        Files.write(Paths.get(args[1]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",true).put("cases",cases.length()).put("checks",checks).put("negative",negatives).put("mode","authored-candidate"));
    }
}
