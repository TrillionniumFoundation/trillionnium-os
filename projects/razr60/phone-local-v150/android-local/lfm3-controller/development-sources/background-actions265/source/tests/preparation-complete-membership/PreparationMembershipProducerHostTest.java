package org.trillionnium.hepta.background;

import java.io.File;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Actual full nine-file phone task plus the four current capture core records.
 * Executes the unmodified producer's members, originPath, descriptors, bytes
 * and requestForInputs, then the complete Request consumer. Only host stat,
 * process UID, clock and current-installation facts are authored test ports.
 * This is not Android file-descriptor security or current absence proof. */
public final class PreparationMembershipProducerHostTest {
    private static int cases,assertions,producerCalls;
    private static final String TASK="941ab3b905144b15b6752b0fec34ae4b";
    private static final String PREFIX="control-tasks/"+TASK+"/";
    private static final String LOCAL="org.trillionnium.hepta.local.";
    private interface Checked{void run()throws Exception;}
    private static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    private static String reject(Checked call)throws Exception{
        try{call.run();}catch(Exception e){assertions++;return e.getClass().getName()+":"+e.getMessage();}
        throw new AssertionError("expected rejection");
    }
    private static JSONObject object(byte[] bytes){return new JSONObject(new String(bytes,StandardCharsets.UTF_8));}
    private static byte[] bytes(JSONObject value){return value.toString().getBytes(StandardCharsets.UTF_8);}
    private static Object allocate(Class<?> type)throws Exception{
        Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),type);
    }
    private static void set(Object owner,String name,Object value)throws Exception{
        Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);
        if(value instanceof Number&&f.getType()==int.class)f.setInt(owner,((Number)value).intValue());
        else if(value instanceof Number&&f.getType()==long.class)f.setLong(owner,((Number)value).longValue());
        else f.set(owner,value);
    }
    private static Object invoke(Method method,Object receiver,Object... args)throws Exception{
        method.setAccessible(true);
        try{return method.invoke(receiver,args);}catch(InvocationTargetException e){
            Throwable c=e.getCause();if(c instanceof Exception)throw (Exception)c;if(c instanceof Error)throw (Error)c;throw e;}
    }
    private static final class Fixture{
        final Path root;
        final Map<String,byte[]> originals=new TreeMap<String,byte[]>();
        final TreeSet<String> completeMembers;
        final JSONObject journal;
        final Class<?> client=Class.forName(LOCAL+"PublicProfileBusinessRecoveryClient");
        final Class<?> inputs=Class.forName(LOCAL+"PublicProfileBusinessRecoveryClient$Inputs");
        final Class<?> read=Class.forName(LOCAL+"MobiMindPrivateFiles$Read");
        final Class<?> stat=Class.forName("android.system.StructStat");
        final Class<?> timespec=Class.forName("android.system.StructTimespec");
        final Method origin=client.getDeclaredMethod("originPath",JSONObject.class);
        final Method produce=client.getDeclaredMethod("requestForInputs",inputs,JSONObject.class,int.class);
        Fixture(Path root)throws Exception{
            this.root=root;Path task=root.resolve(PREFIX);
            // Call the real producer's complete, validated directory enumerator.
            Method members=client.getDeclaredMethod("members",File.class);
            completeMembers=new TreeSet<String>((TreeSet<String>)invoke(members,null,task.toFile()));
            for(String member:completeMembers)originals.put(PREFIX+member,Files.readAllBytes(task.resolve(member)));
            for(String name:new String[]{PublicProfileBusinessAbsenceRecovery.JOURNAL,PublicProfileBusinessAbsenceRecovery.CONTROL,
                    PublicProfileBusinessAbsenceRecovery.LATCH})originals.put(name,Files.readAllBytes(root.resolve(name)));
            String originPath=(String)invoke(origin,null,object(originals.get(PublicProfileBusinessAbsenceRecovery.CONTROL)));
            originals.put(originPath,Files.readAllBytes(root.resolve(originPath)));
            journal=object(originals.get(PublicProfileBusinessAbsenceRecovery.JOURNAL));
            android.os.Process.uid=journal.getInt("app_uid");
            android.os.SystemClock.now=journal.getLong("expires_elapsed_ms")+3000;
            check(completeMembers.size()==9&&completeMembers.contains("initial-failure.json"),"actual unfiltered nine original task members");
            check(originals.size()==13,"all nine task files plus current control, preserved origin, latch and lease");
        }
        private Object copiedRead(String relative,byte[] bytes,int inode)throws Exception{
            Object metadata=allocate(stat);set(metadata,"st_size",bytes.length);set(metadata,"st_dev",1L);set(metadata,"st_ino",inode);
            set(metadata,"st_uid",android.os.Process.uid);set(metadata,"st_mode",0100600);set(metadata,"st_nlink",1L);
            for(String name:new String[]{"st_mtim","st_ctim"}){
                Object time=allocate(timespec);set(time,"tv_sec",1L);set(time,"tv_nsec",0L);set(metadata,name,time);
            }
            Constructor<?> constructor=read.getDeclaredConstructor(File.class,byte[].class,stat);constructor.setAccessible(true);
            return constructor.newInstance(root.resolve(relative).toFile(),bytes,metadata);
        }
        PublicProfileBusinessAbsenceRecovery.Request request(Map<String,byte[]> files)throws Exception{
            Object state=allocate(inputs);TreeMap<String,Object> reads=new TreeMap<String,Object>();TreeSet<String> members=new TreeSet<String>();
            int inode=1;for(Map.Entry<String,byte[]> entry:files.entrySet()){
                reads.put(entry.getKey(),copiedRead(entry.getKey(),entry.getValue(),inode++));
                if(entry.getKey().startsWith(PREFIX))members.add(entry.getKey().substring(PREFIX.length()));
            }
            set(state,"reads",reads);set(state,"taskFiles",members);set(state,"taskId",TASK);set(state,"ownerSha",journal.getString("owner_sha256"));
            set(state,"origin",invoke(origin,null,object(files.get(PublicProfileBusinessAbsenceRecovery.CONTROL))));set(state,"liveOnly",false);
            JSONObject controller=new JSONObject().put("schema","hepta.recovery-controller-installation.v1")
                    .put("package","org.trillionnium.hepta.local").put("user_id",0).put("uid",android.os.Process.uid)
                    .put("source_path","/data/app/synthetic-current155/base.apk").put("source_bytes",1)
                    .put("source_sha256",repeat('a',64)).put("version_code",155).put("signer_sha256",new JSONArray().put(repeat('b',64)));
            producerCalls++;
            return (PublicProfileBusinessAbsenceRecovery.Request)invoke(produce,null,state,controller,journal.getInt("boot_count"));
        }
        Map<String,byte[]> changedSidecar(String key,Object value){
            Map<String,byte[]> files=new TreeMap<String,byte[]>(originals);JSONObject sidecar=object(files.get(PREFIX+"initial-failure.json"));
            sidecar.put(key,value);files.put(PREFIX+"initial-failure.json",bytes(sidecar));return files;
        }
    }
    private static String repeat(char value,int count){char[] a=new char[count];Arrays.fill(a,value);return new String(a);}
    public static void main(String[] args)throws Exception{
        Fixture fixture=new Fixture(Paths.get(args[1]));boolean baseline="baseline".equals(args[0]);
        Map<String,String> before=new TreeMap<String,String>();for(Map.Entry<String,byte[]> e:fixture.originals.entrySet())before.put(e.getKey(),ProfileIdentity.sha(e.getValue()));
        if(baseline){
            String message=reject(()->fixture.request(fixture.originals));check(message.contains("PREPARATION_COMPLETE_TASK_MEMBERSHIP"),"formal154 refuses actual complete producer membership");cases++;
        }else{
            PublicProfileBusinessAbsenceRecovery.Request actual=fixture.request(fixture.originals);
            check(actual.manifest.taskFiles().equals(fixture.completeMembers),"real producer does not filter diagnostics");
            check(actual.retainedBeforeNativeSession&&actual.retainedPrepareStateReplyMissing&&actual.retainedCurrentAbsenceRequired(),"same closed missing-reply origin and full absence requirement");
            check(actual.modelRequests==0&&actual.modelGeneration==null&&!actual.historicalBrokerReleaseObserved(),"no native receipt or historical release manufactured");
            JSONObject origin=actual.recordedOwnedIdentity().getJSONObject("preparation_origin");
            check(Boolean.FALSE.equals(origin.get("failure_reply_received"))&&origin.get("failed_reply_sha256")==JSONObject.NULL,"public missing origin fields unchanged");
            check(Boolean.FALSE.equals(origin.get("current_absence_verified"))&&Boolean.FALSE.equals(origin.get("serialized_identity_grants_mutation_authority")),"sidecar grants neither absence nor mutation authority");cases++;
            Map<String,byte[]> legacy=new TreeMap<String,byte[]>(fixture.originals);legacy.remove(PREFIX+"initial-failure.json");
            check(fixture.request(legacy).manifest.taskFiles().size()==8,"host-only legacy/write-failure eight-file shape remains valid");cases++;
            for(String key:new String[]{"task_id","schema","source"}){
                reject(()->fixture.request(fixture.changedSidecar(key,"DIFFERENT")));cases++;
            }
            for(String key:new String[]{"grants_action_authority","changes_cleanup_status"}){
                reject(()->fixture.request(fixture.changedSidecar(key,true)));cases++;
            }
            reject(()->fixture.request(fixture.changedSidecar("steps",1)));cases++;
            reject(()->fixture.request(fixture.changedSidecar("observed_elapsed_ms",fixture.journal.getLong("created_elapsed_ms")-1)));cases++;
            Map<String,byte[]> changed=new TreeMap<String,byte[]>(fixture.originals);JSONObject failure=object(changed.get(PREFIX+"initial-failure.json"));
            failure.getJSONArray("causes").getJSONObject(0).put("message","different original failure");changed.put(PREFIX+"initial-failure.json",bytes(failure));
            reject(()->fixture.request(changed));cases++;
            for(String name:new String[]{"unbound.json","initial-failure.json.bak"}){
                Map<String,byte[]> extra=new TreeMap<String,byte[]>(fixture.originals);extra.put(PREFIX+name,"{}".getBytes(StandardCharsets.UTF_8));
                String message=reject(()->fixture.request(extra));check(message.contains("PREPARATION_COMPLETE_TASK_MEMBERSHIP"),"unknown additional file remains refused");cases++;
            }
            Map<String,byte[]> missing=new TreeMap<String,byte[]>(fixture.originals);missing.remove(PREFIX+"scope-binding.json");
            reject(()->fixture.request(missing));cases++;
            Map<String,byte[]> noEmbedded=new TreeMap<String,byte[]>(fixture.originals);JSONObject result=object(noEmbedded.get(PREFIX+"result.json"));
            result.remove("initial_failure");noEmbedded.put(PREFIX+"result.json",bytes(result));reject(()->fixture.request(noEmbedded));cases++;
            Map<String,byte[]> runs=new TreeMap<String,byte[]>(fixture.originals);runs.put("runs/"+repeat('a',32)+"/native-result.json","{}".getBytes(StandardCharsets.UTF_8));
            reject(()->fixture.request(runs));cases++;
            String recents=new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8);
            reject(()->actual.requireRecordedRecentsAbsent(recents));cases++;
            reject(()->PublicProfileBusinessAbsenceRecovery.validate(new JSONObject(),actual,actual.started,actual.oldBoot));cases++;
        }
        for(Map.Entry<String,String> entry:before.entrySet()){
            check(entry.getValue().equals(ProfileIdentity.sha(fixture.originals.get(entry.getKey()))),"in-memory originals unchanged");
            check(entry.getValue().equals(ProfileIdentity.sha(Files.readAllBytes(fixture.root.resolve(entry.getKey())))),"saved original bytes unchanged");
        }
        System.out.println(new JSONObject().put("schema","hepta.preparation-membership-producer-host.v1").put("mode",args[0]).put("passed",true)
                .put("cases",cases).put("assertions",assertions).put("real_phone_task_files",9).put("real_original_input_files",13)
                .put("producer_methods_executed",new JSONArray(Arrays.asList("members","originPath","Inputs.descriptors","Inputs.bytes","requestForInputs")))
                .put("producer_request_calls",producerCalls).put("consumer","complete PublicProfileBusinessAbsenceRecovery.Request")
                .put("synthetic_ports",new JSONArray(Arrays.asList("file stat metadata","process UID","elapsed clock","current installation")))
                .put("android_file_descriptor_security_executed",false).put("current_absence_proved",false).put("phone_operations",0).toString());
    }
}
