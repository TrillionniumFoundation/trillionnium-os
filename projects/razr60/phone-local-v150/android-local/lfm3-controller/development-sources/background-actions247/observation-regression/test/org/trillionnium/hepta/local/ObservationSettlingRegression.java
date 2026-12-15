package org.trillionnium.hepta.local;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONObject;
import org.json.JSONArray;

/** Exercises complete-product policy through a deterministic read-only boundary. */
public final class ObservationSettlingRegression {
    static int assertions,cases;
    interface Checked {void run()throws Exception;}
    static void need(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    static void refusal(String code,boolean stale,Checked work)throws Exception{
        try{work.run();throw new AssertionError("expected "+code);}
        catch(Exception e){need(code.equals(e.getMessage()),"reason: "+e);need(GeneralAppObservation.stale(e)==stale,"typed classification");}
        cases++;
    }
    static final class Frame implements AutoCloseable{int closes;public void close(){closes++;}}
    static final class Boundary implements GeneralAppObservation.Readiness<Frame>{
        long time=100,readCost;int reads,pauses,rejections,currentChecks,staleBeforeSuccess;
        boolean alwaysStale,cancelled,cancelAfterRead,cancelAfterPause,interruptPause,backwardsRead,backwardsPause,returnNull;
        Exception hard;Frame last;
        public long now(){return time;}
        public void requireCurrent(){currentChecks++;if(cancelled)throw new IllegalStateException("ORIGINAL_RUN_CANCELLED");}
        public Frame read()throws Exception{
            reads++;time+=readCost;if(backwardsRead)time-=1000;if(cancelAfterRead)cancelled=true;
            if(hard!=null)throw hard;
            if(alwaysStale||reads<=staleBeforeSuccess)
                throw new GeneralAppObservation.StaleFrame(reads%2==0?"GENERAL_APP_TARGET_WINDOWS_EMPTY":"GENERAL_APP_ROOT_UNAVAILABLE");
            return returnNull?null:(last=new Frame());
        }
        public void rejected(GeneralAppObservation.StaleFrame failure,int count){rejections++;need(count==rejections,"one reject per attempt");}
        public void pause(long ms)throws Exception{
            pauses++;need(ms>0&&ms<=125,"bounded positive pause");
            if(interruptPause)throw new InterruptedException("WAIT_INTERRUPTED");
            time+=ms;if(backwardsPause)time-=1000;if(cancelAfterPause)cancelled=true;
        }
        Frame settle(long deadline)throws Exception{return GeneralAppObservation.settleObservation(this,deadline);}
    }
    static JSONObject row(String path,String id,String parent,Object text)throws Exception{
        return new JSONObject().put("path",path).put("id",id).put("parent",parent).put("text",text);
    }
    public static void main(String[] args)throws Exception{
        Path jar=Path.of(args[0]).toRealPath();
        for(Class<?> type:new Class<?>[]{GeneralAppObservation.class,GeneralAppObservation.Readiness.class,GeneralAppObservation.StaleFrame.class})
            need(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"actual full product class origin");
        Boundary a=new Boundary();Frame first=a.settle(16100);
        need(a.reads==1&&a.pauses==0&&first.closes==0,"complete frame returns directly");first.close();cases++;
        Boundary b=new Boundary();b.staleBeforeSuccess=3;Frame fresh=b.settle(16100);
        need(b.reads==4&&b.pauses==3&&b.rejections==3&&b.time==475&&fresh.closes==0,"new complete frame after transient disappearance");fresh.close();cases++;
        for(String code:Arrays.asList("GENERAL_APP_ROOT_WINDOW_OWNER","GENERAL_APP_ROOT_PACKAGE_OWNER","GENERAL_APP_WINDOW_TYPE_UNKNOWN","GENERAL_APP_WINDOWS_UNKNOWN","GENERAL_APP_WINDOW_SET_TOO_LARGE","GENERAL_APP_ROOT_UNAVAILABLE")){
            Boundary d=new Boundary();d.hard=new IllegalStateException(code);
            refusal(code,false,()->d.settle(16100));need(d.reads==1&&d.pauses==0&&d.rejections==0,"hard error text never enables retry");
        }
        Boundary forever=new Boundary();forever.alwaysStale=true;
        refusal("GENERAL_APP_TARGET_WINDOWS_EMPTY",true,()->forever.settle(16100));
        need(forever.reads==32&&forever.pauses==31&&forever.time==3975,"fixed read and wait bounds");
        Boundary shorter=new Boundary();shorter.alwaysStale=true;
        refusal("GENERAL_APP_OBSERVATION_SETTLE_DEADLINE",true,()->shorter.settle(350));
        need(shorter.reads==2&&shorter.pauses==2&&shorter.time==350,"original short deadline not renewed");
        Boundary slow=new Boundary();slow.alwaysStale=true;slow.readCost=4100;
        refusal("GENERAL_APP_ROOT_UNAVAILABLE",true,()->slow.settle(16100));need(slow.reads==1&&slow.pauses==0,"no new settle period after slow read");
        Boundary complete=new Boundary();complete.readCost=5000;Frame own=complete.settle(16100);
        need(complete.reads==1&&complete.pauses==0&&own.closes==0,"fresh ownership proof can use original capture budget");own.close();cases++;
        Boundary late=new Boundary();late.readCost=16000;
        refusal("GENERAL_APP_OBSERVATION_SETTLE_DEADLINE",true,()->late.settle(16100));
        need(late.last.closes==1&&late.reads==1&&late.pauses==0,"late frame retired");
        Boundary cancelled=new Boundary();cancelled.cancelled=true;
        refusal("ORIGINAL_RUN_CANCELLED",false,()->cancelled.settle(16100));need(cancelled.reads==0,"cancel before first read");
        Boundary cancelRead=new Boundary();cancelRead.cancelAfterRead=true;
        refusal("ORIGINAL_RUN_CANCELLED",false,()->cancelRead.settle(16100));need(cancelRead.last.closes==1,"cancel after read closes frame");
        Boundary cancelPause=new Boundary();cancelPause.alwaysStale=true;cancelPause.cancelAfterPause=true;
        refusal("ORIGINAL_RUN_CANCELLED",false,()->cancelPause.settle(16100));need(cancelPause.reads==1&&cancelPause.pauses==1,"cancel during wait stops next read");
        Boundary interrupted=new Boundary();interrupted.alwaysStale=true;interrupted.interruptPause=true;
        refusal("WAIT_INTERRUPTED",false,()->interrupted.settle(16100));need(interrupted.reads==1&&interrupted.pauses==1,"interruption propagated");
        Boundary reversed=new Boundary();reversed.backwardsRead=true;
        refusal("GENERAL_APP_OBSERVATION_CLOCK_CHANGED",false,()->reversed.settle(16100));need(reversed.last.closes==1,"regressed clock retires frame");
        Boundary reversePause=new Boundary();reversePause.alwaysStale=true;reversePause.backwardsPause=true;
        refusal("GENERAL_APP_OBSERVATION_CLOCK_CHANGED",false,()->reversePause.settle(16100));need(reversePause.reads==1,"no read after clock regression");
        for(long budget:new long[]{0,100}){Boundary bad=new Boundary();refusal("GENERAL_APP_OBSERVATION_SETTLE_BUDGET",false,()->bad.settle(budget));need(bad.reads==0,"invalid starting budget");}
        Boundary overflow=new Boundary();overflow.time=Long.MAX_VALUE-10;
        refusal("GENERAL_APP_OBSERVATION_SETTLE_BUDGET",false,()->overflow.settle(Long.MAX_VALUE));need(overflow.reads==0,"overflow refused");
        Boundary unknown=new Boundary();unknown.returnNull=true;
        refusal("GENERAL_APP_OBSERVATION_RESULT_UNKNOWN",false,()->unknown.settle(16100));need(unknown.pauses==0,"null never becomes complete frame");
        refusal("GENERAL_APP_TARGET_DISPLAY_NOT_OBSERVED",true,()->GeneralAppObservation.requireWindowRows(false,null));
        refusal("GENERAL_APP_TARGET_WINDOWS_UNAVAILABLE",true,()->GeneralAppObservation.requireWindowRows(true,null));
        refusal("GENERAL_APP_TARGET_WINDOWS_EMPTY",true,()->GeneralAppObservation.requireWindowRows(true,Collections.emptyList()));
        GeneralAppObservation.requireWindowRows(true,Collections.singletonList(new Object()));cases++;
        GeneralAppObservation.requireWindowRows(true,Collections.nCopies(8,new Object()));cases++;
        refusal("GENERAL_APP_WINDOW_SET_TOO_LARGE",false,()->GeneralAppObservation.requireWindowRows(true,Collections.nCopies(9,new Object())));
        JSONArray beforeRows=new JSONArray(),afterRows=new JSONArray();
        for(int i=0;i<50;i++){
            beforeRows.put(row("0/"+i,"n"+i,"n0","same"));
            afterRows.put(row("0/"+i,"n"+(i+1),"n1",i==49?"timer 02":"same"));
        }
        JSONObject difference=GeneralAppObservation.compareGraphRows(beforeRows,afterRows);
        need(difference.getInt("changed_path_count")==50&&difference.getInt("content_changed_path_count")==1
            &&difference.getInt("generated_ids_only_path_count")==49,"real content distinguished from generated ID churn");
        need(difference.getJSONArray("examples").length()==16&&difference.getBoolean("examples_truncated"),"bounded examples with complete counts");
        need(difference.getJSONArray("examples").getJSONObject(0).getString("path").equals("0/49"),"real content difference prioritized over numbering");
        need(difference.getJSONObject("changed_field_counts").getInt("id")==50
            &&difference.getJSONObject("changed_field_counts").getInt("text")==1,"all changed fields counted");cases++;
        JSONObject identical=GeneralAppObservation.compareGraphRows(beforeRows,beforeRows);
        need(identical.getInt("changed_path_count")==0&&identical.getJSONArray("examples").length()==0,"identical values stay identical");cases++;
        String longText=String.join("",Collections.nCopies(2000,"x"));
        JSONObject large=GeneralAppObservation.compareGraphRows(new JSONArray().put(row("0","n1","",longText)),
            new JSONArray().put(row("0","n1","","changed")));
        JSONObject omitted=large.getJSONArray("examples").getJSONObject(0).getJSONObject("before").getJSONObject("text");
        need(omitted.getBoolean("value_omitted")&&omitted.getInt("characters")==2000
            &&omitted.getString("sha256").equals(org.trillionnium.hepta.background.GeneralAppContract.sha(longText.getBytes(java.nio.charset.StandardCharsets.UTF_8))),
            "large private values bounded by length and exact hash");cases++;
        JSONObject moved=GeneralAppObservation.compareGraphRows(new JSONArray().put(row("0/0","n1","","old")),
            new JSONArray().put(row("0/1","n1","","new")));
        need(moved.getInt("changed_path_count")==2&&moved.getInt("content_changed_path_count")==2,"added and removed paths recorded");cases++;
        JSONObject typed=GeneralAppObservation.compareGraphRows(new JSONArray().put(row("0","n1","",JSONObject.NULL)),
            new JSONArray().put(row("0","n1","","null")));
        need(typed.getJSONObject("changed_field_counts").getInt("text")==1,"literal null text is distinct from absent value");cases++;
        System.out.println(new JSONObject().put("status","PASS").put("cases",cases).put("assertions",assertions)
            .put("product_jar",jar.toString()).put("production_classes_compiled",0).put("read_only_boundary_doubled",true)
            .put("model_calls",0).put("phone_actions",0));
    }
}
