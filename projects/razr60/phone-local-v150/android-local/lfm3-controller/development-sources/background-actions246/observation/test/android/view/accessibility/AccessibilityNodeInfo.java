package android.view.accessibility;

/** HOST-only Android boundary double. No production Hepta class is replaced. */
public final class AccessibilityNodeInfo {
    public boolean fresh;
    public int window;
    public CharSequence pkg;
    public int refreshCalls, windowReads, packageReads;
    public RuntimeException refreshFailure;
    public AccessibilityNodeInfo(boolean fresh,int window,CharSequence pkg){
        this.fresh=fresh;this.window=window;this.pkg=pkg;
    }
    public AccessibilityNodeInfo child;
    public RuntimeException childFailure;
    public int childReads,lastChildIndex;
    public AccessibilityNodeInfo getChild(int index){childReads++;lastChildIndex=index;if(childFailure!=null)throw childFailure;return child;}
    public boolean refresh(){refreshCalls++;if(refreshFailure!=null)throw refreshFailure;return fresh;}
    public int getWindowId(){windowReads++;return window;}
    public CharSequence getPackageName(){packageReads++;return pkg;}
}
