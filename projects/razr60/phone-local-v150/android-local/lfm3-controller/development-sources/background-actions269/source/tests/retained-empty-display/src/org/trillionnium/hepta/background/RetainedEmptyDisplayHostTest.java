package org.trillionnium.hepta.background;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Executes production ownership, history, custody and authenticated protocol
 * classes. Platform/display observations are deterministic Android IO fixtures. */
public final class RetainedEmptyDisplayHostTest {
    static int assertions;
    static final List<String> cases=new ArrayList<String>();
    static final String GEN=ProfileBrokerHostTest.GEN, REQUEST=ProfileBrokerHostTest.REQUEST;
    static final String NEXT="32345678-1234-4234-9234-123456789abc";
    static final String TASK="00000000000000000000000000000001", NONCE=ProfileBrokerHostTest.repeat('d');
    interface Work {void run()throws Exception;}
    static void yes(boolean b,String m){assertions++;if(!b)throw new AssertionError(m);}
    static Throwable reject(Work w)throws Exception{
        try{w.run();throw new AssertionError("accepted invalid operation");}
        catch(AssertionError e){throw e;}catch(Exception e){assertions++;return e;}
    }
    static void reject(String code,Work w)throws Exception{
        Throwable e=reject(w);yes(code.equals(e.getMessage()),"expected "+code+" got "+e);
    }
    static void test(String n,Work w)throws Exception{w.run();cases.add(n);System.out.println("PASS "+n);}
    static String canonical(Map<String,Object> m){return new JSONObject(m).toString();}

