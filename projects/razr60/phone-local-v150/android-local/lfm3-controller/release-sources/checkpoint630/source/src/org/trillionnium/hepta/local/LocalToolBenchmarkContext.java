package org.trillionnium.hepta.local;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.Display;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.trillionnium.hepta.background.PublicPermissionControllerUi;

/** A fresh own-control AX window binding. Archived corpus graphs are never live task evidence. */
final class LocalToolBenchmarkContext {
    private static final String PACKAGE="org.trillionnium.hepta.local";
    final LocalToolBenchmarkSession.Permit permit;
    final WindowState window;
    final LocalInference.CurrentObservation observation;
    final Map<String,Object> evidence;
    private LocalToolBenchmarkContext(LocalToolBenchmarkSession.Permit permit,WindowState window)throws Exception {
        this.permit=permit;this.window=window;
        LocalToolBenchmarkSession.Run run=permit.run;
        Map<String,Object> out=new LinkedHashMap<>();
        String id=java.util.UUID.randomUUID().toString().replace("-","");
        out.put("schema","hepta.local-tool-benchmark.owned-control-context.v1");
        out.put("benchmark_id",run.id);out.put("task_id",permit.taskId);out.put("observation_id",id);
        out.put("owner_sha256",run.ownerSha);out.put("package",PACKAGE);
        out.put("controller",run.controller.wire());out.put("window_id",window.windowId);
        out.put("window_set_sha256",window.sha);out.put("observed_elapsed_ms",SystemClock.elapsedRealtime());
        out.put("archived_case_is_live_observation",false);out.put("input_authority",false);
        evidence=java.util.Collections.unmodifiableMap(out);
        byte[] bytes=VlmResultContract.canonicalJson(out).getBytes(StandardCharsets.UTF_8);
        observation=new LocalInference.CurrentObservation(permit.taskId,run.ownerSha,id,
                run.controller.controlGeneration,PACKAGE,run.controller.display,
                run.deadline-LocalToolBenchmarkContract.CLEANUP_RESERVE_MILLIS,bytes,
                LocalToolBenchmarkContract.OWNER.getBytes(StandardCharsets.UTF_8),this::requireCurrent);
    }
    static LocalToolBenchmarkContext capture(LocalToolBenchmarkSession.Permit permit)throws Exception {
        permit.requireLiveOwner();
        LocalToolBenchmarkContext value=new LocalToolBenchmarkContext(permit,onMain(()->observe(permit.run)));
        value.requireCurrent();return value;
    }
    void requireCurrent()throws Exception{
        permit.requireLiveOwner();window.requireSame(onMain(()->observe(permit.run)));permit.requireLiveOwner();
    }
    /** Invoked on the actual app main looper, not from a saved locator/AX JSON. */
    static WindowState observe(LocalToolBenchmarkSession.Run run)throws Exception{
        LocalToolBenchmarkSession.need(Looper.myLooper()==Looper.getMainLooper(),"actual control window check must run on main");
        run.requireAlive();
        return observeOwner(run.activity,run.ownerSha,run.controller,run.service);
    }
    /** Shared live UI check; a new recovery owner never borrows the old expired control page. */
    static WindowState observeOwner(BackgroundControlActivity activity,String ownerSha,
            PublicPermissionControllerUi.Locator original,HeptaAccessibilityService service)throws Exception{
        LocalToolBenchmarkSession.need(Looper.myLooper()==Looper.getMainLooper(),"actual control window check must run on main");
        LocalToolBenchmarkSession.need(activity.getClass()==BackgroundControlActivity.class&&!activity.isFinishing()&&!activity.isDestroyed()
                &&activity.hasWindowFocus()&&activity.isTaskRoot()&&activity.controllerEntryCurrent()
                &&HeptaAccessibilityService.connected()==service,"original focused owned control activity is not current");
        PublicPermissionControllerUi.Locator current=activity.permissionControllerLocator(ownerSha);
        LocalToolBenchmarkSession.need(current.background&&current.display>1&&current.uid==original.uid&&current.pid==original.pid
                &&current.task==original.task&&current.display==original.display&&current.component.equals(original.component)
                &&current.ownerSha256.equals(original.ownerSha256)&&current.controlGeneration.equals(original.controlGeneration)
                &&current.displayUniqueId.equals(original.displayUniqueId)&&current.displayName.equals(original.displayName),
                "original actual control task/display/owner changed");
        Display display=activity.getDisplay();View decor=activity.getWindow().getDecorView();
        LocalToolBenchmarkSession.need(display!=null&&display.isValid()&&display.getDisplayId()==original.display
                &&display.getName().equals(original.displayName)&&decor!=null&&decor.isAttachedToWindow()
                &&decor.isShown()&&decor.hasWindowFocus(),"actual owned display/decor is unavailable");
        DisplayMetrics metrics=new DisplayMetrics();display.getRealMetrics(metrics);
        int ownWindow;AccessibilityNodeInfo own=decor.createAccessibilityNodeInfo();
        try{LocalToolBenchmarkSession.need(own!=null&&PACKAGE.contentEquals(own.getPackageName()),"actual decor accessibility identity unavailable");
            ownWindow=own.getWindowId();}finally{if(own!=null)own.recycle();}
        SparseArray<List<AccessibilityWindowInfo>> all=service.getWindowsOnAllDisplays();
        AccessibilityNodeInfo root=null;
        try{
            List<AccessibilityWindowInfo> windows=all==null?null:all.get(original.display);
            LocalToolBenchmarkSession.need(windows!=null&&windows.size()==1,"only the original own control window may be present on this VD");
            AccessibilityWindowInfo window=windows.get(0);Rect bounds=new Rect();
            // isActive is the global accessibility-active window, not this VD's
            // focused own window. It cannot stand in for the checks below.
            LocalToolBenchmarkSession.need(window!=null&&window.getId()==ownWindow&&window.getDisplayId()==original.display
                    &&window.getType()==AccessibilityWindowInfo.TYPE_APPLICATION&&window.isFocused(),
                    "owned control window/interceptor identity changed");
            root=window.getRoot();LocalToolBenchmarkSession.need(root!=null&&PACKAGE.contentEquals(root.getPackageName())
                    &&root.getWindowId()==ownWindow,"actual control AX root differs");window.getBoundsInScreen(bounds);
            LocalToolBenchmarkSession.need(!bounds.isEmpty()&&bounds.left>=0&&bounds.top>=0&&bounds.right<=metrics.widthPixels
                    &&bounds.bottom<=metrics.heightPixels,"owned control window bounds exceed display");
            return new WindowState(original.display,ownWindow,metrics.widthPixels,metrics.heightPixels,display.getRotation(),
                    bounds.flattenToString(),window.getLayer(),original.task,original.controlGeneration);
        }finally{
            if(root!=null)root.recycle();
            // Recycle every framework-returned handle, including physical-display
            // metadata we never read roots from, even on an early VD refusal.
            if(all!=null){java.util.Set<AccessibilityWindowInfo> recycled=java.util.Collections.newSetFromMap(
                    new java.util.IdentityHashMap<AccessibilityWindowInfo,Boolean>());
                for(int i=0;i<all.size();i++){List<AccessibilityWindowInfo> list=all.valueAt(i);
                    if(list!=null)for(AccessibilityWindowInfo w:list)if(w!=null&&recycled.add(w))w.recycle();}
            }
        }
    }
    static final class WindowState {
        final int display,windowId,width,height,rotation;final String sha;
        WindowState(int display,int id,int width,int height,int rotation,String bounds,int layer,int task,String generation){
            LocalToolBenchmarkSession.need(display>1&&id>=0&&width>0&&height>0&&width<=8192&&height<=8192
                    &&(long)width*height<=24000000L&&rotation>=0&&rotation<=3,"bounded owned model-only geometry required");
            this.display=display;windowId=id;this.width=width;this.height=height;this.rotation=rotation;
            sha=MobiMindContract.sha((display+"|"+id+"|"+width+"|"+height+"|"+rotation+"|"+bounds+"|"+layer+"|"+task+"|"+generation)
                    .getBytes(StandardCharsets.UTF_8));
        }
        void requireSame(WindowState other){LocalToolBenchmarkSession.need(other!=null&&sha.equals(other.sha),"original owned control frame window changed");}
    }
    static <T>T onMain(Callable<T> operation)throws Exception{
        if(Looper.myLooper()==Looper.getMainLooper())return operation.call();
        FutureTask<T> work=new FutureTask<>(operation);Handler main=new Handler(Looper.getMainLooper());
        if(!main.post(work))throw new IllegalStateException("main control read was not accepted");
        try{return work.get(2000,TimeUnit.MILLISECONDS);}finally{if(!work.isDone())work.cancel(false);}
    }
}
