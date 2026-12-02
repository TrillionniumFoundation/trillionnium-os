package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

public final class InitializationReproduction {
    static final String HOME="ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity";
    static final String SPLASH="ctrip.android.view/ctrip.business.splash.CtripSplashActivity";
    static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    static void need(boolean value,String why){if(!value)throw new AssertionError(why);}
    static String withoutLeaf(String raw){
        int a=raw.indexOf("  * Recent #0:"),b=raw.indexOf("  * Recent #1:");
        need(a>=0&&b>a,"fixture leaf order");
        return (raw.substring(0,a)+raw.substring(b)).replace("Recent #1:","Recent #0:")
            .replace("Recent #2:","Recent #1:").replace("Recent #3:","Recent #2:");
    }
    static String targetOnly(String raw){
        return raw.replace(", ActivityRecord{64005598 u10 com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity t1000145}","");
    }
    static ProfileTaskPolicy.Snapshot global(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf)throws Exception{
        return new ProfileTaskPolicy.Snapshot(Arrays.asList(
            new ProfileTaskPolicy.Root(1,0,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]),
            new ProfileTaskPolicy.Root(2,1,0,0,false,null,null,new int[0],new int[0],new String[0],new int[0][]),
            new ProfileTaskPolicy.Root(root.id,root.display,0,root.activities,root.visible,root.base,root.top,
                new int[]{leaf.id},new int[]{leaf.user},new String[]{leaf.base},new int[][]{{0,0,1224,2992}})));
    }
    static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> displays(String windows){
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> result=new LinkedHashMap<>();
        for(int id:new int[]{0,1}){
            int start=windows.indexOf("  Display: mDisplayId="+id),next=windows.indexOf("  Display: mDisplayId=",start+1);
            need(start>=0,"physical window display missing");String body=windows.substring(start,next<0?windows.length():next);
            int state=body.contains("  mCurrentFocus=null")?1:2;
            result.put(id,new PublicOwnGroupPhysicalFence.DisplayFacts(id,"local:"+(id==0?"4630947043778501779":"4630947043778501780"),
                1,state,id==0?0:2,id==0?1224:1080,id==0?2992:1272));
        }
        return result;
    }
    public static void main(String[] args)throws Exception{
        Path fixture=Paths.get(args[0]);
        ProfileTarget target=ProfileTarget.fromWire(read(fixture.resolve("target-wire.txt")).trim());
        String raw=read(fixture.resolve("sample-1-recents.txt")),ready=targetOnly(raw);
        Object rootToken=new Object(),leafToken=new Object(),rootCookie=new Object(),launchCookie=new Object();
        BackgroundOwnedSingleTask.Task root=new BackgroundOwnedSingleTask.Task(2370,912,0,-1,0,1010367,1,rootToken,
            Arrays.asList(rootCookie,launchCookie),null,HOME,HOME,null,null,true,false);
        BackgroundOwnedSingleTask.Task leaf=new BackgroundOwnedSingleTask.Task(1000145,912,10,2370,1010367,1010367,1,leafToken,
            Collections.singletonList(launchCookie),SPLASH,HOME,HOME,SPLASH,null,true,false);
        ProfileTaskPolicy.Snapshot global=global(root,leaf);
        PublicProfileRecentHistory.Baseline baseline=new PublicProfileRecentHistory.Baseline(PublicProfileRecentHistory.absence(withoutLeaf(ready),target),900);
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(ready)){
            baseline.observeOwnedParsed(ready,parsed,target,root,leaf,global,null,912,1000);
        }
        need(Boolean.FALSE.equals(baseline.evidence().get("history_refusal_latched")),"owned history failed");
        String activity=read(fixture.resolve("inspect-r2-activities.txt"));
        String windows=read(fixture.resolve("inspect-r2-windows.txt"));
        String refusal="";
        try{PublicOwnGroupPhysicalFence.capture(activity,windows,ready,displays(windows),target);}
        catch(IllegalArgumentException expected){refusal=expected.getMessage();}
        need("PHYSICAL_OMITTED_VISIBLE_NON_HOME".equals(refusal),"expected initialization gap, got "+refusal);
        JSONObject out=new JSONObject().put("schema","hepta.public-initialization-reproduction.v1")
            .put("owned_history_passes",true).put("ordinary_initialization_capture_refusal",refusal)
            .put("broker087_generic_code","FRAMEWORK_OPERATION_FAILED")
            .put("real_historical_fixture_with_documented_target_only_transform",true)
            .put("same_current_failure_not_claimed",true).put("phone_operations",0);
        System.out.println(out);
    }
}
