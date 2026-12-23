package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** One task, one held Process, one serial control stream. No retries or restart. */
final class Mini5MoeProcessSession {
    interface ReadyIdentity {long verify(Map<String,Object> ready)throws Exception;}
    interface Guard {void requireCurrent()throws Exception;}
    private final Process process;
    private final OutputStream input,trace;
    private final InputStream controlOutput;
    private final Mini5MoeContract.Task task;
    private final OwnedWorkerCancellation cancellation;
    private final Guard guard;
    private final ArrayBlockingQueue<byte[]> frames=new ArrayBlockingQueue<byte[]>(4);
    private final AtomicReference<String> readerFailure=new AtomicReference<String>();
    private final AtomicReference<Map<String,Object>> startupTerminal=new AtomicReference<Map<String,Object>>();
    private final AtomicReference<Map<String,Object>> requestTerminal=new AtomicReference<Map<String,Object>>();
    private final AtomicBoolean terminalCollected=new AtomicBoolean();
    private final AtomicBoolean cancelled=new AtomicBoolean(),closing=new AtomicBoolean(),busy=new AtomicBoolean();
    private final Set<String> requests=new HashSet<String>();
    private final Thread reader;
    private boolean ready,closeSent;
    private byte[] readyOriginal;
    private int sequence;
    private long workerPid;
    private volatile boolean completeControlStream;
    Mini5MoeProcessSession(Process process,Mini5MoeContract.Task task,OwnedWorkerCancellation cancellation,OutputStream trace,Guard guard){
        this(process,task,cancellation,trace,guard,process==null?null:process.getInputStream());
    }
    Mini5MoeProcessSession(Process process,Mini5MoeContract.Task task,OwnedWorkerCancellation cancellation,
            OutputStream trace,Guard guard,InputStream controlOutput){
        Mini5MoeContract.need(process!=null&&task!=null&&cancellation!=null&&trace!=null&&guard!=null&&controlOutput!=null,"held original worker/control trace and live guard required");
        Mini5MoeContract.need(task.taskId.equals(cancellation.taskId)&&task.generation.equals(cancellation.generation),"foreign cancellation token");
        this.process=process;this.task=task;this.cancellation=cancellation;this.trace=trace;this.guard=guard;this.controlOutput=controlOutput;
        cancellation.attach(process,task.generation,task.taskId);input=process.getOutputStream();
        reader=new Thread(new Runnable(){public void run(){readFrames();}},"hepta-minicpm5-moe15b-control-reader");
        reader.setDaemon(true);reader.start();
    }
    private void readFrames(){
        try(InputStream output=controlOutput;OutputStream audit=trace){
            ByteArrayOutputStream line=new ByteArrayOutputStream();int total=0;
            for(int value;(value=output.read())!=-1;){
                if(++total>1024*1024)throw new IOException("bounded task control trace exceeded");
                audit.write(value);
                if(value=='\n'){
                    if(line.size()==0||!frames.offer(line.toByteArray()))throw new IOException("empty frame or overflowing control queue");
                    audit.flush();line.reset();
                }else{
                    if(value<32||line.size()>=Mini5MoeContract.FRAME_LIMIT)throw new IOException("malformed or oversized control frame");
                    line.write(value);
                }
            }
            if(line.size()!=0)throw new IOException("unterminated worker control frame");
            audit.flush();
            if(audit instanceof FileOutputStream)((FileOutputStream)audit).getFD().sync();
        }catch(Exception error){readerFailure.compareAndSet(null,error.getClass().getSimpleName()+": "+error.getMessage());return;}
        completeControlStream=true;
        readerFailure.compareAndSet(null,"worker control stream ended");
    }
    private synchronized void send(Map<String,Object> frame)throws Exception{
        byte[] raw=Mini5MoeContract.json(frame);
        Mini5MoeContract.need(raw.length>0&&raw.length<=Mini5MoeContract.FRAME_LIMIT,"bounded original control message required");
        input.write(raw);input.write('\n');input.flush();
    }
    private byte[] awaitOriginal(long deadline)throws Exception{
        while(true){
            if(cancelled.get()||closing.get()||cancellation.isCancellationRequested())throw new IOException("owned task retired");
            if(System.nanoTime()>=deadline)throw new IOException("original request deadline expired");
            guard.requireCurrent();
            byte[] value=frames.poll(Math.min(100,Math.max(1,TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime()))),TimeUnit.MILLISECONDS);
            if(value!=null)return value;
            String failure=readerFailure.get();if(failure!=null)throw new IOException(failure);
            if(!process.isAlive())throw new IOException("owned worker exited before committed result");
        }
    }
    private Map<String,Object> await(long deadline)throws Exception{
        return Mini5MoeContract.frame(awaitOriginal(deadline));
    }
    byte[] readyOriginal(){
        if(!ready||readyOriginal==null||workerPid<=1)throw new IllegalStateException("original READY not accepted");
        return readyOriginal.clone();
    }
    void ready(long deadline,ReadyIdentity identity)throws Exception{
        if(ready||sequence!=0||busy.get()||startupTerminal.get()!=null)throw new IllegalStateException("worker READY already consumed");
        byte[] raw=awaitOriginal(deadline);Map<String,Object> frame=Mini5MoeContract.frame(raw);
        try{
            // Keep the original live identity, READY contract and final alive
            // checks. A failure terminal can never become READY or enable RUN.
            long pid=identity.verify(frame);
            Mini5MoeContract.ready(frame,task,pid);
            if(System.nanoTime()>=deadline||cancelled.get()||!process.isAlive())throw new IOException("READY no longer current");
            workerPid=pid;readyOriginal=raw.clone();ready=true;
        }catch(Exception refusal){
            String diagnostic=retainStartupTerminal(frame);
            if(diagnostic==null)throw refusal;
            throw new IOException(diagnostic+" [original rejection: "+refusal.getClass().getSimpleName()+": "+refusal.getMessage()+"]",refusal);
        }
    }
    private String retainStartupTerminal(Map<String,Object> frame){
        try{
            Mini5MoeContract.exact(frame,"schema op task_id worker_generation status error receipt_sha256");
            task.common(frame,task.descriptor.controlSchema);Mini5MoeContract.eq(frame,"op","terminal");
            Object status=frame.get("status"),error=frame.get("error"),sha=frame.get("receipt_sha256");
            Mini5MoeContract.need(("failed".equals(status)||"cancelled".equals(status))&&error instanceof String
                    &&((String)error).length()<=512&&sha instanceof String&&Mini5MoeContract.sha((String)sha),
                    "bounded bound startup failure terminal required");
            Map<String,Object> retained=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(frame));
            Mini5MoeContract.need(startupTerminal.compareAndSet(null,retained),"startup terminal already retained");
            return "native startup "+status+" before READY: "+error;
        }catch(IllegalArgumentException invalid){return null;}
    }
    private String retainRequestTerminal(Map<String,Object> frame,Mini5MoeContract.Request request){
        // This frame reports task failure, not acceptance or completion of RUN.
        // It has no request ID. Keep the exact attempted sequence as a diagnostic
        // only; the native sidecar and actual exited Process remain mandatory.
        Mini5MoeContract.need(ready&&workerPid>1&&request.task==task&&request.sequence==sequence
                &&requests.contains(request.requestId)&&startupTerminal.get()==null&&!closeSent,
                "original serial RUN attempt required for failure terminal");
        Mini5MoeContract.exact(frame,"schema op task_id worker_generation status error receipt_sha256");
        task.common(frame,task.descriptor.controlSchema);Mini5MoeContract.eq(frame,"op","terminal");
        Object status=frame.get("status"),error=frame.get("error"),sha=frame.get("receipt_sha256");
        Mini5MoeContract.need(("failed".equals(status)||"cancelled".equals(status))&&error instanceof String
                &&((String)error).length()<=512&&sha instanceof String&&Mini5MoeContract.sha((String)sha),
                "bounded bound request failure terminal required");
        Map<String,Object> retained=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(frame));
        Mini5MoeContract.need(requestTerminal.compareAndSet(null,retained),"request terminal already retained");
        return "native worker "+status+" after RUN attempt "+request.sequence+": "+error;
    }
    Map<String,Object> exchange(Mini5MoeContract.Request request,long deadline)throws Exception{
        if(!busy.compareAndSet(false,true)){cancel();throw new IllegalStateException("overlapping worker request");}
        try{
            synchronized(this){
                if(!ready||closing.get()||cancelled.get()||cancellation.isCancellationRequested()||!process.isAlive()
                        ||request.task!=task||request.sequence!=sequence+1||!requests.add(request.requestId))
                    throw new IllegalStateException("foreign, replayed or retired request");
                // Sequence is spent before the only actual write, including uncertain writes.
                sequence=request.sequence;
                if(System.nanoTime()>=deadline)throw new IOException("request expired before RUN");
                guard.requireCurrent();
                send(request.message());
            }
            Map<String,Object> value=await(deadline);
            task.common(value,task.descriptor.controlSchema);
            if("terminal".equals(value.get("op")))throw new IOException(retainRequestTerminal(value,request));
            Mini5MoeContract.eq(value,"op","done");
            Mini5MoeContract.eq(value,"request_id",request.requestId);Mini5MoeContract.number(value,"request_sequence",request.sequence);
            if(System.nanoTime()>=deadline||!process.isAlive()||cancellation.isCancellationRequested())
                throw new IOException("committed reply arrived after worker retirement");
            return value;
        }catch(Exception failure){cancel();throw failure;}
        finally{busy.set(false);}
    }
    void cancel(){
        if(cancelled.compareAndSet(false,true)){
            // The original exact Process cancellation remains the signal authority.
            // A signal also cancels model loading before the native reader exists.
            cancellation.cancel();
        }
    }
    OwnedWorkerCancellation.Exit finish(){
        if(closing.compareAndSet(false,true)){
            if(!busy.get()&&!cancelled.get()&&!cancellation.isCancellationRequested()&&ready){
                try{send(task.control("close"));input.close();closeSent=true;}
                catch(Exception failed){cancel();}
            }else cancel();
        }
        return closeSent&&!cancelled.get()&&!cancellation.isCancellationRequested()
                ?cancellation.awaitGracefulClose():cancellation.awaitCancellation();
    }
    Map<String,Object> terminal(long absoluteDeadline)throws Exception{
        if(process.isAlive())throw new IOException("actual Process exit required before terminal collection");
        long remaining=absoluteDeadline-System.nanoTime();if(remaining<=0)throw new IOException("finisher deadline expired");
        reader.join(Math.min(1000,Math.max(1,TimeUnit.NANOSECONDS.toMillis(remaining))));
        if(reader.isAlive())throw new IOException("worker control reader exit unknown");
        if(!completeControlStream)throw new IOException("complete durable native control stream not observed: "+String.valueOf(readerFailure.get()));
        if(!terminalCollected.compareAndSet(false,true))throw new IOException("terminal control frame already collected");
        // A failure terminal consumed during startup or RUN is retained once.
        // Both remain gated by actual Process exit and the complete durable
        // stream above; any additional frame remains a protocol refusal.
        Map<String,Object> value=startupTerminal.getAndSet(null);
        Map<String,Object> requestFailure=requestTerminal.getAndSet(null);
        if(requestFailure!=null){
            if(value!=null)throw new IOException("multiple retained failure terminals");
            value=requestFailure;
        }
        byte[] raw=frames.poll();
        if(value!=null){
            if(raw!=null||!frames.isEmpty())throw new IOException(requestFailure==null
                    ?"extra frame after startup terminal":"extra frame after request terminal");
        }else{
            if(raw==null||!frames.isEmpty())throw new IOException("one exact terminal control frame required");
            value=Mini5MoeContract.frame(raw);
        }
        task.common(value,task.descriptor.controlSchema);
        Mini5MoeContract.eq(value,"op","terminal");return value;
    }
    Map<String,Object> retainedDrain(long absoluteDeadline)throws Exception{
        if(process.isAlive())throw new IOException("original held Process exit required for retained drain");
        long remaining=absoluteDeadline-System.nanoTime();
        if(remaining<=0)throw new IOException("original retained drain window expired");
        reader.join(Math.min(1000,Math.max(1,TimeUnit.NANOSECONDS.toMillis(remaining))));
        if(reader.isAlive())throw new IOException("original control reader remains alive");
        Map<String,Object> evidence=new LinkedHashMap<String,Object>();
        evidence.put("schema","hepta.minicpm5-moe15b.retained-control-drain.v1");
        evidence.put("task_id",task.taskId);evidence.put("worker_generation",task.generation);
        evidence.put("reader_exit_observed",true);evidence.put("complete_control_stream",completeControlStream);
        String detail=readerFailure.get();
        evidence.put("reader_failure",detail==null?null:detail.substring(0,Math.min(512,detail.length())));
        evidence.put("native_success_claimed",false);
        return Collections.unmodifiableMap(evidence);
    }
    long workerPid(){return workerPid;}
    int requestsSent(){return sequence;}
    boolean inFlight(){return busy.get();}
}
