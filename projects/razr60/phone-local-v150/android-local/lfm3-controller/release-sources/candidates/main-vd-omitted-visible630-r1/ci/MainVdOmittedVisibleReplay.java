package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** HOST evidence replay. Fixture parsing grants no Android ownership or input. */
public final class MainVdOmittedVisibleReplay {
    private static int checks;
    private static void need(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static String sha(byte[] b)throws Exception{
        StringBuilder s=new StringBuilder();
        for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));
        return s.toString();
    }
    private static Set<Integer> ids(JSONArray a){
        Set<Integer> r=new LinkedHashSet<Integer>();
        for(int i=0;i<a.length();i++)need(r.add(a.getInt(i)),"expected duplicate id");
        return r;
    }
    private static JSONArray chain(Throwable e){
        JSONArray a=new JSONArray();
        for(Throwable x=e;x!=null;x=x.getCause())a.put(new JSONObject().put("class",x.getClass().getName()).put("message",String.valueOf(x.getMessage())));
        return a;
    }
    private static String source(Class<?> c)throws Exception{
        return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath().normalize().toString();
    }
    private static void census(JSONObject spec,String raw,PublicOwnGroupPhysicalFence.RecentCensus c)throws Exception{
        JSONObject expect=spec.getJSONObject("census");
        need(c.rawSha256.equals(sha(raw.getBytes(StandardCharsets.UTF_8))),"raw SHA changed");
        need(c.records.keySet().equals(ids(expect.getJSONArray("records"))),"record membership changed");
        need(c.allIds.equals(ids(expect.getJSONArray("all_ids"))),"all IDs changed");
        need(c.hiddenLabels.keySet().equals(ids(expect.getJSONArray("hidden_ids"))),"hidden membership changed");
        String history=c.historyExcept(Collections.<Integer>emptySet());
        for(Integer id:c.records.keySet()){
            PublicOwnGroupPhysicalFence.RecentRecord row=c.records.get(id);
            need(row.task==id&&row.rawBody!=null&&raw.contains(row.rawBody),"complete raw row not retained");
            need(history.contains("internal|"+row.task+"|"+row.token+"|"+row.affinity+"|"),"internal history fact dropped");
        }
        for(String hidden:c.hiddenLabels.values())need(history.contains("hidden|"+hidden),"hidden history fact dropped");
        if(expect.has("no_visible")&&expect.getBoolean("no_visible")){
            for(PublicOwnGroupPhysicalFence.RecentRecord row:c.records.values())
                need(!row.visible&&!row.hasTask,"omitted Visible manufactured attachment");
        }
        if(expect.has("main_id")){
            PublicOwnGroupPhysicalFence.RecentRecord m=c.records.get(expect.getInt("main_id"));
            need(m!=null&&m.user==0&&m.uid==10481&&m.root==m.task,"Main identity changed");
            need(m.display==expect.getInt("main_display"),"Main display changed");
            need(m.activity.equals("org.trillionnium.hepta.local/org.trillionnium.hepta.local.MainActivity"),"Main component changed");
        }
        if(expect.has("history_candidates"))
            need(c.historyCandidateIds().equals(ids(expect.getJSONArray("history_candidates"))),"history candidate facts changed");
        if(expect.has("attached_history_must_refuse")){
            Set<Integer> attached=ids(expect.getJSONArray("attached_history_must_refuse"));
            boolean refused=false;
            try{c.requireHistoryCandidatesDetached(attached);}catch(IllegalArgumentException e){
                refused="PHYSICAL_HISTORY_CANDIDATE_ATTACHED".equals(e.getMessage());
            }
            need(refused,"parsing alone was mistaken for current detachment");
        }
        if(expect.optBoolean("immutable_maps",false)){
            boolean refused=false;
            try{c.records.clear();}catch(UnsupportedOperationException e){refused=true;}
            need(refused,"records mutable");
        }
    }
    public static void main(String[] args)throws Exception{
        need(args.length==6,"usage phase manifest result fence-code-source dependency-code-source fixture-root");
        String phase=args[0];need(phase.equals("baseline")||phase.equals("candidate"),"phase");
        Path manifest=Paths.get(args[1]).toAbsolutePath().normalize(),result=Paths.get(args[2]).toAbsolutePath().normalize();
        Path fixtureRoot=Paths.get(args[5]).toRealPath();
        JSONObject inputs=new JSONObject(Files.readString(manifest,StandardCharsets.UTF_8));
        need(inputs.getString("schema").equals("hepta.main-vd-omitted-visible.replay-inputs.v1"),"schema");
        JSONObject codes=new JSONObject();
        Class<?>[] classes={PublicOwnGroupPhysicalFence.class,PublicOwnGroupPhysicalFence.RecentCensus.class,
                PublicOwnGroupPhysicalFence.RecentRecord.class,ProfileTaskPolicy.class,BackgroundOwnedSingleTask.class,ProfileIdentity.class};
        for(Class<?> c:classes){
            String actual=source(c);codes.put(c.getName(),actual);
            String expected=c.getName().startsWith("org.trillionnium.hepta.background.PublicOwnGroupPhysicalFence")
                    ?args[3]:args[4];
            need(actual.equals(Paths.get(expected).toAbsolutePath().normalize().toString()),"CodeSource "+c.getName());
        }
        JSONArray evidence=new JSONArray(),cases=inputs.getJSONArray("cases");
        int failures=0,originals=0,authored=0;
        for(int i=0;i<cases.length();i++){
            JSONObject spec=cases.getJSONObject(i),one=new JSONObject().put("name",spec.getString("name"))
                    .put("origin",spec.getString("origin")).put("parser",spec.getString("parser"));
            String expected=spec.getJSONObject("expected").getString(phase);
            one.put("expected",expected);int start=checks;
            try{
                Path file=fixtureRoot.resolve(spec.getString("file")).normalize();
                need(file.startsWith(fixtureRoot)&&!Files.isSymbolicLink(file),"fixture path");
                byte[] bytes=Files.readAllBytes(file);
                need(bytes.length==spec.getLong("bytes")&&sha(bytes).equals(spec.getString("sha256")),"fixture bytes changed");
                String raw=new String(bytes,StandardCharsets.UTF_8);
                need(java.util.Arrays.equals(bytes,raw.getBytes(StandardCharsets.UTF_8)),"fixture UTF8");
                PublicOwnGroupPhysicalFence.RecentCensus parsed=null;IllegalArgumentException refused=null;
                try{
                    parsed=spec.getString("parser").equals("history")
                            ?PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw)
                            :PublicOwnGroupPhysicalFence.inspectRecents(raw);
                }catch(IllegalArgumentException e){refused=e;}
                if(expected.equals("PASS")){
                    need(refused==null,"unexpected parser refusal: "+(refused==null?"":refused.getMessage()));
                    need(parsed!=null,"missing census");census(spec,raw,parsed);
                    one.put("parse_accepted",true).put("all_ids",new JSONArray(parsed.allIds)).put("raw_sha256",parsed.rawSha256);
                }else{
                    need(refused!=null,"unexpected parser acceptance");
                    need(expected.equals(refused.getMessage()),"wrong refusal: "+refused.getMessage());
                    one.put("parse_accepted",false).put("refusal",chain(refused));
                }
                one.put("passed",true);
            }catch(Throwable error){failures++;one.put("passed",false).put("error",chain(error));}
            if(spec.getString("origin").equals("original_phone_observation"))originals++;else authored++;
            one.put("checks",checks-start);evidence.put(one);
        }
        JSONObject out=new JSONObject().put("schema","hepta.main-vd-omitted-visible.replay-result.v1")
                .put("phase",phase).put("passed",failures==0).put("cases",evidence).put("case_count",cases.length())
                .put("failed_cases",failures).put("checks",checks).put("original_observation_cases",originals)
                .put("authored_mutation_cases",authored).put("code_sources",codes)
                .put("broker_instantaneous_dump_claimed",false).put("phone_operations",0)
                .put("ownership_or_absence_authorized",false).put("android_services_executed",false);
        Files.writeString(result,out.toString(2)+"\n",StandardCharsets.UTF_8);
        System.out.println(new JSONObject().put("phase",phase).put("passed",failures==0).put("cases",cases.length())
                .put("checks",checks).put("failures",failures).toString());
        if(failures!=0)System.exit(1);
    }
}
