package android.widget;
public class TextView extends android.view.View {
    protected CharSequence value="";
    public TextView(android.content.Context c){super(c);}
    public void setText(CharSequence v){value=v;}
    public CharSequence getText(){return value;}
}
