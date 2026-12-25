package android.content;
/** HOST-only preferences boundary; no Android settings are read or written. */
public class Context {
    public static final int MODE_PRIVATE=0;
    public Context getApplicationContext(){return this;}
    public String getPackageName(){return "org.trillionnium.hepta.local";}
    public SharedPreferences getSharedPreferences(String name,int mode){
        if(!"general-app-ui-v1".equals(name)||mode!=MODE_PRIVATE)throw new IllegalArgumentException("unexpected HOST preferences");
        return (SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),
            new Class<?>[]{SharedPreferences.class},(proxy,method,args)->{
                if("getBoolean".equals(method.getName())&&"automatic_target".equals(args[0]))return Boolean.TRUE;
                throw new UnsupportedOperationException("HOST preferences read only");
            });
    }
}
