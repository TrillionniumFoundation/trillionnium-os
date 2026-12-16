package org.trillionnium.hepta.background;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import static org.trillionnium.hepta.background.ProfileTransient255FixtureSupport.*;

/** HOST regression: exact saved raw, constructed Binder rows and clock.
 * Exercises the production currentRecentsOnce implementation and complete history
 * decoder. No Android Binder call, phone operation or real elapsed-time claim. */
public final class CurrentHistorySnapshot256Regression {
    private static final String GENERATION="10000000-0000-4000-8000-000000000001";
    private static final String REQUEST="10000000-0000-4000-8000-000000000002";
    private static final Method READ;
    static {
        try {
            READ=ProfileOwnedTask.class.getDeclaredMethod("currentRecentsOnce",
                    BackgroundOwnedSingleTask.Task.class,BackgroundOwnedSingleTask.Task.class,
                    ProfilePermissionTransient.Proof.class,boolean.class,long.class,long.class);
            READ.setAccessible(true);
        }catch(Exception e){throw new ExceptionInInitializerError(e);}
    }
    static final class Platform implements ProfileOwnedTask.Platform {
        final Sample sample;
        int ordinarySnapshots,currentHistorySnapshots,recentsReads,activityReads,retainedReads;
        long afterRaw=-1;
        String physicalActivities;
        PublicProfileRecentHistory.Baseline history;
        Platform(Sample sample){this.sample=sample;physicalActivities=sample.activities;}
        ProfileTaskPolicy.Snapshot raw()throws Exception{
            List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(PublicRetiredForeignObservation.TaskRow row:sample.rows)rows.add(row.root);
            return new ProfileTaskPolicy.Snapshot(rows)
                    .withPhysicalActivityReader(deadline->{activityReads++;return physicalActivities;})
                    .withRetainedReader((census,target,started,deadline,clock,parser)->{
                        retainedReads++;
                        return PublicRetiredForeignObservation.live(target,census,sample.data(census),
                                sample.rows,sample.rows,parser,clock);
                    });
        }
        public ProfileInstallation recheck(boolean ready){return TARGET;}
        public void guard(){}
        public long now(){return sample.now[0];}
        public Object newCookie(){return new Object();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{
            ordinarySnapshots++;
            ProfileTaskPolicy.Snapshot live=raw();
            String recent=publicRecentsDump();
            return PublicDormantRecentRead.physicalScope(recent,TARGET,live,1000,2500,this::now);
        }
        public ProfileTaskPolicy.Snapshot currentHistorySnapshot()throws Exception{
            currentHistorySnapshots++;return raw();
        }
        public ProfileTaskPolicy.Recents recents()throws Exception{throw new AssertionError("UNEXPECTED_LEGACY_RECENTS");}
        public String publicRecentsDump(){
            recentsReads++;
            if(afterRaw>=0)sample.now[0]=afterRaw;
            return sample.recent;
        }
        public long publicHistoryDeadline(){return 2500;}
        public List<BackgroundOwnedSingleTask.Task> roots(){return Collections.emptyList();}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){return Collections.emptyList();}
        public void createRoot(Object cookie){throw new AssertionError("UNEXPECTED_EFFECT");}
        public void bindRoot(Object root,Object cookie){throw new AssertionError("UNEXPECTED_EFFECT");}
        public void removeLeaf(Object token){throw new AssertionError("UNEXPECTED_EFFECT");}
        public boolean deleteRoot(Object token){throw new AssertionError("UNEXPECTED_EFFECT");}
        public void pause(){throw new AssertionError("UNEXPECTED_WAIT");}
    }
    static ProfileOwnedTask owner(Platform platform)throws Exception{
        // A physical-only saved observation has no current-read capability.
        // Construct the baseline through the production full currentAbsence
        // path, with the same live readers later used by currentRecentsOnce.
        PublicProfileRecentHistory.Snapshot admitted=PublicProfileRecentHistory.currentAbsence(
                platform.sample.recent,TARGET,platform.raw(),1000,2500,platform::now);
        PublicProfileRecentHistory.Baseline history=new PublicProfileRecentHistory.Baseline(admitted,platform.now());
        platform.history=history;
        platform.ordinarySnapshots=platform.currentHistorySnapshots=platform.recentsReads=0;
        platform.activityReads=platform.retainedReads=0;
        check(history.requiresCurrentRead(),"COMPLETE_CURRENT_HISTORY_REQUIRED");
        return new ProfileOwnedTask(platform,TARGET,GENERATION,REQUEST,584,history);
    }
    static ProfileTaskPolicy.Recents read(ProfileOwnedTask owner,long began,long deadline)throws Exception{
        try{return (ProfileTaskPolicy.Recents)READ.invoke(owner,null,null,null,false,began,deadline);}
        catch(InvocationTargetException failure){
            Throwable cause=failure.getCause();
            if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;
            throw failure;
        }
    }
    public static void main(String[] args)throws Exception{
        Path samples=Paths.get(args[0]),jar=Paths.get(args[1]).toRealPath(),output=Paths.get(args[3]);
        final boolean candidate="candidate".equals(args[2]);
        check(candidate||"baseline".equals(args[2]),"MODE");
        for(Class<?> type:new Class<?>[]{ProfileOwnedTask.class,PublicProfileRecentHistory.class,PublicDormantRecentRead.class}){
            check(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),
                    "PRODUCTION_CLASS_ORIGIN");
        }
        final List<Object> counts=new ArrayList<Object>();
        for(String phase:new String[]{"before-tap","after-tap"}){
            test(phase+"_complete_current_history_single_projection",()->{
                Platform platform=new Platform(new Sample(samples,phase));
                ProfileOwnedTask owned=owner(platform);
                ProfileTaskPolicy.Recents result=read(owned,1000,2500);
                check(result!=null,"COMPLETE_CURRENT_HISTORY_RETURNED");
                check(platform.ordinarySnapshots==(candidate?0:1),"ORDINARY_SNAPSHOT_COUNT");
                check(platform.currentHistorySnapshots==(candidate?1:0),"CURRENT_HISTORY_SNAPSHOT_COUNT");
                check(platform.recentsReads==(candidate?1:2),"CURRENT_RECENTS_READ_COUNT");
                check(platform.activityReads==(candidate?1:2),"COMPLETE_ACTIVITY_READ_COUNT");
                check(platform.retainedReads==(candidate?1:2),"COMPLETE_RETAINED_FOREIGN_READ_COUNT");
                Map<String,Object> row=new LinkedHashMap<String,Object>();
                row.put("phase",phase);row.put("ordinary_snapshots",platform.ordinarySnapshots);
                row.put("current_history_snapshots",platform.currentHistorySnapshots);
                row.put("recents_reads",platform.recentsReads);row.put("activity_reads",platform.activityReads);
                row.put("retained_foreign_reads",platform.retainedReads);counts.add(row);
            });
        }
        test("original_deadline_still_rejects",()->{
            Platform platform=new Platform(new Sample(samples,"before-tap"));ProfileOwnedTask owned=owner(platform);
            platform.afterRaw=2499;
            reject("DORMANT_RECENT_READ_STALE",()->read(owned,1000,2499));
        });
        test("same_read_1500ms_limit_still_rejects",()->{
            Platform platform=new Platform(new Sample(samples,"before-tap"));ProfileOwnedTask owned=owner(platform);
            platform.afterRaw=2500;
            reject("DORMANT_RECENT_READ_STALE",()->read(owned,1000,3000));
        });
        test("raw_projection_failure_is_not_admitted",()->{
            Platform platform=new Platform(new Sample(samples,"before-tap"));ProfileOwnedTask owned=owner(platform);
            String before="\n    * TaskFragment{ef85d09 mode=fullscreen organizerUid=1010486 organizerProc=com.tencent.mm}";
            String after="\n    * TaskFragment{ef85d09 mode=fullscreen organizerUid=1010487 organizerProc=com.tencent.mm}";
            check(platform.physicalActivities.indexOf(before)>=0
                    &&platform.physicalActivities.indexOf(before)==platform.physicalActivities.lastIndexOf(before),
                    "UNIQUE_FOREIGN_FRAGMENT_MUTATION");
            platform.physicalActivities=platform.physicalActivities.replace(before,after);
            reject(null,()->read(owned,1000,2500));
            check(Boolean.valueOf(candidate).equals(field(platform.history,"failed")),"EXPECTED_HISTORY_LATCH_PATH");
        });
        int failures=0;for(Object value:results)if(!Boolean.TRUE.equals(((Map<?,?>)value).get("passed")))failures++;
        JSONObject report=new JSONObject().put("schema","hepta256.current-history-single-projection-regression.v1")
                .put("mode",args[2]).put("passed",failures==0).put("cases",results.size()).put("assertions",checks)
                .put("results",results).put("read_counts",counts).put("phone_operations",0).put("model_executions",0)
                .put("actual_android_binder_executed",false).put("saved_raw_nearby_not_checker_instant",true)
                .put("synthetic_binder_and_clock",true).put("negative_clock_values_authored",true)
                .put("deadline_extended",false).put("performance_wall_time_measured",false);
        Files.write(output,(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(report);if(failures>0)System.exit(1);
    }
}
