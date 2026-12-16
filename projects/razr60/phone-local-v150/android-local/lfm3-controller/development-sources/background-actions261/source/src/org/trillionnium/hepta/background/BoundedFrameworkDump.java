package org.trillionnium.hepta.background;

import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

/** One read-only dump at a time; caller expiry does not cancel a Binder transaction. */
final class BoundedFrameworkDump {
    private BoundedFrameworkDump(){}
    private static final long RECHECK_MS=10;
    private static final AtomicReference<Writer> ACTIVE=new AtomicReference<Writer>();

    static final class Result {
        final byte[] bytes;
        final Throwable failure;
        final boolean timedOut;
        final long deadline;
        private final Throwable dumpFailure;
        private Result(byte[] bytes,Throwable failure,Throwable dumpFailure,boolean timedOut,long deadline){
            this.bytes=bytes;this.failure=failure;this.dumpFailure=dumpFailure;this.timedOut=timedOut;this.deadline=deadline;
        }
        private static Result timeout(long deadline){return new Result(null,null,null,true,deadline);}
        private static Result failed(Throwable failure,long deadline){return new Result(null,failure,null,false,deadline);}
        private static Result dumped(Writer writer,byte[] bytes,long deadline){
            return new Result(bytes,null,writer.failure,false,deadline);
        }
        private void rethrowDumpFailure()throws Exception{
            if(dumpFailure instanceof Exception)throw (Exception)dumpFailure;
            if(dumpFailure instanceof Error)throw (Error)dumpFailure;
            if(dumpFailure!=null)throw new IOException(dumpFailure);
        }
    }

    /** Only the caller consults the supplier; an observed deadline can only shrink. */
    private static final class Deadline {
        final LongSupplier source;
        long until;
        Deadline(long original,LongSupplier source){this.until=original;this.source=source;}
        long remaining(){until=Math.min(until,source.getAsLong());return until-SystemClock.elapsedRealtime();}
    }

    /** No caller callback, History object, result buffer, or dispatch monitor is retained here. */
    private static final class Writer extends Thread {
        final IBinder binder;
        final String command;
        ParcelFileDescriptor output;
        volatile Throwable failure;
        volatile boolean callerDone;
        Writer(IBinder binder,String command,String name){
            super(name);this.binder=binder;this.command=command;setDaemon(true);
        }
        @Override public void run(){
            try{
                try{binder.dump(output.getFileDescriptor(),new String[]{"-a",command});}
                finally{output.close();}
            }catch(Throwable problem){failure=problem;}
        }
    }

    private static void retire(Writer writer){
        // isAlive() must be false: a timed-out caller cannot release a still-running worker's slot.
        // A later admission can retire a worker that completed after its caller returned.
        if(writer!=null&&writer.callerDone&&!writer.isAlive())ACTIVE.compareAndSet(writer,null);
    }

    static Result read(IBinder binder,String command,long originalDeadline,LongSupplier deadline,
            int maxBytes,Throwable sizeFailure,String name)throws Exception{
        Deadline budget=new Deadline(originalDeadline,deadline);
        if(budget.remaining()<=0)return Result.timeout(budget.until);
        Writer worker=new Writer(binder,command,name);
        boolean contended=false;
        while(true){
            // Publication may precede Thread.start. Only retire() can establish
            // that the prior caller and its actual writer have both finished.
            retire(ACTIVE.get());
            if(budget.remaining()<=0)return contended
                    ?Result.failed(new IOException("FRAMEWORK_DUMP_SLOT_DEADLINE"),budget.until)
                    :Result.timeout(budget.until);
            if(ACTIVE.compareAndSet(null,worker))break;
            contended=true;
            long left=budget.remaining();
            if(left<=0)return Result.failed(new IOException("FRAMEWORK_DUMP_SLOT_DEADLINE"),budget.until);
            // Wait within this caller's original, shrink-only deadline. Never
            // cancel, close, replace or borrow a still-owned writer's result.
            Thread.sleep(Math.min(left,RECHECK_MS));
        }
        ParcelFileDescriptor input=null;boolean started=false;Result result;
        try{
            ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();input=pipe[0];worker.output=pipe[1];
            try{
                FileDescriptor fd=input.getFileDescriptor();
                int flags=Os.fcntlInt(fd,OsConstants.F_GETFL,0);
                Os.fcntlInt(fd,OsConstants.F_SETFL,flags|OsConstants.O_NONBLOCK);
                if(budget.remaining()<=0)result=Result.timeout(budget.until);
                else{
                    worker.start();started=true;
                    result=drain(worker,fd,budget,maxBytes,sizeFailure);
                }
            }catch(InterruptedException interrupted){throw interrupted;}
            catch(Throwable problem){result=Result.failed(problem,budget.until);}
        }finally{
            // Only this caller reads/closes input. Closing it does not establish worker completion.
            try{if(input!=null)input.close();}
            finally{
                // Before start the caller owns output; after start only Writer.run may close it.
                // In particular, expiry cannot close/reuse an fd during Binder marshalling.
                try{if(!started&&worker.output!=null)worker.output.close();}
                finally{worker.callerDone=true;retire(worker);}
            }
        }
        // The chosen outcome is immutable. Late worker completion cannot replace a timeout/failure.
        result.rethrowDumpFailure();return result;
    }

    private static Result drain(Writer worker,FileDescriptor fd,Deadline budget,int maxBytes,Throwable sizeFailure)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] block=new byte[8192];
        StructPollfd poll=new StructPollfd();poll.fd=fd;poll.events=(short)(OsConstants.POLLIN|OsConstants.POLLHUP);
        StructPollfd[] watched=new StructPollfd[]{poll};
        while(true){
            if(budget.remaining()<=0)return Result.timeout(budget.until);
            if(!worker.isAlive()&&worker.failure!=null)return Result.dumped(worker,null,budget.until);
            int count;
            try{count=Os.read(fd,block,0,block.length);}
            catch(ErrnoException problem){
                if(problem.errno==OsConstants.EINTR)continue;
                if(problem.errno!=OsConstants.EAGAIN)throw problem;
                long left=budget.remaining();if(left<=0)return Result.timeout(budget.until);
                poll.revents=0;
                try{Os.poll(watched,(int)Math.min(left,RECHECK_MS));}
                catch(ErrnoException interrupted){if(interrupted.errno==OsConstants.EINTR)continue;throw interrupted;}
                if((poll.revents&(OsConstants.POLLERR|OsConstants.POLLNVAL))!=0
                        &&(poll.revents&(OsConstants.POLLIN|OsConstants.POLLHUP))==0)throw new IOException("framework dump pipe poll failed");
                // POLLIN|POLLHUP may still carry bytes. Only a zero-length read establishes EOF.
                continue;
            }
            if(count==0)break;
            if(count<0)throw new IOException("framework dump pipe read failed");
            if(bytes.size()>maxBytes-count)return Result.failed(sizeFailure,budget.until);
            bytes.write(block,0,count);
        }
        // EOF alone does not establish that the synchronous dump call has completed.
        while(worker.isAlive()){
            long left=budget.remaining();if(left<=0)return Result.timeout(budget.until);
            worker.join(Math.min(left,RECHECK_MS));
        }
        if(budget.remaining()<=0)return Result.timeout(budget.until);
        return Result.dumped(worker,bytes.toByteArray(),budget.until);
    }
}
