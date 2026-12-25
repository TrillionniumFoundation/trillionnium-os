package org.trillionnium.hepta.local;

import android.os.SystemClock;
import org.json.JSONObject;

/** Live General owned-display SKU reader. This object is never deserialized,
 * has no input API, and keeps the original Run/resource/runtime/work deadline.
 * The file and returned JSON are evidence only, never a grant. */
final class GeneralAppShoppingSkuRead {
    final GeneralAppSession.Run run;final GeneralAppObservation view;
    final GeneralAppResource resource;final LocalModelEngine.RuntimeGeneration runtime;final LocalInference inference;
    final GeneralAppShoppingPreview.Progress progress;final Thread thread=Thread.currentThread();
    final String task,generation,owner,target,authorization,runtimeId,configSha,purpose;
    final int display,androidTask,parentTask;final String token;
    final long workDeadline,deadline,captureDeadline;private boolean finished;
    private GeneralAppVisualCapture.ShoppingImage image;private JSONObject selection,evidence;

    private GeneralAppShoppingSkuRead(GeneralAppObservation view,long deadline,String purpose)throws Exception{
        this.view=view;run=view.run;resource=run.resource;runtime=run.runtime;inference=run.inference;
        progress=run.shoppingPreview;this.purpose=purpose;captureDeadline=deadline;workDeadline=run.workDeadline();
        this.deadline="planning".equals(purpose)?workDeadline:deadline;
        need(progress.canReadSku()&&view.shoppingSkuCandidate()&&deadline>SystemClock.elapsedRealtime()&&deadline<=workDeadline,
                "CURRENT_SKU_AND_ORIGINAL_BUDGET");
        task=run.task;generation=resource.generation;owner=run.intent.ownerSha256;target=resource.target().sha256;
        authorization=run.authorization.sha256;runtimeId=runtime.id;configSha=runtime.source.sha();display=resource.display;
        androidTask=view.graph.window.task;parentTask=view.after.parentTaskId;token=view.after.taskTokenId;
        requireCurrent();view.requireShoppingSkuWindow(this);
    }
    static GeneralAppShoppingSkuRead capture(GeneralAppObservation view,long deadline,String purpose)throws Exception{
        need("planning".equals(purpose)||"prepared".equals(purpose)||"final_input".equals(purpose),"PURPOSE");
        GeneralAppShoppingSkuRead r=new GeneralAppShoppingSkuRead(view,deadline,purpose);
        r.image=GeneralAppVisualCapture.captureShoppingSku(view,deadline,r);
        r.requireOwnerThread();
        r.selection=GeneralAppShoppingSkuPixels.inspect(r.progress.request,view.graph.json(),view.graph.window.id,
                new GeneralAppShoppingSkuPixels.Pixels(r.image.width,r.image.height,r.image.copyArgb()));
        r.image.requireStored();r.requireCurrent();
        r.evidence=new JSONObject().put("schema","hepta.general-shopping-live-sku-read.v1")
                .put("task_id",r.task).put("generation",r.generation).put("owner_sha256",r.owner)
                .put("authorization_sha256",r.authorization).put("target_sha256",r.target).put("display_id",r.display)
                .put("window_id",view.graph.window.id).put("task_id_android",r.androidTask).put("observation_id",view.id)
                .put("graph_sha256",view.graph.sha256).put("window_set_sha256",view.graph.window.set.sha256)
                .put("purpose",purpose).put("original_work_deadline_elapsed_ms",r.workDeadline)
                .put("original_read_deadline_elapsed_ms",r.captureDeadline).put("image",r.image.evidence)
                .put("selected_sku",r.selection).put("finished_elapsed_ms",SystemClock.elapsedRealtime())
                .put("image_sent_to_model",false).put("native_frame_or_receipt_claimed",false).put("grants_action_authority",false);
        need(r.evidence.getLong("finished_elapsed_ms")<deadline,"READ_FINISHED_IN_ORIGINAL_BUDGET");
        r.finished=true;return r;
    }
    void requireCurrent()throws Exception{
        need(run.resource==resource&&run.runtime==runtime&&run.inference==inference&&run.shoppingPreview==progress
                &&resource.owner==run&&resource.selected==run.selected&&task.equals(run.task)&&owner.equals(run.intent.ownerSha256)
                &&generation.equals(resource.generation)&&target.equals(resource.target().sha256)
                &&authorization.equals(run.authorization.sha256)&&runtimeId.equals(runtime.id)&&configSha.equals(runtime.source.sha())
                &&inference.configuration()==runtime.configuration()&&display==resource.display&&display>1
                &&view.run==run&&view.graph.run==run&&view.graph.window.display==display&&view.graph.window.task==androidTask
                &&view.after.parentTaskId==parentTask&&token.equals(view.after.taskTokenId)
                &&run.workDeadline()==workDeadline&&SystemClock.elapsedRealtime()<deadline
                &&(finished||SystemClock.elapsedRealtime()<captureDeadline),"ORIGINAL_LIVE_SCOPE_AND_DEADLINE");
        run.requireCurrent();resource.requireReadActive();
    }
    void requireOwnerThread()throws Exception{need(Thread.currentThread()==thread,"OWNER_THREAD");requireCurrent();}
    void requireRead(GeneralAppObservation actual,long originalDeadline)throws Exception{
        requireCurrent();need(actual==view&&originalDeadline==captureDeadline&&SystemClock.elapsedRealtime()<captureDeadline,"ORIGINAL_VIEW_AND_READ_DEADLINE");
    }
    JSONObject evidence()throws Exception{requireOwnerThread();need(finished&&evidence!=null,"ACTUAL_FINISHED_READ");image.requireStored();return new JSONObject(evidence.toString());}
    JSONObject selection()throws Exception{requireOwnerThread();need(finished&&selection!=null,"ACTUAL_SELECTION");return new JSONObject(selection.toString());}
    void sameSelection(GeneralAppShoppingSkuRead newer)throws Exception{
        requireOwnerThread();need(newer!=null&&newer!=this&&finished&&newer.finished&&newer.run==run&&newer.progress==progress
                &&"planning".equals(purpose)&&"prepared".equals(newer.purpose)
                &&newer.view!=view&&view.graph.sha256.equals(newer.view.graph.sha256)&&view.graph.window.same(newer.view.graph.window)
                &&token.equals(newer.token)&&parentTask==newer.parentTask&&selection.toString().equals(newer.selection.toString()),
                "NEW_CURRENT_SAME_SELECTION_AND_GRAPH");newer.requireOwnerThread();image.requireStored();newer.image.requireStored();
        need(newer.image.requested>=view.completed&&newer.image.requested>=image.persisted,"NEW_CAPTURE_AFTER_ORIGINAL_SOURCE");
    }
    void sameFinal(GeneralAppShoppingSkuRead finalRead)throws Exception{
        requireOwnerThread();need(finalRead!=null&&finalRead!=this&&finished&&finalRead.finished&&finalRead.run==run
                &&finalRead.view==view&&"prepared".equals(purpose)&&"final_input".equals(finalRead.purpose)
                &&deadline==finalRead.deadline&&finalRead.image.requested>=image.persisted
                &&selection.toString().equals(finalRead.selection.toString()),"INDEPENDENT_FINAL_SKU_READ");
        finalRead.requireOwnerThread();image.requireStored();finalRead.image.requireStored();
    }
    private static void need(boolean ok,String why){if(!ok)throw new IllegalStateException("GENERAL_SHOPPING_LIVE_READ_"+why);}
}
