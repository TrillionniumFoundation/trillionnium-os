package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;

/** Actual values and extracted verbatim automatic Start methods.
 * Android identity, preferences, model assets and schedule are the original
 * explicit host ports. Device clock producer executes on the host for two UI
 * integration rows, not on a phone; pure date rows use labelled synthetic samples. */
public final class NaturalEntrySelectionHostTest {
    private static final String C=NativeAppGoal.CTRIP_PACKAGE,N=BackgroundAutoTargetPreferences.NOTES;
    private static final String HASH=String.join("",Collections.nCopies(64,"a"));
    private static final String NONCE=String.join("",Collections.nCopies(32,"b")),RUNTIME=String.join("",Collections.nCopies(32,"c"));
    private static final List<String> names=new ArrayList<String>();private static int assertions;
    private static Path root;
    private interface Work {void run()throws Exception;}
    private static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    private static void test(String name,Work work)throws Exception{names.add(name);try{work.run();}catch(Throwable e){throw new AssertionError(name,e);}}
    private static void refuse(Work work)throws Exception{boolean rejected=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}check(rejected,"actual guard refusal required");}
    private static NativeAppGoal.DeviceDateBasis basis(String instant,long elapsed){
        long w=Instant.parse(instant).toEpochMilli();return NativeAppGoal.DeviceDateBasis.fromDeviceSamples(w,w+1,elapsed,elapsed+1,"Asia/Shanghai","Asia/Shanghai");
    }
    private static ProfileTarget profile(int user,String pkg){return new ProfileTarget(
        new ProfileIdentity(user,1000+user,0,ProfileIdentity.MANAGED),user*100000+10367,pkg,pkg+"/SyntheticActivity",7,
        Collections.singletonMap("base",HASH),Collections.singleton(HASH));}
    private static BackgroundAutoTargetPreferences.Entry flight(int user){
        return BackgroundAutoTargetPreferences.captureProfile(profile(user,C)).withModel(ModelProfile.LFM3);
    }
    private static BackgroundAutoTargetPreferences.Snapshot list(BackgroundAutoTargetPreferences.Entry... entries){
        return new BackgroundAutoTargetPreferences.Snapshot(true,Arrays.asList(entries));
    }
    private static final class Env implements AutoCloseable {
        final LocalProbeApplication app;final MainActivity ui;final BackgroundAutoTargetPreferences.Entry notes,flight;
        Env(String name,String owner)throws Exception{
            File directory=root.resolve(name).toFile();check(directory.mkdir(),"fresh case directory");android.system.Os.chmod(directory.getPath(),0700);
            File model=new File(directory,"model");check(model.mkdir(),"fresh model directory");android.system.Os.chmod(model.getPath(),0700);
            MobiMindPrivateFiles.writeNew(new File(model,"runtime-config.json"),RuntimeConfigTransaction.selected(ModelProfile.LFM3.id,"npu"));
            Files.write(new File(model,ModelProfile.LFM3.fileName).toPath(),new byte[]{1});
            app=new LocalProbeApplication(directory);app.getPackageManager().install(N,10490,"synthetic Notes signer".getBytes(StandardCharsets.UTF_8));
            notes=BackgroundAutoTargetPreferences.captureNotes(app);flight=flight(10);ProfileCatalogueClient.actual=flight.choice.profileTarget;
            ui=new MainActivity(app,list(notes,flight),owner);
        }
        public void close(){ProfileCatalogueClient.actual=null;app.modelSettings.close();app.model.close();}
    }
    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectory(root);
        final String owner="查后天上海到北京机票";
        final NativeAppGoal.DeviceDateBasis b=basis("2026-11-28T16:30:00Z",100);
        final BackgroundAutoTargetPreferences.Entry f=flight(10);
        test("relative_without_clock_is_not_an_automatic_match",()->{
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,list(f),TaskAuthorization.parse(owner));
            check(r.matches.isEmpty(),"legacy pure API has no implicit date");refuse(()->r.choose(null));
        });
        test("natural_query_uses_same_goal_from_preview_to_explicit_target",()->{
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,list(f),TaskAuthorization.parse(owner),b);
            check(r.choose(null)==f&&r.normalizedGoalPreview(f).contains("2026-12-01"),"same saved exact instance and date preview");
            r.requireDeviceDateCurrent(basis("2026-11-28T17:00:00Z",200));
            BackgroundAutoTargetResolver.StartSelection start=r.confirm(f,NONCE,RUNTIME,HASH);
            BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(owner,start);
            check(target.nativeGoal==start.nativeGoal&&target.nativeGoal.deviceDateBasis==b,"no reparse or clock after confirmation");
            check(target.effectivePackages.equals(Collections.singleton(C))&&target.profileTarget==f.choice.profileTarget,"same owned-profile value and singleton");
            check(target.nativeGoal.immutableOwner.equals(owner)&&!target.nativeGoal.toolCeiling.contains("submit"),"full original owner and narrow ceiling");
            check(target.nativeGoal.evidence().get("date_normalization").equals(start.evidence().get("date_normalization")),"one normalization evidence across original target");
            refuse(()->target.requireOwner("查明天上海到北京机票"));refuse(()->start.requireOwner("查明天上海到北京机票"));
        });
        test("different_date_basis_changes_automatic_provenance",()->{
            BackgroundAutoTargetResolver.Resolution a=BackgroundAutoTargetResolver.resolve(owner,list(f),TaskAuthorization.parse(owner),b);
            BackgroundAutoTargetResolver.Resolution z=BackgroundAutoTargetResolver.resolve(owner,list(f),TaskAuthorization.parse(owner),basis("2026-11-28T17:00:00Z",300));
            check(!a.confirm(f,NONCE,RUNTIME,HASH).sha256.equals(z.confirm(f,NONCE,RUNTIME,HASH).sha256),"same owner/saved list cannot substitute distinct device samples");
        });
        test("pending_normalization_requires_current_phone_date",()->{
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,list(f),TaskAuthorization.parse(owner),b);
            check(r.deviceDateCurrent(basis("2026-11-28T17:00:00Z",300)),"same date and later monotonic sample");
            check(!r.deviceDateCurrent(basis("2026-11-29T16:00:00Z",300)),"new phone date invalidates pending binding");
            refuse(()->r.requireDeviceDateCurrent(basis("2026-11-29T16:00:00Z",300)));
        });
        test("multiple_saved_instances_still_require_explicit_choice",()->{
            BackgroundAutoTargetPreferences.Entry second=flight(11);
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,list(f,second),TaskAuthorization.parse(owner),b);
            check(r.matches.size()==2,"two real entries remain distinguishable");refuse(()->r.choose(null));
            check(r.choose(second.instanceKey)==second,"explicit instance wins");
            refuse(()->r.confirm(flight(12),NONCE,RUNTIME,HASH));
        });
        test("manual_selected_app_not_inferred_from_date_phrase",()->{
            BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(owner,N,Collections.singleton(N),null,b);
            check(target.packageName.equals(N)&&target.nativeGoal==null,"manual initial Notes is never changed to Ctrip");
        });
        test("manual_ctrip_retains_full_clock_and_owner",()->{
            BackgroundTaskTarget target=BackgroundTaskTarget.resolveExplicitSelection(owner,C,Collections.singleton(C),f.choice.profileTarget,b);
            check(target.nativeGoal.deviceDateBasis==b&&target.automaticStart==null&&target.profileTarget==f.choice.profileTarget,"manual route binds same captured clock without auto authority");
            refuse(()->BackgroundTaskTarget.resolveExplicitSelection(owner,C,Collections.singleton(C),profile(10,ProfileTarget.XIAOMI),b));
        });
        test("natural_notes_match_only_saved_notes",()->{
            try(Env e=new Env("notes-match","写备忘录买牛奶")){
                BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve("写备忘录买牛奶",list(e.notes,e.flight),TaskAuthorization.parse("写备忘录买牛奶"));
                check(r.matches.size()==1&&r.choose(null)==e.notes,"natural note body is not a route selector");
                BackgroundTaskTarget target=BackgroundTaskTarget.resolveAutomaticSelection(r.owner,r.confirm(e.notes,NONCE,RUNTIME,HASH));
                check(target.nativeGoal==null&&target.packageName.equals(N),"original Notes task contract remains owner");
            }
        });
        test("complete_actual_ui_start_natural_note",()->{
            try(Env e=new Env("ui-note","记一下明天买牛奶")){
                check(e.ui.start()&&e.app.tasks.schedules==1,"one actual UI transaction reaches declared schedule port");
                check(e.app.tasks.selection.taskTarget.packageName.equals(N)&&e.app.tasks.owner.equals("记一下明天买牛奶"),"same original owner and saved Notes");
                TaskCompletionGate.Contract c=TaskCompletionGate.Contract.parse(e.app.tasks.owner,e.app.tasks.authorization);
                check(TaskCompletionGate.NOTES.equals(c.kind),"original Notes completion contract, not UNKNOWN");
                e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"no late duplicate schedule");
            }
        });
        test("complete_actual_clock_producer_ui_target_chain_on_host",()->{
            String text="帮我查明天上海飞北京最便宜机票";
            try(Env e=new Env("ui-flight",text)){
                long before=System.currentTimeMillis();check(e.ui.start()&&e.app.tasks.schedules==1,"actual clock producer and UI chain executed on host");
                NativeAppGoal g=e.app.tasks.selection.taskTarget.nativeGoal;long after=System.currentTimeMillis();
                check(g!=null&&g.deviceDateBasis!=null&&g.requestsLowestVerifiedDisplayedFare(),"retained normalized natural query and requested comparison");
                check(g.deviceDateBasis.wallMillis>=before&&g.deviceDateBasis.confirmedWallMillis<=after,"producer read current host clock through original phone-clock code; not a phone claim");
                check(g.departureDate.equals(g.deviceDateBasis.localDate.plusDays(1)),"only captured local date supplies tomorrow");
                check(g.immutableOwner.equals(text)&&e.app.tasks.selection.taskTarget.effectivePackages.equals(Collections.singleton(C)),"no OWNER rewrite or package expansion");
                e.ui.onLocalModelSettingsChanged();check(e.app.tasks.schedules==1,"one Start cannot reschedule");
            }
        });
        test("host_clock_producer_not_called_for_legacy_literal_owner",()->{
            check(NativeOwnerDateClock.forOwner("查一下2099年11月17日北京到上海的单程机票，1名成人")==null,"legacy flow does not obtain a new date authority");
            check(NativeOwnerDateClock.forOwner("写备忘录买牛奶")==null,"Notes body tomorrow is not a Ctrip date");
        });
        System.out.println("NATURAL_SELECTION_CASES="+names.size());
        System.out.println("NATURAL_SELECTION_ASSERTIONS="+assertions);
        System.out.println("NATURAL_SELECTION_PASSED synthetic_identity_and_schedule=true host_clock_producer=true phone_tested=false");
    }
}
