package android.content.pm;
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
