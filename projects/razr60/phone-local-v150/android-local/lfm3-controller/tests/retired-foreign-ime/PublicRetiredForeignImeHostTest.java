package org.trillionnium.hepta.background;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Authored synthetic WM grammar examples; no captured device data. */
public final class PublicRetiredForeignImeHostTest {
    private static final int DISPLAY = 42;
    private static final String TASK = "* Task{a042 #73 type=standard A=10123:com.example.retained U=0 visible=false visibleRequested=false sz=0}";
    private static final String MAIN_IME = "Window{b001 u0 SyntheticKeyboard}";
    private static final String RETAINED_IME = "Window{b042 u0 SyntheticRetainedKeyboard}";
    private static final String LEGACY_EMPTY_ID = "3fe3def878a3ebd62ad79b23ad76c708dd480a33670b36538e14533068a4eeb8";
    private static final String LEGACY_RETAINED_ID = "67c0cb4352cb929c23ab082f025d1f2bf34775cd31155ffb36db8bc775f00040";
    private static int cases;
    private static int assertions;

    private PublicRetiredForeignImeHostTest() {}

    static String displays(boolean showing) {
        return "WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)\n"
                + "  Display: mDisplayId=0\n  mImeShowing=true\n"
                + "  Display: mDisplayId=1\n  mImeShowing=false\n"
                + "  Display: mDisplayId=42\n"
                + "  mCurrentFocus=null\n  mFocusedApp=null\n"
                + "  mHoldScreenWindow=null\n  mObscuringWindow=null\n  mWallpaperTarget=null\n"
                + "    " + TASK + "\n"
                + "    mIsImeShowing=false\n"
                + "    Control map:\n      none InsetsSourceProviders:\n"
                + "      ImeInsetsSourceProvider\n"
                + "        mSource=InsetsSource c042 type=ime frame=[0,0][0,0] visible=false flags=[]\n"
                + "        mSourceFrame=Rect(0, 0 - 0, 0)\n"
                + "        mClientVisible=false mImeShowing=" + showing + "\n"
                + "        mImeRequester=null\n"
                + "        mLastDrawn=false\n        mHasPendingPosition=false\n"
                + "        mPendingControlTarget=com.android.server.wm.InsetsStateController$1@cafe\n"
                + "        showImePostLayout not scheduled\n";
    }

    private static String window(int ordinal, int display, String token, String title,
                                 boolean visible) {
        return "  Window #" + ordinal + " Window{" + token + " u0 " + title + "}:\n"
                + "    mDisplayId=" + display + " mSession=Session{d001 synthetic} mClient=synthetic-client\n"
                + "    mOwnerUid=10300 showForAllUsers=false package=com.example.keyboard appop=NONE\n"
                + "    mBaseLayer=20110000 mSubLayer=0 mToken=WindowToken{d002 type=2011 synthetic}\n"
                + "    mAttrs={synthetic ty=INPUT_METHOD synthetic}\n"
                + "      fl=NOT_FOCUSABLE\n"
                + "    mViewVisibility=" + (visible ? "0x0" : "0x8") + " synthetic\n"
                + "    mHasSurface=" + visible + " isReadyForDisplay()=" + visible + " mWindowRemovalAllowed=false\n"
                + "      mDrawState=" + (visible ? "HAS_DRAWN" : "NO_SURFACE") + " synthetic\n"
                + "    isOnScreen=" + visible + "\n    isVisible=" + visible + "\n"
                + "    mIsImWindow=true synthetic\n";
    }

