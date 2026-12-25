package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.trillionnium.hepta.background.GeneralAppContract;

/** In-memory one-use approval for the exact model action and observed page.
 * No persisted preference, Intent or model tool can create an approval. */
final class GeneralAppConfirmation {
    enum State { PENDING, APPROVED, DECLINED, CONSUMED, RETIRED }
    final String nonce=UUID.randomUUID().toString();
    final String task,generation,target,observation,graph,window,modelRun,actionSha256,description;
    final long deadline;
    final GeneralAppVisualReview visualReview;
    private final AtomicReference<State> state=new AtomicReference<>(State.PENDING);
    GeneralAppConfirmation(String task,String generation,String target,String observation,String graph,String window,
            String modelRun,ActionDecision action,String description,long deadline){
        this(task,generation,target,observation,graph,window,modelRun,action,description,deadline,null);
    }
    GeneralAppConfirmation(String task,String generation,String target,String observation,String graph,String window,
            String modelRun,ActionDecision action,String description,long deadline,GeneralAppVisualReview visualReview){
        if(visualReview!=null&&(!action.visualPoint()||!action.imageSha256.equals(visualReview.source.frame.imageSha256)
                ||action.x!=visualReview.x||action.y!=visualReview.y))throw new IllegalArgumentException("actual image review required");
        this.visualReview=visualReview;
        if(task==null||generation==null||target==null||observation==null||graph==null||window==null||modelRun==null||action==null||deadline<=0)
            throw new IllegalArgumentException("exact confirmation binding required");
        this.task=task;this.generation=generation;this.target=target;this.observation=observation;this.graph=graph;this.window=window;
        this.modelRun=modelRun;this.actionSha256=actionHash(action);this.description=description;this.deadline=deadline;
    }
    State state(){return state.get();}
    boolean decide(boolean approved,long now){return now<deadline&&state.compareAndSet(State.PENDING,approved?State.APPROVED:State.DECLINED);}
    void retire(){for(;;){State s=state.get();if(s==State.CONSUMED||s==State.RETIRED)return;if(state.compareAndSet(s,State.RETIRED))return;}}
    boolean consume(String task,String generation,String target,String observation,String graph,String window,
            String modelRun,ActionDecision action,long now){
        return now<deadline&&this.task.equals(task)&&this.generation.equals(generation)&&this.target.equals(target)
                &&this.observation.equals(observation)&&this.graph.equals(graph)&&this.window.equals(window)
                &&this.modelRun.equals(modelRun)&&actionSha256.equals(actionHash(action))&&state.compareAndSet(State.APPROVED,State.CONSUMED);
    }
    static String actionHash(ActionDecision a){
        StringBuilder b=new StringBuilder();
        for(String s:new String[]{a.actionSchema,a.action,a.observationId,a.packageName,a.nodeId,a.nodeLabel,a.text,a.direction,a.status,a.summary,
                Integer.toString(a.durationMs),Integer.toString(a.x),Integer.toString(a.y)}){
            if(s==null)b.append("-1:");else b.append(s.length()).append(':').append(s);b.append('\n');
        }
        if(a.visualPoint())b.append("image_sha256:").append(a.imageSha256).append('\n');
        return GeneralAppContract.sha(b.toString().getBytes(StandardCharsets.UTF_8));
    }
}
