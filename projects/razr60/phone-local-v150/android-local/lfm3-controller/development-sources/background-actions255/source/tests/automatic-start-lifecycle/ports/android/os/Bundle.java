package android.os;
public class Bundle {
    private final java.util.Map<String,Object> values=new java.util.HashMap<String,Object>();
    public void putString(String k,String v){values.put(k,v);}
    public String getString(String k){return (String)values.get(k);}
    public void putBoolean(String k,boolean v){values.put(k,v);}
    public boolean getBoolean(String k,boolean d){return values.containsKey(k)?((Boolean)values.get(k)):d;}
    public boolean getBoolean(String k){return getBoolean(k,false);}
    public void putStringArrayList(String k,java.util.ArrayList<String> v){values.put(k,v);}
}
