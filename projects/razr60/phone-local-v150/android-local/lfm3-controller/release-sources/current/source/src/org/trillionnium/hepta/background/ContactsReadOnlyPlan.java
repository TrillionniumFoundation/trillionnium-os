package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** A closed, prelaunch declaration. PM supplies both installed identities.
 * A decoded declaration is data only; only the owning broker's live retained
 * root/child Binders can supply observation or cleanup custody. */
public final class ContactsReadOnlyPlan {
    public static final String SCHEMA="hepta.contacts-readonly-launch-plan.v1";
    public static final String MAPPING="contacts-to-dialer-main.readonly.v1";
    public static final String PACKAGE="com.android.contacts";
    public static final String COMPONENT=PACKAGE+"/com.prc.activities.ToDialerActivity";
    public final ExplicitProfileTarget selected;
    public final ContactsReadOnlyComponent logical;
    public final String sha256;
    ContactsReadOnlyPlan(ExplicitProfileTarget selected,ContactsReadOnlyComponent logical){
        ProfileIdentity.need(applies(selected)&&logical!=null&&selected.profile.same(logical.profile)
                &&selected.fullUid!=logical.fullUid,"CONTACTS_PLAN_IDENTITY");
        this.selected=selected;this.logical=logical;
        sha256=ProfileIdentity.sha(SCHEMA+"\n"+MAPPING+"\n"+selected.wire()+"\n"+logical.wire());
    }
    public static boolean applies(ProfileInstallation target){return target instanceof ExplicitProfileTarget
            &&target.profile.userId==10&&target.profile.parentUserId==0&&PACKAGE.equals(target.packageName)&&COMPONENT.equals(target.component);}
    public ProfileInstallation member(int uid,String component){
        if(uid==selected.fullUid&&COMPONENT.equals(component))return selected;
        if(uid==logical.fullUid&&ContactsReadOnlyComponent.COMPONENT.equals(component))return logical;
        throw new IllegalArgumentException("CONTACTS_UNDECLARED_MEMBER");
    }
    boolean containsComponent(String component){return component!=null&&(component.equals(COMPONENT)
            ||component.equals(ContactsReadOnlyComponent.COMPONENT)||component.equals(PACKAGE)
            ||component.equals(ContactsReadOnlyComponent.PACKAGE));}
    boolean isDeclaredPackage(String value){return value!=null&&(value.equals(PACKAGE)||value.startsWith(PACKAGE+"/")
            ||value.equals(ContactsReadOnlyComponent.PACKAGE)||value.startsWith(ContactsReadOnlyComponent.PACKAGE+"/"));}
    public Map<String,Object> evidence(){Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema",SCHEMA);out.put("mapping",MAPPING);out.put("selected_target_wire",selected.wire());
        out.put("selected_target_sha256",selected.sha256);out.put("observed_component_wire",logical.wire());
        out.put("observed_component_sha256",logical.sha256);out.put("plan_sha256",sha256);
        out.put("component_is_launcher",false);out.put("input_allowed",false);out.put("calls_allowed",false);
        out.put("grants_action_authority",false);return Collections.unmodifiableMap(out);}
    public static ContactsReadOnlyPlan fromEvidence(JSONObject value,ExplicitProfileTarget target)throws Exception{
        ExplicitReadOnlyContract.keys(value,"schema","mapping","selected_target_wire","selected_target_sha256",
                "observed_component_wire","observed_component_sha256","plan_sha256","component_is_launcher",
                "input_allowed","calls_allowed","grants_action_authority");
        ExplicitReadOnlyContract.need(SCHEMA.equals(value.getString("schema"))&&MAPPING.equals(value.getString("mapping"))
                &&target!=null&&target.wire().equals(value.getString("selected_target_wire"))
                &&target.sha256.equals(value.getString("selected_target_sha256")),"CONTACTS_PLAN_BINDING");
        for(String key:new String[]{"component_is_launcher","input_allowed","calls_allowed","grants_action_authority"})
            ExplicitReadOnlyContract.need(Boolean.FALSE.equals(value.get(key)),"CONTACTS_PLAN_AUTHORITY");
        ContactsReadOnlyPlan out=new ContactsReadOnlyPlan(target,ContactsReadOnlyComponent.fromWire(value.getString("observed_component_wire")));
        ExplicitReadOnlyContract.need(out.logical.sha256.equals(value.getString("observed_component_sha256"))
                &&out.sha256.equals(value.getString("plan_sha256")),"CONTACTS_PLAN_DIGEST");return out;
    }
    static void requireAbsent(ProfileTaskPolicy.Snapshot live,PublicOwnGroupPhysicalFence.RecentCensus recents,
            ContactsReadOnlyPlan plan)throws Exception{
        for(ProfileTaskPolicy.Root root:live.roots)if(root.user==10)
            ProfileTaskPolicy.need(!plan.isDeclaredPackage(root.base)&&!plan.isDeclaredPackage(root.top),"CONTACTS_DECLARED_LIVE_PRESENT");
        for(ProfileTaskPolicy.Leaf leaf:live.leaves.values())if(leaf.user==10)
            ProfileTaskPolicy.need(!plan.isDeclaredPackage(leaf.name),"CONTACTS_DECLARED_LIVE_PRESENT");
        for(PublicOwnGroupPhysicalFence.RecentRecord row:recents.records.values())
            ProfileTaskPolicy.need(row.uid!=plan.selected.fullUid&&row.uid!=plan.logical.fullUid
                    &&!(row.user==10&&(plan.isDeclaredPackage(row.base)||plan.isDeclaredPackage(row.activity))),
                    "CONTACTS_DECLARED_RECENT_PRESENT");
        for(String hidden:recents.hiddenLabels.values())for(int uid:new int[]{plan.selected.fullUid,plan.logical.fullUid})
            ProfileTaskPolicy.need(!java.util.regex.Pattern.compile("(?:^| )A="+uid+":").matcher(hidden).find(),"CONTACTS_DECLARED_HIDDEN_PRESENT");
    }
}
