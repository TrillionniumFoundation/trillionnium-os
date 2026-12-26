package android.view.accessibility;
/** HOST fixture for exact getChild/refresh/owner branches only. No Android I/O. */
public class AccessibilityNodeInfo {
    public AccessibilityNodeInfo child;
    public boolean fresh=true;
    public int window=7, childReads, refreshReads;
    public CharSequence pkg="fixture.package";
    public AccessibilityNodeInfo getChild(int index){childReads++;return child;}
    public boolean refresh(){refreshReads++;return fresh;}
    public int getWindowId(){return window;}
    public CharSequence getPackageName(){return pkg;}
}
