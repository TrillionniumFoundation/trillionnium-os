package org.trillionnium.hepta.background;

import android.os.IBinder;
import android.os.IInterface;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Fixed read-only Android/proc sources. No task ID, shell script or arbitrary
 * command is accepted. Every result remains subject to the owner's old deadline. */
final class OwnedDetachedRecentScopeReader {
    static String boot(long deadline)throws Exception{
        fresh(deadline);String value=OwnedDetachedRecentScope.utf8(readFile(
                Paths.get("/proc/sys/kernel/random/boot_id"),128,deadline)).trim();
        OwnedDetachedRecentScope.need(value.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"),"OWNED_RECENT_BOOT_READ");
        fresh(deadline);return value;
    }
    static OwnedDetachedRecentScope.Raw read(int pid,long deadline)throws Exception{
        OwnedDetachedRecentScope.need(android.os.Build.VERSION.SDK_INT==36&&android.os.Process.myUid()==0
                &&pid>0,"OWNED_RECENT_SCOPE_PLATFORM");
        fresh(deadline);String before=boot(deadline);byte[][] procBefore=process(pid,deadline);
        // The system dump calls are fixed and include all users and all exposed
        // queues. The pure consumer establishes the exact selected-user scope.
        byte[] ps=ps(deadline);
        byte[] processes=dump("processes",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] services=dump("services",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[][] procAfter=process(pid,deadline);String after=boot(deadline);fresh(deadline);
        return new OwnedDetachedRecentScope.Raw(before,after,ps,processes,services,
                procBefore[0],procBefore[1],procBefore[2],procBefore[3],
                procAfter[0],procAfter[1],procAfter[2],procAfter[3]);
    }
    /** Fixed normal read sources; this data alone grants no removal authority. */
    static OwnedBackRecentScope.Raw readBackTarget(int pid,long deadline)throws Exception{
        OwnedDetachedRecentScope.need(android.os.Build.VERSION.SDK_INT==36&&android.os.Process.myUid()==0
                &&pid>0,"OWNED_BACK_SCOPE_PLATFORM");
        fresh(deadline);String before=boot(deadline);byte[] first=optionalStat(pid,deadline);
        byte[] ps=ps(deadline,true),processes=dump("processes",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] services=dump("services",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] providers=dump("providers",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] last=optionalStat(pid,deadline);String after=boot(deadline);fresh(deadline);
        return new OwnedBackRecentScope.Raw(before,after,ps,processes,services,providers,first,last);
    }
    /** No selected PID exists in this domain. Both full ps inventories must
     * independently exclude target-user work and agree with the full AMS map. */
    static OwnedProcesslessRecentScope.Raw readProcesslessTarget(long deadline)throws Exception{
        OwnedDetachedRecentScope.need(android.os.Build.VERSION.SDK_INT==36&&android.os.Process.myUid()==0,
                "PROCESSLESS_RECENT_SCOPE_PLATFORM");
        fresh(deadline);String before=boot(deadline);byte[] first=ps(deadline);
        byte[] processes=dump("processes",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] services=dump("services",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] providers=dump("providers",OwnedDetachedRecentScope.TEXT_LIMIT,deadline);
        byte[] last=ps(deadline);String after=boot(deadline);fresh(deadline);
        return new OwnedProcesslessRecentScope.Raw(before,after,first,processes,services,providers,last);
    }
    private static byte[] optionalStat(int pid,long deadline)throws Exception{
        fresh(deadline);
        try{return readFile(Paths.get("/proc",Integer.toString(pid),"stat"),8192,deadline);}
        catch(java.nio.file.NoSuchFileException absent){fresh(deadline);return null;}
    }
    private static byte[][] process(int pid,long deadline)throws Exception{
        Path directory=Paths.get("/proc",Integer.toString(pid));
        return new byte[][]{readFile(directory.resolve("stat"),8192,deadline),
                readFile(directory.resolve("status"),65536,deadline),
                readFile(directory.resolve("cmdline"),4096,deadline),
                readFile(directory.resolve("cgroup"),65536,deadline)};
    }
    private static byte[] readFile(Path path,int max,long deadline)throws Exception{
        fresh(deadline);if(Files.isSymbolicLink(path))throw new IOException("OWNED_RECENT_PROC_SYMLINK");
        try(InputStream in=Files.newInputStream(path)){
            byte[] result=bounded(in,max);fresh(deadline);return result;
        }
    }
    private static byte[] bounded(InputStream in,int maximum)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int count;
        while((count=in.read(buffer))!=-1){
            if(out.size()+count>maximum)throw new IOException("OWNED_RECENT_SCOPE_BYTE_BOUND");
            out.write(buffer,0,count);
        }
        if(out.size()==0)throw new IOException("OWNED_RECENT_SCOPE_EMPTY_SOURCE");return out.toByteArray();
    }
    private static <T> FutureTask<T> start(java.util.concurrent.Callable<T> work,String name){
        FutureTask<T> future=new FutureTask<T>(work);Thread thread=new Thread(future,name);
        thread.setDaemon(true);thread.start();return future;
    }
    private static <T> T await(FutureTask<T> future,long deadline)throws Exception{
        fresh(deadline);T value=future.get(Math.max(1,deadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS);
        fresh(deadline);return value;
    }
    private static byte[] ps(long deadline)throws Exception{return ps(deadline,false);}
    private static byte[] ps(long deadline,boolean compact)throws Exception{
        fresh(deadline);
        final Process process=new ProcessBuilder("/system/bin/toybox","ps","-A","-o",
                compact?"UID,PID,NAME":"UID,PID,PPID,NAME,ARGS").start();
        FutureTask<byte[]> stdout=start(()->{try(InputStream in=process.getInputStream()){
            return bounded(in,OwnedDetachedRecentScope.PS_LIMIT);}},"HeptaRecentScopePs");
        FutureTask<byte[]> stderr=start(()->{try(InputStream in=process.getErrorStream()){
            ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[256];int n;
            while((n=in.read(buf))!=-1){if(b.size()+n>4096)throw new IOException("OWNED_RECENT_PS_STDERR_BOUND");b.write(buf,0,n);}return b.toByteArray();
        }},"HeptaRecentScopePsError");
        try{
            byte[] out=await(stdout,deadline),error=await(stderr,deadline);fresh(deadline);
            if(!process.waitFor(Math.max(1,deadline-SystemClock.elapsedRealtime()),TimeUnit.MILLISECONDS)
                    ||process.exitValue()!=0||error.length!=0)throw new IOException("OWNED_RECENT_PS_UNCONFIRMED");
            fresh(deadline);return out;
        }finally{
            if(process.isAlive())process.destroyForcibly();
            try{process.getInputStream().close();}catch(Exception ignored){}
            try{process.getErrorStream().close();}catch(Exception ignored){}
            try{process.getOutputStream().close();}catch(Exception ignored){}
        }
    }
    private static byte[] dump(String command,int maximum,long deadline)throws Exception{
        if(!"processes".equals(command)&&!"services".equals(command)&&!"providers".equals(command))throw new IOException("OWNED_RECENT_DUMP_COMMAND");
        fresh(deadline);Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        if(!(am instanceof IInterface))throw new IOException("OWNED_RECENT_AM_UNAVAILABLE");
        final IBinder binder=((IInterface)am).asBinder();
        if(binder==null)throw new IOException("OWNED_RECENT_AM_UNAVAILABLE");
        final ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();
        FutureTask<byte[]> reader=start(()->{try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0])){
            return bounded(in,maximum);}},"HeptaRecentScopeRead");
        FutureTask<Boolean> writer=start(()->{
            try{binder.dump(pipe[1].getFileDescriptor(),new String[]{"-a",command});return Boolean.TRUE;}
            finally{pipe[1].close();}
        },"HeptaRecentScopeDump");
        try{
            byte[] raw=await(reader,deadline);
            if(!Boolean.TRUE.equals(await(writer,deadline)))throw new IOException("OWNED_RECENT_DUMP_UNCONFIRMED");
            fresh(deadline);return raw;
        }finally{
            try{pipe[0].close();}catch(Exception ignored){}
            try{pipe[1].close();}catch(Exception ignored){}
        }
    }
    private static void fresh(long deadline)throws IOException{
        if(SystemClock.elapsedRealtime()>=deadline)throw new IOException("OWNED_RECENT_SCOPE_ORIGINAL_DEADLINE");
    }
    private OwnedDetachedRecentScopeReader(){}
}
