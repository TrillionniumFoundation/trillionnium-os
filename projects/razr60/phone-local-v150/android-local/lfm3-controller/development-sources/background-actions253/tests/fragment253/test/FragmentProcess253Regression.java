package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Actual post-failure raw census and explicitly authored negative variants. */
public final class FragmentProcess253Regression {
    private static int assertions;
    private static final List<String> cases=new ArrayList<String>();
    private interface Checked {void run()throws Exception;}
    private static void check(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static void reject(String name,String code,Checked action)throws Exception{
        try{action.run();throw new AssertionError(name+" accepted");}
        catch(IllegalArgumentException expected){check(code.equals(expected.getMessage()),name+": "+expected.getMessage());}
        cases.add(name);
    }
    private static Object field(Object value,String name)throws Exception{
        Field f=value.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(value);
    }
    private static String once(String text,String before,String after){
        int at=text.indexOf(before);check(at>=0&&text.indexOf(before,at+before.length())<0,"unique fixture substitution: "+before);
        return text.substring(0,at)+after+text.substring(at+before.length());
    }
    private static String rootBlock(String raw){
        int at=raw.indexOf("    * Hist  #0: ActivityRecord{183968276 ");
        int end=raw.indexOf("\n  * Task{",at);check(at>0&&end>at,"direct root boundaries");return raw.substring(at,end);
    }
    private static PublicOwnGroupPhysicalFence.RecentCensus resolve(String recents,String raw){
        return ProfileTaskFragments.resolve(PublicOwnGroupPhysicalFence.inspectHistoryCandidates(recents),raw);
    }
    private static List<ProfileTargetForeground.Activity> proof(String recents,String raw){
        PublicOwnGroupPhysicalFence.RecentCensus resolved=resolve(recents,raw);
        PublicOwnGroupPhysicalFence.RecentRecord row=resolved.records.get(3335);
        check(row!=null&&row.fragmentProof!=null,"mixed row proof");
        check(row.user==10&&row.uid==1010486&&row.task==3335&&row.root==3335&&row.display==0,"full row identity retained");
        check(resolved.rawSha256.equals(ProfileIdentity.sha(recents)),"raw recents bound");
        return ProfileTargetForeground.activities(row);
    }
    private static String legacyRaw(String raw){
        String live=once(raw,"        app=null","        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}");
        String root=rootBlock(live);StringBuilder moved=new StringBuilder();
        moved.append("    * TaskFragment{abc253 mode=fullscreen organizerUid=1010486 organizerProc=com.tencent.mm}\n");
        String[] lines=root.split("\n",-1);
        for(int i=0;i<lines.length;i++){if(i>0)moved.append('\n');moved.append("  ").append(lines[i]);}
        return once(live,root,moved.toString());
    }
    private static String legacyRecent(String recent){
        return once(recent,"Activities=[ActivityRecord{183968276 u10 com.tencent.mm/.ui.LauncherUI t3335}, TaskFragment",
                "Activities=[TaskFragment{abc253 mode=fullscreen}, TaskFragment");
    }
    public static void main(String[] args)throws Exception{
        Path output=Paths.get(args[0]);Files.createDirectories(output);boolean candidate=Boolean.parseBoolean(args[1]);
        String raw=new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8);
        String recents=new String(Files.readAllBytes(Paths.get(args[3])),StandardCharsets.UTF_8);
        check(ProfileIdentity.sha(raw).equals("00f254779a5f77767bf813df74695d67c29f69c8b4fe13e74b723ffc0b416d1a"),"actual full ATM hash");
        check(ProfileIdentity.sha(recents).equals("7d4b98e9efed569e2cbf2db78d2fd4c6184e5895bdfaf98e51a209833688518f"),"actual full Recents hash");
        if(!candidate){
            reject("actual252_initializing_null_process","FRAGMENT_ACTIVITY_PROCESS",()->ProfileTaskFragments.parseComplete(raw));
            String live=once(raw,"        app=null","        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}");
            reject("authored_live_process_still_rejects_mixed_children","FRAGMENT_COMPLETE_TASK_CHILDREN",()->ProfileTaskFragments.parseComplete(live));
        }else{
            ProfileTaskFragments.Census census=ProfileTaskFragments.parseComplete(raw);
            @SuppressWarnings("unchecked") Map<Integer,Object> tasks=(Map<Integer,Object>)field(census,"tasks");
            Object task=tasks.get(3335);check(task!=null,"mixed task retained");
            check(((List<?>)field(task,"direct")).size()==1&&((List<?>)field(task,"fragments")).size()==2,"all direct and fragment children");
            check(((List<?>)field(task,"orderedChildren")).size()==3,"complete child order");
            Object initializing=null;
            for(Object fragment:(List<?>)field(task,"fragments"))if("ef85d09".equals(field(fragment,"token"))){
                List<?> values=(List<?>)field(fragment,"observed");check(values.size()==1,"null-process record remains present");initializing=values.get(0);
            }
            check(initializing!=null&&((Integer)field(initializing,"pid"))==-1&&field(initializing,"process")==null,"no fabricated process");
            List<ProfileTargetForeground.Activity> values=proof(recents,raw);
            check(values.size()==3,"three attached activity facts");
            check(values.get(0).token.equals("183968276")&&values.get(1).token.equals("20245990")&&values.get(2).token.equals("87616147"),"exact bottom-to-top order");
            check(values.get(1).user==10&&values.get(1).task==3335&&values.get(1).component.equals("com.tencent.mm/com.tencent.mm.plugin.account.ui.WelcomeActivity"),"initializing identity retained");
            check(!ProfileTaskFragments.emptyFragmentTasks(census,raw).containsKey(3335),"not an empty task");
            cases.add("actual_post_failure_full_ATM_and_Recents_join");
            reject("attached_owned_id_is_not_absent","RETIRED_DETACHED_ATM_ATTACHED",()->ProfileTaskFragments.requireDetachedAbsent(census,Collections.singleton(3335),Collections.singleton("66118b2")));
            reject("foreign_token_cannot_be_rebound","RETIRED_DETACHED_ATM_TOKEN_REUSED",()->ProfileTaskFragments.requireDetachedAbsent(census,Collections.singleton(3333),Collections.singleton("66118b2")));
            String badState=once(raw,"state=INITIALIZING delayedResume=false finishing=false","state=RESUMED delayedResume=false finishing=false");
            reject("null_process_resumed","FRAGMENT_ACTIVITY_PROCESS_STATE",()->ProfileTaskFragments.parseComplete(badState));
            int begin=raw.indexOf("        app=null"),end=raw.indexOf("    * Hist  #0: ActivityRecord{183968276 ",begin);String init=raw.substring(begin,end);
            String badWindow=once(raw,init,once(init,"        windows=[]","        windows=[Window{abc u10 com.tencent.mm/com.tencent.mm.plugin.account.ui.WelcomeActivity}]"));
            reject("null_process_with_window","FRAGMENT_ACTIVITY_PROCESS_WINDOWS",()->ProfileTaskFragments.parseComplete(badWindow));
            String duplicate=once(raw,"        app=null","        app=null\n        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}");
            reject("duplicate_process_field","FRAGMENT_ACTIVITY_PROCESS",()->ProfileTaskFragments.parseComplete(duplicate));
            String badUid=once(raw,"        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a487}");
            reject("live_full_uid_mismatch","FRAGMENT_ACTIVITY_PROCESS_UID",()->ProfileTaskFragments.parseComplete(badUid));
            String badProcess=once(raw,"        app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","        app=ProcessRecord{ef68cda 5373:com.other/u10a486}");
            reject("live_process_name_mismatch","FRAGMENT_ACTIVITY_PROCESS_UID",()->ProfileTaskFragments.parseComplete(badProcess));
            String root=rootBlock(raw),badRoot=once(root,"      app=ProcessRecord{ef68cda 5373:com.tencent.mm/u10a486}","      app=null");
            badRoot=once(badRoot,"state=STOPPED delayedResume=false finishing=false","state=INITIALIZING delayedResume=false finishing=false");
            badRoot=once(badRoot,"      windows=[Window{e806571 u10 com.tencent.mm/com.tencent.mm.ui.LauncherUI}]","      windows=[]");
            final String noRootProcess=once(raw,root,badRoot);ProfileTaskFragments.parseComplete(noRootProcess);
            reject("root_process_proof_still_required","FRAGMENT_RECENT_ROOT_PROCESS",()->resolve(recents,noRootProcess));
            String reordered=once(recents,"TaskFragment{ef85d09 mode=fullscreen}, TaskFragment{9ee5c64 mode=fullscreen}","TaskFragment{9ee5c64 mode=fullscreen}, TaskFragment{ef85d09 mode=fullscreen}");
            reject("changed_child_order","FRAGMENT_RECENT_CHILD_JOIN",()->resolve(reordered,raw));
            String omitted=once(recents,"Activities=[ActivityRecord{183968276 u10 com.tencent.mm/.ui.LauncherUI t3335}, TaskFragment","Activities=[TaskFragment");
            reject("omitted_direct_child","FRAGMENT_RECENT_CHILD_JOIN",()->resolve(omitted,raw));
            String otherTask=once(recents,"Activities=[ActivityRecord{183968276 u10 com.tencent.mm/.ui.LauncherUI t3335},","Activities=[ActivityRecord{183968276 u10 com.tencent.mm/.ui.LauncherUI t3336},");
            reject("direct_child_task_rebound","FRAGMENT_RECENT_CHILD_JOIN",()->resolve(otherTask,raw));
            String duplicateToken=once(raw,"* Hist  #0: ActivityRecord{20245990 ","* Hist  #0: ActivityRecord{87616147 ");
            reject("duplicate_activity_token","FRAGMENT_ACTIVITY_IDENTITY",()->ProfileTaskFragments.parseComplete(duplicateToken));
            String header="\n  * Task{66118b2 #3335 type=standard A=1010486:com.tencent.mm U=10 visible=false visibleRequested=false mode=fullscreen translucent=true sz=3}";
            String wrongSize=once(raw,header,header.replace("sz=3}","sz=2}"));
            reject("incomplete_child_count","FRAGMENT_COMPLETE_HIERARCHY_CHILDREN",()->ProfileTaskFragments.parseComplete(wrongSize));
            String badParent=once(raw,init,once(init,"rootOfTask=false task=Task{66118b2 #3335 ","rootOfTask=false task=Task{66118b2 #3336 "));
            reject("initializing_parent_identity","FRAGMENT_ACTIVITY_PARENT",()->ProfileTaskFragments.parseComplete(badParent));
        }
        List<ProfileTargetForeground.Activity> oldShape=proof(legacyRecent(recents),legacyRaw(raw));
        check(oldShape.size()==3&&oldShape.get(0).token.equals("183968276")&&oldShape.get(1).token.equals("20245990")&&oldShape.get(2).token.equals("87616147"),"existing all-fragment proof preserved");
        cases.add("authored_legacy_all_fragment_shape");
        Map<String,Object> origins=new LinkedHashMap<String,Object>();
        for(Class<?> c:Arrays.<Class<?>>asList(ProfileTaskFragments.class,PublicOwnGroupPhysicalFence.class,ProfileTargetForeground.class,ProfileIdentity.class))
            origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toString());
        JSONObject result=new JSONObject();result.put("schema","hepta253.fragment-process-host-regression.v1");result.put("passed",true);
        result.put("candidate",candidate);result.put("cases",cases);result.put("assertions",assertions);result.put("production_origins",origins);
        result.put("actual_raw_is_post_failed_checker",true);result.put("original_failed_checker_raw_available",false);result.put("phone_operations",0);
        Files.write(output.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
