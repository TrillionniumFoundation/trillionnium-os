package org.trillionnium.hepta.local;

/** Immutable observation of this control Activity. It is not input/cleanup authority. */
final class BackgroundControlEntry {
    static final String PACKAGE="org.trillionnium.hepta.local";
    static final String COMPONENT=PACKAGE+"/"+PACKAGE+".BackgroundControlActivity";
    static final String AFFINITY=PACKAGE+".background_control";
    static final String GENERATION_EXTRA="hepta_control_generation";
    static final String DISPLAY_EXTRA="hepta_control_display_id";
    static final String UNIQUE_EXTRA="hepta_control_display_unique_id";
    static final String NAME_EXTRA="hepta_control_display_name";
    static final int FLAGS=0x18800000;
    final int uid,task,display;
    final String hostUnique,name,generation;
    private BackgroundControlEntry(int uid,int task,int display,String hostUnique,String name,String generation){
        this.uid=uid;this.task=task;this.display=display;this.hostUnique=hostUnique;this.name=name;this.generation=generation;
    }
    static BackgroundControlEntry bind(int processUid,int appUid,int task,int display,int displayFlags,String displayName,
            boolean displayValid,boolean taskRoot,String component,int launchMode,String affinity,int flags,
            int requestedDisplay,String requestedUnique,String requestedName,String generation){
        need(processUid>=10000&&processUid<100000&&appUid==processUid,"CONTROL_USER_OR_UID");
        need(task>0&&display>1&&displayFlags==7040&&displayValid&&taskRoot,"CONTROL_TASK_OR_DISPLAY");
        need(COMPONENT.equals(component)&&launchMode==0&&AFFINITY.equals(affinity)&&flags==FLAGS,
                "CONTROL_STANDARD_COMPONENT_REQUIRED");
        need(requestedDisplay==display&&requestedUnique!=null&&!requestedUnique.isEmpty()
                &&requestedUnique.length()<=256&&requestedUnique.indexOf('\0')<0
                &&displayName!=null&&!displayName.isEmpty()&&displayName.length()<=256
                &&displayName.indexOf('\0')<0&&displayName.equals(requestedName),"CONTROL_DISPLAY_BINDING");
        need(generation!=null&&generation.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"),
                "CONTROL_GENERATION_BINDING");
        // SDK 34 exposes the ID/name/flags, not Display.getUniqueId()/getType().
        // The unique ID is a host-readback reference, never an App observation
        // or a substitute for the original owned-display policy/input guards.
        return new BackgroundControlEntry(processUid,task,display,requestedUnique,displayName,generation);
    }
    void requireSame(BackgroundControlEntry now){
        need(now!=null&&uid==now.uid&&task==now.task&&display==now.display&&hostUnique.equals(now.hostUnique)
                &&name.equals(now.name)&&generation.equals(now.generation),"CONTROL_INSTANCE_CHANGED");
    }
    String savedIdentity(){return uid+"|"+task+"|"+display+"|"+hostUnique.length()+":"+hostUnique+"|"+name.length()+":"+name+"|"+generation;}
    private static void need(boolean value,String code){if(!value)throw new IllegalArgumentException(code);}
}
