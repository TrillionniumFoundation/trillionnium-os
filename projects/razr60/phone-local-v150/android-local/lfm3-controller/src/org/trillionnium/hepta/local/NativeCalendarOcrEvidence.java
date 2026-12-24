package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Untrusted OCR observations from the exact lossless image already offered to
 * the local visual model. This class never identifies a requested day, creates
 * an action, changes a grammar, or grants input authority. */
final class NativeCalendarOcrEvidence {
    static final String SCHEMA="hepta.native-calendar-local-ocr.v1";
    static final String REVISION="PaddleOCR:dab3fe35379033fdcb2d0e9572fac0b36c9a9ebf;det:2ba1506c0380b8f0b03dd142459aac66d4421f6c;rec:2612ab37152ae0a677521bae4e1e3d4fb4cf7c30";
    static final String DETECTOR="193bab7a04fca699a6c82e6abb5b81bdb28177f0abd4062552b04908dafb19f8";
    static final String RECOGNIZER="9ef676d6ed3c88256a2d92c640c44f25b0c40947e111b14b8be8f594091563e6";
    static final String DICTIONARY="66170210bad538e83fff3c4a3867e547d6bf20b50d64b20347c4b913f3034ea1";
    static final class Reading {
        final String text;final double score;final int left,top,right,bottom;
        Reading(String text,double score,int left,int top,int right,int bottom){
            this.text=text;this.score=score;this.left=left;this.top=top;this.right=right;this.bottom=bottom;
        }
    }
    static final class Output {
        final String observationId,imageSha256,revision,detectorSha256,recognizerSha256,dictionarySha256;
        final long elapsedMs;final List<Reading> boxes;
        Output(String observationId,String imageSha256,String revision,String detectorSha256,
                String recognizerSha256,String dictionarySha256,long elapsedMs,List<Reading> boxes){
            this.observationId=observationId;this.imageSha256=imageSha256;this.revision=revision;
            this.detectorSha256=detectorSha256;this.recognizerSha256=recognizerSha256;
            this.dictionarySha256=dictionarySha256;this.elapsedMs=elapsedMs;
            this.boxes=boxes==null?null:Collections.unmodifiableList(new ArrayList<Reading>(boxes));
        }
    }
    static Map<String,Object> bind(String taskId,String ownerSha256,String observationId,
            String imageSha256,int width,int height,byte[] png,long started,long finished,long deadline,
            Output output)throws Exception{
        need(taskId!=null&&taskId.matches("[0-9a-f]{32}")&&isSha(ownerSha256)
                &&observationId!=null&&observationId.matches("[0-9a-f]{32}")&&isSha(imageSha256),
                "actual task, owner, observation and image identities required");
        need(png!=null&&png.length>24&&png.length<=8*1024*1024&&imageSha256.equals(sha(png)),
                "OCR must consume the complete original model PNG");
        need(width>0&&height>0&&width<=8192&&height<=8192&&pngDimensions(png,width,height),
                "OCR image dimensions differ from the original model PNG");
        need(started>=0&&finished>=started&&deadline>started&&finished<deadline,
                "OCR must actually return within the unchanged task deadline");
        need(output!=null&&observationId.equals(output.observationId)&&imageSha256.equals(output.imageSha256)
                &&REVISION.equals(output.revision)&&DETECTOR.equals(output.detectorSha256)
                &&RECOGNIZER.equals(output.recognizerSha256)&&DICTIONARY.equals(output.dictionarySha256),
                "OCR result must bind the same image, observation and exact local assets");
        need(output.elapsedMs>=0&&output.elapsedMs<=finished-started,
                "OCR elapsed time must fit its actual enclosing operation");
        need(output.boxes!=null&&output.boxes.size()<=256,"bounded complete OCR reading list required");
        List<Map<String,Object>> readings=new ArrayList<Map<String,Object>>();int totalText=0;
        for(Reading reading:output.boxes){
            need(reading!=null&&validText(reading.text),"bounded unchanged OCR text required");
            totalText=Math.addExact(totalText,reading.text.getBytes(StandardCharsets.UTF_8).length);
            need(totalText<=32768,"OCR reading text exceeds prompt budget");
            need(!Double.isNaN(reading.score)&&!Double.isInfinite(reading.score)
                    &&reading.score>=0.0&&reading.score<=1.0,"finite OCR score required");
            need(reading.left>=0&&reading.top>=0&&reading.right>reading.left&&reading.bottom>reading.top
                    &&reading.right<=width&&reading.bottom<=height,"OCR box must lie within the actual model image");
            Map<String,Object> box=new LinkedHashMap<String,Object>();
            box.put("text",reading.text);box.put("score",reading.score);
            List<Integer> bounds=new ArrayList<Integer>();bounds.add(reading.left);bounds.add(reading.top);
            bounds.add(reading.right);bounds.add(reading.bottom);box.put("bounds",Collections.unmodifiableList(bounds));
            readings.add(Collections.unmodifiableMap(box));
        }
        Map<String,Object> evidence=new LinkedHashMap<String,Object>();
        evidence.put("schema",SCHEMA);evidence.put("task_id",taskId);evidence.put("owner_sha256",ownerSha256);
        evidence.put("observation_id",observationId);evidence.put("image_sha256",imageSha256);
        evidence.put("image_width",width);evidence.put("image_height",height);
        evidence.put("coordinate_space","crop_pixels");evidence.put("revision",output.revision);
        evidence.put("detector_sha256",output.detectorSha256);evidence.put("recognizer_sha256",output.recognizerSha256);
        evidence.put("dictionary_sha256",output.dictionarySha256);
        evidence.put("started_elapsed_ms",started);evidence.put("returned_elapsed_ms",finished);
        evidence.put("original_task_deadline_elapsed_ms",deadline);evidence.put("engine_elapsed_ms",output.elapsedMs);
        evidence.put("text_boxes",Collections.unmodifiableList(readings));
        evidence.put("local_only",true);evidence.put("external_model_used",false);
        evidence.put("untrusted_observation_data",true);evidence.put("score_is_correctness_proof",false);
        evidence.put("requested_day_disclosed",false);evidence.put("date_arithmetic_performed",false);
        evidence.put("grid_answer_synthesized",false);evidence.put("model_response_synthesized",false);
        evidence.put("grants_dispatch_authority",false);
        return Collections.unmodifiableMap(evidence);
    }
    private static boolean validText(String value){
        if(value==null||value.length()>512||value.indexOf('\0')>=0)return false;
        for(int i=0;i<value.length();i++){
            char c=value.charAt(i);
            if(Character.isHighSurrogate(c)){
                if(++i>=value.length()||!Character.isLowSurrogate(value.charAt(i)))return false;
            }else if(Character.isLowSurrogate(c))return false;
        }
        return true;
    }
    private static boolean pngDimensions(byte[] p,int width,int height){
        byte[] signature={(byte)137,80,78,71,13,10,26,10};
        for(int i=0;i<signature.length;i++)if(p[i]!=signature[i])return false;
        return readInt(p,8)==13&&p[12]=='I'&&p[13]=='H'&&p[14]=='D'&&p[15]=='R'
                &&readInt(p,16)==width&&readInt(p,20)==height;
    }
    private static int readInt(byte[] p,int at){return((p[at]&255)<<24)|((p[at+1]&255)<<16)|((p[at+2]&255)<<8)|(p[at+3]&255);}
    private static boolean isSha(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static String sha(byte[] value)throws Exception{
        byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value);StringBuilder out=new StringBuilder(64);
        for(byte b:bytes)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();
    }
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
