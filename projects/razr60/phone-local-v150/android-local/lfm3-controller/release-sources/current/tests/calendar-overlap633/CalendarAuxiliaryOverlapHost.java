package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Actual c03 OCR/AX regression. Derived mutations are labelled, never device evidence. */
public final class CalendarAuxiliaryOverlapHost {
    private static final String TASK_SHA256="7e0834488a909d48ea61197e8c4dd1a999fc3df9a753d5fda5e842d68c2818aa";
    private static final String GENERATION_SHA256="c37cea35824b00a73be94831de178e9044da317612d0e6d295b4f9abff9d0a36";
    private static final LocalDate DATE=LocalDate.of(2027,1,20);
    private static int checks;
    private static final JSONArray cases=new JSONArray();
    private static void check(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private interface Work{void run()throws Exception;}
    private interface Mutation{void edit(JSONArray nodes,JSONArray boxes)throws Exception;}
    private static String hash(byte[] raw)throws Exception{
        StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(raw))b.append(String.format("%02x",x&255));return b.toString();
    }
    private static JSONObject load(Path p,int size,String sha)throws Exception{
        byte[] raw=Files.readAllBytes(p);check(raw.length==size&&hash(raw).equals(sha),"exact original "+p.getFileName());
        return new JSONObject(new String(raw,StandardCharsets.UTF_8));
    }
    private static JSONArray copy(JSONArray a){return new JSONArray(a.toString());}
    private static JSONArray boxes(JSONObject raw)throws Exception{
        check(raw.getBoolean("all_rows_retained")&&raw.getBoolean("raw_text_complete"),"complete original OCR");
        JSONArray rows=raw.getJSONArray("rows"),out=new JSONArray();
        check(rows.length()==raw.getInt("engine_rows"),"whole engine row inventory");
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.getJSONObject(i);check(r.getInt("index")==i&&!r.getBoolean("box_null")
                    &&r.getBoolean("raw_text_complete")&&!r.getBoolean("discarded")
                    &&r.getBoolean("score_finite")&&r.getBoolean("score_in_unit_interval")
                    &&r.getBoolean("bounds_inside_original_image")&&r.getBoolean("text_has_no_nul"),"original raw row "+i);
            // Matches the actual producer: empty text rows do not become semantic boxes.
            String text=r.getString("text");if(text.isEmpty())continue;
            out.put(new JSONObject().put("text",text).put("score",r.getDouble("score"))
                    .put("bounds_ltrb",new JSONArray(r.getJSONArray("bounds_ltrb").toString())));
        }
        return out;
    }
    private static void join(JSONObject raw,JSONObject ax)throws Exception{
        for(String k:Arrays.asList("task_id","generation","observation_id","owner_sha256","authorization_sha256",
                "target_sha256","graph_sha256","window_set_sha256"))check(raw.getString(k).equals(ax.getString(k)),"raw/AX "+k);
        check(TASK_SHA256.equals(hash(raw.getString("task_id").getBytes(StandardCharsets.UTF_8)))&&GENERATION_SHA256.equals(hash(raw.getString("generation").getBytes(StandardCharsets.UTF_8))),"actual c03 identity");
        check(raw.getInt("display_id")==688&&ax.getInt("display_id")==688&&raw.getInt("window_id")==ax.getInt("window_id"),"same actual VD/window");
        check(ax.getBoolean("complete")&&ax.getInt("physical_input_count")==0,"complete AX/no physical input");
    }
    private static JSONObject box(JSONArray b,int index)throws Exception{return b.getJSONObject(index);}
    private static void bounds(JSONArray b,int index,int l,int t,int r,int z)throws Exception{
        box(b,index).put("bounds_ltrb",new JSONArray(new int[]{l,t,r,z}));
    }
    private static GeneralAppCalendarGeometry.Reading ready(JSONArray n,int window,JSONArray b)throws Exception{
        // Calls the real unchanged production entry, including the original toast gate.
        return GeneralAppCalendarDateTool.inspectReadyDateOnlyV2(n,window,1224,2992,DATE,b);
    }
    private static void test(String name,String origin,Work work)throws Exception{
        int begin=checks;work.run();cases.put(new JSONObject().put("name",name).put("origin",origin)
                .put("checks",checks-begin).put("passed",true));
    }
    private static void refusal(String expected,Work work)throws Exception{
        try{work.run();throw new AssertionError("accepted refusal case "+expected);}
        catch(IllegalStateException ex){check(ex.getMessage()!=null&&ex.getMessage().contains(expected),"refusal "+expected+" actual "+ex.getMessage());}
    }
    private static void mutated(String name,JSONArray nodes,int window,JSONArray original,String expected,Mutation edit)throws Exception{
        test(name,"authored mutation of exact c03 inputs",()->{
            JSONArray n=copy(nodes),b=copy(original);edit.edit(n,b);refusal(expected,()->ready(n,window,b));
        });
    }
    private static String code(Class<?> type)throws Exception{return Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
    private static void success(GeneralAppCalendarGeometry.Reading r,boolean overlap)throws Exception{
        JSONObject e=r.evidence();check(r.date.equals(DATE)&&r.x==610&&r.y==1210&&r.slot==24,"original date/cell/centre unchanged");
        check(e.getBoolean("date_auxiliary_overlap_accepted")==overlap,"honest overlap flag");
        for(String k:Arrays.asList("calendar_price_verified","calendar_price_reported","missing_digits_inferred",
                "weekday_origin_used","score_is_correctness_proof","grants_input_authority","serialized_record_can_create_live_grant"))
            check(!e.getBoolean(k),"no authority/price claim "+k);
        check(e.has("date_auxiliary_overlap_proof")==overlap,"only new overlap emits its proof");
    }
    public static void main(String[] args)throws Exception{
        check(args.length==5,"mode evidence jar geometrySource output");
        String mode=args[0];check(mode.equals("baseline")||mode.equals("candidate")||mode.equals("integrated"),"closed mode");
        Path evidence=Paths.get(args[1]),jar=Paths.get(args[2]).toRealPath(),geometry=Paths.get(args[3]).toRealPath();
        JSONObject sources=new JSONObject();
        for(Class<?> c:new Class<?>[]{GeneralAppCalendarGeometry.class,GeneralAppCalendarGeometry.Reading.class,
                GeneralAppCalendarGeometry.OccludedTargetRow.class,GeneralAppCalendarGeometry.PriceUpdateToastPresent.class,
                CtripFlightFields.class,GeneralAppCalendarDateTool.class,GeneralAppContract.class}){
            String actual=code(c);sources.put(c.getName(),actual);
            check(actual.equals((c.getName().startsWith(GeneralAppCalendarGeometry.class.getName())?geometry:jar).toString()),"CodeSource "+c.getName());
        }
        for(String name:Arrays.asList("Rect","Box")){
            Class<?> c=Class.forName(GeneralAppCalendarGeometry.class.getName()+"$"+name);
            String actual=code(c);sources.put(c.getName(),actual);check(actual.equals(geometry.toString()),"CodeSource "+c.getName());
        }
        JSONObject raw=load(evidence.resolve("failed-date-read-1-ocr-raw.json"),78060,"b14fd1cd393a11f2c722a123314be1b73989357c90973c09b8548f82af31ec8e");
        JSONObject ax=load(evidence.resolve("after-capture-general-15.json"),23098,"4a7605cadbbcf00fcfa2da788de9cc8812ae0d96ef074a07ad04a8bf79de7eed");
        join(raw,ax);JSONArray n=ax.getJSONArray("nodes"),b=boxes(raw);int window=ax.getInt("window_id");
        check(b.length()==157&&box(b,49).getString("text").equals("20")&&box(b,56).getString("text").equals("¥395"),"actual semantic order");
        check(box(b,49).getJSONArray("bounds_ltrb").toString().equals("[576,1185,644,1236]")
                &&box(b,56).getJSONArray("bounds_ltrb").toString().equals("[572,1235,653,1272]"),"actual 1px overlap");
        if(mode.equals("baseline")){
            test("actual_c03_failure_reproduced","unmodified device OCR1 and paired AX",()->
                refusal("GENERAL_CALENDAR_READING_DATE_AUXILIARY_OVERLAP_UNSUPPORTED",()->ready(n,window,b)));
        }else{
            test("actual_c03_unique_lower_auxiliary","unmodified device OCR1 and paired AX",()->{
                GeneralAppCalendarGeometry.Reading r=ready(n,window,b);success(r,true);JSONObject p=r.evidence().getJSONObject("date_auxiliary_overlap_proof");
                check(p.getInt("common_date_text_band_top")==1185&&p.getInt("common_date_text_band_bottom")==1234,"actual common band");
                check(p.getInt("vertical_overlap_pixels")==1&&p.getInt("original_date_reading_index")==49&&p.getInt("original_auxiliary_reading_index")==56,"exact overlap provenance");
                check(p.getJSONArray("original_seven_date_reading_indices").toString().equals("[46,47,48,49,50,51,52]"),"complete original seven readings");
                check(p.getJSONObject("original_date_reading").similar(box(b,49))&&p.getJSONObject("original_auxiliary_reading").similar(box(b,56)),"original boxes unchanged");
                check(!p.getBoolean("pixel_colors_inspected")&&!p.getBoolean("price_verified")&&!p.getBoolean("grants_input_authority"),"geometry evidence only");
            });
            test("v2_separated_auxiliary_preserved","authored boundary mutation",()->{JSONArray z=copy(b);bounds(z,56,572,1236,653,1272);success(ready(n,window,z),false);});
            test("v2_no_auxiliary_preserved","authored removal mutation",()->{JSONArray z=copy(b);z.remove(56);success(ready(n,window,z),false);});
            test("v2_exact_common_band_boundary","authored boundary mutation",()->{JSONArray z=copy(b);bounds(z,56,572,1234,653,1272);success(ready(n,window,z),true);});
            mutated("auxiliary_enters_common_date_band",n,window,b,"OVERLAP_OUTSIDE_LOWER_BAND",(a,z)->bounds(z,56,572,1233,653,1272));
            mutated("auxiliary_covers_original_centre",n,window,b,"OVERLAP_OUTSIDE_LOWER_BAND",(a,z)->bounds(z,56,572,1210,653,1250));
            mutated("auxiliary_above_original_centre",n,window,b,"OVERLAP_OUTSIDE_LOWER_BAND",(a,z)->bounds(z,56,572,1209,653,1249));
            mutated("auxiliary_does_not_extend_below_date",n,window,b,"OVERLAP_OUTSIDE_LOWER_BAND",(a,z)->bounds(z,56,572,1235,653,1236));
            mutated("auxiliary_crosses_cell",n,window,b,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY",(a,z)->bounds(z,56,572,1235,700,1272));
            mutated("second_auxiliary",n,window,b,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY",(a,z)->z.put(new JSONObject(box(z,56).toString())));
            mutated("other_box_covers_centre",n,window,b,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY",(a,z)->z.put(new JSONObject().put("text","遮挡").put("score",1.0).put("bounds_ltrb",new JSONArray(new int[]{600,1200,620,1220}))));
            mutated("non_currency_auxiliary",n,window,b,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY",(a,z)->box(z,56).put("text","请点击"));
            mutated("missing_target_week_digit",n,window,b,"COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS",(a,z)->z.remove(46));
            mutated("low_target_date_confidence",n,window,b,"TARGET_DATE_CONFIDENCE",(a,z)->box(z,49).put("score",0.989));
            mutated("low_neighbour_date_confidence",n,window,b,"TARGET_ROW_NUMERAL_CONFIDENCE_AND_SCALE",(a,z)->box(z,46).put("score",0.94));
            mutated("conflicting_literal_spacing",n,window,b,"CONFLICTING_LITERAL_DATE_SPACING",(a,z)->{Object x=box(z,46).get("bounds_ltrb");box(z,46).put("bounds_ltrb",box(z,47).get("bounds_ltrb"));box(z,47).put("bounds_ltrb",x);});
            mutated("date_box_crosses_cell",n,window,b,"UNIQUE_LITERAL_DAY_IN_ONE_CELL",(a,z)->bounds(z,49,576,1185,700,1236));
            mutated("duplicate_target_date",n,window,b,"UNIQUE_LITERAL_DAY_IN_ONE_CELL",(a,z)->z.put(new JSONObject(box(z,49).toString())));
            mutated("oversize_auxiliary",n,window,b,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY",(a,z)->bounds(z,56,572,1220,653,1272));
            test("unobserved_requested_month", "authored requested-date mutation",()->refusal("TARGET_MONTH_NOT_CURRENTLY_VISIBLE",()->
                GeneralAppCalendarGeometry.inspectDateOnlyV2(n,window,1224,2992,LocalDate.of(2028,1,20),b)));
            test("old_date_only_v1_stays_strict","unmodified device OCR1 and paired AX",()->refusal("DATE_AUXILIARY_OVERLAP_UNSUPPORTED",()->
                GeneralAppCalendarGeometry.inspectDateOnly(n,window,1224,2992,DATE,b)));
            test("old_price_reader_stays_strict","authored confidence-only mutation to reach old overlap gate",()->{
                JSONArray z=copy(b);box(z,56).put("score",0.99);refusal("DATE_PRICE_OVERLAP_UNSUPPORTED",()->GeneralAppCalendarGeometry.inspect(n,window,1224,2992,DATE,z));
            });
            JSONObject raw0=load(evidence.resolve("after-capture-general-17.json"),78063,"46d8540f2d2d90f05be339d80516fa4e2a687a9fca9113d4474c01ca88d1d4f6");
            JSONObject ax0=load(evidence.resolve("after-capture-general-18.json"),23098,"7ff625fd16424c6543f2c271b46641ff7b737582380896d314402f0888862e89");join(raw0,ax0);JSONArray b0=boxes(raw0);
            test("actual_discarded_read0_toast_still_refused","unmodified distinct device OCR0 and paired AX",()->
                refusal("FIXED_PRICE_UPDATE_TOAST_PRESENT",()->ready(ax0.getJSONArray("nodes"),ax0.getInt("window_id"),b0)));
        }
        int caseChecks=0;for(int i=0;i<cases.length();i++)caseChecks+=cases.getJSONObject(i).getInt("checks");
        JSONObject out=new JSONObject().put("schema","hepta.calendar633.auxiliary-overlap-host.v1").put("mode",mode)
                .put("passed",true).put("case_count",cases.length()).put("checks",checks).put("cases",cases)
                .put("case_checks",caseChecks).put("provenance_checks",checks-caseChecks)
                .put("production_code_sources",sources).put("production_stubs",false).put("phone_operations",0)
                .put("model_executions",0).put("network_calls",0).put("android_runtime_io_executed",false)
                .put("date_input_executed",false).put("business_goal_claimed",false)
                .put("actual_device_failure_replayed",mode.equals("baseline"))
                .put("actual_geometry_accepted",!mode.equals("baseline"));
        Files.write(Paths.get(args[4]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
