package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
/** Actual compiled candidate entrance and final proof constructor calls.
 * No live Android owner/controller is fabricated. Counter-zero comparisons use
 * the same deliberately incomplete carriers against both complete app jars. */
public final class NativeCensusSuccessorBudgetHostTest {
    static final Class<?> S=NativeCensusRefusalHostTest.SERVICE,G=NativeCensusRefusalHostTest.GRAPH,R=NativeCensusRefusalHostTest.REQUEST_TYPE;
    static final List<String> cases=new ArrayList<String>();static int assertions;
    static final Map<String,Object> zero=new LinkedHashMap<String,Object>(),spent=new LinkedHashMap<String,Object>();
    static void ok(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static Class<?> type(String n){return NativeCensusRefusalHostTest.type(n);}
    static Object alloc(Class<?> c)throws Exception{return NativeCensusRefusalHostTest.allocate(c);}
    static void put(Object o,String n,Object v)throws Exception{NativeCensusRefusalHostTest.set(o,n,v);}
    static Object get(Object o,String n)throws Exception{return NativeCensusRefusalHostTest.get(o,n);}
    static Object request(boolean used)throws Exception{
        Object r=NativeCensusWindowRetryHostTest.request();
        put(r,"taskId",NativeCensusRefusalHostTest.TASK);put(r,"requestId",NativeCensusRefusalHostTest.REQUEST);
        if(used)ok((Boolean)NativeCensusRefusalHostTest.call("spendNativeCensusBeginBoundsRetry",new Class<?>[]{R},null,r),"spend real private budget");
        return r;
    }
    static final class Entry {
        final String name;final Class<?>[] types;final Object[] extra;
        Entry(String n,Class<?>[] ts,Object... a){name=n;types=ts;extra=a;}
        String invoke(Object service,Object r)throws Exception{
            Object[] args=new Object[extra.length+1];args[0]=r;System.arraycopy(extra,0,args,1,extra.length);
            try{Object value=NativeCensusRefusalHostTest.call(name,types,service,args);return value==null?"null":"proof_returned";}
            catch(RuntimeException e){return "throws:"+e.getClass().getName();}
        }
    }
    static List<Entry> entries(){return Arrays.asList(
        new Entry("productTypeSamplingCandidate",new Class<?>[]{R,G,type("NativeAxSampleRead"),boolean.class,long.class},null,null,false,1050L),
        new Entry("postEffectSamplingCandidate",new Class<?>[]{R,G,boolean.class,long.class},null,false,1050L),
        new Entry("postEffectPixelChildRetryCandidate",new Class<?>[]{R,type("ObservationProduct"),type("PostEffectChildWindowCheck")},null,null),
        new Entry("postEffectFormSealRetryCandidate",new Class<?>[]{R,type("ObservationProduct"),G},null,null),
        new Entry("postEffectAxReadCandidate",new Class<?>[]{R,type("NativeAxProduct")},(Object)null));
    }
    static Object construct(Object issuer,Object request,boolean direct)throws Exception{
        Class<?> p=type("PostEffectObservationRetryProof");
        Constructor<?> c;Object[] args;
        if(direct){
            c=p.getDeclaredConstructor(Object.class,R,long.class,type("NativeReadIdentity"),String.class,Object.class,Map.class);
            args=new Object[]{issuer,request,1060L,null,"bounded_host_fixture",null,Collections.emptyMap()};
        }else{c=p.getDeclaredConstructor(Object.class,R,long.class);args=new Object[]{issuer,request,1060L};}
        c.setAccessible(true);try{return c.newInstance(args);}catch(InvocationTargetException x){
            Throwable cause=x.getCause();if(cause instanceof Exception)throw (Exception)cause;throw x;
        }
    }
    static Map<String,Object> snapshot(Object proof)throws Exception{
        Map<String,Object> m=new LinkedHashMap<String,Object>();
        for(String n:Arrays.asList("taskId","requestId","taskDeadline","transitionDeadline","started","deadline","failedAt","drainedAt","readOrdinal","completedReadWorks","reason"))m.put(n,get(proof,n));
        return m;
    }
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);ok(candidate||"baseline".equals(args[0]),"explicit mode");
        Object service=alloc(S);
        for(Entry e:entries()){
            Object before=request(false);String outcome=e.invoke(service,before);zero.put(e.name,outcome);
            ok(!"proof_returned".equals(outcome),"incomplete old carrier cannot issue authority");
            ok(((Number)get(before,"nativeCensusBeginBoundsRetries")).intValue()==0,"counter zero unchanged");
            cases.add("counter_zero_"+e.name);
            Object after=request(true);String refused=e.invoke(service,after);spent.put(e.name,refused);
            if(candidate)ok("null".equals(refused),"actual candidate entrance denies spent budget: "+e.name);
            ok(((Number)get(after,"nativeCensusBeginBoundsRetries")).intValue()==1,"spent counter remains one");
            ok(Boolean.TRUE.equals(get(after,"postEffectSamplingRejected")),"old successor rejection retained");
            ok(!Boolean.TRUE.equals(get(after,"postEffectIdentityRejected"))&&!Boolean.TRUE.equals(get(after,"readRecoveryRejected")),"identity flags unchanged");
            cases.add("spent_"+e.name);
        }
        for(boolean direct:new boolean[]{false,true}){
            String name=direct?"final_explicit_sampling_constructor":"final_delegating_null_sampling_constructor";
            Object r=request(false),p=construct(service,r,direct);ok(p!=null,"unspent original constructor");
            zero.put(name,snapshot(p));cases.add("counter_zero_"+name);
            r=request(true);String result;
            try{construct(service,r,direct);result="proof_constructed";}
            catch(IllegalStateException denied){
                ok("begin-window retry already consumed".equals(denied.getMessage()),"exact private budget denial");result="spent_rejected";
            }
            spent.put(name,result);
            ok(candidate?"spent_rejected".equals(result):"proof_constructed".equals(result),"actual final constructor behavior");
            cases.add("spent_"+name);
        }
        Map<String,Object> report=new LinkedHashMap<String,Object>();
        report.put("schema","hepta.native-census-successor-budget-host.v1");report.put("all_pass",true);
        report.put("mode",args[0]);report.put("cases",cases.size());report.put("assertions",assertions);report.put("case_names",cases);
        report.put("counter_zero_outcomes",zero);report.put("spent_outcomes",spent);
        report.put("all_five_actual_candidate_entrances_called",true);report.put("both_actual_final_proof_constructors_called",true);
        report.put("baseline_final_proof_gap_reproduced",!candidate);report.put("production_class_override",false);
        report.put("detached_java_carriers",true);report.put("live_owner_positive_scheduling_executed",false);
        report.put("android_handler_callback_executed",false);report.put("phone_execution",false);
        Files.write(Paths.get(args[1]),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(report).toString());
    }
}
