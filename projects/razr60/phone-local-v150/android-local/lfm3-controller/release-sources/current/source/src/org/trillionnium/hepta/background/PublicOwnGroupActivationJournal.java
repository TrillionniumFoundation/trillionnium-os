package org.trillionnium.hepta.background;

import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.json.JSONObject;

/** Root-owned, create-only activation receipts. This stores no key or instruction text.
 * There is no delete, overwrite, adoption, retry, permission grant or lease renewal. */
final class PublicOwnGroupActivationJournal implements PublicOwnGroupActivation.Journal {
    private final PublicOwnGroupActivation.Binding binding;
    private final File root;
    private final IntSupplier actualCalls;
    private final Supplier<PublicOwnGroupActivation.Census> lastCall;
    private StructStat identity;
    private boolean claimStarted,claimDurable,attemptStarted,attemptDurable,finishStarted,finishDurable;
    private String claimSha,attemptSha,resultSha;
    PublicOwnGroupActivationJournal(PublicOwnGroupActivation.Binding binding,IntSupplier actualCalls,
            Supplier<PublicOwnGroupActivation.Census> lastCall)throws IOException{
        if(binding==null||actualCalls==null||lastCall==null)throw new IOException("PUBLIC_ACTIVATION_JOURNAL_INPUT");
        this.binding=binding;this.actualCalls=actualCalls;this.lastCall=lastCall;
        root=new File("/data/local/tmp/hepta-bg-activation-"+binding.generation);
        if(!root.getCanonicalFile().equals(root))throw new IOException("PUBLIC_ACTIVATION_JOURNAL_PATH");
    }
    public synchronized boolean claim(PublicOwnGroupActivation.Binding current,PublicOwnGroupActivation.Census before)throws Exception{
        need(current==binding&&!claimStarted,"PUBLIC_ACTIVATION_CLAIM_REUSED");claimStarted=true;
        need(android.os.Process.myUid()==0,"PUBLIC_ACTIVATION_ROOT_JOURNAL_REQUIRED");
        try{Os.mkdir(root.getPath(),0700);}catch(ErrnoException exists){if(exists.errno==OsConstants.EEXIST)return false;throw exists;}
        identity=Os.lstat(root.getPath());requireDirectory(identity);
        claimSha=publish("claim.json",common().put("stage","CLAIMED_BEFORE_WAKE").put("claimed_elapsed_ms",SystemClock.elapsedRealtime())
                .put("before",new JSONObject(before.evidence())));claimDurable=true;return true;
    }
    public synchronized void attempt(PublicOwnGroupActivation.Binding current,PublicOwnGroupActivation.Census before)throws Exception{
        need(current==binding&&claimDurable&&!attemptStarted&&!finishStarted,"PUBLIC_ACTIVATION_ATTEMPT_REUSED");attemptStarted=true;
        attemptSha=publish("attempt.json",common().put("stage","ATTEMPT_DURABLE_BEFORE_API").put("recorded_elapsed_ms",SystemClock.elapsedRealtime())
                .put("maximum_external_calls",1).put("before_call",new JSONObject(before.evidence())));attemptDurable=true;
    }
    public synchronized void finish(PublicOwnGroupActivation.Result result)throws Exception{
        need(result.binding==binding&&claimDurable&&!finishStarted,"PUBLIC_ACTIVATION_FINISH_REUSED");finishStarted=true;
        PublicOwnGroupActivation.Census actual=lastCall.get();
        resultSha=publish("result.json",new JSONObject(result.evidence()).put("stage",result.outcome)
                .put("finished_elapsed_ms",SystemClock.elapsedRealtime()).put("actual_scoped_wake_calls",calls())
                .put("last_call_census",actual==null?JSONObject.NULL:new JSONObject(actual.evidence()))
                .put("global_or_default_wake",false).put("claim_sha256",claimSha)
                .put("attempt_sha256",attemptSha==null?JSONObject.NULL:attemptSha));finishDurable=true;
    }
    private JSONObject common()throws Exception{return new JSONObject(binding.evidence()).put("actual_scoped_wake_calls",calls()).put("global_or_default_wake",false);}
    private int calls()throws IOException{int value=actualCalls.getAsInt();need(value==0||value==1,"PUBLIC_ACTIVATION_MULTIPLE_API_CALLS");return value;}
    synchronized Map<String,Object> evidence(){Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",PublicOwnGroupActivation.SCHEMA);out.put("scope_sha256",binding.scopeSha256);out.put("generation",binding.generation);
        out.put("journal_directory",root.getPath());out.put("claim_publication_started",claimStarted);out.put("claim_durable",claimDurable);
        out.put("attempt_publication_started",attemptStarted);out.put("attempt_durable",attemptDurable);
        out.put("finish_publication_started",finishStarted);out.put("finish_durable",finishDurable);
        out.put("claim_sha256",claimSha);out.put("attempt_sha256",attemptSha);out.put("result_sha256",resultSha);
        out.put("actual_scoped_wake_calls",actualCalls.getAsInt());out.put("global_or_default_wake",false);
        out.put("original_lease_verified",false);out.put("business_success",false);out.put("resource_absence_proven",false);return out;
    }
    private String publish(String filename,JSONObject value)throws Exception{
        need(filename.equals("claim.json")||filename.equals("attempt.json")||filename.equals("result.json"),"PUBLIC_ACTIVATION_JOURNAL_FILENAME");
        directoryUnchanged();byte[] bytes=(value.toString()+"\n").getBytes(StandardCharsets.UTF_8);
        need(bytes.length>0&&bytes.length<=131072,"PUBLIC_ACTIVATION_JOURNAL_BOUND");File path=new File(root,filename);
        FileDescriptor fd=Os.open(path.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
        StructStat opened;
        try{
            opened=Os.fstat(fd);need(OsConstants.S_ISREG(opened.st_mode)&&opened.st_uid==0&&opened.st_nlink==1&&(opened.st_mode&0777)==0600,"PUBLIC_ACTIVATION_JOURNAL_FILE_IDENTITY");
            int at=0;while(at<bytes.length){int n=Os.write(fd,bytes,at,bytes.length-at);need(n>0,"PUBLIC_ACTIVATION_JOURNAL_SHORT_WRITE");at+=n;}
            Os.fsync(fd);StructStat after=Os.fstat(fd);need(same(opened,after)&&after.st_size==bytes.length,"PUBLIC_ACTIVATION_JOURNAL_CHANGED");
        }finally{Os.close(fd);}
        directoryUnchanged();StructStat linked=Os.lstat(path.getPath());need(same(opened,linked)&&linked.st_size==bytes.length,"PUBLIC_ACTIVATION_JOURNAL_PATH_CHANGED");
        FileDescriptor dir=Os.open(root.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        try{StructStat current=Os.fstat(dir);requireDirectory(current);need(same(identity,current),"PUBLIC_ACTIVATION_DIRECTORY_CHANGED");Os.fsync(dir);}
        finally{Os.close(dir);}
        directoryUnchanged();return sha(bytes);
    }
    private void directoryUnchanged()throws Exception{need(identity!=null,"PUBLIC_ACTIVATION_DIRECTORY_UNBOUND");StructStat current=Os.lstat(root.getPath());
        requireDirectory(current);need(same(identity,current)&&root.getCanonicalFile().equals(root),"PUBLIC_ACTIVATION_DIRECTORY_CHANGED");}
    private static void requireDirectory(StructStat s)throws IOException{need(OsConstants.S_ISDIR(s.st_mode)&&s.st_uid==0&&(s.st_mode&0777)==0700,"PUBLIC_ACTIVATION_DIRECTORY_OWNER_MODE");}
    private static boolean same(StructStat a,StructStat b){return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid&&a.st_gid==b.st_gid&&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink;}
    private static String sha(byte[] bytes)throws Exception{byte[] out=MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder text=new StringBuilder();
        for(byte b:out)text.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return text.toString();}
    private static void need(boolean condition,String code)throws IOException{if(!condition)throw new IOException(code);}
}
