package org.trillionnium.hepta.local;

import java.io.IOException;

/** Explains the original rejected settings sample; never reads memory or changes admission. */
final class ModelSettingsMemoryRefusal extends IOException {
    private static final long serialVersionUID=1L;
    static final String INVALID="MEMORY_MEASUREMENT_INVALID";
    static final String LOW="ANDROID_LOW_MEMORY";
    static final String BELOW="BELOW_PROFILE_FLOOR";
    final String reasonCode;

    ModelSettingsMemoryRefusal(LocalRuntimeConfig selected,MemoryAvailability memory){
        this(selected,memory,classify(selected,memory));
    }
    private ModelSettingsMemoryRefusal(LocalRuntimeConfig selected,MemoryAvailability memory,String reason){
        super(describe(selected,memory));
        reasonCode=reason;
    }
    private static String classify(LocalRuntimeConfig selected,MemoryAvailability memory){
        if(selected==null||selected.profile==null||memory==null||selected.profile.minimumAvailableBytes<0)
            throw new IllegalArgumentException("original selected profile and memory sample required");
        if(memory.admits(selected.profile.minimumAvailableBytes))
            throw new IllegalArgumentException("an admitted memory sample cannot be reported as a refusal");
        if(!memory.measurementValid)return INVALID;
        if(memory.lowMemory)return LOW;
        return BELOW;
    }
    private static String describe(LocalRuntimeConfig selected,MemoryAvailability memory){
        return TaskDisplayText.forMemoryFailure(memory.availableBytes,selected.profile.minimumAvailableBytes,
                memory.measurementValid,memory.lowMemory);
    }
}
