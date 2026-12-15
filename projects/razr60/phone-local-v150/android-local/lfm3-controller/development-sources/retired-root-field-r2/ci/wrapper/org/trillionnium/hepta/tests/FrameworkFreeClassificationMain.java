package org.trillionnium.hepta.tests;

/** Reports all forbidden platform-call counters, including on fixture failure. */
public final class FrameworkFreeClassificationMain {
    public static void main(String[] args) throws Exception {
        if (android.os.SystemClock.elapsedRealtimeCalls.get() != 0
                || android.os.SystemClock.constructorCalls.get() != 0)
            throw new AssertionError("platform counters must start at zero");
        try {
            org.trillionnium.hepta.background.RetiredRootFieldRegression.main(args);
        } finally {
            int time = android.os.SystemClock.elapsedRealtimeCalls.get();
            int construct = android.os.SystemClock.constructorCalls.get();
            System.out.println("{\"schema\":\"hepta.classification.forbidden-framework-calls.v1\","
                    + "\"stub_classes\":[\"android.os.SystemClock\"],"
                    + "\"elapsedRealtime_calls\":" + time + ",\"constructor_calls\":" + construct
                    + ",\"all_methods_always_throw\":true,\"zero_calls\":" + (time == 0 && construct == 0)
                    + ",\"android_runtime_executed\":false,\"device_absence_proved\":false}");
            if (time != 0 || construct != 0)
                throw new AssertionError("a forbidden Android stub was invoked");
        }
    }
}
