package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;

/** Typed deterministic IO exercises the unchanged production consumer chain.
 * Saved raw inputs are syntax/attachment diagnostics only, never fresh proof. */
public final class DetachedHiddenIntegration {
    static final int HIDDEN=9010;
    static final String LABEL="Task{face9010 #9010 type=standard A=1010492:org.example.foreign}";
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;
    interface Work {void run()throws Exception;}
    static void yes(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{
        work.run();Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);row.put("passed",true);cases.add(row);
        System.out.println("PASS "+name);
    }
    static String refused(Work work)throws Exception{
        try{work.run();throw new AssertionError("invalid observation was accepted");}
        catch(IllegalArgumentException|ProfileTaskPolicy.Refusal expected){
            yes(expected.getMessage()!=null,"explicit refusal");return expected.getMessage();
        }
    }
    static void reject(String expected,Work work)throws Exception{
        String got=refused(work);yes(expected.equals(got),"expected "+expected+", got "+got);
    }
    static final class Rig implements PublicRetiredForeignObservation.Source {
        final RetiredReadIntegration.Rig base;
        Consumer<JSONObject> mutation;
        boolean mainChanges;
        int calls;
        PublicRetiredForeignObservation.Read read;
        PublicOwnGroupPhysicalFence.RecentCensus original;
        Rig()throws Exception{
            base=new RetiredReadIntegration.Rig(true,false,false);
            int cut=base.raw.indexOf("  * Recent #2:");yes(cut>0,"fixture terminal foreign record");
            base.raw=base.raw.substring(0,cut).replace("  Recent tasks:\n","mHiddenTasks=["+LABEL+"]\n  Recent tasks:\n");
        }
        void label(String value){base.raw=base.raw.replace(LABEL,value);}
        ProfileTaskPolicy.Snapshot live()throws Exception{
            List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();
            for(PublicRetiredForeignObservation.TaskRow row:base.rows)roots.add(row.root);
            return new ProfileTaskPolicy.Snapshot(roots).withPhysicalActivityReader(until->base.activities).withRetainedReader(this);
        }
        PublicProfileRecentHistory.Snapshot absence()throws Exception{
            return PublicProfileRecentHistory.currentAbsence(base.raw,base.target,live(),1000,2000,()->base.now[0]);
        }
        public PublicRetiredForeignObservation.Read read(PublicOwnGroupPhysicalFence.RecentCensus original,ProfileInstallation target,
                long started,long deadline,LongSupplier clock,PublicRetiredForeignObservation.Parser parser)throws Exception{
            calls++;this.original=original;
            yes(original.fragmentRead!=null,"complete initial ATM carrier");
            if(mainChanges){
                base.switchMainApp();
                // switchMainApp appended index 3 to a two-record fixture.
                base.raw=base.raw.replace("  * Recent #3:","  * Recent #2:");
            }
            Set<Integer> displays=PublicRetiredForeignObservation.candidateDisplays(original,target,10481);
            JSONObject data=new JSONObject().put("target_sha256",target.sha256).put("recents_sha256",original.rawSha256)
                    .put("original_activities_sha256",ProfileIdentity.sha(original.fragmentRead.raw)).put("owner_uid",10481)
                    .put("started_elapsed_ms",started).put("finished_elapsed_ms",clock.getAsLong()).put("deadline_elapsed_ms",deadline)
                    .put("display_before",RetiredReadIntegration.displayTable(displays)).put("display_after",RetiredReadIntegration.displayTable(displays))
                    .put("tasks_before",PublicRetiredForeignObservation.rowData(base.rows)).put("tasks_after",PublicRetiredForeignObservation.rowData(base.rows))
                    .put("candidate_token_equal",new JSONArray())
                    .put("recents_before",base.raw).put("activities",base.activities).put("window_displays",base.windows)
                    .put("window_details",base.details).put("recents_after",base.raw);
            if(mutation!=null)mutation.accept(data);
            read=PublicRetiredForeignObservation.live(target,original,data,base.rows,base.rows,parser,clock);return read;
        }
    }
    static void successful(Rig r)throws Exception{
        PublicProfileRecentHistory.Snapshot history=r.absence();
        yes(r.calls==1&&history!=null&&r.read!=null,"complete retained read used");
        yes(r.original.hiddenLabels.get(HIDDEN).equals(LABEL)&&r.original.allIds.contains(HIDDEN),"hidden original retained");
        yes(r.read.hidden(HIDDEN,LABEL),"exact label admitted by complete read");
        yes(!r.read.hidden(HIDDEN,LABEL.replace("face9010","face9011")),"token cannot rebind");
        yes(!r.read.scoped(r.base.target,HIDDEN),"unlocated label grants no task scope");
        Map<String,Object> evidence=r.read.evidence();
        yes(Boolean.FALSE.equals(evidence.get("foreign_hidden_object_death_claimed")),"no object lifetime claim");
        yes(Boolean.FALSE.equals(evidence.get("foreign_hidden_task_scope_granted")),"no foreign task scope");
        yes(Boolean.FALSE.equals(evidence.get("serialized_data_grants_effect_authority")),"no effect authority");
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==1||args.length==4,"mode plus optional complete saved recents/ATM/WM paths");
        boolean candidate="candidate".equals(args[0]);yes(candidate||"baseline".equals(args[0]),"explicit mode");
        if(!candidate){
            test("original239 rejects hidden-only foreign row before retained reader",()->{
                Rig r=new Rig();reject("DORMANT_RECENT_UNRESOLVED_PROFILE_LABEL",()->r.absence());
                yes(r.calls==0,"baseline missing discovery edge reproduced");
            });result(candidate);return;
        }
        test("complete hidden-only read reaches unchanged Dormant and History guards",()->successful(new Rig()));
        test("new unrelated main-screen task is preserved during retained read",()->{Rig r=new Rig();r.mainChanges=true;successful(r);});
        test("two hidden rows retain exact membership without scope",()->{
            Rig r=new Rig();String second="Task{face9011 #9011 type=standard A=1010492:org.example.foreign}";
            r.base.raw=r.base.raw.replace("mHiddenTasks=["+LABEL+"]","mHiddenTasks=["+LABEL+", "+second+"]");
            successful(r);yes(r.read.hidden(9011,second)&&!r.read.scoped(r.base.target,9011),"second exact row retained");
        });
        test("target UID in hidden affinity refuses",()->{Rig r=new Rig();r.label(LABEL.replace("1010492","1010367"));refused(()->r.absence());});
        test("target package with different UID refuses",()->{Rig r=new Rig();r.label(LABEL.replace("org.example.foreign","ctrip.android.view"));refused(()->r.absence());});
        test("owner package in hidden label refuses",()->{Rig r=new Rig();r.label(LABEL.replace("org.example.foreign","org.trillionnium.hepta.local"));refused(()->r.absence());});
        test("owner app ID in profile with another package refuses",()->{Rig r=new Rig();r.label(LABEL.replace("1010492","1010481"));refused(()->r.absence());});
        test("same target package under stale UID refuses",()->{Rig r=new Rig();r.label(LABEL.replace("1010492:org.example.foreign","1010499:ctrip.android.view"));refused(()->r.absence());});
        test("duplicate hidden task identity refuses",()->{Rig r=new Rig();r.base.raw=r.base.raw.replace("mHiddenTasks=["+LABEL+"]","mHiddenTasks=["+LABEL+", "+LABEL+"]");refused(()->r.absence());});
        test("hidden task token reused by full Recent refuses",()->{Rig r=new Rig();r.label(LABEL.replace("face9010","aa"));refused(()->r.absence());});
        test("hidden token changes between current brackets refuse",()->{Rig r=new Rig();r.mutation=d->d.put("recents_after",d.getString("recents_after").replace("face9010","face9012"));refused(()->r.absence());});
        test("hidden UID changes between current brackets refuse",()->{Rig r=new Rig();r.mutation=d->d.put("recents_after",d.getString("recents_after").replace("1010492","1010493"));refused(()->r.absence());});
        test("hidden membership removed in after bracket refuses",()->{Rig r=new Rig();r.mutation=d->d.put("recents_after",d.getString("recents_after").replace("mHiddenTasks=["+LABEL+"]\n",""));refused(()->r.absence());});
        test("hidden membership added in after bracket refuses",()->{
            Rig r=new Rig();r.mutation=d->d.put("recents_after",d.getString("recents_after").replace("mHiddenTasks=["+LABEL+"]",
                    "mHiddenTasks=["+LABEL+", Task{face9011 #9011 type=standard A=1010492:org.example.foreign}]") );refused(()->r.absence());
        });
        test("current ATM hidden task attachment refuses",()->{
            Rig r=new Rig();r.base.activities=r.base.activities.replace("\nActivityTaskSupervisor state:",
                    "  * Task{face9010 #9010 type=standard A=1010492:org.example.foreign U=10 visible=false visibleRequested=false mode=fullscreen sz=0}\n\nActivityTaskSupervisor state:");
            refused(()->r.absence());
        });
        test("WM task attachment on physical display refuses",()->{
            Rig r=new Rig();r.base.windows+="  * Task{face9010 #9010 type=standard A=1010492:org.example.foreign U=10 visible=false mode=fullscreen sz=0}\n";
            refused(()->r.absence());
        });
        test("WM fragment reuses hidden task token refuses",()->{
            Rig r=new Rig();r.base.windows+="  * TaskFragment{face9010 mode=fullscreen organizerUid=1010492 organizerProc=org.example.foreign}\n";
            refused(()->r.absence());
        });
        test("unsupported WM TaskFragment shape cannot disappear from complete census",()->{
            Rig r=new Rig();r.base.windows+="  * TaskFragment unsupported face9010\n";
            reject("RETIRED_FOREIGN_WM_HIDDEN_CONTAINER_CENSUS",()->r.absence());
        });
        test("unknown WM Task container cannot disappear from complete census",()->{
            Rig r=new Rig();r.base.windows+="  * TaskContainer{face9010 #9010}\n";
            reject("RETIRED_FOREIGN_WM_HIDDEN_CONTAINER_CENSUS",()->r.absence());
        });
        test("WM window attached to hidden task refuses",()->{
            Rig r=new Rig();r.base.details=r.base.details.replace("taskId=100","taskId=9010").replace("t100}","t9010}");refused(()->r.absence());
        });
        test("missing physical DM member refuses",()->{
            Rig r=new Rig();r.mutation=d->{d.getJSONObject("display_after").put("ids",new JSONArray(new int[]{0}));};refused(()->r.absence());
        });
        test("truncated current ATM hierarchy refuses",()->{
            Rig r=new Rig();r.mutation=d->d.put("activities",d.getString("activities").replace("ActivityTaskSupervisor state:","truncated"));refused(()->r.absence());
        });
        test("truncated full WM windows refuses",()->{Rig r=new Rig();r.base.details="WINDOW MANAGER WINDOWS (dumpsys window windows)\n";refused(()->r.absence());});
        test("extra serialized read field refuses",()->{Rig r=new Rig();r.mutation=d->d.put("unexpected",true);refused(()->r.absence());});
        test("candidate Binder membership cannot be forged in serialized table",()->{
            Rig r=new Rig();r.mutation=d->d.getJSONArray("tasks_after").getJSONObject(0).put("task_id",HIDDEN);refused(()->r.absence());
        });
        test("outer root or child membership still refuses",()->{
            Rig r=new Rig();successful(r);Set<Integer> attached=new LinkedHashSet<Integer>(r.live().allIds);attached.add(HIDDEN);
            reject("RETIRED_HIDDEN_OUTER_CURRENT_ATTACHED",()->r.read.requireAttached(attached));
        });
        test("owned root and owned leaf collisions still refuse",()->{
            Rig r=new Rig();successful(r);reject("RETIRED_HIDDEN_OWNED_COLLISION",()->r.read.outsideOwned(999,HIDDEN,-1));
            reject("RETIRED_HIDDEN_OWNED_COLLISION",()->r.read.outsideOwned(999,-1,HIDDEN));
        });
        test("recorded evidence replays labels but cannot grant live scope",()->{
            Rig r=new Rig();successful(r);PublicRetiredForeignObservation.Read recorded=PublicRetiredForeignObservation.recorded(new JSONObject(r.read.evidence()),r.base.target,r.original);
            yes(recorded.hidden(HIDDEN,LABEL),"recorded data remains exact");
            reject("RETIRED_RECORDED_SCOPE_FORBIDDEN",()->recorded.scoped(r.base.target,HIDDEN));
        });
        test("live observation expires under unchanged deadline",()->{
            Rig r=new Rig();successful(r);r.base.now[0]=2500;reject("RETIRED_ORIGINAL_READ_DEADLINE",()->r.read.scoped(r.base.target,HIDDEN));
        });
        test("live observation cannot cross thread",()->{
            Rig r=new Rig();successful(r);AtomicReference<Throwable> error=new AtomicReference<Throwable>();
            Thread other=new Thread(()->{try{r.read.scoped(r.base.target,HIDDEN);}catch(Throwable e){error.set(e);}});other.start();other.join();
            yes(error.get() instanceof IllegalArgumentException&&"RETIRED_RECORDED_SCOPE_FORBIDDEN".equals(error.get().getMessage()),"thread binding retained");
        });
        test("original detached full-record consumer still works",()->{
            RetiredReadIntegration.Rig r=new RetiredReadIntegration.Rig(true,false,false);PublicProfileRecentHistory.Snapshot h=r.absence();
            yes(r.strict(h).size()==2&&r.business(h).size()==2,"original full-record branch intact");
        });
        test("original detached-window method still requires display identity",()->{
            Rig r=new Rig();PublicRetiredForeignWindows.Observation o=PublicRetiredForeignWindows.observe(r.base.windows,r.base.details,
                    Collections.emptyMap(),Collections.emptyMap(),r.base.target.fullUid,r.base.target.packageName,10481,RetiredReadIntegration.OWNER);
            reject("RETIRED_FOREIGN_WM_DETACHED_SCOPE",()->o.requireDetachedHistory(Collections.emptySet(),Collections.singleton(HIDDEN),Collections.singleton("face9010")));
        });
        if(args.length==4)test("saved raw parser preserves ten historical labels without claiming freshness",()->{
            byte[] rb=Files.readAllBytes(Paths.get(args[1])),ab=Files.readAllBytes(Paths.get(args[2])),wb=Files.readAllBytes(Paths.get(args[3]));
            String recent=new String(rb,StandardCharsets.UTF_8),activities=new String(ab,StandardCharsets.UTF_8),windows=new String(wb,StandardCharsets.UTF_8);
            PublicOwnGroupPhysicalFence.RecentCensus c=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(recent);
            Map<Integer,DetachedForeignHiddenRead.Label> labels=DetachedForeignHiddenRead.candidates(c,activities,RetiredReadIntegration.target(),10481);
            yes(labels.size()==10&&c.records.size()==7&&c.allIds.size()==17,"historical memberships retained");
            DetachedForeignHiddenRead.activities(labels,activities);
            yes(c.rawSha256.equals(ProfileIdentity.sha(rb)),"original recents bytes retained");
            yes(windows.startsWith("WINDOW MANAGER DISPLAY CONTENTS"),"separate saved WM input identified, not complete current proof");
        });
        result(candidate);
    }
    static void result(boolean candidate){
        System.out.println("RESULT "+new JSONObject().put("schema","hepta.detached-hidden-source-integration.v1").put("candidate",candidate)
                .put("cases",new JSONArray(cases)).put("case_count",cases.size()).put("assertions",assertions).put("failed",0)
                .put("fixture_observations",true).put("phone_operations",0).put("device_absence_verified",false)
                .put("android_runtime_qualified",false).put("grants_action_authority",false));
    }
}
