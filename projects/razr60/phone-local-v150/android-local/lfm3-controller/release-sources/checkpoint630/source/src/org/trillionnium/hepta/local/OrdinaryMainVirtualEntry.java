package org.trillionnium.hepta.local;

/** Start-button observation only. This creates no task, input or cleanup authority. */
final class OrdinaryMainVirtualEntry {
    static final String PACKAGE="org.trillionnium.hepta.local";
    static final String COMPONENT=PACKAGE+"/"+PACKAGE+".MainActivity";
    final int uid,task,display;
    final String hostUnique,name,generation;
    private OrdinaryMainVirtualEntry(int uid,int task,int display,String unique,String name,String generation){
        this.uid=uid;this.task=task;this.display=display;hostUnique=unique;this.name=name;this.generation=generation;
    }
    static OrdinaryMainVirtualEntry bind(int processUid,int appUid,int task,int display,int displayFlags,String displayName,
            boolean displayValid,boolean taskRoot,String component,int launchMode,String affinity,int intentFlags,
            int requestedDisplay,String requestedUnique,String requestedName,String generation){
        need(processUid>=10000&&processUid<90000&&appUid==processUid,"MAIN_VD_USER_OR_UID");
        need(task>0&&display>1&&displayFlags==7040&&displayValid&&taskRoot,"MAIN_VD_TASK_OR_DISPLAY");
        need(COMPONENT.equals(component)&&launchMode==2&&PACKAGE.equals(affinity)
                &&intentFlags==BackgroundControlEntry.FLAGS,"MAIN_VD_SINGLE_TASK_COMPONENT_REQUIRED");
        need(requestedDisplay==display&&label(requestedUnique)&&requestedUnique.startsWith("virtual:")
                &&label(displayName)&&displayName.equals(requestedName),"MAIN_VD_DISPLAY_BINDING");
        need(generation!=null&&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"),
                "MAIN_VD_GENERATION_BINDING");
        // SDK-visible ID/name/flags are observations; unique ID is a host reference.
        // The root framework read still supplies and retains the actual unique ID.
        return new OrdinaryMainVirtualEntry(processUid,task,display,requestedUnique,displayName,generation);
    }
    private static boolean label(String value){
        if(value==null||value.isEmpty()||value.length()>256
                ||value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>512)return false;
        for(int i=0;i<value.length();i++)if(value.charAt(i)<32||value.charAt(i)==127)return false;
        return true;
    }
    private static void need(boolean ok,String reason){if(!ok)throw new IllegalArgumentException(reason);}
}
