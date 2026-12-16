package android.content;
public class Context {
 public static final String KEYGUARD_SERVICE="keyguard",DISPLAY_SERVICE="display";
 public Object keyguard,display; public java.io.File files; public java.io.File getFilesDir(){return files;}
 public Context getApplicationContext(){return this;}
 public Object getSystemService(String name){if(KEYGUARD_SERVICE.equals(name))return keyguard;if(DISPLAY_SERVICE.equals(name))return display;throw new AssertionError("unqualified Android service "+name);}
 public ContentResolver getContentResolver(){return new ContentResolver();}
}
