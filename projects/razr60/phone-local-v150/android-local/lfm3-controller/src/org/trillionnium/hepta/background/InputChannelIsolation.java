package org.trillionnium.hepta.background;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete raw WindowInfos facts and a read-only channel-isolation comparison.
 * Tokens are live objects supplied by the framework adapter, never strings parsed from a receipt.
 * A Match is deliberately not an input permit. No method injects or authorizes an input event.
 */
final class InputChannelIsolation {
    static final int MAX_WINDOWS=512, MAX_DISPLAYS=128, MAX_REGION_RECTS=8192;
    static final long MAX_CALLBACK_AGE_MS=2000;
    // SurfaceFlinger reports a blanked layer stack as signed -1 in the global census.
    // Preserve this metadata row; it is never a usable input display or a fallback to display 0.
    static final int BLANK_LAYER_STACK=-1;
    private InputChannelIsolation() {}

    static final class Refusal extends Exception {
        private static final long serialVersionUID=1L;
        final String code;
        Refusal(String code){super(code);this.code=code;}
    }
    static void need(boolean value,String code)throws Refusal{if(!value)throw new Refusal(code);}

    static final class Flags {
        static final String[] NAMES={"NO_INPUT_CHANNEL","NOT_VISIBLE","NOT_TOUCHABLE",
                "SPY","CLONE","DUPLICATE_TOUCH_TO_WALLPAPER","IS_WALLPAPER","SLIPPERY"};
        final Map<String,Integer> values;
        final int knownMask;
        Flags(Map<String,Integer> all)throws Refusal{
            need(all!=null&&!all.isEmpty()&&all.size()<=128,"INPUT_CONFIG_CONSTANTS_INCOMPLETE");
            int used=0;Map<String,Integer> copy=new LinkedHashMap<String,Integer>();
            for(Map.Entry<String,Integer> e:all.entrySet()){
                String key=e.getKey();Integer boxed=e.getValue();
                need(key!=null&&key.matches("[A-Z][A-Z0-9_]{0,95}")&&boxed!=null,"INPUT_CONFIG_CONSTANT_INVALID");
                int v=boxed.intValue();
                if("DEFAULT".equals(key)){need(v==0,"INPUT_CONFIG_DEFAULT_INVALID");copy.put(key,v);continue;}
                need(v>0&&(v&(v-1))==0&&(used&v)==0,"INPUT_CONFIG_CONSTANT_INVALID");
                used|=v;copy.put(key,v);
            }
            for(String n:NAMES)need(copy.containsKey(n),"INPUT_CONFIG_CONSTANTS_INCOMPLETE");
            knownMask=used;values=Collections.unmodifiableMap(copy);
        }
        boolean has(int config,String name){return (config&values.get(name).intValue())!=0;}
    }

    static final class DisplayFacts {
        final int id,width,height;
        final boolean blankedLayerStack;
        private final float[] transform;
        DisplayFacts(int id,int width,int height,float[] transform)throws Refusal{
            need((id>=0||id==BLANK_LAYER_STACK)&&width>=0&&height>=0&&width<=16384&&height<=16384,"INPUT_DISPLAY_FACTS_INVALID");
            this.id=id;this.width=width;this.height=height;this.transform=matrix(transform);
            blankedLayerStack=id==BLANK_LAYER_STACK;
        }
        float[] transform(){return transform.clone();}
    }
    static final class WindowFacts {
        final Object inputToken,windowToken;
        final int displayId,uid,pid,inputConfig,layoutType,layoutFlags;
        final String packageName;
        final float alpha;
        private final int[] frame;
        private final int[][] region;
        private final float[] transform;
        WindowFacts(Object input,Object window,int display,int uid,int pid,String pkg,int config,
                int type,int flags,int[] frame,int[][] region,float[] transform,float alpha)throws Refusal{
            need(display>=0&&uid>=0&&pid>=0&&pkg!=null&&pkg.length()<=512&&pkg.indexOf('\0')<0,
                    "INPUT_WINDOW_IDENTITY_INVALID");
            need(frame!=null&&frame.length==4&&region!=null&&region.length<=MAX_REGION_RECTS,
                    "INPUT_WINDOW_GEOMETRY_INCOMPLETE");
            this.inputToken=input;this.windowToken=window;displayId=display;this.uid=uid;this.pid=pid;
            packageName=pkg;inputConfig=config;layoutType=type;layoutFlags=flags;this.frame=frame.clone();
            this.region=new int[region.length][];
            for(int i=0;i<region.length;i++){
                need(region[i]!=null&&region[i].length==4&&positive(region[i]),"INPUT_REGION_INVALID");
                this.region[i]=region[i].clone();
            }
            this.transform=matrix(transform);
            need(Float.isFinite(alpha)&&alpha>=0&&alpha<=1,"INPUT_ALPHA_INVALID");this.alpha=alpha;
        }
        int[] frame(){return frame.clone();}
        int[][] region(){int[][] out=new int[region.length][];for(int i=0;i<region.length;i++)out[i]=region[i].clone();return out;}
        float[] transform(){return transform.clone();}
    }

