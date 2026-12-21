package org.trillionnium.hepta.local;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * One pinned VLM child for one task. Only this object can issue its live-child
 * retirement capability; that capability never represents process exit.
 * Original request and finalizer deadlines are supplied by immutable owners.
 */
final class VlmResidentProcessSession {
    private static final long MAX_REQUEST_NS=120000000000L,MAX_FINISH_NS=24000000000L;
    private static final int MAX_FRAME=256,MAX_TRANSCRIPT=65536;
    interface Clock { long nanoTime(); }
    interface Guard { void requireCurrent() throws Exception; }
    private static final Clock SYSTEM_CLOCK=new Clock(){public long nanoTime(){return System.nanoTime();}};
    final String generation,taskId,taskGeneration;
    private final Process process;
    private final OwnedWorkerCancellation cancellation;
    private final Clock clock;
    private final OutputStream input;
    private final ArrayBlockingQueue<String> frames=new ArrayBlockingQueue<String>(4);
    private final AtomicReference<String> readerFailure=new AtomicReference<String>();
    private final AtomicBoolean inFlight=new AtomicBoolean(),failed=new AtomicBoolean(),closing=new AtomicBoolean();
    private final ByteArrayOutputStream transcript=new ByteArrayOutputStream();
    private final Set<String> requests=new HashSet<String>(),nonces=new HashSet<String>();
    private final Thread reader;
    private volatile Thread writer;
    private volatile Retirement latest;
    private volatile long workerPid,lastClock;
    private volatile int sequence;
    private boolean ready,finishAttempted,closeSubmitted;
    private Exit finished;

    static final class Failure extends IOException {
        private static final long serialVersionUID=1L;
        final boolean timedOut;
        Failure(String why,boolean timedOut){super(why);this.timedOut=timedOut;}
    }
    private static final class Deadline extends IOException {
        private static final long serialVersionUID=1L;
        Deadline(){super("original resident request deadline or clock expired");}
    }
    static final class Retirement {
        private final VlmResidentProcessSession owner;
        final String generation,taskId,taskGeneration,requestId,nonce,manifestSha,retiredSha;
        final int sequence;
        final long submitted,deadline,observedMonotonicNs,workerPid;
        private Retirement(VlmResidentProcessSession owner,String request,String nonce,String manifest,int sequence,
                long submitted,long deadline,String retiredSha,long observed){
            this.owner=owner;generation=owner.generation;taskId=owner.taskId;taskGeneration=owner.taskGeneration;
            requestId=request;this.nonce=nonce;manifestSha=manifest;this.sequence=sequence;
            this.submitted=submitted;this.deadline=deadline;this.retiredSha=retiredSha;
            observedMonotonicNs=observed;workerPid=owner.workerPid;
        }
        void requireHeld(VlmResidentProcessSession expected,Process held,boolean beforeDeadline)throws IOException{
            need(owner==expected&&owner.process==held&&owner.latest==this
                    &&owner.sequence==sequence&&!owner.inFlight.get()&&!owner.closing.get()
                    &&!owner.failed.get()&&!owner.cancellation.isCancellationRequested()
                    &&owner.ready&&workerPid==owner.workerPid&&held.isAlive(),
                    "original same live resident child and latest retired request required");
            need(owner.frames.isEmpty()&&owner.readerFailure.get()==null,
                    "resident control channel changed after retirement");
            if(beforeDeadline){
                long now=owner.now();need(now>=observedMonotonicNs&&now>=submitted&&now<deadline,
                        "original resident request deadline expired before admission");
            }
        }
        void requireContract(String task,String taskGeneration,String generation,String request,String nonce,
                int sequence,String manifestSha,long submitted,long deadline)throws IOException{
            need(taskId.equals(task)&&this.taskGeneration.equals(taskGeneration)&&this.generation.equals(generation)
                    &&requestId.equals(request)&&this.nonce.equals(nonce)&&this.sequence==sequence
                    &&this.manifestSha.equals(manifestSha)&&this.submitted==submitted&&this.deadline==deadline,
                    "resident original request control binding differs");
            requireHeld(owner,owner.process,true);
        }
    }
    static final class Exit {
        private final VlmResidentProcessSession owner;
        final boolean observed,forceSent,closeSubmitted,channelsDrained,withinOriginalDeadline,protocolValid;
        final Integer code;
        final long submitted,deadline,finishedMonotonicNs;
        private Exit(VlmResidentProcessSession owner,boolean observed,Integer code,boolean forceSent,
                boolean channelsDrained,long submitted,long deadline,long finished){
            this.owner=owner;this.observed=observed;this.code=code;this.forceSent=forceSent;
            closeSubmitted=owner.closeSubmitted;this.channelsDrained=channelsDrained;
            protocolValid=owner.readerFailure.get()==null&&owner.frames.isEmpty();
            this.submitted=submitted;this.deadline=deadline;finishedMonotonicNs=finished;
            withinOriginalDeadline=finished>=submitted&&finished<=deadline;
        }
        void requireHeld(VlmResidentProcessSession expected,Process held)throws IOException{
            need(owner==expected&&owner.process==held&&owner.finished==this&&observed&&code!=null
                    &&!held.isAlive()&&held.exitValue()==code.intValue()
                    &&channelsDrained&&withinOriginalDeadline,
                    "original resident child exit and drained channels are not proved");
        }
    }

