package org.trillionnium.hepta.inferenceprobe;

import android.app.Instrumentation;
import android.os.Bundle;
import org.json.JSONObject;

/** Platform test entry only: never starts an Activity or adopts shell permissions. */
public final class InferenceProbeInstrumentation extends Instrumentation {
    private String requestId;
    private ProbeInitialization.Mode initialization;
    private volatile InferenceProbeRunner runner;

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        requestId = arguments == null ? null : arguments.getString("request_id");
        if (requestId == null || !requestId.matches("[0-9a-f]{32}")) {
            Bundle result = new Bundle();
            result.putString("error", "Expected a closed 32-hex request_id");
            finish(1, result);
            return;
        }
        try {
            Object rawMode = arguments.containsKey("initialization_mode") ? arguments.get("initialization_mode") : null;
            if (arguments.containsKey("initialization_mode") && !(rawMode instanceof String))
                throw new IllegalArgumentException("Initialization mode must be a string");
            initialization = ProbeInitialization.parse((String) rawMode);
        } catch (RuntimeException invalidMode) {
            Bundle result = new Bundle();
            result.putString("error", "Expected production or isolated_v79 initialization_mode");
            finish(1, result);
            return;
        }
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        int status = 1;
        try {
            if (!"org.trillionnium.hepta.inferenceprobe".equals(getTargetContext().getPackageName()))
                throw new IllegalStateException("Unexpected instrumentation target");
            runner = new InferenceProbeRunner(getTargetContext());
            JSONObject receipt = runner.runOne(requestId, initialization);
            result.putString("request_id", requestId);
            result.putString("initialization_mode", initialization.wire);
            result.putString("entry_kind", "platform_instrumentation_no_activity");
            result.putString("monitor_reason", receipt.optString("monitor_reason", "unrecorded"));
            result.putBoolean("phone_task_qualified", false);
            result.putBoolean("native_process_started", receipt.optBoolean("native_process_started", false));
            result.putBoolean("process_exit_observed", receipt.optBoolean("process_exit_observed", false));
            result.putBoolean("ordinary_app_context_observed", receipt.optBoolean("ordinary_app_context_observed", false));
            // This status only confirms the diagnostic completed and bound the real process.
            // Native SDK exit/result validation is deliberately a separate host check.
            if (receipt.isNull("error") && "normal".equals(receipt.optString("monitor_reason")) &&
                    receipt.optBoolean("process_exit_observed", false) &&
                    receipt.optBoolean("ordinary_app_context_observed", false)) status = 0;
        } catch (Exception failure) {
            result.putString("error", failure.getClass().getSimpleName() + ": " + failure.getMessage());
        } finally {
            InferenceProbeRunner owned = runner;
            if (owned != null) owned.cancel();
            runner = null;
        }
        finish(status, result);
    }

    @Override public void onDestroy() {
        InferenceProbeRunner owned = runner;
        if (owned != null) owned.cancel();
        super.onDestroy();
    }
}
