package org.trillionnium.hepta.background;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only binding for the General-App key route. It consumes the complete
 * real framework census, never the Calendar point predicate. AX proves the
 * selected focused window; the census joins that actual Binder to the owned
 * display, full UID and live input channel. This is not an atomic platform CAS. */
final class GeneralAppBackChannels {
    private GeneralAppBackChannels(){}
    static final class Expected {
        final ProfileInstallation target;final WindowOwnership owned;final Object token;final int namespace;
        Expected(ProfileInstallation target,WindowOwnership owned,Object liveToken,int namespace)throws BrokerProtocol.Refusal{
            need(target!=null&&owned!=null&&liveToken!=null&&target.profile.userId==10&&owned.displayId>1
                    &&target.fullUid==owned.fullUid&&target.sha256.equals(owned.targetSha256)
                    &&target.profile.userId==owned.userId&&target.profile.serial==owned.userSerial
                    &&namespace==target.profile.parentUserId&&namespace!=target.profile.userId,
                    "GENERAL_BACK_CHANNEL_EXPECTED");
            this.target=target;this.owned=owned;token=liveToken;this.namespace=namespace;
        }
    }
    static final class Match {
        final InputChannelIsolation.Census census;final InputChannelIsolation.WindowFacts target;final Expected expected;
        final InputChannelIsolation.DisplayFacts display;
        final List<InputChannelIsolation.WindowFacts> ownedProjection;
        final int ownedWindows,ownedChannels,lowerApplicationWindows;final long checked;
        Match(InputChannelIsolation.Census c,InputChannelIsolation.WindowFacts t,Expected e,
                InputChannelIsolation.DisplayFacts display,List<InputChannelIsolation.WindowFacts> projection,
                int windows,int channels,int lower,long now){
            census=c;target=t;expected=e;ownedWindows=windows;ownedChannels=channels;lowerApplicationWindows=lower;checked=now;
            this.display=display;ownedProjection=Collections.unmodifiableList(new ArrayList<InputChannelIsolation.WindowFacts>(projection));
        }
        Map<String,Object> evidence(){
            Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("schema","hepta.general-app-back-channel-binding.v1");
            m.put("census_sha256",census.sha256);m.put("callback_ordinal",census.ordinal);m.put("callback_received_elapsed_ms",census.receivedElapsedMs);
            m.put("checked_elapsed_ms",checked);m.put("window_count",census.windows.size());m.put("display_count",census.displays.size());
            m.put("owned_window_count",ownedWindows);m.put("owned_channel_count",ownedChannels);m.put("lower_same_process_application_windows",lowerApplicationWindows);
            m.put("target_uid",target.uid);m.put("target_pid",target.pid);m.put("target_package",target.packageName);m.put("display_id",target.displayId);
            m.put("accessibility_window_id",expected.owned.windowId);m.put("task_id_android",expected.owned.taskId);m.put("namespace_user",expected.namespace);
            m.put("actual_window_token_matches",1);m.put("cross_display_token_aliases",0);m.put("complete_census",true);m.put("omitted_windows",0);
            m.put("framework_order",InputChannelIsolation.Census.FRAMEWORK_ORDER_SOURCE);m.put("input_config",target.inputConfig);
            m.put("input_config_constants",census.flags.values);m.put("atomic_compare_and_dispatch",false);m.put("grants_dispatch",false);
            return Collections.unmodifiableMap(m);
        }
    }
    static Match inspect(InputChannelIsolation.Census c,Expected e,long now,long deadline)throws BrokerProtocol.Refusal{
        need(c!=null&&e!=null&&now>=c.completedElapsedMs&&now<deadline&&now-c.receivedElapsedMs<=InputChannelIsolation.MAX_CALLBACK_AGE_MS
                &&c.frameworkCallbackReverseZ&&c.flags.values.containsKey("NOT_FOCUSABLE"),"GENERAL_BACK_CHANNEL_CENSUS_STALE_OR_INCOMPLETE");
        InputChannelIsolation.DisplayFacts display=null;
        for(InputChannelIsolation.DisplayFacts d:c.displays)if(d.id==e.owned.displayId)display=d;
        need(display!=null&&display.width>0&&display.height>0,"GENERAL_BACK_CHANNEL_DISPLAY_MISSING");
        InputChannelIsolation.WindowFacts match=null,firstFocusable=null;int matches=0,owned=0,channels=0,lower=0;
        List<InputChannelIsolation.WindowFacts> projection=new ArrayList<InputChannelIsolation.WindowFacts>();
        IdentityHashMap<Object,Boolean> inputs=new IdentityHashMap<Object,Boolean>(),windows=new IdentityHashMap<Object,Boolean>();
        for(InputChannelIsolation.WindowFacts w:c.windows){
            if(w.windowToken==e.token){match=w;matches++;}
            if(w.displayId!=e.owned.displayId)continue;owned++;projection.add(w);
            need(!c.flags.has(w.inputConfig,"SPY")&&!c.flags.has(w.inputConfig,"CLONE"),"GENERAL_BACK_CHANNEL_SPY_OR_CLONE");
            if(w.inputToken!=null){need(inputs.put(w.inputToken,Boolean.TRUE)==null,"GENERAL_BACK_CHANNEL_DUPLICATE");channels++;}
            if(w.windowToken!=null)need(windows.put(w.windowToken,Boolean.TRUE)==null,"GENERAL_BACK_WINDOW_DUPLICATE");
            boolean visible=!c.flags.has(w.inputConfig,"NOT_VISIBLE")&&w.alpha>0;
            if(visible&&w.inputToken!=null){
                need(w.uid==e.target.fullUid&&w.packageName.equals(e.target.packageName)&&w.pid>0
                        &&w.windowToken!=null&&(w.layoutType==1||w.layoutType==2),"GENERAL_BACK_FOREIGN_OR_NONAPP_WINDOW");
                need(!c.flags.has(w.inputConfig,"NO_INPUT_CHANNEL"),"GENERAL_BACK_CHANNEL_CONTRADICTORY");
                if(!c.flags.has(w.inputConfig,"NOT_FOCUSABLE")){
                    if(firstFocusable==null)firstFocusable=w;
                    else{need(firstFocusable.windowToken==e.token&&w.windowToken!=e.token&&w.pid==firstFocusable.pid
                                &&w.layoutType==1,"GENERAL_BACK_ADDITIONAL_FOCUSABLE_WINDOW");lower++;}
                }
            }
        }
        need(matches==1&&match!=null&&firstFocusable==match,"GENERAL_BACK_WINDOW_NOT_UNIQUE_TOP_FOCUSABLE");
        need(match.displayId==e.owned.displayId&&match.uid==e.target.fullUid&&match.packageName.equals(e.target.packageName)
                &&match.inputToken!=null&&match.windowToken==e.token&&match.pid>0&&match.alpha>0
                &&!c.flags.has(match.inputConfig,"NOT_FOCUSABLE")&&!c.flags.has(match.inputConfig,"NOT_VISIBLE")
                &&!c.flags.has(match.inputConfig,"NO_INPUT_CHANNEL"),"GENERAL_BACK_WINDOW_OWNER_MISMATCH");
        for(Object t:inputs.keySet())need(!windows.containsKey(t),"GENERAL_BACK_TOKEN_NAMESPACES_COLLIDE");
        for(InputChannelIsolation.WindowFacts w:c.windows)if(w.displayId!=e.owned.displayId){
            need((w.inputToken==null||!inputs.containsKey(w.inputToken)&&!windows.containsKey(w.inputToken))
                    &&(w.windowToken==null||!inputs.containsKey(w.windowToken)&&!windows.containsKey(w.windowToken)),
                    "GENERAL_BACK_CROSS_DISPLAY_TOKEN_ALIAS");
        }
        return new Match(c,match,e,display,projection,owned,channels,lower,now);
    }

