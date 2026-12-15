package org.trillionnium.hepta.background;

import java.nio.file.*;
import java.util.*;
import java.io.IOException;
import java.util.function.LongSupplier;
import org.json.*;

/** HOST ONLY. Saved complete phone ATM/WM/Recents remain unchanged outside the
 * explicitly authored app rows. Binder capabilities, DM and elapsed clock are
 * synthetic. Executes actual production cleanup and physical capture classes. */
public final class AliasForeignCombinationHostTest {
    static final ExplicitProfileTarget TARGET=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,"android.os.usertype.profile.MANAGED"),
            1010371,"com.qiyi.video","com.qiyi.video/com.qiyi.video.WelcomeActivity",800150851,
            Collections.singletonMap("base",Home243FixtureSupport.repeat('a')),Collections.singleton(Home243FixtureSupport.repeat('b')));
    static final String REAL="com.qiyi.video/org.qiyi.android.video.MainActivity";
    static ProfileTaskPolicy.Activity activity(){
        try{return ProfileTaskPolicy.Activity.bindAlias(
            new ProfileTaskPolicy.Activity(TARGET.packageName,TARGET.component,TARGET.fullUid,1,0,0x310200,0x1440,true,true,true,
                "org.qiyi.android.video.MainActivity",null,"/synthetic-qiyi.apk",TARGET.packageName),
            new ProfileTaskPolicy.Activity(TARGET.packageName,REAL,TARGET.fullUid,1,0,0x310200,0x1440,true,true,true,null,null,
                "/synthetic-qiyi.apk",TARGET.packageName));
        }catch(Exception impossible){throw new AssertionError(impossible);}
    }
    static final String COMPONENT=TARGET.component;
    static final String GEN=ProfileBrokerHostTest.GEN,REQUEST=ProfileBrokerHostTest.REQUEST;
    static int checks;static final List<String> cases=new ArrayList<String>();
    static final Map<String,String> refusalCodes=new LinkedHashMap<String,String>();
    interface Work{void run()throws Exception;}
    static void yes(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static Exception reject(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("EXPECTED_REFUSAL");}
    static void reject(String code,Work w)throws Exception{Exception e=reject(w);yes(code.equals(e.getMessage()),"expected "+code+" got "+e);}
    static void test(String n,Work w)throws Exception{w.run();cases.add(n);System.out.println("PASS "+n);}
    static final class Rig implements ProfileOwnedTask.Platform {
        final Home243FixtureSupport.Sample saved;final boolean priorDormant;
        final PublicProfileRecentHistory.Baseline history;final ProfileOwnedTask owner;
        final Object rootToken=new Object(),leafToken=new Object();Object rootCookie,launchCookie;
        boolean root,app,recent,display=true,failPolicy,insideScope,removeReturned,transientEmpty;
        boolean mutateHomeAfterFirstPhysical,historyThrow,stalePhysical,normalTimeoutAfterReturned;
        long normalDeadline;int normalReturnedPauses;
        String foreignFault="";String currentRecentOverride;
        long now=1002;int removes,deletes,releases,rawReads,physicalReads,foreignReads,scopeReads,pausesAfterRemove;
        ProfileOwnedTask.RetainedPhysicalRead lastPhysicalRead;
        Rig(Path dir)throws Exception{this(dir,false);}
        Rig(Path dir,boolean priorDormant)throws Exception{this.priorDormant=priorDormant;
            saved=new Home243FixtureSupport.Sample(dir,"after-capture");
            android.os.SystemClock.clock=()->now;
            PublicProfileRecentHistory.Snapshot first=priorDormant?PublicProfileRecentHistory.currentTargetHistory(
                    recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now):PublicProfileRecentHistory.currentAbsence(
                    recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now);
            history=new PublicProfileRecentHistory.Baseline(first,now);
            owner=new ProfileOwnedTask(this,TARGET,GEN,REQUEST,7,history);
            owner.prepare();owner.beforeDispatch();app=recent=true;owner.accepted(0);
        }
        String dormantRaw(){return "  * Recent #7: Task{fcd905 #500 type=standard A=1010371:com.qiyi.video}\n"
                +"    userId=10 effectiveUid=1010371 mCallingUid=0\n"
                +"    affinity=1010371:com.qiyi.video\n"
                +"    autoRemoveRecents=false isPersistable=true activityType=1\n"
                +"    intent={flg=0x18000000 cmp="+COMPONENT+"}\n"
                +"    taskId=500 rootTaskId=500\n"
                +"    hasChildPipActivity=false\n    isPerceptible=false\n    Activities=[]\n"
                +"    mActivityComponent="+REAL+"\n"
                +"    lastActiveTime=1000 (inactive for 0s)\n    lastDisplayId=6\n";}
        String recentRaw(){
            String r=saved.recent+(priorDormant?dormantRaw():"");
            if(recent)r+="  * Recent #"+(priorDormant?8:7)+": Task{fcd900 #300 type=standard A=1010371:com.qiyi.video}\n"
                    +"    userId=10 effectiveUid=1010371 mCallingUid=0\n"
                    +"    affinity=1010371:com.qiyi.video\n"
                    +"    autoRemoveRecents=false isPersistable=true activityType=1\n"
                    +"    intent={flg=0x18000000 cmp="+COMPONENT+"}\n"
                    +"    taskId=300 rootTaskId=200\n"
                    +"    Activities=[ActivityRecord{fcd902 u10 "+REAL+" t300}]\n"
                    +"    mActivityComponent="+REAL+"\n"
                    +"    lastActiveTime=1000 (inactive for 0s)\n    lastDisplayId=7\n";
            return currentRecentOverride==null?r:r.replace("Task{9198a05 #3279",currentRecentOverride);
        }
        String activities(){
            String extra="";
            if(display){extra="\nDisplay #7 (activities from top to bottom):\n";
                if(root){extra+="  * Task{fcd901 #200 type=standard U=0 visible="+app+" mode=fullscreen sz="+(app?1:0)+"}\n";
                    if(app)extra+="    * Task{fcd900 #300 type=standard A=1010371:com.qiyi.video U=10 rootTaskId=200 visible=true mode=fullscreen sz=1}\n"
                            +"      * Hist #0: ActivityRecord{fcd902 u10 "+REAL+" t300}\n";
                }
            }
            String marker="\nActivityTaskSupervisor state:\n";
            yes(saved.activities.indexOf(marker)>=0,"complete saved ATM footer");
            return saved.activities.replace(marker,extra+marker);
        }
        BackgroundOwnedSingleTask.Task rootRow(){return new BackgroundOwnedSingleTask.Task(200,7,0,-1,0,app?TARGET.fullUid:-1,
                app?1:0,rootToken,Collections.singletonList(rootCookie),null,app?COMPONENT:null,app?REAL:null,null,null,app,app);}
        BackgroundOwnedSingleTask.Task leafRow(){boolean empty=removeReturned&&transientEmpty;
            return new BackgroundOwnedSingleTask.Task(300,7,10,200,TARGET.fullUid,empty?-1:TARGET.fullUid,empty?0:1,
                    leafToken,Collections.singletonList(launchCookie),COMPONENT,empty?null:COMPONENT,empty?null:REAL,
                    REAL,COMPONENT,!empty,!empty);}
        List<PublicRetiredForeignObservation.TaskRow> rows()throws Exception{
            List<PublicRetiredForeignObservation.TaskRow> out=new ArrayList<PublicRetiredForeignObservation.TaskRow>(saved.rows);
            if(root)out.add(new PublicRetiredForeignObservation.TaskRow(200,7,0,app?1:0,app,app?COMPONENT:null,app?REAL:null,
                    new int[]{app?300:200},new int[]{app?10:0},new String[]{app?REAL:"synthetic.fixture/EmptyRoot"},new int[][]{{0,0,1080,2400}},
                    0,-1,app,app,false,app,null,null,null,1,true,rootToken));
            return out;
        }
        PublicRetiredForeignObservation.Read foreign(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target,
                long began,long deadline,LongSupplier clock,PublicRetiredForeignObservation.Parser parser)throws Exception{
            if(insideScope)scopeReads++;else foreignReads++;
            String fault=insideScope?"":foreignFault;
            if(fault.equals("missing"))return null;
            JSONObject data=saved.data(census);List<PublicRetiredForeignObservation.TaskRow> observed=rows();
            data.put("target_sha256",target.sha256).put("recents_sha256",census.rawSha256)
                    .put("original_activities_sha256",ProfileIdentity.sha(census.fragmentRead.raw))
                    .put("started_elapsed_ms",began).put("finished_elapsed_ms",clock.getAsLong()).put("deadline_elapsed_ms",deadline)
                    .put("tasks_before",PublicRetiredForeignObservation.rowData(observed)).put("tasks_after",PublicRetiredForeignObservation.rowData(observed))
                    .put("recents_before",recentRaw()).put("recents_after",recentRaw()).put("activities",activities());
            for(String k:Arrays.asList("display_before","display_after")){
                JSONObject dm=data.getJSONObject(k);JSONArray ids=dm.getJSONArray("ids"),infos=dm.getJSONArray("infos");
                if(display){ids.put(7);infos.put(new JSONObject().put("display_id",7).put("name","SYNTHETIC_OWNED_DISPLAY")
                        .put("unique_id","synthetic:owned:7").put("type",5).put("state",2).put("flags",0)
                        .put("owner_uid",2000).put("owner_package","com.android.shell"));}
                if(fault.equals("home_display_present")){
                    ids.put(528);infos.put(new JSONObject().put("display_id",528).put("name","SYNTHETIC_PRESENT_HOME_DISPLAY")
                            .put("unique_id","synthetic:home:528").put("type",5).put("state",2).put("flags",0)
                            .put("owner_uid",0).put("owner_package",JSONObject.NULL));
                }
            }
            if(fault.equals("raw_changed"))data.put("recents_after",recentRaw().replace("Task{9198a05 #3279","Task{9198a06 #3279"));
            if(fault.equals("wrong_target"))data.put("target_sha256",Home243FixtureSupport.repeat('c'));
            if(fault.equals("wrong_start"))data.put("started_elapsed_ms",began-1);
            if(fault.equals("wrong_deadline"))data.put("deadline_elapsed_ms",deadline+1);
            if(fault.equals("expired"))now=deadline;
            if(fault.equals("stale"))now=began+1500;
            return PublicRetiredForeignObservation.live(target,census,data,observed,observed,parser,clock);
        }
        ProfileTaskPolicy.Snapshot rawSnapshot()throws Exception{
            List<ProfileTaskPolicy.Root> list=new ArrayList<ProfileTaskPolicy.Root>();for(PublicRetiredForeignObservation.TaskRow r:rows())list.add(r.root);
            return new ProfileTaskPolicy.Snapshot(list).withResolvedActivity(TARGET,activity()).withPhysicalActivityReader(deadline->activities()).withRetainedReader(this::foreign);
        }
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            if(failPolicy)throw new IOException("SCOPED_POLICY_UNAVAILABLE");
            insideScope=true;try{return PublicDormantRecentRead.physicalScope(recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now);}
            finally{insideScope=false;}
        }
        public ProfileTaskPolicy.Snapshot retirementOwnershipSnapshot()throws Exception{rawReads++;return rawSnapshot();}
        public ExplicitProfileTarget recheck(boolean ready){return TARGET;}
        public ProfileTaskPolicy.Activity resolvedLaunchActivity(){return activity();}
        public void guard(){}public long now(){return now;}public Object newCookie(){return new Object();}
        public ProfileTaskPolicy.Recents recents(){throw new AssertionError("NO_PRIVATE_RECENTS");}
        public String publicRecentsDump()throws Exception{if(historyThrow)throw new IOException("AUTHORED_FIRST_HISTORY_TIMEOUT");return recentRaw();}
        public long publicHistoryDeadline(){return now+1000;}
        public List<BackgroundOwnedSingleTask.Task> roots(){return root?Collections.singletonList(rootRow()):Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){yes(rootToken==token,"original root capability");return app&&!(normalTimeoutAfterReturned&&removeReturned)?Collections.singletonList(leafRow()):Collections.emptyList();}
        public void createRoot(Object cookie){yes(!root,"root must be newly created");rootCookie=cookie;root=true;}
        public void bindRoot(Object token,Object cookie){yes(rootToken==token,"root token bind");launchCookie=cookie;}
        public void removeLeaf(Object token){yes(leafToken==token,"only owned leaf removal");removes++;removeReturned=true;
            if(!transientEmpty&&!normalTimeoutAfterReturned){app=recent=false;}}
        public boolean deleteRoot(Object token){yes(rootToken==token&&!app,"only exact empty root deletion");deletes++;root=false;return true;}
        public void pause(){now+=20;if(removeReturned&&transientEmpty&&++pausesAfterRemove>=3)app=recent=false;
            if(removeReturned&&normalTimeoutAfterReturned&&++normalReturnedPauses>=2){app=recent=false;now=normalDeadline+1;}}
        ProfileOwnedTask.RetiredDisplay handle(final long end){return new ProfileOwnedTask.RetiredDisplay(){
            public void beginFreshSample(long began,long deadline){yes(deadline<=end&&deadline-began<=1500,"original bounded census");}
            public void requireState(boolean before){yes(before==display,"synthetic original display phase");}
            public void requireState(boolean before,ProfileOwnedTask.RetainedPhysicalRead read)throws Exception{
                lastPhysicalRead=read;if(stalePhysical)now+=1500;
                Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
                facts.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,1,0,1224,2992));
                facts.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,1,2,1080,1272));
                Map<Integer,String> captured=PublicOwnGroupPhysicalFence.captureRetainedCleanup(activities(),saved.wm,facts,TARGET,read,now);
                yes(captured.size()==2,"complete production physical capture");physicalReads++;requireState(before);
                if(mutateHomeAfterFirstPhysical&&physicalReads==1)currentRecentOverride="Task{9198a06 #3279";
            }
            public void releaseOriginalHandle(){throw new AssertionError("BOUNDED_RELEASE_REQUIRED");}
            public void releaseOriginalHandle(long observed,long deadline){yes(deadline==end&&now<end&&now-observed<1500,"original release deadline");
                yes(display&&!root&&!app&&!recent,"only empty owned display release");releases++;display=false;}
            public void awaitAbsent(){yes(!display,"owned display absent");}
        };}
        void failBeforeObserve()throws Exception{failPolicy=true;reject("SCOPED_POLICY_UNAVAILABLE",()->owner.retire(now+1000));failPolicy=false;
            yes(!owner.cleanupKnown()&&removes==0&&deletes==0&&releases==0,"business remains failed without effects");}
        void cleanup()throws Exception{long d=now+1000;owner.cleanupRetained(d,handle(d));}
        void assertUntouched(){yes(!owner.cleanupKnown(),"business failure not rewritten");yes(recentRaw().equals(saved.recent+(priorDormant?dormantRaw():"")),"complete original unrelated recents and old alias history preserved");
            yes(activities().equals(saved.activities),"complete original unrelated ATM preserved");
            yes(removes==1&&deletes==1&&releases==1,"exactly one owned effect per resource");yes(physicalReads>=6&&foreignReads>=physicalReads,"fresh proof per physical sample");}
    }
    public static void main(String[] args)throws Exception{
        final Path dir=Paths.get(args[1]);final boolean candidate=args[0].equals("candidate");
        test("saved HOME3279/display528 and hidden labels survive full retained cleanup",()->{
            Rig r=new Rig(dir);String original=new JSONObject(r.history.evidence()).toString();r.failBeforeObserve();
            if(candidate){r.cleanup();r.assertUntouched();yes(original.equals(new JSONObject(r.history.evidence()).toString()),"failed baseline never mutated");
                reject(()->r.lastPhysicalRead.raw(TARGET,r.now));}
            else{reject("PROFILE_RETAINED_CLEANUP_NOT_ELIGIBLE",()->r.cleanup());yes(r.removes==0&&r.deletes==0&&r.releases==0,"baseline has no cleanup capability");}
        });
        test("returned leaf is not removed twice after ordinary cleanup deadline",()->{
            Rig r=new Rig(dir);yes(r.owner.observe(),"real first history captures leaf");
            r.normalTimeoutAfterReturned=true;r.normalDeadline=r.now+1000;
            reject(()->r.owner.retire(r.normalDeadline));
            yes(!r.owner.cleanupKnown()&&r.removes==1&&r.deletes==0&&r.releases==0
                    &&!r.app&&!r.recent&&r.normalReturnedPauses>=2,"returned removal and original deadline failure retained");
            r.normalTimeoutAfterReturned=false;String failed=new JSONObject(r.history.evidence()).toString();
            if(candidate){r.cleanup();r.assertUntouched();yes(failed.equals(new JSONObject(r.history.evidence()).toString()),"old failure history unchanged");}
            else{reject("PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED",()->r.cleanup());
                yes(r.removes==1&&r.deletes==0&&r.releases==0,"baseline loses typed HOME join before remaining effects");}
        });
        if(candidate){
            test("saved foreign history survives returned empty-leaf transient",()->{
                Rig r=new Rig(dir);r.transientEmpty=true;r.failBeforeObserve();r.cleanup();r.assertUntouched();yes(r.pausesAfterRemove>=3,"waited for complete task absence");
            });
            test("leaf captured before first history timeout is retained without changing failure",()->{
                Rig r=new Rig(dir);r.historyThrow=true;reject("AUTHORED_FIRST_HISTORY_TIMEOUT",()->r.owner.observe());r.historyThrow=false;
                r.failBeforeObserve();r.cleanup();r.assertUntouched();
            });
            for(String fault:Arrays.asList("missing","raw_changed","wrong_target","wrong_start","wrong_deadline","expired","stale","home_display_present"))test("fresh current foreign proof rejects "+fault,()->{
                Rig r=new Rig(dir);r.failBeforeObserve();r.foreignFault=fault;Exception e=reject(()->r.cleanup());
                yes(e.getMessage()!=null,"named refusal");refusalCodes.put(fault,e.getMessage());
                String expected=fault.equals("missing")?"PUBLIC_RETAINED_CURRENT_READER_UNAVAILABLE"
                        :fault.equals("wrong_target")?"RETIRED_SOURCE_BINDING"
                        :fault.equals("wrong_start")||fault.equals("wrong_deadline")?"PUBLIC_RETAINED_CURRENT_READ_SCOPE"
                        :fault.equals("expired")||fault.equals("stale")?"RETIRED_ORIGINAL_READ_DEADLINE"
                        :fault.equals("home_display_present")?"RETIRED_DM_CANDIDATE_PRESENT":null;
                yes(expected==null||expected.equals(e.getMessage()),"expected targeted guard "+expected+" got "+e);
                yes(r.removes==0&&r.deletes==0&&r.releases==0,"invalid fresh proof causes zero effects");
            });
            test("new raw with altered HOME identity cannot borrow prior proof",()->{
                Rig r=new Rig(dir);r.failBeforeObserve();r.mutateHomeAfterFirstPhysical=true;reject(()->r.cleanup());
                yes(r.physicalReads==1&&r.removes==0&&r.deletes==0&&r.releases==0,"changed protected history refuses before effects");
            });
            test("expired physical carrier cannot reuse validated foreign proof",()->{
                Rig r=new Rig(dir);r.failBeforeObserve();r.stalePhysical=true;reject(()->r.cleanup());
                yes(r.removes==0&&r.deletes==0&&r.releases==0,"stale carrier grants no effects");
            });
        }
        test("old detached alias history survives full pre-leaf retained cleanup with actual foreign HOME shape",()->{
            Rig r=new Rig(dir,true);r.failBeforeObserve();r.cleanup();r.assertUntouched();
            JSONObject h=new JSONObject(r.history.evidence());JSONArray old=h.getJSONArray("preserved_target_dormant_records");
            Map<Integer,JSONObject> parsed=PublicProfileRecentHistory.terminalDormantRecords(old,TARGET,
                    Collections.singleton(500),new HashSet<Integer>(Arrays.asList(200,300)),7);
            yes(parsed.size()==1&&REAL.equals(parsed.get(500).getString("activity_component")),"recorded alias-real relation validated without minting live authority");
            JSONObject binding=parsed.get(500).getJSONObject("resolved_launch_affinity");
            yes(binding.getBoolean("serialized_value_grants_authority")==false,"recorded data not authority");
            binding.put("real_activity_component","com.qiyi.video/fixture.WrongReal");
            reject("PROFILE_AFFINITY_RECORDED_COMPONENTS",()->PublicProfileRecentHistory.terminalDormantRecords(old,TARGET,
                    Collections.singleton(500),new HashSet<Integer>(Arrays.asList(200,300)),7));
        });
        test("alias dormant history cannot use a snapshot lacking the actual PM relation",()->{
            Rig r=new Rig(dir,true);r.root=r.app=r.recent=r.display=false;ProfileTaskPolicy.Snapshot current=r.rawSnapshot();
            ProfileTaskPolicy.Snapshot missing=new ProfileTaskPolicy.Snapshot(current.roots)
                    .withPhysicalActivityReader(d->r.activities()).withRetainedReader(r::foreign);
            reject("DORMANT_RECENT_FULL_CURRENT_IDENTITY",()->PublicProfileRecentHistory.currentTargetHistory(
                    r.recentRaw(),TARGET,missing,r.now,r.now+1000,()->r.now));
            yes(r.removes==0&&r.deletes==0&&r.releases==0,"missing relation has no effects");
        });
        JSONObject result=new JSONObject().put("passed",true).put("cases",cases).put("assertions",checks).put("phone_operations",0)
                .put("refusal_codes",refusalCodes).put("fixture_origin","Saved complete phone raw + explicitly synthetic Binder/DM/clock/new owned app rows")
                .put("production_origin",ProfileOwnedTask.class.getProtectionDomain().getCodeSource().getLocation().toString())
                .put("physical_origin",PublicOwnGroupPhysicalFence.class.getProtectionDomain().getCodeSource().getLocation().toString())
                .put("foreign_origin",PublicRetiredForeignObservation.class.getProtectionDomain().getCodeSource().getLocation().toString());
        System.out.println(result.toString());
    }
}
