package org.trillionnium.hepta.background;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;

/** Actual production read scheduler and dormant parser. Android system calls
 * are not performed; the complete-dump fixture supplies current read facts. */
public final class MonitorReadHost {
    private static int cases,assertions;
    interface Work {void run()throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    private static Throwable error(Throwable value){while(value instanceof InvocationTargetException)value=((InvocationTargetException)value).getCause();return value;}
    private static void rejects(Work work)throws Exception{
        try{work.run();}catch(Exception failure){Throwable cause=error(failure);
            if(cause instanceof IllegalArgumentException||cause instanceof ProfileTaskPolicy.Refusal){assertions++;return;}
            throw failure;
        }
        throw new AssertionError("unproved or stale read accepted");
    }
    private static final class Port implements PublicRetiredReadSchedule.Source {
        long now=1101,request=5000;boolean retired;int count;long cost=100;
        final ProfileTaskPolicy.MonitorRead monitor=ProfileTaskPolicy.MonitorRead.continuousGeneral(1101,1000,10000,5000,true);
        final List<PublicRetiredReadSchedule.Part> reads=new ArrayList<>();
        Port()throws Exception{}
        public void requireCurrent()throws Exception{monitor.requireFresh(now,10000,request,retired);}
        public String read(PublicRetiredReadSchedule.Part part){reads.add(part);now+=cost;return part.name()+"-actual-"+(++count);}
    }
    private static Object fixture(String name,Class<?>[] types,Object... args)throws Exception{
        Method method=KnownPhysicalPresentationHost.class.getDeclaredMethod(name,types);method.setAccessible(true);
        return method.invoke(null,args);
    }
    private static Object field(Object value,String name)throws Exception{
        Field f=value.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(value);
    }
    private static final class Current implements AutoCloseable {
        final long[] clock={1005};final String raw;
        final PublicDormantRecentRead read;
        Current()throws Exception{
            ProfileTarget target=(ProfileTarget)fixture("target",new Class<?>[0]);
            raw=(String)fixture("recents",new Class<?>[]{boolean.class,int.class},false,100);
            ProfileTaskPolicy.Snapshot global=(ProfileTaskPolicy.Snapshot)fixture("global",new Class<?>[]{boolean.class,int.class,boolean.class},false,100,false);
            BackgroundOwnedSingleTask.Task root=(BackgroundOwnedSingleTask.Task)fixture("root",new Class<?>[]{ProfileInstallation.class},target);
            BackgroundOwnedSingleTask.Task leaf=(BackgroundOwnedSingleTask.Task)fixture("leaf",new Class<?>[]{ProfileInstallation.class},target);
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                read=PublicDormantRecentRead.readPhysical(raw,parsed,target,global,root,leaf,null,7,1000,2600,()->clock[0]);
            }
        }
        PublicOwnGroupPhysicalFence.RecentCensus parse(String text)throws Exception{
            Method method=PublicDormantRecentRead.class.getDeclaredMethod("parseRetainedBracket",String.class);method.setAccessible(true);
            return (PublicOwnGroupPhysicalFence.RecentCensus)method.invoke(read,text);
        }
        public void close(){read.close();}
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("candidate and actual dependency origins required");
        Path candidate=Paths.get(args[0]).toRealPath(),deps=Paths.get(args[1]).toRealPath();
        for(Class<?> c:new Class<?>[]{PublicRetiredReadSchedule.class,PublicDormantRecentRead.class,PublicRetiredForeignObservation.class})
            check(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(candidate),"wrong candidate origin "+c);
        check(Paths.get(ProfileTaskPolicy.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(deps),"deadline policy replaced");
        test("legacy complete read order and independent before/after reads remain",()->{
            Port p=new Port();PublicRetiredReadSchedule.Texts t=PublicRetiredReadSchedule.capture(p,null);
            check(p.reads.equals(Arrays.asList(PublicRetiredReadSchedule.Part.RECENTS,PublicRetiredReadSchedule.Part.ACTIVITIES,
                    PublicRetiredReadSchedule.Part.WINDOW_DISPLAYS,PublicRetiredReadSchedule.Part.WINDOW_DETAILS,PublicRetiredReadSchedule.Part.RECENTS)),"legacy order changed");
            check(t.recentsBefore.equals("RECENTS-actual-1")&&t.recentsAfter.equals("RECENTS-actual-5"),"after sample reused before bytes");
            check(t.activities.equals("ACTIVITIES-actual-2")&&t.windowDetails.equals("WINDOW_DETAILS-actual-4"),"actual result binding changed");
            check(p.monitor.deadline()==2500,"monitor deadline extended");
        });
        test("shared current recents saves one read and fresh activities follows both window reads",()->{
            Port p=new Port();String before=new String("complete-current-dormant-recents");
            PublicRetiredReadSchedule.Texts t=PublicRetiredReadSchedule.capture(p,before);
            check(p.reads.equals(Arrays.asList(PublicRetiredReadSchedule.Part.WINDOW_DISPLAYS,
                    PublicRetiredReadSchedule.Part.WINDOW_DETAILS,PublicRetiredReadSchedule.Part.ACTIVITIES,PublicRetiredReadSchedule.Part.RECENTS)),"shared bracket order changed");
            check(t.recentsBefore==before,"current immutable input copied or replaced");
            check(t.activities.equals("ACTIVITIES-actual-3"),"fresh after activities absent");
            check(t.recentsAfter.equals("RECENTS-actual-4"),"real after recents absent");
            check(p.monitor.deadline()==2500,"fixed previous-check deadline changed");
        });
        test("original deadline aborts in-flight middle without later reads or renewal",()->{
            Port p=new Port();p.cost=700;
            rejects(()->PublicRetiredReadSchedule.capture(p,"current-before"));
            check(p.reads.size()==2,"expired input continued new system reads");
            check(p.monitor.deadline()==2500&&p.now==2501,"deadline or clock renewed");
            Port q=new Port();q.now=2500;
            rejects(()->PublicRetiredReadSchedule.capture(q,"current-before"));check(q.reads.isEmpty(),"stale read started");
        });
        test("current request expiry and retirement still reject despite supplied prefix",()->{
            Port p=new Port();p.request=p.now;
            rejects(()->PublicRetiredReadSchedule.capture(p,"current-before"));check(p.reads.isEmpty(),"expired request sampled");
            Port q=new Port();q.retired=true;
            rejects(()->PublicRetiredReadSchedule.capture(q,"current-before"));check(q.reads.isEmpty(),"retired session sampled");
            rejects(()->PublicRetiredReadSchedule.capture(new Port(),""));
        });
        test("exact bytes reuse only this live read parsed census",()->{
            try(Current c=new Current()){
                Object initial=field(c.read,"initialParsed");check(initial!=null,"original current parse missing");
                check(c.parse(new String(c.raw))==initial,"same original bytes reparsed");
                String changed=c.raw.replace("lastActiveTime=2000","lastActiveTime=2001");
                check(!changed.equals(c.raw),"fixture must change actual bytes");
                Object first=c.parse(changed);check(first!=initial,"changed bytes borrowed original parse");
                check(c.parse(new String(changed))==first,"same last parse not reused");
                check(c.parse(c.raw)==initial,"second text replaced original binding");
                rejects(()->c.parse(c.raw.replace("mFreezeTaskListReordering=false","mFreezeTaskListReordering=unknown")));
            }
        });
        test("same byte content across independent observations is parsed independently",()->{
            try(Current a=new Current();Current b=new Current()){
                check(a.raw.equals(b.raw),"fixture text differs");
                check(a.parse(a.raw)!=b.parse(b.raw),"cross-read parse cache reused old observation");
            }
        });
        test("cached parse still rejects original 1500ms age and wrong thread",()->{
            try(Current c=new Current()){
                c.parse(c.raw);c.clock[0]=2500;rejects(()->c.parse(c.raw));
            }
            try(Current c=new Current()){
                Throwable[] failure={null};Thread t=new Thread(()->{try{c.parse(c.raw);}catch(Throwable e){failure[0]=error(e);}});
                t.start();t.join();check(failure[0] instanceof IllegalArgumentException,"cached parse escaped source thread");
            }
        });
        test("closed current read clears parse references and rejects re-entry",()->{
            Current c=new Current();c.parse(c.raw);c.close();
            check(field(c.read,"initialParsed")==null&&field(c.read,"lastParsed")==null,"closed parse references retained");
            rejects(()->c.parse(c.raw));
        });
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("candidate_origin",candidate.toString()).put("dependency_origin",deps.toString())
                .put("android_calls_executed",false).put("phone_operations",0)
                .put("deadline_policy_unchanged",true));
    }
}
