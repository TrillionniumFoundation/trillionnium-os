package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.WindowOwnership;

/** Real production state/proof classes, synthetic identities, no Android service stubs. */
public final class ReadonlySameRootWaitHost {
    static final String GEN="11111111-1111-1111-1111-111111111111";
    static final String TOKEN="22222222-2222-2222-2222-222222222222";
    static final String PROOF="33333333-3333-3333-3333-333333333333";
    static final String OTHER="44444444-4444-4444-4444-444444444444";
    static final ExplicitReadOnlyObservation.WindowTuple T=new ExplicitReadOnlyObservation.WindowTuple(41,71,81);
    static int checks; static final JSONArray cases=new JSONArray(); static Method waiter;
    interface Test { void run() throws Exception; }
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Test t)throws Exception{int before=checks;t.run();cases.put(new JSONObject().put("name",name).put("passed",true).put("checks",checks-before));}
    static void rejects(String code,Test t)throws Exception{
        try{t.run();}catch(Exception e){check(e.getMessage()!=null&&e.getMessage().contains(code),"wrong rejection: "+e);return;}
        throw new AssertionError("accepted invalid case: "+code);
    }
    static ExplicitProfileTarget target(String hash){return new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),
        1010123,"com.example.readonlytest","com.example.readonlytest/com.example.readonlytest.MainActivity",1,
        Collections.singletonMap("base",hash),Collections.singleton("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"));}
    static ExplicitProfileTarget target(){return target("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");}
    static WindowOwnership proof(ExplicitProfileTarget t,String gen,String token,int parent,long at,long expiry){
        return new WindowOwnership(t,gen,41,81,71,parent,token,PROOF,10,10,1010123,at,expiry);
    }
    static WindowOwnership proof(){return proof(target(),GEN,TOKEN,72,1100,8100);}
    static ExplicitReadOnlyObservation.ReadRounds first(long deadline,WindowOwnership p)throws Exception{
        ExplicitReadOnlyObservation.ReadRounds r=new ExplicitReadOnlyObservation.ReadRounds(1000,deadline,1100);
        r.begin(1100);r.first(T,p,1120);return r;
    }
    static void rejectRoot(ExplicitReadOnlyObservation.ReadRounds r,WindowOwnership p)throws Exception{
        Class<?> missing=Class.forName("org.trillionnium.hepta.local.ExplicitReadOnlyObservation$RootMissing");
        Constructor<?> a=missing.getDeclaredConstructor(boolean.class,int.class,int.class,ExplicitReadOnlyObservation.WindowTuple.class);a.setAccessible(true);
        Object m=a.newInstance(false,41,1,T);
        Class<?> failed=Class.forName("org.trillionnium.hepta.local.ExplicitReadOnlyObservation$BeforeCaptureRootMissing");
        Constructor<?> b=failed.getDeclaredConstructor(int.class,ExplicitReadOnlyObservation.WindowTuple.class,missing,WindowOwnership.class);b.setAccessible(true);
        Object f=b.newInstance(1,T,m,p);Method method=r.getClass().getDeclaredMethod("rejectedRoot",failed,long.class);method.setAccessible(true);
        call(method,r,f,1150L);
    }
    static Object call(Method m,Object receiver,Object... args)throws Exception{
        try{return m.invoke(receiver,args);}catch(InvocationTargetException e){Throwable x=e.getCause();if(x instanceof Exception)throw (Exception)x;if(x instanceof Error)throw (Error)x;throw e;}
    }
    static ExplicitReadOnlyObservation.ReadRounds second(long deadline,WindowOwnership p)throws Exception{
        ExplicitReadOnlyObservation.ReadRounds r=first(deadline,p);rejectRoot(r,p);r.begin(1200);return r;
    }
    static ExplicitReadOnlyObservation.ReadRounds second()throws Exception{return second(10000,proof());}
    static boolean waitRoot(ExplicitReadOnlyObservation.ReadRounds r,boolean initial,ExplicitReadOnlyObservation.WindowTuple t,long now)throws Exception{
        return (Boolean)call(waiter,r,initial,t,now);
    }
    static void restored(ExplicitReadOnlyObservation.ReadRounds r,WindowOwnership p)throws Exception{r.first(T,p,1600);r.complete(1700);check(r.finished&&r.round==2,"fresh second round completion");}
    static String origin(Class<?> c)throws Exception{return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
    public static void main(String[] args)throws Exception{
        if(args.length!=4)throw new IllegalArgumentException("mode production-path parent-jar output-json");
        boolean candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("mode");
        String production=Paths.get(args[1]).toRealPath().toString(),parent=Paths.get(args[2]).toRealPath().toString();
        JSONObject origins=new JSONObject();
        for(Class<?> c:new Class<?>[]{ExplicitReadOnlyObservation.class,ExplicitReadOnlyObservation.ReadRounds.class,ExplicitReadOnlyObservation.WindowTuple.class}){
            String source=origin(c);check(source.equals(production),"production CodeSource "+c.getName());origins.put(c.getName(),source);
        }
        for(Class<?> c:new Class<?>[]{ProfileIdentity.class,ExplicitProfileTarget.class,WindowOwnership.class}){
            String source=origin(c);check(source.equals(parent),"parent CodeSource "+c.getName());origins.put(c.getName(),source);
        }
        test("unchanged first round success",()->{ExplicitReadOnlyObservation.ReadRounds r=first(10000,proof());r.complete(1300);check(r.finished&&r.round==1,"original success");});
        test("unchanged admitted second round fresh proof",()->restored(second(),proof(target(),GEN,TOKEN,72,1500,8500)));
        test("unchanged two round maximum",()->rejects("ROUND_LIMIT",()->second().begin(1300)));
        test("unchanged changed installation refusal",()->rejects("RETAINED_TASK_CHANGED",()->restored(second(),proof(target("cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc"),GEN,TOKEN,72,1500,8500))));
        if(candidate){
            waiter=ExplicitReadOnlyObservation.ReadRounds.class.getDeclaredMethod("waitForSameWindowRoot",boolean.class,ExplicitReadOnlyObservation.WindowTuple.class,long.class);waiter.setAccessible(true);
            test("same retained root may settle before fresh full read",()->{ExplicitReadOnlyObservation.ReadRounds r=second();check(waitRoot(r,true,T,1300),"poll1");check(waitRoot(r,true,T,1400),"poll2");restored(r,proof(target(),GEN,TOKEN,72,1500,8500));});
            test("first round missing root is not admitted",()->{ExplicitReadOnlyObservation.ReadRounds r=new ExplicitReadOnlyObservation.ReadRounds(1000,10000,1100);r.begin(1100);check(!waitRoot(r,true,T,1200),"first root");});
            test("noninitial root missing is not admitted",()->check(!waitRoot(second(),false,T,1300),"noninitial"));
            test("pending restart needs original begin",()->{ExplicitReadOnlyObservation.ReadRounds r=first(10000,proof());rejectRoot(r,proof());check(!waitRoot(r,true,T,1170),"begin missing");});
            test("different window refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,new ExplicitReadOnlyObservation.WindowTuple(41,71,82),1300)));
            test("different task refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,new ExplicitReadOnlyObservation.WindowTuple(41,72,81),1300)));
            test("different display refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,new ExplicitReadOnlyObservation.WindowTuple(42,71,81),1300)));
            test("physical display refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,new ExplicitReadOnlyObservation.WindowTuple(0,71,81),1300)));
            test("unknown task refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,new ExplicitReadOnlyObservation.WindowTuple(41,-1,81),1300)));
            test("missing tuple refused",()->rejects("ONLY_SAME_WINDOW",()->waitRoot(second(),true,null,1300)));
            test("last millisecond inside original initial deadline",()->check(waitRoot(second(),true,T,5099),"original bound"));
            test("exact initial deadline refused",()->rejects("INITIAL_WINDOW_DEADLINE",()->waitRoot(second(),true,T,5100)));
            test("shorter original total deadline retained",()->rejects("ROUND_CLOCK_OR_DEADLINE",()->waitRoot(second(1300,proof()),true,T,1300)));
            test("clock rollback refused",()->rejects("ROUND_CLOCK_OR_DEADLINE",()->waitRoot(second(),true,T,1199)));
            test("polling cannot renew original deadline",()->{ExplicitReadOnlyObservation.ReadRounds r=second();for(long t=1300;t<5100;t+=100)check(waitRoot(r,true,T,t),"poll");rejects("INITIAL_WINDOW_DEADLINE",()->waitRoot(r,true,T,5100));});
            test("original broker proof expiration refused",()->rejects("RESTART_PROOF_STALE_OR_DIFFERENT",()->waitRoot(second(10000,proof(target(),GEN,TOKEN,72,1100,1400)),true,T,1400)));
            test("other existing window-change restart not generalized",()->{ExplicitReadOnlyObservation.ReadRounds r=first(10000,proof());r.rejected(new ExplicitReadOnlyObservation.WindowChanged(1,"before_capture",T,new ExplicitReadOnlyObservation.WindowTuple(41,71,82),proof()),1150);r.begin(1200);check(!waitRoot(r,true,T,1300),"other restart");});
            test("fresh ownership phase cannot wait again",()->{ExplicitReadOnlyObservation.ReadRounds r=second();r.first(T,proof(target(),GEN,TOKEN,72,1300,8300),1400);check(!waitRoot(r,true,T,1500),"wrong phase");});
            test("completed read cannot wait",()->{ExplicitReadOnlyObservation.ReadRounds r=second();restored(r,proof(target(),GEN,TOKEN,72,1500,8500));rejects("ROUND_CLOCK_OR_DEADLINE",()->waitRoot(r,true,T,1800));});
            test("restored generation still checked",()->rejects("RETAINED_TASK_CHANGED",()->restored(second(),proof(target(),OTHER,TOKEN,72,1500,8500))));
            test("restored token still checked",()->rejects("RETAINED_TASK_CHANGED",()->restored(second(),proof(target(),GEN,OTHER,72,1500,8500))));
            test("restored parent still checked",()->rejects("RETAINED_TASK_CHANGED",()->restored(second(),proof(target(),GEN,TOKEN,73,1500,8500))));
            test("fresh proof cannot move backwards",()->rejects("PROOF_CLOCK_CHANGED",()->restored(second(),proof(target(),GEN,TOKEN,72,1050,8050))));
            test("proof remains evidence without action authority",()->{WindowOwnership p=proof();WindowOwnership decoded=WindowOwnership.fromWire(p.wire(),target());check(p.sha256.equals(decoded.sha256),"canonical proof");check(Boolean.FALSE.equals(decoded.evidence().get("grants_action_authority")),"no input");check(Boolean.FALSE.equals(decoded.evidence().get("serialized_token_is_authority")),"no token authority");});
        }
        JSONObject out=new JSONObject().put("schema","hepta.explicit-readonly-same-root-wait-host.v1").put("mode",args[0]).put("passed",true)
            .put("case_count",cases.length()).put("checks",checks).put("cases",cases).put("production_code_sources",origins)
            .put("production_overlay",candidate&&!production.equals(parent)).put("production_stubs",false).put("android_runtime_executed",false)
            .put("phone_commands",0).put("live_root_restoration_verified",false).put("business_pass",false);
        Files.write(Paths.get(args[3]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",true).put("cases",cases.length()).put("checks",checks).put("mode",args[0]));
    }
}
