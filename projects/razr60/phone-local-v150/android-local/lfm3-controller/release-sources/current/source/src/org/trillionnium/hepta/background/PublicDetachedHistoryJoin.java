package org.trillionnium.hepta.background;

import android.os.IBinder;
import android.os.IInterface;
import android.os.SystemClock;
import android.content.pm.ApplicationInfo;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;
import java.io.ByteArrayOutputStream;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import org.json.JSONArray;
import org.json.JSONObject;

/** Fixed, complete, read-only join for one detached recent. No task operation,
 * ownership grant, input endpoint, deadline renewal, or actor attribution. */
final class PublicDetachedHistoryJoin {
    static final String SCHEMA="hepta.public-detached-history-join.v1";
    static final int MAX_ARCHIVE_BYTES=4*1024*1024,MAX_ENCODED_CHARS=32768;
    private final JSONObject original;
    private final long thread;
    private PublicDetachedHistoryJoin(JSONObject original){this.original=original;thread=Thread.currentThread().getId();}
    JSONObject data()throws Exception{
        need(thread==Thread.currentThread().getId(),"DETACHED_JOIN_THREAD");
        return new JSONObject(original.toString());
    }
    static void need(boolean ok,String reason){if(!ok)throw new IllegalArgumentException(reason);}
    static long n(JSONObject j,String key)throws Exception{return GeneralAppContract.number(j,key);}
    static String s(JSONObject j,String key)throws Exception{return GeneralAppContract.string(j,key);}
    private static String json(Object v)throws Exception{
        if(v==null||v==JSONObject.NULL)return "null";
        if(v instanceof JSONObject){JSONObject j=(JSONObject)v;List<String> keys=new ArrayList<String>();java.util.Iterator<String> it=j.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys);StringBuilder out=new StringBuilder("{");for(String key:keys){if(out.length()>1)out.append(',');out.append(JSONObject.quote(key)).append(':').append(json(j.get(key)));}return out.append('}').toString();}
        if(v instanceof JSONArray){JSONArray a=(JSONArray)v;StringBuilder out=new StringBuilder("[");for(int i=0;i<a.length();i++){if(i>0)out.append(',');out.append(json(a.get(i)));}return out.append(']').toString();}
        if(v instanceof String)return JSONObject.quote((String)v);
        need(v instanceof Boolean||v instanceof Integer||v instanceof Long,"DETACHED_ARCHIVE_JSON_TYPE");return v.toString();
    }
    static String normalizedRecents(String raw){
        need(raw!=null,"DETACHED_JOIN_RECENTS_MISSING");
        return raw.replaceAll("(?m)^(    lastActiveTime=(?:0|[1-9][0-9]*) \\(inactive for )(?:0|[1-9][0-9]*)(s\\))$","$1"+"0$2");
    }
    private static void clock(PublicOwnGroupPolicy.Scope scope,long began,long deadline,long now){
        need(began>=scope.createdElapsedMs&&began<=Long.MAX_VALUE-1500&&deadline>began&&deadline<=began+1500
                &&deadline<=scope.expiresElapsedMs&&now>=began&&now<deadline&&now-began<1500,
                "DETACHED_JOIN_ORIGINAL_DEADLINE");
    }
    private static int owner()throws Exception{
        Object pm=Class.forName("android.app.AppGlobals").getMethod("getPackageManager").invoke(null);
        Object raw=Class.forName("android.content.pm.IPackageManager").getMethod("getApplicationInfo",String.class,long.class,int.class)
                .invoke(pm,PublicRetiredForeignObservation.OWNER,0L,0);
        need(raw instanceof ApplicationInfo,"DETACHED_JOIN_OWNER");ApplicationInfo a=(ApplicationInfo)raw;
        need(PublicRetiredForeignObservation.OWNER.equals(a.packageName)&&a.uid>=10000&&a.uid<90000,"DETACHED_JOIN_OWNER");return a.uid;
    }
    private static String dump(Object wm,String command,long deadline)throws Exception{
        need(wm instanceof IInterface&&("displays".equals(command)||"windows".equals(command)),"DETACHED_JOIN_FIXED_READ");
        IBinder binder=((IInterface)wm).asBinder();need(binder!=null,"DETACHED_JOIN_WINDOW_BINDER");
        BoundedFrameworkDump.Result r=BoundedFrameworkDump.read(binder,command,deadline,()->deadline,2*1024*1024,
                new IllegalArgumentException("DETACHED_JOIN_DUMP_BOUND"),"HeptaDetachedHistoryReadOnly");
        need(!r.timedOut&&r.failure==null&&SystemClock.elapsedRealtime()<deadline,"DETACHED_JOIN_DUMP_FAILED");
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(r.bytes)).toString();
    }
    static PublicDetachedHistoryJoin capture(String recents,ProfileInstallation target,PublicOwnGroupPolicy.Scope scope,
            int task,String token,long began,long deadline,LongSupplier now)throws Exception{
        need(android.os.Process.myUid()==0&&android.os.Build.VERSION.SDK_INT==36&&now!=null,
                "DETACHED_JOIN_LIVE_ROOT_ONLY");
        scope.requireConfig(scope.appUid,scope.generation,scope.expiresElapsedMs,target);
        final long until=Math.min(deadline,began+1500);clock(scope,began,until,now.getAsLong());
        int uid=owner();need(uid==scope.appUid,"DETACHED_JOIN_OWNER_CHANGED");
        Object atm=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
        java.lang.reflect.Method roots=Class.forName("android.app.IActivityTaskManager").getMethod("getAllRootTaskInfos");
        Object wm=Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService").invoke(null);
        List<PublicRetiredForeignObservation.TaskRow> before=PublicRetiredForeignReader.taskRows(roots.invoke(atm));
        clock(scope,began,until,now.getAsLong());
        String activities=BackgroundTaskOrganizer.profileActivities(()->until);
        clock(scope,began,until,now.getAsLong());String displays=dump(wm,"displays",until);
        clock(scope,began,until,now.getAsLong());String windows=dump(wm,"windows",until);
        clock(scope,began,until,now.getAsLong());String after=BackgroundTaskOrganizer.profileRecents(()->until);
        List<PublicRetiredForeignObservation.TaskRow> later=PublicRetiredForeignReader.taskRows(roots.invoke(atm));
        need(owner()==uid,"DETACHED_JOIN_OWNER_CHANGED");long finished=now.getAsLong();clock(scope,began,until,finished);
        JSONObject j=new JSONObject().put("schema",SCHEMA).put("task_id",scope.taskId).put("owner_sha256",scope.ownerSha256)
                .put("generation",scope.generation).put("scope_sha256",scope.sha256).put("target_sha256",target.sha256)
                .put("boot_count",scope.bootCount).put("owner_uid",uid).put("started_elapsed_ms",began)
                .put("deadline_elapsed_ms",until).put("finished_elapsed_ms",finished).put("recents",recents)
                .put("recents_after",after).put("tasks_before",PublicRetiredForeignObservation.rowData(before))
                .put("tasks_after",PublicRetiredForeignObservation.rowData(later)).put("activities",activities)
                .put("window_displays",displays).put("window_details",windows);
        validate(j,target,scope,task,token);clock(scope,began,until,now.getAsLong());return new PublicDetachedHistoryJoin(j);
    }
    /** Evidence replay only. Returning IDs is never a current Binder capability. */
    static Set<Integer> validate(JSONObject j,ProfileInstallation target,PublicOwnGroupPolicy.Scope scope,int task,String token)throws Exception{
        GeneralAppContract.keys(j,"schema","task_id","owner_sha256","generation","scope_sha256","target_sha256","boot_count","owner_uid",
                "started_elapsed_ms","deadline_elapsed_ms","finished_elapsed_ms","recents","recents_after","tasks_before","tasks_after",
                "activities","window_displays","window_details");
        need(SCHEMA.equals(s(j,"schema"))&&scope.taskId.equals(s(j,"task_id"))&&scope.ownerSha256.equals(s(j,"owner_sha256"))
                &&scope.generation.equals(s(j,"generation"))&&scope.sha256.equals(s(j,"scope_sha256"))
                &&target.sha256.equals(s(j,"target_sha256"))&&n(j,"boot_count")==scope.bootCount&&n(j,"owner_uid")==scope.appUid,
                "DETACHED_JOIN_BINDING");
        clock(scope,n(j,"started_elapsed_ms"),n(j,"deadline_elapsed_ms"),n(j,"finished_elapsed_ms"));
        need(task>0&&token!=null&&token.matches("[0-9a-f]{1,32}"),"DETACHED_JOIN_IDENTITY");
        String raw=s(j,"recents"),after=s(j,"recents_after");
        need(raw.getBytes(StandardCharsets.UTF_8).length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES
                &&after.getBytes(StandardCharsets.UTF_8).length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES
                &&normalizedRecents(raw).equals(normalizedRecents(after)),"DETACHED_JOIN_RECENTS_UNSTABLE");
        java.util.regex.Pattern age=java.util.regex.Pattern.compile("(?m)^    lastActiveTime=(0|[1-9][0-9]*) \\(inactive for (0|[1-9][0-9]*)s\\)$");
        java.util.regex.Matcher a=age.matcher(raw),b=age.matcher(after);
        while(a.find()){
            need(b.find()&&a.group(1).equals(b.group(1)),"DETACHED_JOIN_AGE_ROWS");
            long beforeAge=Long.parseLong(a.group(2)),afterAge=Long.parseLong(b.group(2));
            need(afterAge>=beforeAge&&afterAge-beforeAge<=2,"DETACHED_JOIN_AGE_INTERVAL");
        }
        need(!b.find(),"DETACHED_JOIN_AGE_ROWS");
        Set<Integer> attached=new LinkedHashSet<Integer>();
        for(String key:new String[]{"tasks_before","tasks_after"}){
            List<ProfileTaskPolicy.Root> rows=new ArrayList<ProfileTaskPolicy.Root>();
            for(PublicRetiredForeignObservation.TaskRow row:PublicRetiredForeignObservation.recordedRows(j.getJSONArray(key)))rows.add(row.root);
            ProfileTaskPolicy.Snapshot complete=new ProfileTaskPolicy.Snapshot(rows);
            need(!complete.allIds.contains(task),"DETACHED_JOIN_LIVE_TASK_PRESENT");attached.addAll(complete.allIds);
        }
        Set<Integer> ids=Collections.singleton(task);Set<String> tokens=Collections.singleton(token);
        ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(s(j,"activities")),ids,tokens);
        PublicRetiredForeignWindows.Observation windows=PublicRetiredForeignWindows.observe(s(j,"window_displays"),s(j,"window_details"),
                Collections.<Integer,List<String>>emptyMap(),Collections.<Integer,List<String>>emptyMap(),
                target.fullUid,target.packageName,scope.appUid,PublicRetiredForeignObservation.OWNER);
        windows.requireDetachedHidden(ids,tokens);
        return Collections.unmodifiableSet(attached);
    }
    static JSONObject pack(JSONObject data)throws Exception{
        byte[] raw=json(data).getBytes(StandardCharsets.UTF_8);
        need(raw.length>0&&raw.length<=MAX_ARCHIVE_BYTES,"DETACHED_ARCHIVE_RAW_BOUND");
        Deflater d=new Deflater(9);d.setInput(raw);d.finish();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];
        try{while(!d.finished()){int n=d.deflate(b);need(n>0,"DETACHED_ARCHIVE_ENCODE");out.write(b,0,n);
                need(out.size()<=MAX_ENCODED_CHARS*3/4,"DETACHED_ARCHIVE_ENCODED_BOUND");}}
        finally{d.end();}
        String encoded=java.util.Base64.getEncoder().encodeToString(out.toByteArray());need(encoded.length()<=MAX_ENCODED_CHARS,"DETACHED_ARCHIVE_ENCODED_BOUND");
        return new JSONObject().put("codec","zlib-deflate-base64.v1").put("raw_bytes",raw.length).put("raw_sha256",ProfileIdentity.sha(raw))
                .put("encoded",encoded);
    }
    static JSONObject unpack(JSONObject archive)throws Exception{
        GeneralAppContract.keys(archive,"codec","raw_bytes","raw_sha256","encoded");String e=s(archive,"encoded");
        long count=n(archive,"raw_bytes");need("zlib-deflate-base64.v1".equals(s(archive,"codec"))&&count>0&&count<=MAX_ARCHIVE_BYTES
                &&e.length()>0&&e.length()<=MAX_ENCODED_CHARS&&ProfileIdentity.hash(s(archive,"raw_sha256")),"DETACHED_ARCHIVE_BOUND");
        byte[] encoded=java.util.Base64.getDecoder().decode(e);need(java.util.Base64.getEncoder().encodeToString(encoded).equals(e),"DETACHED_ARCHIVE_BASE64");
        Inflater i=new Inflater();i.setInput(encoded);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];
        try{while(!i.finished()){int n=i.inflate(b);need(n>0&&!i.needsDictionary(),"DETACHED_ARCHIVE_DECODE");out.write(b,0,n);
                need(out.size()<=count,"DETACHED_ARCHIVE_DECODE_BOUND");}need(i.getRemaining()==0,"DETACHED_ARCHIVE_TRAILING_BYTES");}
        finally{i.end();}
        byte[] raw=out.toByteArray();need(raw.length==count&&ProfileIdentity.sha(raw).equals(s(archive,"raw_sha256")),"DETACHED_ARCHIVE_HASH");
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(raw)).toString();JSONObject j=new JSONObject(text);
        need(json(j).equals(text),"DETACHED_ARCHIVE_CANONICAL");return j;
    }
}
