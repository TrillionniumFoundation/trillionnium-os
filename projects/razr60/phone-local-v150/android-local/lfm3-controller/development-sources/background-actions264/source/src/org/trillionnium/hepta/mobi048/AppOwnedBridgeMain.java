package org.trillionnium.hepta.mobi048;

import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import com.mobiinfer.demo.LlamaEngine;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Isolated, single-inference diagnostic. Never dispatches tools or modifies product settings. */
public final class AppOwnedBridgeMain {
    static final int UID = 10481;
    static final String APP_FILES = "/data/user/0/org.trillionnium.hepta.local/files";
    public static final String SCHEMA = "hepta.mobi048.app-owned-dense-smoke.v1";
    static final String PACKAGE = "org.trillionnium.hepta.local";
    public static final String SMOKE_SYSTEM = "你是在手机本地运行的助手。请直接、简洁地回答用户指令。";
    public static final String SMOKE_USER = "只输出 42。";
    static final String MODEL_SHA = "298fcb5fe7a77ccc79745ae24751560c5ac56874caff4bb39b1f2055bd72b8bb";
    static final long MODEL_BYTES = 2583221408L;
    static final long CANCEL_RESERVE_MS = 10000L;
    static final int OUTPUT_LIMIT = 131072;

    static void need(boolean ok, String why) { if (!ok) throw new IllegalStateException(why); }
    static Map<String,Object> map(Object... a) {
        Map<String,Object> m = new LinkedHashMap<String,Object>();
        for (int i=0;i<a.length;i+=2) m.put((String)a[i],a[i+1]);
        return m;
    }
    static String text(Map<String,Object> m, String k) {
        Object v=m.get(k); need(v instanceof String,"string field: "+k); return (String)v;
    }
    static long number(Map<String,Object> m, String k) {
        Object v=m.get(k); need(v instanceof BigDecimal,"integer field: "+k);
        return ((BigDecimal)v).longValueExact();
    }
    static String digest(byte[] data) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(data));
    }
    static String hex(byte[] data) {
        StringBuilder b=new StringBuilder();
        for(byte v:data)b.append(String.format(java.util.Locale.ROOT,"%02x",v&255));
        return b.toString();
    }
    static byte[] bytes(File p, int limit) throws Exception {
        try(FileInputStream in=new FileInputStream(p);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;
            while((n=in.read(b))!=-1){need(out.size()+n<=limit,"bounded file: "+p);out.write(b,0,n);}
            return out.toByteArray();
        }
    }
    static String utf8(byte[] raw) throws Exception {
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw)).toString();
    }
    static String read(File p,int limit)throws Exception{return utf8(bytes(p,limit));}
    static String verifiedPromptBytes(byte[] raw,String expectedSha)throws Exception{
        need(raw.length>0&&raw.length<=65536&&digest(raw).equals(expectedSha),"actual prompt bytes differ from authorized SHA");
        String s=utf8(raw);StrictJson.unicode(s);need(s.indexOf('\0')<0,"NUL-free prompt required");return s;
    }
    static String hash(File p)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(FileInputStream in=new FileInputStream(p)){byte[]b=new byte[1048576];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}
        return hex(md.digest());
    }
    static File canonical(String path)throws Exception{
        File f=new File(path);need(f.isAbsolute()&&f.getCanonicalPath().equals(path),"canonical path required: "+path);return f;
    }
    static StructStat privateFile(File f)throws Exception{
        StructStat s=Os.lstat(f.getPath());
        need(OsConstants.S_ISREG(s.st_mode)&&s.st_uid==UID&&s.st_nlink==1&&(s.st_mode&0022)==0,"owned regular file: "+f);
        return s;
    }
    static void privateDir(File f)throws Exception{
        StructStat s=Os.lstat(f.getPath());
        need(OsConstants.S_ISDIR(s.st_mode)&&s.st_uid==UID&&(s.st_mode&0077)==0,"private owned directory: "+f);
    }
    static File inside(String path,File directory)throws Exception{
        File f=canonical(path);need(f.getPath().startsWith(directory.getPath()+"/"),"path outside scoped directory");return f;
    }
    static void checkHash(File f,String expected)throws Exception{
        need(expected.matches("[0-9a-f]{64}"),"SHA-256 syntax");privateFile(f);need(hash(f).equals(expected),"file hash changed: "+f);
    }
    static FileOutputStream newStream(File p)throws Exception{
        FileDescriptor fd=Os.open(p.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL|OsConstants.O_NOFOLLOW,0600);
        return new FileOutputStream(fd);
    }
    static void writeNew(File p,byte[] raw)throws Exception{
        try(FileOutputStream out=newStream(p)){out.write(raw);out.getFD().sync();}
    }
    static void jsonNew(File p,Map<String,Object> value)throws Exception{
        writeNew(p,(StrictJson.write(value)+"\n").getBytes(StandardCharsets.UTF_8));
    }
    static final class Proc {
        final int pid,ppid,uid;final long start;final String argvSha,selinux,command;
        Proc(int id)throws Exception{
            pid=id;need(pid>1,"process PID");File d=new File("/proc/"+pid);
            String s=read(new File(d,"stat"),65536);int end=s.lastIndexOf(')');need(end>0,"process stat");
            String[]a=s.substring(end+2).split(" +");ppid=Integer.parseInt(a[1]);start=Long.parseLong(a[19]);
            String status=read(new File(d,"status"),65536);String found=null;
            for(String line:status.split("\n"))if(line.startsWith("Uid:"))found=line;
            need(found!=null,"process UID record");String[]u=found.substring(4).trim().split("\\s+");
            need(u.length==4,"UID vector");uid=Integer.parseInt(u[0]);for(String x:u)need(Integer.parseInt(x)==uid,"mixed process UIDs");
            byte[]argv=bytes(new File(d,"cmdline"),65536);argvSha=digest(argv);int n=0;while(n<argv.length&&argv[n]!=0)n++;
            command=utf8(Arrays.copyOf(argv,n));selinux=read(new File(d,"attr/current"),1024).trim();
        }
        Map<String,Object> receipt(){return map("pid",pid,"ppid",ppid,"uid",uid,"start_ticks",start,"argv_sha256",argvSha,"selinux_context",selinux,"command",command);}
        void same(Proc p){need(pid==p.pid&&ppid==p.ppid&&uid==p.uid&&start==p.start&&argvSha.equals(p.argvSha)&&selinux.equals(p.selinux),"process identity changed");}
        void matches(Map<String,Object> p){
            need(p.keySet().equals(new HashSet<String>(Arrays.asList("pid","ppid","uid","start_ticks","argv_sha256","selinux_context","command"))),"exact process binding fields");
            need(number(p,"pid")==pid&&number(p,"ppid")==ppid&&number(p,"uid")==uid&&number(p,"start_ticks")==start
                &&text(p,"argv_sha256").equals(argvSha)&&text(p,"selinux_context").equals(selinux)&&text(p,"command").equals(command),"actual process binding differs");
        }
        void normalApp(){need(uid==UID&&command.equals(PACKAGE)&&selinux.matches("u:r:untrusted_app(?:_[0-9]+)?:s0(?::c[0-9]+(?:,c[0-9]+)*)?"),"normal Hepta App process/domain required");}
    }
    static StructStat installedFile(File f)throws Exception{
        need(f.isAbsolute()&&f.getCanonicalPath().equals(f.getPath())&&f.getPath().startsWith("/data/app/"),"canonical installed file required");
        StructStat s=Os.lstat(f.getPath());
        // The package installer may hard-link its immutable code (observed base.apk nlink=3).
        // App-owned requests, models and leases still use privateFile(), which requires nlink=1.
        need(OsConstants.S_ISREG(s.st_mode)&&(s.st_uid==0||s.st_uid==1000)&&s.st_nlink>0&&(s.st_mode&0022)==0,"immutable installed regular file required");
        need(f.canRead()&&!f.canWrite(),"installed code must be App-readable and not App-writable");
        need(sameStat(s,Os.lstat(f.getPath())),"installed file changed during access check");
        return s;
    }
    static void installedDir(File f)throws Exception{
        need(f.getCanonicalPath().equals(f.getPath())&&f.getPath().startsWith("/data/app/"),"canonical installed directory required");
        StructStat s=Os.lstat(f.getPath());
        need(OsConstants.S_ISDIR(s.st_mode)&&(s.st_uid==0||s.st_uid==1000)&&(s.st_mode&0022)==0,"immutable installed directory required");
    }
    static boolean sameStat(StructStat a,StructStat b){
        return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid&&a.st_gid==b.st_gid&&a.st_mode==b.st_mode
            &&a.st_size==b.st_size&&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime&&a.st_nlink==b.st_nlink;
    }
    static final class Request {
        final File request,files,session,nativeDir,apk,model,system,user,lease,admission;
        final String sha,nonce,boot,systemSha,userSha,leaseSha,admissionSha,apkSha;
        final long issued,deadline;final int context,budget,maxTokens;
        final Proc app;final StructStat apkStat;final Map<String,Object> protectedFiles;
        Request(String path,String expected)throws Exception{
            need(android.os.Process.myUid()==UID,"actual App UID10481 required");
            request=canonical(path);privateFile(request);byte[]raw=bytes(request,32768);sha=digest(raw);
            need(sha.equals(expected),"request hash mismatch");Map<String,Object>v=StrictJson.object(utf8(raw));
            Set<String> keys=new HashSet<String>(Arrays.asList(("schema nonce files_dir session_dir native_dir installed_apk_path installed_apk_sha256 installed_apk_bytes app_process model_path model_sha256 model_bytes system_path system_sha256 user_path user_sha256 context_tokens memory_budget_mib max_tokens hexagon_arch issued_elapsed_ms deadline_elapsed_ms boot_id lease_path lease_sha256 admission_path admission_sha256 protected_files").split(" ")));
            need(v.keySet().equals(keys),"exact App-owned request schema fields required");
            need(text(v,"schema").equals(SCHEMA+".request"),"request schema");
            need(number(v,"hexagon_arch")==79&&"SM8750".equals(android.os.Build.SOC_MODEL),"explicit v79 option requires the actual SM8750 phone");
            nonce=text(v,"nonce");need(nonce.matches("[0-9a-f]{32}"),"run nonce");
            files=canonical(text(v,"files_dir"));need(files.equals(new File(APP_FILES).getCanonicalFile()),"exact installed App files directory");
            session=canonical(text(v,"session_dir"));need(session.getPath().equals(files.getPath()+"/mobi048-app-owned/"+nonce),"dedicated session directory");privateDir(session);
            need(request.getParentFile().equals(session)&&request.getName().equals("request.json"),"scoped request path");
            apk=canonical(text(v,"installed_apk_path"));need(apk.getName().equals("base.apk"),"base APK only");installedDir(apk.getParentFile());
            apkSha=text(v,"installed_apk_sha256");need(apkSha.matches("[0-9a-f]{64}"),"APK SHA syntax");
            apkStat=installedFile(apk);need(apkStat.st_size==number(v,"installed_apk_bytes")&&hash(apk).equals(apkSha),"actual installed APK differs");
            nativeDir=canonical(text(v,"native_dir"));installedDir(nativeDir);
            need(nativeDir.equals(new File(apk.getParentFile(),"lib/arm64").getCanonicalFile()),"native directory must belong to the same installed APK");
            need(apk.getPath().equals(System.getProperty("java.class.path")),"actual installed APK is the entire worker classpath");
            need(v.get("app_process") instanceof Map,"App identity object required");
            @SuppressWarnings("unchecked") Map<String,Object>ap=(Map<String,Object>)v.get("app_process");
            app=new Proc(Math.toIntExact(number(ap,"pid")));app.normalApp();app.matches(ap);
            need(app.selinux.equals(read(new File("/proc/self/attr/current"),1024).trim()),"worker must inherit the actual normal App SELinux context");
            model=inside(text(v,"model_path"),files);need(model.getPath().equals(files.getPath()+"/model/Qwen3.5-4B-Q4_0.gguf"),"exact existing dense model path");
            need(text(v,"model_sha256").equals(MODEL_SHA)&&number(v,"model_bytes")==MODEL_BYTES,"only pinned existing qwen35 4B dense smoke is enabled");
            need(privateFile(model).st_size==MODEL_BYTES,"pinned model length");
            system=inside(text(v,"system_path"),session);user=inside(text(v,"user_path"),session);
            systemSha=text(v,"system_sha256");userSha=text(v,"user_sha256");checkHash(system,systemSha);checkHash(user,userSha);
            context=Math.toIntExact(number(v,"context_tokens"));budget=Math.toIntExact(number(v,"memory_budget_mib"));maxTokens=Math.toIntExact(number(v,"max_tokens"));
            need(context==4096&&budget==4096&&maxTokens==128,"first dense smoke uses fixed bounded options");
            issued=number(v,"issued_elapsed_ms");deadline=number(v,"deadline_elapsed_ms");long now=SystemClock.elapsedRealtime();
            need(issued>=0&&now>=issued&&now-issued<=15000&&deadline>now&&deadline-now>=15000&&deadline-issued==120000,"fresh fixed absolute deadline required");
            boot=text(v,"boot_id");need(boot.matches("[0-9a-f-]{36}")&&boot.equals(read(new File("/proc/sys/kernel/random/boot_id"),128).trim()),"phone boot binding");
            lease=inside(text(v,"lease_path"),session);need(lease.getName().equals("lease.json"),"own diagnostic lease only");leaseSha=text(v,"lease_sha256");checkHash(lease,leaseSha);
            Map<String,Object>l=StrictJson.object(read(lease,4096));
            need(l.keySet().equals(new HashSet<String>(Arrays.asList("schema","nonce","app_uid","app_pid","app_start_ticks","boot_id","deadline_elapsed_ms")))&&text(l,"schema").equals(SCHEMA+".lease")
                &&text(l,"nonce").equals(nonce)&&number(l,"app_uid")==UID&&number(l,"app_pid")==app.pid&&number(l,"app_start_ticks")==app.start
                &&text(l,"boot_id").equals(boot)&&number(l,"deadline_elapsed_ms")==deadline,"exact App-owned diagnostic lease binding");
            admission=inside(text(v,"admission_path"),session);admissionSha=text(v,"admission_sha256");checkHash(admission,admissionSha);
            need(v.get("protected_files") instanceof Map,"protected files object");
            @SuppressWarnings("unchecked") Map<String,Object>pf=(Map<String,Object>)v.get("protected_files");protectedFiles=pf;
            for(String name:Arrays.asList("control-session.json","model/runtime-config.json","background-session.active.json","web-helper.active.json"))
                need(pf.containsKey(files.getPath()+"/"+name),"required product protected path: "+name);
            need(pf.size()>=4&&pf.size()<=64,"bounded protected files");protectedCheck();
            for(String name:Arrays.asList("control-session.interrupted.json","control-session.json.bak","control-session.json.new","runtime-settings/pending.json"))
                need(!new File(files,name).exists(),"pending product marker: "+name);
            String[]names=files.list();need(names!=null,"App private root listing");for(String name:names)need(!name.startsWith("control-session.recovery-pending-"),"pending product recovery");
        }
        void protectedCheck()throws Exception{
            for(Map.Entry<String,Object>e:protectedFiles.entrySet()){
                File p=inside(e.getKey(),files);
                if(e.getValue()==null){try{Os.lstat(p.getPath());throw new IllegalStateException("protected absent path appeared: "+p);}catch(android.system.ErrnoException ex){need(ex.errno==OsConstants.ENOENT,"absence read error");}}
                else {need(e.getValue() instanceof String,"protected file SHA or null required");checkHash(p,(String)e.getValue());}
            }
        }
        void live()throws Exception{
            need(SystemClock.elapsedRealtime()<deadline,"absolute diagnostic deadline reached");
            app.same(new Proc(app.pid));need(app.selinux.equals(read(new File("/proc/self/attr/current"),1024).trim()),"worker App context changed");
            privateDir(session);checkHash(request,sha);checkHash(lease,leaseSha);protectedCheck();
            need(sameStat(apkStat,installedFile(apk)),"installed APK changed during diagnostic");
        }
        String prompt(File p,String expectedSha)throws Exception{privateFile(p);return verifiedPromptBytes(bytes(p,65536),expectedSha);}
        Map<String,Object> binding()throws Exception{
            return map("schema",SCHEMA,"nonce",nonce,"app_uid",UID,"app_process",app.receipt(),
                "process_selinux_context",read(new File("/proc/self/attr/current"),1024).trim(),"boot_id",boot,"request_sha256",sha,
                "installed_apk_path",apk.getPath(),"installed_apk_sha256",apkSha,"native_directory",nativeDir.getPath(),
                "pack_sha256",PackPins.MANIFEST_SHA,"model_sha256",MODEL_SHA,"model_architecture","qwen35","experts_path",null,
                "soc_model",android.os.Build.SOC_MODEL,"dsp_arch_required","v79","hexagon_arch_option",79,
                "context_requested",context,"memory_budget_mib",budget,"memory_budget_is_dense_limit",false,"max_tokens",maxTokens,
                "deadline_elapsed_ms",deadline,"lease_sha256",leaseSha,"admission_receipt_sha256",admissionSha,
                "product_idle_gate_verified_by_bridge",false,"external_model_used",false,"tool_dispatch_attempted",false,
                "device_execution_qualified",false,"parent_guard_kind","Java identity guardian","parent_guard_poll_ms",250,
                "os_pdeathsig_installed",false);
        }
    }
    static final class Events implements AutoCloseable{
        final FileOutputStream out;Events(File p)throws Exception{out=newStream(p);}
        synchronized void event(String stage,Object value)throws Exception{
            out.write((StrictJson.write(map("elapsed_ms",SystemClock.elapsedRealtime(),"stage",stage,"value",value))+"\n").getBytes(StandardCharsets.UTF_8));out.flush();
        }
        public void close()throws Exception{out.getFD().sync();out.close();}
    }
    static void pack(Request r)throws Exception{
        Set<String>actual=new HashSet<String>();String[]names=r.nativeDir.list();need(names!=null,"installed native directory list");
        for(String n:names)if(n.startsWith("libm048")||n.equals("libm08t.so")||n.equals("libm08o.so")||n.equals("libm48.so"))actual.add(n);
        Set<String>expected=new HashSet<String>();
        for(String[]pin:PackPins.FILES){expected.add(pin[0]);File p=new File(r.nativeDir,pin[0]);StructStat st=installedFile(p);
            need(st.st_size==Long.parseLong(pin[1])&&hash(p).equals(pin[2])&&sameStat(st,installedFile(p)),"installed native pin differs: "+pin[0]);}
        need(actual.equals(expected),"exact 048 native subset required in the same installed directory");
    }
    static void noOtherEngine()throws Exception{
        String m=read(new File("/proc/self/maps"),1048576);
        need(!m.contains("/libggml")&&!m.contains("/libllama")&&!m.contains("/libm047")&&!m.contains("/libhepta_"),"another model runtime is mapped in this process");
    }
    static void cancel(Request r,String reason)throws Exception{
        File p=new File(r.session,"cancel.request");if(!p.exists())jsonNew(p,map("schema",SCHEMA+".cancel","nonce",r.nonce,"reason",reason,"elapsed_ms",SystemClock.elapsedRealtime()));
    }
    static void cancelCheck(Request r)throws Exception{
        r.live();need(!new File(r.session,"cancel.request").exists(),"owned diagnostic cancelled");
        need(SystemClock.elapsedRealtime()<r.deadline-CANCEL_RESERVE_MS,"cancel reserve reached");
    }
    static void work(Request r,String[]args)throws Exception{
        need(args.length==6,"worker exact parent binding argv");
        need("79".equals(System.getenv("GGML_HEXAGON_ARCH")),"reviewed explicit architecture option missing");
        need(r.nativeDir.getPath().equals(System.getenv("GGML_HEXAGON_LIBHTP_DIR")),"reviewed exact HTP directory option missing");
        final Proc parent=new Proc(Integer.parseInt(args[3]));
        need(parent.uid==UID&&parent.start==Long.parseLong(args[4])&&parent.argvSha.equals(args[5]),"current App parent identity mismatch");parent.normalApp();parent.same(r.app);
        Proc self=new Proc(android.os.Process.myPid());need(self.ppid==parent.pid&&self.uid==UID&&self.selinux.equals(parent.selinux),"actual normal App direct-child identity/domain relationship");
        Map<String,Object>claim=StrictJson.object(read(new File(r.session,"app-owner.claim.json"),16384));
        need(text(claim,"schema").equals(SCHEMA+".app-owner")&&text(claim,"nonce").equals(r.nonce)&&text(claim,"request_sha256").equals(r.sha)
                &&text(claim,"installed_apk_sha256").equals(r.apkSha)&&text(claim,"role").equals("normal_app_direct_parent")
                &&Boolean.FALSE.equals(claim.get("separate_supervisor_process")),"normal App owner claim binding");
        need(claim.get("process") instanceof Map,"normal App process receipt");
        @SuppressWarnings("unchecked") Map<String,Object>cp=(Map<String,Object>)claim.get("process");
        parent.matches(cp);
        final AtomicBoolean finished=new AtomicBoolean(false),startupAdmitted=new AtomicBoolean(false);
        final long startupDeadline=Math.min(r.deadline-CANCEL_RESERVE_MS,SystemClock.elapsedRealtime()+10000);
        Thread guardian=new Thread(()->{
            while(!finished.get()){
                try{parent.same(new Proc(parent.pid));r.live();need(startupAdmitted.get()||SystemClock.elapsedRealtime()<startupDeadline,"startup pipe handshake deadline");}
                catch(Exception ex){try{cancel(r,ex.toString());}catch(Exception ignored){}Runtime.getRuntime().halt(75);}
                try{Thread.sleep(250);}catch(InterruptedException ignored){return;}
            }
        },"mobi048-parent-deadline-guard");guardian.setDaemon(true);guardian.start();
        // The challenge arrives only through the stdin pipe of the actual attached Process.
        // No request, argv or file contains the challenge itself.
        String challenge=handshakeLine(System.in,65);need(challenge.matches("[0-9a-f]{64}"),"fixed 256-bit startup challenge");
        String challengeSha=digest(challenge.getBytes(StandardCharsets.US_ASCII));
        String identitySha=digest(StrictJson.write(self.receipt()).getBytes(StandardCharsets.UTF_8));
        jsonNew(new File(r.session,"worker-ready.json"),map("schema",SCHEMA+".ready","nonce",r.nonce,
            "request_sha256",r.sha,"challenge_sha256",challengeSha,"process",self.receipt(),"process_identity_sha256",identitySha));
        // The zero-byte create-only commit appears only after ready.json has been closed and fsynced.
        writeNew(new File(r.session,"worker-ready.commit"),new byte[0]);
        String expectedAck="ACK "+r.nonce+" "+r.sha+" "+identitySha+" "+challengeSha;
        need(handshakeLine(System.in,256).equals(expectedAck),"App startup ACK does not bind this worker/request");
        need(SystemClock.elapsedRealtime()<startupDeadline,"startup ACK arrived too late");r.live();startupAdmitted.set(true);
        Map<String,Object>result=r.binding();result.put("worker",self.receipt());result.put("parent",parent.receipt());
        result.put("startup_challenge_sha256",challengeSha);result.put("startup_process_identity_sha256",identitySha);
        result.put("actual_process_binding_method","direct Process stdin challenge and ACK");
        boolean initialized=false,loaded=false,prepared=false,unloaded=false,shutdown=false,nullReturned=false;
        boolean cancelled=false,jsonObject=false;String error=null,jsonError=null;int fragments=0,rawBytes=0;Long firstMs=null;
        LlamaEngine engine=null;long started=SystemClock.elapsedRealtime(),userStarted=0;double[]perf=null;Boolean truncated=null;
        StringBuilder rawText=new StringBuilder();
        try(Events ev=new Events(new File(r.session,"worker-events.jsonl"));FileOutputStream rawOut=newStream(new File(r.session,"raw.txt"))){
            try{
                jsonNew(new File(r.session,"worker-identity.json"),self.receipt());
                cancelCheck(r);pack(r);noOtherEngine();
                need(hash(r.model).equals(MODEL_SHA),"actual model SHA mismatch");cancelCheck(r);
                ev.event("preload_identity",self.receipt());
                System.load(new File(r.nativeDir,PackPins.ENTRY).getPath());noOtherEngine();
                engine=new LlamaEngine();ev.event("init_enter",null);engine.init(r.nativeDir.getPath());initialized=true;ev.event("init_return",null);cancelCheck(r);
                ev.event("load_enter",map("experts_path",null,"context_requested",r.context,"memory_budget_mib",r.budget));
                int rc=engine.load(r.model.getPath(),null,r.budget,r.context);ev.event("load_return",rc);need(rc==0,"native load return="+rc);loaded=true;cancelCheck(r);
                engine.setEnableThinkingNative(false);ev.event("prepare_enter",null);rc=engine.prepare();ev.event("prepare_return",rc);need(rc==0,"native prepare return="+rc);prepared=true;cancelCheck(r);
                String template=engine.chatTemplateNative();need(template!=null&&!template.trim().isEmpty(),"model has no chat template; raw prompt fallback refused");
                writeNew(new File(r.session,"chat-template.txt"),template.getBytes(StandardCharsets.UTF_8));ev.event("chat_template_sha256",digest(template.getBytes(StandardCharsets.UTF_8)));
                // One fresh worker, one complete original-template input. The pinned 0.4.8
                // dense/no-tools path accepts raw formatted UTF-8; its system-only call is
                // incompatible with this GGUF template's required real user message.
                String systemPrompt=r.prompt(r.system,r.systemSha),userPrompt=r.prompt(r.user,r.userSha);
                String formatted=DenseQwen35SingleTurnInput.format(MODEL_SHA,template,systemPrompt,userPrompt);
                writeNew(new File(r.session,"formatted-prompt.txt"),formatted.getBytes(StandardCharsets.UTF_8));
                result.put("native_input_mode",DenseQwen35SingleTurnInput.INPUT_MODE);
                result.put("input_template_sha256",DenseQwen35SingleTurnInput.TEMPLATE_SHA);
                result.put("input_system_sha256",r.systemSha);result.put("input_user_sha256",r.userSha);
                result.put("formatted_input_sha256",DenseQwen35SingleTurnInput.FORMATTED_SHA);
                result.put("formatted_input_bytes",195);result.put("input_renderer",DenseQwen35SingleTurnInput.RENDERER);
                result.put("native_system_only_call_attempted",false);result.put("single_turn_only",true);
                result.put("thinking_requested",false);result.put("native_tools_schema_supplied",false);
                ev.event("complete_chat_input_ready",map("template_sha256",DenseQwen35SingleTurnInput.TEMPLATE_SHA,
                    "system_sha256",r.systemSha,"user_sha256",r.userSha,"formatted_sha256",DenseQwen35SingleTurnInput.FORMATTED_SHA,
                    "bytes",195,"mode",DenseQwen35SingleTurnInput.INPUT_MODE));
                cancelCheck(r);engine.resetPerformanceStatsNative();userStarted=SystemClock.elapsedRealtime();
                ev.event("user_enter",DenseQwen35SingleTurnInput.FORMATTED_SHA);rc=engine.processUserPrompt(formatted,r.maxTokens);
                ev.event("user_return",rc);need(rc==0,"complete chat input return="+rc);
                for(int calls=0;calls<r.maxTokens+32;calls++){
                    cancelCheck(r);String chunk=engine.generateNextToken();
                    if(chunk==null){nullReturned=true;break;}
                    StrictJson.unicode(chunk);byte[]part=chunk.getBytes(StandardCharsets.UTF_8);need(rawBytes+part.length<=OUTPUT_LIMIT,"native output byte limit");
                    if(part.length>0&&firstMs==null)firstMs=SystemClock.elapsedRealtime()-userStarted;
                    rawOut.write(part);rawOut.flush();rawText.append(chunk);rawBytes+=part.length;fragments++;
                }
                need(nullReturned,"generation call bound reached");
                perf=engine.readPerformanceStatsNative();need(perf!=null&&perf.length==5,"native performance vector shape");
                for(double d:perf)need(!Double.isNaN(d)&&!Double.isInfinite(d),"native nonfinite performance value");
                truncated=engine.wasContextTruncatedNative();
                try{StrictJson.object(rawText.toString());jsonObject=true;}catch(Exception ex){jsonError=ex.toString();}
                writeNew(new File(r.session,"loaded-maps.txt"),bytes(new File("/proc/self/maps"),1048576));
            }catch(Throwable ex){error=ex.toString();cancelled=new File(r.session,"cancel.request").exists()||SystemClock.elapsedRealtime()>=r.deadline-CANCEL_RESERVE_MS;ev.event("error",error);}
            finally{
                // All JNI lifecycle calls remain on this thread. Dense cancel is not a cross-thread abort API.
                if(prepared&&error!=null)try{engine.nativeCancelGeneration();ev.event("cancel_return",null);}catch(Throwable ex){ev.event("cancel_error",ex.toString());}
                if(loaded)try{ev.event("unload_enter",null);engine.unload();unloaded=true;ev.event("unload_return",null);}catch(Throwable ex){ev.event("unload_error",ex.toString());if(error==null)error=ex.toString();}
                if(initialized)try{engine.shutdown();shutdown=true;ev.event("shutdown_return",null);}catch(Throwable ex){ev.event("shutdown_error",ex.toString());if(error==null)error=ex.toString();}
                rawOut.getFD().sync();
            }
            result.put("initialized",initialized);result.put("loaded",loaded);result.put("prepared",prepared);result.put("unload_returned",unloaded);result.put("shutdown_returned",shutdown);result.put("error",error);result.put("cancelled",cancelled);
            result.put("elapsed_ms",SystemClock.elapsedRealtime()-started);result.put("first_nonempty_fragment_after_user_ms",firstMs);result.put("non_null_fragments",fragments);result.put("raw_bytes",rawBytes);result.put("raw_sha256",digest(rawText.toString().getBytes(StandardCharsets.UTF_8)));
            result.put("native_null_returned",nullReturned);result.put("native_termination_ambiguous",nullReturned);result.put("native_null_may_mean",Arrays.asList("end_token","token_limit","decode_failure"));
            result.put("json_object_syntax_valid",jsonObject);result.put("json_parse_error",jsonError);result.put("tool_schema_validated",false);result.put("grammar_constrained",false);
            result.put("context_truncated_api_value",truncated);result.put("context_integrity_independently_verified",false);
            if(perf!=null){List<Double>v=new ArrayList<Double>();for(double d:perf)v.add(d);result.put("native_performance_raw",v);result.put("native_performance_dense_fields",Arrays.asList("prefill_ms","prefill_tokens","decode_ms","decode_tokens","unused_minus_one"));}
            result.put("hardware_backend_independently_verified",false);result.put("native_success_claimed",false);
            r.protectedCheck();result.put("protected_files_unchanged",true);ev.event("terminal",result);jsonNew(new File(r.session,"worker-result.json"),result);finished.set(true);guardian.interrupt();
        }finally{finished.set(true);guardian.interrupt();}
        System.out.println(StrictJson.write(result));
        if(error!=null||!unloaded||!shutdown)System.exit(71);
    }
    static String handshakeLine(java.io.InputStream in,int maximum)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        for(int i=0;i<maximum;i++){
            int value=in.read();need(value>=0,"startup pipe EOF");
            if(value=='\n')return new String(out.toByteArray(),StandardCharsets.US_ASCII);
            need(value>=32&&value<=126,"startup pipe is bounded ASCII");out.write(value);
        }
        throw new IllegalStateException("startup pipe line length exceeded");
    }
    /** Called only by the normal Application's admitted diagnostic manager; starts no process. */
    public static final class Prepared {
        public final File session,request,stdout,stderr;public final String nonce,requestSha,apkSha,appSelinux;
        public final long deadline;private final File apk,nativeDir;private final Proc app;
        private boolean startupAttempted;private String startupChallengeSha;private Map<String,Object>startupWorker;
        Prepared(File run,File req,String id,String sha,String codeSha,File code,File libs,Proc owner,long end){
            session=run;request=req;nonce=id;requestSha=sha;apkSha=codeSha;apk=code;nativeDir=libs;app=owner;appSelinux=owner.selinux;deadline=end;
            stdout=new File(run,"stdout.log");stderr=new File(run,"stderr.log");
        }
        public Map<String,Object> appIdentity(){return app.receipt();}
        public Map<String,Object> workerIdentity(){need(startupWorker!=null,"worker startup not verified");return new LinkedHashMap<String,Object>(startupWorker);}
        public String startupChallengeSha(){need(startupChallengeSha!=null,"worker startup not verified");return startupChallengeSha;}
        public void bindStartedChild(Process child,java.util.function.BooleanSupplier cancelled)throws Exception{
            need(!startupAttempted&&child!=null&&cancelled!=null,"one startup handshake for the actual returned Process");startupAttempted=true;
            app.same(new Proc(android.os.Process.myPid()));
            byte[]random=new byte[32];new java.security.SecureRandom().nextBytes(random);
            String challenge=hex(random);Arrays.fill(random,(byte)0);
            String challengeSha=digest(challenge.getBytes(StandardCharsets.US_ASCII));
            long end=Math.min(deadline-CANCEL_RESERVE_MS,SystemClock.elapsedRealtime()+10000);
            File commit=new File(session,"worker-ready.commit"),ready=new File(session,"worker-ready.json");
            need(!commit.exists()&&!ready.exists(),"startup ready paths must be initially absent");
            try(java.io.OutputStream pipe=child.getOutputStream()){
                need(!cancelled.getAsBoolean()&&child.isAlive(),"cancelled or exited before startup challenge");
                pipe.write((challenge+"\n").getBytes(StandardCharsets.US_ASCII));pipe.flush();
                while(!commit.exists()){
                    need(SystemClock.elapsedRealtime()<end,"App startup handshake deadline");
                    need(!cancelled.getAsBoolean(),"App cancelled startup handshake");
                    need(!child.waitFor(25,java.util.concurrent.TimeUnit.MILLISECONDS),"attached worker exited before ready");
                }
                need(privateFile(commit).st_size==0,"exact startup publication marker");privateFile(ready);
                Map<String,Object>value=StrictJson.object(read(ready,16384));
                need(value.keySet().equals(new HashSet<String>(Arrays.asList("schema","nonce","request_sha256","challenge_sha256","process","process_identity_sha256"))),"exact ready schema");
                need(text(value,"schema").equals(SCHEMA+".ready")&&text(value,"nonce").equals(nonce)
                    &&text(value,"request_sha256").equals(requestSha)&&text(value,"challenge_sha256").equals(challengeSha),"ready is not from this Process stdin challenge");
                need(value.get("process") instanceof Map,"ready process identity");
                @SuppressWarnings("unchecked") Map<String,Object>identity=(Map<String,Object>)value.get("process");
                String identitySha=digest(StrictJson.write(identity).getBytes(StandardCharsets.UTF_8));
                need(identitySha.equals(text(value,"process_identity_sha256")),"ready process identity digest");
                Proc actual=new Proc(Math.toIntExact(number(identity,"pid")));actual.matches(identity);
                need(actual.ppid==app.pid&&actual.uid==UID&&actual.selinux.equals(app.selinux),"actual worker direct-parent UID/domain");
                String[]argv=read(new File("/proc/"+actual.pid+"/cmdline"),65536).split(java.util.regex.Pattern.quote(String.valueOf((char)0)),-1);
                List<String>tokens=Arrays.asList(argv);need(tokens.contains(AppOwnedBridgeMain.class.getName())&&tokens.contains(request.getPath())
                    &&tokens.contains(requestSha),"actual worker argv does not contain the exact bound entry/request");
                app.same(new Proc(app.pid));actual.same(new Proc(actual.pid));
                need(SystemClock.elapsedRealtime()<end&&!cancelled.getAsBoolean()&&child.isAlive(),"startup changed before ACK");
                String ack="ACK "+nonce+" "+requestSha+" "+identitySha+" "+challengeSha+"\n";
                pipe.write(ack.getBytes(StandardCharsets.US_ASCII));pipe.flush();
                startupWorker=new LinkedHashMap<String,Object>(identity);startupChallengeSha=challengeSha;
            }
        }
        public ProcessBuilder processBuilder()throws Exception{
            app.same(new Proc(android.os.Process.myPid()));need(android.os.Process.myPid()==app.pid,"only the bound normal App may launch its worker");
            List<String>cmd=Arrays.asList("/system/bin/app_process64","/system/bin",AppOwnedBridgeMain.class.getName(),"worker",
                request.getPath(),requestSha,Integer.toString(app.pid),Long.toString(app.start),app.argvSha);
            ProcessBuilder pb=new ProcessBuilder(cmd);pb.directory(session);Map<String,String>env=pb.environment();
            for(String key:new ArrayList<String>(env.keySet()))if(key.equals("LD_PRELOAD")||key.equals("LD_AUDIT")||key.startsWith("GGML_")||key.startsWith("LLAMA_")
                    ||key.startsWith("ADSP_")||key.startsWith("MOBI_")||key.startsWith("GENIEX_")||key.equals("HEPTA_LOCAL_NATIVE_LIB_DIR"))env.remove(key);
            env.put("CLASSPATH",apk.getPath());env.put("LD_LIBRARY_PATH",nativeDir.getPath());
            env.put("GGML_HEXAGON_ARCH","79");env.put("GGML_HEXAGON_LIBHTP_DIR",nativeDir.getPath());env.put("TMPDIR",session.getPath());
            writeNew(stdout,new byte[0]);writeNew(stderr,new byte[0]);pb.redirectOutput(stdout);pb.redirectError(stderr);return pb;
        }
        public void requestCancel(String reason)throws Exception{
            File p=new File(session,"cancel.request");if(!p.exists())jsonNew(p,map("schema",SCHEMA+".cancel","nonce",nonce,"reason",reason,"elapsed_ms",SystemClock.elapsedRealtime()));
        }
    }
    public static Prepared prepare(android.content.Context context,String nonce,Map<String,Object> admission)throws Exception{
        need(android.os.Process.myUid()==UID&&PACKAGE.equals(context.getPackageName()),"normal installed App required");
        Proc app=new Proc(android.os.Process.myPid());app.normalApp();need(nonce.matches("[0-9a-f]{32}"),"run nonce");
        android.content.pm.ApplicationInfo ai=context.getApplicationInfo();
        android.content.pm.ApplicationInfo actual=context.getPackageManager().getApplicationInfo(PACKAGE,0);
        need(ai.uid==UID&&actual.uid==UID&&ai.sourceDir.equals(actual.sourceDir)&&ai.nativeLibraryDir.equals(actual.nativeLibraryDir)
                &&(actual.splitSourceDirs==null||actual.splitSourceDirs.length==0),"current unsplit installed package binding");
        File files=canonical(context.getFilesDir().getCanonicalPath());need(files.equals(new File(APP_FILES).getCanonicalFile()),"exact App files root");
        StructStat fs=Os.lstat(files.getPath());need(OsConstants.S_ISDIR(fs.st_mode)&&fs.st_uid==UID,"actual App-owned files directory");
        File base=new File(files,"mobi048-app-owned");if(!base.exists())Os.mkdir(base.getPath(),0700);privateDir(base);
        File session=new File(base,nonce);privateDir(session);String[]existing=session.list();need(existing!=null&&existing.length==0,"fresh manager-reserved session required");
        File apk=canonical(actual.sourceDir);need(apk.getName().equals("base.apk"),"base APK only");StructStat st=installedFile(apk);installedDir(apk.getParentFile());
        File libs=canonical(actual.nativeLibraryDir);installedDir(libs);need(libs.equals(new File(apk.getParentFile(),"lib/arm64").getCanonicalFile()),"same installed native directory");
        String apkSha=hash(apk);need(sameStat(st,installedFile(apk)),"APK changed during preflight hash");
        File system=new File(session,"system.txt"),user=new File(session,"user.txt");
        byte[]sys=SMOKE_SYSTEM.getBytes(StandardCharsets.UTF_8),usr=SMOKE_USER.getBytes(StandardCharsets.UTF_8);
        writeNew(system,sys);writeNew(user,usr);
        Map<String,Object>protectedFiles=new LinkedHashMap<String,Object>();
        for(String name:Arrays.asList("control-session.json","model/runtime-config.json","background-session.active.json","web-helper.active.json",
                "control-session.interrupted.json","control-session.json.bak","control-session.json.new","model/runtime-config.json.bak",
                "model/runtime-config.json.new","runtime-settings/pending.json")){
            File p=new File(files,name);
            try{privateFile(p);protectedFiles.put(p.getPath(),hash(p));}
            catch(android.system.ErrnoException ex){need(ex.errno==OsConstants.ENOENT,"protected file read failed");protectedFiles.put(p.getPath(),null);}
        }
        String boot=read(new File("/proc/sys/kernel/random/boot_id"),128).trim();
        long issued=SystemClock.elapsedRealtime(),deadline=issued+120000;
        File lease=new File(session,"lease.json");jsonNew(lease,map("schema",SCHEMA+".lease","nonce",nonce,"app_uid",UID,
            "app_pid",app.pid,"app_start_ticks",app.start,"boot_id",boot,"deadline_elapsed_ms",deadline));
        File adm=new File(session,"admission.json");jsonNew(adm,admission);
        File req=new File(session,"request.json");
        Map<String,Object>v=map("schema",SCHEMA+".request","nonce",nonce,"files_dir",files.getPath(),"session_dir",session.getPath(),
            "native_dir",libs.getPath(),"installed_apk_path",apk.getPath(),"installed_apk_sha256",apkSha,"installed_apk_bytes",st.st_size,
            "app_process",app.receipt(),"model_path",files.getPath()+"/model/Qwen3.5-4B-Q4_0.gguf","model_sha256",MODEL_SHA,"model_bytes",MODEL_BYTES,
            "system_path",system.getPath(),"system_sha256",digest(sys),"user_path",user.getPath(),"user_sha256",digest(usr),
            "context_tokens",4096,"memory_budget_mib",4096,"max_tokens",128,"hexagon_arch",79,
            "issued_elapsed_ms",issued,"deadline_elapsed_ms",deadline,"boot_id",boot,
            "lease_path",lease.getPath(),"lease_sha256",hash(lease),"admission_path",adm.getPath(),"admission_sha256",hash(adm),"protected_files",protectedFiles);
        jsonNew(req,v);String sha=hash(req);
        jsonNew(new File(session,"app-owner.claim.json"),map("schema",SCHEMA+".app-owner","nonce",nonce,"request_sha256",sha,
            "process",app.receipt(),"installed_apk_sha256",apkSha,"role","normal_app_direct_parent","separate_supervisor_process",false));
        return new Prepared(session,req,nonce,sha,apkSha,apk,libs,app,deadline);
    }
    /** Read-only current normal-App identity for the explicit recovery path; does not load any native library. */
    public static Map<String,Object> recoveryOwnerSnapshot()throws Exception{
        Proc current=new Proc(android.os.Process.myPid());current.normalApp();
        return map("process",current.receipt(),"boot_id",read(new File("/proc/sys/kernel/random/boot_id"),128).trim());
    }
    public static void main(String[]args){
        try{
            need(args.length==6&&args[0].equals("worker"),"usage: worker request.json request_sha256 app_pid app_start_ticks app_argv_sha256");
            Request r=new Request(args[1],args[2]);work(r,args);
        }catch(Throwable ex){System.err.println(SCHEMA+" failure: "+ex);System.exit(70);}
    }
}
