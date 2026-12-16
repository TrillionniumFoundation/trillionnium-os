package android.provider;
public final class Settings {public static final class Global {public static final String BOOT_COUNT="boot_count";public static int BOOT=84;
 public static int getInt(android.content.ContentResolver r,String k){if(!BOOT_COUNT.equals(k))throw new AssertionError(k);return BOOT;}
 public static int getInt(android.content.ContentResolver r,String k,int d){return getInt(r,k);}}}
