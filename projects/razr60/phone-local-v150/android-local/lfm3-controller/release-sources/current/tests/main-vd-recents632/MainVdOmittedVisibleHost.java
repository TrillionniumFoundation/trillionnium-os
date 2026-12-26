package org.trillionnium.hepta.background;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;

/** Authored synthetic recents only. No phone capture or device identity is used. */
public final class MainVdOmittedVisibleHost {
    private static final String MAIN="org.trillionnium.hepta.local/.MainActivity";
    private static final String CONTROL="org.trillionnium.hepta.local/.BackgroundControlActivity";
    private static final String AFFINITY="10481:org.trillionnium.hepta.local";
    private static final String NON_HOME="PHYSICAL_OMITTED_VISIBLE_NON_HOME";
    private static final JSONArray cases=new JSONArray();
    private static int checks;

    private static void require(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    private static String sha(String value)throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder out=new StringBuilder();for(byte b:digest)out.append(String.format("%02x",b&255));return out.toString();
    }
    private static String row(int ordinal,int task,int display,String token,String activityToken,boolean background){
        String component=background?CONTROL:MAIN,affinity=AFFINITY+(background?".background_control":"");
        return "  * Recent #"+ordinal+": Task{"+token+" #"+task+" type=standard A="+affinity+"}\n"
            +"    userId=0 effectiveUid=u0a481 mCallingUid=0\n"
            +"    affinity="+affinity+"\n"
            +"    intent={flg=0x18800000 cmp="+component+"}\n"
            +"    taskId="+task+" rootTaskId="+task+"\n"
            +"    autoRemoveRecents=true isPersistable=false activityType=1\n"
            +"    Activities=[ActivityRecord{"+activityToken+" u0 "+component+" t"+task+"}]\n"
            +"    mActivityComponent="+component+"\n"
            +"    lastDisplayId="+display+"\n";
    }
    private static String recents(boolean visible){
        String raw="ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)\n"
            +"mRecentsUid=1000\nmRecentsComponent=ComponentInfo{com.example.recents/.Main}\n"
            +"mFreezeTaskListReordering=false\nmFreezeTaskListReorderingPendingTimeout=false\n"
            +"  Recent tasks:\n"+row(0,7001,7,"ca11","ca12",false);
        if(visible)raw+="  Visible recent tasks (most recent first):\n"
            +"  * RecentTaskInfo #0:\n"
            +"    id=7001 userId=0 hasTask=true lastActiveTime=1000\n"
            +"    isExcluded=false supportsSplitScreenMultiWindow=true\n"
            +"    baseIntent=Intent { flg=0x18800000 cmp="+MAIN+" }\n"
            +"    lastDisplayId=7\n";
        return raw;
    }
    private static String change(String raw,String before,String after){
        require(raw.contains(before)&&raw.indexOf(before)==raw.lastIndexOf(before),"exactly one authored field: "+before);
        return raw.replace(before,after);
    }
    private static PublicOwnGroupPhysicalFence.RecentCensus accepts(String name,String raw)throws Exception{
        PublicOwnGroupPhysicalFence.RecentCensus value=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        require(value.rawSha256.equals(sha(raw)),"original synthetic input bytes must be preserved");
        require(value.records.keySet().equals(Collections.singleton(7001))&&value.allIds.equals(Collections.singleton(7001)),
                "complete authored membership must be retained");
        cases.put(new JSONObject().put("name",name).put("passed",true).put("synthetic_input",true));return value;
    }
    private static void rejects(String name,String raw,String expected)throws Exception{
        String actual=null;
        try{PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);}
        catch(IllegalArgumentException refused){actual=refused.getMessage();}
        require(expected.equals(actual),name+" expected "+expected+", actual "+actual);
        cases.put(new JSONObject().put("name",name).put("passed",true).put("synthetic_input",true).put("refusal",actual));
    }
    public static void main(String[] args)throws Exception{
        require(args.length==2,"complete JAR and output required");
        String jar=new File(args[0]).getCanonicalPath();
        for(Class<?> production:new Class<?>[]{PublicOwnGroupPhysicalFence.class,ProfileTaskPolicy.class,
                BackgroundOwnedSingleTask.class,ProfileIdentity.class})
            require(new File(production.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalPath().equals(jar),
                    "production class must come from complete JAR: "+production.getName());
        JSONObject report=new JSONObject().put("schema","hepta631.public-main-vd-synthetic.v1").put("passed",false)
            .put("synthetic_inputs_only",true).put("device_replay",false).put("phone_operations",0)
            .put("model_executions",0).put("production_overlay",false).put("production_stubs",false)
            .put("grants_input_or_cleanup_authority",false).put("cases",cases);
        try{
            String after=recents(false);
            accepts("synthetic_visible_main_vd",recents(true));
            PublicOwnGroupPhysicalFence.RecentCensus value=accepts("synthetic_omitted_visible_main_vd",after);
            PublicOwnGroupPhysicalFence.RecentRecord r=value.records.get(7001);
            require(r.task==7001&&r.root==7001&&r.user==0&&r.uid==10481&&r.display==7,"authored identity");
            require("ca11".equals(r.token)&&AFFINITY.equals(r.affinity)&&"18800000".equals(r.flags),"authored labels");
            require(!r.visible&&!r.hasTask&&value.hiddenLabels.isEmpty(),"no fabricated Visible or task membership");
            require(r.rawBody.contains("ActivityRecord{ca12 u0 "+MAIN+" t7001}"),"authored Activity retained");
            rejects("wrong_uid",change(after,"effectiveUid=u0a481","effectiveUid=u0a482"),NON_HOME);
            rejects("wrong_root",change(after,"taskId=7001 rootTaskId=7001","taskId=7001 rootTaskId=7002"),NON_HOME);
            rejects("main_physical_display",change(after,"lastDisplayId=7","lastDisplayId=0"),NON_HOME);
            rejects("cover_physical_display",change(after,"lastDisplayId=7","lastDisplayId=1"),NON_HOME);
            rejects("wrong_flags",change(after,"flg=0x18800000","flg=0x18000000"),NON_HOME);
            rejects("wrong_component",change(after,"mActivityComponent="+MAIN,"mActivityComponent="+CONTROL),NON_HOME);
            rejects("wrong_header_affinity",change(after,"A="+AFFINITY+"}","A="+AFFINITY+".foreign}"),NON_HOME);
            rejects("not_auto_removed",change(after,"autoRemoveRecents=true isPersistable=false activityType=1",
                    "autoRemoveRecents=false isPersistable=false activityType=1"),"PHYSICAL_OMITTED_VISIBLE_MAIN_VD_LIFECYCLE");
            rejects("persistable",change(after,"autoRemoveRecents=true isPersistable=false activityType=1",
                    "autoRemoveRecents=true isPersistable=true activityType=1"),"PHYSICAL_OMITTED_VISIBLE_MAIN_VD_LIFECYCLE");
            rejects("activity_task_mismatch",change(after," t7001}]"," t7002}]"),"PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY");
            rejects("activity_component_mismatch",change(after,MAIN+" t7001}",CONTROL+" t7001}"),"PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY");
            rejects("activity_absent",change(after,"Activities=[ActivityRecord{ca12 u0 "+MAIN+" t7001}]","Activities=[]"),
                    "PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY");
            rejects("two_main_vd_controllers",after+row(1,7002,8,"cb11","cb12",false),"PHYSICAL_OMITTED_VISIBLE_MULTIPLE_CONTROLLERS");
            rejects("main_and_background_controllers",after+row(1,7002,8,"cb11","cb12",true),"PHYSICAL_OMITTED_VISIBLE_MULTIPLE_CONTROLLERS");
            accepts("existing_physical_main_shape",change(change(after,"lastDisplayId=7","lastDisplayId=0"),
                    "flg=0x18800000","flg=0x10200000"));
            accepts("existing_background_control_shape",after.replace(row(0,7001,7,"ca11","ca12",false),row(0,7001,7,"ca11","ca12",true)));
            require(cases.length()==18,"closed public suite");report.put("passed",true);
        }catch(Throwable error){report.put("error",error.getClass().getName()+": "+error.getMessage());}
        report.put("case_count",cases.length()).put("checks",checks);
        Files.write(Paths.get(args[1]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(report.toString());if(!report.getBoolean("passed"))System.exit(1);
    }
}
