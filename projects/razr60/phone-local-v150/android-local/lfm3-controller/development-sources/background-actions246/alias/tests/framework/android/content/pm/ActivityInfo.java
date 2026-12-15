package android.content.pm;
public class ActivityInfo {
 public static final int FLAG_ALLOW_TASK_REPARENTING=0x40,FLAG_RELINQUISH_TASK_IDENTITY=0x1000,FLAG_SHOW_FOR_ALL_USERS=0x400;
 public String packageName,name,targetActivity,taskAffinity,permission;public int launchMode,documentLaunchMode,flags;
 public boolean enabled=true,exported=true;public ApplicationInfo applicationInfo;}