    static final class Rig implements ProfileOwnedTask.Platform {
        final ProfileBrokerHostTest.Fake f=new ProfileBrokerHostTest.Fake();
        final PublicProfileRecentHistory.Baseline history;
        final ProfileOwnedTask owner;
        boolean removalReturned,emptyTransition,persistentEmpty,throwRemove,throwAfterRemove;
        boolean omitChildren,staleGlobalOnce,staleSample,denyDisplayPolicy,throwRelease,foreignRootOnDisplay;
        int emptyPauses,removes,deletes,releases,fullReads;boolean display=true;
        Rig()throws Exception{
            android.os.SystemClock.clock=()->f.now;
            history=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(FinishingRecentHostTest.absent(),f.actual),f.now);
            owner=new ProfileOwnedTask(this,f.actual,GEN,REQUEST,7,history);
            owner.prepare();owner.beforeDispatch();f.launch();owner.accepted(0);yes(owner.observe(),"real public owner active");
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
            ProfileTaskPolicy.Snapshot original=f.snapshot();List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(ProfileTaskPolicy.Root row:original.roots){
                if(row.id==200&&f.app){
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
        public String publicRecentsDump(){return f.recentsApp?FinishingRecentHostTest.recent("clean"):FinishingRecentHostTest.absent();}
        public long publicHistoryDeadline(){return f.now+1000;}
        public List<BackgroundOwnedSingleTask.Task> roots(){return f.root?Collections.singletonList(rootRow()):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){
            yes(f.rootToken.equals(token),"only actual retained root token");
            if(omitChildren&&removalReturned)return Collections.emptyList();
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

    static PublicOwnGroupPolicy.Scope scope(ProfileTarget target){
        return new PublicOwnGroupPolicy.Scope(TASK,ProfileBrokerHostTest.repeat('c'),GEN,10481,target,900,40000,1);
    }
    static BrokerProtocol.Config config(ProfileTarget target)throws Exception{
        PublicOwnGroupPolicy.Scope scope=scope(target);
        return BrokerProtocol.Config.parse(new String[]{"--socket","hepta-bg-"+GEN,"--owner-uid","10481","--generation",GEN,
                "--allowed-packages",target.packageName,"--ttl-ms","39100","--expires-elapsed-ms","40000",
                "--profile-target",target.wire(),"--public-own-group-scope",scope.wire(),
                "--retained-cleanup-token-sha256",ProfileIdentity.sha(NONCE)});
    }
    static JSONObject wire(boolean empty,ProfileTarget target)throws Exception{
        JSONObject v=new JSONObject().put("version",1).put("op",empty?"finalize_retained_empty_display":"cleanup_retained_profile")
                .put("request_id",empty?NEXT:REQUEST).put("generation",GEN).put("task_id",TASK)
                .put("display_scope_sha256",scope(target).sha256).put("profile_target_sha256",target.sha256).put("nonce",NONCE)
                .put("started_elapsed_ms",50000).put("deadline_elapsed_ms",60000);
        if(empty)v.put("prior_request_id",REQUEST);return v;
    }
    static byte[] bytes(JSONObject v){return v.toString().getBytes(StandardCharsets.UTF_8);}
    static RetainedProfileCleanupAttempt spent(BrokerProtocol.Config config,long[] clock)throws Exception{
        RetainedProfileCleanupAttempt original=new RetainedProfileCleanupAttempt(config,()->clock[0]);
        original.claim(BrokerProtocol.RetainedCleanupRequest.parse(bytes(wire(false,config.profileTarget))),10481);
        reject("ORIGINAL_FAILURE",()->original.run(deadline->{throw new IOException("ORIGINAL_FAILURE");}));
        return original;
    }
    public static void main(String[] args)throws Exception{
        test("retained returned empty leaf is reread without a second removal",()->{
            Rig r=new Rig();r.failNormal();r.emptyTransition=true;r.emptyPauses=4;long deadline=r.now()+1000;
            String history=canonical(r.history.evidence());
            ProfileOwnedTask.RetainedCleanupProof proof=r.owner.cleanupRetained(deadline,r.handle(deadline));
            yes(r.removes==1&&r.deletes==1&&r.releases==1,"exactly one of each original effect");
            yes(((Number)proof.evidence().get("returned_empty_leaf_samples_discarded")).intValue()>0,"transient was observed and discarded");
            yes(!r.owner.cleanupKnown()&&history.equals(canonical(r.history.evidence())),"old failure and history preserved");
        });
        test("global leaf preceding empty children is an observation-only retry",()->{
            Rig r=new Rig();r.failNormal();r.emptyTransition=true;r.emptyPauses=3;r.omitChildren=true;long d=r.now()+1000;
            r.owner.cleanupRetained(d,r.handle(d));yes(r.removes==1&&r.deletes==1&&r.releases==1,"no effect replay after torn observation");
        });
        test("persistent same-token empty leaf respects original deadline",()->{
            Rig r=new Rig();r.failNormal();r.emptyTransition=true;r.persistentEmpty=true;long d=r.now()+120;
            reject(()->r.owner.cleanupRetained(d,r.handle(d)));
            yes(r.removes==1&&r.deletes==0&&r.releases==0&&r.now()>=d,"deadline refusal preserves original single remove");
        });
        test("empty task before a returned remove does not gain retry authority",()->{
            Rig r=new Rig();r.failNormal();r.emptyTransition=true;r.removalReturned=true;r.persistentEmpty=true;long d=r.now()+1000;
            reject(()->r.owner.cleanupRetained(d,r.handle(d)));yes(r.removes==0&&r.releases==0,"external fixture state cannot grant returned-call authority");
        });
        test("throwing removal never authorizes a returned empty read",()->{
            Rig r=new Rig();r.failNormal();r.throwAfterRemove=true;long d=r.now()+1000;
            reject("REMOVE_RETURN_UNKNOWN",()->r.owner.cleanupRetained(d,r.handle(d)));
            yes(r.removes==1&&r.deletes==0&&r.releases==0,"uncertain call not repeated");
        });
        test("independent empty finalization uses display release only",()->{
            Rig r=new Rig();r.failNormal();r.empty();long d=r.now()+1000;String history=canonical(r.history.evidence());
            ProfileOwnedTask.RetainedEmptyDisplayProof proof=r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d));
            yes(r.removes==0&&r.deletes==0&&r.releases==1,"no task removal in finalization");
            yes(Boolean.TRUE.equals(proof.evidence().get("current_tasks_absent")),"new proof establishes current absence");
            yes(!r.owner.cleanupKnown()&&history.equals(canonical(r.history.evidence())),"old business fields stay unknown and immutable");
            ProfileDisplayCustody custody=new ProfileDisplayCustody();custody.beforeCreate();custody.unresolved();
            custody.retainedEmptyDisplayObservedAbsent(r.owner,proof);yes(!custody.retain()&&custody.known(),"separate proof ends custody");
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==1,"release cannot repeat");
        });
        test("spent retained failure can be finalized after later actual empty observations",()->{
            Rig r=new Rig();r.failNormal();r.f.wrongUid=true;long first=r.now()+500;
            reject(()->r.owner.cleanupRetained(first,r.handle(first)));r.f.wrongUid=false;r.empty();
            long d=r.now()+1000;r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d));
            yes(r.removes==0&&r.deletes==0&&r.releases==1&&!r.owner.cleanupKnown(),"separate operation preserves spent failure");
        });
        test("live business leaf refuses empty finalization",()->{
            Rig r=new Rig();r.failNormal();long d=r.now()+1000;
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));
            yes(r.removes==0&&r.deletes==0&&r.releases==0,"no live leaf is removed");
        });
        test("retained recent task refuses empty finalization",()->{
            Rig r=new Rig();r.failNormal();r.f.app=false;long d=r.now()+1000;
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));
            yes(r.releases==0,"recent history is not silently cleared");
        });
        test("foreign root on display refuses release",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.foreignRootOnDisplay=true;long d=r.now()+1000;
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==0,"foreign display task preserved");
        });
        test("changed original root token refuses release",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.f.rootToken=new Object();long d=r.now()+1000;
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==0,"serialized root ID is not ownership");
        });
        test("changed package installation refuses release",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.f.actual=ProfileBrokerHostTest.target(11,1010367);long d=r.now()+1000;
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==0,"profile serial change fenced");
        });
        test("changed destroy-content policy refuses release",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.denyDisplayPolicy=true;long d=r.now()+1000;
            reject("DESTROY_CONTENT_POLICY_LOST",()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==0,"no unsafe migration");
        });
        test("stale current census refuses release",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.staleSample=true;long d=r.now()+5000;
            reject("PROFILE_RETAINED_CENSUS_STALE_OR_DEADLINE",()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));yes(r.releases==0,"no stale authority");
        });
        test("uncertain display release is not retried or promoted to cleanup",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.throwRelease=true;long d=r.now()+1000;
            reject("RELEASE_RETURN_UNKNOWN",()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));
            reject(()->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));
            yes(r.releases==1&&!r.owner.cleanupKnown(),"unknown original release requires independent absence");
        });
        test("custody rejects proof from another original owner",()->{
            Rig a=new Rig();a.failNormal();a.empty();long d=a.now()+1000;
            ProfileOwnedTask.RetainedEmptyDisplayProof proof=a.owner.finalizeRetainedEmptyDisplay(d,a.handle(d));
            Rig b=new Rig();b.failNormal();ProfileDisplayCustody custody=new ProfileDisplayCustody();custody.beforeCreate();custody.unresolved();
            reject(()->custody.retainedEmptyDisplayObservedAbsent(b.owner,proof));yes(custody.retain(),"foreign proof cannot end custody");
        });
        ProfileTarget target=ProfileBrokerHostTest.target(10,1010367);
        test("new finalization vocabulary authenticates exact owner and scope",()->{
            BrokerProtocol.RetainedEmptyDisplayRequest request=BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target)));
            request.authenticate(config(target),10481,50000);yes(request.priorRequestId.equals(REQUEST),"original attempt linked");
            yes(!request.evidence().containsKey("nonce"),"private nonce is absent from evidence");
        });
        for(String mutation:new String[]{"owner","nonce","scope","target","generation","task","clock","business"})
            test("finalization authentication rejects "+mutation,()->{
                JSONObject value=wire(true,target);
                if(mutation.equals("nonce"))value.put("nonce",ProfileBrokerHostTest.repeat('e'));
                if(mutation.equals("scope"))value.put("display_scope_sha256",ProfileBrokerHostTest.repeat('e'));
                if(mutation.equals("target"))value.put("profile_target_sha256",ProfileBrokerHostTest.repeat('e'));
                if(mutation.equals("generation"))value.put("generation",NEXT);
                if(mutation.equals("task"))value.put("task_id","00000000000000000000000000000002");
                BrokerProtocol.RetainedEmptyDisplayRequest request=BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(value));
                reject(()->request.authenticate(config(target),mutation.equals("owner")?10482:10481,
                        mutation.equals("clock")?60000:mutation.equals("business")?40001:50000));
            });
        test("finalization cannot parse as business or old cleanup request",()->{
            byte[] raw=bytes(wire(true,target));reject(()->BrokerProtocol.Request.parse(raw));reject(()->BrokerProtocol.RetainedCleanupRequest.parse(raw));
            reject(()->BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(false,target))));
        });
        test("finalization wire rejects unknown field and repeated request ID",()->{
            reject(()->BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target).put("arbitrary_task",100))));
            reject(()->BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target).put("prior_request_id",NEXT))));
            reject(()->BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target).put("deadline_elapsed_ms",60001))));
        });
        test("new attempt requires a completed failure and correct prior request",()->{
            BrokerProtocol.Config cfg=config(target);long[] clock={50000};
            RetainedProfileCleanupAttempt original=new RetainedProfileCleanupAttempt(cfg,()->clock[0]);
            original.claim(BrokerProtocol.RetainedCleanupRequest.parse(bytes(wire(false,target))),10481);
            RetainedEmptyDisplayAttempt attempt=new RetainedEmptyDisplayAttempt(cfg,()->clock[0],original);
            reject("RETAINED_EMPTY_PRIOR_FAILURE_REQUIRED",()->attempt.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target))),10481));
            reject("ORIGINAL_FAILURE",()->original.run(deadline->{throw new IOException("ORIGINAL_FAILURE");}));
            JSONObject bad=wire(true,target).put("prior_request_id","42345678-1234-4234-9234-123456789abc");
            reject("RETAINED_EMPTY_PRIOR_FAILURE_REQUIRED",()->attempt.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(bad)),10481));
            attempt.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target))),10481);
            reject("RETAINED_EMPTY_ALREADY_CLAIMED",()->attempt.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target))),10481));
        });
        test("separate failure preserves original receipt and cannot replay work",()->{
            BrokerProtocol.Config cfg=config(target);long[] clock={50000};RetainedProfileCleanupAttempt original=spent(cfg,clock);
            String before=canonical(original.evidence());RetainedEmptyDisplayAttempt attempt=new RetainedEmptyDisplayAttempt(cfg,()->clock[0],original);
            attempt.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,target))),10481);
            int[] calls={0};reject("NOT_EMPTY",()->attempt.run(d->{calls[0]++;throw new IOException("NOT_EMPTY");}));
            reject("RETAINED_EMPTY_ALREADY_ENTERED",()->attempt.run(d->{calls[0]++;throw new IOException("REPLAY");}));
            yes(calls[0]==1&&before.equals(canonical(original.evidence())),"old receipt bytes and effect count unchanged");
            yes(Boolean.TRUE.equals(attempt.evidence().get("original_attempt_preserved"))&&attempt.completedProof()==null,"failure cannot grant custody proof");
        });
        test("authenticated finalization returns a separately bound proof and preserves failed receipt",()->{
            Rig r=new Rig();r.failNormal();r.empty();r.f.now=50000;BrokerProtocol.Config cfg=config(r.f.actual);
            RetainedProfileCleanupAttempt original=new RetainedProfileCleanupAttempt(cfg,r::now);
            original.claim(BrokerProtocol.RetainedCleanupRequest.parse(bytes(wire(false,r.f.actual))),10481);
            reject("ORIGINAL_FAILURE",()->original.run(d->{throw new IOException("ORIGINAL_FAILURE");}));
            String frozen=canonical(original.evidence());
            RetainedEmptyDisplayAttempt next=new RetainedEmptyDisplayAttempt(cfg,r::now,original);
            next.claim(BrokerProtocol.RetainedEmptyDisplayRequest.parse(bytes(wire(true,r.f.actual))),10481);
            next.run(d->r.owner.finalizeRetainedEmptyDisplay(d,r.handle(d)));
            yes(next.completedProof()!=null&&Boolean.TRUE.equals(next.evidence().get("current_absence_verified")),"actual independent proof returned");
            yes(frozen.equals(canonical(original.evidence()))&&r.releases==1&&r.removes==0&&r.deletes==0,"original receipt unchanged and display-only effect");
        });
        System.out.println(new JSONObject().put("schema","hepta.retained-empty-display-host.v1").put("all_pass",true)
                .put("cases",cases.size()).put("assertions",assertions).put("phone_operations",0).put("names",cases));
    }
}
