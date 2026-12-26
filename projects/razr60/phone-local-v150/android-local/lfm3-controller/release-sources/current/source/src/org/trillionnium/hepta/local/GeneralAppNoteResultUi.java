package org.trillionnium.hepta.local;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.UserHandle;
import android.os.UserManager;
import android.view.Display;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Visible historical result only; user gestures never reuse a task's expired input scope. */
final class GeneralAppNoteResultUi {
    private final Activity activity;
    private final BooleanSupplier current,ordinaryIdle;
    private final LinearLayout card;
    private final TextView preview;
    private final Button open,refresh;
    private GeneralAppNoteResultStore.Listing listing;
    private AlertDialog dialog;
    private boolean visible,reading,reloadPending;
    private String announcement;
    GeneralAppNoteResultUi(Activity activity,BooleanSupplier current,BooleanSupplier ordinaryIdle){
        this.activity=activity;this.current=current;this.ordinaryIdle=ordinaryIdle;
        card=new LinearLayout(activity);card.setOrientation(LinearLayout.VERTICAL);int pad=dp(10);card.setPadding(pad,pad,pad,pad);card.setBackgroundColor(0xffedf6f0);
        TextView label=text("历史已保存的笔记",16);card.addView(label);
        preview=text("正在读取以往已完成任务的笔记；这不是当前输入的执行结果。",13);card.addView(preview);
        LinearLayout buttons=new LinearLayout(activity);card.addView(buttons);
        open=button("查看笔记");open.setEnabled(false);buttons.addView(open);open.setOnClickListener(v->{if(gesture(v))chooseResult();});
        refresh=button("刷新笔记");buttons.addView(refresh);refresh.setOnClickListener(v->{if(gesture(v))request();});
    }
    View view(){return card;}
    void resume(String lastResult){visible=true;announcement=lastResult;request();}
    void changed(String lastResult){if(lastResult!=null&&!lastResult.equals(announcement)){announcement=lastResult;if(visible)request();}}
    void detach(){visible=false;if(dialog!=null){dialog.dismiss();dialog=null;}}
    private boolean alive(){return visible&&!activity.isFinishing()&&!activity.isDestroyed()&&current.getAsBoolean();}
    private boolean gesture(View view){return alive()&&view!=null&&view.isShown()&&view.isAttachedToWindow()&&view.hasWindowFocus();}
    private void request(){
        if(!alive())return;if(reading){reloadPending=true;return;}reading=true;reloadPending=false;refresh.setEnabled(false);
        new Thread(()->{
            GeneralAppNoteResultStore.Listing value=null;String error=null;
            try{value=GeneralAppNoteResultStore.readRecent(activity.getApplicationContext());}
            catch(Exception unavailable){error="暂时无法读取笔记结果，请稍后刷新。";}
            final GeneralAppNoteResultStore.Listing result=value;final String failure=error;
            activity.runOnUiThread(()->{
                reading=false;if(!alive())return;refresh.setEnabled(true);listing=result;
                boolean repeat=reloadPending;reloadPending=false;if(repeat){request();return;}
                open.setEnabled(result!=null&&!result.entries.isEmpty());
                if(failure!=null){preview.setText(failure);return;}
                if(result.entries.isEmpty()){preview.setText(result.limited?"本次读取范围内还没有已确认保存的历史笔记。部分记录尚未检查。":"还没有已确认保存的历史笔记。");return;}
                GeneralAppVerifiedNote latest=result.entries.get(0).note;
                preview.setText("历史记录："+latest.title+"\n保存在工作资料中的 "+latest.applicationLabel()+"\n当时的标题和正文已回读确认。\n这条历史记录不代表当前输入或当前任务已经完成。"+(result.limited?"\n本次显示已核验的部分历史记录。":""));
            });
        },"hepta-note-result-reader").start();
    }
    private void chooseResult(){
        if(!alive()||listing==null||listing.entries.isEmpty())return;
        final GeneralAppNoteResultStore.Listing expected=listing;
        if(expected.entries.size()==1){show(expected.entries.get(0).note);return;}
        String[] labels=new String[expected.entries.size()];for(int i=0;i<labels.length;i++){
            GeneralAppNoteResultStore.Entry entry=expected.entries.get(i);labels[i]=entry.note.title+"\n"+android.text.format.DateFormat.format("yyyy-MM-dd HH:mm",entry.recordedWallMillis)+" · 工作资料中的 "+entry.note.applicationLabel();
        }
        dialog=new AlertDialog.Builder(activity).setTitle("选择历史已保存的笔记").setItems(labels,(d,index)->{
            if(alive()&&listing==expected&&index>=0&&index<expected.entries.size())show(expected.entries.get(index).note);
        }).setNegativeButton("关闭",null).show();
    }
    private void show(final GeneralAppVerifiedNote note){
        if(!alive())return;if(dialog!=null)dialog.dismiss();
        LinearLayout content=new LinearLayout(activity);content.setOrientation(LinearLayout.VERTICAL);int pad=dp(16);content.setPadding(pad,pad,pad,pad);
        content.addView(text("这是以往任务保存在工作资料 "+note.applicationLabel()+" 中的历史结果。\n这里展示当时保存的内容；不代表当前输入或当前任务已经完成。后续修改请在 "+note.applicationLabel()+" 中查看。",13));
        TextView title=text(note.title,19),body=text(note.body,16);title.setTextIsSelectable(true);body.setTextIsSelectable(true);content.addView(title);content.addView(body);
        TextView explanation=text("可以复制文字，或打开 "+note.applicationLabel()+" 后按标题查找。",12);content.addView(explanation);
        Button copy=button("复制标题和正文");content.addView(copy);
        copy.setOnClickListener(v->{if(!gesture(v))return;
            ClipboardManager clipboard=activity.getSystemService(ClipboardManager.class);
            if(clipboard==null){explanation.setText("暂时无法复制，仍可在此查看。");return;}
            try{
                clipboard.setPrimaryClip(ClipData.newPlainText("已保存的笔记",note.title+"\n\n"+note.body));
                explanation.setText("已复制标题和正文。");
            }catch(RuntimeException unavailable){explanation.setText("暂时无法复制，仍可在此查看。");}
        });
        Button launch=button("打开工作资料中的 "+note.applicationLabel());content.addView(launch);
        // Only a normal foreground user gesture can leave Hepta. A background control display never launches on the physical display.
        launch.setEnabled(normalForeground()&&ordinaryIdle.getAsBoolean());
        if(!launch.isEnabled())content.addView(text(!normalForeground()
                ?"后台控制页不能打开主屏应用。请在手机主屏打开 Hepta，并先结束当前任务和后台空间清理。"
                :"当前任务或后台空间尚未空闲。请先结束任务和清理，再打开笔记应用。",12));
        launch.setOnClickListener(v->{
            if(!gesture(v)||!normalForeground()||!ordinaryIdle.getAsBoolean())return;
            try{openProfileApplication(note);}
            catch(Exception unavailable){explanation.setText("暂时无法打开 "+note.applicationLabel()+"。请从手机的工作资料应用列表打开；笔记文字仍可在此查看。");}
        });
        ScrollView scroll=new ScrollView(activity);scroll.addView(content);
        dialog=new AlertDialog.Builder(activity).setTitle("历史已保存的笔记").setView(scroll).setNegativeButton("关闭",null).show();
    }
    private boolean normalForeground(){return alive()&&activity.getDisplay()!=null&&activity.getDisplay().getDisplayId()==Display.DEFAULT_DISPLAY&&android.os.Process.myUid()/100000==0;}
    private void openProfileApplication(GeneralAppVerifiedNote note)throws Exception {
        if(!normalForeground()||!ordinaryIdle.getAsBoolean())throw new IllegalStateException("note App opening requires idle foreground owner");
        LauncherApps launcher=activity.getSystemService(LauncherApps.class);UserManager users=activity.getSystemService(UserManager.class);
        if(launcher==null||users==null)throw new IllegalStateException("profile launcher unavailable");
        UserHandle expected=UserHandle.getUserHandleForUid(note.target.fullUid),profile=null;
        for(UserHandle candidate:launcher.getProfiles())if(expected.equals(candidate)){if(profile!=null)throw new IllegalStateException("ambiguous profile");profile=candidate;}
        if(profile==null||users.getSerialNumberForUser(profile)!=note.target.profile.serial||!users.isUserUnlocked(profile))throw new IllegalStateException("profile changed or locked");
        ComponentName component=ComponentName.unflattenFromString(note.target.component);
        if(component==null||!component.getPackageName().equals(note.target.packageName)||!launcher.isPackageEnabled(note.target.packageName,profile)||!launcher.isActivityEnabled(component,profile))throw new IllegalStateException("original launcher missing");
        ApplicationInfo application=launcher.getApplicationInfo(note.target.packageName,0,profile);
        if(application==null||application.uid!=note.target.fullUid||!application.enabled||!note.target.packageName.equals(application.packageName))throw new IllegalStateException("profile application changed");
        List<LauncherActivityInfo> activities=launcher.getActivityList(note.target.packageName,profile);int matches=0;
        if(activities!=null)for(LauncherActivityInfo info:activities)if(component.equals(info.getComponentName())&&profile.equals(info.getUser())&&info.getApplicationInfo().uid==note.target.fullUid)matches++;
        if(matches!=1||!normalForeground()||!ordinaryIdle.getAsBoolean())throw new IllegalStateException("current launcher not uniquely owned");
        // No note body, old lease, task ID or background-display option is passed to the target App.
        launcher.startMainActivity(component,profile,null,null);
    }
    private TextView text(String value,int size){TextView view=new TextView(activity);view.setText(value);view.setTextSize(size);return view;}
    private Button button(String value){Button button=new Button(activity);button.setText(value);button.setAllCaps(false);return button;}
    private int dp(int value){return Math.round(value*activity.getResources().getDisplayMetrics().density);}
}
