package org.trillionnium.hepta.local;

import java.nio.file.Paths;
import org.json.JSONObject;

/** HOST linkage only. Null-profile facts here do not assert any device cleanup. */
public final class CtripHistoryFactsLinkHostTest {
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("exact SDK path");
        for(Class<?> c:new Class<?>[]{BackgroundSession.class,NativeAppSession.class,ActionDecision.class})
            if(!Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                    .equals(Paths.get(args[0]).toRealPath()))throw new AssertionError("actual SDK CodeSource");
        JSONObject empty=new JSONObject();
        if(BackgroundSession.profileCleanupFieldView(empty,false)!=empty)throw new AssertionError("pure empty diagnostic view");
        if(!NativeAppSession.profileCleanupBound(null,null,null))throw new AssertionError("pure null-profile linkage");
        ActionDecision.strictFields("{\"fixture_scope\":\"HOST pure parser linkage only\"}");
        System.out.println(new JSONObject().put("schema","hepta.ctrip118.history-pure-linkage.host.v1")
                .put("passed",true).put("actual_sdk_linkage_only",true).put("phone_operations",0)
                .put("actual_cleanup_verified",false).put("actual_archive_consumed",false).put("business_qualified",false));
    }
}
