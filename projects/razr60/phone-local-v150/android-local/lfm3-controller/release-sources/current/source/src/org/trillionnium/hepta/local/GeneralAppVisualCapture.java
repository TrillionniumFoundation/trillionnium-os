package org.trillionnium.hepta.local;

import org.trillionnium.hepta.background.GeneralAppCalendarRoundedScope;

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
    private final GeneralAppObservation.AxNodeClick axNode;

    private GeneralAppVisualCapture(GeneralAppObservation view,Geometry geometry,File path,String sha,String pixelSha,
            long requested,long callback,long persisted,long sourceTimestamp,Pending pending,GeneralAppObservation.GuiOwlAxImageRead axImage,
            GeneralAppCalendarReadGrant calendarRead,GeneralAppObservation.AxNodeClick axNode)throws Exception{
        this.view=view;this.geometry=geometry;this.pixelsSha256=pixelSha;
        this.calendarRead=calendarRead;this.axNode=axNode;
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
        if(axNode!=null)evidence.put("image_purpose","local_ax_input_freshness_only").put("image_sent_to_model",false)
                .put("ax_node_point",axNode.point.evidence());
    }

    /** One diagnostic-only, uncropped image of the original empty owned home.
     * It is not assigned to view.visual, never creates CurrentFrame and cannot
     * become model input, a fresh AX target, an input permit or success proof. */
    static JSONObject captureProductHomeDiagnostic(final GeneralAppObservation view,
            final GeneralAppProductSearchTool.Grant grant,final long startupDeadline)throws Exception{
        final GeneralAppSession.Run run=view.run;
        final long started=SystemClock.elapsedRealtime();
        final long deadline=Math.min(startupDeadline,started+ProductSearchWorkflow.HOME_DIAGNOSTIC_MS);
        final String stem="product-home-diagnostic-"+grant.workflow.id;
        final JSONObject audit=new JSONObject().put("schema","hepta.product-empty-home-diagnostic.v1")
                .put("binding",grant.binding.evidence()).put("workflow_id",grant.workflow.id)
                .put("source_observation_id",view.id).put("source_graph_sha256",view.graph.sha256)
                .put("source_window_set_sha256",view.graph.window.set.sha256)
                .put("display_id",view.graph.window.display).put("window_id",view.graph.window.id)
                .put("task_id_android",view.graph.window.task)
                .put("source_ax_started_elapsed_ms",view.started).put("source_ax_finished_elapsed_ms",view.completed)
                .put("started_elapsed_ms",started).put("original_startup_deadline_elapsed_ms",startupDeadline)
                .put("diagnostic_deadline_elapsed_ms",deadline).put("source_ax",JSONObject.NULL).put("image",JSONObject.NULL)
                .put("window_set",view.graph.window.set.rows).put("window_before",new JSONObject(view.after.evidence()))
                .put("window_after",JSONObject.NULL).put("display_state_before",JSONObject.NULL).put("display_state_after",JSONObject.NULL)
                .put("activity_lifecycle_observed",false).put("activity_resumed",JSONObject.NULL)
                .put("activity_lifecycle","unknown").put("window_focus_is_lifecycle_proof",false)
                .put("ax_png_same_instant_or_graph_verified",false).put("image_sent_to_model",false)
                .put("grants_input_authority",false).put("business_completion_verified",false).put("physical_input_count",0)
                .put("complete",false).put("error_class",JSONObject.NULL).put("error",JSONObject.NULL);
        final Pending pending=new Pending(Math.min(deadline,started+5000));
        Bitmap bitmap=null;boolean registered=false;Exception fatal=null;
        String unavailable=null;Geometry geometry=null;
        final java.util.concurrent.atomic.AtomicReference<Exception> callbackSafetyFailure=new java.util.concurrent.atomic.AtomicReference<>();
        try{
            grant.requireUnclaimedHomeReadiness(view,startupDeadline);
            if(view.evidence.optBoolean("image_captured")||started<view.completed||started-view.completed>=ProductSearchWorkflow.MAX_FRAME_AGE_MS
                    )throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_SOURCE_OR_BUDGET");
            if(deadline-started<=1000)throw new HomeDiagnosticUnavailable("DIAGNOSTIC_DEADLINE",null);
            geometry=Geometry.read(run);final Geometry originalGeometry=geometry;
            audit.put("display_state_before",productDiagnosticDisplayState(run,geometry));
            final File sourcePath=new File(run.resource.directory,"observation-"+view.id+".json");
            final MobiMindPrivateFiles.Read source=diagnosticRead(sourcePath,1024*1024);
            final JSONObject original=new JSONObject(new String(source.bytes,StandardCharsets.UTF_8));
            if(!view.id.equals(original.optString("observation_id"))||!run.task.equals(original.optString("task_id"))
                    ||!view.graph.sha256.equals(original.optString("graph_sha256"))
                    ||!view.graph.window.set.sha256.equals(original.optString("window_set_sha256"))
                    ||!original.optBoolean("complete")||original.optBoolean("image_captured"))
                throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_ORIGINAL_AX_CHANGED");
            source.unchangedPath();
            audit.put("source_ax",new JSONObject().put("name",sourcePath.getName()).put("bytes",source.bytes.length)
                    .put("sha256",GeneralAppContract.sha(source.bytes)));
            grant.requireHomeDiagnosticWindow(view);run.registerVisualCapture(pending);registered=true;
            AccessibilityScreenshotCapture.request(run.service,originalGeometry.display,pending.deadline,
                    pending::waiting,()->{
                        try{grant.requireHomeDiagnosticWindow(view);originalGeometry.requireSame(Geometry.read(run));return true;}
                        catch(Exception failure){callbackSafetyFailure.set(failure);throw failure;}
                    },pending::begin,new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(new HomeDiagnosticUnavailable("SCREENSHOT_UNAVAILABLE",
                                new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_SCREENSHOT_"+code)));}
                    },failure->{
                        if(callbackSafetyFailure.get()!=null)pending.submissionFailure(callbackSafetyFailure.get());
                        else pending.submissionFailure(new HomeDiagnosticUnavailable("SCREENSHOT_UNAVAILABLE",failure));
                    });
            while(!pending.done.await(100,TimeUnit.MILLISECONDS)){
                grant.requireCurrent();
                if(SystemClock.elapsedRealtime()>=pending.deadline)
                    throw new HomeDiagnosticUnavailable("DIAGNOSTIC_DEADLINE",null);
            }
            grant.requireCurrent();AccessibilityService.ScreenshotResult result;
            try{result=pending.take(SystemClock.elapsedRealtime());}
            catch(Exception failure){
                if(callbackSafetyFailure.get()!=null)throw callbackSafetyFailure.get();
                throw new HomeDiagnosticUnavailable("SCREENSHOT_UNAVAILABLE",failure);
            }
            long timestamp;HardwareBuffer delivered=result.getHardwareBuffer();
            try{timestamp=result.getTimestamp();
                try{bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
                catch(Exception failure){throw new HomeDiagnosticUnavailable("ENCODING_UNAVAILABLE",failure);}
            }
            finally{
                boolean released=false;
                try{if(!delivered.isClosed())delivered.close();released=delivered.isClosed();}
                finally{pending.transferComplete(released);}
            }
            if(!pending.drained()||bitmap.getWidth()!=geometry.width||bitmap.getHeight()!=geometry.height)
                throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_BUFFER_OR_GEOMETRY");
            geometry.requireSame(Geometry.read(run));grant.requireCurrent();
            DiagnosticPng bytes=new DiagnosticPng();
            try{
                if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes))
                    throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_ENCODING");
            }catch(Exception failure){throw new HomeDiagnosticUnavailable("ENCODING_UNAVAILABLE",failure);}
            if(SystemClock.elapsedRealtime()>=deadline)throw new HomeDiagnosticUnavailable("DIAGNOSTIC_DEADLINE",null);
            byte[] png=bytes.toByteArray();String sha=GeneralAppContract.sha(png);
            File path=new File(run.resource.directory,stem+".png");diagnosticWrite(path,png);
            MobiMindPrivateFiles.Read actual=diagnosticRead(path,4*1024*1024);
            if(actual.bytes.length!=png.length||!sha.equals(GeneralAppContract.sha(actual.bytes)))
                throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_PNG_CHANGED");
            actual.unchangedPath();
            audit.put("image",new JSONObject().put("name",path.getName()).put("bytes",png.length).put("sha256",sha)
                    .put("width",geometry.width).put("height",geometry.height).put("rotation",geometry.rotation)
                    .put("display_id",geometry.display).put("capture_requested_elapsed_ms",pending.requested)
                    .put("callback_elapsed_ms",pending.callback).put("persisted_elapsed_ms",SystemClock.elapsedRealtime())
                    .put("system_screenshot_timestamp",timestamp).put("system_timestamp_used_as_elapsed_freshness",false)
                    .put("capture_api","AccessibilityService.takeScreenshot(owned_display_id)")
                    .put("full_display_image",true).put("cropped",false).put("resized",false));
            grant.requireHomeDiagnosticWindow(view);
            org.trillionnium.hepta.background.WindowOwnership current=run.resource.window(view.graph.window.id,view.graph.window.task,
                    Math.min(deadline,SystemClock.elapsedRealtime()+4000));
            current.requireMatches(run.resource.target(),run.resource.generation,geometry.display,
                    view.graph.window.id,view.graph.window.task,SystemClock.elapsedRealtime());
            if(!view.after.taskTokenId.equals(current.taskTokenId)||view.after.parentTaskId!=current.parentTaskId)
                throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_OWNED_TASK_CHANGED");
            grant.requireHomeDiagnosticWindow(view);geometry.requireSame(Geometry.read(run));source.unchangedPath();actual.unchangedPath();
            audit.put("window_after",new JSONObject(current.evidence()))
                    .put("display_state_after",productDiagnosticDisplayState(run,geometry));
            grant.requireCurrent();
            if(SystemClock.elapsedRealtime()>=deadline)throw new HomeDiagnosticUnavailable("DIAGNOSTIC_DEADLINE",null);
            audit.put("complete",true);
        }catch(Exception failure){
            if(failure instanceof HomeDiagnosticUnavailable)unavailable=((HomeDiagnosticUnavailable)failure).code;
            else fatal=failure;
            diagnosticError(audit,failure);
        }finally{
            pending.retire();if(bitmap!=null)bitmap.recycle();
            if(!pending.drained()){
                fatal=new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_CALLBACK_DRAIN_UNKNOWN");
                audit.put("complete",false);diagnosticError(audit,fatal);
            }
            audit.put("capture_registered",registered).put("capture_callback_drained",pending.drained());
        }
        boolean ownershipRevalidated=false;
        if(fatal==null)try{
            // On the original worker, even an unavailable diagnostic must leave
            // custody intact. The next workflow read is a new complete AX capture.
            grant.requireCurrent();grant.requireHomeDiagnosticWindow(view);
            if(geometry!=null)geometry.requireSame(Geometry.read(run));
            ownershipRevalidated=true;
        }catch(Exception failure){fatal=failure;audit.put("complete",false);diagnosticError(audit,failure);}
        audit.put("ownership_revalidated",ownershipRevalidated).put("continuation_allowed",fatal==null)
                .put("availability_error",unavailable==null?JSONObject.NULL:unavailable)
                .put("finished_elapsed_ms",SystemClock.elapsedRealtime());
        File record=new File(run.resource.directory,stem+".json");String sha=null;int size=0;boolean recorded=false;
        try{
            byte[] raw=audit.toString().getBytes(StandardCharsets.UTF_8);diagnosticWrite(record,raw);
            MobiMindPrivateFiles.Read saved=diagnosticRead(record,1024*1024);sha=GeneralAppContract.sha(raw);
            if(saved.bytes.length!=raw.length||!sha.equals(GeneralAppContract.sha(saved.bytes)))
                throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_RECORD_CHANGED");
            saved.unchangedPath();size=raw.length;recorded=true;
        }catch(HomeDiagnosticUnavailable failure){unavailable="STORAGE_UNAVAILABLE";audit.put("complete",false);}
        if(fatal!=null)throw fatal;
        return new JSONObject().put("schema","hepta.product-empty-home-diagnostic-reference.v2")
                .put("name",record.getName()).put("record_available",recorded)
                .put("bytes",recorded?size:JSONObject.NULL).put("sha256",recorded?sha:JSONObject.NULL)
                .put("complete",recorded&&audit.getBoolean("complete")).put("continuation_allowed",true)
                .put("availability_error",unavailable==null?JSONObject.NULL:unavailable)
                .put("capture_callback_drained",true).put("ownership_revalidated",ownershipRevalidated);
    }
    private static final class HomeDiagnosticUnavailable extends Exception{
        final String code;HomeDiagnosticUnavailable(String code,Throwable cause){super(code,cause);this.code=code;}
    }
    private static void diagnosticError(JSONObject audit,Exception failure)throws Exception{
        String message=String.valueOf(failure.getMessage());
        audit.put("error_class",failure.getClass().getName()).put("error",message.substring(0,Math.min(message.length(),256)));
    }
    /** Only storage capacity/device errors are optional. Path, ownership,
     * changed bytes, duplicate files and unknown errors retain fail-closed behavior. */
    private static boolean diagnosticStorageUnavailable(Exception failure){
        if(!(failure instanceof android.system.ErrnoException))return false;
        int n=((android.system.ErrnoException)failure).errno;
        return n==android.system.OsConstants.ENOSPC||n==android.system.OsConstants.EDQUOT
                ||n==android.system.OsConstants.EIO||n==android.system.OsConstants.EROFS;
    }
    private static void diagnosticWrite(File path,byte[] bytes)throws Exception{
        try{MobiMindPrivateFiles.writeNew(path,bytes);}
        catch(Exception failure){if(diagnosticStorageUnavailable(failure))throw new HomeDiagnosticUnavailable("STORAGE_UNAVAILABLE",failure);throw failure;}
    }
    private static MobiMindPrivateFiles.Read diagnosticRead(File path,int maximum)throws Exception{
        try{return MobiMindPrivateFiles.read(path,maximum,true);}
        catch(Exception failure){if(diagnosticStorageUnavailable(failure))throw new HomeDiagnosticUnavailable("STORAGE_UNAVAILABLE",failure);throw failure;}
    }
    private static int productDiagnosticDisplayState(GeneralAppSession.Run run,Geometry geometry)throws Exception{
        DisplayManager manager=(DisplayManager)run.service.getSystemService(Context.DISPLAY_SERVICE);
        Display actual=manager==null?null:manager.getDisplay(geometry.display);
        if(actual==null||!actual.isValid()||actual.getDisplayId()!=geometry.display
                ||!("hepta-bg-"+run.resource.generation).equals(actual.getName()))
            throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_DISPLAY_CHANGED");
        return actual.getState();
    }
    private static final class DiagnosticPng extends ByteArrayOutputStream {
        @Override public synchronized void write(int value){bound(1);super.write(value);}
        @Override public synchronized void write(byte[] value,int offset,int length){bound(length);super.write(value,offset,length);}
        private void bound(int extra){if(extra<0||count>4*1024*1024-extra)
            throw new IllegalStateException("PRODUCT_HOME_DIAGNOSTIC_PNG_BOUND");}
    }

    static GeneralAppVisualCapture capture(final GeneralAppObservation view,final long deadline)throws Exception{
        return capture(view,deadline,null,null,null);
    }
    static GeneralAppVisualCapture captureAxImage(final GeneralAppObservation view,final long deadline,
            final GeneralAppObservation.GuiOwlAxImageRead axImage)throws Exception{
        if(axImage==null)throw new IllegalStateException("GENERAL_GUI_AX_IMAGE_READ_REQUIRED");
        axImage.requireCapture(view,deadline);return capture(view,deadline,axImage,null,null);
    }
    static GeneralAppVisualCapture captureCalendar(final GeneralAppObservation view,final long deadline,
            final GeneralAppCalendarReadGrant grant)throws Exception {
        if(grant==null)throw new IllegalStateException("GENERAL_CALENDAR_LIVE_READER_REQUIRED");
        grant.requireOwnerThread();grant.requireCalendar(view);return capture(view,deadline,null,grant,null);
    }
    static GeneralAppVisualCapture captureAxNode(final GeneralAppObservation view,final long deadline,
            final GeneralAppObservation.AxNodeClick bound)throws Exception{
        if(bound==null)throw new IllegalStateException("GENERAL_AX_POINT_LIVE_GRANT_REQUIRED");
        bound.beginImage(view,deadline);return capture(view,deadline,null,null,bound);
    }
    private static GeneralAppVisualCapture capture(final GeneralAppObservation view,final long deadline,
            final GeneralAppObservation.GuiOwlAxImageRead axImage,final GeneralAppCalendarReadGrant calendarRead,
            final GeneralAppObservation.AxNodeClick axNode)throws Exception{
        final GeneralAppSession.Run run=view.run;
        if(axNode!=null){
            if(calendarRead!=null||axImage!=null)throw new IllegalStateException("GENERAL_AX_POINT_EXCLUSIVE_LOCAL_CAPTURE");
            axNode.requireCurrent(view,deadline,true);
        }else if(calendarRead==null){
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
            AccessibilityScreenshotCapture.request(run.service,geometry.display,pending.deadline,
                    pending::waiting,()->{
                        // Repeat the original live checks after any service-wide cooldown.
                        run.requireCurrent();run.resource.requireReadActive();
                        if(axNode!=null)axNode.requireWindow(view);else if(calendarRead==null)view.requireVisualWindow();else view.requireCalendarWindow(calendarRead);
                        geometry.requireSame(Geometry.read(run));return true;
                    },pending::begin,new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){
                            pending.success(result,SystemClock.elapsedRealtime());
                        }
                        public void onFailure(int code){
                            pending.failure(new IllegalStateException("GENERAL_APP_SCREENSHOT_FAILED_"+code));
                        }
                    },pending::submissionFailure);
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
            if(axNode!=null)axNode.requireCurrent(view,deadline,true);
            else if(calendarRead!=null)view.requireCalendarCurrent(calendarRead,deadline,true);
            else if(axImage==null)view.requireVisualCurrent(deadline,true);
            else axImage.afterCapture(view,deadline,pending.requested,pending.callback,persisted);
            geometry.requireSame(Geometry.read(run));actual.unchangedPath();
            String pixelSha=pixels(actual.bytes,geometry,run);
            GeneralAppVisualCapture captured=new GeneralAppVisualCapture(view,geometry,path,sha,pixelSha,
                    pending.requested,pending.callback,persisted,sourceTimestamp,pending,axImage,calendarRead,axNode);
            captured.requireCurrent();return captured;
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();}
    }

    void requireCurrent()throws Exception{
        if(axNode!=null)axNode.requireCurrent(view,axNode.deadline,false);
        else if(calendarRead==null)view.requireVisualCurrent(view.run.workDeadline(),false);
        else view.requireCalendarCurrent(calendarRead,calendarRead.deadline,false);
        geometry.requireSame(Geometry.read(view.run));
    }

    /** The stored file is only source identity. This read does not renew its
     * capture clock or make the old image a current input target. */
    boolean matchesAxNode(GeneralAppObservation.AxNodeClick bound){return bound!=null&&axNode==bound&&calendarRead==null;}
    void requireStoredImage()throws Exception {
        view.run.requireCurrent();MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        if(!frame.imageSha256.equals(GeneralAppContract.sha(actual.bytes)))throw new IllegalStateException("GENERAL_VISUAL_SOURCE_PNG_CHANGED");
        actual.unchangedPath();
    }
    private static String pixels(byte[] png,Geometry geometry,GeneralAppSession.Run run)throws Exception {
        return pixelRead(png,geometry,run,null).full;
    }
    static final class PixelRead {
        final String full,panel;final boolean rounded;
        PixelRead(String full,String panel){this(full,panel,false);}
        PixelRead(String full,String panel,boolean rounded){this.full=full;this.panel=panel;this.rounded=rounded;}
    }
    String panelPixels(GeneralAppCalendarPanel panel)throws Exception{
        if(calendarRead==null||panel==null||panel.width!=geometry.width||panel.height!=geometry.height)
            throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE");
        requireStoredImage();
        MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        if(!frame.imageSha256.equals(GeneralAppContract.sha(held.bytes)))
            throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE_BYTES");
        PixelRead value=pixelRead(held.bytes,geometry,view.run,panel);held.unchangedPath();
        if(!pixelsSha256.equals(value.full))throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE_PIXELS");
        return value.panel;
    }
    PixelRead selectPanelPixels(GeneralAppCalendarPanel panel,boolean allowRounded)throws Exception {
        if(calendarRead==null||panel==null||panel.width!=geometry.width||panel.height!=geometry.height)
            throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE");
        requireStoredImage();
        MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
        if(!frame.imageSha256.equals(GeneralAppContract.sha(held.bytes)))
            throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE_BYTES");
        PixelRead value=pixelRead(held.bytes,geometry,view.run,panel,allowRounded,false);held.unchangedPath();
        if(!pixelsSha256.equals(value.full))throw new IllegalStateException("GENERAL_CALENDAR_PANEL_SOURCE_PIXELS");
        return value;
    }
    private static PixelRead pixelRead(byte[] png,Geometry geometry,GeneralAppSession.Run run,GeneralAppCalendarPanel panel)throws Exception {
        return pixelRead(png,geometry,run,panel,false,false);
    }
    private static PixelRead pixelRead(byte[] png,Geometry geometry,GeneralAppSession.Run run,GeneralAppCalendarPanel panel,
            boolean allowRounded,boolean requireRounded)throws Exception {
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
            String full=GeneralAppVisualPixels.sha(geometry.width,geometry.height,argb,run::requireCurrent);
            if(panel!=null&&(panel.width!=geometry.width||panel.height!=geometry.height))
                throw new IllegalStateException("GENERAL_CALENDAR_PANEL_GEOMETRY");
            boolean rounded=panel!=null&&(allowRounded||requireRounded)&&GeneralAppCalendarRoundedScope.supported(
                    geometry.width,geometry.height,panel.top,argb,run::requireCurrent);
            if(requireRounded&&!rounded)throw new GeneralAppObservation.StaleFrame("GENERAL_CALENDAR_ROUNDED_CONTOUR_CHANGED");
            String panelSha=panel==null?null:rounded?GeneralAppCalendarRoundedScope.sha(
                    geometry.width,geometry.height,panel.top,argb,run::requireCurrent):GeneralAppVisualPixels.panelSha(
                    geometry.width,geometry.height,panel.top,argb,run::requireCurrent);
            return new PixelRead(full,panelSha,rounded);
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
        prepared.requirePixelScope(fresh);
        geometry.requireSame(Geometry.read(run));
        final String captureId=java.util.UUID.randomUUID().toString().replace("-","");
        final Pending pending=new Pending(prepared.inputDeadline);run.registerVisualCapture(pending);
        Bitmap bitmap=null;
        try {
            AccessibilityScreenshotCapture.request(run.service,geometry.display,pending.deadline,
                    pending::waiting,()->{
                        prepared.requireCaptureReady();
                        if(axNode!=null)axNode.requireWindow(fresh);else if(calendarRead==null)fresh.requireVisualWindow();else fresh.requireCalendarWindow(calendarRead);
                        geometry.requireSame(Geometry.read(run));return true;
                    },pending::begin,new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(new IllegalStateException("GENERAL_VISUAL_FRESH_SCREENSHOT_FAILED_"+code));}
                    },pending::submissionFailure);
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
            byte[] png=bytes.toByteArray();String sha=GeneralAppContract.sha(png);
            PixelRead decoded=pixelRead(png,geometry,run,prepared.calendarChild==null?null:prepared.calendarChild.panel,
                    false,prepared.calendarChild!=null&&prepared.calendarChild.roundedPanel);
            String pixelSha=decoded.full,panelSha=decoded.panel;
            if(!prepared.matchesPixels(pixelSha,panelSha)){
                if(calendarRead==null)throw new GeneralAppObservation.StaleFrame("GENERAL_VISUAL_FULL_IMAGE_PIXELS_CHANGED");
                // Preserve the rejected complete image. It is never an input target.
                File rejected=new File(run.resource.directory,"visual-rejected-"+captureId+".png");
                MobiMindPrivateFiles.writeNew(rejected,png);
                MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(rejected,VlmPins.IMAGE_BYTES_LIMIT,true);
                if(!sha.equals(GeneralAppContract.sha(held.bytes))||held.bytes.length!=png.length)
                    throw new IllegalStateException("GENERAL_VISUAL_REJECTED_PERSISTENCE_CHANGED");
                held.unchangedPath();
                throw new UnsentPixelsChanged(this,fresh,prepared,pending,captureId,rejected,sha,pixelSha,panelSha,
                        SystemClock.elapsedRealtime());
            }
            prepared.requireReady();File path=new File(run.resource.directory,"visual-fresh-"+captureId+".png");
            MobiMindPrivateFiles.writeNew(path,png);MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!sha.equals(GeneralAppContract.sha(actual.bytes))||actual.bytes.length!=png.length)
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_PERSISTENCE_CHANGED");
            actual.unchangedPath();requirePreparedGraph(fresh,prepared);geometry.requireSame(Geometry.read(run));
            requireStoredImage();prepared.requireReady();prepared.requirePixelScope(fresh);
            Fresh value=new Fresh(this,fresh,prepared,captureId,path,sha,pixelSha,panelSha,pending.requested,
                    pending.callback,SystemClock.elapsedRealtime(),platformTimestamp);value.requireFor(this,prepared);return value;
        } finally {pending.retire();if(bitmap!=null)bitmap.recycle();}
    }
    /** Only the actual full-pixel comparison above constructs this witness.
     * No claim or Fresh input object has been constructed at this call site. */
    static final class UnsentPixelsChanged extends java.io.IOException {
        final GeneralAppVisualCapture source;final GeneralAppObservation fresh;
        final GeneralAppResource.PreparedVisual prepared;final String captureId,imageSha,pixelsSha,panelSha;
        final File image;final long failedAt,requested,callback;
        private final Pending pending;
        private UnsentPixelsChanged(GeneralAppVisualCapture source,GeneralAppObservation fresh,
                GeneralAppResource.PreparedVisual prepared,Pending pending,String id,File path,
                String imageSha,String pixelsSha,String panelSha,long failedAt)throws Exception {
            super(prepared.calendarChild==null?"GENERAL_VISUAL_FULL_IMAGE_PIXELS_CHANGED":"GENERAL_CALENDAR_PANEL_PIXELS_CHANGED");
            this.source=source;this.fresh=fresh;this.prepared=prepared;this.pending=pending;
            captureId=id;image=path;this.imageSha=imageSha;this.pixelsSha=pixelsSha;this.panelSha=panelSha;this.failedAt=failedAt;
            requested=pending.requested;callback=pending.callback;requireFor(source,prepared);
        }
        void requireFor(GeneralAppVisualCapture expected,GeneralAppResource.PreparedVisual ticket)throws Exception {
            if(source!=expected||prepared!=ticket||ticket.source!=source||source.calendarRead==null
                    ||fresh==source.view||fresh.run!=source.view.run||!pending.drained()
                    ||requested<ticket.preparedAt||callback<requested||callback>=ticket.inputDeadline
                    ||failedAt<callback||prepared.matchesPixels(pixelsSha,panelSha))
                throw new IllegalStateException("GENERAL_CALENDAR_UNSENT_PIXELS_WITNESS");
            MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(image,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!imageSha.equals(GeneralAppContract.sha(held.bytes)))
                throw new IllegalStateException("GENERAL_VISUAL_REJECTED_IMAGE_CHANGED");
            held.unchangedPath();
        }
        JSONObject evidence()throws Exception {
            requireFor(source,prepared);
            JSONObject out=new JSONObject().put("source_image_sha256",source.frame.imageSha256)
                    .put("source_pixels_sha256",source.pixelsSha256).put("rejected_capture_id",captureId)
                    .put("rejected_image_path",image.getPath()).put("rejected_image_sha256",imageSha)
                    .put("rejected_pixels_sha256",pixelsSha).put("capture_requested_elapsed_ms",requested)
                    .put("callback_elapsed_ms",callback).put("failed_elapsed_ms",failedAt)
                    .put("preparation_id",prepared.id).put("prepared_elapsed_ms",prepared.preparedAt)
                    .put("old_ticket_deadline_elapsed_ms",prepared.inputDeadline)
                    .put("old_rpc_deadline_elapsed_ms",prepared.requestDeadline)
                    .put("capture_drained",pending.drained()).put("full_image_pixels_equal",source.pixelsSha256.equals(pixelsSha));
            if(prepared.calendarChild!=null)out.put("pixel_freshness_scope",prepared.calendarChild.pixelScope())
                    .put("calendar_panel",prepared.calendarChild.panel.evidence())
                    .put("source_calendar_panel_pixels_sha256",prepared.calendarChild.panelPixelsSha256)
                    .put("rejected_calendar_panel_pixels_sha256",panelSha);
            if(prepared.calendarChild!=null&&prepared.calendarChild.roundedPanel)
                out.put("calendar_rounded_scope",prepared.calendarChild.roundedEvidence()).put("rounded_contour_verified",true);
            return out;
        }
    }
    private void requirePreparedGraph(GeneralAppObservation view,GeneralAppResource.PreparedVisual prepared)throws Exception {
        prepared.requireReady();
        if(axNode!=null)axNode.requireWindow(view);else if(calendarRead==null)view.requireVisualWindow();else view.requireCalendarWindow(calendarRead);
        try(GeneralAppObservation.Graph graph=GeneralAppObservation.Graph.readPreparedVisual(view.run,prepared.inputDeadline,prepared)) {
            if(!view.graph.sha256.equals(graph.sha256)||!view.graph.window.same(graph.window))
                throw new GeneralAppObservation.StaleFrame("GENERAL_VISUAL_FRESH_GRAPH_CHANGED");
        }
        prepared.requireReady();
    }
    static final class Fresh {
        final String id,sha256,pixelsSha256,panelPixelsSha256;final File path;final long requested,callback,finished,platformTimestamp;
        private final GeneralAppVisualCapture source;private final GeneralAppObservation view;
        private final GeneralAppResource.PreparedVisual prepared;
        private Fresh(GeneralAppVisualCapture source,GeneralAppObservation view,GeneralAppResource.PreparedVisual prepared,
                String id,File path,String sha,String pixels,String panelPixels,long requested,long callback,long finished,long platformTimestamp) {
            this.source=source;this.view=view;this.prepared=prepared;this.id=id;this.path=path;sha256=sha;pixelsSha256=pixels;panelPixelsSha256=panelPixels;
            this.requested=requested;this.callback=callback;this.finished=finished;this.platformTimestamp=platformTimestamp;
        }
        void requireFor(GeneralAppVisualCapture expected,GeneralAppResource.PreparedVisual ticket)throws Exception {
            ticket.requireReady();long now=SystemClock.elapsedRealtime();
            if(source!=expected||prepared!=ticket||ticket.source!=expected||view.run!=expected.view.run
                    ||id.equals(expected.frame.observationId)||path.equals(expected.frame.image)
                    ||requested<ticket.preparedAt||callback<requested||finished<callback||now<finished||now>=ticket.inputDeadline
                    ||!ticket.matchesPixels(pixelsSha256,panelPixelsSha256))
                throw new IllegalStateException("GENERAL_VISUAL_FRESH_PRIVATE_BINDING_CHANGED");
            MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(path,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!sha256.equals(GeneralAppContract.sha(held.bytes)))throw new IllegalStateException("GENERAL_VISUAL_FRESH_PNG_CHANGED");
            held.unchangedPath();ticket.requireReady();ticket.requirePixelScope(view);
        }
        JSONObject evidence()throws Exception {
            JSONObject out=new JSONObject().put("schema",prepared.calendarChild==null?
                    "hepta.general-app-fresh-visual-input.v1":prepared.calendarChild.roundedPanel?
                    "hepta.general-app-fresh-calendar-rounded-panel-input.v2":"hepta.general-app-fresh-calendar-panel-input.v1")
                    .put("source_observation_id",source.frame.observationId).put("source_image_sha256",source.frame.imageSha256)
                    .put("source_pixels_sha256",source.pixelsSha256).put("fresh_observation_id",id).put("fresh_image_path",path.getPath())
                    .put("fresh_image_sha256",sha256).put("fresh_pixels_sha256",pixelsSha256).put("preparation_id",prepared.id)
                    .put("capture_requested_elapsed_ms",requested).put("callback_elapsed_ms",callback).put("finished_elapsed_ms",finished)
                    .put("system_screenshot_timestamp",platformTimestamp).put("system_timestamp_used_as_elapsed_freshness",false)
                    .put("display_id",source.frame.displayId).put("window_id",source.frame.windowId)
                    .put("width",source.frame.width).put("height",source.frame.height).put("rotation",source.frame.rotation)
                    .put("different_real_capture",true).put("full_image_pixels_equal",source.pixelsSha256.equals(pixelsSha256))
                    .put("atomic_compare_and_dispatch",false);
            if(prepared.calendarChild!=null)out.put("pixel_freshness_scope",prepared.calendarChild.pixelScope())
                    .put("calendar_panel",prepared.calendarChild.panel.evidence())
                    .put("source_calendar_panel_pixels_sha256",prepared.calendarChild.panelPixelsSha256)
                    .put("fresh_calendar_panel_pixels_sha256",panelPixelsSha256)
                    .put("calendar_panel_pixels_equal",prepared.matchesPixels(pixelsSha256,panelPixelsSha256));
            if(prepared.calendarChild!=null&&prepared.calendarChild.roundedPanel)
                out.put("calendar_rounded_scope",prepared.calendarChild.roundedEvidence()).put("rounded_contour_verified",true);
            return out;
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
        synchronized boolean waiting(){return !retired&&!issued&&!completed;}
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

    /** Separate local SKU reader. It creates no CurrentFrame and cannot enter
     * model input or coordinate dispatch. The caller retains its live General
     * Run and the same original read/action deadline across every callback. */
    static final class ShoppingImage {
        final int width,height;final long requested,callback,persisted;final JSONObject evidence;
        private final int[] argb;private final File file;private final String sha;
        private final GeneralAppShoppingSkuRead reader;
        private ShoppingImage(GeneralAppShoppingSkuRead reader,Geometry g,File path,String sha,String pixelsSha,
                int[] argb,Pending pending,long persisted,long platformTimestamp)throws Exception{
            this.reader=reader;width=g.width;height=g.height;file=path;this.sha=sha;this.argb=argb.clone();
            requested=pending.requested;callback=pending.callback;this.persisted=persisted;
            GeneralAppObservation view=reader.view;
            evidence=new JSONObject().put("schema","hepta.general-shopping-owned-png.v1")
                    .put("task_id",reader.task).put("generation",reader.generation).put("owner_sha256",reader.owner)
                    .put("target_sha256",reader.target).put("authorization_sha256",reader.authorization)
                    .put("observation_id",view.id).put("display_id",g.display).put("window_id",view.graph.window.id)
                    .put("task_id_android",view.graph.window.task).put("width",width).put("height",height).put("rotation",g.rotation)
                    .put("graph_sha256",view.graph.sha256).put("window_set_sha256",view.graph.window.set.sha256)
                    .put("purpose",reader.purpose).put("image_path",path.getPath()).put("image_bytes",path.length())
                    .put("image_sha256",sha).put("pixels_sha256",pixelsSha)
                    .put("capture_requested_elapsed_ms",requested).put("callback_elapsed_ms",callback).put("persisted_elapsed_ms",persisted)
                    .put("system_screenshot_timestamp",platformTimestamp).put("system_timestamp_used_as_elapsed_freshness",false)
                    .put("original_read_deadline_elapsed_ms",reader.captureDeadline)
                    .put("capture_api","AccessibilityService.takeScreenshot(owned_display_id)").put("capture_callback_drained",pending.drained())
                    .put("full_display_image",true).put("cropped",false).put("resized",false)
                    .put("complete_graph_rechecked_after_png",true).put("window_owner_rechecked_after_png",true)
                    .put("image_sent_to_model",false).put("current_frame_created",false).put("native_frame_or_receipt_claimed",false)
                    .put("grants_input_authority",false).put("physical_input",false);
        }
        int[] copyArgb()throws Exception{requireStored();return argb.clone();}
        void requireStored()throws Exception{
            reader.requireCurrent();MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(file,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(!sha.equals(GeneralAppContract.sha(actual.bytes)))throw new IllegalStateException("GENERAL_SHOPPING_PNG_CHANGED");
            actual.unchangedPath();
        }
    }
    static ShoppingImage captureShoppingSku(final GeneralAppObservation view,final long deadline,
            final GeneralAppShoppingSkuRead reader)throws Exception{
        reader.requireOwnerThread();reader.requireRead(view,deadline);view.requireShoppingSkuCurrent(reader,deadline,true);
        final GeneralAppSession.Run run=view.run;final Geometry geometry=Geometry.read(run);
        final Pending pending=new Pending(Math.min(deadline,SystemClock.elapsedRealtime()+5000));
        run.registerVisualCapture(pending);Bitmap bitmap=null,decoded=null;
        try{
            AccessibilityScreenshotCapture.request(run.service,geometry.display,pending.deadline,
                    pending::waiting,()->{
                        run.requireCurrent();run.resource.requireReadActive();view.requireShoppingSkuWindow(reader);
                        geometry.requireSame(Geometry.read(run));return true;
                    },pending::begin,new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(new IllegalStateException("GENERAL_SHOPPING_SCREENSHOT_FAILED_"+code));}
                    },pending::submissionFailure);
            while(!pending.done.await(20,TimeUnit.MILLISECONDS)){
                reader.requireCurrent();if(SystemClock.elapsedRealtime()>=pending.deadline)
                    throw new IllegalStateException("GENERAL_SHOPPING_SCREENSHOT_CALLBACK_DEADLINE");
            }
            reader.requireCurrent();AccessibilityService.ScreenshotResult result=pending.take(SystemClock.elapsedRealtime());
            HardwareBuffer buffer=result.getHardwareBuffer();long timestamp;
            try{timestamp=result.getTimestamp();bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
            finally{boolean released=false;try{if(!buffer.isClosed())buffer.close();released=buffer.isClosed();}
                finally{pending.transferComplete(released);}}
            if(!pending.drained()||bitmap.getWidth()!=geometry.width||bitmap.getHeight()!=geometry.height)
                throw new IllegalStateException("GENERAL_SHOPPING_SCREENSHOT_GEOMETRY_OR_DRAIN");
            reader.requireCurrent();geometry.requireSame(Geometry.read(run));
            BoundedPng bytes=new BoundedPng();if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes))
                throw new IllegalStateException("GENERAL_SHOPPING_SCREENSHOT_ENCODING");
            byte[] png=bytes.toByteArray();String sha=GeneralAppContract.sha(png);
            File file=new File(run.resource.directory,"shopping-"+reader.purpose+"-"+view.id+".png");
            MobiMindPrivateFiles.writeNew(file,png);
            MobiMindPrivateFiles.Read actual=MobiMindPrivateFiles.read(file,VlmPins.IMAGE_BYTES_LIMIT,true);
            if(actual.bytes.length!=png.length||!sha.equals(GeneralAppContract.sha(actual.bytes)))
                throw new IllegalStateException("GENERAL_SHOPPING_PNG_PERSISTENCE");
            actual.unchangedPath();long persisted=SystemClock.elapsedRealtime();
            int[] size=UiVenusInputContract.png(actual.bytes);
            if(size[0]!=geometry.width||size[1]!=geometry.height||(long)size[0]*size[1]>16777216L)
                throw new IllegalStateException("GENERAL_SHOPPING_PNG_GEOMETRY");
            android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
            options.inScaled=false;options.inPremultiplied=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            decoded=android.graphics.BitmapFactory.decodeByteArray(actual.bytes,0,actual.bytes.length,options);
            if(decoded==null||decoded.getWidth()!=geometry.width||decoded.getHeight()!=geometry.height)
                throw new IllegalStateException("GENERAL_SHOPPING_PNG_DECODE");
            int[] argb=new int[Math.multiplyExact(geometry.width,geometry.height)];
            decoded.getPixels(argb,0,geometry.width,0,0,geometry.width,geometry.height);
            String pixels=GeneralAppVisualPixels.sha(geometry.width,geometry.height,argb,run::requireCurrent);
            view.requireShoppingSkuCurrent(reader,deadline,true);geometry.requireSame(Geometry.read(run));actual.unchangedPath();
            reader.requireOwnerThread();return new ShoppingImage(reader,geometry,file,sha,pixels,argb,pending,persisted,timestamp);
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();if(decoded!=null)decoded.recycle();}
    }

}
