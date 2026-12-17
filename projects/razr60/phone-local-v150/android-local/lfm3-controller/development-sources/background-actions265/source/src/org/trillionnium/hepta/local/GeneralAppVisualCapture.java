package org.trillionnium.hepta.local;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** One original, uncropped owned-VD image. This producer supplies model input,
 * never a node, coordinate, Android input permit or proof of business success. */
final class GeneralAppVisualCapture {
    final LocalInference.CurrentFrame frame;
    final JSONObject evidence;
    private final GeneralAppObservation view;
    private final Geometry geometry;

    private GeneralAppVisualCapture(GeneralAppObservation view,Geometry geometry,File path,String sha,
            long requested,long callback,long persisted,long sourceTimestamp,Pending pending)throws Exception{
        this.view=view;this.geometry=geometry;
        GeneralAppSession.Run run=view.run;
        frame=new LocalInference.CurrentFrame(path,run.task,run.intent.ownerSha256,view.id,run.resource.generation,
                run.resource.target().packageName,sha,geometry.width,geometry.height,geometry.display,
                view.evidence.getInt("window_id"),geometry.rotation,requested,
                run.intent.owner.getBytes(StandardCharsets.UTF_8),new LocalInference.Currentness(){
                    public void requireCurrent()throws Exception{GeneralAppVisualCapture.this.requireCurrent();}
                });
        evidence=new JSONObject().put("schema","hepta.general-app-owned-visual-input.v1")
                .put("task_id",run.task).put("generation",run.resource.generation).put("observation_id",view.id)
                .put("owner_sha256",run.intent.ownerSha256).put("target_sha256",run.resource.target().sha256)
                .put("display_id",geometry.display).put("window_id",frame.windowId)
                .put("task_id_android",view.evidence.getInt("task_id_android"))
                .put("width",geometry.width).put("height",geometry.height).put("rotation",geometry.rotation)
                .put("graph_sha256",view.graph.sha256).put("window_set_sha256",view.evidence.getString("window_set_sha256"))
                .put("image_path",path.getPath()).put("image_bytes",path.length()).put("image_sha256",sha)
                .put("capture_requested_elapsed_ms",requested).put("callback_elapsed_ms",callback)
                .put("persisted_elapsed_ms",persisted).put("system_screenshot_timestamp",sourceTimestamp)
                .put("system_timestamp_used_as_elapsed_freshness",false)
                .put("capture_api","AccessibilityService.takeScreenshot(owned_display_id)")
                .put("full_display_image",true).put("cropped",false).put("resized",false)
                .put("complete_graph_rechecked_after_png",true).put("window_owner_rechecked_after_png",true)
                .put("capture_callback_drained",pending.drained()).put("physical_display_input",false)
                .put("grants_coordinate_authority",false).put("business_completion_verified",false);
    }

