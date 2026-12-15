package org.trillionnium.hepta.background;

import java.util.*;
import org.json.JSONObject;

/** HOST ONLY. Authored framework read latency, actual ProfileOwnedTask.retire.
 * No broker deadline implementation is replaced and no phone is contacted. */
public final class RetirementBudgetHostTest {
    interface Work {void run()throws Exception;}
    static int checks;static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static void yes(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static Exception reject(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");}
    static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final PublicProfileRecentHistory.Baseline history;final ProfileOwnedTask owner;
        ProfileOwnedTask.CleanupPhase normal;
        long fixedEnd,started,lastSnapshotStart,maxReadAge;
        int delay,reads,removes,deletes,leafCallbackDelay,rootCallbackDelay;boolean holdRoot;
        Rig()throws Exception{this(2);}
        Rig(int stage)throws Exception{
            android.os.SystemClock.clock=()->f.now;
            history=new PublicProfileRecentHistory.Baseline(
                    PublicProfileRecentHistory.absence(FinishingRecentHostTest.absent(),f.actual),f.now);
            owner=new ProfileOwnedTask(this,f.actual,ProfileBrokerHostTest.GEN,ProfileBrokerHostTest.REQUEST,7,history);
            if(stage>=1)owner.prepare();
            if(stage>=2){owner.beforeDispatch();f.launch();owner.accepted(0);
                yes(owner.observe(),"observed original live leaf before retiring");}
        }
        public ProfileTarget recheck(boolean ready){return f.actual;}
        public void guard()throws Exception{f.guard();}
        public long now(){return f.now;}
        public Object newCookie(){return f.newCookie();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            lastSnapshotStart=f.now;f.now+=delay;if(fixedEnd>0)reads++;
            ProfileTaskPolicy.Snapshot actual=f.snapshot();List<ProfileTaskPolicy.Root> list=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root r:actual.roots){
                if(r.id==200&&f.app){
                    BackgroundOwnedSingleTask.Task root=FinishingRecentHostTest.normal(f.rootRow());
                    list.add(new ProfileTaskPolicy.Root(r.id,r.display,r.user,root.activities,r.visible,root.base,root.top,
                            new int[]{f.leafId},new int[]{10},new String[]{ProfileBrokerHostTest.HOME},new int[][]{{0,0,1080,2400}}));
                }else list.add(r);
            }
            String cover="com.example.cover/com.example.cover.Main";
            list.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},
                    new String[]{cover},new int[][]{{0,0,1080,1272}}));
            return new ProfileTaskPolicy.Snapshot(list);
        }
        public ProfileTaskPolicy.Recents recents(){throw new AssertionError("NO_PRIVATE_RECENTS");}
        public String publicRecentsDump(){
            f.now+=delay;if(fixedEnd>0)maxReadAge=Math.max(maxReadAge,f.now-lastSnapshotStart);
            return f.recentsApp?FinishingRecentHostTest.recent("clean"):FinishingRecentHostTest.absent();
        }
        public long publicHistoryDeadline(){return normal!=null?normal.readDeadline():fixedEnd>0?fixedEnd:f.now+1000;}
        public List<BackgroundOwnedSingleTask.Task> roots(){
            return f.root?Collections.singletonList(FinishingRecentHostTest.normal(f.rootRow())):Collections.emptyList();
        }
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            yes(token==f.rootToken,"original root token only");
            return f.app?Collections.singletonList(FinishingRecentHostTest.normal(f.leafRow())):Collections.emptyList();
        }
        public void createRoot(Object cookie){f.createRoot(cookie);}
        public void bindRoot(Object token,Object cookie){f.bindRoot(token,cookie);}
        public void removeLeaf(Object token){
            yes(token==f.leafToken&&removes==0,"one original leaf effect");removes++;f.app=f.recentsApp=false;
        }
        public boolean deleteRoot(Object token){
            yes(token==f.rootToken&&!f.app&&deletes==0,"one exact empty root effect");deletes++;
            if(!holdRoot)f.root=false;return true;
        }
        public void removeLeaf(Object token,ProfileOwnedTask.CleanupEffectCheck check)throws Exception{
            f.now+=leafCallbackDelay;check.check();removeLeaf(token);
        }
        public boolean deleteRoot(Object token,ProfileOwnedTask.CleanupEffectCheck check)throws Exception{
            f.now+=rootCallbackDelay;check.check();return deleteRoot(token);
        }
        public void pause(){f.now+=20;}
        void setup(long budget,int latency,boolean hold){
            started=f.now;fixedEnd=started+budget;delay=latency;holdRoot=hold;maxReadAge=0;reads=0;
        }
        Map<String,Object> result(String name,String code){
            Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);r.put("passed",true);
            r.put("original_budget_ms",fixedEnd-started);r.put("elapsed_ms",f.now-started);
            r.put("authored_each_snapshot_and_recent_latency_ms",delay);r.put("maximum_snapshot_through_recents_ms",maxReadAge);
            r.put("complete_snapshot_count",reads);r.put("leaf_remove_calls",removes);r.put("root_delete_calls",deletes);
            r.put("cleanup_known",owner.cleanupKnown());r.put("refusal_code",code);return r;
        }
    }
    public static void main(String[] args)throws Exception{
        {
            Rig r=new Rig();r.setup(1400,300,false);
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes(!r.owner.cleanupKnown()&&r.now()>=r.fixedEnd,"old total bound rejects converging cleanup");
            yes(r.maxReadAge>0&&r.maxReadAge<1500&&r.reads>1,"individual complete reads remain fresh");
            yes(r.removes<=1&&r.deletes<=1,"no repeated task effects");
            cases.add(r.result("old 1400ms total rejects multiple individually fresh censuses",e.getMessage()));
        }
        {
            Rig r=new Rig();r.setup(4900,300,false);r.owner.retire(r.fixedEnd);
            yes(r.owner.cleanupKnown()&&!r.f.root&&!r.f.app&&!r.f.recentsApp,"fixed exceptional interval completes original resources");
            yes(r.now()-r.started>1400&&r.now()<r.fixedEnd,"completion needs more than old total bound");
            yes(r.maxReadAge>0&&r.maxReadAge<1500&&r.reads>1,"no stale individual census");
            yes(r.removes==1&&r.deletes==1,"exact effects occur once");
            cases.add(r.result("same reads complete within fixed 4900ms exceptional task interval",null));
        }
        {
            Rig r=new Rig();r.setup(4900,300,true);
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes(!r.owner.cleanupKnown()&&r.now()>=r.fixedEnd&&r.f.root,"unconfirmed deletion cannot extend fixed total bound");
            yes(r.maxReadAge>0&&r.maxReadAge<1500&&r.reads>1,"timeout is total budget, not stale sample");
            yes(r.removes==1&&r.deletes==1,"root/leaf effect never replayed while waiting");
            cases.add(r.result("still-visible exact root beyond 4900ms remains refused",e.getMessage()));
        }
        {
            Rig r=new Rig();r.setup(1400,0,false);
            r.normal=r.owner.beginNormalCleanup(r.started,r.started+10000,()->true);
            yes(r.normal!=null&&r.normal.originalDeadline==r.started+1400
                    &&r.normal.convergenceDeadline==r.started+3000&&r.normal.readDeadline()==r.started+1400,
                    "normal client-close 1400/3000 phases unchanged");
            r.owner.retire(r.normal.originalDeadline);
            yes(r.owner.cleanupKnown()&&r.normal.readDeadline()==r.started+3000
                    &&r.removes==1&&r.deletes==1,"actual returned leaf opens original normal convergence phase");
            cases.add(r.result("normal client-close still uses original 1400/3000 phases",null));
        }
        {
            Rig r=new Rig();r.setup(4900,0,false);
            r.normal=r.owner.beginNormalCleanup(r.started,r.started+1700,()->true);
            yes(r.normal!=null&&r.normal.originalDeadline==r.started+1400
                    &&r.normal.convergenceDeadline==r.started+1550,"normal request deadline margin unchanged");
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_NORMAL_CLEANUP_DEADLINE_BINDING".equals(e.getMessage())&&r.removes==0&&r.deletes==0,
                    "exceptional total budget cannot be substituted into normal close");
            cases.add(r.result("normal close rejects caller substitution of exceptional deadline",e.getMessage()));
        }
        {
            Rig r=new Rig();r.setup(4900,800,false);
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_RETIRE_CENSUS_STALE_OR_DEADLINE".equals(e.getMessage())
                    &&r.removes==0&&r.deletes==0&&r.f.app,"stale entire first census cannot remove leaf");
            cases.add(r.result("complete first census over 1500ms cannot remove leaf",e.getMessage()));
        }
        {
            Rig r=new Rig();r.setup(4900,300,false);r.leafCallbackDelay=1000;
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_RETIRE_CENSUS_STALE_OR_DEADLINE".equals(e.getMessage())
                    &&r.removes==0&&r.deletes==0&&r.f.app,"late preparation cannot enter actual leaf effect");
            cases.add(r.result("effect-entry callback refuses leaf after preparation consumes freshness",e.getMessage()));
        }
        {
            Rig r=new Rig(1);r.setup(4900,800,false);
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_RETIRE_CENSUS_STALE_OR_DEADLINE".equals(e.getMessage())
                    &&r.removes==0&&r.deletes==0&&r.f.root,"stale empty-root census has no returned-leaf exemption");
            cases.add(r.result("empty root with no leaf still requires complete fresh census",e.getMessage()));
        }
        {
            Rig r=new Rig(1);r.setup(4900,300,false);r.rootCallbackDelay=1000;
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_RETIRE_CENSUS_STALE_OR_DEADLINE".equals(e.getMessage())
                    &&r.removes==0&&r.deletes==0&&r.f.root,"late empty-root preparation cannot enter deletion");
            cases.add(r.result("effect-entry callback refuses empty root without prior leaf removal",e.getMessage()));
        }
        {
            Rig r=new Rig(0);r.setup(4900,800,false);
            Exception e=reject(()->r.owner.retire(r.fixedEnd));
            yes("PROFILE_RETIRE_CENSUS_STALE_OR_DEADLINE".equals(e.getMessage())
                    &&!r.owner.cleanupKnown()&&r.removes==0&&r.deletes==0,"no-root path cannot publish stale absence");
            cases.add(r.result("no-root path cannot publish a stale complete absence",e.getMessage()));
        }
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks)
                .put("phone_operations",0).put("framework_timing","explicit synthetic IO latency; no wall-clock phone claim")
                .put("production_origin",ProfileOwnedTask.class.getProtectionDomain().getCodeSource().getLocation().toString()).toString());
    }
}
