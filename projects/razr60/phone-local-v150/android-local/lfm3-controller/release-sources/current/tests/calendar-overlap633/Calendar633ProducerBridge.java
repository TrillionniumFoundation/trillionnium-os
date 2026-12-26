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

/** Tests only: real complete-JAR producer output, never an action or phone receipt. */
public final class Calendar633ProducerBridge {
    private static int checks;
    private static void need(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    private static String sha(byte[] b)throws Exception{
        StringBuilder r=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))r.append(String.format("%02x",x&255));return r.toString();
    }
    private static String code(Class<?> c)throws Exception{return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
    private static JSONObject load(Path p,int bytes,String hash)throws Exception{
        byte[] b=Files.readAllBytes(p);need(b.length==bytes&&sha(b).equals(hash),"original input pin "+p);return new JSONObject(new String(b,StandardCharsets.UTF_8));
    }
    private static JSONArray boxes(JSONObject raw)throws Exception{
        need(raw.getBoolean("all_rows_retained")&&raw.getBoolean("raw_text_complete"),"complete raw OCR");
        JSONArray rows=raw.getJSONArray("rows"),r=new JSONArray();need(rows.length()==raw.getInt("engine_rows"),"complete engine rows");
        for(int i=0;i<rows.length();i++){
            JSONObject x=rows.getJSONObject(i);need(x.getInt("index")==i&&!x.getBoolean("box_null")
                    &&x.getBoolean("raw_text_complete")&&!x.getBoolean("discarded")&&x.getBoolean("score_finite")
                    &&x.getBoolean("score_in_unit_interval")&&x.getBoolean("bounds_inside_original_image")&&x.getBoolean("text_has_no_nul"),"original OCR row "+i);
            r.put(new JSONObject().put("text",x.getString("text")).put("score",x.getDouble("score"))
                    .put("bounds_ltrb",new JSONArray(x.getJSONArray("bounds_ltrb").toString())));
        }
        return r;
    }
    private static JSONObject one(JSONObject ax,JSONArray original,String name,String kind)throws Exception{
        JSONArray raw=new JSONArray(original.toString());
        if(name.equals("separated")||name.equals("old_v1")||name.equals("old_price"))raw.getJSONObject(56).getJSONArray("bounds_ltrb").put(1,1236);
        if(name.equals("no_aux"))raw.remove(56);
        if(name.equals("common_band_boundary"))raw.getJSONObject(56).getJSONArray("bounds_ltrb").put(1,1234);
        if(name.equals("old_price"))raw.getJSONObject(56).put("score",0.99);
        JSONArray semantic=new JSONArray();for(int i=0;i<raw.length();i++)if(!raw.getJSONObject(i).getString("text").isEmpty())semantic.put(raw.getJSONObject(i));
        int window=ax.getInt("window_id");LocalDate date=LocalDate.of(2027,1,20);GeneralAppCalendarGeometry.Reading r;
        if(kind.equals("v1"))r=GeneralAppCalendarGeometry.inspectDateOnly(ax.getJSONArray("nodes"),window,1224,2992,date,semantic);
        else if(kind.equals("price"))r=GeneralAppCalendarGeometry.inspect(ax.getJSONArray("nodes"),window,1224,2992,date,semantic);
        else r=GeneralAppCalendarDateTool.inspectReadyDateOnlyV2(ax.getJSONArray("nodes"),window,1224,2992,date,semantic);
        String wire=r.evidence().toString();need(sha(wire.getBytes(StandardCharsets.UTF_8)).equals(r.sha256),"exact original producer Reading digest");
        need(r.x==610&&r.y==1210&&r.slot==24,"unchanged literal date centre and slot");
        JSONObject ocr=new JSONObject().put("raw_boxes",raw).put("raw_engine_rows",raw.length())
                .put("nonsemantic_empty_rows",raw.length()-semantic.length()).put("boxes",semantic)
                .put("semantic_projection","exact_empty_text_after_full_structural_validation_v1");
        return new JSONObject().put("name",name).put("kind",kind)
                .put("origin",name.equals("actual_c03")?"unmodified device OCR1 and paired AX":"authored boundary mutation of exact device inputs")
                .put("ocr",ocr).put("reading_wire",wire).put("reading_sha256",r.sha256)
                .put("producer_result",new JSONObject().put("x",r.x).put("y",r.y).put("slot",r.slot));
    }
    public static void main(String[] args)throws Exception{
        need(args.length==3,"evidence finalJar output");Path e=Paths.get(args[0]),jar=Paths.get(args[1]).toRealPath();JSONObject sources=new JSONObject();
        for(Class<?> c:new Class<?>[]{GeneralAppCalendarGeometry.class,GeneralAppCalendarGeometry.Reading.class,
                GeneralAppCalendarGeometry.OccludedTargetRow.class,GeneralAppCalendarGeometry.PriceUpdateToastPresent.class,
                CtripFlightFields.class,GeneralAppCalendarDateTool.class,GeneralAppContract.class}){
            String actual=code(c);need(actual.equals(jar.toString()),"complete final JAR CodeSource "+c.getName());sources.put(c.getName(),actual);
        }
        for(String suffix:Arrays.asList("Rect","Box")){
            Class<?> c=Class.forName(GeneralAppCalendarGeometry.class.getName()+"$"+suffix);String actual=code(c);
            need(actual.equals(jar.toString()),"complete final JAR CodeSource "+c.getName());sources.put(c.getName(),actual);
        }
        JSONObject raw=load(e.resolve("failed-date-read-1-ocr-raw.json"),78060,"b14fd1cd393a11f2c722a123314be1b73989357c90973c09b8548f82af31ec8e");
        JSONObject ax=load(e.resolve("after-capture-general-15.json"),23098,"4a7605cadbbcf00fcfa2da788de9cc8812ae0d96ef074a07ad04a8bf79de7eed");
        for(String k:Arrays.asList("task_id","generation","owner_sha256","authorization_sha256","target_sha256","observation_id","graph_sha256","window_set_sha256"))
            need(raw.getString(k).equals(ax.getString(k)),"actual raw/AX join "+k);
        need(sha(raw.getString("task_id").getBytes(StandardCharsets.UTF_8)).equals("7e0834488a909d48ea61197e8c4dd1a999fc3df9a753d5fda5e842d68c2818aa")
                &&sha(raw.getString("generation").getBytes(StandardCharsets.UTF_8)).equals("c37cea35824b00a73be94831de178e9044da317612d0e6d295b4f9abff9d0a36")
                &&raw.getInt("display_id")==688&&ax.getInt("display_id")==688
                &&raw.getInt("window_id")==ax.getInt("window_id")&&ax.getBoolean("complete"),"actual C03 identity");
        JSONArray b=boxes(raw),rows=new JSONArray();need(b.length()==157&&b.getJSONObject(49).getString("text").equals("20")
                &&b.getJSONObject(56).getString("text").equals("¥395"),"original ordering");
        for(String name:Arrays.asList("actual_c03","separated","no_aux","common_band_boundary"))rows.put(one(ax,b,name,"v2"));
        rows.put(one(ax,b,"old_v1","v1"));rows.put(one(ax,b,"old_price","price"));
        JSONObject result=new JSONObject().put("schema","hepta.calendar633.real-producer-bridge.v1").put("passed",true)
                .put("producer_readings",rows).put("checks",checks).put("production_code_sources",sources)
                .put("production_overlay",false).put("production_stubs",false).put("phone_operations",0)
                .put("android_runtime_io_executed",false).put("business_goal_claimed",false);
        Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject().put("passed",true).put("readings",rows.length()).put("checks",checks).toString());
    }
}
