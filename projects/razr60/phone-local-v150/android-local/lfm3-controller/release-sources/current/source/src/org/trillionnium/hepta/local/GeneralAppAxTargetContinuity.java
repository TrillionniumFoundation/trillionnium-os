package org.trillionnium.hepta.local;

import org.trillionnium.hepta.background.GeneralAppContract;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Pure comparison of two complete AX inventories. It returns a current local
 * ID, never an input permit. Production supplies the retained live
 * AccessibilityNodeInfo objects as identities, not labels, resource IDs,
 * coordinates or serialized source IDs. The caller separately retains the
 * original run, selected UID/task, live window proof and dispatch deadline. */
final class GeneralAppAxTargetContinuity {
    private GeneralAppAxTargetContinuity(){}
    private static final java.util.regex.Pattern CHILD_INDEX = java.util.regex.Pattern.compile("0|[1-9][0-9]{0,2}");

    static final class Entry {
        final String id,parent,path,state,ancestorState;
        final int children;
        final Object identity;
        Entry(String id,String parent,String path,int children,Object identity,
                String state,String ancestorState){
            this.id=id;this.parent=parent;this.path=path;this.children=children;
            this.identity=identity;this.state=state;this.ancestorState=ancestorState;
        }
    }

    static final class Changed extends Exception {
        private final String comparison,sourceId,currentId,sourcePath,currentPath,sourceState,currentState;
        private final Boolean identityEqual;
        Changed(String code){this(code,null,null,null,false,null);}
        private Changed(String code,String comparison,Entry source,Entry current,boolean ancestor,Boolean identityEqual){
            super(code);this.comparison=comparison;this.identityEqual=identityEqual;
            sourceId=source==null?null:source.id;currentId=current==null?null:current.id;
            sourcePath=source==null?null:source.path;currentPath=current==null?null:current.path;
            sourceState=source==null?null:ancestor?source.ancestorState:source.state;
            currentState=current==null?null:ancestor?current.ancestorState:current.state;
        }
        /** Data only. No handle, text, resource value, permission or retry is exported. */
        org.json.JSONObject diagnostic()throws Exception{
            org.json.JSONObject out=new org.json.JSONObject().put("schema","hepta.ax-target-mismatch-diagnostic.v1")
                    .put("failure_code",getMessage()).put("comparison",nil(comparison))
                    .put("source_node_id",nil(sourceId)).put("current_node_id",nil(currentId))
                    .put("source_node_path",nil(sourcePath)).put("current_node_path",nil(currentPath))
                    .put("identity_equal",nil(identityEqual)).put("source_state_sha256",fingerprint(sourceState))
                    .put("current_state_sha256",fingerprint(currentState))
                    .put("grants_action_authority",false).put("grants_retry_authority",false);
            org.json.JSONArray fields=new org.json.JSONArray();boolean available=false;
            if(sourceState!=null&&currentState!=null)try{
                org.json.JSONObject a=new org.json.JSONObject(sourceState),b=new org.json.JSONObject(currentState);
                java.util.TreeSet<String> keys=new java.util.TreeSet<>();
                java.util.Iterator<String> ak=a.keys(),bk=b.keys();while(ak.hasNext())keys.add(ak.next());while(bk.hasNext())keys.add(bk.next());
                for(String key:keys)if(a.has(key)!=b.has(key)||!String.valueOf(a.opt(key)).equals(String.valueOf(b.opt(key))))fields.put(key);
                available=true;
            }catch(org.json.JSONException unavailable){/* Exact non-JSON comparison still fails under the original predicate. */}
            return out.put("changed_state_fields",fields).put("changed_state_fields_available",available);
        }
        private static Object fingerprint(String value){return value==null?org.json.JSONObject.NULL:
                GeneralAppContract.sha(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
        private static Object nil(Object value){return value==null?org.json.JSONObject.NULL:value;}
    }
    private static void requireDiagnostic(boolean condition,String code,String comparison,Entry source,Entry current,
            boolean ancestor,Boolean identityEqual)throws Changed{
        if(!condition)throw new Changed("GENERAL_APP_AX_CONTINUITY_"+code,comparison,source,current,ancestor,identityEqual);
    }
    private static void require(boolean condition,String code)throws Changed{
        if(!condition)throw new Changed("GENERAL_APP_AX_CONTINUITY_"+code);
    }

    /** Generated IDs and child-index paths may change when an unrelated
     * sibling is inserted. The actual target identity, its full subtree,
     * bounds/content/actions and ordered ancestor identities must not change.
     * Only an ancestor's child count may differ; all its other state remains
     * exact. A same-looking replacement or an ambiguous identity is refused. */
    static String currentTarget(Collection<Entry> before,Collection<Entry> current,
            String originalId)throws Changed{
        Inventory old=Inventory.checked(before),now=Inventory.checked(current);
        return currentTarget(old,now,originalId);
    }

    /** One synchronous comparison of the same two complete immutable inventories.
     * Only derived indexes are reused; every target still runs the original
     * identity, state, ancestor and full-subtree predicates. No live read,
     * deadline, permission or input claim is cached here. */
    static final class Comparison {
        private final Collection<Entry> before,current;
        private Inventory old,now;
        private Comparison(Collection<Entry> before,Collection<Entry> current){
            this.before=before==null?null:java.util.Collections.unmodifiableList(new java.util.ArrayList<>(before));
            this.current=current==null?null:java.util.Collections.unmodifiableList(new java.util.ArrayList<>(current));
        }
        String currentTarget(String originalId)throws Changed{
            if(old==null){
                Inventory checkedBefore=Inventory.checked(before),checkedCurrent=Inventory.checked(current);
                old=checkedBefore;now=checkedCurrent;
            }
            return GeneralAppAxTargetContinuity.currentTarget(old,now,originalId);
        }
    }
    static Comparison comparison(Collection<Entry> before,Collection<Entry> current){
        return new Comparison(before,current);
    }
    private static String currentTarget(Inventory old,Inventory now,String originalId)throws Changed{
        Entry selected=old.ids.get(originalId);
        require(selected!=null,"SOURCE_TARGET_MISSING");
        Entry live=now.identities.get(selected.identity);
        require(live!=null,"TARGET_REPLACED_OR_MISSING");

        Entry a=old.parent(selected),b=now.parent(live);
        while(a!=null||b!=null){
            require(a!=null&&b!=null,"ANCESTOR_DEPTH_CHANGED");
            require(a.identity.equals(b.identity),"ANCESTOR_IDENTITY_CHANGED");
            requireDiagnostic(a.ancestorState.equals(b.ancestorState),"ANCESTOR_STATE_CHANGED","ancestor_state",a,b,true,true);
            a=old.parent(a);b=now.parent(b);
        }

        int beforeCount=0,currentCount=0;
        for(Entry entry:old.ids.values())if(within(selected,entry)){
            beforeCount++;
            String relative=entry.path.substring(selected.path.length());
            Entry counterpart=now.paths.get(live.path+relative);
            requireDiagnostic(counterpart!=null&&entry.identity.equals(counterpart.identity),
                    "TARGET_SUBTREE_IDENTITY_CHANGED","target_subtree_identity",entry,counterpart,false,false);
            requireDiagnostic(entry.state.equals(counterpart.state),"TARGET_STATE_CHANGED","target_state",entry,counterpart,false,true);
        }
        for(Entry entry:now.ids.values())if(within(live,entry))currentCount++;
        require(beforeCount==currentCount,"TARGET_SUBTREE_SIZE_CHANGED");
        return live.id;
    }


    /** Closed typed HOME domain. Inventory validation and the ordinary subtree
     * comparator remain unchanged. Only two independently checked readonly hint
     * positions may change identity; their old handles cannot move elsewhere. */
    static String currentProductHomeTarget(Collection<Entry> before,Collection<Entry> current,
            String originalId,ProductHomeControlContinuity.Frame source,
            ProductHomeControlContinuity.Frame prepared)throws Exception{
        Inventory old=Inventory.checked(before),now=Inventory.checked(current);
        require(source!=null&&prepared!=null&&source.sameControl(prepared),"PRODUCT_HOME_CONTROL_CHANGED");
        require(old.ids.size()==source.count&&now.ids.size()==prepared.count,"PRODUCT_HOME_COMPLETE_INVENTORIES");
        for(Entry e:old.ids.values())require(source.entryMatches(e),"PRODUCT_HOME_SOURCE_ROWS");
        for(Entry e:now.ids.values())require(prepared.entryMatches(e),"PRODUCT_HOME_CURRENT_ROWS");
        Entry selected=old.ids.get(originalId),live=now.ids.get(prepared.targetId);
        require(selected!=null&&live!=null&&source.targetId.equals(originalId)
                &&source.targetPath.equals(selected.path)&&source.targetPath.equals(live.path)
                &&selected.identity.equals(live.identity),"PRODUCT_HOME_TARGET_IDENTITY");
        for(String path:source.fixedPaths()){
            Entry a=old.paths.get(path),b=now.paths.get(path);
            require(a!=null&&b!=null&&a.identity.equals(b.identity),"PRODUCT_HOME_CONTROL_IDENTITY");
            require(a.state.equals(b.state),"PRODUCT_HOME_CONTROL_STATE");
        }
        for(String path:source.hintPaths()){
            Entry a=old.paths.get(path),b=now.paths.get(path);
            require(a!=null&&b!=null,"PRODUCT_HOME_HINT_PATH");
            if(!a.identity.equals(b.identity))
                require(!old.identities.containsKey(b.identity)&&!now.identities.containsKey(a.identity),
                        "PRODUCT_HOME_HINT_IDENTITY_REUSED");
        }
        return live.id;
    }

    private static boolean within(Entry root,Entry entry){
        return entry.path.equals(root.path)||entry.path.startsWith(root.path+"/");
    }

    private static final class Inventory {
        final Map<String,Entry> ids=new LinkedHashMap<>(),paths=new HashMap<>();
        final Map<Object,Entry> identities=new HashMap<>();
        Entry parent(Entry entry){return entry.parent.isEmpty()?null:ids.get(entry.parent);}

        static Inventory checked(Collection<Entry> entries)throws Changed{
            require(entries!=null&&!entries.isEmpty()&&entries.size()<=512,"INVENTORY_BOUND");
            Inventory value=new Inventory();
            for(Entry entry:entries){
                require(entry!=null&&entry.id!=null&&!entry.id.isEmpty()&&entry.parent!=null
                        &&entry.path!=null&&!entry.path.isEmpty()&&entry.identity!=null
                        &&entry.state!=null&&!entry.state.isEmpty()&&entry.ancestorState!=null
                        &&!entry.ancestorState.isEmpty()&&entry.children>=0&&entry.children<=512,
                        "INVENTORY_INCOMPLETE");
                require(value.ids.put(entry.id,entry)==null,"DUPLICATE_ID");
                require(value.paths.put(entry.path,entry)==null,"DUPLICATE_PATH");
                require(value.identities.put(entry.identity,entry)==null,"AMBIGUOUS_IDENTITY");
            }
            Map<String,Integer> counts=new HashMap<>();int roots=0;
            for(Entry entry:entries){
                if(entry.parent.isEmpty()){
                    roots++;require("0".equals(entry.path),"ROOT_PATH");
                }else{
                    Entry parent=value.ids.get(entry.parent);
                    require(parent!=null&&entry.path.startsWith(parent.path+"/"),"PARENT_CHAIN");
                    String index=entry.path.substring(parent.path.length()+1);
                    require(CHILD_INDEX.matcher(index).matches(),"CHILD_PATH");
                    require(Integer.parseInt(index)<parent.children,"CHILD_INDEX");
                    Integer count=counts.get(parent.id);counts.put(parent.id,count==null?1:count+1);
                }
            }
            require(roots==1,"ROOT_COUNT");
            for(Entry entry:entries){
                Integer count=counts.get(entry.id);
                require(entry.children==(count==null?0:count),"INCOMPLETE_SUBTREE");
            }
            return value;
        }
    }
}
