package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Model metadata recovery only. The App supplies its real aggregate reservation and 3+2 UID census.
 * Original arbitrary bytes are archived, never interpreted as a successful model run or process exit.
 */
public final class Qwen4SidecarRecovery {
    static final String PREFIX="mobi048-qwen4-app.recovery-pending-";
    static final String ACKS="mobi048-qwen4-acknowledgements/";
    static final String[] LEAVES={"runtime.json","runtime.log","benchmark.jsonl",Qwen4SidecarTransaction.OWNER,Qwen4SidecarTransaction.PENDING};
    private static final String PLAN="hepta.qwen4.model-recovery-plan.v1",PENDING="hepta.qwen4.model-recovery-pending.v1",CLOSED="hepta.qwen4.model-recovery-closure.v1";
    private static Map<String,Object> object(Object v){Qwen4Files.need(v instanceof Map,"model recovery object");@SuppressWarnings("unchecked") Map<String,Object> m=(Map<String,Object>)v;return m;}
    private static File transaction(Qwen4Files.Scope s,String tx)throws Exception{Qwen4Files.nonce(tx);return s.path(ACKS+tx);}
    private static Map<String,Object> json(Qwen4Files.Snapshot f)throws Exception{return StrictJson.object(Qwen4Files.utf8(f.data));}
    private static boolean matches(Qwen4Files.Snapshot actual,Map<String,Object> expected){
        return actual.sha.equals(expected.get("sha256"))&&actual.stat.size==Qwen4Files.integer(expected.get("bytes"),"original bytes");
    }
    private static boolean sameRecord(Qwen4Files.Snapshot actual,Object expected){return expected instanceof Map&&StrictJson.write(actual.record()).equals(StrictJson.write(expected));}
    private static void originalRecord(Map<String,Object> row,File source){
        Qwen4Files.need(source.getPath().equals(row.get("path"))&&row.get("sha256") instanceof String&&((String)row.get("sha256")).matches("[0-9a-f]{64}")
            &&Qwen4Files.integer(row.get("bytes"),"bytes")>=0&&row.get("stat") instanceof Map,"fixed original model metadata record");
    }
    private static Qwen4Files.Snapshot maybe(Qwen4Files.Scope s,File p,int bound,Qwen4Files.Guard g)throws Exception{
        if(s.absent(p))return null;return Qwen4Files.read(s,p,bound,g);
    }
    private static void validateOriginalPlan(Qwen4Files.Scope s,Map<String,Object> plan,File models,File archive,File additionalArchive,Qwen4Files.Guard g)throws Exception{
        Map<String,Object>rows=object(plan.get("files"));
        Qwen4Files.need(rows.keySet().equals(new java.util.LinkedHashSet<String>(Arrays.asList(LEAVES))),"exact five metadata inventory");
        for(String name:LEAVES){
            Object expected=rows.get(name);if(expected==null)continue;
            Map<String,Object>row=object(expected);File source=new File(new File(s.bundle,"models"),name);originalRecord(row,source);
            Qwen4Files.Snapshot current=models==null?null:maybe(s,source,Qwen4SidecarTransaction.limit(name),g);
            Qwen4Files.Snapshot saved=maybe(s,new File(archive,name),Qwen4SidecarTransaction.limit(name),g);
            Qwen4Files.Snapshot alternate=additionalArchive==null?null:maybe(s,new File(additionalArchive,name),Qwen4SidecarTransaction.limit(name),g);
            // A previous interrupted copy may be partial, but at least one complete original must survive.
            Qwen4Files.need(current!=null&&matches(current,row)||saved!=null&&matches(saved,row)||alternate!=null&&matches(alternate,row),"original model metadata not retained: "+name);
        }
    }
    /** Validates already removed sources from a previous ordinary archive before recovering its pending bytes. */
    private static void verifyOrdinaryArchive(Qwen4Files.Scope s,File models,Qwen4Files.Guard g)throws Exception{
        if(models==null)return;Qwen4Files.Snapshot marker=maybe(s,new File(models,Qwen4SidecarTransaction.PENDING),8192,g);if(marker==null)return;
        Map<String,Object>m;try{m=json(marker);}catch(Exception unparsed){return;}
        if(!"hepta.qwen4.sidecar-pending.v1".equals(m.get("schema"))||!"archive".equals(m.get("operation")))return;
        String old=Qwen4Files.string(m,"old_nonce");Qwen4Files.nonce(old);File dir=new File(s.session(old),"qwen4-sidecars");s.dir(dir,true);
        Qwen4Files.Snapshot plan=Qwen4Files.read(s,new File(dir,"ARCHIVE-PREPARE.json"),65536,g);
        Qwen4Files.need(plan.sha.equals(m.get("plan_sha256")),"prior ordinary archive plan SHA");Map<String,Object>p=json(plan);
        Qwen4Files.need("hepta.qwen4.sidecar-archive-prepare.v1".equals(p.get("schema"))&&old.equals(p.get("old_nonce")),"prior ordinary archive identity");
        File archive=new File(dir,"archive");s.dir(archive,true);Map<String,Object>rows=object(p.get("files"));
        Qwen4Files.need(rows.size()>=2&&rows.size()<=4&&rows.containsKey("runtime.json")&&rows.containsKey(Qwen4SidecarTransaction.OWNER),"prior archive required files");
        for(Map.Entry<String,Object>e:rows.entrySet()){
            String name=e.getKey();Qwen4Files.need(Arrays.asList("runtime.json","runtime.log","benchmark.jsonl",Qwen4SidecarTransaction.OWNER).contains(name),"fixed prior archive leaf");
            Map<String,Object>expected=object(e.getValue());File source=new File(models,name);originalRecord(expected,source);
            Qwen4Files.Snapshot current=maybe(s,source,Qwen4SidecarTransaction.limit(name),g),saved=maybe(s,new File(archive,name),Qwen4SidecarTransaction.limit(name),g);
            Qwen4Files.need(current!=null&&matches(current,expected)||saved!=null&&matches(saved,expected),"ordinary archive lost original bytes: "+name);
        }
    }
    /** Reads every fixed-prefix pending file. Unknown bytes remain unknown and are later archived by the aggregate transaction. */
    private static List<Object> previousPending(Qwen4Files.Scope s,File models,Qwen4Files.Guard g)throws Exception{
        String[]names=s.ops.list(s.files);Qwen4Files.need(names!=null,"complete Qwen4 pending inventory");Arrays.sort(names);
        List<Object>out=new ArrayList<Object>();
        for(String name:names){
            if(!name.startsWith(PREFIX))continue;
            Qwen4Files.need(name.matches(PREFIX+"[0-9a-f]{32}\\.record")&&out.size()<30,"bounded canonical pending inventory");
            Qwen4Files.Snapshot raw=Qwen4Files.read(s,s.path(name),65536,g);Map<String,Object>m=null;
            try{m=json(raw);}catch(Exception opaque){}
            boolean recognized=m!=null&&PENDING.equals(m.get("schema"));
            if(recognized){
                String tx=Qwen4Files.string(m,"transaction_id");File dir=transaction(s,tx);s.dir(dir,true);File archive=new File(dir,"model-sidecars");s.dir(archive,true);
                Qwen4Files.Snapshot plan=Qwen4Files.read(s,new File(dir,"MODEL-RECOVERY-PLAN.json"),65536,g);
                Qwen4Files.need(plan.sha.equals(m.get("plan_sha256")),"previous model recovery plan SHA");Map<String,Object>p=json(plan);
                Qwen4Files.need(PLAN.equals(p.get("schema"))&&tx.equals(p.get("transaction_id"))&&Qwen4Files.integer(p.get("app_uid"),"uid")==s.uid,"previous model recovery identity");
                validateOriginalPlan(s,p,models,archive,null,g);
            }
            out.add(Qwen4Files.map("record",raw.record(),"recognized_model_recovery",recognized,
                "transaction_id",recognized?m.get("transaction_id"):null,"plan_sha256",recognized?m.get("plan_sha256"):null));
        }
        return out;
    }
    /** Must run after the App's three initial real census samples, under its still-live recovery reservation. */
    public static Qwen4Files.Snapshot recover(Qwen4Files.Scope s,String tx,String markerNonce,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.nonce(tx);Qwen4Files.nonce(markerNonce);Qwen4Files.need(!tx.equals(markerNonce),"separate metadata and aggregate pending identities");
        g.check("model-recovery-admission");File dir=transaction(s,tx);s.dir(dir,true);File models=Qwen4SidecarTransaction.existingModels(s);
        List<Object>prior=previousPending(s,models,g);verifyOrdinaryArchive(s,models,g);
        File archive=new File(dir,"model-sidecars");s.makeDirectory(archive);
        Map<String,Qwen4Files.Snapshot> originals=new LinkedHashMap<String,Qwen4Files.Snapshot>();Map<String,Object>rows=new LinkedHashMap<String,Object>();
        for(String name:LEAVES){
            Qwen4Files.Snapshot f=models==null?null:maybe(s,new File(models,name),Qwen4SidecarTransaction.limit(name),g);
            originals.put(name,f);rows.put(name,f==null?null:f.record());
        }
        Qwen4Files.Snapshot plan=Qwen4Files.writeNew(s,new File(dir,"MODEL-RECOVERY-PLAN.json"),Qwen4Files.json(Qwen4Files.map(
            "schema",PLAN,"transaction_id",tx,"app_uid",s.uid,"model_directory",models==null?null:models.getPath(),"files",rows,
            "prior_pending",prior,"old_native_cleanup","unknown","global_process_census_performed_by_module",false,
            "method","verified_copy_then_remove_exact_source")),g);
        Qwen4Files.Snapshot pending=Qwen4Files.writeNew(s,s.path(PREFIX+markerNonce+".record"),Qwen4Files.json(Qwen4Files.map(
            "schema",PENDING,"transaction_id",tx,"plan_sha256",plan.sha,"app_uid",s.uid)),g);
        Map<String,Object>saved=new LinkedHashMap<String,Object>();
        for(String name:LEAVES){
            Qwen4Files.Snapshot original=originals.get(name);
            saved.put(name,original==null?null:Qwen4Files.archiveCopyExact(s,original,new File(archive,name),g).record());
        }
        Qwen4SidecarTransaction.requireAbsent(s,g);
        Qwen4Files.Snapshot closure=Qwen4Files.writeNew(s,new File(dir,"MODEL-CLOSURE.json"),Qwen4Files.json(Qwen4Files.map(
            "schema",CLOSED,"transaction_id",tx,"app_uid",s.uid,"plan_sha256",plan.sha,"pending_record_sha256",pending.sha,
            "archive",saved,"current_model_sidecars_absent",true,"old_native_cleanup","unknown",
            "global_process_census_performed_by_module",false,"app_slot_released_by_module",false)),g);
        verifyClosure(s,tx,closure.sha,g);return closure;
    }
    /** Called by the App between the two final real census samples and again on startup. */
    public static void verifyClosure(Qwen4Files.Scope s,String tx,String sha,Qwen4Files.Guard g)throws Exception{
        Qwen4Files.need(sha!=null&&sha.matches("[0-9a-f]{64}"),"bound model closure SHA");File dir=transaction(s,tx);s.dir(dir,true);
        File archive=new File(dir,"model-sidecars");s.dir(archive,true);
        Qwen4Files.Snapshot closure=Qwen4Files.read(s,new File(dir,"MODEL-CLOSURE.json"),65536,g);Qwen4Files.need(closure.sha.equals(sha),"model closure bytes changed");
        Map<String,Object>c=json(closure);Qwen4Files.need(CLOSED.equals(c.get("schema"))&&tx.equals(c.get("transaction_id"))&&Qwen4Files.integer(c.get("app_uid"),"uid")==s.uid
            &&Boolean.TRUE.equals(c.get("current_model_sidecars_absent"))&&"unknown".equals(c.get("old_native_cleanup"))
            &&Boolean.FALSE.equals(c.get("global_process_census_performed_by_module"))&&Boolean.FALSE.equals(c.get("app_slot_released_by_module")),"model closure authority");
        Qwen4Files.Snapshot plan=Qwen4Files.read(s,new File(dir,"MODEL-RECOVERY-PLAN.json"),65536,g);Qwen4Files.need(plan.sha.equals(c.get("plan_sha256")),"model closure plan hash");
        Map<String,Object>p=json(plan);Qwen4Files.need(PLAN.equals(p.get("schema"))&&tx.equals(p.get("transaction_id"))&&Qwen4Files.integer(p.get("app_uid"),"uid")==s.uid,"model closure plan identity");
        Map<String,Object>rows=object(p.get("files")),saved=object(c.get("archive"));
        Qwen4Files.need(rows.keySet().equals(new java.util.LinkedHashSet<String>(Arrays.asList(LEAVES)))&&saved.keySet().equals(rows.keySet()),"exact model closure inventory");
        for(String name:LEAVES){
            Qwen4Files.Snapshot f=maybe(s,new File(archive,name),Qwen4SidecarTransaction.limit(name),g);
            if(rows.get(name)==null)Qwen4Files.need(f==null&&saved.get(name)==null,"absent metadata archive appeared");
            else Qwen4Files.need(f!=null&&sameRecord(f,saved.get(name))&&matches(f,object(rows.get(name))),"archived original bytes changed: "+name);
        }
        Qwen4Files.need(p.get("prior_pending") instanceof List,"previous pending snapshot required");
        List<?> prior=(List<?>)p.get("prior_pending");Qwen4Files.need(prior.size()<=30,"bounded previous model recovery references");
        for(Object item:prior){Map<String,Object> ref=object(item);if(!Boolean.TRUE.equals(ref.get("recognized_model_recovery")))continue;
            String previousTx=Qwen4Files.string(ref,"transaction_id");Qwen4Files.need(!previousTx.equals(tx),"no self-referential recovery plan");
            File previous=transaction(s,previousTx);s.dir(previous,true);File previousArchive=new File(previous,"model-sidecars");s.dir(previousArchive,true);
            Qwen4Files.Snapshot previousPlan=Qwen4Files.read(s,new File(previous,"MODEL-RECOVERY-PLAN.json"),65536,g);
            Qwen4Files.need(previousPlan.sha.equals(ref.get("plan_sha256")),"prior model plan bytes changed");Map<String,Object> previousValue=json(previousPlan);
            Qwen4Files.need(PLAN.equals(previousValue.get("schema"))&&previousTx.equals(previousValue.get("transaction_id"))
                &&Qwen4Files.integer(previousValue.get("app_uid"),"uid")==s.uid,"prior model plan binding");
            validateOriginalPlan(s,previousValue,Qwen4SidecarTransaction.existingModels(s),previousArchive,archive,g);
        }
        Qwen4SidecarTransaction.requireAbsent(s,g);
    }
    private Qwen4SidecarRecovery(){}
}
