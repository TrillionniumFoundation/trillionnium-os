package org.trillionnium.hepta.background;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Labels remain in the full recent census. These checks describe their lack
 * of current attachment; they confer no ownership, task scope, or effects and
 * make no claim about the lifetime of a retained framework object. */
final class DetachedForeignHiddenRead {
    private static final Pattern UID=Pattern.compile("(?:^| )A=([0-9]+):([^ }]+)");
    private static final Pattern LABEL=Pattern.compile("^Task\\{([0-9a-f]{1,32}) #([1-9][0-9]{0,9}) type=standard A=([1-9][0-9]{0,9}):([A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+)\\}$");
    private DetachedForeignHiddenRead(){}
    private static void need(boolean ok,String code){PublicRetiredForeignObservation.need(ok,code);}
    private static int number(String value){
        need(value!=null&&value.length()>0&&value.length()<=10,"RETIRED_HIDDEN_NUMBER");
        long n=Long.parseLong(value);
        need(n>0&&n<=Integer.MAX_VALUE&&Long.toString(n).equals(value),"RETIRED_HIDDEN_NUMBER");
        return (int)n;
    }
    static final class Label {
        final int id,uid;
        final String token,packageName,raw;
        private Label(int key,String value,ProfileInstallation target,int ownerUid){
            Matcher m=LABEL.matcher(value);need(m.matches(),"RETIRED_HIDDEN_LABEL_FORMAT");
            id=number(m.group(2));uid=number(m.group(3));token=m.group(1);packageName=m.group(4);raw=value;
            need(id==key&&uid/100000==target.profile.userId&&uid%100000>=10000&&uid%100000<90000,
                    "RETIRED_HIDDEN_PROFILE_IDENTITY");
            need(uid!=target.fullUid&&!packageName.equals(target.packageName)
                    &&!packageName.equals(PublicRetiredForeignObservation.OWNER)
                    &&(ownerUid<0||uid%100000!=ownerUid%100000),"RETIRED_HIDDEN_TARGET_OR_OWNER");
        }
    }
    /** Discovery only. The complete independent read must join every returned
     * label before one of them may enter retainedForeign.hidden(). */
    static Map<Integer,Label> candidates(PublicOwnGroupPhysicalFence.RecentCensus census,String activities,
            ProfileInstallation target,int ownerUid){
        need(census!=null&&activities!=null&&target!=null&&target.profile.userId==10
                &&target.profile.parentUserId==0&&(ownerUid==-1||ownerUid>=10000&&ownerUid<90000),
                "RETIRED_HIDDEN_DISCOVERY_CONTEXT");
        Map<Integer,ProfileTaskFragments.EmptyTask> retained=ProfileTaskFragments.emptyFragmentTasks(
                ProfileTaskFragments.parse(activities),activities);
        Map<Integer,Label> out=new LinkedHashMap<Integer,Label>();Set<String> tokens=new LinkedHashSet<String>();
        for(Map.Entry<Integer,String> entry:census.hiddenLabels.entrySet()){
            if(census.records.containsKey(entry.getKey())||retained.containsKey(entry.getKey()))continue;
            Matcher uid=UID.matcher(entry.getValue());
            if(!uid.find())continue;
            int fullUid=number(uid.group(1));need(!uid.find(),"RETIRED_HIDDEN_UID_AMBIGUOUS");
            if(fullUid/100000!=target.profile.userId)continue;
            Label row=new Label(entry.getKey(),entry.getValue(),target,ownerUid);
            need(tokens.add(row.token)&&out.put(row.id,row)==null,"RETIRED_HIDDEN_DUPLICATE");
            for(PublicOwnGroupPhysicalFence.RecentRecord other:census.records.values())
                need(!row.token.equals(other.token),"RETIRED_HIDDEN_RECENT_TOKEN_REUSED");
        }
        need(out.size()<=ProfileTaskPolicy.MAX_LEAVES,"RETIRED_HIDDEN_CENSUS_BOUND");
        return Collections.unmodifiableMap(out);
    }
    static Set<Integer> ids(Map<Integer,Label> rows){return new LinkedHashSet<Integer>(rows.keySet());}
    static Set<String> tokens(Map<Integer,Label> rows){
        Set<String> out=new LinkedHashSet<String>();for(Label row:rows.values())out.add(row.token);
        need(out.size()==rows.size(),"RETIRED_HIDDEN_DUPLICATE");return out;
    }
    static void same(Map<Integer,Label> expected,Map<Integer,Label> actual){
        need(expected.keySet().equals(actual.keySet()),"RETIRED_HIDDEN_MEMBERSHIP_CHANGED");
        for(int id:expected.keySet())need(expected.get(id).raw.equals(actual.get(id).raw),"RETIRED_HIDDEN_LABEL_CHANGED");
    }
    static void activities(Map<Integer,Label> rows,String raw){
        if(rows.isEmpty())return;
        ProfileTaskFragments.requireDetachedAbsent(ProfileTaskFragments.parseComplete(raw),ids(rows),tokens(rows));
    }
    static void binder(Map<Integer,Label> rows,Map<Integer,PublicRetiredForeignObservation.TaskRow> complete){
        if(rows.isEmpty())return;
        need(complete!=null&&!complete.isEmpty(),"RETIRED_HIDDEN_BINDER_CENSUS");
        for(PublicRetiredForeignObservation.TaskRow row:complete.values()){
            need(!rows.containsKey(row.root.id)&&!rows.containsKey(row.parent),"RETIRED_HIDDEN_BINDER_ATTACHED");
            for(int child:row.childIds)need(!rows.containsKey(child),"RETIRED_HIDDEN_BINDER_ATTACHED");
        }
    }
    static void outside(Map<Integer,Label> rows,int root,int leaf){
        need(!rows.containsKey(root)&&!rows.containsKey(leaf),"RETIRED_HIDDEN_OWNED_COLLISION");
    }
}
