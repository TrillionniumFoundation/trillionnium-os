package org.trillionnium.hepta.mobi048;

import java.util.Map;

/** Admission and measured-memory adapter. No thread/process creation, cancellation API, or slot release. */
public final class Qwen4MemoryLiveGate implements Qwen4TextSession.LiveGate {
    public static final long ADMISSION_BYTES=8421225472L,RESERVE_BYTES=3221225472L,SAMPLE_INTERVAL_MS=500;
    public interface Clock{long elapsedRealtime();}
    public interface Source{Sample read()throws Exception;}
    public interface Sink{void record(Map<String,Object>record)throws Exception;}
    public static final class Sample {
        public final long elapsed,amAvailable,amTotal,amThreshold,procAvailable,procTotal,available;public final boolean lowMemory;public final String procSha;
        public Sample(long time,long a,long t,long threshold,boolean low,long pa,long pt,String hash){
            Qwen4Files.need(time>=0&&a>=0&&t>0&&a<=t&&threshold>=0&&threshold<=t&&pa>=0&&pt>0&&pa<=pt&&hash!=null&&hash.matches("[0-9a-f]{64}"),"actual memory sample fields");
            elapsed=time;amAvailable=a;amTotal=t;amThreshold=threshold;lowMemory=low;procAvailable=pa;procTotal=pt;available=Math.min(a,pa);procSha=hash;
        }
        public Map<String,Object>record(){return Qwen4Files.map("observed_elapsed_ms",elapsed,"available_memory_bytes",available,
            "available_memory_source","min(ActivityManager.availMem,proc.MemAvailable)","activity_manager_available_bytes",amAvailable,"activity_manager_total_bytes",amTotal,
            "activity_manager_threshold_bytes",amThreshold,"activity_manager_low_memory",lowMemory,"proc_mem_available_bytes",procAvailable,"proc_mem_total_bytes",procTotal,
            "proc_meminfo_sha256",procSha,"swap_counted_as_available",false);}
    }
    private final Qwen4Files.Guard actual138IdentityLeaseCancel;private final Clock clock;private final Source source;private final Sink sink;
    private final long issued,deadline;private long lastClock=-1,lastSample=-1;private boolean allocationStarted;private String failure;
    public Qwen4MemoryLiveGate(Qwen4Files.Guard existingGuard,Clock actualClock,Source actualSource,Sink actualSink,long issuedMs,long deadlineMs){
        Qwen4Files.need(existingGuard!=null&&actualClock!=null&&actualSource!=null&&actualSink!=null&&issuedMs>=0&&deadlineMs>issuedMs&&deadlineMs-issuedMs<=240000,"actual identity/memory ports and fixed deadline");
        actual138IdentityLeaseCancel=existingGuard;clock=actualClock;source=actualSource;sink=actualSink;issued=issuedMs;deadline=deadlineMs;
    }
    public synchronized void check(String stage)throws Exception{
        Qwen4Files.need(stage!=null&&!stage.isEmpty(),"memory stage");if(failure!=null)throw new IllegalStateException(failure);
        try{
            actual138IdentityLeaseCancel.check(stage);long now=clock.elapsedRealtime();
            Qwen4Files.need(now>=issued&&now>=lastClock&&now<deadline-10000,"monotonic clock / fixed cancel reserve");lastClock=now;
            boolean admission=stage.equals("app-prelaunch-admission")||stage.equals("before_bundle")||stage.equals("before_init")||stage.equals("before_load")||stage.equals("before_prepare");
            if(admission)Qwen4Files.need(!allocationStarted,"admission stage repeated after allocation started");
            if(admission||lastSample<0||now-lastSample>=SAMPLE_INTERVAL_MS){
                Sample s=source.read();long after=clock.elapsedRealtime();Qwen4Files.need(after>=now&&after>=s.elapsed&&s.elapsed>=now&&after-now<=1500&&after<deadline-10000,"fresh bounded memory API sample before cancel reserve");
                lastClock=after;lastSample=s.elapsed;long minimum=admission?ADMISSION_BYTES:RESERVE_BYTES;
                Map<String,Object>row=Qwen4Files.map("stage",stage,"phase",admission?"admission":"runtime","minimum_available_bytes",minimum,"sample",s.record(),
                    "allocator_hard_cap_implemented",false,"instantaneous_LMK_prevention_guaranteed",false);
                sink.record(row);Qwen4Files.need(!s.lowMemory&&s.available>=minimum,"actual memory guard refused: "+stage);
            }
            if(stage.equals("before_prepare"))allocationStarted=true;
        }catch(Exception ex){failure=ex.toString();throw ex;}
    }
    /** App's already-owned Process waiting loop may call this during a blocking JNI prepare. Throws; caller stops/observes its actual Process. */
    public void observeWhileNativeRuns()throws Exception{check("app-parent-runtime-memory-observation");}
    public void requireAppPrelaunchAdmission()throws Exception{check("app-prelaunch-admission");}
    public synchronized String failure(){return failure;}
    public static Map<String,Long> parseMeminfo(byte[]raw)throws Exception{
        Qwen4Files.need(raw!=null&&raw.length>0&&raw.length<=65536,"bounded actual proc meminfo");String text=Qwen4Files.utf8(raw);Map<String,Long>m=new java.util.LinkedHashMap<String,Long>();
        for(String line:text.split("\n"))if(line.startsWith("MemAvailable:")||line.startsWith("MemTotal:")){
            String[]p=line.trim().split("\\s+");Qwen4Files.need(p.length==3&&p[2].equals("kB")&&p[1].matches("[0-9]+"),"meminfo physical field format");
            String k=p[0].substring(0,p[0].length()-1);Qwen4Files.need(!m.containsKey(k),"duplicate meminfo field");m.put(k,Math.multiplyExact(Long.parseLong(p[1]),1024));
        }
        Qwen4Files.need(m.size()==2&&m.get("MemTotal")>0&&m.get("MemAvailable")>=0&&m.get("MemAvailable")<=m.get("MemTotal"),"actual MemAvailable and MemTotal required");return m;
    }
}
