package org.trillionnium.hepta.background;

import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Additional interpretation of the independent checker's same complete live
 * and Recents samples. Serialized facts never create cleanup/effect authority. */
final class ContactsReadOnlyAbsence {
    private ContactsReadOnlyAbsence(){}
    private static void need(boolean b,String c)throws Exception{ExplicitReadOnlyContract.need(b,c);}
    private static int n(JSONObject o,String k)throws Exception{return ExplicitReadOnlyContract.integer(o,k);}
    static JSONObject record(ContactsReadOnlyPlan plan,ProfileTaskPolicy.Snapshot live,String raw,JSONObject liveProof)throws Exception{
        ContactsReadOnlyPlan.requireAbsent(live,PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw),plan);
        JSONArray roots=new JSONArray(),leaves=new JSONArray();
        TreeMap<Integer,ProfileTaskPolicy.Root> r=new TreeMap<Integer,ProfileTaskPolicy.Root>();
        TreeMap<Integer,ProfileTaskPolicy.Leaf> l=new TreeMap<Integer,ProfileTaskPolicy.Leaf>();
        for(ProfileTaskPolicy.Root v:live.roots)r.put(v.id,v);l.putAll(live.leaves);
        for(ProfileTaskPolicy.Root v:r.values())roots.put(new JSONObject().put("id",v.id).put("display",v.display).put("user",v.user)
                .put("activities",v.activities).put("visible",v.visible).put("base",v.base==null?JSONObject.NULL:v.base).put("top",v.top==null?JSONObject.NULL:v.top));
        for(ProfileTaskPolicy.Leaf v:l.values())leaves.put(new JSONObject().put("id",v.id).put("parent",v.parent).put("display",v.display)
                .put("user",v.user).put("name",v.name==null?JSONObject.NULL:v.name));
        JSONObject out=new JSONObject().put("schema","hepta.contacts-readonly-current-absence.v1").put("plan_sha256",plan.sha256)
                .put("observed_component_wire",plan.logical.wire()).put("current_installations_verified",true)
                .put("live_snapshot_sha256",liveProof.getString("snapshot_sha256")).put("recents_raw_sha256",ProfileIdentity.sha(raw))
                .put("roots",roots).put("leaves",leaves).put("declared_members_absent",true).put("grants_action_authority",false);
        require(out,plan,liveProof,raw);return out;
    }
    private static String component(JSONObject o,String key)throws Exception{
        Object v=o.get(key);need(v==JSONObject.NULL||v instanceof String,"CONTACTS_ABSENCE_COMPONENT_TYPE");
        if(v==JSONObject.NULL)return null;String s=(String)v;
        need(s.length()<=1024&&s.matches("[A-Za-z0-9_.$]+(?:/[A-Za-z0-9_.$]+)?"),"CONTACTS_ABSENCE_COMPONENT");return s;
    }
    static void require(JSONObject o,ContactsReadOnlyPlan plan,JSONObject live,String raw)throws Exception{
        ExplicitReadOnlyContract.keys(o,"schema","plan_sha256","observed_component_wire","current_installations_verified","live_snapshot_sha256",
                "recents_raw_sha256","roots","leaves","declared_members_absent","grants_action_authority");
        need("hepta.contacts-readonly-current-absence.v1".equals(o.getString("schema"))&&plan.sha256.equals(o.getString("plan_sha256"))
                &&plan.logical.wire().equals(o.getString("observed_component_wire"))&&Boolean.TRUE.equals(o.get("current_installations_verified"))
                &&Boolean.TRUE.equals(o.get("declared_members_absent"))&&Boolean.FALSE.equals(o.get("grants_action_authority"))
                &&ProfileIdentity.sha(raw).equals(o.getString("recents_raw_sha256")),"CONTACTS_ABSENCE_DOMAIN");
        JSONArray rs=o.getJSONArray("roots"),ls=o.getJSONArray("leaves");
        need(rs.length()>0&&rs.length()<=ProfileTaskPolicy.MAX_ROOTS&&rs.length()==n(live,"root_count")
                &&ls.length()<=ProfileTaskPolicy.MAX_LEAVES&&ls.length()==n(live,"leaf_count"),"CONTACTS_ABSENCE_CENSUS_BOUND");
        TreeMap<Integer,String> roots=new TreeMap<Integer,String>(),leaves=new TreeMap<Integer,String>();
        TreeMap<Integer,Integer> rootDisplays=new TreeMap<Integer,Integer>();Set<Integer> ids=new TreeSet<Integer>();
        for(int i=0;i<rs.length();i++){JSONObject r=rs.getJSONObject(i);ExplicitReadOnlyContract.keys(r,"id","display","user","activities","visible","base","top");
            int id=n(r,"id"),display=n(r,"display"),user=n(r,"user"),activities=n(r,"activities");Object visible=r.get("visible");
            String base=component(r,"base"),top=component(r,"top");
            need(id>0&&display>=0&&user>=0&&activities>=0&&activities<=ProfileTaskPolicy.MAX_LEAVES&&visible instanceof Boolean,
                    "CONTACTS_ABSENCE_ROOT");
            need(user!=10||!plan.isDeclaredPackage(base)&&!plan.isDeclaredPackage(top),"CONTACTS_DECLARED_LIVE_PRESENT");
            need(roots.put(id,id+":"+display+":"+user+":"+activities+":"+visible+":"+base+":"+top)==null,"CONTACTS_ABSENCE_DUPLICATE_ROOT");
            ids.add(id);rootDisplays.put(id,display);
        }
        for(int i=0;i<ls.length();i++){JSONObject l=ls.getJSONObject(i);ExplicitReadOnlyContract.keys(l,"id","parent","display","user","name");
            int id=n(l,"id"),parent=n(l,"parent"),display=n(l,"display"),user=n(l,"user");String name=component(l,"name");
            need(id>0&&parent>0&&display>=0&&user>=0&&rootDisplays.containsKey(parent)&&rootDisplays.get(parent)==display,"CONTACTS_ABSENCE_LEAF");
            need(user!=10||!plan.isDeclaredPackage(name),"CONTACTS_DECLARED_LIVE_PRESENT");
            need(leaves.put(id,id+":"+parent+":"+display+":"+user+":"+name)==null,"CONTACTS_ABSENCE_DUPLICATE_LEAF");ids.add(id);
        }
        Set<Integer> observed=new TreeSet<Integer>();JSONArray all=live.getJSONArray("all_task_ids");
        for(int i=0;i<all.length();i++){Object v=all.get(i);need(v instanceof Integer||v instanceof Long,"CONTACTS_ABSENCE_LIVE_ID_TYPE");long id=((Number)v).longValue();
            need(id>0&&id<=Integer.MAX_VALUE&&observed.add((int)id),"CONTACTS_ABSENCE_LIVE_ID");}
        StringBuilder canonical=new StringBuilder("roots\n");for(String row:roots.values())canonical.append(row).append('\n');canonical.append("leaves\n");
        for(String row:leaves.values())canonical.append(row).append('\n');String sha=ProfileIdentity.sha(canonical.toString());
        need(ids.equals(observed)&&sha.equals(live.getString("snapshot_sha256"))&&sha.equals(o.getString("live_snapshot_sha256")),"CONTACTS_ABSENCE_COMPLETE_SAMPLE_JOIN");
        PublicOwnGroupPhysicalFence.RecentCensus census=PublicOwnGroupPhysicalFence.inspectHistoryCandidates(raw);
        census.requireHistoryCandidatesDetached(ids);
        for(PublicOwnGroupPhysicalFence.RecentRecord row:census.records.values())need(row.uid!=plan.selected.fullUid&&row.uid!=plan.logical.fullUid
                &&!(row.user==10&&(plan.isDeclaredPackage(row.base)||plan.isDeclaredPackage(row.activity))),"CONTACTS_DECLARED_RECENT_PRESENT");
        for(String hidden:census.hiddenLabels.values())for(int uid:new int[]{plan.selected.fullUid,plan.logical.fullUid})
            need(!java.util.regex.Pattern.compile("(?:^| )A="+uid+":").matcher(hidden).find(),"CONTACTS_DECLARED_HIDDEN_PRESENT");
    }
}
