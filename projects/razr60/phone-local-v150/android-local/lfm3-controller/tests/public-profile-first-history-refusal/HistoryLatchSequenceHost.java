package org.trillionnium.hepta.background;

import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Same original calls against either full 086 History or the current successor. */
public final class HistoryLatchSequenceHost {
    interface Call {void run()throws Exception;}
    private static int checks;
    private static void yes(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static String refuse(Call call)throws Exception{
        try{call.run();throw new AssertionError("history was accepted");}
        catch(Exception expected){return expected.getMessage();}
    }
    private static JSONObject normalized(PublicProfileRecentHistory.Baseline b){
        JSONObject value=new JSONObject(b.evidence());value.remove("history_refusal_reason");return value;
    }
    private static String parsed(PublicProfileRecentHistory.Baseline b,String raw,long at)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation proof=ProfileTaskPolicy.Recents.parseObservation(raw)){
            return refuse(()->b.observeParsed(raw,proof,ForegroundConcurrencyHostTest.TARGET,
                    ForegroundConcurrencyHostTest.root(200),null,7,at));
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!("baseline".equals(args[0])||"current".equals(args[0])))throw new IllegalArgumentException("mode");
        boolean current="current".equals(args[0]);JSONArray sequences=new JSONArray();
        String good=ForegroundConcurrencyHostTest.raw(0),bad=good.replace("cc00009","cc00008");
        for(String route:new String[]{"absence_absence","observe_absence","absence_observe","parsed_parsed"}){
            PublicProfileRecentHistory.Baseline b=ForegroundConcurrencyHostTest.baseline();String first;
            if(route.startsWith("parsed"))first=parsed(b,bad,1001);
            else if(route.startsWith("observe"))first=refuse(()->b.observe(bad,ForegroundConcurrencyHostTest.TARGET,
                    ForegroundConcurrencyHostTest.root(200),null,7,1001));
            else first=refuse(()->b.requireTargetAbsent(bad,ForegroundConcurrencyHostTest.TARGET,1001));
            yes("PUBLIC_HISTORY_PROTECTED_CHANGED".equals(first),"first original guard");
            yes(first.equals(b.evidence().get("history_refusal_reason")),"first stored reason");
            JSONObject afterFirst=normalized(b);String later;
            if(route.endsWith("parsed"))later=parsed(b,good,1002);
            else if(route.endsWith("observe"))later=refuse(()->b.observe(good,ForegroundConcurrencyHostTest.TARGET,
                    ForegroundConcurrencyHostTest.root(201),null,7,1002));
            else later=refuse(()->b.requireTargetAbsent(good,ForegroundConcurrencyHostTest.TARGET,1002));
            yes("PUBLIC_HISTORY_PREVIOUS_REFUSAL".equals(later),"later original refusal remains");
            yes((current?first:later).equals(b.evidence().get("history_refusal_reason")),"expected cause retention");
            yes(afterFirst.similar(normalized(b)),"latch changed custody or last successful history");
            yes(!b.ownedAbsent()&&Boolean.TRUE.equals(b.evidence().get("history_refusal_latched")),"failure became authority");
            sequences.put(new JSONObject().put("route",route).put("first_exception",first).put("later_exception",later)
                    .put("after_first_state",afterFirst).put("after_later_state",normalized(b))
                    .put("stored_reason",b.evidence().get("history_refusal_reason")));
        }
        System.out.println(new JSONObject().put("schema","hepta.profile-history-first-refusal-sequences.v1")
                .put("passed",true).put("mode",args[0]).put("cases",4).put("assertions",checks)
                .put("sequences",sequences).put("phone_operations",0));
    }
}