    static final class Census {
        final long ordinal,receivedElapsedMs,completedElapsedMs;
        final List<WindowFacts> windows;
        final List<DisplayFacts> displays;
        final List<Integer> unresolvedPhysicalDisplayIds;
        final Flags flags;
        final String sha256;
        final int regionRects;
        // Only the boot WindowInfosListener adapter may supply this ordering fact.
        // The legacy constructor deliberately keeps unknown-order censuses strict.
        final boolean frameworkCallbackReverseZ;
        static final String FRAMEWORK_ORDER_SOURCE=
                "android16_boot_WindowInfosListener_callback_reverse_z_topmost_first";
        Census(long ordinal,long received,long completed,List<WindowFacts> windows,
                List<DisplayFacts> displays,Flags flags)throws Refusal{
            this(ordinal,received,completed,windows,displays,flags,false);
        }
        static Census fromFrameworkCallback(long ordinal,long received,long completed,
                List<WindowFacts> windows,List<DisplayFacts> displays,Flags flags)throws Refusal{
            return new Census(ordinal,received,completed,windows,displays,flags,true);
        }
        private Census(long ordinal,long received,long completed,List<WindowFacts> windows,
                List<DisplayFacts> displays,Flags flags,boolean frameworkCallbackReverseZ)throws Refusal{
            need(ordinal>0&&received>=0&&completed>=received,"INPUT_CALLBACK_CLOCK_INVALID");
            need(windows!=null&&!windows.isEmpty()&&windows.size()<=MAX_WINDOWS
                    &&displays!=null&&!displays.isEmpty()&&displays.size()<=MAX_DISPLAYS&&flags!=null,
                    "INPUT_CENSUS_INCOMPLETE");
            Map<Integer,DisplayFacts> unique=new LinkedHashMap<Integer,DisplayFacts>();
            for(DisplayFacts d:displays)need(d!=null&&unique.put(d.id,d)==null,"INPUT_DISPLAY_DUPLICATE");
            List<Integer> unresolved=new ArrayList<Integer>();
            boolean blanked=unique.containsKey(BLANK_LAYER_STACK);
            int count=0;
            for(WindowFacts w:windows){
                need(w!=null,"INPUT_WINDOW_DISPLAY_UNKNOWN");
                if(!unique.containsKey(w.displayId)){
                    // The observed blanked global layer stack does not supply geometry for
                    // physical windows on 0/1. Keep those complete rows for alias checks;
                    // never synthesize a DisplayFacts row or permit any missing VD target.
                    need(blanked&&(w.displayId==0||w.displayId==1),"INPUT_WINDOW_DISPLAY_UNKNOWN");
                    if(!unresolved.contains(w.displayId))unresolved.add(w.displayId);
                }
                need((w.inputConfig&~flags.knownMask)==0,"INPUT_WINDOW_CONFIG_UNKNOWN");
                count+=w.region.length;need(count<=MAX_REGION_RECTS,"INPUT_CENSUS_REGION_LIMIT");
                need(w.inputToken!=null||flags.has(w.inputConfig,"NO_INPUT_CHANNEL"),"INPUT_CHANNEL_UNKNOWN");
            }
            this.ordinal=ordinal;receivedElapsedMs=received;completedElapsedMs=completed;
            this.windows=Collections.unmodifiableList(new ArrayList<WindowFacts>(windows));
            this.displays=Collections.unmodifiableList(new ArrayList<DisplayFacts>(displays));
            unresolvedPhysicalDisplayIds=Collections.unmodifiableList(unresolved);
            this.flags=flags;regionRects=count;this.frameworkCallbackReverseZ=frameworkCallbackReverseZ;
            sha256=hashFacts();
        }
        private byte[] canonicalFacts()throws Refusal{
            try{
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
                out.writeUTF(frameworkCallbackReverseZ
                        ?"hepta.raw-window-infos-census.v2":"hepta.raw-window-infos-census.v1");
                if(frameworkCallbackReverseZ)out.writeUTF(FRAMEWORK_ORDER_SOURCE);
                out.writeLong(ordinal);
                out.writeLong(receivedElapsedMs);out.writeLong(completedElapsedMs);
                out.writeInt(flags.values.size());for(Map.Entry<String,Integer> e:flags.values.entrySet()){out.writeUTF(e.getKey());out.writeInt(e.getValue());}
                out.writeInt(displays.size());for(DisplayFacts d:displays){out.writeInt(d.id);out.writeInt(d.width);out.writeInt(d.height);write(out,d.transform);}
                IdentityHashMap<Object,Integer> tokenIds=new IdentityHashMap<Object,Integer>();
                out.writeInt(windows.size());for(WindowFacts w:windows){
                    out.writeInt(tokenId(tokenIds,w.inputToken));out.writeInt(tokenId(tokenIds,w.windowToken));
                    out.writeInt(w.displayId);out.writeInt(w.uid);out.writeInt(w.pid);out.writeUTF(w.packageName);
                    out.writeInt(w.inputConfig);out.writeInt(w.layoutType);out.writeInt(w.layoutFlags);
                    write(out,w.frame);out.writeInt(w.region.length);for(int[] rect:w.region)write(out,rect);
                    write(out,w.transform);out.writeInt(Float.floatToIntBits(w.alpha));
                }
                out.flush();need(bytes.size()<=1048576,"INPUT_CENSUS_BYTE_LIMIT");
                return bytes.toByteArray();
            }catch(Refusal e){throw e;}catch(Exception e){throw new Refusal("INPUT_CENSUS_HASH_FAILED");}
        }
        private String hashFacts()throws Refusal{
            try{return sha(canonicalFacts());}
            catch(Refusal e){throw e;}catch(Exception e){throw new Refusal("INPUT_CENSUS_HASH_FAILED");}
        }
    }

