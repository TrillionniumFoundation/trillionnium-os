package org.trillionnium.hepta.local;

import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Recovery-only view of the already validated BackgroundControlActivity.
 * No ordinary MainActivity controls, listeners, preferences or auto-intents are built. */
final class GeneralAppRecoveryUi implements GeneralAppSession.Listener {
    static final String SAVED="hepta_exact_recovery_page_v1";
    static final String SAVED_SELECTOR=SAVED+"_selector",SAVED_CONSUMED=SAVED+"_consumed";
    static final String BUTTON="仅恢复此原任务";
    private final MainActivity activity;
    private final LocalProbeApplication app;
    private final GeneralAppSession session;
    private final GeneralAppRecoverySubject subject;
    private final GeneralAppRecoverySubject.Click click;
    private final TextView status;
    private final Button recover;
    private final Runnable refreshTick=()->refresh();
    private boolean attached,disposed;
    private String feedback;

    static boolean requested(Intent intent,Bundle saved){
        if(saved!=null&&saved.containsKey(SAVED))return true;
        if(intent==null)return false;
        Bundle extras=intent.getExtras();if(extras==null)return false;
        for(String key:extras.keySet())if(key!=null&&key.startsWith(GeneralAppRecoverySubject.PREFIX))return true;
        return false;
    }
    private static GeneralAppRecoverySubject subject(Intent intent)throws Exception{
        GeneralAppRecoverySubject.need(intent!=null&&intent.getExtras()!=null,"RECOVERY_SELECTOR_MISSING");
        Bundle extras=intent.getExtras();GeneralAppRecoverySubject.need(extras.size()<=16,"RECOVERY_EXTRA_LIMIT");
        Map<String,Object> fields=new HashMap<>();
        for(String key:extras.keySet()){
            if(GeneralAppRecoverySubject.KEYS.contains(key))fields.put(key,extras.get(key));
            else GeneralAppRecoverySubject.need(BackgroundControlEntry.GENERATION_EXTRA.equals(key)
                    ||BackgroundControlEntry.DISPLAY_EXTRA.equals(key)||BackgroundControlEntry.UNIQUE_EXTRA.equals(key)
                    ||BackgroundControlEntry.NAME_EXTRA.equals(key),"RECOVERY_MIXED_OR_UNKNOWN_INTENT");
        }
        return GeneralAppRecoverySubject.parse(fields);
    }
    GeneralAppRecoveryUi(MainActivity activity,Intent intent,Bundle saved)throws Exception{
        GeneralAppRecoverySubject.need(Looper.myLooper()==Looper.getMainLooper()
                &&activity.recoveryControllerCurrent(),"RECOVERY_VISIBLE_CONTROLLER_REQUIRED");
        this.activity=activity;subject=subject(intent);
        if(saved!=null){
            GeneralAppRecoverySubject.need(Boolean.TRUE.equals(saved.get(SAVED))
                    &&saved.containsKey(SAVED_SELECTOR)&&saved.containsKey(SAVED_CONSUMED)
                    &&saved.get(SAVED_CONSUMED) instanceof Boolean,"RECOVERY_SAVED_PAGE_MISSING");
            subject.requireSaved(saved.getString(SAVED_SELECTOR));
        }
        click=new GeneralAppRecoverySubject.Click(subject,saved!=null&&saved.getBoolean(SAVED_CONSUMED));
        app=(LocalProbeApplication)activity.getApplication();session=app.generalAppSession();
        LinearLayout page=new LinearLayout(activity);page.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(18*activity.getResources().getDisplayMetrics().density);page.setPadding(pad,pad,pad,pad);
        page.addView(text("恢复原通用任务",21));
        page.addView(text("只核验此原任务的退出状态；原业务结果保留。",15));
        page.addView(text("原任务："+subject.task,14));
        page.addView(text("原资源代次："+subject.generation,14));
        page.addView(text("恢复绑定："+subject.fingerprint(),13));
        status=text("正在读取原任务恢复条件。",15);page.addView(status);
        recover=new Button(activity);recover.setText(BUTTON);
        recover.setContentDescription("hepta.exact-general-recovery:"+subject.fingerprint());
        recover.setEnabled(false);recover.setOnClickListener(view->clicked());page.addView(recover);
        activity.setContentView(page);refresh();
    }
    private TextView text(String value,int size){TextView result=new TextView(activity);result.setText(value);
        result.setTextSize(size);result.setPadding(0,8,0,8);result.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);return result;}
    private GeneralAppContract.Lease currentLease()throws Exception{
        GeneralAppRecoverySubject.need(!disposed&&activity.recoveryControllerCurrent()
                &&!activity.isFinishing()&&!activity.isDestroyed(),"RECOVERY_CONTROLLER_CHANGED");
        GeneralAppContract.Lease lease=GeneralAppSession.pending(app);
        subject.requireLease(lease,android.os.Process.myUid());
        int boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT);
        lease.requireExpired(boot,SystemClock.elapsedRealtime());return lease;
    }
    void refresh(){
        if(disposed)return;
        status.removeCallbacks(refreshTick);
        recover.setEnabled(false);
        if(click.consumed()){
            String submitted=feedback==null?"此页的恢复请求已消费。请核对原任务的独立清理记录；此页不会重复请求。":feedback;
            String current=session.recoveryPageMessage();
            status.setText(submitted+(current==null?"":"\n\n当前执行状态：\n"+current));return;
        }
        try{
            currentLease();
            boolean ready=attached&&activity.hasWindowFocus()&&app.canUseGeneralApp(true);
            status.setText(ready?"原任务已到恢复时限，当前准入门槛满足。点击后由原清理流程重新核验。":
                    "暂不能恢复：需等待当前任务、模型、权限和取消工作空闲；原记录保留。");
            recover.setEnabled(ready);
        }catch(Exception unavailable){status.setText("原任务恢复条件尚未确认："+HeptaAccessibilityService.message(unavailable));}
        // Read-only presentation polling; no model/settings refresh, claim or
        // recovery call. Visibility/lifecycle loss removes this callback.
        if(attached&&activity.recoveryControllerCurrent())status.postDelayed(refreshTick,1000);
    }
    private void clicked(){
        try{
            GeneralAppRecoverySubject.need(Looper.myLooper()==Looper.getMainLooper(),"RECOVERY_MAIN_THREAD_REQUIRED");
            currentLease();
            GeneralAppRecoverySubject.need(attached&&recover.isEnabled()&&app.canUseGeneralApp(true),"RECOVERY_ADMISSION_UNAVAILABLE");
            click.claim(subject,activity.recoveryControllerCurrent(),recover.isShown(),activity.hasWindowFocus());
            recover.setEnabled(false);
            // recoverExpected independently rereads once, matches the selector and
            // passes that exact Lease to the unchanged native recovery pipeline.
            session.recoverExpected(subject);
            feedback="已提交此原任务的恢复核验。原业务结果保持原样；完成与否以独立清理记录为准。";
        }catch(Exception failure){
            feedback=click.consumed()?"恢复调用未返回确认；本页请求已消费，保留原记录且不自动重试。\n"+HeptaAccessibilityService.message(failure):
                    "恢复未派发："+HeptaAccessibilityService.message(failure);
        }
        refresh();
    }
    void start(){if(disposed)return;attached=true;session.addListener(this);refresh();}
    void stop(){attached=false;status.removeCallbacks(refreshTick);session.removeListener(this);recover.setEnabled(false);}
    void destroy(){stop();disposed=true;}
    void save(Bundle saved){saved.putBoolean(SAVED,true);saved.putString(SAVED_SELECTOR,subject.savedIdentity());saved.putBoolean(SAVED_CONSUMED,click.consumed());}
    @Override public void onGeneralAppChanged(){if(attached&&!disposed)refresh();}
}
