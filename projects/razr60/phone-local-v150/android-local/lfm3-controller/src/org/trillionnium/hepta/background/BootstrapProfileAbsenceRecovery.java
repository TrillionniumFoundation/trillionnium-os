package org.trillionnium.hepta.background;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Separate, read-only current-absence contract for the preserved e42 bootstrap
 * failure. No old model/retirement receipt is manufactured. A serialized proof
 * grants no action or acknowledgement; the App additionally owns the real checker
 * Process, durable receipt and exact journal compare-and-remove. */
public final class BootstrapProfileAbsenceRecovery {
    public static final String REQUEST_SCHEMA="hepta.profile-bootstrap-absence-request.v1";
    public static final String SCHEMA="hepta.profile-bootstrap-current-absence.v1";
    public static final String SOURCE="fresh_bootstrap_failure_absence_after_preserved_upgrade";
    public static final String TASK="e42b1887b1634cef8903c3568a053eeb";
    public static final String GENERATION="c53435cb-9c5c-4d69-811b-2084f1800c42";
    public static final String OWNER="cffb76bb3fb79aac818c5fc7fd43cd1c06eb9e440b4ffa609b975f6a4cb70021";
    public static final String CONTROLLER="org.trillionnium.hepta.local";
    public static final String JOURNAL="background-session.active.json",CONTROL="control-session.json",LATCH="control-session.interrupted.json";
    public static final String OLD_CONTROL_SHA="eb1530a9d4b58e070476bbb12e6a68e8e63ccd53defd98e41136bd3d99ceac4d";
    public static final String ORIGIN_CONTROL="session-recovery/control-session.json."+OLD_CONTROL_SHA+".json";
    public static final String FACTS_SHA="fb187c2dcefc0f76d4267c6e2ef92c7c4943af80d307f05aeed5f3ff503be831";
    public static final int OWNER_UID=10481,VERSION=87,MAX_ORIGINAL=1048576,MAX_BUNDLE=2097152,MAX_MANIFEST=65536,MAX_WIRE=65536,MAX_OUTPUT=8388608;
    public static final long LIMIT_MS=12000,SOCKET_INODE=138115730;
    private static final Map<String,String> PINNED;
    private static final Map<String,Integer> SIZES;
    private static final Set<String> PATHS,TASK_MEMBERS;
    static {
        TreeMap<String,String> p=new TreeMap<String,String>();TreeMap<String,Integer> s=new TreeMap<String,Integer>();
        pin(p,s,"background-session.active.json",3639,"c484d477df1c957cf8669ac6abeededf1198286ddc2bbe3c6261ff30129b3ea2");
        pin(p,s,"session-recovery/control-session.json.eb1530a9d4b58e070476bbb12e6a68e8e63ccd53defd98e41136bd3d99ceac4d.json",11482,"eb1530a9d4b58e070476bbb12e6a68e8e63ccd53defd98e41136bd3d99ceac4d");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/background-binding.json",8659,"41656f29a60e5c8a3c652f41c4e12ab09eea8a2fc5c2410b76dfa6a64d3cc8eb");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/background-bootstrap.json",22788,"c15046099563005001a272fdc75fac5b46124df2b38152a317b03d8185eb4030");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/background-broker-c53435cb-9c5c-4d69-811b-2084f1800c42.bin",5401,"7d3c5664420128a4c98449b45a54446a43f2fddfe9d215a00a549dec7d10da3c");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/background-broker-c53435cb-9c5c-4d69-811b-2084f1800c42.json",864,"26b6664557bb409ad90abea6ec23891a0ea0a0a146734b72bf63c0012eb5673c");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/background-cleanup.json",22913,"04dcef13d6b6eea3143f6a541f2bc6fededc5ff2cef791c25abda1b3d7e2aea6");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/owner.json",11009,"245b03ae5172127d5ea8aece3315aea15c78f944e8595c80b4374d88fe701aa5");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/result.json",60383,"9c8326df7931ee92c585716d036cb542d39c07b36c0f4494be4b7ba85fb605db");
        pin(p,s,"control-tasks/e42b1887b1634cef8903c3568a053eeb/scope-binding.json",1203,"45b800ce58535eda5e19b49ff4384806ea7afcf2db54d635a22bae2abf05614b");
        pin(p,s,"session-recovery/retained-cleanup-keys/c53435cb-9c5c-4d69-811b-2084f1800c42.json",492,"91a7fa6661b449cfee2891b4ea272e866c07da07de08c0ecbaee9e277849f447");
        String t="control-tasks/"+TASK+"/";
        PINNED=Collections.unmodifiableMap(p);SIZES=Collections.unmodifiableMap(s);
        TreeSet<String> all=new TreeSet<String>(p.keySet());all.add(CONTROL);all.add(LATCH);PATHS=Collections.unmodifiableSet(all);
        TreeSet<String> members=new TreeSet<String>();for(String path:p.keySet())if(path.startsWith(t))members.add(path.substring(t.length()));
        TASK_MEMBERS=Collections.unmodifiableSet(members);
    }
    private BootstrapProfileAbsenceRecovery(){}
    private static void pin(Map<String,String> p,Map<String,Integer>s,String path,int bytes,String sha){p.put(path,sha);s.put(path,bytes);}
    public static Set<String> paths(){return PATHS;}
    public static Set<String> taskFiles(){return TASK_MEMBERS;}
    public static int limit(String path)throws Exception{need(PATHS.contains(path),"BOOTSTRAP_APP_UNKNOWN_PATH");return CONTROL.equals(path)||LATCH.equals(path)||ORIGIN_CONTROL.equals(path)?65536:MAX_ORIGINAL;}
    public static void requireFixed(String path,byte[] bytes)throws Exception{
        need(bytes!=null&&bytes.length>0&&bytes.length<=limit(path),"BOOTSTRAP_APP_FILE_BOUND");
        if(PINNED.containsKey(path))need(bytes.length==SIZES.get(path)&&PINNED.get(path).equals(ProfileIdentity.sha(bytes)),"BOOTSTRAP_APP_ORIGINAL_CHANGED");
    }
    public static final class Manifest {
        public final int ownerUid,boot;
        public final long started,deadline;
        public final String requestId,taskId,sha256;
        private final String text;
        private Manifest(JSONObject j)throws Exception{
            keys(j,"schema","owner_uid","request_id","task_id","started_elapsed_ms","boot_count","current_controller","origin_summary","authorization_facts_sha256","files","task_membership");
            eq(j,"schema",REQUEST_SCHEMA);eq(j,"task_id",TASK);eq(j,"origin_summary",ORIGIN_CONTROL);eq(j,"authorization_facts_sha256",FACTS_SHA);
            ownerUid=(int)number(j,"owner_uid");need(number(j,"owner_uid")==OWNER_UID,"BOOTSTRAP_APP_UID");
            long b=number(j,"boot_count");need(b>=0&&b<=Integer.MAX_VALUE,"BOOTSTRAP_APP_BOOT");boot=(int)b;
            requestId=string(j,"request_id");taskId=TASK;started=number(j,"started_elapsed_ms");
            need(ProfileIdentity.uuid(requestId)&&started>=0&&started<=Long.MAX_VALUE-LIMIT_MS,"BOOTSTRAP_APP_REQUEST");deadline=started+LIMIT_MS;
            JSONObject controller=j.getJSONObject("current_controller");PublicProfileAbsenceRecovery.requireController(controller,ownerUid);
            need(number(controller,"version_code")==VERSION,"BOOTSTRAP_APP_VERSION");
            JSONObject files=j.getJSONObject("files");need(keySet(files).equals(PATHS),"BOOTSTRAP_APP_FILE_SET");long total=0;
            for(String path:PATHS){JSONObject d=files.getJSONObject(path);requireDescriptor(d,ownerUid,limit(path));
                need(number(d,"bytes")>0,"BOOTSTRAP_APP_EMPTY_ORIGINAL");
                if(PINNED.containsKey(path))need(number(d,"bytes")==SIZES.get(path)&&PINNED.get(path).equals(string(d,"sha256")),"BOOTSTRAP_APP_ORIGINAL_CHANGED");
                total+=number(d,"bytes");need(total<=MAX_BUNDLE,"BOOTSTRAP_APP_BUNDLE_BOUND");
            }
            JSONArray members=j.getJSONArray("task_membership");TreeSet<String> names=new TreeSet<String>();
            for(int i=0;i<members.length();i++)need(members.get(i) instanceof String&&names.add(members.getString(i)),"BOOTSTRAP_APP_TASK_SET");
            need(names.equals(TASK_MEMBERS),"BOOTSTRAP_APP_TASK_SET");
            text=canonical(j);need(text.getBytes(StandardCharsets.UTF_8).length<=MAX_MANIFEST,"BOOTSTRAP_APP_MANIFEST_BOUND");sha256=ProfileIdentity.sha(text);
        }
        public JSONObject json()throws Exception{return object(text.getBytes(StandardCharsets.UTF_8));}
        public JSONObject controller()throws Exception{return json().getJSONObject("current_controller");}
        public JSONObject descriptor(String path)throws Exception{need(PATHS.contains(path),"BOOTSTRAP_APP_UNKNOWN_PATH");return json().getJSONObject("files").getJSONObject(path);}
        public Set<String> paths(){return PATHS;}
        public Set<String> taskFiles(){return TASK_MEMBERS;}
        public void requireClock(long now)throws Exception{need(now>=started&&now<deadline,"BOOTSTRAP_APP_DEADLINE");}
        public String wire()throws Exception{
            ByteArrayOutputStream out=new ByteArrayOutputStream();try(GZIPOutputStream zip=new GZIPOutputStream(out)){zip.write(text.getBytes(StandardCharsets.UTF_8));}
            String wire=Base64.getEncoder().encodeToString(out.toByteArray());need(wire.length()<=MAX_WIRE,"BOOTSTRAP_APP_WIRE_BOUND");return wire;
        }
    }
    public static void requireDescriptor(JSONObject d,int uid,int limit)throws Exception{
        keys(d,"bytes","sha256","device","inode","uid","gid","mode","nlink","mtime_seconds","mtime_nanos","ctime_seconds","ctime_nanos");
        need(number(d,"gid")==uid,"BOOTSTRAP_APP_FILE_GROUP");
        JSONObject original=object(canonical(d).getBytes(StandardCharsets.UTF_8));original.remove("gid");
        PublicProfileBusinessAbsenceRecovery.requireDescriptor(original,uid,limit);
    }
    public static Manifest manifest(JSONObject j)throws Exception{return new Manifest(j);}
    public static Manifest fromWire(String wire)throws Exception{
        need(wire!=null&&wire.length()>0&&wire.length()<=MAX_WIRE,"BOOTSTRAP_APP_WIRE_BOUND");
        byte[] zipped=Base64.getDecoder().decode(wire);need(Base64.getEncoder().encodeToString(zipped).equals(wire),"BOOTSTRAP_APP_WIRE");
        ByteArrayOutputStream out=new ByteArrayOutputStream();try(GZIPInputStream in=new GZIPInputStream(new ByteArrayInputStream(zipped))){byte[] b=new byte[4096];int n;
            while((n=in.read(b))!=-1){need(out.size()+n<=MAX_MANIFEST,"BOOTSTRAP_APP_MANIFEST_BOUND");out.write(b,0,n);}}
        Manifest m=new Manifest(object(out.toByteArray()));need(Arrays.equals(out.toByteArray(),canonical(m.json()).getBytes(StandardCharsets.UTF_8))&&m.wire().equals(wire),"BOOTSTRAP_APP_WIRE");return m;
    }
    public static final class Request {
        public final Manifest manifest;
        public final BootstrapRecoveryOrigin origin;
        public final ProfileTarget target;
        public final PublicOwnGroupPolicy.Scope publicScope;
        public final int ownerUid,oldBoot,requestBoot,displayId,ownedRootTaskId,ownedLeafTaskId;
        public final long started,deadline,created,expires;
        public final String requestId,taskId,generation,ownerSha256,displayName,journalSha256,originalsSha256;
        private final Map<String,byte[]> captured;
        private Request(Manifest m,Map<String,byte[]> originals)throws Exception{
            need(m!=null&&originals!=null&&originals.keySet().equals(PATHS),"BOOTSTRAP_APP_FILE_SET");manifest=m;
            TreeMap<String,byte[]> copy=new TreeMap<String,byte[]>();for(String p:PATHS){
                byte[] raw=originals.get(p);requireFixed(p,raw);JSONObject d=m.descriptor(p);
                need(number(d,"bytes")==raw.length&&string(d,"sha256").equals(ProfileIdentity.sha(raw)),"BOOTSTRAP_APP_DESCRIPTOR_BYTES");copy.put(p,raw.clone());}
            captured=Collections.unmodifiableMap(copy);
            Map<String,byte[]> historical=new LinkedHashMap<String,byte[]>();for(String p:PINNED.keySet())historical.put(ORIGIN_CONTROL.equals(p)?CONTROL:p,copy.get(p));
            origin=BootstrapRecoveryOrigin.parse(historical);
            need(origin.taskId.equals(TASK)&&origin.generation.equals(GENERATION)&&origin.ownerSha.equals(OWNER)&&origin.ownerUid==OWNER_UID
                    &&origin.display==912&&origin.rootTask==2370&&origin.leafTask==1000145,"BOOTSTRAP_APP_FIXED_ORIGIN");
            validateStartup(object(copy.get(CONTROL)),object(copy.get(LATCH)),object(copy.get(ORIGIN_CONTROL)),origin);
            target=origin.target;publicScope=origin.scope;ownerUid=m.ownerUid;oldBoot=origin.oldBoot;requestBoot=m.boot;
            requestId=m.requestId;taskId=origin.taskId;generation=origin.generation;ownerSha256=origin.ownerSha;displayName=origin.displayName;
            started=m.started;deadline=m.deadline;created=origin.created;expires=origin.expires;displayId=origin.display;ownedRootTaskId=origin.rootTask;ownedLeafTaskId=origin.leafTask;
            journalSha256=PINNED.get(JOURNAL);originalsSha256=ProfileIdentity.sha(archiveBytes());requireFence(started,requestBoot);
        }
        public JSONObject controller()throws Exception{return manifest.controller();}
        public String wire()throws Exception{return manifest.wire();}
        public void requireFence(long now,int boot)throws Exception{manifest.requireClock(now);need(boot==requestBoot,"BOOTSTRAP_APP_BOOT_CHANGED");origin.requireExpired(boot,now);}
        public byte[] archiveBytes()throws Exception{
            ByteArrayOutputStream out=new ByteArrayOutputStream();try(DataOutputStream d=new DataOutputStream(out)){
                d.writeUTF("hepta.bootstrap-originals.v1");d.writeInt(captured.size());
                for(Map.Entry<String,byte[]> e:captured.entrySet()){d.writeUTF(e.getKey());d.writeInt(e.getValue().length);d.write(e.getValue());}}
            byte[] raw=out.toByteArray();need(raw.length<=MAX_BUNDLE,"BOOTSTRAP_APP_BUNDLE_BOUND");return raw;
        }
        public void requireRecordedLiveAbsent(ProfileTaskPolicy.Snapshot live)throws Exception{
            live.requireDedicatedEmpty(target);need(!live.allIds.contains(ownedRootTaskId)&&!live.allIds.contains(ownedLeafTaskId),"BOOTSTRAP_APP_OWNED_TASK_PRESENT");
            for(ProfileTaskPolicy.Root row:live.roots)need(row.display!=displayId,"BOOTSTRAP_APP_OWNED_DISPLAY_HAS_TASK");
            for(ProfileTaskPolicy.Leaf row:live.leaves.values())need(row.display!=displayId,"BOOTSTRAP_APP_OWNED_DISPLAY_HAS_TASK");
        }
        public void requireRecordedRecentsAbsent(String raw)throws Exception{
            PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectRecents(raw);
            need(!census.allIds.contains(ownedRootTaskId)&&!census.allIds.contains(ownedLeafTaskId),"BOOTSTRAP_APP_OWNED_RECENT_PRESENT");
            for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())need(row.root!=ownedRootTaskId&&row.root!=ownedLeafTaskId&&row.display!=displayId,"BOOTSTRAP_APP_OWNED_RECENT_LOCATION");
            ProfileTargetForeground.requireTargetAbsentRecents(raw,target);
        }
    }
    public static Request request(Manifest m,Map<String,byte[]> originals)throws Exception{return new Request(m,originals);}
    private static void validateStartup(JSONObject current,JSONObject latch,JSONObject historical,BootstrapRecoveryOrigin o)throws Exception{
        eq(current,"schema","hepta.local-session.v1");eq(current,"status","interrupted");eq(current,"task_id",o.taskId);eq(current,"instruction_sha256",o.ownerSha);
        need(same(current.get("origin"),historical.get("origin"))&&same(current.get("debug_nonce_sha256"),historical.get("debug_nonce_sha256")),"BOOTSTRAP_APP_STARTUP_IDENTITY");
        need(number(current,"app_uid")==o.ownerUid&&number(current,"updated_wall_ms")>0,"BOOTSTRAP_APP_STARTUP_OWNER");yes(current,"blocked");
        no(current,"pending","running","cleanup_known","external_model","automatic_resume","goal_independently_verified","web_helper_lease_unreleased");yes(current,"background_lease_unreleased");
        for(String k:Arrays.asList("task_authorization_sha256","task_authorization","background_request"))need(current.has(k)&&current.isNull(k),"BOOTSTRAP_APP_STARTUP_NO_ACTIVE_AUTHORITY");
        need(!current.has("steps")&&!current.has("completion_evidence")&&!current.has("session_id")&&!current.has("recovery_transaction_id"),"BOOTSTRAP_APP_STARTUP_NOT_ACKNOWLEDGED");
        JSONObject recovery=current.getJSONObject("startup_recovery");startupReason(recovery,true);
        JSONArray saved=recovery.getJSONArray("preserved_records");need(saved.length()==1,"BOOTSTRAP_APP_STARTUP_ARCHIVE_SET");
        JSONObject row=saved.getJSONObject(0);keys(row,"original_name","path","sha256","bytes");
        eq(row,"original_name",CONTROL);eq(row,"sha256",OLD_CONTROL_SHA);need(number(row,"bytes")==SIZES.get(ORIGIN_CONTROL)
                &&PublicProfileBusinessAbsenceRecovery.privatePathEnds(string(row,"path"),ORIGIN_CONTROL),"BOOTSTRAP_APP_STARTUP_ARCHIVE");
        keys(latch,"schema","blocked","cleanup_known","automatic_resume","app_uid","created_wall_ms","recovery_reason");
        eq(latch,"schema","hepta.session-interruption-latch.v1");yes(latch,"blocked");no(latch,"cleanup_known","automatic_resume");
        need(number(latch,"app_uid")==o.ownerUid&&number(latch,"created_wall_ms")>0&&number(latch,"created_wall_ms")<=number(current,"updated_wall_ms"),"BOOTSTRAP_APP_LATCH_OWNER");
        JSONObject before=latch.getJSONObject("recovery_reason");startupReason(before,false);
        JSONObject expected=object(canonical(before).getBytes(StandardCharsets.UTF_8));expected.put("interruption_latch_observed",true).put("interruption_latch_synced",true).put("preserved_records",saved);
        need(same(expected,recovery),"BOOTSTRAP_APP_STARTUP_TRANSFORM");
    }
    private static void startupReason(JSONObject r,boolean after)throws Exception{
        if(after)keys(r,"schema","decision","reason","previous_status","previous_session_sha256","read_error","interruption_latch","interruption_latch_observed","recovery_pending_barrier_observed","automatic_resume","native_cleanup_independently_observed","interruption_latch_synced","preserved_records");
        else keys(r,"schema","decision","reason","previous_status","previous_session_sha256","read_error","interruption_latch","interruption_latch_observed","recovery_pending_barrier_observed","automatic_resume","native_cleanup_independently_observed");
        eq(r,"schema","hepta.session-recovery.v1");eq(r,"decision","blocked_interrupted");eq(r,"previous_status","blocked");eq(r,"previous_session_sha256",OLD_CONTROL_SHA);eq(r,"interruption_latch",LATCH);
        need(r.has("read_error")&&r.isNull("read_error")&&string(r,"reason").length()<=256,"BOOTSTRAP_APP_STARTUP_REASON");
        no(r,"recovery_pending_barrier_observed","automatic_resume","native_cleanup_independently_observed");
        need(Boolean.valueOf(after).equals(r.get("interruption_latch_observed")),"BOOTSTRAP_APP_STARTUP_LATCH");
        if(after)yes(r,"interruption_latch_synced");
    }
    /** Complete immutable /proc/net/unix parser. This returns evidence only. */
    public static JSONObject socketAbsence(byte[] bytes,Request r)throws Exception{
        need(r!=null&&bytes!=null&&bytes.length>0&&bytes.length<=4194304,"BOOTSTRAP_APP_SOCKET_BOUND");
        String raw=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        need(raw.endsWith("\n")&&raw.indexOf('\0')<0,"BOOTSTRAP_APP_SOCKET_INCOMPLETE");String[] lines=raw.split("\n",-1);
        need(lines.length>=3&&lines[0].trim().matches("Num\\s+RefCount\\s+Protocol\\s+Flags\\s+Type\\s+St\\s+Inode\\s+Path"),"BOOTSTRAP_APP_SOCKET_HEADER");
        String endpoint="@hepta-rc-"+r.generation;int count=0;
        for(int i=1;i<lines.length-1;i++){String[] f=lines[i].trim().split("\\s+",8);
            need(f.length==7||f.length==8,"BOOTSTRAP_APP_SOCKET_ROW");need(f[0].matches("[0-9a-fA-F]+:")&&f[1].matches("[0-9a-fA-F]+")&&f[2].matches("[0-9a-fA-F]+")
                    &&f[3].matches("[0-9a-fA-F]+")&&f[4].matches("[0-9a-fA-F]+")&&f[5].matches("[0-9a-fA-F]+")&&f[6].matches("[0-9]{1,19}"),"BOOTSTRAP_APP_SOCKET_ROW");
            long inode=Long.parseLong(f[6]);need(inode>=0&&inode!=BootstrapProfileAbsenceRecovery.SOCKET_INODE,"BOOTSTRAP_APP_RECORDED_SOCKET_PRESENT");
            need(f.length!=8||!endpoint.equals(f[7]),"BOOTSTRAP_APP_RETAINED_SOCKET_PRESENT");need(++count<=65536,"BOOTSTRAP_APP_SOCKET_BOUND");
        }
        need(count>0,"BOOTSTRAP_APP_SOCKET_EMPTY");
        return new JSONObject().put("complete",true).put("bytes",bytes.length).put("sha256",ProfileIdentity.sha(bytes)).put("row_count",count)
                .put("endpoint",endpoint).put("recorded_inode",BootstrapProfileAbsenceRecovery.SOCKET_INODE).put("exact_endpoint_absent",true).put("recorded_inode_absent",true);
    }
    public static JSONObject validate(JSONObject v,Request r,long now,int boot)throws Exception{
        need(r!=null,"BOOTSTRAP_APP_REQUEST_MISSING");r.requireFence(now,boot);
        keys(v,"schema","source","request_id","task_id","generation","owner_uid","owner_sha256","journal_sha256","originals_sha256","manifest_sha256","origin","current_controller",
                "request_started_elapsed_ms","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms","old_boot_count","current_boot_count","before","after",
                "current_absence_verified","cleanup_known","foreign_dormant_history_preserved","recovery_interval_physical_unchanged",
                "historical_cleanup_known","native_app_session_created","model_generation","historical_model_exit_claimed","automatic_resume","broker_release_response","rewrites_original_task_result","acknowledges_control_session");
        eq(v,"schema",SCHEMA);eq(v,"source",SOURCE);eq(v,"request_id",r.requestId);eq(v,"task_id",r.taskId);eq(v,"generation",r.generation);eq(v,"owner_sha256",r.ownerSha256);
        eq(v,"journal_sha256",r.journalSha256);eq(v,"originals_sha256",r.originalsSha256);eq(v,"manifest_sha256",r.manifest.sha256);
        need(number(v,"owner_uid")==r.ownerUid&&same(v.getJSONObject("origin"),r.origin.evidence())&&same(v.getJSONObject("current_controller"),r.controller()),"BOOTSTRAP_APP_PROOF_BINDING");
        need(number(v,"request_started_elapsed_ms")==r.started&&number(v,"deadline_elapsed_ms")==r.deadline&&number(v,"old_boot_count")==r.oldBoot&&number(v,"current_boot_count")==boot,"BOOTSTRAP_APP_PROOF_CLOCK");
        long a=number(v,"started_elapsed_ms"),b=number(v,"finished_elapsed_ms");need(a>=r.started&&b>=a&&b<=now&&b<r.deadline,"BOOTSTRAP_APP_PROOF_CLOCK");
        yes(v,"current_absence_verified","cleanup_known","foreign_dormant_history_preserved","recovery_interval_physical_unchanged");
        no(v,"historical_cleanup_known","native_app_session_created","historical_model_exit_claimed","automatic_resume","broker_release_response","rewrites_original_task_result","acknowledges_control_session");
        need(v.has("model_generation")&&v.isNull("model_generation"),"BOOTSTRAP_APP_NO_MODEL_GENERATION");
        JSONObject first=v.getJSONObject("before"),last=v.getJSONObject("after");sample(first,r,a,b);sample(last,r,a,b);
        need(number(first,"finished_elapsed_ms")<=number(last,"started_elapsed_ms")&&same(first.getJSONObject("physical"),last.getJSONObject("physical"))
                &&number(first.getJSONObject("process"),"self_pid")==number(last.getJSONObject("process"),"self_pid")
                &&number(first.getJSONObject("process"),"self_start_ticks")==number(last.getJSONObject("process"),"self_start_ticks")
                &&string(first,"firmware_fingerprint_sha256").equals(string(last,"firmware_fingerprint_sha256")),"BOOTSTRAP_APP_TWO_INDEPENDENT_SAMPLES");
        PublicProfileRecentHistory.requireSameRecoveryEvidence(first.getJSONObject("recents"),last.getJSONObject("recents"),r.target,(number(last,"finished_elapsed_ms")-number(first,"started_elapsed_ms"))/1000+2);
        return object(canonical(v).getBytes(StandardCharsets.UTF_8));
    }
    private static void sample(JSONObject s,Request r,long begin,long end)throws Exception{
        keys(s,"started_elapsed_ms","finished_elapsed_ms","process","live","recents","displays","physical","target_sha256","firmware_fingerprint_sha256","retained_socket","recorded_process_ids_absent");
        long a=number(s,"started_elapsed_ms"),b=number(s,"finished_elapsed_ms");need(a>=begin&&b>=a&&b<=end&&r.target.sha256.equals(string(s,"target_sha256"))&&ProfileIdentity.hash(string(s,"firmware_fingerprint_sha256")),"BOOTSTRAP_APP_SAMPLE_CLOCK");
        JSONObject p=s.getJSONObject("process");Set<Integer> defunct=ProfilePrelaunchRecovery.processEvidenceKeys(p,true);
        need(!defunct.contains(8078)&&!defunct.contains(8097)&&!defunct.contains(8098),"BOOTSTRAP_APP_RECORDED_PROCESS_DEFUNCT");
        yes(p,"complete","old_creator_absent","model_worker_absent");need(number(p,"started_elapsed_ms")>=a&&number(p,"finished_elapsed_ms")>=number(p,"started_elapsed_ms")
                &&number(p,"finished_elapsed_ms")<=b&&number(p,"self_pid")>0&&number(p,"self_start_ticks")>0&&number(p,"process_count")>0&&number(p,"process_count")<=65536
                &&number(p,"inspected_count")>0&&number(p,"inspected_count")<=number(p,"process_count")&&ProfileIdentity.hash(string(p,"inventory_sha256")),"BOOTSTRAP_APP_PROCESS_SAMPLE");
        need(same(s.getJSONArray("recorded_process_ids_absent"),new JSONArray(Arrays.asList(8078,8097,8098))),"BOOTSTRAP_APP_PROCESS_IDENTITIES");
        JSONObject live=s.getJSONObject("live");keys(live,"complete","root_count","leaf_count","snapshot_sha256","target_user_id","target_task_ids","all_task_ids","recorded_owned_ids_absent","recorded_display_empty");
        yes(live,"complete","recorded_owned_ids_absent","recorded_display_empty");need(number(live,"root_count")>0&&number(live,"root_count")<=ProfileTaskPolicy.MAX_ROOTS&&number(live,"leaf_count")>=0
                &&number(live,"leaf_count")<=ProfileTaskPolicy.MAX_LEAVES&&ProfileIdentity.hash(string(live,"snapshot_sha256"))&&number(live,"target_user_id")==r.target.profile.userId
                &&live.getJSONArray("target_task_ids").length()==0,"BOOTSTRAP_APP_LIVE_SAMPLE");
        TreeSet<Long> ids=new TreeSet<Long>();JSONArray all=live.getJSONArray("all_task_ids");need(all.length()>=number(live,"root_count")&&all.length()<=number(live,"root_count")+number(live,"leaf_count"),"BOOTSTRAP_APP_LIVE_MEMBERSHIP");
        for(int i=0;i<all.length();i++){Object id=all.get(i);need(id instanceof Integer||id instanceof Long,"BOOTSTRAP_APP_TASK_ID");long n=((Number)id).longValue();need(n>0&&n<=Integer.MAX_VALUE&&ids.add(n)&&n!=r.ownedRootTaskId&&n!=r.ownedLeafTaskId,"BOOTSTRAP_APP_OWNED_TASK_PRESENT");}
        JSONObject recent=s.getJSONObject("recents");PublicProfileRecentHistory.requireSameEvidence(recent,recent,r.target);r.requireRecordedRecentsAbsent(PublicProfileRecentHistory.verifiedRawText(recent,r.target));
        JSONObject d=s.getJSONObject("displays");keys(d,"complete","count","snapshot_sha256","exact_name_absent","recorded_id_absent","including_disabled");yes(d,"complete","exact_name_absent","recorded_id_absent","including_disabled");
        need(number(d,"count")>=2&&number(d,"count")<=256&&ProfileIdentity.hash(string(d,"snapshot_sha256")),"BOOTSTRAP_APP_DISPLAY_SAMPLE");
        JSONObject f=s.getJSONObject("physical");keys(f,"schema","0","1");eq(f,"schema",PublicOwnGroupPhysicalFence.BUSINESS_RECOVERY_SCHEMA);need(ProfileIdentity.hash(string(f,"0"))&&ProfileIdentity.hash(string(f,"1")),"BOOTSTRAP_APP_PHYSICAL");
        JSONObject socket=s.getJSONObject("retained_socket");keys(socket,"complete","bytes","sha256","row_count","endpoint","recorded_inode","exact_endpoint_absent","recorded_inode_absent");
        yes(socket,"complete","exact_endpoint_absent","recorded_inode_absent");eq(socket,"endpoint","@hepta-rc-"+r.generation);
        need(number(socket,"recorded_inode")==SOCKET_INODE&&number(socket,"bytes")>0&&number(socket,"bytes")<=4194304&&ProfileIdentity.hash(string(socket,"sha256"))
                &&number(socket,"row_count")>0&&number(socket,"row_count")<=65536,"BOOTSTRAP_APP_SOCKET_SAMPLE");
    }
    public static JSONObject object(byte[] b)throws Exception{return ProfilePrelaunchRecovery.object(b);}
    public static String string(JSONObject o,String k)throws Exception{return ProfilePrelaunchRecovery.string(o,k);}
    public static long number(JSONObject o,String k)throws Exception{return ProfilePrelaunchRecovery.number(o,k);}
    public static String canonical(Object o)throws Exception{return PublicProfileBusinessAbsenceRecovery.canonical(o);}
    public static boolean same(Object a,Object b)throws Exception{return PublicProfileBusinessAbsenceRecovery.same(a,b);}
    public static void keys(JSONObject o,String... names)throws Exception{ProfilePrelaunchRecovery.keys(o,names);}
    public static void need(boolean b,String code)throws IOException{if(!b)throw new IOException(code);}
    private static void eq(JSONObject o,String k,String v)throws Exception{need(v.equals(string(o,k)),"BOOTSTRAP_APP_FIELD_"+k.toUpperCase(java.util.Locale.ROOT));}
    private static void yes(JSONObject o,String... ks)throws Exception{for(String k:ks)need(Boolean.TRUE.equals(o.get(k)),"BOOTSTRAP_APP_EXPECTED_TRUE_"+k);}
    private static void no(JSONObject o,String... ks)throws Exception{for(String k:ks)need(Boolean.FALSE.equals(o.get(k)),"BOOTSTRAP_APP_EXPECTED_FALSE_"+k);}
    private static Set<String> keySet(JSONObject o){TreeSet<String> r=new TreeSet<String>();Iterator<String> i=o.keys();while(i.hasNext())r.add(i.next());return r;}
}
