package org.trillionnium.hepta.background;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Synthetic complete-dump races against actual compiled production methods.
 * No policy implementation is copied here. These facts do not prove Android
 * support, real windows, a live Binder owner, or permission to operate a phone. */
public final class NewPhysicalTaskHost {
    private static final String PKG="ctrip.android.view", HOME=PKG+"/ctrip.android.view.Home";
    private static final String GEN="10000000-0000-4000-8000-000000000001";
    private static final long START=1000, DEADLINE=2600;
    private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("error",error.toString());
            error.printStackTrace(System.err);}
        cases.add(row);
    }
    private static void refuses(Work work)throws Exception{
        try{work.run();}catch(IllegalArgumentException|ProfileTaskPolicy.Refusal expected){assertions++;return;}
        throw new AssertionError("unproved or stale observation was accepted");
    }
    private static String hash(char c){char[] s=new char[64];Arrays.fill(s,c);return new String(s);}
    private static ProfileTarget target(){return new ProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),
            1010367,PKG,HOME,1779,Collections.singletonMap("base",hash('a')),Collections.singleton(hash('b')));}
    private static BackgroundOwnedSingleTask.Task root(ProfileInstallation t){return new BackgroundOwnedSingleTask.Task(
            200,7,0,-1,0,t.fullUid,1,new Object(),Collections.singletonList(new Object()),null,HOME,HOME,null,null,true,true);}
    private static BackgroundOwnedSingleTask.Task leaf(ProfileInstallation t){return new BackgroundOwnedSingleTask.Task(
            300,7,10,200,t.fullUid,t.fullUid,1,new Object(),Collections.singletonList(new Object()),HOME,HOME,HOME,HOME,null,true,true);}
    private static ProfileTaskPolicy.Root physicalRoot(int id,int display,String pkg,String top)throws Exception{
        return new ProfileTaskPolicy.Root(id,display,0,1,true,pkg+"/"+pkg+".Main",pkg+"/"+pkg+"."+top,
                new int[0],new int[0],new String[0],new int[0][]);
    }
    private static ProfileTaskPolicy.Snapshot global(boolean changed,int focused,boolean omitFocused)throws Exception{
        List<ProfileTaskPolicy.Root> all=new ArrayList<ProfileTaskPolicy.Root>();
        if(!omitFocused||focused!=100)all.add(physicalRoot(100,0,"com.example.reader",changed&&focused==100?"New":"Old"));
        if(!omitFocused||focused!=110)all.add(physicalRoot(110,0,"com.example.chat",changed&&focused==110?"New":"Old"));
        all.add(physicalRoot(101,1,"com.example.cover","Main"));
        all.add(new ProfileTaskPolicy.Root(200,7,0,1,true,HOME,HOME,new int[]{300},new int[]{10},
                new String[]{HOME},new int[][]{{0,0,600,1000}}));
        return new ProfileTaskPolicy.Snapshot(all);
    }
    private static String activity(int id,String token,String pkg,String name){return "ActivityRecord{"+token+" u0 "+pkg+"/."+name+" t"+id+"}";}
    private static String activities(){return "ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n"
            +"Display #0 (activities from top to bottom):\n"
            +"  * Task{aa #100 type=standard A=10111:com.example.reader U=0 visible=true sz=1}\n"
            +"    * Hist #0: "+activity(100,"ab","com.example.reader","Old")+"\n"
            +"  * Task{ea #110 type=standard A=10113:com.example.chat U=0 visible=false sz=1}\n"
            +"    * Hist #0: "+activity(110,"eb","com.example.chat","Old")+"\n"
            +"Display #1 (activities from top to bottom):\n"
            +"  * Task{ba #101 type=standard A=10112:com.example.cover U=0 visible=false sz=1}\n"
            +"    * Hist #0: "+activity(101,"bb","com.example.cover","Main")+"\n"
            +"Display #7 (activities from top to bottom):\n"
            +"  * Task{ca #200 type=undefined U=0 visible=true sz=1}\n"
            +"    * Task{cb #300 type=standard A=1010367:ctrip.android.view U=10 visible=true sz=1}\n"
            +"      * Hist #0: ActivityRecord{cc u10 ctrip.android.view/.Home t300}\n"
            +"\nActivityTaskSupervisor state:\n  SleepTokens=[]\n";}
    private static String windows(boolean changed,int focused){String pkg=focused==100?"com.example.reader":"com.example.chat";
        String token=focused==100?(changed?"ac":"ab"):(changed?"ec":"eb"),name=changed?"New":"Old";
        return "WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
            +"  Display: mDisplayId=0 (ownFocus=false)\n  mCurrentFocus=Window{ad u0 "+pkg+"/"+pkg+"."+name+"}\n"
            +"  mFocusedApp="+activity(focused,token,pkg,name)+"\n  mImeInputTarget=null\n"
            +"  Display: mDisplayId=1 (ownFocus=false)\n  mCurrentFocus=null\n  mFocusedApp=null\n"
            +"  Display: mDisplayId=7 (ownFocus=true)\n  mCurrentFocus=Window{cd u10 "+HOME+"}\n"
            +"  mFocusedApp=ActivityRecord{cc u10 ctrip.android.view/.Home t300}\n";
    }
    private static String row(int index,int id,int user,int uid,int display,int root,String token,String pkg,String base,String top,String records){
        String flag=user==10?"18000000":"10000000";
        return "  * Recent #"+index+": Task{"+token+" #"+id+" type=standard A="+uid+":"+pkg+"}\n"
            +"    userId="+user+" effectiveUid="+uid+" mCallingUid=0\n"
            +"    autoRemoveRecents=true isPersistable=false activityType=1\n"
            +"    affinity="+uid+":"+pkg+"\n"
            +"    intent={flg=0x"+flag+" cmp="+pkg+"/."+base+"}\n"
            +"    taskId="+id+" rootTaskId="+root+"\n    Activities=["+records+"]\n"
            +"    mActivityComponent="+pkg+"/."+top+"\n    lastDisplayId="+display+"\n";
    }
    private static String visible(int index,int id,int user,int display,String pkg,String base){return "  * RecentTaskInfo #"+index+":\n"
            +"    id="+id+" userId="+user+" hasTask=true lastActiveTime=2000\n"
            +"    isExcluded=false supportsSplitScreenMultiWindow=true\n"
            +"    baseIntent=Intent { flg=0x"+(user==10?"18000000":"10000000")+" cmp="+pkg+"/."+base+" }\n"
            +"    lastDisplayId="+display+"\n";}
    private static String recents(boolean changed,int focused){return "ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=ComponentInfo{com.example.recents/.Main}\n"
            +"mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n  Recent tasks:\n"
            +row(0,100,0,10111,0,100,"aa","com.example.reader","Main",changed&&focused==100?"New":"Old",
                activity(100,changed&&focused==100?"ac":"ab","com.example.reader",changed&&focused==100?"New":"Old"))
            +row(1,110,0,10113,0,110,"ea","com.example.chat","Main",changed&&focused==110?"New":"Old",
                activity(110,changed&&focused==110?"ec":"eb","com.example.chat",changed&&focused==110?"New":"Old"))
            +row(2,101,0,10112,1,101,"ba","com.example.cover","Main","Main",activity(101,"bb","com.example.cover","Main"))
            +row(3,300,10,1010367,7,200,"cb",PKG,"Home","Home","ActivityRecord{cc u10 ctrip.android.view/.Home t300}")
            +"  Visible recent tasks (most recent first):\n"
            +visible(0,100,0,0,"com.example.reader","Main")+visible(1,110,0,0,"com.example.chat","Main")
            +visible(2,101,0,1,"com.example.cover","Main")+visible(3,300,10,7,PKG,"Home");}
    private static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> result=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        result.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,2,0,1224,2992));
        result.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,1,0,1080,1272));return result;
    }
    private static Map<Integer,String> invoke(boolean presentation,String a,String w,String r,ProfileTaskPolicy.Snapshot g,
            ProfileTarget t,long[] clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,t,g,root(t),leaf(t),null,7,
                        START,DEADLINE,()->clock[0])){
            return call(presentation,a,w,r,t,current);
        }
    }
    @SuppressWarnings("unchecked")
    private static Map<Integer,String> call(boolean presentation,String a,String w,String r,ProfileTarget t,PublicDormantRecentRead current)throws Exception{
        if(!presentation)return PublicOwnGroupPhysicalFence.captureCurrentHistory(a,w,r,displays(),t,null,current);
        Method method=PublicOwnGroupPhysicalFence.class.getDeclaredMethod("captureCurrentInitializationPresentation",String.class,String.class,
                String.class,Map.class,ProfileInstallation.class,PublicPermissionControllerUi.Bound.class,PublicDormantRecentRead.class);
        method.setAccessible(true);
        try{return (Map<Integer,String>)method.invoke(null,a,w,r,displays(),t,null,current);}
        catch(InvocationTargetException error){if(error.getCause() instanceof Exception)throw (Exception)error.getCause();throw error;}
    }
    private static Map<Integer,String> capture(boolean presentation,boolean changed,int focused)throws Exception{
        return invoke(presentation,activities(),windows(changed,focused),recents(changed,focused),global(changed,focused,false),target(),new long[]{START+5});
    }


    private static final class Data {
        final int id;final boolean mixed;final String a,w,r,pkg="com.example.notes";
        Data(int id){this(id,false);}
        Data(int id,boolean mixed){
            this.id=id;this.mixed=mixed;String task=Integer.toHexString(4096+id),act=Integer.toHexString(8192+id);
            a=activities().replace("Display #1 (activities from top to bottom):\n",
                "  * Task{"+task+" #"+id+" type=standard A=10114:"+pkg+" U=0 visible=true sz=1}\n"
                +"    * Hist #0: "+activity(id,act,pkg,"Main")+"\nDisplay #1 (activities from top to bottom):\n");
            String w0=windows(false,100).replace("com.example.reader",pkg).replace(".Old",".Main")
                .replace("ActivityRecord{ab u0","ActivityRecord{"+act+" u0").replace("t100}","t"+id+"}");
            w=mixed?w0.replace("  mCurrentFocus=null\n  mFocusedApp=null\n",
                "  mCurrentFocus=Window{bd u0 com.example.cover/com.example.cover.New}\n"
                +"  mFocusedApp="+activity(101,"bc","com.example.cover","New")+"\n"):w0;
            String r0=recents(false,100).replace("  Visible recent tasks (most recent first):\n",
                row(4,id,0,10114,0,id,task,pkg,"Main","Main",activity(id,act,pkg,"Main"))
                +"  Visible recent tasks (most recent first):\n")+visible(4,id,0,0,pkg,"Main");
            r=mixed?r0.replace(activity(101,"bb","com.example.cover","Main"),activity(101,"bc","com.example.cover","New"))
                .replace("mActivityComponent=com.example.cover/.Main","mActivityComponent=com.example.cover/.New"):r0;
        }
        ProfileTaskPolicy.Snapshot global()throws Exception{return with(physicalRoot(id,0,pkg,"Main"));}
        ProfileTaskPolicy.Snapshot with(ProfileTaskPolicy.Root root)throws Exception{
            List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root value:NewPhysicalTaskHost.global(false,100,false).roots)
                rows.add(mixed&&value.id==101?physicalRoot(101,1,"com.example.cover","New"):value);
            if(root!=null)rows.add(root);return new ProfileTaskPolicy.Snapshot(rows);
        }
    }
    private static Object field(Object target,String name)throws Exception{
        Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);
    }
    private static void field(Object target,String name,Object value)throws Exception{
        Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);
    }
    private static void refusesWithoutNewType(Work work)throws Exception{
        try{work.run();}catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged wrong){
            throw new AssertionError("unknown or owned change gained physical reread",wrong);
        }catch(IllegalArgumentException|ProfileTaskPolicy.Refusal expected){assertions++;return;}
        throw new AssertionError("unproved observation accepted");
    }
    private static boolean isNew(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged changed)throws Exception{
        return Boolean.TRUE.equals(field(changed,"newPersonalTaskRead"));
    }
    /** Explicit Android ports only: actual production parsers, ownership and
     * bounded-reader methods execute. A synthetic retained owner is seeded by
     * reflection; this is not an Android launch, Binder or input qualification. */
    private static final class Port implements ProfileOwnedTask.Platform {
        final ProfileTarget installed=target();ProfileInstallation actual=installed;
        final List<Object> cookies=new ArrayList<Object>();
        BackgroundOwnedSingleTask.Task root,leaf;
        ProfileTaskPolicy.Snapshot global;
        long clock=START+5;int guards,pauses,effects;Work onPause;
        public ProfileInstallation recheck(boolean ready){return actual;}
        public void guard(){guards++;}
        public long now(){return clock;}
        public Object newCookie(){Object c=new Object();cookies.add(c);return c;}
        public ProfileTaskPolicy.Snapshot snapshot(){return global;}
        public ProfileTaskPolicy.Recents recents(){throw new AssertionError("unexpected history port");}
        public List<BackgroundOwnedSingleTask.Task> roots(){return Collections.singletonList(root);}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            if(token!=root.token)throw new AssertionError("unbound root token read");return Collections.singletonList(leaf);
        }
        public void createRoot(Object c){effects++;throw new AssertionError("HOST attempted root effect");}
        public void bindRoot(Object r,Object c){effects++;throw new AssertionError("HOST attempted bind effect");}
        public void removeLeaf(Object t){effects++;throw new AssertionError("HOST attempted removal effect");}
        public boolean deleteRoot(Object t){effects++;throw new AssertionError("HOST attempted deletion effect");}
        public void pause()throws Exception{pauses++;clock+=20;if(onPause!=null)onPause.run();}
    }
    private static final class Owner {
        final Port port=new Port();final ProfileOwnedTask owner;int reads;
        Owner()throws Exception{
            ProfileOwnedTask.PublicRecentHistory unused=new ProfileOwnedTask.PublicRecentHistory(){
                public void observe(String raw,ProfileInstallation t,BackgroundOwnedSingleTask.Task root,
                        BackgroundOwnedSingleTask.Task leaf,int display,long elapsed){throw new AssertionError("unexpected history effect");}
                public java.util.Set<Integer> observedIds(){throw new AssertionError("unexpected historical permit");}
                public Map<String,Object> evidence(){return Collections.emptyMap();}
            };
            owner=new ProfileOwnedTask(port,port.installed,GEN,"20000000-0000-4000-8000-000000000001",7,unused);
            port.root=new BackgroundOwnedSingleTask.Task(200,7,0,-1,0,port.installed.fullUid,1,new Object(),
                Collections.singletonList(port.cookies.get(0)),null,HOME,HOME,null,null,true,true);
            port.leaf=new BackgroundOwnedSingleTask.Task(300,7,10,200,port.installed.fullUid,port.installed.fullUid,1,new Object(),
                Collections.singletonList(port.cookies.get(1)),HOME,HOME,HOME,HOME,null,true,true);
            for(String name:new String[]{"rootAttempted","prepared","dispatchMarked","startAccepted"})field(owner,name,true);
            field(owner,"root",port.root);field(owner,"leaf",port.leaf);
        }
        Map<Integer,String> read(Data data,boolean alwaysMixed,long deadline)throws Exception{
            int began=reads;
            return owner.readPublicInitializationWithChainRetry(port.installed,7,()->{
                int attempt=reads++-began;port.global=data.global();
                String a=attempt==0||alwaysMixed?activities():data.a;
                return owner.readPublicInitializationAudit(port.installed,7,(g,root,leaf,permission,observed)->{
                    try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(data.r);
                            PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(data.r,parsed,port.installed,g,
                                root,leaf,permission,7,port.clock,deadline,()->port.clock)){
                        return call(true,a,data.w,data.r,port.installed,current);
                    }
                },deadline);
            },deadline);
        }
        Map<Integer,String> knownLegacy(long deadline)throws Exception{
            int began=reads;
            return owner.readPublicInitializationWithChainRetry(port.installed,7,()->{
                boolean changed=reads++==began;port.global=global(changed,100,false);String r=recents(changed,100);
                return owner.readPublicInitializationAudit(port.installed,7,(g,root,leaf,permission,observed)->{
                    try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(r);
                            PublicDormantRecentRead current=PublicDormantRecentRead.readPhysical(r,parsed,port.installed,g,
                                root,leaf,permission,7,port.clock,deadline,()->port.clock)){
                        return call(false,activities(),windows(changed,100),r,port.installed,current);
                    }
                },deadline);
            },deadline);
        }
        @SuppressWarnings("unchecked") Map<String,Object> diagnostics()throws Exception{
            return (Map<String,Object>)field(owner,"initializationFocusReadDiagnostics");
        }
        boolean lifetimeUsed()throws Exception{return Boolean.TRUE.equals(field(owner,"initializationRecentResampleUsed"));}
        void noEffects(){check(port.effects==0,"physical observation caused effect");}
    }
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);Path origin=Paths.get(args[2]).toRealPath();
        Path deps=args.length>3?Paths.get(args[3]).toRealPath():origin;
        Map<String,Object> origins=new LinkedHashMap<String,Object>();
        for(Class<?> cls:new Class<?>[]{PublicOwnGroupPhysicalFence.class,ProfileOwnedTask.class,PublicDormantRecentRead.class,
                ProfileTaskPolicy.class,ProfileTaskFragments.class,ProfileTargetForeground.class,BackgroundOwnedSingleTask.class}){
            Path actual=Paths.get(cls.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            Path expected=cls==PublicOwnGroupPhysicalFence.class||cls==ProfileOwnedTask.class?origin:deps;
            check(actual.equals(expected),"unexpected production origin: "+cls);origins.put(cls.getName(),actual.toString());
        }
        test("settled new unrelated user0 task passes both complete265 entries",()->{
            for(int id:new int[]{120,121}){Data d=new Data(id);
                Map<Integer,String> value=invoke(true,d.a,d.w,d.r,d.global(),target(),new long[]{START+5});
                check(value.size()==2,"new task refused");
                check(value.equals(invoke(false,d.a,d.w,d.r,d.global(),target(),new long[]{START+5})),"settled audit changed");}
        });
        test("strict history entry never gains a new-task exception",()->{
            Data d=new Data(120);refusesWithoutNewType(()->invoke(false,activities(),d.w,d.r,d.global(),target(),new long[]{START+5}));
        });
        test("new task between A and W/R is discarded rather than admitted",()->{
            Data d=new Data(120);
            try{invoke(true,activities(),d.w,d.r,d.global(),target(),new long[]{START+5});throw new AssertionError("mixed sample admitted");}
            catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged changed){
                check(candidate,"265 unexpectedly supplied typed reread");check(isNew(changed),"new task kind missing");
                for(String name:new String[]{"discarded_sample_accepted","serialized_evidence_is_authority","allows_input_or_cleanup"})
                    check(Boolean.FALSE.equals(changed.facts.get(name)),"changed authority: "+name);
                check(Boolean.TRUE.equals(changed.facts.get("all_other_physical_guards_completed")),"partial guards");
            }catch(IllegalArgumentException refused){check(!candidate,"candidate lacks typed discarded read: "+refused);
                check("PHYSICAL_FOCUSED_ACTIVITY_NOT_IN_DISPLAY".equals(refused.getMessage()),refused.toString());}
        });
        test("known-task presentation and old strict refusal remain unchanged",()->{
            check(capture(true,true,100).size()==2,"known presentation refused");
            try{capture(false,true,100);throw new AssertionError("strict known join admitted");}
            catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged changed){
                if(candidate)check(!isNew(changed),"known task gained per-observation budget");
                check(Boolean.FALSE.equals(changed.facts.get("discarded_sample_accepted")),"strict sample admitted");}
        });
        if(candidate){
            test("malformed UID user ancestry affinity and missing current recent membership refuse",()->{
                Data d=new Data(120);String[][] variants={
                    {d.w,d.r.replace("10114","9999")},{d.w,d.r.replace("10114","90000")},
                    {d.w,d.r.replace("10114","10481")},{d.w,d.r.replace("10114","1010367")},
                    {d.w.replace("Window{ad u0","Window{ad u10"),d.r},
                    {d.w,d.r.replace("taskId=120 rootTaskId=120","taskId=120 rootTaskId=100")},
                    {d.w,d.r.replace("affinity=10114:com.example.notes","affinity=10114:com.example.other")},
                    {d.w,d.r.replace("id=120 userId=0 hasTask=true","id=120 userId=0 hasTask=false")},
                    {d.w,d.r.substring(0,d.r.indexOf("  Visible recent tasks"))},
                    {d.w,d.r.replace("mActivityComponent=com.example.notes/.Main","mActivityComponent=com.example.notes/.Other")},
                    {d.w.replace("com.example.notes","com.example.other"),d.r},
                    {d.w,d.r.replace("id=120 userId=0","id=120 userId=10")}
                };
                for(int vi=0;vi<variants.length;vi++){String[] q=variants[vi];try{refusesWithoutNewType(()->invoke(true,activities(),q[0],q[1],d.global(),target(),new long[]{START+5}));}catch(AssertionError e){throw new AssertionError("mutation index "+vi,e);}}
            });
            test("new task root and activity token aliases never gain reread",()->{
                Data d=new Data(120);String task=Integer.toHexString(4096+120),act=Integer.toHexString(8192+120);
                for(String alias:new String[]{"aa","ca","cb"})
                    refusesWithoutNewType(()->invoke(true,activities(),d.w,d.r.replace("Task{"+task+" #120","Task{"+alias+" #120"),d.global(),target(),new long[]{START+5}));
                for(String alias:new String[]{"ab","bb","cc"})
                    refusesWithoutNewType(()->invoke(true,activities(),d.w.replace("ActivityRecord{"+act,"ActivityRecord{"+alias),
                        d.r.replace("ActivityRecord{"+act,"ActivityRecord{"+alias),d.global(),target(),new long[]{START+5}));
            });
            test("current global user display base top visibility and count must fully agree",()->{
                Data d=new Data(120);List<ProfileTaskPolicy.Root> variants=new ArrayList<ProfileTaskPolicy.Root>();
                variants.add(null);
                variants.add(new ProfileTaskPolicy.Root(120,7,0,1,true,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Main",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,10,1,true,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Main",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,0,1,false,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Main",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,0,2,true,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Main",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,0,1,true,d.pkg+"/"+d.pkg+".Other",d.pkg+"/"+d.pkg+".Main",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,0,1,true,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Other",new int[0],new int[0],new String[0],new int[0][]));
                variants.add(new ProfileTaskPolicy.Root(120,0,0,1,true,d.pkg+"/"+d.pkg+".Main",d.pkg+"/"+d.pkg+".Main",new int[]{121},new int[]{0},new String[]{d.pkg+"/"+d.pkg+".Main"},new int[][]{{0,0,200,400}}));
                for(ProfileTaskPolicy.Root q:variants)refusesWithoutNewType(()->invoke(true,activities(),d.w,d.r,d.with(q),target(),new long[]{START+5}));
            });
            test("other physical guards still finish before a new-task typed signal",()->{
                Data d=new Data(120);
                refusesWithoutNewType(()->invoke(true,activities(),d.w.replace("mImeInputTarget=null","mImeInputTarget=Window{cc u10 "+HOME+"}"),d.r,d.global(),target(),new long[]{START+5}));
                refusesWithoutNewType(()->invoke(true,activities(),d.w.replace("Display: mDisplayId=1","Display: mDisplayId=0"),d.r,d.global(),target(),new long[]{START+5}));
                refusesWithoutNewType(()->invoke(true,activities().replace("Task{cb #300","Task{cb #120"),d.w,d.r,d.global(),target(),new long[]{START+5}));
                refusesWithoutNewType(()->invoke(true,activities(),d.w,d.r,d.global(),target(),new long[]{START+1500}));
            });
            test("one complete replacement succeeds inside original deadline without lifetime consumption",()->{
                Data d=new Data(120);Owner o=new Owner();Map<Integer,String> value=o.read(d,false,DEADLINE);
                check(value.equals(invoke(true,d.a,d.w,d.r,d.global(),target(),new long[]{START+5})),"old sample reused");
                check(o.reads==2&&o.port.pauses==1,"replacement count");check(!o.lifetimeUsed(),"consumed owned/history budget");
                Map<String,Object> diag=o.diagnostics();check(Boolean.TRUE.equals(diag.get("replacement_complete")),"replacement not recorded");
                check(Long.valueOf(DEADLINE).equals(diag.get("original_deadline_elapsed_ms")),"deadline replaced");
                check(Boolean.FALSE.equals(diag.get("discarded_sample_accepted")),"discard admitted");
                check(field(o.owner,"initializationFocusRetry")==null,"retry binding leaked");o.noEffects();
            });
            test("separate new main App observations each have one fresh bounded replacement",()->{
                Owner o=new Owner();o.read(new Data(120),false,DEADLINE);o.port.clock+=80;
                long second=DEADLINE+100;o.read(new Data(121),false,second);
                check(o.reads==4&&o.port.pauses==2,"second physical transition permanently blocked");
                check(!o.lifetimeUsed(),"lifetime changed across observations");
                check(Long.valueOf(second).equals(o.diagnostics().get("original_deadline_elapsed_ms")),"diagnostics kept old request deadline");
                check(Long.valueOf(o.port.clock-20).equals(o.diagnostics().get("first_observed_elapsed_ms")),"diagnostics kept old observation");o.noEffects();
            });
            test("new-root plus already-allowed known presentation remains normal-only",()->{
                Data d=new Data(120,true);Owner o=new Owner();
                Map<Integer,String> value=o.read(d,false,DEADLINE);
                check(value.equals(invoke(true,d.a,d.w,d.r,d.global(),target(),new long[]{START+5})),"mixed replacement audit changed");
                check(o.reads==2&&o.port.pauses==1&&!o.lifetimeUsed(),"normal known presentation consumed legacy budget");
                refusesWithoutNewType(()->invoke(false,activities(),d.w,d.r,d.global(),target(),new long[]{START+5}));
                o.noEffects();
            });
            test("spent owned-history budget cannot be reset or extended by physical reread",()->{
                Owner o=new Owner();field(o.owner,"initializationRecentResampleUsed",true);
                o.read(new Data(120),false,DEADLINE);check(o.lifetimeUsed(),"history budget reset");check(o.reads==2,"physical replacement missing");o.noEffects();
            });
            test("continuous focus churn refuses after exactly two complete reads",()->{
                Owner o=new Owner();
                try{o.read(new Data(120),true,DEADLINE);throw new AssertionError("churn admitted");}
                catch(PublicOwnGroupPhysicalFence.PhysicalFocusReadChanged changed){check(isNew(changed),"wrong churn refusal");}
                check(o.reads==2&&o.port.pauses==1,"unbounded or recursive replacement");check(!o.lifetimeUsed(),"history budget spent");
                check(Boolean.FALSE.equals(o.diagnostics().get("replacement_complete")),"failure marked complete");
                check(field(o.owner,"initializationFocusRetry")==null,"failed retry binding leaked");o.noEffects();
            });
            test("original deadline expiration prevents replacement and never renews time",()->{
                Owner o=new Owner();o.port.onPause=()->o.port.clock=DEADLINE;
                refuses(()->o.read(new Data(120),false,DEADLINE));check(o.reads==1&&o.port.pauses==1,"expired replacement executed");
                check(Long.valueOf(DEADLINE).equals(o.diagnostics().get("original_deadline_elapsed_ms")),"deadline changed");
                check(field(o.owner,"initializationFocusRetry")==null,"expired retry binding leaked");o.noEffects();
            });
            test("owned root leaf UID display installation and retirement changes remain fatal",()->{
                for(int variant=0;variant<7;variant++){
                    Owner o=new Owner();final int v=variant;o.port.onPause=()->{
                        BackgroundOwnedSingleTask.Task r=o.port.root,l=o.port.leaf;
                        if(v==0)o.port.root=new BackgroundOwnedSingleTask.Task(r.id,r.display,r.user,r.parent,r.uid,r.topUid,r.activities,new Object(),r.cookies,r.intentComponent,r.base,r.top,r.real,r.orig,r.running,r.visible);
                        if(v==1)o.port.leaf=new BackgroundOwnedSingleTask.Task(l.id,l.display,l.user,l.parent,l.uid,l.topUid,l.activities,new Object(),l.cookies,l.intentComponent,l.base,l.top,l.real,l.orig,l.running,l.visible);
                        if(v==2)o.port.leaf=new BackgroundOwnedSingleTask.Task(l.id,l.display,l.user,l.parent,l.uid+1,l.topUid,l.activities,l.token,l.cookies,l.intentComponent,l.base,l.top,l.real,l.orig,l.running,l.visible);
                        if(v==3)o.port.leaf=new BackgroundOwnedSingleTask.Task(l.id,0,l.user,l.parent,l.uid,l.topUid,l.activities,l.token,l.cookies,l.intentComponent,l.base,l.top,l.real,l.orig,l.running,l.visible);
                        if(v==4)o.port.actual=new ProfileTarget(o.port.installed.profile,1010367,PKG,HOME,1780,Collections.singletonMap("base",hash('a')),Collections.singleton(hash('b')));
                        if(v==5)field(o.owner,"retiring",true);
                        if(v==6)field(o.owner,"identityUnknown",true);
                    };
                    refusesWithoutNewType(()->o.read(new Data(120),false,DEADLINE));
                    check(o.reads<=2&&o.port.pauses==1,"unsafe change reread again");
                    check(Boolean.FALSE.equals(o.diagnostics().get("replacement_complete")),"unsafe replacement admitted");o.noEffects();
                }
            });
            test("legacy known-task strict reread retains original lifetime budget",()->{
                Owner o=new Owner();check(o.knownLegacy(DEADLINE).size()==2,"legacy replacement failed");
                check(o.lifetimeUsed()&&o.reads==2&&o.port.pauses==1,"legacy budget changed");
                refuses(()->o.knownLegacy(DEADLINE));check(o.reads==3&&o.port.pauses==1,"legacy got second lifetime replacement");o.noEffects();
                Owner mixed=new Owner();mixed.read(new Data(120),false,DEADLINE);mixed.port.clock+=80;
                long observed=mixed.port.clock;long later=DEADLINE+100;mixed.knownLegacy(later);
                check(Boolean.FALSE.equals(mixed.diagnostics().get("new_personal_task_observation_reread")),"legacy diagnostic kept physical domain");
                check(Long.valueOf(observed).equals(mixed.diagnostics().get("first_observed_elapsed_ms")),"legacy diagnostic kept physical observation");
                check(Long.valueOf(later).equals(mixed.diagnostics().get("original_deadline_elapsed_ms")),"legacy diagnostic kept physical deadline");mixed.noEffects();
            });
        }
        boolean ok=true;for(Map<String,Object> row:cases)ok&=Boolean.TRUE.equals(row.get("passed"));
        Map<String,Object> result=new LinkedHashMap<String,Object>();
        result.put("schema","hepta.new-personal-root-read.host.v1");result.put("passed",ok);result.put("cases",cases);
        result.put("case_count",cases.size());result.put("assertions",assertions);result.put("production_class_origins",origins);
        result.put("phone_operations",0);result.put("actual_android_binder_executed",false);result.put("production_policy_stubs",false);
        result.put("synthetic_platform_ports",true);result.put("synthetic_retained_owner_seeded_by_reflection",true);
        String output=new JSONObject(result).toString(2)+"\n";Files.write(Paths.get(args[1]),output.getBytes(StandardCharsets.UTF_8));
        System.out.println(output);if(!ok)System.exit(1);
    }
}
