package android.content.pm;
public class PackageInfo {public String packageName;public ApplicationInfo applicationInfo;public SigningInfo signingInfo;
 public long versionCode=1,firstInstallTime=1,lastUpdateTime=1;public long getLongVersionCode(){return versionCode;}}
