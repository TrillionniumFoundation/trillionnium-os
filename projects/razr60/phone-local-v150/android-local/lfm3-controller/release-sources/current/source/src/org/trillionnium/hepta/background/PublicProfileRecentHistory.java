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
    public static final String DETACHED_CUSTODY="hepta.public-profile-detached-loss-custody.v1";
    public static final String DETACHED_SCOPE="owned_target_only_with_detached_loss_observed";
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
    private static boolean targetPackage(String text,ProfileInstallation target){return text!=null&&Pattern.compile("(?<![A-Za-z0-9_.])"+Pattern.quote(target.packageName)+"(?=$|[^A-Za-z0-9_.])").matcher(text).find();}
    private static boolean uidText(String text,int uid){return text!=null&&Pattern.compile("(?<![0-9])"+uid+"(?=$|[^0-9])").matcher(text).find();}
    private static boolean targetUidText(String text,ProfileInstallation target){
        String formatted="u"+target.profile.userId+"a"+(target.fullUid%100000-10000);
        return uidText(text,target.fullUid)||Pattern.compile("(?<![A-Za-z0-9])"+Pattern.quote(formatted)+"(?=$|[^A-Za-z0-9])").matcher(text).find();
    }
    private static boolean component(String value){return value!=null&&value.matches("[A-Za-z][A-Za-z0-9_.]*/[A-Za-z_.$][A-Za-z0-9_.$]*");}
    private static void append(StringBuilder out,String value){out.append(value.length()).append(':').append(value).append('\n');}

    private static final class Row {
        final PublicOwnGroupPhysicalFence.RecentRecord fact;final String body,stable,activities,affinityLine,rootAffinityLine;
        final long lastActive,age;boolean visible,hasTask;
        Map<String,Object> resolvedAffinityEvidence;
        Row(PublicOwnGroupPhysicalFence.RecentRecord f,String body){
            fact=f;this.body=body;activities=one("^    Activities=(\\[[^\\r\\n]*\\])$",body,"PUBLIC_HISTORY_ACTIVITIES").group(1);
            Matcher at=one(AGE,body,"PUBLIC_HISTORY_LAST_ACTIVE");lastActive=decimal(at.group(1));age=decimal(at.group(2));
            stable=body.substring(0,at.start())+"    lastActiveTime="+at.group(1)+" (inactive for 0s)"+body.substring(at.end());
            affinityLine=optional("^    affinity=([^\\r\\n]*)$",body);rootAffinityLine=optional("^    rootAffinity=([^\\r\\n]*)$",body);
            need(!Pattern.compile("(?m)^\\s*(?:affinity|rootAffinity)=").matcher(body).find()
                    ||(!affinityLine.isEmpty()||!rootAffinityLine.isEmpty()),"PUBLIC_HISTORY_AFFINITY_AMBIGUOUS");
        }
        /** Reuse only the already resolved fact for the identical untouched row.
         * No observation, timestamp, proof or task authority is created here. */
        private Row(Row source,PublicOwnGroupPhysicalFence.RecentRecord current){
            need(source!=null&&current!=null&&source.fact.task==current.task
                    &&source.fact.user==current.user&&source.fact.uid==current.uid
                    &&source.fact.root==current.root&&source.fact.display==current.display
                    &&source.fact.identity.equals(current.identity)&&source.fact.token.equals(current.token)
                    &&source.fact.affinity.equals(current.affinity)&&source.fact.activity.equals(current.activity)
                    &&source.fact.base.equals(current.base)&&source.fact.flags.equals(current.flags)
                    &&source.fact.label.equals(current.label)&&source.fact.rawBody.equals(current.rawBody)
                    &&source.fact.activityRecords.equals(current.activityRecords)
                    &&source.fact.visible==current.visible&&source.fact.hasTask==current.hasTask
                    &&source.fact.retiredFragmentCandidate==current.retiredFragmentCandidate
                    &&source.fact.retiredHomeCandidate==current.retiredHomeCandidate
                    &&source.fact.retiredDetachedCandidate==current.retiredDetachedCandidate,
                    "PUBLIC_RETAINED_CURRENT_ROW_REBOUND");
            if(current.fragmentProof!=null)current.fragmentProof.activities(current);
            fact=current;body=source.body;stable=source.stable;activities=source.activities;
            affinityLine=source.affinityLine;rootAffinityLine=source.rootAffinityLine;
            lastActive=source.lastActive;age=source.age;visible=source.visible;hasTask=source.hasTask;
            resolvedAffinityEvidence=source.resolvedAffinityEvidence;
        }
        Map<String,Object> evidence(){Map<String,Object> v=new LinkedHashMap<String,Object>();
            v.put("task_id",fact.task);v.put("task_token",fact.token);v.put("user_id",fact.user);v.put("full_uid",fact.uid);
            v.put("root_task_id",fact.root);v.put("last_display_id",fact.display);v.put("label",fact.label);
            v.put("label_affinity",fact.affinity);v.put("affinity",affinityLine);v.put("root_affinity",rootAffinityLine);
            v.put("base_component",fact.base);v.put("activity_component",fact.activity);v.put("intent_flags",fact.flags);
            v.put("activities",activities);v.put("last_active_time",lastActive);v.put("inactive_seconds",age);
            v.put("visible_recent",visible);v.put("visible_has_task",visible?Boolean.valueOf(hasTask):JSONObject.NULL);
            v.put("stable_body_sha256",ProfileIdentity.sha(stable));
            if(resolvedAffinityEvidence!=null)v.put("resolved_launch_affinity",resolvedAffinityEvidence);
            return Collections.unmodifiableMap(v);}
    }
    static Map<String,Object> dormantRecordEvidence(PublicOwnGroupPhysicalFence.RecentRecord fact){
        need(fact!=null,"PUBLIC_HISTORY_DORMANT_RECORD_MISSING");Row row=new Row(fact,fact.rawBody);
        row.visible=fact.visible;row.hasTask=fact.hasTask;return row.evidence();
    }
    /** Preserve one complete dormant Android profile-HOME routing record.
     * This is only history classification. The row remains in every history
     * digest/comparison; live TaskInfo, window, UID and selected-target checks
     * still run independently. No task/display mutation or cleanup is granted. */
    private static boolean dormantProfileHome(Row row,ProfileInstallation target){
        return dormantProfileHome(row,target.profile.userId);
    }
    /** The omitted-visible parser may classify only the same complete user-10
     * framework routing history. This supplies no selected-target or live-task
     * exemption; full physical readers separately require the task detached. */
    static boolean omittedDormantProfileHome(PublicOwnGroupPhysicalFence.RecentRecord fact){
        if(fact==null||fact.user!=10||fact.uid!=1001000
                ||!"android/com.android.internal.app.ForwardIntentToParent".equals(fact.base)
                ||!"android/com.android.internal.app.IntentForwarderActivity".equals(fact.activity))return false;
        Row row=new Row(fact,fact.rawBody);row.visible=fact.visible;row.hasTask=fact.hasTask;
        need(!Pattern.compile("(?m)^    mRootProcess=").matcher(row.body).find(),"PUBLIC_HISTORY_SYSTEM_HOME_PROCESS");
        return dormantProfileHome(row,10);
    }
    private static boolean dormantProfileHome(Row row,int profileUser){
        PublicOwnGroupPhysicalFence.RecentRecord f=row.fact;
        int systemUid=profileUser*100000+1000;
        if(f.uid!=systemUid
                ||!"android/com.android.internal.app.ForwardIntentToParent".equals(f.base)
                ||!"android/com.android.internal.app.IntentForwarderActivity".equals(f.activity))return false;
        need(f.user==profileUser&&f.root==f.task&&(f.display==0||f.display==1)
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
    /** Identity hints keep the complete original row except one exact historical
     * caller pair on a fully checked dormant system HOME routing record. The
     * raw row, census, stable body and every preservation digest stay untouched. */
    private static String foreignIdentityHints(Row row,ProfileInstallation target){
        String original=row.fact.label+"\n"+row.body;
        String caller="u"+target.profile.userId+"a"+(target.fullUid%100000-10000);
        Matcher producer=Pattern.compile("(?m)^    userId="+target.profile.userId
                +" effectiveUid=u"+target.profile.userId+"s1000 mCallingUid=("+Pattern.quote(caller)
                +") mUserSetupComplete=(?:true|false) mCallingPackage=("+Pattern.quote(target.packageName)
                +") mCallingFeatureId=null$").matcher(row.body);
        if(!producer.find()||matches(Pattern.compile("(?m)^    userId=[^\r\n]*$"),row.body).size()!=1
                ||matches(Pattern.compile("(?<![A-Za-z0-9_])mCallingUid="),row.body).size()!=1
                ||matches(Pattern.compile("(?<![A-Za-z0-9_])mCallingPackage="),row.body).size()!=1
                ||Pattern.compile("(?m)^    mRootProcess=").matcher(row.body).find())return original;
        try{if(!dormantProfileHome(row,target))return original;}
        catch(IllegalArgumentException unclassified){return original;}
        // Only the two captured values leave this temporary scan projection.
        // Any target hint elsewhere still fails the unchanged target veto below.
        return row.fact.label+"\n"+row.body.substring(0,producer.start(1))
                +row.body.substring(producer.end(1),producer.start(2))+row.body.substring(producer.end(2));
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
        private final String raw,preamble,encodedRecents;private final boolean hiddenField,rejectedProjection;
        private final ProfileInstallation target;
        private final PublicOwnGroupPhysicalFence.RecentCensus census;
        private final Map<Integer,Row> rows;
        private final Row runtimeSectionSeparatorRow;private final String runtimeSectionSeparatorStable;
        private final List<VisibleRow> visible;
        private final Map<Integer,String> tokens;
        private final Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> dormant;
        private final Map<String,Object> currentReadEvidence;
        private final SelectedUnassignedRecents selectedUnassigned;
        private final boolean recordedSelected;
        private final Map<String,Object> selectedLaunchEvidence;
        private Snapshot(String raw,ProfileInstallation target)throws Exception{this(raw,target,null);}
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof)throws Exception{
            this(raw,target,proof,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            this(raw,target,proof,owned,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained)throws Exception{
            this(raw,target,proof,owned,retained,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current)throws Exception{
            this(raw,target,proof,owned,retained,current,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,context,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context,
                ProfileOwnedTask.DetachedRecentRead detached)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,context,detached,null,null);
        }
        /** A private rejected-read projection can run the original complete
         * history checks. It can never be serialized, committed or admitted. */
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context,
                ProfileOwnedTask.DetachedRecentRead detached,PublicOwnGroupPhysicalFence.RecentCensus rejection,Snapshot previous)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,context,detached,rejection,previous,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context,
                ProfileOwnedTask.DetachedRecentRead detached,PublicOwnGroupPhysicalFence.RecentCensus rejection,Snapshot previous,
                PublicRetiredForeignObservation.Read foreignRecorded)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,context,detached,rejection,previous,foreignRecorded,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context,
                ProfileOwnedTask.DetachedRecentRead detached,PublicOwnGroupPhysicalFence.RecentCensus rejection,Snapshot previous,
                PublicRetiredForeignObservation.Read foreignRecorded,ContactsReadOnlyGroup.Read contacts)throws Exception{
            this(raw,target,proof,owned,retained,current,recorded,recordedRecents,context,detached,rejection,previous,foreignRecorded,contacts,null);
        }
        private Snapshot(String raw,ProfileInstallation target,ProfileTaskPolicy.Recents.Observation proof,
                PublicOwnGroupPhysicalFence.OwnedPair owned,RetainedRecentIdentity retained,
                PublicDormantRecentRead current,ProfileTaskFragments.Read recorded,String recordedRecents,HistoryContext context,
                ProfileOwnedTask.DetachedRecentRead detached,PublicOwnGroupPhysicalFence.RecentCensus rejection,Snapshot previous,
                PublicRetiredForeignObservation.Read foreignRecorded,ContactsReadOnlyGroup.Read contacts,
                SelectedUnassignedRecents.Recorded archive)throws Exception{
            recordedSelected=archive!=null;
            need(archive==null||context!=null&&proof==null&&owned==null&&retained==null&&current==null
                    &&detached==null&&rejection==null&&previous==null&&contacts==null,"UNASSIGNED_REPLAY_ISOLATED_DOMAIN");
            need(contacts==null||target.same(contacts.plan().selected)&&proof!=null&&owned==null&&retained==null&&current==null
                    &&recorded==null&&context==null&&detached==null&&rejection==null&&previous==null&&foreignRecorded==null,
                    "CONTACTS_HISTORY_READ_DOMAIN");
            need(foreignRecorded==null||current==null&&proof==null&&owned==null&&retained==null&&detached==null&&rejection==null,
                    "PUBLIC_HISTORY_RETAINED_FOREIGN_CONTEXT");
            rejectedProjection=rejection!=null;
            need(!rejectedProjection?previous==null:previous!=null&&!previous.rejectedProjection
                    &&previous.target.same(target)&&rejection.rawSha256.equals(ProfileIdentity.sha(raw))
                    &&proof==null&&owned==null&&retained==null&&current==null&&recorded==null
                    &&recordedRecents==null&&context==null&&detached==null,"PUBLIC_HISTORY_REJECTED_PROJECTION_SCOPE");
            need(detached==null||proof==null&&owned==null&&retained==null&&current==null&&recorded==null
                    &&recordedRecents==null&&context==null,"OWNED_RECENT_HISTORY_CONTEXT_CONFLICT");
            need(context==null||proof==null&&owned==null&&current==null,"PUBLIC_HISTORY_OBSERVATION_CONTEXT_CONFLICT");
            need(recordedRecents==null||recorded!=null,"PUBLIC_HISTORY_RECENT_ENCODING_CONTEXT");
            need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0&&(target instanceof ProfileTarget&&ProfileTarget.supportsPackage(target.packageName)
                    ||target instanceof ExplicitProfileTarget&&ExplicitProfileTarget.acceptsNewPackage(target.packageName)),"PUBLIC_HISTORY_TARGET");
            byte[] bytes=raw==null?null:raw.getBytes(StandardCharsets.UTF_8);
            need(bytes!=null&&bytes.length>0&&bytes.length<=BackgroundOwnedSingleTask.MAX_DUMP_BYTES,"PUBLIC_HISTORY_RAW_BOUND");
            need(current==null||retained==null,"PUBLIC_HISTORY_CURRENT_AND_RETAINED_READ_CONFLICT");
            need(recorded==null||proof==null&&owned==null&&retained==null&&current==null,"PUBLIC_HISTORY_REPLAY_CONTEXT");
            this.raw=raw;this.target=target;
            selectedUnassigned=current!=null?current.selectedUnassigned:previous!=null?previous.selectedUnassigned:null;
            selectedLaunchEvidence=archive!=null?archive.launch:selectedUnassigned!=null?selectedUnassigned.evidence()
                    :retained!=null&&retained.preservesTargetHistory()?retained.preserved.selectedLaunchEvidence()
                    :Collections.<String,Object>emptyMap();
            PublicOwnGroupPhysicalFence.RecentCensus parsedCensus=contacts!=null
                    ?PublicOwnGroupPhysicalFence.inspectContactsRecents(raw,proof,contacts):rejectedProjection?rejection:detached!=null
                    ?PublicOwnGroupPhysicalFence.inspectOwnedDetachedRecents(raw,null,detached)
                    :current!=null?current.claim(raw,target,current.live)
                    :owned!=null&&retained!=null&&retained.preservesTargetHistory()?PublicOwnGroupPhysicalFence.inspectRetainedOwnedRecents(raw,proof,owned,retained)
                    :owned!=null?PublicOwnGroupPhysicalFence.inspectOwnedRecents(raw,proof,owned)
                    :retained!=null?PublicOwnGroupPhysicalFence.inspectRetainedHistoryCandidates(raw,proof,retained)
                    :context!=null?context.census(raw,target)
                    :foreignRecorded!=null?PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw)
                    :proof==null?PublicOwnGroupPhysicalFence.inspectRecents(raw):PublicOwnGroupPhysicalFence.inspectRecents(raw,proof);
            if(context!=null)context.requireCensus(raw,target,parsedCensus);
            PublicOwnGroupPhysicalFence.RecentCensus resolved=recorded==null?parsedCensus:ProfileTaskFragments.replay(parsedCensus,recorded,target);
            if(foreignRecorded!=null){
                need(resolved.fragmentRead!=null&&foreignRecorded.target.same(target),"PUBLIC_HISTORY_RETAINED_FOREIGN_BINDING");
                resolved=resolved.withRetainedForeign(foreignRecorded);
            }
            census=resolved;
            if(context!=null&&census.retainedForeign!=null)census.retainedForeign.requireAttached(context.attached);
            encodedRecents=ProfileTaskFragments.required(census)
                    ?recordedRecents==null?ProfileTaskFragments.encode(raw):recordedRecents:null;
            if(rejectedProjection){
                Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> observed=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
                for(int id:previous.dormant.keySet()){
                    PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);
                    need(row!=null,"PUBLIC_HISTORY_REJECTED_DORMANT_MISSING");observed.put(id,row);
                }
                dormant=Collections.unmodifiableMap(observed);
            }else if(current!=null)dormant=current.dormantRecords();
            else if(archive!=null)dormant=archive.records(census,target);
            else if(retained!=null&&retained.preservesTargetHistory()){
                Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> records=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
                for(int id:retained.preserved.ids()){
                    PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(id);
                    if(row==null&&retained.preserved.monotonic()){
                        need(retained.preserved.absentIds().contains(id)&&!census.allIds.contains(id),"PUBLIC_RETAINED_MISSING_HISTORY_UNPROVED");continue;
                    }
                    retained.preserved.requireRecord(row);records.put(id,row);
                }
                dormant=Collections.unmodifiableMap(records);
            }else dormant=Collections.<Integer,PublicOwnGroupPhysicalFence.RecentRecord>emptyMap();
            if(!selectedLaunchEvidence.isEmpty())need(!dormant.isEmpty(),"UNASSIGNED_RECENT_HISTORY_DISAPPEARED");
            currentReadEvidence=archive!=null?archive.read:current==null?Collections.<String,Object>emptyMap():current.evidence();
            int begin=raw.indexOf(INTERNAL),end=raw.indexOf(VISIBLE);boolean omitted=end<0;
            // The full census above has already validated the narrow omitted-Visible shape.
            need(begin>=0&&begin==raw.lastIndexOf(INTERNAL)&&(omitted||end>begin&&end==raw.lastIndexOf(VISIBLE)),"PUBLIC_HISTORY_SECTIONS");
            String prefix=raw.substring(0,begin);hiddenField=prefix.contains("\nmHiddenTasks=");
            preamble=prefix.replaceAll("(?m)^mHiddenTasks=\\[[^\\r\\n]*\\]\\n","");
            String internal=raw.substring(begin+INTERNAL.length(),omitted?raw.length():end),vis=omitted?"":raw.substring(end+VISIBLE.length());
            List<Matcher> heads=matches(HEAD,internal);Map<Integer,Row> parsed=new LinkedHashMap<Integer,Row>();
            Map<Integer,String> ts=new LinkedHashMap<Integer,String>();Map<String,Integer> tokenOwners=new HashMap<String,Integer>();
            need(!heads.isEmpty()&&heads.size()<=ProfileTaskPolicy.MAX_LEAVES,"PUBLIC_HISTORY_ROW_BOUND");
            Row lastInternal=null;
            for(int i=0;i<heads.size();i++){
                Matcher h=heads.get(i);int id=(int)decimal(h.group(4));PublicOwnGroupPhysicalFence.RecentRecord f=census.records.get(id);
                need(decimal(h.group(1))==i&&f!=null&&f.token.equals(h.group(3))&&f.label.equals(h.group(2)),"PUBLIC_HISTORY_ROW_IDENTITY");
                String body=internal.substring(h.end(),i+1<heads.size()?heads.get(i+1).start():internal.length());
                Row row=new Row(f,body);lastInternal=row;
                if(dormant.containsKey(id)){
                    if(archive!=null)row.resolvedAffinityEvidence=archive.affinity(id);
                    else if(current!=null&&current.live.launchAffinity(target)!=null)
                        row.resolvedAffinityEvidence=current.live.launchAffinity(target).evidence();
                    else if(retained!=null&&retained.preservesTargetHistory())
                        row.resolvedAffinityEvidence=retained.preserved.affinityEvidence(id);
                }
                need(parsed.put(id,row)==null,"PUBLIC_HISTORY_DUPLICATE_ID");putToken(ts,tokenOwners,id,f.token);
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
            runtimeSectionSeparatorRow=!omitted&&lastInternal.stable.endsWith("\n\n")
                    &&!lastInternal.stable.endsWith("\n\n\n")?lastInternal:null;
            runtimeSectionSeparatorStable=runtimeSectionSeparatorRow==null?null
                    :lastInternal.stable.substring(0,lastInternal.stable.length()-1);
        }
        private Snapshot(Snapshot source,PublicOwnGroupPhysicalFence.RecentCensus current){
            need(source!=null&&!source.rejectedProjection&&current!=null
                    &&source.census.rawSha256.equals(current.rawSha256),"PUBLIC_RETAINED_CURRENT_CENSUS_REBOUND");
            need(source.rows.keySet().equals(current.records.keySet())
                    &&source.census.records.keySet().equals(current.records.keySet())
                    &&source.census.allIds.equals(current.allIds)
                    &&source.census.hiddenLabels.equals(current.hiddenLabels),
                    "PUBLIC_RETAINED_CURRENT_MEMBERSHIP_REBOUND");
            if(current.fragmentRead!=null)current.fragmentRead.require(current,source.target);
            Map<Integer,Row> rebound=new LinkedHashMap<Integer,Row>();
            for(Map.Entry<Integer,Row> entry:source.rows.entrySet()){
                need(source.census.records.get(entry.getKey())==entry.getValue().fact,
                        "PUBLIC_RETAINED_CURRENT_ROW_REBOUND");
                rebound.put(entry.getKey(),new Row(entry.getValue(),current.records.get(entry.getKey())));
            }
            Map<Integer,PublicOwnGroupPhysicalFence.RecentRecord> retained=new LinkedHashMap<Integer,PublicOwnGroupPhysicalFence.RecentRecord>();
            for(Map.Entry<Integer,PublicOwnGroupPhysicalFence.RecentRecord> entry:source.dormant.entrySet()){
                Row row=rebound.get(entry.getKey());
                need(row!=null&&entry.getValue().identity.equals(row.fact.identity)
                        &&entry.getValue().rawBody.equals(row.fact.rawBody),"PUBLIC_RETAINED_CURRENT_DORMANT_REBOUND");
                retained.put(entry.getKey(),row.fact);
            }
            raw=source.raw;preamble=source.preamble;encodedRecents=source.encodedRecents;
            hiddenField=source.hiddenField;rejectedProjection=false;target=source.target;census=current;
            rows=Collections.unmodifiableMap(rebound);visible=source.visible;tokens=source.tokens;
            runtimeSectionSeparatorRow=source.runtimeSectionSeparatorRow==null?null
                    :rebound.get(source.runtimeSectionSeparatorRow.fact.task);
            runtimeSectionSeparatorStable=source.runtimeSectionSeparatorStable;
            dormant=Collections.unmodifiableMap(retained);currentReadEvidence=source.currentReadEvidence;
            selectedUnassigned=source.selectedUnassigned;selectedLaunchEvidence=source.selectedLaunchEvidence;
            recordedSelected=source.recordedSelected;
        }
        private void requireForeign(Set<Integer> owned){
            census.requireRetiredResolved();
            for(Row r:rows.values())if(r.fact.user==target.profile.userId&&!owned.contains(r.fact.task)){
                PublicOwnGroupPhysicalFence.RecentRecord known=dormant.get(r.fact.task);
                if(known!=null){
                    need(known.identity.equals(r.fact.identity)&&known.rawBody.equals(r.fact.rawBody)
                            &&known.uid==target.fullUid&&!r.visible&&!r.hasTask&&"[]".equals(r.activities),
                            "PUBLIC_HISTORY_CURRENT_DORMANT_CHANGED");
                    continue;
                }
                // All producer fields remain in the stable body. Only one proven
                // system-HOME caller pair may leave the temporary identity-hint scan.
                String identityHints=foreignIdentityHints(r,target);
                need(r.fact.uid!=target.fullUid&&!targetPackage(identityHints,target)
                        &&!targetUidText(identityHints,target),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");
                if(dormantProfileHome(r,target))continue;
                need(r.fact.uid/100000==target.profile.userId&&r.fact.uid%100000>=10000&&component(r.fact.base)&&component(r.fact.activity)
                        &&!r.fact.affinity.isEmpty()&&r.fact.affinity.startsWith(r.fact.uid+":")
                        &&r.affinityLine.equals(r.fact.affinity),"PUBLIC_HISTORY_FOREIGN_IDENTITY_AMBIGUOUS");
                // Complete physical foreign records may stay active. This history
                // observation does not replace the independent live TaskInfo/UID
                // scope or physical Activity/Window cross-joins at admission.
                need("[]".equals(r.activities)&&(!r.visible||!r.hasTask)
                        ||ProfileTargetForeground.foreignPhysical(r.fact,target)
                        ||census.retainedForeign!=null&&census.retainedForeign.observed(r.fact),"PUBLIC_HISTORY_FOREIGN_RECENT_ACTIVE");
            }
            for(Map.Entry<Integer,String> h:census.hiddenLabels.entrySet())if(!owned.contains(h.getKey())&&!rows.containsKey(h.getKey())){
                Matcher affinity=one("(?:^| )A=([0-9]+):([^ }]+)",h.getValue(),"PUBLIC_HISTORY_DETACHED_HIDDEN_USER_UNKNOWN");
                long uid=decimal(affinity.group(1));need(uid<=Integer.MAX_VALUE,"PUBLIC_HISTORY_HIDDEN_UID");
                // A detached profile label has no Activities/UID census. It is not
                // promoted to a proven dormant foreign task; preserve and refuse it.
                need(uid/100000!=target.profile.userId||census.retainedForeign!=null&&census.retainedForeign.hidden(h.getKey(),h.getValue()),
                        "PUBLIC_HISTORY_DETACHED_PROFILE_HIDDEN_UNKNOWN");
                need(uid!=target.fullUid,"PUBLIC_HISTORY_TARGET_HIDDEN_PRESENT");
            }
        }
        /** Same target and untouched raw carriers only. The retained Read is
         * rechecked at its original clock/thread, never re-timestamped. */
        PublicOwnGroupPhysicalFence.RecentCensus physicalCensus(String recent,String activities,ProfileInstallation expected){
            need(!recordedSelected&&expected!=null&&target.same(expected)&&raw.equals(recent)
                    &&census.rawSha256.equals(ProfileIdentity.sha(recent)),"PUBLIC_HISTORY_PHYSICAL_CENSUS_BINDING");
            requireForeign(NONE);
            if(!selectedLaunchEvidence.isEmpty()){
                Set<Integer> attached=PublicOwnGroupPhysicalFence.currentActivityTaskIds(activities,census,target);
                census.requireHistoryCandidatesDetached(attached);
                for(int id:dormant.keySet())need(!attached.contains(id),"UNASSIGNED_RECOVERY_PHYSICAL_ROW_ATTACHED");
            }
            if(census.retainedForeign!=null)census.retainedForeign.requireActivities(activities);
            else need(!census.requiresRetiredRead(),"PUBLIC_HISTORY_PHYSICAL_RETIRED_READ_REQUIRED");
            return census;
        }
        private String history(Set<Integer> owned){return history(owned,false);}
        private String history(Set<Integer> owned,boolean runtime){StringBuilder out=new StringBuilder();
            append(out,runtime?preamble.replaceAll("(?m)^(mFreezeTaskListReordering(?:PendingTimeout)?)=(?:true|false)$","$1=false"):preamble);
            append(out,runtime?"hidden_field=complete_observation":"hidden_field="+hiddenField);
            for(Row r:rows.values())if(!owned.contains(r.fact.task)){append(out,"internal|"+r.fact.label);append(out,runtime?runtimeStableBody(r):r.stable);}
            for(VisibleRow r:visible)if(!owned.contains(r.id)){append(out,"visible|"+r.id);append(out,r.stable);}
            for(Map.Entry<Integer,String> h:census.hiddenLabels.entrySet())if(!owned.contains(h.getKey()))append(out,"hidden|"+h.getValue());
            return out.toString();}
        /** Only the blank separator before an observed Visible section is a
         * runtime presentation byte. Preserve raw/body/stable and strict history;
         * do not trim field content or normalize unknown extra blank lines.
         * The validated constructor caches this one row; no repeated raw scan. */
        private String runtimeStableBody(Row row){
            return row==runtimeSectionSeparatorRow?runtimeSectionSeparatorStable:row.stable;
        }
        private void sameHistory(Snapshot after,Set<Integer> own,long maxAgeAdvance){
            need(maxAgeAdvance>=0,"PUBLIC_HISTORY_AGE_INTERVAL");
            need(after!=null&&target.same(after.target)&&history(own).equals(after.history(own)),"PUBLIC_HISTORY_CHANGED");
            sameRetained(after);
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
            need(selectedLaunchEvidence.equals(after.selectedLaunchEvidence),"UNASSIGNED_RECENT_HISTORY_DOMAIN_CHANGED");
            sameRetained(after);
            census.requirePhysicalIdentities(after.census,own,target);
            need(protectedHistory(own).equals(after.protectedHistory(own)),"PUBLIC_HISTORY_PROTECTED_CHANGED");
            Set<Integer> excluded=runtimeExcluded(own);
            for(Row r:rows.values())if(!excluded.contains(r.fact.task)){
                Row later=after.rows.get(r.fact.task);need(later!=null&&later.lastActive==r.lastActive&&later.age>=r.age
                        &&later.age-r.age<=maxAgeAdvance,"PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED");}
        }
        /** A separately proved disappearance is not an owned task. The original
         * own set still controls physical identity and retained-task checks. */
        private void sameRemainingHistory(Snapshot after,Set<Integer> own,int absent,long maxAgeAdvance){
            need(maxAgeAdvance>=0&&after!=null&&target.same(after.target)&&!own.contains(absent),"DETACHED_HISTORY_SCOPE");
            need(selectedLaunchEvidence.isEmpty()&&after.selectedLaunchEvidence.isEmpty(),"DETACHED_HISTORY_DOMAIN");
            sameRetained(after);census.requirePhysicalIdentities(after.census,own,target);
            Set<Integer> beforeExcluded=runtimeExcluded(own),afterExcluded=after.runtimeExcluded(own);
            beforeExcluded.add(absent);afterExcluded.add(absent);
            need(history(beforeExcluded,true).equals(after.history(afterExcluded,true)),"PUBLIC_HISTORY_PROTECTED_CHANGED");
            for(Row r:rows.values())if(!beforeExcluded.contains(r.fact.task)){
                Row later=after.rows.get(r.fact.task);
                need(later!=null&&later.lastActive==r.lastActive&&later.age>=r.age&&later.age-r.age<=maxAgeAdvance,
                        "PUBLIC_HISTORY_AGE_REVERSED_OR_JUMPED");
            }
        }
        private String remainingHistory(Set<Integer> own,int absent){Set<Integer> excluded=runtimeExcluded(own);excluded.add(absent);return history(excluded,true);}
        public void requireSame(Snapshot after){requireSame(after,Long.MAX_VALUE);}
        private void sameRetained(Snapshot after){
            if(census.retainedForeign!=null)census.retainedForeign.same(after.census.retainedForeign);
            else need(after.census.retainedForeign==null,"PUBLIC_HISTORY_RETAINED_FOREIGN_APPEARED");
        }
        public void requireSame(Snapshot after,long maxAgeAdvance){need(!rejectedProjection&&after!=null&&!after.rejectedProjection,"PUBLIC_HISTORY_REJECTED_PROJECTION_NOT_ADMISSION");requireForeign(NONE);after.requireForeign(NONE);sameHistory(after,NONE,maxAgeAdvance);}
        public Map<String,Object> evidence(){need(!rejectedProjection,"PUBLIC_HISTORY_REJECTED_PROJECTION_NOT_ADMISSION");requireForeign(NONE);Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",!selectedLaunchEvidence.isEmpty()?SelectedUnassignedRecents.SNAPSHOT
                    :dormant.isEmpty()?SCHEMA:"hepta.public-profile-preserved-recents.v3");
            out.put("complete",true);out.put("target_sha256",target.sha256);out.put("target_user_id",target.profile.userId);
            out.put("target_full_uid",target.fullUid);out.put("target_absent",dormant.isEmpty());out.put("foreign_dormant_history_preserved",true);
            if(!dormant.isEmpty()){
                out.put(selectedLaunchEvidence.isEmpty()?"preserved_target_dormant_records":"preserved_selected_unassigned_records",dormantEvidence());
                if(!selectedLaunchEvidence.isEmpty())out.put("selected_unassigned_launch_activity",selectedLaunchEvidence);
                out.put("current_read",currentReadEvidence);out.put("serialized_history_grants_admission",false);
            }
            List<Map<String,Object>> dormant=new ArrayList<Map<String,Object>>(),physical=new ArrayList<Map<String,Object>>(),retained=new ArrayList<Map<String,Object>>();
            for(Row r:rows.values())if(r.fact.user==target.profile.userId&&!this.dormant.containsKey(r.fact.task)){
                if(ProfileTargetForeground.foreignPhysical(r.fact,target))physical.add(r.evidence());
                else if(census.retainedForeign!=null&&census.retainedForeign.observed(r.fact))retained.add(r.evidence());
                else dormant.add(r.evidence());}
            out.put("profile_empty",this.dormant.isEmpty()&&dormant.isEmpty()&&physical.isEmpty()&&census.retainedForeign==null);out.put("foreign_dormant_records",dormant);
            if(census.retainedForeign!=null){out.put("foreign_retained_records",retained);out.put("foreign_retained_read",census.retainedForeign.evidence());}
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
    static Snapshot currentTargetHistory(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot global,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead read=PublicDormantRecentRead.read(raw,parsed,target,global,null,null,null,
                        -1,began,deadline,clock)){
            Snapshot result=new Snapshot(raw,target,null,null,null,read);result.requireForeign(NONE);return result;
        }
    }
    /** Only the explicit readonly-home preflight calls this factory. General
     * and all legacy absence factories keep their original rejecting domain. */
    static Snapshot currentReadOnlyHistory(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        SelectedUnassignedRecents selected=SelectedUnassignedRecents.detect(raw,target,live);
        return selected==null?currentAbsence(raw,target,live,began,deadline,clock)
                :currentSelectedHistory(raw,target,live,began,deadline,clock,selected);
    }
    private static Snapshot currentSelectedHistory(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,java.util.function.LongSupplier clock,SelectedUnassignedRecents selected)throws Exception{
        need(selected!=null,"UNASSIGNED_RECENT_ORIGINAL_CURRENT_BINDING");
        selected.requireCurrent(target,live);
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead read=PublicDormantRecentRead.readSelected(raw,parsed,target,live,null,null,null,
                        -1,began,deadline,clock,false,false,selected)){
            Snapshot result=new Snapshot(raw,target,null,null,null,read);
            need(!result.dormant.isEmpty(),"UNASSIGNED_RECENT_HISTORY_DISAPPEARED");
            result.requireForeign(NONE);read.requireFresh();return result;
        }
    }
    /** App-side terminal data validation only. This projection cannot mint a
     * current census, authorize admission, or provide a task Binder capability.
     * The enclosing App consumer still checks the original scope, RELEASED
     * state, clocks, owned absence, and authenticated producer response. */
    public static void requirePreservedTargetHistory(JSONObject history,ProfileInstallation target,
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
    static void requirePreservedRecordPair(JSONArray prior,JSONArray current,ProfileInstallation target,Set<Integer> baseline,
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
    static Map<Integer,JSONObject> terminalDormantRecords(JSONArray values,ProfileInstallation target,
            Set<Integer> baseline,Set<Integer> owned,int display)throws Exception{
        need(values.length()>0&&values.length()<=ProfileTaskPolicy.MAX_LEAVES,"PUBLIC_HISTORY_TERMINAL_RECORD_BOUND");
        Map<Integer,JSONObject> out=new LinkedHashMap<Integer,JSONObject>();Set<String> tokens=new HashSet<String>();
        for(int n=0;n<values.length();n++){
            JSONObject row=values.getJSONObject(n);
            List<String> fields=new ArrayList<String>(Arrays.asList("task_id","task_token","user_id","full_uid","root_task_id",
                    "last_display_id","label","label_affinity","affinity","root_affinity","base_component",
                    "activity_component","intent_flags","activities","last_active_time","inactive_seconds",
                    "visible_recent","visible_has_task","stable_body_sha256"));
            boolean resolved=row.has("resolved_launch_affinity");
            if(resolved)fields.add("resolved_launch_affinity");
            PublicProfileBusinessAbsenceRecovery.keys(row,fields.toArray(new String[0]));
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
                    &&(resolved||target.component.equals(PublicProfileBusinessAbsenceRecovery.string(row,"activity_component")))
                    &&"18000000".equals(PublicProfileBusinessAbsenceRecovery.string(row,"intent_flags"))
                    &&"[]".equals(PublicProfileBusinessAbsenceRecovery.string(row,"activities"))
                    &&Boolean.FALSE.equals(row.get("visible_recent"))&&row.get("visible_has_task")==JSONObject.NULL,
                    "PUBLIC_HISTORY_TERMINAL_RECORD_IDENTITY");
            if(resolved)ProfileTaskAffinity.requireRecordedComponents(target,row.getJSONObject("resolved_launch_affinity"),affinity,
                    PublicProfileBusinessAbsenceRecovery.string(row,"base_component"),
                    PublicProfileBusinessAbsenceRecovery.string(row,"activity_component"));
            need((resolved||ProfileTaskAffinity.dormant(null,target,target.component,affinity))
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
        private final ProfileInstallation target;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final Set<Integer> ids;
        private final Map<Integer,String> ownedTokens;
        private final int display;
        private final long started,observed,anchorAt;
        private final Thread thread;
        private final boolean rootLive,leafLive;
        private final String permissionActivitiesSha;
        private boolean active=true,physicalChanged,presentationChanged;
        private RecoveryRead(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot global,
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
        PublicOwnGroupPhysicalFence.RecentCensus physicalCensus(String activityRaw,String recentRaw,ProfileInstallation current,long now){
            requirePhysical(activityRaw,recentRaw,current,now);return snapshot.census;
        }
        void requirePhysical(String activityRaw,String recentRaw,ProfileInstallation current,long now){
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
    static RecoveryRead recoveryRead(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot global,
            BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
            ProfilePermissionTransient.RecoveryObservation permission,long started,long now)throws Exception{
        return new RecoveryRead(raw,target,global,root,leaf,display,permission,started,now,null);
    }
    private static void putToken(Map<Integer,String> ids,Map<String,Integer> owners,int id,String token){
        String previous=ids.put(id,token);Integer other=owners.put(token,id);
        need((previous==null||previous.equals(token))&&(other==null||other.intValue()==id),"PUBLIC_HISTORY_TOKEN_REUSED");}
    /** Observation context only. A current context is made from the complete
     * Binder snapshot or complete all-display activity hierarchy. Recorded
     * contexts are made only after the enclosing sample's original validation,
     * and remain bound to that exact sample and its own Recents object. */
    static final class HistoryContext {
        private final ProfileInstallation target;
        private final String raw,sampleText;
        private final Set<Integer> attached;
        private final JSONObject sample,evidence;
        private final long began,deadline,observed;
        private HistoryContext(String raw,ProfileInstallation target,Set<Integer> attached,JSONObject sample)throws Exception{
            this(raw,target,attached,sample,-1,-1,-1);
        }
        private HistoryContext(String raw,ProfileInstallation target,Set<Integer> attached,JSONObject sample,
                long began,long deadline,long observed)throws Exception{
            need(raw!=null&&target!=null&&attached!=null,"PUBLIC_HISTORY_SAMPLE_CONTEXT_REQUIRED");
            this.raw=raw;this.target=target;this.attached=Collections.unmodifiableSet(new LinkedHashSet<Integer>(attached));
            this.sample=sample;evidence=sample==null?null:sample.getJSONObject("recents");
            sampleText=sample==null?null:canonical(sample);
            this.began=began;this.deadline=deadline;this.observed=observed;
            if(began>=0)need(observed>=began&&observed-began<1500&&observed<deadline&&deadline<=began+1500,
                    "PUBLIC_HISTORY_CURRENT_CONTEXT_STALE");
        }
        RetainedRecentIdentity currentRecent(String raw,RetainedRecentIdentity original,long now)throws Exception{
            require(raw,original.target);
            need(original.monotonicPreservedHistory()&&began>=0&&now==observed,"PUBLIC_HISTORY_CURRENT_CONTEXT_REQUIRED");
            return original.currentRead(raw,attached,began,now,deadline);
        }
        private void require(String raw,ProfileInstallation target)throws Exception{
            need(this.raw.equals(raw)&&this.target.same(target),"PUBLIC_HISTORY_SAMPLE_CONTEXT_REBOUND");
            need(sample==null||sample.getJSONObject("recents")==evidence&&sampleText.equals(canonical(sample)),
                    "PUBLIC_HISTORY_SAMPLE_CONTEXT_CHANGED");
        }
        private void requireEvidence(JSONObject value,ProfileInstallation target)throws Exception{
            need(sample!=null&&value==evidence,"PUBLIC_HISTORY_SAMPLE_CONTEXT_REBOUND");
            require(rawEvidence(value),target);
        }
        private PublicOwnGroupPhysicalFence.RecentCensus census(String raw,ProfileInstallation target)throws Exception{
            require(raw,target);
            PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
            census.requireHistoryCandidatesDetached(attached);return census;
        }
        private void requireCensus(String raw,ProfileInstallation target,PublicOwnGroupPhysicalFence.RecentCensus census)throws Exception{
            require(raw,target);census.requireHistoryCandidatesDetached(attached);
        }
    }
    static HistoryContext currentContext(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live)throws Exception{
        need(live!=null,"PUBLIC_HISTORY_CURRENT_CENSUS_REQUIRED");live.requireDedicatedEmpty(target);
        return new HistoryContext(raw,target,live.allIds,null);
    }
    static HistoryContext currentRetainedContext(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,long now)throws Exception{
        need(live!=null,"PUBLIC_HISTORY_CURRENT_CENSUS_REQUIRED");live.requireDedicatedEmpty(target);
        return new HistoryContext(raw,target,live.allIds,null,began,Math.min(deadline,began+1500),now);
    }
    static HistoryContext currentRetainedPhysicalContext(String raw,String activities,ProfileInstallation target,
            long began,long deadline,long now)throws Exception{
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        Set<Integer> attached=PublicOwnGroupPhysicalFence.currentActivityTaskIds(activities,census,target);
        census.requireHistoryCandidatesDetached(attached);
        return new HistoryContext(raw,target,attached,null,began,Math.min(deadline,began+1500),now);
    }
    /** This factory does not replace any enclosing request/owned-ID/display
     * checks. Callers return it only after those original checks have succeeded.
     * Old samples without complete membership keep the strict raw-only path. */
    static HistoryContext recordedContext(JSONObject sample,ProfileInstallation target)throws Exception{
        need(sample!=null&&target!=null,"PUBLIC_HISTORY_SAMPLE_CONTEXT_REQUIRED");
        JSONObject live=sample.getJSONObject("live");
        if(!live.has("all_task_ids"))return null;
        long roots=fragmentNumber(live,"root_count"),leaves=fragmentNumber(live,"leaf_count");
        need(Boolean.TRUE.equals(live.get("complete"))&&roots>0&&roots<=ProfileTaskPolicy.MAX_ROOTS
                &&leaves>=0&&leaves<=ProfileTaskPolicy.MAX_LEAVES&&ProfileIdentity.hash(live.getString("snapshot_sha256"))
                &&fragmentNumber(live,"target_user_id")==target.profile.userId
                &&live.getJSONArray("target_task_ids").length()==0,"PUBLIC_HISTORY_SAMPLE_LIVE_CONTEXT");
        JSONArray ids=live.getJSONArray("all_task_ids");Set<Integer> attached=new LinkedHashSet<Integer>();
        need(ids.length()>=roots&&ids.length()<=roots+leaves,"PUBLIC_HISTORY_SAMPLE_LIVE_MEMBERSHIP");
        for(int i=0;i<ids.length();i++){
            Object value=ids.get(i);need(value instanceof Integer||value instanceof Long,"PUBLIC_HISTORY_SAMPLE_LIVE_ID");
            long id=((Number)value).longValue();
            need(id>0&&id<=Integer.MAX_VALUE&&attached.add((int)id),"PUBLIC_HISTORY_SAMPLE_LIVE_ID");
        }
        JSONObject recent=sample.getJSONObject("recents");
        if("hepta.public-profile-retained-recent-read.v3".equals(recent.optString("schema"))){
            JSONObject read=recent.getJSONObject("preserved_target_history").getJSONObject("current_observation");
            long began=fragmentNumber(read,"started_elapsed_ms"),now=fragmentNumber(recent,"observed_elapsed_ms"),
                    deadline=fragmentNumber(read,"deadline_elapsed_ms");
            need(began>=fragmentNumber(sample,"started_elapsed_ms")&&now<=fragmentNumber(sample,"finished_elapsed_ms")
                    &&now==fragmentNumber(read,"observed_elapsed_ms"),"PUBLIC_HISTORY_RECORDED_CONTEXT_CLOCK");
            return new HistoryContext(rawEvidence(recent),target,attached,sample,began,deadline,now);
        }
        return new HistoryContext(rawEvidence(recent),target,attached,sample);
    }
    static PublicOwnGroupPhysicalFence.RecentCensus inspectAbsenceRecents(String raw,ProfileInstallation target,HistoryContext context)throws Exception{
        return context==null?PublicOwnGroupPhysicalFence.inspectRecents(raw):context.census(raw,target);
    }
    public static Snapshot absence(String raw,ProfileInstallation target)throws Exception{Snapshot out=new Snapshot(raw,target);out.requireForeign(NONE);return out;}
    /** Full absence for the current physical read. Both untouched raw dumps
     * belong to its original fixed interval; fragment proofs add no authority. */
    static Snapshot currentPhysicalAbsence(String raw,String activities,ProfileInstallation target,
            long started,long deadline,java.util.function.LongSupplier clock)throws Exception{
        return currentPhysicalAbsence(raw,activities,target,started,deadline,clock,null);
    }
    static Snapshot currentPhysicalAbsence(String raw,String activities,ProfileInstallation target,
            long started,long deadline,java.util.function.LongSupplier clock,PublicRetiredForeignObservation.Source source)throws Exception{
        need(clock!=null&&started>=0&&deadline>started,"PUBLIC_HISTORY_PHYSICAL_READ_CONTEXT");
        long checked=clock.getAsLong();
        need(checked>=started&&checked-started<1500&&checked<deadline,"PUBLIC_HISTORY_PHYSICAL_READ_STALE");
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        HistoryContext context=new HistoryContext(raw,target,PublicOwnGroupPhysicalFence.currentActivityTaskIds(activities,census,target),null);
        context.requireCensus(raw,target,census);
        if(ProfileTaskFragments.required(census))census=ProfileTaskFragments.resolveCurrent(census,activities,target,started,deadline,clock);
        ProfileTaskFragments.Read fragments=census.fragmentRead;
        PublicRetiredForeignObservation.Read retained=source!=null&&PublicRetiredForeignObservation.required(census,target)
                ?source.read(census,target,started,deadline,clock,PublicOwnGroupPhysicalFence::inspectHistoryCandidates):null;
        Snapshot out=new Snapshot(raw,target,null,null,null,null,fragments,null,context,null,null,null,retained);out.requireForeign(NONE);
        long finished=clock.getAsLong();
        need((fragments==null||fragments.finished>=checked&&finished>=fragments.finished)
                &&finished>=checked&&finished-started<1500&&finished<deadline,"PUBLIC_HISTORY_PHYSICAL_READ_STALE");
        return out;
    }
    /** Fresh full absence, with an original same-call bounded Activity reader.
     * Unlike currentTargetHistory, this never admits a dormant selected record. */
    static Snapshot currentAbsence(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw);
                PublicDormantRecentRead read=PublicDormantRecentRead.read(raw,parsed,target,live,null,null,null,
                        -1,began,deadline,clock)){
            Snapshot out=new Snapshot(raw,target,null,null,null,read);
            need(out.dormant.isEmpty(),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");out.requireForeign(NONE);read.requireFresh();return out;
        }
    }

    /** A new current empty-root interval. It never reads or advances a failed
     * Baseline, and its private samples carry observation only, not Binder or
     * display-release authority. Every call reparses its complete current raw. */
    static final class PartialPrepareHistory {
        private final Object interval;
        private final ProfileInstallation target;
        private final int root,display;
        private final long deadline,started,finished;
        private final Snapshot snapshot;
        private final List<List<?>> outside;
        private final Thread thread=Thread.currentThread();
        private PartialPrepareHistory(Object interval,String raw,ProfileInstallation target,
                ProfileTaskPolicy.Snapshot live,int root,int display,long started,long deadline,
                java.util.function.LongSupplier clock)throws Exception{
            need(interval!=null&&raw!=null&&target!=null&&live!=null&&root>0&&display>1
                    &&started>=0&&deadline>started&&deadline-started<=10000,
                    "PARTIAL_PREPARE_HISTORY_SCOPE");
            this.interval=interval;this.target=target;this.root=root;this.display=display;
            this.started=started;this.deadline=deadline;
            snapshot=currentAbsence(raw,target,live,started,Math.min(deadline,started+1500),clock);
            snapshot.census.requireHistoryCandidatesDetached(live.allIds);
            need(!snapshot.census.allIds.contains(root),"PARTIAL_PREPARE_ROOT_IN_RECENTS");
            for(PublicOwnGroupPhysicalFence.RecentRecord row:snapshot.census.records.values())
                need(row.root!=root&&row.display!=display,"PARTIAL_PREPARE_DISPLAY_RECENT_PRESENT");
            outside=ProfileTargetForeground.retainedOutside(live,snapshot.census,target,
                    Collections.singleton(root),root);
            finished=clock.getAsLong();
            requireFresh(finished);
        }
        private void requireFresh(long now){
            need(Thread.currentThread()==thread&&now>=finished&&now>=started
                    &&now-started<1500&&now<deadline,"PARTIAL_PREPARE_HISTORY_STALE");
        }
        void requirePair(PartialPrepareHistory later,long now){
            need(later!=null&&Thread.currentThread()==thread&&later.thread==thread
                    &&interval==later.interval&&target.same(later.target)&&root==later.root
                    &&display==later.display&&deadline==later.deadline&&finished<=later.started,
                    "PARTIAL_PREPARE_HISTORY_PAIR_SCOPE");
            later.requireFresh(now);
            snapshot.sameProtectedHistory(later.snapshot,NONE,(now-started)/1000+2);
            need(outside.equals(later.outside),"PARTIAL_PREPARE_OUTSIDE_TASK_CHANGED");
        }
        void requireFinalLive(ProfileTaskPolicy.Snapshot live,long now){
            requireFresh(now);
            snapshot.census.requireHistoryCandidatesDetached(live.allIds);
            need(outside.equals(ProfileTargetForeground.retainedOutside(live,snapshot.census,target,
                    Collections.singleton(root),root)),"PARTIAL_PREPARE_FINAL_OUTSIDE_CHANGED");
        }
        String rawSha256(){return snapshot.census.rawSha256;}
        String outsideSha256(){return ProfileIdentity.sha(new JSONArray(outside).toString());}
    }
    static PartialPrepareHistory partialPrepareAbsence(Object interval,String raw,ProfileInstallation target,
            ProfileTaskPolicy.Snapshot live,int root,int display,long began,long deadline,
            java.util.function.LongSupplier clock)throws Exception{
        return new PartialPrepareHistory(interval,raw,target,live,root,display,began,deadline,clock);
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
    static String verifiedRawText(JSONObject value,ProfileInstallation target)throws Exception{
        return verifiedRawText(value,target,null);
    }
    static String verifiedRawText(JSONObject value,ProfileInstallation target,HistoryContext context)throws Exception{
        Snapshot snapshot=replayAbsence(value,target,context);
        need(canonical(value).equals(canonical(new JSONObject(snapshot.evidence()))),"PUBLIC_HISTORY_EVIDENCE_DIFFERS");
        return snapshot.raw;
    }
    /** One validate invocation owns these already replayed immutable facts.
     * No token is serialized or reused by another invocation or thread. The
     * original JSON and enclosing sample context are rechecked at every use. */
    static final class EvidenceValidation implements AutoCloseable {
        private final ProfileInstallation target;
        private final Thread thread=Thread.currentThread();
        private boolean closed;
        private EvidenceValidation(ProfileInstallation target){
            need(target!=null,"PUBLIC_HISTORY_TARGET");this.target=target;
        }
        private void active(){need(!closed&&Thread.currentThread()==thread,"PUBLIC_HISTORY_VERIFIED_LIFETIME");}
        VerifiedEvidence verify(JSONObject value,HistoryContext context)throws Exception{
            active();need(value!=null,"PUBLIC_HISTORY_EVIDENCE_MISSING");
            String original=canonical(value);
            Snapshot snapshot=replayAbsence(value,target,context);
            need(original.equals(canonical(value))&&original.equals(canonical(new JSONObject(snapshot.evidence()))),
                    "PUBLIC_HISTORY_EVIDENCE_DIFFERS");
            // Preserve the original per-sample comparison against itself,
            // including all foreign/retained/history/zero-age predicates.
            snapshot.requireSame(snapshot,0);
            VerifiedEvidence verified=new VerifiedEvidence(this,value,context,original,snapshot);
            require(verified);return verified;
        }
        private void require(VerifiedEvidence value)throws Exception{
            active();need(value!=null&&value.owner==this&&target.same(value.snapshot.target),"PUBLIC_HISTORY_VERIFIED_SCOPE");
            need(value.original.equals(canonical(value.evidence)),"PUBLIC_HISTORY_EVIDENCE_DIFFERS");
            if(value.context!=null)value.context.requireEvidence(value.evidence,target);
        }
        String raw(VerifiedEvidence value)throws Exception{require(value);return value.snapshot.raw;}
        void requireSame(VerifiedEvidence first,VerifiedEvidence last,long maxAgeAdvanceSeconds)throws Exception{
            require(first);require(last);first.snapshot.requireSame(last.snapshot,maxAgeAdvanceSeconds);
        }
        @Override public void close(){active();closed=true;}
    }
    static final class VerifiedEvidence {
        private final EvidenceValidation owner;
        private final JSONObject evidence;
        private final HistoryContext context;
        private final String original;
        private final Snapshot snapshot;
        private VerifiedEvidence(EvidenceValidation owner,JSONObject evidence,HistoryContext context,String original,Snapshot snapshot){
            this.owner=owner;this.evidence=evidence;this.context=context;this.original=original;this.snapshot=snapshot;
        }
    }
    static EvidenceValidation evidenceValidation(ProfileInstallation target){return new EvidenceValidation(target);}
    /** Current recovery observation made with real fresh PM and full live
     * census. The original journal may only restrict it, never grant a task. */
    static Snapshot currentSelectedRecovery(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
            long began,long deadline,java.util.function.LongSupplier clock,SelectedUnassignedRecents.Original original)throws Exception{
        need(original!=null&&original.target.same(target),"UNASSIGNED_RECOVERY_ORIGINAL_REQUIRED");
        SelectedUnassignedRecents current=SelectedUnassignedRecents.current(target,live);
        original.requireCurrentLaunch(current);
        Snapshot out=currentSelectedHistory(raw,target,live,began,deadline,clock,current);
        long observed=((Number)out.currentReadEvidence.get("read_observed_elapsed_ms")).longValue();
        requireSelectedOriginal(out,original,live.allIds,observed);return out;
    }
    private static void requireSelectedOriginal(Snapshot out,SelectedUnassignedRecents.Original original,
            Set<Integer> attached,long observed)throws Exception{
        need(original!=null&&out.target.same(original.target)&&!out.dormant.isEmpty()
                &&Collections.disjoint(original.owned,attached)&&Collections.disjoint(original.owned,out.census.allIds),
                "UNASSIGNED_RECOVERY_OWNED_ID_PRESENT");
        original.requireCurrent(new JSONObject(out.evidence()),observed);
        need(original.protectedHash.equals(ProfileIdentity.sha(out.protectedHistory(original.owned))),
                "UNASSIGNED_RECOVERY_ORIGINAL_HISTORY_CHANGED");
    }
    /** Full recorded sample replay. This result is explicitly barred from live
     * Baseline and physical admission; both old absence entry points stay strict. */
    static Snapshot replaySelectedRecovery(JSONObject sample,ProfileInstallation target,HistoryContext context,
            long deadline,SelectedUnassignedRecents.Original original)throws Exception{
        need(sample!=null&&context!=null&&original!=null,"UNASSIGNED_REPLAY_CONTEXT_REQUIRED");
        JSONObject value=sample.getJSONObject("recents");context.requireEvidence(value,target);
        String raw=rawEvidence(value);
        SelectedUnassignedRecents.Recorded selected=SelectedUnassignedRecents.recorded(value,target,raw,context.attached,
                fragmentNumber(sample,"started_elapsed_ms"),fragmentNumber(sample,"finished_elapsed_ms"),deadline);
        ProfileTaskFragments.Read fragments=null;PublicRetiredForeignObservation.Read retired=null;String encoded=null;
        if(value.has("fragment_activity_read")){
            JSONObject f=value.getJSONObject("fragment_activity_read");Object activities=f.get("raw_deflate_base64");
            need(activities instanceof String,"PUBLIC_HISTORY_FRAGMENT_RAW_TYPE");
            fragments=ProfileTaskFragments.recorded((String)activities,ProfileIdentity.sha(raw),target,
                    fragmentNumber(f,"read_started_elapsed_ms"),fragmentNumber(f,"read_finished_elapsed_ms"),
                    fragmentNumber(f,"operation_deadline_elapsed_ms"));
            need(canonical(f).equals(canonical(new JSONObject(fragments.evidence()))),"PUBLIC_HISTORY_FRAGMENT_EVIDENCE_DIFFERS");
            if(value.has("foreign_retained_read")){
                PublicOwnGroupPhysicalFence.RecentCensus parsed=ProfileTaskFragments.replay(context.census(raw,target),fragments,target);
                retired=PublicRetiredForeignObservation.recorded(value.getJSONObject("foreign_retained_read"),target,parsed);
            }
            encoded=value.getString("raw_deflate_base64");
        }
        Snapshot out=new Snapshot(raw,target,null,null,null,null,fragments,encoded,context,null,null,null,retired,null,selected);
        out.requireForeign(NONE);
        need(canonical(value).equals(canonical(new JSONObject(out.evidence()))),"UNASSIGNED_REPLAY_EVIDENCE_DIFFERS");
        requireSelectedOriginal(out,original,context.attached,selected.observed);return out;
    }
    static void requireSameSelectedRecovery(Snapshot first,Snapshot last,long maxAge){
        need(first!=null&&last!=null&&first.recordedSelected&&last.recordedSelected,"UNASSIGNED_REPLAY_PAIR_REQUIRED");
        first.sameProtectedHistory(last,NONE,maxAge);
    }

    /** Reconstruct every fragment/Activity/process identity from both complete
     * raw dumps. Supplied flags/hashes cannot construct a trusted classification. */
    private static Snapshot replayAbsence(JSONObject value,ProfileInstallation target)throws Exception{
        return replayAbsence(value,target,null);
    }
    private static Snapshot replayAbsence(JSONObject value,ProfileInstallation target,HistoryContext context)throws Exception{
        if(context!=null)context.requireEvidence(value,target);
        String raw=rawEvidence(value);
        if(!value.has("fragment_activity_read")){
            if(context==null)return absence(raw,target);
            Snapshot out=new Snapshot(raw,target,null,null,null,null,null,null,context);out.requireForeign(NONE);return out;
        }
        JSONObject fragment=value.getJSONObject("fragment_activity_read");Object activities=fragment.get("raw_deflate_base64");
        need(activities instanceof String,"PUBLIC_HISTORY_FRAGMENT_RAW_TYPE");
        ProfileTaskFragments.Read read=ProfileTaskFragments.recorded((String)activities,ProfileIdentity.sha(raw),target,
                fragmentNumber(fragment,"read_started_elapsed_ms"),fragmentNumber(fragment,"read_finished_elapsed_ms"),
                fragmentNumber(fragment,"operation_deadline_elapsed_ms"));
        need(canonical(fragment).equals(canonical(new JSONObject(read.evidence()))),"PUBLIC_HISTORY_FRAGMENT_EVIDENCE_DIFFERS");
        PublicRetiredForeignObservation.Read retained=null;
        if(value.has("foreign_retained_read")){
            PublicOwnGroupPhysicalFence.RecentCensus parsed=ProfileTaskFragments.replay(inspectAbsenceRecents(raw,target,context),read,target);
            retained=PublicRetiredForeignObservation.recorded(value.getJSONObject("foreign_retained_read"),target,parsed);
        }
        Snapshot out=new Snapshot(raw,target,null,null,null,null,read,value.getString("raw_deflate_base64"),context,null,null,null,retained);out.requireForeign(NONE);return out;
    }
    /** Reparse both complete raw inputs. No serialized flag or hash substitutes for a census. */
    public static void requireSameEvidence(JSONObject first,JSONObject last,ProfileInstallation target)throws Exception{
        requireSameEvidence(first,last,target,Long.MAX_VALUE);
    }
    public static void requireSameEvidence(JSONObject first,JSONObject last,ProfileInstallation target,long maxAgeAdvanceSeconds)throws Exception{
        requireSameEvidence(first,last,target,maxAgeAdvanceSeconds,null,null);
    }
    static void requireSameEvidence(JSONObject first,JSONObject last,ProfileInstallation target,long maxAgeAdvanceSeconds,
            HistoryContext firstContext,HistoryContext lastContext)throws Exception{
        need(first!=null&&last!=null,"PUBLIC_HISTORY_EVIDENCE_MISSING");
        Snapshot a=replayAbsence(first,target,firstContext),b=replayAbsence(last,target,lastContext);
        need(canonical(first).equals(canonical(new JSONObject(a.evidence())))&&canonical(last).equals(canonical(new JSONObject(b.evidence()))),"PUBLIC_HISTORY_EVIDENCE_DIFFERS");
        a.requireSame(b,maxAgeAdvanceSeconds);
    }
    /** Business current-absence interval: preserve every nonphysical or unresolved
     * record and each surviving physical task identity. Unrelated user-0 physical
     * presentation can advance while the user continues using the main screens. */
    public static void requireSameRecoveryEvidence(JSONObject first,JSONObject last,ProfileInstallation target,long maxAgeAdvanceSeconds)throws Exception{
        requireSameRecoveryEvidence(first,last,target,maxAgeAdvanceSeconds,null,null);
    }
    static void requireSameRecoveryEvidence(JSONObject first,JSONObject last,ProfileInstallation target,long maxAgeAdvanceSeconds,
            HistoryContext firstContext,HistoryContext lastContext)throws Exception{
        need(first!=null&&last!=null,"PUBLIC_HISTORY_EVIDENCE_MISSING");
        Snapshot a=replayAbsence(first,target,firstContext),b=replayAbsence(last,target,lastContext);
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
        return retainedRecoveryEvidence(raw,scope,now,null);
    }
    static JSONObject retainedRecoveryEvidence(String raw,RetainedLiveRecovery.Scope scope,long now,HistoryContext context)throws Exception{
        need(scope!=null,"PUBLIC_HISTORY_RETAINED_SCOPE");
        RetainedRecentIdentity id=scope.recent;
        if(id.monotonicPreservedHistory()){
            need(context!=null,"PUBLIC_HISTORY_CURRENT_CONTEXT_REQUIRED");id=context.currentRecent(raw,id,now);
        }
        Snapshot s=new Snapshot(raw,id.target,null,null,id,null,null,null,context);
        need(context!=null||s.census.historyCandidateIds().isEmpty(),"PUBLIC_HISTORY_SAMPLE_CONTEXT_REQUIRED");
        Set<Integer> owned=new LinkedHashSet<Integer>(Arrays.asList(id.root,id.leaf));s.requireForeign(owned);
        boolean present=id.requireCensus(s.census),preserved=scope.preservesTargetHistory();
        if(preserved)id.requireProtectedCensus(s.census,now);
        JSONObject result=new JSONObject().put("schema",id.monotonicPreservedHistory()?"hepta.public-profile-retained-recent-read.v3":preserved?"hepta.public-profile-retained-recent-read.v2"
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
        requireSameRetainedRecoveryEvidence(first,last,scope,age,null,null);
    }
    static void requireSameRetainedRecoveryEvidence(JSONObject first,JSONObject last,RetainedLiveRecovery.Scope scope,long age,
            HistoryContext firstContext,HistoryContext lastContext)throws Exception{
        need(first!=null&&last!=null&&scope!=null&&age>=0,"PUBLIC_HISTORY_RETAINED_EVIDENCE");
        RetainedRecentIdentity id=scope.recent;
        if(firstContext!=null)firstContext.requireEvidence(first,id.target);
        if(lastContext!=null)lastContext.requireEvidence(last,id.target);
        String ar=first.getString("raw_text"),br=last.getString("raw_text");
        long before=scope.preservesTargetHistory()?PublicProfileBusinessAbsenceRecovery.number(first,"observed_elapsed_ms"):-1,
                after=scope.preservesTargetHistory()?PublicProfileBusinessAbsenceRecovery.number(last,"observed_elapsed_ms"):-1;
        if(scope.preservesTargetHistory())need(before>=scope.recent.preserved.observedAt&&after>=before
                &&(age>=Long.MAX_VALUE/1000||after-before<=age*1000),"PUBLIC_HISTORY_RETAINED_CURRENT_CLOCK");
        need(canonical(first).equals(canonical(retainedRecoveryEvidence(ar,scope,before,firstContext)))
                &&canonical(last).equals(canonical(retainedRecoveryEvidence(br,scope,after,lastContext))),"PUBLIC_HISTORY_RETAINED_EVIDENCE_DIFFERS");
        RetainedRecentIdentity firstId=id,lastId=id;
        if(id.monotonicPreservedHistory()){
            need(firstContext!=null&&lastContext!=null,"PUBLIC_HISTORY_CURRENT_CONTEXT_REQUIRED");
            firstId=firstContext.currentRecent(ar,id,before);lastId=lastContext.currentRecent(br,id,after);
        }
        Snapshot a=new Snapshot(ar,id.target,null,null,firstId,null,null,null,firstContext),
                b=new Snapshot(br,id.target,null,null,lastId,null,null,null,lastContext);
        Set<Integer> owned=new LinkedHashSet<Integer>(Arrays.asList(id.root,id.leaf));
        a.requireForeign(owned);b.requireForeign(owned);
        Set<Integer> compare=new LinkedHashSet<Integer>(owned);
        if(id.monotonicPreservedHistory()){
            PreservedTargetRecents.requireMonotonic(firstId.preserved,lastId.preserved);
            compare.addAll(lastId.preserved.absentIds());
        }
        a.sameProtectedHistory(b,compare,age);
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
    /** Typed current observation only. The old Baseline and its failure latch
     * remain unchanged while this separate effect interval is examined. */
    static final class DetachedObservation {
        private final Snapshot snapshot;
        private final Set<Integer> ids;
        private final ProfileOwnedTask.DetachedRecentRead read;
        private DetachedObservation(ProfileOwnedTask.DetachedRecentRead read)throws Exception{
            read.requireCurrent(read.target,android.os.SystemClock.elapsedRealtime());
            this.read=read;
            ids=Collections.unmodifiableSet(new LinkedHashSet<Integer>(Arrays.asList(read.original.root,read.original.leaf)));
            snapshot=new Snapshot(read.raw,read.target,null,null,null,null,null,null,null,read);
            snapshot.requireForeign(ids);
        }
        String protectedSha256(){return ProfileIdentity.sha(snapshot.protectedHistory(ids));}
        List<List<?>> outside(ProfileTaskPolicy.Snapshot live,int root){
            snapshot.census.requireHistoryCandidatesDetached(live.allIds);
            return ProfileTargetForeground.retainedOutside(live,snapshot.census,snapshot.target,ids,root);
        }
        void requireSame(DetachedObservation next,long maxAge){
            need(next!=null&&ids.equals(next.ids),"OWNED_RECENT_HISTORY_SCOPE");
            snapshot.sameProtectedHistory(next.snapshot,ids,maxAge);
        }
        void requireCurrentRaw(String raw,ProfileTaskPolicy.Snapshot live,ProfileOwnedTask.DetachedRecentRead current,long now)throws Exception{
            need(current==read,"OWNED_RECENT_HISTORY_READ_REPLACED");current.requireCurrent(current.target,now);
            Snapshot next=new Snapshot(raw,current.target,null,null,null,null,null,null,null,current);
            next.requireForeign(ids);snapshot.sameProtectedHistory(next,ids,(now-current.started)/1000+2);
            need(outside(live,current.original.root).equals(ProfileTargetForeground.retainedOutside(
                    live,next.census,next.target,ids,current.original.root)),"OWNED_RECENT_FINAL_OUTSIDE_CHANGED");
        }
    }
    static DetachedObservation ownedDetachedObservation(ProfileOwnedTask.DetachedRecentRead read)throws Exception{
        need(read!=null,"OWNED_RECENT_TYPED_HISTORY_REQUIRED");return new DetachedObservation(read);
    }
    private static boolean detachedShape(Snapshot snapshot,Row row,int ownerUid){
        if(row==null)return false;
        PublicOwnGroupPhysicalFence.RecentRecord r=row.fact;
        return r.user==10&&r.uid/100000==10&&r.uid%100000>=10000&&r.uid!=snapshot.target.fullUid&&r.uid!=ownerUid
                &&r.display==-1&&r.root==r.task&&!row.visible&&!row.hasTask&&!snapshot.census.hiddenLabels.containsKey(r.task)
                &&"[]".equals(row.activities)
                &&component(r.base)&&component(r.activity)&&r.base.split("/",2)[0].equals(r.activity.split("/",2)[0])
                &&!r.base.startsWith(PublicRetiredForeignObservation.OWNER+"/")&&!r.base.startsWith(snapshot.target.packageName+"/")
                &&optional("^    autoRemoveRecents=([^\\r\\n]*)$",row.body).equals("false isPersistable=true activityType=0")
                &&optional("^    isTrimmable=([^\\r\\n]*)$",row.body).equals("true isForceHidden=false isForceExcludedFromRecents=false")
                &&optional("^    mHasBeenVisible=([^\\r\\n]*)$",row.body).equals("false")
                &&optional("^    isPerceptible=([^\\r\\n]*)$",row.body).equals("false")
                &&optional("^    hasChildPipActivity=([^\\r\\n]*)$",row.body).equals("false")
                &&!Pattern.compile("(?m)^\\s*mRootProcess=").matcher(row.body).find();
    }
    private static Set<Integer> detachedEligibleIds(Snapshot s,int ownerUid){
        Set<Integer> ids=new LinkedHashSet<Integer>();for(Row row:s.rows.values())if(detachedShape(s,row,ownerUid))ids.add(row.fact.task);
        return ids;
    }
    /** Future ordinary General sessions only. Unsupported histories keep the
     * existing strict policy. A failed complete join is not downgraded. */
    static Baseline ordinaryGeneralBaseline(Snapshot admitted,PublicOwnGroupPolicy.Scope scope,
            long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
        need(scope!=null&&clock!=null&&scope.targetSha256.equals(admitted.target.sha256),"DETACHED_HISTORY_GENERAL_SCOPE");
        Set<Integer> candidates=detachedEligibleIds(admitted,scope.appUid);
        if(!admitted.dormant.isEmpty()||!admitted.selectedLaunchEvidence.isEmpty()||admitted.census.requiresRetiredRead()
                ||admitted.census.retainedForeign!=null||candidates.size()!=1)return new Baseline(admitted,clock.getAsLong());
        int id=candidates.iterator().next();Row row=admitted.rows.get(id);
        // historyCandidateIds is only the omitted-Visible provisional domain.
        // A complete Visible section already parses the same detached record.
        // No other unresolved candidate is admitted by this separate join.
        if(!Collections.singleton(id).containsAll(admitted.census.historyCandidateIds()))return new Baseline(admitted,clock.getAsLong());
        if(!detachedShape(admitted,row,scope.appUid))return new Baseline(admitted,clock.getAsLong());
        PublicDetachedHistoryJoin read=PublicDetachedHistoryJoin.capture(admitted.raw,admitted.target,scope,id,row.fact.token,began,deadline,clock);
        JSONObject bytes=read.data();long published=clock.getAsLong();
        need(published>=GeneralAppContract.number(bytes,"finished_elapsed_ms")&&published-began<1500
                &&published<GeneralAppContract.number(bytes,"deadline_elapsed_ms"),"DETACHED_HISTORY_BASELINE_DEADLINE");
        Baseline result=new Baseline(admitted,published);
        result.detachedScope=scope;result.detachedId=id;result.detachedToken=row.fact.token;
        result.detachedFirst=result.detachedLast=bytes;
        long ready=clock.getAsLong();need(ready>=published&&ready-began<1500&&ready<GeneralAppContract.number(bytes,"deadline_elapsed_ms"),
                "DETACHED_HISTORY_BASELINE_DEADLINE");return result;
    }
    /** Replay is evidence-only. It does not create a live context, action
     * capability, owner set, or a recoverable baseline. */
    private static Snapshot detachedRecorded(JSONObject read,ProfileInstallation target,PublicOwnGroupPolicy.Scope scope,
            int id,String token)throws Exception{
        Set<Integer> attached=PublicDetachedHistoryJoin.validate(read,target,scope,id,token);
        String raw=read.getString("recents");
        HistoryContext context=new HistoryContext(raw,target,attached,null);
        Snapshot result=new Snapshot(raw,target,null,null,null,null,null,null,context);
        need(result.dormant.isEmpty()&&result.selectedLaunchEvidence.isEmpty()&&!result.census.requiresRetiredRead()
                &&result.census.retainedForeign==null,"DETACHED_HISTORY_REPLAY_DOMAIN");return result;
    }
    private static Set<Integer> detachedIds(JSONArray a)throws Exception{
        need(a.length()<=4096,"DETACHED_HISTORY_ID_BOUND");Set<Integer> ids=new LinkedHashSet<Integer>();
        for(int i=0;i<a.length();i++){Object value=a.get(i);need(value instanceof Integer||value instanceof Long,"DETACHED_HISTORY_ID_TYPE");
            long id=((Number)value).longValue();need(id>0&&id<=Integer.MAX_VALUE&&ids.add((int)id),"DETACHED_HISTORY_ID");}return ids;
    }
    /** Only callers that already validated the original normal-General close
     * or completed-General origin may use this proof. Independent current
     * absence, model cleanup, scope retirement and action guards remain separate. */
    public static void requireDetachedHistoryCustody(JSONObject h,ProfileInstallation target,PublicOwnGroupPolicy.Scope scope,
            Set<Integer> expectedOwned,long observed)throws Exception{
        GeneralAppContract.keys(h,"schema","target_sha256","foreign_dormant_history_preserved","nonphysical_history_preserved",
                "history_refusal_latched","history_refusal_reason","history_preservation_scope","physical_history_frozen",
                "unrelated_physical_history_changes_observed","recents_presentation_changes_observed","protected_history_sha256",
                "current_protected_history_sha256","baseline_elapsed_ms","current_elapsed_ms","baseline_raw_sha256","current_raw_sha256",
                "nonowned_history_sha256","baseline_task_ids","owned_task_ids","owned_target_absent","serialized_task_ids_grant_authority",
                "remaining_nonphysical_history_preserved","remaining_protected_history_sha256","current_remaining_protected_history_sha256",
                "detached_absent_ids","loss_actor","system_trimming_established","agent_causation_established","foreign_removal_authority","detached_loss_archive");
        need(DETACHED_CUSTODY.equals(h.getString("schema"))&&target.sha256.equals(h.getString("target_sha256"))
                &&scope.targetSha256.equals(target.sha256)&&expectedOwned!=null&&expectedOwned.size()>=2
                &&"nonphysical_except_one_proven_detached_loss".equals(h.getString("history_preservation_scope")),"DETACHED_HISTORY_CUSTODY_DOMAIN");
        for(String key:new String[]{"history_refusal_latched","foreign_dormant_history_preserved","nonphysical_history_preserved","physical_history_frozen",
                "serialized_task_ids_grant_authority","system_trimming_established","agent_causation_established","foreign_removal_authority"})
            need(Boolean.FALSE.equals(h.get(key)),"DETACHED_HISTORY_FALSE_CLAIM");
        for(String key:new String[]{"owned_target_absent","remaining_nonphysical_history_preserved"})need(Boolean.TRUE.equals(h.get(key)),"DETACHED_HISTORY_INCOMPLETE");
        need(h.get("history_refusal_reason")==JSONObject.NULL&&"unknown".equals(h.getString("loss_actor"))
                &&h.get("unrelated_physical_history_changes_observed") instanceof Boolean&&h.get("recents_presentation_changes_observed") instanceof Boolean,
                "DETACHED_HISTORY_FLAGS");
        Set<Integer> baseline=detachedIds(h.getJSONArray("baseline_task_ids")),own=detachedIds(h.getJSONArray("owned_task_ids")),lost=detachedIds(h.getJSONArray("detached_absent_ids"));
        need(own.equals(expectedOwned)&&Collections.disjoint(baseline,own)&&lost.size()==1&&baseline.containsAll(lost)
                &&Collections.disjoint(lost,own),"DETACHED_HISTORY_MEMBERSHIP");int id=lost.iterator().next();
        JSONObject a=PublicDetachedHistoryJoin.unpack(h.getJSONObject("detached_loss_archive"));
        GeneralAppContract.keys(a,"schema","detached_task_id","detached_task_token","first","loss_before","loss_after","current");
        need("hepta.public-detached-history-archive.v1".equals(a.getString("schema"))&&GeneralAppContract.number(a,"detached_task_id")==id,"DETACHED_HISTORY_ARCHIVE_DOMAIN");
        String token=a.getString("detached_task_token");
        Snapshot first=detachedRecorded(a.getJSONObject("first"),target,scope,id,token),prior=detachedRecorded(a.getJSONObject("loss_before"),target,scope,id,token),
                removed=detachedRecorded(a.getJSONObject("loss_after"),target,scope,id,token),current=detachedRecorded(a.getJSONObject("current"),target,scope,id,token);
        need(first.census.allIds.equals(baseline)&&detachedEligibleIds(first,scope.appUid).equals(Collections.singleton(id))
                &&detachedEligibleIds(prior,scope.appUid).equals(Collections.singleton(id))
                &&Collections.singleton(id).containsAll(first.census.historyCandidateIds())
                &&Collections.singleton(id).containsAll(prior.census.historyCandidateIds())
                &&detachedShape(first,first.rows.get(id),scope.appUid)&&detachedShape(prior,prior.rows.get(id),scope.appUid)
                &&first.rows.get(id).fact.token.equals(token)&&prior.rows.get(id).fact.token.equals(token)
                &&!removed.census.allIds.contains(id)&&!current.census.allIds.contains(id),"DETACHED_HISTORY_SHAPE_OR_REAPPEARANCE");
        for(Snapshot x:new Snapshot[]{first,prior,removed,current}){
            x.requireForeign(own);for(Map.Entry<Integer,String> t:x.tokens.entrySet())need(t.getKey()==id||!token.equals(t.getValue()),"DETACHED_HISTORY_TOKEN_REUSED");
        }
        long before=GeneralAppContract.number(h,"baseline_elapsed_ms"),after=GeneralAppContract.number(h,"current_elapsed_ms"),
                firstTime=GeneralAppContract.number(a.getJSONObject("first"),"finished_elapsed_ms"),
                priorTime=GeneralAppContract.number(a.getJSONObject("loss_before"),"finished_elapsed_ms"),
                removedTime=GeneralAppContract.number(a.getJSONObject("loss_after"),"finished_elapsed_ms"),
                currentTime=GeneralAppContract.number(a.getJSONObject("current"),"finished_elapsed_ms");
        need(before>=firstTime&&before<GeneralAppContract.number(a.getJSONObject("first"),"deadline_elapsed_ms")
                &&before>=scope.createdElapsedMs&&before<=after&&before<=GeneralAppContract.number(a.getJSONObject("loss_after"),"started_elapsed_ms")
                &&priorTime>=firstTime&&removedTime>=priorTime&&currentTime>=removedTime&&after>=currentTime
                &&after<GeneralAppContract.number(a.getJSONObject("current"),"deadline_elapsed_ms")
                &&after<=observed&&after<scope.expiresElapsedMs,"DETACHED_HISTORY_CLOCK");
        String[] ordered={"first","loss_before","loss_after","current"};
        for(int index=1;index<ordered.length;index++){
            JSONObject previous=a.getJSONObject(ordered[index-1]),next=a.getJSONObject(ordered[index]);
            if(!canonical(previous).equals(canonical(next)))
                need(GeneralAppContract.number(previous,"finished_elapsed_ms")<=GeneralAppContract.number(next,"started_elapsed_ms")
                        &&(index!=1||before<=GeneralAppContract.number(next,"started_elapsed_ms")),"DETACHED_HISTORY_JOIN_ORDER");
        }
        first.sameProtectedHistory(prior,own,Baseline.ageBudget(firstTime,priorTime));
        first.sameRemainingHistory(removed,own,id,Baseline.ageBudget(firstTime,removedTime));
        prior.sameRemainingHistory(removed,own,id,Baseline.ageBudget(priorTime,removedTime));
        first.sameRemainingHistory(current,own,id,Baseline.ageBudget(firstTime,currentTime));
        removed.sameRemainingHistory(current,own,id,Baseline.ageBudget(removedTime,currentTime));
        for(int owned:own)need(!current.census.allIds.contains(owned),"DETACHED_HISTORY_OWNED_REMAINS");
        need(first.census.rawSha256.equals(h.getString("baseline_raw_sha256"))&&current.census.rawSha256.equals(h.getString("current_raw_sha256"))
                &&ProfileIdentity.sha(first.history(own)).equals(h.getString("nonowned_history_sha256"))
                &&ProfileIdentity.sha(first.protectedHistory(own)).equals(h.getString("protected_history_sha256"))
                &&ProfileIdentity.sha(current.protectedHistory(own)).equals(h.getString("current_protected_history_sha256"))
                &&ProfileIdentity.sha(first.remainingHistory(own,id)).equals(h.getString("remaining_protected_history_sha256"))
                &&ProfileIdentity.sha(current.remainingHistory(own,id)).equals(h.getString("current_remaining_protected_history_sha256"))
                &&h.getString("remaining_protected_history_sha256").equals(h.getString("current_remaining_protected_history_sha256")),"DETACHED_HISTORY_DIGEST");
    }
    public static final class Baseline implements ProfileOwnedTask.PublicRecentHistory {
        private final Snapshot first;private Snapshot last;private final Set<Integer> originalIds;
        private final Set<String> originalTokens;private final Map<Integer,String> ownedTokens=new LinkedHashMap<Integer,String>();
        private final Map<Integer,BackgroundOwnedSingleTask.Task> retained=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        private final long firstAt;private long lastAt;private boolean failed,physicalHistoryChanged,presentationChanged;private String failure;
        // Diagnostic state never participates in admission, retained custody, or cleanup.
        static final int FIRST_REFUSAL_DIAGNOSTIC_LIMIT=24576;
        private static final int FIRST_REFUSAL_SCAN_LIMIT=65536;
        private String diagnosticStage="NOT_STARTED",firstRefusalDiagnostic,firstInitializationReadDiagnostic;
        // A typed live proof can identify one rejected initialization event for
        // bounded waiting only. It is never reconstructed from diagnostic JSON.
        private PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead initializationFinishingAnchor;
        private String initializationFinishingActivities;
        private ProfileOwnedTask.PhysicalPresentationReadChanged physicalPending,physicalOffer;
        private boolean physicalReadOffered,physicalReplacementEntered;
        private Map<String,Object> physicalReadDiagnostic=Collections.emptyMap();
        private PublicOwnGroupPolicy.Scope detachedScope;
        private int detachedId=-1;private String detachedToken;
        private JSONObject detachedFirst,detachedLast,detachedLossBefore,detachedLossAfter,detachedArchive;
        private boolean detachedLost;
        public Baseline(Snapshot admitted,long elapsed){need(admitted!=null&&!admitted.rejectedProjection&&!admitted.recordedSelected&&elapsed>=0,"PUBLIC_HISTORY_BASELINE_MISSING");
            need(admitted.census.historyCandidateIds().isEmpty()&&!admitted.census.requiresRetiredRead()||!admitted.currentReadEvidence.isEmpty(),"PUBLIC_HISTORY_CURRENT_CANDIDATE_READ_REQUIRED");admitted.requireForeign(NONE);first=admitted;last=admitted;firstAt=lastAt=elapsed;
            need(admitted.selectedLaunchEvidence.isEmpty()||admitted.census.allIds.size()<=SelectedUnassignedRecents.MAX_BASELINE_IDS,
                    "UNASSIGNED_RECENT_BASELINE_ID_BOUND");
            originalIds=Collections.unmodifiableSet(new LinkedHashSet<Integer>(admitted.census.allIds));originalTokens=Collections.unmodifiableSet(new HashSet<String>(admitted.tokens.values()));}
        @Override public synchronized boolean currentDormantHistory(){return first.selectedLaunchEvidence.isEmpty()&&!first.dormant.isEmpty();}
        @Override public synchronized boolean currentUnassignedHistory(){return !first.selectedLaunchEvidence.isEmpty();}
        private boolean preservedSelectedHistory(){return currentDormantHistory()||currentUnassignedHistory();}
        synchronized Snapshot currentPreservedOrAbsent(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot live,
                long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
            return currentUnassignedHistory()?currentSelectedHistory(raw,target,live,began,deadline,clock,first.selectedUnassigned)
                    :currentDormantHistory()?currentTargetHistory(raw,target,live,began,deadline,clock)
                    :currentAbsence(raw,target,live,began,deadline,clock);
        }
        @Override public synchronized boolean requiresCurrentRead(){return detachedScope!=null||preservedSelectedHistory()||first.census.fragmentRead!=null||!first.census.historyCandidateIds().isEmpty()||first.census.requiresRetiredRead();}
        public synchronized Set<Integer> originalIds(){return originalIds;}
        /** Read-only comparison for a never-launched General custodian. Unlike
         * normal observation this cannot clear/advance a failed baseline or
         * alter its first-refusal diagnostics. No task identity is invented. */
        synchronized void requireUnlaunchedRetiredAbsence(Snapshot current,ProfileInstallation target,long elapsed){
            need(current!=null&&first.target.same(target)&&current.target.same(target)
                    &&retained.isEmpty()&&ownedTokens.isEmpty()&&elapsed>=lastAt,
                    "GENERAL_ABSENCE_ORIGINAL_HISTORY_SCOPE");
            first.sameProtectedHistory(current,NONE,(elapsed-firstAt)/1000+2);
            last.sameProtectedHistory(current,NONE,(elapsed-lastAt)/1000+2);
        }
        static void requireUnlaunchedCurrentPair(Snapshot before,Snapshot after,long maxAgeAdvance){
            need(before!=null&&after!=null&&before.target.same(after.target)
                    &&before.dormant.isEmpty()&&after.dormant.isEmpty(),"GENERAL_ABSENCE_HISTORY_PAIR_SCOPE");
            before.requireForeign(NONE);after.requireForeign(NONE);
            before.sameProtectedHistory(after,NONE,maxAgeAdvance);
        }
        @Override public synchronized RetainedRecentIdentity originalGeneralBackIdentity(ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display)throws Exception{
            need(first.target.same(target)&&target.profile.userId==10&&target.profile.parentUserId==0
                    &&!preservedSelectedHistory()&&root!=null&&leaf!=null&&display>1
                    &&!originalIds.contains(root.id)&&!originalIds.contains(leaf.id),"OWNED_BACK_ORIGINAL_HISTORY_SCOPE");
            for(BackgroundOwnedSingleTask.Task current:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                BackgroundOwnedSingleTask.Task saved=retained.get(current.id);
                need(saved!=null&&saved.user==current.user&&saved.uid==current.uid&&saved.parent==current.parent
                        &&saved.display==display&&Objects.equals(saved.token,current.token),"OWNED_BACK_ORIGINAL_BINDER_MISSING");
            }
            RetainedRecentIdentity value=RetainedRecentIdentity.original(target,root,leaf,display,ownedTokens);
            need(value!=null,"OWNED_BACK_ORIGINAL_DUMP_IDENTITY");return value;
        }
        @Override public synchronized RetainedRecentIdentity originalOwnedDetachedIdentity(ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display)throws Exception{
            need(first.target.same(target)&&target instanceof ProfileTarget&&ProfileTarget.CTRIP.equals(target.packageName)
                    &&!preservedSelectedHistory()&&root!=null&&leaf!=null&&display>1
                    &&!originalIds.contains(root.id)&&!originalIds.contains(leaf.id),"OWNED_RECENT_ORIGINAL_HISTORY_SCOPE");
            for(BackgroundOwnedSingleTask.Task current:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                BackgroundOwnedSingleTask.Task saved=retained.get(current.id);
                need(saved!=null&&saved.user==current.user&&saved.uid==current.uid&&saved.parent==current.parent
                        &&saved.display==display&&Objects.equals(saved.token,current.token),
                        "OWNED_RECENT_ORIGINAL_BINDER_MISSING");
            }
            return RetainedRecentIdentity.original(target,root,leaf,display,ownedTokens);
        }
        @Override public synchronized boolean retainedOwnershipRecorded(ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display)throws Exception{
            need(first.target.same(target)&&root!=null&&leaf!=null&&display>1,"PUBLIC_RETAINED_HISTORY_SCOPE");
            boolean complete=true;
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                BackgroundOwnedSingleTask.Task pinned=retained.get(task.id);complete&=pinned!=null;
                need(pinned==null||pinned.user==task.user&&pinned.uid==task.uid&&pinned.parent==task.parent
                        &&pinned.display==display&&Objects.equals(pinned.token,task.token),
                        "PUBLIC_RETAINED_ORIGINAL_BINDER_CHANGED");
            }
            return complete;
        }
        public synchronized Set<Integer> observedIds(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(last.census.allIds));}
        synchronized ContactsCleanupHistory beginContactsCleanup(ContactsReadOnlyGroup.Read read)throws Exception{
            read.requireRetirement(this);need(first.target.same(read.plan().selected),"CONTACTS_RETAINED_HISTORY_SELECTED_TARGET");
            return new ContactsCleanupHistory(this,read);
        }
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            return beginRetainedCleanup(raw,target,root,leaf,display,elapsed,null);
        }
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed,
                PublicOwnGroupPhysicalFence.OwnedPair owned)throws Exception{
            need(!currentUnassignedHistory(),"UNASSIGNED_RETAINED_COMPLETE_CURRENT_READ_REQUIRED");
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
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed,
                PublicOwnGroupPhysicalFence.OwnedPair owned,ProfileTaskPolicy.Snapshot live,long began,long deadline)throws Exception{
            need(first.target.same(target)&&root!=null&&leaf!=null&&display>1&&elapsed>=lastAt,"PUBLIC_RETAINED_HISTORY_SCOPE");
            // Read-only access to the original admissions. Neither failed nor the
            // old baseline/current observations are cleared or advanced here.
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                BackgroundOwnedSingleTask.Task pinned=retained.get(task.id);
                need(pinned!=null&&pinned.user==task.user&&pinned.uid==task.uid&&pinned.parent==task.parent
                        &&pinned.display==display&&Objects.equals(pinned.token,task.token),"PUBLIC_RETAINED_ORIGINAL_BINDER_MISSING");
            }
            PreservedTargetRecents preserved=currentUnassignedHistory()?PreservedTargetRecents.retirementUnassigned(target,
                    new JSONArray(first.dormantEvidence()),originalIds,new LinkedHashSet<Integer>(Arrays.asList(root.id,leaf.id)),
                    display,firstAt,first.selectedUnassigned):currentDormantHistory()?PreservedTargetRecents.retirement(target,
                    new JSONArray(first.dormantEvidence()),originalIds,new LinkedHashSet<Integer>(Arrays.asList(root.id,leaf.id)),
                    display,firstAt):null;
            return new CleanupHistory(raw,target,root,leaf,display,elapsed,ownedTokens,owned,preserved,live,began,deadline);
        }
        /** The owner captured a new launch's actual child before its first
         * scoped observation. Establish only this cleanup interval's recents
         * labels from a new complete live pair; never advance business history. */
        @Override public synchronized ProfileOwnedTask.RetainedRecentHistory beginRetainedCleanup(String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed,
                PublicOwnGroupPhysicalFence.OwnedPair owned,ProfileTaskPolicy.Snapshot live,long began,long deadline,
                ProfileOwnedTask.RetirementFirstClaim claim)throws Exception{
            if(claim==null)return beginRetainedCleanup(raw,target,root,leaf,display,elapsed,owned,live,began,deadline);
            claim.require(this,target,root,leaf,display);
            need(first.target.same(target)&&live!=null&&display>1&&elapsed>=lastAt
                    &&began>=0&&elapsed>=began&&elapsed-began<1500&&elapsed<deadline,
                    "PUBLIC_RETAINED_FIRST_CLAIM_SCOPE");
            Set<Integer> ids=new LinkedHashSet<Integer>(Arrays.asList(root.id,leaf.id));
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                need(!originalIds.contains(task.id),"PUBLIC_RETAINED_FIRST_CLAIM_PREEXISTED");
                BackgroundOwnedSingleTask.Task pinned=retained.get(task.id);
                need(pinned==null||pinned.user==task.user&&pinned.uid==task.uid&&pinned.parent==task.parent
                        &&pinned.display==display&&Objects.equals(pinned.token,task.token),
                        "PUBLIC_RETAINED_ORIGINAL_BINDER_CHANGED");
            }
            if(owned!=null){
                need(owned.global==live&&owned.target.same(target)&&owned.display==display,
                        "PUBLIC_RETAINED_FIRST_CLAIM_LIVE_SCOPE");
                claim.require(this,target,owned.root,owned.leaf,display);
            }else{
                live.requireDedicatedEmpty(target);need(!live.allIds.contains(leaf.id),
                        "PUBLIC_RETAINED_FIRST_CLAIM_LEAF_UNLOCATED");
            }
            // This temporary full parse only extracts candidate labels. The
            // returned CleanupHistory below must complete the fresh foreign
            // joins before any label or cleanup authority leaves this method.
            final Snapshot current;
            try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                if(currentUnassignedHistory()){
                    try(PublicDormantRecentRead read=PublicDormantRecentRead.readSelected(raw,parsed,target,live,
                            owned==null?null:root,owned==null?null:leaf,null,owned==null?-1:display,
                            began,deadline,()->elapsed,false,false,first.selectedUnassigned)){
                        current=new Snapshot(raw,target,parsed,owned,null,read);read.requireFresh();
                    }
                }else current=new Snapshot(raw,target,parsed,owned);
            }
            Map<Integer,String> intervalTokens=new LinkedHashMap<Integer,String>(ownedTokens);
            for(BackgroundOwnedSingleTask.Task task:new BackgroundOwnedSingleTask.Task[]{root,leaf}){
                PublicOwnGroupPhysicalFence.RecentRecord row=current.census.records.get(task.id);
                String token=current.tokens.get(task.id);
                if(token!=null){
                    // A current real pair is mandatory for the first label.
                    // A detached record or a hidden label cannot recreate it.
                    need(owned!=null&&row!=null&&row.user==task.user&&row.uid==task.uid&&row.display==display
                            &&row.root==(task.parent<0?task.id:task.parent),
                            "PUBLIC_RETAINED_FIRST_CLAIM_RECENT_TUPLE");
                    if(task==leaf)need(targetPackage(row.base,target)&&targetPackage(row.activity,target),
                            "PUBLIC_RETAINED_FIRST_CLAIM_RECENT_PACKAGE");
                    need(!originalTokens.contains(token),"PUBLIC_RETAINED_FIRST_CLAIM_TOKEN_PREEXISTED");
                    String old=intervalTokens.get(task.id);
                    need(old==null||old.equals(token),"PUBLIC_RETAINED_RECENT_TOKEN_CHANGED");
                    for(Map.Entry<Integer,String> entry:intervalTokens.entrySet())
                        need(entry.getKey()==task.id||!entry.getValue().equals(token),"PUBLIC_RETAINED_TOKEN_REUSED");
                    intervalTokens.put(task.id,token);
                }
            }
            PreservedTargetRecents preserved=currentUnassignedHistory()?PreservedTargetRecents.retirementUnassigned(target,
                    new JSONArray(first.dormantEvidence()),originalIds,ids,display,firstAt,first.selectedUnassigned)
                    :currentDormantHistory()?PreservedTargetRecents.retirement(target,
                    new JSONArray(first.dormantEvidence()),originalIds,ids,display,firstAt):null;
            // CleanupHistory repeats the full tuple/foreign/recents validation
            // and pins these labels for every following sample and effect.
            ProfileOwnedTask.RetainedRecentHistory result=new CleanupHistory(raw,target,root,leaf,display,elapsed,
                    intervalTokens,owned,preserved,live,began,deadline);
            claim.require(this,target,root,leaf,display);return result;
        }
        public synchronized void requireTargetAbsent(String raw,ProfileInstallation target,long elapsed)throws Exception{
            Snapshot next=null;
            try{need(physicalPending==null,"PUBLIC_HISTORY_PHYSICAL_REPLACEMENT_PENDING");need(!requiresCurrentRead(),"PUBLIC_HISTORY_CURRENT_READ_UNBOUND");diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="ABSENCE_CENSUS";
                next=absence(raw,target);observeHistory(next,NONE,elapsed);}
            catch(Exception error){latchFirstRefusal(error,raw,target,null,null,-1,elapsed,"require_target_absent",next,NONE);throw error;}
        }
        synchronized void requireCurrentTargetAbsent(String raw,ProfileInstallation target,ProfileTaskPolicy.Snapshot global,
                long began,long deadline,java.util.function.LongSupplier clock)throws Exception{
            Snapshot next=null;long elapsed=clock.getAsLong();
            try{need(physicalPending==null,"PUBLIC_HISTORY_PHYSICAL_REPLACEMENT_PENDING");diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="CURRENT_DORMANT_ABSENCE_CENSUS";
                next=currentUnassignedHistory()?currentSelectedHistory(raw,target,global,began,deadline,clock,first.selectedUnassigned)
                        :currentTargetHistory(raw,target,global,began,deadline,clock);
                for(int id:retained.keySet())need(!next.census.allIds.contains(id),"PUBLIC_HISTORY_OWNED_TARGET_RECENT_REMAINS");
                elapsed=clock.getAsLong();observeDetachedHistory(next,NONE,elapsed,began,deadline,clock);
            }catch(Exception error){latchFirstRefusal(error,raw,target,null,null,-1,elapsed,"require_current_target_absent",next,NONE);throw error;}
        }
        @Override public synchronized void observeCurrentParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,
                long began,long deadline,java.util.function.LongSupplier clock,boolean initialization)throws Exception{
            need(requiresCurrentRead()&&parsed!=null&&global!=null&&clock!=null,"PUBLIC_HISTORY_CURRENT_OBSERVATION_REQUIRED");
            observe(raw,target,root,leaf,display,clock.getAsLong(),parsed,global,permission,initialization,began,deadline,clock);
        }
        public synchronized void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,null);
        }
        @Override public synchronized void observeParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,long elapsed)throws Exception{
            need(parsed!=null,"PUBLIC_HISTORY_OBSERVATION_MISSING");observe(raw,target,root,leaf,display,elapsed,parsed);
        }
        @Override public synchronized void observeOwnedParsed(String raw,ProfileTaskPolicy.Recents.Observation parsed,
                ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            need(parsed!=null&&global!=null,"PUBLIC_HISTORY_OWNED_OBSERVATION_MISSING");
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission);
        }
        @Override public synchronized void observeInitializationOwnedParsed(String raw,
                ProfileTaskPolicy.Recents.Observation parsed,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                ProfileTaskPolicy.Snapshot global,ProfilePermissionTransient.Proof permission,int display,long elapsed)throws Exception{
            need(parsed!=null&&global!=null,"PUBLIC_HISTORY_OWNED_OBSERVATION_MISSING");
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,true);
        }
        private void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,null,null);
        }
        private void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,false);
        }
        private void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,boolean initializationProbe)throws Exception{
            observe(raw,target,root,leaf,display,elapsed,parsed,global,permission,initializationProbe,-1,-1,null);
        }
        /** Same protected-history comparisons, with a separately closed two-
         * installation owner. No additional ID can be supplied by JSON. */
        synchronized void observeContacts(ContactsReadOnlyGroup.Read read)throws Exception{
            Snapshot next=null;Set<Integer> own=read.ownedIds();long elapsed=read.began;
            try{
                read.fresh();requireCurrent(elapsed);need(first.target.same(read.plan().selected),"CONTACTS_HISTORY_SELECTED_TARGET");
                next=contactsSnapshot(read);PublicOwnGroupPhysicalFence.RecentCensus current=next.census;
                for(Map.Entry<Integer,BackgroundOwnedSingleTask.Task> entry:read.retainedTasks().entrySet()){
                    BackgroundOwnedSingleTask.Task t=entry.getValue();boolean leaf=read.isMember(t.id);
                    ProfileInstallation identity=leaf?read.plan().member(t.uid,t.intentComponent):first.target;
                    claim(t,identity,leaf,read.display());
                    String token=next.tokens.get(t.id);
                    if(token!=null){need(!originalTokens.contains(token),"CONTACTS_HISTORY_TOKEN_PREEXISTED");
                        String prior=ownedTokens.get(t.id);need(prior==null?next.census.records.containsKey(t.id):prior.equals(token),"CONTACTS_HISTORY_TOKEN_CHANGED");
                        for(Map.Entry<Integer,String> old:ownedTokens.entrySet())need(old.getKey()==t.id||!old.getValue().equals(token),"CONTACTS_HISTORY_TOKEN_REUSED");
                        ownedTokens.put(t.id,token);
                    }
                }
                for(PublicOwnGroupPhysicalFence.RecentRecord row:current.records.values())if(!own.contains(row.task))
                    need(row.display!=read.display()&&!own.contains(row.root)&&!ownedTokens.containsValue(row.token),"CONTACTS_HISTORY_FOREIGN_ON_DISPLAY");
                next.requireForeign(own);elapsed=read.owner.platform.now();read.fresh();observeHistory(next,own,elapsed);
            }catch(Exception error){latchFirstRefusal(error,read.raw,first.target,read.currentRoot,null,read.display(),elapsed,
                    "contacts-readonly",next,own);throw error;}
        }
        private void observe(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long elapsed,ProfileTaskPolicy.Recents.Observation parsed,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,boolean initializationProbe,long began,long deadline,
                java.util.function.LongSupplier clock)throws Exception{
            Snapshot next=null;Set<Integer> own=new LinkedHashSet<Integer>();
            try{
            diagnosticStage="CURRENT";requireCurrent(elapsed);diagnosticStage="CUSTODY_SCOPE";
            need(first.target.same(target)&&display>1,"PUBLIC_HISTORY_CUSTODY_SCOPE");
            if(physicalPending!=null){
                need(!physicalReplacementEntered&&!initializationProbe&&clock!=null,
                        "PUBLIC_HISTORY_PHYSICAL_REPLACEMENT_EXHAUSTED");
                physicalReplacementEntered=true;
                physicalPending.requireReplacement(target,root,leaf,display,began,deadline,clock.getAsLong());
            }
            diagnosticStage="CENSUS";
            PublicOwnGroupPhysicalFence.OwnedPair pair;
            if(requiresCurrentRead()){
                need(clock!=null&&global!=null&&began>=0&&deadline>began,"PUBLIC_HISTORY_CURRENT_READ_UNBOUND");
                try(PublicDormantRecentRead current=currentUnassignedHistory()
                        ?PublicDormantRecentRead.readSelected(raw,parsed,target,global,root,leaf,permission,display,
                                began,deadline,clock,initializationProbe,false,first.selectedUnassigned)
                        :PublicDormantRecentRead.read(raw,parsed,target,global,root,leaf,
                                permission,display,began,deadline,clock,initializationProbe)){
                    pair=current.pair;next=new Snapshot(raw,target,null,null,null,current);
                    if(!preservedSelectedHistory())need(next.dormant.isEmpty(),"PUBLIC_HISTORY_TARGET_RECENT_PRESENT");
                }
            }else{
                pair=global==null||raw.contains(VISIBLE)?null
                        :initializationProbe?PublicOwnGroupPhysicalFence.ownedInitializationHistoryPair(
                                target,global,root,leaf,display,permission,elapsed)
                        :PublicOwnGroupPhysicalFence.ownedPair(target,global,root,leaf,display,permission,elapsed);
                next=new Snapshot(raw,target,parsed,pair);
            }
            if(initializationProbe&&pair!=null&&(pair.hasRejectedGlobalRead()||pair.hasRejectedChainRead())){
                diagnosticStage="INITIALIZATION_PAIR_READ_CHECK";
                requireInitializationPairSample(next,target,root,leaf,display,elapsed,own);
                if(pair.hasRejectedChainRead()&&clock!=null)need(clock.getAsLong()>=elapsed&&clock.getAsLong()-began<1500
                        &&clock.getAsLong()<deadline,"PUBLIC_HISTORY_INITIALIZATION_LAUNCH_READ_STALE");
                diagnosticStage="INITIALIZATION_PAIR_SAMPLE_CHECKED";
                if(pair.hasRejectedChainRead())throw pair.rejectedHistoryChainRead();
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
            diagnosticStage="FOREIGN_POLICY";next.requireForeign(own);observeDetachedHistory(next,own,elapsed,began,deadline,clock);
            if(physicalPending!=null){physicalPending=null;recordPhysicalRead("STRICT_REPLACEMENT_COMPLETED",true);}
            }catch(Exception error){
                if(!initializationProbe&&!failed&&!physicalReadOffered&&physicalPending==null
                        &&"CENSUS".equals(diagnosticStage)&&error instanceof ProfileTaskFragments.CurrentReadChanged){
                    try{
                        ProfileOwnedTask.PhysicalPresentationReadChanged changed=classifyPhysicalRead(
                                (ProfileTaskFragments.CurrentReadChanged)error,raw,target,root,leaf,global,permission,
                                display,began,deadline,clock);
                        physicalReadOffered=true;physicalPending=physicalOffer=changed;recordPhysicalRead("REJECTED_AWAITING_ONE_COMPLETE_READ",false);
                        throw changed;
                    }catch(ProfileOwnedTask.PhysicalPresentationReadChanged changed){throw changed;}
                    catch(Exception notProved){error.addSuppressed(notProved);}
                }
                if(initializationProbe&&error instanceof PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged
                        &&firstInitializationReadDiagnostic==null&&"INITIALIZATION_PAIR_SAMPLE_CHECKED".equals(diagnosticStage)){
                    PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged changed=
                            (PublicOwnGroupPhysicalFence.OwnedGlobalPairReadChanged)error;
                    need(changed.root==root&&changed.leaf==leaf,"PUBLIC_HISTORY_INITIALIZATION_PAIR_CHANGED");
                    captureInitializationRead(error,raw,target,root,leaf,display,elapsed,null,changed.facts);
                    if(firstInitializationReadDiagnostic!=null)
                        throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                }
                if(initializationProbe&&error instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch
                        &&firstInitializationReadDiagnostic==null&&"INITIALIZATION_PAIR_SAMPLE_CHECKED".equals(diagnosticStage)){
                    PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch changed=
                            (PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch)error;
                    need(changed.root==root&&changed.leaf==leaf,"PUBLIC_HISTORY_INITIALIZATION_PAIR_CHANGED");
                    captureInitializationRead(error,raw,target,root,leaf,display,elapsed,null,changed.facts);
                    if(firstInitializationReadDiagnostic!=null)
                        throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                }
                if(initializationProbe&&error instanceof PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead
                        &&"CENSUS".equals(diagnosticStage)){
                    PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead changed=
                            (PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead)error;
                    // The current proof and TaskInfo objects are from this read;
                    // the first proof below identifies only a rejected event.
                    need(changed.root==root&&changed.leaf==leaf&&changed.permission==permission,
                            "PUBLIC_HISTORY_INITIALIZATION_PAIR_CHANGED");
                    if(firstInitializationReadDiagnostic==null){
                        captureInitializationRead(error,raw,target,root,leaf,display,elapsed,changed.activityRecord);
                        if(firstInitializationReadDiagnostic!=null){
                            if(permission!=null){
                                initializationFinishingActivities=finishingActivities(raw,leaf.id);
                                initializationFinishingAnchor=changed;
                            }
                            throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                        }
                    }else if(sameFinishingEvent(changed,raw)){
                        // TaskInfo may have lost the permission top while the
                        // identical finishing Recents chain is still present.
                        // Do not claim, commit, accept or reset this rejected read.
                        throw new ProfileOwnedTask.InitializationRecentReadChanged(root,leaf,error);
                    }
                }
                latchFirstRefusal(error,raw,target,root,leaf,display,elapsed,"observe",next,own);throw error;
            }
        }
        private ProfileOwnedTask.PhysicalPresentationReadChanged classifyPhysicalRead(
                ProfileTaskFragments.CurrentReadChanged rejected,String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,ProfileTaskPolicy.Snapshot global,
                ProfilePermissionTransient.Proof permission,int display,long began,long deadline,
                java.util.function.LongSupplier clock)throws Exception{
            need(clock!=null&&global!=null&&first.target.same(target)&&display>1,"PUBLIC_HISTORY_PHYSICAL_REJECTION_SCOPE");
            long now=clock.getAsLong();Set<Integer> own=new LinkedHashSet<Integer>();
            need((root==null)==(leaf==null),"PUBLIC_HISTORY_PHYSICAL_REJECTION_PARTIAL_OWNER");
            if(root!=null){own.add(root.id);own.add(leaf.id);}
            PublicOwnGroupPhysicalFence.RecentCensus joined=rejected.proveUnrelated(last.census,target,global,own,began,deadline,now);
            need(joined.rawSha256.equals(ProfileIdentity.sha(raw)),"PUBLIC_HISTORY_PHYSICAL_REJECTION_RAW_CHANGED");
            joined.requireHistoryCandidatesDetached(global.allIds);
            ProfileTaskPolicy.Snapshot scoped=global.forCurrentTargetPhysical(target,joined);
            if(root==null){
                need(permission==null,"PUBLIC_HISTORY_PHYSICAL_REJECTION_PERMISSION_UNBOUND");scoped.requireDedicatedEmpty(target);
                for(ProfileTaskPolicy.Root value:scoped.roots)need(value.display!=display,"PUBLIC_HISTORY_FOREIGN_ON_OWNED_DISPLAY");
            }else PublicOwnGroupPhysicalFence.ownedPair(target,scoped,root,leaf,display,permission,now);
            for(int id:last.dormant.keySet())need(!global.allIds.contains(id),"PUBLIC_HISTORY_PHYSICAL_DORMANT_ATTACHED");
            Snapshot projection=new Snapshot(raw,target,null,null,null,null,null,null,null,null,joined,last);
            if(root!=null){
                own.clear();requireInitializationPairSample(projection,target,root,leaf,display,now,own);
            }else{
                for(PublicOwnGroupPhysicalFence.RecentRecord row:joined.records.values())
                    need(row.display!=display,"PUBLIC_HISTORY_FOREIGN_ON_OWNED_DISPLAY");
                projection.requireForeign(NONE);first.sameProtectedHistory(projection,NONE,ageBudget(firstAt,now));
                last.sameProtectedHistory(projection,NONE,ageBudget(lastAt,now));
            }
            need(clock.getAsLong()>=now&&clock.getAsLong()-began<1500&&clock.getAsLong()<deadline,
                    "PUBLIC_HISTORY_PHYSICAL_REJECTION_STALE");
            return new ProfileOwnedTask.PhysicalPresentationReadChanged(this,target,root,leaf,display,began,deadline,rejected);
        }
        private void recordPhysicalRead(String stage,boolean complete){
            Map<String,Object> out=new LinkedHashMap<String,Object>(physicalReadDiagnostic);
            if(physicalPending!=null)out.putAll(physicalPending.facts);
            out.put("stage",stage);out.put("replacement_complete",complete);out.put("lifetime_offer_used",physicalReadOffered);
            out.put("old_history_latch_cleared",false);out.put("input_replayed",false);out.put("deadline_extended",false);
            out.put("provides_cleanup_or_input_authority",false);physicalReadDiagnostic=Collections.unmodifiableMap(out);
        }
        @Override public synchronized void refusePhysicalPresentation(ProfileOwnedTask.PhysicalPresentationReadChanged rejected,
                Exception reason,long now){
            if(failed)return;
            need(rejected!=null&&physicalOffer==rejected&&rejected.history==this,"PUBLIC_HISTORY_PHYSICAL_REJECTION_REBOUND");
            latchFirstRefusal(reason,last.raw,first.target,rejected.root,rejected.leaf,rejected.display,now,
                    "physical_read_replacement_not_admitted",null,NONE);
        }
        private boolean sameFinishingEvent(PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead changed,String raw){
            PublicOwnGroupPhysicalFence.FinishingOwnedRecentRead first=initializationFinishingAnchor;
            return first!=null&&first.permission!=null&&changed!=null
                    &&first.activityRecord.equals(changed.activityRecord)
                    &&sameFinishingTask(first.root,changed.root)&&sameFinishingTask(first.leaf,changed.leaf)
                    &&initializationFinishingActivities.equals(finishingActivities(raw,changed.leaf.id));
        }
        private static boolean sameFinishingTask(BackgroundOwnedSingleTask.Task first,BackgroundOwnedSingleTask.Task next){
            return first!=null&&next!=null&&first.id==next.id&&first.display==next.display
                    &&first.user==next.user&&first.parent==next.parent&&first.uid==next.uid
                    &&Objects.equals(first.token,next.token);
        }
        /** Extract only from an already rejected, fully parsed membership input.
         * Existing exact section/header/Activities grammar pins the complete
         * owned chain, including all suffixes and any records after the token.
         * This comparison can reject or wait; it cannot create a census. */
        private static String finishingActivities(String raw,int leafId){
            int begin=raw.indexOf(INTERNAL),end=raw.indexOf(VISIBLE);
            need(begin>=0&&begin==raw.lastIndexOf(INTERNAL)
                    &&(end<0||end>begin&&end==raw.lastIndexOf(VISIBLE)),"PUBLIC_HISTORY_FINISHING_SECTIONS");
            String internal=raw.substring(begin+INTERNAL.length(),end<0?raw.length():end);
            List<Matcher> heads=matches(HEAD,internal);String value=null;
            for(int i=0;i<heads.size();i++)if(decimal(heads.get(i).group(4))==leafId){
                need(value==null,"PUBLIC_HISTORY_FINISHING_DUPLICATE");
                String body=internal.substring(heads.get(i).end(),i+1<heads.size()?heads.get(i+1).start():internal.length());
                value=one("^    Activities=(\\[[^\\r\\n]*\\])$",body,"PUBLIC_HISTORY_FINISHING_ACTIVITIES").group(1);
            }
            need(value!=null,"PUBLIC_HISTORY_FINISHING_ROW_MISSING");return value;
        }
        /** A rejected sample never mutates retained custody, owned tokens, last,
         * failure state, or either protected baseline. The replacement must pass
         * the original strict path under the owner's existing one-read budget. */
        private void requireInitializationPairSample(Snapshot next,ProfileInstallation target,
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
            need(detachedScope==null,"DETACHED_HISTORY_CURRENT_JOIN_REQUIRED");
            need(next!=null&&!next.rejectedProjection,"PUBLIC_HISTORY_REJECTED_PROJECTION_NOT_ADMISSION");
            diagnosticStage="BASELINE_COMPARE";first.sameProtectedHistory(next,own,ageBudget(firstAt,elapsed));
            diagnosticStage="LAST_COMPARE";last.sameProtectedHistory(next,own,ageBudget(lastAt,elapsed));
            physicalHistoryChanged|=!last.physicalHistory(own).equals(next.physicalHistory(own));
            presentationChanged|=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
            last=next;lastAt=elapsed;
        }
        private void observeDetachedHistory(Snapshot next,Set<Integer> own,long elapsed,long began,long deadline,
                java.util.function.LongSupplier clock)throws Exception{
            if(detachedScope==null){observeHistory(next,own,elapsed);return;}
            need(next!=null&&!next.rejectedProjection&&clock!=null&&began>=0,"DETACHED_HISTORY_CURRENT_JOIN_REQUIRED");
            PublicDetachedHistoryJoin live=PublicDetachedHistoryJoin.capture(next.raw,first.target,detachedScope,detachedId,detachedToken,began,deadline,clock);
            compareDetachedHistory(next,own,clock.getAsLong(),live,clock);
        }
        private void compareDetachedHistory(Snapshot next,Set<Integer> own,long elapsed,PublicDetachedHistoryJoin live,
                java.util.function.LongSupplier clock)throws Exception{
            need(live!=null&&detachedScope!=null,"DETACHED_HISTORY_CURRENT_JOIN_REQUIRED");
            JSONObject read=live.data();PublicDetachedHistoryJoin.validate(read,first.target,detachedScope,detachedId,detachedToken);
            need(next.raw.equals(read.getString("recents"))&&elapsed>=GeneralAppContract.number(read,"finished_elapsed_ms")
                    &&elapsed<GeneralAppContract.number(read,"deadline_elapsed_ms")
                    &&GeneralAppContract.number(read,"started_elapsed_ms")>=lastAt,"DETACHED_HISTORY_CURRENT_JOIN_REBOUND");
            requireCurrent(elapsed);
            boolean absent=!next.census.allIds.contains(detachedId);
            need(!detachedLost||absent,"DETACHED_HISTORY_REAPPEARED");
            for(Map.Entry<Integer,String> row:next.tokens.entrySet())need(row.getKey()==detachedId||!detachedToken.equals(row.getValue()),"DETACHED_HISTORY_TOKEN_REUSED");
            JSONObject archive=null,beforeLoss=detachedLossBefore,afterLoss=detachedLossAfter;
            if(absent){
                // Only an actual retained root/leaf pair may enter this new
                // ordinary General domain. Never admit an unlaunched close.
                need(retained.size()>=2&&!retained.containsKey(detachedId),"DETACHED_HISTORY_OWNED_PAIR_REQUIRED");
                if(!detachedLost){
                    need(detachedShape(last,last.rows.get(detachedId),detachedScope.appUid),"DETACHED_HISTORY_PRIOR_NOT_DETACHED");
                    beforeLoss=detachedLast;afterLoss=read;
                }
                diagnosticStage="BASELINE_COMPARE";first.sameRemainingHistory(next,own,detachedId,ageBudget(firstAt,elapsed));
                diagnosticStage="LAST_COMPARE";last.sameRemainingHistory(next,own,detachedId,ageBudget(lastAt,elapsed));
                archive=PublicDetachedHistoryJoin.pack(new JSONObject().put("schema","hepta.public-detached-history-archive.v1")
                        .put("detached_task_id",detachedId).put("detached_task_token",detachedToken).put("first",detachedFirst)
                        .put("loss_before",beforeLoss).put("loss_after",afterLoss).put("current",read));
            }else{
                need(detachedShape(next,next.rows.get(detachedId),detachedScope.appUid),"DETACHED_HISTORY_NOT_DETACHED");
                diagnosticStage="BASELINE_COMPARE";first.sameProtectedHistory(next,own,ageBudget(firstAt,elapsed));
                diagnosticStage="LAST_COMPARE";last.sameProtectedHistory(next,own,ageBudget(lastAt,elapsed));
            }
            // Commit only after both original interval comparisons and the
            // bounded complete evidence encoding succeeded. No latch reset.
            boolean physicalChanged=!last.physicalHistory(own).equals(next.physicalHistory(own));
            boolean presentationDelta=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
            long committed=clock.getAsLong(),started=GeneralAppContract.number(read,"started_elapsed_ms");
            need(committed>=elapsed&&committed-started<1500&&committed<GeneralAppContract.number(read,"deadline_elapsed_ms"),
                    "DETACHED_HISTORY_COMMIT_DEADLINE");
            physicalHistoryChanged|=physicalChanged;presentationChanged|=presentationDelta;
            last=next;lastAt=committed;detachedLast=read;
            if(absent){detachedLost=true;detachedLossBefore=beforeLoss;detachedLossAfter=afterLoss;detachedArchive=archive;}
        }
        /** Preserve the rejected initialization sample without committing it or
         * resetting a failed Baseline. This is private diagnostic data only. */
        private void captureInitializationRead(Exception error,String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
                long elapsed,String activityRecord){
            captureInitializationRead(error,raw,target,root,leaf,display,elapsed,activityRecord,null);
        }
        private void captureInitializationRead(Exception error,String raw,ProfileInstallation target,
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
                if(pairMismatch!=null)value.put(error instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch
                        ?"owned_recent_chain_mismatch":"owned_global_pair_mismatch",new JSONObject(pairMismatch));
                firstInitializationReadDiagnostic=value.toString();
                Set<Integer> own=new LinkedHashSet<Integer>();own.add(root.id);own.add(leaf.id);
                value.put("rejected_census",diagnosticCensus(raw,null,own))
                        .put("last_successful_census",diagnosticCensus(last.raw,last,own));
                JSONObject texts=new JSONObject();value.put("raw_texts",texts);
                putDiagnosticRaw(value,texts,"rejected",raw);putDiagnosticRaw(value,texts,"comparison_before",last.raw);
                value.put("raw_pair_complete",texts.has("rejected")&&texts.has("comparison_before"))
                        .put("diagnostic_capture_complete",true);
                preserveDiagnosticRawPair(value,last.raw,raw);
                for(String name:new String[]{"comparison_before","rejected"})
                    if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                        discardFirstRefusalRaw(value,name,"serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    firstInitializationReadDiagnostic=value.toString();
            }catch(Throwable ignored){/* A missing diagnostic cannot authorize a resample. */}
        }
        /** Capture only the first caught failure. A later PREVIOUS_REFUSAL is still
         * thrown, but cannot overwrite its cause or replace the refused census. */
        private void latchFirstRefusal(Exception error,String raw,ProfileInstallation target,
                BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,int display,
                long elapsed,String operation,Snapshot next,Set<Integer> own){
            if(failed)return;
            failed=true;failure=error.getMessage();
            if(physicalPending!=null){recordPhysicalRead("REPLACEMENT_REFUSED_PERMANENTLY",false);physicalPending=null;}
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
                if(error instanceof PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch)
                    value.put("owned_recent_chain_mismatch",new JSONObject(
                            ((PublicOwnGroupPhysicalFence.OwnedRecentChainMismatch)error).facts));
                String role="BASELINE_COMPARE".equals(diagnosticStage)?"baseline":"last_successful";
                Snapshot compared="baseline".equals(role)?first:last;
                value.put("comparison_before_role",role)
                        .put("baseline_census",diagnosticCensus(first.raw,first,own))
                        .put("last_successful_census",diagnosticCensus(last.raw,last,own))
                        .put("rejected_census",diagnosticCensus(raw,next,own));
                appendProtectedRecordDiagnostics(value,compared,next,own);
                JSONObject texts=new JSONObject();value.put("raw_texts",texts);
                putDiagnosticRaw(value,texts,"rejected",raw);
                putDiagnosticRaw(value,texts,"comparison_before",compared.raw);
                value.put("raw_pair_complete",texts.has("rejected")&&texts.has("comparison_before"))
                        .put("diagnostic_capture_complete",true);
                preserveDiagnosticRawPair(value,compared.raw,raw);
                if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    discardFirstRefusalRaw(value,"comparison_before","serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    discardFirstRefusalRaw(value,"rejected","serialized_diagnostic_bound");
                if(value.toString().getBytes(StandardCharsets.UTF_8).length<=FIRST_REFUSAL_DIAGNOSTIC_LIMIT)
                    firstRefusalDiagnostic=value.toString();
            }catch(Throwable ignored){/* The original first refusal remains latched and is rethrown. */}
        }

        /** Private diagnostics from the two already captured Snapshots only.
         * Does not parse a new census, advance history, or grant any authority. */
        private static void appendProtectedRecordDiagnostics(JSONObject value,Snapshot before,Snapshot after,Set<Integer> own){
            try{
                value.put("protected_record_changes",protectedRecordDiagnostics(before,after,own));
            }catch(Throwable ignored){/* Original raw diagnostics and refusal remain decisive. */}
        }
        private static JSONObject protectedRecordDiagnostics(Snapshot before,Snapshot after,Set<Integer> own)throws Exception{
            final int limit=8192,maxRecords=4;
            JSONObject out=new JSONObject().put("schema","hepta.public-profile-history-record-changes.v1")
                    .put("diagnostic_only",true).put("uses_existing_snapshots_only",true)
                    .put("serialized_task_ids_grant_authority",false).put("provides_cleanup_proof",false)
                    .put("allows_input_or_model_resumption",false).put("serialized_limit_bytes",limit)
                    .put("record_limit",maxRecords).put("row_prefix_limit_bytes",4096).put("available",false);
            if(before==null||after==null||own==null)return out.put("unavailable_reason","compared_snapshot_unavailable");
            if(before.raw.length()>FIRST_REFUSAL_SCAN_LIMIT||after.raw.length()>FIRST_REFUSAL_SCAN_LIMIT
                    ||before.raw.getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_SCAN_LIMIT
                    ||after.raw.getBytes(StandardCharsets.UTF_8).length>FIRST_REFUSAL_SCAN_LIMIT)
                return out.put("unavailable_reason","original_raw_scan_bound");
            Set<Integer> bx=before.runtimeExcluded(own),ax=after.runtimeExcluded(own);
            LinkedHashSet<Integer> ids=new LinkedHashSet<Integer>();
            ids.addAll(before.rows.keySet());ids.addAll(before.census.hiddenLabels.keySet());
            ids.addAll(after.rows.keySet());ids.addAll(after.census.hiddenLabels.keySet());
            for(VisibleRow row:before.visible)ids.add(row.id);
            for(VisibleRow row:after.visible)ids.add(row.id);
            List<Integer> removed=new ArrayList<Integer>(),changed=new ArrayList<Integer>(),added=new ArrayList<Integer>();
            for(int id:ids){
                String a=diagnosticRecordProjection(before,id,bx),b=diagnosticRecordProjection(after,id,ax);
                if(a.equals(b))continue;
                if(!a.isEmpty()&&b.isEmpty())removed.add(id);
                else if(a.isEmpty())added.add(id);
                else changed.add(id);
            }
            List<Integer> ordered=new ArrayList<Integer>();ordered.addAll(removed);ordered.addAll(changed);ordered.addAll(added);
            String bp=diagnosticPreamble(before),ap=diagnosticPreamble(after);
            String bo=diagnosticRecordOrder(before,bx),ao=diagnosticRecordOrder(after,ax);
            out.put("available",true)
                    .put("protected_projection_equal",before.protectedHistory(own).equals(after.protectedHistory(own)))
                    .put("protected_preamble_changed",!bp.equals(ap))
                    .put("protected_preamble_before_sha256",ProfileIdentity.sha(bp))
                    .put("protected_preamble_after_sha256",ProfileIdentity.sha(ap))
                    .put("protected_record_order_changed",!bo.equals(ao))
                    .put("protected_order_before_sha256",ProfileIdentity.sha(bo))
                    .put("protected_order_after_sha256",ProfileIdentity.sha(ao))
                    .put("changed_record_count",ordered.size()).put("recorded_count",0)
                    .put("omitted_count",ordered.size()).put("record_list_complete",ordered.isEmpty());
            JSONArray records=new JSONArray();out.put("records",records);
            List<Integer> kept=new ArrayList<Integer>();
            for(int id:ordered){
                if(records.length()>=maxRecords)break;
                JSONObject record=new JSONObject().put("task_id",id)
                        .put("projection_change",removed.contains(id)?"removed":added.contains(id)?"added":"changed")
                        .put("before",diagnosticRecordSide(before,id,bx))
                        .put("after",diagnosticRecordSide(after,id,ax));
                records.put(record);
                if(out.toString().getBytes(StandardCharsets.UTF_8).length>limit){records.remove(records.length()-1);continue;}
                kept.add(id);
            }
            out.put("recorded_count",records.length()).put("omitted_count",ordered.size()-records.length())
                    .put("record_list_complete",records.length()==ordered.size());
            if(records.length()!=ordered.size())out.put("record_omission_reason","record_count_or_serialized_bound");
            // Preserve all admitted identities before using the remaining budget for original row bodies.
            for(int side=0;side<2;side++)for(int i=0;i<kept.size();i++){
                Snapshot snapshot=side==0?before:after;Row row=snapshot.rows.get(kept.get(i));
                if(row==null)continue;
                JSONObject entry=records.getJSONObject(i).getJSONObject(side==0?"before":"after");
                int cap=Math.min(4096,row.body.getBytes(StandardCharsets.UTF_8).length);
                boolean stored=false;
                while(cap>=0){
                    String prefix=diagnosticUtf8Prefix(row.body,cap);
                    boolean complete=prefix.length()==row.body.length();
                    entry.put("row_body_prefix",prefix).put("row_body_prefix_bytes",prefix.getBytes(StandardCharsets.UTF_8).length)
                            .put("row_body_complete",complete);
                    if(complete)entry.remove("row_body_omission_reason");
                    else entry.put("row_body_omission_reason",cap==4096?"row_prefix_bound":"serialized_record_budget");
                    if(out.toString().getBytes(StandardCharsets.UTF_8).length<=limit){stored=true;break;}
                    entry.remove("row_body_prefix");entry.remove("row_body_prefix_bytes");
                    entry.put("row_body_complete",false).put("row_body_omission_reason","serialized_record_budget");
                    if(cap==0)break;cap/=2;
                }
                if(!stored){entry.remove("row_body_prefix");entry.remove("row_body_prefix_bytes");}
            }
            // Optional diagnostics never replace the fixed first-refusal record if even metadata cannot fit.
            if(out.toString().getBytes(StandardCharsets.UTF_8).length>limit)
                return new JSONObject().put("schema","hepta.public-profile-history-record-changes.v1")
                        .put("diagnostic_only",true).put("available",false)
                        .put("unavailable_reason","serialized_record_metadata_bound").put("serialized_limit_bytes",limit)
                        .put("serialized_task_ids_grant_authority",false).put("provides_cleanup_proof",false)
                        .put("allows_input_or_model_resumption",false);
            return out;
        }
        private static JSONObject diagnosticRecordSide(Snapshot snapshot,int id,Set<Integer> excluded)throws Exception{
            Row row=snapshot.rows.get(id);String projection=diagnosticRecordProjection(snapshot,id,excluded);
            JSONObject out=new JSONObject().put("internal_row_present",row!=null)
                    .put("in_protected_projection",!projection.isEmpty())
                    .put("protected_record_sha256",ProfileIdentity.sha(projection));
            String hidden=snapshot.census.hiddenLabels.get(id);
            out.put("hidden_label_present",hidden!=null)
                    .put("hidden_label_sha256",hidden==null?JSONObject.NULL:ProfileIdentity.sha(hidden));
            if(row==null)return out.put("row_body_complete",false).put("row_body_omission_reason","internal_row_absent");
            PublicOwnGroupPhysicalFence.RecentRecord f=row.fact;
            return out.put("task_id",f.task).put("task_token",f.token).put("user_id",f.user).put("full_uid",f.uid)
                    .put("root_task_id",f.root).put("last_display_id",f.display)
                    .put("task_label",f.label).put("base_component",f.base).put("activity_component",f.activity)
                    .put("visible_recent",row.visible).put("visible_has_task",row.visible?Boolean.valueOf(row.hasTask):JSONObject.NULL)
                    .put("last_active_time",row.lastActive).put("inactive_seconds",row.age)
                    .put("row_body_bytes",row.body.getBytes(StandardCharsets.UTF_8).length)
                    .put("row_body_sha256",ProfileIdentity.sha(row.body))
                    .put("stable_body_sha256",ProfileIdentity.sha(row.stable))
                    .put("row_body_complete",false).put("row_body_omission_reason","serialized_record_budget");
        }
        private static String diagnosticRecordProjection(Snapshot snapshot,int id,Set<Integer> excluded){
            if(excluded.contains(id))return "";
            StringBuilder out=new StringBuilder();Row row=snapshot.rows.get(id);
            if(row!=null){append(out,"internal|"+row.fact.label);append(out,snapshot.runtimeStableBody(row));}
            for(VisibleRow value:snapshot.visible)if(value.id==id){append(out,"visible|"+value.id);append(out,value.stable);}
            String hidden=snapshot.census.hiddenLabels.get(id);if(hidden!=null)append(out,"hidden|"+hidden);
            return out.toString();
        }
        private static String diagnosticPreamble(Snapshot snapshot){
            return snapshot.preamble.replaceAll("(?m)^(mFreezeTaskListReordering(?:PendingTimeout)?)=(?:true|false)$","$1=false");
        }
        private static String diagnosticRecordOrder(Snapshot snapshot,Set<Integer> excluded){
            StringBuilder out=new StringBuilder();
            for(int id:snapshot.rows.keySet())if(!excluded.contains(id))append(out,"internal|"+id);
            for(VisibleRow row:snapshot.visible)if(!excluded.contains(row.id))append(out,"visible|"+row.id);
            for(int id:snapshot.census.hiddenLabels.keySet())if(!excluded.contains(id))append(out,"hidden|"+id);
            return out.toString();
        }
        private static String diagnosticUtf8Prefix(String raw,int limit){
            int end=0,bytes=0;
            while(end<raw.length()){
                int next=end+Character.charCount(raw.codePointAt(end));
                int n=raw.substring(end,next).getBytes(StandardCharsets.UTF_8).length;
                if(bytes+n>limit)break;bytes+=n;end=next;
            }
            return raw.substring(0,end);
        }

        /** Lossless diagnostic copy of the original comparison pair. This optional
         * archive is never an input, admission, recovery, or history replacement.
         * Inline raw flags keep their original meaning and original wire bounds. */
        static void preserveDiagnosticRawPair(JSONObject value,String before,String rejected)throws Exception{
            value.put("raw_pair_archive_complete",false);
            if(before==null||rejected==null){
                value.put("raw_pair_archive_omission_reason","raw_missing");return;
            }
            String[] names={"comparison_before","rejected"},raws={before,rejected};
            JSONObject archive=new JSONObject().put("schema","hepta.public-profile-history-raw-archive.v1")
                    .put("codec","zlib-deflate-base64.v1").put("diagnostic_only",true)
                    .put("raw_text_model_input",false).put("provides_cleanup_proof",false)
                    .put("allows_input_or_model_resumption",false)
                    .put("raw_limit_bytes_per_text",FIRST_REFUSAL_SCAN_LIMIT)
                    .put("archive_limit_bytes",8192);
            try{
                for(int i=0;i<raws.length;i++){
                    String raw=raws[i];
                    if(raw.isEmpty()||raw.length()>FIRST_REFUSAL_SCAN_LIMIT){
                        value.put("raw_pair_archive_omission_reason","raw_scan_bound");return;
                    }
                    byte[] bytes=raw.getBytes(StandardCharsets.UTF_8);
                    if(bytes.length>FIRST_REFUSAL_SCAN_LIMIT
                            ||!raw.equals(new String(bytes,StandardCharsets.UTF_8))){
                        value.put("raw_pair_archive_omission_reason","raw_utf8_or_scan_bound");return;
                    }
                    String encoded=ProfileTaskFragments.encode(raw);
                    archive.put(names[i],new JSONObject().put("raw_bytes",bytes.length)
                            .put("raw_sha256",ProfileIdentity.sha(bytes))
                            .put("raw_deflate_base64",encoded));
                }
                if(archive.toString().getBytes(StandardCharsets.UTF_8).length>8192){
                    value.put("raw_pair_archive_omission_reason","serialized_archive_bound");return;
                }
                value.put("raw_pair_archive",archive).put("raw_pair_archive_complete",true);
            }catch(Exception unavailable){
                value.remove("raw_pair_archive");
                value.put("raw_pair_archive_complete",false)
                        .put("raw_pair_archive_omission_reason","lossless_archive_unavailable");
            }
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
        private void claim(BackgroundOwnedSingleTask.Task t,ProfileInstallation target,boolean leaf,int display){
            need(t.id>0&&!originalIds.contains(t.id)&&t.token!=null&&t.display==display
                    &&(leaf?t.user==target.profile.userId&&t.uid==target.fullUid:t.user==0&&t.parent==-1),"PUBLIC_HISTORY_OWNED_CLAIM_INVALID");
            BackgroundOwnedSingleTask.Task old=retained.get(t.id);
            need(old==null||old.user==t.user&&old.uid==t.uid&&old.parent==t.parent&&old.display==t.display&&Objects.equals(old.token,t.token),"PUBLIC_HISTORY_OWNED_BINDER_CHANGED");
            retained.put(t.id,t);
        }
        public synchronized boolean ownedAbsent(){if(failed||physicalPending!=null)return false;for(int id:retained.keySet())if(last.census.allIds.contains(id))return false;return true;}
        public synchronized Map<String,Object> evidence(){Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",currentUnassignedHistory()?SelectedUnassignedRecents.CUSTODY
                    :currentDormantHistory()?"hepta.public-profile-history-custody.v3":"hepta.public-profile-history-custody.v2");
            out.put("target_sha256",first.target.sha256);
            if(preservedSelectedHistory()){
                out.put("target_full_uid",first.target.fullUid);out.put("target_user_id",first.target.profile.userId);
                out.put(currentUnassignedHistory()?"preserved_selected_unassigned_records":"preserved_target_dormant_records",first.dormantEvidence());
                out.put(currentUnassignedHistory()?"current_preserved_selected_unassigned_records":"current_preserved_target_dormant_records",last.dormantEvidence());
                if(currentUnassignedHistory())out.put("selected_unassigned_launch_activity",first.selectedLaunchEvidence);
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
            out.put("owned_target_absent",ownedAbsent());out.put("serialized_task_ids_grant_authority",false);
            if(detachedLost){
                out.put("schema",DETACHED_CUSTODY);out.put("foreign_dormant_history_preserved",false);out.put("nonphysical_history_preserved",false);
                out.put("history_preservation_scope","nonphysical_except_one_proven_detached_loss");out.put("remaining_nonphysical_history_preserved",!failed);
                out.put("remaining_protected_history_sha256",ProfileIdentity.sha(first.remainingHistory(retained.keySet(),detachedId)));
                out.put("current_remaining_protected_history_sha256",ProfileIdentity.sha(last.remainingHistory(retained.keySet(),detachedId)));
                out.put("detached_absent_ids",Collections.singletonList(detachedId));out.put("loss_actor","unknown");
                out.put("system_trimming_established",false);out.put("agent_causation_established",false);out.put("foreign_removal_authority",false);
                try{out.put("detached_loss_archive",new JSONObject(detachedArchive.toString()));}
                catch(Exception error){throw new IllegalArgumentException("DETACHED_HISTORY_ARCHIVE_UNAVAILABLE",error);}
            }
            return Collections.unmodifiableMap(out);}
    }
    /** Rejoin every complete current foreign observation to these exact recents
     * bytes. A prior scoped snapshot/serialized receipt cannot stand in for it. */
    private static Snapshot retainedCurrentSnapshot(String raw,ProfileInstallation target,
            PublicOwnGroupPhysicalFence.OwnedPair pair,RetainedRecentIdentity retained,
            ProfileTaskPolicy.Snapshot live,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
            int display,long began,long deadline)throws Exception{
        final Snapshot first;
        if(pair==null)first=new Snapshot(raw,target,null,null,retained);
        else try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
            first=new Snapshot(raw,target,parsed,pair,retained!=null&&retained.preservesTargetHistory()?retained:null);
        }
        if(!ProfileTaskFragments.required(first.census))return first;
        need(live!=null&&began>=0&&deadline>began,"PUBLIC_RETAINED_CURRENT_READ_UNBOUND");
        java.util.function.LongSupplier clock=android.os.SystemClock::elapsedRealtime;
        PublicRetiredForeignObservation.clock(began,deadline,clock.getAsLong());
        String activities=live.readPhysicalActivities(Math.min(deadline,began+1500));
        PublicOwnGroupPhysicalFence.RecentCensus current=ProfileTaskFragments.resolveCurrent(
                first.census,activities,target,began,deadline,clock);
        current.requireHistoryCandidatesDetached(live.allIds);
        if(PublicRetiredForeignObservation.required(current,target)){
            need(live.hasRetainedReader(),"PUBLIC_RETAINED_CURRENT_READER_UNAVAILABLE");
            PublicRetiredForeignObservation.Read read=live.readRetained(current,target,began,deadline,clock,bracket->{
                if(pair==null)return new Snapshot(bracket,target,null,null,retained).census;
                try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(bracket)){
                    return new Snapshot(bracket,target,parsed,pair,
                            retained!=null&&retained.preservesTargetHistory()?retained:null).census;
                }
            });
            need(read!=null,"PUBLIC_RETAINED_CURRENT_READER_UNAVAILABLE");
            need(read.target.same(target)&&read.started==began&&read.deadline==deadline
                    &&read.finished>=began&&read.finished<=clock.getAsLong()
                    &&read.recentsSha256.equals(current.rawSha256),"PUBLIC_RETAINED_CURRENT_READ_SCOPE");
            read.requireSnapshot(live);read.outsideOwned(root,leaf,display);
            current=current.withRetainedForeign(read);
        }
        current.requireRetiredResolved();
        PublicRetiredForeignObservation.clock(began,deadline,clock.getAsLong());
        return new Snapshot(first,current);
    }
    /** Independent cleanup interval. Fully identified unrelated physical
     * presentation may advance; nonphysical and unresolved history remains
     * protected. The original business refusal is never reset. */
    /** One complete Contacts read, shared by normal observation and the
     * distinct retained interval. It never supplies a serialized authority. */
    private static Snapshot contactsSnapshot(ContactsReadOnlyGroup.Read read)throws Exception{
        read.fresh();ProfileInstallation target=read.plan().selected;Snapshot next;
        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(read.raw)){
            next=new Snapshot(read.raw,target,parsed,null,null,null,null,null,null,null,null,null,null,read);
        }
        PublicOwnGroupPhysicalFence.RecentCensus current=next.census;ProfileTaskPolicy.Snapshot scoped=read.global;
        if(ProfileTaskFragments.required(current)){
            current=ProfileTaskFragments.resolveCurrent(current,read.fullActivities(),target,read.began,read.until,read.owner.platform::now);
        }
        current.requireHistoryCandidatesDetached(read.global.allIds);
        if(PublicRetiredForeignObservation.required(current,target)){
            need(read.global.hasRetainedReader(),"CONTACTS_HISTORY_RETAINED_READER");
            PublicRetiredForeignObservation.Read foreign=read.global.readRetained(current,target,read.began,read.until,
                    read.owner.platform::now,raw->{
                        try(ProfileTaskPolicy.Recents.Observation parsed=ProfileTaskPolicy.Recents.parseObservation(raw)){
                            return PublicOwnGroupPhysicalFence.inspectContactsRecents(raw,parsed,read);
                        }
                    });
            need(foreign!=null,"CONTACTS_HISTORY_RETAINED_READ");foreign.requireSnapshot(read.global);
            for(BackgroundOwnedSingleTask.Task member:read.members.values())foreign.outsideOwned(read.currentRoot,member,read.display());
            if(read.members.isEmpty())foreign.outsideOwned(read.currentRoot,null,read.display());
            current=current.withRetainedForeign(foreign);scoped=scoped.withRetainedForeign(foreign);
        }
        current.requireRetiredResolved();scoped=scoped.forCurrentTargetPhysical(target,current);
        if(current!=next.census)next=new Snapshot(next,current);read.finish(current,scoped);return next;
    }
    /** Current foreign history for a single original Group retirement. The
     * failed normal Baseline is read only: no clear/advance/repair operation. */
    static final class ContactsCleanupHistory {
        private final Baseline original;
        private final ContactsReadOnlyGroup owner;
        private final Set<Integer> ids;
        private final Map<Integer,BackgroundOwnedSingleTask.Task> originals;
        private final Map<Integer,String> tokens=new LinkedHashMap<Integer,String>();
        private final Snapshot first;
        private Snapshot last;
        private final long firstAt;
        private long lastAt;
        private int samples;
        private boolean failed,physicalChanged,presentationChanged;
        private final boolean oldFailed;
        private final String oldEvidence;
        ContactsCleanupHistory(Baseline original,ContactsReadOnlyGroup.Read read)throws Exception{
            read.requireRetirement(original);this.original=original;owner=read.owner;oldFailed=original.failed;
            oldEvidence=new JSONObject(original.evidence()).toString();
            ids=Collections.unmodifiableSet(new LinkedHashSet<Integer>(read.ownedIds()));
            originals=Collections.unmodifiableMap(new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>(read.retainedTasks()));
            need(ids.equals(originals.keySet())&&ids.size()>=1&&ids.size()<=3,"CONTACTS_RETAINED_OWNER_SET");
            for(BackgroundOwnedSingleTask.Task task:originals.values()){
                need(!original.originalIds.contains(task.id)&&task.token!=null&&task.display==read.display(),"CONTACTS_RETAINED_PREEXISTED");
                BackgroundOwnedSingleTask.Task old=original.retained.get(task.id);
                need(old==null||old.user==task.user&&old.uid==task.uid&&old.parent==task.parent&&old.display==task.display
                        &&Objects.equals(old.token,task.token),"CONTACTS_RETAINED_ORIGINAL_BINDER_CHANGED");
                String token=original.ownedTokens.get(task.id);if(token!=null)tokens.put(task.id,token);
            }
            firstAt=lastAt=read.began;first=checked(read);last=first;samples=1;requireOldUnchanged();
        }
        private void requireOldUnchanged(){
            need(original.failed==oldFailed&&oldEvidence.equals(new JSONObject(original.evidence()).toString()),
                    "CONTACTS_RETAINED_OLD_HISTORY_CHANGED");
        }
        private Snapshot checked(ContactsReadOnlyGroup.Read read)throws Exception{
            read.requireRetirement(original);need(read.owner==owner&&!failed&&ids.equals(read.ownedIds()),
                    "CONTACTS_RETAINED_INTERVAL_REBOUND");
            for(Map.Entry<Integer,BackgroundOwnedSingleTask.Task> entry:read.retainedTasks().entrySet()){
                BackgroundOwnedSingleTask.Task first=originals.get(entry.getKey()),now=entry.getValue();
                need(first!=null&&first.user==now.user&&first.uid==now.uid&&first.parent==now.parent
                        &&first.display==now.display&&Objects.equals(first.token,now.token),"CONTACTS_RETAINED_BINDER_CHANGED");
            }
            Snapshot next=contactsSnapshot(read);
            for(Map.Entry<Integer,String> entry:next.tokens.entrySet()){
                int id=entry.getKey();String token=entry.getValue();
                if(ids.contains(id)){
                    need(!original.originalTokens.contains(token),"CONTACTS_RETAINED_TOKEN_PREEXISTED");
                    String old=tokens.get(id);need(old==null||old.equals(token),"CONTACTS_RETAINED_TOKEN_CHANGED");
                    for(Map.Entry<Integer,String> other:tokens.entrySet())need(other.getKey()==id||!other.getValue().equals(token),
                            "CONTACTS_RETAINED_TOKEN_REUSED");
                    tokens.put(id,token);
                }else need(!tokens.containsValue(token),"CONTACTS_RETAINED_FOREIGN_TOKEN_COLLISION");
            }
            for(PublicOwnGroupPhysicalFence.RecentRecord row:next.census.records.values())if(!ids.contains(row.task))
                need(row.display!=read.display()&&!ids.contains(row.root),"CONTACTS_RETAINED_FOREIGN_DISPLAY");
            next.requireForeign(ids);read.fresh();requireOldUnchanged();return next;
        }
        void observe(ContactsReadOnlyGroup.Read read)throws Exception{
            try{
                need(read.began>=lastAt,"CONTACTS_RETAINED_CLOCK_REVERSED");Snapshot next=checked(read);
                long now=read.owner.platform.now();read.fresh();
                first.sameProtectedHistory(next,ids,(now-firstAt)/1000+2);
                last.sameProtectedHistory(next,ids,(now-lastAt)/1000+2);
                physicalChanged|=!last.physicalHistory(ids).equals(next.physicalHistory(ids));
                presentationChanged|=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
                last=next;lastAt=now;samples++;requireOldUnchanged();
            }catch(Exception error){failed=true;throw error;}
        }
        boolean absent(ContactsReadOnlyGroup.Read read)throws Exception{
            read.requireRetirement(original);requireOldUnchanged();
            if(failed||read.owner!=owner||samples<2)return false;
            for(int id:ids)if(last.census.allIds.contains(id)||read.global.allIds.contains(id))return false;
            return true;
        }
        Map<String,Object> evidence(){
            requireOldUnchanged();Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema","hepta.contacts-retained-history.v1");out.put("plan_sha256",owner.plan.sha256);
            out.put("original_history_refusal_latched",oldFailed);out.put("original_history_unchanged",true);
            out.put("original_history_evidence_sha256",ProfileIdentity.sha(oldEvidence));
            out.put("started_elapsed_ms",firstAt);out.put("finished_elapsed_ms",lastAt);out.put("samples",samples);
            out.put("baseline_raw_sha256",first.census.rawSha256);out.put("current_raw_sha256",last.census.rawSha256);
            out.put("protected_history_sha256",ProfileIdentity.sha(first.protectedHistory(ids)));
            out.put("current_protected_history_sha256",ProfileIdentity.sha(last.protectedHistory(ids)));
            out.put("owned_task_ids",new ArrayList<Integer>(ids));out.put("nonphysical_history_preserved",!failed);
            out.put("physical_history_frozen",false);out.put("unrelated_physical_history_changes_observed",physicalChanged);
            out.put("recents_presentation_changes_observed",presentationChanged);out.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(out);
        }
    }
    private static final class CleanupHistory implements ProfileOwnedTask.RetainedRecentHistory {
        private final ProfileInstallation target;private final int display;
        private final BackgroundOwnedSingleTask.Task root,leaf;
        private final Map<Integer,BackgroundOwnedSingleTask.Task> owned=new LinkedHashMap<Integer,BackgroundOwnedSingleTask.Task>();
        private final Map<Integer,String> tokens;
        private final Set<Integer> ids;
        private final Snapshot first;private Snapshot last;
        private final long firstAt;private long lastAt;
        private int samples;private boolean physicalChanged,presentationChanged;
        private RetainedRecentIdentity retainedRecent;
        private PreservedTargetRecents preserved;private final PreservedTargetRecents firstPreserved;
        private Row firstDormant;private boolean dormantDisappeared;
        CleanupHistory(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long now,Map<Integer,String> originalTokens,PublicOwnGroupPhysicalFence.OwnedPair pair,PreservedTargetRecents preserved)throws Exception{
            this(raw,target,root,leaf,display,now,originalTokens,pair,preserved,null,-1,-1);
        }
        CleanupHistory(String raw,ProfileInstallation target,BackgroundOwnedSingleTask.Task root,BackgroundOwnedSingleTask.Task leaf,
                int display,long now,Map<Integer,String> originalTokens,PublicOwnGroupPhysicalFence.OwnedPair pair,PreservedTargetRecents preserved,
                ProfileTaskPolicy.Snapshot live,long began,long deadline)throws Exception{
            this.target=target;this.display=display;this.root=root;this.leaf=leaf;firstAt=lastAt=now;
            need(root.parent==-1&&root.user==0&&root.display==display&&root.token!=null&&leaf.parent==root.id
                    &&leaf.user==target.profile.userId&&leaf.uid==target.fullUid&&leaf.display==display
                    &&leaf.token!=null&&!Objects.equals(root.token,leaf.token),"PUBLIC_RETAINED_OWNED_SCOPE");
            owned.put(root.id,root);owned.put(leaf.id,leaf);ids=Collections.unmodifiableSet(new LinkedHashSet<Integer>(owned.keySet()));
            tokens=Collections.unmodifiableMap(new LinkedHashMap<Integer,String>(originalTokens));
            this.preserved=preserved;
            retainedRecent=preserved==null?RetainedRecentIdentity.original(target,root,leaf,display,tokens)
                    :RetainedRecentIdentity.original(target,root,leaf,display,tokens,preserved);
            first=checked(raw,pair,now,live,began,deadline);firstPreserved=this.preserved;last=first;observeDormant(first,now);samples=1;
        }
        private Snapshot checked(String raw,PublicOwnGroupPhysicalFence.OwnedPair pair,long now,
                ProfileTaskPolicy.Snapshot live,long began,long deadline)throws Exception{
            if(preserved!=null&&preserved.monotonic()){
                need(live!=null,"PUBLIC_RETAINED_CURRENT_LIVE_REQUIRED");
                if(preserved.unassigned())preserved.requireNoLive(live);
                preserved=preserved.currentRead(raw,live.allIds,began,now,deadline);
                retainedRecent=RetainedRecentIdentity.recorded(target,retainedRecent.root,retainedRecent.leaf,display,retainedRecent.token,preserved);
            }
            if(retainedRecent!=null&&(live!=null||pair!=null))
                retainedRecent=retainedRecent.withCurrentAffinity(live!=null?live:pair.global);
            if(pair!=null){
                need(pair.target.same(target)&&pair.display==display,"PUBLIC_RETAINED_LIVE_PAIR_SCOPE");
                for(BackgroundOwnedSingleTask.Task current:new BackgroundOwnedSingleTask.Task[]{pair.root,pair.leaf}){
                    BackgroundOwnedSingleTask.Task original=owned.get(current.id);
                    need(original!=null&&original.user==current.user&&original.uid==current.uid
                            &&original.parent==current.parent&&original.display==current.display
                            &&Objects.equals(original.token,current.token),"PUBLIC_RETAINED_LIVE_PAIR_BINDER_CHANGED");
                }
            }
            final Snapshot next=retainedCurrentSnapshot(raw,target,pair,retainedRecent,live,root,leaf,display,began,deadline);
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
        @Override public PublicRetiredForeignObservation.Read retainedForeignRead(){return last.census.retainedForeign;}
        @Override public boolean preservedTargetHistory(){return preserved!=null;}
        @Override public boolean monotonicPreservedHistory(){return preserved!=null&&preserved.monotonic();}
        @Override public boolean unassignedPreservedHistory(){return preserved!=null&&preserved.unassigned();}
        @Override public void requireProtectedNoLive(ProfileTaskPolicy.Snapshot live){
            need(live!=null,"PUBLIC_RETAINED_CURRENT_CENSUS_REQUIRED");
            last.census.requireHistoryCandidatesDetached(live.allIds);
            if(preserved!=null)preserved.requireNoLive(live);
        }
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
            observe(raw,elapsed,pair,null,-1,-1);
        }
        @Override public void observe(String raw,long elapsed,PublicOwnGroupPhysicalFence.OwnedPair pair,
                ProfileTaskPolicy.Snapshot live,long began,long deadline)throws Exception{
            need(elapsed>=lastAt,"PUBLIC_RETAINED_CLOCK_REVERSED");Snapshot next=checked(raw,pair,elapsed,live,began,deadline);
            Set<Integer> compare=new LinkedHashSet<Integer>(ids);
            if(monotonicPreservedHistory())compare.addAll(preserved.absentIds());
            first.sameProtectedHistory(next,compare,(elapsed-firstAt)/1000+2);last.sameProtectedHistory(next,compare,(elapsed-lastAt)/1000+2);
            observeDormant(next,elapsed);
            physicalChanged|=!last.physicalHistory(ids).equals(next.physicalHistory(ids));
            presentationChanged|=!last.census.recentsPresentation().equals(next.census.recentsPresentation())||last.hiddenField!=next.hiddenField;
            last=next;lastAt=elapsed;samples++;
        }
        @Override public Set<Integer> observedIds(){return Collections.unmodifiableSet(new LinkedHashSet<Integer>(last.census.allIds));}
        @Override public List<List<?>> outsideTasks(ProfileTaskPolicy.Snapshot live,int root){
            need(live!=null,"PUBLIC_RETAINED_CURRENT_CENSUS_REQUIRED");
            last.census.requireHistoryCandidatesDetached(live.allIds);
            return ProfileTargetForeground.retainedOutside(live,last.census,target,ids,root);
        }
        @Override public Map<String,Object> evidence(){
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("schema",unassignedPreservedHistory()?SelectedUnassignedRecents.FRESH:monotonicPreservedHistory()?"hepta.retained-profile-fresh-history.v5":preserved!=null?"hepta.retained-profile-fresh-history.v4"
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
            boolean unchanged=first.protectedHistory(ids).equals(last.protectedHistory(ids));
            value.put("nonphysical_history_preserved",!monotonicPreservedHistory()||unchanged);value.put("physical_history_frozen",false);
            if(monotonicPreservedHistory()){
                value.put("initial_preserved_target_history",firstPreserved.evidence(first.census,firstAt));
                value.put("remaining_nonphysical_history_preserved",true);
                value.put("nonowned_dormant_disappearance_observed",!preserved.absentIds().isEmpty());
            }
            value.put("unrelated_physical_history_changes_observed",physicalChanged);
            value.put("recents_presentation_changes_observed",presentationChanged);
            Set<Integer> comparison=new LinkedHashSet<Integer>(ids);
            if(monotonicPreservedHistory())comparison.addAll(preserved.absentIds());
            value.put("protected_history_sha256",ProfileIdentity.sha(first.protectedHistory(comparison)));
            value.put("current_protected_history_sha256",ProfileIdentity.sha(last.protectedHistory(comparison)));
            value.put("original_history_reset",false);value.put("serialized_task_ids_grant_authority",false);
            return Collections.unmodifiableMap(value);
        }
    }
}
