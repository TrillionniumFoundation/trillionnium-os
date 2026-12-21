package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Retained noninteractive foreign objects remain in every original census.
 * No foreign token is exposed to input or removal. A recorded read cannot
 * construct the short-lived in-process Snapshot scope. */
final class PublicRetiredForeignObservation {
    static final String OWNER="org.trillionnium.hepta.local";
    static final String SCHEMA="hepta.public-retained-foreign-observation.v1";
    private static final Set<Integer> NONE=Collections.emptySet();
    private PublicRetiredForeignObservation(){}
    static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
    static String canonical(Object value)throws Exception{return PublicProfileAbsenceRecovery.canonical(value);}
    static int integer(JSONObject value,String key)throws Exception{
        long n=number(value,key);need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"RETIRED_INTEGER");return (int)n;
    }
    static long number(JSONObject value,String key)throws Exception{
        Object n=value.get(key);need(n instanceof Integer||n instanceof Long,"RETIRED_NUMBER");return ((Number)n).longValue();
    }
    static boolean bool(JSONObject value,String key)throws Exception{
        Object item=value.get(key);need(item instanceof Boolean,"RETIRED_BOOLEAN");return (Boolean)item;
    }
    static String nullable(JSONObject value,String key)throws Exception{
        Object item=value.get(key);need(item==JSONObject.NULL||item instanceof String,"RETIRED_STRING");return item==JSONObject.NULL?null:(String)item;
    }
    static void clock(long began,long deadline,long now){
        need(began>=0&&began<=Long.MAX_VALUE-1500&&now>=began&&now-began<1500&&now<deadline,"RETIRED_ORIGINAL_READ_DEADLINE");
    }
    static void clock(long began,long deadline,long now,ProfileInstallation target,ProfileTaskPolicy.MonitorRead.Scope monitorScope){
        if(monitorScope==null)clock(began,deadline,now);
        else monitorScope.requireInterval(target,began,deadline,now);
    }
    interface Parser {PublicOwnGroupPhysicalFence.RecentCensus parse(String raw)throws Exception;}
    /** Source bytes from this still-open dormant read only. This carries no
     * new clock or authority, and is unavailable to recorded evidence. */
    interface CurrentParser extends Parser {
        String originalRecents(PublicOwnGroupPhysicalFence.RecentCensus original)throws Exception;
    }
    interface Source {Read read(PublicOwnGroupPhysicalFence.RecentCensus original,ProfileInstallation target,
            long started,long deadline,LongSupplier clock,Parser parser)throws Exception;}
    /** Complete parallel arrays retain the real self-child. */
    static final class TaskRow {
        final ProfileTaskPolicy.Root root;final int uid,parent,cookies;
        final boolean running,isVisible,focused,visibleRequested,tokenPresent;
        final String real,orig,intent;final int[] childIds,childUsers;
        final String[] childNames;final int[][] childBounds;private final Object liveToken;
        TaskRow(int id,int display,int user,int activities,boolean visible,String base,String top,
                int[] ids,int[] users,String[] names,int[][] bounds,int uid,int parent,boolean running,
                boolean isVisible,boolean focused,boolean visibleRequested,String real,String orig,String intent,
                int cookies,boolean tokenPresent,Object liveToken)throws Exception{
            root=new ProfileTaskPolicy.Root(id,display,user,activities,visible,base,top,ids,users,names,bounds);
            need(uid>=0&&parent>=-1&&cookies>=0&&cookies<=2048,"RETIRED_BINDER_FIELDS");
            this.uid=uid;this.parent=parent;this.running=running;this.isVisible=isVisible;this.focused=focused;
            this.visibleRequested=visibleRequested;this.real=real;this.orig=orig;this.intent=intent;
            this.cookies=cookies;this.tokenPresent=tokenPresent;this.liveToken=liveToken;
            childIds=ids.clone();childUsers=users.clone();childNames=names.clone();childBounds=new int[bounds.length][];
            for(int i=0;i<bounds.length;i++)childBounds[i]=bounds[i].clone();
        }
        JSONObject data()throws Exception{
            JSONArray bounds=new JSONArray();for(int[] b:childBounds)bounds.put(new JSONArray(b));
            return new JSONObject().put("task_id",root.id).put("display_id",root.display).put("user_id",root.user)
                    .put("num_activities",root.activities).put("visible",root.visible)
                    .put("base",root.base==null?JSONObject.NULL:root.base).put("top",root.top==null?JSONObject.NULL:root.top)
                    .put("child_ids",new JSONArray(childIds)).put("child_users",new JSONArray(childUsers))
                    .put("child_names",new JSONArray(childNames)).put("child_bounds",bounds)
                    .put("effective_uid",uid).put("parent_task_id",parent).put("is_running",running)
                    .put("is_visible",isVisible).put("is_focused",focused).put("is_visible_requested",visibleRequested)
                    .put("real",real==null?JSONObject.NULL:real).put("orig",orig==null?JSONObject.NULL:orig)
                    .put("intent",intent==null?JSONObject.NULL:intent).put("launch_cookie_count",cookies).put("token_present",tokenPresent);
        }
        static TaskRow recorded(JSONObject v)throws Exception{
            JSONArray ids=v.getJSONArray("child_ids"),users=v.getJSONArray("child_users"),names=v.getJSONArray("child_names"),bounds=v.getJSONArray("child_bounds");
            need(ids.length()<=ProfileTaskPolicy.MAX_LEAVES&&ids.length()==users.length()&&ids.length()==names.length()&&ids.length()==bounds.length(),"RETIRED_CHILD_ARRAYS");
            int[] ii=new int[ids.length()],uu=new int[ids.length()];String[] nn=new String[ids.length()];int[][] bb=new int[ids.length()][];
            for(int i=0;i<ii.length;i++){
                ii[i]=arrayInteger(ids,i);uu[i]=arrayInteger(users,i);Object name=names.get(i);need(name instanceof String,"RETIRED_CHILD_NAME");nn[i]=(String)name;
                JSONArray b=bounds.getJSONArray(i);need(b.length()==4,"RETIRED_CHILD_BOUNDS");bb[i]=new int[4];for(int k=0;k<4;k++)bb[i][k]=arrayInteger(b,k);
            }
            TaskRow out=new TaskRow(integer(v,"task_id"),integer(v,"display_id"),integer(v,"user_id"),integer(v,"num_activities"),bool(v,"visible"),
                    nullable(v,"base"),nullable(v,"top"),ii,uu,nn,bb,integer(v,"effective_uid"),integer(v,"parent_task_id"),
                    bool(v,"is_running"),bool(v,"is_visible"),bool(v,"is_focused"),bool(v,"is_visible_requested"),nullable(v,"real"),nullable(v,"orig"),
                    nullable(v,"intent"),integer(v,"launch_cookie_count"),bool(v,"token_present"),null);
            need(canonical(v).equals(canonical(out.data())),"RETIRED_BINDER_RECORDED_FIELDS");return out;
        }
        boolean sameLiveToken(TaskRow other){return liveToken!=null&&other!=null&&other.liveToken!=null&&Objects.equals(liveToken,other.liveToken);}
        void outside(BackgroundOwnedSingleTask.Task owned){if(owned!=null)need(root.id!=owned.id&&!Objects.equals(liveToken,owned.token),"RETIRED_OWNED_TOKEN_OR_ID");}
        void join(ProfileTaskFragments.EmptyTask task,int ownerUid,ProfileInstallation target)throws Exception{
            need(task!=null&&root.id==task.id&&root.display==task.display&&root.user==task.user&&uid==task.uid
                    &&root.user==target.profile.userId&&root.display>1&&uid/100000==root.user
                    &&root.activities==0&&!root.visible&&!running&&!isVisible&&!focused&&!visibleRequested
                    &&parent==-1&&root.base==null&&root.top==null&&orig==null&&tokenPresent&&cookies==0,"RETIRED_BINDER_EMPTY_ROOT_JOIN");
            need(real!=null&&intent!=null&&component(real).equals(component(intent))&&pkg(real).equals(task.packageName)
                    &&childIds.length==1&&childIds[0]==root.id&&childUsers[0]==root.user&&component(childNames[0]).equals(component(real)),"RETIRED_BINDER_SELF_CHILD_JOIN");
            need(uid!=target.fullUid&&uid!=ownerUid&&!task.packageName.equals(target.packageName)&&!task.packageName.equals(OWNER)
                    &&!hint(task.rawBlock,target.packageName)&&!hint(task.rawBlock,OWNER),"RETIRED_TARGET_OR_OWNER_COLLISION");
        }
    }
    static int arrayInteger(JSONArray a,int at)throws Exception{
        Object v=a.get(at);need(v instanceof Integer||v instanceof Long,"RETIRED_ARRAY_INTEGER");long n=((Number)v).longValue();
        need(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"RETIRED_ARRAY_INTEGER");return (int)n;
    }
    static String component(String value){
        need(value!=null&&value.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+"),"RETIRED_COMPONENT");
        String[] p=value.split("/",2);return p[0]+"/"+(p[1].startsWith(".")?p[0]+p[1]:p[1]);
    }
    static String pkg(String value){return component(value).split("/",2)[0];}
    private static boolean hint(String raw,String pkg){return Pattern.compile("(?<![A-Za-z0-9_.$])"+Pattern.quote(pkg)+"(?=$|[^A-Za-z0-9_.$])").matcher(raw).find();}
    private static boolean uidHint(String raw,int uid){
        String shortUid="u"+(uid/100000)+"a"+(uid%100000-10000);
        return Pattern.compile("(?<![A-Za-z0-9_])(?:"+uid+"|"+Pattern.quote(shortUid)+")(?=$|[^A-Za-z0-9_])").matcher(raw).find();
    }
    static Map<Integer,TaskRow> rows(List<TaskRow> source)throws Exception{
        need(source!=null&&!source.isEmpty()&&source.size()<=ProfileTaskPolicy.MAX_ROOTS,"RETIRED_BINDER_COMPLETE_ROOTS");
        List<ProfileTaskPolicy.Root> original=new ArrayList<ProfileTaskPolicy.Root>();Map<Integer,TaskRow> rows=new LinkedHashMap<Integer,TaskRow>();
        for(TaskRow row:source){need(row!=null&&rows.put(row.root.id,row)==null,"RETIRED_BINDER_DUPLICATE_ROOT");original.add(row.root);}
        new ProfileTaskPolicy.Snapshot(original);return Collections.unmodifiableMap(rows);
    }
    static List<TaskRow> recordedRows(JSONArray values)throws Exception{
        need(values.length()>0&&values.length()<=ProfileTaskPolicy.MAX_ROOTS,"RETIRED_BINDER_COMPLETE_ROOTS");
        List<TaskRow> out=new ArrayList<TaskRow>();for(int i=0;i<values.length();i++)out.add(TaskRow.recorded(values.getJSONObject(i)));rows(out);return out;
    }
    static JSONArray rowData(List<TaskRow> rows)throws Exception{JSONArray out=new JSONArray();for(TaskRow row:rows)out.put(row.data());return out;}
    static boolean possible(ProfileTaskPolicy.Snapshot live,ProfileInstallation target){
        for(ProfileTaskPolicy.Root row:live.roots)if(row.user==target.profile.userId&&row.display>1&&row.activities==0&&!row.visible&&row.base==null&&row.top==null)return true;
        return false;
    }
    static boolean required(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target){
        if(census.fragmentRead==null)return false;
        if(census.requiresRetiredRead())return true;
        for(ProfileTaskFragments.EmptyTask task:ProfileTaskFragments.emptyFragmentTasks(ProfileTaskFragments.parse(census.fragmentRead.raw),census.fragmentRead.raw).values())
            if(task.user==target.profile.userId&&task.uid!=target.fullUid&&!task.packageName.equals(target.packageName)&&!task.packageName.equals(OWNER))return true;
        return !DetachedForeignHiddenRead.candidates(census,census.fragmentRead.raw,target,-1).isEmpty();
    }
    private static Map<Integer,ProfileTaskFragments.EmptyTask> candidates(String raw,ProfileInstallation target){
        return candidates(raw,target,false);
    }
    private static Map<Integer,ProfileTaskFragments.EmptyTask> candidates(String raw,ProfileInstallation target,boolean allowEmpty){
        Map<Integer,ProfileTaskFragments.EmptyTask> out=new LinkedHashMap<Integer,ProfileTaskFragments.EmptyTask>();
        for(ProfileTaskFragments.EmptyTask task:ProfileTaskFragments.emptyFragmentTasks(ProfileTaskFragments.parse(raw),raw).values())
            if(task.user==target.profile.userId&&task.uid!=target.fullUid&&!task.packageName.equals(target.packageName)&&!task.packageName.equals(OWNER))out.put(task.id,task);
        need(!out.isEmpty()||allowEmpty,"RETIRED_NO_COMPLETE_CANDIDATES");return out;
    }
    static Map<Integer,List<String>> headers(Map<Integer,ProfileTaskFragments.EmptyTask> tasks,boolean fragments){
        Map<Integer,List<String>> out=new LinkedHashMap<Integer,List<String>>();
        for(ProfileTaskFragments.EmptyTask t:tasks.values()){
            List<String> values=out.get(t.display);if(values==null){values=new ArrayList<String>();out.put(t.display,values);}
            if(fragments)values.addAll(t.fragmentHeaders);else values.add(t.header.trim());
        }
        return out;
    }
    static Set<Integer> candidateDisplays(String activities,ProfileInstallation target){
        Set<Integer> out=new LinkedHashSet<Integer>();for(ProfileTaskFragments.EmptyTask row:candidates(activities,target).values())out.add(row.display);return out;
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> detachedCandidates(
            PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target,int ownerUid){
        Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())if(row.retiredDetachedCandidate){
            need(row.user==target.profile.userId&&row.uid!=target.fullUid&&row.uid!=ownerUid&&row.display>1
                    &&row.task==row.root&&!pkg(row.base).equals(target.packageName)&&!pkg(row.base).equals(OWNER)
                    &&!hint(row.rawBody,target.packageName)&&!hint(row.rawBody,OWNER)
                    &&!uidHint(row.rawBody,target.fullUid)&&!uidHint(row.rawBody,ownerUid),"RETIRED_DETACHED_TARGET_OR_OWNER_COLLISION");
            out.put(row.task,row);
        }
        return Collections.unmodifiableMap(out);
    }
    static Set<Integer> candidateDisplays(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target,int ownerUid){
        Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> detached=detachedCandidates(census,target,ownerUid);
        Map<Integer,DetachedForeignHiddenRead.Label> hidden=DetachedForeignHiddenRead.candidates(census,census.fragmentRead.raw,target,ownerUid);
        Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> homes=homeCandidates(census,target,ownerUid);
        Set<Integer> out=new LinkedHashSet<Integer>();
        for(ProfileTaskFragments.EmptyTask row:candidates(census.fragmentRead.raw,target,!detached.isEmpty()||!hidden.isEmpty()||!homes.isEmpty()).values())out.add(row.display);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:detached.values())out.add(row.display);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:homes.values())out.add(row.display);
        return out;
    }
    private static void noDetachedBinder(Map<Integer,TaskRow> rows,PublicOwnGroupPhysicalFence.RecentRecord candidate){
        for(TaskRow row:rows.values()){
            need(row.root.id!=candidate.task&&row.parent!=candidate.task,"RETIRED_DETACHED_BINDER_ATTACHED");
            for(int child:row.childIds)need(child!=candidate.task,"RETIRED_DETACHED_BINDER_ATTACHED");
        }
    }
    static void displays(JSONObject value,Set<Integer> absent)throws Exception{
        need(value.length()==5&&"IDisplayManager.getDisplayIds(true)".equals(value.getString("source"))&&bool(value,"include_disabled"),"RETIRED_DM_SOURCE");
        JSONArray ids=value.getJSONArray("ids"),infos=value.getJSONArray("infos"),lookups=value.getJSONArray("candidate_lookups");
        need(ids.length()>=2&&ids.length()<=256&&infos.length()==ids.length()&&lookups.length()==absent.size(),"RETIRED_DM_COMPLETE_TABLE");
        Set<Integer> all=new LinkedHashSet<Integer>();
        for(int i=0;i<ids.length();i++){
            int id=arrayInteger(ids,i);JSONObject info=infos.getJSONObject(i);
            need(info.length()==8&&id>=0&&all.add(id)&&integer(info,"display_id")==id&&!absent.contains(id),"RETIRED_DM_CANDIDATE_PRESENT");
            need(info.getString("name").length()>0&&info.getString("unique_id").length()>0
                    &&integer(info,"type")>0&&integer(info,"state")>=0,"RETIRED_DM_DISPLAY_INFO");
            integer(info,"flags");integer(info,"owner_uid");nullable(info,"owner_package");
        }
        need(all.contains(0)&&all.contains(1),"RETIRED_DM_PHYSICAL_MISSING");Set<Integer> seen=new LinkedHashSet<Integer>();
        for(int i=0;i<lookups.length();i++){
            JSONObject row=lookups.getJSONObject(i);int id=integer(row,"display_id");
            need(seen.add(id)&&absent.contains(id)&&bool(row,"returned_null")&&row.length()==2,"RETIRED_DM_LOOKUP_NOT_ABSENT");
        }
        need(seen.equals(absent),"RETIRED_DM_LOOKUP_INCOMPLETE");
    }
    private static String stable(String raw){return raw.replaceAll("(?m)^(    lastActiveTime=[0-9]+) \\(inactive for [0-9]+s\\)$","$1 (inactive for <observed>s)");}
    private static void recent(PublicOwnGroupPhysicalFence.RecentCensus c,ProfileTaskFragments.EmptyTask task,TaskRow binder)throws Exception{
        PublicOwnGroupPhysicalFence.RecentRecord row=c.records.get(task.id);String hidden=c.hiddenLabels.get(task.id);
        need(row!=null||hidden!=null,"RETIRED_RECENT_MEMBERSHIP_MISSING");String label=row==null?hidden:row.label;
        Matcher m=Pattern.compile("^Task\\{([0-9a-f]+) #([0-9]+) type=standard A=([0-9]+):([A-Za-z0-9_.$]+)\\}$").matcher(label);
        need(m.matches()&&m.group(1).equals(task.token)&&Integer.parseInt(m.group(2))==task.id
                &&Integer.parseInt(m.group(3))==task.uid&&m.group(4).equals(task.packageName),"RETIRED_RECENT_LABEL_JOIN");
        need(hidden==null||hidden.equals(label),"RETIRED_HIDDEN_LABEL_CHANGED");
        if(row!=null)need(row.user==task.user&&row.uid==task.uid&&row.root==task.id&&row.display==task.display
                &&row.token.equals(task.token)&&row.affinity.equals(task.affinity)
                &&component(row.base).equals(component(binder.real))&&component(row.activity).equals(component(binder.real))
                &&row.fragmentProof!=null&&row.fragmentProof.activities(row).isEmpty(),"RETIRED_FULL_RECENT_JOIN");
    }
    private static void sameRecents(PublicOwnGroupPhysicalFence.RecentCensus first,PublicOwnGroupPhysicalFence.RecentCensus last,ProfileInstallation target){
        first.requirePhysicalIdentities(last,NONE,target);
        need(first.protectedRuntimeHistoryExcept(first.unrelatedPhysicalIds(NONE,target))
                .equals(last.protectedRuntimeHistoryExcept(last.unrelatedPhysicalIds(NONE,target))),"RETIRED_PROTECTED_RECENT_CHANGED");
    }
    private static ProfileTaskPolicy.Snapshot snapshot(Map<Integer,TaskRow> rows)throws Exception{
        List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();for(TaskRow row:rows.values())roots.add(row.root);
        return new ProfileTaskPolicy.Snapshot(roots);
    }
    private static void physicalWindows(PublicRetiredForeignWindows.Observation windows,String activities,
            Map<Integer,TaskRow> before,Map<Integer,TaskRow> after,PublicOwnGroupPhysicalFence.RecentCensus cb,
            PublicOwnGroupPhysicalFence.RecentCensus ca,ProfileInstallation target)throws Exception{
        JSONObject evidence=new JSONObject(windows.evidence());JSONArray observed=evidence.getJSONArray("same_foreign_app_other_physical_task_windows");
        need(bool(evidence,"other_physical_task_identity_requires_caller_census_join")== (observed.length()>0),"RETIRED_PHYSICAL_WINDOW_JOIN_CONTRACT");
        if(observed.length()==0)return;
        ProfileTaskPolicy.Snapshot sb=snapshot(before),sa=snapshot(after);
        ProfileTargetForeground.Scope pb=ProfileTargetForeground.scope(sb,target,cb),pa=ProfileTargetForeground.scope(sa,target,ca);
        ProfileTaskFragments.Census atm=ProfileTaskFragments.parse(activities);
        for(int i=0;i<observed.length();i++){
            JSONObject w=observed.getJSONObject(i);int id=integer(w,"task_id"),display=integer(w,"display_id"),user=integer(w,"user_id"),uid=integer(w,"owner_uid");
            String name=w.getString("package");PublicOwnGroupPhysicalFence.RecentRecord b=cb.records.get(id),a=ca.records.get(id);
            need(b!=null&&a!=null&&pb.exempts(target,id)&&pa.exempts(target,id)&&(display==0||display==1)
                    &&b.user==user&&a.user==user&&b.uid==uid&&a.uid==uid&&b.display==display&&a.display==display
                    &&b.root==a.root&&b.token.equals(a.token)&&pkg(b.base).equals(name)&&pkg(a.base).equals(name),"RETIRED_PHYSICAL_WINDOW_RECENT_JOIN");
            ProfileTaskPolicy.Leaf bl=sb.leaves.get(id),al=sa.leaves.get(id);
            need(bl!=null&&al!=null&&bl.parent==b.root&&al.parent==a.root&&bl.display==display&&al.display==display
                    &&bl.user==user&&al.user==user,"RETIRED_PHYSICAL_WINDOW_BINDER_JOIN");
            TaskRow br=before.get(b.root),ar=after.get(a.root);
            need(br!=null&&ar!=null&&(br.root.id!=id||br.uid==uid)&&(ar.root.id!=id||ar.uid==uid),"RETIRED_PHYSICAL_WINDOW_BINDER_UID");
            ProfileTaskFragments.requirePhysicalTaskIdentity(atm,b);ProfileTaskFragments.requirePhysicalTaskIdentity(atm,a);
        }
    }
    private static String fingerprint(PublicOwnGroupPhysicalFence.RecentRecord row){
        return row.identity+"|"+ProfileIdentity.sha(stable(row.rawBody));
    }
    /** Complete ATM/WM carriers have already passed their strict structural
     * parsers. An additional conservative whole-ID/token veto rejects any
     * ambiguous reference, never drops a row. Other Launcher UID windows stay. */
    private static void noHomeReference(String raw,PublicOwnGroupPhysicalFence.RecentRecord home,String code){
        need(raw!=null&&!Pattern.compile("(?<![0-9])"+home.task+"(?![0-9])").matcher(raw).find()
                &&!Pattern.compile("(?<![0-9a-f])"+Pattern.quote(home.token)+"(?![0-9a-f])").matcher(raw).find(),code);
    }
    private static void noHomeBinder(Map<Integer,TaskRow> rows,PublicOwnGroupPhysicalFence.RecentRecord home){
        for(TaskRow row:rows.values()){
            need(row.root.id!=home.task&&row.parent!=home.task,"RETIRED_HOME_BINDER_ATTACHED");
            for(int child:row.childIds)need(child!=home.task,"RETIRED_HOME_BINDER_ATTACHED");
        }
    }
    private static void homeIdentity(PublicOwnGroupPhysicalFence.RecentRecord home,ProfileInstallation target,int ownerUid){
        need(home!=null&&home.retiredHomeCandidate&&home.user==0&&home.root==home.task&&home.display>1
                &&home.uid!=target.fullUid&&home.uid!=ownerUid&&!pkg(home.base).equals(target.packageName)&&!pkg(home.base).equals(OWNER)
                &&!hint(home.rawBody,target.packageName)&&!hint(home.rawBody,OWNER)
                &&!uidHint(home.rawBody,target.fullUid)&&!uidHint(home.rawBody,ownerUid),"RETIRED_HOME_TARGET_OR_OWNER_COLLISION");
    }
    private static Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> homeCandidates(
            PublicOwnGroupPhysicalFence.RecentCensus census,ProfileInstallation target,int ownerUid){
        Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> out=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
        for(PublicOwnGroupPhysicalFence.RecentRecord home:census.records.values())if(home.retiredHomeCandidate){
            homeIdentity(home,target,ownerUid);out.put(home.task,home);
        }
        return Collections.unmodifiableMap(out);
    }
    static final class Read {
        final ProfileInstallation target;final int ownerUid;final long started,finished,deadline;
        final String recentsSha256,identity;
        private final Map<Integer,ProfileTaskFragments.EmptyTask> tasks;
        private final Map<Integer,TaskRow> binder;
        private final Map<Integer,String> fullRows,hiddenRows,secondaryHomes;
        private final Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> homeRecords,detachedRecords;
        private final Map<Integer,String> detachedRows;
        private final Map<Integer,DetachedForeignHiddenRead.Label> unlocatedHidden;
        private final String encoded,rawData;
        private final Thread thread;private final LongSupplier clock;
        private final ProfileTaskPolicy.MonitorRead.Scope monitorScope;
        private Read(ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus original,JSONObject data,
                String encoded,List<TaskRow> before,List<TaskRow> after,Parser parser,LongSupplier clock)throws Exception{
            this(target,original,data,encoded,before,after,parser,clock,null);
        }
        private Read(ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus original,JSONObject data,
                String encoded,List<TaskRow> before,List<TaskRow> after,Parser parser,LongSupplier clock,
                ProfileTaskPolicy.MonitorRead.Scope monitorScope)throws Exception{
            this.monitorScope=monitorScope;
            need(monitorScope==null||clock!=null&&encoded==null,"PROFILE_MONITOR_NO_RECORDED_SCOPE");
            need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0&&original.fragmentRead!=null,"RETIRED_TARGET_CONTEXT");
            need(data.length()==17&&canonical(data.getJSONArray("tasks_before")).equals(canonical(rowData(before)))
                    &&canonical(data.getJSONArray("tasks_after")).equals(canonical(rowData(after))),"RETIRED_CAPTURED_DATA_BINDING");
            this.target=target;recentsSha256=original.rawSha256;this.clock=clock;thread=clock==null?null:Thread.currentThread();
            ownerUid=integer(data,"owner_uid");need(ownerUid>=10000&&ownerUid<90000,"RETIRED_OWNER_UID");
            if(monitorScope!=null)monitorScope.requireOwner(target,ownerUid);
            started=number(data,"started_elapsed_ms");finished=number(data,"finished_elapsed_ms");deadline=number(data,"deadline_elapsed_ms");clock(started,deadline,finished,target,monitorScope);
            need(target.sha256.equals(data.getString("target_sha256"))&&original.rawSha256.equals(data.getString("recents_sha256"))
                    &&ProfileIdentity.sha(original.fragmentRead.raw).equals(data.getString("original_activities_sha256")),"RETIRED_SOURCE_BINDING");
            String activities=data.getString("activities"),rb=data.getString("recents_before"),ra=data.getString("recents_after");
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> detached=detachedCandidates(original,target,ownerUid);
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> homesToRead=homeCandidates(original,target,ownerUid);
            unlocatedHidden=DetachedForeignHiddenRead.candidates(original,original.fragmentRead.raw,target,ownerUid);
            Map<Integer,ProfileTaskFragments.EmptyTask> old=candidates(original.fragmentRead.raw,target,!detached.isEmpty()||!unlocatedHidden.isEmpty()||!homesToRead.isEmpty()),
                    current=candidates(activities,target,!detached.isEmpty()||!unlocatedHidden.isEmpty()||!homesToRead.isEmpty());
            need(old.keySet().equals(current.keySet()),"RETIRED_ACTIVITY_MEMBERSHIP_CHANGED");
            for(int id:old.keySet())need(old.get(id).identity().equals(current.get(id).identity()),"RETIRED_ACTIVITY_IDENTITY_CHANGED");
            tasks=Collections.unmodifiableMap(current);Map<Integer,TaskRow> b=rows(before),a=rows(after);binder=b;
            PublicOwnGroupPhysicalFence.RecentCensus cb=ProfileTaskFragments.resolve(parser.parse(rb),activities),ca=ProfileTaskFragments.resolve(parser.parse(ra),activities);
            sameRecents(original,cb,target);sameRecents(cb,ca,target);
            DetachedForeignHiddenRead.same(unlocatedHidden,DetachedForeignHiddenRead.candidates(cb,activities,target,ownerUid));
            DetachedForeignHiddenRead.same(unlocatedHidden,DetachedForeignHiddenRead.candidates(ca,activities,target,ownerUid));
            DetachedForeignHiddenRead.activities(unlocatedHidden,original.fragmentRead.raw);
            DetachedForeignHiddenRead.activities(unlocatedHidden,activities);
            DetachedForeignHiddenRead.binder(unlocatedHidden,b);DetachedForeignHiddenRead.binder(unlocatedHidden,a);
            Set<Integer> displays=new LinkedHashSet<Integer>();Map<Integer,String> full=new LinkedHashMap<Integer,String>(),hidden=new LinkedHashMap<Integer,String>();
            JSONArray equal=data.getJSONArray("candidate_token_equal");Set<Integer> equalIds=new LinkedHashSet<Integer>();
            for(int i=0;i<equal.length();i++)need(equalIds.add(arrayInteger(equal,i)),"RETIRED_DUPLICATE_TOKEN_JOIN");
            need(equalIds.equals(tasks.keySet()),"RETIRED_TOKEN_BRACKET_INCOMPLETE");
            for(ProfileTaskFragments.EmptyTask task:tasks.values()){
                TaskRow first=b.get(task.id),last=a.get(task.id);need(first!=null&&last!=null,"RETIRED_BINDER_ROOT_MISSING");
                first.join(task,ownerUid,target);last.join(task,ownerUid,target);
                need(canonical(first.data()).equals(canonical(last.data())),"RETIRED_BINDER_IDENTITY_CHANGED");
                if(clock!=null)need(first.sameLiveToken(last),"RETIRED_LIVE_BINDER_TOKEN_CHANGED");
                displays.add(task.display);recent(original,task,first);recent(cb,task,first);recent(ca,task,last);
                PublicOwnGroupPhysicalFence.RecentRecord row=original.records.get(task.id);
                if(row!=null){
                    need(!hint(row.rawBody,target.packageName)&&!hint(row.rawBody,OWNER)&&!uidHint(row.rawBody,target.fullUid)&&!uidHint(row.rawBody,ownerUid),
                            "RETIRED_RECENT_TARGET_OR_OWNER_HINT");
                    need(stable(row.rawBody).equals(stable(cb.records.get(task.id).rawBody))&&stable(row.rawBody).equals(stable(ca.records.get(task.id).rawBody)),"RETIRED_RECENT_BODY_CHANGED");
                    full.put(task.id,row.identity+"|"+ProfileIdentity.sha(stable(row.rawBody)));
                }
                if(original.hiddenLabels.containsKey(task.id))hidden.put(task.id,original.hiddenLabels.get(task.id));
            }
            Set<Integer> detachedDisplays=new LinkedHashSet<Integer>(),detachedIds=new LinkedHashSet<Integer>();
            Set<String> detachedTokens=new LinkedHashSet<String>();Map<Integer,String> detachedFingerprints=new LinkedHashMap<Integer,String>();
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> db=detachedCandidates(cb,target,ownerUid),da=detachedCandidates(ca,target,ownerUid);
            need(detached.keySet().equals(db.keySet())&&detached.keySet().equals(da.keySet()),"RETIRED_DETACHED_MEMBERSHIP_CHANGED");
            for(PublicOwnGroupPhysicalFence.RecentRecord row:detached.values()){
                need(fingerprint(row).equals(fingerprint(db.get(row.task)))&&fingerprint(row).equals(fingerprint(da.get(row.task))),
                        "RETIRED_DETACHED_RECENT_CHANGED");
                need(detachedIds.add(row.task)&&detachedTokens.add(row.token)&&!tasks.containsKey(row.task),
                        "RETIRED_DETACHED_IDENTITY_REUSED");
                for(PublicOwnGroupPhysicalFence.RecentRecord other:original.records.values())
                    need(other.task==row.task||!other.token.equals(row.token),"RETIRED_DETACHED_TOKEN_REUSED");
                for(Map.Entry<Integer,String> label:original.hiddenLabels.entrySet())
                    need(label.getKey()==row.task?label.getValue().equals(row.label):
                            !label.getValue().startsWith("Task{"+row.token+" "),"RETIRED_DETACHED_HIDDEN_TOKEN_REUSED");
                noDetachedBinder(b,row);noDetachedBinder(a,row);
                detachedDisplays.add(row.display);detachedFingerprints.put(row.task,fingerprint(row));
            }
            if(!detached.isEmpty()){
                ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(original.fragmentRead.raw),detachedIds,detachedTokens);
                ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(activities),detachedIds,detachedTokens);
            }
            displays.addAll(detachedDisplays);
            Set<Integer> independentHomeDisplays=new LinkedHashSet<Integer>(),independentHomeIds=new LinkedHashSet<Integer>();
            Set<String> independentHomeTokens=new LinkedHashSet<String>();
            for(PublicOwnGroupPhysicalFence.RecentRecord home:homesToRead.values())if(!displays.contains(home.display)){
                independentHomeDisplays.add(home.display);independentHomeIds.add(home.task);independentHomeTokens.add(home.token);
            }
            displays.addAll(independentHomeDisplays);
            for(TaskRow row:b.values())if(displays.contains(row.root.display))need(tasks.containsKey(row.root.id),"RETIRED_EXTRA_BINDER_ROOT");
            for(TaskRow row:a.values())if(displays.contains(row.root.display))need(tasks.containsKey(row.root.id),"RETIRED_EXTRA_BINDER_ROOT");
            PublicRetiredForeignObservation.displays(data.getJSONObject("display_before"),displays);
            PublicRetiredForeignObservation.displays(data.getJSONObject("display_after"),displays);
            PublicRetiredForeignWindows.Observation windows=PublicRetiredForeignWindows.observe(data.getString("window_displays"),data.getString("window_details"),
                    headers(tasks,false),headers(tasks,true),target.fullUid,target.packageName,ownerUid,OWNER);
            physicalWindows(windows,activities,b,a,cb,ca,target);
            if(!detached.isEmpty())windows.requireDetachedHistory(detachedDisplays,detachedIds,detachedTokens);
            if(!independentHomeIds.isEmpty())windows.requireDetachedHistory(independentHomeDisplays,independentHomeIds,independentHomeTokens);
            if(!unlocatedHidden.isEmpty()){
                windows.requireDetachedHidden(DetachedForeignHiddenRead.ids(unlocatedHidden),DetachedForeignHiddenRead.tokens(unlocatedHidden));
                for(DetachedForeignHiddenRead.Label row:unlocatedHidden.values())
                    need(hidden.put(row.id,row.raw)==null,"RETIRED_HIDDEN_SCOPE_OVERLAP");
            }
            detachedRecords=detached;detachedRows=Collections.unmodifiableMap(detachedFingerprints);
            // Detached HOME is not a scoped foreign root. It must be absent
            // from both complete Binder tables and every complete current dump,
            // and its display must pass the same two complete DM reads even
            // when no companion foreign history remains on that display.
            // Independent HOME displays also have no current WM scope.
            Map<Integer,String> homes=new LinkedHashMap<Integer,String>();
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> homeRows=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
            for(PublicOwnGroupPhysicalFence.RecentRecord home:homesToRead.values()){
                homeIdentity(home,target,ownerUid);
                need(displays.contains(home.display)&&!tasks.containsKey(home.task),"RETIRED_HOME_DISPLAY_NOT_PROVED");
                PublicOwnGroupPhysicalFence.RecentRecord hb=cb.records.get(home.task),ha=ca.records.get(home.task);
                homeIdentity(hb,target,ownerUid);homeIdentity(ha,target,ownerUid);
                need(fingerprint(home).equals(fingerprint(hb))&&fingerprint(home).equals(fingerprint(ha)),"RETIRED_HOME_RECENT_CHANGED");
                for(PublicOwnGroupPhysicalFence.RecentRecord other:original.records.values())
                    need(other.task==home.task||!other.token.equals(home.token),"RETIRED_HOME_TOKEN_REUSED");
                noHomeBinder(b,home);noHomeBinder(a,home);
                noHomeReference(original.fragmentRead.raw,home,"RETIRED_HOME_ORIGINAL_ATM_PRESENT");
                noHomeReference(activities,home,"RETIRED_HOME_CURRENT_ATM_PRESENT");
                noHomeReference(data.getString("window_displays"),home,"RETIRED_HOME_WM_PRESENT");
                noHomeReference(data.getString("window_details"),home,"RETIRED_HOME_WM_PRESENT");
                homes.put(home.task,fingerprint(home));homeRows.put(home.task,home);
            }
            for(PublicOwnGroupPhysicalFence.RecentRecord row:cb.records.values())if(row.retiredHomeCandidate)
                need(homes.containsKey(row.task),"RETIRED_HOME_MEMBERSHIP_CHANGED");
            for(PublicOwnGroupPhysicalFence.RecentRecord row:ca.records.values())if(row.retiredHomeCandidate)
                need(homes.containsKey(row.task),"RETIRED_HOME_MEMBERSHIP_CHANGED");
            secondaryHomes=Collections.unmodifiableMap(homes);homeRecords=Collections.unmodifiableMap(homeRows);
            StringBuilder joined=new StringBuilder();for(ProfileTaskFragments.EmptyTask task:tasks.values())joined.append(task.identity()).append('|').append(canonical(b.get(task.id).data())).append('\n');
            joined.append(windows.identity);
            for(Map.Entry<Integer,String> home:secondaryHomes.entrySet())joined.append("\nsecondary-home|").append(home.getKey()).append('|').append(home.getValue());
            for(Map.Entry<Integer,String> row:detachedRows.entrySet())joined.append("\ndetached-process-history|").append(row.getKey()).append('|').append(row.getValue());
            for(DetachedForeignHiddenRead.Label row:unlocatedHidden.values())joined.append("\nunlocated-hidden|").append(row.id).append('|').append(row.raw);
            identity=ProfileIdentity.sha(joined.toString());
            fullRows=Collections.unmodifiableMap(full);hiddenRows=Collections.unmodifiableMap(hidden);
            // Pure live monitor classification never exports a receipt. Avoid
            // compressing complete dumps that no consumer will use; all actual
            // before/after source, identity and Binder comparisons above remain.
            rawData=monitorScope==null?canonical(data):null;
            need(encoded==null||ProfileTaskFragments.decode(encoded).equals(rawData),"RETIRED_RECORDED_NONCANONICAL_DATA");
            this.encoded=monitorScope==null?(encoded==null?ProfileTaskFragments.encode(rawData):encoded):null;
            if(clock!=null)fresh();
        }
        void fresh(){need(clock!=null&&Thread.currentThread()==thread,"RETIRED_RECORDED_SCOPE_FORBIDDEN");clock(started,deadline,clock.getAsLong(),target,monitorScope);}
        ProfileTaskPolicy.MonitorRead.Scope monitorScopeForSnapshot(){if(monitorScope!=null)fresh();return monitorScope;}
        void requireSnapshot(ProfileTaskPolicy.Snapshot live)throws Exception{
            fresh();requireAttached(live.allIds);for(ProfileTaskFragments.EmptyTask task:tasks.values()){
                ProfileTaskPolicy.Root root=null;for(ProfileTaskPolicy.Root row:live.roots)if(row.id==task.id)root=row;
                ProfileTaskPolicy.Leaf leaf=live.leaves.get(task.id);TaskRow actual=binder.get(task.id);
                need(root!=null&&root.sameObservation(actual.root)&&root.display==task.display&&root.user==task.user&&root.activities==0&&!root.visible&&root.base==null&&root.top==null
                        &&leaf!=null&&leaf.parent==task.id&&leaf.display==task.display&&leaf.user==task.user&&component(leaf.name).equals(component(actual.real)),"RETIRED_SNAPSHOT_JOIN");
                int children=0;for(ProfileTaskPolicy.Leaf row:live.leaves.values())if(row.parent==task.id){children++;
                    need(row.id==task.id,"RETIRED_SNAPSHOT_EXTRA_CHILD");}
                need(children==1,"RETIRED_SNAPSHOT_SELF_CHILD_COUNT");
            }
        }
        boolean scoped(ProfileInstallation target,int id){fresh();need(this.target.same(target),"RETIRED_SCOPE_TARGET");return tasks.containsKey(id);}
        boolean observed(PublicOwnGroupPhysicalFence.RecentRecord row){
            return row!=null&&fullRows.containsKey(row.task)&&fullRows.get(row.task).equals(row.identity+"|"+ProfileIdentity.sha(stable(row.rawBody)));
        }
        boolean detached(PublicOwnGroupPhysicalFence.RecentRecord row){
            return row!=null&&row.retiredDetachedCandidate&&fingerprint(row).equals(detachedRows.get(row.task));
        }
        boolean secondaryHome(PublicOwnGroupPhysicalFence.RecentRecord row){
            return row!=null&&row.retiredHomeCandidate&&fingerprint(row).equals(secondaryHomes.get(row.task));
        }
        boolean hidden(int id,String value){return value!=null&&value.equals(hiddenRows.get(id));}
        void requireAttached(Set<Integer> complete){
            need(complete!=null&&complete.containsAll(tasks.keySet()),"RETIRED_COMPLETE_LIVE_MEMBERSHIP");
            for(int id:secondaryHomes.keySet())need(!complete.contains(id),"RETIRED_HOME_OUTER_CURRENT_ATTACHED");
            for(int id:detachedRecords.keySet())need(!complete.contains(id),"RETIRED_DETACHED_OUTER_CURRENT_ATTACHED");
            for(int id:unlocatedHidden.keySet())need(!complete.contains(id),"RETIRED_HIDDEN_OUTER_CURRENT_ATTACHED");
        }
        boolean emptyFragmentHeader(int taskId,String value){ProfileTaskFragments.EmptyTask task=tasks.get(taskId);return task!=null&&task.fragmentHeaders.contains(value.trim());}
        void requireActivities(String raw){
            fresh();Map<Integer,ProfileTaskFragments.EmptyTask> current=candidates(raw,target,!detachedRecords.isEmpty()||!unlocatedHidden.isEmpty()||!homeRecords.isEmpty());
            need(current.keySet().equals(tasks.keySet()),"RETIRED_PERMISSION_TASK_SET_CHANGED");
            for(int id:tasks.keySet())need(current.get(id).identity().equals(tasks.get(id).identity()),"RETIRED_PERMISSION_ACTIVITY_CHANGED");
            for(PublicOwnGroupPhysicalFence.RecentRecord home:homeRecords.values())noHomeReference(raw,home,"RETIRED_HOME_CURRENT_ATM_PRESENT");
            if(!detachedRecords.isEmpty()){
                Set<String> tokens=new LinkedHashSet<String>();
                for(PublicOwnGroupPhysicalFence.RecentRecord row:detachedRecords.values())tokens.add(row.token);
                ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(raw),detachedRecords.keySet(),tokens);
            }
            DetachedForeignHiddenRead.activities(unlocatedHidden,raw);
        }
        String taskIdentity(int id){ProfileTaskFragments.EmptyTask task=tasks.get(id);return task==null?null:task.identity();}
        void outsideOwned(int display,int root,int leaf){
            if(monitorScope!=null){fresh();need(display==-1&&root==-1&&leaf==-1,"PROFILE_MONITOR_NO_OWNED_PROOF");}
            DetachedForeignHiddenRead.outside(unlocatedHidden,root,leaf);
            for(PublicOwnGroupPhysicalFence.RecentRecord home:homeRecords.values())
                need(home.display!=display&&home.task!=root&&home.task!=leaf,"RETIRED_HOME_OWNED_RESOURCE_COLLISION");
            for(ProfileTaskFragments.EmptyTask task:tasks.values())need(task.display!=display&&task.id!=root&&task.id!=leaf,"RETIRED_OWNED_RESOURCE_COLLISION");
            for(PublicOwnGroupPhysicalFence.RecentRecord row:detachedRecords.values())
                need(row.display!=display&&row.task!=root&&row.task!=leaf,"RETIRED_DETACHED_OWNED_RESOURCE_COLLISION");
        }
        void outsideOwned(BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display){
            outsideOwned(display,root==null?-1:root.id,leaf==null?-1:leaf.id);
            for(TaskRow row:binder.values())if(tasks.containsKey(row.root.id)){row.outside(root);row.outside(leaf);}
        }
        void same(Read other){need(monitorScope==null&&(other==null||other.monitorScope==null),"PROFILE_MONITOR_NO_HISTORY_PROOF");need(other!=null&&target.same(other.target)&&ownerUid==other.ownerUid&&identity.equals(other.identity),"RETIRED_PROTECTED_IDENTITY_CHANGED");}
        Map<String,Object> evidence(){
            need(monitorScope==null,"PROFILE_MONITOR_NO_SERIALIZED_PROOF");
            Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema",SCHEMA);out.put("target_sha256",target.sha256);
            out.put("recents_sha256",recentsSha256);out.put("owner_uid",ownerUid);out.put("read_started_elapsed_ms",started);out.put("read_finished_elapsed_ms",finished);
            out.put("deadline_elapsed_ms",deadline);out.put("raw_codec","zlib-deflate-base64.v1");out.put("raw_deflate_base64",encoded);
            out.put("raw_bytes",rawData.getBytes(StandardCharsets.UTF_8).length);out.put("raw_sha256",ProfileIdentity.sha(rawData));
            out.put("retained_task_ids",new ArrayList<Integer>(tasks.keySet()));out.put("retained_identity_sha256",identity);
            if(!secondaryHomes.isEmpty())out.put("detached_secondary_home_task_ids",new ArrayList<Integer>(secondaryHomes.keySet()));
            if(!detachedRows.isEmpty()){
                out.put("detached_process_history_task_ids",new ArrayList<Integer>(detachedRows.keySet()));
                out.put("foreign_process_exit_claimed",false);
            }
            if(!unlocatedHidden.isEmpty()){
                out.put("hidden_labels_without_current_attachment",new ArrayList<Integer>(unlocatedHidden.keySet()));
                out.put("foreign_hidden_object_death_claimed",false);
                out.put("foreign_hidden_task_scope_granted",false);
            }
            out.put("all_framework_objects_absent",false);out.put("serialized_data_grants_effect_authority",false);
            out.put("foreign_objects_removed_or_controlled",false);return Collections.unmodifiableMap(out);
        }
    }
    static Read live(ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus original,JSONObject data,
            List<TaskRow> before,List<TaskRow> after,Parser parser,LongSupplier clock)throws Exception{
        need(clock!=null,"RETIRED_LIVE_CLOCK_REQUIRED");return new Read(target,original,data,null,before,after,parser,clock);
    }
    static Read live(ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus original,JSONObject data,
            List<TaskRow> before,List<TaskRow> after,Parser parser,LongSupplier clock,
            ProfileTaskPolicy.MonitorRead.Scope monitorScope)throws Exception{
        need(clock!=null,"RETIRED_LIVE_CLOCK_REQUIRED");
        return new Read(target,original,data,null,before,after,parser,clock,monitorScope);
    }
    static Read recorded(JSONObject evidence,ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus original)throws Exception{
        need(SCHEMA.equals(evidence.getString("schema")),"RETIRED_RECORDED_SCHEMA");String encoded=evidence.getString("raw_deflate_base64");
        JSONObject data=new JSONObject(ProfileTaskFragments.decode(encoded));
        Read out=new Read(target,original,data,encoded,recordedRows(data.getJSONArray("tasks_before")),recordedRows(data.getJSONArray("tasks_after")),
                PublicOwnGroupPhysicalFence::inspectHistoryCandidates,null);
        need(canonical(evidence).equals(canonical(new JSONObject(out.evidence()))),"RETIRED_RECORDED_EVIDENCE_CHANGED");return out;
    }
}
