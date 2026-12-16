package org.trillionnium.hepta.local;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ExplicitProfileChoice;

/** Explicit owner-triggered, read-only privileged catalogue. It never creates or starts a profile. */
final class ExplicitProfileCatalogueClient {
    private static final int MAX_BYTES=65536;
    private ExplicitProfileCatalogueClient(){}
    static List<ExplicitProfileChoice> load(Context context)throws Exception{
        JSONObject result=run(context,null);JSONArray rows=result.getJSONArray("choices");
        if(rows.length()>ExplicitProfileChoice.MAX_CHOICES||!result.isNull("choice_wire")||!result.isNull("target_wire"))
            throw new java.io.IOException("应用目录回执域不一致");
        List<ExplicitProfileChoice> out=new ArrayList<ExplicitProfileChoice>();Set<String> seen=new HashSet<String>();
        Long serial=null;
        for(int n=0;n<rows.length();n++){
            if(!(rows.get(n) instanceof String))throw new java.io.IOException("应用目录包含未知行");
            ExplicitProfileChoice choice=ExplicitProfileChoice.fromWire(rows.getString(n));
            if(!seen.add(choice.profile.userId+":"+choice.profile.serial+":"+choice.component)
                    ||serial!=null&&serial.longValue()!=choice.profile.serial)throw new java.io.IOException("应用目录身份重复或发生变化");
            serial=choice.profile.serial;out.add(choice);
        }
        return Collections.unmodifiableList(out);
    }
    static ExplicitProfileTarget resolve(Context context,ExplicitProfileChoice choice)throws Exception{
        if(choice==null)throw new IllegalArgumentException("请先在目录中选择应用");
        JSONObject result=run(context,choice);
        if(result.getJSONArray("choices").length()!=0||!choice.wire().equals(result.getString("choice_wire")))
            throw new java.io.IOException("所选应用与核验回执不一致");
        ExplicitProfileTarget target=ExplicitProfileTarget.fromWire(result.getString("target_wire"));choice.requireTarget(target);return target;
    }
    static void requireCurrent(Context context,ExplicitProfileChoice choice,ExplicitProfileTarget target)throws Exception{
        if(target==null||!target.same(resolve(context,choice)))throw new IllegalStateException("所选应用安装身份已变化，请重新选择");
    }
    /** The only catalogue entry that may run inside its own preparing task.
     * Ordinary load/resolve remain subject to the unchanged global barrier. */
    static void requireCurrent(Context context,ExplicitProfileChoice choice,ExplicitProfileTarget target,
            ExplicitAgentSession.CatalogueReadScope scope)throws Exception{
        if(choice==null||target==null||scope==null)throw new IllegalArgumentException("原任务目录复核身份缺失");
        scope.claim(context,choice,target);
        JSONObject result=run(context,choice,target,scope);
        if(result.getJSONArray("choices").length()!=0||!choice.wire().equals(result.getString("choice_wire")))
            throw new java.io.IOException("所选应用与核验回执不一致");
        ExplicitProfileTarget fresh=ExplicitProfileTarget.fromWire(result.getString("target_wire"));
        choice.requireTarget(fresh);
        if(!target.same(fresh))throw new IllegalStateException("所选应用安装身份已变化，请重新选择");
        LocalProbeApplication.requireExplicitCataloguePreparationIdle(context,scope,choice,target);
    }
    private static JSONObject run(Context context,ExplicitProfileChoice choice)throws Exception{
        return run(context,choice,null,null);
    }
    private static JSONObject run(Context context,ExplicitProfileChoice choice,ExplicitProfileTarget target,
            ExplicitAgentSession.CatalogueReadScope scope)throws Exception{
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
            throw new IllegalStateException("隔离资料核验须在后台读取");
        if(scope==null)LocalProbeApplication.requirePermissionPreparationIdle(context);
        else LocalProbeApplication.requireExplicitCataloguePreparationIdle(context,scope,choice,target);
        int uid=android.os.Process.myUid();
        if(uid<10000||uid>=90000)throw new IllegalStateException("控制器须位于个人空间");
        File apk=new File(context.getApplicationInfo().sourceDir).getCanonicalFile();
        if(!apk.isFile()||!apk.isAbsolute())throw new IllegalStateException("控制器安装文件不可用");
        String request=UUID.randomUUID().toString();
        String command="CLASSPATH="+quote(apk.getPath())+" /system/bin/app_process / org.trillionnium.hepta.background.ExplicitProfileCatalogueMain"
                +" --owner-uid "+uid+" --request-id "+request+(choice==null?"":" --choice-v2 "+quote(choice.wire()));
        if(scope!=null)LocalProbeApplication.requireExplicitCataloguePreparationIdle(context,scope,choice,target);
        final Process process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
        final ByteArrayOutputStream output=new ByteArrayOutputStream();final AtomicReference<Throwable> error=new AtomicReference<Throwable>();
        Thread reader=new Thread(() -> {
            try(InputStream input=process.getInputStream()){
                byte[] block=new byte[4096];int count;
                while((count=input.read(block))!=-1){
                    if(output.size()+count>MAX_BYTES)throw new java.io.IOException("profile catalogue output bound");
                    output.write(block,0,count);
                }
            }catch(Throwable failure){error.set(failure);}
        },"hepta-profile-catalogue-read");reader.setDaemon(true);reader.start();
        boolean exit=false;
        try{
            exit=process.waitFor(8000,TimeUnit.MILLISECONDS);
            if(!exit)throw new java.io.IOException("隔离资料只读核验超时");
            reader.join(500);
            if(reader.isAlive()||error.get()!=null||process.exitValue()!=0)
                throw new java.io.IOException("隔离资料核验未得到完整回执");
            String raw=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(output.toByteArray())).toString();
            JSONObject decoded=decode(raw,uid,request);
            if(scope!=null)LocalProbeApplication.requireExplicitCataloguePreparationIdle(context,scope,choice,target);
            return decoded;
        }catch(Exception failure){
            Integer code=exit?Integer.valueOf(process.exitValue()):null;
            throw ProfileCatalogueClient.failed(true,uid,request,exit,reader.isAlive(),error.get(),code,output.toByteArray(),failure);
        }finally{if(!exit)process.destroy();}
    }
    static JSONObject decode(String raw,int uid,String request)throws Exception{
        JSONTokener parser=new JSONTokener(raw);Object value=parser.nextValue();
        if(!(value instanceof JSONObject)||parser.nextClean()!=0)throw new java.io.IOException("应用目录不是完整 JSON 回执");
        JSONObject result=(JSONObject)value;
        Set<String> expected=new HashSet<String>(java.util.Arrays.asList("schema","owner_uid","request_id","choices","choice_wire","target_wire","capability","grants_action_authority","error"));
        java.util.Iterator<String> names=result.keys();Set<String> actual=new HashSet<String>();while(names.hasNext())actual.add(names.next());
        if(!actual.equals(expected)||!"hepta.explicit-profile-catalogue.v2".equals(result.getString("schema"))
                ||!(result.get("owner_uid") instanceof Integer||result.get("owner_uid") instanceof Long)||result.getLong("owner_uid")!=uid
                ||!request.equals(result.getString("request_id"))||!ExplicitProfileTarget.CAPABILITY.equals(result.getString("capability"))
                ||!Boolean.FALSE.equals(result.get("grants_action_authority"))||!result.isNull("error"))
            throw new java.io.IOException("应用目录回执身份或能力域不一致");
        return result;
    }
    private static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
}
