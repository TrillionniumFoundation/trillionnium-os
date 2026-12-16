package org.trillionnium.hepta.background;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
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

/**
 * A complete, bounded observation of the side-effect domain of Android's normal
 * removeTask API. This value grants no task-ID or process-removal capability.
 * The live owner separately holds the private, once-only effect permit.
 */
final class OwnedDetachedRecentScope {
    static final int TEXT_LIMIT=16*1024*1024, PS_LIMIT=2*1024*1024;
    static final long MAX_AGE=1500;
    private static final Pattern PROCESS=Pattern.compile(
            "(?m)^[ \\t]*\\*(APP|PERS)\\*[ \\t]+UID[ \\t]+([0-9]+)[ \\t]+ProcessRecord\\{"
            +"([^{}\\s]+)[ \\t]+([0-9]+):([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}[ \\t]*$");
    private static final Pattern SERVICE=Pattern.compile(
            "ServiceRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+)/([A-Za-z0-9_.$]+(?::[0-9]+)?)(?: [^{}\\r\\n]*)?\\}");
    static final class Raw {
        final String bootBefore,bootAfter;
        final byte[] ps,processes,services,statBefore,statusBefore,cmdBefore,cgroupBefore;
        final byte[] statAfter,statusAfter,cmdAfter,cgroupAfter;
        Raw(String before,String after,byte[] ps,byte[] processes,byte[] services,
                byte[] statBefore,byte[] statusBefore,byte[] cmdBefore,byte[] cgroupBefore,
                byte[] statAfter,byte[] statusAfter,byte[] cmdAfter,byte[] cgroupAfter){
            this.bootBefore=before;this.bootAfter=after;
            this.ps=copy(ps);this.processes=copy(processes);this.services=copy(services);
            this.statBefore=copy(statBefore);this.statusBefore=copy(statusBefore);this.cmdBefore=copy(cmdBefore);
            this.cgroupBefore=copy(cgroupBefore);this.statAfter=copy(statAfter);this.statusAfter=copy(statusAfter);
            this.cmdAfter=copy(cmdAfter);this.cgroupAfter=copy(cgroupAfter);
        }
        private static byte[] copy(byte[] v){return v==null?null:v.clone();}
    }
    static final class ProcessIdentity {
        final int pid,uid,ppid;final long startTicks;final String command,cgroupSha256,sha256;
        ProcessIdentity(int pid,int uid,int ppid,long start,String command,byte[] cgroup){
            this.pid=pid;this.uid=uid;this.ppid=ppid;this.startTicks=start;this.command=command;
            cgroupSha256=ProfileIdentity.sha(cgroup);
            sha256=ProfileIdentity.sha(pid+"|"+uid+"|"+ppid+"|"+start+"|"+command+"|"+cgroupSha256);
        }
        boolean same(ProcessIdentity other){return other!=null&&sha256.equals(other.sha256);}
        Map<String,Object> evidence(){
            Map<String,Object> v=new LinkedHashMap<String,Object>();
            v.put("pid",pid);v.put("full_uid",uid);v.put("parent_pid",ppid);v.put("start_ticks",startTicks);
            v.put("process_name",command);v.put("cgroup_sha256",cgroupSha256);v.put("identity_sha256",sha256);
            return Collections.unmodifiableMap(v);
        }
    }
    private static final class Ps {
        final int uid,pid,ppid;final String name,args;
        Ps(int uid,int pid,int ppid,String name,String args){this.uid=uid;this.pid=pid;this.ppid=ppid;this.name=name;this.args=args;}
    }
    private static final class App {
        final int uid,pid;final String token,name,label;final List<String> packages;
        App(int uid,int pid,String token,String name,String label,List<String> packages){
            this.uid=uid;this.pid=pid;this.token=token;this.name=name;this.label=label;this.packages=packages;
        }
    }
    final String boot,targetSha256,permissionAuthoritySha256,processRecordToken;
    final long started,finished,deadline;
    final int user,fullUid,appHeaders,profileProcesses,serviceReferences;
    final ProcessIdentity permission;
    private final Map<String,Object> sources;
    private OwnedDetachedRecentScope(ProfileInstallation target,ProfilePermissionTransient.Authority authority,
            String boot,String token,long started,long finished,long deadline,int headers,int processes,
            int services,ProcessIdentity permission,Map<String,Object> sources){
        this.boot=boot;targetSha256=target.sha256;user=target.profile.userId;fullUid=target.fullUid;
        this.processRecordToken=token;this.started=started;this.finished=finished;this.deadline=deadline;
        appHeaders=headers;profileProcesses=processes;serviceReferences=services;this.permission=permission;
        permissionAuthoritySha256=ProfileIdentity.sha(authority.user+"|"+authority.uid+"|"+authority.configuredPackage
                +"|"+ProfilePermissionTransient.COMPONENT+"|"+authority.apk+"|"+authority.apkSha+"|"+authority.signer
                +"|"+authority.version);
        this.sources=Collections.unmodifiableMap(new LinkedHashMap<String,Object>(sources));
    }
    static OwnedDetachedRecentScope verify(ProfileInstallation target,ProfilePermissionTransient.Authority authority,
            String originalBoot,int expectedPid,String expectedRecordToken,Raw raw,long started,long now,long deadline)throws Exception{
        need(target instanceof ProfileTarget&&"ctrip.android.view".equals(target.packageName)
                &&target.profile.userId==10&&target.profile.parentUserId==0,"OWNED_RECENT_SCOPE_TARGET");
        need(authority!=null&&authority.user==target.profile.userId
                &&authority.uid/100000==target.profile.userId
                &&ProfilePermissionTransient.PACKAGE.equals(authority.configuredPackage),"OWNED_RECENT_PERMISSION_AUTHORITY");
        need(raw!=null&&originalBoot!=null&&originalBoot.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                &&originalBoot.equals(raw.bootBefore)&&originalBoot.equals(raw.bootAfter),"OWNED_RECENT_BOOT_CHANGED");
        need(expectedPid>0&&expectedRecordToken!=null&&expectedRecordToken.matches("[0-9a-f]{1,32}")
                &&started>=0&&now>=started&&now<deadline&&now-started<MAX_AGE,"OWNED_RECENT_SCOPE_STALE");
        Map<Integer,Ps> ps=parsePs(text(raw.ps,PS_LIMIT,"PS"));
        String ams=text(raw.processes,TEXT_LIMIT,"PROCESSES");
        need(ams.startsWith("ACTIVITY MANAGER RUNNING PROCESSES"),"OWNED_RECENT_PROCESS_BANNER");
        List<Matcher> matches=new ArrayList<Matcher>();Matcher scan=PROCESS.matcher(ams);
        while(scan.find())matches.add(copyMatch(PROCESS,ams,scan.start()));
        need(!matches.isEmpty()&&matches.size()<=4096,"OWNED_RECENT_PROCESS_HEADERS");
        for(String line:ams.split("\n",-1))if(line.matches("^[ \\t]*\\*[^*]+\\*[ \\t]+UID\\b.*"))
            need(PROCESS.matcher(line).matches(),"OWNED_RECENT_PROCESS_HEADER_UNKNOWN");
        Map<Integer,App> apps=new LinkedHashMap<Integer,App>();int profileCount=0;
        for(int i=0;i<matches.size();i++){
            Matcher m=matches.get(i);int uid=number(m.group(2)),pid=number(m.group(4));
            String block=ams.substring(m.start(),i+1<matches.size()?matches.get(i+1).start():ams.length());
            Matcher pkg=Pattern.compile("(?m)^[ \\t]*packageList=\\{([^{}\\r\\n]*)\\}[ \\t]*$").matcher(block);
            need(pkg.find(),"OWNED_RECENT_PACKAGE_LIST_MISSING");String packageText=pkg.group(1);
            need(!pkg.find(),"OWNED_RECENT_PACKAGE_LIST_DUPLICATE");
            List<String> packages=new ArrayList<String>();Set<String> unique=new HashSet<String>();
            for(String value:packageText.split(",",-1)){
                String p=value.trim();
                need(p.matches("[A-Za-z0-9_.$]+")&&unique.add(p),"OWNED_RECENT_PACKAGE_LIST_UNKNOWN");
                packages.add(p);
            }
            App app=new App(uid,pid,m.group(3),m.group(5),m.group(6),Collections.unmodifiableList(packages));
            need(pid>0&&apps.put(pid,app)==null,"OWNED_RECENT_DUPLICATE_PROCESS");
            if(uid/100000==target.profile.userId){
                profileCount++;Ps row=ps.get(pid);
                need(row!=null&&row.uid==uid,"OWNED_RECENT_PROCESS_PS_DISAGREES");
                need(uid!=target.fullUid&&!packages.contains(target.packageName),"OWNED_RECENT_TARGET_PROCESS_PRESENT");
            }
        }
        int profilePs=0;
        for(Ps p:ps.values())if(p.uid/100000==target.profile.userId){
            profilePs++;App app=apps.get(p.pid);
            need(app!=null&&app.uid==p.uid,"OWNED_RECENT_PS_PROCESS_UNACCOUNTED");
            need(p.uid!=target.fullUid,"OWNED_RECENT_TARGET_PROCESS_PRESENT");
        }
        need(profileCount>0&&profileCount==profilePs,"OWNED_RECENT_PROFILE_CENSUS_INCOMPLETE");
        App app=apps.get(expectedPid);Ps pp=ps.get(expectedPid);
        need(app!=null&&pp!=null&&app.uid==authority.uid&&pp.uid==authority.uid
                &&expectedRecordToken.equals(app.token)&&authority.configuredPackage.equals(app.name)
                &&app.packages.equals(Collections.singletonList(authority.configuredPackage))
                &&("u"+authority.user+"a"+(authority.uid%100000-10000)).equals(app.label),
                "OWNED_RECENT_PERMISSION_PROCESS_BINDING");
        ProcessIdentity before=process(expectedPid,authority.uid,authority.configuredPackage,raw.statBefore,raw.statusBefore,raw.cmdBefore,raw.cgroupBefore);
        ProcessIdentity after=process(expectedPid,authority.uid,authority.configuredPackage,raw.statAfter,raw.statusAfter,raw.cmdAfter,raw.cgroupAfter);
        need(before.same(after)&&pp.ppid==before.ppid&&authority.configuredPackage.equals(pp.args),
                "OWNED_RECENT_PERMISSION_PROCESS_CHANGED");
        int serviceCount=services(text(raw.services,TEXT_LIMIT,"SERVICES"),target);
        Map<String,Object> sources=new LinkedHashMap<String,Object>();
        sources.put("ps",commit(raw.ps));sources.put("processes",commit(raw.processes));sources.put("services",commit(raw.services));
        sources.put("permission_stat_before",commit(raw.statBefore));sources.put("permission_stat_after",commit(raw.statAfter));
        return new OwnedDetachedRecentScope(target,authority,originalBoot,expectedRecordToken,started,now,deadline,
                matches.size(),profileCount,serviceCount,before,sources);
    }
    private static Matcher copyMatch(Pattern p,String s,int at){Matcher copy=p.matcher(s);need(copy.find(at),"OWNED_RECENT_MATCH_LOST");return copy;}
    private static Map<Integer,Ps> parsePs(String text){
        String[] lines=text.split("\n",-1);
        need(lines[0].trim().equals("UID   PID  PPID NAME            ARGS")
                ||Arrays.equals(lines[0].trim().split("\\s+"),new String[]{"UID","PID","PPID","NAME","ARGS"}),"OWNED_RECENT_PS_HEADER");
        Map<Integer,Ps> out=new LinkedHashMap<Integer,Ps>();
        for(int i=1;i<lines.length;i++){
            if(i==lines.length-1&&lines[i].isEmpty())continue;
            String[] p=lines[i].trim().split("\\s+",5);
            need(p.length==5&&p[0].matches("[0-9]+")&&p[1].matches("[0-9]+")&&p[2].matches("[0-9]+")
                    &&!p[3].isEmpty()&&!p[4].isEmpty(),"OWNED_RECENT_PS_ROW");
            Ps row=new Ps(number(p[0]),number(p[1]),number(p[2]),p[3],p[4]);
            need(row.pid>0&&out.put(row.pid,row)==null,"OWNED_RECENT_PS_DUPLICATE");
        }
        need(!out.isEmpty()&&out.size()<=32768,"OWNED_RECENT_PS_BOUND");return out;
    }
    static int services(String raw,ProfileInstallation target){
        need(raw.startsWith("ACTIVITY MANAGER SERVICES (dumpsys activity services)\n"),"OWNED_RECENT_SERVICE_BANNER");
        Matcher service=SERVICE.matcher(raw);Map<String,String> identities=new LinkedHashMap<String,String>();
        int references=0;
        while(service.find()){
            references++;int user=number(service.group(2));String pkg=service.group(3),identity=user+"|"+pkg+"/"+service.group(4);
            String old=identities.put(service.group(1),identity);
            need(old==null||old.equals(identity),"OWNED_RECENT_SERVICE_RECORD_CHANGED");
            need(user!=target.profile.userId||!target.packageName.equals(pkg),"OWNED_RECENT_TARGET_SERVICE_PRESENT");
        }
        int markers=0,at=0;while((at=raw.indexOf("ServiceRecord{",at))>=0){markers++;at+=14;}
        need(markers==references&&references<=32768,"OWNED_RECENT_SERVICE_RECORD_UNKNOWN");
        Pattern userHeader=Pattern.compile("^  User ([0-9]+) (?:active services|delayed start services|starting background services):$");
        Pattern recordHeader=Pattern.compile("^  \\* (ServiceRecord\\{[^{}\\r\\n]+\\})$");
        Pattern targetWord=Pattern.compile("(?<![A-Za-z0-9_.$])"+Pattern.quote(target.packageName)+"(?![A-Za-z0-9_.$])");
        int sectionUser=-1,currentUser=-1;String currentPackage=null;boolean sectionSeen=false;
        for(String line:raw.split("\n",-1)){
            Matcher uh=userHeader.matcher(line),rh=recordHeader.matcher(line);
            if(uh.matches()){sectionUser=number(uh.group(1));currentUser=-1;currentPackage=null;sectionSeen=true;}
            else if(rh.matches()){
                Matcher record=SERVICE.matcher(rh.group(1));need(record.matches(),"OWNED_RECENT_SERVICE_HEADER_UNKNOWN");
                currentUser=number(record.group(2));currentPackage=record.group(3);
                need(sectionUser<0||sectionUser==currentUser,"OWNED_RECENT_SERVICE_USER_DISAGREES");
                sectionSeen=true;
            }else if(line.matches("^  [^ *].*:$")){
                sectionUser=-1;currentUser=-1;currentPackage=null;sectionSeen=true;
            }
            if(!targetWord.matcher(line).find())continue;
            // A same-named user-0 service is outside this API's user-10 domain.
            // A target mention in an unbound section is unknown, never empty.
            if(currentUser==0&&target.packageName.equals(currentPackage))continue;
            Matcher ref=SERVICE.matcher(line);StringBuffer rest=new StringBuffer();boolean explicit=false;
            while(ref.find()){
                if(target.packageName.equals(ref.group(3))){need(number(ref.group(2))==0,"OWNED_RECENT_TARGET_SERVICE_PRESENT");explicit=true;}
                ref.appendReplacement(rest," ");
            }
            ref.appendTail(rest);
            need(explicit&&!targetWord.matcher(rest).find(),"OWNED_RECENT_SERVICE_TARGET_UNSCOPED");
        }
        need(sectionSeen||raw.contains("  (nothing)\n"),"OWNED_RECENT_SERVICE_SECTIONS_MISSING");
        return references;
    }
    static ProcessIdentity process(int pid,int uid,String command,byte[] statBytes,byte[] statusBytes,byte[] cmd,byte[] cgroup)throws Exception{
        String stat=text(statBytes,8192,"PROC_STAT").trim();int left=stat.indexOf('('),right=stat.lastIndexOf(')');
        need(left>0&&right>left&&number(stat.substring(0,left).trim())==pid,"OWNED_RECENT_PROC_STAT_ID");
        String[] fields=stat.substring(right+1).trim().split("\\s+");
        need(fields.length>=20&&!fields[0].equals("Z")&&!fields[0].equals("X"),"OWNED_RECENT_PROC_STAT_FIELDS");
        int ppid=number(fields[1]);long start=decimal(fields[19]);need(start>0,"OWNED_RECENT_PROC_EPOCH");
        String status=text(statusBytes,65536,"PROC_STATUS");
        Matcher u=Pattern.compile("(?m)^Uid:\\s+([0-9]+)\\s+([0-9]+)\\s+([0-9]+)\\s+([0-9]+)\\s*$").matcher(status);
        need(u.find(),"OWNED_RECENT_PROC_UID_MISSING");
        for(int i=1;i<=4;i++)need(number(u.group(i))==uid,"OWNED_RECENT_PROC_UID_CHANGED");
        need(!u.find(),"OWNED_RECENT_PROC_UID_DUPLICATE");
        need(cmd!=null&&cmd.length>0&&cmd.length<=4096&&cmd[cmd.length-1]==0,"OWNED_RECENT_PROC_CMD_BOUND");
        int end=cmd.length;while(end>0&&cmd[end-1]==0)end--;
        need(command.equals(utf8(Arrays.copyOf(cmd,end)))&&!command.isEmpty(),"OWNED_RECENT_PROC_CMD_CHANGED");
        text(cgroup,65536,"PROC_CGROUP");
        return new ProcessIdentity(pid,uid,ppid,start,command,cgroup);
    }
    void requireSamePermission(OwnedDetachedRecentScope other){
        need(other!=null&&targetSha256.equals(other.targetSha256)&&boot.equals(other.boot)
                &&permissionAuthoritySha256.equals(other.permissionAuthoritySha256)
                &&processRecordToken.equals(other.processRecordToken)&&permission.same(other.permission),
                "OWNED_RECENT_PRESERVED_PERMISSION_CHANGED");
    }
    Map<String,Object> evidence(){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.owned-detached-recent-process-scope.v1");out.put("target_sha256",targetSha256);
        out.put("user_id",user);out.put("full_uid",fullUid);out.put("phone_boot",boot);
        out.put("started_elapsed_ms",started);out.put("finished_elapsed_ms",finished);out.put("deadline_elapsed_ms",deadline);
        out.put("maximum_age_ms",MAX_AGE);out.put("app_and_persistent_header_count",appHeaders);
        out.put("profile_process_count",profileProcesses);out.put("service_reference_count",serviceReferences);
        out.put("profile_ps_bijection_complete",true);out.put("all_profile_package_lists_nonempty",true);
        out.put("target_processes_absent",true);out.put("target_exposed_services_absent",true);
        out.put("permission_process",permission.evidence());out.put("permission_process_record_token",processRecordToken);
        out.put("permission_authority_sha256",permissionAuthoritySha256);out.put("sources",sources);
        out.put("pending_bringups_internal_structure_proven_empty",false);out.put("atomic_snapshot_claimed",false);
        out.put("serialized_scope_grants_removal",false);return Collections.unmodifiableMap(out);
    }
    static Map<String,Object> commit(byte[] raw){
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("bytes",raw.length);
        out.put("sha256",ProfileIdentity.sha(raw));return Collections.unmodifiableMap(out);
    }
    static String text(byte[] raw,int maximum,String kind)throws Exception{
        need(raw!=null&&raw.length>0&&raw.length<=maximum&&raw[raw.length-1]=='\n',"OWNED_RECENT_"+kind+"_BOUND");
        String s=utf8(raw);need(s.indexOf('\0')<0,"OWNED_RECENT_"+kind+"_NUL");return s;
    }
    static String utf8(byte[] raw)throws Exception{return StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(raw)).toString();}
    static long decimal(String value){need(value!=null&&value.matches("0|[1-9][0-9]*"),"OWNED_RECENT_INTEGER");
        try{return Long.parseLong(value);}catch(NumberFormatException e){throw new IllegalArgumentException("OWNED_RECENT_INTEGER",e);}}
    static int number(String value){long n=decimal(value);need(n<=Integer.MAX_VALUE,"OWNED_RECENT_INTEGER");return (int)n;}
    static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
