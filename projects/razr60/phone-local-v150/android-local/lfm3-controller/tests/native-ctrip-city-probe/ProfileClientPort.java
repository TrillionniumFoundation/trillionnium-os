package org.trillionnium.hepta.local;
import java.io.*;import java.lang.reflect.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;import android.os.SystemClock;
final class ProfileClientPort {
static Object invoke(Object instance,String name,Class<?>[] types,Object...args)throws Exception{
        Method method=BackgroundSession.class.getDeclaredMethod(name,types);method.setAccessible(true);
        try{return method.invoke(instance,args);}catch(InvocationTargetException wrapped){Throwable cause=wrapped.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new AssertionError(cause);}
    }
static JSONObject decode(byte[] frame)throws Exception{DataInputStream input=new DataInputStream(new ByteArrayInputStream(frame));int length=input.readInt();byte[] payload=new byte[length];input.readFully(payload);return new JSONObject(new String(payload,StandardCharsets.UTF_8));}
static byte[] frame(byte[] payload)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();DataOutputStream data=new DataOutputStream(out);data.writeInt(payload.length);data.write(payload);return out.toByteArray();}
static JSONObject policy(String generation,int id)throws Exception{
        Map<String,Integer> constants=new LinkedHashMap<String,Integer>();
        constants.put("FLAG_TRUSTED",128);constants.put("FLAG_OWN_FOCUS",2048);constants.put("FLAG_STEAL_TOP_FOCUS_DISABLED",4096);
        constants.put("FLAG_SECURE",2);constants.put("FLAG_ALWAYS_UNLOCKED",512);
        org.trillionnium.hepta.background.BrokerProtocol.DisplayPolicy policy=
            org.trillionnium.hepta.background.BrokerProtocol.DisplayPolicy.checked(6272,constants,2,2);
        return new JSONObject(policy.numericEvidence()).put("schema",org.trillionnium.hepta.background.BrokerProtocol.DisplayPolicy.SCHEMA)
            .put("source","broker_framework_readback").put("generation",generation).put("display_id",id)
            .put("display_name","hepta-bg-"+generation).put("observed_started_elapsed_ms",SystemClock.now)
            .put("observed_ended_elapsed_ms",SystemClock.now);
    }
static byte[] response(byte[] request,String state,int id,boolean ok,boolean dispatched)throws Exception{
        JSONObject req=decode(request);String generation=req.getString("generation");
        JSONObject value=new JSONObject().put("version",1).put("request_id",req.getString("request_id"))
            .put("generation",generation).put("ok",ok).put("state",state).put("display_id",id)
            .put("flags",6272).put("width",720).put("height",1280).put("density",240).put("dispatched",dispatched)
            .put("display_name","hepta-bg-"+generation).put("expires_elapsed_ms",SystemClock.now+540000)
            .put("operation",req.getString("op"));
        if("ACTIVE".equals(state))value.put("display_policy_readback",policy(generation,id));
        return frame(value.toString().getBytes(StandardCharsets.UTF_8));
    }
}
