package org.trillionnium.hepta.local;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Matrix;
import android.os.Bundle;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.trillionnium.hepta.background.GeneralAppTarget;
import org.trillionnium.hepta.background.ProfileTarget;

/** Programmatic real target-display viewer; all Android actions are in the worker. */
final class ManualCtripLoginUi implements ManualCtripLogin.Ui {
    private final Activity activity;private final GeneralAppSession session;
    private final BooleanSupplier ownerCurrent;
    private volatile boolean attached,foreground=true,baseFocused,modalFocused;
    private Dialog dialog,modal;
    private TextView status;private ImageView image;private LinearLayout controls;
    private Button refresh,close;
    private ManualCtripLogin login;private ManualCtripLogin.Frame shown;
    ManualCtripLoginUi(Activity activity,GeneralAppSession session,BooleanSupplier ownerCurrent){
        this.activity=activity;this.session=session;this.ownerCurrent=ownerCurrent;
    }
    boolean showing(){return attached;}
    public boolean attached(){return attached;}
    public boolean inputVisible(){return attached&&foreground&&(baseFocused||modalFocused);}
    void foreground(boolean value){foreground=value;if(!value){baseFocused=false;modalFocused=false;}}
    void open(){
        if(attached||!ownerCurrent.getAsBoolean()||activity.isFinishing()||activity.isDestroyed()||!activity.hasWindowFocus())
            throw new IllegalStateException("请从当前可见 Hepta 页面打开后台登录。");
        if(!((LocalProbeApplication)activity.getApplication()).canUseGeneralApp(false))
            throw new IllegalStateException("请先停止现有任务并完成后台清理。");
        attached=true;login=new ManualCtripLogin(this);
        dialog=new Dialog(activity){
            @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);baseFocused=focused;}
        };
        dialog.setTitle("携程后台工作资料 · 本人登录");
        LinearLayout page=new LinearLayout(activity);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(12),dp(10),dp(12),dp(10));
        TextView help=text("这里显示工作资料中的携程。请本人操作登录；输入只交给当前后台控件，不发送给模型。关闭后重新提交查询。",13);
        page.addView(help);status=text("正在核验工作资料中的携程……",13);page.addView(status);
        image=new ImageView(activity);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription("携程独立后台屏幕实时画面");
        page.addView(image,new LinearLayout.LayoutParams(-1,0,1));
        image.setOnTouchListener((view,event)->{
            if(event.getActionMasked()==MotionEvent.ACTION_UP&&shown!=null&&shown.image!=null&&inputVisible()){
                Matrix inverse=new Matrix();
                if(image.getImageMatrix().invert(inverse)){
                    float[] point={event.getX()-image.getPaddingLeft(),event.getY()-image.getPaddingTop()};inverse.mapPoints(point);
                    ManualCtripLogin.Row selected=null;long area=Long.MAX_VALUE;
                    for(ManualCtripLogin.Row row:shown.rows)if(row.bounds.contains((int)point[0],(int)point[1])){
                        long candidate=(long)row.bounds.width()*row.bounds.height();
                        if(candidate>0&&candidate<area){selected=row;area=candidate;}
                    }
                    if(selected!=null)choose(shown,selected);else state("该位置未公开可操作控件。可使用下方当前控件；此窗口不会注入盲点坐标。");
                }
            }
            return true;
        });
        ScrollView list=new ScrollView(activity);controls=new LinearLayout(activity);controls.setOrientation(LinearLayout.VERTICAL);
        list.addView(controls);page.addView(list,new LinearLayout.LayoutParams(-1,dp(190)));
        LinearLayout actions=new LinearLayout(activity);
        refresh=button("刷新后台画面");refresh.setOnClickListener(v->{if(login!=null&&inputVisible())login.pause(false);});
        close=button("关闭后台窗口");close.setOnClickListener(v->dismiss());
        actions.addView(refresh,new LinearLayout.LayoutParams(0,-2,1));actions.addView(close,new LinearLayout.LayoutParams(0,-2,1));page.addView(actions);
        dialog.setContentView(page);dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d->{attached=false;baseFocused=false;modalFocused=false;if(login!=null)login.close();clearImage();});
        dialog.show();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);
        new Thread(()->{
            GeneralAppPreferences.Selection selected=null;String failure=null;
            try{
                ProfileTarget ctrip=null;
                for(ProfileTarget p:ProfileCatalogueClient.load(activity.getApplicationContext()))
                    if(p.profile.userId==10&&ManualCtripLoginContract.PACKAGE.equals(p.packageName)){
                        if(ctrip!=null)throw new IllegalStateException("工作资料中携程身份不唯一。");ctrip=p;
                    }
                if(ctrip==null)throw new IllegalStateException("工作资料中未找到携程；此入口不会改用个人空间应用。");
                selected=new GeneralAppPreferences.Selection(GeneralAppTarget.known(ctrip));
            }catch(Exception error){failure=HeptaAccessibilityService.message(error);}
            final GeneralAppPreferences.Selection target=selected;final String error=failure;
            activity.runOnUiThread(()->{
                if(!attached||!inputVisible()||!ownerCurrent.getAsBoolean()){if(login!=null)login.close();return;}
                if(target==null){state("后台登录未开始："+error);return;}
                try{session.startManualLogin(target,login);state("正在打开携程独立后台窗口……");}
                catch(Exception rejected){state("后台登录未开始："+HeptaAccessibilityService.message(rejected));login.close();}
            });
        },"hepta-manual-login-catalogue").start();
    }
    private void choose(ManualCtripLogin.Frame frame,ManualCtripLogin.Row row){
        if(!inputVisible()||frame!=shown||login==null||!login.open()||modal!=null)return;
        login.pause(true);
        if(row.editable){edit(frame,row);return;}
        List<String> labels=new ArrayList<>(),operations=new ArrayList<>();
        if(row.clickable){labels.add("点按此控件");operations.add("click");}
        if(row.scrollable){labels.add("向后滚动");operations.add("scroll_forward");labels.add("向前滚动");operations.add("scroll_backward");}
        AlertDialog choice=new AlertDialog.Builder(activity).setTitle(row.label)
                .setItems(labels.toArray(new String[0]),(d,index)->{
                    if(index>=0&&index<operations.size())enqueue(frame,row,operations.get(index),null);
                }).setNegativeButton("取消",null).create();
        modal=choice;choice.setOnDismissListener(d->{modal=null;modalFocused=false;if(login!=null)login.pause(false);});
        choice.show();choice.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        choice.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(focused->{if(modal==choice)modalFocused=focused;});
        modalFocused=true;
    }
    private void edit(ManualCtripLogin.Frame frame,ManualCtripLogin.Row row){
        EditText input=new EditText(activity);input.setSingleLine(true);input.setSaveEnabled(false);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setInputType(row.password?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD:
                row.inputType==0?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS:row.inputType);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(ManualCtripLoginContract.MAX_TEXT)});
        input.setHint(row.label);
        AlertDialog editor=new AlertDialog.Builder(activity).setTitle(row.password?"本人输入密码":row.label)
                .setMessage("内容仅交给当前携程后台输入框。").setView(input)
                .setPositiveButton("输入到后台",null).setNegativeButton("取消",null).create();
        modal=editor;
        editor.setOnDismissListener(d->{input.setText("");modal=null;modalFocused=false;if(login!=null)login.pause(false);});
        editor.show();editor.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        editor.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(focused->{if(modal==editor)modalFocused=focused;});
        modalFocused=true;
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!inputVisible()||editor.getWindow()==null||!editor.getWindow().getDecorView().hasWindowFocus())return;
            char[] text=new char[input.length()];android.text.TextUtils.getChars(input.getText(),0,input.length(),text,0);
            input.setText("");enqueue(frame,row,"type",text);editor.dismiss();
        });
    }
    private void enqueue(ManualCtripLogin.Frame frame,ManualCtripLogin.Row row,String op,char[] text){
        boolean submitted=false;
        try{
            if(inputVisible()&&ownerCurrent.getAsBoolean())submitted=login.submit(frame,row,op,text);
        }finally{if(text!=null)Arrays.fill(text,'\0');}
        if(!submitted)state("画面已更新或人工窗口已离开，请刷新后重新选择。");
    }
    public void state(String value){activity.runOnUiThread(()->{if(attached&&status!=null)status.setText(value);});}
    public void frame(ManualCtripLogin.Frame value){
        activity.runOnUiThread(()->{
            if(!attached||activity.isFinishing()||activity.isDestroyed()||!ownerCurrent.getAsBoolean()){
                value.closeImage();if(login!=null)login.close();return;
            }
            ManualCtripLogin.Frame old=shown;shown=value;image.setImageBitmap(value.image);controls.removeAllViews();
            status.setText(value.imageError==null?"当前为携程工作资料的独立后台屏幕。可点按画面中的控件，或使用下方控件。":value.imageError);
            for(ManualCtripLogin.Row row:value.rows){
                Button b=button((row.editable?"输入 · ":row.scrollable&&!row.clickable?"滚动 · ":"点按 · ")+row.label);
                b.setOnClickListener(v->choose(value,row));controls.addView(b);
            }
            if(old!=null&&old!=value)old.closeImage();
        });
    }
    public void finished(String value){
        activity.runOnUiThread(()->{
            if(attached){status.setText(value);controls.removeAllViews();refresh.setEnabled(false);clearImage();}
        });
    }
    void dismiss(){
        if(login!=null)login.close();
        if(modal!=null)modal.dismiss();
        if(dialog!=null)dialog.dismiss();
        attached=false;clearImage();
    }
    private void clearImage(){if(image!=null)image.setImageDrawable(null);ManualCtripLogin.Frame old=shown;shown=null;if(old!=null)old.closeImage();}
    private int dp(int value){return (int)(activity.getResources().getDisplayMetrics().density*value+0.5f);}
    private TextView text(String value,int size){TextView v=new TextView(activity);v.setText(value);v.setTextSize(size);return v;}
    private Button button(String value){Button b=new Button(activity);b.setText(value);return b;}
}
