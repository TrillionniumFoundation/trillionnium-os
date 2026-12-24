package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Actual inspect-r2 scalar topology and complete dumps. Live Binder/cookies,
 * PackageManager, elapsed time and unlogged child geometry are explicit host
 * ports. This is not a live device qualification or cleanup operation. */
public final class OwnedRecentsVisibilityHostTest {
    interface Work { void run() throws Exception; }
    static final JSONArray cases=new JSONArray();
    static int checks,failed;
    static ProfileTarget target;
    static JSONObject census,children;
    static String activities,recents,windows;
    static final String HOME="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity";
    static final String SPLASH="ctrip.android.view/ctrip.business.splash.CtripSplashActivity";
    static void yes(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static String causes(Throwable error){StringBuilder out=new StringBuilder();for(Throwable t=error;t!=null;t=t.getCause())out.append(t.getClass().getSimpleName()).append(':').append(t.getMessage()).append('\n');return out.toString();}
    static void no(String code,Work work)throws Exception{
        try{work.run();}catch(Exception expected){yes(causes(expected).contains(code),"expected "+code+" but "+causes(expected));return;}
        throw new AssertionError("accepted "+code);
    }
    static void test(String name,Work work){
        int before=checks;JSONObject row=new JSONObject().put("name",name);
        try{work.run();row.put("passed",true);}catch(Throwable error){failed++;row.put("passed",false).put("error",causes(error));}
        row.put("assertions",checks-before);cases.put(row);
    }
    static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    static String nullable(JSONObject value,String name){return value.has(name)&&!value.isNull(name)?value.getString(name):null;}
    static final class Context {
        final Object rootToken=new Object(),leafToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
        final BackgroundOwnedSingleTask.Task root,leaf;
        Context(){
            JSONObject r=children.getJSONObject("root"),l=children.getJSONArray("children").getJSONObject(0);
            if(r.getInt("launch_cookie_count")!=2||l.getInt("launch_cookie_count")!=1
                    ||r.getInt("actual_binder_identity")==l.getInt("actual_binder_identity"))throw new AssertionError("actual token/cookie shape");
            root=task(r,rootToken,Arrays.asList(rootCookie,launchCookie));
            leaf=task(l,leafToken,Collections.singletonList(launchCookie));
        }
        ProfilePermissionTransient.Authority authority()throws Exception{
            return new ProfilePermissionTransient.Authority(10,1010335,ProfilePermissionTransient.PACKAGE,
                ProfilePermissionTransient.APK,ProfilePermissionTransient.APK_SHA,ProfilePermissionTransient.SIGNER,
                330000000L,true,true,true,true);
        }
        ProfilePermissionTransient.RecoveryObservation permission()throws Exception{
            return ProfilePermissionTransient.observeRecovery(activities,target,root,leaf,authority(),1000,1001);
        }
    }
    static BackgroundOwnedSingleTask.Task task(JSONObject r,Object token,List<Object> cookies){
        return new BackgroundOwnedSingleTask.Task(r.getInt("id"),r.getInt("display"),r.getInt("user"),
            r.getInt("parent"),r.getInt("uid"),r.getInt("top_uid"),r.getInt("activities"),token,cookies,
            nullable(r,"intent_component"),nullable(r,"base"),nullable(r,"top"),nullable(r,"real"),nullable(r,"orig"),
            r.getBoolean("running"),r.getBoolean("visible"));
    }
    static JSONObject copy(JSONObject value){return new JSONObject(value.toString());}
    static ProfileTaskPolicy.Snapshot global(JSONObject raw)throws Exception{
        JSONArray roots=raw.getJSONArray("roots"),leaves=raw.getJSONArray("leaves");
        List<ProfileTaskPolicy.Root> out=new ArrayList<ProfileTaskPolicy.Root>();
        for(int i=0;i<roots.length();i++){
            JSONObject r=roots.getJSONObject(i);List<JSONObject> own=new ArrayList<JSONObject>();
            for(int j=0;j<leaves.length();j++)if(leaves.getJSONObject(j).getInt("parent")==r.getInt("id"))own.add(leaves.getJSONObject(j));
            int[] ids=new int[own.size()],users=new int[own.size()];String[] names=new String[own.size()];int[][] geometry=new int[own.size()][4];
            for(int j=0;j<own.size();j++){JSONObject l=own.get(j);ids[j]=l.getInt("id");users[j]=l.getInt("user");names[j]=l.getString("name");}
            // The archive does not serialize RootTaskInfo.childTaskBounds.
            // Zero rectangles are host ports; no geometry authority is asserted.
            out.add(new ProfileTaskPolicy.Root(r.getInt("id"),r.getInt("display"),r.getInt("user"),
                r.getInt("activities"),r.getBoolean("visible"),nullable(r,"base"),nullable(r,"top"),ids,users,names,geometry));
        }
        return new ProfileTaskPolicy.Snapshot(out);
    }
    static ProfileTaskPolicy.Snapshot global()throws Exception{return global(census.getJSONObject("global"));}
    static ProfileTaskPolicy.Snapshot changedGlobal(String key,Object value)throws Exception{
        JSONObject raw=copy(census.getJSONObject("global"));JSONArray roots=raw.getJSONArray("roots");
        for(int i=0;i<roots.length();i++)if(roots.getJSONObject(i).getInt("id")==2370)roots.getJSONObject(i).put(key,value);
        return global(raw);
    }
    static BackgroundOwnedSingleTask.Task change(BackgroundOwnedSingleTask.Task task,String key,Object value){
        return OwnedRecentsProjectionHostTest.change(task,key,value);
    }
    static void pair(Context c,ProfileTaskPolicy.Snapshot g,BackgroundOwnedSingleTask.Task r,BackgroundOwnedSingleTask.Task l,
                     ProfilePermissionTransient.RecoveryObservation p,long now)throws Exception{
        PublicOwnGroupPhysicalFence.recoveryOwnedPair(target,g,r,l,912,p,now);
    }
    static PublicProfileRecentHistory.RecoveryRead observed(Context c)throws Exception{
        return PublicProfileRecentHistory.recoveryRead(recents,target,global(),c.root,c.leaf,912,c.permission(),1000,1001);
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>();
        JSONArray rows=census.getJSONObject("display").getJSONArray("rows");
        for(int i=0;i<rows.length();i++){JSONObject r=rows.getJSONObject(i);int id=r.getInt("id");if(id==0||id==1)
            out.put(id,new PublicOwnGroupPhysicalFence.DisplayFacts(id,r.getString("unique_id"),r.getInt("type"),r.getInt("state"),r.getInt("rotation"),r.getInt("width"),r.getInt("height")));}
        return out;
    }
    public static void main(String[] args)throws Exception{
        Path f=Paths.get(args[0]);
        target=ProfileTarget.fromWire(read(f.resolve("target-wire.txt")).trim());
        census=new JSONObject(read(f.resolve("inspect-r2-CENSUS-BEGIN.json")));
        children=new JSONObject(read(f.resolve("inspect-r2-CHILDREN.json")));
        activities=read(f.resolve("inspect-r2-activities.txt"));recents=read(f.resolve("inspect-r2-recents.txt"));windows=read(f.resolve("inspect-r2-windows.txt"));
        final Context c=new Context();boolean original=args.length>1&&"--expect-original".equals(args[1]);
        if(original){
            test("actual distinct visibility facts reproduce exact original global-pair refusal",()->no("PHYSICAL_OWNED_RECENT_GLOBAL_PAIR",()->{try(PublicProfileRecentHistory.RecoveryRead r=observed(c)){r.evidence();}}));
        }else{
            test("actual logged two visibility values preserved without normalization",()->{
                JSONObject r=null;JSONArray roots=census.getJSONObject("global").getJSONArray("roots");
                for(int i=0;i<roots.length();i++)if(roots.getJSONObject(i).getInt("id")==2370)r=roots.getJSONObject(i);
                yes(r!=null&&r.getBoolean("visible")&&!c.root.visible&&!c.leaf.visible,"actual true/false facts");
                yes(children.getJSONObject("root").similar(census.getJSONArray("selected_roots").getJSONObject(0)),"selected/child root agreement");
                Set<Integer> ids=new LinkedHashSet<Integer>();JSONArray values=census.getJSONObject("global").getJSONArray("all_ids");for(int i=0;i<values.length();i++)ids.add(values.getInt(i));
                yes(global().allIds.equals(ids),"complete logged global membership");
            });
            test("actual full recents and STOPPED permission read accepted as observation only",()->{
                try(PublicProfileRecentHistory.RecoveryRead r=observed(c)){
                    yes(r.observedIds().contains(1000145),"actual managed leaf observed");
                    yes(Boolean.FALSE.equals(r.evidence().get("input_or_cleanup_authority"))&&Boolean.FALSE.equals(r.evidence().get("old_baseline_reset")),"no new authority");
                }
            });
            test("actual full activities windows recents preserve physical audit",()->{
                try(PublicProfileRecentHistory.RecoveryRead r=observed(c)){
                    Map<Integer,String> proof=PublicOwnGroupPhysicalFence.captureBootstrapRecovery(activities,windows,recents,displays(),target,r,1001);
                    yes(proof.size()==2&&proof.containsKey(0)&&proof.containsKey(1),"two physical identities");
                }
            });
            test("strict target absence still refuses actual leaf",()->no("PHYSICAL_OMITTED_VISIBLE_NON_HOME",()->PublicProfileRecentHistory.absence(recents,target)));
            test("normal runtime permission Proof still rejects actual STOPPED",()->no("PROFILE_PERMISSION_ACTIVITY_IDENTITY_UNPROVEN",()->ProfilePermissionTransient.verify(activities,target,c.root,c.leaf,c.authority(),1000,1001)));
            test("wrong full UID refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->pair(c,global(),c.root,change(c.leaf,"uid",1010368),c.permission(),1001)));
            test("wrong managed user refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->pair(c,global(),c.root,change(c.leaf,"user",0),c.permission(),1001)));
            test("wrong selected display refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->pair(c,global(),c.root,change(c.leaf,"display",913),c.permission(),1001)));
            test("wrong root parent refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->pair(c,global(),change(c.root,"parent",1),c.leaf,c.permission(),1001)));
            test("wrong leaf parent refused",()->no("PHYSICAL_OWNED_RECENT_PAIR_IDENTITY",()->pair(c,global(),c.root,change(c.leaf,"parent",2371),c.permission(),1001)));
            test("missing original root cookie refused",()->no("PHYSICAL_OWNED_RECENT_TASKINFO",()->pair(c,global(),change(c.root,"noCookies",null),c.leaf,c.permission(),1001)));
            test("foreign leaf base component refused",()->no("PHYSICAL_OWNED_RECENT_TASKINFO",()->pair(c,global(),c.root,change(c.leaf,"base","foreign.pkg/foreign.pkg.Main"),c.permission(),1001)));
            test("replaced leaf Binder invalidates permission proof",()->no("PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED",()->pair(c,global(),c.root,change(c.leaf,"token",new Object()),c.permission(),1001)));
            test("global activity count equality remains mandatory",()->no("PHYSICAL_OWNED_RECENT_GLOBAL_PAIR",()->pair(c,changedGlobal("activities",3),c.root,c.leaf,c.permission(),1001)));
            test("global user equality remains mandatory",()->no("PHYSICAL_OWNED_RECENT_GLOBAL_PAIR",()->pair(c,changedGlobal("user",1),c.root,c.leaf,c.permission(),1001)));
            test("global top component equality remains mandatory",()->no("PHYSICAL_OWNED_RECENT_GLOBAL_PAIR",()->pair(c,changedGlobal("top",HOME),c.root,c.leaf,c.permission(),1001)));
            test("unproven permission top refused",()->no("PHYSICAL_OWNED_RECENT_PERMISSION_MISSING",()->pair(c,global(),c.root,c.leaf,null,1001)));
            test("stale permission proof refused",()->no("PROFILE_PERMISSION_PROOF_STALE_OR_CHANGED",()->pair(c,global(),c.root,c.leaf,c.permission(),3001)));
            test("foreign managed leaf in complete global census refused",()->{
                JSONObject raw=copy(census.getJSONObject("global"));raw.getJSONArray("leaves").put(new JSONObject().put("id",1000146).put("parent",2370).put("display",912).put("user",10).put("name",SPLASH));
                no("PROFILE_FOREIGN_TARGET_LEAF",()->pair(c,global(raw),c.root,c.leaf,c.permission(),1001));
            });
        }
        JSONObject out=new JSONObject().put("schema","hepta.owned-recents-distinct-visibility-host.v1")
            .put("all_pass",failed==0).put("cases",cases).put("case_count",cases.length()).put("assertions",checks).put("failed_cases",failed)
            .put("actual_inspect_r2_raws_complete",true).put("actual_visibility_values_unchanged",true)
            .put("binder_cookie_pm_clock_and_unlogged_geometry_ports_synthetic",true)
            .put("phone_operations",0).put("cleanup_executed",false).put("device_qualification_claimed",false)
            .put("original_refusal_expected",original);
        System.out.println(out.toString(2));if(failed!=0)System.exit(1);
    }
}
