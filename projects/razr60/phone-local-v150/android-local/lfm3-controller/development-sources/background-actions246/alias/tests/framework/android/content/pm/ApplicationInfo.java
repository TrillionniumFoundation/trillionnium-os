package android.content.pm;
public class ApplicationInfo {public static final int FLAG_INSTALLED=0x800000;
 public String packageName,sourceDir,name;public int uid,flags;public boolean enabled=true;public String[] splitSourceDirs,splitNames;}
