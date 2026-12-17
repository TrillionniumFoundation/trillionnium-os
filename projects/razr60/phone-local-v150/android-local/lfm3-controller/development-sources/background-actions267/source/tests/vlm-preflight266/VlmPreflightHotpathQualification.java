package org.trillionnium.hepta.local;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.trillionnium.hepta.mobi048.StrictJson;
import org.trillionnium.hepta.local.LocalInference.CurrentFrame;
/** Exact production methods; explicit HOST lease, clock, NIO and inert-launch ports. */
public final class VlmPreflightHotpathQualification {
 static final String TASK="1".repeat(32),OBS="2".repeat(32),PKG="com.example.calculator",OWNER="用计算器计算251×37，并读出结果";
 static int checks,cases;static Path out;static final List<String> names=new ArrayList<>();
 interface Op {void run()throws Exception;} interface Hook {void run(VlmPreflightHotpathQualification x,int n)throws Exception;}
 static final class System {static long now;static long nanoTime(){return now;}}
 private Task task;private Round round;int full,hashed,launches;boolean frameLive=true;Hook duringFull;
 Path dir,model;List<Path> inputs=new ArrayList<>();List<String> hashes=new ArrayList<>();
 private static final class Task {
  final String taskId=TASK;Round current;boolean ending,failed,lease=true,cancelled;
  String ownerSha256,backgroundGeneration;Integer displayId;
  boolean currentLease(){return lease;}boolean cancelRequested(){return cancelled;}
 }
 private static final class Round {
  final Task owner;CurrentFrame frame;final DecisionGrammar grammar;final long submitted,deadline;
  final List<FileIdentity> runtimeFiles=new ArrayList<>(),modelFiles=new ArrayList<>();
  Round(Task t,CurrentFrame f,DecisionGrammar g){owner=t;frame=f;grammar=g;submitted=System.nanoTime();deadline=submitted+45_000_000_000L;}
 }
 private static final class StructStat {
  final long st_dev,st_ino,st_size,st_uid,st_mode,st_nlink,st_mtime,st_ctime;
  StructStat(Map<String,Object> a){st_dev=n(a,"dev");st_ino=n(a,"ino");st_size=n(a,"size");st_uid=n(a,"uid");
   st_mode=n(a,"mode");st_nlink=n(a,"nlink");st_mtime=((FileTime)a.get("lastModifiedTime")).to(TimeUnit.SECONDS);st_ctime=((FileTime)a.get("ctime")).to(TimeUnit.SECONDS);}
  static long n(Map<String,Object>a,String k){return ((Number)a.get(k)).longValue();}
 }
 private static final class Os {static StructStat lstat(String p)throws Exception{
  return new StructStat(Files.readAttributes(Path.of(p),"unix:*",LinkOption.NOFOLLOW_LINKS));}}
 private static final class MobiMindPrivateFiles {
  static final class Read {final File path;final StructStat stat;final byte[] bytes;
   Read(File p,StructStat s,byte[]b){path=p;stat=s;bytes=b;}
   void unchangedPath()throws Exception{need(same(stat,Os.lstat(path.getPath())),"input path changed");}}
  static Read read(File p,int max,boolean owned)throws Exception{
   need(p.getAbsoluteFile().equals(p.getCanonicalFile()),"HOST path alias");
   StructStat s=Os.lstat(p.getPath());need((s.st_mode&0170000)==0100000&&s.st_nlink==1&&s.st_size<=max,"HOST bounded regular single-link file");
   byte[]b=Files.readAllBytes(p.toPath());need(b.length==s.st_size&&same(s,Os.lstat(p.getPath())),"HOST file changed during read");return new Read(p,s,b);
  }
 }
    private static void validateFrame(Task value,CurrentFrame frame,DecisionGrammar grammar) {
        if(!value.taskId.equals(frame.taskId)||grammar.authorization==null
                ||!value.taskId.equals(grammar.authorization.taskId)
                ||!frame.observationId.equals(grammar.observationId)||!frame.packageName.equals(grammar.currentPackage)
                ||!frame.ownerSha256.equals(grammar.authorization.authorization.instructionSha256)
                ||!frame.ownerSha256.equals(MobiMindContract.sha(frame.taskOwnerEvidence()))
                ||!grammar.sha256.equals(MobiMindContract.sha(grammar.text.getBytes(StandardCharsets.UTF_8))))
            throw new IllegalArgumentException("frame, original owner and current grammar differ");
        try{grammar.authorization.authorization.requireOwner(MobiMindContract.utf8(frame.taskOwnerEvidence()));}
        catch(Exception invalid){throw new IllegalArgumentException("original task owner differs",invalid);}
        if(value.ownerSha256==null){
            value.ownerSha256=frame.ownerSha256;value.backgroundGeneration=frame.backgroundGeneration;
            value.displayId=frame.displayId;
        }else if(!value.ownerSha256.equals(frame.ownerSha256)
                ||!value.backgroundGeneration.equals(frame.backgroundGeneration)||value.displayId.intValue()!=frame.displayId)
            throw new IllegalArgumentException("task frame migrated to a different owner/display generation");
    }
    private void requireCurrent(Round round,boolean beforeDeadline)throws Exception{
        requireRequestIdentity(round,beforeDeadline);
        round.frame.requireCurrent();
        requireRequestIdentity(round,beforeDeadline);
    }
    private Map<String,Object> runtime(Round round,File dir,String name,long size,String sha)throws Exception{
        requireRequestIdentity(round,true);need(size>0&&size<=Integer.MAX_VALUE,"runtime size bound");
        File path=new File(dir,name);MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,(int)size,false);
        String actual=MobiMindContract.sha(read.bytes);
        need(read.bytes.length==size&&sha.equals(actual),"installed runtime hash differs: "+name);
        read.unchangedPath();round.runtimeFiles.add(new FileIdentity(path,read.stat));
        Map<String,Object> out=new LinkedHashMap<>();out.put("file",name);out.put("bytes",size);out.put("sha256",actual);return out;
    }
    private static final class FileIdentity {
        final File path;final StructStat stat;
        FileIdentity(File path,StructStat stat){this.path=path;this.stat=stat;}
        void verify()throws Exception{
            need(path.getAbsoluteFile().equals(path.getCanonicalFile())&&same(stat,Os.lstat(path.getPath())),
                    "pinned file metadata changed");
        }
    }
    private static boolean same(StructStat a,StructStat b){
        return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_size==b.st_size&&a.st_uid==b.st_uid
                &&a.st_mode==b.st_mode&&a.st_nlink==b.st_nlink&&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime;
    }
    private void requireRequestIdentity(Round round,boolean beforeDeadline)throws Exception{
        Task value=round.owner;
        need(task==value&&value.current==round&&!value.ending&&!value.failed
                &&value.currentLease()&&!value.cancelRequested(),"visual task no longer current");
        validateFrame(value,round.frame,round.grammar);
        if(beforeDeadline)need(System.nanoTime()<round.deadline,"original visual request deadline expired");
    }
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
 static void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void refuses(Op op)throws Exception{checks++;try{op.run();}catch(IOException|IllegalArgumentException|IllegalStateException expected){return;}throw new AssertionError("missing refusal");}
 static void one(String name,Op op)throws Exception{op.run();cases++;names.add(name);}
 static VlmPreflightHotpathQualification fresh()throws Exception{
  System.now=1_000_000_000L;VlmPreflightHotpathQualification x=new VlmPreflightHotpathQualification();x.task=new Task();x.dir=Files.createTempDirectory(out,"case-");
  for(int i=0;i<10;i++){Path p=x.dir.resolve("lib-"+i+".so");byte[]b=("actual host pin "+i).getBytes(StandardCharsets.UTF_8);Files.write(p,b);x.inputs.add(p);x.hashes.add(MobiMindContract.sha(b));}
  x.model=x.dir.resolve("model.gguf");Files.writeString(x.model,"metadata test");
  TaskAuthorization.Frame auth=TaskAuthorization.parse(OWNER).bind(TASK).frame();
  ObservedTargetLabels l=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,OBS,PKG,Collections.emptyMap());
  ObservedAppLabels a=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,OBS,PKG,Collections.emptyMap());
  DecisionGrammar g=DecisionGrammar.createGeneralApp(OBS,PKG,Collections.emptySet(),Collections.emptySet(),Collections.emptyMap(),l,a,auth,true);
  CurrentFrame f=x.frame(OBS,auth.authorization.instructionSha256);validateFrame(x.task,f,g);
  x.round=new Round(x.task,f,g);x.task.current=x.round;
  x.round.modelFiles.add(new FileIdentity(x.model.toFile(),Os.lstat(x.model.toString())));return x;
 }
 CurrentFrame frame(String obs,String ownerSha){
  return new CurrentFrame(dir.resolve("host-frame.png").toFile(),TASK,ownerSha,obs,"owned-background-generation",PKG,"a".repeat(64),
   1000,2000,637,31,0,1,OWNER.getBytes(StandardCharsets.UTF_8),()->{full++;if(duringFull!=null)duringFull.run(this,full);need(frameLive,"HOST live frame changed");});
 }
 /** Same boundary order as unchanged executeResident/preflight/launchResident.
  * This harness never launches a process; launch is only the final counter. */
 void pipeline(Hook perFile,Hook postBatch,Hook preLaunch)throws Exception{
  requireCurrent(round,true);
  for(int i=0;i<inputs.size();i++){Path p=inputs.get(i);runtime(round,p.getParent().toFile(),p.getFileName().toString(),Files.size(p),hashes.get(i));hashed++;if(perFile!=null)perFile.run(this,i+1);}
  if(postBatch!=null)postBatch.run(this,hashed);requireCurrent(round,true);
  for(FileIdentity s:round.runtimeFiles)s.verify();for(FileIdentity s:round.modelFiles)s.verify();
  if(preLaunch!=null)preLaunch.run(this,hashed);requireCurrent(round,true);launches++;
 }
 static void swap(Path p)throws Exception{Path q=p.resolveSibling("replacement-"+p.getFileName());Files.write(q,Files.readAllBytes(p));Files.move(q,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
 static void middle(String label,Hook mutation)throws Exception{one(label,()->{
  VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline((f,n)->{if(n==3)mutation.run(f,n);},null,null));ok(x.hashed==3&&x.launches==0,label);});}

 public static void main(String[] args)throws Exception{
  out=Path.of(args[0]);Files.createDirectories(out);boolean baseline=Boolean.parseBoolean(args[1]);
  one("ten_actual_runtime_pins_and_fixed_boundary_checks",()->{
   VlmPreflightHotpathQualification x=fresh();long d=x.round.deadline;x.pipeline(null,null,null);
   ok(x.hashed==10,"ten hashes");ok(x.round.runtimeFiles.size()==10,"ten verified identities");
   ok(x.full==(baseline?13:3),"full live-frame call count");ok(x.launches==1,"only inert launch counter");
   ok(d==x.round.deadline&&d-x.round.submitted==45_000_000_000L,"original 45 second deadline unchanged");
  });
  if(!baseline){
   middle("cancel_during_batch",(x,n)->x.task.cancelled=true);
   middle("deadline_during_batch",(x,n)->System.now=x.round.deadline);
   middle("task_replaced_during_batch",(x,n)->x.task=new Task());
   middle("round_replaced_during_batch",(x,n)->x.task.current=null);
   middle("lease_lost_during_batch",(x,n)->x.task.lease=false);
   middle("task_ending_during_batch",(x,n)->x.task.ending=true);
   middle("task_failed_during_batch",(x,n)->x.task.failed=true);
   middle("observation_identity_changed_during_batch",(x,n)->x.round.frame=x.frame("9".repeat(32),x.task.ownerSha256));
   middle("owner_identity_changed_during_batch",(x,n)->x.round.frame=x.frame(OBS,"b".repeat(64)));
   middle("background_identity_changed_during_batch",(x,n)->x.task.backgroundGeneration="different-generation");
   one("live_frame_change_during_batch_rejected_at_post_boundary",()->{
    VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline((f,n)->{if(n==3)f.frameLive=false;},null,null));
    ok(x.hashed==10&&x.full==2&&x.launches==0,"read-only batch finishes but no launch");
   });
   one("live_frame_change_before_launch_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline(null,null,(f,n)->f.frameLive=false));
    ok(x.full==3&&x.launches==0,"launch live frame boundary");
   });
   one("runtime_same_size_wrong_sha_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();byte[] b=Files.readAllBytes(x.inputs.get(0));b[0]^=1;Files.write(x.inputs.get(0),b);
    refuses(()->x.pipeline(null,null,null));ok(x.hashed==0&&x.launches==0,"actual SHA rejects changed bytes");
   });
   one("runtime_same_bytes_replaced_inode_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline(null,(f,n)->swap(f.inputs.get(0)),null));
    ok(x.hashed==10&&x.launches==0,"runtime metadata identity rejects actual replacement");
   });
   one("model_same_bytes_replaced_inode_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline(null,(f,n)->swap(f.model),null));
    ok(x.hashed==10&&x.launches==0,"model metadata identity rejects actual replacement");
   });
   one("runtime_symlink_substitution_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();refuses(()->x.pipeline(null,(f,n)->{
     Path p=f.inputs.get(0),m=f.dir.resolve("symlink-target");Files.move(p,m);Files.createSymbolicLink(p,m);
    },null));ok(x.launches==0,"actual symlink substitution refuses");
   });
   one("cancel_during_final_live_check_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();x.duringFull=(f,n)->{if(n==3)f.task.cancelled=true;};
    refuses(()->x.pipeline(null,null,null));ok(x.full==3&&x.launches==0,"post-RPC cancellation check");
   });
   one("deadline_during_final_live_check_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();x.duringFull=(f,n)->{if(n==3)System.now=f.round.deadline;};
    refuses(()->x.pipeline(null,null,null));ok(x.full==3&&x.launches==0,"post-RPC original deadline check");
   });
   one("task_changed_during_final_live_check_rejected",()->{
    VlmPreflightHotpathQualification x=fresh();x.duringFull=(f,n)->{if(n==3)f.task=new Task();};
    refuses(()->x.pipeline(null,null,null));ok(x.full==3&&x.launches==0,"post-RPC task identity check");
   });
  }
  Map<String,Object> r=new LinkedHashMap<>();r.put("schema","hepta.vlm-preflight-host-qualification.v1");
  r.put("result","PASS");r.put("candidate",!baseline);r.put("cases",cases);r.put("assertions",checks);r.put("case_names",names);
  r.put("runtime_files_hashed",10);r.put("full_live_frame_calls",baseline?13:3);r.put("original_deadline_millis",45000);
  r.put("production_methods_extracted_verbatim",true);r.put("actual_production_frame_authorization_validation",true);
  r.put("actual_production_sha_computation",true);r.put("real_host_file_bytes_and_inode_replacements",true);
  r.put("host_ports",Arrays.asList("task lease states","controlled monotonic clock","NIO stat and private file IO","inert launch counter"));
  r.put("android_descriptor_io_executed",false);r.put("phone_contacted",false);r.put("model_inference",false);
  String json=StrictJson.write(r);Files.writeString(out.resolve("RESULT.json"),json+"\n");java.lang.System.out.println(json);
 }
}