    /** Typed General BACK continuity. Every completed callback is checked,
     * including superseded callbacks, before a later census can be accepted.
     * An unrelated display may change; the complete owned projection, live
     * Binder identities and global alias checks must remain exact. */
    static final class Anchor {
        final Match original;final long deadline;
        private String refusal;private long callbacks,lastOrdinal,firstRefusalOrdinal=-1;
        Anchor(Match match,long deadline)throws BrokerProtocol.Refusal{
            need(match!=null&&deadline>match.checked,"GENERAL_BACK_ANCHOR_REQUIRED");
            original=match;this.deadline=deadline;lastOrdinal=match.census.ordinal;
        }
        synchronized void observe(InputChannelIsolation.Census census,long now){
            if(census==null||census.ordinal<=original.census.ordinal)return;
            callbacks++;lastOrdinal=Math.max(lastOrdinal,census.ordinal);
            if(refusal!=null)return;
            try{Match next=inspect(census,original.expected,now,deadline);requireSameOwned(original,next);}
            catch(BrokerProtocol.Refusal invalid){refusal=invalid.code;firstRefusalOrdinal=census.ordinal;}
        }
        synchronized Match require(InputChannelIsolation.Census census,long now)throws BrokerProtocol.Refusal{
            need(refusal==null,refusal==null?"GENERAL_BACK_ANCHOR_INVALID":refusal);
            need(census!=null&&census.ordinal>=original.census.ordinal,"GENERAL_BACK_CALLBACK_ORDINAL_REVERSED");
            Match next=inspect(census,original.expected,now,deadline);requireSameOwned(original,next);return next;
        }
        synchronized Map<String,Object> evidence(){
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.general-app-back-owned-window-continuity.v1");
            out.put("original_callback_ordinal",original.census.ordinal);out.put("last_callback_ordinal",lastOrdinal);
            out.put("subsequent_complete_callbacks_observed",callbacks);out.put("first_refusal",refusal);
            out.put("first_refusal_callback_ordinal",firstRefusalOrdinal<0?null:firstRefusalOrdinal);
            out.put("original_fixed_deadline_elapsed_ms",deadline);out.put("deadline_extended",false);
            out.put("owned_projection_must_remain_exact",true);out.put("complete_global_alias_checks_retained",true);
            out.put("superseded_callbacks_checked_before_currentness",true);
            out.put("unrelated_physical_presentation_may_change",true);out.put("original_callback_age_renewed",false);
            out.put("atomic_compare_and_dispatch",false);out.put("grants_dispatch",false);
            return Collections.unmodifiableMap(out);
        }
    }
    static void requireSameOwned(Match before,Match after)throws BrokerProtocol.Refusal{
        need(before!=null&&after!=null&&before.expected==after.expected
                &&before.target.inputToken==after.target.inputToken&&before.target.windowToken==after.target.windowToken
                &&before.census.flags.values.equals(after.census.flags.values)
                &&before.display.id==after.display.id&&before.display.width==after.display.width
                &&before.display.height==after.display.height&&Arrays.equals(before.display.transform(),after.display.transform())
                &&before.ownedProjection.size()==after.ownedProjection.size(),"GENERAL_BACK_OWNED_PROJECTION_CHANGED");
        for(int i=0;i<before.ownedProjection.size();i++){
            InputChannelIsolation.WindowFacts a=before.ownedProjection.get(i),b=after.ownedProjection.get(i);
            need(a.inputToken==b.inputToken&&a.windowToken==b.windowToken&&a.displayId==b.displayId
                    &&a.uid==b.uid&&a.pid==b.pid&&a.packageName.equals(b.packageName)&&a.inputConfig==b.inputConfig
                    &&a.layoutType==b.layoutType&&a.layoutFlags==b.layoutFlags&&Float.floatToIntBits(a.alpha)==Float.floatToIntBits(b.alpha)
                    &&Arrays.equals(a.frame(),b.frame())&&Arrays.deepEquals(a.region(),b.region())
                    &&Arrays.equals(a.transform(),b.transform()),"GENERAL_BACK_OWNED_PROJECTION_CHANGED");
        }
    }
    private static void need(boolean b,String code)throws BrokerProtocol.Refusal{GeneralAppBackRequest.need(b,code);}
}
