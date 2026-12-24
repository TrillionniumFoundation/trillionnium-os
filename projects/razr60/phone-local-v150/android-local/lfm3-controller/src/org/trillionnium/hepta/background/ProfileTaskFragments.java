package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Complete read-only TaskFragment identity. A fragment is a container, never
 * an invented ActivityRecord or a task/input/removal capability. Only the
 * observed direct, same-app, one-Activity shape is supported. */
final class ProfileTaskFragments {
    private static final int MAX=2*1024*1024;
    private static final String END="\nActivityTaskSupervisor state:\n";
    private static final Pattern RECENT=Pattern.compile("TaskFragment\\{([0-9a-f]+) mode=(fullscreen)\\}");
    private ProfileTaskFragments(){}
    private static void need(boolean value,String code){if(!value)throw new IllegalArgumentException(code);}
    private static int n(String value){try{return Integer.parseInt(value);}catch(NumberFormatException e){throw new IllegalArgumentException("FRAGMENT_INTEGER",e);}}
    private static Matcher one(String regex,String text,String code){
        Matcher scan=Pattern.compile(regex,Pattern.MULTILINE).matcher(text);
        need(scan.find(),code);int begin=scan.start(),end=scan.end();need(!scan.find(),code);
        scan.reset();need(scan.find()&&scan.start()==begin&&scan.end()==end,code);return scan;
    }
    private static String optional(String regex,String text){
        Matcher scan=Pattern.compile(regex).matcher(text);if(!scan.find())return "";
        String value=scan.group(1);need(!scan.find(),"FRAGMENT_DUPLICATE_FIELD");return value;
    }
    private static int uid(String value){
        if(value.matches("0|[1-9][0-9]*"))return n(value);
        Matcher m=Pattern.compile("u(0|[1-9][0-9]*)a(0|[1-9][0-9]*)").matcher(value);
        need(m.matches(),"FRAGMENT_PROCESS_UID");long result=100000L*n(m.group(1))+10000L+n(m.group(2));
        need(n(m.group(2))<80000&&result<=Integer.MAX_VALUE,"FRAGMENT_PROCESS_UID");return (int)result;
    }
    private static final class Task {
        int id,display,user,level,size,parent;
        String token,affinity,mode;
        final List<Fragment> fragments=new ArrayList<Fragment>();
        final List<Integer> children=new ArrayList<Integer>();
        final List<String> direct=new ArrayList<String>();
    }
    static final class Fragment {
        final Task task;
        final String header,token,mode,process,packageName;
        final int organizerUid,level;
        private final List<ObservedActivity> observed=new ArrayList<ObservedActivity>();
        Fragment(Task task,String header,String token,String mode,int uid,String process,int level){
            this.task=task;this.header=header;this.token=token;this.mode=mode;organizerUid=uid;
            this.process=process;packageName=process.split(":",2)[0];this.level=level;
        }
        boolean parent(int display,int task,int user){return this.task.display==display&&this.task.id==task&&this.task.user==user;}
        String data(){return token+"|"+mode+"|"+organizerUid+"|"+process+"|"+task.id+"|"+task.token;}
    }
    private static final class Container {
        final Task task;final Fragment fragment;final int level;
        Container(Task task,Fragment fragment,int level){this.task=task;this.fragment=fragment;this.level=level;}
    }
    private static final class ObservedActivity {
        final ProfileTargetForeground.Activity value;final int ordinal,level;final Fragment fragment;
        final StringBuilder body=new StringBuilder();boolean root;int pid;String process;
        ObservedActivity(ProfileTargetForeground.Activity value,int ordinal,int level,Fragment fragment){
            this.value=value;this.ordinal=ordinal;this.level=level;this.fragment=fragment;
        }
    }
    static final class Census {
        final String rawSha256;
        final Map<String,Fragment> byHeader;
        private final Map<Integer,Task> tasks;
        Census(String raw,Map<String,Fragment> headers,Map<Integer,Task> tasks){
            rawSha256=ProfileIdentity.sha(raw);byHeader=Collections.unmodifiableMap(new LinkedHashMap<String,Fragment>(headers));
            this.tasks=Collections.unmodifiableMap(new LinkedHashMap<Integer,Task>(tasks));
        }
    }
    /** Bound to the untouched RecentRecord bytes and the complete live tree. */
    static final class Proof {
        private final String identity,body,children;
        final String activitiesSha256;
        private final List<ProfileTargetForeground.Activity> activities;
        private Proof(PublicOwnGroupPhysicalFence.RecentRecord row,String sha,List<ProfileTargetForeground.Activity> activities){
            identity=row.identity;body=row.rawBody;children=row.activityRecords;activitiesSha256=sha;
            this.activities=Collections.unmodifiableList(new ArrayList<ProfileTargetForeground.Activity>(activities));
        }
        List<ProfileTargetForeground.Activity> activities(PublicOwnGroupPhysicalFence.RecentRecord row){
            need(row!=null&&identity.equals(row.identity)&&body.equals(row.rawBody)&&children.equals(row.activityRecords),
                    "FRAGMENT_RECENT_PROOF_REBOUND");return activities;
        }
    }
    /** Full data for replay by the authenticated enclosing receipt. The clock
     * interval is recorded, never an input/task/cleanup capability. */
    static final class Read {
        final String raw,encoded,recentsSha256,targetSha256;final int user,uid;
        final long started,finished,deadline;
        private Read(String raw,String encoded,String recent,ProfileTarget target,long started,long finished,long deadline){
            need(raw!=null&&raw.getBytes(StandardCharsets.UTF_8).length>0&&raw.getBytes(StandardCharsets.UTF_8).length<=MAX
                    &&target!=null&&target.profile.userId==10&&target.profile.parentUserId==0
                    &&ProfileIdentity.hash(recent)&&started>=0&&finished>=started
                    &&finished-started<1500&&finished<deadline,"FRAGMENT_READ_CONTEXT");
            this.raw=raw;this.encoded=encoded;recentsSha256=recent;targetSha256=target.sha256;user=target.profile.userId;uid=target.fullUid;
            this.started=started;this.finished=finished;this.deadline=deadline;
        }
        Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.public-profile-task-fragment-read.v1");
            out.put("target_sha256",targetSha256);out.put("target_user_id",user);out.put("target_full_uid",uid);
            out.put("recents_sha256",recentsSha256);out.put("codec","zlib-deflate-base64.v1");out.put("raw_deflate_base64",encoded);
            out.put("raw_bytes",raw.getBytes(StandardCharsets.UTF_8).length);out.put("raw_sha256",ProfileIdentity.sha(raw));
            out.put("read_started_elapsed_ms",started);out.put("read_finished_elapsed_ms",finished);
            out.put("operation_deadline_elapsed_ms",deadline);out.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(out);
        }
        void require(PublicOwnGroupPhysicalFence.RecentCensus census,ProfileTarget target){
            need(census!=null&&target!=null&&recentsSha256.equals(census.rawSha256)&&targetSha256.equals(target.sha256)
                    &&user==target.profile.userId&&uid==target.fullUid,"FRAGMENT_READ_REBOUND");
        }
    }
    static PublicOwnGroupPhysicalFence.RecentCensus resolveCurrent(PublicOwnGroupPhysicalFence.RecentCensus recent,
            String raw,ProfileTarget target,long started,long deadline,java.util.function.LongSupplier clock){
        need(clock!=null,"FRAGMENT_READ_CLOCK");
        PublicOwnGroupPhysicalFence.RecentCensus resolved=resolve(recent,raw);
        Read read=new Read(raw,encode(raw),recent.rawSha256,target,started,clock.getAsLong(),deadline);
        read.require(resolved,target);return resolved.withFragmentRead(read);
    }
    static Read recorded(String encoded,String recent,ProfileTarget target,long started,long finished,long deadline){
        return new Read(decode(encoded),encoded,recent,target,started,finished,deadline);
    }
    /** Lossless transport only. Preserve the received compressed bytes; replay
     * checks decoded raw bytes/SHA and the entire identity tree, not a particular
     * zlib encoder's output. The existing 64KiB checker output limit is unchanged. */
    static String encode(String raw){
        byte[] input=raw.getBytes(StandardCharsets.UTF_8);
        need(input.length>0&&input.length<=MAX,"FRAGMENT_COMPRESSED_RAW_BOUND");
        java.util.zip.Deflater worker=new java.util.zip.Deflater(9);
        try{
            worker.setInput(input);worker.finish();java.io.ByteArrayOutputStream output=new java.io.ByteArrayOutputStream();
            byte[] block=new byte[4096];
            while(!worker.finished()){
                int count=worker.deflate(block);need(count>0||worker.finished(),"FRAGMENT_COMPRESSED_ENCODE");
                need(output.size()+count<=49152,"FRAGMENT_COMPRESSED_ENCODE_BOUND");output.write(block,0,count);
            }
            need(worker.getTotalIn()==input.length,"FRAGMENT_COMPRESSED_ENCODE");
            return java.util.Base64.getEncoder().encodeToString(output.toByteArray());
        }finally{worker.end();}
    }
    static String decode(String encoded){
        need(encoded!=null&&!encoded.isEmpty()&&encoded.length()<=65536,"FRAGMENT_COMPRESSED_INPUT_BOUND");
        final byte[] input;
        try{input=java.util.Base64.getDecoder().decode(encoded);}
        catch(IllegalArgumentException error){throw new IllegalArgumentException("FRAGMENT_COMPRESSED_BASE64",error);}
        need(input.length>0&&input.length<=49152&&java.util.Base64.getEncoder().encodeToString(input).equals(encoded),
                "FRAGMENT_COMPRESSED_BASE64");
        java.util.zip.Inflater worker=new java.util.zip.Inflater();
        try{
            worker.setInput(input);java.io.ByteArrayOutputStream output=new java.io.ByteArrayOutputStream();byte[] block=new byte[4096];
            while(!worker.finished()){
                need(!worker.needsDictionary(),"FRAGMENT_COMPRESSED_DICTIONARY");
                int count=worker.inflate(block);need(!worker.needsDictionary(),"FRAGMENT_COMPRESSED_DICTIONARY");
                need(output.size()+count<=MAX,"FRAGMENT_COMPRESSED_RAW_BOUND");output.write(block,0,count);
                need(count>0||worker.finished(),worker.needsInput()?"FRAGMENT_COMPRESSED_EOF":"FRAGMENT_COMPRESSED_STALLED");
            }
            need(worker.finished()&&!worker.needsDictionary()&&worker.getRemaining()==0&&output.size()>0,
                    "FRAGMENT_COMPRESSED_TRAILING");
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(output.toByteArray())).toString();
        }catch(java.util.zip.DataFormatException|java.nio.charset.CharacterCodingException invalid){
            throw new IllegalArgumentException("FRAGMENT_COMPRESSED_DATA",invalid);
        }finally{worker.end();}
    }
    static PublicOwnGroupPhysicalFence.RecentCensus replay(PublicOwnGroupPhysicalFence.RecentCensus recent,Read read,ProfileTarget target){
        need(read!=null&&required(recent),"FRAGMENT_RECORDED_INPUT_REQUIRED");read.require(recent,target);
        return resolve(recent,read.raw).withFragmentRead(read);
    }
    static boolean required(PublicOwnGroupPhysicalFence.RecentCensus census){
        need(census!=null,"FRAGMENT_RECENT_CENSUS_REQUIRED");
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())
            if(row.activityRecords!=null&&row.activityRecords.contains("TaskFragment"))return true;
        return false;
    }
    static PublicOwnGroupPhysicalFence.RecentCensus resolve(PublicOwnGroupPhysicalFence.RecentCensus recent,String raw){
        if(!required(recent))return recent;
        Census live=parse(raw);Map<Integer,Proof> proofs=new LinkedHashMap<Integer,Proof>();
        for(PublicOwnGroupPhysicalFence.RecentRecord row:recent.records.values()){
            if(row.activityRecords==null||!row.activityRecords.contains("TaskFragment"))continue;
            String value=row.activityRecords;
            need(value.startsWith("[")&&value.endsWith("]"),"FRAGMENT_RECENT_LIST");
            String body=value.substring(1,value.length()-1);Matcher scan=RECENT.matcher(body);int at=0;
            List<String> tokens=new ArrayList<String>();Set<String> unique=new HashSet<String>();
            while(scan.find()){
                need(scan.start()==at&&tokens.size()<ProfileTaskPolicy.MAX_LEAVES&&unique.add(scan.group(1)),"FRAGMENT_RECENT_LIST");
                tokens.add(scan.group(1));at=scan.end();
                if(at<body.length()){need(body.startsWith(", ",at)&&at+2<body.length(),"FRAGMENT_RECENT_LIST");at+=2;}
            }
            need(!tokens.isEmpty()&&at==body.length(),"FRAGMENT_RECENT_LIST");
            Task task=live.tasks.get(row.task);
            need(task!=null&&task.token.equals(row.token)&&task.user==row.user&&task.display==row.display
                    &&task.affinity.equals(row.affinity)&&task.fragments.size()==tokens.size(),"FRAGMENT_RECENT_TASK_JOIN");
            int root=task.id;Set<Integer> ancestors=new HashSet<Integer>();
            while(live.tasks.get(root).parent!=-1){need(ancestors.add(root),"FRAGMENT_PARENT_CYCLE");root=live.tasks.get(root).parent;
                need(live.tasks.containsKey(root),"FRAGMENT_PARENT_MISSING");}
            need(root==row.root,"FRAGMENT_RECENT_ROOT_JOIN");
            List<ProfileTargetForeground.Activity> activities=new ArrayList<ProfileTargetForeground.Activity>();
            for(int i=0;i<tokens.size();i++){
                Fragment fragment=task.fragments.get(task.fragments.size()-1-i);
                need(tokens.get(i).equals(fragment.token)&&fragment.organizerUid==row.uid,"FRAGMENT_RECENT_CHILD_JOIN");
                ObservedActivity observed=fragment.observed.get(0);activities.add(observed.value);
                if(observed.root){
                    Matcher process=one("^    mRootProcess=ProcessRecord\\{[0-9a-f]+ ([0-9]+):([^/ ]+)/([^ }\\r\\n]+)\\}$",row.rawBody,"FRAGMENT_RECENT_ROOT_PROCESS");
                    need(n(process.group(1))==observed.pid&&process.group(2).equals(observed.process)&&uid(process.group(3))==row.uid,
                            "FRAGMENT_RECENT_ROOT_PROCESS");
                }
            }
            proofs.put(row.task,new Proof(row,live.rawSha256,activities));
        }
        need(!proofs.isEmpty(),"FRAGMENT_PROOF_NOT_CONSUMED");return recent.withTaskFragments(proofs);
    }
    private static void finish(ObservedActivity current){
        if(current==null||current.fragment==null)return;
        Fragment fragment=current.fragment;Task task=fragment.task;String body=current.body.toString();
        String prefix="^ {"+(current.level+2)+"}";
        Matcher names=one(prefix+"packageName=([^ ]+) processName=([^\\r\\n]+)$",body,"FRAGMENT_ACTIVITY_PACKAGE_PROCESS");
        need(names.group(1).equals(fragment.packageName)&&names.group(2).equals(fragment.process),"FRAGMENT_ACTIVITY_PACKAGE_PROCESS");
        Matcher process=one(prefix+"app=ProcessRecord\\{[0-9a-f]+ ([0-9]+):([^/ ]+)/([^ }\\r\\n]+)\\}$",body,"FRAGMENT_ACTIVITY_PROCESS");
        current.pid=n(process.group(1));current.process=process.group(2);
        need(current.pid>0&&current.process.equals(fragment.process)&&uid(process.group(3))==fragment.organizerUid,"FRAGMENT_ACTIVITY_PROCESS_UID");
        need(one(prefix+"taskAffinity=([^\\r\\n]+)$",body,"FRAGMENT_ACTIVITY_AFFINITY").group(1).equals(task.affinity),"FRAGMENT_ACTIVITY_AFFINITY");
        need(ProfileTargetForeground.component(one(prefix+"mActivityComponent=([^\\r\\n]+)$",body,"FRAGMENT_ACTIVITY_COMPONENT").group(1))
                .equals(current.value.component),"FRAGMENT_ACTIVITY_COMPONENT");
        Matcher root=one(prefix+"rootOfTask=(true|false) task=Task\\{([0-9a-f]+) #([0-9]+) ([^{}\\r\\n]+)\\}$",body,"FRAGMENT_ACTIVITY_PARENT");
        need(root.group(2).equals(task.token)&&n(root.group(3))==task.id&&optional("(?:^| )A=([^ ]+)",root.group(4)).equals(task.affinity),"FRAGMENT_ACTIVITY_PARENT");
        need(one(prefix+"dataDir=([^\\r\\n]+)$",body,"FRAGMENT_ACTIVITY_DATA_DIRECTORY").group(1)
                .equals("/data/user/"+task.user+"/"+fragment.packageName),"FRAGMENT_ACTIVITY_DATA_DIRECTORY");
        current.root="true".equals(root.group(1));fragment.observed.add(current);
    }
    static Census parse(String raw){
        need(raw!=null&&raw.getBytes(StandardCharsets.UTF_8).length<=MAX&&raw.indexOf('\0')<0
                &&raw.startsWith("ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)\n")
                &&!Pattern.compile("dump timed out|permission denial|exception while dumping|output truncated",Pattern.CASE_INSENSITIVE).matcher(raw).find(),"FRAGMENT_COMPLETE_DUMP");
        int end=raw.indexOf(END);need(end>=0&&end==raw.lastIndexOf(END),"FRAGMENT_HIERARCHY_BOUNDARY");
        String hierarchy=raw.substring(0,end);Map<Integer,Task> tasks=new LinkedHashMap<Integer,Task>();
        Map<String,Fragment> fragments=new LinkedHashMap<String,Fragment>(),headers=new LinkedHashMap<String,Fragment>();
        if(!Pattern.compile("(?m)^\\s*\\* TaskFragment").matcher(hierarchy).find())return new Census(raw,headers,tasks);
        List<Container> stack=new ArrayList<Container>();Set<String> tokens=new HashSet<String>();Set<Integer> displays=new HashSet<Integer>();
        ObservedActivity current=null;int display=-1;
        for(String line:hierarchy.split("\n")){
            if(line.startsWith("Display #")){
                finish(current);current=null;Matcher m=one("^Display #([0-9]+) \\(activities from top to bottom\\):$",line,"FRAGMENT_DISPLAY");
                display=n(m.group(1));need(displays.add(display),"FRAGMENT_DUPLICATE_DISPLAY");stack.clear();continue;
            }
            if(line.matches("\\s*\\* TaskFragment.*")){
                finish(current);current=null;
                Matcher m=one("^( +)\\* TaskFragment\\{([0-9a-f]+) mode=(fullscreen) organizerUid=([0-9]+) organizerProc=([A-Za-z0-9_.$]+(?::[A-Za-z0-9_.$]+)?)\\}$",line,"FRAGMENT_HEADER");
                int level=m.group(1).length();while(!stack.isEmpty()&&stack.get(stack.size()-1).level>=level)stack.remove(stack.size()-1);
                need(display>=0&&!stack.isEmpty()&&stack.get(stack.size()-1).fragment==null&&level==stack.get(stack.size()-1).level+2,"FRAGMENT_DIRECT_TASK_PARENT");
                Task task=stack.get(stack.size()-1).task;int fullUid=n(m.group(4));String process=m.group(5),pkg=process.split(":",2)[0];
                need(fragments.size()<ProfileTaskPolicy.MAX_LEAVES&&!fragments.containsKey(m.group(2))&&fullUid/100000==task.user
                        &&fullUid%100000>=10000&&fullUid%100000<90000&&task.affinity.equals(fullUid+":"+pkg)&&task.mode.equals(m.group(3)),"FRAGMENT_ORGANIZER_IDENTITY");
                Fragment fragment=new Fragment(task,line,m.group(2),m.group(3),fullUid,process,level);
                fragments.put(fragment.token,fragment);headers.put(line,fragment);task.fragments.add(fragment);stack.add(new Container(task,fragment,level));continue;
            }
            if(line.matches("\\s*\\* Task.*")){
                finish(current);current=null;Matcher m=one("^( +)\\* Task\\{([0-9a-f]+) #([0-9]+) ([^{}\\r\\n]+)\\}$",line,"FRAGMENT_TASK_HEADER");
                int level=m.group(1).length();while(!stack.isEmpty()&&stack.get(stack.size()-1).level>=level)stack.remove(stack.size()-1);
                need(display>=0&&(stack.isEmpty()||stack.get(stack.size()-1).fragment==null),"FRAGMENT_NESTED_TASK_UNSUPPORTED");
                Task task=new Task();task.id=n(m.group(3));task.token=m.group(2);task.level=level;task.display=display;
                String body=m.group(4);task.user=n(one("(?:^| )U=([0-9]+)(?= |$)",body,"FRAGMENT_TASK_USER").group(1));
                task.affinity=optional("(?:^| )A=([^ ]+)",body);task.mode=one("(?:^| )mode=([^ ]+)(?= |$)",body,"FRAGMENT_TASK_MODE").group(1);
                task.size=n(one("(?:^| )sz=([0-9]+)(?= |$)",body,"FRAGMENT_TASK_SIZE").group(1));
                task.parent=stack.isEmpty()?-1:stack.get(stack.size()-1).task.id;
                need(task.id>0&&tasks.size()<ProfileTaskPolicy.MAX_LEAVES&&!tasks.containsKey(task.id),"FRAGMENT_DUPLICATE_TASK");
                if(task.parent!=-1)stack.get(stack.size()-1).task.children.add(task.id);
                tasks.put(task.id,task);stack.add(new Container(task,null,level));continue;
            }
            if(line.matches("\\s*\\* Hist\\b.*")){
                finish(current);current=null;
                Matcher m=one("^( +)\\* Hist +#([0-9]+): ActivityRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+) t([0-9]+)(?: f\\})?(?: isExiting)?\\}$",line,"FRAGMENT_ACTIVITY_HEADER");
                int level=m.group(1).length();while(!stack.isEmpty()&&stack.get(stack.size()-1).level>=level)stack.remove(stack.size()-1);
                need(!stack.isEmpty()&&level==stack.get(stack.size()-1).level+2,"FRAGMENT_ACTIVITY_CONTAINER");
                Container container=stack.get(stack.size()-1);Task task=container.task;
                ProfileTargetForeground.Activity activity=new ProfileTargetForeground.Activity(m.group(3),n(m.group(4)),m.group(5),n(m.group(6)));
                need(tokens.size()<ProfileTaskPolicy.MAX_LEAVES&&tokens.add(activity.token)&&activity.task==task.id&&activity.user==task.user,"FRAGMENT_ACTIVITY_IDENTITY");
                if(container.fragment==null)task.direct.add(activity.token);
                else need(activity.component.split("/",2)[0].equals(container.fragment.packageName),"FRAGMENT_ACTIVITY_CROSS_PACKAGE");
                current=new ObservedActivity(activity,n(m.group(2)),level,container.fragment);continue;
            }
            need(!line.matches("\\s*\\* .*"),"FRAGMENT_UNKNOWN_CONTAINER");
            if(current!=null)current.body.append(line).append('\n');
        }
        finish(current);int consumed=0;
        for(Task task:tasks.values())if(!task.fragments.isEmpty()){
            need(task.children.isEmpty()&&task.direct.isEmpty()&&task.size==task.fragments.size(),"FRAGMENT_COMPLETE_TASK_CHILDREN");int roots=0;
            for(Fragment fragment:task.fragments){
                need(fragment.observed.size()==1&&fragment.observed.get(0).ordinal==0,"FRAGMENT_COMPLETE_ACTIVITY_CHILDREN");
                if(fragment.observed.get(0).root)roots++;consumed++;
            }
            need(roots==1,"FRAGMENT_SINGLE_ROOT_ACTIVITY");
        }
        need(consumed==fragments.size()&&consumed>0,"FRAGMENT_COMPLETE_CENSUS");return new Census(raw,headers,tasks);
    }
}
