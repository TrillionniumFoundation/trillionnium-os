package org.trillionnium.hepta.background;

import android.os.SystemClock;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Complete original retirement/reader/custody with explicitly inert Android IO.
 * The baseline variant uses the exact old adapter reconstructed by inverse. */
public final class NotesPhysicalConcurrencyHostTest {
    private static boolean baseline;
    private static int cases,checks,mode,changeAt,factCalls;
    private static final List<String> names=new ArrayList<String>();
    interface Work {void run()throws Exception;}
    private static void yes(boolean value){checks++;if(!value)throw new AssertionError("physical retirement boundary");}
    private static String cause(Throwable value){while(value.getCause()!=null)value=value.getCause();return String.valueOf(value.getMessage());}
    private static void refuses(String code,Work work)throws Exception{
        try{work.run();}catch(Exception error){yes(code==null||cause(error).contains(code));return;}
        throw new AssertionError("missing refusal: "+code);
    }
    private static void test(String name,Work work)throws Exception{
        mode=0;changeAt=0;factCalls=0;work.run();cases++;names.add(name);System.out.println("PASS "+name);
    }
    public static Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> facts(){
        factCalls++;
        Map<Integer,PublicOwnGroupPhysicalFence.DisplayFacts> values=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.DisplayFacts>(PublicPhysicalAuditHostTest.displays());
        int effective=changeAt==0||factCalls>=changeAt?mode:0;
        if(effective==1)values.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,2,1,2992,1224));
        if(effective==2)values.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",1,1,0,1224,2992));
        if(effective==3)values.put(1,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,2,2,1272,1080));
        if(effective==4)values.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:9000",1,2,0,1224,2992));
        if(effective==5)values.remove(1);
        if(effective==6)values.put(0,new PublicOwnGroupPhysicalFence.DisplayFacts(1,"local:1001",1,1,0,1080,1272));
        return values;
    }
    private static NotesTokenRetirementHostTest.World world()throws Exception{return new NotesTokenRetirementHostTest.World(1);}
    private static void completed(NotesTokenRetirementHostTest.World w)throws Exception{
        w.run();w.released();yes(w.calls==1&&w.effects.equals(Collections.singletonList(300))&&w.custody.known());
        yes(w.forbidden==0&&w.live.containsKey(100)&&w.live.containsKey(101)&&!w.live.containsKey(300));
    }
    private static void dynamicDuringRead(int change)throws Exception{
        NotesTokenRetirementHostTest.World w=world();mode=change;changeAt=2;
        if(baseline){refuses("PHYSICAL_CHANGED_DURING_READ",w::run);yes(w.calls==0&&!w.custody.known());}
        else completed(w);
    }
    private static void dynamicBeforeEffect(int change)throws Exception{
        NotesTokenRetirementHostTest.World w=world();w.beforeEffect=x->mode=change;
        if(baseline){refuses("PHYSICAL_CHANGED",w::run);yes(w.calls==0&&!w.custody.known());}
        else completed(w);
    }
    private static void dynamicAfterEffect(int change)throws Exception{
        NotesTokenRetirementHostTest.World w=world();w.afterEffect=x->mode=change;
        if(baseline){refuses("PHYSICAL_CHANGED",w::run);yes(w.calls==1&&!w.custody.known());}
        else completed(w);
    }
    @SuppressWarnings("unchecked")
    private static Map<Integer,String> observed(Object physical,String name)throws Exception{
        Field field=physical.getClass().getDeclaredField(name);field.setAccessible(true);
        return (Map<Integer,String>)field.get(physical);
    }
    private static PublicPersonalNotesRetirement.Port inertPort(final PublicPersonalNotesRetirement.Sample sample){
        return new PublicPersonalNotesRetirement.Port(){
            public PublicPersonalNotesRetirement.Sample read(){return sample;}
            public void remove(PublicPersonalNotesRetirement.Effect effect){throw new AssertionError("no effect in freshness test");}
            public long now(){return sample.end;}
            public void awaitRead(){throw new AssertionError("no wait in freshness test");}
        };
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==1&&(args[0].equals("baseline")||args[0].equals("candidate")));baseline=args[0].equals("baseline");
        test("unchanged physical devices retain original complete cleanup",()->completed(world()));
        test("main rotation during complete physical read",()->dynamicDuringRead(1));
        test("main ON to OFF during complete physical read",()->dynamicDuringRead(2));
        test("cover wake rotation and geometry during complete physical read",()->dynamicDuringRead(3));
        test("main rotation between initial and final effect sample",()->dynamicBeforeEffect(1));
        test("main ON to OFF between initial and final effect sample",()->dynamicBeforeEffect(2));
        test("cover geometry between initial and final effect sample",()->dynamicBeforeEffect(3));
        test("main rotation after single original WCT return",()->dynamicAfterEffect(1));
        test("cover wake after single original WCT return",()->dynamicAfterEffect(3));
        test("changed unique physical device during read still refuses",()->{
            NotesTokenRetirementHostTest.World w=world();mode=4;changeAt=2;
            refuses("PHYSICAL_CHANGED_DURING_READ",w::run);yes(w.calls==0);
        });
        test("changed unique physical device before effect still refuses",()->{
            NotesTokenRetirementHostTest.World w=world();w.beforeEffect=x->mode=4;
            refuses("PHYSICAL_CHANGED",w::run);yes(w.calls==0);
        });
        test("missing cover physical identity still refuses",()->{
            NotesTokenRetirementHostTest.World w=world();mode=5;changeAt=2;
            refuses("PHYSICAL_CHANGED_DURING_READ",w::run);yes(w.calls==0);
        });
        test("physical display key mismatch during read still refuses",()->{
            NotesTokenRetirementHostTest.World w=world();mode=6;changeAt=2;
            refuses("PHYSICAL_CHANGED_DURING_READ",w::run);yes(w.calls==0);
        });
        test("nonphysical DisplayFacts type remains invalid",()->
            refuses("PHYSICAL_DISPLAY_IDENTITY_INVALID",()->new PublicOwnGroupPhysicalFence.DisplayFacts(0,"local:1000",2,2,0,1224,2992)));
        test("owned task escape to main remains no-effect refusal",()->{
            NotesTokenRetirementHostTest.World w=world();w.beforeEffect=x->x.live.get(300).displayId=0;
            refuses(null,w::run);yes(w.calls==0&&!w.custody.known());
        });
        test("complete recents changed body remains no-effect refusal",()->{
            NotesTokenRetirementHostTest.World w=world();w.beforeEffect=x->x.historySuffix="foreign tail changed\n";
            refuses(null,w::run);yes(w.calls==0&&!w.custody.known());
        });
        test("original deadline expiry remains no-effect refusal",()->{
            NotesTokenRetirementHostTest.World w=world();w.beforeEffect=x->SystemClock.now=x.deadline;
            refuses(null,w::run);yes(w.calls==0&&!w.custody.known());
        });
        test("exact 1500ms sample accepted but 1501ms rejected",()->{
            NotesTokenRetirementHostTest.World w=world();PublicPersonalNotesRetirement.Sample actual=w.adapter.read();long end=actual.end;
            PublicPersonalNotesRetirement.Sample edge=new PublicPersonalNotesRetirement.Sample(actual.frame,w.recents(),actual.actualTasks,actual.physical,end-1500,end,7,NotesTokenRetirementHostTest.UID);
            yes(edge.end-edge.begin==1500);
            refuses("SAMPLE_INCOMPLETE",()->new PublicPersonalNotesRetirement.Sample(actual.frame,w.recents(),actual.actualTasks,actual.physical,end-1501,end,7,NotesTokenRetirementHostTest.UID));
            yes(w.calls==0);
        });
        test("actual retirement fresh method keeps exact 1500ms cutoff",()->{
            NotesTokenRetirementHostTest.World w=world();PublicPersonalNotesRetirement.Sample actual=w.adapter.read();long end=actual.end;
            PublicPersonalNotesRetirement.Sample edge=new PublicPersonalNotesRetirement.Sample(actual.frame,w.recents(),actual.actualTasks,actual.physical,end-1500,end,7,NotesTokenRetirementHostTest.UID);
            PublicPersonalNotesRetirement retirement=new PublicPersonalNotesRetirement(w.custody,inertPort(edge),w.deadline);
            Method fresh=PublicPersonalNotesRetirement.class.getDeclaredMethod("fresh",PublicPersonalNotesRetirement.Sample.class,long.class);fresh.setAccessible(true);
            fresh.invoke(retirement,edge,end);yes(true);
            refuses("DEADLINE_OR_STALE",()->fresh.invoke(retirement,edge,end+1));yes(w.calls==0);
        });
        test("complete differing display observations remain available without authority",()->{
            NotesTokenRetirementHostTest.World w=world();mode=1;changeAt=2;
            if(baseline){refuses("PHYSICAL_CHANGED_DURING_READ",w.adapter::read);yes(w.calls==0);return;}
            PublicPersonalNotesRetirement.Sample sample=w.adapter.read();
            Field last=PublicPersonalNotesRetirementAdapter.class.getDeclaredField("lastPhysicalObservation");last.setAccessible(true);Object physical=last.get(w.adapter);
            Map<Integer,String> before=observed(physical,"beforeObservedFacts"),after=observed(physical,"afterObservedFacts");
            yes(before.get(0).equals("0|local:1000|1|2|0|1224|2992"));
            yes(after.get(0).equals("0|local:1000|1|2|1|2992|1224"));
            yes(!before.equals(after)&&sample.physical.size()==2&&w.calls==0);
            refuses(null,()->before.put(0,"changed"));refuses(null,()->after.put(0,"changed"));
        });
        JSONObject out=new JSONObject().put("schema","hepta.notes-physical-retirement-concurrency-host.v1")
            .put("all_pass",true).put("variant",baseline?"baseline":"candidate").put("cases",cases).put("assertions",checks)
            .put("case_names",names).put("phone_operations",0).put("android_io_synthetic",true)
            .put("actual_production_retirement_and_adapter_executed",true).put("phone_parallel_use_qualified",false);
        System.out.println(out.toString());
    }
}
