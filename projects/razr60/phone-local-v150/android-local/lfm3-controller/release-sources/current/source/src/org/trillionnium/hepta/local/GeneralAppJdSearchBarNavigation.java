package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileInstallation;

/** One observed JD HOME text-region navigation role. This is not an editor,
 * query, result proof, coordinate permit or replacement for live AX continuity. */
final class GeneralAppJdSearchBarNavigation {
    private final GeneralAppSession.Run run;
    private final String task,generation,owner,ownerSha,authorization,target,graphSha,windows;
    private final int display,window,androidTask;
    final String nodeId;
    private final String semantic,hint,resource,fingerprint;
    private GeneralAppJdSearchBarNavigation(GeneralAppSession.Run run,GeneralAppObservation.Graph graph,
            GeneralAppObservation.Node node){
        this.run=run;task=run.task;generation=run.resource.generation;owner=run.intent.owner;
        ownerSha=run.intent.ownerSha256;authorization=run.authorization.sha256;target=run.resource.target().sha256;
        graphSha=graph.sha256;windows=graph.window.set.sha256;display=graph.window.display;
        window=graph.window.id;androidTask=graph.window.task;nodeId=node.id;
        semantic=node.semantic(graph.nodes);hint=node.hint;resource=node.resource;fingerprint=node.fingerprint;
    }
    static GeneralAppJdSearchBarNavigation inspect(GeneralAppSession.Run run,GeneralAppObservation.Graph graph,
            Set<String> offeredClicks){
        try{
            if(run==null||graph==null||graph.run!=run||run.resource==null||run.intent==null
                    ||run.authorization==null||offeredClicks==null||graph.window==null)return null;
            ProfileInstallation target=run.resource.target();
            if(!run.intent.ownerSha256.equals(sha(run.intent.owner))
                    ||!run.authorization.instructionSha256.equals(run.intent.ownerSha256)
                    ||run.task==null||!run.task.matches("[0-9a-f]{32}")
                    ||run.resource.generation==null||run.resource.generation.isEmpty()
                    ||graph.window.display!=run.resource.display)return null;
            GeneralAppWindowSet checked=GeneralAppWindowSet.checked(graph.window.set.rows,graph.window.display,target.packageName);
            if(checked.selectedId!=graph.window.id||checked.task!=graph.window.task
                    ||!checked.sha256.equals(graph.window.set.sha256)
                    ||!checked.canonical.equals(graph.window.meta)
                    ||!sha(checked.canonical+"\n"+graph.json().toString()).equals(graph.sha256))return null;
            GeneralAppJdHomeProjection home=GeneralAppJdHomeProjection.inspect(run.intent.owner,target,
                    graph.json(),graph.window.id,offeredClicks);
            // The reviewed search/product parsers retain the complete owner.
            // Diagnostic-only prose keeps its original confirmation policy.
            if(home==null||home.request==null&&home.search==null)return null;
            GeneralAppObservation.Node node=graph.nodes.get(home.textId);
            if(node==null||!offeredClicks.contains(node.id)||!home.shownText.equals(node.semantic(graph.nodes))
                    ||!node.json().toString().equals(node.fingerprint))return null;
            return new GeneralAppJdSearchBarNavigation(run,graph,node);
        }catch(Exception invalid){return null;}
    }
    GeneralAppJdSearchBarNavigation current(GeneralAppSession.Run current,GeneralAppObservation.Graph graph,
            GeneralAppObservation.Node node){
        try{
            return sameScope(current,graph)&&graphSha.equals(graph.sha256)
                    &&node!=null&&graph.nodes.get(node.id)==node&&nodeId.equals(node.id)
                    &&fingerprint.equals(node.fingerprint)&&fingerprint.equals(node.json().toString())
                    &&semantic.equals(node.semantic(graph.nodes))?this:null;
        }catch(Exception invalid){return null;}
    }
    boolean allows(String originalOwner,String pkg,String action,String label,String hint,String resource,boolean password){
        return !password&&"click".equals(action)&&GeneralAppJdHomeProjection.PACKAGE.equals(pkg)
                &&owner.equals(originalOwner)&&semantic.equals(label)&&this.hint.equals(hint)&&this.resource.equals(resource);
    }
    void requireFinal(GeneralAppSession.Run current,GeneralAppObservation.Graph prepared,
            GeneralAppObservation.Node preparedNode,GeneralAppObservation.Graph actual,
            GeneralAppObservation.Node actualNode)throws Exception{
        if(current(current,prepared,preparedNode)!=this||!sameScope(current,actual))
            throw new GeneralAppObservation.StaleFrame("GENERAL_JD_SEARCH_BAR_FINAL_SCOPE_CHANGED");
        // Source/fresh already offered the target. The final complete graph can
        // only re-identify that target through the original PreparedAxTarget.
        // The IDs here are not a new offered menu or an input permit.
        GeneralAppJdSearchBarNavigation finalRole=inspect(current,actual,actual.nodes.keySet());
        if(finalRole==null||actualNode==null||finalRole.current(current,actual,actualNode)==null
                ||!semantic.equals(finalRole.semantic))
            throw new GeneralAppObservation.StaleFrame("GENERAL_JD_SEARCH_BAR_FINAL_ROLE_CHANGED");
    }
    private boolean sameScope(GeneralAppSession.Run current,GeneralAppObservation.Graph graph){
        return current==run&&graph!=null&&graph.run==current&&current.resource!=null
                &&task.equals(current.task)&&generation.equals(current.resource.generation)
                &&owner.equals(current.intent.owner)&&ownerSha.equals(current.intent.ownerSha256)
                &&authorization.equals(current.authorization.sha256)&&target.equals(current.resource.target().sha256)
                &&display==graph.window.display&&window==graph.window.id&&androidTask==graph.window.task
                &&windows.equals(graph.window.set.sha256);
    }
    JSONObject evidence()throws Exception{
        return new JSONObject().put("schema","hepta.jd-home-text-navigation-classification.v1")
                .put("node_id",nodeId).put("owner_sha256",ownerSha).put("target_sha256",target)
                .put("graph_sha256",graphSha).put("window_set_sha256",windows)
                .put("ordinary_navigation_classification",true).put("requires_live_ax_validation",true)
                .put("editor_destination_verified",false).put("grants_edit_authority",false)
                .put("grants_coordinate_authority",false).put("business_verified",false);
    }
    private static String sha(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
}
