package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Real production collector/org.json limits. Missing203 seal tuples are not
 * reconstructed: added tuples are explicit HOST size carriers only. */
public final class FormSealDiagnosticCapacity203HostTest {
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static Class<?> type;static Method outer,snapshot;static JSONObject fixture;
    interface Body {void run()throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void test(String n,Body b)throws Exception{int before=assertions;b.run();Map<String,Object> o=new LinkedHashMap<String,Object>();o.put("case",n);o.put("passed",true);o.put("assertions",assertions-before);cases.add(o);}
    static int size(Map<?,?> v,boolean pretty)throws Exception{return (pretty?new JSONObject(v).toString(2):new JSONObject(v).toString()).getBytes(StandardCharsets.UTF_8).length;}
    static void set(Object t,String n,Object v)throws Exception{Field f=type.getDeclaredField(n);f.setAccessible(true);f.set(t,v);}
    static Object get(Object t,String n)throws Exception{Field f=type.getDeclaredField(n);f.setAccessible(true);return f.get(t);}
    static Map<String,Object> map(JSONObject j)throws Exception{return NativeSearchPlanning.map(j);}
    @SuppressWarnings("unchecked") static Map<String,Object> state(Object v)throws Exception{return (Map<String,Object>)snapshot.invoke(v);}
    static Map<String,Object> nullable(JSONObject j,String k)throws Exception{return j.isNull(k)?null:map(j.getJSONObject(k));}
    @SuppressWarnings("unchecked") static void events(Object v,String field,JSONArray src)throws Exception{
        List<List<Long>> dst=(List<List<Long>>)get(v,field);dst.clear();
        for(int i=0;i<src.length();i++){JSONArray row=src.getJSONArray(i);List<Long> copy=new ArrayList<Long>();for(int n=0;n<row.length();n++)copy.add(row.getLong(n));dst.add(Collections.unmodifiableList(copy));}
    }
    static Object restored(boolean frozen)throws Exception{
        Constructor<?> c=type.getDeclaredConstructor();c.setAccessible(true);Object v=c.newInstance();JSONObject j=fixture.getJSONObject("actual203_native_read");
        set(v,"finished",frozen);set(v,"outerRecords",j.getLong("outer_records"));set(v,"helperRecords",j.getLong("helper_records"));set(v,"eventRecords",j.getLong("event_records"));set(v,"rejectedRecords",j.getLong("record_rejections"));
        String[][] fields={{"firstOuter","first_outer"},{"lastOuter","last_outer"},{"lastPrecheck","last_precheck"},{"firstHelper","first_helper"},{"lastHelper","last_helper"},{"lastHelperProgress","last_helper_progress"}};
        for(String[] row:fields)set(v,row[0],nullable(j,row[1]));events(v,"firstEvents",j.getJSONArray("first_events"));events(v,"lastEvents",j.getJSONArray("last_events"));return v;
    }
    static void unchanged(Map<String,Object> a,Map<String,Object> b){
        for(String k:Arrays.asList("helper_records","first_helper","last_helper","last_helper_progress","first_events","last_events","event_records","event_omitted","event_fields","event_classification"))check(NativeSearchPlanning.equal(a.get(k),b.get(k)),"original helper/event history unchanged: "+k);
    }
    static Map<String,Object> carrier(String k)throws Exception{return map(fixture.getJSONObject(k));}
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("fixture result");fixture=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        type=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$CtripReadDiagnostic");outer=type.getDeclaredMethod("outer",Map.class);outer.setAccessible(true);snapshot=type.getDeclaredMethod("snapshot");snapshot.setAccessible(true);
        boolean passed=false;Throwable failure=null;
        try{
            test("actual203 state restored without inventing missing original tuples",()->{check(NativeSearchPlanning.equal(map(fixture.getJSONObject("actual203_native_read")),state(restored(true))),"complete actual diagnostic equality");check(!fixture.getBoolean("original_missing_tuples_reconstructed"),"missing tuples explicitly not recreated");});
            test("actual-scale HOST carrier fits real collector and complete snapshot",()->{
                Object v=restored(false);Map<String,Object> before=state(v),input=carrier("HOST_actual_scale_carrier");check(size(input,false)<=1536&&size(input,true)<=1536,"original compact/pretty record cap");outer.invoke(v,input);Map<String,Object> after=state(v);
                check(((Number)after.get("outer_records")).longValue()==1,"one accepted record");check(NativeSearchPlanning.equal(input,after.get("last_outer")),"all fields retained");check(size(after,false)<=4096&&size(after,true)<=4096,"original full snapshot cap");check(Boolean.FALSE.equals(after.get("grants_action_authority")),"not authority");unchanged(before,after);});
            test("maximum-width numeric HOST carrier remains within unchanged caps",()->{
                Object v=restored(false);Map<String,Object> before=state(v),input=carrier("HOST_maximum_numeric_width_carrier");check(size(input,false)<=1536&&size(input,true)<=1536,"numeric width record cap");outer.invoke(v,input);Map<String,Object> after=state(v);
                check(((Number)after.get("record_rejections")).longValue()==0,"accepted max numeric record");check(NativeSearchPlanning.equal(input,after.get("last_outer")),"no truncation");check(size(after,false)<=4096&&size(after,true)<=4096,"numeric width full snapshot cap");unchanged(before,after);});
            test("repeated diagnostics replace bounded last record",()->{
                Object v=restored(false);Map<String,Object> before=state(v);outer.invoke(v,carrier("HOST_actual_scale_carrier"));outer.invoke(v,carrier("HOST_maximum_numeric_width_carrier"));outer.invoke(v,carrier("HOST_actual_scale_carrier"));Map<String,Object> after=state(v);
                check(((Number)after.get("outer_records")).longValue()==3,"three diagnostics counted");check(NativeSearchPlanning.equal(carrier("HOST_actual_scale_carrier"),after.get("last_outer")),"last retained only");check(size(after,true)<=4096,"bounded repetition");unchanged(before,after);});
            test("frozen terminal history cannot be changed",()->{Object v=restored(true);Map<String,Object> before=state(v);outer.invoke(v,carrier("HOST_actual_scale_carrier"));check(NativeSearchPlanning.equal(before,state(v)),"frozen unchanged");});
            test("oversize payload rejects without replacing accepted history",()->{
                Object v=restored(false);outer.invoke(v,carrier("HOST_actual_scale_carrier"));Map<String,Object> before=state(v),bad=new LinkedHashMap<String,Object>(carrier("HOST_maximum_numeric_width_carrier"));char[] chars=new char[220];Arrays.fill(chars,'x');for(int i=0;i<4;i++)bad.put("HOST_extra_"+i,new String(chars));
                check(bad.size()<=32&&size(bad,true)>1536,"byte-cap isolated negative");outer.invoke(v,bad);Map<String,Object> after=state(v);check(((Number)after.get("record_rejections")).longValue()==((Number)before.get("record_rejections")).longValue()+1,"original byte cap rejects");check(NativeSearchPlanning.equal(before.get("last_outer"),after.get("last_outer")),"accepted payload unchanged");unchanged(before,after);});
            passed=true;
        }catch(Throwable e){failure=e;e.printStackTrace();}
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.ctrip204.form-seal-diagnostic-capacity-host.v1");report.put("passed",passed);report.put("case_count",cases.size());report.put("assertions",assertions);report.put("cases",cases);
        report.put("actual_scale_record_compact_bytes",size(carrier("HOST_actual_scale_carrier"),false));report.put("actual_scale_record_pretty_bytes",size(carrier("HOST_actual_scale_carrier"),true));report.put("maximum_numeric_record_pretty_bytes",size(carrier("HOST_maximum_numeric_width_carrier"),true));
        report.put("phone_operations",0);report.put("original_missing_tuples_reconstructed",false);report.put("original_seal_gate_executed_by_HOST",false);report.put("production_consumer_executed",true);report.put("production_shadow_classes",0);report.put("failure",failure==null?null:failure.toString());
        report.put("scope","Actual203 diagnostic state, real candidate collector/copier and org.json bounds. New tuples are explicit HOST capacity carriers, not reconstructed device refusal causes.");
        Path out=Paths.get(args[1]);Files.write(out,(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);System.out.println(new JSONObject().put("passed",passed).put("cases",cases.size()).put("assertions",assertions).put("result",out.toString()));if(!passed)System.exit(1);
    }
}
