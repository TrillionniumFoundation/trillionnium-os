package org.trillionnium.hepta.local;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.Display;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.trillionnium.hepta.background.PublicPermissionControllerUi;

/** An original uncropped screenshot of this process's actual BackgroundControlActivity.
 * No selected-app display, saved picture or serialized locator can mint this frame. */
final class GuiOwlOwnedControlFrame {
    private static final String PACKAGE="org.trillionnium.hepta.local";
    final GuiOwlModelOnlySession.Permit permit;
    final LocalInference.CurrentFrame frame;
    final Map<String,Object> evidence;
    private final WindowState window;
    private GuiOwlOwnedControlFrame(GuiOwlModelOnlySession.Permit permit,WindowState window,File path,String sha,
            String observation,GeneralAppVisualCapture.Pending pending,long persisted,long sourceTimestamp){
        this.permit=permit;this.window=window;GuiOwlModelOnlySession.Run run=permit.run;
        frame=new LocalInference.CurrentFrame(path,permit.taskId,run.ownerSha,observation,run.controller.controlGeneration,
                PACKAGE,sha,window.width,window.height,run.controller.display,window.windowId,window.rotation,pending.requested,
                GuiOwlModelOnlySession.OWNER.getBytes(StandardCharsets.UTF_8),this::requireCurrent);
        Map<String,Object> out=new LinkedHashMap<>();out.put("schema","hepta.gui-owl-owned-control-frame.v1");
        out.put("qualification_id",run.id);out.put("task_id",permit.taskId);out.put("observation_id",observation);
        out.put("owner_sha256",run.ownerSha);out.put("controller_task_id",run.controller.task);
        out.put("controller_generation",run.controller.controlGeneration);out.put("display_id",frame.displayId);
        out.put("window_id",window.windowId);out.put("window_set_sha256",window.sha);out.put("image_sha256",sha);
        out.put("image_path",path.getPath());out.put("image_bytes",path.length());out.put("width",window.width);
        out.put("height",window.height);out.put("rotation",window.rotation);out.put("capture_requested_elapsed_ms",pending.requested);
        out.put("callback_elapsed_ms",pending.callback);out.put("persisted_elapsed_ms",persisted);
        out.put("platform_screenshot_timestamp",sourceTimestamp);out.put("platform_timestamp_is_elapsed_freshness",false);
        out.put("capture_api","AccessibilityService.takeScreenshot(actual_owned_control_display)");
        out.put("full_original_display_image",true);out.put("cropped",false);out.put("resized",false);
        out.put("frame_grants_android_input",false);out.put("business_completion_verified",false);
        out.put("capture_callback_drained",pending.drained());evidence=java.util.Collections.unmodifiableMap(out);
    }
    static GuiOwlOwnedControlFrame capture(GuiOwlModelOnlySession.Permit permit)throws Exception{
        permit.requireLiveOwner();GuiOwlModelOnlySession.Run run=permit.run;
        if(run.capture!=null&&!run.capture.drained())throw new IllegalStateException("prior original screenshot callback has not drained");
        final WindowState window=onMain(()->observe(run));
        long captureDeadline=Math.min(run.deadline-GuiOwlModelOnlyContract.CLEANUP_RESERVE_MILLIS,SystemClock.elapsedRealtime()+5000L);
        final GeneralAppVisualCapture.Pending pending=new GeneralAppVisualCapture.Pending(captureDeadline);run.capture=pending;
        Bitmap bitmap=null;
        try{
            run.service.getMainExecutor().execute(()->{
                try{
                    permit.requireLiveOwner();window.requireSame(observe(run));
                    if(!pending.begin(SystemClock.elapsedRealtime()))return;
                    run.service.takeScreenshot(run.controller.display,run.service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(new IllegalStateException("MODEL_ONLY_SCREENSHOT_FAILED_"+code));}
                    });
                }catch(Exception refused){pending.submissionFailure(refused);}
            });
            while(!pending.done.await(100,TimeUnit.MILLISECONDS)){
                permit.requireLiveOwner();GuiOwlModelOnlySession.need(SystemClock.elapsedRealtime()<pending.deadline,"original screenshot callback deadline");
            }
            permit.requireLiveOwner();AccessibilityService.ScreenshotResult result=pending.take(SystemClock.elapsedRealtime());
            HardwareBuffer buffer=result.getHardwareBuffer();long sourceTimestamp;
            try{sourceTimestamp=result.getTimestamp();bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
            finally{boolean released=false;try{if(!buffer.isClosed())buffer.close();released=buffer.isClosed();}
                finally{pending.transferComplete(released);}}
            GuiOwlModelOnlySession.need(pending.drained()&&bitmap.getWidth()==window.width&&bitmap.getHeight()==window.height,
                    "original screenshot buffer or display geometry differs");
            window.requireSame(onMain(()->observe(run)));permit.requireLiveOwner();
            BoundedPng output=new BoundedPng();GuiOwlModelOnlySession.need(bitmap.compress(Bitmap.CompressFormat.PNG,100,output),"PNG encode failed");
            byte[] png=output.toByteArray();String sha=MobiMindContract.sha(png);
            String observation=UUID.randomUUID().toString().replace("-","");File path=new File(run.directory,"observation-"+observation+".png");
            MobiMindPrivateFiles.writeNew(path,png);MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            GuiOwlModelOnlySession.need(java.util.Arrays.equals(png,actual.bytes),"persisted original PNG changed");actual.unchangedPath();
            permit.requireLiveOwner();window.requireSame(onMain(()->observe(run)));actual.unchangedPath();
            GuiOwlOwnedControlFrame value=new GuiOwlOwnedControlFrame(permit,window,path,sha,observation,pending,
                    SystemClock.elapsedRealtime(),sourceTimestamp);value.requireCurrent();return value;
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();}
    }
    void requireCurrent()throws Exception{
        permit.requireLiveOwner();window.requireSame(onMain(()->observe(permit.run)));permit.requireLiveOwner();
    }
    /** Invoked on the actual app main looper, not from a saved locator/AX JSON. */
    static WindowState observe(GuiOwlModelOnlySession.Run run)throws Exception{
        GuiOwlModelOnlySession.need(Looper.myLooper()==Looper.getMainLooper(),"actual control window check must run on main");
        run.requireAlive();BackgroundControlActivity activity=run.activity;
        GuiOwlModelOnlySession.need(activity.getClass()==BackgroundControlActivity.class&&!activity.isFinishing()&&!activity.isDestroyed()
                &&activity.hasWindowFocus()&&activity.isTaskRoot()&&activity.controllerEntryCurrent()
                &&HeptaAccessibilityService.connected()==run.service,"original focused owned control activity is not current");
        PublicPermissionControllerUi.Locator current=activity.permissionControllerLocator(run.ownerSha),original=run.controller;
        GuiOwlModelOnlySession.need(current.background&&current.display>1&&current.uid==original.uid&&current.pid==original.pid
                &&current.task==original.task&&current.display==original.display&&current.component.equals(original.component)
                &&current.ownerSha256.equals(original.ownerSha256)&&current.controlGeneration.equals(original.controlGeneration)
                &&current.displayUniqueId.equals(original.displayUniqueId)&&current.displayName.equals(original.displayName),
                "original actual control task/display/owner changed");
        Display display=activity.getDisplay();View decor=activity.getWindow().getDecorView();
        GuiOwlModelOnlySession.need(display!=null&&display.isValid()&&display.getDisplayId()==original.display
                &&display.getName().equals(original.displayName)&&decor!=null&&decor.isAttachedToWindow()
                &&decor.isShown()&&decor.hasWindowFocus(),"actual owned display/decor is unavailable");
        DisplayMetrics metrics=new DisplayMetrics();display.getRealMetrics(metrics);
        int ownWindow;AccessibilityNodeInfo own=decor.createAccessibilityNodeInfo();
        try{GuiOwlModelOnlySession.need(own!=null&&PACKAGE.contentEquals(own.getPackageName()),"actual decor accessibility identity unavailable");
            ownWindow=own.getWindowId();}finally{if(own!=null)own.recycle();}
        SparseArray<List<AccessibilityWindowInfo>> all=run.service.getWindowsOnAllDisplays();
        AccessibilityNodeInfo root=null;
        try{
            List<AccessibilityWindowInfo> windows=all==null?null:all.get(original.display);
            GuiOwlModelOnlySession.need(windows!=null&&windows.size()==1,"only the original own control window may be present on this VD");
            AccessibilityWindowInfo window=windows.get(0);Rect bounds=new Rect();
            // isActive is the global accessibility-active window, not this VD's
            // focused own window. It cannot stand in for the checks below.
            GuiOwlModelOnlySession.need(window!=null&&window.getId()==ownWindow&&window.getDisplayId()==original.display
                    &&window.getType()==AccessibilityWindowInfo.TYPE_APPLICATION&&window.isFocused(),
                    "owned control window/interceptor identity changed");
            root=window.getRoot();GuiOwlModelOnlySession.need(root!=null&&PACKAGE.contentEquals(root.getPackageName())
                    &&root.getWindowId()==ownWindow,"actual control AX root differs");window.getBoundsInScreen(bounds);
            GuiOwlModelOnlySession.need(!bounds.isEmpty()&&bounds.left>=0&&bounds.top>=0&&bounds.right<=metrics.widthPixels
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
            GuiOwlModelOnlySession.need(display>1&&id>=0&&width>0&&height>0&&width<=8192&&height<=8192
                    &&(long)width*height<=24000000L&&rotation>=0&&rotation<=3,"bounded owned model-only geometry required");
            this.display=display;windowId=id;this.width=width;this.height=height;this.rotation=rotation;
            sha=MobiMindContract.sha((display+"|"+id+"|"+width+"|"+height+"|"+rotation+"|"+bounds+"|"+layer+"|"+task+"|"+generation)
                    .getBytes(StandardCharsets.UTF_8));
        }
        void requireSame(WindowState other){GuiOwlModelOnlySession.need(other!=null&&sha.equals(other.sha),"original owned control frame window changed");}
    }
    private static <T>T onMain(Callable<T> operation)throws Exception{
        if(Looper.myLooper()==Looper.getMainLooper())return operation.call();
        FutureTask<T> work=new FutureTask<>(operation);Handler main=new Handler(Looper.getMainLooper());
        if(!main.post(work))throw new IllegalStateException("main control read was not accepted");
        try{return work.get(2000,TimeUnit.MILLISECONDS);}finally{if(!work.isDone())work.cancel(false);}
    }
    private static final class BoundedPng extends ByteArrayOutputStream {
        @Override public synchronized void write(int value){bound(1);super.write(value);}
        @Override public synchronized void write(byte[] value,int offset,int length){bound(length);super.write(value,offset,length);}
        private void bound(int extra){if(extra<0||count>VlmPins.IMAGE_BYTES_LIMIT-extra)throw new IllegalStateException("model-only PNG exceeds byte bound");}
    }
}