    static String windows(boolean retained) {
        return "WINDOW MANAGER WINDOWS (dumpsys window windows)\n"
                + window(0, 0, "b001", "SyntheticKeyboard", true)
                + (retained ? window(1, DISPLAY, "b042", "SyntheticRetainedKeyboard", false) : "")
                + "  mGlobalConfiguration={synthetic}\n"
                + "  mTopFocusedDisplayId=0\n"
                + "  imeInputTarget in display# 0 " + MAIN_IME + "\n"
                + "  imeControlTarget in display# 0 " + MAIN_IME + "\n"
                + "  imeLayeringTarget in display# 0 " + MAIN_IME + "\n"
                + "  mInputMethodWindow=" + MAIN_IME + "\n"
                + "AccessibilityController:\n  AccessibilityWindowsPopulator\n"
                + "    mWindowsNotificationEnabled: true\n"
                + "    1 visible windows: [windowToken=b001, displayId=0]\n"
                + "    1 window handles on display(s):\n"
                + "  Display #0: [windowToken=b001, displayId=0]\n"
                + "  Animation settings: synthetic\n";
    }

    static String withRetainedContainer(String displayText) {
        return displayText + "        mWindowContainer=" + RETAINED_IME + "\n";
    }

    static PublicRetiredForeignWindows.Observation observe(String displayText,
                                                         String windowText) throws Exception {
        return PublicRetiredForeignWindows.observe(displayText, windowText,
                Collections.singletonMap(DISPLAY, Collections.singletonList(TASK)),
                Collections.singletonMap(DISPLAY, Collections.emptyList()),
                10201, "com.example.target", 10202, "com.example.owner");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static void passed(String name) {
        cases++;
        System.out.println("PASS " + name);
    }

    private static void refused(String name, String displayText, String windowText,
                                String suffix) throws Exception {
        try {
            observe(displayText, windowText);
            throw new AssertionError(name + " unexpectedly accepted");
        } catch (ProfileTaskPolicy.Refusal refusal) {
            check(("RETIRED_FOREIGN_WM_" + suffix).equals(refusal.code),
                    name + " wrong refusal: " + refusal.code);
            check(refusal.code.equals(refusal.getMessage()), name + " lost refusal reason");
        }
        passed(name);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> candidate(PublicRetiredForeignWindows.Observation o) {
        return (Map<String, Object>) ((List<?>) o.evidence().get("candidate_displays")).get(0);
    }

    public static void main(String[] args) throws Exception {
        // JAR mode must load both production types from the supplied JAR.
        // Source mode checks the fresh compilation directory, including its exception port.
        check(args.length == 1, "expected production code-source path");
        Path expected = Path.of(args[0]).toRealPath();
        for (Class<?> c : new Class<?>[]{PublicRetiredForeignWindows.class, ProfileTaskPolicy.Refusal.class}) {
            Path actual = Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            check(expected.equals(actual), c.getName() + " loaded from " + actual);
        }
        passed("class_origin");

        String idle = displays(false), detached = displays(true), physical = windows(false);
        PublicRetiredForeignWindows.Observation oldEmpty = observe(idle, physical);
        check(LEGACY_EMPTY_ID.equals(oldEmpty.identity), "legacy empty-provider identity changed");
        check(Boolean.FALSE.equals(candidate(oldEmpty).get("ime_showing")), "legacy showing bit");
        check(Boolean.FALSE.equals(candidate(oldEmpty).get("ime_showing_detached_provider")), "new diagnostic must be false");
        passed("legacy_empty_identity");

        PublicRetiredForeignWindows.Observation oldRetained = observe(withRetainedContainer(idle), windows(true));
        check(LEGACY_RETAINED_ID.equals(oldRetained.identity), "legacy retained-window identity changed");
        check(Integer.valueOf(1).equals(oldRetained.evidence().get("retained_candidate_window_count")), "retained window count");
        passed("legacy_retained_window_identity");

        PublicRetiredForeignWindows.Observation now = observe(detached, physical);
        check(Boolean.TRUE.equals(candidate(now).get("ime_showing")), "showing observation erased");
        check(Boolean.TRUE.equals(candidate(now).get("ime_showing_detached_provider")), "detached provider missing");
        check(Boolean.TRUE.equals(candidate(now).get("all_window_objects_absent")), "candidate is not windowless");
        check(!oldEmpty.identity.equals(now.identity), "showing state missing from identity");
        check(now.identity.equals(observe(detached, physical).identity), "same input identity changed");
        passed("detached_nonrendering_provider");

        String noPending = detached.replace("        mPendingControlTarget=com.android.server.wm.InsetsStateController$1@cafe\n", "");
        check(observe(noPending, physical).identity.equals(now.identity), "optional inert pending target changed identity");
        passed("detached_without_pending_control_target");

        check(MAIN_IME.equals(now.evidence().get("global_input_method_window_observed")), "physical IME reference lost");
        check(now.identity.equals(observe(detached.replace("  mImeShowing=true\n", "  mImeShowing=false\n"), physical).identity),
                "unrelated main-screen IME bit changed candidate identity");
        check(now.identity.equals(observe(detached, physical.replace("mTopFocusedDisplayId=0", "mTopFocusedDisplayId=1")).identity),
                "unrelated physical focus changed candidate identity");
        passed("physical_ime_and_focus_are_separate");

        for (String key : new String[]{"grants_input_removal_or_launch_authority", "audio_isolation_proven",
                "binder_or_display_device_absence_proven", "all_framework_objects_absent_claimed",
                "surface_leash_absence_claimed", "input_channel_absence_claimed"}) {
            check(Boolean.FALSE.equals(now.evidence().get(key)), "overclaim: " + key);
        }
        passed("observation_grants_no_effect_authority");

        refused("client_visible", detached.replace("mClientVisible=false", "mClientVisible=true"), physical, "IME_CLIENT_VISIBLE");
        refused("requester_present", detached.replace("mImeRequester=null", "mImeRequester=live"), physical, "IME_REQUESTER");
        refused("pinned_showing", detached.replace("mIsImeShowing=false", "mIsImeShowing=true"), physical, "PINNED_IME_SHOWING");
        refused("pending_show", detached.replace("showImePostLayout not scheduled", "showImePostLayout scheduled"), physical, "IME_PENDING_SHOW");
        refused("visible_insets", detached.replace("visible=false flags=[]", "visible=true flags=[]"), physical, "IME_SOURCE_VISIBLE");
        refused("candidate_focus", detached.replace("mCurrentFocus=null", "mCurrentFocus=" + RETAINED_IME), physical, "DISPLAY_ACTIVE_mCurrentFocus");
        refused("candidate_top_focus", detached, physical.replace("mTopFocusedDisplayId=0", "mTopFocusedDisplayId=42"), "TOP_FOCUS_ON_CANDIDATE");
        refused("candidate_null_ime_route", detached, physical.replace("  mInputMethodWindow=", "  imeInputTarget in display# 42 null\n  mInputMethodWindow="), "IME_ROUTE_ON_CANDIDATE");
        refused("candidate_ax_visible", detached, physical.replace("1 visible windows: [windowToken=b001, displayId=0]", "1 visible windows: [windowToken=b042, displayId=42]"), "AX_VISIBLE_ROUTE_ON_CANDIDATE");
        refused("candidate_ax_handle", detached, physical.replace("Display #0: [windowToken=b001, displayId=0]", "Display #42: [windowToken=b042, displayId=42]"), "AX_HANDLE_ROUTE_ON_CANDIDATE");
        refused("last_drawn", detached.replace("mLastDrawn=false", "mLastDrawn=true"), physical, "IME_SHOWING_DRAWN");
        refused("pending_position", detached.replace("mHasPendingPosition=false", "mHasPendingPosition=true"), physical, "IME_SHOWING_PENDING_POSITION");
        refused("source_frame", detached.replace("mSourceFrame=Rect(0, 0 - 0, 0)", "mSourceFrame=Rect(0, 0 - 1, 1)"), physical, "IME_SHOWING_SOURCE_FRAME");
        refused("insets_frame", detached.replace("frame=[0,0][0,0]", "frame=[0,0][1,1]"), physical, "IME_SHOWING_INSETS_FRAME");
        refused("duplicate_provider", detached + "      ImeInsetsSourceProvider\n", physical, "IME_SHOWING_PROVIDER_SCOPE");
        refused("additional_provider", detached + "      StatusBarInsetsSourceProvider\n", physical, "IME_SHOWING_PROVIDER_SCOPE");
        refused("live_control_map", detached.replace("none InsetsSourceProviders:", "live InsetsSourceProviders:"), physical, "IME_SHOWING_CONTROL_MAP");
        for (String field : new String[]{"mControl", "mAdapter", "mLeash", "mCapturedLeash", "mControlTarget", "mFakeControlTarget"}) {
            refused("attached_" + field, detached + "        " + field + "=live\n", physical, "IME_SHOWING_CONTROL_ATTACHED");
        }
        refused("live_pending_control", detached.replace("com.android.server.wm.InsetsStateController$1@cafe", "live"), physical, "IME_SHOWING_PENDING_CONTROL_TARGET");
        refused("duplicate_pending_control", detached + "        mPendingControlTarget=com.android.server.wm.InsetsStateController$1@beef\n", physical, "IME_SHOWING_PENDING_CONTROL_TARGET");
        refused("candidate_window_container", withRetainedContainer(detached), windows(true), "IME_SHOWING_WINDOW_CONTAINER");
        refused("unjoined_candidate_window", detached, windows(true), "IME_CONTAINER_WINDOW_JOIN");
        refused("candidate_task_on_physical_display", detached, physical.replace("mDisplayId=0 mSession=", "mDisplayId=0 taskId=73 mSession="), "CANDIDATE_TASK_WINDOW_PRESENT");
        refused("atm_wm_task_mismatch", detached.replace("#73", "#74"), physical, "ATM_WM_CONTAINER_JOIN");
        refused("missing_ime_showing", detached.replace(" mImeShowing=true", ""), physical, "IME_SHOWING");
        refused("duplicate_ime_showing", detached + "        mImeShowing=true\n", physical, "IME_SHOWING");
        refused("missing_client_visible_in_legacy", idle.replace("mClientVisible=false ", ""), physical, "IME_CLIENT_VISIBLE");
        refused("missing_drawn", detached.replace("        mLastDrawn=false\n", ""), physical, "IME_SHOWING_DRAWN");
        refused("duplicate_drawn", detached + "        mLastDrawn=false\n", physical, "IME_SHOWING_DRAWN");
        refused("missing_physical_display", detached.replace("  Display: mDisplayId=1\n  mImeShowing=false\n", ""), physical, "PHYSICAL_DISPLAY_HEADERS_MISSING");
        refused("duplicate_display", detached + "  Display: mDisplayId=42\n", physical, "DUPLICATE_DISPLAY");
        refused("unknown_window_display", detached, physical.replace("mDisplayId=0 mSession=", "mDisplayId=43 mSession="), "WINDOW_DISPLAY_UNKNOWN");
        refused("disabled_accessibility_census", detached, physical.replace("mWindowsNotificationEnabled: true", "mWindowsNotificationEnabled: false"), "AX_NOTIFICATION_DISABLED");
        refused("truncated_windows_footer", detached, physical.replace("  Animation settings: synthetic\n", ""), "WINDOW_FOOTER_END");
        refused("permission_denial", detached + "Permission Denial: synthetic\n", physical, "DUMP_DENIED_OR_DUPLICATE");
        refused("filtered_display_dump", detached.substring(detached.indexOf('\n') + 1), physical, "FULL_DUMP");
        refused("oversized_display_dump", detached + "x".repeat(2 * 1024 * 1024) + "\n", physical, "FULL_DUMP");

        System.out.println("{\"passed\":true,\"cases\":" + cases + ",\"assertions\":" + assertions + "}");
    }
}
