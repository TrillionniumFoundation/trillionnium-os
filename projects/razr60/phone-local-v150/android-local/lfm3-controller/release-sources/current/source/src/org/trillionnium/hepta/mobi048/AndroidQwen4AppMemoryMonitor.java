package org.trillionnium.hepta.mobi048;

import android.content.Context;

/** Uses the normal App's real Context. The app_process worker need not acquire or invent a Context. */
public final class AndroidQwen4AppMemoryMonitor implements AutoCloseable {
    private final Qwen4MemoryFileEvidence evidence;private final Qwen4MemoryLiveGate gate;
    public AndroidQwen4AppMemoryMonitor(Context actualApp,String nonce,String requestSha,
        Qwen4Files.Guard actualAppReservationAndCancellation,long issuedElapsedMs,long deadlineElapsedMs)throws Exception{
        AndroidQwen4MemorySource source=new AndroidQwen4MemorySource(actualApp);
        evidence=new Qwen4MemoryFileEvidence(new AndroidQwen4FileOps(),nonce,requestSha,actualAppReservationAndCancellation);
        try{gate=new Qwen4MemoryLiveGate(actualAppReservationAndCancellation,source,source,evidence,issuedElapsedMs,deadlineElapsedMs);}
        catch(Exception ex){try{evidence.close();}catch(Exception other){ex.addSuppressed(other);}throw ex;}
    }
    /** Call before starting the actual direct child; fresh real sample must pass the 8.421GB gate. */
    public void preLaunch()throws Exception{gate.requireAppPrelaunchAdmission();}
    /** Call from the existing parent Process wait loop. On failure its owner must stop and observe that Process. */
    public void observe()throws Exception{gate.observeWhileNativeRuns();}
    public void close()throws Exception{evidence.close();}
}
