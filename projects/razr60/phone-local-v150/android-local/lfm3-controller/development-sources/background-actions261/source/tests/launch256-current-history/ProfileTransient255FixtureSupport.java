package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;
/** HOST ONLY: exact saved raw carriers; synthetic Binder, DM, target and clock. */
public final class ProfileTransient255FixtureSupport {
    static final List<Object> results=new ArrayList<Object>();static int checks;
    static final ProfileInstallation TARGET=new ExplicitProfileTarget(new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED),1010383,
            "com.motorola.cn.calculator","com.motorola.cn.calculator/com.motorola.cn.calculator.Calculator",601500,
            Collections.singletonMap("base","82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8"),
            Collections.singleton("c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c"));
    static String repeat(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    interface Work{void run()throws Exception;}
    static void check(boolean v,String s){checks++;if(!v)throw new AssertionError(s);}
    static void test(String name,Work w){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);
        try{w.run();r.put("passed",true);}catch(Throwable e){r.put("passed",false);r.put("exception",e.getClass().getName());r.put("code",safe(e.getMessage()));}
        results.add(r);}
    static String safe(String v){return v!=null&&v.matches("[A-Z0-9_]{1,160}")?v:"NON_CODE_REDACTED";}
    static void reject(String expected,Work w)throws Exception{
        try{w.run();throw new AssertionError("EXPECTED_REFUSAL");}
        catch(IllegalArgumentException e){check(expected==null||expected.equals(e.getMessage()),"WRONG_REFUSAL_CODE");}
    }
    static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static int num(Object o,String name)throws Exception{return (Integer)field(o,name);}
    static int activityCount(Map<?,?> tasks,int id)throws Exception{
        Object row=tasks.get(id);int n=((List<?>)field(row,"directActivities")).size();
        for(Object f:(List<?>)field(row,"fragments"))n+=((List<?>)field(f,"observed")).size();
        for(Object child:(List<?>)field(row,"children"))n+=activityCount(tasks,(Integer)child);return n;
    }
    static final class Sample {
        final String recent,activities,wm,windows;
        final PublicOwnGroupPhysicalFence.RecentCensus census;
        final Map<Integer,ProfileTaskFragments.EmptyTask> candidates;
        final List<PublicRetiredForeignObservation.TaskRow> rows;
        final long[] now={1002};final JSONObject data;
        Sample(Path dir,String phase)throws Exception{
            this(read(dir.resolve(phase+"-recents.txt")),read(dir.resolve(phase+"-activities.txt")),
                    read(dir.resolve(phase+"-windows.txt")),read(dir.resolve(phase+"-window-details.txt")));
        }
        Sample(String recent,String activities,String wm,String windows)throws Exception{
            this.recent=recent;this.activities=activities;this.wm=wm;this.windows=windows;
            census=ProfileTaskFragments.resolveCurrent(PublicOwnGroupPhysicalFence.inspectHistoryCandidates(recent),activities,TARGET,1000,2500,()->1001);
            Map<Integer,ProfileTaskFragments.EmptyTask> all=ProfileTaskFragments.emptyFragmentTasks(ProfileTaskFragments.parse(activities),activities);
            candidates=new LinkedHashMap<Integer,ProfileTaskFragments.EmptyTask>();
            for(ProfileTaskFragments.EmptyTask t:all.values())if(t.user==10&&t.uid!=TARGET.fullUid&&!t.packageName.equals(TARGET.packageName)
                    &&!t.packageName.equals(PublicRetiredForeignObservation.OWNER))candidates.put(t.id,t);
            rows=syntheticRows();data=data(census);
        }
        List<PublicRetiredForeignObservation.TaskRow> syntheticRows()throws Exception{
            // All actual root/task IDs, but missing Binder metadata is synthetic.
            Map<?,?> tasks=(Map<?,?>)field(ProfileTaskFragments.parseComplete(activities),"tasks");
            List<PublicRetiredForeignObservation.TaskRow> out=new ArrayList<PublicRetiredForeignObservation.TaskRow>();
            for(Object t:tasks.values())if(num(t,"parent")==-1){
                int id=num(t,"id"),display=num(t,"display"),user=num(t,"user");
                ProfileTaskFragments.EmptyTask e=candidates.get(id);
                if(e!=null){
                    PublicOwnGroupPhysicalFence.RecentRecord r=census.records.get(id);
                    String comp=r==null?e.packageName+"/SyntheticHiddenRoot":r.base;
                    out.add(new PublicRetiredForeignObservation.TaskRow(id,display,user,0,false,null,null,
                            new int[]{id},new int[]{user},new String[]{comp},new int[][]{{0,0,1080,2400}},
                            e.uid,-1,false,false,false,false,comp,null,comp,0,true,new Object()));
                }else{
                    List<Integer> descendants=new ArrayList<Integer>();
                    for(Object c:tasks.values())if(num(c,"parent")==id)descendants.add(num(c,"id"));
                    if(descendants.isEmpty())descendants.add(id);
                    int[] ids=new int[descendants.size()],users=new int[ids.length];String[] names=new String[ids.length];int[][] bounds=new int[ids.length][];
                    for(int k=0;k<ids.length;k++){
                        ids[k]=descendants.get(k);Object c=tasks.get(ids[k]);users[k]=num(c,"user");
                        PublicOwnGroupPhysicalFence.RecentRecord r=census.records.get(ids[k]);
                        names[k]=r==null?"synthetic.fixture/Root":r.base;bounds[k]=new int[]{0,0,1080,2400};
                    }
                    PublicOwnGroupPhysicalFence.RecentRecord r=census.records.get(id);int uid=r==null?1000:r.uid;
                    int count=activityCount(tasks,id);boolean visible=((String)field(t,"header")).contains(" visible=true ");
                    out.add(new PublicRetiredForeignObservation.TaskRow(id,display,user,count,visible,count==0?null:names[0],count==0?null:names[0],ids,users,names,bounds,
                            uid,-1,true,true,false,false,names[0],null,names[0],0,true,new Object()));
                }
            }
            return out;
        }
        JSONObject data(PublicOwnGroupPhysicalFence.RecentCensus source)throws Exception{
            Set<Integer> absent=PublicRetiredForeignObservation.candidateDisplays(source,TARGET,10481);
            JSONArray ids=new JSONArray(),infos=new JSONArray(),lookups=new JSONArray();
            Set<Integer> present=new LinkedHashSet<Integer>(Arrays.asList(0,1));
            for(PublicRetiredForeignObservation.TaskRow row:rows)if(!absent.contains(row.root.display))present.add(row.root.display);
            for(int id:present){
                ids.put(id);infos.put(new JSONObject().put("display_id",id).put("name","SYNTHETIC_DM_"+id).put("unique_id","synthetic:"+id)
                        .put("type",id<=1?1:5).put("state",2).put("flags",0).put("owner_uid",id<=1?1000:0).put("owner_package",JSONObject.NULL));
            }
            for(int id:absent)lookups.put(new JSONObject().put("display_id",id).put("returned_null",true));
            JSONObject dm=new JSONObject().put("source","IDisplayManager.getDisplayIds(true)").put("include_disabled",true).put("ids",ids).put("infos",infos).put("candidate_lookups",lookups);
            return new JSONObject().put("target_sha256",TARGET.sha256).put("recents_sha256",source.rawSha256)
                    .put("original_activities_sha256",ProfileIdentity.sha(activities)).put("owner_uid",10481)
                    .put("started_elapsed_ms",1000).put("finished_elapsed_ms",1001).put("deadline_elapsed_ms",2500)
                    .put("display_before",dm).put("display_after",new JSONObject(dm.toString()))
                    .put("tasks_before",PublicRetiredForeignObservation.rowData(rows)).put("tasks_after",PublicRetiredForeignObservation.rowData(rows))
                    .put("candidate_token_equal",new JSONArray(candidates.keySet())).put("recents_before",recent).put("recents_after",recent)
                    .put("activities",activities).put("window_displays",wm).put("window_details",windows);
        }
        PublicRetiredForeignObservation.Read live(JSONObject d)throws Exception{
            return PublicRetiredForeignObservation.live(TARGET,census,d,rows,rows,PublicOwnGroupPhysicalFence::inspectHistoryCandidates,()->now[0]);
        }
        PublicProfileRecentHistory.Snapshot snapshot()throws Exception{
            return PublicProfileRecentHistory.currentPhysicalAbsence(recent,activities,TARGET,1000,2500,()->now[0],
                    (source,target,started,deadline,clock,parser)->PublicRetiredForeignObservation.live(target,source,data(source),rows,rows,parser,clock));
        }
    }
}
