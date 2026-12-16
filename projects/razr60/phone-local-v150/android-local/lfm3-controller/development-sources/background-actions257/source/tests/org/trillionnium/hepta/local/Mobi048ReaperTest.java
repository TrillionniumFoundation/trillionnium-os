package org.trillionnium.hepta.local;
import java.io.*;
import java.util.concurrent.TimeUnit;
public final class Mobi048ReaperTest {
    static int tests;
    static void check(boolean yes,String why){tests++;if(!yes)throw new AssertionError(why);}
    static Process spawn(String mode)throws Exception{
        return new ProcessBuilder(System.getProperty("java.home")+"/bin/java","-cp",System.getProperty("java.class.path"),Mobi048ReaperTest.class.getName(),"child",mode).start();
    }
    static void ready(Process p)throws Exception{
        String line=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8")).readLine();
        check("READY".equals(line),"child readiness");
    }
    static final class Unknown extends Process{
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public InputStream getErrorStream(){return new ByteArrayInputStream(new byte[0]);}
        public int waitFor(){throw new IllegalStateException("no observed exit");}
        public boolean waitFor(long t,TimeUnit u){return false;}
        public int exitValue(){throw new IllegalThreadStateException("still alive");}
        public void destroy(){}
        public Process destroyForcibly(){return this;}
        public boolean isAlive(){return true;}
    }
    public static void main(String[]args)throws Exception{
        if(args.length>0&&args[0].equals("child")){
            String mode=args[1];if(mode.startsWith("exit"))System.exit(Integer.parseInt(mode.substring(4)));
            if(mode.equals("block-term"))Runtime.getRuntime().addShutdownHook(new Thread(()->{try{Thread.sleep(60000);}catch(Exception ignored){}}));
            System.out.println("READY");System.out.flush();Thread.sleep(60000);return;
        }
        for(int code:new int[]{0,70}){
            Process p=spawn("exit"+code);check(p.waitFor(5,TimeUnit.SECONDS),"natural exit observed");
            Mobi048DirectProcessReaper.Result r=Mobi048DirectProcessReaper.terminateAndObserve(p,200,1000);
            check(r.exitObserved&&r.exitCode==code&&!r.terminationSent&&!r.forceSent,"natural exit"+code);
        }
        Process term=spawn("wait");ready(term);
        Mobi048DirectProcessReaper.Result t=Mobi048DirectProcessReaper.terminateAndObserve(term,200,1000);
        check(t.exitObserved&&t.terminationSent&&!t.forceSent,"direct cancellation observed");
        Process hard=spawn("block-term");ready(hard);long start=System.nanoTime();
        Mobi048DirectProcessReaper.Result k=Mobi048DirectProcessReaper.terminateAndObserve(hard,200,1200);
        check(k.exitObserved&&k.forceSent&&k.exitCode!=0,"forced exit observed");
        check(TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start)<3000,"bounded forced reap");
        Process attached=spawn("wait");ready(attached);Process kept=attached;
        try{throw new IllegalStateException("simulated attach failure after successful start");}
        catch(IllegalStateException expected){
            Mobi048DirectProcessReaper.Result r=Mobi048DirectProcessReaper.terminateAndObserve(kept,200,1000);
            check(r.exitObserved&&Mobi048AppSessionContract.cleanupKnown(true,true,true,false),"attach failure retains and reaps exact returned Process");
        }
        Mobi048DirectProcessReaper.Result u=Mobi048DirectProcessReaper.terminateAndObserve(new Unknown(),0,0);
        check(!u.exitObserved&&!Mobi048AppSessionContract.cleanupKnown(true,true,false,true),"destroy calls without exit cannot release");
        try{Mobi048DirectProcessReaper.terminateAndObserve(null,1,1);throw new AssertionError("null Process");}
        catch(IllegalArgumentException good){tests++;}
        System.out.println("PASS "+tests+" actual host direct-child reaper checks; Android/NPU/App-death qualification remains pending");
    }
}
