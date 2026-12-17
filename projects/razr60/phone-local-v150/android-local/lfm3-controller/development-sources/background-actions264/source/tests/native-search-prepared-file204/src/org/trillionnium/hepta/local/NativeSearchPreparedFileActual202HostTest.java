package org.trillionnium.hepta.local;

import android.os.SystemClock;
import android.system.Os;
import android.system.OsConstants;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Executes the real production file writer, complete sealed-receipt reader,
 * comparator and publication age checks. Android syscalls are HOST carriers
 * backed by real Linux fd/files; clocks inject only recorded costs. Fresh
 * window checks and reordered census clocks are explicitly HOST scenarios. */
public final class NativeSearchPreparedFileActual202HostTest {
    static final String PREFIX="956628024df443558b204b99f1099e40";
    static final String[] NAMES={PREFIX+"-native-search-planning.json",PREFIX+"-native-search-planning-publication-replacement-1.json"};
    static final String[] SHAS={"81028f3486462f2c73295b487e49eefb39497a0269b9b998ee606d0d60adae45","f5d3df68b27371e326f0b5209e8d8df50bc175affcd9e30dca0216b451816e2d"};
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final List<Map<String,Object>> replay=new ArrayList<Map<String,Object>>();
    static int assertions;static Map<String,Object> active;static Path output,fixtures;
    static byte[][] originals=new byte[2][];static JSONObject[] originalJson=new JSONObject[2],attempts=new JSONObject[2];
    interface Action {void run()throws Exception;}
    static void check(boolean value,String detail){assertions++;if(!value)throw new AssertionError(detail);}
    static void run(String name,Action action)throws Exception{
        Os.reset();SystemClock.setNanos(1000000000L);int before=assertions;
        active=new LinkedHashMap<String,Object>();active.put("case",name);cases.add(active);
        action.run();check(Os.openCount()==0,"all HOST descriptors drained");
        active.put("assertions",assertions-before);active.put("passed",true);
    }
    static void ioReject(Action action,String message)throws Exception{
        boolean rejected=false;
        try{action.run();}catch(IOException|android.system.ErrnoException expected){rejected=true;}
        check(rejected,message);
    }
    static void planningReject(Action action,String message)throws Exception{
        boolean rejected=false;try{action.run();}catch(IllegalArgumentException expected){rejected=true;}
        check(rejected,message);
    }
    static String sha(byte[] raw)throws Exception{
        StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();
    }
    static Path directory(String name)throws Exception{
        Path p=output.resolve(name);Files.createDirectory(p,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));return p;
    }
    static File path(Path dir){return dir.resolve(NAMES[0]).toFile();}
    static long stage(JSONObject attempt,String wanted)throws Exception{
        JSONArray rows=attempt.getJSONObject("private_file_write_stages").getJSONArray("stages");
        for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);if(wanted.equals(row.getString("stage"))){
            check(row.getBoolean("returned")&&row.getBoolean("completed"),"actual stage returned");return row.getLong("elapsed_ns");}}
        throw new AssertionError("missing actual stage");
    }
    static NativeSearchPlanning.EventMark mark(JSONObject value)throws Exception{return NativeSearchPlanning.EventMark.read(NativeSearchPlanning.map(value));}
    static Map<String,Object> binding(int ordinal)throws Exception{return NativeSearchPlanning.map(originalJson[ordinal].getJSONObject("binding"));}
    static NativeSearchPlanning.WindowCheck window(NativeSearchPlanning planning,long start,long end,
            NativeSearchPlanning.EventMark watermark,boolean foreign)throws Exception{
        // The late actual privileged window objects were not retained in the
        // failed artifact. This explicitly labelled HOST carrier keeps all
        // complete window/owner identity from B and gives it test-only clocks.
        JSONObject facts=NativeSearchPlanning.json(planning.context.secondWindowFacts);
        JSONObject owner=facts.getJSONObject("profile_window");
        owner.put("observed_elapsed_ms",start).put("expires_elapsed_ms",end+4000);
        owner.put("proof_id","10000000-0000-4000-8000-000000000204");
        owner.put("proof_sha256",sha("HOST-only-current-window-carrier".getBytes(StandardCharsets.UTF_8)));
        if(foreign)owner.put("full_uid",1010486);
        return new NativeSearchPlanning.WindowCheck(NativeSearchPlanning.map(facts),start,end,watermark,watermark);
    }
    static NativeSearchPlanning readExact(File p,byte[] expected,long persisted,int ordinal,
            NativeSearchPlanningFile prepared)throws Exception{
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(p,NativeSearchPlanning.MAX_BYTES,true);
        if(prepared!=null)prepared.requireReadback(read);
        check(Arrays.equals(expected,read.bytes),"complete fresh content read back byte exactly");
        check(sha(expected).equals(sha(read.bytes)),"fresh content hash matches the encoded receipt");read.unchangedPath();
        return NativeSearchPlanning.fromSealedBytes(read.bytes,sha(expected),binding(ordinal),persisted);
    }
    static void oldFailure(int ordinal)throws Exception{
        JSONObject a=attempts[ordinal];long delay=stage(a,"directory_fsync"),fileDelay=stage(a,"file_fsync");
        Path d=directory("old-order-"+ordinal);File p=d.resolve(NAMES[ordinal]).toFile();
        SystemClock.setNanos(a.getLong("write_started_elapsed_ms")*1000000L);Os.directoryDelayNanos=delay;Os.fileDelayNanos=fileDelay;
        MobiMindPrivateFiles.WriteTrace trace=MobiMindPrivateFiles.beginWriteTrace();
        try{MobiMindPrivateFiles.writeNew(p,originals[ordinal]);}finally{MobiMindPrivateFiles.finishWriteTrace(trace);}
        long persisted=a.getLong("persisted_elapsed_ms");SystemClock.advanceTo(persisted*1000000L);
        NativeSearchPlanning planning=readExact(p,originals[ordinal],persisted,ordinal,null);
        long now=a.getLong("capture_expired_elapsed_ms");NativeSearchPlanning.EventMark water=mark(a.getJSONObject("rejected_watermark"));
        NativeSearchPlanning.WindowCheck current=window(planning,a.getLong("window_started_elapsed_ms"),a.getLong("window_completed_elapsed_ms"),water,false);
        boolean expired=false;
        try{planning.published(now,water,current);}catch(NativeSearchPlanning.PublicationCaptureExpired expected){expired=true;
            check(expected.planning==planning&&expected.observedElapsed==now,"actual production typed age refusal retains exact receipt");}
        check(expired,"historical age failure must remain rejected");
        check(now-planning.capturedElapsed==(ordinal==0?6077:2254),"actual historical capture age unchanged");
        check(now<planning.timing.requestDeadline,"historical request had remaining time");
        JSONObject t=new JSONObject(trace.evidence());check(stage(new JSONObject().put("private_file_write_stages",t),"directory_fsync")==delay,"actual recorded directory delay injected exactly");
        check(Os.events.indexOf("write:file")<Os.events.indexOf("fsync:directory"),"old directory durability is after fresh content");
        Map<String,Object> evidence=new LinkedHashMap<String,Object>();evidence.put("case","old-order-"+ordinal);evidence.put("source_sha256",SHAS[ordinal]);
        evidence.put("age_ms",now-planning.capturedElapsed);evidence.put("directory_delay_ns",delay);evidence.put("outcome","PublicationCaptureExpired");
        evidence.put("late_window", "explicit HOST carrier; actual late window object was not retained");replay.add(evidence);
    }
    static byte[] freshClockCarrier(int ordinal,long shift)throws Exception{
        JSONObject actual=new JSONObject(new String(originals[ordinal],StandardCharsets.UTF_8));JSONObject time=actual.getJSONObject("timing");
        String[] fields={"first_read_started_elapsed_ms","first_read_completed_elapsed_ms","first_census_captured_elapsed_ms",
                "second_read_started_elapsed_ms","second_read_completed_elapsed_ms","second_census_captured_elapsed_ms","sealed_elapsed_ms"};
        for(String key:fields)time.put(key,time.getLong(key)+shift);
        actual.getJSONObject("first").getJSONObject("envelope").put("captured_elapsed_ms",time.getLong("first_census_captured_elapsed_ms"));
        actual.getJSONObject("second").getJSONObject("envelope").put("captured_elapsed_ms",time.getLong("second_census_captured_elapsed_ms"));
        JSONObject context=actual.getJSONObject("source_context");
        for(String key:new String[]{"first_window_facts","second_window_facts"}){
            JSONObject owner=context.getJSONObject(key).getJSONObject("profile_window");
            owner.put("observed_elapsed_ms",owner.getLong("observed_elapsed_ms")+shift);
            owner.put("expires_elapsed_ms",owner.getLong("expires_elapsed_ms")+shift);
            owner.put("proof_id",key.startsWith("first")?"20000000-0000-4000-8000-000000000204":"30000000-0000-4000-8000-000000000204");
            owner.put("proof_sha256",sha(("HOST-retimed-"+ordinal+"-"+key).getBytes(StandardCharsets.UTF_8)));
        }
        NativeSearchPlanning.Timing timing=NativeSearchPlanning.Timing.read(NativeSearchPlanning.map(time));
        return NativeSearchPlanning.encode(actual.getString("observation_id"),
                NativeSearchPlanning.readSnapshot(NativeSearchPlanning.map(actual.getJSONObject("first"))),
                NativeSearchPlanning.readSnapshot(NativeSearchPlanning.map(actual.getJSONObject("second"))),binding(ordinal),timing,
                NativeSearchPlanning.CaptureContext.read(NativeSearchPlanning.map(context)));
    }
    static void newOrder(int ordinal)throws Exception{
        JSONObject a=attempts[ordinal];long delay=stage(a,"directory_fsync"),shift=(delay+999999L)/1000000L;
        Os.directoryDelayNanos=delay;SystemClock.setNanos(a.getLong("worker_started_elapsed_ms")*1000000L);
        Path d=directory("prepared-order-"+ordinal);File p=d.resolve(NAMES[ordinal]).toFile();
        NativeSearchPlanningFile prepared=NativeSearchPlanningFile.prepare(p);
        check(Files.size(p.toPath())==0&&Os.openCount()==2,"private prepared file is empty with exact held file/parent descriptors");
        check(!Boolean.TRUE.equals(prepared.evidence().get("content_committed")),"empty inode is not committed evidence");
        byte[] fresh=freshClockCarrier(ordinal,shift);JSONObject encoded=new JSONObject(new String(fresh,StandardCharsets.UTF_8));
        long freshFirst=encoded.getJSONObject("timing").getLong("first_read_started_elapsed_ms");
        check(SystemClock.elapsedRealtime()<freshFirst,"directory durability completed before the first fresh HOST census");
        check(encoded.getJSONObject("timing").getLong("request_started_elapsed_ms")==originalJson[ordinal].getJSONObject("timing").getLong("request_started_elapsed_ms")
                &&encoded.getJSONObject("timing").getLong("request_deadline_elapsed_ms")==originalJson[ordinal].getJSONObject("timing").getLong("request_deadline_elapsed_ms"),"original request and deadline never extended");
        long seal=encoded.getJSONObject("timing").getLong("sealed_elapsed_ms");
        SystemClock.advanceTo((seal+(a.getLong("encode_completed_elapsed_ms")-a.getLong("encode_started_elapsed_ms")))*1000000L);
        Os.fileDelayNanos=stage(a,"file_fsync");prepared.writeOnce(fresh);
        long persisted=a.getLong("persisted_elapsed_ms");SystemClock.advanceTo(persisted*1000000L);
        NativeSearchPlanning planning=readExact(p,fresh,persisted,ordinal,prepared);
        long now=a.getLong("capture_expired_elapsed_ms");NativeSearchPlanning.EventMark water=mark(a.getJSONObject("rejected_watermark"));
        NativeSearchPlanning published=planning.published(now,water,window(planning,a.getLong("window_started_elapsed_ms"),a.getLong("window_completed_elapsed_ms"),water,false));
        check(published.publication!=null&&published.capturedElapsed==planning.capturedElapsed,"publication retains its own new HOST census capture clock");
        check(now-planning.capturedElapsed<=2000,"unchanged two-second age gate satisfied without refreshing B after encoding");
        check(!sha(fresh).equals(SHAS[ordinal]),"HOST fresh clock scenario is separately encoded, never labelled as historical original");
        check(Os.events.indexOf("fsync:directory")<Os.events.indexOf("write:file"),"durable directory entry precedes fresh content write");
        check(Collections.frequency(Os.events,"fsync:directory")==1&&Collections.frequency(Os.events,"fsync:content")==1,"one prior directory fsync and one new-content fsync");
        check(Boolean.TRUE.equals(prepared.evidence().get("content_readback_identity_verified")),"new complete readback inode bound to written fd");
        check(Boolean.TRUE.equals(prepared.evidence().get("descriptors_closed")),"both owned descriptors drained");
        check(NativeSearchPlanning.equal(planning.binding,binding(ordinal)),"original actual owner/task/profile binding retained");
        check(Boolean.FALSE.equals(published.evidence().get("generic_action_authority"))&&Boolean.FALSE.equals(published.evidence().get("completion_authority")),"planning is not action or completion authority");
        Map<String,Object> evidence=new LinkedHashMap<String,Object>();evidence.put("case","prepared-order-"+ordinal);
        evidence.put("original_sha256",SHAS[ordinal]);evidence.put("HOST_reordered_receipt_sha256",sha(fresh));evidence.put("HOST_fresh_census_clock_shift_ms",shift);
        evidence.put("source_nodes_and_binding","actual complete A/B trees; fresh clocks and window proofs are explicit HOST carriers");
        evidence.put("directory_delay_ns",delay);evidence.put("age_ms",now-planning.capturedElapsed);evidence.put("prepared_file",prepared.evidence());replay.add(evidence);
        check(Arrays.equals(Files.readAllBytes(fixtures.resolve(NAMES[ordinal])),originals[ordinal]),"original failed evidence unchanged");
    }
    static void fileGuards()throws Exception{
        run("preexisting receipt cannot be reused",()->{Path d=directory("existing");File p=path(d);Files.write(p.toPath(),originals[0]);
            ioReject(()->NativeSearchPlanningFile.prepare(p),"create-only collision rejects");check(Arrays.equals(Files.readAllBytes(p.toPath()),originals[0]),"existing original unchanged");});
        run("symlink target rejects before creation",()->{Path d=directory("symlink");Path target=d.resolve("other");Files.write(target,new byte[]{7});File p=path(d);Files.createSymbolicLink(p.toPath(),target);
            ioReject(()->NativeSearchPlanningFile.prepare(p),"symlink cannot become prepared receipt");check(Files.readAllBytes(target)[0]==7,"symlink target unchanged");});
        run("prepared inode replacement rejects before content",()->{Path d=directory("replace");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);
            Files.move(p.toPath(),d.resolve("original-empty"));Files.write(p.toPath(),new byte[0]);Files.setPosixFilePermissions(p.toPath(),PosixFilePermissions.fromString("rw-------"));
            ioReject(()->f.writeOnce(originals[0]),"replaced inode rejects");check(Os.totalWritten==0,"no content sent to old or replacement inode");});
        run("parent inode replacement rejects",()->{Path d=directory("parent");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);
            Path moved=output.resolve("parent-moved");Files.move(d,moved);Files.createDirectory(d);Files.write(p.toPath(),new byte[0]);
            ioReject(()->f.writeOnce(originals[0]),"replaced parent rejects");check(Os.totalWritten==0,"no content after parent replacement");});
        run("hard-linked preparation rejects",()->{Path d=directory("hardlink");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);Files.createLink(d.resolve("extra-link"),p.toPath());
            ioReject(()->f.writeOnce(originals[0]),"multiple links reject");check(Os.totalWritten==0,"no content with extra link");});
        run("changed mode rejects",()->{Path d=directory("mode");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);Files.setPosixFilePermissions(p.toPath(),PosixFilePermissions.fromString("rw-r--r--"));
            ioReject(()->f.writeOnce(originals[0]),"mode changed rejects");check(Os.totalWritten==0,"no content after permissions change");});
        run("nonempty preparation rejects",()->{Path d=directory("nonempty");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);Files.write(p.toPath(),new byte[]{1});
            ioReject(()->f.writeOnce(originals[0]),"changed empty inode rejects");check(Os.totalWritten==0,"no truncation or second write");});
        run("cancelled empty preparation is not reusable",()->{Path d=directory("cancel");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);f.close();
            ioReject(()->f.writeOnce(originals[0]),"cancelled fd rejects");ioReject(()->NativeSearchPlanningFile.prepare(p),"abandoned path is create-only and never reused");
            check(Files.size(p.toPath())==0&&!Boolean.TRUE.equals(f.evidence().get("content_committed")),"cancel residue remains explicitly unpublished");
            planningReject(()->NativeSearchPlanning.fromSealedBytes(Files.readAllBytes(p.toPath()),sha(new byte[0]),binding(0),1),"empty file cannot be consumed as planning");});
        run("null content consumes preparation without publishing",()->{Path d=directory("null");NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(path(d));ioReject(()->f.writeOnce(null),"null content rejects");
            ioReject(()->f.writeOnce(originals[0]),"failed first attempt cannot retry");check(Os.totalWritten==0,"no null content IO");});
        run("over-bound content rejects before any byte",()->{Path d=directory("bound");NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(path(d));
            ioReject(()->f.writeOnce(new byte[NativeSearchPlanning.MAX_BYTES+1]),"over-bound receipt rejects");check(Os.totalWritten==0,"maximum retained");});
        run("partial short write is unpublished and nonretryable",()->{Path d=directory("partial");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);Os.zeroAfterBytes=37;
            ioReject(()->f.writeOnce(originals[0]),"short write rejects");check(Files.size(p.toPath())==37&&!Boolean.TRUE.equals(f.evidence().get("content_committed")),"partial original not published");
            ioReject(()->f.writeOnce(originals[0]),"partial write cannot replay");});
        run("directory fsync failure does not prepare",()->{Path d=directory("directory-failure");File p=path(d);Os.failDirectorySync=true;
            ioReject(()->NativeSearchPlanningFile.prepare(p),"directory persistence failure rejects");check(Files.size(p.toPath())==0&&Os.totalWritten==0,"only uncommitted empty residue");});
        run("new content fsync remains mandatory",()->{Path d=directory("content-failure");NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(path(d));Os.failContentSync=true;
            ioReject(()->f.writeOnce(originals[0]),"new file fsync failure rejects");check(!Boolean.TRUE.equals(f.evidence().get("content_committed")),"directory durability cannot substitute new content durability");});
        run("close uncertainty cannot publish",()->{Path d=directory("close-failure");NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(path(d));Os.failCloseAfterRealClose=true;
            ioReject(()->f.writeOnce(originals[0]),"close error rejects");check(!Boolean.TRUE.equals(f.evidence().get("content_committed"))&&!Boolean.TRUE.equals(f.evidence().get("descriptors_closed")),"failed close not reported successful");});
        run("single write and readback identity are one-shot",()->{Path d=directory("once");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);f.writeOnce(originals[0]);
            long before=Os.totalWritten;ioReject(()->f.writeOnce(originals[0]),"second content write rejects");check(Os.totalWritten==before,"second claim produced no writes");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(p,NativeSearchPlanning.MAX_BYTES,true);f.requireReadback(read);
            ioReject(()->f.requireReadback(read),"second custody acceptance rejects");});
        run("same bytes at another inode cannot be readback",()->{Path d=directory("readback-inode");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);f.writeOnce(originals[0]);
            Files.move(p.toPath(),d.resolve("written-inode"));Files.write(p.toPath(),originals[0]);Files.setPosixFilePermissions(p.toPath(),PosixFilePermissions.fromString("rw-------"));
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(p,NativeSearchPlanning.MAX_BYTES,true);ioReject(()->f.requireReadback(read),"same content with replaced inode rejects");});
        run("current full content hash cannot use empty-file hash",()->{Path d=directory("hash");File p=path(d);NativeSearchPlanningFile f=NativeSearchPlanningFile.prepare(p);f.writeOnce(originals[0]);
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(p,NativeSearchPlanning.MAX_BYTES,true);f.requireReadback(read);
            planningReject(()->NativeSearchPlanning.fromSealedBytes(read.bytes,sha(new byte[0]),binding(0),attempts[0].getLong("persisted_elapsed_ms")),"empty file hash not evidence");});
    }
    static void publicationGuards()throws Exception{
        run("two second boundary remains exact",()->{byte[] raw=freshClockCarrier(1,1885);JSONObject j=new JSONObject(new String(raw,StandardCharsets.UTF_8));
            long captured=j.getJSONObject("timing").getLong("second_census_captured_elapsed_ms"),persisted=captured+100;
            NativeSearchPlanning p=NativeSearchPlanning.fromSealedBytes(raw,sha(raw),binding(1),persisted);
            NativeSearchPlanning.EventMark water=p.context.sealed;
            check(p.published(captured+2000,water,window(p,captured+1900,captured+1990,water,false)).publication!=null,"exact original 2000ms bound passes");
            boolean rejected=false;try{p.published(captured+2001,water,window(p,captured+1900,captured+1990,water,false));}catch(NativeSearchPlanning.PublicationCaptureExpired expected){rejected=true;}
            check(rejected,"2001ms remains refused");});
        run("foreign current owner remains refused",()->{NativeSearchPlanning p=NativeSearchPlanning.fromSealedBytes(originals[1],SHAS[1],binding(1),originalJson[1].getJSONObject("timing").getLong("sealed_elapsed_ms")+10);
            long now=p.capturedElapsed+500;NativeSearchPlanning.EventMark water=p.context.sealed;
            planningReject(()->p.published(now,water,window(p,p.persistedElapsed,now-1,water,true)),"foreign current owner not admitted");});
        run("original publication deadline remains binding",()->{NativeSearchPlanning p=NativeSearchPlanning.fromSealedBytes(originals[1],SHAS[1],binding(1),attempts[1].getLong("persisted_elapsed_ms"));
            long now=p.timing.requestDeadline;NativeSearchPlanning.EventMark water=p.context.sealed;
            planningReject(()->p.published(now,water,window(p,now-10,now-1,water,false)),"deadline cannot be renewed by prepared file");});
        run("foreign sealed session binding remains refused",()->{Map<String,Object> wrong=new LinkedHashMap<String,Object>(binding(1));wrong.put("owner_sha256",SHAS[0]);
            planningReject(()->NativeSearchPlanning.fromSealedBytes(originals[1],SHAS[1],wrong,attempts[1].getLong("persisted_elapsed_ms")),"current bytes require exact original task owner binding");});
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("fixtures output");fixtures=Paths.get(args[0]);output=Paths.get(args[1]);Files.createDirectory(output);
        System.setProperty("hepta.test.uid",String.valueOf(Files.getAttribute(output,"unix:uid")));
        Map<String,Object> report=new LinkedHashMap<String,Object>();boolean passed=false;Throwable failure=null;
        try{
            JSONObject failed=new JSONObject(new String(Files.readAllBytes(fixtures.resolve(PREFIX+"-failed-native-search-planning.json")),StandardCharsets.UTF_8));
            check(sha(Files.readAllBytes(fixtures.resolve(PREFIX+"-failed-native-search-planning.json"))).equals("80e571611ccfb52c0fca05c3b492b9af240229693f679ab4e4772f4f2b6be00b"),"actual failed diagnostic SHA");
            for(int i=0;i<2;i++){originals[i]=Files.readAllBytes(fixtures.resolve(NAMES[i]));check(sha(originals[i]).equals(SHAS[i]),"actual complete retained receipt SHA");
                originalJson[i]=new JSONObject(new String(originals[i],StandardCharsets.UTF_8));attempts[i]=failed.getJSONObject("publication_producer_diagnostics").getJSONArray("attempts").getJSONObject(i);}
            run("actual first historical expiry remains refused",()->oldFailure(0));run("actual replacement historical expiry remains refused",()->oldFailure(1));
            run("first actual cost moved before HOST fresh A/B",()->newOrder(0));run("replacement actual cost moved before HOST fresh A/B",()->newOrder(1));
            fileGuards();publicationGuards();passed=true;
        }catch(Throwable e){failure=e;e.printStackTrace();}
        report.put("schema","hepta.native-search204.prepared-file-host.v1");report.put("passed",passed);report.put("cases",cases);report.put("case_count",cases.size());report.put("assertions",assertions);
        report.put("actual_fixture_replays",replay);report.put("failure",failure==null?null:failure.toString());
        report.put("production_shadow_classes",0);report.put("actual_Android_filesystem_test",false);report.put("phone_operations",0);report.put("actual_business_success",false);
        report.put("boundary","Real production writer/parser/comparator/publication code on real HOST file descriptors. Recorded Android directory/file fsync durations injected by a clock port. Reordered capture clocks and late current windows explicitly HOST-only; original failed files remain unchanged.");
        Files.write(output.resolve("RESULT.json"),(new JSONObject(report).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("passed",passed).put("cases",cases.size()).put("assertions",assertions).put("result",output.resolve("RESULT.json").toString()));
        if(!passed)System.exit(1);
    }
}