    /** Actual failed-launch exit only. This is never a request retirement or normal CLOSE. */
    static final class PreSessionAbortExit {
        private final Process process;
        private final OwnedWorkerCancellation cancellation;
        final String generation,taskId,error;
        final boolean observed,forceSent,channelsClosed,withinOriginalDeadline;
        final Integer code;
        final long submitted,deadline,beganMonotonicNs,finishedMonotonicNs;
        private PreSessionAbortExit(Process process,OwnedWorkerCancellation cancellation,String generation,String task,
                OwnedWorkerCancellation.Exit exit,boolean channels,long submitted,long deadline,long began,long finished,String error){
            this.process=process;this.cancellation=cancellation;this.generation=generation;taskId=task;
            observed=exit!=null&&exit.observed;code=exit==null?null:exit.code;forceSent=exit!=null&&exit.forceSent;
            channelsClosed=channels;this.submitted=submitted;this.deadline=deadline;beganMonotonicNs=began;finishedMonotonicNs=finished;
            withinOriginalDeadline=began>=submitted&&began<deadline&&finished>=began&&finished<=deadline;this.error=error;
        }
        void requireHeld(Process actual,OwnedWorkerCancellation authority,String generation,String task)throws IOException{
            need(process==actual&&cancellation==authority&&this.generation.equals(generation)&&taskId.equals(task)
                    &&observed&&code!=null&&!actual.isAlive()&&actual.exitValue()==code.intValue()
                    &&channelsClosed&&withinOriginalDeadline&&authority.snapshot().exitObserved,
                    "actual same failed-launch child exit and original bounded cleanup required");
        }
    }
    static PreSessionAbortExit abortBeforeSession(Process actual,OwnedWorkerCancellation cancellation,
            String generation,String task,long submitted,long deadline)throws Exception{
        return abortBeforeSession(actual,cancellation,generation,task,submitted,deadline,SYSTEM_CLOCK);
    }
    static PreSessionAbortExit abortBeforeSession(Process actual,OwnedWorkerCancellation cancellation,
            String generation,String task,long submitted,long deadline,Clock clock)throws Exception{
        if(actual==null||cancellation==null||!id(generation)||!id(task)||clock==null||submitted<=0
                ||deadline<=submitted||deadline-submitted>MAX_FINISH_NS)
            throw new IllegalArgumentException("original pre-session child and bounded finalizer required");
        // A foreign cancellation owner is rejected before any signal. The normal
        // failed-launch caller supplies its already reserved original authority.
        cancellation.attach(actual,generation,task);
        long began=clock.nanoTime(),finished=began;OwnedWorkerCancellation.Exit observed=null;
        boolean channels=false;String error=null;cancellation.cancel();
        try{
            need(began>=submitted&&began<deadline,"original failed-launch cleanup deadline expired");
            observed=cancellation.awaitCancellation();
            if(observed.observed){
                boolean all=true;
                try{actual.getOutputStream().close();}catch(Exception failure){all=false;error=failure.toString();}
                try{actual.getInputStream().close();}catch(Exception failure){all=false;error=failure.toString();}
                try{actual.getErrorStream().close();}catch(Exception failure){all=false;error=failure.toString();}
                channels=all;
            }
        }catch(Exception failure){error=failure.toString();if(failure instanceof InterruptedException)Thread.currentThread().interrupt();}
        finished=clock.nanoTime();
        return new PreSessionAbortExit(actual,cancellation,generation,task,observed,channels,submitted,deadline,began,finished,error);
    }

