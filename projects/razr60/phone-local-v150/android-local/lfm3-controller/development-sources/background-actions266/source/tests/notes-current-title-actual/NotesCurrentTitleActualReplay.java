package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Frame;
import org.trillionnium.hepta.local.NotesCompletionEvidence.Node;

/** Exact archived task and raw-descendant replay. No Android Service, NodeRef,
 * input, inference, live permit or success claim is constructed. */
public final class NotesCurrentTitleActualReplay {
    interface Work { void run() throws Exception; }
    static int assertions;static boolean candidate;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static final String P="com.motorola.stylus",TASK="44007630a87b497398f407e6ff508b93";
    static final String TITLE="Hepta本地验收20261208-160-Qwen",BODY="这条笔记验证手机本地模型与后台工具调用";
    static final String OLD="Hepta本地验收20261205-09";
    static Path dir,out;static MobiNotesFollowupActualReplay.H h;static JSONObject raw;
    static void check(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);int n=assertions;
        try{w.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());t.printStackTrace();}r.put("assertions",assertions-n);}
    static String sha(String s){return MobiNotesFollowupActualReplay.sha(s);}
    static JSONObject read(Path p)throws Exception{return MobiNotesFollowupActualReplay.read(p);}
    static Object get(Object o,String k)throws Exception{return MobiNotesFollowupActualReplay.get(o,k);}
    static Node n(Frame f,String id){for(Node n:f.nodes)if(id.equals(n.id))return n;throw new IllegalArgumentException(id);}
    static JSONObject rawNode(String id){for(Object v:raw.getJSONArray("nodes")){JSONObject n=(JSONObject)v;if(id.equals(n.getString("id")))return n;}throw new IllegalArgumentException(id);}
    static Frame with(Frame f,List<Node> nodes,boolean truncated){return new Frame(f.observationId,f.packageName,f.windowId,f.displayId,f.backgroundGeneration,f.windowType,
        f.metadataObserved,truncated,nodes,f.profileTarget,f.profileWindow,f.capturedElapsedMs);}
    static Frame replace(Frame f,String id,Node replacement){List<Node> all=new ArrayList<Node>();for(Node n:f.nodes)if(!id.equals(n.id))all.add(n);else if(replacement!=null)all.add(replacement);return with(f,all,f.nodesTruncated);}
    static Frame add(Frame f,Node n){List<Node> all=new ArrayList<Node>(f.nodes);all.add(n);return with(f,all,f.nodesTruncated);}
    static final class Edit {
        String id,pkg,text,label,view,input,signature,cls,path;int[] bounds;boolean editable,clickable,scrollable,enabled,password;ObservedChildText.Result child;
        Edit(Node n){id=n.id;pkg=n.packageName;text=n.text;label=n.label;view=n.viewId;input=n.inputTextSha256;signature=n.observedAppTreeSignature;cls=n.className;path=n.nativeTreePath;
            bounds=n.bounds();editable=n.editable;clickable=n.clickable;scrollable=n.scrollable;enabled=n.enabled;password=n.password;child=n.childText;}
        Node node(){return new Node(id,pkg,text,label,view,input,bounds,editable,clickable,scrollable,enabled,password,child,signature,cls,path);}
    }
    static ObservedChildText.Result child(ObservedChildText.Result original,String text,boolean truncated,boolean complete,List<ObservedChildText.Source> sources)throws Exception{
        Constructor<ObservedChildText.Result> c=ObservedChildText.Result.class.getDeclaredConstructor(String.class,String.class,boolean.class,int.class,List.class,List.class,String.class,boolean.class);
        c.setAccessible(true);List<int[]> spans=Collections.singletonList(new int[]{0,text.length()});
        return c.newInstance(text,original.status,truncated,original.visited,sources,spans,original.rootSignature,complete);
    }
    static Frame itemChild(Frame f,ObservedChildText.Result child){Edit e=new Edit(n(f,"n18"));e.child=child;e.label=child.text;e.signature=child.bind(child.rootSignature);return replace(f,"n18",e.node());}
    /** Authored negative, never an original observation: recompute the same
     * producer's title base/source/composite digests so the content exclusion,
     * rather than an accidentally broken hash, must reject the changed title. */
    static Frame differentRawTitle(Frame f,String text)throws Exception{
        JSONObject title=new JSONObject(rawNode("n37").toString()).put("text",text);
        String base=MobiNotesFollowupActualReplay.originalBase(title,raw.getInt("window_id"));
        Edit leaf=new Edit(n(f,"n37"));leaf.text=text;leaf.label=text;leaf.signature=leaf.child.bind(base);
        ObservedChildText.Source source=new ObservedChildText.Source("0","text",text,base,P+":id/note_title");
        Frame changed=replace(f,"n37",leaf.node());
        return itemChild(changed,child(n(f,"n18").childText,text,false,true,Collections.singletonList(source)));
    }
    static NotesCompletionEvidence.NamedListEvidence evidence(Frame f){return NotesCompletionEvidence.namedList(f,BODY,TITLE,h.installedIdentity);}
    static Map<String,Object> row(NotesCompletionEvidence.NamedListEvidence e,String id){
        for(Object x:(List<?>)e.evidence().get("candidates")){Map<String,Object> m=(Map<String,Object>)x;if(id.equals(m.get("node_id")))return m;}throw new IllegalArgumentException(id);
    }
    static void refuses(Frame f){NotesCompletionEvidence.NamedListEvidence e=evidence(f);check(!e.list.matched,"changed/unknown card must not clear named pair");check(!e.differentKnownTitlesOnly(),"not an all-known different-title set");}
    static void actionRefuses(NotesTaskPhaseGuard.Domain d,ActionDecision a)throws Exception{boolean refused=false;try{d.requireAction(a);}catch(IllegalStateException expected){refused=true;}check(refused,"current phase must refuse action");}
    static ActionDecision action(String kind,String node,String label,String status)throws Exception{return MobiNotesFollowupActualReplay.action(h,kind,node,label,status);}
    static void mutate(String label,String id,String field,Object value){one(label,()->{
        Edit e=new Edit(n(h.current,id));java.lang.reflect.Field f=Edit.class.getDeclaredField(field);f.setAccessible(true);f.set(e,value);refuses(replace(h.current,id,e.node()));});}
    public static void main(String[] args)throws Exception{
        candidate="candidate".equals(args[0]);dir=Paths.get(args[1]);Path settings=Paths.get(args[2]);out=Paths.get(args[3]);Files.createDirectories(out);
        h=new MobiNotesFollowupActualReplay.H(dir,settings,3);raw=read(dir.resolve("step-03-before.json"));
        final Frame f=h.current;final NotesCompletionEvidence.NamedListEvidence e=evidence(f);
        final Object pf=h.prompt(new LocalRuntimeConfig(ModelProfile.named("qwen3.5-4b-q4_0"),"npu",8192,4),null);
        final NotesTaskPhaseGuard.Domain domain=(NotesTaskPhaseGuard.Domain)get(pf,"phaseDomain");
        final DecisionGrammar grammar=(DecisionGrammar)get(pf,"grammar");
        one("exact_archived_task_current_raw_and_same_settings",()->{
            check(TASK.equals(h.task)&&h.current.observationId.equals("65ac7e56492c471abd43b29a49267105"),"same actual task/observation");
            check(sha(h.owner).equals("14841de67242d30986d4336022d59bd9248407cf27010b29c40849afe37ef28b"),"immutable actual OWNER");
            check(f.nodes.size()==38&&!f.nodesTruncated&&f.displayId==198&&f.windowId==897,"all actual current nodes and VD");
            check(f.backgroundGeneration.equals("d5e66cd9-3ac0-4dee-a462-634032cc1ef4"),"actual owned generation retained");
            check(n(f,"n37").text.equals(OLD)&&n(f,"n37").nativeTreePath.equals(n(f,"n18").nativeTreePath+"/0"),"current complete different title belongs to current row");
            check(n(f,"n18").childText.sources.size()==1&&!n(f,"n18").childText.truncated&&n(f,"n18").childText.sourcesComplete,"actual one title source; no summary invented");
            Frame first=MobiNotesFollowupActualReplay.frame(MobiNotesFollowupActualReplay.phone(dir,read(dir.resolve("step-01-before.json")),sha(h.owner)));
            check(!n(first,"n18").childText.text.equals(n(f,"n18").childText.text),"old n18 refers to a different row and is never reused");
        });
        one("actual_failure_reproduced_or_narrowly_corrected",()->{
            Map<String,Object> r=row(e,"n18");check(Boolean.FALSE.equals(r.get("body_source_bound")),"unobserved bottom summary remains unknown");
            for(String k:new String[]{"summary_source_path","summary_text_sha256","summary_node_sha256"})check(r.containsKey(k)&&r.get(k)==null,"no synthetic "+k);
            check(!Boolean.TRUE.equals(r.get("title_and_body_matched")),"different title-only item never becomes a saved pair");
            if(candidate){
                check(e.list.matched&&e.allBodyTitlesKnown&&e.pairCandidates==1&&"n12".equals(e.list.item.nodeId),"only complete actual target title/body selected");
                check(Boolean.TRUE.equals(r.get("different_title_bound_without_summary"))&&Boolean.TRUE.equals(r.get("title_known")),"explicit different-title-only exclusion");
                check("n37".equals(r.get("title_observation_node_id"))&&sha(OLD).equals(r.get("title_text_sha256")),"same current full raw title binds exclusion");
                check("reopen_saved_item".equals(h.phase.phase)&&h.completion.notesPhase(f).listObserved,"actual create/back chain reaches the correct phase");
            }else{
                check(!e.list.matched&&!e.allBodyTitlesKnown&&"same_body_candidate_title_unknown_or_ambiguous".equals(e.list.missing),"actual old provider failure reproduced");
                check(Boolean.FALSE.equals(r.get("title_known"))&&!r.containsKey("different_title_bound_without_summary"),"baseline drops the complete title with missing summary");
                check(!h.completion.notesPhase(f).listObserved,"baseline real completion chain does not recognize list");
            }
            check(!h.completion.verified(f)&&!grammar.successAllowed&&!grammar.doneStatuses.contains("success"),"list is not reopen/final success");
        });
        one("real_private_controller_prompt_and_grammar",()->{
            if(candidate){
                check(domain.clickIds.equals(Collections.singleton("n12")),"only actual current target card is clickable");
                check(domain.editIds.isEmpty()&&domain.submitIds.isEmpty()&&domain.fixedActions.isEmpty()&&domain.openPackages.isEmpty()&&domain.scrollDirections.isEmpty(),"no edit/create/submit/launcher/scroll broadened");
                check(new TreeSet<String>(grammar.actions).equals(new TreeSet<String>(Arrays.asList("click","wait","done"))),"model retains its real narrowed choices");
                String label=ObservedTargetLabels.project(n(f,"n12").label);check(label.equals(grammar.targets.labels.get("n12")),"original full item yields original projected action label");
                domain.requireAction(action("click","n12",label,null));
                actionRefuses(domain,action("click","n18",ObservedTargetLabels.project(n(f,"n18").label),null));
                actionRefuses(domain,action("back",null,null,null));actionRefuses(domain,action("type","n12",label,null));
                actionRefuses(domain,action("notes.create",null,null,null));
                boolean refused=false;try{grammar.requireCompletionStatus(action("done",null,null,"success"));}catch(ActionDecision.InvalidActionException expected){refused=true;}
                check(refused,"done success still requires actual reopen and final gate");
            }else{check(domain.clickIds.isEmpty()&&grammar.actions.contains("back"),"actual wrong phase removes all clicks while back remains");}
        });
        one("recorded_model_back_is_not_reinterpreted_as_click",()->{
            ActionDecision old=ActionDecision.parse(read(dir.resolve("step-03-action.json")).getJSONObject("action").toString(),ActionDecision.FIXED_INTENT_ACTION_SCHEMA);
            check("back".equals(old.action),"original dispatched action stays back despite its textual intent");
            if(candidate)actionRefuses(domain,old);
            check(!h.completion.verified(f),"no archived new input or reopened page invented");
        });
        if(candidate){
            one("same_complete_title_without_body_still_ambiguous",()->refuses(differentRawTitle(f,TITLE)));
            one("truncated_title_with_consistent_recomputed_sources_refused",()->refuses(differentRawTitle(f,"Hepta本地验收20261208…")));
            one("missing_raw_title_refused",()->refuses(replace(f,"n37",null)));
            one("duplicate_raw_title_path_refused",()->{Edit x=new Edit(n(f,"n37"));x.id="n90";refuses(add(f,x.node()));});
            one("duplicate_current_item_path_refused",()->{Edit x=new Edit(n(f,"n18"));x.id="n90";x.clickable=false;refuses(add(f,x.node()));});
            one("duplicate_parent_path_refused",()->{Edit x=new Edit(n(f,"n10"));x.id="n90";refuses(add(f,x.node()));});
            mutate("raw_title_foreign_package","n37","pkg","foreign.app");
            mutate("raw_title_wrong_resource","n37","view",P+":id/note_date");
            mutate("raw_title_wrong_path","n37","path",n(f,"n37").nativeTreePath+"/0");
            mutate("raw_title_wrong_class","n37","cls","android.widget.Button");
            mutate("raw_title_wrong_complete_node_hash","n37","signature",sha("different complete node"));
            mutate("raw_title_label_not_exact","n37","label","different label");
            mutate("raw_title_outside_current_item","n37","bounds",new int[]{122,2800,1102,2973});
            mutate("raw_title_disabled","n37","enabled",false);
            mutate("raw_title_interactive","n37","clickable",true);
            mutate("current_grid_wrong_resource","n10","view",P+":id/other_grid");
            mutate("current_grid_foreign_parent_path","n10","path",n(f,"n10").nativeTreePath+"/1");
            mutate("current_grid_wrong_class","n10","cls","android.widget.ScrollView");
            mutate("current_grid_does_not_contain_item","n10","bounds",new int[]{0,567,1224,2845});
            mutate("current_grid_signature_unknown","n10","signature",null);
            mutate("current_item_binding_wrong","n18","signature",sha("different item"));
            one("derived_text_truncated_remains_unresolved",()->{ObservedChildText.Result c=n(f,"n18").childText;refuses(itemChild(f,child(c,c.text,true,true,c.sources)));});
            one("derived_sources_incomplete_remains_unresolved",()->{ObservedChildText.Result c=n(f,"n18").childText;refuses(itemChild(f,child(c,c.text,false,false,c.sources)));});
            one("duplicate_title_source_remains_unresolved",()->{ObservedChildText.Result c=n(f,"n18").childText;List<ObservedChildText.Source> s=new ArrayList<ObservedChildText.Source>(c.sources);
                s.add(new ObservedChildText.Source("1","text",OLD,c.sources.get(0).nodeSignature,P+":id/note_title"));refuses(itemChild(f,child(c,c.text,false,true,s)));});
            one("present_invalid_summary_cannot_use_absent_summary_branch",()->{ObservedChildText.Result c=n(f,"n18").childText;List<ObservedChildText.Source> s=new ArrayList<ObservedChildText.Source>(c.sources);
                s.add(new ObservedChildText.Source("2","description",BODY,sha("authored summary"),P+":id/note_summary"));refuses(itemChild(f,child(c,c.text,false,true,s)));});
            one("source_node_hash_must_bind_current_raw",()->{ObservedChildText.Result c=n(f,"n18").childText;ObservedChildText.Source s=new ObservedChildText.Source("0","text",OLD,sha("foreign raw signature"),P+":id/note_title");
                refuses(itemChild(f,child(c,c.text,false,true,Collections.singletonList(s))));});
            one("old_same_id_row_cannot_supply_current_title",()->{
                Frame first=MobiNotesFollowupActualReplay.frame(MobiNotesFollowupActualReplay.phone(dir,read(dir.resolve("step-01-before.json")),sha(h.owner)));
                refuses(replace(f,"n18",n(first,"n18")));
            });
            one("duplicate_target_pair_still_ambiguous",()->{Edit x=new Edit(n(f,"n12"));x.id="n90";refuses(add(f,x.node()));});
            one("incomplete_frame_refused",()->refuses(with(f,f.nodes,true)));
            one("unknown_installed_notes_refused",()->{NotesCompletionEvidence.Installed other=new NotesCompletionEvidence.Installed(P,10382,Collections.singletonMap("base",sha("other apk")));
                check(!NotesCompletionEvidence.namedList(f,BODY,TITLE,other).list.matched,"same installed adapter remains necessary");});
            one("no_create_history_cannot_be_reconstructed_from_current_title",()->{
                TaskCompletionGate empty=new TaskCompletionGate(h.task,h.owner,h.authorization,h.selection);empty.bindInstalled(h.installedIdentity);empty.observed(f);
                NotesTaskPhaseGuard.Projection p=new NotesTaskPhaseGuard(h.task,h.authorization).prepare(empty,f);
                check(!"reopen_saved_item".equals(p.phase)&&p.clicks(new TreeSet<String>(Arrays.asList("n12","n18"))).isEmpty(),"current exact pair is not proof this task created it");
                check(!empty.verified(f),"no restored live success from archived content");
            });
        }
        Files.write(out.resolve("current-named-list-evidence.json"),(new JSONObject(e.evidence()).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        Files.write(out.resolve("current-phase.json"),(new JSONObject(h.phase.evidence()).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        Files.write(out.resolve("private-controller-prompt.txt"),((String)get(pf,"text")).getBytes(StandardCharsets.UTF_8));
        Files.write(out.resolve("actual-choice-grammar.gbnf"),grammar.text.getBytes(StandardCharsets.UTF_8));
        Map<String,Object> r=new LinkedHashMap<String,Object>();boolean pass=true;for(Map<String,Object> c:cases)if(!Boolean.TRUE.equals(c.get("passed")))pass=false;
        r.put("schema","hepta.notes-current-different-title-actual-host.v1");r.put("passed",pass);r.put("mode",candidate?"candidate":"baseline");r.put("case_count",cases.size());r.put("assertions",assertions);
        r.put("original_restoration_assertions",MobiNotesFollowupActualReplay.assertions);r.put("cases",cases);r.put("task",TASK);r.put("current_nodes",f.nodes.size());r.put("phase",h.phase.phase);
        r.put("body_candidates_including_summary_unknown",e.bodyCandidates);r.put("same_title_body_candidates",e.pairCandidates);r.put("click_ids",domain.clickIds);r.put("grammar_actions",grammar.actions);r.put("grammar_sha256",grammar.sha256);
        r.put("phone_operations",0);r.put("model_executed",false);r.put("live_input_or_success_created",false);r.put("archived_business_result_changed",false);
        r.put("counterfactuals","Explicit host-only negative frames; original files/PNG and the actual positive frame are unchanged. No hidden summary is filled.");
        r.put("platform_port","Existing android.graphics.Rect only. The frozen archived PhoneObservation reconstruction validates every original node, raw source digest, native base/composite hash, full PNG and traversal counter.");
        Files.write(out.resolve("RESULT.json"),(new JSONObject(r).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println((candidate?"candidate":"baseline")+": "+cases.size()+" cases / "+assertions+" assertions / restoration "+MobiNotesFollowupActualReplay.assertions+" / passed="+pass);
        if(!pass)throw new AssertionError("Notes current title actual replay failed");
    }
}
