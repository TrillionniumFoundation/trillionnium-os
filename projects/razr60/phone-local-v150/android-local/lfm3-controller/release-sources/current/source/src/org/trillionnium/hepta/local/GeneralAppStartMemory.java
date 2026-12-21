package org.trillionnium.hepta.local;

import android.app.ActivityManager;
import android.content.Context;

/** Read-only admission before General creates a Run, service or app resource.
 * A new task has no qualified resident request to borrow. Use its unchanged
 * profile cold floor; the original inference-time measurements remain required. */
final class GeneralAppStartMemory {
    static final String NOT_STARTED="本次未创建所选应用的后台空间，未启动本次应用或模型，也未写入任务活动记录。";

    static void require(Context context,LocalModelEngine engine,LocalModelEngine.RuntimeGeneration expected){
        if(context==null||engine==null)throw refused("当前本机运行时不可用。",null);
        requireSame(expected,engine.runtimeGeneration());
        final MemoryAvailability memory;
        try{
            Object service=context.getSystemService(Context.ACTIVITY_SERVICE);
            if(!(service instanceof ActivityManager))throw new IllegalStateException("ActivityManager unavailable");
            ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
            ((ActivityManager)service).getMemoryInfo(info);
            memory=MemoryAvailability.read(info.availMem,info.totalMem,info.lowMemory);
        }catch(RuntimeException unavailable){
            throw refused("无法读取当前可用内存。",unavailable);
        }
        requireSame(expected,engine.runtimeGeneration());
        requireMeasured(expected.configuration(),memory);
    }

    /** Reference identity binds the sample to the same immutable selected runtime. */
    static void requireSame(LocalModelEngine.RuntimeGeneration expected,LocalModelEngine.RuntimeGeneration current){
        if(expected==null||expected!=current)throw refused("所选本地模型配置已变化，请重新开始。",null);
    }

    /** Reuse the actual profile floor and the same measurement predicate as inference.
     * A prior pass, resident RSS, swap or model size never credits free memory. */
    static void requireMeasured(LocalRuntimeConfig configuration,MemoryAvailability memory){
        if(configuration==null||memory==null)throw refused("本次未能确认可用内存。",null);
        long minimum=configuration.profile.minimumAvailableBytes;
        if(!memory.admits(minimum))throw new Refusal("MEMORY_ADMISSION_REJECTED",TaskDisplayText.forMemoryFailure(
                memory.availableBytes,minimum,memory.measurementValid,memory.lowMemory),null,memory,minimum);
    }

    /** Same predicates and text; immutable facts from the original sample only. */
    static final class Refusal extends IllegalStateException {
        final String code;final MemoryAvailability memory;final long minimum;
        Refusal(String code,String reason,Throwable cause,MemoryAvailability memory,long minimum){
            super(reason+"\n"+NOT_STARTED,cause);this.code=code;this.memory=memory;this.minimum=minimum;
        }
    }
    private static Refusal refused(String reason,Throwable cause){
        return new Refusal("MEMORY_OR_RUNTIME_UNAVAILABLE",reason,cause,null,-1);
    }
    private GeneralAppStartMemory(){}
}
