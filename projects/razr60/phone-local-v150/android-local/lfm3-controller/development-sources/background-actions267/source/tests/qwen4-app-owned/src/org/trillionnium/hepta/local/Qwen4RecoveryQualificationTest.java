package org.trillionnium.hepta.local;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.trillionnium.hepta.mobi048.StrictJson;

public final class Qwen4RecoveryQualificationTest {
    static int count;
    static final String TX="0123456789abcdef0123456789abcdef",ID="abcdef0123456789abcdef0123456789",OLD="11111111111111111111111111111111";
    static final String SHA=new String(new char[64]).replace('\0','a');
    interface Checked{void run()throws Exception;}
    static void check(boolean ok,String label){count++;if(!ok)throw new AssertionError(label);}
    static void rejects(Checked c,String label)throws Exception{boolean no=false;try{c.run();}catch(Exception expected){no=true;}check(no,label);}
    static Map<String,Object> identity(int pid,int parent){
        Map<String,Object> p=new LinkedHashMap<String,Object>();
        p.put("pid",pid);p.put("ppid",parent);p.put("uid",10481);p.put("start_ticks",12345L);p.put("argv_sha256",SHA);
        p.put("selinux_context","u:r:untrusted_app:s0:c1,c2,c3,c4");p.put("command","org.trillionnium.hepta.local");return p;
    }
    static Map<String,Object> request(){
        Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("schema","hepta.mobi048.app-owned-qwen4-text.v1.request");r.put("nonce",OLD);
        r.put("files_dir","/data/user/0/org.trillionnium.hepta.local/files");
        r.put("session_dir",r.get("files_dir")+"/mobi048-qwen4-app-owned/"+OLD);
        r.put("boot_id","01234567-89ab-cdef-0123-456789abcdef");r.put("issued_elapsed_ms",1000);r.put("deadline_elapsed_ms",121000);
        r.put("installed_apk_sha256",SHA);r.put("app_process",identity(100,50));return r;
    }
    static List<RecoveryQuiescence.Sample> initial(){
        return Arrays.asList(new RecoveryQuiescence.Sample(10481,300,999,1000,0,true),new RecoveryQuiescence.Sample(10481,300,999,1750,0,true),new RecoveryQuiescence.Sample(10481,300,999,2500,0,true));
    }
    static final class Memory implements RecoveryJournalTransaction.Store{
        final Map<String,byte[]> disk=new LinkedHashMap<String,byte[]>();int operations,failAt=-1;boolean after;
        final byte[] original="{old native cleanup unknown}".getBytes(StandardCharsets.UTF_8);
        Memory()throws Exception{
            disk.put("control-session.json","unrelated business journal".getBytes(StandardCharsets.UTF_8));
            disk.put("control-session.interrupted.json","unrelated business latch".getBytes(StandardCharsets.UTF_8));
            disk.put("mobi048-qwen4-app-session.json",original.clone());
            disk.put("mobi048-qwen4-app-interrupted.json","old latch".getBytes(StandardCharsets.UTF_8));
            disk.put("mobi048-qwen4-app-owned/"+OLD+"/request.json","old request kept".getBytes(StandardCharsets.UTF_8));
        }
        byte[] readPhysical(String n){byte[] b=disk.get(n);return b==null?null:b.clone();}
        public byte[] read(String n)throws Exception{return readPhysical(Qwen4RecoveryStore.physicalName(n));}
        public List<String> pendingBarriers(){
            List<String>x=new ArrayList<String>();
            for(String n:disk.keySet())if(n.startsWith("mobi048-qwen4-app.recovery-pending-"))x.add(RecoveryJournalTransaction.PENDING_PREFIX+n.substring("mobi048-qwen4-app.recovery-pending-".length()));
            return x;
        }
        void before()throws IOException{operations++;if(operations==failAt&&!after)throw new IOException("injected before durable operation");}
        void after()throws IOException{if(operations==failAt&&after)throw new IOException("injected after durable operation");}
        public void create(String n,byte[] b)throws Exception{
            before();String p=Qwen4RecoveryStore.physicalName(n);if(disk.containsKey(p))throw new IOException("create-only collision");disk.put(p,b.clone());after();
        }
        public void replaceActive(byte[] old,byte[] value,String tx)throws Exception{
            before();if(!Arrays.equals(old,read(RecoveryJournalTransaction.ACTIVE)))throw new IOException("changed active");
            disk.put("mobi048-qwen4-app-session.json",value.clone());after();
        }
        public void removeIfEqual(String n,byte[] old)throws Exception{
            before();String p=Qwen4RecoveryStore.physicalName(n);if(!Arrays.equals(old,disk.get(p)))throw new IOException("changed remove");
            disk.remove(p);after();
        }
        public void sync()throws Exception{before();after();}
        void unrelatedUnchanged(){
            check(Arrays.equals("unrelated business journal".getBytes(StandardCharsets.UTF_8),disk.get("control-session.json")),"business journal never touched");
            check(Arrays.equals("unrelated business latch".getBytes(StandardCharsets.UTF_8),disk.get("control-session.interrupted.json")),"business latch never touched");
            check(Arrays.equals("old request kept".getBytes(StandardCharsets.UTF_8),disk.get("mobi048-qwen4-app-owned/"+OLD+"/request.json")),"old request never rewritten");
        }
    }
    static final class Outcome{Map<String,Object> idle;int captures;RecoveryJournalTransaction.Proof proof;}
    static Outcome recover(Memory s,int dirtyCapture)throws Exception{
        Outcome o=new Outcome();
        o.proof=RecoveryJournalTransaction.acknowledge(s,10481,300,TX,ID,10000,initial(),()->{},()->{
            o.captures++;if(o.captures==dirtyCapture)throw new IOException("live or unreadable known child/full census");
            return new RecoveryQuiescence.Sample(10481,300,999,2500+o.captures*100,0,true);
        },a->{o.idle=Qwen4RecoveryContract.newIdle(a,OLD,SHA,SHA);return StrictJson.write(o.idle).getBytes(StandardCharsets.UTF_8);});
        return o;
    }
    static void transactionTests()throws Exception{
        Memory good=new Memory();Outcome o=recover(good,-1);
        check(o.captures==2,"fresh census before publication and before READY");
        Qwen4RecoveryContract.idle(o.idle,10481,o.proof);check(true,"actual new idle validator accepts verified transaction");
        check(!Qwen4AppSessionContract.cleanTerminal(o.idle,10481),"recovery never masquerades as successful historical cleanup");
        check("unknown".equals(o.idle.get("old_native_cleanup"))&&!o.idle.containsKey("cleanup_known"),"historical cleanup remains unknown");
        check(Arrays.equals(good.original,good.disk.get("mobi048-qwen4-acknowledgements/"+TX+"/original-000.bin")),"exact original journal archived");
        good.unrelatedUnchanged();
        Map<String,Object> bad=new LinkedHashMap<String,Object>(o.idle);bad.put("automatic_resume",true);
        rejects(()->Qwen4RecoveryContract.idle(bad,10481,o.proof),"cannot resume through ACK");
        Map<String,Object> forged=new LinkedHashMap<String,Object>(o.idle);forged.put("historical_evidence_sha256","invalid");
        rejects(()->Qwen4RecoveryContract.idle(forged,10481,o.proof),"missing history hash fails");
        Map<String,Object> noMetadata=new LinkedHashMap<String,Object>(o.idle);noMetadata.remove("model_sidecar_closure_sha256");
        rejects(()->Qwen4RecoveryContract.idle(noMetadata,10481,o.proof),"new idle without exact model metadata closure cannot activate");
        int operations=good.operations;
        for(int n=1;n<=operations;n++)for(boolean after:new boolean[]{false,true}){
            Memory s=new Memory();s.failAt=n;s.after=after;
            try{recover(s,-1);}catch(Exception injected){}
            boolean ready=false;
            try{RecoveryJournalTransaction.verifyReady(s,10481,TX,s.read(RecoveryJournalTransaction.ACTIVE));ready=true;}catch(Exception incomplete){}
            if(ready){
                check(Arrays.equals(s.original,s.disk.get("mobi048-qwen4-acknowledgements/"+TX+"/original-000.bin")),"complete proof retains old bytes "+n+"/"+after);
                check(s.disk.containsKey("mobi048-qwen4-acknowledgements/"+TX+"/ACK.record"),"complete proof has explicit ACK "+n+"/"+after);
            }else check(!s.disk.containsKey("mobi048-qwen4-acknowledgements/"+TX+"/READY.record"),"no valid READY before complete transaction "+n+"/"+after);
            s.unrelatedUnchanged();
        }
        for(int dirty:new int[]{1,2}){
            Memory s=new Memory();rejects(()->recover(s,dirty),"uncertain fresh census cannot acknowledge "+dirty);
            rejects(()->RecoveryJournalTransaction.verifyReady(s,10481,TX,s.read(RecoveryJournalTransaction.ACTIVE)),"failed fresh census not startup idle "+dirty);
            s.unrelatedUnchanged();
        }
        good.disk.put("mobi048-qwen4-acknowledgements/"+TX+"/original-000.bin","changed".getBytes(StandardCharsets.UTF_8));
        rejects(()->RecoveryJournalTransaction.verifyReady(good,10481,TX,good.read(RecoveryJournalTransaction.ACTIVE)),"archived original mutation invalidates startup");
    }
    static final class Proc implements RecoveryProcessInventory.Proc{
        String[] names={"100","200","300"};boolean live,unknown,changedStatus;int foreignReads;
        public String[] entries(){return names;}
        public RecoveryProcessInventory.Directory directory(int pid)throws IOException{
            if(unknown&&pid==200)throw new IOException("unreadable process owner");
            return new RecoveryProcessInventory.Directory(pid==300||live&&pid==200?10481:1000,1,pid);
        }
        public String read(int pid,String leaf,int maximum,int uid)throws IOException{
            if(pid!=300&&!(live&&pid==200)){foreignReads++;throw new IOException("foreign leaf must not be inspected");}
            if("status".equals(leaf))return "Pid:\t"+pid+"\nTgid:\t"+pid+"\nUid:\t10481\t10481\t10481\t"+(changedStatus?"10482":"10481")+"\n";
            StringBuilder s=new StringBuilder(pid+" (app) S 1");
            for(int i=2;i<19;i++)s.append(" 0");return s.append(" 999 0\n").toString();
        }
        public long elapsedMs(){return 1000;}
    }
    static void inventoryTests()throws Exception{
        Proc p=new Proc();RecoveryQuiescence.Sample s=RecoveryProcessInventory.capture(p,10481,300);
        check(s.complete&&s.otherSameUidProcesses==0&&p.foreignReads==0,"production complete own UID census does not inspect other UID leaves");
        p=new Proc();p.live=true;check(RecoveryProcessInventory.capture(p,10481,300).otherSameUidProcesses==1,"live child rejected even without known READY PID");
        Proc unknown=new Proc();unknown.unknown=true;rejects(()->RecoveryProcessInventory.capture(unknown,10481,300),"unreadable owner cannot become absence");
        Proc mixed=new Proc();mixed.changedStatus=true;rejects(()->RecoveryProcessInventory.capture(mixed,10481,300),"mixed identity UID tuple cannot become absence");
        Proc missing=new Proc();missing.names=new String[]{"100","200"};rejects(()->RecoveryProcessInventory.capture(missing,10481,300),"self missing from inventory is incomplete");
        Proc duplicate=new Proc();duplicate.names=new String[]{"300","300"};rejects(()->RecoveryProcessInventory.capture(duplicate,10481,300),"duplicate census PID rejected");
        List<RecoveryQuiescence.Sample> shortSpan=Arrays.asList(new RecoveryQuiescence.Sample(10481,300,999,100,0,true),new RecoveryQuiescence.Sample(10481,300,999,101,0,true),new RecoveryQuiescence.Sample(10481,300,999,102,0,true));
        rejects(()->RecoveryQuiescence.confirm(shortSpan,10481,300),"three immediate samples are not the 1.5-second quiet interval");
    }
    public static void main(String[]args)throws Exception{
        check("mobi048-qwen4-app-session.json".equals(Qwen4RecoveryStore.physicalName("control-session.json")),"isolated active physical mapping");
        check(Qwen4RecoveryStore.physicalName("session-acknowledgements/"+TX+"/HISTORICAL.json").startsWith("mobi048-qwen4-acknowledgements/"),"isolated archive mapping");
        for(String bad:Arrays.asList("../control-session.json","model/runtime-config.json","control-session.json/child","session-acknowledgements/"+TX+"/../../control-session.json"))
            rejects(()->Qwen4RecoveryStore.physicalName(bad),"unsupported recovery path "+bad);
        Map<String,Object> req=request();Qwen4RecoveryContract.request(req,OLD,(String)req.get("files_dir"),10481);check(true,"actual historical request identity");
        Map<String,Object> wrong=new LinkedHashMap<String,Object>(req);wrong.put("nonce",TX);
        rejects(()->Qwen4RecoveryContract.request(wrong,OLD,(String)req.get("files_dir"),10481),"cross-session request rejected");
        Map<String,Object> ready=new LinkedHashMap<String,Object>();ready.put("schema","hepta.mobi048.app-owned-qwen4-text.v1.ready");
        ready.put("nonce",OLD);ready.put("request_sha256",SHA);ready.put("challenge_sha256",SHA);ready.put("process_identity_sha256",SHA);ready.put("process",identity(200,100));
        Qwen4RecoveryContract.ready(ready,req,OLD,SHA,10481);check(true,"committed startup identity bound to exact request and App parent");
        Map<String,Object> cross=new LinkedHashMap<String,Object>(ready);cross.put("process",identity(200,101));
        rejects(()->Qwen4RecoveryContract.ready(cross,req,OLD,SHA,10481),"wrong historical parent rejected");
        Map<String,Object> corrupt=new LinkedHashMap<String,Object>(ready);corrupt.put("request_sha256",new String(new char[64]).replace('\0','b'));
        rejects(()->Qwen4RecoveryContract.ready(corrupt,req,OLD,SHA,10481),"wrong historical request digest rejected");
        byte[] partial="{\"schema\":\"hepta.mobi048".getBytes(StandardCharsets.UTF_8);
        Qwen4RecoveryContract.JournalIdentity unknown=Qwen4RecoveryContract.journalIdentity(partial,10481);
        check(unknown.requestId==null&&"unparsed_or_uncommitted_bytes_preserved".equals(unknown.state),"partial AtomicFile sidecar preserves unknown identity");
        check(Qwen4RecoveryContract.journalIdentity(null,10481).requestId==null,"missing journal is not a made-up request");
        Map<String,Object> journal=new LinkedHashMap<String,Object>();journal.put("schema",Qwen4AppSessionContract.SCHEMA);journal.put("app_uid",10481);journal.put("request_id",OLD);
        check(OLD.equals(Qwen4RecoveryContract.journalIdentity(StrictJson.write(journal).getBytes(StandardCharsets.UTF_8),10481).requestId),"complete sidecar binds its actual request");
        journal.put("app_uid",10482);
        check(Qwen4RecoveryContract.journalIdentity(StrictJson.write(journal).getBytes(StandardCharsets.UTF_8),10481).requestId==null,"foreign UID content is not promoted into owned process identity");
        Memory unknownOld=new Memory();final Map<String,Object>[]unknownIdle=new Map[1];
        int[]captures={0};
        RecoveryJournalTransaction.Proof unknownProof=RecoveryJournalTransaction.acknowledge(unknownOld,10481,300,TX,ID,10000,initial(),()->{},()->{
            captures[0]++;return new RecoveryQuiescence.Sample(10481,300,999,2500+captures[0]*100,0,true);
        },a->{unknownIdle[0]=Qwen4RecoveryContract.newIdle(a,null,SHA,SHA);return StrictJson.write(unknownIdle[0]).getBytes(StandardCharsets.UTF_8);});
        Qwen4RecoveryContract.idle(unknownIdle[0],10481,unknownProof);
        Qwen4RecoveryContract.idle(MobiMindContract.jsonObject(StrictJson.write(unknownIdle[0]).getBytes(StandardCharsets.UTF_8)),10481,unknownProof);
        check(true,"production strict JSON roundtrip retains explicit null old identity and exact integer times");
        check(unknownIdle[0].get("interrupted_request_id")==null&&ID.equals(unknownIdle[0].get("request_id")),"new idle has a fresh identity while old identity stays explicitly unknown");
        check(captures[0]==2,"missing historical identity still requires both fresh census checks");
        check("unknown".equals(unknownIdle[0].get("old_native_cleanup")),"unknown identity does not create an exit or cleanup claim");
        transactionTests();inventoryTests();
        System.out.println("PASS "+count+" 048 recovery/transaction fault/census cases; host-only, no phone/NPU or global-process-absence claim");
    }
}