    static GeneralAppVisualCapture capture(final GeneralAppObservation view,final long deadline)throws Exception{
        final GeneralAppSession.Run run=view.run;
        if(!run.inference.acceptsObservedImage())throw new IllegalStateException("GENERAL_APP_VISUAL_RUNTIME_REQUIRED");
        view.requireVisualCurrent(deadline,true);
        final Geometry geometry=Geometry.read(run);
        final Pending pending=new Pending(Math.min(deadline,SystemClock.elapsedRealtime()+5000));
        run.registerVisualCapture(pending);
        Bitmap bitmap=null;
        try{
            run.service.getMainExecutor().execute(new Runnable(){public void run(){
                try{
                    // These are live read checks; neither the image nor a copied
                    // JSON record may supply the original task/window authority.
                    run.requireCurrent();run.resource.requireReadActive();view.requireVisualWindow();
                    geometry.requireSame(Geometry.read(run));
                    if(!pending.begin(SystemClock.elapsedRealtime()))return;
                    run.service.takeScreenshot(geometry.display,run.service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){
                            pending.success(result,SystemClock.elapsedRealtime());
                        }
                        public void onFailure(int code){
                            pending.failure(new IllegalStateException("GENERAL_APP_SCREENSHOT_FAILED_"+code));
                        }
                    });
                }catch(Exception failure){pending.submissionFailure(failure);}
            }});
            while(!pending.done.await(100,TimeUnit.MILLISECONDS)){
                run.requireCurrent();run.resource.requireReadActive();
                if(SystemClock.elapsedRealtime()>=pending.deadline)
                    throw new IllegalStateException("GENERAL_APP_SCREENSHOT_CALLBACK_DEADLINE");
            }
            run.requireCurrent();AccessibilityService.ScreenshotResult result=pending.take(SystemClock.elapsedRealtime());
            long sourceTimestamp;HardwareBuffer delivered=result.getHardwareBuffer();
            try{sourceTimestamp=result.getTimestamp();bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
            finally{
                boolean released=false;
                try{if(!delivered.isClosed())delivered.close();released=delivered.isClosed();}
                finally{pending.transferComplete(released);}
            }
            // copyScreenshot consumes and closes the one delivered hardware buffer.
            if(!pending.drained())throw new IllegalStateException("GENERAL_APP_SCREENSHOT_BUFFER_DRAIN_UNKNOWN");
            if(bitmap.getWidth()!=geometry.width||bitmap.getHeight()!=geometry.height)
                throw new IllegalStateException("GENERAL_APP_SCREENSHOT_GEOMETRY_CHANGED");
            run.requireCurrent();geometry.requireSame(Geometry.read(run));
            BoundedPng bytes=new BoundedPng();
            if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes))
                throw new IllegalStateException("GENERAL_APP_SCREENSHOT_ENCODING_FAILED");
            run.requireCurrent();if(SystemClock.elapsedRealtime()>=deadline)
                throw new IllegalStateException("GENERAL_APP_VISUAL_OBSERVATION_DEADLINE");
            byte[] png=bytes.toByteArray();
            File path=new File(run.resource.directory,"observation-"+view.id+".png");
            MobiMindPrivateFiles.writeNew(path,png);
            MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            String sha=GeneralAppContract.sha(png);
            if(actual.bytes.length!=png.length||!sha.equals(GeneralAppContract.sha(actual.bytes)))
                throw new IllegalStateException("GENERAL_APP_SCREENSHOT_PERSISTENCE_CHANGED");
            actual.unchangedPath();long persisted=SystemClock.elapsedRealtime();
            // Preserve the original complete AX/window-set and privileged leaf
            // binding on both sides of this actual PNG. No stale graph is promoted.
            view.requireVisualCurrent(deadline,true);geometry.requireSame(Geometry.read(run));actual.unchangedPath();
            GeneralAppVisualCapture captured=new GeneralAppVisualCapture(view,geometry,path,sha,
                    pending.requested,pending.callback,persisted,sourceTimestamp,pending);
            captured.requireCurrent();return captured;
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();}
    }

    void requireCurrent()throws Exception{
        view.requireVisualCurrent(view.run.workDeadline(),false);
        geometry.requireSame(Geometry.read(view.run));
    }

    /** Handoff owns every platform buffer until the worker takes it exactly once.
     * A retired or duplicate callback closes its own buffer and cannot resurrect work.
     * The independent pending-drain bit remains false after an issued timeout. */
    static class Handoff<T> {
        interface Release<T>{void close(T value);}
        final CountDownLatch done=new CountDownLatch(1);final long deadline;final Release<T> release;
        private boolean issued,completed,retired,taken,callbackReturned,transferReleased,releaseFailed;
        private int releasing;private T value;private Exception failure;
        long requested,callback;
        Handoff(long deadline,Release<T> release){if(deadline<=0||release==null)throw new IllegalArgumentException("capture handoff required");this.deadline=deadline;this.release=release;}
        synchronized boolean begin(long now){
            if(retired||issued||completed)return false;
            if(now<=0||now>=deadline){failure=new IllegalStateException("GENERAL_APP_SCREENSHOT_START_DEADLINE");completed=true;done.countDown();return false;}
            issued=true;requested=now;return true;
        }
        void success(T next,long now){
            boolean accepted;
            synchronized(this){
                callbackReturned=true;
                accepted=next!=null&&issued&&!completed&&!retired&&now>=requested&&now<deadline;
                if(!completed){completed=true;callback=now;
                    if(accepted)value=next;else failure=new IllegalStateException("GENERAL_APP_SCREENSHOT_CALLBACK_RETIRED_OR_LATE");
                    done.countDown();}
                if(!accepted&&next!=null)releasing++;
            }
            if(!accepted&&next!=null)releaseOwned(next);
        }
        synchronized void failure(Exception error){callbackReturned=true;finishFailure(error);}
        synchronized void submissionFailure(Exception error){finishFailure(error);}
        private void finishFailure(Exception error){if(completed)return;completed=true;failure=error==null?new IllegalStateException("GENERAL_APP_SCREENSHOT_UNKNOWN_FAILURE"):error;done.countDown();}
        synchronized T take(long now)throws Exception{
            if(retired||taken||!completed||failure!=null||value==null||now>=deadline){
                if(failure!=null)throw failure;throw new IllegalStateException("GENERAL_APP_SCREENSHOT_NO_CURRENT_CALLBACK");
            }
            taken=true;T result=value;value=null;return result;
        }
        void retire(){T abandoned;
            synchronized(this){retired=true;abandoned=value;value=null;if(abandoned!=null)releasing++;}
            if(abandoned!=null)releaseOwned(abandoned);
        }
        synchronized void transferComplete(boolean released){
            if(!taken)throw new IllegalStateException("GENERAL_APP_SCREENSHOT_TRANSFER_NOT_OWNED");
            if(!released)releaseFailed=true;transferReleased=released;
        }
        private void releaseOwned(T owned){
            boolean known=false;
            try{release.close(owned);known=true;}catch(RuntimeException unknown){/* retained as cleanup unknown */}
            finally{synchronized(this){if(!known)releaseFailed=true;releasing--;}}
        }
        synchronized boolean drained(){return (!issued||callbackReturned)&&value==null&&releasing==0&&!releaseFailed&&(!taken||transferReleased);}
    }
    static final class Pending extends Handoff<AccessibilityService.ScreenshotResult> {
        Pending(long deadline){super(deadline,result->{HardwareBuffer buffer=result.getHardwareBuffer();buffer.close();
            if(!buffer.isClosed())throw new IllegalStateException("GENERAL_APP_SCREENSHOT_BUFFER_RELEASE_UNKNOWN");});}
    }
    private static final class BoundedPng extends ByteArrayOutputStream {
        @Override public synchronized void write(int value){bound(1);super.write(value);}
        @Override public synchronized void write(byte[] value,int offset,int length){bound(length);super.write(value,offset,length);}
        private void bound(int extra){if(extra<0||count>VlmPins.IMAGE_BYTES_LIMIT-extra)
            throw new IllegalStateException("GENERAL_APP_SCREENSHOT_BYTE_BOUND");}
    }
    private static final class Geometry {
        final int display,width,height,rotation;
        Geometry(int display,int width,int height,int rotation){
            if(display<=1||width<=0||height<=0||width>8192||height>8192||(long)width*height>24000000L||rotation<0||rotation>3)
                throw new IllegalStateException("GENERAL_APP_OWNED_SCREENSHOT_GEOMETRY_REQUIRED");
            this.display=display;this.width=width;this.height=height;this.rotation=rotation;
        }
        static Geometry read(GeneralAppSession.Run run)throws Exception{
            run.requireCurrent();run.resource.requireReadActive();run.resource.appDisplay(run.resource.display);
            DisplayManager manager=(DisplayManager)run.service.getSystemService(Context.DISPLAY_SERVICE);
            Display actual=manager==null?null:manager.getDisplay(run.resource.display);
            if(actual==null||!actual.isValid()||actual.getDisplayId()!=run.resource.display
                    ||!("hepta-bg-"+run.resource.generation).equals(actual.getName()))
                throw new IllegalStateException("GENERAL_APP_OWNED_SCREENSHOT_DISPLAY_CHANGED");
            DisplayMetrics metrics=new DisplayMetrics();actual.getRealMetrics(metrics);
            return new Geometry(actual.getDisplayId(),metrics.widthPixels,metrics.heightPixels,actual.getRotation());
        }
        void requireSame(Geometry other){if(other==null||display!=other.display||width!=other.width||height!=other.height||rotation!=other.rotation)
            throw new IllegalStateException("GENERAL_APP_SCREENSHOT_DISPLAY_OR_ROTATION_CHANGED");}
    }
}