    /** Lossless diagnostic of the same already-copied census after a refusal.
     * It cannot refresh a sample, resolve a token, or grant input authority.
     * The binary payload is exactly the original hashFacts input, not a second
     * framework read. Integer token IDs express local object identity only. */
    static final int REFUSAL_CENSUS_BASE64_LIMIT=16384;
    static Map<String,Object> refusalEvidence(Census c,Expected e,String refusal,String stage,
            long checked,long deadline){
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.input-channel-refusal-census.v1");
        out.put("diagnostic_only",true);out.put("grants_dispatch",false);
        out.put("serialized_tokens_grant_authority",false);out.put("additional_framework_reads",0);
        out.put("input_attempts_added",0);out.put("currentness_refreshed",false);
        out.put("source","same_immutable_WindowInfosListener_Census_used_by_failed_comparison");
        out.put("refusal_code",refusal);out.put("comparison_stage",stage);
        out.put("comparison_elapsed_ms",checked);out.put("original_dispatch_deadline_elapsed_ms",deadline);
        out.put("complete",false);out.put("status","UNAVAILABLE");
        out.put("payload_encoding",c!=null&&c.frameworkCallbackReverseZ
                ?"base64_gzip_of_hepta.raw-window-infos-census.v2_DataOutputStream"
                :"base64_gzip_of_hepta.raw-window-infos-census.v1_DataOutputStream");
        out.put("base64_limit_bytes",REFUSAL_CENSUS_BASE64_LIMIT);
        out.put("window_order",c!=null&&c.frameworkCallbackReverseZ
                ?Census.FRAMEWORK_ORDER_SOURCE:"original_callback_array_order_not_a_z_order_or_layer_claim");
        out.put("framework_callback_order_provenance",c!=null&&c.frameworkCallbackReverseZ);
        out.put("window_layer","unknown_not_copied_by_framework_adapter");
        out.put("window_name","unknown_not_copied_by_framework_adapter");
        out.put("layout_type_source","actual_InputWindowHandle.layoutParamsType");
        out.put("token_id_semantics","0=null;positive=first_occurrence_identity_across_input_and_window_tokens;-1=expected_token_absent");
        try{
            if(c==null||e==null||checked<0||deadline<=0){
                out.put("unavailable_reason","COMPARISON_SNAPSHOT_UNAVAILABLE");return Collections.unmodifiableMap(out);
            }
            out.put("census_sha256",c.sha256);out.put("callback_ordinal",c.ordinal);
            out.put("callback_received_elapsed_ms",c.receivedElapsedMs);
            out.put("facts_copy_completed_elapsed_ms",c.completedElapsedMs);
            out.put("window_count",c.windows.size());out.put("display_count",c.displays.size());
            out.put("region_rectangle_count",c.regionRects);
            Map<String,Object> expected=new LinkedHashMap<String,Object>();
            expected.put("display_id",e.displayId);expected.put("full_uid",e.fullUid);
            expected.put("profile_user_id",e.userId);expected.put("accessibility_namespace_user_id",e.namespaceUserId);
            expected.put("accessibility_window_id",e.windowId);expected.put("task_id",e.taskId);
            expected.put("package",e.packageName);expected.put("width",e.width);
            expected.put("height",e.height);expected.put("rotation",e.rotation);
            IdentityHashMap<Object,Integer> ids=new IdentityHashMap<Object,Integer>();
            int matches=0,owned=0,touchable=0,foreignTouchable=0,differentTokenTouchable=0;
            for(WindowFacts w:c.windows){
                tokenId(ids,w.inputToken);tokenId(ids,w.windowToken);
                if(w.windowToken==e.axWindowToken)matches++;
                if(w.displayId!=e.displayId)continue;
                owned++;
                if(w.inputToken!=null&&!c.flags.has(w.inputConfig,"NOT_VISIBLE")
                        &&!c.flags.has(w.inputConfig,"NOT_TOUCHABLE")){
                    touchable++;
                    if(w.uid!=e.fullUid||!e.packageName.equals(w.packageName))foreignTouchable++;
                    else if(w.windowToken!=e.axWindowToken)differentTokenTouchable++;
                }
            }
            Integer id=ids.get(e.axWindowToken);
            expected.put("window_token_equivalence_id",id==null?-1:id.intValue());
            out.put("expected",Collections.unmodifiableMap(expected));
            out.put("actual_target_window_token_match_count",matches);
            out.put("owned_display_window_count",owned);out.put("owned_display_touchable_channel_rows",touchable);
            out.put("owned_display_foreign_touchable_channel_rows",foreignTouchable);
            out.put("owned_display_same_owner_different_token_touchable_rows",differentTokenTouchable);
            byte[] raw=c.canonicalFacts();
            out.put("canonical_bytes",raw.length);
            if(!c.sha256.equals(sha(raw))){
                out.put("unavailable_reason","COPIED_CENSUS_HASH_MISMATCH");return Collections.unmodifiableMap(out);
            }
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try(java.util.zip.GZIPOutputStream zip=new java.util.zip.GZIPOutputStream(bytes)){zip.write(raw);}
            byte[] compressed=bytes.toByteArray();
            out.put("gzip_bytes",compressed.length);out.put("gzip_sha256",sha(compressed));
            long encodedLength=4L*((compressed.length+2L)/3L);
            if(encodedLength>REFUSAL_CENSUS_BASE64_LIMIT){
                out.put("unavailable_reason","COMPLETE_CENSUS_EXCEEDS_DIAGNOSTIC_BUDGET");
                return Collections.unmodifiableMap(out);
            }
            String encoded=java.util.Base64.getEncoder().encodeToString(compressed);
            out.put("canonical_census_gzip_base64",encoded);
            out.put("omitted_window_count",0);out.put("omitted_display_count",0);
            out.put("omitted_region_rectangle_count",0);
            out.put("complete",true);out.put("status","COMPLETE");
        }catch(Throwable unavailable){
            out.remove("canonical_census_gzip_base64");
            out.put("complete",false);out.put("status","UNAVAILABLE");
            out.put("unavailable_reason","DIAGNOSTIC_SERIALIZATION_FAILED");
            out.put("failure_class",unavailable.getClass().getName());
        }
        return Collections.unmodifiableMap(out);
    }
    private static String sha(byte[] value)throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(value);
        StringBuilder s=new StringBuilder(64);
        for(byte b:digest)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return s.toString();
    }

    static final class Expected {
        final int displayId,fullUid,userId,namespaceUserId,windowId,taskId,width,height,rotation;
        final String packageName;
        final Object axWindowToken;
        Expected(int display,int uid,int user,int namespace,int window,int task,String pkg,
                int width,int height,int rotation,Object token)throws Refusal{
            need(display>1&&user>0&&namespace>=0&&namespace!=user&&uid/100000==user
                    &&uid%100000>=10000&&uid%100000<90000&&window>=0&&task>0,
                    "INPUT_EXPECTED_OWNER_INVALID");
            need("ctrip.android.view".equals(pkg)&&token!=null&&width>0&&height>0&&width<=4096
                    &&height<=4096&&(long)width*height<=16000000&&rotation>=0&&rotation<=3,
                    "INPUT_EXPECTED_WINDOW_INVALID");
            displayId=display;fullUid=uid;userId=user;namespaceUserId=namespace;windowId=window;taskId=task;
            packageName=pkg;this.width=width;this.height=height;this.rotation=rotation;axWindowToken=token;
        }
    }
    static final class Match {
        final Census census;
        final WindowFacts target;
        final Expected expected;
        final long checkedElapsedMs;
        final int ownedWindows,ownedChannels,foreignDisplayWindows,lowerSameProcessBaseWindows;
        private final double[] logicalFrame;
        Match(Census c,WindowFacts w,Expected e,long now,int owned,int channels,int foreign,double[] frame){
            this(c,w,e,now,owned,channels,foreign,frame,0);
        }
        Match(Census c,WindowFacts w,Expected e,long now,int owned,int channels,int foreign,double[] frame,int lower){
            census=c;target=w;expected=e;checkedElapsedMs=now;ownedWindows=owned;ownedChannels=channels;
            foreignDisplayWindows=foreign;logicalFrame=frame.clone();lowerSameProcessBaseWindows=lower;
        }
        Map<String,Object> evidence(){
            Map<String,Object> v=new LinkedHashMap<String,Object>();
            v.put("schema","hepta.input-channel-isolation-readonly.v1");
            v.put("source","raw_WindowInfosListener_callback_and_actual_accessibility_window_token");
            v.put("census_sha256",census.sha256);v.put("callback_ordinal",census.ordinal);
            v.put("callback_received_elapsed_ms",census.receivedElapsedMs);v.put("facts_copy_completed_elapsed_ms",census.completedElapsedMs);
            v.put("checked_elapsed_ms",checkedElapsedMs);v.put("window_count",census.windows.size());
            v.put("display_count",census.displays.size());v.put("region_rectangle_count",census.regionRects);
            List<Map<String,Object>> blanked=new ArrayList<Map<String,Object>>();
            for(DisplayFacts d:census.displays)if(d.blankedLayerStack){
                Map<String,Object> row=new LinkedHashMap<String,Object>();
                row.put("display_id",d.id);row.put("width",d.width);row.put("height",d.height);
                List<Integer> bits=new ArrayList<Integer>();for(float x:d.transform)bits.add(Float.floatToRawIntBits(x));
                row.put("transform_float32_bits",Collections.unmodifiableList(bits));
                row.put("can_be_input_target",false);blanked.add(Collections.unmodifiableMap(row));
            }
            v.put("blanked_layer_stack_display_count",blanked.size());
            v.put("blanked_layer_stack_displays",Collections.unmodifiableList(blanked));
            List<Map<String,Object>> unresolved=new ArrayList<Map<String,Object>>();
            int unresolvedWindows=0;
            for(Integer id:census.unresolvedPhysicalDisplayIds){
                int windows=0,channels=0;
                for(WindowFacts w:census.windows)if(w.displayId==id.intValue()){
                    windows++;if(w.inputToken!=null)channels++;
                }
                Map<String,Object> row=new LinkedHashMap<String,Object>();
                row.put("display_id",id);row.put("display_facts_present",false);
                row.put("geometry_known",false);row.put("can_be_input_target",false);
                row.put("window_count",windows);row.put("input_token_present_count",channels);
                row.put("input_token_null_count",windows-channels);
                unresolved.add(Collections.unmodifiableMap(row));unresolvedWindows+=windows;
            }
            v.put("unresolved_physical_display_count",unresolved.size());
            v.put("unresolved_physical_display_windows",Collections.unmodifiableList(unresolved));
            v.put("unresolved_physical_window_count",unresolvedWindows);
            v.put("omitted_window_count",0);v.put("owned_display_window_count",ownedWindows);
            v.put("owned_display_channel_count",ownedChannels);v.put("other_display_window_count",foreignDisplayWindows);
            v.put("framework_callback_order_provenance",census.frameworkCallbackReverseZ);
            v.put("window_order",census.frameworkCallbackReverseZ?Census.FRAMEWORK_ORDER_SOURCE:"unknown");
            v.put("lower_same_process_base_application_windows",lowerSameProcessBaseWindows);
            v.put("lower_windows_excluded_for_calendar_point",lowerSameProcessBaseWindows>0);
            v.put("target_profile_user_id",expected.userId);v.put("accessibility_namespace_user_id",expected.namespaceUserId);
            v.put("full_uid",expected.fullUid);v.put("package",expected.packageName);v.put("display_id",expected.displayId);
            v.put("accessibility_window_id",expected.windowId);v.put("observed_task_id",expected.taskId);
            v.put("display_width",expected.width);v.put("display_height",expected.height);v.put("display_rotation",expected.rotation);
            v.put("actual_window_token_match_count",1);v.put("actual_input_token_present",true);
            v.put("cross_display_input_or_window_token_aliases",0);v.put("ambiguous_owned_channel_rows",0);
            v.put("raw_frame",ints(target.frame));v.put("logical_frame",doubles(logicalFrame));
            v.put("raw_window_transform",floats(target.transform));v.put("input_config",target.inputConfig);
            v.put("input_config_constants",census.flags.values);
            v.put("global_monitor_isolation_basis","AOSP_fresh_channel_pair_and_single_display_registration");
            v.put("global_monitor_tokens_observed",false);v.put("vendor_dispatcher_qualified",false);
            v.put("privileged_post_census_mirror_excluded",false);v.put("atomic_surface_epoch_compare_and_dispatch",false);
            v.put("date_rectangle_verified",false);v.put("grants_dispatch",false);v.put("input_attempts",0);
            return Collections.unmodifiableMap(v);
        }
    }

    static Match inspect(Census c,Expected e,long now,long deadline)throws Refusal{
        // Read-only/general channel inspection keeps the original unique-recipient rule.
        return inspect(c,e,now,deadline,false);
    }

    static Match inspectCalendar(Census c,Expected e,BrokerProtocol.CalendarDate date,
            long now,long deadline)throws Refusal{
        // A point-bound result is never exposed before the target's actual touchable
        // region and date/image geometry have both passed. This creates no input permit.
        Match match=inspect(c,e,now,deadline,true);
        calendarPoint(match,date,now,deadline);
        return match;
    }

    private static Match inspect(Census c,Expected e,long now,long deadline,
            boolean calendarPointBound)throws Refusal{
        need(c!=null&&e!=null&&deadline>0&&now>=c.completedElapsedMs&&now<deadline
                &&now-c.receivedElapsedMs<=MAX_CALLBACK_AGE_MS,"INPUT_CENSUS_STALE");
        DisplayFacts display=null;for(DisplayFacts d:c.displays)if(d.id==e.displayId)display=d;
        need(display!=null&&display.width==e.width&&display.height==e.height,"INPUT_DISPLAY_GEOMETRY_MISMATCH");
        WindowFacts target=null,firstTouchable=null;int matches=0,owned=0,foreign=0,lower=0;
        IdentityHashMap<Object,Integer> ownedInputs=new IdentityHashMap<Object,Integer>();
        IdentityHashMap<Object,Integer> ownedWindows=new IdentityHashMap<Object,Integer>();
        for(WindowFacts w:c.windows){
            if(w.displayId==e.displayId){
                owned++;
                if(w.inputToken!=null)ownedInputs.put(w.inputToken,ownedInputs.containsKey(w.inputToken)?ownedInputs.get(w.inputToken)+1:1);
                if(w.windowToken!=null)ownedWindows.put(w.windowToken,ownedWindows.containsKey(w.windowToken)?ownedWindows.get(w.windowToken)+1:1);
                need(!c.flags.has(w.inputConfig,"CLONE")&&!c.flags.has(w.inputConfig,"SPY"),"INPUT_OWNED_SPY_OR_CLONE");
                boolean visibleTouchable=!c.flags.has(w.inputConfig,"NOT_VISIBLE")
                        &&!c.flags.has(w.inputConfig,"NOT_TOUCHABLE");
                // Even an inputless visible row before the target leaves uncertain
                // routing/occlusion. It cannot authorize the lower-window exception.
                if(visibleTouchable&&firstTouchable==null)firstTouchable=w;
                if(w.inputToken!=null&&visibleTouchable){
                    need(w.uid==e.fullUid&&e.packageName.equals(w.packageName),"INPUT_FOREIGN_TOUCH_RECIPIENT");
                    if(w.windowToken!=e.axWindowToken){
                        // Android16 dispatch searches the real callback order from front to
                        // back. Only a plain same-process base application window BELOW
                        // the bound target may remain visible without receiving its DOWN.
                        // The later calendarPoint check still must hit the target region.
                        need(calendarPointBound&&c.frameworkCallbackReverseZ
                                &&firstTouchable.windowToken==e.axWindowToken,
                                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
                        requireOrdinaryLowerWindow(w,firstTouchable,e,display);
                        lower++;
                    }
                }
            }else foreign++;
            if(w.windowToken==e.axWindowToken){matches++;target=w;}
        }
        need(matches==1&&target!=null,"INPUT_WINDOW_TOKEN_MATCH_NOT_UNIQUE");
        need(target.displayId==e.displayId&&target.uid==e.fullUid&&target.pid>0
                &&target.packageName.equals(e.packageName)&&target.inputToken!=null,"INPUT_WINDOW_OWNER_MISMATCH");
        need(target.inputToken!=target.windowToken,"INPUT_TOKEN_NAMESPACES_COLLIDE");
        for(Integer n:ownedInputs.values())need(n.intValue()==1,"INPUT_OWNED_CHANNEL_AMBIGUOUS");
        for(Integer n:ownedWindows.values())need(n.intValue()==1,"INPUT_OWNED_WINDOW_AMBIGUOUS");
        if(lower>0)for(Object input:ownedInputs.keySet())
            need(!ownedWindows.containsKey(input),"INPUT_TOKEN_NAMESPACES_COLLIDE");
        for(WindowFacts w:c.windows)if(w.displayId!=e.displayId){
            need(w.inputToken==null||!ownedInputs.containsKey(w.inputToken),"INPUT_CHANNEL_CROSS_DISPLAY_ALIAS");
            need(w.windowToken==null||!ownedWindows.containsKey(w.windowToken),"INPUT_WINDOW_CROSS_DISPLAY_ALIAS");
            if(lower>0)need((w.inputToken==null||!ownedWindows.containsKey(w.inputToken))
                    &&(w.windowToken==null||!ownedInputs.containsKey(w.windowToken)),
                    "INPUT_CROSS_DISPLAY_TOKEN_NAMESPACE_ALIAS");
        }
        for(String name:new String[]{"NO_INPUT_CHANNEL","NOT_VISIBLE","NOT_TOUCHABLE","SPY","CLONE",
                "DUPLICATE_TOUCH_TO_WALLPAPER","IS_WALLPAPER","SLIPPERY"})
            need(!c.flags.has(target.inputConfig,name),"INPUT_TARGET_NOT_SIMPLE_TOUCH_WINDOW");
        need(target.alpha>0&&positive(target.frame)&&target.region.length>0,"INPUT_TARGET_GEOMETRY_UNAVAILABLE");
        rectilinear(display.transform);rectilinear(target.transform);
        double[] logical=mapRect(display.transform,target.frame);
        need(logical[0]>=0&&logical[1]>=0&&logical[2]<=e.width&&logical[3]<=e.height
                &&logical[0]<logical[2]&&logical[1]<logical[3],"INPUT_TARGET_OUTSIDE_OWNED_DISPLAY");
        return new Match(c,target,e,now,owned,ownedInputs.size(),foreign,logical,lower);
    }

    private static void requireOrdinaryLowerWindow(WindowFacts lower,WindowFacts top,
            Expected e,DisplayFacts display)throws Refusal{
        // TYPE_BASE_APPLICATION is the Android public value 1. No dialogs, overlays,
        // observers, vendor input flags, other processes or missing tokens enter this case.
        need(top.layoutType==1&&lower.layoutType==1&&top.inputConfig==0&&lower.inputConfig==0
                &&top.pid>0&&lower.pid==top.pid&&lower.uid==top.uid
                &&lower.packageName.equals(top.packageName)&&lower.windowToken!=null
                &&lower.inputToken!=null&&lower.inputToken!=lower.windowToken,
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        need(lower.alpha>0&&positive(lower.frame)&&lower.region.length>0,
                "INPUT_ADDITIONAL_OWNED_TOUCH_RECIPIENT");
        rectilinear(display.transform);rectilinear(lower.transform);
        double[] logical=mapRect(display.transform,lower.frame);
        need(logical[0]>=0&&logical[1]>=0&&logical[2]<=e.width&&logical[3]<=e.height
                &&logical[0]<logical[2]&&logical[1]<logical[3],"INPUT_LOWER_WINDOW_OUTSIDE_OWNED_DISPLAY");
    }

    /**
     * Restricts the candidate point to this live matched window. It does not
     * prove that the point represents the requested day; that is a post-effect
     * FORM observation obligation. No input or authority is created here.
     */
    static double[] calendarPoint(Match match,BrokerProtocol.CalendarDate date,long now,long deadline)throws Refusal{
        need(match!=null&&date!=null,"CALENDAR_MATCH_REQUIRED");
        Expected e=match.expected;Census c=match.census;
        need(now>=match.checkedElapsedMs&&now<deadline&&now-c.receivedElapsedMs<=MAX_CALLBACK_AGE_MS,
                "CALENDAR_MATCH_STALE");
        need(date.width==e.width&&date.height==e.height&&date.rotation==e.rotation,
                "CALENDAR_IMAGE_GEOMETRY_CHANGED");
        double[] frame=match.logicalFrame;
        need(date.left>=frame[0]&&date.top>=frame[1]&&date.right<=frame[2]&&date.bottom<=frame[3],
                "CALENDAR_RECT_OUTSIDE_MATCHED_WINDOW");
        double x=((double)date.left+date.right)/2.0,y=((double)date.top+date.bottom)/2.0;
        int hitX=(int)Math.floor(x),hitY=(int)Math.floor(y);
        DisplayFacts display=null;for(DisplayFacts d:c.displays)if(d.id==e.displayId)display=d;
        need(display!=null,"CALENDAR_DISPLAY_MISSING");
        boolean touchable=false;
        for(int[] raw:match.target.region){
            double[] logical=mapRect(display.transform,raw);
            // Conservative interior of the logical-space integer hit region.
            // No target-local coordinate conversion is applied to injected
            // points: Android's injection API already accepts logical space.
            if(hitX>=Math.ceil(logical[0])&&hitY>=Math.ceil(logical[1])
                    &&hitX<Math.floor(logical[2])&&hitY<Math.floor(logical[3]))touchable=true;
        }
        need(touchable,"CALENDAR_POINT_OUTSIDE_TOUCHABLE_REGION");
        return new double[]{x,y};
    }

    private static float[] matrix(float[] v)throws Refusal{
        need(v!=null&&v.length==9,"INPUT_TRANSFORM_INCOMPLETE");
        for(float x:v)need(Float.isFinite(x),"INPUT_TRANSFORM_NONFINITE");
        return v.clone();
    }
    private static void rectilinear(float[] v)throws Refusal{
        need(v[6]==0&&v[7]==0&&v[8]==1,"INPUT_TRANSFORM_PERSPECTIVE");
        double determinant=(double)v[0]*v[4]-(double)v[1]*v[3];
        need(determinant>0&&Double.isFinite(determinant),"INPUT_TRANSFORM_INVALID");
        need((v[1]==0&&v[3]==0&&v[0]!=0&&v[4]!=0)||(v[0]==0&&v[4]==0&&v[1]!=0&&v[3]!=0),
                "INPUT_TRANSFORM_NOT_AXIS_ALIGNED");
    }
    private static double[] mapRect(float[] m,int[] r){
        double l=Double.POSITIVE_INFINITY,t=l,rr=Double.NEGATIVE_INFINITY,b=rr;
        for(int x:new int[]{r[0],r[2]})for(int y:new int[]{r[1],r[3]}){
            double px=(double)m[0]*x+(double)m[1]*y+m[2],py=(double)m[3]*x+(double)m[4]*y+m[5];
            l=Math.min(l,px);t=Math.min(t,py);rr=Math.max(rr,px);b=Math.max(b,py);
        }return new double[]{l,t,rr,b};
    }
    private static boolean positive(int[] r){return r.length==4&&r[0]<r[2]&&r[1]<r[3];}
    private static int tokenId(IdentityHashMap<Object,Integer> ids,Object token){
        if(token==null)return 0;Integer old=ids.get(token);if(old!=null)return old.intValue();int next=ids.size()+1;ids.put(token,next);return next;
    }
    private static void write(DataOutputStream out,int[] v)throws IOException{for(int x:v)out.writeInt(x);}
    private static void write(DataOutputStream out,float[] v)throws IOException{for(float x:v)out.writeInt(Float.floatToIntBits(x));}
    private static List<Integer> ints(int[] v){List<Integer> out=new ArrayList<Integer>();for(int x:v)out.add(x);return Collections.unmodifiableList(out);}
    private static List<Float> floats(float[] v){List<Float> out=new ArrayList<Float>();for(float x:v)out.add(x);return Collections.unmodifiableList(out);}
    private static List<Double> doubles(double[] v){List<Double> out=new ArrayList<Double>();for(double x:v)out.add(x);return Collections.unmodifiableList(out);}
}
