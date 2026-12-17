package org.trillionnium.hepta.mobi048;

import android.os.StatFs;
import android.os.SystemClock;
import java.util.Map;

/** Actual filesystem free-space sampling. This does not allocate or reserve disk blocks. */
public final class Qwen4DiskAdmission {
    public static final long MIN_AVAILABLE_BYTES=8L*1024*1024*1024;
    public static final class Sample {
        public final long startedMs,observedMs,blockSize,totalBlocks,freeBlocks,availableBlocks,totalBytes,availableBytes;
        public final String path;private final Qwen4Files.Stat directory;
        private Sample(String p,Qwen4Files.Stat d,long start,long end,long block,long total,long free,long available){
            path=p;directory=d;startedMs=start;observedMs=end;blockSize=block;totalBlocks=total;freeBlocks=free;availableBlocks=available;
            totalBytes=Math.multiplyExact(block,total);availableBytes=Math.multiplyExact(block,available);
        }
        public void requireReserve(){Qwen4Files.need(availableBytes>=MIN_AVAILABLE_BYTES,
            "Qwen4 requires actual StatFs available bytes >= "+MIN_AVAILABLE_BYTES+"; observed="+availableBytes);}
        public Map<String,Object> record(){return Qwen4Files.map("schema","hepta.qwen4.disk-sample.v1",
            "source","Android StatFs on actual canonical App files directory","path",path,"directory_identity",directory.record(),
            "started_elapsed_ms",startedMs,"observed_elapsed_ms",observedMs,"block_size",blockSize,
            "total_blocks",totalBlocks,"free_blocks",freeBlocks,"available_blocks",availableBlocks,
            "total_bytes",totalBytes,"available_bytes",availableBytes,"minimum_available_bytes",MIN_AVAILABLE_BYTES,
            "blocks_reserved_by_module",false,"existing_payload_duplicated",false);}
    }
    public static Sample capture(Qwen4Files.Scope scope)throws Exception{
        Qwen4Files.need(scope!=null&&scope.isProduction()&&scope.uid==10481,"actual App disk scope required");
        scope.dir(scope.files,false);Qwen4Files.Stat before=scope.ops.lstat(scope.files);
        long started=SystemClock.elapsedRealtime();StatFs fs=new StatFs(scope.files.getPath());
        long block=fs.getBlockSizeLong(),total=fs.getBlockCountLong(),free=fs.getFreeBlocksLong(),available=fs.getAvailableBlocksLong();
        long observed=SystemClock.elapsedRealtime();scope.dir(scope.files,false);Qwen4Files.Stat after=scope.ops.lstat(scope.files);
        Qwen4Files.need(before.sameFile(after),"App filesystem directory changed during StatFs sample");
        return validated(scope.files.getPath(),before,started,observed,block,total,free,available);
    }
    /** Pure validation shared with host fault fixtures; it performs no admission or IO itself. */
    static Sample validated(String path,Qwen4Files.Stat directory,long started,long observed,long block,long total,long free,long available){
        Qwen4Files.need(path!=null&&directory!=null&&directory.directory(),"disk directory evidence required");
        Qwen4Files.need(started>=0&&observed>=started&&observed-started<=2000,"fresh monotonic disk sample required");
        Qwen4Files.need(block>0&&total>0&&free>=0&&available>=0&&available<=free&&free<=total,"valid StatFs block counts required");
        return new Sample(path,directory,started,observed,block,total,free,available);
    }
    private Qwen4DiskAdmission(){}
}
