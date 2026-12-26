package org.trillionnium.hepta.background;

import java.util.*;
import java.util.regex.*;

/** Complete read-only effect-domain census for one original owner's dormant
 * Recent. No task id, dump token or serialized fact grants effect authority. */
final class OwnedProcesslessRecentScope {
    static final class Raw {
        final String bootBefore,bootAfter;
        final byte[] psBefore,psAfter,processes,services,providers;
        Raw(String before,String after,byte[] first,byte[] processes,byte[] services,byte[] providers,byte[] last){
            bootBefore=before;bootAfter=after;psBefore=copy(first);psAfter=copy(last);
            this.processes=copy(processes);this.services=copy(services);this.providers=copy(providers);
        }
        private static byte[] copy(byte[] b){return b==null?null:b.clone();}
    }
    private static final Pattern APP=Pattern.compile("(?m)^[ \\t]*\\*(APP|PERS)\\*[ \\t]+UID[ \\t]+([0-9]+)[ \\t]+ProcessRecord\\{"
            +"([0-9a-f]+)[ \\t]+([0-9]+):([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}[ \\t]*$");
    private static final Pattern RECORD=Pattern.compile("ProcessRecord\\{([0-9a-f]+) ([0-9]+):([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}");
    private static final Pattern PROVIDER=Pattern.compile("ContentProviderRecord\\{([0-9a-f]+) u([0-9]+) ([A-Za-z0-9_.$]+)/([A-Za-z0-9_.$]+)\\}");
    private static final class Proc {
        final int uid,pid;final String token,name,label;final int start,end;
        Proc(int uid,int pid,String token,String name,String label,int start,int end){
            this.uid=uid;this.pid=pid;this.token=token;this.name=name;this.label=label;this.start=start;this.end=end;
        }
    }
    final String boot,targetSha256;
    final int user,fullUid,appHeaders,profileProcesses,serviceReferences,providerReferences;
    final long started,finished,deadline;
    private final Map<String,Object> sources;
    private OwnedProcesslessRecentScope(ProfileInstallation t,String boot,long started,long now,long deadline,
            int apps,int profile,int services,int providers,Raw raw){
        targetSha256=t.sha256;user=t.profile.userId;fullUid=t.fullUid;this.boot=boot;
        this.started=started;finished=now;this.deadline=deadline;appHeaders=apps;profileProcesses=profile;
        serviceReferences=services;providerReferences=providers;
        Map<String,Object> m=new LinkedHashMap<String,Object>();
        m.put("ps_before",OwnedDetachedRecentScope.commit(raw.psBefore));m.put("ps_after",OwnedDetachedRecentScope.commit(raw.psAfter));
        m.put("processes",OwnedDetachedRecentScope.commit(raw.processes));m.put("services",OwnedDetachedRecentScope.commit(raw.services));
        m.put("providers",OwnedDetachedRecentScope.commit(raw.providers));sources=Collections.unmodifiableMap(m);
    }
    static OwnedProcesslessRecentScope verify(ProfileInstallation target,String boot,Raw raw,long began,long now,long deadline)throws Exception{
        need(target instanceof ProfileTarget&&ProfileTarget.CTRIP.equals(target.packageName)
                &&target.profile.userId==10&&target.profile.parentUserId==0,"PROCESSLESS_RECENT_SCOPE_TARGET");
        need(raw!=null&&ProfileIdentity.uuid(boot)&&boot.equals(raw.bootBefore)&&boot.equals(raw.bootAfter),"PROCESSLESS_RECENT_BOOT_CHANGED");
        need(began>=0&&now>=began&&now<deadline&&now-began<1500,"PROCESSLESS_RECENT_SCOPE_STALE");
        Map<Integer,Integer> first=ps(text(raw.psBefore,OwnedDetachedRecentScope.PS_LIMIT,"PS"),target);
        Map<Integer,Integer> last=ps(text(raw.psAfter,OwnedDetachedRecentScope.PS_LIMIT,"PS"),target);
        String ams=text(raw.processes,OwnedDetachedRecentScope.TEXT_LIMIT,"PROCESSES");
        banner(ams,"ACTIVITY MANAGER RUNNING PROCESSES (dumpsys activity processes)");
        for(String marker:new String[]{"  All known processes:\n","  OOM levels:\n","  PID mappings:\n"})
            need(ams.indexOf(marker)>=0&&ams.indexOf(marker)==ams.lastIndexOf(marker),"PROCESSLESS_RECENT_PROCESS_SECTIONS");
        rejectUidReference(ams,target,"PROCESSES");
        List<Matcher> headers=new ArrayList<Matcher>();Matcher scan=APP.matcher(ams);
        while(scan.find()){Matcher m=APP.matcher(ams);need(m.find(scan.start()),"PROCESSLESS_RECENT_PROCESS_SCAN");headers.add(m);}
        need(!headers.isEmpty()&&headers.size()<=4096,"PROCESSLESS_RECENT_PROCESS_HEADERS");
        for(String line:ams.split("\n",-1))if(line.matches("^[ \\t]*\\*[^*]+\\*[ \\t]+UID\\b.*"))
            need(APP.matcher(line).matches(),"PROCESSLESS_RECENT_PROCESS_HEADER_UNKNOWN");
        Map<Integer,Proc> apps=new LinkedHashMap<Integer,Proc>();int profile=0;
        for(int i=0;i<headers.size();i++){
            Matcher m=headers.get(i);int end=i+1<headers.size()?headers.get(i+1).start():ams.length();
            Matcher boundary=Pattern.compile("(?m)^  [^ \\t*]").matcher(ams);if(boundary.find(m.end()))end=Math.min(end,boundary.start());
            String block=ams.substring(m.start(),end),packages=one("(?m)^[ \\t]*packageList=\\{([^{}\\r\\n]*)\\}[ \\t]*$",block);
            Set<String> names=new HashSet<String>();for(String value:packages.split(",",-1)){
                String name=value.trim();need(name.matches("[A-Za-z0-9_.$]+")&&names.add(name),"PROCESSLESS_RECENT_PACKAGE_LIST");
            }
            Proc p=new Proc(num(m.group(2)),num(m.group(4)),m.group(3),m.group(5),m.group(6),m.start(),end);
            need(p.pid>0&&apps.put(p.pid,p)==null,"PROCESSLESS_RECENT_DUPLICATE_PROCESS");
            if(p.uid/100000==target.profile.userId){
                profile++;need(p.uid!=target.fullUid&&!names.contains(target.packageName)&&!targetName(p.name,target),"PROCESSLESS_RECENT_TARGET_PROCESS_PRESENT");
                need(Integer.valueOf(p.uid).equals(first.get(p.pid))&&Integer.valueOf(p.uid).equals(last.get(p.pid)),"PROCESSLESS_RECENT_PS_AMS_MISMATCH");
            }
        }
        for(Map<Integer,Integer> census:Arrays.asList(first,last))for(Map.Entry<Integer,Integer> e:census.entrySet())
            if(e.getValue()/100000==target.profile.userId){Proc p=apps.get(e.getKey());need(p!=null&&p.uid==e.getValue(),"PROCESSLESS_RECENT_UNACCOUNTED_PROCESS");}
        // Pending starts and every package reference outside an explicitly
        // classified non-target-user process block remain fail closed.
        pendingStarts(ams,target);
        int at=0;for(String line:ams.split("\n",-1)){
            if(word(line,target.packageName)){
                Proc enclosing=null;for(Proc p:apps.values())if(at>=p.start&&at<p.end){enclosing=p;break;}
                if(enclosing==null||enclosing.uid/100000==target.profile.userId)requireOtherUserReferences(line,target);
            }
            at+=line.length()+1;
        }
        String services=text(raw.services,OwnedDetachedRecentScope.TEXT_LIMIT,"SERVICES");rejectUidReference(services,target,"SERVICES");
        int serviceCount=OwnedDetachedRecentScope.services(services,target);
        String providers=text(raw.providers,OwnedDetachedRecentScope.TEXT_LIMIT,"PROVIDERS");rejectUidReference(providers,target,"PROVIDERS");
        int providerCount=providers(providers,target);
        return new OwnedProcesslessRecentScope(target,boot,began,now,deadline,headers.size(),profile,serviceCount,providerCount,raw);
    }
    private static Map<Integer,Integer> ps(String raw,ProfileInstallation target){
        String[] lines=raw.split("\n",-1),header=lines[0].trim().split("\\s+");
        need(Arrays.equals(header,new String[]{"UID","PID","PPID","NAME","ARGS"})
                ||Arrays.equals(header,new String[]{"UID","PID","PPID","NAME"}),"PROCESSLESS_RECENT_PS_HEADER");
        int columns=header.length;
        Map<Integer,Integer> result=new LinkedHashMap<Integer,Integer>();
        for(int i=1;i<lines.length;i++){
            if(i==lines.length-1&&lines[i].isEmpty())continue;
            String[] row=lines[i].trim().split("\\s+",columns);need(row.length==columns&&!row[3].isEmpty()&&(columns==4||!row[4].isEmpty()),"PROCESSLESS_RECENT_PS_ROW");
            int uid=num(row[0]),pid=num(row[1]);num(row[2]);need(pid>0&&result.put(pid,uid)==null,"PROCESSLESS_RECENT_PS_DUPLICATE");
            need(uid!=target.fullUid&&(uid/100000!=target.profile.userId||!targetName(row[3],target)&&(columns==4||!word(row[4],target.packageName))),"PROCESSLESS_RECENT_TARGET_PS_PRESENT");
        }
        need(!result.isEmpty()&&result.size()<=32768,"PROCESSLESS_RECENT_PS_BOUND");return result;
    }
    private static void pendingStarts(String raw,ProfileInstallation t){
        Matcher h=Pattern.compile("(?m)^  mPendingStarts:[ \\t]*$").matcher(raw);
        if(!h.find()){need(!raw.contains("mPendingStarts:"),"PROCESSLESS_RECENT_PENDING_SECTION_UNKNOWN");return;}
        int start=h.end()+1;need(!h.find(),"PROCESSLESS_RECENT_PENDING_DUPLICATE");
        String tail=raw.substring(start);Matcher end=Pattern.compile("(?m)^  [^ \\t]").matcher(tail);String body=end.find()?tail.substring(0,end.start()):tail;
        Pattern row=Pattern.compile("    [0-9]+: ProcessRecord\\{[0-9a-f]+ 0:([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}");
        for(String line:body.split("\n",-1)){
            if(line.isEmpty())continue;Matcher m=row.matcher(line);need(m.matches(),"PROCESSLESS_RECENT_PENDING_ROW_UNKNOWN");
            need(!m.group(2).matches("u10[ais][0-9]+")||!targetName(m.group(1),t),"PROCESSLESS_RECENT_PENDING_TARGET");
        }
    }
    private static int providers(String raw,ProfileInstallation target){
        banner(raw,"ACTIVITY MANAGER CONTENT PROVIDERS (dumpsys activity providers)");
        need(raw.contains("  Published user 0 content providers (by class):\n")&&raw.contains("  User 0 authority to provider mappings:\n"),"PROCESSLESS_RECENT_PROVIDER_SECTIONS");
        Matcher m=PROVIDER.matcher(raw);Map<String,String> records=new HashMap<String,String>();int refs=0;
        while(m.find()){
            refs++;int user=num(m.group(2));String identity=user+"|"+m.group(3)+"/"+m.group(4),old=records.put(m.group(1),identity);
            need(old==null||old.equals(identity),"PROCESSLESS_RECENT_PROVIDER_CHANGED");
            need(user!=target.profile.userId||!m.group(3).equals(target.packageName),"PROCESSLESS_RECENT_TARGET_PROVIDER_PRESENT");
        }
        int count=0,from=0;while((from=raw.indexOf("ContentProviderRecord{",from))>=0){count++;from+=22;}
        need(count==refs&&refs<=32768,"PROCESSLESS_RECENT_PROVIDER_RECORD_UNKNOWN");
        Pattern section=Pattern.compile("^  (?:Published user ([0-9]+) content providers \\(by class\\)|User ([0-9]+) authority to provider mappings):$");
        int sectionUser=-1,recordUser=-1;String recordPackage=null;
        for(String line:raw.split("\n",-1)){
            Matcher s=section.matcher(line),p=PROVIDER.matcher(line);
            if(s.matches()){sectionUser=num(s.group(1)!=null?s.group(1):s.group(2));recordUser=-1;recordPackage=null;}
            else if(line.startsWith("  * ContentProviderRecord{")){
                need(p.find()&&line.equals("  * "+p.group()),"PROCESSLESS_RECENT_PROVIDER_HEADER_UNKNOWN");
                recordUser=num(p.group(2));recordPackage=p.group(3);
                need(sectionUser<0||recordUser==sectionUser,"PROCESSLESS_RECENT_PROVIDER_USER_MISMATCH");
            }else if(line.matches("^  [^ *].*:$")){sectionUser=-1;recordUser=-1;recordPackage=null;}
            if(!word(line,target.packageName))continue;
            if(recordUser==0&&target.packageName.equals(recordPackage)||recordUser<0&&sectionUser==0)continue;
            Matcher ref=PROVIDER.matcher(line);StringBuffer rest=new StringBuffer();boolean explicit=false;
            while(ref.find()){
                if(ref.group(3).equals(target.packageName)){need(num(ref.group(2))==0,"PROCESSLESS_RECENT_TARGET_PROVIDER_PRESENT");explicit=true;}
                ref.appendReplacement(rest," ");
            }
            ref.appendTail(rest);need(explicit&&!word(rest.toString(),target.packageName),"PROCESSLESS_RECENT_PROVIDER_TARGET_UNSCOPED");
        }
        return refs;
    }
    private static void requireOtherUserReferences(String line,ProfileInstallation target){
        Matcher m=RECORD.matcher(line);StringBuffer rest=new StringBuffer();boolean explicit=false;
        while(m.find()){
            if(targetName(m.group(3),target)){
                need(m.group(4).matches("u(?:0|[1-9][0-9]*)[ais][0-9]+")&&!m.group(4).matches("u10[ais][0-9]+"),"PROCESSLESS_RECENT_PROCESS_REFERENCE_TARGET");explicit=true;
            }
            m.appendReplacement(rest," ");
        }
        m.appendTail(rest);need(explicit&&!word(rest.toString(),target.packageName),"PROCESSLESS_RECENT_PROCESS_TARGET_UNSCOPED");
    }
    private static void rejectUidReference(String raw,ProfileInstallation target,String kind){
        String shortUid="u10a"+(target.fullUid%100000-10000);
        need(!Pattern.compile("(?<![0-9])"+target.fullUid+"(?![0-9])|\\b"+Pattern.quote(shortUid)+"\\b").matcher(raw).find(),"PROCESSLESS_RECENT_TARGET_UID_REFERENCE_"+kind);
    }
    private static void banner(String raw,String value){need(raw.startsWith(value+"\n")&&raw.indexOf(value,1)<0,"PROCESSLESS_RECENT_DUMP_BANNER");}
    private static boolean targetName(String value,ProfileInstallation t){return value.equals(t.packageName)||value.startsWith(t.packageName+":");}
    private static boolean word(String text,String value){return Pattern.compile("(?<![A-Za-z0-9_.$])"+Pattern.quote(value)+"(?![A-Za-z0-9_$])").matcher(text).find();}
    private static String one(String pattern,String raw){Matcher m=Pattern.compile(pattern).matcher(raw);need(m.find(),"PROCESSLESS_RECENT_FIELD_MISSING");String v=m.group(1);need(!m.find(),"PROCESSLESS_RECENT_FIELD_DUPLICATE");return v;}
    private static int num(String v){return OwnedDetachedRecentScope.number(v);}
    private static String text(byte[] b,int max,String kind)throws Exception{return OwnedDetachedRecentScope.text(b,max,kind);}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
    Map<String,Object> evidence(){
        Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema","hepta.owned-processless-recent-effect-scope.v1");
        m.put("target_sha256",targetSha256);m.put("user_id",user);m.put("full_uid",fullUid);m.put("phone_boot",boot);
        m.put("started_elapsed_ms",started);m.put("finished_elapsed_ms",finished);m.put("deadline_elapsed_ms",deadline);m.put("maximum_age_ms",1500);
        m.put("app_and_persistent_header_count",appHeaders);m.put("profile_process_count",profileProcesses);
        m.put("service_reference_count",serviceReferences);m.put("provider_reference_count",providerReferences);
        m.put("target_processes_absent_twice",true);m.put("profile_ps_ams_bijection_complete",true);m.put("target_pending_starts_absent",true);
        m.put("target_exposed_services_absent",true);m.put("target_exposed_providers_absent",true);m.put("sources",sources);
        m.put("internal_pending_bringups_proven_empty",false);m.put("atomic_snapshot_claimed",false);m.put("serialized_scope_grants_removal",false);
        return Collections.unmodifiableMap(m);
    }
}
