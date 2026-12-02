package org.trillionnium.hepta.background;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

public final class BootstrapAppRecoveryHost {
    interface Work {void run()throws Exception;}
    static int cases,assertions;
    static void ok(boolean b,String message){assertions++;if(!b)throw new AssertionError(message);}
    static void test(String name,Work w)throws Exception{w.run();cases++;}
    static void no(String name,Work w)throws Exception{boolean refused=false;try{w.run();}catch(Exception expected){refused=true;}ok(refused,name+" must refuse");cases++;}
    static JSONObject obj(byte[] b)throws Exception{return BootstrapProfileAbsenceRecovery.object(b);}
    static byte[] bytes(JSONObject o){return o.toString(2).getBytes(StandardCharsets.UTF_8);}
    static Map<String,byte[]> copy(Map<String,byte[]> x){Map<String,byte[]> y=new TreeMap<>();for(Map.Entry<String,byte[]> e:x.entrySet())y.put(e.getKey(),e.getValue().clone());return y;}
    static JSONObject controller()throws Exception{return new JSONObject().put("schema","hepta.recovery-controller-installation.v1").put("package",BootstrapProfileAbsenceRecovery.CONTROLLER)
        .put("user_id",0).put("uid",10481).put("source_path","/data/app/host_fixture087/owned/base.apk").put("source_bytes",123)
        .put("source_sha256",String.join("",Collections.nCopies(64,"c"))).put("version_code",87).put("signer_sha256",new JSONArray().put(String.join("",Collections.nCopies(64,"d"))));}
    static JSONObject manifest(Map<String,byte[]> files)throws Exception{
        JSONObject ds=new JSONObject();int inode=900000;
        for(Map.Entry<String,byte[]> e:files.entrySet())ds.put(e.getKey(),new JSONObject().put("bytes",e.getValue().length).put("sha256",ProfileIdentity.sha(e.getValue()))
            .put("device",65086).put("inode",++inode).put("uid",10481).put("gid",10481).put("mode",0100600).put("nlink",1).put("mtime_seconds",1795940000L).put("mtime_nanos",0)
            .put("ctime_seconds",1795940000L).put("ctime_nanos",0));
        return new JSONObject().put("schema",BootstrapProfileAbsenceRecovery.REQUEST_SCHEMA).put("owner_uid",10481).put("request_id","00000000-0000-4000-8000-000000000087")
            .put("task_id",BootstrapProfileAbsenceRecovery.TASK).put("started_elapsed_ms",1299260000L).put("boot_count",83).put("current_controller",controller())
            .put("origin_summary",BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL).put("authorization_facts_sha256",BootstrapProfileAbsenceRecovery.FACTS_SHA)
            .put("files",ds).put("task_membership",new JSONArray(BootstrapProfileAbsenceRecovery.taskFiles()));
    }
    static BootstrapProfileAbsenceRecovery.Request request(Map<String,byte[]> files)throws Exception{return BootstrapProfileAbsenceRecovery.request(BootstrapProfileAbsenceRecovery.manifest(manifest(files)),files);}
    static Map<String,byte[]> originals(Path root,JSONObject facts)throws Exception{
        Map<String,byte[]> files=new TreeMap<>();JSONObject refs=facts.getJSONObject("files");Iterator<String> it=refs.keys();
        while(it.hasNext()){String p=it.next();byte[] b=Files.readAllBytes(root.resolve(p));JSONObject ref=refs.getJSONObject(p);
            ok(b.length==ref.getInt("bytes")&&ProfileIdentity.sha(b).equals(ref.getString("sha256")),"actual complete original pin "+p);
            files.put(p.equals(BootstrapProfileAbsenceRecovery.CONTROL)?BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL:p,b);
        }
        JSONObject old=obj(files.get(BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL));
        JSONObject before=new JSONObject().put("schema","hepta.session-recovery.v1").put("decision","blocked_interrupted").put("reason","host_fixture_of_original_startup_only")
            .put("previous_status","blocked").put("previous_session_sha256",BootstrapProfileAbsenceRecovery.OLD_CONTROL_SHA).put("read_error",JSONObject.NULL)
            .put("interruption_latch",BootstrapProfileAbsenceRecovery.LATCH).put("interruption_latch_observed",false).put("recovery_pending_barrier_observed",false)
            .put("automatic_resume",false).put("native_cleanup_independently_observed",false);
        JSONObject latch=new JSONObject().put("schema","hepta.session-interruption-latch.v1").put("blocked",true).put("cleanup_known",false).put("automatic_resume",false)
            .put("app_uid",10481).put("created_wall_ms",1795940000000L).put("recovery_reason",before);
        files.put(BootstrapProfileAbsenceRecovery.LATCH,bytes(latch));
        JSONObject after=obj(bytes(before)).put("interruption_latch_observed",true).put("interruption_latch_synced",true)
            .put("preserved_records",new JSONArray().put(new JSONObject().put("original_name","control-session.json")
                .put("path","/data/user/0/"+BootstrapProfileAbsenceRecovery.CONTROLLER+"/files/"+BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL)
                .put("sha256",BootstrapProfileAbsenceRecovery.OLD_CONTROL_SHA).put("bytes",11482)));
        JSONObject current=new JSONObject().put("schema","hepta.local-session.v1").put("status","interrupted").put("task_id",BootstrapProfileAbsenceRecovery.TASK)
            .put("origin",old.get("origin")).put("instruction_sha256",BootstrapProfileAbsenceRecovery.OWNER).put("debug_nonce_sha256",old.get("debug_nonce_sha256"))
            .put("task_authorization_sha256",JSONObject.NULL).put("task_authorization",JSONObject.NULL).put("background_request",JSONObject.NULL)
            .put("app_uid",10481).put("updated_wall_ms",1795940000001L).put("pending",false).put("running",false).put("blocked",true).put("cleanup_known",false)
            .put("external_model",false).put("automatic_resume",false).put("goal_independently_verified",false)
            .put("background_lease_unreleased",true).put("web_helper_lease_unreleased",false).put("startup_recovery",after);
        files.put(BootstrapProfileAbsenceRecovery.CONTROL,bytes(current));return files;
    }
    static ProfileTaskPolicy.Root row(int id,int display,int user,int[] child,int[] users,String[] names)throws Exception{
        int[][] bounds=new int[child.length][4];for(int[] b:bounds){b[2]=100;b[3]=100;}
        return new ProfileTaskPolicy.Root(id,display,user,0,false,null,null,child,users,names,bounds);
    }
    static ProfileTaskPolicy.Snapshot live(ProfileTaskPolicy.Root... rows)throws Exception{return new ProfileTaskPolicy.Snapshot(Arrays.asList(rows));}
    public static void main(String[] args)throws Exception{
        Path raw=Paths.get(args[0]);JSONObject facts=obj(Files.readAllBytes(Paths.get(args[1])));
        Map<String,byte[]> base=originals(raw.resolve("private"),facts);BootstrapProfileAbsenceRecovery.Request r=request(base);
        test("full_actual_eleven_plus_explicit_counterfactual_startup",()->{ok(base.size()==13,"13 current paths");ok(r.origin.rootTask==2370&&r.origin.leafTask==1000145,"actual tree");ok(r.origin.evidence().isNull("model_generation"),"no fabricated native model");});
        test("complete_current_manifest_wire_roundtrip",()->{BootstrapProfileAbsenceRecovery.Manifest round=BootstrapProfileAbsenceRecovery.fromWire(r.wire());ok(round.sha256.equals(r.manifest.sha256),"whole canonical wire");
            ok(Arrays.equals(BootstrapProfileAbsenceRecovery.request(round,base).archiveBytes(),r.archiveBytes()),"complete archive stable");});
        for(String path:BootstrapProfileAbsenceRecovery.paths())if(!path.equals(BootstrapProfileAbsenceRecovery.CONTROL)&&!path.equals(BootstrapProfileAbsenceRecovery.LATCH)){
            final String p=path;no("actual_original_one_byte_"+p,()->{Map<String,byte[]> m=copy(base);byte[] b=m.get(p);b[b.length-1]^=1;request(m);});
        }
        for(String k:new String[]{"running","pending","cleanup_known","automatic_resume","external_model","web_helper_lease_unreleased"}){
            final String key=k;no("startup_"+key,()->{Map<String,byte[]> m=copy(base);m.put(BootstrapProfileAbsenceRecovery.CONTROL,bytes(obj(m.get(BootstrapProfileAbsenceRecovery.CONTROL)).put(key,true)));request(m);});
        }
        no("startup_blocked_false",()->{Map<String,byte[]> m=copy(base);m.put(BootstrapProfileAbsenceRecovery.CONTROL,bytes(obj(m.get(BootstrapProfileAbsenceRecovery.CONTROL)).put("blocked",false)));request(m);});
        no("startup_new_task_authority",()->{Map<String,byte[]> m=copy(base);m.put(BootstrapProfileAbsenceRecovery.CONTROL,bytes(obj(m.get(BootstrapProfileAbsenceRecovery.CONTROL)).put("task_authorization",new JSONObject())));request(m);});
        no("startup_archive_alias",()->{Map<String,byte[]> m=copy(base);JSONObject c=obj(m.get(BootstrapProfileAbsenceRecovery.CONTROL));c.getJSONObject("startup_recovery").getJSONArray("preserved_records").getJSONObject(0).put("path","/sdcard/control-session.json");m.put(BootstrapProfileAbsenceRecovery.CONTROL,bytes(c));request(m);});
        no("latch_differs_from_startup_producer",()->{Map<String,byte[]> m=copy(base);JSONObject c=obj(m.get(BootstrapProfileAbsenceRecovery.LATCH));c.getJSONObject("recovery_reason").put("reason","different");m.put(BootstrapProfileAbsenceRecovery.LATCH,bytes(c));request(m);});
        no("missing_original",()->{Map<String,byte[]> m=copy(base);m.remove(BootstrapProfileAbsenceRecovery.ORIGIN_CONTROL);request(m);});
        no("extra_original_or_marker",()->{Map<String,byte[]> m=copy(base);m.put("native-app-retired.json","{}".getBytes(StandardCharsets.UTF_8));request(m);});
        no("old_version_identity",()->{JSONObject m=manifest(base);m.getJSONObject("current_controller").put("version_code",86);BootstrapProfileAbsenceRecovery.manifest(m);});
        no("unknown_manifest_field",()->{BootstrapProfileAbsenceRecovery.manifest(manifest(base).put("permission",true));});
        no("native_receipt_instead_of_origin",()->{BootstrapProfileAbsenceRecovery.manifest(manifest(base).put("schema","hepta.public-profile-business-absence-request.v1"));});
        for(String k:new String[]{"uid","gid","mode","nlink","mtime_nanos"}){
            final String key=k;no("descriptor_"+key,()->{JSONObject m=manifest(base);m.getJSONObject("files").getJSONObject(BootstrapProfileAbsenceRecovery.JOURNAL).put(key,(key.equals("uid")||key.equals("gid"))?10482:key.equals("mode")?0100666:key.equals("nlink")?2:1000000000L);BootstrapProfileAbsenceRecovery.manifest(m);});
        }
        no("wrong_boot",()->{r.requireFence(r.started,84);});no("deadline",()->{r.requireFence(r.deadline,83);});no("pre_request",()->{r.requireFence(r.started-1,83);});
        ProfileTaskPolicy.Root physical=row(1,0,0,new int[0],new int[0],new String[0]);
        test("empty_target_full_global",()->{r.requireRecordedLiveAbsent(live(physical,row(2,1,0,new int[0],new int[0],new String[0])));ok(true,"full target empty");});
        no("old_root_reused_physical",()->r.requireRecordedLiveAbsent(live(physical,row(2370,0,0,new int[0],new int[0],new String[0]))));
        no("old_leaf_reused_foreign",()->r.requireRecordedLiveAbsent(live(row(1,0,0,new int[]{1000145},new int[]{0},new String[]{"com.example.app/.Main"}))));
        no("old_display_has_foreign_root",()->r.requireRecordedLiveAbsent(live(physical,row(22,912,0,new int[0],new int[0],new String[0]))));
        no("managed_foreign_root",()->r.requireRecordedLiveAbsent(live(physical,row(22,8,10,new int[0],new int[0],new String[0]))));
        String actualRecent=new String(Files.readAllBytes(raw.resolve("recents.raw")),StandardCharsets.UTF_8);
        no("actual_still_live_owned_recent",()->r.requireRecordedRecentsAbsent(actualRecent));
        byte[] sockets=Files.readAllBytes(raw.resolve("sockets.raw"));
        ok(sockets.length==1673641&&ProfileIdentity.sha(sockets).equals("2728ad9e71b02e1a804b52c2f641f72a3259063e79a4bd334bc781be9acd60fb"),"actual complete sockets pin");
        no("actual_retained_socket_still_present",()->BootstrapProfileAbsenceRecovery.socketAbsence(sockets,r));
        String source=new String(sockets,StandardCharsets.UTF_8),endpoint="@hepta-rc-"+r.generation;StringBuilder absent=new StringBuilder();int removed=0;
        for(String line:source.split("\n",-1)){if(line.endsWith(endpoint)){removed++;continue;}if(!line.isEmpty())absent.append(line).append('\n');}
        ok(removed==1,"only explicit counterfactual socket fixture removes one line");
        final byte[] hypothetical=absent.toString().getBytes(StandardCharsets.UTF_8);
        test("counterfactual_complete_four_mib_socket_parse",()->{JSONObject e=BootstrapProfileAbsenceRecovery.socketAbsence(hypothetical,r);ok(e.getBoolean("exact_endpoint_absent")&&e.getInt("bytes")>1048576,"full >1MiB parser, not a device claim");});
        no("socket_truncated",()->BootstrapProfileAbsenceRecovery.socketAbsence(Arrays.copyOf(hypothetical,hypothetical.length-1),r));
        no("socket_unknown_header",()->BootstrapProfileAbsenceRecovery.socketAbsence(("BAD\n"+absent.substring(absent.indexOf("\n")+1)).getBytes(StandardCharsets.UTF_8),r));
        no("socket_recorded_inode_different_name",()->BootstrapProfileAbsenceRecovery.socketAbsence((absent.toString()+"00000000: 00000002 00000000 00010000 0001 01 138115730 @foreign\n").getBytes(StandardCharsets.UTF_8),r));
        no("socket_exact_endpoint_new_inode",()->BootstrapProfileAbsenceRecovery.socketAbsence((absent.toString()+"00000000: 00000002 00000000 00010000 0001 01 999999999 "+endpoint+"\n").getBytes(StandardCharsets.UTF_8),r));
        System.out.println(new JSONObject().put("schema","hepta.bootstrap-app-recovery-host.v1").put("passed",true).put("cases",cases).put("assertions",assertions)
            .put("actual_eleven_files_verified",11).put("actual_current_socket_and_recents_refused",true).put("startup_and_absence_positive_fixtures_are_counterfactual",true)
            .put("phone_operations",0).put("app_or_native_executed",false).put("device_cleanup_claimed",false).toString());
    }
}
