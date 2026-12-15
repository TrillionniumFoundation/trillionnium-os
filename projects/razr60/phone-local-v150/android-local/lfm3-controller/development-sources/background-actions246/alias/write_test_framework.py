#!/usr/bin/env python3
"""Authored HOST-only Android fixtures. No device access or process actions."""
from pathlib import Path

base=Path(__file__).resolve().parent/'tests/framework'
files={
'android/app/ActivityManager.java':'''package android.app;
public final class ActivityManager {public static Object service;public static int current=0;
 public static Object getService(){return service;}public static int getCurrentUser(){return current;}}
''',
'android/content/ComponentName.java':'''package android.content;
public class ComponentName {private final String p,c;public ComponentName(String p,String c){this.p=p;this.c=c;}
 public String flattenToString(){return p+"/"+c;}public String flattenToShortString(){return flattenToString();}
 public String getPackageName(){return p;}public String getClassName(){return c;}
 public static ComponentName unflattenFromString(String s){int at=s==null?-1:s.indexOf('/');if(at<1||at==s.length()-1)return null;
  String p=s.substring(0,at),c=s.substring(at+1);return new ComponentName(p,c.startsWith(".")?p+c:c);}
 public boolean equals(Object o){return o instanceof ComponentName&&p.equals(((ComponentName)o).p)&&c.equals(((ComponentName)o).c);}
 public int hashCode(){return 31*p.hashCode()+c.hashCode();}}
''',
'android/content/Intent.java':'''package android.content;
import java.util.*;
public class Intent {
 public static final String ACTION_MAIN="android.intent.action.MAIN",ACTION_SEND="android.intent.action.SEND";
 public static final String CATEGORY_LAUNCHER="android.intent.category.LAUNCHER",CATEGORY_HOME="android.intent.category.HOME";
 public static final int FLAG_ACTIVITY_NEW_TASK=0x10000000,FLAG_ACTIVITY_MULTIPLE_TASK=0x08000000;
 private ComponentName component;private int flags;private String action,pkg,type;private final Set<String> categories=new LinkedHashSet<String>();
 public Intent(){}public Intent(String a){action=a;}public Intent(Intent i){component=i.component;flags=i.flags;action=i.action;pkg=i.pkg;type=i.type;categories.addAll(i.categories);}
 public Intent setComponent(ComponentName c){component=c;return this;}public ComponentName getComponent(){return component;}
 public Intent setFlags(int v){flags=v;return this;}public Intent addFlags(int v){flags|=v;return this;}public int getFlags(){return flags;}
 public Intent setPackage(String p){pkg=p;return this;}public String getPackage(){return pkg;}
 public Intent addCategory(String c){categories.add(c);return this;}public Set<String> getCategories(){return categories;}
 public String getAction(){return action;}public Intent setAction(String a){action=a;return this;}
 public Intent setType(String t){type=t;return this;}}
''',
'android/content/Context.java':'''package android.content;
public class Context {
 public static final String USER_SERVICE="user";
 public android.content.pm.PackageManager packages;public android.os.UserManager users;public int user;
 public Context(){}public Context(android.content.pm.PackageManager p,android.os.UserManager u,int id){packages=p;users=u;user=id;}
 public int checkPermission(String p,int pid,int uid){return 0;}public int getUserId(){return user;}
 public Object getSystemService(String n){return USER_SERVICE.equals(n)?users:null;}
 public android.content.pm.PackageManager getPackageManager(){return packages;}
 public Context createContextAsUser(android.os.UserHandle h,int f){return new Context(packages,users,h.id);}}
''',
'android/content/pm/ApplicationInfo.java':'''package android.content.pm;
public class ApplicationInfo {public static final int FLAG_INSTALLED=0x800000;
 public String packageName,sourceDir,name;public int uid,flags;public boolean enabled=true;public String[] splitSourceDirs,splitNames;}
''',
'android/content/pm/ActivityInfo.java':'''package android.content.pm;
public class ActivityInfo {
 public static final int FLAG_ALLOW_TASK_REPARENTING=0x40,FLAG_RELINQUISH_TASK_IDENTITY=0x1000,FLAG_SHOW_FOR_ALL_USERS=0x400;
 public String packageName,name,targetActivity,taskAffinity,permission;public int launchMode,documentLaunchMode,flags;
 public boolean enabled=true,exported=true;public ApplicationInfo applicationInfo;}
''',
'android/content/pm/PackageInfo.java':'''package android.content.pm;
public class PackageInfo {public String packageName;public ApplicationInfo applicationInfo;public SigningInfo signingInfo;
 public long versionCode=1,firstInstallTime=1,lastUpdateTime=1;public long getLongVersionCode(){return versionCode;}}
''',
'android/content/pm/Signature.java':'''package android.content.pm;
public class Signature {private final byte[] data;public Signature(byte[] b){data=b.clone();}public byte[] toByteArray(){return data.clone();}}
''',
'android/content/pm/SigningInfo.java':'''package android.content.pm;
public class SigningInfo {public Signature[] values;public SigningInfo(Signature[] s){values=s.clone();}public Signature[] getApkContentsSigners(){return values.clone();}}
''',
'android/content/pm/ResolveInfo.java':'''package android.content.pm;
public class ResolveInfo {public ActivityInfo activityInfo;public CharSequence label;public CharSequence loadLabel(PackageManager p){return label==null?activityInfo.packageName:label;}}
''',
'android/content/pm/PackageManager.java':'''package android.content.pm;
import android.content.*;import java.util.*;
public class PackageManager {
 public static final int GET_SIGNING_CERTIFICATES=0x08000000,MATCH_DEFAULT_ONLY=0x10000;
 public static class NameNotFoundException extends Exception {public NameNotFoundException(String s){super(s);}}
 public ActivityInfo getActivityInfo(ComponentName c,int f)throws NameNotFoundException{throw new NameNotFoundException(c.flattenToString());}
 public PackageInfo getPackageInfo(String p,int f)throws NameNotFoundException{throw new NameNotFoundException(p);}
 public String[] getPackagesForUid(int uid){return null;}public List<ResolveInfo> queryIntentActivities(Intent i,int f){return Collections.emptyList();}
 public Intent getLaunchIntentForPackage(String p){return null;}public boolean isPackageSuspended(String p){return false;}
 public boolean isInstantApp(String p){return false;}public CharSequence getApplicationLabel(ApplicationInfo a){return a.packageName;}
 public String getPermissionControllerPackageName(){return "com.android.permissioncontroller";}}
''',
'android/content/pm/UserInfo.java':'''package android.content.pm;
public class UserInfo {public int id;public boolean partial,preCreated;public String userType;
 public UserInfo(int id){this.id=id;userType=id==10?"android.os.usertype.profile.MANAGED":"android.os.usertype.full.SYSTEM";}
 public boolean isManagedProfile(){return id==10;}public boolean isEnabled(){return true;}}
''',
'android/os/UserHandle.java':'''package android.os;public final class UserHandle {public final int id;private UserHandle(int i){id=i;}public static UserHandle of(int i){return new UserHandle(i);}}
''',
'android/os/UserManager.java':'''package android.os;
import android.content.pm.UserInfo;import java.util.*;
public class UserManager {public boolean running=true,unlocked=true,quiet=false;public long serial=10;
 public UserInfo getUserInfo(int id){return new UserInfo(id);}public UserInfo getProfileParent(int id){return new UserInfo(0);}
 public List<UserInfo> getProfiles(int id){return Arrays.asList(new UserInfo(0),new UserInfo(10));}
 public long getSerialNumberForUser(UserHandle h){return h.id==10?serial:0;}public boolean isQuietModeEnabled(UserHandle h){return quiet;}
 public boolean isUserRunning(UserHandle h){return running;}public boolean isUserUnlocked(UserHandle h){return unlocked;}}
''',
'android/system/StructTimespec.java':'''package android.system;public class StructTimespec {public long tv_sec,tv_nsec;public StructTimespec(long s,long n){tv_sec=s;tv_nsec=n;}}
''',
'android/system/StructStat.java':'''package android.system;public class StructStat {public long st_dev,st_ino,st_size;public int st_mode,st_uid,st_gid;public StructTimespec st_mtim,st_ctim;}
''',
'android/system/OsConstants.java':'''package android.system;public final class OsConstants {public static boolean S_ISREG(int m){return (m&0170000)==0100000;}}
''',
'android/system/Os.java':'''package android.system;
import java.nio.file.*;import java.io.*;
/** Synthetic descriptor-stat adapter; data bytes are read by real FileInputStream. */
public final class Os {private static String current;public static int lstats,fstats;
 public static StructStat lstat(String p)throws IOException {current=p;lstats++;return stat(p);}
 public static StructStat fstat(FileDescriptor fd)throws IOException {if(!fd.valid()||current==null)throw new IOException("synthetic invalid fd");fstats++;return stat(current);}
 private static StructStat stat(String p)throws IOException {Path x=Paths.get(p);StructStat s=new StructStat();s.st_dev=1;s.st_ino=p.hashCode()&0xffffffffL;
  s.st_mode=Files.isRegularFile(x)?0100644:0;s.st_uid=1000;s.st_gid=1000;s.st_size=Files.size(x);
  long m=Files.getLastModifiedTime(x).toMillis();s.st_mtim=new StructTimespec(m/1000,(m%1000)*1000000);s.st_ctim=new StructTimespec(s.st_mtim.tv_sec,s.st_mtim.tv_nsec);return s;}}
'''
}
for rel,text in files.items():
    p=base/rel;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
print('authored_android_fixture_files='+str(len(files)))
