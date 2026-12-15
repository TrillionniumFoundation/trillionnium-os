package org.trillionnium.hepta.background;

import java.io.IOException;
import java.util.*;
import org.json.JSONObject;

/** Authored host framework fixtures. Exercises actual production ownership,
 * scoped-read failure and retained cleanup; no device actions or live proof. */
public final class PreLeafRetirementHostTest {
    interface Work {void run()throws Exception;}
    static final String GEN=ProfileBrokerHostTest.GEN,REQUEST=ProfileBrokerHostTest.REQUEST;
    static int assertions;static final List<String> cases=new ArrayList<String>();
    static void yes(boolean b,String message){assertions++;if(!b)throw new AssertionError(message);}
    static void test(String name,Work w)throws Exception{w.run();cases.add(name);}
    static Exception reject(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("unexpected acceptance");}
    static void reject(String code,Work w)throws Exception{Exception e=reject(w);yes(code.equals(e.getMessage()),"expected "+code+" got "+e);}
    static String canonical(Map<String,Object> m){return new JSONObject(m).toString();}
    static int owned(Rig r){Object v=r.owner.cleanupEvidence().get("owned_tasks");yes(v instanceof List<?>,"owned task evidence is present");return ((List<?>)v).size();}
    static void noEffects(Rig r){yes(r.removes==0&&r.deletes==0&&r.releases==0,"no task/display effect");}
    static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final PublicProfileRecentHistory.Baseline history;
        final ProfileOwnedTask owner;
        boolean removalReturned,emptyTransition,persistentEmpty,throwRemove,throwAfterRemove;
        boolean omitChildren,staleGlobalOnce,staleSample,denyDisplayPolicy,throwRelease,foreignRootOnDisplay;
        int emptyPauses,removes,deletes,releases,fullReads;boolean display=true;
        boolean failPolicy,failRaw,policyMutatesToken;int ownershipReads;
        Runnable afterFirstRaw;
        String recentsOverride;boolean changeRecentToken;int cleanupRecentReads;
        Rig()throws Exception{this(false);}
        Rig(boolean observed)throws Exception{
            android.os.SystemClock.clock=()->f.now;
            history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(FinishingRecentHostTest.absent(),f.actual),f.now);
            owner=new ProfileOwnedTask(this,f.actual,GEN,REQUEST,7,history);
            owner.prepare();owner.beforeDispatch();f.launch();owner.accepted(0);if(observed)yes(owner.observe(),"real public owner active");
        }
        void failNormal()throws Exception{
            f.wrongBase=true;reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->owner.retire(f.now+2000));f.wrongBase=false;
            yes(!owner.cleanupKnown()&&removes==0&&deletes==0,"original failure is unknown and has no effect");
        }
        BackgroundOwnedSingleTask.Task rootRow(){return FinishingRecentHostTest.normal(f.rootRow());}
        BackgroundOwnedSingleTask.Task leafRow(){
            BackgroundOwnedSingleTask.Task t=FinishingRecentHostTest.normal(f.leafRow());
            if(emptyTransition&&removalReturned)
                return new BackgroundOwnedSingleTask.Task(t.id,t.display,t.user,t.parent,t.uid,-1,0,t.token,t.cookies,
                        t.intentComponent,null,null,t.real,t.orig,false,false);
            return t;
        }
        public ProfileTarget recheck(boolean ready){return f.actual;}
        public void guard()throws Exception{f.guard();}
        public long now(){return f.now;}
        public Object newCookie(){return f.newCookie();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            fullReads++;
            if(failPolicy){if(policyMutatesToken)f.leafToken=new Object();throw new IOException("SCOPED_POLICY_UNAVAILABLE");}
            return rawSnapshot();
        }
        public ProfileTaskPolicy.Snapshot retirementOwnershipSnapshot()throws Exception{
            ownershipReads++;
            if(failRaw)throw new IOException("RAW_ATM_UNAVAILABLE");
            ProfileTaskPolicy.Snapshot value=rawSnapshot();
            if(ownershipReads==1&&afterFirstRaw!=null)afterFirstRaw.run();
            return value;
        }
        ProfileTaskPolicy.Snapshot rawSnapshot()throws Exception{
            ProfileTaskPolicy.Snapshot original=f.snapshot();List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root row:original.roots){
                if(row.id==200&&f.app&&!f.globalMissingLeaf){
                    BackgroundOwnedSingleTask.Task r=rootRow();
                    rows.add(new ProfileTaskPolicy.Root(row.id,row.display,row.user,r.activities,row.visible,r.base,r.top,
                            new int[]{f.leafId},new int[]{f.wrongUser?0:10},new String[]{ProfileBrokerHostTest.HOME},new int[][]{{0,0,1080,2400}}));
                }else rows.add(row);
            }
            String cover="com.example.cover/com.example.cover.Main";
            rows.add(new ProfileTaskPolicy.Root(101,1,0,1,false,cover,cover,new int[]{101},new int[]{0},new String[]{cover},new int[][]{{0,0,1080,1272}}));
            if(foreignRootOnDisplay)rows.add(ProfileBrokerHostTest.row(900,7,0,900,0,cover,true));
            return new ProfileTaskPolicy.Snapshot(rows);
        }
        public ProfileTaskPolicy.Recents recents()throws Exception{throw new AssertionError("no private recents fallback");}
        public String publicRecentsDump(){
            if(recentsOverride!=null)return recentsOverride;
            String raw=f.recentsApp?FinishingRecentHostTest.recent("clean"):FinishingRecentHostTest.absent();
            if(changeRecentToken&&++cleanupRecentReads>1)return raw.replace("Task{cb #300","Task{ff #300");
            return raw;
        }
        public long publicHistoryDeadline(){return f.now+1000;}
        public List<BackgroundOwnedSingleTask.Task> roots(){
            if(!f.root)return Collections.emptyList();
            if(foreignRootOnDisplay)return Arrays.asList(rootRow(),new BackgroundOwnedSingleTask.Task(900,7,0,-1,0,-1,0,new Object(),Collections.emptyList(),null,null,null,null,null,false,false));
            return Collections.singletonList(rootRow());
        }
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            yes(f.rootToken.equals(token),"only actual retained root token");
            if(omitChildren&&removalReturned)return Collections.emptyList();
            if(f.extraChild){List<BackgroundOwnedSingleTask.Task> values=new ArrayList<BackgroundOwnedSingleTask.Task>();
                for(BackgroundOwnedSingleTask.Task t:f.children(token))values.add(FinishingRecentHostTest.normal(t));return values;}
            return f.app?Collections.singletonList(leafRow()):Collections.emptyList();
        }
        public void createRoot(Object token){f.createRoot(token);}
        public void bindRoot(Object token,Object cookie){f.bindRoot(token,cookie);}
        public void removeLeaf(Object token)throws Exception{
            yes(f.leafToken.equals(token),"only retained leaf token");removes++;
            if(throwRemove)throw new IOException("REMOVE_UNCERTAIN");
            removalReturned=true;
            if(!emptyTransition){f.app=false;f.recentsApp=false;}
            if(throwAfterRemove)throw new IOException("REMOVE_RETURN_UNKNOWN");
        }
        public boolean deleteRoot(Object token)throws Exception{
            yes(f.rootToken.equals(token)&&!f.app,"only exact empty root token");deletes++;f.root=false;return true;
        }
        public void pause(){
            f.now+=20;
            if(removalReturned&&!persistentEmpty&&emptyTransition&&--emptyPauses<=0){f.app=false;f.recentsApp=false;}
        }
        ProfileOwnedTask.RetiredDisplay handle(final long deadline){
            return new ProfileOwnedTask.RetiredDisplay(){
                public void beginFreshSample(long began,long sampleDeadline)throws Exception{
                    yes(sampleDeadline<=deadline&&sampleDeadline-began<=1500,"bounded independent sample");
                }
                public void requireState(boolean before)throws Exception{
                    if(denyDisplayPolicy)throw new IOException("DESTROY_CONTENT_POLICY_LOST");
                    yes(before==display,"real display observation matches phase");
                    if(staleSample){f.now+=1500;staleSample=false;}
                }
                public void requireState(boolean before,ProfileOwnedTask.RetainedPhysicalRead read)throws Exception{
                    read.claim(f.actual,f.now);read.raw(f.actual,f.now);requireState(before);
                }
                public void releaseOriginalHandle(){throw new AssertionError("census-bound release required");}
                public void releaseOriginalHandle(long observed,long expected)throws Exception{
                    yes(expected==deadline&&f.now>=observed&&f.now-observed<1500&&f.now<deadline,"fresh original release budget");
                    yes(display&&!f.app&&!f.recentsApp,"no business task at display release");releases++;
                    display=false;f.root=false;
                    if(throwRelease)throw new IOException("RELEASE_RETURN_UNKNOWN");
                }
                public void awaitAbsent(){yes(!display,"display independently absent");}
            };
        }
        void empty(){f.app=false;f.recentsApp=false;}
    }


    static void failBeforeObserve(Rig r)throws Exception{
        r.failPolicy=true;reject("SCOPED_POLICY_UNAVAILABLE",()->r.owner.retire(r.now()+2000));
        yes(!r.owner.cleanupKnown(),"original failure remains unknown");noEffects(r);
    }
    public static void main(String[] args)throws Exception{
        final boolean candidate="candidate".equals(args[0]);
        test("post-dispatch first scoped-read failure retains only verified child",()->{
            Rig r=new Rig();String history=canonical(r.history.evidence());failBeforeObserve(r);
            yes(owned(r)==(candidate?1:0),"baseline/candidate first-claim difference");
            if(candidate){
                yes(r.ownershipReads==2,"two complete raw ATM samples");
                Map<String,Object> validation=r.owner.lastLeafValidation();
                yes(Boolean.TRUE.equals(validation.get("retirement_only"))&&Boolean.FALSE.equals(validation.get("business_observation_allowed")),
                    "claim grants cleanup only");
            }else yes(r.ownershipReads==0,"baseline never reaches raw ownership read");
            r.failPolicy=false;long d=r.now()+1000;
            if(candidate){
                ProfileOwnedTask.RetainedCleanupProof proof=r.owner.cleanupRetained(d,r.handle(d));
                yes(proof!=null&&r.removes==1&&r.deletes==1&&r.releases==1,"existing exact retained cleanup completes");
                yes(r.rawSnapshot().leaves.get(100).display==0,"original personal task preserved");
            }else{
                reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.owner.cleanupRetained(d,r.handle(d)));noEffects(r);
            }
            yes(!r.owner.cleanupKnown()&&history.equals(canonical(r.history.evidence())),"old business result/history never rewritten");
            reject("PROFILE_TASK_NOT_ACTIVE",()->r.owner.observe());
        });
        test("ordinary previously observed cleanup is unchanged",()->{
            Rig r=new Rig(true);r.owner.retire(r.now()+2000);
            yes(r.owner.cleanupKnown()&&r.removes==1&&r.deletes==1&&r.releases==0,"ordinary task cleanup");
            yes(r.ownershipReads==0,"no alternate reads for existing leaf");
        });
        test("healthy pre-observation retirement uses existing full gates",()->{
            Rig r=new Rig();r.owner.retire(r.now()+2000);
            yes(r.owner.cleanupKnown()&&r.removes==1&&r.deletes==1,"original exact cleanup succeeds");
        });
        test("unobserved tasks already absent keep original strict unknown result",()->{
            Rig r=new Rig();r.f.app=false;r.f.recentsApp=false;r.f.root=false;long d=r.now()+80;
            reject("PROFILE_RETIRE_ABSENCE_UNCONFIRMED",()->r.owner.retire(d));
            yes(!r.owner.cleanupKnown()&&owned(r)==0&&r.now()>=d,"no uncaptured business ownership invented");noEffects(r);
        });
        if(candidate){
            String[] bad={"wrongCookie","wrongUid","wrongUser","wrongParent","wrongDisplay","wrongTopUid",
                    "wrongIntent","wrongBase","wrongReal","wrongOrig","globalMissingLeaf","missingRootCookie","extraChild"};
            for(String name:bad)test("first-claim rejects "+name,()->{
                Rig r=new Rig();r.f.getClass().getDeclaredField(name).setBoolean(r.f,true);r.failPolicy=true;
                reject(()->r.owner.retire(r.now()+2000));yes(owned(r)==0,"invalid child is never retained");noEffects(r);
                reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));
            });
            test("foreign root on original display is refused",()->{
                Rig r=new Rig();r.foreignRootOnDisplay=true;r.failPolicy=true;
                reject("PROFILE_RETIRE_FIRST_CLAIM_ROOT_NOT_UNIQUE",()->r.owner.retire(r.now()+2000));
                yes(owned(r)==0,"no capture from ambiguous display");noEffects(r);
            });
            test("changed child Binder between complete samples is refused",()->{
                Rig r=new Rig();r.afterFirstRaw=()->r.f.leafToken=new Object();r.failPolicy=true;
                reject("PROFILE_RETIRE_FIRST_CLAIM_CHILD_CHANGED",()->r.owner.retire(r.now()+2000));
                yes(owned(r)==0,"changed capability never bound");noEffects(r);
            });
            test("changed original root Binder is refused",()->{
                Rig r=new Rig();r.afterFirstRaw=()->r.f.rootToken=new Object();r.failPolicy=true;
                reject("PROFILE_ROOT_TOKEN_CHANGED",()->r.owner.retire(r.now()+2000));
                yes(owned(r)==0,"changed parent never bound");noEffects(r);
            });
            test("first-claim cookie must survive second complete sample",()->{
                Rig r=new Rig();r.afterFirstRaw=()->r.f.wrongCookie=true;r.failPolicy=true;
                reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->r.owner.retire(r.now()+2000));yes(owned(r)==0,"cookie lost before claim");noEffects(r);
            });
            test("claim respects original deadline before reading",()->{
                Rig r=new Rig();r.failPolicy=true;
                reject("PROFILE_RETIRE_READ_DEADLINE",()->r.owner.retire(r.now()));
                yes(owned(r)==0&&r.ownershipReads==0,"expired claim does no raw read");noEffects(r);
            });
            test("claim rejects 1500ms stale pair without extending deadline",()->{
                Rig r=new Rig();r.afterFirstRaw=()->r.f.now+=1500;r.failPolicy=true;
                reject("PROFILE_RETIRE_FIRST_CLAIM_DEADLINE",()->r.owner.retire(r.now()+4000));
                yes(owned(r)==0,"stale raw pair never bound");noEffects(r);
            });
            test("unavailable raw complete ATM census is not fabricated",()->{
                Rig r=new Rig();r.failRaw=true;r.failPolicy=true;
                reject("RAW_ATM_UNAVAILABLE",()->r.owner.retire(r.now()+2000));yes(owned(r)==0,"no membership proof");noEffects(r);
            });
            test("permission top receives no untyped cleanup claim",()->{
                Rig r=new Rig();r.f.foreignTop=true;r.failPolicy=true;
                reject("SCOPED_POLICY_UNAVAILABLE",()->r.owner.retire(r.now()+2000));yes(owned(r)==0,"typed original path remains required");noEffects(r);
            });
            test("fresh retained cleanup still rejects a changed child capability",()->{
                Rig r=new Rig();failBeforeObserve(r);yes(owned(r)==1,"first child was valid");
                r.failPolicy=false;r.f.leafToken=new Object();
                reject(()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
            });
            test("fresh retained cleanup still rejects display policy loss",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.denyDisplayPolicy=true;
                reject("DESTROY_CONTENT_POLICY_LOST",()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
            });
            test("failed first history observation after leaf binding remains recoverable",()->{
                Rig r=new Rig();r.recentsOverride="incomplete framework dump";
                reject(()->r.owner.observe());yes(owned(r)==1,"normal identity bound before failed first history");
                r.recentsOverride=null;String history=canonical(r.history.evidence());r.f.wrongCookie=true;
                failBeforeObserve(r);yes(r.ownershipReads==2,"missing original history gets two complete retirement reads");
                r.failPolicy=false;long d=r.now()+1000;r.owner.cleanupRetained(d,r.handle(d));
                yes(r.removes==1&&r.deletes==1&&r.releases==1,"native cleanup completes without recreating expired launch cookie");
                yes(history.equals(canonical(r.history.evidence())),"failed first history remains unchanged");
            });
            test("first cleanup interval pins the real recent token across samples",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.changeRecentToken=true;
                reject("PUBLIC_RETAINED_RECENT_TOKEN_CHANGED",()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
            });
            test("first cleanup label cannot reuse an original unrelated token",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.f.personalClosed=true;
                String raw=FinishingRecentHostTest.recent("clean");
                int begin=raw.indexOf("  * Recent #0:"),next=raw.indexOf("  * Recent #1:");
                yes(begin>=0&&next>begin,"fixture has two original records");
                raw=raw.substring(0,begin)+raw.substring(next);
                raw=raw.replace("  * Recent #1:","  * Recent #0:").replace("  * Recent #2:","  * Recent #1:");
                raw=raw.replace(PublicPhysicalAuditHostTest.visible(0,100,0,0,ProfileTarget.CTRIP),"")
                    .replace(PublicPhysicalAuditHostTest.visible(1,101,0,1,"com.example.cover"),
                        PublicPhysicalAuditHostTest.visible(0,101,0,1,"com.example.cover"));
                r.recentsOverride=raw.replace("Task{cb #300","Task{aa #300");
                reject("PUBLIC_RETAINED_FIRST_CLAIM_TOKEN_PREEXISTED",()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
            });
            test("first cleanup record must match full UID and root",()->{
                for(String[] change:new String[][]{{"userId=10 effectiveUid=1010367","userId=10 effectiveUid=1010368"},
                        {"rootTaskId=200","rootTaskId=999"}}){
                    Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;
                    r.recentsOverride=FinishingRecentHostTest.recent("clean").replace(change[0],change[1]);
                    reject(()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
                }
            });
            test("fresh complete absence after self-exit needs no fabricated recent token",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.f.app=false;r.f.recentsApp=false;
                long d=r.now()+1000;r.owner.cleanupRetained(d,r.handle(d));
                yes(r.removes==0&&r.deletes==1&&r.releases==1,"only original empty root and display released");
            });
            test("fresh complete task absence releases only original display",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.f.app=false;r.f.recentsApp=false;r.f.root=false;
                long d=r.now()+1000;r.owner.cleanupRetained(d,r.handle(d));
                yes(r.removes==0&&r.deletes==0&&r.releases==1,"no task effect when tasks already gone");
            });
            test("detached recent without first live label never creates cleanup authority",()->{
                Rig r=new Rig();failBeforeObserve(r);r.failPolicy=false;r.f.app=false;
                r.recentsOverride=FinishingRecentHostTest.recent("clean").replace("rootTaskId=200","rootTaskId=300");
                reject(()->r.owner.cleanupRetained(r.now()+1000,r.handle(r.now()+1000)));noEffects(r);
            });
            test("already observed failure never reclaims a different leaf",()->{
                Rig r=new Rig(true);failBeforeObserve(r);yes(r.ownershipReads==0&&owned(r)==1,"old leaf capability retained unchanged");
                r.failPolicy=false;long d=r.now()+1000;r.owner.cleanupRetained(d,r.handle(d));
                yes(r.removes==1&&r.deletes==1&&r.releases==1,"existing recovery still succeeds");
            });
        }
        System.out.println(new JSONObject().put("all_pass",true).put("mode",args[0]).put("cases",cases).put("assertions",assertions)
            .put("phone_operations",0).put("framework_fixtures","explicitly authored synthetic")
            .put("ownership_code_source",ProfileOwnedTask.class.getProtectionDomain().getCodeSource().getLocation().toString())
            .put("adapter_code_source",ProfileTaskPlatform.class.getProtectionDomain().getCodeSource().getLocation().toString()).toString());
    }
}
