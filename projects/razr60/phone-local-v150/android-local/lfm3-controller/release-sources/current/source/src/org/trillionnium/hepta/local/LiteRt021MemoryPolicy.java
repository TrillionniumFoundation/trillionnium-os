package org.trillionnium.hepta.local;

import org.json.JSONObject;

/** Cancellation reserve, not a model capacity or device memory guarantee. */
final class LiteRt021MemoryPolicy {
    static final long ENGINEERING_RESERVE_BYTES=1024L*1024L*1024L;
    static final class Sample {
        final long availableBytes,systemThresholdBytes,totalBytes,observedElapsedMillis,reserveBytes;
        final boolean systemLowMemory,cancel;
        final String reason;
        Sample(boolean sampled,boolean low,long available,long threshold,long total,long elapsed) {
            availableBytes=available;systemThresholdBytes=threshold;totalBytes=total;observedElapsedMillis=elapsed;
            systemLowMemory=low;reserveBytes=Math.max(ENGINEERING_RESERVE_BYTES,Math.max(0,threshold));
            if(!sampled||available<0||threshold<0||total<=0||available>total||elapsed<0)
                reason="MEMORY_SAMPLE_UNAVAILABLE";
            else if(low)reason="SYSTEM_LOW_MEMORY";
            else if(available<=reserveBytes)reason="AVAILABLE_AT_OR_BELOW_RESERVE";
            else reason=null;
            cancel=reason!=null;
        }
        JSONObject json() throws Exception {
            return new JSONObject().put("schema","hepta.litert021.memory-guard.v1")
                    .put("available_bytes",availableBytes).put("system_threshold_bytes",systemThresholdBytes)
                    .put("total_bytes",totalBytes).put("system_low_memory",systemLowMemory)
                    .put("engineering_reserve_bytes",ENGINEERING_RESERVE_BYTES).put("effective_reserve_bytes",reserveBytes)
                    .put("observed_elapsed_ms",observedElapsedMillis).put("cancel_model_worker",cancel)
                    .put("reason",reason==null?JSONObject.NULL:reason)
                    .put("capacity_qualification",false).put("prevents_all_os_kills",false);
        }
    }
    private LiteRt021MemoryPolicy(){}
}
