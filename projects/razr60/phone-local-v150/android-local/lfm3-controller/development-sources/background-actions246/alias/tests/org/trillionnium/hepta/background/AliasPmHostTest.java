package org.trillionnium.hepta.background;

import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Actual production PM adapter with explicitly synthetic PM/user/stat services.
 * Saved OEM ActivityInfo values seed four cases; APK bytes/signers are authored
 * fixtures. No Android device, framework launch or real signature claim. */
public final class AliasPmHostTest {
    interface Work {void run()throws Exception;}
    static int checks,sequence;static final List<String> cases=new ArrayList<String>();static Path output;
    static void yes(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static void test(String n,Work w)throws Exception{w.run();cases.add(n);}
    static void reject(String expected,Work w)throws Exception{
        try{w.run();throw new AssertionError("accepted "+expected);}catch(Exception e){
            yes(expected.equals(e.getMessage()),"expected "+expected+" got "+e);
        }
    }
    static String one(String pattern,String value){Matcher m=Pattern.compile(pattern,Pattern.MULTILINE).matcher(value);
        if(!m.find())throw new IllegalArgumentException("fixture field missing: "+pattern);return m.group(1);}
    static final class FakePM extends PackageManager {
        final String pkg,alias,real;final int uid;final Path apk;
        long version=7;int flags,mode=1,document,signingReads,uidReads,aliasReads,realReads;
        boolean entryEnabled=true,entryExported=true,applicationEnabled=true,realEnabled=true,realExported=true;
        boolean duplicate,shared,sharedAfter,helperRows,realChain,realForeignUid,realForeignPackage,realOtherPath,realFlagsMismatch;
        String entryPermission,realPermission,change="";byte[] signer="synthetic-signing-certificate".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        FakePM(String p,String a,String r,int u)throws Exception{pkg=p;alias=a;real=r;uid=u;
            apk=output.resolve("synthetic-"+(++sequence)+".apk");Files.write(apk,("authored APK bytes for "+p).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
        ApplicationInfo app(){ApplicationInfo a=new ApplicationInfo();a.packageName=pkg;a.uid=uid;a.sourceDir=apk.toString();
            a.flags=ApplicationInfo.FLAG_INSTALLED;a.enabled=applicationEnabled;return a;}
        ActivityInfo activity(boolean entry){ActivityInfo a=new ActivityInfo();a.packageName=pkg;a.name=entry?alias:real;
            a.applicationInfo=app();a.targetActivity=entry?real:null;a.taskAffinity=pkg;a.flags=flags;a.launchMode=mode;a.documentLaunchMode=document;
            a.enabled=entry?entryEnabled:realEnabled;a.exported=entry?entryExported:realExported;a.permission=entry?entryPermission:realPermission;
            if(!entry){if(realChain)a.targetActivity=pkg+".SecondAlias";if(realForeignUid)a.applicationInfo.uid++;
                if(realForeignPackage)a.packageName="com.example.foreign";if(realOtherPath)a.applicationInfo.sourceDir=apk.toString()+"-other.apk";
                if(realFlagsMismatch)a.flags^=0x200;}
            return a;
        }
        @Override public ActivityInfo getActivityInfo(ComponentName c,int f)throws NameNotFoundException{
            if(!pkg.equals(c.getPackageName()))throw new NameNotFoundException(c.flattenToString());
            if(alias.equals(c.getClassName())){aliasReads++;ActivityInfo a=activity(true);
                if(aliasReads>=2&&change.equals("mapping"))a.targetActivity=pkg+".DifferentReal";return a;}
            if(real.equals(c.getClassName())||c.getClassName().equals(pkg+".DifferentReal")){realReads++;ActivityInfo a=activity(false);a.name=c.getClassName();
                if(realReads>=2&&change.equals("real_permission"))a.permission="changed.permission";return a;}
            throw new NameNotFoundException(c.flattenToString());
        }
        @Override public PackageInfo getPackageInfo(String p,int f)throws NameNotFoundException{
            if(!pkg.equals(p))throw new NameNotFoundException(p);PackageInfo info=new PackageInfo();info.packageName=pkg;info.applicationInfo=app();info.versionCode=version;
            byte[] cert=signer;
            if((f&GET_SIGNING_CERTIFICATES)!=0&&++signingReads>=2){
                if(change.equals("version"))info.versionCode++;
                if(change.equals("signer"))cert="changed-signer".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                if(change.equals("path"))info.applicationInfo.sourceDir=apk.toString()+"-other.apk";
                if(change.equals("uid"))info.applicationInfo.uid++;
            }
            info.signingInfo=new SigningInfo(new Signature[]{new Signature(cert)});return info;
        }
        @Override public String[] getPackagesForUid(int value){uidReads++;return shared||sharedAfter&&uidReads>=2?
                new String[]{pkg,"com.example.shared"}:new String[]{pkg};}
        @Override public List<ResolveInfo> queryIntentActivities(Intent i,int f){
            if(i.getCategories().contains(Intent.CATEGORY_HOME))return Collections.emptyList();
            ResolveInfo r=new ResolveInfo();r.activityInfo=activity(true);r.label=pkg;
            List<ResolveInfo> rows=new ArrayList<ResolveInfo>();rows.add(r);if(duplicate)rows.add(r);
            if(helperRows&&i.getPackage()==null)for(String p:new String[]{"org.trillionnium.owneropen","org.hepta.directarm64"}){
                ResolveInfo helper=new ResolveInfo();helper.activityInfo=activity(true);helper.activityInfo.packageName=p;
                helper.activityInfo.name=p+".Main";helper.activityInfo.applicationInfo.packageName=p;helper.activityInfo.targetActivity=null;rows.add(helper);}
            return rows;
        }
        @Override public Intent getLaunchIntentForPackage(String p){return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(pkg).setComponent(new ComponentName(pkg,alias));}
        ExplicitProfileTarget target()throws Exception{return new ExplicitProfileTarget(new ProfileIdentity(10,10,0,"android.os.usertype.profile.MANAGED"),
                uid,pkg,pkg+"/"+alias,version,Collections.singletonMap("base",ProfileIdentity.sha(Files.readAllBytes(apk))),
                Collections.singleton(ProfileIdentity.sha(signer)));}
        ProfilePackages service()throws Exception{return new ProfilePackages(new Context(this,new UserManager(),0));}
        ProfilePackages.Readback read()throws Exception{return service().readExplicit(target(),true,5000);}
    }
    static FakePM fresh()throws Exception{return new FakePM("com.example.alias","com.example.alias.PublicLauncher","other.java.namespace.PrivateReal",1010500);}
    static FakePM saved(Path source,Path targets,String pkg)throws Exception{
        String launcher=new String(Files.readAllBytes(source.resolve(pkg+"-launcher.stdout")),java.nio.charset.StandardCharsets.UTF_8);
        String raw=new String(Files.readAllBytes(targets.resolve(pkg+".stdout")),java.nio.charset.StandardCharsets.UTF_8);
        String header=launcher.substring(0,launcher.indexOf("ApplicationInfo:"));
        FakePM p=new FakePM(pkg,one("^\\s*name=(\\S+)$",header),one("\\btargetActivity=(\\S+)",header),
                Integer.parseInt(one("\\buid=([0-9]+)",launcher)));
        p.version=Long.parseLong(one("\\bversionCode=([0-9]+)",launcher));p.flags=(int)Long.parseLong(one("\\bflags=0x([0-9a-f]+)",header),16);
        String mode=one("\\blaunchMode=(\\S+)",header);p.mode=mode.equals("LAUNCH_MULTIPLE")?0:mode.equals("LAUNCH_SINGLE_TOP")?1:99;
        yes(p.real.equals(one("^\\s*name=(\\S+)$",raw.substring(0,raw.indexOf("ApplicationInfo:")))),"saved PM real target join");
        yes(pkg.equals(one("^\\s*packageName=(\\S+)$",raw)),"component package owns real class");
        yes(Integer.parseInt(one("\\buid=([0-9]+)",raw))==p.uid,"saved full UID agrees");return p;
    }
    public static void main(String[] args)throws Exception{
        output=Paths.get(args[0]);Files.createDirectories(output);android.os.SystemClock.clock=()->1000L;
        Path saved=Paths.get(args[1]),targets=Paths.get(args[2]);
        for(String pkg:new String[]{"com.motorola.mobiledesktop","com.netease.cloudmusic","com.qiyi.video","com.ss.android.ugc.aweme"})
            test("saved OEM alias/real PM fields: "+pkg,()->{
                FakePM p=saved(saved,targets,pkg);ProfilePackages.Readback r=p.read();r.activity.requireEligible(r.target);
                yes(r.activity.isAlias()&&r.activity.realComponent().equals(pkg+"/"+p.real),"actual PM adapter binds exact real");
                yes(p.aliasReads==2&&p.realReads==2&&p.signingReads==2&&p.uidReads==2,"double activity/install/sole-UID reads");
                Intent launch=ProfilePackages.launchIntent(r.target);yes(launch.getComponent().flattenToString().equals(pkg+"/"+p.alias),"dispatch remains selected public alias");
                yes(launch.getFlags()==0x18000000&&launch.getCategories().contains(Intent.CATEGORY_LAUNCHER),"original launch flags/categories");
                yes(r.target.apkHashes.get("base").equals(ProfileIdentity.sha(Files.readAllBytes(p.apk))),"actual fixture bytes hashed");
            });
        test("nonexported protected real entry does not replace public alias permission",()->{
            FakePM p=fresh();p.realExported=false;p.realPermission="private.signature.permission";
            ProfilePackages.Readback r=p.read();r.activity.requireEligible(r.target);
            yes(ProfilePackages.launchIntent(r.target).getComponent().getClassName().equals(p.alias),"never dispatch real private entry");
            yes(BackgroundTaskOrganizer.profileAliasTop(r.target,r.activity,p.activity(true),p.pkg+"/"+p.real),"exact framework alias-info/real-top join");
            yes(!BackgroundTaskOrganizer.profileAliasTop(r.target,null,p.activity(true),p.pkg+"/"+p.real),"raw targetActivity is not authority");
            yes(!BackgroundTaskOrganizer.profileAliasTop(r.target,r.activity,p.activity(true),p.pkg+"/different.Real"),"different same-package top refused");
        });
        for(String field:new String[]{"entry_exported","entry_enabled","entry_permission","document","launch_mode","flags"})
            test("public alias capability rejects "+field,()->{FakePM p=fresh();
                if(field.equals("entry_exported"))p.entryExported=false;else if(field.equals("entry_enabled"))p.entryEnabled=false;
                else if(field.equals("entry_permission"))p.entryPermission="required.permission";else if(field.equals("document"))p.document=1;
                else if(field.equals("launch_mode"))p.mode=3;else p.flags=ActivityInfo.FLAG_ALLOW_TASK_REPARENTING;
                reject("PROFILE_LAUNCH_CAPABILITY_UNAVAILABLE",p::read);});
        test("application disabled remains refused",()->{FakePM p=fresh();p.applicationEnabled=false;reject("PROFILE_PACKAGE_UNAVAILABLE",p::read);});
        for(String field:new String[]{"chain","uid","package","source","flags"})test("alias-real identity rejects "+field,()->{
            FakePM p=fresh();if(field.equals("chain"))p.realChain=true;else if(field.equals("uid"))p.realForeignUid=true;
            else if(field.equals("package"))p.realForeignPackage=true;else if(field.equals("source"))p.realOtherPath=true;else p.realFlagsMismatch=true;
            reject(field.equals("chain")||field.equals("flags")?"PROFILE_ALIAS_TARGET_IDENTITY":"PROFILE_ACTIVITY_UID_MISMATCH",p::read);});
        test("duplicate selected alias query remains refused",()->{FakePM p=fresh();p.duplicate=true;reject("EXPLICIT_LAUNCHER_NOT_UNIQUE",p::read);});
        test("full shared UID remains refused",()->{FakePM p=fresh();p.shared=true;reject("EXPLICIT_SHARED_UID_UNSUPPORTED",p::read);});
        test("UID membership change at second read remains refused",()->{FakePM p=fresh();p.sharedAfter=true;reject("EXPLICIT_UID_PACKAGES_CHANGED_DURING_READ",p::read);});
        for(String field:new String[]{"version","signer","path","uid"})test("installation bracket rejects "+field+" change",()->{
            FakePM p=fresh();p.change=field;reject("PROFILE_INSTALLATION_CHANGED_DURING_READ",p::read);});
        for(String field:new String[]{"mapping","real_permission"})test("second complete PM pair rejects "+field+" change",()->{
            FakePM p=fresh();p.change=field;reject("PROFILE_ACTIVITY_CHANGED_DURING_READ",p::read);});
        test("decoded target wire requires a new bound PM pair",()->{
            FakePM p=fresh();ExplicitProfileTarget expected=p.target(),decoded=ExplicitProfileTarget.fromWire(expected.wire());
            yes(expected.same(decoded),"old canonical identity unchanged");ProfilePackages.Readback actual=p.service().readBound(decoded,true,5000);
            yes(actual.activity.isAlias()&&p.realReads==2,"wire read obtains fresh pair");
            ProfileTaskPolicy.Activity raw=ProfilePackages.activityFacts(p.activity(true),0x1440);
            reject("PROFILE_ALIAS_TARGET_IDENTITY",()->raw.requireEligible(decoded));
            reject("PROFILE_AFFINITY_ACTIVITY_IDENTITY",()->ProfileTaskAffinity.current(decoded,raw));
        });
        test("legacy v1 alias stays outside new explicit domain",()->{
            FakePM p=new FakePM("ctrip.android.view","ctrip.android.view.PublicAlias","ctrip.android.view.Real",1010500);
            reject("PROFILE_ALIAS_DOMAIN_OR_CLASS",()->p.service().read(10,p.pkg,true,5000));
        });
        test("new catalogue contains alias and omits only exact internal helpers",()->{
            FakePM p=fresh();p.helperRows=true;List<ExplicitProfileChoice> choices=p.service().explicitChoices(5000);
            yes(choices.size()==1&&choices.get(0).component.equals(p.pkg+"/"+p.alias),"alias remains eligible and helpers omitted");
            for(String helper:new String[]{"org.trillionnium.owneropen","org.hepta.directarm64"}){
                ExplicitProfileTarget t=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,"android.os.usertype.profile.MANAGED"),1010501,helper,helper+"/fixture.Main",7,
                    Collections.singletonMap("base",ProfileIdentity.sha(new byte[]{1})),Collections.singleton(ProfileIdentity.sha(new byte[]{2})));
                yes(t.same(ExplicitProfileTarget.fromWire(t.wire())),"old helper recovery identity still decodes");}
        });
        test("ordinary selection resolves alias through full existing choice brackets",()->{
            FakePM p=fresh();ProfilePackages service=p.service();ExplicitProfileChoice choice=service.explicitChoices(5000).get(0);
            ProfilePackages.Readback r=service.resolveExplicit(choice,5000);yes(r.activity.isAlias()&&choice.component.equals(r.target.component),"catalogue-selected alias identity");
        });
        test("current personal user must stay zero",()->{
            FakePM p=fresh();android.app.ActivityManager.current=10;try{reject("PROFILE_PARENT_NOT_CURRENT",p::read);}finally{android.app.ActivityManager.current=0;}
        });
        JSONObject result=new JSONObject().put("schema","hepta.launcher-alias-pm-host-regression.v1").put("passed",true)
            .put("cases",cases).put("assertions",checks).put("phone_operations",0).put("actual_production_pm_adapter",true)
            .put("framework_pm_user_descriptor_stat_synthetic",true).put("apk_and_signer_bytes_authored",true)
            .put("saved_OEM_activity_fields_used",true).put("actual_virtual_display_validated",false)
            .put("stat_adapter_calls",android.system.Os.lstats).put("descriptor_adapter_calls",android.system.Os.fstats);
        System.out.println(result.toString());
    }
}
