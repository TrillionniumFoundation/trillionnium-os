package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Complete live point routing for any selected profile-10 installation. No
 * package whitelist, Calendar predicate, serialized token or default display
 * is an input path. A match is evidence, not an Android dispatch capability. */
final class GeneralAppVisualChannels {
    static final class Expected {
        final ProfileInstallation target;final WindowOwnership owned;final Object token;
        final int namespace,width,height,rotation,x,y,panelTop;
        Expected(ProfileInstallation target,WindowOwnership owned,Object token,int namespace,
                int width,int height,int rotation,int x,int y)throws BrokerProtocol.Refusal {
            this(target,owned,token,namespace,width,height,rotation,x,y,-1);
        }
        Expected(ProfileInstallation target,WindowOwnership owned,Object token,int namespace,
                int width,int height,int rotation,int x,int y,int panelTop)throws BrokerProtocol.Refusal {
            need(target!=null&&owned!=null&&token!=null&&target.profile.userId==10&&owned.displayId>1
                    &&target.fullUid==owned.fullUid&&target.sha256.equals(owned.targetSha256)
                    &&target.profile.userId==owned.userId&&target.profile.serial==owned.userSerial
                    &&namespace==target.profile.parentUserId&&namespace!=target.profile.userId
                    &&width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=16777216L
                    &&rotation>=0&&rotation<=3&&x>=0&&x<width&&y>=0&&y<height
                    &&(panelTop==-1||(panelTop>0&&4L*panelTop<=height&&y>=panelTop)),
                    "GENERAL_VISUAL_CHANNEL_EXPECTED");
            this.target=target;this.owned=owned;this.token=token;this.namespace=namespace;
            this.width=width;this.height=height;this.rotation=rotation;this.x=x;this.y=y;this.panelTop=panelTop;
        }
    }
    static final class Match {
        final InputChannelIsolation.Census census;final InputChannelIsolation.WindowFacts target;
        final InputChannelIsolation.DisplayFacts display;final Expected expected;
        final List<InputChannelIsolation.WindowFacts> ownedWindows;final long checked;
        final int channelCount,lowerCount;
        Match(InputChannelIsolation.Census c,InputChannelIsolation.WindowFacts t,InputChannelIsolation.DisplayFacts d,
                Expected e,List<InputChannelIsolation.WindowFacts> owned,int channels,int lower,long now) {
            census=c;target=t;display=d;expected=e;ownedWindows=Collections.unmodifiableList(new ArrayList<>(owned));
            channelCount=channels;lowerCount=lower;checked=now;
        }
        double x(){return expected.x+0.5;}
        double y(){return expected.y+0.5;}
        Map<String,Object> evidence() {
            Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema","hepta.general-app-visual-channel-binding.v1");
            m.put("census_sha256",census.sha256);m.put("callback_ordinal",census.ordinal);
            m.put("callback_received_elapsed_ms",census.receivedElapsedMs);m.put("checked_elapsed_ms",checked);
            m.put("display_id",expected.owned.displayId);m.put("target_uid",target.uid);m.put("target_pid",target.pid);
            m.put("target_package",target.packageName);m.put("accessibility_window_id",expected.owned.windowId);
            m.put("task_id_android",expected.owned.taskId);m.put("namespace_user",expected.namespace);
            m.put("width",expected.width);m.put("height",expected.height);m.put("rotation",expected.rotation);
            m.put("logical_x",x());m.put("logical_y",y());m.put("point_inside_target_touchable_region",true);
            m.put("owned_window_count",ownedWindows.size());m.put("owned_channel_count",channelCount);
            m.put("lower_same_process_application_windows",lowerCount);m.put("window_count",census.windows.size());
            m.put("display_count",census.displays.size());m.put("cross_display_token_aliases",0);
            m.put("complete_census",true);m.put("omitted_windows",0);m.put("input_config_constants",census.flags.values);
            m.put("framework_order",InputChannelIsolation.Census.FRAMEWORK_ORDER_SOURCE);
            m.put("atomic_compare_and_dispatch",false);m.put("grants_dispatch",false);
            if(expected.panelTop>=0){
                m.put("calendar_panel_top",expected.panelTop);m.put("calendar_panel_full_width",true);
                m.put("calendar_panel_bottom",expected.height);m.put("complete_panel_visible_occlusion_checked",true);
            }
            return Collections.unmodifiableMap(m);
        }
    }
    static Match inspect(InputChannelIsolation.Census c,Expected e,long now,long deadline)throws BrokerProtocol.Refusal {
        need(c!=null&&e!=null&&now>=c.completedElapsedMs&&now<deadline
                &&now-c.receivedElapsedMs<=InputChannelIsolation.MAX_CALLBACK_AGE_MS&&c.frameworkCallbackReverseZ,
                "GENERAL_VISUAL_CENSUS_STALE_OR_INCOMPLETE");
        need(c.flags.values.containsKey("WATCH_OUTSIDE_TOUCH"),"GENERAL_VISUAL_OUTSIDE_TOUCH_POLICY_UNKNOWN");
        InputChannelIsolation.DisplayFacts display=null;
        for(InputChannelIsolation.DisplayFacts d:c.displays)if(d.id==e.owned.displayId)display=d;
        need(display!=null&&display.width==e.width&&display.height==e.height,"GENERAL_VISUAL_DISPLAY_GEOMETRY_CHANGED");
        rectilinear(display.transform());
        InputChannelIsolation.WindowFacts target=null;int matches=0,targetIndex=-1,lower=0;
        List<InputChannelIsolation.WindowFacts> owned=new ArrayList<>();
        IdentityHashMap<Object,Boolean> inputs=new IdentityHashMap<>(),windows=new IdentityHashMap<>();
        for(InputChannelIsolation.WindowFacts w:c.windows) {
            if(w.windowToken==e.token){target=w;matches++;}
            if(w.displayId!=e.owned.displayId)continue;
            if(w.windowToken==e.token)targetIndex=owned.size();owned.add(w);
            need(!c.flags.has(w.inputConfig,"SPY")&&!c.flags.has(w.inputConfig,"CLONE"),"GENERAL_VISUAL_SPY_OR_CLONE");
            if(w.inputToken!=null)need(inputs.put(w.inputToken,Boolean.TRUE)==null,"GENERAL_VISUAL_DUPLICATE_INPUT_TOKEN");
            if(w.windowToken!=null)need(windows.put(w.windowToken,Boolean.TRUE)==null,"GENERAL_VISUAL_DUPLICATE_WINDOW_TOKEN");
            if(present(c,w)&&w.inputToken!=null)
                need(w.uid==e.target.fullUid&&e.target.packageName.equals(w.packageName)&&w.pid>0&&w.windowToken!=null
                        &&!c.flags.has(w.inputConfig,"NO_INPUT_CHANNEL")&&(w.layoutType==1||w.layoutType==2),
                        "GENERAL_VISUAL_FOREIGN_OR_NONAPP_WINDOW");
        }
        need(matches==1&&target!=null&&targetIndex>=0&&target.displayId==e.owned.displayId
                &&target.uid==e.target.fullUid&&e.target.packageName.equals(target.packageName)&&target.pid>0
                &&target.inputToken!=null&&target.windowToken==e.token&&target.inputToken!=target.windowToken,
                "GENERAL_VISUAL_TARGET_IDENTITY_CHANGED");
        for(String flag:InputChannelIsolation.Flags.NAMES)
            need(!c.flags.has(target.inputConfig,flag),"GENERAL_VISUAL_TARGET_NOT_SIMPLE_TOUCH_WINDOW");
        requireGeometry(target,display,e);
        need(target.alpha>0&&hitRegion(target,display,e.x,e.y),"GENERAL_VISUAL_POINT_OUTSIDE_TOUCHABLE_REGION");
        double[] targetFrame=mapRect(display.transform(),target.frame());
        need(hit(targetFrame,e.x,e.y),"GENERAL_VISUAL_POINT_OUTSIDE_TARGET_FRAME");
        if(e.panelTop>=0)need(targetFrame[0]<=0&&targetFrame[1]<=e.panelTop
                &&targetFrame[2]>=e.width&&targetFrame[3]>=e.height,"GENERAL_CALENDAR_PANEL_OUTSIDE_TARGET_FRAME");
        for(int i=0;i<owned.size();i++) {
            InputChannelIsolation.WindowFacts w=owned.get(i);if(w==target)continue;
            // Android 16 findOutsideTargets visits every row above the touched
            // window, without an alpha or NOT_VISIBLE filter.
            if(i<targetIndex&&w.inputToken!=null)
                need(!c.flags.has(w.inputConfig,"WATCH_OUTSIDE_TOUCH"),"GENERAL_VISUAL_OUTSIDE_TOUCH_OBSERVER");
            if(!present(c,w))continue;
            boolean touchable=w.inputToken!=null&&!c.flags.has(w.inputConfig,"NO_INPUT_CHANNEL")
                    &&!c.flags.has(w.inputConfig,"NOT_TOUCHABLE");
            if(i<targetIndex) {
                // Alpha controls visual occlusion, never whether InputDispatcher
                // can route a touch. Even an alpha-zero input window is checked.
                if(w.alpha>0){
                    int[] raw=w.frame();need(raw[0]<raw[2]&&raw[1]<raw[3],"GENERAL_VISUAL_OCCLUDER_GEOMETRY_UNKNOWN");
                    rectilinear(w.transform());
                    if(e.panelTop>=0)need(!overlapsPanel(mapRect(display.transform(),raw),e),
                            "GENERAL_CALENDAR_PANEL_OCCLUDED");
                    need(!overlapsPixel(mapRect(display.transform(),raw),e.x,e.y),"GENERAL_VISUAL_POINT_OCCLUDED");
                }
                if(touchable){
                    requireGeometry(w,display,e);
                    for(int[] region:w.region())need(!overlapsPixel(mapRect(display.transform(),region),e.x,e.y),
                            "GENERAL_VISUAL_FOREGROUND_TOUCH_RECIPIENT");
                }
            } else if(touchable) {
                need(w.uid==target.uid&&w.pid==target.pid&&w.packageName.equals(target.packageName)
                        &&w.layoutType==1&&target.layoutType==1&&w.inputConfig==0&&target.inputConfig==0
                        &&w.windowToken!=null&&w.inputToken!=w.windowToken,
                        "GENERAL_VISUAL_ADDITIONAL_TOUCH_RECIPIENT");
                requireGeometry(w,display,e);lower++;
            }
        }
        for(Object t:inputs.keySet())need(!windows.containsKey(t),"GENERAL_VISUAL_TOKEN_NAMESPACES_COLLIDE");
        for(InputChannelIsolation.WindowFacts w:c.windows)if(w.displayId!=e.owned.displayId)
            need((w.inputToken==null||!inputs.containsKey(w.inputToken)&&!windows.containsKey(w.inputToken))
                    &&(w.windowToken==null||!inputs.containsKey(w.windowToken)&&!windows.containsKey(w.windowToken)),
                    "GENERAL_VISUAL_CROSS_DISPLAY_TOKEN_ALIAS");
        return new Match(c,target,display,e,owned,inputs.size(),lower,now);
    }
    /** Every callback is checked, including callbacks superseded before a
     * reader obtains them. Thus an owned-window drift-and-restore cannot hide
     * behind a later ordinary physical-screen callback. */
    static final class Anchor {
        final Match original;final long deadline;
        private String refusal;private long callbacks,lastOrdinal;
        private long refusalOrdinal=-1,refusalReceived=-1,refusalObserved=-1;
        Anchor(Match match,long deadline)throws BrokerProtocol.Refusal {
            need(match!=null&&deadline>match.checked,"GENERAL_VISUAL_ANCHOR_REQUIRED");
            original=match;this.deadline=deadline;lastOrdinal=match.census.ordinal;
        }
        synchronized void observe(InputChannelIsolation.Census census,long now) {
            if(refusal!=null||census==null||census.ordinal<=original.census.ordinal)return;
            try {Match current=inspect(census,original.expected,now,deadline);requireSameOwned(original,current);
                callbacks++;lastOrdinal=Math.max(lastOrdinal,census.ordinal);}
            catch(BrokerProtocol.Refusal invalid){
                refusal=invalid.code;refusalOrdinal=census.ordinal;
                refusalReceived=census.receivedElapsedMs;refusalObserved=now;
            }
        }
        synchronized Match require(InputChannelIsolation.Census census,long now)throws BrokerProtocol.Refusal {
            need(refusal==null,refusal==null?"GENERAL_VISUAL_ANCHOR_INVALID":refusal);
            Match current=inspect(census,original.expected,now,deadline);requireSameOwned(original,current);return current;
        }
        synchronized Map<String,Object> evidence() {
            Map<String,Object> e=new LinkedHashMap<>();e.put("schema","hepta.general-app-owned-window-continuity.v1");
            e.put("original_callback_ordinal",original.census.ordinal);e.put("last_callback_ordinal",lastOrdinal);
            e.put("subsequent_complete_callbacks_checked",callbacks);e.put("first_refusal",refusal);
            e.put("refusal_timing_schema","hepta.general-app-window-refusal-timing.v1");
            e.put("first_refusal_callback_ordinal",refusal==null?null:Long.valueOf(refusalOrdinal));
            e.put("first_refusal_received_elapsed_ms",refusal==null?null:Long.valueOf(refusalReceived));
            e.put("first_refusal_observed_elapsed_ms",refusal==null?null:Long.valueOf(refusalObserved));
            e.put("refusal_timing_grants_dispatch",false);
            e.put("owned_projection_must_remain_exact",true);e.put("complete_global_alias_checks_retained",true);
            e.put("unrelated_physical_presentation_may_change",true);e.put("frame_age_renewed",false);
            return Collections.unmodifiableMap(e);
        }
    }
    static void requireSameOwned(Match before,Match after)throws BrokerProtocol.Refusal {
        need(before.expected==after.expected&&before.target.inputToken==after.target.inputToken
                &&before.target.windowToken==after.target.windowToken&&before.census.flags.values.equals(after.census.flags.values)
                &&before.display.id==after.display.id&&before.display.width==after.display.width
                &&before.display.height==after.display.height&&Arrays.equals(before.display.transform(),after.display.transform())
                &&before.ownedWindows.size()==after.ownedWindows.size(),"GENERAL_VISUAL_OWNED_PROJECTION_CHANGED");
        for(int i=0;i<before.ownedWindows.size();i++) {
            InputChannelIsolation.WindowFacts a=before.ownedWindows.get(i),b=after.ownedWindows.get(i);
            need(a.inputToken==b.inputToken&&a.windowToken==b.windowToken&&a.displayId==b.displayId
                    &&a.uid==b.uid&&a.pid==b.pid&&a.packageName.equals(b.packageName)&&a.inputConfig==b.inputConfig
                    &&a.layoutType==b.layoutType&&a.layoutFlags==b.layoutFlags&&Float.floatToIntBits(a.alpha)==Float.floatToIntBits(b.alpha)
                    &&Arrays.equals(a.frame(),b.frame())&&Arrays.deepEquals(a.region(),b.region())
                    &&Arrays.equals(a.transform(),b.transform()),"GENERAL_VISUAL_OWNED_PROJECTION_CHANGED");
        }
    }
    private static boolean present(InputChannelIsolation.Census c,InputChannelIsolation.WindowFacts w){return !c.flags.has(w.inputConfig,"NOT_VISIBLE");}
    private static void requireGeometry(InputChannelIsolation.WindowFacts w,InputChannelIsolation.DisplayFacts display,Expected e)throws BrokerProtocol.Refusal {
        int[] raw=w.frame();need(raw[0]<raw[2]&&raw[1]<raw[3]&&w.region().length>0,"GENERAL_VISUAL_WINDOW_GEOMETRY_MISSING");
        rectilinear(w.transform());double[] r=mapRect(display.transform(),raw);
        need(r[0]>=0&&r[1]>=0&&r[2]<=e.width&&r[3]<=e.height&&r[0]<r[2]&&r[1]<r[3],"GENERAL_VISUAL_WINDOW_OUTSIDE_DISPLAY");
    }
    private static boolean hitRegion(InputChannelIsolation.WindowFacts w,InputChannelIsolation.DisplayFacts d,int x,int y) {
        for(int[] r:w.region())if(hit(mapRect(d.transform(),r),x,y))return true;return false;
    }
    /** Rejection covers any overlap with the proposed pixel, including fractional
     * transformed boundaries. The narrower interior test is only for granting
     * the target point, never for proving absence of another recipient. */
    private static boolean overlapsPixel(double[] r,int x,int y){return r[0]<x+1.0&&r[2]>x&&r[1]<y+1.0&&r[3]>y;}
    private static boolean overlapsPanel(double[] r,Expected e){return r[0]<e.width&&r[2]>0&&r[1]<e.height&&r[3]>e.panelTop;}
    private static boolean hit(double[] r,int x,int y){return x>=Math.ceil(r[0])&&y>=Math.ceil(r[1])&&x<Math.floor(r[2])&&y<Math.floor(r[3]);}
    private static void rectilinear(float[] v)throws BrokerProtocol.Refusal {
        need(v.length==9&&v[6]==0&&v[7]==0&&v[8]==1,"GENERAL_VISUAL_TRANSFORM_PERSPECTIVE");
        double determinant=(double)v[0]*v[4]-(double)v[1]*v[3];
        need(determinant>0&&Double.isFinite(determinant)
                &&((v[1]==0&&v[3]==0&&v[0]!=0&&v[4]!=0)||(v[0]==0&&v[4]==0&&v[1]!=0&&v[3]!=0)),
                "GENERAL_VISUAL_TRANSFORM_NOT_AXIS_ALIGNED");
    }
    private static double[] mapRect(float[] m,int[] r) {
        double l=Double.POSITIVE_INFINITY,t=l,rr=Double.NEGATIVE_INFINITY,b=rr;
        for(int x:new int[]{r[0],r[2]})for(int y:new int[]{r[1],r[3]}) {
            double px=(double)m[0]*x+(double)m[1]*y+m[2],py=(double)m[3]*x+(double)m[4]*y+m[5];
            l=Math.min(l,px);t=Math.min(t,py);rr=Math.max(rr,px);b=Math.max(b,py);
        }return new double[]{l,t,rr,b};
    }
    private static void need(boolean b,String code)throws BrokerProtocol.Refusal{GeneralAppVisualRequest.need(b,code);}
}
