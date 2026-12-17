package org.trillionnium.hepta.background;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.function.LongSupplier;
import org.json.JSONObject;

/** Runs the actual PublicTaskRead and private prefix against a synthetic
 * framework return. Android field types are loaded; no Android API, Binder,
 * task operation, model or input is called. No production class is replaced. */
public final class MonitorPrefixHost {
    private static int cases,assertions;
    interface Work {void run()throws Exception;}
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{work.run();cases++;System.out.println("PASS "+name);}
    private static Throwable cause(Throwable t){while(t instanceof InvocationTargetException)t=((InvocationTargetException)t).getCause();return t;}
    private static void reject(Work work)throws Exception{
        try{work.run();}catch(Exception failure){Throwable t=cause(failure);
            if(t instanceof IOException||t instanceof IllegalStateException||t instanceof IllegalArgumentException){assertions++;return;}
            throw failure;
        }throw new AssertionError("stale, closed, rebound or replayed prefix accepted");
    }
    public static final class Row {
        public int taskId=5,displayId=0,userId=0,numActivities=0,effectiveUid=10123,parentTaskId=-1;
        public boolean visible=false,isRunning=false,isVisible=false,isFocused=false,isVisibleRequested=false;
        public int[] childTaskIds=new int[0],childTaskUserIds=new int[0];
        public String[] childTaskNames=new String[0];
        public android.graphics.Rect[] childTaskBounds=new android.graphics.Rect[0];
        public Object baseActivity,topActivity,token,baseIntent,realActivity,origActivity;
        public List<Object> launchCookies=Collections.emptyList();
    }
    private static final class Open implements AutoCloseable {
        final long[] now={1100},until={2500};
        final BackgroundTaskOrganizer.PublicTaskRead read;
        Open(boolean share)throws Exception{
            Constructor<BackgroundTaskOrganizer.PublicTaskRead> c=BackgroundTaskOrganizer.PublicTaskRead.class.getDeclaredConstructor(
                    Object.class,long.class,long.class,LongSupplier.class,LongSupplier.class);c.setAccessible(true);
            read=c.newInstance(Collections.singletonList(new Row()),1000L,2500L,(LongSupplier)()->until[0],(LongSupplier)()->now[0]);
            read.snapshot(share);
        }
        BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix claim(long began)throws Exception{
            Method m=BackgroundTaskOrganizer.PublicTaskRead.class.getDeclaredMethod("claimRetiredPrefix",long.class);m.setAccessible(true);
            return (BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix)m.invoke(read,began);
        }
        public void close(){read.close();}
    }
    private static final class Text implements AutoCloseable,PublicRetiredForeignObservation.CurrentParser {
        final AutoCloseable current;final String raw;
        final PublicOwnGroupPhysicalFence.RecentCensus census;
        final PublicRetiredForeignObservation.CurrentParser actualParser;String replacement;
        Text()throws Exception{
            Class<?> c=Class.forName("org.trillionnium.hepta.background.MonitorReadHost$Current");
            Constructor<?> ctor=c.getDeclaredConstructor();ctor.setAccessible(true);Object value=ctor.newInstance();current=(AutoCloseable)value;
            Field r=c.getDeclaredField("raw"),v=c.getDeclaredField("read");r.setAccessible(true);v.setAccessible(true);raw=(String)r.get(value);
            Object read=v.get(value);
            Field f=PublicDormantRecentRead.class.getDeclaredField("census");f.setAccessible(true);census=(PublicOwnGroupPhysicalFence.RecentCensus)f.get(read);
            // Instantiate the actual production anonymous source closure using
            // this already constructed current read; no parser policy is copied.
            Class<?> pc=Class.forName("org.trillionnium.hepta.background.PublicDormantRecentRead$1");
            Constructor<?> make=pc.getDeclaredConstructors()[0];make.setAccessible(true);
            Class<?>[] kinds=make.getParameterTypes();Object[] values=new Object[kinds.length];
            for(int i=0;i<kinds.length;i++){
                if(kinds[i]==PublicDormantRecentRead.class)values[i]=read;
                else if(kinds[i]==PublicOwnGroupPhysicalFence.RecentCensus.class)values[i]=census;
                else throw new AssertionError("unrecognized actual source closure field "+kinds[i]);
            }
            actualParser=(PublicRetiredForeignObservation.CurrentParser)make.newInstance(values);
        }
        public PublicOwnGroupPhysicalFence.RecentCensus parse(String ignored){throw new AssertionError("prefix requested parsing");}
        public String originalRecents(PublicOwnGroupPhysicalFence.RecentCensus actual)throws Exception{
            String bytes=actualParser.originalRecents(actual);return replacement==null?bytes:replacement;
        }
        public void close()throws Exception{current.close();}
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("actual compiled product JAR required");
        for(Class<?> c:new Class<?>[]{BackgroundTaskOrganizer.class,PublicRetiredForeignReader.class,PublicDormantRecentRead.class,
                PublicRetiredReadSchedule.class,ProfileTaskPolicy.class})
            check(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(Paths.get(args[0]).toRealPath()),"product class replaced "+c);
        test("same current Binder rows and source recents are single-claimed",()->{
            try(Open o=new Open(true);Text t=new Text()){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);
                check(p.before.size()==1&&p.before.get(0).root.id==5,"different Binder response projected");
                check(p.consumeCurrentRecents(t,t.census,1000)==t.raw,"different raw recents returned");
                reject(()->p.consumeCurrentRecents(t,t.census,1000));reject(()->o.claim(1000));
                reject(()->o.read.snapshot(true));
            }
        });
        test("legacy snapshot and another read start cannot mint a shared prefix",()->{
            try(Open o=new Open(false)){reject(()->o.claim(1000));}
            try(Open o=new Open(true)){reject(()->o.claim(1001));}
        });
        test("source byte mismatch consumes the ticket and never falls back",()->{
            try(Open o=new Open(true);Text t=new Text()){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);t.replacement=t.raw+"\nchanged";
                reject(()->p.consumeCurrentRecents(t,t.census,1000));t.replacement=null;
                reject(()->p.consumeCurrentRecents(t,t.census,1000));
            }
        });
        test("same-hash other census and a retired source cannot replace current identity",()->{
            try(Open o=new Open(true);Text a=new Text();Text b=new Text()){
                check(a.census!=b.census&&a.census.rawSha256.equals(b.census.rawSha256),"fixture must differ only in current census object");
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);
                reject(()->p.consumeCurrentRecents(a,b.census,1000));
                reject(()->p.consumeCurrentRecents(a,a.census,1000));
            }
            try(Open o=new Open(true);Text a=new Text()){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);a.close();
                reject(()->p.consumeCurrentRecents(a,a.census,1000));
            }
        });
        test("closed and wrong-thread prefixes cannot be used",()->{
            Open o=new Open(true);BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);o.close();reject(p::requireCurrent);
            try(Open other=new Open(true)){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix q=other.claim(1000);Throwable[] e={null};
                Thread thread=new Thread(()->{try{q.requireCurrent();}catch(Throwable t){e[0]=cause(t);}});thread.start();thread.join();
                check(e[0] instanceof IOException,"cross-thread prefix accepted");
            }
        });
        test("deadline can shrink and source extension cannot renew original read",()->{
            try(Open o=new Open(true)){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);o.until[0]=1150;o.now[0]=1150;reject(p::requireCurrent);
            }
            try(Open o=new Open(true)){
                BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix p=o.claim(1000);o.until[0]=5000;o.now[0]=2500;reject(p::requireCurrent);
            }
        });
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("compiled_app",args[0]).put("android_api_or_binder_calls",0).put("phone_operations",0));
    }
}
