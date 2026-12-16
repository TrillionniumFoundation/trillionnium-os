package org.trillionnium.hepta.background;

import java.io.IOException;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/** Executes the actual complete ProfileOwnedTask class and actual wire/Back
 * validators. Existing Platform/history IO ports and retained-owner setup are
 * explicitly synthetic. No Android Binder, device, model or input execution. */
public final class GeneralWindowLifetime258HostTest {
    interface Work { void run() throws Exception; }
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static int assertions;
    static boolean candidate;
    static final String GENERATION="10000000-0000-4000-8000-000000000001";
    static final String REQUEST="10000000-0000-4000-8000-000000000002";
    static final String TOKEN="10000000-0000-4000-8000-000000000003";
    static final String TASK="10000000000000000000000000000001";
    static final String HASH=repeat('a',64);
    static final int DISPLAY=584,ROOT=900001,LEAF=900002,WINDOW=14,OWNER=10481;
    static final long START=1000000,LEASE=1500000,READ=1005500;
    static final String EMPTY_RECENTS="ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=fixture/Recents\nmFreezeTaskListReordering=false\n"
            +"mFreezeTaskListReorderingPendingTimeout=false\nmHiddenTasks=[]\n";
    static String repeat(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
    static void check(boolean value,String code){assertions++;if(!value)throw new AssertionError(code);}
    static void test(String name,Work work){Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){row.put("passed",false);row.put("exception",error.getClass().getName());row.put("message",String.valueOf(error.getMessage()));}cases.add(row);}
    static void reject(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("EXPECTED_REJECTION_"+code);}
        catch(AssertionError error){throw error;}
        catch(Exception error){check(code==null||code.equals(error.getMessage()),"WRONG_REJECTION_"+error.getMessage());}
    }
    static ProfileInstallation target(boolean explicit,long version){
        ProfileIdentity p=new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);
        Map<String,String> apks=Collections.singletonMap("base",HASH);Set<String> signers=Collections.singleton(repeat('b',64));
        return explicit?new ExplicitProfileTarget(p,1010383,"com.motorola.cn.calculator",
                "com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",version,apks,signers)
                :new ProfileTarget(p,1010383,ProfileTarget.CTRIP,ProfileTarget.CTRIP+"/ctrip.android.Main",version,apks,signers);
    }
    static BrokerProtocol.Config config(ProfileInstallation target,String generation,long expires,boolean general,boolean scoped)throws Exception{
        long ttl=general?GeneralAppContract.TTL_MS:100000;
        List<String> args=new ArrayList<String>(Arrays.asList("--socket","hepta-bg-"+generation,"--owner-uid",""+OWNER,
                "--generation",generation,"--allowed-packages",target.packageName,"--ttl-ms",""+ttl,"--expires-elapsed-ms",""+expires,
                target instanceof ExplicitProfileTarget?"--explicit-profile-target-v2":"--profile-target",target.wire()));
        if(scoped){PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope(TASK,HASH,generation,OWNER,target,expires-ttl,expires,1);
            args.add("--public-own-group-scope");args.add(scope.wire());args.add("--retained-cleanup-token-sha256");args.add(repeat('c',64));}
        if(general){GeneralAppTarget selected;
            if(target instanceof ExplicitProfileTarget){ExplicitProfileChoice choice=new ExplicitProfileChoice(target.profile,target.fullUid,target.packageName,target.component,target.versionCode,"Fixture");
                selected=GeneralAppTarget.additional(choice,(ExplicitProfileTarget)target);}
            else selected=GeneralAppTarget.known((ProfileTarget)target);
            args.add("--general-app-lease-v1");args.add(selected.wire());}
        return BrokerProtocol.Config.parse(args.toArray(new String[0]));
    }
    static void set(Object owner,String name,Object value)throws Exception{Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);f.set(owner,value);}
    static final class History implements ProfileOwnedTask.PublicRecentHistory {
        final Platform platform;int reads;boolean fail;
        History(Platform platform){this.platform=platform;}
        public void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            reads++;platform.trace.add("history");check(raw.equals(EMPTY_RECENTS)&&target.same(platform.target)&&root.token==platform.rootToken
                    &&leaf.token==platform.leafToken&&display==DISPLAY,"SYNTHETIC_HISTORY_IO_IDENTITY");if(fail)throw new IOException("FIXTURE_HISTORY_REFUSED");}
        public Set<Integer> observedIds(){return Collections.emptySet();}
        public Map<String,Object> evidence(){return Collections.emptyMap();}
    }
    static final class Platform implements ProfileOwnedTask.Platform {
        final ProfileInstallation target;final Object rootToken=new Object(),leafToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
        final List<String> trace=new ArrayList<String>();final History history=new History(this);
        long now=START,finish=START+1000;int guardCalls,effectCalls;boolean wrongToken,wrongUid;
        Platform(ProfileInstallation target){this.target=target;}
        public ProfileInstallation recheck(boolean ready){trace.add("recheck");return target;}
        public void guard(){trace.add("guard");if(++guardCalls%2==0)now=finish;}
        public long now(){trace.add("clock");return now;}
        public Object newCookie(){return new Object();}
        public ProfileTaskPolicy.Snapshot snapshot()throws Exception{trace.add("snapshot");return new ProfileTaskPolicy.Snapshot(Collections.singletonList(
            new ProfileTaskPolicy.Root(ROOT,DISPLAY,0,1,true,target.component,target.component,new int[]{LEAF},new int[]{10},new String[]{target.component},new int[][]{{0,0,1080,2400}})));}
        public ProfileTaskPolicy.Recents recents()throws Exception{trace.add("legacy-recents");return ProfileTaskPolicy.Recents.parse(EMPTY_RECENTS);}
        public String publicRecentsDump(){trace.add("recents");return EMPTY_RECENTS;}
        public long publicHistoryDeadline(){return READ;}
        BackgroundOwnedSingleTask.Task root(){return new BackgroundOwnedSingleTask.Task(ROOT,DISPLAY,0,-1,2000,target.fullUid,1,rootToken,
                Collections.singletonList(rootCookie),null,target.component,target.component,null,null,true,true);}
        BackgroundOwnedSingleTask.Task leaf(){int uid=wrongUid?target.fullUid+1:target.fullUid;return new BackgroundOwnedSingleTask.Task(LEAF,DISPLAY,10,ROOT,uid,uid,1,wrongToken?new Object():leafToken,
                Collections.singletonList(launchCookie),target.component,target.component,target.component,target.component,null,true,true);}
        public List<BackgroundOwnedSingleTask.Task> roots(){trace.add("roots");return Collections.singletonList(root());}
        public List<BackgroundOwnedSingleTask.Task> children(Object token){trace.add("children");check(token==rootToken,"RETAINED_ROOT_TOKEN");return Collections.singletonList(leaf());}
        void effect(){effectCalls++;throw new AssertionError("UNEXPECTED_SYNTHETIC_EFFECT");}
        public void createRoot(Object cookie){effect();}public void bindRoot(Object root,Object cookie){effect();}public void removeLeaf(Object token){effect();}
        public boolean deleteRoot(Object token){effect();return false;}public void pause(){effect();}
    }
    static ProfileOwnedTask owner(Platform platform,boolean history)throws Exception{
        ProfileOwnedTask value=new ProfileOwnedTask(platform,platform.target,GENERATION,REQUEST,DISPLAY,history?platform.history:null);
        set(value,"rootCookie",platform.rootCookie);set(value,"launchCookie",platform.launchCookie);
        set(value,"root",platform.root());set(value,"leaf",platform.leaf());set(value,"leafTokenId",TOKEN);
        for(String name:new String[]{"prepared","dispatchMarked","startAccepted"})set(value,name,true);
        platform.trace.clear();return value;
    }
    static WindowOwnership general(ProfileOwnedTask owner,BrokerProtocol.Config config,long deadline)throws Exception{
        Method method=ProfileOwnedTask.class.getMethod("windowForGeneralObservation",BrokerProtocol.Config.class,int.class,int.class,long.class);
        try{return (WindowOwnership)method.invoke(owner,config,WINDOW,LEAF,deadline);}
        catch(InvocationTargetException failure){Throwable cause=failure.getCause();if(cause instanceof Exception)throw(Exception)cause;if(cause instanceof Error)throw(Error)cause;throw failure;}
    }
    static void expectedWire(WindowOwnership proof,ProfileInstallation target,long observed,long expires){
        WindowOwnership expected=new WindowOwnership(target,GENERATION,DISPLAY,WINDOW,LEAF,ROOT,TOKEN,proof.proofId,10,10,target.fullUid,observed,expires);
        check(proof.wire().equals(expected.wire())&&proof.sha256.equals(expected.sha256),"EXACT_WIRE_FIELDS_AND_BYTES");
        check(WindowOwnership.fromWire(proof.wire(),target).wire().equals(proof.wire()),"WIRE_CANONICAL_ROUNDTRIP");
    }
    static GeneralAppBackRequest back(BrokerProtocol.Config config,WindowOwnership proof,long deadline)throws Exception{
        Map<String,Object> m=new LinkedHashMap<String,Object>();
        m.put("version",6L);m.put("op",GeneralAppBackRequest.OP);m.put("request_id",REQUEST);m.put("generation",GENERATION);
        m.put("deadline_elapsed_ms",deadline);m.put("package",config.profileTarget.packageName);m.put("target_sha256",config.profileTarget.sha256);
        m.put("display_scope_sha256",config.publicOwnGroupScope.sha256);m.put("window_id",(long)WINDOW);m.put("task_id",(long)LEAF);
        m.put("owner_task_id",TASK);m.put("owner_sha256",HASH);m.put("model_run_id",repeat('1',32));m.put("observation_id",repeat('2',32));
        m.put("graph_sha256",repeat('d',64));m.put("window_set_sha256",repeat('e',64));m.put("attempt_id","10000000-0000-4000-8000-000000000004");m.put("window_ownership_wire",proof.wire());
        GeneralAppBackRequest result=GeneralAppBackRequest.fromFields(m);result.authenticate(config);return result;
    }
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"MODE");Path product=Paths.get(args[1]).toRealPath();
        Map<String,String> origins=new LinkedHashMap<String,String>();
        for(Class<?> type:new Class<?>[]{ProfileOwnedTask.class,WindowOwnership.class,BrokerProtocol.class,GeneralAppBackRequest.class}){
            Path path=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();check(product.equals(path),"ACTUAL_PRODUCTION_CLASS_ORIGIN");origins.put(type.getName(),path.toString());}
        for(boolean explicit:new boolean[]{false,true}){
            final ProfileInstallation target=target(explicit,1);
            test((explicit?"explicit":"known")+"_legacy_api_original_request_clipped_wire",()->{
                Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);WindowOwnership proof=o.window(WINDOW,LEAF,READ);
                expectedWire(proof,target,START,READ);check(p.guardCalls==2&&p.history.reads==1&&p.effectCalls==0,"COMPLETE_READ_NO_EFFECT");
                reject("PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,DISPLAY,WINDOW,LEAF,READ));});
            test((explicit?"explicit":"known")+"_legacy_late_read_still_rejects",()->{
                Platform p=new Platform(target);p.finish=READ;ProfileOwnedTask o=owner(p,true);reject("PROFILE_WINDOW_DEADLINE",()->o.window(WINDOW,LEAF,READ));check(p.effectCalls==0,"NO_EFFECT");});
            if(candidate){
                test((explicit?"explicit":"known")+"_general_new_proof_independent_from_original_read_deadline",()->{
                    Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);BrokerProtocol.Config config=config(target,GENERATION,LEASE,true,true);
                    WindowOwnership proof=general(o,config,READ);expectedWire(proof,target,START,START+10000);
                    check(proof.expiresElapsedMs>READ&&p.now<READ,"READ_COMPLETED_ON_TIME_PROOF_LIFETIME_INDEPENDENT");
                    check(proof.observedElapsedMs==START&&proof.observedElapsedMs<p.now,"OBSERVATION_START_NOT_RETIMESTAMPED");
                    check(p.guardCalls==2&&p.history.reads==1&&p.effectCalls==0,"FULL_READ_PRESERVED");
                    Platform legacy=new Platform(target);owner(legacy,true).window(WINDOW,LEAF,READ);check(p.trace.equals(legacy.trace),"IDENTICAL_READ_IO_SEQUENCE");});
                test((explicit?"explicit":"known")+"_general_late_return_cannot_mint_usable_proof",()->{
                    Platform p=new Platform(target);p.finish=READ;ProfileOwnedTask o=owner(p,true);BrokerProtocol.Config config=config(target,GENERATION,LEASE,true,true);
                    reject("PROFILE_WINDOW_DEADLINE",()->general(o,config,READ));check(p.effectCalls==0,"NO_EFFECT");});
            }
        }
        if(candidate){
            final ProfileInstallation target=target(false,1);
            test("general_lease_expiry_clips_new_proof_without_changing_read_deadline",()->{
                Platform p=new Platform(target);p.now=LEASE-6000;p.finish=p.now+500;ProfileOwnedTask o=owner(p,true);
                WindowOwnership proof=general(o,config(target,GENERATION,LEASE,true,true),LEASE-100);expectedWire(proof,target,LEASE-6000,LEASE);
                reject("PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->proof.requireMatches(target,GENERATION,DISPLAY,WINDOW,LEAF,LEASE));});
            test("separate_new_read_never_renews_previous_proof",()->{
                Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);BrokerProtocol.Config config=config(target,GENERATION,LEASE,true,true);
                WindowOwnership old=general(o,config,READ);String wire=old.wire();long expiry=old.expiresElapsedMs;
                p.now=START+3000;p.finish=START+3500;WindowOwnership fresh=general(o,config,START+9000);
                check(!fresh.proofId.equals(old.proofId)&&fresh.observedElapsedMs==START+3000,"NEW_READ_NEW_PROOF");
                check(old.expiresElapsedMs==expiry&&wire.equals(old.wire()),"OLD_PROOF_BYTES_IMMUTABLE");
                reject("PROFILE_WINDOW_PROOF_STALE_OR_DIFFERENT",()->old.requireMatches(target,GENERATION,DISPLAY,WINDOW,LEAF,expiry));});
            test("full_current_tree_and_history_failure_is_not_hidden",()->{
                Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);p.history.fail=true;
                reject("FIXTURE_HISTORY_REFUSED",()->general(o,config(target,GENERATION,LEASE,true,true),READ));check(p.history.reads==1&&p.effectCalls==0,"ONE_FAILED_READ_NO_RETRY");});
            test("retained_leaf_token_and_uid_guards_remain_active",()->{
                for(boolean uid:new boolean[]{false,true}){Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);p.wrongUid=uid;p.wrongToken=!uid;
                    reject(uid?"PROFILE_NEW_LEAF_NOT_PROVEN":"PROFILE_LEAF_TOKEN_CHANGED",()->general(o,config(target,GENERATION,LEASE,true,true),READ));check(p.effectCalls==0,"NO_EFFECT");}});
            test("new_scope_rejects_null_legacy_target_generation_and_no_history_before_io",()->{
                for(int kind=0;kind<6;kind++){Platform p=new Platform(target);ProfileOwnedTask o=owner(p,kind!=5);
                    BrokerProtocol.Config conf=kind==0?null:kind==1?config(target,GENERATION,LEASE,false,true)
                        :kind==2?config(target,GENERATION,LEASE,false,false)
                        :kind==3?config(target(false,2),GENERATION,LEASE,true,true)
                        :kind==4?config(target,"20000000-0000-4000-8000-000000000001",LEASE,true,true):config(target,GENERATION,LEASE,true,true);
                    reject("PROFILE_GENERAL_WINDOW_SCOPE",()->general(o,conf,READ));check(p.trace.isEmpty()&&p.effectCalls==0,"SCOPE_REJECTED_BEFORE_IO");}});
            test("original_lease_and_positive_read_deadline_required",()->{
                for(long deadline:new long[]{0,-1,LEASE+1}){Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);
                    reject("PROFILE_GENERAL_WINDOW_SCOPE",()->general(o,config(target,GENERATION,LEASE,true,true),deadline));check(p.trace.isEmpty(),"INVALID_DEADLINE_NO_IO");}});
            test("retired_or_unlaunched_owner_still_refused",()->{
                for(boolean retired:new boolean[]{false,true}){Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);set(o,retired?"retiring":"startAccepted",retired);
                    reject("PROFILE_WINDOW_REQUEST_INVALID",()->general(o,config(target,GENERATION,LEASE,true,true),READ));check(p.trace.isEmpty(),"OWNER_REJECTED_BEFORE_IO");}});
            test("new_read_clock_overflow_and_expired_entry_refused",()->{
                for(long now:new long[]{-1,Long.MAX_VALUE-9999,Long.MAX_VALUE}){Platform p=new Platform(target);p.now=now;p.finish=now;ProfileOwnedTask o=owner(p,true);
                    reject("PROFILE_GENERAL_WINDOW_CLOCK_OR_DEADLINE",()->general(o,config(target,GENERATION,Long.MAX_VALUE,true,true),Long.MAX_VALUE));check(!p.trace.contains("snapshot"),"INVALID_CLOCK_NO_TREE_READ");}});
            test("new_read_exact_safe_long_boundary_and_unchanged_start",()->{
                Platform p=new Platform(target);p.now=Long.MAX_VALUE-10000;p.finish=p.now+1;ProfileOwnedTask o=owner(p,true);
                WindowOwnership proof=general(o,config(target,GENERATION,Long.MAX_VALUE,true,true),Long.MAX_VALUE-1);
                expectedWire(proof,target,Long.MAX_VALUE-10000,Long.MAX_VALUE);});
            test("new_read_clock_reversal_not_relabelled_as_fresh",()->{
                Platform p=new Platform(target);p.finish=START-1;ProfileOwnedTask o=owner(p,true);
                reject("PROFILE_WINDOW_DEADLINE",()->general(o,config(target,GENERATION,LEASE,true,true),READ));});
            test("actual_general_back_validates_original_and_fresh_proofs_at_each_use",()->{
                Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);BrokerProtocol.Config conf=config(target,GENERATION,LEASE,true,true);
                WindowOwnership old=general(o,conf,READ);GeneralAppBackRequest request=back(conf,old,START+9500);
                p.now=START+2000;p.finish=START+2500;WindowOwnership fresh=general(o,conf,START+8000);
                request.requireCurrent(target,GENERATION,DISPLAY,fresh,START+3000);check(true,"REAL_BACK_PROOF_COMPARISON");
                reject("GENERAL_BACK_WINDOW_INVALID_OR_STALE",()->request.requireCurrent(target,GENERATION,DISPLAY,fresh,old.expiresElapsedMs));
                WindowOwnership changed=new WindowOwnership(target,GENERATION,DISPLAY,WINDOW,LEAF,ROOT,"20000000-0000-4000-8000-000000000003",fresh.proofId,10,10,target.fullUid,START+2000,START+12000);
                reject("GENERAL_BACK_REAL_TASK_CHANGED",()->request.requireCurrent(target,GENERATION,DISPLAY,changed,START+3000));});
            test("actual_back_attempt_remains_single_use_after_changed_or_expired_proof",()->{
                Platform p=new Platform(target);ProfileOwnedTask o=owner(p,true);BrokerProtocol.Config conf=config(target,GENERATION,LEASE,true,true);WindowOwnership proof=general(o,conf,READ);
                GeneralAppBackRequest request=back(conf,proof,START+9500);GeneralAppBackRequest.Attempts attempts=new GeneralAppBackRequest.Attempts();GeneralAppBackRequest.Attempt attempt=attempts.claim(request);
                final int[] keys={0};GeneralAppBackRequest.Keys none=new GeneralAppBackRequest.Keys(){public Object down(){keys[0]++;return true;}public Object up(){keys[0]++;return true;}};
                reject("GENERAL_BACK_WINDOW_INVALID_OR_STALE",()->attempt.perform(()->request.requireCurrent(target,GENERATION,DISPLAY,proof,proof.expiresElapsedMs),none));
                reject("GENERAL_BACK_ATTEMPT_ALREADY_ENTERED",()->attempt.perform(()->{},none));
                reject("GENERAL_BACK_ATTEMPT_CONSUMED_OR_LIMIT",()->attempts.claim(request));check(keys[0]==0,"NO_KEYS_OR_REPLAY");});
        }else test("baseline_has_no_general_observation_producer",()->{
            try{ProfileOwnedTask.class.getMethod("windowForGeneralObservation",BrokerProtocol.Config.class,int.class,int.class,long.class);throw new AssertionError("UNEXPECTED_API");}
            catch(NoSuchMethodException expected){check(true,"BASELINE_API_ABSENT");}});
        int failed=0;for(Map<String,Object> row:cases)if(!Boolean.TRUE.equals(row.get("passed")))failed++;
        JSONObject result=new JSONObject().put("schema","hepta.general-window258.actual-production-host.v1").put("mode",args[0]).put("passed",failed==0)
            .put("cases",cases).put("case_count",cases.size()).put("assertions",assertions).put("production_class_origins",origins)
            .put("actual_full_profile_owned_task_methods_executed",true).put("copied_production_algorithms",false).put("synthetic_platform_history_and_retained_owner",true)
            .put("actual_android_binder_executed",false).put("actual_rpc_executed",false).put("phone_operations",0).put("model_runs",0).put("input_effects",0);
        Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result);if(failed>0)System.exit(1);
    }
}
