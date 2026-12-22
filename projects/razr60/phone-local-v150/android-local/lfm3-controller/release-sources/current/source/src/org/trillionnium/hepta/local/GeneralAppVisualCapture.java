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
    final String pixelsSha256;
    private final GeneralAppObservation view;
    private final Geometry geometry;
    private final GeneralAppCalendarReadGrant calendarRead;

    private GeneralAppVisualCapture(GeneralAppObservation view,Geometry geometry,File path,String sha,String pixelSha,
            long requested,long callback,long persisted,long sourceTimestamp,Pending pending,GeneralAppObservation.GuiOwlAxImageRead axImage,
            GeneralAppCalendarReadGrant calendarRead)throws Exception{
        this.view=view;this.geometry=geometry;this.pixelsSha256=pixelSha;
        this.calendarRead=calendarRead;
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
                .put("image_path",path.getPath()).put("image_bytes",path.length()).put("image_sha256",sha).put("pixels_sha256",pixelSha)
                .put("capture_requested_elapsed_ms",requested).put("callback_elapsed_ms",callback)
                .put("persisted_elapsed_ms",persisted).put("system_screenshot_timestamp",sourceTimestamp)
                .put("system_timestamp_used_as_elapsed_freshness",false)
                .put("capture_api","AccessibilityService.takeScreenshot(owned_display_id)")
                .put("full_display_image",true).put("cropped",false).put("resized",false)
                .put("complete_graph_rechecked_after_png",axImage==null||axImage.wholeGraph).put("window_owner_rechecked_after_png",true)
                .put("capture_callback_drained",pending.drained()).put("physical_display_input",false)
                .put("grants_coordinate_authority",false).put("business_completion_verified",false);
        if(calendarRead!=null)evidence.put("image_purpose","local_calendar_ocr_only").put("image_sent_to_model",false)
                .put("calendar_read_grant_id",calendarRead.id).put("calendar_read_grant",calendarRead.evidence());
    }

    static GeneralAppVisualCapture capture(final GeneralAppObservation view,final long deadline)throws Exception{
        return capture(view,deadline,null,null);
    }
    static GeneralAppVisualCapture captureAxImage(final GeneralAppObservation view,final long deadline,
            final GeneralAppObservation.GuiOwlAxImageRead axImage)throws Exception{
        if(axImage==null)throw new IllegalStateException("GENERAL_GUI_AX_IMAGE_READ_REQUIRED");
        axImage.requireCapture(view,deadline);return capture(view,deadline,axImage,null);
    }
    static GeneralAppVisualCapture captureCalendar(final GeneralAppObservation view,final long deadline,
            final GeneralAppCalendarReadGrant grant)throws Exception {
        if(grant==null)throw new IllegalStateException("GENERAL_CALENDAR_LIVE_READER_REQUIRED");
        grant.requireOwnerThread();grant.requireCalendar(view);return capture(view,deadline,null,grant);
    }
    private static GeneralAppVisualCapture capture(final GeneralAppObservation view,final long deadline,
            final GeneralAppObservation.GuiOwlAxImageRead axImage,final GeneralAppCalendarReadGrant calendarRead)throws Exception{
        final GeneralAppSession.Run run=view.run;
        if(calendarRead==null){
            if(!run.inference.acceptsObservedImage())throw new IllegalStateException("GENERAL_APP_VISUAL_RUNTIME_REQUIRED");
            if(axImage==null)view.requireVisualCurrent(deadline,true);else axImage.beforeCapture(view,deadline);
        }else{
            if(axImage!=null||run.inference.acceptsObservedImage())throw new IllegalStateException("GENERAL_CALENDAR_TEXT_LANE_REQUIRED");
            view.requireCalendarCurrent(calendarRead,deadline,true);
        }
        final Geometry geometry=Geometry.read(run);
        final Pending pending=new Pending(Math.min(deadline,SystemClock.elapsedRealtime()+5000));
        run.registerVisualCapture(pending);
        Bitmap bitmap=null;
        try{
            run.service.getMainExecutor().execute(new Runnable(){public void run(){
                try{
                    // These are live read checks; neither the image nor a copied
                    // JSON record may supply the original task/window authority.
                    run.requireCurrent();run.resource.requireReadActive();
                    if(calendarRead==null)view.requireVisualWindow();else view.requireCalendarWindow(calendarRead);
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
            // Both modes retain complete owned-window and privileged leaf reads.
            // Pixel mode requires the same full graph; typed AX-image mode
            // independently retains only unchanged original live AX targets.
            if(calendarRead!=null)view.requireCalendarCurrent(calendarRead,deadline,true);
            else if(axImage==null)view.requireVisualCurrent(deadline,true);
            else axImage.afterCapture(view,deadline,pending.requested,pending.callback,persisted);
            geometry.requireSame(Geometry.read(run));actual.unchangedPath();
            String pixelSha=pixels(actual.bytes,geometry,run);
            GeneralAppVisualCapture captured=new GeneralAppVisualCapture(view,geometry,path,sha,pixelSha,
                    pending.requested,pending.callback,persisted,sourceTimestamp,pending,axImage,calendarRead);
            captured.requireCurrent();return captured;
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();}
    }

    void requireCurrent()throws Exception{
        if(calendarRead==null)view.requireVisualCurrent(view.run.workDeadline(),false);
        else view.requireCalendarCurrent(calendarRead,calendarRead.deadline,false);
        geometry.requireSame(Geometry.read(view.run));
    }

    /** The stored file is only source identity. This read does not renew its
     * capture clock or make the old image a current input target. */
    void requireStoredImage()throws Exception {
        view.run.requireCurrent();MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        if(!frame.imageSha256.equals(GeneralAppContract.sha(actual.bytes)))throw new IllegalStateException("GENERAL_VISUAL_SOURCE_PNG_CHANGED");
        actual.unchangedPath();
    }
    private static String pixels(byte[] png,Geometry geometry,GeneralAppSession.Run run)throws Exception {
        int[] size=UiVenusInputContract.png(png);Bitmap decoded=null;
        if(size[0]!=geometry.width||size[1]!=geometry.height)throw new IllegalStateException("GENERAL_VISUAL_PNG_GEOMETRY_CHANGED");
        try {
            android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
            options.inScaled=false;options.inPremultiplied=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            decoded=android.graphics.BitmapFactory.decodeByteArray(png,0,png.length,options);
            if(decoded==null||decoded.getWidth()!=geometry.width||decoded.getHeight()!=geometry.height)
                throw new IllegalStateException("GENERAL_VISUAL_PNG_DECODE_GEOMETRY");
            int[] argb=new int[Math.multiplyExact(geometry.width,geometry.height)];
            decoded.getPixels(argb,0,geometry.width,0,0,geometry.width,geometry.height);
            return GeneralAppVisualPixels.sha(geometry.width,geometry.height,argb,run::requireCurrent);
        } finally {if(decoded!=null)decoded.recycle();}
    }
    /** A different actual takeScreenshot callback, requested after the private
     * root preparation. All work keeps the preparation's original deadline.
     * Only local complete AX/geometry reads follow the slow privileged reads. */
    Fresh capturePrepared(final GeneralAppObservation fresh,final GeneralAppResource.PreparedVisual prepared)throws Exception {
        final GeneralAppSession.Run run=view.run;
        if(fresh==null||fresh==view||fresh.run!=run||prepared==null||prepared.source!=this
                ||!view.graph.sha256.equals(fresh.graph.sha256)||!view.graph.window.same(fresh.graph.window)
                ||!view.after.taskTokenId.equals(fresh.after.taskTokenId)||view.after.parentTaskId!=fresh.after.parentTaskId)
            throw new GeneralAppObservation.StaleFrame("GENERAL_VISUAL_SOURCE_WINDOW_OR_TASK_CHANGED");
        prepared.beginCapture();requireStoredImage();requirePreparedGraph(fresh,prepared);
        geometry.requireSame(Geometry.read(run));
        final String captureId=java.util.UUID.randomUUID().toString().replace("-","");
        final Pending pending=new Pending(prepared.inputDeadline);run.registerVisualCapture(pending);
        Bitmap bitmap=null;
        try {
            run.service.getMainExecutor().execute(()->{
                try {
                    prepared.requireCaptureReady();
                    if(calendarRead==null)fresh.requireVisualWindow();else fresh.requireCalendarWindow(calendarRead);
                    geometry.requireSame(Geometry.read(run));
                    if(!pending.begin(SystemClock.elapsedRealtime()))return;
                    run.service.takeScreenshot(geometry.display,run.service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(new IllegalStateException("GENERAL_VISUAL_FRESH_SCREENSHOT_FAILED_"+code));}
                    });
                } catch(Exception error){pending.submissionFailure(error);}
            });
            while(!pending.done.await(20,TimeUnit.MILLISECONDS))prepared.requireReady();
            prepared.requireReady();AccessibilityService.ScreenshotResult result=pending.take(SystemClock.elapsedRealtime());
            HardwareBuffer buffer=result.getHardwareBuffer();long platformTimestamp;
            try{platformTimestamp=result.getTimestamp();bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
            finally{boolean released=false;try{if(!buffer.isClosed())buffer.close();released=buffer.isClosed();}
                finally{pending.transferComplete(released);}}
            if(!pending.drained()||bitmap.getWidth()!=geometry.width||bitmap.getHeight()!=geometry.height)
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_BUFFER_OR_GEOMETRY");
            prepared.requireReady();geometry.requireSame(Geometry.read(run));
            BoundedPng bytes=new BoundedPng();if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes))
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_PNG_ENCODING");
            byte[] png=bytes.toByteArray();String sha=GeneralAppContract.sha(png),pixelSha=pixels(png,geometry,run);
            if(!pixelsSha256.equals(pixelSha)){
                if(calendarRead==null)throw new GeneralAppObservation.StaleFrame("GENERAL_VISUAL_FULL_IMAGE_PIXELS_CHANGED");
                // Preserve the rejected complete image. It is never an input target.
                File rejected=new File(run.resource.directory,"visual-rejected-"+captureId+".png");
                MobiMindPrivateFiles.writeNew(rejected,png);
                MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(rejected,VlmPins.IMAGE_BYTES_LIMIT,true);
                if(!sha.equals(GeneralAppContract.sha(held.bytes))||held.bytes.length!=png.length)
                    throw new IllegalStateException("GENERAL_VISUAL_REJECTED_PERSISTENCE_CHANGED");
                held.unchangedPath();
                throw new UnsentPixelsChanged(this,fresh,prepared,pending,captureId,rejected,sha,pixelSha,
                        SystemClock.elapsedRealtime());
            }
            prepared.requireReady();File path=new File(run.resource.directory,"visual-fresh-"+captureId+".png");
            MobiMindPrivateFiles.writeNew(path,png);MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!sha.equals(GeneralAppContract.sha(actual.bytes))||actual.bytes.length!=png.length)
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_PERSISTENCE_CHANGED");
            actual.unchangedPath();requirePreparedGraph(fresh,prepared);geometry.requireSame(Geometry.read(run));
            requireStoredImage();prepared.requireReady();
            Fresh value=new Fresh(this,fresh,prepared,captureId,path,sha,pixelSha,pending.requested,
                    pending.callback,SystemClock.elapsedRealtime(),platformTimestamp);value.requireFor(this,prepared);return value;
        } finally {pending.retire();if(bitmap!=null)bitmap.recycle();}
    }
    /** Only the actual full-pixel comparison above constructs this witness.
     * No claim or Fresh input object has been constructed at this call site. */
    static final class UnsentPixelsChanged extends java.io.IOException {
        final GeneralAppVisualCapture source;final GeneralAppObservation fresh;
        final GeneralAppResource.PreparedVisual prepared;final String captureId,imageSha,pixelsSha;
        final File image;final long failedAt,requested,callback;
        private final Pending pending;
        private UnsentPixelsChanged(GeneralAppVisualCapture source,GeneralAppObservation fresh,
                GeneralAppResource.PreparedVisual prepared,Pending pending,String id,File path,
                String imageSha,String pixelsSha,long failedAt)throws Exception {
            super("GENERAL_VISUAL_FULL_IMAGE_PIXELS_CHANGED");
            this.source=source;this.fresh=fresh;this.prepared=prepared;this.pending=pending;
            captureId=id;image=path;this.imageSha=imageSha;this.pixelsSha=pixelsSha;this.failedAt=failedAt;
            requested=pending.requested;callback=pending.callback;requireFor(source,prepared);
        }
        void requireFor(GeneralAppVisualCapture expected,GeneralAppResource.PreparedVisual ticket)throws Exception {
            if(source!=expected||prepared!=ticket||ticket.source!=source||source.calendarRead==null
                    ||fresh==source.view||fresh.run!=source.view.run||!pending.drained()
                    ||requested<ticket.preparedAt||callback<requested||callback>=ticket.inputDeadline
                    ||failedAt<callback||source.pixelsSha256.equals(pixelsSha))
                throw new IllegalStateException("GENERAL_CALENDAR_UNSENT_PIXELS_WITNESS");
            MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(image,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!imageSha.equals(GeneralAppContract.sha(held.bytes)))
                throw new IllegalStateException("GENERAL_VISUAL_REJECTED_IMAGE_CHANGED");
            held.unchangedPath();
        }
        JSONObject evidence()throws Exception {
            requireFor(source,prepared);
            return new JSONObject().put("source_image_sha256",source.frame.imageSha256)
                    .put("source_pixels_sha256",source.pixelsSha256).put("rejected_capture_id",captureId)
                    .put("rejected_image_path",image.getPath()).put("rejected_image_sha256",imageSha)
                    .put("rejected_pixels_sha256",pixelsSha).put("capture_requested_elapsed_ms",requested)
                    .put("callback_elapsed_ms",callback).put("failed_elapsed_ms",failedAt)
                    .put("preparation_id",prepared.id).put("prepared_elapsed_ms",prepared.preparedAt)
                    .put("old_ticket_deadline_elapsed_ms",prepared.inputDeadline)
                    .put("old_rpc_deadline_elapsed_ms",prepared.requestDeadline)
                    .put("capture_drained",pending.drained()).put("full_image_pixels_equal",false);
        }
    }
    private void requirePreparedGraph(GeneralAppObservation view,GeneralAppResource.PreparedVisual prepared)throws Exception {
        prepared.requireReady();
        if(calendarRead==null)view.requireVisualWindow();else view.requireCalendarWindow(calendarRead);
        try(GeneralAppObservation.Graph graph=GeneralAppObservation.Graph.readPreparedVisual(view.run,prepared.inputDeadline,prepared)) {
            if(!view.graph.sha256.equals(graph.sha256)||!view.graph.window.same(graph.window))
                throw new GeneralAppObservation.StaleFrame("GENERAL_VISUAL_FRESH_GRAPH_CHANGED");
        }
        prepared.requireReady();
    }
    static final class Fresh {
        final String id,sha256,pixelsSha256;final File path;final long requested,callback,finished,platformTimestamp;
        private final GeneralAppVisualCapture source;private final GeneralAppObservation view;
        private final GeneralAppResource.PreparedVisual prepared;
        private Fresh(GeneralAppVisualCapture source,GeneralAppObservation view,GeneralAppResource.PreparedVisual prepared,
                String id,File path,String sha,String pixels,long requested,long callback,long finished,long platformTimestamp) {
            this.source=source;this.view=view;this.prepared=prepared;this.id=id;this.path=path;sha256=sha;pixelsSha256=pixels;
            this.requested=requested;this.callback=callback;this.finished=finished;this.platformTimestamp=platformTimestamp;
        }
        void requireFor(GeneralAppVisualCapture expected,GeneralAppResource.PreparedVisual ticket)throws Exception {
            ticket.requireReady();long now=SystemClock.elapsedRealtime();
            if(source!=expected||prepared!=ticket||ticket.source!=expected||view.run!=expected.view.run
                    ||id.equals(expected.frame.observationId)||path.equals(expected.frame.image)
                    ||requested<ticket.preparedAt||callback<requested||finished<callback||now<finished||now>=ticket.inputDeadline
                    ||!pixelsSha256.equals(expected.pixelsSha256))
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_PRIVATE_BINDING_CHANGED");
            MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!sha256.equals(GeneralAppContract.sha(held.bytes)))throw new IllegalStateException("GENERAL_VISUAL_FRESH_PNG_CHANGED");
            held.unchangedPath();ticket.requireReady();
        }
        JSONObject evidence()throws Exception {
            return new JSONObject().put("schema","hepta.general-app-fresh-visual-input.v1")
                    .put("source_observation_id",source.frame.observationId).put("source_image_sha256",source.frame.imageSha256)
                    .put("source_pixels_sha256",source.pixelsSha256).put("fresh_observation_id",id).put("fresh_image_path",path.getPath())
                    .put("fresh_image_sha256",sha256).put("fresh_pixels_sha256",pixelsSha256).put("preparation_id",prepared.id)
                    .put("capture_requested_elapsed_ms",requested).put("callback_elapsed_ms",callback).put("finished_elapsed_ms",finished)
                    .put("system_screenshot_timestamp",platformTimestamp).put("system_timestamp_used_as_elapsed_freshness",false)
                    .put("display_id",source.frame.displayId).put("window_id",source.frame.windowId)
                    .put("width",source.frame.width).put("height",source.frame.height).put("rotation",source.frame.rotation)
                    .put("different_real_capture",true).put("full_image_pixels_equal",true).put("atomic_compare_and_dispatch",false);
        }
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
