package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Public-mode-only preservation of dormant foreign history. No task mutation.
 * The private dedicated-profile admission remains a separate, stricter policy.
 * Live user-10 root/leaf admission must additionally use the original Binder census.
 */
public final class PublicProfileRecentHistory {
    public static final String SCHEMA="hepta.public-profile-preserved-recents.v2";
    private static final String INTERNAL="  Recent tasks:\n",VISIBLE="  Visible recent tasks (most recent first):\n";
    private static final Pattern HEAD=Pattern.compile("(?m)^  \\* Recent #([0-9]+): (Task\\{([0-9a-f]+) #([0-9]+) [^{}\\r\\n]+\\})$");
    private static final Pattern AGE=Pattern.compile("(?m)^    lastActiveTime=(0|[1-9][0-9]*) \\(inactive for (0|[1-9][0-9]*)s\\)$");
    private static final Set<Integer> NONE=Collections.emptySet();
    private PublicProfileRecentHistory(){}
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
    private static long decimal(String value){try{need(value!=null&&value.matches("0|[1-9][0-9]*"),"PUBLIC_HISTORY_INTEGER");return Long.parseLong(value);}
        catch(NumberFormatException bad){throw new IllegalArgumentException("PUBLIC_HISTORY_INTEGER_RANGE",bad);}}
    private static Matcher one(Pattern pattern,String text,String code){Matcher m=pattern.matcher(text);need(m.find(),code);Matcher result=pattern.matcher(text);need(result.find()&&!m.find(),code);return result;}
    private static Matcher one(String regex,String text,String code){return one(Pattern.compile(regex,Pattern.MULTILINE),text,code);}
    private static List<Matcher> matches(Pattern pattern,String text){List<Matcher> out=new ArrayList<Matcher>();Matcher scan=pattern.matcher(text);
        while(scan.find()){Matcher saved=pattern.matcher(text);need(saved.find(scan.start()),"PUBLIC_HISTORY_PATTERN");out.add(saved);}return out;}
    private static boolean targetPackage(String text,ProfileTarget target){return text!=null&&Pattern.compile("(?<![A-Za-z0-9_.])"+Pattern.quote(target.packageName)+"(?=$|[^A-Za-z0-9_.])").matcher(text).find();}
    private static boolean uidText(String text,int uid){return text!=null&&Pattern.compile("(?<![0-9])"+uid+"(?=$|[^0-9])").matcher(text).find();}
    private static boolean targetUidText(String text,ProfileTarget target){
        String formatted="u"+target.profile.userId+"a"+(target.fullUid%100000-10000);
        return uidText(text,target.fullUid)||Pattern.compile("(?<![A-Za-z0-9])"+Pattern.quote(formatted)+"(?=$|[^A-Za-z0-9])").matcher(text).find();
    }
    private static boolean component(String value){return value!=null&&value.matches("[A-Za-z][A-Za-z0-9_.]*/[A-Za-z_.$][A-Za-z0-9_.$]*");}
    private static void append(StringBuilder out,String value){out.append(value.length()).append(':').append(value).append('\n');}

