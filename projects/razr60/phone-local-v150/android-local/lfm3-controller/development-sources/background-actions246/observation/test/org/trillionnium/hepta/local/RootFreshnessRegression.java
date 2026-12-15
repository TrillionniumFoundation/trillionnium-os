package org.trillionnium.hepta.local;

import android.view.accessibility.AccessibilityNodeInfo;
import java.nio.file.Path;
import org.json.JSONObject;

/** Exercises the actual product method, with only Android's AX boundary doubled. */
public final class RootFreshnessRegression {
    private static int assertions,cases;
    interface Checked {void run()throws Exception;}
    static void need(boolean value,String label){assertions++;if(!value)throw new AssertionError(label);}
    static void refusal(String message,boolean stale,Checked work)throws Exception{
        try{work.run();throw new AssertionError("expected "+message);}
        catch(Exception e){need(message.equals(e.getMessage()),"reason "+e);need(GeneralAppObservation.stale(e)==stale,"typed stale classification");}
        cases++;
    }
    static void check(AccessibilityNodeInfo node)throws Exception{
        GeneralAppObservation.requireFreshRootOwner(node,83,"com.omgodse.notally");
    }
    public static void main(String[] args)throws Exception{
        Path jar=Path.of(args[0]).toRealPath();
        for(Class<?> type:new Class<?>[]{GeneralAppObservation.class,GeneralAppObservation.StaleFrame.class})
            need(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"actual product origin "+type.getName());
        AccessibilityNodeInfo owned=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        check(owned);need(owned.refreshCalls==1,"one refresh");cases++;
        refusal("GENERAL_APP_ROOT_UNAVAILABLE",true,()->check(null));
        AccessibilityNodeInfo replacement=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        check(replacement);need(replacement.refreshCalls==1,"new node after missing root");cases++;
        need(!GeneralAppObservation.stale(new IllegalStateException("GENERAL_APP_ROOT_UNAVAILABLE")),"null-root text alone does not grant retry");
        AccessibilityNodeInfo detached=new AccessibilityNodeInfo(false,999,"other.package");
        refusal("GENERAL_APP_ROOT_REFRESH_STALE",true,()->check(detached));
        need(detached.refreshCalls==1&&detached.windowReads==0&&detached.packageReads==0,"discard detached graph before identity reads");
        AccessibilityNodeInfo fresh=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        check(fresh);need(fresh.refreshCalls==1&&detached.refreshCalls==1,"fresh snapshot, no old handle reuse");cases++;
        refusal("GENERAL_APP_ROOT_WINDOW_OWNER",false,()->check(new AccessibilityNodeInfo(true,84,"com.omgodse.notally")));
        refusal("GENERAL_APP_ROOT_PACKAGE_OWNER",false,()->check(new AccessibilityNodeInfo(true,83,"other.package")));
        refusal("GENERAL_APP_ROOT_PACKAGE_OWNER",false,()->check(new AccessibilityNodeInfo(true,83,null)));
        refusal("GENERAL_APP_ROOT_PACKAGE_OWNER",false,()->check(new AccessibilityNodeInfo(true,83,"")));
        refusal("GENERAL_APP_ROOT_WINDOW_OWNER",false,()->check(new AccessibilityNodeInfo(true,84,"other.package")));
        AccessibilityNodeInfo broken=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        broken.refreshFailure=new IllegalStateException("AX_SERVICE_FAILURE");
        refusal("AX_SERVICE_FAILURE",false,()->check(broken));
        need(!GeneralAppObservation.stale(new IllegalStateException("GENERAL_APP_ROOT_REFRESH_STALE")),"text alone never grants retry");cases++;
        AccessibilityNodeInfo parent=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");
        refusal("GENERAL_APP_CHILD_UNAVAILABLE",true,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE"));
        refusal("GENERAL_APP_TARGET_PATH_GONE",true,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_TARGET_PATH_GONE"));
        AccessibilityNodeInfo newChild=new AccessibilityNodeInfo(true,83,"com.omgodse.notally");parent.child=newChild;
        need(GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE")==newChild,"fresh child supplied by the platform");
        need(parent.childReads==3&&parent.lastChildIndex==2,"one current read per attempt");cases++;
        parent.childFailure=new IllegalStateException("AX_CHILD_SERVICE_FAILURE");
        refusal("AX_CHILD_SERVICE_FAILURE",false,()->GeneralAppObservation.requireCurrentChild(parent,2,"GENERAL_APP_CHILD_UNAVAILABLE"));
        need(!GeneralAppObservation.stale(new IllegalStateException("GENERAL_APP_CHILD_UNAVAILABLE")),"child-error text alone never grants retry");cases++;
        System.out.println(new JSONObject().put("status","PASS").put("cases",cases).put("assertions",assertions)
            .put("product_jar",jar.toString()).put("production_classes_compiled",0)
            .put("android_ax_boundary_doubled",true).put("model_calls",0).put("phone_actions",0));
    }
}
