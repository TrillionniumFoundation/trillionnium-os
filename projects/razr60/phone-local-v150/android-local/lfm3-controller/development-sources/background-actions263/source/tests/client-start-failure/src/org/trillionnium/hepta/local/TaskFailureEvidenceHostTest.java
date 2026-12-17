package org.trillionnium.hepta.local;
import org.json.*;
public final class TaskFailureEvidenceHostTest {
    static int assertions,cases;
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        TaskFailureEvidence evidence=new TaskFailureEvidence("00000000000000000000000000000001");
        yes(evidence.evidence()==JSONObject.NULL,"no failure is null");evidence.capture(null,0,1);
        yes(evidence.evidence()==JSONObject.NULL,"null is not a failure");cases++;
        java.io.IOException original=new java.io.IOException("CONTROLLER_UI_BACKGROUND_IDENTITY_CHANGED",new IllegalArgumentException("actual affinity"));
        evidence.capture(original,0,1234);
        JSONObject first=(JSONObject)evidence.evidence();yes(first.getLong("observed_elapsed_ms")==1234&&first.getInt("steps")==0,"captured before cleanup");
        yes(first.getJSONArray("causes").getJSONObject(0).getString("message").equals(original.getMessage()),"exact original message");
        evidence.capture(new java.io.IOException("profile owned task cleanup incomplete"),0,1300);
        JSONObject after=(JSONObject)evidence.evidence();
        yes(after.toString().equals(first.toString()),"cleanup exception cannot replace first failure");cases++;
        first.put("task_id","changed");
        yes(((JSONObject)evidence.evidence()).getString("task_id").equals("00000000000000000000000000000001"),"returned diagnostics cannot mutate retained original");cases++;
        char[] text=new char[20000];java.util.Arrays.fill(text,'x');
        TaskFailureEvidence bounded=new TaskFailureEvidence("00000000000000000000000000000002");
        Exception large=new Exception(new String(text));
        StackTraceElement[] frames=new StackTraceElement[100];java.util.Arrays.fill(frames,new StackTraceElement(new String(text),"method","file",1));large.setStackTrace(frames);
        bounded.capture(large,5,2000);JSONObject b=(JSONObject)bounded.evidence();
        JSONObject cause=b.getJSONArray("causes").getJSONObject(0);
        yes(cause.getString("message").length()==384&&cause.getJSONArray("stack").length()==6,"bounded message and stack");
        yes(cause.getJSONArray("stack").getString(0).length()==256,"bounded frame");cases++;
        Exception a=new Exception("a"),c=new Exception("c");a.initCause(c);c.initCause(a);
        TaskFailureEvidence cycle=new TaskFailureEvidence("00000000000000000000000000000003");cycle.capture(a,0,3000);
        JSONObject cyc=(JSONObject)cycle.evidence();
        yes(cyc.getJSONArray("causes").length()==2&&cyc.getBoolean("cause_chain_truncated"),"cycle is finite and explicit");cases++;
        yes(!b.getBoolean("grants_action_authority")&&!b.getBoolean("changes_cleanup_status"),"diagnostics never authorize cleanup");cases++;
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions).put("phone_operations",0));
    }
}
