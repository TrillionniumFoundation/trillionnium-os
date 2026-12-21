package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

/** Create-only sidecar ownership and exact archives. Requires the real App's exclusive model guard. */
public final class Qwen4SidecarTransaction {
    static final String OWNER="hepta-qwen4-owner.json";
    static final String PENDING="hepta-qwen4-transaction.pending.json";
    static final String[] NATIVE={"runtime.json","runtime.log","benchmark.jsonl"};
    static final String REQUEST_SCHEMA="hepta.mobi048.app-owned-qwen4-text.v1.request";
    final Qwen4Files.Scope scope;final Qwen4Files.Guard guard;final File session,models,directory,owner;
    final String nonce,requestSha;final byte[]runtime;
    private Qwen4Files.Snapshot ownerSnapshot,configSnapshot,prepareSnapshot,readySnapshot,sealSnapshot;
    private boolean prepared,sealed;
    public Qwen4SidecarTransaction(Qwen4Files.Scope s,String id,String requestHash,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.nonce(id);Qwen4Files.need(requestHash!=null&&requestHash.matches("[0-9a-f]{64}")&&g!=null,"actual request digest/guard");
        scope=s;guard=g;nonce=id;requestSha=requestHash;session=s.session(id);s.dir(session,true);models=new File(s.bundle,"models");s.dir(models,true);
        directory=new File(session,"qwen4-sidecars");owner=new File(models,OWNER);runtime=Qwen4TextSession.runtimeConfig(id);
    }
    void verifyRequest()throws Exception{
        Qwen4Files.Snapshot req=Qwen4Files.read(scope,new File(session,"request.json"),65536,guard);
        Qwen4Files.need(req.sha.equals(requestSha),"actual admitted request bytes changed");Map<String,Object>v=StrictJson.object(Qwen4Files.utf8(req.data));
        Qwen4Files.need(REQUEST_SCHEMA.equals(v.get("schema"))&&nonce.equals(v.get("nonce"))&&session.getPath().equals(v.get("session_dir")),"explicit Qwen4 request identity");
    }
    public void beginFresh()throws Exception{
        Qwen4Files.need(!prepared&&!sealed,"one sidecar begin");verifyRequest();guard.check("sidecar-before-prepare");
        for(String name:NATIVE)Qwen4Files.need(scope.absent(new File(models,name)),"existing sidecar requires explicit verified archive: "+name);
        Qwen4Files.need(scope.absent(owner),"existing sidecar owner requires explicit verified archive");
        Qwen4Files.need(scope.absent(new File(models,PENDING)),"unfinished sidecar transaction is preserved");
        scope.makeDirectory(directory);
        prepareSnapshot=Qwen4Files.writeNew(scope,new File(directory,"PREPARE.json"),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-prepare.v1","nonce",nonce,"request_sha256",requestSha,"session_dir",session.getPath(),
            "model_directory",models.getPath(),"runtime_config_sha256",Qwen4Files.sha(runtime),"prior_sidecars_observed_absent",Arrays.asList(NATIVE),
            "prior_owner_observed_absent",true,"app_slot_release_proven",false)),guard);
        Qwen4Files.Snapshot marker=Qwen4Files.writeNew(scope,new File(models,PENDING),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-pending.v1","operation","prepare","nonce",nonce,"request_sha256",requestSha,"prepare_sha256",prepareSnapshot.sha)),guard);
        ownerSnapshot=Qwen4Files.writeNew(scope,owner,Qwen4Files.json(Qwen4Files.map("schema","hepta.qwen4.sidecar-owner.v1",
            "nonce",nonce,"request_sha256",requestSha,"session_dir",session.getPath(),"model_directory",models.getPath(),
            "runtime_config_sha256",Qwen4Files.sha(runtime),"prepare_sha256",prepareSnapshot.sha)),guard);
        configSnapshot=Qwen4Files.writeNew(scope,new File(models,"runtime.json"),runtime,guard);
        readySnapshot=Qwen4Files.writeNew(scope,new File(directory,"READY.json"),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-ready.v1","nonce",nonce,"request_sha256",requestSha,
            "prepare_sha256",prepareSnapshot.sha,"owner_sha256",ownerSnapshot.sha,"runtime_config_sha256",configSnapshot.sha)),guard);
        Qwen4Files.archiveCopyExact(scope,marker,new File(directory,"PREPARE-MARKER.json"),guard);
        prepared=true;checkLive();
    }
    public void checkLive()throws Exception{
        Qwen4Files.need(prepared&&!sealed,"active sidecar transaction required");guard.check("sidecar-live");verifyRequest();
        Qwen4Files.need(scope.absent(new File(models,PENDING)),"new or incomplete model-side transaction");
        Qwen4Files.Snapshot a=Qwen4Files.read(scope,owner,8192,guard),b=Qwen4Files.read(scope,new File(models,"runtime.json"),8192,guard);
        Qwen4Files.need(ownerSnapshot.stat.stable(a.stat)&&ownerSnapshot.sha.equals(a.sha)&&configSnapshot.stat.stable(b.stat)&&configSnapshot.sha.equals(b.sha),"current sidecar authority/config changed");
        Qwen4Files.need(scope.absent(new File(directory,"SEAL.json")),"sidecar was sealed by another actor");
    }
    public byte[] readFreshBenchmark()throws Exception{
        checkLive();Qwen4Files.Snapshot s=Qwen4Files.read(scope,new File(models,"benchmark.jsonl"),131072,guard);
        Map<String,Object>v=StrictJson.object(Qwen4Files.utf8(s.data));
        Qwen4Files.need((Qwen4TextSession.LABEL_PREFIX+nonce).equals(v.get("label")),"benchmark belongs to another request");
        Qwen4Files.writeNew(scope,new File(directory,"BENCHMARK-READ.json"),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.benchmark-file-evidence.v1","nonce",nonce,"request_sha256",requestSha,
            "snapshot",s.record(),"prior_absence_sha256",prepareSnapshot.sha,"owner_sha256",ownerSnapshot.sha,
            "actual_dspark_field",v.get("dspark"),"hardware_backend_qualified",false)),guard);
        return s.data.clone();
    }
    /** Called after native cleanup. A seal records file bytes, not process exit, success, or slot release. */
    public Qwen4Files.Snapshot seal()throws Exception{
        Qwen4Files.need(prepared&&!sealed,"one sidecar seal");checkLive();Map<String,Object>rows=new LinkedHashMap<String,Object>();
        for(String name:NATIVE){File f=new File(models,name);if(scope.absent(f)){rows.put(name,null);continue;}
            Qwen4Files.Snapshot snap=Qwen4Files.read(scope,f,limit(name),guard);
            try(Qwen4Files.Read fd=scope.ops.openReadNoFollow(f)){Qwen4Files.need(snap.stat.stable(fd.fstat()),"native sidecar changed before fsync");fd.sync();Qwen4Files.need(snap.stat.stable(fd.fstat())&&snap.stat.stable(scope.ops.lstat(f)),"native sidecar changed at fsync");}
            rows.put(name,snap.record());}
        Qwen4Files.Snapshot own=Qwen4Files.read(scope,owner,8192,guard);Qwen4Files.need(own.sha.equals(ownerSnapshot.sha),"sidecar owner changed at seal");rows.put(OWNER,own.record());
        sealSnapshot=Qwen4Files.writeNew(scope,new File(directory,"SEAL.json"),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-seal.v1","nonce",nonce,"request_sha256",requestSha,"prepare_sha256",prepareSnapshot.sha,
            "ready_sha256",readySnapshot.sha,"files",rows,"process_exit_observed_by_seal",false,"app_slot_released_by_seal",false)),guard);
        scope.ops.syncDirectory(models);sealed=true;return sealSnapshot;
    }
    public boolean hasPrepared(){return prepared;}
    public Qwen4Files.Snapshot sealSnapshot(){return sealSnapshot;}
    static int limit(String name){return name.equals("runtime.log")?8*1024*1024:name.equals("benchmark.jsonl")?131072:8192;}

    /** Does not create missing model directories or infer their absence from a failed read. */
    public static File existingModels(Qwen4Files.Scope s)throws Exception{
        File p=s.files;
        for(String component:(Qwen4Files.BUNDLE_RELATIVE+"/models").split("/")){
            p=new File(p,component);Qwen4Files.Stat st=s.ops.lstat(p);
            if(st==null)return null;s.dir(p,true);
        }
        return p;
    }
    public static boolean hasSidecars(Qwen4Files.Scope s,Qwen4Files.Guard g)throws Exception{
        g.check("sidecar-inventory");File m=existingModels(s);if(m==null)return false;
        for(String n:Arrays.asList("runtime.json","runtime.log","benchmark.jsonl",OWNER,PENDING))
            if(!s.absent(new File(m,n)))return true;
        return false;
    }
    public static void requireAbsent(Qwen4Files.Scope s,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.need(!hasSidecars(s,g),"model sidecars require verified archival or owner acknowledgement");
    }
    private static Map<String,Object> object(Object v){
        Qwen4Files.need(v instanceof Map,"sidecar object required");
        @SuppressWarnings("unchecked") Map<String,Object> m=(Map<String,Object>)v;return m;
    }
    private static final class Sealed {
        String id,request;File models,dir;Qwen4Files.Snapshot owner,seal,journal,receipt;
        Map<String,Qwen4Files.Snapshot> snapshots=new LinkedHashMap<String,Qwen4Files.Snapshot>();
    }
    /** Metadata closure only. The caller separately observes its actual attached Process exit. */
    public static String currentSeal(Qwen4Files.Scope s,String id,String requestSha,String expectedSeal,Qwen4Files.Guard g)throws Exception{
        return sealed(s,id,requestSha,expectedSeal,g).seal.sha;
    }
    private static Sealed sealed(Qwen4Files.Scope s,String id,String requestSha,String expectedSeal,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.nonce(id);Qwen4Files.need(requestSha!=null&&requestSha.matches("[0-9a-f]{64}"),"bound request digest");
        Sealed c=new Sealed();c.id=id;c.request=requestSha;c.models=existingModels(s);Qwen4Files.need(c.models!=null,"missing model directory");
        Qwen4Files.need(s.absent(new File(c.models,PENDING)),"unfinished sidecar transaction is preserved");
        File session=s.session(id);s.dir(session,true);c.dir=new File(session,"qwen4-sidecars");s.dir(c.dir,true);
        Qwen4Files.need(s.absent(new File(c.dir,"ARCHIVE-PREPARE.json"))&&s.ops.lstat(new File(c.dir,"archive"))==null,"prior archive requires explicit recovery");
        Qwen4Files.Snapshot req=Qwen4Files.read(s,new File(session,"request.json"),65536,g);
        Map<String,Object> r=StrictJson.object(Qwen4Files.utf8(req.data));
        Qwen4Files.need(req.sha.equals(requestSha)&&REQUEST_SCHEMA.equals(r.get("schema"))&&id.equals(r.get("nonce"))
            &&session.getPath().equals(r.get("session_dir")),"actual Qwen4 request bytes/identity");
        c.owner=Qwen4Files.read(s,new File(c.models,OWNER),8192,g);Map<String,Object>o=StrictJson.object(Qwen4Files.utf8(c.owner.data));
        Qwen4Files.need(o.keySet().equals(new HashSet<String>(Arrays.asList("schema","nonce","request_sha256","session_dir","model_directory","runtime_config_sha256","prepare_sha256")))
            &&"hepta.qwen4.sidecar-owner.v1".equals(o.get("schema"))&&id.equals(o.get("nonce"))&&requestSha.equals(o.get("request_sha256"))
            &&session.getPath().equals(o.get("session_dir"))&&c.models.getPath().equals(o.get("model_directory")),"exact sidecar owner binding");
        c.seal=Qwen4Files.read(s,new File(c.dir,"SEAL.json"),65536,g);
        if(expectedSeal!=null)Qwen4Files.need(c.seal.sha.equals(expectedSeal),"App receipt does not bind actual SEAL");
        Map<String,Object>v=StrictJson.object(Qwen4Files.utf8(c.seal.data));
        Qwen4Files.need("hepta.qwen4.sidecar-seal.v1".equals(v.get("schema"))&&id.equals(v.get("nonce"))&&requestSha.equals(v.get("request_sha256"))
            &&Boolean.FALSE.equals(v.get("process_exit_observed_by_seal"))&&Boolean.FALSE.equals(v.get("app_slot_released_by_seal")),"metadata seal identity/authority");
        Qwen4Files.Snapshot prep=Qwen4Files.read(s,new File(c.dir,"PREPARE.json"),16384,g),ready=Qwen4Files.read(s,new File(c.dir,"READY.json"),16384,g);
        Qwen4Files.need(prep.sha.equals(v.get("prepare_sha256"))&&prep.sha.equals(o.get("prepare_sha256"))&&ready.sha.equals(v.get("ready_sha256")),"prepare/ready seal chain");
        Map<String,Object>p=StrictJson.object(Qwen4Files.utf8(prep.data)),a=StrictJson.object(Qwen4Files.utf8(ready.data));
        Qwen4Files.need("hepta.qwen4.sidecar-prepare.v1".equals(p.get("schema"))&&id.equals(p.get("nonce"))&&requestSha.equals(p.get("request_sha256"))
            &&session.getPath().equals(p.get("session_dir"))&&c.models.getPath().equals(p.get("model_directory"))
            &&"hepta.qwen4.sidecar-ready.v1".equals(a.get("schema"))&&id.equals(a.get("nonce"))&&requestSha.equals(a.get("request_sha256"))
            &&prep.sha.equals(a.get("prepare_sha256"))&&c.owner.sha.equals(a.get("owner_sha256")),"prepare/ready actual fields");
        Map<String,Object> rows=object(v.get("files"));
        Qwen4Files.need(rows.keySet().equals(new HashSet<String>(Arrays.asList("runtime.json","runtime.log","benchmark.jsonl",OWNER))),"exact sealed sidecar inventory");
        for(String name:Arrays.asList("runtime.log","benchmark.jsonl","runtime.json",OWNER)){
            File f=new File(c.models,name);Object expected=rows.get(name);
            if(expected==null){Qwen4Files.need(s.absent(f),"previously absent sidecar appeared");continue;}
            Qwen4Files.Snapshot current=Qwen4Files.read(s,f,limit(name),g);
            Qwen4Files.need(expected instanceof Map&&StrictJson.write(expected).equals(StrictJson.write(current.record())),"sealed sidecar changed: "+name);
            c.snapshots.put(name,current);
        }
        Qwen4Files.need(c.snapshots.containsKey("runtime.json")&&c.snapshots.containsKey(OWNER)
            &&c.snapshots.get("runtime.json").sha.equals(o.get("runtime_config_sha256"))
            &&c.snapshots.get("runtime.json").sha.equals(a.get("runtime_config_sha256"))
            &&Arrays.equals(c.snapshots.get("runtime.json").data,Qwen4TextSession.runtimeConfig(id)),"exact nonce runtime config");
        return c;
    }
    /** Reads actual journal -> receipt -> request/SEAL before allowing a later archival transaction. */
    private static Sealed knownClosed(Qwen4Files.Scope s,Qwen4Files.Guard g)throws Exception{
        File models=existingModels(s);Qwen4Files.need(models!=null,"model directory missing");
        Map<String,Object>o=StrictJson.object(Qwen4Files.utf8(Qwen4Files.read(s,new File(models,OWNER),8192,g).data));
        String old=Qwen4Files.string(o,"nonce"),request=Qwen4Files.string(o,"request_sha256");Qwen4Files.nonce(old);
        for(String n:new String[]{"mobi048-qwen4-app-session.json.bak","mobi048-qwen4-app-session.json.new","mobi048-qwen4-app-interrupted.json"})
            Qwen4Files.need(s.absent(s.path(n)),"unresolved Qwen4 journal marker: "+n);
        Qwen4Files.Snapshot journal=Qwen4Files.read(s,s.path("mobi048-qwen4-app-session.json"),65536,g);
        Map<String,Object>j=StrictJson.object(Qwen4Files.utf8(journal.data));
        Qwen4Files.need("hepta.mobi048.qwen4.app-owned-session.v1".equals(j.get("schema"))&&old.equals(j.get("request_id"))
            &&Qwen4Files.integer(j.get("app_uid"),"uid")==s.uid&&"terminal".equals(j.get("phase"))&&Boolean.FALSE.equals(j.get("pending"))
            &&Boolean.FALSE.equals(j.get("running"))&&Boolean.FALSE.equals(j.get("automatic_resume"))&&Boolean.TRUE.equals(j.get("cleanup_known"))
            &&Boolean.TRUE.equals(j.get("model_sidecars_known_closed"))&&Boolean.TRUE.equals(j.get("launch_attempted"))
            &&Boolean.TRUE.equals(j.get("process_started"))&&Boolean.TRUE.equals(j.get("process_exit_observed")),"actual prior clean terminal journal required");
        long exit=Qwen4Files.integer(j.get("exit_code"),"exit_code");Qwen4Files.need(exit>=Integer.MIN_VALUE&&exit<=Integer.MAX_VALUE,"exit range");
        Qwen4Files.Snapshot receipt=Qwen4Files.read(s,new File(s.session(old),"app-receipt.json"),1048576,g);
        Qwen4Files.need(receipt.sha.equals(j.get("app_receipt_sha256")),"prior App receipt SHA chain");
        Map<String,Object>a=StrictJson.object(Qwen4Files.utf8(receipt.data));
        Qwen4Files.need("hepta.mobi048.qwen4.app-owned-receipt.v1".equals(a.get("schema"))&&old.equals(a.get("request_id"))&&request.equals(a.get("request_sha256"))
            &&Qwen4Files.integer(a.get("app_uid"),"uid")==s.uid&&Boolean.TRUE.equals(a.get("process_exit_observed"))&&Boolean.TRUE.equals(a.get("cleanup_known"))
            &&Boolean.TRUE.equals(a.get("model_sidecars_known_closed"))&&Boolean.TRUE.equals(a.get("launch_attempted"))
            &&Boolean.TRUE.equals(a.get("process_started"))&&Qwen4Files.integer(a.get("exit_code"),"exit_code")==exit,"prior App exit/identity receipt");
        Sealed c=sealed(s,old,request,Qwen4Files.string(a,"qwen4_sidecar_seal_sha256"),g);c.journal=journal;c.receipt=receipt;return c;
    }
    public static void validateStartup(Qwen4Files.Scope s,Qwen4Files.Guard g)throws Exception{
        if(hasSidecars(s,g))knownClosed(s,g);
    }
    /** Raw-history preservation only; the App separately validates terminal/ack authority. */
    public static final class PriorJournal {
        private final Qwen4Files.Scope scope;private final Qwen4Files.Guard guard;
        private final File source;private final Qwen4Files.Snapshot original,copy,receipt;
        private PriorJournal(Qwen4Files.Scope s,Qwen4Files.Guard g,File p,Qwen4Files.Snapshot o,
                             Qwen4Files.Snapshot c,Qwen4Files.Snapshot r){scope=s;guard=g;source=p;original=o;copy=c;receipt=r;}
        public Map<String,Object> record(){return Qwen4Files.map("receipt",receipt.record(),
            "original",original==null?null:original.record(),"preserved_copy",copy==null?null:copy.record(),
            "old_journal_removed",false,"model_or_process_cleanup_proven",false);}
        /** Consumes the exact manager-created preservation evidence, not a generic nonempty run. */
        public void verifyForPrepare(String next,File actualSession)throws Exception{
            Qwen4Files.nonce(next);guard.check("prior-journal-session-admission");
            File expected=scope.session(next);scope.dir(expected,true);
            Qwen4Files.need(expected.equals(actualSession)&&receipt.file.equals(new File(expected,"prior-global-journal-preservation.json"))
                &&source.equals(scope.path("mobi048-qwen4-app-session.json")),"preservation belongs to another manager-reserved session");
            java.util.Set<String> names=new java.util.HashSet<String>();
            names.add("prior-global-journal-preservation.json");
            if(original!=null){
                names.add("prior-global-journal.bin");
                Qwen4Files.need(copy!=null&&copy.file.equals(new File(expected,"prior-global-journal.bin")),"exact preserved copy location");
            }else Qwen4Files.need(copy==null,"absence cannot carry a fabricated original copy");
            requireExactNames(expected,names);
            Qwen4Files.Snapshot proof=Qwen4Files.read(scope,receipt.file,16384,guard);
            Qwen4Files.need(receipt.stat.stable(proof.stat)&&receipt.sha.equals(proof.sha),"preservation receipt changed before prepare");
            Map<String,Object> v=StrictJson.object(Qwen4Files.utf8(proof.data));
            Qwen4Files.need(v.keySet().equals(new java.util.HashSet<String>(Arrays.asList(
                "schema","next_nonce","source_path","prior_absence_observed","original","preserved_copy","original_removed","new_request_admitted_by_module")))
                &&"hepta.qwen4.prior-journal-preservation.v1".equals(v.get("schema"))&&next.equals(v.get("next_nonce"))
                &&source.getPath().equals(v.get("source_path"))&&Boolean.valueOf(original==null).equals(v.get("prior_absence_observed"))
                &&Boolean.FALSE.equals(v.get("original_removed"))&&Boolean.FALSE.equals(v.get("new_request_admitted_by_module"))
                &&StrictJson.write(v.get("original")).equals(StrictJson.write(original==null?null:original.record()))
                &&StrictJson.write(v.get("preserved_copy")).equals(StrictJson.write(copy==null?null:copy.record())),
                "exact preservation bytes, nonce and history binding required");
            if(copy!=null){
                Qwen4Files.Snapshot saved=Qwen4Files.read(scope,copy.file,65536,guard);
                Qwen4Files.need(copy.stat.stable(saved.stat)&&original.sha.equals(saved.sha),"preserved original changed before prepare");
            }
            // The global journal may now legitimately be this request's pending record.
            // It was checked before replacement; this consumer rechecks the retained originals.
            guard.check("prior-journal-session-admission-complete");requireExactNames(expected,names);
        }
        private void requireExactNames(File session,java.util.Set<String> required)throws Exception{
            String[] actual=scope.ops.list(session);
            Qwen4Files.need(actual!=null&&actual.length==required.size()
                &&new java.util.HashSet<String>(Arrays.asList(actual)).equals(required),
                "manager-reserved session contains unknown or missing files");
        }
        public void verifyBeforeReplacement()throws Exception{
            guard.check("prior-journal-before-replacement");
            if(original==null)Qwen4Files.need(scope.absent(source),"previously absent prior journal appeared");
            else{
                Qwen4Files.Snapshot fresh=Qwen4Files.read(scope,source,65536,guard);
                Qwen4Files.need(original.stat.stable(fresh.stat)&&original.sha.equals(fresh.sha),"prior journal changed after preservation");
                Qwen4Files.Snapshot saved=Qwen4Files.read(scope,copy.file,65536,guard);
                Qwen4Files.need(copy.stat.stable(saved.stat)&&original.sha.equals(saved.sha),"preserved prior journal changed");
            }
            Qwen4Files.Snapshot proof=Qwen4Files.read(scope,receipt.file,16384,guard);
            Qwen4Files.need(receipt.stat.stable(proof.stat)&&receipt.sha.equals(proof.sha),"prior journal preservation receipt changed");
        }
    }
    /** Before publishing any new global pending journal, including after a no-sidecar terminal/ACK. */
    public static PriorJournal preservePriorJournal(Qwen4Files.Scope s,String next,Qwen4Files.Snapshot admitted,
                                                    Qwen4Files.Guard g)throws Exception{
        Qwen4Files.nonce(next);File source=s.path("mobi048-qwen4-app-session.json"),run=s.session(next);s.dir(run,true);
        Qwen4Files.Snapshot copy=null;
        if(admitted==null)Qwen4Files.need(s.absent(source),"prior journal absence must be observed");
        else{
            Qwen4Files.need(admitted.file.equals(source),"exact Qwen4 global journal source required");
            copy=Qwen4Files.preserveCopyExact(s,admitted,new File(run,"prior-global-journal.bin"),g);
        }
        Qwen4Files.Snapshot receipt=Qwen4Files.writeNew(s,new File(run,"prior-global-journal-preservation.json"),
            Qwen4Files.json(Qwen4Files.map("schema","hepta.qwen4.prior-journal-preservation.v1","next_nonce",next,
            "source_path",source.getPath(),"prior_absence_observed",admitted==null,
            "original",admitted==null?null:admitted.record(),"preserved_copy",copy==null?null:copy.record(),
            "original_removed",false,"new_request_admitted_by_module",false)),g);
        PriorJournal result=new PriorJournal(s,g,source,admitted,copy,receipt);result.verifyBeforeReplacement();return result;
    }
    /** No new request journal may be published until this transaction finishes. */
    public static Map<String,Object> archiveKnownClosed(Qwen4Files.Scope s,String newNonce,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.nonce(newNonce);g.check("archive-admission");Sealed c=knownClosed(s,g);
        Qwen4Files.need(!c.id.equals(newNonce),"fresh request nonce required");
        File archive=new File(c.dir,"archive");s.makeDirectory(archive);
        Qwen4Files.Snapshot journalCopy=Qwen4Files.preserveCopyExact(s,c.journal,new File(archive,"JOURNAL.json"),g);
        Map<String,Object>planned=new LinkedHashMap<String,Object>();for(Map.Entry<String,Qwen4Files.Snapshot>e:c.snapshots.entrySet())planned.put(e.getKey(),e.getValue().record());
        Qwen4Files.Snapshot plan=Qwen4Files.writeNew(s,new File(c.dir,"ARCHIVE-PREPARE.json"),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-archive-prepare.v1","old_nonce",c.id,"next_nonce",newNonce,"journal_sha256",c.journal.sha,
            "journal_archive",journalCopy.record(),"app_receipt_sha256",c.receipt.sha,"seal_sha256",c.seal.sha,"files",planned,"method","verified_copy_then_remove_exact_source")),g);
        Qwen4Files.Snapshot pending=Qwen4Files.writeNew(s,new File(c.models,PENDING),Qwen4Files.json(Qwen4Files.map(
            "schema","hepta.qwen4.sidecar-pending.v1","operation","archive","old_nonce",c.id,"next_nonce",newNonce,"plan_sha256",plan.sha)),g);
        int index=0;Map<String,Object>archived=new LinkedHashMap<String,Object>();
        for(Map.Entry<String,Qwen4Files.Snapshot>e:c.snapshots.entrySet()){
            g.check("archive-step");Qwen4Files.Snapshot fresh=Qwen4Files.read(s,c.journal.file,65536,g);
            Qwen4Files.need(c.journal.stat.stable(fresh.stat)&&c.journal.sha.equals(fresh.sha),"prior journal changed during archive");
            Qwen4Files.Snapshot moved=Qwen4Files.archiveCopyExact(s,e.getValue(),new File(archive,e.getKey()),g);archived.put(e.getKey(),moved.record());
            Qwen4Files.writeNew(s,new File(c.dir,"ARCHIVED-"+(index++)+".json"),Qwen4Files.json(Qwen4Files.map("name",e.getKey(),"snapshot",moved.record(),"plan_sha256",plan.sha)),g);
        }
        for(String name:Arrays.asList("runtime.json","runtime.log","benchmark.jsonl",OWNER))Qwen4Files.need(s.absent(new File(c.models,name)),"archive did not leave exact absence");
        Qwen4Files.Snapshot preservedJournal=Qwen4Files.read(s,journalCopy.file,65536,g);
        Qwen4Files.need(journalCopy.stat.stable(preservedJournal.stat)&&c.journal.sha.equals(preservedJournal.sha),"archived original journal changed before completion");
        Map<String,Object>done=Qwen4Files.map("schema","hepta.qwen4.sidecar-archive-complete.v1","old_nonce",c.id,"next_nonce",newNonce,"plan_sha256",plan.sha,"pending_sha256",pending.sha,
            "archive",archived,"journal_archive",journalCopy.record(),"global_process_census_performed_by_module",false,"app_slot_released_by_module",false);
        Qwen4Files.writeNew(s,new File(c.dir,"ARCHIVE-COMPLETE.json"),Qwen4Files.json(done),g);
        Qwen4Files.archiveCopyExact(s,pending,new File(archive,"ARCHIVE-PENDING.json"),g);return done;
    }
}
