package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Read-only side-effect census for a returned General Back's original detached
 * Recent. It grants neither input nor a caller-selected task/process operation. */
final class OwnedBackRecentScope {
    static final class Raw {
        final String bootBefore,bootAfter;
        final byte[] ps,processes,services,providers,statBefore,statAfter;
        Raw(String before,String after,byte[] ps,byte[] processes,byte[] services,byte[] providers,byte[] first,byte[] last){
            bootBefore=before;bootAfter=after;this.ps=copy(ps);this.processes=copy(processes);
            this.services=copy(services);this.providers=copy(providers);statBefore=copy(first);statAfter=copy(last);
        }
        private static byte[] copy(byte[] v){return v==null?null:v.clone();}
    }
    private static final Pattern APP=Pattern.compile(
            "(?m)^[ \\t]*\\*(APP|PERS)\\*[ \\t]+UID[ \\t]+([0-9]+)[ \\t]+ProcessRecord\\{"
            +"([0-9a-f]+)[ \\t]+([0-9]+):([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}[ \\t]*$");
    private static final Pattern PROVIDER=Pattern.compile(
            "(?m)^  \\* ContentProviderRecord\\{([0-9a-f]+) u([0-9]+) ([^}\\r\\n]+)\\}$");
    final String boot,targetSha256,processRecordToken;
    final int pid,uid,leaf;
    final long startTicks,started,finished,deadline;
    final boolean processPresent;
    private final Map<String,Object> sources;
    private OwnedBackRecentScope(ProfileInstallation target,String boot,int pid,String token,int leaf,long ticks,
            long started,long finished,long deadline,boolean present,Raw raw){
        this.boot=boot;targetSha256=target.sha256;uid=target.fullUid;this.pid=pid;processRecordToken=token;this.leaf=leaf;
        startTicks=ticks;this.started=started;this.finished=finished;this.deadline=deadline;processPresent=present;
        Map<String,Object> s=new LinkedHashMap<String,Object>();
        s.put("ps",OwnedDetachedRecentScope.commit(raw.ps));s.put("processes",OwnedDetachedRecentScope.commit(raw.processes));
        s.put("services",OwnedDetachedRecentScope.commit(raw.services));s.put("providers",OwnedDetachedRecentScope.commit(raw.providers));
        s.put("stat_before",raw.statBefore==null?null:OwnedDetachedRecentScope.commit(raw.statBefore));
        s.put("stat_after",raw.statAfter==null?null:OwnedDetachedRecentScope.commit(raw.statAfter));
        sources=Collections.unmodifiableMap(s);
    }
    static OwnedBackRecentScope verify(ProfileInstallation target,String originalBoot,int pid,String token,int leaf,
            Raw raw,long started,long now,long deadline,boolean requirePresent,OwnedBackRecentScope original)throws Exception{
        need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0
                &&!target.packageName.startsWith("org.trillionnium.hepta"),"OWNED_BACK_SCOPE_TARGET");
        need(raw!=null&&originalBoot!=null&&originalBoot.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                &&originalBoot.equals(raw.bootBefore)&&originalBoot.equals(raw.bootAfter),"OWNED_BACK_BOOT_CHANGED");
        need(pid>0&&leaf>0&&token!=null&&token.matches("[0-9a-f]{1,32}")&&started>=0&&now>=started
                &&now<deadline&&now-started<1500,"OWNED_BACK_SCOPE_STALE");
        if(original!=null)need(original.targetSha256.equals(target.sha256)&&original.boot.equals(originalBoot)
                &&original.pid==pid&&original.leaf==leaf&&original.processRecordToken.equals(token)
                &&original.processPresent&&!requirePresent,"OWNED_BACK_SCOPE_ANCHOR");
        String name=target.packageName,shortUid="u10a"+(target.fullUid%100000-10000);
        String ps=text(raw.ps,OwnedDetachedRecentScope.PS_LIMIT,"PS"),ams=text(raw.processes,OwnedDetachedRecentScope.TEXT_LIMIT,"PROCESSES");
        need(ams.startsWith("ACTIVITY MANAGER RUNNING PROCESSES"),"OWNED_BACK_PROCESS_BANNER");
        List<Matcher> headers=new ArrayList<Matcher>();Matcher scan=APP.matcher(ams);
        while(scan.find()){Matcher m=APP.matcher(ams);need(m.find(scan.start()),"OWNED_BACK_PROCESS_SCAN");headers.add(m);}
        need(!headers.isEmpty()&&headers.size()<=4096,"OWNED_BACK_PROCESS_HEADERS");
        for(String line:ams.split("\n",-1))if(line.matches("^[ \\t]*\\*[^*]+\\*[ \\t]+UID\\b.*"))
            need(APP.matcher(line).matches(),"OWNED_BACK_UNKNOWN_PROCESS_HEADER");
        String selected=null;int affected=0;Set<Integer> seen=new HashSet<Integer>();
        for(int i=0;i<headers.size();i++){
            Matcher m=headers.get(i);int currentUid=num(m.group(2)),currentPid=num(m.group(4));
            need(currentPid>0&&seen.add(currentPid),"OWNED_BACK_DUPLICATE_PROCESS");
            String block=ams.substring(m.start(),i+1<headers.size()?headers.get(i+1).start():ams.length());
            String packageText=one("(?m)^[ \\t]*packageList=\\{([^{}\\r\\n]*)\\}[ \\t]*$",block);
            Set<String> packages=new LinkedHashSet<String>();
            if(!packageText.trim().isEmpty())for(String value:packageText.split(",",-1)){
                String pkg=value.trim();need(pkg.matches("[A-Za-z0-9_.$]+")&&packages.add(pkg),"OWNED_BACK_PACKAGE_LIST");
            }
            boolean sameName=m.group(5).equals(name)||m.group(5).startsWith(name+":");
            if(currentUid==target.fullUid||currentUid/100000==10&&(packages.contains(name)||sameName)){
                affected++;
                need(currentUid==target.fullUid&&currentPid==pid&&token.equals(m.group(3))
                        &&name.equals(m.group(5))&&shortUid.equals(m.group(6))
                        &&packages.equals(Collections.singleton(name)),"OWNED_BACK_PROCESS_IDENTITY");
                need(selected==null,"OWNED_BACK_MULTIPLE_TARGET_PROCESSES");selected=block;
            }
        }
        need(affected==(selected==null?0:1)&&(!requirePresent||selected!=null),"OWNED_BACK_TARGET_PROCESS_COUNT");
        boolean present=selected!=null;long ticks=-1;
        String[] psLines=ps.split("\n",-1);
        need(Arrays.equals(psLines[0].trim().split("\\s+"),new String[]{"UID","PID","NAME"}),"OWNED_BACK_PS_HEADER");
        int targetPs=0;boolean expectedPidSeen=false;Set<Integer> psIds=new HashSet<Integer>();
        for(int i=1;i<psLines.length;i++){
            if(i==psLines.length-1&&psLines[i].isEmpty())continue;
            String[] row=psLines[i].trim().split("\\s+",3);need(row.length==3,"OWNED_BACK_PS_ROW");
            int puid=num(row[0]),ppid=num(row[1]);need(ppid>0&&psIds.add(ppid),"OWNED_BACK_PS_DUPLICATE");
            if(ppid==pid){expectedPidSeen=true;need(present&&puid==target.fullUid&&name.equals(row[2]),"OWNED_BACK_PID_REUSED");}
            if(puid==target.fullUid||puid/100000==10&&(row[2].equals(name)||row[2].startsWith(name+":"))){
                targetPs++;need(present&&puid==target.fullUid&&ppid==pid&&name.equals(row[2]),"OWNED_BACK_PS_TARGET_DISAGREES");
            }
        }
        need(targetPs==(present?1:0)&&expectedPidSeen==present,"OWNED_BACK_PS_AMS_MISMATCH");
        if(present){
            need(selected.contains("    currentHostingComponentTypes=0x0 ")
                    &&selected.contains("    cached=true ")
                    &&selected.contains("    scheduleServiceTimeoutPending=false\n"),"OWNED_BACK_TARGET_HOSTING_WORK");
            need(!Pattern.compile("(?m)^    (?:Services|Connections|Receivers|Executing Services|Bound Client Uids):")
                    .matcher(selected).find(),"OWNED_BACK_TARGET_BOUND_WORK");
            ticks=stat(raw.statBefore,pid);need(ticks==stat(raw.statAfter,pid),"OWNED_BACK_PROCESS_EPOCH_CHANGED");
            if(original!=null)need(ticks==original.startTicks,"OWNED_BACK_PROCESS_REPLACED");
            if(!requirePresent)need(!Pattern.compile("Task\\{[0-9a-f]+ #"+leaf+" ").matcher(selected).find(),"OWNED_BACK_OLD_RECENT_STILL_REFERENCED");
        }else need(raw.statBefore==null&&raw.statAfter==null,"OWNED_BACK_ABSENCE_NOT_CONFIRMED");
        pendingStarts(ams,target,shortUid);
        OwnedDetachedRecentScope.services(text(raw.services,OwnedDetachedRecentScope.TEXT_LIMIT,"SERVICES"),target);
        providers(text(raw.providers,OwnedDetachedRecentScope.TEXT_LIMIT,"PROVIDERS"),selected,target,pid,token,shortUid);
        return new OwnedBackRecentScope(target,originalBoot,pid,token,leaf,ticks,started,now,deadline,present,raw);
    }
    private static void pendingStarts(String raw,ProfileInstallation target,String shortUid){
        Matcher h=Pattern.compile("(?m)^  mPendingStarts:[ \\t]*$").matcher(raw);
        if(!h.find()){need(!raw.contains("mPendingStarts:"),"OWNED_BACK_PENDING_SECTION_UNKNOWN");return;}
        int start=h.end()+1;need(!h.find(),"OWNED_BACK_PENDING_SECTION_DUPLICATE");
        String tail=raw.substring(start);Matcher end=Pattern.compile("(?m)^  [^ \\t]").matcher(tail);
        String body=end.find()?tail.substring(0,end.start()):tail;
        Pattern row=Pattern.compile("    [0-9]+: ProcessRecord\\{[0-9a-f]+ 0:([^/{}\\r\\n]+)/([^{}\\r\\n]+)\\}");
        for(String line:body.split("\n",-1)){
            if(line.isEmpty())continue;Matcher m=row.matcher(line);need(m.matches(),"OWNED_BACK_PENDING_ROW_UNKNOWN");
            String name=m.group(1),label=m.group(2);
            if(label.startsWith("u10"))need(!label.equals(shortUid)
                    &&!name.equals(target.packageName)&&!name.startsWith(target.packageName+":"),"OWNED_BACK_START_PENDING");
        }
    }
    private static void providers(String raw,String process,ProfileInstallation target,int pid,String processToken,String shortUid){
        String name=target.packageName;
        need(raw.startsWith("ACTIVITY MANAGER CONTENT PROVIDERS (dumpsys activity providers)\n")
                &&raw.contains("  Published user 10 content providers (by class):\n")
                &&raw.contains("  User 10 authority to provider mappings:\n"),"OWNED_BACK_PROVIDER_INVENTORY");
        List<Matcher> headers=new ArrayList<Matcher>();Matcher scan=PROVIDER.matcher(raw);
        while(scan.find()){Matcher m=PROVIDER.matcher(raw);need(m.find(scan.start()),"OWNED_BACK_PROVIDER_SCAN");headers.add(m);}
        int own=0,outgoing=0;String providerToken=null;
        for(Matcher m:headers){
            String tail=raw.substring(m.end());Matcher end=Pattern.compile("\n  (?!  )").matcher(tail);
            String block=raw.substring(m.start(),m.end()+(end.find()?end.start():tail.length()));
            String pre=block.split("    Connections:",2)[0];
            if(num(m.group(2))==10&&(word(m.group(3),name)
                    ||Pattern.compile("\\buid="+target.fullUid+"\\b").matcher(block).find()||pre.contains(pid+":"+name))){
                own++;need(process!=null&&own==1,"OWNED_BACK_EXTRA_TARGET_PROVIDER");
                providerToken=m.group(1);
                String[] rows=block.split("\n");
                need(rows.length==5
                        &&rows[0].equals("  * ContentProviderRecord{"+providerToken+" u10 "+name+"/androidx.startup.InitializationProvider}")
                        &&rows[1].equals("    package="+name+" process="+name)
                        &&rows[2].equals("    proc=ProcessRecord{"+processToken+" "+pid+":"+name+"/"+shortUid+"}")
                        &&rows[3].matches("    uid="+target.fullUid+" provider=android\\.content\\.ContentProviderProxy@[0-9a-f]+")
                        &&rows[4].equals("    authority="+name+".androidx-startup"),"OWNED_BACK_PROVIDER_CLIENT_OR_UNKNOWN");
            }
            if(Pattern.compile("-> "+pid+":"+Pattern.quote(name)+"/"+Pattern.quote(shortUid)+"\\b").matcher(block).find()){
                outgoing++;need(process!=null&&outgoing==1&&"com.android.providers.settings/.SettingsProvider".equals(m.group(3)),
                        "OWNED_BACK_OUTGOING_PROVIDER_UNKNOWN");
            }
        }
        if(process==null){need(own==0&&outgoing==0,"OWNED_BACK_PROVIDER_PROCESS_ABSENCE");return;}
        String published=optionalSection(process,"Published Providers");
        if(own==0)need(published.isEmpty(),"OWNED_BACK_PROVIDER_AMS_DISAGREES");
        else need(published.equals("      - androidx.startup.InitializationProvider\n        -> ContentProviderRecord{"
                +providerToken+" u10 "+name+"/androidx.startup.InitializationProvider}\n"),"OWNED_BACK_PROVIDER_AMS_DISAGREES");
        String connected=optionalSection(process,"Connected Providers");
        if(outgoing==0)need(connected.isEmpty(),"OWNED_BACK_CONNECTED_PROVIDER_DISAGREES");
        else need(Pattern.compile("      - [0-9a-f]+/com\\.android\\.providers\\.settings/\\.SettingsProvider->"+pid+":"
                +Pattern.quote(name)+"/"+Pattern.quote(shortUid)+" s[0-9]+/[0-9]+ u[0-9]+/[0-9]+ \\+[^\\n]+\\n")
                .matcher(connected).matches(),"OWNED_BACK_CONNECTED_PROVIDER_DISAGREES");
    }
    private static String optionalSection(String body,String label){
        Pattern p=Pattern.compile("(?m)^    "+Pattern.quote(label)+":\\n([\\s\\S]*?)(?=^    [A-Za-z])");
        Matcher m=p.matcher(body);if(!m.find()){need(!body.contains("    "+label+":"),"OWNED_BACK_PROVIDER_SECTION_UNKNOWN");return "";}
        String value=m.group(1);need(!m.find(),"OWNED_BACK_PROVIDER_SECTION_DUPLICATE");return value;
    }
    private static long stat(byte[] raw,int pid)throws Exception{
        String value=text(raw,8192,"PROC_STAT").trim();int a=value.indexOf('('),b=value.lastIndexOf(')');
        need(a>0&&b>a&&num(value.substring(0,a).trim())==pid,"OWNED_BACK_STAT_PID");
        String[] f=value.substring(b+1).trim().split("\\s+");
        need(f.length>=20&&!f[0].equals("Z")&&!f[0].equals("X"),"OWNED_BACK_STAT_STATE");
        long ticks=OwnedDetachedRecentScope.decimal(f[19]);need(ticks>0,"OWNED_BACK_STAT_EPOCH");return ticks;
    }
    Map<String,Object> evidence(){
        Map<String,Object> v=new LinkedHashMap<String,Object>();v.put("schema","hepta.general-back-detached-recent-process-scope.v1");
        v.put("target_sha256",targetSha256);v.put("full_uid",uid);v.put("user_id",10);v.put("phone_boot",boot);
        v.put("original_referenced_pid",pid);v.put("original_process_record_token",processRecordToken);
        v.put("target_process_present",processPresent);v.put("target_start_ticks",processPresent?startTicks:null);
        v.put("started_elapsed_ms",started);v.put("finished_elapsed_ms",finished);v.put("deadline_elapsed_ms",deadline);
        v.put("target_other_processes_excluded",true);v.put("target_services_excluded",true);
        v.put("provider_clients_and_unknown_bindings_excluded",true);v.put("sources",sources);
        v.put("normal_remove_task_may_end_selected_process",true);v.put("atomic_snapshot_claimed",false);
        v.put("serialized_scope_grants_removal",false);return Collections.unmodifiableMap(v);
    }
    private static String one(String regex,String body){Matcher m=Pattern.compile(regex).matcher(body);
        need(m.find(),"OWNED_BACK_FIELD_MISSING");String v=m.group(1);need(!m.find(),"OWNED_BACK_FIELD_DUPLICATE");return v;}
    private static boolean word(String text,String value){return Pattern.compile("(?<![A-Za-z0-9_.$])"+Pattern.quote(value)+"(?![A-Za-z0-9_.$])").matcher(text).find();}
    private static int num(String value){return OwnedDetachedRecentScope.number(value);}
    private static String text(byte[] raw,int maximum,String kind)throws Exception{return OwnedDetachedRecentScope.text(raw,maximum,kind);}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
