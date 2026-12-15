#!/usr/bin/env python3
"""Preserve complete saved foreign raw while authoring the exact alias task pair."""
from pathlib import Path
import hashlib,json
b=Path(__file__).resolve().parent;src=b/'reference/RetainedForeignCombinationHostTest.java';s=src.read_text()
def c(a,z):
 global s
 if s.count(a)!=1:raise RuntimeError('fixture preimage '+a[:100])
 s=s.replace(a,z)
c('public final class RetainedForeignCombinationHostTest {','public final class AliasForeignCombinationHostTest {')
c('static final ProfileTarget TARGET=Home243FixtureSupport.TARGET;', '''static final ExplicitProfileTarget TARGET=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,"android.os.usertype.profile.MANAGED"),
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
    }''')
s=s.replace('1010999:ctrip.android.view','1010371:com.qiyi.video').replace('effectiveUid=1010999','effectiveUid=1010371')
c('final Home243FixtureSupport.Sample saved;','final Home243FixtureSupport.Sample saved;final boolean priorDormant;')
c('Rig(Path dir)throws Exception{','Rig(Path dir)throws Exception{this(dir,false);}\n        Rig(Path dir,boolean priorDormant)throws Exception{this.priorDormant=priorDormant;')
c('PublicProfileRecentHistory.Snapshot first=PublicProfileRecentHistory.currentAbsence(\n                    recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now);',
  'PublicProfileRecentHistory.Snapshot first=priorDormant?PublicProfileRecentHistory.currentTargetHistory(\n                    recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now):PublicProfileRecentHistory.currentAbsence(\n                    recentRaw(),TARGET,rawSnapshot(),now,now+1000,()->now);')
c('String r=saved.recent;','String r=saved.recent+(priorDormant?dormantRaw():"");')
c('if(recent)r+="  * Recent #7: Task{fcd900 #300 type=standard A=1010371:com.qiyi.video}\\n"',
  'if(recent)r+="  * Recent #"+(priorDormant?8:7)+": Task{fcd900 #300 type=standard A=1010371:com.qiyi.video}\\n"')
c('"    Activities=[ActivityRecord{fcd902 u10 "+COMPONENT+" t300}]\\n"','"    Activities=[ActivityRecord{fcd902 u10 "+REAL+" t300}]\\n"')
c('"    mActivityComponent="+COMPONENT+"\\n"','"    mActivityComponent="+REAL+"\\n"')
c('"      * Hist #0: ActivityRecord{fcd902 u10 "+COMPONENT+" t300}\\n"','"      * Hist #0: ActivityRecord{fcd902 u10 "+REAL+" t300}\\n"')
c('app?1:0,rootToken,Collections.singletonList(rootCookie),null,app?COMPONENT:null,app?COMPONENT:null,null,null,app,app);',
  'app?1:0,rootToken,Collections.singletonList(rootCookie),null,app?COMPONENT:null,app?REAL:null,null,null,app,app);')
c('leafToken,Collections.singletonList(launchCookie),COMPONENT,empty?null:COMPONENT,empty?null:COMPONENT,\n                    COMPONENT,null,!empty,!empty);',
  'leafToken,Collections.singletonList(launchCookie),COMPONENT,empty?null:COMPONENT,empty?null:REAL,\n                    REAL,COMPONENT,!empty,!empty);')
c('out.add(new PublicRetiredForeignObservation.TaskRow(200,7,0,app?1:0,app,app?COMPONENT:null,app?COMPONENT:null,',
  'out.add(new PublicRetiredForeignObservation.TaskRow(200,7,0,app?1:0,app,app?COMPONENT:null,app?REAL:null,')
c('new String[]{app?COMPONENT:"synthetic.fixture/EmptyRoot"}', 'new String[]{app?REAL:"synthetic.fixture/EmptyRoot"}')
c('return new ProfileTaskPolicy.Snapshot(list).withPhysicalActivityReader(deadline->activities()).withRetainedReader(this::foreign);',
  'return new ProfileTaskPolicy.Snapshot(list).withResolvedActivity(TARGET,activity()).withPhysicalActivityReader(deadline->activities()).withRetainedReader(this::foreign);')
c('public ProfileTarget recheck(boolean ready){return TARGET;}', '''public ExplicitProfileTarget recheck(boolean ready){return TARGET;}
        public ProfileTaskPolicy.Activity resolvedLaunchActivity(){return activity();}''')
c('yes(recentRaw().equals(saved.recent),"complete original unrelated recents preserved");',
  'yes(recentRaw().equals(saved.recent+(priorDormant?dormantRaw():"")),"complete original unrelated recents and old alias history preserved");')
needle='        String recentRaw(){'
c(needle,'''        String dormantRaw(){return "  * Recent #7: Task{fcd905 #500 type=standard A=1010371:com.qiyi.video}\\n"
                +"    userId=10 effectiveUid=1010371 mCallingUid=0\\n"
                +"    affinity=1010371:com.qiyi.video\\n"
                +"    autoRemoveRecents=false isPersistable=true activityType=1\\n"
                +"    intent={flg=0x18000000 cmp="+COMPONENT+"}\\n"
                +"    taskId=500 rootTaskId=500\\n"
                +"    hasChildPipActivity=false\\n    isPerceptible=false\\n    Activities=[]\\n"
                +"    mActivityComponent="+REAL+"\\n"
                +"    lastActiveTime=1000 (inactive for 0s)\\n    lastDisplayId=6\\n";}
'''+needle)
needle='        JSONObject result=new JSONObject().put("passed",true)'
c(needle,'''        test("old detached alias history survives full pre-leaf retained cleanup with actual foreign HOME shape",()->{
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
        JSONObject result=new JSONObject().put("passed",true)''')
out=b/'tests/org/trillionnium/hepta/background/AliasForeignCombinationHostTest.java';out.write_text(s)
meta={'input':{'path':str(src),'sha256':hashlib.sha256(src.read_bytes()).hexdigest()},'output':{'path':str(out),'sha256':hashlib.sha256(out.read_bytes()).hexdigest()},'framework_binder_dm_and_owned_rows_synthetic':True,'saved_foreign_raw_unchanged':True}
(b/'FOREIGN-FIXTURE-ADAPTATION.json').write_text(json.dumps(meta,indent=2)+'\n');print(json.dumps(meta))
