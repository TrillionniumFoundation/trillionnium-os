package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only Android-16 dump projection for Razr's physical displays 0 and 1.
 * Activity/Window labels are observations, never Binder action authority. Every
 * section is read in full with a strict bound; a partial/unknown shape refuses.
 * This is the explicit new-scope diagnostic/permission-initialization audit;
 * comparing its entire hash is deliberately NOT the product's continuous
 * admission policy while a user operates the physical screens. All hidden
 * labels/order are retained, including detached references of unknown owner.
 * A dedicated positive target user is omitted only from internal/visible
 * recents (its actual ownership is guarded independently). Target user 0 never
 * causes all personal tasks/history to be omitted. */
public final class PublicOwnGroupPhysicalFence {
    public static final String SCHEMA="hepta.public-own-group.physical-audit.v1";
    public static final String BUSINESS_RECOVERY_SCHEMA="hepta.public-profile-recovery.physical-identity.v1";
    private static final String CONTROLLER="org.trillionnium.hepta.local";
    private static final int MAX=2*1024*1024;
    private static final String PERSONAL_MAIN=CONTROLLER+"/"+CONTROLLER+".MainActivity";
    private static final String BACKGROUND_CONTROL=CONTROLLER+"/"+CONTROLLER+".BackgroundControlActivity";
    private static final String BACKGROUND_AFFINITY=CONTROLLER+".background_control";
    /** Only user-0 Hepta belongs to this controller process. A same-package
     * installation in another user is not our controller. User-10's separate
     * dedicated-profile rule below is intentionally unchanged. */
    private static boolean controllerTask(int user,String affinity,String intent){
        boolean packageRow=affinity.matches("[0-9]+:"+Pattern.quote(CONTROLLER)+"(?:\\.[A-Za-z0-9_.]+)?")
                ||intent.startsWith(CONTROLLER+"/");
        return packageRow&&(user==0||affinity.startsWith("10481:"+CONTROLLER));
    }
    /** Complete read-only recents facts, joined to actual live task/activity
     * tokens. This exception never identifies the new background controller
     * and never grants launch, input, task-removal or cleanup authority. */
    private static final class PersonalMain {
        final Map<Integer,RecentRecord> rows=new LinkedHashMap<Integer,RecentRecord>();
        final Map<Integer,String> tokens=new LinkedHashMap<Integer,String>();
        final Set<Integer> liveTasks=new HashSet<Integer>(),liveActivities=new HashSet<Integer>();
        PersonalMain(RecentCensus census){
            need(census!=null,"PERSONAL_MAIN_RECENTS_REQUIRED");
            for(RecentRecord row:census.records.values()){
                if(row.user!=0||row.uid!=10481||row.root!=row.task||(row.display!=0&&row.display!=1)
                        ||!("10481:"+CONTROLLER).equals(row.affinity)||!PERSONAL_MAIN.equals(row.base)
                        ||!PERSONAL_MAIN.equals(row.activity)||(Long.parseLong(row.flags,16)&0x08000000L)!=0)continue;
                Matcher activity=Pattern.compile("^\\[ActivityRecord\\{([0-9a-f]+) u0 ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)\\}\\]$").matcher(row.activityRecords);
                if(activity.matches()&&PERSONAL_MAIN.equals(component(activity.group(2)))&&n(activity.group(3))==row.task){
                    rows.put(row.task,row);tokens.put(row.task,activity.group(1));
                }
            }
        }
        boolean task(int display,String token,int task,int parent,int user,String affinity,String intent){
            RecentRecord row=rows.get(task);boolean ok=row!=null&&row.display==display&&row.token.equals(token)
                    &&parent==-1&&user==0&&row.affinity.equals(affinity)&&(intent.isEmpty()||PERSONAL_MAIN.equals(component(intent)));
            if(ok)liveTasks.add(task);return ok;
        }
        boolean activity(int display,String token,int task,int user,String component){
            RecentRecord row=rows.get(task);boolean ok=row!=null&&liveTasks.contains(task)&&row.display==display&&user==0
                    &&PERSONAL_MAIN.equals(component)&&tokens.get(task).equals(token);
            if(ok){liveActivities.add(task);need(liveActivities.size()==1,"PERSONAL_MAIN_MULTIPLE_LIVE_TASKS");}return ok;
        }
        boolean app(int display,String token,int user,String component,int task){
            RecentRecord row=rows.get(task);return row!=null&&liveActivities.contains(task)&&row.display==display
                    &&user==0&&PERSONAL_MAIN.equals(component)&&tokens.get(task).equals(token);
        }
        boolean window(int display,int user,String title){
            if(user!=0||!PERSONAL_MAIN.equals(title))return false;
            int count=0;for(int task:liveActivities)if(rows.get(task).display==display)count++;
            return count==1;
        }
        boolean ime(int display,String value){
            Matcher window=Pattern.compile("^Window\\{[0-9a-f]+ u([0-9]+) ([^{}\\r\\n]+)\\}$").matcher(value);
            if(window.matches())return window(display,n(window.group(1)),component(window.group(2)));
            Matcher app=Pattern.compile("^ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)\\}$").matcher(value);
            return app.matches()&&app(display,app.group(1),n(app.group(2)),component(app.group(3)),n(app.group(4)));
        }
    }
    /** Complete current physical Activity/Recents cross-join for one selected
     * target. Same-user presence alone is not a target identity. */
    private static final class SelectedPhysical {
        final ProfileTarget target;final RecentCensus census;
        final Set<Integer> tasks=new HashSet<Integer>();
        final Map<Integer,Set<String>> observed=new LinkedHashMap<Integer,Set<String>>();
        final Map<Integer,int[]> nodes=new LinkedHashMap<Integer,int[]>();final Set<Integer> containers=new HashSet<Integer>();
        void node(int display,int task,int parent,int user){need(nodes.put(task,new int[]{display,parent,user})==null,"PHYSICAL_FOREIGN_NODE_DUPLICATE");}
        SelectedPhysical(ProfileTarget target,RecentCensus census){
            need(target!=null&&target.profile.userId==10&&census!=null,"PHYSICAL_TARGET_SCOPE_REQUIRED");
            this.target=target;this.census=census;
        }
        boolean task(int display,String token,int task,int parent,int user,String affinity,String intent){
            RecentRecord r=census.records.get(task);
            if(user==target.profile.userId&&r==null&&affinity.isEmpty()&&intent.isEmpty()){
                containers.add(task);return true; // Provisional structural node; complete() must prove its whole subtree.
            }
            if(user!=target.profile.userId||!ProfileTargetForeground.foreignPhysical(r,target)
                    ||ProfileTargetForeground.activities(r).isEmpty()||r.user!=user||r.display!=display||!r.token.equals(token)
                    ||!r.affinity.equals(affinity)
                    ||!intent.isEmpty()&&!ProfileTargetForeground.matchesName(intent,r))return false;
            tasks.add(task);observed.put(task,new HashSet<String>());return true;
        }
        boolean activity(int display,String token,int task,int user,String comp){
            RecentRecord r=census.records.get(task);
            if(r==null||!tasks.contains(task)||r.display!=display||r.user!=user)return false;
            String key=token+"|"+user+"|"+component(comp)+"|"+task;
            for(ProfileTargetForeground.Activity a:ProfileTargetForeground.activities(r))if(a.key().equals(key))
                return observed.get(task).add(key);
            return false;
        }
        void complete(){
            for(int task:tasks){Set<String> expected=new HashSet<String>();
                RecentRecord row=census.records.get(task);int root=task;Set<Integer> ancestry=new HashSet<Integer>();
                while(nodes.get(root)[1]>=0){need(ancestry.add(root),"PHYSICAL_FOREIGN_PARENT_CYCLE");root=nodes.get(root)[1];need(nodes.containsKey(root),"PHYSICAL_FOREIGN_PARENT_MISSING");}
                need(row.root==root,"PHYSICAL_FOREIGN_RECENT_ROOT_DISAGREES");
                for(ProfileTargetForeground.Activity a:ProfileTargetForeground.activities(row))expected.add(a.key());
                need(expected.equals(observed.get(task)),"PHYSICAL_FOREIGN_ACTIVITY_CENSUS_INCOMPLETE");}
            Set<Integer> complete=new HashSet<Integer>(tasks),pending=new HashSet<Integer>(containers);
            while(!pending.isEmpty()){
                boolean progress=false;for(int task:new HashSet<Integer>(pending)){
                    int[] parent=nodes.get(task);int children=0;boolean covered=true;
                    for(Map.Entry<Integer,int[]> child:nodes.entrySet())if(child.getValue()[1]==task){children++;
                        covered&=complete.contains(child.getKey())&&child.getValue()[0]==parent[0]&&child.getValue()[2]==parent[2];}
                    if(children>0&&covered){complete.add(task);pending.remove(task);progress=true;}
                }
                need(progress,"PHYSICAL_FOREIGN_CONTAINER_UNRESOLVED");
            }
        }
        boolean app(int display,String token,int user,String comp,int task){
            RecentRecord r=census.records.get(task);return r!=null&&tasks.contains(task)&&r.display==display&&r.user==user
                    &&observed.get(task).contains(token+"|"+user+"|"+component(comp)+"|"+task);
        }
        boolean window(int display,int user,String title){
            if(user!=target.profile.userId||title==null||!title.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+"))return false;
            int matches=0;String comp=component(title);
            for(int task:tasks){RecentRecord r=census.records.get(task);if(r.display!=display||r.user!=user)continue;
                for(ProfileTargetForeground.Activity a:ProfileTargetForeground.activities(r))
                    if(a.component.equals(comp)&&observed.get(task).contains(a.key()))matches++;}
            return matches==1;
        }
        boolean ime(int display,String value){
            Matcher w=Pattern.compile("^Window\\{[0-9a-f]+ u([0-9]+) ([^{}\\r\\n]+)\\}$").matcher(value);
            if(w.matches())return window(display,n(w.group(1)),w.group(2));
            Matcher a=Pattern.compile("^ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}$").matcher(value);
            return a.matches()&&app(display,a.group(1),n(a.group(2)),a.group(3),n(a.group(4)));
        }
    }
    private PublicOwnGroupPhysicalFence(){}
    public static final class DisplayFacts {
        public final int id,type,state,rotation,width,height;
        public final String uniqueId;
        public DisplayFacts(int id,String uniqueId,int type,int state,int rotation,int width,int height){
            need((id==0||id==1)&&uniqueId!=null&&uniqueId.matches("local:[0-9]+")&&type==1
                    &&(state==1||state==2)&&rotation>=0&&rotation<=3&&width>0&&height>0,"PHYSICAL_DISPLAY_IDENTITY_INVALID");
            this.id=id;this.uniqueId=uniqueId;this.type=type;this.state=state;this.rotation=rotation;this.width=width;this.height=height;
        }
        String data(){return id+"|"+uniqueId+"|"+type+"|"+state+"|"+rotation+"|"+width+"|"+height;}
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
    private static Matcher one(String regex,String text,String code){
        Matcher m=Pattern.compile(regex,Pattern.MULTILINE).matcher(text);need(m.find(),code);int a=m.start(),b=m.end();
        need(!m.find(),code);m.reset();need(m.find()&&m.start()==a&&m.end()==b,code);return m;
    }
    private static List<Matcher> matches(String regex,String text){
        List<Matcher> out=new ArrayList<Matcher>();Pattern p=Pattern.compile(regex,Pattern.MULTILINE);Matcher scan=p.matcher(text);
        while(scan.find()){Matcher row=p.matcher(text);row.region(scan.start(),scan.end());need(row.find(),"PHYSICAL_MATCH_FAILED");out.add(row);}
        return out;
    }
    private static String checked(String text,String header){
        need(text!=null&&text.length()>0&&text.getBytes(StandardCharsets.UTF_8).length<=MAX&&text.indexOf('\0')<0
                &&text.startsWith(header+"\n")&&!Pattern.compile("dump timed out|permission denial|exception while dumping|output truncated",
                Pattern.CASE_INSENSITIVE).matcher(text).find(),"PHYSICAL_DUMP_INCOMPLETE");return text;
    }
    private static int n(String value){try{return Integer.parseInt(value);}catch(Exception e){throw new IllegalArgumentException("PHYSICAL_NUMBER_INVALID",e);}}
    private static String component(String value){
        need(value!=null&&value.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+"),"PHYSICAL_COMPONENT_INVALID");
        int slash=value.indexOf('/');String pkg=value.substring(0,slash),cls=value.substring(slash+1);return pkg+"/"+(cls.startsWith(".")?pkg+cls:cls);
    }
    private static String optional(String regex,String text){List<Matcher> rows=matches(regex,text);need(rows.size()<=1,"PHYSICAL_FIELD_AMBIGUOUS");return rows.isEmpty()?"":rows.get(0).group(1);}
    private static void append(StringBuilder b,String value){b.append(value.length()).append(':').append(value);}
    private static final class Activity {
        final String token,component;final int user,task;
        Activity(String token,int user,String component,int task){this.token=token;this.user=user;this.component=component(component);this.task=task;}
        String data(){return token+"|"+user+"|"+component+"|"+task;}
    }
    private static final class Hierarchy {
        final Map<Integer,StringBuilder> rows=new LinkedHashMap<Integer,StringBuilder>();
        final Map<Integer,List<Activity>> activities=new LinkedHashMap<Integer,List<Activity>>();
        // Complete observed task tuples, not Binder ownership or action rights.
        final Map<Integer,String[]> tasks=new LinkedHashMap<Integer,String[]>();
    }
    private static Hierarchy activities(String raw,int targetUser,PublicPermissionControllerUi.Bound controller,PersonalMain personal){
        return activities(raw,targetUser,controller,personal,null);
    }
    private static Hierarchy activities(String raw,int targetUser,PublicPermissionControllerUi.Bound controller,PersonalMain personal,SelectedPhysical selected){
        String text=checked(raw,"ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)");
        ProfileTaskFragments.Census fragments=ProfileTaskFragments.parse(raw);
        String end="\nActivityTaskSupervisor state:\n";need(text.indexOf(end)>=0&&text.indexOf(end)==text.lastIndexOf(end),"PHYSICAL_HIERARCHY_END_MISSING");
        Hierarchy result=new Hierarchy();Set<Integer> ids=new HashSet<Integer>();List<int[]> stack=new ArrayList<int[]>();int display=-1;
        for(String line:text.substring(0,text.indexOf(end)).split("\n")){
            if(line.startsWith("Display #")){
                Matcher m=one("^Display #([0-9]+) \\(activities from top to bottom\\):$",line,"PHYSICAL_ACTIVITY_DISPLAY_INVALID");
                display=n(m.group(1));need(!result.rows.containsKey(display),"PHYSICAL_ACTIVITY_DISPLAY_DUPLICATE");
                result.rows.put(display,new StringBuilder());result.activities.put(display,new ArrayList<Activity>());stack.clear();
            }else if(line.matches("\\s*\\* TaskFragment.*")){
                ProfileTaskFragments.Fragment fragment=fragments.byHeader.get(line);
                need(fragment!=null&&!stack.isEmpty()&&fragment.parent(display,stack.get(stack.size()-1)[1],stack.get(stack.size()-1)[2]),
                        "PHYSICAL_FRAGMENT_PARENT_INVALID");
                append(result.rows.get(display),"task_fragment|"+fragment.data());
            }else if(line.matches("\\s*\\* Task.*")){
                Matcher m=one("^( +)\\* Task\\{([0-9a-f]+) #([0-9]+) ([^{}\\r\\n]+)\\}$",line,"PHYSICAL_TASK_INVALID");
                need(display>=0,"PHYSICAL_TASK_OUTSIDE_DISPLAY");int level=m.group(1).length(),task=n(m.group(3));String body=m.group(4);
                need(ids.add(task),"PHYSICAL_TASK_DUPLICATE");int user=n(one("(?:^| )U=([0-9]+)(?= |$)",body,"PHYSICAL_TASK_USER_MISSING").group(1));
                while(!stack.isEmpty()&&stack.get(stack.size()-1)[0]>=level)stack.remove(stack.size()-1);
                int parent=stack.isEmpty()?-1:stack.get(stack.size()-1)[1];
                String affinity=optional("(?:^| )A=([^\\s]+)",body),intent=optional("(?:^| )I=([^\\s]+)",body);
                result.tasks.put(task,new String[]{m.group(2),String.valueOf(display),String.valueOf(user),
                        String.valueOf(parent),affinity,intent});
                if(selected!=null&&(display==0||display==1))selected.node(display,task,parent,user);
                if(display==0||display==1)need((targetUser==0||user!=targetUser
                        ||selected!=null&&selected.task(display,m.group(2),task,parent,user,affinity,intent))
                        &&(!controllerTask(user,affinity,intent)
                        ||(controller!=null&&controller.taskRow(display,task,user,affinity,intent.isEmpty()?"":component(intent)))
                        ||personal.task(display,m.group(2),task,parent,user,affinity,intent)),
                        "PHYSICAL_BACKGROUND_TASK_ESCAPED");
                append(result.rows.get(display),"task|"+m.group(2)+"|"+task+"|"+parent+"|"+user+"|"+affinity+"|"+intent);
                stack.add(new int[]{level,task,user});
            }else if(line.matches("\\s*\\* Hist\\b.*")){
                Matcher m=one("^( +)\\* Hist +#[0-9]+: ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}$",line,"PHYSICAL_ACTIVITY_INVALID");
                need(display>=0&&!stack.isEmpty(),"PHYSICAL_ACTIVITY_OUTSIDE_TASK");int[] parent=stack.get(stack.size()-1);int user=n(m.group(3)),task=n(m.group(5));
                need(m.group(1).length()>parent[0]&&task==parent[1]&&user==parent[2],"PHYSICAL_ACTIVITY_PARENT_INVALID");
                Activity activity=new Activity(m.group(2),user,m.group(4),task);
                if(display==0||display==1)need((targetUser==0||user!=targetUser
                        ||selected!=null&&selected.activity(display,activity.token,task,user,activity.component))
                        &&(user!=0||!activity.component.startsWith(CONTROLLER+"/")
                        ||(controller!=null&&controller.activityRow(display,task,user,activity.component))
                        ||personal.activity(display,activity.token,task,user,activity.component)),"PHYSICAL_BACKGROUND_ACTIVITY_ESCAPED");
                result.activities.get(display).add(activity);append(result.rows.get(display),"activity|"+activity.data());
            }
        }
        need(result.rows.containsKey(0)&&result.rows.containsKey(1)&&!ids.isEmpty(),"PHYSICAL_BOTH_HIERARCHIES_REQUIRED");
        if(selected!=null)selected.complete();return result;
    }
    private static Map<Integer,String> windows(String raw,Hierarchy hierarchy,Map<Integer,DisplayFacts> displays,int targetUser,
            PublicPermissionControllerUi.Bound controller,PersonalMain personal){
        return windows(raw,hierarchy,displays,targetUser,controller,personal,null);
    }
    private static Map<Integer,String> windows(String raw,Hierarchy hierarchy,Map<Integer,DisplayFacts> displays,int targetUser,
            PublicPermissionControllerUi.Bound controller,PersonalMain personal,SelectedPhysical selected){
        String text=checked(raw,"WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)");
        List<Matcher> heads=matches("^  Display: mDisplayId=([0-9]+)\\b[^\\r\\n]*$",text);Set<Integer> seen=new HashSet<Integer>();
        Map<Integer,String> out=new LinkedHashMap<Integer,String>();
        for(int i=0;i<heads.size();i++){
            Matcher h=heads.get(i);int display=n(h.group(1));need(seen.add(display),"PHYSICAL_WINDOW_DISPLAY_DUPLICATE");
            if(display!=0&&display!=1)continue;
            String body=text.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():text.length());
            String focus=one("^  mCurrentFocus=([^\\r\\n]+)$",body,"PHYSICAL_WINDOW_FOCUS_MISSING").group(1);
            String app=one("^  mFocusedApp=([^\\r\\n]+)$",body,"PHYSICAL_FOCUSED_APP_MISSING").group(1);
            if("null".equals(focus)||"null".equals(app))need(focus.equals(app)&&displays.get(display).state==1,"PHYSICAL_NULL_FOCUS_NOT_OFF");
            else{
                Matcher w=one("^Window\\{([0-9a-f]+) u([0-9]+) ([^{}\\r\\n]+)\\}$",focus,"PHYSICAL_FOCUS_INVALID");
                Matcher a=one("^ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}$",app,"PHYSICAL_FOCUSED_ACTIVITY_INVALID");
                boolean controllerFocus=n(w.group(2))==0&&w.group(3).contains(CONTROLLER+"/");
                boolean allowedFocus=!controllerFocus
                        ||(controller!=null&&PublicPermissionControllerUi.COMPONENT.equals(component(w.group(3)))
                        &&controller.activityRow(display,n(a.group(4)),n(a.group(2)),component(a.group(3))))
                        ||(personal.window(display,n(w.group(2)),component(w.group(3)))
                        &&personal.app(display,a.group(1),n(a.group(2)),component(a.group(3)),n(a.group(4))));
                need((targetUser==0||n(w.group(2))!=targetUser||selected!=null
                        &&n(w.group(2))==n(a.group(2))&&selected.window(display,n(w.group(2)),w.group(3))
                        &&selected.app(display,a.group(1),n(a.group(2)),a.group(3),n(a.group(4))))&&allowedFocus,"PHYSICAL_BACKGROUND_FOCUS_ESCAPED");
                Activity expected=new Activity(a.group(1),n(a.group(2)),a.group(3),n(a.group(4)));int count=0;
                for(Activity actual:hierarchy.activities.get(display))if(actual.data().equals(expected.data()))count++;
                need(count==1,"PHYSICAL_FOCUSED_ACTIVITY_NOT_IN_DISPLAY");
            }
            StringBuilder value=new StringBuilder();append(value,focus);append(value,app);
            for(String key:Arrays.asList("mInputMethodWindow","mImeInputTarget","mImeLayeringTarget","mImeControlTarget")){
                String observed=optional("^  "+key+"=([^\\r\\n]+)$",body);
                if(selected!=null&&Pattern.compile("(?:^|[ {])u"+targetUser+"(?:[ }]|$)").matcher(observed).find())
                    need(selected.ime(display,observed),"PHYSICAL_BACKGROUND_IME_ESCAPED");
                append(value,key+"="+observed);
            }
            out.put(display,value.toString());
        }
        need(out.size()==2,"PHYSICAL_BOTH_FOCI_REQUIRED");return out;
    }
    private static final class Recent {
        int task,user,uid,root,display;String token,affinity,activity,base,flags,label,activityRecords,rawBody;
        boolean visible,hasTask,omittedPersonal;
        String data(){return task+"|"+token+"|"+affinity+"|"+user+"|"+uid+"|"+root+"|"+display+"|"+activity+"|"+base+"|"+flags;}
    }
    /** Complete read-only membership and actual UID facts. These values never
     * authorize task removal; detached hidden labels retain unknown ownership. */
    public static final class RecentRecord {
        public final int task,user,uid,root,display;
        public final String token,affinity,activity,base,flags,label,identity,activityRecords,rawBody;
        public final boolean visible,hasTask;
        private final boolean omittedPersonal;
        final ProfileTaskFragments.Proof fragmentProof;
        private RecentRecord(Recent row){task=row.task;user=row.user;uid=row.uid;root=row.root;display=row.display;
            token=row.token;affinity=row.affinity;activity=row.activity;base=row.base;flags=row.flags;label=row.label;activityRecords=row.activityRecords;
            rawBody=row.rawBody;visible=row.visible;hasTask=row.hasTask;omittedPersonal=row.omittedPersonal;
            identity=row.data()+"|"+label;fragmentProof=null;}
        private RecentRecord(RecentRecord row,ProfileTaskFragments.Proof proof){
            task=row.task;user=row.user;uid=row.uid;root=row.root;display=row.display;
            token=row.token;affinity=row.affinity;activity=row.activity;base=row.base;flags=row.flags;label=row.label;
            identity=row.identity;activityRecords=row.activityRecords;rawBody=row.rawBody;visible=row.visible;hasTask=row.hasTask;
            omittedPersonal=row.omittedPersonal;fragmentProof=proof;
            if(proof!=null)proof.activities(this);
        }
    }
    private static final class RecentFact {
        final int task;final String value;
        RecentFact(int task,String value){this.task=task;this.value=value;}
    }
    public static final class RecentCensus {
        public final Map<Integer,RecentRecord> records;
        public final Map<Integer,String> hiddenLabels;
        public final Set<Integer> allIds;
        public final String rawSha256;
        final ProfileTaskFragments.Read fragmentRead;
        private final String projection;
        private final List<RecentFact> facts;
        private RecentCensus(String projection,Map<Integer,Recent> rows,Map<Integer,String> hidden,List<RecentFact> facts,String raw){
            this.projection=projection;Map<Integer,RecentRecord> copy=new LinkedHashMap<Integer,RecentRecord>();
            for(Map.Entry<Integer,Recent> entry:rows.entrySet())copy.put(entry.getKey(),new RecentRecord(entry.getValue()));
            records=Collections.unmodifiableMap(copy);hiddenLabels=Collections.unmodifiableMap(new LinkedHashMap<Integer,String>(hidden));
            Set<Integer> ids=new java.util.LinkedHashSet<Integer>(rows.keySet());ids.addAll(hidden.keySet());allIds=Collections.unmodifiableSet(ids);
            this.facts=Collections.unmodifiableList(new ArrayList<RecentFact>(facts));
            rawSha256=ProfileIdentity.sha(raw.getBytes(StandardCharsets.UTF_8));fragmentRead=null;
        }
        private RecentCensus(RecentCensus source,Map<Integer,ProfileTaskFragments.Proof> proofs){
            projection=source.projection;facts=source.facts;hiddenLabels=source.hiddenLabels;allIds=source.allIds;rawSha256=source.rawSha256;fragmentRead=null;
            Map<Integer,RecentRecord> copy=new LinkedHashMap<Integer,RecentRecord>();
            for(Map.Entry<Integer,RecentRecord> entry:source.records.entrySet())
                copy.put(entry.getKey(),new RecentRecord(entry.getValue(),proofs.get(entry.getKey())));
            records=Collections.unmodifiableMap(copy);
        }
        RecentCensus withTaskFragments(Map<Integer,ProfileTaskFragments.Proof> proofs){return new RecentCensus(this,proofs);}
        private RecentCensus(RecentCensus source,ProfileTaskFragments.Read read){
            need(source.fragmentRead==null&&read!=null&&read.recentsSha256.equals(source.rawSha256),"PHYSICAL_FRAGMENT_READ_BINDING");
            projection=source.projection;facts=source.facts;hiddenLabels=source.hiddenLabels;allIds=source.allIds;
            rawSha256=source.rawSha256;records=source.records;fragmentRead=read;
        }
        RecentCensus withFragmentRead(ProfileTaskFragments.Read read){return new RecentCensus(this,read);}
        String historyExcept(Set<Integer> owned){
            need(owned!=null,"RECENT_HISTORY_OWNED_IDS_MISSING");StringBuilder out=new StringBuilder();
            for(RecentFact fact:facts)if(!owned.contains(fact.task))append(out,fact.value);
            return out.toString();
        }
        /** Observation-only exception for resolved, unrelated user-0 activity
         * on the two physical displays. Never includes an owned ID, target UID,
         * virtual-display record or detached label with unresolved identity. */
        Set<Integer> unrelatedPhysicalIds(Set<Integer> owned,int targetUid){
            need(owned!=null&&targetUid>=0,"RECENT_PHYSICAL_SCOPE_MISSING");
            Set<Integer> out=new java.util.LinkedHashSet<Integer>();
            for(RecentRecord row:records.values())if(!owned.contains(row.task)&&row.uid!=targetUid
                    &&row.user==0&&row.uid>=0&&row.uid<100000&&(row.display==0||row.display==1))out.add(row.task);
            return out;
        }
        Set<Integer> unrelatedPhysicalIds(Set<Integer> owned,ProfileTarget target){
            need(target!=null,"RECENT_PHYSICAL_TARGET_SCOPE_MISSING");
            Set<Integer> out=unrelatedPhysicalIds(owned,target.fullUid);
            for(RecentRecord row:records.values())if(!owned.contains(row.task)&&ProfileTargetForeground.foreignPhysical(row,target))out.add(row.task);
            return out;
        }
        void requirePhysicalIdentities(RecentCensus after,Set<Integer> owned,ProfileTarget target){
            need(after!=null,"RECENT_PHYSICAL_READ_UNAVAILABLE");Set<Integer> next=after.unrelatedPhysicalIds(owned,target);
            for(int id:unrelatedPhysicalIds(owned,target)){
                RecentRecord before=records.get(id),later=after.records.get(id);
                if(later!=null)need(next.contains(id)&&before.token.equals(later.token)&&before.user==later.user
                        &&before.uid==later.uid&&before.root==later.root,"RECENT_PHYSICAL_IDENTITY_CHANGED");
            }
        }
        String unrelatedPhysicalHistory(Set<Integer> owned,int targetUid){
            Set<Integer> physical=unrelatedPhysicalIds(owned,targetUid);StringBuilder out=new StringBuilder();
            for(RecentFact fact:facts)if(physical.contains(fact.task))append(out,fact.value);
            return out.toString();
        }
        private static boolean presentationFact(RecentFact fact){return fact.task==-1
                &&(fact.value.startsWith("mFreezeTaskListReordering=")||fact.value.startsWith("mFreezeTaskListReorderingPendingTimeout="));}
        String recentsPresentation(){StringBuilder out=new StringBuilder();
            for(RecentFact fact:facts)if(presentationFact(fact))append(out,fact.value);return out.toString();}
        String protectedRuntimeHistoryExcept(Set<Integer> excluded){
            need(excluded!=null,"RECENT_HISTORY_OWNED_IDS_MISSING");StringBuilder out=new StringBuilder();
            // Both booleans were already uniquely and strictly parsed above.
            // Their presentation state is audited separately, never discarded
            // from the original full physical or recovery projection.
            for(RecentFact fact:facts)if(!excluded.contains(fact.task)&&!presentationFact(fact))append(out,fact.value);
            return out.toString();
        }
        void requirePhysicalIdentities(RecentCensus after,Set<Integer> owned,int targetUid){
            need(after!=null,"RECENT_PHYSICAL_READ_UNAVAILABLE");
            Set<Integer> next=after.unrelatedPhysicalIds(owned,targetUid);
            for(int id:unrelatedPhysicalIds(owned,targetUid)){
                RecentRecord before=records.get(id),later=after.records.get(id);
                if(later!=null)need(next.contains(id)&&before.token.equals(later.token)&&before.user==later.user
                        &&before.uid==later.uid&&before.root==later.root,"RECENT_PHYSICAL_IDENTITY_CHANGED");
            }
        }
    }
    public static RecentCensus inspectRecents(String raw){return recents(raw,0);}
    static RecentCensus inspectRecents(String raw,ProfileTaskPolicy.Recents.Observation parsed){
        need(parsed!=null,"PHYSICAL_RECENTS_OBSERVATION_MISSING");return recents(raw,0,parsed);
    }
    /** Motorola's final lastDisplayId is printed without a newline; the next
     * RecentTaskInfo header may immediately follow it. Recognize only that
     * complete field boundary. Preserve the original body bytes and raw hash;
     * inserting a newline would change the last surviving foreign row on removal. */
    static List<Matcher> visibleRecentHeaders(String visible){
        need(visible!=null&&visible.length()<=MAX,"PHYSICAL_VISIBLE_RECENTS_BOUND");
        List<Matcher> heads=matches("  \\* RecentTaskInfo #([0-9]+):[ \\t]*$",visible);
        need(!heads.isEmpty()&&heads.size()<=ProfileTaskPolicy.MAX_LEAVES
                &&visible.substring(0,heads.get(0).start()).trim().isEmpty(),"PHYSICAL_VISIBLE_RECENTS_MISSING");
        int count=0,at=0;String marker="RecentTaskInfo";
        while((at=visible.indexOf(marker,at))>=0){count++;at+=marker.length();}
        need(count==heads.size(),"PHYSICAL_VISIBLE_HEADER_INCOMPLETE");
        for(Matcher head:heads){
            int start=head.start();if(start==0||visible.charAt(start-1)=='\n')continue;
            int line=visible.lastIndexOf('\n',start-1)+1;
            need(visible.substring(line,start).matches("    lastDisplayId=-?[0-9]+"),"PHYSICAL_VISIBLE_HEADER_BOUNDARY");
        }
        return heads;
    }
    private static Recent label(String label){
        Matcher m=one("^Task\\{([0-9a-f]+) #([0-9]+) ([^{}\\r\\n]+)\\}$",label,"PHYSICAL_RECENT_LABEL_INVALID");
        Recent r=new Recent();r.token=m.group(1);r.task=n(m.group(2));r.affinity=optional("(?:^| )A=([^\\s]+)",m.group(3));r.label=label;return r;
    }
    private static String[] intent(String value){
        if("null".equals(value))return new String[]{"null","null"};
        String comp=optional("(?:^|[ {])cmp=([^\\s}]+)",value),flags=optional("(?:^|[ {])flg=0x([0-9a-fA-F]+)(?= |\\}|$)",value);
        return new String[]{comp.isEmpty()?"null":component(comp),flags.isEmpty()?"0":Long.toHexString(Long.parseLong(flags,16))};
    }
    private static int uid(String value){
        if(value.matches("[0-9]+"))return n(value);Matcher m=one("^u([0-9]+)(ai|a|s|i)([0-9]+)$",value,"PHYSICAL_RECENT_UID_INVALID");
        long out=(long)n(m.group(1))*100000+("a".equals(m.group(2))?10000:"ai".equals(m.group(2))?90000:"i".equals(m.group(2))?99000:0)+n(m.group(3));
        need(out<=Integer.MAX_VALUE,"PHYSICAL_RECENT_UID_INVALID");return (int)out;
    }
    /** One already validated live pair for a single synchronous recents read.
     * TaskInfo/Binder objects are retained in memory; no JSON or task-ID constructor.
     * This only interprets the omitted presentation section, never an input/cleanup grant. */
    static final class OwnedPair {
        final ProfileTarget target;
        final BackgroundOwnedSingleTask.Task root,leaf;
        final int display;
        final String permissionActivity,permissionResult,permissionActivitiesSha;
        // Enabled only by the in-process initialization reader. A mismatch never
        // becomes a census or authority: the complete physical audit must finish
        // before its typed refusal may request one new observation.
        private boolean initializationChainProbe;
        private Map<String,Object> rejectedChainFacts=Collections.emptyMap();
        private Map<String,Object> rejectedGlobalFacts=Collections.emptyMap();
        private OwnedPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,ProfilePermissionTransient.Proof permission,
                ProfilePermissionTransient.RecoveryObservation recovery,long now)throws Exception{
            this(target,global,root,leaf,display,permission,recovery,now,false);
        }
        private OwnedPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,ProfilePermissionTransient.Proof permission,
                ProfilePermissionTransient.RecoveryObservation recovery,long now,boolean initializationPairProbe)throws Exception{
            need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0
                    &&ProfileTarget.supportsPackage(target.packageName)&&global!=null&&display>1
                    &&root!=null&&leaf!=null&&root.id>0&&leaf.id>0&&root.id!=leaf.id
                    &&root.token!=null&&leaf.token!=null&&!java.util.Objects.equals(root.token,leaf.token)
                    &&root.display==display&&leaf.display==display&&root.user==0&&root.parent==-1
                    &&root.uid>=0&&root.uid<100000&&leaf.parent==root.id
                    &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid,
                    "PHYSICAL_OWNED_RECENT_PAIR_IDENTITY");
            need(!root.cookies.isEmpty()&&root.intentComponent==null&&root.real==null&&root.orig==null
                    &&targetComponent(target,leaf.intentComponent)&&targetComponent(target,leaf.base)
                    &&targetComponent(target,leaf.real)&&(leaf.orig==null||targetComponent(target,leaf.orig))
                    &&(root.base==null||java.util.Objects.equals(root.base,leaf.base))
                    &&java.util.Objects.equals(root.top,leaf.top)&&root.topUid==leaf.topUid
                    &&leaf.activities>0&&leaf.activities<=2048,"PHYSICAL_OWNED_RECENT_TASKINFO");
            global.requireOnlyOwned(target,display,root.id,leaf.id);
            ProfileTaskPolicy.Root observed=null;
            for(ProfileTaskPolicy.Root value:global.roots)if(value.id==root.id)observed=value;
            // RootTaskInfo.visible is shouldBeVisible(); TaskInfo.isVisible is
            // hasVisibleChildren(). Keep both original observations; they are
            // different presentation facts, not an identity equality.
            need(observed!=null&&observed.display==display&&observed.user==root.user,
                    "PHYSICAL_OWNED_RECENT_GLOBAL_PAIR");
            boolean countMatches=observed.activities==root.activities,
                    baseMatches=java.util.Objects.equals(observed.base,root.base),
                    topMatches=java.util.Objects.equals(observed.top,root.top);
            if(!(countMatches&&baseMatches&&topMatches)){
                Map<String,Object> facts=new LinkedHashMap<String,Object>();
                facts.put("schema","hepta.initialization-owned-global-pair-rejected-sample.v1");
                facts.put("root_task_id",root.id);facts.put("leaf_task_id",leaf.id);
                facts.put("display_id",display);facts.put("root_user_id",root.user);
                facts.put("global_activity_count",observed.activities);facts.put("task_info_activity_count",root.activities);
                facts.put("global_base",observed.base);facts.put("task_info_base",root.base);
                facts.put("global_top",observed.top);facts.put("task_info_top",root.top);
                facts.put("count_matches",countMatches);facts.put("base_matches",baseMatches);facts.put("top_matches",topMatches);
                boolean eligible=observed.activities>0&&observed.activities<=2048
                        &&targetComponent(target,observed.base)
                        &&(targetComponent(target,observed.top)||permission!=null
                            &&ProfilePermissionTransient.COMPONENT.equals(observed.top));
                facts.put("presentation_retry_eligible",eligible);
                facts.put("same_root_display_and_user",true);facts.put("global_ownership_checked",true);
                facts.put("discarded_sample_accepted",false);facts.put("allows_input_or_cleanup",false);
                rejectedGlobalFacts=Collections.unmodifiableMap(facts);
                if(!initializationPairProbe||!eligible)
                    throw new OwnedGlobalPairReadChanged(root,leaf,rejectedGlobalFacts);
            }
            this.target=target;this.root=root;this.leaf=leaf;this.display=display;
            if(ProfilePermissionTransient.COMPONENT.equals(root.top)||ProfilePermissionTransient.COMPONENT.equals(leaf.top)){
                need((permission!=null)^(recovery!=null),"PHYSICAL_OWNED_RECENT_PERMISSION_MISSING");
                Map<String,Object> facts;
                if(permission!=null){permission.requireMatches(target,root,leaf,now);facts=permission.evidence();}
                else{recovery.requireMatches(target,root,leaf,now);facts=recovery.evidence();}
                permissionActivity=(String)facts.get("activity_record");
                permissionResult=(String)facts.get("result_to_activity_record");
                permissionActivitiesSha=(String)facts.get("activities_sha256");
                need(permissionActivity!=null&&permissionResult!=null&&permissionActivitiesSha!=null,
                        "PHYSICAL_OWNED_RECENT_PERMISSION_FIELDS");
            }else{
                need(permission==null&&recovery==null&&leaf.topUid==target.fullUid&&targetComponent(target,leaf.top),
                        "PHYSICAL_OWNED_RECENT_TARGET_TOP");
                permissionActivity=null;permissionResult=null;permissionActivitiesSha=null;
            }
        }
        boolean hasRejectedGlobalRead(){return !rejectedGlobalFacts.isEmpty();}
        OwnedGlobalPairReadChanged rejectedGlobalRead(){
            need(hasRejectedGlobalRead(),"PHYSICAL_OWNED_GLOBAL_REJECTION_MISSING");
            return new OwnedGlobalPairReadChanged(root,leaf,rejectedGlobalFacts);
        }
        private static boolean targetComponent(ProfileTarget target,String value){
            return value!=null&&value.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+")
                    &&value.startsWith(target.packageName+"/");
        }
        private void requireRow(Recent row,String body,int kind){requireRow(new RecentRecord(row),body,kind);}
        private void requireRow(RecentRecord row,String body,int kind){
            need(kind==1&&row.task==leaf.id&&row.user==leaf.user&&row.uid==leaf.uid
                    &&row.root==root.id&&row.display==display
                    &&(target.fullUid+":"+target.packageName).equals(row.affinity)
                    &&component(leaf.intentComponent).equals(row.base)&&component(leaf.real).equals(row.activity)
                    &&"18000000".equals(row.flags),"PHYSICAL_OWNED_RECENT_TUPLE");
            need(one("^    affinity=([^\\r\\n]+)$",body,"PHYSICAL_OWNED_RECENT_AFFINITY").group(1).equals(row.affinity),
                    "PHYSICAL_OWNED_RECENT_AFFINITY");
            String values=one("^    Activities=(\\[[^\\r\\n]*\\])$",body,"PHYSICAL_OWNED_RECENT_ACTIVITIES").group(1);
            Pattern pattern=Pattern.compile("ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)( f\\}| isExiting| f\\} isExiting)?\\}");
            Matcher scan=pattern.matcher(values);Set<String> tokens=new HashSet<String>();int end=1,count=0,live=0;
            String base=null,top=null,topToken=null;boolean permissionResultSeen=false,topExiting=false,allSuffixesAbsent=true;
            while(scan.find()){
                need(values.substring(end,scan.start()).equals(count==0?"":", ")
                        &&tokens.add(scan.group(1))&&n(scan.group(2))==leaf.user&&n(scan.group(4))==leaf.id,
                        "PHYSICAL_OWNED_RECENT_ACTIVITY_IDENTITY");
                String comp=component(scan.group(3)),suffix=scan.group(5);allSuffixesAbsent&=suffix==null;
                boolean permissionRow=ProfilePermissionTransient.COMPONENT.equals(comp);
                boolean accepted=targetComponent(target,comp)||(permissionActivity!=null&&permissionRow
                        &&scan.group(1).equals(permissionActivity));
                if(!accepted&&permissionActivity==null&&permissionRow&&" f}".equals(suffix))
                    throw new FinishingOwnedRecentRead(this,scan.group(1));
                need(accepted,"PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");
                if(scan.group(1).equals(permissionResult))permissionResultSeen=targetComponent(target,comp);
                if(suffix==null||!suffix.contains(" f}")){
                    if(base==null)base=comp;top=comp;topToken=scan.group(1);
                    topExiting=suffix!=null&&suffix.contains("isExiting");live++;
                }
                end=scan.end();count++;need(count<=2048,"PHYSICAL_OWNED_RECENT_ACTIVITY_BOUND");
            }
            need(count>0&&values.startsWith("[")&&values.substring(end).equals("]")&&!topExiting,
                    "PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN");
            boolean countMatches=live==leaf.activities,baseMatches=component(leaf.base).equals(base),
                    topMatches=component(leaf.top).equals(top);
            if(!(countMatches&&baseMatches&&topMatches)&&initializationChainProbe
                    &&permissionActivity==null&&allSuffixesAbsent&&live>0&&base!=null&&top!=null){
                Map<String,Object> facts=new LinkedHashMap<String,Object>();
                facts.put("schema","hepta.initialization-owned-chain-rejected-sample.v1");
                facts.put("recent_record_count",count);facts.put("recent_live_count",live);
                facts.put("task_info_activity_count",leaf.activities);
                facts.put("count_matches",countMatches);facts.put("base_matches",baseMatches);facts.put("top_matches",topMatches);
                facts.put("recent_base_sha256",ProfileIdentity.sha(base.getBytes(StandardCharsets.UTF_8)));
                facts.put("recent_top_sha256",ProfileIdentity.sha(top.getBytes(StandardCharsets.UTF_8)));
                facts.put("task_info_base_sha256",ProfileIdentity.sha(component(leaf.base).getBytes(StandardCharsets.UTF_8)));
                facts.put("task_info_top_sha256",ProfileIdentity.sha(component(leaf.top).getBytes(StandardCharsets.UTF_8)));
                facts.put("complete_owned_row",true);facts.put("same_target_user_task_uid",true);
                facts.put("all_record_suffixes_absent",true);facts.put("permission_top_present",false);
                rejectedChainFacts=Collections.unmodifiableMap(facts);
            }else need(countMatches&&baseMatches&&topMatches,"PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN");
            if(permissionActivity!=null)need(permissionActivity.equals(topToken)&&permissionResultSeen,
                    "PHYSICAL_OWNED_RECENT_PERMISSION_CHAIN");
        }
    }
    /** Exact presentation-field disagreement after all global ownership checks.
     * This type alone never authorizes a retry: the history reader must first
     * validate the complete raw census and both protected-history comparisons. */
    static final class OwnedGlobalPairReadChanged extends IllegalArgumentException {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task root,leaf;
        final Map<String,Object> facts;
        private OwnedGlobalPairReadChanged(BackgroundOwnedSingleTask.Task root,
                BackgroundOwnedSingleTask.Task leaf,Map<String,Object> facts){
            super("PHYSICAL_OWNED_RECENT_GLOBAL_PAIR");
            this.root=root;this.leaf=leaf;
            this.facts=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(facts));
        }
    }
    /** Only a complete, otherwise accepted initialization audit creates this
     * refusal. The retained TaskInfo/Binder objects are private process memory;
     * diagnostic hashes and task numbers cannot recreate a right to read. */
    static final class OwnedRecentChainReadChanged extends IllegalArgumentException {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task root,leaf;
        final Map<String,Object> facts;
        private OwnedRecentChainReadChanged(OwnedPair pair,String activities,String windows,String recents){
            super(pair.hasRejectedGlobalRead()?"PHYSICAL_OWNED_RECENT_GLOBAL_PAIR":"PHYSICAL_OWNED_RECENT_ACTIVITY_CHAIN");
            root=pair.root;leaf=pair.leaf;
            Map<String,Object> out=new LinkedHashMap<String,Object>(
                    pair.hasRejectedGlobalRead()?pair.rejectedGlobalFacts:pair.rejectedChainFacts);
            if(pair.hasRejectedGlobalRead()&&!pair.rejectedChainFacts.isEmpty())
                out.put("additional_recent_chain_disagreement",pair.rejectedChainFacts);
            out.put("activities_sha256",ProfileIdentity.sha(activities.getBytes(StandardCharsets.UTF_8)));
            out.put("windows_sha256",ProfileIdentity.sha(windows.getBytes(StandardCharsets.UTF_8)));
            out.put("recents_sha256",ProfileIdentity.sha(recents.getBytes(StandardCharsets.UTF_8)));
            out.put("complete_physical_audit",true);out.put("serialized_evidence_is_authority",false);
            out.put("allows_input_or_cleanup",false);facts=Collections.unmodifiableMap(out);
        }
    }
    /** A refusal from an untrusted finishing row, never an ownership proof.
     * Only the initialization response coordinator may use its type to read again.
     * Ordinary callers still receive the original IllegalArgumentException/code. */
    static final class FinishingOwnedRecentRead extends IllegalArgumentException {
        private static final long serialVersionUID=1L;
        final BackgroundOwnedSingleTask.Task root,leaf;
        final String activityRecord;
        private FinishingOwnedRecentRead(OwnedPair pair,String record){
            super("PHYSICAL_OWNED_RECENT_FOREIGN_ACTIVITY");
            root=pair.root;leaf=pair.leaf;activityRecord=record;
        }
    }
    static OwnedPair ownedPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.Proof permission,long now)throws Exception{
        return new OwnedPair(target,global,root,leaf,display,permission,null,now);
    }
    /** A probe can discard a complete observation, never accept a mismatched row. */
    static OwnedPair ownedInitializationPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.Proof permission,long now)throws Exception{
        OwnedPair pair=new OwnedPair(target,global,root,leaf,display,permission,null,now,true);
        pair.initializationChainProbe=true;return pair;
    }
    /** History initialization only; raw Activity-chain validation stays strict. */
    static OwnedPair ownedInitializationHistoryPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.Proof permission,long now)throws Exception{
        return new OwnedPair(target,global,root,leaf,display,permission,null,now,true);
    }
    static OwnedPair recoveryOwnedPair(ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.RecoveryObservation permission,long now)throws Exception{
        return new OwnedPair(target,global,root,leaf,display,null,permission,now);
    }
    private static String componentPackage(String value){
        if(value==null||"null".equals(value))return "";
        String checked=component(value);return checked.substring(0,checked.indexOf('/'));
    }
    private static String personalPhysicalPackage(Recent row){
        if(row.user!=0||row.uid<10000||row.uid>=90000||row.uid==10481
                ||row.task<=0||row.root!=row.task||(row.display!=0&&row.display!=1)
                ||(Long.parseLong(row.flags,16)&0x08000000L)!=0)return "";
        String value=componentPackage(row.base);
        return !value.isEmpty()&&!CONTROLLER.equals(value)&&value.equals(componentPackage(row.activity))?value:"";
    }
    /** Presentation-only compatibility for the observed AOSP16 empty Visible list.
     * Every internal/hidden ID and original byte remains in the census. These
     * labels never prove live attachment, ownership, release, or absence. */
    private static boolean omittedVisibleRow(Recent row,String body,OwnedPair owned,RetainedRecentIdentity retained,PublicDormantRecentRead dormant){
        for(String line:body.split("\\n",-1))need(line.trim().isEmpty()||line.startsWith("    "),
                "PHYSICAL_OMITTED_VISIBLE_PARTIAL_SECTION");
        int kind=n(one("^    autoRemoveRecents=(?:true|false) isPersistable=(?:true|false) activityType=([0-9]+)$",
                body,"PHYSICAL_OMITTED_VISIBLE_TYPE").group(1));
        if(owned!=null&&row.task==owned.leaf.id){owned.requireRow(row,body,kind);return false;}
        if(retained!=null&&retained.selects(row.task)){retained.requireRecord(new RecentRecord(row));return false;}
        if(dormant!=null&&dormant.selects(new RecentRecord(row))){dormant.requireOmittedRow(new RecentRecord(row));return false;}
        if(kind==2){
            need(row.user==0&&(row.display==0||row.display==1)
                    &&!"null".equals(row.base)&&!"null".equals(row.activity),"PHYSICAL_OMITTED_VISIBLE_HOME");
            return false;
        }
        // A complete unrelated user-0 physical app observation. The package is
        // derived from actual components, never from an allowlist. This creates
        // no Visible membership, live attachment or mutation capability.
        String personalPackage=personalPhysicalPackage(row);
        if(kind==1&&!personalPackage.isEmpty()){
            need(row.affinity.startsWith(row.uid+":")
                    &&row.affinity.substring(String.valueOf(row.uid).length()+1).matches("[A-Za-z0-9_.$]+")
                    &&one("^    affinity=([^\\r\\n]+)$",body,"PHYSICAL_OMITTED_PERSONAL_AFFINITY").group(1).equals(row.affinity),
                    "PHYSICAL_OMITTED_PERSONAL_AFFINITY");
            need(!row.activityRecords.contains(" f}")&&!row.activityRecords.contains(" isExiting"),
                    "PHYSICAL_OMITTED_PERSONAL_TRANSIENT_ACTIVITY");
            List<ProfileTargetForeground.Activity> records=ProfileTargetForeground.activities(new RecentRecord(row));
            need(!records.isEmpty(),"PHYSICAL_OMITTED_PERSONAL_ACTIVITY_MISSING");
            for(ProfileTargetForeground.Activity activity:records)
                need(componentPackage(activity.component).equals(personalPackage),"PHYSICAL_OMITTED_PERSONAL_ACTIVITY_PACKAGE");
            row.omittedPersonal=true;return false;
        }
        boolean background=row.display>1&&("10481:"+BACKGROUND_AFFINITY).equals(row.affinity)
                &&BACKGROUND_CONTROL.equals(row.base)&&BACKGROUND_CONTROL.equals(row.activity)&&"18800000".equals(row.flags);
        boolean personal=(row.display==0||row.display==1)&&("10481:"+CONTROLLER).equals(row.affinity)
                &&PERSONAL_MAIN.equals(row.base)&&PERSONAL_MAIN.equals(row.activity)
                &&(Long.parseLong(row.flags,16)&0x08000000L)==0;
        String main=background?BACKGROUND_CONTROL:PERSONAL_MAIN;
        need(kind==1&&row.user==0&&row.uid==10481&&row.root==row.task&&(background||personal),"PHYSICAL_OMITTED_VISIBLE_NON_HOME");
        Matcher activity=one("^    Activities=\\[ActivityRecord\\{([0-9a-f]+) u0 ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)\\}\\]$",
                body,"PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY");
        need(component(activity.group(2)).equals(main)&&n(activity.group(3))==row.task,
                "PHYSICAL_OMITTED_VISIBLE_CONTROLLER_ACTIVITY");
        return background;
    }
    /** New omitted personal records must cross-join the complete actual dumps
     * before a physical audit is returned. Recents-only readers retain raw
     * history data and gain no live, input, cleanup or absence capability. */
    private static void requireOmittedPersonalJoin(RecentCensus census,Hierarchy hierarchy,String windowRaw){
        Map<Integer,RecentRecord> rows=new LinkedHashMap<Integer,RecentRecord>();
        for(RecentRecord row:census.records.values())if(row.omittedPersonal){
            String[] task=hierarchy.tasks.get(row.task);
            need(task!=null&&row.token.equals(task[0])&&row.display==n(task[1])&&row.user==n(task[2])
                    &&row.root==row.task&&"-1".equals(task[3])&&row.affinity.equals(task[4])
                    &&(task[5].isEmpty()||component(task[5]).equals(row.base)),
                    "PHYSICAL_OMITTED_PERSONAL_TASK_JOIN");
            List<ProfileTargetForeground.Activity> expected=ProfileTargetForeground.activities(row);
            int count=0;
            for(Activity activity:hierarchy.activities.get(row.display))if(activity.task==row.task){
                // Recents enumerates bottom-to-top; Hist enumerates top-to-bottom.
                need(count<expected.size()&&expected.get(expected.size()-1-count).key().equals(activity.data()),
                        "PHYSICAL_OMITTED_PERSONAL_ACTIVITY_JOIN");count++;
            }
            need(count>0&&count==expected.size(),"PHYSICAL_OMITTED_PERSONAL_ACTIVITY_INCOMPLETE");
            rows.put(row.task,row);
        }
        if(rows.isEmpty())return;
        String text=checked(windowRaw,"WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)");
        List<Matcher> heads=matches("^  Display: mDisplayId=([0-9]+)\\b[^\\r\\n]*$",text);
        for(int i=0;i<heads.size();i++){
            int display=n(heads.get(i).group(1));if(display!=0&&display!=1)continue;
            String body=text.substring(heads.get(i).end(),i+1<heads.size()?heads.get(i+1).start():text.length());
            String focus=one("^  mCurrentFocus=([^\\r\\n]+)$",body,"PHYSICAL_WINDOW_FOCUS_MISSING").group(1);
            String app=one("^  mFocusedApp=([^\\r\\n]+)$",body,"PHYSICAL_FOCUSED_APP_MISSING").group(1);
            Matcher activity=Pattern.compile("^ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)\\}$").matcher(app);
            RecentRecord selected=activity.matches()?rows.get(n(activity.group(4))):null;
            if(selected!=null){
                String key=activity.group(1)+"|"+activity.group(2)+"|"+component(activity.group(3))+"|"+activity.group(4);
                int count=0;for(ProfileTargetForeground.Activity row:ProfileTargetForeground.activities(selected))if(row.key().equals(key))count++;
                need(selected.display==display&&count==1,"PHYSICAL_OMITTED_PERSONAL_FOCUSED_APP_JOIN");
            }
            Matcher window=Pattern.compile("^Window\\{[0-9a-f]+ u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)\\}$").matcher(focus);
            if(window.matches()){
                String name=component(window.group(2));
                boolean personalPackage=false;
                for(RecentRecord row:rows.values())if(componentPackage(row.base).equals(componentPackage(name)))
                    personalPackage=true;
                if(personalPackage){
                    need(n(window.group(1))==0&&selected!=null&&selected.display==display
                            &&component(activity.group(3)).equals(name),
                            "PHYSICAL_OMITTED_PERSONAL_FOCUSED_WINDOW_JOIN");
                }
            }
        }
    }
    private static RecentCensus recents(String raw,int targetUser){return recents(raw,targetUser,null);}
    private static RecentCensus recents(String raw,int targetUser,ProfileTaskPolicy.Recents.Observation parsed){
        return recents(raw,targetUser,parsed,null);
    }
    static RecentCensus inspectOwnedRecents(String raw,ProfileTaskPolicy.Recents.Observation parsed,OwnedPair owned){
        need(parsed!=null&&owned!=null,"PHYSICAL_OWNED_RECENT_PROOF_MISSING");
        return recents(raw,0,parsed,owned);
    }
    private static RecentCensus recents(String raw,int targetUser,ProfileTaskPolicy.Recents.Observation parsed,OwnedPair owned){
        return recents(raw,targetUser,parsed,owned,null);
    }
    static RecentCensus inspectRetainedRecents(String raw,ProfileTaskPolicy.Recents.Observation parsed,RetainedRecentIdentity retained){
        need(retained!=null,"PHYSICAL_RETAINED_RECENT_IDENTITY_MISSING");
        RecentCensus result=recents(raw,0,parsed,null,retained);retained.requireCensus(result);return result;
    }
    static RecentCensus inspectRetainedOwnedRecents(String raw,ProfileTaskPolicy.Recents.Observation parsed,
            OwnedPair owned,RetainedRecentIdentity retained){
        need(parsed!=null&&owned!=null&&retained!=null&&retained.preservesTargetHistory()
                &&owned.target.same(retained.target)&&owned.root.id==retained.root&&owned.leaf.id==retained.leaf
                &&owned.display==retained.display,"PHYSICAL_RETAINED_PRESERVED_OWNER_BINDING");
        RecentCensus result=recents(raw,0,parsed,owned,retained);
        retained.requireProtectedCensus(result,Long.MAX_VALUE);
        for(RecentRecord row:result.records.values())if(row.uid==retained.target.fullUid)
            need(row.task==owned.leaf.id||retained.preserved.contains(row.task),"PHYSICAL_RETAINED_UNEXPECTED_TARGET_ROW");
        return result;
    }
    static RecentCensus inspectCurrentDormantRecents(String raw,ProfileTaskPolicy.Recents.Observation parsed,PublicDormantRecentRead dormant){
        need(parsed!=null&&dormant!=null,"PHYSICAL_CURRENT_DORMANT_READ_MISSING");dormant.requireFresh();
        return recents(raw,0,parsed,dormant.pair,null,dormant);
    }
    static void requireCurrentOwnedRecent(RecentRecord row,OwnedPair owned){
        need(row!=null&&owned!=null,"PHYSICAL_CURRENT_OWNED_ROW_MISSING");
        owned.requireRow(row,row.rawBody,n(one("^    autoRemoveRecents=(?:true|false) isPersistable=(?:true|false) activityType=([0-9]+)$",
                row.rawBody,"PHYSICAL_OWNED_RECENT_TYPE").group(1)));
    }
    private static RecentCensus recents(String raw,int targetUser,ProfileTaskPolicy.Recents.Observation parsed,OwnedPair owned,RetainedRecentIdentity retained){
        return recents(raw,targetUser,parsed,owned,retained,null);
    }
    private static RecentCensus recents(String raw,int targetUser,ProfileTaskPolicy.Recents.Observation parsed,OwnedPair owned,RetainedRecentIdentity retained,PublicDormantRecentRead dormant){
        String text=checked(raw,"ACTIVITY MANAGER RECENT TASKS (dumpsys activity recents)");
        // The same complete membership proof remains mandatory. Only the exact
        // current synchronous read can carry it into the richer projection.
        try{if(parsed==null)ProfileTaskPolicy.Recents.parse(text);else parsed.claim(text);}
        catch(Exception e){throw new IllegalArgumentException("PHYSICAL_RECENTS_MEMBERSHIP_INVALID",e);}
        String a="  Recent tasks:\n",b="  Visible recent tasks (most recent first):\n";
        int begin=text.indexOf(a),end=text.indexOf(b);boolean omitted=end<0;
        need(begin>=0&&begin==text.lastIndexOf(a)&&(omitted||end>begin&&end==text.lastIndexOf(b)),"PHYSICAL_RECENTS_SECTIONS_INCOMPLETE");
        if(omitted)need(text.endsWith("\n")&&!Pattern.compile("(?i)visible recent|recenttaskinfo").matcher(text).find(),
                "PHYSICAL_OMITTED_VISIBLE_PARTIAL_SECTION");
        String pre=text.substring(0,begin),internal=text.substring(begin+a.length(),omitted?text.length():end),visible=omitted?"":text.substring(end+b.length());
        int omittedControllers=0;
        String[] lines=pre.split("\n");need(lines.length==5||lines.length==6,"PHYSICAL_RECENTS_PREAMBLE_INVALID");
        need(lines[1].matches("mRecentsUid=[0-9]+")&&lines[2].matches("mRecentsComponent=ComponentInfo\\{[^{}\\r\\n]+\\}")
                &&lines[3].matches("mFreezeTaskListReordering=(true|false)")&&lines[4].matches("mFreezeTaskListReorderingPendingTimeout=(true|false)"),"PHYSICAL_RECENTS_PREAMBLE_INVALID");
        Map<Integer,Recent> rows=new LinkedHashMap<Integer,Recent>();StringBuilder out=new StringBuilder();List<RecentFact> facts=new ArrayList<RecentFact>();
        for(int i=1;i<5;i++){append(out,lines[i]);facts.add(new RecentFact(-1,lines[i]));}
        List<Matcher> heads=matches("^  \\* Recent #([0-9]+): (Task\\{[^{}\\r\\n]+\\})$",internal);
        need(!heads.isEmpty()&&internal.substring(0,heads.get(0).start()).trim().isEmpty(),"PHYSICAL_INTERNAL_RECENTS_MISSING");
        for(int i=0;i<heads.size();i++){
            Matcher h=heads.get(i);need(n(h.group(1))==i,"PHYSICAL_RECENTS_INDICES_INCOMPLETE");
            String body=internal.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():internal.length());Recent r=label(h.group(2));r.rawBody=body;
            Matcher who=one("^    userId=([0-9]+) effectiveUid=([^ ]+) .*$",body,"PHYSICAL_RECENT_USER_MISSING");r.user=n(who.group(1));r.uid=uid(who.group(2));
            Matcher task=one("^    taskId=([0-9]+) rootTaskId=([0-9]+)$",body,"PHYSICAL_RECENT_ROOT_MISSING");
            need(n(task.group(1))==r.task&&r.uid/100000==r.user,"PHYSICAL_RECENT_IDENTITY_DISAGREES");r.root=n(task.group(2));
            r.activityRecords=one("^    Activities=(\\[[^\\r\\n]*\\])$",body,"PHYSICAL_RECENT_ACTIVITIES_MISSING").group(1);
            String activity=one("^    mActivityComponent=([^\\r\\n]+)$",body,"PHYSICAL_RECENT_COMPONENT_MISSING").group(1);
            r.activity="null".equals(activity)?"null":component(activity);
            r.display=n(one("^    lastDisplayId=(-?[0-9]+)[ \\t\\r\\n]*\\z",body,"PHYSICAL_RECENT_DISPLAY_MISSING").group(1));
            String[] in=intent(one("^    intent=(\\{[^\\r\\n]*\\}|null)$",body,"PHYSICAL_RECENT_INTENT_MISSING").group(1));r.base=in[0];r.flags=in[1];
            if(omitted&&omittedVisibleRow(r,body,owned,retained,dormant))need(++omittedControllers==1,"PHYSICAL_OMITTED_VISIBLE_MULTIPLE_CONTROLLERS");
            need(rows.put(r.task,r)==null,"PHYSICAL_RECENT_DUPLICATE");if(targetUser==0||r.user!=targetUser){
                String fact="internal|"+r.data();append(out,fact);facts.add(new RecentFact(r.task,fact));}
        }
        Set<Integer> seen=new HashSet<Integer>();heads=omitted?Collections.<Matcher>emptyList():visibleRecentHeaders(visible);
        need(omitted||!heads.isEmpty()&&visible.substring(0,heads.get(0).start()).trim().isEmpty(),"PHYSICAL_VISIBLE_RECENTS_MISSING");
        for(int i=0;i<heads.size();i++){
            Matcher h=heads.get(i);need(n(h.group(1))==i,"PHYSICAL_VISIBLE_INDICES_INCOMPLETE");
            String body=visible.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():visible.length());
            Matcher identity=one("^    id=([0-9]+) userId=([0-9]+) hasTask=(true|false) lastActiveTime=[0-9]+$",body,"PHYSICAL_VISIBLE_IDENTITY_MISSING");
            int id=n(identity.group(1)),user=n(identity.group(2));Recent r=rows.get(id);need(r!=null&&seen.add(id)&&r.user==user,"PHYSICAL_VISIBLE_INTERNAL_MISMATCH");r.visible=true;r.hasTask="true".equals(identity.group(3));
            int display=n(one("^    lastDisplayId=(-?[0-9]+)[ \\t\\r\\n]*\\z",body,"PHYSICAL_VISIBLE_DISPLAY_MISSING").group(1));
            String excluded=one("^    isExcluded=(true|false) [^\\r\\n]*$",body,"PHYSICAL_VISIBLE_EXCLUSION_MISSING").group(1);
            String[] in=intent(one("^    baseIntent=(Intent \\{[^\\r\\n]*\\}|null)$",body,"PHYSICAL_VISIBLE_INTENT_MISSING").group(1));
            need(display==r.display&&in[0].equals(r.base)&&in[1].equals(r.flags),"PHYSICAL_VISIBLE_INTERNAL_MISMATCH");
            if(targetUser==0||user!=targetUser){String fact="visible|"+id+"|"+user+"|"+identity.group(3)+"|"+excluded+"|"+display+"|"+in[0]+"|"+in[1];
                append(out,fact);facts.add(new RecentFact(id,fact));}
        }
        Map<Integer,String> hiddenLabels=new LinkedHashMap<Integer,String>();
        if(lines.length==6){
            Matcher m=one("^mHiddenTasks=(\\[.*\\])$",lines[5],"PHYSICAL_HIDDEN_LIST_INVALID");String value=m.group(1);
            List<Matcher> hidden=matches("Task\\{[^{}\\r\\n]+\\}",value);String residual=value.replaceAll("Task\\{[^{}\\r\\n]+\\}","");
            need(residual.matches("\\[(?:, )*\\]"),"PHYSICAL_HIDDEN_LIST_INCOMPLETE");seen.clear();
            Set<String> tokens=new HashSet<String>();
            for(Matcher h:hidden){Recent item=label(h.group());Recent r=rows.get(item.task);
                need(seen.add(item.task)&&tokens.add(item.token),"PHYSICAL_HIDDEN_IDENTITY_DUPLICATE");
                if(r!=null)need(item.token.equals(r.token)&&item.affinity.equals(r.affinity),"PHYSICAL_HIDDEN_IDENTITY_MISMATCH");
                // AOSP mHiddenTasks may retain references absent from mTasks. Preserve the
                // complete observed label and sequence for every user, including unknown
                // ownership. No user, child count, task death or action authority is inferred.
                append(out,"hidden|"+h.group());facts.add(new RecentFact(item.task,"hidden|"+h.group()));
                hiddenLabels.put(item.task,h.group());
            }
        }
        return new RecentCensus(out.toString(),rows,hiddenLabels,facts,text);
    }
    /** Business recovery reads never mutate tasks or windows. Main-screen
     * presentation may change between independent dumps; each complete dump still
     * rejects target-profile/controller escape. Compare typed physical device
     * facts, not unrelated activity/focus/IME or recent-list presentation. */
    public static Map<Integer,String> captureBusinessRecovery(String activityRaw,String windowRaw,String recentRaw,
            Map<Integer,DisplayFacts> displays,ProfileTarget target)throws Exception{
        return captureBusinessRecovery(activityRaw,windowRaw,recentRaw,displays,target,null);
    }
    static Map<Integer,String> captureBusinessRecovery(String activityRaw,String windowRaw,String recentRaw,
            Map<Integer,DisplayFacts> displays,ProfileTarget target,RetainedLiveRecovery.Scope retained)throws Exception{
        if(retained!=null)retained.requireTarget(target);
        need(target!=null&&target.profile.userId==10&&displays!=null&&displays.size()==2
                &&displays.containsKey(0)&&displays.containsKey(1)&&displays.get(0).id==0&&displays.get(1).id==1
                &&!displays.get(0).uniqueId.equals(displays.get(1).uniqueId),"PHYSICAL_DISPLAY_CENSUS_INCOMPLETE");
        RecentCensus census=retained==null?recents(recentRaw,0):inspectRetainedRecents(recentRaw,null,retained.recent);
        PersonalMain personal=new PersonalMain(census);
        census=ProfileTaskFragments.resolve(census,activityRaw);
        SelectedPhysical selected=new SelectedPhysical(target,census);
        Hierarchy hierarchy=activities(activityRaw,target.profile.userId,null,personal,selected);
        businessRecoveryWindows(windowRaw,displays,target.profile.userId,personal,selected);
        requireOmittedPersonalJoin(census,hierarchy,windowRaw);
        if(retained!=null&&retained.recent.preservesTargetHistory())retained.recent.preserved.requireNoAttached(hierarchy.tasks.keySet());
        Map<Integer,String> result=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){
            StringBuilder raw=new StringBuilder();append(raw,BUSINESS_RECOVERY_SCHEMA);
            append(raw,displays.get(id).data());result.put(id,ProfileIdentity.sha(raw.toString().getBytes(StandardCharsets.UTF_8)));
        }
        return Collections.unmodifiableMap(result);
    }
    /** Same-read bootstrap recovery audit. The supplied typed read has already
     * claimed the full recents carrier; this path never claims or parses it again. */
    static Map<Integer,String> captureBootstrapRecovery(String activityRaw,String windowRaw,String recentRaw,
            Map<Integer,DisplayFacts> displays,ProfileTarget target,PublicProfileRecentHistory.RecoveryRead read,long now)throws Exception{
        need(read!=null&&target!=null&&target.profile.userId==10&&displays!=null&&displays.size()==2
                &&displays.containsKey(0)&&displays.containsKey(1)&&displays.get(0).id==0&&displays.get(1).id==1
                &&!displays.get(0).uniqueId.equals(displays.get(1).uniqueId),"PHYSICAL_DISPLAY_CENSUS_INCOMPLETE");
        RecentCensus census=read.physicalCensus(activityRaw,recentRaw,target,now);PersonalMain personal=new PersonalMain(census);
        census=ProfileTaskFragments.resolve(census,activityRaw);
        SelectedPhysical selected=new SelectedPhysical(target,census);
        Hierarchy hierarchy=activities(activityRaw,target.profile.userId,null,personal,selected);
        businessRecoveryWindows(windowRaw,displays,target.profile.userId,personal,selected);
        requireOmittedPersonalJoin(census,hierarchy,windowRaw);
        Map<Integer,String> result=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){
            StringBuilder raw=new StringBuilder();append(raw,BUSINESS_RECOVERY_SCHEMA);
            append(raw,displays.get(id).data());result.put(id,ProfileIdentity.sha(raw.toString().getBytes(StandardCharsets.UTF_8)));
        }
        return Collections.unmodifiableMap(result);
    }
    private static void businessRecoveryWindows(String raw,Map<Integer,DisplayFacts> displays,int targetUser,PersonalMain personal,SelectedPhysical selected){
        String text=checked(raw,"WINDOW MANAGER DISPLAY CONTENTS (dumpsys window displays)");
        List<Matcher> heads=matches("^  Display: mDisplayId=([0-9]+)\\b[^\\r\\n]*$",text);Set<Integer> seen=new HashSet<Integer>();
        Set<Integer> physical=new HashSet<Integer>();
        for(int i=0;i<heads.size();i++){
            Matcher h=heads.get(i);int display=n(h.group(1));need(seen.add(display),"PHYSICAL_WINDOW_DISPLAY_DUPLICATE");
            if(display!=0&&display!=1)continue;
            need(displays.containsKey(display),"PHYSICAL_DISPLAY_CENSUS_INCOMPLETE");physical.add(display);
            String body=text.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():text.length());
            String focus=one("^  mCurrentFocus=([^\\r\\n]+)$",body,"PHYSICAL_WINDOW_FOCUS_MISSING").group(1);
            String app=one("^  mFocusedApp=([^\\r\\n]+)$",body,"PHYSICAL_FOCUSED_APP_MISSING").group(1);
            if(!"null".equals(focus)){
                Matcher w=one("^Window\\{([0-9a-f]+) u([0-9]+) ([^{}\\r\\n]+)\\}$",focus,"PHYSICAL_FOCUS_INVALID");
                need((n(w.group(2))!=targetUser||selected.window(display,n(w.group(2)),w.group(3)))
                        &&(n(w.group(2))!=0||!w.group(3).contains(CONTROLLER+"/")
                        ||personal.window(display,n(w.group(2)),component(w.group(3)))),"PHYSICAL_BACKGROUND_FOCUS_ESCAPED");
            }
            if(!"null".equals(app)){
                Matcher a=one("^ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}$",
                        app,"PHYSICAL_FOCUSED_ACTIVITY_INVALID");
                need((n(a.group(2))!=targetUser||selected.app(display,a.group(1),n(a.group(2)),a.group(3),n(a.group(4))))
                        &&(n(a.group(2))!=0||!component(a.group(3)).startsWith(CONTROLLER+"/")
                        ||personal.app(display,a.group(1),n(a.group(2)),component(a.group(3)),n(a.group(4)))),"PHYSICAL_BACKGROUND_ACTIVITY_ESCAPED");
            }
            for(String key:Arrays.asList("mInputMethodWindow","mImeInputTarget","mImeLayeringTarget","mImeControlTarget")){
                String value=optional("^  "+key+"=([^\\r\\n]+)$",body);
                need((!Pattern.compile("(?:^|[ {])u"+targetUser+"(?:[ }]|$)").matcher(value).find()||selected.ime(display,value))
                        &&(!value.contains(CONTROLLER+"/")||foreignControllerWindow(value,targetUser)
                        ||selected.ime(display,value)
                        ||personal.ime(display,value)),"PHYSICAL_BACKGROUND_IME_ESCAPED");
            }
        }
        need(physical.size()==2,"PHYSICAL_BOTH_FOCI_REQUIRED");
    }
    private static boolean foreignControllerWindow(String value,int targetUser){
        Matcher row=Pattern.compile("^(?:Window|ActivityRecord)\\{[0-9a-f]+ u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)(?: t[0-9]+)?\\}$").matcher(value);
        return row.matches()&&n(row.group(1))>0&&n(row.group(1))!=targetUser
                &&component(row.group(2)).startsWith(CONTROLLER+"/");
    }
    /** The ordinary physical parser stays strict. Only the current broker owner
     * may supply this in-memory validated pair for a single initialization read. */
    static Map<Integer,String> captureOwnedInitialization(String activities,String windows,String recent,
            Map<Integer,DisplayFacts> displays,ProfileTarget target,PublicPermissionControllerUi.Bound controller,
            OwnedPair owned)throws Exception{
        need(owned!=null&&target!=null&&owned.target.same(target)&&owned.display>1,
                "PHYSICAL_INITIALIZATION_OWNED_PROOF_REQUIRED");
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(recent)){
            RecentCensus census=inspectOwnedRecents(recent,parsed,owned);
            Map<Integer,String> result=controller==null?capture(activities,windows,recent,displays,target.profile.userId,target,census)
                    :captureControllerInitialization(activities,windows,recent,displays,target.profile.userId,controller,target,census);
            // Foreign/unknown structure anywhere in the complete physical input
            // refuses above. No partial census escapes when this row differed.
            if(owned.hasRejectedGlobalRead()||!owned.rejectedChainFacts.isEmpty())
                throw new OwnedRecentChainReadChanged(owned,activities,windows,recent);
            return result;
        }
    }
    /** Current normal public read: complete current census, old dormant history,
     * and the original physical hierarchy/window joins share one bounded read. */
    static Map<Integer,String> captureCurrentHistory(String activities,String windows,String recent,
            Map<Integer,DisplayFacts> displays,ProfileTarget target,PublicPermissionControllerUi.Bound controller,
            PublicDormantRecentRead current)throws Exception{
        need(current!=null&&target!=null&&current.target.same(target),"PHYSICAL_CURRENT_HISTORY_READ_REQUIRED");
        RecentCensus census=current.claim(recent,target,current.live);
        // Reuse the complete original parsing logic for the same bytes, then
        // explicitly reject any old dormant ID attached in the actual dump.
        census=ProfileTaskFragments.resolve(census,activities);
        PersonalMain personal=new PersonalMain(census);SelectedPhysical selected=new SelectedPhysical(target,census);
        Hierarchy hierarchy=activities(activities,target.profile.userId,controller,personal,selected);
        current.requirePhysicalHistoryAbsent(hierarchy.tasks.keySet());
        Map<Integer,String> result=controller==null?capture(activities,windows,recent,displays,target.profile.userId,target,census)
                :captureControllerInitialization(activities,windows,recent,displays,target.profile.userId,controller,target,census);
        OwnedPair pair=current.pair;
        if(pair!=null&&(pair.hasRejectedGlobalRead()||!pair.rejectedChainFacts.isEmpty()))
            throw new OwnedRecentChainReadChanged(pair,activities,windows,recent);
        current.requireFresh();return result;
    }
    /** Same-read retained cleanup projection. The complete original physical
     * hierarchy/window/parser guards still run. Only the currently proved live
     * leaf is excluded from the comparison, after its full row has been joined;
     * every unrelated row and hidden label stays in the projection. */
    static Map<Integer,String> captureRetainedCleanup(String activityRaw,String windowRaw,Map<Integer,DisplayFacts> displays,
            ProfileTarget target,ProfileOwnedTask.RetainedPhysicalRead read,long now)throws Exception{
        need(read!=null&&target!=null&&target.profile.userId==10&&displays!=null&&displays.size()==2
                &&displays.containsKey(0)&&displays.containsKey(1)&&displays.get(0).id==0&&displays.get(1).id==1
                &&!displays.get(0).uniqueId.equals(displays.get(1).uniqueId),"PHYSICAL_DISPLAY_CENSUS_INCOMPLETE");
        String recentRaw=read.raw(target,now);OwnedPair owned=read.claim(target,now);
        RetainedRecentIdentity retained=read.protectedRecent(target,now);
        RecentCensus census;
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(recentRaw)){
            census=owned!=null&&retained!=null&&retained.preservesTargetHistory()?inspectRetainedOwnedRecents(recentRaw,parsed,owned,retained)
                    :owned!=null?inspectOwnedRecents(recentRaw,parsed,owned):retained!=null?
                    inspectRetainedRecents(recentRaw,parsed,retained):inspectRecents(recentRaw,parsed);
        }
        String projection=census.projection;
        if(owned!=null){
            need(owned.target.same(target)&&owned.display>1&&!owned.initializationChainProbe
                    &&!owned.hasRejectedGlobalRead()&&owned.rejectedChainFacts.isEmpty(),"PHYSICAL_RETAINED_OWNED_PAIR_REQUIRED");
            RecentRecord leaf=census.records.get(owned.leaf.id);
            if(leaf!=null){
                int kind=n(one("^    autoRemoveRecents=(?:true|false) isPersistable=(?:true|false) activityType=([0-9]+)$",
                        leaf.rawBody,"PHYSICAL_OMITTED_VISIBLE_TYPE").group(1));
                owned.requireRow(leaf,leaf.rawBody,kind);
            }else need(!census.allIds.contains(owned.leaf.id),"PHYSICAL_RETAINED_UNRESOLVED_HIDDEN_LEAF");
            projection=census.historyExcept(Collections.singleton(owned.leaf.id));
        }
        census=ProfileTaskFragments.resolve(census,activityRaw);
        PersonalMain personal=new PersonalMain(census);SelectedPhysical selected=new SelectedPhysical(target,census);
        Hierarchy hierarchy=activities(activityRaw,target.profile.userId,null,personal,selected);
        Map<Integer,String> focused=windows(windowRaw,hierarchy,displays,target.profile.userId,null,personal,selected);
        requireOmittedPersonalJoin(census,hierarchy,windowRaw);
        if(retained!=null&&retained.preservesTargetHistory())retained.preserved.requireNoAttached(hierarchy.tasks.keySet());
        Map<Integer,String> result=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){StringBuilder raw=new StringBuilder();append(raw,SCHEMA);append(raw,displays.get(id).data());
            append(raw,hierarchy.rows.get(id).toString());append(raw,focused.get(id));append(raw,projection);
            result.put(id,ProfileIdentity.sha(raw.toString().getBytes(StandardCharsets.UTF_8)));}
        return Collections.unmodifiableMap(result);
    }
    public static Map<Integer,String> capture(String activities,String windows,String recents,Map<Integer,DisplayFacts> displays,int targetUser){
        return capture(activities,windows,recents,displays,targetUser,null);
    }
    public static Map<Integer,String> capture(String activities,String windows,String recents,Map<Integer,DisplayFacts> displays,ProfileTarget target){
        need(target!=null&&target.profile.userId==10,"PHYSICAL_TARGET_SCOPE_REQUIRED");
        return capture(activities,windows,recents,displays,target.profile.userId,target);
    }
    private static Map<Integer,String> capture(String activities,String windows,String recents,Map<Integer,DisplayFacts> displays,int targetUser,ProfileTarget target){
        return capture(activities,windows,recents,displays,targetUser,target,null);
    }
    private static Map<Integer,String> capture(String activities,String windows,String recents,Map<Integer,DisplayFacts> displays,
            int targetUser,ProfileTarget target,RecentCensus reviewed){
        need(targetUser>=0&&displays!=null&&displays.size()==2&&displays.containsKey(0)&&displays.containsKey(1)
                &&displays.get(0).id==0&&displays.get(1).id==1&&!displays.get(0).uniqueId.equals(displays.get(1).uniqueId),"PHYSICAL_DISPLAY_CENSUS_INCOMPLETE");
        RecentCensus census=reviewed==null?recents(recents,target==null?targetUser:0):reviewed;PersonalMain personal=new PersonalMain(census);
        census=ProfileTaskFragments.resolve(census,activities);
        SelectedPhysical selected=target==null?null:new SelectedPhysical(target,census);
        Hierarchy hierarchy=activities(activities,targetUser,null,personal,selected);Map<Integer,String> focused=windows(windows,hierarchy,displays,targetUser,null,personal,selected);
        requireOmittedPersonalJoin(census,hierarchy,windows);
        String recent=census.projection;Map<Integer,String> result=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){StringBuilder raw=new StringBuilder();append(raw,SCHEMA);append(raw,displays.get(id).data());
            append(raw,hierarchy.rows.get(id).toString());append(raw,focused.get(id));append(raw,recent);
            result.put(id,ProfileIdentity.sha(raw.toString().getBytes(StandardCharsets.UTF_8)));}
        return Collections.unmodifiableMap(result);
    }
    /** Permission initialization only: the exact actual Start-button owner stays
     * in the projection. This never suppresses an owned/background task or
     * changes strict capture(), which remains the recovery/diagnostic entry. */
    static Map<Integer,String> captureControllerInitialization(String activities,String windows,String recents,
            Map<Integer,DisplayFacts> displays,int targetUser,PublicPermissionControllerUi.Bound controller){
        return captureControllerInitialization(activities,windows,recents,displays,targetUser,controller,null);
    }
    static Map<Integer,String> captureControllerInitialization(String activities,String windows,String recents,
            Map<Integer,DisplayFacts> displays,ProfileTarget target,PublicPermissionControllerUi.Bound controller){
        need(target!=null&&target.profile.userId==10,"PHYSICAL_TARGET_SCOPE_REQUIRED");
        return captureControllerInitialization(activities,windows,recents,displays,target.profile.userId,controller,target);
    }
    private static Map<Integer,String> captureControllerInitialization(String activities,String windows,String recents,
            Map<Integer,DisplayFacts> displays,int targetUser,PublicPermissionControllerUi.Bound controller,ProfileTarget target){
        return captureControllerInitialization(activities,windows,recents,displays,targetUser,controller,target,null);
    }
    private static Map<Integer,String> captureControllerInitialization(String activities,String windows,String recents,
            Map<Integer,DisplayFacts> displays,int targetUser,PublicPermissionControllerUi.Bound controller,ProfileTarget target,RecentCensus reviewed){
        need(targetUser==10&&controller!=null&&displays!=null&&displays.size()==2&&displays.containsKey(0)&&displays.containsKey(1)
                &&displays.get(0).id==0&&displays.get(1).id==1&&!displays.get(0).uniqueId.equals(displays.get(1).uniqueId),
                "CONTROLLER_UI_PHYSICAL_CENSUS_INVALID");
        controller.requireValid();Map<String,Object> owner=controller.evidence();
        RecentCensus recentCensus=reviewed==null?recents(recents,target==null?targetUser:0):reviewed;PersonalMain personal=new PersonalMain(recentCensus);
        recentCensus=ProfileTaskFragments.resolve(recentCensus,activities);
        SelectedPhysical selected=target==null?null:new SelectedPhysical(target,recentCensus);
        Hierarchy hierarchy=activities(activities,targetUser,controller,personal,selected);
        int matches=0;for(Activity row:hierarchy.activities.get(controller.display()))
            if(controller.activityRow(controller.display(),row.task,row.user,row.component))matches++;
        need(matches==1,"CONTROLLER_UI_ACTIVITY_NOT_UNIQUE");
        Map<Integer,String> focused=windows(windows,hierarchy,displays,targetUser,controller,personal,selected);
        requireOmittedPersonalJoin(recentCensus,hierarchy,windows);
        RecentRecord source=recentCensus.records.get(controller.task());
        need(source!=null&&source.user==0&&source.uid==controller.uid()&&source.display==controller.display()
                &&source.root==controller.rootTask()&&PublicPermissionControllerUi.COMPONENT.equals(source.base)
                &&PublicPermissionControllerUi.COMPONENT.equals(source.activity),"CONTROLLER_UI_RECENT_IDENTITY_DISAGREES");
        String recent=recentCensus.projection;Map<Integer,String> result=new LinkedHashMap<Integer,String>();
        for(int id:new int[]{0,1}){StringBuilder raw=new StringBuilder();append(raw,"hepta.permission-controller-physical-audit.v1");
            append(raw,(String)owner.get("scope_sha256"));append(raw,(String)owner.get("locator_sha256"));append(raw,displays.get(id).data());
            append(raw,hierarchy.rows.get(id).toString());append(raw,focused.get(id));append(raw,recent);
            result.put(id,ProfileIdentity.sha(raw.toString().getBytes(StandardCharsets.UTF_8)));}
        return Collections.unmodifiableMap(result);
    }
}
