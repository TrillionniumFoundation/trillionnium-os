package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import static org.trillionnium.hepta.background.GeneralAppNeverEffectiveOrigin.*;

/** Independent observation domain. A selected-app hidden label stays selected
 * and stays in history. It is never converted to a foreign-task exception.
 * Recorded values can only verify evidence; they cannot manufacture a custodian. */
final class GeneralAppNeverEffectiveObservation {
    static final String SCHEMA="hepta.general-app-never-effective-observation.v1";
    static final long MAX_READ_MS=1500;
    private static final Pattern LABEL=Pattern.compile("^Task\\{([0-9a-f]{1,32}) #([1-9][0-9]{0,9}) type=standard A=([1-9][0-9]{0,9}):([A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+)\\}$");
    private static final String[] RAWS={"recents_before","activities","window_displays","window_windows","recents_after"};
    private GeneralAppNeverEffectiveObservation(){}
    static JSONObject raw(String value)throws Exception{
        byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
        return new JSONObject().put("codec","zlib-deflate-base64.v1").put("raw_deflate_base64",ProfileTaskFragments.encode(value))
                .put("raw_bytes",bytes.length).put("raw_sha256",ProfileIdentity.sha(bytes));
    }
    static String raw(JSONObject value)throws Exception{
        GeneralAppContract.keys(value,"codec","raw_deflate_base64","raw_bytes","raw_sha256");
        need("zlib-deflate-base64.v1".equals(s(value,"codec")),"GENERAL_NEVER_EFFECTIVE_RAW_CODEC");
        String text=ProfileTaskFragments.decode(s(value,"raw_deflate_base64"));byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        need(bytes.length==n(value,"raw_bytes")&&ProfileIdentity.sha(bytes).equals(s(value,"raw_sha256")),"GENERAL_NEVER_EFFECTIVE_RAW_CHANGED");return text;
    }
    /** Full raw inputs and complete Binder arrays are reparsed on both sides.
     * No JSON field here asserts global selected-target absence. */
    static JSONObject validate(JSONObject read,GeneralAppContract.Lease lease,GeneralAppNeverEffectiveOrigin origin,
            long sampleBegin,long sampleEnd)throws Exception{
        GeneralAppContract.keys(read,"schema","origin_sha256","started_elapsed_ms","finished_elapsed_ms","deadline_elapsed_ms",
                "binder_before","binder_after","recents_before","activities","window_displays","window_windows","recents_after","physical_observation");
        long began=n(read,"started_elapsed_ms"),finished=n(read,"finished_elapsed_ms"),deadline=n(read,"deadline_elapsed_ms");
        need(SCHEMA.equals(s(read,"schema"))&&origin.sha256.equals(s(read,"origin_sha256"))&&began>=sampleBegin
                &&finished>=began&&finished<=sampleEnd&&finished<deadline&&deadline-began<=MAX_READ_MS,
                "GENERAL_NEVER_EFFECTIVE_READ_INTERVAL");
        origin.requireLease(lease,lease.boot,began);
        Map<String,String> raw=new LinkedHashMap<String,String>();for(String name:RAWS)raw.put(name,raw(read.getJSONObject(name)));
        List<PublicRetiredForeignObservation.TaskRow> first=PublicRetiredForeignObservation.recordedRows(read.getJSONArray("binder_before"));
        List<PublicRetiredForeignObservation.TaskRow> last=PublicRetiredForeignObservation.recordedRows(read.getJSONArray("binder_after"));
        PublicOwnGroupPhysicalFence.RecentCensus a=census(raw.get("recents_before"),raw.get("activities"),lease,first),
                b=census(raw.get("recents_after"),raw.get("activities"),lease,last);
        Map<Integer,Hidden> hidden=hidden(a,lease),afterHidden=hidden(b,lease);
        need(hidden.keySet().equals(afterHidden.keySet()),"GENERAL_NEVER_EFFECTIVE_HIDDEN_MEMBERSHIP_CHANGED");
        for(int id:hidden.keySet())need(hidden.get(id).raw.equals(afterHidden.get(id).raw),"GENERAL_NEVER_EFFECTIVE_HIDDEN_IDENTITY_CHANGED");
        need(a.hiddenLabels.equals(b.hiddenLabels),"GENERAL_NEVER_EFFECTIVE_FULL_HIDDEN_HISTORY_CHANGED");
        Set<Integer> ids=new LinkedHashSet<Integer>(hidden.keySet());Set<String> tokens=new LinkedHashSet<String>();
        for(Hidden h:hidden.values())need(tokens.add(h.token),"GENERAL_NEVER_EFFECTIVE_HIDDEN_TOKEN_DUPLICATE");
        if(!ids.isEmpty()){
            ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(raw.get("activities")),ids,tokens);
            detachedBinder(hidden,first);detachedBinder(hidden,last);
        }
        PublicRetiredForeignWindows.Observation windows=PublicRetiredForeignWindows.observe(raw.get("window_displays"),raw.get("window_windows"),
                Collections.<Integer,List<String>>emptyMap(),Collections.<Integer,List<String>>emptyMap(),
                lease.target.fullUid,lease.target.packageName,lease.ownerUid,PublicRetiredForeignObservation.OWNER);
        if(!ids.isEmpty())windows.requireDetachedHidden(ids,tokens);
        GeneralAppPhysicalObservation.requireNeverEffectiveEvidence(origin,lease,raw.get("activities"),raw.get("window_displays"),
                raw.get("recents_after"),read.getJSONObject("physical_observation"));
        // Unrelated physical presentation may advance. Every nonphysical or
        // unresolved record, including ALL hidden labels, remains byte-bound.
        Set<Integer> ignoredA=a.unrelatedPhysicalIds(Collections.<Integer>emptySet(),lease.target),
                ignoredB=b.unrelatedPhysicalIds(Collections.<Integer>emptySet(),lease.target);
        a.requirePhysicalIdentities(b,Collections.<Integer>emptySet(),lease.target);
        need(a.protectedRuntimeHistoryExcept(ignoredA).equals(b.protectedRuntimeHistoryExcept(ignoredB)),
                "GENERAL_NEVER_EFFECTIVE_PROTECTED_HISTORY_CHANGED");
        JSONArray labels=new JSONArray();for(Map.Entry<Integer,String> h:b.hiddenLabels.entrySet())labels.put(new JSONObject().put("task_id",h.getKey()).put("label",h.getValue()));
        JSONArray detached=new JSONArray();for(Hidden h:hidden.values())detached.put(new JSONObject().put("task_id",h.id).put("task_token",h.token)
                .put("full_uid",h.uid).put("package",h.pkg).put("selected_target",h.uid==lease.target.fullUid).put("label",h.raw));
        return new JSONObject().put("hidden_labels_preserved",labels).put("detached_hidden_labels",detached)
                .put("protected_history_sha256",ProfileIdentity.sha(b.protectedRuntimeHistoryExcept(ignoredB)))
                .put("selected_target_history_absence_claimed",false).put("hidden_rows_grant_action_authority",false);
    }
    private static PublicOwnGroupPhysicalFence.RecentCensus census(String recents,String activities,GeneralAppContract.Lease lease,
            List<PublicRetiredForeignObservation.TaskRow> rows)throws Exception{
        PublicOwnGroupPhysicalFence.RecentCensus census=ProfileTaskFragments.resolve(PublicOwnGroupPhysicalFence.inspectHistoryCandidates(recents),activities);
        // This narrowly selected domain does not support retained foreign
        // containers. Their existing live-reader obligations remain intact.
        census.requireRetiredResolved();
        List<ProfileTaskPolicy.Root> roots=new ArrayList<ProfileTaskPolicy.Root>();for(PublicRetiredForeignObservation.TaskRow row:rows)roots.add(row.root);
        ProfileTaskPolicy.Snapshot global=new ProfileTaskPolicy.Snapshot(roots);
        census.requireHistoryCandidatesDetached(global.allIds);
        ProfileTaskPolicy.Snapshot scoped=global.forCurrentTargetPhysical(lease.target,census);
        scoped.requireDedicatedEmpty(lease.target);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())
            need(row.uid!=lease.target.fullUid,"GENERAL_NEVER_EFFECTIVE_SELECTED_FULL_RECENT_PRESENT");
        // Complete Activity hierarchy and physical scope remain checked by the
        // original parser; selected/owner windows do not get a new exception.
        Set<Integer> attached=PublicOwnGroupPhysicalFence.currentActivityTaskIds(activities,census,lease.target);
        census.requireHistoryCandidatesDetached(attached);
        return census;
    }
    private static final class Hidden {
        final int id,uid;final String token,pkg,raw;
        Hidden(int key,String text,GeneralAppContract.Lease lease)throws Exception{
            Matcher m=LABEL.matcher(text);need(m.matches(),"GENERAL_NEVER_EFFECTIVE_HIDDEN_SHAPE");
            long task=Long.parseLong(m.group(2)),full=Long.parseLong(m.group(3));
            need(task==key&&task>0&&task<=Integer.MAX_VALUE&&full>0&&full<=Integer.MAX_VALUE,"GENERAL_NEVER_EFFECTIVE_HIDDEN_NUMBER");
            id=(int)task;uid=(int)full;token=m.group(1);pkg=m.group(4);raw=text;
            need((uid/100000==0||uid/100000==lease.target.profile.userId)&&uid%100000>=10000&&uid%100000<90000
                    &&uid%100000!=lease.ownerUid%100000&&!PublicRetiredForeignObservation.OWNER.equals(pkg),"GENERAL_NEVER_EFFECTIVE_HIDDEN_OWNER_OR_USER");
            if(uid/100000==lease.target.profile.userId)need((uid==lease.target.fullUid)==pkg.equals(lease.target.packageName),
                    "GENERAL_NEVER_EFFECTIVE_HIDDEN_TARGET_IDENTITY");
        }
    }
    private static Map<Integer,Hidden> hidden(PublicOwnGroupPhysicalFence.RecentCensus census,GeneralAppContract.Lease lease)throws Exception{
        Map<Integer,Hidden> out=new LinkedHashMap<Integer,Hidden>();Set<String> tokens=new LinkedHashSet<String>();
        for(Map.Entry<Integer,String> entry:census.hiddenLabels.entrySet())if(!census.records.containsKey(entry.getKey())){
            Hidden h=new Hidden(entry.getKey(),entry.getValue(),lease);need(tokens.add(h.token)&&out.put(h.id,h)==null,"GENERAL_NEVER_EFFECTIVE_HIDDEN_DUPLICATE");
            for(PublicOwnGroupPhysicalFence.RecentRecord other:census.records.values())need(!h.token.equals(other.token),"GENERAL_NEVER_EFFECTIVE_HIDDEN_RECENT_TOKEN_REUSED");
        }
        need(out.size()<=ProfileTaskPolicy.MAX_LEAVES,"GENERAL_NEVER_EFFECTIVE_HIDDEN_BOUND");return out;
    }
    private static void detachedBinder(Map<Integer,Hidden> hidden,List<PublicRetiredForeignObservation.TaskRow> rows)throws Exception{
        for(PublicRetiredForeignObservation.TaskRow row:rows){need(!hidden.containsKey(row.root.id)&&!hidden.containsKey(row.parent),"GENERAL_NEVER_EFFECTIVE_HIDDEN_BINDER_PRESENT");
            for(int child:row.childIds)need(!hidden.containsKey(child),"GENERAL_NEVER_EFFECTIVE_HIDDEN_BINDER_PRESENT");}
    }
}
