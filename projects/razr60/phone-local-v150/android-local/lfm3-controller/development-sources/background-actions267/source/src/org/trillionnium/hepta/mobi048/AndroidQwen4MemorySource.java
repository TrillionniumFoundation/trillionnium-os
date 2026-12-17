package org.trillionnium.hepta.mobi048;

import android.app.ActivityManager;
import android.content.Context;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.util.Map;

/** Reads real Android memory and kernel physical-availability bytes; no caller-provided lowMemory flag. */
public final class AndroidQwen4MemorySource implements Qwen4MemoryLiveGate.Source,Qwen4MemoryLiveGate.Clock {
    private final ActivityManager manager;
    public AndroidQwen4MemorySource(Context app){
        if(app==null||android.os.Process.myUid()!=10481||!"org.trillionnium.hepta.local".equals(app.getPackageName()))throw new IllegalStateException("actual Hepta App required");
        manager=(ActivityManager)app.getSystemService(Context.ACTIVITY_SERVICE);if(manager==null)throw new IllegalStateException("ActivityManager unavailable");
    }
    public long elapsedRealtime(){return SystemClock.elapsedRealtime();}
    public Qwen4MemoryLiveGate.Sample read()throws Exception{
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();manager.getMemoryInfo(m);byte[]raw;
        try(FileInputStream in=new FileInputStream("/proc/meminfo");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[]b=new byte[4096];int n;while((n=in.read(b))!=-1){Qwen4Files.need(n>0&&out.size()+n<=65536,"meminfo byte bound");out.write(b,0,n);}raw=out.toByteArray();
        }
        Map<String,Long>p=Qwen4MemoryLiveGate.parseMeminfo(raw);
        return new Qwen4MemoryLiveGate.Sample(elapsedRealtime(),m.availMem,m.totalMem,m.threshold,m.lowMemory,p.get("MemAvailable"),p.get("MemTotal"),Qwen4Files.sha(raw));
    }
}
