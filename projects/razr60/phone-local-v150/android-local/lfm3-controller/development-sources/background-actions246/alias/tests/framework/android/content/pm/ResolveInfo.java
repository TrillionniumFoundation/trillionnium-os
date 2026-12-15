package android.content.pm;
public class ResolveInfo {public ActivityInfo activityInfo;public CharSequence label;public CharSequence loadLabel(PackageManager p){return label==null?activityInfo.packageName:label;}}
