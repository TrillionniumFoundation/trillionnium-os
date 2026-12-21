package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.util.Map;

/** Parent-side measured samples kept in the same owned session. Does not create a monitor thread. */
public final class Qwen4MemoryFileEvidence implements Qwen4MemoryLiveGate.Sink,AutoCloseable {
    private final String nonce,requestSha;private final Qwen4Files.Appender output;
    public Qwen4MemoryFileEvidence(Qwen4Files.Ops actualOps,String id,String requestHash,Qwen4Files.Guard actualOwnership)throws Exception{
        this(Qwen4Files.Scope.production(actualOps),id,requestHash,actualOwnership);
    }
    Qwen4MemoryFileEvidence(Qwen4Files.Scope s,String id,String hash,Qwen4Files.Guard guard)throws Exception{
        Qwen4Files.nonce(id);Qwen4Files.need(hash!=null&&hash.matches("[0-9a-f]{64}"),"request SHA");File session=s.session(id);s.dir(session,true);
        Qwen4Files.Snapshot actual=Qwen4Files.read(s,new File(session,"request.json"),65536,guard);Qwen4Files.need(actual.sha.equals(hash),"actual memory request binding");
        nonce=id;requestSha=hash;output=new Qwen4Files.Appender(s,new File(session,"app-memory.jsonl"),1048576,guard);
    }
    public void record(Map<String,Object>sample)throws Exception{
        Qwen4Files.need(sample!=null,"actual measured row");output.append(Qwen4Files.json(Qwen4Files.map("schema","hepta.qwen4.app-memory-sample.v1",
            "nonce",nonce,"request_sha256",requestSha,"measurement",sample,"process_exit_proven_by_sample",false)));
    }
    public void close()throws Exception{output.close();}
}