    private static final class Row {
        final PublicOwnGroupPhysicalFence.RecentRecord fact;final String body,stable,activities,affinityLine,rootAffinityLine;
        final long lastActive,age;boolean visible,hasTask;
        Row(PublicOwnGroupPhysicalFence.RecentRecord f,String body){
            fact=f;this.body=body;activities=one("^    Activities=(\\[[^\\r\\n]*\\])$",body,"PUBLIC_HISTORY_ACTIVITIES").group(1);
            Matcher at=one(AGE,body,"PUBLIC_HISTORY_LAST_ACTIVE");lastActive=decimal(at.group(1));age=decimal(at.group(2));
            stable=body.substring(0,at.start())+"    lastActiveTime="+at.group(1)+" (inactive for 0s)"+body.substring(at.end());
            affinityLine=optional("^    affinity=([^\\r\\n]*)$",body);rootAffinityLine=optional("^    rootAffinity=([^\\r\\n]*)$",body);
            need(!Pattern.compile("(?m)^\\s*(?:affinity|rootAffinity)=").matcher(body).find()
                    ||(!affinityLine.isEmpty()||!rootAffinityLine.isEmpty()),"PUBLIC_HISTORY_AFFINITY_AMBIGUOUS");
        }
        Map<String,Object> evidence(){Map<String,Object> v=new LinkedHashMap<String,Object>();
            v.put("task_id",fact.task);v.put("task_token",fact.token);v.put("user_id",fact.user);v.put("full_uid",fact.uid);
            v.put("root_task_id",fact.root);v.put("last_display_id",fact.display);v.put("label",fact.label);
            v.put("label_affinity",fact.affinity);v.put("affinity",affinityLine);v.put("root_affinity",rootAffinityLine);
            v.put("base_component",fact.base);v.put("activity_component",fact.activity);v.put("intent_flags",fact.flags);
            v.put("activities",activities);v.put("last_active_time",lastActive);v.put("inactive_seconds",age);
            v.put("visible_recent",visible);v.put("visible_has_task",visible?Boolean.valueOf(hasTask):JSONObject.NULL);
            v.put("stable_body_sha256",ProfileIdentity.sha(stable));return Collections.unmodifiableMap(v);}
    }
    static Map<String,Object> dormantRecordEvidence(PublicOwnGroupPhysicalFence.RecentRecord fact){
        need(fact!=null,"PUBLIC_HISTORY_DORMANT_RECORD_MISSING");Row row=new Row(fact,fact.rawBody);
        row.visible=fact.visible;row.hasTask=fact.hasTask;return row.evidence();
    }
    /** Preserve one complete dormant Android profile-HOME routing record.
     * This is only history classification. The row remains in every history
     * digest/comparison; live TaskInfo, window, UID and selected-target checks
     * still run independently. No task/display mutation or cleanup is granted. */
    private static boolean dormantProfileHome(Row row,ProfileTarget target){
        PublicOwnGroupPhysicalFence.RecentRecord f=row.fact;
        int systemUid=target.profile.userId*100000+1000;
        if(f.uid!=systemUid
                ||!"android/com.android.internal.app.ForwardIntentToParent".equals(f.base)
                ||!"android/com.android.internal.app.IntentForwarderActivity".equals(f.activity))return false;
        need(f.user==target.profile.userId&&f.root==f.task&&(f.display==0||f.display==1)
                &&f.affinity.equals(systemUid+":android")&&row.affinityLine.equals(f.affinity)
                &&row.rootAffinityLine.isEmpty()
                &&f.label.matches("Task\\{[0-9a-f]+ #[0-9]+ type=home A="+systemUid+":android nonResizable\\}"),
                "PUBLIC_HISTORY_SYSTEM_HOME_IDENTITY");
        need(!row.visible&&!row.hasTask&&"[]".equals(row.activities),
                "PUBLIC_HISTORY_SYSTEM_HOME_ACTIVE");
        need("android/com.android.internal.app.ForwardIntentToParent".equals(homeField(row,"origActivity",
                "PUBLIC_HISTORY_SYSTEM_HOME_ALIAS")),"PUBLIC_HISTORY_SYSTEM_HOME_ALIAS");
        need("false isPersistable=false activityType=2".equals(homeField(row,"autoRemoveRecents",
                "PUBLIC_HISTORY_SYSTEM_HOME_TYPE")),"PUBLIC_HISTORY_SYSTEM_HOME_TYPE");
        need(homeField(row,"intent","PUBLIC_HISTORY_SYSTEM_HOME_INTENT").matches(
                "\\{act=android\\.intent\\.action\\.MAIN cat=\\[android\\.intent\\.category\\.HOME\\] flg=0x10800000(?: xflg=0x4)? cmp=android/com\\.android\\.internal\\.app\\.ForwardIntentToParent\\}"),
                "PUBLIC_HISTORY_SYSTEM_HOME_INTENT");
        need("false".equals(homeField(row,"hasChildPipActivity","PUBLIC_HISTORY_SYSTEM_HOME_PIP")),
                "PUBLIC_HISTORY_SYSTEM_HOME_PIP");
        need("false".equals(homeField(row,"isPerceptible","PUBLIC_HISTORY_SYSTEM_HOME_PERCEPTIBLE")),
                "PUBLIC_HISTORY_SYSTEM_HOME_PERCEPTIBLE");
        return true;
    }
    private static String homeField(Row row,String name,String code){
        return one("^    "+Pattern.quote(name)+"=([^\\r\\n]*)$",row.body,code).group(1);
    }
    private static String optional(String regex,String text){Matcher m=Pattern.compile(regex,Pattern.MULTILINE).matcher(text);
        if(!m.find())return "";String value=m.group(1);need(!m.find(),"PUBLIC_HISTORY_DUPLICATE_AFFINITY");return value;}
    private static final class VisibleRow {
        final int id;final String stable;
        VisibleRow(int id,String stable){this.id=id;this.stable=stable;}
    }
    /** Full raw read and derived facts. It is observation only, never cleanup authority. */
    public static final class Snapshot {
        private final String raw,preamble,encodedRecents;private final boolean hiddenField;
        private final ProfileTarget target;
        private final PublicOwnGroupPhysicalFence.RecentCensus census;
        private final Map<Integer,Row> rows;
        private final List<VisibleRow> visible;
        private final Map<Integer,String> tokens;
        private final Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> dormant;
        private final Map<String,Object> currentReadEvidence;
        private Snapshot(String raw,ProfileTarget target)throws Exception{this(raw,target,null);}
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof)throws Exception{
            this(raw,target,proof,null);
        }
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            this(raw,target,proof,owned,null);
        }
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained)throws Exception{
            this(raw,target,proof,owned,retained,null);
        }
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current)throws Exception{
            this(raw,target,proof,owned,retained,current,null);
        }
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,null);
        }
        private Snapshot(String raw,ProfileTarget target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents)throws Exception{
            need(recordedRecents==null||recorded!=null,"PUBLIC_HISTORY_RECENT_ENCODING_CONTEXT");
            need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0&&ProfileTarget.supportsPackage(target.packageName),"PUBLIC_HISTORY_TARGET");
            byte[] bytes=raw==null?null:raw.getBytes(StandardCharsets.UTF_8);
            need(bytes!=null&&bytes.length>0&&bytes.length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES,"PUBLIC_HISTORY_RAW_BOUND");
            need(current==null||retained==null,"PUBLIC_HISTORY_CURRENT_AND_RETAINED_READ_CONFLICT");
            need(recorded==null||proof==null&&owned==null&&retained==null&&current==null,"PUBLIC_HISTORY_REPLAY_CONTEXT");
            this.raw=raw;this.target=target;PublicOwnGroupPhysicalFence.RecentCensus parsedCensus=current!=null?current.claim(raw,target,current.live)
                    :owned!=null&&retained!=null&&retained.preservesTargetHistory()?PublicOwnGroupPhysicalFence.inspectRetainedOwnedRecents(raw,proof,owned,retained)
                    :owned!=null?PublicOwnGroupPhysicalFence.inspectOwnedRecents(raw,proof,owned)
                    :retained!=null?PublicOwnGroupPhysicalFence.inspectRetainedRecents(raw,proof,retained)
                    :proof==null?PublicOwnGroupPhysicalFence.inspectRecents(raw):PublicOwnGroupPhysicalFence.inspectRecents(raw,proof);
            census=recorded==null?parsedCensus:ProfileTaskFragments.replay(parsedCensus,recorded,target);
            encodedRecents=ProfileTaskFragments.required(census)
                    ?recordedRecents==null?ProfileTaskFragments.encode(raw):recordedRecents:null;
            if(current!=null)dormant=current.dormantRecords();
            else if(retained!=null&&retained.preservesTargetHistory()){
                Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> records=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
                for(int id:retained.preserved.ids()){
                    PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);retained.preserved.requireRecord(row);records.put(id,row);
                }
                dormant=Collections.unmodifiableMap(records);
            }else dormant=Collections.<Integer,PublicOwnGroupPhysicalFence.RecentRecord>emptyMap();
            currentReadEvidence=current==null?Collections.<String,Object>emptyMap():current.evidence();
            int begin=raw.indexOf(INTERNAL),end=raw.indexOf(VISIBLE);boolean omitted=end<0;
            // The full census above has already validated the narrow omitted-Visible shape.
            need(begin>=0&&begin==raw.lastIndexOf(INTERNAL)&&(omitted||end>begin&&end==raw.lastIndexOf(VISIBLE)),"PUBLIC_HISTORY_SECTIONS");
            String prefix=raw.substring(0,begin);hiddenField=prefix.contains("\nmHiddenTasks=");
            preamble=prefix.replaceAll("(?m)^mHiddenTasks=\\[[^\\r\\n]*\\]\\n","");
            String internal=raw.substring(begin+INTERNAL.length(),omitted?raw.length():end),vis=omitted?"":raw.substring(end+VISIBLE.length());
            List<Matcher> heads=matches(HEAD,internal);Map<Integer,Row> parsed=new LinkedHashMap<Integer,Row>();
            Map<Integer,String> ts=new LinkedHashMap<Integer,String>();Map<String,Integer> tokenOwners=new HashMap<String,Integer>();
            need(!heads.isEmpty()&&heads.size()<=ProfileTaskPolicy.MAX_LEAVES,"PUBLIC_HISTORY_ROW_BOUND");
            for(int i=0;i<heads.size();i++){
                Matcher h=heads.get(i);int id=(int)decimal(h.group(4));PublicOwnGroupPhysicalFence.RecentRecord f=census.records.get(id);
                need(decimal(h.group(1))==i&&f!=null&&f.token.equals(h.group(3))&&f.label.equals(h.group(2)),"PUBLIC_HISTORY_ROW_IDENTITY");
                String body=internal.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():internal.length());
                Row row=new Row(f,body);need(parsed.put(id,row)==null,"PUBLIC_HISTORY_DUPLICATE_ID");putToken(ts,tokenOwners,id,f.token);
            }
            need(parsed.keySet().equals(census.records.keySet()),"PUBLIC_HISTORY_MEMBERSHIP");
            List<VisibleRow> visibleRows=new ArrayList<VisibleRow>();List<Matcher> visibleHeads=omitted?Collections.<Matcher>emptyList():PublicOwnGroupPhysicalFence.visibleRecentHeaders(vis);
            for(int i=0;i<visibleHeads.size();i++){
                Matcher h=visibleHeads.get(i);need(decimal(h.group(1))==i,"PUBLIC_HISTORY_VISIBLE_ORDER");
                String body=vis.substring(h.end(),i+1<visibleHeads.size()?visibleHeads.get(i+1).start():vis.length());
                Matcher identity=one("^    id=([0-9]+) userId=([0-9]+) hasTask=(true|false) lastActiveTime=([0-9]+)$",body,"PUBLIC_HISTORY_VISIBLE_IDENTITY");
                int id=(int)decimal(identity.group(1));Row row=parsed.get(id);
                need(row!=null&&!row.visible&&row.fact.user==decimal(identity.group(2))&&row.lastActive==decimal(identity.group(4)),"PUBLIC_HISTORY_VISIBLE_DISAGREES");
                row.visible=true;row.hasTask="true".equals(identity.group(3));visibleRows.add(new VisibleRow(id,body));
            }
            for(Map.Entry<Integer,String> hidden:census.hiddenLabels.entrySet()){
                Matcher label=one("^Task\\{([0-9a-f]+) #([0-9]+) [^{}\\r\\n]+\\}$",hidden.getValue(),"PUBLIC_HISTORY_HIDDEN_LABEL");
                need(decimal(label.group(2))==hidden.getKey(),"PUBLIC_HISTORY_HIDDEN_ID");
                Row known=parsed.get(hidden.getKey());need(known==null||known.fact.label.equals(hidden.getValue()),"PUBLIC_HISTORY_HIDDEN_LABEL_DISAGREES");
                putToken(ts,tokenOwners,hidden.getKey(),label.group(1));
            }
            rows=Collections.unmodifiableMap(parsed);visible=Collections.unmodifiableList(visibleRows);tokens=Collections.unmodifiableMap(ts);
        }
        private void requireForeign(Set<Integer> owned){
            for(Row r:rows.values())if(r.fact.user==target.profile.userId&&!owned.contains(r.fact.task)){
                PublicOwnGroupPhysicalFence.RecentRecord known=dormant.get(r.fact.task);
                if(known!=null){
                    need(known.identity.equals(r.fact.identity)&&known.rawBody.equals(r.fact.rawBody)
                            &&known.uid==target.fullUid&&!r.visible&&!r.hasTask&&"[]".equals(r.activities),
                            "PUBLIC_HISTORY_CURRENT_DORMANT_CHANGED");
                    continue;
                }
                // All producer identity fields remain in the stable body. A package/UID
                // hint in ANY of them vetoes the foreign classification.
                need(r.fact.uid!=target.fullUid&&!targetPackage(r.fact.label+"\n"+r.body,target)
                        &&!targetUidText(r.fact.label+"\n"+r.body,target),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");
                if(dormantProfileHome(r,target))continue;
                need(r.fact.uid/100000==target.profile.userId&&r.fact.uid%100000>=10000&&component(r.fact.base)&&component(r.fact.activity)
                        &&!r.fact.affinity.isEmpty()&&r.fact.affinity.startsWith(r.fact.uid+":")
                        &&r.affinityLine.equals(r.fact.affinity),"PUBLIC_HISTORY_FOREIGN_IDENTITY_AMBIGUOUS");
                // Complete physical foreign records may stay active. This history
                // observation does not replace the independent live TaskInfo/UID
                // scope or physical Activity/Window cross-joins at admission.
                need("[]".equals(r.activities)&&(!r.visible||!r.hasTask)
                        ||ProfileTargetForeground.foreignPhysical(r.fact,target),"PUBLIC_HISTORY_FOREIGN_RECENT_ACTIVE");
            }
            for(Map.Entry<Integer,String> h:census.hiddenLabels.entrySet())if(!owned.contains(h.getKey())&&!rows.containsKey(h.getKey())){
                Matcher affinity=one("(?:^| )A=([0-9]+):([^ }]+)",h.getValue(),"PUBLIC_HISTORY_DETACHED_HIDDEN_USER_UNKNOWN");
                long uid=decimal(affinity.group(1));need(uid<=Integer.MAX_VALUE,"PUBLIC_HISTORY_HIDDEN_UID");
                // A detached profile label has no Activities/UID census. It is not
                // promoted to a proven dormant foreign task; preserve and refuse it.
                need(uid/100000!=target.profile.userId,"PUBLIC_HISTORY_DETACHED_PROFILE_HIDDEN_UNKNOWN");
                need(uid!=target.fullUid,"PUBLIC_HISTORY_TARGET_HIDDEN_PRESENT");
            }
        }
        private String history(Set<Integer> owned){return history(owned,false);}
        private String history(Set<Integer> owned,boolean runtime){StringBuilder out=new StringBuilder();
            append(out,runtime?preamble.replaceAll("(?m)^(mFreezeTaskListReordering(?:PendingTimeout)?)=(?:true|false)$","$1=false"):preamble);
            append(out,runtime?"hidden_field=complete_observation":"hidden_field="+hiddenField);
            for(Row r:rows.values())if(!owned.contains(r.fact.task)){append(out,"internal|"+r.fact.label);append(out,r.stable);}
            for(VisibleRow r:visible)if(!owned.contains(r.id)){append(out,"visible|"+r.id);append(out,r.stable);}
            for(Map.Entry<Integer,String> h:census.hiddenLabels.entrySet())if(!owned.contains(h.getKey()))append(out,"hidden|"+h.getValue());
            return out.toString();}
        private void sameHistory(Snapshot after,Set<Integer> own,long maxAgeAdvance){
            need(maxAgeAdvance>=0,"PUBLIC_HISTORY_AGE_INTERVAL");
            need(after!=null&&target.same(after.target)&&history(own).equals(after.history(own)),"PUBLIC_HISTORY_CHANGED");
            for(Row r:rows.values())if(!own.contains(r.fact.task)){
                Row later=after.rows.get(r.fact.task);need(later!=null&&later.lastActive==r.lastActive&&later.age>=r.age
                        &&later.age-r.age<=maxAgeAdvance,"PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED");}
        }
        private Set<Integer> runtimeExcluded(Set<Integer> own){
            Set<Integer> excluded=new LinkedHashSet<Integer>(own);
            excluded.addAll(census.unrelatedPhysicalIds(own,target));return excluded;
        }
        private String protectedHistory(Set<Integer> own){return history(runtimeExcluded(own),true);}
        private String physicalHistory(Set<Integer> own){
            Set<Integer> physical=census.unrelatedPhysicalIds(own,target);StringBuilder out=new StringBuilder();
            for(Row r:rows.values())if(physical.contains(r.fact.task)){append(out,"internal|"+r.fact.label);append(out,r.stable);}
            for(VisibleRow r:visible)if(physical.contains(r.id)){append(out,"visible|"+r.id);append(out,r.stable);}
            for(Map.Entry<Integer,String> h:census.hiddenLabels.entrySet())if(physical.contains(h.getKey()))append(out,"hidden|"+h.getValue());
            return out.toString();
        }
        private void sameProtectedHistory(Snapshot after,Set<Integer> own,long maxAgeAdvance){
            need(maxAgeAdvance>=0&&after!=null&&target.same(after.target),"PUBLIC_HISTORY_RUNTIME_SCOPE");
            census.requirePhysicalIdentities(after.census,own,target);
            need(protectedHistory(own).equals(after.protectedHistory(own)),"PUBLIC_HISTORY_PROTECTED_CHANGED");
            Set<Integer> excluded=runtimeExcluded(own);
            for(Row r:rows.values())if(!excluded.contains(r.fact.task)){
                Row later=after.rows.get(r.fact.task);need(later!=null&&later.lastActive==r.lastActive&&later.age>=r.age
                        &&later.age-r.age<=maxAgeAdvance,"PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED");}
        }
        public void requireSame(Snapshot after){requireSame(after,Long.MAX_VALUE);}
        public void requireSame(Snapshot after,long maxAgeAdvance){requireForeign(NONE);after.requireForeign(NONE);sameHistory(after,NONE,maxAgeAdvance);}
        public Map<String,Object> evidence(){requireForeign(NONE);Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",dormant.isEmpty()?SCHEMA:"hepta.public-profile-preserved-recents.v3");
            out.put("complete",true);out.put("target_sha256",target.sha256);out.put("target_user_id",target.profile.userId);
            out.put("target_full_uid",target.fullUid);out.put("target_absent",dormant.isEmpty());out.put("foreign_dormant_history_preserved",true);
            if(!dormant.isEmpty()){
                out.put("preserved_target_dormant_records",dormantEvidence());
                out.put("current_read",currentReadEvidence);out.put("serialized_history_grants_admission",false);
            }
            List<Map<String,Object>> dormant=new ArrayList<Map<String,Object>>(),physical=new ArrayList<Map<String,Object>>();
            for(Row r:rows.values())if(r.fact.user==target.profile.userId&&!this.dormant.containsKey(r.fact.task)){
                if(ProfileTargetForeground.foreignPhysical(r.fact,target))physical.add(r.evidence());else dormant.add(r.evidence());}
            out.put("profile_empty",this.dormant.isEmpty()&&dormant.isEmpty()&&physical.isEmpty());out.put("foreign_dormant_records",dormant);
            out.put("foreign_physical_records",physical);out.put("foreground_identity_scope","selected_user_package_uid_with_independent_live_guard");
            if(encodedRecents==null)out.put("raw_text",raw);
            else{out.put("raw_codec","zlib-deflate-base64.v1");out.put("raw_deflate_base64",encodedRecents);}
            out.put("raw_bytes",raw.getBytes(StandardCharsets.UTF_8).length);out.put("raw_sha256",census.rawSha256);
            if(ProfileTaskFragments.required(census)){
                need(census.fragmentRead!=null,"PUBLIC_HISTORY_FRAGMENT_READ_CONTEXT_REQUIRED");
                census.fragmentRead.require(census,target);out.put("fragment_activity_read",census.fragmentRead.evidence());
            }
            out.put("normalized_history_sha256",ProfileIdentity.sha(history(NONE)));out.put("history_record_count",rows.size());
            out.put("hidden_label_count",census.hiddenLabels.size());out.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(out);}
        private List<Map<String,Object>> dormantEvidence(){
            List<Map<String,Object>> out=new ArrayList<Map<String,Object>>();
            for(int id:dormant.keySet()){
                Row row=rows.get(id);need(row!=null,"PUBLIC_HISTORY_CURRENT_DORMANT_MISSING");out.add(row.evidence());
            }
            return Collections.unmodifiableList(out);
        }
    }
    /** Fresh global/Recents observation, not an old recovery grant. Old absence()
     * remains a separate full-target-absence contract. */
    static Snapshot currentTargetHistory(String raw,ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead read=PublicDormantRecentRead.read(raw,parsed,target,global,null,null,null,
                        -1,began,deadline,clock)){
            Snapshot result=new Snapshot(raw,target,null,null,null,read);result.requireForeign(NONE);return result;
        }
    }
    /** App-side terminal data validation only. This projection cannot mint a
     * current census, authorize admission, or provide a task Binder capability.
     * The enclosing App consumer still checks the original scope, RELEASED
     * state, clocks, owned absence, and authenticated producer response. */
    public static void requirePreservedTargetHistory(JSONObject history,ProfileTarget target,
            Set<Integer> baseline,Set<Integer> owned,int display,long before,long after)throws Exception{
        need(history!=null&&target!=null&&baseline!=null&&owned!=null&&display>1&&before>=0&&after>=before,
                "PUBLIC_HISTORY_TERMINAL_SCOPE");
        need("hepta.public-profile-history-custody.v3".equals(history.getString("schema"))
                &&PublicProfileBusinessAbsenceRecovery.number(history,"target_full_uid")==target.fullUid
                &&PublicProfileBusinessAbsenceRecovery.number(history,"target_user_id")==target.profile.userId
                &&Boolean.FALSE.equals(history.get("target_recents_absent"))
                &&Boolean.FALSE.equals(history.get("serialized_history_grants_admission")),
                "PUBLIC_HISTORY_TERMINAL_TARGET");
        requirePreservedRecordPair(history.getJSONArray("preserved_target_dormant_records"),
                history.getJSONArray("current_preserved_target_dormant_records"),target,baseline,owned,display,before,after);
    }
    static void requirePreservedRecordPair(JSONArray prior,JSONArray current,ProfileTarget target,Set<Integer> baseline,
            Set<Integer> owned,int display,long before,long after)throws Exception{
        need(before>=0&&after>=before,"PUBLIC_HISTORY_TERMINAL_CLOCK");
        Map<Integer,JSONObject> first=terminalDormantRecords(prior,target,baseline,owned,display);
        Map<Integer,JSONObject> last=terminalDormantRecords(current,target,baseline,owned,display);
        need(first.keySet().equals(last.keySet()),"PUBLIC_HISTORY_TERMINAL_MEMBERSHIP");
        long budget=(after-before)/1000+2;
        for(Map.Entry<Integer,JSONObject> entry:first.entrySet()){
            JSONObject a=new JSONObject(entry.getValue().toString()),b=new JSONObject(last.get(entry.getKey()).toString());
            long oldAge=PublicProfileBusinessAbsenceRecovery.number(a,"inactive_seconds"),
                    age=PublicProfileBusinessAbsenceRecovery.number(b,"inactive_seconds");
            need(age>=oldAge&&age-oldAge<=budget,"PUBLIC_HISTORY_TERMINAL_AGE");
            a.remove("inactive_seconds");b.remove("inactive_seconds");
            need(PublicProfileBusinessAbsenceRecovery.same(a,b),"PUBLIC_HISTORY_TERMINAL_RECORD_CHANGED");
        }
    }
    static Map<Integer,JSONObject> terminalDormantRecords(JSONArray values,ProfileTarget target,
            Set<Integer> baseline,Set<Integer> owned,int display)throws Exception{
        need(values.length()>0&&values.length()<=ProfileTaskPolicy.MAX_LEAVES,"PUBLIC_HISTORY_TERMINAL_RECORD_BOUND");
        Map<Integer,JSONObject> out=new LinkedHashMap<Integer,JSONObject>();Set<String> tokens=new HashSet<String>();
        for(int n=0;n<values.length();n++){
            JSONObject row=values.getJSONObject(n);
            PublicProfileBusinessAbsenceRecovery.keys(row,"task_id","task_token","user_id","full_uid","root_task_id",
                    "last_display_id","label","label_affinity","affinity","root_affinity","base_component",
                    "activity_component","intent_flags","activities","last_active_time","inactive_seconds",
                    "visible_recent","visible_has_task","stable_body_sha256");
            long value=PublicProfileBusinessAbsenceRecovery.number(row,"task_id"),
                    where=PublicProfileBusinessAbsenceRecovery.number(row,"last_display_id");
            need(value>0&&value<=Integer.MAX_VALUE&&where>1&&where<=Integer.MAX_VALUE&&where!=display,
                    "PUBLIC_HISTORY_TERMINAL_RECORD_ID");
            int id=(int)value;String token=PublicProfileBusinessAbsenceRecovery.string(row,"task_token"),
                    affinity=PublicProfileBusinessAbsenceRecovery.string(row,"affinity"),
                    label=PublicProfileBusinessAbsenceRecovery.string(row,"label");
            need(baseline.contains(id)&&!owned.contains(id)&&out.put(id,row)==null&&token.matches("[0-9a-f]{1,32}")
                    &&tokens.add(token)&&PublicProfileBusinessAbsenceRecovery.number(row,"root_task_id")==id
                    &&PublicProfileBusinessAbsenceRecovery.number(row,"user_id")==target.profile.userId
                    &&PublicProfileBusinessAbsenceRecovery.number(row,"full_uid")==target.fullUid
                    &&target.component.equals(PublicProfileBusinessAbsenceRecovery.string(row,"base_component"))
                    &&target.component.equals(PublicProfileBusinessAbsenceRecovery.string(row,"activity_component"))
                    &&"18000000".equals(PublicProfileBusinessAbsenceRecovery.string(row,"intent_flags"))
                    &&"[]".equals(PublicProfileBusinessAbsenceRecovery.string(row,"activities"))
                    &&Boolean.FALSE.equals(row.get("visible_recent"))&&row.get("visible_has_task")==JSONObject.NULL,
                    "PUBLIC_HISTORY_TERMINAL_RECORD_IDENTITY");
            need(affinity.startsWith(target.fullUid+":")
                    &&affinity.substring(String.valueOf(target.fullUid).length()+1).matches("[A-Za-z0-9_.$]+")
                    &&affinity.equals(PublicProfileBusinessAbsenceRecovery.string(row,"label_affinity"))
                    &&label.length()<=1024&&label.matches("Task\\{"+token+" #"+id+" [^{}\\r\\n]+\\}")
                    &&Pattern.compile("(?:^| )A="+Pattern.quote(affinity)+"(?: |\\})").matcher(label).find()
                    &&PublicProfileBusinessAbsenceRecovery.string(row,"root_affinity").length()<=1024
                    &&PublicProfileBusinessAbsenceRecovery.number(row,"last_active_time")>=0
                    &&PublicProfileBusinessAbsenceRecovery.number(row,"inactive_seconds")>=0
                    &&ProfileIdentity.hash(PublicProfileBusinessAbsenceRecovery.string(row,"stable_body_sha256")),
                    "PUBLIC_HISTORY_TERMINAL_RECORD_COMPLETE");
        }
        return out;
    }
    /** Independent read-only recovery observations. No old Baseline is reset or
     * constructed. Each new raw read claims its own membership proof exactly once. */
    static final class RecoveryRead implements AutoCloseable {
        private final Snapshot snapshot,anchor;
        private final ProfileTarget target;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final Set<Integer> ids;
        private final Map<Integer,String> ownedTokens;
        private final int display;
        private final long started,observed,anchorAt;
        private final Thread thread;
        private final boolean rootLive,leafLive;
        private final String permissionActivitiesSha;
        private boolean active=true,physicalChanged,presentationChanged;
        private RecoveryRead(String raw,ProfileTarget target,ProfileTaskPolicy.Snapshot global,
                BackgroundOwnedSingleTask.Task currentRoot,BackgroundOwnedSingleTask.Task currentLeaf,
                int display,ProfilePermissionTransient.RecoveryObservation permission,long started,long now,
                RecoveryRead previous)throws Exception{
            need(target!=null&&global!=null&&display>1&&started>=0&&now>=started
                    &&now-started<=ProfilePermissionTransient.MAX_AGE_MS,"PUBLIC_RECOVERY_READ_SCOPE_OR_AGE");
            this.target=target;this.display=display;this.started=started;observed=now;thread=Thread.currentThread();
            if(previous==null){
                need(currentRoot!=null&&currentLeaf!=null,"PUBLIC_RECOVERY_FIRST_PAIR_MISSING");
                root=currentRoot;leaf=currentLeaf;
            }else{
                previous.requireThread();need(previous.target.same(target)&&previous.display==display
                        &&started>=previous.observed,"PUBLIC_RECOVERY_READ_SEQUENCE");
                root=previous.root;leaf=previous.leaf;
                need((previous.rootLive||currentRoot==null)&&(previous.leafLive||currentLeaf==null),
                        "PUBLIC_RECOVERY_REMOVED_CAPABILITY_RETURNED");
            }
            Set<Integer> own=new LinkedHashSet<Integer>();own.add(root.id);own.add(leaf.id);
            ids=Collections.unmodifiableSet(own);
            PublicOwnGroupPhysicalFence.OwnedPair pair=null;
            rootLive=currentRoot!=null;leafLive=currentLeaf!=null;
            if(currentRoot==null){
                need(currentLeaf==null&&!global.allIds.contains(root.id)&&!global.allIds.contains(leaf.id),
                        "PUBLIC_RECOVERY_GONE_PAIR_CHANGED");
                global.requireDedicatedEmpty(target);
                for(ProfileTaskPolicy.Root row:global.roots)need(row.display!=display,"PUBLIC_RECOVERY_FOREIGN_DISPLAY");
                need(permission==null,"PUBLIC_RECOVERY_GONE_PERMISSION");
            }else{
                need(sameCapability(root,currentRoot),"PUBLIC_RECOVERY_ROOT_CAPABILITY_CHANGED");
                if(currentLeaf==null){
                    need(permission==null&&!global.allIds.contains(leaf.id)&&currentRoot.activities==0
                            &&!currentRoot.running&&!currentRoot.visible&&currentRoot.base==null&&currentRoot.top==null&&currentRoot.topUid==-1
                            &&currentRoot.intentComponent==null&&currentRoot.real==null&&currentRoot.orig==null,
                            "PUBLIC_RECOVERY_EMPTY_ROOT_CHANGED");
                    global.requireDedicatedEmpty(target);global.requireOnlyOwned(target,display,root.id,-1);
                }else{
                    need(sameCapability(leaf,currentLeaf),"PUBLIC_RECOVERY_LEAF_CAPABILITY_CHANGED");
                    pair=PublicOwnGroupPhysicalFence.recoveryOwnedPair(target,global,currentRoot,currentLeaf,display,permission,now);
                }
            }
            permissionActivitiesSha=pair==null?null:pair.permissionActivitiesSha;
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                snapshot=new Snapshot(raw,target,parsed,pair);
            }
            snapshot.requireForeign(ids);
            for(PublicOwnGroupPhysicalFence.RecentRecord row:snapshot.census.records.values()){
                if(ids.contains(row.task)){
                    BackgroundOwnedSingleTask.Task task=row.task==root.id?root:leaf;
                    need(row.user==task.user&&row.uid==task.uid&&row.display==display
                            &&row.root==(task.parent<0?task.id:task.parent),"PUBLIC_RECOVERY_RECENT_TUPLE_CHANGED");
                    if(task==leaf)need(targetPackage(row.base,target)&&targetPackage(row.activity,target),
                            "PUBLIC_RECOVERY_RECENT_PACKAGE_CHANGED");
                }else need(row.display!=display&&!ids.contains(row.root),"PUBLIC_RECOVERY_FOREIGN_DISPLAY_RECENT");
            }
            Map<Integer,String> tokens=new LinkedHashMap<Integer,String>();
            if(previous==null){
                need(snapshot.census.records.containsKey(leaf.id),"PUBLIC_RECOVERY_INITIAL_RECENT_LEAF_MISSING");
                for(int id:ids)if(snapshot.tokens.containsKey(id))tokens.put(id,snapshot.tokens.get(id));
                anchor=snapshot;anchorAt=now;
            }else{
                tokens.putAll(previous.ownedTokens);anchor=previous.anchor;anchorAt=previous.anchorAt;
                for(int id:ids)if(snapshot.tokens.containsKey(id))need(tokens.containsKey(id)
                        &&tokens.get(id).equals(snapshot.tokens.get(id)),"PUBLIC_RECOVERY_RECENT_TOKEN_CHANGED");
                anchor.sameProtectedHistory(snapshot,ids,(now-anchorAt)/1000+2);
                previous.snapshot.sameProtectedHistory(snapshot,ids,(now-previous.observed)/1000+2);
                physicalChanged=previous.physicalChanged||!previous.snapshot.physicalHistory(ids).equals(snapshot.physicalHistory(ids));
                presentationChanged=previous.presentationChanged
                        ||!previous.snapshot.census.recentsPresentation().equals(snapshot.census.recentsPresentation())
                        ||previous.snapshot.hiddenField!=snapshot.hiddenField;
            }
            for(Map.Entry<Integer,String> token:snapshot.tokens.entrySet())if(!ids.contains(token.getKey()))
                need(!tokens.containsValue(token.getValue()),"PUBLIC_RECOVERY_OWNED_TOKEN_REUSED");
            ownedTokens=Collections.unmodifiableMap(tokens);
        }
        private static boolean sameCapability(BackgroundOwnedSingleTask.Task a,BackgroundOwnedSingleTask.Task b){
            return a!=null&&b!=null&&a.id==b.id&&a.display==b.display&&a.user==b.user&&a.uid==b.uid
                    &&a.parent==b.parent&&a.token!=null&&java.util.Objects.equals(a.token,b.token);
        }
        private void requireThread(){need(thread==Thread.currentThread(),"PUBLIC_RECOVERY_READ_THREAD");}
        private void requireActive(){requireThread();need(active,"PUBLIC_RECOVERY_READ_CLOSED");}
        RecoveryRead next(String raw,ProfileTaskPolicy.Snapshot global,BackgroundOwnedSingleTask.Task currentRoot,
                BackgroundOwnedSingleTask.Task currentLeaf,ProfilePermissionTransient.RecoveryObservation permission,
                long started,long now)throws Exception{
            requireActive();return new RecoveryRead(raw,target,global,currentRoot,currentLeaf,display,permission,started,now,this);
        }
        void requireSame(RecoveryRead after,long maxAgeSeconds){
            requireThread();need(after!=null,"PUBLIC_RECOVERY_READ_MISSING");after.requireThread();
            need(target.same(after.target)&&display==after.display&&sameCapability(root,after.root)
                    &&sameCapability(leaf,after.leaf)&&ids.equals(after.ids),"PUBLIC_RECOVERY_READ_PAIR_CHANGED");
            need(maxAgeSeconds>=0&&after.observed>=observed
                    &&(maxAgeSeconds>=Long.MAX_VALUE/1000||after.observed-observed<=maxAgeSeconds*1000),
                    "PUBLIC_RECOVERY_READ_INTERVAL_EXPIRED");
            snapshot.sameProtectedHistory(after.snapshot,ids,maxAgeSeconds);
            after.physicalChanged|=!snapshot.physicalHistory(ids).equals(after.snapshot.physicalHistory(ids));
            after.presentationChanged|=!snapshot.census.recentsPresentation().equals(after.snapshot.census.recentsPresentation())
                    ||snapshot.hiddenField!=after.snapshot.hiddenField;
        }
        PublicOwnGroupPhysicalFence.RecentCensus physicalCensus(String activityRaw,String recentRaw,ProfileTarget current,long now){
            requirePhysical(activityRaw,recentRaw,current,now);return snapshot.census;
        }
        void requirePhysical(String activityRaw,String recentRaw,ProfileTarget current,long now){
            requireActive();need(target.same(current)&&snapshot.raw==recentRaw&&now>=observed
                    &&now-started<=ProfilePermissionTransient.MAX_AGE_MS,"PUBLIC_RECOVERY_READ_STALE_OR_DIFFERENT");
            if(permissionActivitiesSha!=null)need(permissionActivitiesSha.equals(ProfileIdentity.sha(activityRaw)),
                    "PUBLIC_RECOVERY_PERMISSION_ACTIVITY_READ_CHANGED");
        }
        Set<Integer> observedIds(){requireThread();return snapshot.census.allIds;}
        Map<String,Object> evidence(){
            requireThread();Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.public-profile-owned-recovery-read.v1");out.put("target_sha256",target.sha256);
            out.put("display_id",display);out.put("root_task_id",root.id);out.put("leaf_task_id",leaf.id);
            out.put("root_live",rootLive);out.put("leaf_live",leafLive);
            out.put("root_recent",snapshot.census.allIds.contains(root.id));out.put("leaf_recent",snapshot.census.allIds.contains(leaf.id));
            out.put("raw_bytes",snapshot.raw.getBytes(StandardCharsets.UTF_8).length);out.put("raw_sha256",snapshot.census.rawSha256);
            out.put("started_elapsed_ms",started);out.put("observed_elapsed_ms",observed);
            out.put("protected_history_sha256",ProfileIdentity.sha(snapshot.protectedHistory(ids)));
            out.put("unrelated_physical_history_changes_observed",physicalChanged);
            out.put("recents_presentation_changes_observed",presentationChanged);
            out.put("old_baseline_reset",false);out.put("physical_user_activity_frozen",false);
            out.put("input_or_cleanup_authority",false);return Collections.unmodifiableMap(out);
        }
        @Override public void close(){requireThread();active=false;}
    }
    static RecoveryRead recoveryRead(String raw,ProfileTarget target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.RecoveryObservation permission,long started,long now)throws Exception{
        return new RecoveryRead(raw,target,global,root,leaf,display,permission,started,now,null);
    }
    private static void putToken(Map<Integer,String> ids,Map<String,Integer> owners,int id,String token){
        String previous=ids.put(id,token);Integer other=owners.put(token,id);
        need((previous==null||previous.equals(token))&&(other==null||other.intValue()==id),"PUBLIC_HISTORY_TOKEN_REUSED");}
    public static Snapshot absence(String raw,ProfileTarget target)throws Exception{Snapshot out=new Snapshot(raw,target);out.requireForeign(NONE);return out;}
    /** Full absence for the current physical read. Both untouched raw dumps
     * belong to its original fixed interval; fragment proofs add no authority. */
    static Snapshot currentPhysicalAbsence(String raw,String activities,ProfileTarget target,
            long started,long deadline,java.util.function.LongSupplier clock)throws Exception{
        need(clock!=null&&started>=0&&deadline>started,"PUBLIC_HISTORY_PHYSICAL_READ_CONTEXT");
        long checked=clock.getAsLong();
        need(checked>=started&&checked-started<1500&&checked<deadline,"PUBLIC_HISTORY_PHYSICAL_READ_STALE");
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectRecents(raw);
        ProfileTaskFragments.Read fragments=ProfileTaskFragments.required(census)
                ?ProfileTaskFragments.resolveCurrent(census,activities,target,started,deadline,clock).fragmentRead:null;
        Snapshot out=new Snapshot(raw,target,null,null,null,null,fragments);out.requireForeign(NONE);
        long finished=clock.getAsLong();
        need((fragments==null||fragments.finished>=checked&&finished>=fragments.finished)
                &&finished>=checked&&finished-started<1500&&finished<deadline,"PUBLIC_HISTORY_PHYSICAL_READ_STALE");
        return out;
    }
    /** Fresh full absence, with an original same-call bounded Activity reader.
     * Unlike currentTargetHistory, this never admits a dormant selected record. */
    static Snapshot currentAbsence(String raw,ProfileTarget target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead read=PublicDormantRecentRead.read(raw,parsed,target,live,null,null,null,
                        -1,began,deadline,clock)){
            Snapshot out=new Snapshot(raw,target,null,null,null,read);
            need(out.dormant.isEmpty(),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");out.requireForeign(NONE);read.requireFresh();return out;
        }
    }
    private static long fragmentNumber(JSONObject value,String key)throws Exception{
        Object n=value.get(key);need(n instanceof Integer||n instanceof Long,"PUBLIC_HISTORY_FRAGMENT_INTEGER");
        return ((Number)n).longValue();
    }
    /** Decode only the new fragment transport. The no-fragment legacy format
     * remains the complete raw_text field, unchanged. No field is an admission. */
    private static String rawEvidence(JSONObject value)throws Exception{
        if(!value.has("fragment_activity_read")){
            need(!value.has("raw_codec")&&!value.has("raw_deflate_base64"),"PUBLIC_HISTORY_FRAGMENT_CONTEXT_MISSING");
            Object raw=value.get("raw_text");need(raw instanceof String,"PUBLIC_HISTORY_RAW_TYPE");return (String)raw;
        }
        need(!value.has("raw_text")&&"zlib-deflate-base64.v1".equals(value.opt("raw_codec")),"PUBLIC_HISTORY_RECENT_CODEC");
        Object encoded=value.opt("raw_deflate_base64");need(encoded instanceof String,"PUBLIC_HISTORY_RECENT_RAW_TYPE");
        String raw=ProfileTaskFragments.decode((String)encoded);
        need(raw.getBytes(StandardCharsets.UTF_8).length==fragmentNumber(value,"raw_bytes")
                &&ProfileIdentity.sha(raw).equals(value.get("raw_sha256")),"PUBLIC_HISTORY_RECENT_RAW_IDENTITY");
        return raw;
    }
    /** Existing consumers still run their original recorded-ID absence check,
     * using the complete reconstructed raw only after the full identity replay. */
    static String verifiedRawText(JSONObject value,ProfileTarget target)throws Exception{
        Snapshot snapshot=replayAbsence(value,target);
        need(canonical(value).equals(canonical(new JSONObject(snapshot.evidence()))),"PUBLIC_HISTORY_EVIDENCE_DIFFERS");
        return snapshot.raw;
    }
    /** Reconstruct every fragment/Activity/process identity from both complete
     * raw dumps. Supplied flags/hashes cannot construct a trusted classification. */
    private static Snapshot replayAbsence(JSONObject value,ProfileTarget target)throws Exception{
        String raw=rawEvidence(value);
        if(!value.has("fragment_activity_read"))return absence(raw,target);
        JSONObject fragment=value.getJSONObject("fragment_activity_read");Object activities=fragment.get("raw_deflate_base64");
        need(activities instanceof String,"PUBLIC_HISTORY_FRAGMENT_RAW_TYPE");
        ProfileTaskFragments.Read read=ProfileTaskFragments.recorded((String)activities,ProfileIdentity.sha(raw),target,
                fragmentNumber(fragment,"read_started_elapsed_ms"),fragmentNumber(fragment,"read_finished_elapsed_ms"),
                fragmentNumber(fragment,"operation_deadline_elapsed_ms"));
        need(canonical(fragment).equals(canonical(new JSONObject(read.evidence()))),"PUBLIC_HISTORY_FRAGMENT_EVIDENCE_DIFFERS");
        Snapshot out=new Snapshot(raw,target,null,null,null,null,read,value.getString("raw_deflate_base64"));out.requireForeign(NONE);return out;
    }
    /** Reparse both complete raw inputs. No serialized flag or hash substitutes for a census. */
    public static void requireSameEvidence(JSONObject first,JSONObject last,ProfileTarget target)throws Exception{
        requireSameEvidence(first,last,target,Long.MAX_VALUE);
    }
    public static void requireSameEvidence(JSONObject first,JSONObject last,ProfileTarget target,long maxAgeAdvanceSeconds)throws Exception{
        need(first!=null&&last!=null,"PUBLIC_HISTORY_EVIDENCE_MISSING");
        Snapshot a=replayAbsence(first,target),b=replayAbsence(last,target);
        need(canonical(first).equals(canonical(new JSONObject(a.evidence())))&&canonical(last).equals(canonical(new JSONObject(b.evidence()))),"PUBLIC_HISTORY_EVIDENCE_DIFFERS");
        a.requireSame(b,maxAgeAdvanceSeconds);
    }
    /** Business current-absence interval: preserve every nonphysical or unresolved
     * record and each surviving physical task identity. Unrelated user-0 physical
     * presentation can advance while the user continues using the main screens. */
    public static void requireSameRecoveryEvidence(JSONObject first,JSONObject last,ProfileTarget target,long maxAgeAdvanceSeconds)throws Exception{
        need(first!=null&&last!=null,"PUBLIC_HISTORY_EVIDENCE_MISSING");
        Snapshot a=replayAbsence(first,target),b=replayAbsence(last,target);
        need(canonical(first).equals(canonical(new JSONObject(a.evidence())))&&canonical(last).equals(canonical(new JSONObject(b.evidence()))),
                "PUBLIC_HISTORY_EVIDENCE_DIFFERS");
        a.sameProtectedHistory(b,NONE,maxAgeAdvanceSeconds);
    }
    /** Read-only live-absence recovery, separate from full absence. Complete raw
     * census and original dormant identity remain present; no target record is
     * filtered out or labelled absent. */
    public static JSONObject retainedRecoveryEvidence(String raw,RetainedLiveRecovery.Scope scope)throws Exception{
        need(scope!=null&&!scope.preservesTargetHistory(),"PUBLIC_HISTORY_RETAINED_CURRENT_CLOCK_REQUIRED");
        return retainedRecoveryEvidence(raw,scope,-1);
    }
    public static JSONObject retainedRecoveryEvidence(String raw,RetainedLiveRecovery.Scope scope,long now)throws Exception{
        need(scope!=null,"PUBLIC_HISTORY_RETAINED_SCOPE");
        RetainedRecentIdentity id=scope.recent;
        Snapshot s=new Snapshot(raw,id.target,null,null,id);
        Set<Integer> owned=new LinkedHashSet<Integer>(Arrays.asList(id.root,id.leaf));s.requireForeign(owned);
        boolean present=id.requireCensus(s.census),preserved=scope.preservesTargetHistory();
        if(preserved)id.requireProtectedCensus(s.census,now);
        JSONObject result=new JSONObject().put("schema",preserved?"hepta.public-profile-retained-recent-read.v2"
                :"hepta.public-profile-retained-recent-read.v1")
                .put("complete",true).put("target_sha256",id.target.sha256).put("target_user_id",id.target.profile.userId)
                .put("target_full_uid",id.target.fullUid).put("retained_record_present",present)
                .put("retained_dormant_recent",present?new JSONObject(id.evidence(s.census)):JSONObject.NULL)
                .put("raw_text",raw).put("raw_bytes",raw.getBytes(StandardCharsets.UTF_8).length).put("raw_sha256",s.census.rawSha256)
                .put("protected_history_sha256",ProfileIdentity.sha(s.protectedHistory(owned)))
                .put("history_record_count",s.rows.size()).put("hidden_label_count",s.census.hiddenLabels.size())
                .put("serialized_task_ids_grant_authority",false).put("task_removal_capability",false).put("same_app_launch_admitted",false);
        if(preserved)result.put("observed_elapsed_ms",now).put("preserved_target_history",new JSONObject(id.preserved.evidence(s.census,now)))
                .put("current_owned_recents_absent",!present).put("target_recents_absent",false);
        return result;
    }
    public static void requireSameRetainedRecoveryEvidence(JSONObject first,JSONObject last,RetainedLiveRecovery.Scope scope,long age)throws Exception{
        need(first!=null&&last!=null&&scope!=null&&age>=0,"PUBLIC_HISTORY_RETAINED_EVIDENCE");
        RetainedRecentIdentity id=scope.recent;
        String ar=first.getString("raw_text"),br=last.getString("raw_text");
        long before=scope.preservesTargetHistory()?PublicProfileBusinessAbsenceRecovery.number(first,"observed_elapsed_ms"):-1,
                after=scope.preservesTargetHistory()?PublicProfileBusinessAbsenceRecovery.number(last,"observed_elapsed_ms"):-1;
        if(scope.preservesTargetHistory())need(before>=scope.recent.preserved.observedAt&&after>=before
                &&(age>=Long.MAX_VALUE/1000||after-before<=age*1000),"PUBLIC_HISTORY_RETAINED_CURRENT_CLOCK");
        need(canonical(first).equals(canonical(retainedRecoveryEvidence(ar,scope,before)))
                &&canonical(last).equals(canonical(retainedRecoveryEvidence(br,scope,after))),"PUBLIC_HISTORY_RETAINED_EVIDENCE_DIFFERS");
        Snapshot a=new Snapshot(ar,id.target,null,null,id),b=new Snapshot(br,id.target,null,null,id);
        Set<Integer> owned=new LinkedHashSet<Integer>(Arrays.asList(id.root,id.leaf));
        a.requireForeign(owned);b.requireForeign(owned);a.sameProtectedHistory(b,owned,age);
        Row x=a.rows.get(id.leaf),y=b.rows.get(id.leaf);
        need((x==null)==(y==null),"PUBLIC_HISTORY_RETAINED_MEMBERSHIP_CHANGED");
        if(x!=null)need(x.fact.label.equals(y.fact.label)&&x.stable.equals(y.stable)&&y.age>=x.age&&y.age-x.age<=age,
                "PUBLIC_HISTORY_RETAINED_ROW_CHANGED");
    }
    private static String canonical(Object value)throws Exception{
        if(value==null||value==JSONObject.NULL)return "null";
        if(value instanceof JSONObject){JSONObject object=(JSONObject)value;List<String> keys=new ArrayList<String>();java.util.Iterator<String> it=object.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys);
            StringBuilder out=new StringBuilder("{");for(String k:keys){if(out.length()>1)out.append(',');out.append(JSONObject.quote(k)).append(':').append(canonical(object.get(k)));}return out.append('}').toString();}
        if(value instanceof JSONArray){JSONArray a=(JSONArray)value;StringBuilder out=new StringBuilder("[");for(int i=0;i<a.length();i++){if(i>0)out.append(',');out.append(canonical(a.get(i)));}return out.append(']').toString();}
        if(value instanceof String)return JSONObject.quote((String)value);
        need(value instanceof Boolean||value instanceof Integer||value instanceof Long,"PUBLIC_HISTORY_JSON_TYPE");return value.toString();
    }
    /** In-memory public custody. Serialized task IDs never construct this owner.
     * Caller must first run the unchanged actual Binder/cookie/UID task validators. */
    public static final class Baseline implements ProfileOwnedTask.PublicRecentHistory {
        private final Snapshot first;private Snapshot last;private final Set<Integer> originalIds;
        private final Set<String> originalTokens;private final Map<Integer,String> ownedTokens=new LinkedHashMap<Integer,String>();
        private final Map<Integer,BackgroundOwnedSingleTask.Task> retained=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        private final long firstAt;private long lastAt;private boolean failed,physicalHistoryChanged,presentationChanged;private String failure;
        // Diagnostic state never participates in admission, retained custody, or cleanup.
        static final int FIRST_REFUSAL_DIAGNOSTIC_LIMIT=24576;
        private static final int FIRST_REFUSAL_SCAN_LIMIT=65536;
        private String diagnosticStage="NOT_STARTED",firstRefusalDiagnostic,firstInitializationReadDiagnostic;
        public Baseline(Snapshot admitted,long elapsed){need(admitted!=null&&elapsed>=0,"PUBLIC_HISTORY_BASELINE_MISSING");admitted.requireForeign(NONE);first=admitted;last=admitted;firstAt=lastAt=elapsed;
            originalIds=Collections.unmodifiableSet(new LinkedHashSet<Integer>(admitted.census.allIds));originalTokens=Collections.unmodifiableSet(new HashSet<String>(admitted.tokens.values()));}
        @Override public synchronized boolean currentDormantHistory(){return !first.dormant.isEmpty();}
        @Override public synchronized boolean requiresCurrentRead(){return currentDormantHistory()||first.census.fragmentRead!=null;}
        public synchronized Set<Integer> originalIds(){return originalIds;}
        public synchronized Set<Integer> observedIds(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(last.census.allIds));}
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            return beginRetainedCleanup(raw,target,root,leaf,display,elapsed,null);
        }
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed,
                PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            need(first.target.same(target)&&root!=null&&leaf!=null&&display>1&&elapsed>=lastAt,"PUBLIC_RETAINED_HISTORY_SCOPE");
            // Read-only access to the original admissions. Neither failed nor the
            // old baseline/current observations are cleared or advanced here.
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                BackgroundOwnedSingleTask.Task pinned=retained.get(task.id);
                need(pinned!=null&&pinned.user==task.user&&pinned.uid==task.uid&&pinned.parent==task.parent
                        &&pinned.display==display&&Objects.equals(pinned.token,task.token),"PUBLIC_RETAINED_ORIGINAL_BINDER_MISSING");
            }
            PreservedTargetRecents preserved=currentDormantHistory()?PreservedTargetRecents.recorded(target,
                    new JSONArray(first.dormantEvidence()),originalIds,new LinkedHashSet<Integer>(Arrays.asList(root.id,leaf.id)),
                    display,firstAt):null;
            return new CleanupHistory(raw,target,root,leaf,display,elapsed,ownedTokens,owned,preserved);
        }
        public synchronized void requireTargetAbsent(String raw,ProfileTarget target,long elapsed)throws Exception{
            Snapshot next=null;
            try{diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="ABSENCE_CENSUS";
                next=absence(raw,target);observeHistory(next,NONE,elapsed);}
            catch(Exception error){latchFirstRefusal(error,raw,target,null,null,-1,elapsed,"require_target_absent",next,NONE);throw error;}
        }
        synchronized void requireCurrentTargetAbsent(String raw,ProfileTarget target,ProfileTaskPolicy.Snapshot global,
                long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
            Snapshot next=null;long elapsed=clock.getAsLong();
            try{diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="CURRENT_DORMANT_ABSENCE_CENSUS";
                next=currentTargetHistory(raw,target,global,began,deadline,clock);
                for(int id:retained.keySet())need(!next.census.allIds.contains(id),"PUBLIC_HISTORY_OWNED_TARGET_RECENT_REMAINS");
                elapsed=clock.getAsLong();observeHistory(next,NONE,elapsed);
            }catch(Exception error){latchFirstRefusal(error,raw,target,null,null,-1,elapsed,"require_current_target_absent",next,NONE);throw error;}
        }
        @Override public synchronized void observeCurrentParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,
                long began,long deadline,java.util.function.LongSupplier clock,boolean initialization)throws Exception{
            need(requiresCurrentRead()&&parsed!=null&&global!=null&&clock!=null,"PUBLIC_HISTORY_CURRENT_OBSERVATION_REQUIRED");
            observe(raw,target,root,leaf,display,clock.getAsLong(),parsed,global,permission,initialization,began,deadline,clock);
        }
        public synchronized void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,null);
        }
        @Override public synchronized void observeParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            need(parsed!=null,"PUBLIC_HISTORY_OBSERVATION_MISSING");observe(raw,target,root,leaf,display,elapsed,parsed);
        }
        @Override public synchronized void observeOwnedParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            need(parsed!=null&&global!=null,"PUBLIC_HISTORY_OWNED_OBSERVATION_MISSING");
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission);
        }
        @Override public synchronized void observeInitializationOwnedParsed(String raw,
                ProfileTaskPolicy.Recents.Observation parsed,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            need(parsed!=null&&global!=null,"PUBLIC_HISTORY_OWNED_OBSERVATION_MISSING");
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,true);
        }
        private void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,null,null);
        }
        private void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,false);
        }
        private void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,boolean initializationProbe)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,initializationProbe,-1,-1,null);
        }
        private void observe(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,boolean initializationProbe,long began,long deadline,
                java.util.function.LongSupplier clock)throws Exception{
            Snapshot next=null;Set<Integer> own=new LinkedHashSet<Integer>();
            try{
            diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="CUSTODY_SCOPE";
            need(first.target.same(target)&&display>1,"PUBLIC_HISTORY_CUSTODY_SCOPE");
            diagnosticStage="CENSUS";
            PublicOwnGroupPhysicalFence.OwnedPair pair;
            if(requiresCurrentRead()){
                need(clock!=null&&global!=null&&began>=0&&deadline>began,"PUBLIC_HISTORY_CURRENT_READ_UNBOUND");
                try(PublicDormantRecentRead current=PublicDormantRecentRead.read(raw,parsed,target,global,root,leaf,
                        permission,display,began,deadline,clock,initializationProbe)){
                    pair=current.pair;next=new Snapshot(raw,target,null,null,null,current);
                    if(!currentDormantHistory())need(next.dormant.isEmpty(),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");
                }
            }else{
                pair=global==null||raw.contains(VISIBLE)?null
                        :initializationProbe?PublicOwnGroupPhysicalFence.ownedInitializationHistoryPair(
                                target,global,root,leaf,display,permission,elapsed)
                        :PublicOwnGroupPhysicalFence.ownedPair(target,global,root,leaf,display,permission,elapsed);
                next=new Snapshot(raw,target,parsed,pair);
            }
            if(initializationProbe&&pair!=null&&pair.hasRejectedGlobalRead()){
                diagnosticStage="INITIALIZATION_PAIR_READ_CHECK";
                requireInitializationPairSample(next,target,root,leaf,display,elapsed,own);
                diagnosticStage="INITIALIZATION_PAIR_SAMPLE_CHECKED";
                throw pair.rejectedGlobalRead();
            }
            diagnosticStage="OWNED_CLAIM";
            if(root!=null){claim(root,target,false,display);own.add(root.id);}
            if(leaf!=null){need(root!=null&&leaf.parent==root.id,"PUBLIC_HISTORY_OWNED_PARENT");claim(leaf,target,true,display);own.add(leaf.id);}
            diagnosticStage="OWNED_RECENTS";
            for(int id:own){BackgroundOwnedSingleTask.Task task=retained.get(id);PublicOwnGroupPhysicalFence.RecentRecord row=next.census.records.get(id);
                if(row!=null){need(row.user==task.user&&row.uid==task.uid&&row.display==display
                        &&row.root==(task.parent<0?task.id:task.parent),"PUBLIC_HISTORY_OWNED_RECENT_TUPLE");
                    if(task.user==target.profile.userId)need(targetPackage(row.base,target)&&targetPackage(row.activity,target),"PUBLIC_HISTORY_OWNED_RECENT_PACKAGE");
                }
                String token=next.tokens.get(id);if(token!=null){need(!originalTokens.contains(token),"PUBLIC_HISTORY_OWNED_TOKEN_PREEXISTED");
                    String prior=ownedTokens.get(id);need(prior==null?row!=null:prior.equals(token),"PUBLIC_HISTORY_OWNED_TOKEN_CHANGED");
                    for(Map.Entry<Integer,String> entry:ownedTokens.entrySet())need(entry.getKey()==id||!entry.getValue().equals(token),"PUBLIC_HISTORY_OWNED_TOKEN_REUSED");
                    ownedTokens.put(id,token);}
            }
            diagnosticStage="FOREIGN_RECENTS";
            for(PublicOwnGroupPhysicalFence.RecentRecord row:next.census.records.values())if(!own.contains(row.task))
                need(row.display!=display&&!own.contains(row.root),"PUBLIC_HISTORY_FOREIGN_ON_OWNED_DISPLAY");
            for(Map.Entry<Integer,String> token:next.tokens.entrySet())if(!own.contains(token.getKey()))
                need(!ownedTokens.containsValue(token.getValue()),"PUBLIC_HISTORY_OWNED_TOKEN_REUSED");
            diagnosticStage="FOREIGN_POLICY";next.requireForeign(own);observeHistory(next,own,elapsed);
            }catch(Exception error){
                if(initializationProbe&&error instanceof PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged
                        &&firstInitializationReadDiagnostic==null&&"INITIALIZATION_PAIR_SAMPLE_CHECKED".equals(diagnosticStage)){
                    PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged changed=
                            (PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged)error;
                    need(changed.root==root&&changed.leaf==leaf,"PUBLIC_HISTORY_INITIALIZATION_PAIR_CHANGED");
                    captureInitializationRead(error,raw,target,root,leaf,display,elapsed,null,changed.facts);
                    if(firstInitializationReadDiagnostic!=null)
                        throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                }
                if(initializationProbe&&error instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead
                        &&firstInitializationReadDiagnostic==null&&"CENSUS".equals(diagnosticStage)){
                    PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead changed=
                            (PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead)error;
                    // The marker is not a permission proof. Its original current
                    // pair must be this call's actual, already validated objects.
                    need(changed.root==root&&changed.leaf==leaf&&permission==null,
                            "PUBLIC_HISTORY_INITIALIZATION_PAIR_CHANGED");
                    captureInitializationRead(error,raw,target,root,leaf,display,elapsed,changed.activityRecord);
                    if(firstInitializationReadDiagnostic!=null)
                        throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                }
                latchFirstRefusal(error,raw,target,root,leaf,display,elapsed,"observe",next,own);throw error;
            }
        }
        /** A rejected sample never mutates retained custody, owned tokens, last,
         * failure state, or either protected baseline. The replacement must pass
         * the original strict path under the owner's existing one-read budget. */
        private void requireInitializationPairSample(Snapshot next,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,Set<Integer> own){
            need(root!=null&&leaf!=null&&root.id!=leaf.id&&leaf.parent==root.id,
                    "PUBLIC_HISTORY_OWNED_PARENT");
            Map<Integer,String> observedTokens=new LinkedHashMap<Integer,String>(ownedTokens);
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                boolean targetLeaf=task==leaf;
                need(task.id>0&&!originalIds.contains(task.id)&&task.token!=null&&task.display==display
                        &&(targetLeaf?task.user==target.profile.userId&&task.uid==target.fullUid:
                            task.user==0&&task.parent==-1),"PUBLIC_HISTORY_OWNED_CLAIM_INVALID");
                BackgroundOwnedSingleTask.Task old=retained.get(task.id);
                need(old==null||old.user==task.user&&old.uid==task.uid&&old.parent==task.parent
                        &&old.display==task.display&&Objects.equals(old.token,task.token),
                        "PUBLIC_HISTORY_OWNED_BINDER_CHANGED");
                need(own.add(task.id),"PUBLIC_HISTORY_OWNED_PARENT");
                PublicOwnGroupPhysicalFence.RecentRecord row=next.census.records.get(task.id);
                if(row!=null){
                    need(row.user==task.user&&row.uid==task.uid&&row.display==display
                            &&row.root==(task.parent<0?task.id:task.parent),"PUBLIC_HISTORY_OWNED_RECENT_TUPLE");
                    if(targetLeaf)need(targetPackage(row.base,target)&&targetPackage(row.activity,target),
                            "PUBLIC_HISTORY_OWNED_RECENT_PACKAGE");
                }
                String token=next.tokens.get(task.id);
                if(token!=null){
                    need(!originalTokens.contains(token),"PUBLIC_HISTORY_OWNED_TOKEN_PREEXISTED");
                    String prior=observedTokens.get(task.id);
                    need(prior==null?row!=null:prior.equals(token),"PUBLIC_HISTORY_OWNED_TOKEN_CHANGED");
                    for(Map.Entry<Integer,String> entry:observedTokens.entrySet())
                        need(entry.getKey()==task.id||!entry.getValue().equals(token),"PUBLIC_HISTORY_OWNED_TOKEN_REUSED");
                    observedTokens.put(task.id,token);
                }
            }
            for(PublicOwnGroupPhysicalFence.RecentRecord row:next.census.records.values())if(!own.contains(row.task))
                need(row.display!=display&&!own.contains(row.root),"PUBLIC_HISTORY_FOREIGN_ON_OWNED_DISPLAY");
            for(Map.Entry<Integer,String> token:next.tokens.entrySet())if(!own.contains(token.getKey()))
                need(!observedTokens.containsValue(token.getValue()),"PUBLIC_HISTORY_OWNED_TOKEN_REUSED");
            next.requireForeign(own);
            first.sameProtectedHistory(next,own,ageBudget(firstAt,elapsed));
            last.sameProtectedHistory(next,own,ageBudget(lastAt,elapsed));
        }
        private void observeHistory(Snapshot next,Set<Integer> own,long elapsed){
            diagnosticStage="BASELINE_COMPARE";first.sameProtectedHistory(next,own,ageBudget(firstAt,elapsed));
            diagnosticStage="LAST_COMPARE";last.sameProtectedHistory(next,own,ageBudget(lastAt,elapsed));
            physicalHistoryChanged|=!last.physicalHistory(own).equals(next.physicalHistory(own));
            presentationChanged|=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
            last=next;lastAt=elapsed;
        }
        /** Preserve the rejected initialization sample without committing it or
         * resetting a failed Baseline. This is private diagnostic data only. */
        private void captureInitializationRead(Exception error,String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
                long elapsed,String activityRecord){
            captureInitializationRead(error,raw,target,root,leaf,display,elapsed,activityRecord,null);
        }
        private void captureInitializationRead(Exception error,String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
                long elapsed,String activityRecord,Map<String,Object> pairMismatch){
            if(firstInitializationReadDiagnostic!=null||failed)return;
            try{
                JSONObject value=new JSONObject().put("schema","hepta.public-profile-initialization-history-read.v1")
                        .put("diagnostic_only",true).put("reason",error.getMessage())
                        .put("observed_elapsed_ms",elapsed).put("last_successful_elapsed_ms",lastAt)
                        .put("target_sha256",target.sha256).put("attempt_display_id",display)
                        .put("attempt_root_id",root.id).put("attempt_leaf_id",leaf.id)
                        .put("untrusted_finishing_activity_record",activityRecord)
                        .put("rejected_census_accepted",false).put("complete_new_read_required",true)
                        .put("old_baseline_reset",false).put("provides_cleanup_proof",false)
                        .put("allows_input_or_model_resumption",false).put("raw_text_model_input",false)
                        .put("raw_pair_complete",false).put("diagnostic_capture_complete",false);
                if(pairMismatch!=null)value.put("owned_global_pair_mismatch",new JSONObject(pairMismatch));
                firstInitializationReadDiagnostic=value.toString();
                Set<Integer> own=new LinkedHashSet<Integer>();own.add(root.id);own.add(leaf.id);
                value.put("rejected_census",diagnosticCensus(raw,null,own))
                        .put("last_successful_census",diagnosticCensus(last.raw,last,own));
                JSONObject texts=new JSONObject();value.put("raw_texts",texts);
                putDiagnosticRaw(value,texts,"rejected",raw);putDiagnosticRaw(value,texts,"comparison_before",last.raw);
                value.put("raw_pair_complete",texts.has("rejected")&&texts.has("comparison_before"))
                        .put("diagnostic_capture_complete",true);
                for(String name:new String[]{"comparison_before","rejected"})
                    if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                        discardFirstRefusalRaw(value,name,"serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    firstInitializationReadDiagnostic=value.toString();
            }catch(Throwable ignored){/* A missing diagnostic cannot authorize a resample. */}
        }
        /** Capture only the first caught failure. A later PREVIOUS_REFUSAL is still
         * thrown, but cannot overwrite its cause or replace the refused census. */
        private void latchFirstRefusal(Exception error,String raw,ProfileTarget target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
                long elapsed,String operation,Snapshot next,Set<Integer> own){
            if(failed)return;
            failed=true;failure=error.getMessage();
            try{
                String code=failure!=null&&failure.matches("[A-Z][A-Z0-9_]{0,127}")
                        ?failure:"PUBLIC_HISTORY_FAILURE_UNCLASSIFIED";
                JSONObject value=new JSONObject().put("schema","hepta.public-profile-first-history-refusal.v1")
                        .put("diagnostic_only",true).put("first_refusal_only",true).put("reason",code)
                        .put("operation",operation).put("stage",diagnosticStage).put("observed_elapsed_ms",elapsed)
                        .put("baseline_elapsed_ms",firstAt).put("last_successful_elapsed_ms",lastAt)
                        .put("target_sha256",first.target.sha256)
                        .put("attempt_target_sha256",target==null?JSONObject.NULL:target.sha256)
                        .put("attempt_display_id",display).put("attempt_root_id",root==null?JSONObject.NULL:root.id)
                        .put("attempt_leaf_id",leaf==null?JSONObject.NULL:leaf.id)
                        .put("owned_ids_in_this_comparison",new JSONArray(new ArrayList<Integer>(own)))
                        .put("raw_text_model_input",false).put("serialized_task_ids_grant_authority",false)
                        .put("provides_cleanup_proof",false).put("allows_input_or_model_resumption",false)
                        .put("raw_pair_complete",false).put("diagnostic_capture_complete",false)
                        .put("diagnostic_limit_bytes",FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                        .put("raw_scan_limit_bytes",FIRST_REFUSAL_SCAN_LIMIT);
                // Publish the fixed first code before any optional raw/derived detail.
                firstRefusalDiagnostic=value.toString();
                if(error instanceof PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged)
                    value.put("owned_global_pair_mismatch",new JSONObject(
                            ((PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged)error).facts));
                String role="BASELINE_COMPARE".equals(diagnosticStage)?"baseline":"last_successful";
                Snapshot compared="baseline".equals(role)?first:last;
                value.put("comparison_before_role",role)
                        .put("baseline_census",diagnosticCensus(first.raw,first,own))
                        .put("last_successful_census",diagnosticCensus(last.raw,last,own))
                        .put("rejected_census",diagnosticCensus(raw,next,own));
                JSONObject texts=new JSONObject();value.put("raw_texts",texts);
                putDiagnosticRaw(value,texts,"rejected",raw);
                putDiagnosticRaw(value,texts,"comparison_before",compared.raw);
                value.put("raw_pair_complete",texts.has("rejected")&&texts.has("comparison_before"))
                        .put("diagnostic_capture_complete",true);
                if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    discardFirstRefusalRaw(value,"comparison_before","serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    discardFirstRefusalRaw(value,"rejected","serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    firstRefusalDiagnostic=value.toString();
            }catch(Throwable ignored){/* The original first refusal remains latched and is rethrown. */}
        }
        private static JSONObject diagnosticCensus(String raw,Snapshot snapshot,Set<Integer> own)throws Exception{
            JSONObject value=new JSONObject().put("raw_present",raw!=null)
                    .put("raw_char_count",raw==null?JSONObject.NULL:raw.length())
                    .put("raw_bytes",JSONObject.NULL).put("raw_byte_count_complete",false)
                    .put("raw_sha256",snapshot==null?JSONObject.NULL:snapshot.census.rawSha256)
                    .put("parsed_snapshot_available",snapshot!=null);
            if(raw!=null&&raw.length()<=FIRST_REFUSAL_SCAN_LIMIT){
                byte[] bytes=raw.getBytes(StandardCharsets.UTF_8);
                value.put("raw_bytes",bytes.length).put("raw_byte_count_complete",true);
                if(bytes.length<=FIRST_REFUSAL_SCAN_LIMIT)value.put("raw_sha256",ProfileIdentity.sha(bytes));
                else value.put("raw_scan_omission_reason","raw_scan_bound");
            }else value.put("raw_scan_omission_reason",raw==null?"raw_missing":"raw_scan_bound");
            if(snapshot!=null){
                value.put("history_record_count",snapshot.rows.size()).put("hidden_label_count",snapshot.census.hiddenLabels.size());
                if(snapshot.raw.length()<=FIRST_REFUSAL_SCAN_LIMIT
                        &&snapshot.raw.getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_SCAN_LIMIT)
                    value.put("protected_history_sha256",ProfileIdentity.sha(snapshot.protectedHistory(own)))
                            .put("protected_hash_observed",true);
                else value.put("protected_hash_observed",false).put("protected_hash_omission_reason","raw_scan_bound");
            }
            return value;
        }
        private static void putDiagnosticRaw(JSONObject value,JSONObject texts,String name,String raw)throws Exception{
            boolean bounded=raw!=null&&raw.length()<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT
                    &&raw.getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT;
            value.put(name+"_raw_complete",bounded);
            if(bounded)texts.put(name,raw);
            else value.put(name+"_raw_omission_reason",raw==null?"raw_missing":"raw_census_bound");
        }
        static void discardFirstRefusalRaw(JSONObject value,String name,String reason)throws Exception{
            JSONObject texts=value.optJSONObject("raw_texts");if(texts!=null)texts.remove(name);
            value.put(name+"_raw_complete",false).put(name+"_raw_omission_reason",reason).put("raw_pair_complete",false);
        }
        /** Immutable private diagnostic, intentionally absent from ordinary evidence(). */
        synchronized String firstRefusalDiagnostic(){return firstRefusalDiagnostic;}
        synchronized String firstInitializationReadDiagnostic(){return firstInitializationReadDiagnostic;}
        private void requireCurrent(long elapsed){need(!failed,"PUBLIC_HISTORY_PREVIOUS_REFUSAL");need(elapsed>=lastAt,"PUBLIC_HISTORY_CLOCK_REVERSED");}
        private static long ageBudget(long before,long after){need(before>=0&&after>=before,"PUBLIC_HISTORY_CLOCK_REVERSED");return (after-before)/1000+2;}
        private void claim(BackgroundOwnedSingleTask.Task t,ProfileTarget target,boolean leaf,int display){
            need(t.id>0&&!originalIds.contains(t.id)&&t.token!=null&&t.display==display
                    &&(leaf?t.user==target.profile.userId&&t.uid==target.fullUid:t.user==0&&t.parent==-1),"PUBLIC_HISTORY_OWNED_CLAIM_INVALID");
            BackgroundOwnedSingleTask.Task old=retained.get(t.id);
            need(old==null||old.user==t.user&&old.uid==t.uid&&old.parent==t.parent&&old.display==t.display&&Objects.equals(old.token,t.token),"PUBLIC_HISTORY_OWNED_BINDER_CHANGED");
            retained.put(t.id,t);
        }
        public synchronized boolean ownedAbsent(){if(failed)return false;for(int id:retained.keySet())if(last.census.allIds.contains(id))return false;return true;}
        public synchronized Map<String,Object> evidence(){Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",currentDormantHistory()?"hepta.public-profile-history-custody.v3":"hepta.public-profile-history-custody.v2");
            out.put("target_sha256",first.target.sha256);
            if(currentDormantHistory()){
                out.put("target_full_uid",first.target.fullUid);out.put("target_user_id",first.target.profile.userId);
                out.put("preserved_target_dormant_records",first.dormantEvidence());
                out.put("current_preserved_target_dormant_records",last.dormantEvidence());
                out.put("target_recents_absent",false);out.put("serialized_history_grants_admission",false);
            }
            out.put("foreign_dormant_history_preserved",!failed&&!physicalHistoryChanged&&!presentationChanged);
            out.put("nonphysical_history_preserved",!failed);out.put("history_refusal_latched",failed);out.put("history_refusal_reason",failure==null?JSONObject.NULL:failure);
            out.put("history_preservation_scope","nonphysical_and_unresolved_recents");out.put("physical_history_frozen",false);
            out.put("unrelated_physical_history_changes_observed",physicalHistoryChanged);
            out.put("recents_presentation_changes_observed",presentationChanged);
            out.put("protected_history_sha256",ProfileIdentity.sha(first.protectedHistory(retained.keySet())));
            out.put("current_protected_history_sha256",ProfileIdentity.sha(last.protectedHistory(retained.keySet())));
            out.put("baseline_elapsed_ms",firstAt);out.put("current_elapsed_ms",lastAt);
            out.put("baseline_raw_sha256",first.census.rawSha256);out.put("current_raw_sha256",last.census.rawSha256);
            out.put("nonowned_history_sha256",ProfileIdentity.sha(first.history(retained.keySet())));
            out.put("baseline_task_ids",new ArrayList<Integer>(originalIds));out.put("owned_task_ids",new ArrayList<Integer>(retained.keySet()));
            out.put("owned_target_absent",ownedAbsent());out.put("serialized_task_ids_grant_authority",false);return Collections.unmodifiableMap(out);}
    }
    /** Independent cleanup interval. Fully identified unrelated physical
     * presentation may advance; nonphysical and unresolved history remains
     * protected. The original business refusal is never reset. */
    private static final class CleanupHistory implements ProfileOwnedTask.RetainedRecentHistory {
        private final ProfileTarget target;private final int display;
        private final Map<Integer,BackgroundOwnedSingleTask.Task> owned=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        private final Map<Integer,String> tokens;
        private final Set<Integer> ids;
        private final Snapshot first;private Snapshot last;
        private final long firstAt;private long lastAt;
        private int samples;private boolean physicalChanged,presentationChanged;
        private final RetainedRecentIdentity retainedRecent;
        private final PreservedTargetRecents preserved;
        private Row firstDormant;private boolean dormantDisappeared;
        CleanupHistory(String raw,ProfileTarget target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long now,Map<Integer,String> originalTokens,PublicOwnGroupPhysicalFence.OwnedPair pair,PreservedTargetRecents preserved)throws Exception{
            this.target=target;this.display=display;firstAt=lastAt=now;
            need(root.parent==-1&&root.user==0&&root.display==display&&root.token!=null&&leaf.parent==root.id
                    &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid&&leaf.display==display
                    &&leaf.token!=null&&!Objects.equals(root.token,leaf.token),"PUBLIC_RETAINED_OWNED_SCOPE");
            owned.put(root.id,root);owned.put(leaf.id,leaf);ids=Collections.unmodifiableSet(new LinkedHashSet<Integer>(owned.keySet()));
            tokens=Collections.unmodifiableMap(new LinkedHashMap<Integer,String>(originalTokens));
            this.preserved=preserved;
            retainedRecent=preserved==null?RetainedRecentIdentity.original(target,root,leaf,display,tokens)
                    :RetainedRecentIdentity.original(target,root,leaf,display,tokens,preserved);
            first=checked(raw,pair,now);last=first;observeDormant(first,now);samples=1;
        }
        private Snapshot checked(String raw,PublicOwnGroupPhysicalFence.OwnedPair pair,long now)throws Exception{
            if(pair!=null){
                need(pair.target.same(target)&&pair.display==display,"PUBLIC_RETAINED_LIVE_PAIR_SCOPE");
                for(BackgroundOwnedSingleTask.Task current:new BackgroundOwnedSingleTask.Task[]{pair.root,pair.leaf}){
                    BackgroundOwnedSingleTask.Task original=owned.get(current.id);
                    need(original!=null&&original.user==current.user&&original.uid==current.uid
                            &&original.parent==current.parent&&original.display==current.display
                            &&Objects.equals(original.token,current.token),"PUBLIC_RETAINED_LIVE_PAIR_BINDER_CHANGED");
                }
            }
            final Snapshot next;
            if(pair==null)next=new Snapshot(raw,target,null,null,retainedRecent);
            else try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                next=new Snapshot(raw,target,parsed,pair,preserved==null?null:retainedRecent);
            }
            for(Map.Entry<Integer,BackgroundOwnedSingleTask.Task> entry:owned.entrySet()){
                int id=entry.getKey();BackgroundOwnedSingleTask.Task task=entry.getValue();
                PublicOwnGroupPhysicalFence.RecentRecord row=next.census.records.get(id);
                // A detached original Recent is retained as history only. It
                // never supplies a live token or authorizes task removal.
                boolean detached=row!=null&&task.parent>0&&row.root==task.id;
                if(detached){need(pair==null&&retainedRecent!=null,"PUBLIC_RETAINED_DETACHED_IDENTITY_MISSING");
                    retainedRecent.requireRecord(row);}
                if(row!=null&&!detached){need(row.user==task.user&&row.uid==task.uid&&row.display==display
                        &&row.root==(task.parent<0?task.id:task.parent),"PUBLIC_RETAINED_RECENT_TUPLE");
                    if(task.user==target.profile.userId)need(targetPackage(row.base,target)&&targetPackage(row.activity,target),"PUBLIC_RETAINED_RECENT_PACKAGE");
                }
                String token=next.tokens.get(id);
                if(token!=null)need(tokens.containsKey(id)&&tokens.get(id).equals(token),"PUBLIC_RETAINED_RECENT_TOKEN_CHANGED");
            }
            for(PublicOwnGroupPhysicalFence.RecentRecord row:next.census.records.values())if(!ids.contains(row.task))
                need(row.display!=display&&!ids.contains(row.root),"PUBLIC_RETAINED_FOREIGN_DISPLAY_RECENT");
            for(Map.Entry<Integer,String> token:next.tokens.entrySet())if(!ids.contains(token.getKey()))
                need(!tokens.containsValue(token.getValue()),"PUBLIC_RETAINED_TOKEN_REUSED");
            next.requireForeign(ids);if(preserved!=null)preserved.requireCensus(next.census,now);return next;
        }
        private void observeDormant(Snapshot next,long elapsed){
            Row row=retainedRecent==null?null:next.rows.get(retainedRecent.leaf);
            boolean dormant=row!=null&&row.fact.root==row.fact.task;
            if(dormant){
                need(!dormantDisappeared,"PUBLIC_RETAINED_DORMANT_REAPPEARED");retainedRecent.requireRecord(row.fact);
                if(firstDormant==null)firstDormant=row;
                else need(firstDormant.fact.label.equals(row.fact.label)&&firstDormant.stable.equals(row.stable)
                        &&row.age>=firstDormant.age&&row.age-firstDormant.age<=(elapsed-firstAt)/1000+2,
                        "PUBLIC_RETAINED_DORMANT_CHANGED");
            }else if(firstDormant!=null)dormantDisappeared=true;
        }
        @Override public RetainedRecentIdentity retainedRecent(){return retainedRecent;}
        @Override public boolean preservedTargetHistory(){return preserved!=null;}
        @Override public void requireProtectedNoLive(ProfileTaskPolicy.Snapshot live){if(preserved!=null)preserved.requireNoLive(live);}
        @Override public Map<String,Object> preservedTargetEvidence(){
            return preserved==null?Collections.<String,Object>emptyMap():preserved.evidence(last.census,lastAt);
        }
        @Override public boolean dormantRecentRetained(){
            return retainedRecent!=null&&last.census.records.containsKey(retainedRecent.leaf)
                    &&last.census.records.get(retainedRecent.leaf).root==retainedRecent.leaf;
        }
        @Override public Map<String,Object> dormantRecentEvidence(){
            return dormantRecentRetained()?retainedRecent.evidence(last.census):Collections.<String,Object>emptyMap();
        }
        @Override public void observe(String raw,long elapsed)throws Exception{observe(raw,elapsed,null);}
        @Override public void observe(String raw,long elapsed,PublicOwnGroupPhysicalFence.OwnedPair pair)throws Exception{
            need(elapsed>=lastAt,"PUBLIC_RETAINED_CLOCK_REVERSED");Snapshot next=checked(raw,pair,elapsed);
            first.sameProtectedHistory(next,ids,(elapsed-firstAt)/1000+2);last.sameProtectedHistory(next,ids,(elapsed-lastAt)/1000+2);
            observeDormant(next,elapsed);
            physicalChanged|=!last.physicalHistory(ids).equals(next.physicalHistory(ids));
            presentationChanged|=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
            last=next;lastAt=elapsed;samples++;
        }
        @Override public Set<Integer> observedIds(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(last.census.allIds));}
        @Override public List<List<?>> outsideTasks(ProfileTaskPolicy.Snapshot live,int root){
            return ProfileTargetForeground.retainedOutside(live,last.census,target,ids,root);
        }
        @Override public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("schema",preserved!=null?"hepta.retained-profile-fresh-history.v4"
                    :dormantRecentRetained()?"hepta.retained-profile-fresh-history.v3":"hepta.retained-profile-fresh-history.v2");
            if(preserved!=null){
                value.put("preserved_target_history",preservedTargetEvidence());
                value.put("retained_dormant_recent",dormantRecentRetained()?dormantRecentEvidence():JSONObject.NULL);
                value.put("owned_recent_identity",retainedRecent.recordedEvidence());
                value.put("current_owned_tasks_absent",!last.census.allIds.contains(retainedRecent.root)&&!last.census.allIds.contains(retainedRecent.leaf));
                value.put("target_recents_absent",false);
            }else if(dormantRecentRetained())value.put("retained_dormant_recent",dormantRecentEvidence());
            value.put("target_sha256",target.sha256);value.put("display_id",display);value.put("owned_task_ids",new ArrayList<Integer>(ids));
            value.put("started_elapsed_ms",firstAt);value.put("finished_elapsed_ms",lastAt);value.put("samples",samples);
            value.put("before_raw_sha256",first.census.rawSha256);value.put("after_raw_sha256",last.census.rawSha256);
            value.put("foreign_history_sha256",ProfileIdentity.sha(first.history(ids)));
            value.put("nonphysical_history_preserved",true);value.put("physical_history_frozen",false);
            value.put("unrelated_physical_history_changes_observed",physicalChanged);
            value.put("recents_presentation_changes_observed",presentationChanged);
            value.put("protected_history_sha256",ProfileIdentity.sha(first.protectedHistory(ids)));
            value.put("current_protected_history_sha256",ProfileIdentity.sha(last.protectedHistory(ids)));
            value.put("original_history_reset",false);value.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(value);
        }
    }
}
