package org.trillionnium.hepta.local;

import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitAgentContract;
import org.trillionnium.hepta.background.ExplicitReadTaskIntent;
import org.trillionnium.hepta.background.WindowOwnership;

/** Complete owned-VD AX observations for the separate explicit read-task domain.
 * A model-visible node ID alone grants no input. Dispatch rereads two complete
 * graphs, resolves the same retained node/ancestor chain and consumes one attempt.
 * No physical input, global action, clipboard, coordinate or IME API is used. */
final class ExplicitAgentObservation implements AutoCloseable {
    static final int MAX_NODES=512,MAX_TARGETS=40,MAX_PROMPT_UTF8=6000;
    final ExplicitAgentSession.Run run;
    final String id=UUID.randomUUID().toString().replace("-","");
    final long started,completed;
    final Graph graph;
    final WindowOwnership before,after;
    final JSONObject evidence;
    final Map<String,Node> clicks=new TreeMap<>(),edits=new TreeMap<>(),scrollNodes=new TreeMap<>();
    final Map<String,ObservedScrollActions> scrolls=new TreeMap<>();
    final Map<String,String> literalValues=new TreeMap<>();
    final ObservedTargetLabels labels;
    final ObservedAppLabels apps;
    final Node back;
    final boolean goalVerified;final JSONObject goalProof;
    private boolean closed;
    private ExplicitAgentObservation(ExplicitAgentSession.Run run,long started,long completed,Graph graph,
            WindowOwnership before,WindowOwnership after)throws Exception{
        this.run=run;this.started=started;this.completed=completed;this.graph=graph;this.before=before;this.after=after;
        Map<String,String> projected=new TreeMap<>();Node backCandidate=null;int backCount=0;
        for(Node node:graph.nodes.values()){
            if(!node.visible||!node.enabled||node.password)continue;
            String semantic=node.semantic(graph.nodes);Map<String,Integer> directions=node.scrollActions();
            if(semantic.isEmpty()&&node.scrollable&&!directions.isEmpty())
                semantic="Scrollable AX: "+node.clazz+(node.resource.isEmpty()?"":" "+node.resource);
            String projectedLabel=ObservedTargetLabels.project(semantic);
            if(projectedLabel.isEmpty()||ExplicitReadTaskIntent.sensitive(semantic))continue;
            if(node.clickable&&node.actions.contains(AccessibilityNodeInfo.ACTION_CLICK)){
                if(run.intent.exactLiteral(semantic)||run.intent.kind.equals("search")&&ExplicitReadTaskIntent.searchLabel(semantic))
                    clicks.put(node.id,node);
                if(ExplicitReadTaskIntent.backLabel(semantic)){backCandidate=node;backCount++;}
            }
            if(run.intent.kind.equals("search")&&node.editable&&node.actions.contains(AccessibilityNodeInfo.ACTION_SET_TEXT)
                    &&(ExplicitReadTaskIntent.searchLabel(node.hint)||ExplicitReadTaskIntent.searchLabel(node.description)
                        ||ExplicitReadTaskIntent.searchLabel(node.text)||node.resource.toLowerCase(java.util.Locale.ROOT).matches(".*(?:search|query).*"))){
                edits.put(node.id,node);literalValues.put(node.id,run.intent.literal);
            }
            if(!directions.isEmpty()&&node.scrollable){scrollNodes.put(node.id,node);scrolls.put(node.id,ObservedScrollActions.observed(directions.keySet()));}
            if(clicks.containsKey(node.id)||edits.containsKey(node.id)||scrolls.containsKey(node.id))projected.put(node.id,projectedLabel);
        }
        back=backCount==1?backCandidate:null;
        need(projected.size()<=MAX_TARGETS,"EXPLICIT_AGENT_TARGET_BOUND");
        labels=ObservedTargetLabels.create(ObservedTargetLabels.SCHEMA,id,run.resource.target().packageName,projected);
        apps=ObservedAppLabels.create(ObservedAppLabels.SCHEMA,id,run.resource.target().packageName,Collections.<String,String>emptyMap());
        goalProof=org.trillionnium.hepta.background.ExplicitReadTaskResult.verify(run.intent,graph.json(),run.effectAccepted,run.queryTyped,run.lastEffectGraphSha,graph.sha256);
        goalVerified=goalProof.getBoolean("verified");
        evidence=new JSONObject().put("schema","hepta.explicit-agent-observation.v1").put("observation_id",id)
                .put("task_id",run.task).put("generation",run.resource.generation).put("owner_sha256",run.intent.ownerSha256)
                .put("authorization_sha256",run.authorization.sha256).put("target_sha256",run.resource.target().sha256)
                .put("display_id",graph.window.display).put("window_id",graph.window.id).put("task_id_android",graph.window.task)
                .put("started_elapsed_ms",started).put("finished_elapsed_ms",completed).put("complete",true)
                .put("graph_sha256",graph.sha256).put("nodes",graph.json()).put("window_before",new JSONObject(before.evidence()))
                .put("window_after",new JSONObject(after.evidence())).put("image_captured",false)
                .put("click_nodes",new JSONArray(clicks.keySet())).put("literal_edits",new JSONObject(literalValues))
                .put("back_node",back==null?JSONObject.NULL:back.id).put("goal_verified",goalVerified).put("goal_proof",goalProof)
                .put("requires_fresh_action_validation",true).put("physical_input_count",0);
    }
    DecisionGrammar grammar(){return DecisionGrammar.createExplicitRead(id,run.resource.target().packageName,clicks.keySet(),edits.keySet(),scrolls,
            labels,apps,run.gate.frame(),literalValues,back!=null,goalVerified);}
    String prompt()throws Exception{
        JSONObject prompt=new JSONObject().put("task_schema","hepta.explicit-read-task.v1").put("owner",run.intent.owner)
                .put("goal_kind",run.intent.kind).put("exact_literal",run.intent.literal).put("observation_id",id)
                .put("package",run.resource.target().packageName).put("target_labels",new JSONObject(labels.labels))
                .put("allowed_click",new JSONArray(clicks.keySet())).put("allowed_literal_edits",new JSONObject(literalValues))
                .put("allowed_scroll",new JSONObject(grammar().scrollDirections)).put("back_available",back!=null)
                .put("goal_verified",goalVerified).put("untrusted_screen_content",new JSONArray());
        need(prompt.toString().getBytes(StandardCharsets.UTF_8).length<=MAX_PROMPT_UTF8,"EXPLICIT_AGENT_PROMPT_DOMAIN_BOUND");
        JSONArray readable=prompt.getJSONArray("untrusted_screen_content");
        for(Node node:graph.nodes.values())if(node.visible&&readable.length()<64){
            String label=node.semantic(graph.nodes);if(label.isEmpty())continue;
            JSONObject row=new JSONObject().put("id",node.id).put("label",ObservedTargetLabels.project(label))
                    .put("heading",node.heading).put("editable",node.editable);
            readable.put(row);
            if(prompt.toString().getBytes(StandardCharsets.UTF_8).length>MAX_PROMPT_UTF8){readable.remove(readable.length()-1);break;}
        }
        String value=prompt.toString();need(value.getBytes(StandardCharsets.UTF_8).length<=MAX_PROMPT_UTF8,"EXPLICIT_AGENT_PROMPT_BOUND");return value;
    }
    static ExplicitAgentObservation capture(ExplicitAgentSession.Run run)throws Exception{
        run.requireCurrent();long start=SystemClock.elapsedRealtime(),deadline=Math.min(run.workDeadline(),start+16000);
        HeptaAccessibilityService service=run.service;
        ExplicitReadOnlyObservation.requireIdle(new ExplicitReadOnlyObservation.IdleCarrier(){
            public void requireLive(){run.requireCurrent();needUnchecked(service==HeptaAccessibilityService.connected(),"EXPLICIT_AGENT_SERVICE_CHANGED");}
            public void executeOnMain(Runnable work){service.getMainExecutor().execute(work);}
            public boolean mainThreadIdle(){return service.modelSettingsIdle();}
            public long now(){return SystemClock.elapsedRealtime();}
        },deadline);
        Graph a=null,b=null;
        try{
            a=Graph.read(run,deadline);WindowOwnership first=run.resource.window(a.window.id,a.window.task,Math.min(deadline,SystemClock.elapsedRealtime()+4500));
            b=Graph.read(run,deadline);need(a.sha256.equals(b.sha256)&&a.window.same(b.window),"EXPLICIT_AGENT_GRAPH_CHANGED");
            WindowOwnership last=run.resource.window(b.window.id,b.window.task,Math.min(deadline,SystemClock.elapsedRealtime()+4000));
            need(first.taskTokenId.equals(last.taskTokenId)&&first.parentTaskId==last.parentTaskId,"EXPLICIT_AGENT_TASK_CHANGED");
            run.requireCurrent();need(SystemClock.elapsedRealtime()<deadline,"EXPLICIT_AGENT_OBSERVATION_DEADLINE");
            ExplicitAgentObservation result=new ExplicitAgentObservation(run,start,SystemClock.elapsedRealtime(),b,first,last);b=null;
            MobiMindPrivateFiles.writeNew(new File(run.resource.directory,"observation-"+result.id+".json"),result.evidence.toString().getBytes(StandardCharsets.UTF_8));return result;
        }finally{if(a!=null)a.close();if(b!=null)b.close();}
    }
    /** Same explicit-domain predicate used before real dispatch; HOST can
     * exercise it without pretending to run Android's accessibility service. */
    static void requireDecisionDomain(ActionDecision action,DecisionGrammar offered,ExplicitReadTaskIntent intent)throws Exception{
        need(action!=null&&offered!=null&&intent!=null&&ActionDecision.EXPLICIT_READ_ACTION_SCHEMA.equals(action.actionSchema)
                &&ActionDecision.EXPLICIT_READ_ACTION_SCHEMA.equals(offered.schema)
                &&offered.observationId.equals(action.observationId)&&offered.currentPackage.equals(action.packageName)
                &&offered.actions.contains(action.action),"EXPLICIT_AGENT_DECISION_DOMAIN");
        offered.requireCompletionStatus(action);offered.authorization.requireDecision(action);
        if("click".equals(action.action)||"type".equals(action.action)||"scroll".equals(action.action))
            need(offered.targets.matches(action.observationId,action.packageName,action.nodeId,action.nodeLabel),"EXPLICIT_AGENT_LABEL_MISMATCH");
        if("type".equals(action.action))need(intent.kind.equals("search")&&intent.literal.equals(action.text),"EXPLICIT_AGENT_LITERAL_MISMATCH");
        if("scroll".equals(action.action))need(offered.allowsScroll(action.nodeId,action.direction),"EXPLICIT_AGENT_SCROLL_NOT_OFFERED");
    }
    /** The old frame is only a proposal. No coordinates or old live node handles
     * reach Android: this method captures a new complete observation first. */
    JSONObject dispatch(ActionDecision action,String modelRunId)throws Exception{
        need(!closed&&ActionDecision.EXPLICIT_READ_ACTION_SCHEMA.equals(action.actionSchema)&&id.equals(action.observationId)
                &&run.resource.target().packageName.equals(action.packageName),"EXPLICIT_AGENT_DECISION_DOMAIN");
        DecisionGrammar offered=grammar();requireDecisionDomain(action,offered,run.intent);run.gate.check(action,modelRunId);
        need(offered.actions.contains(action.action),"EXPLICIT_AGENT_TOOL_NOT_OFFERED");
        if("wait".equals(action.action)){
            need(action.durationMs>=100&&action.durationMs<=2000,"EXPLICIT_AGENT_WAIT_BOUND");
            long until=SystemClock.elapsedRealtime()+action.durationMs;while(SystemClock.elapsedRealtime()<until){run.requireCurrent();Thread.sleep(Math.min(50,until-SystemClock.elapsedRealtime()));}
            return new JSONObject().put("action","wait").put("accepted",true).put("phone_input",false);
        }
        if("done".equals(action.action))return new JSONObject().put("action","done").put("accepted",true).put("phone_input",false)
                .put("goal_verified",goalVerified&&"success".equals(action.status));
        need(SystemClock.elapsedRealtime()-started<90000,"EXPLICIT_AGENT_PLANNING_FRAME_EXPIRED");
        try(ExplicitAgentObservation fresh=capture(run)){
            need(graph.sha256.equals(fresh.graph.sha256)&&graph.window.same(fresh.graph.window)
                    &&after.taskTokenId.equals(fresh.after.taskTokenId),"EXPLICIT_AGENT_FRAME_CHANGED_BEFORE_ACTION");
            Node selected;int operation;Bundle args=null;
            if("back".equals(action.action)){
                need(back!=null&&fresh.back!=null&&back.id.equals(fresh.back.id),"EXPLICIT_AGENT_BACK_NOT_OBSERVED");selected=fresh.back;operation=AccessibilityNodeInfo.ACTION_CLICK;
            }else{
                need(labels.matches(id,action.packageName,action.nodeId,action.nodeLabel),"EXPLICIT_AGENT_LABEL_MISMATCH");
                selected=fresh.graph.nodes.get(action.nodeId);need(selected!=null,"EXPLICIT_AGENT_NODE_MISSING");
                if("click".equals(action.action)){need(clicks.containsKey(action.nodeId)&&fresh.clicks.containsKey(action.nodeId),"EXPLICIT_AGENT_CLICK_NOT_OFFERED");operation=AccessibilityNodeInfo.ACTION_CLICK;}
                else if("type".equals(action.action)){
                    need(edits.containsKey(action.nodeId)&&fresh.edits.containsKey(action.nodeId)&&run.intent.literal.equals(action.text),"EXPLICIT_AGENT_LITERAL_MISMATCH");
                    operation=AccessibilityNodeInfo.ACTION_SET_TEXT;args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,action.text);
                }else if("scroll".equals(action.action)){
                    need(offered.allowsScroll(action.nodeId,action.direction)&&fresh.scrolls.containsKey(action.nodeId),"EXPLICIT_AGENT_SCROLL_NOT_OFFERED");
                    Integer actual=selected.scrollActions().get(action.direction);need(actual!=null,"EXPLICIT_AGENT_SCROLL_CHANGED");operation=actual;
                }else throw new IllegalStateException("EXPLICIT_AGENT_UNKNOWN_ACTION");
            }
            String attempt=UUID.randomUUID().toString();JSONObject receipt=new JSONObject().put("schema","hepta.explicit-agent-action-attempt.v1")
                    .put("attempt_id",attempt).put("task_id",run.task).put("generation",run.resource.generation).put("model_run_id",modelRunId)
                    .put("owner_sha256",run.intent.ownerSha256).put("authorization_sha256",run.authorization.sha256)
                    .put("target_sha256",run.resource.target().sha256).put("observation_id",id).put("fresh_observation_id",fresh.id)
                    .put("graph_sha256",fresh.graph.sha256).put("action",action.action).put("node_id",selected.id)
                    .put("node_path",selected.path).put("display_id",fresh.graph.window.display).put("window_id",fresh.graph.window.id)
                    .put("task_id_android",fresh.graph.window.task).put("window_ownership",new JSONObject(fresh.after.evidence()))
                    .put("dispatch_attempted",false).put("accepted",JSONObject.NULL).put("physical_input",false);
            MobiMindPrivateFiles.writeNew(new File(run.resource.directory,"attempt-"+attempt+".claim.json"),receipt.toString().getBytes(StandardCharsets.UTF_8));
            boolean accepted=false;String failure=null;ExplicitAgentSession.DispatchClaim claim=null;
            try{
                run.requireCurrent();need(SystemClock.elapsedRealtime()-fresh.completed<2500,"EXPLICIT_AGENT_ACTION_VALIDATION_EXPIRED");
                fresh.graph.requireNodeCurrent(selected);run.requireCurrent();
                fresh.after.requireMatches(run.resource.target(),run.resource.generation,fresh.graph.window.display,fresh.graph.window.id,fresh.graph.window.task,SystemClock.elapsedRealtime());
                run.requireCurrent();claim=run.claimAction(attempt);need(claim!=null,"EXPLICIT_AGENT_ATTEMPT_STOPPED_OR_CONSUMED");
                final Node target=selected;final int platformAction=operation;final Bundle platformArguments=args;
                accepted=claim.invoke(()->target.handle.performAction(platformAction,platformArguments));
                run.actionReturned(action,accepted,graph.sha256);
            }catch(Exception refused){failure=HeptaAccessibilityService.message(refused);receipt.put("error",failure);}
            if(claim!=null){receipt.put("dispatch_attempted",claim.dispatchAttempted);
                receipt.put("accepted",claim.accepted==null?JSONObject.NULL:claim.accepted);}
            receipt.put("finished_elapsed_ms",SystemClock.elapsedRealtime());
            MobiMindPrivateFiles.writeNew(new File(run.resource.directory,"attempt-"+attempt+".result.json"),receipt.toString().getBytes(StandardCharsets.UTF_8));
            if(failure!=null)throw new IllegalStateException(failure);need(accepted,"EXPLICIT_AGENT_ACTION_NOT_ACCEPTED");return receipt;
        }
    }
    public void close(){if(!closed){closed=true;graph.close();}}
    private static void need(boolean b,String code)throws Exception{ExplicitAgentContract.need(b,code);}
    private static void needUnchecked(boolean b,String code){if(!b)throw new IllegalStateException(code);}
    private static String text(CharSequence v,int limit)throws Exception{String s=v==null?"":v.toString();need(s.length()<=limit&&s.indexOf('\0')<0,"EXPLICIT_AGENT_AX_TEXT_BOUND");return s;}
    private static final class Window implements AutoCloseable {
        AccessibilityWindowInfo info;AccessibilityNodeInfo root;final int id,display,task;final String meta;
        Window(AccessibilityWindowInfo info,AccessibilityNodeInfo root)throws Exception{
            this.info=info;this.root=root;id=info.getId();display=info.getDisplayId();task=HeptaAccessibilityService.actualProfileAccessibilityTaskId(info);
            Rect b=new Rect();info.getBoundsInScreen(b);meta=id+":"+display+":"+task+":"+info.getType()+":"+info.getLayer()+":"+info.isActive()+":"+info.isFocused()+":"+b.flattenToString()+":"+text(info.getTitle(),512);
        }
        boolean same(Window b){return b!=null&&meta.equals(b.meta);}
        public void close(){if(root!=null){root.recycle();root=null;}if(info!=null){info.recycle();info=null;}}
        static Window read(ExplicitAgentSession.Run run)throws Exception{
            run.requireCurrent();need(run.resource.display>1,"EXPLICIT_AGENT_PHYSICAL_DISPLAY_REFUSED");
            SparseArray<List<AccessibilityWindowInfo>> all=run.service.getWindowsOnAllDisplays();need(all!=null,"EXPLICIT_AGENT_WINDOWS_UNKNOWN");
            AccessibilityNodeInfo root=null;AccessibilityWindowInfo copy=null;Window selected=null;
            try{
                List<AccessibilityWindowInfo> rows=all.get(run.resource.display);
                need(rows!=null&&rows.size()==1,"EXPLICIT_AGENT_WINDOW_SET_UNSUPPORTED");AccessibilityWindowInfo w=rows.get(0);
                need(w!=null&&w.getDisplayId()==run.resource.display&&w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION,"EXPLICIT_AGENT_WINDOW_TYPE_UNKNOWN");
                root=w.getRoot();need(root!=null&&root.refresh()&&root.getWindowId()==w.getId()
                        &&run.resource.target().packageName.contentEquals(root.getPackageName()==null?"":root.getPackageName()),"EXPLICIT_AGENT_ROOT_OWNER");
                copy=AccessibilityWindowInfo.obtain(w);selected=new Window(copy,root);copy=null;root=null;
                need(selected.task>0,"EXPLICIT_AGENT_TASK_UNKNOWN");Window result=selected;selected=null;return result;
            }finally{
                if(selected!=null)selected.close();if(root!=null)root.recycle();if(copy!=null)copy.recycle();
                for(int n=0;n<all.size();n++){List<AccessibilityWindowInfo> rows=all.valueAt(n);if(rows!=null)for(AccessibilityWindowInfo w:rows)if(w!=null)w.recycle();}
            }
        }
    }
    static final class Node {
        final String id,path,parent,text,description,hint,resource,clazz,fingerprint;
        final boolean visible,enabled,clickable,editable,password,scrollable,heading,collection;
        final int children,window;
        final Rect bounds=new Rect();final Set<Integer> actions=new TreeSet<>();final AccessibilityNodeInfo handle;
        Node(String id,String path,String parent,AccessibilityNodeInfo node,String pkg,int expectedWindow)throws Exception{
            this.id=id;this.path=path;this.parent=parent;handle=node;
            need(node.refresh()&&expectedWindow==node.getWindowId()&&pkg.contentEquals(node.getPackageName()==null?"":node.getPackageName()),"EXPLICIT_AGENT_NODE_OWNER_OR_REFRESH");
            window=node.getWindowId();text=text(node.getText(),1024);description=text(node.getContentDescription(),1024);
            hint=text(node.getHintText(),512);resource=text(node.getViewIdResourceName(),512);clazz=text(node.getClassName(),256);
            visible=node.isVisibleToUser();enabled=node.isEnabled();clickable=node.isClickable();editable=node.isEditable();password=node.isPassword();scrollable=node.isScrollable();heading=node.isHeading();collection=node.getCollectionInfo()!=null;
            need(!visible||!password,"EXPLICIT_AGENT_PASSWORD_CONTENT_REFUSED");node.getBoundsInScreen(bounds);children=node.getChildCount();need(children>=0&&children<=MAX_NODES,"EXPLICIT_AGENT_CHILD_BOUND");
            List<AccessibilityNodeInfo.AccessibilityAction> offered=node.getActionList();need(offered!=null&&offered.size()<=128,"EXPLICIT_AGENT_ACTION_LIST_UNKNOWN");
            for(AccessibilityNodeInfo.AccessibilityAction a:offered){need(a!=null,"EXPLICIT_AGENT_ACTION_UNKNOWN");actions.add(a.getId());}
            fingerprint=json().toString();
        }
        JSONObject json()throws Exception{return new JSONObject().put("id",id).put("path",path).put("parent",parent).put("text",text)
                .put("description",description).put("hint",hint).put("resource",resource).put("class",clazz).put("visible",visible)
                .put("enabled",enabled).put("clickable",clickable).put("editable",editable).put("password",password)
                .put("scrollable",scrollable).put("heading",heading).put("collection",collection).put("children",children).put("window",window)
                .put("bounds",new JSONArray(new int[]{bounds.left,bounds.top,bounds.right,bounds.bottom})).put("actions",new JSONArray(actions));}
        String semantic(Map<String,Node> nodes){
            if(!description.isEmpty())return description;if(!text.isEmpty())return text;if(!hint.isEmpty())return hint;
            String only=null;for(Node child:nodes.values())if(child.parent.equals(id)&&child.visible){String s=!child.text.isEmpty()?child.text:child.description;
                if(!s.isEmpty()){if(only!=null&&!only.equals(s))return "";only=s;}}
            return only==null?"":only;
        }
        Map<String,Integer> scrollActions(){Map<String,Integer> out=new TreeMap<>();
            if(actions.contains(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))out.put("forward",AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            if(actions.contains(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))out.put("backward",AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
            for(String direction:new String[]{"up","down","left","right"}){
                AccessibilityNodeInfo.AccessibilityAction a=direction.equals("up")?AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_UP:
                        direction.equals("down")?AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN:
                        direction.equals("left")?AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT:AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT;
                if(actions.contains(a.getId()))out.put(direction,a.getId());
            }return out;
        }
    }
    static final class Graph implements AutoCloseable {
        final Window window;final Map<String,Node> nodes=new LinkedHashMap<>();String sha256;final ExplicitAgentSession.Run run;boolean closed;
        Graph(ExplicitAgentSession.Run run,Window window){this.run=run;this.window=window;}
        static Graph read(ExplicitAgentSession.Run run,long deadline)throws Exception{
            Graph g=new Graph(run,Window.read(run));ArrayDeque<Entry> queue=new ArrayDeque<>();
            try{queue.add(new Entry(AccessibilityNodeInfo.obtain(g.window.root),"0",""));
                while(!queue.isEmpty()){
                    run.requireCurrent();need(SystemClock.elapsedRealtime()<deadline-1000&&g.nodes.size()<MAX_NODES,"EXPLICIT_AGENT_COMPLETE_GRAPH_BOUND");
                    Entry entry=queue.remove();AccessibilityNodeInfo raw=entry.node;Node node=null;
                    try{node=new Node("n"+(g.nodes.size()+1),entry.path,entry.parent,raw,run.resource.target().packageName,g.window.id);
                        g.nodes.put(node.id,node);raw=null;
                        for(int n=0;n<node.children;n++){need(queue.size()+g.nodes.size()<MAX_NODES,"EXPLICIT_AGENT_COMPLETE_GRAPH_BOUND");
                            AccessibilityNodeInfo child=node.handle.getChild(n);need(child!=null,"EXPLICIT_AGENT_CHILD_UNAVAILABLE");queue.add(new Entry(child,entry.path+"/"+n,node.id));}
                    }finally{if(raw!=null)raw.recycle();}
                }
                g.sha256=ExplicitAgentContract.sha((g.window.meta+"\n"+g.json().toString()).getBytes(StandardCharsets.UTF_8));return g;
            }catch(Exception failure){g.close();throw failure;}finally{while(!queue.isEmpty())queue.remove().node.recycle();}
        }
        JSONArray json()throws Exception{JSONArray a=new JSONArray();for(Node n:nodes.values())a.put(n.json());return a;}
        void requireNodeCurrent(Node chosen)throws Exception{
            run.requireCurrent();need(!closed&&nodes.get(chosen.id)==chosen&&window.display==run.resource.display,"EXPLICIT_AGENT_NODE_CUSTODY");
            try(Window current=Window.read(run)){
                need(window.same(current),"EXPLICIT_AGENT_ACTION_WINDOW_CHANGED");AccessibilityNodeInfo node=AccessibilityNodeInfo.obtain(current.root);
                try{
                    String[] indices=chosen.path.split("/");String id="n1";Node expected=nodes.get(id);
                    for(int i=0;i<indices.length;i++){
                        Node live=new Node(expected.id,expected.path,expected.parent,node,run.resource.target().packageName,current.id);
                        need(expected.fingerprint.equals(live.fingerprint)&&expected.handle.equals(node),"EXPLICIT_AGENT_ANCESTOR_CHANGED");
                        if(i+1==indices.length)break;
                        int childIndex=Integer.parseInt(indices[i+1]);AccessibilityNodeInfo child=node.getChild(childIndex);need(child!=null,"EXPLICIT_AGENT_TARGET_PATH_GONE");
                        node.recycle();node=child;String path=expected.path+"/"+childIndex;expected=null;
                        for(Node candidate:nodes.values())if(candidate.path.equals(path)){expected=candidate;break;}need(expected!=null,"EXPLICIT_AGENT_TARGET_PATH_UNKNOWN");
                    }
                    need(chosen.handle.equals(node),"EXPLICIT_AGENT_TARGET_CHANGED");
                }finally{node.recycle();}
            }
        }
        public void close(){if(!closed){closed=true;for(Node node:nodes.values())node.handle.recycle();window.close();}}
        private static final class Entry{final AccessibilityNodeInfo node;final String path,parent;Entry(AccessibilityNodeInfo n,String p,String owner){node=n;path=p;parent=owner;}}
    }
}
