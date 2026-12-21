package org.trillionnium.hepta.background;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.IBinder;
import android.os.IInterface;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** Fixed framework reads only, under the caller's original interval. */
final class PublicRetiredForeignReader {
    private PublicRetiredForeignReader(){}
    private static void need(boolean ok,String code){PublicRetiredForeignObservation.need(ok,code);}
    private static Object field(Object object,String name)throws Exception{return object.getClass().getField(name).get(object);}
    private static int number(Object object,String name)throws Exception{Object value=field(object,name);need(value instanceof Integer,"RETIRED_FRAMEWORK_INT");return (Integer)value;}
    private static boolean flag(Object object,String name)throws Exception{Object value=field(object,name);need(value instanceof Boolean,"RETIRED_FRAMEWORK_BOOLEAN");return (Boolean)value;}
    private static String component(Object value){need(value==null||value instanceof ComponentName,"RETIRED_FRAMEWORK_COMPONENT");return value==null?null:((ComponentName)value).flattenToString();}
    private static int owner()throws Exception{
        Object pm=Class.forName("android.app.AppGlobals").getMethod("getPackageManager").invoke(null);
        Object raw=Class.forName("android.content.pm.IPackageManager").getMethod("getApplicationInfo",String.class,long.class,int.class)
                .invoke(pm,PublicRetiredForeignObservation.OWNER,0L,0);
        need(raw instanceof ApplicationInfo,"RETIRED_OWNER_PM_IDENTITY");ApplicationInfo info=(ApplicationInfo)raw;
        need(PublicRetiredForeignObservation.OWNER.equals(info.packageName)&&info.uid>=10000&&info.uid<90000,"RETIRED_OWNER_PM_IDENTITY");return info.uid;
    }
    static List<PublicRetiredForeignObservation.TaskRow> taskRows(Object raw)throws Exception{
        need(raw instanceof List<?> && ((List<?>)raw).size()<=ProfileTaskPolicy.MAX_ROOTS,"RETIRED_FRAMEWORK_ROOTS");
        List<PublicRetiredForeignObservation.TaskRow> rows=new ArrayList<PublicRetiredForeignObservation.TaskRow>();Set<Object> tokens=new LinkedHashSet<Object>();
        for(Object value:(List<?>)raw){
            Object ids=field(value,"childTaskIds"),users=field(value,"childTaskUserIds"),names=field(value,"childTaskNames"),bounds=field(value,"childTaskBounds");
            need(ids instanceof int[]&&users instanceof int[]&&names instanceof String[]&&bounds instanceof android.graphics.Rect[],"RETIRED_FRAMEWORK_ARRAYS");
            android.graphics.Rect[] rectangles=(android.graphics.Rect[])bounds;int[][] geometry=new int[rectangles.length][];
            for(int i=0;i<rectangles.length;i++){
                android.graphics.Rect r=rectangles[i];need(r!=null,"RETIRED_FRAMEWORK_BOUNDS");geometry[i]=new int[]{r.left,r.top,r.right,r.bottom};
            }
            Object wrapper=field(value,"token"),token=wrapper==null?null:Class.forName("android.window.WindowContainerToken").getMethod("asBinder").invoke(wrapper);
            need(token==null||token instanceof IBinder&&tokens.add(token),"RETIRED_FRAMEWORK_TOKEN_DUPLICATE");
            Object cookies=field(value,"launchCookies"),intent=field(value,"baseIntent");
            need(cookies instanceof List<?> && (intent==null||intent instanceof Intent),"RETIRED_FRAMEWORK_COOKIE_OR_INTENT");
            rows.add(new PublicRetiredForeignObservation.TaskRow(number(value,"taskId"),number(value,"displayId"),number(value,"userId"),
                    number(value,"numActivities"),flag(value,"visible"),component(field(value,"baseActivity")),component(field(value,"topActivity")),
                    (int[])ids,(int[])users,(String[])names,geometry,number(value,"effectiveUid"),number(value,"parentTaskId"),
                    flag(value,"isRunning"),flag(value,"isVisible"),flag(value,"isFocused"),flag(value,"isVisibleRequested"),
                    component(field(value,"realActivity")),component(field(value,"origActivity")),intent==null?null:component(((Intent)intent).getComponent()),
                    ((List<?>)cookies).size(),token!=null,token));
        }
        PublicRetiredForeignObservation.rows(rows);return rows;
    }
    static JSONObject displays(Object dm,Method idsMethod,Method infoMethod,Set<Integer> candidates)throws Exception{
        Object raw=idsMethod.invoke(dm,true);need(raw instanceof int[],"RETIRED_FRAMEWORK_DISPLAY_IDS");int[] ids=((int[])raw).clone();
        need(ids.length>=2&&ids.length<=256,"RETIRED_FRAMEWORK_DISPLAY_COUNT");Set<Integer> seen=new LinkedHashSet<Integer>();
        JSONArray infos=new JSONArray(),lookups=new JSONArray();
        for(int id:ids){
            Object info=infoMethod.invoke(dm,id);need(id>=0&&seen.add(id)&&info!=null&&number(info,"displayId")==id,"RETIRED_FRAMEWORK_DISPLAY_INFO");
            Object name=field(info,"name"),unique=field(info,"uniqueId"),pkg=field(info,"ownerPackageName");
            need(name instanceof String&&unique instanceof String&&(pkg==null||pkg instanceof String),"RETIRED_FRAMEWORK_DISPLAY_IDENTITY");
            infos.put(new JSONObject().put("display_id",id).put("name",name).put("unique_id",unique).put("type",number(info,"type"))
                    .put("flags",number(info,"flags")).put("state",number(info,"state")).put("owner_uid",number(info,"ownerUid"))
                    .put("owner_package",pkg==null?JSONObject.NULL:pkg));
        }
        for(int id:candidates)lookups.put(new JSONObject().put("display_id",id).put("returned_null",infoMethod.invoke(dm,id)==null));
        JSONObject result=new JSONObject().put("source","IDisplayManager.getDisplayIds(true)").put("include_disabled",true)
                .put("ids",new JSONArray(ids)).put("infos",infos).put("candidate_lookups",lookups);
        PublicRetiredForeignObservation.displays(result,candidates);return result;
    }
    private static String dump(Object wm,String command,long deadline)throws Exception{
        need(wm instanceof IInterface&&("displays".equals(command)||"windows".equals(command)),"RETIRED_FIXED_WINDOW_READ");
        IBinder binder=((IInterface)wm).asBinder();need(binder!=null&&SystemClock.elapsedRealtime()<deadline,"RETIRED_WINDOW_DEADLINE");
        BoundedFrameworkDump.Result read=BoundedFrameworkDump.read(binder,command,deadline,()->deadline,
                2*1024*1024,new IllegalArgumentException("RETIRED_WINDOW_DUMP_BOUND"),"HeptaRetainedForeignReadOnly");
        if(read.timedOut)throw new IllegalArgumentException("RETIRED_WINDOW_READ_TIMEOUT");
        need(read.failure==null&&SystemClock.elapsedRealtime()<deadline,"RETIRED_WINDOW_READ_FAILED");
        String result=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(read.bytes)).toString();
        need(SystemClock.elapsedRealtime()<deadline,"RETIRED_WINDOW_READ_FAILED");return result;
    }
    static PublicRetiredForeignObservation.Read read(PublicOwnGroupPhysicalFence.RecentCensus original,ProfileInstallation target,
            long started,long deadline,LongSupplier clock,PublicRetiredForeignObservation.Parser parser)throws Exception{
        return read(original,target,started,deadline,clock,parser,null);
    }
    static PublicRetiredForeignObservation.Read read(PublicOwnGroupPhysicalFence.RecentCensus original,ProfileInstallation target,
            long started,long deadline,LongSupplier clock,PublicRetiredForeignObservation.Parser parser,
            BackgroundTaskOrganizer.PublicTaskRead.RetiredPrefix prefix)throws Exception{
        need(android.os.Process.myUid()==0&&android.os.Build.VERSION.SDK_INT==36&&original.fragmentRead!=null&&clock!=null,"RETIRED_CURRENT_ROOT_CONTEXT");
        final ProfileTaskPolicy.MonitorRead.Scope monitorScope=prefix==null?null:prefix.monitorScope();
        PublicRetiredForeignObservation.clock(started,deadline,clock.getAsLong(),target,monitorScope);
        String currentRecents=null;
        if(prefix!=null){
            need(parser instanceof PublicRetiredForeignObservation.CurrentParser,"RETIRED_CURRENT_PREFIX_PARSER_REQUIRED");
            currentRecents=prefix.consumeCurrentRecents((PublicRetiredForeignObservation.CurrentParser)parser,original,started);
        }
        final long until=Math.min(Math.min(deadline,monitorScope==null?started+1500:monitorScope.deadline()),prefix==null?Long.MAX_VALUE:prefix.deadline());
        int owner=owner();Set<Integer> candidates=PublicRetiredForeignObservation.candidateDisplays(original,target,owner);
        Object atm=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
        Method getRoots=Class.forName("android.app.IActivityTaskManager").getMethod("getAllRootTaskInfos");
        Object wm=Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService").invoke(null);
        Object displayBinder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"display");
        need(displayBinder instanceof IBinder,"RETIRED_DISPLAY_SERVICE");
        Object dm=Class.forName("android.hardware.display.IDisplayManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,displayBinder);
        Class<?> api=Class.forName("android.hardware.display.IDisplayManager");Method ids=api.getMethod("getDisplayIds",boolean.class),info=api.getMethod("getDisplayInfo",int.class);
        JSONObject displayBefore=displays(dm,ids,info,candidates);
        List<PublicRetiredForeignObservation.TaskRow> before=prefix==null?taskRows(getRoots.invoke(atm)):prefix.before;
        PublicRetiredReadSchedule.Texts text=PublicRetiredReadSchedule.capture(new PublicRetiredReadSchedule.Source(){
            public void requireCurrent()throws Exception{
                PublicRetiredForeignObservation.clock(started,until,clock.getAsLong(),target,monitorScope);
                if(prefix!=null)prefix.requireCurrent();
            }
            public String read(PublicRetiredReadSchedule.Part part)throws Exception{
                switch(part){
                    case RECENTS:return BackgroundTaskOrganizer.profileRecents(()->until);
                    case ACTIVITIES:return BackgroundTaskOrganizer.profileActivities(()->until);
                    case WINDOW_DISPLAYS:return dump(wm,"displays",until);
                    case WINDOW_DETAILS:return dump(wm,"windows",until);
                    default:throw new IllegalArgumentException("RETIRED_FIXED_READ_PART");
                }
            }
        },currentRecents);
        String recentBefore=text.recentsBefore,activities=text.activities;
        String windowDisplays=text.windowDisplays,windowDetails=text.windowDetails,recentAfter=text.recentsAfter;
        List<PublicRetiredForeignObservation.TaskRow> after=taskRows(getRoots.invoke(atm));
        JSONObject displayAfter=displays(dm,ids,info,candidates);need(owner==owner(),"RETIRED_OWNER_INSTALLATION_CHANGED");
        if(prefix!=null)prefix.requireCurrent();
        long finished=clock.getAsLong();PublicRetiredForeignObservation.clock(started,deadline,finished,target,monitorScope);
        Map<Integer,PublicRetiredForeignObservation.TaskRow> a=PublicRetiredForeignObservation.rows(after);JSONArray equal=new JSONArray();
        for(PublicRetiredForeignObservation.TaskRow row:before)if(candidates.contains(row.root.display)){
            need(row.sameLiveToken(a.get(row.root.id)),"RETIRED_LIVE_BINDER_TOKEN_CHANGED");equal.put(row.root.id);
        }
        JSONObject data=new JSONObject().put("target_sha256",target.sha256).put("recents_sha256",original.rawSha256)
                .put("original_activities_sha256",ProfileIdentity.sha(original.fragmentRead.raw)).put("owner_uid",owner)
                .put("started_elapsed_ms",started).put("finished_elapsed_ms",finished).put("deadline_elapsed_ms",deadline)
                .put("display_before",displayBefore).put("display_after",displayAfter).put("tasks_before",PublicRetiredForeignObservation.rowData(before))
                .put("tasks_after",PublicRetiredForeignObservation.rowData(after)).put("candidate_token_equal",equal)
                .put("recents_before",recentBefore).put("activities",activities).put("window_displays",windowDisplays)
                .put("window_details",windowDetails).put("recents_after",recentAfter);
        return PublicRetiredForeignObservation.live(target,original,data,before,after,parser,clock,monitorScope);
    }
}
