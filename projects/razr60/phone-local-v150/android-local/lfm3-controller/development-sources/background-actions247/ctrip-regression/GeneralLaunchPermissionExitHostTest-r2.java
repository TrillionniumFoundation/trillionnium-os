package org.trillionnium.hepta.background;

import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** HOST-only authored framework ports. Actual 246 broker trace supplies the
 * before/after shape; TaskInfo Binder/cookie objects and clock are synthetic.
 * No production fields, constructors or ownership capabilities are reflected. */
public final class GeneralLaunchPermissionExitHostTest {
    static final String HOME="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity";
    static final String GEN=ProfileBrokerHostTest.GEN,REQUEST=ProfileBrokerHostTest.REQUEST;
    static final String SPLASH=ProfileBrokerHostTest.SPLASH;
    static int assertions;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work{void run()throws Exception;}
    static void yes(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static Exception refuses(Work w)throws Exception{
        try{w.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");
    }
    static BrokerProtocol.Config config(ProfileTarget target,boolean general)throws Exception{
        long created=900,ttl=GeneralAppContract.TTL_MS,expires=created+ttl;
        PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope("00000000000000000000000000000001",
                ProfileBrokerHostTest.repeat('c'),GEN,10481,target,created,expires,1);
        List<String> args=new ArrayList<String>(Arrays.asList("--socket","hepta-bg-"+GEN,"--owner-uid","10481",
                "--generation",GEN,"--allowed-packages",target.packageName,"--ttl-ms",String.valueOf(ttl),
                "--expires-elapsed-ms",String.valueOf(expires),"--profile-target",target.wire(),
                "--public-own-group-scope",scope.wire(),"--retained-cleanup-token-sha256",ProfileBrokerHostTest.repeat('d')));
        if(general){args.add("--general-app-lease-v1");args.add(GeneralAppTarget.known(target).wire());}
        return BrokerProtocol.Config.parse(args.toArray(new String[0]));
    }
    static BackgroundOwnedSingleTask.Task copy(BackgroundOwnedSingleTask.Task t,String fault){
        List<Object> cookies=t.cookies;
        if("cookie_remove".equals(fault))cookies=Collections.emptyList();
        if("cookie_replace".equals(fault))cookies=Collections.singletonList(new Object());
        if("cookie_add".equals(fault)){cookies=new ArrayList<Object>(cookies);cookies.add(new Object());}
        return new BackgroundOwnedSingleTask.Task("id".equals(fault)?t.id+1:t.id,
                "display".equals(fault)?8:t.display,"user".equals(fault)?t.user+1:t.user,
                "parent".equals(fault)?999:t.parent,"uid".equals(fault)?1010368:t.uid,
                "top_uid".equals(fault)?1010368:t.topUid,"count".equals(fault)?3:t.activities,
                "binder".equals(fault)?new Object():t.token,cookies,
                "intent".equals(fault)?HOME:t.intentComponent,
                "base".equals(fault)?SPLASH:t.base,
                "top".equals(fault)?SPLASH:t.top,
                "real".equals(fault)?HOME:t.real,
                "orig".equals(fault)?SPLASH:t.orig,
                !"not_running".equals(fault)&&t.running,!"not_visible".equals(fault)&&t.visible);
    }
    static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final PublicProfileRecentHistory.Baseline history;final ProfileOwnedTask owner;final BrokerProtocol.Config config;
        boolean permission,exited,transition=true,copyBefore,opaqueFailure,historyFailure,cancelAfterPause,expireAfterPause;
        boolean persistentAfterPause,wrongInitialCookie;String afterRootFault="",afterLeafFault="",freshLeafFault="",initialFault="";
        long deadline=9000,transitionCost;int snapshots,rootsRead,childrenRead,permissionReads,pauses,rawReads,rechecks,guards;
        ProfilePermissionTransient.ReadChanged actualChanged;
        Rig()throws Exception{
            android.os.SystemClock.clock=()->f.now;
            history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(raw(),f.actual),f.now);
            owner=new ProfileOwnedTask(this,f.actual,GEN,REQUEST,7,history);
            owner.prepare();owner.beforeDispatch();f.launch();owner.accepted(0);
            config=config(f.actual,true);permission=true;reset();
        }
        void reset(){snapshots=rootsRead=childrenRead=permissionReads=pauses=rawReads=rechecks=guards=0;}
        String raw(){return (f.recentsApp?FinishingRecentHostTest.recent("clean"):FinishingRecentHostTest.absent())
                .replace(ProfileBrokerHostTest.HOME,HOME);}
        BackgroundOwnedSingleTask.Task row(boolean root){
            if(root&&!f.app)return f.rootRow();
            BackgroundOwnedSingleTask.Task t=root?f.rootRow():f.leafRow();
            List<Object> cookies=root
                    ?permission?Arrays.asList(f.rootCookie,f.launchCookie):Collections.singletonList(f.rootCookie)
                    :exited?Collections.emptyList():Collections.singletonList(f.launchCookie);
            if(!root&&wrongInitialCookie)cookies=Collections.emptyList();
            BackgroundOwnedSingleTask.Task value=new BackgroundOwnedSingleTask.Task(t.id,t.display,t.user,t.parent,t.uid,
                    permission?1010335:1010367,permission?2:1,t.token,cookies,t.intentComponent,HOME,
                    permission?ProfilePermissionTransient.COMPONENT:HOME,t.real,t.orig,true,true);
            if(permission&&!initialFault.isEmpty()&&!root)value=copy(value,initialFault);
            if(exited&&!root&&!freshLeafFault.isEmpty())value=copy(value,freshLeafFault);
            return value;
        }
        public ProfileTarget recheck(boolean ready)throws Exception{rechecks++;return f.recheck(ready);}
        public void guard()throws Exception{guards++;f.guard();}
        public long now(){return f.now;}public Object newCookie(){return f.newCookie();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            snapshots++;List<ProfileTaskPolicy.Root> list=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root r:f.snapshot().roots){
                if(r.id==200&&f.app){BackgroundOwnedSingleTask.Task t=row(true);
                    list.add(new ProfileTaskPolicy.Root(r.id,7,0,t.activities,true,HOME,t.top,
                            new int[]{300},new int[]{10},new String[]{t.top},new int[][]{{0,0,1080,2400}}));
                }else list.add(r);
            }
            String cover="com.example.cover/com.example.cover.Main";
            list.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},
                    new String[]{cover},new int[][]{{0,0,1080,1272}}));
            return new ProfileTaskPolicy.Snapshot(list);
        }
        public ProfileTaskPolicy.Snapshot retirementOwnershipSnapshot()throws Exception{return snapshot();}
        public ProfileTaskPolicy.Recents recents(){throw new AssertionError("NO_PRIVATE_RECENTS");}
        public String publicRecentsDump()throws Exception{rawReads++;if(historyFailure)throw new java.io.IOException("AUTHORED_RECENTS_READ_FAILURE");return raw();}
        public long publicHistoryDeadline(){return deadline;}
        public List<BackgroundOwnedSingleTask.Task> roots(){rootsRead++;return f.root?Collections.singletonList(row(true)):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            childrenRead++;yes(token==f.rootToken,"original root Binder selected");
            return f.app?Collections.singletonList(row(false)):Collections.emptyList();
        }
        public void createRoot(Object c){f.createRoot(c);}public void bindRoot(Object t,Object c){f.bindRoot(t,c);}
        public void removeLeaf(Object t)throws Exception{f.removeLeaf(t);}public boolean deleteRoot(Object t)throws Exception{return f.deleteRoot(t);}
        public void pause()throws Exception{
            pauses++;f.pause();
            if(cancelAfterPause)f.cancel=true;if(expireAfterPause)f.now=deadline;
            if(persistentAfterPause){permission=true;exited=false;}
        }
        public ProfilePermissionTransient.Proof permissionTransient(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
            permissionReads++;
            if(opaqueFailure)throw new ProfileTaskPolicy.Refusal("PROFILE_PERMISSION_SYSTEM_IDENTITY_UNPROVEN");
            yes(transition,"only original permission read may transition");transition=false;
            // Explicit authored IO. Production requireCookieExitRead constructs
            // its own private typed signal from the passed live before objects.
            permission=false;exited=true;f.now+=transitionCost;
            BackgroundOwnedSingleTask.Task a=copy(row(true),afterRootFault),b=copy(row(false),afterLeafFault);
            try{
                ProfilePermissionTransient.requireCookieExitRead(f.actual,copyBefore?copy(root,""):root,
                        copyBefore?copy(leaf,""):leaf,a,b);
            }catch(ProfilePermissionTransient.ReadChanged changed){actualChanged=changed;throw changed;}
            throw new AssertionError("transition returned a permission proof");
        }
        boolean read(boolean candidate)throws Exception{
            if(!candidate)return owner.observe();
            return readConfig(config,deadline);
        }
        boolean readConfig(BrokerProtocol.Config c,long d)throws Exception{
            try{return (Boolean)ProfileOwnedTask.class.getMethod("observeGeneralLaunch",BrokerProtocol.Config.class,long.class).invoke(owner,c,d);}
            catch(InvocationTargetException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw(Exception)cause;throw new AssertionError(cause);}
        }
        boolean bound(){return owner.evidence().get("leaf_task_id")!=null;}
        void noTaskEffects(){yes(f.mutations.equals(Arrays.asList("create","bind")),"no task effect from read");}
        void retire()throws Exception{
            cancelAfterPause=expireAfterPause=false;historyFailure=false;deadline=f.now+4900;
            owner.retire(deadline);
            yes(owner.cleanupKnown()&&!f.root&&!f.app&&!f.recentsApp,"existing retirement completes exact original resources");
            yes(f.mutations.equals(Arrays.asList("create","bind","remove_leaf","delete_root")),"each original task effect exactly once");
        }
        Map<String,Object> report(String name,String refusal){
            Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);r.put("refusal",refusal);
            r.put("bound_original_leaf",bound());r.put("snapshots",snapshots);r.put("root_reads",rootsRead);r.put("child_reads",childrenRead);
            r.put("permission_reads",permissionReads);r.put("replacement_pauses",pauses);r.put("raw_recents_reads",rawReads);
            r.put("task_effects",new ArrayList<String>(f.mutations));r.put("elapsed_ms",f.now);return r;
        }
    }
    static void realFailure(String p)throws Exception{
        JSONObject t=null;for(String line:Files.readAllLines(Paths.get(p),StandardCharsets.UTF_8))
            if(line.startsWith("{")){JSONObject j=new JSONObject(line);if(j.has("profile_permission_first_read_mismatch")){t=j;break;}}
        yes(t!=null,"exact saved real broker failure");
        JSONObject m=t.getJSONObject("profile_permission_first_read_mismatch"),l=m.getJSONObject("leaf"),r=m.getJSONObject("root");
        yes("after_activity_dump".equals(m.getString("phase")),"real transition occurs across permission dump");
        yes(l.getJSONObject("before").getInt("cookie_count")==1&&l.getJSONObject("after").getInt("cookie_count")==0
                &&r.getJSONObject("before").getInt("cookie_count")==2&&r.getJSONObject("after").getInt("cookie_count")==1,"actual cookie delta");
        yes(l.getJSONObject("before").getInt("top_activity_info_uid")==1010335
                &&l.getJSONObject("after").getInt("top_activity_info_uid")==1010367
                &&HOME.equals(l.getJSONObject("after").getString("top")),"actual permission-to-target top identity");
        yes(l.getJSONObject("equal_fields").getBoolean("actual_binder")&&r.getJSONObject("equal_fields").getBoolean("actual_binder"),"same original Binder across observed real pair");
        yes(t.getJSONObject("profile_last_leaf_validation").getString("refusal_code").equals("PROFILE_NEW_LEAF_NOT_PROVEN")
                &&!t.getJSONObject("profile_last_leaf_validation").getBoolean("launch_cookie_present"),"actual first-claim refusal preserved");
    }
    static void negative(String name,String expected,Work action,Rig r)throws Exception{
        Exception e=refuses(action);yes(expected==null||expected.equals(e.getMessage()),"named guard expected "+expected+" got "+e);
        r.noTaskEffects();cases.add(r.report(name,e.getMessage()));
    }
    public static void main(String[] args)throws Exception{
        boolean candidate="candidate".equals(args[0]);realFailure(args[1]);
        if(!candidate){
            Rig r=new Rig();Exception e=refuses(()->r.read(false));
            yes(e instanceof ProfilePermissionTransient.ReadChanged&&!r.bound()&&r.pauses==0,"baseline loses first cookie-bearing leaf");
            Exception cleanup=refuses(r::retire);yes("PROFILE_NEW_LEAF_NOT_PROVEN".equals(cleanup.getMessage()),"baseline native cleanup first claim remains blocked");
            r.noTaskEffects();cases.add(r.report("actual246 reproduced permission exit before first leaf claim",e.getMessage()));
        }else{
            {
                Rig r=new Rig();yes(r.read(true),"one complete replacement proves ordinary target");
                yes(r.bound()&&r.permissionReads==1&&r.pauses==1&&r.snapshots>=2&&r.rawReads>=1,"fresh complete target/history sample after exact typed exit");
                yes(Boolean.TRUE.equals(r.owner.lastLeafValidation().get("valid"))
                        &&Boolean.FALSE.equals(r.owner.lastLeafValidation().get("launch_cookie_present"))
                        &&Boolean.TRUE.equals(r.owner.lastLeafValidation().get("actual_task_token_equal_to_retained")),"original Binder replaces consumed admission cookie");
                r.noTaskEffects();r.retire();cases.add(r.report("exact actual-shaped first permission exit binds original task and completes",null));
            }
            {
                Rig r=new Rig();r.cancelAfterPause=true;negative("cancellation after capture refuses business read","CANCELLED",()->r.read(true),r);
                yes(r.bound(),"original live cookie/Binder survives cancellation for scoped retirement");r.retire();
                cases.add(r.report("cancelled replacement retires through unchanged two-sample original cleanup",null));
            }
            {
                Rig r=new Rig();r.expireAfterPause=true;negative("fixed original deadline expires after capture","PROFILE_GENERAL_LAUNCH_READ_DEADLINE",()->r.read(true),r);
                yes(r.bound(),"late business read retains original capability only");r.retire();
                cases.add(r.report("expired replacement cleans exact task without extending business request",null));
            }
            for(String fault:Arrays.asList("binder","uid","display","user","parent","id","top","top_uid","count","cookie_add","cookie_replace","not_running","not_visible")){
                Rig r=new Rig();r.afterLeafFault=fault;negative("changed exit leaf "+fault,null,()->r.read(true),r);
                yes(!r.bound(),"invalid before/after exit never binds first leaf");
            }
            for(String fault:Arrays.asList("binder","uid","display","user","parent","id","top","top_uid","count","cookie_remove","cookie_replace","not_running","not_visible")){
                Rig r=new Rig();r.afterRootFault=fault;negative("changed exit root "+fault,null,()->r.read(true),r);
                yes(!r.bound(),"invalid owned root exit never binds first leaf");
            }
            for(String fault:Arrays.asList("intent","base","real","orig","cookie_add","uid","top_uid")){
                Rig r=new Rig();r.initialFault=fault;negative("unproven initial candidate "+fault,null,()->r.read(true),r);
                yes(!r.bound(),"initial identity cannot be promoted by a later target row");
            }
            {
                Rig r=new Rig();r.copyBefore=true;negative("copied before objects cannot replace exact original read provenance",null,()->r.read(true),r);
                yes(!r.bound()&&r.pauses==0,"field-equal synthetic objects have no in-process before provenance");
            }
            {
                Rig r=new Rig();r.wrongInitialCookie=true;negative("permission candidate missing original cookie remains refused","PROFILE_NEW_LEAF_NOT_PROVEN",()->r.read(true),r);
                yes(!r.bound()&&r.permissionReads==0,"missing cookie refused before permission IO");
            }
            {
                Rig r=new Rig();r.permission=false;r.exited=true;negative("first sighting of cookie-less home has no transition authority","PROFILE_NEW_LEAF_NOT_PROVEN",()->r.read(true),r);
                yes(!r.bound()&&r.permissionReads==0,"JSON/task id/current home alone cannot create binding");
            }
            {
                Rig r=new Rig();r.transitionCost=r.deadline-r.now();negative("late original exit cannot create first binding","PROFILE_GENERAL_LAUNCH_COOKIE_READ_SCOPE",()->r.read(true),r);
                yes(!r.bound()&&r.pauses==0,"no deadline renewal");
            }
            {
                Rig r=new Rig();r.opaqueFailure=true;negative("other permission proof failure remains original refusal","PROFILE_PERMISSION_SYSTEM_IDENTITY_UNPROVEN",()->r.read(true),r);
                yes(!r.bound(),"only exact typed transition can preserve first cookie-bearing leaf");
            }
            {
                Rig r=new Rig();negative("non General config cannot enter new read","PROFILE_GENERAL_LAUNCH_READ_SCOPE",()->r.readConfig(config(r.f.actual,false),r.deadline),r);
                yes(!r.bound()&&r.permissionReads==0,"old domain unchanged");
            }
            {
                Rig r=new Rig();negative("different target config cannot enter new read","PROFILE_GENERAL_LAUNCH_READ_SCOPE",
                        ()->r.readConfig(config(ProfileBrokerHostTest.target(11,1010367),true),r.deadline),r);
                yes(!r.bound()&&r.permissionReads==0,"same user id with changed serial is refused");
            }
            {
                Rig r=new Rig();negative("ordinary observe still never retries first permission exit",null,()->r.read(false),r);
                yes(!r.bound()&&r.pauses==0,"ordinary observation domain unchanged");
            }
            {
                Rig r=new Rig();r.persistentAfterPause=true;negative("second complete read cannot re-enter permission",null,()->r.read(true),r);
                yes(r.bound()&&r.permissionReads==1&&r.pauses==1,"no third read or permission input");
            }
            {
                Rig r=new Rig();yes(r.read(true),"original complete read succeeds");r.noTaskEffects();
                negative("later call cannot replace fixed launch deadline","PROFILE_GENERAL_LAUNCH_DEADLINE_CHANGED",()->r.readConfig(r.config,r.deadline+1),r);
            }
        }
        Map<String,Object> origins=new LinkedHashMap<String,Object>();
        for(Class<?> c:new Class<?>[]{ProfileOwnedTask.class,ProfilePermissionTransient.class,PublicProfileRecentHistory.class,BackgroundDisplayBroker.class})
            origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("phone_operations",0).put("saved_real_trace",args[1]).put("fixture_scope","authored TaskInfo/cookies/Binder/clock; actual production owner/history and private transition signal")
                .put("production_origins",origins).toString());
    }
}
