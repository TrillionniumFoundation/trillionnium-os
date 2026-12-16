package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
import java.util.*;
import org.json.JSONObject;
/** Actual public Recents/current ATM path. No private consumer invocation. */
public final class FragmentPhysical253Probe {
    public static void main(String[] args)throws Exception{
        String raw=new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8);
        String recent=new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8);
        if(!ProfileIdentity.sha(raw).equals("00f254779a5f77767bf813df74695d67c29f69c8b4fe13e74b723ffc0b416d1a")
            ||!ProfileIdentity.sha(recent).equals("7d4b98e9efed569e2cbf2db78d2fd4c6184e5895bdfaf98e51a209833688518f"))throw new AssertionError("actual raw pins");
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectRecents(recent);
        PublicOwnGroupPhysicalFence.RecentCensus joined=ProfileTaskFragments.resolve(census,raw);
        JSONObject out=new JSONObject().put("schema","hepta253.fragment-public-physical-path-probe.v1");
        PublicOwnGroupPhysicalFence.RecentRecord row=joined.records.get(3335);
        for(String key:new String[]{"omittedPersonal","omittedProfilePhysical"}){
            Field field=row.getClass().getDeclaredField(key);field.setAccessible(true);out.put(key,field.getBoolean(row));
            if(field.getBoolean(row))throw new AssertionError("unexpected omitted flag "+key);
        }
        ProfileInstallation target=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010383,
            "com.motorola.cn.calculator","com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",601500,
            Collections.singletonMap("base","82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8"),
            Collections.singleton("c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c"));
        Set<Integer> ids=PublicOwnGroupPhysicalFence.currentActivityTaskIds(raw,joined,target);
        if(!ids.contains(3335)||ids.contains(3333)||ids.contains(3334)||ids.contains(1000138))throw new AssertionError("current task presence");
        out.put("actual_attached_task_ids",new ArrayList<Integer>(ids));out.put("profile_fragment_activity_count",ProfileTargetForeground.activities(row).size());
        out.put("public_inspectRecents_passed",true);out.put("complete_currentActivityTaskIds_passed",true);
        out.put("private_process_consumer_invoked",false);out.put("full_current_absence_checker_executed",false);
        out.put("target_identity_is_explicit_pinned_fixture",true);out.put("post_failure_raw",true);out.put("phone_operations",0);
        out.put("passed",true);Files.write(Paths.get(args[2]),(out.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(out.toString());
    }
}
