package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** An observation of one original leaf's detached Recent record. This value is
 * deliberately not an IAppTask, WCT token, live-task proof or removal capability.
 * Normal launch/input admission never consumes it. */
final class RetainedRecentIdentity {
    final ProfileInstallation target;
    final int root,leaf,display;
    final String token;
    final PreservedTargetRecents preserved;
    private final ProfileTaskAffinity affinity;
    private RetainedRecentIdentity(ProfileInstallation target,int root,int leaf,int display,String token){
        this(target,root,leaf,display,token,null);
    }
    private RetainedRecentIdentity(ProfileInstallation target,int root,int leaf,int display,String token,PreservedTargetRecents preserved){
        need(target!=null&&target.profile.userId==10&&target.profile.parentUserId==0
                &&root>0&&leaf>0&&root!=leaf&&display>1&&token!=null
                &&token.matches("[0-9a-f]{1,32}"),"RETAINED_RECENT_IDENTITY_SCOPE");
        need(preserved==null||preserved.target.same(target)&&!preserved.contains(root)&&!preserved.contains(leaf)
                &&!preserved.token(token),"RETAINED_RECENT_PRESERVED_SET_OVERLAP");
        this.target=target;this.root=root;this.leaf=leaf;this.display=display;this.token=token;this.preserved=preserved;affinity=null;
    }
    static RetainedRecentIdentity original(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,int display,Map<Integer,String> observedTokens){
        need(root!=null&&leaf!=null&&root.token!=null&&leaf.token!=null&&!Objects.equals(root.token,leaf.token)
                &&root.parent==-1&&root.user==0&&root.display==display&&leaf.parent==root.id
                &&leaf.display==display&&leaf.user==target.profile.userId&&leaf.uid==target.fullUid
                &&observedTokens!=null,"RETAINED_RECENT_ORIGINAL_OWNER");
        // A TaskInfo token is not a dumpsys token. Missing original observation
        // cannot be repaired by manufacturing or reinterpreting either value.
        String recorded=observedTokens.get(leaf.id);
        return recorded==null?null:new RetainedRecentIdentity(target,root.id,leaf.id,display,recorded);
    }
    static RetainedRecentIdentity original(ProfileInstallation target,BackgroundOwnedSingleTask.Task root,
            BackgroundOwnedSingleTask.Task leaf,int display,Map<Integer,String> observedTokens,PreservedTargetRecents preserved){
        RetainedRecentIdentity value=original(target,root,leaf,display,observedTokens);
        need(value!=null,"RETAINED_RECENT_ORIGINAL_DUMP_IDENTITY_MISSING");
        return new RetainedRecentIdentity(target,value.root,value.leaf,value.display,value.token,preserved);
    }
    static RetainedRecentIdentity recorded(ProfileInstallation target,int root,int leaf,int display,String token,PreservedTargetRecents preserved){
        return new RetainedRecentIdentity(target,root,leaf,display,token,preserved);
    }
    private RetainedRecentIdentity(RetainedRecentIdentity original,ProfileTaskAffinity affinity){
        target=original.target;root=original.root;leaf=original.leaf;display=original.display;token=original.token;
        preserved=original.preserved;this.affinity=affinity;
    }
    RetainedRecentIdentity withCurrentAffinity(ProfileTaskPolicy.Snapshot live){
        need(live!=null,"RETAINED_RECENT_AFFINITY_CURRENT_READ");
        ProfileTaskAffinity current=live.launchAffinity(target);
        need(affinity==null||current!=null&&affinity.same(current),"RETAINED_RECENT_AFFINITY_CHANGED");
        return new RetainedRecentIdentity(this,current);
    }
    boolean preservesTargetHistory(){return preserved!=null;}
    boolean monotonicPreservedHistory(){return preserved!=null&&preserved.monotonic();}
    RetainedRecentIdentity currentRead(String raw,java.util.Set<Integer> liveIds,long began,long now,long deadline){
        need(monotonicPreservedHistory(),"RETAINED_RECENT_MONOTONIC_READ_REQUIRED");
        return new RetainedRecentIdentity(recorded(target,root,leaf,display,token,
                preserved.currentRead(raw,liveIds,began,now,deadline)),affinity);
    }
    boolean selects(int id){return id==leaf||preserved!=null&&preserved.contains(id);}
    void requireProtectedNoLive(ProfileTaskPolicy.Snapshot live){if(preserved!=null)preserved.requireNoLive(live);}
    void requireProtectedCensus(PublicOwnGroupPhysicalFence.RecentCensus census,long now){
        if(preserved!=null)preserved.requireCensus(census,now);
    }
    Map<String,Object> recordedEvidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema","hepta.retained-owned-recent-identity.v1");value.put("target_sha256",target.sha256);
        value.put("user_id",target.profile.userId);value.put("full_uid",target.fullUid);
        value.put("original_root_task_id",root);value.put("leaf_task_id",leaf);value.put("last_display_id",display);
        value.put("task_token",token);value.put("serialized_identity_grants_authority",false);
        return Collections.unmodifiableMap(value);
    }
    /** Read-only consumers must obtain these fields from a fully bound new
     * retirement receipt. The App's task_token_id UUID is NOT this dump token. */
    static RetainedRecentIdentity recorded(ProfileInstallation target,int root,int leaf,int display,String dumpToken){
        return new RetainedRecentIdentity(target,root,leaf,display,dumpToken);
    }
    void requireNoLiveLeaf(ProfileTaskPolicy.Snapshot live)throws Exception{
        need(live!=null,"RETAINED_RECENT_LIVE_CENSUS_MISSING");live.requireDedicatedEmpty(target);requireProtectedNoLive(live);
        need(!live.allIds.contains(leaf),"RETAINED_RECENT_LEAF_STILL_LIVE");
        for(ProfileTaskPolicy.Root row:live.roots)if(row.display==display)
            need(row.id==root&&row.user==0&&row.activities==0&&!row.visible&&row.base==null&&row.top==null,
                    "RETAINED_RECENT_DISPLAY_NOT_EMPTY");
        for(ProfileTaskPolicy.Leaf row:live.leaves.values())if(row.display==display)
            need(row.id==root&&row.user==0,"RETAINED_RECENT_DISPLAY_CHILD_PRESENT");
    }
    void requireRecord(PublicOwnGroupPhysicalFence.RecentRecord row){
        if(row!=null&&preserved!=null&&preserved.contains(row.task)){preserved.requireRecord(row);return;}
        need(row!=null&&row.task==leaf&&row.root==leaf&&row.user==target.profile.userId
                &&row.uid==target.fullUid&&row.display==display&&token.equals(row.token)
                &&ProfileTaskAffinity.components(affinity,target,row.base,row.activity)
                &&"18000000".equals(row.flags)&&"[]".equals(row.activityRecords)
                &&!row.visible&&!row.hasTask,"RETAINED_RECENT_COMPLETE_IDENTITY");
        need(ProfileTaskAffinity.dormant(affinity,target,row.base,row.affinity)
                &&row.affinity.equals(one("^    affinity=([^\\r\\n]+)$",row.rawBody)),"RETAINED_RECENT_AFFINITY");
        need("1".equals(one("^    autoRemoveRecents=(?:true|false) isPersistable=(?:true|false) activityType=([0-9]+)$",row.rawBody))
                &&"false".equals(one("^    hasChildPipActivity=(true|false)$",row.rawBody))
                &&"false".equals(one("^    isPerceptible=(true|false)$",row.rawBody))
                &&!Pattern.compile("(?m)^    mRootProcess=").matcher(row.rawBody).find(),"RETAINED_RECENT_NOT_DORMANT");
    }
    boolean requireCensus(PublicOwnGroupPhysicalFence.RecentCensus census){
        need(census!=null&&!census.allIds.contains(root),"RETAINED_RECENT_ROOT_RECORD_PRESENT");
        PublicOwnGroupPhysicalFence.RecentRecord found=census.records.get(leaf);
        need(found!=null||!census.allIds.contains(leaf),"RETAINED_RECENT_UNRESOLVED_HIDDEN_LEAF");
        if(found!=null)requireRecord(found);
        if(preserved!=null)preserved.requireCensus(census,Long.MAX_VALUE);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())if(!selects(row.task))
            need(row.root!=root&&row.root!=leaf&&row.display!=display
                    &&row.uid!=target.fullUid,"RETAINED_RECENT_OTHER_OWNED_LOCATION");
        return found!=null;
    }
    Map<String,Object> evidence(PublicOwnGroupPhysicalFence.RecentCensus census){
        need(requireCensus(census),"RETAINED_RECENT_RECORD_ABSENT");
        PublicOwnGroupPhysicalFence.RecentRecord row=census.records.get(leaf);
        Map<String,Object> value=new LinkedHashMap<String,Object>();
        value.put("schema","hepta.retained-profile-dormant-recent.v1");value.put("target_sha256",target.sha256);
        value.put("user_id",target.profile.userId);value.put("full_uid",target.fullUid);
        value.put("original_root_task_id",root);value.put("leaf_task_id",leaf);value.put("last_display_id",display);
        value.put("task_token",token);value.put("base_component",row.base);value.put("activity_component",row.activity);
        value.put("raw_body_sha256",ProfileIdentity.sha(row.rawBody));value.put("raw_census_sha256",census.rawSha256);
        value.put("activities_empty",true);value.put("visible_membership_granted",false);
        value.put("live_attachment_granted",false);value.put("task_removal_capability",false);
        value.put("recent_history_removed",false);value.put("same_app_launch_admitted",false);
        if(affinity!=null&&affinity.alias)value.put("resolved_launch_affinity",affinity.evidence());
        return Collections.unmodifiableMap(value);
    }
    private static String one(String regex,String value){
        Matcher scan=Pattern.compile(regex,Pattern.MULTILINE).matcher(value);
        need(scan.find(),"RETAINED_RECENT_FIELD_MISSING");String out=scan.group(1);
        need(!scan.find(),"RETAINED_RECENT_FIELD_DUPLICATE");return out;
    }
    private static void need(boolean ok,String code){if(!ok)throw new IllegalArgumentException(code);}
}
