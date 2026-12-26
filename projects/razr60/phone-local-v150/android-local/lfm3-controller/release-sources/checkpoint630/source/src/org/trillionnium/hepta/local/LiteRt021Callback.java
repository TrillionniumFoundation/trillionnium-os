package org.trillionnium.hepta.local;
import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemClock;
import org.json.JSONObject;

/** Transport evidence is local observation; original UID/task/lease checks remain authoritative. */
final class LiteRt021Callback {
    static final String ACK="hepta.litert021.callback-ack.v1";
    static final int ACCEPTED=1,IGNORED=2,REJECTED=3;
    static final long MAX_REPLY_MILLIS=2000L;
    static void requireSynchronous(int flags,Parcel reply){
        if((flags&IBinder.FLAG_ONEWAY)!=0||reply==null)
            throw new SecurityException("synchronous model callback with a reply is required");
    }
    static JSONObject observe(int flags,Parcel reply,int uid,int pid)throws Exception{
        return new JSONObject().put("schema","hepta.litert021.client-binder-observation.v1")
                .put("calling_uid",uid).put("calling_pid",pid).put("transaction_flags",flags)
                .put("oneway",(flags&IBinder.FLAG_ONEWAY)!=0).put("reply_present",reply!=null)
                .put("observed_elapsed_ms",SystemClock.elapsedRealtime())
                .put("pid_is_sole_authority",false).put("observation_grants_authority",false);
    }
    static void stamp(JSONObject message,JSONObject local)throws Exception{
        if(message.has("client_callback_transport"))throw new SecurityException("client transport evidence cannot come from worker JSON");
        message.put("client_callback_transport",local);
    }
    /** Accepted means a current correlated response was delivered, not model/App success. */
    static void acknowledge(Parcel reply,int flags,int outcome){
        if((flags&IBinder.FLAG_ONEWAY)!=0||reply==null)return;
        requireOutcome(outcome);
        reply.writeNoException();reply.writeString(ACK);reply.writeInt(outcome);
    }
    static int readAcknowledgement(Parcel reply){
        if(reply==null)throw new SecurityException("callback acknowledgement unavailable");
        reply.readException();
        if(!ACK.equals(reply.readString()))throw new SecurityException("callback acknowledgement protocol differs");
        int outcome=reply.readInt();requireOutcome(outcome);
        if(reply.dataAvail()!=0)throw new SecurityException("trailing callback acknowledgement data");
        return outcome;
    }
    private static void requireOutcome(int outcome){
        if(outcome!=ACCEPTED&&outcome!=IGNORED&&outcome!=REJECTED)
            throw new SecurityException("callback acknowledgement outcome differs");
    }
    private LiteRt021Callback(){}
}
