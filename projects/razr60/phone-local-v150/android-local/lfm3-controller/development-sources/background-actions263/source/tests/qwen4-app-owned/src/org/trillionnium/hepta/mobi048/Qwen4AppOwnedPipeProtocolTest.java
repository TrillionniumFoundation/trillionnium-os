package org.trillionnium.hepta.mobi048;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
public final class Qwen4AppOwnedPipeProtocolTest {
    static int tests;
    static void check(boolean yes,String why){tests++;if(!yes)throw new AssertionError(why);}
    static Process spawn()throws Exception{
        return new ProcessBuilder(System.getProperty("java.home")+"/bin/java","-cp",System.getProperty("java.class.path"),Qwen4AppOwnedPipeProtocolTest.class.getName(),"child").start();
    }
    static void bad(byte[]bytes,int max)throws Exception{
        try{Qwen4AppOwnedBridgeMain.handshakeLine(new ByteArrayInputStream(bytes),max);throw new AssertionError("invalid pipe accepted");}
        catch(IllegalStateException expected){tests++;}
    }
    public static void main(String[]args)throws Exception{
        if(args.length>0){
            try{
                String challenge=Qwen4AppOwnedBridgeMain.handshakeLine(System.in,65);
                Qwen4AppOwnedBridgeMain.need(challenge.matches("[0-9a-f]{64}"),"challenge syntax");
                String sha=Qwen4AppOwnedBridgeMain.digest(challenge.getBytes(StandardCharsets.US_ASCII));
                System.out.println("READY "+sha);System.out.flush();
                String ack=Qwen4AppOwnedBridgeMain.handshakeLine(System.in,256);
                Qwen4AppOwnedBridgeMain.need(ack.equals("ACK "+sha),"ACK identity");
                System.out.println("ADMITTED");System.out.flush();System.exit(0);
            }catch(Exception ex){System.err.println(ex.getClass().getSimpleName());System.exit(70);}
        }
        String challenge=new String(new char[64]).replace('\0','b');
        check(Qwen4AppOwnedBridgeMain.handshakeLine(new ByteArrayInputStream((challenge+"\n").getBytes(StandardCharsets.US_ASCII)),65).equals(challenge),"maximum challenge line");
        bad(challenge.getBytes(StandardCharsets.US_ASCII),65);
        bad((challenge+"x\n").getBytes(StandardCharsets.US_ASCII),65);
        bad(new byte[]{0,10},65);
        bad(new byte[]{13,10},65);
        Process p=spawn();BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream(),StandardCharsets.US_ASCII));
        OutputStream out=p.getOutputStream();out.write((challenge+"\n").getBytes(StandardCharsets.US_ASCII));out.flush();
        String ready=in.readLine(),sha=Qwen4AppOwnedBridgeMain.digest(challenge.getBytes(StandardCharsets.US_ASCII));
        check(("READY "+sha).equals(ready),"ready belongs to actual Process stdin challenge");
        check(!p.waitFor(100,TimeUnit.MILLISECONDS)&&!in.ready(),"no admission before ACK");
        out.write(("ACK "+sha+"\n").getBytes(StandardCharsets.US_ASCII));out.flush();out.close();
        check("ADMITTED".equals(in.readLine()),"correct ACK enables later stage");
        check(p.waitFor(5,TimeUnit.SECONDS)&&p.exitValue()==0,"bound process exits");
        Process wrong=spawn();BufferedReader wi=new BufferedReader(new InputStreamReader(wrong.getInputStream(),StandardCharsets.US_ASCII));
        OutputStream wo=wrong.getOutputStream();wo.write((challenge+"\n").getBytes(StandardCharsets.US_ASCII));wo.flush();wi.readLine();
        wo.write("ACK wrong\n".getBytes(StandardCharsets.US_ASCII));wo.close();
        check(wrong.waitFor(5,TimeUnit.SECONDS)&&wrong.exitValue()==70,"wrong ACK cannot admit");
        Process eof=spawn();eof.getOutputStream().close();
        check(eof.waitFor(5,TimeUnit.SECONDS)&&eof.exitValue()==70,"stdin EOF fails before admission");
        Process blocked=spawn();check(!blocked.waitFor(100,TimeUnit.MILLISECONDS),"unfinished challenge still waits");
        blocked.destroy();check(blocked.waitFor(3,TimeUnit.SECONDS),"actual child pipe wait is cancellable by owned Process");
        System.out.println("PASS "+tests+" production line-parser / actual host pipe cases; this does not qualify Android UID/SELinux or native load");
    }
}

