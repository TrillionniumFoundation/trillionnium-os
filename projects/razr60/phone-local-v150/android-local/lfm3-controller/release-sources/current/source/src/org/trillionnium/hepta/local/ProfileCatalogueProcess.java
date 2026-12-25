package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** A single read-only root child, supervised before ART starts. No retry or input API. */
final class ProfileCatalogueProcess {
    static final long WAIT_MS=25000,CHILD_MS=18000,KILL_GRACE_MS=1000,DRAIN_MS=1000,POLL_MS=250,SETTLE_MAX_MS=5000;
    static final int STDOUT_MAX=65536,STDERR_MAX=16384;
    static final String FRAME="HEPTA_CATALOGUE_PROCESS_V1",MAIN="HEPTA_CATALOGUE_MAIN_V1";
    interface Current { void require() throws Exception; }
    interface Clock { long now(); }
    interface Factory { Process start(String command) throws Exception; }
    private ProfileCatalogueProcess(){}

    static Attempt start(String command,int owner,String request){
        return start(command,owner,request,SystemClock::elapsedRealtime,
                wrapped->new ProcessBuilder("su","-c",wrapped).redirectErrorStream(false).start());
    }
    static Attempt start(String command,int owner,String request,Clock clock,Factory factory){
        if(command==null||owner<10000||owner>=90000||request==null
                ||!request.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")||clock==null||factory==null)
            throw new IllegalArgumentException("catalogue process identity");
        String wrapped=wrap(command,owner,request);
        return new Attempt(wrapped,owner,request,clock,factory);
    }
    /** The shell waits for timeout; timeout waits for its owned app_process child.
     * -i and --foreground are deliberately absent: output cannot extend the bound. */
    static String wrap(String command,int owner,String request){
        String needle=" /system/bin/app_process / ";
        if(command.indexOf(needle)<0||command.indexOf(needle)!=command.lastIndexOf(needle)
                ||!command.contains(" --owner-uid "+owner+" --request-id "+request))
            throw new IllegalArgumentException("catalogue process command binding");
        String limited=command.replace(needle," /system/bin/toybox timeout -k 1s 18s /system/bin/app_process / ");
        return limited+" &\nhepta_catalogue_pid=$!\n"
                +"printf '\\n"+FRAME+" START "+owner+" "+request+" %s\\n' \"$hepta_catalogue_pid\" >&2\n"
                +"wait \"$hepta_catalogue_pid\"\nhepta_catalogue_exit=$?\n"
                +"printf '\\n"+FRAME+" EXIT "+owner+" "+request+" %s %s\\n' \"$hepta_catalogue_pid\" \"$hepta_catalogue_exit\" >&2\n"
                +"exit \"$hepta_catalogue_exit\"";
    }
    static final class Attempt {
        final int owner;final String request,commandSha;final Clock clock;final long started,waitDeadline;
        final Process process;final Reader stdout,stderr;
        private Exception failure;private boolean exited,waitExpired,interrupted;private Integer exitCode;
        private long finished,interruptCount;
        Attempt(String command,int owner,String request,Clock clock,Factory factory){
            this.owner=owner;this.request=request;this.clock=clock;started=clock.now();waitDeadline=started+WAIT_MS;
            commandSha=GeneralAppContract.sha(command.getBytes(StandardCharsets.UTF_8));
            Process child=null;Reader out=null,err=null;
            try{child=factory.start(command);out=new Reader(child.getInputStream(),STDOUT_MAX,"hepta-catalogue-stdout",false);
                err=new Reader(child.getErrorStream(),STDERR_MAX,"hepta-catalogue-stderr",true);out.start();err.start();}
            catch(Exception problem){failure=problem;}
            process=child;stdout=out;stderr=err;
        }
        byte[] await(Current current)throws Exception{
            if(current==null)throw new IllegalArgumentException("catalogue current guard");
            try{
                while(process!=null&&!exited&&clock.now()<waitDeadline-DRAIN_MS){
                    // Only the original calling thread owns PREPARING/CatalogueReadScope.
                    // After Stop/deadline, never ask the business guard to permit cleanup.
                    if(failure==null)try{current.require();}catch(Exception stopped){failure=stopped;}
                    poll(Math.min(POLL_MS,Math.max(1,waitDeadline-DRAIN_MS-clock.now())));
                    if(failure==null&&((stdout!=null&&stdout.failed())||(stderr!=null&&stderr.failed())))
                        failure=new IOException("隔离资料核验输出未能完整读取");
                }
                if(process!=null&&!exited){waitExpired=true;if(failure==null)failure=new IOException("隔离资料只读核验超时");}
                drain(Math.min(waitDeadline,clock.now()+DRAIN_MS));
                poll(0);
                finished=clock.now();
                if(failure!=null)throw failure;
                JSONObject proof=evidence();
                if(!exited||exitCode==null||exitCode!=0||!proof.getBoolean("catalogue_cleanup_known")
                        ||!proof.getBoolean("terminal_code_matches_su_exit")
                        ||stdout==null||stderr==null||stdout.failed()||stderr.failed())
                    throw new IOException("隔离资料核验未得到完整回执");
                return stdout.bytes();
            }finally{if(interrupted)Thread.currentThread().interrupt();}
        }
        private void poll(long millis){
            if(process==null||exited)return;
            try{exited=process.waitFor(millis,TimeUnit.MILLISECONDS);
                if(exited)exitCode=process.exitValue();}
            catch(InterruptedException stopped){interrupted=true;interruptCount++;if(failure==null)failure=stopped;}
            catch(Exception problem){if(failure==null)failure=problem;}
        }
        private void drain(long deadline){
            while(clock.now()<deadline&&((stdout!=null&&stdout.isAlive())||(stderr!=null&&stderr.isAlive()))){
                long left=Math.min(25,Math.max(1,deadline-clock.now()));
                try{if(stdout!=null&&stdout.isAlive())stdout.join(left);
                    if(stderr!=null&&stderr.isAlive())stderr.join(Math.min(25,Math.max(1,deadline-clock.now())));}
                catch(InterruptedException stopped){interrupted=true;interruptCount++;if(failure==null)failure=stopped;}
            }
        }
        /** Recheck the exact existing handle and pipes only. Never creates another command. */
        synchronized JSONObject settle(long absoluteDeadline){
            absoluteDeadline=Math.min(absoluteDeadline,clock.now()+SETTLE_MAX_MS);
            long beforeInterrupts=interruptCount;boolean wasInterrupted=Thread.interrupted();if(wasInterrupted)interrupted=true;
            try{
                while(process!=null&&!exited&&clock.now()<absoluteDeadline)
                    poll(Math.min(POLL_MS,Math.max(1,absoluteDeadline-clock.now())));
                drain(absoluteDeadline);finished=clock.now();return evidence();
            }finally{if(wasInterrupted||interruptCount!=beforeInterrupts)Thread.currentThread().interrupt();}
        }
        synchronized JSONObject evidence(){
            byte[] out=stdout==null?new byte[0]:stdout.bytes(),err=stderr==null?new byte[0]:stderr.bytes();
            boolean outEof=stdout!=null&&stdout.eof,errEof=stderr!=null&&stderr.eof;
            ProtocolSnapshot protocol=stderr==null?ProtocolSnapshot.empty():stderr.protocol.snapshot();
            Proof proof=proof(protocol.bytes,owner,request);
            boolean protocolComplete=errEof&&stderr!=null&&stderr.error==null&&!protocol.invalid&&!protocol.unfinished;
            boolean rootExit=proof.valid&&protocolComplete;
            boolean clean=process==null||exited&&outEof&&errEof&&rootExit;
            long at=finished==0?clock.now():finished;
            JSONObject j=new JSONObject().put("process_started",process!=null)
                    .put("wait_limit_ms",WAIT_MS).put("process_wait_limit_ms",WAIT_MS-DRAIN_MS).put("root_timeout_ms",CHILD_MS).put("root_kill_grace_ms",KILL_GRACE_MS)
                    .put("reader_join_limit_ms",DRAIN_MS).put("started_elapsed_ms",started)
                    .put("wait_deadline_elapsed_ms",waitDeadline).put("finished_elapsed_ms",at).put("elapsed_ms",Math.max(0,at-started))
                    .put("process_wait_returned",exited).put("su_process_exit_observed",exited)
                    .put("process_exit_code",exitCode==null?JSONObject.NULL:exitCode)
                    .put("reader_alive",stdout!=null&&stdout.isAlive()).put("stderr_reader_alive",stderr!=null&&stderr.isAlive())
                    .put("stdout_eof",outEof).put("stderr_eof",errEof)
                    .put("reader_error_class",stdout==null||stdout.error==null?JSONObject.NULL:ProfileCatalogueClient.errorClass(stdout.error))
                    .put("stderr_reader_error_class",stderr==null||stderr.error==null?JSONObject.NULL:ProfileCatalogueClient.errorClass(stderr.error))
                    .put("captured_bytes",out.length).put("captured_sha256",GeneralAppContract.sha(out))
                    .put("captured_base64",Base64.getEncoder().encodeToString(out))
                    .put("stdout_observed_bytes",stdout==null?0:stdout.observed)
                    .put("stdout_truncated",stdout!=null&&stdout.truncated)
                    .put("stderr_captured_bytes",err.length).put("stderr_captured_sha256",GeneralAppContract.sha(err))
                    .put("stderr_base64",Base64.getEncoder().encodeToString(err))
                    .put("stderr_observed_bytes",stderr==null?0:stderr.observed)
                    .put("stderr_truncated",stderr!=null&&stderr.truncated)
                    .put("stderr_protocol_captured_bytes",protocol.bytes.length)
                    .put("stderr_protocol_sha256",GeneralAppContract.sha(protocol.bytes))
                    .put("stderr_protocol_base64",Base64.getEncoder().encodeToString(protocol.bytes))
                    .put("stderr_protocol_lines",protocol.lines).put("stderr_protocol_invalid",protocol.invalid)
                    .put("stderr_protocol_unfinished",protocol.unfinished).put("stderr_protocol_complete",protocolComplete)
                    .put("stderr_protocol_max_bytes",ProtocolCapture.MAX_BYTES).put("stderr_protocol_max_line_bytes",ProtocolCapture.MAX_LINE)
                    .put("stderr_protocol_max_lines",ProtocolCapture.MAX_LINES)
                    .put("output_complete",exited&&outEof&&stdout!=null&&!stdout.failed())
                    .put("raw_output_recorded",true).put("raw_output_encoding","base64")
                    .put("terminal_wait_proof",proof.valid).put("root_supervisor_pid",proof.pid<0?JSONObject.NULL:proof.pid)
                    .put("root_app_process_pid",proof.mainPid<0?JSONObject.NULL:proof.mainPid)
                    .put("main_started_elapsed_ms",proof.mainStarted<0?JSONObject.NULL:proof.mainStarted)
                    .put("main_deadline_elapsed_ms",proof.mainDeadline<0?JSONObject.NULL:proof.mainDeadline)
                    .put("art_and_su_start_latency_ms",proof.mainStarted<started?JSONObject.NULL:proof.mainStarted-started)
                    .put("root_supervisor_exit_code",proof.code<0?JSONObject.NULL:proof.code)
                    .put("root_app_process_exit_observed",rootExit)
                    .put("root_exit_proof_kind","toybox_timeout_reaps_child_then_original_root_shell_waits")
                    .put("terminal_code_matches_su_exit",exited&&proof.valid&&exitCode!=null&&exitCode==proof.code)
                    .put("catalogue_cleanup_known",clean).put("client_wait_expired",waitExpired)
                    .put("supervisor_timeout",proof.valid&&(proof.code==124||proof.code==137))
                    .put("stop_or_guard_failure_observed",failure!=null).put("thread_interrupt_observed",interrupted)
                    .put("su_destroy_issued",false).put("su_destroy_forcibly_issued",false)
                    .put("automatic_retry",false).put("root_command_sha256",commandSha);
            return j;
        }
        byte[] captured(){return stdout==null?new byte[0]:stdout.bytes();}
    }
    /** Separate bounded control-line capture. A large diagnostic prefix cannot erase
     * the parent's actual wait receipt. Raw truncation still fails the catalogue. */
    private static final class ProtocolSnapshot {
        final byte[] bytes;final int lines;final boolean invalid,unfinished;
        ProtocolSnapshot(byte[] b,int n,boolean bad,boolean partial){bytes=b;lines=n;invalid=bad;unfinished=partial;}
        static ProtocolSnapshot empty(){return new ProtocolSnapshot(new byte[0],0,false,false);}
    }
    private static final class ProtocolCapture {
        static final int MAX_LINE=512,MAX_LINES=8,MAX_BYTES=4096;
        private final ByteArrayOutputStream line=new ByteArrayOutputStream(),saved=new ByteArrayOutputStream();
        private boolean lineOverflow,invalid,unfinished;private int lines;
        synchronized void feed(byte[] block,int count){
            for(int i=0;i<count;i++){
                int b=block[i]&255;
                if(b==10){completeLine();line.reset();lineOverflow=false;}
                else if(line.size()<MAX_LINE)line.write(b);
                else lineOverflow=true;
            }
        }
        private static boolean control(byte[] raw,boolean allowPartial){
            String value=new String(raw,StandardCharsets.ISO_8859_1);
            return value.startsWith(FRAME)||value.startsWith(MAIN)
                    ||allowPartial&&!value.isEmpty()&&(FRAME.startsWith(value)||MAIN.startsWith(value));
        }
        private void completeLine(){
            byte[] raw=line.toByteArray();if(!control(raw,true))return;
            lines++;
            if(!control(raw,false)){invalid=true;return;}
            if(lineOverflow||lines>MAX_LINES||saved.size()+raw.length+1>MAX_BYTES){invalid=true;return;}
            saved.write(raw,0,raw.length);saved.write(10);
        }
        synchronized void finish(){
            if(line.size()>0&&control(line.toByteArray(),true)){unfinished=true;invalid=true;}
        }
        synchronized ProtocolSnapshot snapshot(){return new ProtocolSnapshot(saved.toByteArray(),lines,invalid,unfinished);}
    }
    private static final class Reader extends Thread {
        private final InputStream input;private final int maximum;private final ByteArrayOutputStream saved=new ByteArrayOutputStream();
        volatile boolean eof,truncated;volatile long observed;volatile Throwable error;
        final ProtocolCapture protocol;
        Reader(InputStream input,int maximum,String name,boolean captureProtocol){
            super(name);this.input=input;this.maximum=maximum;protocol=captureProtocol?new ProtocolCapture():null;setDaemon(true);
        }
        public void run(){
            try(InputStream stream=input){byte[] block=new byte[4096];int count;
                while((count=stream.read(block))!=-1){observed+=count;if(protocol!=null)protocol.feed(block,count);
                    int retain=Math.min(count,Math.max(0,maximum-saved.size()));
                    if(retain>0)saved.write(block,0,retain);if(retain<count)truncated=true;
                }if(protocol!=null)protocol.finish();eof=true;
            }catch(Throwable problem){error=problem;}
        }
        byte[] bytes(){return saved.toByteArray();}
        boolean failed(){return truncated||error!=null;}
    }
    static final class Proof {boolean valid;int pid=-1,code=-1,mainPid=-1;long mainStarted=-1,mainDeadline=-1;}
    static Proof proof(byte[] bytes,int owner,String request){
        Proof p=new Proof();
        try{
            String raw=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            int starts=0,ends=0,mains=0;int endPid=-1;
            for(String line:raw.split("\n",-1)){
                if(line.startsWith(FRAME)){
                    if(!line.startsWith(FRAME+" "))return p;
                    String[] a=line.split(" ",-1);
                    if(a.length<5||!a[2].equals(Integer.toString(owner))||!a[3].equals(request))return p;
                    if("START".equals(a[1])&&a.length==5){if(starts!=0||ends!=0)return p;starts++;p.pid=positive(a[4]);}
                    else if("EXIT".equals(a[1])&&a.length==6){if(starts!=1||ends!=0)return p;ends++;endPid=positive(a[4]);p.code=nonnegative(a[5]);}
                    else return p;
                }else if(line.startsWith(MAIN)){
                    if(!line.startsWith(MAIN+" "))return p;
                    String[] a=line.split(" ",-1);
                    if(a.length!=6||!a[1].equals(Integer.toString(owner))||!a[2].equals(request)
                            ||!a[4].matches("[0-9]{1,18}")||!a[5].matches("[0-9]{1,18}"))return p;
                    mains++;p.mainPid=positive(a[3]);p.mainStarted=Long.parseLong(a[4]);p.mainDeadline=Long.parseLong(a[5]);
                    if(p.mainDeadline-p.mainStarted!=7000)return p;
                }
            }
            p.valid=starts==1&&ends==1&&mains<=1&&p.pid>0&&endPid==p.pid&&p.code>=0&&p.code<=255;
            return p;
        }catch(Exception invalid){return p;}
    }
    private static int positive(String text){int n=nonnegative(text);if(n<=0)throw new IllegalArgumentException("pid");return n;}
    private static int nonnegative(String text){if(!text.matches("0|[1-9][0-9]{0,9}"))throw new IllegalArgumentException("number");return Integer.parseInt(text);}
}
