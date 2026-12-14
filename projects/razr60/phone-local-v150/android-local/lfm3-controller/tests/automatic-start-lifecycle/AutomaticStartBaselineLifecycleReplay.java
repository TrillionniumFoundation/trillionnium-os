package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import org.json.JSONObject;
/** Calls formal161 lifecycle methods with its original in-memory preparation state. */
public final class AutomaticStartBaselineLifecycleReplay {
    public static void main(String[]args)throws Exception{
        Field uf=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);sun.misc.Unsafe u=(sun.misc.Unsafe)uf.get(null);
        int cases=0,assertions=0;
        for(String lifecycle:new String[]{"onStop","onDestroy"}){
            MainActivity a=(MainActivity)u.allocateInstance(MainActivity.class);
            Class<?> work=Class.forName("org.trillionnium.hepta.local.MainActivity$AutomaticStart");Object pending=u.allocateInstance(work);
            Field slot=MainActivity.class.getDeclaredField("automaticStartPending");slot.setAccessible(true);slot.set(a,pending);
            Method call=MainActivity.class.getDeclaredMethod(lifecycle);call.setAccessible(true);call.invoke(a);
            Field cancelled=work.getDeclaredField("cancelled");cancelled.setAccessible(true);
            if(slot.get(a)!=null||!cancelled.getBoolean(pending))throw new AssertionError("formal161 cancellation not reproduced: "+lifecycle);
            assertions+=2;cases++;
        }
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
            .put("formal161_activity_detach_cancels_pending_start",true).put("host_platform_ports",true).put("phone_operations",0));
    }
}
