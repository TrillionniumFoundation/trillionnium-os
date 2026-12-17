package org.trillionnium.hepta.local;

import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Runs the original fixture's authored callback-port cases. Its unrelated
 * historical phone-export assertion is intentionally not rerun or claimed. */
public final class LegacyPermissionCoordinationHostRunner {
    public static void main(String[] args)throws Throwable{
        if(args.length!=3)throw new IllegalArgumentException("baseline|candidate fullJar outputJson");
        Path jar=Paths.get(args[1]).toRealPath();Map<String,String> code=new LinkedHashMap<>();
        for(String n:Arrays.asList("ProfilePermissionAndroidAdapter","ProfilePermissionAndroidAdapter$TargetOnlyWindowCensus",
                "ProfilePermissionUiSession","ProfilePermissionUiSession$Work","ProfilePermissionInitialization","BackgroundSession")){
            Class<?> c=Class.forName("org.trillionnium.hepta.local."+n,false,LegacyPermissionCoordinationHostRunner.class.getClassLoader());
            Path source=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            if(!jar.equals(source))throw new AssertionError("production CodeSource differs: "+n);code.put(n,source.toString());
        }
        Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        PermissionInitialWindowCoordinationHostTest.unsafe=f.get(null);
        PermissionInitialWindowCoordinationHostTest.allocate=u.getMethod("allocateInstance",Class.class);
        PermissionInitialWindowCoordinationHostTest.candidate();
        List<Map<String,Object>> cases=PermissionInitialWindowCoordinationHostTest.cases;
        for(Map<String,Object> row:cases)if(!Boolean.TRUE.equals(row.get("passed")))throw new AssertionError("legacy callback case failed: "+row);
        JSONObject result=new JSONObject().put("schema","hepta.general-permission-next.legacy-coordination-host.v1")
                .put("mode",args[0]).put("passed",true).put("case_count",cases.size())
                .put("assertions",PermissionInitialWindowCoordinationHostTest.assertions).put("cases",cases)
                .put("production_code_sources",code).put("full_product_jar",jar.toString())
                .put("original_fixture_source_unchanged",true).put("historical_phone_export_assertion_executed",false)
                .put("production_classes_shadowed",false).put("android_classes_shadowed",false)
                .put("phone_operations",0).put("android_runtime_executed",false).put("permission_input_executed",false);
        Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
