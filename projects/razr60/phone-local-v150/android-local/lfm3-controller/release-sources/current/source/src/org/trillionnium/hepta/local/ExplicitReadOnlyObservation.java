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

    /** A tuple and a rejection record carry no input or window authority. */
    static final class WindowTuple {
        final int display,task,window;
        WindowTuple(int display,int task,int window){this.display=display;this.task=task;this.window=window;}
        boolean same(WindowTuple other){return other!=null&&display==other.display&&task==other.task&&window==other.window;}
        String diagnostic(){return "(display="+display+",task="+task+",window="+window+")";}
    }
    static final class WindowChanged extends Exception {
        final int round;final String stage;final WindowTuple before,after;final WindowOwnership first;
        WindowChanged(int round,String stage,WindowTuple before,WindowTuple after,WindowOwnership first){
            super("EXPLICIT_OBSERVATION_WINDOW_CHANGED round="+round+" gate="+stage
                    +" before="+before.diagnostic()+" after="+after.diagnostic());
            this.round=round;this.stage=stage;this.before=before;this.after=after;this.first=first;
        }
    }
    /** Only selected() may create this diagnostic from a null framework root.
     * It carries the actual window tuple, never ownership or action authority. */
    private static final class RootMissing extends Exception {
        final boolean initial;final WindowTuple observed;
        RootMissing(boolean initial,int display,int count,WindowTuple observed){
            super("EXPLICIT_OBSERVATION_ROOT_MISSING"+census(initial,display,count));
            this.initial=initial;this.observed=observed;
        }
    }
    private static final class BeforeCaptureRootMissing extends Exception {
        final int round;final WindowTuple before,after;final WindowOwnership first;
        final boolean initial;
        BeforeCaptureRootMissing(int round,WindowTuple before,RootMissing missing,WindowOwnership first){
            super(missing.getMessage()+" round="+round+" gate=before_capture"
                    +" before="+before.diagnostic()+" after="+missing.observed.diagnostic());
            this.round=round;this.before=before;this.after=missing.observed;
            this.first=first;this.initial=missing.initial;
        }
    }
    /** Two complete read rounds at most. A rejected round cannot contribute
     * pixels or nodes to its successor. Only a fresh broker proof may bind the
     * successor to exactly the same retained task, target and scope. */
    static final class ReadRounds {
        final long started,deadline,initialStarted,initialDeadline;
        int round;long previous;String stage="initial_window";
        WindowTuple before,after;WindowChanged restart;BeforeCaptureRootMissing rootRestart;boolean pending,finished;
        String rejections="";
        ReadRounds(long started,long deadline,long initialStarted)throws Exception{
            need(started>=0&&started<=Long.MAX_VALUE-15000&&deadline>started
                    &&deadline<=started+15000&&initialStarted>=started&&initialStarted<deadline
                    &&initialStarted<=Long.MAX_VALUE-INITIAL_WAIT_MS,"EXPLICIT_OBSERVATION_DEADLINE");
            this.started=started;this.deadline=deadline;this.initialStarted=initialStarted;
            initialDeadline=Math.min(deadline,initialStarted+INITIAL_WAIT_MS);previous=initialStarted;
        }
        private void current(long now)throws Exception{
            need(!finished&&now>=previous&&now<deadline,"EXPLICIT_OBSERVATION_ROUND_CLOCK_OR_DEADLINE");
            previous=now;
        }
        void begin(long now)throws Exception{
            current(now);need(round==0||(round==1&&pending),"EXPLICIT_OBSERVATION_ROUND_LIMIT");
            if(round!=0)need(now<initialDeadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE");
            pending=false;round++;before=after=null;stage="initial_window";
        }
        private static void matches(WindowOwnership proof,WindowTuple tuple,long now)throws Exception{
            need(proof!=null&&tuple!=null&&tuple.display>1&&tuple.task>0&&tuple.window>=0
                    &&proof.displayId==tuple.display&&proof.taskId==tuple.task&&proof.windowId==tuple.window
                    &&proof.observedElapsedMs<=now&&now<proof.expiresElapsedMs,
                    "EXPLICIT_OBSERVATION_RESTART_PROOF_STALE_OR_DIFFERENT");
        }
        private static void sameRetainedTask(WindowOwnership a,WindowOwnership b)throws Exception{
            need(a!=null&&b!=null&&a.generation.equals(b.generation)&&a.targetSha256.equals(b.targetSha256)
                    &&a.taskTokenId.equals(b.taskTokenId)&&a.taskId==b.taskId&&a.parentTaskId==b.parentTaskId
                    &&a.displayId==b.displayId&&a.displayId>1&&a.userId==b.userId&&a.userSerial==b.userSerial
                    &&a.fullUid==b.fullUid&&a.sameDomain(b),
                    "EXPLICIT_OBSERVATION_RESTART_RETAINED_TASK_CHANGED");
        }
        void first(WindowTuple tuple,WindowOwnership proof,long now)throws Exception{
            current(now);need(round==1||round==2,"EXPLICIT_OBSERVATION_ROUND_LIMIT");
            before=tuple;stage="fresh_ownership";matches(proof,tuple,now);
            need(proof.observedElapsedMs>=started,"EXPLICIT_OBSERVATION_RESTART_PROOF_PREDATES_CAPTURE");
            if(round==2){
                need((restart!=null)^(rootRestart!=null),"EXPLICIT_OBSERVATION_ROUND_LIMIT");
                WindowTuple expected=restart!=null?restart.after:rootRestart.after;
                WindowTuple retained=restart!=null?restart.before:rootRestart.before;
                WindowOwnership original=restart!=null?restart.first:rootRestart.first;
                need(tuple.same(expected)&&now<initialDeadline,
                        "EXPLICIT_OBSERVATION_RESTART_WINDOW_OR_DEADLINE_CHANGED");
                matches(original,retained,now);sameRetainedTask(original,proof);
                need(proof.observedElapsedMs>=original.observedElapsedMs,
                        "EXPLICIT_OBSERVATION_RESTART_PROOF_CLOCK_CHANGED");
            }
            stage="before_capture";
        }
        void rejected(WindowChanged change,long now)throws Exception{
            before=change.before;after=change.after;stage=change.stage;
            rejections+=(rejections.isEmpty()?"":";")+change.getMessage();
            current(now);
            need(change.round==round&&round==1&&restart==null&&rootRestart==null&&!pending,
                    "EXPLICIT_OBSERVATION_ROUND_LIMIT");
            need(("before_capture".equals(change.stage)||"after_ax".equals(change.stage))
                    &&change.before.display==change.after.display&&change.before.task==change.after.task
                    &&change.before.window!=change.after.window&&change.after.window>=0,
                    "EXPLICIT_OBSERVATION_RESTART_ONLY_SAME_TASK_WINDOW");
            need(now<initialDeadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE");
            matches(change.first,change.before,now);
            restart=change;pending=true;
        }
        void rejectedRoot(BeforeCaptureRootMissing change,long now)throws Exception{
            before=change.before;after=change.after;stage="before_capture";
            rejections+=(rejections.isEmpty()?"":";")+change.getMessage();
            current(now);
            need(change.round==round&&round==1&&restart==null&&rootRestart==null&&!pending,
                    "EXPLICIT_OBSERVATION_ROUND_LIMIT");
            need(!change.initial&&change.before.same(change.after),
                    "EXPLICIT_OBSERVATION_ROOT_RESTART_ONLY_SAME_WINDOW");
            need(now<initialDeadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE");
            matches(change.first,change.before,now);
            rootRestart=change;pending=true;
        }
        /** A null root in the already-admitted second round may settle only on
         * its exact retained window, inside the original initial deadline.
         * This permits another read, never capture, input or a new round. */
        boolean waitForSameWindowRoot(boolean initial,WindowTuple observed,long now)throws Exception{
            current(now);
            if(!initial||round!=2||rootRestart==null||restart!=null||pending
                    ||!"initial_window".equals(stage))return false;
            need(now<initialDeadline,"EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE");
            need(rootRestart.round==1&&!rootRestart.initial&&observed!=null
                    &&rootRestart.before.same(rootRestart.after)&&observed.same(rootRestart.after),
                    "EXPLICIT_OBSERVATION_ROOT_RESTART_ONLY_SAME_WINDOW");
            matches(rootRestart.first,rootRestart.before,now);
            return true;
        }
        void complete(long now)throws Exception{current(now);need(round>=1&&round<=2&&!pending,"EXPLICIT_OBSERVATION_ROUND_LIMIT");finished=true;stage="publish";}
        String failure(Exception failure){
            return HeptaAccessibilityService.message(failure)+" round="+round+" gate="+stage
                    +" before="+(before==null?"unknown":before.diagnostic())
                    +" after="+(after==null?"unknown":after.diagnostic())
                    +(rejections.isEmpty()?"":" rejected_rounds=["+rejections+"]");
        }
    }
    private static WindowTuple tuple(Window window){return new WindowTuple(window.display,window.task,window.id);}
    private static void sameWindow(int round,String stage,Window before,Window after,WindowOwnership first)throws WindowChanged{
        if(before.id!=after.id||before.task!=after.task||before.display!=after.display)
            throw new WindowChanged(round,stage,tuple(before),tuple(after),first);
    }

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
    private static Window initialSelected(HeptaAccessibilityService service,ExplicitReadOnlySession session,long started,long deadline,ReadRounds rounds)throws Exception{
        String diagnostic=census(true,session.displayId(),-2);
        need(started>=0&&started<deadline&&deadline-started<=INITIAL_WAIT_MS,
                "EXPLICIT_OBSERVATION_INITIAL_WINDOW_DEADLINE"+diagnostic);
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
                catch(RootMissing missing){
                    if(!rounds.waitForSameWindowRoot(missing.initial,missing.observed,SystemClock.elapsedRealtime()))throw missing;
                    diagnostic=census(true,session.displayId(),1)+" root_pending=true";
                }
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
            AccessibilityNodeInfo root=w.getRoot();
            if(root==null)throw new RootMissing(initial,display,count,new WindowTuple(w.getDisplayId(),
                    HeptaAccessibilityService.actualProfileAccessibilityTaskId(w),w.getId()));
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
        catch(RootMissing missing){throw missing;}
        catch(Exception failure){
            if(selected!=null)selected.close();
            throw new java.io.IOException(HeptaAccessibilityService.message(failure)+census(initial,display,count),failure);
        }
        finally{
            for(int n=0;all!=null&&n<all.size();n++){List<AccessibilityWindowInfo> values=all.valueAt(n);
                if(values!=null)for(AccessibilityWindowInfo w:values)if(w!=null)w.recycle();}
        }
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
        ReadRounds rounds=new ReadRounds(started,deadline,SystemClock.elapsedRealtime());
        for(int attempt=0;attempt<2;attempt++){
            try{
                rounds.begin(SystemClock.elapsedRealtime());
                return captureRound(service,session,directory,rounds);
            }catch(WindowChanged changed){
                try{rounds.rejected(changed,SystemClock.elapsedRealtime());}
                catch(Exception refused){throw new java.io.IOException(rounds.failure(refused),refused);}
            }catch(BeforeCaptureRootMissing missing){
                try{rounds.rejectedRoot(missing,SystemClock.elapsedRealtime());}
                catch(Exception refused){throw new java.io.IOException(rounds.failure(refused),refused);}
            }catch(Exception failure){throw new java.io.IOException(rounds.failure(failure),failure);}
        }
        throw new IllegalStateException("EXPLICIT_OBSERVATION_ROUND_LIMIT");
    }
    private static JSONObject captureRound(HeptaAccessibilityService service,ExplicitReadOnlySession session,
            File directory,ReadRounds rounds)throws Exception{
        final long started=rounds.started,deadline=rounds.deadline;
        try(Window before=initialSelected(service,session,rounds.initialStarted,rounds.initialDeadline,rounds)){
            rounds.before=tuple(before);rounds.stage="fresh_ownership";
            WindowOwnership first=session.window(before.id,before.task,Math.min(deadline,SystemClock.elapsedRealtime()+7000));
            rounds.first(tuple(before),first,SystemClock.elapsedRealtime());
            final int round=rounds.round;
            CountDownLatch done=new CountDownLatch(1);AtomicReference<Bitmap> image=new AtomicReference<Bitmap>();AtomicReference<String> error=new AtomicReference<String>();
            AtomicReference<WindowChanged> changedWindow=new AtomicReference<WindowChanged>();
            AtomicReference<BeforeCaptureRootMissing> missingRoot=new AtomicReference<BeforeCaptureRootMissing>();
            final Object transfer=new Object();final boolean[] accepted={false};final long[] captured={-1};
            final long screenshotDeadline=Math.min(deadline,SystemClock.elapsedRealtime()+5000);
            AccessibilityScreenshotCapture.request(service,before.display,screenshotDeadline,
                    ()->{synchronized(transfer){return !accepted[0];}},()->{
                        session.requireReadActive();need(service==HeptaAccessibilityService.connected(),"EXPLICIT_OBSERVATION_SERVICE_CHANGED");
                        need(service.modelSettingsIdle(),"EXPLICIT_OBSERVATION_SERVICE_BUSY");
                        try(Window current=selected(service,session,false)){
                            sameWindow(round,"before_capture",before,current,first);
                        }catch(RootMissing missing){
                            throw new BeforeCaptureRootMissing(round,tuple(before),missing,first);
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
                synchronized(transfer){accepted[0]=true;Bitmap abandoned=image.getAndSet(null);if(abandoned!=null)abandoned.recycle();}
                if(failure instanceof WindowChanged)changedWindow.set((WindowChanged)failure);
                if(failure instanceof BeforeCaptureRootMissing)missingRoot.set((BeforeCaptureRootMissing)failure);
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
                if(bitmap!=null)bitmap.recycle();
                if(returned&&changedWindow.get()!=null)throw changedWindow.get();
                if(returned&&missingRoot.get()!=null)throw missingRoot.get();
                throw new IllegalStateException(error.get()==null?"EXPLICIT_SCREENSHOT_NOT_RETURNED":error.get());
            }
            try{
                rounds.stage="ax_read";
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
                    rounds.stage="after_ax";rounds.after=tuple(after);
                    sameWindow(round,"after_ax",before,after,first);
                    WindowOwnership last=session.window(after.id,after.task,Math.min(session.expiresElapsed(),SystemClock.elapsedRealtime()+4000));
                    need(first.taskTokenId.equals(last.taskTokenId)&&first.parentTaskId==last.parentTaskId&&first.sameDomain(last)&&captured[0]>=started,
                            "EXPLICIT_OBSERVATION_TASK_GENERATION_CHANGED");
                    ByteArrayOutputStream out=new ByteArrayOutputStream();need(bitmap.compress(Bitmap.CompressFormat.PNG,100,out),"EXPLICIT_SCREENSHOT_ENCODING_FAILED");
                    byte[] png=out.toByteArray();need(png.length>0&&png.length<=MAX_PNG,"EXPLICIT_SCREENSHOT_BYTE_BOUND");
                    session.requireReadActive();need(SystemClock.elapsedRealtime()<deadline,"EXPLICIT_OBSERVATION_DEADLINE");
                    rounds.complete(SystemClock.elapsedRealtime());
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
        }
    }
}
