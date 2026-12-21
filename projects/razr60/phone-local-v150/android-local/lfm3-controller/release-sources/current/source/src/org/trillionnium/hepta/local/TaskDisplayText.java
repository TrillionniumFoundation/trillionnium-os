package org.trillionnium.hepta.local;

/** Presentation only. Raw session/results and advanced diagnostics remain unchanged. */
final class TaskDisplayText {
    private TaskDisplayText(){}
    /** The exact reservation sample is supplied by settings; this never rereads memory. */
    static String forMemoryFailure(long available,long minimum,boolean valid,boolean lowMemory){
        if(!valid)return "本次未能确认可用内存。";
        String measured="本次可用约 "+gib(available,java.math.RoundingMode.DOWN)
                +" GiB，所选模型需 "+gib(minimum,java.math.RoundingMode.UP)+" GiB。";
        return (lowMemory?"系统处于低内存状态。":"可用内存不足。")+measured;
    }
    private static String gib(long bytes,java.math.RoundingMode rounding){
        return java.math.BigDecimal.valueOf(bytes).divide(java.math.BigDecimal.valueOf(1024L*1024*1024),2,rounding).toPlainString();
    }
    static String forStatus(String raw){
        if(raw==null)return null;
        if(raw.startsWith("native target, ancestor or outside recommendation node changed: ")
                ||raw.startsWith("native target, ancestor or non-carousel node changed: ")
                ||raw.equals("AX/DOM bracket changed; no current page capability published"))
            return "网页内容发生变化，本次未取得可核验的结果。请稍后重试。技术详情保留在高级诊断和任务记录中。";
        if(raw.equals("initial page commit wait exceeded its original deadline"))
            return "网页尚未完成加载，本次查询未完成。请检查网络后重试。技术详情保留在高级诊断和任务记录中。";
        if(raw.equals("readonly Flight observation cancelled or expired")
                ||raw.equals("read-only content wait exceeded its original deadline")
                ||raw.equals("evidence RPC deadline exceeded")
                ||raw.equals("RPC deadline exhausted"))
            return "网页观察超时，本次未取得可核验的结果。请稍后重试。技术详情保留在高级诊断和任务记录中。";
        return raw;
    }
}
