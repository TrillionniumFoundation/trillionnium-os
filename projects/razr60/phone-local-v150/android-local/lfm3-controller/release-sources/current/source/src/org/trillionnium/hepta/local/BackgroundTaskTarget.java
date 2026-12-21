package org.trillionnium.hepta.local;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.FixedIntentTools;
import org.trillionnium.hepta.local.web.WebFlightGoal;
import org.trillionnium.hepta.local.web.WebShoppingGoal;

/** Narrow one recognized OWNER task within an already explicit UI app selection.
 * This supplies no tool authority, permission grant, package discovery or dispatch.
 */
final class BackgroundTaskTarget {
    static final String HELPER="org.trillionnium.hepta.webhelper";
    static final String NATIVE_APP="native_app",WEB_HELPER="web_helper";
    /** Pure identity interface; the real final BackgroundSession.Selection implements it. */
    interface SelectionBinding { BackgroundTaskTarget executionTarget(); }
    final String packageName,recognition,ownerSha256,originalInitialPackage;
    final List<String> originalPackages;
    final Set<String> effectivePackages;
    final String route,targetSha256;
    final boolean explicitSelection;
    final NativeAppGoal nativeGoal;
    final ProfileTarget profileTarget;
    final BackgroundAutoTargetResolver.StartSelection automaticStart;
    private BackgroundTaskTarget(String owner,String target,String recognition,String initial,Set<String> selected){
        this(owner,target,recognition,initial,selected,false,null);
    }
    private BackgroundTaskTarget(String owner,String target,String recognition,String initial,Set<String> selected,
                                 boolean explicitSelection,NativeAppGoal nativeGoal){
        this(owner,target,recognition,initial,selected,explicitSelection,nativeGoal,null);
    }
    private BackgroundTaskTarget(String owner,String target,String recognition,String initial,Set<String> selected,
                                 boolean explicitSelection,NativeAppGoal nativeGoal,ProfileTarget profileTarget){
        this(owner,target,recognition,initial,selected,explicitSelection,nativeGoal,profileTarget,null);
    }
    private BackgroundTaskTarget(String owner,String target,String recognition,String initial,Set<String> selected,
                                 boolean explicitSelection,NativeAppGoal nativeGoal,ProfileTarget profileTarget,
                                 BackgroundAutoTargetResolver.StartSelection automaticStart){
        if(profileTarget!=null&&(!explicitSelection||!profileTarget.packageName.equals(target)||selected.size()!=1
                ||!selected.contains(target)||!target.equals(initial)))throw new IllegalArgumentException("隔离资料仅支持明确选择的单一应用实例");
        NotesOwnerIntent.Result noteOwner=NotesOwnerIntent.parse(owner);
        if(noteOwner.requiredManagedProfile10&&(!ProfileTarget.NOTES.equals(target)||!explicitSelection
                ||profileTarget==null||profileTarget.profile.userId!=10||profileTarget.profile.serial!=10L
                ||profileTarget.profile.parentUserId!=0))
            throw new IllegalArgumentException("任务明确要求工作资料里的 Moto 笔记，请选择已保存的工作资料实例");
        this.profileTarget=profileTarget;this.automaticStart=automaticStart;
        if(automaticStart!=null){
            automaticStart.requireOwner(owner);
            if(!explicitSelection||selected.size()!=1||!target.equals(initial)
                    ||!target.equals(automaticStart.entry.packageName())||profileTarget!=automaticStart.entry.choice.profileTarget
                    ||nativeGoal!=automaticStart.nativeGoal)
                throw new IllegalArgumentException("自动目标未绑定同一已确认的单实例预览");
        }
        this.packageName=target;this.recognition=recognition;
        ownerSha256=FixedIntentTarget.payloadSha256(owner);originalInitialPackage=initial;
        TreeSet<String> copy=new TreeSet<String>(selected);
        originalPackages=Collections.unmodifiableList(new ArrayList<String>(copy));
        effectivePackages=Collections.singleton(target);
        this.explicitSelection=explicitSelection;this.nativeGoal=nativeGoal;
        route=HELPER.equals(target)?WEB_HELPER:NATIVE_APP;
        if(explicitSelection&&!target.equals(initial))throw new IllegalArgumentException("显式起始应用不能被任务推断替换");
        if(nativeGoal!=null){
            nativeGoal.requireBinding(owner,target);
            if(!NATIVE_APP.equals(route))throw new IllegalArgumentException("原生目标不能绑定网页执行路线");
        }
        StringBuilder binding=new StringBuilder();
        for(String value:new String[]{"hepta.explicit-task-target.v1",ownerSha256,route,target,initial,recognition,
                Boolean.toString(explicitSelection),nativeGoal==null?"":nativeGoal.contractSha256})field(binding,value);
        for(String value:originalPackages)field(binding,value);
        field(binding,"effective");for(String value:effectivePackages)field(binding,value);
        if(profileTarget!=null){field(binding,"explicit-managed-profile.v1");field(binding,profileTarget.sha256);}
        if(automaticStart!=null){field(binding,"owner-enabled-auto-target.v1");field(binding,automaticStart.sha256);}
        targetSha256=FixedIntentTarget.payloadSha256(binding.toString());
    }
    /** Ordinary UI entry. Its explicit initial app wins; OWNER is never rewritten.
     * The old resolver below remains the legacy helper/Notes recognition contract,
     * but this entry never calls its automatic helper selection for a native app.
     */
    static BackgroundTaskTarget resolveExplicitSelection(String owner,String initial,Set<String> selected){
        return resolveExplicitSelection(owner,initial,selected,null);
    }
    static BackgroundTaskTarget resolveExplicitSelection(String owner,String initial,Set<String> selected,ProfileTarget profileTarget){
        return resolveExplicitSelection(owner,initial,selected,profileTarget,null);
    }
    static BackgroundTaskTarget resolveExplicitSelection(String owner,String initial,Set<String> selected,ProfileTarget profileTarget,
                                                          NativeAppGoal.DeviceDateBasis deviceDate){
        if(owner==null||owner.isEmpty()||selected==null||selected.isEmpty()||selected.size()>6
                ||initial==null||!selected.contains(initial))
            throw new IllegalArgumentException("请先输入任务并选择后台可操作的起始应用");
        for(String value:selected)if(value==null||!value.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+"))
            throw new IllegalArgumentException("后台应用范围无效，请重新选择");
        if(profileTarget!=null&&!profileTarget.packageName.equals(initial))throw new IllegalArgumentException("隔离资料目标与所选应用不同");
        if(HELPER.equals(initial)){
            BackgroundTaskTarget legacy=resolve(owner,initial,selected);
            if(legacy==null||!HELPER.equals(legacy.packageName))
                throw new IllegalArgumentException("已选官网查询工具需要其支持的完整网页查询指令");
            return new BackgroundTaskTarget(owner,HELPER,legacy.recognition,initial,selected,true,null);
        }
        NativeAppGoal goal=NativeAppGoal.parse(owner,initial,deviceDate);
        return new BackgroundTaskTarget(owner,initial,goal==null?"explicit_native_app_selection.v1":goal.recognition,
                initial,selected,true,goal,profileTarget);
    }
    /** The visible Start confirms one resolved preview; the saved manual initial
     * preference is not overwritten. Existing execution sees only this singleton. */
    static BackgroundTaskTarget resolveAutomaticSelection(String owner,BackgroundAutoTargetResolver.StartSelection start){
        if(start==null)throw new IllegalArgumentException("自动目标开始来源缺失");start.requireOwner(owner);
        String pkg=start.entry.packageName();
        return new BackgroundTaskTarget(owner,pkg,"owner_automatic_target_selection.v1",pkg,
                Collections.singleton(pkg),true,start.nativeGoal,start.entry.choice.profileTarget,start);
    }
    boolean webHelper(){return WEB_HELPER.equals(route);}
    void requireOwner(String owner){
        if(owner==null||!ownerSha256.equals(FixedIntentTarget.payloadSha256(owner)))
            throw new IllegalArgumentException("执行目标与原始任务不一致");
        if(nativeGoal!=null)nativeGoal.requireBinding(owner,packageName);
    }
    java.util.Map<String,Object> evidence(){
        java.util.Map<String,Object> value=new java.util.LinkedHashMap<String,Object>();
        value.put("schema","hepta.explicit-task-target.v1");value.put("target_sha256",targetSha256);
        value.put("owner_sha256",ownerSha256);value.put("route",route);value.put("recognition",recognition);
        value.put("explicit_initial_selection",explicitSelection);
        value.put("original_ui_initial_package",originalInitialPackage);value.put("original_ui_allowed_packages",originalPackages);
        value.put("effective_initial_package",packageName);
        value.put("effective_allowed_packages",Collections.unmodifiableList(new ArrayList<String>(effectivePackages)));
        value.put("native_goal",nativeGoal==null?null:nativeGoal.evidence());
        if(profileTarget!=null)value.put("profile_target",profileTarget.evidence());
        if(automaticStart!=null)value.put("automatic_target_resolution",automaticStart.evidence());
        value.put("owner_rewritten",false);value.put("package_from_model_or_screen",false);
        value.put("grants_tool_authority",false);value.put("business_verified",false);
        return Collections.unmodifiableMap(value);
    }
    private static void field(StringBuilder out,String value){
        out.append(value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length).append(':').append(value).append('\n');
    }
    static BackgroundTaskTarget resolve(String owner,String initial,Set<String> selected){
        WebFlightGoal flight=WebFlightGoal.parse(owner);
        WebShoppingGoal shopping=WebShoppingGoal.parse(owner);
        NotesOwnerIntent.Result note=NotesOwnerIntent.parse(owner);
        int matches=(flight==null?0:1)+(shopping==null?0:1)+(note.supported?1:0);
        if(matches==0)return null; // Other tasks keep the explicitly chosen initial app and range.
        if(matches!=1)throw new IllegalArgumentException("任务目标不唯一，请一次只描述一个任务");
        if(selected==null||selected.isEmpty()||selected.size()>6||initial==null||!selected.contains(initial))
            throw new IllegalArgumentException("请先选择后台可操作的应用范围");
        for(String value:selected)if(value==null||!value.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+"))
            throw new IllegalArgumentException("后台应用范围无效，请重新选择");
        String target=note.supported?FixedIntentTools.forAction(FixedIntentTools.NOTES_CREATE).packageName:HELPER;
        if(!selected.contains(target))throw new IllegalArgumentException(note.supported
                ?"请在后台应用范围中选择备忘录":"请在后台应用范围中选择官网查询工具");
        String form=note.supported?note.recognition:flight!=null?flight.recognition:shopping.recognition;
        return new BackgroundTaskTarget(owner,target,form,initial,selected);
    }
}
