package org.trillionnium.hepta.local;

import android.content.Context;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.trillionnium.hepta.background.ProfileTarget;

/** Explicit owner-triggered, read-only privileged catalogue. It never creates or starts a profile. */
final class ProfileCatalogueClient {
    private static final int MAX_BYTES=65536;
    private ProfileCatalogueClient(){}
    static List<ProfileTarget> load(Context context)throws Exception{
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
            throw new IllegalStateException("隔离资料核验须在后台读取");
        LocalProbeApplication.requirePermissionPreparationIdle(context);
        int uid=android.os.Process.myUid();
        if(uid<10000||uid>=90000)throw new IllegalStateException("控制器须位于个人空间");
        File apk=new File(context.getApplicationInfo().sourceDir).getCanonicalFile();
        if(!apk.isFile()||!apk.isAbsolute())throw new IllegalStateException("控制器安装文件不可用");
        String request=UUID.randomUUID().toString();
        String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.ProfileCatalogueMain"
                +" --owner-uid "+uid+" --request-id "+request;
        final ProfileCatalogueProcess.Attempt process=ProfileCatalogueProcess.start(command,uid,request);
        try{
            byte[] output=process.await(()->LocalProbeApplication.requirePermissionPreparationIdle(context));
            String raw=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(output)).toString();
            LocalProbeApplication.requirePermissionPreparationIdle(context);
            return decode(raw,uid,request);
        }catch(Exception failure){throw ProfileCatalogueClient.failed(false,uid,request,process,failure);}
    }
    /** Pure receipt decoding; duplicate identities are package instances, not merely users. */
    static List<ProfileTarget> decode(String raw,int uid,String request)throws Exception{
        JSONTokener parser=new JSONTokener(raw);Object value=parser.nextValue();
        if(!(value instanceof JSONObject)||parser.nextClean()!=0)throw new java.io.IOException("隔离资料回执格式无效");
        JSONObject result=(JSONObject)value;
        if(!"hepta.profile-catalogue.v1".equals(result.getString("schema"))
                ||result.getInt("owner_uid")!=uid||!request.equals(result.getString("request_id")))
            throw new java.io.IOException("隔离资料回执身份不匹配");
        JSONArray rows=result.getJSONArray("targets");
        if(rows.length()>4*ProfileTarget.PACKAGES.size())throw new java.io.IOException("隔离资料目录超出上限");
        List<ProfileTarget> targets=new ArrayList<ProfileTarget>();Set<String> instances=new HashSet<String>();
        java.util.Map<Integer,Long> users=new java.util.HashMap<Integer,Long>();
        java.util.Map<Long,Integer> serials=new java.util.HashMap<Long,Integer>();
        for(int i=0;i<rows.length();i++){
            Object row=rows.get(i);if(!(row instanceof String))throw new java.io.IOException("隔离资料目标格式无效");
            ProfileTarget target=ProfileTarget.fromWire((String)row);
            int user=target.profile.userId;long serial=target.profile.serial;
            Long previousSerial=users.get(user);Integer previousUser=serials.get(serial);
            if((previousSerial!=null&&previousSerial.longValue()!=serial)||(previousUser!=null&&previousUser.intValue()!=user)
                    ||!instances.add(user+":"+serial+":"+target.packageName))
                throw new java.io.IOException("隔离资料目标重复或身份矛盾");
            users.put(user,serial);serials.put(serial,user);
            if(users.size()>4)throw new java.io.IOException("隔离资料目录超出上限");
            targets.add(target);
        }
        return Collections.unmodifiableList(targets);
    }
    static void requireCurrent(Context context,ProfileTarget expected)throws Exception{
        if(expected==null)throw new IllegalArgumentException("profile target required");
        for(ProfileTarget actual:load(context))if(actual.same(expected))return;
        throw new IllegalStateException("隔离资料或所选应用安装身份发生变化，请重新选择");
    }
    /** Failure records are diagnostic data, never catalogue or input authority. */
    static final class Failure extends java.io.IOException {
        private final String record;private final ProfileCatalogueProcess.Attempt process;
        Failure(String message,Throwable cause,JSONObject evidence){this(message,cause,evidence,null);}
        Failure(String message,Throwable cause,JSONObject evidence,ProfileCatalogueProcess.Attempt process){
            super(message,cause);record=evidence.toString();this.process=process;
        }
        JSONObject evidence(){return new JSONObject(record);}
    }
    static String errorClass(Throwable value){
        if(value==null)return null;
        String name=value.getClass().getName();
        return name.length()<=192&&name.matches("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*")?name:"OTHER_EXCEPTION_CLASS";
    }
    static JSONObject failureEvidence(Throwable failure){
        return failure instanceof Failure?((Failure)failure).evidence():null;
    }
    /** Only rechecks the original process and streams; never load/resolve or a second root command.
     * A cleanup worker passes an absolute cleanup deadline, not a renewed work lease. */
    static JSONObject settleFailure(Throwable failure,long deadline){
        if(!(failure instanceof Failure))return null;
        Failure original=(Failure)failure;JSONObject evidence=original.evidence();
        if(original.process!=null)mergeProcessEvidence(evidence,original.process.settle(deadline),original.process.captured());
        return evidence;
    }
    static Failure failed(boolean explicit,int uid,String request,ProfileCatalogueProcess.Attempt process,Throwable cause){
        JSONObject observed=process.evidence();
        Integer code=observed.isNull("process_exit_code")?null:observed.getInt("process_exit_code");
        Failure base=failed(explicit,uid,request,observed.getBoolean("process_wait_returned"),
                observed.getBoolean("reader_alive"),null,code,process.captured(),cause);
        JSONObject evidence=base.evidence();mergeProcessEvidence(evidence,observed,process.captured());
        return new Failure(failurePresentation(base.getMessage(),evidence),cause,evidence,process);
    }
    /** Display guidance only after the original output and root child exit are complete.
     * Unknown transport, owner, schema or cleanup facts retain the original failure. */
    static String failurePresentation(String fallback,JSONObject evidence){
        if(evidence!=null&&"explicit".equals(evidence.opt("catalogue_kind"))
                &&Boolean.TRUE.equals(evidence.opt("output_complete"))
                &&Boolean.TRUE.equals(evidence.opt("original_error_identity_verified"))
                &&Boolean.TRUE.equals(evidence.opt("catalogue_cleanup_known"))
                &&Boolean.TRUE.equals(evidence.opt("root_app_process_exit_observed"))
                &&Boolean.TRUE.equals(evidence.opt("terminal_code_matches_su_exit"))
                &&org.trillionnium.hepta.background.ExplicitProfileCatalogueMain.PROFILE_NOT_READY.equals(evidence.opt("original_error_code")))
            return "工作资料当前未运行、未解锁或已暂停。这次目录核验没有返回可执行目标。请在系统里启用并解锁工作资料，再返回 Hepta 重新读取应用或开始新任务。";
        return fallback;
    }
    private static void mergeProcessEvidence(JSONObject evidence,JSONObject observed,byte[] captured){
        java.util.Iterator<String> names=observed.keys();
        while(names.hasNext()){String name=names.next();evidence.put(name,observed.get(name));}
        String original=observed.getBoolean("output_complete")
                ?originalError("explicit".equals(evidence.getString("catalogue_kind")),evidence.getInt("owner_uid"),
                        evidence.getString("request_id"),captured):null;
        evidence.put("original_error_code",original==null?JSONObject.NULL:original)
                .put("original_error_identity_verified",original!=null);
    }
    static Failure failed(boolean explicit,int uid,String request,boolean exited,boolean readerAlive,
            Throwable readError,Integer exitCode,byte[] captured,Throwable cause){
        if(uid<10000||uid>=90000||request==null||!request.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                ||captured==null||captured.length>MAX_BYTES||exited!=(exitCode!=null))
            throw new IllegalArgumentException("catalogue diagnostic snapshot identity");
        boolean complete=exited&&!readerAlive&&readError==null;
        String original=complete?originalError(explicit,uid,request,captured):null;
        JSONObject record=new JSONObject().put("schema","hepta.profile-catalogue-failure.v1")
                .put("catalogue_kind",explicit?"explicit":"profile").put("owner_uid",uid).put("request_id",request)
                .put("wait_limit_ms",ProfileCatalogueProcess.WAIT_MS).put("reader_join_limit_ms",ProfileCatalogueProcess.DRAIN_MS)
                .put("process_wait_returned",exited).put("reader_alive",readerAlive)
                .put("reader_error_class",readError==null?JSONObject.NULL:errorClass(readError))
                .put("process_exit_code",exitCode==null?JSONObject.NULL:exitCode)
                .put("captured_bytes",captured.length).put("captured_sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(captured))
                .put("output_complete",complete).put("failure_class",cause==null?JSONObject.NULL:errorClass(cause))
                .put("original_error_code",original==null?JSONObject.NULL:original)
                .put("original_error_identity_verified",original!=null)
                .put("raw_output_recorded",false).put("diagnostic_only",true)
                .put("catalogue_returned",false).put("grants_action_authority",false);
        String message=cause==null?null:cause.getMessage();
        if(message==null||message.length()>512)message="隔离资料核验未得到完整回执";
        return new Failure(message,cause,record);
    }
    private static String originalError(boolean explicit,int uid,String request,byte[] bytes){
        try{
            String raw=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            JSONTokener parser=new JSONTokener(raw);Object value=parser.nextValue();
            if(!(value instanceof JSONObject)||parser.nextClean()!=0)return null;
            JSONObject result=(JSONObject)value;
            Set<String> expected=new HashSet<String>(java.util.Arrays.asList(explicit?
                    new String[]{"schema","owner_uid","request_id","choices","choice_wire","target_wire","capability","grants_action_authority","error"}:
                    new String[]{"schema","owner_uid","request_id","targets","error"}));
            Set<String> actual=new HashSet<String>();java.util.Iterator<String> keys=result.keys();while(keys.hasNext())actual.add(keys.next());
            if(!actual.equals(expected)||!(result.get("owner_uid") instanceof Integer||result.get("owner_uid") instanceof Long)
                    ||result.getLong("owner_uid")!=uid||!request.equals(result.getString("request_id")))return null;
            String code=result.getString("error");
            if(explicit){
                if(!"hepta.explicit-profile-catalogue.v2".equals(result.getString("schema"))
                        ||result.getJSONArray("choices").length()!=0||!result.isNull("choice_wire")||!result.isNull("target_wire")
                        ||!org.trillionnium.hepta.background.ExplicitProfileTarget.CAPABILITY.equals(result.getString("capability"))
                        ||!Boolean.FALSE.equals(result.get("grants_action_authority"))
                        ||!("EXPLICIT_CATALOGUE_DEADLINE".equals(code)||"EXPLICIT_CATALOGUE_UNAVAILABLE".equals(code)
                            ||org.trillionnium.hepta.background.ExplicitProfileCatalogueMain.PROFILE_NOT_READY.equals(code)))return null;
            }else if(!"hepta.profile-catalogue.v1".equals(result.getString("schema"))||result.getJSONArray("targets").length()!=0
                    ||!("PROFILE_CATALOGUE_DEADLINE".equals(code)||"PROFILE_CATALOGUE_UNAVAILABLE".equals(code)))return null;
            return code;
        }catch(Exception invalid){return null;}
    }

    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
