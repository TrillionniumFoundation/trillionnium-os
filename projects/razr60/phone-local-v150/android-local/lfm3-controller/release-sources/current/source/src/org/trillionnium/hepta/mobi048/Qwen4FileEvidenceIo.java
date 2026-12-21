package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.util.Arrays;

/** Actual production-byte EvidenceIo. It neither launches native code nor publishes an App terminal. */
public final class Qwen4FileEvidenceIo implements Qwen4TextSession.EvidenceIo,AutoCloseable {
    private final Qwen4Files.Scope scope;private final String nonce,requestSha;private final File session;
    private final Qwen4Files.Guard ownershipOnly,preflightCancelable;private final Qwen4MemoryLiveGate.Clock clock;
    private final Qwen4Files.Appender events,raw;private final Qwen4Files.Pin[]fixturePins;private final String fixtureManifest;private final long fixtureTotal;
    private Qwen4BundleEvidence.Verified verified;private Qwen4SidecarTransaction sidecars;private boolean attempted,finished;private Exception finishFailure;
    private Qwen4Files.Snapshot sidecarSeal;
    public Qwen4FileEvidenceIo(Qwen4Files.Ops realAndroidOps,String id,String hash,Qwen4Files.Guard realOwnershipGuard,Qwen4Files.Guard realCancelableGuard,Qwen4MemoryLiveGate.Clock actualClock)throws Exception{
        this(Qwen4Files.Scope.production(realAndroidOps),id,hash,realOwnershipGuard,realCancelableGuard,actualClock,null,null,0);
    }
    /** Package-private real-filesystem fixture path. No arbitrary production manifest API. */
    Qwen4FileEvidenceIo(Qwen4Files.Scope s,String id,String hash,Qwen4Files.Guard ownership,Qwen4Files.Guard cancelable,Qwen4MemoryLiveGate.Clock c,
        Qwen4Files.Pin[]pins,String manifest,long total)throws Exception{
        Qwen4Files.nonce(id);Qwen4Files.need(hash!=null&&hash.matches("[0-9a-f]{64}")&&ownership!=null&&cancelable!=null&&c!=null,"actual request and two guard ports required");
        scope=s;nonce=id;requestSha=hash;session=s.session(id);s.dir(session,true);ownershipOnly=ownership;preflightCancelable=cancelable;clock=c;
        fixturePins=pins;fixtureManifest=manifest;fixtureTotal=total;
        Qwen4Files.Appender e=null,w=null;
        try{e=new Qwen4Files.Appender(s,new File(session,"worker-events.jsonl"),2*1024*1024,ownership);w=new Qwen4Files.Appender(s,new File(session,"raw.txt"),65536,ownership);}
        catch(Exception ex){if(w!=null)try{w.close();}catch(Exception other){ex.addSuppressed(other);}if(e!=null)try{e.close();}catch(Exception other){ex.addSuppressed(other);}throw ex;}
        events=e;raw=w;
    }
    public void verifyPinnedBundleAndFreshSidecars(String id,byte[]expectedRuntime)throws Exception{
        Qwen4Files.need(!attempted&&!finished&&nonce.equals(id)&&Arrays.equals(expectedRuntime,Qwen4TextSession.runtimeConfig(nonce)),"one exact bundle/nonce verification");attempted=true;
        sidecars=new Qwen4SidecarTransaction(scope,nonce,requestSha,ownershipOnly);sidecars.verifyRequest();
        File models=new File(scope.bundle,"models");scope.dir(models,true);
        for(String n:new String[]{"runtime.json","runtime.log","benchmark.jsonl",Qwen4SidecarTransaction.OWNER,Qwen4SidecarTransaction.PENDING})
            Qwen4Files.need(scope.absent(new File(models,n)),"existing model sidecar/pending retained: "+n);
        if(fixturePins==null)verified=Qwen4BundleEvidence.verifyPinned(scope,preflightCancelable);
        else{Qwen4Files.need(!scope.isProduction(),"fixture pins forbidden for production");verified=Qwen4BundleEvidence.verifyEntries(scope,fixturePins,fixtureManifest,fixtureTotal,preflightCancelable);}
        Qwen4Files.writeNew(scope,new File(session,"qwen4-bundle-evidence.json"),Qwen4Files.json(verified.record()),ownershipOnly);
        sidecars.beginFresh();
    }
    public byte[]readBoundGgufTemplate()throws Exception{
        Qwen4Files.need(verified!=null&&sidecars!=null&&sidecars.hasPrepared()&&!finished,"actual complete bundle admission required");
        Qwen4BundleEvidence.recheck(scope,verified,preflightCancelable);sidecars.checkLive();return verified.template();
    }
    public String verifiedBundleDirectory()throws Exception{
        Qwen4Files.need(verified!=null&&sidecars!=null&&sidecars.hasPrepared()&&!finished,"verified current bundle required");
        return scope.bundle.getPath();
    }
    public void checkActiveSidecars()throws Exception{if(sidecars!=null&&sidecars.hasPrepared()&&!finished)sidecars.checkLive();}
    public void appendRaw(byte[]bytes)throws Exception{Qwen4Files.need(!finished,"evidence finished");raw.append(bytes);}
    public void event(String stage,Object value)throws Exception{
        Qwen4Files.need(!finished&&stage!=null&&stage.length()<=128,"event stage");
        events.append(Qwen4Files.json(Qwen4Files.map("elapsed_ms",clock.elapsedRealtime(),"nonce",nonce,"request_sha256",requestSha,"stage",stage,"value",value)));
    }
    public byte[]readOwnedBenchmark(String id)throws Exception{
        Qwen4Files.need(nonce.equals(id)&&sidecars!=null&&!finished,"current actual benchmark request");
        Qwen4BundleEvidence.recheck(scope,verified,preflightCancelable);return sidecars.readFreshBenchmark();
    }
    public void finishEvidence()throws Exception{
        if(finished){if(finishFailure!=null)throw finishFailure;return;}Exception failure=null;
        try{raw.sync();}catch(Exception ex){failure=ex;}
        try{events.sync();}catch(Exception ex){if(failure==null)failure=ex;else failure.addSuppressed(ex);}
        try{if(sidecars!=null&&sidecars.hasPrepared())sidecarSeal=sidecars.seal();}
        catch(Exception ex){if(failure==null)failure=ex;else failure.addSuppressed(ex);}
        try{scope.ops.syncDirectory(session);}catch(Exception ex){if(failure==null)failure=ex;else failure.addSuppressed(ex);}
        finally{finished=true;try{raw.close();}catch(Exception ex){if(failure==null)failure=ex;else failure.addSuppressed(ex);}try{events.close();}catch(Exception ex){if(failure==null)failure=ex;else failure.addSuppressed(ex);}}
        finishFailure=failure;if(failure!=null)throw failure;
    }
    /** The parent must read/hash this actual file, bind it in its receipt, then observe Process exit. */
    public Qwen4Files.Snapshot sidecarSeal(){return sidecarSeal;}
    public Qwen4MemoryLiveGate.Sink memoryEvents(){return row->event("memory",row);}
    public void close()throws Exception{finishEvidence();}
}