    VlmResidentProcessSession(Process process,String generation,String taskId,String taskGeneration,
            OwnedWorkerCancellation cancellation){
        this(process,generation,taskId,taskGeneration,cancellation,SYSTEM_CLOCK);
    }
    VlmResidentProcessSession(Process process,String generation,String taskId,String taskGeneration,
            OwnedWorkerCancellation cancellation,Clock clock){
        if(process==null||!id(generation)||!id(taskId)||!id(taskGeneration)
                ||generation.equals(taskId)||generation.equals(taskGeneration)||taskId.equals(taskGeneration)
                ||cancellation==null||clock==null)throw new IllegalArgumentException("original resident process/task identity required");
        cancellation.attach(process,generation,taskId);
        this.process=process;this.generation=generation;this.taskId=taskId;this.taskGeneration=taskGeneration;
        this.cancellation=cancellation;this.clock=clock;input=process.getOutputStream();
        reader=new Thread(new Runnable(){public void run(){readFrames();}},"hepta-vlm-resident-control-reader");
        reader.setDaemon(true);reader.start();
    }
    void requireOwner(Process actual,OwnedWorkerCancellation expected,String generation,String task,String logicalTask)throws IOException{
        need(process==actual&&cancellation==expected&&this.generation.equals(generation)
                &&taskId.equals(task)&&taskGeneration.equals(logicalTask),"resident session original owner differs");
    }
    long workerPid(){return workerPid;}
    int requestsSent(){return sequence;}
    boolean isAlive(){return process.isAlive();}
    boolean failed(){return failed.get();}
    String readerError(){return readerFailure.get();}
    void cancel(){failed.set(true);cancellation.cancel();}
    synchronized byte[] controlTranscript(){
        synchronized(transcript){return transcript.toByteArray();}
    }
    private synchronized long now()throws IOException{
        long value=clock.nanoTime();need(value>0&&value>=lastClock,"resident monotonic clock regressed");lastClock=value;return value;
    }
    private void readFrames(){
        try(InputStream output=process.getInputStream()){
            ByteArrayOutputStream line=new ByteArrayOutputStream();
            for(int value;(value=output.read())!=-1;){
                synchronized(transcript){
                    if(transcript.size()>=MAX_TRANSCRIPT)throw new IOException("resident control transcript bound");
                    transcript.write(value);
                }
                if(value=='\n'){
                    if(line.size()==0||!frames.offer(new String(line.toByteArray(),StandardCharsets.US_ASCII)))
                        throw new IOException("empty or excess resident control frame");
                    line.reset();
                }else{
                    if(value<32||value>126||line.size()>=MAX_FRAME)throw new IOException("invalid resident control byte or frame bound");
                    line.write(value);
                }
            }
            if(line.size()!=0)throw new IOException("truncated resident control frame");
            if(!closing.get())readerFailure.compareAndSet(null,"resident control EOF before task CLOSE");
        }catch(Exception error){readerFailure.compareAndSet(null,error.getClass().getSimpleName()+": "+error.getMessage());}
    }
    private void live(long deadline,Guard guard)throws Exception{
        if(now()>=deadline)throw new Deadline();
        need(!failed.get()&&!closing.get()&&!cancellation.isCancellationRequested()&&process.isAlive(),
                "resident child is retired, cancelled or exited");
        String error=readerFailure.get();need(error==null,error==null?"resident reader failed":error);
        guard.requireCurrent();
        if(now()>=deadline)throw new Deadline();
    }
    private String awaitFrame(long deadline,Guard guard)throws Exception{
        for(;;){
            live(deadline,guard);
            long remaining=deadline-now();if(remaining<=0)throw new Deadline();
            String frame=frames.poll(Math.min(remaining,TimeUnit.MILLISECONDS.toNanos(100)),TimeUnit.NANOSECONDS);
            live(deadline,guard);
            if(frame!=null)return frame;
        }
    }
    private void send(final String frame,long deadline)throws Exception{
        need(!frame.isEmpty()&&frame.length()<=MAX_FRAME&&frame.indexOf('\n')<0,
                "bounded resident control frame required");
        for(int i=0;i<frame.length();i++)need(frame.charAt(i)>=32&&frame.charAt(i)<=126,"ASCII resident control required");
        need(writer==null||!writer.isAlive(),"previous resident control writer is not drained");
        if(now()>=deadline)throw new Deadline();
        final byte[] bytes=(frame+"\n").getBytes(StandardCharsets.US_ASCII);
        FutureTask<Void> write=new FutureTask<Void>(new java.util.concurrent.Callable<Void>(){
            public Void call()throws Exception{input.write(bytes);input.flush();return null;}
        });
        Thread actual=new Thread(write,"hepta-vlm-resident-control-writer");actual.setDaemon(true);writer=actual;actual.start();
        try{
            long remaining=deadline-now();if(remaining<=0)throw new Deadline();
            write.get(remaining,TimeUnit.NANOSECONDS);
            // Completion of FutureTask precedes Thread exit; wait only inside this same D.
            join(actual,deadline);
            if(now()>=deadline)throw new Deadline();
            need(!actual.isAlive(),"resident control writer did not retire");
        }catch(TimeoutException timeout){write.cancel(true);throw new Deadline();}
    }
    Retirement exchange(String request,String nonce,int expectedSequence,String manifestSha,
            long originalSubmitted,long originalDeadline,Guard guard)throws Failure{
        if(!id(request)||!id(nonce)||!sha(manifestSha)||request.equals(nonce)
                ||request.equals(generation)||request.equals(taskId)||request.equals(taskGeneration)
                ||nonce.equals(generation)||nonce.equals(taskId)||nonce.equals(taskGeneration)
                ||expectedSequence<1||expectedSequence>64||originalSubmitted<=0
                ||originalDeadline<=originalSubmitted||originalDeadline-originalSubmitted>MAX_REQUEST_NS||guard==null)
            throw new IllegalArgumentException("sealed original resident request required");
        if(!inFlight.compareAndSet(false,true))throw new IllegalStateException("overlapping resident VLM requests");
        try{
            latest=null;need(expectedSequence==sequence+1&&!requests.contains(request)&&!nonces.contains(nonce),
                    "resident request sequence/identity reused");
            long began=now();need(began>=originalSubmitted,"resident request predates original submission");
            live(originalDeadline,guard);
            if(!ready){
                String[] fields=awaitFrame(originalDeadline,guard).split(" ",-1);
                need(fields.length==4&&"HEPTA_VLM_V2_READY".equals(fields[0])&&generation.equals(fields[1])
                        &&taskId.equals(fields[2])&&fields[3].matches("[1-9][0-9]{0,9}"),"resident READY identity differs");
                workerPid=Long.parseLong(fields[3]);need(workerPid>1&&workerPid<=Integer.MAX_VALUE,"resident READY PID invalid");
                ready=true;
            }
            live(originalDeadline,guard);need(frames.isEmpty(),"unsolicited resident result before RUN");
            requests.add(request);nonces.add(nonce);sequence=expectedSequence;
            send("RUN_V2 "+generation+" "+taskId+" "+request+" "+expectedSequence+" "+nonce+" "+manifestSha,originalDeadline);
            String[] fields=awaitFrame(originalDeadline,guard).split(" ",-1);
            need(fields.length==6&&"HEPTA_VLM_V2_RETIRED".equals(fields[0])&&generation.equals(fields[1])
                    &&taskId.equals(fields[2])&&request.equals(fields[3])&&Integer.toString(expectedSequence).equals(fields[4])
                    &&sha(fields[5]),"resident retirement frame differs");
            live(originalDeadline,guard);need(frames.isEmpty(),"extra resident result frame");
            Retirement proof=new Retirement(this,request,nonce,manifestSha,expectedSequence,
                    originalSubmitted,originalDeadline,fields[5],now());
            latest=proof;return proof;
        }catch(Exception error){
            cancel();if(error instanceof InterruptedException)Thread.currentThread().interrupt();
            throw new Failure(error.getClass().getSimpleName()+": "+error.getMessage(),error instanceof Deadline);
        }finally{inFlight.set(false);}
    }
    /**
     * A failed exchange only requests cancellation. Its immutable adapter
     * finisher starts before waiting here, so cleanup cannot start another clock.
     */
    synchronized Exit finish(long originalSubmitted,long originalDeadline,boolean graceful){
        if(finished!=null)return finished;
        if(finishAttempted)throw new IllegalStateException("resident finalizer already attempted");
        if(originalSubmitted<=0||originalDeadline<=originalSubmitted
                ||originalDeadline-originalSubmitted>MAX_FINISH_NS)
            throw new IllegalArgumentException("original bounded resident finalizer required");
        finishAttempted=true;closing.set(true);latest=null;
        boolean drained=false;OwnedWorkerCancellation.Exit observed=null;long ended=0;
        try{
            need(now()>=originalSubmitted&&now()<originalDeadline,"resident finalizer original budget expired");
            if(graceful&&!failed.get()&&!cancellation.isCancellationRequested()&&!inFlight.get()
                    &&ready&&process.isAlive()&&readerFailure.get()==null&&frames.isEmpty()){
                try{
                    send("CLOSE_V2 "+generation+" "+taskId+" "+sequence+" "+originalDeadline,originalDeadline);
                    input.close();closeSubmitted=true;
                }catch(Exception closeFailure){cancel();}
            }else cancel();
            observed=closeSubmitted&&!failed.get()&&!cancellation.isCancellationRequested()
                    ?cancellation.awaitGracefulClose():cancellation.awaitCancellation();
            if(observed.observed){
                join(reader,originalDeadline);
                Thread activeWriter=writer;if(activeWriter!=null)join(activeWriter,originalDeadline);
                drained=!reader.isAlive()&&(activeWriter==null||!activeWriter.isAlive());
            }
            ended=now();
        }catch(Exception error){
            cancel();if(error instanceof InterruptedException)Thread.currentThread().interrupt();
            try{ended=now();}catch(IOException invalid){ended=Long.MAX_VALUE;}
        }
        finished=new Exit(this,observed!=null&&observed.observed,observed==null?null:observed.code,
                observed!=null&&observed.forceSent,drained,originalSubmitted,originalDeadline,ended);
        return finished;
    }
    private void join(Thread thread,long deadline)throws IOException,InterruptedException{
        while(thread.isAlive()){
            long remaining=deadline-now();if(remaining<=0)return;
            long millis=Math.min(100,TimeUnit.NANOSECONDS.toMillis(remaining));
            int nanos=(int)Math.min(999999,remaining-TimeUnit.MILLISECONDS.toNanos(millis));
            thread.join(millis,nanos);
        }
    }
    private static boolean id(String v){return v!=null&&v.matches("[0-9a-f]{32}");}
    private static boolean sha(String v){return v!=null&&v.matches("[0-9a-f]{64}");}
    private static void need(boolean valid,String why)throws IOException{if(!valid)throw new IOException(why);}
}
