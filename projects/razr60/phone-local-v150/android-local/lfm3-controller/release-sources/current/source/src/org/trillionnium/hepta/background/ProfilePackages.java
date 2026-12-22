package org.trillionnium.hepta.background;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.SystemClock;
import android.os.UserHandle;
import android.os.UserManager;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Root broker's read-only per-user PM adapter. No user creation, policy changes or app data reads. */
final class ProfilePackages {
    static final class Readback {
        final ProfileInstallation target;
        final ProfileTaskPolicy.Activity activity;
        final boolean running,unlocked,quiet,suspended;
        Readback(ProfileInstallation target,ProfileTaskPolicy.Activity activity,boolean running,boolean unlocked,
                 boolean quiet,boolean suspended){this.target=target;this.activity=activity;this.running=running;
            this.unlocked=unlocked;this.quiet=quiet;this.suspended=suspended;}
    }
    private final Context shell;
    private final UserManager users;
    private final Map<String,CachedApk> hashedApks=new java.util.HashMap<String,CachedApk>();
    private static final class CachedApk {
        final String stat,digest;
        CachedApk(String stat,String digest){this.stat=stat;this.digest=digest;}
    }
    ProfilePackages(Context shell)throws Exception{
        need(android.os.Process.myUid()==0,"PROFILE_ROOT_BROKER_REQUIRED");
        need(android.os.Build.VERSION.SDK_INT==36,"PROFILE_PLATFORM_VERSION_UNSUPPORTED");
        this.shell=shell;users=(UserManager)shell.getSystemService(Context.USER_SERVICE);
        need(users!=null,"PROFILE_USER_SERVICE_UNAVAILABLE");
    }
    List<Integer> selectableUsers()throws Exception{
        requireParentCurrent();
        Object raw=UserManager.class.getMethod("getProfiles",int.class).invoke(users,0);
        need(raw instanceof List&&((List<?>)raw).size()<=16,"PROFILE_CATALOGUE_INCOMPLETE");
        Set<Integer> unique=new TreeSet<Integer>();List<Integer> result=new ArrayList<Integer>();
        for(Object info:(List<?>)raw){
            need(info!=null,"PROFILE_CATALOGUE_INCOMPLETE");int id=integer(info,"id");
            need(id>=0&&unique.add(id),"PROFILE_CATALOGUE_DUPLICATE");
            Object managed=info.getClass().getMethod("isManagedProfile").invoke(info);
            need(managed instanceof Boolean,"PROFILE_USER_TYPE_UNKNOWN");
            if(Boolean.TRUE.equals(managed))result.add(id);
        }
        need(unique.contains(0),"PROFILE_PARENT_MISSING");return result;
    }
    Readback read(int userId,String packageName,boolean requireReady,long deadline)throws Exception{
        need(ProfileTarget.supportsPackage(packageName),"PROFILE_PACKAGE_NOT_SUPPORTED");
        return readInstallation(userId,packageName,null,requireReady,deadline);
    }
    private Readback readInstallation(int userId,String packageName,String explicitComponent,boolean requireReady,long deadline)throws Exception{
        return readInstallation(userId,packageName,explicitComponent,requireReady,deadline,false);
    }
    /** Fixed read-only transit component. This is not a LAUNCHER resolution and
     * never becomes a catalogue choice or a dispatched target. */
    Readback readContactsComponent(long deadline,boolean ready)throws Exception{
        return readInstallation(10,ContactsReadOnlyComponent.PACKAGE,ContactsReadOnlyComponent.COMPONENT,ready,deadline,true);
    }
    ContactsReadOnlyPlan contactsPlan(ExplicitProfileTarget selected,long deadline)throws Exception{
        need(ContactsReadOnlyPlan.applies(selected),"CONTACTS_PLAN_SELECTED_TARGET");
        Readback a=readExplicit(selected,true,deadline),b=readContactsComponent(deadline,true);
        need(a.activity.targetActivity==null&&b.activity.targetActivity==null,"CONTACTS_PLAN_ALIAS_UNSUPPORTED");
        ContactsReadOnlyPlan result=new ContactsReadOnlyPlan(selected,(ContactsReadOnlyComponent)b.target);
        requireContactsPlan(result,true,deadline);return result;
    }
    void requireContactsPlan(ContactsReadOnlyPlan plan,boolean ready,long deadline)throws Exception{
        need(plan!=null,"CONTACTS_PLAN_MISSING");Readback a=readExplicit(plan.selected,ready,deadline);
        Readback b=readContactsComponent(deadline,ready);
        need(plan.logical.same(b.target)&&a.activity.targetActivity==null&&b.activity.targetActivity==null,
                "CONTACTS_PLAN_INSTALLATION_CHANGED");
    }
    private Readback readInstallation(int userId,String packageName,String explicitComponent,boolean requireReady,
            long deadline,boolean declaredComponent)throws Exception{
        boolean explicit=explicitComponent!=null;
        need(!declaredComponent||userId==10&&ContactsReadOnlyComponent.PACKAGE.equals(packageName)
                &&ContactsReadOnlyComponent.COMPONENT.equals(explicitComponent),"CONTACTS_COMPONENT_DOMAIN");
        need(explicit?userId==10&&ExplicitProfileTarget.acceptsNewPackage(packageName):ProfileTarget.supportsPackage(packageName),
                "PROFILE_PACKAGE_NOT_SUPPORTED");
        checkTime(deadline);requireParentCurrent();
        ProfileIdentity identity=identity(userId);
        UserHandle handle=handle(userId);
        boolean running=userState("isUserRunning",handle),unlocked=userState("isUserUnlocked",handle),quiet=users.isQuietModeEnabled(handle);
        if(requireReady)need(running&&unlocked&&!quiet,"PROFILE_NOT_RUNNING_UNLOCKED");
        Context userContext=(Context)Context.class.getMethod("createContextAsUser",UserHandle.class,int.class)
                .invoke(shell,handle,0);
        Object contextUser=Context.class.getMethod("getUserId").invoke(userContext);
        need(contextUser instanceof Integer&&((Integer)contextUser)==userId,"PROFILE_CONTEXT_USER_MISMATCH");
        PackageManager pm=userContext.getPackageManager();
        PackageInfo before=pm.getPackageInfo(packageName,PackageManager.GET_SIGNING_CERTIFICATES);
        ApplicationInfo app=before.applicationInfo;
        need(app!=null&&packageName.equals(before.packageName)&&packageName.equals(app.packageName)
                &&app.uid>0&&app.uid/100000==userId&&(app.flags&ApplicationInfo.FLAG_INSTALLED)!=0,
                "PROFILE_INSTALLATION_NOT_PRESENT");
        if(explicit)need(explicitSoleUid(pm,app.uid,packageName),"EXPLICIT_SHARED_UID_UNSUPPORTED");
        boolean suspended=pm.isPackageSuspended(packageName);
        if(requireReady)need(app.enabled&&!suspended&&!pm.isInstantApp(packageName),"PROFILE_PACKAGE_UNAVAILABLE");
        Intent launcher=declaredComponent?new Intent().setComponent(ComponentName.unflattenFromString(explicitComponent))
                :explicit?explicitLauncher(pm,packageName,explicitComponent):pm.getLaunchIntentForPackage(packageName);
        need(launcher!=null&&launcher.getComponent()!=null
                &&packageName.equals(launcher.getComponent().getPackageName()),"PROFILE_LAUNCHER_UNAVAILABLE");
        ComponentName launcherComponent=launcher.getComponent();
        Intent home=ProfileTarget.XIAOMI.equals(packageName)?BackgroundTaskOrganizer.nativeHome(userContext,launcher):null;
        if(ProfileTarget.XIAOMI.equals(packageName))need(home!=null,"PROFILE_NATIVE_HOME_UNAVAILABLE");
        ComponentName component=home==null?launcherComponent:home.getComponent();
        int forbidden=activityForbiddenMask();
        ProfileTaskPolicy.Activity facts=readLaunchActivity(pm,component,app,forbidden,explicit);
        Map<String,String> paths=paths(app);Map<String,String> hashes=new TreeMap<String,String>();
        for(Map.Entry<String,String> row:paths.entrySet()){checkTime(deadline);hashes.put(row.getKey(),hashApk(row.getValue(),deadline));}
        Set<String> signers=signers(before);
        PackageInfo after=pm.getPackageInfo(packageName,PackageManager.GET_SIGNING_CERTIFICATES);
        need(after.applicationInfo!=null&&after.applicationInfo.uid==app.uid&&after.getLongVersionCode()==before.getLongVersionCode()
                &&after.lastUpdateTime==before.lastUpdateTime&&after.firstInstallTime==before.firstInstallTime
                &&paths.equals(paths(after.applicationInfo))&&signers.equals(signers(after))
                &&after.applicationInfo.enabled==app.enabled&&pm.isPackageSuspended(packageName)==suspended,
                "PROFILE_INSTALLATION_CHANGED_DURING_READ");
        ProfileIdentity finalIdentity=identity(userId);
        need(identity.same(finalIdentity)&&running==userState("isUserRunning",handle)&&unlocked==userState("isUserUnlocked",handle)
                &&quiet==users.isQuietModeEnabled(handle),"PROFILE_STATE_CHANGED_DURING_READ");
        if(ProfileTarget.NOTES.equals(packageName))need(identity.userId==10&&identity.serial==10
                &&hashes.size()==1&&ProfileNotesTarget.BASE_APK_SHA256.equals(hashes.get("base")),
                "PROFILE_NOTES_INSTALLATION_UNSUPPORTED");
        ProfileInstallation actual=declaredComponent?new ContactsReadOnlyComponent(identity,app.uid,before.getLongVersionCode(),hashes,signers)
                :explicit?new ExplicitProfileTarget(identity,app.uid,packageName,
                component.getPackageName()+"/"+component.getClassName(),before.getLongVersionCode(),hashes,signers)
                :new ProfileTarget(identity,app.uid,packageName,
                component.getPackageName()+"/"+component.getClassName(),before.getLongVersionCode(),hashes,signers);
        if(requireReady){if(declaredComponent){facts.requireIdentity(actual);facts.requirePublicCapability(true);}
            else facts.requireEligible(actual);}
        Intent finalLauncher=declaredComponent?new Intent().setComponent(ComponentName.unflattenFromString(explicitComponent))
                :explicit?explicitLauncher(pm,packageName,explicitComponent):pm.getLaunchIntentForPackage(packageName);
        need(finalLauncher!=null&&launcherComponent.equals(finalLauncher.getComponent()),"PROFILE_LAUNCHER_CHANGED_DURING_READ");
        if(ProfileTarget.XIAOMI.equals(packageName)){
            Intent finalHome=BackgroundTaskOrganizer.nativeHome(userContext,finalLauncher);
            need(finalHome!=null&&component.equals(finalHome.getComponent()),"PROFILE_NATIVE_HOME_CHANGED_DURING_READ");
        }
        ProfileTaskPolicy.Activity finalFacts=readLaunchActivity(pm,component,after.applicationInfo,forbidden,explicit);
        need(facts.same(finalFacts),"PROFILE_ACTIVITY_CHANGED_DURING_READ");
        if(explicit)need(explicitSoleUid(pm,app.uid,packageName),"EXPLICIT_UID_PACKAGES_CHANGED_DURING_READ");
        checkTime(deadline);return new Readback(actual,facts,running,unlocked,quiet,suspended);
    }
    private static int activityForbiddenMask()throws Exception{
        int forbidden=0;
        for(String name:new String[]{"FLAG_ALLOW_TASK_REPARENTING","FLAG_RELINQUISH_TASK_IDENTITY","FLAG_SHOW_FOR_ALL_USERS"}){
            int bit=ActivityInfo.class.getField(name).getInt(null);
            need(bit>0&&(bit&(bit-1))==0&&(forbidden&bit)==0,"PROFILE_ACTIVITY_FLAGS_UNAVAILABLE");forbidden|=bit;
        }
        return forbidden;
    }
    static ProfileTaskPolicy.Activity activityFacts(ActivityInfo info,int forbidden)throws Exception{
        need(info!=null&&info.applicationInfo!=null,"PROFILE_ACTIVITY_INFO_MISSING");
        return new ProfileTaskPolicy.Activity(info.packageName,info.packageName+"/"+info.name,
                info.applicationInfo.uid,info.launchMode,info.documentLaunchMode,info.flags,forbidden,
                info.enabled,info.applicationInfo.enabled,info.exported,info.targetActivity,info.permission,
                info.applicationInfo.sourceDir,info.taskAffinity);
    }
    private static void requireActivityInstallation(ActivityInfo info,ComponentName component,ApplicationInfo app)throws Exception{
        need(info!=null&&info.applicationInfo!=null&&app!=null
                &&component.getPackageName().equals(info.packageName)&&component.getClassName().equals(info.name)
                &&app.packageName.equals(info.packageName)&&app.packageName.equals(info.applicationInfo.packageName)
                &&info.applicationInfo.uid==app.uid&&info.applicationInfo.enabled==app.enabled
                &&paths(app).equals(paths(info.applicationInfo)),"PROFILE_ACTIVITY_UID_MISMATCH");
    }
    /** The alias is the only launch entry. A real target is read solely to bind
     * the two ActivityInfo identities across the existing APK/signature bracket. */
    static ProfileTaskPolicy.Activity readLaunchActivity(PackageManager pm,ComponentName component,
            ApplicationInfo app,int forbidden,boolean explicit)throws Exception{
        ActivityInfo entry=pm.getActivityInfo(component,0);requireActivityInstallation(entry,component,app);
        ProfileTaskPolicy.Activity facts=activityFacts(entry,forbidden);
        if(entry.targetActivity==null)return facts;
        need(explicit&&entry.targetActivity.matches("[A-Za-z_$][A-Za-z0-9_.$]*"),"PROFILE_ALIAS_DOMAIN_OR_CLASS");
        ComponentName real=new ComponentName(entry.packageName,entry.targetActivity);
        ActivityInfo target=pm.getActivityInfo(real,0);requireActivityInstallation(target,real,app);
        return ProfileTaskPolicy.Activity.bindAlias(facts,activityFacts(target,forbidden));
    }
    private static boolean explicitSoleUid(PackageManager pm,int uid,String pkg){
        String[] names=pm.getPackagesForUid(uid);return names!=null&&names.length==1&&pkg.equals(names[0]);
    }
    private static Intent explicitLauncher(PackageManager pm,String pkg,String component)throws Exception{
        ComponentName selected=ComponentName.unflattenFromString(component);
        need(selected!=null&&pkg.equals(selected.getPackageName()),"EXPLICIT_LAUNCHER_COMPONENT");
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
        List<android.content.pm.ResolveInfo> rows=pm.queryIntentActivities(query,0);
        need(rows!=null&&rows.size()<=32,"EXPLICIT_LAUNCHER_QUERY_BOUND");int matches=0;
        for(android.content.pm.ResolveInfo row:rows){ActivityInfo a=row==null?null:row.activityInfo;
            need(a!=null&&a.applicationInfo!=null,"EXPLICIT_LAUNCHER_QUERY_INCOMPLETE");
            if(pkg.equals(a.packageName)&&selected.getClassName().equals(a.name))matches++;
        }
        need(matches==1,"EXPLICIT_LAUNCHER_NOT_UNIQUE");return query.setComponent(selected);
    }
    Readback readExplicit(ExplicitProfileTarget expected,boolean ready,long deadline)throws Exception{
        need(expected!=null,"EXPLICIT_TARGET_MISSING");
        Readback actual=readInstallation(expected.profile.userId,expected.packageName,expected.component,ready,deadline);
        need(expected.same(actual.target),"EXPLICIT_INSTALLATION_IDENTITY_CHANGED");return actual;
    }
    Readback resolveExplicit(ExplicitProfileChoice choice,long deadline)throws Exception{
        need(choice!=null,"EXPLICIT_CHOICE_MISSING");
        boolean found=false;for(ExplicitProfileChoice row:explicitChoices(deadline))if(row.wire().equals(choice.wire()))found=true;
        need(found,"EXPLICIT_CHOICE_NO_LONGER_CURRENT");
        Readback actual=readInstallation(choice.profile.userId,choice.packageName,choice.component,true,deadline);
        need(actual.target instanceof ExplicitProfileTarget,"EXPLICIT_TARGET_DOMAIN");choice.requireTarget((ExplicitProfileTarget)actual.target);
        found=false;for(ExplicitProfileChoice row:explicitChoices(deadline))if(row.wire().equals(choice.wire()))found=true;
        need(found,"EXPLICIT_CHOICE_CHANGED_DURING_RESOLUTION");return actual;
    }
    List<ExplicitProfileChoice> explicitChoices(long deadline)throws Exception{
        checkTime(deadline);requireParentCurrent();List<ExplicitProfileChoice> result=new ArrayList<ExplicitProfileChoice>();
        List<Integer> profiles=selectableUsers();if(!profiles.contains(10))return java.util.Collections.unmodifiableList(result);
        ProfileIdentity profile=identity(10);UserHandle handle=handle(10);
        need(userState("isUserRunning",handle)&&userState("isUserUnlocked",handle)&&!users.isQuietModeEnabled(handle),"PROFILE_NOT_RUNNING_UNLOCKED");
        Context userContext=(Context)Context.class.getMethod("createContextAsUser",UserHandle.class,int.class).invoke(shell,handle,0);
        need(Integer.valueOf(10).equals(Context.class.getMethod("getUserId").invoke(userContext)),"PROFILE_CONTEXT_USER_MISMATCH");
        PackageManager pm=userContext.getPackageManager();
        List<android.content.pm.ResolveInfo> rows=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        need(rows!=null&&rows.size()<=ExplicitProfileChoice.MAX_CHOICES,"EXPLICIT_CATALOGUE_BOUND");
        Set<String> homePackages=new TreeSet<String>();
        List<android.content.pm.ResolveInfo> homes=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0);
        need(homes!=null&&homes.size()<=32,"EXPLICIT_HOME_QUERY_INCOMPLETE");
        for(android.content.pm.ResolveInfo row:homes){need(row!=null&&row.activityInfo!=null,"EXPLICIT_HOME_QUERY_INCOMPLETE");homePackages.add(row.activityInfo.packageName);}
        Map<String,ExplicitProfileChoice> choices=new TreeMap<String,ExplicitProfileChoice>();
        for(android.content.pm.ResolveInfo row:rows){
            checkTime(deadline);ActivityInfo a=row==null?null:row.activityInfo;
            need(a!=null&&a.applicationInfo!=null&&a.packageName!=null&&a.name!=null,"EXPLICIT_CATALOGUE_INCOMPLETE");
            if(!ExplicitProfileTarget.acceptsNewPackage(a.packageName)||homePackages.contains(a.packageName)
                    ||"org.trillionnium.owneropen".equals(a.packageName)||"org.hepta.directarm64".equals(a.packageName)
                    ||"com.android.systemui".equals(a.packageName))continue;
            if(!a.enabled||!a.applicationInfo.enabled||!a.exported
                    ||a.permission!=null&&!a.permission.isEmpty()||pm.isPackageSuspended(a.packageName)||pm.isInstantApp(a.packageName))continue;
            PackageInfo pkg=pm.getPackageInfo(a.packageName,0);
            need(pkg.applicationInfo!=null&&pkg.applicationInfo.uid==a.applicationInfo.uid
                    &&a.applicationInfo.uid/100000==10&&(pkg.applicationInfo.flags&ApplicationInfo.FLAG_INSTALLED)!=0,"EXPLICIT_CATALOGUE_UID_CHANGED");
            if(!explicitSoleUid(pm,a.applicationInfo.uid,a.packageName))continue;
            if(a.targetActivity!=null){
                int mask=activityForbiddenMask();
                ProfileTaskPolicy.Activity alias=readLaunchActivity(pm,new ComponentName(a.packageName,a.name),
                        pkg.applicationInfo,mask,true);
                need(alias.sameDeclared(activityFacts(a,mask)),"EXPLICIT_CATALOGUE_ALIAS_CHANGED");
                // Unsupported launch behavior is a catalogue exclusion; an
                // inconsistent PM/APK identity above remains a census refusal.
                try{alias.requirePublicCapability(true);}catch(ProfileTaskPolicy.Refusal unsupported){continue;}
            }
            String label=String.valueOf(row.loadLabel(pm));
            if(label.isEmpty()||label.length()>200||label.matches("(?s).*[\\p{Cntrl}].*"))label=a.packageName;
            ExplicitProfileChoice choice=new ExplicitProfileChoice(profile,a.applicationInfo.uid,a.packageName,
                    a.packageName+"/"+a.name,pkg.getLongVersionCode(),label);
            need(choices.put(choice.component,choice)==null,"EXPLICIT_CATALOGUE_DUPLICATE_COMPONENT");
        }
        need(profile.same(identity(10))&&userState("isUserRunning",handle)&&userState("isUserUnlocked",handle)
                &&!users.isQuietModeEnabled(handle),"EXPLICIT_CATALOGUE_PROFILE_CHANGED");
        checkTime(deadline);result.addAll(choices.values());return java.util.Collections.unmodifiableList(result);
    }
    Readback readBound(ProfileInstallation expected,boolean ready,long deadline)throws Exception{
        need(expected!=null,"PROFILE_TARGET_MISSING");
        if(expected instanceof ProfileTarget)return read(expected.profile.userId,expected.packageName,ready,deadline);
        need(expected instanceof ExplicitProfileTarget,"PROFILE_TARGET_DOMAIN_INVALID");
        return readExplicit((ExplicitProfileTarget)expected,ready,deadline);
    }
    /** Read-only, explicit target-user SEND component admission. No activity is started here. */
    ProfileNotesTarget notesTarget(ProfileInstallation expected,long deadline)throws Exception{
        ProfileNotesTarget.requireTarget(expected);checkTime(deadline);
        need(expected.same(read(expected.profile.userId,expected.packageName,true,deadline).target),
                "PROFILE_NOTES_INSTALLATION_CHANGED");
        Context context=(Context)Context.class.getMethod("createContextAsUser",UserHandle.class,int.class)
                .invoke(shell,handle(expected.profile.userId),0);
        need(Integer.valueOf(expected.profile.userId).equals(Context.class.getMethod("getUserId").invoke(context)),
                "PROFILE_NOTES_CONTEXT_CHANGED");
        PackageManager pm=context.getPackageManager();
        ComponentName component=new ComponentName(ProfileNotesTarget.PACKAGE,ProfileNotesTarget.CLASS);
        ProfileNotesTarget first=notesComponent(pm,component,expected,deadline);
        need(expected.same(read(expected.profile.userId,expected.packageName,true,deadline).target),
                "PROFILE_NOTES_INSTALLATION_CHANGED");
        ProfileNotesTarget after=notesComponent(pm,component,expected,deadline);
        need(first.same(after),"PROFILE_NOTES_COMPONENT_CHANGED_DURING_READ");checkTime(deadline);return after;
    }
    private static ProfileNotesTarget notesComponent(PackageManager pm,ComponentName component,
            ProfileInstallation expected,long deadline)throws Exception{
        checkTime(deadline);ActivityInfo info=pm.getActivityInfo(component,0);
        need(info!=null&&info.applicationInfo!=null&&ProfileNotesTarget.PACKAGE.equals(info.packageName)
                &&ProfileNotesTarget.CLASS.equals(info.name)&&ProfileNotesTarget.PACKAGE.equals(info.applicationInfo.packageName)
                &&info.applicationInfo.uid==expected.fullUid&&info.targetActivity==null,
                "PROFILE_NOTES_COMPONENT_IDENTITY_INVALID");
        for(String name:new String[]{"FLAG_ALLOW_TASK_REPARENTING","FLAG_RELINQUISH_TASK_IDENTITY","FLAG_SHOW_FOR_ALL_USERS","FLAG_NO_HISTORY"}){
            int flag=ActivityInfo.class.getField(name).getInt(null);
            need(flag>0&&(flag&(flag-1))==0&&(info.flags&flag)==0,"PROFILE_NOTES_COMPONENT_FLAGS_UNSUPPORTED");
        }
        Intent query=new Intent(Intent.ACTION_SEND).setPackage(expected.packageName).setType("text/plain");
        int matched=0;
        for(android.content.pm.ResolveInfo row:pm.queryIntentActivities(query,PackageManager.MATCH_DEFAULT_ONLY)){
            ActivityInfo a=row==null?null:row.activityInfo;
            if(a!=null&&ProfileNotesTarget.PACKAGE.equals(a.packageName)&&ProfileNotesTarget.CLASS.equals(a.name)){
                need(a.applicationInfo!=null&&a.applicationInfo.uid==expected.fullUid&&a.enabled&&a.exported,
                        "PROFILE_NOTES_FILTER_IDENTITY_INVALID");matched++;
            }
        }
        checkTime(deadline);return new ProfileNotesTarget(expected,String.valueOf(pm.getApplicationLabel(info.applicationInfo)),
                info.taskAffinity,info.launchMode,info.documentLaunchMode,info.flags,info.enabled,info.exported,
                info.applicationInfo.enabled,matched==1,info.permission);
    }
    /** No caller-provided action/extras. The actual target-user PM read binds this component. */
    static Intent launchIntent(ProfileInstallation target)throws Exception{
        need(target!=null&&(target instanceof ProfileTarget&&ProfileTarget.supportsPackage(target.packageName)
                ||target instanceof ExplicitProfileTarget&&ExplicitProfileTarget.acceptsNewPackage(target.packageName)),"PROFILE_PACKAGE_NOT_SUPPORTED");
        ComponentName component=ComponentName.unflattenFromString(target.component);
        need(component!=null,"PROFILE_LAUNCHER_UNAVAILABLE");
        boolean home=ProfileTarget.XIAOMI.equals(target.packageName);
        if(home)need(BackgroundOwnedSingleTask.COMPONENT.equals(target.component),"PROFILE_NATIVE_HOME_COMPONENT_INVALID");
        Intent intent=new Intent(home?BackgroundOwnedSingleTask.ACTION:Intent.ACTION_MAIN)
                .setComponent(component).setPackage(target.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        if(!home)intent.addCategory(Intent.CATEGORY_LAUNCHER);
        return intent;
    }
    ProfilePermissionTransient.Authority permissionController(int userId,long deadline)throws Exception{
        checkTime(deadline);requireParentCurrent();ProfileIdentity profile=identity(userId);
        Context context=(Context)Context.class.getMethod("createContextAsUser",UserHandle.class,int.class)
                .invoke(shell,handle(userId),0);
        need(Integer.valueOf(userId).equals(Context.class.getMethod("getUserId").invoke(context)),
                "PROFILE_PERMISSION_CONTEXT_USER_MISMATCH");
        PackageManager pm=context.getPackageManager();
        String configured=(String)PackageManager.class.getMethod("getPermissionControllerPackageName").invoke(pm);
        need(ProfilePermissionTransient.PACKAGE.equals(configured),"PROFILE_PERMISSION_SYSTEM_PACKAGE_MISMATCH");
        PackageInfo before=pm.getPackageInfo(configured,PackageManager.GET_SIGNING_CERTIFICATES);
        ApplicationInfo app=before.applicationInfo;
        need(app!=null&&configured.equals(before.packageName)&&configured.equals(app.packageName)
                &&app.uid/100000==userId,"PROFILE_PERMISSION_PACKAGE_USER_MISMATCH");
        Map<String,String> apkPaths=paths(app);
        need(apkPaths.equals(java.util.Collections.singletonMap("base",ProfilePermissionTransient.APK)),
                "PROFILE_PERMISSION_APK_SET_CHANGED");
        int bit=ApplicationInfo.class.getField("PRIVATE_FLAG_PRIVILEGED").getInt(null);
        need(bit>0&&(bit&(bit-1))==0,"PROFILE_PERMISSION_PRIVILEGED_FLAG_UNKNOWN");
        int privateFlags=ApplicationInfo.class.getField("privateFlags").getInt(app);
        ComponentName component=ComponentName.unflattenFromString(ProfilePermissionTransient.COMPONENT);
        ActivityInfo activity=pm.getActivityInfo(component,0);
        need(activity!=null&&activity.applicationInfo!=null&&configured.equals(activity.packageName)
                &&component.getClassName().equals(activity.name)&&activity.applicationInfo.uid==app.uid
                &&Objects.equals(activity.applicationInfo.sourceDir,app.sourceDir),"PROFILE_PERMISSION_ACTIVITY_PM_MISMATCH");
        Set<String> certificates=signers(before);need(certificates.size()==1,"PROFILE_PERMISSION_SIGNER_SET_CHANGED");
        boolean available=app.enabled&&activity.enabled&&!pm.isPackageSuspended(configured)&&!pm.isInstantApp(configured);
        ProfilePermissionTransient.Authority authority=new ProfilePermissionTransient.Authority(userId,app.uid,configured,
                app.sourceDir,hashApk(app.sourceDir,deadline),certificates.iterator().next(),before.getLongVersionCode(),
                (app.flags&ApplicationInfo.FLAG_SYSTEM)!=0,(privateFlags&bit)!=0,
                (app.flags&ApplicationInfo.FLAG_INSTALLED)!=0,available);
        PackageInfo after=pm.getPackageInfo(configured,PackageManager.GET_SIGNING_CERTIFICATES);
        ActivityInfo afterActivity=pm.getActivityInfo(component,0);
        need(after.applicationInfo!=null&&afterActivity.applicationInfo!=null
                &&after.applicationInfo.uid==app.uid&&after.applicationInfo.flags==app.flags
                &&ApplicationInfo.class.getField("privateFlags").getInt(after.applicationInfo)==privateFlags
                &&after.applicationInfo.enabled==app.enabled&&after.getLongVersionCode()==before.getLongVersionCode()
                &&after.lastUpdateTime==before.lastUpdateTime&&after.firstInstallTime==before.firstInstallTime
                &&paths(after.applicationInfo).equals(apkPaths)&&signers(after).equals(certificates)
                &&afterActivity.enabled==activity.enabled&&Objects.equals(afterActivity.name,activity.name)
                &&Objects.equals(afterActivity.packageName,activity.packageName)&&afterActivity.applicationInfo.uid==app.uid
                &&Objects.equals(afterActivity.applicationInfo.sourceDir,app.sourceDir)
                &&configured.equals(PackageManager.class.getMethod("getPermissionControllerPackageName").invoke(pm))
                &&!pm.isPackageSuspended(configured)&&!pm.isInstantApp(configured)&&profile.same(identity(userId)),
                "PROFILE_PERMISSION_SYSTEM_IDENTITY_CHANGED_DURING_READ");
        checkTime(deadline);return authority;
    }
    ProfileIdentity identity(int userId)throws Exception{
        need(userId>0,"PROFILE_USER_ZERO_FORBIDDEN");
        Object info=UserManager.class.getMethod("getUserInfo",int.class).invoke(users,userId);
        need(info!=null&&integer(info,"id")==userId,"PROFILE_USER_MISSING");
        need(Boolean.TRUE.equals(info.getClass().getMethod("isManagedProfile").invoke(info))
                &&Boolean.TRUE.equals(info.getClass().getMethod("isEnabled").invoke(info))
                &&!bool(info,"partial")&&!bool(info,"preCreated"),"PROFILE_USER_NOT_ELIGIBLE");
        Object parent=UserManager.class.getMethod("getProfileParent",int.class).invoke(users,userId);
        need(parent!=null&&integer(parent,"id")==0,"PROFILE_PARENT_MISMATCH");
        Object type=info.getClass().getField("userType").get(info);
        need(type instanceof String,"PROFILE_TYPE_UNKNOWN");
        long serial=users.getSerialNumberForUser(handle(userId));
        return new ProfileIdentity(userId,serial,integer(parent,"id"),(String)type);
    }
    private void requireParentCurrent()throws Exception{
        Object current=ActivityManager.class.getMethod("getCurrentUser").invoke(null);
        need(current instanceof Integer&&((Integer)current)==0,"PROFILE_PARENT_NOT_CURRENT");
    }
    private static Map<String,String> paths(ApplicationInfo app)throws Exception{
        need(app!=null,"PROFILE_APK_PATHS_UNKNOWN");Map<String,String> result=new TreeMap<String,String>();
        addPath(result,"base",app.sourceDir);
        String[] sources=app.splitSourceDirs;
        Object rawNames=ApplicationInfo.class.getField("splitNames").get(app);
        need(rawNames==null||rawNames instanceof String[],"PROFILE_SPLIT_SET_INCOMPLETE");
        String[] names=(String[])rawNames;
        need((sources==null)==(names==null),"PROFILE_SPLIT_SET_INCOMPLETE");
        if(sources!=null){
            need(sources.length==names.length&&sources.length<=31,"PROFILE_SPLIT_SET_INCOMPLETE");
            for(int i=0;i<sources.length;i++){
                need(names[i]!=null&&names[i].matches("[A-Za-z0-9_.-]{1,128}"),"PROFILE_SPLIT_NAME_INVALID");
                addPath(result,"split:"+names[i],sources[i]);
            }
        }
        need(new java.util.HashSet<String>(result.values()).size()==result.size(),"PROFILE_APK_PATH_DUPLICATE");
        return result;
    }
    private static void addPath(Map<String,String> result,String key,String value)throws IOException{
        need(value!=null&&value.startsWith("/")&&value.endsWith(".apk")&&value.indexOf('\0')<0
                &&value.length()<=4096&&result.put(key,value)==null,"PROFILE_APK_PATH_INVALID");
    }
    private static Set<String> signers(PackageInfo info)throws Exception{
        need(info.signingInfo!=null,"PROFILE_SIGNING_INFO_UNKNOWN");
        Signature[] actual=info.signingInfo.getApkContentsSigners();
        need(actual!=null&&actual.length>0&&actual.length<=4,"PROFILE_SIGNERS_UNKNOWN");
        Set<String> result=new TreeSet<String>();
        for(Signature signature:actual)need(signature!=null&&result.add(ProfileIdentity.sha(signature.toByteArray())),
                "PROFILE_SIGNER_DUPLICATE");
        return result;
    }
    private synchronized String hashApk(String path,long deadline)throws Exception{
        StructStat before=Os.lstat(path);
        need(OsConstants.S_ISREG(before.st_mode)&&before.st_size>0&&before.st_size<=2147483648L,
                "PROFILE_APK_FILE_INVALID");
        String stat=statKey(before);CachedApk cached=hashedApks.get(path);
        // Reuse a digest only for the same kernel file identity, including nanosecond ctime/mtime.
        // PM user/UID/version/signers/enabled/suspended and the entire split set are still re-read.
        if(cached!=null&&cached.stat.equals(stat)){
            try(FileInputStream in=new FileInputStream(path)){
                need(sameStat(before,Os.fstat(in.getFD()))&&sameStat(before,Os.lstat(path)),
                        "PROFILE_APK_CACHE_IDENTITY_CHANGED");
            }
            checkTime(deadline);return cached.digest;
        }
        MessageDigest digest=MessageDigest.getInstance("SHA-256");long total=0;
        try(FileInputStream in=new FileInputStream(path)){
            need(sameStat(before,Os.fstat(in.getFD())),"PROFILE_APK_OPEN_CHANGED");
            byte[] buffer=new byte[65536];int count;
            while((count=in.read(buffer))!=-1){
                checkTime(deadline);total+=count;need(total<=before.st_size,"PROFILE_APK_SIZE_CHANGED");digest.update(buffer,0,count);
            }
            need(total==before.st_size&&sameStat(before,Os.fstat(in.getFD()))&&sameStat(before,Os.lstat(path)),
                    "PROFILE_APK_CHANGED_DURING_READ");
        }
        StringBuilder value=new StringBuilder(64);
        for(byte part:digest.digest())value.append(String.format(java.util.Locale.ROOT,"%02x",part&255));
        String result=value.toString();hashedApks.put(path,new CachedApk(stat,result));return result;
    }
    private static boolean sameStat(StructStat a,StructStat b)throws Exception{return statKey(a).equals(statKey(b));}
    private static String statKey(StructStat s)throws Exception{
        return s.st_dev+":"+s.st_ino+":"+s.st_mode+":"+s.st_uid+":"+s.st_gid+":"+s.st_size
                +":"+timespec(s,"st_mtim")+":"+timespec(s,"st_ctim");
    }
    private static String timespec(StructStat s,String name)throws Exception{
        Object value=StructStat.class.getField(name).get(s);need(value!=null,"PROFILE_APK_NANO_STAT_UNAVAILABLE");
        Object sec=value.getClass().getField("tv_sec").get(value),nano=value.getClass().getField("tv_nsec").get(value);
        need(sec instanceof Long&&nano instanceof Long&&(Long)nano>=0&&(Long)nano<1000000000L,
                "PROFILE_APK_NANO_STAT_UNAVAILABLE");
        return sec+":"+nano;
    }
    private static UserHandle handle(int id)throws Exception{
        return (UserHandle)UserHandle.class.getMethod("of",int.class).invoke(null,id);
    }
    private boolean userState(String method,UserHandle handle)throws Exception{
        Object value=UserManager.class.getMethod(method,UserHandle.class).invoke(users,handle);
        need(value instanceof Boolean,"PROFILE_USER_STATE_UNKNOWN");return (Boolean)value;
    }
    private static void checkTime(long deadline)throws IOException{
        if(deadline<=SystemClock.elapsedRealtime())throw new IOException("PROFILE_READ_DEADLINE");
    }
    private static void need(boolean v,String reason)throws IOException{if(!v)throw new IOException(reason);}
    private static int integer(Object o,String name)throws Exception{
        Object v=o.getClass().getField(name).get(o);need(v instanceof Integer,"PROFILE_USER_FIELD_INVALID");return (Integer)v;
    }
    private static boolean bool(Object o,String name)throws Exception{
        Object v=o.getClass().getField(name).get(o);need(v instanceof Boolean,"PROFILE_USER_FIELD_INVALID");return (Boolean)v;
    }
}
