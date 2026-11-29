package android.content;
public class Intent {
    public final java.util.Map<String,Object> extras=new java.util.LinkedHashMap<>();
    public final Class<?> component;private String action;private android.net.Uri data;
    public Intent(Context context,Class<?> component){this.component=component;}
    public Intent setAction(String action){this.action=action;return this;}
    public String getAction(){return action;}
    public Intent setData(android.net.Uri data){this.data=data;return this;}
    public android.net.Uri getData(){return data;}
    public Intent putExtra(String key,String value){extras.put(key,value);return this;}
    public Intent putExtra(String key,long value){extras.put(key,value);return this;}
    public String getStringExtra(String key){return (String)extras.get(key);}
    public long getLongExtra(String key,long fallback){Object value=extras.get(key);return value instanceof Long?(Long)value:fallback;}
    public String identity(){return component.getName()+"|"+action+"|"+data;}
}
