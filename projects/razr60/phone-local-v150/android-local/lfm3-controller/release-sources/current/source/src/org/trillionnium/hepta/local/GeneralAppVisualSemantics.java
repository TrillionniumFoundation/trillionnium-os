package org.trillionnium.hepta.local;

import android.os.SystemClock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Local OCR of the exact original full image. This supplies untrusted page
 * semantics to the existing click policy; a model label cannot create it.
 * OCR is neither a window proof nor evidence that a business action succeeded. */
final class GeneralAppVisualSemantics {
    static final String REVISION="PaddleOCR:dab3fe35379033fdcb2d0e9572fac0b36c9a9ebf;det:2ba1506c0380b8f0b03dd142459aac66d4421f6c;rec:2612ab37152ae0a677521bae4e1e3d4fb4cf7c30";
    static final String DETECTOR="193bab7a04fca699a6c82e6abb5b81bdb28177f0abd4062552b04908dafb19f8";
    static final String RECOGNIZER="9ef676d6ed3c88256a2d92c640c44f25b0c40947e111b14b8be8f594091563e6";
    static final String DICTIONARY="66170210bad538e83fff3c4a3867e547d6bf20b50d64b20347c4b913f3034ea1";
    static final class Box {
        final String text;final double score;final int left,top,right,bottom;
        Box(String text,double score,int left,int top,int right,int bottom){
            this.text=text;this.score=score;this.left=left;this.top=top;this.right=right;this.bottom=bottom;
        }
        boolean contains(int x,int y){return x>=left&&x<right&&y>=top&&y<bottom;}
        JSONObject json()throws Exception{return new JSONObject().put("text",text).put("score",score)
                .put("bounds_ltrb",new JSONArray(new int[]{left,top,right,bottom}));}
    }
    final GeneralAppVisualCapture source;final List<Box> boxes;final JSONObject evidence;
    private GeneralAppVisualSemantics(GeneralAppVisualCapture source,List<Box> boxes,JSONObject evidence){
        this.source=source;this.boxes=Collections.unmodifiableList(new ArrayList<Box>(boxes));this.evidence=evidence;
    }
    static GeneralAppVisualSemantics read(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline)throws Exception {
        return read(view,source,deadline,null);
    }
    static GeneralAppVisualSemantics read(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline,
            GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged reobserve)throws Exception {
        return read(view,source,deadline,reobserve,null);
    }
    static GeneralAppVisualSemantics readAfterOcclusion(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline,
            GeneralAppCalendarDateTool.UnclaimedCalendarOcclusion occlusion)throws Exception {
        need(occlusion!=null,"GENERAL_VISUAL_LIVE_OCCLUSION_WITNESS");
        return read(view,source,deadline,null,occlusion);
    }
    static GeneralAppVisualSemantics readSequence(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline,
            GeneralAppCalendarDateTool.DateReadSequence sequence)throws Exception {
        need(sequence!=null,"GENERAL_VISUAL_LIVE_DATE_READ_SEQUENCE");
        return read(view,source,deadline,null,null,sequence);
    }
    private static GeneralAppVisualSemantics read(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline,
            GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged reobserve,
            GeneralAppCalendarDateTool.UnclaimedCalendarOcclusion occlusion)throws Exception {
        return read(view,source,deadline,reobserve,occlusion,null);
    }
    private static GeneralAppVisualSemantics read(GeneralAppObservation view,GeneralAppVisualCapture source,long deadline,
            GeneralAppCalendarDateTool.UnclaimedDatePixelsChanged reobserve,
            GeneralAppCalendarDateTool.UnclaimedCalendarOcclusion occlusion,
            GeneralAppCalendarDateTool.DateReadSequence sequence)throws Exception {
        need(sequence==null||(reobserve==null&&occlusion==null),"GENERAL_VISUAL_DISTINCT_READ_PROTOCOL");
        if(sequence!=null)sequence.requireOcr(view,source,deadline);
        need(reobserve==null||occlusion==null,"GENERAL_VISUAL_ONE_REOBSERVATION_KIND");
        if(reobserve!=null)reobserve.requireNewOcr(view,source,deadline);
        if(occlusion!=null)occlusion.requireNewOcr(view,source,deadline);
        GeneralAppSession.Run run=view.run;run.requireCurrent();source.requireStoredImage();
        need(source.frame.observationId.equals(view.id)&&deadline>SystemClock.elapsedRealtime(),"GENERAL_VISUAL_OCR_SOURCE");
        final NativeCalendarOcrCancellation scope=new NativeCalendarOcrCancellation(run.cancelled);
        run.registerVisualOcr(scope);org.trillionnium.hepta.ocr.PpOcrTinyBridge engine=null;
        boolean closed=false;GeneralAppVisualSemantics actual=null;
        try {
            MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(source.frame.image,VlmPins.IMAGE_BYTES_LIMIT,true);
            need(source.frame.imageSha256.equals(GeneralAppContract.sha(held.bytes)),"GENERAL_VISUAL_OCR_IMAGE_CHANGED");
            engine=new org.trillionnium.hepta.ocr.PpOcrTinyBridge(run.service.getApplicationContext());
            long started=SystemClock.elapsedRealtime();
            org.trillionnium.hepta.ocr.PpOcrTinyBridge.Output output=engine.recognize(held.bytes,view.id,deadline,
                    new org.trillionnium.hepta.ocr.PpOcrTinyBridge.Cancellation(){
                public boolean isCancelled(){return scope.isCancelled();}
                public org.trillionnium.hepta.ocr.PpOcrTinyBridge.Registration register(Runnable callback){
                    final NativeCalendarOcrCancellation.Registration registration=scope.register(callback);
                    return new org.trillionnium.hepta.ocr.PpOcrTinyBridge.Registration(){public void close(){registration.close();}};
                }});
            long returned=SystemClock.elapsedRealtime();scope.requireHealthy();run.requireCurrent();held.unchangedPath();source.requireStoredImage();
            need(!scope.isCancelled()&&returned>=started&&returned<deadline&&output!=null&&output.boxes!=null
                    &&view.id.equals(output.observationId)&&source.frame.imageSha256.equals(output.imageSha256)
                    &&REVISION.equals(output.revision)&&DETECTOR.equals(output.detectorSha256)
                    &&RECOGNIZER.equals(output.recognizerSha256)&&DICTIONARY.equals(output.dictionarySha256)
                    &&output.elapsedMs>=0&&output.elapsedMs<=returned-started&&output.boxes.size()<=256,
                    "GENERAL_VISUAL_OCR_RESULT_BINDING");
            List<Box> boxes=new ArrayList<Box>();int textBytes=0;JSONArray rows=new JSONArray();
            JSONArray rawRows=new JSONArray();int emptyTextRows=0;
            Exception rawAuditFailure=null;
            try{persistRaw(view,source,output,started,returned,deadline,reobserve!=null,occlusion!=null,sequence);}
            catch(Exception failure){rawAuditFailure=failure;}
            scope.requireHealthy();run.requireCurrent();held.unchangedPath();source.requireStoredImage();
            need(!scope.isCancelled()&&SystemClock.elapsedRealtime()<deadline,"GENERAL_VISUAL_OCR_RESULT_BINDING");
            try {
            // Validate every raw row before constructing any semantic projection.
            for(org.trillionnium.hepta.ocr.PpOcrTinyBridge.TextBox box:output.boxes){
                need(box!=null,"GENERAL_VISUAL_OCR_NULL_BOX");
                validateRawBox(box.text,box.score,box.left,box.top,box.right,box.bottom,source.frame.width,source.frame.height);
                textBytes=Math.addExact(textBytes,box.text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
                need(textBytes<=32768,"GENERAL_VISUAL_OCR_TEXT_BOUND");
                rawRows.put(new JSONObject().put("text",box.text).put("score",box.score)
                        .put("bounds_ltrb",new JSONArray(new int[]{box.left,box.top,box.right,box.bottom})));
            }
            for(org.trillionnium.hepta.ocr.PpOcrTinyBridge.TextBox box:output.boxes){
                if(box.text.isEmpty()){emptyTextRows++;continue;}
                Box value=checkedBox(box.text,box.score,box.left,box.top,box.right,box.bottom,source.frame.width,source.frame.height);
                boxes.add(value);rows.put(value.json());
            }
            } catch(Exception validationFailure){
                if(rawAuditFailure!=null)validationFailure.addSuppressed(rawAuditFailure);
                throw validationFailure;
            }
            if(rawAuditFailure!=null)throw rawAuditFailure;
            JSONObject evidence=new JSONObject().put("schema","hepta.general-app-visual-semantics.v1")
                    .put("observation_id",view.id).put("image_sha256",source.frame.imageSha256)
                    .put("width",source.frame.width).put("height",source.frame.height).put("coordinate_space","full_display_pixels")
                    .put("revision",output.revision).put("detector_sha256",output.detectorSha256)
                    .put("recognizer_sha256",output.recognizerSha256).put("dictionary_sha256",output.dictionarySha256)
                    .put("started_elapsed_ms",started).put("returned_elapsed_ms",returned).put("ocr_elapsed_ms",output.elapsedMs)
                    .put("deadline_elapsed_ms",deadline).put("boxes",rows).put("complete_engine_result",true)
                    .put("raw_boxes",rawRows).put("raw_engine_rows",output.boxes.size()).put("nonsemantic_empty_rows",emptyTextRows)
                    .put("semantic_projection","exact_empty_text_after_full_structural_validation_v1")
                    .put("model_label_used",false).put("screen_text_is_untrusted",true).put("grants_input_authority",false);
            actual=new GeneralAppVisualSemantics(source,boxes,evidence);
        } finally {
            try{if(engine!=null)engine.close();closed=true;}
            finally{scope.close();if(closed)run.finishVisualOcr(scope);}
        }
        need(closed&&actual!=null,"GENERAL_VISUAL_OCR_DRAIN_UNKNOWN");run.requireCurrent();return actual;
    }
    /** Diagnostic data only. Preserve the engine rows before the original box
     * gate; this record cannot supply geometry, policy or input authority. */
    private static void persistRaw(GeneralAppObservation view,GeneralAppVisualCapture source,
            org.trillionnium.hepta.ocr.PpOcrTinyBridge.Output output,long started,long returned,long deadline,
            boolean reobservedCalendar,boolean reobservedOcclusion,GeneralAppCalendarDateTool.DateReadSequence sequence)throws Exception {
        JSONArray rows=new JSONArray();int remaining=32768;boolean complete=true;int index=0;
        for(org.trillionnium.hepta.ocr.PpOcrTinyBridge.TextBox box:output.boxes){
            JSONObject row=rawBox(index++,box==null,box==null?null:box.text,box==null?0:box.score,
                    box==null?0:box.left,box==null?0:box.top,box==null?0:box.right,box==null?0:box.bottom,
                    source.frame.width,source.frame.height,remaining);
            if(!row.getBoolean("raw_text_complete"))complete=false;
            if(row.opt("text") instanceof String)remaining-=row.getString("text").length();
            rows.put(row);
        }
        JSONObject value=new JSONObject().put("schema","hepta.general-app-visual-ocr-raw.v1")
                .put("task_id",view.run.task).put("generation",view.run.resource.generation)
                .put("owner_sha256",view.run.intent.ownerSha256)
                .put("authorization_sha256",view.evidence.getString("authorization_sha256"))
                .put("target_sha256",view.run.resource.target().sha256).put("observation_id",view.id)
                .put("graph_sha256",view.graph.sha256).put("window_set_sha256",view.evidence.getString("window_set_sha256"))
                .put("display_id",source.frame.displayId).put("window_id",view.graph.window.id)
                .put("image_sha256",source.frame.imageSha256).put("width",source.frame.width).put("height",source.frame.height)
                .put("source_visual",source.evidence).put("revision",output.revision)
                .put("detector_sha256",output.detectorSha256).put("recognizer_sha256",output.recognizerSha256)
                .put("dictionary_sha256",output.dictionarySha256).put("started_elapsed_ms",started)
                .put("returned_elapsed_ms",returned).put("ocr_elapsed_ms",output.elapsedMs).put("deadline_elapsed_ms",deadline)
                .put("engine_rows",output.boxes.size()).put("rows",rows).put("all_rows_retained",true)
                .put("raw_text_complete",complete).put("structural_validation_completed",false)
                .put("no_detection_rows_discarded",false)
                .put("screen_text_is_untrusted",true).put("grants_input_authority",false);
        byte[] bytes=value.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        need(bytes.length<=524288,"GENERAL_VISUAL_OCR_RAW_AUDIT_BOUND");
        String grant=source.evidence.optString("calendar_read_grant_id","");
        need(!reobservedCalendar||!reobservedOcclusion,"GENERAL_VISUAL_ONE_RAW_REOBSERVATION_KIND");
        String name=sequence!=null?sequence.rawName(view,source,deadline)
                :reobservedOcclusion?rawOcclusionAuditName(grant,view.id):rawAuditName(grant,view.id,reobservedCalendar);
        MobiMindPrivateFiles.writeNew(new java.io.File(view.run.resource.directory,name),bytes);
    }
    /** Naming only. The optional second name is selected above by a live
     * pre-claim witness; repeating either write still fails writeNew. */
    static String rawAuditName(String grant,String observation,boolean reobservedCalendar)throws Exception{
        need(grant!=null&&(grant.isEmpty()||grant.matches("[0-9a-f]{32}"))
                &&observation!=null&&observation.matches("[0-9a-f]{32}")
                &&(!reobservedCalendar||!grant.isEmpty()),"GENERAL_VISUAL_OCR_RAW_GRANT");
        return grant.isEmpty()?"visual-ocr-"+observation+"-raw.json"
                :"calendar-tool-"+grant+(reobservedCalendar?"-ocr-reobserve-raw.json":"-ocr-raw.json");
    }
    static String rawOcclusionAuditName(String grant,String observation)throws Exception {
        need(grant!=null&&grant.matches("[0-9a-f]{32}")&&observation!=null&&observation.matches("[0-9a-f]{32}"),
                "GENERAL_VISUAL_OCR_RAW_OCCLUSION_GRANT");
        return "calendar-tool-"+grant+"-ocr-occlusion-reobserve-raw.json";
    }
    /** Pure bounded serialization; non-finite scores use explicit text/bits,
     * never an invented finite confidence. Invalid bounds remain unchanged. */
    static JSONObject rawBox(int index,boolean absent,String text,double score,int left,int top,int right,int bottom,
            int width,int height,int remainingTextChars)throws Exception {
        need(index>=0&&index<256&&remainingTextChars>=0&&remainingTextChars<=32768,"GENERAL_VISUAL_OCR_RAW_ARGUMENT");
        JSONObject row=new JSONObject().put("index",index).put("box_null",absent)
                .put("raw_text_complete",true).put("discarded",false);
        if(absent)return row.put("text",JSONObject.NULL).put("score",JSONObject.NULL)
                .put("score_text",JSONObject.NULL).put("score_ieee754_hex",JSONObject.NULL)
                .put("bounds_ltrb",JSONObject.NULL).put("original_box_gate_would_accept",false);
        int length=text==null?0:text.length(),kept=Math.min(length,Math.min(4096,remainingTextChars));
        boolean textComplete=text==null||length==kept;
        boolean textPresent=text!=null,textNonempty=textPresent&&!text.isEmpty();
        boolean textBound=textPresent&&length<=4096,textNoNul=textPresent&&text.indexOf('\0')<0;
        boolean scoreFinite=Double.isFinite(score),scoreRange=scoreFinite&&score>=0&&score<=1;
        boolean bounds=left>=0&&top>=0&&right>left&&bottom>top&&right<=width&&bottom<=height;
        return row.put("text",text==null?JSONObject.NULL:text.substring(0,kept))
                .put("text_utf16_length",length).put("raw_text_complete",textComplete)
                .put("text_present",textPresent).put("text_nonempty",textNonempty).put("text_length_in_bound",textBound)
                .put("text_has_no_nul",textNoNul).put("score",scoreFinite?score:JSONObject.NULL)
                .put("score_text",Double.toString(score)).put("score_ieee754_hex",Long.toHexString(Double.doubleToRawLongBits(score)))
                .put("score_finite",scoreFinite).put("score_in_unit_interval",scoreRange)
                .put("bounds_ltrb",new JSONArray(new int[]{left,top,right,bottom})).put("bounds_inside_original_image",bounds)
                .put("original_box_gate_would_accept",textNonempty&&textBound&&textNoNul&&scoreRange&&bounds);
    }
    /** The engine permits exact empty strings. Validate their score and geometry
     * too; only then may the caller omit them from semantic contributions. */
    static void validateRawBox(String text,double score,int left,int top,int right,int bottom,int width,int height)throws Exception {
        need(text!=null&&text.length()<=4096&&text.indexOf('\0')<0&&Double.isFinite(score)&&score>=0&&score<=1
                &&left>=0&&top>=0&&right>left&&bottom>top&&right<=width&&bottom<=height,"GENERAL_VISUAL_OCR_BOX");
    }
    static Box checkedBox(String text,double score,int left,int top,int right,int bottom,int width,int height)throws Exception {
        need(text!=null&&!text.isEmpty()&&text.length()<=4096&&text.indexOf('\0')<0&&Double.isFinite(score)&&score>=0&&score<=1
                &&left>=0&&top>=0&&right>left&&bottom>top&&right<=width&&bottom<=height,"GENERAL_VISUAL_OCR_BOX");
        return new Box(text,score,left,top,right,bottom);
    }
    /** A high OCR score is an ordinary-policy hint, never independent semantic
     * correctness. Any low-confidence, mixed or absent reading remains unknown
     * and follows the existing confirmation path. Collection-row permission is
     * never inferred from image coordinates or OCR. */
    static GeneralAppActionPolicy.Verdict classify(String owner,String pkg,List<Box> boxes,int x,int y){
        boolean hit=false;GeneralAppActionPolicy.Verdict verdict=GeneralAppActionPolicy.Verdict.ALLOW;
        for(Box box:boxes)if(box.contains(x,y)){
            hit=true;GeneralAppActionPolicy.Verdict current=box.score<0.95?GeneralAppActionPolicy.Verdict.CONFIRM:
                    GeneralAppActionPolicy.classify(owner,pkg,"click",box.text,"","",false,false);
            if(current==GeneralAppActionPolicy.Verdict.DENY)return current;
            if(current==GeneralAppActionPolicy.Verdict.CONFIRM)verdict=current;
        }
        return hit?verdict:GeneralAppActionPolicy.Verdict.CONFIRM;
    }
    /** Restrictions from actual overlapping AX controls only. Their absence
     * leaves the image policy unchanged; no label or model output can supply
     * this list, and neither source can relax the other's stricter verdict. */
    static GeneralAppActionPolicy.Verdict restrict(GeneralAppActionPolicy.Verdict image,
            List<GeneralAppActionPolicy.Verdict> actualAx){
        if(image==null||actualAx==null)throw new IllegalArgumentException("GENERAL_VISUAL_POLICY_MISSING");
        GeneralAppActionPolicy.Verdict result=image;
        for(GeneralAppActionPolicy.Verdict actual:actualAx){
            if(actual==null)throw new IllegalArgumentException("GENERAL_VISUAL_AX_POLICY_MISSING");
            if(actual==GeneralAppActionPolicy.Verdict.DENY)result=actual;
            else if(actual==GeneralAppActionPolicy.Verdict.CONFIRM&&result==GeneralAppActionPolicy.Verdict.ALLOW)result=actual;
        }
        return result;
    }
    String labelAt(int x,int y){StringBuilder text=new StringBuilder();for(Box box:boxes)if(box.contains(x,y)){
        if(text.length()>0)text.append(" / ");text.append(box.text);
    }return text.length()==0?"图片中的指定位置（文字含义未识别）":text.toString();}
    private static void need(boolean b,String code)throws Exception{GeneralAppContract.need(b,code);}
}
