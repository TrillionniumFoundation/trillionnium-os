package org.trillionnium.hepta.local;
public final class BackgroundControlEntryHost {
    static int cases,assertions;
    interface Act{void run();}
    static void need(boolean b,String s){assertions++;if(!b)throw new AssertionError(s);}
    static void reject(String name,Act a){boolean refused=false;try{a.run();}catch(IllegalArgumentException expected){refused=true;}need(refused,name);cases++;System.out.println("PASS "+name);}
    static Object[] values(){return new Object[]{10481,10481,71,809,7040,"HeptaOwnedDisplay",true,true,BackgroundControlEntry.COMPONENT,0,BackgroundControlEntry.AFFINITY,0x18800000,809,"virtual:root:42","HeptaOwnedDisplay","01234567-89ab-cdef-0123-456789abcdef"};}
    static BackgroundControlEntry bind(Object[] v){return BackgroundControlEntry.bind((int)v[0],(int)v[1],(int)v[2],(int)v[3],(int)v[4],(String)v[5],(boolean)v[6],(boolean)v[7],(String)v[8],(int)v[9],(String)v[10],(int)v[11],(int)v[12],(String)v[13],(String)v[14],(String)v[15]);}
    static void bad(String name,int index,Object value){reject(name,()->{Object[] v=values();v[index]=value;bind(v);});}
    public static void main(String[] args){
        BackgroundControlEntry a=bind(values()),b=bind(values());a.requireSame(b);need(a.savedIdentity().equals(b.savedIdentity()),"stable restoration identity");cases++;
        bad("physical_main_display",3,0);bad("physical_cover_display",3,1);bad("invalid_display_id",3,-1);
        bad("wrong_public_flags",4,0);bad("invalid_display",6,false);bad("nested_task",7,false);bad("unknown_task",2,-1);
        bad("another_user_same_package",0,1110481);bad("app_uid_disagreement",1,10482);
        bad("main_component_cannot_alias_controller",8,BackgroundControlEntry.PACKAGE+"/"+BackgroundControlEntry.PACKAGE+".MainActivity");
        bad("singleTask_forbidden",9,2);bad("singleTop_forbidden",9,1);bad("personal_affinity_forbidden",10,BackgroundControlEntry.PACKAGE);
        bad("reuse_flags_forbidden",11,0x10000000);bad("intent_display_disagreement",12,810);bad("actual_name_disagreement",5,"other-display");
        bad("missing_host_unique_reference",13,"");bad("malformed_generation",15,"0123456789abcdef0123456789abcdef");
        bad("uppercase_generation",15,"ABCDEF01-89ab-cdef-0123-456789abcdef");
        reject("recreated_task_id_changed",()->{Object[] v=values();v[2]=72;a.requireSame(bind(v));});
        reject("generation_changed",()->{Object[] v=values();v[15]="01234567-89ab-cdef-0123-456789abcdee";a.requireSame(bind(v));});
        reject("host_unique_reference_changed",()->{Object[] v=values();v[13]="virtual:root:43";a.requireSame(bind(v));});
        need(a.hostUnique.equals("virtual:root:42"),"host reference retained");
        System.out.println("RESULT cases="+cases+" assertions="+assertions+" all_pass=true; grants_input_authority=false");
    }
}
