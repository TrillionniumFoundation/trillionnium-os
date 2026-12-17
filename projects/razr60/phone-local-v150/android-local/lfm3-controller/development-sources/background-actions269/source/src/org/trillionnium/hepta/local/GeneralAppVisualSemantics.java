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
            for(org.trillionnium.hepta.ocr.PpOcrTinyBridge.TextBox box:output.boxes){
                need(box!=null,"GENERAL_VISUAL_OCR_NULL_BOX");
                Box value=checkedBox(box.text,box.score,box.left,box.top,box.right,box.bottom,source.frame.width,source.frame.height);
                textBytes=Math.addExact(textBytes,value.text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
                need(textBytes<=32768,"GENERAL_VISUAL_OCR_TEXT_BOUND");boxes.add(value);rows.put(value.json());
            }
            JSONObject evidence=new JSONObject().put("schema","hepta.general-app-visual-semantics.v1")
                    .put("observation_id",view.id).put("image_sha256",source.frame.imageSha256)
                    .put("width",source.frame.width).put("height",source.frame.height).put("coordinate_space","full_display_pixels")
                    .put("revision",output.revision).put("detector_sha256",output.detectorSha256)
                    .put("recognizer_sha256",output.recognizerSha256).put("dictionary_sha256",output.dictionarySha256)
                    .put("started_elapsed_ms",started).put("returned_elapsed_ms",returned).put("ocr_elapsed_ms",output.elapsedMs)
                    .put("deadline_elapsed_ms",deadline).put("boxes",rows).put("complete_engine_result",true)
                    .put("model_label_used",false).put("screen_text_is_untrusted",true).put("grants_input_authority",false);
            actual=new GeneralAppVisualSemantics(source,boxes,evidence);
        } finally {
            try{if(engine!=null)engine.close();closed=true;}
            finally{scope.close();if(closed)run.finishVisualOcr(scope);}
        }
        need(closed&&actual!=null,"GENERAL_VISUAL_OCR_DRAIN_UNKNOWN");run.requireCurrent();return actual;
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
