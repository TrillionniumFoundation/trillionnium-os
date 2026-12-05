package com.mobiinfer.demo;

/** Exact instance JNI declarations exported by the official MobiInfer v0.4.8 APK. */
public final class LlamaEngine {
    public native void init(String nativeLibDir);
    public native int load(String modelPath, String expertsPath, int memoryBudgetMb, int contextSize);
    public native int prepare();
    public native String chatTemplateNative();
    public native void setEnableThinkingNative(boolean enabled);
    public native int processSystemPrompt(String prompt);
    public native int processUserPrompt(String prompt, int maximumTokens);
    public native String generateNextToken();
    public native void resetPerformanceStatsNative();
    public native double[] readPerformanceStatsNative();
    public native boolean wasContextTruncatedNative();
    public native void nativeCancelGeneration();
    public native void unload();
    public native void shutdown();
}
