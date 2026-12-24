package org.trillionnium.hepta.local;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitReadOnlyContract;
import org.trillionnium.hepta.background.WindowOwnership;

/** Independent read-only export, never a NativeApp observation, action target,
 * model permit or freshness token. Missing AX nodes are explicitly partial.
 * Every image is joined to the selected virtual display and actual root-owned
 * task/window before and after the read. No physical-screen API is called.
 */
final class ExplicitReadOnlyObservation {
    private static final int MAX_NODES=256,MAX_PNG=8388608;
    private static void need(boolean b,String message)throws Exception{ExplicitReadOnlyContract.need(b,message);}
    private static String text(CharSequence s,int max){if(s==null)return "";String value=s.toString();return value.length()<=max?value:value.substring(0,max);}
    /** The production scheduling boundary. HOST tests declare a carrier instead
     * of pretending that Android's main Looper/Service is running on the HOST. */
    interface IdleCarrier {
        void requireLive()throws Exception;
        void executeOnMain(Runnable read);
        boolean mainThreadIdle();
        long now();
    }
    static void requireIdle(IdleCarrier carrier,long deadline)throws Exception{
        carrier.requireLive();need(carrier.now()<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
        CountDownLatch done=new CountDownLatch(1);AtomicBoolean accepting=new AtomicBoolean(true),idle=new AtomicBoolean();
        AtomicReference<Exception> error=new AtomicReference<Exception>();
        try{
            carrier.executeOnMain(()->{
                try{
                    if(!accepting.get())return;
                    carrier.requireLive();need(carrier.now()<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
                    need(carrier.mainThreadIdle(),"EXPLICIT_OBSERVATION_SERVICE_BUSY");
                    carrier.requireLive();need(carrier.now()<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
                    if(accepting.get())idle.set(true);
                }catch(Exception failure){error.set(failure);}finally{done.countDown();}
            });
            long remaining=deadline-carrier.now();
            need(remaining>0&&done.await(Math.min(2000,remaining),TimeUnit.MILLISECONDS),"EXPLICIT_OBSERVATION_MAIN_READ_TIMEOUT");
            if(error.get()!=null)throw error.get();
            carrier.requireLive();need(idle.get()&&carrier.now()<deadline,"EXPLICIT_OBSERVATION_SERVICE_BUSY");
        }finally{accepting.set(false);}
    }
    private static final class Window implements AutoCloseable {
        final AccessibilityWindowInfo window;final AccessibilityNodeInfo root;final int id,task,display;
        Window(AccessibilityWindowInfo w,AccessibilityNodeInfo root){window=w;this.root=root;id=w.getId();display=w.getDisplayId();task=HeptaAccessibilityService.actualProfileAccessibilityTaskId(w);}
        public void close(){root.recycle();window.recycle();}
    }
    private static final long INITIAL_WAIT_MS=4000L,INITIAL_POLL_MS=100L;
    private static String census(boolean initial,int display,int count){
        return " phase="+(initial?"initial":"after_capture")+" display_id="+display
                +" window_count="+(count==-2?"unknown":count==-1?"missing_display":Integer.toString(count));
    }
    /** Only an absent display entry or an explicitly empty initial census may
     * wait. This private signal carries no window, token or action authority. */
    private static final class InitialWindowsNotReady extends Exception {
        final String diagnostic;
        InitialWindowsNotReady(int display,int count){
            super("EXPLICIT_OBSERVATION_REQUIRES_ONE_APP_WINDOW"+census(true,display,count));
            diagnostic=census(true,display,count);
        }
    }
    private static Window initialSelected(HeptaAccessibilityService service,ExplicitReadOnlySession session,long captureDeadline)throws Exception{
        long started=SystemClock.elapsedRealtime();
        String diagnostic=census(true,session.displayId(),-2);
        need(started>=0&&started<captureDeadline&&started<=Long.MAX_VALUE-INITIAL_WAIT_MS,
                "EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE"+diagnostic);
        final long deadline=Math.min(captureDeadline,started+INITIAL_WAIT_MS);
        long previous=started;
        while(true){
            session.requireReadActive();
            need(service!=null&&service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED"+diagnostic);
            long before=SystemClock.elapsedRealtime();
            need(before>=previous,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_CLOCK_CHANGED"+diagnostic);
            need(before<deadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE"+diagnostic);
            Window ready=null;
            try{
                try{ready=selected(service,session,true);diagnostic=census(true,session.displayId(),1);}
                catch(InitialWindowsNotReady pending){diagnostic=pending.diagnostic;}
                session.requireReadActive();
                need(service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED"+diagnostic);
                long after=SystemClock.elapsedRealtime();
                need(after>=before,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_CLOCK_CHANGED"+diagnostic);
                need(after<deadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE"+diagnostic);
                if(ready!=null){Window result=ready;ready=null;return result;}
                previous=after;
                SystemClock.sleep(Math.min(INITIAL_POLL_MS,deadline-after));
            }finally{if(ready!=null)ready.close();}
        }
    }
    private static Window selected(HeptaAccessibilityService service,ExplicitReadOnlySession session,boolean initial)throws Exception{
        session.requireReadActive();int display=session.displayId();need(display>1,"EXPLICIT_OBSERVATION_PHYSICAL_DISPLAY_REFUSED");
        SparseArray<List<AccessibilityWindowInfo>> all=null;Window selected=null;int count=-2;
        try{
            all=service.getWindowsOnAllDisplays();need(all!=null,"EXPLICIT_OBSERVATION_WINDOW_CENSUS_UNKNOWN");
            List<AccessibilityWindowInfo> rows=all.get(display);count=rows==null?-1:rows.size();
            if(initial&&(rows==null||rows.isEmpty()))throw new InitialWindowsNotReady(display,count);
            need(rows!=null&&rows.size()==1,"EXPLICIT_OBSERVATION_REQUIRES_ONE_APP_WINDOW");
            AccessibilityWindowInfo w=rows.get(0);
            need(w!=null&&w.getDisplayId()==display&&w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION,
                    "EXPLICIT_OBSERVATION_WINDOW_OWNER_UNKNOWN");
            AccessibilityNodeInfo root=w.getRoot();need(root!=null,"EXPLICIT_OBSERVATION_ROOT_MISSING");
            AccessibilityWindowInfo copy=null;
            try{
                need(root.refresh()&&session.observedTarget().packageName.contentEquals(root.getPackageName()==null?"":root.getPackageName())
                        &&root.getWindowId()==w.getId(),"EXPLICIT_OBSERVATION_ROOT_OWNER_CHANGED");
                copy=AccessibilityWindowInfo.obtain(w);selected=new Window(copy,root);
                // Ownership transfers as soon as construction succeeds. Later
                // validation failures are closed only through the Window owner.
                copy=null;root=null;need(selected.task>0,"EXPLICIT_OBSERVATION_TASK_UNKNOWN");return selected;
            }finally{if(root!=null)root.recycle();if(copy!=null)copy.recycle();}
        }catch(InitialWindowsNotReady pending){throw pending;}
        catch(Exception failure){
            if(selected!=null)selected.close();
            throw new java.io.IOException(HeptaAccessibilityService.message(failure)+census(initial,display,count),failure);
        }
        finally{
            for(int n=0;all!=null&&n<all.size();n++){List<AccessibilityWindowInfo> values=all.valueAt(n);
                if(values!=null)for(AccessibilityWindowInfo w:values)if(w!=null)w.recycle();}
        }
    }

    private static final int MAX_PASSIVE_READS=3;
    /** A mismatch signal has no task, input or retry authority. */
    private static final class WindowMismatch extends Exception {
        final int beforeId,currentId,task,display;final boolean sameTaskAndDisplay;
        WindowMismatch(Window before,Window current){
            super("EXPLICIT_OBSERVATION_WINDOW_CHANGED");beforeId=before.id;currentId=current.id;
            task=before.task;display=before.display;
            sameTaskAndDisplay=before.task==current.task&&before.display==current.display;
        }
    }
    private static final class SameOwnedWindowReplacement extends Exception {
        private SameOwnedWindowReplacement(){super("EXPLICIT_OBSERVATION_WINDOW_CHANGED");}
    }
    private static void unchangedWindow(Window before,Window current)throws Exception{
        if(before.id!=current.id||before.task!=current.task||before.display!=current.display)
            throw new WindowMismatch(before,current);
    }
    /** These objects only allow discarding a read. Production obtains both through
     * the original live broker RPC; no serialized record is an action permit. */
    static Exception checkedReplacement(WindowOwnership first,WindowOwnership next,int oldWindow,int newWindow,
            int task,int display,long sampleStarted,long now,long deadline)throws Exception{
        need(first!=null&&next!=null&&oldWindow>=0&&newWindow>=0&&oldWindow!=newWindow
                &&display>1&&task>0&&first.windowId==oldWindow&&next.windowId==newWindow
                &&first.displayId==display&&next.displayId==display&&first.taskId==task&&next.taskId==task
                &&first.parentTaskId>0&&first.parentTaskId==next.parentTaskId
                &&first.memberRole==null&&next.memberRole==null&&first.sameDomain(next)
                &&first.generation.equals(next.generation)&&first.targetSha256.equals(next.targetSha256)
                &&first.taskTokenId.equals(next.taskTokenId)&&first.userId==next.userId
                &&first.userSerial==next.userSerial&&first.fullUid==next.fullUid,
                "EXPLICIT_OBSERVATION_TASK_GENERATION_CHANGED");
        need(sampleStarted>=0&&now>=sampleStarted&&now-sampleStarted<=1500&&now<deadline
                &&next.observedElapsedMs>=sampleStarted&&next.observedElapsedMs<=now
                &&now<next.expiresElapsedMs&&now<first.expiresElapsedMs,
                "EXPLICIT_OBSERVATION_REPLACEMENT_PROOF_EXPIRED");
        return new SameOwnedWindowReplacement();
    }
    private static Exception confirmReplacement(HeptaAccessibilityService service,ExplicitReadOnlySession session,
            WindowOwnership first,WindowMismatch mismatch,long deadline)throws Exception{
        need(session.contactsPlan()==null&&mismatch.sameTaskAndDisplay&&mismatch.beforeId!=mismatch.currentId,
                "EXPLICIT_OBSERVATION_WINDOW_CHANGED");
        session.requireReadActive();need(service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
        long began=SystemClock.elapsedRealtime();need(began<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
        try(Window current=selected(service,session,false)){
            need(current.id==mismatch.currentId&&current.task==mismatch.task&&current.display==mismatch.display,
                    "EXPLICIT_OBSERVATION_WINDOW_CHANGED");
            WindowOwnership next=session.window(current.id,current.task,Math.min(deadline,began+1500));
            try(Window checked=selected(service,session,false)){
                unchangedWindow(current,checked);session.requireReadActive();
                need(service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
                return checkedReplacement(first,next,mismatch.beforeId,current.id,current.task,current.display,
                        began,SystemClock.elapsedRealtime(),deadline);
            }
        }
    }

    /** HOST carriers exercise this production loop without pretending to run
     * Android windows, screenshot callbacks or a broker on the HOST. */
    interface PassiveReadCarrier {
        void requireLive()throws Exception;
        long now();
        JSONObject read(boolean initial,long started,long deadline)throws Exception;
        void pause(long milliseconds)throws Exception;
    }
    static JSONObject passiveReads(PassiveReadCarrier carrier,long started,long deadline)throws Exception{
        need(carrier!=null&&started>=0&&started<=Long.MAX_VALUE-15000&&deadline>started&&deadline<=started+15000,
                "EXPLICIT_OBSERVATION_DEADLINE");
        long previous=started;
        for(int attempt=0;attempt<MAX_PASSIVE_READS;attempt++){
            carrier.requireLive();long before=carrier.now();
            need(before>=previous&&before<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
            try{return carrier.read(attempt==0,started,deadline);}
            catch(SameOwnedWindowReplacement changed){
                carrier.requireLive();long after=carrier.now();
                need(after>=before,"EXPLICIT_OBSERVATION_CLOCK_CHANGED");
                if(attempt+1==MAX_PASSIVE_READS||after>=deadline)throw changed;
                previous=after;carrier.pause(Math.min(INITIAL_POLL_MS,deadline-after));
            }
        }
        throw new IllegalStateException("EXPLICIT_OBSERVATION_WINDOW_CHANGED");
    }

    static JSONObject capture(HeptaAccessibilityService service,ExplicitReadOnlySession session,File directory)throws Exception{
        long started=SystemClock.elapsedRealtime(),deadline=Math.min(session.expiresElapsed(),started+15000);
        requireIdle(new IdleCarrier(){
            public void requireLive()throws Exception{
                session.requireReadActive();need(service!=null&&service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
            }
            public void executeOnMain(Runnable read){service.getMainExecutor().execute(read);}
            public boolean mainThreadIdle(){return service.modelSettingsIdle();}
            public long now(){return SystemClock.elapsedRealtime();}
        },deadline);
        return passiveReads(new PassiveReadCarrier(){
            public void requireLive()throws Exception{
                session.requireReadActive();need(service!=null&&service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
            }
            public long now(){return SystemClock.elapsedRealtime();}
            public JSONObject read(boolean initial,long originalStarted,long originalDeadline)throws Exception{
                return captureOnce(service,session,directory,originalStarted,originalDeadline,initial);
            }
            public void pause(long milliseconds){SystemClock.sleep(milliseconds);}
        },started,deadline);
    }
    private static JSONObject captureOnce(HeptaAccessibilityService service,ExplicitReadOnlySession session,
            File directory,long started,long deadline,boolean initial)throws Exception{
        WindowOwnership first=null;
        try(Window before=initial?initialSelected(service,session,deadline):selected(service,session,false)){
            first=session.window(before.id,before.task,Math.min(deadline,SystemClock.elapsedRealtime()+7000));
            CountDownLatch done=new CountDownLatch(1);AtomicReference<Bitmap> image=new AtomicReference<Bitmap>();AtomicReference<String> error=new AtomicReference<String>();
            AtomicReference<Exception> screenshotFailure=new AtomicReference<Exception>();
            final Object transfer=new Object();final boolean[] accepted={false};final long[] captured={-1};
            final long screenshotDeadline=Math.min(deadline,SystemClock.elapsedRealtime()+5000);
            AccessibilityScreenshotCapture.request(service,before.display,screenshotDeadline,
                    ()->{synchronized(transfer){return !accepted[0];}},()->{
                        session.requireReadActive();need(service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
                        need(service.modelSettingsIdle(),"EXPLICIT_OBSERVATION_SERVICE_BUSY");
                        try(Window current=selected(service,session,false)){
                            unchangedWindow(before,current);
                        }
                        return true;
                    },now->{synchronized(transfer){return !accepted[0];}},new AccessibilityService.TakeScreenshotCallback(){
                public void onFailure(int code){error.set("EXPLICIT_SCREENSHOT_FAILED_"+code);done.countDown();}
                public void onSuccess(AccessibilityService.ScreenshotResult value){
                    HardwareBuffer buffer=value.getHardwareBuffer();Bitmap hardware=null,copy=null;
                    try{
                        session.requireReadActive();hardware=Bitmap.wrapHardwareBuffer(buffer,value.getColorSpace());
                        if(hardware==null||hardware.getWidth()<1||hardware.getHeight()<1||(long)hardware.getWidth()*hardware.getHeight()>16000000L)
                            throw new IllegalStateException("EXPLICIT_SCREENSHOT_GEOMETRY");
                        copy=hardware.copy(Bitmap.Config.ARGB_8888,false);if(copy==null)throw new IllegalStateException("EXPLICIT_SCREENSHOT_COPY");
                        synchronized(transfer){if(!accepted[0]&&SystemClock.elapsedRealtime()<screenshotDeadline){image.set(copy);copy=null;captured[0]=SystemClock.elapsedRealtime();}}
                    }catch(Exception unavailable){error.set(HeptaAccessibilityService.message(unavailable));}
                    finally{if(copy!=null)copy.recycle();if(hardware!=null)hardware.recycle();buffer.close();done.countDown();}
                }
            },failure->{
                screenshotFailure.set(failure);
                synchronized(transfer){accepted[0]=true;Bitmap abandoned=image.getAndSet(null);if(abandoned!=null)abandoned.recycle();}
                error.set(HeptaAccessibilityService.message(failure));done.countDown();
            });
            boolean returned;
            try{returned=done.await(Math.max(1,screenshotDeadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS);}
            catch(InterruptedException interrupted){
                synchronized(transfer){accepted[0]=true;Bitmap abandoned=image.getAndSet(null);if(abandoned!=null)abandoned.recycle();}
                throw interrupted;
            }
            Bitmap bitmap;
            synchronized(transfer){accepted[0]=true;bitmap=image.getAndSet(null);}
            if(!returned||bitmap==null){
                if(bitmap!=null)bitmap.recycle();Exception rejected=screenshotFailure.get();
                if(returned&&rejected instanceof WindowMismatch)throw rejected;
                throw new IllegalStateException(error.get()==null?"EXPLICIT_SCREENSHOT_NOT_RETURNED":error.get());
            }
            try{
                session.requireReadActive();JSONArray nodes=new JSONArray();boolean complete=true;String partial=null;
                ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<AccessibilityNodeInfo>();queue.add(AccessibilityNodeInfo.obtain(before.root));
                try{
                    while(!queue.isEmpty()){
                        if(nodes.length()>=MAX_NODES||SystemClock.elapsedRealtime()>=deadline-2500){complete=false;partial="bounded_read_exhausted";break;}
                        AccessibilityNodeInfo node=queue.remove();
                        try{
                            if(!node.refresh()){complete=false;partial="node_refresh_unavailable";continue;}
                            need(node.getWindowId()==before.id&&session.observedTarget().packageName.contentEquals(node.getPackageName()==null?"":node.getPackageName()),"EXPLICIT_AX_OWNER_CHANGED");
                            Rect b=new Rect();node.getBoundsInScreen(b);
                            nodes.put(new JSONObject().put("text",text(node.getText(),300)).put("description",text(node.getContentDescription(),300))
                                    .put("class",text(node.getClassName(),160)).put("visible",node.isVisibleToUser())
                                    .put("bounds",new JSONArray(new int[]{b.left,b.top,b.right,b.bottom})));
                            int children=node.getChildCount();need(children>=0&&children<=MAX_NODES,"EXPLICIT_AX_CHILD_BOUND");
                            for(int n=0;n<children;n++){
                                if(queue.size()+nodes.length()>=MAX_NODES){complete=false;partial="bounded_read_exhausted";break;}
                                AccessibilityNodeInfo child=node.getChild(n);if(child==null){complete=false;partial="child_unavailable";}else queue.add(child);
                            }
                        }finally{node.recycle();}
                    }
                }finally{while(!queue.isEmpty())queue.remove().recycle();}
                try(Window after=selected(service,session,false)){
                    unchangedWindow(before,after);
                    WindowOwnership last=session.window(after.id,after.task,Math.min(session.expiresElapsed(),SystemClock.elapsedRealtime()+4000));
                    need(first.taskTokenId.equals(last.taskTokenId)&&first.parentTaskId==last.parentTaskId&&first.sameDomain(last)&&captured[0]>=started,
                            "EXPLICIT_OBSERVATION_TASK_GENERATION_CHANGED");
                    ByteArrayOutputStream out=new ByteArrayOutputStream();need(bitmap.compress(Bitmap.CompressFormat.PNG,100,out),"EXPLICIT_SCREENSHOT_ENCODING_FAILED");
                    byte[] png=out.toByteArray();need(png.length>0&&png.length<=MAX_PNG,"EXPLICIT_SCREENSHOT_BYTE_BOUND");
                    session.requireReadActive();need(SystemClock.elapsedRealtime()<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
                    JSONObject result=new JSONObject().put("schema","hepta.explicit-readonly-initial-view.v2").put("task_id",session.taskId())
                            .put("generation",session.generation()).put("target_sha256",session.target().sha256)
                            .put("display_id",before.display).put("window_id",before.id).put("task_id_android",before.task)
                            .put("started_elapsed_ms",started).put("capture_callback_elapsed_ms",captured[0]).put("finished_elapsed_ms",SystemClock.elapsedRealtime())
                            .put("window_before",new JSONObject(first.evidence())).put("window_after",new JSONObject(last.evidence()))
                            .put("image_file","initial-view.png").put("image_sha256",ExplicitReadOnlyContract.sha(png)).put("image_bytes",png.length)
                            .put("width",bitmap.getWidth()).put("height",bitmap.getHeight()).put("nodes",nodes).put("ax_complete",complete)
                            .put("ax_partial_reason",partial==null?JSONObject.NULL:partial).put("image_captured",true)
                            .put("physical_input_count",0).put("model_inference_performed",false).put("grants_action_authority",false)
                            .put("business_goal_verified",false).put("home_semantics_verified",false);
                    if(session.contactsPlan()!=null)result.put("readonly_launch_plan",new JSONObject(session.contactsPlan().evidence()))
                            .put("observed_component_sha256",session.observedTarget().sha256);
                    MobiMindPrivateFiles.writeNew(new File(directory,"initial-view.png"),png);
                    MobiMindPrivateFiles.writeNew(new File(directory,"initial-view.json"),result.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));return result;
                }
            }finally{bitmap.recycle();}
        }catch(WindowMismatch mismatch){
            // This runs on the owning worker, after bitmap/window closure. The
            // main-thread screenshot guard never performs a blocking broker RPC.
            throw confirmReplacement(service,session,first,mismatch,deadline);
        }
    }
}
