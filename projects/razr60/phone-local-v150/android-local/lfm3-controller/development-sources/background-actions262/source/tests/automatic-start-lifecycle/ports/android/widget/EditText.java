package android.widget;
/** Calls the actual production TextWatcher; the editable object only supplies original text. */
public class EditText extends TextView {
    private final java.util.List<android.text.TextWatcher> watchers=new java.util.ArrayList<android.text.TextWatcher>();
    public int sets;
    public EditText(android.content.Context c){super(c);}
    public void addTextChangedListener(android.text.TextWatcher w){watchers.add(w);}
    @Override public void setText(CharSequence text){
        int old=value.length();for(android.text.TextWatcher w:watchers)w.beforeTextChanged(value,0,old,text.length());
        value=text;sets++;
        for(android.text.TextWatcher w:watchers)w.onTextChanged(value,0,old,text.length());
        for(android.text.TextWatcher w:watchers)w.afterTextChanged(getText());
    }
    @Override public android.text.Editable getText(){
        return (android.text.Editable)java.lang.reflect.Proxy.newProxyInstance(
            EditText.class.getClassLoader(),new Class<?>[]{android.text.Editable.class},(p,m,a)->{
                if(m.getName().equals("toString"))return value.toString();
                if(m.getName().equals("length"))return value.length();
                if(m.getName().equals("charAt"))return value.charAt((Integer)a[0]);
                if(m.getName().equals("subSequence"))return value.subSequence((Integer)a[0],(Integer)a[1]);
                throw new UnsupportedOperationException("host Editable call: "+m.getName());
            });
    }
}
