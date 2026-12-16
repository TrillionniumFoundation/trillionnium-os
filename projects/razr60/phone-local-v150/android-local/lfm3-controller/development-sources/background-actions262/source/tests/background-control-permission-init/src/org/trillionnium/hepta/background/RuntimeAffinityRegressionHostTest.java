package org.trillionnium.hepta.background;
import org.json.JSONObject;
/** Replays Android's observed UID-qualified TaskInfo affinity through real readers. */
public final class RuntimeAffinityRegressionHostTest {
    public static void main(String[] args)throws Exception{
        BackgroundControlPermissionHostTest.Rig rig=new BackgroundControlPermissionHostTest.Rig();
        if(!"10481:org.trillionnium.hepta.local.background_control".equals(rig.row.topActivityInfo.taskAffinity))
            throw new AssertionError("runtime TaskInfo sample changed");
        if("baseline".equals(args[0])){
            try{rig.bind();throw new AssertionError("baseline accepted observed runtime affinity");}
            catch(IllegalArgumentException expected){
                if(!"CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED".equals(expected.getMessage()))throw expected;
            }
        }else{
            PublicPermissionControllerUi.Bound bound=rig.bind();
            if(rig.audit(bound).size()!=2)throw new AssertionError("physical census omitted");
        }
        System.out.println(new JSONObject().put("all_pass",true).put("mode",args[0]).put("cases",1)
                .put("assertions",2).put("phone_operations",0));
    }
}
