package org.trillionnium.hepta.local;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.trillionnium.hepta.background.WindowOwnership;

/**
 * Visible owner-operated login. No model call, saved credential, global input,
 * raw coordinate injection, physical-display capture, or personal-app fallback.
 */
final class ManualCtripLogin {
    private static final class SecureCaptureUnavailable extends Exception {
        SecureCaptureUnavailable(){super("该页面受 Android 安全截图保护，无法显示，人工接管已停止。");}
    }
    interface Ui {
        boolean attached();
        boolean inputVisible();
        void state(String value);
        void frame(Frame value);
        void finished(String value);
    }
    static final class Row {
        final String id,label,resource,clazz;
        final Rect bounds=new Rect();
        final boolean editable,password,clickable,scrollable;
        final int inputType,window;final AccessibilityNodeInfo handle;
        Row(AccessibilityNodeInfo source,String pkg,int expectedWindow)throws Exception{
            ManualCtripLoginContract.need(source.refresh()&&source.getWindowId()==expectedWindow
                    &&pkg.contentEquals(source.getPackageName()==null?"":source.getPackageName()),"MANUAL_LOGIN_NODE_OWNER");
            handle=source;id=UUID.randomUUID().toString();window=expectedWindow;
            resource=value(source.getViewIdResourceName());clazz=value(source.getClassName());
            editable=source.isEditable();password=source.isPassword();clickable=source.isClickable();scrollable=source.isScrollable();
            inputType=source.getInputType();source.getBoundsInScreen(bounds);
            // An editable value is never used as a label, journal or fingerprint.
            label=label(source,editable,password,scrollable);
        }
        private static String label(AccessibilityNodeInfo source,boolean editable,boolean password,boolean scrollable){
            String hint=value(source.getHintText()),content=editable?"":value(source.getContentDescription()),text=editable?"":value(source.getText());
            return editable?(!hint.isEmpty()?hint:password?"密码输入框":"输入框"):
                    !text.isEmpty()?text:!content.isEmpty()?content:source.isCheckable()?"勾选框":scrollable?"可滚动区域":"画面中的控件";
        }
        boolean current(String pkg){
            if(!handle.refresh()||handle.getWindowId()!=window||!pkg.contentEquals(handle.getPackageName()==null?"":handle.getPackageName())
                    ||!handle.isVisibleToUser()||!handle.isEnabled()||handle.isEditable()!=editable||handle.isPassword()!=password
                    ||handle.isClickable()!=clickable||handle.isScrollable()!=scrollable||handle.getInputType()!=inputType
                    ||!resource.equals(value(handle.getViewIdResourceName()))||!clazz.equals(value(handle.getClassName()))
                    ||!label.equals(label(handle,editable,password,scrollable)))return false;
            Rect actual=new Rect();handle.getBoundsInScreen(actual);return actual.equals(bounds);
        }
    }
    static final class Frame {
        final ManualCtripLogin owner;final GeneralAppObservation.Window window;
        final ManualCtripLoginContract.Scope scope;final List<Row> rows;final Bitmap image;
        final String imageError;final long at;
        private final AtomicBoolean nodesClosed=new AtomicBoolean(),imageClosed=new AtomicBoolean();
        Frame(ManualCtripLogin owner,GeneralAppObservation.Window window,ManualCtripLoginContract.Scope scope,
                List<Row> rows,Bitmap image,String error){
            this.owner=owner;this.window=window;this.scope=scope;this.rows=Collections.unmodifiableList(rows);
            this.image=image;imageError=error;at=SystemClock.elapsedRealtime();
        }
        void closeNodes(){if(nodesClosed.compareAndSet(false,true)){for(Row row:rows)row.handle.recycle();window.close();}}
        void closeImage(){if(imageClosed.compareAndSet(false,true)&&image!=null)image.recycle();}
    }
    private static final class Queued {
        final Frame frame;final Row row;final ManualCtripLoginContract.Input input;
        Queued(Frame frame,Row row,ManualCtripLoginContract.Input input){this.frame=frame;this.row=row;this.input=input;}
    }
    final Ui ui;
    private final AtomicBoolean closed=new AtomicBoolean();
    private volatile boolean paused;
    private volatile GeneralAppSession.Run run;
    private volatile Frame current;
    private Queued queued;
    ManualCtripLogin(Ui ui){if(ui==null)throw new IllegalArgumentException("visible login UI required");this.ui=ui;}
    void pause(boolean value){paused=value;}
    boolean open(){return !closed.get();}
    synchronized boolean submit(Frame frame,Row row,String operation,char[] text){
        try{
            if(closed.get()||run==null||queued!=null||frame==null||frame!=current||frame.owner!=this
                    ||!frame.rows.contains(row)||!ui.inputVisible())return false;
            if("click".equals(operation)&&ManualCtripLoginContract.transactionLabel(row.label)){
                ui.state("此窗口只用于本人登录；订单或支付请关闭窗口后另行发起任务。");return false;
            }
            long now=SystemClock.elapsedRealtime();
            queued=new Queued(frame,row,new ManualCtripLoginContract.Input(frame.scope,row.id,operation,text,now,
                    Math.min(now+30000,run.workDeadline())));
            notifyAll();return true;
        }finally{if(text!=null)Arrays.fill(text,'\0');}
    }
    synchronized void close(){
        closed.set(true);if(queued!=null){queued.input.close();queued=null;}notifyAll();
    }
    private void requireCurrent(){
        GeneralAppSession.Run held=run;
        ManualCtripLoginContract.need(held!=null&&held.manualLogin==this&&!closed.get()&&ui.attached(),"MANUAL_LOGIN_UI_CLOSED");
        held.requireCurrent();held.resource.requireReadActive();
        ManualCtripLoginContract.need(held.resource.target().profile.userId==10
                &&ManualCtripLoginContract.PACKAGE.equals(held.resource.target().packageName)
                &&held.resource.display>1,"MANUAL_LOGIN_TARGET_CHANGED");
    }
    private ManualCtripLoginContract.Scope scope(GeneralAppObservation.Window window)throws Exception{
        requireCurrent();
        WindowOwnership proof=run.resource.window(window.id,window.task,Math.min(run.workDeadline(),SystemClock.elapsedRealtime()+4000));
        proof.requireMatches(run.resource.target(),run.resource.generation,run.resource.display,window.id,window.task,SystemClock.elapsedRealtime());
        return new ManualCtripLoginContract.Scope(run.task,run.resource.generation,run.resource.target().sha256,
                run.resource.target().packageName,proof.userId,proof.fullUid,proof.userSerial,
                run.resource.display,window.id,window.task,proof.parentTaskId,proof.taskTokenId);
    }
    private Bitmap image(GeneralAppObservation.Window original,ManualCtripLoginContract.Scope scope)throws Exception{
        final GeneralAppVisualCapture.Pending pending=new GeneralAppVisualCapture.Pending(
                Math.min(run.workDeadline(),SystemClock.elapsedRealtime()+5000));
        run.registerVisualCapture(pending);
        Bitmap bitmap=null;
        try{
            AccessibilityScreenshotCapture.request(run.service,scope.display,pending.deadline,pending::waiting,
                    ()->{requireCurrent();return true;},pending::begin,new AccessibilityService.TakeScreenshotCallback(){
                        public void onSuccess(AccessibilityService.ScreenshotResult result){pending.success(result,SystemClock.elapsedRealtime());}
                        public void onFailure(int code){pending.failure(code==AccessibilityService.ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
                                ?new SecureCaptureUnavailable():new IllegalStateException("MANUAL_LOGIN_SCREENSHOT_"+code));}
                    },pending::submissionFailure);
            while(!pending.done.await(40,java.util.concurrent.TimeUnit.MILLISECONDS)){
                requireCurrent();
                if(SystemClock.elapsedRealtime()>=pending.deadline)throw new IllegalStateException("MANUAL_LOGIN_SCREENSHOT_DEADLINE");
            }
            requireCurrent();AccessibilityService.ScreenshotResult result=pending.take(SystemClock.elapsedRealtime());
            HardwareBuffer buffer=result.getHardwareBuffer();
            try{bitmap=HeptaAccessibilityService.copyGeneralAppScreenshot(result);}
            finally{boolean released=false;try{if(!buffer.isClosed())buffer.close();released=buffer.isClosed();}
                finally{pending.transferComplete(released);}}
            try(GeneralAppObservation.Window after=GeneralAppObservation.Window.read(run)){
                ManualCtripLoginContract.need(original.same(after),"MANUAL_LOGIN_SCREEN_CHANGED");
                scope.requireSame(scope(after));
            }
            ManualCtripLoginContract.need(pending.drained()&&bitmap!=null,"MANUAL_LOGIN_SCREENSHOT_NOT_DRAINED");
            Bitmap owned=bitmap;bitmap=null;return owned;
        }finally{pending.retire();if(bitmap!=null)bitmap.recycle();}
    }
    private Frame capture()throws Exception{
        requireCurrent();GeneralAppObservation.Window window=GeneralAppObservation.Window.read(run);
        List<Row> rows=new ArrayList<>();Bitmap bitmap=null;
        try{
            ManualCtripLoginContract.Scope bound=scope(window);
            collect(window.root,window.id,rows,0,new int[]{0});
            String error=null;
            try{bitmap=image(window,bound);}catch(Exception unavailable){
                requireCurrent();
                // Secure/unsupported screenshots remain unavailable. AX controls
                // still require the same actual current window and user proof.
                if(unavailable instanceof SecureCaptureUnavailable
                        ||!String.valueOf(unavailable.getMessage()).startsWith("MANUAL_LOGIN_SCREENSHOT_"))throw unavailable;
                error="该页面暂不能提供截图；下方仅列出当前后台页面实际公开的控件。";
            }
            Frame next=new Frame(this,window,bound,rows,bitmap,error);window=null;bitmap=null;rows=null;return next;
        }finally{if(window!=null)window.close();if(bitmap!=null)bitmap.recycle();if(rows!=null)for(Row row:rows)row.handle.recycle();}
    }
    private void collect(AccessibilityNodeInfo source,int window,List<Row> rows,int depth,int[] count)throws Exception{
        requireCurrent();
        ManualCtripLoginContract.need(depth<=32&&++count[0]<=600,"MANUAL_LOGIN_TREE_BOUND");
        if(source==null||!source.refresh())throw new IllegalStateException("MANUAL_LOGIN_NODE_STALE");
        ManualCtripLoginContract.need(source.getWindowId()==window&&ManualCtripLoginContract.PACKAGE.contentEquals(
                source.getPackageName()==null?"":source.getPackageName()),"MANUAL_LOGIN_NODE_OWNER");
        if(source.isVisibleToUser()&&source.isEnabled()&&(source.isClickable()||source.isEditable()||source.isScrollable())){
            ManualCtripLoginContract.need(rows.size()<80,"MANUAL_LOGIN_CONTROL_BOUND");
            AccessibilityNodeInfo copy=AccessibilityNodeInfo.obtain(source);
            try{Row row=new Row(copy,ManualCtripLoginContract.PACKAGE,window);rows.add(row);copy=null;}
            finally{if(copy!=null)copy.recycle();}
        }
        int children=source.getChildCount();
        for(int i=0;i<children;i++){
            AccessibilityNodeInfo child=source.getChild(i);
            if(child==null)continue;
            try{collect(child,window,rows,depth+1,count);}finally{child.recycle();}
        }
    }
    private void dispatch(Queued request)throws Exception{
        char[] text=null;Bundle args=null;
        try{
            requireCurrent();
            ManualCtripLoginContract.need(request.frame==current&&ui.inputVisible(),"MANUAL_LOGIN_INPUT_UI_CHANGED");
            try(GeneralAppObservation.Window fresh=GeneralAppObservation.Window.read(run)){
                ManualCtripLoginContract.need(request.frame.window.same(fresh),"MANUAL_LOGIN_INPUT_WINDOW_CHANGED");
                ManualCtripLoginContract.Scope actual=scope(fresh);
                ManualCtripLoginContract.need(request.row.current(ManualCtripLoginContract.PACKAGE),"MANUAL_LOGIN_INPUT_NODE_CHANGED");
                text=request.input.consume(actual,request.row.id,SystemClock.elapsedRealtime(),ui.inputVisible());
                final int action;
                switch(request.input.operation){
                    case "type":
                        ManualCtripLoginContract.need(request.row.editable,"MANUAL_LOGIN_NOT_EDITABLE");
                        action=AccessibilityNodeInfo.ACTION_SET_TEXT;args=new Bundle();
                        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,java.nio.CharBuffer.wrap(text));break;
                    case "click":
                        ManualCtripLoginContract.need(request.row.clickable&&!ManualCtripLoginContract.transactionLabel(request.row.label),"MANUAL_LOGIN_CLICK_NOT_ALLOWED");
                        action=AccessibilityNodeInfo.ACTION_CLICK;break;
                    case "scroll_forward":action=AccessibilityNodeInfo.ACTION_SCROLL_FORWARD;break;
                    case "scroll_backward":action=AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;break;
                    default:throw new IllegalStateException("MANUAL_LOGIN_INPUT_KIND");
                }
                boolean offered=false;
                for(AccessibilityNodeInfo.AccessibilityAction candidate:request.row.handle.getActionList())
                    if(candidate.getId()==action)offered=true;
                ManualCtripLoginContract.need(offered,"MANUAL_LOGIN_ACTION_NOT_EXPOSED");
                final Bundle arguments=args;
                GeneralAppSession.DispatchClaim claim=run.claimAction(UUID.randomUUID().toString());
                ManualCtripLoginContract.need(claim!=null,"MANUAL_LOGIN_ACTION_STOPPED");
                boolean accepted=claim.invoke(()->{
                    requireCurrent();
                    ManualCtripLoginContract.need(ui.inputVisible()&&request.row.current(ManualCtripLoginContract.PACKAGE),
                            "MANUAL_LOGIN_ACTION_NOT_CURRENT");
                    return request.row.handle.performAction(action,arguments);
                });
                ui.state(accepted?"本人操作已返回，正在读取后台页面……":"当前控件未接受操作；请刷新后重试。");
            }
        }finally{if(args!=null)args.clear();if(text!=null)Arrays.fill(text,'\0');request.input.close();}
    }
    void serve(GeneralAppSession.Run owned)throws Exception{
        ManualCtripLoginContract.need(run==null&&owned!=null&&owned.manualLogin==this,"MANUAL_LOGIN_ORIGINAL_RUN");
        run=owned;long refreshAt=0,readyUntil=SystemClock.elapsedRealtime()+12000;
        try{
            while(!closed.get()){
                requireCurrent();
                Queued work;
                synchronized(this){work=queued;queued=null;}
                if(work!=null){
                    try{dispatch(work);}catch(Exception refused){requireCurrent();ui.state("页面或操作条件已变化，未继续输入；请刷新并重新选择控件。");}
                    Frame old=current;current=null;if(old!=null)old.closeNodes();
                    readyUntil=SystemClock.elapsedRealtime()+8000;
                    paused=false;refreshAt=0;
                }
                if(ui.inputVisible()&&!paused&&SystemClock.elapsedRealtime()>=refreshAt){
                    try{
                        Frame next=capture();Frame old=current;current=next;
                        if(old!=null)old.closeNodes();
                        ui.frame(next);refreshAt=SystemClock.elapsedRealtime()+2500;readyUntil=SystemClock.elapsedRealtime()+8000;
                    }catch(Exception pending){
                        requireCurrent();
                        if(pending instanceof SecureCaptureUnavailable)throw pending;
                        if(SystemClock.elapsedRealtime()>=readyUntil)throw pending;
                        Frame old=current;current=null;if(old!=null)old.closeNodes();
                        ui.state("正在等待携程后台窗口可操作……");refreshAt=SystemClock.elapsedRealtime()+300;
                    }
                }
                synchronized(this){if(!closed.get()&&queued==null)wait(100);}
            }
        }finally{close();Frame last=current;current=null;if(last!=null)last.closeNodes();}
    }
    void completed(String message){close();ui.finished(message);}
    private static String value(CharSequence value){return value==null?"":value.toString();}
}
