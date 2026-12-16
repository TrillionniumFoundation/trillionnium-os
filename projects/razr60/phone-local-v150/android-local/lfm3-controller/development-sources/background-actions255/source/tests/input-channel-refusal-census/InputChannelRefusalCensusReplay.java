package org.trillionnium.hepta.background;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.json.*;

/** Host-only codec/unchanged-admission replay. No Android API or input is invoked.
 * WindowInfos objects below are explicitly authored boundary fixtures; the real
 * d5daee archive did not retain its failed raw callback and is never fabricated. */
public final class InputChannelRefusalCensusReplay {
    static final int DISPLAY=221,UID=1010367;
    static final String PKG="ctrip.android.view";
    static final float[] MATRIX={1,0,0,0,1,0,0,0,1};
    static final Map<String,Integer> FLAGS=new LinkedHashMap<String,Integer>();
    static final List<Map<String,Object>> CASES=new ArrayList<Map<String,Object>>();
    static final Map<String,String> FINGERPRINTS=new LinkedHashMap<String,String>();
    static final Map<String,String> DECISIONS=new LinkedHashMap<String,String>();
    static int assertions;
    static boolean candidate;
    static Method diagnostic,boundReply;
    static Path task;
    static JSONObject originalReply;
    static {
        int bit=1;
        for(String s:InputChannelIsolation.Flags.NAMES){FLAGS.put(s,bit);bit<<=1;}
    }
    interface Checked { void run() throws Exception; }
    static void need(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    static void test(String name,Checked body)throws Exception{
        int before=assertions;body.run();
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("case",name);
        row.put("assertions",assertions-before);row.put("passed",true);CASES.add(row);
    }
    static String sha(byte[] b)throws Exception{
        byte[] d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();
        for(byte x:d)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();
    }
    static byte[] bytes(JSONObject v){return v.toString().getBytes(StandardCharsets.UTF_8);}
    static int flag(String s){return FLAGS.get(s);}
    static InputChannelIsolation.WindowFacts w(Object input,Object token,int display,int uid,String pkg,int config,
            int[] frame,int[][] region,float[] transform,float alpha)throws Exception{
        return new InputChannelIsolation.WindowFacts(input,token,display,uid,43210,pkg,config,2,0x100,
                frame,region,transform,alpha);
    }
    static InputChannelIsolation.WindowFacts w(Object input,Object token,int display,int uid,String pkg,int config)throws Exception{
        return w(input,token,display,uid,pkg,config,new int[]{0,0,1224,2992},
                new int[][]{{0,0,1224,2992}},MATRIX,1);
    }
    static InputChannelIsolation.Census census(List<InputChannelIsolation.WindowFacts> windows)throws Exception{
        List<InputChannelIsolation.DisplayFacts> displays=Arrays.asList(
                new InputChannelIsolation.DisplayFacts(0,1224,2992,MATRIX),
                new InputChannelIsolation.DisplayFacts(1,1224,2992,MATRIX),
                new InputChannelIsolation.DisplayFacts(DISPLAY,1224,2992,MATRIX));
        return new InputChannelIsolation.Census(1,100,105,windows,displays,new InputChannelIsolation.Flags(FLAGS));
    }
    static InputChannelIsolation.Expected expected(Object token)throws Exception{
        return new InputChannelIsolation.Expected(DISPLAY,UID,10,0,976,1000048,PKG,1224,2992,0,token);
    }
    @SuppressWarnings("unchecked")
    static Map<String,Object> diag(InputChannelIsolation.Census c,InputChannelIsolation.Expected e,String code,long now)throws Exception{
        try{return (Map<String,Object>)diagnostic.invoke(null,c,e,code,"inspect",now,200L);}
        catch(InvocationTargetException x){throw new AssertionError("diagnostic must not throw",x.getCause());}
    }
    static void decision(String name,InputChannelIsolation.Census c,InputChannelIsolation.Expected e,String expectedCode)throws Exception{
        String result;
        try{InputChannelIsolation.inspect(c,e,110,200);result="MATCH";}
        catch(InputChannelIsolation.Refusal x){result=x.code;}
        need(expectedCode.equals(result),name+" decision "+result);
        DECISIONS.put(name,result);FINGERPRINTS.put(name,c.sha256);
    }
    static int alias(IdentityHashMap<Object,Integer> ids,Object token){
        if(token==null)return 0;Integer prior=ids.get(token);if(prior!=null)return prior;
        int v=ids.size()+1;ids.put(token,v);return v;
    }
    static int[] ints(DataInputStream in,int n)throws Exception{
        int[] v=new int[n];for(int i=0;i<n;i++)v[i]=in.readInt();return v;
    }
    static int[] bits(float[] values){
        int[] v=new int[values.length];for(int i=0;i<v.length;i++)v[i]=Float.floatToIntBits(values[i]);return v;
    }
    static byte[] decodeAndCheck(Map<String,Object> d,InputChannelIsolation.Census c,InputChannelIsolation.Expected e)throws Exception{
        need(Boolean.TRUE.equals(d.get("complete"))&&"COMPLETE".equals(d.get("status")),"complete payload");
        need(Boolean.FALSE.equals(d.get("grants_dispatch"))&&Boolean.FALSE.equals(d.get("serialized_tokens_grant_authority")),"no authority");
        need(((Number)d.get("additional_framework_reads")).intValue()==0,"no new reads");
        String b64=(String)d.get("canonical_census_gzip_base64");
        need(b64.length()<=16384,"bounded complete encoding");
        byte[] gz=Base64.getDecoder().decode(b64);need(sha(gz).equals(d.get("gzip_sha256")),"gzip hash");
        ByteArrayOutputStream expanded=new ByteArrayOutputStream();
        try(GZIPInputStream zip=new GZIPInputStream(new ByteArrayInputStream(gz))){
            byte[] block=new byte[4096];int n;
            while((n=zip.read(block))!=-1){need(expanded.size()+n<=1048576,"canonical decoder bound");expanded.write(block,0,n);}
        }
        byte[] raw=expanded.toByteArray();
        need(raw.length==((Number)d.get("canonical_bytes")).intValue(),"canonical byte count");
        need(sha(raw).equals(c.sha256)&&sha(raw).equals(d.get("census_sha256")),"exact original canonical hash");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
        need("hepta.raw-window-infos-census.v1".equals(in.readUTF()),"canonical schema");
        need(in.readLong()==c.ordinal&&in.readLong()==c.receivedElapsedMs&&in.readLong()==c.completedElapsedMs,"original callback clocks");
        need(in.readInt()==c.flags.values.size(),"all flag constants");
        for(Map.Entry<String,Integer> f:c.flags.values.entrySet()){
            need(f.getKey().equals(in.readUTF())&&f.getValue()==in.readInt(),"flag order and value");
        }
        need(in.readInt()==c.displays.size(),"all display rows");
        for(InputChannelIsolation.DisplayFacts display:c.displays){
            need(in.readInt()==display.id&&in.readInt()==display.width&&in.readInt()==display.height,"display facts");
            need(Arrays.equals(bits(display.transform()),ints(in,9)),"display transform float bits");
        }
        need(in.readInt()==c.windows.size(),"all window rows");
        IdentityHashMap<Object,Integer> aliases=new IdentityHashMap<Object,Integer>();int matches=0,regions=0;
        for(InputChannelIsolation.WindowFacts window:c.windows){
            // Independently decode the pre-existing binary format. This checks
            // input then window first-occurrence order, not token.toString/equals.
            need(in.readInt()==alias(aliases,window.inputToken),"input token identity order");
            need(in.readInt()==alias(aliases,window.windowToken),"window token identity order");
            need(in.readInt()==window.displayId&&in.readInt()==window.uid&&in.readInt()==window.pid,"window owner");
            need(in.readUTF().equals(window.packageName),"package modified UTF");
            need(in.readInt()==window.inputConfig&&in.readInt()==window.layoutType&&in.readInt()==window.layoutFlags,"all raw flags/type");
            need(Arrays.equals(ints(in,4),window.frame()),"raw frame");
            int count=in.readInt();int[][] expectedRegion=window.region();need(count==expectedRegion.length,"complete region count");
            int[][] actualRegion=new int[count][];for(int i=0;i<count;i++)actualRegion[i]=ints(in,4);
            need(Arrays.deepEquals(actualRegion,expectedRegion),"all region rectangles");
            regions+=count;
            need(Arrays.equals(ints(in,9),bits(window.transform())),"window transform bits");
            need(in.readInt()==Float.floatToIntBits(window.alpha),"alpha bits");
            if(window.windowToken==e.axWindowToken)matches++;
        }
        need(in.read()==-1,"no trailing/unparsed bytes");
        Map<?,?> wanted=(Map<?,?>)d.get("expected");
        Integer targetId=aliases.get(e.axWindowToken);
        need(((Number)wanted.get("window_token_equivalence_id")).intValue()==(targetId==null?-1:targetId),"expected token uses same identity table");
        need(((Number)d.get("actual_target_window_token_match_count")).intValue()==matches,"match count");
        need(((Number)d.get("region_rectangle_count")).intValue()==regions,"all rectangles preserved");
        need(((Number)d.get("omitted_window_count")).intValue()==0&&((Number)d.get("omitted_display_count")).intValue()==0
                &&((Number)d.get("omitted_region_rectangle_count")).intValue()==0,"no truncation");
        need(String.valueOf(d.get("window_order")).contains("not_a_z_order"),"array order not authority");
        need(String.valueOf(d.get("window_layer")).startsWith("unknown")&&String.valueOf(d.get("window_name")).startsWith("unknown"),"unobserved fields unknown");
        return raw;
    }
    static void fixture(String name,List<InputChannelIsolation.WindowFacts> windows,Object target,String expectedCode,int matches)throws Exception{
        InputChannelIsolation.Census c=census(windows);InputChannelIsolation.Expected e=expected(target);
        decision(name,c,e,expectedCode);
        if(candidate){
            Map<String,Object> d=diag(c,e,expectedCode,110);
            decodeAndCheck(d,c,e);
            need(((Number)d.get("actual_target_window_token_match_count")).intValue()==matches,"explicit 0/1/multi target matches");
            need(c.sha256.equals(FINGERPRINTS.get(name)),"diagnostic does not mutate census");
            decision(name,c,e,expectedCode);
        }
    }
    static void boundary(String name,Checked call,String code)throws Exception{
        try{call.run();throw new AssertionError(name+" unexpectedly accepted");}
        catch(InputChannelIsolation.Refusal x){need(code.equals(x.code),name+" exact refusal");DECISIONS.put(name,x.code);}
    }
    static InputChannelIsolation.Census maximum(boolean entropy)throws Exception{
        Random random=new Random(4294967291L);
        List<InputChannelIsolation.WindowFacts> windows=new ArrayList<InputChannelIsolation.WindowFacts>();
        for(int i=0;i<512;i++){
            int[][] regions=new int[16][];
            for(int n=0;n<16;n++){
                int x=entropy?random.nextInt(1000000000):0,y=entropy?random.nextInt(1000000000):0;
                regions[n]=new int[]{x,y,x+(entropy?1+random.nextInt(1000000):1224),y+(entropy?1+random.nextInt(1000000):2992)};
            }
            String pkg=PKG;
            if(entropy&&i>0){StringBuilder text=new StringBuilder();for(int n=0;n<512;n++)text.append((char)('!'+random.nextInt(90)));pkg=text.toString();}
            windows.add(w(new Object(),new Object(),DISPLAY,UID,pkg,i==0?0:flag("NOT_TOUCHABLE"),
                    new int[]{0,0,1224,2992},regions,MATRIX,1));
        }
        List<InputChannelIsolation.DisplayFacts> displays=new ArrayList<InputChannelIsolation.DisplayFacts>();
        for(int i=0;i<127;i++)displays.add(new InputChannelIsolation.DisplayFacts(i,1224,2992,MATRIX));
        displays.add(new InputChannelIsolation.DisplayFacts(DISPLAY,1224,2992,MATRIX));
        return new InputChannelIsolation.Census(1,100,105,windows,displays,new InputChannelIsolation.Flags(FLAGS));
    }
    static JSONObject freshReply()throws Exception{return new JSONObject(originalReply.toString());}
    static JSONObject addDiag(JSONObject reply,Map<String,Object> d)throws Exception{
        reply.getJSONObject("calendar_date_input").put("refused_input_census",new JSONObject(d));return reply;
    }
    static byte[] response(JSONObject reply)throws Exception{
        try{return (byte[])boundReply.invoke(null,reply);}
        catch(InvocationTargetException x){throw new AssertionError("actual production response helper",x.getCause());}
    }
    static void sameOriginal(JSONObject expected,JSONObject actual)throws Exception{
        JSONObject a=new JSONObject(actual.toString());
        JSONObject c=a.getJSONObject("calendar_date_input");
        c.remove("refused_input_census");c.remove("refused_input_census_omitted_for_reply_budget");
        need(expected.similar(a),"every original response field unchanged");
        need("INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT".equals(a.getString("error")),"original error preserved");
        need(!a.getBoolean("ok"),"failure not converted");
        need(!c.getBoolean("down_attempted")&&!c.getBoolean("attempt_consumed"),"original no DOWN retained");
    }
    static String padding(int size){char[] chars=new char[size];Arrays.fill(chars,'x');return new String(chars);}
    static JSONObject sizeOriginal(int target)throws Exception{
        JSONObject o=freshReply();o.put("host_authored_padding","");
        int missing=target-bytes(o).length;need(missing>=0,"padding target");
        o.put("host_authored_padding",padding(missing));need(bytes(o).length==target,"exact original byte size");return o;
    }
    static void run()throws Exception{
        test("actual_d5daee_failed_contract",()->{
            JSONObject result=new JSONObject(new String(Files.readAllBytes(task.resolve("result.json")),StandardCharsets.UTF_8));
            JSONObject action=new JSONObject(new String(Files.readAllBytes(task.resolve("step-04-action.json")),StandardCharsets.UTF_8));
            JSONObject cleanup=new JSONObject(new String(Files.readAllBytes(task.resolve("background-cleanup.json")),StandardCharsets.UTF_8));
            need("d5daee6bc9fb452aa463bec61f72fee3".equals(result.getString("task_id")),"actual task");
            need("failed".equals(result.getString("status"))&&result.getInt("steps")==4&&result.getBoolean("cleanup_known"),"actual terminal");
            need(result.getJSONObject("model_session").getInt("exit_code")==0&&result.getJSONObject("model_session").getBoolean("receipt_valid"),"native completed");
            need(!action.getBoolean("accepted")&&action.getBoolean("input_may_have_been_attempted")&&!action.getBoolean("platform_pair_confirmed"),"actual conservative outer outcome");
            need(!action.getBoolean("automatic_replay")&&!action.getBoolean("date_selection_verified"),"no replay/date success");
            originalReply=cleanup.getJSONObject("last_broker_response");
            JSONObject proof=originalReply.getJSONObject("calendar_date_input");
            need("INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT".equals(proof.getString("first_failure")),"actual broker refusal");
            for(String field:new String[]{"attempt_consumed","down_attempted","down_returned_true","up_attempted","cancel_attempted","second_down_attempted","input_pair_accepted"})
                need(!proof.getBoolean(field),"actual before-DOWN "+field);
            need(proof.getJSONObject("listener_lifecycle").getInt("callback_arrivals")==1&&proof.getJSONObject("listener_lifecycle").getBoolean("local_callbacks_drained"),"actual one callback drained");
            need(proof.getJSONObject("owned_window_after").getInt("full_uid")==UID&&proof.getInt("display_id")==DISPLAY,"actual owner");
            need(proof.getJSONObject("namespace_after").getInt("accessibility_window_id")==976,"actual AX window");
            need(!proof.has("refused_input_census")&&!proof.has("isolation"),"old raw callback was not archived");
            need(proof.similar(action.getJSONObject("background_session").getJSONObject("last_broker_response").getJSONObject("calendar_date_input")),"actual action cleanup proof identical");
        });
        Object target=new Object(),input=new Object(),other=new Object();
        test("one_target_unchanged",()->fixture("one_target",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0)),target,"MATCH",1));
        test("zero_target_same_owner_mismatch",()->fixture("zero_target",Arrays.asList(w(input,other,DISPLAY,UID,PKG,0)),target,"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT",0));
        test("target_and_extra_owned_channel",()->fixture("extra_owned",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,PKG,0)),target,"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT",1));
        test("multiple_target_token_rows",()->fixture("multi_target",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),target,DISPLAY,UID,PKG,0)),target,"INPUT_WINDOW_TOKEN_MATCH_NOT_UNIQUE",2));
        test("foreign_uid_touchable",()->fixture("foreign_uid",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,1010444,PKG,0)),target,"INPUT_FOREIGN_TOUCH_RECIPIENT",1));
        test("foreign_package_touchable",()->fixture("foreign_package",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,"other.example",0)),target,"INPUT_FOREIGN_TOUCH_RECIPIENT",1));
        test("owned_spy_unchanged",()->fixture("spy",Arrays.asList(w(input,target,DISPLAY,UID,PKG,flag("SPY"))),target,"INPUT_OWNED_SPY_OR_CLONE",1));
        test("owned_clone_unchanged",()->fixture("clone",Arrays.asList(w(input,target,DISPLAY,UID,PKG,flag("CLONE"))),target,"INPUT_OWNED_SPY_OR_CLONE",1));
        test("nonvisible_extra_retained",()->fixture("not_visible",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,PKG,flag("NOT_VISIBLE"))),target,"MATCH",1));
        test("nontouchable_extra_retained",()->fixture("not_touchable",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,PKG,flag("NOT_TOUCHABLE"))),target,"MATCH",1));
        test("alpha_zero_does_not_relax_gate",()->fixture("alpha_zero",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,PKG,0,new int[]{0,0,1224,2992},new int[][]{{0,0,1224,2992}},MATRIX,0)),target,"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT",1));
        test("physical_unrelated_window_retained",()->fixture("physical_unrelated",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,0,10481,"org.trillionnium.hepta.local",0)),target,"MATCH",1));
        test("physical_alias_still_rejected",()->fixture("physical_alias",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(input,other,0,10481,"org.trillionnium.hepta.local",0)),target,"INPUT_CHANNEL_CROSS_DISPLAY_ALIAS",1));
        test("token_identity_not_equals",()->{
            Object a=new String("same-rendering"),b=new String("same-rendering");
            need(a!=b&&a.equals(b),"authored equal but distinct objects");
            fixture("object_identity",Arrays.asList(w(input,a,DISPLAY,UID,PKG,0),w(new Object(),b,DISPLAY,UID,PKG,0)),a,"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT",1);
        });
        test("modified_utf_and_float_bits",()->{
            float[] m=MATRIX.clone();m[1]=-0.0f;m[3]=-0.0f;
            fixture("utf_bits",Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),
                    w(new Object(),other,0,10481,"示例.\ud83d\uddfb",flag("NOT_TOUCHABLE"),new int[]{1,2,12,13},new int[][]{{1,2,8,9},{8,2,12,9}},m,0.5f)),target,"MATCH",1);
        });
        test("source_mutation_not_current_sample",()->{
            int[] frame={0,0,1224,2992};int[][] region={{0,0,1224,2992}};float[] matrix=MATRIX.clone();
            List<InputChannelIsolation.WindowFacts> rows=new ArrayList<InputChannelIsolation.WindowFacts>();
            rows.add(w(input,target,DISPLAY,UID,PKG,0,frame,region,matrix,1));
            InputChannelIsolation.Census c=census(rows);InputChannelIsolation.Expected e=expected(target);String hash=c.sha256;
            frame[2]=1;region[0][2]=1;matrix[0]=99;rows.clear();
            decision("immutable_copy",c,e,"MATCH");
            need(hash.equals(c.sha256)&&c.windows.size()==1,"same immutable original");
            if(candidate)decodeAndCheck(diag(c,e,"HOST_AUTHORED",110),c,e);
        });
        test("unknown_flags_still_refused",()->boundary("unknown_flags",()->census(Arrays.asList(w(input,target,DISPLAY,UID,PKG,1<<30))),"INPUT_WINDOW_CONFIG_UNKNOWN"));
        test("unknown_input_channel_still_refused",()->boundary("unknown_channel",()->census(Arrays.asList(w(null,target,DISPLAY,UID,PKG,0))),"INPUT_CHANNEL_UNKNOWN"));
        test("maximum_512_windows_128_displays_8192_regions",()->{
            InputChannelIsolation.Census c=maximum(false);InputChannelIsolation.Expected e=expected(c.windows.get(0).windowToken);
            decision("maximum_complete",c,e,"MATCH");need(c.windows.size()==512&&c.displays.size()==128&&c.regionRects==8192,"actual maximum bounds");
            if(candidate)decodeAndCheck(diag(c,e,"HOST_AUTHORED",110),c,e);
        });
        test("high_entropy_all_or_unavailable",()->{
            InputChannelIsolation.Census c=maximum(true);InputChannelIsolation.Expected e=expected(c.windows.get(0).windowToken);
            decision("maximum_entropy",c,e,"MATCH");
            if(candidate){
                Map<String,Object> d=diag(c,e,"HOST_AUTHORED",110);
                need(Boolean.FALSE.equals(d.get("complete"))&&"UNAVAILABLE".equals(d.get("status")),"explicit complete-data unavailable");
                need("COMPLETE_CENSUS_EXCEEDS_DIAGNOSTIC_BUDGET".equals(d.get("unavailable_reason")),"exact budget status");
                need(!d.containsKey("canonical_census_gzip_base64")&&!d.containsKey("omitted_window_count"),"no partial payload/completeness claim");
                need(c.sha256.equals(d.get("census_sha256"))&&((Number)d.get("window_count")).intValue()==512&&((Number)d.get("region_rectangle_count")).intValue()==8192,"full source hash/count retained");
            }
        });
        test("513_windows_not_admitted",()->boundary("too_many_windows",()->{
            List<InputChannelIsolation.WindowFacts> rows=new ArrayList<InputChannelIsolation.WindowFacts>();
            for(int i=0;i<513;i++)rows.add(w(new Object(),new Object(),DISPLAY,UID,PKG,flag("NOT_TOUCHABLE")));
            census(rows);
        },"INPUT_CENSUS_INCOMPLETE"));
        test("8193_regions_not_admitted",()->boundary("too_many_regions",()->{
            int[][] regions=new int[8192][];for(int i=0;i<regions.length;i++)regions[i]=new int[]{0,0,1,1};
            census(Arrays.asList(w(input,target,DISPLAY,UID,PKG,0,new int[]{0,0,1224,2992},regions,MATRIX,1),
                    w(new Object(),other,DISPLAY,UID,PKG,flag("NOT_TOUCHABLE"))));
        },"INPUT_CENSUS_REGION_LIMIT"));
        test("original_currentness_deadline_gate",()->{
            InputChannelIsolation.Census c=census(Arrays.asList(w(input,target,DISPLAY,UID,PKG,0)));InputChannelIsolation.Expected e=expected(target);
            boundary("same_deadline",()->InputChannelIsolation.inspect(c,e,200,200),"INPUT_CENSUS_STALE");
            boundary("old_callback",()->InputChannelIsolation.inspect(c,e,2101,2200),"INPUT_CENSUS_STALE");
        });
        if(candidate){
            InputChannelIsolation.Census c=census(Arrays.asList(w(input,target,DISPLAY,UID,PKG,0),w(new Object(),other,DISPLAY,UID,PKG,0)));
            InputChannelIsolation.Expected e=expected(target);Map<String,Object> d=diag(c,e,"INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT",110);
            test("missing_snapshot_explicitly_unavailable",()->{
                Map<String,Object> missing=diag(null,e,"HOST_AUTHORED",110);
                need(Boolean.FALSE.equals(missing.get("complete"))&&!missing.containsKey("canonical_census_gzip_base64"),"no fabricated missing census");
            });
            test("diagnostic_check_clock_is_original_parameter",()->{
                @SuppressWarnings("unchecked") Map<String,Object> clocks=(Map<String,Object>)diagnostic.invoke(null,c,e,"HOST_AUTHORED","calendar_point",137L,200L);
                need("calendar_point".equals(clocks.get("comparison_stage"))&&((Number)clocks.get("comparison_elapsed_ms")).longValue()==137
                        &&((Number)clocks.get("original_dispatch_deadline_elapsed_ms")).longValue()==200,"exact supplied stage/clock without resampling");
            });
            test("actual_failed_reply_complete_diagnostic",()->{
                JSONObject original=freshReply(),with=addDiag(new JSONObject(original.toString()),d);
                byte[] result=response(with);need(result.length<=65536,"original 64KiB maximum");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));sameOriginal(original,parsed);
                JSONObject diagnostic=parsed.getJSONObject("calendar_date_input").getJSONObject("refused_input_census");
                need(diagnostic.getBoolean("complete")&&diagnostic.getString("canonical_census_gzip_base64").equals(d.get("canonical_census_gzip_base64")),"complete failure payload survives real response envelope");
            });
            test("exact_64KiB_diagnostic_not_truncated",()->{
                JSONObject original=freshReply();original.put("host_authored_padding","");
                JSONObject with=addDiag(new JSONObject(original.toString()),d);
                int add=65536-bytes(with).length;need(add>0,"exact boundary room");
                original.put("host_authored_padding",padding(add));with=addDiag(new JSONObject(original.toString()),d);
                need(bytes(with).length==65536,"exact pre-serialization size");
                byte[] result=response(with);need(result.length==65536,"exact limit retained");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));sameOriginal(original,parsed);
                need(parsed.getJSONObject("calendar_date_input").getJSONObject("refused_input_census").getBoolean("complete"),"complete at boundary");
            });
            test("over_64KiB_remove_whole_payload",()->{
                JSONObject original=freshReply();original.put("host_authored_padding","");
                JSONObject with=addDiag(new JSONObject(original.toString()),d);
                int add=65537-bytes(with).length;original.put("host_authored_padding",padding(add));with=addDiag(new JSONObject(original.toString()),d);
                need(bytes(with).length==65537,"one-byte over budget");
                byte[] result=response(with);need(result.length<=65536,"bounded fallback");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));sameOriginal(original,parsed);
                JSONObject diag=parsed.getJSONObject("calendar_date_input").getJSONObject("refused_input_census");
                need(!diag.getBoolean("complete")&&!diag.has("canonical_census_gzip_base64"),"no truncated payload");
                need("COMPLETE_REPLY_EXCEEDS_ORIGINAL_WIRE_LIMIT".equals(diag.getString("unavailable_reason")),"precise fallback reason");
            });
            test("metadata_oversize_short_marker",()->{
                JSONObject original=sizeOriginal(65000);byte[] result=response(addDiag(new JSONObject(original.toString()),d));
                need(result.length<=65536,"marker result bounded");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));sameOriginal(original,parsed);
                JSONObject cal=parsed.getJSONObject("calendar_date_input");
                need(!cal.has("refused_input_census")&&cal.getBoolean("refused_input_census_omitted_for_reply_budget"),"short absence marker");
            });
            test("no_room_preserves_exact_original",()->{
                JSONObject original=sizeOriginal(65536);byte[] result=response(addDiag(new JSONObject(original.toString()),d));
                need(result.length==65536,"no added-byte overflow");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));sameOriginal(original,parsed);
                need(original.similar(parsed),"all diagnostic fields absent if no room");
            });
            test("preexisting_oversize_not_silently_truncated",()->{
                JSONObject original=sizeOriginal(65537);byte[] result=response(addDiag(new JSONObject(original.toString()),d));
                need(result.length==65537,"preexisting wire refusal remains original");
                JSONObject parsed=new JSONObject(new String(result,StandardCharsets.UTF_8));need(original.similar(parsed),"no old fields discarded to fake valid wire");
            });
        }
    }
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);task=Paths.get(args[1]);Path out=Paths.get(args[2]);
        Map<String,Object> report=new LinkedHashMap<String,Object>();boolean passed=false;Throwable failure=null;
        try{
            try{diagnostic=InputChannelIsolation.class.getDeclaredMethod("refusalEvidence",InputChannelIsolation.Census.class,
                    InputChannelIsolation.Expected.class,String.class,String.class,long.class,long.class);diagnostic.setAccessible(true);}
            catch(NoSuchMethodException absent){diagnostic=null;}
            need(candidate==(diagnostic!=null),"expected frozen baseline/candidate diagnostic capability");
            if(candidate){Class<?> broker=Class.forName("org.trillionnium.hepta.background.BackgroundDisplayBroker");
                boundReply=broker.getDeclaredMethod("boundedCalendarDiagnosticResponse",JSONObject.class);boundReply.setAccessible(true);}
            run();passed=true;
        }catch(Throwable error){failure=error;}
        report.put("schema","hepta.input-channel-refusal-census-host-replay.v1");report.put("mode",args[0]);
        report.put("passed",passed);report.put("case_count",CASES.size());report.put("assertions",assertions);report.put("cases",CASES);
        report.put("canonical_fingerprints",FINGERPRINTS);report.put("admission_decisions",DECISIONS);
        report.put("actual_original_task","d5daee6bc9fb452aa463bec61f72fee3");
        report.put("actual_old_failed_census_available",false);report.put("window_boundary_fixtures","host_authored_not_phone_WindowInfos");
        report.put("phone_operations",0);report.put("android_runtime_calls",0);report.put("input_dispatches",0);
        report.put("business_success_claimed",false);
        if(failure!=null){StringWriter sw=new StringWriter();failure.printStackTrace(new PrintWriter(sw));report.put("error",sw.toString());}
        Files.write(out,new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());
        if(!passed)System.exit(1);
    }
}
