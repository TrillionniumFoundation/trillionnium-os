package android.content;
public class Intent {
    private ComponentName component;
    private int flags;
    public Intent setComponent(ComponentName c){component=c;return this;}
    public ComponentName getComponent(){return component;}
    public Intent setFlags(int value){flags=value;return this;}
    public int getFlags(){return flags;}
}
