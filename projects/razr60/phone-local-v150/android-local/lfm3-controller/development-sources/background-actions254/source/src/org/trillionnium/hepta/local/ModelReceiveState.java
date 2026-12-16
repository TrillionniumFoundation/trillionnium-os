package org.trillionnium.hepta.local;

import java.io.IOException;

/** One fixed asset session. Repeated begin/status never reopen its one stream. */
final class ModelReceiveState {
    static final long OPEN_WINDOW_MS=120000L,TRANSFER_WINDOW_MS=600000L;
    final String token;final int ownerUid;final long createdMs,openDeadlineMs;
    private long transferDeadlineMs,copied;
    private String phase="PREPARED",error="";
    private boolean opened,cancelled,worker,cleaned;
    ModelReceiveState(String token,int uid,long now){
        requireToken(token);if(uid<0||now<0)throw new IllegalArgumentException("invalid receiver owner or clock");
        this.token=token;ownerUid=uid;createdMs=now;openDeadlineMs=Math.addExact(now,OPEN_WINDOW_MS);
    }
    static void requireToken(String token){
        if(token==null||!token.matches("[0-9a-f]{32}"))throw new IllegalArgumentException("a fixed 32-hex session identifier is required");
    }
    synchronized void requireOwner(String token,int uid){
        if(!this.token.equals(token)||ownerUid!=uid)throw new SecurityException("receiver session owner differs");
    }
    synchronized void open(long now)throws IOException{
        if(opened||worker||!"PREPARED".equals(phase)||cancelled||now>=openDeadlineMs)
            throw new IOException("receiver stream is unavailable or already consumed");
        opened=true;worker=true;phase="RECEIVING";transferDeadlineMs=Math.addExact(now,TRANSFER_WINDOW_MS);
    }
    synchronized void check(long now)throws IOException{
        if(cancelled)throw new IOException("receiver cancelled");
        if(!worker||!opened||now>=transferDeadlineMs)throw new IOException("receiver transfer deadline expired");
    }
    synchronized boolean cancel(){
        if("READY".equals(phase)||"COMMITTING".equals(phase)||cleaned)return false;
        cancelled=true;if(!worker)phase="CANCELLING";return true;
    }
    synchronized boolean expire(long now){
        if(!opened&&!worker&&"PREPARED".equals(phase)&&now>=openDeadlineMs){cancelled=true;phase="CANCELLING";return true;}
        return false;
    }
    synchronized void progress(long value){if(value<copied)throw new IllegalArgumentException("receive progress went backwards");copied=value;}
    synchronized void verifying()throws IOException{if(cancelled||!worker)throw new IOException("receiver cancelled");phase="VERIFYING";}
    synchronized void committed()throws IOException{if(cancelled||!worker||!"VERIFYING".equals(phase))throw new IOException("receiver cannot commit");phase="COMMITTING";}
    synchronized void finish(boolean ready,boolean cleanupKnown,String message){
        if(ready&&(!opened||!"COMMITTING".equals(phase)))throw new IllegalStateException("receiver Ready requires its commit transition");
        worker=false;cleaned=cleanupKnown;error=message==null?"":message;
        phase=ready&&cleanupKnown?"READY":cleanupKnown?(cancelled?"CANCELLED":"FAILED"):"FAILED_BLOCKED";
    }
    synchronized boolean workerRunning(){return worker;}
    synchronized boolean startCleanup(){if(worker||cleaned)return false;worker=true;phase="CANCELLING";return true;}
    synchronized boolean stopped(long now){return cancelled||(opened&&now>=transferDeadlineMs);}
    synchronized boolean terminal(){return cleaned;}
    synchronized boolean ready(){return "READY".equals(phase);}
    synchronized String phase(){return phase;}
    synchronized String error(){return error;}
    synchronized long copied(){return copied;}
    synchronized long deadline(){return opened?transferDeadlineMs:openDeadlineMs;}
    synchronized boolean opened(){return opened;}
}
