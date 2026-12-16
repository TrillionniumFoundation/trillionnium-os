package org.trillionnium.hepta.local;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.trillionnium.hepta.background.FixedIntentTarget;

/** Task-local restrictions for the existing exact new-note contract. Never a
 * planner, permission grant, persistence verifier, intent replay or UI action. */
public final class NotesTaskPhaseGuard {
    public static final String SCHEMA="hepta.notes-task-phase.v1";
    public final String taskId;
    public final TaskAuthorization authorization;
    public final TaskCompletionGate.Contract contract;
    private Domain current;
    private boolean retired;

    public NotesTaskPhaseGuard(String taskId,TaskAuthorization authorization){
        require(taskId!=null&&taskId.matches("[0-9a-f]{32}")&&authorization!=null,"task and immutable authorization required");
        this.taskId=taskId;this.authorization=authorization;
        contract=TaskCompletionGate.Contract.parse(authorization.immutableOwner(),authorization);
    }
    public boolean supported(){return TaskCompletionGate.NOTES.equals(contract.kind);}
    public synchronized void retire(){retired=true;current=null;}

    public synchronized Projection prepare(TaskCompletionGate completion,NotesCompletionEvidence.Frame frame){
        require(!retired&&frame!=null&&frame.observationId!=null&&frame.observationId.matches("[0-9a-f]{32}"),"live observed frame required");
        if(completion!=null)require(taskId.equals(completion.taskId)
                &&(contract.contractSha256.equals(completion.contract.contractSha256)
                    ||(!supported()&&completion.boundNonNotesNativeContract(authorization))),"foreign completion contract");
        TaskCompletionGate.NotesPhase facts=completion==null?null:completion.notesPhase(frame);
        String phase="unrestricted";boolean create=false;String item=null;
        if(supported()){
            phase="observation_required";
            if(facts!=null&&facts.domainValid){
                if(!facts.launchProved){
                    if(ownerTitleUnsupported(facts))phase="named_title_adapter_unavailable";
                    else{phase="create_required";create=true;}
                }
                else if(facts.opaqueExit(frame))phase="leave_opaque_created_editor_once";
                else if(facts.opaqueReopen(frame)&&facts.currentListItem!=null){phase="reopen_newly_inserted_item";item=facts.currentListItem;}
                else if(!facts.editorObserved)phase="await_created_editor";
                else if(facts.reopened&&facts.currentBody&&facts.currentTitle)phase="verify_reopened_editor";
                else if(facts.listObserved&&facts.currentListItem!=null){phase="reopen_saved_item";item=facts.currentListItem;}
                else if(!facts.listObserved&&facts.currentBody&&facts.currentTitle)phase="leave_created_editor";
                else if(contract.title!=null&&facts.currentBody&&!facts.currentTitle)phase="await_created_title";
            }
        }
        return new Projection(this,frame,phase,create,item,facts);
    }
    private boolean ownerTitleUnsupported(TaskCompletionGate.NotesPhase facts){
        return contract.title!=null&&!facts.namedTitleIntentSupported;
    }
    /** The unchanged model JSON selects notes.create(text). Only this current
     * owner/phase may supply the separate compiled TITLE extra; it grants no tool. */
    public synchronized String titleForCreate(ActionDecision action,FixedIntentTarget target){
        requireCurrent(action);
        if(!supported()||contract.title==null)return null;
        require(current!=null&&current.projection.createAllowed&&current.projection.currentFacts!=null
                &&current.projection.currentFacts.namedTitleIntentSupported
                &&"notes.create".equals(action.action)&&target!=null&&"notes.create".equals(target.action)
                &&target.uid==current.projection.currentFacts.installedUid
                &&NotesCompletionEvidence.NOTES.equals(target.packageName),"named title requires the current installed create domain");
        org.trillionnium.hepta.background.FixedIntentTools.validateNotesTitle(action.action,contract.title);
        return contract.title;
    }
    /** Only the final budgeted action domain is published. A repair replaces it;
     * a late decision cannot borrow an older or another task's domain. */
    public synchronized void publish(Domain domain){
        require(!retired&&domain!=null&&domain.projection.owner==this,"foreign or retired domain");current=domain;
    }
    public synchronized void requireCurrent(ActionDecision action){
        require(!retired,"task retired");
        // Legacy service tests/uses for unknown goals retain their original gates.
        // A supported new-note goal always requires an explicitly published frame.
        if(current==null){require(!supported(),"supported task has no published action domain");return;}
        current.requireAction(action);
    }
    public synchronized void requireCurrent(Domain expected,ActionDecision action)throws ActionDecision.InvalidActionException{
        try{require(!retired&&expected!=null&&expected==current,"action domain retired or replaced");expected.requireAction(action);}
        catch(IllegalStateException denied){throw new ActionDecision.InvalidActionException(denied.getMessage());}
    }
    private static void require(boolean ok,String why){if(!ok)throw new IllegalStateException("notes_task_phase: "+why);}

