package android.view.accessibility;
/** HOST-only immutable action-ID values. No node lookup, capture or input API. */
public class AccessibilityNodeInfo {
    public static final class AccessibilityAction {
        private final int id;
        private AccessibilityAction(int id){this.id=id;}
        public int getId(){return id;}
        public static final AccessibilityAction ACTION_SCROLL_UP=new AccessibilityAction(16908344);
        public static final AccessibilityAction ACTION_SCROLL_LEFT=new AccessibilityAction(16908345);
        public static final AccessibilityAction ACTION_SCROLL_DOWN=new AccessibilityAction(16908346);
        public static final AccessibilityAction ACTION_SCROLL_RIGHT=new AccessibilityAction(16908347);
    }
}