    public static final class Projection {
        private final NotesTaskPhaseGuard owner;
        public final String phase,observationId,packageName,backgroundGeneration;
        public final int displayId;
        private final boolean createAllowed;
        private final String listItem;
        private final TaskCompletionGate.NotesPhase currentFacts;
        private Projection(NotesTaskPhaseGuard owner,NotesCompletionEvidence.Frame frame,String phase,boolean create,String item,
                           TaskCompletionGate.NotesPhase facts){
            this.owner=owner;this.phase=phase;observationId=frame.observationId;packageName=frame.packageName;
            displayId=frame.displayId;backgroundGeneration=frame.backgroundGeneration;createAllowed=create;listItem=item;currentFacts=facts;
        }
        /** Null retains the existing generic tool set. A proved current editor
         * or list narrows this task only; no action or target is added. */
        public Set<String> toolMask(){
            if("verify_reopened_editor".equals(phase))return Collections.singleton("done");
            if("await_created_editor".equals(phase)||"await_created_title".equals(phase)||"named_title_adapter_unavailable".equals(phase))return Collections.unmodifiableSet(new TreeSet<String>(
                    java.util.Arrays.asList("wait","done")));
            if("leave_created_editor".equals(phase)||"leave_opaque_created_editor_once".equals(phase))return Collections.unmodifiableSet(new TreeSet<String>(
                    java.util.Arrays.asList("back","wait","done")));
            return ("reopen_saved_item".equals(phase)||"reopen_newly_inserted_item".equals(phase))?Collections.unmodifiableSet(new TreeSet<String>(
                    java.util.Arrays.asList("click","wait","done"))):null;
        }
        public Set<String> openPackages(Set<String> supplied){
            Set<String> out=new TreeSet<String>(supplied);
            if(owner.supported())out.retainAll(Collections.singleton(NotesCompletionEvidence.NOTES));
            if(toolMask()!=null)out.clear();
            return out;
        }
        public Map<String,ObservedScrollActions> scrolls(Map<String,ObservedScrollActions> supplied){
            return toolMask()==null?new TreeMap<String,ObservedScrollActions>(supplied):new TreeMap<String,ObservedScrollActions>();
        }
        public Set<String> clicks(Set<String> supplied){
            Set<String> out=new TreeSet<String>(supplied);
            if(!owner.supported())return out;
            if("reopen_saved_item".equals(phase)||"reopen_newly_inserted_item".equals(phase))out.retainAll(Collections.singleton(listItem));else out.clear();
            return out;
        }
        /** This literal-body contract supplies its entire text once through
         * notes.create; later replacement/submit never belongs to its workflow. */
        public Set<String> edits(Set<String> supplied){return owner.supported()?new TreeSet<String>():new TreeSet<String>(supplied);}
        public <T> Map<String,T> submits(Map<String,T> supplied){return owner.supported()?new TreeMap<String,T>():new TreeMap<String,T>(supplied);}
        public Map<String,FixedIntentTarget> fixedTargets(Map<String,FixedIntentTarget> supplied){
            if(supplied==null)return null;
            Map<String,FixedIntentTarget> out=new TreeMap<String,FixedIntentTarget>(supplied);
            out.keySet().retainAll(owner.authorization.allowedTools);
            if(owner.supported()){
                out.remove("web.search");
                if(!createAllowed)out.remove("notes.create");
            }
            return out;
        }
        public Map<String,String> exactPayloads(Map<String,FixedIntentTarget> supplied){
            Map<String,String> out=new TreeMap<String,String>();
            if(owner.supported()&&createAllowed&&supplied!=null&&supplied.containsKey("notes.create"))out.put("notes.create",owner.contract.body);
            return Collections.unmodifiableMap(out);
        }
        public Domain bind(Set<String> clicks,Set<String> edits,Set<String> submits,Map<String,FixedIntentTarget> fixed){
            // Legacy callers never acquire unobserved launcher or scroll targets.
            return bind(clicks,edits,submits,fixed,Collections.<String>emptySet(),Collections.<String,ObservedScrollActions>emptyMap());
        }
        public Domain bind(Set<String> clicks,Set<String> edits,Set<String> submits,Map<String,FixedIntentTarget> fixed,
                           Set<String> packages,Map<String,ObservedScrollActions> scrolls){
            Map<String,java.util.List<String>> directions=new TreeMap<String,java.util.List<String>>();
            for(Map.Entry<String,ObservedScrollActions> entry:scrolls.entrySet()){
                require(entry.getValue()!=null,"missing observed scroll capability");
                if(entry.getValue().hasAny())directions.put(entry.getKey(),entry.getValue().directions);
            }
            require((clicks.isEmpty()||owner.authorization.allowedTools.contains("click"))
                    &&(edits.isEmpty()||owner.authorization.allowedTools.contains("type"))
                    &&(submits.isEmpty()||owner.authorization.allowedTools.contains("submit"))
                    &&(packages.isEmpty()||owner.authorization.allowedTools.contains("open"))
                    &&(directions.isEmpty()||owner.authorization.allowedTools.contains("scroll"))
                    &&(fixed==null||owner.authorization.allowedTools.containsAll(fixed.keySet())),"domain exceeds immutable tool authorization");
            require(clicks(clicks).equals(clicks)&&edits(edits).equals(edits),"domain includes removed node capability");
            require(!owner.supported()||submits.isEmpty(),"new-note domain includes submit");
            require(openPackages(packages).equals(packages),"domain includes unrelated launcher target");
            require(toolMask()==null||directions.isEmpty(),"verified phase domain includes scroll");
            require(fixed==null||fixedTargets(fixed).keySet().equals(fixed.keySet()),"domain includes removed fixed tool");
            return new Domain(this,clicks,edits,submits,fixed,packages,directions);
        }
        public Map<String,Object> evidence(){
            Map<String,Object> o=new LinkedHashMap<String,Object>();o.put("schema",SCHEMA);o.put("task_id",owner.taskId);
            o.put("owner_sha256",owner.contract.ownerSha256);o.put("contract_sha256",owner.contract.contractSha256);
            o.put("supported",owner.supported());o.put("phase",phase);o.put("observation_id",observationId);
            o.put("display_id",displayId);o.put("background_generation",backgroundGeneration);o.put("grants_tool_authority",false);
            o.put("automatic_dispatch",false);
            if(owner.supported()){
                o.put("expected_body_sha256",owner.contract.bodySha256);
                o.put("current_surface",currentFacts==null?"unverified":currentFacts.currentSurface());
                o.put("current_list_item_node_id",currentFacts==null?null:currentFacts.currentListItem);
                o.put("current_editor_body_matched",currentFacts!=null&&currentFacts.currentBody);
                if(owner.contract.title!=null){
                    o.put("expected_title_sha256",owner.contract.titleSha256);
                    o.put("current_editor_title_matched",currentFacts!=null&&currentFacts.currentTitle);
                    o.put("notes_create_expected_title",createAllowed?owner.contract.title:null);
                    o.put("notes_title_extra_name",org.trillionnium.hepta.background.FixedIntentTools.NOTES_TITLE_EXTRA);
                    o.put("notes_title_bound_to_complete_owner",true);
                    o.put("named_title_adapter_available",currentFacts!=null&&currentFacts.namedTitleIntentSupported);
                }
                o.put("task_tool_filter",toolMask());
                o.put("direct_text_replacement_allowed",false);o.put("notes_create_expected_text",createAllowed?owner.contract.body:null);
                o.put("next_goal",nextGoal());
            }
            return o;
        }
        private String nextGoal(){
            if(owner.contract.title!=null&&"create_required".equals(phase))return "由模型选择 notes.create，text 逐字传入 OWNER 正文。同一固定 Intent 将按完整 OWNER 独立附送已核验的标题，不能把标题合入正文或增加 JSON 字段。后续仍须观察保存列表并重新打开核对两项。";
            if("await_created_title".equals(phase))return "本次新建已派发且正文可见，但独立标题尚未逐字匹配。只能重新观察或如实结束，不能重发创建、修改其它笔记或把正文当作标题。";
            if("named_title_adapter_unavailable".equals(phase))return "当前安装身份没有已核验的独立标题入口；不得丢弃标题、改写正文或使用主屏幕。";
            if("create_required".equals(phase))return "由模型选择可用 notes.create，逐字传入 OWNER 正文；当前已有编辑器不能当成本次新笔记。";
            if("await_created_editor".equals(phase))return "新建入口已派发，等待并观察本次正文；入口接受不等于正文已出现或保存。";
            if("leave_created_editor".equals(phase))return (owner.contract.title==null?"本次正文已观察。":"本次独立标题和正文已逐字观察。")+ "下一目标是离开编辑器并观察真实笔记列表；可选择 back，可能先关闭输入法，须复查。正文、标题或分类不是保存按钮；back 被接受不等于保存。";
            if("reopen_saved_item".equals(phase))return owner.contract.title==null?"由模型点击当前列表中已核验的同一正文条目，随后重新观察完整正文。":"由模型点击当前列表中标题和正文均已核验的同一条目，随后重新观察并逐字核对两项。";
            if("verify_reopened_editor".equals(phase))return (owner.contract.title==null
                    ?"当前屏幕是同一条目重新打开后的笔记编辑器，当前完整正文已逐字匹配。"
                    :"当前屏幕是同一条目重新打开后的笔记编辑器，当前独立标题和完整正文均已逐字匹配。")
                    +"本次创建、保存列表和点击同一条目重开的证据已齐全。由模型选择 done 如实结束；成功仍须通过原完成门复核。本次任务要求的核对已经完成，此阶段无需继续等待、返回列表、点击或编辑。";
            if(currentFacts!=null&&currentFacts.currentBody&&currentFacts.listObserved&&!currentFacts.reopened)
                return "当前正文完整可见，但尚缺由模型从已核验列表点击同一条目后的重开证据；正文可见不等于已完成该核验。";
            return "当前没有足以允许笔记编辑的本任务证据；复查观察，无法确认时报告 partial 或 failure。";
        }
    }
    public static final class Domain {
        public final Projection projection;
        public final Set<String> clickIds,editIds,submitIds,fixedActions,openPackages,toolMask;
        public final Map<String,java.util.List<String>> scrollDirections;
        private Domain(Projection p,Set<String> clicks,Set<String> edits,Set<String> submits,Map<String,FixedIntentTarget> fixed,
                       Set<String> packages,Map<String,java.util.List<String>> scrolls){
            projection=p;clickIds=immutable(clicks);editIds=immutable(edits);submitIds=immutable(submits);
            fixedActions=immutable(fixed==null?Collections.<String>emptySet():fixed.keySet());
            openPackages=immutable(packages);toolMask=p.toolMask();
            scrollDirections=Collections.unmodifiableMap(new TreeMap<String,java.util.List<String>>(scrolls));
        }
        public void requireAction(ActionDecision action){
            require(action!=null&&projection.observationId.equals(action.observationId),"action belongs to another observation");
            require(toolMask==null||toolMask.contains(action.action),"tool absent from verified current-phase domain");
            if(("leave_opaque_created_editor_once".equals(projection.phase)&&"back".equals(action.action))
                    ||("reopen_newly_inserted_item".equals(projection.phase)&&"click".equals(action.action)))
                require(projection.currentFacts.ownsOpaqueChild(action),"opaque editor requires the original one-use tool child");
            if("click".equals(action.action))require(action.nodeId!=null&&clickIds.contains(action.nodeId),"click absent from current permitted domain");
            if("type".equals(action.action))require(action.nodeId!=null&&editIds.contains(action.nodeId),"type absent from current permitted domain");
            if("submit".equals(action.action))require(action.nodeId!=null&&submitIds.contains(action.nodeId),"submit absent from current permitted domain");
            if(projection.owner.supported()){
                if("open".equals(action.action))require(openPackages.contains(action.packageName),"open absent from current task domain");
                if("scroll".equals(action.action)){
                    java.util.List<String> directions=scrollDirections.get(action.nodeId);
                    require(directions!=null&&directions.contains(action.direction),"scroll absent from current observed domain");
                }
                if(org.trillionnium.hepta.background.FixedIntentTools.isTool(action.action))
                    require(fixedActions.contains(action.action),"fixed tool absent from current task domain");
            }
            if(projection.owner.supported()&&"notes.create".equals(action.action)){
                require(projection.createAllowed&&fixedActions.contains("notes.create"),"new-note entry unavailable in current phase");
                require(projection.owner.contract.body.equals(action.text),"new-note payload differs from immutable OWNER body");
            }
        }
        public void requireCurrent(ActionDecision action)throws ActionDecision.InvalidActionException{projection.owner.requireCurrent(this,action);}
        private static Set<String> immutable(Set<String> values){return Collections.unmodifiableSet(new TreeSet<String>(values));}
    }
}
